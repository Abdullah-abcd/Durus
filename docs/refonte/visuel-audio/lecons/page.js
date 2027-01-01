/* Trois leçons, un seul moteur : un paysage, des étapes, une fin.
   Textes recopiés : hadith de la pluie = al-Bukhari 79 (arabe lu sur Qaf, français de sounah.com) ;
   le chemin = Muslim 2699 (hadeethenc.com n° 4801, arabe et français) ;
   les trois sortes de mots = al-Ajurrumiyya, Ibn Ajurrum (arabe lu sur Qaf ; français écrit par Claude, à vérifier). */
'use strict';
const $ = s => document.querySelector(s);
const clamp = v => Math.max(0, Math.min(1, v));
const doux = (a, b, t) => { const x = clamp((t - a) / (b - a)); return x * x * (3 - 2 * x); };
/* une valeur qui suit des paliers : [[début, fin, valeur d'arrivée], …] */
const paliers = (t, l) => l.reduce((v, [a, b, c]) => v + (c - v) * doux(a, b, t), 0);

const G = $('#g'), P = $('#p'), c = P.getContext('2d');
let graine = 3; const hasard = () => (graine = (graine * 16807) % 2147483647) / 2147483647;
const gouttes = Array.from({ length: 220 }, () => ({ x: hasard() * 1060 - 60, y: hasard() * 1750, v: 560 + hasard() * 220, l: 20 + hasard() * 24, a: .2 + hasard() * .32 }));
const ronds = Array.from({ length: 30 }, () => ({ k: hasard(), d: 2.2 + hasard() * 1.6 }));
const etoiles = Array.from({ length: 90 }, () => ({ x: hasard() * 941, y: hasard() * 700, r: 1 + hasard() * 2.2, p: hasard() * 7 }));
const eauPoints = [];

function fleur(x, y, r, k) {
  c.fillStyle = k % 3 ? '#f58f97' : '#fbb4b4';
  for (let i = 0; i < 5; i++) { const a = i * 1.2566 + k; c.beginPath(); c.arc(x + Math.cos(a) * r * .62, y + Math.sin(a) * r * .62, r * .5, 0, 7); c.fill(); }
  c.fillStyle = '#fff3dc'; c.beginPath(); c.arc(x, y, r * .26, 0, 7); c.fill();
}
function halo(x, y, R, a) {
  const g = c.createRadialGradient(x, y, 0, x, y, R);
  g.addColorStop(0, 'rgba(255,196,110,' + .75 * a + ')'); g.addColorStop(.35, 'rgba(255,160,80,' + .28 * a + ')'); g.addColorStop(1, 'rgba(255,150,70,0)');
  c.save(); c.globalCompositeOperation = 'lighter'; c.fillStyle = g; c.fillRect(x - R, y - R, R * 2, R * 2); c.restore();
}
/* une lanterne posée au sol, dans les aplats du style */
function lanterne(x, y, e, a) {
  halo(x, y - 80 * e, 190 * e, a);
  c.save(); c.translate(x, y); c.scale(e, e);
  c.fillStyle = 'rgba(70,50,90,.35)'; c.beginPath(); c.ellipse(0, 4, 46, 10, 0, 0, 7); c.fill();
  c.fillStyle = '#35566a'; c.fillRect(-26, -16, 52, 16); c.fillRect(-32, -122, 64, 12);
  c.beginPath(); c.moveTo(-28, -122); c.lineTo(0, -158); c.lineTo(28, -122); c.fill();
  c.strokeStyle = '#35566a'; c.lineWidth = 7; c.beginPath(); c.arc(0, -166, 10, 0, 7); c.stroke();
  c.fillStyle = a > .03 ? 'rgb(255,' + Math.round(170 + 55 * a) + ',' + Math.round(90 + 50 * a) + ')' : '#5d7687';
  c.fillRect(-22, -110, 44, 94);
  c.fillStyle = '#35566a'; c.fillRect(-3, -110, 6, 94);
  c.restore();
}

