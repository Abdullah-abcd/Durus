/* Six styles à essayer, tous nés de l'océan : même ciel doux, même ligne noyée au loin, mais une lumière, un air et une matière à chacun.
   Chaque lieu dessine sa scène ; peintre.js y ajoute ensuite la vraie lumière qui déborde (bloom), les rayons et l'étalonnage du style. */
window.Styles = (() => {
const OUTILS = `
/* des sapins : pointe fine, branches irrégulières, jamais deux pareils */
float pins(vec2 p,float by,float k,float ht,float s){float u=p.x*k,m=0.;for(int o=-1;o<2;o++){float c=floor(u)+float(o),e=h(c*1.7+s),x0=(c+.5+(h(c+s+3.)-.5)*.7)/k,H=ht*(.5+.65*e),b=by+(h(c+s+8.)-.5)*ht*.18,t=(p.y-b)/H;if(t>1.||t<-.4)continue;
 float x=p.x-x0,sd=x<0.?3.:9.,z=t*(8.+5.*e)+n(vec2(t*6.,c+sd))*.9,br=1.-fract(z);float w=H*(.004+.19*pow(max(1.-t,0.),.85)*(.50+.55*br)*(.8+.4*n(vec2(p.y*90.,c+sd))));m=max(m,smoothstep(px*1.6,-px*1.6,abs(x)-w));}return m;}
/* un grand arbre : des boules de feuillage qui prennent la lumière ; x : la part cachée, y : la lumière */
vec2 arbre(vec2 q,vec2 lum){vec2 r=vec2(0.);float tr=.030+.05*pow(sat(1.-q.y/.45),3.)+.006*sin(q.y*30.);float cx=.05*sin(q.y*5.)*q.y;
 float t=smoothstep(.012,-.008,abs(q.x-cx)-tr)*step(-.05,q.y)*step(q.y,.62);r=vec2(t,.02);
 float w1=.13*(fbm(q*11.+3.)-.5)+.045*(n(q*52.)-.5);
 for(int i=0;i<30;i++){float f=float(i),a=h(f*3.1+2.)*6.283,d=sqrt(h(f*1.3+5.));vec2 c=vec2(cos(a)*d*.47,.80+sin(a)*d*.25-.16*cos(a)*cos(a)*d*d);c.y+=.10*(.5-f/30.);float R=.085+.075*h(f+9.);vec2 g=q-c;float e=length(g)-R+w1;if(e>.05)continue;float k=smoothstep(.016,-.016,e);
  float li=sat(.36+.34*dot(g/R,lum)+.62*dot(q-vec2(0.,.80),lum)+1.5*w1+.25*(n(q*30.+f)-.5));r=vec2(max(r.x,k),mix(r.y,max(li,.06),r.x<.02?1.:k*.92));}
 return r;}
float bande(vec2 p,float y,float e,float k){return exp(-pow((p.y-y)/e,2.))*sat(fbm(vec2(p.x*k-T*.014,p.y*k*4.5-T*.005))*1.7-.35);}
`;
const FINS = `void main(){A=R.x/R.y;px=.75/R.y;vec2 p=vec2(gl_FragCoord.x/R.y-.5*A,gl_FragCoord.y/R.y);vec3 c=clamp(scene(p)*.625,0.,1.);float g=h(gl_FragCoord.xy+fract(T)*61.)+h(gl_FragCoord.yx+fract(T)*37.+9.)-1.;gl_FragColor=vec4(c+g*.7/255.,1.);}`;

/* seuil : à partir d'où la lumière déborde ; b1, b2 : débordement proche, lointain ; ray : rayons ; ton : l'étalonnage */
const S = {
brume: { nom: 'Brume et rayons', court: 'Brume', seuil: .50, b1: .14, b2: .24, ray: [1.25, 1.12, .78], teinte: [.50, .56, .56],
 ton: `float g=dot(c,vec3(.3,.6,.1));c=mix(vec3(g),c,.86)*.93;`,
 lieux: {
 foret: ['La forêt', [.24, .70], `
void troncs(inout vec3 c,vec2 p,float k,float s,float w,vec3 bas,vec3 haut,float bx){float u=p.x*k+s;for(int o=-1;o<2;o++){float i=floor(u)+float(o),e=h(i+s*3.1);if(e<.22)continue;float x0=(i+.5+(h(i+s+5.)-.5)*.75-s)/k;float x=p.x-x0-(h(i+2.)-.5)*.10*(p.y-.4)-.006*sin(p.y*9.+i*4.)-.003*(n(vec2(p.y*22.,i))-.5);
  float r=w*(.55+.8*e)*(1.15-.55*p.y)*(1.+1.1*exp(-max(p.y-.44,0.)*26.));float a=smoothstep(px*2.,-px*2.,abs(x)-r);float rim=smoothstep(-r,r,x*sign(l().x-x0));vec3 m=mix(bas,haut,smoothstep(.45,1.,p.y)*.6)*(.82+.5*rim*rim);c=mix(c,m,a);}}
float feuil(vec2 p,float k,float b,float s){float f=fbm(p*vec2(k,k*1.15)+s+vec2(T*.004,0.));f+=.22*(n(p*k*7.+s)-.5)+.16*(n(p*k*17.+s)-.5);return smoothstep(-.10,.20,f-b+(p.y-.80)*1.1+.35*abs(p.x-.10)*1.);}
vec3 decor(vec2 p){vec2 L=l();vec3 c=mix(C(126,152,138),C(56,90,90),smoothstep(.45,1.05,p.y));c+=C(255,236,184)*(.40*exp(-dot(p-L,p-L)*60.)+.24*exp(-length(p-L)*6.));
 c=mix(c,C(112,146,136),.55*feuil(p,7.,.60,3.));troncs(c,p,15.,3.7,.0050,C(104,132,120),C(74,106,102),0.);
 c=mix(c,C(188,204,178),.42*bande(p,.50,.08,3.));troncs(c,p,9.,21.3,.0085,C(66,94,88),C(44,72,72),0.);
 c=mix(c,C(60,92,88),.85*feuil(p,6.,.66,11.));c=mix(c,C(180,198,174),.62*bande(p,.46,.09,2.6));
 relief(c,p,.45+.035*n(p.x*7.+2.)+.05*smoothstep(.05,.3,abs(p.x-.05)),.42,C(58,86,80),C(120,146,130),vec3(0.),L);
 troncs(c,p,4.6,40.45,.0165,C(34,56,56),C(20,38,42),0.);c=mix(c,C(16,34,38),.94*feuil(p,5.,.80,31.));
 return mix(c,C(178,194,168),.75*exp(-abs(p.y-.43)*24.)*(.3+fb2(vec2(p.x*4.-T*.02,T*.02))));}
`, `vec3 scene(vec2 p){return p.y>.42?decor(p):surface(p,.42,l(),C(8,22,24),C(255,240,200),.45,.09,.55);}`],
 vallee: ['La vallée', [.27, .86], `
vec3 decor(vec2 p){vec2 L=l();vec3 c=ciel(p.y,.42,C(62,92,100),C(112,138,136),C(186,194,168));c=mix(c,C(206,214,198),.5*smoothstep(.4,.8,fbm(vec2(p.x*2.+T*.006,p.y*5.))));c+=C(255,240,200)*(.36*exp(-dot(p-L,p-L)*90.)+.20*exp(-length(p-L)*5.));vec3 br=C(182,192,170);
 relief(c,p,.60+.17*mont(p.x*2.6+31.),.56,C(140,164,160),br,C(255,240,200)*.10,L);c=mix(c,br,.85*bande(p,.61,.045,3.));
 for(int i=0;i<4;i++){float f=float(i),y=.575-.058*f+(.10+.012*f)*(mont(p.x*(2.6+f*.35)+f*17.3+4.)-.35)+(mod(f,2.)<.5?1.:-1.)*p.x*(.16+.05*f),ht=.018+.013*f;vec3 m=mix(C(112,142,138),C(14,34,38),f/3.);float a=max(smoothstep(px,-px,p.y-y),pins(p,y-.003,72.-13.*f,ht,f*31.));a=max(a,pins(p+vec2(.011,0.),y-.006,55.-9.*f,ht*1.15,f*13.+7.));
  float k=smoothstep(y-.075-.02*f,y+ht*.8,p.y);c=mix(c,mix(mix(br,m,.22+.2*f),m,k),a);c=mix(c,br,(.80-.13*f)*bande(p,y-.055,.032,3.2-.3*f));}
 return c;}
`, `vec3 scene(vec2 p){vec3 c=decor(p);return mix(c,C(10,24,28),smoothstep(.36,.05,p.y)*.85);}`],
 falaises: ['Les falaises', [.25, .72], `
float mur(vec2 p,float x0,float s){return p.x*s-x0+.030*(mont(p.y*6.+x0*40.)-.5)+.012*(nl(p.y*34.+x0*9.)-.5);}
void roche(inout vec3 c,vec2 p,float x0,float s,float top,float pente,vec3 a,vec3 b){float d=mur(p,x0,s),y=top+.05*(mont(p.x*9.+x0*31.)-.5)+min(d,.12)*pente;float m=smoothstep(px*2.,-px*2.,p.y-y)*smoothstep(-px*2.,px*2.,d+(.5-p.y)*.10+.05*exp(-(p.y-.45)*24.));
 float r=fbm(vec2(p.x*26.+p.y*5.,p.y*7.)+x0*20.);vec3 q=mix(b,a*(.78+.45*r),smoothstep(.45,.70,p.y)*.75+.2);q=mix(q,a*1.25+.05,.5*smoothstep(y-.022,y,p.y));c=mix(c,q,m);}
vec3 decor(vec2 p){vec2 L=l();vec3 c=ciel(p.y,.45,C(50,80,92),C(108,134,136),C(188,194,168));c=mix(c,C(206,214,200),.5*smoothstep(.4,.8,fbm(vec2(p.x*2.-T*.007,p.y*6.+3.))));c+=C(255,238,196)*(.42*exp(-dot(p-L,p-L)*120.)+.22*exp(-length(p-L)*5.5));vec3 br=C(170,182,166);
 roche(c,p,-.06,-1.,.60,.35,C(118,142,142),br);c=mix(c,br,.7*bande(p,.53,.06,3.));
 roche(c,p,.045,-1.,.68,.45,C(94,122,124),C(168,184,172));c=mix(c,br,.75*bande(p,.50,.05,3.));
 roche(c,p,.150,1.,.60,.40,C(72,100,104),C(150,168,158));roche(c,p,.125,-1.,.83,.9,C(34,58,64),C(116,138,132));
 return mix(c,br,.85*exp(-abs(p.y-.455)*30.)*(.3+fb2(vec2(p.x*4.-T*.02,T*.02))));}
`, `vec3 scene(vec2 p){return p.y>.45?decor(p):surface(p,.45,l(),C(8,24,28),C(255,240,204),.7,.09,1.);}`] } },

or: { nom: 'Heure dorée', court: 'Doré', seuil: .74, b1: .42, b2: .72, ray: [.50, .28, .10], teinte: [.60, .47, .44],
 ton: `c=mix(c,c*vec3(1.06,.90,.74),.85*(1.-smoothstep(.55,.95,c.b)));`,
 lieux: {
 mer: ['La mer', [.27, .675], `
vec3 decor(vec2 p){vec2 L=l();vec3 c=ciel(p.y,.5,C(92,46,62),C(214,108,58),C(255,196,96));float v=fbm(vec2(p.x*1.4-T*.005,p.y*9.+2.)),v2=fbm(vec2(p.x*1.4-T*.005,p.y*9.+1.7));c=mix(c,mix(C(150,66,62),C(255,196,112),sat(.5+(v-v2)*5.)),.62*smoothstep(.44,.72,v)*smoothstep(.55,.68,p.y));
 c+=C(255,190,90)*(.55*exp(-dot(p-L,p-L)*60.)+.25*exp(-length(p-L)*4.));c=mix(c,C(255,248,222)*1.5,astre(p,L,.040));
 relief(c,p,.488+.14*mont(p.x*3.+7.)*smoothstep(.12,-.2,p.x),.5,C(150,66,52),C(236,140,76),C(255,190,90)*.3,L);relief(c,p,.488+.075*mont(p.x*5.4+27.)*smoothstep(.02,-.18,p.x),.5,C(88,36,42),C(196,96,60),C(255,190,90)*.2,L);
 return mix(c,C(255,202,112),.6*exp(-abs(p.y-.5)*38.));}
`, `vec3 scene(vec2 p){return p.y>.5?decor(p):surface(p,.5,l(),C(46,16,20),C(255,216,130),1.45,.12,1.);}`],
 prairie: ['Les herbes', [-.30, .675], `
float herbe(vec2 p,float k,float by,float ht,float s){float u=p.x*k+s,m=0.;for(int o=-3;o<4;o++){float i=floor(u)+float(o),e=h(i+s),H=ht*(.45+.75*e)*(.7+.6*n(i*.13+s)),b=by,t=(p.y-b)/H;if(t<0.||t>1.)continue;float v=.35*(n(vec2(i/k*5.-T*.35,s))-.3)+.5*(h(i+s+4.)-.5);float x=(u-i-.5-(h(i+s+7.)-.5)*.6)/k-v*H*t*t;float w=ht*.017*(1.-t*t)*(.7+.6*e);if(e>.62)w=max(w,ht*.026*smoothstep(.62,.72,t)*smoothstep(1.,.86,t)*(.7+.5*n(vec2(p.y*300.,i))));m=max(m,smoothstep(px*2.+ht*.010,-px*2.-ht*.010,abs(x)-w)*smoothstep(0.,.45,t));}return m;}
vec3 scene(vec2 p){vec2 L=l();vec3 c=ciel(p.y,.5,C(96,74,84),C(222,140,78),C(255,208,118));float v=fbm(vec2(p.x*1.6+T*.005,p.y*7.)),v2=fbm(vec2(p.x*1.6+T*.005,p.y*7.-.3));c=mix(c,mix(C(190,106,84),C(255,214,150),sat(.5+(v-v2)*4.)),.6*smoothstep(.42,.72,v)*smoothstep(.55,.7,p.y));
 c+=C(255,196,96)*(.6*exp(-dot(p-L,p-L)*50.)+.3*exp(-length(p-L)*3.6));c=mix(c,C(255,248,222)*1.5,astre(p,L,.042));vec3 br=C(255,196,106);
 relief(c,p,.50+.11*mont(p.x*2.7+61.),.48,C(204,122,74),br,C(255,200,110)*.2,L);relief(c,p,.465+.09*mont(p.x*3.4+15.)+.05*p.x,.43,C(156,88,48),br,C(255,200,110)*.2,L);
 float y=.45+.018*sin(p.x*7.+1.);vec3 pre=mix(C(196,118,40),C(74,36,20),smoothstep(.44,.26,p.y));pre*=.75+.5*fbm(vec2(p.x*20./(.62-p.y),p.y*60.));pre+=C(255,180,80)*.45*exp(-pow((p.x-L.x)*3.6,2.))*smoothstep(.2,.45,p.y);c=mix(c,pre,smoothstep(.004,-.004,p.y-y));
 for(int i=0;i<4;i++){float f=float(i),a=herbe(p,120.-22.*f,.395-.062*f,.075+.030*f,f*37.+2.);vec3 m=mix(C(226,146,52),C(46,20,16),(f+.6)/3.6);m+=C(255,190,90)*(.42-.08*f)*exp(-dot(p-L,p-L)*18.)*smoothstep(.3-.08*f,.48,p.y);c=mix(c,m,a);c=mix(c,mix(C(170,96,36),C(40,18,16),f/3.),.75*smoothstep(.425-.062*f,.35-.062*f,p.y));}
 for(int k=0;k<3;k++){float fk=float(k),z=7.+fk*4.;vec2 q=vec2(p.x+.03*sin(T*.2+p.y*5.+fk),p.y-T*.008*(1.+fk*.3))*z+fk*11.3,i=floor(q);float e=h(i+fk);vec2 o=.25+.5*vec2(h(i+1.7),h(i+8.3));c+=C(255,206,120)*step(e,.4)*smoothstep(.06,.0,length(q-i-o))*(.35+.35*sin(T*.7+e*50.))*smoothstep(.2,.4,p.y)*smoothstep(.85,.6,p.y);}
 return mix(c,C(30,12,14),.8*smoothstep(.30,.05,p.y));}
`, ''],
 riviere: ['La rivière', [.28, .685], `
vec3 cl(vec2 p){vec2 L=l();vec3 c=ciel(p.y,.5,C(84,62,92),C(224,130,82),C(255,206,118));float v=fbm(vec2(p.x*1.5+T*.005+4.,p.y*8.)),v2=fbm(vec2(p.x*1.5+T*.005+4.,p.y*8.-.3));c=mix(c,mix(C(176,88,84),C(255,206,136),sat(.5+(v-v2)*5.)),.65*smoothstep(.42,.70,v)*smoothstep(.54,.7,p.y));c+=C(255,190,92)*(.6*exp(-dot(p-L,p-L)*55.)+.28*exp(-length(p-L)*4.));return mix(c,C(255,248,222)*1.5,astre(p,L,.036));}
vec3 scene(vec2 p){vec2 L=l();vec3 c=cl(p),br=C(255,198,108);relief(c,p,.52+.13*mont(p.x*2.9+83.),.5,C(178,96,76),br,C(255,200,110)*.25,L);relief(c,p,.495+.075*mont(p.x*4.2+37.),.47,C(136,70,46),C(246,172,92),C(255,200,110)*.2,L);
 float hz=.505,d=hz-p.y;if(d>0.){float z=.05/(d+.012),x=p.x*z*3.2;vec3 t=mix(C(70,40,20),C(214,136,50),smoothstep(.2,3.2,z));float g=fbm(vec2(x*2.2,z*7.))-.5;t*=1.+g*.9;t+=C(255,190,90)*.4*exp(-pow((p.x-L.x)*3.5,2.))*smoothstep(.22,.0,d);
  float m=.55*sin(z*3.1+.6)+.30*sin(z*6.7+2.)+L.x*z*2.2,w=(.34+.14*sin(z*4.3))+.05*(fbm(vec2(z*14.,sign(x-m)))-.5),e=abs(x-m)-w,s=smoothstep(.02*z+.01,-.02*z-.01,e);
  px=.004;vu=0.;vec3 re=cl(vec2(p.x+houle(p,hz)*.02,hz+d*1.25+.045+houle(p,hz)*.03))*mix(.98,.55,smoothstep(.0,.36,d));px=.75/R.y;vu=1.;re+=C(255,226,150)*eclats(p,hz,L.x,.12)*.9;t*=1.-.55*exp(-max(e,0.)*14.)*smoothstep(.0,.05,d);c=mix(t,re,s);
  for(int i=0;i<3;i++){float f=float(i),yy=.475-.040*f-.02*f*f,sd=mod(f,2.)<.5?-1.:1.;float bu=yy+(.016+.012*f)*smoothstep(.0,.12,p.x*sd-.02-.03*f)*(1.+1.4*fbm(vec2(p.x*(34.-6.*f)+f*9.,f)));float a=smoothstep(px*2.,-px*2.,p.y-bu)*smoothstep(yy-.024,yy,p.y)*smoothstep(.02+.03*f,.06+.03*f,p.x*sd);c=mix(c,mix(C(156,84,34),C(52,26,16),f/2.)+C(255,180,80)*.35*exp(-(bu-p.y)*160.),a);}
 }
 c=mix(c,br,.65*exp(-abs(p.y-hz)*30.)*(.4+.8*fb2(vec2(p.x*4.-T*.012,T*.02))));return mix(c,C(34,14,18),.75*smoothstep(.34,.04,p.y));}
`, ''] } },

cosy: { nom: 'Nuit cosy', court: 'Cosy', seuil: .34, b1: .95, b2: 1.0, ray: [0, 0, 0], teinte: [.66, .62, .66],
 ton: `c+=vec3(.012,.008,.02);`,
 lieux: {
 lanternes: ['Les lanternes', [.2, .9], `
vec3 lamp(vec2 p,float hz,float refl){vec3 c=vec3(0.);for(int i=0;i<16;i++){float f=float(i),z=pow(h(f*2.3+1.),1.8),d=.010+.15*z,s=.0045+.024*z,x=(h(f*5.7+3.)-.5)*A*1.15+.012*sin(T*.10+f*2.),y=hz-d+s*.10*sin(T*.6+f);
  float fl=.85+.15*sin(T*1.3+f*7.)*sin(T*.77+f*3.);vec2 q=(p-vec2(x,y))/s;if(refl<.5){float w=.42+.10*q.y;float a=smoothstep(.12,-.12,length(max(abs(q-vec2(0.,.62))-vec2(w-.22,.38),0.))-.22);vec3 m=mix(C(255,214,130)*1.5,C(238,112,40),sat(length((q-vec2(0.,.38))*vec2(1.3,1.))));c=mix(c,m*fl,a);c+=C(255,150,60)*.40*fl*exp(-length(q-vec2(0.,.5))*1.15);}
  else{float dy=y-p.y;if(dy>0.){float xx=(p.x-x+houle(p*vec2(1.,1.),hz)*.05*sqrt(dy))/s;c+=C(255,156,64)*fl*.62*exp(-xx*xx*2.6)*exp(-dy/s*.42)*(.45+.9*fb2(vec2(xx*.5,dy/s*3.6-T*.5)));}}}return c;}
vec3 decor(vec2 p){vec3 c=ciel(p.y,.5,C(12,16,48),C(34,40,92),C(96,82,128));c+=C(120,100,170)*.22*smoothstep(.45,.8,fbm(vec2(p.x*1.6+T*.005,p.y*6.)));c+=vec3(1.)*cielEt(p)*smoothstep(.56,.8,p.y);
 for(int i=0;i<9;i++){float f=float(i),e=h(f*3.7+20.),s=.004+.010*e*e;vec2 o=vec2((h(f*2.9+7.)-.5)*A+.02*sin(T*.07+f),.60+.36*fract(h(f+31.)+T*.0025*(.5+e)));vec2 q=(p-o)/s;float a=smoothstep(.16,-.16,length(max(abs(q)-vec2(.20+.12*q.y,.36),0.))-.24);if(vu<.5)a*=.25;c=mix(c,mix(C(255,206,120)*1.3,C(232,110,44),sat(.5+q.y*.6)),a);c+=C(255,140,60)*.26*exp(-length(q)*1.1);}
 relief(c,p,.515+.12*mont(p.x*3.+45.),.5,C(42,42,92),C(100,80,120),C(0,0,0),l());relief(c,p,.50+.07*mont(p.x*5.+71.),.49,C(22,24,58),C(74,58,92),C(0,0,0),l());
 return mix(c,C(150,104,120),.6*exp(-abs(p.y-.5)*40.)*(.3+fb2(vec2(p.x*4.-T*.02,T*.02))));}
`, `vec3 scene(vec2 p){vec3 c=p.y>.5?decor(p):surface(p,.5,l(),C(8,9,30),C(255,190,120),.0,.1,.9)+lamp(p,.5,1.);vec3 g=lamp(p,.5,0.);return mix(c,g,sat(max(g.r-.25,0.)*2.2))+g*.55*(1.-sat(max(g.r-.25,0.)*2.2));}`],
 village: ['Le village', [.2, .9], `
/* une maison : un toit doux, une ou deux fenêtres allumées */
void maison(inout vec3 c,vec2 p,vec2 o,float s,float e){vec2 q=(p-o)/s;if(abs(q.x)>1.3||q.y<-.6||q.y>1.9)return;float w=.62+.25*e,ht=.55+.35*h(e*91.),r=.07*sin(q.x*7.+e*9.)*.3;float ed=.035+px/s;
 float mu=smoothstep(ed,-ed,max(abs(q.x)-w,q.y-ht-.05));float to=smoothstep(ed,-ed,max(abs(q.x)-(w+.16)*(1.-(q.y-ht)/.72)+.02,ht-q.y+r));
 vec3 m=mix(C(74,50,66),C(44,38,70),sat(q.y*1.2));c=mix(c,m,mu);c=mix(c,mix(C(34,32,66),C(74,74,122),sat((q.y-ht)*1.4)),to);
 for(int k=0;k<2;k++){float f=float(k);if(h(e*37.+f*5.)<.18)continue;vec2 g=q-vec2((f-.5)*w*1.0,ht*.52);float a=smoothstep(ed*1.6,-ed*1.6,max(abs(g.x)-.13,abs(g.y)-.17));vec3 fe=mix(C(255,206,122),C(255,166,76),h(e*17.+f));c=mix(c,fe*1.35,a);c+=C(255,140,58)*.30*exp(-length(g)*3.2)*mu;}}
vec3 decor(vec2 p){vec3 c=ciel(p.y,.47,C(12,18,48),C(38,48,98),C(112,98,142));c+=C(130,110,170)*.25*smoothstep(.45,.8,fbm(vec2(p.x*1.6+T*.005,p.y*6.+2.)));c+=vec3(1.)*cielEt(p)*smoothstep(.62,.85,p.y);
 relief(c,p,.56+.19*mont(p.x*2.6+52.),.5,C(52,56,108),C(112,94,140),C(0,0,0),l());
 float co=.485+.115*smoothstep(-.16,.20,p.x+.03*sin(p.x*20.));relief(c,p,co+.03*mont(p.x*9.),.45,C(26,28,60),C(66,52,82),C(0,0,0),l());c=mix(c,C(18,22,50),pins(p,co+.018,44.,.050,5.)*.95);
 for(int i=0;i<17;i++){float f=float(i),ra=floor(f/5.),x=-.185+.092*mod(f,5.)+.046*mod(ra,2.)+(h(f+3.)-.5)*.035,y=.462+(3.-ra)*.030*smoothstep(-.22,.12,x)*1.1+.006*h(f)+(3.-ra)*.004;if(ra>2.5&&x<-.02)continue;maison(c,p,vec2(x,y),.026+.004*h(f+8.),h(f*1.9+4.));if(mod(f,3.)<1.)c=mix(c,C(16,20,44),pins(p-vec2(x+.030,0.),y-.004,18.,.050,f*3.));}
 c+=C(255,140,70)*.13*exp(-pow((p.y-.50)*13.,2.));c=mix(c,C(196,132,126),.42*bande(p,.475,.022,4.));return c;}
`, `vec3 scene(vec2 p){p.y+=.035;if(p.y>.455)return decor(p);vec3 c=surface(p,.455,l(),C(8,10,30),C(255,190,120),.0,.1,.8);float d=.455-p.y;for(int i=0;i<9;i++){float f=float(i),x=-.20+.05*f+.014*sin(f*5.),w=.006+.03*d,g=(p.x-x+houle(p,.455)*.03)/w;c+=C(255,150,64)*(.35+.3*h(f))*exp(-g*g)*exp(-d*(9.+8.*h(f+4.)))*(.25+1.1*fb2(vec2(p.x*30.,log(d+.012)*13.+T*.3+f)));}return c;}`],
 cabane: ['La cabane', [-.05, .5], `
vec3 decor(vec2 p){vec3 c=ciel(p.y,.45,C(14,22,56),C(44,60,112),C(118,118,164));c+=C(130,130,190)*.25*smoothstep(.45,.8,fbm(vec2(p.x*1.6+T*.006,p.y*6.+9.)));c+=vec3(1.)*cielEt(p)*smoothstep(.62,.85,p.y);
 relief(c,p,.60+.17*mont(p.x*2.8+12.),.52,C(70,82,136),C(118,118,164),vec3(0.),l());float y1=.525+.03*sin(p.x*9.+2.);
 c=mix(c,C(64,76,126),pins(p,y1,38.,.085,3.));c=mix(c,C(104,108,154),.6*bande(p,.55,.04,3.));c=mix(c,C(34,44,84),pins(p,y1-.012,24.,.125,17.));c=mix(c,C(22,30,64),pins(p,y1-.03,15.,.165,29.)*(1.-smoothstep(.20,.10,abs(p.x+.03))*.999));
 return c;}
vec3 scene(vec2 p){p.y+=.055;vec3 c=decor(p);vec2 o=vec2(-.045,.490);float y=.500+.022*sin(p.x*8.+.6)+.012*n(p.x*13.)-.03*smoothstep(.0,.3,p.x);
 vec2 q=(p-o)/.046;float ed=.02;
 /* le sol de neige, puis la cabane posée dedans */
 float so=smoothstep(.003,-.003,p.y-y);float cr=.5+.5*fbm(vec2(p.x*7.+p.y*9.,p.y*22.));vec3 ne=mix(C(26,34,76),C(120,134,190),sat((p.y-.22)*3.2)*cr);
 float dl=length((p-o-vec2(0.,-.034))*vec2(1.,2.1));ne+=C(255,140,60)*(.62*exp(-dl*dl*150.)+.20*exp(-dl*9.));c=mix(c,ne,so);
 float mu=smoothstep(ed,-ed,max(abs(q.x)-.86,abs(q.y-.25)-.55));vec3 bo=mix(C(110,62,48),C(62,40,54),sat(q.y+.2));c=mix(c,bo,mu);
 float tw=1.22-(q.y-.72)*.98,to=smoothstep(ed,-ed,max(abs(q.x)-tw,abs(q.y-1.20)-.52+.05*cos(q.x*2.)));float nb=.88+.10*n(q.x*3.+4.)+.03*sin(q.x*9.);c=mix(c,mix(C(48,36,54),mix(C(120,132,190),C(196,204,238),sat(q.y-.8)),smoothstep(nb-.05,nb+.05,q.y)),to);
 float ch=smoothstep(ed,-ed,max(abs(q.x-.55)-.13,abs(q.y-1.55)-.34));c=mix(c,q.y>1.80?C(200,208,240):C(66,48,62),ch);
 for(int k=0;k<2;k++){vec2 g=q-vec2(-.46+.92*float(k),.28);float a=smoothstep(ed*1.5,-ed*1.5,max(abs(g.x)-.20,abs(g.y)-.24));a*=1.-.65*smoothstep(.035,.015,min(abs(g.x),abs(g.y)));c=mix(c,C(255,200,108)*1.55,a);c+=C(255,140,56)*.35*exp(-length(g)*3.)*(1.-a);}
 {vec2 g=q-vec2(0.,.10);float a=smoothstep(ed,-ed,max(abs(g.x)-.17,abs(g.y)-.42));c=mix(c,C(92,48,38),a);}
 for(int k=0;k<5;k++){float f=float(k);vec2 g=q-vec2(.55+.05*f*sin(T*.3+f)+.16*f,1.98+.34*f+.05*sin(T*.4+f*2.));float r=.16+.09*f;c=mix(c,C(168,150,176),.17*exp(-dot(g,g)/(r*r)));}
 float d=smoothstep(.003,-.003,p.y-(.44+.03*sin(p.x*10.+3.)-.05*smoothstep(-.1,.2,-p.x)));c=mix(c,c*vec3(.62,.62,.74),d*.6);
 {float g=pins(p-vec2(.035,0.),.33,4.3,.30,8.);c=mix(c,mix(C(10,15,40),C(22,32,72),smoothstep(.36,.6,p.y)),g);float y2=.385+.02*sin(p.x*11.+1.)+.012*n(p.x*9.+4.);c=mix(c,mix(C(16,22,56),C(58,70,126),smoothstep(.06,.0,y2-p.y)),smoothstep(.003,-.003,p.y-y2));}
 for(int k=0;k<4;k++){float fk=float(k),z=9.+fk*7.;vec2 g=vec2(p.x+.022*sin(T*.23+p.y*4.+fk*2.),p.y+T*(.036-.005*fk))*z+fk*13.7,i=floor(g);float e=h(i+fk*3.);vec2 oo=.25+.5*vec2(h(i+1.7),h(i+8.3));c=mix(c,C(226,226,250),smoothstep(.075,0.,length(g-i-oo))*step(e,.42)*(.6-.1*fk));}
 return mix(c,C(8,12,32),.8*smoothstep(.40,.08,p.y));}
`, ''] } },

pastel: { nom: 'Aube pastel', court: 'Pastel', seuil: .80, b1: .28, b2: .36, ray: [.16, .10, .12], teinte: [.66, .54, .70],
 ton: `c*=vec3(.955,.93,.965);`,
 lieux: {
 lac: ['Le lac', [.22, .60], `
void cime(inout vec3 c,vec2 p,float y,float bas,vec3 om,vec3 lu,vec3 br,float s){float a=smoothstep(px*1.5,-px*1.5,p.y-y);if(a<=0.)return;float d=y-p.y;vec2 g=vec2(p.x*8.+s,d*8.);g+=.5*fb2(g*1.3);float r=1.5*(abs(fbm(g)-.5)-abs(fbm(g+vec2(-.12,.10))-.5))+1.1*(fbm(g*1.7+4.)-fbm(g*1.7+4.+vec2(-.14,.10)));vec3 m=mix(om,lu,smoothstep(-.14,.16,r));float nei=smoothstep(.10,.02,d+.05*(nl(p.x*24.+s)-.5)+.03*r);m=mix(m,mix(C(186,170,222),C(255,226,226),smoothstep(-.12,.14,r)),nei*.9);c=mix(c,mix(m,br,smoothstep(y-bas,0.,p.y-bas)*.95),a);}
vec3 decor(vec2 p){vec2 L=l();vec3 c=ciel(p.y,.47,C(150,164,222),C(222,186,226),C(255,214,206));float v=fbm(vec2(p.x*1.5+T*.005,p.y*6.)),v2=fbm(vec2(p.x*1.5+T*.005,p.y*6.-.3));c=mix(c,mix(C(210,170,220),C(255,232,224),sat(.5+(v-v2)*4.)),.7*smoothstep(.40,.68,v)*smoothstep(.52,.7,p.y));c+=C(255,220,190)*.35*exp(-dot(p-L,p-L)*30.);vec3 br=C(255,212,212);
 cime(c,p,.55+.23*mont(p.x*3.3+9.6),.47,C(150,136,200),C(244,184,200),br,3.);c=mix(c,br,.75*bande(p,.53,.035,3.));
 relief(c,p,.488+.075*mont(p.x*5.+31.),.46,C(140,130,190),C(236,190,212),C(255,220,210)*.1,L);c=mix(c,C(122,116,176),.85*pins(p,.474+.02*sin(p.x*9.)*smoothstep(.0,.2,abs(p.x)),46.,.034,4.)*smoothstep(.03,.12,abs(p.x-.03)));
 return mix(c,C(255,222,218),.7*exp(-abs(p.y-.472)*38.)*(.3+fb2(vec2(p.x*4.-T*.015,T*.02))));}
`, `vec3 scene(vec2 p){return p.y>.47?decor(p):surface(p,.47,l(),C(92,86,150),C(255,232,220),.6,.10,.6);}`],
 arbre: ['L’arbre', [-.28, .66], `
vec3 decor(vec2 p){vec2 L=l();vec3 c=ciel(p.y,.45,C(158,190,226),C(214,206,234),C(255,226,214));float v=fbm(vec2(p.x*1.5-T*.005,p.y*6.+4.)),v2=fbm(vec2(p.x*1.5-T*.005,p.y*6.+3.7));c=mix(c,mix(C(206,190,228),C(255,240,234),sat(.5+(v-v2)*4.)),.65*smoothstep(.40,.68,v)*smoothstep(.5,.7,p.y));c+=C(255,226,196)*.35*exp(-dot(p-L,p-L)*26.);
 relief(c,p,.47+.12*mont(p.x*3.+77.),.45,C(178,172,216),C(250,214,218),C(255,230,220)*.1,L);relief(c,p,.462+.05*mont(p.x*5.+13.),.45,C(150,158,202),C(236,206,220),vec3(0.),L);c=mix(c,C(255,226,222),.7*bande(p,.475,.03,3.));
 vec2 o=vec2(.085,.468);float il=.452+.032*smoothstep(.17,.0,abs(p.x-o.x-.01))+.004*n(p.x*60.);vec3 he=mix(C(128,150,150),C(196,214,176),smoothstep(.45,.485,p.y));he=mix(he,C(246,188,212),.55*smoothstep(.5,.75,fb2(p*vec2(70.,150.))));
 vec2 q=(p-o)/.255;q.x+=.010*sin(T*.5+q.y*3.)*q.y;vec2 a=arbre(q,normalize(vec2(-.7,.6)));vec3 f=mix(C(188,130,184),C(250,176,204),smoothstep(.1,.5,a.y));f=mix(f,C(255,232,232),smoothstep(.45,.95,a.y));if(a.y<.05&&a.x>.0)f=C(116,88,116);c=mix(c,f,a.x);c=mix(c,he,smoothstep(px*2.,-px*2.,p.y-il));return c;}
`, `vec3 scene(vec2 p){vec3 c=p.y>.45?decor(p):surface(p,.45,l(),C(84,92,148),C(255,236,226),.45,.12,.55);
 for(int k=0;k<3;k++){float fk=float(k),z=8.+fk*5.;vec2 g=vec2(p.x+T*.010+.03*sin(T*.3+p.y*6.+fk*2.),p.y+T*(.022-.003*fk))*z+fk*13.7,i=floor(g);float e=h(i+fk*3.);vec2 o=g-i-.25-.5*vec2(h(i+1.7),h(i+8.3));float an=T*.6+e*30.;o=mat2(cos(an),sin(an),-sin(an),cos(an))*o;c=mix(c,C(255,214,226),smoothstep(.055,.02,length(o*vec2(1.,1.9)))*step(e,.34)*(.85-.15*fk));}return c;}`],
 plage: ['La plage', [.29, .69], `
vec3 decor(vec2 p){vec2 L=l();vec3 c=ciel(p.y,.54,C(122,154,212),C(200,172,216),C(250,204,192));float v=fbm(vec2(p.x*1.5-T*.005,p.y*7.+14.)),v2=fbm(vec2(p.x*1.5-T*.005,p.y*7.+13.7));c=mix(c,mix(C(204,176,222),C(255,234,222),sat(.5+(v-v2)*4.)),.7*smoothstep(.42,.68,v)*smoothstep(.57,.72,p.y));c+=C(255,220,180)*(.22*exp(-dot(p-L,p-L)*50.));c=mix(c,C(255,250,236)*1.35,astre(p,L,.024));
 relief(c,p,.525+.11*mont(p.x*3.4+5.)*smoothstep(.10,-.2,p.x),.54,C(176,158,208),C(248,206,212),C(255,220,210)*.1,L);return mix(c,C(255,226,214),.6*exp(-abs(p.y-.54)*36.));}
`, `float bord(float x,float k){return .335+.10*x+.022*sin(x*8.+k*2.+1.)+.010*n(x*19.+k*7.)+.018*sin(T*.32+k*2.1);}
vec3 scene(vec2 p){if(p.y>.54)return decor(p);vec3 c=surface(p,.54,l(),C(84,150,178),C(255,238,222),.5,.09,.9);
 for(int k=0;k<4;k++){float f=float(k),d=.028+.030*f,t=fract(T*.045+f*.25),y=.515-.13*t*t+.05*p.x*t+.006*n(p.x*14.+f*9.),w=.0008+.006*t;float e=p.y-y;c+=vec3(1.,.95,.96)*.42*exp(-e*e/(w*w))*sin(t*3.14)*(.3+.9*n(vec2(p.x*30.+f*5.,T*.2)));c-=vec3(.10,.07,.04)*exp(-pow((e-w*1.8)/(w*1.6),2.))*sin(t*3.14);}
 float b=bord(p.x,0.),s=smoothstep(.002,-.002,p.y-b);vu=0.;vec3 mo=decor(vec2(p.x,.54+(.54-p.y)*.95))*.80+C(30,16,20);vu=1.;vec3 sa=mix(C(226,192,190),C(164,130,160),smoothstep(.34,.1,p.y));sa*=.97+.06*n(p*vec2(300.,420.));float se=smoothstep(.03,.11,b-p.y+.02*fb2(p*14.));c=mix(c,mix(mo,sa,se),s);
 float e=p.y-b;float ec=smoothstep(.30,.62,fbm(p*vec2(38.,60.)+vec2(T*.03,0.)));c=mix(c,vec3(1.,.97,.97),(exp(-e*e/.0000095)+.62*ec*smoothstep(.042,.0,e)*step(0.,e))*.92);c*=1.-.14*exp(-pow((e+.006)/.004,2.));
 return mix(c,C(70,56,100),.6*smoothstep(.30,.02,p.y));}`] } },

pluie: { nom: 'Pluie sur la vitre', court: 'Pluie', seuil: 0, b1: 0, b2: 0, ray: [0, 0, 0], teinte: [.66, .68, .74], vitre: 1,
 ton: ``,
 lieux: {
 ville: ['La ville', [.2, .7], `
vec3 scene(vec2 p){vec3 c=mix(C(24,30,60),C(58,66,112),smoothstep(.9,.45,p.y));c=mix(c,C(16,20,42),smoothstep(.40,.1,p.y));c+=C(255,130,80)*.20*exp(-pow((p.y-.50)*6.,2.));
 for(int i=0;i<30;i++){float f=float(i),e=h(f*2.7+1.),g=h(f*4.1+6.);vec2 o=vec2((h(f*3.3+2.)-.5)*A*1.2,.50+(g-.42)*.36*(.4+e));float r=.016+.030*e*e,d=length(p-o);vec3 k=e<.45?C(255,166,80):e<.65?C(255,110,84):e<.85?C(96,176,220):C(255,214,150);float tw=.8+.2*sin(T*.5+f*3.);c+=k*tw*(.45+.5*h(f+8.))*smoothstep(r+.003,r-.003,d)*(.75+.35*smoothstep(r*.5,r,d));float x=(p.x-o.x)/(r*.9);c+=k*.16*exp(-x*x)*smoothstep(.40,.30,p.y)*exp(-(.40-p.y)*6.);}
 return c;}
`, ''],
 jardin: ['Le jardin', [.24, .80], `
vec3 scene(vec2 p){vec2 L=l();vec3 c=mix(C(62,110,92),C(176,206,166),smoothstep(.35,1.,p.y));c+=C(255,240,180)*.55*exp(-dot(p-L,p-L)*26.);
 for(int i=0;i<4;i++){float f=float(i);float m=fbm(p*vec2(5.-f*.6,5.)+f*9.3+vec2(.02*sin(T*.3+f),0.));vec3 k=mix(C(128,168,112),C(20,54,46),f/3.);c=mix(c,k*(.8+.5*n(p*24.+f)),.88*smoothstep(.50,.60,m+(.62-.05*f-p.y)*.65+.45*(abs(p.x-.05)-.10)));}
 for(int i=0;i<14;i++){float f=float(i);vec2 o=vec2((h(f*3.3+12.)-.5)*A*1.1,.36+.24*h(f*1.9+3.));float r=.010+.014*h(f+2.);c=mix(c,mix(C(255,176,170),C(255,226,160),step(.55,h(f+7.))),.62*smoothstep(r+.005,r-.005,length(p-o+.004*sin(T*.4+f))));}
 return mix(c,C(10,30,28),.75*smoothstep(.40,.06,p.y));}
`, ''],
 montagne: ['Le lac', [-.22, .68], `
vec3 decor(vec2 p){vec2 L=l();vec3 c=ciel(p.y,.46,C(70,88,116),C(134,152,176),C(226,216,208));c=mix(c,mix(C(84,100,128),C(206,212,220),n(p*6.)),.55*smoothstep(.4,.7,fbm(vec2(p.x*2.+T*.01,p.y*5.))));c+=C(255,226,186)*.4*exp(-dot(p-L,p-L)*40.);
 relief(c,p,.52+.19*mont(p.x*2.7+66.),.47,C(104,124,152),C(190,196,204),vec3(0.),L);relief(c,p,.475+.12*mont(p.x*4.+18.),.45,C(56,76,102),C(140,154,170),vec3(0.),L);c=mix(c,C(36,54,74),pins(p,.462,30.,.06,3.)*smoothstep(.0,.1,p.x+.05));
 for(int i=0;i<4;i++){float f=float(i);vec2 o=vec2(-.15+.042*f,.474+.008*h(f));c+=C(255,170,80)*(1.4*smoothstep(.009,.005,length(p-o))+.35*exp(-length(p-o)*45.));}return c;}
`, `vec3 scene(vec2 p){vec3 c=p.y>.46?decor(p):surface(p,.46,l(),C(20,32,50),C(230,230,226),.5,.1,.9);float d=.46-p.y;if(d>0.)for(int i=0;i<4;i++){float x=(p.x+.15-.042*float(i))/(.007+.02*d);c+=C(255,170,84)*.6*exp(-x*x-d*9.);}return c;}`] } },

lune: { nom: 'Clair de lune', court: 'Lune', seuil: .50, b1: .30, b2: .55, ray: [.16, .24, .42], teinte: [.62, .64, .72],
 ton: `float g=dot(c,vec3(.3,.55,.15));c=mix(c,mix(vec3(.010,.022,.075),vec3(.86,.95,1.12),pow(sat(g),.88)),.55);`,
 lune: `
void lune(inout vec3 c,vec2 p,float r){if(vu<.5){vec2 g=p-l();c+=C(110,150,220)*.35*exp(-dot(g,g)*40.);return;}vec2 L=l(),q=(p-L)/r;float d=length(q);float m=smoothstep(.35,.72,fbm(q*1.5+4.));c+=C(120,160,235)*(.42*exp(-max(d-1.,0.)*1.1)+.20*exp(-max(d-1.,0.)*.35));vec3 s=mix(C(250,250,244),C(150,166,204),m*.95)*(1.02-.22*d*d)*1.06;c=mix(c,s,smoothstep(1.+px/r,1.-px/r,d));}
void nuee(inout vec3 c,vec2 p,float s,float y0,float y1,float r){vec2 q=vec2(p.x*2.1+T*.006+s,p.y*7.+s);float v=fbm(q),w=fbm(q+vec2((l().x-p.x)*1.2,(l().y-p.y)*3.4+.02)*.35);float a=smoothstep(.46,.66,v)*smoothstep(y0-.05,y0+.03,p.y)*smoothstep(y1+.06,y1-.04,p.y);float e=exp(-length(p-l())*5.);vec3 k=mix(C(14,26,64),C(178,204,250),sat(.12+(v-w)*3.4+.25*(1.-smoothstep(.46,.62,v)))*sat(e*1.8+.12));c=mix(c,k,a*.93);}
`,
 lieux: {
 mer: ['La mer', [.24, .655], `
vec3 decor(vec2 p){vec3 c=ciel(p.y,.5,C(3,8,30),C(10,28,78),C(52,92,158));c+=vec3(.9,.95,1.)*cielEt(p)*smoothstep(.6,.85,p.y);lune(c,p,.082);nuee(c,p,3.,.56,.63,0.);nuee(c,p,9.4,.80,.99,0.);
 relief(c,p,.49+.07*mont(p.x*4.+33.)*smoothstep(.05,-.2,p.x),.5,C(12,26,66),C(46,80,140),vec3(0.),l());return mix(c,C(84,126,190),.45*exp(-abs(p.y-.5)*44.));}
`, `vec3 scene(vec2 p){return p.y>.5?decor(p):surface(p,.5,l(),C(2,5,20),C(214,232,255),1.5,.13,1.15);}`],
 colline: ['L’arbre', [.22, .635], `
vec3 scene(vec2 p){vec3 c=ciel(p.y,.42,C(4,9,34),C(12,32,84),C(54,92,156));c+=vec3(.9,.95,1.)*cielEt(p)*smoothstep(.52,.75,p.y);lune(c,p,.112);nuee(c,p,21.,.84,.99,0.);
 relief(c,p,.45+.10*mont(p.x*3.+3.),.43,C(26,48,100),C(64,102,164),vec3(0.),l());c=mix(c,C(84,124,186),.7*bande(p,.462,.03,3.));relief(c,p,.43+.06*mont(p.x*4.+23.),.41,C(14,28,70),C(50,84,144),vec3(0.),l());c=mix(c,C(70,108,170),.6*bande(p,.435,.025,3.));
 vec2 o=vec2(.075,.452);float y=.395+.066*exp(-pow((p.x-.07)*4.6,2.))+.02*p.x;vec2 q=(p-o)/.215;q.x+=.008*sin(T*.45+q.y*3.)*q.y;vec2 a=arbre(q,normalize(vec2(.5,.5)));vec3 f=mix(C(2,6,22),C(44,72,130),smoothstep(.62,1.,a.y));c=mix(c,f,a.x);
 float hb=y+.003*n(p.x*150.+.5*sin(T*.5+p.x*20.))+.005*n(p.x*36.);float s=smoothstep(px*2.,-px*2.,p.y-hb);vec3 so=mix(C(3,7,24),C(24,46,98),smoothstep(.05,.0,y-p.y)*.8)+C(120,160,230)*.35*exp(-max(hb-p.y,0.)*170.)*exp(-pow((p.x-l().x)*5.,2.));c=mix(c,so,s);return c;}
`, ''],
 neige: ['Les cimes', [-.24, .71], `
void cime(inout vec3 c,vec2 p,float y,float bas,vec3 om,vec3 lu,vec3 br,float s){float a=smoothstep(px*1.5,-px*1.5,p.y-y);if(a<=0.)return;float d=y-p.y;vec2 g=vec2(p.x*8.+s,d*8.);g+=.5*fb2(g*1.3);float r=1.5*(abs(fbm(g)-.5)-abs(fbm(g+vec2(.12,.10))-.5))+1.1*(fbm(g*1.7+4.)-fbm(g*1.7+4.+vec2(.14,.10)));vec3 m=mix(om,lu,smoothstep(-.10,.24,r)*(.45+.55*smoothstep(.16,.0,d)));c=mix(c,mix(m,br,smoothstep(y-bas,0.,p.y-bas)*.9),a);}
vec3 decor(vec2 p){vec3 c=ciel(p.y,.44,C(3,8,30),C(12,32,84),C(56,96,160));c+=vec3(.9,.95,1.)*cielEt(p)*smoothstep(.55,.8,p.y);lune(c,p,.070);nuee(c,p,33.,.86,1.,0.);vec3 br=C(84,124,188);
 cime(c,p,.52+.25*mont(p.x*3.+48.)+.10*p.x,.46,C(20,38,92),C(190,212,250),br,5.);c=mix(c,br,.8*bande(p,.52,.035,3.));c=mix(c,C(26,46,96),pins(p,.487,40.,.06,3.));c=mix(c,br,.5*bande(p,.485,.03,3.));c=mix(c,C(8,18,50),pins(p,.448+.03*smoothstep(.02,.2,abs(p.x+.02)),25.,.085,12.));c=mix(c,C(6,14,42),smoothstep(.004,-.004,p.y-.452-.03*smoothstep(.02,.2,abs(p.x+.02))));
 return mix(c,br,.45*exp(-abs(p.y-.445)*50.));}
`, `vec3 scene(vec2 p){return p.y>.44?decor(p):surface(p,.44,l(),C(2,6,22),C(214,232,255),1.1,.12,.7);}`] } } };

const LISTE = [], lieu = {};
for (const s in S) for (const k in S[s].lieux) { const c = s + '-' + k, x = S[s].lieux[k]; LISTE.push(c); lieu[c] = { s, k, nom: x[0], l: x[1],
  code: Paysages.COMMUN + OUTILS + `vec2 l(){return vec2(${x[1][0].toFixed(3)}*min(A,1.1),${x[1][1].toFixed(3)});}\n` + (S[s].lune || '') + x[2] + (x[3] ? Paysages.EAU + x[3] : '') + FINS }; }
return { S, LISTE, lieu };
})();
