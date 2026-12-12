"""Download CC0 source assets on CI. Fail loudly if the required assets cannot be verified."""
import json, pathlib, urllib.request, time, hashlib
ROOT=pathlib.Path(__file__).resolve().parents[1]
OUT=ROOT/'.tools/real-assets';OUT.mkdir(parents=True,exist_ok=True)
def fetch(url):
    for i in range(3):
        try:
            req=urllib.request.Request(url,headers={'User-Agent':'HydraulicPress/0.7 asset pipeline'})
            with urllib.request.urlopen(req,timeout=45) as r:return r.read()
        except Exception:
            if i==2:raise
            time.sleep(2**i)
def save(name,url,kind):
    path=OUT/name
    data=fetch(url)
    if kind=='glb':assert data[:4]==b'glTF',name
    elif kind=='hdr':assert data.startswith((b'#?RADIANCE',b'#?RGBE')),name
    elif kind=='jpg':assert data[:2]==b'\xff\xd8',name
    path.write_bytes(data)
    print(name,len(data),hashlib.sha256(data).hexdigest())
    return path
for name,hash_ in [('melon','1bb995322de609b8f4f2dd6ff78be1c56e4518681e6b6cadffebbfa1b97661d7'),('orange','f39c95417d1f521645b0c47102aa764da7629bf46a1179adfda3ae8d5010219f')]:
    save(name+'.glb','https://cdn.mint.gg/owned-artifacts/'+hash_,'glb')
def files(asset):return json.loads(fetch('https://api.polyhaven.com/files/'+asset))
def choose(data,key,res,ext):
    return data[key][res][ext]['url']
d=files('machine_shop_02')
save('workshop.hdr',choose(d,'hdri','1k','hdr'),'hdr')
# The blue plate has a packed AO/roughness/metal map, not a separate
# metal download. Resolve aliases and direct CDN paths; validate every map.
from PIL import Image
asset='blue_metal_plate'
d=files(asset)
print('Texture API map keys:',list(d))
def map_file(key,aliases,required=True):
    candidates=[]
    for alias in aliases:
        try:
            entry=d[alias]['1k']
            for fmt in ('jpg','jpeg','png'):
                if fmt in entry:candidates.append(entry[fmt]['url'])
        except (KeyError,TypeError):pass
    for alias in aliases:
        candidates.append(f'https://dl.polyhaven.org/file/ph-assets/Textures/jpg/1k/{asset}/{asset}_{alias}_1k.jpg')
    import io
    for url in dict.fromkeys(candidates):
        try:
            raw=fetch(url)
            with Image.open(io.BytesIO(raw)) as im:
                im.load();im=im.convert('RGB')
                assert min(im.size)>=256
                im.save(OUT/('paint_'+key+'.jpg'),quality=96)
            print(key,'OK',url,len(raw))
            return True
        except Exception as e:print(key,'candidate unavailable:',url,str(e))
    if required:raise RuntimeError('No verified source map for '+key)
    return False
map_file('diff',('diff','diffuse','albedo','basecolor','base_color'))
map_file('nor_gl',('nor_gl','normal_gl','normal'))
packed=map_file('arm',('arm','orm','ao_rough_metal'),False)
if packed:
    with Image.open(OUT/'paint_arm.jpg') as im:
        _,rough,metal=im.convert('RGB').split()
        rough.save(OUT/'paint_rough.jpg',quality=97)
        metal.save(OUT/'paint_metal.jpg',quality=97)
else:
    map_file('rough',('rough','roughness'))
    if not map_file('metal',('metal','metallic','metalness'),False):
        # Painted surface is dielectric; use zero metalness only if the
        # optional packed and separate metal maps are both unavailable.
        with Image.open(OUT/'paint_rough.jpg') as im:
            Image.new('L',im.size,0).save(OUT/'paint_metal.jpg')
        print('No metal map; using dielectric paint metalness = 0')
