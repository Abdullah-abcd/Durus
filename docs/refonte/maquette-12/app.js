/* Durus, maquette 12, version 3 : l'appli entière. Tout est simulé, sans son ni vraie vidéo.
   MiniApp.monter(boite, {couleur, liste, ecoute}, départ) la redessine avec les choix faits. */
const MiniApp = (() => {
'use strict';
const esc = s => String(s).replace(/ ([?!:;»])/g, '\u00a0$1').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const PLUS = {
  Extrait: '<path d="M8 4H4v16h4M16 4h4v16h-4"/><path d="M10 8.500v7l5.500-3.500z" fill="currentColor"/>',
  Dua: '<path d="M10.500 21v-4.500c0-2-1-3.500-3-4.500L6 6.500a1.500 1.500 0 0 0-3 .3l.7 7.700c.2 1.500.8 2.600 2 3.500L7.500 21M13.500 21v-4.500c0-2 1-3.500 3-4.500L18 6.500a1.500 1.500 0 0 1 3 .3l-.7 7.700c-.2 1.500-.8 2.600-2 3.500L16.500 21M12 3v3"/>',
  Chat: '<path d="M5 5h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-8l-5 4v-4H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z"/>',
  Send: '<path d="M20.500 3.500l-10 10M20.500 3.500l-6.300 17-3.700-7-7-3.700z"/>',
  Prev: '<path d="M18 5.500v13l-10-6.500zM5.500 5v14"/>', Stop: '<rect x="6" y="6" width="12" height="12" rx="2.500" fill="currentColor"/>',
  Moins: '<path d="M4.300 12.500a7.700 7.700 0 1 0 2.500-5.700L4.300 9M4.300 4.500V9h4.500"/>', Plus: '<path d="M19.700 12.500a7.700 7.700 0 1 1-2.500-5.700L19.700 9M19.700 4.500V9h-4.500"/>',
  Gauche: '<path d="M15 5l-7 7 7 7"/>', Films: '<path d="M7 4h10M5 7.500h14"/><rect x="3" y="11" width="18" height="10" rx="2.500"/><path d="M10.500 13.700v4.600l3.800-2.300z" fill="currentColor"/>',
  Casque: '<path d="M4 15v-2.500a8 8 0 0 1 16 0V15"/><rect x="3.500" y="14" width="4.300" height="6.500" rx="1.800"/><rect x="16.200" y="14" width="4.300" height="6.500" rx="1.800"/>',
  Gens: '<circle cx="9" cy="8.500" r="3.500"/><path d="M2.800 19.500c.5-3.700 3-5.700 6.200-5.700s5.700 2 6.200 5.700M15.500 5.300a3.300 3.300 0 0 1 0 6.400M17.500 14.200c2.200.7 3.500 2.500 3.800 5.300"/>',
  Bateau: '<path d="M4 15.500h16l-2.200 4H6.200zM12 4v11.500M12 5l5.500 8H12M9.500 8L7 13h2.500"/>', Ajout: '<path d="M12 5v14M5 12h14"/>',
  Main: '<path d="M8 12V6.500a1.500 1.500 0 0 1 3 0V11M11 10.500v-6a1.500 1.500 0 0 1 3 0v6M14 11V6a1.500 1.500 0 0 1 3 0v8.500c0 4-2.300 6.500-5.700 6.500-3 0-4.600-1.300-6-4l-1.800-3.500c-.8-1.700 1.300-2.800 2.500-1.300L8 14.500"/>',
  Mosquee: '<path d="M5 20v-6.500h14V20M3.500 20h17M6.500 13.500c-.6-3.700 2.500-5 5.500-7.700 3 2.700 6.100 4 5.500 7.700M12 5.800V3M10 20v-2.500a2 2 0 0 1 4 0V20"/>', Jeune: '<path d="M6 4.500V9a2.200 2.200 0 0 0 4.400 0V4.500M8.200 4.500v15M16 19.500v-15c2 1.300 2.700 3.800 2.700 7.500H16M4 20.500L20.500 4"/>',
  Muet: '<path d="M4.500 9.500v5h3.300l4.700 4V5.500l-4.700 4zM16 9.500l5 5M21 9.500l-5 5"/>',
  Montee: '<path d="M3 19.500L9.500 7l4 7 2.500-4 5 9.500z"/>', Fichier: '<path d="M7 3h7l4 4v14H7zM14 3v4h4"/>', Image: '<rect x="4" y="5" width="16" height="14" rx="2.500"/><path d="M4 16l4.500-4.500 4 4 2.500-2.500 5 5"/>',
};
const ic = n => `<svg class="ic" viewBox="0 0 24 24" aria-hidden="true">${ICONES[n] || PLUS[n]}</svg>`;
/* « a-t-il » ne se coupe pas en fin de ligne */
const nb = s => esc(s).replace(/\S+-t-\S+/g, '<span class="nc">$&</span>');
const EXT = { fawzan: 'jpeg' }, url = n => `url(img/${n}${EXT[n] ? '.' + EXT[n] : (cfg?.couleur === 'B' ? '-j' : '') + '.webp'})`, img = n => `style="background-image:${url(n)}"`;
const simple = s => s.normalize('NFD').replace(/[\u0300-\u036f\u02bf\u02be]/g, '');
const min = s => s >= 3600 ? `${Math.floor(s / 3600)} h ${String(Math.round(s % 3600 / 60)).padStart(2, '0')}` : s < 60 ? s + ' s' : Math.round(s / 60) + ' min';
const mmss = s => (s >= 3600 ? Math.floor(s / 3600) + ':' + String(Math.floor(s % 3600 / 60)).padStart(2, '0') : Math.floor(s / 60)) + ':' + String(Math.floor(s % 60)).padStart(2, '0');

/* ---------- contenu simulé ---------- */
const IMG = { PRAYER: 'village', ARABIC: 'plume', AQIDA: 'monts', HADITH: 'livres', FASTING: 'dattes', HAJJ: 'route', HEREAFTER: 'lac', WOMEN: 'maison', FIQH: 'the', TAFSIR: 'lampe' };
const SUJETS = [['Prière', 'tapis', ['priere'], ['PRAYER']], ['Ablutions', 'eau', ['wudu'], []], ['Croyance', 'pic', ['fond'], ['AQIDA', 'HEREAFTER']], ['Arabe', 'plume', ['arabe'], ['ARABIC']], ['Jeûne', 'dattes', [], ['FASTING']], ['Hadiths', 'livres', ['nawawi'], ['HADITH']]];
const GENS = { famille: ['La famille', 'Home', '#2f7d77'], pere: ['Père', 'Sun', '#b26a2e'], mere: ['Mère', 'Crescent', '#7a5aa0'], frere: ['Frère', 'Bateau', '#2d74a6'], moi: ['Toi', 'Leaf', '#3f8a55'] };
const A_QUI = { pere: 'à Père', mere: 'à Mère', frere: 'à Frère', famille: 'à la famille' };
const OU = { pere: 3, mere: 2, frere: 1 }; // où chacun en est sur le sentier de la famille
const COMPIL_DE = { fond: 'aqida-1', priere: 'priere-1', arabe: 'arabe-4', nawawi: 'hadith-1' };
const DISQUES = ['dunes-nuit', 'lac-rose', 'mer', 'monts', 'eau', 'dunes'];
const D_CORAN = 40, D_COURT = 30, SAUT = 15, D_CLIP = 180, D_BULLE = 7;
const QUIZ = [['Combien y a-t-il de piliers de la foi ?', 6], ['Combien y a-t-il d’obligations dans les ablutions ?', 6]]; // maquette 11
/* les vidéos reçues de la famille (exemple) : [de qui, sentier, étape] */
const RECUES = [['frere', 'wudu', 0], ['pere', 'fond', 3], ['mere', 'priere', 1], ['pere', 'arabe', 0], ['frere', 'fond', 4], ['mere', 'nawawi', 0], ['pere', 'priere', 0], ['frere', 'arabe', 1], ['mere', 'fond', 5], ['pere', 'fond', 0], ['mere', 'fond', 1], ['frere', 'priere', 2], ['pere', 'nawawi', 1], ['mere', 'arabe', 2]];
/* d'où vient chaque carte : sentier, étape, seconde (moments d'exemple) */
const SOURCE = [['arabe', 2, 48], ['nawawi', 0, 312], ['fond', 6, 402], ['wudu', 0, 1260], ['nawawi', 4, 96]];
const VIENDRA = 'Texte avec sa source, à venir';
const sen = id => SENTIERS.find(s => s.id === id), com = id => COMPILATIONS.find(c => c.id === id);
const duree = c => c.ex.reduce((a, e) => a + e[1], 0), nbSav = c => new Set(c.ex.map(e => e[0])).size;
const fawzan = n => /Fawz/.test(simple(n)) && !/Abd All/.test(simple(n));
const savant = n => `<span class="sav">${fawzan(n) ? `<i ${img('fawzan')}></i>` : ''}${esc(simple(n).replace(/^Cheikh /, ''))}</span>`;
const mots = CARTES.map((c, k) => ({ ...c, k })).filter(c => c.t === 'mot');

let majFaite = false, boite, cfg, S, topo = 0, fond, vueEl;
const neuf = () => ({
  pile: [{ n: 'jour' }], faits: { fond: 2 }, avance: { 'fond:2': .35 }, mon: 'fond', sus: new Set(), leconJour: false, file: null, dos: false, lig: null, seules: {},
  l: null, son: null, mots: null, c: { n: 18, t: 0, joue: false, boucle: false, qui: 0, fin: null, coeur: false, ph: 0, pt: 0, tour: 1, verset: 1, suite: 1 }, vus: new Set([1, 67, 78, 87, 112, 113, 114]),
  z: null, favs: [{ n: 2, t: .86, nom: 'La fin d’Al-Baqara', im: 'lac' }], opt: { gros: false, voix: false, lumiere: true }, jour: null, recits: {}, aides: [], pass: null, pour: new Set(),
  court: { i: 0, t: 0, joue: true, fin: null }, sujet: null, q: '', feuille: null, voix: null, reprise: null, notif: null, tard: [], pratique: null, maj: null, aMaj: false, test: null, avant: null, anime: false, emporte: 0,
  nonLu: { famille: 2, frere: 1 }, recu: { vu: [9, 10, 11], aime: [10] }, chatVu: false, choisie: null, ecrit: null, marques: [], cl: null, duo: null, moment: null, msgs: {
    famille: [{ de: 'mere', x: 'Salam ! J’ai fini l’étape 2.' }, { de: 'mere', com: 'priere-1' }, { de: 'pere', x: 'On en parle ce soir après le repas ?' }],
    pere: [{ de: 'pere', voix: '0:14' }], mere: [{ de: 'mere', x: 'Tu viens manger ce soir ?' }], frere: [{ de: 'moi', x: 'Tu en es où dans le sentier ?' }, { de: 'frere', passage: ['fond', 1, 180, 225] }] },
});
const vue = () => S.pile[S.pile.length - 1];
const resteCartes = () => CARTES.length - S.sus.size, cartesFaites = () => !resteCartes();
const jourFini = () => S.leconJour && cartesFaites();
const ici = s => Math.min(S.faits[s.id] || 0, s.pas.length - 1), complet = s => (S.faits[s.id] || 0) >= s.pas.length;
const ONGLETS = ['jour', 'sentier', 'coran', 'explorer', 'famille'];
const NOMS = { jour: 'Aujourd’hui', sentier: 'Sentier', coran: 'Coran', explorer: 'Explorer', famille: 'Famille' };
const ICO = { jour: 'Sun', sentier: 'Montee', coran: 'OpenBook', explorer: 'Search', famille: 'Gens' };

/* ---------- pièces ---------- */
const pastille = n => n ? `<em class="nb">${n}</em>` : '';
const bt = (a, i, t, cls = '') => `<button class="icone ${cls}" data-a="${a}" aria-label="${t}">${ic(i)}</button>`;
const retour = bt('retour', 'Back', 'Retour', 'ret');
const anneau = (f, cls = '') => `<svg class="ann ${cls}" viewBox="0 0 100 100" aria-hidden="true"><circle cx="50" cy="50" r="46"/><circle class="av1" cx="50" cy="50" r="46" pathLength="100" style="stroke-dashoffset:${100 - f * 100}"/></svg>`;
const moi = (k, cls = '') => `<span class="moi ${cls}" style="--c:${GENS[k][2]}">${ic(GENS[k][1])}</span>`;
/* « Toi » : toujours en haut à gauche, sur les 5 onglets */
const toi = `<button class="moib" data-a="feuille:profil" aria-label="Toi, à ma façon">${moi('moi')}</button>`;
const court1 = r => esc(r.split(' ').slice(-1)[0].replace(/^A[a-z]+-/, ''));
const mic3 = '<span class="ondes" aria-hidden="true"><i></i><i></i><i></i><i></i><i></i><i></i><i></i></span>';
const tete = (t, g = toi, d = '') => `<header class="tete">${g}<h1>${t}</h1><span class="droite">${d}</span></header>`;
const carteCompil = (id, cls = '', titre) => { const c = com(id); return `<button class="compil ${cls}" data-a="compil:${id}" ${img(IMG[c.sujet])}><span class="etq">${ic('Films')}${min(duree(c))}</span><span class="rp">${ic('PlayFilled')}</span><span class="ct"><b>${nb(titre || c.t)}</b><small>${nbSav(c) > 1 ? nbSav(c) + ' savants' : simple(c.ex[0][0]).replace('Cheikh ', '')}</small></span></button>`; };
const foyer = () => { const f = Math.min(S.faits.fond, 7); return `<div class="foyer">${['moi', 'pere', 'mere', 'frere'].map(k => { const n = k === 'moi' ? f : OU[k], ok = k === 'moi' ? jourFini() : k !== 'frere'; return `<button data-a="${k === 'moi' ? 'va:sentier' : 'va:conv:' + k}" aria-label="${GENS[k][0]}, étape ${n}${ok ? ', journée faite' : ''}"><span class="rnd">${anneau(ok ? 1 : n / 7, ok ? 'vt' : '')}${moi(k)}${ok ? `<em class="okk">${ic('Check')}</em>` : ''}</span><b>${GENS[k][0]}</b></button>`; }).join('')}</div>`; };
/* la semaine se lit sans lire : couverts barrés = jeûne (lundi, jeudi), mosquée = vendredi ; annoncés la veille */
const JOURS = ['lundi', 'mardi', 'mercredi', 'jeudi', 'vendredi', 'samedi', 'dimanche'], REPERE = { 0: 'Jeune', 3: 'Jeune', 4: 'Mosquee' };
const auj = () => S.jour ?? (new Date().getDay() + 6) % 7;
const semaine = () => { const j = auj(), dem = (j + 1) % 7; return `<div class="semaine" role="img" aria-label="Ta semaine, aujourd’hui ${JOURS[j]}">${JOURS.map((n, i) => `<span class="${i === j ? 'ici' : i === dem ? 'dem' : i < j ? 'pas1' : ''} ${i < j && i !== 1 || i === j && jourFini() ? 'ok' : ''} ${REPERE[i] ? 'rep r-' + REPERE[i] : ''}"><i>${REPERE[i] ? ic(REPERE[i]) : i === j ? ic('Sun') : ''}</i>${n[0].toUpperCase()}</span>`).join('')}</div>`; };
const annonce = () => { const j = auj(), dem = (j + 1) % 7, l = []; if (REPERE[j]) l.push([REPERE[j], 'Aujourd’hui', j === 4 ? 'Vendredi, la mosquée' : 'Jeûne du ' + JOURS[j], 1]); if (REPERE[dem]) l.push([REPERE[dem], 'Demain', dem === 4 ? 'Vendredi, la mosquée' : 'Jeûne du ' + JOURS[dem], 0]); return l.map(x => `<button class="annonce ${x[3] ? 'vif' : ''}" data-a="dire:Lu à voix haute. Maquette, sans son"><i>${ic(x[0])}</i><span><small>${x[1]}</small><b>${x[2]}</b></span>${ic('Sound')}</button>`).join(''); };
const pasJour = () => `<div class="pasj">${[['PlayFilled', 'Leçon', S.leconJour, 'reprendre'], ['Words', cartesFaites() ? 'Cartes' : resteCartes() + ' carte' + (resteCartes() > 1 ? 's' : ''), cartesFaites(), 'cartes']].map((p, i) => `<button class="${p[2] ? 'ok' : (i ? S.leconJour : 1) ? 'ici' : ''}" data-a="${p[3]}"><i>${ic(p[2] ? 'Check' : p[0])}</i><b>${p[1]}</b></button>${i ? '' : '<u></u>'}`).join('')}<u></u><span class="${jourFini() ? 'ok' : ''}"><i>${ic(jourFini() ? 'Check' : 'Sun')}</i><b>Fini</b></span></div>`;
/* les marches : on voit qu'on est monté */
const marches = (f, n) => { const d = Math.max(0, Math.min(f - 4, n - 7)), k = Math.min(7, n); return `<div class="marches" role="img" aria-label="Étape ${f} sur ${n}">${Array.from({ length: k }, (_, i) => `<i class="${d + i + 1 < f ? 'on' : d + i + 1 === f ? 'on neuve' : ''}" style="--h:${22 + i * 78 / Math.max(1, k - 1)}%"><b>${d + i + 1}</b></i>`).join('')}</div>`; };
const moment = () => new Date().getHours() < 14 ? 'matin' : 'soir';
/* un texte religieux qui n'est pas encore là : des mots gris, jamais un faux texte */
const gris = (l, on = -1, cls = '') => `<span class="gris ${cls}" aria-hidden="true">${l.map((w, i) => `<i class="${i <= on ? 'dit1' : ''}" style="width:${w}%"></i>`).join('')}</span>`;

/* ---------- écrans : {scene, type: hero | plein | voile | rien, corps, pied, seul: sans onglets, bas: défiler en bas} ---------- */
const E = {};
E.jour = () => {
  const s = sen(S.mon), i = ici(s), p = s.pas[i], jf = jourFini(), ca = S.leconJour && !jf, n = resteCartes(), av = S.avance[s.id + ':' + i] || 0, m = moment(), va = S.son === 'film' && S.l?.joue && S.l.s === s.id;
  const haut = `<header class="tete">${toi}<span class="droite">${bt('casque', 'Casque', 'Écouter sans regarder', 'verre')}</span></header>`;
  const milieu = jf ? `<div class="hmil fin1"><h1>Journée complète</h1><p>La science se vit.</p><div class="libre"><button data-a="reprendre"><i ${img(p[3])}>${ic('PlayFilled')}</i>Encore</button><button data-a="sourate:${S.c.n}"><i ${img('dunes-nuit')}>${ic('OpenBook')}</i>Coran</button><button data-a="zikr:${m}"><i ${img(m === 'matin' ? 'dunes' : 'lac')}>${ic(m === 'matin' ? 'Sun' : 'Crescent')}</i>Invocations</button></div></div>`
    : ca ? `<div class="hmil"><small>Un petit peu à la fois</small><h1>${n > 1 ? 'Tes ' + n + ' cartes' : 'Ta dernière carte'}</h1><button class="geant" data-a="cartes" aria-label="Commencer les cartes">${anneau(S.sus.size / CARTES.length)}<span>${ic('Words')}</span></button><b>Commencer</b></div>`
    : `<div class="hmil"><small>Ta prochaine étape · ${i + 1} sur ${s.pas.length}</small><h1>${esc(p[0])}</h1>${savant(p[1])}<button class="geant" data-a="reprendre" aria-label="${av ? 'Reprendre' : 'Commencer'} la leçon">${anneau(av)}<span>${va ? mic3 : ic('PlayFilled')}</span></button><b>${av ? 'Reprendre' : 'Commencer'} · ${min(p[2])}</b></div>`;
  const c = COMPIL_DE[s.id];
  return { scene: jf ? 'village' : ca ? 'lac-rose' : p[3], type: 'hero', corps: `<div class="hero">${haut}${milieu}</div><div class="corps">
    ${jf ? '' : pasJour()}
    <section class="sem">${semaine()}${annonce()}</section>
    ${S.pratique && !S.pratique.fait ? `<div class="prat">${ic('Leaf')}<span><b>Tu voulais l’appliquer</b><small>${mic3} ${S.pratique.d}</small></span><button data-a="pratiquefaite">${ic('Check')}Fait</button></div>` : ''}
    ${S.aMaj ? `<button class="prat maj" data-a="maj:propose">${ic('Star')}<span><b>Mise à jour prête</b><small>Un appui, et c’est fait.</small></span>${ic('Right')}</button>` : ''}
    ${jf ? '' : `<button class="cbar" ${img(m === 'matin' ? 'dunes' : 'lac')} data-a="zikr:${m}"><span class="rp">${ic(m === 'matin' ? 'Sun' : 'Crescent')}</span><span class="t"><b>Invocations du ${m}</b></span>${ic('Right')}</button>`}
    <section><h2>Ensemble</h2>${foyer()}</section>${c ? carteCompil(c, 'large') : ''}</div>` };
};

/* --- le sentier --- */
const PAS = 122, PAYS = { fond: 'monts', priere: 'route', wudu: 'eau', arabe: 'lac-rose', nawawi: 'dunes' };
E.sentier = () => {
  const s = sen(S.mon), f = S.faits[s.id] || 0, i = ici(s), W = (boite.clientWidth || 340) / (S.opt.gros ? 1.14 : 1), c = COMPIL_DE[s.id], N = [];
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
    return `<button class="noeud ${e} n-${o.k} ${g ? 'g' : 'd'}" style="${st}" data-a="${a}" ${e === 'ici' && o.k !== 'test0' ? 'id="ici"' : ''}><span class="r">${rond}</span><span class="l">${e === 'ici' && o.k === 'pas' ? '<small class="tu">Tu es ici</small>' : ''}<b>${esc(t)}</b><small>${d}</small>${la.length ? `<span class="la">${la.map(k => moi(k, 'mini1')).join('')}</span>` : ''}${o.k === 'pas' && S.recits[s.id + ':' + o.j] ? `<span class="dit2">${ic('Mic')}Ta voix ${S.recits[s.id + ':' + o.j]}</span>` : ''}</span></button>`;
  }).join('');
  return { scene: PAYS[s.id], type: 'plein', cl: 'grimpe', corps: `<div class="mhaut">${toi}<button class="pilule" data-a="feuille:sentiers"><b>${s.nom}</b>${ic('Down')}</button><span>${f} sur ${s.pas.length}</span></div>
    <div class="montee" style="height:${H}px"><div class="sommet"><span>${ic(complet(s) ? 'Check' : 'Lock')}</span><b>${complet(s) ? 'Sentier fini' : 'Au bout'}</b><small>${complet(s) ? 'La suite est ouverte' : 'Tu maîtrises ' + s.nom.replace(/^L/, 'l')}</small></div><svg width="${W}" height="${H}" aria-hidden="true">${seg}</svg>${nd}</div>`,
    pied: complet(s) ? `<button class="plein" data-a="feuille:sentiers">${ic('Path')}Choisir la suite</button>` : `<button class="plein" data-a="grimper">${ic('PlayFilled')}${S.avance[s.id + ':' + i] ? 'Reprendre' : 'Commencer'} · ${min(s.pas[i][2])}</button>`, vers: '#ici' };
};
E.test = () => {
  const t = S.test || (S.test = { i: 0, ok: 0, rep: null, apres: complet(sen(S.mon)) }), q = QUIZ[t.i];
  if (!q) return { scene: 'lac', type: 'plein', seul: 1, corps: `<div class="bravo"><h1>${t.apres && S.avant !== null ? 'Avant, après' : 'C’est noté'}</h1>${t.apres && S.avant !== null ? `<div class="avap"><span><b>${S.avant}</b>avant</span>${ic('Right')}<span class="ok"><b>${t.ok}</b>après</span></div>` : `<div class="avap"><span class="ok"><b>${t.ok}</b>sur ${QUIZ.length}</span></div><p>Tu referas le même test au bout du sentier.</p>`}</div>`, pied: `<button class="plein" data-a="retour">${ic('Path')}Continuer</button>` };
  return { scene: 'lac', type: 'plein', seul: 1, corps: `<header class="tete">${bt('retour', 'Close', 'Fermer')}<span class="barres">${QUIZ.map((_, k) => `<i class="${k <= t.i ? 'on' : ''}"></i>`).join('')}</span><span class="icone"></span></header><div class="quiz"><h1>${nb(q[0])}</h1><div>${[4, 5, 6, 7].map(n => `<button data-a="rep:${n}" class="${t.rep === null ? '' : n === q[1] ? 'juste' : n === t.rep ? 'faux' : 'ote'}">${n}</button>`).join('')}</div></div>`, pied: t.rep === null ? '<button class="discret" data-a="rep:0">Je ne sais pas</button>' : `<button class="plein" data-a="rep:suite">Suivant</button>` };
};

