from outils import *
import sys
def grain(a,m,s,f=.5):
    """grain d'imprimeur : la valeur a (0..1) devient une poussière de points fins"""
    n=np.random.default_rng(abs(s)).random((H,W)).astype(np.float32); n=gau(n,.7); n=np.clip((n-n.mean())/n.std()*.22+.5,0,1); return np.clip(a+(n-.5)*f*4*a*(1-a),0,1)*m
def colline(c,f,haut,bas,lum,ep=60,h=420,lx=450,gl=.6,s=0):
    """un aplat : dégradé franc de la crête à la base, une lisière de lumière en grain"""
    m=sol(f); d=np.clip((Y-f[None,:])/h,0,1); co=mix(np.broadcast_to(C(haut),(H,W,3)),C(bas),d**.8); e=np.exp(-np.clip(Y-f[None,:],0,None)/ep)*np.exp(-((X-lx)/420)**2)
    co=mix(co,C(lum),grain(e*gl,1,s+3)); return mix(c,co,m)
def bosses(y,pts):
    """crête : maximum lissé de bosses rondes (x, hauteur, largeur)"""
    x=np.arange(W,dtype=np.float32); a=np.zeros(W,np.float32)
    for px,h,l in pts: a+=np.exp(np.clip(h*np.exp(-((x-px)/l)**2)/26,0,60))-1
    return y-26*np.log1p(a)
def ellipse(x,y,a,b,an=0):
    t=np.linspace(0,6.2832,90); u,v=np.cos(t)*a,np.sin(t)*b; k=np.radians(an); return [(x+p*np.cos(k)-q*np.sin(k),y+p*np.sin(k)+q*np.cos(k)) for p,q in zip(u,v)]
def nuage(c,x,y,l,h,col,bas,al=1):
    """nuage plat : des arrondis posés sur une ligne, le bas se fond"""
    m=np.zeros((H,W),np.float32)
    for dx,r in [(-.62,.42),(-.28,.80),(.10,1.),(.46,.66),(.74,.36)]: m=np.maximum(m,poly(ellipse(x+dx*l,y-r*h*.32,l*.30*(.6+.5*r),r*h*.72)))
    m=np.maximum(m,poly(ellipse(x,y,l*1.12,h*.20))); m*=np.clip(1-(Y-y)/(h*.22),0,1); d=np.clip((Y-(y-h))/(h*1.1),0,1); return mix(c,mix(np.broadcast_to(C(col),(H,W,3)),C(bas),d),m*al*(1-.55*pas(.55,1,d)))
def arbre(c,x,y,h,col,lum,g=1,s=1):
    """arbre en goutte : une forme pleine, une moitié éclairée"""
    t=np.linspace(0,1,60); w=h*.235*np.sin(np.pi*t**.72)**.80; p=[(x-a,y-h*.10-h*.90*b) for a,b in zip(w,t)]+[(x+a,y-h*.10-h*.90*b) for a,b in zip(w[::-1],t[::-1])]
    m=poly(p); tr=poly([(x-h*.014,y+4),(x-h*.010,y-h*.4),(x+h*.010,y-h*.4),(x+h*.014,y+4)]); co=np.broadcast_to(C(col),(H,W,3)); d=np.clip(((X-x)*g/(h*.24)+.15),0,1)*np.clip(1.25-(y-Y)/h*.5,0,1); d=d*pas(y-h*.05,y-h*.55,Y)
    co=mix(co,C(lum),grain(d*.72,1,s)); c=mix(c,co,m); return mix(c,C(col)*.72,tr*(1-m*.4))
def etoiles(c,n,ymax,s,col):
    r=np.random.default_rng(s)
    for i in range(n): x,y,q=r.random()*W,r.random()**1.4*ymax,r.random(); c=mix(c,C(col),poly(ellipse(x,y,.9+1.7*q**4,.9+1.7*q**4))*(.35+.6*q))
    return c
