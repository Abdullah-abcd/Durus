"""Quatre lieux, une seule manière : python3 lieux4.py [foret neige allee lac] [graine]"""
import sys
from moteur4 import *
x_=np.arange(W,dtype=np.float32)
def pres(x,y,r,e=1.25): return np.exp(-np.hypot(X-x,(Y-y)/e)/r).astype(np.float32)
def foret(g=23):
    r=graine(g); lx,ly=470,770; k=pres(lx,ly,300,1.5); d=np.hypot(X-lx,(Y-ly)/1.7)
    c=grad([(0,'#fff6c0'),(.14,'#efe08a'),(.32,'#a9b85a'),(.55,'#4d7d4a'),(.8,'#1c4a40'),(1,'#0c2a2c')],d/820); c=c*(.90+.2*bruit(300,300,4,3)[...,None]); air=c.copy()
    F=['#06191b','#0e3029','#1f5236','#5a8a3c','#b9c451','#f6eb94']; B=['#0a1517','#1a2723','#3b4430','#8a8550','#e2d48a']
    # fond : troncs et sapins dans la lumière
    p=Plan()
    for i in range(13):
        x=-20+i*78+r.normal()*20
        if i%3==1: sapin(p,x,1040,520+260*r.random(),170,r,0,tq=2.2)
        else: tronc(p,x,1040,1100,16+12*r.random(),r,0,racines=False)
    for i in range(46):
        x=W*r.random(); y=-20+(230+430*abs(x-lx)/450)*r.random(); R_=50+50*r.random(); touffe(p,x,y,R_*1.4,R_*.7,r,(lx-x)/450,.8,11,.7,.1,.6,.3,.4)
    c=fonds(c,p,F,B,'#fff0a8',air,.74-.16*(1-k),2.2); c=brume(c,'#f0e596',985,120,.60,g+1)
    p=Plan()
    for x,w in [(40,34),(165,42),(292,30),(655,32),(760,46),(880,36)]: tronc(p,x+r.normal()*8,1065,1120,w,r,1 if x<lx else -1,racines=False)
    for x,h,w in [(215,430,190),(722,500,210),(20,560,230),(905,470,220)]: sapin(p,x,1075,h,w,r,1 if x<lx else -1,A=.6)
    c=fonds(c,p,F,B,'#fff0a0',air,.50,1.1,.7+.8*k); c=rayons(c,lx-40,330,'#fff0a0',.34,g,.45,2.7,760,30); c=brume(c,'#d9d884',1030,90,.55,g+2)
    # le sol
    f=1052-30*b1(W,330,g,3)-.00022*(x_-lx)**2; t=bruit(220,40,g+5,4); po=np.exp(-((X-lx-20*np.sin(Y/60))/(150+.55*np.clip(Y-1050,0,999)))**2-((Y-1105)/115)**2); Lg=np.clip(.10+.10*bruit(60,22,g+6,3)+.80*po*pas(.34,.62,t)+.42*pas(.56,.70,t)*np.exp(-((X-lx)/330)**2-((Y-1260)/150)**2),0,1)
    s=rampe(Lg,F); s=mix(s,air,.35*np.exp(-np.clip(Y-1040,0,999)/60)); c=mix(c,s,gau(sol(f),1.2))
    val=lambda x,y: Lg[int(np.clip(y,0,H-1)),int(np.clip(x,0,W-1))]
    p=Plan()
    herbes(p,f+4,0,W,2600,26,r,lambda x,y:.10+.75*val(x,y),130,.5); 
    # plan net : les beaux arbres
    q=Plan()
    feuillu(q,205,1120,820,430,r,1,8,.72,.55,-.03); feuillu(q,735,1128,900,440,r,-1,8,.72,.55,.03)
    c=fonds(c,q,F,B,'#fff0a0',air,.12,0,.35+1.25*k); c=fonds(c,p,F,B,'#ffee9a',air,.05+.45*np.exp(-np.clip(Y-1040,0,999)/28)); c=brume(c,'#dfdc86',1046,38,.42,g+3)
    p=Plan()
    for x,y,w in [(118,1140,120),(245,1160,80),(700,1165,110),(815,1150,130),(610,1122,50)]: rocher(p,x,y,w,w*.42,r,1 if x<lx else -1,1.,.8)
    for x,y in [(60,1150),(300,1140),(655,1150),(860,1160),(180,1175),(770,1185)]:
        for a in np.linspace(-2.5,-.6,6): fougere(p,x,y,a+.1*r.normal(),(75+50*r.random()),r,.30+.25*r.random(),.4)
    herbes(p,f+90,0,W,2600,38,r,lambda x,y:.07+.75*val(x,y),330,.4)
    c=fonds(c,p,F,['#0a1a1a','#1d322b','#44543a','#8f9554','#e4dc92'],'#ffee9a',air,.04,0,.75+.6*k)
    c=rayons(c,lx-40,250,'#ffe98a',.30,g+9,.7,2.45,1000,24)
    c=halo(c,lx,ly,200,330,'#ffe27a',.30)
    # tout près : deux grands troncs, la voûte de feuilles
    p=Plan(); tronc(p,24,1330,1500,150,r,1,0,1.3,racines=False); tronc(p,884,1300,1500,125,r,-1,0,1.3,racines=False)
    for a,b,h in [(0,1335,1),(900,1310,1)]:
        for u in range(15): fougere(p,a+r.normal()*85,b+20*r.random(),-1.57+r.normal()*.6,120+80*r.random(),r,.22+.2*r.random(),.3)
    c=fonds(c,p,F,['#050f12','#10201f','#27352b','#6d7446','#d9cf88'],'#f7e68e',air,.02,0,.55+1.*pres(lx,900,330,1.6))
    p=Plan(); 
    for i in range(64):
        x=W*r.random(); e=abs(x-lx)/450; y=-20+(110+330*e**1.7)*r.random()**.8; R_=50+42*r.random(); touffe(p,x,y,R_*1.3,R_*.72,r,(lx-x)/450,.9,10,.9,.05,.62*(.45+.6*r.random()),.35,.3)
    c=fonds(c,p,F,B,'#f7ea94',air,.03,.9,.35+1.25*pres(lx,480,280,1.2))
    c=eclats(c,r,lx,470,190,250,60,'#ffeb8c'); c=halo(c,lx,ly-30,150,300,'#ffd964',.34)
    # premier plan, un peu hors foyer
    p=Plan()
    for x,y in [(-10,1560),(150,1640),(900,1540),(760,1660),(60,1720),(840,1730)]:
        for u in range(9): fougere(p,x+r.normal()*40,y,-1.57+r.normal()*.7,170+130*r.random(),r,.16+.2*r.random(),.1)
    c=mix(c,C('#04141a'),.60*pas(1300,1760,Y)); c=fonds(c,p,['#03100f','#06211f','#0f3a30','#2b6440'],B,'#9ab85a',air,.0,3.2)
    c=halo(c,lx,ly+60,230,330,'#ffdf74',.22); c=fini(c,.42,.66,'#1c3f48',.55,lx,820)
    sors('foret',c,np.stack([np.exp(-((Y-1030)/110)**2),k,pas(500,150,Y)*.8],-1))