/* --- le Coran : deux appuis, ça joue --- */
const SAUTS = [1, 20, 40, 60, 80, 100];
E.coran = () => {
  const s = SOURATES[S.c.n - 1], va = S.son === 'coran' && S.c.joue;
  const main = [['zikr:matin', 'dunes', 'Sun', 'Matin'], ['zikr:soir', 'lac', 'Crescent', 'Soir'], ...S.favs.map((f, k) => ['fav:' + k, f.im, 'Heart', f.nom])];
  return { scene: 'dunes-nuit', type: 'hero', cl: 'cor', corps: `<div class="hero">${tete('Coran')}
    <button class="ccont" data-a="${S.son === 'coran' ? 'va:lecteurcoran' : 'sourate:' + S.c.n}"><span class="disque">${va ? mic3 : ic('PlayFilled')}</span><span><small>Continuer</small><span class="ru" lang="ar">${s[0]}</span><b>${S.c.n} · ${esc(s[1])}</b></span></button>
    <div class="recits">${RECITATEURS.map((r, k) => `<button data-a="recit:${k}" class="${k === S.c.qui ? 'on' : ''}" aria-label="${esc(r)}"><i ${img(DISQUES[k])}>${k === S.c.qui ? ic('Check') : ''}</i><small>${court1(r)}</small></button>`).join('')}</div></div>
    <div class="corps"><section><h2>Invocations et passages</h2><div class="portee">${main.map(x => `<button data-a="${x[0]}" ${img(x[1])}><i>${ic(x[2])}</i><b>${x[3]}</b></button>`).join('')}<button class="ajout" data-a="dire:Pendant l’écoute, touche le cœur"><i>${ic('Ajout')}</i><b>Ajouter</b></button></div></section>
    <section><h2>Sourates</h2><nav class="sauts" aria-label="Aller vite">${SAUTS.map(n => `<button data-a="saut:${n}">${n}</button>`).join('')}</nav><div class="grille">${SOURATES.map((x, k) => `<button data-a="sourate:${k + 1}" id="s${k + 1}" class="${k + 1 === S.c.n ? 'ici' : S.vus.has(k + 1) ? 'vu' : ''}" aria-label="${k + 1}, ${esc(x[1])}"><b>${k + 1}</b><span class="ar" lang="ar">${x[0]}</span><small>${esc(x[1])}</small>${S.vus.has(k + 1) ? `<em>${ic('Check')}</em>` : ''}</button>`).join('')}</div></section></div>` };
};
const estFav = () => S.favs.findIndex(f => f.n === S.c.n && !f.z);
E.lecteurcoran = () => {
  const c = S.c, s = SOURATES[c.n - 1], suiv = c.n % 114 + 1, x = SOURATES[suiv - 1], pc = c.coeur, fv = estFav() >= 0;
  return { scene: 'dunes-nuit', type: 'plein', seul: 1, corps: `<div class="lc"><header class="tete">${bt('retour', 'Down', 'Réduire, ça continue')}<button class="pilule" data-a="feuille:recit"><i ${img(DISQUES[c.qui])}></i><b>${court1(RECITATEURS[c.qui])}</b>${ic('Down')}</button>${bt('dodo', 'Crescent', 'Minuteur pour dormir', S.dodo ? 'on' : '')}</header>
    <div class="lcm">${pc ? `<div class="phase ${c.ph ? 'toi' : ''}"><span>${c.ph ? ic('Mic') : mic3}${anneau(0, 'gros')}</span><b>${c.ph ? 'À toi' : 'Écoute'}</b><small>Passage ${c.verset} · ${c.tour} sur 3</small></div>` : `<span class="num">${c.n}</span><div class="ru nomsourate" lang="ar">${s[0]}</div>`}<h2>${esc(s[1])}</h2></div>
    <button class="piste" data-a="piste:coran" aria-label="Avancer dans la sourate"><u><i id="av"></i></u></button>
    <div class="cmd"><button data-a="coran:-1" aria-label="Sourate d’avant" ${c.n === 1 ? 'disabled' : ''}>${ic('Prev')}</button><button data-a="coran:recule" aria-label="Reculer de 15 secondes">${ic('Moins')}<em>15</em></button><button class="disque" data-a="coran:joue" aria-label="${c.joue ? 'Pause' : 'Écouter'}">${ic(c.joue ? 'PauseFilled' : 'PlayFilled')}</button><button class="${c.boucle ? 'on' : ''}" data-a="coran:boucle" aria-pressed="${c.boucle}" aria-label="En boucle">${ic('Repeat')}</button><button data-a="coran:1" aria-label="Sourate suivante">${ic('Next')}</button></div>
    <div class="outils"><button data-a="feuille:sens">${ic('Text')}Comprendre</button><button class="${pc ? 'on' : ''}" data-a="coran:coeur" aria-pressed="${pc}">${ic('Mic')}Apprendre</button><button class="${fv ? 'on' : ''}" data-a="coran:garde" aria-pressed="${fv}">${ic('Heart')}${fv ? 'Gardé' : 'Garder ici'}</button></div>
    <button class="ensuite ${c.fin ? 'part' : ''}" data-a="coran:suite"><span class="rnd">${anneau(c.fin ? 1 : 0)}<b>${suiv}</b></span><span class="t"><small>${c.boucle ? 'Après la boucle' : c.fin ? 'Ça continue' : 'Ensuite'}</small><b>${esc(x[1])}</b></span><span class="ru" lang="ar">${x[0]}</span></button>
    <button class="simu" data-a="coran:fin">Maquette : aller à la fin</button></div>` };
};

/* --- les invocations : dans l'ordre, sans effort. Aucun texte ici : il viendra avec sa source --- */
const LIGNES = [[[30, 22, 34], [40, 18, 26], [24, 38]], [[36, 28, 20], [20, 44]], [[26, 26, 32], [34, 30, 18], [42, 24], [28, 30]], [[44, 30]], [[22, 34, 26], [30, 40]]];
const D_MOT = .8;
const zNom = z => ({ matin: 'Matin', soir: 'Soir' }[z.q]);
E.zikr = () => {
  const z = S.z, L = LIGNES[z.i], N = LIGNES.length;
  if (z.fini) return { scene: z.q === 'matin' ? 'dunes' : 'lac', type: 'plein', seul: 1, corps: `<div class="bravo"><span class="gdr">${anneau(1, 'clos1')}${ic(z.q === 'matin' ? 'Sun' : 'Crescent')}</span><h1>Invocations du ${z.q}</h1><p>${N} sur ${N}</p></div>`, pied: `<button class="plein" data-a="retour">${ic('Check')}Terminer</button>` };
  const fv = S.favs.some(f => f.z === z.q && f.i === z.i);
  return { scene: z.q === 'matin' ? 'dunes' : 'lac', type: 'plein', seul: 1, corps: `<header class="tete">${bt('retour', 'Close', 'Fermer')}<span class="barres">${LIGNES.map((_, i) => `<i class="${i <= z.i ? 'on' : ''}"></i>`).join('')}</span>${bt('zk:son', z.son ? 'Sound' : 'Muet', z.son ? 'Couper le son' : 'Mettre le son', z.son ? 'on' : '')}</header>
    <div class="zmil"><h2>${zNom(z)} · ${z.i + 1} sur ${N}</h2><div class="ztexte" id="ztexte">${zLignes()}</div><p class="viendra">${VIENDRA}</p>${z.sens ? `<div class="zsens"><b>Ce que ça veut dire</b>${gris([38, 24, 30, 26, 44])}<small>Sens et source, à venir</small></div>` : ''}</div>
    <div class="zphase ${z.ph ? 'toi' : ''}">${z.ph ? ic('Mic') + 'À toi, répète' : z.son ? z.joue ? mic3 + 'Écoute' : ic('PauseFilled') + 'En pause' : ic('Eye') + 'Lis à ton rythme'}</div>
    <div class="outils"><button class="${z.rep ? 'on' : ''}" data-a="zk:rep" aria-pressed="${z.rep}">${ic('Repeat')}Ligne par ligne</button><button class="${z.sens ? 'on' : ''}" data-a="zk:sens" aria-pressed="${z.sens}">${ic('Text')}Comprendre</button><button class="${fv ? 'on' : ''}" data-a="zk:garde" aria-pressed="${fv}">${ic('Heart')}${fv ? 'Gardée' : 'Garder'}</button></div>`,
    pied: `<div class="deux zpied"><button class="pale rnd1" data-a="zk:avant" aria-label="Celle d’avant" ${z.i ? '' : 'disabled'}>${ic('Back')}</button><button class="pale rnd1" data-a="${z.son ? 'zk:joue' : 'zk:son'}" aria-label="${z.son && z.joue ? 'Pause' : 'Écouter'}">${ic(z.son && z.joue ? 'PauseFilled' : 'PlayFilled')}</button><button class="plein" data-a="zk:suite">${z.i + 1 < N ? 'Suivante' : 'Fini'}${ic(z.i + 1 < N ? 'Right' : 'Check')}</button></div>` };
};
/* la voix suit mot à mot ; l'arrêt « à toi » tombe toujours en fin de ligne, jamais au milieu d'un mot */
const zLignes = () => { const z = S.z; return LIGNES[z.i].map((l, k) => gris(l, z.son && (k < z.lig || z.ph && k === z.lig) ? 9 : z.son && k === z.lig ? Math.floor(z.t / D_MOT) : -1, k === z.lig && z.son ? z.ph ? 'ici toi' : 'ici' : '')).join(''); };

