"""Original procedural Foley, 44.1 kHz mono PCM WAV (no licensed samples)."""
import math, random, wave, struct, pathlib
ROOT=pathlib.Path(__file__).resolve().parents[1]/'app/src/main/assets/audio'
ROOT.mkdir(parents=True,exist_ok=True)
SR=44100
rng=random.Random(86)
def save(name,duration,fn,loop=False):
    n=int(duration*SR); out=[]; low=0.; prev=0.
    for i in range(n):
        t=i/SR; white=rng.uniform(-1,1);low=.91*low+.09*white;high=white-prev;prev=white
        v=fn(t,white,low,high)
        if not loop:v*=min(1,t/.003,(duration-t)/.018)
        out.append(int(32767*max(-.94,min(.94,v))))
    with wave.open(str(ROOT/(name+'.wav')),'wb') as w:
        w.setparams((1,2,SR,0,'NONE','not compressed'));w.writeframes(struct.pack('<'+'h'*n,*out))
    print(name,len(out))
def s(t,h):return math.sin(math.tau*t*h)
def env(t,at,decay):return math.exp(-(t-at)*decay) if t>=at else 0
save('motor',2,lambda t,w,l,h:.20*s(t,60)+.11*s(t,120)+.08*s(t,180)+.035*s(t,420)*(1+.5*s(t,4))+.018*s(t,780),True)
save('contact',.28,lambda t,w,l,h:(.55*s(t,155)+.25*s(t,490)+.13*h)*env(t,0,23))
save('relief',.45,lambda t,w,l,h:(.23*h+.23*l+.06*s(t,800))*env(t,0,8))
save('metal',.9,lambda t,w,l,h:sum(env(t,a,24)*(.24*h+.12*s(t,280+900*a)+.11*s(t,1460-520*a)) for a in (0,.08,.17,.29,.47,.61))+.12*l*env(t,0,4))
save('glass',1.05,lambda t,w,l,h:sum(env(t,a,30+30*a)*(.17*h+.09*s(t,2650+1900*a)+.07*s(t,5400-1200*a)) for a in (0,.025,.06,.12,.18,.27,.39,.55,.72)))
save('fruit',.95,lambda t,w,l,h:sum(env(t,a,18)*(.36*l+.08*h+.14*s(t,115-50*a)) for a in (0,.07,.19,.34,.51))+.19*l*env(t,0,3))
