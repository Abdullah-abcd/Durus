/* Le parcours : écouter, reconnaître les signes, construire des mots, lire un vrai verset.
   Par-dessus page.js : on lui ajoute des étapes, on ne refait rien. */
'use strict';
const lit = (k, d) => { try { return JSON.parse(localStorage.getItem(k)) || d; } catch (x) { return d; } };
const note = (k, v) => { try { localStorage.setItem(k, JSON.stringify(v)); } catch (x) {} };
const jourDans = n => { const d = new Date(); d.setDate(d.getDate() + n); return d.toLocaleDateString('fr-CA'); };
let memo = lit('durus-cartes', {}), faites = lit('durus-etapes', {}), mode = 'cours';
const TOUTES = CARTES0.concat(MOTS2.map(m => [m[0], m[4]]));
const allumees = () => TOUTES.filter(k => (memo[k[0]] || {}).b > 0).length;
const dues = () => TOUTES.filter(k => memo[k[0]] && memo[k[0]].d <= jourDans(0));
/* une carte juste du premier coup revient de plus en plus tard : 1, 3, 7, 16 puis 35 jours */
function retient(mot, bon) {
  const m = memo[mot] || { b: 0, d: '' };
  if (bon && m.d > jourDans(0)) return; /* la refaire le même jour ne la fait pas avancer */
  m.b = bon ? Math.min(5, m.b + 1) : 0; m.d = jourDans(bon ? [1, 3, 7, 16, 35][m.b - 1] : 1);
  memo[mot] = m; note('durus-cartes', memo);
}
const feuEtape = n => { if (!faites[n]) { faites[n] = 1; note('durus-etapes', faites); } bandeau(); };

/* ---------- le bandeau des quatre étapes, en haut ---------- */
const ETAPES = [['ecoute', 'Écouter'], ['signes', 'Les signes'], ['atelier', 'Construire'], ['verset', 'Un verset']];
const barreEtapes = document.createElement('nav'); barreEtapes.id = 'etapes'; barreEtapes.setAttribute('aria-label', 'Le parcours');
$('#app').appendChild(barreEtapes);
const ICONE = '<svg viewBox="0 0 20 28" width="15" height="21" aria-hidden="true"><path d="M7 2h6l1 3H6zM4 7h12l-2 16H6zM5 25h10v2H5z" /></svg>';
let cleBande = '';
function bandeau() {
  const ici = nomL === 'portes' ? (mode === 'cours' ? (T < QUIZ ? 'ecoute' : 'signes') : mode === 'jour' ? 'signes' : mode) : '';
  const cle = ici + JSON.stringify(faites) + allumees();
  if (cle === cleBande) return; cleBande = cle;
  barreEtapes.style.display = ici ? '' : 'none';
  barreEtapes.innerHTML = ETAPES.map(([n, t]) => '<button data-etape="' + n + '" class="' + (faites[n] ? 'faite ' : '') + (n === ici ? 'ici' : '') + '">' + ICONE + '<span>' + t + '</span></button>').join('');
}
setInterval(bandeau, 300);

/* ---------- les lanternes sur l'escalier : une par carte sue ---------- */
const LANTERNE = (() => { const k = toile(80, 120), g = k.getContext('2d');
  const h = g.createRadialGradient(40, 66, 4, 40, 66, 40); h.addColorStop(0, 'rgba(255,214,130,.75)'); h.addColorStop(1, 'rgba(255,190,90,0)'); g.fillStyle = h; g.fillRect(0, 20, 80, 92);
  g.fillStyle = '#3b3355'; g.beginPath(); g.moveTo(31, 38); g.lineTo(49, 38); g.lineTo(55, 48); g.lineTo(25, 48); g.fill(); g.fillRect(37, 30, 6, 9); g.fillRect(27, 86, 26, 7);
  g.fillStyle = '#ffd77e'; g.beginPath(); g.moveTo(27, 48); g.lineTo(53, 48); g.lineTo(50, 86); g.lineTo(30, 86); g.fill();
  g.fillStyle = '#fff3c9'; g.beginPath(); g.ellipse(40, 68, 6, 12, 0, 0, 7); g.fill();
  g.strokeStyle = '#3b3355'; g.lineWidth = 3; g.beginPath(); g.moveTo(40, 48); g.lineTo(40, 55); g.moveTo(27, 48); g.lineTo(30, 86); g.moveTo(53, 48); g.lineTo(50, 86); g.stroke();
  return k; })();
