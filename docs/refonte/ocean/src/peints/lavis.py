from outils import *
import sys
"""Aquarelle : chaque passage est une densité de pigment qui retire de la lumière au papier."""
def papier():
    p=bruit(5,5,101,3)*.6+bruit(2.6,2.6,102,2)*.4; p=(p-p.mean())/p.std(); return p
P=papier()
def tremble(m,a,e,s):
    """le bord de l'eau : déformé par le papier"""
    dx=(bruit(e,e,s,5)-.5)*2*a; dy=(bruit(e,e,s+1,5)-.5)*2*a; return cv2.remap(m,X+dx,Y+dy,cv2.INTER_LINEAR,borderMode=cv2.BORDER_REPLICATE)
def pigment(h):
    """couleur d'un pigment à densité 1 -> absorption"""
    return -np.log(np.clip(C(h),.02,.99))
def lavis(c,m,h,d=1.,s=0,eau=40,sec=.5,bord=.35,h2=None,mel=None,res=None,leve=0,amp=16):
    """m : forme ; eau : combien ça fuse ; sec : part de bord net ; bord : liseré de pigment"""
    net=gau(tremble(m,amp,70 if amp>9 else 22,s),1.1); net=pas(.35,.65,net); fuse=gau(tremble(m,eau*1.2,190,s+3),eau)
    w=pas(.5-.25,.5+.25,bruit(260,200,s+5,3)+(sec-.5)*1.4); f=net*w+fuse*(1-w)
    li=np.clip(net-gau(net,7),0,1)*w*2.0+np.clip(net-gau(net,2.4),0,1)*w*1.1                          # le pigment s'amasse au bord
    v=.62+.76*bruit(330,240,s+7,5)                                                      # plus ou moins d'eau
    fl=bruit(210,170,s+9,3); fleur=np.exp(-((fl-.60)/.022)**2)*.13-pas(.60,.75,fl)*.24  # auréoles
    gr=1+.055*P*(1+.5*f)                                                                # grain dans le creux du papier
    q=np.clip((f*v*(1+fleur*f)+li*bord*f)*gr*d,0,None); q=q if res is None else q*res
    a=pigment(h)
    if h2 is not None: k=np.clip(mel if mel is not None else bruit(300,260,s+11,4),0,1)[...,None]; a=a*(1-k)+pigment(h2)*k
    if leve: c=mix(c,C('#f3e9da'),np.clip(f,0,1)*leve)
    return c*np.exp(-q[...,None]*a)
def eclabousse(c,h,n,s,d=.5,y0=0,y1=H):
    r=np.random.default_rng(s); m=np.zeros((H,W),np.float32)
    for i in range(n): R=1.2+7*r.random()**5; cv2.circle(m,(int(r.random()*W),int(y0+r.random()*(y1-y0))),int(R+1),float(.4+.6*r.random()),-1,cv2.LINE_AA)
    m=tremble(m,3,14,s); return c*np.exp(-(m*d+np.clip(m-gau(m,2),0,1)*d)[...,None]*pigment(h))
