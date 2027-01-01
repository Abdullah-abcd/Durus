/* Trois leçons, un seul moteur : un paysage, des étapes, le texte sur l'image, français d'abord.
   Textes : hadith de la pluie = al-Bukhari 79 (arabe lu sur Qaf ; français de sounah.com, où « Dieu » est écrit « Allah » à la demande) ;
   le chemin = Muslim 2699 (hadeethenc.com n° 4801) ;
   les mots = al-Ajurrumiyya (arabe lu sur Qaf) ; les exemples هل، في، لم = Mutammimat al-Ajurrumiyya (lu sur Qaf). */
'use strict';
const $ = s => document.querySelector(s);
const clamp = v => Math.max(0, Math.min(1, v));
const doux = (a, b, t) => { const x = clamp((t - a) / (b - a)); return x * x * (3 - 2 * x); };
/* une valeur qui suit des paliers : [[début, fin, valeur d'arrivée], …] */
const paliers = (t, l) => l.reduce((v, [a, b, c]) => v + (c - v) * doux(a, b, t), 0);

const G = $('#g'), TP = $('#d'), P = $('#p'), c = P.getContext('2d'), dc = TP.getContext('2d');
let q = .8, cleG = '', quandG = 0, cleD = '';
let graine = 3; const hasard = () => (graine = (graine * 16807) % 2147483647) / 2147483647;
const etoiles = Array.from({ length: 90 }, () => ({ x: hasard() * 941, y: hasard() * 800, r: 1.4 + hasard() * 2.4, p: hasard() * 7 }));
const petales = Array.from({ length: 16 }, () => ({ x: hasard() * 941, d: 9 + hasard() * 7, k: hasard(), r: 9 + hasard() * 8 }));

function fleur(x, y, r, k) {
  c.fillStyle = k % 3 ? '#f58f97' : '#fbb4b4';
  for (let i = 0; i < 5; i++) { const a = i * 1.2566 + k; c.beginPath(); c.arc(x + Math.cos(a) * r * .62, y + Math.sin(a) * r * .62, r * .5, 0, 7); c.fill(); }
  c.fillStyle = '#fff3dc'; c.beginPath(); c.arc(x, y, r * .26, 0, 7); c.fill();
}
const ronde = (taille, arrets) => { const k = document.createElement('canvas'); k.width = k.height = taille; const g = k.getContext('2d'), r = g.createRadialGradient(taille / 2, taille / 2, 0, taille / 2, taille / 2, taille / 2);
  arrets.forEach(a => r.addColorStop(a[0], a[1])); g.fillStyle = r; g.fillRect(0, 0, taille, taille); return k; };
const HALO = ronde(256, [[0, 'rgba(255,200,115,.6)'], [.4, 'rgba(255,165,85,.2)'], [1, 'rgba(255,150,70,0)']]);
const GRAIN = ronde(48, [[0, 'rgba(255,236,180,1)'], [.22, 'rgba(255,214,130,.95)'], [.5, 'rgba(255,190,90,.3)'], [1, 'rgba(255,180,80,0)']]);
function halo(x, y, R, a, g = c) {
  g.save(); g.globalCompositeOperation = 'lighter'; g.globalAlpha = clamp(a); g.drawImage(HALO, x - R, y - R, R * 2, R * 2); g.restore();
}
/* de grands nuages en aplats, qui glissent lentement (la toile se répète sans couture) */
function dessineNuages() {
  const k = document.createElement('canvas'); k.width = 1024; k.height = 2048; const x = k.getContext('2d');
  const nuage = (cx, cy, w) => {
    for (const d of [0, -1024, 1024]) {
      const X = cx + d; x.fillStyle = '#fbf0da'; x.beginPath();
      [[-.36, -.02, .1], [-.2, -.1, .17], [.04, -.17, .24], [.26, -.08, .16], [.4, -.01, .09]].forEach(([a, b, r]) => { x.moveTo(X + a * w + r * w, cy + b * w); x.arc(X + a * w, cy + b * w, r * w, 0, 7); });
      x.roundRect(X - .47 * w, cy - .09 * w, .97 * w, .17 * w, .085 * w); x.fill();
    }
  };
  nuage(235, 175, 300); nuage(745, 335, 230); nuage(430, 515, 170); nuage(900, 700, 250); nuage(180, 830, 220); nuage(600, 960, 280);
  return k;
}
/* une lanterne marocaine : dôme, pans de verre, deux tons */
function lanterne(x, y, e, a) {
  if (a > .02) halo(x, y - 95 * e, 170 * e, a);
  c.save(); c.translate(x, y); c.scale(e, e);
  const poly = (col, pts) => { c.fillStyle = col; c.beginPath(); pts.forEach(([X, Y], i) => i ? c.lineTo(X, Y) : c.moveTo(X, Y)); c.closePath(); c.fill(); };
  c.fillStyle = 'rgba(80,55,100,.35)'; c.beginPath(); c.ellipse(8, 4, 52, 11, 0, 0, 7); c.fill();
  poly('#2f5466', [[-30, 0], [30, 0], [18, -16], [-18, -16]]); poly('#2f5466', [[-6, -16], [6, -16], [6, -44], [-6, -44]]);
  poly('#3d6b7c', [[-22, -44], [22, -44], [34, -60], [-34, -60]]);
  const v = i => a > .5 ? ['#ffbe60', '#ffe59e', '#ec964e'][i] : ['#587485', '#6d8b99', '#4b6677'][i];
  poly(v(0), [[-34, -60], [-13, -60], [-17, -138], [-40, -124]]); poly(v(1), [[-13, -60], [15, -60], [17, -138], [-17, -138]]); poly(v(2), [[15, -60], [34, -60], [40, -124], [17, -138]]);
  c.strokeStyle = '#2f5466'; c.lineWidth = 4;
  [[[-34, -60], [-40, -124]], [[-13, -60], [-17, -138]], [[15, -60], [17, -138]], [[34, -60], [40, -124]]].forEach(([p, q]) => { c.beginPath(); c.moveTo(...p); c.lineTo(...q); c.stroke(); });
  poly('#2f5466', [[-46, -122], [-18, -140], [18, -140], [46, -122], [40, -116], [17, -131], [-17, -131], [-40, -116]]);
  c.fillStyle = '#3d6b7c'; c.beginPath(); c.moveTo(-34, -134); c.bezierCurveTo(-38, -176, -8, -176, 0, -194); c.bezierCurveTo(8, -176, 38, -176, 34, -134); c.fill();
  c.fillStyle = '#2f5466'; c.beginPath(); c.moveTo(0, -194); c.bezierCurveTo(8, -176, 38, -176, 34, -134); c.lineTo(8, -138); c.fill();
  c.strokeStyle = '#2f5466'; c.lineWidth = 6; c.beginPath(); c.arc(0, -204, 9, 0, 7); c.stroke();
  c.restore();
}

const ar = t => '<div class="ar" lang="ar">' + t + '</div>', fr = t => '<div class="fr">' + t + '</div>', src = t => '<div class="src">' + t + '</div>', titre = t => '<div class="titre">' + t + '</div>';