def eclats(c,r,x,y,rx,ry,n,co):
    """le ciel qui perce entre les feuilles, par petits groupes"""
    p=Plan(); m=n//5; X_,Y_=[np.repeat(v,5)+r.normal(size=m*5)*13 for v in (x+rx*r.normal(size=m)*.55,y+ry*r.normal(size=m)*.6)]; a=r.random(m*5)*6.28; l=4+8*r.random(m*5)**2; A=np.stack([X_,Y_],1); p.touches(A,A+np.stack([np.cos(a),np.sin(a)],1)*l[:,None],l*.62,1.); a=gau(p.lis()[3],.7); return 1-(1-np.clip(c,0,1))*(1-np.clip(C(co)*(a*.62+gau(a,8)*1.3+gau(a,30)*1.5)[...,None],0,1))
def maison(c,r):
    """la maison (celle qui a plu), plus nette"""
    hc=np.zeros((H,W,3),np.float32); hm=np.zeros((H,W),np.float32)
    def met(pts,col,fl=0):
        nonlocal hc,hm
        m=poly(pts); m=gau(m,fl); col=C(col) if isinstance(col,str) else col; hc=mix(hc,col,m); hm=np.maximum(hm,m)
    met([(392,945),(648,945),(648,1044),(392,1040)],'#1f1a22'); met([(330,1038),(330,948),(388,884),(446,948),(446,1044)],'#2b1f24')
    pl=np.zeros((H,W),np.float32)
    for y in range(900,1044,11): pl[y:y+2,330:648]=1
    hc=hc*(1-.35*(pl*hm)[...,None])
    met([(566,816),(594,816),(594,900),(566,900)],'#1d2f3a',.7); met([(588,816),(594,816),(594,900),(588,900)],'#35505c',.7); met([(560,806),(600,806),(601,820),(559,820)],'#b4d8da',2)
    def rond(p,e,col,f=1.1):
        nonlocal hc,hm
        m=np.zeros((H*2,W*2),np.uint8); cv2.polylines(m,[np.array(p,np.int32)*2],False,255,e*2,cv2.LINE_AA); m=gau(cv2.resize(m,(W,H),interpolation=cv2.INTER_AREA).astype(np.float32)/255,f); hc=mix(hc,col,m); hm=np.maximum(hm,m)
    toit=grad([(.475,'#c4e4e4'),(.500,'#8fc0c8'),(.530,'#4f8e9b')])*(.93+.14*bruit(120,30,91,3)[...,None])
    m=gau(poly([(388,866),(610,862),(676,952),(452,958)]),1.6); hc=mix(hc,toit,m); hm=np.maximum(hm,m)
    rond([(450,966),(678,964)],8,C('#0f1c26')); rond([(312,966),(388,880),(464,966)],27,toit*1.04); rond([(330,972),(388,906),(446,972)],4,C('#141a22')); rond([(452,957),(676,953)],17,grad([(.522,'#9ccad0'),(.536,'#e0b080')]))
    vit=np.zeros((H,W),np.float32); Q=[(360,968,56,46),(484,982,38,36),(546,982,38,36),(606,982,26,36)]
    for q in Q: met([(q[0]-4,q[1]-4),(q[0]+q[2]+4,q[1]-4),(q[0]+q[2]+4,q[1]+q[3]+5),(q[0]-4,q[1]+q[3]+5)],'#4a2c22',.5); vit=np.maximum(vit,poly([(q[0],q[1]),(q[0]+q[2],q[1]),(q[0]+q[2],q[1]+q[3]),(q[0],q[1]+q[3])]))
    croix=np.ones((H,W),np.float32)
    for x in (388,503,565): croix[960:1030,x-1:x+2]=.30
    croix[989:992,355:640]=.40
    hc=hc+C('#ff8a3c')*(gau(vit,13)*.60*hm)[...,None]; v=mix(C('#ffb04a'),C('#fff0b8'),np.exp(-((Y-1002)/20)**2)); hc=mix(hc,v*1.05,vit*croix)
    for q in Q: rond([(q[0]-3,q[1]+q[3]+5),(q[0]+q[2]+3,q[1]+q[3]+5)],6,C('#f2c48c'),.7)
    c=mix(c,hc,hm); return c,vit,hm