/* ---------- Leçon 1 : la pluie et la terre ---------- */
const PLUIE = {
  img: () => [IMG.wet, IMG.dry, IMG.m1, IMG.m2, IMG.m3], fin: 98,
  etapes: [
    { d: 0, titre: 'La pluie<br>et la terre', src: 'Un hadith · al-Bukhari, n° 79' },
    { d: 6, ar: 'مَثَلُ مَا بَعَثَنِي اللَّهُ بِهِ مِنَ الْهُدَى وَالْعِلْمِ كَمَثَلِ الْغَيْثِ الْكَثِيرِ أَصَابَ أَرْضًا', fr: '« La guidance et la science avec lesquelles Dieu m’a envoyé sont comparables à une pluie abondante qui arrose le sol.' },
    { d: 18, ar: 'فَكَانَ مِنْهَا نَقِيَّةٌ قَبِلَتِ الْمَاءَ فَأَنْبَتَتِ الْكَلأَ وَالْعُشْبَ الْكَثِيرَ', fr: 'Ici, le terrain est fertile et absorbe l’eau en sorte que les plantes, herbes et arbustes y poussent en grand nombre.' },
    { d: 30, ar: 'وَكَانَتْ مِنْهَا أَجَادِبُ أَمْسَكَتِ الْمَاءَ فَنَفَعَ اللَّهُ بِهَا النَّاسَ فَشَرِبُوا وَسَقَوْا وَزَرَعُوا', fr: 'Là, le terrain est aride et retient les eaux. Dieu les fait servir aux hommes à boire, à abreuver les animaux et à cultiver.' },
    { d: 43, ar: 'وَأَصَابَ مِنْهَا طَائِفَةً أُخْرَى إِنَّمَا هِيَ قِيعَانٌ لَا تُمْسِكُ مَاءً وَلَا تُنْبِتُ كَلأً', fr: 'Enfin, il existe une autre catégorie de terrains : des terrains stériles qui ne retiennent pas les eaux et où il ne pousse aucune herbe.' },
    { d: 56, ar: 'فَذَلِكَ مَثَلُ مَنْ فَقِهَ فِي دِينِ اللَّهِ وَنَفَعَهُ مَا بَعَثَنِي اللَّهُ بِهِ فَعَلِمَ وَعَلَّمَ', fr: 'Telle est la semblance de ceux qui sont instruits dans la religion de Dieu et à qui profite ce avec quoi Dieu m’a envoyé, de sorte qu’ils savent et enseignent ;' },
    { d: 69, ar: 'وَمَثَلُ مَنْ لَمْ يَرْفَعْ بِذَلِكَ رَأْسًا وَلَمْ يَقْبَلْ هُدَى اللَّهِ الَّذِي أُرْسِلْتُ بِهِ', fr: 'et la semblance de ceux qui ne daignent pas lever la tête et qui n’acceptent point la guidance de Dieu avec laquelle j’ai été envoyé. »' },
    { d: 82, ar: 'فَعَلِمَ وَعَلَّمَ', fr: 'Ils savent, et ils enseignent.', grand: 1, src: 'al-Bukhari, n° 79 · traduction : sounah.com' }
  ],
  image(t) {
    const orage = doux(3, 10, t) * (1 - doux(79, 86, t));
    const pluie = doux(6, 12, t) * (1 - doux(78, 83, t));
    /* la terre stérile et celui qui refuse : tout redevient sec */
    const pg = paliers(t, [[19, 28, 1], [43.5, 49, 0], [56.5, 62, 1], [69.5, 75, 0], [82, 87, 1]]);
    const pw = paliers(t, [[31, 40, 1], [43.5, 49, 0], [56.5, 62, 1], [69.5, 75, 0], [82, 87, 1]]);
    const spot = paliers(t, [[18, 20, .8], [43, 45, 0]]);
    const q = doux(30, 31.6, t);
    return { pg, pw, spot, foc: [1 - q, q, 0], nuit: orage, terre: [.84, .85, .93], ciel: [.47, .54, .70], pluie,
      sons: { pluie: .5 * pluie, eau: .42 * pw, oiseaux: .6 * doux(83, 89, t) } };
  },
  dessus(t, e) {
    if (e.pw > .15 && eauPoints.length) {
      c.lineWidth = 2.2;
      ronds.forEach((o, i) => {
        const q = (t / o.d + o.k) % 1, tour = Math.floor(t / o.d + o.k), pt = eauPoints[(i * 977 + tour * 383) % eauPoints.length];
        if (pt[1] < 1120 + e.pw * 600 && e.pluie > 0) { const R = (6 + 22 * q) * (.4 + (pt[1] - 1100) / 800); c.strokeStyle = 'rgba(225,240,245,' + .6 * (1 - q) * e.pluie + ')'; c.beginPath(); c.ellipse(pt[0], pt[1], R, R * .32, 0, 0, 7); c.stroke(); }
      });
    }
    if (t > 85) FLEURS.forEach((s, k) => { const q = doux(k * .14, k * .14 + 1.6, t - 85); if (q > 0) fleur(s[0], s[1], (8 + (s[1] - 1000) / 55) * q, k); });
  }
};