/* ---------- Leçon 1 : la pluie et la terre ---------- */
const HADITH = [
  ['مَثَلُ مَا بَعَثَنِي اللَّهُ بِهِ مِنَ الْهُدَى وَالْعِلْمِ كَمَثَلِ الْغَيْثِ الْكَثِيرِ أَصَابَ أَرْضًا', '« La guidance et la science avec lesquelles Allah m’a envoyé sont comparables à une pluie abondante qui arrose le sol.'],
  ['فَكَانَ مِنْهَا نَقِيَّةٌ قَبِلَتِ الْمَاءَ فَأَنْبَتَتِ الْكَلأَ وَالْعُشْبَ الْكَثِيرَ', 'Ici, le terrain est fertile et absorbe l’eau en sorte que les plantes, herbes et arbustes y poussent en grand nombre.'],
  ['وَكَانَتْ مِنْهَا أَجَادِبُ أَمْسَكَتِ الْمَاءَ', 'Là, le terrain est aride et retient les eaux.'],
  ['فَنَفَعَ اللَّهُ بِهَا النَّاسَ فَشَرِبُوا وَسَقَوْا وَزَرَعُوا', 'Allah les fait servir aux hommes à boire, à abreuver les animaux et à cultiver.'],
  ['وَأَصَابَ مِنْهَا طَائِفَةً أُخْرَى إِنَّمَا هِيَ قِيعَانٌ', 'Enfin, il existe une autre catégorie de terrains, ce sont des terrains stériles'],
  ['لَا تُمْسِكُ مَاءً وَلَا تُنْبِتُ كَلأً', 'qui ne retiennent pas les eaux et où il ne pousse aucune herbe.'],
  ['فَذَلِكَ مَثَلُ مَنْ فَقِهَ فِي دِينِ اللَّهِ وَنَفَعَهُ مَا بَعَثَنِي اللَّهُ بِهِ', 'Telle est la semblance de ceux qui sont instruits dans la religion d’Allah et à qui profite ce avec quoi Allah m’a envoyé,'],
  ['فَعَلِمَ وَعَلَّمَ', 'de sorte qu’ils savent et enseignent ;'],
  ['وَمَثَلُ مَنْ لَمْ يَرْفَعْ بِذَلِكَ رَأْسًا', 'et la semblance de ceux qui ne daignent pas lever la tête'],
  ['وَلَمْ يَقْبَلْ هُدَى اللَّهِ الَّذِي أُرْسِلْتُ بِهِ', 'et qui n’acceptent point la guidance d’Allah avec laquelle j’ai été envoyé. »']
];
const NAWAWI = [
  ['وَكَذَا النَّوْعُ الْأَوَّلُ مِنَ النَّاسِ يَبْلُغُهُ الهدى وَالْعِلْمُ فَيَحْفَظُهُ فَيَحْيَا قَلْبُهُ وَيَعْمَلُ بِهِ وَيُعَلِّمُهُ غَيْرَهُ فَيَنْتَفِعُ وَيَنْفَعُ',
    '« La première sorte de gens : la guidée et la science lui parviennent, il les mémorise, son cœur revit, il les pratique et les enseigne à d’autres ; il en profite et fait profiter. »'],
  ['وَكَذَا النَّوْعُ الثَّانِي مِنَ النَّاسِ لَهُمْ قُلُوبٌ حَافِظَةٌ لَكِنْ لَيْسَتْ لَهُمْ أَفْهَامٌ ثَاقِبَةٌ',
    '« La deuxième sorte de gens : ils ont des cœurs qui retiennent, mais pas de compréhension pénétrante. »'],
  ['وَكَذَا النَّوْعُ الثَّالِثُ مِنَ النَّاسِ لَيْسَتْ لَهُمْ قُلُوبٌ حَافِظَةٌ وَلَا أَفْهَامٌ وَاعِيَةٌ',
    '« La troisième sorte de gens : ils n’ont ni cœurs qui retiennent ni compréhension attentive. »']
];
const HS = 'al-Bukhari, n° 79 · traduction : sounah.com';
/* le livre du savant, à la page citée (ouvert et vérifié sur Qaf) */
const LIVRE = '<a class="livre" href="https://qaf.ai/ar/passages/7c7bdceb-f83e-5e54-b6ed-e99f7a3eae27" target="_blank" rel="noopener">Ouvrir le livre (en arabe)</a>';
const PLUS = '<button class="livre" data-tout>Lire la page en français</button>';
const PREUVE = 'Explication de l’imam an-Nawawi, dans son livre « Sharh Sahih Muslim », tome 15, p. 47-48<br>Français traduit par Claude, non officiel<br>';
const D = [5, 14, 24, 30, 39, 46, 54, 62, 68, 74];
/* la carte des surfaces (surfaces.py) : R = proximité, V = sol 1 / dessus d'objet 3, B = eau */
let carte = null;
const LW = 470, LH = 836;
function lisCarte(img) {
  const k = document.createElement('canvas'); k.width = LW; k.height = LH; const g = k.getContext('2d'); g.imageSmoothingEnabled = false; g.drawImage(img, 0, 0, LW, LH);
  const d = g.getImageData(0, 0, LW, LH).data, sol = [], eau = [], objet = [];
  for (let y = 1; y < LH; y++) for (let x = 1; x < LW - 1; x++) {
    const i = (y * LW + x) * 4, n = Math.round(d[i + 1] / 50), pt = [x * 2, y * 2, d[i] / 255, n === 1];
    if (d[i + 2] > 128) eau.push(pt); else if (n === 1) sol.push(pt);
    if (n === 3) objet.push(pt);
  }
  carte = { d, sol, eau, objet };
}
const alea = (i, k) => { const s = Math.sin(i * 127.1 + k * 311.7) * 43758.5453; return s - Math.floor(s); };
/* devant le point (x, y), y a-t-il quelque chose de plus proche que la goutte ? alors on ne la voit pas */
const cache = (x, y, z) => y >= 0 && y < 1672 && x >= 0 && x < 941 && carte.d[((y >> 1) * LW + (x >> 1)) * 4] / 255 > z + .06;
function pluieSurSurfaces(t, e) {
  if (!carte || e.pluie <= 0) return;
  c.lineCap = 'round';
  const tout = [carte.sol.concat(carte.eau), carte.objet], N = 620;
  for (let i = 0; i < N; i++) {
    if (i / N > e.pluie) continue;
    const surObjet = i % 6 === 0, liste = tout[surObjet ? 1 : 0];
    const periode = .95 + alea(i, 1) * .8, temps = t + alea(i, 2) * periode, tour = Math.floor(temps / periode), phase = temps - tour * periode;
    const pt = liste[Math.floor(alea(i, tour % 997 + 3) * liste.length)]; if (!pt) continue;
    let [X, Y, z] = pt; const mouille = !surObjet && (liste === tout[0]) && carte.d[((Y >> 1) * LW + (X >> 1)) * 4 + 2] > 128;
    const sec = mouille && e.pw < .5; if (sec && !pt[3]) continue;
    const chute = periode - .24, v = 900 + 1700 * z, reste = chute - phase;
    if (reste > 0) { /* la goutte tombe et s'arrête exactement sur sa surface */
      const y = Y - v * reste, l = 14 + 52 * z; if (y < -l) continue;
      const x = X + (Y - y) * .027;
      if (cache(Math.round(x), Math.round(y), z)) continue;
      c.strokeStyle = 'rgba(230,242,252,' + (.3 + .4 * z) + ')'; c.lineWidth = 1.1 + 2 * z;
      c.beginPath(); c.moveTo(x + l * .027, y - l); c.lineTo(x, y); c.stroke();
      continue;
    }
    const s = -reste / .24, k = .35 + 1.15 * z, a = 1 - s;
    if (mouille && !sec) { /* sur l'eau : un rond */
      c.strokeStyle = 'rgba(232,246,252,' + .8 * a + ')'; c.lineWidth = 1.8; c.beginPath(); c.ellipse(X, Y, (3 + 22 * s) * k, (1.2 + 7 * s) * k, 0, 0, 7); c.stroke();
    } else { /* sur la terre ou une feuille : trois petites gouttes claires qui sautent */
      c.fillStyle = 'rgba(255,255,255,' + .9 * a + ')';
      for (const q of [-1, .15, 1]) { c.beginPath(); c.arc(X + q * (2 + s * 11) * k, Y - Math.sin(s * 3.14) * (q === .15 ? 13 : 8) * k, 2.5 * k * (1 - s * .5), 0, 7); c.fill(); }
    }
  }
}
/* l'explication dure moins longtemps : on lit en français. Le paysage suit (temps affiché → temps des paliers) */
const cale = t => { const p = [[82, 82], [94, 97], [102, 112], [110, 127], [116, 134]]; if (t <= 82) return t; for (let i = 1; i < p.length; i++) if (t <= p[i][0]) return p[i - 1][1] + (t - p[i - 1][0]) / (p[i][0] - p[i - 1][0]) * (p[i][1] - p[i - 1][1]); return t + 18; };
const PASSAGE = [
  'Quant aux sens du hadith et à son but : c’est la comparaison de la guidée avec laquelle il ﷺ est venu à la pluie. Il veut dire que la terre est de trois sortes, et les gens aussi.',
  'La première sorte de terre profite de la pluie : elle revit après avoir été morte et fait pousser l’herbe ; les gens, les bêtes, les cultures et le reste en profitent.',
  'De même la première sorte de gens : la guidée et la science lui parviennent, il les mémorise, son cœur revit, il les met en pratique et les enseigne à d’autres ; il en profite et fait profiter.',
  'La deuxième sorte de terre ne profite pas elle-même, mais elle est utile : elle retient l’eau pour d’autres, et les gens et les bêtes en profitent.',
  'De même la deuxième sorte de gens : ils ont des cœurs qui retiennent, mais pas de compréhension pénétrante, ni une raison assez enracinée pour en tirer les sens et les règles, et ils ne s’appliquent pas beaucoup à obéir et à pratiquer. Ils retiennent la science jusqu’à ce que vienne un étudiant dans le besoin, assoiffé de ce qu’ils ont, capable d’en profiter et de faire profiter ; il la prend d’eux et en profite. Ceux-là ont été utiles par ce qui leur est parvenu.',
  'La troisième sorte de terre, ce sont les terres salées qui ne font rien pousser, et leurs semblables : elles ne profitent pas de l’eau et ne la retiennent pas pour d’autres.',
  'De même la troisième sorte de gens : ils n’ont ni cœurs qui retiennent ni compréhension attentive. Quand ils entendent la science, ils n’en profitent pas et ne la retiennent pas pour être utiles à d’autres. Et Allah sait mieux.'
];
const PLUIE = {
  img: () => [IMG.wet, IMG.dry, IMG.m1, IMG.m2, IMG.m3], fin: 116, haut: [.37, .78, .81], bas: [.66, .86, .86],
  etapes: [{ d: 0, html: titre('La pluie et la terre') + src('Un hadith · al-Bukhari, n° 79') },
    ...HADITH.map((h, i) => ({ d: D[i], html: fr(h[1] + (i === HADITH.length - 1 ? ' <span class="rapporte">Rapporté par al-Bukhari, n° 79.</span>' : '')) + ar(h[0]) + src('Hadith · al-Bukhari, n° 79') })),
    ...NAWAWI.map((n, i) => ({ d: [82, 94, 102][i], html: '<div class="qui">L’imam an-Nawawi explique</div>' + fr(n[1]) + ar(n[0]) + src(PREUVE + PLUS) })),
    { d: 110, html: src(HS) + '<button class="lien fort" data-tout>Lire le hadith et l’explication</button>' }],
  image(t0) {
    const t = cale(t0);
    const orage = doux(2, 9, t) * (1 - doux(78, 85, t));
    const pluie = doux(5, 11, t) * (1 - doux(77, 82, t));
    const pg = paliers(t, [[15, 23, 1], [39, 45, 0], [54.5, 60, 1], [68, 73, 0], [81, 86, 1], [112, 118, .12], [126, 131, 1]]);
    const pw = paliers(t, [[25, 34, 1], [39, 45, 0], [54.5, 60, 1], [68, 73, 0], [81, 86, 1], [112, 118, 0], [126, 131, 1]]);
    const spot = paliers(t, [[14, 16, .7], [38, 40, 0], [83, 85, .55], [111, 113, 0]]);
    const q = doux(24, 25.6, t) * (1 - doux(82, 83, t)) + doux(96, 98, t);
    return { pg, pw, spot, foc: [1 - q, q, 0], nuit: .8 * orage, terre: [.84, .85, .93], ciel: [.55, .61, .76], pluie,
      sons: { pluie: .5 * pluie, eau: .42 * pw, oiseaux: .6 * doux(127, 132, t) } };
  },
  dessus(t, e) {
    pluieSurSurfaces(t, e);
    if (cale(t) > 129) FLEURS.forEach((s, k) => { const q = doux(k * .1, k * .1 + 1.4, cale(t) - 129); if (q > 0) fleur(s[0], s[1], (8 + (s[1] - 1000) / 55) * q, k); });
  }
};

