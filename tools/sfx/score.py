"""The few notes under the release. Generated here, no recordings: a bass that falls
and presses down, a low brass swell and four rising horn notes that end with the rings home."""
import numpy as np
from scipy import signal
R=48000
rng=np.random.default_rng(16)
NOTE={k:440*2**((m-69)/12) for k,m in dict(Bb0=22,C1=24,D1=26,Bb1=34,C2=36,D2=38,F2=41,G2=43,A2=45,D3=50,F3=53,A3=57,C4=60,D4=62).items()}
def low(x,hz,order=2):return signal.sosfilt(signal.butter(order,hz,fs=R,output='sos'),x,axis=0)
def shape(n,attack,release):
    t=np.arange(n)/R
    e=np.minimum(1,t/attack)*np.minimum(1,(n/R-t)/release)
    return .5-.5*np.cos(np.pi*np.clip(e,0,1))
def bass(note,d,drop=0,attack=.012,release=.7,drive=1.9):
    n=round(d*R);t=np.arange(n)/R
    f=NOTE[note]*(1+drop*np.exp(-t*7.5))
    p=2*np.pi*np.cumsum(f)/R
    # Harmonics keep the pitch readable on speakers that cannot play the fundamental.
    x=np.sin(p)+.5*np.sin(2*p+.4)+.2*np.sin(3*p)+.1*np.sin(4*p+1.1)
    x=np.tanh(drive*x*(.62+.38*np.exp(-t*2.2)))
    return np.repeat((low(x,310)*shape(n,attack,release))[:,None],2,1)
def horn(note,d,attack=.16,release=.9,bright=1,voices=6,swell=0):
    n=round(d*R);t=np.arange(n)/R;f0=NOTE[note]
    out=np.zeros((n,2))
    open_=(1-np.exp(-t/attack))*(.35+.65*np.exp(-t*.62))+swell*np.exp(-((t-.36*d)/(.22*d))**2)
    for v in range(voices):
        cents=(v-(voices-1)/2)*3.4+rng.normal(0,1)
        vib=1+.0023*np.sin(2*np.pi*(4.7+.13*v)*t+rng.uniform(0,6.28))*np.clip((t-.35)/.8,0,1)
        p=2*np.pi*np.cumsum(f0*2**(cents/1200)*vib)/R+rng.uniform(0,6.28)
        x=np.zeros(n)
        for h in range(1,15):
            if h*f0>4200:break
            # Upper partials open late and close early, as air pressure does in brass.
            x+=np.sin(h*p+.7*h*h)*h**-.85*np.exp(-(h-1)*(.44-.31*np.clip(open_,0,1.2)*bright))
        pan=(v/(voices-1)-.5)*1.1
        out+=x[:,None]*np.sqrt(1+pan*np.array([-1,1]))
    return low(out,2900)*(shape(n,attack,release)*(.5+.5*np.clip(open_,0,1.3)))[:,None]
def hall(x,seconds=2.9,wet=.34):
    n=round(seconds*R);t=np.arange(n)/R
    ir=low(rng.normal(size=(n,2)),2600)*(np.exp(-t*2.5)*np.clip(t/.03,0,1))[:,None]
    ir/=np.sqrt((ir**2).sum(0))
    y=signal.fftconvolve(signal.sosfilt(signal.butter(2,170,'highpass',fs=R,output='sos'),x,axis=0),ir,axes=0)[:len(x)]
    return x+wet*y
def compose(length,burst,home):
    """burst and home are seconds: the blast, and the last ring closing on the wrist."""
    music=np.zeros((length,2));sub=np.zeros_like(music);log=[]
    def put(bus,role,x,t,level):
        w=1920;e=np.cumsum(np.r_[0,(x*x).mean(1)]);x=x*10**(level/20)/np.sqrt((e[w:]-e[:-w]).max()/w)
        i=round(t*R);m=min(len(x),length-i);bus[i:i+m]+=x[:m]
        log.append(dict(time=round(t,5),role=role,source='score.py',length=round(m/R,3),db=level))
    a,b,c=burst,burst+1.72,burst+2.78
    end=length/R
    put(sub,'bass drop D',bass('D1',b-a+.25,drop=2.1,release=.3),a,-13.2)
    put(sub,'bass press Bb',bass('Bb1',c-b+.2,drop=.26,attack=.03,release=.26,drive=1.5),b,-16.4)
    put(sub,'bass lift C',bass('C2',home-c+.12,drop=-.1,attack=.03,release=.2,drive=1.4),c,-17.6)
    put(sub,'bass home D',bass('D1',end-home,drop=.55,attack=.02,release=2.9,drive=1.5),home,-19.5)
    for note,g in [('D2',0),('A2',-3),('D3',-5)]:put(music,'low brass '+note,horn(note,2.05,.05,.8,1.15),a+.012,-20.5+g)
    for note,g in [('Bb1',-1),('F2',-3)]:put(music,'low brass '+note,horn(note,1.5,.12,.6,.8),b,-24+g)
    for note,g in [('C2',-1),('G2',-3)]:put(music,'low brass '+note,horn(note,1.45,.12,.6,.8),c,-24.5+g)
    for note,g in [('D2',0),('A2',-3)]:put(music,'low brass '+note,horn(note,end-home,.2,3.1,.75),home,-27+g)
    for note,t,d,g in [('F3',a+.86,1.35,-22.5),('A3',b,1.5,-21.5),('C4',c,1.5,-21.2),('D4',home,end-home,-23.6)]:
        put(music,'horn '+note,horn(note,d,.09,.7 if note!='D4' else 3.2,1,swell=.16),t,g)
    return hall(music)+sub,log
