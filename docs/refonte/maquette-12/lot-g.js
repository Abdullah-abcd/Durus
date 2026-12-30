/* lot g (maquette 16, « Coran, menus, micro ») : lire le Coran, les 114 d'un écran, récitateurs, parler comme avec un ami,
   « Aujourd'hui » reconnu comme menu, après la prière, icônes à fond de couleur. Tout est simulé. */
(window.NEUFS_LOTS = window.NEUFS_LOTS || []).push(
  { v: 16, k: 'g-lire', nom: 'Lire le Coran', i: 'OpenBook', im: 'dunes-nuit', d: 'Lis. Écoute si tu veux, en bas.' },
  { v: 16, k: 'g-sourates', nom: 'Les 114 sourates', i: 'Grid', im: 'pic', d: 'Numéro, nom, nom arabe. Juz ʿAmma en premier.' },
  { v: 16, k: 'g-recit', nom: 'Tes récitateurs', i: 'Sound', im: 'mer', d: 'Trois favoris. Le « ? » dit ce qu’on sait.' },
  { v: 16, k: 'g-parler', nom: 'Parler comme à un ami', i: 'Mic', im: 'lac-rose', d: 'Il lance le sujet. Tu réponds avec ses mots.' },
  { v: 16, k: 'g-icone', nom: 'Une couleur vraiment à toi', i: 'Palmier', im: 'route', d: 'Le fond change, pas juste le bord.' },
  { v: 16, k: 'g-apres', nom: 'Après la prière', i: 'Mosquee', im: 'village', d: 'Un seul rappel, dans Aujourd’hui.' },
);
(window.LOTS = window.LOTS || []).push(api => {
  const { E, F, A, DEMO, TICK, NOMF, NOMV, GENS, PRIERES, prochaine, sen, ic, esc, nb, lie, img, tete, bt, retour, moi } = api;
  const S = () => api.S, redit = () => api.dessine(), elle = () => S().sexe === 'f';
  const tpl = h => { const t = document.createElement('template'); t.innerHTML = h; return t; };
  const nom = n => esc(SOURATES[n - 1][1]);
  /* nombre de versets : métadonnées Tanzil (../maquette/chemin4.js) */
  const AYAS = [7,286,200,176,120,165,206,75,129,109,123,111,43,52,99,128,111,110,98,135,112,78,118,64,77,227,93,88,69,60,34,30,73,54,45,83,182,88,75,85,54,53,89,59,37,35,38,29,18,45,60,49,62,55,78,96,29,22,24,13,14,11,11,18,12,12,30,52,52,44,28,28,20,56,40,31,50,40,46,42,29,19,36,25,22,17,19,26,30,20,15,21,11,8,8,19,5,8,8,11,11,8,3,9,5,4,7,3,6,3,5,4,5,6];
  const DUREE = 40; // comme le lecteur de la maquette : récitation simulée

  /* ================= LIRE ================= */
  const O = () => S().glire ||= { surligne: true, suivre: false, taille: 1 };
  const joue = () => S().son === 'coran' && S().c.joue;
  const lance = n => { Object.assign(S().c, { n, t: 0, joue: true, fin: null, ph: 0, pt: 0, tour: 1, verset: 1, coeur: false }); api.pauseFilm(); S().son = 'coran'; };
  const ici = s => S().son === 'coran' && S().c.n === s ? Math.min(AYAS[s - 1] - 1, Math.floor(S().c.t / DUREE * AYAS[s - 1])) : -1;
  const chiffres = n => String(n).replace(/\d/g, d => '٠١٢٣٤٥٦٧٨٩'[d]);
  /* le texte, seulement s'il vient du fichier Tanzil (coran.js). Sinon des places vides, et on le dit */
  const texte = s => {
    const T = window.CORAN?.s?.[s - 1];
    if (T) return `<div class="g-texte ar" lang="ar">${T.map((v, k) => `<span class="g-v" data-v="${k}">${v.replace(/&/g, '&amp;').replace(/</g, '&lt;')} <i>${chiffres(k + 1)}</i> </span>`).join('')}</div>
      <p class="g-mention">Texte : <b>Tanzil.net</b>, recopié sans changement.</p>`;
    const n = Math.min(AYAS[s - 1], 60);
    return `<div class="g-vide"><b>Le texte n’est pas encore là</b><small>${lie('Il viendra du fichier de Tanzil.net, jamais tapé à la main.')}</small></div>
      <div class="g-places" aria-label="Places des versets, vides">${Array.from({ length: n }, (_, k) => `<span class="g-v" data-v="${k}"><em>${k + 1}</em><i style="width:${58 + (k * 37) % 36}%"></i>${k % 3 ? `<i style="width:${30 + (k * 23) % 50}%"></i>` : ''}</span>`).join('')}${AYAS[s - 1] > n ? `<small>et ${AYAS[s - 1] - n} autres versets</small>` : ''}</div>`;
  };
  const barre = s => {
    const c = S().c, o = O(), ailleurs = S().son === 'coran' && c.joue && c.n !== s, va = joue() && c.n === s;
    return `<div class="g-barre">${ailleurs ? `<button class="g-ailleurs" data-a="g_va">${ic('Sound')}<span>Il récite ${nom(c.n)}</span>${ic('Right')}</button>` : ''}<div>
      <button data-a="g_recule" aria-label="Reculer de 15 secondes">${ic('Moins')}<em>15</em></button>
      <button class="g-play" data-a="g_joue" aria-label="${va ? 'Pause' : 'Écouter'}">${ic(va ? 'PauseFilled' : 'PlayFilled')}</button>
      <button data-a="g_suivre" class="${o.suivre ? 'on' : ''}" aria-pressed="${o.suivre}" aria-label="Suivre la récitation">${ic('Next')}<em>Suivre</em></button></div></div>`;
  };
  let entendu = 0, haut = 0, cache = false;
  E.g_lire = v => {
    const s = v.s, o = O(), x = SOURATES[s - 1];
    return { scene: 'dunes-nuit', type: 'rien', seul: 1, cl: `g-page t${o.taille} ${o.surligne ? 'g-sur' : ''}`,
      barre: `<header class="g-tete">${bt('retour', 'Back', 'Retour', 'ret')}<div><b>${s} · ${nom(s)}</b><span class="ar" lang="ar">${x[0]}</span></div>${bt('feuille:g_page', 'Text', 'Réglages de lecture')}</header>`,
      corps: `${texte(s)}<nav class="g-suite">${s > 1 ? `<button data-a="g_page:-1">${ic('Back')}${nom(s - 1)}</button>` : '<span></span>'}${s < 114 ? `<button data-a="g_page:1">${nom(s + 1)}${ic('Right')}</button>` : ''}</nav>${barre(s)}`,
      apres: z => {
        const b = z.querySelector('.g-barre'); b.classList.toggle('loin', cache); haut = z.scrollTop;
        /* la barre s'efface quand on lit vers le bas, revient au moindre retour ou au toucher */
        z.addEventListener('scroll', () => { const y = z.scrollTop; if (Math.abs(y - haut) < 12) return; cache = y > haut && y > 60 && y + z.clientHeight < z.scrollHeight - 40; haut = y; b.classList.toggle('loin', cache); }, { passive: true });
        z.addEventListener('click', e => { if (!e.target.closest('button')) { cache = false; b.classList.remove('loin'); } });
        marque(z, s);
      } };
  };
  const marque = (z, s) => {
    const k = ici(s), e = z.querySelector(`.g-v[data-v="${k}"]`), avant = z.querySelector('.g-v.lu');
    if (e === avant) return; avant?.classList.remove('lu'); if (!e) return; e.classList.add('lu');
    if (O().suivre && joue()) { const r = e.getBoundingClientRect(), q = z.getBoundingClientRect(); if (r.top < q.top + 20 || r.bottom > q.bottom - 110) z.scrollTo({ top: z.scrollTop + r.top - q.top - z.clientHeight * .3, behavior: 'smooth' }); }
  };
  TICK.push((dt, n) => {
    const c = S().c, v = api.vue();
    if (n !== 'g_lire') { entendu = 0; return; }
    /* la sourate finit et la suivante commence : on reste sur sa page, sauf « Suivre » */
    if (entendu === v.s && c.n !== v.s && S().son === 'coran' && O().suivre) { v.s = c.n; entendu = c.n; return redit(); }
    entendu = c.n;
    const z = api.q$('.zone'); if (z && joue()) marque(z, v.s);
  });
  A.g_lire = n => { S().feuille = null; cache = false; api.aller({ n: 'g_lire', s: +n }); };
  A.g_page = d => { const v = api.vue(); v.s = Math.min(114, Math.max(1, v.s + +d)); cache = false; redit(); };
  A.g_va = () => { api.vue().s = S().c.n; redit(); };
  A.g_joue = () => { const s = api.vue().s, c = S().c; if (S().son === 'coran' && c.n === s) { c.joue = !c.joue; if (c.joue) api.pauseFilm(); } else lance(s); entendu = s; redit(); };
  A.g_recule = () => { const c = S().c; c.t = Math.max(0, c.t - 15); c.fin = null; redit(); api.dire('15 s en arrière'); };
  A.g_suivre = () => { O().suivre = !O().suivre; redit(); api.dire(O().suivre ? 'La page suit la récitation' : 'Tu restes sur ta page'); };
  A.g_opt = k => { if (k === 'taille') O().taille = (O().taille + 1) % 3; else O()[k] = !O()[k]; redit(); };
  F.g_page = () => { const o = O(), l = (k, i, t, d, on) => `<button class="ligne inter" data-a="g_opt:${k}" role="switch" aria-checked="${on}">${ic(i)}<span><b>${t}</b><small>${d}</small></span><u class="${on ? 'on' : ''}"></u></button>`;
    return `<h2>Lecture</h2>${l('surligne', 'Pen', 'Surligner', 'Le verset récité s’éclaire', o.surligne)}${l('suivre', 'Next', 'Suivre', 'La page avance avec la voix', o.suivre)}
      <button class="ligne" data-a="g_opt:taille">${ic('Text')}<span><b>Taille</b><small>${['Petite', 'Moyenne', 'Grande'][o.taille]}</small></span></button>
      <button class="ligne" data-a="feuille:recit">${ic('Sound')}<span><b>Récitateur</b><small>${esc(RECITATEURS[S().c.qui])}</small></span>${ic('Right')}</button>`; };
  /* depuis le lecteur : un bouton pour lire */
  const lcAvant = E.lecteurcoran;
  E.lecteurcoran = v => { const r = lcAvant(v); r.corps = r.corps.replace('<div class="outils">', `<div class="outils"><button data-a="g_lire:${S().c.n}">${ic('OpenBook')}Lire</button>`); return r; };

  /* ================= L'ONGLET CORAN : les 114 d'un écran ================= */
  const R = () => S().recfav ||= [0, 1, 2];
  const court = r => r.split(' ').slice(-1)[0].replace(/^A[a-z]+-/, '');
  const visage = (k, cls = '') => `<i class="g-visage ${cls}" style="--h:${(k * 61 + 190) % 360}" aria-hidden="true">${esc(court(RECITATEURS[k]).normalize('NFD')[0])}</i>`;
  const coranAvant = E.coran;
  E.coran = v => {
    const r = coranAvant(v), t = tpl(r.corps);
    const rec = t.content.querySelector('.recits');
    if (rec) {
      const l = R().includes(S().c.qui) ? R() : [...R().slice(0, 2), S().c.qui];
      rec.innerHTML = l.map(k => `<button data-a="recit:${k}" class="${k === S().c.qui ? 'on' : ''}" aria-label="${esc(RECITATEURS[k])}">${visage(k)}<small>${esc(court(RECITATEURS[k]))}</small></button>`).join('')
        + `<button data-a="feuille:f_recits" aria-label="Tous les récitateurs, et ce qu’on sait d’eux"><i class="g-visage g-tous">?</i><small>Tous</small></button>`;
    }
    const sec = [...t.content.querySelectorAll('section')].pop();
    const s = n => `<button data-a="g_lire:${n}" class="${n === S().c.n ? 'ici' : S().vus.has(n) ? 'vu' : ''}" aria-label="${n}, ${nom(n)}${S().vus.has(n) ? ', écoutée' : ''}"><em>${S().vus.has(n) ? ic('Check') : n}</em><span class="ar" lang="ar">${SOURATES[n - 1][0]}</span><b>${nom(n)}</b>${S().vus.has(n) ? `<u>${n}</u>` : ''}</button>`;
    const amma = Array.from({ length: 37 }, (_, i) => 114 - i);
    const envie = sec.querySelector('.f-motive')?.outerHTML || '';
    sec.innerHTML = `${envie}<div class="g-titre"><h2>Juz ʿAmma</h2><small>la 30<sup>e</sup> partie, les petites</small></div>
      <div class="g-sourates g-amma">${[1, ...amma].map(s).join('')}</div>
      <div class="g-titre"><h2>Toutes les autres</h2><small>de 2 à 77</small></div>
      <div class="g-sourates">${Array.from({ length: 76 }, (_, i) => i + 2).map(s).join('')}</div>`;
    r.corps = t.innerHTML; return r;
  };

  /* ================= RÉCITATEURS : 3 favoris, puis la liste ; « ? » ================= */
  const liste = () => { const ordre = [...R(), ...RECITATEURS.map((_, k) => k).filter(k => !R().includes(k))];
    return `<h2>Récitateurs</h2><div class="g-recs">${ordre.map((k, i) => `${i === 0 ? '<h3>Tes 3 favoris</h3>' : i === R().length ? '<h3>Les autres</h3>' : ''}<div class="g-rec ${k === S().c.qui ? 'on' : ''}">
      <button data-a="recit:${k}">${visage(k)}<span><b>${esc(RECITATEURS[k])}</b>${k === S().c.qui ? '<small>Choisi</small>' : ''}</span></button>
      <button class="g-q ${S().gq === k ? 'on' : ''}" data-a="g_q:${k}" aria-expanded="${S().gq === k}" aria-label="Sa récitation et son pays">?</button>
      <button class="g-coeur ${R().includes(k) ? 'on' : ''}" data-a="f_fav:${k}" aria-pressed="${R().includes(k)}" aria-label="Favori">${ic('Heart')}</button>
      ${S().gq === k ? `<dl><dt>Récitation</dt><dd>à vérifier</dd><dt>Pays</dt><dd>à vérifier</dd><p>Seule source ici : le catalogue de Durus le range « Imam des Haram ».</p></dl>` : ''}</div>`).join('')}</div>
      <small class="g-photo">Photos : à venir.</small>`; };
  F.f_recits = liste; F.recit = liste;
  A.g_q = k => { S().gq = S().gq === +k ? null : +k; redit(); };

  /* ================= PARLER ARABE : comme avec un ami (phrases d'exemple, à faire relire) ================= */
  /* « * » marque les mots de la question qui servent à répondre */
  const q = (m, f) => elle() ? f : m;
  const tours = () => [
    { q: [q('هَلْ *شَاهَدْتَ *الْفِيدْيُو؟', 'هَلْ *شَاهَدْتِ *الْفِيدْيُو؟'), 'Tu as vu la vidéo ?'], r: [['نَعَمْ، *شَاهَدْتُ *الْفِيدْيُو', 'Oui, j’ai vu la vidéo']] },
    { bravo: ['أَحْسَنْتَ', 'أَحْسَنْتِ'], q: ['هَلْ كَانَ *الدَّرْسُ *سَهْلًا أَمْ *صَعْبًا؟', 'La leçon était facile ou difficile ?'], r: [['كَانَ *الدَّرْسُ *سَهْلًا', 'La leçon était facile'], ['كَانَ *الدَّرْسُ *صَعْبًا', 'La leçon était difficile']] },
    { bravo: ['جَيِّدٌ', 'جَيِّدٌ'], q: [q('مَاذَا *أَعْجَبَكَ *فِي *الدَّرْسِ؟', 'مَاذَا *أَعْجَبَكِ *فِي *الدَّرْسِ؟'), 'Qu’est-ce qui t’a plu dans la leçon ?'], r: [['*أَعْجَبَنِي الْمِثَالُ *فِي *الدَّرْسِ', 'J’ai aimé l’exemple dans la leçon'], ['*أَعْجَبَنِي الشَّرْحُ *فِي *الدَّرْسِ', 'J’ai aimé l’explication dans la leçon']] },
    { bravo: ['مُمْتَازٌ', 'مُمْتَازٌ'], q: [q('*مَعَ مَنْ *تُرِيدُ *أَنْ تَتَكَلَّمَ عَنِ الدَّرْسِ؟', '*مَعَ مَنْ *تُرِيدِينَ *أَنْ تَتَكَلَّمِي عَنِ الدَّرْسِ؟'), 'Avec qui veux-tu parler de la leçon ?'], r: [['*أُرِيدُ *أَنْ أَتَكَلَّمَ *مَعَ أَهْلِي', 'Je veux en parler avec ma famille'], ['*أُرِيدُ *أَنْ أَتَكَلَّمَ *مَعَ صَدِيقِي', 'Je veux en parler avec mon ami']] },
    { bravo: ['كَلَامٌ جَمِيلٌ', 'كَلَامٌ جَمِيلٌ'], q: [q('فِي *رَأْيِكَ، لِمَاذَا *هٰذَا *الدَّرْسُ *مُفِيدٌ؟', 'فِي *رَأْيِكِ، لِمَاذَا *هٰذَا *الدَّرْسُ *مُفِيدٌ؟'), 'À ton avis, pourquoi cette leçon est utile ?'], r: [['فِي *رَأْيِي، *هٰذَا *الدَّرْسُ *مُفِيدٌ لِأَنَّنِي تَعَلَّمْتُ شَيْئًا جَدِيدًا', 'À mon avis, elle est utile car j’ai appris une chose nouvelle']] },
  ];
  const NIV = ['Un peu', 'Des phrases', 'Ton avis'], palier = i => i < 2 ? 0 : i < 4 ? 1 : 2;
  const mots = s => s.split(' ').map(w => w[0] === '*' ? [w.slice(1), 1] : [w, 0]);
  const colore = s => mots(s).map(([w, c]) => c ? `<u>${w}</u>` : w).join(' ').replace(/(<\/u>)?([؟،])/g, '$1$2');
  const videos = () => { const s = S(), p = sen(s.mon), f = s.faits[s.mon] || 0, l = [];
    for (let i = Math.min(f, p.pas.length - 1); i >= 0 && l.length < 3; i--) { const x = p.pas[i]; l.push({ t0: x[0], im: x[3] }); }
    if (s.l?.t0 && !l.some(x => x.t0 === s.l.t0)) l.unshift({ t0: s.l.t0, im: s.l.im });
    return l.slice(0, 3); };
  const D = () => S().d ||= { p: null, h: { s: 0, fait: 3, rythme: 3, ecran: null }, inv: { sit: 0, i: 0, sues: new Set() }, g: { sus: new Set(), ec: null }, garde: [], q: '', livre: null, min: 0 };
  const haut2 = (t, d = '') => tete(t, retour, d);
  E.d_parler = () => {
    const d = D(), p = d.p;
    if (!p) { const V = videos(), k = Math.min(S().gv || 0, V.length - 1);
      return { scene: V[k].im, type: 'plein', seul: 1, cl: 'd g-parler', corps: `${haut2('Parler arabe', '<em class="d-essai">Essai</em>')}<div class="d-milieu">
        <div class="g-ami">${moi('frere')}<p>${lie('Salam ! Tu veux qu’on parle de quelle vidéo ?')}</p></div>
        <div class="g-videos" role="group" aria-label="Tes 3 dernières vidéos">${V.map((x, i) => `<button data-a="g_video:${i}" class="${i === k ? 'on' : ''}" aria-pressed="${i === k}"><i ${img(x.im)}>${ic(i === k ? 'Check' : 'PlayFilled')}</i><b>${nb(x.t0)}</b></button>`).join('')}</div></div>`,
        pied: `<button class="d-rond" data-a="d_commence" aria-label="Commencer à parler">${ic('Mic')}</button><b class="d-sous">C’est lui qui commence</b>` }; }
    if (p.fini) return { scene: p.v.im, type: 'plein', seul: 1, cl: 'd g-parler', corps: `${haut2('Bravo')}<div class="d-milieu"><span class="d-gros ok">${api.anneau(1, 'clos1')}${ic('Check')}</span><h2>Tu as répondu 5 fois</h2><p>${lie('Demain, il posera des questions un peu plus longues.')}</p></div>`,
      pied: `<button class="plein" data-a="retour">${ic('Check')}Terminer</button><button class="discret" data-a="d_encore">Un autre sujet</button>` };
    const T = tours(), t = T[p.i], n = palier(p.i), r = t.r[Math.min(p.r, t.r.length - 1)], cachee = n === 2 && !p.aide && p.etat !== 'bien';
    return { scene: p.v.im, type: 'plein', seul: 1, cl: 'd g-parler', corps: `${haut2('Parler arabe', '<em class="d-essai">Essai</em>')}<div class="d-milieu">
        <div class="d-niv" role="img" aria-label="Niveau : ${NIV[n]}">${NIV.map((x, i) => `<span class="${i === n ? 'ici' : i < n ? 'ok' : ''}">${x}</span>`).join('')}</div>
        <div class="g-ami">${moi('frere')}<div class="g-bulle">${t.bravo ? `<small class="ar" lang="ar">${t.bravo[elle() ? 1 : 0]} !</small>` : ''}<p class="ar" lang="ar">${colore(t.q[0])}</p><p class="d-fr">${lie(t.q[1])}</p></div></div></div>`,
      pied: `<div class="d-dis ${p.etat}"><small>${p.etat === 'bien' ? 'Bien dit' : cachee ? 'Réponds avec les mots en couleur' : 'Tu peux répondre'}</small>
          ${cachee ? `<div class="d-souffle" dir="rtl">${mots(r[0]).filter(x => x[1]).map(([w]) => `<button class="ar p" lang="ar" data-a="dire:Ce mot, lu lentement. Maquette, sans son">${w}</button>`).join('')}<button class="g-aide" data-a="g_aide">Aide</button></div>`
      : `<div class="d-souffle" dir="rtl">${mots(r[0]).map(([w, c]) => `<button class="ar ${c ? 'p' : ''}" lang="ar" data-a="dire:Ce mot, lu lentement. Maquette, sans son">${w}</button>`).join('')}</div><small>${lie(r[1])}</small>`}
          ${t.r.length > 1 && !cachee && !p.etat ? `<button class="g-autre" data-a="g_autre">${ic('Repeat')}Autre réponse</button>` : ''}</div>
        <button class="d-rond ${p.etat === 'ecoute' ? 'ec' : ''}" data-a="d_micro" aria-label="Répondre">${ic(p.etat === 'bien' ? 'Check' : 'Mic')}</button>` };
  };
  A.d_parler = () => { D().p = null; api.aller({ n: 'd_parler' }); };
  A.g_video = i => { S().gv = +i; redit(); };
  const neuf = v => ({ v, i: 0, r: 0, aide: false, etat: '' });
  A.d_commence = () => { const V = videos(); D().p = neuf(V[Math.min(S().gv || 0, V.length - 1)]); api.pauseFilm(); S().c.joue = false; redit(); };
  A.d_encore = () => { D().p = null; S().gv = ((S().gv || 0) + 1) % videos().length; redit(); };
  A.g_aide = () => { D().p.aide = true; redit(); };
  A.g_autre = () => { const p = D().p; p.r = 1 - p.r; redit(); };
  A.d_micro = () => {
    const st = S(), p = D().p; if (!p || p.etat) return; p.etat = 'ecoute'; redit();
    const ok = () => S() === st && st.d.p === p && api.vue().n === 'd_parler';
    setTimeout(() => { if (!ok()) return; p.etat = 'bien'; redit();
      setTimeout(() => { if (!ok()) return; Object.assign(p, { etat: '', r: 0, aide: false }); if (++p.i >= tours().length) { p.fini = 1; p.i = 0; } redit(); }, 1300); }, 1100);
  };

  /* ================= AUJOURD'HUI : un menu reconnu, et le rappel d'après la prière ================= */
  const jourAvant = E.jour;
  E.jour = v => {
    const r = jourAvant(v);
    let c = r.corps.replace('<span>Finis <span class="lie">', '<span>Finis <span>').replace(/(<button class="f-lum[^>]*><i><\/i><span>)[\s\S]*?(<\/span><\/button>)/,
      (m, a, b) => `${a}${m.includes('f-lum ok') ? `<span class="g-menu">${ic('Sun')}Aujourd’hui</span> est allumé` : `Finis <span class="g-menu">${ic('Sun')}Aujourd’hui</span> pour l’allumer`}${b}`);
    c = c.replace('10 min, sur ta dernière vidéo', 'Il lance le sujet, tu réponds');
    /* après la prière, jamais avant ni pendant : une seule ligne */
    const t = tpl(c), pr = t.content.querySelector('.priere');
    if (pr && !S().d?.garde?.length) pr.insertAdjacentHTML('afterend', `<button class="g-apres" data-a="onglet:famille">${ic('Gens')}<span><small>Après ${PRIERES[prochaine().k][0]} · exemple</small><b>${lie('Raconte ta vidéo ce soir')}</b></span>${ic('Right')}</button>`);
    r.corps = t.innerHTML; return r;
  };
  /* l'ancien écran « Au bon moment » est fondu dans Aujourd'hui */
  A.f_moment = () => { S().feuille = null; S().pile = [{ n: 'jour' }]; redit(); };
  const notifAvant = F.f_notif;
  if (notifAvant) F.f_notif = a => { const t = tpl(notifAvant(a)); t.content.querySelectorAll('[data-a="f_nmoment"],[data-a="f_moment"]').forEach(e => e.remove()); return t.innerHTML; };

  /* ================= L'ICÔNE : la couleur est le fond ================= */
  const COUL = [['Rouge', '#c62f3b'], ['Orange', '#e8701a'], ['Or', '#d9a400'], ['Vert', '#2f9e44'], ['Turquoise', '#0b9e9a'], ['Ciel', '#2a9df4'], ['Bleu', '#2443c4'], ['Violet', '#7c3fd1'], ['Rose', '#e0479e'], ['Brun', '#8a5230'], ['Noir', '#101216'], ['Blanc', '#dfe3ea']];
  const iconeAvant = F.icone;
  F.icone = () => {
    const t = tpl(iconeAvant()), col = GENS.moi[2], g = t.content.querySelector('.f-embls'), c = t.content.querySelector('.icoc');
    if (g) g.style.setProperty('--c', col);
    if (c) c.innerHTML = COUL.map(([n, x]) => `<button data-a="g_coul:${x}" class="${x === col ? 'on' : ''}" aria-pressed="${x === col}" aria-label="${n}" style="--c:${x}"><i></i></button>`).join('');
    if (c && g) g.before(c);
    return t.innerHTML;
  };
  A.g_coul = x => { GENS.moi = [GENS.moi[0], GENS.moi[1], x]; redit(); };

  Object.assign(NOMV, { g_lire: 'Lire le Coran', d_parler: 'Parler arabe (essai)' });
  Object.assign(NOMF, { g_page: 'Lecture', f_recits: 'Récitateurs', recit: 'Récitateurs' });

  /* ---------- démonstrations (les anciennes pointent vers le nouveau) ---------- */
  const pose = (...p) => { S().pile = p; };
  DEMO['g-lire'] = ['.g-play', () => { lance(67); S().c.t = 6; pose({ n: 'coran' }, { n: 'g_lire', s: 67 }); }];
  DEMO['g-sourates'] = DEMO['f-coran'] = ['.g-sourates button.ici', () => pose({ n: 'coran' })];
  DEMO['g-recit'] = ['.g-q', () => { pose({ n: 'coran' }); S().feuille = 'f_recits'; }];
  DEMO['g-parler'] = DEMO['f-parler'] = DEMO['d-parler'] = ['.d-rond', () => { pose({ n: 'jour' }, { n: 'd_parler' }); D().p = null; }];
  DEMO['g-icone'] = ['.f-embls button', () => { pose({ n: 'jour' }); S().feuille = 'icone'; }];
  DEMO['g-apres'] = DEMO['f-moment'] = ['.g-apres', () => pose({ n: 'jour' })];
});
