import numpy as np, cv2, json
from PIL import Image
from scipy import ndimage
exec(open('seg.py').read().split('for n in (1,3):')[0])
rng=np.random.default_rng(7)
for n in (1,3):
    im=np.array(Image.open(f"page6/fond{n}.webp").convert("RGB"))
    ciel=np.array(Image.open(f"page6/masque{n}.png").convert("RGB"))[...,1]>127
    nu=np.array(Image.open(f"page6/nuage{n}.webp").convert("RGB"))
    r,g,b=[im[...,i].astype(int) for i in range(3)]
    fleurs,verts=np.load(f"v5/m{n}.npy"); lab=np.load(f"v5/f{n}.npy")
    vert=(g>b-8)&(g>r-6)&(g<205)&(r<190)&~((b>150)&(g>170))
    pieces=[]   # (masque, pivot, amplitude, vitesse)
    def add(m,piv,amp,vit,bob=0): pieces.append((m,(float(piv[0]),float(piv[1])),amp,vit,bob))
    vl,kv=ndimage.label(verts)
    gros=1+int(np.argmax(ndimage.sum(verts,vl,range(1,kv+1))))
    # tiges du haut : chaque tige avec ses boutons, une seule pièce, pivot au pied
    coeur0=ndimage.binary_erosion(ndimage.binary_opening(ndimage.binary_closing(verts|fleurs,iterations=3),iterations=10),iterations=7)
    # une fleur isolée sur le ciel ne doit pas être coupée en morceaux
    lab=lab.copy(); fc,kc=ndimage.label(fleurs)
    for i in range(1,kc+1):
        m=fc==i
        if m.sum()<7000 and coeur0[m].mean()<.15: lab[m]=lab.max()+1
    # boutons et fleurs de bout de tige (presque entièrement sur le ciel) : ils restent sur leur tige
    boutons=[i for i in range(1,lab.max()+1) if 0<(lab==i).sum()<6000 and ((lab==i).sum()<750 or coeur0[lab==i].mean()<.12)]
    pris=set()
    for i in range(1,kv+1):
        m=vl==i
        if i==gros or m.sum()<250: continue
        zone=ndimage.binary_dilation(m,iterations=7)
        for j in boutons:
            if j not in pris and (zone&(lab==j)).any(): m=m|(lab==j); pris.add(j)
        ys,xs=np.where(m); bas=ys>ys.max()-6
        add(m,(xs[bas].mean(),ys.max()),.075,1.5)
    # lianes pendantes : découpées dans la masse verte, pivot en haut
    for p in ([(225,668),(272,680),(272,795),(220,795)],[(292,808),(392,808),(392,925),(292,925)],[(538,772),(610,772),(610,875),(538,875)],[(210,665),(228,665),(228,700),(210,700)]):
        m=vert&poly(p)
        if m.sum()<300: continue
        ys,xs=np.where(m); h=ys<ys.min()+8
        add(m,(xs[h].mean(),ys.min()),.07,1.1)
    # fleurs : une pièce chacune, pivot au coeur
    for j in range(1,lab.max()+1):
        m=lab==j
        if j in pris or m.sum()<90: continue
        # bouche les encoches : la fleur reste entière quand elle tourne
        m=ndimage.binary_fill_holes(ndimage.binary_closing(np.pad(m,8),iterations=5))[8:-8,8:-8]&(ndimage.binary_dilation(m,iterations=5)&(r>185)&(r-g>20)|m)
        cy,cx=ndimage.center_of_mass(m)
        add(m,(cx,cy),.14,1.7,2.2)
    # plantes des pots : chaque feuille (claire ou foncée), pivot au bord du pot
    pot=(r>190)&(g>80)&(g<175)&(b<125)
    feuille=vert|((g>r-28)&(g-b>35)&(r<228)&(g<222)&~pot)
    zones_veg=np.zeros((H,W),bool)
    for cx,cy,rx,ry in [(357,1034,36,30),(525,1034,36,30),(300,1128,62,48),(579,1086,55,42),(645,1212,72,58),(836,1348,100,78)]:
        ell=(((np.arange(W)[None,:]-cx)/(rx*1.3))**2+((np.arange(H)[:,None]-cy)/(ry*1.45))**2)<1
        sous=np.where(pot[cy:cy+110,cx-12:cx+12].mean(1)>.6)[0]
        bord=cy+(sous[0] if len(sous) else 30)
        zone=ell&(np.arange(H)[:,None]<bord+2)
        zones_veg|=zone
        for coul in ((g>120)&(r>95), (g<=120)|(r<=95)):
            m=ndimage.binary_opening(feuille&zone&coul,iterations=1)
            l,k=ndimage.label(m)
            for i in range(1,k+1):
                if (l==i).sum()>60: add(l==i,(cx,bord+4),.085 if rx>40 else .1,1.4)
    # grandes feuilles des coins
    for x0,x1,y0,piv in [(0,265,1385,(-20,1672)),(730,941,1490,(960,1672))]:
        z=np.zeros((H,W),bool); z[y0:,x0:x1]=True; zones_veg|=z
        for coul in ((g>120)&(r>95), (g<=120)|(r<=95)):
            m=ndimage.binary_opening(feuille&z&coul,iterations=2)
            l,k=ndimage.label(m)
            for i in range(1,k+1):
                if (l==i).sum()>400: add(l==i,piv,.028,1.0)
    # fond propre derrière les pièces : on garde l'image au coeur du massif, on repeint au bord
    # rien ne doit rester : chaque pixel de plante oublié rejoint la pièce la plus proche
    haut_=poly([(0,235),(320,250),(470,480),(640,300),(770,370),(645,625),(625,720),(590,890),(530,890),(510,740),(400,740),(400,900),(285,900),(260,720),(245,620),(0,430)])
    zone_tout=(haut_&~pot)|zones_veg
    rose=(r>195)&(r-g>38)&(b>100)&(b<228)&(r-b>15)
    plante=(vert|rose|fleurs|(feuille&zones_veg))&zone_tout
    plante=ndimage.binary_dilation(plante,iterations=2)&zone_tout&~(pot&zones_veg)
    ids=np.zeros((H,W),int)
    for i,(m,*_) in enumerate(pieces): ids[m]=i+1
    d,(jy,jx)=ndimage.distance_transform_edt(ids==0,return_indices=True)
    plus=(d>0)&(d<=14)&plante
    ids[plus]=ids[jy,jx][plus]
    pieces=[((ids==i+1),*p[1:]) for i,p in enumerate(pieces)]
    pieces=[p for p in pieces if p[0].sum()>20]
    veg=verts|fleurs|plante
    coeur=ndimage.binary_erosion(ndimage.binary_opening(ndimage.binary_closing(verts|fleurs,iterations=3),iterations=10),iterations=7)
    trou=np.zeros((H,W),bool)
    for m,*_ in pieces: trou|=ndimage.binary_dilation(m,iterations=3)&~coeur
    trou&=~(pot&zones_veg)
    sale=ndimage.binary_dilation(veg|trou,iterations=4)|(pot&zones_veg)
    iy,ix=ndimage.distance_transform_edt(sale,sampling=(3,1),return_distances=False,return_indices=True)
    fond=im.copy(); fond[trou]=im[iy,ix][trou]
    fond[trou]=ndimage.median_filter(fond,size=(7,7,1))[trou]
    cieltrou=trou&ciel[iy,ix]
    fond[cieltrou]=nu[cieltrou]
    ciel2=ciel|cieltrou
    # ciel autour des plantes : repris loin d'elles, pour qu'aucune trace ne reste quand elles bougent
    autour=ndimage.binary_dilation(veg,iterations=4)&ciel2&trou
    autour|=ndimage.binary_dilation(veg,iterations=4)&ciel&~coeur
    loin=ciel&~ndimage.binary_dilation(veg,iterations=8)
    ky,kx=ndimage.distance_transform_edt(~loin,sampling=(2,1),return_distances=False,return_indices=True)
    propre=ndimage.median_filter(nu[ky,kx],size=(9,9,1))
    fond[autour]=propre[autour]; nu=nu.copy(); nu[autour]=propre[autour]
    Image.fromarray(nu).save(f"page6/nuage{n}.webp",quality=93,method=6)
    Image.fromarray(fond).save(f"page6/base{n}.webp",quality=93,method=6)
    nu2=nu.copy()
    Image.fromarray(np.dstack([np.zeros((H,W)),ndimage.gaussian_filter(ciel2.astype(float),.7)*255,np.zeros((H,W))]).astype(np.uint8)).save(f"page6/masque{n}.png")
    # atlas des pièces
    AW=1024; x=y=hl=0; lst=[]; vign=[]
    for m,piv,amp,vit,bob in pieces:
        a=ndimage.binary_dilation(m,iterations=1)
        ys,xs=np.where(a); x0,x1,y0,y1=max(0,xs.min()-2),min(W,xs.max()+3),max(0,ys.min()-2),min(H,ys.max()+3)
        al=ndimage.gaussian_filter(a[y0:y1,x0:x1].astype(float),.55)
        w,h=x1-x0,y1-y0
        if x+w>AW: x=0; y+=hl+2; hl=0
        vign.append((x,y,np.dstack([im[y0:y1,x0:x1],(al*255).astype(np.uint8)]).astype(np.uint8)))
        lst.append([x,y,int(w),int(h),int(x0),int(y0),round(piv[0],1),round(piv[1],1),amp,round(vit*rng.uniform(.8,1.25),2),round(rng.uniform(0,6.3),2),bob])
        x+=w+2; hl=max(hl,h)
    atlas=np.zeros((y+hl,AW,4),np.uint8)
    for vx,vy,v in vign: atlas[vy:vy+v.shape[0],vx:vx+v.shape[1]]=v
    Image.fromarray(atlas,"RGBA").save(f"page6/pieces{n}.webp",quality=93,method=6,exact=True)
    # sols (marches et parvis), sans les pots : là où tombent la pluie et les pétales
    sol=poly([(325,1086),(550,1086),(635,1190),(715,1350),(755,1465),(941,1465),(941,1672),(0,1672),(0,1465),(100,1465),(180,1360),(245,1240),(290,1150)])
    plat=np.zeros((H,W),bool)
    for y0,y1 in [(1088,1091),(1111,1117),(1139,1149),(1175,1188),(1216,1233),(1266,1288),(1326,1354),(1396,1439),(1481,1527),(1576,1668)]: plat[y0:y1+1]=True
    plantes=ndimage.binary_dilation(pot|(vert&(np.arange(H)[:,None]>1000)),iterations=5)
    ok=sol&plat&~plantes
    ys,xs=np.where(ok); k=rng.choice(len(ys),900,replace=False)
    sols=[[int(xs[i]),int(ys[i])] for i in k]
    # filets d'eau : seulement sur les murs, jusqu'au premier obstacle
    mur=((r>190)&(g>165)&(b>170)&(b<240)&(r-g<45)&(g-r<8))&~ciel
    mur=ndimage.binary_opening(mur,iterations=2)&~sol
    murs=[]
    zones=poly([(0,620),(190,720),(250,1000),(190,1300),(0,1440)])|poly([(941,520),(700,720),(660,1000),(760,1300),(941,1440)])
    ys,xs=np.where(mur&zones)
    for i in rng.permutation(len(ys)):
        xx_,y0=int(xs[i]),int(ys[i]); y1=y0
        while y1+1<H and mur[y1+1,xx_] and y1-y0<260: y1+=1
        if y1-y0>90 and all(abs(xx_-q[0])>14 or abs(y0-q[1])>200 for q in murs): murs.append([xx_,y0,y1])
        if len(murs)>=34: break
    fl=[[int(p[6]),int(p[7])] for p,(m,*_) in zip(lst,pieces) if p[11]]
    json.dump({"pieces":lst,"sols":sols,"murs":murs,"fleurs":fl},open(f"page6/scene{n}.json","w"),separators=(',',':'),default=lambda o:o.item())
    Image.fromarray(fond).crop((0,220,941,1672)).save(f"v5/base{n}.png")
    d=im.copy(); 
    for px,py in sols: cv2.circle(d,(px,py),3,(255,0,0),-1)
    for px,a0,a1 in murs: cv2.line(d,(px,a0),(px,a1),(0,0,255),3)
    Image.fromarray(d[400:]).save(f"v5/d{n}.png")
    print(n,len(lst),len(fl),len(murs),atlas.shape)
