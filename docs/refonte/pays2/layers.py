import numpy as np
from PIL import Image, ImageFilter, ImageDraw
from scipy import ndimage
im=np.array(Image.open("oasis.png").convert("RGB")).astype(float); H,W,_=im.shape
r,g,b=im[...,0],im[...,1],im[...,2]
# ciel : pixels clairs reliés au haut de l'image
light=(r>225)&(g>165)&(b>140)
lab,n=ndimage.label(light); top=set(lab[0])-{0}
sky=np.isin(lab,list(top)); sky=ndimage.binary_closing(sky,iterations=2)&light; sky[600:]=False
# ciel repeint sans nuages (couleurs prises dans la colonne sans nuages), puis des nuages neufs, qui bouclent sans couture
col=np.median(im[:,240:272],axis=1); col[290:]=col[285:290].mean(0); col=ndimage.uniform_filter1d(col,9,axis=0); top_grad=col
def nuages(nom,amas,teinte,ombre):
    S=4; c=Image.new("RGBA",(1024*S,512*S),teinte+(0,)); d=ImageDraw.Draw(c)
    for cx,base,ronds in amas:
        for off in (-1024,0,1024):
            x0=cx+off
            for dx,dy,rr,teint in [(q[0],q[1],q[2],teinte) for q in ronds]+[(q[0]*.9,q[1]*.35+22,q[2]*.8,ombre) for q in ronds]:
                d.ellipse([(x0+dx-rr)*S,(base+dy-rr)*S,(x0+dx+rr)*S,(base+dy+rr)*S],fill=teint+(255,))
            xs=[q[0]-q[2] for q in ronds]+[q[0]+q[2] for q in ronds]
            d.rectangle([(x0+min(xs)+30)*S,base*S,(x0+max(xs)-30)*S,512*S],fill=ombre+(255,))
    c.resize((1024,512),Image.LANCZOS).save("page/"+nom+".png")
G=[(-70,0,62),(10,-40,88),(90,0,55),(140,25,38)]
D=[(-90,10,55),(-20,-20,70),(70,-95,105),(160,-30,75),(225,15,50)]
nuages("nuages-pres",[(60,300,G),(440,330,D),(820,345,G)],(250,235,210),(249,222,196))
P=[(-50,0,32),(0,-18,45),(50,0,30)]
nuages("nuages-loin",[(200,225,P),(600,180,P),(930,250,P)],(251,221,200),(250,212,192))
a=sky.astype(float)
# vent : seulement les palmes (vert foncé, autour du haut de chaque tronc) et les feuilles du premier plan. Ni sol, ni buissons, ni murs.
water=Image.new("L",(W,H),0); ImageDraw.Draw(water).polygon([(222,608),(296,608),(402,912),(96,912)],fill=255); water=np.array(water.filter(ImageFilter.MinFilter(7)))>0
yy,xx=np.mgrid[0:H,0:W]
feuille=(g>r*0.95)&(g>b*0.85)&(r<135)&(g<165)
w=np.zeros((H,W))
for cx,cy,rx,ry in [(48,548,105,115),(146,540,62,52),(362,540,62,52),(468,552,100,115)]:
    e=np.sqrt(((xx-cx)/rx)**2+((yy-cy)/ry)**2)
    z=feuille&(e<1)&(yy<cy+38)
    w[z]=np.maximum(w[z],np.clip((e[z]-.12)/.6,0,1))
devant=feuille&(yy>765)&((xx<130)|(xx>385))&(r<90)
w[devant]=np.clip((900-yy[devant])/110,0,1)
w=ndimage.grey_dilation(w,size=3); w=ndimage.gaussian_filter(w,1.6)
m=np.dstack([w*255, ndimage.gaussian_filter(sky.astype(float),0.6)*255, water*255]).astype(np.uint8)
Image.fromarray(m,"RGB").save("page/masque.png")
Image.fromarray(np.repeat(top_grad[:,None,:],4,axis=1).astype(np.uint8)).save("page/ciel.png")
Image.fromarray(np.dstack([w*255,sky*255,water*255]).astype(np.uint8)).save("dbg.png")
