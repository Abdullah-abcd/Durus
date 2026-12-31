import cv2,numpy as np
im=cv2.imread('g/c_incline.png'); H=640
from gomme import fond
F,_=fond(im); F=F.astype(np.uint8)
# fond : tapis et sol gardés, homme retiré au-dessus
def mask(P):
    m=np.zeros((H,H),np.uint8); cv2.fillPoly(m,[np.array(P,np.int32)],255); return cv2.GaussianBlur(m,(0,0),.8)
def rot(a,c,to): M=cv2.getRotationMatrix2D(c,-a,1); M[0,2]+=to[0]-c[0]; M[1,2]+=to[1]-c[1]; return M
def pose(base,img,m,M):
    a=cv2.warpAffine(m,M,(H,H)).astype(np.float32)[...,None]/255; w=cv2.warpAffine(img,M,(H,H),borderMode=cv2.BORDER_REFLECT); return (base*(1-a)+w*a).astype(np.uint8)
fig=(np.abs(im.astype(int)-F).sum(2)>55).astype(np.uint8)*255; fig=cv2.morphologyEx(fig,cv2.MORPH_OPEN,np.ones((3,3),np.uint8)); fig=cv2.morphologyEx(fig,cv2.MORPH_CLOSE,np.ones((7,7),np.uint8))
base=F.copy(); base[540:]=im[540:]
jam=mask([(150,300),(215,262),(306,300),(306,440),(320,560),(360,560),(360,640),(150,640)]); jam=np.minimum(jam,fig); 
o=pose(base,im,jam,np.float32([[1,0,0],[0,1,0]]))
bras=mask([(338,150),(372,143),(400,158),(400,200),(375,250),(352,345),(345,395),(286,400),(285,365),(302,300),(318,215)]); bras=np.minimum(bras,fig)
# torse sans bras : le bras est rempli avec la couleur de la robe
t=im.copy(); mb=cv2.dilate(bras,np.ones((7,7))); t=cv2.inpaint(t,(mb>20).astype(np.uint8),5,cv2.INPAINT_TELEA)
tor=mask([(170,330),(180,230),(330,110),(420,40),(560,40),(560,230),(420,225),(390,200),(368,240),(318,300),(306,330)]); robe=mask([(170,330),(180,230),(330,110),(412,122),(415,165),(385,215),(330,275),(306,335)])
tor=np.minimum(tor,np.maximum(fig,robe if 0 else fig)); A=36
M=rot(A,(250,275),(250,275)); o=pose(o,t,tor,M)
p=M@np.array([368,170,1]); Mb=rot(19,(368,170),(p[0],p[1])); o=pose(o,im,bras,Mb)
cv2.imwrite('g/col_incline.png',o)
