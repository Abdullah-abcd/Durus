from ass1 import *
import cv2
I=Image.open('g/zd_index.png').convert('RGB')
MI=[(222,302),(184,298),(200,265),(215,238),(228,242),(260,240),(326,233.5),(350,237),(390,235),(415,241),(447,256),(448,267),(438,271.5),(422,268),(410,262),(385,260),(352,266),(366,300),(358,315),(340,331),(323,340),(312,349),(295,345),(284,336),(262,330),(240,320)]
h=I.convert('RGBA'); h.putalpha(masque(I.size,MI,.6)); h=h.crop((180,228,452,352)); e=.335; h=h.resize((round(272*e),round(124*e)),Image.LANCZOS).rotate(-25,expand=True,resample=Image.BICUBIC)
def index(n,o):
    im=Image.open(n).convert('RGB'); a=cv2.cvtColor(np.array(im),cv2.COLOR_RGB2BGR)
    z=[(335,481),(352,463),(372,470),(395,483),(410,497),(418,512),(414,520),(406,525),(393,526),(384,522),(368,507),(346,497)]
    m=(np.array(masque(im.size,z,.3))>40).astype('uint8')*255; m=cv2.dilate(m,np.ones((3,3),'uint8'))
    # l'habit sous la main : dégradé pris juste autour
    b=cv2.inpaint(a,m,7,cv2.INPAINT_TELEA); b2=cv2.GaussianBlur(b,(0,0),4); mf=cv2.GaussianBlur(m,(0,0),1)[...,None]/255.
    im=Image.fromarray(cv2.cvtColor((a*(1-mf)+b2*mf).astype('uint8'),cv2.COLOR_BGR2RGB)).convert('RGBA')
    L=Image.new('RGBA',im.size); L.alpha_composite(h,(326,455)); q=np.array(L); ma=np.array(masque(im.size,[(313,501),(333,482),(352,462.5),(360,440),(460,440),(460,560),(313,560)],.5))/255.; q[...,3]=(q[...,3]*ma).astype('uint8')
    al=Image.fromarray(q[...,3]); s=Image.new('RGBA',im.size,(110,75,135,0)); t=Image.new('L',im.size,0); t.paste(al,(-3,6)); s.putalpha(t.filter(ImageFilter.GaussianBlur(3)).point(lambda v:int(v*.45))); im.alpha_composite(s); im.alpha_composite(Image.fromarray(q)); im.convert('RGB').save(o)
index('h_assis.png','h_tash1.png'); index('h_dernier.png','h_index.png')
d=Image.open('h_dernier.png').convert('RGB')
for n in ('droite','gauche'):
    s=Image.open(f'e_{n}.png').convert('RGB'); d2=d.copy(); d2.paste(s,(0,0),masque(d.size,[(205,30),(400,30),(400,222),(205,222)],4)); d2.save(f'h_{n}.png')
S=Image.new('RGB',(1800,1240))
for i,n in enumerate(['tash1','index','droite','gauche']): S.paste(Image.open(f'h_{n}.png').crop((110,40,470,600)).resize((450,700)),(i*450,0))
S.paste(Image.open('h_index.png').crop((280,420,460,560)).resize((694,540),3),(0,700)); S.paste(Image.open('g/ze_mains.png'),(700,700)) if __import__('os').path.exists('g/ze_mains.png') else 0; S.save('v5.png')
