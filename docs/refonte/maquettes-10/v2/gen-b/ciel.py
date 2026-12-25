# jour : l'eau devient le reflet du haut (le rendu y laissait du noir)
from PIL import Image,ImageFilter
import numpy as np
im=Image.open('img/jour.png').convert('RGB');a=np.asarray(im).astype(float);H,W,_=a.shape
h=int(H*.597);r=a[:h][::-1];r=np.asarray(Image.fromarray(r.astype('uint8')).filter(ImageFilter.GaussianBlur(5))).astype(float)
n=H-h;yy=np.arange(n);rng=np.random.default_rng(1)
ph=np.cumsum(rng.normal(0,.5,n));out=a.copy()
xs=np.arange(W)
for y in range(n):
    d=(np.sin(xs*.005+ph[y]*.6)*4+np.sin(y*.24+xs*.002)*5)*(0.3+2.2*y/n);sy=np.clip(y*1.0+np.sin(xs*.012+y*.18)*3,0,h-1).astype(int)
    out[h+y]=r[sy,np.clip(xs+d,0,W-1).astype(int)]*(.72-.28*y/n)*np.array([.86,.97,1.02])
Image.fromarray(np.clip(out,0,255).astype('uint8')).save('img/jour2.png')
