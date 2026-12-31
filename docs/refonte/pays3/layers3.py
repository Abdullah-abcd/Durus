import numpy as np, cv2
from PIL import Image, ImageDraw, ImageFilter
from scipy import ndimage
W,H=941,1672
def poly(pts):
    m=Image.new("L",(W,H),0); ImageDraw.Draw(m).polygon(pts,fill=255); return np.array(m)>0
CIEL=poly([(0,0),(941,0),(941,296),(606,622),(606,640),(560,660),(500,690),(390,690),(292,665),(268,665),(0,400)])
for n,src,haut in [(1,"prefere-1.png",None),(3,"prefere-3.png",None)]:
    rgb=np.array(Image.open("/mnt/project-files/durus/style-pays/chatgpt/"+src).convert("RGB"))
    r,g,b=[rgb[...,i].astype(int) for i in range(3)]
    rose=(r>200)&(r-g>38)&(b>105)&(b<225)&(r-b>25)
    tuile=(r>190)&(g>80)&(g<175)&(b<125)
    vert=(g>b-6)&(g>r-4)&(g<200)&(r<185)&~((b>150)&(g>170))
    # pétales figés : repeints (positions relevées sur l'image 1), pour que seuls les pétales animés restent
    petale=np.zeros((H,W),bool)
    if n==1:
        yy,xx=np.mgrid[0:H,0:W]
        for px,py in [(438,286),(697,391),(859,682),(659,926),(589,991),(501,951),(244,1041)]:
            petale|=((xx-px)**2+(yy-py)**2<30**2)&(r-g>22)&(r>190)&~tuile
        petale=ndimage.binary_dilation(petale,iterations=3)
        rgb=cv2.inpaint(rgb,(petale*255).astype(np.uint8),5,cv2.INPAINT_TELEA)
    Image.fromarray(rgb).save(f"page3/fond{n}.webp",quality=92,method=6)
    r,g,b=[rgb[...,i].astype(int) for i in range(3)]
    # ciel et nuages
    clair=CIEL&~tuile&~vert&~((r-g>30)&(r>180))
    lab,nb=ndimage.label(clair); tail=ndimage.sum(clair,lab,range(1,nb+1))
    haut_ids=set(lab[0])|{i+1 for i,s in enumerate(tail) if s>700}
    ciel=np.isin(lab,[i for i in haut_ids if i])
    ciel=ciel|(ndimage.binary_closing(ciel,iterations=2)&CIEL&~vert&~tuile&~((r-g>45)))
    # vent : fleurs et feuilles de la guirlande, feuilles des pots et du premier plan
    fleur=(rose|vert|((r>225)&(g>195)&ndimage.binary_dilation(rose,iterations=4)&~ciel))&~tuile
    guir=poly([(10,270),(300,300),(470,520),(640,330),(760,380),(640,640),(600,700),(590,880),(540,880),(500,720),(380,720),(380,900),(290,900),(270,690),(60,520),(10,420)])
    yy,xx=np.mgrid[0:H,0:W]
    w=np.zeros((H,W))
    z=fleur&guir; w[z]=np.clip(.45+(yy[z]-520)/420,.35,1)
    for cx,cy,rx,ry in [(358,1040,32,24),(522,1040,28,22),(582,1090,52,36),(298,1142,52,38),(645,1215,70,50),(832,1350,100,70)]:
        z=vert&(((xx-cx)/rx)**2+((yy-cy)/ry)**2<1); w[z]=np.clip((cy+ry-yy[z])/(1.4*ry),0,1)*.6
    z=vert&(yy>1390)&((xx<250)|(xx>720)); w[z]=np.clip((1672-yy[z])/200,0,1)
    w=ndimage.grey_dilation(w,size=5); w=ndimage.gaussian_filter(w,2)
    Image.fromarray(np.dstack([w*255,ndimage.gaussian_filter(ciel.astype(float),.7)*255,np.zeros((H,W))]).astype(np.uint8)).save(f"page3/masque{n}.png")
    Image.fromarray(np.dstack([w*255,ciel*255,petale*255]).astype(np.uint8)).save(f"dbg{n}.png")
    # dégradé du ciel, pris dans l'image
    stops=[(y,np.median(rgb[max(0,y-4):y+5,395:470][ciel[max(0,y-4):y+5,395:470]],axis=0)) for y in ([6,80,160] )]
    stops+= [(330,np.array([150,216,212])),(520,np.array([214,235,222])),(1671,np.array([236,236,218]))]
    grad=np.stack([np.interp(np.arange(H),[s[0] for s in stops],[s[1][c] for s in stops]) for c in range(3)],axis=1)
    Image.fromarray(np.repeat(grad[:,None,:],4,axis=1).astype(np.uint8)).save(f"page3/ciel{n}.png")
def nuages(nom,amas,teinte,ombre,bas):
    S=3; c=Image.new("RGBA",(2048*S,1024*S),teinte+(0,)); d=ImageDraw.Draw(c)
    for cx,base,k,ronds in amas:
        for off in (-2048,0,2048):
            x0=cx+off
            for coul,fx,fy,fr in [(teinte,1,1,1),(ombre,.8,.4,.72)]:
                for dx,dy,rr in ronds:
                    X,Y,R=x0+dx*k*fx,base+(dy*fy+(34 if coul==ombre else 0))*k,rr*k*fr
                    d.ellipse([(X-R)*S,(Y-R)*S,(X+R)*S,(Y+R)*S],fill=coul+(255,))
            xs=[q[0]-q[2] for q in ronds]+[q[0]+q[2] for q in ronds]
            d.rectangle([(x0+(min(xs)+45)*k)*S,base*S,(x0+(max(xs)-45)*k)*S,1024*S],fill=ombre+(255,))
    c=c.resize((2048,1024),Image.LANCZOS)
    if bas:
        a=np.array(c).astype(float); y=np.arange(1024)[:,None]; a[...,3]*=np.clip((760-y)/300,0,1); c=Image.fromarray(a.astype(np.uint8))
    c.save(f"page3/{nom}.png")
G=[(-110,0,90),(-20,-70,110),(90,-60,85),(160,10,75),(60,20,100)]
D=[(-160,20,80),(-70,-30,100),(40,-130,140),(150,-70,100),(240,10,85),(40,30,120)]
P=[(-60,0,45),(0,-30,62),(70,0,44)]
A=[(110,420,1.0,G),(800,350,1.15,D),(1300,470,.95,G),(1750,380,.9,D)]
L=[(400,320,1.2,P),(1100,280,1.0,P),(1600,330,1.3,P),(2000,240,.8,P)]
nuages("pres1",A,(255,243,226),(250,232,208),True); nuages("loin1",L,(250,234,214),(246,230,212),True)
nuages("pres3",A,(255,246,231),(252,238,222),True); nuages("loin3",[(x+240,y+80,k*1.4,p) for x,y,k,p in L],(208,233,233),(205,230,232),True)
