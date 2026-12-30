/* moteur.js : le peintre des fonds (T-054). Une seule toile WebGL2 peint toutes les scènes.
   1. On peint UNE FOIS les décors : des milliers de touches de pinceau tirées d'une graine, gardées en image.
   2. À chaque instant on n'anime que l'air, l'eau, l'herbe proche et la lumière : c'est léger.
   3. Les nuages sont repeints en continu, par petits carreaux : le ciel ne revient jamais au même point (aucune boucle).
   Repère : x de 0 à 1, y de 0 (bas) à H (haut). */
const H = 2.1667, HAUT = H, LT = 640, HT = Math.round(LT * H), NX = 720, NY = 1040, X0 = -.2, LX = 1.4, DUREE = 40, VENT = .0040;
let gl = null, toile = null;

const GLSL = `#version 300 es
precision highp float;precision highp sampler2D;
uniform float T;uniform vec4 S;uniform sampler2D N;
const float H=${H.toFixed(4)};
float h1(vec2 p){vec3 q=fract(vec3(p.xyx)*.1031);q+=dot(q,q.yzx+33.33);return fract((q.x+q.y)*q.z);}
vec2 h2(vec2 p){vec3 q=fract(vec3(p.xyx)*vec3(.1031,.1030,.0973));q+=dot(q,q.yzx+33.33);return fract((q.xx+q.yz)*q.zy);}
float n(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return textureLod(N,(i+f+.5)/256.,0.).r;}
const mat2 M=mat2(1.6,1.2,-1.2,1.6);
float fbm(vec2 p){float s=.5*n(p);p=M*p+7.3;s+=.25*n(p);p=M*p+3.1;s+=.125*n(p);p=M*p+5.7;return s+.0625*n(p);}
float fb2(vec2 p){float s=.6*n(p);p=M*p+7.3;return s+.3*n(p);}
`;
const VQ = `#version 300 es
layout(location=0) in vec2 V;out vec2 p;uniform vec4 Z;void main(){p=vec2(V.x,V.y*${H.toFixed(4)})*Z.xy+Z.zw;gl_Position=vec4(V*2.-1.,0.,1.);}`;

/* les nuages : des amas de boules, gonflés par des bourrelets, éclairés en marchant vers le soleil */
const F_NUAGES = GLSL + `in vec2 p;out vec4 o;
uniform vec2 L;uniform vec4 B1,B2,O;uniform vec3 c0,c1,c2,c3,cv;uniform float Ev;
float bil(vec2 p){vec2 i=floor(p),f=fract(p);float m=1.;for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++){vec2 g=vec2(x,y),r=g+.5+.42*sin(Ev+6.283*h2(i+g))-f;m=min(m,dot(r,r));}return 1.-m;}
float amas(vec2 q,float hm,float k){float e=-1.,c=floor(q.x);
 for(int i=-1;i<=1;i++){float id=c+float(i);vec2 r=h2(vec2(id+S.x*91.,k));float gr=.25+.75*r.y,cx=id+.5+(r.x-.5)*.5;
  for(int j=0;j<10;j++){float v=float(j)/9.;v*=v;vec2 a=h2(vec2(id*11.+float(j)+S.x*37.,k+9.));
   vec2 w=vec2(cx+(a.x-.5)*(1.25-.95*sqrt(v))+(r.x-.5)*.35*v*hm,v*gr*hm*.80+.07);float ra=(.27-.05*v)*(.62+.6*a.y)*(.50+.62*gr);e=max(e,ra-length(q-w));}}return e;}
float D(vec2 p,float cell,float hm,float k){vec2 q=p/cell;q+=(vec2(n(q*2.3+k),n(q*2.3+k+40.))-.5)*.20;
 float e=amas(q,hm,k)*3.4;e+=(bil(q*3.7+k)-.72)*.62+((bil(q*8.1+k*2.)-.72)*.34+(bil(q*17.+k)-.72)*.19+(bil(q*37.)-.72)*.10)*(.25+.75*smoothstep(-.30,.25,e));
 return e-2.6*smoothstep(.10,-.10,q.y+(n(q*vec2(4.,9.))-.5)*.14);}
vec4 banc(vec2 p,vec4 B,float k,float voile){p.y-=B.x;if(p.y>B.y*B.z*1.6+B.z*.5||p.y<-B.z*.3)return vec4(0.);
 float d=D(p,B.z,B.y,k)-B.w;if(d<-.05)return vec4(0.);
 float oc=0.,st=.016;for(int i=0;i<6;i++){oc+=clamp(D(p+L*st*B.z*1.6,B.z,B.y,k)-B.w,0.,1.6)*st*1.3;st*=1.72;}
 float e2=clamp(.5+(d-(D(p+L*.018*B.z*1.6,B.z,B.y,k)-B.w))*1.5,0.,1.);
 float lum=exp(-oc*5.2)*.72+e2*.42-.10+.10*clamp(p.y/(B.y*B.z),0.,1.);
 if(O.y>.5){lum=.12+.38*smoothstep(.24,.27,lum)+.42*smoothstep(.62,.65,lum);}
 vec3 c=mix(c0,c1,smoothstep(.05,.42,lum));c=mix(c,c2,smoothstep(.38,.80,lum));c=mix(c,c3,smoothstep(.80,1.05,lum));
 if(O.y<.5)c+=c3*O.z*exp(-max(d,0.)*7.)*(.35+.65*e2);
 c=mix(c,cv,clamp(voile+(1.-smoothstep(0.,B.z*.55,p.y))*.45,0.,1.));
 float a=O.y>.5?smoothstep(-.02,.02,d):smoothstep(-.03,.16+.25*(1.-smoothstep(0.,.25*B.z,p.y)),d);return vec4(c*a,a);}
void main(){vec2 q=vec2(p.x+T*${VENT.toFixed(5)},p.y);vec4 c=vec4(0.);
 if(O.x>0.){vec2 w=vec2(q.x*1.1+q.y*.7,q.y*5.5-q.x*1.6);w+=1.3*vec2(fbm(q*2.1+S.xy*50.),fbm(q*2.1+9.+S.xy*50.));
  float f=fbm(w*1.25+S.yz*70.+Ev*.4)*.75+.3*fbm(w*vec2(3.,7.)+3.);float a=smoothstep(.50,.83,f)*O.x*smoothstep(B1.x,B1.x+.5,q.y);
  if(O.y>.5)a=smoothstep(.56,.58,f)*O.x*smoothstep(B1.x+.2,B1.x+.6,q.y)*.6;
  vec3 k=mix(c1,c2,clamp(f*1.7-.35,0.,1.));c=vec4(k*a,a);}
 vec4 f=banc(vec2(q.x*1.+5.,q.y),B2,11.,.42);c=f+c*(1.-f.a);f=banc(q,B1,3.,.0);c=f+c*(1.-f.a);o=c;}`;