/* --- explorer : chercher, tomber sur un short, puis ça continue --- */
E.explorer = () => {
  const suj = S.sujet !== null;
  return { scene: 'mer', type: 'rien', corps: `${tete(suj ? SUJETS[S.sujet][0] : 'Explorer', suj ? retour : toi)}${suj ? '' : `<div class="chl"><label class="champ">${ic('Search')}<input id="q" type="search" placeholder="Prière, 18…" autocomplete="off" value="${esc(S.q)}"></label><button class="micg" data-a="dicter" aria-label="Chercher avec la voix">${ic('Mic')}</button></div>`}<div id="res">${resultats()}</div>` };
};
const rang = (a, im, t, s, n) => `<button class="rang" data-a="${a}"><span class="vig ${n ? 'num1' : ''}" ${im ? img(im) : ''}>${n || ic('PlayFilled')}</span><span class="txt"><b>${esc(t)}</b><small>${esc(s)}</small></span></button>`;
const vitrine = () => `<section><h2>En une minute</h2><div class="defile">${COURTS.map((k, i) => `<button class="mini9" data-a="short:${i}" ${img(k[3])}><span class="rp">${ic('PlayFilled')}</span><b>${esc(k[0])}</b></button>`).join('')}</div></section>
  <section><div class="lt"><h2>Compilations</h2><button class="lien" data-a="va:compils">Tout voir${ic('Right')}</button></div><div class="defile">${['jeune-1', 'priere-1', 'arabe-4', 'hajj-1'].map(i => carteCompil(i)).join('')}</div></section>
  ${S.tard.length ? `<section><h2>Plus tard</h2>${S.tard.map((x, k) => rang('tard:' + k, x.im, x.t0, simple(x.qui))).join('')}</section>` : ''}
  <section><h2>Sujets</h2><div class="tuiles">${SUJETS.map((x, k) => `<button ${img(x[1])} data-a="sujet:${k}"><b>${x[0]}</b></button>`).join('')}</div></section>`;
function resultats() {
  const m = simple(S.q).toLowerCase().trim(), suj = S.sujet !== null && SUJETS[S.sujet];
  if (!suj && !m) return vitrine();
  const a = t => simple(t).toLowerCase().includes(m), r = [];
  SENTIERS.forEach(s => { if (suj ? suj[2].includes(s.id) : a(s.nom)) r.push(rang('mon:' + s.id, s.im, s.nom, 'Sentier · ' + s.pas.length + ' étapes')); });
  COMPILATIONS.forEach(c => { if (suj ? suj[3].includes(c.sujet) : a(c.t)) r.push(rang('compil:' + c.id, IMG[c.sujet], c.t, 'Compilation · ' + min(duree(c)))); });
  SENTIERS.slice(0, 4).forEach(s => s.pas.forEach((p, j) => { if (suj ? suj[2].includes(s.id) : a(p[0])) r.push(rang(`lecon:${s.id}:${j}`, p[3], p[0], simple(p[1]) + ' · ' + min(p[2]))); }));
  SEULES.forEach((p, k) => { if (suj ? suj[1] === p[3] : a(p[0])) r.push(rang('seule:' + k, p[3], p[0], simple(p[1]) + ' · ' + min(p[2]))); });
  if (!suj) SOURATES.forEach((x, k) => { if (r.length < 30 && (a(x[1]) || String(k + 1) === m)) r.push(rang('sourate:' + (k + 1), 'dunes-nuit', x[1], 'Coran', k + 1)); });
  return r.join('') || `<div class="rien">${ic('Search')}<b>Rien trouvé</b></div>`;
}
/* le téléphone du proche : la vidéo est là, parmi les autres. Ni alerte, ni compteur */
E.chez = v => { const r = S.reco, nom = +v.nom; return { scene: 'mer', type: 'rien', seul: 1, corps: `${tete('Explorer', retour)}<div id="res"><div class="chez">${moi(v.id, 'mini1')}<span>Le téléphone de ${GENS[v.id][0]}</span></div>
  <button class="pourtoi" data-a="pourtoi" ${img(r.im)}><span class="pt">${nom ? moi('moi', 'mini1') : ic('Heart')}Pour toi, de ${nom ? (v.id === 'frere' ? 'ton frère' : 'ton fils') : 'ta famille'}</span><span class="rp">${ic('PlayFilled')}</span><span class="ct"><b>${nb(r.t0)}</b><small>${esc(simple(r.qui).replace(/^Cheikh /, ''))}</small></span></button>${vitrine()}</div>` }; };
E.compils = () => ({ scene: 'mer', type: 'rien', seul: 1, corps: `${tete('Compilations', retour)}<div class="pilec">${COMPILATIONS.map(c => carteCompil(c.id, 'large')).join('')}</div>` });
E.shorts = () => {
  const c = S.court, k = COURTS[c.i];
  return { scene: k[3], type: 'plein', cl: 'net', seul: 1, corps: `<div class="court"><div class="barres">${COURTS.map((_, i) => `<i class="${i < c.i ? 'on' : ''}">${i === c.i ? '<b id="av"></b>' : ''}</i>`).join('')}</div><header class="tete">${retour}</header>
    <button class="centre" data-a="court:joue" aria-label="${c.joue ? 'Pause' : 'Lecture'}">${c.joue ? '' : `<span class="disque">${ic('PlayFilled')}</span>`}</button>
    <div class="cote">${bt('envoyer', 'Gens', 'Envoyer à la famille')}<small>Envoyer</small>${bt('recommander', 'Heart', 'Recommander', 'recob')}<small>Recommander</small>${bt('garder', S.tard.some(x => x.t0 === k[0]) ? 'KeepFilled' : 'Keep', 'Plus tard')}<small>Plus tard</small></div>
    <div class="cbas">${savant(k[1])}<h2>${esc(k[0])}</h2><div class="deux"><button class="plein" data-a="rester">${ic('PlayFilled')}<span>Rester<small>${min(k[2])}</small></span></button><button class="suiv" data-a="court:suivant" id="suiv">${anneau(0)}${ic('Down')}<span>Suivant</span></button></div>
    <button class="piste" data-a="piste:court" aria-label="Avancer dans le short"><u><i id="av2"></i></u></button></div></div>` };
};

/* --- les cartes : mise en page « Serré », rien ne bouge entre devant et dos --- */
const carteFond = c => c.t === 'mot' ? c.im === 'plume' ? 'lac-rose' : 'lac' : c.t === 'l' ? 'eau' : c.t === 'h' ? 'dunes' : 'monts';
const lienSource = k => { const [s, i, t] = SOURCE[k]; return `<button class="lsource" data-a="source:${k}" aria-label="Voir ce moment dans la vidéo"><i ${img(sen(s).pas[i][3])}>${ic('PlayFilled')}</i><span>Vidéo<em> · ${mmss(t)}</em></span></button>`; };
const redit = a => `<button class="reecoute" data-a="${a}" aria-label="Réécouter">${ic('Sound')}</button>`;
const sons = (g, c, d) => `<div class="sonl"><span>${g}</span>${c}<span>${d}</span></div>`;
/* une liste : ligne par ligne (A) ou d'un coup (B). Seules les lignes oubliées reviennent. */
function listeCarte(c, k) {
  const g = S.lig || (S.lig = { n: 0, rate: new Set() }), seul = S.seules[k], N = c.fr.length, A1 = cfg.liste !== 'B', ordre = seul || c.fr.map((_, i) => i), vu = i => !ordre.includes(i) || (A1 ? ordre.indexOf(i) < g.n : S.dos);
  const tout = ordre.every(vu), der = A1 && !tout ? ordre[g.n - 1] : -1;
  g.tout = tout; g.reste = ordre.length - g.n;
  return { corps: `<div class="serre liste"><div class="s1"><div class="quest">${c.q}</div></div><div class="lignes ${A1 ? '' : 'serrees'}">${c.fr.map((x, i) => vu(i) ? `<div class="lig ${g.rate.has(i) ? 'oubli' : ''} ${i === der || !A1 || tout ? 'ouv' : ''}"><button class="num2" data-a="oubli:${i}" aria-pressed="${g.rate.has(i)}" aria-label="Ligne ${i + 1}${g.rate.has(i) ? ', à revoir' : ''}">${g.rate.has(i) ? ic('Undo') : i + 1}</button><span><b>${x}</b><span class="ar" lang="ar">${c.ar[i]}</span></span><button class="hp" data-a="son:l${i}" aria-label="Écouter la ligne ${i + 1}">${ic('Sound')}</button></div>` : `<div class="lig cachee1 ${A1 && ordre[g.n] === i ? 'proch' : ''}"><span class="num2">${i + 1}</span><span class="trou"></span></div>`).join('')}</div>${tout ? `<div class="note">${g.rate.size ? 'Seules ces lignes reviendront.' : 'Une ligne oubliée ? Touche son numéro.'}</div>` : ''}</div>`,
    pied: tout ? `${sons(lienSource(k), redit('son:carte'), `<button class="aideb" data-a="feuille:aide">${ic('Main')}Aide</button>`)}<div class="deux"><button class="pale" data-a="note:0">${ic('Undo')}${g.rate.size ? 'Revoir ' + g.rate.size : 'Tout revoir'}</button><button class="plein" data-a="note:1" ${g.rate.size ? 'disabled' : ''}>${ic('Check')}Je sais</button></div>`
      : A1 ? `${sons('', redit('son:carte'), '')}<button class="plein" data-a="ligne:1">${ic('Eye')}${g.n ? 'Ligne suivante' : 'Voir la première'}</button><button class="discret" data-a="ligne:tout">Tout voir</button>` : `${sons('', redit('son:carte'), '')}<button class="plein" data-a="voir">${ic('Eye')}Voir les ${N}</button>` };
}
E.cartes = () => {
  if (!S.file?.length) { const jf = jourFini(); return { scene: jf ? 'village' : 'lac-rose', type: 'plein', cl: 'net soir', seul: 1, corps: `<div class="bravo bas1"><h1>${jf ? 'Journée complète' : 'Cartes finies'}</h1><p>${jf ? S.opt.lumiere ? 'Ta famille voit ta lumière.' : 'La science se vit.' : 'Il reste ta leçon du jour.'}</p>${jf ? semaine() + foyer() : ''}</div>`, pied: `<button class="plein" data-a="onglet:jour">${ic('Check')}Terminer</button>${jf ? '' : `<button class="discret" data-a="reprendre">Voir ma leçon</button>`}` }; }
  const k = S.file[0], c = CARTES[k], d = S.dos, reste = new Set(S.file).size, tot = CARTES.length, ca = d ? '' : 'cache';
  const haut = `<header class="tete">${bt('retour', 'Close', 'Fermer')}<span class="barres">${CARTES.map((_, i) => `<i class="${i < tot - reste ? 'on' : ''}"></i>`).join('')}</span>${bt('oreille', 'EyeOff', 'Sans regarder')}</header>`;
  if (c.t === 'l') { const l = listeCarte(c, k); return { scene: carteFond(c), type: 'voile', seul: 1, corps: haut + l.corps, pied: l.pied }; }
  const mot = c.t === 'mot', h1 = mot ? `<div class="ar motg" lang="ar">${c.ar}</div><p class="sens ${ca}">${c.fr}</p>` : `<div class="quest">${c.q}</div>`;
  const bas = mot ? `<div class="ar phrase" lang="ar">${c.ph}</div><p class="${ca}">${c.d}</p>` : `<p class="rep ${ca}">${c.r}</p><div class="ar phrase cite ${ca}" lang="ar">${c.a}</div>`, rec = Object.values(S.recits)[0];
  return { scene: carteFond(c), type: 'voile', seul: 1, corps: `${haut}
    <div class="serre t-${c.t} ${c.nv ? 'nv' : ''} ${d ? 'dos' : ''}">${c.im ? `<button class="simg" data-a="source:${k}" aria-label="Voir ce moment dans la vidéo" ${img(c.im)}>${d ? `<span class="rp">${ic('PlayFilled')}</span>` : ''}</button>` : ''}<${mot ? 'button data-a="son:mot" aria-label="Écouter le mot"' : 'div'} class="s1">${c.nv ? '<em class="nvo">Nouveau</em>' : ''}${h1}</${mot ? 'button' : 'div'}><div class="s2">${bas}${d || mot ? '' : `<span class="cachee">${ic('Eye')}</span>`}</div><div class="note ${ca}">${c.n ? `<b>Note</b> ${c.n}` : ''}${c.s ? c.s : ''}</div></div>`,
    pied: `${sons(d ? lienSource(k) : '', redit(mot ? 'son:phrase' : 'son:carte'), `${d && !mot ? `<button class="aideb" data-a="feuille:aide">${ic('Main')}Aide</button>` : ''}${d && !mot && rec ? bt('dire:Ta voix. Maquette, sans son', 'Mic', 'Réécouter ce que tu as raconté', 'tavoix') : ''}`)}${d ? `<div class="deux"><button class="pale" data-a="note:0">${ic('Undo')}À revoir</button><button class="plein" data-a="note:1">${ic('Check')}Je sais</button></div>` : `<button class="plein" data-a="voir">${ic('Eye')}Voir</button>`}` };
};
E.oreille = () => { const o = S.o, c = mots[o.i % mots.length]; return { scene: 'lac', type: 'plein', cl: 'noir', seul: 1, corps: `<header class="tete">${bt('retour', 'Close', 'Fermer')}<h1></h1><span class="icone"></span></header><button class="oeil" data-a="oreille:sais"><span class="halo p${o.ph}">${ic(['Sound', 'Clock', 'Check'][o.ph])}</span><b>${['Écoute', 'Cherche', 'Je sais'][o.ph]}</b><small class="ar" lang="ar">${o.ph === 2 ? '' : c.ar}</small><small>${o.ph === 2 ? c.fr : ''}</small></button><p class="dodot">Touche n’importe où quand tu sais.</p>` }; };

/* --- les vidéos reçues : une seule à la fois ; pas de pastille rouge, pas de classement, le reste attend --- */
const aVoir = () => RECUES.map((_, k) => k).filter(k => !S.recu.vu.includes(k));
const recue = k => { const [de, s, i] = RECUES[k], p = sen(s).pas[i]; return { de, s, i, t0: p[0], qui: p[1], d: p[2], im: p[3] }; };
const entreeRecues = () => { const l = aVoir(), v = recue(l.length ? l[0] : S.recu.vu[0]); return `<button class="recue1" data-a="va:recues"><i ${img(v.im)}>${ic('PlayFilled')}</i><span><b>Pour toi</b><small>Les vidéos de ta famille</small></span>${ic('Right')}</button>`; };
const vignette = (k, i) => { const v = recue(k); return `<button class="mini9" data-a="recu:${k}" ${img(v.im)}><span class="rp">${ic(i)}</span><b>${esc(v.t0)}</b></button>`; };
E.recues = () => {
  const l = aVoir(), v = l.length ? recue(l[0]) : null, n = l.length - 1;
  return { scene: 'maison', type: 'rien', seul: 1, cl: 'recues', corps: `${tete('Pour toi', retour, bt('dire:Lu à voix haute. Maquette, sans son', 'Sound', 'Écouter cet écran'))}<div class="rec">
    ${v ? `<button class="recug" data-a="recu:${l[0]}" ${img(v.im)}><span class="pt">${moi(v.de, 'mini1')}De ${GENS[v.de][0]}</span><span class="rp">${ic('PlayFilled')}</span><b>${nb(v.t0)}</b></button>
    ${n ? `<p class="attend">${ic('Clock')}<span><b>${n}</b> autre${n > 1 ? 's' : ''} attend${n > 1 ? 'ent' : ''}. Ils viendront un par un.</span></p>` : ''}` : `<p class="attend">${ic('Check')}<span>Tu as tout vu.</span></p>`}
    <section><h2>${ic('Check')}Vues</h2><div class="defile">${S.recu.vu.map(k => vignette(k, 'Check')).join('')}</div></section>
    ${S.recu.aime.length ? `<section><h2 class="aime">${ic('Heart')}Aimées</h2><div class="defile">${S.recu.aime.map(k => vignette(k, 'Heart')).join('')}</div></section>` : ''}</div>` };
};
const vue1 = k => { if (k !== undefined && !S.recu.vu.includes(k)) S.recu.vu.unshift(k); };

/* --- la famille : se parler sans savoir lire --- */
E.famille = () => ({ scene: 'maison', type: 'hero', cl: 'fam', corps: `<div class="hero">${tete('Famille')}<div class="ens"><small>Cette semaine, ensemble</small><h2>${esc(SENTIERS[0].pas[2][0])}</h2><button class="plein" data-a="ensemble">${ic('PlayFilled')}Regarder ensemble</button></div></div><div class="corps">
  ${entreeRecues()}
  ${['famille', 'pere', 'mere', 'frere'].map(k => { const l = S.msgs[k], d = l[l.length - 1], [i, t] = d.x ? ['Chat', esc(d.x)] : d.voix ? ['Mic', 'Message vocal'] : d.fichier ? ['Fichier', d.fichier] : d.passage ? ['Main', 'Explique-moi ce passage'] : d.carte !== undefined ? ['Words', 'Une carte'] : ['PlayFilled', 'Une vidéo']; return `<button class="conv" data-a="va:conv:${k}">${moi(k, 'gd')}<span class="txt"><b>${k === 'famille' ? 'Toute la famille' : GENS[k][0]}</b><small>${ic(i)}<span>${t}</span></small></span>${pastille(S.nonLu[k])}</button>`; }).join('')}</div>` });
