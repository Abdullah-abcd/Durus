/* Une seule scène. Le texte arabe est recopié de Sahih al-Bukhari 79 (lu sur Qaf, Irshad al-Sari 1/178) ; le français est le sens, écrit par Claude. */
'use strict';
const ETAPES = [
  { d: 0, titre: 'La pluie<br>et la terre', src: 'Un hadith · Sahih al-Bukhari, n° 79' },
  { d: 7, ar: 'مَثَلُ مَا بَعَثَنِي اللَّهُ بِهِ مِنَ الْهُدَى وَالْعِلْمِ كَمَثَلِ الْغَيْثِ الْكَثِيرِ أَصَابَ أَرْضًا',
    fr: 'La guidée et la science avec lesquelles Allah m’a envoyé sont comme une pluie abondante tombée sur une terre.' },
  { d: 18, ar: 'فَكَانَ مِنْهَا نَقِيَّةٌ قَبِلَتِ الْمَاءَ فَأَنْبَتَتِ الْكَلأَ وَالْعُشْبَ الْكَثِيرَ',
    fr: 'Une partie, bonne, a reçu l’eau et a fait pousser beaucoup d’herbe.' },
  { d: 29, ar: 'وَكَانَتْ مِنْهَا أَجَادِبُ أَمْسَكَتِ الْمَاءَ فَنَفَعَ اللَّهُ بِهَا النَّاسَ فَشَرِبُوا وَسَقَوْا وَزَرَعُوا',
    fr: 'Une partie, dure, a retenu l’eau : Allah en a fait profiter les gens, qui ont bu, abreuvé et cultivé.' },
  { d: 41, ar: 'وَأَصَابَ مِنْهَا طَائِفَةً أُخْرَى إِنَّمَا هِيَ قِيعَانٌ لَا تُمْسِكُ مَاءً وَلَا تُنْبِتُ كَلأً',
    fr: 'Elle a touché une autre partie : des plaines lisses, qui ne retiennent pas l’eau et ne font rien pousser.' },
  { d: 52, ar: 'فَذَلِكَ مَثَلُ مَنْ فَقِهَ فِي دِينِ اللَّهِ وَنَفَعَهُ مَا بَعَثَنِي اللَّهُ بِهِ فَعَلِمَ وَعَلَّمَ',
    fr: 'Tel est celui qui comprend la religion d’Allah et profite de ce avec quoi Il m’a envoyé : il apprend et il enseigne.' },
  { d: 64, ar: 'وَمَثَلُ مَنْ لَمْ يَرْفَعْ بِذَلِكَ رَأْسًا وَلَمْ يَقْبَلْ هُدَى اللَّهِ الَّذِي أُرْسِلْتُ بِهِ',
    fr: 'Et tel est celui qui n’y prête aucune attention et n’accepte pas la guidée d’Allah avec laquelle j’ai été envoyé.' },
  { d: 76, ar: 'فَعَلِمَ وَعَلَّمَ', fr: 'Il apprend, et il enseigne.', src: 'Sahih al-Bukhari, n° 79 · sens en français écrit par Claude, à vérifier', grand: 1 }
];
const FIN = 86;
const $ = s => document.querySelector(s);
const clamp = v => Math.max(0, Math.min(1, v));
const doux = (a, b, t) => { const x = clamp((t - a) / (b - a)); return x * x * (3 - 2 * x); };

const divs = ETAPES.map(e => {
  const d = document.createElement('div'); d.className = 'txt';
  d.innerHTML = (e.titre ? '<div class="titre">' + e.titre + '</div>' : '') +
    (e.ar ? '<div class="ar" lang="ar"' + (e.grand ? ' style="font-size:40px"' : '') + '>' + e.ar + '</div><div class="fr">' + e.fr + '</div>' : '') +
    (e.src ? '<div class="src">' + e.src + '</div>' : '');
  $('#textes').appendChild(d); return d;
});

