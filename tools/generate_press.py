"""Original press GLB with named animated pivots and test block. Standard library only."""
import math, struct, json, zlib, random, pathlib
ROOT=pathlib.Path(__file__).resolve().parents[1]
blob=bytearray(); views=[]; accessors=[]; meshes=[]; nodes=[]; materials=[]; images=[]; textures=[]
def align():
    while len(blob)%4:blob.append(0)
def view(data,target=None):
    align(); i=len(views); v={'buffer':0,'byteOffset':len(blob),'byteLength':len(data)}
    if target:v['target']=target
    views.append(v);blob.extend(data);return i
def accessor(data,kind,component,target):
    n={'SCALAR':1,'VEC2':2,'VEC3':3}[kind]; flat=[v for item in data for v in (item if n>1 else [item])]
    fmt={5126:'f',5125:'I'}[component]; a={'bufferView':view(struct.pack('<'+fmt*len(flat),*flat),target),'componentType':component,'count':len(data),'type':kind}
    if kind=='VEC3' and target==34962:a.update(min=[min(p[j] for p in data) for j in range(n)],max=[max(p[j] for p in data) for j in range(n)])
    accessors.append(a);return len(accessors)-1
def png(w,h,pixels):
    def chunk(t,d):return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
    return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>2I5B',w,h,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(b''.join(b'\0'+pixels[y*w*3:(y+1)*w*3] for y in range(h)),9))+chunk(b'IEND',b'')
def rough_texture(name,rough,metal,brushed):
    rng=random.Random(73+len(textures)); w=h=256; pixels=bytearray()
    streak=[rng.uniform(-.035,.035) for _ in range(w)]
    for y in range(h):
        for x in range(w):
            noise=rng.uniform(-.012,.012)+(streak[x] if brushed else 0)
            r=max(.03,min(.98,rough+noise));pixels.extend((255,round(r*255),round(metal*255)))
    images.append({'name':name,'mimeType':'image/png','bufferView':view(png(w,h,bytes(pixels)))})
    textures.append({'source':len(images)-1,'sampler':0});return len(textures)-1
def mat(name,color,metal,rough,brush=False,coat=0):
    p={'baseColorFactor':[*color,1],'metallicFactor':metal,'roughnessFactor':rough}
    if brush:
        p.update(metallicFactor=1,roughnessFactor=1,metallicRoughnessTexture={'index':rough_texture(name,rough,metal,True)})
    m={'name':name,'pbrMetallicRoughness':p}
    if coat:m['extensions']={'KHR_materials_clearcoat':{'clearcoatFactor':coat,'clearcoatRoughnessFactor':.22}}
    materials.append(m);return len(materials)-1
paint=mat('Graphite blue powder coat',(.035,.075,.10),.18,.37,coat=.35)
steel=mat('Brushed stainless steel',(.66,.69,.72),1,.28,True)
chrome=mat('Polished chrome',(.79,.82,.86),1,.18,True)
black=mat('Rubber and seals',(.017,.019,.021),0,.77)
bed=mat('Machined anvil and bed',(.47,.49,.52),.93,.24,True)
wall=mat('Studio matte charcoal',(.015,.020,.028),0,.91)
white=mat('Gauge ivory',(.83,.83,.75),0,.54)
red=mat('Gauge red needle',(.65,.018,.012),.1,.39)
bolt=mat('Black oxide steel',(.095,.11,.12),.88,.36)
testmat=mat('Amber calibration elastomer',(.46,.19,.035),0,.46)

def mesh(name,p,n,uv,ix,m,translation=(0,0,0),rotation=None):
    prim={'attributes':{'POSITION':accessor(p,'VEC3',5126,34962),'NORMAL':accessor(n,'VEC3',5126,34962),'TEXCOORD_0':accessor(uv,'VEC2',5126,34962)},'indices':accessor(ix,'SCALAR',5125,34963),'material':m}
    meshes.append({'name':name,'primitives':[prim]});node={'name':name,'mesh':len(meshes)-1,'translation':list(translation)}
    if rotation:node['rotation']=rotation
    nodes.append(node);return len(nodes)-1

