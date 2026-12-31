from ass1 import *
def lignes2(im,poly):return Image.fromarray(lignes(np.array(im.convert('RGB')),132,poly)).convert('RGBA')
src=np.array(Image.open('e_assis.png').convert('RGB'))
im=bas(src,186)
# plus de pied à plat dessous : la hanche descend jusqu'au tapis, derrière le pied droit
im2=Image.fromarray(lignes(src,132,[(138,570),(140,540),(152,516),(186,508),(203,498),(214,512),(221,530),(221,566)])).convert('RGBA')
from gomme import lisse
h=lisse([(195,462),(195,496),(198,528),(207,553),(224,565.5),(262,567),(300,560),(285,505),(245,462)])
yy,xx=np.mgrid[:640,:640]; m=np.array(masque(im2.size,h,.5))/255.; fade=np.clip((yy-478)/40.,0,1)*np.clip((292-xx)/60.,0,1)
u=np.exp(-((xx-206-(yy-500)*.12)/7.)**2)*.5; c=np.array([176,146,200.])*(1-u[...,None])+np.array([150,118,182.])*u[...,None]
im2.alpha_composite(Image.fromarray(np.dstack([c,255*m*fade]).clip(0,255).astype('uint8'),'RGBA'))
k=4;c=Image.new('RGBA',(640*k,640*k));d=ImageDraw.Draw(c); g=[q for q in h[:14*4] if q[1]>488]; d.line([(x*k,y*k) for x,y in g],fill=(28,16,40,255),width=6,joint='curve'); im2.alpha_composite(c.resize((640,640),Image.LANCZOS))
tmp=np.array(im2.convert('RGB')); 
# pied droit dressé + habit par-dessus
import ass1; sv=ass1.lignes; ass1.lignes=lambda a,x,p,flou=.7:a
sm=ass1.masque; 
im3=bas(tmp,166,.33); ass1.lignes=sv
# le pied gauche sort sous la jambe droite, vers nous
s=Image.open('e_assis.png').convert('RGBA'); pg=[(144.5,553),(146,547),(152,541),(160,535),(172,532),(188,527),(203,511),(216,519),(217,557),(190,558),(165,556),(152,560),(146,558)]
s.putalpha(masque(s.size,pg,.5)); s=s.crop((140,505,220,564)); a=np.array(s).astype(float); a[...,:3]*=(1.12,1.12,1.0); s=Image.fromarray(a.clip(0,255).astype('uint8'))
s=s.resize((86,52),Image.LANCZOS).rotate(24,expand=True,resample=Image.BICUBIC); 
p=Image.new('RGBA',(640,640)); p.alpha_composite(s,(226,512)); m=np.array(p)
# coupé par le bas de l'habit
cou=np.array(masque((640,640),[(200,563),(262,566),(300,569),(340,572),(340,620),(200,620)],.5))/255.; m[...,3]=(m[...,3]*cou).astype('uint8')
om=Image.new('RGBA',(640,640)); ImageDraw.Draw(om).ellipse((238,578,330,594),fill=(20,0,20,110)); im3.alpha_composite(om.filter(ImageFilter.GaussianBlur(4))); im3.alpha_composite(Image.fromarray(m))
im3.convert('RGB').save('h_dernier.png')
bas(src).convert('RGB').save('h_assis.png')
S=Image.new('RGB',(1360,1520))
for i,n in enumerate(['h_assis','h_dernier']): S.paste(Image.open(n+'.png').crop((120,420,460,610)).resize((1360,760),3),(0,760*i))
S.save('v5.png')
