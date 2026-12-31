/* Le cours qui se dessine : une leçon = des phrases ; certaines font naître un trait ou un mot sur le tableau. */
(() => {
'use strict';
const $ = s => document.querySelector(s), NS = 'http://www.w3.org/2000/svg';
const svg = $('#tableau'), leg = $('#leg');

/* ---------- Les éléments du dessin ---------- */
// T(groupe, x, y, taille, texte, classe) : un mot écrit ; P(groupe, tracé, classe) : un trait ; F(groupe, x, y) : des feuilles
const T = (g, x, y, s, t, c = '') => ({ g, k: 't', x, y, s, t, c });
const P = (g, d, c = '') => ({ g, k: 'p', d, c });
const F = (g, x, y, n = 9) => ({ g, k: 'f', x, y, n });

/* Extrait : une question, un arbre qui pousse, la réponse à la fin */
const ARBRE = [
  T('q', 180, 34, 36, 'Pourquoi on oublie ?'),
  P('sol', 'M62 372 C130 360 232 360 300 372 M180 372 C160 384 150 386 132 392 M182 372 C200 386 214 388 232 390', 'or'),
  P('tronc', 'M172 370 C180 320 170 270 180 205 C184 185 180 170 181 158', 'tr'),
  F('fleur', 180, 138, 46),
  T('ici', 180, 432, 46, '?', 'or'),
  P('b1', 'M176 305 C140 302 112 292 90 272', 'or'), F('f1', 80, 252, 16), T('b1', 70, 306, 28, 'une seule'), T('b1', 70, 332, 28, 'chose'),
  P('b2', 'M178 278 C222 272 250 258 270 238', 'or'), F('f2', 282, 218, 16), T('b2', 284, 272, 30, 'répéter'), T('b2', 284, 296, 22, 'ce soir, puis j+3', 'or'),
  P('b3', 'M175 230 C146 212 122 185 108 155', 'or'), F('f3', 100, 130, 16), T('b3', 80, 188, 30, 'pratiquer'),
  P('b4', 'M181 215 C212 195 232 168 248 142', 'or'), F('f4', 258, 116, 16), T('b4', 280, 176, 30, 'transmettre'),
  T('fin', 180, 428, 34, 'La science reste quand elle vit', 'or'),
];

/* Cours d'une heure : six haltes sur un chemin, puis la carte entière */
const HALTES = [
  { n: 'L’intention', a: 'pourquoi j’apprends', b: 'pour agir', d: 'M0 62 C-6 30 14 8 40 -6 C44 24 28 52 0 62 M0 62 C6 40 18 24 30 8 M0 62 L-2 86' },
  { n: 'La présence', a: 'le téléphone posé', b: 'une seule chose', d: 'M0 -4 a42 42 0 1 0 1 0 M0 16 a22 22 0 1 0 1 0 M0 34 a4 4 0 1 0 1 0' },
  { n: 'Répéter', a: 'ce soir', b: 'puis dans 3 jours', d: 'M34 16 C20 -12 -30 -8 -36 30 C-40 66 8 88 32 62 M34 16 L14 14 M34 16 L38 -6' },
  { n: 'Pratiquer', a: 'une petite chose', b: 'dès aujourd’hui', d: 'M-46 80 H-20 V56 H6 V32 H32 V8 H48 M48 8 V-16 L68 -8 L48 0' },
  { n: 'Transmettre', a: 'à quelqu’un', b: 'de la maison', d: 'M-48 2 H6 V40 H-26 L-42 54 L-40 40 H-48 Z M18 26 H50 V64 H40 L42 78 L26 64 H-6 V52' },
  { n: 'Revenir', a: 'un peu', b: 'mais toujours', d: 'M0 86 V30 M0 52 C-22 48 -36 36 -40 18 M0 42 C20 38 34 26 40 8 M0 30 C-10 14 -8 0 0 -10 C8 0 10 14 0 30' },
];
const POS = i => { const l = Math.floor(i / 2), c = l % 2 ? 1 - i % 2 : i % 2; return [c * 360, l * 440]; };
const CARTE = [];
HALTES.forEach((h, i) => { const [x, y] = POS(i);
  CARTE.push({ g: 't' + i, k: 'r', x: x + 12, y: y + 8 },T('t' + i, x + 180, y + 72, 56, h.n, 'or'), { g: 'i' + i, k: 'p', d: h.d, c: '', tr: `translate(${x + 180} ${y + 140}) scale(1.25)` },
    T('a' + i, x + 180, y + 318, 40, h.a), T('b' + i, x + 180, y + 364, 40, h.b, 'or'));
  if (i < 5) { const [x2, y2] = POS(i + 1); CARTE.push(P('c' + i, y === y2 ? (x2 > x ? `M${x + 300} ${y + 190} C${x + 340} ${y + 160} ${x + 385} ${y + 215} ${x + 420} ${y + 190}` : `M${x + 60} ${y + 190} C${x + 20} ${y + 160} ${x - 25} ${y + 215} ${x - 60} ${y + 190}`) : `M${x + 180} ${y + 385} C${x + 150} ${y + 415} ${x + 215} ${y + 445} ${x + 180} ${y + 470}`, 'vert')); }
});

/* ---------- Les leçons : [phrase, ce qui se dessine, options] ---------- */
const COURT = [
  ['Tu as écouté un cours hier. Qu’est-ce qu’il t’en reste ?', ['q']],
  ['Si tu ne sais plus, ce n’est pas ta mémoire le problème.', ['sol']],
  ['La science est comme un arbre. Garde les yeux sur lui.', ['tronc', 'ici']],
  ['Première branche : une seule chose à la fois, pendant que tu écoutes.', ['b1'], { f: 'f1' }],
  ['Deuxième : répète ce soir, puis dans trois jours.', ['b2'], { f: 'f2' }],
  ['Et avant cela, demande à Allah. Il a enseigné à Son Prophète à dire :', []],
  ['', [], { verset: 1 }],
  ['Troisième : pratique une chose, aujourd’hui, même toute petite.', ['b3'], { f: 'f3' }],
  ['Quatrième : raconte-le à quelqu’un chez toi.', ['b4'], { f: 'f4' }],
  ['Alors, pourquoi on oublie ? Parce qu’on laisse la science seule.', ['fleur'], { efface: 'ici' }],
  ['La science reste quand elle vit.', ['fin']],
];
const LONG = [];
const DIT = [
  ['Avant le premier mot, pose-toi la question : pourquoi j’apprends ?', 'On apprend pour agir, pas pour collectionner.'],
  ['Deuxième halte : être vraiment là.', 'Le téléphone posé, une seule chose à la fois.'],
  ['Ce qui n’est pas répété s’en va.', 'Reviens-y ce soir, puis dans trois jours.'],
  ['Une leçon pratiquée ne s’oublie pas pareil.', 'Choisis une petite chose, dès aujourd’hui.'],
  ['Expliquer, c’est apprendre deux fois.', 'Raconte à quelqu’un de la maison ce que tu as compris.'],
  ['Dernière halte : revenir.', 'Un peu à la fois, mais sans s’arrêter.'],
];
DIT.forEach((d, i) => {
  LONG.push([d[0], (i ? ['c' + (i - 1)] : []).concat('t' + i, 'i' + i), { halte: i }]);
  if (i === 0) LONG.push(['Et demande à ton Seigneur, comme Il l’a enseigné à Son Prophète :', [], { halte: 0 }], ['', [], { verset: 1, halte: 0 }]);
  LONG.push([d[1], ['a' + i, 'b' + i], { halte: i }]);
  if (i < 5) LONG.push(['', [], { quiz: i, halte: i }]);
});
LONG.push(['Regarde : tout le cours tient sur une image. Tu peux le raconter.', [], { carte: 1, halte: 5 }]);

/* ---------- Le dessin ---------- */
let els = {}, file = [], trait = null, plume;
const cree = (n, a, p = svg) => { const e = document.createElementNS(NS, n); for (const k in a) e.setAttribute(k, a[k]); p.appendChild(e); return e; };
function prepare(liste) {
  svg.textContent = ''; els = {}; file = []; trait = null;
  const defs = cree('defs', {});
  liste.forEach((o, j) => {
    let e, it;
    if (o.k === 'r') { e = cree('rect', { x: o.x, y: o.y, width: 336, height: 384, rx: 28, class: 'cadre' }); e.style.opacity = 0; (els[o.g] ||= []).push({ e, k: 'r', dur: 350 }); return; }
    if (o.k === 'p') { e = cree('path', { d: o.d, class: o.c }); if (o.tr) e.setAttribute('transform', o.tr); const L = e.getTotalLength(); e.style.strokeDasharray = L + ' ' + L; e.style.strokeDashoffset = L; it = { e, L, k: 'p', dur: Math.min(1300, 300 + L * 2) }; }
    else if (o.k === 't') { e = cree('text', { x: o.x, y: o.y, class: o.c, 'font-size': o.s }); e.textContent = o.t;
      const clip = cree('clipPath', { id: 'k' + j, clipPathUnits: 'userSpaceOnUse' }, defs), r = cree('rect', { x: o.x - 400, y: o.y - o.s * 1.2, width: 0, height: o.s * 1.7 }, clip); e.setAttribute('clip-path', `url(#k${j})`);
      it = { e, r, k: 't', o, dur: Math.min(900, 220 + o.t.length * 40) }; }
    else { e = cree('g', {}); for (let i = 0; i < o.n; i++) { const grand = o.n > 30, a = i * 2.4, ray = 3 + Math.sqrt(i) * (grand ? 17 : 8), x = o.x + Math.cos(a) * ray * 1.3, y = o.y + Math.sin(a) * ray * (grand ? .62 : .55); const f = cree('path', { d: 'M0 -7 C6 -3 6 3 0 7 C-6 3 -6 -3 0 -7Z', class: 'feuille', transform: `translate(${x} ${y}) rotate(${a * 57})` }, e); f.style.opacity = 0; f.style.transition = `opacity .5s ${i * .05}s`; if (grand && i % 2 === 0) f.style.fill = '#f2c46d'; } it = { e, k: 'f', dur: 500 }; }
    (els[o.g] ||= []).push(it);
  });
  plume = cree('circle', { r: 4.5, id: 'plume', cx: -9999, cy: -99 });
}
const montre = (it, p) => {
  if (it.k === 'p') { it.e.style.strokeDashoffset = it.L * (1 - p); if (p < 1) { let q = it.e.getPointAtLength(it.L * p); const m = it.e.transform.baseVal.consolidate(); if (m) q = q.matrixTransform(m.matrix); plume.setAttribute('cx', q.x); plume.setAttribute('cy', q.y); } }
  else if (it.k === 't') { const b = it.e.getBBox(); if (!b.width) return; it.r.setAttribute('x', b.x - 4); it.r.setAttribute('width', (b.width + 8) * p); if (p < 1) { plume.setAttribute('cx', b.x + b.width * p); plume.setAttribute('cy', b.y + b.height * .6 + Math.sin(p * it.o.t.length * 3) * it.o.s * .14); } }
  else if (it.k === 'r') it.e.style.opacity = p;
  else it.e.querySelectorAll('path').forEach(f => f.style.opacity = p ? .92 : 0);
};
const dessine = (groupes, vite) => groupes.forEach(g => (els[g] || []).forEach(it => vite ? montre(it, 1) : file.push(it)));
const efface = g => (els[g] || []).forEach(it => it.e.style.display = 'none');
function avanceTrait(dt) {
  if (!trait) { trait = file.shift(); if (!trait) { plume.setAttribute('cx', -9999); return; } trait.p = 0; }
  trait.p = Math.min(1, trait.p + dt / trait.dur); montre(trait, trait.p); if (trait.p === 1) trait = null;
}

/* ---------- La caméra ---------- */
let cam = [0, 0, 360, 440], but = [0, 0, 360, 440];
const vise = (v, vite) => { but = v; if (vite) cam = v.slice(); };
const bouge = dt => { const k = 1 - Math.exp(-dt / 260); cam = cam.map((v, i) => v + (but[i] - v) * k); svg.setAttribute('viewBox', cam.map(v => v.toFixed(1)).join(' ')); };

/* ---------- La lecture ---------- */
let duree = 'court', vue = 'tableau', i = -1, temps = 0, long = 0, joue = false, voix = true, spans = [], fini = false, cache = null;
const lecon = () => duree === 'court' ? COURT : LONG;
const synth = window.speechSynthesis; let parle = false, numero = 0;
function dit(t, lang) {
  if (!synth) return; synth.cancel(); parle = false; if (!voix || !t) return;
  const n = ++numero, u = new SpeechSynthesisUtterance(t); u.lang = lang || 'fr-FR'; u.rate = 1; u.onend = u.onerror = () => { if (n === numero) parle = false; }; parle = true; synth.speak(u);
}
const PLAY = '<svg viewBox="0 0 24 24"><path d="M8 5v14l11-7z"/></svg>', PAUSE = '<svg viewBox="0 0 24 24"><path d="M7 5h4v14H7zM13 5h4v14h-4z"/></svg>';
const icone = () => $('#pause').innerHTML = joue ? PAUSE : PLAY;
const texteA = n => lecon()[n]?.[0] || '';
const mots = t => t.split(' ').map(m => `<span class="w">${m}</span>`).join(' ');
function barre() {
  const L = duree === 'court';
  $('#barre').innerHTML = (L ? [0] : [0, 1, 2, 3, 4, 5]).map(() => '<i><b></b></i>').join('');
}
function avancement() {
  const l = lecon(), bs = document.querySelectorAll('#barre b'), p = Math.max(0, Math.min(1, long ? temps / long : 0));
  if (duree === 'court') { const q = fini ? 1 : Math.max(0, (i + p) / l.length); bs[0].style.width = q * 100 + '%'; const s = Math.round(300 * (1 - q)); $('#chap').textContent = 'Une idée, 5 minutes'; $('#reste').textContent = `encore ${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`; return; }
  const h = l[Math.max(0, i)]?.[2]?.halte || 0, de = l.findIndex(x => x[2].halte === h), n = l.filter(x => x[2].halte === h).length, q = fini ? 1 : Math.max(0, (Math.max(0, i) - de + p) / n);
  bs.forEach((b, k) => b.style.width = (k < h ? 100 : k === h ? q * 100 : 0) + '%');
  $('#chap').textContent = `Halte ${h + 1} sur 6 · ${HALTES[h].n}`; $('#reste').textContent = fini ? 'terminé' : `encore ${Math.max(1, Math.round(60 - (h + q) * 10))} min`;
}
function pose(n, vite) {
  /* rejoue l'état du tableau avant la phrase n */
  prepare(duree === 'court' ? ARBRE : CARTE); vise(duree === 'court' ? [0, 0, 360, 440] : [0, 0, 360, 440], true);
  for (let k = 0; k < n; k++) applique(lecon()[k], true);
}
function applique([, g, o = {}], vite) {
  if (o.efface) efface(o.efface);
  dessine(g, vite); if (o.f) dessine([o.f], vite);
  if (duree === 'long') { if (o.carte) vise([0, -20, 720, 1340], vite); else if (o.halte != null) { const [x, y] = POS(o.halte); vise([x, y, 360, 440], vite); } }
}
function phrase(n) {
  const l = lecon(); if (n >= l.length) return termine();
  i = n; temps = 0; cache = null;
  const [t, , o = {}] = l[n];
  $('#verset').style.display = o.verset ? 'flex' : 'none';
  applique(l[n], false);
  $('#mots').innerHTML = `<p class="av">${texteA(n - 1) || texteA(n - 2)}</p><p>${mots(t)}</p><p class="ap">${texteA(n + 1)}</p>`;
  if (o.quiz != null) return question(o.quiz);
  leg.innerHTML = vue === 'mots' || o.verset ? '' : `<div>${mots(t)}</div>`;
  spans = [...document.querySelectorAll(vue === 'mots' ? '#mots p:not([class]) .w' : '#leg .w')];
  long = o.verset ? 5200 : 900 + t.split(' ').length * 330;
  if (o.verset) dit('وَقُل رَّبِّ زِدْنِي عِلْمًا', 'ar-SA'); else dit(t);
}
function question(q) {
  const h = HALTES[q]; cache = ['a' + q, 'b' + q]; cache.forEach(g => (els[g] || []).forEach(it => it.e.style.visibility = 'hidden'));
  spans = []; long = 8000; $('#mots').innerHTML = `<p>Halte « ${h.n} » : que faut-il retenir ?</p>`;
  leg.innerHTML = `<div class="q"><div>Sans regarder : c’était quoi, « ${h.n} » ?</div><button id="voir">Voir la réponse</button></div>`;
  $('#voir').onclick = () => { if (!cache) return; cache.forEach(g => (els[g] || []).forEach(it => it.e.style.visibility = '')); leg.innerHTML = `<div>${h.a}, ${h.b}.</div>`; $('#mots').innerHTML = `<p>${h.a}, ${h.b}.</p>`; cache = null; temps = 0; long = 2600; joue = true; icone(); };
  dit(`Sans regarder : c’était quoi, ${h.n} ?`);
}
function termine() {
  fini = true; joue = false; setTimeout(() => plume.setAttribute('cx', -9999), 50); icone(); numero++; synth?.cancel(); parle = false;
  leg.innerHTML = `<div class="q"><div>${duree === 'court' ? 'Ton arbre est complet.' : 'Ta carte du cours est complète.'} Qui l’écoute à la maison ?</div><button id="revoir">Revoir</button></div>`;
  $('#revoir').onclick = () => demarre(); avancement();
}
function demarre() { fini = false; pose(0); joue = true; $('#debut').style.display = 'none'; icone(); phrase(0); }
function accueil() {
  numero++; synth?.cancel(); parle = false; joue = false; fini = false; i = -1; temps = 0; long = 0; icone(); barre(); pose(0);
  $('#verset').style.display = 'none'; leg.innerHTML = ''; $('#mots').innerHTML = '';
  $('#debut h1').textContent = duree === 'court' ? 'Pourquoi on oublie ce qu’on apprend ?' : 'Garder la science toute sa vie';
  $('#debut small').textContent = duree === 'court' ? 'Regarde l’arbre pousser jusqu’au bout' : '6 haltes. À la fin, tout le cours sur une image';
  $('#debut').style.display = 'flex'; avancement();
}
function montreVue(v) {
  vue = v;
  $('#tableau').style.visibility = v === 'tableau' ? 'visible' : 'hidden';
  $('#mots').style.display = v === 'mots' ? 'flex' : 'none';
  $('#pay').style.display = v === 'pay' ? 'block' : 'none';
  if (v === 'pay') window.Paysages?.sur($('#pay'), 'dunes-nuit'); else window.Paysages?.montre(false);
  if (i >= 0 && !fini) { setTimeout(() => !joue && spans.forEach(x => x.className = 'w lu'), 0); const t = texteA(i); leg.innerHTML = v === 'mots' || !t ? (cache ? leg.innerHTML : '') : `<div>${mots(t)}</div>`; spans = [...document.querySelectorAll(v === 'mots' ? '#mots p:not([class]) .w' : '#leg .w')]; }
}
let avant = performance.now();
function tour(ms) {
  const dt = Math.min(100, ms - avant); avant = ms; requestAnimationFrame(tour);
  bouge(dt);
  if (!joue) return;
  avanceTrait(dt); temps += dt;
  const n = Math.floor(temps / Math.max(1, long - 900) * spans.length);
  spans.forEach((s, k) => s.className = 'w' + (k < n ? ' lu' : k === n ? ' ici' : ''));
  avancement();
  if (temps >= long && (!parle || temps > long + 5000) && !file.length && !trait) { if (cache) $('#voir').onclick(); else phrase(i + 1); }
}
$('#go').onclick = demarre;
$('#pause').onclick = () => { if (i < 0 || fini) return demarre(); joue = !joue; if (!joue) synth?.pause(); else synth?.resume(); icone(); };
$('#saut').onclick = () => { if (i < 0 || fini) return demarre(); numero++; synth?.cancel(); parle = false; if (cache) $('#voir').onclick(); file.forEach(it => montre(it, 1)); if (trait) montre(trait, 1); file = []; trait = null; joue = true; icone(); phrase(i + 1); };
$('#voix').onclick = e => { voix = !voix; e.currentTarget.classList.toggle('off', !voix); if (!voix) { numero++; synth?.cancel(); parle = false; } };
$('#duree').onclick = e => { const b = e.target.closest('button'); if (!b) return; duree = b.dataset.d; document.querySelectorAll('#duree button').forEach(x => x.classList.toggle('on', x === b)); accueil(); };
$('#vue').onclick = e => { const b = e.target.closest('button'); if (!b) return; document.querySelectorAll('#vue button').forEach(x => x.classList.toggle('on', x === b)); montreVue(b.dataset.v); };
document.fonts.ready.then(() => { accueil(); requestAnimationFrame(tour); });
})();
