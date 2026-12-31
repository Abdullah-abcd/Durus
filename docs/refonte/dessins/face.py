# retire le visage et le cou, garde le bonnet, les cheveux et la barbe. face.py entree sortie x0 y0 x1 y1 [xbas ybas ...]
import sys,numpy as np,cv2
def fond(im):
    h,w,_=im.shape; f=im.astype(np.float32)
    hsv=cv2.cvtColor(im,cv2.COLOR_BGR2HSV); b,g,r=[f[...,i] for i in range(3)]
    bg=((b>r*1.02)&(r<150)&(b<150)&(g<95)) ; bg=cv2.erode(bg.astype(np.uint8),np.ones((9,9)))
    n,l,st,_=cv2.connectedComponentsWithStats(bg); keep=np.isin(l,[i for i in range(1,n) if st[i,4]>4000]).astype(np.float32)
    acc=f*keep[...,None]; W=keep.copy(); out=acc.copy(); ww=W.copy()
    for s in (9,21,45,91):
        A=cv2.GaussianBlur(acc,(0,0),s); B=cv2.GaussianBlur(W,(0,0),s)
        m=(ww<.5)&(B>.02); out[m]=(A/np.maximum(B,1e-6)[...,None])[m]; ww[m]=1
    return out,keep
def visage(im,box,plus=None):
    x0,y0,x1,y1=box; f=im.astype(np.float32); b,g,r=[f[...,i] for i in range(3)]
    peau=(r>125)&(r>g*1.18)&(g>b*1.08)&(r-b>45); z=np.zeros(peau.shape,bool); z[y0:y1,x0:x1]=1
    m=(peau&z).astype(np.uint8); m=cv2.morphologyEx(m,cv2.MORPH_CLOSE,np.ones((9,9),np.uint8))
    # yeux, sourcils, bouche : petites taches entourées de peau
    inv=((1-m)*z).astype(np.uint8); n,l,st,_=cv2.connectedComponentsWithStats(inv)
    for i in range(1,n):
        x,y,w,h,a=st[i]
        if a<260 and x>x0 and y>y0 and x+w<x1 and y+h<y1: m[l==i]=1
    n,l,st,_=cv2.connectedComponentsWithStats(m); m=np.isin(l,[i for i in range(1,n) if st[i,4]>60]).astype(np.uint8)
    return m
if __name__=='__main__':
    a=sys.argv; im=cv2.imread(a[1]); box=list(map(int,a[3:7])); F,k=fond(im); m=visage(im,box)
    m=cv2.dilate(m,cv2.getStructuringElement(cv2.MORPH_ELLIPSE,(5,5))); 
    al=cv2.GaussianBlur(m.astype(np.float32),(0,0),1.0)[...,None]; o=im*(1-al)+F*al; cv2.imwrite(a[2],o.astype(np.uint8))
    x0,y0,x1,y1=box; p=30; L=[im,o.astype(np.uint8),(m*255)[...,None].repeat(3,2)]; c=np.hstack([q[max(0,y0-p):y1+p,max(0,x0-p):x1+p] for q in L]); cv2.imwrite('/tmp/s/fz.png',cv2.resize(c,None,fx=3,fy=3,interpolation=cv2.INTER_CUBIC))
