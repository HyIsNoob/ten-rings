"""Ten Rings: beds that never stop, one power source that keeps growing, few but heavy hits.
Run from project root, then master.py. FILM is what the video hears; the rest of the tail
belongs to the crater and only plays in the world."""
import json,sys,subprocess,hashlib
from pathlib import Path
import numpy as np
from scipy import signal
from scipy.io import wavfile
R=48000
b=Path('work/audio17')
kit=Path(__file__).resolve().parent
b.mkdir(exist_ok=True,parents=True)
bank=json.loads((kit/'bank.json').read_text(encoding='utf8'))
cache={}
rng=np.random.default_rng(151028)
FILM=1027*1600
N=FILM+7*R
mix=np.zeros((N,2))
send=np.zeros_like(mix)
low=np.zeros_like(mix)
rock=np.zeros_like(mix)
beds=np.zeros_like(mix)
log=[]
def read(n):
    if n not in cache:
        src=bank[str(n)]
        assert src['license']=='CC0 1.0'
        f=b/f"{n}-{src['sha256'][:10]}.pcm"
        if not f.exists():
            path=kit/src['file']
            assert hashlib.sha256(path.read_bytes()).hexdigest()==src['sha256'],path
            subprocess.run(['ffmpeg','-loglevel','error','-i',path,'-t','30','-ac','2','-ar','48000','-f','f32le',str(f)],check=True)
        cache[n]=np.fromfile(f,'<f4').reshape(-1,2)
    return cache[n]

def db(x):return 10**(x/20)
def filt(x,hz,kind='highpass',order=2):
    return signal.sosfilt(signal.butter(order,hz,btype=kind,fs=R,output='sos'),x,axis=0)
def emit(role,n,t,d,level,offset=0,speed=1,pan=0,hp=65,lp=15500,attack=.006,tail=.09,wet=.22,reverse=False,mod=None,rocky=False):
    # d is output length. 'level' references the loudest 40 ms, not the entire source.
    src=read(n)
    y=np.arange(round(d*R))/R
    rate=np.interp(y,[0,d],speed) if isinstance(speed,tuple) else np.full_like(y,speed)
    track=(np.cumsum(rate)-rate[0])+round(offset*R)
    track=track[track<len(src)-1]
    if reverse:track=track[::-1]
    m=min(len(track),N-round(t*R))
    assert m>480,(role,n,t,m)
    y=y[:m]
    track=track[:m]
    a=track.astype(int)
    x=src[a]+(src[a+1]-src[a])*(track-a)[:,None]
    x=filt(filt(x,hp),lp,'lowpass')
    dur=m/R
    env=np.minimum(1,y/attack)*np.minimum(1,(dur-y)/tail)
    env=.5-.5*np.cos(np.pi*env)
    x*=env[:,None]
    w=min(m,1920)
    energy=np.cumsum(np.r_[0,np.mean(x*x,axis=1)])
    ref=np.sqrt(np.max(energy[w:]-energy[:-w])/w)
    assert ref>1e-6,(role,n)
    x*=db(level)/ref
    pos=np.interp(y,[0,d],pan) if isinstance(pan,tuple) else np.full_like(y,pan)
    if mod:
        amp,shift=mod(y)
        x*=amp[:,None]
        pos+=shift
    pos=np.clip(pos,-.96,.96)
    x*=np.sqrt(1+pos[:,None]*[-1,1])
    i=round(t*R)
    (rock if rocky else mix)[i:i+m]+=x
    send[i:i+m]+=x*wet
    log.append(dict(time=round(t,5),role=role,source=n,offset=offset,rate=speed,length=round(dur,5),db=level,pan=pan,reverse=reverse,hz=[hp,lp]))

def secs(f):return float(np.interp(f,[0,36,71,216,331,385,497,539,727,1018,1085,1152,1410],[0,83,118,216,311,348,410,463,534,671,698,769,1027])/30)
CLOCK=np.arange(N)/R
def noise(n,lo,hi,seed,channels=2):
    x=np.random.default_rng(seed).normal(size=(n,channels))
    return filt(filt(x,lo),hi,'lowpass')