/* filtre de Kuwahara : transforme un calcul lisse en coups de pinceau */
const F_PINCEAU = GLSL + `in vec2 p;out vec4 o;uniform sampler2D A;uniform float ray;
void main(){ivec2 c=ivec2(gl_FragCoord.xy),mx=textureSize(A,0)-1;vec4 m[8];vec4 s[8];for(int k=0;k<8;k++){m[k]=vec4(0.);s[k]=vec4(0.);}float wt[8];for(int k=0;k<8;k++)wt[k]=0.;
 int R=int(ray);for(int y=-R;y<=R;y++)for(int x=-R;x<=R;x++){vec2 v=vec2(x,y)/ray;float d=dot(v,v);if(d>1.)continue;vec4 t=texelFetch(A,clamp(c+ivec2(x,y),ivec2(0),mx),0);
  float a=atan(v.y,v.x)/.785398+8.;float g=exp(-d*1.6);int k0=int(floor(a))%8,k1=(k0+1)%8;float f=fract(a);
  if(x==0&&y==0){for(int k=0;k<8;k++){m[k]+=t*.4;s[k]+=t*t*.4;wt[k]+=.4;}continue;}
  m[k0]+=t*g*(1.-f);s[k0]+=t*t*g*(1.-f);wt[k0]+=g*(1.-f);m[k1]+=t*g*f;s[k1]+=t*t*g*f;wt[k1]+=g*f;}
 vec4 r=vec4(0.);float w=0.;for(int k=0;k<8;k++){vec4 a=m[k]/wt[k],b=abs(s[k]/wt[k]-a*a);float q=1./(1.+pow(900.*dot(b,vec4(1.)),3.));q+=1e-5;r+=a*q;w+=q;}o=r/w;}`;

/* les touches : touche de gouache, brin d'herbe, disque de lumière, feuille, goutte, lueur, étoile de lumière */
const V_TOUCHES = GLSL + `layout(location=0) in vec2 V;layout(location=1) in vec4 A;layout(location=2) in vec4 B;layout(location=3) in vec4 C;layout(location=4) in vec4 K;
uniform float vif;out vec2 q;out vec4 col;flat out vec4 k;out float dx;
void main(){float t=V.x,s=V.y,kd=K.x;q=vec2(s,t*2.-1.);col=C;k=vec4(kd,K.y,K.z,B.z);
 float w=0.;if(B.w>0.){float g=n(vec2(A.x*1.4-T*.33,A.y*2.+T*.06));w=B.w*((g-.40)*1.15+(n(vec2(K.y*97.,T*.85+K.y*31.))-.5)*.5+(n(vec2(K.y*53.+9.,T*2.6))-.5)*.10);}
 vec2 ax=vec2(sin(B.x),cos(B.x)),pe=vec2(ax.y,-ax.x),P;float b=B.y+w*vif;
 if(kd==1.||kd==3.){float l=A.w;P=A.xy+ax*t*l*(1.-.22*b*b*t)+pe*b*l*t*t;vec2 d=normalize(ax*(1.-.44*b*b*t)+pe*2.*b*t);P+=vec2(d.y,-d.x)*s*A.z;q.y=t;}
 else if(kd>=10.){float l=A.w,u=K.z;P=A.xy+ax*u*l*(1.-.22*b*b*u)+pe*b*l*u*u;k.x=kd-10.;P+=vec2(s,q.y)*vec2(A.z,K.w);}
 else if(kd==7.){float v=.004+.010*fract(K.y*7.);vec2 z=A.xy+vec2(T*v*(fract(K.y*3.)-.35)*2.+.07*n(vec2(K.y*77.,T*.11)),T*v*.5*(fract(K.y*13.)-.3)+.09*n(vec2(K.y*39.,T*.09)));z=vec2(fract(z.x)*1.1-.05,fract(z.y/H)*H);
  P=z+vec2(s,q.y)*A.z;k.x=5.;float e=n(vec2(K.y*61.,T*.45));col*=smoothstep(.25,.75,e);}
 else{float c=cos(B.x),d=sin(B.x);vec2 z=vec2(s*A.z,(t-.5)*A.w);P=A.xy+vec2(z.x*c+z.y*d,-z.x*d+z.y*c);
  if(kd==2.&&B.w>0.){float e=n(vec2(K.y*61.,T*.22*B.w));col*=.45+.9*e*e;P+=vec2(n(vec2(K.y*23.,T*.12))-.5,n(vec2(K.y*41.,T*.1))-.5)*.05*B.w;}
  if(kd==6.){float e=n(vec2(K.y*61.,T*B.w));col*=pow(smoothstep(.42,.92,e),2.);}}
 dx=P.x;gl_Position=vec4(P.x*2.-1.,P.y/H*2.-1.,0.,1.);}`;
