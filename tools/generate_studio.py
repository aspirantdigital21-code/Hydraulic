"""Original procedural HDR studio; RGBE Radiance output, standard library only."""
import math, sys
W,H=1024,512
panels=[(-.78,.36,.37,.57,4.0,(1,.95,.89)),(.95,.20,.14,.58,2.5,(.88,.94,1)),(2.75,.35,.30,.44,1.4,(.90,.95,1)),(0,1.10,.78,.24,3.2,(1,1,1))]
def rgbe(rgb):
    m=max(rgb)
    if m<1e-32:return bytes(4)
    f,e=math.frexp(m); scale=f*256/m
    return bytes([min(255,int(v*scale)) for v in rgb]+[e+128])
with open(sys.argv[1],'wb') as f:
    f.write(f'#?RADIANCE\nFORMAT=32-bit_rle_rgbe\n\n-Y {H} +X {W}\n'.encode())
    for y in range(H):
        lat=math.pi*(.5-(y+.5)/H); row=[]
        for x in range(W):
            lon=2*math.pi*((x+.5)/W-.5)
            rgb=[.055+.11*max(0,math.sin(lat))+.022*math.cos(lon*5)**2]*3
            for a,b,wa,wb,power,c in panels:
                d=math.atan2(math.sin(lon-a),math.cos(lon-a))
                s=math.exp(-((d/wa)**4+((lat-b)/wb)**4))*power
                for i in range(3):rgb[i]+=s*c[i]
            row.append(rgbe(rgb))
        f.write(bytes([2,2,W>>8,W&255]))
        for c in range(4):
            for start in range(0,W,127):
                chunk=bytes(p[c] for p in row[start:start+127]); f.write(bytes([len(chunk)])+chunk)
