# mains de l'invocation, paumes vers le ciel (dessin du2), posées sur l'oasis de ChatGPT
import numpy as np,cv2,sys
from PIL import Image,ImageFilter
from scipy import ndimage as nd
S=sys.argv[1] if len(sys.argv)>1 else '/tmp/s/m/du2.png'
d=Image.open(S).convert('RGB'); a=np.asarray(d).astype(float); r,g,b=a[...,0],a[...,1],a[...,2]
peau=(r>215)&(r-b>25)&(g<225)&(r-g>28); man=(a.min(2)>236)
Y,X=np.mgrid[:640,:640]; zone=(X>125)&(Y>262)&(Y>300-(X-130)*.25-60)
m=(peau|man)&zone; m[:,:355]&=~man[:,:355]
g0=np.where(m,cv2.GC_PR_FGD,cv2.GC_BGD).astype('uint8'); g0[nd.binary_erosion(m,iterations=5)]=cv2.GC_FGD; g0[zone&nd.binary_dilation(m,iterations=7)&(g0==cv2.GC_BGD)]=cv2.GC_PR_BGD
cv2.grabCut(cv2.cvtColor(np.asarray(d),cv2.COLOR_RGB2BGR),g0,None,np.zeros((1,65)),np.zeros((1,65)),5,cv2.GC_INIT_WITH_MASK)
f=(g0==1)|(g0==3); f=nd.binary_opening(f,iterations=2); lab,n=nd.label(f); t=nd.sum(f,lab,range(1,n+1)); f=nd.binary_fill_holes(lab==1+int(np.argmax(t)))
trou=(X>310)&(X<352)&(Y>318)&(Y<352)&~peau; f&=~nd.binary_dilation(trou&(b>g+4),iterations=2)&True; f=nd.binary_erosion(f,iterations=1); al=Image.fromarray((f*255).astype('uint8')).resize((1280,1280),Image.LANCZOS).filter(ImageFilter.GaussianBlur(2.6)).point(lambda v:max(0,min(255,int((v-70)*1.6))))
h=np.asarray(d.resize((1280,1280),Image.LANCZOS)).astype(float)
# lumière chaude du matin
blanc=(h.min(2)>205)[...,None]; h=np.where(blanc,h*np.array([1.,.985,.94]),h*np.array([.985,1.02,.86])); H=Image.fromarray(np.dstack([h.clip(0,255),np.asarray(al)]).astype('uint8'),'RGBA')
o=Image.open('/mnt/project-files/durus/style-pays/chatgpt2/lieu-2.png').convert('RGB'); o=o.crop((0,60,941,1001)).resize((1280,1280),Image.LANCZOS).filter(ImageFilter.GaussianBlur(5)).convert('RGBA')
e=.98; H=H.resize((int(1280*e),)*2,Image.LANCZOS); c=Image.new('RGBA',o.size); c.alpha_composite(H,(1280-H.size[0]+2,1280-H.size[1]+12))
# la manche continue jusqu'au bord
A=np.asarray(c).copy(); A[-14:]=A[-15]; A[:,-3:]=A[:,-4:-3]; c=Image.fromarray(A)
s=Image.fromarray((nd.gaussian_filter(np.asarray(c)[...,3].astype(float),22)*.33).astype('uint8')); z=Image.new('RGBA',o.size,(70,50,100,0)); z.putalpha(s); q=Image.new('RGBA',o.size); q.alpha_composite(z,(0,16)); o.alpha_composite(q)
# une lumière douce descend du ciel sur les paumes
L=np.zeros((1280,1280)); yy,xx=np.mgrid[:1280,:1280]; w=150+yy*.16; L=np.exp(-((xx-470)/w)**2)*np.clip(1-yy/760,0,1)*95; l=Image.new('RGBA',o.size,(255,246,214,0)); l.putalpha(Image.fromarray(L.astype('uint8'))); o.alpha_composite(l)
o.alpha_composite(c); o.convert('RGB').resize((720,720),Image.LANCZOS).save('/home/user/Durus/docs/refonte/maquette-12/img/v-doua.webp',quality=90,method=6); o.convert('RGB').resize((720,720)).save('/tmp/s/o1.png')
