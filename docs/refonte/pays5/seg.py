import numpy as np, cv2, json
from PIL import Image, ImageDraw
from scipy import ndimage
W,H=941,1672
def poly(pts):
    m=Image.new("L",(W,H),0); ImageDraw.Draw(m).polygon(pts,fill=255); return np.array(m)>0
for n in (1,3):
    rgb=np.array(Image.open(f"page4/fond{n}.webp").convert("RGB"))
    r,g,b=[rgb[...,i].astype(int) for i in range(3)]
    yy,xx=np.mgrid[0:H,0:W]
    rose=(r>195)&(r-g>38)&(b>100)&(b<228)&(r-b>15)
    vert=(g>b-8)&(g>r-6)&(g<205)&(r<190)&~((b>150)&(g>170))
    haut=poly([(0,235),(320,250),(470,480),(640,300),(770,370),(645,625),(625,720),(590,890),(530,890),(510,740),(400,740),(400,900),(285,900),(260,720),(245,620),(0,430)])
    blanc=(r>230)&(g>195)&(b>170)
    fleurs=rose&haut
    fleurs=ndimage.binary_opening(fleurs,iterations=1)
    fleurs|=blanc&ndimage.binary_fill_holes(ndimage.binary_closing(fleurs,iterations=4))&haut
    verts=vert&haut
    np.save(f"v5/m{n}.npy",np.stack([fleurs,verts]))
    # germes : centres clairs, puis coeurs des formes
    dist=ndimage.distance_transform_edt(fleurs)
    c=blanc&ndimage.binary_erosion(fleurs,iterations=6)
    c=ndimage.binary_dilation(c,iterations=5)&fleurs
    pics=(dist==ndimage.maximum_filter(dist,size=29))&(dist>7)&~ndimage.binary_dilation(c,iterations=24)
    germes,k=ndimage.label(c|ndimage.binary_dilation(pics,iterations=3))
    mk=germes.copy(); mk[~fleurs]=k+1
    lab=cv2.watershed(cv2.GaussianBlur(rgb,(3,3),0)[...,::-1].copy(),mk.astype(np.int32).copy())
    lab[(lab==k+1)|(lab<0)|~fleurs]=0
    np.save(f"v5/f{n}.npy",lab)
    v=rgb.copy()
    rng=np.random.default_rng(1)
    for i in range(1,k+1): v[lab==i]=rng.integers(0,255,3)
    vl,kv=ndimage.label(verts)
    for i in range(1,kv+1): 
        if (vl==i).sum()>60: v[vl==i]=rng.integers(0,255,3)
    Image.fromarray(v[220:920]).save(f"v5/s{n}.png")
    print(n,k,kv,[int(s) for s in sorted(ndimage.sum(verts,vl,range(1,kv+1)))[::-1][:12]])
