# Le pied en appui sur les orteils : un seul pied bien dessiné (pc1.png, posé à plat), plié doucement à la cheville et à la base des orteils. Rien n'est collé.
import numpy as np
from PIL import Image,ImageFilter,ImageDraw
from scipy.interpolate import LinearNDInterpolator
from scipy import ndimage as nd
im=Image.open('/tmp/s/g/pc1.png').convert('RGB'); a=np.asarray(im).astype(float); H,W=a.shape[:2]
lum=a.sum(2); r,g,b=a[...,0],a[...,1],a[...,2]
peau=(r>185)&(g>120)&(r>b+18); peau[:219]=0
lab,n=nd.label(peau); t=nd.sum(peau,lab,range(1,n+1)); big=np.isin(lab,[i+1 for i,v in enumerate(t) if v>60]); big=nd.binary_fill_holes(nd.binary_closing(big,iterations=4)); m=nd.binary_dilation(big,iterations=4)
m[:221]=0
A=Image.fromarray((m*255).astype('uint8')).filter(ImageFilter.GaussianBlur(.8)); src=np.dstack([a,np.asarray(A)])
def ss(t): t=np.clip(t,0,1); return t*t*(3-2*t)
def rot(x,y,p,ang): c,s=np.cos(ang),np.sin(ang); X,Y=x-p[0],y-p[1]; return p[0]+c*X-s*Y,p[1]+s*X+c*Y
def plie(pointe=62,chev=30,mince=.86):
    yy,xx=np.mgrid[219:460:2,90:480:2]; x=xx.ravel().astype(float); y=yy.ravel().astype(float)
    ok=nd.binary_dilation(m,iterations=5)[y.astype(int),x.astype(int)]; x,y=x[ok],y[ok]
    # cheville : la jambe part vers l'avant
    k=ss((330-(y+ (x-170)*.35))/95); x1,y1=rot(x,y,(262,292),np.radians(chev)*k)
    # base des orteils : l'arrière du pied se lève, les orteils restent posés
    f=ss((398-(x+(y-405)*.25))/88); x2,y2=rot(x1,y1,(382,398),np.radians(pointe)*f)
    x2=np.asarray(x2);y2=np.asarray(y2); ox,oy=20,330
    x2=382+(x2-382)*mince
    from scipy.spatial import Delaunay
    T=Delaunay(np.c_[x,y]).simplices; L=np.stack([np.hypot(x[T[:,i]]-x[T[:,i-1]],y[T[:,i]]-y[T[:,i-1]]) for i in range(3)]).max(0); T=T[L<4]
    # dessin triangle par triangle, à deux fois la taille
    import cv2; hh,ww=900,760; o=np.zeros((hh,ww,4),np.float32); S4=src.astype(np.float32).copy(); S4[...,:3]*=S4[...,3:]/255
    P=np.c_[x,y].astype(np.float32); Q=np.c_[x2+ox,y2+oy].astype(np.float32); mx=np.full((hh,ww),-1,np.float32); my=mx.copy()
    for t in T:
        q=Q[t]; x0,y0=np.floor(q.min(0)).astype(int); xa,ya=np.ceil(q.max(0)).astype(int)+1; x0,y0=max(x0,0),max(y0,0)
        Y,X=np.mgrid[y0:min(ya,hh),x0:min(xa,ww)]
        d=(q[1,1]-q[2,1])*(q[0,0]-q[2,0])+(q[2,0]-q[1,0])*(q[0,1]-q[2,1])
        if d*1>=0 and False or abs(d)<1e-6: continue
        a0=((q[1,1]-q[2,1])*(X-q[2,0])+(q[2,0]-q[1,0])*(Y-q[2,1]))/d; b0=((q[2,1]-q[0,1])*(X-q[2,0])+(q[0,0]-q[2,0])*(Y-q[2,1]))/d; c0=1-a0-b0
        k0=(a0>=-1e-3)&(b0>=-1e-3)&(c0>=-1e-3); u=a0*P[t[0],0]+b0*P[t[1],0]+c0*P[t[2],0]; v=a0*P[t[0],1]+b0*P[t[1],1]+c0*P[t[2],1]
        # si deux morceaux se recouvrent : garder celui de l'arrière du pied
        cu=mx[Y,X]; g=k0&((cu<0)|(u<cu)); mx[Y[g],X[g]]=u[g]; my[Y[g],X[g]]=v[g]
    o=cv2.remap(S4,mx,my,cv2.INTER_LINEAR,borderMode=cv2.BORDER_CONSTANT,borderValue=0); al=np.maximum(o[...,3:],1)/255; o[...,:3]/=al
    r=Image.fromarray(o.clip(0,255).astype('uint8'),'RGBA'); return r
if __name__=='__main__':
    c=Image.new('RGB',(1520,900),(40,32,100))
    for i,(p,q) in enumerate([(62,26),(56,14)]): z=plie(p,q); c.paste(z,(i*760,0),z)
    c.save('/tmp/s/pg.png')
