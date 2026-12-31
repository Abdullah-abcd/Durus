"""Détourage propre, commun à toutes les images : au bord du ciel, chaque point du décor reprend la couleur
intérieure du bâtiment (plus de liseré turquoise) et une transparence calculée. python3 propre.py dossier noms..."""
import numpy as np, sys
from PIL import Image
from scipy import ndimage

def proche(masque):  # indices du point de `masque` le plus proche, et sa distance
    d,(jy,jx)=ndimage.distance_transform_edt(~masque,return_indices=True); return d,jy,jx

def propre(dossier,nom):
    orig=np.array(Image.open(f"{dossier}/{nom}-fond.webp").convert("RGB")).astype(float)
    dec=np.array(Image.open(f"{dossier}/{nom}-decor.webp").convert("RGBA")).astype(float)
    rgb,al=dec[...,:3],dec[...,3]/255
    plein=al>.5
    # ciel resté enfermé dans le décor (entre des colonnettes) : même turquoise que le ciel de la ligne
    vraiciel=ndimage.binary_erosion(al<.1,iterations=3)&(orig[...,1]-orig[...,0]>45)&(orig[...,2]-orig[...,0]>45)
    ys=[y for y in range(orig.shape[0]) if vraiciel[y].sum()>20]
    teinte=np.stack([np.interp(np.arange(orig.shape[0]),ys,[np.median(orig[y][vraiciel[y],k]) for y in ys]) for k in range(3)],1)
    pareil=plein&(np.sqrt(((orig-teinte[:,None,:])**2).sum(2))<30)&(np.arange(orig.shape[0])[:,None]<=max(ys))
    lab,k=ndimage.label(pareil); tailles=ndimage.sum(pareil,lab,np.arange(1,k+1))
    trou=np.isin(lab,1+np.where(tailles>=14)[0])
    al=np.where(trou,0,al); plein&=~trou
    coeur=ndimage.binary_erosion(plein,iterations=3,border_value=1)
    vide=ndimage.binary_erosion(~plein,iterations=3,border_value=1)
    df,fy,fx=proche(coeur); dv,vy,vx=proche(vide)
    bande=~coeur&~vide&(df<=6)&(dv<=7)
    avant=rgb[fy,fx]; fondc=orig[vy,vx]; u=avant-fondc; n=(u**2).sum(2)
    a=np.clip(((orig-fondc)*u).sum(2)/np.maximum(n,1),0,1)
    a=np.clip((a-.08)/.84,0,1)
    net=bande&(n>30**2)                       # contraste suffisant : on refait la transparence
    al=np.where(net,a,al)
    rgb=np.where(bande[...,None],avant,rgb)   # et la couleur vient toujours de l'intérieur
    al[vide]=0
    lab,k=ndimage.label(al>.04); tailles=ndimage.sum(al>.04,lab,np.arange(1,k+1))
    al=np.where(np.isin(lab,1+np.where(tailles<150)[0]),0,al)   # miettes isolées dans le ciel
    Image.fromarray(np.dstack([rgb,al*255]).round().astype(np.uint8),"RGBA").save(f"{dossier}/{nom}-decor.webp",quality=93,method=6)
    # pièces (fleurs, feuilles) : même couleur intérieure sur leur pourtour
    try: p=np.array(Image.open(f"{dossier}/{nom}-pieces.webp").convert("RGBA")).astype(float)
    except FileNotFoundError: return
    pa=p[...,3]; c=ndimage.binary_erosion(pa>160,iterations=2)
    d,jy,jx=proche(c); r,g,b=p[...,0],p[...,1],p[...,2]
    bleute=(g-r>12)&(b-r>12)&(g>150)           # reste de ciel turquoise
    m=(pa>0)&(d<=3.5)&bleute&~(((p[jy,jx,1]-p[jy,jx,0])>12)&((p[jy,jx,2]-p[jy,jx,0])>12))
    p[...,:3][m]=p[jy,jx,:3][m]
    Image.fromarray(p.round().astype(np.uint8),"RGBA").save(f"{dossier}/{nom}-pieces.webp",quality=93,method=6,exact=True)

for n in sys.argv[2:]: propre(sys.argv[1],n); print(n,"ok")
