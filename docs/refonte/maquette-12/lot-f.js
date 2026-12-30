/* lot f (maquette 15) : semaine, heures de prière, message de prière, réglages rangés, icônes, Coran, histoires, famille. Tout est simulé. */
(window.NEUFS_LOTS = window.NEUFS_LOTS || []).push(
  { v: 15, k: 'f-jour', nom: 'Ta lumière du jour', i: 'Sun', im: 'dunes', d: 'Finis ta journée : la lumière d’aujourd’hui s’allume.' },
  { v: 15, k: 'f-heures', nom: 'Toutes les prières', i: 'Mosquee', im: 'village', d: 'Touche la carte de la prière.' },
  { v: 15, k: 'f-notif', nom: 'Le message de prière', i: 'Bell', im: 'lac', d: 'Avant, pile ou après, avec un son doux.' },
  { v: 15, k: 'f-moment', nom: 'Au bon moment', i: 'Star', im: 'lac-rose', d: 'Ce que tu apprends revient quand tu le vis.' },
  { v: 15, k: 'f-parler', nom: 'On te souffle en arabe', i: 'Mic', im: 'the', d: 'Commence : tu n’as qu’à répéter.' },
  { v: 15, k: 'f-coran', nom: 'Ta sourate d’un coup d’œil', i: 'OpenBook', im: 'dunes-nuit', d: 'Les petites de la fin d’abord, et tes récitateurs.' },
  { v: 15, k: 'f-repete', nom: 'Répéter chacun son tour', i: 'Repeat', im: 'pierres', d: '3 ou 11 fois, en parties si c’est long.' },
  { v: 15, k: 'f-paires', nom: 'Invocations par deux', i: 'Dua', im: 'lac', d: 'Dormir et réveil, entrer et sortir.' },
  { v: 15, k: 'f-ordre', nom: 'Tout l’ordre, d’un regard', i: 'Path', im: 'eau', d: 'Touche la partie que tu cherches.' },
  { v: 15, k: 'f-hist', nom: 'Histoires et vies', i: 'OpenBook', im: 'lampe', d: 'Jusqu’à une heure, pour toi.' },
  { v: 15, k: 'f-attend', nom: 'Écouter en attendant', i: 'Casque', im: 'maison', d: 'En famille : touche le casque, rien ne saute.' },
  { v: 15, k: 'f-reglages', nom: 'Réglages rangés', i: 'Grid', im: 'mer', d: 'Quatre familles, rien d’autre.' },
  { v: 15, k: 'f-icone', nom: 'Une icône à toi', i: 'Palmier', im: 'route', d: 'Douze tableaux, ta couleur autour.' },
);
(window.LOTS = window.LOTS || []).push(api => {
  const { E, F, A, DEMO, NOMF, NOMV, GENS, PLUS, PRIERES, prochaine, hm, SENTIERS, sen, fawzan, ic, esc, lie, img, tete, bt, retour, moi, gris, min } = api;
  const S = () => api.S, redit = () => api.dessine(), feuille = f => { S().feuille = f; api.dessine(); };
  const elle = () => S().sexe === 'f';
  const venir = 'Texte avec sa source, à venir';

  /* ---------- B1. la semaine : une lumière par journée réussie, aujourd'hui sans doute ---------- */
  const jourAvant = E.jour;
  E.jour = v => { const r = jourAvant(v); let c = r.corps;
    const ici = c.match(/<span class="ici [^"]*">/)?.[0] || '', ok = / ok/.test(ici);
    c = c.replace(/(<span class="ici [^"]*"><i>(?:(?!<\/i>)[\s\S])*<\/i>)[A-Z]/, '$1<em>Auj.</em>');
    if (ok) c = c.replace(/(<span class="ici [^"]*"><i>)(?:(?!<\/i>)[\s\S])*<\/i>/, `$1${ic('Check')}</i>`);
    c = c.replace('</header>', `</header><button class="f-lum ${ok ? 'ok' : ''}" data-a="feuille:f_semaine"><i></i><span>${ok ? 'Allumée : journée réussie' : lie('Finis aujourd’hui pour l’allumer')}</span></button>`);
    /* le savant, sur le bouton de lecture : on sait qui parle avant de toucher */
    const s = sen(S().mon), p = s.pas[Math.min(S().faits[s.id] || 0, s.pas.length - 1)], qui = p[1].replace(/^Cheikh /, '');
    if (c.includes('class="petitj"')) {
      c = c.replace(/(<small>Étape [^<]*)<\/small>/, `$1 · ${esc(qui)}</small>`);
      if (fawzan(p[1])) c = c.replace(/(<button class="geant)(" data-a="reprendre"[\s\S]*?)(<span>)/, `$1 f-avec$2<i class="f-sav" ${img('fawzan')}></i>$3`);
    }
    c = c.replace('data-a="d_guide" aria-label="', 'data-a="feuille:f_heures" aria-label="').replace('Ouvrir le guide de la prière', 'Voir toutes les heures');
    /* ce qu'on voulait appliquer : écrit, et on peut l'entendre */
    const pr = S().pratique;
    if (pr && !pr.fait) c = c.replace(/(<div class="prat">[\s\S]*?<span>)<b>Tu voulais l’appliquer<\/b><small>[\s\S]*?<\/small><\/span>/, `$1<b>${lie(pr.p || 'Appliquer ta vidéo')}</b><small>Ce que tu voulais</small></span>${bt(`dire:Tu voulais : ${esc(pr.p || 'appliquer ta vidéo')}. Ta voix, ${pr.d}. Maquette, sans son`, 'Sound', 'Écouter ce que tu voulais faire', 'f-ecoute')}`);
    r.corps = c; return r; };
  F.f_semaine = () => `<h2>Tes lumières</h2><div class="f-leg"><span><i class="on"></i>Journée réussie</span><span><i class="auj"></i>Aujourd’hui</span><span><i></i>Pas encore</span></div><p>${lie('Ta leçon et tes cartes allument la lumière du jour.')}</p>`;

  /* ---------- B1. les autres heures, à un toucher ---------- */
  const NT = () => S().nt ||= { q: 'avant', m: 10, son: 0, moment: true };
  const quand = () => NT().q === 'pile' ? 'À l’heure' : `${NT().m} min ${NT().q}`;
  F.f_heures = () => { const k = prochaine().k; return `<h2>Les prières <em class="c-ex">Exemple</em></h2><ul class="f-heures">${PRIERES.map((x, i) => `<li class="${i === k ? 'ici' : ''}"><b>${x[0]}</b><span>${hm(x[1])}</span></li>`).join('')}</ul>
    <p class="f-source">${ic('Mosquee')}<span>L’heure vient du calendrier de la mosquée, sinon du pays, sinon calculée.</span></p>
    <button class="ligne" data-a="feuille:f_notif">${ic('Bell')}<span><b>Me prévenir</b><small>${S().opt.priere ? quand() : 'Coupé'}</small></span>${ic('Right')}</button><button class="pale" data-a="d_guide">${ic('Path')}Apprendre à prier</button>`; };

  /* ---------- B2. le message de prière ---------- */
  const SONS = [['Goutte', 'Goutte'], ['Vague', 'Brise'], ['Leaf', 'Bois']];
  F.f_notif = () => { const n = NT(), on = S().opt.priere, t = n.q === 'pile' ? 'Dhuhr, c’est l’heure' : n.q === 'avant' ? `Dhuhr dans ${n.m} min` : `Dhuhr, depuis ${n.m} min`;
    return `<h2>Message de prière</h2>
    <div class="f-notif ${on ? '' : 'off'}"><i>${ic('Mosquee')}</i><span><small>Durus · maintenant</small><b>${t}</b>${n.moment ? '<small>Écoute le mot <span class="ar" lang="ar">باب</span> · Exemple</small>' : ''}</span></div>
    <button class="ligne inter" data-a="opt:priere" role="switch" aria-checked="${on}">${ic('Bell')}<span><b>Me prévenir</b><small>Marche sans Internet, appli fermée</small></span><u class="${on ? 'on' : ''}"></u></button>
    ${on ? `<div class="f-seg" role="group" aria-label="Quand">${[['avant', 'Avant'], ['pile', 'À l’heure'], ['après', 'Après']].map(x => `<button data-a="f_nq:${x[0]}" class="${n.q === x[0] ? 'on' : ''}" aria-pressed="${n.q === x[0]}">${x[1]}</button>`).join('')}</div>
    ${n.q === 'pile' ? '' : `<div class="f-seg" role="group" aria-label="Combien de minutes">${[5, 10, 20, 30].map(m => `<button data-a="f_nm:${m}" class="${n.m === m ? 'on' : ''}" aria-pressed="${n.m === m}">${m} min</button>`).join('')}</div>`}
    <div class="f-seg f-sons" role="group" aria-label="Son doux">${SONS.map((x, i) => `<button data-a="f_ns:${i}" class="${n.son === i ? 'on' : ''}" aria-pressed="${n.son === i}">${ic(x[0])}${x[1]}</button>`).join('')}</div>
    <button class="ligne inter" data-a="f_nmoment" role="switch" aria-checked="${n.moment}">${ic('Star')}<span><b>Au bon moment</b><small>Avec ce que tu apprends</small></span><u class="${n.moment ? 'on' : ''}"></u></button>
    <button class="discret" data-a="f_moment">Voir des exemples</button>` : ''}`; };
  A.f_nq = q => { NT().q = q; redit(); };
  A.f_nm = m => { NT().m = +m; redit(); };
  A.f_ns = i => { NT().son = +i; redit(); api.dire(`Son « ${SONS[+i][1]} ». Maquette, sans son`); };
  A.f_nmoment = () => { NT().moment = !NT().moment; redit(); };

  /* ---------- B10. au bon moment : un seul message, au moment où on vit la chose. Aucun écran de plus dans l'appli ---------- */
  const MOMENTS = [['Mosquee', '12:45', 'Avant Dhuhr', 'Le mot appris hier : écoute-le dans ta prière.'], ['d_bol', '13:10', 'À table', 'Ton invocation d’avant le repas.'], ['Gens', '20:30', 'Ce soir', 'Tu voulais le dire à ta famille.'], ['Clock', '22:15', 'Avant de dormir', 'Ton verset du jour, une seule fois.']];
  A.f_moment = () => { S().feuille = null; api.aller({ n: 'f_moment' }); };
  E.f_moment = () => ({ scene: 'lac-rose', type: 'plein', seul: 1, cl: 'f', corps: `${tete('Au bon moment', retour)}<div class="f-moments">${MOMENTS.map(x => `<div class="f-notif"><i>${ic(x[0])}</i><span><small>${x[1]} · ${x[2]}</small><b>${x[3]}</b></span></div>`).join('')}<p>${lie('Deux par jour au plus, jamais la nuit.')}</p><small>Exemples. Sur ton téléphone, sans Internet.</small></div>` });

  /* ---------- B3. les réglages en quatre familles ---------- */
  const CATS = [['moi', 'Gens', 'Moi', ['testarabe', 'feuille:phrases']], ['confort', 'Eye', 'Confort', ['opt:gros', 'opt:voix', 'opt:savant']], ['tel', 'Cadenas', 'Compte et téléphone', ['cpt:ouvre', 'emporter', 'maj:propose']], ['aide', 'Chat', 'Aide et avis', ['feuille:avis', 'feuille:signaler']]];
  const profilAvant = F.profil;
  F.profil = a => {
    const t = document.createElement('template'); t.innerHTML = profilAvant();
    const tete1 = t.content.querySelector('.qui1'), lignes = [...t.content.children].filter(e => e !== tete1 && e.dataset.a !== 'opt:priere');
    const de = e => CATS.find(c => c[3].includes(e.dataset.a))?.[0] || 'aide';
    if (a) { const c = CATS.find(x => x[0] === a); return `<div class="f-th">${bt('feuille:profil', 'Back', 'Retour aux familles')}<h2>${c[2]}</h2></div>${lignes.filter(e => de(e) === a).map(e => e.outerHTML).join('')}`; }
    return `${tete1.outerHTML}<div class="f-cats">${CATS.map(c => `<button data-a="feuille:profil/${c[0]}">${ic(c[1])}<b>${lie(c[2])}</b></button>`).join('')}</div><button class="ligne" data-a="feuille:f_notif">${ic('Bell')}<span><b>Message de prière</b><small>${S().opt.priere ? quand() : 'Coupé'}</small></span>${ic('Right')}</button>`;
  };

  /* ---------- B3. des icônes qui sont de petits tableaux (aucun être vivant) ---------- */
  const rond = (fond, d) => `<g class="embl" stroke="none"><circle cx="12" cy="12" r="12" fill="${fond}"/>${d}</g>`;
  const p = (c, d) => `<path fill="${c}" d="${d}"/>`, c = (col, x, y, r) => `<circle cx="${x}" cy="${y}" r="${r}" fill="${col}"/>`;
  const lune = (x, y, k = 1, col = '#f6d68a') => `<path fill="${col}" transform="translate(${x} ${y}) scale(${k})" d="M2.6-4.2A5 5 0 1 0 5 2.600 4.200 4.200 0 0 1 2.6-4.2z"/>`;
  const bas = (col, y) => { const w = Math.sqrt(144 - (y - 12) ** 2).toFixed(2); return p(col, `M${12 - w} ${y}H${+w + 12}A12 12 0 0 1 ${12 - w} ${y}z`); };
  const etoiles = [[5, 8], [8, 4.5], [18, 6], [20, 11]].map(x => c('#fff', x[0], x[1], .45)).join('');
  const EMB = [['Croissant', rond('#141f45', etoiles + lune(11, 11, 1.2))],
    ['Dunes', rond('#3a2350', lune(16, 7, .6) + p('#c9874a', 'M.3 14.500C5 10.500 9 11 13 14.500s7 2 10.700 0A12 12 0 0 1 .3 14.500z') + p('#e9b265', 'M1.3 17.500c4-2.500 8-2 11 .5 3.500 2.500 7 1 9.700-1.500A12 12 0 0 1 1.3 17.500z'))],
    ['Sommet', rond('#1d4a63', etoiles + p('#7fb2c4', 'M2.200 18.500L9.500 8l4 5.500 2.500-3 5.800 8z') + p('#fff', 'M9.500 8l2.3 3.200-1.400-.5-1 1-1-1-1.3.6z') + bas('#10303f', 18.500))],
    ['Voilier', rond('#e58a5c', c('#ffe0a3', 12, 12, 5.500) + p('#fff', 'M12.500 4.500L18 14h-5.5zM11.200 7L7 14h4.2z') + p('#5a2f23', 'M5.500 15h13l-2 2.500h-9z') + bas('#1f5a78', 17.200))],
    ['Palmier', rond('#f0a95c', c('#ffe7b0', 16, 9, 3.500) + '<path fill="none" stroke="#4a2a14" stroke-width="1.500" stroke-linecap="round" d="M9 19.500c1-4 1-8 0-10.500"/><path fill="none" stroke="#1f6b4a" stroke-width="1.800" stroke-linecap="round" d="M9 9C6.500 6.500 4.500 7 3.500 9.500M9 9c2.500-2.500 5-2 6.5.5M9 9C8 6 8.500 4.500 10.500 3.500M9 9c-2 .5-3.500 2-3.500 4M9 9c2 .5 3.500 2 3.500 4"/>' + bas('#8a4b24', 19))],
    ['Lanterne', rond('#2a1b4a', etoiles + c('#f6c56b33', 12, 13, 8) + p('#e0a945', 'M11.300 3h1.400v2.500h-1.400zM8.500 9l1.500-3.500h4L15.500 9zM8 17h8l-1.500 3h-5z') + p('#ffd77e', 'M8 9h8l1 4-1 4H8l-1-4z') + p('#fff6d8', 'M12 10.500c2 2.500 2 4.500 0 5-2-.5-2-2.500 0-5z'))],
    ['Étoile', rond('#0f5a57', p('#f6d68a', 'M5.8 5.800h12.400v12.400H5.800z') + p('#f6d68a', 'M12 3.200L20.800 12 12 20.800 3.200 12z') + c('#0f5a57', 12, 12, 4.500) + c('#fff2cf', 12, 12, 2.200))],
    ['Vague', rond('#0e3a63', lune(16, 6.500, .65, '#fff') + p('#2f8fb8', 'M0 12.500c3-4 7-5 10-2.500 2.500 2 1 5-1.5 4 2.500 3 8 2.500 15.500-1.500A12 12 0 0 1 0 12.500z') + p('#7fd0dd', 'M1 16c4 1.500 6-1 10 0s7 2.500 12 0A12 12 0 0 1 1 16z'))],
    ['Livre', rond('#5b2b3f', c('#f6d68a40', 12, 10, 8) + p('#fff6e0', 'M3.500 9c3-1.500 6-1.500 8.500.5 2.500-2 5.500-2 8.500-.5v8c-3-1.200-6-1-8.500 1-2.500-2-5.500-2.200-8.500-1z') + p('#c99a52', 'M11.600 9.500h.8V18h-.8z') + p('#f6d68a', 'M12 2.500l.9 2.600 2.6.9-2.6.9-.9 2.600-.9-2.600L8.500 6l2.600-.9z'))],
    ['Coupole', rond('#24466e', etoiles + p('#f1e2c2', 'M7 19v-6c-.8-3 2.500-4.500 5-7 2.500 2.500 5.800 4 5 7v6zM3.500 19V8l1.200-2L6 8v11zM18 19V8l1.3-2 1.2 2v11z') + p('#24466e', 'M10.500 19v-2.500a1.500 1.500 0 0 1 3 0V19z') + bas('#142c47', 19))],
    ['Pluie', rond('#33506b', p('#dbe7f2', 'M7.500 13a3.300 3.300 0 0 1-.3-6.600 4.800 4.800 0 0 1 9.200 1A2.900 2.900 0 0 1 16.500 13z') + '<path fill="none" stroke="#8fd3ff" stroke-width="1.500" stroke-linecap="round" d="M8 15.500l-1 3M12.500 15.500l-1 3M17 15.500l-1 3"/>')],
    ['Aurore', rond('#0b1c33', etoiles + p('#3fd09a99', 'M1 12C6 5 10 13 15 7c3-3 6-2 8 1v3c-3-3-5-3-8 0-5 5-9-2-14 4z') + p('#8a7ae0aa', 'M1.500 15C7 9 11 16 16 11c2.500-2 5-2 7 0v3c-3-2-5-1.500-7 .5-5 4.500-9-1-14 3z') + bas('#051020', 18))]];
  EMB.forEach((x, i) => { PLUS['f_e' + i] = x[1]; });
  const COUL = ['#3f8a55', '#2f7d77', '#2d74a6', '#5b5fa8', '#7a5aa0', '#a3506f', '#b26a2e', '#8a7434'];
  F.icone = () => { const [, i, col] = GENS.moi; return `<div class="icoh">${moi('moi', 'tgd')}<h2>Ton icône</h2></div><div class="f-embls" role="group" aria-label="Icône">${EMB.map((x, k) => `<button data-a="monico:${k}" class="${'f_e' + k === i ? 'on' : ''}" aria-pressed="${'f_e' + k === i}" aria-label="${x[0]}">${ic('f_e' + k)}</button>`).join('')}</div><div class="icoc" role="group" aria-label="Couleur">${COUL.map((x, k) => `<button data-a="macoul:${k}" class="${x === col ? 'on' : ''}" aria-pressed="${x === col}" aria-label="Couleur ${k + 1}" style="--c:${x}"><i></i></button>`).join('')}</div><button class="plein" data-a="feuille:">${ic('Check')}C’est moi</button>`; };
  A.monico = k => { GENS.moi = [GENS.moi[0], 'f_e' + k, GENS.moi[2]]; redit(); };

  /* ---------- B5. le Coran : sa sourate d'un coup d'œil, trois récitateurs, une courte vidéo qui motive ---------- */
  const R = () => S().recfav ||= [0, 1, 2];
  const court = r => r.split(' ').slice(-1)[0].replace(/^A[a-z]+-/, '');
  const coranAvant = E.coran;
  E.coran = v => { const r = coranAvant(v); const t = document.createElement('template'); t.innerHTML = r.corps;
    const recits = t.content.querySelector('.recits');
    const l = R().includes(S().c.qui) ? R() : [...R().slice(0, 2), S().c.qui];
    recits.innerHTML = [...recits.children].filter((_, k) => l.includes(k)).map(e => e.outerHTML).join('') + `<button data-a="feuille:f_recits" aria-label="Choisir tes récitateurs"><i class="f-plus">${ic('Ajout')}</i><small>Tous</small></button>`;
    const grille = t.content.querySelector('.grille'), sec = grille.parentNode, petites = [1, ...Array.from({ length: 37 }, (_, i) => 114 - i)];
    const puce = n => `<button data-a="sourate:${n}" class="${n === S().c.n ? 'ici' : S().vus.has(n) ? 'vu' : ''}" aria-label="${n}, ${esc(SOURATES[n - 1][1])}">${S().vus.has(n) ? `<em>${ic('Check')}</em>` : ''}<b>${esc(SOURATES[n - 1][1])}</b></button>`;
    const tout = S().ftout;
    sec.innerHTML = `<h2>Sourates</h2><div class="f-motive"><button class="d-motive" data-a="d_motive:coran">${ic('PlayFilled')}<span><b>Te donner envie</b><small>Courte vidéo, facultative</small></span></button></div>
      ${tout ? sec.querySelector('.sauts').outerHTML + grille.outerHTML : `<div class="f-sourates">${petites.map(puce).join('')}</div>`}<button class="pale" data-a="f_tout">${ic(tout ? 'Back' : 'Grid')}${tout ? 'Les petites d’abord' : 'Les 114'}</button>`;
    r.corps = t.innerHTML; return r; };
  A.f_tout = () => { S().ftout = !S().ftout; redit(); };
  F.f_recits = () => `<h2>Tes 3 récitateurs</h2><div class="f-rec">${RECITATEURS.map((n, k) => `<div><button data-a="recit:${k}">${ic(k === S().c.qui ? 'Check' : 'PlayFilled')}<span>${esc(n)}</span></button><button class="f-coeur ${R().includes(k) ? 'on' : ''}" data-a="f_fav:${k}" aria-pressed="${R().includes(k)}" aria-label="Favori, ${esc(n)}">${ic('Heart')}</button></div>`).join('')}</div><small>Leur pays : à venir, avec la source.</small>`;
  A.f_fav = k => { const l = R(), i = l.indexOf(+k); if (i >= 0) l.splice(i, 1); else if (l.length < 3) l.push(+k); else return api.dire('Trois au plus. Retire un cœur d’abord'); redit(); };
  /* au début d'un sentier, la même courte vidéo, sans rien forcer */
  const sentierAvant = E.sentier;
  E.sentier = v => { const r = sentierAvant(v); if (!(S().faits[S().mon] > 0) && r.pied) r.pied = `<button class="f-envie" data-a="d_motive:sentier">${ic('PlayFilled')}<span>Te donner envie</span></button>` + r.pied; return r; };

  /* ---------- B8. histoires et vies, à part : surtout pour la Pause ---------- */
  const HIST = () => {
    const f = ['La vie d’une femme pieuse', 'maison', 'f', 52], h = ['La vie d’un compagnon', 'route', 'h', 48];
    const tous = [['La vie du Prophète\u00a0ﷺ, la\u00a0suite', 'dunes', '', 58], ['Une histoire courte', 'lampe', '', 9], ['L’enfance d’un savant', 'livres', '', 24], ['Une anecdote sur la prière', 'village', '', 4]];
    return [elle() ? f : h, tous[0], elle() ? ['Une autre femme pieuse', 'lac-rose', 'f', 31] : ['Un autre compagnon', 'monts', 'h', 33], ...tous.slice(1), elle() ? h : f];
  };
  const DUR = [['Tout', 0, 999], ['10 min', 0, 10], ['30 min', 10, 35], ['1 h', 35, 999]];
  const lh = () => HIST().filter(x => { const d = DUR[S().fdur || 0]; return x[3] > d[1] && x[3] <= d[2]; });
  A.f_hist = () => { api.pauseFilm(); api.aller({ n: 'f_hist' }); };
  A.f_dur = k => { S().fdur = +k; api.dessine(); };
  A.f_lis = k => { const x = lh()[+k]; api.ouvreFilm({ t0: x[0], qui: 'Savant à venir', d: x[3] * 60, im: x[1] }); };
  E.f_hist = () => ({ scene: 'lampe', type: 'rien', seul: 1, cl: 'f', corps: `${tete('Histoires', retour)}<div class="f-liste"><div class="f-seg" role="group" aria-label="Durée">${DUR.map((d, k) => `<button data-a="f_dur:${k}" class="${(S().fdur || 0) === k ? 'on' : ''}" aria-pressed="${(S().fdur || 0) === k}">${d[0]}</button>`).join('')}</div>
    ${lh().map((x, k) => `<button class="f-hist ${k ? '' : 'une'}" data-a="f_lis:${k}" ${img(x[1])}><span><small>${k ? '' : 'Pour toi · '}${x[3] >= 45 ? 'Environ 1 h' : x[3] + ' min'}</small><b>${lie(x[0])}</b></span>${ic('PlayFilled')}</button>`).join('')}<small class="f-note">${venir}</small></div>` });
  const exploreAvant = E.explorer;
  E.explorer = v => { const r = exploreAvant(v); r.corps = r.corps.replace(/(<div class="c-entrees">[\s\S]*?)(<\/div>)/, `$1<button data-a="f_hist" ${img('lampe')}>${ic('OpenBook')}<b>Histoires</b><small>Jusqu’à 1 h</small></button>$2`); return r; };
  /* la recherche réécrit ce bloc au fil de la frappe : on y remet les histoires */
  let branche = null;
  const exp2 = E.explorer;
  E.explorer = v => { const b = api.boite; if (b && branche !== b) { branche = b; b.addEventListener('input', e => { const z = e.target.id === 'q' && api.q$('.c-entrees'); if (z && !z.querySelector('[data-a="f_hist"]')) z.insertAdjacentHTML('beforeend', `<button data-a="f_hist" ${img('lampe')}>${ic('OpenBook')}<b>Histoires</b><small>Jusqu’à 1 h</small></button>`); }); } return exp2(v); };
  const pauseAvant = E.pause;
  E.pause = v => { const r = pauseAvant(v); r.corps = r.corps.replace(/<\/div><\/div>\s*$/, `</div><button class="f-unehist" data-a="f_hist">${ic('OpenBook')}<span><b>Une histoire</b><small>Jusqu’à 1 h</small></span>${ic('Right')}</button></div>`); return r; };

  /* ---------- B9. en famille : écouter un peu en attendant la réponse, sans fenêtre ---------- */
  const convAvant = E.conv;
  E.conv = v => { const r = convAvant(v); if (!S().son) r.barre = r.barre.replace('</header>', `${bt('f_attend', 'Casque', 'Écouter un peu en attendant', 'f-casque')}</header>`); return r; };
  A.f_attend = () => { S().c.joue = false; S().son = 'film'; S().l = { joue: true, t: 0, t0: 'Une histoire courte', qui: 'Savant à venir', d: 240, im: 'lampe' }; redit(); api.dire('Ça joue en bas, tu peux écrire'); };

  Object.assign(NOMV, { f_moment: 'Au bon moment', f_hist: 'Histoires' });
  Object.assign(NOMF, { f_semaine: 'Tes lumières', f_heures: 'Les prières', f_notif: 'Message de prière', f_recits: 'Tes récitateurs' });

  /* ---------- démonstrations ---------- */
  const pose = (...x) => { S().pile = x; }, jour = () => pose({ n: 'jour' });
  DEMO['f-jour'] = ['.f-lum', jour];
  DEMO['f-heures'] = ['.f-heures li.ici', () => { jour(); S().feuille = 'f_heures'; }];
  DEMO['f-notif'] = ['.f-seg button.on', () => { jour(); S().feuille = 'f_notif'; }];
  DEMO['f-moment'] = ['', () => pose({ n: 'jour' }, { n: 'f_moment' })];
  DEMO['f-parler'] = ['.d-souffle button', () => { pose({ n: 'jour' }, { n: 'd_parler' }); A.d_commence(); }];
  DEMO['f-coran'] = ['.f-sourates button.ici', () => pose({ n: 'coran' })];
  DEMO['f-repete'] = ['.d-cmd button', () => { pose({ n: 'jour' }, { n: 'd_hifz' }); A.d_apprend(); }];
  DEMO['f-paires'] = ['.d-paire button', () => pose({ n: 'jour' }, { n: 'd_invoc' })];
  DEMO['f-ordre'] = ['.d-ordre button', () => pose({ n: 'jour' }, { n: 'd_guide' }, { n: 'd_ordre', g: 'ablutions' })];
  DEMO['f-hist'] = ['.f-hist', () => pose({ n: 'explorer' }, { n: 'f_hist' })];
  DEMO['f-attend'] = ['.f-casque', () => { pose({ n: 'famille' }, { n: 'conv', id: 'famille' }); S().chatVu = true; }];
  DEMO['f-reglages'] = ['.f-cats button', () => { jour(); S().feuille = 'profil'; }];
  DEMO['f-icone'] = ['.f-embls button', () => { jour(); S().feuille = 'icone'; }];
});
