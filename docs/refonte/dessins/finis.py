import cv2,numpy as np
from gomme import fond
i=cv2.imread('g/col_incline.png'); m=np.zeros((640,640),np.uint8); cv2.fillPoly(m,[np.array([(265,427),(268,417),(280,401),(284,396),(289,401),(286,410),(280,418),(275,424)],np.int32)],255); i=cv2.inpaint(i,m,4,cv2.INPAINT_TELEA); cv2.imwrite('g/e_incline.png',i)
# prosterné : la lumière des autres images remise sur le dessin nettoyé
d=cv2.imread('g/d_prosterne.png').astype(np.float32); b=cv2.imread('g/b_prosterne.png'); F,_=fond(b); Fd,_=fond(d.astype(np.uint8))
gris=(d.max(2)-d.min(2)<62)&(d.min(2)>105); robe=cv2.GaussianBlur(cv2.morphologyEx(gris.astype(np.uint8),cv2.MORPH_CLOSE,np.ones((3,3))).astype(np.float32),(0,0),.7)
yy,xx=np.mgrid[:640,:640].astype(np.float32); t=np.clip((xx-170)/260*.75+(430-yy)/200*.35,0,1); t=t*t*(3-2*t)
omb=np.array([.86,.70,.74],np.float32); lum=np.array([.80,.95,1.0],np.float32); mil=np.array([.90,.88,.97],np.float32)
c=np.where(t[...,None]<.5,omb*(1-2*t[...,None])+mil*2*t[...,None],mil*(2-2*t[...,None])+lum*(2*t[...,None]-1))
o=d*(1-robe[...,None])+d*c*robe[...,None]
fig=(np.abs(d-Fd).sum(2)>48).astype(np.uint8); fig[:330]=0; n,l,s,_=cv2.connectedComponentsWithStats(fig); fig=(l==1+np.argmax(s[1:,4])).astype(np.uint8); fig=cv2.morphologyEx(fig,cv2.MORPH_CLOSE,np.ones((5,5))); 
inv=1-fig; n,l,s,_=cv2.connectedComponentsWithStats(inv)
for k in range(1,n):
    if s[k,4]<400: fig[l==k]=1
cv2.fillPoly(fig,[np.array([(236,330),(300,330),(300,360),(284,354),(270,349),(255,344),(244,340)],np.int32)],0)
a=cv2.GaussianBlur(fig.astype(np.float32),(0,0),.8)[...,None]
fo=F.astype(np.float32).copy(); r=np.clip((330-np.arange(640))/40,0,1)[:,None,None]; fo=fo*(1-r)+b*r; fo[525:]=np.where(np.abs(b[525:].astype(np.float32)-F[525:]).sum(2,keepdims=True)<200,b[525:],F[525:])
o=o*a+fo*(1-a); cv2.imwrite('g/e_prosterne.png',o.clip(0,255).astype(np.uint8))
