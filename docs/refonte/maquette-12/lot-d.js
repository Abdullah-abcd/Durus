/* lot d : parler arabe, mémoriser le Coran, invocations, guide prière et ablutions, preuves. Tout est simulé.
   Actions pour les entrées : d_parler, d_hifz, d_invoc, d_guide, d_preuves. */
(window.NEUFS_LOTS = window.NEUFS_LOTS || []).push(
  { v: 14, k: 'd-parler', nom: 'Parler de ta vidéo', i: 'Mic', im: 'the', d: 'Touche Commencer, puis le micro.' },
  { v: 14, k: 'd-hifz', nom: 'Apprendre le Coran', i: 'OpenBook', im: 'dunes-nuit', d: 'Touche Apprendre : les mots s’allument.' },
  { v: 14, k: 'd-invoc', nom: 'Toutes les invocations', i: 'Dua', im: 'lac', d: 'Touche un dessin : la plus courte s’ouvre.' },
  { v: 14, k: 'd-guide', nom: 'La prière, pas à pas', i: 'Mosquee', im: 'village', d: 'Touche Ablutions, puis avance.' },
  { v: 14, k: 'd-video', nom: 'Cité dans ta vidéo', i: 'Extrait', im: 'livres', d: 'Touche « Dans cette vidéo », puis Garder.' },
  { v: 14, k: 'd-preuves', nom: 'Hadiths et dictionnaire', i: 'Scale', im: 'livres', d: 'Touche un livre ou cherche un mot.' },
);
(window.LOTS = window.LOTS || []).push(api => {
  const { E, F, A, DEMO, TICK, NOMF, NOMV, PLUS, ic, esc, nb, lie, img, mmss, tete, bt, retour, anneau, gris, sen, VIENDRA, CARTES } = api;
  Object.assign(PLUS, {
    d_porte: '<path d="M6 21V3h12v18M3 21h18"/><circle cx="14.500" cy="12" r=".6" fill="currentColor"/>',
    d_bol: '<path d="M3 11h18a9 9 0 0 1-18 0zM9 7c-1-1.500 1-2.500 0-4M14 7c-1-1.500 1-2.500 0-4"/>',
    d_route: '<path d="M7 21L10 3M17 21L14 3M12 6v2M12 12v2M12 18v2"/>',
    d_eau: '<path d="M12 3c3.500 4.500 6 7.800 6 11a6 6 0 0 1-12 0c0-3.200 2.500-6.500 6-11z"/>',
    d_cadre: '<rect x="3.500" y="4.500" width="17" height="15" rx="3" stroke-dasharray="3 3"/><path d="M12 9v6M9 12h6"/>',
    d_ampoule: '<path d="M9.500 17h5M10 20.500h4M12 3a6 6 0 0 0-3.500 10.900c.7.600 1 1.300 1 2.100h5c0-.8.300-1.500 1-2.100A6 6 0 0 0 12 3z"/>',
  });
  const S = () => api.S;
  const D = () => S().d ||= { p: null, h: { s: 0, fait: 3, rythme: 3, ecran: null }, inv: { sit: 0, i: 0, sues: new Set() }, g: { sus: new Set(), ec: null }, garde: [], q: '', livre: null, min: 0 };
  const elle = () => S().sexe === 'f';
  const va = (n, plus) => api.aller({ n, ...plus });
  const essai = '<em class="d-essai">Essai</em>';
  const ex = '<em class="d-ex">Exemple</em>';
  const aVenir = (l = [70, 92, 54], t = VIENDRA) => `<div class="d-vide">${gris(l)}<small>${lie(t)}</small></div>`;
  const lire = bt('dire:Cet écran est lu à voix haute. Maquette, sans son', 'Sound', 'Écouter cet écran', 'verre');
  const haut = (t, d = lire) => tete(t, retour, d);
  const son = t => `dire:${t || 'Lu à voix haute. Maquette, sans son'}`;
  const barres = (i, n) => `<div class="d-barres" role="img" aria-label="${i + 1} sur ${n}">${Array.from({ length: n }, (_, k) => `<i class="${k <= i ? 'on' : ''}"></i>`).join('')}</div>`;
  const tuile = (a, i, t, cls = '', im = '') => `<button class="d-tuile ${cls}" data-a="${a}" ${im ? img(im) : ''}>${ic(i)}<b>${lie(t)}</b></button>`;

  /* ---------- lien (a) : les mots appris éclairent la prière et le Coran ---------- */
  const TOTAL = 40; // exemple : le vrai compte viendra du texte sourcé de la prière
  const connus = () => Math.min(TOTAL, 11 + S().sus.size * 2);
  const comprends = () => `<button class="d-comp" data-a="d_compris">${anneau(connus() / TOTAL, 'd-ann')}<span><b>${lie('Tu comprends ta prière')}</b><small>${connus()} mots sur ${TOTAL} · Exemple</small></span>${ic('Right')}</button>`;
  F.d_compris = () => `<h2>Ta prière, mot à mot</h2><div class="d-mots" role="img" aria-label="${connus()} mots allumés sur ${TOTAL}">${Array.from({ length: TOTAL }, (_, k) => `<i class="${(k * 7) % TOTAL < connus() ? 'on' : ''}" style="width:${34 + (k * 13) % 30}px"></i>`).join('')}</div><p>${lie('Un mot appris dans une vidéo s’allume ici.')}</p><small class="d-or">${VIENDRA}. Compte d’exemple.</small><button class="plein" data-a="cartes">${ic('Words')}Apprendre un mot</button>`;
  A.d_compris = () => { S().feuille = 'd_compris'; api.dessine(); };

  /* ---------- parler arabe (essai) : part de la dernière vidéo vue ---------- */
  const derniere = () => {
    const s = S(); if (s.l?.t0) return { t0: s.l.t0, qui: s.l.qui, im: s.l.im };
    const p = sen(s.mon), f = s.faits[s.mon] || 0, i = s.avance[s.mon + ':' + f] ? f : Math.max(0, f - 1), x = p.pas[Math.min(i, p.pas.length - 1)];
    return { t0: x[0], qui: x[1], im: x[3] };
  };
  /* la conversation guide : des mots, puis de petites phrases, puis on répond. La réponse est toujours soufflée */
  const tours = () => { const f = elle(), q = (m, x) => f ? x : m, t = (n, ia, fr, ar, sens) => ({ n, ia: [ia, fr], dis: [ar, sens] });
    return [
      t(0, q('قُلْ: مَرْحَبًا', 'قُولِي: مَرْحَبًا'), 'Dis : salut', 'مَرْحَبًا', 'Salut'),
      t(0, q('قُلْ: دَرْسٌ', 'قُولِي: دَرْسٌ'), 'Dis : une leçon', 'دَرْسٌ', 'Une leçon'),
      t(0, q('قُلْ: بَابٌ', 'قُولِي: بَابٌ'), 'Dis : un chapitre', 'بَابٌ', 'Un chapitre'),
      t(0, q('قُلْ: مُفِيدٌ', 'قُولِي: مُفِيدٌ'), 'Dis : utile', 'مُفِيدٌ', 'Utile'),
      t(1, q('هَلْ فَهِمْتَ الدَّرْسَ؟', 'هَلْ فَهِمْتِ الدَّرْسَ؟'), 'Tu as compris la leçon ?', 'نَعَمْ، فَهِمْتُ', 'Oui, j’ai compris'),
      t(1, 'مَا هٰذَا؟', 'C’est quoi ?', 'هٰذَا دَرْسٌ', 'C’est une leçon'),
      t(1, 'كَيْفَ الدَّرْسُ؟', 'Comment est la leçon ?', 'الدَّرْسُ مُفِيدٌ', 'La leçon est utile'),
      t(2, q('مَاذَا سَمِعْتَ؟', 'مَاذَا سَمِعْتِ؟'), 'Qu’as-tu entendu ?', 'سَمِعْتُ بَابًا جَدِيدًا', 'J’ai entendu un nouveau chapitre'),
      { ...t(2, 'فِي الدَّرْسِ قَالَ:', 'Dans la leçon, il a dit :', 'هٰذَا مُفِيدٌ', 'C’est utile'), cite: 1 },
      t(2, 'هَلْ نَكْتُبُ هٰذَا؟', 'On l’écrit ?', 'نَعَمْ، نَكْتُبُ', 'Oui, nous écrivons'),
      t(2, q('مَتَى تُرَاجِعُ؟', 'مَتَى تُرَاجِعِينَ؟'), 'Quand vas-tu revoir ?', 'أُرَاجِعُ غَدًا', 'Je revois demain'),
      { n: 2, ia: [q('مَاذَا سَتُطَبِّقُ؟', 'مَاذَا سَتُطَبِّقِينَ؟'), 'Que vas-tu appliquer ?'], fin: 1 },
    ]; };
  const APPLI = [['Leaf', 'Le faire aujourd’hui'], ['Gens', 'Le dire à ma famille'], ['Clock', 'Le revoir demain']];
  const NIV = ['Des mots', 'Des phrases', 'Tu réponds'];
  const voix = () => `<span class="d-voix">${ic('Wave')}Voix ${elle() ? 'de femme' : 'd’homme'}</span>`;
  E.d_parler = () => {
    const d = D(), p = d.p, v = p?.v || derniere();
    if (!p) return { scene: v.im, type: 'plein', seul: 1, cl: 'd', corps: `${haut('Parler arabe')}<div class="d-milieu">
        <div class="d-video" ${img(v.im)}><span>${ic('PlayFilled')}Ta dernière vidéo</span><b>${nb(v.t0)}</b></div>
        <p class="d-duree">${ic('Clock')}10 min et plus ${essai}</p>${voix()}</div>`,
      pied: `<button class="d-rond" data-a="d_commence" aria-label="Commencer à parler">${ic('Mic')}</button><b class="d-sous">Commencer</b><small class="d-note">${lie('Rien à préparer : on te souffle.')}</small>` };
    if (p.fini) return { scene: v.im, type: 'plein', seul: 1, cl: 'd', corps: `${haut('Bravo')}<div class="d-milieu"><span class="d-gros ok">${anneau(1, 'clos1')}${ic('Check')}</span><h2>${p.min} minutes en arabe</h2>${p.ap === undefined ? '' : `<button class="d-garde1" data-a="${son('Tu vas ' + APPLI[p.ap][1].toLowerCase() + '. Maquette, sans son')}">${ic(APPLI[p.ap][0])}<span><small>Tu vas</small><b>${lie(APPLI[p.ap][1])}</b></span>${ic('Sound')}</button>`}</div>`,
      pied: `<button class="plein" data-a="retour">${ic('Check')}Terminer</button><button class="discret" data-a="d_encore">Parler encore</button>` };
    const T = tours(), t = T[p.i % T.length];
    const bulle = `<div class="d-bulle"><p class="ar" lang="ar">${t.ia[0]}</p><p class="d-fr">${lie(t.ia[1])}</p>${t.cite ? `<div class="d-cite">${gris([92, 74, 50])}<small>Citation à venir</small><span>${ic('PlayFilled')}${nb(v.t0)}</span></div>` : ''}<button class="icone" data-a="${son('Sa phrase en arabe. Maquette, sans son')}" aria-label="Réécouter">${ic('Sound')}</button></div>`;
    const mots = !t.fin && t.dis[0].split(' ');
    const bas = t.fin ? `<div class="d-appli">${APPLI.map((x, i) => `<button data-a="d_applique:${i}">${ic(x[0])}<b>${lie(x[1])}</b></button>`).join('')}</div>`
      : `<div class="d-dis ${p.etat}"><small>${p.etat === 'bien' ? 'Bien dit' : 'Répète après moi'}</small><div class="d-souffle" dir="rtl">${mots.map(m => `<button class="ar" lang="ar" data-a="${son('Ce mot, lu lentement. Maquette, sans son')}">${m}</button>`).join('')}</div><small>${lie(t.dis[1])}</small></div>
         <button class="d-rond ${p.etat === 'ecoute' ? 'ec' : ''}" data-a="d_micro" aria-label="Parler">${ic(p.etat === 'bien' ? 'Check' : 'Mic')}</button><b class="d-sous">${p.etat === 'ecoute' ? 'Je t’écoute…' : 'Parle'}</b>`;
    return { scene: v.im, type: 'plein', seul: 1, cl: 'd', corps: `${haut('Parler arabe', `<span class="d-temps">${anneau(Math.min(1, p.min / 10), 'd-ann')}<b>${p.min}</b><small>min</small></span>`)}<div class="d-milieu"><div class="d-niv" role="img" aria-label="${NIV[t.n]}">${NIV.map((x, i) => `<span class="${i === t.n ? 'ici' : i < t.n ? 'ok' : ''}">${x}</span>`).join('')}</div>${bulle}</div>`, pied: bas };
  };
  A.d_parler = () => { D().p = null; va('d_parler'); };
  A.d_commence = () => { D().p = { v: derniere(), i: 0, min: 0, etat: '' }; api.pauseFilm(); S().c.joue = false; api.dessine(); };
  A.d_encore = () => { Object.assign(D().p, { fini: 0, i: 4, etat: '' }); api.dessine(); };
  const redit = n => { if (api.vue().n === n) api.dessine(); };
  A.d_micro = () => {
    const st = S(), p = D().p; if (!p || p.etat) return; p.etat = 'ecoute'; api.dessine();
    const ok = () => S() === st && st.d.p === p;
    setTimeout(() => { if (!ok()) return; p.etat = 'bien'; redit('d_parler'); setTimeout(() => { if (!ok()) return; p.etat = ''; p.i++; p.min++; redit('d_parler'); }, 900); }, 1100);
  };
  A.d_applique = i => { const p = D().p; p.ap = +i; p.fini = 1; p.min++; S().pratique = { d: '0:06', p: APPLI[+i][1] }; api.dessine(); };

  /* ---------- mémoriser le Coran : Al-Fatiha, puis les petites sourates de la fin vers le début ---------- */
  const PALIERS = 5, LIGNES_D = [[34, 24, 40], [28, 30, 20], [46, 30], [22, 26, 22, 18], [40, 36], [30, 22, 34]];
  const ORDRE = () => [0, ...Array.from({ length: 36 }, (_, i) => 113 - i), ...(D().h.suite === 'debut' ? Array.from({ length: 76 }, (_, i) => i + 1) : Array.from({ length: 76 }, (_, i) => 77 - i))];
  const nomS = k => SOURATES[ORDRE()[k]][1];
  const H = () => D().h;
  const lignes = () => Array.from({ length: H().rythme }, (_, k) => LIGNES_D[(k + H().fait) % LIGNES_D.length]);
  const aRevoir = () => Math.max(0, H().s ? 1 : 0) + (H().revu ? 0 : 1);
  const motive = t => `<button class="d-motive" data-a="d_motive:${t}">${ic('PlayFilled')}<span><b>Te donner envie</b><small>Courte vidéo, facultative</small></span></button>`;
  A.d_motive = () => api.dire('Une courte vidéo sourcée, à venir');
  E.d_hifz = () => {
    const h = H();
    const chemin = `<div class="d-chemin">${[h.s - 1, h.s, h.s + 1, h.s + 2].filter(k => k >= 0).slice(0, 3).map(k => `<span class="${k < h.s ? 'ok' : k === h.s ? 'ici' : 'clos'}"><i>${k === h.s ? anneau(h.fait / PALIERS, 'd-ann') : ''}${ic(k < h.s ? 'Check' : k === h.s ? 'OpenBook' : 'Lock')}</i><b>${esc(nomS(k))}</b></span>`).join('')}</div>`;
    return { scene: 'dunes-nuit', type: 'plein', seul: 1, cl: 'd', corps: `${haut('Mon Coran')}<div class="d-milieu">${chemin}<small class="d-note">Palier ${Math.min(h.fait + 1, PALIERS)} sur ${PALIERS} · Exemple</small>
      <button class="d-grand or" data-a="d_apprend">${ic('PlayFilled')}<span><b>Apprendre</b><small>${h.rythme} ligne${h.rythme > 1 ? 's' : ''} aujourd’hui</small></span>${h.appris ? `<em>${ic('Check')}</em>` : ''}</button>
      <button class="d-grand" data-a="d_revoir">${ic('Repeat')}<span><b>Revoir</b><small>${aRevoir() ? aRevoir() + ' à revoir aujourd’hui' : 'Fini pour aujourd’hui'}</small></span>${aRevoir() ? '' : `<em>${ic('Check')}</em>`}</button>
      ${h.fait ? '' : motive('sourate')}<button class="d-petit" data-a="d_rythme">${ic('Clock')}Rythme et ordre</button></div>`, pied: comprends() };
  };
  A.d_hifz = () => { H().ecran = null; va('d_hifz'); };
  A.d_rythme = () => { S().feuille = 'd_rythme'; api.dessine(); };
  F.d_rythme = () => `<h2>Chaque jour</h2><div class="d-choix">${[[1, 'Doux'], [3, 'Moyen'], [6, 'Fort']].map(([n, t]) => `<button data-a="d_pose:${n}" class="${H().rythme === n ? 'on' : ''}" aria-pressed="${H().rythme === n}"><strong>${n}</strong><b>${t}</b><small>ligne${n > 1 ? 's' : ''}</small></button>`).join('')}</div>
    <h2>Après les petites</h2><div class="d-suite">${[['fin', 'On continue vers le début', 'Conseillé : sourates plus courtes'], ['debut', 'Al-Baqara, puis dans l’ordre', 'Plus long']].map(x => `<button data-a="d_ordre2:${x[0]}" class="${(H().suite || 'fin') === x[0] ? 'on' : ''}" aria-pressed="${(H().suite || 'fin') === x[0]}"><b>${lie(x[1])}</b><small>${x[2]}</small></button>`).join('')}</div>`;
  A.d_ordre2 = x => { H().suite = x; api.dessine(); };
  A.d_pose = n => { H().rythme = +n; S().feuille = null; api.dessine(); };
  /* la séance : une unité (le verset, ou une partie), répétée 1, 3 ou 11 fois ; à tour de rôle, on a le même temps pour redire */
  const seance = (rev) => { H().ecran = { rev, joue: true, l: 0, m: -1, t: 0, n: 1, toi: false, cache: rev, fini: false }; api.pauseFilm(); S().c.joue = false; va('d_ecoute'); };
  A.d_apprend = () => seance(false);
  A.d_revoir = () => seance(true);
  const inconnu = (l, k) => (l * 3 + k) % 4 === 1; // exemple : les mots pas encore connus, en vert
  const texteH = () => { const e = H().ecran, P = H().parts; return lignes().map((L, l) => `<span class="d-ligne ${P && l === e.l ? 'ici' : ''} ${P && l !== e.l ? 'loin' : ''}" aria-hidden="true">${L.map((w, k) => `<i class="${l === e.l && k === e.m && !e.toi ? 'dit1' : ''} ${inconnu(l, k) ? 'su' : ''} ${e.cache && !(l === e.l && k <= e.m) ? 'cache' : ''}" style="width:${w}%"></i>`).join('')}</span>`).join(''); };
  const tourH = () => { const e = H().ecran, r = H().rep || 3; return `<span class="${e.toi ? 'toi' : ''}">${ic(e.toi ? 'Mic' : e.joue ? 'Sound' : 'PauseFilled')}${e.toi ? 'À toi' : e.joue ? 'Il lit' : 'En pause'}</span><b>${e.n} sur ${r}</b>${H().parts ? `<small>Partie ${e.l + 1} sur ${lignes().length}</small>` : ''}`; };
  E.d_ecoute = () => {
    const h = H(), e = h.ecran || (h.ecran = { joue: false, l: 0, m: -1, t: 0, n: 1 }), rep = h.rep || 3, tour = h.tour !== false;
    if (e.fini) { const n = e.debloque; return { scene: n ? 'village' : 'lac-rose', type: 'plein', seul: 1, cl: 'd', corps: `<div class="d-milieu d-fete"><span class="d-gros ok">${anneau(1, 'clos1')}${ic(n ? 'OpenBook' : 'Check')}</span><h1>${n ? 'Sourate finie' : e.rev ? 'Revu' : 'Palier gagné'}</h1>${n ? `<p>${ic('Lock')}${esc(nomS(h.s))} s’ouvre</p>` : ''}</div>`, pied: `<button class="plein" data-a="retour">${ic('Check')}Terminer</button>` }; }
    return { scene: 'dunes-nuit', type: 'plein', seul: 1, cl: 'd', corps: `${haut(esc(nomS(e.rev && h.s ? h.s - 1 : h.s)), bt('d_hj:cache', e.cache ? 'EyeOff' : 'Eye', e.cache ? 'Montrer le texte' : 'Cacher le texte', e.cache ? 'on' : 'verre'))}<div class="d-milieu"><div class="d-texte" id="d-texte">${texteH()}</div><small class="d-note">${VIENDRA}</small><p class="d-legende"><i></i>Mot nouveau pour toi</p><div class="d-tour" id="d-tour">${tourH()}</div></div>`,
      pied: `<div class="d-cmd"><button data-a="d_hj:rep" class="on" aria-label="Répéter ${rep} fois"><strong>${rep}×</strong><b>Répéter</b></button><button data-a="d_hj:parts" class="${h.parts ? 'on' : ''}" aria-pressed="${!!h.parts}">${ic('Layers')}<b>En parties</b></button><button data-a="d_hj:tour" class="${tour ? 'on' : ''}" aria-pressed="${tour}">${ic('Mic')}<b>À mon tour</b></button></div><div class="deux"><button class="pale" data-a="d_hj:joue" aria-label="${e.joue ? 'Pause' : 'Écouter'}">${ic(e.joue ? 'PauseFilled' : 'PlayFilled')}</button><button class="plein" data-a="d_hj:sais">${ic('Check')}Je la sais</button></div>` };
  };
  A.d_hj = x => {
    const h = H(), e = h.ecran, zero = () => Object.assign(e, { l: 0, m: -1, t: 0, n: 1, toi: false, joue: true });
    if (x === 'joue') { e.joue = !e.joue; if (e.joue && e.n > (h.rep || 3)) zero(); } else if (x === 'cache') e.cache = !e.cache;
    else if (x === 'rep') { h.rep = { 1: 3, 3: 11, 11: 1 }[h.rep || 3]; zero(); } else if (x === 'parts') { h.parts = !h.parts; zero(); } else if (x === 'tour') { h.tour = h.tour === false; zero(); }
    else { e.fini = true; e.joue = false; if (e.rev) h.revu = true; else { h.appris = true; if (++h.fait >= PALIERS) { h.s++; h.fait = 0; e.debloque = true; } } }
    api.dessine();
  };
  TICK.push((dt, n) => {
    if (n !== 'd_ecoute') return; const h = H(), e = h.ecran; if (!e?.joue || S().feuille) return;
    e.t += dt; const L = lignes(), l0 = h.parts ? e.l : 0, mots = h.parts ? L[e.l].length : L.flat().length;
    const fin = () => { e.toi = false; e.m = -1; e.l = l0; if (++e.n > (h.rep || 3)) { e.n = 1; if (h.parts && l0 + 1 < L.length) e.l = l0 + 1; else { e.n = (h.rep || 3); e.l = 0; e.joue = false; api.dessine(); return; } } };
    if (e.toi) { if (e.t < mots * .7 + 1) return; e.t = 0; fin(); }
    else { if (e.t < .7) return; e.t = 0;
      if (e.m + 1 < L[e.l].length) e.m++; else if (!h.parts && e.l + 1 < L.length) { e.l++; e.m = 0; } else if (h.tour !== false) { e.toi = true; e.m = -1; e.l = l0; } else fin(); }
    const z = api.q$('#d-texte'), t = api.q$('#d-tour'); if (z) z.innerHTML = texteH(); if (t) t.innerHTML = tourH();
  });

  /* ---------- les invocations vont par deux : avant et après, entrer et sortir ---------- */
  const PAIRES = [['Clock', 'Sommeil', 'Dormir', 'Réveil'], ['d_porte', 'Maison', 'Sortir', 'Rentrer'], ['d_bol', 'Repas', 'Avant', 'Après'], ['d_route', 'Voyage', 'Départ', 'Retour'], ['Mosquee', 'Mosquée', 'Entrer', 'Sortir'], ['d_eau', 'Toilettes', 'Entrer', 'Sortir'], ['Sun', 'La journée', 'Matin', 'Soir']];
  const AUTRES = [['Mosquee', 'Après la prière'], ['Cloud', 'La pluie'], ['Heart', 'La peine'], ['Leaf', 'La maladie'], ['Gens', 'La famille']];
  const PAL = [3, 10, 30];
  const objectif = () => { const n = D().inv.sues.size, but = PAL.find(p => p > n) || PAL[2]; return `<button class="d-comp" data-a="d_paliers">${anneau(n / but, 'd-ann')}<span><b>Par cœur</b><small>${n} sur ${but}</small></span>${ic('Right')}</button>`; };
  F.d_paliers = () => { const n = D().inv.sues.size; return `<h2>Tes paliers</h2><div class="d-choix">${PAL.map(p => `<div class="${n >= p ? 'on' : ''}">${ic(n >= p ? 'Check' : 'Star')}<strong>${p}</strong><small>par cœur</small></div>`).join('')}</div>`; };
  A.d_paliers = () => { S().feuille = 'd_paliers'; api.dessine(); };
  const gardees = () => D().garde.length ? `<button class="d-comp vert" data-a="d_video">${ic('Keep')}<span><b>De tes vidéos</b><small>${D().garde.length} gardé${D().garde.length > 1 ? 's' : ''}</small></span>${ic('Right')}</button>` : '';
  const sueP = k => [0, 1, 2].some(i => D().inv.sues.has(k + ':' + i));
  const paire = (p, i) => `<div class="d-paire"><span>${ic(p[0])}<b>${p[1]}</b></span>${[0, 1].map(c => `<button data-a="d_sit:p${i}:${c}" class="${sueP('p' + i + '.' + c) ? 'ok' : ''}">${sueP('p' + i + '.' + c) ? ic('Check') : ''}${p[2 + c]}</button>`).join('')}</div>`;
  E.d_invoc = () => { const tout = D().inv.tout; return { scene: 'lac', type: 'plein', seul: 1, cl: 'd', corps: `${haut('Invocations', bt('d_cherche', 'Mic', 'Dire ce que tu cherches', 'verre'))}<div class="d-milieu haut">${gardees()}${tout ? `<div class="d-grille">${AUTRES.map((x, i) => tuile('d_sit:a' + i, x[0], x[1])).join('')}</div><button class="d-petit" data-a="d_tout">${ic('Back')}Les paires</button>` : `${PAIRES.map(paire).join('')}<button class="d-petit" data-a="d_tout">${ic('Grid')}Autres</button>`}</div>`, pied: objectif() }; };
  A.d_invoc = () => { D().inv.tout = false; va('d_invoc'); };
  A.d_tout = () => { D().inv.tout = !D().inv.tout; api.dessine(); };
  A.d_cherche = () => api.dire('Dis « dormir » ou « manger ». Maquette, sans micro');
  A.d_sit = (s, c) => { if (s === 'p6') return A.zikr(+c ? 'soir' : 'matin'); Object.assign(D().inv, { sit: s, c: +c || 0, i: 0, rep: false }); if (api.vue().n === 'd_dua') return api.dessine(); va('d_dua'); };
  E.d_dua = () => {
    const v = D().inv, p = v.sit[0] === 'p' && PAIRES[+v.sit.slice(1)], s = p || AUTRES[+v.sit.slice(1) || 0], base = p ? v.sit + '.' + v.c : v.sit, k = base + ':' + v.i, su = v.sues.has(k);
    return { scene: 'lac', type: 'plein', seul: 1, cl: 'd', corps: `${haut(s[1])}<div class="d-milieu">${p ? `<div class="d-deux" role="group">${[0, 1].map(c => `<button data-a="d_sit:${v.sit}:${c}" class="${c === v.c ? 'on' : ''}" aria-pressed="${c === v.c}">${p[2 + c]}</button>`).join('')}</div>` : ''}<span class="d-picto">${ic(s[0])}</span>${aVenir(v.i ? [80, 94, 66, 88, 50] : [62, 44], 'Invocation et source, à venir')}
      <div class="d-tailles" role="group" aria-label="De la plus courte à la plus longue">${[0, 1, 2].map(i => `<button data-a="d_autre:${i}" class="${i === v.i ? 'on' : ''}" aria-pressed="${i === v.i}" aria-label="${['La plus courte', 'Moyenne', 'La plus longue'][i]}">${'<i></i>'.repeat(i + 1)}${v.sues.has(base + ':' + i) ? `<em>${ic('Check')}</em>` : ''}</button>`).join('')}</div><small class="d-note">${lie(['La plus courte', 'Un peu plus longue', 'La plus longue'][v.i])}</small></div>`,
      pied: `<div class="d-cmd"><button data-a="${son('Écoute. Maquette, sans son')}">${ic('Sound')}<b>Écouter</b></button><button data-a="${son('À toi, répète. Maquette, sans micro')}">${ic('Mic')}<b>Répéter</b></button><button data-a="d_preuve:vide">${ic('Scale')}<b>Preuve</b></button></div><button class="${su ? 'pale d-su' : 'plein'}" data-a="d_sue">${ic(su ? 'Check' : 'Star')}${su ? 'Je la sais' : 'Je la sais par cœur'}</button>` };
  };
  A.d_autre = i => { D().inv.i = +i; api.dessine(); };
  A.d_sue = () => { const v = D().inv, k = (v.sit[0] === 'p' ? v.sit + '.' + v.c : v.sit) + ':' + v.i; v.sues.has(k) ? v.sues.delete(k) : v.sues.add(k); api.dessine(); if (v.sues.size === PAL[0] && v.sues.has(k)) api.dire('Palier gagné'); };

  /* ---------- guide : ablutions (liste sourcée des cartes) et prière (piliers, texte arabe recopié de la source) ---------- */
  const W = CARTES.find(c => c.t === 'l');
  const GUIDES = {
    ablutions: { nom: 'Les ablutions', m: [0, 1, 2, 3].map(i => ({ court: ['Visage', 'Bras', 'Tête', 'Pieds'][i], fr: W.fr[i], ar: W.ar[i] })) },
    priere: { nom: 'La prière', m: [
      ['Debout', 'Se tenir debout quand on le peut', 'القيام مع القدرة', 'debout'],
      ['Takbir', 'Le takbir d’entrée en prière', 'تكبيرة الإحرام', 'debout'],
      ['Fatiha', 'Réciter la Fatiha', 'قراءة الفاتحة', 'debout'],
      ['Incliné', 'L’inclinaison', 'الركوع', 'incline'],
      ['Relevé', 'Se relever de l’inclinaison', 'الرفع منه', 'debout'],
      ['Prosterné', 'La prosternation sur les sept membres', 'السجود على الأعضاء السبعة', 'prosterne'],
      ['Redressé', 'Se redresser de la prosternation', 'الاعتدال منه', 'assis'],
      ['Assis', 'S’asseoir entre les deux prosternations', 'الجلسة بين السجدتين', 'assis'],
      ['Tashahhud', 'Le dernier tashahhud, et s’asseoir pour lui', 'التشهد الأخير والجلوس له', 'assis'],
      ['Salut', 'Les deux salutations', 'التسليمتان', 'assis'],
    ].map(([court, fr, ar, pose]) => ({ court, fr, ar, pose, parle: court === 'Takbir' || court === 'Fatiha' })) },
  };
  ['visage', 'bras', 'tete', 'pieds'].forEach((p, i) => GUIDES.ablutions.m[i].pose = p);
  const SRC_P = { nom: 'Muhammad ibn Abd al-Wahhab, Shurut al-Salat (les 14 piliers)', url: 'https://app.turath.io/book/11266?print_page=1%2C6' };
  const source = g => g === 'priere' ? `<a class="d-src" href="${SRC_P.url}" target="_blank" rel="noopener">Source : ${SRC_P.nom}</a><em class="d-ex">Traduction à vérifier</em>` : `<small>Source : ${esc(W.s)}</small>`;
  /* dessins : jamais de tête, de visage ni de cou. Le haut du corps s'arrête net aux épaules. La prière ne montre que la posture */
  const corps = d => `<g class="d-corps">${d}</g>`, eau = l => `<g class="d-goutte">${l.map(([x, y]) => `<path d="M${x} ${y}c4 5 6 8 6 11a6 6 0 0 1-12 0c0-3 2-6 6-11z"/>`).join('')}</g>`;
  const sol = '<path class="d-sol" d="M10 110h100"/>';
  const main = '<path d="M44 108V66L32 52c-4-6 3-11 8-7l8 9V26c0-7 9-7 9 0v24h2V18c0-7 9-7 9 0v32h2V23c0-7 9-7 9 0v30h2V34c0-7 9-7 9 0v44c0 14-8 20-12 24v6z"/>';
  const DESSINS = {
    debout: ['Personne debout, sans tête', sol + corps('<path d="M38 32h44q5 0 5.500 5l6.500 63H26l6.500-63q.500-5 5.500-5z"/><rect x="36" y="101" width="18" height="8" rx="3"/><rect x="66" y="101" width="18" height="8" rx="3"/>')],
    incline: ['Personne inclinée, sans tête', sol + corps('<path d="M24 54q2-13 18-13l52 3q4 0 4 5v14q0 5-4 5l-38-1-2 42H32l-2-30q-8-12-6-25z"/><path d="M32 101h32q3 8-2 8H32z"/>')],
    prosterne: ['Personne prosternée, sans tête', sol + corps('<path d="M26 92q2-30 22-34 24 0 50 30l-10 16q-20-16-34-16l-4 20H26z"/><path d="M14 100h44v9H14z"/><path d="M84 92l12-6 8 17h10v6H96z"/>')],
    assis: ['Personne assise, sans tête', sol + corps('<path d="M32 40q0-4 4-4h26q4 0 5 4l6 48H32z"/><path d="M28 88h54q18 2 18 14v7H28q-4 0-4-6v-9q0-6 4-6z"/><path d="M12 101h14v8H12z"/>')],
    visage: ['Deux mains pleines d’eau', '<path class="d-eaub" d="M24 66q36 14 72 0-4 24-36 24T24 66z"/>' + corps('<path d="M14 56q10-2 14 12 6 20 31 22v12q-20 2-32-12L10 64q-2-8 4-8zM106 56q-10-2-14 12-6 20-31 22v12q20 2 32-12l17-26q2-8-4-8z"/>') + eau([[44, 24], [60, 36], [76, 24]])],
    bras: ['Une main et un avant-bras sous l’eau', corps('<g transform="rotate(90 60 70) translate(14 4) scale(.82)">' + main + '</g>') + eau([[28, 14], [56, 8], [84, 14]])],
    tete: ['Une main mouillée qui passe', corps('<g transform="translate(14 8) scale(.86)">' + main + '</g>') + '<path class="d-geste" d="M14 30q22-24 56-22M62 2l9 6-8 8"/>' + eau([[106, 56], [104, 82]])],
    pieds: ['Un pied sous l’eau', sol + corps('<path d="M38 40h24v36q0 10 14 13l22 6q10 3 10 9v5H44q-8 0-8-9 0-9 4-16z"/>') + eau([[76, 36], [92, 52], [100, 28]])],
  };
  const dessin = (p, cl = '') => `<svg class="d-sil ${cl}" viewBox="0 0 120 120" role="img" aria-label="${DESSINS[p][0]}">${DESSINS[p][1]}</svg>`;
  const su = (g, i) => D().g.sus.has(g + ':' + i);
  E.d_guide = () => ({ scene: 'village', type: 'plein', seul: 1, cl: 'd', corps: `${haut('Apprendre à prier')}<div class="d-milieu">${Object.entries(GUIDES).map(([k, g], n) => { const f = g.m.filter((_, i) => su(k, i)).length; return `<button class="d-porte" data-a="d_guide:${k}" ${img(n ? 'tapis' : 'eau')}>${ic(n ? 'Mosquee' : 'd_eau')}<b>${n ? 'La prière' : 'Les ablutions'}</b><span class="d-points" role="img" aria-label="${f} sus sur ${g.m.length}">${g.m.map((_, i) => `<i class="${su(k, i) ? 'on' : ''}"></i>`).join('')}</span></button>`; }).join('')}</div>`, pied: comprends() });
  /* tout l'ordre sur un écran : on touche sa partie */
  const nomP = (g, i) => GUIDES[g].m[i]?.court || (i < 0 ? 'Le début' : i >= GUIDES[g].m.length ? 'La fin' : 'Partie ' + (i + 1));
  E.d_ordre = v => { const G = GUIDES[v.g]; return { scene: v.g === 'priere' ? 'tapis' : 'eau', type: 'plein', seul: 1, cl: 'd', corps: `${haut(G.nom)}<div class="d-milieu haut"><ol class="d-ordre">${G.m.map((m, i) => `<li><button data-a="d_guide:${v.g}:${i}" class="${su(v.g, i) ? 'ok' : ''}"><i>${su(v.g, i) ? ic('Check') : i + 1}</i>${dessin(m.pose, 'mini')}<b>${nomP(v.g, i)}</b>${bulleP(m)}${ic('Right')}</button></li>`).join('')}</ol>${v.g === 'priere' ? `<div class="d-aussi"><small>${lie('Piliers aussi, dans toute la prière :')}</small><span class="ar" lang="ar">الطمأنينة في جميع الأركان، والترتيب، والصلاة على النبي ﷺ</span>${source('priere')}</div>` : ''}</div>`, pied: `<button class="plein" data-a="d_guide:${v.g}:0">${ic('PlayFilled')}Tout suivre</button>` }; };
  A.d_guide = (g, i) => { if (!g) return va('d_guide'); D().g.ec = null; if (i === undefined) return va('d_ordre', { g }); if (api.vue().n === 'd_pas') Object.assign(api.vue(), { g, i: +i || 0 }), S().feuille = null, api.dessine(false); else va('d_pas', { g, i: +i || 0 }); };
  /* même posture, mais là on parle : une petite bulle */
  const bulleP = m => m.parle ? `<i class="d-parle" role="img" aria-label="On dit une parole">${ic('Chat')}</i>` : '';
  const cadre = m => `<div class="d-cadre">${bulleP(m)}${dessin(m.pose)}<small>Dessin à valider</small></div>`;
  E.d_pas = v => {
    const G = GUIDES[v.g], N = G.m.length, m = G.m[v.i], retrouve = bt('d_retrouve', 'Grid', 'Retrouver une partie', 'verre');
    if (v.i >= N) return { scene: 'village', type: 'plein', seul: 1, cl: 'd', corps: `${haut(v.g === 'priere' ? 'Après la prière' : 'Et toujours', retrouve)}<div class="d-milieu">${v.g === 'priere'
        ? (D().garde.length ? `<small class="d-note">Gardé de ta vidéo</small>${D().garde.map(k => `<button class="d-grand" data-a="d_video">${ic('Keep')}<span><b>${lie(CITES[k].nom)}</b><small>${lie(CITES[k].video)}</small></span></button>`).join('')}` : `<span class="d-picto">${ic('Mosquee')}</span>${aVenir([80, 60], 'Invocations après la prière, à venir')}`)
        : `${W.fr.slice(4).map((t, i) => `<div class="d-fait">${ic(i ? 'Repeat' : 'Layers')}<span><span class="ar" lang="ar">${W.ar[4 + i]}</span><b>${lie(t)}</b></span></div>`).join('')}<small class="d-note">Source : ${esc(W.s)}</small><button class="d-petit" data-a="d_preuve:3">${ic('Scale')}Preuve</button>`}</div>`,
      pied: `<div class="deux"><button class="pale" data-a="d_va:${N - 1}" aria-label="Celui d’avant">${ic('Back')}</button><button class="plein" data-a="retour">${ic('Check')}Terminer</button></div>` };
    const voisin = (j, t) => `<button data-a="d_va:${j}" ${j < 0 || j >= N ? 'disabled' : ''}><small>${t}</small><b>${nomP(v.g, j)}</b></button>`;
    return { scene: v.g === 'priere' ? 'tapis' : 'eau', type: 'plein', seul: 1, cl: 'd d-pasv', corps: `${haut(`${v.g === 'priere' ? 'Prière' : 'Ablutions'} ${v.i + 1}/${N}`, retrouve)}${barres(v.i, N)}<div class="d-milieu haut"><div class="d-voisins">${voisin(v.i - 1, 'Avant')}<span>${nomP(v.g, v.i)}</span>${voisin(v.i + 1, 'Après')}</div><div class="d-carte">${cadre(m)}
        <div class="d-fait seul"><span><span class="ar" lang="ar">${m.ar}</span><b>${lie(m.fr)}</b></span></div></div><div class="d-srcb">${source(v.g)}</div>
        ${v.i + 1 < N ? `<div class="d-passe">${ic('Down')}<span>Pour passer à la suite : à venir</span></div>` : ''}<div class="d-dit"><b>${ic('Chat')}Ce qu’on dit</b>${gris([60, 40])}<small>${VIENDRA}</small></div>
        <div class="d-liens"><button class="d-petit" data-a="d_preuve:${v.g === 'priere' ? 'p' + v.i : 3}">${ic('Scale')}Preuve</button><button class="d-petit" data-a="d_plus">${ic('Ajout')}Plus</button></div></div>`,
      pied: `<div class="d-cmd"><button data-a="${son('Écoute ce qu’on dit. Maquette, sans son')}">${ic('Sound')}<b>Écouter</b></button><button data-a="${son('À toi, répète. Maquette, sans micro')}">${ic('Mic')}<b>Répéter</b></button><button data-a="d_sais" class="${su(v.g, v.i) ? 'on' : ''}" aria-pressed="${su(v.g, v.i)}">${ic('Check')}<b>Je sais</b></button></div><div class="deux"><button class="pale" data-a="d_va:${v.i - 1}" aria-label="Celui d’avant" ${v.i ? '' : 'disabled'}>${ic('Back')}</button><button class="plein" data-a="d_va:${v.i + 1}" aria-label="Celui d’après">${ic('Right')}</button></div>` };
  };
  A.d_va = i => { api.vue().i = Math.max(0, +i); api.dessine(false); };
  A.d_sais = () => { const v = api.vue(), k = v.g + ':' + v.i, s = D().g.sus; s.has(k) ? s.delete(k) : s.add(k); api.dessine(); };
  A.d_retrouve = () => { S().feuille = 'd_retrouve'; api.dessine(); };
  F.d_retrouve = () => { const v = api.vue(), G = GUIDES[v.g]; return `<h2>Où en étais-tu ?</h2><div class="d-vignettes">${G.m.map((m, i) => `<button data-a="d_guide:${v.g}:${i}" class="${i === v.i ? 'on' : ''}" aria-label="Partie ${i + 1}, ${m.court}">${dessin(m.pose, 'moy')}<strong>${i + 1}</strong><b>${m.court}</b></button>`).join('')}</div><small class="d-or">Dessins à valider</small>`; };
  A.d_plus = () => { S().feuille = 'd_plus'; api.dessine(); };
  F.d_plus = () => `<h2>Pour faire mieux</h2>${aVenir([84, 62, 72], 'La Sunna de ce mouvement, avec sa source, à venir')}`;

  /* ---------- preuves : livres de hadiths et dictionnaire, discret ---------- */
  const HC = CARTES.find(c => c.t === 'h');
  const LIVRES_H = ['Les 40 de Nawawi', 'Al Bukhârî', 'Muslim', 'Abû Dâwûd', 'At-Tirmidhî', 'An-Nasâ’î', 'Ibn Mâjah'];
  const hadith = () => `<div class="d-fait seul"><span><span class="ar" lang="ar">${HC.a}</span><b>${lie(HC.r)}</b><small>${esc(HC.s)}</small></span></div>`;
  const MOTS = CARTES.filter(c => c.t === 'mot');
  const trouve = () => { const q = D().q.trim().toLowerCase(), l = MOTS.filter(m => !q || m.fr.toLowerCase().includes(q) || m.ar.replace(/[\u064b-\u0652]/g, '').includes(q.replace(/[\u064b-\u0652]/g, ''))); return l.map(m => `<button class="d-mot" data-a="${son('Le mot, lu. Maquette, sans son')}">${ic('Sound')}<span>${esc(m.fr)}</span><span class="ar" lang="ar">${m.ar}</span></button>`).join('') || aVenir([60, 40], 'Pas encore dans le dictionnaire'); };
  let branche = null;
  const ecoute = () => { const b = api.boite; if (!b || branche === b) return; branche = b; b.addEventListener('input', e => { if (e.target.id !== 'd-q') return; D().q = e.target.value; const r = api.q$('#d-res'); if (r) r.innerHTML = trouve(); }); };
  E.d_preuves = v => {
    const o = v.o; ecoute();
    if (o === 'dico') return { scene: 'livres', type: 'rien', seul: 1, cl: 'd', corps: `${haut('Dictionnaire')}<div class="d-liste"><label class="champ">${ic('Search')}<input id="d-q" type="search" placeholder="Un mot" autocomplete="off" value="${esc(D().q)}"></label><div id="d-res" class="d-res">${trouve()}</div></div>` };
    if (o !== undefined) return { scene: 'livres', type: 'rien', seul: 1, cl: 'd', corps: `${haut(LIVRES_H[o])}<div class="d-liste">${o === 0 ? `<small class="d-or">Hadith 5</small>${hadith()}${aVenir([90, 66], 'Les autres hadiths, à venir')}` : [0, 1, 2].map(() => aVenir([92, 78, 50], 'Hadiths du livre, à venir')).join('')}</div>` };
    return { scene: 'livres', type: 'rien', seul: 1, cl: 'd', corps: `${haut('Les preuves')}<div class="d-liste"><button class="d-grand" data-a="d_preuves:dico">${ic('Search')}<span><b>Dictionnaire</b><small>Chercher un mot</small></span></button>${LIVRES_H.map((l, i) => `<button class="d-rang" data-a="d_preuves:${i}">${ic('Book')}<b>${l}</b>${ic('Right')}</button>`).join('')}</div>` };
  };
  A.d_preuves = o => { S().feuille = null; if (o === undefined) return va('d_preuves'); if (o === 'dico') D().q = ''; va('d_preuves', { o: o === 'dico' ? o : +o }); };
  A.d_preuve = k => { S().feuille = 'd_preuve/' + k; api.dessine(); };
  const savants = `<div class="d-savants"><b>Des savants l’expliquent</b>${[0, 1].map(() => `<span><i>${ic('PlayFilled')}</i>${gris([70, 45])}<em>À venir</em></span>`).join('')}</div>`;
  F.d_preuve = k => { const p = k[0] === 'p' && GUIDES.priere.m[k.slice(1)]; if (p) return `<h2>La preuve</h2><div class="d-fait seul"><span><span class="ar" lang="ar">${p.ar}</span><b>${lie(p.fr)}</b>${source('priere')}</span></div>${savants}`;
    const c = CARTES[+k]; if (!c) return `<h2>La preuve</h2>${aVenir([84, 62], 'Texte et source, à venir')}${savants}`;
    return `<h2>La preuve</h2>${c.t === 'h' ? hadith() : `<div class="d-fait seul"><span>${c.t === 'l' ? `<span class="ar" lang="ar">${c.ar.join('، ')}</span>` : `<span class="ar" lang="ar">${c.a}</span><b>${c.r}</b>`}<small>${esc(c.s)}</small></span></div>`}${savants}<button class="pale d-livres" data-a="d_preuves:${c.t === 'h' ? 0 : ''}">${ic('Book')}${c.t === 'h' ? 'Ouvrir le livre' : 'Les livres'}</button>`; };
  const livresAvant = A.d_preuves; A.d_preuves = o => livresAvant(o === '' ? undefined : o);
  /* « voir la preuve » depuis une carte retournée */
  const cartesAvant = E.cartes;
  E.cartes = v => { const r = cartesAvant(v), k = S().file?.[0], c = CARTES[k];
    if (c?.s && (S().dos || S().lig?.tout)) { const b = `<button class="d-voir" data-a="d_preuve:${k}">${ic('Scale')}Voir la preuve</button>`;
      r.corps = c.t === 'l' ? r.corps.replace(/<div class="note">[^<]*<\/div>/, b) : r.corps.replace(c.s + '</div>', b + '</div>'); }
    return r; };

  /* ---------- lien (b) : « dans cette vidéo », à garder, rappelé après la prière ---------- */
  const CITES = { h: { nom: 'Un hadith', k: 4, video: 'Les 40 hadiths' }, w: { nom: 'Les obligations des ablutions', k: 3, video: 'Les ablutions' } };
  const cite = l => !l?.s ? null : l.s === 'wudu' && l.i === 0 ? 'w' : l.s.startsWith('nawawi') && sen(l.s).pas[l.i][4] === 4 ? 'h' : null;
  const lecteurAvant = E.lecteur;
  E.lecteur = v => { const r = lecteurAvant(v), k = cite(S().l);
    if (k) { const b = `<button class="d-dans ${D().garde.includes(k) ? 'ok' : ''}" data-a="d_video:${k}">${ic(D().garde.includes(k) ? 'Check' : 'Extrait')}Dans cette vidéo</button>`;
      // à la place vide de l'en-tête : l'écran ne grandit pas
      r.corps = r.corps.replace(/(<header class="tete">(?:(?!<\/header>)[\s\S])*?)<span><\/span>/, (m, a) => a + b);
      if (!r.corps.includes('d-dans')) r.corps = r.corps.replace('</header>', '</header>' + b); }
    return r; };
  A.d_video = k => { S().feuille = 'd_video/' + (k || D().garde[0]); api.dessine(); };
  F.d_video = k => { const c = CITES[k], g = D().garde.includes(k); return `<h2>Dans cette vidéo ${ex}</h2>${k === 'h' ? hadith() : `<div class="d-fait seul"><span><b>${lie(c.nom)}</b><small>${esc(CARTES[3].s)}</small></span></div>`}<button class="${g ? 'pale d-su' : 'plein'}" data-a="d_garde:${k}">${ic(g ? 'Check' : 'Keep')}${g ? 'Gardé' : 'Garder'}</button><p class="d-rappel">${ic('Mosquee')}<span>${lie('Rappelé après la prière')}</span></p><button class="d-petit" data-a="d_preuve:${c.k}">${ic('Scale')}Preuve</button>`; };
  A.d_garde = k => { const g = D().garde, i = g.indexOf(k); i < 0 ? g.push(k) : g.splice(i, 1); api.dessine(); };
  const jourAvant = E.jour;
  E.jour = v => { const r = jourAvant(v), g = S().d?.garde;
    if (g?.length) r.corps = r.corps.replace('<div class="corps">', `<div class="corps"><button class="d-comp vert" data-a="d_video">${ic('Mosquee')}<span><b>Après la prière</b><small>${lie(CITES[g[0]].nom)}</small></span>${ic('Right')}</button>`);
    return r; };

  Object.assign(NOMV, { d_parler: 'Parler arabe (essai)', d_hifz: 'Mémoriser le Coran', d_ecoute: 'Apprendre une sourate', d_invoc: 'Invocations', d_dua: 'Une invocation', d_guide: 'Guide prière et ablutions', d_ordre: 'Tout l’ordre', d_pas: 'Un mouvement', d_preuves: 'Les preuves' });
  Object.assign(NOMF, { d_compris: 'Ta prière, mot à mot', d_rythme: 'Mon rythme', d_paliers: 'Paliers', d_retrouve: 'Retrouver', d_plus: 'Plus', d_preuve: 'La preuve', d_video: 'Dans cette vidéo' });

  /* ---------- démonstrations ---------- */
  const pose = (...p) => { S().pile = [{ n: 'jour' }, ...p]; };
  DEMO['d-parler'] = ['.d-rond', () => pose({ n: 'd_parler' })];
  DEMO['d-hifz'] = ['.d-grand.or', () => pose({ n: 'd_hifz' })];
  DEMO['d-invoc'] = ['.d-paire', () => pose({ n: 'd_invoc' })];
  DEMO['d-guide'] = ['.d-porte', () => pose({ n: 'd_guide' })];
  DEMO['d-video'] = ['.d-dans', () => { const s = api.SENTIERS.find(x => x.livre === 'nawawi' && x.pas.some(p => p[4] === 4)), i = s.pas.findIndex(p => p[4] === 4); S().l = { joue: true, ...api.leconFilm(s.id, i), t: 90 }; S().son = 'film'; pose({ n: 'lecteur' }); }];
  DEMO['d-preuves'] = ['.d-grand', () => pose({ n: 'd_preuves' })];
});
