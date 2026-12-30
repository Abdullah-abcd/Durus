"""Une seule manière de dessiner. On peint des VALEURS (ombre→lumière) par petites touches ; la couleur vient ensuite d'une rampe
(l'humeur du lieu), et chaque plan se fond dans la lumière du fond. Changer la graine ou les rampes = un autre lieu."""
from outils import *
SS=2
class Plan:
    """un plan : valeur, lisière (contre-jour), matière (écorce, neige), présence"""
    def __init__(s): s.a=np.zeros((H*SS,W*SS,4),np.uint8)
    def polys(s,P,L,R=0,N=0):
        """P (n,k,2) ; L,R,N : 0..1"""
        n=len(P); Q=np.round(np.asarray(P,np.float64)*SS*16).astype(np.int32); V=np.stack([np.broadcast_to(np.clip(v,0,1)*255.,(n,)) for v in (L,R,N,1.)],-1)
        for q,v in zip(Q,V.tolist()): cv2.fillPoly(s.a,[q],v,cv2.LINE_AA,4)
    def touches(s,A,B,w,L,R=0,N=0,m=.38,cb=0.):
        """touches effilées de A vers B, épaisseur w, ventre à m, cambrées de cb"""
        A=np.asarray(A,float); B=np.asarray(B,float); d=B-A; g=np.hypot(d[:,0],d[:,1])[:,None]+1e-6; o=np.stack([-d[:,1],d[:,0]],1)/g; w=np.broadcast_to(np.asarray(w,float),(len(A),))[:,None]
        k=o*g*np.broadcast_to(np.asarray(cb,float),(len(A),))[:,None]; M=A+d*m+k; M2=A+d*.72+k*.8
        s.polys(np.stack([A+o*w*.18,M+o*w*.5,M2+o*w*.34,B,M2-o*w*.34,M-o*w*.5,A-o*w*.18],1),L,R,N)
    def ruban(s,C_,w,L,R=0,N=0):
        """branche : ligne C_ (n,2), largeur w (n)"""
        C_=np.asarray(C_,float); d=np.gradient(C_,axis=0); d/=np.hypot(d[:,0],d[:,1])[:,None]+1e-6; o=np.stack([-d[:,1],d[:,0]],1)*np.asarray(w)[:,None]/2
        s.polys([np.concatenate([C_+o,(C_-o)[::-1]])],L,R,N)
    def colle(s,m,L,R,N,x0,y0):
        """pose un morceau calculé (coordonnées du grand format)"""
        h,w=m.shape; z=s.a[y0:y0+h,x0:x0+w]; v=np.stack([np.clip(np.broadcast_to(q,(h,w)),0,1)*255 for q in (L,R,N,np.ones((1,1)))],-1); z[:]=(z*(1-m[...,None])+v*m[...,None]+.5).astype(np.uint8)
    def lis(s):
        a=cv2.resize(s.a,(W,H),interpolation=cv2.INTER_AREA).astype(np.float32)/255; m=a[...,3]; q=np.maximum(m,1e-3)[...,None]; return a[...,0:1]/q,a[...,1:2]/q,a[...,2:3]/q,m
def rampe(L,cs):
    cs=[C(c) if isinstance(c,str) else c for c in cs]; x=np.linspace(0,1,len(cs)); L=L[...,0] if L.ndim==3 else L; return np.stack([np.interp(L,x,[c[i] for c in cs]) for i in range(3)],-1).astype(np.float32)
def fonds(c,plan,feu,bois,lis,air,loin,flou=0,gain=None):
    """colore un plan et le pose. air : image de la lumière du fond ; loin : 0 proche, 1 mangé par la brume (nombre ou carte)"""
    L,R,N,m=plan.lis()
    if gain is not None: L=np.clip(L*gain[...,None],0,1)
    co=mix(rampe(L,feu),rampe(L,bois),N[...,0]); lis=C(lis) if isinstance(lis,str) else lis; co=1-(1-np.clip(co,0,1))*(1-np.clip(lis*R,0,1)); co=mix(co,air,loin)
    if flou: return pose(c,etale(co,m),m,flou)
    return mix(c,co,m)
