/* Durus, maquette 12 : l'appli entière. Tout est simulé, sans son ni vraie vidéo.
   MiniApp.monter(boite, {couleur, accueil, sentier, menu, idees}, départ) la redessine avec les choix faits. */
const MiniApp = (() => {
'use strict';
const esc = s => String(s).replace(/ ([?!:;»])/g, '\u00a0$1').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const PLUS = {
  Chat: '<path d="M5 5h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-8l-5 4v-4H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z"/>',
  Send: '<path d="M20.500 3.500l-10 10M20.500 3.500l-6.300 17-3.700-7-7-3.700z"/>',
  Prev: '<path d="M18 5.500v13l-10-6.500zM5.500 5v14"/>', Stop: '<rect x="6" y="6" width="12" height="12" rx="2.500" fill="currentColor"/>',
  Moins: '<path d="M4.300 12.500a7.700 7.700 0 1 0 2.500-5.700L4.300 9M4.300 4.500V9h4.500"/>', Plus: '<path d="M19.700 12.500a7.700 7.700 0 1 1-2.500-5.700L19.700 9M19.700 4.500V9h-4.500"/>',
  Gauche: '<path d="M15 5l-7 7 7 7"/>', Films: '<path d="M7 4h10M5 7.500h14"/><rect x="3" y="11" width="18" height="10" rx="2.500"/><path d="M10.500 13.700v4.600l3.800-2.300z" fill="currentColor"/>',
  Casque: '<path d="M4 15v-2.500a8 8 0 0 1 16 0V15"/><rect x="3.500" y="14" width="4.300" height="6.500" rx="1.800"/><rect x="16.200" y="14" width="4.300" height="6.500" rx="1.800"/>',
  Gens: '<circle cx="9" cy="8.500" r="3.500"/><path d="M2.800 19.500c.5-3.700 3-5.700 6.200-5.700s5.700 2 6.200 5.700M15.500 5.300a3.300 3.300 0 0 1 0 6.400M17.500 14.200c2.200.7 3.500 2.500 3.800 5.300"/>',
  Bateau: '<path d="M4 15.500h16l-2.200 4H6.200zM12 4v11.500M12 5l5.500 8H12M9.500 8L7 13h2.500"/>', Ajout: '<path d="M12 5v14M5 12h14"/>',
  Main: '<path d="M8 12V6.500a1.500 1.500 0 0 1 3 0V11M11 10.500v-6a1.500 1.500 0 0 1 3 0v6M14 11V6a1.500 1.500 0 0 1 3 0v8.500c0 4-2.300 6.500-5.700 6.500-3 0-4.600-1.300-6-4l-1.800-3.500c-.8-1.700 1.300-2.800 2.500-1.300L8 14.500"/>',
  Montee: '<path d="M3 19.500L9.500 7l4 7 2.500-4 5 9.500z"/>', Fichier: '<path d="M7 3h7l4 4v14H7zM14 3v4h4"/>', Image: '<rect x="4" y="5" width="16" height="14" rx="2.500"/><path d="M4 16l4.500-4.500 4 4 2.500-2.500 5 5"/>',
};
const ic = n => `<svg class="ic" viewBox="0 0 24 24" aria-hidden="true">${ICONES[n] || PLUS[n]}</svg>`;
/* « a-t-il » ne se coupe pas en fin de ligne */
const nb = s => esc(s).replace(/\S+-t-\S+/g, '<span class="nc">$&</span>');
const EXT = { fawzan: 'jpeg' }, url = n => `url(img/${n}.${EXT[n] || 'webp'})`, img = n => `style="background-image:${url(n)}"`;
const simple = s => s.normalize('NFD').replace(/[\u0300-\u036f\u02bf\u02be]/g, '');
const min = s => s >= 3600 ? `${Math.floor(s / 3600)} h ${String(Math.round(s % 3600 / 60)).padStart(2, '0')}` : s < 60 ? s + ' s' : Math.round(s / 60) + ' min';
const mmss = s => (s >= 3600 ? Math.floor(s / 3600) + ':' + String(Math.floor(s % 3600 / 60)).padStart(2, '0') : Math.floor(s / 60)) + ':' + String(Math.floor(s % 60)).padStart(2, '0');

/* ---------- contenu simulé ---------- */
const IMG = { PRAYER: 'mer', ARABIC: 'plume', AQIDA: 'monts', HADITH: 'livres', FASTING: 'dattes', HAJJ: 'route', HEREAFTER: 'lac', WOMEN: 'maison', FIQH: 'the', TAFSIR: 'lampe' };
const SUJETS = [['Prière', 'tapis', ['priere'], ['PRAYER']], ['Ablutions', 'eau', ['wudu'], []], ['Croyance', 'monts', ['fond'], ['AQIDA', 'HEREAFTER']], ['Arabe', 'plume', ['arabe'], ['ARABIC']], ['Jeûne', 'dattes', [], ['FASTING']], ['Hadiths', 'livres', ['nawawi'], ['HADITH']]];
const GENS = { famille: ['La famille', 'Home', '#2f7d77'], pere: ['Père', 'Sun', '#b26a2e'], mere: ['Mère', 'Crescent', '#7a5aa0'], frere: ['Frère', 'Bateau', '#2d74a6'], moi: ['Toi', 'Leaf', '#3f8a55'] };
const OU = { pere: 3, mere: 2, frere: 1 }; // où chacun en est sur le sentier de la famille
const COMPIL_DE = { fond: 'aqida-1', priere: 'priere-1', arabe: 'arabe-4', nawawi: 'hadith-1' };
const DISQUES = ['dunes-nuit', 'lac-rose', 'mer', 'monts', 'lac-jour', 'dunes'];
const D_CORAN = 40, D_COURT = 30, D_RADIO = 14;
const QUIZ = [['Combien y a-t-il de piliers de la foi ?', 6], ['Combien y a-t-il d’obligations dans les ablutions ?', 6]]; // maquette 11
const IDEES = [
  { k: 'coeur', nom: 'Par cœur', i: 'Repeat', d: 'Tu écoutes, tu répètes, ça enchaîne tout seul.' },
  { k: 'raconte', nom: 'Raconte', i: 'Mic', d: 'Après la leçon, raconte-la à ta famille. On retient mieux.' },
  { k: 'aide', nom: 'Coup de main', i: 'Main', d: 'Une carte trop dure ? Quelqu’un de la famille t’explique.' },
  { k: 'mots', nom: 'Mots à la radio', i: 'Casque', d: 'Tes mots reviennent entre deux leçons. Tu révises sans regarder.' },
  { k: 'pratique', nom: 'Je l’applique', i: 'Leaf', d: 'Tu dis ce que tu vas faire. Demain, Durus te le rappelle.' },
];
const sen = id => SENTIERS.find(s => s.id === id), com = id => COMPILATIONS.find(c => c.id === id);
const duree = c => c.ex.reduce((a, e) => a + e[1], 0), nbSav = c => new Set(c.ex.map(e => e[0])).size;
const fawzan = n => /Fawz/.test(simple(n)) && !/Abd All/.test(simple(n));
const savant = n => `<span class="sav">${fawzan(n) ? `<i ${img('fawzan')}></i>` : ''}${esc(simple(n).replace(/^Cheikh /, ''))}</span>`;
const mots = CARTES.filter(c => c.t === 'mot');

let majFaite = false, boite, cfg, S, topo = 0, fond, vueEl;
const neuf = () => ({
  pile: [{ n: 'jour' }], faits: { fond: 2 }, avance: { 'fond:2': .35 }, mon: 'fond', cartesFaites: false, leconJour: false, file: null, dos: false,
  l: null, son: null, c: { n: 18, t: 0, joue: false, boucle: false, qui: 0, fin: null, coeur: false, ph: 0, pt: 0, tour: 1, verset: 1, suite: 1 }, vus: new Set([1, 67, 78, 87, 112, 113, 114]),
  r: { ch: 0, i: [0, 0, 0, 0], t: 0, joue: false, mot: -1, mt: 0, dodo: 0 }, court: { i: 0, t: 0, joue: true, fin: null }, sujet: null, q: '', feuille: null, voix: null, notif: null, tard: [], pratique: null, maj: null, aMaj: false, test: null, avant: null, anime: false, emporte: 0,
  nonLu: { famille: 2 }, ecrit: null, msgs: {
    famille: [{ de: 'mere', x: 'Salam ! J’ai fini l’étape 2.' }, { de: 'mere', com: 'priere-1' }, { de: 'pere', x: 'On en parle ce soir après le repas ?' }],
    pere: [{ de: 'pere', voix: '0:14' }], mere: [{ de: 'mere', x: 'Tu as fait tes cartes ?' }], frere: [{ de: 'moi', x: 'Tu en es où dans le sentier ?' }, { de: 'frere', fichier: 'Mes notes.pdf' }] },
});
const vue = () => S.pile[S.pile.length - 1];
const idee = k => cfg.idees?.[k] !== false;
const tag = k => cfg.neuf && cfg.idees?.[k] === undefined ? '<em class="neufe">Idée</em>' : '';
const jourFini = () => S.leconJour && S.cartesFaites;
const ici = s => Math.min(S.faits[s.id] || 0, s.pas.length - 1), complet = s => (S.faits[s.id] || 0) >= s.pas.length;
const ONGLETS = { A: ['jour', 'sentier', 'coran', 'shorts', 'famille'], B: ['jour', 'coran', 'famille'] };
const NOMS = { jour: 'Aujourd’hui', sentier: 'Sentier', coran: 'Coran', shorts: 'Shorts', famille: 'Famille' };
const ICO = { jour: 'Sun', sentier: 'Path', coran: 'OpenBook', shorts: 'Short', famille: 'Gens' };

/* ---------- pièces ---------- */
const pastille = n => n ? `<em class="nb">${n}</em>` : '';
const bt = (a, i, t, cls = '') => `<button class="icone ${cls}" data-a="${a}" aria-label="${t}">${ic(i)}</button>`;
const retour = bt('retour', 'Back', 'Retour', 'ret');
const anneau = (f, cls = '') => `<svg class="ann ${cls}" viewBox="0 0 100 100" aria-hidden="true"><circle cx="50" cy="50" r="46"/><circle class="av1" cx="50" cy="50" r="46" pathLength="100" style="stroke-dashoffset:${100 - f * 100}"/></svg>`;
const moi = (k, cls = '') => `<span class="moi ${cls}" style="--c:${GENS[k][2]}">${ic(GENS[k][1])}</span>`;
const court1 = r => esc(r.split(' ').slice(-1)[0].replace(/^A[a-z]+-/, ''));
const mic3 = '<span class="ondes" aria-hidden="true"><i></i><i></i><i></i><i></i><i></i><i></i><i></i></span>';
const tete = (t, g = '', d) => `<header class="tete">${g}<h1>${t}</h1><span class="droite">${d ?? bt('va:chercher', 'Search', 'Chercher')}</span></header>`;
const tuiles = () => cfg.menu === 'B' ? `<div class="duo"><button data-a="va:sentier">${ic('Path')}Sentier</button><button data-a="va:shorts">${ic('Short')}Shorts</button></div>` : '';
const carteCompil = (id, cls = '', titre) => { const c = com(id); return `<button class="compil ${cls}" data-a="compil:${id}" ${img(IMG[c.sujet])}><span class="etq">${ic('Films')}${min(duree(c))}</span><span class="rp">${ic('PlayFilled')}</span><span class="ct"><b>${nb(titre || c.t)}</b><small>${nbSav(c) > 1 ? nbSav(c) + ' savants' : simple(c.ex[0][0]).replace('Cheikh ', '')}</small></span></button>`; };
const blocCompil = () => `<section><div class="lt"><h2>Compilations</h2><button class="lien" data-a="va:compils">Tout voir${ic('Right')}</button></div><div class="defile">${['priere-1', 'aqida-1', 'arabe-4', 'jeune-1'].map(i => carteCompil(i)).join('')}</div></section>`;
const coranBarre = () => { const s = SOURATES[S.c.n - 1]; return `<button class="cbar" ${img('dunes-nuit')} data-a="sourate:${S.c.n}"><span class="rp">${ic('PlayFilled')}</span><span class="t"><small>Coran</small><b>${esc(s[1])}</b></span><span class="ru" lang="ar">${s[0]}</span></button>`; };
const foyer = () => { const f = Math.min(S.faits.fond, 7); return `<div class="foyer">${['moi', 'pere', 'mere', 'frere'].map(k => { const n = k === 'moi' ? f : OU[k], ok = k === 'moi' ? jourFini() : k !== 'frere'; return `<button data-a="${k === 'moi' ? 'va:sentier' : 'va:conv:' + k}" aria-label="${GENS[k][0]}, étape ${n}${ok ? ', journée faite' : ''}"><span class="rnd">${anneau(ok ? 1 : n / 7, ok ? 'vt' : '')}${moi(k)}${ok ? `<em class="okk">${ic('Check')}</em>` : ''}</span><b>${GENS[k][0]}</b></button>`; }).join('')}</div>`; };
const semaine = () => { const j = (new Date().getDay() + 6) % 7; return `<div class="semaine" aria-label="Ta semaine">${'LMMJVSD'.split('').map((l, i) => `<span class="${i === j ? 'ici' : ''} ${i === j || i < j && i !== 1 ? 'ok' : ''}"><i></i>${l}</span>`).join('')}</div>`; };
const pasJour = () => `<div class="pasj">${[['PlayFilled', 'Leçon', S.leconJour, 'reprendre'], ['Words', 'Cartes', S.cartesFaites, 'cartes']].map((p, i) => `<button class="${p[2] ? 'ok' : (i ? S.leconJour : 1) ? 'ici' : ''}" data-a="${p[3]}"><i>${ic(p[2] ? 'Check' : p[0])}</i><b>${p[1]}</b></button>${i ? '' : '<u></u>'}`).join('')}<u></u><span class="${jourFini() ? 'ok' : ''}"><i>${ic(jourFini() ? 'Check' : 'Sun')}</i><b>Fini</b></span></div>`;

/* ---------- écrans : {scene, type: hero | plein | voile | rien, corps, pied, seul: sans onglets, bas: défiler en bas} ---------- */
const E = {};
E.jour = () => {
  if (cfg.accueil === 'B') return E.radio({ chez: 1 });
  const s = sen(S.mon), i = ici(s), p = s.pas[i], jf = jourFini(), ca = S.leconJour && !S.cartesFaites;
  const haut = `<header class="tete"><button class="moib" data-a="feuille:profil" aria-label="Toi">${moi('moi')}</button><span class="droite">${bt('va:radio', 'Casque', 'Écouter la radio', 'verre')}${bt('va:chercher', 'Search', 'Chercher', 'verre')}</span></header>`;
  const milieu = jf ? `<div class="hmil fin1"><h1>Journée complète</h1><p>Le reste est libre.</p>${semaine()}<div class="libre"><button data-a="reprendre"><i ${img(p[3])}>${ic('PlayFilled')}</i>Encore</button><button data-a="sourate:${S.c.n}"><i ${img('dunes-nuit')}>${ic('OpenBook')}</i>Coran</button><button data-a="va:shorts"><i ${img('village')}>${ic('Short')}</i>Shorts</button></div></div>`
    : ca ? `<div class="hmil"><small>Pour ne jamais oublier</small><h1>Tes 5 cartes</h1><button class="geant" data-a="cartes" aria-label="Commencer les cartes">${anneau(.5)}<span>${ic('Words')}</span></button><b>Commencer</b></div>`
    : `<div class="hmil"><small>${s.nom} · étape ${i + 1}</small><h1>${esc(p[0])}</h1>${savant(p[1])}<button class="geant" data-a="reprendre" aria-label="Reprendre la leçon">${anneau(S.avance[s.id + ':' + i] || 0)}<span>${ic('PlayFilled')}</span></button><b>${S.avance[s.id + ':' + i] ? 'Reprendre' : 'Commencer'} · ${min(p[2])}</b></div>`;
  return { scene: jf ? 'lampe' : ca ? 'lac-rose' : p[3], type: 'hero', cl: jf ? 'soir' : '', corps: `<div class="hero">${haut}${tuiles()}${milieu}</div><div class="corps">
    ${jf ? '' : pasJour()}
    ${S.pratique && !S.pratique.fait ? `<div class="prat">${ic('Leaf')}<span><b>Tu voulais l’appliquer</b><small>${mic3} ${S.pratique.d}</small></span><button data-a="pratiquefaite">${ic('Check')}Fait</button></div>` : ''}
    ${S.aMaj ? `<button class="prat maj" data-a="maj:propose">${ic('Star')}<span><b>Mise à jour prête</b><small>Un appui, et c’est fait.</small></span>${ic('Right')}</button>` : ''}
    ${blocCompil()}<section><h2>Ensemble</h2>${foyer()}</section>${coranBarre()}
    ${S.tard.length ? `<section><h2>Plus tard</h2>${S.tard.map((x, k) => `<button class="rang" data-a="tard:${k}"><span class="vig" ${img(x.im)}>${ic('PlayFilled')}</span><span class="txt"><b>${esc(x.t0)}</b><small>${esc(simple(x.qui))}</small></span></button>`).join('')}</section>` : ''}</div>` };
};

/* --- la radio : ça joue, on tourne --- */
const CHAINES = [['Mon sentier', 'Path'], ['Coran', 'OpenBook'], ['Compilations', 'Films'], ['Mes mots', 'Words']];
function radioItem() {
  const r = S.r, i = r.i[r.ch], s = sen(S.mon);
  if (r.ch === 0) { const k = (ici(s) + i) % s.pas.length, p = s.pas[k]; return { im: p[3] === 'plume' || p[3] === 'tapis' ? 'lac' : p[3], t: p[0], qui: p[1], voir: `lecon:${s.id}:${k}` }; }
  if (r.ch === 1) { const n = (S.c.n - 1 + i) % 114; return { im: 'dunes-nuit', ar: SOURATES[n][0], t: SOURATES[n][1], qui: RECITATEURS[S.c.qui], voir: 'sourate:' + (n + 1), coran: 1 }; }
  if (r.ch === 2) { const c = COMPILATIONS[(8 + i) % COMPILATIONS.length]; return { im: 'mer', t: c.t, qui: nbSav(c) > 1 ? nbSav(c) + ' savants' : c.ex[0][0], voir: 'compil:' + c.id }; }
  const c = mots[i % mots.length]; return { im: 'lac-rose', ar: c.ar, mot: 1, t: c.fr, qui: '', voir: 'cartes' };
}
E.radio = (v = {}) => {
  const r = S.r, x = radioItem(), m = r.mot >= 0 ? mots[r.mot % mots.length] : null;
  return { scene: m ? 'lac-rose' : x.im, type: 'plein', seul: !v.chez, corps: `<div class="radio"><header class="tete">${v.chez ? `<button class="moib" data-a="feuille:profil" aria-label="Toi">${moi('moi')}</button>` : bt('retour', 'Down', 'Fermer, le son continue')}<span class="droite">${bt('dodo', 'Crescent', 'Minuteur pour dormir', r.dodo ? 'on' : '')}${bt('va:chercher', 'Search', 'Chercher')}</span></header>
    ${v.chez ? tuiles() : ''}<div class="chn">${bt('chaine:-1', 'Gauche', 'Chaîne d’avant')}<div><b>${CHAINES[r.ch][0]}</b><span>${CHAINES.map((_, k) => `<i class="${k === r.ch ? 'on' : ''}"></i>`).join('')}</span></div>${bt('chaine:1', 'Right', 'Chaîne suivante')}</div>
    <div class="rmil">${m ? `<small>Ton mot</small>${tag('mots')}<div class="ar motr" lang="ar">${m.ar}</div><p>${m.fr}</p>` : `${x.ar ? `<div class="${x.mot ? 'ar motr' : 'ru titr'}" lang="ar">${x.ar}</div>` : ''}<h2>${esc(x.t)}</h2>${x.qui ? savant(x.qui) : ''}`}</div>
    <div class="grandes ${r.joue ? 'va' : ''}" aria-hidden="true">${Array.from({ length: 25 }, (_, i) => `<i style="--h:${(.25 + .75 * Math.abs(Math.sin(i * 1.7) * Math.cos(i * .6))).toFixed(2)};--d:${(i % 7) * -.17}s"></i>`).join('')}</div>
    <div class="rpiste"><i id="av"></i></div>
    <div class="cmd"><button class="lgd" data-a="${x.voir}"><i>${ic(x.coran ? 'OpenBook' : x.mot ? 'Words' : 'Eye')}</i>${x.mot ? 'Cartes' : x.coran ? 'Ouvrir' : 'Regarder'}</button><button class="disque" data-a="radio:joue" aria-label="${r.joue ? 'Pause' : 'Écouter'}">${ic(r.joue ? 'PauseFilled' : 'PlayFilled')}</button><button class="lgd" data-a="radio:suite"><i>${ic('Next')}</i>Suivant</button></div>
    ${v.chez ? `<button class="apres" data-a="${S.leconJour ? S.cartesFaites ? 'va:shorts' : 'cartes' : 'reprendre'}">${ic(S.leconJour ? S.cartesFaites ? 'Check' : 'Words' : 'PlayFilled')}<span>${S.leconJour ? S.cartesFaites ? 'Journée complète' : 'Tes 5 cartes' : 'Regarder ma leçon'}</span>${ic('Right')}</button>${S.pratique && !S.pratique.fait ? `<div class="prat">${ic('Leaf')}<span><b>Tu voulais l’appliquer</b></span><button data-a="pratiquefaite">${ic('Check')}Fait</button></div>` : ''}${S.aMaj ? `<button class="prat maj" data-a="maj:propose">${ic('Star')}<span><b>Mise à jour prête</b></span>${ic('Right')}</button>` : ''}` : `<p class="dodot">${r.dodo ? 'S’arrête dans ' + r.dodo + ' min' : 'Ça continue tout seul'}</p>`}</div>` };
};

/* --- le sentier --- */
const PAS = 122;
E.sentier = () => cfg.sentier === 'B' ? E.livres() : E.montee();
E.montee = () => {
  const s = sen(S.mon), f = S.faits[s.id] || 0, i = ici(s), W = boite.clientWidth || 340, c = COMPIL_DE[s.id], N = [];
  N.push({ k: 'test0' }); if (c) N.push({ k: 'compil' });
  s.pas.forEach((p, j) => N.push({ k: 'pas', j, p })); N.push({ k: 'test1' });
  const H = N.length * PAS + 330, y = n => H - 120 - n * PAS, x = n => (n % 2 ? .27 : .73) * W;
  const etat = o => o.k === 'pas' ? o.j < f ? 'ok' : o.j === f ? 'ici' : 'clos' : o.k === 'test0' ? S.avant !== null || f ? 'ok' : 'ici' : o.k === 'compil' ? 'ok' : complet(s) ? 'ici' : 'clos';
  const seg = N.slice(1).map((o, k) => { const a = [x(k), y(k)], b = [x(k + 1), y(k + 1)], m = (a[1] + b[1]) / 2, fait = etat(o) !== 'clos'; return `<path class="${fait ? 'or' : 'pt'} ${S.anime && o.k === 'pas' && o.j === f ? 'trace' : ''}" pathLength="100" d="M${a[0]} ${a[1]}C${a[0]} ${m} ${b[0]} ${m} ${b[0]} ${b[1]}"/>`; }).join('');
  const nd = N.map((o, n) => {
    const e = etat(o), g = x(n) < W / 2, st = `left:${x(n)}px;top:${y(n)}px`;
    const [a, rond, t, d] = o.k === 'pas' ? [e === 'clos' ? `feuille:etape:${o.j}` : `lecon:${s.id}:${o.j}`, e === 'ici' ? `<i ${img(o.p[3])}></i>${anneau(S.avance[s.id + ':' + o.j] || 0)}<em>${ic('PlayFilled')}</em>` : e === 'ok' ? ic('Check') : o.j + 1, o.p[0], min(o.p[2])]
      : o.k === 'test0' ? ['va:test', ic('Star'), 'Que sais-tu déjà ?', S.avant === null ? '2 questions' : S.avant + ' sur 2'] : o.k === 'test1' ? [e === 'clos' ? 'clos' : 'va:test', ic('Star'), 'Le même test', 'Vois ton progrès'] : [`compil:${c}`, ic('Films'), 'L’essentiel du sentier', min(duree(com(c)))];
    const la = s.id === 'fond' && o.k === 'pas' ? Object.keys(OU).filter(k => OU[k] === o.j) : [];
    return `<button class="noeud ${e} n-${o.k} ${g ? 'g' : 'd'}" style="${st}" data-a="${a}" ${e === 'ici' && o.k !== 'test0' ? 'id="ici"' : ''}><span class="r">${rond}</span><span class="l">${e === 'ici' && o.k === 'pas' ? '<small class="tu">Tu es ici</small>' : ''}<b>${esc(t)}</b><small>${d}</small>${la.length ? `<span class="la">${la.map(k => moi(k, 'mini1')).join('')}</span>` : ''}</span></button>`;
  }).join('');
  return { scene: s.id === 'fond' ? 'monts' : ['priere', 'nawawi'].includes(s.id) ? 'dunes' : 'lac-rose', type: 'plein', cl: 'grimpe', corps: `<div class="mhaut"><button class="pilule" data-a="feuille:sentiers">${cfg.menu === 'B' ? '' : ic('Montee')}<b>${s.nom}</b>${ic('Down')}</button><span>${f} sur ${s.pas.length}</span></div>
    <div class="montee" style="height:${H}px"><div class="sommet"><span>${ic(complet(s) ? 'Check' : 'Lock')}</span><b>${complet(s) ? 'Sentier fini' : 'Au bout'}</b><small>${complet(s) ? 'La suite est ouverte' : 'Tu maîtrises ' + s.nom.replace(/^L/, 'l')}</small></div><svg width="${W}" height="${H}" aria-hidden="true">${seg}</svg>${nd}</div>`,
    pied: complet(s) ? `<button class="plein" data-a="feuille:sentiers">${ic('Path')}Choisir la suite</button>` : `<button class="plein" data-a="grimper">${ic('PlayFilled')}${S.avance[s.id + ':' + i] ? 'Reprendre' : 'Commencer'} · ${min(s.pas[i][2])}</button>`, vers: '#ici' };
};
const livre = (s, cls = '') => { const f = (S.faits[s.id] || 0) / s.pas.length; return `<span class="livre ${cls} ${f >= 1 ? 'dore' : ''}" ${img('cuir-' + s.cuir)}><svg viewBox="0 0 100 146" preserveAspectRatio="none"><rect x="5" y="5" width="90" height="136" rx="5"/><rect class="or" x="5" y="5" width="90" height="136" rx="5" pathLength="100" style="stroke-dashoffset:${100 - f * 100}"/></svg><span class="ru" lang="ar">${s.ar}</span><small>${s.nom}</small></span>`; };
E.livres = () => {
  const s = sen(S.mon), f = S.faits[s.id] || 0, i = ici(s), c = COMPIL_DE[s.id];
  return { scene: 'livres-4', type: 'hero', cl: 'biblio', corps: `<div class="hero">${tete('Sentiers', cfg.menu === 'B' ? retour : '')}<div class="ouvert">${livre(s, 'grand')}<div><small>${f} sur ${s.pas.length}</small><h2>${esc(s.pas[i][0])}</h2>${savant(s.pas[i][1])}<button class="plein" data-a="${complet(s) ? 'va:test' : `lecon:${s.id}:${i}`}">${ic(complet(s) ? 'Star' : 'PlayFilled')}${complet(s) ? 'Test' : 'Reprendre'}</button></div></div></div>
    <div class="corps"><div class="etagere">${SENTIERS.filter(x => x !== s).map(x => `<button data-a="mon:${x.id}" aria-label="${x.nom}">${livre(x)}</button>`).join('')}</div>
    ${c ? carteCompil(c, 'large', 'L’essentiel : ' + com(c).t) : ''}<h2>Étapes</h2>${s.pas.map((p, j) => { const e = j < f ? 'ok' : j === f ? 'ici' : 'clos'; return `<button class="etape ${e}" data-a="${e === 'clos' ? `feuille:etape:${j}` : `lecon:${s.id}:${j}`}"><i>${e === 'ok' ? ic('Check') : e === 'ici' ? ic('PlayFilled') : j + 1}</i><span><b>${esc(p[0])}</b><small>${min(p[2])}</small></span></button>`; }).join('')}</div>` };
};
E.test = () => {
  const t = S.test || (S.test = { i: 0, ok: 0, rep: null, apres: complet(sen(S.mon)) }), q = QUIZ[t.i];
  if (!q) return { scene: 'lac', type: 'plein', seul: 1, corps: `<div class="bravo"><h1>${t.apres && S.avant !== null ? 'Avant, après' : 'C’est noté'}</h1>${t.apres && S.avant !== null ? `<div class="avap"><span><b>${S.avant}</b>avant</span>${ic('Right')}<span class="ok"><b>${t.ok}</b>après</span></div>` : `<div class="avap"><span class="ok"><b>${t.ok}</b>sur ${QUIZ.length}</span></div><p>Tu referas le même test au bout du sentier.</p>`}</div>`, pied: `<button class="plein" data-a="retour">${ic('Path')}Continuer</button>` };
  return { scene: 'lac', type: 'plein', seul: 1, corps: `<header class="tete">${bt('retour', 'Close', 'Fermer')}<span class="barres">${QUIZ.map((_, k) => `<i class="${k <= t.i ? 'on' : ''}"></i>`).join('')}</span><span class="icone"></span></header><div class="quiz"><h1>${nb(q[0])}</h1><div>${[4, 5, 6, 7].map(n => `<button data-a="rep:${n}" class="${t.rep === null ? '' : n === q[1] ? 'juste' : n === t.rep ? 'faux' : 'ote'}">${n}</button>`).join('')}</div></div>`, pied: t.rep === null ? '<button class="discret" data-a="rep:0">Je ne sais pas</button>' : `<button class="plein" data-a="rep:suite">Suivant</button>` };
};

/* --- le Coran --- */
const SAUTS = [1, 20, 40, 60, 80, 100];
E.coran = () => {
  const s = SOURATES[S.c.n - 1];
  return { scene: 'dunes-nuit', type: 'hero', cl: 'cor', corps: `<div class="hero">${tete('Coran')}<div class="recits">${RECITATEURS.map((r, k) => `<button data-a="recit:${k}" class="${k === S.c.qui ? 'on' : ''}" aria-label="${esc(r)}"><i ${img(DISQUES[k])}>${k === S.c.qui ? ic('Check') : ''}</i><small>${court1(r)}</small></button>`).join('')}</div>
    <button class="ccont" data-a="${S.son === 'coran' ? 'va:lecteurcoran' : 'sourate:' + S.c.n}"><span class="disque">${S.son === 'coran' && S.c.joue ? mic3 : ic('PlayFilled')}</span><span><small>Continuer</small><span class="ru" lang="ar">${s[0]}</span><b>${S.c.n} · ${esc(s[1])}</b></span></button></div>
    <div class="corps"><nav class="sauts" aria-label="Aller vite">${SAUTS.map(n => `<button data-a="saut:${n}">${n}</button>`).join('')}</nav><div class="grille">${SOURATES.map((x, k) => `<button data-a="sourate:${k + 1}" id="s${k + 1}" class="${k + 1 === S.c.n ? 'ici' : S.vus.has(k + 1) ? 'vu' : ''}" aria-label="${k + 1}, ${esc(x[1])}"><b>${k + 1}</b><span class="ar" lang="ar">${x[0]}</span><small>${esc(x[1])}</small>${S.vus.has(k + 1) ? `<em>${ic('Check')}</em>` : ''}</button>`).join('')}</div></div>` };
};
E.lecteurcoran = () => {
  const c = S.c, s = SOURATES[c.n - 1], suiv = c.n % 114 + 1, x = SOURATES[suiv - 1], pc = c.coeur;
  return { scene: 'dunes-nuit', type: 'plein', seul: 1, corps: `<div class="lc"><header class="tete">${bt('retour', 'Down', 'Fermer, le son continue')}<button class="pilule" data-a="feuille:recit"><i ${img(DISQUES[c.qui])}></i><b>${court1(RECITATEURS[c.qui])}</b>${ic('Down')}</button>${bt('dodo', 'Crescent', 'Minuteur pour dormir', S.r.dodo ? 'on' : '')}</header>
    <div class="lcm">${pc ? `<div class="phase ${c.ph ? 'toi' : ''}"><span>${c.ph ? ic('Mic') : mic3}${anneau(0, 'gros')}</span><b>${c.ph ? 'À toi' : 'Écoute'}</b><small>Passage ${c.verset} · ${c.tour} sur 3</small></div>` : `<span class="num">${c.n}</span><div class="ru nomsourate" lang="ar">${s[0]}</div>`}<h2>${esc(s[1])}</h2></div>
    <button class="piste" data-a="piste:coran" aria-label="Avancer dans la sourate"><u><i id="av"></i></u></button>
    <div class="cmd"><button data-a="coran:-1" aria-label="Sourate d’avant" ${c.n === 1 ? 'disabled' : ''}>${ic('Prev')}</button><button class="disque" data-a="coran:joue" aria-label="${c.joue ? 'Pause' : 'Écouter'}">${ic(c.joue ? 'PauseFilled' : 'PlayFilled')}</button><button data-a="coran:1" aria-label="Sourate suivante">${ic('Next')}</button></div>
    <div class="deuxo"><button class="${c.boucle ? 'on' : ''}" data-a="coran:boucle" aria-pressed="${c.boucle}">${ic('Repeat')}En boucle</button>${idee('coeur') ? `<button class="${pc ? 'on' : ''}" data-a="coran:coeur" aria-pressed="${pc}">${ic('Heart')}Par cœur${tag('coeur')}</button>` : ''}</div>
    <button class="ensuite ${c.fin ? 'part' : ''}" data-a="coran:suite"><span class="rnd">${anneau(c.fin ? 1 : 0)}<b>${suiv}</b></span><span class="t"><small>${c.boucle ? 'Après la boucle' : c.fin ? 'Ça continue' : c.n > 99 && c.n < 114 ? 'Plus que ' + (114 - c.n) + ' avant la fin' : c.suite > 1 ? c.suite + ' d’affilée · ensuite' : 'Ensuite'}</small><b>${esc(x[1])}</b></span><span class="ru" lang="ar">${x[0]}</span></button>
    <button class="simu" data-a="coran:fin">Maquette : aller à la fin</button></div>` };
};

/* --- les Shorts --- */
E.shorts = () => {
  const c = S.court, k = COURTS[c.i];
  return { scene: k[3], type: 'plein', cl: 'net', corps: `<div class="court"><div class="barres">${COURTS.map((_, i) => `<i class="${i < c.i ? 'on' : ''}">${i === c.i ? '<b id="av"></b>' : ''}</i>`).join('')}</div><header class="tete">${cfg.menu === 'B' ? retour : ''}<h1>Shorts</h1><span class="droite">${bt('va:chercher', 'Search', 'Chercher')}</span></header>
    <button class="centre" data-a="court:joue" aria-label="${c.joue ? 'Pause' : 'Lecture'}">${c.joue ? '' : `<span class="disque">${ic('PlayFilled')}</span>`}</button>
    <div class="cote">${bt('envoyer', 'Gens', 'Envoyer à la famille')}<small>Envoyer</small>${bt('garder', S.tard.some(x => x.t0 === k[0]) ? 'KeepFilled' : 'Keep', 'Plus tard')}<small>Plus tard</small></div>
    <div class="cbas">${savant(k[1])}<h2>${esc(k[0])}</h2><div class="deux"><button class="plein" data-a="rester">${ic('PlayFilled')}<span>Rester<small>${min(k[2])}</small></span></button><button class="suiv" data-a="court:suivant" id="suiv">${anneau(0)}${ic('Down')}<span>Suivant</span></button></div>
    <button class="piste" data-a="piste:court" aria-label="Avancer dans le short"><u><i id="av2"></i></u></button></div></div>` };
};

/* --- les cartes : mise en page « Serré », rien ne bouge entre devant et dos --- */
const carteFond = c => c.t === 'mot' ? c.im === 'plume' ? 'lac-rose' : 'lac' : c.t === 'l' ? 'lac-jour' : c.t === 'h' ? 'dunes' : 'monts';
E.cartes = () => {
  if (!S.file?.length) return { scene: jourFini() ? 'lampe' : 'lac-rose', type: 'plein', cl: 'net soir', seul: 1, corps: `<div class="bravo bas1"><h1>${jourFini() ? 'Journée complète' : 'Cartes finies'}</h1><p>${jourFini() ? 'Ta famille voit ta lumière.' : 'Il reste ta leçon du jour.'}</p>${jourFini() ? semaine() + foyer() : ''}</div>`, pied: `<button class="plein" data-a="onglet:jour">${ic('Check')}Terminer</button>${jourFini() ? '' : `<button class="discret" data-a="reprendre">Voir ma leçon</button>`}` };
  const k = S.file[0], c = CARTES[k], d = S.dos, tot = CARTES.length, reste = new Set(S.file).size, ca = d ? '' : 'cache';
  const haut = c.t === 'mot' ? `<div class="ar motg" lang="ar">${c.ar}</div><p class="sens ${ca}">${c.fr}</p>` : `<div class="quest">${c.q}</div>`;
  const bas = c.t === 'mot' ? `<div class="ar phrase" lang="ar">${c.ph}</div><p class="${ca}">${c.d}</p>` : c.t === 'l' ? `<ol class="${ca}">${c.fr.map(x => `<li>${x}</li>`).join('')}</ol><ol class="ar ${ca}" lang="ar">${c.ar.map(x => `<li>${x}</li>`).join('')}</ol>` : `<p class="rep ${ca}">${c.r}</p><div class="ar phrase cite ${ca}" lang="ar">${c.a}</div>`;
  return { scene: carteFond(c), type: 'voile', seul: 1, corps: `<header class="tete">${bt('retour', 'Close', 'Fermer')}<span class="barres">${CARTES.map((_, i) => `<i class="${i < tot - reste ? 'on' : ''}"></i>`).join('')}</span><button class="icone oreille" data-a="oreille" aria-label="Sans regarder">${ic('EyeOff')}</button></header>
    <div class="serre t-${c.t} ${c.nv ? 'nv' : ''} ${d ? 'dos' : ''}">${c.im ? `<span class="simg" ${img(c.im)}></span>` : '<span class="simg vide"></span>'}<${c.t === 'mot' ? 'button data-a="son:mot" aria-label="Écouter le mot"' : 'div'} class="s1">${c.nv ? '<em class="nvo">Nouveau</em>' : ''}${haut}</${c.t === 'mot' ? 'button' : 'div'}><div class="s2">${bas}${d ? '' : c.t === 'mot' ? '' : `<span class="cachee">${ic('Eye')}</span>`}</div><div class="note ${ca}">${c.n ? `<b>Note</b> ${c.n}` : ''}${c.s ? c.s : ''}</div></div>`,
    pied: `<div class="sonl">${c.t === 'mot' ? `<button class="reecoute" data-a="son:phrase" aria-label="Réécouter la phrase">${ic('Sound')}</button>` : ''}${d && idee('aide') ? `<button class="aideb" data-a="feuille:aide">${ic('Main')}Coup de main${tag('aide')}</button>` : ''}</div>${d ? `<div class="deux"><button class="pale" data-a="note:0">${ic('Undo')}À revoir</button><button class="plein" data-a="note:1">${ic('Check')}Je sais</button></div>` : `<button class="plein" data-a="voir">${ic('Eye')}Voir</button>`}` };
};
E.oreille = () => { const o = S.o, c = mots[o.i % mots.length]; return { scene: 'lac', type: 'plein', cl: 'noir', seul: 1, corps: `<header class="tete">${bt('retour', 'Close', 'Fermer')}<h1></h1><span class="icone"></span></header><button class="oeil" data-a="oreille:sais"><span class="halo p${o.ph}">${ic(['Sound', 'Clock', 'Check'][o.ph])}</span><b>${['Écoute', 'Cherche', 'Je sais'][o.ph]}</b><small class="ar" lang="ar">${o.ph === 2 ? '' : c.ar}</small><small>${o.ph === 2 ? c.fr : ''}</small></button><p class="dodot">Touche n’importe où quand tu sais. Sinon, la carte reviendra.</p>` }; };

/* --- chercher, compilations --- */
E.chercher = () => ({ scene: 'dunes', type: 'rien', seul: 1, corps: `${tete(S.sujet !== null ? SUJETS[S.sujet][0] : 'Chercher', retour, '')}${S.sujet === null ? `<div class="chl"><label class="champ">${ic('Search')}<input id="q" type="search" placeholder="Prière, 18, tawhid…" autocomplete="off" value="${esc(S.q)}"></label><button class="micg" data-a="dicter" aria-label="Chercher avec la voix">${ic('Mic')}</button></div>` : ''}<div id="res">${resultats()}</div>` });
const rang = (a, im, t, s, n) => `<button class="rang" data-a="${a}"><span class="vig ${n ? 'num1' : ''}" ${im ? img(im) : ''}>${n || ic('PlayFilled')}</span><span class="txt"><b>${esc(t)}</b><small>${esc(s)}</small></span></button>`;
function resultats() {
  const m = simple(S.q).toLowerCase().trim(), suj = S.sujet !== null && SUJETS[S.sujet];
  if (!suj && !m) return `<div class="tuiles">${SUJETS.map((x, k) => `<button ${img(x[1])} data-a="sujet:${k}"><b>${x[0]}</b></button>`).join('')}</div>`;
  const a = t => simple(t).toLowerCase().includes(m), r = [];
  SENTIERS.forEach(s => { if (suj ? suj[2].includes(s.id) : a(s.nom)) r.push(rang('mon:' + s.id, s.im, s.nom, 'Sentier · ' + s.pas.length + ' étapes')); });
  COMPILATIONS.forEach(c => { if (suj ? suj[3].includes(c.sujet) : a(c.t)) r.push(rang('compil:' + c.id, IMG[c.sujet], c.t, 'Compilation · ' + min(duree(c)))); });
  SENTIERS.slice(0, 4).forEach(s => s.pas.forEach((p, j) => { if (suj ? suj[2].includes(s.id) : a(p[0])) r.push(rang(`lecon:${s.id}:${j}`, p[3], p[0], simple(p[1]) + ' · ' + min(p[2]))); }));
  SEULES.forEach((p, k) => { if (suj ? suj[1] === p[3] : a(p[0])) r.push(rang('seule:' + k, p[3], p[0], simple(p[1]) + ' · ' + min(p[2]))); });
  if (!suj) SOURATES.forEach((x, k) => { if (r.length < 30 && (a(x[1]) || String(k + 1) === m)) r.push(rang('sourate:' + (k + 1), 'dunes-nuit', x[1], 'Coran', k + 1)); });
  return r.join('') || `<div class="rien">${ic('Search')}<b>Rien trouvé</b></div>`;
}
E.compils = () => ({ scene: 'mer', type: 'rien', seul: 1, corps: `${tete('Compilations', retour)}<div class="pilec">${COMPILATIONS.map(c => carteCompil(c.id, 'large')).join('')}</div>` });

/* --- la famille --- */
E.famille = () => ({ scene: 'maison', type: 'hero', cl: 'fam', corps: `<div class="hero">${tete('Famille', cfg.menu === 'B' ? '' : '')}<div class="ens"><small>Cette semaine, ensemble</small><h2>${esc(SENTIERS[0].pas[2][0])}</h2><div class="ensl"><button class="plein" data-a="ensemble">${ic('PlayFilled')}Regarder ensemble</button></div></div></div><div class="corps">${foyer()}
  ${['famille', 'pere', 'mere', 'frere'].map(k => { const l = S.msgs[k], d = l[l.length - 1]; return `<button class="conv" data-a="va:conv:${k}">${moi(k, 'gd')}<span class="txt"><b>${k === 'famille' ? 'Toute la famille' : GENS[k][0]}</b><small>${d.de === 'moi' ? 'Toi : ' : ''}${d.x ? esc(d.x) : d.voix ? 'Message vocal' : d.fichier ? d.fichier : d.carte ? 'Une carte' : 'Une vidéo'}</small></span>${pastille(S.nonLu[k])}</button>`; }).join('')}</div>` });
const bulle = (m, g) => `<div class="msg ${m.de === 'moi' ? 'moi1' : ''}">${m.de !== 'moi' && g ? moi(m.de, 'pt') : ''}<div class="bu">${m.x ? esc(m.x) : m.voix ? `<button class="vocal" data-a="vocal"><span class="rp">${ic('PlayFilled')}</span>${mic3}<small>${m.voix}</small></button>` : m.fichier ? `<button class="fic" data-a="dire:Ouvert dans le téléphone">${ic(m.fichier.endsWith('.jpg') ? 'Image' : 'Fichier')}${m.fichier}</button>` : m.carte !== undefined ? `<button class="cartem" data-a="cartes"><span class="ar" lang="ar">${CARTES[m.carte].ar && CARTES[m.carte].t === 'mot' ? CARTES[m.carte].ar : ''}</span>${CARTES[m.carte].t === 'mot' ? CARTES[m.carte].fr : CARTES[m.carte].q.replace(/<[^>]+>/g, '')}</button>` : m.lecon ? `<button class="lecm" data-a="lecon:${m.lecon.join(':')}" ${img(sen(m.lecon[0]).pas[m.lecon[1]][3])}><span class="rp">${ic('PlayFilled')}</span><b>${esc(sen(m.lecon[0]).pas[m.lecon[1]][0])}</b></button>` : carteCompil(m.com, 'dansmsg')}${m.merci ? `<em class="merci">${ic('Heart')}</em>` : ''}</div></div>`;
E.conv = v => ({ scene: 'maison', type: 'rien', seul: 1, bas: 1, cl: 'chat', corps: `<div class="fil">${S.msgs[v.id].map(m => bulle(m, v.id === 'famille')).join('')}${S.ecrit === v.id ? `<div class="msg">${moi(v.id === 'famille' ? 'mere' : v.id, 'pt')}<div class="bu tape"><i></i><i></i><i></i></div></div>` : ''}</div>`,
  barre: `<header class="tete convt">${retour}${moi(v.id)}<h1>${v.id === 'famille' ? 'Toute la famille' : GENS[v.id][0]}</h1>${bt('va:radio', 'Casque', 'Écouter en discutant')}</header>`,
  pied: `<div class="vite"><button data-a="mot:${v.id}:Merci !">${ic('Heart')}Merci</button><button data-a="mot:${v.id}:J’ai fini ma leçon.">${ic('Check')}Fini</button><button data-a="mot:${v.id}:On en parle ce soir ?">${ic('Crescent')}Ce soir</button></div><div class="ecrire">${bt('feuille:joindre:' + v.id, 'Ajout', 'Joindre')}<input id="msg" placeholder="Message" autocomplete="off" enterkeyhint="send"><button class="rondbtn" data-a="envoi:${v.id}" aria-label="Parler ou envoyer">${ic('Mic')}</button></div>` });

/* --- le lecteur --- */
E.lecteur = () => {
  const l = S.l, c = l.compil && com(l.compil), s = l.s && sen(l.s);
  if (c && !l.seg) { let t = 0; l.seg = c.ex.map((e, i) => { const o = { i, d: t, q: e }; t += e[1]; return o; }); }
  const k = l.seg ? l.seg.filter(x => x.d <= l.t).pop().i : 0; l.k = k;
  return { scene: l.im, type: 'voile', cl: 'vid', seul: 1, corps: `<div class="ecran" ${img(l.im)}>${bt('retour', 'Down', 'Fermer', 'ferme')}<button class="disque" data-a="film:joue" aria-label="${l.joue ? 'Pause' : 'Lecture'}">${ic(l.joue ? 'PauseFilled' : 'PlayFilled')}</button></div>
    <div class="sous">${l.ens ? `<div class="ensv">${['pere', 'mere', 'moi'].map(k => moi(k, 'mini1')).join('')}<b>Vous regardez ensemble</b></div>` : ''}<h2>${nb(l.t0)}</h2>${savant(c ? c.ex[k][0] : l.qui)}
    ${l.seg ? `<div class="segs">${l.seg.map(x => `<button style="flex:${x.q[1]}" data-a="aller:${x.d}" aria-label="Extrait ${x.i + 1}"><u><i data-seg="${x.i}"></i></u></button>`).join('')}</div>` : `<button class="piste" data-a="piste:film" aria-label="Avancer dans la vidéo"><u><i id="av"></i></u></button>`}
    <div class="temps"><span id="tps"></span><span>${l.seg ? `Extrait ${k + 1} sur ${l.seg.length}` : mmss(l.d)}</span></div>
    ${l.seg ? `<div class="deux"><button class="plein" data-a="resterlong" id="rest">${ic('PlayFilled')}<span>Rester<small>leçon entière</small></span></button><button class="pale" data-a="extrait:1">${ic('Next')}Suivant</button></div>` : `<div class="cmd"><button data-a="film:-10" aria-label="Reculer de 10 secondes">${ic('Moins')}<em>10</em></button><button data-a="film:10" aria-label="Avancer de 10 secondes">${ic('Plus')}<em>10</em></button></div>`}
    <div class="outils"><button data-a="envoyer">${ic('Gens')}Envoyer</button><button data-a="garder">${ic(S.tard.some(x => x.t0 === l.t0) ? 'KeepFilled' : 'Keep')}Plus tard</button><button data-a="ecouter">${ic('Casque')}Écouter</button></div>
    ${s ? `<button class="suivl" data-a="${l.i + 1 < s.pas.length ? 'dire:Elle s’ouvre à la fin de celle-ci' : 'va:sentier'}"><span class="vig" ${img(s.pas[Math.min(l.i + 1, s.pas.length - 1)][3])}>${ic('Lock')}</span><span class="txt"><small>Étape suivante</small><b>${esc(s.pas[l.i + 1]?.[0] || 'Le test')}</b></span></button>` : ''}
    <button class="simu" data-a="film:fin">Maquette : aller à la fin</button></div>` };
};
E.fini = v => {
  const s = v.s && sen(v.s), f = s ? S.faits[s.id] / s.pas.length : 1, suite = s && !complet(s);
  if (!s) return { scene: 'mer', type: 'plein', seul: 1, corps: `<div class="bravo"><span class="gdr">${anneau(1, 'clos1')}${ic('Check')}</span><h1>Tu as tout vu</h1></div>`, pied: `<button class="plein" data-a="va:compils">${ic('Films')}Une autre</button><button class="discret" data-a="retour">Terminer</button>` };
  return { scene: s.pas[Math.min(v.i + 1, s.pas.length - 1)][3], type: 'plein', seul: 1, corps: `<div class="bravo"><span class="gdr">${anneau(f, 'clos1')}<b>${S.faits[s.id]}<small>sur ${s.pas.length}</small></b></span><h1>Étape finie</h1>
    <div class="gestes">${idee('raconte') ? `<button data-a="parler:raconte"><i>${ic('Mic')}</i>Raconte${tag('raconte')}</button>` : ''}${idee('pratique') ? `<button data-a="parler:pratique"><i>${ic('Leaf')}</i>Je l’applique${tag('pratique')}</button>` : ''}</div></div>`,
    pied: `${S.cartesFaites ? suite ? `<button class="plein" data-a="lecon:${s.id}:${ici(s)}">${ic('PlayFilled')}Étape suivante</button>` : `<button class="plein" data-a="onglet:sentier">${ic('Path')}Le sentier</button>` : `<button class="plein" data-a="cartes">${ic('Words')}Tes 5 cartes</button>`}<div class="deux">${!S.cartesFaites && suite ? `<button class="pale" data-a="lecon:${s.id}:${ici(s)}">${ic('Next')}La suite</button>` : ''}<button class="pale" data-a="${S.cartesFaites ? 'onglet:jour' : 'voirsentier'}">${S.cartesFaites ? 'Terminer' : ic('Path') + 'Sentier'}</button></div>` };
};

/* ---------- feuilles et fenêtres ---------- */
const F = {
  recit: () => `<h2>Qui récite ?</h2><div class="rg">${RECITATEURS.map((r, k) => `<button data-a="recit:${k}" class="${k === S.c.qui ? 'on' : ''}"><i ${img(DISQUES[k])}>${k === S.c.qui ? ic('Check') : ''}</i><b>${esc(r)}</b></button>`).join('')}</div>`,
  sentiers: () => `<h2>Quel sentier ?</h2><div class="sg">${SENTIERS.map(s => `<button data-a="mon:${s.id}" ${img(s.im)} class="${s.id === S.mon ? 'on' : ''}"><span class="rnd">${anneau((S.faits[s.id] || 0) / s.pas.length)}<b>${complet(s) ? ic('Check') : S.faits[s.id] || 0}</b></span><span><b>${s.nom}</b><small>${s.pas.length} étapes</small></span></button>`).join('')}</div>`,
  etape: j => { const s = sen(S.mon), i = ici(s); return `<h2>${esc(s.pas[j][0])}</h2><p>Chaque étape prépare la suivante.</p><button class="plein" data-a="lecon:${s.id}:${i}">${ic('PlayFilled')}D’abord l’étape ${i + 1}</button><button class="discret" data-a="lecon:${s.id}:${j}">Ouvrir quand même</button>`; },
  aide: () => `<h2>Qui peut t’aider ?</h2><div class="qui">${['mere', 'pere', 'frere'].map(k => `<button data-a="aide:${k}">${moi(k, 'gd')}<b>${GENS[k][0]}</b></button>`).join('')}</div>`,
  joindre: k => `<h2>Envoyer</h2><div class="qui">${[['PlayFilled', 'Leçon', 'lecon'], ['Films', 'Compilation', 'com'], ['Words', 'Carte', 'carte'], ['Image', 'Photo', 'photo'], ['Fichier', 'Fichier', 'fichier']].map(x => `<button data-a="joint:${k}:${x[2]}"><i>${ic(x[0])}</i><b>${x[1]}</b></button>`).join('')}</div>`,
  profil: () => `<div class="qui1">${moi('moi', 'gd')}<h2>Toi</h2></div><div class="couls"><button data-a="couleur:A" class="${cfg.couleur === 'A' ? 'on' : ''}" ${img('dunes-nuit')}>${ic('Crescent')}Nuit</button><button data-a="couleur:B" class="${cfg.couleur === 'B' ? 'on' : ''}" ${img('lac-jour')}>${ic('Sun')}Jour</button></div>
    <button class="ligne" data-a="emporter">${ic(S.emporte >= 100 ? 'Check' : 'Download')}<span><b>${S.emporte >= 100 ? 'Dans ton téléphone' : 'Emporter mon sentier'}</b><small>Marche sans Internet</small></span></button><button class="ligne" data-a="maj:propose">${ic('Star')}<span><b>Mise à jour</b><small>Revoir la fenêtre</small></span></button>`,
  voix: x => `<div class="enr"><h2>${{ raconte: 'Qu’as-tu retenu ?', pratique: 'Que vas-tu faire ?' }[x] || 'Je t’écoute'}</h2><span class="halo p1">${ic('Mic')}</span>${mic3}<b id="chrono">0:00</b><div class="deux"><button class="pale" data-a="feuille:">Annuler</button><button class="plein" data-a="parle:${x}">${ic(x === 'pratique' ? 'Check' : 'Send')}${x === 'pratique' ? 'Garder' : 'Envoyer'}</button></div></div>`,
};
const feuille = () => { if (!S.feuille) return ''; const [f, a] = S.feuille.split('/'); return `<div class="voileb" data-a="feuille:"><div class="feuille" role="dialog">${F[f](a)}</div></div>`; };
const majf = () => { const m = S.maj; if (!m) return ''; return `<div class="majf nuit" role="dialog" aria-label="Mise à jour"><div class="majim" ${img('dunes')}></div><small class="faux1">simulé</small><div class="majc">${m === 'propose' ? `<span class="etoile">${ic('Star')}</span><h1>Durus est encore meilleure</h1><div class="nvs">${[['OpenBook', 'Le Coran continue seul'], ['Films', 'Plus de compilations'], ['Gens', 'Ta famille dedans']].map(x => `<span><i>${ic(x[0])}</i>${x[1]}</span>`).join('')}</div><button class="plein" data-a="maj:go">${ic('Download')}Mettre à jour</button><p>Un appui. Tu ne perds rien, elle se rouvre seule.</p><button class="discret" data-a="maj:tard">Plus tard</button>` : m === 'cours' ? `<span class="gdr">${anneau(0, 'majr')}<b id="majp">0</b></span><h1>Presque prêt</h1><p>Rien à faire.</p>` : `<span class="gdr">${anneau(1, 'clos1')}${ic('Check')}</span><h1>C’est prêt</h1><button class="plein" data-a="maj:fin">${ic('PlayFilled')}Découvrir</button>`}</div></div>`; };

/* ---------- dessin : le paysage reste en place, seul le contenu change ---------- */
/* le jour, les paysages de nuit laissent la place à des paysages clairs */
const CLAIR = { pic: 'lac-jour', monts: 'lac-jour', mer: 'lac-jour', lac: 'lac-jour', dunes: 'lac-jour', eau: 'lac-jour', pierres: 'lac-jour', route: 'lac-jour', tapis: 'lac-jour', plume: 'lac-jour', 'lac-rose': 'lac-rose', 'dunes-nuit': 'lac-rose' };
let derniere = '', sceneN = '';
function scene(n) {
  if (n === sceneN) return; sceneN = n;
  const d = document.createElement('i'); d.style.backgroundImage = url(n); fond.append(d);
  requestAnimationFrame(() => requestAnimationFrame(() => d.classList.add('la1')));
  setTimeout(() => { while (fond.children.length > 1 && fond.lastElementChild !== fond.firstElementChild) fond.firstElementChild.remove(); }, 900);
}
function dessine(garde = true) {
  if (!boite) return;
  const v = vue(), r = E[v.n](v), cle = JSON.stringify(v), z0 = vueEl.querySelector('.zone'), meme = garde && cle === derniere, y = meme && z0 ? z0.scrollTop : 0;
  const x0 = vueEl.querySelector('.defile'), xs = meme && x0 ? x0.scrollLeft : 0, msg = meme ? vueEl.querySelector('#msg')?.value || '' : '';
  const af = meme && ['q', 'msg'].includes(document.activeElement?.id) && document.activeElement.id, change = cle !== derniere; derniere = cle;
  const app = boite.querySelector('.app');
  const sombre = r.type === 'plein' && /\b(net|noir)\b/.test(r.cl || ''), jour = cfg.couleur === 'B' && !sombre;
  app.className = `app ${jour ? 'jour' : 'nuit'} ty-${r.type} ${r.cl || ''}`;
  const clair = jour && (r.type === 'hero' || r.type === 'plein') && CLAIR[r.scene]; app.classList.toggle('clair', !!clair);
  app.scrollTo(0, 0); vueEl.scrollTo(0, 0);
  scene(clair || r.scene); fond.style.transform = '';
  const actif = [...S.pile].reverse().map(p => p.n).find(n => ONGLETS[cfg.menu].includes(n)) || 'jour';
  const c = S.c, so = SOURATES[c.n - 1], ri = S.son === 'radio' && radioItem();
  const mini = S.son && !['lecteurcoran', 'radio', 'lecteur', 'shorts', 'cartes', 'oreille', 'fini', 'test'].includes(v.n) && !(v.n === 'jour' && cfg.accueil === 'B' && S.son === 'radio') ? `<div class="mini"><button class="t" data-a="${S.son === 'coran' ? 'va:lecteurcoran' : 'va:radio'}"><i ${img(S.son === 'coran' ? 'dunes-nuit' : ri.im)}></i><span><b>${esc(S.son === 'coran' ? so[1] : ri.t)}</b><small>${S.son === 'coran' ? 'Coran' : 'Radio'}</small></span></button><button data-a="mini:joue" aria-label="${(S.son === 'coran' ? c : S.r).joue ? 'Pause' : 'Écouter'}">${ic((S.son === 'coran' ? c : S.r).joue ? 'PauseFilled' : 'PlayFilled')}</button><button data-a="mini:stop" aria-label="Arrêter">${ic('Close')}</button></div>` : '';
  vueEl.innerHTML = `<div class="etat"><span>${new Date().toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' })}</span><span>maquette</span></div>${r.barre || ''}${r.barre ? mini : ''}
    <div class="zone ${change ? 'entre' : ''}">${r.corps}</div>${r.pied ? `<div class="pied">${r.pied}</div>` : ''}${r.barre ? '' : mini}
    ${r.seul ? '' : `<nav class="onglets m${cfg.menu}">${ONGLETS[cfg.menu].map(n => `<button data-a="onglet:${n}" class="${n === actif ? 'a' : ''}" ${n === actif ? 'aria-current="page"' : ''}><i>${ic(ICO[n])}</i><span>${NOMS[n]}</span>${n === 'famille' ? pastille(S.nonLu.famille) : ''}</button>`).join('')}</nav>`}
    ${feuille()}${S.notif ? `<button class="notif" data-a="${S.notif.a}">${moi(S.notif.qui)}<span><b>${GENS[S.notif.qui][0]}</b><small>${S.notif.t}</small></span></button>` : ''}${majf()}<div class="dit" role="status" hidden></div>`;
  const z = vueEl.querySelector('.zone'); z.scrollTop = r.bas ? z.scrollHeight : y;
  if (r.vers && !meme) { const e = z.querySelector(r.vers); if (e) z.scrollTop = e.offsetTop + (e.offsetParent === z ? 0 : e.offsetParent.offsetTop) - z.clientHeight * .56; }
  z.addEventListener('scroll', () => { if (r.type !== 'rien') fond.style.transform = `translateY(${-Math.min(r.type === 'hero' ? z.scrollTop * .35 : z.scrollTop * .03, 260)}px)`; }, { passive: true }); z.dispatchEvent(new Event('scroll'));
  const x2 = vueEl.querySelector('.defile'); if (x2) x2.scrollLeft = xs;
  if (msg) { q$('#msg').value = msg; q$('.rondbtn').innerHTML = ic('Send'); }
  if (af) q$('#' + af)?.focus({ preventScroll: true });
  S.anime = false; avance();
}
const q$ = s => boite.querySelector(s);
let tDit = 0, dernierDit = '';
function dire(t) { dernierDit = t; const d = q$('.dit'); if (!d) return; d.textContent = t; d.hidden = false; clearTimeout(tDit); tDit = setTimeout(() => { const e = q$('.dit'); if (e) e.hidden = true; }, 2400); }
function quitter(vers) { if (S.l) S.l.joue = false; S.court.joue = vers === 'shorts'; if (vers === 'shorts') { S.court.fin = null; if (S.court.t >= D_COURT) S.court.t = 0; } if (['lecteur', 'shorts', 'cartes', 'oreille'].includes(vers)) S.c.joue = S.r.joue = false; S.feuille = null; if (vers !== 'test') S.test = null; }
function aller(v) { quitter(v.n); S.pile.push(v); dessine(false); }
/* met à jour les barres sans tout redessiner */
const larg = (s, f) => { const e = q$(s); if (e) e.style.width = Math.min(1, Math.max(0, f)) * 100 + '%'; }, tourne = (s, f) => { const e = q$(s); if (e) e.style.strokeDashoffset = 100 - f * 100; };
function avance() {
  const n = vue().n, c = S.c;
  if (n === 'lecteurcoran') { larg('#av', c.t / D_CORAN); if (c.fin !== null) tourne('.ensuite .av1', c.fin / 3); if (c.coeur) tourne('.phase .av1', c.pt / 3); }
  if (n === 'radio' || n === 'jour' && cfg.accueil === 'B') larg('#av', S.r.mot >= 0 ? 1 : S.r.t / D_RADIO);
  if (n === 'shorts') { larg('#av', S.court.t / D_COURT); larg('#av2', S.court.t / D_COURT); tourne('#suiv .av1', S.court.fin === null ? 0 : S.court.fin / 3); q$('#suiv').classList.toggle('compte', S.court.fin !== null); }
  if (n === 'lecteur') { const l = S.l; larg('#av', l.t / l.d); if (l.seg) { l.seg.forEach(x => larg(`[data-seg="${x.i}"]`, (l.t - x.d) / x.q[1])); const s = l.seg[l.k]; q$('#rest')?.classList.toggle('presse', s.d + s.q[1] - l.t < 4); } q$('#tps').textContent = mmss(l.t); }
  if (S.maj === 'cours') { tourne('.majr .av1', S.majt); q$('#majp').textContent = Math.round(S.majt * 100); }
  if (S.voix !== null && q$('#chrono')) q$('#chrono').textContent = mmss(S.voix);
}
function sourate(n) { S.c.suite = S.vus.has(S.c.n) && n === S.c.n % 114 + 1 ? S.c.suite + 1 : 1; Object.assign(S.c, { n, t: 0, joue: true, fin: null, ph: 0, pt: 0, tour: 1, verset: 1 }); S.son = 'coran'; S.r.joue = false; if (S.l) S.l.joue = false; }
function finSourate() { S.c.t = 0; S.vus.add(S.c.n); if (S.c.boucle) return dire('Elle recommence'); S.c.fin = 3; }
function ouvreFilm(o) { quitter('lecteur'); if (vue().n === 'lecteur' || vue().n === 'fini') S.pile.pop(); S.son = null; S.l = { joue: true, t: 0, ...o }; S.pile.push({ n: 'lecteur' }); dessine(false); }
function finFilm() {
  const l = S.l; l.joue = false; S.pile.pop();
  if (l.s) { const f = S.faits[l.s] || 0; if (l.i === f) S.faits[l.s] = f + 1; delete S.avance[l.s + ':' + l.i]; S.leconJour = true; S.anime = true; S.pile.push({ n: 'fini', s: l.s, i: l.i }); } else S.pile.push({ n: 'fini' });
  S.l = null; dessine(false);
}
function court(d) { S.court = { i: (S.court.i + d + COURTS.length) % COURTS.length, t: 0, joue: true, fin: null }; }
function repond(k, m, ms = 1400) { const st = S; S.ecrit = k; setTimeout(() => { if (S !== st) return; S.ecrit = null; S.msgs[k].push(m); if (vue().n === 'conv' && vue().id === k) return dessine(); S.nonLu[k] = (S.nonLu[k] || 0) + 1; S.notif = { qui: m.de, t: m.voix ? 'T’a répondu avec sa voix' : m.x, a: 'va:conv:' + k }; dessine(); setTimeout(() => { if (S === st) { S.notif = null; q$('.notif')?.remove(); } }, 3500); }, ms); }
function radioSuite(d = 1) { const r = S.r; if (r.mot >= 0) r.mot = -1; else r.i[r.ch] = Math.max(0, r.i[r.ch] + d); r.t = 0; }

const A = {
  onglet(n) { quitter(n); S.pile = [{ n }]; S.sujet = null; S.q = ''; dessine(false); },
  va(n, id) {
    S.notif = null; if (n === 'conv') delete S.nonLu[id];
    if (n !== 'chercher') S.sujet = null;
    if (ONGLETS[cfg.menu].includes(n)) return A.onglet(n);
    if (n === 'radio') { S.c.joue = false; if (S.son !== 'radio') S.r.joue = true; S.son = 'radio'; }
    if (n === 'compils' && vue().n === 'fini') S.pile.pop();
    aller(id ? { n, id } : { n }); if (n === 'radio') { S.r.joue = true; dessine(); }
  },
  retour() {
    if (vue().n === 'chercher' && S.sujet !== null) { S.sujet = null; return dessine(false); }
    const l = S.l; if (vue().n === 'lecteur' && l) { if (l.s) S.avance[l.s + ':' + l.i] = Math.min(.97, l.t / l.d); S.l = null; }
    if (S.pile.length > 1) S.pile.pop(); else S.pile = [{ n: 'jour' }]; quitter(vue().n); if (vue().n === 'lecteur') S.pile.pop(); dessine(false);
  },
  reprendre() { const s = sen(S.mon), f = complet(s) ? SENTIERS.find(x => !complet(x)) || s : s; S.mon = f.id; A.lecon(f.id, ici(f)); },
  grimper() { // il défile jusqu'à l'étape, elle brille, puis elle s'ouvre
    const z = q$('.zone'), e = q$('#ici'), s = sen(S.mon), i = ici(s), st = S; z.scrollTo({ top: e.offsetTop + e.offsetParent.offsetTop - z.clientHeight * .5, behavior: 'smooth' }); e.classList.add('brille'); setTimeout(() => { if (S === st && vue().n === 'sentier') A.lecon(s.id, i); }, 800);
  },
  mon(id) { S.mon = id; S.feuille = null; S.pile = S.pile.filter(p => p.n !== 'chercher'); if (!S.pile.length) S.pile = [{ n: 'jour' }]; if (vue().n !== 'sentier') { if (ONGLETS[cfg.menu].includes('sentier')) S.pile = [{ n: 'sentier' }]; else S.pile.push({ n: 'sentier' }); } dessine(false); },
  lecon(id, i) { const s = sen(id), p = s.pas[+i]; S.mon = id; ouvreFilm({ s: id, i: +i, t0: p[0], qui: p[1], d: p[2], im: p[3], t: (S.avance[id + ':' + i] || 0) * p[2] }); },
  seule(k) { const p = SEULES[k]; ouvreFilm({ t0: p[0], qui: p[1], d: p[2], im: p[3] }); },
  compil(id) { const c = com(id); ouvreFilm({ compil: id, t0: c.t, d: duree(c), im: IMG[c.sujet] }); },
  tard(k) { const x = S.tard[k]; ouvreFilm({ t0: x.t0, qui: x.qui, d: x.d, im: x.im }); },
  ensemble() { A.lecon('fond', 2); S.l.ens = 1; dessine(); },
  film(x) { const l = S.l; if (x === 'joue') { l.joue = !l.joue; return dessine(); } if (x === 'fin') return finFilm(); l.t = Math.max(0, Math.min(l.d - 1, l.t + +x)); avance(); },
  aller(t) { S.l.t = +t; dessine(); },
  extrait(d) { const l = S.l, x = l.seg[l.k + +d]; if (!x) return finFilm(); l.t = x.d; l.im = ['mer', 'dunes', 'lac-rose', 'monts', 'lac', 'dunes-nuit'][x.i % 6]; dessine(); },
  resterlong() { const l = S.l, x = l.seg[l.k]; S.l = { t0: l.t0, qui: x.q[0], im: l.im, d: 2700, t: 600 + l.t - x.d, joue: true }; dessine(); dire('Tu restes, au même moment'); },
  ecouter() { const l = S.l; S.pile.pop(); if (l.s) { S.avance[l.s + ':' + l.i] = Math.min(.97, l.t / l.d); S.mon = l.s; S.r.ch = 0; S.r.i[0] = Math.max(0, l.i - ici(sen(l.s))); } else { S.r.ch = 2; const k = COMPILATIONS.findIndex(c => c.id === l.compil); if (k >= 0) S.r.i[2] = (k - 8 + COMPILATIONS.length) % COMPILATIONS.length; } S.r.t = 0; S.l = null; S.son = 'radio'; S.r.joue = true; if (cfg.accueil === 'B') S.pile = [{ n: 'jour' }]; else S.pile.push({ n: 'radio' }); dessine(false); },
  envoyer() { const l = vue().n === 'shorts' ? null : S.l; S.msgs.famille.push({ de: 'moi', ...(l?.compil ? { com: l.compil } : l?.s ? { lecon: [l.s, l.i] } : { x: 'À regarder : ' + (l ? l.t0 : COURTS[S.court.i][0]) }) }); dire('Envoyé à la famille'); repond('famille', { de: 'pere', x: 'Merci ! Je la regarde ce soir.' }, 2600); },
  garder() { const k = COURTS[S.court.i], x = vue().n === 'shorts' ? { t0: k[0], qui: k[1], im: k[3], d: k[2] } : { t0: S.l.t0, qui: S.l.qui || 'Compilation', im: S.l.im, d: S.l.d }, i = S.tard.findIndex(y => y.t0 === x.t0); i < 0 ? S.tard.push(x) : S.tard.splice(i, 1); dessine(); dire(i < 0 ? 'Gardée dans Aujourd’hui' : 'Retirée'); },
  voirsentier() { S.anime = true; const a = S.anime; quitter('sentier'); S.pile = cfg.menu === 'B' ? [{ n: 'jour' }, { n: 'sentier' }] : [{ n: 'sentier' }]; S.anime = a; dessine(false); },
  clos() { dire('Il s’ouvre au bout du sentier'); }, dire(t) { dire(t); },
  rep(x) { const t = S.test; if (x === 'suite') { t.i++; t.rep = null; if (t.i >= QUIZ.length && !t.apres) S.avant = t.ok; } else { t.rep = +x; if (+x === QUIZ[t.i][1]) t.ok++; } dessine(); },
  sourate(n) { S.feuille = null; const nv = S.c.n !== +n || S.son !== 'coran'; if (nv) sourate(+n); else S.c.joue = true; if (vue().n !== 'lecteurcoran') S.pile.push({ n: 'lecteurcoran' }); dessine(false); },
  coran(x) {
    const c = S.c; S.son = 'coran';
    if (x === 'joue') c.joue = !c.joue; else if (x === 'boucle') { c.boucle = !c.boucle; c.fin = null; } else if (x === 'coeur') { c.coeur = !c.coeur; Object.assign(c, { ph: 0, pt: 0, tour: 1, verset: 1, fin: null, joue: true }); }
    else if (x === 'fin') { c.coeur = false; c.joue = true; finSourate(); } else if (x === 'suite') sourate(c.n % 114 + 1); else sourate(x === '1' ? c.n % 114 + 1 : Math.max(1, c.n + +x));
    dessine(); if (x === 'fin' && c.boucle) dire('Elle recommence');
  },
  saut(n) { const z = q$('.zone'), e = q$('#s' + n), f = q$('.sauts'); z.scrollTo({ top: z.scrollTop + e.getBoundingClientRect().top - z.getBoundingClientRect().top - f.offsetHeight - 12 }); boite.querySelectorAll('.sauts button').forEach(b => b.classList.toggle('on', b.dataset.a === 'saut:' + n)); },
  recit(k) { S.c.qui = +k; S.feuille = null; dessine(); dire(RECITATEURS[k]); },
  dodo() { const l = [0, 15, 30, 60]; S.r.dodo = l[(l.indexOf(S.r.dodo) + 1) % 4]; dessine(); dire(S.r.dodo ? 'Le son s’arrête dans ' + S.r.dodo + ' min' : 'Minuteur retiré'); },
  chaine(d) { const r = S.r; r.ch = (r.ch + +d + CHAINES.length) % CHAINES.length; r.t = 0; r.mot = -1; r.joue = true; S.son = 'radio'; S.c.joue = false; dessine(); },
  radio(x) { const r = S.r; S.son = 'radio'; S.c.joue = false; if (x === 'joue') r.joue = !r.joue; else { radioSuite(); r.joue = true; } dessine(); },
  mini(x) { const o = S.son === 'coran' ? S.c : S.r; if (x === 'joue') o.joue = !o.joue; else { o.joue = false; S.c.fin = null; S.son = null; } dessine(); },
  court(x) { const c = S.court; if (x === 'suivant') { court(1); return dessine(false); } if (c.fin !== null) { c.fin = null; c.joue = false; } else { if (c.t >= D_COURT) c.t = 0; c.joue = !c.joue; } dessine(); },
  rester() { const k = COURTS[S.court.i]; ouvreFilm({ t0: k[0], qui: k[1], im: k[3], d: k[2], t: Math.min(k[2] - 5, k[4] + S.court.t) }); dire('Tu restes, au même moment'); },
  cartes() { if (vue().n === 'fini') S.pile.pop(); S.file = CARTES.map((_, i) => i); S.dos = false; S.son = null; aller({ n: 'cartes' }); },
  voir() { S.dos = true; dessine(); A.son('phrase'); },
  son(x) { const b = q$(x === 'mot' ? '.motg' : '.reecoute'); if (!b) return; b.classList.remove('bat'); void b.offsetWidth; b.classList.add('bat'); },
  note(x) { const k = S.file.shift(); if (x === '0') S.file.push(k); S.dos = false; if (!S.file.length) S.cartesFaites = true; dessine(!S.file.length ? false : true); q$('.serre')?.classList.add('glisse'); },
  oreille(x) { if (x === 'sais') { if (S.o.ph !== 2) { S.o.ph = 2; S.o.t = 0; return dessine(); } S.o = { i: S.o.i + 1, ph: 0, t: 0 }; return dessine(); } S.o = { i: 0, ph: 0, t: 0 }; aller({ n: 'oreille' }); },
  aide(k) { S.feuille = null; const c = S.file[0]; S.msgs[k].push({ de: 'moi', carte: c }); dessine(); dire('Demandé à ' + GENS[k][0].toLowerCase()); repond(k, { de: k, voix: '0:12' }, 2600); },
  sujet(k) { S.sujet = +k; dessine(false); },
  dicter() { const b = q$('.micg'), st = S; b.classList.add('ecoute'); q$('#q').placeholder = 'Je t’écoute…'; setTimeout(() => { if (S === st && vue().n === 'chercher') { S.q = 'prière'; dessine(); } }, 1500); },
  mot(k, ...x) { S.msgs[k].push({ de: 'moi', x: x.join(':') }); repond(k, { de: k === 'famille' ? 'mere' : k, x: 'Avec plaisir !' }); dessine(); },
  envoi(k) { const c = q$('#msg'), x = c.value.trim(); if (!x) return A.parler('conv,' + k); c.value = ''; S.msgs[k].push({ de: 'moi', x }); repond(k, { de: k === 'famille' ? 'mere' : k, x: 'Bien reçu, merci !' }); dessine(); q$('#msg').focus({ preventScroll: true }); },
  joint(k, t) { S.feuille = null; const s = sen(S.mon); S.msgs[k].push({ de: 'moi', ...{ lecon: { lecon: [s.id, ici(s)] }, com: { com: 'priere-1' }, carte: { carte: 0 }, photo: { fichier: 'Photo.jpg' }, fichier: { fichier: 'Notes.pdf' } }[t] }); repond(k, { de: k === 'famille' ? 'pere' : k, x: 'Merci !' }); dessine(); },
  vocal() { document.activeElement?.blur?.(); boite.querySelectorAll('.vocal').forEach(b => b.classList.toggle('va', !b.classList.contains('va'))); dire('Maquette, sans son'); },
  parler(x) { S.voix = 0; S.feuille = 'voix/' + x; S.c.joue = S.r.joue = false; dessine(); },
  parle(x) {
    const d = mmss(Math.max(1, S.voix)); S.voix = null; S.feuille = null;
    if (x === 'pratique') { S.pratique = { d, fait: false }; dessine(); return dire('Gardé dans Aujourd’hui'); }
    if (x === 'raconte') { const v = vue(); S.msgs.famille.push({ de: 'moi', lecon: [v.s, v.i] }, { de: 'moi', voix: d }); dessine(); dire('Envoyé à la famille'); return repond('famille', { de: 'mere', x: 'Très clair, merci !' }, 2400); }
    const k = x.split(',')[1]; S.msgs[k].push({ de: 'moi', voix: d }); repond(k, { de: k === 'famille' ? 'mere' : k, x: 'Merci, je t’écoute.' }); dessine();
  },
  pratiquefaite() { S.pratique.fait = true; dessine(); dire('Bien. La science se vit.'); },
  feuille(x, a) { S.feuille = x ? a !== undefined ? x + '/' + a : x : null; S.voix = null; dessine(); },
  couleur(x) { cfg.couleur = x; dessine(); boite.dispatchEvent(new CustomEvent('couleur', { detail: x, bubbles: true })); },
  emporter() { S.emporte = 1; const st = S, e = q$('[data-a="emporter"]'); e.classList.add('charge'); setTimeout(() => { if (S !== st) return; S.emporte = 100; if (S.feuille === 'profil') dessine(); dire('Prêt sans Internet'); }, 1600); },
  maj(x) { S.feuille = null; if (x === 'propose') S.maj = 'propose'; else if (x === 'go') { S.maj = 'cours'; S.majt = 0; } else { if (x === 'fin') majFaite = true; S.aMaj = x === 'tard'; S.maj = null; if (x === 'fin') { S.pile = [{ n: 'jour' }]; } } dessine(x !== 'fin'); if (x === 'tard') dire('Elle te sera proposée à la prochaine ouverture'); },
};
function piste(quoi, ev, b) {
  const r = b.getBoundingClientRect(), f = ev.detail === 0 ? .5 : Math.min(1, Math.max(0, (ev.clientX - r.left) / r.width));
  if (quoi === 'coran') { S.c.t = f * D_CORAN; S.c.fin = null; } else if (quoi === 'court') { S.court.t = f * D_COURT; S.court.fin = null; S.court.joue = true; } else S.l.t = f * S.l.d;
  avance();
}
function tick() {
  const m = performance.now(), dt = topo ? Math.min(1, (m - topo) / 1000) : 0; topo = m;
  if (!boite || !S || document.hidden) return;
  if (S.maj === 'cours') { S.majt += dt / 3; if (S.majt >= 1) { S.maj = 'fini'; return dessine(); } return avance(); }
  if (S.voix !== null) { S.voix += dt; return avance(); }
  const c = S.c, r = S.r, k = S.court, n = vue().n;
  if (S.son === 'coran' && c.joue) {
    if (c.fin !== null) { c.fin -= dt; if (c.fin <= 0) { sourate(c.n % 114 + 1); return dessine(); } }
    else if (c.coeur) { c.pt += dt; if (c.pt >= 3) { c.pt = 0; if (c.ph) { c.ph = 0; if (++c.tour > 3) { c.tour = 1; c.verset++; } } else c.ph = 1; if (n === 'lecteurcoran') return dessine(); } }
    else { c.t += dt; if (c.t >= D_CORAN) { finSourate(); return dessine(); } }
  }
  if (S.son === 'radio' && r.joue) { r.t += dt; const lim = r.mot >= 0 ? 5 : r.ch === 3 ? 6 : D_RADIO; if (r.t >= lim) { if (r.mot >= 0) { r.mot = -1; r.i[r.ch]++; } else if (idee('mots') && (r.ch === 0 || r.ch === 2)) r.mot = r.i[r.ch]; else r.i[r.ch]++; r.t = 0; if (!['conv', 'chercher'].includes(n)) return dessine(); } }
  if (n === 'shorts') { if (k.fin !== null) { k.fin -= dt; if (k.fin <= 0) { court(1); return dessine(false); } } else if (k.joue) { k.t += dt; if (k.t >= D_COURT) { k.t = D_COURT; k.fin = 3; } } }
  if (n === 'oreille') { const o = S.o; o.t += dt; if (o.t > [2.2, 3, 2.6][o.ph]) { o.t = 0; if (++o.ph > 2) { o.ph = 0; o.i++; } return dessine(); } }
  const l = S.l;
  if (l && l.joue && n === 'lecteur') { l.t += dt; if (l.t >= l.d) return finFilm(); if (l.seg && l.seg.filter(x => x.d <= l.t).pop().i !== l.k) return dessine(); }
  avance();
}
setInterval(tick, 200);

function brancher(b) {
  b.innerHTML = '<div class="app"><div class="fond"></div><div class="brume"></div><div class="vue"></div></div>'; fond = b.querySelector('.fond'); vueEl = b.querySelector('.vue'); sceneN = '';
  let gx = 0, gy = 0, glisse = 0;
  b.addEventListener('touchstart', e => { gx = e.touches[0].clientX; gy = e.touches[0].clientY; }, { passive: true });
  b.addEventListener('touchend', e => { // Shorts : on glisse vers le haut ; radio : on tourne la chaîne
    if (S.feuille || S.maj) return; const dx = e.changedTouches[0].clientX - gx, dy = e.changedTouches[0].clientY - gy, n = vue().n;
    if (n === 'shorts' && Math.abs(dy) > 60 && Math.abs(dy) > Math.abs(dx)) { glisse = Date.now(); court(dy < 0 ? 1 : -1); dessine(false); }
    if ((n === 'radio' || n === 'jour' && cfg.accueil === 'B') && Math.abs(dx) > 60 && Math.abs(dx) > Math.abs(dy)) { glisse = Date.now(); A.chaine(dx < 0 ? 1 : -1); }
  }, { passive: true });
  b.addEventListener('click', ev => {
    const e = ev.target.closest('[data-a]'); if (!e || !b.contains(e) || Date.now() - glisse < 350) return;
    if (e.classList.contains('voileb') && ev.target !== e) return;
    const [f, ...a] = e.dataset.a.split(':');
    if (f === 'piste') return piste(a[0], ev, e);
    A[f](...a);
  });
  b.addEventListener('input', ev => {
    if (ev.target.id === 'q') { S.q = ev.target.value; q$('#res').innerHTML = resultats(); }
    if (ev.target.id === 'msg') q$('.rondbtn').innerHTML = ic(ev.target.value.trim() ? 'Send' : 'Mic');
  });
  b.addEventListener('keydown', ev => { if (ev.key === 'Enter' && ev.target.id === 'msg' && ev.target.value.trim()) A.envoi(vue().id); });
}
/* mène directement à une idée, déjà en route */
const VOIR = { coeur: '.phase', raconte: '[data-a="parler:raconte"]', aide: '.aideb', mots: '.motr', pratique: '.prat,[data-a="parler:pratique"]' };
const DEMO = {
  coeur() { sourate(112); S.c.coeur = true; S.pile = [{ n: 'coran' }, { n: 'lecteurcoran' }]; },
  raconte() { S.faits.fond = 3; S.leconJour = true; S.pile = [{ n: 'jour' }, { n: 'fini', s: 'fond', i: 2 }]; },
  aide() { S.file = CARTES.map((_, i) => i); S.dos = true; S.pile = [{ n: 'jour' }, { n: 'cartes' }]; },
  mots() { S.son = 'radio'; S.r.joue = true; S.r.mot = 0; S.pile = cfg.accueil === 'B' ? [{ n: 'jour' }] : [{ n: 'jour' }, { n: 'radio' }]; },
  pratique() { S.pratique = { d: '0:06', fait: false }; S.pile = cfg.accueil === 'B' ? [{ n: 'jour' }, { n: 'fini', s: 'fond', i: 2 }] : [{ n: 'jour' }]; S.faits.fond = 3; S.leconJour = true; },
};
return {
  ic, IDEES, img: url, aJour: () => majFaite,
  /* départ : {vue, idee, garder: vrai = ne pas tout remettre à zéro, maj: vrai = la fenêtre de mise à jour} */
  monter(b, c, d = {}) {
    if (boite !== b) { boite = b; brancher(b); }
    cfg = { idees: {}, ...c };
    if (!S || !d.garder) { S = neuf(); derniere = ''; if (d.vue) S.pile = ONGLETS[cfg.menu].includes(d.vue) ? [{ n: d.vue }] : [{ n: 'jour' }, { n: d.vue }]; if (d.idee) DEMO[d.idee](); if (cfg.accueil === 'B' && vue().n === 'jour') { S.son = 'radio'; S.r.joue = true; } }
    if (d.maj) S.maj = 'propose';
    dessine(false);
    if (d.idee) { const e = q$(VOIR[d.idee]), z = q$('.zone'); if (e) { const x = e.getBoundingClientRect(), y = z.getBoundingClientRect(); if (z.contains(e) && x.bottom > y.bottom - 12) z.scrollTop += x.bottom - y.bottom + 24; e.classList.add('eclair'); } }
    if (d.eclair) boite.querySelectorAll(d.eclair).forEach(x => x.classList.add('eclair'));
  },
};
})();
