from outils import *
import sys
def sapin(m,n,x,y,h,l,r,k=9):
    """un sapin chargé de neige : des étages de branches qui tombent, la neige posée dessus"""
    cv2.line(m,(int(x),int(y+8)),(int(x),int(y-h*.95)),1.,max(2,int(l*.05)),cv2.LINE_AA)
    for i in range(k):
        t=(i+1)/k; bas=y-h*(1-t)*.93; ht=h/k*1.75; w=l*.5*(.10+.90*t**.9)
        for sg in (-1,1):
            q=w*(.82+.36*r.random()); d=ht*.16*(r.random()-.3); p=[(x,bas-ht),(x+sg*q*.42,bas-ht*.42),(x+sg*q,bas+d),(x+sg*q*.74,bas+d+ht*.10),(x+sg*q*.40,bas+d*.4-ht*.02),(x,bas+ht*.08)]
            cv2.fillPoly(m,[np.array(p,np.int32)],1.,cv2.LINE_AA); u=[(x,bas-ht),(x+sg*q*.42,bas-ht*.42),(x+sg*q,bas+d),(x+sg*q*.62,bas+d-ht*.10),(x+sg*q*.22,bas-ht*.38)]; cv2.fillPoly(n,[np.array(u,np.int32)],1.,cv2.LINE_AA)
