"""Original enlarged empty soda can, with 4 vertex-deformation targets.
No external dependencies. All positions in metres, Y up.
"""
import math, struct, json, zlib, pathlib
ROOT=pathlib.Path(__file__).resolve().parents[1]
B=bytearray(); views=[]; acc=[]; prims=[]
def view(data,target=None):
    while len(B)%4:B.append(0)
    v={'buffer':0,'byteOffset':len(B),'byteLength':len(data)}
    if target:v['target']=target
    views.append(v); B.extend(data); return len(views)-1
def accessor(vals,kind,ct=5126,target=34962):
    dim={'SCALAR':1,'VEC2':2,'VEC3':3}[kind]
    flat=[q for v in vals for q in ([v] if dim==1 else v)]
    a={'bufferView':view(struct.pack('<'+('f' if ct==5126 else 'I')*len(flat),*flat),target),'componentType':ct,'count':len(vals),'type':kind}
    if kind=='VEC3':a.update(min=[min(v[i] for v in vals) for i in range(3)],max=[max(v[i] for v in vals) for i in range(3)])
    acc.append(a);return len(acc)-1
def sub(a,b):return tuple(x-y for x,y in zip(a,b))
def cross(a,b):return (a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0])
def normals(p,ix,groups=None):
    n=[[0.,0.,0.] for _ in p]
    for k in range(0,len(ix),3):
        a,b,c=ix[k:k+3];v=cross(sub(p[b],p[a]),sub(p[c],p[a]))
        for j in (a,b,c):
            for i in range(3):n[j][i]+=v[i]
    if groups:
        for a,b in groups:
            v=[n[a][i]+n[b][i] for i in range(3)];n[a]=v[:];n[b]=v[:]
    return [tuple(x/max(1e-20,math.sqrt(sum(q*q for q in v))) for x in v) if sum(q*q for q in v)>1e-20 else (0,1,0) for v in n]
H=.56
KEYS=(.04,.38,.82,.985)
def deform(p,q):
    x,y,z=p;t=max(0,min(1,y/H));a=math.atan2(z,x);r=math.hypot(x,z)
    # Final target: spread the painted sidewall into an irregular, visible
    # annular sheet outside the silver lid. Keep the same vertical clearance
    # as the mechanical model, and leave the bottom above the anvil plane.
    if q >= .985:
        height=H*(1-q)
        envelope=math.sin(math.pi*t)**.85
        lobes=.88+.12*math.cos(5*a+.6)+.08*math.sin(9*a+8*t)
        fold=.5+.5*math.sin(5*math.pi*t+1.3*math.sin(3*a))
        radius=r+(.13+.075*fold)*envelope*lobes*min(1,r/.13)
        yy=height*(.045+.91*t+.035*envelope*math.sin(7*a+19*t))
        return (radius*math.cos(a),yy,radius*math.sin(a))
    # Preserve circular end seams while progressively forming asymmetric folds.
    env=math.sin(math.pi*t)**1.1
    strength=min(1,q/.82)
    if q<=.04:
        dr=.008*env*math.cos(3*a+6*t)
        shift=.003*env*math.sin(2*a)
        dy=.002*env*math.cos(4*a)
    else:
        dr=env*(.038+.054*strength)*math.sin(4*math.pi*t+2.3*math.sin(3*a+.7)+.6*math.sin(7*a))*strength
        dr+=env*.025*strength*math.cos(5*a-9*t)
        shift=.030*strength*env*math.sin(7*t+.4)
        dy=env*.020*strength*math.sin(6*math.pi*t+2*a)
        # Collapse the existing folds into a thin sheet without clipping rings
        # onto the two end planes (which would create zero-area triangles).
        if q>.82:
            dy*=max(0,(1-q)/.18)
            dr+=env*.018*((q-.82)/.165)*math.cos(9*a+11*t)
    rad=max(.012,r+dr*min(1,r/.1)) if r>.012 else r
    height=H*(1-q)
    return (rad*math.cos(a)+shift,max(0,min(height,y*(1-q)+dy)),rad*math.sin(a)+.014*strength*env*math.sin(9*t))
