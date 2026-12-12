"""Import textured CC0 GLBs, normalize contact bounds, bake nonlinear contact morphs.
Source meshes are not scans. Preserve source PBR textures and add CPU-driven morphs.
"""
import copy, json, math, pathlib, struct
import numpy as np
ROOT=pathlib.Path(__file__).resolve().parents[1]
SRC=ROOT/'.tools/real-assets'
OUT=ROOT/'app/src/main/assets/models'
def read(path):
    b=path.read_bytes();magic,v,n=struct.unpack_from('<4sII',b)
    assert magic==b'glTF' and v==2 and n==len(b),path
    j,tag=struct.unpack_from('<I4s',b,12);assert tag==b'JSON'
    d=json.loads(b[20:20+j]);s=20+j
    size,tag=struct.unpack_from('<I4s',b,s);assert tag==b'BIN\0'
    return d,bytearray(b[s+8:s+8+size])
def write(path,d,b):
    while len(b)%4:b.append(0)
    d['buffers']=[{'byteLength':len(b)}]
    j=json.dumps(d,separators=(',',':')).encode();j+=b' '*((-len(j))%4)
    path.write_bytes(struct.pack('<4sII',b'glTF',2,28+len(j)+len(b))+struct.pack('<I4s',len(j),b'JSON')+j+struct.pack('<I4s',len(b),b'BIN\0')+b)
def read_vec(d,b,i):
    a=d['accessors'][i];v=d['bufferViews'][a['bufferView']]
    assert a['componentType']==5126 and a['type']=='VEC3' and 'sparse' not in a
    off=v.get('byteOffset',0)+a.get('byteOffset',0)
    return np.ndarray((a['count'],3),dtype='<f4',buffer=b,offset=off,strides=(v.get('byteStride',12),4)).copy().astype('float64')
def add_vec(d,b,arr):
    arr=np.asarray(arr,dtype='<f4')
    while len(b)%4:b.append(0)
    v=len(d['bufferViews']);raw=arr.tobytes()
    d['bufferViews'].append({'buffer':0,'byteOffset':len(b),'byteLength':len(raw),'target':34962});b.extend(raw)
    i=len(d['accessors']);d['accessors'].append({'bufferView':v,'componentType':5126,'count':len(arr),'type':'VEC3','min':arr.min(axis=0).tolist(),'max':arr.max(axis=0).tolist()})
    return i
def matrix(n):
    if 'matrix' in n:return np.array(n['matrix']).reshape((4,4),order='F')
    x,y,z,w=n.get('rotation',[0,0,0,1])
    r=np.array([[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],[2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],[2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]])
    m=np.eye(4);m[:3,:3]=r@np.diag(n.get('scale',[1,1,1]));m[:3,3]=n.get('translation',[0,0,0]);return m
def normalize_rows(v):
    return v/np.maximum(np.linalg.norm(v,axis=1,keepdims=True),1e-10)