def etale(co,m):
    """prolonge les couleurs hors du masque, pour un flou sans bord sale"""
    k=gau(m,9)[...,None]; g=gau(co*m[...,None],9)/np.maximum(k,1e-3); return mix(g,co,np.clip(m,0,1))
# ---------- les arbres
def tronc(p,x,y,h,w,r,lum=1,penche=0,pied=1.,N=1.,cont=.8,racines=True):
    """tronc : base évasée, volume rond, écorce en longues fibres, lisière côté lumière. lum : -1 gauche, 1 droite, 0 derrière"""
    S=SS; y0=max(0,int((y-h)*S)); y1=min(H*S,int((y+w*.35)*S)); yy=np.arange(y0,y1)/S; t=np.clip((y-yy)/h,0,1)
    sd=int(r.integers(1e6)); on=(b1(len(yy),620*S,sd,2)-.5)*w*.55; xc=x+penche*h*t**1.25+on*pas(0,.25,t); hw=w/2*(1-.42*t)+w*pied*.42*np.exp(-t*h/(w*.42)); hw=hw*(1+.07*(b1(len(yy),60*S,sd+1,3)-.5))
    a=max(0,int((xc-hw).min()*S)-4); b=min(W*S,int((xc+hw).max()*S)+4)
    if b-a<3: return xc,yy
    if racines and w>26:
        for k in range(8):
            sg=(-1,1)[k%2]; l=w*(.50+.65*r.random()); q=np.linspace(0,1,12); X0=x+sg*w*(.10+.30*r.random()); C_=np.stack([X0+sg*l*q,y-w*.62*(1-q)**2.6+w*(.02+.10*r.random())*q+w*.03*np.sin(q*6+k)],1); p.ruban(C_,w*.30*(1-q)**.9+1,.10+.10*(sg==lum)+.05*r.random(),.0,N); p.ruban(C_[2:]-[0,w*.05],w*.07*(1-q[2:])+.6,.26+.14*(sg==lum),.45*(sg==lum),N)
    xx=np.arange(a,b)/S; u=(xx[None]-xc[:,None])/hw[:,None]; bh,bw=u.shape
    ex=max(5.,w*S*.10); f=bruit(ex,ex*13,sd%9973,3,bw,bh); f2=bruit(ex*.5,ex*4,sd%997+5,2,bw,bh); m=np.clip((1-np.abs(u))*hw[:,None]*S+.5,0,1)
    v=(1-np.abs(u)**2.2) if lum==0 else pas(-1.0,1.15,u*lum); L=.12+cont*.55*v*(.65+.7*f)+.16*(f2-.5)-.20*pas(.62,.75,f2)*(w>14); q=1-np.abs(u)
    e=np.clip(.11+1.1/np.maximum(hw,1),0,.6)[:,None]; cot=(u*lum>0) if lum else 1; R=np.clip(1-q/e,0,1)*cot*pas(.25,.6,f+.12)*(.55+.45*pas(-.1,.5,t[:,None]))
    m=m*np.clip((y+w*.10*(1-u*u)-yy[:,None])*S,0,1); p.colle(m.astype(np.float32),L,R,N,a,y0)
    return xc,yy
def branche(p,x,y,a,l,w,r,L=.25,N=1.,courbe=.5,n=12,R=0.):
    q=np.linspace(0,1,n); an=a+courbe*q+.35*(b1(n,5,int(r.integers(1e6)),2)-.5); d=l/(n-1); C_=np.stack([x+np.cumsum(np.cos(an)*d)-np.cos(an[0])*d,y+np.cumsum(np.sin(an)*d)-np.sin(an[0])*d],1); p.ruban(C_,w*(1-q)**.8+.8,L,R,N); return C_,an