def lune():
    """nuit violette : pleine lune, collines rondes, arbres en goutte"""
    c=grad([(0,'#1b1547'),(.20,'#33246f'),(.38,'#6a42a4'),(.50,'#b272c4'),(.57,'#f0a9cf')]); c=etoiles(c,120,800,4,'#efe2ff'); lx,ly=690,556
    d=np.hypot(X-lx,Y-ly)
    for R,a in [(300,.07),(222,.09),(154,.13)]: c=mix(c,C('#f3b8e6'),np.clip(R-d+.5,0,1)*a)
    mo=mix(np.broadcast_to(C('#fff3f4'),(H,W,3)),C('#f6cbe6'),grain(np.clip((X-lx+(Y-ly))/230+.45,0,1)*.8,1,9)); 
    for x,y,q in [(-34,-22,24),(26,-46,13),(34,20,18),(-12,44,11)]: mo=mix(mo,C('#efc0df'),poly(ellipse(lx+x,ly+y,q,q*.92))*.55)
    c=mix(c,mo,np.clip(98-d+.5,0,1))
    c=nuage(c,190,560,150,58,'#8a5bb8','#6d47a6',.9); c=nuage(c,800,646,150,46,'#f4bfe0','#c98bcf',.95); c=nuage(c,330,790,120,40,'#d99bd2','#b57bc6',.8); c=nuage(c,560,300,110,36,'#6a48a2','#54398f',.8)
    x=np.arange(W)
    c=colline(c,bosses(1010,[(120,150,150),(430,95,140),(800,190,170),(620,90,110)]),'#a869c6','#e79fd2','#ffd9ee',46,230,640,.8,1)
    c=colline(c,bosses(1075,[(300,165,170),(20,80,120),(560,60,120),(900,120,170)]),'#7a4bb0','#c07fcb','#ffc3e8',40,250,640,.75,2)
    for a,b,h in [(700,1010,70),(738,1016,54),(664,1020,46)]: c=arbre(c,a,b,h,'#7443a6','#f0a6dc',-1,a)
    c=colline(c,bosses(1130,[(760,130,190),(430,40,130),(110,95,170)]),'#5a379c','#9a5fbd','#f3a5dd',46,240,620,.8,3)
    for a,b,h in [(150,1046,120),(206,1054,88),(98,1056,92),(612,1070,86),(652,1050,116),(700,1028,96)]: c=arbre(c,a,b,h,'#4a2f8c','#d88ad2',1 if a<500 else -1,a)
    c=colline(c,bosses(1215,[(250,115,230),(640,40,170),(900,120,190)]),'#3b2680','#5c3a9c','#c57fd6',50,260,560,.7,4)
    for a,b,h in [(330,1118,190),(262,1106,150),(396,1134,130),(830,1112,210),(770,1138,150),(884,1106,170)]: c=arbre(c,a,b,h,'#2c1d6a','#a765c6',1 if a<600 else -1,a)
    c=colline(c,bosses(1330,[(60,140,220),(520,60,260),(860,60,200)]),'#241a5c','#140f3c','#7c4fb4',54,330,560,.55,5)
    for a,b,h in [(70,1196,300),(-10,1200,240),(150,1216,210)]: c=arbre(c,a,b,h,'#170f45','#6b43a4',1,a)
    c=colline(c,bosses(1480,[(800,110,300),(200,30,200)]),'#130d38','#090722','#3e2c7c',60,300,700,.5,6)
    ecris('aplats-lune',c,np.stack([np.exp(-((Y-1080)/90)**2),np.exp(-d/200),1-pas(700,860,Y)],-1),.004,90)