const vocal = (d, a = 'vocal') => `<button class="vocal" data-a="${a}"><span class="rp">${ic('PlayFilled')}</span>${mic3}<small>${d}</small></button>`;
const video = (s, i, plus, a, cls = '') => { const p = sen(s).pas[i]; return `<button class="lecm ${cls}" data-a="${a}" ${img(p[3])}><span class="rp">${ic('PlayFilled')}</span><b>${esc(p[0])}${plus}</b></button>`; };
const bande = (s, i, a, b) => { const d = sen(s).pas[i][2]; return `<u class="bande"><i style="left:${a / d * 100}%;width:${Math.max(4, (b - a) / d * 100)}%"></i></u>`; };
function bulle(m, g) {
  let c = '';
  if (m.x) c = `<span class="tx">${esc(m.x)}</span>${m.de !== 'moi' ? `<button class="lire" data-a="lire" aria-label="Écouter ce message">${ic('Sound')}</button>` : ''}`;
  else if (m.sur) c = video(m.sur[0], m.sur[1], `<small>${mmss(m.sur[2])}</small>`, 'passage:' + m.sur.join(':') + ':' + m.de, 'petit') + vocal(m.voix);
  else if (m.raconte) c = video(m.raconte[0], m.raconte[1], '', `lecon:${m.raconte[0]}:${m.raconte[1]}`, 'petit') + vocal(m.raconte[2]);
  else if (m.voix) c = vocal(m.voix);
  else if (m.passage) { const [s, i, a, b] = m.passage; c = `<div class="dem">${ic('Main')}Explique-moi</div>` + video(s, i, `<small>${mmss(a)} à ${mmss(b)}</small>${bande(s, i, a, b)}`, 'passage:' + m.passage.join(':') + ':' + m.de); }
  else if (m.fichier) c = `<button class="fic" data-a="dire:Ouvert dans le téléphone">${ic(m.fichier.endsWith('.jpg') ? 'Image' : 'Fichier')}${m.fichier}</button>`;
  else if (m.carte !== undefined) { const k = CARTES[m.carte]; c = `<div class="cartem">${m.aide ? `<div class="dem">${ic('Main')}Explique-moi</div>` : ''}${k.t === 'mot' ? `<span class="ar" lang="ar">${k.ar}</span><b>${k.fr}</b>` : `<b>${k.q}</b>${k.t === 'l' ? `<ol>${k.fr.map(x => `<li>${x}</li>`).join('')}</ol>` : `<span>${k.r}</span>`}<small>${k.s}</small>`}${lienSource(m.carte)}</div>`; }
  else if (m.lecon) c = video(m.lecon[0], m.lecon[1], '', 'lecon:' + m.lecon.join(':')); else c = carteCompil(m.com, 'dansmsg');
  return `<div class="msg ${m.de === 'moi' ? 'moi1' : ''}">${m.de !== 'moi' && g ? moi(m.de, 'pt') : ''}<div class="bu ${m.x ? 'txb' : ''}">${c}</div></div>`;
}
const POURQUOI = [['Extrait', 'Envoyer un moment'], ['Text', 'Sous-titres'], ['Words', 'Des cartes'], ['Keep', 'Durus se souvient'], ['Montee', 'Tu avances'], ['Casque', 'L’écoute continue']];
const bienvenue = () => `<div class="bienv" role="note"><div class="bt1"><b>Ici, on partage des vidéos</b>${bt('dire:Lu à voix haute. Maquette, sans son', 'Sound', 'Écouter l’explication')}${bt('chatvu', 'Close', 'Fermer l’explication')}</div><small>Mieux que WhatsApp pour ça :</small><ul>${POURQUOI.map(x => `<li>${ic(x[0])}<span>${x[1]}</span></li>`).join('')}</ul></div>`;
E.conv = v => ({ scene: 'maison', type: 'rien', seul: 1, bas: 1, cl: 'chat', corps: `<div class="fil">${S.msgs[v.id].map(m => bulle(m, v.id === 'famille')).join('')}${S.ecrit === v.id ? `<div class="msg">${moi(v.id === 'famille' ? 'mere' : v.id, 'pt')}<div class="bu tape"><i></i><i></i><i></i></div></div>` : ''}</div>`,
  barre: `<header class="tete convt">${retour}${moi(v.id)}<h1>${v.id === 'famille' ? 'Toute la famille' : GENS[v.id][0]}</h1></header>`,
  pied: `${S.chatVu ? '' : bienvenue()}<div class="vite"><button data-a="mot:${v.id}:Merci !">${ic('Heart')}Merci</button><button data-a="mot:${v.id}:D’accord">${ic('Check')}Oui</button><button data-a="mot:${v.id}:Ce soir ?">${ic('Crescent')}Ce soir</button></div><div class="ecrire">${bt('feuille:joindre:' + v.id, 'Ajout', 'Joindre')}<input id="msg" placeholder="Écrire" autocomplete="off" enterkeyhint="send"><button class="rondbtn" data-a="envoi:${v.id}" aria-label="Parler ou envoyer">${ic('Mic')}</button></div>` });

/* ---------- réagir au moment exact (un cœur, BarakAllahu fik, ta voix) et envoyer 3 minutes d'une longue vidéo ----------
   Aucun compteur, aucun classement : une marque est posée sur une seconde, la personne la voit à cette seconde. */
const coteIci = () => S.duo?.cote === 'lui' ? 'lui' : 'moi';
const dest = () => S.duo?.k || 'mere';
const deQui = k => k === 'frere' ? 'ton frère' : k === 'pere' || k === 'mere' ? 'ton fils' : 'ta famille';
const reacs = (mot = false) => `<button class="rc coeur" data-a="reac:coeur" aria-label="Un cœur à ce moment">${ic('Heart')}<span>Un cœur</span></button><button class="rc bk" data-a="reac:baraka" aria-label="Dire BarakAllahu fik à ce moment">${ic('Dua')}<span>BarakAllahu fik</span></button><button class="rc" data-a="parler:moment" aria-label="${mot ? 'Laisser un mot après ce passage' : 'Laisser ta voix à ce moment'}">${ic('Mic')}<span>Ma voix</span></button>`;
/* la vidéo regardée : {cle, t (seconde de la vidéo), début et longueur de la barre affichée} */
const regard = () => vue().n === 'clip' ? { cle: S.cl.src.t0, t: S.cl.a + S.cl.t, a: S.cl.a, d: dClip() } : { cle: S.l.t0, t: S.l.t, a: 0, d: S.l.d };
const marques = r => S.marques.filter(m => m.cle === r.cle && m.t >= r.a && m.t <= r.a + r.d);
const dans = (r, m) => r.t >= m.t && r.t < m.t + D_BULLE;
/* la marque touchée d'abord ; sinon la plus récente des marques de l'autre */
const active = () => { const r = regard(), l = marques(r); return l.includes(S.choisie) && dans(r, S.choisie) ? S.choisie : l.filter(m => m.cote !== coteIci() && dans(r, m)).sort((a, b) => b.t - a.t)[0]; };
const ICM = { coeur: 'Heart', baraka: 'Dua', voix: 'Mic' };
/* jamais l'une sur l'autre : chacune à au moins ECART (en % de la barre) de sa voisine, dans l'ordre du temps */
const ECART = 13.5, NOMR = { coeur: 'Un cœur', baraka: 'BarakAllahu fik', voix: 'La voix' };
const epingles = () => { const r = regard(), l = marques(r).sort((a, b) => a.t - b.t), e = Math.min(ECART, 100 / Math.max(1, l.length - 1)), x = l.map(m => (m.t - r.a) / r.d * 100);
  x.forEach((v, i) => { x[i] = Math.max(v, i ? x[i - 1] + e : 0); });
  for (let i = x.length - 1; i >= 0; i--) x[i] = Math.min(x[i], i === x.length - 1 ? 100 : x[i + 1] - e);
  return l.map((m, i) => `<button class="ep ${m.type} ${m.cote === coteIci() ? 'mienne' : ''} ${m === S.choisie ? 'on' : ''}" style="left:${x[i].toFixed(2)}%" data-a="rejoue:${S.marques.indexOf(m)}" aria-label="Revoir : ${NOMR[m.type]}"><i>${ic(ICM[m.type])}</i></button>`).join(''); };
const bulleM = m => { if (!m) return ''; const lui = coteIci() === 'lui', mien = m.cote === coteIci(); return `<div class="bm ${m.type}">${moi(mien ? lui ? dest() : 'moi' : lui ? 'moi' : dest(), 'gd')}<span><small>De ${mien ? 'toi' : lui ? deQui(dest()) : GENS[dest()][0]}</small>${m.type === 'voix' ? vocal(m.d) : `<b>${ic(ICM[m.type])}${m.type === 'baraka' ? 'BarakAllahu fik' : 'Un cœur'}</b>`}</span></div>`; };
const zoneBulle = () => { const m = active(); S.bm = m || null; return `<div class="bulles" id="bulle" role="status">${bulleM(m)}</div>`; };
/* chez le proche : une carte courte qui donne envie. La longueur de la leçon n'est écrite nulle part. */
E.chezm = () => { const m = S.duo.envoi, k = dest(); return { scene: m.im, type: 'rien', seul: 1, corps: `${tete('Pour toi', retour)}<div class="chezm"><div class="chez">${moi(k, 'mini1')}<span>Le téléphone de ${GENS[k][0]}</span></div>
  <button class="grandcourt" data-a="voirclip" ${img(m.im)}><span class="pt">${moi('moi', 'mini1')}De ${deQui(k)}</span><span class="rp">${ic('PlayFilled')}</span><span class="ct"><em>${m.n / 60} min</em><b>${nb(m.t0)}</b><small>${esc(simple(m.qui).replace(/^Cheikh /, ''))}</small></span></button><p>Quand tu veux.</p></div>` }; };
E.clip = () => {
  const c = S.cl, m = c.src, lui = coteIci() === 'lui', tetec = `<header class="tete">${retour}<span class="titrec">${moi(lui ? 'moi' : dest(), 'mini1')}<b>De ${lui ? deQui(dest()) : GENS[dest()][0]}</b></span><span class="icone"></span></header>`;
  if (c.fini) return { scene: m.im, type: 'plein', cl: 'net', seul: 1, corps: `${tetec}<div class="bravo finc"><span class="gdr">${anneau(1, 'clos1')}${ic('Check')}</span><h1>Tu veux la suite ?</h1><p>La leçon continue, au même moment.</p></div>`,
    pied: `<div class="reacs">${reacs(true)}</div><button class="plein brille" data-a="clip:suite">${ic('PlayFilled')}Continuer la leçon</button><button class="discret" data-a="clip:revoir">Revoir ce passage</button>` };
  return { scene: m.im, type: 'plein', cl: 'net', seul: 1, corps: `<div class="court clipc">${tetec}
    <button class="centre" data-a="clip:joue" aria-label="${c.joue ? 'Pause' : 'Lecture'}">${c.joue ? `<span class="grandes va">${'<i></i>'.repeat(15)}</span>` : `<span class="disque">${ic('PlayFilled')}</span>`}</button>
    <div class="cbas">${zoneBulle()}${savant(m.qui)}<h2>${nb(m.t0)}</h2><div class="pistel"><button class="piste" data-a="piste:clip" aria-label="Avancer dans le passage"><u><i id="av"></i></u></button>${epingles()}</div>
    <div class="temps"><span id="tps"></span><span>${mmss(dClip())}</span></div><div class="reacs">${reacs()}</div>
    <button class="plein" data-a="clip:suite">${ic('PlayFilled')}Continuer la leçon</button><button class="simu" data-a="clip:fin">Maquette : aller à la fin</button></div></div>` };
};
/* le proche ouvre le passage ; en démonstration « réagir », il y a au moins de quoi voir arriver les marques */
function ouvreClip() {
  const m = S.duo.envoi, a = m.a; let t = 0;
  if (S.duo.mode === 'reac') {
    let l = S.marques.filter(x => x.cle === m.t0 && x.cote === 'moi' && x.t >= a && x.t <= a + (m.n || D_CLIP));
    if (!l.length) { l = [['coeur', 4], ['baraka', 14], ['voix', 26]].map(([type, x]) => ({ cle: m.t0, type, t: a + x, d: '0:09', cote: 'moi' })); S.marques.push(...l); }
    t = Math.max(0, Math.min(...l.map(x => x.t)) - a - 1);
  }
  S.cl = { src: m, a, t, joue: true, fini: false };
}
const dClip = () => S.cl?.src.n || D_CLIP;
const passageDe = (a, n = D_CLIP) => { const l = S.l; return { n, t0: l.t0, qui: l.seg ? l.seg[l.k].q[0] : l.qui, im: l.im, d: l.d, a: Math.round(Math.max(0, Math.min(a, l.d - n))) }; };