const PLACES = [[170, 860], [700, 852], [228, 736], [645, 730], [290, 628], [560, 640], [372, 560], [546, 560], [396, 492], [522, 492], [384, 440], [506, 446], [400, 408], [484, 410], [406, 378], [472, 378], [420, 354], [464, 354]];
const dessusMots = MOTS.dessus; let cleLanternes = -1;
const posees = toile(941, 1672);
MOTS.dessus = function (t, e) {
  const n = allumees();
  if (n !== cleLanternes) { cleLanternes = n; cleD = ''; window.nbLanternes = n; window.lanternes = posees; const g = posees.getContext('2d'); g.clearRect(0, 0, 941, 1672);
    for (let i = n - 1; i >= 0; i--) { const [x, y] = PLACES[i], k = .22 + .78 * Math.max(0, y - 340) / 520; g.drawImage(LANTERNE, x - 40 * k, y + 700 - 93 * k, 80 * k, 120 * k); } }
  dessusMots.call(this, t, e);
};

/* ---------- les cartes : on note ce qui est su, et on ajoute « les cartes du jour » ---------- */
const avance0 = avance;
avance = function () { if (essai && cartes.length) retient(cartes[0][0], essai.bon && !ratees.has(cartes[0][0])); avance0(); };
const infos0 = infos;
infos = function (m) { const n = niveau; niveau = MOTS2.some(k => k[0] === m) ? 2 : 1; const r = infos0(m); niveau = n; return r; };
function cartesDuJour() {
  const liste = dues(); mode = 'jour';
  niveauNeuf(1); revue = true; paquet = (liste.length ? liste : TOUTES.filter(k => memo[k[0]])).slice(0, 9); cartes = paquet.slice(); carteSuivante();
}
const finale0 = finale;
finale = function () {
  if (mode !== 'jour') feuEtape('signes');
  const n = allumees(), d = dues().length, sues = '<div class="allumees">' + ICONE + ' ' + n + ' lanterne' + (n > 1 ? 's' : '') + ' sur ' + TOUTES.length + ' allumée' + (n > 1 ? 's' : '') + '</div>';
  const vu = TOUTES.some(k => memo[k[0]]);
  const jour = vu ? '<button class="lien" data-jour>' + (d ? d + ' carte' + (d > 1 ? 's' : '') + ' à revoir aujourd’hui' : 'Les cartes reviennent demain · revoir maintenant') + '</button>' : '';
  if (mode === 'jour') return resultat() + sues + '<div class="suite"><button class="lien fort" data-etape="atelier">Construire des mots</button><button class="lien" data-etape="signes">Revenir aux portes</button></div>';
  const h = finale0().replace('<div class="suite">', sues + '<div class="suite">' + '<button class="lien' + (ratees.size ? '' : ' fort') + '" data-etape="atelier">Étape suivante : construire des mots</button>');
  return h.replace(/lien fort" data-niveau/g, 'lien" data-niveau').replace(/<\/div>(?=<div class="src">(al-Ajurrumiyya|Les signes))/, jour + '</div>');
};

/* ---------- le panneau commun : il prend la place des cartes ---------- */
const panneau = h => { divs[divs.length - 1].innerHTML = h; };
function entre(m) {
  if (nomL !== 'portes' || !pret) return;
  fermeQuestion(); mode = m; vol++; essai = null; eclats = []; bravo = null; fil = null; $('#bande').classList.remove('envol'); document.querySelectorAll('.vole').forEach(v => v.remove()); T = Math.max(T, QUIZ); arret = false;
}
const lueur = j => { const p = PORTES[j], x = (p.q[0][0] + p.q[1][0]) / 2, y = (p.q[0][1] + p.q[2][1]) / 2, n = performance.now(); arrive[j] = n;
  eclats.push({ x, y, n, onde: true }); for (let k = 0; k < 14; k++) eclats.push({ x: x + (Math.random() - .5) * 150, y: y + (Math.random() - .3) * 220, vx: (Math.random() - .5) * .5, vy: -.8 - Math.random() * 1.6, n: n + Math.random() * 300, r: 2 + Math.random() * 3.5 }); };
const vibre = m => { if (navigator.vibrate) navigator.vibrate(m); };

/* ---------- étape 3 : construire. On colle soi-même un signe ; il ne prend que sur la bonne sorte de mot ---------- */
const SIGNES = [['al', 'أَلْ', '« le »'], ['n', 'ـٌ', 'tanwîn'], ['qad', 'قَدْ', 'qad'], ['sa', 'سَـ', 'sa'], ['sawfa', 'سَوْفَ', 'sawfa'], ['t', 'ـَتْ', '« elle »'], ['lam', 'لَمْ', 'lam']];
const ATELIER = [
  { mot: 'كِتَابُ', lu: 'kitâb', fr: 'livre', sorte: 0, prend: { al: ['<mark>ال</mark>كِتَابُ', 'al-kitâbu', 'le livre', 'Avec « al », le tanwîn s’en va.'], n: ['كِتَابٌ', 'kitâbu<mark>n</mark>', 'un livre', 'Le « n » dit « un ».'] } },
  { mot: 'كَتَبَ', lu: 'kataba', fr: 'il a écrit', sorte: 1, prend: { qad: ['<mark>قَدْ</mark> كَتَبَ', '<mark>qad</mark> kataba', 'il a déjà écrit', '« qad » devant le passé : c’est fait.'], t: ['كَتَبَ<mark>تْ</mark>', 'kataba<mark>t</mark>', 'elle a écrit', 'Le « t » à la fin : « elle ».'] } },
  { mot: 'يَكْتُبُ', lu: 'yaktubu', fr: 'il écrit', sorte: 1, prend: { sa: ['<mark>سَ</mark>يَكْتُبُ', '<mark>sa</mark>yaktubu', 'il va écrire', '« sa » : bientôt.'], sawfa: ['<mark>سَوْفَ</mark> يَكْتُبُ', '<mark>sawfa</mark> yaktubu', 'il écrira', '« sawfa » : plus tard.'], qad: ['<mark>قَدْ</mark> يَكْتُبُ', '<mark>qad</mark> yaktubu', 'il se peut qu’il écrive', 'Devant le présent, « qad » veut dire « il se peut ».'], lam: ['<mark>لَمْ</mark> يَكْتُبْ', '<mark>lam</mark> yaktub', 'il n’a pas écrit', 'Après « lam », la fin perd sa voyelle.'] } },
  { mot: 'فِي', lu: 'fî', fr: 'dans', sorte: 2, prend: {} }
];
let at = { i: 0, trouves: [], dit: null };
function atelier() { entre('atelier'); at = { i: 0, trouves: [], dit: null }; peintAtelier(); }
function peintAtelier() {
  const a = ATELIER[at.i], p = PORTES[a.sorte], cles = Object.keys(a.prend), fini = cles.length ? at.trouves.length === cles.length : at.dit && at.dit.rien;
  const f = at.dit && at.dit.forme, sous = f ? '<b>' + f[1] + '</b> : ' + f[2] : '<b>' + a.lu + '</b> : ' + a.fr;
  const points = cles.map((_, k) => '<i' + (k < at.trouves.length ? ' class="on"' : '') + '></i>').join('');
  panneau('<div class="src">Construire · mot ' + (at.i + 1) + ' / ' + ATELIER.length + '</div>' +
    '<div class="etabli' + (at.dit && at.dit.non ? ' non' : f ? ' oui' : '') + '" style="--c:' + p.col + '"><div class="forme" lang="ar">' + (f ? f[0] : a.mot) + '</div><div class="lu">' + sous + '</div>' +
    '<div class="jauge">' + points + '</div></div>' +
    '<div class="message">' + (at.dit ? at.dit.texte : 'Colle un signe sur ce mot') + '</div>' +
    (fini ? '<div class="bilanmot">' + mot(p) + '</div><button class="lien fort" data-suivantmot>' + (at.i < ATELIER.length - 1 ? 'Mot suivant' : 'Étape suivante : un vrai verset') + '</button>'
      : '<div class="tuiles">' + SIGNES.map(s => '<button data-signe="' + s[0] + '" class="' + (at.trouves.includes(s[0]) ? 'prise' : '') + '"><b lang="ar">' + s[1] + '</b><span>' + s[2] + '</span></button>').join('') + '</div><button class="lien" data-rien>Aucun signe ne s’y colle</button>') +
    '<div class="src">Les signes : al-Ajurrumiyya · exemples et français : Claude</div>');
}
function colle(s) {
  const a = ATELIER[at.i], f = a.prend[s];
  if (f) { if (!at.trouves.includes(s)) { at.trouves.push(s); serie = at.trouves.length; son('range'); vibre(15); lueur(a.sorte); } at.dit = { forme: f, texte: f[3] }; }
  else { const nom = SIGNES.find(x => x[0] === s), t = a.sorte === 2 ? 'Rien ne se colle à « ' + a.lu + ' ». Cherche le bouton du dessous.'
      : a.sorte === 0 ? '« ' + nom[2].replace(/[«» ]/g, '') + ' » est un signe du verbe. Ici, c’est un nom.'
      : s === 'al' || s === 'n' ? 'C’est un signe du nom. Ici, c’est un verbe.'
      : (s === 't' ? 'Ce « t » se met à la fin du passé.' : s === 'sa' || s === 'sawfa' || s === 'lam' ? 'Celui-là se met devant le présent (il commence par « y »).' : 'Pas avec ce mot.'); at.dit = { non: 1, texte: t }; vibre([8, 40, 8]); }
  peintAtelier();
}
function rien() {
  const a = ATELIER[at.i];
  if (a.sorte === 2) { at.dit = { rien: 1, texte: 'Oui. Aucun signe ne s’y colle : c’est une particule.' }; serie = 2; son('porte'); vibre(20); lueur(2); }
  else at.dit = { non: 1, texte: 'Si, il y en a. Essaie encore.' };
  peintAtelier();
}
function motSuivant() {
  if (++at.i < ATELIER.length) { at.trouves = []; at.dit = null; return peintAtelier(); }
  feuEtape('atelier'); verset();
}

/* ---------- étape 4 : un vrai verset. Texte : quran.com · sorte des mots : « I‘rab al-Qur’an al-Karim », vol. 4 ---------- */
const VERSETS = [
  { ref: 'Sourate al-Ikhlas, verset 3', tr: 'Il n’a pas engendré, ni été Lui-même engendré.', page: 'https://qaf.ai/passages/1c656806-6686-58fc-9855-dc74717704fb',
    mots: [[['لَمْ', 2, 'une particule, devant un verbe']], [['يَلِدْ', 1, 'un verbe au présent, après « lam »']], [['وَ', 2, 'une particule : « et »'], ['لَمْ', 2, 'encore « lam »']], [['يُولَدْ', 1, 'un verbe au présent, après « lam »']]] },
  { ref: 'Sourate al-‘Alaq, verset 5', tr: 'apprenant à l’homme ce qu’il ignorait.', page: 'https://qaf.ai/passages/320e64d1-e3e0-5a93-95ed-f36c8357d113',
    mots: [[['عَلَّمَ', 1, 'un verbe au passé']], [['الْإِنسَانَ', 0, 'un nom : il porte « al »']], [['مَا', 0, 'ici « mâ » veut dire « ce que » : c’est un nom']], [['لَمْ', 2, 'la particule « lam »']], [['يَعْلَمْ', 1, 'un verbe au présent, après « lam »']]] },
  { ref: 'Sourate al-‘Alaq, verset 1', tr: 'Lis au nom de ton Seigneur qui a créé,', page: 'https://qaf.ai/passages/526479b9-e6e6-57ce-a3e4-f468accb5449',
    mots: [[['اقْرَأْ', 1, 'un verbe : un ordre']], [['بِ', 2, 'une particule collée devant : « bi »'], ['اسْمِ', 0, 'un nom']], [['رَبِّكَ', 0, 'un nom (et « ka », « ton », en est un aussi)']], [['الَّذِي', 0, '« qui » : c’est un nom']], [['خَلَقَ', 1, 'un verbe au passé']]] }
];
let vs = { v: 0, k: 0, dit: null, faux: 0 };
const morceaux = v => v.mots.flatMap((m, i) => m.map((x, j) => ({ x, i, j })));
function verset(v) { entre('verset'); vs = { v: v || 0, k: 0, dit: null, faux: 0 }; peintVerset(); }
function peintVerset() {
  const v = VERSETS[vs.v], liste = morceaux(v), fini = vs.k >= liste.length;
  const ligne = v.mots.map((m, i) => '<span class="motv">' + m.map((x, j) => { const n = liste.findIndex(y => y.i === i && y.j === j);
    return '<span class="' + (n < vs.k ? 'su' : n === vs.k ? 'ici' : '') + '" style="--c:' + PORTES[x[1]].col + '">' + x[0] + '</span>'; }).join('') + '</span>').join(' ');
  const x = fini ? null : liste[vs.k].x;
  panneau('<div class="src">' + v.ref + ' · ' + (vs.v + 1) + ' / ' + VERSETS.length + '</div>' +
    '<div class="verset"><div class="ligne" lang="ar" dir="rtl">' + ligne + '</div>' +
    (fini ? '<div class="sensv">« ' + v.tr + ' »</div><div class="origine">Traduction : Rachid Maach, quranenc.com</div>' : '') + '</div>' +
    (fini ? '<div class="message">Tu as reconnu chaque mot de ce verset.</div><button class="lien fort" data-versetsuivant>' + (vs.v < VERSETS.length - 1 ? 'Le verset suivant' : 'Finir le parcours') + '</button>'
      : '<div class="message">' + (vs.dit || 'Le mot éclairé va dans quelle porte ?') + '</div><div class="cible" lang="ar">' + x[0] + '</div><div class="choix">' + ORDRE().map(p => '<button class="bouton-porte" data-rangev="' + PORTES.indexOf(p) + '" style="--c:' + p.col + '"><b>' + p.nom + '</b><span>' + p.fr + '</span></button>').join('') + '</div>') +
    '<div class="src">Sorte des mots : « I‘rab al-Qur’an al-Karim », vol. 4 · <a class="livre" href="' + v.page + '" target="_blank" rel="noopener">ouvrir la page</a></div>');
}
const AIDE = ['Le nom désigne quelqu’un ou quelque chose.', 'Le verbe dit une action, avec son moment.', 'La particule n’a de sens qu’avec un autre mot.'];
function rangeVerset(j) {
  const v = VERSETS[vs.v], liste = morceaux(v); if (vs.k >= liste.length) return;
  const x = liste[vs.k].x;
  if (j === x[1]) { vs.k++; serie = vs.faux ? 1 : Math.min(4, serie + 1); vs.faux = 0; vibre(15); lueur(j); vs.dit = '<b lang="ar">' + x[0] + '</b> : ' + x[2] + '.';
    if (vs.k === liste.length) { son('porte'); if (vs.v === VERSETS.length - 1) feuEtape('verset'); } else son('range'); }
  else { vs.faux++; serie = 0; vibre([8, 40, 8]); vs.dit = 'Pas cette porte. ' + AIDE[j] + (vs.faux > 1 ? ' Ici : ' + x[2] + '.' : ''); }
  peintVerset();
}
function versetSuivant() {
  if (vs.v < VERSETS.length - 1) return verset(vs.v + 1);
  const n = allumees(), d = dues().length; son('tout'); [0, 1, 2].forEach(lueur);
  panneau('<div class="titre">Parcours fini</div>' + semaine() + '<div class="allumees">' + ICONE + ' ' + n + ' lanterne' + (n > 1 ? 's' : '') + ' sur ' + TOUTES.length + '</div>' +
    '<div class="message">Tu viens de lire trois versets mot à mot.</div>' +
    '<div class="suite">' + (n ? '<button class="lien fort" data-jour>' + (d ? d + ' cartes à revoir' : 'Revoir mes cartes') + '</button>' : '<button class="lien fort" data-etape="signes">Allumer les lanternes</button>') + '<button class="lien" data-etape="atelier">Construire à nouveau</button></div>');
}

/* ---------- pendant le cours : trois petites questions, au bon moment ---------- */
const QUESTIONS = [{ d: 26, m: 'بَيْتٌ', lu: 'baytun', j: 0, pq: 'Il finit par « n » : le tanwîn.' }, { d: 46, m: 'سَيَذْهَبُ', lu: 'sayadhhabu', j: 1, pq: 'Le « sa » devant : un verbe.' }, { d: 65, m: 'مِنْ', lu: 'min', j: 2, pq: 'Aucun signe ne s’y colle.' }];
const boite = document.createElement('div'); boite.id = 'qcm'; $('#app').appendChild(boite);
const reperes = QUESTIONS.map(x => { const i = document.createElement('i'); i.className = 'repere'; i.style.left = 100 * x.d / QUIZ + '%'; $('#fond').appendChild(i); return i; });
let question = null, posees2 = new Set(), avantT = 0;
function pose(x) {
  question = { ...x, fini: false }; arret = true; window.sansEnseignes = true; $('#app').classList.add('qcm');
  boite.innerHTML = '<div class="src">Petite question</div><div class="carte" lang="ar">' + x.m + '</div><div class="lu">' + x.lu + '</div><div class="message">Quelle sorte de mot ?</div>' +
    '<div class="choix">' + ORDRE().map(p => '<button class="bouton-porte" data-reponse="' + PORTES.indexOf(p) + '" style="--c:' + p.col + '"><b>' + p.nom + '</b><span>' + p.fr + '</span></button>').join('') + '</div><button class="lien" data-passe>Passer</button>';
}
function reponseCours(j) {
  if (!question || question.fini) return;
  const msg = boite.querySelector('.message');
  if (j === question.j) { question.fini = true; serie = 1; son('range'); vibre(15); lueur(j); msg.innerHTML = 'Juste. ' + question.pq; setTimeout(fermeQuestion, 1700); }
  else { msg.innerHTML = 'Regarde encore : ' + question.lu + '.'; vibre([8, 40, 8]); }
}
function fermeQuestion() { if (!question) return; question = null; arret = false; window.sansEnseignes = false; $('#app').classList.remove('qcm'); }
const dessine0 = dessine;
dessine = function (t) {
  if (nomL === 'portes' && mode === 'cours' && !question) {
    const x = QUESTIONS.find(x => avantT < x.d && t >= x.d && t - avantT < 1 && !posees2.has(x.d));
    if (x) { posees2.add(x.d); pose(x); }
  }
  avantT = t; if (nomL === 'portes' && mode === 'cours' && t >= QUIZ && !faites.ecoute) feuEtape('ecoute'); dessine0(t);
};
const ouvre0 = ouvre;
ouvre = async function (nom) { mode = 'cours'; posees2 = new Set(); avantT = 0; fermeQuestion(); reperes.forEach(i => i.style.display = nom === 'portes' ? '' : 'none'); await ouvre0(nom); bandeau(); };
reperes.forEach(i => i.style.display = 'none');

const touche0 = touche;
$('#scene').onclick = function (ev) {
  if (question) return;
  if (nomL === 'portes' && (mode === 'atelier' || mode === 'verset')) {
    if (mode !== 'verset') return;
    const [x, y] = point(ev), j = PORTES.findIndex(p => { const xs = p.q.map(a => a[0]), ys = p.q.map(a => a[1]); return x > Math.min(...xs) - 70 && x < Math.max(...xs) + 70 && y > Math.min(...ys) - 140 && y < Math.max(...ys) + 80; });
    if (j >= 0) rangeVerset(j); return;
  }
  touche0(ev);
};
document.addEventListener('click', ev => {
  const q = s => ev.target.closest('[' + s + ']');
  let b;
  if ((b = q('data-etape'))) { const n = b.dataset.etape; if (nomL !== 'portes' || !pret) return;
    if (n === 'atelier') atelier(); else if (n === 'verset') verset();
    else { fermeQuestion(); mode = 'cours'; vol++; if (n === 'ecoute') { niveauNeuf(1); T = 0; avantT = 0; posees2 = new Set(); arret = false; } else { T = Math.max(T, QUIZ); niveauNeuf(1); } }
    bandeau(); }
  if (q('data-jour')) { cartesDuJour(); bandeau(); }
  if (q('data-niveau') && mode === 'jour') mode = 'cours';
  if ((b = q('data-signe'))) colle(b.dataset.signe);
  if (q('data-rien')) rien();
  if (q('data-suivantmot')) { motSuivant(); bandeau(); }
  if ((b = q('data-rangev'))) rangeVerset(+b.dataset.rangev);
  if (q('data-versetsuivant')) versetSuivant();
  if ((b = q('data-reponse'))) reponseCours(+b.dataset.reponse);
  if (q('data-passe')) fermeQuestion();
});
window.etat2 = () => ({ mode, allumees: allumees(), dues: dues().length, question: !!question, atelier: at.i, verset: vs.v, k: vs.k, faites });
