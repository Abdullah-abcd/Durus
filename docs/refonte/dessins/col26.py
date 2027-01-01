from PIL import Image, ImageDraw, ImageFilter
import numpy as np
from scipy import ndimage as N
NUIT=(33,31,92,255);TR=(20,14,30,255);P1=(246,176,120,255);P2=(214,122,96,255)
def ouvre(n): return Image.open(f'/tmp/s/g/{n}.png').convert('RGB')
def cut(im,p,peau=False):
    q=Image.new('L',im.size,0);ImageDraw.Draw(q).polygon(p,fill=255);a=np.array(im).astype(int);r,g,b=a[...,0],a[...,1],a[...,2]
    bg=((b>r+16)&(b<130)&(r<110))
    if peau: bg=~((r>g+22)&(r>b+38)|(r+g+b<150)&(np.array(q)>0)&~bg)
    m=~bg&(np.array(q)>0);l,n=N.label(m);t=N.sum(m,l,range(1,n+1));m=l==1+int(np.argmax(t));m=N.binary_fill_holes(m)
    o=im.convert('RGBA');o.putalpha(Image.fromarray((m*255).astype('uint8')));return o
def tourne(o,c,ang):
    g=Image.new('RGBA',(1400,1400));g.paste(o,(700-c[0],700-c[1]));return g.rotate(ang,resample=Image.BICUBIC)
def pose(f,g,x,y): f.alpha_composite(g.crop((700-x,700-y,700-x+f.width,700-y+f.height)))
# 1. mains, de face
im=ouvre('za_mains');f=im.convert('RGBA');d=ImageDraw.Draw(f)
haut=cut(im,[(290,185),(425,180),(462,215),(462,305),(400,312),(330,288),(284,280)])
manche=cut(im,[(60,150),(140,190),(312,212),(300,300),(280,338),(60,292)])
d.polygon([(112,290),(300,330),(420,300),(405,440),(108,440)],fill=(214,203,226,255))
d.polygon([(268,262),(465,196),(470,268),(440,300),(300,344)],fill=(232,222,226,255),outline=TR) # manche gauche
d.polygon([(402,226),(470,205),(472,268),(440,312),(404,336)],fill=(236,226,226,255),outline=TR)
d.polygon([(404,240),(300,262),(262,290),(196,300),(186,309),(192,318),(240,318),(180,326),(174,336),(182,344),(242,336),(192,350),(190,360),(200,366),(256,352),(214,370),(214,379),(226,382),(290,360),(350,344),(404,330)],fill=P1,outline=TR)
d.polygon([(290,360),(350,344),(404,330),(404,316),(340,328),(280,346)],fill=P2)
for a,b in(((240,318),(286,310)),((242,336),(290,326)),((256,352),(296,342))): d.line([a,b],fill=TR,width=3)
f.alpha_composite(manche);f.alpha_composite(haut);f.convert('RGB').save('g/zc_mains.png')
# 2. main au genou
im=ouvre('za_genou');o=cut(im,[(190,0),(262,250),(170,250),(150,470),(330,470),(340,340),(262,210),(200,0),(100,0)])
bras=cut(im,[(20,0),(205,0),(258,212),(250,222),(320,340),(318,360),(262,300),(270,450),(150,462),(150,380),(178,262),(124,262)])
f=Image.new('RGBA',(512,512),NUIT);d=ImageDraw.Draw(f)
d.polygon([(60,0),(290,0),(306,130),(346,215),(344,290),(312,370),(300,512),(60,512)],fill=(242,230,222,255),outline=TR)
d.polygon([(60,0),(150,0),(170,280),(150,512),(60,512)],fill=(186,170,212,255))
f.alpha_composite(tourne(bras,(250,270),-22).crop((700-290,700-205,700-290+512,700-205+512)));f.convert('RGB').save('g/zc_genou.png')
# 3. index légèrement courbé, la main posée sur la cuisse
im=ouvre('za_index');f=im.convert('RGBA');d=ImageDraw.Draw(f)
d.polygon([(0,232),(62,240),(210,320),(330,345),(400,400),(420,512),(0,512)],fill=(226,216,230,255));d.polygon([(118,150),(440,118),(452,300),(330,346),(200,318),(100,300)],fill=NUIT)
d.line([(0,232),(100,262),(210,318),(330,346),(400,400),(420,512)],fill=TR,width=4)
main=cut(im,[(0,140),(120,160),(220,190),(300,150),(440,110),(445,140),(380,190),(382,262),(300,275),(212,268),(206,318),(0,240)])
bout=main.copy();q=Image.new('L',im.size,0);ImageDraw.Draw(q).polygon([(392,110),(450,110),(450,160),(398,165)],fill=255);bout.putalpha(Image.fromarray(np.minimum(np.array(main.getchannel('A')),np.array(q))))
r=main.copy();al=np.array(main.getchannel('A'));al[np.array(q)>0]=0;r.putalpha(Image.fromarray(al))
b2=tourne(bout,(396,147),-24).crop((700-396,700-147,700-396+512,700-147+512));r.alpha_composite(b2)
f.alpha_composite(tourne(r,(215,235),-20).crop((700-205,700-272,700-205+512,700-272+512)));f.convert('RGB').save('g/zc_index.png')
s=Image.new('RGB',(1600,512))
for i,n in enumerate(['zc_mains','zc_genou','zc_index']): s.paste(Image.open(f'g/{n}.png'),(i*530,0))
s.save('sheet.png')