/* --- le lecteur : une leçon, même sans image, a toujours l'air vivante --- */
const CHAINES = ['Mon sentier', 'Compilations', 'Rappels'];
const SOUST = mots.map(c => ({ ar: c.ph, fr: c.d, mot: c.ar, sens: c.fr })); // phrases des cartes, comme exemple
const stIdx = () => Math.floor(S.l.t / 6) % SOUST.length;
const sousTitre = () => { const x = SOUST[stIdx()]; return `<small class="exlab">Exemple</small><p class="ar" lang="ar">${x.ar}</p><p class="stf">${x.fr}</p><div class="motd"><b class="ar" lang="ar">${x.mot}</b><span>${x.sens}</span></div>`; };
const visage = (n, cls = '') => `<span class="visage ${cls} ${fawzan(n) ? '' : 'sans'}" ${fawzan(n) ? img('fawzan') : ''}>${fawzan(n) ? '' : ic('Mic')}</span>`;
E.lecteur = () => {
  const l = S.l, c = l.compil && com(l.compil), m = S.mots, tard = S.tard.some(x => x.t0 === l.t0), src = l.s || l.vs;
  if (c && !l.seg) { let t = 0; l.seg = c.ex.map((e, i) => { const o = { i, d: t, q: e }; t += e[1]; return o; }); }
  const k = l.seg ? l.seg.filter(x => x.d <= l.t).pop().i : 0; l.k = k; const qui = c ? c.ex[k][0] : l.qui; l.st = stIdx();
  const im = !l.seg ? l.im : ['mer', 'dunes', 'lac-rose', 'monts', 'lac', 'route'][k % 6], ond = `<span class="grandes ${l.joue ? 'va' : ''}" aria-hidden="true">${Array.from({ length: 21 }, (_, i) => `<i style="--h:${(.25 + .75 * Math.abs(Math.sin(i * 1.7) * Math.cos(i * .6))).toFixed(2)};--d:${(i % 7) * -.17}s"></i>`).join('')}</span>`;
  const ex = l.expl, aid = l.s ? S.aides.filter(a => a.s === l.s && a.i === l.i && a.ok) : [];
  const portrait = cfg.ecoute === 'B' && !ex; // le savant à l'écran : jamais de sous-titres sous lui
  const milieu = m ? `<div class="stmot"><small>Ton mot</small><b class="ar" lang="ar">${mots[m.i].ar}</b><p>${mots[m.i].fr}</p><div class="deux"><button class="pale" data-a="motr:passe">Passer</button><button class="pale" data-a="motr:sais">${ic('Check')}Je sais</button></div></div>`
    : `<div class="vsav">${portrait ? visage(qui) : ''}${ond}</div>${ex ? `<div class="expl">${moi(ex.qui, 'gd')}<div><b>${ex.demande ? GENS[ex.qui][0] + ' ne comprend pas ce passage' : GENS[ex.qui][0] + ' t’explique ce passage'}</b>${ex.demande ? `<button class="plein" data-a="parler:repond">${ic('Mic')}Expliquer</button>` : vocal('0:12')}</div></div>` : ''}${portrait ? '' : `<div class="st" id="st">${sousTitre()}</div>`}`;
  return { scene: m ? 'lac-rose' : im, type: 'plein', cl: 'viv ec' + (cfg.ecoute || 'A') + (ex ? ' avecx' : ''), seul: 1, corps: `<div class="vivant"><header class="tete">${bt('retour', 'Down', 'Réduire, ça continue')}${l.ch !== undefined ? `<div class="chn">${bt('chaine:-1', 'Gauche', 'Avant')}<b>${CHAINES[l.ch]}</b>${bt('chaine:1', 'Right', 'Après')}</div>` : l.ens ? `<div class="ensv">${['pere', 'mere', 'moi'].map(k => moi(k, 'mini1')).join('')}<b>Ensemble</b></div>` : '<span></span>'}${bt('dodo', 'Crescent', 'Minuteur pour dormir', S.dodo ? 'on' : '')}</header>
    <div class="vmil">${milieu}</div>
    <div class="vbas">${m ? '' : zoneBulle()}<div class="vtitre"><h2>${nb(l.t0)}</h2><div class="vq"><span>${esc(simple(qui).replace(/^Cheikh /, ''))}</span><button class="recob" data-a="recommander">${ic('Heart')}Recommander</button></div></div>
    ${l.seg ? `<div class="segs">${l.seg.map(x => `<button style="flex:${x.q[1]}" data-a="aller:${x.d}" aria-label="Extrait ${x.i + 1}"><u><i data-seg="${x.i}"></i></u></button>`).join('')}</div>` : `<div class="pistel"><button class="piste" data-a="piste:film" aria-label="Avancer dans la vidéo"><u><i id="av"></i>${ex ? `<s style="left:${ex.a / l.d * 100}%;width:${Math.max(2.5, (ex.b - ex.a) / l.d * 100)}%"></s>` : ''}</u></button>${ex ? '' : aid.map(a => `<button class="repere" style="left:${a.b / l.d * 100}%" data-a="passage:${a.s}:${a.i}:${a.a}:${a.b}:${a.qui}" aria-label="${GENS[a.qui][0]} t’explique">${moi(a.qui, 'mini1')}</button>`).join('')}${m ? '' : epingles()}</div>`}
    <div class="temps"><span id="tps"></span><span>${l.seg ? `Extrait ${k + 1} sur ${l.seg.length}` : mmss(l.d)}</span></div>
    <div class="cmd"><button data-a="film:-${SAUT}" aria-label="Reculer de 15 secondes">${ic('Moins')}<em>15</em></button><button class="disque" data-a="film:joue" aria-label="${l.joue ? 'Pause' : 'Lecture'}">${ic(l.joue ? 'PauseFilled' : 'PlayFilled')}</button>${l.seg ? `<button data-a="extrait:1" aria-label="Extrait suivant">${ic('Next')}</button>` : `<button data-a="film:${SAUT}" aria-label="Avancer de 15 secondes">${ic('Plus')}<em>15</em></button>`}</div>
    <div class="reacs">${reacs()}<button class="rc momb" data-a="moment" aria-label="Envoyer ce moment, 3 minutes">${ic('Extrait')}<span>Envoyer 3 min</span></button></div>
    ${l.seg ? `<button class="plein" data-a="resterlong" id="rest">${ic('PlayFilled')}Rester sur cette leçon</button>` : ''}
    <div class="outils"><button data-a="feuille:rate">${ic('Undo')}J’ai raté</button>${src ? `<button data-a="demander">${ic('Main')}Explique</button>` : ''}<button data-a="envoyer">${ic('Gens')}Envoyer</button><button class="${tard ? 'on' : ''}" data-a="garder">${ic(tard ? 'KeepFilled' : 'Keep')}Plus tard</button></div>
    <button class="simu" data-a="film:fin">Maquette : aller à la fin</button></div></div>` };
};
E.fini = v => {
  const s = v.s && sen(v.s), suite = s && !complet(s);
  if (!s) return { scene: 'mer', type: 'plein', seul: 1, corps: `<div class="bravo"><span class="gdr">${anneau(1, 'clos1')}${ic('Check')}</span><h1>Tu as tout vu</h1></div>`, pied: `<button class="plein" data-a="va:compils">${ic('Films')}Une autre</button><button class="discret" data-a="retour">Terminer</button>` };
  const cle = v.s + ':' + v.i, n = resteCartes();
  return { scene: s.pas[Math.min(v.i + 1, s.pas.length - 1)][3], type: 'plein', seul: 1, corps: `<div class="bravo">${marches(S.faits[s.id], s.pas.length)}<h1>Une marche de plus</h1>
    <div class="gestes"><button data-a="parler:raconte" class="${S.recits[cle] ? 'fait' : ''}"><i>${ic(S.recits[cle] ? 'Check' : 'Mic')}</i>${S.recits[cle] ? 'Raconté' : 'Raconte'}</button><button data-a="parler:pratique" class="${S.pratique ? 'fait' : ''}"><i>${ic(S.pratique ? 'Check' : 'Leaf')}</i>Je l’applique</button></div></div>`,
    pied: `${n ? `<button class="plein" data-a="cartes">${ic('Words')}${n > 1 ? 'Tes ' + n + ' cartes' : 'Ta dernière carte'}</button>` : suite ? `<button class="plein" data-a="lecon:${s.id}:${ici(s)}">${ic('PlayFilled')}Étape suivante</button>` : `<button class="plein" data-a="onglet:sentier">${ic('Path')}Le sentier</button>`}<div class="deux">${n && suite ? `<button class="pale" data-a="lecon:${s.id}:${ici(s)}">${ic('Next')}La suite</button>` : ''}<button class="pale" data-a="${n ? 'voirsentier' : 'onglet:jour'}">${n ? ic('Montee') + 'Sentier' : 'Terminer'}</button></div>` };
};

/* ---------- feuilles et fenêtres ---------- */
const choixGens = (a, l = ['mere', 'pere', 'frere']) => `<div class="qui">${l.map(k => `<button data-a="${a}:${k}">${moi(k, 'gd')}<b>${GENS[k][0]}</b></button>`).join('')}</div>`;
const inter = (k, i, t, d) => `<button class="ligne inter" data-a="opt:${k}" role="switch" aria-checked="${!!S.opt[k]}">${ic(i)}<span><b>${t}</b><small>${d}</small></span><u class="${S.opt[k] ? 'on' : ''}"></u></button>`;
const F = {
  recit: () => `<h2>Qui récite ?</h2><div class="rg">${RECITATEURS.map((r, k) => `<button data-a="recit:${k}" class="${k === S.c.qui ? 'on' : ''}"><i ${img(DISQUES[k])}>${k === S.c.qui ? ic('Check') : ''}</i><b>${esc(r)}</b></button>`).join('')}</div>`,
  sens: () => `<h2>${esc(SOURATES[S.c.n - 1][1])}</h2><div class="sensb"><b>${ic('Text')}Ce que ça veut dire</b>${gris([38, 24, 30, 26, 44])}<small>${VIENDRA}</small></div><div class="sensb"><b>${ic('OpenBook')}L’explication</b>${gris([30, 40, 22, 44, 34, 18])}<small>${VIENDRA}</small></div><p>${ic('Sound')}La récitation continue.</p>`,
  sentiers: () => `<h2>Quel sentier ?</h2><div class="sg">${SENTIERS.map(s => `<button data-a="mon:${s.id}" ${img(PAYS[s.id])} class="${s.id === S.mon ? 'on' : ''}"><span class="rnd">${anneau((S.faits[s.id] || 0) / s.pas.length)}<b>${complet(s) ? ic('Check') : S.faits[s.id] || 0}</b></span><span><b>${s.nom}</b><small>${s.pas.length} étapes</small></span></button>`).join('')}</div>`,
  etape: j => { const s = sen(S.mon), i = ici(s); return `<h2>${esc(s.pas[j][0])}</h2><p>Chaque étape prépare la suivante.</p><button class="plein" data-a="lecon:${s.id}:${i}">${ic('PlayFilled')}D’abord l’étape ${i + 1}</button><button class="discret" data-a="lecon:${s.id}:${j}">Ouvrir quand même</button>`; },
  aide: () => `<h2>Qui peut t’expliquer ?</h2><p>La personne voit ta carte entière, et la vidéo au bon moment.</p>${choixGens('aide')}`,
  passage: () => { const [a, b] = S.pass, l = S.l, [s, i] = l.s ? [l.s, l.i] : l.vs; return `<h2>Quel passage ?</h2>${video(s, i, `<small>${mmss(a)} à ${mmss(b)}</small>${bande(s, i, a, b)}`, 'pass:0', 'large1')}<div class="deux"><button class="pale" data-a="pass:-15" ${a ? '' : 'disabled'}>${ic('Moins')}Plus tôt</button><button class="pale" data-a="pass:15" ${b - a > 15 ? '' : 'disabled'}>${ic('Plus')}Plus court</button></div><h2>Qui peut t’expliquer ?</h2>${choixGens('aide')}`; },
  rate: () => `<h2>Tu as raté un bout ?</h2><div class="rates">${[[15, '15 s', 'une phrase'], [60, '1 min', 'une idée'], [300, '5 min', 'on m’a parlé']].map(x => `<button data-a="rater:${x[0]}">${ic('Moins')}<b>${x[1]}</b><small>${x[2]}</small></button>`).join('')}</div>`,
  pour: () => { const d = S.pourD; return `<h2>Pour qui ?</h2><div class="qui multi"><button class="on" disabled>${moi('moi', 'gd')}<b>Toi</b></button>${['mere', 'pere', 'frere'].map(k => `<button data-a="pour:${k}" class="${S.pour.has(k) ? 'on' : ''}" aria-pressed="${S.pour.has(k)}">${moi(k, 'gd')}<b>${GENS[k][0]}</b></button>`).join('')}</div><ul class="points"><li>${ic('Montee')}Ta voix reste sur la leçon, dans ton sentier.</li><li>${ic('Words')}Elle revient avec tes cartes.</li><li>${ic('Heart')}Écoute qui veut. Personne ne voit qui a écouté.</li></ul><button class="plein" data-a="raconter:${d}">${ic(S.pour.size ? 'Send' : 'Check')}${S.pour.size ? 'Garder et envoyer' : 'Garder pour moi'}</button>`; },
  /* recommander : un proche, puis discrètement (conseillé) ou avec son nom. Jamais de « vu » */
  reco: () => `<h2>Recommander à qui ?</h2>${choixGens('recoqui')}`,
  recomment: k => `<div class="qui1">${moi(k, 'gd')}<h2>${GENS[k][0]}</h2></div><button class="mode on" data-a="recoenvoi:${k}:0">${ic('EyeOff')}<span><b>Discrètement</b><small>Sans ton nom</small></span><em>${ic('Star')}Conseillé</em></button><button class="mode" data-a="recoenvoi:${k}:1">${moi('moi', 'mini1')}<span><b>Avec mon nom</b><small>${GENS[k][0]} saura que c’est toi</small></span></button><p class="calme">Tu ne verras jamais si c’est regardé.</p>`,
  recofait: a => { const [k, nom] = a.split(':'); return `<div class="recook"><span class="gdr">${anneau(1, 'clos1')}${ic('Check')}</span><h2>C’est recommandé</h2><p>${+nom ? 'Avec ton nom.' : 'Sans ton nom.'} Aucune alerte.</p></div><button class="plein" data-a="chez:${k}:${nom}">${ic('Eye')}Voir chez ${GENS[k][0]}</button><button class="discret" data-a="feuille:">Terminer</button>`; },
  /* envoyer un moment : un appui sur « Envoyer ce moment », un appui sur la personne */
  moment: () => { const { a, n = D_CLIP } = S.moment, l = S.l, x = SOUST[Math.floor(a / 30) % SOUST.length], pc = v => Math.min(100, v / l.d * 100).toFixed(2);
    return `<h2>Quel passage ?</h2><div class="apercu" ${img(l.im)}><em>${ic('Extrait')}${n / 60} min</em><b>${nb(l.t0)}</b></div>
    <div class="frise" role="img" aria-label="Passage choisi de ${mmss(a)} à ${mmss(a + n)}. Tu es à ${mmss(l.t)}"><u><i style="left:${pc(a)}%;width:${pc(n)}%"></i><s style="left:${pc(l.t)}%"></s></u><div><span>0:00</span><b>${mmss(a)} à ${mmss(a + n)}</b><span>${mmss(l.d)}</span></div><small><s></s>Tu es ici · ${mmss(l.t)}</small></div>
    <div class="deux"><button class="pale" data-a="mom:-30" ${a > 0 ? '' : 'disabled'}>${ic('Moins')}30 s avant</button><button class="pale" data-a="mom:30" ${a + n < l.d ? '' : 'disabled'}>${ic('Plus')}30 s après</button></div>
    <div class="stm"><small class="exlab">Exemple · au début du passage</small><p class="ar" lang="ar">${x.ar}</p><p class="stf">${x.fr}</p></div>
    <div class="durees" role="group" aria-label="Longueur">${[1, 2, 3, 5].map(m => `<button data-a="momd:${m * 60}" class="${m * 60 === n ? 'on' : ''}" aria-pressed="${m * 60 === n}" ${m * 60 > l.d ? 'disabled' : ''}>${m} min</button>`).join('')}</div>
    <h2>À qui ?</h2>${choixGens('momenvoi')}<button class="wab" data-a="wa">${ic('Send')}Envoyer par WhatsApp</button>`; },
  wa: () => { const a = S.moment.a, l = S.l; return `<h2>Par WhatsApp</h2><div class="wam"><p>Regarde ce moment.</p><button class="walien" data-a="walien" aria-label="Ouvrir le lien"><i ${img(l.im)}>${ic('PlayFilled')}</i><span><b>${nb(l.t0)}</b><u>Lien Durus · à ${mmss(a)}</u></span></button></div><p class="calme">Toucher le lien ouvre ce moment dans Durus.</p><button class="plein" data-a="waenvoi">${ic('Send')}Envoyer</button><p class="calme">Maquette : rien n’est envoyé.</p>`; },
  momfait: k => `<div class="recook"><span class="gdr">${anneau(1, 'clos1')}${ic('Check')}</span><h2>Envoyé ${A_QUI[k]}</h2><p>${S.duo.envoi.n / 60} minute${S.duo.envoi.n > 60 ? 's' : ''}, rien de plus.</p></div><button class="plein" data-a="cote:lui">${ic('Eye')}Voir chez ${GENS[k][0]}</button><button class="discret" data-a="feuille:">Terminer</button>`,
  joindre: k => `<h2>Envoyer</h2><div class="qui">${[['PlayFilled', 'Leçon', 'lecon'], ['Films', 'Compilation', 'com'], ['Words', 'Carte', 'carte'], ['Image', 'Photo', 'photo'], ['Fichier', 'Fichier', 'fichier']].map(x => `<button data-a="joint:${k}:${x[2]}"><i>${ic(x[0])}</i><b>${x[1]}</b></button>`).join('')}</div>`,
  profil: () => `<div class="qui1">${moi('moi', 'gd')}<h2>À ma façon</h2></div><div class="couls"><button data-a="couleur:A" class="${cfg.couleur !== 'B' ? 'on' : ''}" style="background-image:url(img/dunes-nuit.webp)">${ic('Crescent')}Nuit</button><button data-a="couleur:B" class="${cfg.couleur === 'B' ? 'on' : ''}" style="background-image:url(img/dunes-j.webp)">${ic('Sun')}Jour</button></div>
    ${inter('gros', 'Text', 'Écrire plus gros', 'Tout devient plus grand')}${inter('voix', 'Sound', 'Lire à voix haute', 'Durus dit ce qui est écrit')}${inter('lumiere', 'Gens', 'Ma famille voit ma lumière', 'Jamais ce que tu regardes')}
    <button class="ligne" data-a="emporter">${ic(S.emporte >= 100 ? 'Check' : 'Download')}<span><b>${S.emporte >= 100 ? 'Dans ton téléphone' : 'Emporter mon sentier'}</b><small>Marche sans Internet</small></span></button><button class="ligne" data-a="maj:propose">${ic('Star')}<span><b>Mise à jour</b><small>Revoir la fenêtre</small></span></button>`,
  voix: x => `<div class="enr"><h2>${{ raconte: 'Qu’est-ce qui t’a touché ?', pratique: 'Que vas-tu faire ?', repond: 'Explique avec tes mots', moment: 'Ton mot, à ce moment' }[x] || 'Je t’écoute'}</h2><span class="halo p1">${ic('Mic')}</span>${mic3}<b id="chrono">0:00</b><div class="deux"><button class="pale" data-a="feuille:">Annuler</button><button class="plein" data-a="parle:${x}">${ic(['pratique', 'raconte'].includes(x) ? 'Check' : 'Send')}${{ pratique: 'Garder', raconte: 'Fini' }[x] || 'Envoyer'}</button></div></div>`,
};
const feuille = () => { if (!S.feuille) return ''; const [f, a] = S.feuille.split('/'); return `<div class="voileb" data-a="feuille:"><div class="feuille" role="dialog">${F[f](a)}</div></div>`; };
const NVS = [['Casque', 'Ta place est gardée'], ['Crescent', 'Invocations du soir'], ['Mosquee', 'Ta semaine']];
const nvs = () => `<div class="nvs">${NVS.map(x => `<span><i>${ic(x[0])}</i>${x[1]}</span>`).join('')}</div>`;
const majf = () => { const m = S.maj; if (!m) return ''; return `<div class="majf nuit ${m}" role="dialog" aria-label="Mise à jour"><div class="majim" style="background-image:url(img/dunes-nuit.webp)"></div><small class="faux1">simulé</small><div class="majc">${m === 'propose' ? `<span class="pretm">${ic('Check')}Déjà téléchargée</span><h1>Durus est<br>encore meilleure</h1>${nvs()}<button class="plein brille" data-a="maj:go">Mettre à jour ${ic('Right')}</button><p>Quelques secondes. Tu ne perds rien.</p><button class="discret" data-a="maj:tard">Plus tard</button>` : m === 'cours' ? `<span class="gdr">${anneau(0, 'majr')}<b id="majp">0</b></span><h1>Presque prêt</h1><p>Rien à faire.</p>` : `<span class="gdr">${anneau(1, 'clos1')}${ic('Check')}</span><h1>C’est à jour !</h1><p>Merci. Voici tes nouveautés.</p>${nvs()}<button class="plein brille" data-a="maj:fin">${ic('PlayFilled')}Découvrir</button>`}</div></div>`; };