const F_TOUCHES = GLSL + `in vec2 q;in vec4 col;flat in vec4 k;in float dx;out vec4 o;uniform vec3 clair,sombre;uniform float cote;
void main(){vec3 c=col.rgb;float a=0.,so=k.w;
 if(k.x==0.){float d=length(q)+(n(q*2.1+k.y*99.)-.5)*.62;float g=n(vec2(q.x*5.5,q.y*1.1)+k.y*57.);a=smoothstep(1.,1.-so,d)*(1.-.35*smoothstep(.55,.95,g)*(1.-step(1.2,so)));c*=.90+.2*g;}
 else if(k.x==1.){float w=pow(max(1.-q.y,0.),.62)*smoothstep(-.35,.25,q.y+.1),e=max(fwidth(q.x)*1.2,so);a=smoothstep(w+e*.5,w-e*.5-.001,abs(q.x));
  float r=q.x/max(w,.05);c*=.62+.60*q.y;c+=clair*(.16*smoothstep(-.1,.9,r*cote)*q.y+.10*smoothstep(.75,1.,r*cote)*(1.-min(so*2.,1.)));c*=1.-.22*exp(-r*r*46.)*(1.-min(so*2.,1.));}
 else if(k.x==2.){float d=length(q);a=smoothstep(1.,1.-so,d)*(.55+.45*smoothstep(.45,.93,d));c*=a*col.a;o=vec4(c,a*col.a*.12);return;}
 else if(k.x==3.){float w=pow(max(sin(3.1416*pow(clamp(q.y,0.,1.),.72)),0.),.85),e=max(fwidth(q.x)*1.2,so);a=smoothstep(w+e*.5,w-e*.5-.001,abs(q.x));
  float r=q.x/max(w,.08),v=abs(fract(q.y*7.-abs(r)*1.3)-.5);c*=.82+.26*step(0.,r*cote)+.16*n(q*vec2(3.,5.)+k.y*70.);c+=clair*.18*smoothstep(.42,.5,v)*(1.-min(so*3.,1.))+clair*.30*exp(-r*r*160.)*(1.-min(so*3.,1.));}
 else if(k.x==4.){float r=length(q);a=smoothstep(1.,.90,r);vec2 s=vec2(-cote*.36,.40);float ny=q.y+.25*q.x*cote;
  vec3 b=mix(mix(clair,c,.35)*1.1,c*.55,smoothstep(-.85,.25,ny));b=mix(b,sombre,.65*smoothstep(.1,.95,ny));b+=clair*.95*exp(-dot(q-vec2(cote*.34,-.46),q-vec2(cote*.34,-.46))*5.);b*=1.-.62*smoothstep(.70,1.,r)*smoothstep(-.8,.7,ny);
  b+=clair*.35*smoothstep(.80,.97,r)*smoothstep(.2,-.8,ny);b=mix(b,vec3(1.),smoothstep(.24,.13,length((q+s*vec2(1.,-1.))*vec2(1.,1.25))));b+=.6*smoothstep(.12,.04,length(q-vec2(cote*.05,.60)));c=b;a*=.96;}
 else if(k.x==5.){float d=dot(q,q);float g=exp(-d*5.)*(1.-smoothstep(.7,1.,d))+.9*exp(-d*60.);o=vec4(c*g*col.a,0.);return;}
 else if(k.x==6.){vec2 z=abs(q);float g=exp(-dot(q,q)*46.)+.75*exp(-z.x*30.)*exp(-z.y*5.)*(1.-z.y)+.75*exp(-z.y*30.)*exp(-z.x*5.)*(1.-z.x);o=vec4(c*g*col.a,0.);return;}
 else if(k.x==8.){float an=atan(q.y,q.x)+k.y*6.,r=length(q),w=.62+.38*abs(cos(an*2.5));a=smoothstep(w,w-.16,r);c=mix(vec3(.95,.72,.2),c*(.80+.3*r),smoothstep(.17,.25,r));}
 a*=col.a;o=vec4(c*a,a);}`;

/* poser une couche peinte : le vent la traverse, l'ombre des nuages aussi */
const F_COUCHE = GLSL + `in vec2 p;out vec4 o;uniform sampler2D A;uniform vec4 V;uniform vec3 soleil;
void main(){vec2 w=p;float g=n(vec2(p.x*2.2-T*.42,p.y*3.+T*.09));float b=n(p*26.+vec2(-T*1.1,T*.35))-.5,b2=n(p*26.+vec2(40.-T*.8,-T*.5))-.5;w+=vec2(b,b2*.6)*V.x*(.25+1.3*g*g);
 vec4 c=texture(A,vec2(w.x,1.-w.y/H));if(c.a<.004)discard;
 float om=smoothstep(.36,.62,fb2(vec2(p.x*1.1-T*.022,p.y*2.6+T*.004)+S.xy*30.));c.rgb*=1.-V.y*(1.-om);c.rgb+=c.rgb*soleil*V.z*smoothstep(.55,.85,g)*c.a;o=c;}`;

/* le voile final : rayons, bords sombres, grain du papier */
const F_VOILE = GLSL + `in vec2 p;out vec4 o;uniform vec4 R1,R2;uniform vec3 cr;
void main(){vec2 d=p-R1.xy;float r=length(d),a=atan(d.x,-d.y);
 float x=n(vec2(a*6.+T*.030,T*.045))*1.1+.45*n(vec2(a*15.-T*.05,T*.07+9.))+.16*n(vec2(a*34.+T*.04,T*.11));x=smoothstep(.55,1.45,x);x*=.55+.75*fb2(p*2.3+vec2(T*.03,-T*.02));
 float f=x*R1.z*exp(-r*R1.w)*smoothstep(.0,.35,r);vec3 c=cr*(f+R2.x*exp(-r*r*R2.y)+R2.x*.35*exp(-r*2.6));
 vec2 v=vec2(p.x-.5,p.y/H-.5);float vi=R2.z*smoothstep(.12,.62,dot(v,v)*1.5);
 float g=n(gl_FragCoord.xy*.55)*.5+n(gl_FragCoord.xy*vec2(.16,.9))*.3+n(gl_FragCoord.xy*vec2(.9,.16)+30.)*.3;o=vec4(c*(.92+.16*g),clamp(vi+(g-.45)*R2.w*.6,0.,1.));}`;

