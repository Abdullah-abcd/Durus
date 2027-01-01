"""Prépare une scène à partir d'une image et de quelques lignes de réglage. python3 prep.py [noms]"""
import numpy as np, cv2, json, sys
from PIL import Image, ImageDraw
from scipy import ndimage
W,H=941,1672
D="/mnt/project-files/durus/style-pays/chatgpt3/"
def poly(pts):
    m=Image.new("L",(W,H),0); ImageDraw.Draw(m).polygon(pts,fill=255); return np.array(m)>0
YY,XX=np.mgrid[0:H,0:W]
rng=np.random.default_rng(3)

SCENES={
 "mostar":dict(nom="Mostar",detail="Stari Most sur la Neretva, Bosnie-Herzégovine",horizon=740,penchant=.16,
   pas_ciel=[[(20,350),(90,300),(205,348),(205,620),(20,620)],[(652,350),(692,350),(692,600),(652,600)],[(748,462),(845,408),(941,440),(941,620),(748,620)],[(250,606),(480,540),(748,625),(748,700),(250,700)]],
   eau=[(235,930),(330,940),(470,960),(941,985),(941,1672),(140,1672),(300,1520),(330,1420),(200,1180),(100,1050),(240,1040)],
   plantes=[dict(zone=[(0,0),(360,0),(360,105),(120,290),(0,290)],pivot=(-40,120),amp=.022,sur_ciel=True),
            dict(zone=[(0,1340),(150,1360),(300,1590),(300,1672),(0,1672)],pivot=(40,1700),amp=.03)],
   sol=[(0,940),(170,960),(235,1040),(120,1070),(200,1190),(330,1420),(300,1500),(0,1400)], petales="eau"),
 "ibn-tulun":dict(nom="Mosquée Ibn Tulun",detail="La cour, au Caire",horizon=920,penchant=-.07,ombres=True,
   pas_ciel=[[(488,850),(492,690),(520,620),(565,570),(625,545),(690,575),(735,630),(755,700),(758,850)]],
   sol=[(90,1120),(420,1112),(432,1118),(800,1112),(941,1068),(941,1672),(330,1672),(90,1448)]),
 "wadi-rum":dict(nom="Wadi Rum",detail="Les Sept Piliers de la Sagesse, Jordanie",horizon=850,penchant=.3,meteo="sable",
   plantes=[dict(zone=[(0,1130),(941,1130),(941,1672),(0,1672)],parbuisson=True,amp=.07)],
   sol=[(0,1140),(941,1140),(941,1672),(0,1672)]),
}

