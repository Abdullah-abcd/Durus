# la main qui agrippe le genou : main de gb1.png (contour gardé) posée sur une jambe droite
import sys,numpy as np
from PIL import Image,ImageDraw,ImageFilter
from scipy import ndimage as nd
from gomme import lisse
from place27 import masque,lire,R,G
a=np.asarray(Image.open('/tmp/s/g/gb1.png').convert('RGB')).astype(float); r,g,b=a[...,0],a[...,1],a[...,2]
peau=(r>150)&(r-b>70); z=np.asarray(masque((512,512),[(120,120),(200,125),(262,135),(335,200),(325,275),(240,385),(130,370),(100,280)],0))>128
lab,n=nd.label(nd.binary_closing(peau&z,iterations=2)); t=nd.sum(peau,lab,range(1,n+1)); m=nd.binary_fill_holes(lab==1+int(np.argmax(t)))
# trous entre les doigts (blanc) : rouverts
m&=~((r>235)&(b>205)&(g>225)); m=nd.binary_opening(m,iterations=1); m=nd.binary_dilation(m,iterations=3)
manche=np.asarray(masque((512,512),[(338,-20),(302,40),(301,76),(260,133),(262,140),(300,165),(338,203),(345,204),(392,152),(420,152),(470,90),(512,10),(512,-20)],0))>128
def coupe(m,fl=.8): return np.dstack([a,np.asarray(Image.fromarray((m*255).astype('uint8')).filter(ImageFilter.GaussianBlur(fl))).astype(float)])
def teint(q,t): q=q.copy(); q[...,:3]*=np.array(t); return Image.fromarray(q.clip(0,255).astype('uint8'),'RGBA')
M=teint(coupe(m),(1,.95,.9)); sm=manche&~((b>r+25)&(r<70)); sm=nd.binary_opening(sm,iterations=1); S=teint(coupe(sm),(.95,.88,.97))
ANG=-76; PIV=(250,235)
def droite(q):
    # main droite sur le genou droit : miroir puis rotation (le pouce passe devant, à l'intérieur du genou)
    q=q.transpose(Image.FLIP_LEFT_RIGHT); return q
YP=262
MX,MY=262,250
def loupe():
    k=2; W=512*k; y=np.linspace(0,1,W)[:,None]; x=np.linspace(0,1,W)[None,:]
    fond=np.array([38,34,96.])+np.array([60,30,40.])*np.exp(-(((x-1)/.45)**2+((y-.0)/.6)**2))[...,None]
    im=Image.fromarray(np.dstack([fond,np.full((W,W),255.)]).clip(0,255).astype('uint8'),'RGBA'); d=ImageDraw.Draw(im)
    dv=[(300,-20),(301,60),(303,130),(309,190),(316,232),(314,272),(305,310),(300,380),(298,450),(297,540)]; dr=[(70,-20),(76,120),(84,230),(88,330),(86,440),(84,540)]
    A=lisse([dv[0]]+dv+[dv[-1]],10)[10:-20]; B=lisse([dr[0]]+dr+[dr[-1]],10)[10:-20]; f=lambda P:[(u*k,v*k) for u,v in P]
    d.polygon(f(A)+f(B)[::-1],fill=(236,222,232)); d.polygon(f(B)+[((u+52+14*np.sin(v/70))*k,v*k) for u,v in B[::-1]],fill=(190,166,210)); d.polygon([((u-14)*k,v*k) for u,v in A]+f(A)[::-1],fill=(255,244,226))
    for P in ([(170,300),(200,360),(214,440),(216,530)],[(262,330),(256,400),(258,470)],[(120,150),(170,190),(210,205)]): d.line(f(lisse([P[0]]+P+[P[-1]],10)[10:-20]),fill=(166,140,188),width=2*k,joint='curve')
    d.line(f(A),fill=(22,14,32),width=4*k,joint='curve'); d.line(f(B),fill=(22,14,32),width=4*k,joint='curve')
    dx,dy=14,-6
    jm=np.asarray(masque((W,W),f(A)+f(B)[::-1],0))/255.
    for q,o in ((M,.34),(S,.0)):
        if not o: ImageDraw.Draw(im).polygon([(v*k,w*k) for v,w in ((300,172),(334,180),(332,194),(312,190),(298,182))],fill=(222,140,96))
        g0=Image.new('RGBA',(1000,1000)); g0.alpha_composite(droite(q),(244,244)); g0=g0.resize((1000*k,1000*k),Image.LANCZOS).rotate(ANG,Image.BICUBIC,center=(506*k,480*k)); c=Image.new('RGBA',im.size); c.alpha_composite(g0,(0,0),((506-MX)*k,(480-MY)*k))
        if o:
            s=np.asarray(c)[...,3].astype(float)/255; s=nd.gaussian_filter(nd.shift(s,(9*k,-7*k),order=0),6*k)*jm*255*o; h=Image.new('RGBA',im.size,(50,20,70,0)); h.putalpha(Image.fromarray(s.astype('uint8'))); im.alpha_composite(h)
        if o:
            # la paume épouse le bout du genou ; le pouce passe derrière, à l'intérieur
            Lb=lisse([(352,196)]*2+[(349,214),(338,240),(326,262),(319,282),(315,300),(309,330)]+[(304,420)]*2,10)[10:-20]
            q=np.asarray(c).copy(); hors=np.asarray(masque((W,W),[(0,0),(W,0),(W,190*k)]+f(Lb)+[(304*k,W),(0,W)],0)); av=q[...,3].copy(); q[...,3]=(q[...,3]*(hors/255.)).astype('uint8'); c=Image.fromarray(q,'RGBA')
            t=Image.new('RGBA',im.size); ImageDraw.Draw(t).line(f(Lb[:52]),fill=(22,14,32),width=4*k,joint='curve'); tq=np.asarray(t).copy(); tq[...,3]=np.minimum(tq[...,3],nd.maximum_filter(av,3)); t=Image.fromarray(tq,'RGBA'); im.alpha_composite(c); im.alpha_composite(t); c.alpha_composite(t); loupe.main=c; continue
        P=lisse([(303,96)]*2+[(300,66),(318,34),(350,8),(372,-30)]+[(372,-30)],10)[10:-20]; Q=lisse([(408,157)]*2+[(446,150),(468,118),(520,70),(560,30)]+[(560,30)],10)[10:-20]
        e=ImageDraw.Draw(im); e.polygon(f(P)+[(600*k,-30*k)]+f(Q)[::-1],fill=(238,222,244)); e.polygon(f(Q)+[(560*k,-10*k),(470*k,70*k),(430*k,120*k)],fill=(214,190,216)); e.line(f(P),fill=(22,14,32),width=4*k,joint='curve'); e.line(f(Q),fill=(22,14,32),width=4*k,joint='curve')
        c=np.asarray(c).copy(); c[...,3]=(c[...,3]*(np.asarray(masque((W,W),[(290*k,60*k),(420*k,130*k),(420*k,300*k),(200*k,300*k),(200*k,60*k)],3))/255.)).astype('uint8'); im.alpha_composite(Image.fromarray(c,'RGBA'))
    return im.convert('RGB').resize((512,512),Image.LANCZOS)
