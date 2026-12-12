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
                w=1
                if mat==0:
                    w=1+.012*math.sin(5*a+3*t)*math.sin(t)**2+.009*math.cos(11*a-7*t)*math.sin(t)**2
                p.append((cx+rx*x*w,cy+ry*y,cz+rz*z*w));n.append(unit((x/rx,y/ry,z/rz)));uv.append((j/seg,i/rings))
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
    W,T=1024,512;rgb=bytearray(W*T*3);height=[]
    for y in range(T):
        for x in range(W):
            a=math.tau*x/W;t=y/T
            noise=rng.uniform(-6,6); mottling=math.sin(19*a+11*t)+.6*math.sin(43*a-30*t)+.32*math.cos(91*a+83*t)
            if melon:
                wave=math.sin(9*a+1.9*math.sin(15*t)+.5*math.sin(23*a+35*t)+.7*math.sin(3*a+13*t))
                v=max(0,min(1,(wave+.1)*1.7))
                field=math.exp(-((t-.58)/.18)**2-((math.atan2(math.sin(a-2.4),math.cos(a-2.4)))/.44)**2)
                c=(int(26+43*v+36*field+noise+6*mottling),int(64+71*v+15*field+noise+9*mottling),int(20+22*v+noise+4*mottling))
                height.append(.12*mottling+noise*.02)
            else:
                pore=-30 if rng.random()<.12 else 0
                c=(int(222+noise+pore+9*mottling),int(105+noise+pore+8*mottling),int(12+noise*.5+4*mottling))
                height.append(.14*mottling+pore*.035+noise*.02)
            k=3*(y*W+x);rgb[k:k+3]=bytes(max(0,min(255,v)) for v in c)
    def chunk(t,d):return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
    png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>2I5B',W,T,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(b''.join(b'\0'+rgb[y*W*3:(y+1)*W*3] for y in range(T)),9))+chunk(b'IEND',b'')
    image=view(png)
    def image_rgb(data):
        return view(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>2I5B',W,T,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(b''.join(b'\0'+data[y*W*3:(y+1)*W*3] for y in range(T)),9))+chunk(b'IEND',b''))
    nr=bytearray(); fr=bytearray()
    for y in range(T):
        for x in range(W):
            dx=(height[y*W+(x+1)%W]-height[y*W+(x-1)%W])*.38
            dy=(height[((y+1)%T)*W+x]-height[((y-1)%T)*W+x])*.38
            n=unit((-dx,-dy,1))
            nr.extend(round(127.5*(1+v)) for v in n)
            grain=rng.uniform(.58,1)
            fr.extend((round(255*grain),round(255*(.80+.2*grain)),round(255*(.72+.28*grain))))
    normal_image=image_rgb(bytes(nr)); flesh_image=image_rgb(bytes(fr))
    def mat(label,color,rough,coat=0,alpha=None):
        m={'name':label,'doubleSided':True,'pbrMetallicRoughness':{'baseColorFactor':[*color,1 if alpha is None else alpha],'metallicFactor':0,'roughnessFactor':rough}}
        if coat:m['extensions']={'KHR_materials_clearcoat':{'clearcoatFactor':coat,'clearcoatRoughnessFactor':.2}}
        if alpha is not None:m['alphaMode']='BLEND'
        return m
    flesh=(.67,.034,.044) if melon else (.94,.25,.022)
    rind=(.045,.24,.03) if melon else (.93,.23,.015)
    pith=(.74,.85,.48) if melon else (.95,.74,.32)
    mats=[mat('Textured fruit skin',(1,1,1),.65 if melon else .59,.10),mat('Rind',rind,.55),mat('Moist flesh',flesh,.46,.28),mat('Pith',pith,.55),mat('Seeds',(.035,.022,.012) if melon else (.92,.72,.40),.4),mat('Juice',flesh,.20,.65,.65),mat('Wet surface patch',flesh,.19,.7,.55),mat('Stem',(.11,.18,.025),.85)]
    mats[0]['pbrMetallicRoughness']['baseColorTexture']={'index':0}
    mats[0]['normalTexture']={'index':1,'scale':.55 if melon else .8}
    mats[2]['pbrMetallicRoughness']['baseColorTexture']={'index':2}
    whole=mesh('Intact fruit',[sphere(R,H/2,R,H/2,0,64,40),sphere(R*.065,H*.013,R*.065,H*.984,7,16,8)])
    node('WholeFruit',whole,[0,.7305,.10])
    # Disconnected torn sections: rind outside, pale pith, irregular flesh.
    groups=[[],[],[]]; guv=[[],[],[]]; gis=[[],[],[]]
    def tri(m,a,b,c):
        k=len(groups[m]);groups[m].extend((a,b,c));guv[m].extend(((0,0),(1,0),(0,1)));gis[m].extend((k,k+1,k+2))
    def quad(m,a,b,c,d):
        tri(m,a,b,c);tri(m,a,c,d)
    nseg=7 if melon else 9
    bounds=[math.tau*i/nseg+rng.uniform(-.17,.17) for i in range(nseg)]
    bounds.append(bounds[0]+math.tau)
    for i in range(nseg):
        a0=bounds[i]+.022;a1=bounds[i+1]-.022;mid=(a0+a1)/2
        off=R*rng.uniform(.035,.20);ox=off*math.cos(mid);oz=off*math.sin(mid)
        base=rng.uniform(.015,.05)*H;top=rng.uniform(.53,.98)*H
        radial=rng.uniform(.76,1.06)*R;inner=rng.uniform(.10,.30)*R
        k=12
        outer=[];rim=[];fleshline=[];centre=[];bottom=[]
        for j in range(k+1):
            a=a0+(a1-a0)*j/k
            rr=radial*(1+rng.uniform(-.08,.07))
            yy=top*(.83+rng.uniform(-.15,.13))
            def pt(r,y):return (ox+r*math.cos(a),y,oz+r*math.sin(a))
            outer.append(pt(rr,base))
            rim.append(pt(rr,yy*.72))
            fleshline.append(pt(rr*.88,yy))
            centre.append(pt(inner*(1+rng.uniform(-.20,.20)),yy*rng.uniform(.52,.87)))
            bottom.append(pt(inner,base))
        for j in range(k):
            l=j+1
            quad(0,outer[j],outer[l],rim[l],rim[j])
            quad(1,rim[j],rim[l],fleshline[l],fleshline[j])
            a=fleshline[j];b=fleshline[l];c=centre[l];d=centre[j]
            midpt=tuple((a[z]+b[z]+c[z]+d[z])/4 for z in range(3))
            midpt=(midpt[0],min(H*.99,midpt[1]+H*rng.uniform(-.09,.10)),midpt[2])
            tri(2,a,b,midpt);tri(2,b,c,midpt);tri(2,c,d,midpt);tri(2,d,a,midpt)
            quad(2,centre[j],centre[l],bottom[l],bottom[j])
            quad(0,outer[j],bottom[j],bottom[l],outer[l])
        for j in (0,k):
            quad(2,outer[j],rim[j],fleshline[j],centre[j])
            tri(2,outer[j],centre[j],bottom[j])
    ps=[prim(groups[i],guv[i],gis[i],[1,3,2][i]) for i in range(3)]
    for i in range(12 if melon else 8):
        a=i*2.399963;rr=R*rng.uniform(.07,.41)
        ps.append(sphere(R*rng.uniform(.07,.13),H*rng.uniform(.09,.16),R*rng.uniform(.06,.12),H*rng.uniform(.20,.46),2,12,7,rr*math.cos(a),rr*math.sin(a)))
    for i in range(12 if melon else 5):
        a=i*2.399963;rr=R*rng.uniform(.12,.48)
        ps.append(sphere(R*.025,H*.012,R*.042,H*rng.uniform(.33,.55),4,10,6,rr*math.cos(a),rr*math.sin(a)))
    crushed=mesh('Ruptured fruit flesh and rind',ps)
    node('CrushedFruit',crushed,[0,.7305,.10])
    def lump(radius,mat):
        v=[(radius*math.cos(i*math.tau/7)*rng.uniform(.7,1.3),rng.uniform(-.008,.006),radius*math.sin(i*math.tau/7)*rng.uniform(.7,1.3)) for i in range(7)]
        v.extend([(radius*.12,radius*.68,0),(-radius*.16,-radius*.43,0)])
        ix=[]
        for i in range(7):ix.extend((i,(i+1)%7,7,(i+1)%7,i,8))
        return prim(v,[(i/9,.5) for i in range(9)],ix,mat)
    pulp=mesh('Pulp',[lump(.019,2)])
    rindchunk=mesh('Rind piece',[lump(.023,1),lump(.016,3)])
    juice=mesh('Juice drop',[sphere(.006,.009,.006,0,5,10,6)])
    wet=mesh('Wet decal',[patch(.080,0,6,3)])
    for i in range(68):node('Effect'+str(i), (rindchunk if i%4==0 else pulp) if i<24 else juice if i<56 else wet)
    while len(B)%4:B.append(0)
    doc={'asset':{'version':'2.0','generator':'Hydraulic procedural fruit'},'scene':0,'scenes':[{'nodes':list(range(len(nodes)))}],'nodes':nodes,'meshes':meshes,'materials':mats,'images':[{'bufferView':v,'mimeType':'image/png'} for v in (image,normal_image,flesh_image)],'textures':[{'source':i,'sampler':0} for i in range(3)],'samplers':[{'magFilter':9729,'minFilter':9987,'wrapS':10497,'wrapT':33071}],'extensionsUsed':['KHR_materials_clearcoat'],'buffers':[{'byteLength':len(B)}],'bufferViews':views,'accessors':acc}
    j=json.dumps(doc,separators=(',',':')).encode();j+=b' '*((-len(j))%4)
    out=struct.pack('<4sII',b'glTF',2,28+len(j)+len(B))+struct.pack('<I4s',len(j),b'JSON')+j+struct.pack('<I4s',len(B),b'BIN\0')+B
    path=ROOT/'app/src/main/assets/models'/ (name+'.glb');path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(out)
    assert len(nodes)==70
    print(f'{path}: {len(out)} bytes, 68 effect slots')
generate('melon',.44,.225,True)
generate('orange',.32,.165,False)