/* ---------- dessin : le paysage reste en place, seul le contenu change ---------- */
let derniere = '', sceneN = '';
function scene(n) {
  if (n === sceneN) return; sceneN = n;
  const d = document.createElement('i'); d.style.backgroundImage = `url(img/${n}.webp)`; fond.append(d);
  requestAnimationFrame(() => requestAnimationFrame(() => d.classList.add('la1')));
  setTimeout(() => { while (fond.children.length > 1 && fond.lastElementChild !== fond.firstElementChild) fond.firstElementChild.remove(); }, 900);
}
/* le petit lecteur : le même partout, il garde ta place */
function miniLecteur(n) {
  if (!S.son || ['lecteurcoran', 'lecteur', 'shorts', 'cartes', 'oreille', 'fini', 'test', 'zikr', 'chez', 'chezm', 'clip'].includes(n)) return '';
  const co = S.son === 'coran', c = S.c, l = S.l, m = !co && S.mots, j = co ? c.joue : l.joue;
  return `<div class="mini"><button class="t" data-a="${co ? 'va:lecteurcoran' : 'va:lecteur'}" aria-label="Rouvrir"><i ${img(co ? 'dunes-nuit' : l.im)}>${j ? mic3 : ''}</i><span><b ${m ? 'class="ar" lang="ar"' : ''}>${co ? esc(SOURATES[c.n - 1][1]) : m ? mots[m.i].ar : esc(l.t0)}</b><small>${co ? 'Coran' : m ? mots[m.i].fr : l.compil ? 'Compilation' : `<span id="mtps"></span>`}</small></span></button><button data-a="mini:recule" aria-label="Reculer de 15 secondes">${ic('Moins')}<em>15</em></button><button data-a="mini:joue" aria-label="${j ? 'Pause' : 'Écouter'}">${ic(j ? 'PauseFilled' : 'PlayFilled')}</button><button data-a="mini:stop" aria-label="Arrêter">${ic('Close')}</button><u><i id="mav"></i></u></div>`;
}
function dessine(garde = true) {
  if (!boite) return;
  const v = vue(), r = E[v.n](v), cle = JSON.stringify(v), z0 = vueEl.querySelector('.zone'), meme = garde && cle === derniere, y = meme && z0 ? z0.scrollTop : 0, yl = meme && vueEl.querySelector('.lignes')?.scrollTop;
  const xs = meme ? [...vueEl.querySelectorAll('.defile,.recits')].map(x => x.scrollLeft) : [], msg = meme ? vueEl.querySelector('#msg')?.value || '' : '';
  const af = meme && ['q', 'msg'].includes(document.activeElement?.id) && document.activeElement.id, change = cle !== derniere; derniere = cle;
  const app = boite.querySelector('.app');
  const sombre = r.type === 'plein' && /\b(net|noir)\b/.test(r.cl || ''), jour = cfg.couleur === 'B' && !sombre;
  app.className = `app ${jour ? 'jour' : 'nuit'} ty-${r.type} ${r.cl || ''} ${S.opt.gros ? 'gros' : ''}`;
  app.scrollTo(0, 0); vueEl.scrollTo(0, 0);
  scene(r.scene + (jour ? '-j' : '')); fond.style.transform = '';
  const actif = [...S.pile].reverse().map(p => p.n).find(n => ONGLETS.includes(n)) || 'jour', mini = miniLecteur(v.n);
  vueEl.innerHTML = `<div class="etat"><span>${new Date().toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' })}</span><span>maquette</span></div>${S.duo && ['lecteur', 'chezm', 'clip'].includes(v.n) ? `<div class="duo" role="group" aria-label="Voir les deux côtés">${[['moi', 'Toi', 'moi'], ['lui', 'Chez ' + GENS[dest()][0], dest()]].map(([c, t, g]) => `<button data-a="cote:${c}" ${coteIci() === c ? 'class="on" disabled' : ''}>${moi(g, 'mini1')}${t}</button>`).join(ic('Right'))}</div>` : ''}${r.barre || ''}${r.barre ? mini : ''}
    <div class="zone ${change ? 'entre' : ''}">${r.corps}</div>${r.pied ? `<div class="pied">${r.pied}</div>` : ''}${r.barre ? '' : mini}
    ${r.seul ? '' : `<nav class="onglets">${ONGLETS.map(n => `<button data-a="onglet:${n}" class="${n === actif ? 'a' : ''}" ${n === actif ? 'aria-current="page"' : ''}><i>${ic(ICO[n])}</i><span>${NOMS[n]}</span>${n === 'famille' ? pastille(Object.values(S.nonLu).reduce((a, b) => a + b, 0)) : ''}</button>`).join('')}</nav>`}
    ${feuille()}${S.notif ? `<button class="notif" data-a="${S.notif.a}">${moi(S.notif.qui)}<span><b>${GENS[S.notif.qui][0]}</b><small>${S.notif.t}</small></span>${ic('Right')}</button>` : ''}${majf()}<div class="dit" role="status" hidden></div>`;
  const z = vueEl.querySelector('.zone'); z.scrollTop = r.bas ? z.scrollHeight : y; if (yl) z.querySelector('.lignes')?.scrollTo(0, yl);
  if (r.vers && !meme) { const e = z.querySelector(r.vers); if (e) z.scrollTop = e.offsetTop + (e.offsetParent === z ? 0 : e.offsetParent.offsetTop) - z.clientHeight * .56; }
  z.addEventListener('scroll', () => { if (r.type !== 'rien') fond.style.transform = `translateY(${-Math.min(r.type === 'hero' ? z.scrollTop * .35 : z.scrollTop * .03, 260)}px)`; }, { passive: true }); z.dispatchEvent(new Event('scroll'));
  vueEl.querySelectorAll('.defile,.recits').forEach((x, i) => { if (xs[i]) x.scrollLeft = xs[i]; });
  if (msg) { q$('#msg').value = msg; q$('.rondbtn').innerHTML = ic('Send'); }
  if (af) q$('#' + af)?.focus({ preventScroll: true });
  if (S.opt.voix && change) { const h = q$('.zone h1')?.textContent || q$('.zone h2')?.textContent; if (h) dire('Lu à voix haute : ' + h); }
  S.anime = false; avance();
  const NOMF = { moment: 'Envoyer 3 min', wa: 'WhatsApp', passage: 'Coup de main', aide: 'Coup de main', profil: 'À ma façon', reco: 'Recommander', voix: 'Micro', pour: 'Raconte', joindre: 'Joindre', rate: 'J’ai raté', etape: 'Étape', sentiers: 'Choix du sentier', recit: 'Récitateurs', sens: 'Comprendre' };
  const NOMV = { conv: 'Conversation', recues: 'Vidéos reçues', lecteur: 'Leçon', lecteurcoran: 'Lecture du Coran', cartes: 'Cartes', oreille: 'Sans regarder', zikr: 'Invocations', fini: 'Étape finie', test: 'Test', compils: 'Compilations', shorts: 'Short', chez: 'Chez le proche', chezm: 'Chez le proche', clip: 'Passage reçu' };
  const ou = S.maj ? 'Mise à jour' : (NOMS[v.n] || NOMV[v.n] || v.n) + (S.feuille ? ', ' + (NOMF[S.feuille.split('/')[0]] || 'menu') : '');
  boite.dispatchEvent(new CustomEvent('ecran', { detail: ou, bubbles: true }));
}
const q$ = s => boite.querySelector(s);
let tDit = 0;
function dire(t) { const d = q$('.dit'); if (!d) return; d.textContent = t; d.hidden = false; clearTimeout(tDit); tDit = setTimeout(() => { const e = q$('.dit'); if (e) e.hidden = true; }, 2600); }
/* le son s'arrête seulement si l'écran d'après a son propre son ; la place est toujours gardée */
function quitter(vers) {
  if (vers === 'shorts') { S.court.fin = null; S.court.joue = true; if (S.court.t >= D_COURT) S.court.t = 0; } else S.court.joue = false;
  if (['shorts', 'cartes', 'oreille', 'zikr'].includes(vers)) { S.c.joue = false; pauseFilm(); }
  S.feuille = null; S.voix = null; if (vers !== 'test') S.test = null;
}
const pauseFilm = () => { if (S.l?.joue) { S.l.joue = false; S.l.arret = Date.now(); } };
/* après une vraie pause, on reprend 5 secondes avant : on retrouve le fil */
function joueFilm() { const l = S.l; if (l.joue) return false; l.joue = true; S.c.joue = false; if (S.z) S.z.joue = false; S.son = 'film'; if (l.arret && Date.now() - l.arret > 4000 && l.t > 5) { l.t -= 5; l.arret = 0; return true; } return false; }
function aller(v) { quitter(v.n); S.pile.push(v); dessine(false); }
const larg = (s, f) => { const e = q$(s); if (e) e.style.width = Math.min(1, Math.max(0, f)) * 100 + '%'; }, tourne = (s, f) => { const e = q$(s); if (e) e.style.strokeDashoffset = 100 - f * 100; };
/* met à jour les barres sans tout redessiner */
function avance() {
  const n = vue().n, c = S.c, l = S.l;
  if (n === 'lecteurcoran') { larg('#av', c.t / D_CORAN); if (c.fin !== null) tourne('.ensuite .av1', c.fin / 3); if (c.coeur) tourne('.phase .av1', c.pt / 3); }
  if (n === 'shorts') { larg('#av', S.court.t / D_COURT); larg('#av2', S.court.t / D_COURT); tourne('#suiv .av1', S.court.fin === null ? 0 : S.court.fin / 3); q$('#suiv').classList.toggle('compte', S.court.fin !== null); }
  if (n === 'lecteur' && l) { larg('#av', l.t / l.d); if (l.seg) { l.seg.forEach(x => larg(`[data-seg="${x.i}"]`, (l.t - x.d) / x.q[1])); const s = l.seg[l.k]; q$('#rest')?.classList.toggle('presse', s.d + s.q[1] - l.t < 4); } q$('#tps').textContent = mmss(l.t); const st = q$('#st'); if (st && stIdx() !== l.st) { l.st = stIdx(); st.innerHTML = sousTitre(); st.classList.remove('entre2'); void st.offsetWidth; st.classList.add('entre2'); } }
  if (n === 'clip' && !S.cl.fini) { larg('#av', S.cl.t / dClip()); q$('#tps').textContent = mmss(S.cl.t); }
  if ((n === 'clip' && !S.cl.fini || n === 'lecteur' && l && !S.mots) && q$('#bulle')) { const m = active() || null; if (m !== S.bm) { S.bm = m; q$('#bulle').innerHTML = bulleM(m); } }
  if (q$('#mav')) { larg('#mav', S.son === 'coran' ? c.t / D_CORAN : l.t / l.d); const e = q$('#mtps'); if (e) e.textContent = mmss(l.t) + ' sur ' + mmss(l.d); }
  if (n === 'zikr' && !S.z.fini) { const h = zLignes(); if (S.z.h !== h) { S.z.h = h; q$('#ztexte').innerHTML = h; } }
  if (S.maj === 'cours') { tourne('.majr .av1', S.majt); q$('#majp').textContent = Math.round(S.majt * 100); }
  if (S.voix !== null && q$('#chrono')) q$('#chrono').textContent = mmss(S.voix);
}
function sourate(n, t = 0) { Object.assign(S.c, { n, t, joue: true, fin: null, ph: 0, pt: 0, tour: 1, verset: 1 }); pauseFilm(); S.son = 'coran'; }
function finSourate() { S.c.t = 0; S.vus.add(S.c.n); if (S.c.boucle) return dire('Elle recommence'); S.c.fin = 3; }
function ouvreFilm(o) { quitter('lecteur'); if (['lecteur', 'fini'].includes(vue().n)) S.pile.pop(); S.c.joue = false; S.mots = null; S.son = 'film'; S.l = { joue: true, t: 0, ...o }; S.pile.push({ n: 'lecteur' }); dessine(false); }
const leconFilm = (id, i) => { const s = sen(id), p = s.pas[+i]; return { s: id, i: +i, t0: p[0], qui: p[1], d: p[2], im: p[3], t: (S.avance[id + ':' + i] || 0) * p[2] }; };
const compilFilm = id => { const c = com(id); return { compil: id, t0: c.t, d: duree(c), im: IMG[c.sujet] }; };
function compte(l) { if (!l.s) return; const f = S.faits[l.s] || 0; if (l.i === f) S.faits[l.s] = f + 1; delete S.avance[l.s + ':' + l.i]; S.leconJour = true; }
/* fin : devant l'écran, on choisit ; en écoute, deux mots reviennent, puis la suite part seule */
function finFilm() {
  const l = S.l, devant = vue().n === 'lecteur';
  vue1(l.recu);
  if (devant && l.ch === undefined) {
    S.pile.pop(); S.l = null; S.son = null; S.feuille = null;
    if (l.vs) { quitter(vue().n); return dessine(false); }
    compte(l); if (l.s) { S.anime = true; S.pile.push({ n: 'fini', s: l.s, i: l.i }); } else S.pile.push({ n: 'fini' });
    return dessine(false);
  }
  compte(l); S.mots = { i: 0, t: 0 }; if (!S.feuille) dessine();
}
function suiteFilm() {
  const l = S.l; S.mots = null; let o;
  if (l.s) { const s = sen(l.s), n = l.i + 1; o = n < s.pas.length ? leconFilm(l.s, n) : null; } else if (l.compil) o = compilFilm(COMPILATIONS[(COMPILATIONS.findIndex(c => c.id === l.compil) + 1) % COMPILATIONS.length].id); else { const k = SEULES.findIndex(p => p[0] === l.t0); o = seuleFilm((k + 1) % SEULES.length); }
  if (!o) { S.l = null; S.son = null; if (vue().n === 'lecteur') S.pile.pop(); } else S.l = { joue: true, ...(l.ch !== undefined ? { ch: l.ch } : {}), t: 0, ...o };
  dessine();
}
const seuleFilm = k => { const p = SEULES[k]; return { t0: p[0], qui: p[1], d: p[2], im: p[3] }; };
function court(d) { S.court = { i: (S.court.i + d + COURTS.length) % COURTS.length, t: 0, joue: true, fin: null }; }
function repond(k, m, ms = 1400, a) { const st = S; S.ecrit = k; setTimeout(() => { if (S !== st) return; S.ecrit = null; S.msgs[k].push(m); if (m.sur) { const x = S.aides.find(y => y.s === m.sur[0] && y.i === m.sur[1] && y.b === m.sur[3]); if (x) x.ok = 1; } if (vue().n === 'conv' && vue().id === k) return dessine(); S.nonLu[k] = (S.nonLu[k] || 0) + 1; if (S.voix !== null || S.feuille) return; S.notif = { qui: m.de, t: m.sur || m.voix ? 'T’explique avec sa voix' : m.x, a: a || 'va:conv:' + k }; dessine(); setTimeout(() => { if (S === st) { S.notif = null; q$('.notif')?.remove(); } }, 4500); }, ms); }
const finVoix = () => { S.voix = null; if (S.reprise === 'film' && S.l) joueFilm(); else if (S.reprise === 'coran') S.c.joue = true; S.reprise = null; };
const suitPile = n => { if (vue().n !== n) S.pile.push({ n }); };