/* le ciel vivant, avec ou sans eau qui le reflète */
const F_CIEL = GLSL + `in vec2 p;out vec4 o;
uniform sampler2D NA,NB,TL,AU;uniform vec3 Nt;uniform vec3 C[5];uniform vec4 P,Lu,E;uniform vec3 cl,ce;
/* P: horizon, étoiles, eau, aplats   Lu: soleil x,y,force,rayon   E: teinte eau, éclat, aurore, haut du dégradé */
vec4 nuages(vec2 p){vec2 w=p+(vec2(n(p*7.+T*.05),n(p*7.+40.-T*.04))-.5)*.006;w.x=(w.x-(${X0.toFixed(2)}))/${LX.toFixed(2)};w.y/=H;
 return mix(texture(NA,w+vec2(Nt.x,0.)),texture(NB,w-vec2(Nt.y,0.)),Nt.z);}
float etoiles(vec2 p){float s=0.;for(int k=0;k<2;k++){float z=k==0?26.:52.;vec2 q=p*z,i=floor(q),f=q-i-.5;float r=h1(i+S.xy*50.+float(k)*17.);
 if(r>.80){vec2 u=(h2(i+3.1)-.5)*.6;float b=(r-.80)*5.;s+=(.12+1.2*b*b*b*b)*(.55+.9*n(vec2(r*999.,T*(.8+r))))*exp(-dot(f-u,f-u)*(k==0?190.:90.));}}return s;}
vec3 ciel(vec2 p,float fl){float y=clamp((p.y-P.x)/(H-P.x)*E.w,0.,1.)*4.;y+=(fbm(p*vec2(1.5,3.)+S.xy*9.)-.45)*.28*(1.-P.w)*smoothstep(0.,.6,y);y=clamp(y,0.,3.999);int i=int(y);vec3 c=mix(C[i],C[i+1],P.w>.5?fract(y):smoothstep(0.,1.,fract(y)));
 float d=length(p-Lu.xy);c+=cl*Lu.z*(.55*exp(-d*3.2)+.5*exp(-d*9.));vec4 g=nuages(p);
 if(P.y>0.){float h=smoothstep(P.x+.25,P.x+1.,p.y);c+=vec3(.85,.92,1.)*etoiles(p)*P.y*h;
  float te=floor(T/9.),u=fract(T/9.)*9.;vec2 r=h2(vec2(te,S.x*77.)),r2=h2(vec2(te+.5,S.y*77.));u-=r2.x*7.;
  if(u>0.&&u<1.3&&r2.y>.35){vec2 a=vec2(r.x*.8+.1,H*(.72+.25*r.y)),v=normalize(vec2(r.x>.5?-1.:1.,-.55-.3*r2.x));vec2 z=p-a-v*u*.55;float t=dot(z,-v),e=length(z+v*clamp(t,0.,.26));c+=vec3(1.,.95,.9)*exp(-e*620.)*(1.-clamp(t,0.,.26)/.26)*step(0.,t+.004)*sin(3.14*u/1.3)*1.3;}}
 if(E.z>0.){vec3 a=texture(AU,vec2(p.x,p.y/H)).rgb;c+=a*a*2.6*E.z;}
 if(Lu.w>0.){float q=smoothstep(Lu.w+.004,Lu.w-.004,d);vec2 z=(p-Lu.xy)/Lu.w;c=mix(c,cl*(1.08-.22*P.y*smoothstep(.35,.65,fbm(z*1.7+S.xy*20.))),q);}
 c=c*(1.-g.a)+g.rgb;c+=cl*g.rgb*Lu.z*.8*exp(-d*3.);return c;}
vec3 monde(vec2 p){vec3 c=ciel(p,1.);vec4 t=texture(TL,vec2(p.x,1.-p.y/H));return c*(1.-t.a)+t.rgb;}
void main(){vec3 c;if(P.z>.5&&p.y<P.x){float d=P.x-p.y;vec2 w=vec2((p.x-.5)*1.,1.)/(d+.05);
  float r=fbm(w*vec2(2.4,1.05)+vec2(T*.05,T*.32)+S.zw*40.)-.47,r2=fbm(w*vec2(5.5,2.3)+vec2(-T*.07,T*.55)+8.)-.47;
  if(P.w>.5){r=(smoothstep(.02,.05,r)-.4)*.08;r2=0.;}
  vec2 q=vec2(p.x+(r*.05+r2*.03)*(.4+d),P.x+d*.97+.006+abs(r*.34+r2*.16)*d*1.1+(r+r2)*.05*d);
  c=monde(q);c=mix(c,ce,E.x*(.55+.45*smoothstep(0.,1.1,d)));c*=1.+(r+r2)*.35*(1.-P.w);
  float b=smoothstep(.10,.27,r*.6+r2*.75)*exp(-abs(p.x-Lu.x+r*.1)*(5.-2.2*min(d*1.4,1.)))*exp(-d*.7);c+=cl*b*E.y;c+=cl*E.y*.25*exp(-d*22.)*exp(-abs(p.x-Lu.x)*3.);
  if(P.w>.5){float z=smoothstep(.61,.62,n(w*vec2(1.2,3.)+vec2(T*.10,T*.05)));c=mix(c,cl,z*.16);}
 }else c=ciel(p,0.);o=vec4(c,1.);}`;

