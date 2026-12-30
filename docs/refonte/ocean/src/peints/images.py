"""Range les images peintes (/tmp/st8/*.png) dans images3.json et vignettes-styles3.json."""
import base64,io,json,os
from PIL import Image
D=os.path.dirname(os.path.abspath(__file__))+'/../'; I={}; V={}
def u(im,q): b=io.BytesIO(); im.save(b,'WEBP',quality=q,method=6); return 'data:image/webp;base64,'+base64.b64encode(b.getvalue()).decode()
for k,q in [('flou-neige',92),('flou-foret',92),('aplats-lune',84),('aplats-dunes',84),('lavis-monts',84),('lavis-pins',84),('gouache-allee',84),('gouache-colline',84)]:
    a=Image.open(f'/tmp/st8/{k}.png').convert('RGB'); I[k]=[u(a,q),u(Image.open(f'/tmp/st8/{k}-fx.png').convert('RGB'),80)]; V[k]=u(a.crop((34,0,866,1800)).resize((156,338),1),76); print(k,len(I[k][0])//1024)
json.dump(I,open(D+'images3.json','w')); json.dump(V,open(D+'vignettes-styles3.json','w'))