const A = {
  onglet(n) { quitter(n); S.duo = null; S.pile = [{ n }]; S.sujet = null; S.q = ''; dessine(false); },
  va(n, id) {
    S.notif = null; if (n === 'conv') delete S.nonLu[id];
    if (n !== 'explorer') S.sujet = null;
    if (ONGLETS.includes(n)) return A.onglet(n);
    if (n === 'compils' && vue().n === 'fini') S.pile.pop();
    aller(id ? { n, id } : { n });
  },
  retour() {
    if (S.duo?.cote === 'lui' && (vue().n === 'chezm' || vue().n === 'clip' && S.duo.mode === 'reac')) return A.cote('moi');
    if (vue().n === 'clip') { S.pile.pop(); return dessine(false); }
    if (vue().n === 'lecteur' && S.duo?.cote === 'lui') { S.pile.pop(); S.l = null; S.son = null; S.feuille = null; return dessine(false); }
    if (vue().n === 'lecteur') S.duo = null;
    if (vue().n === 'explorer' && S.sujet !== null) { S.sujet = null; return dessine(false); }
    if (vue().n === 'chez') { const m = S.chezMoi; S.pile = m.pile; S.l = m.l; S.son = m.son; quitter(vue().n); return dessine(false); }
    const etait = vue().n, l = S.l; if (etait === 'lecteur' && l?.vs) { S.l = null; S.son = null; } else if (l) delete l.expl;
    if (etait === 'zikr') S.z.joue = false;
    if (S.pile.length > 1) S.pile.pop(); else S.pile = [{ n: 'jour' }]; while (vue().n === 'lecteur') S.pile.pop(); quitter(vue().n); dessine(false);
  },
  reprendre() { const s = sen(S.mon), f = complet(s) ? SENTIERS.find(x => !complet(x)) || s : s; S.mon = f.id; A.lecon(f.id, ici(f)); },
  casque() { const s = sen(S.mon), id = complet(s) ? SENTIERS.find(x => !complet(x)).id : s.id, l = S.l?.s === id && S.l; if (l) { l.ch = 0; joueFilm(); return aller({ n: 'lecteur' }); } ouvreFilm({ ...leconFilm(id, ici(sen(id))), ch: 0 }); },
  chaine(d) { const ch = (S.l.ch + +d + CHAINES.length) % CHAINES.length, s = sen(S.mon); ouvreFilm({ ch, ...(ch === 0 ? leconFilm(s.id, ici(s)) : ch === 1 ? compilFilm('priere-1') : seuleFilm(0)) }); },
  grimper() { // il défile jusqu'à l'étape, elle brille, puis elle s'ouvre
    const z = q$('.zone'), e = q$('#ici'), s = sen(S.mon), i = ici(s), st = S; z.scrollTo({ top: e.offsetTop + e.offsetParent.offsetTop - z.clientHeight * .5, behavior: 'smooth' }); e.classList.add('brille'); setTimeout(() => { if (S === st && vue().n === 'sentier') A.lecon(s.id, i); }, 800);
  },
  mon(id) { S.mon = id; S.sujet = null; S.q = ''; quitter('sentier'); S.pile = [{ n: 'sentier' }]; dessine(false); },
  lecon(id, i) { S.mon = id; const l = S.l; if (l && l.s === id && l.i === +i && !l.vs) { S.feuille = null; delete l.expl; joueFilm(); if (vue().n === 'fini') S.pile.pop(); return vue().n === 'lecteur' ? dessine() : aller({ n: 'lecteur' }); } ouvreFilm(leconFilm(id, i)); },
  seule(k) { ouvreFilm(seuleFilm(k)); },
  compil(id) { ouvreFilm(compilFilm(id)); },
  recu(k) { const v = recue(+k); ouvreFilm({ recu: +k, vs: [v.s, v.i], t0: v.t0, qui: v.qui, d: v.d, im: v.im }); },
  tard(k) { const x = S.tard[k]; ouvreFilm({ t0: x.t0, qui: x.qui, d: x.d, im: x.im }); },
  ensemble() { A.lecon('fond', 2); S.l.ens = 1; dessine(); },
  /* une carte ramène à la seconde exacte de la vidéo ; « retour » ramène à la carte */
  source(k) { const [s, i, t] = SOURCE[k], p = sen(s).pas[i]; ouvreFilm({ vs: [s, i], t0: p[0], qui: p[1], d: p[2], im: p[3], t: Math.max(0, t - 5) }); dire('La vidéo, au moment de ta carte'); },
  /* un passage demandé : on arrive un peu avant, pour le contexte */
  passage(s, i, a, b, qui) { S.notif = null; const p = sen(s).pas[+i], dem = qui !== 'moi' && !S.aides.some(x => x.s === s && x.i === +i && x.a === +a); ouvreFilm({ vs: [s, +i], t0: p[0], qui: p[1], d: p[2], im: p[3], t: Math.max(0, a - 20), ...(qui === 'moi' ? {} : { expl: { qui, a: +a, b: +b, demande: dem } }) }); dire('20 s avant, pour comprendre'); },
  demander() { const l = S.l; S.attend = l.joue; pauseFilm(); S.pass = [Math.max(0, Math.floor(l.t) - 45), Math.max(15, Math.floor(l.t))]; S.feuille = 'passage'; dessine(); },
  pass(d) { const p = S.pass; if (+d < 0) p[0] = Math.max(0, p[0] - 15); else if (+d) p[0] = Math.min(p[1] - 15, p[0] + 15); dessine(); if (d === '0') dire('C’est ce passage qui part'); },
  aide(k) {
    const etait = S.feuille; S.feuille = null; if (S.attend && S.l) joueFilm(); S.attend = false;
    if (etait === 'passage') { const l = S.l, [s, i] = l.s ? [l.s, l.i] : l.vs, [a, b] = S.pass; S.aides.push({ s, i, a, b, qui: k }); S.msgs[k].push({ de: 'moi', passage: [s, i, a, b] }); repond(k, { de: k, voix: '0:12', sur: [s, i, a, b] }, 2600, `passage:${s}:${i}:${a}:${b}:${k}`); }
    else { S.msgs[k].push({ de: 'moi', carte: S.file[0], aide: 1 }); repond(k, { de: k, voix: '0:12' }, 2600); }
    dessine(); dire('Demandé ' + A_QUI[k]);
  },
  film(x) { const l = S.l; if (x === 'joue') { if (l.joue) { pauseFilm(); return dessine(); } const r = joueFilm(); dessine(); return r && dire('Repris 5 s avant'); } if (x === 'fin') return finFilm(); l.t = Math.max(0, Math.min(l.d - 1, l.t + +x)); if (l.seg) return dessine(); avance(); },
  rater(n) { const l = S.l; l.t = Math.max(0, l.t - n); S.feuille = null; joueFilm(); dessine(); dire('Repris à ' + mmss(l.t)); },
  aller(t) { S.l.t = +t; dessine(); },
  extrait(d) { const l = S.l, x = l.seg[l.k + +d]; if (!x) return finFilm(); l.t = x.d; dessine(); },
  resterlong() { const l = S.l, x = l.seg[l.k]; S.l = { t0: l.t0, qui: x.q[0], im: l.im, d: 2700, t: 600 + l.t - x.d, joue: true, ...(l.ch !== undefined ? { ch: l.ch } : {}) }; dessine(); dire('Tu restes, au même moment'); },
  motr(x) { const m = S.mots; if (x === 'sais') S.sus.add(mots[m.i].k); m.t = 0; if (++m.i >= mots.length) return suiteFilm(); dessine(); },
  recommander() {
    const court = vue().n === 'shorts', k = COURTS[S.court.i], l = S.l;
    S.reco = court ? { court: S.court.i, t0: k[0], qui: k[1], im: k[3], d: k[2] } : { t0: l.t0, qui: l.seg ? l.seg[l.k].q[0] : l.qui, im: l.im, d: l.d };
    if (court) S.court.joue = false; else { S.attend = l.joue; pauseFilm(); }
    S.feuille = 'reco'; dessine();
  },
  recoqui(k) { S.feuille = 'recomment/' + k; dessine(); },
  recoenvoi(k, nom) { S.feuille = `recofait/${k}:${nom}`; dessine(); },
  chez(k, nom) { S.attend = false; if (S.l) pauseFilm(); S.chezMoi = { pile: [...S.pile], l: S.l, son: S.son }; aller({ n: 'chez', id: k, nom }); },
  pourtoi() { const r = S.reco; if (r.court !== undefined) return A.short(r.court); ouvreFilm({ t0: r.t0, qui: r.qui, d: r.d, im: r.im }); },
  envoyer() { const l = vue().n === 'shorts' ? null : S.l; S.msgs.famille.push({ de: 'moi', ...(l?.compil ? { com: l.compil } : l?.s ? { lecon: [l.s, l.i] } : l?.vs ? { lecon: l.vs } : { x: 'À regarder : ' + (l ? l.t0 : COURTS[S.court.i][0]) }) }); dire('Envoyé à la famille'); repond('famille', { de: 'pere', x: 'Merci ! Je la regarde ce soir.' }, 2800); },
  garder() { const k = COURTS[S.court.i], x = vue().n === 'shorts' ? { t0: k[0], qui: k[1], im: k[3], d: k[2] } : { t0: S.l.t0, qui: S.l.qui || 'Compilation', im: S.l.im, d: S.l.d }, i = S.tard.findIndex(y => y.t0 === x.t0); i < 0 ? S.tard.push(x) : S.tard.splice(i, 1); dessine(); dire(i < 0 ? 'Gardée dans Explorer' : 'Retirée'); },
  voirsentier() { quitter('sentier'); S.pile = [{ n: 'sentier' }]; S.anime = true; dessine(false); },
  clos() { dire('Il s’ouvre au bout du sentier'); }, dire(t) { dire(t); },
  rep(x) { const t = S.test; if (x === 'suite') { t.i++; t.rep = null; if (t.i >= QUIZ.length && !t.apres) S.avant = t.ok; } else { t.rep = +x; if (+x === QUIZ[t.i][1]) t.ok++; } dessine(); },
  sourate(n) { S.feuille = null; if (S.c.n !== +n || S.son !== 'coran') sourate(+n); else { S.c.joue = true; pauseFilm(); } suitPile('lecteurcoran'); dessine(false); },
  fav(k) { const f = S.favs[k]; if (f.z) return A.zikr(f.z, f.i); sourate(f.n, f.t * D_CORAN); suitPile('lecteurcoran'); dessine(false); },
  coran(x) {
    const c = S.c; pauseFilm(); S.son = 'coran';
    if (x === 'joue') c.joue = !c.joue; else if (x === 'recule') { c.t = Math.max(0, c.t - SAUT); c.fin = null; avance(); return dire('15 s en arrière'); } else if (x === 'boucle') { c.boucle = !c.boucle; c.fin = null; } else if (x === 'coeur') { c.coeur = !c.coeur; Object.assign(c, { ph: 0, pt: 0, tour: 1, verset: 1, fin: null, joue: true }); }
    else if (x === 'garde') { const i = estFav(); i < 0 ? S.favs.push({ n: c.n, t: c.t / D_CORAN, nom: SOURATES[c.n - 1][1], im: DISQUES[c.n % 6] }) : S.favs.splice(i, 1); dessine(); return dire(i < 0 ? 'Gardé dans Coran. Un appui, et ça joue d’ici' : 'Retiré'); }
    else if (x === 'fin') { c.coeur = false; c.joue = true; finSourate(); } else if (x === 'suite') sourate(c.n % 114 + 1); else sourate(x === '1' ? c.n % 114 + 1 : Math.max(1, c.n + +x));
    dessine(); if (x === 'fin' && c.boucle) dire('Elle recommence'); if (x === 'boucle') dire(c.boucle ? 'En boucle' : 'Elle ne se répète plus');
  },
  zikr(q, i = 0) { const o = S.z || { son: true, rep: false, sens: false }; S.z = { ...o, q, i: +i, lig: 0, ph: 0, t: 0, joue: true, fini: false, h: '' }; aller({ n: 'zikr' }); },
  zk(x) {
    const z = S.z, ou = (i) => Object.assign(z, { i, lig: 0, ph: 0, t: 0, joue: true, att: 0 });
    if (x === 'suite') { if (z.i + 1 < LIGNES.length) ou(z.i + 1); else z.fini = true; } else if (x === 'avant') ou(Math.max(0, z.i - 1));
    else if (x === 'joue') z.joue = !z.joue; else if (x === 'son') { z.son = !z.son; ou(z.i); }
    else if (x === 'rep') { z.rep = !z.rep; z.son = true; ou(z.i); } else if (x === 'sens') z.sens = !z.sens;
    else { const i = S.favs.findIndex(f => f.z === z.q && f.i === z.i); i < 0 ? S.favs.push({ z: z.q, i: z.i, nom: `${zNom(z)}, n° ${z.i + 1}`, im: z.q === 'matin' ? 'dunes' : 'lac' }) : S.favs.splice(i, 1); dessine(); return dire(i < 0 ? 'Gardée dans Coran' : 'Retirée'); }
    dessine(); if (x === 'rep') dire(z.rep ? 'Tu répètes après chaque ligne' : 'Ça continue sans s’arrêter');
  },
  saut(n) { const z = q$('.zone'), e = q$('#s' + n), f = q$('.sauts'); z.scrollTo({ top: z.scrollTop + e.getBoundingClientRect().top - z.getBoundingClientRect().top - f.offsetHeight - 12 }); boite.querySelectorAll('.sauts button').forEach(b => b.classList.toggle('on', b.dataset.a === 'saut:' + n)); },
  recit(k) { S.c.qui = +k; S.feuille = null; dessine(); dire(RECITATEURS[k]); },
  dodo() { const l = [0, 15, 30, 60]; S.dodo = l[(l.indexOf(S.dodo || 0) + 1) % 4]; dessine(); dire(S.dodo ? 'Le son s’arrête dans ' + S.dodo + ' min' : 'Minuteur retiré'); },
  mini(x) { const co = S.son === 'coran', o = co ? S.c : S.l; if (x === 'recule') { o.t = Math.max(0, o.t - SAUT); avance(); return dire('15 s en arrière'); } if (x === 'joue') { if (co) o.joue = !o.joue; else if (o.joue) pauseFilm(); else if (joueFilm()) { dessine(); return dire('Repris 5 s avant'); } } else { o.joue = false; S.c.fin = null; S.mots = null; S.son = null; if (!co) S.l = null; } dessine(); if (x === 'stop') dire('Ta place est gardée'); },
  short(i) { S.court = { i: +i, t: 0, joue: true, fin: null }; aller({ n: 'shorts' }); },
  court(x) { const c = S.court; if (x === 'suivant') { court(1); return dessine(false); } if (c.fin !== null) { c.fin = null; c.joue = false; } else { if (c.t >= D_COURT) c.t = 0; c.joue = !c.joue; } dessine(); },
  rester() { const k = COURTS[S.court.i]; ouvreFilm({ t0: k[0], qui: k[1], im: k[3], d: k[2], t: Math.min(k[2] - 5, k[4] + S.court.t) }); dire('Tu restes, au même moment'); },
  cartes() { if (vue().n === 'fini') S.pile.pop(); if (cartesFaites()) S.sus.clear(); S.file = CARTES.map((_, i) => i).filter(i => !S.sus.has(i)); S.dos = false; S.lig = null; S.seules = {}; aller({ n: 'cartes' }); },
  voir() { S.dos = true; dessine(); A.son('phrase'); },
  ligne(x) { const g = S.lig, k = S.file[0], N = (S.seules[k] || CARTES[k].fr).length; g.n = x === 'tout' ? N : g.n + 1; dessine(); const e = [...boite.querySelectorAll('.lig.ouv')].pop(); if (x !== 'tout') q$('.lig.proch')?.scrollIntoView({ block: 'nearest' }); if (x !== 'tout') e?.scrollIntoView({ block: 'nearest' }); if (x !== 'tout') e?.querySelector('.hp').classList.add('bat'); },
  oubli(i) { const r = S.lig.rate; r.has(+i) ? r.delete(+i) : r.add(+i); dessine(); },
  son(x) { const b = x[0] === 'l' ? q$(`[data-a="son:${x}"]`) : q$(x === 'mot' ? '.motg' : '.reecoute'); if (!b) return; b.classList.remove('bat'); void b.offsetWidth; b.classList.add('bat'); },
  note(x) { const k = S.file.shift(); if (x === '0') { S.file.push(k); if (S.lig?.rate.size) S.seules[k] = [...S.lig.rate].sort((a, b) => a - b); else delete S.seules[k]; } else S.sus.add(k); S.dos = false; S.lig = null; dessine(!!S.file.length); q$('.serre')?.classList.add('glisse'); },
  oreille(x) { if (x === 'sais') { if (S.o.ph !== 2) { S.o.ph = 2; S.o.t = 0; return dessine(); } S.o = { i: S.o.i + 1, ph: 0, t: 0 }; return dessine(); } S.o = { i: 0, ph: 0, t: 0 }; aller({ n: 'oreille' }); },
  sujet(k) { S.sujet = +k; dessine(false); },
  dicter() { const b = q$('.micg'), st = S; b.classList.add('ecoute'); q$('#q').placeholder = 'Je t’écoute…'; setTimeout(() => { if (S === st && vue().n === 'explorer') { S.q = 'prière'; dessine(); } }, 1500); },
  mot(k, ...x) { S.msgs[k].push({ de: 'moi', x: x.join(':') }); repond(k, { de: k === 'famille' ? 'mere' : k, x: 'Avec plaisir !' }); dessine(); },
  envoi(k) { const c = q$('#msg'), x = c.value.trim(); if (!x) return A.parler('conv,' + k); c.value = ''; S.msgs[k].push({ de: 'moi', x }); repond(k, { de: k === 'famille' ? 'mere' : k, x: 'Bien reçu, merci !' }); dessine(); q$('#msg').focus({ preventScroll: true }); },
  joint(k, t) { S.feuille = null; const s = sen(S.mon); S.msgs[k].push({ de: 'moi', ...{ lecon: { lecon: [s.id, ici(s)] }, com: { com: 'priere-1' }, carte: { carte: 2 }, photo: { fichier: 'Photo.jpg' }, fichier: { fichier: 'Notes.pdf' } }[t] }); repond(k, { de: k === 'famille' ? 'pere' : k, x: 'Merci !' }); dessine(); },
  chatvu() { S.chatVu = true; dessine(); },
  vocal(_, b) { boite.querySelectorAll('.vocal').forEach(x => x.classList.toggle('va', x === b && !x.classList.contains('va'))); dire('Maquette, sans son'); },
  lire(_, b) { b.classList.remove('bat'); void b.offsetWidth; b.classList.add('bat'); dire('Lu à voix haute. Maquette, sans son'); },
  reac(type) {
    const r = regard(); S.marques.push({ cle: r.cle, t: r.t, type, cote: coteIci() }); if (type === 'coeur' && S.l?.recu !== undefined && vue().n === 'lecteur') { vue1(S.l.recu); if (!S.recu.aime.includes(S.l.recu)) S.recu.aime.unshift(S.l.recu); }
    dessine();
    const e = document.createElement('i'); e.className = 'vole ' + type; e.innerHTML = ic(ICM[type]); q$('.app').append(e); setTimeout(() => e.remove(), 1100);
    dire('Posé à ce moment');
  },
  rejoue(k) {
    const m = S.marques[+k]; S.choisie = m;
    if (vue().n === 'clip') Object.assign(S.cl, { t: Math.max(0, m.t - S.cl.a), joue: true, fini: false }); else { S.l.t = m.t; joueFilm(); S.l.t = m.t; }
    dessine(); if (m.type === 'voix') q$('#bulle .vocal')?.classList.add('va');
  },
  moment() { const l = S.l; S.attend = l.joue; pauseFilm(); S.moment = { a: passageDe(l.t - 60).a, n: D_CLIP }; S.feuille = 'moment'; dessine(); },
  mom(d) { S.moment.a = passageDe(S.moment.a + +d, S.moment.n).a; dessine(); },
  momd(n) { S.moment.n = +n; S.moment.a = passageDe(S.moment.a, +n).a; dessine(); },
  momenvoi(k) { S.duo = { mode: 'moment', cote: 'moi', k, envoi: passageDe(S.moment.a, S.moment.n) }; S.feuille = 'momfait/' + k; dessine(); },
  wa() { S.feuille = 'wa'; dessine(); },
  waenvoi() { A.feuille(''); dire('Maquette : rien n’est envoyé'); },
  walien() { S.duo = { mode: 'moment', cote: 'moi', k: 'mere', envoi: passageDe(S.moment.a, S.moment.n) }; A.cote('lui'); A.voirclip(); },
  /* les deux côtés : « Toi » (tu retrouves ta vidéo), « Chez … » (son téléphone) */
  cote(c) {
    const o = S.duo; S.feuille = null;
    if (c === 'moi') { Object.assign(S, { pile: [...o.retour.pile], l: o.retour.l, son: o.retour.son }); o.cote = 'moi'; const rep = o.mode === 'reac' && S.l && S.marques.filter(m => m.cote === 'lui' && m.cle === S.l.t0).pop();
      if (S.l) joueFilm(); if (rep) { S.l.t = Math.max(0, rep.t - 1.5); S.choisie = null; } return dessine(false); }
    if (S.attend && S.l) joueFilm(); S.attend = false;
    if (o.mode === 'reac' || !o.envoi) o.envoi = passageDe(S.l.t - (o.mode === 'reac' ? 20 : 60));
    pauseFilm(); o.retour = { pile: [...S.pile], l: S.l, son: S.son }; o.cote = 'lui'; S.son = null; S.l = null;
    if (o.mode === 'reac') { ouvreClip(); S.pile = [{ n: 'clip' }]; } else S.pile = [{ n: 'chezm' }];
    dessine(false);
  },
  voirclip() { ouvreClip(); aller({ n: 'clip' }); },
  clip(x) {
    const c = S.cl;
    if (x === 'joue') c.joue = !c.joue; else if (x === 'fin') { c.t = dClip(); c.fini = true; } else if (x === 'revoir') Object.assign(c, { t: 0, fini: false, joue: true });
    else { const m = c.src; ouvreFilm({ t0: m.t0, qui: m.qui, im: m.im, d: m.d, t: Math.min(m.d - 5, c.a + c.t) }); return dire('Tu continues au même moment'); }
    dessine();
  },
  parler(x) { S.reprise = S.son === 'film' && S.l?.joue ? 'film' : S.son === 'coran' && S.c.joue ? 'coran' : null; S.voix = 0; S.feuille = 'voix/' + x; S.c.joue = false; pauseFilm(); dessine(); },
  parle(x) {
    const d = mmss(Math.max(1, S.voix)); finVoix(); S.feuille = null;
    if (x === 'moment') { const r = regard(); S.marques.push({ cle: r.cle, t: r.t, type: 'voix', d, cote: coteIci() }); dessine(); return dire('Ta voix reste à ce moment'); }
    if (x === 'pratique') { S.pratique = { d, fait: false }; dessine(); return dire('Gardé dans Aujourd’hui'); }
    if (x === 'raconte') { S.pour = new Set(); S.pourD = d.replace(':', '.'); S.feuille = 'pour'; return dessine(); }
    if (x === 'repond') { const e = S.l.expl; S.msgs[e.qui].push({ de: 'moi', voix: d, sur: [...S.l.vs, e.a, e.b] }); delete S.l.expl; dessine(); return dire('Envoyé ' + A_QUI[e.qui]); }
    const k = x.split(',')[1]; S.msgs[k].push({ de: 'moi', voix: d }); repond(k, { de: k === 'famille' ? 'mere' : k, x: 'Merci, je t’écoute.' }); dessine();
  },
  pour(k) { S.pour.has(k) ? S.pour.delete(k) : S.pour.add(k); dessine(); },
  raconter(d) { const v = vue(), n = S.pour.size; d = d.replace('.', ':'); S.recits[v.s + ':' + v.i] = d; S.pour.forEach(k => S.msgs[k].push({ de: 'moi', raconte: [v.s, v.i, d] })); S.feuille = null; dessine(); dire(n ? 'Gardé sur la leçon, et envoyé' : 'Gardé sur la leçon'); },
  pratiquefaite() { S.pratique.fait = true; dessine(); dire('La science se vit.'); },
  feuille(x, a) { if (S.voix !== null) finVoix(); if (!x && S.attend && S.l) joueFilm(); S.attend = false; S.feuille = x ? a !== undefined ? x + '/' + a : x : null; dessine(); },
  opt(k) { S.opt[k] = !S.opt[k]; dessine(); dire(k === 'gros' ? S.opt.gros ? 'Plus gros partout' : 'Taille normale' : k === 'voix' ? S.opt.voix ? 'Durus lit chaque écran. Maquette, sans son' : 'Durus ne lit plus' : S.opt.lumiere ? 'Ta famille voit ta lumière' : 'Ta famille ne voit rien'); },
  couleur(x) { cfg.couleur = x; dessine(); boite.dispatchEvent(new CustomEvent('couleur', { detail: x, bubbles: true })); },
  emporter() { S.emporte = 1; const st = S, e = q$('[data-a="emporter"]'); e.classList.add('charge'); setTimeout(() => { if (S !== st) return; S.emporte = 100; if (S.feuille === 'profil') dessine(); dire('Prêt sans Internet'); }, 1600); },
  maj(x) { S.feuille = null; if (x === 'propose') S.maj = 'propose'; else if (x === 'go') { S.maj = 'cours'; S.majt = 0; } else { if (x === 'fin') majFaite = true; S.aMaj = x === 'tard'; S.maj = null; if (x === 'fin') { S.pile = [{ n: 'jour' }]; } } dessine(x !== 'fin'); if (x === 'tard') dire('Elle te sera proposée à la prochaine ouverture'); },
};
function piste(quoi, ev, b) {
  const r = b.getBoundingClientRect(), f = ev.detail === 0 ? .5 : Math.min(1, Math.max(0, (ev.clientX - r.left) / r.width));
  if (quoi === 'coran') { S.c.t = f * D_CORAN; S.c.fin = null; } else if (quoi === 'clip') { S.cl.t = f * dClip(); } else if (quoi === 'court') { S.court.t = f * D_COURT; S.court.fin = null; S.court.joue = true; } else S.l.t = f * S.l.d;
  avance();
}
function tick() {
  const m = performance.now(), dt = topo ? Math.min(1, (m - topo) / 1000) : 0; topo = m;
  if (!boite || !S || document.hidden) return;
  if (S.maj === 'cours') { S.majt += dt / 3; if (S.majt >= 1) { S.maj = 'fini'; return dessine(); } return avance(); }
  if (S.maj) return;
  if (S.voix !== null) { S.voix += dt; return avance(); }
  const c = S.c, k = S.court, n = vue().n, l = S.l, z = S.z;
  if (S.son === 'coran' && c.joue) {
    if (c.fin !== null) { c.fin -= dt; if (c.fin <= 0) { sourate(c.n % 114 + 1); return dessine(); } }
    else if (c.coeur) { c.pt += dt; if (c.pt >= 3) { c.pt = 0; if (c.ph) { c.ph = 0; if (++c.tour > 3) { c.tour = 1; c.verset++; } } else c.ph = 1; if (n === 'lecteurcoran') return dessine(); } }
    else { c.t += dt; if (c.t >= D_CORAN) { finSourate(); return dessine(); } }
  }
  if (S.son === 'film' && l?.joue) {
    if (S.mots) { S.mots.t += dt; if (S.mots.t > 5) return A.motr('passe'); }
    else { l.t += dt; if (l.s) S.avance[l.s + ':' + l.i] = Math.min(.97, l.t / l.d); if (l.t >= l.d) return finFilm(); if (n === 'lecteur' && l.seg && l.seg.filter(x => x.d <= l.t).pop().i !== l.k) return dessine(); }
  }
  if (n === 'clip' && S.cl.joue && !S.cl.fini) { S.cl.t += dt; if (S.cl.t >= dClip()) { S.cl.t = dClip(); S.cl.fini = true; return dessine(); } }
  if (n === 'shorts') { if (k.fin !== null) { k.fin -= dt; if (k.fin <= 0) { court(1); return dessine(false); } } else if (k.joue) { k.t += dt; if (k.t >= D_COURT) { k.t = D_COURT; k.fin = 3; } } }
  if (n === 'zikr' && z.joue && z.son && !z.fini) {
    z.t += dt; const L = LIGNES[z.i], d = L[z.lig].length * D_MOT + .3;
    if (z.t > d) { z.t = 0; if (z.rep && !z.ph) { z.ph = 1; return dessine(); } z.ph = 0; if (++z.lig >= L.length) { z.lig = 0; return A.zk('suite'); } if (z.rep) return dessine(); }
  }
  if (n === 'oreille') { const o = S.o; o.t += dt; if (o.t > [2.2, 3, 2.6][o.ph]) { o.t = 0; if (++o.ph > 2) { o.ph = 0; o.i++; } return dessine(); } }
  avance();
}
setInterval(tick, 200);

