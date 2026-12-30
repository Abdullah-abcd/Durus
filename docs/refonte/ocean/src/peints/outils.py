"""Outils communs : bruit, masques, flou d'objectif, mélange. Tout est calculé, rien n'est emprunté."""
import numpy as np, cv2
W,H=900,1800
rng=np.random.default_rng(7)
Y,X=np.mgrid[0:H,0:W].astype(np.float32)
def C(h): h=h.lstrip('#'); return np.array([int(h[i:i+2],16)/255 for i in (0,2,4)],np.float32)
def graine(s):
    global rng; rng=np.random.default_rng(s); return rng
def bruit(ex,ey=None,s=0,o=4,w=W,h=H):
    """bruit doux 0..1 ; ex,ey : taille des taches en pixels"""
    ey=ey or ex; r=np.random.default_rng(s); a=np.zeros((h,w),np.float32); t=0; k=1.
    for i in range(o):
        gx,gy=max(2,int(w/ex*2**i)+3),max(2,int(h/ey*2**i)+3)
        g=r.random((gy,gx)).astype(np.float32); z=cv2.resize(g,(int(gx*max(1,ex/2**i))+2,int(gy*max(1,ey/2**i))+2),interpolation=cv2.INTER_CUBIC)
        if z.shape[0]<h or z.shape[1]<w: z=cv2.resize(g,(w,h),interpolation=cv2.INTER_CUBIC)
        a+=k*z[:h,:w]; t+=k; k*=.5
    a/=t; return np.clip((a-.5)*1.7+.5,0,1)
def b1(n,e,s,o=4):
    """courbe douce 0..1"""
    r=np.random.default_rng(s); a=np.zeros(n,np.float32); k=1.; t=0
    for i in range(o):
        m=int(n/e*2**i)+4; g=r.random(m).astype(np.float32)[None]; z=cv2.resize(g,(max(n,int(m*e/2**i)),1),interpolation=cv2.INTER_CUBIC)[0][:n]; a+=k*z; t+=k; k*=.5
    return a/t
def pas(a,b,x): t=np.clip((x-a)/(b-a),0,1); return t*t*(3-2*t)
def mix(a,b,t):
    t=np.asarray(t,np.float32)
    if t.ndim==2: t=t[...,None]
    return a*(1-t)+b*t
def grad(st,v=None):
    """dégradé : [(y 0..1, '#couleur')...]"""
    v=Y/H if v is None else v; ys=[s[0] for s in st]; cs=np.array([C(s[1]) for s in st]); return np.stack([np.interp(v,ys,cs[:,i]) for i in range(3)],-1).astype(np.float32)
def gau(a,s): return cv2.GaussianBlur(a,(0,0),s) if s>.2 else a
def disque(r):
    n=int(np.ceil(r))+1; y,x=np.mgrid[-n:n+1,-n:n+1]; k=np.clip(r+.5-np.hypot(x,y),0,1).astype(np.float32); return k/k.sum()
def objectif(a,r):
    """flou d'objectif (disque) : les points de lumière deviennent des ronds"""
    if r<.6: return a
    f=2 if r>14 else 1
    if f==2: h,w=a.shape[:2]; a=cv2.resize(a,(w//2,h//2),interpolation=cv2.INTER_AREA)
    a=cv2.filter2D(a,-1,disque(r/f),borderType=cv2.BORDER_REPLICATE)
    return cv2.resize(a,(w,h),interpolation=cv2.INTER_CUBIC) if f==2 else a
def poly(pts,ss=8):
    m=np.zeros((H,W),np.uint8); cv2.fillPoly(m,[np.round(np.array(pts,np.float64)*256).astype(np.int32)],255,cv2.LINE_AA,8); return m.astype(np.float32)/255
def sol(f): return np.clip(Y-f[None,:]+.5,0,1)
def lin(c): return np.maximum(c,0)**2.2
def srgb(c): return np.maximum(c,0)**(1/2.2)
def pose(c,couche,m,r=0):
    """pose une couche (couleur, masque) floutée de r, en lumière réelle"""
    m=m.astype(np.float32); p=lin(couche)*m[...,None]
    if r: p=objectif(p,r); m=objectif(m,r)
    return srgb(lin(c)*(1-m[...,None])+p)
def ecris(n,c,fx=None,g=.006,q=88):
    c=c+(np.random.default_rng(1).random((H,W,1))-.5).astype(np.float32)*g*2
    cv2.imwrite(f'/tmp/st8/{n}.png',(np.clip(c,0,1)[...,::-1]*255+.5).astype(np.uint8))
    if fx is not None: cv2.imwrite(f'/tmp/st8/{n}-fx.png',cv2.resize((np.clip(fx,0,1)[...,::-1]*255).astype(np.uint8),(225,450),interpolation=cv2.INTER_AREA))
