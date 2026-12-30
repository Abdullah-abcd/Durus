/* Lot E « comprendre » : la voix, les sous-titres, savoir d'avance, l'écran nu, les paysages animés, le visuel, corriger un mot */
(window.LOTS = window.LOTS || []).push(api => {
  const { E, F, A, DEMO, TICK, NOMV, NOMF, ic, esc, img, bt, CARTES, leconFilm, BLOC, fawzan } = api;
  const S = () => api.S, q = s => api.boite?.querySelector(s), ici = () => S() ? api.vue().n : '';
  const calme = matchMedia('(prefers-reduced-motion:reduce)').matches;
  const joue = () => ici() === 'avance' ? S().av?.joue : S().l?.joue;

  /* ---------- 1. les sous-titres : des pages de deux lignes. Rien ne monte ; les mots gris s'allument quand il les dit ---------- */
  /* phrases d'exemple, sans rapport avec la religion. Un mot : [arabe, sens, fréquence (1 très courant, 3 moins, 0 petit mot, 9 rare), sens court] ; une page : [mots, traduction de toute la page] */
  const PAGES = [
    [[['ذَهَبَ', 'il est allé', 1], ['الطَّالِبُ', 'l’élève', 1], ['فِي', 'dans', 0], ['الصَّبَاحِ', 'le matin', 1], ['إِلَى', 'à', 0], ['الْمَدْرَسَةِ', 'l’école', 1], ['وَمَعَهُ', 'et avec lui', 0], ['كِتَابٌ', 'un livre', 1]], 'L’élève est allé le matin à l’école, avec un livre'],
    [[['وَدَفْتَرٌ', 'et un cahier', 2, 'cahier'], ['جَدِيدٌ', 'nouveau', 2, 'neuf'], ['ثُمَّ', 'puis', 0], ['جَلَسَ', 'il s’est assis', 2, 's’assoit'], ['مَعَ', 'avec', 0], ['أَصْدِقَائِهِ', 'ses amis', 2]], 'et un cahier neuf, puis il s’est assis avec ses amis'],
    [[['وَقَرَأَ', 'et il a lu', 1], ['الدَّرْسَ', 'la leçon', 1], ['وَكَتَبَ', 'et il a écrit', 1], ['مَا', 'ce que', 0], ['فَهِمَ', 'il a compris', 2, 'a compris'], ['مِنْهُ', 'de cela', 0]], 'et il a lu la leçon et écrit ce qu’il en a compris'],
    [[['وَبَعْدَ', 'et après', 0], ['ذٰلِكَ', 'cela', 0], ['رَجَعَ', 'il est rentré', 2, 'est rentré'], ['إِلَى', 'à', 0], ['الْبَيْتِ', 'la maison', 1], ['وَأَخْبَرَ', 'et il a raconté', 3, 'raconte'], ['أَبَاهُ', 'son père', 1], ['بِمَا', 'ce que', 0], ['تَعَلَّمَ', 'il a appris', 2, 'a appris']], 'ensuite il est rentré à la maison et a raconté à son père ce qu’il a appris'],
    [[['اِشْتَرَى', 'il a acheté', 2, 'a acheté'], ['الرَّجُلُ', 'l’homme', 1], ['خُبْزًا', 'du pain', 2, 'pain'], ['وَلَبَنًا', 'et du lait', 2, 'lait'], ['مِنَ', 'de', 0], ['السُّوقِ', 'le marché', 2, 'marché']], 'L’homme a acheté du pain et du lait au marché'],
    [[['ثُمَّ', 'puis', 0], ['حَمَلَهُمَا', 'il les a portés', 3, 'les porte'], ['إِلَى', 'à', 0], ['بَيْتِ', 'la maison', 1], ['جَارِهِ', 'son voisin', 2, 'voisin'], ['الْمَرِيضِ', 'malade', 2]], 'puis il les a portés à la maison de son voisin malade'],
    [[['وَسَأَلَهُ', 'et il lui a demandé', 2, 'demande'], ['عَنْ', 'à propos de', 0], ['حَالِهِ', 'son état', 3, 'son état'], ['وَجَلَسَ', 'et il est resté assis', 2, 'reste'], ['عِنْدَهُ', 'chez lui', 0], ['سَاعَةً', 'une heure', 1]], 'et il lui a demandé comment il allait, et il est resté une heure avec lui']]
    .map(([m, fr]) => ({ fr, m: m.map(x => ({ ar: x[0], fr: x[1], n: x[2], c: x[3] || x[1] })) }));
  const TOUS = PAGES.flatMap(p => p.m).filter(m => m.n), PARVIDEO = 3, NP = PAGES.length;
  const duree = m => .34 + m.ar.replace(/[\u064b-\u0670]/g, '').length * .07;
  /* son niveau vient du test : les mots les plus courants sont tenus pour connus */
  const niveau = () => { const a = S().arabe; return a ? a.niv >= 5 ? 3 : a.niv >= 3 ? 2 : a.niv >= 1 ? 1 : 0 : 1; };
  const carteSue = w => CARTES.some((c, k) => c.ar === w && S().sus.has(k)), oublis = () => (S().oublis ||= new Set()), pris = () => (S().pris ||= new Set());
  const su = m => !m.n || S().connus.has(m.ar) || carteSue(m.ar) || m.n <= niveau() && !oublis().has(m.ar);
  const cleCours = l => l.s ? l.s + ':' + l.i : l.t0;
  /* trois mots verts au plus par vidéo, les plus fréquents, un seul par page */
  const nouveaux = () => { const vus = new Set(), l = []; PAGES.forEach(p => { const m = p.m.filter(x => x.n < 9 && !su(x) && !vus.has(x.ar)).sort((a, b) => a.n - b.n)[0]; if (m) { vus.add(m.ar); l.push(m); } }); return l.sort((a, b) => a.n - b.n).slice(0, PARVIDEO); };

  /* ---------- 2. savoir d'avance : le temps de lire est pris dans ses silences ---------- */
  /* une vraie version ralentit la vidéo dans le silence seulement (rien à entendre), sans jamais appuyer sur pause */
  const SOUFFLE = .55, QUEUE = .25, LECTURE = 1.4, RELIRE = 1.8;
  const inconnus = p => PAGES[p].m.filter(m => !su(m)).length;
  function ligne(mode) {
    let t = 0; const l = [];
    const pose = (p, bis, av, aide) => { const s = { p, bis, aide, t, v: t + av, D: [] }; let x = s.v; for (const m of PAGES[p].m) { s.D.push(x); x += duree(m); } s.f = x; t = x + QUEUE; l.push(s); };
    PAGES.forEach((_, p) => { const n = inconnus(p); pose(p, 0, mode === 'phrase' && n ? LECTURE : SOUFFLE, mode === 'phrase' && n > 0); if (mode === 'redit' && n > 1) pose(p, 1, RELIRE, true); });
    return { mode, l, tot: t };
  }
  const temps = mode => { const s = S(), k = mode || ''; s.lignes ||= {}; return s.lignes[k] ||= ligne(k); };
  /* où en est la voix : la page, le mot, et ce qu'il faut montrer sous l'arabe */
  function pos(t, mode) {
    const L = temps(mode), T = (t % L.tot + L.tot) % L.tot; let i = L.l.length - 1; while (i && L.l[i].t > T) i--;
    const s = L.l[i], n = L.l[(i + 1) % L.l.length]; let k = -1; if (T >= s.v) while (k < s.D.length - 1 && s.D[k + 1] <= T) k++;
    /* dès qu'il se tait, l'écran passe à la phrase suivante, encore grise : une traduction n'est jamais sous un autre arabe que le sien */
    const avant = n.aide && !n.bis && T > s.f + .05 && T >= s.t, v = avant ? n : s; if (avant) k = -1;
    const aide = avant || s.aide && (s.bis || T < s.v + 1.1) ? { p: v.p, x: s.bis && !avant ? 'Il redit' : avant || T < s.v ? 'Il va dire' : 'Il dit' } : null;
    const double = mode === 'redit' && (s.bis || n.bis && n.p === s.p);
    return { i, vi: avant ? (i + 1) % L.l.length : i, s, p: v.p, k, T, aide, avant, double, parle: T >= s.v && T < s.f, x: k < 0 ? 0 : (T - s.D[k]) / duree(PAGES[s.p].m[k]) };
  }
  const modeIci = () => ici() === 'avance' ? S().av.m : S().aide || '';
  const temps0 = () => { const s = S(); return ici() === 'avance' ? s.av.t : s.l ? s.l.t + (s.decal || 0) : 0; };
  const ou = () => pos(temps0(), modeIci());
  const debut = (mode, p) => temps(mode).l.find(s => s.p === p).t + .01;

  const mot = (p, k) => { const c = S().corr?.[p + ':' + k]; return c ? { ...PAGES[p].m[k], ar: c[0], fr: c[1], c: c[1] } : PAGES[p].m[k]; };
  const tradDe = p => esc(PAGES[p].fr);
  const dessous = o => {
    const s = S(), l = s.l, x = s.mt, av = ici() === 'avance';
    if (x && performance.now() < x.fin) { const m = mot(x.p, x.k); return `<div class="motd" data-mt="1"><b class="ar" lang="ar">${m.ar}</b><span>${m.fr}</span><button data-a="corr:${x.p}:${x.k}" aria-label="Ce n’est pas le bon mot">${ic('Pen')}</button></div>`; }
    /* « Il redit » : les deux temps se voient dès la première écoute */
    const temps2 = av && o.double ? `<span class="deuxt"><b class="${o.s.bis ? '' : 'on'}">1 · Écoute</b><b class="${o.s.bis ? 'on' : ''}">2 · Il redit</b></span>` : '';
    if (o.aide) return `<p class="stf davance">${temps2 || `<small>${ic('Next')}${o.aide.x}</small>`}${tradDe(o.aide.p)}</p>`;
    if (temps2) return `<p class="stf davance">${temps2}</p>`;
    if (av) return modeIci() === 'phrase' && !inconnus(o.p) ? `<p class="stf tutsais">${ic('Check')}Tu connais tous ces mots</p>` : '';
    return l && s.trad === cleCours(l) ? `<button class="stf" data-a="trad" aria-label="Cacher le français">${tradDe(o.p)}</button>` : `<button class="tradb" data-a="trad">Français</button>`;
  };
  const motsDe = o => { const n = nouveaux(), g = modeIci() === 'mots'; return PAGES[o.p].m.map((_, k) => { const m = mot(o.p, k), flou = S().flou === o.p + ':' + k; return `<button data-a="motp:${o.p}:${k}" class="${n.some(x => x.ar === m.ar) || g && !su(m) ? 'foc' : ''} ${flou ? 'flou' : ''} ${k <= o.k ? 'lu1' : ''} ${k === o.k ? 'ici1' : ''}">${m.ar}${g && !su(m) ? `<small>${esc(m.c)}</small>` : ''}</button>`; }).join(' '); };
  const clePage = o => modeIci() + o.vi + '/' + o.p;
  BLOC.st = () => { const o = ou(); requestAnimationFrame(taille); return `<small class="exlab">Exemple</small><div class="stc ${modeIci() === 'mots' ? 'glose' : ''}"><p class="ar stl" lang="ar" data-p="${clePage(o)}">${motsDe(o)}</p></div><div class="strad">${dessous(o)}</div>`; };
  /* une page tient toujours en deux lignes : sinon l'écriture baisse un peu */
  function taille() { const c = q('#sta .stc'), l = q('#sta .stl'); if (!c?.clientHeight) return; l.style.fontSize = ''; let f = parseFloat(getComputedStyle(l).fontSize); for (let i = 0; i < 9 && l.offsetHeight > c.clientHeight + 3; i++) l.style.setProperty('font-size', (f *= .94) + 'px', 'important'); }
  const refait = () => { const e = q('#sta'); if (e) e.innerHTML = BLOC.st(); };
  function change(e, h) { if (e.dataset.h === h) return; e.dataset.h = h; e.innerHTML = h; e.classList.remove('vient'); void e.offsetWidth; e.classList.add('vient'); }
  BLOC.suit = () => {
    const e = q('#sta'), l = e?.querySelector('.stl'); if (!l) return; const o = ou();
    if (l.dataset.p !== clePage(o)) { l.dataset.p = clePage(o); l.innerHTML = motsDe(o); l.classList.remove('vient'); void l.offsetWidth; l.classList.add('vient'); taille(); }
    else [...l.children].forEach((b, k) => { b.classList.toggle('lu1', k <= o.k); b.classList.toggle('ici1', k === o.k); });
    change(e.querySelector('.strad'), dessous(o));
    if (ici() === 'lecteur') fete(o);
  };
  /* deux petites joies, une seule fois chacune, quand il a vraiment appris ces mots */
  const fete = o => { const s = S(), f = (s.fetes ||= new Set()), c = cleCours(s.l), appris = m => m.n && (s.connus.has(m.ar) || carteSue(m.ar));
    if (TOUS.every(su) && TOUS.some(appris)) { if (f.has(c)) return; f.add(c); (s.coursSus ||= new Set()).add(c); PAGES.forEach((_, i) => f.add(c + '/' + i)); return passe('bravoc', `<i>${ic('Star')}</i>Tout le cours`, 3200); }
    const m = PAGES[o.p].m; if (o.k < 0 || !m.every(su) || !m.some(appris) || f.has(c + '/' + o.p)) return; f.add(c + '/' + o.p); q('#sta .stc')?.classList.add('sue'); passe('bravop', `${ic('Check')}Toute la phrase`, 2000); };
  const passe = (cl, h, ms) => { const e = document.createElement('div'); e.className = cl; e.setAttribute('role', 'status'); e.innerHTML = h; (cl === 'bravop' ? q('#sta') : q('.vue')).append(e); setTimeout(() => { e.remove(); q('#sta .sue')?.classList.remove('sue'); }, ms); };
  /* toucher un mot : son sens, puis il s'en va. Un mot qu'il croyait connaître revient en carte. Un mot mal entendu s'ouvre tout de suite */
  A.motp = (p, k) => { const s = S(), m = mot(+p, +k); if (s.flou === p + ':' + k) return A.corr(p, k); s.mt = { p: +p, k: +k, fin: performance.now() + 6000 }; if (m.n && m.n < 9) { if (su(m)) { s.connus.delete(m.ar); if (carteSue(m.ar)) s.sus.delete(CARTES.findIndex(c => c.ar === m.ar)); oublis().add(m.ar); } pris().add(m.ar); } BLOC.suit(); };
  A.trad = () => { const s = S(), c = cleCours(s.l); s.trad = s.trad === c ? null : c; s.feuille = null; api.dessine(); };

  /* ---------- 3. l'écran « D'avance » : trois façons, un toucher, on l'entend tout de suite ---------- */
  const FACONS = {
    phrase: ['La phrase', 'Text', 'Tu la lis pendant qu’il respire. Quand tu connais les mots, rien ne s’affiche.'],
    mots: ['Tes mots', 'Words', 'Juste ceux que tu ne connais pas, sous l’arabe. Il ne ralentit jamais.'],
    redit: ['Il redit', 'Repeat', 'Tu écoutes, tu comprends, puis il la redit. Seulement si elle est dure.'] };
  const trente = m => Math.round(30 * temps(m).tot / temps('').tot);
  /* une voix arabe déjà dans le téléphone, si elle y est : rien ne passe par Internet */
  const synth = window.speechSynthesis, voixAr = () => { try { return synth?.getVoices().find(v => /^ar/i.test(v.lang) && v.localService !== false); } catch { return null; } };
  const tais = () => { try { synth?.cancel(); } catch { /* sans voix */ } };
  const dit = (txt, fin) => { const v = voixAr(); if (!v) return false; const u = new SpeechSynthesisUtterance(txt); u.voice = v; u.lang = v.lang; u.rate = .85; u.onend = () => fin(true); u.onerror = () => fin(false); tais(); synth.speak(u); return true; };
  synth?.getVoices();
  document.addEventListener('visibilitychange', () => { if (document.hidden) tais(); });
  const pret = m => { const s = S(); s.lignes = null; s.av = { m, t: debut(m, 4), joue: true, son: s.av?.son ?? true, dit: -1, ech: 1, reprend: s.av?.reprend }; };
  A.avance = () => { const s = S(), r = s.l?.joue; s.feuille = null; if (r) api.pauseFilm(); s.mt = null; s.aide ||= 'phrase'; pret(s.aide); s.av.reprend = r; api.aller({ n: 'avance' }); };
  A.facon = m => { const s = S(), av = s.l ? ou0() : 0; tais(); s.aide = m; pret(m || 'phrase'); if (!m) return A.retour(); recale(av); api.dessine(); };
  /* changer de façon garde la même phrase dans la leçon */
  const ou0 = () => { const s = S(); return pos(s.l.t + (s.decal || 0), s.aide).p; }, recale = p => { const s = S(); if (s.l) s.decal = debut(s.aide, p) - s.l.t % temps(s.aide).tot; };
  A.avjoue = () => { const a = S().av; a.joue = !a.joue; if (!a.joue) { tais(); a.dit = -1; a.t = Math.max(0, pos(a.t, a.m).s.t + .01); } api.dessine(); };
  /* haut-parleur barré : le toucher essaie de mettre la voix, et le dit s'il n'y en a pas */
  A.avson = () => { const a = S().av, coupe = !(a.son && voixAr()); tais(); a.dit = -1; a.son = coupe && !!voixAr(); api.dessine(); if (coupe && !a.son) api.dire('Pas de voix arabe dans ce téléphone'); };
  const retourAvant = A.retour;
  A.retour = (...x) => { const s = S(); if (ici() !== 'avance') return retourAvant(...x); tais(); s.mt = null; s.feuille = null; s.pile.pop(); if (!s.pile.length) s.pile = [{ n: 'jour' }]; if (s.av?.reprend && ici() === 'lecteur') api.joueFilm(); api.dessine(false); };
  E.avance = () => { const s = S(); if (!s.av) { s.aide ||= 'phrase'; pret(s.aide); } const a = s.av, son = a.son && voixAr(); NOMV.avance = 'D’avance, ' + FACONS[a.m][0];
    return { scene: 'mer', type: 'plein', cl: 'viv avancee', seul: 1, corps: `<div class="vivant"><header class="tete">${bt('retour', 'Down', 'Retour')}<h1>D’avance</h1>${bt('avson', son ? 'Sound' : 'Muet', son ? 'Couper la voix' : 'Mettre la voix')}</header>
      <div class="vmil"><button class="nuv" data-a="avjoue" aria-label="${a.joue ? 'Pause' : 'Lecture'}">${BLOC.voix(true)}${a.joue ? '' : `<em>${ic('PlayFilled')}</em>`}</button><div class="st" id="sta">${BLOC.st()}</div></div>
      <div class="facons"><div role="group" aria-label="Quelle façon">${Object.entries(FACONS).map(([k, f]) => `<button data-a="facon:${k}" class="${k === a.m ? 'on' : ''}" aria-pressed="${k === a.m}">${k === 'phrase' ? '<em>Conseillé</em>' : ''}${ic(f[1])}<b>${f[0]}</b><small>${trente(k) > 30 ? `+ ${trente(k) - 30} min` : 'Même durée'}</small>${k === 'phrase' ? '<i>tout le sens</i>' : ''}</button>`).join('')}</div><p>${FACONS[a.m][2]}</p><button class="discret" data-a="facon:">Sans aide, juste écouter</button></div></div>` }; };
  TICK.push((dt, n) => {
    const s = S(), a = s.av; if (n !== 'avance' || !a) return;
    if (a.joue && !s.feuille) {
      const o = pos(a.t, a.m), cle = o.i;
      if (a.son && !o.avant && a.dit !== cle && a.t % temps(a.m).tot >= o.s.v - .05 && o.k < 1 && voixAr()) {
        a.dit = cle; a.parle = true; a.de = performance.now(); const att = o.s.f - o.s.v;
        if (!dit(PAGES[o.p].m.map((_, k) => mot(o.p, k).ar).join(' '), ok => { if (S() !== s || s.av !== a || a.dit !== cle) return; a.parle = false; if (ok) { a.ech = Math.min(2.5, Math.max(.4, (performance.now() - a.de) / 1000 / att)); a.t += Math.max(0, o.s.f - pos(a.t, a.m).T); } else a.son = false; })) a.parle = false;
      }
      if (a.parle) { const x = pos(a.t, a.m); a.t += Math.min(dt / a.ech, Math.max(0, o.s.f - .06 - x.T)); if (performance.now() - a.de > 20000) a.parle = false; } else a.t += dt;
    }
    BLOC.suit();
  });

  /* ---------- 4. la voix autour du savant : une matière souple, et des cercles qui s'éloignent comme sur l'eau ---------- */
  const parole = t => Math.max(0, Math.min(1, 1.5 * Math.sin(t * .95) + 1.15)) * (.42 + .3 * Math.sin(t * 9.1) + .28 * Math.sin(t * 14.7 + 1.3 * Math.sin(t * 2.1)));
  let niv = 0, lent = 0, image = 0, dernierT = -1, quand = 0, dernierMot = '', cercles = [];
  /* simulé d'après les mots ; une vraie version lit le volume du son, quand elle y a droit */
  function force(ms) {
    if (!joue()) return 0; if (!['lecteur', 'ecoute', 'avance'].includes(ici())) return parole(ms / 1000);
    const t = temps0(); if (t !== dernierT) { dernierT = t; quand = ms; }
    const o = pos(t + Math.min(.22, (ms - quand) / 1000), modeIci()); if (!o.parle) return .03;
    const c = o.i + ':' + o.k; if (c !== dernierMot) { dernierMot = c; if (PAGES[o.p].m[o.k]?.n) cercles.push(ms); }
    return .22 + .78 * Math.exp(-(((o.x - .38) / .3) ** 2)) * (.82 + .18 * Math.sin(ms / 47));
  }
  function voix(ms) {
    requestAnimationFrame(voix); if (document.hidden) return; paysage(ms);
    const c = q('canvas.vr'); if (!c?.clientWidth || ms - image < 15) return; const dt = Math.min(60, ms - image) / 16.7; image = ms;
    const v = calme ? .3 : force(ms); niv += (v - niv) * (v > niv ? .3 : .075) * dt; lent += (niv - lent) * .035 * dt;
    const L = c.clientWidth, D = Math.min(2, devicePixelRatio || 1); if (c.width !== Math.round(L * D)) c.width = c.height = Math.round(L * D);
    const g = c.getContext('2d'), m = L / 2, r = m * .565, h = m - r - 2, t = calme ? 0 : ms / 1000;
    g.setTransform(D, 0, 0, D, 0, 0); g.clearRect(0, 0, L, L); g.globalCompositeOperation = 'lighter';
    const lueur = g.createRadialGradient(m, m, r * .8, m, m, m); lueur.addColorStop(0, `rgba(240,185,90,${.14 + .34 * lent})`); lueur.addColorStop(1, 'rgba(240,185,90,0)'); g.fillStyle = lueur; g.fillRect(0, 0, L, L);
    cercles = cercles.filter(x => ms - x < 1900); if (!calme) for (const x of cercles) { const f = (ms - x) / 1900, e = 1 - (1 - f) ** 2.2; g.strokeStyle = `rgba(255,222,160,${(.42 * (1 - f) ** 1.8).toFixed(3)})`; g.lineWidth = 1.6 * (1 - f) + .3; g.beginPath(); g.arc(m, m, r + e * h, 0, 7); g.stroke(); }
    for (let i = 0; i < 7; i++) { // sept voiles très fins : au silence, un anneau calme ; à la voix, une fleur d'eau
      const u = i / 6, n = 2 + (i % 3), sens = i % 2 ? -1 : 1, amp = (.18 + .82 * u) * (.045 + niv * .95), ph = i * 1.9;
      g.beginPath(); for (let a = 0; a <= 120; a++) { const x = a / 120 * Math.PI * 2, o = .5 + .3 * Math.sin(n * x + sens * t * (.7 + u * .5) + ph) + .2 * Math.sin((n + 1) * x - sens * t * 1.1 + ph * 2), R = r + 1 + h * amp * o; g[a ? 'lineTo' : 'moveTo'](m + Math.cos(x) * R, m + Math.sin(x) * R); }
      g.closePath(); g.fillStyle = `rgba(240,178,84,${.045 + .035 * niv})`; g.fill(); g.strokeStyle = `rgba(255,${200 + Math.round(30 * u)},${130 + Math.round(70 * u)},${(.16 + .3 * niv) * (1.1 - .6 * u)})`; g.lineWidth = 1; g.stroke(); }
    g.globalCompositeOperation = 'source-over'; c.parentNode.style.setProperty('--v', niv.toFixed(2));
  }
  BLOC.voix = portrait => `<div class="vsav rondv"><canvas class="vr grandes ${joue() ? 'va' : ''}" aria-hidden="true"></canvas>${portrait ? `<i class="portr" ${img('fawzan')}></i>` : `<i class="sansp">${ic('Sound')}</i>`}</div>`;

  /* ---------- 5. le paysage, vu comme d'un drone : tout est calculé, aucune vidéo, aucun être vivant ---------- */
  const TERRES = {
    dunes: ['#17122e', '#54304f', '#c47d5a', '#8a5254', '#140c1c', 'd'], nuit: ['#060b1f', '#12234a', '#41588a', '#2d4070', '#060a17', 'd'],
    mer: ['#06182a', '#0e3f52', '#5d9d98', '#2a6f76', '#03131c', 'm'], rose: ['#1a1036', '#56305f', '#c28a93', '#7f4f72', '#120a20', 'm'], monts: ['#090e2b', '#2a2e63', '#8280b4', '#53548f', '#090b1e', 'p'] };
  const OU = { dunes: 'dunes', pierres: 'dunes', route: 'dunes', tapis: 'dunes', dattes: 'dunes', mer: 'mer', lac: 'mer', eau: 'mer', 'lac-rose': 'rose', monts: 'monts', pic: 'monts' };
  let vol = 0, der = 0, elan = 0, ciel = null, scn = 'mer';
  const alea = n => { const x = Math.sin(n * 127.1) * 43758.5; return x - Math.floor(x); }, bruit = x => { const i = Math.floor(x), f = x - i, u = f * f * (3 - 2 * f); return alea(i) * (1 - u) + alea(i + 1) * u; };
  const dune = x => .62 * (1 - Math.abs(Math.sin(x * .9 + .5 * Math.sin(x * .37))) ** 1.25) + .38 * bruit(x * 1.3 + 7), mont = x => { const f = y => { const i = Math.floor(y), z = y - i; return alea(i) * (1 - z) + alea(i + 1) * z; }; return .62 * f(x * 1.15) + .26 * f(x * 2.7 + 9) + .12 * f(x * 6.3 + 4); };
  function paysage(ms) {
    const app = q('.app'), on = ['lecteur', 'ecoute', 'avance'].includes(ici()); let c = q('canvas.survol');
    if (!on) { if (c?.classList.contains('survole')) c.classList.remove('survole'); return; } if (!app || ms - der < 32) return;
    if (!c) { c = document.createElement('canvas'); c.className = 'survol'; c.setAttribute('aria-hidden', 'true'); app.querySelector('.fond').after(c); }
    const dt = Math.min(.1, (ms - der) / 1000), W = c.clientWidth, H = c.clientHeight; der = ms; if (!W) return;
    elan += ((joue() && !calme ? 1 : 0) - elan) * .03; if (elan < .004 && c.dataset.s === scn + W + H) return c.classList.add('survole'); vol += dt * elan;
    if (c.width !== W || c.height !== H) { c.width = W; c.height = H; ciel = null; } c.dataset.s = scn + W + H; c.classList.add('survole');
    const g = c.getContext('2d'), P = TERRES[OU[scn] || 'nuit'], hz = H * (P[5] === 'm' ? .5 : .46), t = vol;
    const f = g.createLinearGradient(0, 0, 0, P[5] === 'm' ? hz : H * .72); f.addColorStop(0, P[0]); f.addColorStop(.55, P[1]); f.addColorStop(1, P[2]); g.fillStyle = f; g.fillRect(0, 0, W, H);
    ciel ||= Array.from({ length: 70 }, (_, i) => [alea(i + 1) * W, alea(i + 90) * H * .4, .4 + alea(i + 200) * .9, alea(i + 300) * 6]);
    for (const [x, y, r, p] of ciel) { g.globalAlpha = (.35 + .35 * Math.sin(t * .9 + p * 3)) * (1 - y / (H * .46)); g.fillStyle = '#fff'; g.beginPath(); g.arc(x, y, r, 0, 7); g.fill(); } g.globalAlpha = 1;
    const lx = W * .76, ly = H * .17 + Math.sin(t * .06) * 5, lr = Math.min(W, H) * .052, hl = g.createRadialGradient(lx, ly, lr * .6, lx, ly, lr * 6); hl.addColorStop(0, '#fff3d455'); hl.addColorStop(1, '#fff3d400'); g.fillStyle = hl; g.fillRect(0, 0, W, H); g.fillStyle = '#fdf1d6'; g.beginPath(); g.arc(lx, ly, lr, 0, 7); g.fill();
    const crete = (h, x0, y0, haut, ech, a, b) => { const z = g.createLinearGradient(0, y0 - haut, 0, y0 + H * .16); z.addColorStop(0, a); z.addColorStop(1, b); g.fillStyle = z; g.beginPath(); g.moveTo(0, H); for (let x = 0; x <= W + 5; x += 5) g.lineTo(x, y0 - haut * h((x + x0) / ech)); g.lineTo(W, H); g.fill(); };
    const mix = (a, b, k) => { const n = s => [1, 3, 5].map(i => parseInt(s.slice(i, i + 2), 16)), A = n(a), B = n(b); return `rgb(${A.map((v, i) => Math.round(v + (B[i] - v) * k)).join()})`; };
    if (P[5] === 'm') {
      crete(mont, t * 2.2 + 300, hz, H * .07, 74, mix(P[3], P[2], .45), P[3]);
      const e = g.createLinearGradient(0, hz, 0, H); e.addColorStop(0, mix(P[2], P[3], .45)); e.addColorStop(.3, mix(P[3], P[4], .35)); e.addColorStop(1, P[4]); g.fillStyle = e; g.fillRect(0, hz, W, H - hz);
      g.lineCap = 'round'; for (let i = 0; i < 90; i++) { const u = ((alea(i + 500) + t * .01) % 1) ** 1.7, y = hz + 2 + u * (H - hz), l = (2 + 11 * u) * (.5 + alea(i + 40)), cx = (alea(i + 700) + alea(i + 800) - 1), x = lx + cx * (20 + 95 * u) + Math.sin(t * .5 + i) * 4 * u, al = Math.max(0, Math.sin(t * 1.15 + i * 1.7)) * .6 * (1 - Math.abs(cx)) * (1 - u) ** .8; g.strokeStyle = `rgba(255,240,208,${al.toFixed(3)})`; g.lineWidth = .7 + 1.1 * u; g.beginPath(); g.moveTo(x - l, y); g.lineTo(x + l, y); g.stroke(); }
    } else { const h = P[5] === 'p' ? mont : dune, N = 5; for (let i = 0; i < N; i++) { const k = i / (N - 1), z = 1 + k * k * 7; crete(h, t * 3.4 * z + i * 913, hz + H * (.04 + .37 * k ** 1.25) + Math.sin(t * .11 + i * .4) * 5 * k, H * (.1 + .1 * k) * (P[5] === 'p' ? 1.55 : 1), 95 + 175 * k, mix(P[3], P[4], k ** .7), mix(P[2], P[4], .22 + .78 * k ** .5)); } }
  }
  requestAnimationFrame(voix);
  for (const n of ['lecteur', 'ecoute', 'avance']) { const avant = E[n]; E[n] = v => { const r = avant(v); scn = r.scene; return r; }; }

  /* ---------- 6. l'écran nu : tout s'en va seul, un toucher le ramène, deux touchers avancent ou reculent ---------- */
  let tNu = 0, tTap = 0, tapA = 0, coteA = 0, saut = 0;
  const peutNu = () => { const s = S(); return ici() === 'lecteur' && s.l?.joue && !s.feuille && !s.mots && !s.duo && !s.l.expl && s.voix === null && !s.opt.voix; };
  const nu = v => { const a = q('.app'); if (!a) return; S().nu = v; a.classList.toggle('nu', v); };
  const attend = (ms = 3500) => { clearTimeout(tNu); tNu = setTimeout(() => { if (peutNu()) nu(true); }, ms); };
  const montre = () => { nu(false); attend(); };
  const saute = d => { const s = S(), l = s.l; saut = Math.sign(saut) === d ? saut + d * 15 : d * 15; l.t = Math.max(0, Math.min(l.d - 1, l.t + d * 15)); if (l.seg) api.dessine(); q('.sautm')?.remove(); const e = document.createElement('div'); e.className = 'sautm ' + (d < 0 ? 'g' : 'd'); e.setAttribute('role', 'status'); e.innerHTML = `${ic(d < 0 ? 'Prev' : 'Next')}<b>${saut > 0 ? '+' : '−'}${Math.abs(saut)} s</b>`; q('.vue').append(e); setTimeout(() => e.remove(), 750); };
  function touche(ev) {
    if (ici() !== 'lecteur' || S().feuille || S().maj || S().mots || !S().l) return;
    const s = S(), t = ev.target; if (t.closest('.stl button,.motd,.notif,.bulles,.propl,.duo,.expl,button.stf,.visu')) return void attend();
    const cache = s.nu; if (!cache && t.closest('button,a,input')) return void attend();
    ev.stopPropagation(); ev.preventDefault();
    const r = api.boite.getBoundingClientRect(), l = q('.app.large'), x = l ? (ev.clientY - r.top) / r.height : (ev.clientX - r.left) / r.width, cote = x < .5 ? -1 : 1, m = performance.now();
    clearTimeout(tTap); if (m - tapA < 330 && cote === coteA) { tapA = m; saute(cote); attend(); return; }
    tapA = m; coteA = cote; saut = 0; tTap = setTimeout(() => { if (cache) montre(); else if (peutNu()) nu(true); }, 340);
  }
  const lecteurNu = E.lecteur;
  E.lecteur = v => { const b = api.boite, s = S(); if (!b.dataset.nu) { b.dataset.nu = 1; b.addEventListener('click', touche, true); b.addEventListener('focusin', ev => { if (S()?.nu && ev.target.matches?.(':focus-visible')) montre(); }); }
    const r = lecteurNu(v); if (s.nu && !peutNu()) s.nu = false; if (!s.nu) attend(); r.cl += s.nu ? ' nu' : ''; return r; };

  /* le téléphone tourne : « Grand écran » est proposé quelques secondes, puis s'en va */
  A.grand = () => { q('.propl')?.remove(); if (!S().large) A.large(); };
  const propose = () => { if (ici() !== 'lecteur' || S().large || S().feuille || q('.propl')) return; const e = document.createElement('button'); e.className = 'propl'; e.dataset.a = 'grand'; e.innerHTML = `${ic('Large')}Grand écran`; q('.vue').append(e); setTimeout(() => e.remove(), 5000); };
  let couche = false; addEventListener('deviceorientation', e => { if (e.gamma === null) return; const c = Math.abs(e.gamma) > 60 && Math.abs(e.beta) < 45; if (c !== couche) { couche = c; if (c) propose(); } });
  matchMedia('(orientation:landscape)').addEventListener('change', e => { if (e.matches && innerHeight < 560) propose(); });

  /* ---------- 7. notre visuel, ou l'image d'origine. YouTube ne permet pas de cacher son lecteur : c'est écrit ---------- */
  const PASYT = `<small class="pasyt">Maquette : pas permis avec YouTube</small>`;
  A.visuel = x => { const s = S(); s.l.base = x === 'base'; s.feuille = null; api.dessine(); };
  const lecteurVu = E.lecteur;
  E.lecteur = v => { const r = lecteurVu(v), l = S().l, seul = l.ch !== undefined;
    if (l.base) { r.cl += ' base'; r.corps = r.corps.replace(/<div class="vsav rondv">[^]*?<\/i><\/div>/, `<div class="origine"><i ${img('livres')}></i><small>La vidéo reste visible : permis</small></div>`); }
    if (l.fixe || l.base) r.corps = r.corps.replace('<div class="vbas">', `<div class="visu" role="group" aria-label="Quel visuel">${[['nous', 'Notre visuel'], ['base', 'Image d’origine']].map(([k, t]) => `<button data-a="visuel:${k}" class="${(k === 'base') === !!l.base ? 'on' : ''}" aria-pressed="${(k === 'base') === !!l.base}">${t}</button>`).join('')}</div><div class="vbas">`);
    if (!l.base && (l.fixe || seul)) r.corps = r.corps.replace('</header>', '</header>' + PASYT);
    return r; };
  /* en pause ou en écoute : les mêmes sous-titres, si on les veut */
  const ecouteAvant = E.ecoute;
  A.stpause = () => { S().stp = !S().stp; api.dessine(); };
  E.ecoute = v => { const r = ecouteAvant(v); if (!S().l) return r; const on = S().stp; r.cl += ' viv'; r.corps = r.corps.replace('</header>', '</header>' + PASYT).replace(/<\/div>\s*$/, `${on ? `<div class="vivant stp"><div class="st" id="sta">${BLOC.st()}</div></div>` : `<button class="stb" data-a="stpause">${ic('Text')}Sous-titres</button>`}</div>`); if (on) { r.cl += ' avecst'; r.corps = r.corps.replace(/(<span class="c-nomp">[^]*?<\/span>)/, `$1${bt('stpause', 'Text', 'Cacher les sous-titres', 'on')}`); } return r; };
  TICK.push((dt, n) => { if (n === 'ecoute' && S().stp && S().l) BLOC.suit(); });

  /* ---------- 8. corriger un mot mal entendu : on touche le mot, on touche le bon ---------- */
  const PROCHES = ['بتثنيـ', 'جحخ', 'دذ', 'رز', 'سش', 'صض', 'طظ', 'عغ', 'فق', 'كل', 'هة'], nuL = /[\u064b-\u0670]/;
  /* des mots qui se ressemblent à l'oreille ou à l'œil : ici fabriqués ; une vraie version prend les autres mots entendus par la machine */
  const sosies = w => { const l = []; for (let i = 0; i < w.length && l.length < 2; i++) { const g = PROCHES.find(x => x.includes(w[i])); if (!g || nuL.test(w[i]) || l.length && i < 2) continue; const y = g[(g.indexOf(w[i]) + 1) % g.length]; if (y !== 'ـ' && y !== w[i]) l.push(w.slice(0, i) + y + w.slice(i + 1)); } return l; };
  const choixDe = (w, vrai) => [w, ...(vrai || sosies(w))];
  A.corr = (p, k) => { const s = S(); s.mt = null; if (s.l?.joue) { api.pauseFilm(); s.corrR = true; } if (ici() === 'avance') { tais(); s.av.joue = false; } s.feuille = `corr/${p}:${k}`; api.dessine(); };
  A.corrcarte = k => { S().feuille = `corr/c:${k}`; api.dessine(); };
  F.corr = a => { const [p, k] = a.split(':'), s = S(), w = p === 'c' ? s.corrC?.[k] || CARTES[k].ar : mot(+p, +k).ar, l = choixDe(w, s.flou === a && s.vrais);
    s.corrL = l; return `<h2>Tu entends quel mot ?</h2><button class="reecoute gdson" data-a="corrson" aria-label="Réécouter ce mot">${ic('Sound')}</button><div class="corrs">${l.map((x, i) => `<button class="ar" lang="ar" data-a="corrige:${a}:${i}">${x}${i ? '' : '<small>écrit maintenant</small>'}</button>`).join('')}</div><button class="discret" data-a="corraucun">Aucun des trois</button>`; };
  A.corrson = () => { if (!dit(S().vrais && S().feuille === 'corr/' + S().flou ? S().vrais[0] : S().corrL[0], () => {})) api.dire('Le mot, deux fois. Maquette, sans son'); };
  const finCorr = x => { const s = S(), r = s.corrR; s.corrR = false; s.feuille = null; if (r) api.joueFilm(); api.dessine(); refait(); api.dire(x); };
  A.corrige = (p, k, i) => { const s = S(), w = s.corrL[+i], bon = s.flou === p + ':' + k && s.sens?.[w]; if (!+i) return finCorr('C’est noté, il est juste'); if (p === 'c') (s.corrC ||= {})[k] = w; else (s.corr ||= {})[p + ':' + k] = [w, bon || 'sens à venir']; if (s.flou === p + ':' + k) s.flou = null; finCorr('Corrigé. Merci'); };
  A.corraucun = () => finCorr('Merci, on le réécoute');
  const cartesAvant = E.cartes;
  E.cartes = v => { const r = cartesAvant(v), s = S(), k = s.file?.[0], c = CARTES[k]; if (!s.file?.length || c.t !== 'mot') return r; if (s.dos && r.pied) r.pied = r.pied.replace('</span></div>', `${bt('corrcarte:' + k, 'Pen', 'Ce n’est pas le bon mot', 'corrb')}</span></div>`); const w = s.corrC?.[k]; if (w) r.corps = r.corps.replaceAll(c.ar, w).replace(/(<p class="sens[^>]*>)[^<]*/, '$1sens à venir'); return r; };

  Object.assign(NOMV, { avance: 'D’avance' }); Object.assign(NOMF, { corr: 'Corriger un mot' });

  /* ---------- démonstrations ---------- */
  const lance = (p = 0, k = 0, joue = true) => { const s = S(); s.lignes = null; const L = temps(s.aide), x = L.l.find(z => z.p === p); s.l = { joue, ...leconFilm('fond', 2) }; s.l.t = 8 * L.tot + x.D[k] + .02; s.son = 'film'; s.pile.push({ n: 'lecteur' }); };
  const plusTard = (f, ms) => { const s = S(); setTimeout(() => { if (S() === s) f(); }, ms); };
  DEMO.davance = ['', () => { const s = S(); lance(4, 0, false); s.aide = 'phrase'; pret('phrase'); s.av.reprend = true; s.pile.push({ n: 'avance' }); }];
  DEMO.deuxlignes = DEMO.calmelecon = ['', () => lance(0, 0)];
  DEMO.nue = ['', () => { lance(4, 0); plusTard(() => peutNu() && nu(true), 1400); }];
  DEMO.tourne = ['', () => { lance(2, 0); plusTard(propose, 900); }];
  DEMO.ondes = ['', () => { lance(0, 0); S().l.im = 'monts'; }];
  DEMO.fixe = ['', () => { lance(1, 0); S().l.fixe = true; S().l.im = 'dunes'; }];
  DEMO.corrige = ['', () => { const s = S(); s.corr = { '3:4': ['الْبِنْتِ', 'la fille'] }; s.flou = '3:4'; s.vrais = ['الْبَيْتِ', 'النَّبْتِ']; s.sens = { 'الْبَيْتِ': 'la maison', 'النَّبْتِ': 'la plante' }; lance(3, 5, false); }];
  DEMO.stpause = ['', () => { const s = S(); s.stp = true; A.c_parti(10); }];
  DEMO.peudemots = ['', () => lance(1, 0, false)];
  DEMO.bravop = ['', () => { PAGES[1].m.forEach(m => m.n && S().connus.add(m.ar)); lance(1, 0); }];
  DEMO.bravoc = ['', () => { TOUS.forEach(m => S().connus.add(m.ar)); lance(1, 0); }];
});
(window.NEUFS_LOTS = window.NEUFS_LOTS || []).push(
  { v: 15, k: 'davance', nom: 'Savoir d’avance', i: 'Next', im: 'mer', d: 'Trois façons, sur de longues phrases. Touche celle que tu préfères.' },
  { v: 15, k: 'deuxlignes', nom: 'Deux lignes, rien ne bouge', i: 'Text', im: 'dunes', d: 'Les mots gris s’allument. Touche « Français » pour les deux lignes.' },
  { v: 15, k: 'nue', nom: 'L’écran tout propre', i: 'Eye', im: 'lac', d: 'Tout part seul. Un toucher le ramène, deux à droite avancent.' },
  { v: 15, k: 'ondes', nom: 'La voix et le paysage', i: 'Wave', im: 'monts', d: 'Regarde seulement : la voix ondule, le paysage défile.' },
  { v: 15, k: 'tourne', nom: 'Grand écran', i: 'Large', im: 'mer', d: 'Proposé cinq secondes quand ton téléphone tourne.' },
  { v: 15, k: 'plus', nom: 'Le reste, bien rangé', i: 'Points', im: 'pierres', d: 'Comprendre, regarder, partager : va droit à ta ligne.' },
  { v: 15, k: 'corrige', nom: 'Corriger un mot', i: 'Pen', im: 'plume', d: 'Le mot souligné est faux : touche-le, puis touche le bon.' },
  { v: 15, k: 'fixe', nom: 'Vidéo à image fixe', i: 'Image', im: 'livres', d: 'Notre visuel à la place. L’image d’origine reste à un toucher.' },
  { v: 15, k: 'stpause', nom: 'Pause avec sous-titres', i: 'Tasse', im: 'eau', d: 'Le bouton doré, en haut, les cache. Un toucher les ramène.' });