/* aurore, calculée en petit puis agrandie */
const F_AURORE = GLSL + `in vec2 p;out vec4 o;uniform vec3 a1,a2,a3;uniform float hz;
void main(){float y=p.y-hz;if(y<.01){o=vec4(0.);return;}vec3 c=vec3(0.);float X=(p.x-.5)/(1.+.42*y);
 for(int k=0;k<4;k++){float f=float(k),sg=mod(f,2.)<.5?1.:-1.,t=T*(.020+.006*f);float x=X+f*3.7+S.x*30.;
  float pli=(n(vec2(x*2.1-t*1.3,f*7.+t*.5))-.5)*.36+(n(vec2(x*5.3+t*1.8,f*5.+9.-t))-.5)*.15+(n(vec2(x*13.-t*2.5,f*3.+t))-.5)*.05;
  float yb=.24+.27*f+sg*X*(.22+.30*S.z)+pli;float e=y-yb;
  float vie=smoothstep(.26,.70,n(vec2(x*2.6+t*1.1,f*11.+t*1.7)));
  float ra=.42+.75*n(vec2(x*17.+t*4.,f*2.+t*3.))+.55*(n(vec2(x*46.-t*6.,f*9.+t*5.))-.5);
  float ht=(.20+.42*n(vec2(x*6.+t*2.,f*13.)))*(1.05+.12*f);
  float pr=(.80*smoothstep(-.05,.03,e)+.20*smoothstep(-.26,.05,e))*exp(-max(e,0.)/ht);
  vec3 q=mix(a1,a2,smoothstep(.05,.36,e));q=mix(q,a3,smoothstep(.26,.75,e));q=mix(q,vec3(1.),.22*exp(-abs(e-.02)*26.));
  c+=q*pr*ra*vie*(1.15-.13*f);c+=mix(a1,a2,.3)*.12*vie*exp(-abs(e)*2.6);}
 c*=smoothstep(.0,.22,y)*.95;c=c/(1.+.75*max(max(c.r,c.g),c.b));o=vec4(sqrt(clamp(c/2.6,0.,1.)),1.);}`;

/* le sous-bois et son eau : le fond peint, la chute, le bassin */
const F_CASCADE = GLSL + `in vec2 p;out vec4 o;uniform sampler2D TL;uniform vec4 F[3];uniform vec3 e0,e1,e2,e3;uniform vec4 Lu;
vec3 rampe(float v){vec3 c=mix(e0,e1,smoothstep(.08,.36,v));c=mix(c,e2,smoothstep(.36,.64,v));return mix(c,e3,smoothstep(.66,.90,v));}
void main(){vec3 c=texture(TL,vec2(p.x,1.-p.y/H)).rgb;
 for(int i=0;i<3;i++){vec4 f=F[i];if(f.y<=0.)continue;float bas=f.w;float suiv=i<2&&F[i+1].y>0.?F[i+1].z:-1.;
  /* le plan d'eau sous la chute */
  if(p.y<bas+.012&&p.y>suiv-.02){float d=bas+.012-p.y,ech=i==2||suiv<0.?1.:.45;vec2 w=vec2(p.x-f.x,.22)/(d+.10*ech);
   vec2 cr=vec2(p.x-f.x,(p.y-bas)*2.6);float rr=length(cr);
   float a=fbm(vec2(w.x*5.,w.y*5.5+T*.42)+S.zw*9.),b=fbm(vec2(atan(cr.x,-cr.y)*2.2,rr*15./(1.+rr*1.2)-T*.75)+3.);
   vec2 m=vec2(p.x+(a-.47)*.09,2.*bas-p.y+.25+(a-.47)*.22);vec3 re=texture(TL,vec2(m.x,1.-min(m.y,H-.05)/H)).rgb;
   vec3 k=mix(e0,re,.42)+e1*.12;float v=.18+.55*(a-.3)+.42*(b-.42)*exp(-rr*1.3);k=mix(k,rampe(v+.20),.55);
   float t=smoothstep(.565,.63,a*.55+b*.5+.10*exp(-rr*3.));k=mix(k,e2,t*.70*exp(-rr*.9));
   float ec=smoothstep(.61,.70,fbm(vec2(w.x*9.+T*.1,w.y*11.+T*.7)));k+=e3*ec*.45*smoothstep(.05,.3,d);
   float mo=smoothstep(.30,.72,fbm(vec2(p.x*20.,p.y*34.-T*.9))+.62-rr*(5.0/(f.y*7.+.35)));k=mix(k,e3,mo*.92);c=k;}
  /* la chute */
  float y=(f.z-p.y)/(f.z-bas);if(y>-.10&&y<1.04){float yy=clamp(y,0.,1.),lar=f.y*(1.+.16*yy+.05*sin(yy*5.+S.x*9.)),u=(p.x-f.x)/lar;
   float bd=(n(vec2(p.y*22.+T*1.6,S.x*9.+float(i)))-.5)*.16+(n(vec2(p.y*60.+T*4.,3.))-.5)*.07;float m=smoothstep(1.03,.94,abs(u)+bd);
   float s=pow(yy,.62)*(f.z-bas)*5.;float a=n(vec2(u*5.5+S.y*30.,s*.9-T*1.05)),b=n(vec2(u*15.+7.,s*1.5-T*1.9)),g=n(vec2(u*38.,s*2.0-T*2.7));
   float v=.20+a*.42+b*.30+g*.16-.06;v+=.35*smoothstep(.09,.0,abs(y+.01))*n(vec2(u*9.,T*.6));v-=.30*smoothstep(.10,.32,yy)*smoothstep(.62,.30,yy)*n(vec2(u*4.+9.,1.));v+=.42*smoothstep(.62,1.,yy);v*=.72+.28*(1.-u*u);
   float trou=smoothstep(.20,.30,b*.5+a*.55+.12*yy);vec3 k=rampe(v);c=mix(c,mix(c*.55+e0*.3,k,.35+.65*trou),m*smoothstep(-.10,-.03,y)*smoothstep(1.04,.97,y+ .05*b));}
  float br=length((p-vec2(f.x,bas+.02))*vec2(.9/(f.y*3.+.2),2.6));c+=e3*.30*exp(-br*br*5.)*(.4+.9*fbm(vec2(p.x*7.,p.y*8.-T*.22)+T*.05));}
 o=vec4(c,1.);}`;