def box(name,c,d,m):
    a,b,k=[v/2 for v in d];p=[];n=[];uv=[];ix=[]
    # Each face uses two in-plane vectors whose cross product is the outward normal.
    for center,u,v,norm in [((a,0,0),(0,0,-k),(0,b,0),(1,0,0)),((-a,0,0),(0,0,k),(0,b,0),(-1,0,0)),((0,b,0),(a,0,0),(0,0,-k),(0,1,0)),((0,-b,0),(a,0,0),(0,0,k),(0,-1,0)),((0,0,k),(a,0,0),(0,b,0),(0,0,1)),((0,0,-k),(-a,0,0),(0,b,0),(0,0,-1))]:
        off=len(p)
        for s,t in [(-1,-1),(1,-1),(1,1),(-1,1)]:p.append(tuple(center[j]+s*u[j]+t*v[j] for j in range(3)));n.append(norm);uv.append(((s+1)/2,(t+1)/2))
        ix.extend(off+i for i in [0,1,2,0,2,3])
    return mesh(name,p,n,uv,ix,m,c)
def lathe(name,c,profile,m,segments=64,rotation=None):
    # Profile (radius,y), ordered from lower cap outwards and up to upper cap.
    p=[];n=[];uv=[];ix=[]
    for i,(r,y) in enumerate(profile):
        if i==0:dr=profile[1][0]-r;dy=profile[1][1]-y
        elif i==len(profile)-1:dr=r-profile[i-1][0];dy=y-profile[i-1][1]
        else:
            a=(r-profile[i-1][0],y-profile[i-1][1]);b=(profile[i+1][0]-r,profile[i+1][1]-y)
            la=math.hypot(*a);lb=math.hypot(*b);dr=a[0]/la+b[0]/lb;dy=a[1]/la+b[1]/lb
        l=math.hypot(dr,dy)
        for j in range(segments+1):
            t=2*math.pi*j/segments;co=math.cos(t);si=math.sin(t)
            p.append((r*co,y,r*si));n.append((dy/l*co,-dr/l,dy/l*si));uv.append((j/segments,i/(len(profile)-1)))
    for i in range(len(profile)-1):
        for j in range(segments):
            a=i*(segments+1)+j;b=a+segments+1
            if profile[i+1][0]>0:ix.extend((a,b,b+1))
            if profile[i][0]>0:ix.extend((a,b+1,a+1))
    return mesh(name,p,n,uv,ix,m,c,rotation)
def cyl(name,c,r,h,m,seg=64,rot=None):
    e=min(.012,r*.15,h*.15); y=h/2
    return lathe(name,c,[(0,-y),(r-e,-y),(r,-y+e),(r,y-e),(r-e,y),(0,y)],m,seg,rot)
def hose(name,points,r,m):
    # Circular tube swept along a planar path in XY at fixed Z.
    p=[];n=[];uv=[];ix=[];sides=12
    for i,c in enumerate(points):
        a=points[max(0,i-1)];b=points[min(len(points)-1,i+1)];dx=b[0]-a[0];dy=b[1]-a[1];l=math.hypot(dx,dy);u=(-dy/l,dx/l,0)
        for j in range(sides+1):
            t=2*math.pi*j/sides;v=(u[0]*math.cos(t),u[1]*math.cos(t),math.sin(t));p.append(tuple(c[k]+r*v[k] for k in range(3)));n.append(v);uv.append((j/sides,i/(len(points)-1)))
    for i in range(len(points)-1):
        for j in range(sides):
            a=i*(sides+1)+j;b=a+sides+1;ix.extend((a,a+1,b+1,a,b+1,b))
    return mesh(name,p,n,uv,ix,m)
# The press uses meters, Y up, +Z front. Phase 2 calibration block only.
box('Studio floor',(0,-.08,0),(18,.15,18),wall)
box('Studio rear wall',(0,5.9,-2.5),(22,12,.12),wall)
for side in (-1,1):
    x=side*.91
    box(f'Foot {side}',(x,.10,0),(.46,.20,1.45),paint)
    box(f'Upright {side}',(x,1.64,-.28),(.26,2.92,.38),paint)
    box(f'Upright face {side}',(x,1.64,-.068),(.16,2.78,.048),bolt)
    for y in (.40,.67,2.76,2.98):
        cyl(f'Frame bolt {side} {y}',(x,y,-.032),.045,.036,steel,12,[math.sin(math.pi/4),0,0,math.cos(math.pi/4)])