def touffe(p,cx,cy,rx,ry,r,sx=0,sy=-1,t=9,dens=1.,L0=.10,A=.62,Rm=0.,plat=0.):
    """une masse de feuillage : fond d'ombre plein, puis des feuilles de plus en plus claires du côté de la lumière ; bord découpé par les feuilles"""
    n=int(dens*9*rx*ry/(t*t))+14; q=np.linspace(0,6.283,26)[:-1]; k=.80+.16*np.sin(q*3+r.random()*6)+.10*np.sin(q*5+r.random()*6); p.polys([np.stack([cx+np.cos(q)*rx*k*.84,cy+np.sin(q)*ry*k*.80],1)],L0*.8)
    a=r.random(n)*6.283; d=np.sqrt(r.random(n)); ux,uy=np.cos(a)*d,np.sin(a)*d; pl=(ux*sx+uy*sy)/np.hypot(sx,sy); e=pl*.62+.24*r.normal(size=n)+.10
    o=np.argsort(e+.25*r.random(n)); ux,uy,e,a,d=[z[o] for z in (ux,uy,e,a,d)]; P=np.stack([cx+ux*rx,cy+uy*ry],1); an=np.where(r.random(n)<.7,a+.9*r.normal(size=n),r.random(n)*6.283); an=np.where(r.random(n)<plat,np.round(an/3.1416)*3.1416+.35*r.normal(size=n),an)
    T=t*(.7+.8*r.random(n)); D=np.stack([np.cos(an),np.sin(an)*.8],1)*T[:,None]
    L=L0+A*np.round(np.clip(e+.12,0,1)*5)/5+.05*r.random(n); p.touches(P-D*.5,P+D,T*.62,L,Rm*pas(.50,.80,e)*pas(.45,.95,d),0,.42)
def couronne(p,cx,cy,rx,ry,r,n=16,sx=0,sy=-1,t=9,L0=.08,A=.62,Rm=0.,dens=1.,plat=.45,gros=1.):
    """la cime d'un feuillu : des bouquets aplatis, séparés par l'ombre et des trouées, rangés de l'arrière vers l'avant"""
    px,py=[],[]
    for k in range(n*30):
        a=r.random()*6.283; d=r.random()**.5; X_,Y_=np.cos(a)*d,np.sin(a)*d
        if Y_>.55 and abs(X_)<.5: continue
        if all(((X_-u)/.36)**2+((Y_-v)/.25)**2>gros**2 for u,v in zip(px,py)): px.append(X_); py.append(Y_)
        if len(px)>=n: break
    for i in np.argsort(-np.array(py)+.3*r.random(len(px))):
        g=px[i]*sx+py[i]*sy; k=(.27+.15*r.random())*gros; X_,Y_=cx+px[i]*rx,cy+py[i]*ry; a_=A*np.clip(.74+.40*g,.28,1.12); l0=L0*(.7+.6*r.random()); rm=Rm*np.clip(.55+.6*g,0,1)
        for q in range(3): touffe(p,X_+rx*k*.75*(q-1)+rx*.05*r.normal(),Y_+ry*k*(.22*abs(q-1)+.12*r.normal()),rx*k*(.62,.80,.62)[q],ry*k*(.42,.60,.42)[q],r,sx,sy,t,dens,l0,a_*(.85+.25*r.random()),rm,plat)
        m=int(5+4*r.random()); a=r.random(m)*6.283; P=np.stack([X_+np.cos(a)*rx*k*1.12,Y_+np.sin(a)*ry*k*.62],1); p.touches(P,P+t*np.stack([np.cos(a),.6*np.sin(a)],1),t*.55,L0+a_*.35*r.random(m))
