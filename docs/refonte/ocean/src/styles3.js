/* Quatre manières de dessiner. L'image est peinte à l'avance par les programmes de peints/ ; ici, seulement ce qui bouge. IMAGES : { clé: [image, repères] }. */
window.Styles = (() => {
const S = {
 flou: { nom: 'Flou de rêve', court: 'Flou', lieux: { neige: ['La neige', .10, [.80,.92,1.], `
  c+=vec3(1.,.60,.28)*f.g*.20*(n(vec2(T*.9,3.))-.35);c=mix(c,vec3(.52,.76,.79),.34*f.r*pow(fbm(vec2(p.x*3.2-T*.018,p.y*7.+T*.006)),1.6));
  for(int k=0;k<5;k++){float q=float(k),z=26.-q*5.2,d=q*.25;vec2 g=vec2(p.x+.020*sin(T*.21+p.y*4.+q*2.),p.y+T*(.012+.0065*q))*z+q*13.7,i=floor(g);float e=h(i+q*3.);vec2 o=.3+.4*vec2(h(i+1.7),h(i+8.3));float r=.05+.06*e+d*.10,a=rond(g-i-o,r,.35+.45*d);c=ecran(c,mix(vec3(.80,.92,.94),vec3(1.,.80,.56),.75*exp(-dot((p-vec2(.03,.42))*3.4,(p-vec2(.03,.42))*3.4)))*a*step(e,.42-.075*q)*(.62-.130*q));}`],
  foret: ['La forêt', .50, [.62,.84,.60], `
  c*=1.+f.g*.16*(fbm(vec2(T*.10,p.x*2.))-.5);c=mix(c,vec3(.72,.80,.44),.30*f.r*pow(fbm(vec2(p.x*3.-T*.015,p.y*6.)),1.6));
  for(int i=0;i<44;i++){float q=float(i),e=h(q*3.7+1.),w=h(q*7.1+4.);vec2 o=vec2((h(q*2.9+7.)-.5)*.62+.035*sin(T*(.07+.08*e)+q*3.)+.012*sin(T*.31+q),mix(.26,.70,fract(h(q*5.3+2.)+T*(.0016+.0022*w)))+.014*sin(T*(.11+.1*e)+q));float cy=fract(h(q*5.3+2.)+T*(.0016+.0022*w)),r=.0030+.0125*e*e*e,b=.50+.50*pow(.5+.5*sin(T*(.35+.4*e)+q*9.),2.);
   c=ecran(c,vec3(1.,.80,.36)*(rond(p-o,r,.45)*(1.-.35*e*e)+.42*exp(-length(p-o)/(r*2.6+.004)))*b*1.25*sin(cy*3.1416));}`] } },
 aplats: { nom: 'Aplats', court: 'Aplats', lieux: { lune: ['La lune', .15, [.84,.80,1.], `
  c+=vec3(.95,.90,1.)*scint(p)*f.b*step(f.g,.30);{float d=length(p-vec2(.1333,.6911)),v=fract(T*.030),w=fract(T*.030+.5);c=mix(c,vec3(.95,.72,.90),f.b*step(.0560,d)*(.11*step(d,.055+.16*v)*sin(v*3.1416)+.11*step(d,.055+.16*w)*sin(w*3.1416)));}c=mix(c,vec3(.62,.40,.74),.55*trait(p,.765,.10,.0060,.0045,1.)*f.b);c=mix(c,vec3(.44,.28,.64),.6*trait(p,.812,.07,.0050,.0033,5.)*f.b);`],
  dunes: ['Les dunes', .55, [1.,.66,.50], `
  c+=vec3(1.,.88,.80)*scint(p)*f.b*.7*smoothstep(.72,.86,p.y);{float d=length(p-vec2(0.,.4656)),v=fract(T*.022),w=fract(T*.022+.5);c=mix(c,vec3(1.,.72,.48),f.b*step(.118,d)*(.09*step(d,.118+.24*v)*sin(v*3.1416)+.09*step(d,.118+.24*w)*sin(w*3.1416)));}c=mix(c,vec3(1.,.80,.58),.8*trait(p,.545,.075,.0050,.0040,2.)*f.b);c=mix(c,vec3(.93,.44,.40),.6*trait(p,.652,.085,.0050,.0030,7.)*f.b);`] } },
 lavis: { nom: 'Aquarelle', court: 'Aquarelle', lieux: { monts: ['Les monts', .45, [.74,.80,1.], LAVIS('vec3(.93,.93,.96)')], pins: ['Le couchant', .50, [1.,.74,.76], LAVIS('vec3(.99,.88,.80)')] } },
 gouache: { nom: 'Gouache', court: 'Gouache', lieux: { allee: ['L’allée', .75, [.66,.88,.70], `
  {float s=fbm(vec2(p.x*7.+T*.10,p.y*7.-T*.05));c*=1.+.42*f.b*(s-.5)+.16*f.g*(fbm(vec2(p.x*3.-T*.06,p.y*3.))-.5);}` + POUSSIERE('vec3(1.,.95,.70)', '.30', '.70'), 1],
  colline: ['La colline', .55, [.80,.82,.98], `
  {float s=fbm(vec2(p.x*3.4-T*.16,p.y*9.+p.x*2.));c*=1.+.34*f.r*(s-.5);}` + POUSSIERE('vec3(1.,.93,.90)', '.24', '.56'), 1] } } };
function LAVIS(pa) { return `
  {float s=fbm(vec2(p.x*2.6-T*.010,p.y*3.6+T*.004)+.8*fbm(p*3.+T*.012)),pg=n(p*vec2(300.,300.));c=pow(max(c,.001),vec3(1.+.55*(s-.5)*(.35+.65*f.b)));float v=smoothstep(.46,.72,fbm(vec2(p.x*3.4+T*.014,p.y*8.-T*.005)+.5*fbm(p*7.-T*.01)));c=mix(c,${pa},f.r*v*(.30+.05*pg));}`; }
function POUSSIERE(co, a, b) { return `
  for(int i=0;i<16;i++){float q=float(i),e=h(q*3.7+1.),cy=fract(h(q*5.3+2.)+T*(.006+.006*e));vec2 o=vec2(fract(h(q*2.9+7.)+T*(.005+.006*e)+.05*sin(T*.3+q))*.70-.35,mix(${a},${b},cy)+.012*sin(T*.5+q*3.));float t=.9*sin(T*.4+q*4.);vec2 d=mat2(cos(t),sin(t),-sin(t),cos(t))*(p-o);float l=.0016+.0022*e;c=mix(c,${co},smoothstep(1.,.6,length(d/vec2(l*1.7,l*.75)))*.85*sin(cy*3.1416));}`; }
const LISTE = [], lieu = {}; for (const s in S) for (const k in S[s].lieux) { const [nom, voile, teinte, code, vent] = S[s].lieux[k]; LISTE.push(s + '-' + k); lieu[s + '-' + k] = { s, k, nom, voile, teinte, code, vent, img: IMAGES[s + '-' + k] }; }
return { S, LISTE, lieu };
})();
