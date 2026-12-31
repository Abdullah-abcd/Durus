# python3 decoupe27.py source.png sortie.webp taille [marge] : enlève le fond blanc relié au bord, garde un bord doux, recadre.
import sys,numpy as np
from PIL import Image,ImageFilter,ImageDraw
src,out,T=sys.argv[1],sys.argv[2],int(sys.argv[3]); tol=int(sys.argv[4]) if len(sys.argv)>4 else 9
im=Image.open(src).convert('RGB'); a=np.asarray(im).astype(int); fond=a[2:8,2:8].reshape(-1,3).mean(0)
d=np.abs(a-fond).max(2); pr=Image.fromarray(((d<=tol)*255).astype('uint8')); W,H=im.size
b=Image.new('L',(W+2,H+2),255); b.paste(pr,(1,1)); ImageDraw.floodfill(b,(0,0),128); f=(np.asarray(b)[1:-1,1:-1]==128)|((d<=10)&(len(sys.argv)>5))  # 5e mot : les trous blancs aussi
m=Image.fromarray((~f*255).astype('uint8')).filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(.7)); r=im.convert('RGBA')
# le blanc du bord ne reste pas : la couleur du bord vient de l'intérieur
s=np.asarray(Image.fromarray((~f*255).astype('uint8')).filter(ImageFilter.MinFilter(7)))>0; c=np.asarray(im).astype(float)
k=s.astype(float); n=c*k[...,None]
for _ in range(6):
    kk=np.asarray(Image.fromarray((k*255).astype('uint8')).filter(ImageFilter.BoxBlur(1))).astype(float)/255; nn=np.stack([np.asarray(Image.fromarray(n[...,i].clip(0,255).astype('uint8')).filter(ImageFilter.BoxBlur(1))).astype(float) for i in range(3)],2)
    v=(k<.99)&(kk>.02); n[v]=nn[v]/kk[v][:,None]; k[v]=1
v=~s&(k>0); c[v]=n[v]; r=Image.fromarray(c.clip(0,255).astype('uint8')).convert('RGBA'); r.putalpha(m); r=r.crop(m.point(lambda v:255 if v>20 else 0).getbbox()); r.thumbnail((T,T),Image.LANCZOS); r.save(out,quality=86,method=6); print(out,r.size)