box('Lower H crossbeam',(0,.30,-.16),(2.10,.30,.64),paint)
box('Upper H crossbeam',(0,2.94,-.15),(2.10,.34,.70),paint)
box('Machined bed plate',(0,.48,.03),(1.75,.15,1.20),bed)
cyl('Anvil base',(0,.62,.10),.60,.18,steel)
cyl('Anvil polished face',(0,.718,.10),.575,.025,bed)
cyl('Cylinder top flange',(0,2.72,.10),.42,.13,bolt)
cyl('Cylinder body',(0,2.43,.10),.35,.52,steel)
cyl('Cylinder bottom collar',(0,2.13,.10),.39,.12,steel)
cyl('Rod seal',(0,2.055,.10),.21,.06,black)
cyl('RamRod',(0,1.85,.10),.155,.42,chrome)
cyl('Ram coupling',(0,1.63,.10),.30,.11,steel)
lathe('RamPlaten',(0,1.48,.10),[(0,-.105),(.47,-.105),(.50,-.075),(.50,.07),(.46,.105),(0,.105)],chrome)
for j in range(8):
    t=math.tau*j/8;cyl(f'Flange cap screw {j}',(.35*math.cos(t),2.79,.10+.35*math.sin(t)),.035,.04,bolt,12)
for side in (-1,1):
    points=[]
    for i in range(31):
        t=i/30;points.append((side*(.32+.42*math.sin(t*math.pi/2)),2.56+.23*math.sin(t*math.pi)-.53*t,-.07))
    hose(f'Hydraulic hose {side}',points,.035,black)
# Gauge dial and centered rotating pointer pivot.
rot=[math.sin(math.pi/4),0,0,math.cos(math.pi/4)]
cyl('Gauge case',(.68,2.54,.26),.145,.09,chrome,48,rot)
cyl('Gauge dial',(.68,2.54,.31),.126,.012,white,48,rot)
for i in range(11):
    a=math.radians(-140+i*28);r=.103;x=.68+r*math.sin(a);y=2.54+r*math.cos(a)
    q=box(f'Gauge tick {i}',(x,y,.320),(.008,.023,.003),black);nodes[q]['rotation']=[0,0,-math.sin(a/2),math.cos(a/2)]
needle=box('Gauge needle',(0,.044,0),(.009,.088,.004),red)
nodes.append({'name':'GaugePivot','translation':[.68,2.54,.326],'children':[needle]})
cyl('Gauge hub',(.68,2.54,.328),.015,.006,bolt,24,rot)
box('TestBlock',(0,.8905,.10),(.42,.32,.42),testmat)
# Parent moving ram components at a common pivot.
moving=[i for i,n in enumerate(nodes) if n['name'] in ('RamRod','Ram coupling','RamPlaten')]
nodes.append({'name':'RamAssembly','children':moving});root=[i for i in range(len(nodes)) if i not in moving and i!=needle]
align();doc={'asset':{'version':'2.0','generator':'Hydraulic Press original geometry generator'},'scene':0,'scenes':[{'nodes':root}], 'nodes':nodes,'meshes':meshes,'materials':materials,'buffers':[{'byteLength':len(blob)}],'bufferViews':views,'accessors':accessors,'images':images,'textures':textures,'samplers':[{'magFilter':9729,'minFilter':9987,'wrapS':10497,'wrapT':10497}],'extensionsUsed':['KHR_materials_clearcoat']}
j=json.dumps(doc,separators=(',',':')).encode();j+=b' '*((-len(j))%4);out=struct.pack('<4sII',b'glTF',2,12+8+len(j)+8+len(blob))+struct.pack('<I4s',len(j),b'JSON')+j+struct.pack('<I4s',len(blob),b'BIN\0')+blob
path=ROOT/'app/src/main/assets/models/press.glb';path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(out)
print(f'{path.name}: {len(nodes)} nodes, {len(meshes)} meshes, {sum(accessors[p["primitives"][0]["indices"]]["count"]//3 for p in meshes)} triangles, {len(out)} bytes')
