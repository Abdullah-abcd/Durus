/* lot c : Shorts, Pause, question et passage exact, signaler, avis. Tout est simulé. */
(window.NEUFS_LOTS = window.NEUFS_LOTS || []).push(
  { v: 14, k: 'accueil', nom: 'Un accueil léger', i: 'Sun', im: 'dunes', d: 'Ta semaine en haut, un gros bouton, puis « Que 3 minutes ? ».' },
  { v: 14, k: 'priere', nom: 'Bientôt la prière', i: 'Bell', im: 'village', d: 'Le temps qui reste, en grand. Un message arrive 15 min avant.' },
  { v: 14, k: 'shorts', nom: 'Shorts', i: 'Shorts', im: 'eau', d: 'Glisse vers le haut. Un seul nom, une seule icône, partout.' },
  { v: 14, k: 'pause', nom: 'Pause', i: 'Tasse', im: 'lac', d: '10 ou 30 min, à écouter en faisant autre chose. Aucun mot nouveau.' },
  { v: 14, k: 'icone', nom: 'Ton icône, ta couleur', i: 'Palmier', im: 'route', d: 'Choisis un dessin, puis une couleur.' },
  { k: 'c-passage', nom: 'Une question, le passage', i: 'Search', im: 'mer', d: 'Pose ta question : la recherche montre le passage.' },
  { k: 'c-panne', nom: 'Vidéo qui bloque', i: 'Drapeau', im: 'pic', d: 'Détectée et signalée toute seule.' },
  { k: 'c-signal', nom: 'Signaler en un geste', i: 'Drapeau', im: 'monts', d: 'Touche le dessin de ce qui ne va pas.' },
  { k: 'c-avis', nom: 'Ton avis, un toucher', i: 'Sun', im: 'pic', d: 'Soleil, nuage ou pluie.' },
  { k: 'c-pourelle', nom: 'Contenu pour les femmes', i: 'Heart', im: 'maison', d: 'Proposé aux femmes, trouvable par la recherche.' },
  { k: 'c-prive', nom: 'Messages privés', i: 'Lock', im: 'village', d: 'Chacun son fil, juste à deux. À décider.' },
);
(window.LOTS = window.LOTS || []).push(api => {
  const { E, F, A, DEMO, TICK, NOMF, NOMV, PLUS, ic, esc, lie, img, min, mmss, tete, bt, retour, gris, pastille, VIENDRA, COMPILATIONS, carteCompil, BLOC, fawzan } = api;
  Object.assign(PLUS, {
    Drapeau: '<path d="M5.500 21V4M5.500 4.500h11l-2 4 2 4h-11"/>',
    Nuage: '<circle cx="16.500" cy="7" r="3"/><path d="M16.500 1.800v.7M21.700 7h-.7M20.200 3.300l-.5.5M7 19a4 4 0 0 1-.3-8 5.500 5.500 0 0 1 10.500 1.200A3.500 3.500 0 0 1 16.500 19z"/>',
    Pluie: '<path d="M7 15a4 4 0 0 1-.3-8 5.500 5.500 0 0 1 10.500 1.200A3.500 3.500 0 0 1 16.500 15zM8 18l-1 2.500M12.500 18l-1 2.500M17 18l-1 2.500"/>',
  });
  const S = () => api.S, L = () => S().lc ||= { cat: 'tout', n: 5, avis: null };
  const prenom = q => esc(q.replace(/^Cheikh /, ''));
  const elle = () => S().sexe === 'f';
  const essai = '<em class="c-essai">Essai, à décider</em>';
  const badge = t => `<em class="c-ex">${t}</em>`;

  /* ---------- le catalogue : vraies vidéos du dépôt, et places grises en attendant les textes sourcés ---------- */
  const court = k => { const x = COURTS[k]; return { t0: x[0], qui: x[1], d: x[2], im: x[3], cat: 'court', a: x[4] }; };
  const seule = k => { const x = SEULES[k]; return { t0: x[0], qui: x[1], d: x[2], im: x[3], cat: 'court' }; };
  const compil = id => { const c = COMPILATIONS.find(x => x.id === id); return { t0: c.t, qui: c.ex[0][0], d: c.ex.reduce((a, e) => a + e[1], 0), im: { PRAYER: 'village', ARABIC: 'plume', WOMEN: 'maison', FASTING: 'dattes' }[c.sujet] || 'monts', compil: id, sujet: c.sujet, cat: 'court' }; };
  const place = (cat, t0, im, extra = {}) => ({ cat, t0, im, gris: 1, ...extra });
  const catalogue = () => {
    const l = [court(0), place('histoire', 'L’histoire d’un savant', 'lampe', { ep: 1 }), court(3), place('bienfait', 'Un bienfait à retenir', 'dunes'), seule(0), place('vie', 'La vie d’un professeur', 'livres'), court(1), place('histoire', 'L’histoire d’un savant', 'lac', { ep: 2 }), court(5), place('bienfait', 'Un bienfait à retenir', 'pic'), seule(3), place('vie', 'La vie d’un professeur', 'route'), court(2)];
    if (elle()) l.splice(2, 0, { ...compil('femmes-1'), pour: 1 });
    if (S().sexe === 'h') l.splice(2, 0, place('bienfait', 'Une vidéo pour les hommes', 'mer', { pour: 1 }));
    return l;
  };
  const CATS = [['tout', 'Star', 'Tout'], ['court', 'Shorts', 'Conseils'], ['histoire', 'OpenBook', 'Histoires'], ['bienfait', 'Leaf', 'Bienfaits'], ['vie', 'Gens', 'Vies']];
  const NOMC = { court: 'Conseil', histoire: 'Histoire', bienfait: 'Bienfait', vie: 'Biographie' };
  const liste = () => { const c = L().cat; return catalogue().filter(x => c === 'tout' || x.cat === c); };
  const item = i => { const l = liste(); return l[i % l.length]; };
  const garde = t => S().tard.some(x => x.t0 === t);

  /* ---------- 1. Shorts : une vidéo, un écran. Le doigt fait tout ; le paysage glisse moins vite que le texte ---------- */
  /* trois minutes au plus : d'une longue leçon, on ne montre qu'un passage, de près */
  const extrait = x => x.d > 180 ? Math.min(180, Math.round((x.d - (x.a || 0)) * .6 / 10) * 10) : 0;
  const carte = i => { const x = item(i), g = garde(x.t0);
    return `<article class="c-carte" data-i="${i}" style="--p:1"><i class="c-im ${/Fawz/.test(x.qui || '') ? 'c-zoom' : ''}" ${img(/Fawz/.test(x.qui || '') ? 'fawzan' : x.im)}></i><button class="c-jouer" data-a="court" aria-label="Lecture ou pause"><span>${ic('PlayFilled')}</span></button>
      <div class="c-cote"><button class="c-garde ${g ? 'on' : ''}" data-a="garder" aria-pressed="${g}" aria-label="Garder">${ic('Heart')}</button><button data-a="envoyer" aria-label="Envoyer à la famille">${ic('Send')}</button><button data-a="feuille:c_plus" aria-label="Le reste">${ic('Points')}</button></div>
      <div class="c-bas">${x.gris ? `<small>${NOMC[x.cat]} · Exemple</small>` : `<small>${x.pour ? 'Pour toi · ' : ''}${prenom(x.qui)} · ${extrait(x) ? 'extrait de ' + min(extrait(x)) : min(x.d)}</small>`}<h2>${lie(x.t0)}</h2>${x.gris ? `<small class="c-av1">${VIENDRA}</small>` : `<button class="c-suite" data-a="rester">${ic('PlayFilled')}${extrait(x) ? 'La leçon entière' : 'La revoir en leçon'} · ${min(x.d)}</button>${extrait(x) ? `<span class="c-loupe" role="img" aria-label="Extrait de ${min(extrait(x))} sur ${min(x.d)}"><i style="left:${(x.a || 0) / x.d * 100}%;width:${extrait(x) / x.d * 100}%"></i></span>` : ''}`}${x.ep ? `<div class="c-ep" role="img" aria-label="Épisode ${x.ep} sur 5">${[1, 2, 3, 4, 5].map(k => `<i class="${k <= x.ep ? 'on' : ''}"></i>`).join('')}</div>` : ''}</div><u class="c-av"><i></i></u></article>`; };
  const suis = z => { const h = z.clientHeight; if (!h) return; const p = z.scrollTop / h, n = Math.round(p), s = S(), c = s.court;
    for (const e of z.children) { const d = e.dataset.i - p; if (Math.abs(d) < 1.3) e.style.setProperty('--p', d.toFixed(3)); }
    while (n > L().n - 4) z.insertAdjacentHTML('beforeend', carte(L().n++));
    if (n !== c.i || !c.x) { s.court = { i: n, x: item(n), t: 0, joue: true }; z.querySelector('.stop')?.classList.remove('stop'); } };
  E.shorts = () => {
    const st = L(), s = S(), c = s.court; c.x = item(c.i); st.n = Math.max(st.n, c.i + 4);
    return { scene: c.x.im, type: 'rien', seul: 1, cl: 'fluxe', corps: Array.from({ length: st.n }, (_, i) => carte(i)).join(''),
      barre: `<header class="tete c-ht">${bt('retour', 'Back', 'Retour', 'ret')}<h1></h1>${bt('feuille:c_filtre', 'Filter', 'Choisir un genre', st.cat === 'tout' ? '' : 'on')}</header>`,
      apres: z => { z.scrollTop = c.i * z.clientHeight; suis(z); let q = 0; z.addEventListener('scroll', () => { q ||= requestAnimationFrame(() => { q = 0; if (z.isConnected) suis(z); }); }, { passive: true }); } };
  };
  const pause = () => { if (S().l) S().l.joue = false; S().c.joue = false; };
  A.c_shorts = () => { pause(); const p = S().pile; while (p.length > 1 && ['fini', 'shorts'].includes(p[p.length - 1].n)) p.pop(); api.aller({ n: 'shorts' }); };
  A.short = t => { L().cat = 'tout'; const i = catalogue().findIndex(x => x.t0 === t); S().court = { i: Math.max(0, i), t: 0, joue: true, x: null }; pause(); api.aller({ n: 'shorts' }); };
  F.c_filtre = () => `<h2>Que veux-tu voir ?</h2><div class="cases">${CATS.map(c => `<button data-a="c_cat:${c[0]}" class="${L().cat === c[0] ? 'on' : ''}" aria-pressed="${L().cat === c[0]}"><i>${ic(c[1])}</i><b>${c[2]}</b></button>`).join('')}</div>`;
  A.c_cat = c => { Object.assign(L(), { cat: c, n: 5 }); S().court = { i: 0, t: 0, joue: true, x: null }; S().feuille = null; api.dessine(false); };
  F.c_plus = () => `<div class="cases">${[['c_fais', 'Leaf', 'Je l’applique'], ['recommander', 'Star', 'Recommander'], ['feuille:signaler', 'Drapeau', 'Signaler']].map(x => `<button data-a="${x[0]}"><i>${ic(x[1])}</i><b>${x[2]}</b></button>`).join('')}</div>`;
  const film = x => ({ t0: x.t0, qui: x.qui, d: x.d, im: x.im, ...(x.compil ? { compil: x.compil } : {}) });
  A.c_fais = () => { S().pratique = { d: 'vu en vidéo', fait: false }; S().feuille = null; api.dessine(); api.dire('Noté dans Aujourd’hui'); };

  /* après une vidéo seule : garder ou appliquer, en un toucher */
  const finAvant = E.fini;
  E.fini = v => { const r = finAvant(v), x = S().dernier; if (v.s || !x) return r; const g = garde(x.t0);
    r.corps = `<div class="bravo"><h1>Tu as tout vu</h1><p class="c-titre">${lie(x.t0)}</p><div class="gestes"><button data-a="c_finit" class="${g ? 'fait' : ''}"><i>${ic(g ? 'Check' : 'Heart')}</i>${g ? 'Gardée' : 'Garder'}</button><button data-a="c_fais" class="${S().pratique ? 'fait' : ''}"><i>${ic(S().pratique ? 'Check' : 'Leaf')}</i>Je l’applique</button></div></div>`;
    r.pied = `<button class="plein" data-a="c_shorts">${ic('Shorts')}Voir des Shorts</button><button class="discret" data-a="retour">Terminer</button>`; return r; };
  A.c_finit = () => { const x = S().dernier, l = S().tard, i = l.findIndex(y => y.t0 === x.t0); i < 0 ? l.push(x) : l.splice(i, 1); api.dessine(); api.dire(i < 0 ? 'Gardée dans Explorer' : 'Retirée'); };

  /* ---------- 2. Pause : on écoute en faisant autre chose. Vidéos faciles, aucun mot nouveau, aucune carte ; ça s'enchaîne seul ---------- */
  const PAUSES = { 10: () => [seule(0), court(0), seule(3), court(1)], 30: () => [seule(0), court(0), seule(3), court(1), court(3), court(4)] };
  E.pause = () => ({ scene: 'lac', type: 'plein', cl: 'pausee', seul: 1, corps: `<header class="tete">${retour}<span></span></header><div class="c-pause"><span class="c-tasse">${ic('Tasse')}</span><h1>Pause</h1><p>Tu écoutes, <span class="nc">c’est tout.</span></p><div class="c-deux">${[10, 30].map(m => `<button data-a="c_parti:${m}" aria-label="Commencer ${m} minutes"><b>${m}</b><small>min</small></button>`).join('')}</div></div>` });
  A.c_pause = () => { pause(); api.aller({ n: 'pause' }); };
  const lance = (menu, k) => ({ ...film(menu.l[k]), menu: { ...menu, k }, joue: true, t: 0 });
  A.c_parti = m => { const s = S(), menu = { l: PAUSES[m](), n: +m }; s.c.joue = false; s.son = 'film'; if (api.vue().n === 'pause') s.pile.pop(); api.aller({ n: 'ecoute' }); s.l = lance(menu, 0); api.dessine(); };
  const encore = l => Math.max(1, Math.round((l.menu.l.slice(l.menu.k).reduce((a, x) => a + x.d, 0) - l.t) / 60));
  const suivant = () => { const s = S(), m = s.l.menu, k = m.k + 1; s.feuille = null;
    if (k < m.l.length) { s.l = lance(m, k); return api.dessine(); }
    s.l = null; s.son = null; if (api.vue().n === 'ecoute') { s.pile.pop(); s.pile.push({ n: 'pausefin' }); return api.dessine(false); } api.dessine(); };
  TICK.push((dt, n) => { const s = S(), l = s.l; if (s.son !== 'film' || !l?.menu || !l.joue) return; if (l.t + dt >= l.d - .05) return suivant();
    if (n === 'ecoute') { const b = api.q$('#c-av'), t = api.q$('#c-tps'), x = `encore ${encore(l)} min`; if (b) b.style.width = l.t / l.d * 100 + '%'; if (t && t.textContent !== x) t.textContent = x; } });
  E.ecoute = () => { const l = S().l, ht = d => `<header class="tete">${bt('retour', 'Down', 'Réduire, ça continue')}<span class="c-nomp">${ic('Tasse')}Pause</span>${d}</header>`;
    if (!l) return { scene: 'lac', type: 'plein', cl: 'pausee', seul: 1, corps: `${ht('<span class="icone"></span>')}<div class="bravo"><h1>C’est arrêté</h1></div>`, pied: `<button class="plein" data-a="c_reprend">${ic('PlayFilled')}Relancer</button>` };
    return { scene: 'lac', type: 'plein', cl: 'pausee', seul: 1, corps: `${ht(bt('dodo', 'Crescent', 'Minuteur pour dormir', S().dodo ? 'on' : ''))}<div class="c-ecoute">${BLOC.voix(S().opt.savant && fawzan(l.qui || ''))}<h2>${lie(l.t0)}</h2><div class="c-titre"><small>${prenom(l.qui || '')}</small><button data-a="garder" class="${garde(l.t0) ? 'on' : ''}" aria-label="Garder">${ic('Heart')}</button></div></div>`,
      pied: `<div class="c-prog"><u><i id="c-av" style="width:${l.t / l.d * 100}%"></i></u><small id="c-tps">encore ${encore(l)} min</small></div><div class="c-cmd"><button data-a="c_recule" aria-label="Reculer de 15 secondes">${ic('Moins')}<em>15</em></button><button class="c-gros" data-a="c_joue" aria-label="${l.joue ? 'Pause' : 'Écouter'}">${ic(l.joue ? 'PauseFilled' : 'PlayFilled')}</button><button data-a="c_suivant" aria-label="Suivante">${ic('Next')}</button></div>` }; };
  E.pausefin = () => ({ scene: 'lac', type: 'plein', cl: 'pausee', seul: 1, corps: `<div class="bravo"><span class="c-tasse">${ic('Tasse')}</span><h1>Pause finie</h1></div>`,
    pied: `<button class="plein" data-a="reprendre">${ic('PlayFilled')}Ma leçon</button><button class="discret" data-a="onglet:jour">Terminer</button>` });
  A.c_joue = () => { if (S().l.joue) api.pauseFilm(); else api.joueFilm(); api.dessine(); };
  A.c_recule = () => { const l = S().l; l.t = Math.max(0, l.t - 15); const b = api.q$('#c-av'), t = api.q$('#c-tps'); if (b) b.style.width = l.t / l.d * 100 + '%'; if (t) t.textContent = `encore ${encore(l)} min`; BLOC.suit(); };
  A.c_suivant = () => suivant();
  A.c_reprend = () => { S().pile.pop(); A.c_pause(); };

  /* ---------- 3. une question, le passage exact. La recherche cherche, elle n'écrit rien ---------- */
  const net = t => t.normalize('NFD').replace(/[\u0300-\u036f\u02bf\u02be]/g, '').toLowerCase();
  const VIDES = new Set('comment pourquoi quand quoi que quel quelle est ce qui les des une un la le de du dans sur pour avec faire fait peut on je tu il elle ma mon mes si ne pas plus est-ce'.split(' '));
  const ARABE = [[/صل[اىوي]|أصلي|اصلي/, 'prier priere'], [/وضو|توض/, 'ablutions'], [/صيام|صوم|أصوم|رمضان/, 'jeune'], [/طهار|غسل|استنج/, 'purifier ablutions'], [/حج|عمر[ةه]|إحرام|احرام/, 'hajj ihram'], [/غيبة|غيبه|نميم/, 'medisance'], [/أولاد|اولاد|أبناء|ابناء|أطفال/, 'enfants'], [/عربي/, 'arabe'], [/امرأة|المرأة|نساء|نفاس|حيض/, 'femme'], [/أخلاق|اخلاق|أدب/, 'comportement'], [/الله|ربكم|توحيد/, 'allah']];
  const racines = q => (net(q) + ARABE.filter(x => x[0].test(q.replace(/[\u064b-\u0652]/g, ''))).map(x => ' ' + x[1]).join('')).split(/[^a-z]+/).filter(w => w.length > 2 && !VIDES.has(w)).map(w => w.slice(0, 5));
  const corpus = () => [...COURTS.map((_, k) => ({ ...court(k), a: COURTS[k][4] })), ...SEULES.map((_, k) => ({ ...seule(k), a: 0 })), ...COMPILATIONS.map(c => ({ ...compil(c.id), a: 0, mots: c.sujet === 'WOMEN' ? 'femme femmes' : '' }))];
  const cherche = q => { const r = racines(q); if (!r.length) return []; return corpus().map(x => { const t = net(x.t0 + ' ' + (x.mots || '')); return [r.filter(w => t.includes(w)).length, x]; }).filter(x => x[0]).sort((a, b) => b[0] - a[0]).slice(0, 2).map(x => x[1]); };
  const estQuestion = q => /[?؟]/.test(q) || q.trim().split(/\s+/).length >= 3 || /femme/i.test(q) || ARABE.some(x => x[0].test(q));
  let trouves = [];
  const passage = (x, i) => `<div class="c-passage ${i ? 'petit' : ''}"><button class="c-vig" data-a="c_passage:${i}" aria-label="Écouter ce passage" ${img(x.im)}><span class="rp">${ic('PlayFilled')}</span>${x.a ? `<em>${mmss(x.a)}</em>` : ''}</button><h2>${esc(x.t0)}</h2>${i ? '' : gris([92, 80, 86, 54])}<p class="c-ref">${ic('OpenBook')}<span>${prenom(x.qui)}, <span class="nc">${x.a ? 'à ' + mmss(x.a) : 'dès le début'}</span></span></p>${i ? '' : `<button class="plein" data-a="c_passage:0">${ic('PlayFilled')}Écouter ce passage</button>`}</div>`;
  const pourToi = () => { const s = S().sexe; return s === 'f' ? `<section><h2>Pour toi</h2>${carteCompil('femmes-1', 'large')}</section>` : s === 'h' ? `<section><h2>Pour toi</h2><div class="c-grise">${badge('Exemple')}<b>Une vidéo pour les hommes</b>${gris([70, 45])}<small>${VIENDRA}</small></div></section>` : ''; };
  const entrees = () => `<div class="c-entrees">${[['c_shorts', 'Shorts', 'Shorts', '3 min au plus', 'eau'], ['c_pause', 'Tasse', 'Pause', 'Juste écouter', 'lac']].map(x => `<button data-a="${x[0]}" ${img(x[4])}>${ic(x[1])}<b>${x[2]}</b><small>${x[3]}</small></button>`).join('')}</div>`;
  const bloc = () => { const q = S().q.trim(); if (q && estQuestion(q)) { trouves = cherche(q);
      return trouves.length ? `${badge('Exemple')}${trouves.map(passage).join('')}<p class="c-calme">La recherche trouve. Elle n’écrit rien.</p>` : `<div class="c-rien">${ic('Search')}<b>Rien dans les sources.</b><small>Essaie avec d’autres mots.</small></div>`; }
    return q ? '' : `${entrees()}${pourToi()}`; };
  const poseBloc = () => { const b = api.q$('#c-bloc'); if (!b) return; b.innerHTML = bloc(); b.classList.toggle('reponse', !!S().q.trim() && estQuestion(S().q)); };
  const exploreAvant = E.explorer;
  E.explorer = () => { const r = exploreAvant(); if (S().sujet !== null) return r; const q = S().q.trim();
    r.corps = r.corps.replace('<div id="res">', `<div id="c-bloc" class="${q && estQuestion(q) ? 'reponse' : ''}">${bloc()}</div><div id="res">`); return r; };
  A.c_passage = i => { const x = trouves[+i]; api.ouvreFilm({ ...film(x), t: x.a }); };
  A.dicter = () => { const b = api.q$('.micg'), st = S(); b.classList.add('ecoute'); const c = api.q$('#q'); c.value = ''; c.placeholder = 'Je t’écoute…'; setTimeout(() => { if (S() === st && api.vue().n === 'explorer') { st.q = 'Comment rattraper une prière ?'; api.dessine(); } }, 1500); };
  let branche = null;
  const ecouteSaisie = () => { const b = api.boite; if (!b || branche === b) return; branche = b; b.addEventListener('input', e => { if (e.target.id === 'q') poseBloc(); }); };
  const exp2 = E.explorer; E.explorer = () => { ecouteSaisie(); return exp2(); };

  /* ---------- 5. signaler en un geste, panne détectée seule, avis ---------- */
  const PB = [['bloque', 'Stop', 'Ne démarre pas'], ['son', 'Muet', 'Mauvais son'], ['video', 'Drapeau', 'Pas une bonne vidéo'], ['bug', 'Undo', 'L’appli bloque']];
  F.signaler = () => `<h2>Qu’est-ce qui ne va pas ?</h2><div class="c-choix">${PB.map(x => `<button data-a="c_signale:${x[0]}">${ic(x[1])}<b>${lie(x[2])}</b></button>`).join('')}</div><button class="pale c-voix" data-a="parler:signal">${ic('Mic')}Le dire avec ma voix</button>`;
  const ouvreSignal = A.feuille;
  A.feuille = (x, a) => { if (x === 'signaler') { const s = S(); if (s.l?.joue) { s.l.joue = false; s.attend = true; } if (s.court) s.court.joue = false; s.feuille = 'signaler'; return api.dessine(); } return ouvreSignal(x, a); };
  A.c_signale = () => { A.feuille(''); api.dire('Merci, c’est signalé'); };
  const parleAvant = A.parle;
  A.parle = x => { if (x === 'signal' || x === 'avis') { A.feuille(''); return api.dire(x === 'avis' ? 'Merci pour ton avis' : 'Merci, c’est signalé'); } return parleAvant(x); };
  A.c_panne = () => { const s = S(), l = s.l; L().panne = { t0: l.t0, im: l.im }; s.l = null; s.son = null; s.feuille = null; if (api.vue().n === 'lecteur') s.pile.pop(); api.aller({ n: 'panne' }); };
  E.panne = () => { const p = L().panne || { t0: COURTS[0][0], im: COURTS[0][3] }; return { scene: p.im, type: 'plein', seul: 1, corps: `${tete('', retour)}<div class="bravo c-panne"><span class="c-rondpb">${ic('Drapeau')}</span><h1>Cette vidéo ne démarre pas.</h1><p class="c-signale">${ic('Check')}C’est signalé.</p><p>${lie(p.t0)}</p></div>`, pied: `<button class="plein" data-a="c_autre">${ic('PlayFilled')}Voir une autre</button><button class="discret" data-a="retour">Fermer</button>` }; };
  A.c_autre = () => { S().pile.pop(); api.ouvreFilm(film(seule(0))); };

  const TEMPS = [['Sun', 'J’aime'], ['Nuage', 'Bof'], ['Pluie', 'Pas bien']];
  const symboles = () => `<div class="c-temps">${TEMPS.map((x, i) => `<button data-a="c_avis:${i}" class="t${i} ${L().avis === i ? 'on' : ''}">${ic(x[0])}<b>${x[1]}</b></button>`).join('')}</div>`;
  A.c_avis = i => { L().avis = +i; S().feuille = 'avis'; api.dessine(); };
  F.avis = () => `<h2>${['Merci !', 'Merci.', 'Merci de le dire.'][L().avis] || 'Durus te plaît ?'}</h2>${symboles()}${L().avis === null ? '' : `<p>Qu’est-ce qu’on peut changer ?</p><button class="plein" data-a="parler:avis">${ic('Mic')}Le dire avec ma voix</button><button class="discret" data-a="feuille:">Terminer</button>`}`;
  const profilAvant = F.profil;
  F.profil = a => profilAvant(a) + `<button class="ligne" data-a="feuille:avis">${ic('Sun')}<span><b>Ton avis</b><small>Un toucher suffit</small></span></button><button class="ligne" data-a="feuille:signaler">${ic('Drapeau')}<span><b>Signaler un problème</b><small>Un dessin à toucher</small></span></button>`;

  /* ---------- 6. les messages privés ---------- */
  const familleAvant = E.famille;
  E.famille = v => { const r = familleAvant(v); r.corps = r.corps.replace('<button class="conv" data-a="va:conv:pere">', `<h2 class="c-prive">${ic('Cadenas')}Messages privés ${essai}</h2><button class="conv" data-a="va:conv:pere">`); return r; };
  const convAvant = E.conv;
  E.conv = v => { const r = convAvant(v); if (['pere', 'mere', 'frere'].includes(v.id)) r.barre = r.barre.replace('</h1>', `<small>${ic('Cadenas')}Privé, juste vous deux</small></h1>`).replace('<header class="tete convt">', '<header class="tete convt c-duo">'); return r; };

  /* la compilation pour les femmes n'est proposée qu'à elles ; la recherche la trouve toujours */
  const compilsAvant = E.compils;
  E.compils = () => { const r = compilsAvant(); if (!elle()) r.corps = `${tete('Compilations', retour)}<div class="pilec">${COMPILATIONS.filter(c => c.sujet !== 'WOMEN').map(c => carteCompil(c.id, 'large')).join('')}</div>`; return r; };

  Object.assign(NOMV, { shorts: 'Shorts', pause: 'Pause', pausefin: 'Pause finie', ecoute: 'Pause, en écoute', panne: 'Vidéo qui bloque' });
  Object.assign(NOMF, { signaler: 'Signaler', avis: 'Ton avis', c_filtre: 'Genres de Shorts', c_plus: 'Le reste' });

  /* ---------- démonstrations ---------- */
  const va = (...p) => { S().pile = p; };
  DEMO.shorts = ['', () => va({ n: 'explorer' }, { n: 'shorts' })];
  DEMO.pause = ['.c-deux button', () => va({ n: 'explorer' }, { n: 'pause' })];
  DEMO['c-passage'] = ['.c-passage .plein', () => { S().q = 'Comment rattraper une prière ?'; va({ n: 'explorer' }); }];
  DEMO['c-panne'] = ['.pied .plein', () => va({ n: 'jour' }, { n: 'panne' })];
  DEMO['c-signal'] = ['.c-choix button', () => { va({ n: 'jour' }, { n: 'shorts' }); S().court.joue = false; S().feuille = 'signaler'; }];
  DEMO['c-avis'] = ['.c-temps button', () => { S().feuille = 'avis'; va({ n: 'jour' }); }];
  DEMO['c-pourelle'] = ['#c-bloc .compil', () => { S().sexe = 'f'; va({ n: 'explorer' }); }];
  DEMO['c-prive'] = ['.c-prive', () => va({ n: 'famille' })];
});
