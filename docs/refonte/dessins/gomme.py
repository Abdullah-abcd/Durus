# efface visage et cou par contours lissés dessinés à la main. gomme.py entree sortie zones.json(liste de contours) [zoom x0 y0 x1 y1]
import sys,json,numpy as np,cv2
sys.path.insert(0,'/tmp/s'); from face import fond
def lisse(P,n=14):
    P=np.array(P,float); N=len(P); o=[]
    for i in range(N):
        a,b,c,d=P[i-1],P[i],P[(i+1)%N],P[(i+2)%N]
        for t in np.linspace(0,1,n,endpoint=False): o.append(.5*(2*b+(c-a)*t+(2*a-5*b+4*c-d)*t*t+(3*b-a-3*c+d)*t**3))
    return np.array(o)
def gomme(im,zones,S=8):
    h,w=im.shape[:2]; F,_=fond(im); o=im.astype(np.float32)
    for z in zones:
        dur=isinstance(z,dict); P=np.array(z['p'],float) if dur else lisse(z)
        x0,y0=np.floor(P.min(0)).astype(int)-3; x1,y1=np.ceil(P.max(0)).astype(int)+3; x0=max(x0,0);y0=max(y0,0);x1=min(x1,w);y1=min(y1,h)
        m=np.zeros(((y1-y0)*S,(x1-x0)*S),np.uint8); cv2.fillPoly(m,[np.round((P-[x0,y0])*S).astype(np.int32)],255)
        a=cv2.resize(m,(x1-x0,y1-y0),interpolation=cv2.INTER_AREA).astype(np.float32)[...,None]/255
        c=np.array(z['c'][::-1],np.float32) if dur and 'c' in z else F[y0:y1,x0:x1]
        o[y0:y1,x0:x1]=o[y0:y1,x0:x1]*(1-a)+c*a
    o=o.clip(0,255).astype(np.uint8)
    # petites taches de peau restées au bord : repeintes avec ce qui les entoure
    b=np.zeros((h,w),np.uint8)
    for z in zones: cv2.polylines(b,[np.round(np.array(z['p']) if isinstance(z,dict) else lisse(z)).astype(np.int32)],True,255,9)
    f=o.astype(int); B,G,R=f[...,0],f[...,1],f[...,2]; m=((R>112)&(R>G*1.25)&(R-B>45)).astype(np.uint8)
    n,l,st,_=cv2.connectedComponentsWithStats(m,connectivity=8); t=np.zeros_like(m)
    for i in range(1,n):
        if st[i,4]<70 and (b[l==i]>0).any(): t[l==i]=1
    t=cv2.dilate(t,np.ones((3,3),np.uint8))&(b>0).astype(np.uint8)
    return cv2.inpaint(o,t,3,cv2.INPAINT_TELEA)
if __name__=='__main__':
    a=sys.argv; im=cv2.imread(a[1]); o=gomme(im,json.load(open(a[3]))); cv2.imwrite(a[2],o)
    if len(a)>4:
        x0,y0,x1,y1=map(int,a[4:8]); k=900/(y1-y0); cv2.imwrite('/tmp/s/fz.png',np.hstack([cv2.resize(o[y0:y1,x0:x1],None,fx=k,fy=k,interpolation=cv2.INTER_CUBIC),cv2.resize(o,(900,900))]))