/* flou de lumière derrière les herbes, ou eau qui scintille au loin */
const F_FLOU = GLSL + `in vec2 p;out vec4 o;uniform vec3 C[5];uniform vec4 Lu,P;uniform vec3 cl;
void main(){float y=clamp(p.y/H+(fbm(p*vec2(1.7,1.3)+S.xy*30.+T*.012)-.47)*.55,0.,.999)*4.;int i=int(y);vec3 c=mix(C[i],C[i+1],smoothstep(0.,1.,fract(y)));
 float a=fbm(p*vec2(2.6,2.1)+S.yz*50.+vec2(T*.016,-T*.01));c=mix(c,c*.45,smoothstep(.42,.62,a)*.75);c+=cl*.20*smoothstep(.50,.72,fbm(p*vec2(3.1,2.6)+S.zw*60.-T*.014));
 float d=length((p-Lu.xy)*vec2(1.,.8));c+=cl*Lu.z*(.9*exp(-d*d*5.)+.45*exp(-d*1.7));
 if(P.x>0.&&p.y<P.x){float e=P.x-p.y;vec2 w=vec2(p.x-.5,1.)/(e+.07);float fo=smoothstep(.0,.16,e);float r=(fbm(w*vec2(2.,1.)+vec2(T*.04,T*.26))-.47)*fo,r2=(fbm(w*vec2(4.6,2.2)+vec2(-T*.05,T*.45)+5.)-.47)*fo;
  float m=clamp(e/P.x+r*.5,0.,.999);c=mix(mix(C[2],cl,.35),mix(C[2],C[1],.72),smoothstep(0.,.20,m));c=mix(c,C[1],smoothstep(.15,.42,m));c=mix(c,C[0]*.85,smoothstep(.35,1.,m));c*=1.+r*1.1+r2*.6;c+=cl*Lu.z*1.5*smoothstep(-.04,.28,r+r2*.8)*exp(-abs(p.x-Lu.x+r*.3)*(5.-2.*m))*exp(-e*.6);
  for(int i=0;i<5;i++){float k=float(i),pe=5.+k*1.3,ph=T/pe+k*.37+S.x,id=floor(ph),f=fract(ph);vec2 z=h2(vec2(id,k+S.y*50.));vec2 cc=vec2(z.x*1.1-.05,z.y*P.x*.72);float pr=.30+.5*(P.x-cc.y);vec2 dd=(p-cc)*vec2(1.,2.7);float l=length(dd),R=f*.34*pr*1.6;
   float an=(sin((l-R)*170./pr)*.5+.5)*exp(-pow((l-R)*16./pr,2.))*(1.-f)*(1.-f)*smoothstep(0.,.05,f);c+=cl*an*.42*(.6+.6*dd.y/max(l,.01));}}
 c=c/(1.+.42*max(c-.35,0.));o=vec4(c,1.);}`;

const PROG = {};
function compile(nom, vs, fs) {
  const s = (t, c) => { const o = gl.createShader(t); gl.shaderSource(o, c); gl.compileShader(o); if (!gl.getShaderParameter(o, gl.COMPILE_STATUS) && !gl.isContextLost()) throw new Error(nom + ' ' + gl.getShaderInfoLog(o)); return o; };
  const p = gl.createProgram(); gl.attachShader(p, s(gl.VERTEX_SHADER, vs)); gl.attachShader(p, s(gl.FRAGMENT_SHADER, fs)); gl.linkProgram(p);
  if (!gl.getProgramParameter(p, gl.LINK_STATUS) && !gl.isContextLost()) throw new Error(nom + ' ' + gl.getProgramInfoLog(p));
  const u = {}, n = gl.getProgramParameter(p, gl.ACTIVE_UNIFORMS) || 0;
  for (let i = 0; i < n; i++) { const a = gl.getActiveUniform(p, i), b = a.name.replace('[0]', ''); u[b] = { l: gl.getUniformLocation(p, a.name), t: a.type, n: a.size }; }
  return PROG[nom] = { p, u };
}
const SRC = { nuages: [VQ, F_NUAGES], pinceau: [VQ, F_PINCEAU], touches: [V_TOUCHES, F_TOUCHES], couche: [VQ, F_COUCHE], voile: [VQ, F_VOILE], ciel: [VQ, F_CIEL], aurore: [VQ, F_AURORE], cascade: [VQ, F_CASCADE], flou: [VQ, F_FLOU] };
let quad, ruban, NV, bruit, vide;
function utilise(nom, v) {
  const g = PROG[nom] || compile(nom, ...SRC[nom]); gl.useProgram(g.p); let unite = 0;
  v = { Z: [1, 1, 0, 0], N: bruit, ...v };
  for (const k in g.u) {
    const u = g.u[k], x = v[k];
    if (u.t === gl.SAMPLER_2D) { gl.activeTexture(gl.TEXTURE0 + unite); gl.bindTexture(gl.TEXTURE_2D, x || vide); gl.uniform1i(u.l, unite++); continue; }
    if (x === undefined) continue;
    if (u.t === gl.FLOAT) u.n > 1 ? gl.uniform1fv(u.l, x) : gl.uniform1f(u.l, x);
    else if (u.t === gl.FLOAT_VEC2) gl.uniform2fv(u.l, x); else if (u.t === gl.FLOAT_VEC3) gl.uniform3fv(u.l, x.flat ? x.flat() : x); else gl.uniform4fv(u.l, x.flat ? x.flat() : x);
  }
}
function texture(w, h, src, mip) {
  const t = gl.createTexture(); gl.bindTexture(gl.TEXTURE_2D, t);
  if (src) { gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, true); gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, gl.RGBA, gl.UNSIGNED_BYTE, src); gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, false); }
  else gl.texStorage2D(gl.TEXTURE_2D, mip ? 1 + Math.floor(Math.log2(Math.max(w, h))) : 1, gl.RGBA8, w, h);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, mip ? gl.LINEAR_MIPMAP_LINEAR : gl.LINEAR); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
  gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE); return t;
}
let cadre;
function vers(t, w, h) { gl.bindFramebuffer(gl.FRAMEBUFFER, t ? cadre : null); if (t) gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.COLOR_ATTACHMENT0, gl.TEXTURE_2D, t, 0); gl.viewport(0, 0, w, h); }
function aplat() { gl.bindVertexArray(quad); gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4); }