def neige():
    r=graine(11)
    c=grad([(0,'#06202f'),(.22,'#0b3a4e'),(.42,'#1d6a7c'),(.56,'#4c9aa3'),(.62,'#5aa5ab')])
    c=c*(.82+.36*bruit(700,230,3,4)[...,None]); c=c+C('#6fc3c9')*(.22*np.exp(-((X-250)/330)**2-((Y-640)/260)**2))[...,None]
    # collines et forêts du fond : de simples présences
    for i,(y0,col,bl,hh) in enumerate([(880,'#3f8b97',26,150),(935,'#2b7181',20,210),(985,'#1c5868',14,270)]):
        f=y0-60*b1(W,420,20+i,2); m=np.zeros((H,W),np.float32); n=m.copy()
        for x in np.arange(-30,W+30,46-6*i): 
            xx=x+r.random()*34; d=abs(xx-470)/450
            sapin(m,n,xx,f[int(np.clip(xx,0,W-1))]+14,hh*(.35+.95*d)*(.7+.6*r.random()),hh*.42,r)
        m=np.maximum(m,sol(f)); k=C(col); co=mix(np.broadcast_to(k,(H,W,3)),k*1.22+.035,np.clip(n,0,1)*.6)
        co=mix(co,C('#5da8ae'),pas(y0-170,y0+40,Y)*.72); c=pose(c,co,m,bl)
    # brume derrière la maison
    b=bruit(420,120,31,4); c=mix(c,C('#7fbcbf'),.50*np.exp(-((Y-960-60*(b-.5))/85)**2)*(.5+.8*b))
    # le champ de neige
    f=1005-34*b1(W,520,5,2)+.00016*(np.arange(W)-450)**2*-1
    s=grad([(.53,'#69aab1'),(.60,'#3c8391'),(.72,'#1a5266'),(.86,'#0b2f42'),(1,'#061d2b')])
    on=bruit(520,90,8,3); s=s*(.84+.32*on[...,None]); 
    lx,ly=505,1040
    d2=((X-lx)/285)**2+((Y-ly-22)/88)**2; d3=((X-lx+25*np.sin(Y/30))/170)**2+((Y-ly-8)/30)**2
    s=s+C('#ff9a45')*(.42*np.exp(-d2)+.38*np.exp(-d3))[...,None]*(.75+.5*on[...,None])
    c=pose(c,s,sol(f),9)
    # le halo de la maison dans l'air
    c=c+C('#ffa552')*(.16*np.exp(-(((X-lx)/260)**2+((Y-985)/170)**2)))[...,None]
    # la maison : un long chalet, le toit épais de neige, une avancée ; à peine floue
    hc=np.zeros((H,W,3),np.float32); hm=np.zeros((H,W),np.float32)
    def met(pts,col,fl=0):
        nonlocal hc,hm
        m=poly(pts); m=gau(m,fl) if fl else m; col=C(col) if isinstance(col,str) else col; hc=mix(hc,col,m); hm=np.maximum(hm,m)
    met([(392,945),(648,945),(648,1040),(392,1036)],'#1f1a22')                                  # long mur
    met([(330,1034),(330,948),(388,884),(446,948),(446,1040)],'#2a1f24')                         # pignon
    met([(566,826),(592,826),(592,900),(566,900)],'#1d2f3a',2); met([(562,818),(596,818),(596,832),(562,832)],'#9cc4c8',3)
    def rond(p,e,col):
        nonlocal hc,hm
        m=np.zeros((H,W),np.float32); cv2.polylines(m,[np.array(p,np.int32)],False,1.,e,cv2.LINE_AA); m=gau(m,3); hc=mix(hc,col,np.clip(m*1.1,0,1)); hm=np.maximum(hm,m)
    toit=grad([(.475,'#a9d2d6'),(.528,'#4f8e9b')])*(.90+.2*bruit(120,40,91,3)[...,None])
    m=gau(poly([(388,866),(610,862),(676,952),(452,958)]),4); hc=mix(hc,toit,m); hm=np.maximum(hm,m)
    rond([(314,962),(388,878),(462,962)],30,toit*1.02); rond([(452,962),(676,958)],20,grad([(.522,'#7db0b8'),(.538,'#d8a878')]))
    vit=np.zeros((H,W),np.float32)
    for q in [(360,966,56,46),(484,980,38,36),(546,980,38,36),(606,980,26,36)]: vit=np.maximum(vit,poly([(q[0],q[1]),(q[0]+q[2],q[1]),(q[0]+q[2],q[1]+q[3]),(q[0],q[1]+q[3])]))
    croix=np.ones((H,W),np.float32)
    for x in (388,503,565): croix[960:1030,x-1:x+2]=.45
    croix[987:990,355:640]=.55
    hc=hc+C('#ff8a3c')*(gau(vit,16)*.62*hm)[...,None]; hc=mix(hc,C('#ffd58c')*1.12,vit*croix)
    m=np.zeros((H,W),np.float32); cv2.polylines(m,[np.array([(318,1046),(420,1050),(540,1048),(664,1050)],np.int32)],False,1.,26,cv2.LINE_AA); m=gau(m,12)*(.55+.6*bruit(60,40,14,3)); hc=mix(hc,mix(C('#7fb0b6'),C('#f0a964'),.55),np.clip(m,0,1)); hm=np.maximum(hm,np.clip(m,0,1))
    c=pose(c,hc,hm,3.0)
    c=c+C('#ff9a4a')*(gau(vit,30)*.50+gau(vit,80)*.75)[...,None]
    # fumée : très floue, juste une présence
    fu=np.zeros((H,W),np.float32)
    for i in range(90):
        t=i/90; cv2.circle(fu,(int(580+70*t+26*np.sin(t*6)),int(815-350*t)),int(9+46*t),float(1-t),-1)
    fu=gau(fu,16)*(.4+.9*bruit(90,120,77,4)); c=mix(c,C('#a5cfd0'),fu*.34)
    # premier rang d'arbres, de chaque côté : flou d'objectif
    for i,(xs,y,h,l,bl,a,bb) in enumerate([([170,765,75,850],1086,400,170,9,'#0d3d50','#5f9fa9'),([22,892],1300,900,300,17,'#041a28','#2a6272')]):
        m=np.zeros((H,W),np.float32); n=m.copy()
        for x in xs: sapin(m,n,x,y+r.random()*20,h*(.85+.3*r.random()),l*1.25,r,8-i)
        lu=np.exp(-((X-lx)/330)**2-((Y-1000)/190)**2)
        co=np.broadcast_to(C(a),(H,W,3)); co=mix(co,C(bb),np.clip(n,0,1)*.62); co=co+C('#ff9c50')*((lu*.40*np.clip(n,0,1)+lu*.05)*(1-.7*i))[...,None]
        co=mix(co,C('#357685'),pas(y-150,y+10,Y)*(.60-.45*i)); c=pose(c,co,np.clip(m,0,1),bl)
    # talus de neige tout proche, complètement flou
    f=1225+90*np.sin(np.arange(W)/W*3.1+.4)*-1+60*b1(W,600,3,1); s=grad([(.62,'#3a7f90'),(.70,'#1a4f64'),(.85,'#0a2b3d'),(1,'#051824')]); s=s+C('#ff9a50')*(.13*np.exp(-((X-560)/260)**2-((Y-1190)/60)**2))[...,None]
    c=pose(c,s,sol(f),30)
    # points de lumière hors foyer, tout devant
    p=np.zeros((H,W,3),np.float32); 
    for i in range(9):
        x,y,R=r.random()*W,1010+r.random()*430,12+20*r.random()
        if abs(x-450)<190 and y<1090: continue
        m=np.zeros((H,W),np.float32); cv2.circle(m,(int(x),int(y)),int(R),1.,-1,cv2.LINE_AA); m=gau(m,2.2); e=np.clip(m-gau(m,R*.35),0,1); p+=((m*.55+e*.6)[...,None]*C('#ffb067' if r.random()<.6 else '#8fd0d2')*(.10+.16*r.random()))
    c=1-(1-np.clip(c,0,1))*(1-np.clip(p,0,1))
    fx=np.stack([np.exp(-((Y-1000)/130)**2),np.clip(gau(vit,50)*2.2+np.exp(-d2)*.6,0,1),np.zeros((H,W))],-1)
    ecris('flou-neige',c,fx)
