# mains ouvertes, paumes vers le ciel, jointes, dans l'oasis (mains de doua26, décor de ia1)
import numpy as np
from PIL import Image,ImageDraw,ImageFilter
from scipy import ndimage as nd
d=Image.open('/home/user/Durus/docs/refonte/maquette-12/img/doua26.webp').convert('RGB'); W=d.size[0]; d=d.resize((1024,1024),Image.LANCZOS); a=np.asarray(d).astype(float)
import cv2
def main(poly):
    m=Image.new('L',d.size); ImageDraw.Draw(m).polygon([(x*1024/395,y*1024/395) for x,y in poly],fill=255); z=np.asarray(m)>0
    g=np.where(z,cv2.GC_PR_FGD,cv2.GC_BGD).astype('uint8'); g[nd.binary_erosion(z,iterations=45)]=cv2.GC_FGD
    cv2.grabCut(cv2.cvtColor(np.asarray(d),cv2.COLOR_RGB2BGR),g,None,np.zeros((1,65)),np.zeros((1,65)),6,cv2.GC_INIT_WITH_MASK); f=(g==1)|(g==3)
    f=nd.binary_opening(f,iterations=2); lab,n=nd.label(f); t=nd.sum(f,lab,range(1,n+1)); f=nd.binary_fill_holes(lab==1+int(np.argmax(t))); f[1020:]=f[1019]; return f
G=main([(77,140),(98,140),(112,160),(120,110),(138,92),(160,92),(177,130),(180,170),(165,215),(146,255),(147,290),(112,396),(10,396),(78,258),(76,200)])
q=a.copy(); t=np.array([242,178,150.]); 
# traits adoucis, couleurs pastel
l=q.max(2); k=np.clip((95-l)/60,0,1)[...,None]; q=q*(1-k)+np.array([188,112,100.])*k; q=q*.62+np.where((q[...,2:3]>200),np.array([255,244,222.]),np.array([250,196,172.]))*.38
jn=(q[...,1]>q[...,0]*.86)&(q[...,2]<175)&(a.max(2)>100); q[jn]=q[jn]*.35+np.array([252,206,182.])*.65
al=np.asarray(Image.fromarray((G*255).astype('uint8')).filter(ImageFilter.GaussianBlur(1.2)))
H=Image.fromarray(np.dstack([q,al]).clip(0,255).astype('uint8'),'RGBA')
if __name__=='__main__':
    f=Image.open('/tmp/s/g/ia1.png').convert('RGBA').resize((1024,1024),Image.LANCZOS)
    e=ImageDraw.Draw(f); ar=np.asarray(f)
    v=ar[600:785,560][:, :3]; e.polygon([(400,640),(620,640),(660,788),(360,788)],fill=(150,197,190)); [e.rounded_rectangle((470-i*9%40,650+i*22,550+i*7%30,655+i*22),3,fill=(214,214,160)) for i in range(6)]
    e.rectangle((150,790,870,1024),fill=tuple(int(x) for x in ar[815,60])); T=lambda m,c:e.polygon([(112+m*1.15,843+m*.55),(905-m*1.15,843+m*.55),(1050-m*1.7,1030),(-26+m*1.7,1030)],fill=c); T(0,(160,136,182)); T(22,(196,190,192)); T(62,(174,148,194))
    p=Image.open('/tmp/s/g/ia1.png').convert('RGBA').resize((1024,1024),Image.LANCZOS); mm=Image.new('L',f.size); ImageDraw.Draw(mm).ellipse((820,680,985,880),fill=255); f.paste(p,(0,0),mm.filter(ImageFilter.GaussianBlur(10)))
    c=Image.new('RGBA',f.size); bb=H.getbbox(); print(bb)
    g=H.crop(bb); g=g.rotate(-6,Image.BICUBIC,expand=True); e=.92; g=g.resize((int(g.size[0]*e),int(g.size[1]*e)),Image.LANCZOS); x=512-g.size[0]+18; y=1024-g.size[1]+70
    c.alpha_composite(g,(x,y)); m=c.transpose(Image.FLIP_LEFT_RIGHT); 
    s=Image.new('RGBA',f.size,(90,50,110,0)); al=np.maximum(np.asarray(c)[...,3],np.asarray(m)[...,3]); s.putalpha(Image.fromarray((nd.gaussian_filter(al.astype(float),14)*.4).astype('uint8'))); f.alpha_composite(s); f.alpha_composite(m); f.alpha_composite(c); f.convert('RGB').resize((640,640),Image.LANCZOS).save('/home/user/Durus/docs/refonte/maquette-12/img/v-doua.webp',quality=88,method=6); f.convert('RGB').save('/tmp/s/dd.png')
