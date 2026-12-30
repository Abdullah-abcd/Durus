/* Les paysages, tous dans la langue de l'océan : un ciel en dégradé, une ligne au loin noyée dans la brume, une lumière, un bas sombre.
   Tout est calculé (WebGL), aucun être vivant, aucune boucle. p : x au centre, y de 0 (bas) à 1 (haut). */
window.Paysages = (() => {
const COMMUN = `precision highp float;
uniform vec2 R;uniform float T,G,V;
float A,px,vu=1.;
float h(float n){n=fract(n*.1031);n*=n+33.33;n*=n+n;return fract(n);}
float h(vec2 p){vec3 q=fract(p.xyx*.1031);q+=dot(q,q.yzx+33.33);return fract((q.x+q.y)*q.z);}
float n(float x){float i=floor(x),f=x-i;f=f*f*f*(f*(f*6.-15.)+10.);return mix(h(i),h(i+1.),f);}
float nl(float x){float i=floor(x),f=x-i;f=mix(f,f*f*(3.-2.*f),.45);return mix(h(i),h(i+1.),f);}
float n(vec2 p){vec2 i=floor(p),f=p-i;f=f*f*f*(f*(f*6.-15.)+10.);return mix(mix(h(i),h(i+vec2(1,0)),f.x),mix(h(i+vec2(0,1)),h(i+vec2(1,1)),f.x),f.y);}
const mat2 M=mat2(1.6,1.2,-1.2,1.6);
float fbm(vec2 p){float s=.5*n(p);p=M*p+7.3;s+=.25*n(p);p=M*p+3.1;s+=.125*n(p);p=M*p+5.7;return (s+.0625*n(p))/.9375;}
float fb2(vec2 p){float s=.62*n(p);p=M*p+7.3;return s+.38*n(p);}
float mont(float x){return .60*nl(x*1.15)+.25*nl(x*2.7+9.)+.10*nl(x*6.3+4.)+.05*nl(x*14.7+2.);}
float sat(float x){return clamp(x,0.,1.);}
/* ciel : trois couleurs, l'horizon s'allume */
vec3 ciel(float y,float hz,vec3 a,vec3 b,vec3 c){float t=sat((y-hz)/(1.-hz));return mix(mix(c,b,smoothstep(0.,.46,t)),a,smoothstep(.28,1.,t));}
float astre(vec2 p,vec2 l,float r){if(vu<.5)return 0.;return smoothstep(r+px,r-px,length(p-l));}
float halo(vec2 p,vec2 l,float r){float d=max(length(p-l)-r,0.);return .42*exp(-d*22.)+.30*exp(-d*7.5)+.10*exp(-d*2.6);}
/* étoiles : rares, petites, chacune respire à son rythme */
float etoiles(vec2 p,float dens,float k){vec2 q=p*k,i=floor(q),f=q-i;float r=h(i+G);if(r>dens)return 0.;vec2 o=.2+.6*vec2(h(i+11.3),h(i+27.9));float s=h(i+5.1),d=length(f-o)/k,w=max(.00075+.0011*s*s*s,px*.62);
 return exp(-d*d/(w*w))*vu*(.25+.75*s*s)*(.72+.28*sin(T*(.35+.9*h(i+3.7))+s*40.));}
float cielEt(vec2 p){if(vu<.5)return 0.;return etoiles(p,.36,17.)+.7*etoiles(p+3.7,.34,29.);}
/* un relief lointain : sa base se perd dans la brume, sa crête prend un peu de lumière */
void relief(inout vec3 c,vec2 p,float y,float bas,vec3 haut,vec3 brume,vec3 lum,vec2 l){float a=smoothstep(px,-px,p.y-y);if(a<=0.)return;
 float k=sat((p.y-bas)/max(y-bas+.03,.02));vec3 m=mix(brume,haut,smoothstep(-.05,1.05,k));m+=lum*exp(-(y-p.y)*70.)*exp(-abs(p.x-l.x)*5.);c=mix(c,m,a);}
/* des rayons larges et doux, vers le bas seulement */
float rayons(vec2 p,vec2 l){vec2 d=p-l;float a=atan(d.x,-d.y),L=length(d);float r=.42*n(a*4.3+T*.017+G)+.34*n(a*10.-T*.026+31.)+.24*n(a*21.+T*.034+77.);return smoothstep(.27,.86,r)*1.1*smoothstep(1.30,.35,abs(a))*smoothstep(.02,.22,L)*exp(-L*1.7);}
/* des éclats sur l'eau : de petits traits couchés, qui naissent, glissent et s'éteignent ; jamais deux fois au même endroit */
float eclats(vec2 p,float hz,float lx,float larg){float d=hz-p.y;if(d<.0015)return 0.;float s=0.;
 for(int k=0;k<3;k++){float fk=float(k),v=log(d*60.+1.)*(8.+fk*2.7)+fk*.37,r=floor(v),z=(exp((r+.5-fk*.37)/(8.+fk*2.7))-1.)/60.;
  float cl=(.026+.16*z),x=(p.x-lx)/cl+h(r*7.1+fk*31.)*9.,c=floor(x),e=h(vec2(c+G*3.,r+fk*57.)),vi=.16+.22*h(vec2(r,c+9.+fk)),t=T*vi+e*17.,ti=floor(t),tf=t-ti;
  float g=h(vec2(c*3.1+ti*1.7+G,r*5.3+fk)),lo=(.10+.24*g),ox=.5+(h(vec2(ti,c+r))-.5)*(.9-2.*lo)+(tf-.5)*.05;
  float X=abs(x-c-ox)*cl,ep=.00055+.0024*z,dy=(p.y-(hz-z-(h(vec2(r,ti+c))-.5)*z*.05));
  float q=smoothstep(lo*cl,lo*cl*.35,X)*exp(-dy*dy/(ep*ep));
  float cx=((c+ox)-h(r*7.1+fk*31.)*9.)*cl/(larg*(.22+3.0*z));float vie=sin(tf*3.14159);
  s+=q*vie*vie*exp(-cx*cx)*smoothstep(.40,.75,g)*1.25*(1.-.45*sat(z*2.))*smoothstep(0.,.05,z+.012);}
 return s;}
/* le doux scintillement continu sous l'astre */
float trainee(vec2 p,float hz,float lx,float larg){float d=max(hz-p.y,0.),w=larg*(.32+2.6*d);float x=(p.x-lx)/w;float b=fb2(vec2(p.x*7./(d+.05)*.12,log(d+.012)*13.+T*.22));return exp(-x*x)*(.45+.75*b)*exp(-d*3.4);}
float houle(vec2 p,float hz){float d=max(hz-p.y,.0008);vec2 q=vec2(p.x/(d+.06)*1.3,log(d+.01)*7.);return fb2(q*vec2(1.,1.)+vec2(T*.05,T*.16))-.5;}
vec2 miroir(vec2 p,float hz,float k){float d=hz-p.y;float w=houle(p,hz);return vec2(p.x+w*d*.035*k,hz+d*.94+(w*.034+.012*sin(p.x*3.+T*.2))*smoothstep(0.,.12,d)*sqrt(d)*k);}
vec3 fini(vec3 c,vec2 p){c=max(c,0.);vec3 e=max(c-.80,0.);c=min(c,vec3(.80))+.20*(1.-exp(-e/.20));float g=h(gl_FragCoord.xy+fract(T)*61.)+h(gl_FragCoord.yx+fract(T)*37.+9.)-1.;return c+g*.8/255.;}
#define C(r,g,b) (vec3(r,g,b)/255.)
`;
/* une mer ou un lac : decor(p) au-dessus de hz, son reflet dessous */
const EAU = `
vec3 surface(vec2 p,float hz,vec2 l,vec3 profond,vec3 lum,float clair,float larg,float agite){
 float d=hz-p.y,z=sat(d/hz),px0=px;px=px0+(.0006+.026*d)*(.4+agite*.6);vu=0.;vec3 r=decor(miroir(p,hz,agite));px=px0;vu=1.;vec3 c=mix(r,profond,smoothstep(-.12,.86,z));
 c*=1.+houle(p,hz)*.16*agite*smoothstep(.0,.08,d);
 c+=lum*trainee(p,hz,l.x,larg)*clair*.34;c+=lum*eclats(p,hz,l.x,larg*1.25)*clair;
 return c;}
`;
const FIN = `void main(){A=R.x/R.y;px=.75/R.y;vec2 p=vec2(gl_FragCoord.x/R.y-.5*A,gl_FragCoord.y/R.y);vec3 c=scene(p);c*=mix(vec3(1.),TEINTE,V*smoothstep(.65,.50,p.y));gl_FragColor=vec4(fini(c,p),1.);}`;
/* derrière les sous-titres, la scène s'assombrit dans sa propre couleur (V : 1 pendant la lecture, 0 quand on regarde seulement) */
const TEINTES = { ocean: [.60, .64, .68], rose: [.52, .38, .52], phare: [.52, .52, .66], lac: [.34, .45, .50], cascade: [.42, .54, .54], aurore: [.70, .72, .74], nuages: [.46, .34, .56], desert: [.52, .36, .44], pluie: [.50, .55, .62], foret: [.36, .48, .46], neige: [.44, .46, .64], volcan: [.60, .46, .58], etoiles: [.64, .64, .76] };
/* relief en trois dimensions, vu de haut et de loin : douceur des vraies formes, sans détail */
const VOL = (pas = 56, doux = 1.7) => `
/* x : la distance ; y : la part de ciel au bord ; z : la crête frôlée avant, et w combien : les bords restent doux */
vec4 marche(vec3 o,vec3 d,float t0,float t1){float t=t0,av=t0,m=1e3,ea=1e3,f=0.,tf=t0;for(int i=0;i<${pas};i++){vec3 q=o+d*t;float e=q.y-H(q.xz);
  if(e<.0006*t){float a=av,b=t;for(int j=0;j<8;j++){float c=.5*(a+b);vec3 s=o+d*c;if(s.y<H(s.xz))b=c;else a=c;}return vec4(.5*(a+b),0.,tf,f);}
  float k=e/(t*px*${doux.toFixed(1)});m=min(m,k);if(e>ea){float g=1.-ea/(av*px*${doux.toFixed(1)});if(g>f){f=g;tf=av;}}ea=e;av=t;t+=max(e*.66,.013*t);if(t>t1)break;}return t>t1?vec4(-1.,sat(m),tf,f):vec4(t,0.,tf,f);}
vec3 normale(vec2 q,float e){return normalize(vec3(H(q-vec2(e,0))-H(q+vec2(e,0)),2.*e,H(q-vec2(0,e))-H(q+vec2(0,e))));}
`;
const S = {};
/* ---------- 1. l'océan ---------- */
S.ocean = ['L’océan', `
vec2 l(){return vec2(min(.26*A,.42),.832);}
vec3 decor(vec2 p){float hz=.5;vec3 c=ciel(p.y,hz,C(5,20,38),C(13,64,84),C(112,178,168));vec2 L=l();
 float v=fbm(vec2(p.x*1.5+T*.006,p.y*8.));c+=C(70,120,120)*smoothstep(.48,.85,v)*.20*smoothstep(.98,.6,p.y);
 c+=vec3(.95,.98,.9)*cielEt(p)*smoothstep(.56,.85,p.y);
 c+=C(255,240,208)*halo(p,L,.024)*.62;c+=C(170,220,205)*rayons(p,L)*.16;
 float x=p.x+T*.0011;
 relief(c,p,hz+.018+.082*mont(x*5.2+41.),hz,C(72,138,140),C(108,176,168),C(150,170,140)*.08,L);
 relief(c,p,hz-.004+.052*mont(x*7.4+T*.0006+12.7),hz,C(46,112,118),C(104,170,162),C(140,170,140)*.05,L);
 c=mix(c,C(132,194,182),.55*exp(-abs(p.y-hz)*46.)*(.45+.9*fb2(vec2(p.x*4.-T*.012,3.+T*.02))));
 return mix(c,C(255,244,218)*1.14,astre(p,L,.0245));}
`+EAU+`vec3 scene(vec2 p){return p.y>.5?decor(p):surface(p,.5,l(),C(2,15,24),C(255,242,212),1.,.07,1.);}`];
/* ---------- 2. la mer rose, d'autres montagnes, le soleil qui se couche ---------- */
S.rose = ['Le soir sur la mer', `
vec2 l(){return vec2(-min(.31*A,.46),.638);}
vec3 decor(vec2 p){float hz=.5;vec3 c=ciel(p.y,hz,C(30,24,72),C(126,70,122),C(255,176,136));vec2 L=l();
 float v=fbm(vec2(p.x*1.3-T*.005,p.y*7.+2.)),v2=fbm(vec2(p.x*1.3-T*.005,p.y*7.+1.72));
 float k=smoothstep(.46,.74,v)*smoothstep(.54,.64,p.y)*smoothstep(1.,.74,p.y);c=mix(c,mix(C(120,66,122),C(255,170,140),sat(.5+(v-v2)*5.)),k*.55);
 c+=vec3(1.)*cielEt(p)*smoothstep(.74,.96,p.y)*.8;
 c+=C(255,180,120)*halo(p,L,.03)*.55;
 c=mix(c,C(255,240,208)*1.14,astre(p,L,.031));float x=p.x+T*.0009;
 relief(c,p,hz-.02+.19*pow(mont(x*2.6+5.3),1.35)*smoothstep(-.12,.2,p.x),hz,C(132,74,122),C(236,146,132),C(255,170,120)*.25,L);
 relief(c,p,hz-.012+.10*mont(x*4.6+T*.0006+71.)*smoothstep(-.06,.26,p.x),hz,C(82,46,98),C(196,112,122),C(255,170,120)*.2,L);
 return mix(c,C(255,186,146),.5*exp(-abs(p.y-hz)*40.)*(.4+.9*fb2(vec2(p.x*4.+T*.012,T*.02))));}
`+EAU+`vec3 scene(vec2 p){return p.y>.5?decor(p):surface(p,.5,l(),C(20,10,34),C(255,214,164),1.05,.075,1.);}`];
/* ---------- 3. le phare au loin ---------- */
S.phare = ['Le phare', `
vec2 l(){return vec2(min(.27*A,.42),.85);}
vec2 f(){return vec2(-min(.415*A,.5),.572);}
vec3 decor(vec2 p){float hz=.5;vec3 c=ciel(p.y,hz,C(8,14,42),C(34,56,112),C(150,158,196));vec2 L=l(),F=f();
 float v=fbm(vec2(p.x*1.4+T*.006,p.y*8.+5.));c+=C(110,120,170)*smoothstep(.5,.85,v)*.22;
 c+=vec3(.95,.97,1.)*cielEt(p)*smoothstep(.58,.86,p.y);
 c+=C(225,230,255)*halo(p,L,.018)*.5;c=mix(c,C(246,244,232)*1.14,astre(p,L,.0185));
 float x=p.x+T*.0009;relief(c,p,hz+.004+.062*mont(x*5.+88.),hz,C(110,120,168),C(152,160,198),C(160,160,200)*.15,L);
 /* le faisceau tourne : long de côté, un éclat doux de face */
 float a=T*.42,co=cos(a),si=sin(a);vec2 d=p-F;float sd=sign(co)*d.x,lo=.05+.42*abs(co);
 for(int k=0;k<2;k++){float s=k==0?sd:-sd;float w=.0022+max(s,0.)*.075;float b=exp(-d.y*d.y/(w*w))*smoothstep(0.,.004,s)*exp(-s/lo*2.2)*smoothstep(.02,.4,abs(co));c+=C(255,232,180)*b*.42;}
 float ec=pow(abs(si),14.);c+=C(255,226,168)*(exp(-dot(d,d)*26000.)*(.5+.7*ec)+exp(-length(d)*34.)*(.20+.42*ec));
 /* le cap, puis la tour */
 float q=(p.x-F.x),cap=hz-.004+.036*smoothstep(.20,.0,abs(q+.035))*(.72+.4*mont(p.x*9.+3.));
 relief(c,p,cap,hz-.01,C(30,40,78),C(84,94,140),C(0,0,0),L);
 float y=p.y-hz-.024,la=mix(.0056,.0036,sat(y/.045));vec3 to=mix(C(196,192,206),C(92,96,140),smoothstep(-la,la,q));
 float t=smoothstep(px,-px,abs(q)-la)*smoothstep(px,-px,y-.043)*smoothstep(-px,px,y);c=mix(c,to,t);
 float g=smoothstep(px,-px,abs(q)-.0058)*smoothstep(px,-px,abs(y-.0436)-.0009);c=mix(c,C(38,44,80),g);
 float la2=smoothstep(px,-px,abs(q)-.0029)*smoothstep(px,-px,abs(y-.0482)-.0042);c=mix(c,C(255,240,200),la2);
 float to2=smoothstep(px,-px,abs(q)-.0042*sat((.0585-y)/.006))*step(.0522,y)*smoothstep(px,-px,y-.0585);c=mix(c,C(38,44,80),to2);
 return mix(c,C(164,172,208),.5*exp(-abs(p.y-hz)*52.)*(.35+.9*fb2(vec2(p.x*4.-T*.014,T*.02))));}
`+EAU+`vec3 scene(vec2 p){if(p.y>.5)return decor(p);vec3 c=surface(p,.5,l(),C(4,9,26),C(228,232,255),.8,.06,1.);float ec=.35+.65*pow(abs(sin(T*.42)),14.);
 return c+C(255,216,150)*(eclats(p+vec2(.9,0.),.5,f().x+.9,.03)*.8+trainee(p,.5,f().x,.022)*.3)*ec;}`];
/* ---------- 4. le lac du matin ---------- */
S.lac = ['Le lac au matin', `
vec2 l(){return vec2(.02,.60);}
float val(float x){return smoothstep(.02,.34,abs(x-.03));}
vec3 decor(vec2 p){float hz=.47;vec3 c=ciel(p.y,hz,C(38,84,122),C(112,166,176),C(255,226,170));vec2 L=l();
 float v=fbm(vec2(p.x*1.6+T*.005,p.y*7.));c=mix(c,C(255,236,206),smoothstep(.5,.86,v)*.34*smoothstep(.55,.7,p.y));
 c+=C(255,226,160)*halo(p,L,.0)*.75;
 float a=val(p.x);
 relief(c,p,hz+.02+.12*mont(p.x*3.1+22.)*(.6+.6*a)+.05*a,hz,C(120,160,166),C(248,220,170),C(255,220,150)*.35,L);
 c+=C(255,226,160)*rayons(p,vec2(L.x,L.y+.02))*.42;
 relief(c,p,hz-.01+.20*a*(.55+.7*mont(p.x*4.2+63.)),hz,C(60,112,112),C(196,196,152),C(255,220,150)*.25,L);
 relief(c,p,hz-.02+.15*smoothstep(.10,.40,abs(p.x+.01))*(.6+.6*mont(p.x*5.7+7.)),hz,C(24,70,68),C(120,146,114),C(255,220,150)*.12,L);
 float b=fbm(vec2(p.x*3.-T*.014,p.y*14.-T*.004));return mix(c,C(255,232,186),sat(exp(-abs(p.y-hz-.006)*26.)*(.25+1.1*b)*.8));}
`+EAU+`vec3 scene(vec2 p){return p.y>.47?decor(p):surface(p,.47,l(),C(5,26,30),C(255,232,180),.75,.07,.6);}`];
/* ---------- 5. la petite cascade ---------- */
S.cascade = ['La cascade', `
vec2 l(){return vec2(min(.24*A,.4),.86);}
vec3 decor(vec2 p){float hz=.47;vec3 c=ciel(p.y,hz,C(18,52,66),C(66,126,126),C(196,222,188));vec2 L=l();float cx=-min(.27*A,.42);
 float v=fbm(vec2(p.x*1.5+T*.006,p.y*6.));c=mix(c,C(210,232,206),smoothstep(.45,.9,v)*.3);
 c+=C(255,240,190)*halo(p,vec2(L.x+.02,.98),.0)*.45;
 relief(c,p,hz+.10+.14*mont(p.x*3.2+14.),hz+.02,C(92,148,142),C(160,198,172),C(255,240,190)*.06,L);
 c+=C(250,240,190)*rayons(p,vec2(L.x+.06,1.14))*.34;
 /* le plateau, la chute, la brume à son pied */
 float q=p.x-cx,pl=hz+.150+.050*mont(p.x*7.+2.)+.05*smoothstep(.02,.16,-q)-.12*smoothstep(.04,.34,q)-.016*exp(-q*q*3000.);
 relief(c,p,pl,hz,C(38,94,88),C(150,190,162),C(255,240,190)*.12,L);
 float y=max((pl-p.y)/(pl-hz),0.),w=.0085+.007*y;float f=smoothstep(w,w*.35,abs(q+.0016*sin(y*5.)))*smoothstep(px,-px*2.,p.y-pl);
 float s=n(vec2(q*520.+3.*n(y*3.),(sqrt(y+.05))*13.-T*1.25))*.6+n(vec2(q*260.,sqrt(y+.05)*7.-T*.8))*.4;
 c=mix(c,mix(C(176,214,204),C(246,252,240),s),f*(.55+.4*s));
 relief(c,p,hz+.004+.05*mont(p.x*8.+51.)*smoothstep(.02,.13,abs(q))+.045*smoothstep(.12,.36,q),hz,C(20,66,62),C(110,156,134),C(0,0,0),L);
 float b=fbm(vec2(q*7.-T*.02,p.y*9.-T*.05));c=mix(c,C(224,240,222),sat(exp(-q*q*180.)*exp(-max(p.y-hz,0.)*22.)*(.45+.9*b)));
 return mix(c,C(200,224,196),sat(exp(-abs(p.y-hz)*36.)*(.1+.9*fb2(vec2(p.x*4.-T*.015,T*.02)))*.6));}
`+EAU+`vec3 scene(vec2 p){if(p.y>.47)return decor(p);float cx=-min(.27*A,.42);return surface(p,.47,l(),C(4,24,26),C(240,248,220),.55,.06,1.)+C(226,244,230)*(eclats(p+vec2(.7,0.),.47,cx+.7,.05)*.6+trainee(p,.47,cx,.04)*.25);}`];
/* ---------- 6. l'aurore ---------- */
S.aurore = ['L’aurore boréale', `
vec2 l(){return vec2(-.02,.7);}
vec3 rideau(vec2 p,float k){float x=p.x*1.25+k*3.1,w=.10*(fb2(vec2(x*1.6+T*.018,T*.022+k*9.))-.5)+.05*sin(x*2.3+T*.05+k);
 float b=.63+k*.085+w*1.6+p.x*(.16-.2*k),y=p.y-b;float r=n(vec2(x*16.+w*60.+T*.07,T*.11+k*5.))*.6+n(vec2(x*41.+w*130.-T*.05,T*.16))*.4;
 float f=smoothstep(-.022,.012,y)*exp(-max(y,0.)*(6.5+4.*r))*(.35+.85*r);float e=.35+.9*n(vec2(x*1.7-T*.03,T*.03+k*3.));
 return mix(C(88,255,186),C(126,96,235),smoothstep(.02,.26,y))*f*e;}
vec3 decor(vec2 p){float hz=.47;vec3 c=ciel(p.y,hz,C(5,10,32),C(10,36,66),C(46,112,118));
 c+=vec3(.92,.97,1.)*cielEt(p)*smoothstep(.53,.8,p.y);
 c+=rideau(p,0.)*.80+rideau(p,1.)*.52;float x=p.x;
 relief(c,p,hz+.02+.13*mont(x*3.7+30.),hz,C(38,84,106),C(70,138,138),C(90,220,170)*.18,l());
 relief(c,p,hz-.005+.085*mont(x*5.6+57.),hz,C(16,46,66),C(52,112,116),C(90,220,170)*.08,l());
 return mix(c,C(88,158,150),.5*exp(-abs(p.y-hz)*46.)*(.4+.9*fb2(vec2(p.x*4.-T*.012,T*.02))));}
`+EAU+`vec3 scene(vec2 p){return p.y>.47?decor(p):surface(p,.47,l(),C(3,12,22),C(150,255,214),.42,.10,.7);}`];
/* ---------- 7. la mer de nuages ---------- */
S.nuages = ['La mer de nuages', `
vec2 l(){return vec2(min(.22*A,.36),.668);}
float bo(vec2 q){return abs(2.*n(q)-1.);}
float H(vec2 q){return .34*n(q*.30+vec2(3.,T*.006))+.30*bo(q*.62+vec2(T*.010,5.))+.16*bo(q*1.45+vec2(9.,T*.018))+.05*bo(q*3.1-T*.02);}
`+VOL(66, 14)+`
vec3 ton(vec3 o,vec3 d,float tt,vec3 br){vec3 q=o+d*tt,N=normale(q.xz,.06+.014*tt);float li=smoothstep(-.25,.85,dot(N,normalize(vec3(.62,.36,.72)))),cr=smoothstep(.10,.60,q.y);
 vec3 m=mix(C(112,88,148),C(255,216,192),sat(li*.72+cr*.38));m=mix(m,C(26,24,62),smoothstep(8.5,2.4,tt)*.90);float f=1.-exp(-tt*.11);return mix(m,br,mix(f*f,1.,smoothstep(14.,36.,tt)));}
vec3 scene(vec2 v0){float hz=.56;vec2 p=vec2(v0.x,max(v0.y,hz));vec3 c=ciel(p.y,hz,C(34,44,104),C(142,106,160),C(255,204,164));vec2 L=l();
 float v=fbm(vec2(p.x*1.2+T*.004,p.y*8.+7.));c=mix(c,C(255,204,184),smoothstep(.5,.85,v)*.4*smoothstep(.98,.7,p.y));
 c+=vec3(1.)*cielEt(p)*smoothstep(.8,1.,p.y)*.7;
 c+=C(255,196,140)*halo(p,L,.028)*.6;c=mix(c,C(255,246,222)*1.14,astre(p,L,.0285));
 vec3 br=mix(c,C(250,204,172),.7);float pic=hz-.03+.17*exp(-pow(abs(p.x+.25*A)*7.5,1.25))+.03*mont(p.x*9.+4.),pc=hz-.02+.075*exp(-pow(abs(p.x-.02)*10.,1.3))+.02*mont(p.x*11.);
 relief(c,p,pc,hz-.01,C(170,122,158),C(246,190,166),C(255,190,150)*.1,L);
 relief(c,p,pic,hz-.01,C(112,86,142),C(236,176,164),C(255,190,150)*.15,L);
 p=v0;vec3 o=vec3(2.+T*.012,2.05,T*.016),d=normalize(vec3(p.x,p.y-hz,.95));
 if(p.y<hz+.03){vec4 t=marche(o,d,1.2,44.);vec3 m=t.x>0.?ton(o,d,t.x,br):br;m=mix(m,ton(o,d,t.z,br),t.w*smoothstep(.0,.5,t.x-t.z));
 c=mix(c,m,max(smoothstep(hz+.004,hz-.004,p.y),t.x>0.?1.:1.-t.y));}
 return mix(c,C(255,212,180),.6*exp(-abs(p.y-hz)*30.)*(.3+.9*fb2(vec2(p.x*3.-T*.015,T*.02))));}`];
/* ---------- 8. le désert, le vent ---------- */
S.desert = ['Le désert au vent', `
vec2 l(){return vec2(min(.25*A,.4),.70);}
float H(vec2 q){q.x+=.35*sin(q.y*.55+1.)+.2*sin(q.y*1.3);float a=q.x*.62+q.y*.34+.8*n(q*.42+4.);float s=fract(a),d=s<.70?smoothstep(0.,1.,s/.70):1.-smoothstep(0.,1.,(s-.70)/.30);
 return .30*d*(.35+.9*n(q*.33+9.))+.22*n(q*.25+2.);}
`+VOL(64)+`
vec3 ton(vec3 o,vec3 d,float tt,vec3 br){vec3 q=o+d*tt,N=normale(q.xz,.012+.004*tt);float li=smoothstep(-.12,.75,dot(N,normalize(vec3(.75,.34,.75))));
 vec3 m=mix(C(92,44,66),C(244,154,98),li);m=mix(m,C(40,20,46),smoothstep(3.6,.9,tt)*.75);float f=1.-exp(-tt*.13);return mix(m,br,mix(f*f,1.,smoothstep(12.,26.,tt)));}
vec3 scene(vec2 v0){float hz=.55;vec2 p=vec2(v0.x,max(v0.y,hz));vec3 c=ciel(p.y,hz-.02,C(38,28,74),C(148,80,104),C(255,190,132));vec2 L=l();
 float v=fbm(vec2(p.x*1.2+T*.005,p.y*9.));c=mix(c,C(255,178,140),smoothstep(.5,.85,v)*.35*smoothstep(.98,.7,p.y));
 c+=vec3(1.)*cielEt(p)*smoothstep(.76,.98,p.y)*.8;
 c+=C(255,190,130)*halo(p,L,.028)*.55;c=mix(c,C(255,240,206)*1.14,astre(p,L,.0285));
 relief(c,p,hz-.004+.032*n(p.x*6.+3.)+.02*n(p.x*13.),hz-.01,C(206,122,108),C(246,176,130),C(255,200,140)*.1,L);
 p=v0;vec3 br=c;vec3 o=vec3(1.7+T*.006,1.02,T*.010),d=normalize(vec3(p.x,p.y-hz,.92));
 if(p.y<hz+.03){vec4 t=marche(o,d,.6,30.);vec3 m=t.x>0.?ton(o,d,t.x,br):br;m=mix(m,ton(o,d,t.z,br),t.w*smoothstep(.05,.3,t.x-t.z));
 c=mix(c,m,max(smoothstep(hz+.004,hz-.004,p.y),t.x>0.?1.:1.-t.y));}
 /* le sable que le vent emporte : des voiles couchés, à peine visibles */
 float e=fbm(vec2(p.x*2.2-T*.16,(p.y-.1*p.x)*26.+n(p.x*3.-T*.2)*1.5)),w=smoothstep(.52,.86,e)*smoothstep(.16,.44,p.y)*smoothstep(hz+.03,hz-.05,p.y);
 return mix(c,C(255,204,154),w*.36*(.5+.7*n(T*.13)));}`];
/* ---------- 9. la pluie sur l'eau ---------- */
S.pluie = ['La pluie sur le lac', `
vec2 l(){return vec2(min(.16*A,.3),.62);}
vec3 decor(vec2 p){float hz=.5;vec3 c=ciel(p.y,hz,C(28,42,60),C(72,98,120),C(188,204,206));vec2 L=l();
 float v=fbm(vec2(p.x*1.7+T*.010,p.y*5.-T*.002)),v2=fbm(vec2(p.x*1.7+T*.010,p.y*5.-.22-T*.002));
 c=mix(c,mix(C(40,56,78),C(176,194,204),sat(.42+(v-v2)*3.)),smoothstep(.34,.72,v)*.62*smoothstep(.55,.72,p.y));
 c+=C(236,232,206)*(halo(p,L,.0)*.42+rayons(p,vec2(L.x+.05,1.1))*.24);
 relief(c,p,hz+.012+.13*mont(p.x*3.3+T*.0003+19.),hz,C(112,138,152),C(176,194,198),C(230,230,210)*.1,L);
 relief(c,p,hz-.006+.085*mont(p.x*5.+44.),hz,C(66,92,110),C(156,176,184),C(230,230,210)*.06,L);
 return mix(c,C(186,202,204),.75*exp(-abs(p.y-hz)*32.)*(.4+.9*fb2(vec2(p.x*3.-T*.016,T*.02))));}
`+EAU+`
float hz2(float z,float e,float r,float k){return z*(1.+(e-.5)*.05);}
float rond(vec2 p){float d=.5-p.y;if(d<.004)return 0.;float s=0.;
 for(int k=0;k<4;k++){float fk=float(k),v=log(d*24.+1.)*2.6+fk*.25,r=floor(v),z=(exp((r+.5-fk*.25)/2.6)-1.)/24.,cl=.07+.52*z;
  float u=p.x/cl+h(r*7.+fk*31.)*9.,c=floor(u),e=h(vec2(c+fk*57.,r)),t=T*(.32+.16*e)+e*13.,ti=floor(t),tf=t-ti;
  vec2 g=vec2(c+ti*1.7,r*5.3+fk+ti);float ra=.40*sqrt(tf)*(.6+.4*h(g+3.)),ox=.5+(h(g)-.5)*.2;vec2 w=vec2(u-c-ox,(hz2(z,h(g+1.),r,fk)-d)/(cl*.26));float l=length(w),ep=.020+.022*tf;
  float a=exp(-pow((l-ra)/ep,2.))-.55*exp(-pow((l-ra*.84)/ep,2.))+.55*exp(-pow((l-ra*.58)/ep,2.))*smoothstep(.12,.3,tf);
  s+=a*pow(1.-tf,1.5)*smoothstep(0.,.06,tf)*step(.35,h(g+4.))*smoothstep(.004,.05,z);}
 return s;}
vec3 scene(vec2 p){vec3 c=p.y>.5?decor(p):surface(p,.5,l(),C(10,22,34),C(224,232,226),.5,.10,.8)+C(196,216,222)*rond(p)*.24;
 for(int k=0;k<3;k++){float fk=float(k),z=70.+fk*46.;vec2 q=vec2((p.x+p.y*.055)*z+fk*9.,p.y*(3.2+fk)+T*(2.9-fk*.45));float i=floor(q.x);q.y+=h(i+fk*71.)*31.;float j=floor(q.y),fy=q.y-j,fx=q.x-i-.5-(h(vec2(i,j))-.5)*.5;
  c+=C(210,224,232)*exp(-fx*fx*z*.9)*smoothstep(.0,.3,fy)*smoothstep(.52,.3,fy)*step(.70,h(vec2(j,i+3.)))*(.085-.02*fk);}
 return c;}`];
/* ---------- 10. la forêt au loin, le soleil entre les brumes ---------- */
S.foret = ['La forêt et ses rayons', `
vec2 l(){return vec2(min(.24*A,.4),.90);}
/* la cime des sapins, vue de très loin : fine, serrée, jamais deux pareils */
float sapins(float x,float k){float s=.30;for(int j=0;j<4;j++){float fj=float(j),u=x*k*(1.+.31*fj)+fj*19.3,i=floor(u);for(int o=-1;o<2;o++){float c=i+float(o),e=h(c+fj*7.),cx=c+.5+(h(c+3.3+fj)-.5)*.7,d=abs(u-cx)/(.42+.24*e);s=max(s,(.55+.70*e*e)*(1.-d*(.75+.25*d)));}}return s;}
void bois(inout vec3 c,vec2 p,float y,float k,float ht,float bas,vec3 a,vec3 b){float s=y+ht*sapins(p.x+k*.37,k),e=max(px,.0009);c=mix(c,mix(b,a,smoothstep(bas,y+.004,p.y)),smoothstep(e,-e,p.y-s));}
vec3 decor(vec2 p){float hz=.47;vec2 L=l();vec3 c=ciel(p.y,hz,C(30,78,92),C(108,158,144),C(244,228,172));
 float v=fbm(vec2(p.x*1.5+T*.006,p.y*6.));c=mix(c,C(236,236,204),smoothstep(.45,.9,v)*.26);
 c+=C(255,238,180)*halo(p,vec2(L.x,.97),.0)*.35;vec3 br=C(238,226,174);
 relief(c,p,hz+.075+.13*mont(p.x*3.+17.),hz+.01,C(116,162,146),br,C(255,230,160)*.05,L);
 bois(c,p,hz+.020+.115*smoothstep(.75,.15,abs(p.x-.12)*2.2)*(.55+.6*n(p.x*4.3+5.)),118.,.0100,hz,C(66,120,108),C(196,204,154));
 float b=fbm(vec2(p.x*2.6-T*.013,p.y*11.-T*.004));c=mix(c,br,sat(exp(-pow((p.y-hz-.052)*22.,2.))*(b*1.6-.38))*.75);
 c+=C(255,232,160)*rayons(p,vec2(L.x+.10,1.16))*.60;
 bois(c,p,hz+.004+.060*smoothstep(.10,.34,abs(p.x-.05))*(.6+.7*n(p.x*5.+21.)),104.,.0135,hz-.01,C(24,76,72),C(116,156,122));
 b=fbm(vec2(p.x*3.+T*.012,p.y*16.));return mix(c,C(232,228,182),sat(exp(-abs(p.y-hz-.003)*42.)*(.15+1.*b)*.85));}
`+EAU+`vec3 scene(vec2 p){return p.y>.47?decor(p):surface(p,.47,l(),C(4,26,28),C(255,240,190),.6,.08,.7);}`];
/* ---------- 11. la neige ---------- */
S.neige = ['La neige', `
vec2 l(){return vec2(-min(.25*A,.4),.80);}
float H(vec2 q){return .62*n(q*.42+3.)+.20*n(q*.9+7.)+.03*n(q*2.3);}
`+VOL(76)+`
vec3 ton(vec3 o,vec3 d,float tt,vec3 br){vec3 q=o+d*tt,N=normale(q.xz,.03+.004*tt);float li=smoothstep(-.15,.80,dot(N,normalize(vec3(-.8,.32,.45))));
 vec3 m=mix(C(70,86,142),C(226,222,240),li);m=mix(m,C(20,28,62),smoothstep(4.6,1.,tt)*.80);float f=1.-exp(-tt*.16);return mix(m,br,mix(f*f,1.,smoothstep(9.,20.,tt)));}
vec3 scene(vec2 v0){float hz=.52;vec2 p=vec2(v0.x,max(v0.y,hz-.03)),L=l();vec3 c=ciel(p.y,hz,C(22,34,74),C(84,104,154),C(226,204,214));
 float v=fbm(vec2(p.x*1.5+T*.007,p.y*6.));c=mix(c,C(196,190,220),smoothstep(.42,.85,v)*.34);
 c+=vec3(1.)*cielEt(p)*smoothstep(.74,.98,p.y)*.5;
 c+=C(236,236,255)*halo(p,L,.02)*.45;c=mix(c,C(250,246,240)*1.14,astre(p,L,.0205));
 relief(c,p,hz+.02+.20*mont(p.x*2.9+36.),hz-.02,C(142,150,192),C(216,200,216),C(255,230,230)*.05,L);
 relief(c,p,hz-.01+.10*mont(p.x*4.6+13.),hz-.03,C(110,122,170),C(204,194,214),C(255,230,230)*.03,L);
 p=v0;vec3 br=mix(c,C(218,204,218),.8);vec3 o=vec3(.2+T*.004,1.12,T*.006),d=normalize(vec3(p.x,p.y-hz-.01,.95));
 if(p.y<hz+.03){vec4 t=marche(o,d,.5,26.);vec3 m=t.x>0.?ton(o,d,t.x,br):br;m=mix(m,ton(o,d,t.z,br),t.w*smoothstep(.05,.3,t.x-t.z));
 c=mix(c,m,max(smoothstep(hz-.02,hz-.03,p.y),t.x>0.?1.:1.-t.y));}
 c=mix(c,C(220,206,220),.5*exp(-abs(p.y-hz+.02)*24.)*(.4+.9*fb2(vec2(p.x*3.-T*.02,T*.02))));
 for(int k=0;k<5;k++){float fk=float(k),z=9.+fk*6.;vec2 q=vec2(p.x+.022*sin(T*.23+p.y*4.+fk*2.)+T*.006*(1.+.3*fk),p.y+T*(.052-.006*fk))*z+fk*13.7,i=floor(q),f=q-i;float e=h(i+fk*3.);vec2 oo=.25+.5*vec2(h(i+1.7),h(i+8.3));
  float r=(.026+.03*e),dd=length(f-oo);c=mix(c,C(248,248,255),smoothstep(r*1.7,0.,dd)*step(e,.42)*(.70-.10*fk));}
 return c;}`];
/* ---------- 12. le volcan au loin ---------- */
S.volcan = ['Le volcan au loin', `
vec2 l(){return vec2(-min(.24*A,.36),.635);}
vec3 decor(vec2 p){float hz=.5;vec2 L=l();vec3 c=ciel(p.y,hz,C(16,16,44),C(66,40,88),C(222,124,112));
 c+=vec3(1.)*cielEt(p)*smoothstep(.62,.9,p.y)*.9;float pu=.80+.35*n(T*.17);
 /* le panache monte et s'étire, éclairé par-dessous */
 vec2 q=p-L;float y=max(q.y,0.),ax=.95*pow(y,1.55)+.05*(n(y*7.-T*.10)-.5)*smoothstep(0.,.12,y),la=.011+.20*y;
 float b=fbm(vec2((q.x-ax)*9./(1.+3.*y),y*8.-T*.055)),f=exp(-pow((q.x-ax)/la,2.))*smoothstep(-.004,.02,q.y)*exp(-y*5.2);
 float fu=sat(f*(.10+1.5*b*b*1.6));c=mix(c,mix(C(96,62,98),C(255,150,96),exp(-y*15.)*pu),fu*.85);
 c+=C(255,120,64)*(.40*exp(-length(q)*18.)+.16*exp(-length(q)*6.))*pu;
 float x=p.x+T*.0003,co=L.y-hz-.004,dx=abs(p.x-L.x);float cone=hz+(co+.006)*exp(-pow(max(dx-.012,0.)*6.4,.92))+.006*mont(p.x*16.)*smoothstep(.01,.05,dx)-.004*exp(-dx*dx*9000.);
 relief(c,p,cone,hz,C(70,42,84),C(200,110,112),C(255,130,70)*.55*pu*exp(-dx*22.),L);
 relief(c,p,hz-.006+.05*mont(x*6.+15.),hz,C(48,30,68),C(166,90,104),C(0,0,0),L);
 return mix(c,C(230,138,120),.5*exp(-abs(p.y-hz)*44.)*(.4+.9*fb2(vec2(p.x*4.-T*.012,T*.02))));}
`+EAU+`vec3 scene(vec2 p){return p.y>.5?decor(p):surface(p,.5,l(),C(12,8,26),C(255,170,110),.95,.055,1.);}`];
/* ---------- 13. les étoiles ---------- */
S.etoiles = ['La nuit étoilée', `
vec2 l(){return vec2(.0,.7);}
vec3 decor(vec2 p){float hz=.46;vec3 c=ciel(p.y,hz,C(7,9,34),C(24,34,88),C(120,110,170));
 vec2 q=mat2(.80,.60,-.60,.80)*(p-vec2(.02,.75));float la=q.y;q.x+=T*.0006;
 float b=fbm(q*vec2(4.,9.)+3.),v=exp(-la*la*42.);float dk=smoothstep(.45,.75,fbm(q*vec2(5.,16.)+21.))*exp(-la*la*190.);
 c+=(C(120,110,210)*.50*(.35+b)+C(255,180,190)*.24*exp(-la*la*170.)*b*1.6)*v*(1.-.62*dk)*smoothstep(.48,.7,p.y);
 vec2 s=mat2(.9992,.04,-.04,.9992)*p;float vis=smoothstep(.50,.68,p.y);
 c+=C(235,240,255)*(cielEt(s)*1.15+.75*etoiles(s+1.3,.55,43.)*(.35+v)+.55*etoiles(s+7.3,.7,64.)*v)*vis;
 /* une étoile filante, de temps en temps, jamais au même endroit */
 float t=T/17.,ti=floor(t),tf=(t-ti)*17.-9.*h(ti+2.);if(tf>0.&&tf<1.3){vec2 a=vec2((h(ti)-.35)*A,.80+.17*h(ti+5.)),u=normalize(vec2(-.86,-.36-.2*h(ti+8.)));float tr=.30*(1.-pow(1.-tf/1.3,2.));vec2 w=p-a;float lo=dot(w,u),lg=.10;float tt=sat((lo-tr+lg)/lg)*step(lo,tr);float dd=abs(dot(w,vec2(-u.y,u.x)));c+=vec3(1.)*tt*tt*exp(-pow(dd/max(.0011*tt,px),2.))*sin(tf/1.3*3.1416)*.85;}
 relief(c,p,hz+.012+.11*mont(p.x*3.5+T*.0002+91.),hz,C(58,60,118),C(130,120,176),C(0,0,0),l());
 relief(c,p,hz-.006+.07*mont(p.x*5.4+25.),hz,C(30,34,80),C(100,96,154),C(0,0,0),l());
 return mix(c,C(142,130,184),.5*exp(-abs(p.y-hz)*44.)*(.4+.9*fb2(vec2(p.x*4.-T*.012,T*.02))));}
`+EAU+`vec3 scene(vec2 p){return p.y>.46?decor(p):surface(p,.46,l(),C(5,7,26),C(210,214,255),.38,.17,.55);}`];
const LISTE = Object.keys(S);
return { LISTE, NOMS: Object.fromEntries(LISTE.map(k => [k, S[k][0]])), code: k => COMMUN + S[k][1] + FIN.replace('TEINTE', `vec3(${TEINTES[k].map(x => x.toFixed(2))})`) };
})();
