from outils import *
import sys
"""Gouache : l'image n'existe que par les touches de pinceau, des grandes aux petites, du fond vers nous."""
def poils(s,L=128,l=44):
    r=np.random.default_rng(s); y,x=np.mgrid[0:l,0:L].astype(np.float32); u=(x/L-.5)*2; v=(y/l-.5)*2
    b=np.repeat(cv2.resize(r.random((11,1)).astype(np.float32),(1,l),interpolation=cv2.INTER_CUBIC),L,1); t=cv2.resize(r.random((22,9)).astype(np.float32),(L,l),interpolation=cv2.INTER_CUBIC)
    bout=1-pas(.62+.30*b,.74+.30*b,np.abs(u+.0*v)); cote=1-pas(.62,.92,np.abs(v)+.18*(t-.5)); a=bout*cote*np.clip(.80+.55*(t-.35)*pas(-.6,1,u)+.2,0,1); q=np.zeros((L,L),np.float32); q[(L-l)//2:(L-l)//2+l]=a; return q
BR=[poils(i) for i in range(8)]; CACHE={}
def tampon(v,lo,ep,an):
    k=(v,int(round(np.log(lo)*7)),int(round(ep*8)),int(round(an/7.5))%48)
    if k not in CACHE:
        lo=np.exp(k[1]/7); n=int(lo)+3; M=cv2.getRotationMatrix2D((64,64),-k[3]*7.5,1.); S=np.array([[lo/128,0,0],[0,lo/128*(k[2]/8)/.34,0]]) 
        R=np.radians(k[3]*7.5); a,b=lo/128,lo/128*(k[2]/8)/.34; A=np.array([[np.cos(R)*a,-np.sin(R)*b],[np.sin(R)*a,np.cos(R)*b]]); t=np.array([n/2,n/2])-A@np.array([64,64]); CACHE[k]=cv2.warpAffine(BR[v],np.hstack([A,t[:,None]]).astype(np.float32),(n,n),flags=cv2.INTER_AREA if lo<100 else cv2.INTER_LINEAR)
    return CACHE[k]
class Toile:
    def __init__(s,c): s.c=np.ascontiguousarray(c.astype(np.float32)); s.r=graine(3)
    def touche(s,x,y,lo,ep,an,col,al=1.):
        t=tampon(int(s.r.integers(8)),max(lo,4),ep,an); n=t.shape[0]; x0,y0=int(x-n/2),int(y-n/2); a,b,c,d=max(0,x0),max(0,y0),min(W,x0+n),min(H,y0+n)
        if a>=c or b>=d: return
        m=t[b-y0:d-y0,a-x0:c-x0,None]*al; z=s.c[b:d,a:c]; z+=(col-z)*m
    def champ(s,guide,n,lo,ep,an,y0=0,y1=H,jit=.03,al=.9,masque=None,x0=0,x1=W):
        """couvre une zone de touches dont la couleur vient du guide"""
        r=s.r
        for _ in range(n):
            x,y=x0+r.random()*(x1-x0),y0+r.random()*(y1-y0); i,j=int(np.clip(y,0,H-1)),int(np.clip(x,0,W-1))
            if masque is not None and masque[i,j]<.5: continue
            q=(r.normal()*jit); col=guide[i,j]*(1+q)+r.normal(size=3)*jit*.25; s.touche(x,y,lo*(.7+.6*r.random()),ep,(an(x,y) if callable(an) else an)+r.normal()*9,col.astype(np.float32),al)
    def masse(s,x,y,R,om,mi,lu,sol=(-.5,-.8),n=1.,ap=.72,t=1.,fort=1.,an=None):
        """un paquet de feuillage (ou de nuage) : ombre, demi-ton, lumière du côté du soleil, bord cassé"""
        r=s.r; om,mi,lu=C(om) if isinstance(om,str) else om,C(mi) if isinstance(mi,str) else mi,C(lu) if isinstance(lu,str) else lu; l=np.hypot(*sol); sx,sy=sol[0]/l,sol[1]/l
        for col,q,dec,ray,ta in [(om,34,0,1.,.62),(om,22,-.05,1.12,.30),(mi,30,.26,.74,.42),(mi,22,.38,.70,.26),(lu,int(17*fort),.56,.46,.28),(lu,int(20*fort),.70,.42,.16)]:
            for _ in range(int(q*n)):
                a=r.random()*6.283; e=np.sqrt(r.random())*ray*R; px,py=x+np.cos(a)*e+sx*dec*R,y+(np.sin(a)*e+sy*dec*R)*ap; k=1+r.normal()*.045
                s.touche(px,py,max(5,R*ta*t*(.7+.6*r.random())),.46,(an if an is not None else 58+(px-x)/R*38)+r.normal()*30,np.clip(col*k,0,1),.94)
def melange(a,b,t): return C(a)*(1-t)+C(b)*t
def allee():
    r=graine(4); gd=grad([(0,'#7fb8a4'),(.30,'#c9dfa8'),(.50,'#f3eeb4'),(.58,'#dfe59a'),(1,'#5f8f5a')]); T=Toile(gd); sx,sy=520,760; so=(.15,-.9)
    T.champ(gd,900,190,.34,lambda x,y:60+x*.05,0,1200,.05)
    # lointain : masses pâles mangées de lumière
    for i in range(80): x=r.random()*W; k=abs(x-sx)/480; T.masse(x,1000-r.random()*(260+620*min(1,k)),70+30*r.random(),melange('#a9cc94','#6aa584',min(1,k)),melange('#cfe0a0','#8fc08c',min(1,k)),'#f6f2b8',so,.8,t=1.1)
    guide=T.c.copy()
    def tronc(x,y0,y1,l,om,lu,pen=0):
        n=int((y1-y0)/13)
        for i in range(n):
            t=i/n; y=y0+(y1-y0)*t; w=l*(.62+.38*t+.55*max(0,t-.86)*4); cx=x+pen*(1-t)
            for q in range(4): e=(q/3-.5); f=np.clip(.5+e*(1.1 if x<sx else -1.1),0,1)**1.6; T.touche(cx+e*w*.74+r.normal()*2,y,46+l*.5,.30,88+r.normal()*5,(melange(om,lu,f*.95)*(1+r.normal()*.05)).astype(np.float32),.93)
    for x,l,y in [(210,20,1010),(330,16,985),(690,18,990),(780,24,1015),(60,26,1030)]: tronc(x,120,y,l,'#5f8a6a','#d5da96',r.normal()*20)
    for i in range(46):
        x=r.random()*W; k=min(1,abs(x-sx)/430); y=r.random()*760
        if np.hypot((x-sx)/330,(y-800)/520)<1: continue
        T.masse(x,y,74+34*r.random(),'#3f7a5e','#74a85e','#dfe58a',so,.9)
    # sol : herbe et chemin
    f=lambda x:1010-30*np.exp(-((x-sx)/210)**2)*-1-60*min(1,abs(x-sx)/500)
    g=grad([(.55,'#b9cf74'),(.62,'#7fae58'),(.72,'#3f7a4e'),(.86,'#1c4a40'),(1,'#0f2f30')]); mid=505+(Y-1010)*-.10+58*np.sin((Y-1010)/125); dem=14+np.clip(Y-1005,0,None)*.42; ch=pas(1.12,.88,np.abs(X-mid)/dem)*(Y>1006); pg=grad([(.55,'#f6e6b0'),(.63,'#dcbf86'),(.74,'#8f7f63'),(.88,'#43504c'),(1,'#1d3236')]); g=mix(g,pg,ch)
    om=pas(.44,.60,bruit(230,70,12,4)); om=om*pas(1000,1060,Y); g=mix(g,g*np.array([.42,.60,.66],np.float32),om*.88); so2=np.zeros((H,W),bool)
    for x in range(W): so2[int(f(x)):,x]=True
    T.c[so2]=g[so2]; T.champ(g,2600,95,.30,lambda x,y:r.normal()*8,990,H,.05,masque=so2); T.champ(g,5200,44,.32,lambda x,y:r.normal()*8 if ch[int(min(y,H-1)),int(min(x,W-1))]>.5 else -70+r.normal()*22,995,1500,.07,masque=so2)
    # sous-bois de chaque côté
    for y,R,om1,mi,lu,q in [(1020,50,'#3f7d57','#86b35a','#eceb8e',30),(1085,72,'#285f4c','#5d9650','#cfdc74',26)]:
        for i in range(q):
            sg=-1 if i%2 else 1; e=r.random(); x=sx-15+sg*((120 if y<1050 else 215)+e*330); T.masse(x,y-55*e+r.normal()*10,R*(.7+.5*r.random()),om1,mi,lu,so,.9)
    # grands arbres du premier plan
    tronc(118,-20,1130,92,'#23413d','#a8a468',30); tronc(815,-20,1150,112,'#1d3838','#94985f',-36); 
    for i in range(90):
        x=r.random()*W; y=r.random()*640; q=np.hypot((x-sx+40)/400,(y-800)/600)
        if q<1.02: continue
        k=pas(1.0,1.5,q); T.masse(x,y,84+40*r.random(),melange('#28604e','#123b3a',k),melange('#4f8f54','#246050',k),melange('#cfdc74','#5f9a58',k),so,.95,fort=1.15-.6*k)
    for y,R,om1,mi,lu,q in [(1190,96,'#17443e','#33704a','#9cbb5a',20),(1330,130,'#0e3135','#1d5145','#4a8450',18)]:
        for i in range(q): sg=-1 if i%2 else 1; e=r.random(); x=sx-40+sg*(300+ (40 if y>1200 else 0)+e*260); T.masse(x,y-80*e,R*(.7+.5*r.random()),om1,mi,lu,so,.95,fort=.8)
    # la lumière filtrée : posée en touches, pas en rayons
    lu=np.exp(-(((X-sx)/250)**2+((Y-770)/300)**2)); T.c=T.c+(1-T.c)*(C('#fff0b0')*(lu*.42)[...,None]); 
    for i in range(60): 
        y=1035+abs(r.normal())*170; y=min(y,1330); w=14+(y-1005)*.42; x=float(mid[int(y),int(W/2)])+(r.random()-.5)*w*1.0; T.touche(x,y,30+(y-1000)*.16,.34,r.normal()*7,(melange('#fff0bc','#e8c98a',min(1,(y-1030)/300))).astype(np.float32),.62)
    T.c=mix(T.c,T.c*np.array([.45,.62,.72],np.float32),pas(1180,1560,Y)*.75)
    T.c=np.clip(T.c,0,1)**1.12*np.array([.96,.97,.90],np.float32)
    fx=np.stack([np.clip(1-pas(500,900,Y)+.5*pas(150,330,np.abs(X-sx))*(Y<1300),0,1),lu,ch*pas(1010,1050,Y)],-1); ecris('gouache-allee',T.c,fx,.002,90)
def colline():
    r=graine(6); gd=grad([(0,'#2b4a8c'),(.20,'#5a7fbd'),(.40,'#b0b4d8'),(.54,'#f0c9bf'),(.60,'#f7d3b0')]); T=Toile(gd); so=(-.75,-.65)
    T.champ(gd,1100,230,.30,lambda x,y:-6+8*np.sin(x*.01+y*.004),0,1150,.03); T.champ(gd,500,120,.26,lambda x,y:-6,0,1150,.045,al=.6)
    # filets de nuage hauts
    for x,y,l in [(220,250,240),(690,170,200),(560,330,170)]:
        for i in range(46): T.touche(x+r.normal()*l*.5,y+r.normal()*13,90*(.5+r.random()),.20,-7+r.normal()*5,melange('#cfd9ea','#f4d9d4',r.random()).astype(np.float32),.55)
    # le grand cumulus : tours de masses rondes
    def cumulus(boules,om,mi,lu,n):
        """la forme d'abord (des boules éclairées), puis les touches qui la suivent"""
        z=np.full((H,W),-1e3,np.float32); nx=np.zeros((H,W),np.float32); ny=nx.copy()
        for bx,by,R in boules:
            dx,dy=(X-bx)/R,(Y-by)/(R*.86); q=1-dx*dx-dy*dy; h=np.where(q>0,np.sqrt(np.maximum(q,0))*R+R*.1,-1e3); k=h>z; z[k]=h[k]; nx[k]=dx[k]; ny[k]=dy[k]
        m=z>-900; nx=gau(nx,5); ny=gau(ny,5); lm=np.clip(-(nx*.62+ny*.78)*.62+.40+(bruit(70,55,31,3)-.5)*.34,0,1); lm=lm*(1-.62*pas(700,960,Y)); g=mix(np.broadcast_to(C(om),(H,W,3)),C(mi),pas(.10,.42,lm)); g=mix(g,C(lu),pas(.46,.74,lm))
        mg=gau(m.astype(np.float32),3); an=lambda x,y:np.degrees(np.arctan2(ny[int(min(y,H-1)),int(min(x,W-1))],nx[int(min(y,H-1)),int(min(x,W-1))]+1e-3))+90
        T.champ(g,n*2,74,.42,an,200,1000,.02,.92,mg>.72); T.champ(g,n*5,40,.44,an,200,1000,.025,.92,mg>.6); T.champ(g,n*5,22,.46,an,200,1000,.03,.85,mg>.5)
    def tour(x,y,l,h,n):
        b=[]
        for i in range(n): t=i/n; b.append((x+(r.random()-.5)*2*l*(1-t)**.8,y-h*t+r.normal()*12,(58+52*r.random())*(1.15-.45*t)))
        return b
    cumulus(tour(690,960,330,250,30)+tour(560,900,170,420,22)+tour(800,900,120,300,14),'#8f95c4','#dcbccf','#fff1de',900); cumulus(tour(90,985,250,210,24),'#989bc8','#e2bfcc','#ffefdc',800)
    for i in range(60): T.touche(r.random()*W,935+r.normal()*22,170,.22,r.normal()*3,melange('#e6bfc6','#f7d9c4',r.random()).astype(np.float32),.6)
    x=np.arange(W,dtype=np.float32)
    def terre(f,cols,n,lo,an,s,h=260,j=.05):
        m=np.zeros((H,W),np.float32); m=sol(f); k=np.clip((Y-f[None,:])/h,0,1); g=mix(np.broadcast_to(C(cols[0]),(H,W,3)),C(cols[1]),k); g=mix(g,g*np.array([.70,.80,.92],np.float32),pas(.48,.62,bruit(330,90,s,4))*.8)
        T.c=np.ascontiguousarray(mix(T.c,g,m).astype(np.float32)); y0=int(f.min()); T.champ(g,n,lo,.32,an,y0,min(H,y0+h+300),j,masque=(Y>f[None,:]+lo*.12)); return m
    terre(990-40*b1(W,300,3,3),('#7f94bd','#8ea6bd'),900,60,-3,1); 
    for i in range(70): px=r.random()*W; T.masse(px,1002-22*r.random(),20+16*r.random(),'#5f7fa3','#7f9fae','#cfc3b8',so,.5)
    f2=1050-50*np.sin(x/W*3+.3); terre(f2,('#8fae8c','#5f8a78'),1300,60,lambda x,y:-12+x*.025,2)
    for i in range(30): px=r.random()*W; T.masse(px,float(f2[int(px)])+8,24+20*r.random(),'#4a7470','#6f9a78','#dccf98',so,.6)
    f3=1130-105*np.exp(-((x-640)/330)**2)+30*np.sin(x/140); terre(f3,('#a8b970','#4c8060'),2600,62,lambda x,y:-14+(x-300)*.05+r.normal()*14,3,330); terre(f3+12,('#b9c476','#4f8562'),3600,30,lambda x,y:-72+r.normal()*24,4,330,.09)
    # l'arbre
    ax,ay=655,1050
    for i in range(60):
        t=i/60; y=ay+18-t*250; w=46*(1-.55*t)+26*max(0,.12-t)*8
        for e in (-.5,-.15,.2,.5): T.touche(ax+e*w*.8+18*t*np.sin(t*3),y,44,.32,88+r.normal()*6,melange('#c49a78','#40405a',e+.55).astype(np.float32),.95)
    for dx,dy in [(-120,-300),(110,-310),(-60,-360),(70,-390)]:
        for t in np.linspace(0,1,14): T.touche(ax+dx*t,ay-170+(dy+170)*t,36,.26,np.degrees(np.arctan2(dy+170,dx)),C('#4b465c'),.95)
    P=[]
    for i in range(54): a=r.random()*6.283; e=np.sqrt(r.random()); P.append((ax+10+np.cos(a)*e*205,ay-355+np.sin(a)*e*150-30*np.cos(a)))
    for px,py in sorted(P,key=lambda p:(p[0]-ax)*-.5+(p[1])*-1+120*r.random()): k=np.clip(((px-ax)*.75+(py-ay+355)*.65)/230+.45,0,1); T.masse(px,py,50+20*r.random(),melange('#3d6d62','#26485a',k),melange('#7ea562','#3f7163',k),melange('#f3e49a','#8fae72',k),so,1.,fort=1.25-.8*k)
    for i in range(130): T.touche(ax+110+r.normal()*120,ay+34+r.normal()*13,60,.24,4,melange('#3d6b5e','#53805f',r.random()).astype(np.float32),.7)
    # pré du premier plan, de plus en plus large et sombre ; fleurs en points
    f4=1235+45*np.sin(x/W*3.3+2.2); terre(f4,('#6d9a62','#1d4a50'),3000,80,lambda x,y:-76+r.normal()*20,5,300,.08); 
    for i in range(230):
        y=1110+r.random()**1.4*420; px=r.random()*W; q=(y-1050)/300
        if y<f3[int(px)]+30: continue
        m=np.zeros((H,W),np.float32); [cv2.ellipse(m,((float(px+r.normal()*4*q),float(y+r.normal()*3*q)),(3+5.5*q,2.4+4*q),float(r.random()*180)),1.,-1,cv2.LINE_AA) for _ in range(3)]; T.c=mix(T.c,melange(['#fff2df','#f7b9b4','#ffd98a'][i%3],'#5f7f96',min(.85,max(0,(q-.3)*1.1))),m*.85)
    T.c=mix(T.c,T.c*np.array([.34,.50,.66],np.float32),pas(1230,1580,Y)*.82)
    t=np.exp(-(((X-ax)/235)**4+((Y-ay+360)/190)**4)); ecris('gouache-colline',T.c,np.stack([np.clip(t+pas(1060,1130,Y)*(1-pas(1300,1500,Y))*.5,0,1),np.exp(-((X-250)/500)**2-((Y-600)/400)**2),1-pas(880,960,Y)],-1),.002,90)
if __name__=='__main__':
    for f in sys.argv[1:] or ['allee','colline']: globals()[f]()
