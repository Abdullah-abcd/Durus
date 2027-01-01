import cv2,numpy as np
a=cv2.imread('g/b_assis.png'); b=cv2.imread('g/d_tashahhud.png'); H=640
def mask(P,b=.6):
    m=np.zeros((H*4,H*4),np.uint8); cv2.fillPoly(m,[np.array([[x*4,y*4] for x,y in P],np.int32)],255); m=cv2.resize(m,(H,H),interpolation=cv2.INTER_AREA); return cv2.GaussianBlur(m.astype(np.float32)/255,(0,0),b) if b else m/255
main=[(352,461),(362,463),(388,477),(405,489),(414,501),(418,511),(414,520),(406,524),(393,526),(385,529),(372,525),(352,508),(330,498),(318,501),(336,480)]
# la main d'avant s'efface : ombre de la manche et robe reprises autour
M=(mask(main,0)>.02).astype(np.uint8); base=cv2.inpaint(a,M,6,cv2.INPAINT_NS); s=cv2.GaussianBlur(base,(0,0),4); k=cv2.GaussianBlur(M.astype(np.float32),(0,0),1.2)[...,None]; o=base*(1-k)+s*k
for (x,y),(rx,ry),q in (((333,488),(13,8),(341,503)),((408,503),(13,9),(396,512))):
    yy,xx=np.mgrid[:H,:H]; e=np.exp(-(((xx-x)/rx)**2+((yy-y)/ry)**2)**2)[...,None]; o=o*(1-e)+o[q[1]-2:q[1]+3,q[0]-2:q[0]+3].mean((0,1))*e
l=np.zeros((H*4,H*4),np.uint8); P=np.array([(355,464),(372,471.5),(390,481.5),(405,491.5),(418,502)])*4; cv2.polylines(l,[P.astype(np.int32)],False,255,5,cv2.LINE_AA); l=cv2.resize(l,(H,H),interpolation=cv2.INTER_AREA)[...,None]/255*.7; o=o*(1-l)+np.array([45,60,75])*l
g=cv2.cvtColor(b,cv2.COLOR_BGR2HSV); fond=(b[...,0]>b[...,2]*.95)&(b[...,2]<115)&(b[...,0]>60)
h=mask([(379,341),(396,317),(425,308),(455,296),(467,298),(466,311),(438,325),(438,362),(425,372),(400,374),(384,374)],0)
h=np.minimum(h,1-fond.astype(float)); h=cv2.GaussianBlur(h.astype(np.float32),(0,0),.6)
R=cv2.getRotationMatrix2D((381,358),-24,.88); R[0,2]+=343-381; R[1,2]+=471-358
hh=cv2.warpAffine(h,R,(H,H),flags=cv2.INTER_CUBIC).clip(0,1)[...,None]; w=cv2.warpAffine(b,R,(H,H),flags=cv2.INTER_CUBIC)
sh=cv2.GaussianBlur(np.roll(hh[...,0],(9,-3),(0,1)),(0,0),1.2)[...,None]*.55*mask([(300,470),(355,462),(430,510),(430,560),(300,560)],2)[...,None]; o=o*(1-sh)+np.array([180,140,170])*sh
o=o*(1-hh)+w*hh
m=mask([(300,430),(330,436),(353.5,461.5),(336,481),(313,500),(300,497)])[...,None]; o=o*(1-m)+a*m
cv2.imwrite('g/e_tashahhud.png',o.clip(0,255).astype(np.uint8)); cv2.imwrite('fz.png',cv2.resize(o[400:560,280:460].clip(0,255).astype(np.uint8),None,fx=5,fy=5,interpolation=2))