/* ---------- Leçon 2 : le chemin, jusqu'au masjid ---------- */
const LAMPES = [[172, 1530, .7], [810, 1520, .7], [308, 1425, .52], [788, 1415, .52], [338, 1335, .38], [660, 1335, .38], [316, 1265, .27], [582, 1265, .27]];
const CHEMIN = {
  img: () => [IMG.chemin, IMG.chemin, IMG.chemin_ciel, IMG.chemin_ciel, IMG.chemin_ciel], fin: 24, ciel: 1, haut: [.47, .74, .77], bas: [.66, .85, .82],
  etapes: [
    { d: 0, html: titre('Le chemin de la science') + src('Un hadith · Muslim, n° 2699') },
    { d: 2.5, html: fr('« Quiconque emprunte une voie à la recherche d’un savoir,') + ar('وَمَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا') },
    { d: 8.5, html: fr('Allah lui facilitera grâce à cela une voie vers le Paradis. »') + ar('سَهَّلَ اللهُ لَهُ بِهِ طَرِيقًا إِلَى الْجَنَّةِ') + src('Muslim, n° 2699 · traduction : hadeethenc.com') },
  ],
  image(t) {
    const nuit = paliers(t, [[0, .1, 1], [13, 19, .06]]);
    return { pg: 0, pw: 0, spot: 0, foc: [0, 0, 0], nuit, terre: [.50, .53, .82], ciel: [.22, .28, .55], pluie: 0,
      sons: { pluie: 0, eau: 0, oiseaux: .6 * doux(13, 17, t) } };
  },
  dessus(t, e) {
    const etoile = doux(.3, 1, e.nuit);
    etoiles.forEach(s => { if (s.y < 560 && !(s.x > 650 && s.x < 800 && s.y > 320)) { c.fillStyle = 'rgba(255,245,220,' + etoile * (.6 + .4 * Math.sin(t * .9 + s.p)) + ')'; c.beginPath(); c.arc(s.x, s.y, s.r, 0, 7); c.fill(); } });
    /* la porte et les fenêtres du masjid s'allument : c'est là qu'on va */
    const arrive = doux(8, 11, t) * (.4 + .6 * e.nuit);
    [[482, 1100, 150], [482, 1150, 70], [396, 866, 24], [440, 862, 24], [482, 862, 24], [524, 862, 24], [568, 866, 24], [722, 528, 30]].forEach(([x, y, r]) => halo(x, y, r * 1.5, arrive));
    for (let i = LAMPES.length - 1; i >= 0; i--) { const [x, y, k] = LAMPES[i], d = 3 + (i >> 1) * 1.3; lanterne(x, y, k, doux(d, d + .9, t)); }
  }
};

