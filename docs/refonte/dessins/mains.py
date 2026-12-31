# mains dessinées à la main, dans la palette des images : takbir (paumes vers l'avant, vues de profil) et droite sur gauche
import cv2,numpy as np
from gomme import lisse
S=10; H=640
deb=cv2.imread('f_debout.png').astype(np.float32)
def plein(o,P,c,b=.35,liss=True):
    P=lisse(P) if liss else np.array(P,float); x0,y0=np.floor(P.min(0)).astype(int)-4; x1,y1=np.ceil(P.max(0)).astype(int)+4
    m=np.zeros(((y1-y0)*S,(x1-x0)*S),np.uint8); cv2.fillPoly(m,[np.round((P-[x0,y0])*S).astype(np.int32)],255,cv2.LINE_AA); a=cv2.resize(m,(x1-x0,y1-y0),interpolation=cv2.INTER_AREA).astype(np.float32)/255
    if b: a=cv2.GaussianBlur(a,(0,0),b)
    a=a[...,None]; q=o[y0:y1,x0:x1]
    if isinstance(c,tuple) and len(c)==2:
        yy,xx=np.mgrid[y0:y1,x0:x1]; (ax,ay),(bx,by)=c[1]; t=np.clip(((xx-ax)*(bx-ax)+(yy-ay)*(by-ay))/((bx-ax)**2+(by-ay)**2),0,1)[...,None]; col=np.array(c[0][0][::-1],float)*(1-t)+np.array(c[0][1][::-1],float)*t
    elif isinstance(c,np.ndarray): col=c[y0:y1,x0:x1]
    else: col=np.array(c[::-1],float)
    o[y0:y1,x0:x1]=q*(1-a)+col*a
def ligne(o,P,w=1.2,c=(70,28,36),al=.9,ferme=False,liss=True):
    P=np.array(P,float)
    if liss:
        Q=np.vstack([2*P[0]-P[1],P,2*P[-1]-P[-2]]) if not ferme else P
        P=lisse(P) if ferme else np.array([.5*(2*b+(c2-a)*t+(2*a-5*b+4*c2-d)*t*t+(3*b-a-3*c2+d)*t**3) for a,b,c2,d in zip(Q[:-3],Q[1:-2],Q[2:-1],Q[3:]) for t in np.linspace(0,1,12)])
    m=np.zeros((H*4,H*4),np.uint8); cv2.polylines(m,[np.round(P*4*16).astype(np.int32)],ferme,255,max(1,int(round(w*4))),cv2.LINE_AA,4); a=(cv2.resize(m,(H,H),interpolation=cv2.INTER_AREA)/255.*al)[...,None]; o[:]=o*(1-a)+np.array(c[::-1],float)*a
CL,MO,OM=(255,206,128),(250,170,108),(222,110,92)
# --- takbir
o=cv2.imread('g/b_takbir.png').astype(np.float32); src=o.copy()
plein(o,[(400,159),(383,177),(370,161),(368,150),(374,130),(386,112),(414,108),(445,104),(462,108),(462,130),(446,158),(420,170),(417,173),(408,164)],deb,liss=False)
main=[(400,161),(405.5,149),(407.5,137),(410.5,122),(413.5,109),(416.5,99.5),(420,96),(423.2,99.5),(422.8,110),(421.6,121),(424.2,131),(426.5,142),(424.5,153),(418.5,164),(416,172)]
def paume(o,d,s):
    M=[(x+d[0],y+d[1]) for x,y in main]; g=lambda *p:[(x+d[0],y+d[1]) for x,y in p]
    k=lambda c:tuple(int(v*s) for v in c)
    plein(o,M,((k(MO),k(CL)),((404+d[0],140+d[1]),(425+d[0],130+d[1]))))
    plein(o,g((400,161),(405.5,149),(407.5,137),(410.5,122),(412.4,122),(411,138),(409.5,150),(406,164)),k(OM))
    ligne(o,g((411.5,134),(414.5,123),(417.5,113),(419.6,107.5)),.9,(150,62,52),.8)
    ligne(o,M,1.1)
paume(o,(-34,1),.86); 
# manches par-dessus les poignets
m=np.zeros((H,H),np.uint8); cv2.fillPoly(m,[np.array([(350,184),(371,162),(383,176),(372,192),(356,200)],np.int32)],255); m=cv2.GaussianBlur(m,(0,0),.6)[...,None]/255.; o=o*(1-m)+src*m
paume(o,(0,0),1)
m=np.zeros((H*4,H*4),np.uint8); cv2.fillPoly(m,[np.array([(383,175.5),(400,157.6),(408,163.5),(417,172.5),(426,191),(412,206),(350,240),(350,200)],float).__mul__(4).astype(np.int32)],255); m=cv2.resize(m,(H,H),interpolation=cv2.INTER_AREA)[...,None]/255.; o=o*(1-m)+src*m
cv2.imwrite('g/e_takbir.png',o.clip(0,255).astype(np.uint8)); A=o.copy()
# --- droite sur gauche
o=cv2.imread('g/b_fatiha.png').astype(np.float32); src=o.copy()
plein(o,[(339,196),(341,184),(350,181.5),(359,182),(368,198),(383,206),(390,225),(385,254),(372,258),(362,252.5),(366,246),(368.3,234),(364,223),(357,217),(350,217.5),(343,209)],deb,liss=False)
ligne(o,[(337.5,193),(341,200),(346,209),(351,217),(357,217.4),(363,222)],1.1,(80,52,70),.75)
gau=[(362,232),(372,229),(383,229),(390,233),(391,239),(386,244.5),(376,247.5),(366,248),(362,246)]
plein(o,gau,((( 214,112,88),(238,146,98)),((366,246),(389,234)))); ligne(o,gau,1.1); ligne(o,[(390.4,237),(383,238.5),(377,239)],.9,(140,52,48),.75)
dr=[(356,216),(364,211),(373,207.5),(381,207.5),(388,211),(393,217.5),(395,225),(393.5,232),(389.5,234),(386,229.5),(378,231),(370,234),(364,238),(360,236)]
plein(o,dr,((MO,CL),((366,234),(384,210)))); plein(o,[(362,236),(370,232),(378,229.5),(386,228),(386,229.8),(378,231.4),(370,234.4),(364,238)],OM)
ligne(o,dr,1.15); ligne(o,[(383,211.5),(388,217),(390,223),(389.6,230)],.9,(150,62,52),.8); ligne(o,[(377.5,213),(382.5,218),(385,224),(385,229)],.9,(150,62,52),.75)
m=np.zeros((H*4,H*4),np.uint8); cv2.fillPoly(m,[(np.array([(300,150),(334,192),(343,210.5),(350,218.5),(357,217.2),(363,222),(367.8,234),(366,246),(361.5,252.5),(340,266),(300,262)],float)*4).astype(np.int32)],255); m=cv2.resize(m,(H,H),interpolation=cv2.INTER_AREA)[...,None]/255.; o=o*(1-m)+src*m
ligne(o,[(357,217),(363,222),(367.8,234),(366,246),(361.5,252.5)],1.15,(64,44,70),.9)
cv2.imwrite('g/e_fatiha.png',o.clip(0,255).astype(np.uint8))
c=lambda i:cv2.resize(i[70:290,270:490].clip(0,255).astype(np.uint8),(880,880),interpolation=2); cv2.imwrite('fz.png',np.hstack([c(A),c(o)]))