def unit(x):return x/np.sqrt((x*x).mean()+1e-12)
def bed(role,n,points,hp,lp,speed=1,grain=7.5,skip=0,gust=0,wet=.12):
    """An endless recording: overlapping long pieces, two different ones left and right."""
    src=read(n)[round(skip*R):]
    t0,t1=points[0][0],points[-1][0]
    a,m=round(t0*R),min(N,round(t1*R))-round(t0*R)
    out=np.zeros((m,2))
    g=min(round(grain*R),int(len(src)/speed)-R//10)
    fade=g//3
    w=np.ones(g);w[:fade]=np.sin(np.linspace(0,np.pi/2,fade));w[-fade:]=np.cos(np.linspace(0,np.pi/2,fade))
    for side in (0,1):
        at=-round(rng.uniform(0,.5)*g)
        while at<m:
            room=len(src)-int(g*speed)-2
            i=np.arange(g)*speed+rng.uniform(0,max(1,room))
            j=i.astype(int)
            x=(src[j]+(src[j+1]-src[j])*(i-j)[:,None])*w[:,None]
            if side:x=x[:,::-1]
            p,q=max(0,at),min(m,at+g)
            out[p:q]+=x[p-at:q-at]*([1,.35] if side==0 else [.35,1])
            at+=g-fade
    out=unit(filt(filt(out,hp),lp,'lowpass'))
    y=CLOCK[a:a+m]
    level=db(np.interp(y,[p[0] for p in points],[p[1] for p in points]))
    if gust:
        slow=unit(noise(m,.05,.32,n%9973+round(t0*10),2))
        level=level[:,None]*db(np.clip(slow,-2,2)*gust)
    else:level=level[:,None]
    edge=np.minimum(1,np.minimum(y-y[0],y[-1]-y)/.35)[:,None]
    out*=level*edge
    beds[a:a+m]+=out;send[a:a+m]+=out*wet
    log.append(dict(time=round(t0,5),role=role,source=n,length=round(m/R,3),db=max(p[1] for p in points),bed=True,hz=[hp,lp]))
def put(bus,role,x,t,level,wet=0,peak=.04):
    w=round(peak*R);e=np.cumsum(np.r_[0,(x*x).mean(1)]);x=x*db(level)/np.sqrt((e[w:]-e[:-w]).max()/w)
    i=round(t*R);m=min(len(x),N-i);bus[i:i+m]+=x[:m]
    if wet:send[i:i+m]+=x[:m]*wet
    log.append(dict(time=round(t,5),role=role,source='mix.py',length=round(m/R,3),db=level))
def boom(t,level,size=1,top=104,floor=35,wet=.16):
    """The hit felt in the chest: a falling membrane, its overtones and the air it shoves."""
    n=round((1.1+1.5*size)*R);y=np.arange(n)/R
    f=floor+(top-floor)*np.exp(-y*15/size)+22*np.exp(-y*90)
    p=2*np.pi*np.cumsum(f)/R
    x=np.sin(p)*np.exp(-y*2.5/size)+.42*np.sin(1.59*p+.3)*np.exp(-y*6.5/size)+.25*np.sin(2.14*p)*np.exp(-y*10/size)
    x=np.tanh(2.1*x)*np.minimum(1,y/.0016)*np.minimum(1,(n/R-y)/.4)
    skin=filt(filt(np.random.default_rng(round(t*1000)).normal(size=n),190),1500,'lowpass')*np.exp(-y*34/size)
    x=np.repeat((x+.8*skin)[:,None],2,1)
    put(low,'great drum',x,t,level,wet)

# ---- 1. The place. Something is always sounding, and it always goes somewhere.
burst=769/30
lock=secs(628)
start=secs(125)
hush=burst-.34
bed('height',735350,[(0,-46),(2,-41),(7.2,-39),(11.6,-38),(15.4,-41),(18,-48),(hush,-50)],70,900,.72,9,gust=1.2,wet=.05)
bed('sky chamber',864689,[(0,-29),(2.2,-23.5),(7.2,-23.5),(11.6,-23),(16.6,-24),(22.4,-22),(hush,-19.5)],40,420,.92,9.5,wet=.1)
bed('open sea',376801,[(14.9,-48),(15.5,-30),(17,-29),(19.2,-36),(hush,-40)],60,1900,.8,8,gust=1)
bed('ground hum',760509,[(3.8,-46),(7.2,-34),(11.6,-31),(16.6,-27),(22,-22),(hush,-17.5)],28,210,.9,5.5,wet=0)
# After the blast: no wind, only the depth of the hole and what still falls into it.
bed('the pit',864689,[(burst+.8,-34),(burst+2.6,-25),(31,-28),(35,-34),(N/R-.1,-52)],38,300,.85,9.5)

# ---- 2. The power. One note, D, that the ten rings build from a hum to a wall.
def rolls_ramp(t,d):
    u=np.clip(t/d,0,1)
    return d*u**3*(1-.5*u)+np.maximum(0,t-d)
brake=11+8/2.93
def rolls(clock):
    # Orbit.roll(), including the brake into the water.
    t=np.maximum(0,clock-start)
    return 2.04*rolls_ramp(t,.155)+.89*rolls_ramp(t-.29,1.25)-2.93*rolls_ramp(clock-brake,lock-brake)
def engine():
    a,m=round(3.2*R),round(hush*R)-round(3.2*R)
    y=CLOCK[a:a+m];out=np.zeros((m,2))
    glide=np.interp(y,[0,22.4,hush],[0,0,7])            # the last three seconds climb a fifth
    turn=2*np.pi*rolls(y)
    for k,(note,g) in enumerate([(26,1),(38,.62),(45,.34),(50,.2)]):
        for v in range(4):
            f=440*2**((note-69+glide+(v-1.5)*.075)/12)
            p=2*np.pi*np.cumsum(f)/R+v*1.7+k
            x=sum(np.sin(h*p+.6*h*h)/h for h in range(1,9))
            pan=(v/3-.5)*(0 if k==0 else 1.3)
            out+=g*x[:,None]*np.sqrt(1+pan*np.array([-1,1]))
    dark=filt(out,150,'lowpass',2);mid=filt(out,520,'lowpass',2);bright=filt(out,1900,'lowpass',2)
    k=np.interp(y,[3.2,7.2,11.6,15.4,17,22.4,hush],[0,.32,.5,.36,.42,.86,1.25])[:,None]
    x=dark+mid*np.clip(k*1.6,0,1)*.7+bright*np.clip(k-.35,0,1)*.75
    # Ten bodies going round: the note leans from side to side with them.
    spin=np.interp(y,[start,start+.7,lock-.8,lock],[0,1,.8,0])
    x*=(1+.42*spin*np.cos(turn/2))[:,None]
    x*=np.column_stack([1-.3*spin*np.sin(turn/2),1+.3*spin*np.sin(turn/2)])
    strain=np.interp(y,[lock,22.4,hush],[0,.22,.5])
    x*=(1+strain*np.sin(2*np.pi*np.cumsum(np.interp(y,[lock,hush],[3.2,11]))/R))[:,None]
    x=np.tanh(1.5*unit(x))
    x*=db(np.interp(y,[3.2,4.2,7.2,11.6,15.4,16.7,19,22.4,24.4,hush],[-50,-26,-23.5,-20.5,-21.5,-21.5,-20,-17.5,-15.4,-13.4]))[:,None]
    x*=np.minimum(1,(y[-1]-y)/.05)[:,None]
    low[a:a+m]+=x;send[a:a+m]+=.12*x
    log.append(dict(time=3.2,role='ring engine D',source='mix.py',length=round(m/R,3),db=-15.4))
engine()

# ---- 3. Hits. Few, low and on the picture.
for t,level,size in [(2.79,-22,.55),(3.38,-18.5,.7),(4.19,-15.5,1),(7.2,-14.5,1.25),(10.37,-20,.8),(11.6,-13.2,1.35),(13.67,-19,.8),(15.43,-15.5,1),(lock,-10.8,1.6)]:boom(t,level,size)
# Footprint.TICKS: the ground gives way under the hoops, sooner and deeper every time.
FAIL=[332/20,372/20,408/20,440/20,468/20,492/20]
def drop(t,level,d,top,floor):
    """Pressure: a bass note bent down until it leans on the listener."""
    n=round(d*R);y=np.arange(n)/R
    f=floor+(top-floor)*np.exp(-y*3.2/d)
    p=2*np.pi*np.cumsum(f)/R
    x=np.tanh(2.6*(np.sin(p)+.45*np.sin(2*p+.4)+.2*np.sin(3*p)))*np.minimum(1,y/.012)*np.clip((d-y)/(.55*d),0,1)**1.3
    put(low,'bass press',np.repeat(filt(x,420,'lowpass')[:,None],2,1),t,level)
for i,t in enumerate(FAIL):
    if i:boom(t,-15.5+1.1*i,1.15+.06*i,100,36)
    drop(t+.03,-17+1.1*i,1.75-.16*i,88+4*i,37)
for t,l in [(22.90,-17),(23.27,-15.5),(24.0,-15),(24.28,-14.5),(24.85,-13.5),(25.05,-13),(25.18,-12.5)]:boom(t,l,.7,98,40)

# ---- 3b. Stone. Real breaks, cut at their own attacks and thrown together at the pace of the ground.
def attacks(n):
    x=np.abs(filt(read(n).mean(1),180));w=round(.012*R)
    e=np.sqrt(np.convolve(x*x,np.ones(w)/w,'same'))[::240]
    rise=e[4:]/(e[:-4]+.02*e.max());at=[]
    for i in np.argsort(rise*(e[4:]>.16*e.max()))[::-1]:
        if len(at)>=26:break
        if e[4+i]>.16*e.max() and all(abs(i-j)>22 for j in at):at.append(int(i))
    return [i*240 for i in at]
BREAKS={n:attacks(n) for n in (843339,554148,179341,422623,366086)}
def stone(t,level,size,pan,kinds=(843339,554148,179341,422623)):
    """One block giving way. size 0 is a pebble, 1 a slab the size of a house."""
    n=kinds[rng.integers(len(kinds))];src=read(n);a=BREAKS[n][rng.integers(len(BREAKS[n]))]
    speed=(1.12-.68*size)*rng.uniform(.9,1.1);d=.16+.85*size
    i=max(0,a-round(.006*R*speed))+np.arange(round(d*R))*speed
    i=i[i<len(src)-1]
    if len(i)<2000:return
    j=i.astype(int);x=src[j]+(src[j+1]-src[j])*(i-j)[:,None]
    y=np.arange(len(x))/R
    x=filt(filt(x,42+90*(1-size)),2600+5200*(1-size),'lowpass')*np.minimum(1,y/.002)[:,None]*(np.exp(-y*(1.6+7*(1-size)))*np.clip((y[-1]-y)/.05,0,1))[:,None]
    w=min(len(x)-1,1920);e=np.cumsum(np.r_[0,(x*x).mean(1)]);x*=db(level)/np.sqrt((e[w:]-e[:-w]).max()/w+1e-12)
    x*=np.sqrt(1+np.clip(pan,-.95,.95)*np.array([-1,1]))
    k=round(t*R);m=min(len(x),N-k);rock[k:k+m]+=x[:m];send[k:k+m]+=x[:m]*(.1+.16*size)
def crumble(t0,t1,rate,level,size,spread=.8):
    """rate and level are (time, value) points; pieces per second and dB."""
    t=t0;c=0
    while t<t1:
        stone(t,np.interp(t,*zip(*level))+rng.normal(0,2.4),float(np.clip(rng.beta(1.3,2.6)*size,0,1)),rng.uniform(-spread,spread));c+=1
        t+=rng.exponential(1/np.interp(t,*zip(*rate)))
    log.append(dict(time=t0,role='crumbling ground',source='843339+554148+179341+422623',length=round(t1-t0,2),pieces=c))
for i,t in enumerate(FAIL):
    # A failure is a crack, then the slab, then everything resting on it.
    for k in range(3+i//2):stone(t-.004+.028*k,-14.5+.7*i-1.5*k,.95-.12*k,[-.25,.35,-.6,.6,0][k])
    emit('ground fails',366086,t,1.9,-18+.7*i,.09,.82,((-1)**i*.3,(-1)**i*-.3),44,3400,.003,1.1,.22,rocky=True)
    crumble(t+.06,t+1.25,[(t,34),(t+.4,20),(t+1.25,5)],[(t,-19+.6*i),(t+1.25,-29)],.75)
# The hoops keep grinding between two failures.
crumble(lock+.3,hush,[(lock,5),(20,9),(23,17),(hush,34)],[(lock,-27),(20,-25.5),(23,-22),(hush,-17.5)],.62)
emit('grinding slabs',843339,17.1,2.2,-24,1.2,.42,(-.3,.2),38,950,.4,.8,.12,rocky=True)
emit('grinding slabs',366086,19.0,3.0,-23,3.2,.5,(.35,-.2),38,1100,.6,1,.12,rocky=True)
emit('grinding slabs',366086,22.0,hush-22,-19,1.4,.48,(-.35,.3),36,1300,.7,.06,.12,rocky=True)
# The burst tears what is left. Loud, short, then only a few late falls.
for k in range(9):stone(burst+[0,.03,.07,.12,.19,.27,.38,.5,.66][k],-9.5-.9*k,1-.05*k,[0,-.5,.5,-.8,.8,-.3,.35,-.6,.6][k])
crumble(burst+.04,burst+4.6,[(burst,62),(burst+.7,40),(burst+1.8,18),(burst+3.2,7),(burst+4.6,2)],[(burst,-14),(burst+.8,-17),(burst+2,-22),(burst+4.6,-33)],.95,.95)

# ---- 4. Movement. Long gestures made of a body, an edge and a wake.
def cloth(t,side,rate,which):
    emit('sleeve',495390,t-.18/rate,.62/rate,-26,which,rate,side,86,9600,.013,.14,.1)
def sweep(t,level,side,size=1):
    """A hoop as wide as a house goes by. t is the moment it is closest."""
    emit('sweep body',449992,t-.42*size,1.15*size,level+1.5,0,.62/size,(side,-side),40,1500,.14,.5,.3)
    emit('sweep edge',475893,t-.62*size,1.7*size,level-7,0,.8/size,(side*.9,-side*.9),95,3900,.2,.6,.34)
    emit('sweep wake',60002,t-.12,.8,level-14,0,.55,(side*.3,-side),140,2600,.05,.35,.4)
emit('sky closing',366091,.05,2.75,-20,.02,1.0,hp=32,lp=620,attack=.7,tail=.3)
emit('sky seam',843339,.3,2.4,-27,2.86,.7,-.35,60,1500,.2,.7,.4)
emit('boot',621138,2.76,.51,-25,0,.8,-.22,70,4200)
for t,s,r,k in [(3.035,.29,.92,2.86),(3.25,-.31,1.13,1.44)]:cloth(t,s,r,k)
emit('bands lift',333515,2.87,1.28,-21,.65,.92,(-.29,.15),35,7200,.17,.34)
emit('bands lift',342603,3.33,1.2,-25,4.467,.651,0,45,900,.02,.6,.4)
sweep(3.55,-22,.4,.8)
emit('ten leave',475893,3.72,1.7,-20,.06,.84,(-.2,.2),48,3800,.16,.7,.35)
emit('ten leave',741175,4.19,2.2,-21,0,1.1,0,40,1500,.004,1.3,.4)
for i in range(5):emit('fan opens',60026,4.12+.1*i,.62,-31,0,.62+.05*i,((-1)**i*.2,(-1)**i*.85),120,4600,.05,.28,.4)
def rotor(y):
    p=np.pi*rolls(y+start)
    return .62+.38*np.cos(p),.62*np.sin(p)
emit('rotor',334003,start,lock-start,-23,2.9,(.62,.95),0,40,1500,.96,1.01,.2,mod=rotor)
for i,(t,l) in enumerate([(5.15,-23),(6.2,-22),(7.24,-18.5),(8.3,-22.5),(9.35,-22),(10.36,-20.5),(11.62,-17.5),(12.55,-20.5),(13.45,-20.5),(14.25,-20),(15.05,-19.5)]):
    sweep(t,l,(-1)**i*.75,1.1 if t<11.6 else 1.35)
emit('sky turns over',366091,9.7,1.95,-18,.15,1.2,hp=40,lp=520,attack=.9,tail=.06)
emit('flip',741175,11.6,2.6,-20.5,0,.95,0,36,1900,.004,1.5,.42)
for j,t in enumerate([7.43,8.81,10.12,11.27,14.41,22.57]):cloth(t,(-1)**j*.31,rng.uniform(.85,1.1),[.074,1.44,2.86,5.1][j%4])

# ---- 5. The sea takes them, then holds them.
emit('bow wave',376801,15.0,3.4,-20,20.65,(.7,.95),(.69,-.69),50,4200,.25,.7)
emit('surf',376801,15.36,2.6,-22,24.84,.66,(.36,-.48),45,3200,.1,1.3)
emit('spray',406220,15.45,1.15,-25,0,.78,.45,440,7400,.006,.42)
emit('slam',741175,lock,3.6,-15.2,0,1.0,0,32,4200,.002,1.8,.34)
emit('slam wall',366091,lock-.05,2.4,-17.5,.02,.86,0,30,900,.05,1.2)
emit('slam water',376801,lock-.1,2.0,-22,24.88,.85,(-.6,.5),80,5200,.1,1.2)
emit('stone gives',843339,lock+.01,2.1,-21,3.189,.7,.2,80,5200,.002,.8,.35)
emit('under load',760509,16.78,8.4,-21,1.37,1.15,hp=26,lp=300,attack=1.3,tail=.5)
for t,n,o,d,l,sp,pan in [(17.9,172411,8.05,2.6,-24.5,.5,-.4),(20.0,878048,.88,2.3,-25,.5,.42),(22.3,172411,2.71,2.9,-22,.55,-.1)]:
    emit('iron groan',n,t,d,l,o,(sp,sp*1.18),(pan,-pan*.5),48,1700,.5,.6,.45)
seq=[9,2,0,8,1,6,9,3,0,7,4,1,5,8,2,6,0,4,9,1,7,3,8,0,6,2,9,1,4]
for i in [0,3,7,10,12,15,17,20,22,24,26,28]:
    ring=seq[i];jitter=(np.sin(i*73.57+4.17)*4913.38)%1
    t=secs(727+10.1*(i+.13*jitter+.135));pos=.71*np.sin((ring+.5)*np.pi/5)
    emit('discharge',341611,t-.03,.75,-24.5,[.71,3.48,4.92,6.35][i%4],rng.uniform(.5,.72),pos,58,2800,.012,.4,.42)
    emit('discharge edge',341609,t,.3,-28,rng.uniform(.35,6.6),rng.uniform(.5,.75),pos,300,5200,.006,.2,.45)
emit('inrush',475893,24.2,hush+.06-24.2,-22,.54,.98,(.32,-.1),70,2600,.3,.05,.2,True)
emit('inrush',366091,22.9,hush+.06-22.9,-15.5,0,1.05,0,32,1600,.4,.05,.1,True)

# ---- 6. A third of a second of nothing. Then all of it.
boom(burst,-7,2.3,128,33,.12)

emit('blast',741175,burst,5.6,-9.4,0,.86,0,28,8200,.0018,3.2,.35)
emit('blast front',760509,burst+.02,5.4,-12.5,1.85,1.3,0,28,700,.05,3.4,.2)
emit('blast crack',843339,burst-.006,1.9,-14.5,3.189,.74,-.13,120,8800,.002,.7,.32)
emit('blast crack',333515,burst-.011,1.71,-17,1.12,.78,.09,90,8200,.006,.54,.42)
emit('ground splits',366086,burst+.05,4.4,-12.5,.09,.9,(.14,-.22),44,5200,.004,2.6,.3,rocky=True)
emit('ground splits',554148,burst+.3,4.4,-19,3.91,.62,(-.6,.4),110,7200,.03,1.6,.35)
emit('wave passes',475893,burst+.07,2.2,-18.5,.32,.5,(-.8,.75),45,2600,.05,1.1)
emit('wave passes',376801,burst+.4,2.4,-25,20.65,.6,(.6,-.6),60,1800,.3,1.6)
# The cliffs answer, further away each time.
for i,(late,l) in enumerate([(.92,-20),(1.75,-23.5),(2.9,-27)]):
    emit('cliffs answer',741175,burst+late,4.2,l,0,.8-.08*i,[.7,-.75,.3][i],40,900-170*i,.05,2.8,.6)
for t,l,pan in [(28.6,-26,-.5),(30.7,-30,.45),(33.4,-34,-.2)]:
    for k in range(4):stone(t+.11*k,l-2*k,.8-.12*k,pan*(1-.3*k))
    boom(t+.05,l-1,.8,62,34,.2)
drop(burst+.05,-12.5,2.7,110,37)

# ---- 7. Home, one weight after another, onto the arms.
for i in range(5):
    t=secs(1251+i*5)
    emit('homeward',60026,t-.424,.48,-27,0,.72+.04*i,((-1)**i*.7,0),120,4600,.08,.12,.38,True)
    boom(t,-24+i*.6,.45,86,46,.25)
    emit('homeward lock',342603,t-.02,.8,-28,4.467,.869 if i%2 else .651,(-1)**i*.35,50,820,.012,.45,.4)
emit('all home',342603,29.48,3.2,-23,6.57,.56,0,42,1500,.03,1.3,.7)
boom(29.48,-16.5,1.3,82,37,.3)

# ---- 8. Space: one real tail instead of separate echoes.
ir_n=round(4.2*R);ir_t=np.arange(ir_n)/R
ir=np.random.default_rng(7).normal(size=(ir_n,2))
ir=filt(ir,5200,'lowpass')*(np.exp(-ir_t*3.1)*.6)[:,None]+filt(ir,900,'lowpass')*np.exp(-ir_t*1.45)[:,None]
ir*=np.clip(ir_t/.018,0,1)[:,None];ir/=np.sqrt((ir**2).sum(0))
send*=np.interp(CLOCK,[0,burst,burst+.01,N/R],[1,1,.8,.8])[:,None]
space=signal.fftconvolve(filt(send,150),ir,axes=0)[:N]

# ---- 9. Low brass leans in where the picture does; the four horn notes answer the blast.
from score import compose,horn
score=np.zeros((N,2))
for notes,t,d,l,a in [(('D2','A2'),7.2,3.2,-27,.35),(('D2','A2','D3'),11.6,3.5,-23.5,.12),(('Bb1','F2'),lock+.05,4.2,-24,.3),(('C2','G2'),20.1,2.5,-24.5,.3),(('D2','A2','D3'),22.37,hush-22.37,-21,.6)]:
    for k,x in enumerate(notes):put(score,'low brass '+x,horn(x,d,a,.12 if t>22 else 1.1,.95,swell=.3),t,l-1.6*k,.25)
music,notes=compose(FILM+2*R,burst,29.48)
score[:len(music)]+=music*db(1.8);log+=notes

# ---- 10. Balance. Every heavy hit pushes the air out of its own way.
key=np.abs(filt(low.mean(1),220,'lowpass'))
key=signal.lfilter([1-np.exp(-1/(.045*R))],[1,-np.exp(-1/(.045*R))],key)
duck=1/(1+(key/db(-19))**1.3)
duck=np.clip(duck,.42,1)[:,None]
low=np.tanh(low*1.55)/1.55*1.12
rock=np.tanh(rock*1.5)/1.5
rock+=.5*np.tanh(filt(filt(rock,48),190,'lowpass')*2.2)       # weight under every break
mix=(mix+beds)*duck+rock*(.35+.65*duck)*1.55+low*1.18+score*.94+space*.42
mix*=np.interp(CLOCK,[0,hush-.02,hush+.05,burst-.02,burst-.012,FILM/R,N/R-2.5,N/R],[1,1,.035,.012,1,1,.8,0])[:,None]
# The blast has to be the loudest thing by a clear margin, and the valley after it a place, not a wall.
mix*=db(np.interp(CLOCK,[0,4,11.5,11.7,lock-.02,lock,20,hush,burst-.02,burst,burst+2.2,30,FILM/R,N/R],[-6,-5.5,-5.5,-4.5,-5.5,-3.4,-3.6,-1.6,0,1.8,.3,-4,-6,-8]))[:,None]
side=filt((mix[:,0]-mix[:,1])*.5,135)
mono=mix.mean(1)
mix=np.column_stack([mono+side,mono-side])
mix=filt(mix,26,order=3)
# Gentle glue: loud passages lean on themselves instead of being cut by the limiter.
e=signal.lfilter([1-np.exp(-1/(.18*R))],[1,-np.exp(-1/(.18*R))],(mix**2).mean(1))
over=np.maximum(0,10*np.log10(e+1e-9)+19)
mix*=db(-over*.3)[:,None]
# Peaks round off like a driven desk, so a slab does not duck everything behind it.
mix*=db(3.2);edge=np.abs(mix)
mix=np.sign(mix)*np.where(edge<.5,edge,.5+.36*np.tanh((edge-.5)/.36))
wavfile.write(b/'mix_raw.wav',R,mix.astype('float32'))
(b/'cues.json').write_text(json.dumps(sorted(log,key=lambda x:x['time']),indent=1),encoding='utf8')
print(len(log),'cues',len(set(c['source'] for c in log)),'sources')
