/* Quatre styles d'après son tableau : la lumière et l'air de l'océan, avec de vraies montagnes, de vrais arbres et de la brume entre les plans.
   Un lieu = ses silhouettes (pinceau.js) + sa lumière (ici). peintre2.js ajoute le débordement de lumière. */
window.Styles = (() => {
const OUTILS = `
uniform sampler2D M1,M2;
vec3 m1(vec2 p,float b){return texture2D(M1,vec2(p.x+.5,p.y),b+(1.-vu)*1.6).rgb;}
vec3 m2(vec2 p,float b){return texture2D(M2,vec2(p.x+.5,p.y),b+(1.-vu)*1.6).rgb;}
/* la brume : des nappes qui glissent, épaisses en bas, effilochées en haut */
float nappe(vec2 p,float y,float e,float k,float s){float f=fbm(vec2(p.x*k+s+T*.008,(p.y-y)*k*2.6+s-T*.004));float d=(p.y-y-(f-.5)*e*1.5)/e;return exp(-d*d)*(.45+.75*f);}
float monte(vec2 p,float y,float e,float k,float s){float f=fbm(vec2(p.x*k+s+T*.008,(p.y-y)*k*2.+s-T*.003));return smoothstep(y+e,y-e*.4,p.y-(f-.5)*e*1.7);}
/* nuages : grands, doux, le bas éclairé du côté de l'astre */
void nuages(inout vec3 c,vec2 p,float s,float y0,float y1,float seuil,vec3 om,vec3 lu,float fo){vec2 q=vec2(p.x*2.4+T*.004+s,p.y*7.5+s);q.x+=.35*n(q*1.7);float v=fbm(q),w=fbm(q+vec2((l().x-p.x)*.7,(l().y-p.y)*2.2-.06));float a=smoothstep(seuil,seuil+.24,v)*smoothstep(y0-.04,y0+.05,p.y)*smoothstep(y1+.06,y1-.06,p.y);c=mix(c,mix(om,lu,sat(.42+(v-w)*2.6)),a*fo);}
/* la pleine lune : bord fondu, mers à peine visibles, trois halos */
void pleine(inout vec3 c,vec2 p,float r,vec3 co,vec3 ha){float d=length(p-l()),e=max(d-r,0.);c+=ha*(.34*exp(-e*34.)+.27*exp(-e*11.)+.17*exp(-e*4.));vec2 q=(p-l())/r;float m=smoothstep(.38,.74,fbm(q*1.35+11.));if(vu<.5)return;vec3 s=co*(1.34-.24*m-.13*dot(q,q));float b=.0024;c=mix(c,s,smoothstep(r+b,r-b,d));}
/* le croissant : fin, penché, la part sombre à peine devinée */
void croissant(inout vec3 c,vec2 p,float r,vec3 co,vec3 ha){vec2 g=p-l();float d=length(g),e=max(d-r,(.98*r-length(g-vec2(.40,.20)*r))*.45);e=max(e,0.);c+=ha*(.30*exp(-e*42.)+.20*exp(-e*11.)+.12*exp(-e*4.));if(vu<.5)return;float b=.0013;float D=smoothstep(r+b,r-b,d),o=smoothstep(r*.98-b*1.6,r*.98+b*1.6,length(g-vec2(.40,.20)*r));c=mix(c,co*1.5,D*o);}
/* l'eau calme : le ciel couché dessus, à peine froissé, et un chemin de lumière */
vec3 eau(vec2 p,float hz,vec3 fond,vec3 lum,float cl,float larg){float d=hz-p.y,z=sat(d/hz);vu=0.;float w=houle(p,hz);float f=fbm(vec2(p.x*5.+T*.03,log(d+.02)*16.+T*.10))-.5;vec3 r=decor(vec2(p.x+(w*.020+f*.010)*smoothstep(0.,.1,d),hz+d*(1.02+.12*z)+.002+f*.020*smoothstep(0.,.10,d)));vu=1.;vec3 c=mix(r*.94,fond,smoothstep(-.05,.95,z)*.9);c*=1.+f*.22*smoothstep(0.,.05,d);
 float x=(p.x-l().x-w*.03)/(larg*(.45+2.1*d));float st=smoothstep(.40,.74,fbm(vec2(p.x*9./(d+.16)*.3,log(d+.035)*26.+T*.16)));c+=lum*cl*exp(-x*x)*exp(-d*3.6)*(.24+.95*st*smoothstep(0.,.02,d));
 float lo=smoothstep(.62,.80,fbm(vec2(p.x*3.+4.,log(d+.03)*13.-T*.05)));c+=lum*.05*cl*lo*exp(-d*5.);return c;}
/* des points de lumière vivants : lucioles, braises */
vec3 lucioles(vec2 p,vec3 co,float y0,float y1,float k){vec3 s=vec3(0.);for(int i=0;i<26;i++){float f=float(i),e=h(f*3.7+G);vec2 o=vec2((h(f*2.9+7.)-.5)*.62+.020*sin(T*(.10+.12*e)+f*3.),mix(y0,y1,h(f*5.3+2.))+.016*sin(T*(.13+.1*e)+f));float r=.0009+.0022*e*e*e,d=length(p-o),b=.30+.70*pow(.5+.5*sin(T*(.5+.5*e)+f*9.),2.);s+=co*b*k*(1.5*smoothstep(r*1.5,r*.4,d)+.20*exp(-d/(r*4.5)));}return s;}
vec3 neige(vec3 c,vec2 p,vec3 co){for(int k=0;k<4;k++){float f=float(k),z=30.-f*6.5;vec2 g=vec2(p.x+.016*sin(T*.22+p.y*5.+f*2.),p.y+T*(.008+.005*f))*z+f*13.7,i=floor(g);float e=h(i+f*3.);vec2 o=.25+.5*vec2(h(i+1.7),h(i+8.3));c=mix(c,co,smoothstep(.07+.03*e,0.,length(g-i-o))*step(e,.34)*(.50+.08*f));}return c;}
/* la fumée : un fil qui monte, s'élargit et se perd */
float fumee(vec2 p,vec2 o,float H){float t=(p.y-o.y)/H;if(t<0.||t>1.)return 0.;float cx=o.x+.030*t+.016*sin(t*7.-T*.22)*t+.030*(fbm(vec2(t*3.2-T*.05,2.))-.5)*smoothstep(0.,.3,t),w=.0024+.026*pow(t,1.15),d=(p.x-cx)/w;d+=.9*(fbm(vec2(p.x*38.,p.y*24.-T*.16))-.5);return exp(-d*d*1.2)*(1.-t)*smoothstep(0.,.03,t)*(.60+.7*fbm(vec2(p.x*46.,p.y*22.-T*.18)));}
/* le liseré : le bord tourné vers l'astre s'allume */
vec2 vers(vec2 p,float k){return p+normalize(l()-p)*k;}
/* une montagne du pinceau : ombre et lumière, puis l'air qui la mange par le bas et par le loin */
void massif(inout vec3 c,vec2 p,vec3 om,vec3 lu,vec3 br,float bas,float haut,float air){vec3 t=m2(p,.4);t.gb/=max(t.r,.2);float li=smoothstep(.12,.92,t.g);vec3 m=mix(om,lu,li);float b=t.b*air;m=mix(m,br,sat(b+(1.-smoothstep(bas,haut,p.y))*.96));c=mix(c,m,smoothstep(.30,.70,t.r));}
`;
const FINS = `void main(){A=R.x/R.y;px=.75/R.y;vec2 p=vec2(gl_FragCoord.x/R.y-.5*A,gl_FragCoord.y/R.y);if(A>.98){p=vec2(p.x,p.y-.52)/A*.98+vec2(0.,.52);px/=A;}vec3 c=clamp(scene(p)*.625,0.,1.);float g=h(gl_FragCoord.xy+fract(T)*61.)+h(gl_FragCoord.yx+fract(T)*37.+9.)-1.;gl_FragColor=vec4(c+g*.7/255.,1.);}`;
const S = {
violet: { nom: 'Crépuscule violet', court: 'Violet', seuil: .62, b1: .34, b2: .46, ray: [0, 0, 0], teinte: [.80, .78, .84], ton: ``, lieux: {
 cimes: ['Les cimes', [.140, .668], (a, b, relief) => {
  relief(b.g, { s: 5, cote: 1, bas: .40, monts: [{ x: .235, y: .575, loin: .75 }, { x: -.265, y: .598, loin: .7 }, { x: -.035, y: .648, g: 1.35, d: 1.45, loin: .25 }, { x: -.215, y: .515, g: 1.3, loin: .1 }, { x: .205, y: .505, loin: .1 }] });
  const v = (y, k, s) => x => y + k * Math.pow(Math.abs(x - .03 * Math.sin(s)) * 3.2, 1.35) + .050 * (a.n2(x * 6 + s, s) - .5) + .012 * (a.n2(x * 24 + s, s) - .5);
  let f = v(.372, .10, 3); a.plan(0).sol(f).bois(f, 120, .018, .038); f = v(.318, .15, 8); a.plan(1).sol(f).bois(f, 74, .030, .066); f = v(.236, .235, 5); a.plan(2).sol(f).bois(f, 46, .055, .125, { trou: x => .55 + 1.1 * Math.min(1, Math.abs(x) * 4.2) }); }, `
vec3 scene(vec2 p){vec3 c=ciel(p.y,.44,C(26,20,72),C(92,62,156),C(236,160,206));c+=vec3(.95,.9,1.)*cielEt(p)*smoothstep(.62,.86,p.y)*.8;pleine(c,p,.036,C(255,232,250),C(206,140,226));
 nuages(c,p,3.3,.55,.72,.50,C(118,76,166),C(244,176,220),.62);nuages(c,p,8.1,.84,1.,.50,C(48,36,110),C(104,74,170),.55);vec3 br=C(196,140,206);
 relief(c,p,.50+.10*mont(p.x*3.4+21.),.47,C(150,106,190),br,vec3(0.),l());c=mix(c,br,.5*nappe(p,.505,.03,4.,2.));
 massif(c,p,C(50,36,116),C(146,102,192),C(158,116,198),.415,.545,.75);
 c=mix(c,C(178,134,210),.80*nappe(p,.452,.030,4.,7.));vec3 t=m1(p,.6),u=m1(p,0.);
 c=mix(c,mix(C(112,84,170),C(60,44,122),smoothstep(.36,.46,p.y)),t.r);c=mix(c,C(136,102,186),.66*nappe(p,.385,.030,4.5,12.));
 c=mix(c,mix(C(62,46,120),C(34,24,84),smoothstep(.29,.42,p.y)),u.g);c=mix(c,C(84,62,146),.52*nappe(p,.312,.032,4.5,17.));
 return mix(c,mix(C(10,8,34),C(17,12,50),smoothstep(.1,.42,p.y)),u.b);}
`],
 lac: ['Le lac', [.152, .676], (a, b, relief) => {
  relief(b.g, { s: 12, cote: 1, bas: .43, monts: [{ x: .245, y: .545, loin: .8, g: 1.7 }, { x: -.235, y: .620, loin: .5, d: 1.7 }, { x: -.075, y: .572, loin: .25, g: 1.7, d: 1.9 }] });
  let f = x => .462 + .020 * Math.max(0, x + .02) * 6 + .012 * a.n2(x * 14, 4); a.plan(0).sol(f).bois(f, 130, .012, .034, { trou: x => x < -.02 ? .0 : 1 });
  f = x => .463 + .012 * a.n2(x * 12, 9) + .05 * Math.max(0, -x - .06); a.plan(1).sol(f).bois(f, 96, .016, .046, { trou: x => x > -.05 ? 0 : 1 });
  f = x => .13 + .26 * Math.pow(Math.max(0, -x - .02) * 3.6, 1.6) - .22 * Math.max(0, x + .06) + .012 * a.n2(x * 12, 3); a.plan(2).sol(f).herbe(f, 260, .004, .012); for (const [x, H] of [[-.205, .235], [-.165, .150], [-.238, .17], [-.128, .085], [-.30, .22], [-.36, .26], [-.42, .2], [-.47, .25], [-.095, .05]]) a.sapin(x, f(x) - .006, H, .21); }, `
vec3 decor(vec2 p){vec3 c=ciel(p.y,.46,C(28,22,82),C(98,70,166),C(232,168,214));c+=vec3(.95,.9,1.)*cielEt(p)*smoothstep(.62,.86,p.y)*.8;pleine(c,p,.040,C(255,236,250),C(200,142,230));
 nuages(c,p,13.7,.54,.70,.50,C(126,86,178),C(246,186,226),.60);nuages(c,p,5.2,.80,.98,.50,C(52,40,120),C(112,82,180),.5);vec3 br=C(206,152,214);
 relief(c,p,.488+.10*mont(p.x*3.1+44.),.46,C(160,118,200),br,vec3(0.),l());c=mix(c,br,.5*nappe(p,.50,.03,4.,2.));
 massif(c,p,C(72,52,142),C(170,122,204),C(190,140,210),.455,.565,.55);c=mix(c,C(200,150,214),.7*nappe(p,.482,.020,5.,5.));
 vec3 t=m1(p,.5);c=mix(c,mix(C(150,110,190),C(74,54,136),smoothstep(.462,.50,p.y)),t.r);c=mix(c,mix(C(118,86,168),C(46,34,104),smoothstep(.462,.505,p.y)),t.g);
 return mix(c,C(214,162,218),.62*exp(-abs(p.y-.462)*60.)*(.4+fb2(vec2(p.x*5.-T*.01,3.))));}
`, `vec3 scene(vec2 p){vec3 c=p.y>.46?decor(p):eau(p,.46,C(30,22,84),C(255,214,244),.85,.055);return mix(c,mix(C(10,8,36),C(24,17,66),smoothstep(.1,.45,p.y)),m1(p,0.).b);}`] } },

cramoisi: { nom: 'Soir cramoisi', court: 'Cramoisi', seuil: .66, b1: .30, b2: .44, ray: [0, 0, 0], teinte: [.80, .70, .74], ton: ``, lieux: {
 ponton: ['Le ponton', [.135, .672], (a, b, relief) => {
  relief(b.g, { s: 21, cote: 1, bas: .44, monts: [{ x: -.06, y: .520, loin: .9, g: 2.2, d: 2.2 }, { x: -.225, y: .566, loin: .45, d: 1.9 }, { x: .265, y: .552, loin: .4, g: 2 }] });
  let f = x => .461 + .010 * a.n2(x * 11, 2) + .045 * Math.max(0, x - .02); a.plan(0).sol(f).bois(f, 120, .010, .034, { trou: x => x < .0 ? 0 : 1 }); f = x => .460 + .012 * a.n2(x * 13, 6) + .07 * Math.max(0, -x - .05); a.plan(1).sol(f).bois(f, 90, .014, .046, { trou: x => x > -.06 ? 0 : 1 });
  /* le ponton : il s'enfonce vers le large, planches et piquets */
  const k = .25, X = y => -.050 - .10 * (.46 - y); a.plan(2).forme([[X(-.05) - k * .51, -.05], [X(.372) - k * .088, .372], [X(.372) + k * .088, .372], [X(-.05) + k * .51, -.05]]);
  for (const y of [.02, .20, .284, .334, .368]) for (const s of [-1, 1]) { const d = .46 - y, x = X(y) + s * k * d, e = d * .021, H = d * .20; a.forme([[x - e, y - H * .06], [x - e, y + H], [x - e * .6, y + H + e * .4], [x + e * .6, y + H + e * .4], [x + e, y + H], [x + e, y - H * .06]]); } }, `
vec3 decor(vec2 p){vec3 c=ciel(p.y,.45,C(34,12,48),C(150,34,76),C(255,142,104));c=mix(c,C(255,176,116),.5*exp(-pow((p.y-.462)*13.,2.)));c+=vec3(1.,.9,.92)*cielEt(p)*smoothstep(.66,.88,p.y)*.8;croissant(c,p,.027,C(255,236,216),C(255,140,120));
 nuages(c,p,6.4,.52,.70,.50,C(150,42,84),C(255,158,120),.58);nuages(c,p,2.6,.78,.98,.50,C(58,18,62),C(146,40,82),.55);vec3 br=C(248,128,102);
 relief(c,p,.482+.09*mont(p.x*3.3+57.),.46,C(206,84,92),br,vec3(0.),l());c=mix(c,br,.45*nappe(p,.492,.024,4.,2.));
 massif(c,p,C(120,34,72),C(176,60,82),C(226,104,96),.445,.585,.6);c=mix(c,C(244,126,102),.6*nappe(p,.478,.016,5.,5.));
 vec3 t=m1(p,.4);c=mix(c,mix(C(190,76,84),C(96,24,58),smoothstep(.46,.50,p.y)),t.r);c=mix(c,mix(C(150,50,72),C(62,14,46),smoothstep(.46,.505,p.y)),t.g);
 return mix(c,C(255,160,116),.6*exp(-abs(p.y-.46)*64.)*(.4+fb2(vec2(p.x*5.-T*.01,3.))));}
`, `vec3 scene(vec2 p){if(p.y>.46)return mix(decor(p),C(40,10,34),m1(p,0.).b);vec3 c=eau(p,.46,C(58,12,44),C(255,206,164),.62,.040);
 float o=m1(vec2(p.x+.004*(fbm(vec2(p.x*8.,p.y*60.+T*.2))-.5),p.y+.030),1.8).b;c*=1.-.45*o;float m=m1(p,0.).b;float ry=fract(2.6/(.46-p.y));vec3 bo=mix(C(26,7,26),C(96,28,50),smoothstep(.10,.38,p.y));bo*=.80+.24*smoothstep(.0,.10,ry)*smoothstep(1.,.90,ry);return mix(c,bo,m);}`],
 cimes: ['Les cimes', [-.140, .672], (a, b, relief) => {
  relief(b.g, { s: 33, cote: -1, bas: .385, monts: [{ x: -.250, y: .570, loin: .7 }, { x: .265, y: .560, loin: .7 }, { x: .075, y: .645, g: 1.3, d: 1.3, loin: .2 }, { x: -.115, y: .545, loin: .12, g: 1.3 }] });
  const v = (y, k, s) => x => y + k * Math.pow(Math.abs(x + .05 * Math.sin(s)) * 3.2, 1.35) + .050 * (a.n2(x * 6 + s, s) - .5) + .012 * (a.n2(x * 24 + s, s) - .5);
  let f = v(.365, .07, 4); a.plan(0).sol(f).bois(f, 120, .016, .036); f = v(.305, .11, 9); a.plan(1).sol(f).bois(f, 70, .030, .068); f = v(.215, .20, 2); a.plan(2).sol(f).bois(f, 44, .055, .125, { trou: x => .6 + Math.min(1, Math.abs(x) * 4) }); }, `
vec3 scene(vec2 p){vec3 c=ciel(p.y,.42,C(24,10,42),C(150,30,78),C(255,140,92));c=mix(c,C(255,186,112),.55*exp(-pow((p.y-.50)*8.5,2.))*(.55+.45*smoothstep(.3,-.3,p.x)));c+=vec3(1.,.9,.92)*cielEt(p)*smoothstep(.64,.86,p.y);croissant(c,p,.027,C(255,236,216),C(255,140,120));
 nuages(c,p,15.2,.53,.70,.50,C(150,36,84),C(255,168,116),.55);vec3 br=C(250,120,104);
 relief(c,p,.475+.10*mont(p.x*3.6+91.),.45,C(204,74,96),br,vec3(0.),l());c=mix(c,br,.45*nappe(p,.485,.028,4.,2.));
 massif(c,p,C(84,14,66),C(204,56,90),C(204,64,96),.39,.52,.6);c=mix(c,C(232,92,104),.72*nappe(p,.432,.028,4.,7.));vec3 t=m1(p,.6),u=m1(p,0.);
 c=mix(c,mix(C(170,44,88),C(86,16,64),smoothstep(.35,.43,p.y)),t.r);c=mix(c,C(178,50,92),.62*nappe(p,.37,.028,4.5,12.));
 c=mix(c,mix(C(90,16,64),C(48,8,46),smoothstep(.27,.40,p.y)),u.g);c=mix(c,C(108,22,70),.50*nappe(p,.292,.030,4.5,17.));
 return mix(c,mix(C(14,4,20),C(24,6,32),smoothstep(.1,.4,p.y)),u.b);}
`] } },

foret: { nom: 'Forêt et lucioles', court: 'Forêt', seuil: .52, b1: .40, b2: .56, ray: [0, 0, 0], teinte: [.50, .54, .50], ton: ``, lieux: {
 clairiere: ['La clairière', [.075, .560], (a, b) => {
  /* du fond vers nous : troncs pâles, sous-bois, feuillage, puis la voûte sombre */
  a.plan(0); for (let i = 0; i < 20; i++) a.tronc(-.5 + (i + a.r()) / 20, .0028 + .003 * a.r(), (a.r() - .5) * .04, .42, 1.02, .6); for (let i = 0; i < 26; i++) a.bouquet(-.5 + a.r(), .70 + .34 * a.r(), .06, 120, .010);
  a.plan(1); for (const [x, w] of [[-.31, .008], [-.115, .009], [-.02, .0065], [.165, .010], [.27, .008], [-.42, .01], [.42, .009]]) { a.tronc(x, w, (a.r() - .5) * .05, .41, 1.02); a.branche(x, .72 + .1 * a.r(), 1.57 + (a.r() - .5) * 2.2, .16, .003, 1, (X, Y) => a.bouquet(X, Y, .024, 26, .009)); } a.sol(x => .432 + .02 * a.n2(x * 9, 3) + .05 * Math.max(0, Math.abs(x - .06) - .08)); a.herbe(x => .432 + .02 * a.n2(x * 9, 3) + .05 * Math.max(0, Math.abs(x - .06) - .08), 420, .004, .018);
  a.plan(2); const s = x => .375 + .03 * a.n2(x * 7, 8) + .26 * Math.max(0, Math.abs(x - .05) - .09); a.sol(s).herbe(s, 420, .008, .034); for (let i = 0; i < 40; i++) { const x = -.5 + a.r(), k = Math.min(1, Math.abs(x - .05) * 6); a.bouquet(x, s(x) + .008, .030 * k + .010, 60, .010, .5); } for (let i = 0; i < 18; i++) { const x = -.5 + a.r(); a.fougere(x, s(x) - .004, .05 + .04 * a.r(), 1.57 + (a.r() - .5) * 1.4, a.r() < .5 ? -1 : 1); }
  b.plan(0); for (const [x, w, e] of [[-.255, .026, .03], [.262, .030, -.04], [-.47, .03, 0], [.47, .03, 0]]) b.tronc(x, w, e, .28, 1.02, 1.5); const F = (R, n, L) => (X, Y) => b.bouquet(X, Y, R, n, L); for (const [x, y, d, L] of [[-.24, .80, .55, .24], [-.24, .92, .1, .30], [.25, .84, 2.5, .24], [.24, .95, 3.0, .30], [-.45, .9, .3, .3], [.45, .9, 2.8, .3]]) b.branche(x, y, d, L, .008, 1, F(.036, 46, .0088));
  for (let i = 0; i < 90; i++) { const x = -.5 + a.r(), y = .80 + .24 * b.r(); if (Math.hypot((x - .075) / .30, (y - .60) / .33) > 1) b.bouquet(x, y, .058, 170, .0095); }
  b.plan(1); const q = x => .225 + .075 * b.n2(x * 6, 5) + .42 * Math.max(0, Math.abs(x - .02) - .12); b.sol(q).herbe(q, 260, .015, .055); for (let i = 0; i < 26; i++) { const x = -.5 + b.r(); b.fougere(x, q(x) - .008, .08 + .07 * b.r(), 1.57 + (b.r() - .5) * 1.5, b.r() < .5 ? -1 : 1); }
  b.plan(2); for (let i = 0; i < 46; i++) { const x = -.5 + b.r(), y = .90 + .16 * b.r() - .42 * Math.max(0, Math.abs(x) - .17); b.bouquet(x, y, .052, 120, .012); } }, `
vec3 scene(vec2 p){vec2 L=l();float d=length((p-L)*vec2(1.25,.80));vec3 c=mix(C(222,232,128),C(70,132,80),smoothstep(.0,.27,d));c=mix(c,C(26,70,66),smoothstep(.16,.55,d));c*=.92+.16*fbm(p*vec2(6.,4.)+3.);c+=C(255,236,130)*.42*exp(-d*d*130.);
 vec3 a=m1(p,1.3),t=m1(p,.3),u=m2(p,.2);float v=exp(-d*7.5);
 c=mix(c,mix(C(52,104,80),C(206,222,142),v),a.r*.72);c=mix(c,mix(C(70,122,84),C(244,240,164),v),.55*nappe(p,.50,.055,4.,3.));
 float g=fbm(p*vec2(38.,46.));c=mix(c,mix(C(20,58,54),C(150,180,86),v*1.0)*(.80+.42*g),t.g*.94);c=mix(c,mix(C(48,96,72),C(226,232,150),v),.42*nappe(p,.445,.030,4.5,9.));
 vec3 tl=m1(vers(p,.0045),.3),ul=m2(vers(p,.009),2.6);c+=C(236,236,130)*.42*v*sat(t.g-tl.g);
 float ta=smoothstep(.44,.68,fbm(vec2(p.x*7.,p.y*24.)+2.)),he=fbm(vec2(p.x*70.,p.y*80.));vec3 so=mix(C(6,28,31),C(40,92,50),smoothstep(.27,.455,p.y)*(.45+.55*exp(-d*3.)));so+=C(196,214,84)*.52*ta*exp(-d*5.2)*smoothstep(.30,.42,p.y);so*=.74+.50*he;c=mix(c,so,t.b);c+=C(206,226,104)*.55*exp(-d*4.6)*sat(t.b-tl.b);
 c=mix(c,C(86,146,88),.30*nappe(p,.40,.030,4.5,15.));
 float e=exp(-d*7.);c=mix(c,mix(C(7,26,30),C(58,96,42),e*.9)*(.80+.38*g),u.r);c+=C(190,216,100)*(.06+.66*exp(-d*5.5))*sat(u.r-ul.r)*smoothstep(.31,.46,p.y)*.9;c=mix(c,mix(C(4,14,20),C(12,40,36),smoothstep(.16,.40,p.y)),u.g);c+=C(120,170,90)*.42*exp(-d*3.6)*sat(u.g-ul.g);c=mix(c,C(5,19,24),u.b);
 c+=C(200,220,120)*.075*exp(-d*3.6);c+=lucioles(p,C(255,222,110),.27,.66,1.);return c;}
`],
 ruisseau: ['Le ruisseau', [-.055, .600], (a, b) => {
  a.plan(0); for (let i = 0; i < 26; i++) a.tronc(-.5 + (i + a.r()) / 26, .0022 + .0032 * a.r(), (a.r() - .5) * .03, .43, 1.02, .5); for (let i = 0; i < 24; i++) a.bouquet(-.5 + a.r(), .74 + .3 * a.r(), .06, 120, .010); a.sol(x => .438 + .012 * a.n2(x * 9, 1));
  a.plan(1); for (const [x, w] of [[-.36, .010], [-.18, .010], [-.105, .0065], [.045, .0085], [.125, .007], [.30, .011], [.44, .01]]) { a.tronc(x, w, (a.r() - .5) * .035, .40, 1.02); a.branche(x, .76 + .12 * a.r(), 1.57 + (a.r() - .5) * 2.4, .17, .003, 1, (X, Y) => a.bouquet(X, Y, .026, 26, .010)); }
  const mil = y => -.050 + .055 * Math.sin(Math.pow(.445 - y, .8) * 15) * (.25 + 2 * (.445 - y)) , dem = y => .0015 + .235 * Math.pow(Math.max(0, .445 - y), 1.05); const s = x => .43 + .02 * a.n2(x * 8, 3); a.sol(s).herbe(s, 380, .005, .018); for (let i = 0; i < 26; i++) { const x = -.5 + a.r(); if (Math.abs(x + .05) > .06) a.bouquet(x, s(x) + .004, .026, 50, .009, .5); }
  /* le ruisseau, creusé dans le plan bleu */
  a.plan(2); const G = [], D = []; for (let i = 0; i <= 90; i++) { const y = .444 - .444 * i / 90, d = .45 - y, r1 = d * .10 * (a.n2(Math.log(d) * 5, 2) - .5), r2 = d * .10 * (a.n2(Math.log(d) * 5, 9) - .5); G.push([mil(y) - dem(y) + r1, y]); D.unshift([mil(y) + dem(y) + r2, y]); } a.forme(G.concat(D));
  b.plan(0); for (const [x, w, e] of [[-.225, .024, .02], [.215, .027, -.02], [-.46, .03, 0], [.45, .03, 0]]) { b.tronc(x, w, e, .27, 1.02, 1.3); } for (const [x, y, d, L] of [[-.21, .86, .4, .22], [.20, .83, 2.6, .2], [.2, .95, 2.9, .28], [-.21, .97, .1, .28], [-.45, .85, .4, .25], [.45, .88, 2.7, .25]]) b.branche(x, y, d, L, .007, 1, (X, Y) => b.bouquet(X, Y, .037, 46, .0088)); for (let i = 0; i < 60; i++) b.bouquet(-.5 + b.r(), .90 + .14 * b.r(), .058, 170, .0095);
  b.plan(1); for (const sgn of [-1, 1]) { const q = x => { const k = (x + .02) * sgn; return .02 + 3.0 * Math.max(0, k - .055) - .05 * b.n2(x * 14, 3); }; const Q = x => Math.min(.335 + .03 * b.n2(x * 9, 6), q(x)); b.sol(Q); for (let i = 0; i < 26; i++) { const x = (.06 + .36 * b.r()) * sgn - .02; b.fougere(x, Q(x) - .008, .06 + .06 * b.r(), 1.57 + (b.r() - .5) * 1.5, b.r() < .5 ? -1 : 1); } for (let i = 0; i < 30; i++) { const x = (.05 + .36 * b.r()) * sgn - .02; b.bouquet(x, Q(x), .024, 46, .011, .6); } } }, `
vec3 bois(vec2 p){vec2 L=l();float d=length((p-L)*vec2(1.15,.72));vec3 c=mix(C(244,206,122),C(122,142,92),smoothstep(.0,.24,d));c=mix(c,C(38,72,72),smoothstep(.14,.52,d));c*=.92+.16*fbm(p*vec2(6.,4.)+13.);c+=C(255,214,120)*.40*exp(-d*d*130.);vec3 a=m1(p,1.2),t=m1(p,.3);float v=exp(-d*7.);
 c=mix(c,mix(C(66,102,88),C(224,210,146),v),a.r*.70);c=mix(c,mix(C(92,126,98),C(255,232,172),v),.60*nappe(p,.51,.06,4.,3.));
 c=mix(c,mix(C(24,54,54),C(158,150,84),v)*(.80+.42*fbm(p*vec2(38.,46.))),t.g*.95);c+=C(255,220,130)*.42*v*sat(t.g-m1(vers(p,.0045),.3).g);return mix(c,mix(C(80,112,88),C(246,222,158),v),.46*nappe(p,.455,.026,4.5,9.));}
vec3 scene(vec2 p){vec2 L=l();vec3 c=bois(p);float d=length((p-L)*vec2(1.15,.72)),z=sat(.445-p.y);
 if(p.y<.45){float ta=smoothstep(.44,.68,fbm(vec2(p.x*7.,p.y*24.)+8.));vec3 so=mix(C(10,30,30),C(66,86,44),smoothstep(.22,.445,p.y)*(.35+.65*exp(-d*3.4)));so+=C(232,200,96)*.42*ta*exp(-d*5.5);so*=.80+.40*fbm(vec2(p.x*70.,p.y*95.));c=mix(c,so,smoothstep(.445,.425,p.y));
  float w=houle(p,.45),f=fbm(vec2(p.x*7.+T*.03,log(z+.02)*15.+T*.22))-.5;vu=0.;vec3 re=bois(vec2(p.x+(w*.007+f*.005),.47+z*1.05+f*.03));vu=1.;re=mix(re*.90,C(10,34,40),smoothstep(-.02,.40,z));float x=(p.x-L.x-w*.04)/(.035+.30*z);re+=C(255,226,156)*.42*exp(-x*x)*exp(-z*5.)*smoothstep(.42,.72,fbm(vec2(p.x*12./(z+.16)*.3,log(z+.035)*24.+T*.2)));float r=smoothstep(.22,.78,m1(p+vec2(.05*(z+.02)*(fbm(vec2(p.x*60.,p.y*110.))-.5),0.),1.2+z*4.).b)*smoothstep(.0,.030,z);c=mix(c,re,r);c*=1.-.45*smoothstep(.0,.5,r)*smoothstep(1.,.5,r);}
 vec3 u=m2(p,.2),ul=m2(vers(p,.009),2.6);float e=exp(-d*6.);c=mix(c,mix(C(9,26,30),C(104,98,46),e)*(.72+.56*fbm(p*vec2(34.,42.))),u.r);c=mix(c,mix(C(5,17,21),C(26,50,36),smoothstep(.18,.42,p.y))*(.75+.5*fbm(p*vec2(30.,40.))),u.g);
 c+=C(240,206,110)*((.05+.52*exp(-d*5.))*sat(u.r-ul.r)*smoothstep(.31,.46,p.y)+.34*exp(-d*3.)*sat(u.g-ul.g)); c+=C(230,214,130)*.07*exp(-d*3.6);c+=lucioles(p,C(255,206,104),.28,.64,1.);return c;}
`] } },

sarcelle: { nom: 'Nuit sarcelle', court: 'Sarcelle', seuil: .56, b1: .46, b2: .60, ray: [0, 0, 0], teinte: [.72, .76, .78], ton: ``, lieux: {
 cabane: ['La cabane', [-.140, .672], (a, b, relief) => {
  relief(b.g, { s: 47, cote: -1, bas: .40, monts: [{ x: .015, y: .535, loin: .85 }, { x: -.160, y: .592, loin: .4 }, { x: .195, y: .605, loin: .3 }] });
  const co = x => .372 + .058 * Math.exp(-Math.pow((x - .045) * 5, 2)) + .010 * (a.n2(x * 7, 4) - .5); let f = x => .405 + .02 * a.n2(x * 7, 7) + .10 * Math.max(0, Math.abs(x) - .06); a.plan(0).sol(f).bois(f, 110, .020, .052);
  a.plan(1).sol(co).herbe(co, 300, .002, .006); const X = .050, Y = co(.05) - .004, w = .034, h = .032; a.forme([[X - w, Y - .01], [X - w, Y + h], [X + w, Y + h], [X + w, Y - .01]]).forme([[X - w * 1.28, Y + h * .92], [X - w * 1.22, Y + h * 1.02], [X, Y + h * 2.02], [X + w * 1.22, Y + h * 1.02], [X + w * 1.28, Y + h * .92], [X, Y + h * 1.82]]).forme([[X - w, Y + h * .99], [X, Y + h * 1.85], [X + w, Y + h * .99]]).forme([[X + w * .42, Y + h * 1.2], [X + w * .42, Y + h * 2.12], [X + w * .66, Y + h * 2.12], [X + w * .66, Y + h * 1.2]]);
  for (const [x, H] of [[-.045, .072], [-.075, .050], [.125, .085], [.158, .058], [.20, .07], [-.15, .06], [-.19, .075]]) a.sapin(x, co(x) - .003, H, .21);
  a.plan(2); const e = .0098; for (const i of [-1, 1]) for (const j of [0, 1]) a.forme([[X + i * .0058 - e * .5, Y + .0085 + j * .0115], [X + i * .0058 + e * .5, Y + .0085 + j * .0115], [X + i * .0058 + e * .5, Y + .0085 + j * .0115 + e], [X + i * .0058 - e * .5, Y + .0085 + j * .0115 + e]]); }, `
vec3 scene(vec2 p){vec3 c=ciel(p.y,.42,C(4,26,46),C(10,84,110),C(94,204,206));c+=vec3(.88,1.,1.)*cielEt(p)*smoothstep(.56,.80,p.y);croissant(c,p,.027,C(240,250,238),C(110,210,214));nuages(c,p,4.7,.52,.70,.52,C(24,104,126),C(140,218,214),.42);vec3 br=C(92,196,200);
 relief(c,p,.475+.09*mont(p.x*3.5+15.),.45,C(48,146,164),br,vec3(0.),l());c=mix(c,br,.45*nappe(p,.482,.026,4.,2.));
 massif(c,p,C(12,72,100),C(56,148,166),C(66,164,176),.40,.505,.55);c=mix(c,C(92,192,194),.72*nappe(p,.437,.026,4.,7.));vec3 t=m1(p,.5),u=m1(p,0.);
 c=mix(c,mix(C(46,134,148),C(10,62,84),smoothstep(.40,.47,p.y)),t.r);c=mix(c,C(66,160,168),.62*nappe(p,.415,.024,4.5,12.));
 float f=fumee(p,vec2(.0685,.4995),.20);c=mix(c,C(176,222,220),f*.62);
 vec3 so=mix(C(3,16,27),C(16,66,84),smoothstep(.27,.45,p.y));vec2 w=p-vec2(.05,.445);so+=C(255,176,84)*.34*exp(-dot(w*vec2(1.,1.5),w*vec2(1.,1.5))*900.);so+=C(255,170,84)*.13*exp(-length((w+vec2(0.,.02))*vec2(1.,2.4))*26.)*step(p.y,.43);c=mix(c,so,u.g);
 c=mix(c,C(255,212,128)*1.5,u.b);c=mix(c,C(4,20,32),.75*smoothstep(.36,.12,p.y));c=mix(c,C(18,70,86),.22*nappe(p,.335,.04,4.,22.));return c;}
`],
 neige: ['La neige', [.02, .60], (a, b) => {
  const v = (y, k, s) => x => y + k * Math.pow(Math.abs(x) * 3, 1.5) + .02 * (a.n2(x * 7 + s, s) - .5);
  let f = v(.462, .07, 3); a.plan(0).sol(f).bois(f, 96, .040, .095); f = v(.418, .06, 8); a.plan(1).sol(f).bois(f, 44, .09, .20, { trou: x => Math.min(1, .28 + Math.max(0, Math.abs(x + .01) - .05) * 7) });
  a.plan(2); for (const [x, y, H] of [[-.245, .29, .56], [-.17, .325, .33], [.235, .30, .50], [.175, .33, .27], [-.33, .3, .5], [.33, .3, .54], [-.42, .3, .45], [.43, .3, .5], [.40, .28, .3]]) a.sapin(x, y, H, .19);
  const X = .030, Y = .392; b.plan(0).forme([[X - .042, Y - .01], [X - .042, Y + .026], [X + .042, Y + .026], [X + .042, Y - .01]]).forme([[X - .042, Y + .02], [X - .020, Y + .048], [X + .002, Y + .02]]).forme([[X + .020, Y + .03], [X + .020, Y + .070], [X + .030, Y + .070], [X + .030, Y + .03]]);
  b.plan(1).forme([[X - .003, Y + .0215], [X - .0235, Y + .050], [X - .021, Y + .0545], [X + .030, Y + .0545], [X + .050, Y + .0225], [X + .048, Y + .0195]]).forme([[X - .049, Y + .0195], [X - .0235, Y + .050], [X - .021, Y + .0545], [X - .025, Y + .054], [X - .051, Y + .0225]]).forme([[X + .0185, Y + .069], [X + .0185, Y + .073], [X + .0315, Y + .073], [X + .0315, Y + .069]]);
  b.plan(2); for (const x of [.012, .027]) b.forme([[X + x - .0045, Y + .005], [X + x + .0045, Y + .005], [X + x + .0045, Y + .0145], [X + x - .0045, Y + .0145]]); b.forme([[X - .0245, Y + .004], [X - .0155, Y + .004], [X - .0155, Y + .016], [X - .0245, Y + .016]]); }, `
vec3 scene(vec2 p){vec3 c=ciel(p.y,.42,C(6,28,48),C(18,82,108),C(112,190,196));c+=vec3(.88,1.,1.)*cielEt(p)*smoothstep(.56,.80,p.y);c+=C(120,210,214)*.16*exp(-dot(p-l(),p-l())*22.);nuages(c,p,9.7,.60,.94,.48,C(14,64,90),C(70,150,166),.5);vec3 br=C(108,184,192);
 relief(c,p,.53+.13*mont(p.x*3.+35.),.47,C(48,122,144),br,vec3(0.),l());c=mix(c,br,.6*nappe(p,.53,.035,4.,2.));vec3 t=m1(p,.7),u=m1(p,.15),b=m2(p,0.);
 c=mix(c,mix(C(94,168,178),C(26,88,110),smoothstep(.46,.56,p.y)),t.r*.92);c=mix(c,C(112,186,192),.66*nappe(p,.478,.032,4.,7.));
 float f=fumee(p,vec2(.055,.467),.27);c=mix(c,C(188,218,220),f*.60);
 c=mix(c,mix(C(58,128,144),C(8,48,68),smoothstep(.41,.52,p.y)),u.g);c=mix(c,C(96,170,180),.42*nappe(p,.437,.024,4.5,12.));
 float y=.398+.014*sin(p.x*9.+.6)+.05*smoothstep(.08,.3,abs(p.x));vec2 w=p-vec2(.045,.385);float s=smoothstep(.003,-.003,p.y-y);
 float r=fbm(vec2(p.x*5.+p.y*7.,p.y*17.));vec3 ne=mix(C(18,66,90),C(128,190,202),smoothstep(.20,.41,p.y)*(.45+.75*r));ne+=C(255,170,84)*(.50*exp(-dot(w*vec2(1.,2.3),w*vec2(1.,2.3))*420.)+.14*exp(-length(w*vec2(1.,2.2))*17.));c=mix(c,ne,s);
 c=mix(c,mix(C(58,44,42),C(24,38,52),smoothstep(.39,.44,p.y)),b.r);c=mix(c,mix(C(104,166,184),C(196,228,230),smoothstep(.41,.45,p.y)),b.g);c=mix(c,C(255,206,120)*1.5,b.b);c=mix(c,ne,smoothstep(.0025,-.0025,p.y-.3895-.005*n(p.x*70.)-.10*max(0.,abs(p.x-.03)-.030)));{vec2 g=p-vec2(.03,.402);c+=C(255,160,74)*.20*exp(-dot(g,g)*700.);}
 float y2=.322+.022*sin(p.x*8.+3.4)+.07*smoothstep(.05,.32,abs(p.x+.02)),k=smoothstep(.004,-.004,p.y-y2);vec3 n2=mix(C(7,34,52),C(58,126,146),smoothstep(.10,.0,y2-p.y)*(.35+.65*fbm(vec2(p.x*6.,p.y*20.))));
 c=mix(c,mix(C(6,30,46),C(3,20,34),smoothstep(.34,.7,p.y)),u.b);c=mix(c,n2,k);
 c=mix(c,C(5,24,38),.85*smoothstep(.31,.10,p.y));return neige(c,p,C(226,244,246));}
`] } } };

const LISTE = [], lieu = {};
for (const s in S) for (const k in S[s].lieux) { const c = s + '-' + k, x = S[s].lieux[k]; LISTE.push(c); lieu[c] = { s, k, nom: x[0], l: x[1], plans: x[2],
  code: Paysages.COMMUN + `vec2 l(){return vec2(${x[1][0].toFixed(3)},${x[1][1].toFixed(3)});}\n` + OUTILS.replace('/* l\'eau calme', (x[4] ? 'vec3 decor(vec2 p);' : '') + '/* l\'eau calme').replace(/vec3 eau\([\s\S]*?return c;\}\n/, m => x[4] ? m : '') + x[3] + (x[4] || '') + FINS }; }
return { S, LISTE, lieu };
})();