def feuillu(p,x,y,h,w,r,lum=1,t=9,A=.62,Rm=.4,penche=0,cime=.66,n=22,ep=None,sy=-1):
    ep=ep or h*.055; ty=y-h*(1-cime*.55); xt=x+penche*h*.7
    xc,yy=tronc(p,x,y,h*(1-cime*.35),ep,r,lum,penche)
    couronne(p,xt,ty-h*cime*.02,w*.44,h*cime*.44,r,int(n*.7),lum*.6,sy,t,.04,A*.36,0,gros=1.12)
    for i in range(9):
        k=.40+.45*r.random(); j=int(np.argmin(abs(yy-(y-h*k)))); sg=(-1,1)[i%2]; branche(p,xc[j],y-h*k,-1.57+sg*(.55+.4*r.random()),w*.44,ep*.34,r,.18,1.,sg*.25,R=.1)
    couronne(p,xt,ty,w*.5,h*cime*.5,r,n,lum*.6,sy,t,.09,A,Rm)
def pin(p,x,y,h,w,r,lum=1,t=8,A=.5,Rm=.5,ep=None,nu=.45,penche=0,sy=-.8):
    """pin : long tronc nu, branches presque plates, plateaux d'aiguilles"""
    ep=ep or h*.032; xc,yy=tronc(p,x,y,h*.98,ep,r,lum,penche); N_=int(13+r.integers(4))
    for i in range(int(4*nu/.45)):
        k=.16+(nu-.12)*r.random(); j=int(np.argmin(abs(yy-(y-h*k)))); sg=r.choice([-1,1]); branche(p,xc[j],y-h*k,-1.57+sg*(1.1+.3*r.random()),w*(.10+.14*r.random()),ep*.18,r,.2,1.,sg*.3)
    for i in range(N_):
        q=i/(N_-1); k=np.clip(nu+(1-nu)*(q+.05*r.normal()),nu*.9,1); j=int(np.argmin(abs(yy-(y-h*k)))); X0=xc[j]; Y0=y-h*k; sg=(-1,1)[i%2]; l=w*.5*(.30+.70*np.sin(3.1416*(.22+.74*q))**.8)*(.45+.75*r.random())
        C_,_=branche(p,X0,Y0,-1.57+sg*(1.32-.55*q+.28*r.random()),l,ep*.26*(1-.5*q),r,.18,1.,sg*.35)
        for u,g in ((.62,.62),(1.,.50),(.30,.42)):
            z=C_[int(u*11)]; 
            for v in range(3): touffe(p,z[0]+l*g*.55*(v-1)+l*.06*r.normal(),z[1]-h*.006+l*g*.16*r.normal()+l*g*.10*abs(v-1),l*g*(.62,.70,.62)[v],max(h*.009,l*g*(.20+.12*r.random())),r,lum*.5,sy,t,1.25,.07,A*(.6+.6*r.random()),Rm,.5)
            k=16; a=-1.57+1.25*r.normal(size=k); P0=np.stack([z[0]+l*g*(r.random(k)*2-1)*.95,z[1]+0*a],1); p.touches(P0,P0+np.stack([np.cos(a),np.sin(a)*.6],1)*(l*g*.34+t),t*.42,.09+.25*r.random(k))
    touffe(p,xc[0],y-h*.985,w*.13,h*.030,r,lum*.5,sy,t,1.2,.08,A,Rm,.3)
