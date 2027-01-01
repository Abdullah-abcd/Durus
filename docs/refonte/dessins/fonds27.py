# jardin : ciel sans nuages, herbe douce au lieu du sable ; intérieur de la masjid tel quel
import numpy as np
from PIL import Image,ImageDraw,ImageFilter
from scipy import ndimage as nd
O='/home/user/Durus/docs/refonte/maquette-12/img/v-'; rng=np.random.default_rng(4)
a=np.asarray(Image.open('/tmp/s/g/jar1.png').convert('RGB')).astype(float); H,W=a.shape[:2]
# ciel : dégradé du matin, sans les nuages coupés
nu=(np.abs(a-np.array([255,240,215])).max(2)<30); nu[112:]=0; nu=nd.binary_dilation(nu,iterations=3); nu[108:]=0
col=nd.gaussian_filter1d(a[:320,260],6,axis=0); a[:108][nu[:108]]=np.repeat(col[:108,None],W,1)[nu[:108]]
a[:109]=np.repeat(col[:109,None],W,1)*1.0
# herbe
s=np.abs(a-np.array([253,219,192])).max(2)<14; s[:405]=0; lab,n=nd.label(s); t=nd.sum(s,lab,range(1,n+1)); s=nd.binary_fill_holes(lab==1+int(np.argmax(t)))
y=np.linspace(0,1,H)[:,None,None]; h=np.array([150,190,140.])*(1-y)+np.array([112,164,122.])*y
yy,xx=np.mgrid[:H,:W]; lum=np.exp(-(((xx-300)/210)**2+((yy-560)/170)**2)); h=h+lum[...,None]*np.array([34,26,6.])
im=Image.new('L',(W*2,H*2)); d=ImageDraw.Draw(im); 
for _ in range(230):
    x=rng.uniform(40,W); q=rng.uniform(430,H); k=2.2+3.6*(q-400)/500
    for u in (-.6,0,.6): d.line((x*2,q*2,(x+u*k)*2,(q-k*(1.6-abs(u)*.5))*2),fill=int(rng.uniform(70,150)),width=2)
g=np.asarray(im.resize((W,H),Image.LANCZOS)).astype(float)[...,None]/255; h=h*(1-g*.55)+np.array([78,136,104.])*g*.55
m=nd.gaussian_filter(s.astype(float),.7)[...,None]; a=a*(1-m)+h*m
Image.fromarray(a.clip(0,255).astype('uint8')).resize((768,1344),Image.LANCZOS).save(O+'jardin.webp',quality=86,method=6)
Image.open('/tmp/s/g/int1.png').convert('RGB').resize((768,1344),Image.LANCZOS).save(O+'interieur.webp',quality=86,method=6)