def neige(g=11):
    r=graine(g); lx,ly=470,1000
    c=grad([(0,'#041724'),(.18,'#07283a'),(.36,'#0f4f64'),(.50,'#2f8796'),(.57,'#6cb8bb')]); b=bruit(620,170,g,4); c=c*(.80+.40*b[...,None]); c=halo(c,430,800,300,260,'#5fc6cc',.30)
    # voie d'étoiles
    et=np.zeros((H*2,W*2,3),np.uint8)
    for i in range(330):
        x,y=r.random()*W,(r.random()**1.3)*760; e=r.random(); q=int(110+145*e*e); cv2.circle(et,(int(x*32),int(y*32)),int((.55+1.3*e**6)*32),(q,q,q),-1,cv2.LINE_AA,4)
    et=cv2.resize(et,(W,H),interpolation=cv2.INTER_AREA).astype(np.float32)/255; c=c+(et+gau(et,3)*.9)*(pas(800,350,Y)*(.45+.8*b))[...,None]*C('#dff4ff'); air=c.copy()
    F=['#03131f','#0a2a3b','#17465a','#2f7183']; N=['#0d3244','#1f566b','#4b8fa0','#8cc6cd','#dbf2f0']
    for y0,n,h,lo,fl in [(955,17,250,.72,2.2),(990,12,360,.48,1.2),(1015,9,440,.27,.5)]:
        p=Plan()
        for x in np.linspace(-20,W+20,n)+r.normal(size=n)*18:
            e=min(1,abs(x-470)/440); hh=h*(.38+.85*e**1.2)*(.8+.35*r.random()); sapin(p,x,y0+18*e,hh,hh*.36,r,1 if x<470 else -1,neige=.55,tq=1.7)
        c=fonds(c,p,F,N,'#7fd0d4',air,lo,fl); c=brume(c,'#8fd0d0',y0+5,60,.45,g+n)
    f=1030-24*b1(W,420,3,2)
    def champ(f,c,a,s,flou=1.):
        t=bruit(520,120,s,3); L=.62*np.exp(-(Y-f[None])/a)+.20*(t-.5)+.16; z=rampe(np.clip(L,0,1),['#052033','#0c3c54','#2a7186','#6fb4bd','#c3e6e6']); return mix(c,z,gau(sol(f),flou)),t
    c,t=champ(f,c,170,51)
    m=np.exp(-((X-470)/330)**2-((Y-1068)/58)**2)*pas(1025,1062,Y); c,vit,hm=maison(c,r)
    # neige au pied, lumière des fenêtres au sol
    cg=np.zeros((H,W),np.float32); cv2.polylines(cg,[np.array([(300,1062),(352,1050),(420,1056),(540,1052),(664,1056),(712,1064)],np.int32)],False,1.,22,cv2.LINE_AA); cg=gau(cg,4); c=mix(c,mix(C('#8fc3c8'),C('#f3b878'),np.exp(-((X-480)/170)**2)*.75),np.clip(cg,0,1)*pas(1036,1050,Y+6*bruit(40,40,8,2)))
    fl=np.zeros((H,W),np.float32)
    for x,w in [(388,30),(503,20),(565,20),(619,14)]: fl=np.maximum(fl,poly([(x-w,1062),(x+w,1062),(x+w*2.6+(x-480)*.35,1175),(x-w*2.6+(x-480)*.35,1175)]))
    c=c+C('#ff9d4e')*((m*.34+gau(fl,7)*.42*pas(1190,1062,Y))*(.65+.6*t))[...,None]; c=c+C('#ff9444')*(gau(vit,22)*.42+gau(vit,75)*.60)[...,None]
    # fumée, en volutes
    fu=np.zeros((H,W),np.float32); li=fu.copy()
    for i in range(170):
        q=i/170; x=580+95*q**1.3+30*np.sin(q*7.5)*q**.5; y=800-430*q; e=6+44*q**1.1; cv2.circle(fu,(int(x),int(y)),int(e),float((1-q)**.8),-1); cv2.circle(li,(int(x-e*.35),int(y)),int(e*.6),float((1-q)**.8),-1)
    n=bruit(70,90,77,4); c=mix(c,C('#2c6b7e'),gau(fu,5)*(.35+.6*n)*.9); c=mix(c,C('#a9dadb'),gau(li,7)*(.2+.9*n)*.7)
    # sapins nets autour de la maison
    lu=np.exp(-((X-lx)/300)**2-((Y-1000)/210)**2)
    for xs,y,h,w,lo in [([205,742],1092,430,190,.10),([92,838],1130,640,250,.05),([-5,905],1215,1130,340,.0)]:
        p=Plan()
        for x in xs: sapin(p,x+r.normal()*6,y+12*r.random(),h*(.92+.16*r.random()),w,r,1 if x<470 else -1,neige=.60,Rm=.3,tq=1.05,A=.55)
        c0=c; c=fonds(c,p,F,N,'#9fe0e0',air,lo+.22*pas(y-160,y+20,Y),0,np.full((H,W),.82 if lo else .56,np.float32)); mm=p.lis(); c=c+C('#ff9a50')*(lu*mm[3]*mm[0][...,0]*.62)[...,None]
        # congère au pied
        for x in xs: e=np.exp(-((X-x)/(w*.62))**2); z=pas(0,14,Y-(y+34-26*e+8*bruit(90,30,int(x)%99+3,2)))*pas(w*.72,w*.50,abs(X-x))*pas(y+120,y+50,Y); c=mix(c,rampe(np.clip(.52-(Y-y)/190+.12*(t-.5),0,1),N[:4]+['#a8d6da']),z*.85)
    # devant : la pente bleue, les herbes sèches
    f=1235-85*np.sin(x_/W*2.6+.5)+50*b1(W,500,3,2); c,_=champ(f,c,105,57,2.); c=c+C('#ff9a50')*(.10*np.exp(-((X-500)/230)**2-((Y-1200)/55)**2))[...,None]
    # des pas jusqu'à la porte
    e=np.zeros((H*2,W*2),np.uint8)
    for i in range(24):
        q=(i/23)**.8; y=1640-435*q; x=330+190*q+46*np.sin(q*3.6)+(-1)**i*(15-10*q); z=1-.68*q; cv2.ellipse(e,(int(x*32),int(y*32)),(int(8*z*32),int(5.2*z*32)),-14,0,360,255,-1,cv2.LINE_AA,4)
    e=gau(cv2.resize(e,(W,H),interpolation=cv2.INTER_AREA).astype(np.float32)/255,1.1); c=mix(c,c*np.array([.50,.60,.70],np.float32),e*.85); c=c+C('#4fa0b0')*(np.clip(np.roll(e,4,0)-e,0,1)*.20)[...,None]
    c=mix(c,C('#04182a'),.62*pas(1230,1700,Y)); c=fini(c,.34,.66,'#12344e',.5,470,900)
    sors('neige',c,np.stack([np.exp(-((Y-1010)/110)**2)*(1-hm*.8),np.clip(gau(vit,50)*2.2+np.exp(-((X-lx)/210)**2-((Y-1060)/90)**2)*.5,0,1),np.zeros((H,W))],-1))