/* ---------- Leçon 3 : les trois sortes de mots ---------- */
const PORTES = [
  { nom: 'اِسْمٌ', fr: 'le nom', col: '#b0502f', q: [[737, 887], [844, 856], [844, 1390], [737, 1359]], gond: 1, d: 11,
    livre: 'فَالِاسْمُ يُعْرَفُ: بِالخَفْضِ، وَالتَّنْوِينِ. وَدُخُولِ الأَلِفِ وَاللَّامِ عَلَيْهِ.',
    livreFr: '« Le nom se reconnaît au khafḍ, au tanwîn et à l’arrivée de « al » devant lui. »',
    signes: [['الخَفْضُ', 'al-khafḍ', 'le son « i » à la fin', 'فِي البَيْتِ', 'fî l-bayt<mark>i</mark>, dans la maison'],
             ['التَّنْوِينُ', 'at-tanwîn', 'le son « n » ajouté à la fin', 'كِتَابٌ', 'kitâbu<mark>n</mark>, un livre'],
             ['أَلْ', 'al', '« le, la » collé devant', 'البَيْتُ', '<mark>al</mark>-baytu, la maison']] },
  { nom: 'فِعْلٌ', fr: 'le verbe', col: '#2f6b4f', q: [[101, 872], [181, 897], [181, 1359], [101, 1405]], gond: 0, d: 27,
    livre: 'وَالفِعْلُ يُعْرَفُ: بِقَدْ، وَالسِّينِ، وَسَوْفَ، وَتَاءِ التَّأْنِيثِ السَّاكِنَةِ.',
    livreFr: '« Le verbe se reconnaît à qad, au sîn, à sawfa et au tâʾ du féminin sans voyelle. »',
    signes: [['قَدْ', 'qad', '« déjà », devant une action passée', 'قَدْ كَتَبَ', '<mark>qad</mark> kataba, il a déjà écrit'],
             ['السِّينُ', 'as-sîn', 'un « s » collé devant : « va »', 'سَيَكْتُبُ', '<mark>sa</mark>yaktubu, il va écrire'],
             ['سَوْفَ', 'sawfa', '« va », plus tard', 'سَوْفَ يَكْتُبُ', '<mark>sawfa</mark> yaktubu, il écrira'],
             ['تَاءُ التَّأْنِيثِ', 'tâʾ', 'un « t » à la fin : « elle »', 'كَتَبَتْ', 'kataba<mark>t</mark>, elle a écrit']] },
  { nom: 'حَرْفٌ', fr: 'la particule', col: '#33629c', q: [[395, 894], [447, 905], [447, 1050], [395, 1050]], gond: 0, d: 48,
    livre: 'وَالحَرْفُ: مَا لَا يَصْلُحُ مَعَهُ دَلِيلُ الِاسْمِ، وَلَا دَلِيلُ الفِعْلِ.',
    livreFr: '« La particule : ce qui ne peut recevoir ni le signe du nom ni le signe du verbe. »',
    signes: [['هَلْ', 'hal', '« est-ce que ? »', 'هَلْ كَتَبَ؟', '<mark>hal</mark> kataba ? est-ce qu’il a écrit ?'],
             ['فِي', 'fî', '« dans »', 'فِي البَيْتِ', '<mark>fî</mark> l-bayti, dans la maison'],
             ['لَمْ', 'lam', '« ne… pas », au passé', 'لَمْ يَكْتُبْ', '<mark>lam</mark> yaktub, il n’a pas écrit']] }
];
const QUIZ = 68;
const CARTES0 = [['التَّنْوِينُ', 0], ['سَوْفَ', 1], ['هَلْ', 2], ['الخَفْضُ', 0], ['قَدْ', 1], ['لَمْ', 2], ['أَلْ', 0], ['السِّينُ', 1], ['تَاءُ التَّأْنِيثِ', 1]];
const signeDe = ar => PORTES.flatMap(p => p.signes).find(s => s[0] === ar);
let cartes = [], essai = null, reussies = 0, finJeu = 0, rangees = [0, 0, 0], vol = 0;
const ORDRE = () => [PORTES[0], PORTES[2], PORTES[1]];
const mot = p => '<span class="mot" style="--c:' + p.col + '"><b>' + p.nom + '</b><i>=</i><span>' + p.fr + '</span></span>';
const tete = p => '<div>' + mot(p) + '</div>';
const signes = p => '<div class="lignes">' + p.signes.map(s => '<div class="signe" style="--c:' + p.col + '"><div class="motar" lang="ar">' + s[0] + '</div><div class="sens"><b>' + s[1] + ' : ' + s[2] + '</b><small><span lang="ar">' + s[3] + '</span> ' + s[4] + '</small></div></div>').join('') + '</div>';
const fiche = () => '<div class="fiche">' + ORDRE().map(p => '<div class="col" style="--c:' + p.col + '"><b>' + p.nom + '</b>' + p.signes.map(s => '<span>' + s[0] + '</span>').join('') + '<small>' + p.fr + '</small></div>').join('') + '</div>';
const MOTS = {
  img: () => [IMG.portes, IMG.portes, IMG.portes_ciel, IMG.portes_ciel, IMG.portes_ciel], fin: QUIZ, ciel: 1, haut: [.34, .70, .79], bas: [.55, .82, .84],
  etapes: [
    { d: 0, html: titre('Trois sortes de mots') + src('al-Ajurrumiyya, d’Ibn Ajurrum') },
    { d: 4, html: fr('Il y a trois sortes de mots :') + '<div class="trois">' + PORTES.map(mot).join('') + '</div>' + ar('وَأَقْسَامُهُ ثَلَاثَةٌ: اسْمٌ، وَفِعْلٌ، وَحَرْفٌ جَاءَ لِمَعْنًى.') },
    ...PORTES.map((p, i) => ({ d: p.d, porte: i, html: tete(p) + signes(p) + src(i === 2 ? 'Aucun signe du nom ni du verbe · al-Ajurrumiyya' : 'Les signes : al-Ajurrumiyya · exemples et français : Claude') })),
    { d: QUIZ, html: '' }
  ],
  image(t) {
    return { pg: 0, pw: 0, spot: 0, foc: [0, 0, 0], nuit: .3 * doux(3, 9, t), terre: [.66, .62, .80], ciel: [.55, .55, .78], pluie: 0,
      sons: { pluie: 0, eau: 0, oiseaux: .22 } };
  },
  dessus(t, e) {
    const jeu = t >= QUIZ;
    const etat = PORTES.map((p, i) => {
      let a = doux(p.d, p.d + 1.8, t);
      if (jeu) { const total = paquet.filter(k => k[1] === i).length, n = performance.now(), plein = rangees[i] === total,
          vise = total && (plein || n - appel[i] < 1900 || n - arrive[i] < 900) ? 1 : rangees[i] ? .18 + .45 * rangees[i] / total : 0;
        ouv[i] += (vise - ouv[i]) * .11; if (Math.abs(vise - ouv[i]) < .02) ouv[i] = vise; a = ouv[i];
        if (n - arrive[i] < 900) halo((p.q[0][0] + p.q[1][0]) / 2, (p.q[0][1] + p.q[2][1]) / 2, i === 2 ? 230 : 330, .8 * (1 - (n - arrive[i]) / 900)); }
      return [Math.round(a * 40) / 40, !jeu && !window.sansEnseignes && t >= p.d ? Math.round(doux(p.d, p.d + 1.2, t) * 20) / 20 : 0];
    });
    const cle = etat.join('|') + (jeu ? window.nbLanternes : '');
    if (cle !== cleD && PORTES[0].masque) { cleD = cle; dc.clearRect(0, 0, 941, 1672);
      PORTES.forEach((p, i) => { if (p.peinte) dc.drawImage(p.peinte, ...p.boite); if (etat[i][0] > 0) ouvrePorte(p, etat[i][0], dc); });
      PORTES.forEach((p, i) => { if (etat[i][1]) enseigne(p, i, etat[i][1], dc); });
      if (jeu && window.nbLanternes) dc.drawImage(window.lanternes, 0, 0); }
    /* les pétales de l'image elle-même, qui tombent en se retournant doucement */
    petales.forEach((o, i) => {
      const q = (t / (o.d * 1.3) + o.k) % 1, x = o.x + Math.sin(q * 7 + o.k * 7) * 55, y = 120 + q * 1500, s = 1 + (o.r - 9) / 16;
      if (!jeu && t >= 11 && y > 660 && y < 890 && (x < 300 || x > 660 || Math.abs(x - 421) < 120)) return;
      c.save(); c.globalAlpha = Math.min(1, q * 8, (1 - q) * 5); c.translate(x, y); c.rotate(Math.sin(q * 6 + o.k * 9) * 1.1); c.scale(s * (.35 + .65 * Math.abs(Math.cos(q * 8 + o.k * 5))), s);
      c.drawImage(DESSINS[i % 3 ? 1 : 0], -18, -14); c.restore();
    });
    if (jeu) feu();
  }
};
function petale(i, c) {
  c.fillStyle = i % 3 ? '#f48ea0' : '#f9aab6';
  c.beginPath(); c.moveTo(-15, 1); c.bezierCurveTo(-7, -11, 8, -13, 15, -5); c.quadraticCurveTo(10, -1, 15, 3); c.bezierCurveTo(8, 11, -6, 10, -15, 1); c.fill();
  c.fillStyle = '#fcc3cb'; c.beginPath(); c.moveTo(-15, 1); c.bezierCurveTo(-6, -5, 4, -6, 11, -3); c.bezierCurveTo(3, 1, -6, 3, -15, 1); c.fill();
}
function trace(q, g = c) { g.beginPath(); q.forEach(([x, y], k) => k ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); }
const toile = (w, h) => { const k = document.createElement('canvas'); k.width = w; k.height = h; return k; };
const DESSINS = [0, 1].map(i => { const k = toile(36, 28), g = k.getContext('2d'); g.translate(18, 14); petale(i, g); return k; });
const tampon = toile(941, 1672);
/* une fois par image : la forme de chaque porte sans les plantes, et la porte repeinte dans sa couleur */
function preparePortes(img) {
  const k = toile(941, 1672), g = k.getContext('2d'); g.drawImage(img, 0, 0, 941, 1672);
  PORTES.forEach((p, i) => { p.dedans = new Image(); p.dedans.src = IMG.dedans[i]; });
  for (const p of PORTES) {
    const xs = p.q.map(a => a[0]), ys = p.q.map(a => a[1]), x = Math.min(...xs) - 8, y = Math.min(...ys) - 8, w = Math.max(...xs) - x + 8, h = Math.max(...ys) - y + 8;
    const f = toile(w, h).getContext('2d'); f.translate(-x, -y); trace(p.q, f); f.fill(); f.lineWidth = 5; f.stroke();
    const forme = f.getImageData(0, 0, w, h).data, src = g.getImageData(x, y, w, h).data;
    const masque = f.createImageData(w, h), peinte = f.createImageData(w, h);
    const col = [1, 3, 5].map(i => parseInt(p.col.slice(i, i + 2), 16));
    for (let i = 0; i < src.length; i += 4) {
      const r = src[i], v = src[i + 1], b = src[i + 2];
      const plante = (v > r + 4 && v > b - 4) || (r > 170 && r - v > 45 && b > 90) || (v - b > 35 && r - v < 30);
      if (forme[i + 3] < 128 || plante) continue;
      masque.data[i + 3] = 255;
      if (b > r + 14 && r < 130) { const l = (r * .3 + v * .59 + b * .11) / 95; for (let j = 0; j < 3; j++) peinte.data[i + j] = Math.min(255, col[j] * l); peinte.data[i + 3] = 255; }
    }
    p.boite = [x, y]; p.masque = toile(w, h); p.masque.getContext('2d').putImageData(masque, 0, 0); p.peinte = toile(w, h); p.peinte.getContext('2d').putImageData(peinte, 0, 0);
  }
}
/* la porte pivote pour de vrai : la lumière dedans, le battant qui suit la perspective, la lueur sur les marches */
function ouvrePorte(p, a, g) {
  const [hg, hd, bd, bg] = p.q, larg = hd[0] - hg[0], cx = (hg[0] + hd[0]) / 2, haut = bd[1] - hd[1];
  const o = tampon.getContext('2d'); const zx = Math.max(0, Math.round(hg[0] - 40)), zy = Math.max(0, Math.round(Math.min(hg[1], hd[1]) - 60)), zw = Math.round(larg + 80), zh = Math.round(Math.max(bg[1], bd[1]) - zy + 60);
  o.clearRect(zx, zy, zw, zh); o.save();
  const ouvert = doux(0, 1, a), reste = 1 - .82 * ouvert, bord = ouvert * larg * .3;
  const H = p.gond ? hd : hg, B = p.gond ? bd : bg, H2 = p.gond ? hg : hd, B2 = p.gond ? bg : bd;
  const X = H[0] + (H2[0] - H[0]) * reste, yh = H[1] + (H2[1] - H[1]) * reste + bord * .5, yb = B[1] + (B2[1] - B[1]) * reste - bord * .35;
  /* la pièce derrière, centrée dans l'ouverture visible */
  const j = H2[0], bord0 = H[0] + (H2[0] - H[0]) * .2, vu = Math.abs(j - bord0), milieu = (j + bord0) / 2, lw = vu * 448 / 318;
  const y0 = Math.min(hg[1], hd[1]) - 6, y1 = Math.max(bg[1], bd[1]) + 4;
  o.fillStyle = '#f6d9a8'; o.fillRect(hg[0] - 8, y0, larg + 16, y1 - y0);
  if (p.dedans && p.dedans.complete) o.drawImage(p.dedans, milieu - lw / 2, y0, lw, y1 - y0);
  const om = o.createLinearGradient(j, 0, j + (H[0] > j ? 1 : -1) * larg * .16, 0);
  om.addColorStop(0, 'rgba(120,70,60,.35)'); om.addColorStop(1, 'rgba(120,70,60,0)'); o.fillStyle = om; o.fillRect(hg[0] - 8, y0, larg + 16, y1 - y0);
  trace([H, [X, yh], [X, yb], B], o); o.fillStyle = p.col; o.fill();
  o.strokeStyle = 'rgba(30,15,30,.35)'; o.lineWidth = Math.max(1.5, larg * .03);
  for (const f of [.3, .55, .8]) { o.beginPath(); o.moveTo(H[0] + (X - H[0]) * f, H[1] + (yh - H[1]) * f); o.lineTo(H[0] + (X - H[0]) * f, B[1] + (yb - B[1]) * f); o.stroke(); }
  o.fillStyle = '#ffe2a8'; o.beginPath(); o.ellipse(H[0] + (X - H[0]) * .72, (yh + yb) / 2, Math.max(2, larg * .1 * reste), Math.max(3, larg * .1), 0, 0, 7); o.fill();
  o.strokeStyle = '#ffe9bd'; o.lineWidth = 4; o.beginPath(); o.moveTo(X, yh); o.lineTo(X, yb); o.stroke();
  o.globalCompositeOperation = 'destination-in'; o.drawImage(p.masque, ...p.boite);
  o.restore(); g.drawImage(tampon, zx, zy, zw, zh, zx, zy, zw, zh);
  /* la lumière s'étale au sol */
  const vers = p.gond ? -1 : p.q === PORTES[2].q ? 0 : 1, loin = haut;
  const s = g.createLinearGradient(cx, bg[1] - 10, cx + vers * loin * .3, bg[1] + loin * .3);
  s.addColorStop(0, 'rgba(255,200,110,' + .5 * ouvert + ')'); s.addColorStop(1, 'rgba(255,190,100,0)');
  g.save(); g.globalCompositeOperation = 'lighter'; g.fillStyle = s;
  trace([bg, bd, [bd[0] + vers * loin * .45 + (vers ? 0 : larg * .7), bd[1] + loin * .3], [bg[0] + vers * loin * .15 - (vers ? 0 : larg * .7), bg[1] + loin * .3]], g); g.fill(); g.restore();
  halo(cx, bg[1] - haut * .5, haut * .55, .1 * ouvert, g);
}
function enseigne(p, i, a, c) {
  const petit = i === 2, x = [776, 160, 421][i], y = petit ? 826 : 782, w = petit ? 184 : 204, h = petit ? 136 : 170;
  c.save(); c.globalAlpha = a; c.translate(x, y - (1 - a) * 20);
  c.fillStyle = 'rgba(80,45,80,.3)'; c.beginPath(); c.roundRect(-w / 2 + 5, -h / 2 + 7, w, h, 26); c.fill();
  c.fillStyle = p.col; c.beginPath(); c.roundRect(-w / 2, -h / 2, w, h, 26); c.fill();
  c.strokeStyle = '#ffe2a8'; c.lineWidth = 4; c.beginPath(); c.roundRect(-w / 2 + 7, -h / 2 + 7, w - 14, h - 14, 20); c.stroke();
  c.textAlign = 'center'; c.textBaseline = 'middle';
  c.fillStyle = '#fff4d8'; c.direction = 'rtl'; c.font = '700 ' + (petit ? 50 : 66) + 'px Ar'; c.fillText(p.nom, 0, petit ? -14 : -18);
  c.fillStyle = '#fff'; c.direction = 'ltr'; c.font = '800 ' + (petit ? 25 : 29) + 'px UI'; c.fillText(p.fr, 0, petit ? 42 : 54);
  c.restore();
}

