/* fonds.js : la nature derrière l'appli (T-054, lot A). Tout est calculé en direct (WebGL et WebAudio) : aucune vidéo, aucun fichier son, aucun réseau,
   aucun être vivant animal ou humain. Rien ne tourne en boucle : tout vient de bruits de longueurs différentes et de tirages au sort.

   POUR LES AUTRES LOTS. Il n'y a rien à faire pour avoir un fond : chaque écran `E[n]` qui rend une `scene` en reçoit un.
     Fonds.actif                vrai : le fond vivant tourne. Ne dessine alors aucun autre paysage par-dessus.
     Fonds.voix(parle)          à appeler à chaque image tant que la voix est suivie : vrai quand il parle, faux quand il respire.
                                Sans appel depuis une seconde, on suppose qu'il parle tant que la leçon joue. L'ambiance se tait sous la voix.
     Fonds.bouton()             le bouton rond « sons de la nature » (allumer, couper : un toucher). À poser dans un en-tête.
     data-a="feuille:sons"      la feuille pour choisir le son (Fonds.nomSon() dit lequel joue).
     Fonds.force = 'volcan'     impose une scène (null : automatique). Fonds.NOMS donne la liste. Pour une leçon : S.l.fondv = 'volcan'.
     Fonds.pour(cle, i)         {scene, graine} d'une vidéo : la même vidéo a toujours le même fond, deux qui se suivent n'ont jamais le même.
     Fonds.mesure()             {scene, ips, echelle, ms} pour les essais.
   « Réduire les animations » : une seule image, fixe. Pas de WebGL : les images de img/, faites avec ces mêmes scènes. */
