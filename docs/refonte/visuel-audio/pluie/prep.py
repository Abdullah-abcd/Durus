from PIL import Image, ImageFilter
import numpy as np, base64, io
im=Image.open('/mnt/project-files/durus/style-pays/chatgpt2/lieu-2.png').convert('RGB')
W,H=im.size
a=np.asarray(im).astype(np.float32); r,g,b=a[...,0],a[...,1],a[...,2]
yy,xx=np.mgrid[0:H,0:W].astype(np.float32)
lum=.3*r+.59*g+.11*b
# vegetation (greens), water, sky
green=(((g>r+14)&(g>b+3)) | ((g>=r-14)&(g-b>34)&(r<215)))
water=(b>=g-4)&(b>r+18)&(yy>1100)&(lum<185)
skyc=((b>r+28)&(g>r+20)) | ((b>=r-4)&(g>=r)&(lum>190)) | ((r>244)&(g>232)&(b>208))
sky=skyc&(yy<1010)&(lum>150)
def soft(m,grow=0):
    i=Image.fromarray((m*255).astype(np.uint8))
    i=i.filter(ImageFilter.MedianFilter(3))
    if grow: i=i.filter(ImageFilter.MaxFilter(grow))
    return np.asarray(i.filter(ImageFilter.GaussianBlur(.8))).astype(np.float32)/255
G=soft(green,3); Wt=soft(water,3); S=soft(sky)
G=G*(1-S)*(1-Wt*(~green))
def mix(x,c,m): return x*(1-m[...,None])+c*m[...,None]
def ramp(v,stops):
    xs=[s[0] for s in stops]
    return np.dstack([np.interp(v,xs,[s[1][k] for s in stops]) for k in range(3)]).astype(np.float32)
# drought: dead fronds and bushes, dry river bed
dryveg=ramp(lum,[(60,(128,88,66)),(105,(164,116,80)),(140,(196,150,100)),(180,(218,178,126))])
bed=ramp(yy,[(1100,(226,176,138)),(1672,(208,152,118))])
shade=np.clip((lum-140)/40,-.25,.15)
bed=bed*(1+shade[...,None]*.18)
dry=mix(a,dryveg,G); dry=mix(dry,bed,Wt*(1-G))
# warm, tired light on the land only
warm=np.clip(dry*np.array([1.02,.95,.86],np.float32),0,255)
gray=(warm@np.array([.3,.59,.11],np.float32))[...,None]
warm=warm*.86+gray*.14
dry=mix(dry,warm,1-S)
dry=np.clip(dry,0,255).astype(np.uint8)
# arrival times
rng=np.random.default_rng(7)
def noise(s):
    n=rng.random((H//s+2,W//s+2))
    return np.asarray(Image.fromarray((n*255).astype(np.uint8)).resize((W,H),Image.BICUBIC)).astype(np.float32)/255
nz=noise(230)
crowns=[(85,660,0),(885,740,.14),(215,925,.3),(745,965,.42),(330,1015,.55),(600,1005,.64)]
tg=np.clip((np.hypot(xx-470,(yy-1180)*1.25)/900),0,1)*.6+nz*.3
for cx,cy,d in crowns:
    dist=np.hypot(xx-cx,yy-cy)
    m=(dist<250)&(yy<cy+120)
    tg=np.where(m, np.clip(d+dist/250*.3+nz*.04,0,1), tg)
tw=np.clip((yy-1120)/560,0,1)*.88+nz*.07
sand=((G<.3)&(Wt<.3)&(r>185)&(g>165)&(lum>160)).astype(np.float32)*np.clip((yy-1125)/110,0,1)
sand=np.asarray(Image.fromarray((sand*255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(6))).astype(np.float32)/255*(1-G)*(1-Wt)
def u(x): return (np.clip(x,0,1)*255).astype(np.uint8)
F=np.asarray(Image.fromarray((green*255).astype(np.uint8)).filter(ImageFilter.MedianFilter(3)).filter(ImageFilter.MinFilter(3))).astype(np.float32)/255*(1-S)
m1=np.dstack([u(G),u(Wt),u(S)]); m2=np.dstack([u(tg),u(tw),u(sand)]); m3=np.dstack([u(F)]*3)
def uri(arr,q=None):
    buf=io.BytesIO()
    if q: Image.fromarray(arr).save(buf,'WEBP',quality=q,method=6)
    else: Image.fromarray(arr).save(buf,'PNG',optimize=True)
    return 'data:image/%s;base64,'%('webp' if q else 'png')+base64.b64encode(buf.getvalue()).decode()
# flower spots on the bushes
ys,xs=np.nonzero((G>.9)&(yy>1040)&(yy<1600))
spots=[]
for i in rng.permutation(len(ys)):
    x,y=int(xs[i]),int(ys[i])
    if all((x-p)**2+(y-q)**2>55**2 for p,q in spots): spots.append((x,y))
    if len(spots)>=42: break
open('images.js','w').write('const IMG={wet:"%s",dry:"%s",m1:"%s",m2:"%s",m3:"%s"};\nconst FLEURS=%s;\n'%(uri(np.asarray(im),90),uri(dry,90),uri(m1),uri(m2),uri(m3),[list(s) for s in spots]))
Image.fromarray(dry).save('/tmp/v/dry.png')
Image.fromarray(m1).save('/tmp/v/m1.png')
