/* lot c : regarder et explorer. Défiler, manger, écouter, question -> passage, parler arabe (essai), signaler, avis. Tout est simulé. */
(window.NEUFS_LOTS = window.NEUFS_LOTS || []).push(
  { k: 'c-defile', nom: 'Défiler sans fin', i: 'Defile', im: 'eau', d: 'Glisse vers le haut. Touche Garder ou Je le fais.' },
  { k: 'c-repas', nom: 'Pendant que je mange', i: 'Assiette', im: 'dattes', d: 'Choisis 10 ou 15 minutes, puis C’est parti.' },
  { k: 'c-ecoute', nom: 'Juste écouter', i: 'Casque', im: 'lac', d: 'Un écran calme : pose le téléphone.' },
  { k: 'c-passage', nom: 'Une question, le passage', i: 'Search', im: 'mer', d: 'Pose ta question : la recherche montre le passage.' },
  { k: 'c-parler', nom: 'Parler arabe (essai)', i: 'Mic', im: 'the', d: 'Touche le micro et réponds. Essai, à décider.' },
  { k: 'c-panne', nom: 'Vidéo qui bloque', i: 'Drapeau', im: 'pic', d: 'Détectée et signalée toute seule.' },
  { k: 'c-signal', nom: 'Signaler en un geste', i: 'Drapeau', im: 'monts', d: 'Touche le dessin de ce qui ne va pas.' },
  { k: 'c-avis', nom: 'Ton avis, un toucher', i: 'Sun', im: 'pic', d: 'Soleil, nuage ou pluie.' },
  { k: 'c-pourelle', nom: 'Contenu pour les femmes', i: 'Heart', im: 'maison', d: 'Proposé aux femmes, trouvable par la recherche.' },
  { k: 'c-prive', nom: 'Prière et messages privés', i: 'Lock', im: 'village', d: 'Des places à regarder, rien n’est décidé.' },
);
(window.LOTS = window.LOTS || []).push(api => {
  const { E, F, A, DEMO, TICK, NOMF, NOMV, PLUS, ic, esc, lie, img, min, mmss, tete, bt, retour, gris, pastille, VIENDRA, COMPILATIONS, carteCompil } = api;
  Object.assign(PLUS, {
    Defile: '<rect x="6" y="3" width="12" height="18" rx="3"/><path d="M9.500 11l2.500-2.500 2.500 2.500M9.500 15l2.500-2.500 2.500 2.500"/>',
    Assiette: '<circle cx="14" cy="12" r="7"/><circle cx="14" cy="12" r="3"/><path d="M3.500 3.500v5a1.800 1.800 0 0 0 3.600 0v-5M5.300 3.500v17"/>',
    Drapeau: '<path d="M5.500 21V4M5.500 4.500h11l-2 4 2 4h-11"/>',
    Panier: '<path d="M3.500 10h17l-1.700 9.500H5.200zM8 10l3-6M16 10l-3-6M9.500 13.500v2.500M14.500 13.500v2.500"/>',
    Nuage: '<circle cx="16.500" cy="7" r="3"/><path d="M16.500 1.800v.7M21.700 7h-.7M20.200 3.300l-.5.5M7 19a4 4 0 0 1-.3-8 5.500 5.500 0 0 1 10.500 1.200A3.500 3.500 0 0 1 16.500 19z"/>',
    Pluie: '<path d="M7 15a4 4 0 0 1-.3-8 5.500 5.500 0 0 1 10.500 1.200A3.500 3.500 0 0 1 16.500 15zM8 18l-1 2.500M12.500 18l-1 2.500M17 18l-1 2.500"/>',
  });
  const S = () => api.S, L = () => S().lc ||= { garde: [], cat: 'tout', n: 10, pos: 0, repas: 10, conv: null, sugg: false, ecoute: 0, avis: null };
  const prenom = q => esc(q.replace(/^Cheikh /, ''));
  const elle = () => S().sexe === 'f';
  const essai = '<em class="c-essai">Essai, à décider</em>';
  const badge = t => `<em class="c-ex">${t}</em>`;

  /* ---------- le catalogue : vraies vidéos du dépôt, et places grises en attendant les textes sourcés ---------- */
  const court = k => { const x = COURTS[k]; return { t0: x[0], qui: x[1], d: x[2], im: x[3], cat: 'court' }; };
  const seule = k => { const x = SEULES[k]; return { t0: x[0], qui: x[1], d: x[2], im: x[3], cat: 'court' }; };
  const compil = id => { const c = COMPILATIONS.find(x => x.id === id); return { t0: c.t, qui: c.ex[0][0], d: c.ex.reduce((a, e) => a + e[1], 0), im: { PRAYER: 'village', ARABIC: 'plume', WOMEN: 'maison', FASTING: 'dattes' }[c.sujet] || 'monts', compil: id, sujet: c.sujet, cat: 'court' }; };
  const place = (cat, t0, im, extra = {}) => ({ cat, t0, im, gris: 1, ...extra });
  const catalogue = () => {
    const l = [court(0), place('histoire', 'L’histoire d’un savant', 'lampe', { ep: 1 }), court(3), place('bienfait', 'Un bienfait à retenir', 'dunes'), seule(0), place('vie', 'La vie d’un professeur', 'livres'), court(1), place('histoire', 'L’histoire d’un savant', 'lac', { ep: 2 }), court(5), place('bienfait', 'Un bienfait à retenir', 'pic'), seule(3), place('vie', 'La vie d’un professeur', 'route'), court(2)];
    if (elle()) l.splice(2, 0, { ...compil('femmes-1'), pour: 1 });
    if (S().sexe === 'h') l.splice(2, 0, place('bienfait', 'Une vidéo pour les hommes', 'mer', { pour: 1 }));
    return l;
  };
  const CATS = [['tout', 'Star', 'Tout'], ['court', 'Defile', 'Courts'], ['histoire', 'OpenBook', 'Histoires'], ['bienfait', 'Leaf', 'Bienfaits'], ['vie', 'Gens', 'Vies']];
  const NOMC = { court: 'Court', histoire: 'Histoire', bienfait: 'Bienfait', vie: 'Biographie' };
  const liste = () => { const c = L().cat; return catalogue().filter(x => c === 'tout' || x.cat === c); };
  const item = i => { const l = liste(); return l[i % l.length]; };
  const garde = t => L().garde.some(g => g.t === t);

  /* ---------- 1. défiler ---------- */
  const carte = i => { const x = item(i);
    return `<article class="c-carte" data-i="${i}" ${img(x.im)}>
      <div class="c-haut">${badge(x.pour ? 'Pour toi' : NOMC[x.cat])}${x.gris ? badge('Exemple') : ''}<button class="icone verre" data-a="feuille:signaler" aria-label="Signaler cette vidéo">${ic('Drapeau')}</button></div>
      <button class="c-jouer" data-a="c_voir:${i}" aria-label="Regarder">${ic('PlayFilled')}</button>
      <div class="c-bas">${x.gris ? `${gris([80, 94, 62])}<small>${VIENDRA}</small>` : `<small>${prenom(x.qui)} · ${min(x.d)}</small>`}
        <h2>${lie(x.t0)}</h2>${x.ep ? `<div class="c-ep" role="img" aria-label="Épisode ${x.ep} sur 5">${[1, 2, 3, 4, 5].map(k => `<i class="${k <= x.ep ? 'on' : ''}"></i>`).join('')}<b>Épisode ${x.ep} sur 5</b></div>` : ''}
        <div class="c-gestes"><button data-a="c_garde:${i}" class="${garde(x.t0) ? 'on' : ''}" aria-pressed="${garde(x.t0)}">${ic(garde(x.t0) ? 'Check' : 'Heart')}${garde(x.t0) ? 'Gardé' : 'Garder'}</button><button data-a="c_fais:${i}">${ic('Leaf')}Je le fais</button></div></div></article>`; };
  E.flux = () => {
    const st = L(), l = liste(); st.n = Math.max(st.n, st.pos + 4);
    requestAnimationFrame(() => { const z = api.q$('.fluxe .zone'); if (!z) return; z.scrollTop = st.pos * z.clientHeight;
      z.addEventListener('scroll', () => { const h = z.clientHeight; if (!h) return; st.pos = Math.round(z.scrollTop / h); while (st.pos > st.n - 4) { z.insertAdjacentHTML('beforeend', carte(st.n)); st.n++; } }, { passive: true }); });
    return { scene: l[0].im, type: 'rien', seul: 1, cl: 'fluxe',
      barre: `<header class="tete">${retour}<h1>Défiler</h1><span class="droite"><button class="icone verre" data-a="feuille:recolte" aria-label="Ta récolte, ${st.garde.length}">${ic('Panier')}${pastille(st.garde.length)}</button></span></header><nav class="c-cats">${CATS.map(c => `<button data-a="c_cat:${c[0]}" class="${st.cat === c[0] ? 'on' : ''}" aria-pressed="${st.cat === c[0]}">${ic(c[1])}${c[2]}</button>`).join('')}</nav>`,
      corps: Array.from({ length: st.n }, (_, i) => carte(i)).join('') };
  };
  const pause = () => { if (S().l) S().l.joue = false; S().c.joue = false; };
  A.c_defile = () => { pause(); const p = S().pile; while (p.length > 1 && ['fini', 'flux'].includes(p[p.length - 1].n)) p.pop(); api.aller({ n: 'flux' }); };
  A.c_cat = c => { Object.assign(L(), { cat: c, pos: 0, n: 10 }); api.dessine(); const z = api.q$('.zone'); if (z) z.scrollTop = 0; };
  const film = x => ({ t0: x.t0, qui: x.qui, d: x.d, im: x.im, ...(x.compil ? { compil: x.compil } : {}) });
  A.c_voir = i => { const x = item(+i); if (x.gris) return api.dire(VIENDRA); L().vu = x.t0; api.ouvreFilm(film(x)); };
  const range = t => { const g = L().garde; if (!g.some(x => x.t === t)) g.push({ t, k: 'carte' }); };
  const fais = t => { S().pratique = { d: 'vu en vidéo', fait: false }; const g = L().garde, x = g.find(y => y.t === t); if (x) x.k = 'faire'; else g.push({ t, k: 'faire' }); };
  A.c_garde = i => { const t = item(+i).t0, g = L().garde, k = g.findIndex(x => x.t === t); k < 0 ? range(t) : g.splice(k, 1); api.dessine(); api.dire(k < 0 ? 'Gardé dans ta récolte' : 'Retiré'); };
  A.c_fais = i => { fais(item(+i).t0); api.dessine(); api.dire('Noté dans Aujourd’hui'); };
  F.recolte = () => { const g = L().garde; return `<h2>Ta récolte</h2>${g.length ? `<ul class="c-recolte">${g.map(x => `<li>${ic(x.k === 'faire' ? 'Leaf' : 'Heart')}<span>${esc(x.t)}</span></li>`).join('')}</ul><p class="c-calme">Cartes de ces vidéos : à venir.</p><button class="plein" data-a="c_revoir">${ic('Words')}Mes cartes du jour</button>` : `<p class="c-vide">${ic('Panier')}Touche Garder sur une vidéo.</p>`}`; };
  A.c_revoir = () => { A.feuille(''); A.cartes(); };

  /* après une vidéo seule : garder ou pratiquer, en un toucher */
  const finAvant = E.fini;
  E.fini = v => { const r = finAvant(v); if (v.s) return r; const t = L().vu || L().dernier; if (!t) return r;
    r.corps = `<div class="bravo"><h1>Tu as tout vu</h1><p class="c-titre">${lie(t)}</p><div class="gestes"><button data-a="c_finit:garde" class="${garde(t) ? 'fait' : ''}"><i>${ic(garde(t) ? 'Check' : 'Heart')}</i>Garder</button><button data-a="c_finit:fais" class="${L().garde.some(x => x.t === t && x.k === 'faire') ? 'fait' : ''}"><i>${ic('Leaf')}</i>Je le fais</button></div></div>`;
    r.pied = `<button class="plein" data-a="c_defile">${ic('Defile')}Une autre</button><button class="discret" data-a="retour">Terminer</button>`; return r; };
  A.c_finit = x => { const t = L().vu || L().dernier; x === 'garde' ? range(t) : fais(t); api.dessine(); api.dire(x === 'garde' ? 'Gardé dans ta récolte' : 'Noté dans Aujourd’hui'); };

  /* ---------- 2. pendant que je mange, et juste écouter : une file qui s'enchaîne seule ---------- */
  const MENUS = { 10: () => [seule(0), seule(3), court(0), court(5)], 15: () => [seule(0), seule(3), court(0), court(5), seule(1), court(2)] };
  const total = l => l.reduce((a, x) => a + x.d, 0);
  E.repas = () => { const n = L().repas, l = MENUS[n]();
    return { scene: 'dattes', type: 'plein', seul: 1, corps: `${tete('Je mange', retour)}<div class="c-repas"><div class="c-duree">${[10, 15].map(m => `<button data-a="c_duree:${m}" class="${m === n ? 'on' : ''}" aria-pressed="${m === n}">${ic('Assiette')}<b>${m} min</b></button>`).join('')}</div><ol>${l.map(x => `<li><i ${img(x.im)}></i><span><b>${lie(x.t0)}</b><small>${min(x.d)}</small></span></li>`).join('')}</ol></div>`,
      pied: `<button class="plein" data-a="c_parti">${ic('PlayFilled')}C’est parti</button><p class="c-calme">Ça s’enchaîne tout seul.</p>` }; };
  A.c_repas = () => { pause(); api.aller({ n: 'repas' }); };
  A.c_duree = m => { L().repas = +m; api.dessine(); };
  const lance = (menu, k) => ({ ...film(menu.l[k]), menu: { ...menu, k }, joue: true, t: 0 });
  A.c_parti = () => { const menu = { l: MENUS[L().repas](), nom: 'Repas' }; api.ouvreFilm(lance(menu, 0)); };
  const suivant = () => { const s = S(), m = s.l.menu, k = m.k + 1, n = api.vue().n; L().dernier = m.l[m.k].t0;
    if (k >= m.l.length) { if (m.nom === 'Écoute') { s.l = lance(m, 0); return api.dessine(); } s.l = null; s.son = null; s.feuille = null; if (n === 'lecteur') { s.pile.pop(); s.pile.push({ n: 'repasfin' }); return api.dessine(false); } return api.dessine(); }
    s.l = lance(m, k); api.dessine(); };
  TICK.push((dt, n) => { const s = S(), l = s.l; if (s.son !== 'film' || !l?.menu || !l.joue) return; if (l.t + dt >= l.d - .05) return suivant();
    if (n === 'ecoute') { const b = api.q$('#c-av'); if (b) b.style.width = l.t / l.d * 100 + '%'; const t = api.q$('#c-tps'); if (t) t.textContent = mmss(l.t); } });
  const filmAvant = A.film;
  A.film = x => { if (x === 'fin' && S().l?.menu) return suivant(); return filmAvant(x); };
  E.repasfin = () => ({ scene: 'dattes', type: 'plein', seul: 1, corps: `<div class="bravo"><span class="gdr">${api.anneau(1, 'clos1')}${ic('Check')}</span><h1>Bon appétit</h1><p>Une chose à garder ?</p></div>`,
    pied: `<button class="plein" data-a="c_garderepas">${ic('Heart')}Garder la dernière</button><button class="discret" data-a="onglet:jour">Terminer</button>` });
  A.c_garderepas = () => { range(L().dernier); A.onglet('jour'); api.dire('Gardé dans ta récolte'); };

  A.c_ecoute = () => { const menu = { l: [seule(0), court(4), seule(3), court(3)], nom: 'Écoute' }; const s = S(); s.c.joue = false; s.son = 'film'; s.l = lance(menu, 0); api.aller({ n: 'ecoute' }); s.l.joue = true; api.dessine(); };
  E.ecoute = () => { const l = S().l; if (!l) return { scene: 'lac', type: 'plein', cl: 'ecoutee', seul: 1, corps: `${tete('Écouter', retour)}<div class="bravo"><h1>C’est arrêté</h1></div>`, pied: `<button class="plein" data-a="c_reecoute">${ic('PlayFilled')}Relancer</button>` };
    return { scene: 'lac', type: 'plein', cl: 'ecoutee', seul: 1, corps: `${tete('Écouter', bt('retour', 'Down', 'Réduire, ça continue'), bt('dodo', 'Crescent', 'Minuteur pour dormir', S().dodo ? 'on' : ''))}<div class="c-ecoute"><div class="c-rond ${l.joue ? 'va' : ''}">${ic('Casque')}</div><h2>${lie(l.t0)}</h2><small>${prenom(l.qui || '')}</small><u><i id="c-av" style="width:${l.t / l.d * 100}%"></i></u><small><span id="c-tps">${mmss(l.t)}</span> · ${mmss(l.d)}</small></div>`,
      pied: `<div class="c-cmd"><button data-a="c_fav" aria-label="Garder">${ic(garde(l.t0) ? 'Check' : 'Heart')}</button><button class="c-gros" data-a="c_joue" aria-label="${l.joue ? 'Pause' : 'Écouter'}">${ic(l.joue ? 'PauseFilled' : 'PlayFilled')}</button><button data-a="c_suivant" aria-label="Suivante">${ic('Next')}</button></div><p class="c-calme">Tu peux poser le téléphone.</p>` }; };
  A.c_joue = () => { const l = S().l; l.joue = !l.joue; api.dessine(); };
  A.c_suivant = () => suivant();
  A.c_reecoute = () => { S().pile.pop(); A.c_ecoute(); };
  A.c_fav = () => { range(S().l.t0); api.dessine(); api.dire('Gardé dans ta récolte'); };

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
  const entrees = () => `<div class="c-entrees">${[['c_defile', 'Defile', 'Défiler', 'eau'], ['c_repas', 'Assiette', 'Je mange', 'dattes'], ['c_ecoute', 'Casque', 'Écouter', 'lac'], ['c_parler', 'Mic', 'Parler arabe', 'the']].map(x => `<button data-a="${x[0]}" ${img(x[3])}>${ic(x[1])}<b>${x[2]}</b></button>`).join('')}</div>`;
  const bloc = () => { const q = S().q.trim(); if (q && estQuestion(q)) { trouves = cherche(q);
      return trouves.length ? `${badge('Exemple')}${trouves.map(passage).join('')}<p class="c-calme">La recherche trouve. Elle n’écrit rien.</p>` : `<div class="c-rien">${ic('Search')}<b>Rien dans les sources.</b><small>Essaie avec d’autres mots.</small></div>`; }
    return q ? '' : `${entrees()}${pourToi()}<div class="c-essais">${['Comment rattraper une prière ?', 'Qu’est-ce qui annule le jeûne ?'].map((t, i) => `<button data-a="c_q:${i}">${ic('Search')}<span>${lie(t)}</span></button>`).join('')}</div>`; };
  const poseBloc = () => { const b = api.q$('#c-bloc'); if (!b) return; b.innerHTML = bloc(); b.classList.toggle('reponse', !!S().q.trim() && estQuestion(S().q)); };
  const exploreAvant = E.explorer;
  E.explorer = () => { const r = exploreAvant(); if (S().sujet !== null) return r; const q = S().q.trim();
    r.corps = r.corps.replace('placeholder="Prière, 18…"', 'placeholder="Ta question"').replace('<div id="res">', `<div id="c-bloc" class="${q && estQuestion(q) ? 'reponse' : ''}">${bloc()}</div><div id="res">`); return r; };
  A.c_q = i => { S().q = ['Comment rattraper une prière ?', 'Qu’est-ce qui annule le jeûne ?'][i]; api.dessine(); };
  A.c_passage = i => { const x = trouves[+i]; L().vu = x.t0; api.ouvreFilm({ ...film(x), t: x.a }); };
  A.dicter = () => { const b = api.q$('.micg'), st = S(); b.classList.add('ecoute'); const c = api.q$('#q'); c.value = ''; c.placeholder = 'Je t’écoute…'; setTimeout(() => { if (S() === st && api.vue().n === 'explorer') { st.q = 'Comment rattraper une prière ?'; api.dessine(); } }, 1500); };
  let branche = null;
  const ecouteSaisie = () => { const b = api.boite; if (!b || branche === b) return; branche = b; b.addEventListener('input', e => { if (e.target.id === 'q') poseBloc(); }); };
  const exp2 = E.explorer; E.explorer = () => { ecouteSaisie(); return exp2(); };

  /* ---------- 4. parler arabe : un essai. Petites phrases du quotidien ; pour la science, un passage sourcé ---------- */
  const tours = () => { const f = elle(); return [
    { ia: ['السَّلَامُ عَلَيْكُمْ', 'Que la paix soit sur vous'], moi: ['وَعَلَيْكُمُ السَّلَامُ', 'Et sur vous la paix'] },
    { ia: [f ? 'كَيْفَ حَالُكِ؟' : 'كَيْفَ حَالُكَ؟', 'Comment vas-tu ?'], moi: ['أَنَا بِخَيْرٍ', 'Je vais bien'] },
    { ia: [f ? 'مَاذَا أَكَلْتِ الْيَوْمَ؟' : 'مَاذَا أَكَلْتَ الْيَوْمَ؟', 'Qu’as-tu mangé aujourd’hui ?'], moi: ['أَكَلْتُ خُبْزًا وَتَمْرًا', 'J’ai mangé du pain et des dattes'] },
    { ia: [f ? 'هَلْ عِنْدَكِ سُؤَالٌ؟' : 'هَلْ عِنْدَكَ سُؤَالٌ؟', 'Tu as une question ?'], moi: ['عِنْدِي سُؤَالٌ عَنِ الصَّلَاةِ', 'J’ai une question sur la prière'] },
    { ia: [f ? 'اِسْمَعِي هَذَا الْمَقْطَعَ' : 'اِسْمَعْ هَذَا الْمَقْطَعَ', 'Écoute ce passage'], source: 1 }]; };
  const conv = () => L().conv ||= { i: 0, moi: false, etat: '' };
  const dite = (p, qui) => `<div class="c-dit ${qui}"><p class="ar" lang="ar">${p[0]}</p><p class="c-fr">${lie(p[1])}</p>${qui === 'ia' ? `<button class="icone" data-a="dire:Lu en arabe. Maquette, sans son" aria-label="Écouter">${ic('Sound')}</button>` : `<em>${ic('Check')}Bien dit</em>`}</div>`;
  E.parler = () => { const c = conv(), t = tours(), fini = c.i === t.length - 1;
    let h = ''; for (let k = 0; k <= c.i; k++) { h += dite(t[k].ia, 'ia'); if (t[k].source) h += `<button class="c-src" data-a="c_source"><i ${img('village')}>${ic('PlayFilled')}</i><span>${gris([90, 60])}<small>Passage et source, à venir</small></span></button>`; else if (k < c.i || c.moi) h += dite(t[k].moi, 'mien'); }
    return { scene: 'the', type: 'rien', seul: 1, bas: 1, cl: 'parler', barre: `<header class="tete">${retour}<h1>Parler arabe</h1></header><p class="c-note">${essai}<span>Simulé : rien n’est enregistré.</span></p>`, corps: `<div class="c-fil">${h}</div>`,
      pied: fini ? `<button class="plein" data-a="c_mots">${ic('Heart')}Garder ces mots</button><button class="discret" data-a="c_refaire">Recommencer</button>` : `${c.sugg ? `<div class="c-sugg"><small>Tu peux dire</small><span class="ar" lang="ar">${t[c.i].moi[0]}</span></div>` : ''}<button class="c-micro ${c.etat}" data-a="c_micro">${ic('Mic')}<b>${c.etat ? 'Je t’écoute…' : 'Parle'}</b></button><button class="discret" data-a="c_sugg">Je ne sais pas quoi dire</button>` }; };
  A.c_parler = () => { pause(); L().conv = null; api.aller({ n: 'parler' }); };
  A.c_micro = () => { const c = conv(), st = S(); if (c.etat || c.moi) return; c.etat = 'ecoute'; api.dessine();
    setTimeout(() => { if (S() !== st || st.lc.conv !== c) return; c.etat = ''; c.moi = true; c.sugg = false; api.vue().n === 'parler' && api.dessine();
      setTimeout(() => { if (S() !== st || st.lc.conv !== c) return; c.moi = false; c.i++; api.vue().n === 'parler' && api.dessine(); }, 900); }, 1100); };
  A.c_sugg = () => { conv().sugg = !conv().sugg; api.dessine(); };
  A.c_refaire = () => { L().conv = null; api.dessine(); };
  A.c_mots = () => { range('Phrases : saluer, dire comment ça va'); A.retour(); api.dire('Gardé dans ta récolte'); };
  A.c_source = () => { const x = compil('priere-1'); L().vu = x.t0; api.ouvreFilm(film(x)); };

  /* ---------- 5. signaler en un geste, panne détectée seule, avis ---------- */
  const PB = [['bloque', 'Stop', 'Ne démarre pas'], ['son', 'Muet', 'Mauvais son'], ['video', 'Drapeau', 'Pas une bonne vidéo'], ['bug', 'Undo', 'L’appli bloque']];
  F.signaler = () => `<h2>Qu’est-ce qui ne va pas ?</h2><div class="c-choix">${PB.map(x => `<button data-a="c_signale:${x[0]}">${ic(x[1])}<b>${lie(x[2])}</b></button>`).join('')}</div><button class="pale c-voix" data-a="parler:signal">${ic('Mic')}Le dire avec ma voix</button>`;
  const ouvreSignal = A.feuille;
  A.feuille = (x, a) => { if (x === 'signaler') { const s = S(); if (s.l?.joue) { s.l.joue = false; s.attend = true; } if (s.court) s.court.joue = false; s.feuille = 'signaler'; return api.dessine(); } return ouvreSignal(x, a); };
  A.c_signale = () => { A.feuille(''); api.dire('Merci, c’est signalé'); };
  const parleAvant = A.parle;
  A.parle = x => { if (x === 'signal' || x === 'avis') { A.feuille(''); return api.dire(x === 'avis' ? 'Merci pour ton avis' : 'Merci, c’est signalé'); } return parleAvant(x); };
  const drapeau = cls => `<button class="icone ${cls}" data-a="feuille:signaler" aria-label="Signaler un problème">${ic('Drapeau')}</button>`;
  const shortsAvant = E.shorts;
  E.shorts = () => { const r = shortsAvant(); r.corps = r.corps.replace(/(<header class="tete">[\s\S]*?)<\/header>/, `$1<span class="droite">${drapeau('verre')}</span></header>`); return r; };
  const lecteurAvant = E.lecteur;
  E.lecteur = () => { const r = lecteurAvant(), m = S().l.menu;
    r.corps = r.corps.replace(/<button[^>]*data-a="dodo"[\s\S]*?<\/button>/, x => `<span class="c-droite">${drapeau('c-drap')}${x}</span>`).replace('<button class="simu" data-a="film:fin">Maquette : aller à la fin</button>', '<button class="simu" data-a="film:fin">Maquette : aller à la fin</button><button class="simu" data-a="c_panne">Maquette : la vidéo bloque</button>');
    if (m) r.corps = r.corps.replace('<span></span>', `<span class="tro">${ic(m.nom === 'Repas' ? 'Assiette' : 'Casque')}${m.nom} ${m.k + 1}/${m.l.length}</span>`);
    return r; };
  A.c_panne = () => { const s = S(), l = s.l; L().panne = { t0: l.t0, im: l.im }; s.l = null; s.son = null; s.feuille = null; if (api.vue().n === 'lecteur') s.pile.pop(); api.aller({ n: 'panne' }); };
  E.panne = () => { const p = L().panne || { t0: COURTS[0][0], im: COURTS[0][3] }; return { scene: p.im, type: 'plein', seul: 1, corps: `${tete('', retour)}<div class="bravo c-panne"><span class="c-rondpb">${ic('Drapeau')}</span><h1>Cette vidéo ne démarre pas.</h1><p class="c-signale">${ic('Check')}C’est signalé.</p><p>${lie(p.t0)}</p></div>`, pied: `<button class="plein" data-a="c_autre">${ic('PlayFilled')}Voir une autre</button><button class="discret" data-a="retour">Fermer</button>` }; };
  A.c_autre = () => { S().pile.pop(); api.ouvreFilm(film(seule(0))); };

  const TEMPS = [['Sun', 'J’aime'], ['Nuage', 'Bof'], ['Pluie', 'Pas bien']];
  const symboles = () => `<div class="c-temps">${TEMPS.map((x, i) => `<button data-a="c_avis:${i}" class="t${i} ${L().avis === i ? 'on' : ''}">${ic(x[0])}<b>${x[1]}</b></button>`).join('')}</div>`;
  A.c_avis = i => { L().avis = +i; S().feuille = 'avis'; api.dessine(); };
  F.avis = () => `<h2>${['Merci !', 'Merci.', 'Merci de le dire.'][L().avis] || 'Durus te plaît ?'}</h2>${symboles()}${L().avis === null ? '' : `<p>Qu’est-ce qu’on peut changer ?</p><button class="plein" data-a="parler:avis">${ic('Mic')}Le dire avec ma voix</button><button class="discret" data-a="feuille:">Terminer</button>`}`;
  const profilAvant = F.profil;
  F.profil = a => profilAvant(a) + `<button class="ligne" data-a="feuille:avis">${ic('Sun')}<span><b>Ton avis</b><small>Un toucher suffit</small></span></button><button class="ligne" data-a="feuille:signaler">${ic('Drapeau')}<span><b>Signaler un problème</b><small>Un dessin à toucher</small></span></button>`;

  /* ---------- 6. Aujourd'hui : juste regarder, heures de prière (exemple), avis ; les messages privés ---------- */
  const PRIERES = [['Fajr', '06:40'], ['Dhuhr', '12:55'], ['Asr', '14:50'], ['Maghrib', '17:05'], ['Isha', '18:45']];
  const jourAvant = E.jour;
  E.jour = v => { const r = jourAvant(v);
    const prieres = `<section class="c-prieres" aria-label="Heures de prière, exemple"><h2>${ic('Mosquee')}Prières ${badge('Exemple')}</h2><div>${PRIERES.map((p, i) => `<span class="${i === 2 ? 'ici' : ''}"><small>${p[0]}</small><b>${p[1]}</b></span>`).join('')}</div></section>`;
    const regarder = `<section><h2>Juste regarder</h2><div class="c-regarder">${[['c_defile', 'Defile', 'Défiler'], ['c_repas', 'Assiette', 'Je mange'], ['c_ecoute', 'Casque', 'Écouter']].map(x => `<button data-a="${x[0]}"><i>${ic(x[1])}</i><b>${x[2]}</b></button>`).join('')}</div></section>`;
    r.corps = r.corps.replace('<section class="sem">', prieres + regarder + '<section class="sem">').replace(/<\/div>\s*$/, `<section class="c-avisj"><h2>Durus te plaît ?</h2>${symboles()}</section></div>`);
    return r; };
  const familleAvant = E.famille;
  E.famille = v => { const r = familleAvant(v); r.corps = r.corps.replace('<button class="conv" data-a="va:conv:pere">', `<h2 class="c-prive">${ic('Cadenas')}Messages privés ${essai}</h2><button class="conv" data-a="va:conv:pere">`); return r; };
  const convAvant = E.conv;
  E.conv = v => { const r = convAvant(v); if (['pere', 'mere', 'frere'].includes(v.id)) r.barre = r.barre.replace('</h1>', `<small>${ic('Cadenas')}Privé, juste vous deux</small></h1>`).replace('<header class="tete convt">', '<header class="tete convt c-duo">'); return r; };

  /* la compilation pour les femmes n'est proposée qu'à elles ; la recherche la trouve toujours */
  const compilsAvant = E.compils;
  E.compils = () => { const r = compilsAvant(); if (!elle()) r.corps = `${tete('Compilations', retour)}<div class="pilec">${COMPILATIONS.filter(c => c.sujet !== 'WOMEN').map(c => carteCompil(c.id, 'large')).join('')}</div>`; return r; };

  Object.assign(NOMV, { flux: 'Défiler', repas: 'Pendant que je mange', repasfin: 'Repas fini', ecoute: 'Juste écouter', parler: 'Parler arabe (essai)', panne: 'Vidéo qui bloque' });
  Object.assign(NOMF, { signaler: 'Signaler', avis: 'Ton avis', recolte: 'Ta récolte' });

  /* ---------- démonstrations ---------- */
  const va = (...p) => { S().pile = p; };
  DEMO['c-defile'] = ['.c-carte[data-i="0"] .c-gestes button', () => va({ n: 'jour' }, { n: 'flux' })];
  DEMO['c-repas'] = ['.pied .plein', () => va({ n: 'jour' }, { n: 'repas' })];
  DEMO['c-ecoute'] = ['.c-gros', () => { S().son = 'film'; S().l = lance({ l: [seule(0), court(4), seule(3)], nom: 'Écoute' }, 0); va({ n: 'jour' }, { n: 'ecoute' }); }];
  DEMO['c-passage'] = ['.c-passage .plein', () => { S().q = 'Comment rattraper une prière ?'; va({ n: 'explorer' }); }];
  DEMO['c-parler'] = ['.c-micro', () => va({ n: 'explorer' }, { n: 'parler' })];
  DEMO['c-panne'] = ['.pied .plein', () => va({ n: 'jour' }, { n: 'panne' })];
  DEMO['c-signal'] = ['.c-choix button', () => { va({ n: 'jour' }, { n: 'shorts' }); S().court.joue = false; S().feuille = 'signaler'; }];
  DEMO['c-avis'] = ['.c-temps button', () => { S().feuille = 'avis'; va({ n: 'jour' }); }];
  DEMO['c-pourelle'] = ['#c-bloc .compil', () => { S().sexe = 'f'; va({ n: 'explorer' }); }];
  DEMO['c-prive'] = ['.c-prieres div', () => va({ n: 'jour' })];
});