def allee(g=5):
    r=graine(g); lx,ly=455,850; k=pres(lx,ly,300,1.5); d=np.hypot(X-lx,(Y-ly)/1.6)
    c=grad([(0,'#fff3cf'),(.12,'#ffdc98'),(.30,'#eda565'),(.52,'#a8705a'),(.78,'#4f4a5c'),(1,'#22304a')],d/860); c=c*(.90+.2*bruit(300,260,g,3)[...,None]); air=c.copy()
    F=['#0d1a2e','#1c303c','#47502f','#a3792a','#ee9f3a','#ffe08c']; B=['#0e1522','#241f2c','#4f3a38','#a4724c','#ffd394']; feu='#ffd488'
    # le sol et le chemin (perspective)
    ho=985; u=np.clip((Y-ho)/(H-ho),0,1); ax=lx+70*np.sin(u*2.6)*u**.5-20*u; la=14+440*u**1.02; e=(X-ax)/la; t=bruit(210,34,g+3,4)
    ba=np.sin(np.log(np.maximum(Y-ho,1)+26)*11.)*.5+.5; band=pas(.35,.70,.55*ba+.55*t)*np.exp(-u*2.6)
    che=mix(rampe(np.clip(.34+.62*band-.40*u+.12*(bruit(26,9,g+4,3)-.5),0,1),['#141b2c','#3b3240','#80594f','#d99c62','#ffe6a8']),C('#fff0c0'),np.exp(-(Y-ho)/45)*.7*(Y>ho-2))
    Lg=np.clip(.10+.12*bruit(70,22,g+6,3)+.62*band*np.exp(-np.clip(abs(e)-1,0,9)/1.3),0,1); s=rampe(Lg,F); s=mix(s,air,.65*np.exp(-np.clip(Y-ho,0,999)/40)); s=mix(s,che,pas(1.06,.94,abs(e)+.12*(bruit(40,14,g+7,3)-.5)))
    f=ho+6-10*b1(W,300,g,2)-.00006*(x_-lx)**2; c=brume(c,'#ffe2a4',ho-20,110,.6,g+1)
    val=lambda x,y: Lg[int(np.clip(y,0,H-1)),int(np.clip(x,0,W-1))]
    # fond
    p=Plan()
    for i in range(11):
        x=-10+i*92+r.normal()*18
        if abs(x-lx)>60: feuillu(p,x,ho+8,330+260*abs(x-lx)/450+90*r.random(),240,r,1 if x<lx else -1,9,.6,.3,n=12)
    c=fonds(c,p,F,B,feu,air,.72,2.,.8+.6*k); c=mix(c,s,gau(sol(f),1.4)); c=brume(c,'#ffdf9e',ho-8,55,.65,g+2)
    # les rangées, du plus loin au plus près
    for i,z in enumerate([.075,.13,.22,.36]):
        y=ho+(H-ho)*z; xc=float(ax[int(y),0]); w=14+440*z; ec=w+34+170*z; h=[400,560,800,1230][i]; p=Plan()
        for sg in (-1,1): feuillu(p,xc+sg*ec*(1+.12*r.random()),y+10*r.normal(),h*(.92+.16*r.random()),h*.60,r,-sg,7+1.6*i,.74,.6,-sg*.05,.62,24 if i>1 else 18,h*.05)
        lo=[.50,.32,.15,.03][i]; c=fonds(c,p,F,B,feu,air,lo,[1.,.4,0,0][i],.36+1.35*pres(lx,ly-60,330,1.6))
        p=Plan(); y1=ho+(H-ho)*([.13,.22,.36,.6][i]); zz=lambda yy:(yy-ho)/(H-ho)
        n=[900,1200,1300,1300][i]; ff=np.full(W,y-6,np.float32)
        for sg in (-1,1):
            yy=y-4+(y1-y)*np.sort(r.random(n)); xx=ax[np.clip(yy,0,H-1).astype(int),0]+sg*(14+440*zz(yy))*(.93+2.4*r.random(n)**1.4); gg=(9+120*zz(yy))*(.5+.8*r.random(n)); a=-1.57+.45*r.normal(size=n)-sg*.12; v=np.array([val(q,b) for q,b in zip(xx,yy)])*(.7+.8*r.random(n))+.05; A=np.stack([xx,yy],1); p.touches(A,A+np.stack([np.cos(a),np.sin(a)],1)*gg[:,None],np.maximum(1.3,gg*.085),v,.5*(r.random(n)<.35)*np.clip(v*1.5,0,1),0,.3,.15*r.normal(size=n))
        c=fonds(c,p,F,B,feu,air,lo*.7,0); c=brume(c,'#ffd590',y-12,40+30*i,.42-.10*i,g+20+i)
        if i==1: c=rayons(c,lx+60,420,'#ffd488',.36,g,.5,2.7,820,28)
    c=rayons(c,lx+60,430,'#ffcf7c',.34,g+3,.6,2.5,900,24); c=halo(c,lx,ly,230,260,'#ffc566',.42)
    # la voûte, tout près
    p=Plan()
    for i in range(62):
        x=W*r.random(); e=abs(x-lx)/450; y=-25+(40+330*e**2)*r.random()**.8; R_=48+44*r.random(); touffe(p,x,y,R_*1.3,R_*.72,r,(lx-x)/450,.9,12,.9,.05,.62*(.45+.6*r.random()),.35,.3)
    c=fonds(c,p,F,B,feu,air,.03,1.1,.40+1.2*pres(lx,470,300,1.2))
    # rameaux qui pendent sous la voûte
    p=Plan()
    for i in range(15):
        x=(-10+210*r.random()) if i%2 else (700+210*r.random()); e=abs(x-lx)/450; y=690+90*e*r.random(); 
        for q in range(5): touffe(p,x+r.normal()*30,y+q*(16+8*e)*(.6+.8*r.random()),44-6*q,26-3*q,r,np.sign(lx-x)*.7,-.6,11,.8,.06,.6,.4,.3)
    c=fonds(c,p,F,B,feu,air,.05,.5,.36+1.3*pres(lx,ly-60,330,1.6))
    c=eclats(c,r,lx,560,210,220,70,'#ffcf78')
    c=mix(c,C('#0c1526'),.60*pas(1270,1720,Y)); p=Plan()
    for x0,x1 in ((-40,230),(690,940)): herbes(p,np.full(W,1500,np.float32)+90*np.cos((x_-450)/450*1.5),x0,x1,420,230,r,lambda x,y:.22,300,.12,.07)
    c=fonds(c,p,['#081220','#101f2c','#24363a','#5d5a3c'],B,feu,air,0,2.8)
    c=halo(c,lx,ly+40,220,300,'#ffd890',.24); c=fini(c,.40,.68,'#26345a',.5,lx,860)
    sors('allee',c,np.stack([np.exp(-((Y-1000)/100)**2),k,pas(560,150,Y)],-1))
