"""Original procedural HDR studio; RGBE Radiance output, standard library only."""
import math, sys
W,H=512,256
panels=[(-0.9,0.30,0.23,0.53,7.5,(1,.94,.87)),(0.95,.22,.17,.65,6,(.80,.90,1)),(2.75,.35,.38,.45,4,(.85,.92,1)),(0,1.10,.85,.25,5,(1,1,1))]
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
            rgb=[.10+.14*max(0,math.sin(lat))]*3
            for a,b,wa,wb,power,c in panels:
                d=math.atan2(math.sin(lon-a),math.cos(lon-a))
                s=math.exp(-((d/wa)**8+((lat-b)/wb)**8))*power
                for i in range(3):rgb[i]+=s*c[i]
            row.append(rgbe(rgb))
        f.write(bytes([2,2,W>>8,W&255]))
        for c in range(4):
            for start in range(0,W,128):
                chunk=bytes(p[c] for p in row[start:start+128]); f.write(bytes([len(chunk)])+chunk)
