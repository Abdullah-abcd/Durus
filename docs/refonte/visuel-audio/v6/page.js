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

const G = $('#g'), P = $('#p'), c = P.getContext('2d');
let graine = 3; const hasard = () => (graine = (graine * 16807) % 2147483647) / 2147483647;
const gouttes = Array.from({ length: 220 }, () => ({ x: hasard() * 1060 - 60, y: hasard() * 1750, v: 560 + hasard() * 220, l: 20 + hasard() * 24, a: .2 + hasard() * .32 }));
const ronds = Array.from({ length: 30 }, () => ({ k: hasard(), d: 2.2 + hasard() * 1.6 }));
const etoiles = Array.from({ length: 90 }, () => ({ x: hasard() * 941, y: hasard() * 800, r: 1.4 + hasard() * 2.4, p: hasard() * 7 }));
const petales = Array.from({ length: 16 }, () => ({ x: hasard() * 941, d: 9 + hasard() * 7, k: hasard(), r: 9 + hasard() * 8 }));
const eauPoints = [];

function fleur(x, y, r, k) {
  c.fillStyle = k % 3 ? '#f58f97' : '#fbb4b4';
  for (let i = 0; i < 5; i++) { const a = i * 1.2566 + k; c.beginPath(); c.arc(x + Math.cos(a) * r * .62, y + Math.sin(a) * r * .62, r * .5, 0, 7); c.fill(); }
  c.fillStyle = '#fff3dc'; c.beginPath(); c.arc(x, y, r * .26, 0, 7); c.fill();
}
function halo(x, y, R, a) {
  const g = c.createRadialGradient(x, y, 0, x, y, R);
  g.addColorStop(0, 'rgba(255,200,115,' + .6 * a + ')'); g.addColorStop(.4, 'rgba(255,165,85,' + .2 * a + ')'); g.addColorStop(1, 'rgba(255,150,70,0)');
  c.save(); c.globalCompositeOperation = 'lighter'; c.fillStyle = g; c.fillRect(x - R, y - R, R * 2, R * 2); c.restore();
}
/* de grands nuages en aplats, qui glissent lentement (la toile se répète sans couture) */
function dessineNuages() {
  const k = document.createElement('canvas'); k.width = 1024; k.height = 2048; const x = k.getContext('2d');
  const nuage = (cx, cy, w, h) => {
    for (const d of [0, -1024, 1024]) {
      const X = cx + d, forme = new Path2D();
      [[-.34, -.1, .2], [-.12, -.36, .28], [.17, -.26, .25], [.37, -.06, .17]].forEach(([a, b, r]) => { forme.moveTo(X + a * w + r * w, cy + b * h); forme.arc(X + a * w, cy + b * h, r * w, 0, 7); });
      forme.roundRect(X - w * .58, cy - h * .2, w * 1.16, h * .4, h * .2);
      x.save(); x.beginPath(); x.rect(X - w, cy - h * 4, w * 2, h * 4.2); x.clip();
      x.fillStyle = '#fdf1de'; x.fill(forme);
      x.clip(forme); x.fillStyle = '#d5e7ea'; x.beginPath(); x.ellipse(X + w * .1, cy + h * .24, w * .58, h * .3, 0, 0, 7); x.fill(); x.restore();
    }
  };
  nuage(230, 230, 270, 100); nuage(770, 360, 200, 80); nuage(520, 560, 320, 110); nuage(80, 700, 250, 100); nuage(850, 780, 340, 130); nuage(330, 900, 390, 150); nuage(660, 1010, 300, 120); nuage(990, 500, 170, 66);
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
const HS = 'al-Bukhari, n° 79 · traduction : sounah.com';
const D = [5, 14, 24, 30, 39, 46, 54, 62, 68, 74];
const PLUIE = {
  img: () => [IMG.wet, IMG.dry, IMG.m1, IMG.m2, IMG.m3], fin: 92, haut: [.37, .78, .81], bas: [.66, .86, .86],
  etapes: [{ d: 0, html: titre('La pluie et la terre') + src('Un hadith · al-Bukhari, n° 79') },
    ...HADITH.map((h, i) => ({ d: D[i], html: fr(h[1]) + ar(h[0]) })),
    { d: 82, html: fr('Savoir, puis enseigner.') + ar('فَعَلِمَ وَعَلَّمَ') + src(HS) + '<button class="lien" data-tout>Lire le hadith en entier</button>' }],
  image(t) {
    const orage = doux(2, 9, t) * (1 - doux(78, 85, t));
    const pluie = doux(5, 11, t) * (1 - doux(77, 82, t));
    const pg = paliers(t, [[15, 23, 1], [39, 45, 0], [54.5, 60, 1], [68, 73, 0], [81, 86, 1]]);
    const pw = paliers(t, [[25, 34, 1], [39, 45, 0], [54.5, 60, 1], [68, 73, 0], [81, 86, 1]]);
    const spot = paliers(t, [[14, 16, .7], [38, 40, 0]]);
    const q = doux(24, 25.6, t);
    return { pg, pw, spot, foc: [1 - q, q, 0], nuit: .8 * orage, terre: [.84, .85, .93], ciel: [.55, .61, .76], pluie,
      sons: { pluie: .5 * pluie, eau: .42 * pw, oiseaux: .6 * doux(82, 87, t) } };
  },
  dessus(t, e) {
    if (e.pw > .15 && eauPoints.length) {
      c.lineWidth = 2.2;
      ronds.forEach((o, i) => {
        const q = (t / o.d + o.k) % 1, tour = Math.floor(t / o.d + o.k), pt = eauPoints[(i * 977 + tour * 383) % eauPoints.length];
        if (pt[1] < 1120 + e.pw * 600 && e.pluie > 0) { const R = (6 + 22 * q) * (.4 + (pt[1] - 1100) / 800); c.strokeStyle = 'rgba(225,240,245,' + .6 * (1 - q) * e.pluie + ')'; c.beginPath(); c.ellipse(pt[0], pt[1], R, R * .32, 0, 0, 7); c.stroke(); }
      });
    }
    if (t > 84) FLEURS.forEach((s, k) => { const q = doux(k * .12, k * .12 + 1.4, t - 84); if (q > 0) fleur(s[0], s[1], (8 + (s[1] - 1000) / 55) * q, k); });
  }
};

/* ---------- Leçon 2 : le chemin, jusqu'au masjid ---------- */
const LAMPES = [[800, 1520, .8], [278, 1445, .68], [728, 1375, .57], [350, 1335, .48], [628, 1285, .39], [405, 1252, .32], [570, 1222, .26]];
const CHEMIN = {
  img: () => [IMG.chemin, IMG.chemin, IMG.chemin_ciel, IMG.chemin_ciel, IMG.chemin_ciel], fin: 24, ciel: 1, haut: [.47, .74, .77], bas: [.66, .85, .82],
  etapes: [
    { d: 0, html: titre('Le chemin de la science') + src('Avant de commencer un sentier') },
    { d: 2.5, html: fr('« Quiconque emprunte une voie à la recherche d’un savoir,') + ar('وَمَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا') },
    { d: 8.5, html: fr('Allah lui facilitera grâce à cela une voie vers le Paradis. »') + ar('سَهَّلَ اللهُ لَهُ بِهِ طَرِيقًا إِلَى الْجَنَّةِ') + src('Muslim, n° 2699 · traduction : hadeethenc.com') },
    { d: 17, html: titre('Ton premier pas') + fr('Une leçon, maintenant.') }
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
    for (let i = LAMPES.length - 1; i >= 0; i--) { const [x, y, k] = LAMPES[i], d = 3 + i * .9; lanterne(x, y, k, doux(d, d + .9, t)); }
  }
};

/* ---------- Leçon 3 : les trois sortes de mots ---------- */
const PORTES = [
  { nom: 'اسْم', fr: 'le nom', col: '#b35c3c', q: [[737, 887], [844, 856], [844, 1390], [737, 1359]], gond: 1, d: 11,
    signes: [['الخَفْض', 'khafd'], ['التَّنْوِين', 'tanwîn'], ['أَلْ', 'al']], phrase: 'On le reconnaît à :' },
  { nom: 'فِعْل', fr: 'le verbe', col: '#3f6b55', q: [[101, 872], [181, 897], [181, 1359], [101, 1405]], gond: 0, d: 22,
    signes: [['قَدْ', 'qad'], ['السِّين', 'sîn'], ['سَوْفَ', 'sawfa'], ['تْ', 'tâ’ féminin']], phrase: 'On le reconnaît à :' },
  { nom: 'حَرْف', fr: 'la particule', col: '#4e6a94', q: [[395, 894], [447, 905], [447, 1050], [395, 1050]], gond: 0, d: 34,
    signes: [['هَلْ', 'hal'], ['فِي', 'fî'], ['لَمْ', 'lam']], phrase: 'Aucun signe du nom ni du verbe. Exemples :' }
];
const CARTES0 = [['التَّنْوِين', 0], ['سَوْفَ', 1], ['هَلْ', 2], ['الخَفْض', 0], ['قَدْ', 1], ['لَمْ', 2], ['أَلْ', 0], ['السِّين', 1], ['تْ', 1]];
let cartes = [], essai = null, reussies = 0, finJeu = 0, dessinsPetales = [];
const tete = p => '<div class="porte">' + p.fr + '<b>' + p.nom + '</b></div>';
const melange = (a, b, k) => a + (b - a) * k;
function arche(x, y, w, h) {
  const r = w / 2;
  c.beginPath(); c.moveTo(x - r, y + h); c.lineTo(x - r, y + r * .9);
  c.bezierCurveTo(x - r, y + r * .25, x - r * .35, y + r * .12, x, y - r * .12);
  c.bezierCurveTo(x + r * .35, y + r * .12, x + r, y + r * .25, x + r, y + r * .9);
  c.lineTo(x + r, y + h); c.closePath();
}
/* k : 0 = dans la porte, 1 = grande ouverte au milieu ; vus : combien de signes sont sortis */
function carteArche(p, k, vus, but) {
  if (k <= 0) return;
  const xs = p.q.map(a => a[0]), ys = p.q.map(a => a[1]);
  const de = { x: (Math.min(...xs) + Math.max(...xs)) / 2, y: Math.min(...ys), w: Math.max(...xs) - Math.min(...xs), h: Math.max(...ys) - Math.min(...ys) };
  const x = melange(de.x, but.x, k), y = melange(de.y, but.y, k), w = melange(de.w, but.w, k), h = melange(de.h, but.h, k);
  c.save(); c.globalAlpha = Math.min(1, k * 2.5);
  halo(x, y + h / 2, Math.max(w, h) * .75, .5);
  c.shadowColor = 'rgba(30,20,50,.45)'; c.shadowBlur = 36; c.shadowOffsetY = 14;
  c.fillStyle = '#d9773f'; arche(x, y - 14, w + 34, h + 30); c.fill(); c.shadowColor = 'transparent';
  c.fillStyle = '#f7ead6'; arche(x, y - 2, w + 14, h + 10); c.fill();
  const g = c.createLinearGradient(0, y, 0, y + h); g.addColorStop(0, '#fff3d6'); g.addColorStop(.21, '#ffe9bd'); g.addColorStop(.29, p.col); g.addColorStop(1, p.col);
  c.fillStyle = g; arche(x, y + 6, w - 12, h - 6); c.fill();
  const q = doux(.55, 1, k);
  if (q > 0) {
    c.globalAlpha = q; c.textAlign = 'center'; c.textBaseline = 'middle'; c.direction = 'rtl';
    const e = Math.max(.46, but.w / 600);
    c.fillStyle = p.col; c.font = '700 ' + 110 * e + 'px Ar'; c.fillText(p.nom, x, y + h * .15);
    const n = p.signes.length, haut = h * .73 / Math.max(n, 3);
    p.signes.forEach((s, i) => {
      const a = doux(0, 1, vus - i); if (a <= 0) return;
      const yy = y + h * .26 + i * haut + (1 - a) * 30, l = w * .8, hh = haut - 18 * e;
      c.globalAlpha = q * a;
      c.fillStyle = 'rgba(40,20,45,.28)'; c.beginPath(); c.roundRect(x - l / 2 + 5, yy + 9, l, hh, 26 * e); c.fill();
      c.fillStyle = '#fff6e6'; c.beginPath(); c.roundRect(x - l / 2, yy, l, hh, 26 * e); c.fill();
      c.fillStyle = p.col; c.font = '700 ' + Math.min(80 * e, hh * .44) + 'px Ar'; c.fillText(s[0], x, yy + hh * .42);
      c.fillStyle = '#6b5a78'; c.direction = 'ltr'; c.font = '800 ' + Math.max(18, 30 * e) + 'px UI'; c.fillText(s[1], x, yy + hh * .87); c.direction = 'rtl';
    });
  }
  c.restore();
}
const GRANDE = { x: 470, y: 515, w: 560, h: 590 };
const FICHE = [{ x: 718, y: 640, w: 224, h: 530 }, { x: 470, y: 640, w: 224, h: 530 }, { x: 222, y: 640, w: 224, h: 530 }];
const MOTS = {
  img: () => [IMG.portes, IMG.portes, IMG.portes_ciel, IMG.portes_ciel, IMG.portes_ciel], fin: 46, ciel: 1, haut: [.34, .70, .79], bas: [.55, .82, .84],
  etapes: [
    { d: 0, html: titre('Trois sortes de mots') + src('al-Ajurrumiyya, d’Ibn Ajurrum') },
    { d: 4, html: fr('Trois sortes : le nom, le verbe, et la particule qui apporte un sens.') + ar('وَأَقْسَامُهُ ثَلَاثَةٌ: اسْمٌ، وَفِعْلٌ، وَحَرْفٌ جَاءَ لِمَعْنًى') },
    ...PORTES.map((p, i) => ({ d: p.d, porte: i, html: tete(p) + fr(p.phrase) + (i === 2 ? src('Exemples : Mutammimat al-Ajurrumiyya') : '') })),
    { d: 46, html: '' }
  ],
  image(t) {
    return { pg: 0, pw: 0, spot: 0, foc: [0, 0, 0], nuit: .55 * doux(3, 9, t), terre: [.66, .62, .80], ciel: [.55, .55, .78], pluie: 0,
      sons: { pluie: 0, eau: 0, oiseaux: .22 } };
  },
  dessus(t, e) {
    const jeu = t >= 46;
    PORTES.forEach((p, i) => {
      let a = doux(p.d, p.d + 1.8, t);
      if (jeu) a = !cartes.length ? 1 : essai && essai.i === i && essai.bon ? doux(0, .5, (performance.now() - essai.n) / 1000) : 0;
      if (a > 0) ouvrePorte(p, a);
      if (jeu && !cartes.length) return;
      if (jeu && essai && essai.i === i && !essai.bon) { c.save(); trace(p.q); c.fillStyle = 'rgba(160,40,60,.4)'; c.fill(); c.restore(); }
      /* l'enseigne au-dessus de la porte ; cachée pendant le jeu : c'est à retrouver */
      if (!jeu && t >= p.d) { const libre = 1 - doux(12.2, 13, t) * (1 - doux(46, 46.6, t)); enseigne(p, i, doux(p.d, p.d + 1.2, t) * libre); }
    });
    /* les pétales de l'image elle-même, qui tombent en se retournant doucement */
    petales.forEach((o, i) => {
      const m = PETALES[i % PETALES.length], im = dessinsPetales[i % PETALES.length];
      const q = (t / (o.d * 1.3) + o.k) % 1, x = o.x + Math.sin(q * 7 + o.k * 7) * 55, y = 120 + q * 1500, s = 1 + (o.r - 9) / 16;
      c.save(); c.globalAlpha = Math.min(1, q * 8, (1 - q) * 5); c.translate(x, y); c.rotate(Math.sin(q * 6 + o.k * 9) * 1.1); c.scale(s * (.35 + .65 * Math.abs(Math.cos(q * 8 + o.k * 5))), s);
      c.drawImage(im, -m.w / 2, -m.h / 2); c.restore();
    });
    /* les arches : chaque porte livre son contenu, puis le reprend quand la suivante s'ouvre */
    if (!jeu) PORTES.forEach((p, i) => {
      const fin = i < 2 ? PORTES[i + 1].d : 46;
      const k = doux(p.d + 1.2, p.d + 2.5, t) * (1 - doux(fin - .2, fin + .7, t));
      carteArche(p, k, (t - p.d - 2.3) / 1.2, GRANDE);
    });
    else if (!cartes.length) { if (!finJeu) finJeu = performance.now(); const dt = (performance.now() - finJeu) / 1000; PORTES.forEach((p, i) => carteArche(p, doux(i * .35, 1.2 + i * .35, dt), dt * 3 - 3, FICHE[i])); }
    else if (essai && essai.bon) {
      /* la carte s'envole dans sa porte */
      const p = PORTES[essai.i], q = doux(.1, 1.1, (performance.now() - essai.n) / 1000);
      const x = melange(470, (p.q[0][0] + p.q[1][0]) / 2, q), y = melange(1270, (p.q[0][1] + p.q[2][1]) / 2, q) - Math.sin(q * 3.14) * 160, s = 1 - .72 * q;
      c.save(); c.translate(x, y); c.scale(s, s); c.globalAlpha = 1 - doux(.85, 1, q);
      c.shadowColor = 'rgba(30,20,50,.45)'; c.shadowBlur = 30; c.fillStyle = '#fff6e6'; c.beginPath(); c.roundRect(-150, -95, 300, 190, 34); c.fill(); c.shadowColor = 'transparent';
      c.fillStyle = p.col; c.textAlign = 'center'; c.textBaseline = 'middle'; c.direction = 'rtl'; c.font = '700 96px Ar'; c.fillText(essai.mot, 0, -6); c.restore();
    }
  }
};
function trace(q) { c.beginPath(); q.forEach(([x, y], k) => k ? c.lineTo(x, y) : c.moveTo(x, y)); c.closePath(); }
/* la porte pivote pour de vrai : la lumière dedans, le battant qui suit la perspective, la lueur sur les marches */
function ouvrePorte(p, a) {
  const [hg, hd, bd, bg] = p.q, larg = hd[0] - hg[0], cx = (hg[0] + hd[0]) / 2, haut = bd[1] - hd[1];
  c.save(); trace(p.q); c.clip();
  const g = c.createRadialGradient(cx, bd[1] - haut * .4, 8, cx, bd[1] - haut * .4, haut * .75);
  g.addColorStop(0, '#fff6d0'); g.addColorStop(.45, '#ffd27c'); g.addColorStop(1, '#c4693f');
  c.fillStyle = g; c.fillRect(hg[0] - 5, hg[1] - 40, larg + 10, bg[1] - hg[1] + 90);
  /* des marches à l'intérieur, pour la profondeur */
  c.fillStyle = 'rgba(160,82,52,.5)';
  for (let k = 0; k < 3; k++) c.fillRect(hg[0] - 5, Math.min(bd[1], bg[1]) - 8 - k * larg * .36, larg + 10, larg * .13);
  const ouvert = doux(0, 1, a), reste = 1 - .7 * ouvert, bord = ouvert * larg * .3;
  const H = p.gond ? hd : hg, B = p.gond ? bd : bg, H2 = p.gond ? hg : hd, B2 = p.gond ? bg : bd;
  const X = H[0] + (H2[0] - H[0]) * reste, yh = H[1] + (H2[1] - H[1]) * reste + bord * .5, yb = B[1] + (B2[1] - B[1]) * reste - bord * .35;
  trace([H, [X, yh], [X, yb], B]); c.fillStyle = '#4f7391'; c.fill();
  c.strokeStyle = '#3f5f7c'; c.lineWidth = Math.max(1.5, larg * .03);
  for (const f of [.3, .55, .8]) { c.beginPath(); c.moveTo(H[0] + (X - H[0]) * f, H[1] + (yh - H[1]) * f); c.lineTo(H[0] + (X - H[0]) * f, B[1] + (yb - B[1]) * f); c.stroke(); }
  c.fillStyle = '#26394c'; c.beginPath(); c.ellipse(H[0] + (X - H[0]) * .72, (yh + yb) / 2, Math.max(2, larg * .11 * reste), Math.max(3, larg * .11), 0, 0, 7); c.fill();
  c.strokeStyle = '#e9d3b4'; c.lineWidth = 3; c.beginPath(); c.moveTo(X, yh); c.lineTo(X, yb); c.stroke();
  c.restore();
  /* la lumière s'étale au sol */
  const vers = p.gond ? -1 : p.q === PORTES[2].q ? 0 : 1, loin = haut;
  const s = c.createLinearGradient(cx, bg[1] - 10, cx + vers * loin * .3, bg[1] + loin * .3);
  s.addColorStop(0, 'rgba(255,200,110,' + .5 * ouvert + ')'); s.addColorStop(1, 'rgba(255,190,100,0)');
  c.save(); c.globalCompositeOperation = 'lighter'; c.fillStyle = s;
  trace([bg, bd, [bd[0] + vers * loin * .45 + (vers ? 0 : larg * .7), bd[1] + loin * .3], [bg[0] + vers * loin * .15 - (vers ? 0 : larg * .7), bg[1] + loin * .3]]); c.fill(); c.restore();
  halo(cx, bg[1] - haut * .5, haut * .55, .3 * ouvert);
}
function enseigne(p, i, a) {
  const petit = i === 2, x = [790, 141, 421][i], y = petit ? 838 : 790, w = petit ? 112 : 156, h = petit ? 72 : 108;
  c.save(); c.globalAlpha = a; c.translate(x, y - (1 - a) * 20);
  c.fillStyle = 'rgba(80,45,80,.3)'; c.beginPath(); c.roundRect(-w / 2 + 5, -h / 2 + 7, w, h, 22); c.fill();
  c.fillStyle = p.col; c.beginPath(); c.roundRect(-w / 2, -h / 2, w, h, 22); c.fill();
  c.strokeStyle = '#ffe2a8'; c.lineWidth = 4; c.beginPath(); c.roundRect(-w / 2 + 7, -h / 2 + 7, w - 14, h - 14, 16); c.stroke();
  c.fillStyle = '#fff4d8'; c.textAlign = 'center'; c.textBaseline = 'middle'; c.direction = 'rtl'; c.font = '700 ' + (petit ? 44 : 66) + 'px Ar'; c.fillText(p.nom, 0, petit ? -4 : -6);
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
 vec4 n2=texture2D(nuage,vec2(u.x*.6+t*.0028+.43,u.y*.55+.11));
 fond=mix(fond,mix(n2.rgb,fond,.45),n2.a); fond=mix(fond,n.rgb,n.a);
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
  if (nom === 'portes' && !dessinsPetales.length) dessinsPetales = await Promise.all(PETALES.map(m => image(m.u)));
  const x = await charge(nom); if (nom !== nomL) return;
  L = LECONS[nom]; T = 0; courant = -1; arret = false; essai = null; reussies = 0; finJeu = 0; cartes = CARTES0.slice();
  x.tex.forEach((t, i) => { gl.activeTexture(gl.TEXTURE0 + i); gl.bindTexture(gl.TEXTURE_2D, t); });
  gl.activeTexture(gl.TEXTURE5); gl.bindTexture(gl.TEXTURE_2D, texNuage);
  $('#bande').textContent = ''; $('#tout').style.display = 'none';
  divs = L.etapes.map(e => { const d = document.createElement('div'); d.className = 'txt'; d.innerHTML = e.html; $('#bande').appendChild(d); return d; });
  if (L === MOTS) carteSuivante();
  document.querySelectorAll('[data-l]').forEach(b => b.classList.toggle('on', b.dataset.l === nom));
  if (nom === 'pluie' && !eauPoints.length) {
    const k = document.createElement('canvas'); k.width = 941; k.height = 1672; const g = k.getContext('2d'); g.drawImage(x.ims[2], 0, 0);
    const d = g.getImageData(0, 0, 941, 1672).data;
    for (let y = 1180; y < 1660; y += 14) for (let X = 120; X < 820; X += 19) if (d[(y * 941 + X) * 4 + 1] > 240) eauPoints.push([X, y]);
  }
  pret = true;
}
function carteSuivante(mot) {
  divs[divs.length - 1].innerHTML = cartes.length
    ? fr(mot || 'Quelle porte ?') + '<div class="carte">' + (mot && essai && essai.bon ? '&nbsp;' : cartes[0][0]) + '</div>' + src('Carte ' + Math.min(reussies + 1, CARTES0.length) + ' / ' + CARTES0.length + ' · touche la bonne porte')
    : fr('Les 9 cartes sont à leur place.') + src('Touche l’image pour revoir.');
}
function dessine(t) {
  const e = L.image(t);
  let k = 0; L.etapes.forEach((x, i) => { if (t >= x.d) k = i; });
  if (k !== courant) { courant = k; divs.forEach((d, i) => d.classList.toggle('on', i === k)); }
  const et = L.etapes[k];
  gl.uniform1f(u.seul, L.ciel ? 1 : 0); gl.uniform1f(u.t, t);
  for (const n of ['pg', 'pw', 'nuit', 'spot']) gl.uniform1f(u[n], e[n]);
  gl.uniform3f(u.foc, ...e.foc); gl.uniform3f(u.terre, ...e.terre); gl.uniform3f(u.ceil_, ...e.ciel);
  gl.uniform3f(u.haut, ...L.haut); gl.uniform3f(u.bas, ...L.bas);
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
  $('#prog').style.width = 100 * clamp(t / L.fin) + '%';
}
/* on garde l'image d'avant par-dessus, et on la laisse s'effacer */
async function passe(nom) {
  const v = $('#voile'), x = v.getContext('2d');
  x.clearRect(0, 0, 941, 1672); x.drawImage(G, 0, 0); x.drawImage(P, 0, 0);
  v.style.transition = 'none'; v.style.opacity = 1;
  await ouvre(nom); if (pret) dessine(0); v.offsetWidth;
  v.style.transition = 'opacity 1.6s ease'; v.style.opacity = 0;
}
const SUITE = { pluie: ['chemin', 7], chemin: ['portes', 4] };
function boucle(n) {
  if (avant !== null && !arret) T += Math.min(.1, (n - avant) / 1000);
  avant = n;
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
  if (L === MOTS && T >= 46) {
    if (!cartes.length) return ouvre(nomL);
    if (essai) return;
    const [x, y] = point(ev);
    /* zone large autour de chaque porte et de son enseigne, pour un doigt d'enfant */
    const i = PORTES.findIndex(p => { const xs = p.q.map(a => a[0]), ys = p.q.map(a => a[1]); return x > Math.min(...xs) - 70 && x < Math.max(...xs) + 70 && y > Math.min(...ys) - 140 && y < Math.max(...ys) + 80; });
    if (i < 0) return;
    const bon = i === cartes[0][1];
    essai = { i, bon, n: performance.now(), mot: cartes[0][0] };
    carteSuivante(bon ? 'Oui : ' + PORTES[i].fr + '.' : 'Pas celle-là. Elle reviendra.');
    setTimeout(() => {
      if (nomL !== 'portes' || !essai) return;
      const c0 = cartes.shift(); if (bon) reussies++; else cartes.push(c0);
      essai = null; carteSuivante();
    }, 1500);
    return;
  }
  if (T >= L.fin) return ouvre(nomL);
  arret = !arret;
}
$('#scene').onclick = touche;
document.addEventListener('click', ev => {
  if (ev.target.closest('[data-tout]')) {
    $('#tout').innerHTML = fr(HADITH.map(h => h[1]).join(' ')) + ar(HADITH.map(h => h[0]).join(' ')) + src(HS) + '<button class="lien" data-ferme>Revenir à l’image</button>';
    $('#tout').style.display = 'block';
  }
  if (ev.target.closest('[data-ferme]')) $('#tout').style.display = 'none';
});
document.querySelectorAll('[data-l]').forEach(b => b.onclick = () => passe(b.dataset.l));
window.aller = t => { T = t; };
window.etat = () => ({ lecon: nomL, T, cartes: cartes.length, reussies });
Promise.all([document.fonts.load('700 40px Ar', 'اسم'), document.fonts.load('800 30px UI')]).then(() => ouvre('pluie')).then(() => requestAnimationFrame(boucle));