def lac(g=31):
    r=graine(g); ho=1010; sx,sy=560,770
    c=grad([(0,'#171c48'),(.17,'#3a2f74'),(.33,'#85498d'),(.45,'#e0738a'),(.52,'#ffa985'),(.565,'#ffd9a0')]); c=halo(c,sx,sy,300,210,'#ffcf8a',.45)
    # nuages plats, éclairés par dessous
    for y,e,q,co,li in [(300,95,.50,'#4b3a84','#a5609c'),(520,75,.47,'#8a4c94','#f08c98'),(690,50,.45,'#c9688c','#ffc09a')]:
        b=bruit(330,62,g+y,5); m=pas(q,q+.30,b)*np.exp(-((Y-y)/e)**2); up=np.roll(m,-9,0); c=mix(c,C(co),m*.75); c=mix(c,C(li),np.clip(np.clip(m-up,0,1)*1.3+.45*m*pas(-e,e,Y-y),0,1))
    et=np.zeros((H*2,W*2,3),np.uint8)
    for i in range(130):
        x,y=r.random()*W,(r.random()**1.5)*480; e=r.random(); q=int(90+150*e*e); cv2.circle(et,(int(x*32),int(y*32)),int((.55+1.1*e**5)*32),(q,q,q),-1,cv2.LINE_AA,4)
    c=c+cv2.resize(et,(W,H),interpolation=cv2.INTER_AREA).astype(np.float32)/255*pas(500,150,Y)[...,None]; so=pas(63,61.5,np.hypot(X-sx,Y-sy)); c=mix(c,mix(C('#ffd7a0'),C('#fff6dc'),pas(sy+60,sy-50,Y)),so); c=c+C('#ffb87a')*(gau(so,34)*.5)[...,None]; air=gau(c,40)
    # montagnes : crêtes taillées, un versant éclairé
    def monts(c,y,a,s,o,cl,lo,n=5):
        q=np.random.default_rng(s); P=[(W*(j+.5+.5*(q.random()-.5))/n,.45+.55*q.random(),120+120*q.random()) for j in range(n)]; z=np.max([v*np.exp(-np.abs(x_-u)/w_*.9) for u,v,w_ in P],0); f=(y-a*(z+.10*(b1(W,70,s+3,3)-.5)+.035*(b1(W,18,s+1,2)-.5))).astype(np.float32); m=gau(sol(f),.7); j=np.argmax([v*np.exp(-np.abs(x_-u)/w_*.9) for u,v,w_ in P],0); px=np.array([q_[0] for q_ in P])[j]; dz=Y-f.min(); er=(b1(H,70,s+5,3)-.5)[:,None]*dz*.55+dz*.10; v=pas(-2,2,(X-px[None]-er)*np.where(px<sx,1,-1)[None])*pas(230,0,Y-f[None]); co=mix(C(o),C(cl),v*.75); return mix(c,mix(co,air,lo+(1-lo)*.8*pas(y-90,y+8,Y)),m)
    c=monts(c,ho,300,g+2,'#7b4a90','#ef98a2',.22); c=brume(c,'#ffc49a',950,60,.5,g+3); c=monts(c,ho+4,150,g+8,'#4d3a7c','#b9658f',.10,4)
    F=['#0e0c28','#1a1640','#2f2352','#5b3465','#b85f74','#ffbf90']; B=['#150f2c','#2b1d42','#5a3256','#c2665f','#ffc48c']; feu='#ffb27e'
    for y,n,h,lo,fl in [(ho+2,26,95,.52,1.2),(ho+6,16,190,.28,.5)]:
        p=Plan()
        for x in np.linspace(-20,W+20,n)+r.normal(size=n)*14:
            e=min(1,abs(x-sx)/420); sapin(p,x,y,h*(.35+1.0*e**1.3)*(.75+.5*r.random()),h*.42,r,1 if x<sx else -1,A=.22,Rm=.1,tq=1.6)
        c=fonds(c,p,F,B,feu,air,lo,fl); c=brume(c,'#ffb893',y-14,34,.42,g+n)
    # rives avec les grands pins
    def rive(p,cote,y,l):
        q=np.linspace(0,1,40); xs=(-30+l*q) if cote<0 else (W+30-l*q); top=y-34*(1-q)**.7-7*b1(40,8,int(y)+cote,2); p.polys([np.concatenate([np.stack([xs,top],1),np.stack([xs,np.full(40,y+16.)],1)[::-1]])],.10)
        ff=np.interp(x_,xs if cote<0 else xs[::-1],top if cote<0 else top[::-1]); herbes(p,ff+3,max(0,xs.min()),min(W-1,xs.max()),700,20,r,lambda x,y:.16+.35*np.exp(-abs(x-sx)/200),16,.5)
        for i in range(int(l/55)): x=xs[int(8+31*r.random())]; w=28+50*r.random(); rocher(p,x,y+10,w,w*.42,r,1 if cote<0 else -1)
    p=Plan(); rive(p,-1,ho+38,330); rive(p,1,ho+30,250)
    for x,y,h,w in [(205,ho+22,470,210),(828,ho+14,560,230),(735,ho+20,330,150)]: pin(p,x,y,h,w,r,1 if x<sx else -1,6,.52,.5,nu=.36)
    for x,h in [(262,150),(160,230),(775,190),(880,260)]: sapin(p,x,ho+22,h,h*.42,r,1 if x<sx else -1,A=.3,Rm=.15)
    c=fonds(c,p,F,B,feu,air,.10)
    p=Plan(); rive(p,-1,ho+74,215); pin(p,62,ho+46,860,330,r,1,7,.48,.45,nu=.34,penche=.03); pin(p,138,ho+58,610,230,r,1,6,.5,.5,nu=.4); sapin(p,-6,ho+60,420,210,r,1,A=.35,Rm=.2); rive(p,1,ho+64,120); pin(p,892,ho+40,760,280,r,-1,7,.48,.45,nu=.36,penche=-.02); c=fonds(c,p,F,B,feu,air,.03)
    # l'eau : le reflet, étiré et froissé par des rides
    pr=np.clip(Y-(ho+30),0,None); rid=bruit(150,9,g+40,3)-.5; am=1.5+.035*pr; sxm=X+rid*am*2.2; sym=(ho+30)-pr*1.03+rid*am*4.; re=cv2.remap(c.astype(np.float32),np.clip(sxm,0,W-1).astype(np.float32),np.clip(sym,0,H-1).astype(np.float32),cv2.INTER_LINEAR); re=cv2.GaussianBlur(re,(0,0),sigmaX=1.,sigmaY=4.)
    eau=re*np.array([.80,.74,.88],np.float32); eau=mix(eau,C('#1b1a4a'),.18+.42*pas(1200,1650,Y)); cr=pas(.66,.78,bruit(190,7,g+41,3))*np.exp(-pr/420); eau=eau+C('#ff9c7a')*(.26*np.exp(-((X-sx)/(34+.20*pr))**2)*(.5+rid*1.4)*pas(1500,1100,Y))[...,None]; eau=mix(eau,C('#ffc09a'),cr*(.14+.55*np.exp(-((X-sx)/(60+.22*pr))**2)))
    ri=np.full(W,ho+30.); 
    al=p.lis()[3]; m=gau(sol(ri),.8); q2=Plan(); rive(q2,-1,ho+74,215); rive(q2,1,ho+64,120); c0=c; c=mix(c,eau,m*(1-np.clip(al*(Y<ho+92),0,1)*0)); c=mix(c,c0,np.clip(al,0,1)*(Y<ho+90)); c=brume(c,'#ffb795',ho+34,16,.38,g+50)
    # le ponton
    p=Plan(); x0,y0,x1,y1=640,1500,548,1165; n=30
    for i in range(n):
        a,b=[1-(1-(j/n))**1.75 for j in (i,i+.90)]; w=lambda q:112*(1-q)+25*q; X1=lambda q:x0+(x1-x0)*q; Y1=lambda q:y0+(y1-y0)*q; jx=r.normal(size=4)*2.2*(1-a); p.polys([[(X1(a)-w(a)+jx[0],Y1(a)),(X1(a)+w(a)+jx[1],Y1(a)),(X1(b)+w(b)+jx[1],Y1(b)),(X1(b)-w(b)+jx[0],Y1(b))]],.20+.42*b+.09*r.normal(),0,1.); p.touches([(X1(b)-w(b)*.96,Y1(b)+.5)],[(X1(b)+w(b)*.96,Y1(b)+.5)],max(1.4,3.4*(1-b)),.75*b+.25,.55*b,1.)
    pi=Plan()
    for q in (.0,.36,.62,.82,.98):
        for sg in (-1,1):
            w=112*(1-q)+25*q; x=x0+(x1-x0)*q+sg*(w+3); y=y0+(y1-y0)*q; e=17*(1-q)+5*q; hh=62*(1-q)+20*q; pi.polys([[(x-e/2,y-hh),(x+e/2,y-hh),(x+e/2,y+hh*.9),(x-e/2,y+hh*.9)]],.13,0,1.); pi.polys([[(x-e/2,y-hh),(x-e*.18,y-hh),(x-e*.18,y+hh*.7),(x-e/2,y+hh*.7)]] if x>sx else [[(x+e*.18,y-hh),(x+e/2,y-hh),(x+e/2,y+hh*.7),(x+e*.18,y+hh*.7)]],.5,.35,1.); pi.polys([cv2.ellipse2Poly((int(x),int(y-hh)),(int(e/2)+1,max(2,int(e*.2))),0,0,360,30).astype(float)],.62,.2,1.)
    om=np.maximum(p.lis()[3],pi.lis()[3]); om=gau(np.roll(om,46,0),7); c=mix(c,C('#17153c'),om*.62*(Y>ho+60))
    BP=['#17122f','#2f2348','#5e3c5c','#b76a68','#ffc793']; dv=np.where(Y>1330,1-.55*pas(1330,1520,Y),1).astype(np.float32); c=fonds(c,p,F,BP,feu,air,0,0,dv); c=fonds(c,pi,F,BP,feu,air,0,0,dv)
    # roseaux devant
    c=mix(c,C('#110f30'),.55*pas(1300,1720,Y)); p=Plan(); f=np.full(W,1560.,np.float32)
    for a,b,n in ((-30,190,150),(800,930,110)): herbes(p,f,a,b,n,330,r,lambda x,y:.25,260,.35,.035)
    for i in range(16):
        x=(-10+190*r.random()) if i<10 else 800+100*r.random(); y=1330+130*r.random(); a=.12*r.normal(); q=np.linspace(0,1,8); C_=np.stack([x+a*330*(1-q),y+330*q],1); p.ruban(C_,np.full(8,3.2),.2,.2); D=np.stack([x+a*330+a*-40*q+0*q,y+44*q],1); p.ruban(D,11*np.sin(3.1416*np.clip(.1+.8*q,0,1))**.4,.30,.35)
    c=fonds(c,p,['#0d0b26','#1c1740','#3a2856','#8a4b6c'],B,feu,air,0,1.6)
    c=halo(c,sx,sy,270,250,'#ffa878',.24); c=fini(c,.38,.70,'#262a63',.5,sx,900)
    sors('lac',c,np.stack([np.exp(-((Y-ho-8)/60)**2),np.exp(-((X-sx)/200)**2)*pas(ho+40,ho+80,Y)*pas(1420,1200,Y)*(1-om),pas(ho+40,ho+70,Y)*(1-np.maximum(om,0))*pas(1560,1400,Y)*(al<.5)],-1))
if __name__=='__main__':
    a=sys.argv[1:]; g=[int(v) for v in a if v.isdigit()]
    for n in [v for v in a if not v.isdigit()] or ['foret','neige','allee','lac']: globals()[n](*g)
