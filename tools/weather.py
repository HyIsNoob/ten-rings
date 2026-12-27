"""Periodic volume. Large billows, scalloped edges and independent fine erosion."""
from pathlib import Path
import numpy as np
from scipy.ndimage import gaussian_filter
from scipy.spatial import cKDTree
rng=np.random.default_rng(51109)
N=128
shape=(N,)*3
def field(sigma):
    a=gaussian_filter(rng.standard_normal(shape,dtype=np.float32),sigma,mode='wrap')
    return (a-a.mean())/a.std()
def cells(freq):
    nodes=np.indices((freq,)*3).reshape(3,-1).T
    tree=cKDTree((nodes+rng.random(nodes.shape))/freq,boxsize=1)
    xyz=np.indices(shape,dtype=np.float32).reshape(3,-1).T/N
    return np.float32(tree.query(xyz,workers=3)[0].reshape(shape)*freq)
def encode(v):
    return np.uint8(np.clip(127.+v*42,0,255))
curl=field(9)*.67+field(4)*.52+field(2)*.32+field(.9)*.18
bank=(.53-cells(6))*4.3+(.53-cells(14))*2.3
shred=field(3)*.72+field(1.3)*.55+field(.55)*.25
np.stack((encode(curl),encode(bank),encode(shred),encode(field(5))),axis=-1).tofile(
    Path('src/main/resources/assets/tenrings/textures/weather.rgba'))