/* ---------- Leçon 2 : le chemin ---------- */
const LAMPES = [[640, 1545, 1], [350, 1468, .84], [655, 1392, .68], [668, 1298, .54], [385, 1250, .44], [540, 1198, .34], [585, 1158, .25]];
const CHEMIN = {
  img: () => [IMG.chemin, IMG.chemin, IMG.chemin_ciel, IMG.chemin_ciel, IMG.chemin_ciel], fin: 48, ciel: 1,
  etapes: [
    { d: 0, titre: 'Le chemin<br>de la science', src: 'Avant de commencer un sentier' },
    { d: 6, ar: 'وَمَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا', fr: '« Quiconque emprunte une voie à la recherche d’un savoir,' },
    { d: 17, ar: 'سَهَّلَ اللهُ لَهُ بِهِ طَرِيقًا إِلَى الْجَنَّةِ', fr: 'Allah lui facilitera grâce à cela une voie vers le Paradis. »', src: 'Muslim, n° 2699 · traduction : hadeethenc.com' },
    { d: 34, titre: 'Ton premier pas', src: 'Une leçon, maintenant.' }
  ],
  image(t) {
    const nuit = paliers(t, [[0, 6, 1], [30, 42, .12]]);
    return { pg: 0, pw: 0, spot: 0, foc: [0, 0, 0], nuit, terre: [.46, .50, .80], ciel: [.20, .25, .50], pluie: 0,
      sons: { pluie: 0, eau: 0, oiseaux: .6 * doux(30, 38, t) } };
  },
  dessus(t, e) {
    const etoile = doux(.3, 1, e.nuit);
    etoiles.forEach(s => { c.fillStyle = 'rgba(255,245,220,' + etoile * (.55 + .4 * Math.sin(t * .7 + s.p)) + ')'; if (s.y < 500 || s.x < 90 || s.x > 870) { c.beginPath(); c.arc(s.x, s.y, s.r, 0, 7); c.fill(); } });
    /* des plus lointaines aux plus proches pour le dessin, allumées de la plus proche à la plus lointaine */
    for (let i = LAMPES.length - 1; i >= 0; i--) { const [x, y, k] = LAMPES[i], d = 9 + i * 2.6; lanterne(x, y, k * .95, doux(d, d + 2.2, t)); }
  }
};