def fini(c): c=c*(1+.020*P[...,None]); return np.clip(c,0,1)
def monts():
    """monts dans la brume : la lune est le papier laissé blanc"""
    c=np.broadcast_to(C('#f6efe2'),(H,W,3)).copy(); lx,ly=250,592; d=np.hypot(X-lx,Y-ly); res=1-pas(.4,.6,gau(tremble((d<78).astype(np.float32),5,90,3),1.4))*.94; hal=1-np.exp(-(d/230)**2)*.66
    c=lavis(c,np.clip(1.1-Y/1300,0,1)*hal,'#6d9cc0',.95,20,60,.2,0,'#8f88c4',res=res); c=lavis(c,np.clip(1.15-Y/780,0,1)*hal,'#3a679c',1.0,31,90,.2,.2,'#4f5da6',res=res); c=lavis(c,np.exp(-((Y-830)/170)**2)*hal,'#efb0a4',.62,41,80,.1,0,res=res)
    # nuages mouillés
    n=pas(.52,.72,bruit(420,110,55,4))*np.exp(-((Y-420)/260)**2); c=lavis(c,n,'#4a6fa8',.5,51,34,.05,.1,res=res)
    x=np.arange(W)
    def mont(y,e,a,s,pts): 
        f=np.full(W,y,np.float32)-a*(b1(W,e,s,5)-.4)
        for px,h,l in pts: f=np.minimum(f,y-h*np.exp(-np.abs((x-px)/l)**1.35)-a*.6*(b1(W,e*.5,s+1,4)-.5)+22)
        return f
    for i,(f,h,h2,dd,ha,ea,se) in enumerate([
        (mont(960,330,90,3,[(600,250,170),(880,190,130)]),'#92add6','#c3a6cc',.75,230,30,.62),
        (mont(1030,300,90,7,[(170,240,150),(470,120,120)]),'#5f8cc0','#8a86c4',.95,240,34,.66),
        (mont(1110,300,110,12,[(760,270,170),(420,80,130)]),'#3a69a4','#5a62ac',1.1,260,36,.66),
        (mont(1210,260,110,17,[(120,250,190),(560,90,150)]),'#244f86','#3b478c',1.2,320,40,.62)]):
        m=sol(f)*np.exp(-np.clip(Y-f[None,:],0,None)/ha)**1.15; c=lavis(c,m,h,dd,70+20*i,ea,se,.55,h2,leve=.62)
    # premier plan : un bois en taches mouillées
    r=graine(5)
    for q,(y0,hh,h,h2,dd,se,le) in enumerate([(1230,150,'#2f5f92','#4c5ca0',.9,.25,.3),(1345,230,'#17375f','#2a3570',1.2,.42,.35)]):
        m=np.zeros((H,W),np.float32)
        for i in range(60):
            px=r.random()*W; k=min(1,abs(px-430)/430); h0=hh*(.25+.8*k)*(.55+.7*r.random()); y=y0-60*k; l=h0*.17+9
            for j in range(16): t=j/16; cv2.ellipse(m,((float(px+r.normal()*l*.28*(1-t)),float(y-h0*t)),(float(l*(.25+1.7*(1-t)**.8)),h0*.10+7),float(r.normal()*16)),1.,-1,cv2.LINE_AA)
        m=np.maximum(m,sol(np.full(W,y0-14.,np.float32)-40*b1(W,300,2+q,3))); c=lavis(c,m*np.exp(-np.clip(Y-y0,0,None)/300),h,dd,171+30*q,24,se,.45,h2,leve=le,amp=7)
    c=lavis(c,pas(1330,1640,Y),'#1b3a66',1.25,191,60,.3,.1,'#2a3570')
    c=eclabousse(c,'#26457a',12,9,.55,200,1150); ecris('lavis-monts',fini(c),np.stack([np.exp(-((Y-1040)/170)**2),np.exp(-d/190),1-pas(700,900,Y)],-1),.003,90)