def sapin(p,x,y,h,w,r,lum=1,A=.45,Rm=.3,neige=0.,tq=1.,nu=.05,ep=None):
    """sapin : étages de rameaux qui tombent, faits de brins ; les étages du haut recouvrent ceux du bas"""
    ep=ep or w*.075; tronc(p,x,y,h*.97,ep,r,lum,0,.6,racines=False); n=int(np.clip(h/(w*.085),16,40)); 
    for i in range(n):
        t=i/(n-1); yl=y-h*(nu+(.985-nu)*(1-(1-t)**1.12)); R0=w*.5*((1-t)**.80*.95+.05)*(.80+.34*r.random()); nb=9 if t<.8 else 6; ph=np.linspace(3.02,.12,nb)+.16*r.normal(size=nb); o=np.argsort(-abs(np.cos(ph)))
        for f in ph[o]:
            cx,av=np.cos(f),np.sin(f); l=R0*(.78+.34*r.random()); m=int(np.clip(l*.42/tq,5,26)); s=np.linspace(.04,1,m); ex=cx*l; ch=l*(.30+.34*av)
            bx=x+ex*s; by=yl+ch*s**1.5-l*.05*np.sin(s*3.1416); vie=cx*lum; k=np.repeat(s,2); BX=np.repeat(bx,2)+r.normal(size=2*m)*l*.02; BY=np.repeat(by,2); g=l*(.30-.13*k)*(.7+.6*r.random(2*m)); dx=cx*(.45+.5*k)+np.tile([-.32,.32],m)*(1.1-abs(cx))+.14*r.normal(size=2*m); dy=.62+.3*av-.20*k
            q=np.hypot(dx,dy); A0=np.stack([BX,BY],1); B0=A0+np.stack([dx/q,dy/q],1)*g[:,None]; W0=np.maximum(g*.30,1.5*tq)
            p.touches(A0,B0,W0,.05+A*.30*r.random(2*m)*(.7+.5*max(0,vie)))
            c=r.random(2*m)<.62; B1=A0+np.stack([dx/q,dy/q*.75],1)*g[:,None]*.62; cl=np.clip(.46+.55*vie+.22*k-.10*av,.10,1)
            if neige<=0: p.touches(A0[c],B1[c],W0[c]*.62,(.10+A*cl*(.6+.6*r.random(2*m)))[c],(Rm*np.clip(vie,0,1)*pas(.4,1,k))[c])
            else:
                p.touches(A0[c],B1[c],W0[c]*.55,(.12+A*.55*cl*(.6+.6*r.random(2*m)))[c])
                e=r.random(m)<neige; dd=np.stack([np.full(m,cx*l*1.35/m+.01),l*(.30+.34*av)*1.1/m+l*.03*s],1); a=np.stack([bx,by-l*.035],1); ep_=l*(.115-.05*s)*(.6+.7*r.random(m))
                p.touches((a-dd*.7)[e],(a+dd*1.2+np.stack([np.zeros(m),ep_*.5],1))[e],ep_[e],(.16+.74*np.clip(.30+.55*vie-.12*av+.16*r.normal(size=m),0,1)*(.45+.55*s))[e],Rm*max(0,vie),1.,.45,.05*np.sign(cx))
    p.touches([[x,y-h*.93]],[[x,y-h*1.03]],w*.03,.2)
# ---------- le sol
def herbes(p,f,x0,x1,n,l,r,L=lambda x,y:.3,prof=60,R=0.,w=.13,vers=0.):
    """brins posés de l'arrière vers l'avant sur la ligne f"""
    x=x0+(x1-x0)*r.random(n); d=np.sort(r.random(n)); y=f[np.clip(x,0,W-1).astype(int)]+d*prof; g=l*(.45+.8*r.random(n))*(.55+.6*d); a=-1.57+.42*r.normal(size=n)+vers; A=np.stack([x,y],1); B=A+np.stack([np.cos(a),np.sin(a)],1)*g[:,None]
    v=np.array([L(X_,Y_) for X_,Y_ in zip(x,y)])*(.65+.7*r.random(n)); p.touches(A,B,np.maximum(1.3,g*w),v,R*(r.random(n)<.35)*np.clip(v*1.6,0,1),0,.3,.16*r.normal(size=n))
def fougere(p,x,y,a,l,r,L=.3,R=0.):
    s=np.linspace(0,1,30); sg=np.sign(np.cos(a)) or 1; an=a+sg*(1.05*s**1.5); d=l/29; cx=x+np.cumsum(np.cos(an))*d; cy=y+np.cumsum(np.sin(an))*d; p.ruban(np.stack([cx,cy],1),l*.012*(1-s)+1,L*.7)
    for z in (-1,1):
        g=l*.27*np.sin(3.1416*np.clip(.16+.84*s,0,1))**.8*(.85+.3*r.random(30))+2; b=an+z*(1.12-.25*s); A=np.stack([cx,cy],1); p.touches(A,A+np.stack([np.cos(b),np.sin(b)],1)*g[:,None],l*.040*(1-.5*s),np.clip(L*(1.25 if z*sg<0 else .72)*(.8+.4*r.random(30)),0,1),R*(z*sg<0),0,.35,.10*z)
