from PIL import Image, ImageFilter
import numpy as np, base64, io
from scipy import ndimage
def uri(arr,fmt):
    b=io.BytesIO(); Image.fromarray(arr).save(b,fmt,**({'quality':92,'method':6} if fmt=='WEBP' else {'optimize':True}))
    return 'data:image/%s;base64,'%fmt.lower()+base64.b64encode(b.getvalue()).decode()
def masque(s):
    return np.asarray(Image.fromarray((s*255).astype(np.uint8)).filter(ImageFilter.MedianFilter(3)).filter(ImageFilter.GaussianBlur(.8)))
def ciel_png(s):
    z=np.zeros_like(s); return uri(np.dstack([z,z,s]),'PNG')
out=''
# 1. le masjid et son sentier (image dessinée ici par FLUX.2-klein)
im=Image.open('/home/user/visuel-audio/v6/masjid-source.png').convert('RGB').resize((941,1672),Image.LANCZOS).filter(ImageFilter.UnsharpMask(2,60,2))
a=np.asarray(im).astype(int); r,g,b=a[...,0],a[...,1],a[...,2]; yy,xx=np.mgrid[0:1672,0:941]
turquoise=(b>r+25)&(g>r+25)&(g>150)&(yy<820)
coupe=turquoise.copy(); coupe[343:353,690:760]=True
l,_=ndimage.label(~coupe)
bas=np.isin(l,[k for k in np.unique(l[-1]) if k])
sky=~bas&(yy<820)&~((yy>=343)&(yy<353)&(xx>=690)&(xx<760)&~turquoise&(yy>400))
s=masque(sky); out+='IMG.chemin="%s";IMG.chemin_ciel="%s";\n'%(uri(np.asarray(im),'WEBP'),ciel_png(s))
Image.fromarray(s).save('/tmp/ia/ciel-chemin.png')
# 2. la ruelle : ses propres pétales, découpés puis animés
a=np.asarray(Image.open('/mnt/project-files/durus/style-pays/chatgpt/prefere-1.png').convert('RGB')).copy()
i=a.astype(int); r,g,b=i[...,0],i[...,1],i[...,2]
l,n=ndimage.label((r>215)&(r-g>45)&(b>g+5))
pet=[]
for k,sl in enumerate(ndimage.find_objects(l)):
    y0,x0=sl[0].start,sl[1].start; y1,x1=sl[0].stop,sl[1].stop
    if not any(abs(x0-X)<6 and abs(y0-Y)<6 for X,Y in [(427,278),(682,380),(845,673),(646,918),(488,942),(232,1031)]): continue
    Y0,Y1,X0,X1=y0-6,y1+6,x0-6,x1+6
    m=ndimage.binary_dilation(l[Y0:Y1,X0:X1]==k+1,iterations=1)
    alpha=np.asarray(Image.fromarray((m*255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(.7)))
    pet.append({'x':(x0+x1)//2,'y':(y0+y1)//2,'w':X1-X0,'h':Y1-Y0,'u':uri(np.dstack([a[Y0:Y1,X0:X1],alpha]),'PNG')})
    trou=ndimage.binary_dilation(l[Y0:Y1,X0:X1]==k+1,iterations=4)
    zone=a[Y0:Y1,X0:X1].astype(float); idx=ndimage.distance_transform_edt(trou,return_distances=False,return_indices=True)
    zone=zone[idx[0],idx[1]]
    for _ in range(20): zone[trou]=ndimage.uniform_filter(zone,(5,5,1))[trou]
    a[Y0:Y1,X0:X1]=zone.clip(0,255).astype(np.uint8)
i=a.astype(np.float32); r,g,b=i[...,0],i[...,1],i[...,2]; yy=np.mgrid[0:a.shape[0],0:a.shape[1]][0]; lum=.3*r+.59*g+.11*b
sky=(((b>r+28)&(g>r+20))|((b>=r-4)&(g>=r)&(lum>190))|((r>244)&(g>232)&(b>208)))&(yy<720)&(lum>150)
sky&=(yy<470)|((b>r+10)&(yy<600))
out+='IMG.portes="%s";IMG.portes_ciel="%s";\nconst PETALES=%s;\n'%(uri(a,'WEBP'),ciel_png(masque(sky)),__import__('json').dumps(pet))
open('/home/user/visuel-audio/v6/images2.js','w').write(out)
Image.fromarray(a).save('/tmp/ia/portes-net.png')
print(len(pet),'petales')
