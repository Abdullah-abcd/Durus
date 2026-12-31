/* Lot H (maquette 22) : « ton voyage du jour ». Un seul chemin rassemble la journée : la leçon, ses mots, une chose racontée ; au bout, le village de la famille.
   Chaque pas fait avance vraiment (voyage.js). Partout, un seul bouton doré, à la même place : ce qu'il faut faire maintenant. */
(window.LOTS = window.LOTS || []).push(api => {
  const { E, F, A, TICK, ic, esc, img, nb, moi, anneau, min, sen, bt, GENS, CARTES, fawzan } = api, V = window.Voyage, S = () => api.S;
  const tpl = h => { const t = document.createElement('template'); t.innerHTML = h; return t; };
  const DE_BASE = CARTES.length; let essai = null;
  /* les mots touchés pendant la leçon deviennent de vraies cartes ; un nouvel essai repart des cartes de départ */
  const range = () => { if (essai !== S()) { essai = S(); CARTES.length = DE_BASE; } [...(S().pris || [])].filter(([ar]) => !CARTES.some(c => c.ar === ar)).forEach(([ar, fr]) => CARTES.push({ t: 'mot', touche: 1, ar, fr, ph: `<span class="neuf">${ar}</span>`, d: esc(fr), son: ar, n: 'Touché pendant ta leçon', im: 'livres' })); };
  const resteC = () => S().petit ? S().petit.carte ? 0 : 1 : CARTES.length - S().sus.size;
  const motsFaits = () => resteC() <= 0;
  /* où il en est : 0 la leçon, 1 ses mots, 2 raconter, 3 arrivé */
  const pas = () => !S().leconJour ? 0 : !motsFaits() ? 1 : !S().partage ? 2 : 3;
  const JOURS = ['Lundi', 'Mardi', 'Mercredi', 'Jeudi', 'Vendredi', 'Samedi', 'Dimanche'], auj = () => S().jour ?? (new Date().getDay() + 6) % 7;
  const lecon = () => { const s = sen(S().mon), i = Math.min(S().faits[s.id] || 0, s.pas.length - 1); return { s, i, p: s.pas[i], av: S().avance[s.id + ':' + i] || 0 }; };
  const enRoute = () => S().son === 'film' && S().l;

  /* ---------- l'écran : le même chemin, vu d'où il en est ---------- */
  const jourAvant = E.jour; let autres = '';
  const ARRETS = [['PlayFilled', 'Ta leçon', 'reprendre'], ['Words', 'Tes mots', 'cartes'], ['Mic', 'Raconte', 'parler:raconte']];
  const FINI = ['Leçon finie', 'Tu les connais', 'C’est dit'];
  E.jour = v => {
    range(); const s = S(), k = pas(), L = lecon(), n = resteC(), brut = tpl(jourAvant(v).corps).content;
    const pr = brut.querySelector('.priere')?.outerHTML || '', j = auj(), jeune = j === 0 || j === 3;
    autres = [...brut.querySelectorAll('.semaine,.annonces,.prat,.d-comp')].map(x => x.outerHTML).join('');
    const maj = brut.querySelector('.prat.maj')?.outerHTML || '', rappel = brut.querySelector('.prat:not(.maj),.d-comp');
    if (s.cam === undefined) s.cam = k; const marche = s.cam < k, va = enRoute() && s.l.s === L.s.id;
    const mots = [...CARTES.keys()].filter(i => CARTES[i].t === 'mot' && !s.sus.has(i)).sort((a, b) => (CARTES[b].touche || 0) - (CARTES[a].touche || 0)).slice(0, n > 1 ? 3 : 0).map(i => CARTES[i].ar);
    const rond = i => i === 0 ? `${anneau(L.av)}${fawzan(L.p[1]) ? `<i class="vsa" ${img('fawzan')}></i>` : `<i class="vsa" ${img(L.p[3] || 'livres')}></i>`}<em>${ic(va && s.l.joue ? 'PauseFilled' : 'PlayFilled')}</em>` : ic(ARRETS[i][0]);
    const arrets = ARRETS.map((a, i) => `<button class="arret a${i}" data-i="${i}" data-a="${i === k && !(i === 0 && va) ? a[2] : i === k ? 'film:joue' : `voyplus:${i}`}" aria-label="${a[1]}${i < k ? ', fait' : i > k ? ', après' : ''}"><span class="rond"><span class="r1">${rond(i)}</span><span class="r2">${ic('Check')}</span></span><b>${a[1]}</b></button>`).join('');
    const maisons = ['moi', 'pere', 'mere', 'frere'].map((g, i) => `<button class="toit" data-m="${i}" data-a="${i ? 'va:conv:' + g : 'feuille:profil'}" aria-label="La maison de ${i ? GENS[g][0] : 'toi'}">${moi(g, 'mini1')}<b>${GENS[g][0]}</b></button>`).join('');
    const texte = [
      `<small>${esc(L.p[1].replace(/^Cheikh /, ''))} · étape ${L.i + 1} sur ${L.s.pas.length}</small><h1>${nb(L.p[0])}</h1>`,
      `<small>${n > 1 ? n + ' cartes · 2 min' : 'Une seule carte'}</small><h1>Tes mots de la leçon</h1>${mots.length ? `<p class="vmots" lang="ar" dir="rtl">${mots.map(x => `<span class="ar">${x}</span>`).join('')}</p>` : ''}`,
      `<small>10 secondes, avec ta voix</small><h1>Raconte une chose apprise</h1>`,
      `<h1>C’est fini pour aujourd’hui</h1><p>${s.opt.lumiere ? 'Ta fenêtre est allumée. Ta famille la voit.' : 'Ta fenêtre est allumée.'}</p>`][k];
    const or = (a, i, t) => `<button class="plein dore" data-a="${a}">${ic(i)}${t}</button>`, bas = (a, i, t) => `<button class="discret" data-a="${a}">${i ? ic(i) : ''}${t}</button>`;
    const pied = [
      va ? or('va:lecteur', s.l.joue ? 'Sound' : 'PlayFilled', 'Retourner à ta leçon') : or('reprendre', 'PlayFilled', `${L.av ? 'Reprendre' : 'Commencer'} · ${min(L.p[2] * (1 - L.av))}`) + bas('troismin', 'Clock', 'Que 3 minutes ?'),
      or('cartes', 'Words', n > 1 ? 'Voir mes mots' : 'Voir ma carte') + bas('voyplus:1', '', ''),
      or('parler:raconte', 'Mic', 'Parler') + bas('jtard', '', 'Pas ce soir'),
      `<div class="vencore"><small>Encore, si tu veux</small><div>${[['reprendre', 'PlayFilled', L.i ? 'La suite' : 'Leçon'], ['d_parler', 'Mic', 'Parler arabe'], ['onglet:coran', 'OpenBook', 'Coran']].map(x => `<button data-a="${x[0]}"><i>${ic(x[1])}</i><b>${x[2]}</b></button>`).join('')}</div></div>`][k].replace(/<button class="discret" data-a="voyplus:1"><\/button>/, '');
    return { type: 'rien', scene: 'dunes', cl: `voyon accueil k${k} ${va ? 'enroute' : ''} ${marche ? 'marche' : ''}`, corps: `<div class="voyage"><header class="tete">${api.toi?.() || `<button class="moib" data-a="feuille:profil" aria-label="Toi, à ma façon">${moi('moi')}</button>`}<button class="vjour" data-a="feuille:f_semaine" aria-label="${JOURS[j]}, ta semaine">${ic(jeune ? 'Jeune' : j === 4 ? 'Mosquee' : 'Sun')}<span>${JOURS[j]}${jeune ? '<small>jeûne</small>' : ''}</span>${rappel ? '<u></u>' : ''}</button><span class="vpr">${pr}</span></header>
      <div class="arrets">${maisons}${arrets}</div><p class="vfait" role="status">${marche ? ic('Check') + FINI[k - 1] : ''}</p><div class="voyt">${texte}</div></div>`,
      pied: maj + pied, apres: z => place(z, k, marche) };
  };
  /* pose les arrêts et les maisons là où la caméra les voit ; appelé à chaque image pendant la marche */
  const suit = () => { const h = api.q$('.voyage,.vfam'); if (!h) return; const W = h.clientWidth, y0 = h.getBoundingClientRect().top - V.toile.getBoundingClientRect().top + (h.dataset.y ? 0 : 0), e = api.S.opt.gros ? 1.14 : 1;
    h.querySelectorAll('.arret').forEach(b => { const i = +b.dataset.i, p = V.lieu(i), s = Math.max(.42, Math.min(1.7, p.s)), o = Math.max(0, Math.min(1, 2.6 - p.s * 1.45)) * (V.cam > 2.3 && i === 2 ? Math.max(0, 1 - (V.cam - 2.3) * 2) : 1); b.style.transform = `translate(${(p.x / e).toFixed(1)}px,${((p.y - y0) / e).toFixed(1)}px)`; b.style.setProperty('--s', s.toFixed(3)); b.style.opacity = o.toFixed(2); b.inert = o < .3; b.style.visibility = o < .02 ? 'hidden' : ''; b.classList.toggle('g', p.x > W * e * .5); b.classList.toggle('pres', p.s > .8); b.classList.toggle('ok', i < V.cam - .02 || b.classList.contains('fait')); });
    const M = V.maisons(), X = M.map(m => m.x); { const mx = M.map((m, i) => i).sort((a, b) => X[a] - X[b]); const c = mx.indexOf(0); for (let j = c - 1; j >= 0; j--) X[mx[j]] = Math.min(X[mx[j]], X[mx[j + 1]] - 54 * e); } f = Math.max(0, Math.min(1, (V.cam - 2.55) * 2.4)); h.querySelectorAll('.toit').forEach((b, i) => { const m = M[+b.dataset.m]; b.style.transform = `translate(${(X[+b.dataset.m] / e).toFixed(1)}px,${((m.y - y0) / e).toFixed(1)}px)`; b.style.opacity = f.toFixed(2); b.inert = f < .5; }); };
  V.suivi = suit;
  const allume = () => { V.lumieres = [pas() === 3 && (S().cam ?? 0) >= 3, true, true, false]; V.eclat = 1; V.refait(); };
  /* la fenêtre s'éclaire doucement, sous ses yeux */
  const eclaire = () => { V.lumieres = [true, true, true, false]; const t0 = performance.now(); const f = t => { V.eclat = Math.min(1, Math.max(0, (t - t0) / 1600)); if (V.eclat < 1) requestAnimationFrame(f); }; V.eclat = 0; V.refait(); requestAnimationFrame(f); api.q$('.toit[data-m="0"]')?.classList.add('nee'); try { navigator.vibrate?.(18); } catch { /* sans vibration */ } };
  let depuis = null;
  const place = (z, k, marche) => {
    const s = S(), app = api.boite.querySelector('.app'); V.sur(app); V.montre(true); V.toile.style.transform = ''; app.classList.remove('vglisse');
    { const t = z.querySelector('.voyt'), b = V.toile.getBoundingClientRect(); V.pose((t.getBoundingClientRect().top - b.top) * V.toile.offsetHeight / (b.height || 1) - (k === 3 ? -200 : 8)); }
    const retour = depuis === 'famille' && !marche; depuis = 'jour';
    if (!marche) { allume(); if (retour && Math.abs(V.cam - s.cam) > .01) { app.classList.add('vglisse'); V.va(s.cam, false, () => app.classList.remove('vglisse'), 900); } else if (!V.marche || V.cam !== s.cam) V.va(s.cam, true); return suit(); }
    if (V.marche && place.vers === k) { app.classList.add('avance'); return suit(); }
    /* le pas est fait : on le voit, puis on marche jusqu'au suivant */
    allume(); V.va(s.cam, true); const b = z.querySelector(`.arret.a${k - 1}`); suit();
    const part = () => { if (S() !== s || s.cam >= k || api.vue().n !== 'jour') return; const app = api.boite.querySelector('.app'); app.classList.add('avance'); place.vers = k; V.va(k, false, () => { place.vers = null; if (S() !== s) return; s.cam = k; api.boite.querySelector('.app').classList.remove('marche', 'avance', 'vfaitv'); api.q$('.vfait')?.replaceChildren(); if (k === 3) eclaire(); }); };
    { const f = z.querySelector('.vfait'), q = V.lieu(k - 1); f.style.top = q.y + 16 - z.getBoundingClientRect().top + V.toile.getBoundingClientRect().top + 'px'; }
    clearTimeout(place.t); requestAnimationFrame(() => { b?.classList.add('fait', 'ok'); app.classList.add('vfaitv'); }); place.t = setTimeout(part, V.calme ? 500 : 1500);
  };
  A.voyplus = i => { const k = pas(); api.dire(+i < k ? FINI[i] : k === 0 ? 'D’abord ta leçon' : 'D’abord tes mots'); };

  /* ---------- la chaîne : une étape finie ramène sur le chemin, jamais dans un menu ---------- */
  const auChemin = v => { for (const c of Object.keys(v)) delete v[c]; v.n = 'jour'; S().pile = [v]; return E.jour(v); };
  const finiAvant = E.fini, fini3Avant = E.fini3, cartesAvant = E.cartes;
  E.fini = v => { range(); const v0 = v.i; if (v.s && !S().ensFin && S().leconJour && S().cam !== undefined && ((S().faits[v.s] || 0) < sen(v.s).pas.length || S().cam === 0)) { S().finie = [v.s, v.i]; if (S().cam > 0) setTimeout(() => api.dire(`Étape ${+v0 + 1} finie`), 80); return auChemin(v); } return finiAvant(v); };
  E.fini3 = v => { if (S().cam !== undefined) { S().finie = [v.s, v.i]; return auChemin(v); } return fini3Avant(v); };
  E.cartes = v => { if (!S().file?.length && S().leconJour && S().cam === 1) return auChemin(v); return cartesAvant(v); };
  const cartesA = A.cartes; A.cartes = (...x) => { range(); if (S().leconJour && S().cam === undefined) S().cam = pas(); return cartesA(...x); };
  const noteAvant = A.raconter;
  A.raconter = d => { if (api.vue().n !== 'jour') return noteAvant(d); const s = S(), L = lecon(), f = s.finie || [L.s.id, L.i], v = api.vue(); s.partage = true; v.s = f[0]; v.i = f[1]; const dire = v; noteAvant(d); if (dire.n === 'jour') { delete dire.s; delete dire.i; } };
  A.jtard = () => { S().partage = 'tard'; api.dessine(); };

  /* la semaine et ce qui n'a pas besoin d'être sur l'écran : à un toucher, derrière le jour */
  const semAvant = F.f_semaine;
  F.f_semaine = (...x) => `<div class="fsem">${semAvant(...x).replace('<h2>Tes lumières</h2>', '<h2>Ta semaine</h2>' + (autres.match(/<div class="semaine"[\s\S]*?<\/div>/)?.[0] || ''))}${autres.replace(/<div class="semaine"[\s\S]*?<\/div>/, '')}</div>`;

  /* ---------- un seul bouton doré par onglet, à la même place ---------- */
  const dore = (r, a, i, t) => { if (!S().son) r.pied = `<button class="plein dore" data-a="${a}">${ic(i)}${t}</button>`; return r; };
  const coranAvant = E.coran;
  E.coran = v => { const r = coranAvant(v), t = tpl(r.corps), c = t.content, h = c.querySelector('.hero'), corps = c.querySelector('.corps'); if (!h || !corps) return r;
    const lire = c.querySelector('.g-reprendre'), page = lire?.textContent.match(/page \d+/)?.[0] || ''; lire?.remove(); const d = c.querySelector('.deuxc');
    if (d) { d.className = 'troisc'; d.innerHTML = `<button data-a="g_malecture"><i>${ic('OpenBook')}</i><b>Lire</b><small>${page}</small></button><button data-a="d_hifz"><i>${ic('Heart')}</i><b>Par cœur</b><small>peu à peu</small></button><button data-a="d_invoc"><i>${ic('Dua')}</i><b>Invocations</b><small>matin et soir</small></button>`; }
    r.corps = t.innerHTML; r.cl = (r.cl || '') + ' calme22'; const nom = c.querySelector('.ccont b')?.textContent.replace(/^\d+ · /, '') || ''; return dore(r, 'sourate:' + S().c.n, 'PlayFilled', 'Écouter · ' + esc(nom)); };
  const explorerAvant = E.explorer;
  E.explorer = v => { const r = explorerAvant(v); if (S().sujet !== null) return r; const t = tpl(r.corps), e = t.content.querySelector('.c-entrees');
    if (e && !e.querySelector('[data-a="d_parler"]')) e.insertAdjacentHTML('beforeend', `<button data-a="d_parler" ${img('monts')}>${ic('Mic')}<b>Parler</b><small>En arabe</small></button>`);
    t.content.querySelector('.micg')?.classList.add('micx'); r.corps = t.innerHTML; r.cl = (r.cl || '') + ' expl22'; return S().q ? r : dore(r, 'dicter', 'Mic', 'Pose ta question'); };
  const familleAvant = E.famille;
  E.famille = v => { const r = familleAvant(v), t = tpl(r.corps), c = t.content, h = c.querySelector('.hero'), corps = c.querySelector('.corps'); if (!h || !corps) return r;
    const suite = `<button class="cbar vsem" data-a="va:ens"><span class="rp">${ic('Heart')}</span><span class="t"><b>La prochaine vidéo</b><small>Chacun propose, on choisit ensemble</small></span>${ic('Right')}</button>`, titre = c.querySelector('.ens h2')?.textContent || '';
    const maisons = ['moi', 'pere', 'mere', 'frere'].map((g, i) => `<button class="toit" data-m="${i}" data-a="${i ? 'va:conv:' + g : 'feuille:profil'}" aria-label="La maison de ${i ? GENS[g][0] : 'toi'}">${moi(g, 'mini1')}<b>${GENS[g][0]}</b></button>`).join('');
    h.className = 'vfam'; h.innerHTML = `${h.querySelector('.tete').outerHTML}${maisons}`;
    corps.insertAdjacentHTML('afterbegin', `<p class="vleg">Fenêtre allumée : leçon faite aujourd’hui</p><div class="vens"><small>La vidéo de la semaine</small><b>${nb(titre)}</b></div>`); corps.querySelector('.soirb')?.insertAdjacentHTML('beforebegin', suite);
    r.corps = t.innerHTML; r.type = 'rien'; r.cl = (r.cl || '') + ' voyon vfamv'; const a = r.apres;
    r.apres = z => { a?.(z); const app = api.boite.querySelector('.app'); V.sur(app); V.montre(true); const de = depuis; depuis = 'famille'; const s = S(); if (s.cam === undefined) s.cam = pas(); V.lumieres = [pas() === 3, true, true, false]; V.eclat = 1; V.refait();
      if (V.cam !== 3 && !V.marche) { if (de === 'jour') { app.classList.add('vglisse'); V.va(3, false, () => app.classList.remove('vglisse'), 900); } else V.va(3, true); } else if (V.marche) V.va(3, true);
      suit(); z.addEventListener('scroll', () => { V.toile.style.transform = `translateY(${-z.scrollTop}px)`; }, { passive: true }); V.toile.style.transform = `translateY(${-z.scrollTop}px)`; };
    return dore(r, 'ensemble', 'PlayFilled', 'Regarder ensemble'); };
  document.addEventListener('ecran', e => { if (!api.boite?.contains(e.target)) return; const n = api.vue().n; if (n !== 'jour' && n !== 'famille') { V.montre(false); depuis = n; } });

  /* la première leçon dit une fois comment faire pause */
  const repr = A.reprendre; A.reprendre = (...x) => { const r = repr(...x), s = S(); if (!s.astuce) { s.astuce = 1; setTimeout(() => api.vue().n === 'lecteur' && S() === s && api.dire('Touche l’écran pour faire pause'), 1400); } return r; };

  /* s'il hésite, le bouton doré respire : il montre où toucher, sans un mot */
  let calmeDepuis = Date.now(); for (const x of ['pointerdown', 'scroll', 'ecran']) document.addEventListener(x, () => { calmeDepuis = Date.now(); api.boite?.querySelectorAll('.respire').forEach(b => b.classList.remove('respire')); }, true);
  TICK.push(() => { if (Date.now() - calmeDepuis > 6000 && !S().feuille) api.q$('.pied .dore')?.classList.add('respire'); });

  /* ---------- démonstrations ---------- */
  const D = api.DEMO;
  D['calme-guide'] = ['', () => {}];
  D['voyage-lecon'] = ['', () => { const s = S(); s.cam = 0; s.finie = ['fond', 2]; s.faits.fond = 3; delete s.avance['fond:2']; s.leconJour = true; }];
  D['voyage-mots'] = ['', () => { const s = S(); range(); s.faits.fond = 3; s.finie = ['fond', 2]; s.leconJour = true; s.cam = 1; CARTES.forEach((_, i) => s.sus.add(i)); }];
  D['voyage-fin'] = ['', () => { const s = S(); range(); s.faits.fond = 3; s.leconJour = true; s.cam = 2; s.partage = true; CARTES.forEach((_, i) => s.sus.add(i)); }];
  D['famille-village'] = ['', () => { S().pile = [{ n: 'famille' }]; }];
  D['coran-calme'] = ['', () => { S().pile = [{ n: 'coran' }]; }];
});
(window.NEUFS_LOTS = window.NEUFS_LOTS || []).push(
  { v: 22, k: 'guide', demo: 'calme-guide', nom: 'Ton voyage du jour', i: 'Path', im: 'dunes', d: 'Un chemin, trois arrêts, un seul bouton doré. Au bout, ta famille.' },
  { v: 22, k: 'avance22', demo: 'voyage-lecon', nom: 'Chaque pas te fait avancer', i: 'Montee', im: 'dunes', d: 'La leçon finie, tu marches vers la suite. Jamais de menu.' },
  { v: 22, k: 'arrive22', demo: 'voyage-fin', nom: 'Ta fenêtre s’allume', i: 'Home', im: 'village', d: 'Journée finie : ta maison s’éclaire, à côté de ta famille.' },
  { v: 22, k: 'famille22', demo: 'famille-village', nom: 'Le village de ta famille', i: 'Gens', im: 'village', d: 'Fenêtre allumée : leçon faite aujourd’hui. Touche une maison.' },
  { v: 22, k: 'coran22', demo: 'coran-calme', nom: 'Un seul bouton doré', i: 'OpenBook', im: 'dunes-nuit', d: 'Dans chaque onglet, à la même place : ce qu’il faut faire.' },
  { v: 22, k: 'pascompris', demo: 'calmelecon', nom: 'Je n’ai pas compris', i: 'Repeat', im: 'mer', d: 'La flèche redit la phrase. Touche encore : en français. Encore : ta famille t’explique.' },
);