def entier(e=.27,wx=302,wy=409):
    loupe(); a=np.asarray(lire('incline')).astype(float)
    # ancienne main effacée : la jambe reprend, le fond reprend
    z=np.asarray(masque((640,640),[(255,470),(255,440),(276,412),(288,411),(302,415),(302,476),(255,476)],.8))[...,None]/255.; a=a*(1-z)+np.repeat(a[478:479],640,0)*z
    z=np.asarray(masque((640,640),[(302,415),(309,417.5),(317,414),(320,414),(320,466),(302,466)],.5))[...,None]/255.; a=a*(1-z)+np.repeat(a[:,326:327],640,1)*z
    im=Image.fromarray(a.clip(0,255).astype('uint8')).convert('RGBA'); h=loupe.main.resize((round(512*e),)*2,Image.LANCZOS); q=np.asarray(h).copy(); q[...,:3]=(q[...,:3]*np.array([1,.97,.95])).astype('uint8'); h=Image.fromarray(q,'RGBA')
    c=Image.new('RGBA',im.size); c.alpha_composite(h,(round(wx-318*e),round(wy-178*e)))
    # la manche reste devant le poignet
    b=np.asarray(masque(im.size,[(0,0),(640,0),(640,700),(0,700)],0)).copy(); m=255-np.asarray(masque(im.size,[(284,396),(293,411.5),(311,418),(318,413),(330,380),(300,370)],.4)); q=np.asarray(c).copy(); q[...,3]=(q[...,3]*(m/255.)).astype('uint8'); c=Image.fromarray(q,'RGBA')
    s=nd.gaussian_filter(nd.shift(q[...,3].astype(float),(1.5,-2)),1.5)*.3; s[:,302:]=0; s=s*(m/255.); o=Image.new('RGBA',im.size,(60,20,80,0)); o.putalpha(Image.fromarray(s.astype('uint8'))); im.alpha_composite(o); im.alpha_composite(c); return im.convert('RGB')
if __name__=='__main__':
    l=loupe(); w=entier()
    if len(sys.argv)>1: l.save(R+G%'l-genou',quality=88,method=6); w.save(R+G%'incline',quality=90,method=6)
    S=Image.new('RGB',(1800,900)); S.paste(l.resize((900,900),3),(0,0)); S.paste(w.crop((210,330,370,490)).resize((900,900),3),(900,0)); S.save('/tmp/s/pg.png')
