/* L'enluminure du cours : une page = un titre, une forme, des blocs. Claude n'aurait qu'à remplir LECONS pour chaque cours. */
(() => {
'use strict';
const $ = s => document.querySelector(s), NS = 'http://www.w3.org/2000/svg', svg = $('#page');
const el = (n, a = {}, p) => { const e = document.createElementNS(NS, n); for (const k in a) e.setAttribute(k, a[k]); p?.appendChild(e); return e; };

/* ---------- La boîte de blocs (dessins au trait, dans un carré de -30 à 30) ---------- */
const BLOCS = {
  lampe: ['La lampe', 'M-9 -12 H9 L14 8 L0 20 L-14 8 Z M-9 -12 L0 -24 L9 -12 M0 20 V27 M0 -6 C6 0 5 9 0 10 C-5 9 -6 0 0 -6'],
  cible: ['Une seule chose', 'M0 -22 a22 22 0 1 1 -.1 0 M0 -12 a12 12 0 1 1 -.1 0 M0 -3 a3 3 0 1 1 -.1 0 M22 -22 L4 -4'],
  boucle: ['Répéter', 'M17 -12 C8 -26 -18 -23 -21 -3 C-24 18 2 30 18 15 M17 -12 L5 -12 M17 -12 L19 -25'],
  marches: ['Pratiquer', 'M-24 22 H-12 V10 H0 V-2 H12 V-14 H24 M12 -14 V-27 L24 -23 L12 -19'],
  bulles: ['Transmettre', 'M-25 -20 H9 V4 H-8 L-18 13 V4 H-25 Z M9 -6 H25 V18 H20 V26 L10 18 H-6 V10'],
  livre: ['Le livre', 'M0 -14 C-7 -22 -18 -22 -26 -18 V18 C-18 14 -7 14 0 21 C7 14 18 14 26 18 V-18 C18 -22 7 -22 0 -14 V21'],
  graine: ['Commencer', 'M0 24 V-2 M0 4 C-16 4 -23 -6 -23 -18 C-9 -18 0 -10 0 4 M0 -4 C14 -4 22 -14 22 -26 C8 -26 0 -18 0 -4 M-18 24 H18'],
  cle: ['La clé', 'M-12 -6 a11 11 0 1 1 -.1 0 M-4 3 L20 27 M11 18 L18 11 M17 24 L24 17'],
  balance: ['Peser', 'M0 -24 V24 M-12 24 H12 M-22 -16 H22 M-22 -16 L-30 4 H-14 Z M22 -16 L14 4 H30 Z'],
  montagne: ['Le but', 'M-28 22 L-6 -16 L4 -2 L12 -12 L28 22 Z M-13 -4 L-6 2 L0 -6 M-6 -16 V-28 L5 -24 L-6 -20'],
  source: ['La source', 'M0 -26 C11 -10 16 -2 16 8 C16 18 9 24 0 24 C-9 24 -16 18 -16 8 C-16 -2 -11 -10 0 -26 M-7 9 C-7 14 -3 17 1 17'],
  sablier: ['Le temps', 'M-16 -25 H16 M-16 25 H16 M-12 -25 C-12 -10 0 -6 0 0 C0 6 -12 10 -12 25 M12 -25 C12 -10 0 -6 0 0 C0 6 12 10 12 25 M-6 18 H6'],
  pont: ['Relier', 'M-28 -6 H28 M-28 -6 V20 M28 -6 V20 M-28 20 C-28 -4 0 -4 0 20 C0 -4 28 -4 28 20'],
  boussole: ['La direction', 'M0 -25 a25 25 0 1 1 -.1 0 M0 -15 L7 0 L0 15 L-7 0 Z M-7 0 H7'],
  ecrit: ['Écrire', 'M-20 26 L-14 8 L14 -20 L26 -8 L-2 20 Z M8 -14 L20 -2 M-20 26 L-2 20 M-28 28 H10'],
  voile: ['Cacher, puis redire', 'M-24 -18 H24 V18 H-24 Z M-24 -18 C-6 -6 6 -6 24 -18 M-8 8 H8'],
};

/* ---------- Trois leçons d'exemple : ce que Claude écrirait à partir d'un cours ---------- */
const LECONS = [
  { forme: 'rosace', titre: 'Pourquoi on oublie ?', coeur: '?', reponse: 'vivre', fin: 'La science reste quand elle vit', ouverture: 'Tu as écouté un cours hier. Qu’est-ce qu’il t’en reste ?',
    points: [['cible', 'Écouter', 'une seule chose', 'D’abord : une seule chose à la fois, pendant que tu écoutes.'], ['boucle', 'Répéter', 'ce soir, puis dans 3 jours', 'Ensuite : répète ce soir, puis dans trois jours.'], ['marches', 'Pratiquer', 'une petite chose', 'Puis pratique une chose, aujourd’hui, même toute petite.'], ['bulles', 'Transmettre', 'à la maison', 'Enfin : raconte-le à quelqu’un de chez toi.']] },
  { forme: 'chemin', titre: 'Réviser sans relire', coeur: '?', reponse: '4', fin: 'Ce qu’on cherche dans sa tête reste', ouverture: 'Relire dix fois rassure. Mais il y a plus efficace, en quatre pas.',
    points: [['livre', 'Lire', 'une fois, doucement', 'Premier pas : lis une fois, doucement.'], ['voile', 'Fermer', 'ne plus regarder', 'Deuxième pas : ferme le livre.'], ['bulles', 'Redire', 'avec tes mots', 'Troisième pas : redis-le avec tes mots.'], ['cible', 'Vérifier', 'et corriger', 'Quatrième pas : rouvre, vérifie, corrige.']] },
  { forme: 'deux', titre: 'Entendre ou apprendre ?', coeur: '?', reponse: 'agir', fin: 'Apprendre demande qu’on agisse', ouverture: 'Deux personnes écoutent le même cours. Une seule le garde.',
    cotes: ['Entendre', 'Apprendre'],
    points: [['sablier', 'Passer', 'le temps s’écoule', 'La première laisse le cours passer.'], ['ecrit', 'Noter', 'trois mots', 'La seconde note trois mots.'], ['source', 'Oublier', 'tout repart', 'Chez la première, tout repart.'], ['boucle', 'Revenir', 'le soir même', 'La seconde y revient le soir même.']] },
];

/* ---------- Le moteur de tracé ---------- */
let groupes = {}, file = [], enCours = null, plume, raies = [], coeurTxt, nClip = 0, defs;
const ajoute = (g, it) => (groupes[g] ||= []).push(it);
function trait(g, d, p = svg, cls = '', dur) { const e = el('path', { d, class: 'trait ' + cls }, p); const L = e.getTotalLength() + 1; e.style.strokeDasharray = L + ' ' + L; e.style.strokeDashoffset = L; ajoute(g, { k: 'p', e, L, dur: dur || Math.min(900, 260 + L) }); return e; }
function voile(g, e, dur = 500, dy = 8) { e.style.opacity = 0; ajoute(g, { k: 'o', e, dur, dy }); return e; }
function ecrit(g, x, y, taille, t, cls = '', p = svg, max) { const e = el('text', { x, y, 'font-size': taille, class: cls }, p); e.textContent = t; if (max && e.getComputedTextLength() > max) e.setAttribute('font-size', (taille * max / e.getComputedTextLength()).toFixed(1));
  const c = el('clipPath', { id: 'c' + ++nClip, clipPathUnits: 'userSpaceOnUse' }, defs), r = el('rect', { x: x - 300, y: y - taille * 1.3, width: 0, height: taille * 2 }, c); e.setAttribute('clip-path', `url(#c${nClip})`); ajoute(g, { k: 't', e, r, dur: 250 + t.length * 28 }); return e; }
function montre(it, p) {
  if (it.k === 'p') { it.e.style.strokeDashoffset = it.L * (1 - p); it.e.style.visibility = p ? '' : 'hidden'; if (p > 0 && p < 1) { let q = it.e.getPointAtLength(it.L * p); const m = it.e.parentNode.transform?.baseVal.consolidate()?.matrix; if (m) q = q.matrixTransform(m); plume.setAttribute('cx', q.x); plume.setAttribute('cy', q.y); plume.style.display = ''; } }
  else if (it.k === 't') { const b = it.e.getBBox(); it.r.setAttribute('x', b.x - 3); it.r.setAttribute('width', (b.width + 6) * p); }
  else { const q = 1 - (1 - p) ** 3; it.e.style.opacity = q; it.e.style.transform = `translateY(${(1 - q) * it.dy}px)`; }
}
const lance = (g, vite) => (groupes[g] || []).forEach(it => vite ? montre(it, 1) : file.push(it));
function avance(dt) {
  let budget = dt * (1 + file.length / 14); /* si la voix va vite, la plume presse le pas */
  while (budget > 0) { if (!enCours) { enCours = file.shift(); if (!enCours) { plume.style.display = 'none'; return; } enCours.p = 0; } const reste = (1 - enCours.p) * enCours.dur, pas = Math.min(reste, budget); budget -= pas; enCours.p = pas === reste ? 1 : enCours.p + pas / enCours.dur; montre(enCours, enCours.p); if (enCours.p === 1) enCours = null; }
}

/* ---------- Les ornements ---------- */
const poly = (cx, cy, n, r, rot = 0, r2) => { let d = ''; const N = r2 ? n * 2 : n; for (let i = 0; i < N; i++) { const a = rot + i * 2 * Math.PI / N, q = r2 && i % 2 ? r2 : r; d += (i ? 'L' : 'M') + (cx + q * Math.cos(a)).toFixed(1) + ' ' + (cy + q * Math.sin(a)).toFixed(1); } return d + 'Z'; };
const cadrePanneau = (x, y, w, h, c = 16) => `M${x + c} ${y}H${x + w - c}Q${x + w - c} ${y + c} ${x + w} ${y + c}V${y + h - c}Q${x + w - c} ${y + h - c} ${x + w - c} ${y + h}H${x + c}Q${x + c} ${y + h - c} ${x} ${y + h - c}V${y + c}Q${x + c} ${y + c} ${x + c} ${y}Z`;
function decor() {
  defs = el('defs', {}, svg);
  const g1 = el('linearGradient', { id: 'or', gradientUnits: 'userSpaceOnUse', x1: 0, y1: 0, x2: 390, y2: 690 }, defs);
  [[0, '#fbe7ae'], [.25, '#d9a441'], [.45, '#fff0c2'], [.7, '#cf9636'], [1, '#f7dc98']].forEach(([o, c]) => el('stop', { offset: o, 'stop-color': c }, g1));
  const g2 = el('radialGradient', { id: 'lapis', cx: '50%', cy: '48%', r: '70%' }, defs);
  [[0, '#22389a'], [.5, '#13205c'], [1, '#080f30']].forEach(([o, c]) => el('stop', { offset: o, 'stop-color': c }, g2));
  const g3 = el('radialGradient', { id: 'lueur' }, defs);
  [[0, '#ffe3a0', .5], [.5, '#ffd070', .13], [1, '#ffd070', 0]].forEach(([o, c, a]) => el('stop', { offset: o, 'stop-color': c, 'stop-opacity': a }, g3));
  const m = el('pattern', { id: 'maille', width: 52, height: 52, patternUnits: 'userSpaceOnUse' }, defs);
  el('path', { d: poly(26, 26, 8, 20, 0, 13.5) + 'M46 26H52M0 26H6M26 46V52M26 0V6', fill: 'none', stroke: '#8fa6ff', 'stroke-width': .7, opacity: .16 }, m);
  el('rect', { x: 6, y: 6, width: 378, height: 678, rx: 10, class: 'fond' }, svg);
  el('rect', { x: 6, y: 6, width: 378, height: 678, rx: 10, fill: 'url(#maille)' }, svg);
}
function cadre() {
  trait('cadre', 'M195 14H368Q376 14 376 22V668Q376 676 368 676H22Q14 676 14 668V22Q14 14 22 14H195', svg, '', 1500);
  trait('cadre', 'M195 21H369V669H21V21H195', svg, 'fin', 1100);
  [[30, 30], [360, 30], [360, 660], [30, 660]].forEach(([x, y]) => { trait('cadre', poly(x, y, 8, 9, 0, 5), svg, 'fin', 160); });
}
function rosace(cx, cy, k, texte) {
  const g = el('g', {}, svg);
  const lueur = el('circle', { cx, cy, r: 120 * k, fill: 'url(#lueur)', id: 'lueur-c' }, g); voile('coeur', lueur, 700, 0);
  raies = []; for (let i = 0; i < 72; i++) { const a = i / 72 * 2 * Math.PI - Math.PI / 2; const l = el('line', { stroke: 'url(#or)', 'stroke-width': 1.6, 'stroke-linecap': 'round' }, g); raies.push({ l, c: Math.cos(a), s: Math.sin(a), cx, cy, r: 66 * k, k, v: 0 }); }
  trait('coeur', poly(cx, cy, 4, 58 * k, 0), g, '', 500); trait('coeur', poly(cx, cy, 4, 58 * k, Math.PI / 4), g, '', 500);
  voile('coeur', el('circle', { cx, cy, r: 40 * k, fill: '#0b1440' }, g), 400, 0);
  trait('coeur', poly(cx, cy, 8, 46 * k, Math.PI / 8, 37 * k), g, 'fin', 500); trait('coeur', `M${cx} ${cy - 33 * k}a${33 * k} ${33 * k} 0 1 1 -.1 0`, g, 'fin', 400);
  coeurTxt = ecrit('coeur', cx, cy + 13 * k, 42 * k, texte, 'or', g, 56 * k);
}
/* un panneau : cadre, bloc, mot, précision. haut = bloc au-dessus, sinon bloc à gauche */
function panneau(id, x, y, w, h, [bloc, mot, detail], haut) {
  const g = el('g', {}, svg);
  voile(id, el('path', { d: cadrePanneau(x, y, w, h), fill: '#0a1340', 'fill-opacity': .82 }, g), 350);
  trait(id, cadrePanneau(x, y, w, h), g, 'fin', 550); trait(id, cadrePanneau(x + 4, y + 4, w - 8, h - 8, 13), g, 'fin', 450).style.opacity = .5;
  const bx = haut ? x + w / 2 : x + 40, by = haut ? y + 46 : y + h / 2, i = el('g', { transform: `translate(${bx} ${by}) scale(${haut ? 1 : .92})` }, g);
  BLOCS[bloc][1].split(/(?=M)/).forEach(d => trait(id, d, i, '', 240));
  const tx = haut ? x + w / 2 : x + 74 + (w - 82) / 2, mw = haut ? w - 16 : w - 88;
  ecrit(id, tx, haut ? y + 103 : y + h / 2 - 2, haut ? 28 : 26, mot, 'or', g, mw); ecrit(id, tx, haut ? y + 126 : y + h / 2 + 22, 17, detail, 'pale', g, mw);
}
let pointsFin;
function construit(L) {
  svg.textContent = ''; groupes = {}; file = []; enCours = null; nClip = 0; decor(); cadre();
  ecrit('titre', 195, 62, 34, L.titre, 'or', svg, 320);
  trait('titre', 'M70 78C120 78 150 86 186 80M320 78C270 78 240 86 204 80', svg, 'fin', 500); trait('titre', poly(195, 80, 4, 6, 0), svg, 'fin', 200);
  const lien = (id, d) => { trait(id, d, svg, 'gros', 450); };
  if (L.forme === 'rosace') {
    rosace(195, 348, 1, L.coeur);
    [[30, 100, 'M160 300C130 286 108 272 106 250'], [204, 100, 'M230 300C260 286 282 272 284 250'], [30, 450, 'M160 396C130 410 108 426 106 450'], [204, 450, 'M230 396C260 410 282 426 284 450']].forEach(([x, y, d], i) => { lien('p' + i, d); panneau('p' + i, x, y, 156, 150, L.points[i], true); });
  } else if (L.forme === 'chemin') {
    rosace(96, 148, .62, L.coeur);
    [[150, 108, 196], [44, 234, 196], [150, 360, 196], [44, 486, 196]].forEach(([x, y, w], i) => { if (i) lien('p' + i, i % 2 ? `M${250} ${y - 22}C${250} ${y + 30} ${262} ${y + 46} ${x + w} ${y + 46}` : `M${140} ${y - 22}C${140} ${y + 30} ${128} ${y + 46} ${x} ${y + 46}`); else lien('p0', 'M140 150H150'); panneau('p' + i, x, y, w, 100, L.points[i], false); });
  } else {
    rosace(195, 160, .72, L.coeur);
    L.cotes.forEach((c, i) => { const x = i ? 290 : 100; lien('p' + i, `M${i ? 232 : 158} 188C${x} 196 ${x} 210 ${x} 232`); ecrit('p' + i, x, 260, 30, c, 'or'); });
    [[30, 276], [204, 276], [30, 436], [204, 436]].forEach(([x, y], i) => panneau('p' + i, x, y, 156, 142, L.points[i], true));
    lien('fin', 'M108 582C130 612 260 612 282 582');
  }
  trait('fin', 'M54 618C110 606 160 614 195 610C230 614 280 606 336 618', svg, 'fin', 500);
  ecrit('fin', 195, 648, 24, L.fin, 'or', svg, 322);
  const v = el('g', {}, svg);
  voile('verset', el('path', { d: cadrePanneau(28, 252, 334, 196, 24), fill: '#070d30', 'fill-opacity': .97 }, v), 350);
  trait('verset', cadrePanneau(28, 252, 334, 196, 24), v, '', 600); trait('verset', cadrePanneau(35, 259, 320, 182, 19), v, 'fin', 400);
  ecrit('verset', 195, 325, 36, 'وَقُل رَّبِّ زِدْنِي عِلْمًا', 'ar', v, 290);
  ecrit('verset', 195, 374, 21, '« Et dis : Seigneur, accrois-moi en science. »', '', v, 290);
  ecrit('verset', 195, 412, 15, 'Coran, Ta-Ha 20:114 (sens du verset)', 'pale', v, 290);
  plume = el('circle', { r: 3.6, id: 'plume' }, svg); plume.style.filter = 'drop-shadow(0 0 6px #ffd477) drop-shadow(0 0 12px #ffb93a)'; plume.style.display = 'none';
  Object.values(groupes).flat().forEach(it => montre(it, 0)); plume.style.display = 'none';
}
function repond() { coeurTxt.removeAttribute('clip-path'); coeurTxt.textContent = L().reponse; coeurTxt.setAttribute('font-size', (L().reponse.length > 2 ? 24 : 40) * raies[0].k); }
/* le verset prend le centre de la page le temps d'être dit, puis s'efface */
const effaceVerset = () => { file = file.filter(x => !groupes.verset.includes(x)); if (groupes.verset.includes(enCours)) enCours = null; groupes.verset.forEach(it => montre(it, 0)); };

/* ---------- La lecture ---------- */
let n = 0, i = -1, t = 0, long = 1, joue = false, fini = false, spans = [], audio = null, analyse = null, spectre = null, niveau = 0;
const L = () => LECONS[n];
const script = () => [[L().ouverture, ['titre', 'coeur']], ...L().points.map((p, k) => [p[3], ['p' + k]]), [L().forme === 'chemin' ? 'Demande aussi à ton Seigneur :' : 'Et demande à ton Seigneur :', ['verset'], 1], ['Retiens cette image : ' + L().fin.toLowerCase() + '.', ['fin'], 2]];
const ICO = { joue: '<svg viewBox="0 0 24 24"><path d="M7 5h4v14H7zM13 5h4v14h-4z"/></svg>', pause: '<svg viewBox="0 0 24 24"><path d="M8 5v14l11-7z"/></svg>' };
const icone = () => $('#jouer').innerHTML = joue ? ICO.joue : ICO.pause;
function phrase(k) {
  const s = script(); if (k >= s.length) { joue = false; fini = true; icone(); return; }
  i = k; t = 0; const [txt, g, quoi] = s[k];
  if (quoi === 2) { effaceVerset(); repond(); }
  g.forEach(x => lance(x));
  long = 1000 + txt.split(' ').length * 340 + (quoi === 1 ? 1800 : 0);
  const fr = document.createDocumentFragment(); txt.split(' ').forEach(m => { const e = document.createElement('span'); e.textContent = m + ' '; fr.appendChild(e); });
  const d = document.createElement('div'); d.appendChild(fr); $('#leg').replaceChildren(d); spans = [...d.children];
  if (audio) { $('#leg').textContent = 'Le rond suit ta voix. Le dessin reste celui de l’exemple.'; spans = []; }
}
function reset() { construit(L()); i = -1; t = 0; fini = false; joue = false; $('#leg').textContent = ''; $('#temps b').style.width = 0; lance('cadre', true); lance('titre', true); lance('coeur', true); icone(); }
function toutVoir() { joue = false; audio?.pause(); fini = true; file = []; enCours = null; Object.keys(groupes).filter(g => g !== 'verset').forEach(g => lance(g, true)); plume.style.display = 'none'; repond(); $('#leg').textContent = ''; $('#temps b').style.width = '100%'; icone(); }
/* la voix : de vraies fréquences avec son audio ; sinon un souffle simulé au rythme des mots */
function voix(ms) {
  if (analyse && joue) { analyse.getByteFrequencyData(spectre); return k => { const m = k < 36 ? k : 71 - k; return (spectre[1 + Math.floor((m / 35) ** 1.5 * 27)] / 255) ** 1.4; }; }
  const mot = joue && i >= 0 ? .55 + .45 * Math.abs(Math.sin(ms / 130)) * (.6 + .4 * Math.sin(ms / 710)) : .1;
  return k => mot * (.35 + .65 * Math.abs(Math.sin(k * .53 + ms / 190) * Math.sin(k * .17 - ms / 420)));
}
let avant = performance.now();
function tour(ms) {
  const dt = Math.min(80, ms - avant); avant = ms; requestAnimationFrame(tour);
  const f = voix(ms); let somme = 0;
  const vu = groupes.coeur?.[0].e.style.opacity > 0;
  raies.forEach((r, k) => { r.v += (f(k) - r.v) * Math.min(1, dt / 70); somme += r.v; const a = r.r, b = r.r + (2 + r.v * 36) * r.k; r.l.setAttribute('x1', r.cx + r.c * a); r.l.setAttribute('y1', r.cy + r.s * a); r.l.setAttribute('x2', r.cx + r.c * b); r.l.setAttribute('y2', r.cy + r.s * b); r.l.style.opacity = vu ? .25 + r.v * .75 : 0; });
  niveau = somme / 72; const lc = $('#lueur-c'); if (lc && vu) lc.setAttribute('r', (100 + niveau * 90) * raies[0].k);
  avance(dt);
  if (audio && !audio.paused) { const p = audio.currentTime / (audio.duration || 1), s = script(), k = Math.min(s.length - 1, Math.floor(p * s.length)); while (i < k) phrase(i + 1); t = (p * s.length - k) * long; $('#temps b').style.width = p * 100 + '%'; }
  else if (joue && !audio) { t += dt; const s = script(); $('#temps b').style.width = Math.min(100, (i + t / long) / s.length * 100) + '%'; if (t >= long && !file.length && !enCours) phrase(i + 1); }
  const m = Math.floor(t / Math.max(1, long - 800) * spans.length); spans.forEach((e, k) => e.className = k <= m ? 'lu' : '');
}
$('#jouer').onclick = () => {
  if (audio) { if (audio.paused) { if (audio.ended || fini) reset(); audio.play(); analyse?.context.resume(); joue = true; } else { audio.pause(); joue = false; } return icone(); }
  if (fini) reset(); joue = !joue; icone(); if (joue && i < 0) phrase(0);
};
$('#autre').onclick = () => { n = (n + 1) % LECONS.length; if (audio) { audio.pause(); audio.currentTime = 0; } reset(); $('#jouer').onclick(); };
$('#voir').onclick = toutVoir;
$('#fichier').onchange = e => {
  const f = e.target.files[0]; if (!f) return; audio?.pause(); audio = new Audio(URL.createObjectURL(f)); audio.onended = () => { joue = false; fini = true; icone(); };
  try { const c = new (window.AudioContext || window.webkitAudioContext)(); analyse = c.createAnalyser(); analyse.fftSize = 256; analyse.smoothingTimeConstant = .75; c.createMediaElementSource(audio).connect(analyse); analyse.connect(c.destination); spectre = new Uint8Array(analyse.frequencyBinCount); c.resume(); } catch { analyse = null; }
  reset(); audio.play().then(() => { joue = true; icone(); }).catch(() => {});
};
const boite = $('#blocs div');
Object.values(BLOCS).forEach(([nom, d]) => { const f = document.createElement('figure'), s = el('svg', { viewBox: '-32 -32 64 64' }, f); el('path', { d, fill: 'none', stroke: '#e9bd63', 'stroke-width': 2.4, 'stroke-linecap': 'round', 'stroke-linejoin': 'round' }, s); const c = document.createElement('figcaption'); c.textContent = nom; f.appendChild(c); boite.appendChild(f); });
$('#boite').onclick = () => { joue = false; audio?.pause(); icone(); $('#blocs').style.display = 'block'; };
$('#fermer').onclick = () => $('#blocs').style.display = 'none';
document.fonts.load('34px Serif').then(() => document.fonts.load('24px Ar', 'و')).then(() => { reset(); requestAnimationFrame(tour); });
})();