def rocher(p,x,y,w,h,r,lum=1,N=1.,L=1.):
    """rocher : masse ronde, plans taillés de plus en plus clairs vers la lumière"""
    q=np.linspace(0,6.283,28)[:-1]; k=1+.10*np.sin(q*2+r.random()*6)+.07*np.sin(q*3+r.random()*6)+.03*r.normal(size=27)
    for i,(e,v) in enumerate([(1,.13),(.86,.22),(.66,.31),(.42,.42)]):
        T=np.stack([x+np.cos(q)*w*.5*k*e+lum*w*.17*(1-e),y-h*.40+np.sin(q)*h*.62*k*e-h*.36*(1-e)],1); T[:,1]=np.minimum(T[:,1],y+h*.14); T+=r.normal(size=T.shape)*h*.022; p.polys([T],v*L,0,N)
    T=np.stack([x+np.cos(q)*w*.5*k,y-h*.40+np.sin(q)*h*.62*k],1); z=(np.sin(q)<-.25)&(np.cos(q)*lum>-.45); p.ruban(T[z]+[0,h*.03],np.full(z.sum(),max(1.2,h*.035)),.46*L,.18,N)
# ---------- l'air
def brume(c,co,y,e,k,s,ex=420,ey=110):
    b=bruit(ex,ey,s,4); return mix(c,C(co) if isinstance(co,str) else co,np.clip(k*np.exp(-((Y-y-e*1.1*(b-.5))/e)**2)*(.35+1.1*b),0,1))
def rayons(c,x,y,co,k,s,a0=.2,a1=2.9,port=900,fin=26):
    """rais de lumière partant de (x,y)"""
    a=np.arctan2(Y-y,X-x); d=np.hypot(X-x,Y-y); t=np.clip((a-a0)/(a1-a0),0,1); n=b1(4000,4000/fin,s,3); v=pas(.42,.84,np.interp(t,np.linspace(0,1,4000),n))*pas(0,.12,t)*pas(1,.88,t)*np.exp(-d/port)*pas(40,420,d); v=gau(v.astype(np.float32),7)*(.65+.7*bruit(260,260,s+1,3)); return 1-(1-np.clip(c,0,1))*(1-np.clip(C(co)*(k*v)[...,None],0,1))
def halo(c,x,y,rx,ry,co,k): return 1-(1-np.clip(c,0,1))*(1-np.clip(C(co)*(k*np.exp(-((X-x)/rx)**2-((Y-y)/ry)**2))[...,None],0,1))
def fini(c,eclat=.35,seuil=.62,teinte=None,bord=.28,cx=450,cy=820):
    """éclat des lumières, coins assombris, grain de papier très léger"""
    c=np.clip(c,0,1); g_=c.mean(-1,keepdims=True); c=np.clip(g_+(c-g_)*1.10,0,1); b=c*pas(seuil,1.,c.max(-1))[...,None]; c=1-(1-c)*(1-np.clip(eclat*(.5*gau(b,14)+.5*gau(b,46)),0,1)); d=np.hypot((X-cx)/620,(Y-cy)/1150); v=pas(.45,1.25,d)*bord; c=mix(c,c*(C(teinte) if teinte else np.array([.25,.3,.4],np.float32)),v); return c*(1+.022*(bruit(4,4,77,2)-.5))[...,None]
def sors(n,c,fx,g=.005):
    c=c+(np.random.default_rng(1).random((H,W,1))-.5).astype(np.float32)*g*2; cv2.imwrite(f'/tmp/st9/{n}.png',(np.clip(c,0,1)[...,::-1]*255+.5).astype(np.uint8)); cv2.imwrite(f'/tmp/st9/{n}-fx.png',cv2.resize((np.clip(fx,0,1)[...,::-1]*255).astype(np.uint8),(225,450),interpolation=cv2.INTER_AREA))
