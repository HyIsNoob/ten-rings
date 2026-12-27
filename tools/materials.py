"""Bake seamless turbulent fields and the inventory sprite. No footage needed."""
from pathlib import Path
import numpy as np, cv2 as cv
from PIL import Image,ImageDraw
out=Path('src/main/resources/assets/tenrings/textures')
(out/'item').mkdir(parents=True,exist_ok=True)
n=2048
rng=np.random.default_rng(1038)
y,x=np.indices((n,n),dtype='float32')
def octave(f):
    d=rng.standard_normal((f,f),dtype=np.float32)
    return cv.remap(d,x*(f/n),y*(f/n),cv.INTER_CUBIC,borderMode=cv.BORDER_WRAP)
def field(f,r):
    z=sum(octave(2**i)*r**(i-f) for i in range(f,12))
    return z/z.std()
def warp(a,d):
    return cv.remap(a,x+d*field(3,.57),y+d*field(3,.57),cv.INTER_CUBIC,borderMode=cv.BORDER_WRAP)
base=warp(field(2,.72),63)
cloud=warp(field(4,.67),31)
rock=warp(field(3,.71),35)
v=rock*.68+cloud*.32
# narrow bands of molten faults and clusters of lights
lava=np.exp(-abs(v+.44)*18)*np.clip(1.05-base,0,1)
stars=(rng.random((n,n))>.88)*np.maximum(0,1-abs(v-.06)*4)*np.clip(cloud+.2,0,1)
lights=np.minimum(1,lava+stars)
def gray(d):return np.uint8(np.clip(127+d*43,0,255))
np.stack((gray(base),gray(cloud),gray(rock),np.uint8(255*lights)),axis=-1).tofile(out/'strata.rgba')
icon=Image.new('RGBA',(64,64))
d=ImageDraw.Draw(icon)
for i in range(9,-1,-1):
    a=3+i*2;b=5+i*4
    for oy,col,w in [(2,'#190f28',6),(1,'#75311e',4),(0,'#e3781a',3),(-1,'#ffd264',2)]:
        d.arc((a,b+oy,a+37,b+15+oy),0 if i else -180,180,col,w)
    d.arc((a,b-1,a+37,b+14),98,136,'#fffddd',2)
d.polygon([(12,21),(13,28),(20,29),(13,31),(12,38),(10,31),(5,29),(10,28)],'#fffbd9')
icon.save(out/'item/ten_rings.png')