def add(p,uv,ix,material,seams=None):
    n=normals(p,ix,seams)
    targets=[]
    for q in KEYS:
        dst=[deform(v,q) for v in p]
        assert all(-1e-7<=v[1]<=H*(1-q)+1e-7 for v in dst), 'Morph exceeds ram/anvil gap'
        if q>=.985 and material==0:
            # Ensure the red label projects outside the lid, not just a
            # narrow edge viewed from above. Check projected triangle area.
            radius=max(math.hypot(v[0],v[2]) for v in dst)
            projected=sum(abs(cross(sub(dst[ix[k+1]],dst[ix[k]]),sub(dst[ix[k+2]],dst[ix[k]]))[1])*.5 for k in range(0,len(ix),3))
            assert .28<radius<.46, f'Flattened label radius {radius}'
            assert projected>.10, f'Flattened label projected area {projected}'
            assert min(v[1] for v in dst)>0, 'Label intersects bed'
            print(f'Flattened red shell: radius {radius:.3f} m, projected area {projected:.3f} m2')
        dn=normals(dst,ix,seams)
        targets.append({'POSITION':accessor([sub(a,b) for a,b in zip(dst,p)],'VEC3'),'NORMAL':accessor([sub(a,b) for a,b in zip(dn,n)],'VEC3')})
    prims.append({'attributes':{'POSITION':accessor(p,'VEC3'),'NORMAL':accessor(n,'VEC3'),'TEXCOORD_0':accessor(uv,'VEC2')},'indices':accessor(ix,'SCALAR',5125,34963),'material':material,'targets':targets})
def revolve(profile,material,segments=96):
    p=[];uv=[];ix=[];seams=[]
    for i,(r,y) in enumerate(profile):
        for j in range(segments+1):
            a=math.tau*j/segments;p.append((r*math.cos(a),y,r*math.sin(a)));uv.append((1-j/segments,1-y/H))
        seams.append((i*(segments+1),i*(segments+1)+segments))
    for i in range(len(profile)-1):
        for j in range(segments):
            a=i*(segments+1)+j;b=a+segments+1
            if profile[i+1][0]>0:ix.extend((a,b,b+1))
            if profile[i][0]>0:ix.extend((a,b+1,a+1))
    add(p,uv,ix,material,seams)
def torus(cx,cy,cz,rx,rz,tube,material,segments=40,sides=10):
    p=[];uv=[];ix=[];seams=[]
    for i in range(segments+1):
        a=math.tau*i/segments
        for j in range(sides+1):
            b=math.tau*j/sides
            p.append((cx+(rx+tube*math.cos(b))*math.cos(a),cy+tube*math.sin(b),cz+(rz+tube*math.cos(b))*math.sin(a)))
            uv.append((i/segments,j/sides))
        seams.append((i*(sides+1),i*(sides+1)+sides))
    for j in range(sides+1):seams.append((j,segments*(sides+1)+j))
    for i in range(segments):
        for j in range(sides):
            a=i*(sides+1)+j;b=a+sides+1;ix.extend((a,a+1,b+1,a,b+1,b))
    add(p,uv,ix,material,seams)
# Original label art: drawn with a tiny embedded bitmap alphabet.
FONT={
'R':['11110','10001','10001','11110','10100','10010','10001'],
'A':['01110','10001','10001','11111','10001','10001','10001'],
'M':['10001','11011','10101','10101','10001','10001','10001'],
'C':['01111','10000','10000','10000','10000','10000','01111'],
'O':['01110','10001','10001','10001','10001','10001','01110'],
'L':['10000','10000','10000','10000','10000','10000','11111'],
'S':['01111','10000','10000','01110','00001','00001','11110'],
'D':['11110','10001','10001','10001','10001','10001','11110'],
'3':['11110','00001','00001','01110','00001','00001','11110'],
'0':['01110','10001','10011','10101','11001','10001','01110'],
' ':['00000']*7}
W=1024;T=512;rgb=bytearray(W*T*3)
for y in range(T):
    for x in range(W):
        wave=math.sin(math.tau*x/W*2+.016*y)
        stripe=abs(y-(365+35*wave))<10 or abs(y-(88+20*wave))<5
        col=(236,198,129) if stripe else ((135,19,29) if y<350+35*wave else (85,11,24))
        k=3*(y*W+x);rgb[k:k+3]=bytes(col)
