from pathlib import Path
import sys,subprocess,json
sys.path.insert(0,str(Path.home()/'.claude/skills/add-sound/scripts'))
import finish,common
from scipy.io import wavfile
import numpy as np
b=Path('work/audio17')
out=Path('outputs')
out.mkdir(exist_ok=True)
mix=b/'mix_raw.wav'
wav=out/'Ten-Rings-V17-Draft.wav'
print('raw',finish.measure(mix))
print('gain/LUFS/TP/reduction',finish.master(str(mix),str(b/'master.wav'),-14,-1.2))
# Compensate for FFmpeg's 4ms lookahead, measuring delay rather than assuming a specific binary.
from scipy.signal import correlate
R,x=wavfile.read(mix)
r,y=wavfile.read(b/'master.wav')
lag=np.argmax(correlate(y[:2*R,0]/2**31,x[:2*R,0]))-(2*R-1)
assert 0<=lag<=200 and r==R
print('latency corrected',lag)
subprocess.run(['ffmpeg','-y','-loglevel','error','-i',str(b/'master.wav'),'-af',f'atrim=start_sample={lag},apad=pad_len={lag},asetpts=N/SR/TB','-c:a','pcm_s24le',str(wav)],check=True)
r,y=wavfile.read(wav)
y=y/2**31
FILM=1027*1600
assert len(y)>FILM
print('actual',finish.measure(wav))
for i in [0,83,101,126,154,216,311,348,410,463,497,534,671,698,762,769,801,854,923]:
 z=y[1600*i:1600*(i+6)]
 print(i,round(10*np.log10((z*z).mean()),1),round(20*np.log10(abs(z).max()),1))
root=Path('src/main/resources/assets/tenrings')
(root/'sounds').mkdir(exist_ok=True)
sounds={}
for key,a,e in [('ascent',0,348),('orbit',348,463),('pressure',463,769),('release',769,len(y)//1600)]:
    extra=3840 if e in (348,463) else 0
    z=y[a*1600:e*1600+extra].copy()
    if extra:z[-extra:]*=np.linspace(1,0,extra)[:,None]
    if a in (348,463):z[:3840]*=np.linspace(0,1,3840)[:,None]
    if e==769:z[-720:]*=np.linspace(1,0,720)[:,None]
    wavfile.write(b/(key+'.wav'),R,z.astype('float32'))
    subprocess.run(['ffmpeg','-y','-v','error','-i',str(b/(key+'.wav')),'-c:a','libvorbis','-q:a','6',str(root/'sounds'/(key+'.ogg'))],check=True)
    sounds[key]={'sounds':[{'name':'tenrings:'+key,'stream':True}]}
# The film stops before the crater does.
film=y[:FILM].copy()
film[-R:]*=np.linspace(1,0,R)[:,None]**1.5
wavfile.write(b/'film.wav',R,film.astype('float32'))
subprocess.run(['ffmpeg','-y','-v','error','-i',str(b/'film.wav'),'-c:a','pcm_s24le',str(wav)],check=True)
(root/'sounds.json').write_text(json.dumps(sounds,indent=2)+'\n')
