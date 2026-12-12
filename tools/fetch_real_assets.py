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
d=files('blue_metal_plate')
for key in ('diff','nor_gl','rough','metal'):
    # Poly Haven's actual API uses the asset's published map keys.
    save('paint_'+key+'.jpg',choose(d,key,'1k','jpg'),'jpg')
