"""Commun à toutes les images, après propre.py : une fleur reste entière (morceaux réunis) et rien de la maison
(toit en terre cuite) ne bouge avec les plantes. python3 fusion.py dossier noms..."""
import numpy as np, json, sys
from PIL import Image
from scipy import ndimage

def fusion(dossier,nom):
    t=open(f"{dossier}/{nom}.js").read(); deb=t.index("]=")+2; d=json.loads(t[deb:].rstrip().rstrip(";"))
    if not d["pieces"]: return
    atlas=np.array(Image.open(f"{dossier}/{nom}-pieces.webp").convert("RGBA"))
    orig=np.array(Image.open(f"{dossier}/{nom}-fond.webp").convert("RGB"))
    dec=np.array(Image.open(f"{dossier}/{nom}-decor.webp").convert("RGBA"))
    r,g,b=[orig[...,k].astype(int) for k in range(3)]
    toit=(r>140)&(r-g>45)&(b<135)&(r-b>65)&(g>50)
    toit=ndimage.binary_opening(toit,iterations=1)
    lab,k=ndimage.label(toit); taille=ndimage.sum(toit,lab,np.arange(1,k+1)); toit=np.isin(lab,1+np.where(taille>250)[0])
    zone=ndimage.binary_dilation(toit,iterations=3)&((r-g>25)|toit)
    L=[]; rendu=0
    for ax,ay,w,h,x,y,px,py,amp,vit,ph,bob in d["pieces"]:
        v=atlas[ay:ay+h,ax:ax+w].copy()
        coupe=zone[y:y+h,x:x+w]&(v[...,3]>0)
        rendu+=int(coupe.sum()); v[...,3][coupe]=0
        dec[y:y+h,x:x+w][coupe]=np.dstack([orig[y:y+h,x:x+w],np.full(coupe.shape,255,np.uint8)])[coupe]
        m=v[...,3]>128
        if m.sum()<40: continue
        yy,xx=np.where(m); c=v[...,:3][m].astype(int)
        rose=((c[:,0]>190)&(c[:,0]-c[:,1]>35)&(c[:,2]>110)).mean()
        L.append(dict(v=v,x=x,y=y,p=(px,py),amp=amp,vit=vit,ph=ph,bob=bob,aire=int(m.sum()),cx=x+xx.mean(),cy=y+yy.mean(),fleur=rose>.45))
    pere=list(range(len(L)))
    def chef(i):
        while pere[i]!=i: pere[i]=pere[pere[i]]; i=pere[i]
        return i
    def plein(q):
        m=np.zeros(orig.shape[:2],bool); h,w=q["v"].shape[:2]; m[q["y"]:q["y"]+h,q["x"]:q["x"]+w]=q["v"][...,3]>128; return m
    masques=[plein(q) if q["fleur"] else None for q in L]
    for i,a in enumerate(L):
        for j,b_ in enumerate(L):
            if j<=i or not (a["fleur"] and b_["fleur"]): continue
            ra,rb=(a["aire"]/np.pi)**.5,(b_["aire"]/np.pi)**.5
            dist=np.hypot(a["cx"]-b_["cx"],a["cy"]-b_["cy"])
            if dist>ra+rb+12: continue
            touche=(ndimage.binary_dilation(masques[i],iterations=4)&masques[j]).sum()
            petit=min(a["aire"],b_["aire"])
            if touche and (dist<.75*(ra+rb) or petit<.3*max(a["aire"],b_["aire"])): pere[chef(j)]=chef(i)
    groupes={}
    for i in range(len(L)): groupes.setdefault(chef(i),[]).append(L[i])
    vign=[]; lst=[]
    for g_ in sorted(groupes.values(),key=lambda g_:(any(q["fleur"] for q in g_),)):
        gros=max(g_,key=lambda q:q["aire"])
        x0=min(q["x"] for q in g_); y0=min(q["y"] for q in g_)
        x1=max(q["x"]+q["v"].shape[1] for q in g_); y1=max(q["y"]+q["v"].shape[0] for q in g_)
        toile=Image.new("RGBA",(x1-x0,y1-y0))
        for q in g_: toile.alpha_composite(Image.fromarray(q["v"],"RGBA"),(q["x"]-x0,q["y"]-y0))
        piv=gros["p"]; amp=gros["amp"]
        if len(g_)>1 and gros["fleur"]:
            s=sum(q["aire"] for q in g_); piv=(sum(q["cx"]*q["aire"] for q in g_)/s,sum(q["cy"]*q["aire"] for q in g_)/s)
            amp=amp*.6    # une grosse fleur tourne moins
        bob=gros["bob"]
        if x0<=1 or y0<=1 or x1>=940: amp,bob=0,0    # coupé par le bord de l'image : il reste en place, sinon la coupe se voit
        vign.append(np.array(toile))
        lst.append([x1-x0,y1-y0,x0,y0,round(float(piv[0]),1),round(float(piv[1]),1),round(float(amp),3),gros["vit"],gros["ph"],bob])
    AW=1024; x=y=hl=0; pos=[]
    for v in vign:
        h,w=v.shape[:2]
        if x+w>AW: x=0; y+=hl+2; hl=0
        pos.append((x,y)); x+=w+2; hl=max(hl,h)
    a=np.zeros((y+hl,AW,4),np.uint8)
    for (px,py),v in zip(pos,vign): a[py:py+v.shape[0],px:px+v.shape[1]]=v
    Image.fromarray(a,"RGBA").save(f"{dossier}/{nom}-pieces.webp",quality=93,method=6,exact=True)
    Image.fromarray(dec,"RGBA").save(f"{dossier}/{nom}-decor.webp",quality=93,method=6)
    n=len(d["pieces"]); d["pieces"]=[[px,py,*p] for (px,py),p in zip(pos,lst)]
    open(f"{dossier}/{nom}.js","w").write(t[:deb]+json.dumps(d,separators=(",",":"),ensure_ascii=False)+";\n")
    print(nom,"pièces",n,"->",len(lst),"points de toit rendus à la maison",rendu)

for n in sys.argv[2:]: fusion(sys.argv[1],n)
