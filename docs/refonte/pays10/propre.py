"""Détourage propre, commun à toutes les images : au bord du ciel, chaque point du décor reprend la couleur
intérieure du bâtiment (plus de liseré turquoise) et une transparence calculée. python3 propre.py dossier noms..."""
import numpy as np, sys
from PIL import Image
from scipy import ndimage

TROUS=True
def proche(masque):  # indices du point de `masque` le plus proche, et sa distance
    d,(jy,jx)=ndimage.distance_transform_edt(~masque,return_indices=True); return d,jy,jx

def propre(dossier,nom,trous=None):
    if trous is None: trous=TROUS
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
    if not trous: trou[:]=False   # images à ciel uni : des carreaux peuvent avoir la couleur du ciel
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
    pieces(dossier,nom)

def pieces(dossier,nom):
    """Fleurs et feuilles : aucun liseré. On rogne 2 points au bord et le bord reprend la couleur de l'intérieur."""
    try: p=np.array(Image.open(f"{dossier}/{nom}-pieces.webp").convert("RGBA")).astype(float)
    except FileNotFoundError: return
    plein=p[...,3]>128; coeur=ndimage.binary_erosion(plein,iterations=4); d,jy,jx=proche(coeur)
    large=ndimage.binary_dilation(ndimage.binary_erosion(plein,iterations=3),iterations=4)&plein   # hors tiges fines
    p[...,:3]=np.where((large&~coeur&(d<=6))[...,None],p[jy,jx,:3],p[...,:3])
    r,g,b=p[...,0],p[...,1],p[...,2]; pale=(g>205)&(r>165)&(b>160)
    bord=ndimage.binary_dilation(~plein,iterations=3)
    garde=np.where(large,ndimage.binary_erosion(plein,iterations=2),plein&~(pale&bord))
    al=ndimage.gaussian_filter(garde.astype(float),.6)*255
    Image.fromarray(np.dstack([p[...,:3],np.minimum(al,p[...,3])]).round().astype(np.uint8),"RGBA").save(f"{dossier}/{nom}-pieces.webp",quality=93,method=6,exact=True)

for n in sys.argv[2:]: propre(sys.argv[1],n); print(n,"ok")
