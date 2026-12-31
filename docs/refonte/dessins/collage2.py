import cv2,numpy as np
from gomme import fond
src=cv2.imread('g/c_prosterne.png'); im=src; H=640
F,_=fond(im); F=F.astype(np.uint8)
def mask(P):
    m=np.zeros((H,H),np.uint8); cv2.fillPoly(m,[np.array(P,np.int32)],255); return m
def rot(a,c,to,s=1): M=cv2.getRotationMatrix2D(c,-a,s); M[0,2]+=to[0]-c[0]; M[1,2]+=to[1]-c[1]; return M
def pose(base,img,m,M):
    m=cv2.GaussianBlur(m,(0,0),.8); a=cv2.warpAffine(m,M,(H,H)).astype(np.float32)[...,None]/255; w=cv2.warpAffine(img,M,(H,H),borderMode=cv2.BORDER_REFLECT); return (base*(1-a)+w*a).astype(np.uint8)
fig=(np.abs(im.astype(int)-F).sum(2)>55).astype(np.uint8)*255; fig[543:]=255
base=F.copy(); base[543:]=im[543:]
# le tapis sans la main
base[543:590,430:545]=cv2.resize(im[543:590,360:432],(115,47))
ID=np.float32([[1,0,0],[0,1,0]])
bas=np.minimum(mask([(90,480),(165,340),(260,336),(300,420),(330,470),(356,520),(350,566),(90,566)]),fig); o=pose(base,im,bas,ID)
bras=mask([(358,395),(385,380),(415,392),(428,440),(436,490),(466,541),(535,545),(540,572),(430,566),(385,515),(362,440)])
t=cv2.inpaint(im,cv2.dilate(mask([(356,400),(385,384),(425,398),(432,470),(440,560),(380,520)]),np.ones((5,5))),5,cv2.INPAINT_TELEA)
tor=np.minimum(mask([(190,345),(250,330),(440,365),(470,360),(540,370),(540,520),(425,520),(425,470),(300,472),(240,420)]),fig)
A=15; M=rot(A,(235,385),(235,390)); o=pose(o,t,tor,M)
sh=M@np.array([388,410,1]); av=mask([(372,468),(432,462),(438,492),(466,541),(535,545),(540,574),(430,566),(385,518)]); ha=mask([(360,398),(385,382),(416,394),(430,450),(425,486),(385,492),(370,455)])
co=(sh[0]-14,sh[1]+58)
o=pose(o,im,av,rot(-14,(404,480),co,.92)); o=pose(o,im,ha,rot(28,(388,410),(sh[0],sh[1]),.85))
cv2.imwrite('g/col_prosterne.png',o)