/* ---------- le moteur ---------- */
const LECONS = { pluie: PLUIE, chemin: CHEMIN, portes: MOTS };
const gl = G.getContext('webgl', { preserveDrawingBuffer: true });
const VS = 'attribute vec2 p;varying vec2 u;void main(){u=vec2(p.x*.5+.5,.5-p.y*.5);gl_Position=vec4(p,0,1);}';
const FS = `precision mediump float;varying vec2 u;uniform sampler2D wet,dry,m1,m2,m3,nuage;
uniform float pg,pw,nuit,t,spot,seul;uniform vec3 foc,terre,ceil_,haut,bas;
void main(){
 vec3 a=texture2D(wet,u).rgb,b=texture2D(dry,u).rgb,A=texture2D(m1,u).rgb,B=texture2D(m2,u).rgb;
 A.rg*=1.-seul; B*=1.-seul;
 float g=A.r*smoothstep(B.r-.07,B.r+.07,pg*1.14-.07), w=A.g*smoothstep(B.g-.05,B.g+.05,pw*1.12-.06), ciel=A.b;
 vec3 c=mix(b,a,max(g,w));
 vec3 fond=mix(haut,bas,smoothstep(.05,.6,u.y));
 vec4 n=texture2D(nuage,vec2(u.x*.919+t*.006,u.y*.8164));
 fond=mix(fond,n.rgb,n.a);
 c=mix(c,fond,ciel);
 c+=vec3(.09,.15,.18)*(A.g*exp(-pow((B.g-(pw*1.12-.06))*16.,2.))*step(.001,pw)*step(pw,.999));
 float l=sin(u.y*230.+sin(u.x*23.+t*.5)*3.+t*.9)*sin(u.x*31.-u.y*57.+t*.6); c+=w*smoothstep(.80,1.,l)*.10;
 c=mix(c,c*mix(terre,ceil_,ciel),nuit);
 float cible=clamp(foc.x*texture2D(m3,u).r*(1.-seul)+foc.y*A.g,0.,1.);
 float gris=dot(c,vec3(.3,.59,.11));
 c=mix(c,mix(c,vec3(gris),.5)*.74,spot*(1.-cible)*(1.-ciel*.8));
 gl_FragColor=vec4(c,1.);
}`;
function shader(type, source) { const s = gl.createShader(type); gl.shaderSource(s, source); gl.compileShader(s); if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(s)); return s; }
const pr = gl.createProgram(); gl.attachShader(pr, shader(gl.VERTEX_SHADER, VS)); gl.attachShader(pr, shader(gl.FRAGMENT_SHADER, FS)); gl.linkProgram(pr); gl.useProgram(pr);
gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW);
gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
const U = n => gl.getUniformLocation(pr, n);
const u = {}; ['pg', 'pw', 'nuit', 't', 'spot', 'seul', 'foc', 'terre', 'ceil_', 'haut', 'bas'].forEach(n => u[n] = U(n));
['wet', 'dry', 'm1', 'm2', 'm3', 'nuage'].forEach((n, i) => gl.uniform1i(U(n), i));
function texture(unite, format, source, mode) {
  gl.activeTexture(gl.TEXTURE0 + unite); const x = gl.createTexture(); gl.bindTexture(gl.TEXTURE_2D, x);
  gl.texImage2D(gl.TEXTURE_2D, 0, format, format, gl.UNSIGNED_BYTE, source);
  for (const [p, v] of [[gl.TEXTURE_MIN_FILTER, gl.LINEAR], [gl.TEXTURE_MAG_FILTER, gl.LINEAR], [gl.TEXTURE_WRAP_S, mode], [gl.TEXTURE_WRAP_T, mode]]) gl.texParameteri(gl.TEXTURE_2D, p, v);
  return x;
}
/* les nuages : dessinés une seule fois, en texture qui se répète */
const texNuage = texture(5, gl.RGBA, dessineNuages(), gl.REPEAT);
const image = source => new Promise((ok, non) => { const i = new Image(); i.onload = () => ok(i); i.onerror = non; i.src = source; });
const textures = {};
async function charge(nom) {
  if (!textures[nom]) textures[nom] = Promise.all(LECONS[nom].img().map(image)).then(ims => ({ ims, tex: ims.map((im, i) => texture(i, gl.RGB, im, gl.CLAMP_TO_EDGE)) }));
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
  dc.clearRect(0, 0, 941, 1672); cleD = cleG = ''; fil = null; L = LECONS[nom]; T = 0; courant = -1; arret = false; essai = null; reussies = 0; finJeu = 0; revue = false; niveau = 1; paquet = CARTES0; cartes = paquet.slice(); premier = 0; serie = 0; ratees = new Set(); ouv = [0, 0, 0]; eclats = []; bravo = null; $('#bande').classList.remove('envol'); rangees = [0, 0, 0]; vol++; document.querySelectorAll('.vole').forEach(v => v.remove());
  x.tex.forEach((t, i) => { gl.activeTexture(gl.TEXTURE0 + i); gl.bindTexture(gl.TEXTURE_2D, t); });
  gl.activeTexture(gl.TEXTURE5); gl.bindTexture(gl.TEXTURE_2D, texNuage);
  $('#bande').textContent = ''; $('#tout').style.display = 'none';
  divs = L.etapes.map(e => { const d = document.createElement('div'); d.className = 'txt'; d.innerHTML = e.html; $('#bande').appendChild(d); return d; });
  if (L === MOTS) carteSuivante();
  document.querySelectorAll('[data-l]').forEach(b => b.classList.toggle('on', b.dataset.l === nom));
  if (nom === 'portes' && !PORTES[0].masque) preparePortes(x.ims[0]);
  if (nom === 'pluie' && !carte) await image(IMG.surf).then(lisCarte);
  if (nom !== nomL) return;
  pret = true;
}
const FLEUR = cote => '<svg class="fleur ' + cote + '" viewBox="0 0 70 60" aria-hidden="true"><g fill="#5f8f55"><ellipse cx="16" cy="38" rx="14" ry="6" transform="rotate(35 16 38)"/><ellipse cx="48" cy="16" rx="15" ry="6" transform="rotate(-18 48 16)"/><ellipse cx="34" cy="44" rx="10" ry="5" transform="rotate(70 34 44)"/></g>' +
  [[24, 20, 1], [46, 34, .72], [10, 48, .5]].map(([x, y, k]) => '<g transform="translate(' + x + ' ' + y + ') scale(' + k + ')"><g fill="#f48ea0">' + [0, 72, 144, 216, 288].map(a => '<ellipse cy="-10" rx="7.5" ry="10" transform="rotate(' + a + ')"/>').join('') + '</g><circle r="5" fill="#ffe08a"/></g>').join('') + '</svg>';