/* ---------- Leçon 3 : les trois sortes de mots, chacune derrière sa porte ---------- */
const PORTES = [
  { nom: 'اسْم', fr: 'nom', q: [[736, 885], [843, 853], [843, 1385], [736, 1360]], t: [790, 1010], f: [790, 1215], d: 15 },
  { nom: 'فِعْل', fr: 'verbe', q: [[100, 870], [181, 895], [181, 1365], [100, 1405]], t: [141, 1010], f: [141, 1215], d: 27 },
  { nom: 'حَرْف', fr: 'particule', q: [[395, 893], [445, 893], [445, 1050], [395, 1050]], t: [420, 960], f: [420, 1100], d: 39 }
];
const QUESTIONS = [['Le tanwîn : c’est le signe de quoi ?', 0], ['« سَوْفَ » : c’est le signe de quoi ?', 1], ['Ni signe du nom, ni signe du verbe : qui est-ce ?', 2]];
let quiz = 0, essai = null;
const MOTS = {
  img: () => [IMG.portes, IMG.portes, IMG.portes_ciel, IMG.portes_ciel, IMG.portes_ciel], fin: 56, ciel: 1,
  etapes: [
    { d: 0, titre: 'Trois sortes<br>de mots', src: 'al-Ajurrumiyya, d’Ibn Ajurrum' },
    { d: 6, ar: 'وَأَقْسَامُهُ ثَلَاثَةٌ: اسْمٌ، وَفِعْلٌ، وَحَرْفٌ جَاءَ لِمَعْنًى', fr: 'La parole a trois sortes de mots : le nom, le verbe, et la particule qui apporte un sens.' },
    { d: 15, ar: 'فَالِاسْمُ يُعْرَفُ: بِالخَفْضِ، وَالتَّنْوِينِ، وَدُخُولِ الأَلِفِ وَاللَّامِ…', fr: 'Le nom se reconnaît au khafd, au tanwîn, à l’article « al »…' },
    { d: 27, ar: 'وَالفِعْلُ يُعْرَفُ: بِقَدْ، وَالسِّينِ، وَسَوْفَ، وَتَاءِ التَّأْنِيثِ السَّاكِنَةِ', fr: 'Le verbe se reconnaît à « qad », au « sîn », à « sawfa » et au tâ’ du féminin sâkin.' },
    { d: 39, ar: 'وَالحَرْفُ: مَا لَا يَصْلُحُ مَعَهُ دَلِيلُ الِاسْمِ، وَلَا دَلِيلُ الفِعْلِ', fr: 'La particule est ce qui n’accepte ni le signe du nom ni le signe du verbe.' },
    { d: 50, titre: 'À toi', src: 'Touche la bonne porte. Français écrit par Claude, à vérifier.' }
  ],
  image(t) {
    const nuit = .9 * doux(3, 9, t);
    return { pg: 0, pw: 0, spot: 0, foc: [0, 0, 0], nuit, terre: [.58, .55, .74], ciel: [.34, .38, .60], pluie: 0,
      sons: { pluie: 0, eau: 0, oiseaux: .22 } };
  },
  dessus(t, e) {
    const jeu = t >= 50;
    PORTES.forEach((p, i) => {
      let a = doux(p.d, p.d + 2.5, t);
      if (jeu) a = quiz > i || quiz >= 3 ? 1 : .12;
      if (jeu && essai && essai.i === i) a = essai.bon ? 1 : .4;
      if (a <= 0) return;
      c.save(); c.beginPath(); p.q.forEach(([x, y], k) => k ? c.lineTo(x, y) : c.moveTo(x, y)); c.closePath();
      const g = c.createLinearGradient(0, p.q[0][1], 0, p.q[2][1]); g.addColorStop(0, 'rgba(255,214,140,' + .95 * a + ')'); g.addColorStop(1, 'rgba(232,135,70,' + .95 * a + ')');
      c.fillStyle = g; c.fill(); c.restore();
      halo((p.q[0][0] + p.q[1][0]) / 2, p.q[2][1] - 40, i === 2 ? 130 : 250, .7 * a);
      /* le nom n'est pas écrit pendant le jeu : c'est à retrouver */
      const montre = jeu ? (quiz > i || quiz >= 3) : true;
      if (!montre || a < .2) return;
      c.save(); c.textAlign = 'center'; c.textBaseline = 'middle'; c.globalAlpha = a;
      c.fillStyle = '#3b2238'; c.font = '700 ' + (i === 2 ? 36 : 56) + 'px Ar'; c.direction = 'rtl'; c.fillText(p.nom, p.t[0], p.t[1]);
      c.direction = 'ltr'; c.font = '800 ' + (i === 2 ? 30 : 36) + 'px UI';
      const w = c.measureText(p.fr).width + 26; c.fillStyle = 'rgba(12,24,38,.82)'; c.beginPath(); c.roundRect(p.f[0] - w / 2, p.f[1] - 26, w, 52, 26); c.fill();
      c.fillStyle = '#ffe9bd'; c.fillText(p.fr, p.f[0], p.f[1] + 2); c.restore();
    });
  }
};