function brancher(b) {
  b.innerHTML = '<div class="app"><div class="fond"></div><div class="brume"></div><div class="vue"></div></div>'; fond = b.querySelector('.fond'); vueEl = b.querySelector('.vue'); sceneN = '';
  let gx = 0, gy = 0, glisse = 0;
  b.addEventListener('touchstart', e => { gx = e.touches[0].clientX; gy = e.touches[0].clientY; }, { passive: true });
  b.addEventListener('touchend', e => { // Shorts : on glisse vers le haut ; en écoute : on tourne la chaîne
    if (S.feuille || S.maj) return; const dx = e.changedTouches[0].clientX - gx, dy = e.changedTouches[0].clientY - gy, n = vue().n;
    if (n === 'shorts' && Math.abs(dy) > 60 && Math.abs(dy) > Math.abs(dx)) { glisse = Date.now(); court(dy < 0 ? 1 : -1); dessine(false); }
    if (n === 'lecteur' && S.l.ch !== undefined && Math.abs(dx) > 60 && Math.abs(dx) > Math.abs(dy)) { glisse = Date.now(); A.chaine(dx < 0 ? 1 : -1); }
  }, { passive: true });
  b.addEventListener('click', ev => {
    const e = ev.target.closest('[data-a]'); if (!e || !b.contains(e) || Date.now() - glisse < 350) return;
    if (e.classList.contains('voileb') && ev.target !== e) return;
    const [f, ...a] = e.dataset.a.split(':');
    if (f === 'piste') return piste(a[0], ev, e);
    if (f === 'vocal' || f === 'lire') return A[f](0, e);
    A[f](...a);
  });
  b.addEventListener('input', ev => {
    if (ev.target.id === 'q') { S.q = ev.target.value; q$('#res').innerHTML = resultats(); }
    if (ev.target.id === 'msg') q$('.rondbtn').innerHTML = ic(ev.target.value.trim() ? 'Send' : 'Mic');
  });
  b.addEventListener('keydown', ev => { if (ev.key === 'Enter' && ev.target.id === 'msg' && ev.target.value.trim()) A.envoi(vue().id); });
}
/* mène directement à un changement, déjà en route : [ce qui brille, comment y arriver] */
const enCours = (t = 262) => { S.l = { joue: true, ...leconFilm('fond', 2), t }; S.son = 'film'; };
const DEMO = {
  recues: ['.recug', () => { S.pile = [{ n: 'famille' }, { n: 'recues' }]; }],
  bienvenue: ['.bienv', () => { enCours(); S.pile = [{ n: 'famille' }, { n: 'conv', id: 'famille' }]; S.nonLu = {}; }],
  whatsapp: ['.wab', () => { S.l = { joue: false, ...leconFilm('wudu', 0), t: 1262 }; S.son = 'film'; S.pile.push({ n: 'lecteur' }); S.moment = { a: 1202, n: D_CLIP }; S.feuille = 'moment'; }],
  moment: ['.momb', () => { S.l = { joue: true, ...leconFilm('wudu', 0), t: 1262 }; S.son = 'film'; S.pile.push({ n: 'lecteur' }); S.duo = { mode: 'moment', cote: 'moi', k: 'mere' }; }],
  reac: ['.reacs .rc:not(.momb)', () => { enCours(); S.pile.push({ n: 'lecteur' }); S.duo = { mode: 'reac', cote: 'moi', k: 'mere' }; }],
  jour: ['', () => {}],
  semaine: ['.sem', () => { S.jour = 3; }],
  coran: ['.ccont,.portee', () => { S.pile = [{ n: 'coran' }]; }],
  zikr: ['.outils', () => { A.zikr('matin', 1); }],
  lecon: ['.motd', () => { enCours(); S.pile.push({ n: 'lecteur' }); }],
  partout: ['.mini', () => { enCours(); S.pile = [{ n: 'famille' }]; }],
  famille: ['.lire,.rondbtn', () => { S.pile = [{ n: 'famille' }, { n: 'conv', id: 'famille' }]; S.nonLu = {}; }],
  reco: ['.recob', () => { enCours(); S.pile.push({ n: 'lecteur' }); }],
  explorer: ['.mini9', () => { S.pile = [{ n: 'explorer' }]; }],
  carte: ['.lsource', () => { S.file = [2, 3, 4]; S.dos = true; S.pile.push({ n: 'cartes' }); }],
  raconte: ['.points', () => { S.faits.fond = 3; S.leconJour = true; S.pile.push({ n: 'fini', s: 'fond', i: 2 }); S.pour = new Set(['mere']); S.pourD = '0.12'; S.feuille = 'pour'; }],
  aide: ['.large1', () => { enCours(); pauseFilm(); S.pile.push({ n: 'lecteur' }); S.pass = [217, 262]; S.feuille = 'passage'; }],
  facon: ['.inter', () => { S.feuille = 'profil'; }],
  liste: ['.proch', () => { S.file = [3, 4]; S.dos = true; S.lig = { n: 3, rate: new Set() }; S.pile.push({ n: 'cartes' }); }],
};
return {
  ic, img: (n, j) => `url(img/${n}${j ? '-j' : ''}.webp)`, aJour: () => majFaite, demos: Object.keys(DEMO),
  /* départ : {vue, demo, garder: vrai = ne pas tout remettre à zéro, maj: vrai = la fenêtre de mise à jour} */
  monter(b, c, d = {}) {
    if (boite !== b) { boite = b; brancher(b); }
    cfg = { ...c };
    if (!S || !d.garder) { S = neuf(); derniere = ''; if (d.vue) S.pile = ONGLETS.includes(d.vue) ? [{ n: d.vue }] : [{ n: 'jour' }, { n: d.vue }]; if (d.demo) DEMO[d.demo][1](); }
    if (d.maj) S.maj = 'propose';
    dessine(false);
    if (d.demo && DEMO[d.demo][0]) { const e = boite.querySelectorAll(DEMO[d.demo][0]), z = q$('.zone'); if (e[0]?.closest('.lignes')) { e[0].scrollIntoView({ block: 'nearest' }); e.forEach(x => x.classList.add('eclair')); } else if (e[0]) { const x = e[0].getBoundingClientRect(), y = z.getBoundingClientRect(); if (e[0].closest('.feuille')) e[0].scrollIntoView({ block: 'nearest' }); else if (z.contains(e[0]) && x.bottom > y.bottom - 12) z.scrollTop += x.bottom - y.bottom + 24; e.forEach(x => x.classList.add('eclair')); } }
  },
};
})();