(() => {
  const reduit = matchMedia('(prefers-reduced-motion: reduce)');
  const hache = s => { let h = 2166136261; for (const c of String(s)) h = Math.imul(h ^ c.charCodeAt(0), 16777619); h ^= h >>> 15; h = Math.imul(h, 2246822507); return (h ^ h >>> 13) >>> 0; };
  const suite = g => { let a = g >>> 0; return () => { a = a + 0x6D2B79F5 | 0; let t = Math.imul(a ^ a >>> 15, 1 | a); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; }; };

  /* ---------- ce que toutes les scènes partagent ---------- */
  const COMMUN = `precision highp float;
uniform vec2 R;uniform float T;uniform vec4 S,K,G;uniform vec4 Q[6];uniform sampler2D N,W;
float h1(vec2 p){p=fract(p*vec2(123.34,456.21));p+=dot(p,p+45.32);return fract(p.x*p.y);}
float n(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return texture2D(N,(i+f+.5)/256.).r;}
const mat2 M=mat2(1.6,1.2,-1.2,1.6);
float fbm(vec2 p){float s=.5*n(p);p=M*p+7.3;s+=.25*n(p);p=M*p+3.1;s+=.125*n(p);p=M*p+5.7;return s+.0625*n(p);}
float fb2(vec2 p){float s=.6*n(p);p=M*p+7.3;return s+.3*n(p);}
float astres(vec2 p){float s=0.;for(int k=0;k<2;k++){float z=k==0?30.:58.;vec2 q=p*z,i=floor(q),f=q-i-.5;float r=h1(i+S.xy*50.+float(k)*17.);
 if(r>.84){vec2 o=(vec2(h1(i+3.1),h1(i+7.7))-.5)*.62;float b=(r-.84)*6.25;s+=(.10+1.1*b*b*b*b)*(.6+.4*sin(T*(.7+2.*h1(i+1.3))+r*99.))*exp(-dot(f-o,f-o)*(k==0?210.:80.));}}return s;}
vec3 lune(vec2 p,vec2 m,float r,vec3 c){float d=length(p-m);vec2 q=(p-m)/r;float a=smoothstep(r+.9/R.y,r-.9/R.y,d),t=1.12-.55*smoothstep(.3,.62,fbm(q*1.5+31.))-.18*dot(q,q);return c*(a*t*1.7+.55*exp(-max(d-r*.8,0.)*24.)+.2*exp(-d*6.));}
vec3 fin(vec3 c){vec2 v=gl_FragCoord.xy/R-.5;c*=1.-.5*dot(v,v);c=1.-exp(-c*1.45);return c+(h1(gl_FragCoord.xy*.73+fract(T))-.5)/140.;}
vec3 vague(vec2 x){vec3 s=(texture2D(W,x*.021+T*vec2(.0022,-.0065)).gbr-.5)*.8;
 s+=(texture2D(W,mat2(.8,.6,-.6,.8)*x*.057+T*vec2(-.006,-.013)).gbr-.5)*.95;
 s+=(texture2D(W,x*.163+T*vec2(.017,-.031)).gbr-.5)*.7;
 s+=(texture2D(W,mat2(.6,-.8,.8,.6)*x*.41+T*vec2(-.05,-.055)).gbr-.5)*.55;s+=(texture2D(W,mat2(.9,.44,-.44,.9)*x*1.13+T*vec2(.09,-.12)).gbr-.5)*.34;return s;}
`;
  const DEBUT = 'void main(){vec2 p=(gl_FragCoord.xy-.5*R)/R.y;float as=R.x/R.y,cote=S.x<.5?-1.:1.;vec2 lu=vec2(cote*as*(.13+.17*fract(S.x*7.)),.27+.07*S.z);\n';

  const MER = COMMUN + `
vec3 haut,bas,prof,lum,brm;
void main(){vec2 p=(gl_FragCoord.xy-.5*R)/R.y;float as=R.x/R.y,cote=S.x<.5?-1.:1.,hz=.045,or=K.y;
 vec2 lu=vec2(cote*as*(.13+.17*fract(S.x*7.)),.25+.08*S.z);
 lum=vec3(1.,.93,.78);
 if(S.y<.34){haut=vec3(.008,.035,.075);bas=vec3(.13,.30,.33);prof=vec3(.004,.045,.06);}
 else if(S.y<.6){haut=vec3(.012,.02,.08);bas=vec3(.17,.24,.42);prof=vec3(.006,.025,.07);}
 else if(S.y<.82){haut=vec3(.03,.02,.085);bas=vec3(.46,.25,.33);prof=vec3(.025,.02,.07);lum=vec3(1.,.84,.7);}
 else{haut=vec3(.02,.03,.07);bas=vec3(.55,.34,.2);prof=vec3(.02,.03,.05);lum=vec3(1.,.82,.55);}
 if(or>.5){haut=vec3(.035,.05,.075);bas=vec3(.22,.30,.35);prof=vec3(.010,.032,.045);}
 float force=1.-.85*or;brm=bas*.8;vec3 c;
 vec2 ph=vec2(-cote*as*.27,hz+.128);float a=T*.62,ca=cos(a),fl=pow(max(-sin(a),0.),22.)*K.x;
 float y=p.y-hz;
 if(y>0.){
  c=mix(bas,haut,1.-exp(-y*6.));c+=lum*bas*force*.55*exp(-length((p-vec2(lu.x,hz))*vec2(2.2,6.)));
  vec2 q=vec2(p.x,1.)/(y+.13);vec2 w=q*vec2(.85,.62)+vec2(T*.028,T*.016)+S.wz*90.;
  float d=fbm(w+.9*fb2(w*.7-T*.01)),e=fbm(w+.9*fb2(w*.7-T*.01)+vec2(cote*.16,.22));
  float k=smoothstep(mix(.5-.13*S.w,.2,or),mix(.78,.62,or),d)*smoothstep(0.,.07,y);
  c+=astres(p)*vec3(.85,.93,1.)*smoothstep(.02,.22,y)*(1.-k)*force;
  c+=lune(p,lu,.027,lum)*(1.-.8*k)*force;
  float l=length(p-lu);vec3 nu=mix(bas*.42+haut,lum*(.95*exp(-l*7.)+.16)*force+bas*.35,clamp(.45+(d-e)*3.4,0.,1.));
  nu+=vec3(.55,.62,.85)*G.x*exp(-length((p-vec2(G.y*as,.17))*vec2(2.4,4.)))*(.35+1.5*max(d-.25,0.));
  c=mix(c,nu,k*mix(.72,.95,or));
  float m1=hz+.012+.085*fbm(vec2(p.x*5.+S.z*40.,2.))*step(.25,S.w),m2=hz+.002+.06*fbm(vec2(p.x*8.+S.w*70.,8.))*step(.25,S.w);
  c=mix(c,mix(bas,haut,.38),smoothstep(m1,m1-.003,p.y)*.75);c=mix(c,mix(bas,haut,.68),smoothstep(m2,m2-.0025,p.y)*.85);
 }else{
  float t=1./max(-y,.0012);vec2 x=vec2(p.x*t,t)+vec2(S.x*60.,S.z*50.+T*.09);
  float amp=1.+.7*or;vec3 v=vague(x);t=(1.-v.z*.34*amp)/max(-y,.0012);x=vec2(p.x*t,t)+vec2(S.x*60.,S.z*50.+T*.09);v=vague(x)*amp;
  float loin=1./(1.+t*.045);vec3 no=normalize(vec3(-v.x*.44,1.,-v.y*.44)),d=normalize(vec3(p.x,y,1.)),r=reflect(d,no);r.y=sqrt(r.y*r.y+.004);
  float F=.03+.97*pow(1.-max(dot(-d,no),0.),5.);
  vec3 ci=mix(bas,haut,1.-exp(-r.y*3.6)),ld=normalize(vec3(lu.x,lu.y-hz,1.));
  c=prof*(1.+2.2*max(v.z+.25,0.))+bas*prof*4.*max(v.z,0.)*loin;c=mix(c,ci,F);
  float s=dot(r,ld)-1.;c+=lum*force*(1.9*exp(s*mix(420.,1500.,loin))+.35*exp(s*42.))*(.35+.65*F+.25*loin);
  if(K.x>.5){vec3 lp=normalize(vec3(ph.x,ph.y-hz,1.));float z=dot(r,lp)-1.;c+=vec3(1.,.78,.42)*(.5+2.6*fl)*exp(z*700.)+vec3(1.,.8,.5)*fl*.25*exp(z*24.);}
  c+=vec3(.5,.6,.8)*G.x*.3*exp(-abs(p.x-G.y*as)*5.)*F;
  c=mix(c,brm*(.75+.25*force),1.-exp(-t*.013));
 }
 float vo=fbm(vec2(p.x*2.6-T*.035,p.y*9.+T*.008)+S.w*30.),v2=fbm(vec2(p.x*4.5+T*.05,p.y*15.)+9.);
 c=mix(c,brm*1.12+lum*force*.1*exp(-abs(p.x-lu.x)*7.),clamp(exp(-abs(y-.008)*24.)*(vo*1.15+v2*.55-.18),0.,.8));
 if(K.x>.5){vec2 u=p-vec2(ph.x,hz);
  float ro=.030*fbm(vec2(u.x*26.+3.,4.))*1.6*exp(-u.x*u.x*150.)+.006*exp(-u.x*u.x*90.)-.003;
  float lt=.0075-.028*u.y;float to=smoothstep(lt+.0013,lt-.0008,abs(u.x))*step(0.,u.y)*step(u.y,.12);
  c=mix(c,haut*1.3+bas*.16*clamp(.35+cote*u.x/.012,0.,1.),max(to,smoothstep(ro+.0016,ro-.001,u.y)*smoothstep(-.005,-.002,u.y)*smoothstep(0.,.0035,ro)));
  c=mix(c,brm*1.1,smoothstep(.022,-.002,u.y)*step(-.004,u.y)*.55*(.4+vo)*step(0.,ro));
  float cab=smoothstep(.0062,.0048,abs(u.x))*step(.117,u.y)*step(u.y,.139);c=mix(c,vec3(.03),cab);
  vec2 g=p-ph;float dd=length(g);c+=vec3(1.,.8,.48)*(1.7*exp(-dd*300.)+(.25+fl)*exp(-dd*42.)+fl*.5*exp(-dd*9.));
  for(int i=0;i<2;i++){float si=i==0?1.:-1.,z=g.x*sign(ca*si),of=abs(ca)+.02;if(z>0.)c+=vec3(1.,.87,.62)*.5*exp(-abs(g.y+z*.035)/(z*.075+.0022)*1.4)*exp(-z*2.6/of)*smoothstep(0.,.5,of)*(.45+1.1*vo);}
 }
 if(or>.5){float g=0.;for(int i=0;i<3;i++){float z=float(i),e=46.+z*30.;vec2 q=vec2(p.x+p.y*(.08+.03*sin(T*.21)),p.y)*vec2(e,2.1+z*.8);float ix=floor(q.x);q.y+=T*(4.6+z*1.4)+h1(vec2(ix,z))*9.;float fy=fract(q.y),s=h1(vec2(ix+.5,floor(q.y)+z*7.));g+=step(.62,s)*smoothstep(.16,0.,abs(fract(q.x)-.5))*smoothstep(0.,.85,fy)*smoothstep(1.,.95,fy)*(.17-.04*z);}c+=vec3(.6,.72,.85)*g*(1.+2.*G.x);}
 gl_FragColor=vec4(fin(c),1.);}`;

  const DUNES = COMMUN + `
float cr(float u){float f=fract(u);return f<.70?pow(f/.70,1.35):pow(1.-(f-.70)/.30,1.25);}
float H(vec2 x){float w=n(x*.085+S.xz*60.),w2=n(x*.23+9.),g=n(x*.045+S.yw*40.);
 float a=cr(x.y*.082+x.x*.022+w*1.7+.14*w2),b=cr(x.x*.115-x.y*.07+w*1.3+.4);
 return a*(.55+2.7*g)+b*(.25+.75*w2)*(1.-.6*a);}
float cote;vec2 lu;vec3 haut,bas,sab,omb,lum,fnd;const float hz=.1;
vec3 teinte(vec3 x,vec3 d,float t){vec3 c;float e=.018+.006*t,h=H(x.xz);vec3 no=normalize(vec3(h-H(x.xz+vec2(e,0.)),e,h-H(x.xz+vec2(0.,e))));
  float ri=sin((x.z*1.2+x.x*1.5+1.5*n(x.xz*.7)+.35*n(x.xz*2.7))*30.);float pr=exp(-t*.42)*smoothstep(0.,.5,1.-abs(ri)*.3);no=normalize(no+vec3(.13,0.,.10)*ri*pr);
  vec3 L=normalize(vec3(cote*.9,.30,.34));float li=max(dot(no,L),0.),om=1.;for(int i=1;i<6;i++){float z=.32*float(i)*float(i)*.6;vec3 y2=x+L*z;om=min(om,1.+(y2.y-H(y2.xz))*4.5/(.35+z*.4));}
  li*=smoothstep(.0,1.,clamp(om,0.,1.))*1.55;
  float gr=.88+.24*n(x.xz*34.)*pr+.06*n(x.xz*3.);
  c=omb+omb*1.4*max(no.y,0.)+sab*lum*li*.92*gr;c+=lum*sab*.16*pow(max(dot(reflect(d,no),normalize(vec3(lu.x,lu.y-hz,.9))),0.),14.);
  float ve=n(vec2(x.x*.55-T*1.9,x.z*4.2+.8*n(vec2(x.x*.6-T*1.2,x.z))))*n(vec2(x.x*.17-T*.75,x.z*.6+5.));
  c+=sab*lum*smoothstep(.3,.72,ve)*.30*(.4+li)*smoothstep(1.5,5.,t);
  return mix(c,fnd,1.-exp(-t*t*.0009));}
void main(){vec2 p=(gl_FragCoord.xy-.5*R)/R.y;float as=R.x/R.y;cote=S.x<.5?-1.:1.;
 lu=vec2(cote*as*(.13+.17*fract(S.x*7.)),.29+.06*S.z);
 if(S.y<.45){haut=vec3(.012,.022,.075);bas=vec3(.15,.2,.38);sab=vec3(.50,.52,.66);omb=vec3(.025,.04,.10);lum=vec3(1.,.94,.82);}
 else if(S.y<.75){haut=vec3(.035,.02,.09);bas=vec3(.72,.33,.27);sab=vec3(1.05,.50,.28);omb=vec3(.11,.04,.10);lum=vec3(1.,.86,.66);}
 else{haut=vec3(.03,.028,.095);bas=vec3(.62,.36,.36);sab=vec3(1.,.60,.40);omb=vec3(.085,.05,.115);lum=vec3(1.,.9,.7);}
 vec3 d=normalize(vec3(p.x,p.y-hz,.9)),c;vec2 cam=vec2(T*.11,T*.17);vec3 o=vec3(cam.x,H(cam)*.35+3.1+.2*sin(T*.07),cam.y);
 float y=max(p.y-hz,0.);c=mix(bas,haut,1.-exp(-y*6.5));
 c+=lum*bas*.5*exp(-length((p-vec2(lu.x,hz))*vec2(2.,5.)))+astres(p)*smoothstep(.03,.25,y)+lune(p,lu,.026,lum);
 float ha=fbm(vec2(p.x*1.6+T*.02,p.y*9.)+S.w*50.);c=mix(c,bas*.9+lum*.2*exp(-length(p-lu)*6.),smoothstep(.45,.75,ha)*.5*smoothstep(0.,.1,y));
 float t=0.,ok=0.,av0=0.,mn=1.,pt=0.,ep=1.;
 if(d.y<.05){t=.6;
  for(int i=0;i<64;i++){vec3 x=o+d*t;float e=x.y-H(x.xz);if(e<.0012*t){ok=1.;break;}av0=t;if(e<ep&&t>1.){if(e/t<mn){mn=e/t;pt=t;}}ep=e;t+=max(e*.5,.0065*t);if(t>75.)break;}
  if(ok>.5){float a=av0,b=t;for(int i=0;i<5;i++){float m=.5*(a+b);vec3 x=o+d*m;if(x.y<H(x.xz))b=m;else a=m;}t=b;if(t<pt*1.12)pt=0.;}}
 fnd=c;if(ok<.5&&d.y<0.&&t<60.&&o.y+d.y*t-H(o.xz+d.xz*t)<.02*t){ok=1.;pt=0.;}
 if(ok>.5)c=teinte(o+d*t,d,t);
 if(pt>0.)c=mix(c,teinte(vec3(o.x+d.x*pt,H(o.xz+d.xz*pt),o.z+d.z*pt),d,pt),1.-smoothstep(0.,1.5/R.y,mn));
 float av=.5+.5*n(vec2(T*.13,S.x*9.)),so=fbm(vec2(p.x*2.2-T*.42,p.y*13.+.9*fb2(vec2(p.x*3.-T*.3,T*.12)))),s2=fbm(vec2(p.x*4.-T*.85,p.y*26.+3.));
 float zo=smoothstep(.09,-.02,p.y-hz)*smoothstep(-.62,-.05,p.y);
 c=mix(c,mix(bas,sab*lum,.55)*.85,clamp(zo*av*(smoothstep(.4,.8,so)*.42+smoothstep(.48,.8,s2)*.3),0.,.6));
 for(int i=0;i<2;i++){float z=52.+30.*float(i);vec2 q=vec2(p.x*z-T*(7.+4.*float(i)),p.y*z+1.4*sin(p.x*7.+T*.8)),g=fract(q)-.5;float r=h1(floor(q)+3.*float(i));c+=sab*lum*step(.93,r)*exp(-dot(g*vec2(.55,1.6),g*vec2(.55,1.6))*90.)*.26*zo*av;}
 gl_FragColor=vec4(fin(c),1.);}`;

  const NUAGES = COMMUN + `
float D(vec3 x){vec2 q=x.xz*.42;float a=n(q),b=n(M*q+T*.02+3.),e=n(q*4.3+x.y*1.7+T*.05),f=n(q*9.1-x.y*2.3);return (a*1.05+b*.52)*1.45-.62+(e-.5)*.42+(f-.5)*.2-x.y;}
void main(){vec2 p=(gl_FragCoord.xy-.5*R)/R.y;float as=R.x/R.y,cote=S.x<.5?-1.:1.,hz=.09;
 vec2 lu=vec2(cote*as*(.13+.17*fract(S.x*7.)),.27+.07*S.z);
 vec3 haut,bas,cl,om,lum=vec3(1.,.95,.85);
 if(S.y<.5){haut=vec3(.01,.02,.075);bas=vec3(.17,.23,.43);cl=vec3(.62,.69,.86);om=vec3(.04,.065,.155);}
 else if(S.y<.78){haut=vec3(.03,.022,.10);bas=vec3(.52,.29,.38);cl=vec3(.98,.68,.62);om=vec3(.12,.07,.18);lum=vec3(1.,.88,.74);}
 else{haut=vec3(.008,.04,.075);bas=vec3(.16,.35,.4);cl=vec3(.62,.82,.82);om=vec3(.025,.09,.13);}
 float y=max(p.y-hz,0.);vec3 c=mix(bas,haut,1.-exp(-y*6.));c+=astres(p)*smoothstep(.03,.22,y)+lune(p,lu,.028,lum)+lum*bas*.6*exp(-length((p-vec2(lu.x,hz))*vec2(2.,5.)));
 float vo=fbm(vec2(p.x*2.2+T*.022,p.y*8.)+S.w*40.);c=mix(c,bas+lum*.25*exp(-length(p-lu)*7.),smoothstep(.45,.8,vo)*.45*smoothstep(0.,.12,y));
 vec3 d=normalize(vec3(p.x,p.y-hz,.85)),o=vec3(T*.05+S.x*90.,1.95+.07*sin(T*.09),T*.34+S.z*90.),L=normalize(vec3(lu.x*1.4,.62,.75));
 if(d.y<.05){float t=max(.35,(1.42-o.y)/min(d.y,-.018)),al=0.,pas=0.;vec3 s=vec3(0.);t=clamp(t,.35,22.)*(.985+.03*h1(gl_FragCoord.xy));
  for(int i=0;i<34;i++){vec3 x=o+d*t;float e=D(x);pas=max(.055+t*.022,-e*.42);
   if(e>0.){float l=clamp(.46+(e-D(x+L*.42))*1.35,0.,1.);vec3 k=mix(om,cl*lum,l*l*(3.-2.*l))+lum*.14*exp(-length(p-lu)*4.);k=mix(k,c,1.-exp(-t*t*.0065));float a=(1.-exp(-e*pas*13.))*(1.-al);s+=k*a;al+=a;if(al>.97)break;}
   t+=pas;if(t>34.)break;}
  float bo=smoothstep(.05,-.01,d.y);c=mix(c,s/max(al,.001),al*bo);c=mix(c,om+bas*.45,(1.-al)*bo*smoothstep(-.03,-.16,d.y));}
 gl_FragColor=vec4(fin(c),1.);}`;

  const AURORE = COMMUN + `
float ri(float x,float s){return .55*n(vec2(x,s))+.27*n(vec2(x*2.3+4.,s+3.))+.12*n(vec2(x*5.1,s+7.))+.05*n(vec2(x*11.7,s+1.));}
void main(){vec2 p=(gl_FragCoord.xy-.5*R)/R.y;float as=R.x/R.y,hz=-.10;vec3 haut=vec3(.006,.014,.045),bas=vec3(.05,.12,.17);
 float eau=step(p.y,hz),pr=hz-p.y;vec2 q=p;
 if(eau>.5){float t=.5/max(pr,.002);vec3 v=vague(vec2(p.x*t*3.,t*3.+T*.05)+S.x*60.);q.y=2.*hz-p.y+v.y*.075*min(1.,pr*9.+.15);q.x+=v.x*.03*min(1.,pr*7.+.1);}
 float y=q.y-hz;vec3 c=mix(bas,haut,1.-exp(-max(y,0.)*5.));c+=astres(q)*(1.-.6*eau)*smoothstep(.02,.2,y);
 vec3 a1=S.y<.6?vec3(.10,.95,.50):vec3(.10,.75,.80),a2=S.y<.35?vec3(.50,.16,.85):S.y<.75?vec3(.85,.20,.50):vec3(.30,.32,.95);
 vec3 s=vec3(0.);
 for(int i=0;i<4;i++){float k=float(i),pe=1.+k*.42,x=q.x*pe+S.x*20.+k*7.3;
  float o=n(vec2(x*1.7+T*.022,T*.031+k*5.)),o2=n(vec2(x*4.6-T*.05,T*.047+k*9.)),o3=n(vec2(x*11.+T*.07,T*.06+k));
  float y0=.235-.045*k+(o-.5)*.36/pe+(o2-.5)*.10/pe+(o3-.5)*.022,dy=y-y0;
  float pl=x*13.+o2*9.+o3*3.,ra=.45*n(vec2(pl+T*.35,T*.16+k))+.35*n(vec2(pl*2.7-T*.5,T*.21+k*3.))+.20*n(vec2(pl*6.1+T*.4,k));
  float ha=(.035+.20*ra*ra)*(1.2-.12*k),fo=smoothstep(.34,.78,n(vec2(x*1.5-T*.05,T*.06+k*3.)));
  float b=smoothstep(-.014,.012,dy)*exp(-max(dy,0.)/ha)*(.18+1.55*ra*ra*1.7)*fo;
  vec3 co=mix(a1,a2,smoothstep(.04,.30,dy+.05*ra));co=mix(co,vec3(.75,.30,.55),exp(-abs(dy)*95.)*.35);
  s+=co*(b*(1.05-.17*k)+.10*exp(-abs(dy-.05)*9.)*fo);}
 s*=2.5;
 float so=smoothstep(.0,.10,y);c+=s*.27*so;float lue=dot(s,vec3(.33))*.05;
 float m1=.035+.155*ri(q.x*3.6+S.z*50.,3.),m2=.0+.115*ri(q.x*5.2+S.w*50.,11.);
 vec2 nq=vec2(q.x*17.+S.z*50.,y*11.);nq.x+=nq.y*.55*(n(vec2(q.x*8.,2.))>.5?1.:-1.);float ne=(fbm(nq)-fbm(nq+vec2(.30,.22)))*.55;
 vec3 k1=mix(vec3(.05,.10,.14),vec3(.26,.40,.46),smoothstep(-.05,.075,ne+.35*(y-.07)))*.62+a1*lue;
 c=mix(c,mix(k1,bas,.45),smoothstep(m1,m1-.003,y));
 float ar=.010*pow(abs(fract(q.x*46.+n(vec2(q.x*9.,1.))*2.)-.5)*2.,1.)*(.4+n(vec2(q.x*30.,5.)));
 c=mix(c,vec3(.010,.022,.034),smoothstep(m2*.55+ar+.002,m2*.55+ar-.002,y));
 if(eau>.5){c*=mix(.86,.5,smoothstep(0.,.5,pr));c+=vec3(.0,.012,.02);}
 float br=fbm(vec2(p.x*3.-T*.03,p.y*12.+T*.01));c=mix(c,bas*1.25+a1*lue*2.,clamp(exp(-abs(p.y-hz-.004)*32.)*(br*1.5-.2),0.,.7));
 gl_FragColor=vec4(fin(c*1.25),1.);}`;

  const ETOILES = COMMUN + `
void main(){vec2 p=(gl_FragCoord.xy-.5*R)/R.y;float as=R.x/R.y,cote=S.x<.5?-1.:1.,hz=-.27;vec2 po=vec2(cote*as*.16*S.z,.12+.09*S.w);float eau=step(p.y,hz),pr=hz-p.y,pv=p.y;vec3 v=vec3(0.);
 if(eau>.5){float t=.5/max(pr,.002);v=vague(vec2(p.x*t*3.,t*3.+T*.04)+S.x*60.);p.y=2.*hz-p.y+v.y*.05*min(1.,pr*9.+.1);p.x+=v.x*.02*min(1.,pr*7.+.1);}
 vec3 haut=S.y<.5?vec3(.008,.016,.055):vec3(.022,.014,.06),bas=S.y<.5?vec3(.10,.19,.33):vec3(.36,.19,.25);
 float y=p.y-hz;vec3 c=mix(bas,haut,1.-exp(-max(y,0.)*4.6));vec2 g=p-po;float r=length(g),an=atan(g.y,g.x);
 vec2 gt=mat2(cos(T*.03),-sin(T*.03),sin(T*.03),cos(T*.03))*g;float vl=fbm(gt*3.2+S.xy*40.)*smoothstep(.25,.0,abs(gt.x*.6+gt.y*.8+.05));c+=vec3(.10,.12,.22)*vl*1.3;
 for(int k=0;k<4;k++){float fk=float(k),de=k==0?34.:k==1?55.:k==2?82.:47.,rr=r*de+fk*.37,id=floor(rr),e=(rr-id-.5)/de;
  float a=h1(vec2(id,fk*3.+S.x*9.)),b=h1(vec2(id+.5,fk+8.)),q=fract((an/6.28318+T*.0048)+a);
  float nb=1.+floor(b*2.),z=fract(q*nb),lo=(.16+.62*h1(vec2(id,fk+2.)))*min(1.,.45+T*.004);
  float ep=1.15/R.y,li=exp(-e*e/(ep*ep)*1.1),tr=smoothstep(lo,0.,z)*(.35+.65*smoothstep(lo,0.,z)),di=z/nb*6.28318*r,te=exp(-(di*di+e*e)/(ep*ep*5.));
  di=(1.-z)/nb*6.28318*r;te=max(te,exp(-(di*di+e*e)/(ep*ep*5.)));
  vec3 te2=mix(vec3(1.,.80,.58),vec3(.66,.82,1.),h1(vec2(id,fk+5.)));float br=.18+.9*pow(h1(vec2(id,fk+11.)),2.4);
  c+=te2*br*(1.-.62*K.x)*(li*tr*.75+te*mix(.35,1.35,smoothstep(.03,.2,r))*(.35+h1(vec2(id,fk+13.)))+.07*exp(-abs(e)*140.)*tr)*smoothstep(.0,.16,y)*smoothstep(.004,.03,r);}
 c+=vec3(1.,.95,.85)*(.8*exp(-r*r*R.y*R.y*.16)+.05*exp(-r*26.));
 float m1=.05+.13*fbm(vec2(p.x*3.6+S.z*40.,3.)),m2=-.035+.11*fbm(vec2(p.x*4.6+S.w*40.,9.));
 c=mix(c,mix(bas,haut,.5)*.8,smoothstep(m1,m1-.003,y));
 float br=fbm(vec2(p.x*2.4-T*.03,y*10.)+4.);c=mix(c,bas*.95,clamp(exp(-abs(y-.035)*20.)*(br*1.6-.25),0.,.75));
 c=mix(c,haut*.7,smoothstep(m2,m2-.0025,y));
 if(eau>.5)c=c*mix(.8,.42,smoothstep(0.,.3,pr))+bas*.05*max(v.y+.3,0.);
 c=mix(c,bas*.7,clamp(exp(-abs(pv-hz-.003)*42.)*(br*1.4-.1),0.,.6));
 gl_FragColor=vec4(fin(c*1.2),1.);}`;

  const CASCADE = COMMUN + `
float ro(vec2 p){vec2 q=p*vec2(8.,5.)+S.xz*50.;q+=vec2(.32,.5)*n(p*vec2(11.,6.)+7.);float st=n(vec2(q.x*.8+q.y*.35,q.y*5.5));return fbm(q)*.9+.30*st+.5*fbm(q*2.9+3.)+.24*n(q*9.7)+.13*n(q*21.);}
float chute(vec2 u,float la,float gr,float s){float x=u.x/la,ch=max(gr-u.y,0.),v=pow(ch,.58);x+=.16*(n(vec2(s,v*5.-T*1.1))-.5)*v;
 float a=fbm(vec2(x*8.+s,v*5.5-T*1.75)),b=fbm(vec2(x*19.+s*2.,v*9.-T*2.5+a));
 float bo=smoothstep(1.,.45,abs(x)+(.5-n(vec2(x*5.+s,v*7.-T*2.)))*.55);return bo*(.28+1.05*smoothstep(.25,.75,a)*.75+.62*smoothstep(.3,.75,b))*smoothstep(gr+.004,gr-.012,u.y);}
void main(){vec2 p=(gl_FragCoord.xy-.5*R)/R.y;float as=R.x/R.y,cote=S.x<.5?-1.:1.,hz=-.2,x0=cote*.045*S.z;
 vec3 haut=S.y<.5?vec3(.006,.035,.065):vec3(.014,.026,.085),bas=S.y<.5?vec3(.12,.36,.40):vec3(.17,.27,.50),lum=S.y<.5?vec3(.80,1.,1.):vec3(.82,.93,1.);
 vec3 c;float y=p.y-hz;vec2 u=vec2(p.x-x0,y);
 float gr=.50+.02*S.w,go=.035+.05*n(vec2(p.y*5.,S.x*20.))+.5*pow(max(y-.42,0.),1.05);
 if(y>0.){
  c=mix(bas,haut,smoothstep(.45,.75,y));c+=astres(p)*smoothstep(.5,.62,y)+lune(p,vec2(-cote*.05,.405),.022,vec3(1.,.95,.84));
  float si=abs(u.x)-go,w=ro(vec2(p.x,y)),w2=ro(vec2(p.x-sign(u.x)*.012,y+.012));
  float pl=n(vec2(p.x*9.+S.x*30.,2.))*.12;float mur=smoothstep(-.004,.004,si+.03*(w-.5))*smoothstep(.66+pl,.655+pl,y+.02*w);
  float ec=clamp(.42+(w-w2)*3.6,0.,1.);vec3 pi=mix(vec3(.010,.020,.028),vec3(.15,.27,.29),ec*ec)*(.5+.9*exp(-abs(si)*8.));
  pi+=vec3(.03,.075,.035)*smoothstep(.55,.8,n(p*vec2(23.,17.)+w))*ec;
  pi+=lum*.05*exp(-abs(si)*22.);
  vec3 fo=mix(vec3(.03,.06,.075),vec3(.10,.17,.19),clamp(.4+(w-w2)*3.,0.,1.));
  c=mix(c,fo,smoothstep(gr+.012,gr+.004,y+.02*(w-.5)));c=mix(c,pi,mur);
  float e=chute(u,.062,gr,S.x*30.);c=mix(c,lum*(.32+.75*e),clamp(e*1.15,0.,1.)*.93);
  float x1=cote*(.13+.03*S.y),e1=chute(vec2(p.x-x0-x1,y),.011,.34,S.z*50.+7.);c=mix(c,lum*(.2+.5*e1),clamp(e1,0.,1.)*.62);
  float e2=chute(vec2(p.x-x0+x1*.86,y),.008,.27,S.w*50.+3.);c=mix(c,lum*(.2+.45*e2),clamp(e2,0.,1.)*.5);
 }else{
  float t=.42/max(-y,.004);vec2 x=vec2((p.x-x0)*t*5.,t*5.);vec3 v=vague(x+S.x*40.)*1.1;vec2 ce=vec2((p.x-x0)*t,t-1.1);float di=length(ce);
  float on=sin(di*15.-T*3.4+2.*n(ce*2.+T*.2))*exp(-di*.42)*.34;v.y+=on;v.x+=on*ce.x/(di+.2);
  float rx=u.x+v.x*.05*min(1.,-y*6.+.2),rf=exp(-abs(rx)*17.);vec3 re=mix(vec3(.018,.04,.05),lum*.62,rf*(.72+.6*v.y));
  re+=bas*.22*max(v.y+.2,0.);re+=lum*.5*smoothstep(.36,.62,v.y+.15*rf)*(.25+rf);
  c=mix(vec3(.006,.024,.032),re,.35+.55*exp(y*3.));}
 float mo=fbm(vec2(u.x*6.+.8*n(vec2(p.y*7.-T*.5,1.)),y*6.-T*.26)+S.w*20.),m2=fbm(vec2(u.x*3.-T*.05,y*5.-T*.10)+31.);
 float br=exp(-length(vec2(u.x*3.1,(y-.02)*(y>0.02?5.2:11.)))*1.9)*(mo*1.7+.1)+exp(-abs(y-.012)*13.)*(m2*.75+.12)+exp(-abs(y)*60.)*.4;
 c=mix(c,lum*.62+bas*.25,clamp(br,0.,.93));
 for(int i=0;i<2;i++){float z=34.+22.*float(i);vec2 q=vec2(p.x*z+.7*sin(p.y*9.+T*.4),p.y*z-T*(.7+.5*float(i))),f=fract(q)-.5;float r=h1(floor(q)+float(i)*5.);c+=lum*step(.94,r)*exp(-dot(f,f)*70.)*.42*exp(-length(u*vec2(3.,2.4)))*(.55+.45*sin(T*1.3+r*400.));}
 float ga=-.445+.05*n(vec2(p.x*7.+S.x*20.,6.))+.05*smoothstep(.06,.26,cote*p.x);vec2 k=vec2(p.x*13.,p.y*16.);
 float hr=ro(p*2.2)-ro(p*2.2+vec2(cote*.02,.03));c=mix(c,vec3(.010,.018,.024)+vec3(.12,.17,.19)*max(hr,0.)*1.2,smoothstep(ga+.004,ga-.004,p.y+.012*fb2(k)));
 gl_FragColor=vec4(fin(c*1.12),1.);}`;

  const VOLCAN = COMMUN + `
vec3 feu(float k){return vec3(1.7,.42,.06)*k+vec3(1.2,1.,.45)*max(k-.55,0.)*1.5;}
void main(){vec2 p=(gl_FragCoord.xy-.5*R)/R.y;float as=R.x/R.y,cote=S.x<.5?-1.:1.,hz=-.13;vec2 so=vec2(cote*as*.09*S.z,.115);
 vec3 haut=vec3(.012,.014,.036),bas=vec3(.13,.09,.14);float eau=step(p.y,hz),pr=hz-p.y;vec2 q=p;vec3 v=vec3(0.);
 if(eau>.5){float t=.5/max(pr,.002);v=vague(vec2(p.x*t*3.,t*3.+T*.04)+S.x*60.);q.y=2.*hz-p.y+v.y*.10*min(1.,pr*9.+.12);q.x+=v.x*.035*min(1.,pr*7.+.1);}
 float pu=.75+.35*n(vec2(T*.9,2.))+.25*n(vec2(T*2.7,5.));
 float y=q.y-hz;vec3 c=mix(bas,haut,1.-exp(-max(y,0.)*4.5))+astres(q)*smoothstep(.1,.3,y)*.8;vec2 g=q-so;
 float mo=max(g.y,0.),xl=g.x-cote*(.34*mo*mo+.10*mo)-.05*(n(vec2(mo*7.-T*.22,3.))-.5)*smoothstep(0.,.15,mo),la=.018+mo*.36;
 vec2 w=vec2(xl*7./(1.+mo*2.),mo*7.5-T*.30);float f1=fbm(w+1.2*fb2(w*.8-T*.06)+S.w*30.),f2=fbm(w+1.2*fb2(w*.8-T*.06)+S.w*30.+vec2(cote*.25,.35));
 float fu=smoothstep(1.15,.35,abs(xl)/la+(.55-f1)*1.35)*smoothstep(-.012,.02,g.y);
 vec3 kf=mix(vec3(.022,.018,.026),vec3(.20,.16,.19),clamp(.4+(f1-f2)*3.,0.,1.))+vec3(.95,.27,.06)*pu*exp(-mo*8.5)*(.25+1.4*max(f1-.25,0.));
 c=mix(c,kf,fu*.96);c+=vec3(1.,.30,.07)*pu*(.62*exp(-length(g)*11.)+.14*exp(-length(g)*3.6));
 for(int i=0;i<26;i++){float k=float(i),du=2.1+1.7*h1(vec2(k,1.)),t=T/du+h1(vec2(k,2.)),id=floor(t),a=fract(t)*du;
  vec2 vi=vec2((h1(vec2(k,id))-.5)*.105,.075+.115*h1(vec2(id,k+3.))),x=so+vec2(0.,.004)+vi*a-vec2(0.,.046*a*a);
  float d=length((q-x)*vec2(1.,.8));c+=vec3(1.5,.55,.12)*exp(-d*d*R.y*R.y*.30)*(1.1-a/du)*(1.-fu*.2)+vec3(1.,.3,.06)*.055*exp(-d*85.)*(1.-a/du);}
 float re=fbm(vec2(q.x*17.+S.x*30.,q.y*12.))-.45,pe=so.y-.012+.012*sin(g.x*70.)*step(abs(g.x),.03)-(.021+1.15*max(abs(g.x)-.018,0.)*exp(-abs(g.x)*1.9))-.018*re;
 float mt=smoothstep(pe+.002,pe-.002,q.y),de=max(so.y-q.y,0.);
 float r1=ro_(q);
 c=c;
 vec3 ro=mix(vec3(.012,.010,.016),vec3(.115,.085,.10),clamp(.35+r1,0.,1.));
 float la2=0.;for(int i=0;i<4;i++){float k=float(i),pe2=(k-1.5)*.30+(h1(vec2(k,S.x*40.))-.5)*.16;float cx=pe2*de+.030*(n(vec2(de*12.+k*7.,S.z*20.))-.5)*smoothstep(0.,.08,de)+.010*(n(vec2(de*42.,k))-.5);
  float lg=(.0036+.010*exp(-de*13.)+.004*n(vec2(de*20.-T*.35,k*3.)))*(1.-.35*step(2.5,k)),fi=.10+.17*h1(vec2(k,7.));
  float e=abs(g.x-cx)/lg,cr=.45+.85*fbm(vec2((g.x-cx)*170.,de*34.-T*(.62-.07*k)));float q2=smoothstep(fi+.03,fi-.05,de);
  la2=max(la2,smoothstep(1.35,.25,e)*cr*q2);ro+=vec3(.75,.17,.03)*exp(-abs(g.x-cx)*55.)*.42*q2*pu;}
 ro+=feu(la2);c=mix(c,ro,mt);
 float m2=.03+.075*fbm(vec2(q.x*5.+S.w*50.,4.));c=mix(c,vec3(.018,.015,.026)+vec3(.09,.03,.02)*exp(-abs(g.x)*7.)*pu,smoothstep(m2,m2-.0025,y));
 if(eau>.5)c=c*mix(.8,.42,smoothstep(0.,.45,pr))+vec3(.55,.15,.04)*pu*.12*exp(-abs(p.x-so.x)*8.)*max(.4+v.y*1.8,0.);
 float br=fbm(vec2(p.x*2.6-T*.03,p.y*11.));c=mix(c,vec3(.17,.10,.13)+vec3(.25,.07,.02)*pu*exp(-abs(g.x)*6.),clamp(exp(-abs(p.y-hz-.006)*26.)*(br*1.5-.22),0.,.65));
 for(int i=0;i<2;i++){float z=15.+9.*float(i);vec2 k=vec2(p.x*z+1.1*sin(p.y*5.+T*.35+float(i)),p.y*z-T*(.42+.25*float(i))),f=fract(k)-.5;float r=h1(floor(k)+9.*float(i));c+=vec3(1.4,.48,.10)*step(.955,r)*exp(-dot(f,f)*260.)*(.55+.45*sin(T*(1.+r)+r*300.))*.7;}
 gl_FragColor=vec4(fin(c*1.15),1.);}`.replace('vec3 feu(', 'float ro_(vec2 p){return (fbm(p*vec2(24.,15.))-fbm(p*vec2(24.,15.)+vec2(.35,.45)))*2.6;}\nvec3 feu(');

  const SOUS = COMMUN + `
void main(){vec2 p=(gl_FragCoord.xy-.5*R)/R.y;float as=R.x/R.y,cote=S.x<.5?-1.:1.;
 vec3 cl=S.y<.5?vec3(.16,.62,.66):vec3(.16,.48,.78),mi=S.y<.5?vec3(.010,.15,.21):vec3(.012,.10,.24),fo=vec3(.003,.022,.05);
 float y=p.y+.5;vec3 c=mix(fo,mi,smoothstep(.05,.7,y));c=mix(c,cl,pow(smoothstep(.35,1.12,y),2.6)*.75);
 vec2 so=vec2(cote*as*.22,.92);vec2 g=p-so;float an=atan(g.x,-g.y),r=length(g);
 float ra=n(vec2(an*9.+T*.07,T*.05+S.x*9.))*.6+n(vec2(an*21.-T*.10,T*.08+4.))*.4,r2=n(vec2(an*46.+T*.13,T*.11));
 float rk=smoothstep(.42,.86,ra)*.8+.25*smoothstep(.5,.9,r2)*ra;c+=cl*rk*exp(-r*1.35)*1.05;
 if(p.y>.24){float t=.30/(p.y-.20+.0);vec2 x=vec2(p.x*t*4.,t*4.)+vec2(0.,T*.1)+S.x*40.;vec3 v=vague(x*1.6);float k=pow(clamp(1.-abs(v.x+v.y)*1.5,0.,1.),7.);c+=cl*(k*.62+.12)*smoothstep(.24,.5,p.y)*(.5+1.2*exp(-abs(p.x-so.x*.8)*5.));}
 for(int i=0;i<3;i++){float k=float(i),b=-.43+.10*(2.-k)+.02*k,h=b+(.17-.02*k)*fbm(vec2(p.x*(3.+k*1.4)+T*.008*(k+1.)+S.z*40.+k*13.,k*3.))-.05;
  float w=fbm(p*vec2(16.,12.)+k*9.)-fbm(p*vec2(16.,12.)+k*9.+vec2(.2,.4));vec2 x=vec2(p.x,(p.y-h)*2.6)*(9.-1.5*k);vec3 v=vague(x*2.2+k*17.);float ca=pow(clamp(1.-abs(v.x-v.y)*1.7,0.,1.),6.);
  vec3 s=mix(mi*.9,fo*.8,k*.42)+cl*(.05+.22*max(w,0.)+.16*ca*exp(-max(h-p.y,0.)*11.))*(.35+.3*k);c=mix(c,s,smoothstep(h+.003,h-.003,p.y));}
 for(int i=0;i<16;i++){float k=float(i),co=floor(k/4.);float du=7.+7.*h1(vec2(k,4.)),t=T/du+h1(vec2(k,9.)),id=floor(t),a=fract(t);
  float rb=(.0022+.0062*pow(h1(vec2(id,k)),3.))*(1.+a*.5),xb=(h1(vec2(co+S.x*9.,floor(id/3.)))-.5)*as*.95+.03*(h1(vec2(id,k+5.))-.5);
  vec2 o=vec2(xb+.010*sin(T*2.1+k*2.)+.02*sin(T*.5+k),-.58+1.2*a*(.75+.25*a));vec2 q=(p-o)/rb;q.y*=1.+.12*sin(T*5.+k);float d=length(q);
  if(d<2.6){float an2=smoothstep(1.06,.94,d);c+=cl*an2*(.10+.62*pow(d,5.))+vec3(1.)*(.9*exp(-dot(q-vec2(-.35,.42),q-vec2(-.35,.42))*13.)+.35*exp(-dot(q-vec2(.3,-.5),q-vec2(.3,-.5))*9.))*an2+cl*.05*exp(-d*1.6);}}
 for(int i=0;i<3;i++){float z=16.+13.*float(i);vec2 q=p*z+vec2(.9*sin(T*.16+float(i)*2.)+T*.09,T*.10*float(i)-.7*sin(T*.11)),f=fract(q)-.5;float r=h1(floor(q)+7.*float(i));c+=cl*step(.86,r)*exp(-dot(f,f)*(40.+130.*fract(r*77.)))*.30*(.4+rk);}
 gl_FragColor=vec4(fin(c*1.05),1.);}`;

  const OASIS = COMMUN + `
float palme(vec2 p,vec2 b,float h,float s,float w,float ea){vec2 u=(p-b)/h;if(abs(u.x)>.95||u.y<-.02||u.y>1.5)return 0.;
 float le=(h1(vec2(s,3.))-.5)*.42+.055*w,yy=clamp(u.y,0.,1.),x=u.x-le*yy*yy,e=.021*(1.25-.5*yy)*(1.+.10*sin(yy*110.));float m=smoothstep(e+.006,e,abs(x))*step(0.,u.y)*step(u.y,1.);
 vec2 t=vec2(le,1.);for(int i=0;i<12;i++){float k=float(i),a=-.62+k*.40+.22*(h1(vec2(k,s))-.5);float wi=w*.16+.10*(n(vec2(T*1.25+k*3.,s))-.5)+.05*(n(vec2(T*3.1+k*5.,s+4.))-.5);a+=wi*(.5+.5*abs(sin(a)));
  float L=.50+.13*h1(vec2(k,s+7.));vec2 q=u-t;float ca=cos(a),sa=sin(a);q=vec2(ca*q.x+sa*q.y,-sa*q.x+ca*q.y);if(q.x<-.02||q.x>L*1.05)continue;
  float cb=(.95+.4*h1(vec2(k,s+1.)))*ca;q.y+=cb*q.x*q.x*1.05;float z=clamp(q.x/L,0.,1.),la=.135*pow(sin(3.14159*pow(z,.62)),.75)*(1.-.45*z);
  float pe=mix(abs(fract(q.x*34.-abs(q.y)*(22.+7.*sin(q.x*19.+k))+k*.3+.35*sin(q.x*51.+k*2.))-.5)*2.,.30,ea),f=smoothstep(la,la*.55,abs(q.y))*smoothstep(.28+.5*abs(q.y)/max(la,.01)*.9,.12+.35*abs(q.y)/max(la,.01),pe);
  m=max(m,max(f,smoothstep(.010,.005,abs(q.y))*step(q.x,L)));}
 return m;}
void main(){vec2 p=(gl_FragCoord.xy-.5*R)/R.y;float as=R.x/R.y,cote=S.x<.5?-1.:1.,hz=-.12;vec2 lu=vec2(cote*as*(.10+.12*S.z),.10+.07*S.w);
 vec3 haut,bas,lum;if(S.y<.45){haut=vec3(.045,.022,.10);bas=vec3(.80,.36,.24);lum=vec3(1.,.74,.44);}else if(S.y<.75){haut=vec3(.02,.025,.085);bas=vec3(.42,.27,.42);lum=vec3(1.,.86,.72);}else{haut=vec3(.008,.035,.06);bas=vec3(.20,.46,.46);lum=vec3(1.,.93,.75);}
 float eau=step(p.y,hz),pr=hz-p.y;vec2 q=p;vec3 v=vec3(0.);
 if(eau>.5){float t=.5/max(pr,.002);v=vague(vec2(p.x*t*3.2,t*3.2+T*.05)+S.x*60.);q.y=2.*hz-p.y+v.y*.085*min(1.,pr*9.+.12);q.x+=v.x*.032*min(1.,pr*7.+.08);}
 float y=q.y-hz;vec3 c=mix(bas,haut,1.-exp(-max(y,0.)*4.4));c+=astres(q)*smoothstep(.22,.45,y);
 vec2 w=vec2(q.x*2.1+T*.026,(y+.05)*7.5)+S.wz*60.;float d=fbm(w+.9*fb2(w*.8-T*.015)),e=fbm(w+.9*fb2(w*.8-T*.015)+vec2(-cote*.12*sign(cote*lu.x),clamp((lu.y-q.y)*4.,-.30,.30)));
 float k=smoothstep(.40,.72,d)*smoothstep(.03,.14,y)*smoothstep(.62,.3,y);float l=length(q-lu);
 c+=lune(q,lu,.036,lum)*(1.-.65*k)+lum*bas*.38*exp(-length((q-vec2(lu.x,hz))*vec2(2.,4.5)));
 c=mix(c,mix(mix(bas,haut,.62),lum*(.55+.7*exp(-l*5.))*mix(bas,vec3(1.),.45),clamp(.42+(d-e)*3.2,0.,1.)),k*.78);
 float d1=.030+.055*n(vec2(q.x*3.+S.z*30.,1.))+.012*n(vec2(q.x*9.,4.)),d2=.012+.042*n(vec2(q.x*4.4+S.w*30.,7.));
 c=mix(c,mix(bas,haut,.42)*.9,smoothstep(d1,d1-.0025,y));
 float br=fbm(vec2(q.x*2.5-T*.035,y*13.)+6.);c=mix(c,bas*.95+lum*.12,clamp(exp(-abs(y-.03)*26.)*(br*1.6-.25),0.,.7));
 c=mix(c,mix(bas,haut,.78)*.55,smoothstep(d2,d2-.002,y));
 float ve=.65*(n(vec2(T*.33,1.+S.x))-.35)+.35*sin(T*.62)*n(vec2(T*.11,8.));
 vec3 no=haut*.32+vec3(.006,.004,.010);float a1=-cote*as*(.30+.05*S.w);
 float m=palme(q,vec2(a1,hz),.36,1.+S.x*7.,ve,eau);m=max(m,palme(q,vec2(a1-cote*.075,hz),.25,3.+S.y*9.,ve*.9,eau));m=max(m,palme(q,vec2(cote*as*.42,hz+.004),.17,5.+S.z*9.,ve*.8,eau)*.94);m*=1.-.42*eau;
 float he=.012+.020*n(vec2(q.x*17.,3.))*smoothstep(.03,.16,abs(q.x-lu.x*.6))+.016*(1.-.8*eau)*pow(abs(fract(q.x*118.+ve*y*38.+2.6*n(vec2(q.x*31.,2.)))-.5)*2.,1.5)*pow(n(vec2(q.x*37.,9.)),1.6)*1.7;
 m=max(m,smoothstep(he*1.3,he*1.3-.0022,y));c=mix(c,no,m);
 if(eau>.5){c=c*mix(.84,.44,smoothstep(0.,.42,pr))+lum*bas*.55*smoothstep(.22,.62,v.y+.55*exp(-abs(p.x-lu.x)*13.)-.18)*exp(-pr*2.2);}
 gl_FragColor=vec4(fin(c*1.1),1.);}`;

  const FEUILLE = COMMUN + `
vec3 fd(vec2 p){float as=R.x/R.y;vec3 c=mix(vec3(.010,.045,.040),vec3(.045,.155,.115),smoothstep(-.4,.5,p.y+.25*fb2(p*2.4+S.xy*20.)));c+=vec3(.16,.24,.10)*exp(-length((p-vec2(S.x<.5?-.13:.0,.40))*vec2(1.7,2.2))*3.6)*1.7;
 for(int i=0;i<3;i++){float k=float(i),z=5.+3.2*k;vec2 q=p*z+S.zw*30.+k*5.+vec2(.22*sin(T*.23+k),.16*sin(T*.31+k*2.)),id=floor(q),f=q-id-.5;float r=h1(id+k*3.);if(r>.45){vec2 o=(vec2(h1(id+1.7),h1(id+5.3))-.5)*.45;float d=length(f-o),ra=.15+.16*h1(id+9.1);
  float b=smoothstep(ra,ra-.055,d)*(.55+.5*smoothstep(ra*.55,ra,d));c+=mix(vec3(.12,.42,.24),vec3(.75,.72,.36),h1(id+2.9))*b*.17*(.6+.4*sin(T*(.3+.5*r)+r*60.))*(.35+smoothstep(-.35,.45,p.y));}}
 return c;}
vec4 gout(vec2 q){float d=dot(q,q);if(d>1.7)return vec4(0.);float a=smoothstep(1.05,.88,sqrt(d));float h=exp(-dot(q-vec2(-.34,.44),q-vec2(-.34,.44))*17.)*1.5,b=smoothstep(.2,1.,-q.y*.9+q.x*.25)*smoothstep(1.,.62,sqrt(d))*.75;return vec4(h,b,smoothstep(.55,1.,sqrt(d)),a);}
void main(){vec2 p=(gl_FragCoord.xy-.5*R)/R.y;float as=R.x/R.y,cote=S.x<.5?-1.:1.,hz=-.30;p.x*=cote;
 vec3 c;float y=p.y-hz;
 if(y>0.)c=fd(p);else{float t=.34/max(-y,.004);vec2 x=vec2(p.x*t,t);vec2 s=vague(x*2.3+S.x*30.).xy*.10;
  for(int i=0;i<6;i++){vec4 r=Q[i];if(r.w>0.){vec2 e=x-vec2(r.x*cote,r.y);float ec=max(1.,r.y*.36),d=length(e)/ec,f=r.z*.62,w=1.9*sin((d-f)*26.)*exp(-abs(d-f)*(7.-r.z))*exp(-r.z*1.05)*r.w*smoothstep(0.,.12,r.z);s+=e/(ec*d+.04)*w;}}
  vec2 q=vec2(p.x+s.x*.16,2.*hz-p.y+abs(s.y)*.10+s.y*.13);c=fd(q)*mix(.95,.45,smoothstep(0.,.2,-y));c+=vec3(.55,.75,.58)*max(s.y+s.x*.4,0.)*.62;c+=vec3(.9,1.,.85)*smoothstep(.45,.95,s.y)*.5;c=mix(c,vec3(.05,.15,.115),exp(y*45.)*.6);}
 for(int i=0;i<3;i++){float z=float(i),e=20.+z*22.;vec2 q=vec2(p.x+p.y*.05,p.y)*vec2(e,1.5+z*.7);float dc=h1(vec2(floor(q.x),z+S.x));q.y+=T*(2.3+z*.7)+dc*7.;vec2 f=fract(q);float s=h1(vec2(floor(q.x)+.5,floor(q.y)+z*7.));c+=vec3(.6,.85,.72)*step(.72,s)*smoothstep(.13-.02*z,.0,abs(f.x-.5))*smoothstep(0.,.8,f.y)*smoothstep(1.,.93,f.y)*(.10-.022*z)*smoothstep(hz-.12,hz+.1,p.y);}
 float L=.47;vec2 ba=vec2(as*.5+.075,.31);float an=3.62+G.z*.16;vec2 g=p-ba,ax=vec2(cos(an),sin(an));vec2 l=vec2(dot(g,ax),dot(g,vec2(ax.y,-ax.x)));
 float cb=.50+G.z*1.1;l.y+=cb*l.x*l.x-.10*l.x;float s=l.x/L;vec2 tl=vec2(L,-cb*L*L+.10*L),bt=ba+ax*tl.x+vec2(ax.y,-ax.x)*tl.y;
 float w=s>0.&&s<1.?.098*pow(sin(3.14159*pow(s,.70)),.85)*(1.-.18*s):0.;w*=1.+.022*sin(s*42.);
 vec2 om=l+vec2(.004,.016);float ow=s<1.&&s>0.?smoothstep(w+.03,w-.02,abs(om.y)):0.;c*=1.-.38*ow;
 float ma=smoothstep(w,w-.0022,abs(l.y))*step(0.001,w);
 if(ma>0.){float cy=l.y/max(w,.004),a=abs(cy),ve=fract(s*10.5-a*.95*(1.-.3*s)),vd=min(ve,1.-ve)/10.5*L,pl=sin(ve*6.28318);
  float mi=exp(-l.y*l.y/(.0000045+.000012*(1.-s))),v2=exp(-vd*vd*420000.)*(1.-.55*a),fi=n(l*vec2(230.,230.))*.6+n(l*110.)*.4;
  vec3 f=mix(vec3(.035,.20,.075),vec3(.13,.46,.13),smoothstep(-1.,1.,cy+.3*pl));f*=.80+.17*pl*(cy>0.?1.:-1.)+.20*fi;f+=vec3(.20,.36,.08)*exp(-length(p-vec2(.05,.24))*7.)*.75;
  f+=vec3(.20,.36,.14)*(mi*.95+v2*.42);f*=1.-.32*smoothstep(.82,1.,a);f+=vec3(.55,.8,.62)*.13*smoothstep(.55,1.,n(l*vec2(9.,26.)+3.))*(1.-a);
  for(int i=0;i<3;i++){float k=float(i),z=22.+17.*k;vec2 q=l*z+k*4.+vec2(0.,S.z*9.),id=floor(q),e=q-id-.5;float r=h1(id+k*11.+S.w*7.);if(r>.62){vec2 o=(vec2(h1(id+2.1),h1(id+6.2))-.5)*.42;float ra=(.13+.19*h1(id+4.4)),vi=smoothstep(1.,.8,abs((id.y+.5+o.y-S.z*9.-k*4.)/z)/max(w,.004)+.12);
   vec2 u=(e-o)/ra;u=vec2(dot(u,ax),dot(u,vec2(ax.y,-ax.x)));if(vi>.0){vec4 d=gout(u);float so=smoothstep(1.35,.5,length(u+vec2(.2,.34)))*(1.-d.w);f*=1.-.42*so*vi;vec3 gc=f*(1.12-.42*d.z)+vec3(.25,.5,.2)*d.y+vec3(.95,1.,.95)*d.x;f=mix(f,gc,d.w*vi);}}}
  c=mix(c,f,ma);}
 for(int i=0;i<2;i++){float t=i==0?G.x:1.;if(i==1&&G.y<=0.)continue;float ra=.0045+.0105*t;vec2 o=bt+vec2(0.,-ra*.72);if(i==1)o.y-=G.y;if(i==1&&o.y<hz-.05)continue;
  vec2 u=(p-o)/ra;float et=i==0?.18+.35*t*t:.12;if(u.y>0.)u.x*=1.+et*u.y*1.6;u.y*=u.y>0.?1.-.32*et:1.;vec4 d=gout(u);
  if(d.w>0.){vec3 e=fd(vec2(p.x-u.x*.12,-p.y*.4+.16-u.y*.16))*2.1+vec3(.05,.12,.07);e=e*(1.-.55*d.z)+vec3(.45,.75,.45)*d.y+vec3(1.)*d.x;c=mix(c,e,d.w);}c+=vec3(.6,.9,.7)*.10*exp(-length(p-o)*70.)*t;}
 float vo=fbm(vec2(p.x*2.-T*.03,p.y*6.)+11.);c=mix(c,vec3(.10,.24,.19),clamp(exp(-abs(y-.01)*17.)*(vo*1.4-.25),0.,.55));
 gl_FragColor=vec4(fin(c*1.12),1.);}`;

  /* [nom, dessin, réglages K, finesse (1 = un point par pixel CSS), son] */
  const SCENES = {
    mer: ['La mer', MER, [0, 0, 0, 0], 1, 'mer'], phare: ['Le phare', MER, [1, 0, 0, 0], 1, 'mer'], feuille: ['Après la pluie', FEUILLE, [0, 0, 0, 0], 1.15, 'pluie'],
    cascade: ['La cascade', CASCADE, [0, 0, 0, 0], .9, 'eau'], aurore: ['L’aurore boréale', AURORE, [0, 0, 0, 0], .8, 'nuit'], etoiles: ['Le ciel qui tourne', ETOILES, [0, 0, 0, 0], 1.35, 'nuit'],
    dunes: ['Le vent sur les dunes', DUNES, [0, 0, 0, 0], .9, 'vent'], nuages: ['Au-dessus des nuages', NUAGES, [0, 0, 0, 0], .62, 'vent'], oasis: ['L’oasis', OASIS, [0, 0, 0, 0], 1.1, 'vent'],
    sous: ['Sous la mer', SOUS, [0, 0, 0, 0], .9, 'fond'], orage: ['L’orage au loin', MER, [0, 1, 0, 0], .95, 'pluie'], volcan: ['Le volcan', VOLCAN, [0, 0, 0, 0], .9, 'grave'] };
  /* les scènes fortes (orage, volcan) ne viennent jamais au hasard : c'est le sujet de la vidéo qui les demande */
  const CALMES = ['mer', 'aurore', 'cascade', 'nuages', 'phare', 'dunes', 'feuille', 'etoiles', 'sous', 'oasis'];
  const VERS = { mer: 'mer', lac: 'mer', eau: 'cascade', 'lac-rose': 'oasis', monts: 'nuages', pic: 'nuages', dunes: 'dunes', 'dunes-nuit': 'dunes', pierres: 'dunes', route: 'etoiles', dattes: 'oasis', the: 'feuille', livres: 'aurore', plume: 'feuille', tapis: 'etoiles', lampe: 'phare', maison: 'oasis', village: 'etoiles' };
  const VIDEO = ['lecteur', 'ecoute', 'avance', 'clip'];

  const F = window.Fonds = { actif: false, force: null, NOMS: Object.fromEntries(Object.entries(SCENES).map(([k, v]) => [k, v[0]])), CALMES, VERS };
  F.pour = (cle, i = 0) => ({ scene: CALMES[(hache('14 ' + cle) % 10 + i * 3) % 10], graine: hache(cle + ':' + i) });

  /* ---------- le dessin ---------- */
  let pas = 30, quandNeuf = 0, fixeQ = false, gl = null, toile = null, voile = null, prg = {}, cours = null, vouloir = null, T = 0, avantMs = 0, dernier = 0, ech = 1, lents = 0, vus = 0, moy = 33, fige = '', hasard = Math.random, perdu = false, pret2 = false;
  const ETAT = { g: [0, 0, 0, 0], q: [] };
  function textures() {
    const n = 256, a = new Uint8Array(n * n * 4), al = suite(20261230); for (let i = 0; i < a.length; i++) a[i] = al() * 256;
    /* une houle qui se raccorde sur ses bords : hauteur (r) et pentes (g, b) */
    const w = [], h = new Float32Array(n * n * 3), m = [1e-6, 1e-6];
    while (w.length < 26) { const x = Math.round((al() - .5) * 26), y = Math.round((al() - .35) * 22), k = Math.hypot(x, y); if (k < 2 || k > 15) continue; w.push([x, y, 1 / k ** 1.35, al() * 6.283]); }
    const tau = 2 * Math.PI / n;
    for (const [kx, ky, am, ph] of w) for (let j = 0, o = 0; j < n; j++) for (let i = 0; i < n; i++, o += 3) { const p = (kx * i + ky * j) * tau + ph, s = Math.sin(p), c = Math.cos(p) * am; h[o] += s * am; h[o + 1] += c * kx; h[o + 2] += c * ky; }
    for (let o = 0; o < h.length; o += 3) { m[0] = Math.max(m[0], Math.abs(h[o])); m[1] = Math.max(m[1], Math.abs(h[o + 1]), Math.abs(h[o + 2])); }
    const b = new Uint8Array(n * n * 4); for (let i = 0; i < n * n; i++) { b[i * 4] = 127.5 + 127 * h[i * 3] / m[0]; b[i * 4 + 1] = 127.5 + 127 * h[i * 3 + 1] / m[1]; b[i * 4 + 2] = 127.5 + 127 * h[i * 3 + 2] / m[1]; b[i * 4 + 3] = 255; }
    [a, b].forEach((d, k) => { gl.activeTexture(gl.TEXTURE0 + k); gl.bindTexture(gl.TEXTURE_2D, gl.createTexture()); gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, n, n, 0, gl.RGBA, gl.UNSIGNED_BYTE, d); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, k ? gl.LINEAR_MIPMAP_LINEAR : gl.LINEAR); if (k) gl.generateMipmap(gl.TEXTURE_2D); });
  }
  let para = null;
  function prepare() {
    prg = {}; cours = null; para = gl.getExtension('KHR_parallel_shader_compile'); textures();
    gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW); gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
  }
  function ouvre() {
    if (toile) return !!gl; toile = document.createElement('canvas'); toile.className = 'vivantf'; toile.setAttribute('aria-hidden', 'true');
    const o = { alpha: false, antialias: false, depth: false, stencil: false, powerPreference: 'low-power' };
    try { gl = toile.getContext('webgl', o); } catch { gl = null; }
    /* appareil sans carte graphique : moins de points et moins d'images, pour que les boutons répondent toujours */
    if (gl) { const i = gl.getExtension('WEBGL_debug_renderer_info'); if (/swiftshader|llvmpipe|software/i.test(i ? gl.getParameter(i.UNMASKED_RENDERER_WEBGL) : '')) { ech = Math.min(ech, .5); pas = 62; } }
    if (gl && !(gl.getShaderPrecisionFormat(gl.FRAGMENT_SHADER, gl.HIGH_FLOAT)?.precision >= 23)) gl = null;
    if (!gl) return false; voile = document.createElement('canvas'); voile.className = 'vivantf avantf'; voile.setAttribute('aria-hidden', 'true');
    toile.addEventListener('webglcontextlost', e => { e.preventDefault(); perdu = true; F.actif = false; toile.parentNode?.classList.remove('vit1'); });
    toile.addEventListener('webglcontextrestored', () => { perdu = false; prepare(); });
    prepare(); return true;
  }
  /* le dessin se prépare à côté : l'ancien fond reste tant que le nouveau n'est pas prêt */
  function programme(src) {
    let x = prg[src]; if (!x) { x = prg[src] = { p: gl.createProgram() }; for (const [t, s] of [[gl.VERTEX_SHADER, 'attribute vec2 a;void main(){gl_Position=vec4(a,0.,1.);}'], [gl.FRAGMENT_SHADER, src]]) { const h = gl.createShader(t); gl.shaderSource(h, s); gl.compileShader(h); gl.attachShader(x.p, h); x['h' + t] = h; } gl.bindAttribLocation(x.p, 0, 'a'); gl.linkProgram(x.p); return null; }
    if (x.u || x.rate) return x; if (para && !gl.getProgramParameter(x.p, para.COMPLETION_STATUS_KHR)) return null;
    if (!gl.getProgramParameter(x.p, gl.LINK_STATUS)) { x.rate = gl.getShaderInfoLog(x['h' + gl.FRAGMENT_SHADER]) || gl.getProgramInfoLog(x.p) || 'lien'; if (!gl.isContextLost()) console.error('fonds.js : ' + x.rate); return x; }
    x.u = {}; for (const n of ['R', 'T', 'S', 'K', 'G', 'Q', 'N', 'W']) x.u[n] = gl.getUniformLocation(x.p, n); return x;
  }
  /* la goutte grossit, tombe, la feuille remonte ; l'éclair est une lueur douce et lointaine, jamais un clignotement */
  const nat = {};
  function vit(k, dt) {
    const n = nat, g = ETAT.g; if (n.k !== k) { Object.assign(n, { k, gr: .35, v: .11, ch: -1, pli: 0, vp: 0, pl: .4, ec: 4 + hasard() * 6, el: 0 }); g.fill(0); ETAT.q = []; }
    if (k === 'feuille') {
      for (const r of ETAT.q) r[2] += dt; ETAT.q = ETAT.q.filter(r => r[2] < 4.2);
      const rond = (x, z, f) => { if (ETAT.q.length >= 6) { const i = ETAT.q.findIndex(r => r[3] < .9); ETAT.q.splice(Math.max(0, i), 1); } ETAT.q.push([x, z, 0, f]); };
      n.gr += n.v * dt * (.6 + n.gr); const la = toile.width / toile.height; if (n.ch >= 0) { n.vc += 1.15 * dt; n.ch += n.vc * dt; if (n.ch > n.haut) { rond(n.bx, .34 / .055, 1.25); n.ch = -1; F.plouf?.(1); } }
      if (n.gr >= 1 && n.ch < 0) { n.gr = 0; n.v = .09 + hasard() * .32; n.vp -= 1.9; n.ch = .0001; n.vc = .02; const c = .5 + n.pli * 1.1, a = 3.62 + n.pli * .16, L = .47, y = -c * L * L + .1 * L; n.bx = (la * .5 + .075 + Math.cos(a) * L + Math.sin(a) * y) * .34 / .055; n.haut = .31 + Math.sin(a) * L - Math.cos(a) * y + .355; }
      n.pl -= dt; if (n.pl < 0) { n.pl = .25 + hasard() ** 2 * 2.6; if (hasard() < .45) { n.vp += .5 + hasard() * .7; n.gr = Math.min(1, n.gr + .12); } else { const z = 1.7 + hasard() * 4.5; rond((hasard() - .5) * la * z / .34, z, .35 + hasard() * .4); } }
      n.vp += (-(n.pli - .22 * n.gr) * 34 - n.vp * 2.1) * dt; n.pli += n.vp * dt; g[0] = n.gr; g[1] = n.ch > 0 ? n.ch : 0; g[2] = n.pli + .05 * Math.sin(T * .5) + .035 * Math.sin(T * 1.13);
    } else if (k === 'orage') { n.ec -= dt; if (n.ec < 0) { n.ec = 9 + hasard() * 15; n.el = .55 + hasard() * .45; n.mt = 0; g[1] = (hasard() - .5) * .9; F.gronde?.(n.el); } n.mt = Math.min(1, (n.mt ?? 0) + dt * 2.2); n.el *= Math.exp(-dt * 1.15); g[0] = n.el * n.mt; }
  }
  function peins(c, dt) {
    const s = SCENES[c.scene], x = programme(s[1]); if (!x || x.rate) return false;
    const w = toile.clientWidth, h = toile.clientHeight; if (!w || !h) return false;
    const q = s[3] * ech * c.fin, W = Math.max(90, Math.round(w * q)), H = Math.max(120, Math.round(h * q)); if (toile.width !== W || toile.height !== H) { toile.width = W; toile.height = H; }
    vit(c.scene, dt); gl.viewport(0, 0, W, H); gl.useProgram(x.p); const u = x.u;
    gl.uniform2f(u.R, W, H); gl.uniform1f(u.T, c.t0 + T); gl.uniform4fv(u.S, c.s); gl.uniform4fv(u.K, c.scene === 'etoiles' && c.fin < 1 ? [1, 0, 0, 0] : s[2]); gl.uniform4fv(u.G, ETAT.g); gl.uniform1i(u.N, 0); gl.uniform1i(u.W, 1);
    if (u.Q) { const a = new Float32Array(24); ETAT.q.forEach((r, i) => a.set(r, i * 4)); gl.uniform4fv(u.Q, a); }
    gl.drawArrays(gl.TRIANGLES, 0, 3); return true;
  }
  const memo = (a, b) => a && b && a.scene === b.scene && a.graine === b.graine;
  /* dans la maquette, la liste des nouveautés cache l'appli : rien ne tourne dessous */
  F.couvert = () => { const l = document.getElementById('liste'); return !!l && l.getClientRects().length > 0; };
  function boucle(ms) {
    requestAnimationFrame(boucle); if (!vouloir || document.hidden || perdu || !toile?.isConnected || F.couvert()) { avantMs = ms; return; }
    const neuf = !memo(cours, vouloir); if (!neuf && ms - dernier < pas) return; /* l'écran glisse d'abord, le paysage suit */ if (neuf && performance.now() - quandNeuf < 260) return; if (!toile.clientWidth) { avantMs = ms; return; }
    const r = reduit.matches, cle = vouloir.scene + vouloir.graine + toile.clientWidth + 'x' + toile.clientHeight; if (r && !neuf && fige === cle) return;
    const dt = Math.min(.1, Math.max(0, (ms - avantMs) / 1000)); avantMs = ms;
    if (neuf) { const x = programme(SCENES[vouloir.scene][1]); if (!x) return; if (x.rate) { vouloir = null; F.actif = false; toile.parentNode?.classList.remove('vit1'); return; }
      if (cours && pret2) { peins(cours, 0); voile.width = toile.width; voile.height = toile.height; voile.getContext('2d').drawImage(toile, 0, 0); voile.classList.remove('part'); void voile.offsetWidth; voile.classList.add('part'); }
      cours = vouloir; lents = vus = 0; }
    if (!r) T += dt; if (!peins(cours, r ? 0 : dt)) return; fige = cle; dernier = ms; pret2 = true; if (!F.actif) { F.actif = true; } toile.parentNode?.classList.add('vit1');
    /* trop lent : moins de points, jamais moins de mouvement */
    if (!neuf && dt) { moy += (dt * 1000 - moy) * .08; if (++vus > 14) { if (!fixeQ && moy > pas + 14 && ech > .34) { ech = Math.max(.34, ech * (moy > pas + 50 ? .7 : .86)); vus = 0; moy = pas + 6; } } }
  }
  /* pose un fond dans `boite` (.fond) ; fin : 1 pour une leçon, moins ailleurs */
  F.montre = (boite, scene, graine, fin = 1) => {
    if (!ouvre()) return false; if (toile.parentNode !== boite) { boite.append(toile, voile); pret2 = false; if (cours) boite.classList.add('vit1'); }
    if (!SCENES[scene]) scene = 'mer'; const n = { scene, graine, fin }; if (memo(vouloir, n)) { vouloir.fin = fin; return true; }
    const a = suite(graine); n.s = [a(), a(), a(), a()]; n.t0 = 40 + a() * 500; quandNeuf = performance.now(); vouloir = n; return true; };
  F.eteint = () => { vouloir = null; };
  F.mesure = () => ({ scene: cours?.scene, ips: +(1000 / moy).toFixed(1), echelle: +ech.toFixed(2), points: toile && [toile.width, toile.height] });
  F.scene = () => vouloir?.scene; F.qualite = x => { ech = x; fixeQ = true; pas = 30; }; F.essai = (t, a) => { T = t; if (a) hasard = suite(a); };
  requestAnimationFrame(boucle);

  /* ---------- les sons : du souffle filtré, jamais une note ni un instrument, jamais un animal ---------- */
  const SONS = { auto: ['Comme le paysage', 'Image'], mer: ['La mer', 'Wave'], eau: ['L’eau qui coule', 'Drop'], pluie: ['La pluie', 'Pluie'], vent: ['Le vent', 'Cloud'], nuit: ['La nuit', 'Crescent'] };
  const lis = () => { try { return JSON.parse(localStorage.getItem('durus-nature')) || {}; } catch { return {}; } };
  const REG = { on: true, son: 'auto', vol: .7, ...lis() }, garde = () => { try { localStorage.setItem('durus-nature', JSON.stringify(REG)); } catch { /* sans mémoire */ } };
  F.REG = REG; F.SONS = SONS; F.nomSon = () => SONS[REG.son]?.[0];
  let ctx = null, maitre = null, scn = null, voulu = false, vP = false, vQ = 0, bases = null, geste = false, silence = true;
  for (const e of ['pointerdown', 'keydown']) addEventListener(e, () => { geste = true; }, { capture: true, passive: true });
  function son0() {
    if (ctx) return true; const C = window.AudioContext || window.webkitAudioContext; if (!C || !geste) return false; try { ctx = new C({ latencyHint: 'playback' }); } catch { return false; }
    maitre = ctx.createGain(); maitre.gain.value = 0; const li = ctx.createDynamicsCompressor(); li.threshold.value = -14; li.ratio.value = 5; maitre.connect(li).connect(ctx.destination);
    /* trois souffles de longueurs sans rapport : ensemble, ils ne se répètent pas avant des heures */
    bases = [[7.31, 'b'], [11.17, 'r'], [5.83, 'b']].map(([s, t]) => { const n = Math.floor(s * ctx.sampleRate), b = ctx.createBuffer(2, n, ctx.sampleRate); for (let c = 0; c < 2; c++) { const d = b.getChannelData(c); let l = 0, m = 0; for (let i = 0; i < n; i++) { const w = Math.random() * 2 - 1; if (t === 'r') { l = (l + .02 * w) / 1.02; d[i] = l * 3.4; } else { m = .97 * m + .03 * w; d[i] = w * .32 + m * 1.6; } } const f = Math.floor(.12 * ctx.sampleRate); for (let i = 0; i < f; i++) { const k = i / f; d[i] = d[i] * Math.sqrt(k) + d[n - f + i] * Math.sqrt(1 - k); } } b.fin = (n - Math.floor(.12 * ctx.sampleRate)) / ctx.sampleRate; return b; });
    return true;
  }
  /* un souffle : bruit -> filtre -> volume -> côté ; chacun dérive au hasard */
  function souffle(o, k, type, f, q, v, pan = 0) {
    const s = ctx.createBufferSource(), fi = ctx.createBiquadFilter(), g = ctx.createGain(); s.buffer = bases[k]; s.loop = true; s.loopEnd = bases[k].fin; fi.type = type; fi.frequency.value = f; fi.Q.value = q; g.gain.value = v; s.connect(fi).connect(g);
    if (ctx.createStereoPanner) { const p = ctx.createStereoPanner(); p.pan.value = pan; g.connect(p).connect(o.sortie); } else g.connect(o.sortie); s.start(0, Math.random() * 4); o.src.push(s); return { f: fi.frequency, g: g.gain, q: fi.Q };
  }
  const vers = (p, v, t) => p.setTargetAtTime(v, ctx.currentTime, t), entre = (a, b) => a + Math.random() * (b - a);
  const plus = (o, a, b, f) => { const t = () => { if (o.mort) return; if (!silence) f(); o.t = [...(o.t || []).slice(-20), setTimeout(t, entre(a, b) * 1000)]; }; t(); };
  /* une goutte ou une bulle : un petit son rond qui monte et s'éteint */
  function goutte(o, f, v, d = .07, m = 1.5) { const t = ctx.currentTime + Math.random() * .03, s = ctx.createOscillator(), g = ctx.createGain(); s.frequency.setValueAtTime(f, t); s.frequency.exponentialRampToValueAtTime(f * m, t + d); g.gain.setValueAtTime(0, t); g.gain.linearRampToValueAtTime(v, t + .004); g.gain.exponentialRampToValueAtTime(.0001, t + d); s.connect(g); if (ctx.createStereoPanner) { const p = ctx.createStereoPanner(); p.pan.value = entre(-.7, .7); g.connect(p).connect(o.sortie); } else g.connect(o.sortie); s.start(t); s.stop(t + d + .02); }
  const FAIRE = {
    mer(o) { const l = souffle(o, 1, 'lowpass', 240, .3, .5); [-.45, .4].forEach((pan, i) => { const c = souffle(o, i ? 2 : 0, 'lowpass', 500, .2, .02, pan), e = souffle(o, i ? 0 : 2, 'highpass', 2600, .2, 0, pan * .6);
      plus(o, 7 + i * 2, 13 + i * 3, () => { const f = entre(.55, 1), m = entre(1.3, 2.2); vers(c.g, .34 * f, m * .5); vers(c.f, 900 + 900 * f, m * .6); vers(l.g, .7, m); setTimeout(() => { if (o.mort) return; vers(e.g, .055 * f, .5); vers(c.g, .05, 2.3); vers(c.f, 380, 2.1); }, m * 1000); setTimeout(() => { if (o.mort) return; vers(e.g, .003, 1.9); vers(l.g, .42, 2.5); }, m * 1000 + 900); }); }); },
    eau(o) { const a = souffle(o, 0, 'bandpass', 900, .6, .17, -.3), b = souffle(o, 2, 'bandpass', 2300, .8, .06, .35); souffle(o, 1, 'lowpass', 420, .3, .26); plus(o, .5, 1.6, () => { vers(a.f, entre(650, 1250), .5); vers(a.g, entre(.11, .2), .6); vers(b.f, entre(1700, 3100), .4); vers(b.g, entre(.03, .075), .5); }); plus(o, .05, .32, () => goutte(o, entre(420, 1500), entre(.006, .03), entre(.04, .11), entre(1.2, 1.9))); },
    pluie(o) { const a = souffle(o, 0, 'highpass', 1500, .2, .07, -.4), b = souffle(o, 2, 'bandpass', 4200, .3, .05, .4); souffle(o, 1, 'lowpass', 300, .2, .16); plus(o, 2, 6, () => { vers(a.g, entre(.035, .09), 2); vers(b.g, entre(.02, .065), 2.4); }); plus(o, .08, .6, () => goutte(o, entre(900, 2600), entre(.004, .018), entre(.025, .06), entre(.7, 1.25))); },
    vent(o) { const g = souffle(o, 1, 'lowpass', 260, .4, .45), a = souffle(o, 0, 'bandpass', 420, 1.6, .06, -.4), b = souffle(o, 2, 'bandpass', 700, 2.2, .025, .45); plus(o, 1.8, 6, () => { const f = Math.random() ** 1.6; vers(g.g, .28 + .5 * f, 1.6); vers(g.f, 180 + 330 * f, 1.8); vers(a.g, .025 + .14 * f, 1.4); vers(a.f, 300 + 420 * f, 1.7); vers(b.g, .006 + .05 * f * f, 1.9); vers(b.f, 520 + 600 * f, 2.2); }); },
    nuit(o) { const g = souffle(o, 1, 'lowpass', 170, .3, .3), a = souffle(o, 0, 'bandpass', 520, .5, .018, .3); plus(o, 4, 10, () => { vers(g.g, entre(.2, .42), 3); vers(a.g, entre(.006, .035), 3); vers(a.f, entre(380, 760), 3); }); plus(o, 3, 11, () => goutte(o, entre(700, 1200), entre(.01, .024), entre(.06, .1), entre(1.3, 1.7))); },
    fond(o) { const g = souffle(o, 1, 'lowpass', 210, 1.2, .62); plus(o, 3, 7, () => { vers(g.f, entre(130, 270), 2.5); vers(g.g, entre(.45, .75), 2.5); }); plus(o, 1.2, 6, () => { const n = 2 + Math.random() * 6 | 0; for (let i = 0; i < n; i++) setTimeout(() => o.mort || goutte(o, entre(260, 620), entre(.012, .04), entre(.05, .12), entre(1.4, 2)), i * entre(50, 130)); }); },
    grave(o) { const g = souffle(o, 1, 'lowpass', 95, .8, .9), a = souffle(o, 0, 'lowpass', 320, .3, .05); plus(o, 1.5, 5, () => { vers(g.g, entre(.55, 1.2), 1.2); vers(g.f, entre(70, 135), 1.5); vers(a.g, entre(.02, .09), 1.2); }); },
  };
  F.plouf = () => { if (scn?.k === 'pluie' && !silence) goutte(scn, entre(520, 760), .06, .11, 1.75); };
  F.gronde = f => { const o = scn; if (o?.k !== 'pluie' || silence) return; setTimeout(() => { if (o.mort) return; const g = souffle(o, 1, 'lowpass', 90, .7, 0); vers(g.g, .8 * f, .5); setTimeout(() => o.mort || vers(g.g, 0, 1.6), 1300); }, entre(1800, 3800)); };
  function stoppe() { const o = scn; scn = null; if (!o) return; o.mort = true; (o.t || []).forEach(clearTimeout); vers(o.sortie.gain, 0, .5); setTimeout(() => { o.src.forEach(s => { try { s.stop(); } catch { /* déjà fini */ } }); o.sortie.disconnect(); }, 2600); }
  function joue(k) { if (scn?.k === k) return; stoppe(); const o = scn = { k, src: [], sortie: ctx.createGain() }; o.sortie.gain.value = 0; o.sortie.connect(maitre); FAIRE[k](o); vers(o.sortie.gain, 1, .9); }
  F.voix = p => { vP = !!p; vQ = performance.now(); };
  const quelSon = () => REG.son === 'auto' ? SCENES[vouloir?.scene]?.[4] || 'nuit' : REG.son;
  /* cinq fois par seconde : la voix d'abord. Le Coran, un micro ouvert ou un message : silence complet. */
  F.regleSon = (permis, parle) => {
    const p = permis && REG.on && !document.hidden; voulu = p; if (p && !son0()) return; if (!ctx) return; if (p && ctx.state === 'suspended') ctx.resume().catch(() => {});
    if (p) joue(quelSon()); const dit = performance.now() - vQ < 1000 ? vP : parle; const tait = !p || dit;
    if (tait !== silence || !tait) { maitre.gain.cancelScheduledValues(ctx.currentTime); vers(maitre.gain, tait ? 0 : REG.vol, tait ? .09 : 1.1); } silence = tait;
    if (!p && scn) { const o = scn; F.fin1 ||= setTimeout(() => { F.fin1 = 0; if (!voulu && scn === o) { stoppe(); setTimeout(() => { if (!voulu) ctx.suspend().catch(() => {}); }, 2700); } }, 900); } };
  document.addEventListener('visibilitychange', () => { if (document.hidden && ctx) { maitre.gain.setTargetAtTime(0, ctx.currentTime, .05); silence = true; } });
  F.etatSon = () => ({ on: REG.on, joue: scn?.k || null, silence, ctx: ctx?.state || null, gain: maitre ? +maitre.gain.value.toFixed(3) : 0 });
  F.analyse = () => { if (!ctx) return null; const a = ctx.createAnalyser(); a.fftSize = 2048; maitre.connect(a); return () => { const d = new Float32Array(2048); a.getFloatTimeDomainData(d); return Math.sqrt(d.reduce((s, x) => s + x * x, 0) / 2048); }; };
  F.bascule = () => { REG.on = !REG.on; garde(); return REG.on; }; F.choisir = k => { if (SONS[k]) { REG.son = k; REG.on = true; garde(); } }; F.volume = v => { REG.vol = v; garde(); };
})();