def dunes():
    """grand soleil : un disque, des dunes à deux faces, rien d'autre"""
    c=grad([(0,'#3a1140'),(.18,'#7c1f4d'),(.34,'#d1405a'),(.46,'#f9805f'),(.56,'#ffc084')]); c=etoiles(c,46,420,8,'#ffd9cf'); lx,ly=450,962; d=np.hypot(X-lx,Y-ly)
    for R,a in [(560,.10),(440,.12),(335,.16)]: c=mix(c,C('#ffb27a'),np.clip(R-d+.5,0,1)*a)
    so=grad([(.41,'#fff2cf'),(.51,'#ffd08e'),(.56,'#ff9f74')]); m=np.clip(212-d+.5,0,1); c=mix(c,so,m)
    for y,l,h,x in [(480,150,40,170),(560,110,30,760)]: c=nuage(c,x,y,l,h,'#ee6a62','#d64d5e',.75)
    # bandes de brume : des traits pleins aux bouts ronds
    for x,y,l,e,a in [(270,905,180,9,.95),(630,944,220,11,.95),(760,868,80,6,.8)]: c=mix(c,C('#ffd9a6') if abs(x-450)>150 else C('#ffb985'),poly([(x-l+q[0]*0,y) for q in []] or [(x+(l if np.cos(t)>0 else -l)+e*np.cos(t),y+e*np.sin(t)) for t in np.linspace(0,6.283,60)])*a)
    t=np.arange(W,dtype=np.float32)
    def crete(p):
        from numpy.polynomial import polynomial; xs,ys=zip(*p); xs,ys=np.array(xs,float),np.array(ys,float); m=np.gradient(ys,xs); i=np.clip(np.searchsorted(xs,t)-1,0,len(xs)-2); h=xs[i+1]-xs[i]; u=(t-xs[i])/h
        return ((2*u**3-3*u**2+1)*ys[i]+(u**3-2*u**2+u)*h*m[i]+(-2*u**3+3*u**2)*ys[i+1]+(u**3-u**2)*h*m[i+1]).astype(np.float32)
    def dune(c,f,arete,cl,cl2,om,om2,lu,s,h=300,ep=26):
        """arete : la ligne qui descend de la crête et sépare le jour de l'ombre (points)"""
        m=sol(f); k=np.clip((Y-f[None,:])/h,0,1); jour=mix(np.broadcast_to(C(cl),(H,W,3)),C(cl2),k); e=np.exp(-np.clip(Y-f[None,:],0,None)/ep); jour=mix(jour,C(lu),grain(e*.85,1,s))
        nuit=mix(np.broadcast_to(C(om),(H,W,3)),C(om2),k); a=np.zeros((H,W),np.float32)
        for ar in arete:
            ys=np.arange(H,dtype=np.float32); px,py=zip(*[(q[0],q[1]) for q in ar[0]]); py=np.array(py,float); px=np.array(px,float); mm=np.gradient(px,py); i=np.clip(np.searchsorted(py,ys)-1,0,len(py)-2); hh=py[i+1]-py[i]; u=np.clip((ys-py[i])/hh,0,1)
            xs=(2*u**3-3*u**2+1)*px[i]+(u**3-2*u**2+u)*hh*mm[i]+(-2*u**3+3*u**2)*px[i+1]+(u**3-u**2)*hh*mm[i+1]; q=np.clip((X-xs[:,None])*ar[1]*.8+.5,0,1)
            if len(ar)>2: q=q*np.clip((ar[2]-X)*ar[1]/90,0,1)
            a=np.maximum(a,q)
        return mix(c,mix(jour,nuit,a),m)
    c=dune(c,crete([(-10,1010),(170,968),(330,1000),(560,985),(720,940),(910,985)]),[([(170,940),(205,1010),(180,1100)],-1),([(720,930),(690,990),(735,1100)],1)],'#f98f68','#e8665f','#d9565c','#c8455a','#ffd9a0',1,200)
    c=dune(c,crete([(-10,1010),(110,1020),(330,1082),(540,1060),(700,1010),(910,1075)]),[([(700,990),(668,1060),(716,1130),(640,1240)],1)],'#ef6d5e','#cf4559','#a92f52','#8f2550','#ffc48c',2,240)
    c=dune(c,crete([(-10,1130),(150,1078),(290,1050),(470,1120),(700,1180),(910,1150)]),[([(290,1040),(330,1110),(262,1190),(330,1330),(300,1500)],-1)],'#d94b58','#9c2a4f','#741f49','#4d1540','#ffab7c',3,330)
    c=dune(c,crete([(-10,1330),(200,1290),(430,1230),(640,1170),(910,1275)]),[([(640,1150),(596,1230),(668,1320),(560,1450),(640,1700)],1)],'#a42c50','#521640','#46123c','#270a2c','#f5845f',4,340)
    c=dune(c,crete([(-10,1390),(240,1400),(500,1480),(910,1420)]),[([(240,1380),(300,1500),(230,1700)],-1)],'#43103a','#1d0823','#260a2a','#12051a','#8f2a4e',5,300,40)
    ecris('aplats-dunes',c,np.stack([np.exp(-((Y-960)/60)**2),np.exp(-np.clip(d-212,0,None)/160),1-pas(780,860,Y)],-1),.004,90)
if __name__=='__main__':
    for f in sys.argv[1:] or ['lune','dunes']: globals()[f]()