function ouvre() {
  if (gl) return true;
  toile = document.createElement('canvas');
  try { gl = toile.getContext('webgl2', { alpha: false, antialias: false, depth: false, stencil: false, powerPreference: 'low-power', preserveDrawingBuffer: false }); } catch { gl = null; }
  if (!gl) return false;
  gl.disable(gl.DITHER);
  const tampon = d => { const b = gl.createBuffer(); gl.bindBuffer(gl.ARRAY_BUFFER, b); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(d), gl.STATIC_DRAW); return b; };
  quad = gl.createVertexArray(); gl.bindVertexArray(quad); tampon([0, 0, 1, 0, 0, 1, 1, 1]); gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
  const r = []; for (let i = 0; i <= 8; i++) r.push(i / 8, -1, i / 8, 1); NV = r.length / 2; ruban = tampon(r);
  const d = new Uint8Array(65536 * 4), a = suite(4242); for (let i = 0; i < d.length; i++) d[i] = a() * 256;
  bruit = gl.createTexture(); gl.bindTexture(gl.TEXTURE_2D, bruit); gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, 256, 256, 0, gl.RGBA, gl.UNSIGNED_BYTE, d);
  for (const [k, v] of [[gl.TEXTURE_MIN_FILTER, gl.LINEAR], [gl.TEXTURE_MAG_FILTER, gl.LINEAR], [gl.TEXTURE_WRAP_S, gl.REPEAT], [gl.TEXTURE_WRAP_T, gl.REPEAT]]) gl.texParameteri(gl.TEXTURE_2D, k, v);
  vide = texture(1, 1); cadre = gl.createFramebuffer();
  return true;
}

/* ---------- hasard et couleurs ---------- */
function suite(g) { let a = g >>> 0; return () => { a = a + 0x6D2B79F5 | 0; let t = Math.imul(a ^ a >>> 15, 1 | a); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; }; }
const hx = s => [1, 3, 5].map(i => parseInt(s.slice(i, i + 2), 16) / 255);
const pal = s => s.split(' ').map(hx);
const mel = (a, b, t) => a.map((x, i) => x + (b[i] - x) * t);
const borne = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));
const rampe = (p, t) => { t = borne(t, 0, .9999) * (p.length - 1); const i = Math.floor(t); return mel(p[i], p[i + 1], t - i); };
const css = (c, a = 1) => `rgba(${c.map(x => Math.round(borne(x) * 255)).join(',')},${a})`;

/* ---------- le carnet : on y note les touches, le moteur les peint ---------- */
class Carnet {
  constructor(r) { this.r = r; this.d = []; this.gr = r() * 1000; }
  e(a, b) { return a + (b - a) * this.r(); }
  pose(x, y, w, l, ang, col, al = 1, sorte = 0, { b = 0, so = .22, v = 0, ph = this.r(), ext = 0, z = 0 } = {}) { this.d.push(x, y, w, l, ang, b, so, v, col[0], col[1], col[2], al, sorte, ph, ext, z); }
  h(i, j) { let h = Math.imul(i | 0, 374761393) + Math.imul(j | 0, 668265263) + Math.floor(this.gr * 1e4) | 0; h = Math.imul(h ^ h >>> 13, 1274126177); return ((h ^ h >>> 16) >>> 0) / 4294967296; }
  n(x, y = 0) { const i = Math.floor(x), j = Math.floor(y); let u = x - i, v = y - j; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v); const a = this.h(i, j), b = this.h(i + 1, j), c = this.h(i, j + 1), d = this.h(i + 1, j + 1); return a + (b - a) * u + (c - a + (a - b - c + d) * u) * v; }
  f(x, y = 0) { return .55 * this.n(x, y) + .3 * this.n(x * 2.1 + 5, y * 2.1 + 9) + .15 * this.n(x * 4.3 + 11, y * 4.3 + 3); }
}
function lot(d, fixe = true) {
  const o = { n: d.length / 16, va: gl.createVertexArray(), b: gl.createBuffer() };
  gl.bindVertexArray(o.va); gl.bindBuffer(gl.ARRAY_BUFFER, ruban); gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
  gl.bindBuffer(gl.ARRAY_BUFFER, o.b); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(d), gl.STATIC_DRAW);
  for (let i = 0; i < 4; i++) { gl.enableVertexAttribArray(1 + i); gl.vertexAttribPointer(1 + i, 4, gl.FLOAT, false, 64, i * 16); gl.vertexAttribDivisor(1 + i, 1); }
  return o;
}
function peinsLot(o) { gl.bindVertexArray(o.va); gl.drawArraysInstanced(gl.TRIANGLE_STRIP, 0, NV, o.n); }
function jette(o) { gl.deleteBuffer(o.b); gl.deleteVertexArray(o.va); }

