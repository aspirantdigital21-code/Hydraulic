"""Procedural PBR fruit assets, solid fruit, ruptured flesh and effect pool."""
import math, random, struct, json, zlib, pathlib
ROOT=pathlib.Path(__file__).resolve().parents[1]
def sub(a,b):return tuple(x-y for x,y in zip(a,b))
def cross(a,b):return (a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0])
def unit(v):
    n=math.sqrt(sum(x*x for x in v))
    return tuple(x/n for x in v) if n>1e-12 else (0,1,0)
def generate(name,H,R,melon):
    B=bytearray(); views=[]; acc=[]; meshes=[]; nodes=[]
    def view(data,target=None):
        while len(B)%4:B.append(0)
        v={'buffer':0,'byteOffset':len(B),'byteLength':len(data)}
        if target:v['target']=target
        views.append(v); B.extend(data); return len(views)-1
    def accessor(vals,kind,ct=5126,target=34962):
        flat=[x for v in vals for x in ([v] if kind=='SCALAR' else v)]
        a={'bufferView':view(struct.pack('<'+('f' if ct==5126 else 'I')*len(flat),*flat),target),'componentType':ct,'count':len(vals),'type':kind}
        if kind=='VEC3':a.update(min=[min(v[i] for v in vals) for i in range(3)],max=[max(v[i] for v in vals) for i in range(3)])
        acc.append(a);return len(acc)-1
    def prim(p,uv,ix,mat,n=None):
        if n is None:
            sums=[[0.,0.,0.] for _ in p]
            for i in range(0,len(ix),3):
                a,b,c=ix[i:i+3];q=cross(sub(p[b],p[a]),sub(p[c],p[a]))
                for k in (a,b,c):
                    for j in range(3):sums[k][j]+=q[j]
            n=[unit(v) for v in sums]
        return {'attributes':{'POSITION':accessor(p,'VEC3'),'NORMAL':accessor(n,'VEC3'),'TEXCOORD_0':accessor(uv,'VEC2')},'indices':accessor(ix,'SCALAR',5125,34963),'material':mat}
    def mesh(label,ps):
        meshes.append({'name':label,'primitives':ps});return len(meshes)-1
    def node(label,m,translation=None):
        n={'name':label,'mesh':m}
        if translation:n['translation']=translation
        nodes.append(n)
    def sphere(rx,ry,rz,cy,mat,seg=48,rings=28,cx=0,cz=0):
        p=[];n=[];uv=[];ix=[]
        for i in range(rings+1):
            t=math.pi*i/rings
            for j in range(seg+1):
                a=math.tau*j/seg
                x=math.sin(t)*math.cos(a);y=math.cos(t);z=math.sin(t)*math.sin(a)
                p.append((cx+rx*x,cy+ry*y,cz+rz*z));n.append(unit((x/rx,y/ry,z/rz)));uv.append((j/seg,i/rings))
        for i in range(rings):
            for j in range(seg):
                a=i*(seg+1)+j;b=a+seg+1
                if i<rings-1:ix.extend((a,b+1,b))
                if i>0:ix.extend((a,a+1,b+1))
        return prim(p,uv,ix,mat,n)
    def patch(r,y,mat,seed=0,seg=48):
        p=[(0,y,0)];uv=[(.5,.5)];ix=[]
        for j in range(seg+1):
            a=math.tau*j/seg
            d=r*(1+.12*math.sin(5*a+seed)+.07*math.sin(9*a-seed))
            p.append((d*math.cos(a),y,d*math.sin(a)));uv.append((.5+.5*math.cos(a),.5+.5*math.sin(a)))
        for j in range(seg):ix.extend((0,j+2,j+1))
        return prim(p,uv,ix,mat)
    rng=random.Random(73 if melon else 19)
    W,T=512,256;rgb=bytearray(W*T*3)
    for y in range(T):
        for x in range(W):
            a=math.tau*x/W;t=y/T
            noise=rng.uniform(-9,9)
            if melon:
                wave=math.sin(10*a+1.4*math.sin(17*t)+.7*math.sin(3*a+13*t))
                v=max(0,min(1,(wave+.15)*2))
                c=(int(35+40*v+noise),int(84+55*v+noise),int(23+16*v+noise))
            else:
                pore=-23 if rng.random()<.15 else 0
                c=(int(238+noise+pore),int(119+noise+pore),int(21+noise*.5))
            k=3*(y*W+x);rgb[k:k+3]=bytes(max(0,min(255,v)) for v in c)
    def chunk(t,d):return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
    png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>2I5B',W,T,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(b''.join(b'\0'+rgb[y*W*3:(y+1)*W*3] for y in range(T)),9))+chunk(b'IEND',b'')
    image=view(png)
    def mat(label,color,rough,coat=0,alpha=None):
        m={'name':label,'doubleSided':True,'pbrMetallicRoughness':{'baseColorFactor':[*color,1 if alpha is None else alpha],'metallicFactor':0,'roughnessFactor':rough}}
        if coat:m['extensions']={'KHR_materials_clearcoat':{'clearcoatFactor':coat,'clearcoatRoughnessFactor':.2}}
        if alpha is not None:m['alphaMode']='BLEND'
        return m
    flesh=(.74,.045,.055) if melon else (1,.28,.035)
    rind=(.045,.24,.03) if melon else (.93,.23,.015)
    pith=(.74,.85,.48) if melon else (.95,.74,.32)
    mats=[mat('Textured fruit skin',(1,1,1),.49 if melon else .62,.25),mat('Rind',rind,.55),mat('Moist flesh',flesh,.34,.45),mat('Pith',pith,.55),mat('Seeds',(.035,.022,.012) if melon else (.92,.72,.40),.4),mat('Juice',flesh,.13,.8,.78),mat('Wet surface patch',flesh,.12,.85,.65),mat('Stem',(.11,.18,.025),.85)]
    mats[0]['pbrMetallicRoughness']['baseColorTexture']={'index':0}
    whole=mesh('Intact fruit',[sphere(R,H/2,R,H/2,0,64,40),sphere(R*.065,H*.013,R*.065,H*.984,7,16,8)])
    node('WholeFruit',whole,[0,.7305,.10])
    # Jagged concentric ring mesh: skin on outside, pale pith and exposed flesh.
    # Same Y bounds as intact fruit; renderer scales to actual remaining gap.
    p=[];uv=[];ix=[];N=80
    profile=[(.2,.07),(.84,.025),(1,.20),(.97,.66),(.86,.88),(.64,.84),(.35,.95),(.02,.92)]
    for i,(r,y) in enumerate(profile):
        for j in range(N+1):
            a=math.tau*j/N
            wav=1+.12*math.sin(5*a+.6)+.07*math.cos(9*a+i*.8)
            yy=H*max(.01,min(.99,y+.035*math.sin(7*a+i)*min(1,r)))
            p.append((R*r*wav*math.cos(a),yy,R*r*wav*math.sin(a)));uv.append((j/N,i/(len(profile)-1)))
    ps=[]
    for i in range(len(profile)-1):
        ix=[]
        for j in range(N):
            a=i*(N+1)+j;b=a+N+1;ix.extend((a,b,b+1,a,b+1,a+1))
        ps.append(prim(p,uv,ix,1 if i<3 else 3 if i==3 else 2))
    # Small seeds embedded in exposed flesh, no geometry over the ram plane.
    for i in range(10 if melon else 5):
        a=i*2.399963;rr=R*(.20+.30*(i%3)/2)
        ps.append(sphere(R*.036,H*.017,R*.055,H*.96,4,10,6,rr*math.cos(a),rr*math.sin(a)))
    crushed=mesh('Ruptured fruit flesh and rind',ps)
    node('CrushedFruit',crushed,[0,.7305,.10])
    pulp=mesh('Pulp',[sphere(.018,.013,.016,0,2,10,6)])
    rindchunk=mesh('Rind piece',[sphere(.019,.012,.016,0,1,10,6)])
    juice=mesh('Juice drop',[sphere(.006,.009,.006,0,5,10,6)])
    wet=mesh('Wet decal',[patch(.058,0,6,3)])
    for i in range(68):node('Effect'+str(i), (rindchunk if i%4==0 else pulp) if i<24 else juice if i<56 else wet)
    while len(B)%4:B.append(0)
    doc={'asset':{'version':'2.0','generator':'Hydraulic procedural fruit'},'scene':0,'scenes':[{'nodes':list(range(len(nodes)))}],'nodes':nodes,'meshes':meshes,'materials':mats,'images':[{'bufferView':image,'mimeType':'image/png'}],'textures':[{'source':0,'sampler':0}],'samplers':[{'magFilter':9729,'minFilter':9987,'wrapS':10497,'wrapT':33071}],'extensionsUsed':['KHR_materials_clearcoat'],'buffers':[{'byteLength':len(B)}],'bufferViews':views,'accessors':acc}
    j=json.dumps(doc,separators=(',',':')).encode();j+=b' '*((-len(j))%4)
    out=struct.pack('<4sII',b'glTF',2,28+len(j)+len(B))+struct.pack('<I4s',len(j),b'JSON')+j+struct.pack('<I4s',len(B),b'BIN\0')+B
    path=ROOT/'app/src/main/assets/models'/ (name+'.glb');path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(out)
    assert len(nodes)==70
    print(f'{path}: {len(out)} bytes, 68 effect slots')
generate('melon',.44,.225,True)
generate('orange',.32,.165,False)