def text(word,cx,y,scale,col):
    x0=cx-(len(word)*6-1)*scale//2
    for j,ch in enumerate(word):
        for yy,row in enumerate(FONT[ch]):
            for xx,on in enumerate(row):
                if on!='1':continue
                for dy in range(scale):
                    for dx in range(scale):
                        x=(x0+(j*6+xx)*scale+dx)%W;v=y+yy*scale+dy
                        if 0<=v<T:
                            k=3*(v*W+x);rgb[k:k+3]=bytes(col)
for center in (256,768):
    text('RAM',center,124,15,(251,241,215))
    text('COLA',center,247,9,(251,241,215))
    text('SODA',center,399,4,(245,213,155))
def chunk(t,d):return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>2I5B',W,T,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(b''.join(b'\0'+rgb[y*W*3:(y+1)*W*3] for y in range(T)),9))+chunk(b'IEND',b'')
img=view(png)
materials=[
 {'name':'Original RAM COLA metallic printed label','doubleSided':True,'pbrMetallicRoughness':{'baseColorTexture':{'index':0},'metallicFactor':.57,'roughnessFactor':.32},'extensions':{'KHR_materials_clearcoat':{'clearcoatFactor':.55,'clearcoatRoughnessFactor':.22}}},
 {'name':'Brushed bare aluminium','doubleSided':True,'pbrMetallicRoughness':{'baseColorFactor':[.72,.75,.78,1],'metallicFactor':1,'roughnessFactor':.27}},
 {'name':'Opened drink port','doubleSided':True,'pbrMetallicRoughness':{'baseColorFactor':[.018,.019,.022,1],'metallicFactor':.1,'roughnessFactor':.67}}]
# Dense body rings make folds genuine vertex changes rather than object scaling.
profile=[(.133,.018),(.142,.026),(.150,.043)]
profile += [(.151,.055+i*(.45/60)) for i in range(61)]
profile += [(.150,.515),(.146,.530),(.130,.540),(.127,.546)]
revolve(profile,0)
revolve([(0,.009),(.080,.010),(.115,.001),(.133,.001),(.143,.006),(.144,.013),(.136,.022),(.133,.018)],1)
revolve([(.127,.546),(.137,.546),(.140,.551),(.137,.558),(.129,.560),(.124,.554),(.120,.549),(.108,.545),(0,.545)],1)
# Dark oval opening and metallic pull ring; the shell is closed visually, not hollow FEM.
p=[(.032,.547,-.041)];uv=[(.5,.5)]
for j in range(49):
    a=math.tau*j/48;p.append((.032+.037*math.cos(a),.547,-.041+.026*math.sin(a)));uv.append((.5+.5*math.cos(a),.5+.5*math.sin(a)))
ix=[]
for j in range(48):ix.extend((0,j+2,j+1))
add(p,uv,ix,2)
torus(-.028,.552,.035,.030,.043,.005,1)
torus(-.012,.552,-.010,.013,.012,.004,1)
while len(B)%4:B.append(0)
doc={'asset':{'version':'2.0','generator':'Hydraulic RAM COLA can generator'},'scene':0,'scenes':[{'nodes':[0]}],'nodes':[{'name':'SodaCan','mesh':0,'translation':[0,.7305,.10]}],'meshes':[{'name':'Morphing can shell','primitives':prims,'weights':[0,0,0,0],'extras':{'targetNames':['Elastic','Buckled','Crumpled','FullyFlattened']}}],'materials':materials,'images':[{'bufferView':img,'mimeType':'image/png'}],'textures':[{'source':0,'sampler':0}],'samplers':[{'magFilter':9729,'minFilter':9987,'wrapS':10497,'wrapT':33071}],'extensionsUsed':['KHR_materials_clearcoat'],'buffers':[{'byteLength':len(B)}],'bufferViews':views,'accessors':acc}
j=json.dumps(doc,separators=(',',':')).encode();j+=b' '*((-len(j))%4)
out=struct.pack('<4sII',b'glTF',2,28+len(j)+len(B))+struct.pack('<I4s',len(j),b'JSON')+j+struct.pack('<I4s',len(B),b'BIN\0')+B
path=ROOT/'app/src/main/assets/models/can.glb';path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(out)
assert all(len(p['targets'])==4 for p in prims)
print(f'{path}: {len(out)} bytes, {sum(acc[p["indices"]]["count"]//3 for p in prims)} triangles, 4 morph targets')
