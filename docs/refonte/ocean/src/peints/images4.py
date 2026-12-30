"""Range les images peintes (/tmp/st9/*.png) dans images4.json et vignettes-styles4.json."""
import base64,io,json,os
from PIL import Image
D=os.path.dirname(os.path.abspath(__file__))+'/../'; I={}; V={}
def u(im,q): b=io.BytesIO(); im.save(b,'WEBP',quality=q,method=6); return 'data:image/webp;base64,'+base64.b64encode(b.getvalue()).decode()
for k in ('foret','neige','allee','lac'):
    a=Image.open(f'/tmp/st9/{k}.png').convert('RGB'); n=f'r4{k}-{k}'; I[n]=[u(a,87),u(Image.open(f'/tmp/st9/{k}-fx.png').convert('RGB'),80)]; V[n]=u(a.crop((34,300,866,1204)).resize((156,170),1),78); print(k,len(I[n][0])//1024)
json.dump(I,open(D+'images4.json','w')); json.dump(V,open(D+'vignettes-styles4.json','w'))
