# python3 index28.py : la main droite fermée, paume vers le genou, l'index légèrement levé et courbé ; puis la même main, petite, dans les postures assises
import numpy as np, scipy.ndimage as nd
from PIL import Image, ImageFilter
K=2; im=Image.open('/tmp/s/m/ix1.png').convert('RGB'); im=im.resize((512*K,512*K),Image.LANCZOS); a=np.asarray(im).astype(float); H,W,_=a.shape
Y,X=np.mgrid[0:H,0:W].astype(float); X/=K; Y/=K
B=np.array([338.,206.]); d=np.array([466-338,279-206.]); L=np.hypot(*d); d/=L; n=np.array([-d[1],d[0]])
S=(X-B[0])*d[0]+(Y-B[1])*d[1]; T=(X-B[0])*n[0]+(Y-B[1])*n[1]
bleu=(a[...,2]>a[...,0]+25)&(a[...,2]<140)
doigt=(S>6)&(S<L+9)&(np.abs(T-1)<23)&~bleu
lab,_=nd.label(doigt); k=lab[int(252*K),int(415*K)]; doigt=lab==k
doigt&=~((T>19-np.clip((S-20)*.0,0,9)))
# le fond sous l'ancien doigt
fond=a.copy(); marge=nd.binary_dilation(doigt,iterations=5)&(S>8); marge&=~((T>17)&(S<52)); navy=np.median(a[bleu],0); fond[marge]=navy
# nouvelle ligne du doigt : il part presque droit devant, puis se courbe vers le bas
N=240; s=np.linspace(0,L+10,N); th0=np.deg2rad(6); base=np.deg2rad(29.7)
th=th0+np.deg2rad(30)*(1/(1+np.exp(-(s-62)/11)))+np.deg2rad(12)*(1/(1+np.exp(-(s-100)/8)))
# raccord doux avec la main : à la base, même direction qu'avant
m=np.clip(s/26,0,1); m=m*m*(3-2*m); th=base*(1-m)+th*m
ds=s[1]-s[0]; cx=B[0]+np.concatenate([[0],np.cumsum(np.cos(th)*ds)[:-1]]); cy=B[1]+np.concatenate([[0],np.cumsum(np.sin(th)*ds)[:-1]])
from scipy.spatial import cKDTree
y0,y1,x0,x1=150*K,320*K,330*K,500*K; gy,gx=Y[y0:y1,x0:x1],X[y0:y1,x0:x1]; D,i=cKDTree(np.c_[cx,cy]).query(np.c_[gx.ravel(),gy.ravel()])
t=-(gx.ravel()-cx[i])*np.sin(th[i])+(gy.ravel()-cy[i])*np.cos(th[i]); u=s[i]+(gx.ravel()-cx[i])*np.cos(th[i])+(gy.ravel()-cy[i])*np.sin(th[i])
sx=(B[0]+u*d[0]+t*n[0])*K; sy=(B[1]+u*d[1]+t*n[1])*K; c=[sy,sx]
M=nd.map_coordinates(nd.gaussian_filter(doigt.astype(float),1.2),c,order=1)*(np.abs(t)<24); M=M.reshape(gy.shape)
C=np.stack([nd.map_coordinates(a[...,q],c,order=1) for q in range(3)],-1).reshape(gy.shape+(3,))
out=fond; M=np.clip((M-.35)/.4,0,1)[...,None]; out[y0:y1,x0:x1]=out[y0:y1,x0:x1]*(1-M)+C*M
net=Image.fromarray(out.clip(0,255).astype('uint8')); net.save('/tmp/s/ix-net.png')
# la même lumière que les autres images de la prière
o=out/255; l=o.mean(2,keepdims=True); blanc=((o.min(2,keepdims=True)>.62)).astype(float); blanc=nd.gaussian_filter(blanc,(3,3,0))
gx=(X/512)[...,None]; gy=(Y/512)[...,None]
chaud=np.exp(-(((gx-1.02)/.5)**2+((gy-.05)/.55)**2)); o=o*(1-blanc)+blanc*(o*np.array([.98,.93,1.0])*(.90+.10*gx)); peau=(o[...,0:1]>o[...,2:3]+.16); o=np.where(peau,o*np.array([1.0,.93,.86]),o); nuit=(~peau)&(blanc<.3); o=np.where(nuit,o*np.array([1.15,.9,1.02])+chaud*np.array([.36,.13,.12]),o+chaud*np.array([.05,.02,0])*.6)
f=Image.fromarray((o.clip(0,1)*255).astype('uint8')); f.crop((40,62,1000,1022)).resize((440,440),Image.LANCZOS).save('/tmp/s/index28.png'); f.crop((40,62,1000,1022)).resize((440,440),Image.LANCZOS).save('../maquette-12/img/g-l-index.webp',quality=88,method=6)
# petites mains : la même, réduite, posée sur le genou droit (celui qui est près de nous)
import sys
lab=np.asarray(net).astype(float); pe=(lab[...,0]>lab[...,2]+28); l2,nn=nd.label(nd.binary_closing(pe,iterations=3)); pe=l2==l2[int(215*K),int(250*K)]; pe=nd.binary_fill_holes(nd.binary_dilation(pe,iterations=4)); ys,xs=np.where(pe); bx=(xs.min(),ys.min(),xs.max(),ys.max())
main=f.convert('RGBA'); main.putalpha(Image.fromarray((pe*255).astype('uint8')).filter(ImageFilter.GaussianBlur(1))); main=main.crop(bx); main.save('/tmp/s/main28.png'); print(main.size)
import subprocess,io
for nom in ['tash1','dernier']:
    brut=subprocess.run(['git','show',f'eb1cb6e:docs/refonte/maquette-12/img/g-{nom}.webp'],capture_output=True,cwd='/home/user/Durus').stdout
    g=Image.open(io.BytesIO(brut)).convert('RGB'); q=4; G=np.asarray(g.resize((640*q,640*q),Image.LANCZOS)).astype(float)
    P=lambda x,y:((300+x/2.8)*q,(400+y/2.8)*q); YY,XX=np.mgrid[0:640*q,0:640*q]
    dans=lambda l:np.asarray((lambda I:(__import__('PIL.ImageDraw',fromlist=['x']).Draw(I).polygon([P(*p) for p in l],fill=255),I)[1])(Image.new('L',(640*q,640*q))))>0
    vieux=dans([(150,176),(250,212),(300,226),(352,292),(345,306),(262,292),(262,352),(160,330),(118,250),(96,226)])
    manche=dans([(155,172),(36,285),(-60,160),(60,20)])&~dans([(155,178),(300,178),(300,400),(40,400),(40,279)])
    R=G.copy(); v=vieux&~manche; idx=nd.distance_transform_edt(v|nd.binary_dilation(manche,iterations=6),return_indices=True)[1]; rempl=R[idx[0],idx[1]]; rempl=np.stack([nd.gaussian_filter(rempl[...,c],14) for c in range(3)],-1); w=nd.gaussian_filter(v.astype(float),5)[...,None]; w=np.where(v[...,None],1,w*.0); R=R*(1-w)+rempl*w
    lw=int(258/2.8*q); h=main.resize((lw,int(main.size[1]*lw/main.size[0])),Image.LANCZOS).rotate(-5,expand=True,resample=Image.BICUBIC); x,y=map(int,P(92,168)); A=np.zeros((640*q,640*q,4)); hh=np.asarray(h).astype(float); A[y:y+h.size[1],x:x+h.size[0]]=hh; al=(A[...,3]/255)*(~manche); al=nd.gaussian_filter(al,1.2)
    om=nd.gaussian_filter(np.roll(al,(14,-8),(0,1)),10)*.45*(~manche); R=R*(1-om[...,None]*np.array([.45,.5,.3])); R=R*(1-al[...,None])+(A[...,:3]*np.array([1.04,.98,.9]))*al[...,None]
    o=Image.fromarray(R.clip(0,255).astype('uint8')).resize((640,640),Image.LANCZOS); o.save(f'/tmp/s/{nom}28.png'); o.save(f'../maquette-12/img/g-{nom}.webp',quality=88,method=6)
