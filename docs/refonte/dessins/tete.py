import cv2,numpy as np
from gomme import fond
i=cv2.imread('f_incline.png'); F,_=fond(i); F=cv2.GaussianBlur(F,(0,0),2)
P=np.array([(468,240),(515,215),(600,215),(600,345),(435,345),(435,322),(452,300),(470,284)],np.int32); z=np.zeros((640,640),np.uint8); cv2.fillPoly(z,[P],1)
m=((np.abs(i.astype(int)-F).sum(2)>40).astype(np.uint8)&z); m=cv2.morphologyEx(m,cv2.MORPH_OPEN,np.ones((3,3),np.uint8)); m=cv2.dilate(m,np.ones((3,3),np.uint8))
a=cv2.GaussianBlur(m.astype(np.float32),(0,0),.7)[...,None]; big=cv2.GaussianBlur(cv2.dilate(m,np.ones((5,5),np.uint8)).astype(np.float32),(0,0),1)[...,None]
o=i*(1-big)+F*big; M=np.float32([[1,0,-13],[0,1,1]]); aa=cv2.warpAffine(a,M,(640,640))[...,None]; w=cv2.warpAffine(i,M,(640,640)); o=o*(1-aa)+w*aa
cv2.imwrite('f_incline.png',o.astype(np.uint8)); cv2.imwrite('fz.png',cv2.resize(o[200:360,380:580].astype(np.uint8),None,fx=4,fy=4))
