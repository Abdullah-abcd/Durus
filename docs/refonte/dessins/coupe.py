from PIL import Image, ImageFilter, ImageDraw
import numpy as np, colorsys
O='/home/user/Durus/docs/refonte/maquette-12/img/'
Wi=Image.open('wet.webp').convert('RGB');Di=Image.open('dry.webp').convert('RGB')
W=np.array(Wi).astype(float);D=np.array(Di).astype(float)
df=np.abs(W-D).sum(2); r,g,b=W[...,0],W[...,1],W[...,2]
feuille=(df>45)&(g>b+3)&(g>r-22)
tronc=(r>120)&(r<222)&(g<150)&(r-b>42)&(b<125)
def poly(p):
    m=Image.new('L',Wi.size,0);ImageDraw.Draw(m).polygon(p,fill=255);return np.array(m)>0
def net(m,k=5):
    i=Image.fromarray((m*255).astype('uint8')).filter(ImageFilter.MedianFilter(k)); return i
def sort(nom,m,box,larg=None):
    a=net(m).filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(.8))
    for s,src in(('v',Wi),('s',Di)):
        # bord : la couleur de l'intérieur déborde, pas celle du fond
        k=np.array(net(m).filter(ImageFilter.MinFilter(5)))>0; c=np.array(src).astype(float); 
        for _ in range(5):
            acc=np.zeros_like(c);n=np.zeros(k.shape)
            for dx,dy in((1,0),(-1,0),(0,1),(0,-1)):
                kk=np.roll(k,(dy,dx),(0,1));cc=np.roll(c,(dy,dx),(0,1));acc+=cc*kk[...,None];n+=kk
            z=(~k)&(n>0);c[z]=acc[z]/n[z][:,None];k=k|z
        im=Image.fromarray(c.astype('uint8'));im.putalpha(a);im=im.crop(box)
        if larg: im=im.resize((larg,round(im.height*larg/im.width)),Image.LANCZOS)
        im.save(f'{O}o-{nom}-{s}.webp',quality=88,method=6);print(nom,s,im.size)
# palmiers moyens
from scipy import ndimage as N
def gros(m,mini=None):
    l,n=N.label(m); t=N.sum(m,l,range(1,n+1))
    return l==1+int(np.argmax(t)) if mini is None else np.isin(l,[i+1 for i,x in enumerate(t) if x>mini])
def y(a,b): 
    m=np.zeros(r.shape,bool);m[a:b]=1;return m
pA=poly([(640,825),(800,825),(848,868),(861,905),(861,978),(832,1025),(800,1045),(690,1045),(655,1030),(668,1000),(662,985),(630,960),(628,900)])
tA=poly([(722,958),(768,958),(772,1000),(764,1040),(776,1166),(722,1166)])
sort('palmA',gros((feuille&pA&y(0,1045))|(tronc&tA)),(625,828,866,1160))
pB=poly([(94,765),(335,770),(376,880),(376,915),(348,968),(338,968),(326,938),(304,938),(303,990),(286,988),(276,948),(225,960),(172,975),(110,975),(94,900)])
tB=poly([(180,905),(238,905),(228,1000),(222,1160),(166,1160),(176,990)])
sort('palmB',gros((feuille&pB)|(tronc&tB)),(92,766,378,1160))
sort('touffe',gros(feuille&(r<112)&poly([(655,1140),(830,1140),(830,1202),(655,1202)])),(660,1142,824,1202))
sort('coinG',feuille&poly([(0,1395),(210,1395),(210,1672),(0,1672)]),(0,1400,206,1672))
sort('coinD',feuille&poly([(585,1340),(941,1340),(941,1672),(585,1672)]),(588,1345,941,1672))
# fond : le tableau jusqu'au bord du sable
for s,src in(('v',Wi),('s',Di)): 
    src.crop((0,250,941,1129)).save(f'{O}o-fond-{s}.webp',quality=86,method=6)
bas=((feuille|(tronc&(poly([(0,1100),(90,1100),(90,1300),(0,1300)])|poly([(166,1100),(222,1100),(222,1215),(166,1215)])|poly([(300,1100),(345,1100),(345,1150),(300,1150)])|poly([(585,1100),(616,1100),(616,1166),(585,1166)])|poly([(722,1100),(775,1100),(775,1180),(722,1180)])|poly([(850,1100),(935,1100),(935,1250),(850,1250)]))))&poly([(0,1100),(941,1100),(941,1352),(0,1352)]))
sort('pied',gros(bas,400),(0,1120,941,1352))
for n in ['sable',(180,1380)],['ombre',(230,1330)],['eau',(440,1400)],['sec',(440,1500)],['murG',(330,1345)],['murD',(700,1330)]:
    if isinstance(n[1],tuple): print(n[0],Wi.getpixel(n[1]),Di.getpixel(n[1]))