const G = $('#g'), P = $('#p'), c = P.getContext('2d');
const gl = G.getContext('webgl', { preserveDrawingBuffer: true });
const VS = 'attribute vec2 p;varying vec2 u;void main(){u=vec2(p.x*.5+.5,.5-p.y*.5);gl_Position=vec4(p,0,1);}';
const FS = `precision mediump float;varying vec2 u;uniform sampler2D wet,dry,m1,m2,m3;
uniform float pg,pw,orage,t,spot;uniform vec3 foc;
void main(){
 vec3 a=texture2D(wet,u).rgb,b=texture2D(dry,u).rgb,A=texture2D(m1,u).rgb,B=texture2D(m2,u).rgb;
 float g=A.r*smoothstep(B.r-.05,B.r+.05,pg*1.12-.06), w=A.g*smoothstep(B.g-.05,B.g+.05,pw*1.12-.06), ciel=A.b;
 vec3 c=mix(b,a,max(g,w));
 /* lumière au front de l'eau et des feuilles */
 c+=vec3(.07,.09,.05)*(A.r*exp(-pow((B.r-(pg*1.12-.06))*18.,2.))*step(.001,pg)*step(pg,.999));
 c+=vec3(.09,.15,.18)*(A.g*exp(-pow((B.g-(pw*1.12-.06))*16.,2.))*step(.001,pw)*step(pw,.999));
 float l=sin(u.y*230.+sin(u.x*23.+t*.5)*3.+t*.9)*sin(u.x*31.-u.y*57.+t*.6); c+=w*smoothstep(.80,1.,l)*.10;
 c=mix(c,c*mix(vec3(.82,.83,.92),vec3(.47,.54,.70),ciel),orage);
 float cible=clamp(foc.x*texture2D(m3,u).r+foc.y*A.g+foc.z*B.b,0.,1.);
 float gris=dot(c,vec3(.3,.59,.11));
 c=mix(c,mix(c,vec3(gris),.55)*.58,spot*(1.-cible)*(1.-ciel*.7));
 c+=vec3(.07,.045,0.)*spot*foc.z*B.b;
 c=mix(c,vec3(.10,.19,.28),(1.-smoothstep(.05,.40,u.y))*(.40+.12*orage));
 gl_FragColor=vec4(c,1.);
}`;
function shader(type, src) { const s = gl.createShader(type); gl.shaderSource(s, src); gl.compileShader(s); if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(s)); return s; }
const pr = gl.createProgram(); gl.attachShader(pr, shader(gl.VERTEX_SHADER, VS)); gl.attachShader(pr, shader(gl.FRAGMENT_SHADER, FS)); gl.linkProgram(pr); gl.useProgram(pr);
gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW);
gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
const U = n => gl.getUniformLocation(pr, n);
const u = { pg: U('pg'), pw: U('pw'), orage: U('orage'), t: U('t'), spot: U('spot'), foc: U('foc') };

const eauPoints = [];
const image = src => new Promise((ok, non) => { const i = new Image(); i.onload = () => ok(i); i.onerror = non; i.src = src; });

/* La pluie, les ronds sur l'eau, les fleurs */
let graine = 3; const hasard = () => (graine = (graine * 16807) % 2147483647) / 2147483647;
const gouttes = Array.from({ length: 230 }, () => ({ x: hasard() * 1060 - 60, y: hasard() * 1750, v: 620 + hasard() * 260, l: 20 + hasard() * 26, a: .22 + hasard() * .36 }));
const ronds = Array.from({ length: 30 }, () => ({ k: hasard(), d: 2 + hasard() * 1.6 }));
function fleur(x, y, r, k) {
  c.fillStyle = k % 3 ? '#f58f97' : '#fbb4b4';
  for (let i = 0; i < 5; i++) { const a = i * 1.2566 + k; c.beginPath(); c.arc(x + Math.cos(a) * r * .62, y + Math.sin(a) * r * .62, r * .5, 0, 7); c.fill(); }
  c.fillStyle = '#fff3dc'; c.beginPath(); c.arc(x, y, r * .26, 0, 7); c.fill();
}
function ciel2(t, pluie, pw) {
  c.clearRect(0, 0, 941, 1672);
  if (pw > .15 && eauPoints.length) {
    c.lineWidth = 2.2;
    ronds.forEach((o, i) => {
      const q = (t / o.d + o.k) % 1, tour = Math.floor(t / o.d + o.k);
      const pt = eauPoints[(i * 977 + tour * 383) % eauPoints.length];
      if (pt[1] < 1120 + pw * 600) { const R = (6 + 22 * q) * (.4 + (pt[1] - 1100) / 800); c.strokeStyle = 'rgba(225,240,245,' + .6 * (1 - q) * pluie + ')'; c.beginPath(); c.ellipse(pt[0], pt[1], R, R * .32, 0, 0, 7); c.stroke(); }
    });
  }
  const f = t - 74;
  if (f > 0) FLEURS.forEach((s, k) => { const q = doux(k * .14, k * .14 + 1.6, f); if (q > 0) fleur(s[0], s[1], (8 + (s[1] - 1000) / 55) * q, k); });
  if (pluie > 0) {
    c.lineCap = 'round'; c.lineWidth = 2.4;
    gouttes.forEach((o, i) => {
      if (i / gouttes.length > pluie) return;
      const y = (o.y + t * o.v) % 1750 - 60, x = o.x - (y / 1672) * 46;
      c.strokeStyle = 'rgba(226,240,250,' + o.a + ')'; c.beginPath(); c.moveTo(x, y); c.lineTo(x - o.l * .027, y + o.l); c.stroke();
    });
  }
}