def pins():
    """la rive au couchant : des arbres qui fusent dans un ciel encore mouillé"""
    c=np.broadcast_to(C('#f8efdf'),(H,W,3)).copy(); lx,ly=640,590; d=np.hypot(X-lx,Y-ly); hal=1-np.exp(-(d/230)**2)*.8
    c=lavis(c,np.exp(-((Y-790)/330)**2)*hal,'#f2a65e',.95,20,70,.15,0,'#ea7f6a'); c=lavis(c,np.clip(1.2-Y/760,0,1),'#8a6cb0',.95,31,80,.2,.2,'#c46a90'); c=lavis(c,np.clip(1.0-Y/430,0,1),'#4a4c92',.95,37,90,.2,.2,'#6b478c')
    n=pas(.50,.68,bruit(460,100,57,4))*np.exp(-((Y-520)/230)**2); c=lavis(c,n,'#c8627e',.5,51,30,.4,.3,'#8a5a9c')
    c=mix(c,C('#ffd9a0'),.62*np.exp(-(d/150)**2)*(.7+.5*bruit(160,120,77,3))); so=pas(.4,.6,gau(tremble((d<74).astype(np.float32),5,90,3),1.4)); c=mix(c,C('#fff3da'),np.clip(so,0,1)*.93)
    f=960-90*b1(W,360,3,4); c=lavis(c,sol(f)*np.exp(-np.clip(Y-f[None,:],0,None)/200),'#c9738a',.75,71,34,.55,.5,'#8d6aa6')
    r=graine(8)
    def arbre(m,px,y,h0,l):
        pts=[(px+l*.10*np.sin(t*3+px)*t,y-h0*.72*t) for t in np.linspace(0,1,14)]
        for a,b,t in zip(pts,pts[1:],np.linspace(1,.25,13)): cv2.line(m,tuple(int(v) for v in a),tuple(int(v) for v in b),1.,max(1,int(l*.10*t)),cv2.LINE_AA)
        for q in range(26):                                         # le feuillage : des touches posées au bout du pinceau, par nuées
            a=r.random()*6.28; e=np.sqrt(r.random()); cx,cy=px+np.cos(a)*l*.80*e,y-h0*.70+np.sin(a)*h0*.27*e; R=l*(.17+.13*r.random())
            if q%3==0: cv2.line(m,tuple(int(v) for v in pts[7]),(int(cx),int(cy)),1.,max(1,int(l*.022)),cv2.LINE_AA)
            for k in range(80): u=r.random()*6.28; w=R*abs(r.normal())*.72; z=l*.010+2.6+3.2*r.random(); cv2.ellipse(m,((float(cx+np.cos(u)*w*1.25),float(cy+np.sin(u)*w*.80)),(float(z*2),float(z*1.1)),float(r.random()*180)),1.,-1,cv2.LINE_AA)
    def rang(xs,y,hh,l,s,h,h2,dd,ea,se,le):
        nonlocal c
        m=np.zeros((H,W),np.float32)
        for px in xs: arbre(m,px,y,hh*(.8+.4*r.random()),l)
        c=lavis(c,np.clip(m,0,1)*(1-pas(y-85,y-15,Y)),h,dd,s,ea,se,.55,h2,leve=le,amp=4)
    rang([60,165,300,700,815],1000,190,74,100,'#b57aa6','#8f73b0',.75,20,.35,.25); f=1010-34*b1(W,300,13,3); c=lavis(c,sol(f)*np.exp(-np.clip(Y-f[None,:],0,None)/210),'#a8689c',.85,111,40,.45,.4,'#c4677e',leve=.4)
    rang([205,812],1130,430,170,130,'#74508e','#a04f7a',1.05,14,.62,.30); f=1120-50*b1(W,260,23,4); c=lavis(c,sol(f)*np.exp(-np.clip(Y-f[None,:],0,None)/420),'#6b4688',1.05,141,36,.55,.5,'#94456f',leve=.5)
    rang([-6],1310,820,250,160,'#4a3672','#7a3a6c',1.15,16,.60,.35); f=1290-60*b1(W,300,33,4); c=lavis(c,sol(f),'#46306a',1.2,171,40,.5,.5,'#64305e',leve=.4); c=lavis(c,pas(1330,1650,Y),'#33244f',1.15,191,60,.3,.1)
    c=eclabousse(c,'#8a3f68',12,9,.5,200,1150); ecris('lavis-pins',fini(c),np.stack([np.exp(-((Y-1040)/170)**2),np.exp(-d/190),1-pas(700,900,Y)],-1),.003,90)
if __name__=='__main__':
    for f in sys.argv[1:] or ['monts','pins']: globals()[f]()
