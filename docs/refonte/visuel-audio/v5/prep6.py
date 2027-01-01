# le masjid à l'arrivée : la mosquée Ibn Tulun découpée dans son image, sans le ciel
from PIL import Image, ImageFilter
import numpy as np, base64, io
a=np.asarray(Image.open('/mnt/project-files/durus/style-pays/chatgpt3/ibn-tulun.png').convert('RGB'))
s=np.array(Image.open('/tmp/v/ciel-ibn.png'))
al=255-s
x0,x1,y0,y1=225,900,540,1150
rgba=np.dstack([a,al])[y0:y1,x0:x1].astype(np.float32)
h,w=rgba.shape[:2]; yy,xx=np.mgrid[0:h,0:w]
rgba[...,3]*=np.clip(xx/5,0,1)*np.clip((w-xx)/5,0,1)*np.clip((h-yy)/28,0,1)
im=Image.fromarray(rgba.astype(np.uint8),'RGBA'); im.save('/tmp/v/masjid.png')
b=io.BytesIO(); im.save(b,'WEBP',quality=92,method=6)
open('images3.js','w').write('IMG.masjid="data:image/webp;base64,%s";\n'%base64.b64encode(b.getvalue()).decode())