/* une couche peinte : d'abord des formes (canvas), puis des touches */
function couche(formes, d, lum, melange) {
  const c = document.createElement('canvas'); c.width = LT; c.height = HT; const x = c.getContext('2d');
  x.setTransform(LT, 0, 0, -LT, 0, HT); if (formes) formes(x);
  const src = texture(LT, HT, c), t = texture(LT, HT, null, true); vers(t, LT, HT); gl.disable(gl.BLEND);
  /* même sens que la toile 2D : la ligne 0 est en haut */
  utilise('couche', { A: src, V: [0, 0, 0, 0], T: 0, S: [0, 0, 0, 0], soleil: [0, 0, 0] }); gl.clearColor(0, 0, 0, 0); gl.clear(gl.COLOR_BUFFER_BIT); aplat();
  if (d?.length) { gl.enable(gl.BLEND); gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA); const o = lot(d); utilise('touches', { T: 0, S: [0, 0, 0, 0], vif: 0, ...lum }); peinsLot(o); jette(o); }
  gl.deleteTexture(src);
  /* on remet la ligne 0 en haut pour que toutes les couches se lisent pareil */
  const t2 = texture(LT, HT, null, true); vers(t2, LT, HT); gl.disable(gl.BLEND); gl.clear(gl.COLOR_BUFFER_BIT); utilise('couche', { A: t, V: [0, 0, 0, 0], T: 0, S: [0, 0, 0, 0], soleil: [0, 0, 0], Z: [1, 1, 0, 0] }); aplat();
  gl.deleteTexture(t); vers(null, 1, 1); gl.bindTexture(gl.TEXTURE_2D, t2); gl.generateMipmap(gl.TEXTURE_2D); return t2;
}

/* ---------- une scène ---------- */
class Scene {
  constructor(sorte, graine) { this.sorte = sorte; this.graine = graine; const r = suite(graine * 7919 + 13); this.S = [r(), r(), r(), r()]; this.t0 = 50 + r() * 900; this.t = this.t0; this.pret = false; this.tex = []; this.lots = []; this.gen = this.prepare(r); }
  *prepare(r) {
    const d = SCENES[this.sorte](r, this.S, this.graine); this.d = d; yield;
    const lum = { clair: d.clair || [1, .95, .8], sombre: d.sombre || [.02, .08, .05], cote: d.cote || 1 }; this.lum = lum;
    if (d.loin) { const c = new Carnet(r); const f = d.loin(c); yield; this.tex.push(this.loin = couche(f, c.d, lum)); yield; }
    if (d.pres) { const c = new Carnet(r); const f = d.pres(c); yield; this.tex.push(this.pres = couche(f, c.d, lum)); yield; }
    if (d.vif) { const c = new Carnet(r); d.vif(c); this.lots.push(this.herbe = lot(c.d)); yield; }
    if (d.nuages) { this.na = yield* this.nuages(this.t0); this.nb = yield* this.nuages(this.t0 + DUREE); this.ta = this.t0; this.suivant = this.nuages(this.ta + 2 * DUREE); }
    if (d.aurore) this.tex.push(this.au = texture(150, 325));
    this.pret = true;
  }
  *nuages(t) {
    const g = this.d.nuages, tmp = texture(NX, NY), fin = g.pinceau ? texture(NX, NY) : tmp, nx = 6, ny = 8;
    const u = { T: t, S: this.S, Ev: t * .012, Z: [LX, 1, X0, 0], L: g.L, B1: g.B1, B2: g.B2, O: [g.cirrus, g.aplat || 0, g.lisere ?? .25, 0], c0: g.c[0], c1: g.c[1], c2: g.c[2], c3: g.c[3], cv: g.brume };
    for (let e = 0; e < (g.pinceau ? 2 : 1); e++) for (let i = 0; i < nx * ny; i++) {
      if (this.mort) return null;
      vers(e ? fin : tmp, NX, NY); gl.disable(gl.BLEND); gl.enable(gl.SCISSOR_TEST); gl.scissor(i % nx * NX / nx, Math.floor(i / nx) * NY / ny, NX / nx, NY / ny);
      e ? utilise('pinceau', { A: tmp, ray: g.pinceau }) : utilise('nuages', u); aplat(); gl.disable(gl.SCISSOR_TEST); vers(null, 1, 1); yield;
    }
    if (fin !== tmp) gl.deleteTexture(tmp); return fin;
  }
  avance(n) { for (let i = 0; i < n && !this.pret; i++) this.gen.next(); return this.pret; }
  tout() { while (!this.pret) this.gen.next(); }
  peins(w, h, dt) {
    const d = this.d, T = this.t += dt, S = this.S;
    if (d.nuages) {
      if (this.suivant && !this.nc) { const k = dt ? 1 : 0; for (let i = 0; i < k; i++) { const s = this.suivant.next(); if (s.done) this.nc = s.value; } }
      if (T > this.ta + DUREE) { while (!this.nc) { const s = this.suivant.next(); if (s.done) this.nc = s.value; } gl.deleteTexture(this.na); this.na = this.nb; this.nb = this.nc; this.nc = null; this.ta += DUREE; this.suivant = this.nuages(this.ta + 2 * DUREE); }
    }
    const z = d.nuages ? T - this.ta : 0, k = borne(z / DUREE);
    if (this.au) { gl.disable(gl.BLEND); vers(this.au, 150, 325); utilise('aurore', { T, S, hz: d.u.P[0], ...d.aurore }); aplat(); }
    vers(null, w, h); gl.disable(gl.BLEND);
    utilise(d.fond, { T, S, TL: this.loin, NA: this.na, NB: this.nb, AU: this.au, Nt: [z * VENT / LX, (DUREE - z) * VENT / LX, k * k * (3 - 2 * k)], ...d.u }); aplat();
    gl.enable(gl.BLEND); gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
    if (this.loin && d.fond === 'ciel') { utilise('couche', { A: this.loin, T, S, V: d.air || [.002, .3, .2, 0], soleil: this.lum.clair }); aplat(); }
    if (this.pres) { utilise('couche', { A: this.pres, T, S, V: d.air2 || [.0015, .15, .1, 0], soleil: this.lum.clair }); aplat(); }
    if (this.herbe) { utilise('touches', { T, S, vif: d.souffle ?? 1, ...this.lum }); peinsLot(this.herbe); }
    if (d.voile) { utilise('voile', { T, S, ...d.voile }); aplat(); }
  }
  efface() { this.mort = true; this.tex.forEach(t => gl.deleteTexture(t)); for (const t of [this.na, this.nb, this.nc]) if (t) gl.deleteTexture(t); this.lots.forEach(jette); this.suivant = null; }
}
