from PIL import Image, ImageFilter
import numpy as np, base64, io
B='/mnt/project-files/durus/style-pays/'
def uri(arr,fmt):
    buf=io.BytesIO(); Image.fromarray(arr).save(buf,fmt,**({'quality':90,'method':6} if fmt=='WEBP' else {'optimize':True}))
    return 'data:image/%s;base64,'%fmt.lower()+base64.b64encode(buf.getvalue()).decode()
out='';
for nom,f,limite in [('chemin','chatgpt3/wadi-rum.png',900),('portes','chatgpt/prefere-1.png',720)]:
    a=np.asarray(Image.open(B+f).convert('RGB')); r,g,b=[a[...,i].astype(np.float32) for i in range(3)]
    H,W=r.shape; yy=np.mgrid[0:H,0:W][0]; lum=.3*r+.59*g+.11*b
    sky=(((b>r+28)&(g>r+20))|((b>=r-4)&(g>=r)&(lum>190))|((r>244)&(g>232)&(b>208)))&(yy<limite)&(lum>150)
    if nom=='portes': sky&=(yy<470)|((b>r+10)&(yy<600))
    s=np.asarray(Image.fromarray((sky*255).astype(np.uint8)).filter(ImageFilter.MedianFilter(3)).filter(ImageFilter.GaussianBlur(.8)))
    z=np.zeros_like(s); m1=np.dstack([z,z,s])
    out+='IMG.%s="%s";IMG.%s_ciel="%s";\n'%(nom,uri(a,'WEBP'),nom,uri(m1,'PNG'))
    Image.fromarray(s).save('/tmp/v/ciel-%s.png'%nom)
open('images2.js','w').write(out)