def feuilles(m,x,y,R,n,t,r):
    for i in range(n):
        a=r.random()*6.28; d=R*np.sqrt(r.random()); cv2.ellipse(m,((float(x+np.cos(a)*d),float(y+np.sin(a)*d*.75)),(t*(1+r.random()),t*.6),float(r.random()*180)),1.,-1,cv2.LINE_AA)
def foret():
    r=graine(23); L=(480,800)
    d=np.hypot((X-L[0])/1.0,(Y-L[1])/1.65)
    c=grad([(0,'#f3e7a0'),(.16,'#c9c765'),(.34,'#5f8a3e'),(.62,'#1a4836'),(1,'#081f22')],d/900)
    # trouées de ciel dans le feuillage : les ronds de lumière du fond
    p=np.zeros((H,W,3),np.float32)
    for i in range(520):
        a=r.random()*6.28; q=90+r.random()**.8*640; x,y=L[0]+np.cos(a)*q,L[1]-140+np.sin(a)*q*1.5
        if y>1000: continue
        k=np.exp(-q/330); cv2.circle(p,(int(x),int(y)),int(3+5*r.random()),tuple(float(v) for v in lin(C('#fff0a8') if r.random()<.6 else C('#cfe07a'))*(10*k*r.random()**2+.4)),-1,cv2.LINE_AA)
    c=srgb(lin(c)*.92+objectif(p,30)*1.0)
    # troncs, du plus loin (pâles, mangés de lumière) au plus proche
    for i,(n,l,bl,col,am) in enumerate([(15,20,17,'#66803f',.6),(9,36,13,'#2c4a2c',.8),(4,78,9,'#10251f',1.)]):
        m=np.zeros((H,W),np.float32); bas=[1010,1060,1140][i]
        xs=np.linspace(-20,W+20,n)+r.normal(size=n)*22 if i<2 else np.array([105,262,742,860])
        for x in xs:
            if i==1 and abs(x-L[0])<95: continue
            w=l*(.7+.6*r.random()); e=(r.random()-.5)*70; m=np.maximum(m,poly([(x-w*.40+e,-10),(x+w*.40+e,-10),(x+w*.5,bas-120),(x+w*.95,bas+30),(x-w*.95,bas+30),(x-w*.5,bas-120)]))
        k=np.exp(-d/330); co=mix(np.broadcast_to(C(col),(H,W,3)),C('#e9dc85'),k*(.62-.21*i)); dd=np.where(X<L[0],-14,14).astype(np.float32); g=cv2.remap(gau(m,6),X-dd,Y,cv2.INTER_LINEAR); bord=np.clip(m-g,0,1)*bruit(40,160,88+i,3)*1.5; co=co+C('#fbe58c')*(bord*k*.75)[...,None]
        c=pose(c,co,m*am,bl)
        b=bruit(380,130,40+i,4); c=mix(c,mix(C('#4f7d48'),C('#f2e394'),np.exp(-d/300)),(.52-.10*i)*np.exp(-((Y-1000-20*i-90*(b-.5))/(95-15*i))**2)*(.45+.9*b))
    # le sol : une clairière de mousse, la lumière posée par plaques
    f=1035-26*b1(W,300,9,3)-.00030*(np.arange(W)-480)**2
    s=grad([(.55,'#8fa84c'),(.61,'#48742f'),(.70,'#1c4a30'),(.84,'#0b2a26'),(1,'#061a1c')]); t=bruit(200,44,51,4); lu=pas(.50,.74,t)*np.exp(-((X-480)/250)**2-((Y-1090)/110)**2)
    s=s*(.72+.56*bruit(90,34,52,4)[...,None]); s=s+C('#f4e277')*(lu*.8)[...,None]; c=pose(c,s,sol(f),10)
    # buissons du second plan
    for y0,bl,col,hi,n in [(1075,13,'#2f6035','#c7cf62',34),(1165,19,'#14392e','#7f9a45',26)]:
        m=np.zeros((H,W),np.float32); 
        for i in range(n):
            x=r.random()*W; k=min(1,abs(x-480)/330); feuilles(m,x,y0-90*k*k+20*r.random(),40+80*k,130,13,r)
        t=bruit(60,50,60+n,3); co=mix(np.broadcast_to(C(col),(H,W,3)),C(hi),pas(.5,.8,t)*np.exp(-d/370)*.9); c=pose(c,co,np.clip(m,0,1),bl)
    # voûte : feuillage hors foyer
    for bl,col,q,s0 in [(15,'#1f4529',.98,1),(28,'#071f20',1.17,2)]:
        m=np.zeros((H,W),np.float32)
        for i in range(330):
            x,y=r.random()*W,r.random()*1000
            if np.hypot((x-470)/470,(y-760)/690)>q*(.93+.16*r.random()): feuilles(m,x,y,52,36,17+9*s0,r)
        t=bruit(70,60,70+s0,3); co=mix(np.broadcast_to(C(col),(H,W,3)),C('#a9b651'),pas(.55,.85,t)*np.exp(-d/420)*.8); c=pose(c,co,np.clip(m,0,1),bl)
    # fougères et feuilles tout contre l'objectif
    m=np.zeros((H,W),np.float32)
    for x,y,a,l in [(-20,1330,-.9,420),(60,1400,-1.3,380),(930,1300,-2.2,440),(840,1420,-1.8,380),(300,1480,-1.7,250),(620,1500,-1.35,260)]:
        for i in range(26):
            t=i/26; an=a+t*.75*(1 if np.cos(a)>0 else -1); px=x+np.cos(an)*l*t; py=y+np.sin(an)*l*t
            for sg in (-1,1): cv2.ellipse(m,((float(px+np.cos(an+sg*1.1)*l*.13*(1-t)),float(py+np.sin(an+sg*1.1)*l*.13*(1-t))),(l*.30*(1-t)+6,17),float(np.degrees(an+sg*1.1))),1.,-1,cv2.LINE_AA)
    c=pose(c,grad([(.58,'#1f4d2c'),(.72,'#07201e'),(1,'#051517')]),np.clip(m,0,1)*.96,22)
    c=mix(c,C('#04161a'),pas(1330,1800,Y)*.6)
    c=np.clip(c+C('#ffe88a')*(.12*np.exp(-d/260))[...,None],0,1); c=mix(c,c**1.35*np.array([.62,.86,.84],np.float32),pas(200,620,d)); c=mix(c,c*np.array([1.06,.98,.80],np.float32),np.exp(-d/300))
    fx=np.stack([np.exp(-((Y-1010)/130)**2),np.exp(-d/330),np.zeros((H,W))],-1); ecris('flou-foret',c,fx)
if __name__=='__main__':
    for f in sys.argv[1:] or ['neige','foret']: globals()[f]()
