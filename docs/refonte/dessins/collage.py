# incliné : dos plat. Jambes prolongées, torse tourné et fondu dans la robe, bras posé sur le genou.
import cv2,numpy as np
from gomme import fond
im=cv2.imread('g/c_incline.png'); H=640
F,_=fond(im); f2=cv2.imread('f_debout.png'); F2,_=fond(f2)
bgd=cv2.GaussianBlur(F2,(0,0),6).astype(np.float32); ox=np.clip((np.arange(H)-410)/40,0,1)[None,:,None]; oy=np.clip((520-np.arange(H))/40,0,1)[:,None,None]; bgd=bgd*(1-ox*oy)+cv2.GaussianBlur(f2,(0,0),2)*ox*oy
def mask(P,b=.8):
    m=np.zeros((H*4,H*4),np.uint8); cv2.fillPoly(m,[np.array([[x*4,y*4] for x,y in P],np.int32)],255); m=cv2.resize(m,(H,H),interpolation=cv2.INTER_AREA); return cv2.GaussianBlur(m,(0,0),b) if b else m
def rot(a,c,to): M=cv2.getRotationMatrix2D(c,-a,1); M[0,2]+=to[0]-c[0]; M[1,2]+=to[1]-c[1]; return M
def pose(base,img,m): a=m.astype(np.float32)[...,None]/255; return base*(1-a)+img*a
W=lambda i,M,b=cv2.BORDER_REFLECT: cv2.warpAffine(i,M,(H,H),flags=cv2.INTER_CUBIC,borderMode=b)
fig=(np.abs(im.astype(int)-F).sum(2)>55).astype(np.uint8)*255; fig=cv2.morphologyEx(fig,cv2.MORPH_OPEN,np.ones((3,3),np.uint8)); fig=cv2.morphologyEx(fig,cv2.MORPH_CLOSE,np.ones((7,7),np.uint8)); fig=cv2.GaussianBlur(fig,(0,0),.7)
o=bgd.copy(); o[525:]=im[525:]; r=np.linspace(0,1,20)[:,None,None]; o[525:545]=bgd[525:545]*(1-r)+im[525:545]*r
# ombre au sol d'origine + jambes d'origine
o=pose(o,im.astype(np.float32),np.minimum(mask([(150,400),(310,400),(310,560),(360,560),(360,640),(150,640)]),fig))
# hanche : contour doux ; couleur = la ligne 470 de la robe, étirée
ys=[205,217,236,262,290,320,360,400,440,470]; xs=[262,226,194,179,176.5,181,187,191,195.5,199.5]
L=lambda y: np.interp(y,ys,xs); from scipy.interpolate import CubicSpline; cs=CubicSpline(ys,xs); R=302.
row=cv2.GaussianBlur(im.astype(np.float32),(0,0),.5)[486]; a0,a1=201.,303.5
tex=np.zeros((H,H,3),np.float32); X=np.arange(H)
for y in range(205,471):
    l=float(cs(y)); u=np.clip((X-l)/(R-l),0.03,.97); q=a0+u*(a1-a0); i=q.astype(int); t=(q-i)[:,None]; tex[y]=row[i]*(1-t)+row[i+1]*t
cont=[(float(cs(y)),y) for y in range(214,471,3)]+[(302,470),(302,250),(296,226),(262,214)]
hm=mask(cont,.6).astype(np.float32); hm*=np.clip((474-np.arange(H))/40,0,1)[:,None]
o=pose(o,tex,hm)
def trait(o,P,c=(70,40,55),w=1.1,al=.8):
    m=np.zeros((H*4,H*4),np.uint8); cv2.polylines(m,[np.array([[x*4,y*4] for x,y in P],np.int32)],False,255,int(w*4),cv2.LINE_AA); m=cv2.resize(m,(H,H),interpolation=cv2.INTER_AREA)*al; return pose(o,np.full((H,H,3),c,np.float32),m)
# torse
bras=np.minimum(mask([(335,160),(345,145),(372,143),(400,158),(400,200),(378,250),(355,342),(343,352),(338,385),(318,399),(287,391),(289,368),(302,350),(297,344),(312,270),(322,215)]),fig)
t=cv2.inpaint(im,(cv2.dilate(bras,np.ones((7,7)))>20).astype(np.uint8),5,cv2.INPAINT_TELEA)
tor=np.minimum(mask([(150,300),(180,230),(330,110),(420,40),(560,40),(560,230),(420,225),(390,200),(368,240),(335,262),(300,296),(250,330),(175,330)]),fig)
A=36; M=rot(A,(250,275),(250,275)); T=W(t,M).astype(np.float32); m=W(tor,M,cv2.BORDER_CONSTANT).astype(np.float32)
# fondu entre torse et robe, le long de la hanche, et contour commun
yy,xx=np.mgrid[:H,:H]; d=(yy-(258+(xx-176)*.62)); fade=np.clip((34-d)/60,0,1); fade=np.where(xx>292,1,fade*np.clip(1,0,1)); fade=cv2.GaussianBlur(fade.astype(np.float32),(0,0),5)
gauche=mask([(float(cs(y)),y) for y in range(206,471,3)]+[(640,470),(640,0),(262,0),(262,205)],.6).astype(np.float32)/255
m=m*fade*np.where(yy>205,gauche,1); o=pose(o,T,m)
o=trait(o,[(302,y) for y in (345,470)])
o=trait(o,[(float(cs(y)),y) for y in range(250,471,3)],(130,80,95),1,.45)
p=M@np.array([368,170,1]); Mb=rot(19,(368,170),(p[0]-2,p[1])); o=pose(o,W(im,Mb).astype(np.float32),W(bras,Mb,cv2.BORDER_CONSTANT))
cv2.imwrite('g/col_incline.png',o.clip(0,255).astype(np.uint8))
