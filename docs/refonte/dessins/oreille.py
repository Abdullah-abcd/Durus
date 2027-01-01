# enlève l'oreille : tache couleur peau près du point donné → cheveux
from PIL import Image,ImageFilter
import numpy as np
from collections import deque
P={'assis':(283,140),'tashahhud':(283,140),'leve':(450,186),'prosterne':(444,484),'incline':(498,282),'mi':(465,126),'fatiha':(328,84),'debout':(328,84),'takbir':(328,84),'visage':(240,205),'bras':(233,95),'tete':(212,235)}
def gauss(z,s):
  n=int(s*3)+1; k=np.exp(-np.arange(-n,n+1)**2/(2*s*s)); k/=k.sum()
  z=np.apply_along_axis(lambda v:np.convolve(v,k,'same'),0,z); return np.apply_along_axis(lambda v:np.convolve(v,k,'same'),1,z)
def run(n,src=None):
  im=Image.open(src or f'f_{n}.png').convert('RGBA');a=np.array(im).astype(int);H,W=a.shape[:2]
  x0,y0=P[n]; R=60 if n in('visage','bras','tete') else 24
  if n=='tete': x0,y0=(212,235)
  r,g,b=a[...,0],a[...,1],a[...,2]
  peau=(r>120)&(r-b>25)&(r-g>25)
  yy,xx=np.mgrid[:H,:W]; peau&=((xx-x0)**2+(yy-y0)**2<R*R)
  # composante la plus proche du point
  idx=np.argwhere(peau); 
  if len(idx)==0: print(n,'rien'); return im
  s=idx[np.argmin(((idx-[y0,x0])**2).sum(1))]; m=np.zeros((H,W),bool); q=deque([tuple(s)]); m[tuple(s)]=1
  while q:
    y,x=q.popleft()
    for dy,dx in((1,0),(-1,0),(0,1),(0,-1)):
      u,v=y+dy,x+dx
      if 0<=u<H and 0<=v<W and peau[u,v] and not m[u,v]: m[u,v]=1;q.append((u,v))
  k=7 if R<50 else 15
  M=Image.fromarray((m*255).astype('uint8')).filter(ImageFilter.MaxFilter(k)).filter(ImageFilter.MinFilter(3))
  d=np.array(M)>0
  if R>50:
    clair=(b>125)&~m; pe2=((r>120)&(r-b>25)&(r-g>25))&~m&((xx-x0)>(4 if n=='tete' else 99))
    ex=np.array(Image.fromarray(((clair|pe2)*255).astype('uint8')).filter(ImageFilter.MinFilter(3)).filter(ImageFilter.MaxFilter(3)))>0
    d&=~ex; M=Image.fromarray((d*255).astype('uint8'))
  # cheveu : pixels bruns alentour
  alen=((xx-x0)**2+(yy-y0)**2<(R*1.8)**2)&(r<125)&(r-b>15)&(r>45)&~d
  c=np.median(a[alen][:,:3],0) if alen.sum()>30 else np.array([74,42,40]); print(n,m.sum(),c)
  br=((r<135)&(r-b>12)&(r>38)&(r-g>12)&~d).astype(float)
  w=gauss(br,R*(.16 if R<50 else .3))+1e-4*gauss(br,R*.8)+1e-9
  col=np.stack([(gauss(a[...,i]*br,R*(.16 if R<50 else .3))+1e-4*gauss(a[...,i]*br,R*.8))/w for i in range(3)],-1)*.94
  pas=5 if R<50 else 9
  tr=np.sin((xx-x0)*2*np.pi/pas+((yy-y0)/R)**2*5+np.sin(yy/7.)*.6)
  col*= (1-.2*np.clip(tr-.45,0,1))[...,None]
  f=np.concatenate([col.clip(0,255),np.full((H,W,1),255)],-1).astype('uint8')
  if R>50:
    ys,xs=np.where(d); bx=(xs.min(),ys.min(),xs.max()+1,ys.max()+1); cx={'visage':(186,215,212,262),'bras':(172,108,204,140),'tete':(172,150,196,215)}[n]
    t=im.convert('RGB').crop(cx).resize((bx[2]-bx[0],bx[3]-bx[1]),Image.LANCZOS).convert('RGBA'); g=im.copy(); g.paste(t,bx[:2]); f=np.array(g)
  im.paste(Image.fromarray(f,'RGBA'),(0,0),M.filter(ImageFilter.GaussianBlur(.8 if R<50 else 1.2)))
  return im
if __name__=='__main__':
  S=Image.new('RGB',(4*400,3*400))
  for i,n in enumerate(P):
    im=run(n); im.save(f'e_{n}.png'); x,y=P[n]; c=im.convert('RGB').crop((x-100,y-100,x+100,y+100)).resize((400,400)); S.paste(c,(i%4*400,i//4*400))
  S.save('v4.png')
