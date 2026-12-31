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
            z=((xx-px)**2+(yy-py)**2<30**2)
            pink=z&(r-g>38)&(r>200)
            lab_p,k=ndimage.label(pink)
            if k: pink=lab_p==1+np.argmax(ndimage.sum(pink,lab_p,range(1,k+1)))
            pink=ndimage.binary_fill_holes(ndimage.binary_dilation(pink,iterations=5))
            petale|=pink
        # remplissage colonne par colonne : les bords verticaux des murs restent nets
        src=rgb.copy()
        for x in np.where(petale.any(0))[0]:
            lab_x,k=ndimage.label(petale[:,x])
            for i in range(1,k+1):
                ys=np.where(lab_x==i)[0]; y0,y1=ys[0],ys[-1]+1
                a_,b_=np.median(src[y0-4:y0,x],axis=0),np.median(src[y1:y1+4,x],axis=0)
                t=((ys-y0+1)/(y1-y0+1))[:,None]
                rgb[ys,x]=(a_*(1-t)+b_*t).round()
    Image.fromarray(rgb).save(f"page4/fond{n}.webp",quality=92,method=6)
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
    Image.fromarray(np.dstack([w*255,ndimage.gaussian_filter(ciel.astype(float),.7)*255,np.zeros((H,W))]).astype(np.uint8)).save(f"page4/masque{n}.png")
    Image.fromarray(np.dstack([w*255,ciel*255,petale*255]).astype(np.uint8)).save(f"dbg{n}.png")
    sur=ndimage.binary_erosion(ciel,iterations=3,border_value=1)
    sur&=~ndimage.binary_dilation((r-b>50)&(g<215),iterations=4)
    iy,ix=ndimage.distance_transform_edt(~sur,sampling=(4,1),return_distances=False,return_indices=True)
    Image.fromarray(rgb[iy,ix]).save(f"page4/nuage{n}.webp",quality=92,method=6)
