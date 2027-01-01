# pose le pied de pied27.py dans chaque image de la prière (à partir des images de la maquette 26)
import subprocess,io,sys,numpy as np
from PIL import Image,ImageDraw,ImageFilter
from scipy import ndimage as nd
from pied27 import plie
G='docs/refonte/maquette-12/img/g-%s.webp'; R='/home/user/Durus/'
def lire(n): return Image.open(io.BytesIO(subprocess.check_output(['git','-C',R,'show','516c528:'+G%n]))).convert('RGB')
F=plie(62,26); bb=F.getbbox(); F=F.crop(bb)   # talon en haut à gauche, orteils en bas
def teinte(f,t,ombre=.0):
    a=np.asarray(f).astype(float); h,w=a.shape[:2]; a[...,:3]*=np.array(t)
    x=np.linspace(0,1,w)[None,:,None]; a[...,:3]*=1-ombre*(1-np.clip(x*2.2,0,1)); return Image.fromarray(a.clip(0,255).astype('uint8'),'RGBA')
def masque(s,p,fl=.5,k=4):
    m=Image.new('L',(s[0]*k,s[1]*k)); ImageDraw.Draw(m).polygon([(x*k,y*k) for x,y in p],fill=255); m=m.resize(s,Image.LANCZOS); return m.filter(ImageFilter.GaussianBlur(fl)) if fl else m
def lignes(a,x,p,fl=.6):
    m=np.asarray(masque((640,640),p,fl))[...,None]/255.; c=np.repeat(nd.gaussian_filter1d(a[:,x:x+1].astype(float),.6,axis=0),640,1); return a*(1-m)+c*m
def pose(n,h,px,bas,t,ombre,effaces,bord,L=0):
    a=np.asarray(lire(n)).astype(float)
    for col,p in effaces:
        if isinstance(col,tuple): m=np.asarray(masque((640,640),p,.5))[...,None]/255.; a=a*(1-m)+np.array(col,float)*m
        else: a=lignes(a,col,p)
    im=Image.fromarray(a.clip(0,255).astype('uint8')).convert('RGBA'); k=h/F.size[1]; f=teinte(F,t,ombre).resize((round(F.size[0]*k),h),Image.LANCZOS)
    o=Image.new('L',im.size); d=ImageDraw.Draw(o); d.ellipse((px+h*.10,bas-4,px+h*.52,bas+4),fill=150); o=o.filter(ImageFilter.GaussianBlur(2)); c=Image.new('RGBA',im.size,(20,4,30,0)); c.putalpha(o); im.alpha_composite(c)
    c=Image.new('RGBA',im.size); c.alpha_composite(f,(px,bas-h)); q=np.asarray(c).astype(float).copy(); q[...,3]*=np.asarray(masque(im.size,bord,.35))/255.
    im.alpha_composite(Image.fromarray(q.astype('uint8'),'RGBA')); return im.convert('RGB')
def ass(px,x,gauche):
    # x : bord du bas de l'habit. gauche : pied gauche couché visible derrière (assis et 1er tashahhud)
    lav=[(x-24,498),(x-4,498),(x-1.5,498),(x-1,502.5),(x+1.4,503.2),(x+1.4,510),(x-10,514),(x-20,522),(x-26,522)]
    e=[((184,153,206),lav),(140 if gauche else 150,[(164,470),(192,470),(193.5,480),(196,505),(196,530),(196,566),(164,566)] if not gauche else [(166,470),(192,470),(193.5,480),(196,505),(196,535),(166,535)])]
    if gauche: e=e[:1]+[(140,[(173,520),(200,520),(200,566),(168,566),(168,558),(173,556)])]+e[1:]+[(170,[(170,535),(216,535),(216,558),(200,557.6),(170,556)]),((30,16,40),[(163,534.4),(170,533.9),(200,533.4),(214,533.2),(214,534.5),(200,534.7),(170,535.2),(163,535.4)]),((60,20,45),[(166,557.2),(200,558),(212,558),(212,559),(200,559.1),(166,558.3)])]
    return dict(h=88,px=px,bas=561,t=(.88,.66,.70),ombre=.16,effaces=e,bord=[(0,0),(x-6,0),(x-6,476),(x-3,484),(x+1,500),(x+1.5,640),(0,640)])
