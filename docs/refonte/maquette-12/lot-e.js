/* Lot E « comprendre » : la voix, les sous-titres, savoir d'avance, l'écran nu, les paysages animés, le visuel, corriger un mot */
(window.LOTS = window.LOTS || []).push(api => {
  const { E, F, A, DEMO, TICK, NOMV, NOMF, ic, esc, img, bt, CARTES, leconFilm, BLOC, fawzan } = api;
  const S = () => api.S, q = s => api.boite?.querySelector(s), ici = () => S() ? api.vue().n : '';
  const calme = matchMedia('(prefers-reduced-motion:reduce)').matches;
  const joue = () => ici() === 'avance' ? S().av?.joue : S().l?.joue;

  /* ---------- 1. les sous-titres : des pages de deux lignes. Rien ne monte ; les mots gris s'allument quand il les dit ---------- */
  /* phrases d'exemple, sans rapport avec la religion. Un mot : [arabe, sens, fréquence (1 très courant, 3 moins, 0 petit mot, 9 rare), sens court] ; une page : [mots, traduction, résumé]. Dans le français, [texte|3] est le sens du mot arabe n° 3 : les deux s'allument ensemble */
  const PAGES = [
    [[['ذَهَبَ', 'il est allé', 1], ['الطَّالِبُ', 'l’élève', 1], ['فِي', 'dans', 0], ['الصَّبَاحِ', 'le matin', 1], ['إِلَى', 'à', 0], ['الْمَدْرَسَةِ', 'l’école', 1], ['وَمَعَهُ', 'et avec lui', 0], ['كِتَابٌ', 'un livre', 1]], '[L’élève|1] [est allé|0] [le matin|3] à [l’école|5], [avec|6] [un livre|7]', '[L’élève|1] va à [l’école|5]'],
    [[['وَدَفْتَرٌ', 'et un cahier', 2, 'cahier'], ['جَدِيدٌ', 'nouveau', 2, 'neuf'], ['ثُمَّ', 'puis', 0], ['جَلَسَ', 'il s’est assis', 2, 's’assoit'], ['مَعَ', 'avec', 0], ['أَصْدِقَائِهِ', 'ses amis', 2]], 'et [un cahier|0] [neuf|1], [puis|2] [il s’est assis|3] [avec|4] [ses amis|5]', 'Il [s’assoit|3] avec [ses amis|5]'],
    [[['وَقَرَأَ', 'et il a lu', 1], ['الدَّرْسَ', 'la leçon', 1], ['وَكَتَبَ', 'et il a écrit', 1], ['مَا', 'ce que', 0], ['فَهِمَ', 'il a compris', 2, 'a compris'], ['مِنْهُ', 'de cela', 0]], 'et [il a lu|0] [la leçon|1] et [écrit|2] [ce qu’il|3] en [a compris|4]', 'Il écrit ce qu’il [a compris|4]'],
    [[['وَبَعْدَ', 'et après', 0], ['ذٰلِكَ', 'cela', 0], ['رَجَعَ', 'il est rentré', 2, 'est rentré'], ['إِلَى', 'à', 0], ['الْبَيْتِ', 'la maison', 1], ['وَأَخْبَرَ', 'et il a raconté', 3, 'raconte'], ['أَبَاهُ', 'son père', 1], ['بِمَا', 'ce que', 0], ['تَعَلَّمَ', 'il a appris', 2, 'a appris']], '[ensuite|0] il [est rentré|2] à [la maison|4] et [a raconté|5] à [son père|6] [ce qu’il|7] [a appris|8]', 'Il [rentre|2] et [raconte|5] sa journée'],
    [[['اِشْتَرَى', 'il a acheté', 2, 'a acheté'], ['الرَّجُلُ', 'l’homme', 1], ['خُبْزًا', 'du pain', 2, 'pain'], ['وَلَبَنًا', 'et du lait', 2, 'lait'], ['مِنَ', 'de', 0], ['السُّوقِ', 'le marché', 2, 'marché']], '[L’homme|1] [a acheté|0] [du pain|2] [et du lait|3] au [marché|5]', '[L’homme|1] fait ses courses au [marché|5]'],
    [[['ثُمَّ', 'puis', 0], ['حَمَلَهُمَا', 'il les a portés', 3, 'les porte'], ['إِلَى', 'à', 0], ['بَيْتِ', 'la maison', 1], ['جَارِهِ', 'son voisin', 2, 'voisin'], ['الْمَرِيضِ', 'malade', 2]], '[puis|0] il [les a portés|1] à [la maison|3] de [son voisin|4] [malade|5]', 'Il [les porte|1] à un [voisin|4] [malade|5]'],
    [[['وَسَأَلَهُ', 'et il lui a demandé', 2, 'demande'], ['عَنْ', 'à propos de', 0], ['حَالِهِ', 'son état', 3, 'son état'], ['وَجَلَسَ', 'et il est resté assis', 2, 'reste'], ['عِنْدَهُ', 'chez lui', 0], ['سَاعَةً', 'une heure', 1]], 'et [il lui a demandé|0] comment [il allait|2], et [il est resté|3] [une heure|5] [avec lui|4]', 'Il [demande|0] de ses nouvelles et [reste|3]']]
    .map(([m, fr, res]) => ({ fr, res, m: m.map(x => ({ ar: x[0], fr: x[1], n: x[2], c: x[3] || x[1] })) }));
  const TOUS = PAGES.flatMap(p => p.m).filter(m => m.n), PARVIDEO = 3, NP = PAGES.length;
  const duree = m => .34 + m.ar.replace(/[\u064b-\u0670]/g, '').length * .07;
  /* son niveau vient du test : les mots les plus courants sont tenus pour connus */
  const niveau = () => { const a = S().arabe; return a ? a.niv >= 5 ? 3 : a.niv >= 3 ? 2 : a.niv >= 1 ? 1 : 0 : 1; };
  const carteSue = w => CARTES.some((c, k) => c.ar === w && S().sus.has(k)), oublis = () => (S().oublis ||= new Set()), pris = () => (S().pris ||= new Map());
  const su = m => !m.n || S().connus.has(m.ar) || carteSue(m.ar) || m.n <= niveau() && !oublis().has(m.ar);
  const cleCours = l => l.s ? l.s + ':' + l.i : l.t0;
  /* trois mots verts au plus par vidéo, les plus fréquents, un seul par page */
  const nouveaux = () => { const vus = new Set(), l = []; PAGES.forEach(p => { const m = p.m.filter(x => x.n < 9 && !su(x) && !vus.has(x.ar)).sort((a, b) => a.n - b.n)[0]; if (m) { vus.add(m.ar); l.push(m); } }); return l.sort((a, b) => a.n - b.n).slice(0, PARVIDEO); };

  /* ---------- 2. savoir d'avance : trois cases, à cocher ensemble ou non ---------- */
  /* une vraie version ralentit la vidéo dans le silence seulement (rien à entendre), sans jamais appuyer sur pause */
  const SOUFFLE = .55, QUEUE = .25, RELIRE = 1.9, a1 = (mode, x) => mode.split('+').includes(x);
  const inconnus = p => PAGES[p].m.filter(m => !su(m)).length, sansMarque = t => t.replace(/\[([^|\]]*)\|\d+\]/g, '$1');
  /* le temps de lire dépend de ce qu'il y a à lire */
  const lire = t => Math.min(2.3, .75 + sansMarque(t).length * .032);
  function ligne(mode) {
    let t = 0; const l = [], ph = a1(mode, 'phrase'), re = a1(mode, 'redit');
    const pose = (p, bis, av) => { const s = { p, bis, t, v: t + av, D: [] }; let x = s.v; for (const m of PAGES[p].m) { s.D.push(x); x += duree(m); } s.f = x; t = x + QUEUE; l.push(s); return s; };
    PAGES.forEach((P, p) => { const n = inconnus(p), deux = re && n > 1; pose(p, 0, deux ? lire(P.fr) : ph && n ? lire(P.res) : SOUFFLE).deux = deux; if (deux) pose(p, 1, RELIRE).deux = true; });
    return { mode, l, tot: t };
  }
  const temps = mode => { const s = S(), k = mode || ''; s.lignes ||= {}; return s.lignes[k] ||= ligne(k); };
  /* où en est la voix : s, la phrase dite ; v, la phrase montrée. Dès qu'il se tait, l'écran passe à la suivante, encore grise */
  function pos(t, mode) {
    const L = temps(mode), T = (t % L.tot + L.tot) % L.tot; let i = L.l.length - 1; while (i && L.l[i].t > T) i--;
    const s = L.l[i], n = L.l[(i + 1) % L.l.length]; let k = -1; if (T >= s.v) while (k < s.D.length - 1 && s.D[k + 1] <= T) k++;
    const avant = !!mode && !n.bis && T > s.f + .05, v = avant ? n : s; if (avant) k = -1;
    /* « Il redit » : la première fois avec le français, la deuxième l'arabe seul. Le français s'efface doucement, après qu'on a pu le finir */
    return { i, s, v, p: v.p, k, T, avant, bis: !!v.bis, seul: !!v.bis && T >= v.v - .7, parle: T >= s.v && T < s.f, x: k < 0 ? 0 : (T - s.D[k]) / duree(PAGES[s.p].m[k]) };
  }
  const modeIci = () => ici() === 'avance' ? S().av.m : S().aide ?? 'phrase';
  const temps0 = () => { const s = S(); return ici() === 'avance' ? s.av.t : s.l ? s.l.t + (s.decal || 0) : 0; };
  const ou = () => pos(temps0(), modeIci());
  const debut = (mode, p) => temps(mode).l.find(s => s.p === p).t + .01;

  const mot0 = (p, k) => mot(p, k);
  const mot = (p, k) => { const c = S().corr?.[p + ':' + k]; return c ? { ...PAGES[p].m[k], ar: c[0], fr: c[1], c: c[1] } : PAGES[p].m[k]; };
  /* vert en français seulement si le mot est vert en arabe */
  const vert = (p, k) => { const m = mot(p, k); return nouveaux().some(x => x.ar === m.ar) || a1(modeIci(), 'mots') && !su(m) || pris().has(m.ar); };
  /* le français d'une page : chaque morceau s'allume avec son mot arabe */
  const segs = (p, t) => t.split(/(\[[^\]]*\])/).map(x => { const m = x.match(/^\[(.*)\|(\d+)\]$/); return m ? `<i data-k="${m[2]}" class="${vert(p, +m[2]) ? 'v' : ''}">${esc(m[1])}</i>` : esc(x); }).join('');
  const dessous = o => {
    const mode = modeIci(), p = PAGES[o.p], tout = S().trad || o.v.deux || S().fr1 === o.p && ici() === 'lecteur', res = !tout && a1(mode, 'phrase') && inconnus(o.p);
    if (tout || res) return `<p class="stf ${res ? 'davance' : ''}">${segs(o.p, res ? p.res : p.fr)}</p>${o.v.deux ? `<p class="seulm">${ic('Repeat')}Il redit, en arabe seul</p>` : ''}`;
    return ici() === 'avance' && a1(mode, 'phrase') ? `<p class="stf tutsais">${ic('Check')}Tu connais tous ces mots</p>` : '';
  };
  /* l'origine du texte se lit quand on la demande : dans « Le reste » et sur la carte d'un mot, jamais au milieu de l'écran */
  const SORTES = { officiel: 'Texte officiel', auto: 'Automatique', melange: 'Mélangé' };
  const sorteT = () => { const l = S().l; if (!l) return ''; return l.tr ||= Object.keys(SORTES)[[...String(l.t0)].reduce((a, c) => a + c.charCodeAt(0), 0) % 3]; };
  const machine = (p, k) => { const t = sorteT(); return t === 'auto' || t === 'melange' && (p === 2 || p === 3 && k > 3 || p === 5 && k < 3); };
  const motsDe = o => { const n = nouveaux(), g = a1(modeIci(), 'mots'); return PAGES[o.p].m.map((_, k) => { const m = mot(o.p, k), c = o.p + ':' + k, s = S(); return `<button data-a="motp:${c}" class="${n.some(x => x.ar === m.ar) || g && !su(m) || pris().has(m.ar) ? 'foc' : ''} ${s.flou === c ? 'flou' : ''} ${s.mt?.p === o.p && s.mt.k === k ? 'choisi' : ''} ${k <= o.k ? 'lu1' : ''} ${k === o.k ? 'ici1' : ''}">${m.ar}${g && !su(m) ? `<small>${esc(m.c)}</small>` : ''}</button>`; }).join(' '); };
  const clePage = o => modeIci() + '/' + o.p;
  /* le mot touché : sa carte se pose au-dessus, le français reste à sa place */
  const carteMot = () => { const x = S().mt; if (!x) return ''; const m = mot(x.p, x.k), a = pris().has(m.ar), c = x.p + ':' + x.k;
    return `<div class="motd motb" style="left:${x.x || 0}px;top:${x.y || 0}px"><span>${esc(m.fr)}</span><button class="${a ? 'on' : ''}" data-a="motl:${c}" aria-label="${a ? 'Enlever de ta liste' : 'Ajouter à ta liste'}">${ic(a ? 'Check' : 'Plus')}</button><button data-a="dico:${c}" aria-label="Dictionnaire">${ic('OpenBook')}</button></div>`; };
  const place = () => { const s = S(), x = s.mt, st = q('#sta'), b = st?.querySelector('.stl .choisi'), c = st?.querySelector('.motb'); if (!x || !b || !c) return; const R = st.getBoundingClientRect(), r = b.getBoundingClientRect(), k = R.width / st.offsetWidth || 1, z = st.querySelector('.motz').getBoundingClientRect();
    x.x = Math.round(Math.max(0, Math.min(R.width - c.getBoundingClientRect().width, r.left + r.width / 2 - c.getBoundingClientRect().width / 2 - R.left)) / k + (R.left - z.left) / k); x.y = Math.round((r.bottom - z.top) / k - 2); c.style.left = x.x + 'px'; c.style.top = x.y + 'px'; };
  const enTete = () => { const s = S(), n = ici(); return `<div class="sthaut"><small class="exlab">Exemple</small>${n === 'lecteur' ? `<button data-a="redis">${ic('Repeat')}Redis</button>` : ''}${n === 'avance' ? '' : `<button class="tradb ${s.trad ? 'on' : ''}" data-a="trad" aria-pressed="${!!s.trad}">${s.trad ? ic('Check') : ''}Français</button>`}</div>`; };
  const dansSt = o => `${enTete()}<div class="stc ${a1(modeIci(), 'mots') ? 'glose' : ''}"><p class="ar stl" lang="ar" data-p="${clePage(o)}">${motsDe(o)}</p></div><div class="strad">${dessous(o)}</div><div class="motz" role="status">${carteMot()}</div>`;
  BLOC.st = () => { const o = ou(); requestAnimationFrame(() => { taille(); allume(ou()); }); return dansSt(o); };
  /* une page tient toujours en deux lignes : sinon l'écriture baisse un peu */
  /* « Texte plus grand » : ses lignes grandissent ensemble, trois lignes au plus quand le téléphone est debout */
  const TX = [.8, .9, 1, 1.12, 1.2], PX = [18, 22, 26, 30, 33], txi = () => S().tx ?? 2;
  /* la même taille pour toutes les phrases : la plus grande qui fait tenir chacune en deux lignes (tailles 1 et 2) */
  const deux = (l, px) => { const e = l.cloneNode(false); e.removeAttribute('data-p'); e.style.cssText = `position:absolute;visibility:hidden;left:0;right:0;height:auto;font-size:${px}px!important`; l.parentNode.append(e); let ok = true;
    for (const P of PAGES) { e.innerHTML = P.m.map(m => `<button>${m.ar}</button>`).join(' '); if (new Set([...e.children].map(b => b.offsetTop)).size > 2) { ok = false; break; } } e.remove(); return ok; };
  function taille() {
    const c = q('#sta .stc'), l = q('#sta .stl'), f = q('#sta .strad');
    /* Pause avec sous-titres : le savant prend seulement la place qui reste */
    if (ici() === 'ecoute') { const a = c?.closest('.app'), z = a?.querySelector('.zone'), r = a?.querySelector('.vsav.rondv'); if (!z || !r) return; r.style.width = r.style.height = r.style.display = ''; for (let i = 0; i < 3; i++) { const o = z.scrollHeight - z.clientHeight; if (o <= 1) break; const t = r.offsetHeight - o; if (t < 44) { r.style.display = 'none'; break; } r.style.width = r.style.height = t + 'px'; } return; }
    if (!c?.clientHeight) return; const n = ici() === 'avance' ? 2 : txi(), z = TX[n], large = c.closest('.app').offsetWidth > c.closest('.app').offsetHeight * 1.25, glose = c.classList.contains('glose');
    c.closest('.app').dataset.tx = Math.max(0, n - 3); for (const e of [c, l, f]) e.style.cssText = '';
    const app = c.closest('.app'), zone = app.querySelector('.zone'), rond = app.querySelector('.vsav.rondv'), bas = app.querySelector('.facons');
    const pose = y => { f.style.cssText = c.style.cssText = l.style.cssText = ''; f.style.setProperty('--z', y); if (!glose) { let px = Math.round(PX[n] * (innerHeight < 700 || large ? .86 : 1)); if (n <= 2) while (px > 18 && !deux(l, px)) px--; l.style.setProperty('font-size', px + 'px', 'important'); c.style.setProperty('--l', Math.round(px * 1.65) + 'px'); return; } if (y === 1) return; const h = parseFloat(getComputedStyle(c).getPropertyValue('--l')), u = parseFloat(getComputedStyle(l).fontSize); c.style.setProperty('--l', h * y + 'px'); if (n && !large && !glose && app.clientHeight >= 480) c.style.height = `calc(var(--l)*3)`; l.style.setProperty('font-size', u * y + 'px', 'important'); f.style.setProperty('--z', 1 + (y - 1) * .75); };
    /* jamais au point de pousser les boutons hors de l'écran : le savant se fait petit d'abord, puis le texte cède un peu */
    const trop = () => Math.max(app.classList.contains('enshort') ? [...app.querySelector('.vivant').children].reduce((a, e) => a + e.offsetHeight, 0) - zone.clientHeight : zone ? zone.scrollHeight - zone.clientHeight : 0, bas ? Math.ceil(f.getBoundingClientRect().bottom - bas.getBoundingClientRect().top) : 0);
    let y = z; pose(y); if (rond) { rond.style.width = rond.style.height = rond.style.display = ''; const mini = bas ? 76 : 92; for (let i = 0, o; i < 16 && (o = trop()) > 1 && rond.offsetHeight > mini; i++) rond.style.width = rond.style.height = Math.max(mini, rond.offsetHeight - Math.max(4, o)) + 'px'; }
  }
  const refait = () => { const e = q('#sta'); if (e) { e.innerHTML = dansSt(ou()); taille(); allume(ou()); } };
  function vient(e, h) { e.innerHTML = h; e.classList.remove('vient'); void e.offsetWidth; e.classList.add('vient'); }
  /* la phrase est écrite une seule fois : ensuite seules les couleurs changent, donc rien ne clignote */
  function allume(o) {
    const e = q('#sta'), l = e?.querySelector('.stl'); if (!l) return;
    [...l.children].forEach((b, k) => { b.classList.toggle('lu1', k <= o.k); b.classList.toggle('ici1', k === o.k); });
    e.querySelectorAll('.strad i[data-k]').forEach(b => { const k = +b.dataset.k; b.classList.toggle('dit1', o.bis || k <= o.k); b.classList.toggle('la1', !o.bis && k === o.k); });
    e.classList.toggle('arseul', o.seul);
  }
  BLOC.suit = () => {
    const e = q('#sta'), l = e?.querySelector('.stl'); if (!l) return; const o = ou();
    if (l.dataset.p !== clePage(o)) { if (S().fr1 !== o.p) S().fr1 = null; ferme(); l.dataset.p = clePage(o); e.classList.remove('arseul'); vient(l, motsDe(o)); taille(); vient(e.querySelector('.strad'), dessous(o)); }
    allume(o);
    if (ici() === 'lecteur') fete(o);
  };
  /* deux petites joies, une seule fois chacune, quand il a vraiment appris ces mots */
  const fete = o => { const s = S(), f = (s.fetes ||= new Set()), c = cleCours(s.l), appris = m => m.n && (s.connus.has(m.ar) || carteSue(m.ar));
    if (TOUS.every(su) && TOUS.some(appris)) { if (f.has(c)) return; f.add(c); (s.coursSus ||= new Set()).add(c); PAGES.forEach((_, i) => f.add(c + '/' + i)); return passe('bravoc', `<i>${ic('Star')}</i>Tout le cours`, 3200); }
    const m = PAGES[o.p].m; if (o.k < 0 || !m.every(su) || !m.some(appris) || f.has(c + '/' + o.p)) return; f.add(c + '/' + o.p); q('#sta .stc')?.classList.add('sue'); passe('bravop', `${ic('Check')}Toute la phrase`, 2000); };
  const passe = (cl, h, ms) => { const e = document.createElement('div'); e.className = cl; e.setAttribute('role', 'status'); e.innerHTML = h; (cl === 'bravop' ? q('#sta') : q('.vue')).append(e); setTimeout(() => { e.remove(); q('#sta .sue')?.classList.remove('sue'); }, ms); };
  /* toucher un mot = le vouloir dans sa liste. Le retirer ou le corriger : un toucher de plus, sur sa carte */
  let tMot = 0;
  const ferme = () => { const s = S(); if (!s.mt) return; s.mt = null; const z = q('#sta .motz'); if (z) z.innerHTML = ''; q('#sta .choisi')?.classList.remove('choisi');
    if (s.motPause) { s.motPause = false; if (ici() === 'avance') { if (s.av) s.av.joue = true; api.dessine(); } else api.joueFilm(); } };
  /* toucher ailleurs ferme la carte, et la vidéo repart */
  document.addEventListener('click', ev => { const s = S(); if (!s?.mt || s.feuille || !['lecteur', 'ecoute', 'avance'].includes(ici()) || ev.target.closest('.stl button,.motd,.feuille')) return; if (!ev.target.closest('button,a,input')) { ev.stopPropagation(); ev.preventDefault(); } ferme(); }, true);
  const veut = (m, oui) => { const s = S(); if (oui) { if (su(m) && m.n) { s.connus.delete(m.ar); if (carteSue(m.ar)) s.sus.delete(CARTES.findIndex(c => c.ar === m.ar)); oublis().add(m.ar); } pris().set(m.ar, m.fr); } else { pris().delete(m.ar); oublis().delete(m.ar); } };
  /* toucher un mot : son sens dessous, sans arrêter la leçon ; il s'efface seul */
  A.motp = (p, k) => { const s = S(), m = mot(+p, +k); if (s.mt && s.mt.p === +p && s.mt.k === +k) return ferme(); s.mt = { p: +p, k: +k }; if (s.flou !== p + ':' + k) veut(m, true); refait(); place(); q('#sta .motb')?.classList.add('arrive'); clearTimeout(tMot); tMot = setTimeout(ferme, 6000); };
  A.motl = (p, k) => { const m = mot(+p, +k); veut(m, !pris().has(m.ar)); refait(); place(); clearTimeout(tMot); tMot = setTimeout(ferme, 6000); };
  A.trad = () => { const s = S(); s.trad = !s.trad; s.feuille = null; api.dessine(); };
  F.maliste = () => { const l = [...pris()]; return `<h2>Ta liste</h2>${l.length ? `<div class="mlist">${l.map(([ar, fr], i) => `<div><b class="ar" lang="ar">${ar}</b><span>${esc(fr)}</span><button data-a="motoff:${i}" aria-label="Enlever ce mot">${ic('Close')}</button></div>`).join('')}</div><p>Ils reviendront dans tes cartes.</p>` : `<p>Touche un mot pendant la leçon : il vient ici.</p>`}`; };
  A.motoff = i => { const ar = [...pris().keys()][+i]; pris().delete(ar); oublis().delete(ar); api.dessine(); };
  /* une définition réelle, citée ; les autres attendent le dictionnaire que le propriétaire choisira */
  const DICO = { 'الْمَدْرَسَةِ': ['مَكَان الدَّرْس والتعليم', 'Le lieu où l’on étudie et où l’on enseigne.', 'al-Mu‘jam al-Wasît, 1/280'],
    'خُبْزًا': ['اسْم لما يصنع من الدَّقِيق المعجون المنضج بالنَّار', 'Le nom de ce qu’on fait avec de la farine pétrie puis cuite au feu.', 'al-Mu‘jam al-Wasît, 1/215'],
    'وَلَبَنًا': ['سَائل أَبيض يكون فِي إناث الْآدَمِيّين وَالْحَيَوَان', 'Un liquide blanc qui se trouve chez les femmes et les femelles des animaux.', 'al-Mu‘jam al-Wasît, 2/814'],
    'السُّوقِ': ['الْموضع الَّذِي يجلب إِلَيْهِ الْمَتَاع والسلع للْبيع والابتياع', 'Le lieu où l’on apporte les biens et les marchandises, pour vendre et acheter.', 'al-Mu‘jam al-Wasît, 1/464'] };
  A.dico = (p, k) => { const s = S(); s.mt = null; clearTimeout(tMot); if (s.l?.joue) api.pauseFilm(); if (s.av) s.av.joue = false; s.feuille = `dico/${p}:${k}`; api.dessine(); };
  F.dico = a => { const [p, k] = a.split(':'), m = mot(+p, +k), d = DICO[m.ar];
    return `<h2 class="ar" lang="ar">${m.ar}</h2><p class="dsens">${esc(m.fr)}</p>${d ? `<div class="dico"><small>En arabe</small><p class="ar" lang="ar">${d[0]}</p><small>Ce que ça veut dire (ma traduction)</small><p>${d[1]}</p><em>${d[2]}</em></div>` : '<p class="dico">Pas encore de dictionnaire pour ce mot. Essaie « école », « pain », « lait » ou « marché ».</p>'}<button class="discret" data-a="corr:${p}:${k}">Ce n’est pas le bon mot</button>`; };
  F.transc = () => { const t = sorteT(), n = PAGES.flatMap((P, p) => P.m.map((_, k) => machine(p, k))), a = Math.round(100 * n.filter(Boolean).length / n.length);
    return `<h2>D’où vient le texte</h2><div class="partt" role="img" aria-label="${100 - a} % du texte du site du savant"><i style="flex:${100 - a}"></i><i class="m" style="flex:${a}"></i></div><div class="legt">${a < 100 ? `<p><u></u><span><strong>${100 - a} % : texte du site du savant</strong><small>Rédigé, pas toujours mot pour mot.</small></span></p>` : ''}${a ? `<p><u class="m"></u><span><strong>${a} % : écrit en écoutant</strong><small>Il peut y avoir quelques erreurs.</small></span></p>` : ''}</div><p class="petitt">Maquette : exemple.</p>`; };
  A.taille = n => { S().tx = +n; api.dessine(); };
  const plusAvant = F.plus;
  F.plus = a => { const n = pris().size, tx = txi(), h = plusAvant(a), x = `<div class="taillet"><span>Taille</span><small>A</small><u class="crans"><s></s><s></s><s></s><s></s><s></s><input type="range" min="0" max="4" step="1" value="${tx}" aria-label="Taille des sous-titres" oninput="this.dispatchEvent(new CustomEvent('taille', { bubbles: true, detail: this.value }))"></u><b>A</b></div><button class="maliste ${S().amb ? 'on' : ''}" data-a="ambiance" aria-pressed="${!!S().amb}">${ic('Leaf')}Son d’ambiance : ${S().amb ? 'oui' : 'non'}</button>${n ? `<button class="maliste" data-a="feuille:maliste">${ic('Words')}Ta liste<b>${n}</b></button>` : ''}`, dou = `<div class="options2"><button data-a="floute" class="${S().floute ? 'on' : ''}" role="switch" aria-checked="${!!S().floute}">${ic('Eye')}Flouter le savant</button><button data-a="feuille:transc">${ic('Text')}D’où vient le texte</button></div>`, son = window.Fonds?.actif ? `<button data-a="feuille:sons">${ic('Leaf')}Sons de la nature</button>` : '', g = h.replace('<div class="petits3">', y => y + son), i = g.indexOf('</section>'); return i < 0 ? g + x + dou : g.slice(0, i) + x + g.slice(i) + dou; };
  document.addEventListener('taille', e => { S().tx = +e.detail; refait(); });
  /* un vent très léger, fabriqué dans le téléphone : éteint tant qu'on ne le demande pas */
  let vent = null;
  const souffle = () => { try { const C = window.AudioContext || window.webkitAudioContext, a = new C(), n = a.sampleRate * 6, b = a.createBuffer(1, n, a.sampleRate), d = b.getChannelData(0); let v = 0; for (let i = 0; i < n; i++) { v = (v + .02 * (Math.random() * 2 - 1)) / 1.02; d[i] = v * 3; }
      const src = a.createBufferSource(), f = a.createBiquadFilter(), g = a.createGain(), o = a.createOscillator(), og = a.createGain(); src.buffer = b; src.loop = true; f.type = 'lowpass'; f.frequency.value = 500; o.frequency.value = .09; og.gain.value = 220; o.connect(og).connect(f.frequency); g.gain.value = .07; src.connect(f).connect(g).connect(a.destination); src.start(); o.start(); return a; } catch { return null; } };
  A.ambiance = () => { const s = S(); s.amb = !s.amb; if (s.amb) vent ||= souffle(); vent?.[s.amb ? 'resume' : 'suspend'](); api.dessine(); };
  document.addEventListener('visibilitychange', () => vent?.[document.hidden || !S()?.amb ? 'suspend' : 'resume']());
  A.redis = () => { const s = S(), p = ou().p, n = s.redit?.p === p && Date.now() - s.redit.t < 30000 ? s.redit.n + 1 : 1; s.redit = { p, n, t: Date.now() };
    if (n === 3 && (s.l.s || s.l.vs)) { s.redit = null; return A.demander(); }
    recale(p); s.mt = null; let mot = 'Je redis';
    if (n === 2) { s.fr1 = p; PAGES[p].m.forEach((_, k) => { const m = mot0(p, k); if (m.n && !su(m)) veut(m, true); }); mot = 'En français. Ses mots vont dans tes cartes'; }
    if (!s.l.joue) { api.joueFilm(); api.dessine(); } else refait(); api.dire(mot); };
  A.floute = () => { const s = S(); s.floute = !s.floute; api.dessine(); };

  /* ---------- 3. l'écran « D'avance » : trois cases, gardées jusqu'à ce qu'on les décoche ---------- */
  const FACONS = {
    phrase: ['Le résumé', 'Text', 'Le résumé pendant qu’il respire'],
    mots: ['Tes mots', 'Words', 'tes mots sous l’arabe'],
    redit: ['Il redit', 'Repeat', 'les phrases dures deux fois : avec le français, puis l’arabe seul'] };
  const cles = m => Object.keys(FACONS).filter(k => a1(m || '', k));
  const ditFacons = m => { const l = cles(m).map(k => FACONS[k][2]); if (!l.length) return 'Rien de coché : tu écoutes, simplement.'; const x = l.length > 1 ? l.slice(0, -1).join(', ') + ' et ' + l.at(-1) : l[0]; return x[0].toUpperCase() + x.slice(1) + '.'; };
  const trente = m => Math.round(30 * temps(m).tot / temps('').tot);
  /* une voix arabe déjà dans le téléphone, si elle y est : rien ne passe par Internet */
  const synth = window.speechSynthesis, voixAr = () => { try { return synth?.getVoices().find(v => /^ar/i.test(v.lang) && v.localService !== false); } catch { return null; } };
  const tais = () => { try { synth?.cancel(); } catch { /* sans voix */ } };
  const dit = (txt, fin) => { const v = voixAr(); if (!v) return false; const u = new SpeechSynthesisUtterance(txt); u.voice = v; u.lang = v.lang; u.rate = .85; u.onend = () => fin(true); u.onerror = () => fin(false); tais(); synth.speak(u); return true; };
  synth?.getVoices();
  document.addEventListener('visibilitychange', () => { if (document.hidden) tais(); });
  const pret = m => { const s = S(); s.lignes = null; s.av = { m, t: debut(m, 4), joue: true, son: s.av?.son ?? true, dit: -1, ech: 1, reprend: s.av?.reprend }; };
  A.avance = () => { const s = S(), r = s.l?.joue; s.feuille = null; if (r) api.pauseFilm(); s.mt = null; if (!s.aideVue) { s.aideVue = true; s.aide ||= 'phrase+mots'; } pret(s.aide ?? 'phrase'); s.av.reprend = r; api.aller({ n: 'avance' }); };
  A.facon = k => { const s = S(), a = s.av, l = s.l ? ou0() : 0, p = pos(a.t, a.m).p; tais(); s.aide = Object.keys(FACONS).filter(x => a1(a.m, x) !== (x === k)).join('+'); Object.assign(a, { m: s.aide, t: debut(s.aide, p), dit: -1, parle: false, joue: true }); recale(l); api.dessine(); };
  /* changer de façon garde la même phrase dans la leçon */
  const ou0 = () => { const s = S(); return pos(s.l.t + (s.decal || 0), s.aide ?? 'phrase').p; }, recale = p => { const s = S(); if (s.l) s.decal = debut(s.aide ?? 'phrase', p) - s.l.t % temps(s.aide ?? 'phrase').tot; };
  A.avjoue = () => { const a = S().av; a.joue = !a.joue; if (!a.joue) { tais(); a.dit = -1; a.t = Math.max(0, pos(a.t, a.m).s.t + .01); } api.dessine(); };
  /* haut-parleur barré : le toucher essaie de mettre la voix, et le dit s'il n'y en a pas */
  A.avson = () => { const a = S().av, coupe = !(a.son && voixAr()); tais(); a.dit = -1; a.son = coupe && !!voixAr(); api.dessine(); if (coupe && !a.son) api.dire('Pas de voix arabe dans ce téléphone'); };
  const retourAvant = A.retour;
  A.retour = (...x) => { const s = S(); if (ici() !== 'avance') return retourAvant(...x); tais(); s.mt = null; s.feuille = null; s.pile.pop(); if (!s.pile.length) s.pile = [{ n: 'jour' }]; if (s.av?.reprend && ici() === 'lecteur') api.joueFilm(); api.dessine(false); };
  E.avance = () => { const s = S(); if (!s.av) { s.aide ??= 'phrase+mots'; pret(s.aide); } const a = s.av, son = a.son && voixAr(); NOMV.avance = 'D’avance' + cles(a.m).map(k => ', ' + FACONS[k][0]).join('');
    return { scene: 'mer', type: 'plein', cl: 'viv avancee', seul: 1, corps: `<div class="vivant"><header class="tete">${bt('retour', 'Down', 'Retour')}<h1>D’avance</h1>${bt('avson', son ? 'Sound' : 'Muet', son ? 'Couper la voix' : 'Mettre la voix')}</header>
      <div class="vmil"><button class="nuv" data-a="avjoue" aria-label="${a.joue ? 'Pause' : 'Lecture'}">${BLOC.voix(true)}${a.joue ? '' : `<em>${ic('PlayFilled')}</em>`}</button><div class="st" id="sta">${BLOC.st()}</div></div>
      <div class="facons"><div role="group" aria-label="Ce qui t’aide">${Object.entries(FACONS).map(([k, f]) => { const on = a1(a.m, k); return `<button data-a="facon:${k}" class="${on ? 'on' : ''}" role="checkbox" aria-checked="${on}"><u>${on ? ic('Check') : ''}</u>${ic(f[1])}<b>${f[0]}</b><small>${trente(k) > 30 ? trente(k) > 50 ? 'Presque × 2' : `+ ${trente(k) - 30} min sur 30` : 'Même durée'}</small></button>`; }).join('')}</div><p>${ditFacons(a.m)}</p><button class="plein" data-a="retour">${ic('Check')}Garder pour mes leçons</button></div></div>` }; };
  TICK.push((dt, n) => {
    const s = S(), a = s.av; if (n !== 'avance' || !a) return;
    if (a.joue && !s.feuille) {
      const o = pos(a.t, a.m), cle = o.i;
      if (a.son && !o.avant && a.dit !== cle && a.t % temps(a.m).tot >= o.s.v - .05 && o.k < 1 && voixAr()) {
        a.dit = cle; a.parle = true; a.de = performance.now(); const att = o.s.f - o.s.v;
        if (!dit(PAGES[o.s.p].m.map((_, k) => mot(o.s.p, k).ar).join(' '), ok => { if (S() !== s || s.av !== a || a.dit !== cle) return; a.parle = false; if (ok) { a.ech = Math.min(2.5, Math.max(.4, (performance.now() - a.de) / 1000 / att)); a.t += Math.max(0, o.s.f - pos(a.t, a.m).T); } else a.son = false; })) a.parle = false;
      }
      if (a.parle) { const x = pos(a.t, a.m); a.t += Math.min(dt / a.ech, Math.max(0, o.s.f - .06 - x.T)); if (performance.now() - a.de > 20000) a.parle = false; } else a.t += dt;
    }
    BLOC.suit();
  });

  /* ---------- 4. la voix autour du savant : un liquide doux ---------- */
  const parole = t => Math.max(0, Math.min(1, 1.5 * Math.sin(t * .95) + 1.15)) * (.42 + .3 * Math.sin(t * 9.1) + .28 * Math.sin(t * 14.7 + 1.3 * Math.sin(t * 2.1)));
  let niv = 0, image = 0, dernierT = -1, quand = 0, dernierS = null;
  /* simulé d'après les mots ; une vraie version lit le volume du son, quand elle y a droit */
  function force(ms) {
    if (!joue()) return 0; if (!['lecteur', 'ecoute', 'avance'].includes(ici())) return parole(ms / 1000);
    const t = temps0(); if (t !== dernierT) { dernierT = t; quand = ms; }
    const o = pos(t + Math.min(.22, (ms - quand) / 1000), modeIci()); if (!o.parle) return .03;
    return .22 + .78 * Math.exp(-(((o.x - .38) / .3) ** 2)) * (.82 + .18 * Math.sin(ms / 47));
  }
  /* les fréquences de la voix, en rond autour du savant : elles montent et descendent avec lui, les deux côtés en miroir */
  const NB = 36, haut = new Float32Array(NB); let onde = 0;
  function voix(ms) {
    requestAnimationFrame(voix); if (document.hidden) return; if (window.Fonds?.actif) { q('canvas.survol')?.remove(); if (S()?.l && ['lecteur', 'ecoute', 'avance'].includes(ici()) && joue()) window.Fonds.voix(ou().parle); } else paysage(ms);
    const c = q('canvas.vr'); if (!c?.clientWidth || ms - image < 15) return; const d = Math.min(.05, (ms - image) / 1000), dt = d * 60; image = ms;
    const v = calme ? .3 : force(ms); niv += (v - niv) * Math.min(1, (v > niv ? .2 : .07) * dt); if (!calme) onde += d; else if (dernierS === c) return; dernierS = c;
    const L = c.clientWidth, D = Math.min(2, devicePixelRatio || 1); if (c.width !== Math.round(L * D)) c.width = c.height = Math.round(L * D);
    const g = c.getContext('2d'), m = L / 2, r = L * .31, max = L * .17;
    g.setTransform(D, 0, 0, D, 0, 0); g.clearRect(0, 0, L, L); g.lineCap = 'round'; g.lineWidth = Math.max(2, L * .016);
    for (let k = 0; k < NB; k++) {
      const forme = .25 + .75 * bruit(k * .42 + onde * 2.3) * (1 - .35 * k / NB), vise = niv * forme; haut[k] += (vise - haut[k]) * Math.min(1, .25 * dt);
      const l = 1 + max * haut[k];
      for (const sens of [1, -1]) { const a = Math.PI / 2 + sens * (k + .5) * Math.PI / NB, x = Math.cos(a), y = Math.sin(a); g.strokeStyle = `rgba(255,214,140,${.45 + .5 * haut[k]})`; g.beginPath(); g.moveTo(m + x * r, m + y * r); g.lineTo(m + x * (r + l), m + y * (r + l)); g.stroke(); }
    }
    c.parentNode.style.setProperty('--v', niv.toFixed(2));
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
    const s = S(), t = ev.target;
    if (!s.large) { if (t.closest('button,a,input,.motd,.pistel,.feuille,.bulles,.propl,.duo,.expl,.visu')) return; ev.stopPropagation(); ev.preventDefault(); if (s.mt) return ferme();
      const R = api.boite.getBoundingClientRect(), c = (ev.clientX - R.left) / R.width < .5 ? -1 : 1, n = performance.now(), deux = n - tapA < 300 && c === coteA;
      tapA = deux ? 0 : n; coteA = c; if (!deux) saut = 0; s.l.joue ? api.pauseFilm() : api.joueFilm(); api.dessine(); if (deux) saute(c); return; }
    if (t.closest('.stl button,.motd,.sthaut button,.notif,.bulles,.propl,.duo,.expl,.visu')) return void attend();
    const cache = s.nu; if (!cache && t.closest('button,a,input')) return void attend();
    ev.stopPropagation(); ev.preventDefault();
    const r = api.boite.getBoundingClientRect(), l = q('.app.large'), x = l ? (ev.clientY - r.top) / r.height : (ev.clientX - r.left) / r.width, cote = x < .5 ? -1 : 1, m = performance.now();
    clearTimeout(tTap); if (m - tapA < 330 && cote === coteA) { tapA = m; saute(cote); if (peutNu()) { clearTimeout(tNu); nu(true); } else attend(); return; }
    tapA = m; coteA = cote; saut = 0; tTap = setTimeout(() => { if (cache) montre(); else if (peutNu()) nu(true); }, 340);
  }
  const grandAvant = A.large;
  A.large = (...x) => { const s = S(); if (!s.large && ici() === 'lecteur' && s.l?.joue) { s.feuille = null; s.nu = true; clearTimeout(tNu); } return grandAvant(...x); };
  const lecteurNu = E.lecteur;
  E.lecteur = v => { const b = api.boite, s = S(); b.classList.toggle('floute', !!s.floute); if (!b.dataset.nu) { b.dataset.nu = 1; b.addEventListener('click', touche, true); b.addEventListener('focusin', ev => { if (S()?.nu && ev.target.matches?.(':focus-visible')) montre(); }); }
    const r = lecteurNu(v); if (!s.large || s.nu && !peutNu()) s.nu = false; if (!s.large) r.cl += ' enshort' + (s.l.joue ? '' : ' enpause'); else if (!s.nu) attend(); r.cl += s.nu ? ' nu' : ''; return r; };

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
    if (!S().large) { const pts = r.corps.match(/<button[^>]*data-a="feuille:plus"[^>]*>[^]*?<\/button>/)?.[0]; if (pts) r.corps = r.corps.replace(pts, '').replace('<div class="vbas">', `<div class="vbas"><span class="pts">${pts}</span>`); if (!l.joue) r.corps = r.corps.replace('<div class="vmil">', `<div class="vmil"><i class="gplay">${ic('PlayFilled')}</i>`); }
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
  A.corr = (p, k) => { const s = S(); s.mt = null; clearTimeout(tMot); if (s.l?.joue) { api.pauseFilm(); s.corrR = true; } if (ici() === 'avance') { tais(); s.av.joue = false; } s.feuille = `corr/${p}:${k}`; api.dessine(); };
  A.corrcarte = k => { S().feuille = `corr/c:${k}`; api.dessine(); };
  F.corr = a => { const [p, k] = a.split(':'), s = S(), w = p === 'c' ? s.corrC?.[k] || CARTES[k].ar : mot(+p, +k).ar, l = choixDe(w, s.flou === a && s.vrais);
    s.corrL = l; return `<h2>Tu entends quel mot ?</h2><button class="reecoute gdson" data-a="corrson" aria-label="Réécouter ce mot">${ic('Sound')}</button><div class="corrs">${l.map((x, i) => `<button class="ar" lang="ar" data-a="corrige:${a}:${i}">${x}${i ? '' : '<small>écrit maintenant</small>'}</button>`).join('')}</div><button class="discret" data-a="corraucun">Aucun des trois</button>`; };
  A.corrson = () => { if (!dit(S().vrais && S().feuille === 'corr/' + S().flou ? S().vrais[0] : S().corrL[0], () => {})) api.dire('Le mot, deux fois. Maquette, sans son'); };
  const finCorr = x => { const s = S(), r = s.corrR; s.corrR = false; s.feuille = null; if (r) api.joueFilm(); api.dessine(); refait(); api.dire(x); };
  A.corrige = (p, k, i) => { const s = S(), w = s.corrL[+i], bon = s.flou === p + ':' + k && s.sens?.[w]; if (!+i) return finCorr('C’est noté, il est juste'); if (p === 'c') (s.corrC ||= {})[k] = w; else (s.corr ||= {})[p + ':' + k] = [w, bon || 'sens à venir']; if (s.flou === p + ':' + k) s.flou = null; finCorr('Corrigé. Merci'); };
  A.corraucun = () => finCorr('Merci, on le réécoute');
  const cartesAvant = E.cartes;
  E.cartes = v => { const r = cartesAvant(v), s = S(), k = s.file?.[0], c = CARTES[k]; if (!s.file?.length || c.t !== 'mot') return r; if (s.dos && r.pied) r.pied = r.pied.replace('</span></div>', `${bt('corrcarte:' + k, 'Pen', 'Ce n’est pas le bon mot', 'corrb')}</span></div>`); const w = s.corrC?.[k]; if (w) r.corps = r.corps.replaceAll(c.ar, w).replace(/(<p class="sens[^>]*>)[^<]*/, '$1sens à venir'); return r; };

  Object.assign(NOMV, { avance: 'D’avance' }); Object.assign(NOMF, { corr: 'Corriger un mot', dico: 'Dictionnaire', maliste: 'Ta liste', transc: 'D’où vient le texte' });

  const montee = E.sentier;
  E.sentier = v => { const r = montee(v), s = api.sen(S().mon), f = S().faits[s.id] || 0, n = s.pas.length, reste = n - f;
    r.corps = r.corps.replace('<div class="montee"', `<div class="cap"><div>${s.pas.map((_, j) => `<i class="${j < f ? 'ok' : j === f ? 'ici' : ''}"></i>`).join('')}</div><b>${reste ? `Encore ${reste} ${reste > 1 ? 'étapes' : 'étape'} jusqu’au sommet` : 'Tu es au sommet'}</b></div><div class="montee"`); r.cl += ' beau'; return r; };

  /* ---------- démonstrations ---------- */
  const lance = (p = 0, k = 0, joue = true) => { const s = S(); s.lignes = null; const L = temps(s.aide ?? 'phrase'), x = L.l.find(z => z.p === p); s.l = { joue, ...leconFilm('fond', 2) }; s.l.t = 8 * L.tot + x.D[k] + .02; s.son = 'film'; s.pile.push({ n: 'lecteur' }); };
  const plusTard = (f, ms) => { const s = S(); setTimeout(() => { if (S() === s) f(); }, ms); };
  DEMO.davance = ['', () => { const s = S(); s.aide = 'phrase+mots'; s.aideVue = true; lance(4, 0, false); pret(s.aide); s.av.reprend = true; s.pile.push({ n: 'avance' }); }];
  DEMO.lecaides = ['', () => { S().aide = 'phrase+mots'; S().aideVue = true; lance(4, 0); }];
  DEMO.redit = ['', () => { S().aide = 'redit'; S().aideVue = true; lance(3, 0); }];
  DEMO.liquide = ['', () => { lance(0, 0); S().l.im = 'mer'; }];
  DEMO.maliste = ['', () => { S().trad = true; lance(4, 3); S().l.im = 'lac'; plusTard(() => A.motp('4', '3'), 900); }];
  DEMO.transc = ['', () => { lance(2, 0); S().l.tr = 'melange'; plusTard(() => { S().feuille = 'transc'; api.dessine(); }, 1800); }];
  DEMO.grandtexte = ['', () => { S().tx = 4; lance(3, 0); }];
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
  { v: 18, k: 'davance', nom: 'Le résumé, en or', i: 'Next', im: 'mer', d: 'On voit tout de suite qu’on est dans le résumé.' },
  { v: 16, k: 'lecaides', nom: 'Le résumé et tes mots', i: 'Text', im: 'lac', d: 'Le résumé pendant qu’il respire, tes mots dessous. Les deux s’allument ensemble.' },
  { v: 16, k: 'redit', nom: 'Il redit, en arabe seul', i: 'Repeat', im: 'monts', d: 'D’abord avec le français. Puis il s’efface : tu ne lis que l’arabe.' },
  { v: 18, k: 'liquide', nom: 'La leçon comme un short', i: 'Wave', im: 'mer', d: 'Touche : pause. Deux fois à gauche ou à droite : 15 s.' },
  { v: 18, k: 'maliste', nom: 'Un mot, d’un toucher', i: 'Words', im: 'lac', d: 'Le sens juste dessous. La leçon continue.' },
  { v: 17, k: 'stpause', nom: 'Pause, avec − 15', i: 'Tasse', im: 'eau', d: 'Reculer de 15 secondes est revenu. Le cœur est près du titre.' },
  { v: 16, k: 'grandtexte', nom: 'Texte plus grand', i: 'Text', im: 'monts', d: 'Trois tailles, dans « … ». Marche aussi à l’horizontal.' },
  { v: 17, k: 'transc', nom: 'Qui a écrit ce texte ?', i: 'Verified', im: 'plume', d: 'Dans « Le reste », quand tu veux le savoir.' },
  { v: 15, k: 'deuxlignes', nom: 'Deux lignes, rien ne bouge', i: 'Text', im: 'dunes', d: 'Les mots gris s’allument. « Français » le montre, et il reste.' },
  { v: 15, k: 'nue', nom: 'L’écran tout propre', i: 'Eye', im: 'lac', d: 'Tout part seul. Un toucher le ramène, deux à droite avancent.' },
  { v: 15, k: 'tourne', nom: 'Grand écran', i: 'Large', im: 'mer', d: 'Proposé cinq secondes quand ton téléphone tourne.' },
  { v: 15, k: 'plus', nom: 'Le reste, bien rangé', i: 'Points', im: 'pierres', d: 'Comprendre, regarder, partager : va droit à ta ligne.' },
  { v: 15, k: 'corrige', nom: 'Corriger un mot', i: 'Pen', im: 'plume', d: 'Le mot souligné est faux : touche-le, puis « Corriger ».' },
  { v: 15, k: 'fixe', nom: 'Vidéo à image fixe', i: 'Image', im: 'livres', d: 'Notre visuel à la place. L’image d’origine reste à un toucher.' } );