/* Le son : un vrai enregistrement de pluie (domaine libre), seulement si on le demande */
let son = null, veutSon = false;
function volume(pluie) { if (son) son.volume = .55 * pluie; }
$('#son').onclick = () => {
  veutSon = !veutSon; $('#son').classList.toggle('on', veutSon);
  if (!son && window.SONS) { son = new Audio('data:audio/mpeg;base64,' + SONS.pluie); son.loop = true; }
  if (son) { if (veutSon && !arret) son.play().catch(() => {}); else son.pause(); }
};

let T = 0, avant = null, arret = false, courant = -1;
function dessine(t) {
  const orage = doux(4, 11, t) * (1 - doux(72, 79, t));
  const pluie = doux(7, 13, t) * (1 - doux(70, 76, t));
  const pg = doux(19, 28.5, t), pw = doux(30, 39.5, t);
  let k = 0; ETAPES.forEach((e, i) => { if (t >= e.d) k = i; });
  if (k !== courant) { courant = k; divs.forEach((d, i) => d.classList.toggle('on', i === k)); }
  const spot = .85 * doux(18, 20, t) * (1 - doux(74.5, 76.5, t));
  const foc = [[1, 0, 0], [1, 0, 0], [1, 0, 0], [0, 1, 0], [0, 0, 1], [1, 1, 0], [0, 0, 1], [1, 1, 1]];
  /* passage doux d'une terre à l'autre */
  const q = doux(ETAPES[k].d, ETAPES[k].d + 1.6, t), av = foc[Math.max(0, k - 1)], ap = foc[k];
  gl.uniform3f(u.foc, ...ap.map((v, i) => av[i] + (v - av[i]) * q));
  gl.uniform1f(u.pg, pg); gl.uniform1f(u.pw, pw); gl.uniform1f(u.orage, orage); gl.uniform1f(u.t, t); gl.uniform1f(u.spot, spot);
  gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
  ciel2(t, pluie, pw); volume(pluie);
  $('#prog').style.width = 100 * clamp(t / FIN) + '%';
}
function boucle(n) {
  if (avant !== null && !arret) T += Math.min(.1, (n - avant) / 1000);
  avant = n; dessine(T); requestAnimationFrame(boucle);
}
const bascule = () => { arret = !arret; $('#pause').textContent = arret ? 'Reprendre' : 'Pause'; if (son && veutSon) arret ? son.pause() : son.play().catch(() => {}); };
$('#pause').onclick = bascule; $('#scene').onclick = bascule;
$('#revoir').onclick = () => { T = 0; courant = -1; if (arret) bascule(); };
window.aller = t => { T = t; };

Promise.all([IMG.wet, IMG.dry, IMG.m1, IMG.m2, IMG.m3].map(image)).then(ims => {
  ims.forEach((im, i) => {
    gl.activeTexture(gl.TEXTURE0 + i); gl.bindTexture(gl.TEXTURE_2D, gl.createTexture());
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGB, gl.RGB, gl.UNSIGNED_BYTE, im);
    for (const [p, v] of [[gl.TEXTURE_MIN_FILTER, gl.LINEAR], [gl.TEXTURE_MAG_FILTER, gl.LINEAR], [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, p, v);
    gl.uniform1i(U(['wet', 'dry', 'm1', 'm2', 'm3'][i]), i);
  });
  const k = document.createElement('canvas'); k.width = 941; k.height = 1672; const x = k.getContext('2d'); x.drawImage(ims[2], 0, 0);
  const d = x.getImageData(0, 0, 941, 1672).data;
  for (let y = 1180; y < 1660; y += 14) for (let X = 120; X < 820; X += 19) if (d[(y * 941 + X) * 4 + 1] > 240) eauPoints.push([X, y]);
  requestAnimationFrame(boucle);
});
