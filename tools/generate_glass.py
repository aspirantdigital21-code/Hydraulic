"""Procedural empty green glass bottle, reusable shard meshes and dust.
All geometry authored here, no external dependencies. Units metres.
"""
import math, struct, json, pathlib, random
ROOT=pathlib.Path(__file__).resolve().parents[1]
B=bytearray(); views=[]; acc=[]; meshes=[]; nodes=[]
def view(data,target):
    while len(B)%4:B.append(0)
    views.append(dict(buffer=0,byteOffset=len(B),byteLength=len(data),target=target))
    B.extend(data);return len(views)-1
def accessor(vals,kind,ct=5126,target=34962):
    flat=[x for v in vals for x in ([v] if kind=='SCALAR' else v)]
    a=dict(bufferView=view(struct.pack('<'+('f' if ct==5126 else 'I')*len(flat),*flat),target),componentType=ct,count=len(vals),type=kind)
    if kind=='VEC3':a.update(min=[min(v[i] for v in vals) for i in range(3)],max=[max(v[i] for v in vals) for i in range(3)])
    acc.append(a);return len(acc)-1
def norm(v):
    l=math.sqrt(sum(x*x for x in v));return tuple(x/l for x in v) if l>1e-12 else (0,1,0)
def sub(a,b):return tuple(x-y for x,y in zip(a,b))
def cross(a,b):return (a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0])
def primitive(p,n,ix,material):
    return {'attributes':{'POSITION':accessor(p,'VEC3'),'NORMAL':accessor(n,'VEC3')},'indices':accessor(ix,'SCALAR',5125,34963),'material':material}
def lathe(profile,material,segments=72):
    p=[]; n=[]; ix=[]
    for i,(r,y) in enumerate(profile):
        if i==0: dr=profile[1][0]-r;dy=profile[1][1]-y
        elif i==len(profile)-1:dr=r-profile[i-1][0];dy=y-profile[i-1][1]
        else:
            a=norm((r-profile[i-1][0],y-profile[i-1][1]));b=norm((profile[i+1][0]-r,profile[i+1][1]-y));dr=a[0]+b[0];dy=a[1]+b[1]
        for j in range(segments+1):
            a=math.tau*j/segments;co=math.cos(a);si=math.sin(a)
            p.append((r*co,y,r*si));n.append(norm((dy*co,-dr,dy*si)))
    for i in range(len(profile)-1):
        for j in range(segments):
            a=i*(segments+1)+j;b=a+segments+1
            if profile[i+1][0]>0:ix.extend((a,b,b+1))
            if profile[i][0]>0:ix.extend((a,b+1,a+1))
    return primitive(p,n,ix,material)
# Continuous hollow cross section: outer wall up, rolled lip, inner wall down.
profile=[(0,.014),(.075,.004),(.109,.004),(.123,.013),(.128,.035),(.128,.075),(.126,.28),(.123,.355),(.115,.39),(.092,.415),(.065,.443),(.047,.47),(.044,.535),(.052,.542),(.055,.554),(.055,.568),(.050,.580),(.034,.580),(.031,.572),(.034,.54),(.034,.475),(.055,.439),(.085,.406),(.110,.375),(.115,.34),(.118,.075),(.113,.042),(.09,.032),(0,.032)]
glass=lathe(profile,0)
# Darker green thick-base ridge, raised shoulder ring, neck ring.
rings=[lathe([(.127,.045),(.130,.047),(.130,.052),(.128,.055)],1),
       lathe([(.122,.35),(.125,.353),(.124,.359),(.122,.362)],1),
       lathe([(.045,.523),(.049,.526),(.049,.532),(.045,.535)],1)]
meshes.append({'name':'Hollow bottle','primitives':[glass]+rings})
nodes.append({'name':'Bottle','mesh':0,'translation':[0,.7305,.10]})
def faceted(verts,faces,material):
    p=[];n=[];ix=[]
    for a,b,c in faces:
        no=norm(cross(sub(verts[b],verts[a]),sub(verts[c],verts[a])))
        start=len(p);p.extend((verts[a],verts[b],verts[c]));n.extend([no]*3);ix.extend((start,start+1,start+2))
    return primitive(p,n,ix,material)
rng=random.Random(42)
# Irregular triangular prisms: finite thickness and bright edge faces.
for i in range(8):
    a=.010+rng.random()*.012;b=.012+rng.random()*.009;h=.0018
    v=[(-a,-h,-b*.65),(a,-h,-b*.45),(-a*.25,-h,b),(-a,h,-b*.65),(a,h,-b*.45),(-a*.25,h,b)]
    broad=[(0,1,2),(3,5,4)]
    edges=[(0,3,4),(0,4,1),(1,4,5),(1,5,2),(2,5,3),(2,3,0)]
    meshes.append({'name':'Shard'+str(i),'primitives':[faceted(v,broad,2),faceted(v,edges,1)]})
v=[(.004,0,0),(-.004,0,0),(0,.004,0),(0,-.004,0),(0,0,.004),(0,0,-.004)]
faces=[(2,0,4),(2,4,1),(2,1,5),(2,5,0),(3,4,0),(3,1,4),(3,5,1),(3,0,5)]
meshes.append({'name':'Dust mote','primitives':[faceted(v,faces,3)]})
for i in range(64):nodes.append({'name':'Fragment'+str(i),'mesh':1+i%8 if i<48 else 9})
materials=[
 {'name':'Green translucent bottle','alphaMode':'BLEND','doubleSided':True,'pbrMetallicRoughness':{'baseColorFactor':[.035,.34,.12,.56],'metallicFactor':.12,'roughnessFactor':.13},'extensions':{'KHR_materials_clearcoat':{'clearcoatFactor':1,'clearcoatRoughnessFactor':.09}}},
 {'name':'Thick green glass edges','doubleSided':True,'pbrMetallicRoughness':{'baseColorFactor':[.09,.48,.22,1],'metallicFactor':.35,'roughnessFactor':.19}},
 {'name':'Translucent shard faces','alphaMode':'BLEND','doubleSided':True,'pbrMetallicRoughness':{'baseColorFactor':[.13,.55,.28,.76],'metallicFactor':.18,'roughnessFactor':.12}},
 {'name':'Glass dust','alphaMode':'BLEND','doubleSided':True,'pbrMetallicRoughness':{'baseColorFactor':[.63,.79,.68,.46],'metallicFactor':0,'roughnessFactor':.8}}]
while len(B)%4:B.append(0)
doc={'asset':{'version':'2.0','generator':'Hydraulic glass generator'},'scene':0,'scenes':[{'nodes':list(range(len(nodes)))}],'nodes':nodes,'meshes':meshes,'materials':materials,'extensionsUsed':['KHR_materials_clearcoat'],'buffers':[{'byteLength':len(B)}],'bufferViews':views,'accessors':acc}
j=json.dumps(doc,separators=(',',':')).encode();j+=b' '*((-len(j))%4)
out=struct.pack('<4sII',b'glTF',2,28+len(j)+len(B))+struct.pack('<I4s',len(j),b'JSON')+j+struct.pack('<I4s',len(B),b'BIN\0')+B
path=ROOT/'app/src/main/assets/models/glass.glb';path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(out)
assert len(nodes)==65 and len(meshes)==10
print(f'{path}: {len(out)} bytes, 48 shard nodes, 16 dust nodes')