def import_one(name,H,R,rupture):
    dst,b=read(OUT/(name+'.glb'));src,sb=read(SRC/(name+'.glb'))
    assert len(src['buffers'])==1
    assert not any(e in src.get('extensionsRequired',[]) for e in ('KHR_draco_mesh_compression','EXT_meshopt_compression','KHR_mesh_quantization'))
    instances=[]
    def walk(i,m):
        n=src['nodes'][i];m=m@matrix(n)
        if 'mesh' in n:instances.append((n['mesh'],m))
        for k in n.get('children',[]):walk(k,m)
    for i in src['scenes'][src.get('scene',0)]['nodes']:walk(i,np.eye(4))
    assert len(instances)==1,'Expected one textured fruit mesh'
    mi,m=instances[0];primitives=src['meshes'][mi]['primitives']
    positions=[read_vec(src,sb,p['attributes']['POSITION'])@m[:3,:3].T+m[:3,3] for p in primitives]
    xyz=np.concatenate(positions);lo=xyz.min(axis=0);hi=xyz.max(axis=0)
    assert np.all(hi-lo>1e-5)
    factor=np.array([2*R,H,2*R])/(hi-lo)
    offset=np.array([(hi[0]+lo[0])/2,lo[1],(hi[2]+lo[2])/2])
    # Append source buffers and remap all standard glTF index references.
    keys=['bufferViews','accessors','images','samplers','textures','materials']
    offs={k:len(dst.setdefault(k,[])) for k in keys}
    while len(b)%4:b.append(0)
    base=len(b);b.extend(sb)
    def remap_material(v):
        if isinstance(v,dict):
            for k,val in v.items():
                if k.lower().endswith('texture') and isinstance(val,dict) and 'index' in val:val['index']+=offs['textures']
                else:remap_material(val)
        elif isinstance(v,list):
            for val in v:remap_material(val)
    for k in keys:
        for a in copy.deepcopy(src.get(k,[])):
            if k=='bufferViews':a['byteOffset']=a.get('byteOffset',0)+base;a['buffer']=0
            elif k=='accessors':
                if 'bufferView' in a:a['bufferView']+=offs['bufferViews']
                if 'sparse' in a:
                    for t in ('indices','values'):a['sparse'][t]['bufferView']+=offs['bufferViews']
            elif k=='images':
                assert 'bufferView' in a,'Source texture not embedded'
                a['bufferView']+=offs['bufferViews']
            elif k=='textures':
                if 'source' in a:a['source']+=offs['images']
                if 'sampler' in a:a['sampler']+=offs['samplers']
                for ext in a.get('extensions',{}).values():
                    if 'source' in ext:ext['source']+=offs['images']
            elif k=='materials':remap_material(a)
            dst[k].append(a)
    for k in ('extensionsUsed','extensionsRequired'):
        if src.get(k):dst[k]=sorted(set(dst.get(k,[])+src[k]))
    new=[]
    linear=np.diag(factor)@m[:3,:3]
    for old,world in zip(primitives,positions):
        pp=copy.deepcopy(old);p=(world-offset)*factor
        n=normalize_rows(read_vec(src,sb,old['attributes']['NORMAL'])@np.linalg.inv(linear))
        pp['attributes']={k:v+offs['accessors'] for k,v in old['attributes'].items() if k not in ('TANGENT','JOINTS_0','WEIGHTS_0')}
        pp['attributes']['POSITION']=add_vec(dst,b,p)
        pp['attributes']['NORMAL']=add_vec(dst,b,n)
        if 'indices' in pp:pp['indices']+=offs['accessors']
        if 'material' in pp:pp['material']+=offs['materials']
        # Two actual deformation targets: top contact indentation and
        # asymmetric lateral bulging. Bounds remain tied to ram displacement.
        targets=[]
        for q in (rupture*.45,rupture):
            t=np.clip(p[:,1]/H,0,1)
            angle=np.arctan2(p[:,2],p[:,0])
            bulge=1+q*(.7+.8*np.sin(math.pi*t)**2)*(.85+.15*np.cos(3*angle+4*t))
            posed=p.copy();posed[:,0]*=bulge;posed[:,2]*=bulge
            posed[:,1]=H*(1-q)*(t+.11*q*np.sin(math.tau*t)*np.cos(2*angle))
            posed[:,1]=np.clip(posed[:,1],0,H*(1-q))
            nn=normalize_rows(n/np.column_stack((bulge,np.full(len(p),1-q),bulge)))
            targets.append({'POSITION':add_vec(dst,b,posed-p),'NORMAL':add_vec(dst,b,nn-n)})
        pp['targets']=targets;new.append(pp)
    whole=next(n for n in dst['nodes'] if n['name']=='WholeFruit')
    dst['meshes'][whole['mesh']]={'name':'Textured fruit contact mesh','primitives':new,'weights':[0,0]}
    write(OUT/(name+'.glb'),dst,b)
    print(name,'imported',len(xyz),'vertices; normalized height',H,'two contact morphs')
import_one('melon',.44,.225,.18)
import_one('orange',.32,.165,.25)
