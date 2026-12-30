/* Une seule manière de dessiner, quatre lieux. L'image est peinte à l'avance par peints/lieux4.py ; ici, seulement ce qui bouge.
   repères f : r = brume, g = lumière, b = ce qui bouge au vent (ou l'eau). */
window.Styles = (() => {
const BRUME = (co, k) => `c=mix(c,${co},${k}*f.r*pow(fbm(vec2(p.x*3.-T*.016,p.y*6.5+T*.004)),1.5));`;
const LUCIOLES = (n, co, y0, y1, k) => `
  for(int i=0;i<${n};i++){float q=float(i),e=h(q*3.7+1.),w=h(q*7.1+4.),cy=fract(h(q*5.3+2.)+T*(.0016+.0022*w));vec2 o=vec2((h(q*2.9+7.)-.5)*.50+.035*sin(T*(.07+.08*e)+q*3.)+.012*sin(T*.31+q),mix(${y0},${y1},cy)+.014*sin(T*(.11+.1*e)+q));float r=.0016+.0062*e*e*e,b=.45+.55*pow(.5+.5*sin(T*(.35+.4*e)+q*9.),2.);
   c=ecran(c,${co}*(rond(p-o,r,.45)*(1.-.4*e*e)+.40*exp(-length(p-o)/(r*2.4+.003)))*b*${k}*sin(cy*3.1416));}`;
const FEUILLES = co => `
  for(int i=0;i<14;i++){float q=float(i),e=h(q*3.7+1.),cy=fract(h(q*5.3+2.)-T*(.012+.010*e));vec2 o=vec2((h(q*2.9+7.)-.5)*.46+.045*sin(T*.35+q*2.),mix(.24,.74,cy)+.010*sin(T*.7+q*3.));float t=1.4*sin(T*.5+q*4.);vec2 d=mat2(cos(t),sin(t),-sin(t),cos(t))*(p-o);float l=.0028+.0026*e;c=mix(c,${co}*(.75+.5*e),smoothstep(1.,.7,length(d/vec2(l,l*(.28+.25*abs(sin(T*.9+q))))))*.9*sin(cy*3.1416));}`;
const S = {
 r4foret: { nom: 'La forêt', court: 'Forêt', lieux: { foret: ['La forêt', .48, [.84,.86,.54], `
  c*=1.+f.g*.14*(fbm(vec2(T*.10,p.x*2.))-.5);` + BRUME('vec3(.84,.88,.54)', '.34') + LUCIOLES(42, 'vec3(1.,.84,.40)', '.24', '.72', '1.25'), 1] } },
 r4neige: { nom: 'La maison sous la neige', court: 'Neige', lieux: { neige: ['La maison', .15, [.80,.92,1.], `
  c+=vec3(1.,.60,.28)*f.g*.20*(n(vec2(T*.9,3.))-.35);` + BRUME('vec3(.56,.80,.83)', '.30') + `
  for(int k=0;k<5;k++){float q=float(k),z=30.-q*5.2,d=q*.25;vec2 g=vec2(p.x+.020*sin(T*.21+p.y*4.+q*2.),p.y+T*(.012+.0065*q))*z+q*13.7,i=floor(g);float e=h(i+q*3.);vec2 o=.3+.4*vec2(h(i+1.7),h(i+8.3));float r=.040+.045*e+d*.035,a=rond(g-i-o,r,.30);vec2 m=(p-vec2(.03,.42))*3.4;c=ecran(c,mix(vec3(.80,.92,.94),vec3(1.,.80,.56),.75*exp(-dot(m,m)))*a*step(e,.40-.065*q)*(.66-.115*q));}`] } },
 r4allee: { nom: 'L’allée', court: 'Allée', lieux: { allee: ['L’allée', .70, [.92,.78,.66], `
  c*=1.+f.g*.14*(fbm(vec2(T*.09,p.x*2.))-.5);` + BRUME('vec3(1.,.87,.62)', '.36') + LUCIOLES(20, 'vec3(1.,.80,.46)', '.30', '.62', '.80') + FEUILLES('vec3(.95,.64,.22)'), 1] } },
 r4lac: { nom: 'Le lac', court: 'Lac', lieux: { lac: ['Le lac', .42, [.90,.74,.90], `
  c+=vec3(.95,.90,1.)*scint(p)*.55*smoothstep(.76,.92,p.y)*step(-.20,p.x)*step(p.x,.18);{float s=n(vec2(p.x*46.+sin(T*.3)*2.,p.y*330.+T*.9));c=ecran(c,vec3(1.,.72,.55)*f.g*smoothstep(.74,.95,s)*.75);}` + BRUME('vec3(1.,.74,.66)', '.40') + LUCIOLES(12, 'vec3(1.,.80,.52)', '.24', '.46', '.90'), 2] } } };
const LISTE = [], lieu = {}; for (const s in S) for (const k in S[s].lieux) { const [nom, voile, teinte, code, vent] = S[s].lieux[k]; LISTE.push(s + '-' + k); lieu[s + '-' + k] = { s, k, nom, voile, teinte, code, vent, img: IMAGES[s + '-' + k] }; }
return { S, LISTE, lieu };
})();