/* ---------- branché sur l'appli ---------- */
(window.LOTS = window.LOTS || []).push(api => {
  const { E, F: FE, A, DEMO, TICK, NOMF, NOMV, ic, bt, retour, dessine } = api, N = window.Fonds, S = () => api.S, q = s => api.boite?.querySelector(s);
  const TRAIT = { Drop: '<path d="M12 3.500c3.200 4 5.500 6.900 5.500 10a5.500 5.500 0 0 1-11 0c0-3.100 2.300-6 5.500-10z"/>', Feuilles: '<path d="M5 19c0-9 5-14 15-14 0 10-5 15-13 14M5 21c1-5 4-8 9-10"/>', NatureOff: '<path d="M5 19c0-9 5-14 15-14 0 10-5 15-13 14M5 21c1-5 4-8 9-10M4 4l16 16"/>' };
  for (const k in TRAIT) api.ICONES[k] ||= TRAIT[k]; api.ICONES.Pluie ||= '<path d="M7 15a4 4 0 0 1-.3-8 5.500 5.500 0 0 1 10.500 1.200A3.500 3.500 0 0 1 16.500 15zM8 18l-1 2.500M12.500 18l-1 2.500M17 18l-1 2.500"/>';

  /* chaque écran a son fond ; une vidéo garde toujours le sien ; les onglets en changent chaque jour */
  const jour = Math.floor(Date.now() / 864e5), ONGL = { jour: 'mer', sentier: 'nuages', coran: 'etoiles', explorer: 'dunes', famille: 'oasis' };
  const quel = (n, v, r) => { const s = S(), l = s.l; if (N.force) return [N.force, 7]; if (n === 'paysages') return [s.pay.k, s.pay.g];
    if (['lecteur', 'ecoute', 'avance'].includes(n) && l) { if (l.fondv) return [l.fondv, 11]; const p = l.s ? N.pour(l.s, +l.i || 0) : N.pour(l.t0 || l.im || n, 0); return [p.scene, p.graine]; }
    if (ONGL[n]) return [ONGL[n], jour * 31 + n.length]; return [N.VERS[r.scene] || 'mer', (r.scene || n).length * 97 + (n.charCodeAt(0) || 0)]; };
  const brancheE = n => { const avant = E[n]; if (avant.nature) return; E[n] = v => { const r = avant(v); r.apres = (a => z => { a?.(z); const f = q('.fond'); if (!f) return; if (r.type === 'rien' || !r.scene && n !== 'paysages') return N.eteint(); const [k, g] = quel(n, v, r); N.montre(f, k, g, ['lecteur', 'ecoute', 'avance', 'paysages'].includes(n) ? 1 : .8); })(r.apres); return r; }; E[n].nature = true; };

  /* les paysages, un par un */
  const LISTE = ['mer', 'feuille', 'cascade', 'aurore', 'etoiles', 'dunes', 'nuages', 'phare', 'oasis', 'sous', 'orage', 'volcan'];
  E.paysages = () => { const p = S().pay ||= { k: 'mer', g: 5 }; const i = LISTE.indexOf(p.k); return { scene: 'mer', type: 'plein', cl: 'paysg', seul: 1, barre: ' ', corps: `<header class="tete">${retour}<span class="f-titre"><small>${i + 1} sur ${LISTE.length}</small><b>${N.NOMS[p.k]}</b></span><span class="droite">${N.bouton()}</span></header><div class="f-vide"></div><div class="f-bas"><button class="f-gd" data-a="paysage:-1" aria-label="Paysage d’avant">${ic('Prev')}</button><button class="f-autre" data-a="paysage:0">${ic('Image')}Le même, autrement</button><button class="f-gd" data-a="paysage:1" aria-label="Paysage suivant">${ic('Next')}</button></div>` }; };
  NOMV.paysages = 'Paysages'; NOMF.sons = 'Sons de la nature';
  A.paysage = d => { const p = S().pay; if (+d) { p.k = LISTE[(LISTE.indexOf(p.k) + +d + LISTE.length) % LISTE.length]; p.g = 5; } else p.g += 13; dessine(); };
  A.paysages = () => api.aller({ n: 'paysages' });

  /* un toucher : allumé ou coupé ; la feuille sert seulement à choisir */
  N.bouton = () => `<button class="icone f-son ${N.REG.on ? 'on' : ''}" data-a="natson" aria-pressed="${N.REG.on}" aria-label="Sons de la nature">${ic(N.REG.on ? 'Feuilles' : 'NatureOff')}</button>`;
  A.natson = () => { const on = N.bascule(); regle(); dessine(); api.dire(on ? 'Sons de la nature' : 'Sons coupés'); };
  A.natchoix = k => { if (k === 'non') { if (N.REG.on) N.bascule(); } else N.choisir(k); regle(); dessine(); };
  A.natvol = v => { N.volume(+v); regle(); dessine(); };
  FE.sons = () => `<h2>Sons de la nature</h2><div class="f-sons">${[...Object.entries(N.SONS), ['non', ['Silence', 'NatureOff']]].map(([k, [t, i]]) => { const on = k === 'non' ? !N.REG.on : N.REG.on && N.REG.son === k; return `<button data-a="natchoix:${k}" class="${on ? 'on' : ''}" aria-pressed="${on}"><i>${ic(i)}</i><b>${t}</b></button>`; }).join('')}</div><div class="f-vol" role="group" aria-label="Volume">${[[.35, 'Doux'], [.7, 'Moyen'], [1.1, 'Plus fort']].map(([v, t]) => `<button data-a="natvol:${v}" class="${N.REG.vol === v ? 'on' : ''}" aria-pressed="${N.REG.vol === v}">${t}</button>`).join('')}</div><p class="f-note">${ic('Mic')}<span>Dès qu’il parle, la nature se tait. Et toujours pendant le Coran.</span></p>`;

  /* la voix d'abord */
  const regle = () => { const s = S(); if (!s || !api.boite?.isConnected) return N.regleSon(false, true); const n = api.vue().n, coran = s.son === 'coran' && s.c?.joue;
    const permis = ['lecteur', 'ecoute', 'avance', 'paysages'].includes(n) && !coran && s.voix === null && !s.maj && !document.body.classList.contains('dicte') && !window.speechSynthesis?.speaking && !N.couvert() && !!api.boite.getClientRects().length;
    N.regleSon(permis, n !== 'paysages' && !!(s.son === 'film' && s.l?.joue || s.av?.joue)); };
  setInterval(regle, 200);

  /* sur les écrans d'écoute, le bouton est posé ici si l'écran ne l'a pas déjà */
  const ecouteA = E.ecoute; E.ecoute = v => { const r = ecouteA(v); if (S().l && !r.corps.includes('f-son')) r.corps = r.corps.replace('</header>', `</header><div class="f-coin">${N.bouton()}</div>`); return r; };

  DEMO.fpaysages = ['', () => { const s = S(); s.pay = { k: 'mer', g: 5 }; s.pile.push({ n: 'paysages' }); }];
  DEMO.fgoutte = ['', () => { const s = S(); s.pay = { k: 'feuille', g: 5 }; s.pile.push({ n: 'paysages' }); }];
  DEMO.fsons = ['', () => { const s = S(); s.pay = { k: 'mer', g: 31 }; s.pile.push({ n: 'paysages' }); s.feuille = 'sons'; }];
  DEMO.fpartout = ['', () => { S().pile = [{ n: 'sentier' }]; }];
  /* en dernier : tous les écrans des autres lots sont déjà là, ceux d'app.js aussi */
  Object.keys(E).forEach(brancheE);
});
(window.NEUFS_LOTS = window.NEUFS_LOTS || []).push(
  { v: 16, k: 'fpaysages', nom: 'Douze paysages vivants', i: 'Image', im: 'mer', d: 'Touche les flèches. « Autrement » change la lumière et la lune.' },
  { v: 16, k: 'fgoutte', nom: 'La goutte sur la feuille', i: 'Drop', im: 'plume', d: 'Regarde : elle grossit, la feuille plie, et elle tombe.' },
  { v: 16, k: 'fsons', nom: 'Les sons de la nature', i: 'Feuilles', im: 'eau', d: 'Choisis un son. La feuille en haut le coupe en un toucher.' },
  { v: 16, k: 'fpartout', nom: 'La nature partout', i: 'Sun', im: 'monts', d: 'Change d’onglet : chacun a son paysage, qui bouge doucement.' });
