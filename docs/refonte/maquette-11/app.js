/* Durus, « le sentier » : maquette cliquable. Aucune vraie vidéo, aucun vrai message : tout est simulé.
   Titres, savants et textes des cartes : repris des maquettes précédentes, rien d'inventé sur la religion. */
(function () {
'use strict';
const $ = s => document.querySelector(s);
const esc = s => String(s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const I = {
  path: '<circle cx="6" cy="18.5" r="2.2"/><circle cx="18" cy="5.5" r="2.2"/><path d="M8.2 18.5H15a3.3 3.3 0 0 0 0-6.6H9a3.2 3.2 0 0 1 0-6.4h6.8"/>',
  shorts: '<rect x="6" y="3" width="12" height="18" rx="3.5"/><path d="M10.5 9v6l4.5-3z"/>',
  chat: '<path d="M4 5.5h16v11H10l-4.5 3.5v-3.5H4z"/>',
  cards: '<rect x="4" y="7.5" width="11.5" height="13" rx="2.2"/><path d="M8 4.5l9-1a2.2 2.2 0 0 1 2.4 2l1.2 9.5"/>',
  search: '<circle cx="10.8" cy="10.8" r="6.3"/><path d="M15.6 15.6l4.9 4.9"/>',
  mic: '<rect x="9" y="3" width="6" height="11.5" rx="3"/><path d="M5.5 11.5a6.5 6.5 0 0 0 13 0M12 18v3"/>',
  play: '<path class="p" d="M8 5.2v13.6l11.5-6.8z"/>', pause: '<path d="M8.5 5.5v13M15.5 5.5v13" stroke-width="3.4"/>',
  x: '<path d="M6 6l12 12M18 6L6 18"/>', back: '<path d="M15 5l-7 7 7 7"/>', down: '<path d="M5 9l7 7 7-7"/>',
  check: '<path d="M5 12.5l4.7 4.7L19.5 7.3"/>', lock: '<rect x="5" y="10.5" width="14" height="10" rx="2.5"/><path d="M8 10.5V8a4 4 0 0 1 8 0v2.5"/>',
  send: '<path d="M20.5 3.5l-10 10M20.5 3.5l-6.3 17-3.7-7-7-3.7z"/>', ear: '<path d="M4 15v-2.5a8 8 0 0 1 16 0V15"/><rect x="3.5" y="14" width="4.3" height="6.5" rx="1.8"/><rect x="16.2" y="14" width="4.3" height="6.5" rx="1.8"/>',
  timer: '<circle cx="12" cy="13" r="7.5"/><path d="M12 9v4l2.5 1.8M9.5 2.8h5"/>', plus: '<path d="M12 5v14M5 12h14"/>',
  later: '<path d="M6 3.5h12v17l-6-4.5-6 4.5z"/>', vol: '<path d="M4 9.5v5h3.5L12.5 19V5L7.5 9.5zM16 9a4.2 4.2 0 0 1 0 6M18.5 6.3a8 8 0 0 1 0 11.4"/>',
  file: '<path d="M7 3h7l4 4v14H7zM14 3v4h4"/>', link: '<path d="M10 14a4 4 0 0 0 5.7 0l3-3A4 4 0 0 0 13 5.3l-1 1M14 10a4 4 0 0 0-5.7 0l-3 3A4 4 0 0 0 11 18.7l1-1"/>',
  image: '<rect x="4" y="5" width="16" height="14" rx="2.5"/><path d="M4 16l4.5-4.5 4 4 2.5-2.5 5 5"/><circle cx="15.5" cy="9.5" r="1.3"/>',
  b10: '<path d="M4.3 12.5a7.7 7.7 0 1 0 2.5-5.7L4.3 9M4.3 4.5V9h4.5"/>', f10: '<path d="M19.7 12.5a7.7 7.7 0 1 1-2.5-5.7L19.7 9M19.7 4.5V9h-4.5"/>'
};
const ic = n => `<svg viewBox="0 0 24 24" aria-hidden="true">${I[n]}</svg>`;
const EXT = { fawzan: 'jpeg', alcheikh: 'jpeg' };
const img = n => `background-image:url(img/${n}.${EXT[n] || 'webp'})`;

/* ---------- contenu ---------- */
const SAV = { f: ['Sâlih al-Fawzân', 'fawzan'], u: ['Ibn ’Outheymine', 'ع'], b: ['’Abd ar-Razzâq al-Badr', 'ب'], l: ['Sâlih al-Louhaydân', 'ل'], z: ['Ibn Bâz', 'ز'], an: ['’Azîz al-’Anazî', 'ن'], sq: ['Sâmî as-Souqayr', 'س'], c: ['Ach-Chinqîtî', 'ش'], m: ['’Abdallâh al-Moutlaq', 'م'], a: ['Sâlih Âl ach-Chaykh', 'ص'] };
const L = {};
function lot(liste) { return liste.map(([id, t, s, d, im]) => { L[id] = { id, t, s, d, im }; return id; }); }
const CHEMINS = [
  { id: 'fond', nom: 'Les trois fondements', livre: 'الأصول<br>الثلاثة', im: 'pic', pas: lot([
    ['f1', 'Les 4 questions obligatoires', 'f', 526, 'monts'], ['f2', 'Al-’Asr et les trois questions', 'f', 1113, 'dunes'],
    ['f3', 'Religion d’Ibrâhîm et Tawhîd', 'f', 726, 'pic'], ['f4', 'Votre Seigneur, c’est Allah', 'f', 605, 'dunes-nuit'],
    ['f5', 'Les types d’adoration', 'f', 582, 'lac'], ['f6', 'Preuves des types d’adoration', 'f', 539, 'mer'], ['f7', 'Piliers de l’islam et de la foi', 'f', 757, 'monts']]) },
  { id: 'priere', nom: 'La prière à rattraper', livre: 'الصلاة', im: 'tapis', pas: lot([
    ['p1', 'Oubli ou sommeil : prier dès qu’on s’en souvient', 'l', 40, 'tapis'], ['p2', 'Les rattraper toutes ensemble, sans attendre', 'u', 64, 'route'],
    ['p3', 'Dans l’ordre, jour après jour', 'f', 74, 'dunes'], ['p4', 'Quand on ne connaît pas leur nombre', 'z', 58, 'lampe']]) },
  { id: 'wudu', nom: 'Les ablutions', livre: 'الوضوء', im: 'eau', pas: lot([
    ['w1', 'Comment faire les ablutions', 'an', 2636, 'eau'], ['w2', 'Les grandes ablutions', 'u', 193, 'mer'], ['w3', 'Ce qui annule les ablutions', 'sq', 1271, 'pierres']]) },
  { id: 'arabe', nom: 'L’arabe', livre: 'العربية', im: 'plume', pas: lot([
    ['a1', 'Les non-Arabes aussi peuvent maîtriser l’arabe', 'f', 63, 'plume'], ['a2', 'Parler arabe au quotidien', 'f', 131, 'village'],
    ['a3', 'La grammaire d’abord, la morphologie ensuite', 'u', 130, 'livres'], ['a4', 'Les dictionnaires : les lire', 'f', 30, 'plume']]) }
];
lot([['c1', 'Comment adopter un bon comportement', 'b', 118, 'lampe'], ['c3', 'Un conseil sur la médisance', 'c', 75, 'the'], ['c4', 'Aimer le bien pour autrui', 'm', 525, 'maison'],
  ['j1', 'Ce qui annule le jeûne, en résumé', 'f', 199, 'dattes'], ['w4', 'Se purifier après les toilettes', 'sq', 765, 'eau'], ['e1', 'Élever les enfants en arabe', 'f', 239, 'maison']]);
const SUJETS = [['Prière', 'tapis', ['p1', 'p2', 'p3', 'p4']], ['Ablutions', 'eau', ['w1', 'w2', 'w3', 'w4']], ['Croyance', 'pierres', ['f3', 'f4', 'f5']], ['Arabe', 'plume', ['a1', 'a2', 'a3']], ['Jeûne', 'dattes', ['j1']], ['Comportement', 'lampe', ['c1', 'c3', 'c4']]];
const COURTS = [['c3', 2, 'the'], ['a2', 40, 'village'], ['p1', 0, 'tapis'], ['c4', 252, 'maison'], ['f4', 115, 'dunes-nuit'], ['w2', 30, 'mer']];
const CARTES = [
  { t: 'mot', nv: 1, ar: 'نَكْتُبُ', fr: 'nous écrivons', ph: '<span class="neuf">نَكْتُبُ</span> الدَّرْسَ فِي الدَّفْتَرِ', d: '<span class="neuf">Nous écrivons</span> la leçon dans le cahier.', n: 'vient de <span class="ar">كَتَبَ</span> · écrire (il a écrit)', son: 'نَكْتُبُ الدَّرْسَ فِي الدَّفْتَرِ', im: 'plume' },
  { t: 'mot', ar: 'بَابًا', fr: 'un chapitre', ph: 'اَلْيَوْمَ نَقْرَأُ <span class="neuf">بَابًا</span> جَدِيدًا', d: 'Aujourd’hui, nous lisons un nouveau <span class="neuf">chapitre</span>.', n: 'vient de <span class="ar">بَاب</span> · porte, chapitre', son: 'اَلْيَوْمَ نَقْرَأُ بَابًا جَدِيدًا', im: 'livres' },
  { t: 'q', q: 'Qu’est-ce que <em>l’excellence</em> (Ihsân)\u00a0?', r: '<em>L’excellence</em> est d’adorer Allah comme si tu Le voyais, bien que tu ne puisses pas Le voir, Lui te voit.', a: 'أن تعبد الله كأنك تراه، فإن لم تكن تراه فإنه يراك', s: 'Ibn Bâz, Leçons importantes, p. 19' },
  { t: 'l', q: 'Quelles sont les six <em>obligations</em> des ablutions ?', fr: ['Se laver le visage, y compris se rincer la bouche et le nez.', 'Se laver les bras jusqu’aux coudes.', 'Passer les mains mouillées sur toute la tête, y compris les oreilles.', 'Se laver les pieds jusqu’aux chevilles.', 'Observer l’ordre de ces obligations.', 'Les exécuter sans interruption.'], ar: ['غسل الوجه ومنه المضمضة والاستنشاق', 'غسل اليدين مع المرفقين', 'مسح جميع الرأس ومنه الأذنان', 'غسل الرجلين مع الكعبين', 'الترتيب', 'الموالاة'], s: 'Ibn Bâz, Leçons importantes, leçon 13' },
  { t: 'h', q: 'Que devient ce qu’on ajoute à la religion ?', a: 'من أحدث في أمرنا هذا ما ليس منه فهو رد', r: 'Quiconque introduit dans notre affaire (cette religion) ce qui n’en fait pas partie, cela est rejeté.', s: 'Al Bukhârî et Muslim · 40 Nawawi, hadith 5' }
];
const QUIZ = { fond: [['Combien y a-t-il de piliers de la foi ?', 6], ['Combien y a-t-il d’obligations dans les ablutions ?', 6]], wudu: [['Combien y a-t-il d’obligations dans les ablutions ?', 6]] };
const GENS = { pere: ['Père', 'أ', '#3f5f9e'], mere: ['Mère', 'م', '#7a5aa0'], frere: ['Frère', 'ف', '#2f7d77'], moi: ['Toi', 'ت', '#8a6a35'] };
const VU = { f1: ['pere', 'mere', 'frere'], f2: ['pere', 'mere'], f3: ['mere'] };

/* ---------- état (gardé sur l'appareil) ---------- */
const DEPART = () => ({ chemin: 'fond', faits: ['f1', 'f2'], carte: 0, sues: 0, tests: {}, lu: null, pratique: null, gardes: [], nonLu: { famille: 2, mere: 1 },
  msgs: {
    famille: [{ de: 'mere', x: 'Salam. J’ai fini la leçon 2.', h: '18:02' }, { de: 'mere', lecon: 'f3', h: '18:03' }, { de: 'pere', x: 'On en parle ce soir après le repas ?', h: '18:20' }, { de: 'frere', fichier: 'Mes notes leçon 2.pdf', poids: '240 Ko', h: '18:41' }],
    pere: [{ de: 'pere', vocal: '0:14', h: '12:10' }], mere: [{ de: 'mere', lecon: 'c4', h: '16:30' }], frere: [{ de: 'moi', x: 'Tu en es où dans le sentier ?', h: 'hier' }]
  } });
const CLE = 'durus-sentier-1';
let E = DEPART();
try { const x = JSON.parse(localStorage.getItem(CLE)); if (x && x.msgs) E = Object.assign(DEPART(), x); } catch (e) { /* mémoire indisponible */ }
const garde = () => { try { localStorage.setItem(CLE, JSON.stringify(E)); } catch (e) { /* idem */ } };

const lecture = { id: null, t: 0, joue: false, audio: false, dodo: 0 };
let vue = { n: 'chemin' };
const che = () => CHEMINS.find(c => c.id === E.chemin);
const essaiDe = () => E.tests[E.chemin] || {};
const cheminDe = id => CHEMINS.find(c => c.pas.includes(id));
const prochain = c => c.pas.find(p => !E.faits.includes(p));
const mmss = s => `${Math.floor(s / 60)}:${String(Math.floor(s % 60)).padStart(2, '0')}`;
const min = s => s >= 60 ? Math.round(s / 60) + ' min' : s + ' s';
const heure = () => new Date().toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
const av = (k, cls = '') => `<span class="av ar ${cls}" style="background:${GENS[k][2]}">${GENS[k][1]}</span>`;
const sav = (s, style = '') => SAV[s][1] === 'fawzan' ? `<span class="av" style="${img('fawzan')};${style}"></span>` : `<span class="av ar" style="${style}">${SAV[s][1]}</span>`;

/* ---------- navigation ---------- */
function aller(n, o = {}, remplace) {
  const v = Object.assign({ n }, o);
  if (!remplace && vue.n !== n) v.retour = vue;
  vue = v; fermer(); dessine();
}
let gel = 0;
const gele = () => { gel = performance.now() + 450; };
const retour = () => {
  let v = vue.retour || { n: 'chemin' };
  while (v.n === 'lecteur' && !lecture.id) v = v.retour || { n: 'chemin' };
  vue = v; fermer(); dessine();
};
/* le geste « retour » du téléphone recule dans l'appli ; on n'en sort que depuis le sentier */
const gardeRetour = () => { if (vue.n !== 'chemin' && !(history.state && history.state.durus)) history.pushState({ durus: 1 }, '', '#' + vue.n); };
addEventListener('popstate', () => { if (!$('#feuille').hidden) { fermer(); gardeRetour(); return; } if (vue.n !== 'chemin') retour(); });
const ONG = [['chemin', 'path', 'Sentier'], ['shorts', 'shorts', 'Shorts'], ['famille', 'chat', 'Famille'], ['cartes', 'cards', 'Cartes'], ['chercher', 'search', 'Chercher']];

function dessine() {
  stopCourts();
  history.replaceState(history.state, '', '#' + vue.n);
  gardeRetour();
  if (vue.n === 'shorts') lecture.joue = false;
  const e = $('#ecran'), r = RENDU[vue.n];
  e.innerHTML = r.html();
  const champ = $('#msg'); if (champ) champ.value = brouillon[vue.k] || '';
  const plein = ['lecteur', 'chat', 'test', 'fin'].includes(vue.n);
  $('#onglets').hidden = plein;
  const nl = Object.values(E.nonLu).reduce((a, b) => a + b, 0);
  $('#onglets').innerHTML = ONG.map(([k, i, t]) => `<button data-a="onglet:${k}" class="${vue.n === k ? 'a' : ''}"><i>${ic(i)}</i>${t}${k === 'famille' && nl ? `<b>${nl}</b>` : ''}</button>`).join('');
  if (r.apres) r.apres();
  mini();
}

function mini() {
  const m = $('#mini');
  if (!lecture.id || ['lecteur', 'shorts', 'fin', 'test', 'cartes'].includes(vue.n)) { m.hidden = true; return; }
  const l = L[lecture.id];
  m.hidden = false;
  m.className = vue.n === 'chat' ? 'enhaut' : '';
  m.innerHTML = `<button class="v img" style="${img(l.im)}" data-a="ouvrir" aria-label="Revenir à la leçon"></button><button class="t" data-a="ouvrir">${esc(l.t)}<small>${SAV[l.s][0]}</small></button><button data-a="jouer" aria-label="Lecture ou pause">${ic(lecture.joue ? 'pause' : 'play')}</button><button data-a="couper" aria-label="Arrêter">${ic('x')}</button><i style="width:${lecture.t / l.d * 100}%"></i>`;
}

const brouillon = {};
document.addEventListener('input', ev => {
  if (ev.target.id === 'msg') brouillon[vue.k] = ev.target.value;
  if (ev.target.id === 'prat') { const x = ev.target.value.trim(); E.pratique = x ? { x, fait: false } : null; garde(); }
});

/* ---------- écrans ---------- */
const RENDU = {};

RENDU.chemin = {
  html() {
    const c = che(), n = c.pas.length, f = c.pas.filter(p => E.faits.includes(p)).length, suiv = prochain(c), l = L[suiv || c.pas[n - 1]];
    const q = QUIZ[c.id], T = essaiDe();
    const pas = c.pas.map((p, i) => {
      const fait = E.faits.includes(p), ici = p === suiv, etat = fait ? 'fait' : ici ? 'ici' : 'clos';
      return `<button class="pas ${etat}" data-a="${etat === 'clos' ? 'clos' : 'lecon:' + p}"><span class="noeud" ${ici ? `style="${img(L[p].im)}"` : ''}>${fait ? ic('check') : ici ? ic('play') : ic('lock')}</span><span class="txt"><b>${esc(L[p].t)}</b><small>${ici ? 'Tu es ici · ' : ''}${min(L[p].d)}</small>${VU[p] ? `<span class="vus">${VU[p].map(k => av(k)).join('')}</span>` : ''}</span></button>`;
    }).join('');
    const i = CHEMINS.indexOf(c), monde = CHEMINS[(i + 1) % CHEMINS.length], fini = !suiv;
    return `<div class="page">
    <div class="ciel img" style="${img(c.im === 'tapis' || c.im === 'plume' || c.im === 'eau' ? 'lac' : c.im)}">
      <div class="haut"><button class="pastille" data-a="chemins">${esc(c.nom)} ${ic('down')}</button><button class="rond" data-a="onglet:famille" aria-label="Famille">${ic('chat')}</button></div>
      <div class="reprise">
        <div class="qui">${sav(l.s)}${SAV[l.s][0]} · ${min(l.d)}</div>
        <h1>${esc(l.t)}</h1>
        <button class="gros" data-a="${fini && q ? 'test' : 'lecon:' + l.id}">${ic('play')}${fini ? (q ? (T.avant != null ? 'Refaire le même test' : 'Faire le test') : 'Revoir la dernière leçon') : f ? 'Reprendre' : 'Commencer'}</button>
      </div>
    </div>
    <div class="livre"><div class="dos"><i style="height:${f / n * 100}%"></i><span class="ar">${c.livre}</span></div>
      <div style="flex:1"><b>${f} sur ${n} étapes</b><div class="barre" style="margin:8px 0 6px"><i style="width:${f / n * 100}%"></i></div><small>${fini ? 'Sentier terminé' : 'Le livre se couvre d’or jusqu’en haut'}</small></div></div>
    ${E.pratique ? `<div class="pratique"><button class="coche ${E.pratique.fait ? 'ok' : ''}" data-a="pratiquer" aria-label="C’est fait">${ic('check')}</button><div><small>Ce que je pratique</small><br><b>${esc(E.pratique.x)}</b></div></div>` : ''}
    <h2>Le sentier</h2>
    <div class="sentier">
      ${q ? `<button class="pas ${T.avant != null ? 'fait' : ''}" data-a="test"><span class="noeud">${T.avant != null ? ic('check') : '?'}</span><span class="txt"><b>Test de départ</b><small>${T.avant != null ? T.avant + ' sur ' + q.length + ' au départ' : 'Ce que tu sais déjà'}</small></span></button>` : ''}
      ${pas}
      ${q ? `<button class="pas ${T.apres != null ? 'fait' : fini ? '' : 'clos'}" data-a="${fini ? 'test' : 'clos'}"><span class="noeud">${T.apres != null ? ic('check') : fini ? '?' : ic('lock')}</span><span class="txt"><b>Le même test</b><small>${T.apres != null ? T.apres + ' sur ' + q.length + ' à la fin' : 'Avant / après'}</small></span></button>` : ''}
      <button class="monde ${fini ? 'ouvert' : ''}" style="width:calc(100% - 32px)" data-a="${fini ? 'chemin:' + monde.id : 'clos'}"><div class="img" style="${img(monde.im)}"></div><div>${ic(fini ? 'play' : 'lock')}<b style="font-size:19px">${fini ? esc(monde.nom) : 'Un nouveau sentier t’attend'}</b><br><small style="color:#dfe4f5">${fini ? 'Débloqué' : 'Il s’ouvre quand celui-ci est fini'}</small></div></button>
    </div>`;
  }
};

RENDU.lecteur = {
  html() {
    const l = L[lecture.id], c = cheminDe(l.id);
    return `<div class="page lecteur ${lecture.joue ? '' : 'pause'}" style="display:flex">
    <div class="ecr"><div class="img" style="${img(lecture.audio ? 'dunes-nuit' : l.im)}"></div>
      ${lecture.audio || l.s !== 'f' ? '' : `<div class="portrait" style="${img('fawzan')}"></div>`}
      <div class="dessus"><button class="rond" data-a="retour" aria-label="Retour">${ic('down')}</button>${lecture.dodo ? `<span class="pastille">${ic('timer')}${lecture.dodo} min</span>` : ''}</div></div>
    <div class="corps"><h1>${esc(l.t)}</h1><div class="ligne" style="margin-top:8px">${sav(l.s)}<small>${SAV[l.s][0]}${c ? ' · ' + esc(c.nom) + ', étape ' + (c.pas.indexOf(l.id) + 1) : ''}</small></div>
      <div class="barre" style="margin-top:18px"><i id="pl" style="width:${lecture.t / l.d * 100}%"></i></div><div class="temps"><small id="pt">${mmss(lecture.t)}</small><small>${mmss(l.d)}</small></div>
      <div class="cmd"><button data-a="saut:-10">${ic('b10')}10 s</button><button class="jouer" data-a="jouer" aria-label="Lecture ou pause">${ic(lecture.joue ? 'pause' : 'play')}</button><button data-a="saut:10">${ic('f10')}10 s</button></div></div>
    <div class="choix"><button data-a="audio" class="${lecture.audio ? 'a' : ''}">${ic('ear')}Écouter</button><button data-a="dodo" class="${lecture.dodo ? 'a' : ''}">${ic('timer')}Dormir</button><button data-a="discuter">${ic('chat')}Discuter</button></div>
    <button class="gros" data-a="terminer">${ic('check')}J’ai fini</button></div>`;
  }
};

RENDU.fin = {
  html() {
    const l = L[vue.id], c = cheminDe(l.id), s = c && prochain(c), f = c ? c.pas.filter(p => E.faits.includes(p)).length : 0;
    return `<div class="plein"><div class="img" style="${img(l.im)}"></div>
    <button class="rond x" data-a="onglet:chemin" aria-label="Fermer">${ic('x')}</button>
    <div class="rond-ok">${ic('check')}</div><h1>${c ? 'Une étape de plus' : 'Leçon vue'}</h1>
    ${c ? `<div class="barre" style="margin:18px 40px 0"><i style="width:${f / c.pas.length * 100}%"></i></div><p>${f} sur ${c.pas.length} · ${esc(c.nom)}</p>` : `<p>${esc(l.t)}</p>`}
    <form class="champ" data-form="prat" style="margin-top:22px"><input id="prat" placeholder="Ce que je vais pratiquer (j’écris)" aria-label="Ce que je vais pratiquer" value=""><button aria-label="Garder">${ic('check')}</button></form>
    <button class="gros" data-a="onglet:cartes">${ic('cards')}Retenir : ${CARTES.length} cartes</button>
    <div class="ligne" style="margin:10px 20px 0"><button class="gros sec" style="width:100%;margin:0" data-a="partager:${l.id}">${ic('send')}Famille</button>${s ? `<button class="gros sec" style="width:100%;margin:0" data-a="lecon:${s}">${ic('play')}Suite</button>` : ''}</div></div>`;
  }
};

RENDU.test = {
  html() {
    const q = vue.q || 0, bon = vue.bon || 0, Q = QUIZ[E.chemin], T = essaiDe();
    if (q >= Q.length) {
      const apres = T.apres != null && !prochain(che()), avant = T.avant != null;
      return `<div class="plein"><div class="img" style="${img('pic')}"></div><button class="rond x" data-a="onglet:chemin" aria-label="Fermer">${ic('x')}</button>
      <h1>${apres ? (avant ? 'Regarde le chemin parcouru' : 'Ton résultat') : 'Voilà ton point de départ'}</h1>
      <div class="avant">${avant ? `<div>${T.avant}/${Q.length}<small>Avant</small></div>` : ''}${apres ? `<div style="color:var(--or)">${T.apres}/${Q.length}<small>${avant ? 'Après' : 'À la fin'}</small></div>` : ''}</div>
      <p>${apres ? 'Les cartes t’aident à garder ce que tu as appris.' : 'Le même test t’attend au bout du sentier.'}</p><br>
      <button class="gros" data-a="onglet:chemin">${ic('path')}Voir le sentier</button></div>`;
    }
    return `<div class="plein"><div class="img" style="${img('monts')}"></div><button class="rond x" data-a="onglet:chemin" aria-label="Fermer">${ic('x')}</button>
    <small>${q + 1} sur ${Q.length}</small><h1 style="margin-top:10px">${Q[q][0].replace('y a-t-il', '<span style="white-space:nowrap">y a-t-il</span>')}</h1>
    <div class="grille">${[4, 5, 6, 7].map(n => `<button data-a="rep:${n}">${n}</button>`).join('')}</div>
    <button class="gros sec" data-a="rep:0">Je ne sais pas</button></div>`;
  }
};

/* cartes : la face et le dos ont exactement les mêmes places ; le dos découvre, rien ne bouge */
RENDU.cartes = {
  html() {
    const i = E.carte;
    if (i >= CARTES.length) return `<div class="plein"><div class="img" style="${img('lac')}"></div><div class="rond-ok">${ic('check')}</div><h1>C’est fini pour aujourd’hui</h1><p>${E.sues} sues du premier coup. Les autres reviennent dans 30 minutes, puis demain.</p><br><button class="gros" data-a="partager-cartes">${ic('send')}Le dire à la famille</button><br><button class="gros sec" data-a="recartes">Revoir</button></div>`;
    const c = CARTES[i], dos = !!vue.dos, k = dos ? '' : 'cache';
    let corps;
    if (c.t === 'mot') corps = `<div class="vignette img" style="${img(c.im)}"></div>
      <div class="bloc">${c.nv ? '<span class="etiq">NOUVEAU</span>' : ''}<div class="ar mot neuf">${c.ar}</div><div class="tr ${k}">${c.fr}</div></div>
      <div class="bloc"><div class="ar phr">${c.ph}</div><div class="tr ${k}">${c.d}</div></div><div class="note ${k}">${c.n}</div>`;
    else if (c.t === 'l') {
      const vus = vue.vus || 0;
      corps = `<div class="bloc"><div class="question">${c.q}</div></div><div class="bloc"><ol class="points">${c.fr.map((t, j) => `<li><b>${j + 1}</b><span class="${j < vus ? '' : 'cache'}">${t}<span class="ar">${c.ar[j]}</span></span></li>`).join('')}</ol></div><div class="note ${k}">${c.s}</div>`;
    } else corps = `<div class="vignette img" style="${img(c.t === 'h' ? 'lampe' : 'pierres')}"></div><div class="bloc"><div class="question">${c.q}</div></div>
      <div class="bloc"><div class="rep ${k}">${c.r}</div><div class="ar ${k}">${c.a}</div></div><div class="note ${k}">${c.s}</div>`;
    const son = c.son || (c.t === 'l' ? c.ar.join('، ') : c.a);
    const gauche = dos ? `<button data-a="note:0">À revoir<small>30 min</small></button>` : '';
    const droite = dos ? `<button class="oui" data-a="note:1">Je sais<small>demain</small></button>` : `<button class="oui" data-a="voir">${c.t === 'l' && vue.vus ? 'Suivant' : 'Voir'}</button>`;
    return `<div class="cartes"><div class="img" style="${img('monts')}"></div><div class="voile"></div>
      <div class="jauge"><div class="barre"><i style="width:${i / CARTES.length * 100}%"></i></div><small>${i + 1} / ${CARTES.length}</small></div>
      <div class="face" data-a="voir">${corps}</div>
      <div class="pied">${gauche}<button class="son" data-a="son" data-x="${esc(son)}" aria-label="Écouter l’arabe">${ic('vol')}</button>${droite}</div></div>`;
  }
};

RENDU.famille = {
  html() {
    const vus = ['mere', 'pere'];
    const moi = E.faits.includes('f3'); if (moi) vus.push('moi');
    const convs = [['famille', 'La famille'], ['mere', 'Mère'], ['pere', 'Père'], ['frere', 'Frère']].map(([k, n]) => {
      const m = E.msgs[k][E.msgs[k].length - 1];
      const apercu = m.x || (m.lecon ? '▶ ' + L[m.lecon].t : m.fichier ? m.fichier : m.lien ? m.lien : m.photo ? 'Photo' : 'Message vocal');
      return `<button class="conv" data-a="conv:${k}">${k === 'famille' ? '<span class="av ar" style="background:#4a5a8a">ع</span>' : av(k)}<span class="m"><b>${n}</b><small>${m.de === 'moi' ? 'Toi : ' : k === 'famille' ? GENS[m.de][0] + ' : ' : ''}${esc(apercu)}</small></span><span style="text-align:right"><small>${m.h}</small>${E.nonLu[k] ? `<b class="n">${E.nonLu[k]}</b>` : ''}</span></button>`;
    }).join('');
    return `<div class="page"><div class="tete"><h1>Famille</h1><button class="rond" data-a="conv:famille" aria-label="Écrire">${ic('plus')}</button></div>
    <div class="semaine"><div class="img" style="${img('pic')}"></div><div class="b"><small>La leçon de la semaine</small><h1 style="font-size:20px">${L.f3.t}</h1>
      <div class="membres">${['moi', 'mere', 'pere', 'frere'].map(k => `<span class="membre ${vus.includes(k) ? 'vu' : ''}">${av(k)}${GENS[k][0]}</span>`).join('')}</div>
      <button class="gros" data-a="lecon:f3">${ic('play')}Regarder</button></div></div>
    <h2>Messages</h2>${convs}</div>`;
  }
};

const enCours = () => lecture.id || prochain(che()) || che().pas[0];
function bulle(m, k) {
  const moi = m.de === 'moi';
  let c = '';
  if (m.lecon) { const l = L[m.lecon]; c = `<button class="carte" data-a="ici:${l.id}"><span class="img" style="${img(l.im)};padding:0"><i>${ic('play')}</i></span><span><b>${esc(l.t)}</b><small>${SAV[l.s][0]} · ${min(l.d)}</small></span></button>`; }
  else if (m.fichier) c = `<div class="doc">${ic('file')}<span>${esc(m.fichier)}<br><small>${m.poids}</small></span></div>`;
  else if (m.photo) c = `<span class="carte"><span class="img" style="${img(m.photo)};padding:0"></span></span>`;
  else if (m.lien) c = `<div class="doc">${ic('link')}<span style="color:var(--bleu)">${esc(m.lien)}</span></div>`;
  else if (m.vocal) c = `<div class="vocal">${ic('play')}<s></s><small>${m.vocal}</small></div>`;
  return `<div class="bulle ${moi ? 'moi' : ''}">${k === 'famille' && !moi ? `<span class="de" style="color:${m.de === 'pere' ? '#8fb4ff' : m.de === 'mere' ? '#d3a9ff' : '#6fe0d5'}">${GENS[m.de][0]}</span>` : ''}${c}${m.x ? esc(m.x) : ''}<span class="h">${m.h}${moi ? ' ✓✓' : ''}</span></div>`;
}
RENDU.chat = {
  html() {
    const k = vue.k, l = L[enCours()];
    return `<div class="chat"><header><button class="rond" data-a="retour" aria-label="Retour">${ic('back')}</button>${k === 'famille' ? '<span class="av ar" style="background:#4a5a8a">ع</span>' : av(k)}<b>${k === 'famille' ? 'La famille' : GENS[k][0]}</b></header>
    ${lecture.id ? '' : `<button class="ecoute" data-a="ici:${l.id}"><span><small>Écouter en discutant</small><b>${esc(l.t)}</b></span><i>${ic('play')}</i></button>`}
    <div class="fil" id="fil">${E.msgs[k].map(m => bulle(m, k)).join('')}</div>
    <div class="rapides">${['In châ Allah, ce soir', 'Merci', 'Je l’ai vue', 'On la regarde ensemble ?'].map(t => `<button data-a="dire:${t}">${t}</button>`).join('')}</div>
    <form class="saisie" data-form="msg"><button type="button" data-a="joindre" aria-label="Joindre">${ic('plus')}</button><input id="msg" placeholder="Message" autocomplete="off"><button class="env" aria-label="Envoyer">${ic('send')}</button></form></div>`;
  },
  apres() { const f = $('#fil'); f.scrollTop = f.scrollHeight; if (E.nonLu[vue.k]) { delete E.nonLu[vue.k]; garde(); } }
};

RENDU.chercher = {
  html() {
    const s = vue.s;
    const ids = vue.q ? trouve(vue.q) : s != null ? SUJETS[s][2] : ['c1', 'f3', 'w1', 'a2'];
    return `<div class="page"><form class="champ" data-form="cherche">${ic('search')}<input id="q" placeholder="Un sujet, un savant" value="${esc(vue.q || '')}" autocomplete="off"><button type="button" data-a="micro" aria-label="Parler">${ic('mic')}</button></form>
    <div class="sujets">${SUJETS.map((x, i) => `<button class="img ${i === s ? 'a' : ''}" style="${img(x[1])}" data-a="sujet:${i}">${x[0]}</button>`).join('')}</div>
    <h2>${vue.q ? 'Résultats' : s != null ? SUJETS[s][0] : 'Pour toi'}</h2>
    <div id="res">${ids.map(id => { const l = L[id]; return `<button class="res" data-a="lecon:${id}"><span class="v img" style="${img(l.im)}">${ic('play')}</span><span><b>${esc(l.t)}</b><small>${SAV[l.s][0]} · ${min(l.d)}</small></span></button>`; }).join('') || '<p class="g" style="padding:0 20px">Rien trouvé. Essaie un autre mot.</p>'}</div>
    ${E.gardes.length ? `<h2>À regarder plus tard</h2>${E.gardes.map(id => `<button class="res" data-a="lecon:${id}"><span class="v img" style="${img(L[id].im)}">${ic('play')}</span><span><b>${esc(L[id].t)}</b><small>${SAV[L[id].s][0]}</small></span></button>`).join('')}` : ''}
    <h2>Savants</h2><div class="rangee">${['f', 'u', 'z', 'b', 'l'].map(k => `<button data-a="savant:${k}">${sav(k)}<br>${SAV[k][0]}</button>`).join('')}</div></div>`;
  }
};
const norme = t => t.normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[-’']+/g, ' ').replace(/\s+/g, ' ').trim().toLowerCase();
const trouve = q => {
  const n = norme(q), sujet = SUJETS.filter(x => norme(x[0]).includes(n)).flatMap(x => x[2]);
  return [...new Set([...sujet, ...Object.keys(L).filter(id => norme(L[id].t + ' ' + SAV[L[id].s][0]).includes(n))])];
};

/* ---------- shorts : à la fin d'un extrait, 3 secondes pour rester ---------- */
let minuteurs = [], obs = null;
const DUREE = 7000;
function stopCourts() { minuteurs.forEach(clearTimeout); minuteurs = []; if (obs) { obs.disconnect(); obs = null; } }
RENDU.shorts = {
  html() {
    return `<div class="shorts">${COURTS.map(([id, t, im], i) => { const l = L[id]; return `<section class="court" data-i="${i}"><div class="img" style="${img(im)}"></div><div class="voile"></div><div class="jauge"><i></i></div>
      <div class="dit">${esc(l.t)}</div>
      <div class="cote"><button data-a="garder:${id}" class="${E.gardes.includes(id) ? 'a' : ''}"><span class="rond">${ic('later')}</span>Plus tard</button><button data-a="partager:${id}"><span class="rond">${ic('send')}</span>Famille</button></div>
      <div class="bas"><div class="ligne">${sav(l.s)}<span><b>${SAV[l.s][0]}</b><br><small style="color:#dfe4f5">Extrait à ${mmss(t)} d’une leçon de ${min(l.d)}</small></span></div>
      <button class="gros" data-a="rester:${id}:${t}"><i></i>${ic('play')}<span class="lib">Rester sur la leçon</span></button></div></section>`; }).join('')}</div>`;
  },
  apres() {
    const boite = $('.shorts'), tous = [...boite.children];
    const joue = s => {
      minuteurs.forEach(clearTimeout); minuteurs = [];
      tous.forEach(x => { x.classList.remove('joue', 'choisir'); const j = x.querySelector('.jauge i'); j.style.transition = 'none'; j.style.width = '0'; x.querySelector('.lib').textContent = 'Rester sur la leçon'; });
      s.offsetWidth; s.classList.add('joue');
      const j = s.querySelector('.jauge i'); j.style.transition = `width ${DUREE}ms linear`; j.style.width = '100%';
      minuteurs.push(setTimeout(() => {
        s.classList.add('choisir');
        const lib = s.querySelector('.lib');
        [3, 2, 1].forEach((n, k) => minuteurs.push(setTimeout(() => { lib.textContent = `Rester ? Suivant dans ${n}`; }, k * 1000)));
        minuteurs.push(setTimeout(() => { const n = tous[(+s.dataset.i + 1) % tous.length]; boite.scrollTo({ top: n.offsetTop, behavior: +s.dataset.i + 1 < tous.length ? 'smooth' : 'auto' }); }, 3000));
      }, DUREE));
    };
    obs = new IntersectionObserver(es => es.forEach(x => { if (x.intersectionRatio > .7) joue(x.target); }), { root: boite, threshold: .75 });
    tous.forEach(s => obs.observe(s));
  }
};

/* ---------- feuilles ---------- */
function feuille(html) { const f = $('#feuille'); f.innerHTML = `<div>${html}</div>`; f.hidden = false; }
function fermer() { $('#feuille').hidden = true; }
function bandeau(html, a) {
  const b = $('#bandeau'); b.innerHTML = `<button data-a="${a}">${html}</button>`; b.hidden = false;
  clearTimeout(bandeau.t); bandeau.t = setTimeout(() => { b.hidden = true; }, 4500);
}
const ajoute = (k, m) => { E.msgs[k].push(Object.assign({ h: heure() }, m)); garde(); };
function reponse(k) {
  const de = k === 'famille' ? 'pere' : k, x = 'Reçu. (réponse simulée)';
  setTimeout(() => {
    ajoute(k, { de, x });
    if (vue.n === 'chat' && vue.k === k) { $('#fil').insertAdjacentHTML('beforeend', bulle(E.msgs[k][E.msgs[k].length - 1], k)); $('#fil').scrollTop = 1e6; }
    else { E.nonLu[k] = (E.nonLu[k] || 0) + 1; garde(); bandeau(`${av(de)}<span><b>${GENS[de][0]}</b><br><small>${x}</small></span>`, 'conv:' + k); }
  }, 1600);
}
function lance(id, t) {
  if (lecture.id !== id) { lecture.id = id; lecture.t = t || 0; lecture.audio = false; } else if (t) lecture.t = t;
  lecture.joue = true;
}
/* une notification arrive pendant la première leçon : montre qu'on discute sans arrêter d'écouter */
let prevenu = false;
function previens() {
  if (prevenu) return; prevenu = true;
  setTimeout(() => {
    if (!lecture.id) { prevenu = false; return; }
    ajoute('famille', { de: 'mere', x: 'Tu regardes quoi ?' });
    if (vue.n === 'chat' && vue.k === 'famille') { $('#fil').insertAdjacentHTML('beforeend', bulle(E.msgs.famille[E.msgs.famille.length - 1], 'famille')); $('#fil').scrollTop = 1e6; return; }
    E.nonLu.famille = (E.nonLu.famille || 0) + 1; garde();
    bandeau(`${av('mere')}<span><b>Mère · La famille</b><br><small>Tu regardes quoi ?</small></span>`, 'conv:famille');
  }, 6000);
}

/* ---------- actions ---------- */
const A = {
  onglet: n => aller(n, {}, true),
  retour, fermer,
  lecon: id => { lance(id); aller('lecteur', {}, vue.n === 'fin' || vue.n === 'lecteur'); previens(); },
  ici: id => { lance(id); dessine(); previens(); },
  ouvrir: () => aller('lecteur'),
  rester: (id, t) => { lance(id, +t); aller('lecteur'); },
  jouer: () => { lecture.joue = !lecture.joue; dessine(); },
  couper: () => { lecture.id = null; lecture.joue = false; dessine(); },
  saut: s => { lecture.t = Math.max(0, Math.min(L[lecture.id].d, lecture.t + +s)); dessine(); },
  audio: () => { lecture.audio = !lecture.audio; dessine(); },
  dodo: () => { lecture.dodo = { 0: 15, 15: 30, 30: 60, 60: 0 }[lecture.dodo]; dessine(); },
  discuter: () => aller('chat', { k: 'famille' }),
  conv: k => aller('chat', { k }, vue.n === 'chat'),
  terminer: () => { const id = lecture.id; if (!E.faits.includes(id) && cheminDe(id)) E.faits.push(id); E.carte = 0; E.sues = 0; garde(); lecture.id = null; lecture.joue = false; aller('fin', { id }, true); },
  pratiquer: () => { E.pratique.fait = !E.pratique.fait; garde(); dessine(); },
  clos: () => bandeau(`${ic('lock')}<span><b>Encore fermé</b><br><small>Finis l’étape en cours pour l’ouvrir.</small></span>`, 'fermer'),
  chemins: () => feuille(`<h2>Mes sentiers</h2>${CHEMINS.map(c => { const f = c.pas.filter(p => E.faits.includes(p)).length; return `<button class="option" data-a="chemin:${c.id}"><span class="v img" style="${img(c.im)}"></span><span><b>${esc(c.nom)}</b><small>${f} sur ${c.pas.length}</small><div class="barre"><i style="width:${f / c.pas.length * 100}%"></i></div></span></button>`; }).join('')}`),
  chemin: id => { E.chemin = id; garde(); aller('chemin', {}, true); },
  test: () => aller('test', { q: 0, bon: 0 }),
  rep: n => {
    const Q = QUIZ[E.chemin], q = vue.q, bon = vue.bon + (+n === Q[q][1] ? 1 : 0), fini = q + 1 >= Q.length;
    if (fini) { const T = E.tests[E.chemin] = essaiDe(); if (!prochain(che())) T.apres = bon; else T.avant = bon; garde(); }
    aller('test', { q: q + 1, bon, retour: vue.retour }, true); gele();
  },
  voir: () => {
    const c = CARTES[E.carte]; if (!c || vue.dos) return;
    if (c.t === 'l') { vue.vus = (vue.vus || 0) + 1; if (vue.vus >= 6) vue.dos = true; } else vue.dos = true;
    dessine(); gele();
    const vu = vue.vus && document.querySelectorAll('.points li')[vue.vus - 1]; if (vu) vu.scrollIntoView({ block: 'nearest' });
  },
  note: ok => { E.carte++; E.sues += +ok; garde(); vue.dos = false; vue.vus = 0; dessine(); gele(); },
  recartes: () => { E.carte = 0; E.sues = 0; garde(); dessine(); },
  son: (_, el) => { try { speechSynthesis.cancel(); const u = new SpeechSynthesisUtterance(el.dataset.x); u.lang = 'ar-SA'; u.rate = .8; speechSynthesis.speak(u); } catch (e) { bandeau(`${ic('vol')}<span>Pas de voix arabe sur ce téléphone.</span>`, 'fermer'); } },
  'partager-cartes': () => { ajoute('famille', { de: 'moi', x: 'J’ai fini mes cartes d’aujourd’hui.' }); aller('chat', { k: 'famille' }); reponse('famille'); },
  partager: id => feuille(`<h2>Envoyer à</h2>${[['famille', 'La famille'], ['mere', 'Mère'], ['pere', 'Père'], ['frere', 'Frère']].map(([k, n]) => `<button class="option" data-a="envoyer:${k}:${id}">${k === 'famille' ? '<span class="av ar" style="background:#4a5a8a">ع</span>' : av(k)}<span><b>${n}</b></span>${ic('send')}</button>`).join('')}`),
  envoyer: (k, id) => { fermer(); ajoute(k, { de: 'moi', lecon: id }); bandeau(`${ic('check')}<span><b>Envoyé</b><br><small>Toucher pour voir la conversation</small></span>`, 'conv:' + k); },
  joindre: () => feuille(`<h2>Joindre</h2>${[['lecon', 'play', 'La leçon en cours'], ['photo', 'image', 'Une photo'], ['fichier', 'file', 'Un fichier'], ['lien', 'link', 'Un lien'], ['vocal', 'mic', 'Un message vocal']].map(([k, i, n]) => `<button class="option" data-a="piece:${k}">${ic(i)}<span><b>${n}</b></span></button>`).join('')}`),
  piece: t => {
    const m = { lecon: { lecon: enCours() }, photo: { photo: 'maison' }, fichier: { fichier: 'Exemple.pdf', poids: '1,2 Mo' }, lien: { lien: 'exemple.org/article' }, vocal: { vocal: '0:08' } }[t];
    fermer(); ajoute(vue.k, Object.assign({ de: 'moi' }, m)); dessine(); reponse(vue.k);
  },
  dire: x => { ajoute(vue.k, { de: 'moi', x }); dessine(); reponse(vue.k); },
  sujet: i => { vue.s = +i; vue.q = ''; dessine(); },
  savant: k => { vue.q = SAV[k][0]; vue.s = null; dessine(); },
  micro: () => { $('#q').placeholder = 'Je t’écoute… (simulé)'; setTimeout(() => { if (vue.n === 'chercher') { vue.q = 'ablutions'; vue.s = null; dessine(); } }, 1200); },
  garder: (id, el) => { const i = E.gardes.indexOf(id); if (i < 0) E.gardes.push(id); else E.gardes.splice(i, 1); garde(); el.classList.toggle('a', i < 0); }
};

document.addEventListener('click', ev => {
  if (ev.target.id === 'feuille') return fermer();
  const el = ev.target.closest('[data-a]'); if (!el) return;
  if (el.closest('#bandeau')) $('#bandeau').hidden = true;
  const [a, ...p] = el.dataset.a.split(':');
  if (['voir', 'note', 'rep'].includes(a) && performance.now() < gel) return;
  if (A[a]) A[a](...p, el);
});
document.addEventListener('submit', ev => {
  ev.preventDefault();
  const f = ev.target.dataset.form;
  if (f === 'msg') { const x = $('#msg').value.trim(); if (!x) return; ajoute(vue.k, { de: 'moi', x }); brouillon[vue.k] = ''; dessine(); $('#msg').focus(); reponse(vue.k); }
  if (f === 'prat' && E.pratique) { $('#prat').value = ''; $('#prat').placeholder = 'Gardé sur ton sentier ✓'; $('#prat').blur(); }
  if (f === 'cherche') { vue.q = $('#q').value.trim(); vue.s = null; dessine(); }
});

addEventListener('pagehide', () => { E.lu = lecture.id ? { id: lecture.id, t: lecture.t } : null; garde(); });

/* l'horloge de la leçon (accélérée pour la maquette) et le minuteur de sommeil */
setInterval(() => {
  if (!lecture.joue || !lecture.id) return;
  const l = L[lecture.id];
  lecture.t = Math.min(l.d, lecture.t + 1);
  if (vue.n === 'lecteur') { $('#pl').style.width = lecture.t / l.d * 100 + '%'; $('#pt').textContent = mmss(lecture.t); }
  const b = $('#mini i'); if (b) b.style.width = lecture.t / l.d * 100 + '%';
}, 1000);

if (E.lu && L[E.lu.id]) { lecture.id = E.lu.id; lecture.t = E.lu.t; }
dessine();
})();