P={
 'prosterne':dict(h=76,px=125,bas=560,t=(.98,.83,.78),ombre=.16,effaces=[(103,[(112,480),(170,478),(161.5,490),(160,520),(160,546),(161,556),(150,566),(112,566)])],bord=[(0,0),(163,0),(162,488),(160,510),(160,546),(165,562),(165,640),(0,640)]),
 'leve':dict(h=94,px=184,bas=560,t=(.9,.7,.74),ombre=.16,effaces=[(134,[(168,566),(168,460),(200,458),(222,466),(229.5,468),(228,500),(230,526),(232,540),(233,566)])],bord=[(0,0),(230,0),(230,484),(228,495),(228.5,510),(231,526),(238,562),(238,640),(0,640)]),
 'assis':ass(186,232,1),'tash1':ass(186,232,1),'dernier':ass(182,227,0),'droite':ass(182,227,0),'gauche':ass(182,227,0),'repos':ass(182,227,0),
}
def loupe():
    k=3; W=520*k; im=Image.new('RGBA',(W,W)); y=np.linspace(0,1,W)[:,None]; x=np.linspace(0,1,W)[None,:]
    g=np.array([38,34,96.])+np.array([26,14,34.])*np.exp(-(((x-.45)/.5)**2+((y-.35)/.5)**2))[...,None]; im=Image.fromarray(np.dstack([g,np.full((W,W),255.)]).astype('uint8'),'RGBA'); d=ImageDraw.Draw(im); q=lambda *p:[(a*k,b*k) for a,b in p]
    d.rectangle((0,424*k,W,W),fill=(84,14,34)); d.rectangle((0,424*k,W,427*k),fill=(46,8,28)); d.rectangle((0,492*k,W,499*k),fill=(206,150,84)); d.rectangle((0,W-14*k,W,W),fill=(58,8,28))
    o=Image.new('L',im.size); ImageDraw.Draw(o).ellipse((112*k,440*k,270*k,474*k),fill=150); o=o.filter(ImageFilter.GaussianBlur(9*k)); c=Image.new('RGBA',im.size,(20,4,30,0)); c.putalpha(o); im.alpha_composite(c)
    h=372*k; r=h/F.size[1]; f=teinte(F,(.98,.83,.78),.16).resize((round(F.size[0]*r),h),Image.LANCZOS); im.alpha_composite(f,(72*k,(462*k)-h))
    from gomme import lisse
    def forme(p,c): d.polygon([(a*k,b*k) for a,b in p],fill=c)
    bord=[(262,66),(256,110),(250,170),(252,240),(262,300),(276,360),(292,418),(306,462)]
    L=lisse([bord[0]]+bord+[bord[-1]],10)[10:80]; T=[tuple(v) for v in L]
    forme(T+[(520,462),(520,20)],(196,184,222)); forme([(270,80),(520,40),(520,150),(400,130)],(214,204,232)); forme([(292,250),(420,300),(520,330),(520,400),(380,340)],(170,156,206)); forme([(300,420),(520,404),(520,462),(306,462)],(180,166,212))
    d.line([(a*k,b*k) for a,b in T],fill=(24,14,36),width=4*k,joint='curve'); d.line(q((262,66),(340,44),(520,16)),fill=(24,14,36),width=4*k,joint='curve'); d.line(q((306,462),(520,462)),fill=(24,14,36),width=4*k); d.line(q((301,436),(400,430),(520,424)),fill=(120,104,160),width=2*k)
    im=im.convert('RGB').resize((520,520),Image.LANCZOS); o=Image.new('RGB',(520,520)); o.paste(im.crop((0,0,1,520)).resize((44,520)),(0,0)); o.paste(im,(44,0)); return o
if __name__=='__main__':
    if sys.argv[1]=='tout':
        for n in P: pose(n,**P[n]).save(R+G%n,quality=90,method=6)
        loupe().save(R+G%'l-pied',quality=88,method=6); sys.exit()
    if sys.argv[1]=='loupe': loupe().save('/tmp/s/pg.png'); sys.exit()
    S=Image.new('RGB',(1600,800))
    for i,n in enumerate(sys.argv[1:]):
        im=pose(n,**P[n]); im.save('/tmp/s/q_%s.png'%n); S.paste(im.crop((90,430,290,630)).resize((800,800),3),(i*800,0))
    S.save('/tmp/s/pg.png')
