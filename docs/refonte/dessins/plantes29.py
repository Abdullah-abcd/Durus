# python3 plantes29.py planche.png nom dossier : découpe une planche « quatre tailles sur une ligne » en nom1..4.webp, sans la ligne du sol.
import sys,subprocess,os,numpy as np
from PIL import Image
src,nom,out=sys.argv[1:4]; im=Image.open(src).convert('RGB'); im=im.resize((im.width*2,im.height*2),Image.LANCZOS); a=np.asarray(im).astype(int)
n=np.abs(a-a[4:12,4:12].reshape(-1,3).mean(0)).max(2)>26; H,W=n.shape
l=n.mean(1); sol=next((y for y in range(H-1,H//2,-1) if l[y]>.72),None)           # la ligne du sol, si elle existe
if sol is None: bas=np.where(n.any(1))[0].max()
else:
    y=sol
    while l[y]>.5: y-=1
    bas=y-1
m=n[:bas].any(0); x=0; seg=[]
while x<W:
    if m[x]:
        d=x
        while x<W and m[x:x+26].any(): x+=1
        seg.append((d,x))
    x+=1
seg=[s for s in seg if s[1]-s[0]>24]; print(nom,'sol',sol,seg); assert len(seg)==4
D=os.path.dirname(os.path.abspath(__file__))
for i,(d,f) in enumerate(seg,1):
    b=im.crop((max(0,d-4),0,min(W,f+4),bas)); c=Image.new('RGB',(b.width+40,b.height+60),tuple(a[6,6])); c.paste(b,(20,40)); c.save('/tmp/pl.png')
    subprocess.run([sys.executable,D+'/decoupe27.py','/tmp/pl.png',f'{out}/{nom}{i}.webp',['','220','300','420','520'][i]],check=True)