/* ---------- le moteur ---------- */
const LECONS = { pluie: PLUIE, chemin: CHEMIN, portes: MOTS };
const gl = G.getContext('webgl', { preserveDrawingBuffer: true });
const VS = 'attribute vec2 p;varying vec2 u;void main(){u=vec2(p.x*.5+.5,.5-p.y*.5);gl_Position=vec4(p,0,1);}';
const FS = `precision mediump float;varying vec2 u;uniform sampler2D wet,dry,m1,m2,m3;
uniform float pg,pw,nuit,t,spot,seul;uniform vec3 foc,terre,ceil_;
void main(){
 vec3 a=texture2D(wet,u).rgb,b=texture2D(dry,u).rgb,A=texture2D(m1,u).rgb,B=texture2D(m2,u).rgb;
 A.rg*=1.-seul; B*=1.-seul;
 float g=A.r*smoothstep(B.r-.05,B.r+.05,pg*1.12-.06), w=A.g*smoothstep(B.g-.05,B.g+.05,pw*1.12-.06), ciel=A.b;
 vec3 c=mix(b,a,max(g,w));
 c+=vec3(.07,.09,.05)*(A.r*exp(-pow((B.r-(pg*1.12-.06))*18.,2.))*step(.001,pg)*step(pg,.999));
 c+=vec3(.09,.15,.18)*(A.g*exp(-pow((B.g-(pw*1.12-.06))*16.,2.))*step(.001,pw)*step(pw,.999));
 float l=sin(u.y*230.+sin(u.x*23.+t*.5)*3.+t*.9)*sin(u.x*31.-u.y*57.+t*.6); c+=w*smoothstep(.80,1.,l)*.10;
 c=mix(c,c*mix(terre,ceil_,ciel),nuit);
 float cible=clamp(foc.x*texture2D(m3,u).r*(1.-seul)+foc.y*A.g,0.,1.);
 float gris=dot(c,vec3(.3,.59,.11));
 c=mix(c,mix(c,vec3(gris),.5)*.66,spot*(1.-cible)*(1.-ciel*.7));
 gl_FragColor=vec4(c,1.);
}`;
function shader(type, src) { const s = gl.createShader(type); gl.shaderSource(s, src); gl.compileShader(s); if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(s)); return s; }
const pr = gl.createProgram(); gl.attachShader(pr, shader(gl.VERTEX_SHADER, VS)); gl.attachShader(pr, shader(gl.FRAGMENT_SHADER, FS)); gl.linkProgram(pr); gl.useProgram(pr);
gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW);
gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
const U = n => gl.getUniformLocation(pr, n);
const u = {}; ['pg', 'pw', 'nuit', 't', 'spot', 'seul', 'foc', 'terre', 'ceil_'].forEach(n => u[n] = U(n));
['wet', 'dry', 'm1', 'm2', 'm3'].forEach((n, i) => gl.uniform1i(U(n), i));
const image = src => new Promise((ok, non) => { const i = new Image(); i.onload = () => ok(i); i.onerror = non; i.src = src; });
const textures = {};
async function charge(nom) {
  if (!textures[nom]) textures[nom] = Promise.all(LECONS[nom].img().map(image)).then(ims => ({ ims, tex: ims.map(im => {
    const x = gl.createTexture(); gl.bindTexture(gl.TEXTURE_2D, x); gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGB, gl.RGB, gl.UNSIGNED_BYTE, im);
    for (const [p, v] of [[gl.TEXTURE_MIN_FILTER, gl.LINEAR], [gl.TEXTURE_MAG_FILTER, gl.LINEAR], [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, p, v);
    return x; }) }));
  return textures[nom];
}

/* le son : de vrais enregistrements libres, seulement si on le demande */
let ac = null, gains = {}, veutSon = false;
function prepareSon() {
  ac = new AudioContext();
  Object.entries(SONS).forEach(([nom, b64]) => {
    const g = ac.createGain(); g.gain.value = 0; g.connect(ac.destination); gains[nom] = g;
    ac.decodeAudioData(Uint8Array.from(atob(b64), x => x.charCodeAt(0)).buffer).then(buf => { const s = ac.createBufferSource(); s.buffer = buf; s.loop = true; s.loopStart = .15; s.loopEnd = buf.duration - .15; s.connect(g); s.start(); });
  });
}
$('#son').onclick = () => { veutSon = !veutSon; $('#son').classList.toggle('on', veutSon); if (!ac) prepareSon(); if (veutSon) ac.resume(); };

let L = null, nomL = 'pluie', T = 0, avant = null, arret = false, courant = -1, divs = [], pret = false;
async function ouvre(nom) {
  nomL = nom; pret = false;
  const x = await charge(nom); if (nom !== nomL) return;
  L = LECONS[nom]; T = 0; courant = -1; arret = false; quiz = 0; essai = null;
  x.tex.forEach((t, i) => { gl.activeTexture(gl.TEXTURE0 + i); gl.bindTexture(gl.TEXTURE_2D, t); });
  $('#textes').textContent = '';
  divs = L.etapes.map(e => {
    const d = document.createElement('div'); d.className = 'txt';
    d.innerHTML = (e.titre ? '<div class="titre">' + e.titre + '</div>' : '') +
      (e.ar ? '<div class="ar" lang="ar"' + (e.grand ? ' style="font-size:40px"' : '') + '>' + e.ar + '</div><div class="fr">' + e.fr + '</div>' : '') +
      (e.src ? '<div class="src">' + e.src + '</div>' : '');
    $('#textes').appendChild(d); return d;
  });
  document.querySelectorAll('[data-l]').forEach(b => b.classList.toggle('on', b.dataset.l === nom));
  if (nom === 'pluie' && !eauPoints.length) {
    const k = document.createElement('canvas'); k.width = 941; k.height = 1672; const g = k.getContext('2d'); g.drawImage(x.ims[2], 0, 0);
    const d = g.getImageData(0, 0, 941, 1672).data;
    for (let y = 1180; y < 1660; y += 14) for (let X = 120; X < 820; X += 19) if (d[(y * 941 + X) * 4 + 1] > 240) eauPoints.push([X, y]);
  }
  pret = true;
}
function dessine(t) {
  const e = L.image(t);
  let k = 0; L.etapes.forEach((x, i) => { if (t >= x.d) k = i; });
  if (k !== courant) { courant = k; divs.forEach((d, i) => d.classList.toggle('on', i === k)); }
  gl.uniform1f(u.seul, L.ciel ? 1 : 0); gl.uniform1f(u.t, t);
  for (const n of ['pg', 'pw', 'nuit', 'spot']) gl.uniform1f(u[n], e[n]);
  gl.uniform3f(u.foc, ...e.foc); gl.uniform3f(u.terre, ...e.terre); gl.uniform3f(u.ceil_, ...e.ciel);
  gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
  c.clearRect(0, 0, 941, 1672); L.dessus(t, e);
  if (e.pluie > 0) {
    c.lineCap = 'round'; c.lineWidth = 2.4;
    gouttes.forEach((o, i) => {
      if (i / gouttes.length > e.pluie) return;
      const y = (o.y + t * o.v) % 1750 - 60, x = o.x - (y / 1672) * 46;
      c.strokeStyle = 'rgba(226,240,250,' + o.a + ')'; c.beginPath(); c.moveTo(x, y); c.lineTo(x - o.l * .027, y + o.l); c.stroke();
    });
  }
  if (ac) for (const n in gains) gains[n].gain.setTargetAtTime(veutSon && !arret ? e.sons[n] : 0, ac.currentTime, .4);
  const q = $('#quiz');
  if (L === MOTS && t >= 50) { q.style.display = 'block'; q.textContent = essai ? essai.mot : quiz < 3 ? QUESTIONS[quiz][0] : 'Bravo, les trois sont à leur place. Touche pour revoir.'; }
  else q.style.display = 'none';
  $('#prog').style.width = 100 * clamp(t / L.fin) + '%';
}
function boucle(n) {
  if (avant !== null && !arret) T += Math.min(.1, (n - avant) / 1000);
  avant = n; if (pret) dessine(T); requestAnimationFrame(boucle);
}
function touche(ev) {
  if (!pret) return;
  if (L === MOTS && T >= 50) {
    if (quiz >= 3) return ouvre(nomL);
    if (essai) return;
    const r = P.getBoundingClientRect(), s = Math.max(r.width / 941, r.height / 1672);
    const x = (ev.clientX - r.left - (r.width - 941 * s) / 2) / s, y = (ev.clientY - r.top - (r.height - 1672 * s) / 2) / s;
    /* zone large autour de chaque porte, pour un doigt d'enfant */
    const i = PORTES.findIndex(p => { const xs = p.q.map(a => a[0]), ys = p.q.map(a => a[1]); return x > Math.min(...xs) - 60 && x < Math.max(...xs) + 60 && y > Math.min(...ys) - 60 && y < Math.max(...ys) + 80; });
    if (i < 0) return;
    const bon = i === QUESTIONS[quiz][1];
    essai = { i, bon, mot: bon ? 'Oui : ' + PORTES[i].fr + '.' : 'Pas celle-là. Essaie encore.' };
    setTimeout(() => { if (bon) quiz++; essai = null; }, 1400);
    return;
  }
  if (T >= L.fin) return ouvre(nomL);
  arret = !arret;
}
$('#scene').onclick = touche;
document.querySelectorAll('[data-l]').forEach(b => b.onclick = () => ouvre(b.dataset.l));
window.aller = t => { T = t; };
window.etat = () => ({ lecon: nomL, T, quiz, arret });
Promise.all([document.fonts.load('700 40px Ar', 'اسم'), document.fonts.load('800 30px UI')]).then(() => ouvre('pluie')).then(() => requestAnimationFrame(boucle));