def prepare(nom,c):
    im=np.array(Image.open(D+nom+".png").convert("RGB")); r,g,b=[im[...,i].astype(int) for i in range(3)]
    f=im.astype(float)
    # ciel : bleu turquoise et nuages (crème ou bleu pâle) reliés au haut de l'image
    bleu=(g-r>45)&(b-r>45)&(g>170)&(b>175)
    creme=(r>228)&(g>222)&(b>195)&(r-b<55)
    pale=(g>210)&(b>215)&(r>165)&(g-r>4)
    cand=(bleu|creme|pale)&(YY<c["horizon"])
    for p in c.get("pas_ciel",[]): cand&=~(poly(p)&~bleu)
    cand=ndimage.binary_opening(cand,iterations=1)
    lab,k=ndimage.label(cand)
    ids=[i for i in np.unique(lab[bleu&(lab>0)]) if (bleu&(lab==i)).sum()>150]
    ciel=np.isin(lab,ids)
    trous=ndimage.binary_fill_holes(ciel)&~ciel
    tl,tk=ndimage.label(trous)
    for i in range(1,tk+1):
        m=tl==i
        if (creme|pale|bleu)[m].mean()>.8: ciel|=m
    # dégradé du ciel, ligne par ligne
    grad=np.zeros((H,3)); vu=[]
    for y in range(c["horizon"]):
        m=ciel[y]&bleu[y]
        if m.sum()>25: vu.append((y,np.median(f[y][m],axis=0)))
    ys=[v[0] for v in vu]
    for k_ in range(3): grad[:,k_]=np.interp(np.arange(H),ys,ndimage.median_filter(np.array([v[1][k_] for v in vu]),size=31))
    # nuages : chacun devient une pièce
    diff=np.sqrt(((f-grad[:,None,:])**2).sum(2))
    nuage=ciel&(diff>11)
    nuage=ndimage.binary_opening(nuage,iterations=1)
    nl,nk=ndimage.label(ndimage.binary_dilation(nuage,iterations=2))
    nuages=[]; vign=[]
    bord_decor=ndimage.binary_dilation(~ciel,iterations=4)
    for i in range(1,nk+1):
        m=(nl==i)&ciel
        if m.sum()<900: continue
        yy,xx=np.where(m); x0,x1,y0,y1=xx.min(),xx.max()+1,yy.min(),yy.max()+1
        al=np.clip((diff[y0:y1,x0:x1]-4)/14,0,1)*m[y0:y1,x0:x1]
        coupe=(bord_decor&m&nuage).sum()>25
        sens=0
        if x0<=1 or x1>=W-1 or coupe:   # coupé par le bord ou le décor : il ne fait que sortir, pour ne jamais montrer la coupe
            sens=-1 if x0<=1 else 1 if x1>=W-1 else (-1 if (bord_decor&m&nuage)[:,:int((x0+x1)/2)].sum()>(bord_decor&m&nuage)[:,int((x0+x1)/2):].sum() else 1)
        vign.append(np.dstack([im[y0:y1,x0:x1],al*255]).astype(np.uint8))
        nuages.append([int(x0),int(y0),int(x1-x0),int(y1-y0),sens])
    # plantes : feuilles et fleurs découpées, comme pour les ruelles
    vert=(g>b-8)&(g>r-28)&(g-b>18)&(g<225)&(r<205)
    rose=(r>215)&(r-g>45)&(b>110)&(r-b>25)&(g<195)
    brun=(r<160)&(r-g>15)&(g<110)
    pieces=[]; fleurs=[]
    def add(m,piv,amp,vit,fleur=False):
        if m.sum()>50: pieces.append((m,(float(piv[0]),float(piv[1])),amp,vit))
    for p in c.get("plantes",[]):
        z=poly(p["zone"])
        if p.get("parbuisson"):
            v=ndimage.binary_closing((vert|((g-b>40)&(r<228)&(g>r-42)&(g<205)))&z&~((r>205)&(g<180)),iterations=4)
            l,k=ndimage.label(v)
            for i in range(1,k+1):
                m=l==i
                if m.sum()<120: continue
                yy,xx=np.where(m); add(m,(xx.mean(),yy.max()),p["amp"],1.9)
            continue
        fl=ndimage.binary_fill_holes(ndimage.binary_closing(rose&z,iterations=4))
        feuilles=(vert|brun)&z&~fl
        for coul in ((g>135)&(r>95),(g<=135)|(r<=95)):
            m=ndimage.binary_opening(feuilles&coul,iterations=1)
            l,k=ndimage.label(m)
            for i in range(1,k+1):
                if (l==i).sum()>90: add(ndimage.binary_dilation(l==i,iterations=1),p["pivot"],p["amp"],1.1+rng.uniform(0,.5))
        l,k=ndimage.label(fl)
        for i in range(1,k+1):
            m=l==i
            if m.sum()<150: continue
            cy,cx=ndimage.center_of_mass(m); add(ndimage.binary_dilation(m,iterations=1),(cx,cy),.12,1.6); fleurs.append([int(cx),int(cy)])
    # fond propre sous les pièces
    decor=im.copy(); alpha=(~ciel).astype(float)
    if pieces:
        union=np.zeros((H,W),bool)
        for m,*_ in pieces: union|=m
        sale=ndimage.binary_dilation(union|vert|rose,iterations=9)
        jy,jx=ndimage.distance_transform_edt(sale,sampling=(2,1),return_distances=False,return_indices=True)
        fill=ndimage.median_filter(im[jy,jx],size=(7,7,1))
        trou=ndimage.binary_dilation(union,iterations=3)
        decor[trou]=fill[trou]
        alpha[trou]=(~ciel)[jy,jx][trou]
    for p in c.get("plantes",[]):
        if p.get("sur_ciel"): alpha[poly(p["zone"])&ndimage.binary_dilation(union|bleu|vert|rose,iterations=4)]=0
    alpha=ndimage.gaussian_filter(alpha,.6)
    Image.fromarray(im).save(f"v6/s/{nom}-fond.webp",quality=90,method=6)
    Image.fromarray(np.dstack([decor,alpha*255]).round().astype(np.uint8),"RGBA").save(f"v6/s/{nom}-decor.webp",quality=92,method=6)
    # atlas des pièces et des nuages
    def atlas(vs,fichier):
        AW=1024; x=y=hl=0; pos=[]
        for v in vs:
            h,w=v.shape[:2]
            if x+w>AW: x=0; y+=hl+2; hl=0
            pos.append((x,y)); x+=w+2; hl=max(hl,h)
        a=np.zeros((max(1,y+hl),AW,4),np.uint8)
        for (px,py),v in zip(pos,vs): a[py:py+v.shape[0],px:px+v.shape[1]]=v
        Image.fromarray(a,"RGBA").save(fichier,quality=93,method=6,exact=True)
        return pos
    lst=[]; vs=[]
    for m,piv,amp,vit in pieces:
        yy,xx=np.where(m); x0,x1,y0,y1=max(0,xx.min()-1),min(W,xx.max()+2),max(0,yy.min()-1),min(H,yy.max()+2)
        al=ndimage.gaussian_filter(m[y0:y1,x0:x1].astype(float),.55)
        vs.append(np.dstack([im[y0:y1,x0:x1],al*255]).astype(np.uint8))
        lst.append([int(x1-x0),int(y1-y0),int(x0),int(y0),round(piv[0],1),round(piv[1],1),amp,round(vit,2),round(float(rng.uniform(0,6.3)),2),0])
    if lst:
        lst=[[px,py,*p] for (px,py),p in zip(atlas(vs,f"v6/s/{nom}-pieces.webp"),lst)]
    pos=atlas(vign,f"v6/s/{nom}-nuages.webp")
    nuages=[[px,py,w,h,x,y,sens] for (px,py),(x,y,w,h,sens) in zip(pos,nuages)]
    # eau, sols
    d=dict(id=nom,nom=c["nom"],detail=c["detail"],meteo=c.get("meteo","pluie"),penchant=c["penchant"],pieces=lst,nuages=nuages,
      ciel=[[y,*[int(v) for v in grad[y]]] for y in range(0,c["horizon"]+1,40)],fleurs=fleurs,murs=[])
    plantes=ndimage.binary_dilation(vert,iterations=3)
    ok=poly(c["sol"])&~plantes
    yy,xx=np.where(ok); k=rng.choice(len(yy),600,replace=False)
    d["sols"]=[[int(xx[i]),int(yy[i])] for i in k]
    if "eau" in c:
        e=poly(c["eau"])&(g-r>18)&(YY>900)
        e=ndimage.binary_fill_holes(ndimage.binary_closing(e,iterations=5))&poly(c["eau"])&~plantes&~((r>185)&(r-g>-5))
        al=ndimage.gaussian_filter(e.astype(float),1)
        yy,xx=np.where(e); top=int(yy.min())
        Image.fromarray(np.dstack([im,al*255]).astype(np.uint8)[top:],"RGBA").save(f"v6/s/{nom}-eau.webp",quality=90,method=6)
        d["eau"]=top
        k=rng.choice(len(yy),500,replace=False); d["surface"]=[[int(xx[i]),int(yy[i])] for i in k]
        d["petales"]="eau"
    if c.get("ombres"): d["ombres"]=c["sol"]
    open(f"v6/s/{nom}.js","w").write(f'(window.SCENE=window.SCENE||{{}})["{nom}"]='+json.dumps(d,separators=(",",":"),ensure_ascii=False)+";\n")
    # contrôle visuel : ciel en rouge, nuages encadrés, pièces en couleurs, eau en bleu, sol en points
    v=im.copy(); v[ciel]=(v[ciel]*.5+np.array([255,0,0])*.5).astype(np.uint8)
    for m,*_ in pieces: v[m]=rng.integers(0,255,3)
    if "eau" in c: v[e]=(v[e]*.5+np.array([0,0,255])*.5).astype(np.uint8)
    for x,y in d["sols"][:250]: cv2.circle(v,(x,y),3,(0,0,0),-1)
    for n_ in nuages: cv2.rectangle(v,(n_[4],n_[5]),(n_[4]+n_[2],n_[5]+n_[3]),(0,0,0) if n_[6] else (0,160,0),3)
    Image.fromarray(v).save(f"v6/{nom}.png")
    print(nom,"pièces",len(lst),"nuages",len(nuages),"fixés",sum(1 for n_ in nuages if n_[6]))

for nom in (sys.argv[1:] or SCENES): prepare(nom,SCENES[nom])