/* niveau 2 : reconnaître de vrais mots. Des exemples de grammaire de Claude (aucun texte religieux). */
const MOTS2 = [['مَسْجِدٌ', 'masjidun', 'un masjid', 'Le « n » à la fin : le tanwîn.', 0], ['سَيَذْهَبُ', 'sayadhhabu', 'il va partir', 'Le « s » collé devant : le sîn.', 1],
  ['مِنْ', 'min', '« de, depuis »', 'Ni signe du nom, ni signe du verbe.', 2], ['الكِتَابُ', 'al-kitâbu', 'le livre', '« al » collé devant.', 0],
  ['ذَهَبَتْ', 'dhahabat', 'elle est partie', 'Le « t » de la fin : « elle ».', 1], ['ثُمَّ', 'thumma', '« puis »', 'Ni signe du nom, ni signe du verbe.', 2],
  ['قَلَمٌ', 'qalamun', 'un calame', 'Le « n » à la fin : le tanwîn.', 0], ['فَهِمَتْ', 'fahimat', 'elle a compris', 'Le « t » de la fin : « elle ».', 1], ['إِلَى', 'ilâ', '« vers »', 'Ni signe du nom, ni signe du verbe.', 2]];
let revue = false, niveau = 1, paquet = CARTES0, premier = 0, serie = 0, ratees = new Set(), ouv = [0, 0, 0], arrive = [-1e9, -1e9, -1e9], appel = [-1e9, -1e9, -1e9], eclats = [], bravo = null;
const fiche2 = () => '<div class="fiche">' + ORDRE().map(p => '<div class="col" style="--c:' + p.col + '"><b>' + p.nom + '</b>' + MOTS2.filter(m => m[4] === PORTES.indexOf(p)).map(m => '<span>' + m[0] + '</span>').join('') + '<small>' + p.fr + '</small></div>').join('') + '</div>';
let infos = ar => { if (niveau === 1) { const s = signeDe(ar); return { titre: s[1] + ' : ' + s[2], ex: '<span lang="ar">' + s[3] + '</span> ' + s[4], q: 'C’est un signe de quoi ?' }; }
  const m = MOTS2.find(m => m[0] === ar); return { titre: m[1] + ' : ' + m[2], ex: '', q: 'Quelle sorte de mot ?', indice: m[3] }; };
