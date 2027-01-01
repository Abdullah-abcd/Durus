"""Les deux ruelles (déjà découpées) au format du nouveau moteur."""
import numpy as np, json
from PIL import Image
from scipy import ndimage
for n,nom,det,pen in [(1,"Aux pétales","La première ruelle, ton doré",.1),(3,"Pastel","La troisième, nuages bleutés",-.1)]:
    d=json.loads(open(f"page6/scene{n}.js").read().split(f"[{n}]=",1)[1].rstrip(";\n"))
    base=np.array(Image.open(f"page6/base{n}.webp").convert("RGB"))
    ciel=np.array(Image.open(f"page6/masque{n}.png").convert("RGB"))[...,1]
    Image.fromarray(np.dstack([base,255-ciel])).save(f"v6/s/ruelle{n}-decor.webp",quality=92,method=6)
    for a,b in [(f"nuage{n}",f"ruelle{n}-ciel"),(f"pieces{n}",f"ruelle{n}-pieces"),(f"fond{n}",f"ruelle{n}-fond")]:
        open(f"v6/s/{b}.webp","wb").write(open(f"page6/{a}.webp","rb").read())
    s=dict(id=f"ruelle{n}",nom=nom,detail=det,meteo="pluie",penchant=pen,balance=True,pieces=d["pieces"],fleurs=d["fleurs"],sols=d["sols"],murs=d["murs"])
    open(f"v6/s/ruelle{n}.js","w").write(f'(window.SCENE=window.SCENE||{{}})["ruelle{n}"]='+json.dumps(s,separators=(",",":"),ensure_ascii=False)+";\n")