const voixArabe = () => window.speechSynthesis && speechSynthesis.getVoices().find(v => v.lang.startsWith('ar'));
const ecoute = ar => voixArabe() ? '<button class="ecoute" data-ecoute="' + ar + '" aria-label="Écouter le mot"><svg viewBox="0 0 24 24" width="15" height="15"><path d="M4 9v6h4l5 4V5L8 9H4z" fill="currentColor"/><path d="M16 8.5a5 5 0 010 7M18.5 6a8.5 8.5 0 010 12" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"/></svg> Écouter</button>' : '';
function dit(ar) { const v = voixArabe(); if (!v) return; const u2 = new SpeechSynthesisUtterance(ar); u2.voice = v; u2.lang = v.lang; u2.rate = .75; speechSynthesis.cancel(); speechSynthesis.speak(u2); }
function semaine() {
  const jour = d => d.toLocaleDateString('fr-CA'), avant2 = k => { const d = new Date(); d.setDate(d.getDate() - k); return d; };
  let faits = []; try { faits = JSON.parse(localStorage.getItem('durus-jours')) || []; } catch (x) {}
  if (!faits.includes(jour(new Date()))) { faits = faits.concat(jour(new Date())).slice(-400); try { localStorage.setItem('durus-jours', JSON.stringify(faits)); } catch (x) {} }
  let suite = 0; while (faits.includes(jour(avant2(suite)))) suite++;
  return '<div class="jours">' + [6, 5, 4, 3, 2, 1, 0].map(k => '<i' + (faits.includes(jour(avant2(k))) ? ' class="on"' : '') + '>' + 'DLMMJVS'[avant2(k).getDay()] + '</i>').join('') + '</div>' +
    '<div class="demain">' + suite + (suite > 1 ? ' jours de suite' : 'er jour') + ' · à demain, in chāʾ Allāh</div>';
}
function resultat() {
  const n = paquet.length, cle = 'durus-record-' + niveau;
  let rec = 0; try { rec = +localStorage.getItem(cle) || 0; if (!revue && premier > rec) localStorage.setItem(cle, premier); } catch (x) {}
  return '<div class="entete"><div class="bilan"><svg viewBox="0 0 80 80" width="74" height="74"><circle cx="40" cy="40" r="35" class="fond"/><circle cx="40" cy="40" r="35" class="part" style="--reste:' + (220 * (1 - premier / n)) + '"/></svg><b>' + premier + '<small>/' + n + '</small></b></div>' +
    '<div class="score">' + (premier === n ? 'Tout juste du premier coup' : 'justes du premier coup') + (revue ? '' : rec && premier > rec ? '<br>ton meilleur résultat' : rec > premier ? '<br>ton meilleur : ' + rec : '') + '</div></div>' + semaine();
}
function finale() {
  const b = (ratees.size ? '<button class="lien fort" data-revoir>Revoir ' + (ratees.size > 1 ? 'les ' + ratees.size + ' cartes manquées' : 'la carte manquée') + '</button>' : '') +
    (niveau === 1 ? '<button class="lien' + (ratees.size ? '' : ' fort') + '" data-niveau="2">Continuer avec de vrais mots</button><button class="lien" data-niveau="1">Recommencer</button>'
      : '<button class="lien' + (ratees.size ? '' : ' fort') + '" data-niveau="2">Recommencer</button><button class="lien" data-niveau="1">Revenir aux signes</button>');
  return resultat() + (niveau === 1 ? fiche() : fiche2()) + '<div class="suite">' + b + '</div>' +
    src(niveau === 1 ? 'al-Ajurrumiyya · exemples : Mutammimat al-Ajurrumiyya' : 'Les signes : al-Ajurrumiyya · les mots : exemples de Claude');
}
function niveauNeuf(n) {
  revue = false; niveau = n; paquet = n === 1 ? CARTES0 : MOTS2.map(m => [m[0], m[4]]);
  cartes = paquet.slice(); essai = null; reussies = 0; premier = 0; serie = 0; ratees = new Set(); rangees = [0, 0, 0]; eclats = []; bravo = null; vol++;
  document.querySelectorAll('.vole').forEach(v => v.remove()); fil = null; $('#bande').classList.remove('envol');
  carteSuivante();
}
/* comme dans Anki : on reprend seulement ce qui a manqué */
function revoir() {
  const p2 = paquet.filter(k => ratees.has(k[0])), nv = niveau;
  niveauNeuf(nv); revue = true; paquet = p2; cartes = paquet.slice(); carteSuivante();
}
const MARQUE = { 'مَسْجِدٌ': 'مَسْجِ<mark>دٌ</mark>', 'سَيَذْهَبُ': '<mark>سَ</mark>يَذْهَبُ', 'الكِتَابُ': '<mark>ال</mark>كِتَابُ', 'ذَهَبَتْ': 'ذَهَبَ<mark>تْ</mark>', 'قَلَمٌ': 'قَلَ<mark>مٌ</mark>', 'فَهِمَتْ': 'فَهِمَ<mark>تْ</mark>' };
const CHOIX = () => '<div class="choix">' + ORDRE().map(p => '<button class="bouton-porte" data-porte="' + PORTES.indexOf(p) + '" style="--c:' + p.col + '"><b>' + p.nom + '</b><span>' + p.fr + '</span><em>' + points(PORTES.indexOf(p)) + '</em></button>').join('') + '</div>';
function carteSuivante() {
  const d = divs[divs.length - 1];
  const n = '<div class="src">' + (revue ? 'À revoir · ' : niveau === 2 ? 'De vrais mots · ' : '') + 'Carte ' + Math.min(reussies + 1, paquet.length) + ' / ' + paquet.length + '</div>';
  if (!cartes.length) d.innerHTML = finale();
  else if (!essai) { const s = infos(cartes[0][0]); d.innerHTML = n + '<div class="question"><div class="carte" lang="ar">' + cartes[0][0] + '</div><div class="lu">' + s.titre + '</div>' + (s.ex ? '<div class="ex">' + s.ex + '</div>' : '') + ecoute(cartes[0][0]) + '</div>' + fr(s.q) + CHOIX() + '<button class="lien" data-sais>Je ne sais pas</button>'; }
  else { /* la réponse : une porte peinte comme celles de l'image, qui reste jusqu'à ce qu'on touche */
    const vrai = PORTES[cartes[0][1]], sorte = essai.bon ? 'juste' : essai.choisi ? 'faux' : 'voici', s = infos(cartes[0][0]);
    d.innerHTML = '<div class="reponse ' + sorte + '" style="--c:' + vrai.col + '">' + '<div class="dedans"><div class="rond">' + (essai.bon ? '✓' : essai.choisi ? '✕' : '…') + '</div>' +
      '<div class="verdict">' + (essai.bon ? 'Juste' : essai.choisi ? 'Ce n’est pas ' + essai.choisi : 'La réponse') + '</div>' +
      '<div class="carte" lang="ar">' + (MARQUE[cartes[0][0]] || cartes[0][0]) + '</div><div class="est">' + s.titre + '</div>' + mot(vrai) + (s.indice ? '<div class="regle indice">' + s.indice + '</div>' : '') +
      (essai.bon || niveau === 2 ? '' : '<div class="regle">' + vrai.livreFr + '</div><div class="ar" lang="ar">' + vrai.livre + '</div>' + src('al-Ajurrumiyya, d’Ibn Ajurrum · français : Claude')) + '</div></div>' +
      '<button class="lien fort" data-compris>' + (essai.bon ? 'Continuer' : 'J’ai compris') + '</button>';
  }
}
function avance() {
  if (!essai) return;
  const c0 = cartes.shift(), bon = essai.bon;
  if (bon) { reussies++; serie++; if (!ratees.has(c0[0])) premier++; } else { serie = 0; ratees.add(c0[0]); cartes.push(c0); }
  const a = document.querySelector('.reponse .carte'), de = a && a.getBoundingClientRect();
  essai = null;
  if (!bon) return carteSuivante();
  /* le texte s'efface pour qu'on voie la vraie porte s'ouvrir et recevoir la carte */
  $('#bande').classList.add('envol'); carteSuivante(); envole(c0, de);
}
/* l'inverse de point() : un endroit de l'image, sur l'écran */
function ecran(x, y) {
  const r = P.getBoundingClientRect(), s = Math.max(r.width / 941, r.height / 1672);
  return [r.left + (r.width - 941 * s) * .5 + x * s, r.top + (r.height - 1672 * s) * .8 + y * s];
}
function envole([nom, j], a) {
  const ce = vol, porte = PORTES[j], q = porte.q, mx = (q[0][0] + q[1][0]) / 2, my = (q[0][1] + q[2][1]) / 2 + (j === 2 ? 0 : -20);
  const finir = () => { if (ce !== vol) return; setTimeout(() => { if (ce === vol) $('#bande').classList.remove('envol'); }, 900); };
  if (!a) { rangees[j]++; finir(); return; }
  const [x, y] = ecran(mx, my), v = document.createElement('div'), x0 = a.left + a.width / 2, y0 = a.top + a.height / 2;
  v.className = 'vole'; v.lang = 'ar'; v.textContent = nom; v.style.setProperty('--c', porte.col); v.style.left = x0 + 'px'; v.style.top = y0 + 'px';
  document.body.appendChild(v); appel[j] = performance.now(); son('part');
  const dx = x - x0, dy = y - y0, haut = Math.min(0, dy) - 60, chemin = u2 => [2 * u2 * (1 - u2) * dx * .25 + u2 * u2 * dx, 2 * u2 * (1 - u2) * haut + u2 * u2 * dy];
  const pas = []; for (let k = 0; k <= 30; k++) { const t2 = k / 30, u2 = douce(t2), [px, py] = chemin(u2);
    pas.push({ transform: 'translate(-50%,-50%) translate3d(' + px + 'px,' + py + 'px,0) scale(' + (1 - u2 * u2 * .68) + ')', opacity: t2 > .9 ? (1 - t2) / .1 : 1 }); }
  const an = v.animate(pas, { duration: 1250, easing: 'linear', fill: 'forwards' });
  fil = { n: performance.now(), pos: u2 => { const [px, py] = chemin(u2); return point({ clientX: x0 + px, clientY: y0 + py }); } };
  an.onfinish = () => {
    v.remove(); if (ce !== vol) return;
    rangees[j]++; const n = performance.now(); arrive[j] = n;
    const plein = rangees[j] === paquet.filter(k => k[1] === j).length, tout = !cartes.length;
    /* une lumière qui s'ouvre : un cercle fin et quelques poussières d'or qui montent, lentement */
    const lueur = (gx, gy, combien) => { eclats.push({ x: gx, y: gy, n, onde: true }); for (let k = 0; k < combien; k++) eclats.push({ x: gx + (Math.random() - .5) * 150, y: gy + (Math.random() - .3) * 220, vx: (Math.random() - .5) * .5, vy: -.8 - Math.random() * 1.6, n: n + Math.random() * 300, r: 2 + Math.random() * 3.5 }); };
    lueur(mx, my, plein ? 34 : 16);
    if (tout) PORTES.forEach(p2 => lueur((p2.q[0][0] + p2.q[1][0]) / 2, (p2.q[0][1] + p2.q[2][1]) / 2, 30));
    bravo = { x: Math.max(270, Math.min(671, mx)), y: porte.q[0][1] - (j === 2 ? 90 : 150), n, texte: tout ? 'Tout est à sa place' : plein ? 'Porte complète' : serie >= 3 ? serie + ' de suite' : serie === 2 ? 'Très juste' : 'Juste' };
    son(tout ? 'tout' : plein ? 'porte' : 'range'); if (navigator.vibrate) navigator.vibrate(plein ? [18, 70, 30] : 18);
    finir();
  };
}
/* un son posé : des notes graves et douces, comme un bol qu'on effleure */
function son(quoi) {
  try {
    if (!ac) prepareSon(); ac.resume();
    if (quoi === 'part') return;
    const t0 = ac.currentTime, gamme = [293.66, 329.63, 392, 440, 523.25, 587.33], b = Math.min(serie - 1, 3);
    const notes = quoi === 'range' ? [[gamme[Math.max(0, b)], 0, .13], [gamme[Math.max(0, b) + 2], .16, .08]]
      : quoi === 'porte' ? [[gamme[0], 0, .12], [gamme[2], .18, .1], [gamme[3], .36, .09]] : [[gamme[0], 0, .12], [gamme[2], .22, .1], [gamme[3], .44, .09], [gamme[5], .7, .08]];
    for (const [f, d, vol2] of notes) for (const [m, k] of [[1, 1], [2, .18], [3.01, .05]]) { const o = ac.createOscillator(), g = ac.createGain(); o.frequency.value = f * m;
      g.gain.setValueAtTime(0, t0 + d); g.gain.linearRampToValueAtTime(vol2 * k, t0 + d + .05); g.gain.exponentialRampToValueAtTime(.0006, t0 + d + 2.2 / m); o.connect(g).connect(ac.destination); o.start(t0 + d); o.stop(t0 + d + 2.4); }
  } catch (x) {}
}
let fil = null;
const douce = u2 => u2 * u2 * (3 - 2 * u2);
function feu() {
  const n = performance.now();
  if (fil) { const u2 = (n - fil.n) / 1250, queue = u2 - .4;
    if (queue >= 1) fil = null; else { c.save(); c.lineCap = 'round'; c.strokeStyle = '#ffdf9c';
      const de = Math.max(0, queue), a = Math.min(1, u2); let av = fil.pos(douce(de));
      for (let k = 1; k <= 12; k++) { const pt = fil.pos(douce(de + (a - de) * k / 12)); c.globalAlpha = .9 * k / 12; c.lineWidth = 1 + 5 * k / 12; c.beginPath(); c.moveTo(...av); c.lineTo(...pt); c.stroke(); av = pt; }
      c.restore(); } }
  eclats = eclats.filter(e => n - e.n < 2000);
  for (const e of eclats) { const q = (n - e.n) / 2000; if (q < 0) continue;
    c.save();
    if (e.onde) { const r = 60 + 260 * (1 - Math.pow(1 - Math.min(1, q * 1.4), 3)); c.globalAlpha = Math.max(0, 1 - q * 1.5) * .8; c.strokeStyle = '#ffe6ac'; c.lineWidth = 3; c.beginPath(); c.arc(e.x, e.y, r, 0, 7); c.stroke(); }
    else { const a = (n - e.n) / 16.7, d = e.r * 7; c.globalCompositeOperation = 'lighter'; c.globalAlpha = Math.min(1, q * 5) * (1 - q); c.drawImage(GRAIN, e.x + e.vx * a - d / 2, e.y + e.vy * a - d / 2, d, d); }
    c.restore(); }
  if (bravo && n - bravo.n < 1900) { const q = (n - bravo.n) / 1900, a = Math.min(1, q * 6, (1 - q) * 3.5);
    c.save(); c.globalAlpha = a; c.translate(bravo.x, bravo.y - q * 16); c.font = '400 60px Serif'; c.textAlign = 'center'; c.textBaseline = 'middle'; c.direction = 'ltr';
    const l = c.measureText(bravo.texte).width, bord = Math.max(0, point({ clientX: 0, clientY: 0 })[0]) + l / 2 + 60;
    c.translate(Math.max(bord, Math.min(941 - bord, bravo.x)) - bravo.x, 0);
    c.fillStyle = 'rgba(28,30,62,.86)'; c.beginPath(); c.roundRect(-l / 2 - 34, -46, l + 68, 92, 46); c.fill();
    c.strokeStyle = '#d9b36a'; c.lineWidth = 2; c.beginPath(); c.roundRect(-l / 2 - 26, -38, l + 52, 76, 38); c.stroke();
    c.fillStyle = '#fbe9bd'; c.fillText(bravo.texte, 0, 3); c.restore(); }
}
const points = j => paquet.filter(k => k[1] === j).map((k, i) => '<i' + (i < rangees[j] ? ' class="on"' : '') + '></i>').join('');
/* i = la porte choisie, ou -1 pour « je ne sais pas » */
function repond(i) {
  if (essai || !cartes.length) return;
  const juste = cartes[0][1], bon = i === juste;
  essai = { i: juste, bon, choisi: i < 0 || bon ? '' : PORTES[i].fr, n: performance.now() };
  if (bon && navigator.vibrate) navigator.vibrate(15);
  if (!bon) serie = 0;
  carteSuivante();
}
function dessine(t) {
  const e = L.image(t);
  let k = 0; L.etapes.forEach((x, i) => { if (t >= x.d) k = i; });
  if (k !== courant) { courant = k; divs.forEach((d, i) => d.classList.toggle('on', i === k)); }
  const et = L.etapes[k];
  if (et.porte !== undefined) divs[k].querySelectorAll('.signe').forEach((s, i) => s.classList.toggle('on', t > et.d + 1.4 + i * 3.2));
  const cle = nomL + [e.pg, e.pw, e.nuit, e.spot, ...e.foc, ...e.terre, ...e.ciel].map(v => Math.round(v * 200)).join(), n = performance.now();
  if (cle !== cleG ? n - quandG > 31 : n - quandG > 120) { cleG = cle; quandG = n;
    gl.uniform1f(u.seul, L.ciel ? 1 : 0); gl.uniform1f(u.t, t);
    for (const k2 of ['pg', 'pw', 'nuit', 'spot']) gl.uniform1f(u[k2], e[k2]);
    gl.uniform3f(u.foc, ...e.foc); gl.uniform3f(u.terre, ...e.terre); gl.uniform3f(u.ceil_, ...e.ciel);
    gl.uniform3f(u.haut, ...L.haut); gl.uniform3f(u.bas, ...L.bas);
    gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4); }
  c.clearRect(0, 0, 941, 1672); L.dessus(t, e);
  if (ac) for (const n in gains) gains[n].gain.setTargetAtTime(veutSon && !arret ? e.sons[n] : 0, ac.currentTime, .4);
  $('#prog').style.width = $('#bouton').style.left = 100 * clamp(t / L.fin) + '%';
}
/* on garde l'image d'avant par-dessus, et on la laisse s'effacer */
async function passe(nom) {
  const v = $('#voile'), x = v.getContext('2d');
  x.clearRect(0, 0, 941, 1672); x.drawImage(G, 0, 0, 941, 1672); x.drawImage(TP, 0, 0, 941, 1672); x.drawImage(P, 0, 0, 941, 1672);
  v.style.transition = 'none'; v.style.opacity = 1;
  await ouvre(nom); if (pret) dessine(0); v.offsetWidth;
  v.style.transition = 'opacity 1.6s ease'; v.style.opacity = 0;
}
const SUITE = { pluie: ['chemin', 7], chemin: ['portes', 4] };
function taille() {
  for (const k of [G, TP, P]) { k.width = Math.round(941 * q); k.height = Math.round(1672 * q); }
  c.setTransform(q, 0, 0, q, 0, 0); dc.setTransform(q, 0, 0, q, 0, 0); gl.viewport(0, 0, G.width, G.height); cleG = cleD = '';
}
let durees = [], dernier = 0;
function boucle(n) {
  if (n - dernier < 15) return requestAnimationFrame(boucle); /* 60 images par seconde au plus */
  if (dernier && !document.hidden && pret) { durees.push(n - dernier); if (durees.length === 60) { if (durees.sort((a, b) => a - b)[30] > 24 && q > .5) { q -= .15; taille(); } durees = []; } }
  dernier = n;
  if (avant !== null && !arret) T += Math.min(.1, (n - avant) / 1000);
  avant = n;
  $('#pause').classList.toggle('on', arret);
  $('#astuce').classList.toggle('on', pret && !arret && nomL === 'pluie' && T < 5);
  if (pret) { dessine(T); const s = SUITE[nomL]; if (s && T > L.fin + s[1] && $('#tout').style.display !== 'block') passe(s[0]); }
  requestAnimationFrame(boucle);
}
/* où le doigt tombe, dans les coordonnées de l'image (cadrage « cover », 80 % vers le bas) */
function point(ev) {
  const r = P.getBoundingClientRect(), s = Math.max(r.width / 941, r.height / 1672);
  return [(ev.clientX - r.left - (r.width - 941 * s) * .5) / s, (ev.clientY - r.top - (r.height - 1672 * s) * .8) / s];
}
function touche(ev) {
  if (!pret) return;
  if (L === MOTS && T >= QUIZ) {
    if (!cartes.length || $('#bande').classList.contains('envol')) return;
    const [x, y] = point(ev);
    const i = PORTES.findIndex(p => { const xs = p.q.map(a => a[0]), ys = p.q.map(a => a[1]); return x > Math.min(...xs) - 70 && x < Math.max(...xs) + 70 && y > Math.min(...ys) - 140 && y < Math.max(...ys) + 80; });
    if (i >= 0) repond(i);
    return;
  }
  if (T >= L.fin) return ouvre(nomL);
  arret = !arret;
}
$('#scene').onclick = touche;
const barre = $('#barre');
const cherche = ev => { if (!pret) return; const r = barre.getBoundingClientRect(); T = clamp((ev.clientX - r.left) / r.width) * L.fin; };
barre.onpointerdown = ev => { barre.setPointerCapture(ev.pointerId); barre.classList.add('tient'); cherche(ev); };
barre.onpointermove = ev => { if (barre.classList.contains('tient')) cherche(ev); };
barre.onpointerup = barre.onpointercancel = () => barre.classList.remove('tient');
document.addEventListener('click', ev => {
  const b = ev.target.closest('[data-porte]'); if (b) repond(+b.dataset.porte);
  if (ev.target.closest('[data-sais]')) repond(-1);
  if (ev.target.closest('[data-compris]')) avance();
  if (ev.target.closest('[data-revoir]')) revoir();
  const nv = ev.target.closest('[data-niveau]'); if (nv) niveauNeuf(+nv.dataset.niveau);
  const ec = ev.target.closest('[data-ecoute]'); if (ec) dit(ec.dataset.ecoute);
  if (ev.target.closest('[data-tout]')) {
    $('#tout').innerHTML = fr(HADITH.map(h => h[1]).join(' ')) + ar(HADITH.map(h => h[0]).join(' ')) + src(HS) + '<div class="qui">L’imam an-Nawawi explique</div>' + NAWAWI.map(n => fr(n[1]) + ar(n[0])).join('') + '<div class="qui">La page du livre, en français</div>' + PASSAGE.map(x => fr(x)).join('') + src('Sharh Sahih Muslim, d’an-Nawawi, tome 15, p. 47-48 · traduction de Claude, non officielle, à faire vérifier') + src(LIVRE.replace('Ouvrir le livre (en arabe)', 'Voir la page en arabe')) + '<button class="lien" data-ferme>Revenir à l’image</button>';
    $('#tout').style.display = 'block';
  }
  if (ev.target.closest('[data-ferme]')) $('#tout').style.display = 'none';
});
document.querySelectorAll('[data-l]').forEach(b => b.onclick = () => passe(b.dataset.l));
window.aller = t => { T = t; };
taille();
/* le son est préparé avant la première bonne réponse, pour ne pas figer l'image à ce moment-là */
setTimeout(() => { try { if (!ac) prepareSon(); } catch (x) {} }, 2500);
window.etat = () => ({ finesse: q, lecon: nomL, T, cartes: cartes.length, reussies, niveau, premier });
Promise.all([document.fonts.load('700 40px Ar', 'اسم'), document.fonts.load('800 30px UI')]).then(() => ouvre('pluie')).then(() => requestAnimationFrame(boucle));
