/* Lot A « apprendre » : savant et voix, mots, test d'arabe, étape finie, sentier qui se débloque, question du soir */
(window.LOTS = window.LOTS || []).push(api => {
  const { E, F, A, DEMO, TICK, NOMV, NOMF, ic, esc, nb, img, min, bt, moi, sen, ici, GENS, CARTES, SENTIERS, leconFilm, BLOC, tete } = api;
  const S = () => api.S, q = s => api.boite?.querySelector(s);
  const complet = s => (S().faits[s.id] || 0) >= s.pas.length;
  const eclats = n => `<span class="eclats" aria-hidden="true">${Array.from({ length: n }, (_, i) => `<i style="--a:${Math.round(i * 360 / n + (i % 3) * 7)}deg;--r:${96 + (i * 37) % 52}px;--t:${(i % 5) * .05}s"></i>`).join('')}</span>`;
  const cadenas = (c = '') => `<svg class="ic cad ${c}" viewBox="0 0 24 24" aria-hidden="true"><path class="anse" d="M8 11V8a4 4 0 0 1 8 0v3"/><rect x="5.5" y="11" width="13" height="9.5" rx="2.6"/></svg>`;

  /* ---------- 1. le savant dans un rond net, sa voix tout autour ---------- */
  const N = 60, barres = new Float32Array(N); let derniereImage = 0;
  const calme = matchMedia('(prefers-reduced-motion:reduce)').matches;
  /* une parole simulée : des syllabes, des respirations. Une vraie version lit le volume réel du son */
  const parole = t => { const souffle = Math.max(0, Math.min(1, 1.5 * Math.sin(t * .95) + 1.15)); return souffle * (.42 + .3 * Math.sin(t * 9.1) + .28 * Math.sin(t * 14.7 + 1.3 * Math.sin(t * 2.1))); };
  function voix(ms) {
    requestAnimationFrame(voix);
    if (ms - derniereImage < 30 || document.hidden) return; derniereImage = ms;
    const c = q('canvas.vr'); if (!c || !c.clientWidth) return;
    const L = c.clientWidth, D = 2, va = S().l?.joue && !calme, t = ms / 1000, e = va ? Math.max(.08, parole(t)) : 0;
    if (c.width !== L * D) c.width = c.height = L * D;
    const g = c.getContext('2d'), m = L / 2, r = m * .6, h = m - r - 3;
    g.setTransform(D, 0, 0, D, 0, 0); g.clearRect(0, 0, L, L); g.lineCap = 'round'; g.lineWidth = Math.max(2, L / 62);
    for (let i = 0; i < N; i++) {
      const k = Math.abs(i - N / 2) / (N / 2), v = va ? e * (.35 + .65 * Math.abs(Math.sin(k * 11 + t * 3.1) * Math.cos(k * 5 - t * 1.7))) : calme ? .2 + .3 * Math.abs(Math.sin(k * 11)) : .05;
      barres[i] += (v - barres[i]) * (v > barres[i] ? .55 : .2);
      const a = i / N * Math.PI * 2 - Math.PI / 2, x = Math.cos(a), y = Math.sin(a), l = 2 + barres[i] * h;
      g.strokeStyle = `rgba(243,200,120,${(.4 + .6 * Math.min(1, barres[i] * 1.6)).toFixed(2)})`; g.beginPath(); g.moveTo(m + x * r, m + y * r); g.lineTo(m + x * (r + l), m + y * (r + l)); g.stroke();
    }
    c.parentNode.style.setProperty('--v', barres[N >> 2].toFixed(2));
  }
  requestAnimationFrame(voix);
  BLOC.voix = portrait => `<div class="vsav rondv"><canvas class="vr grandes ${S().l.joue ? 'va' : ''}" aria-hidden="true"></canvas>${portrait ? `<i class="portr" ${img('fawzan')}></i>` : `<i class="sansp">${ic('Sound')}</i>`}</div>`;

  /* ---------- 2. les sous-titres : deux lignes au plus, qui suivent la voix ; un seul mot nouveau, parmi les plus fréquents ---------- */
  /* phrases d'exemple, longues et sans ponctuation comme un vrai cours. Un mot : [arabe, sens, fréquence (1 très courant, 3 moins, 0 petit mot, 9 rare : jamais proposé), le mot dans la traduction s'il diffère]. Un groupe : [mots, traduction] */
  const PHR = [
    [[[['ذَهَبَ', 'il est allé', 1, 'est allé'], ['الطَّالِبُ', 'l’élève', 1, 'L’élève'], ['فِي', 'dans', 0], ['الصَّبَاحِ', 'le matin', 1], ['إِلَى', 'à', 0], ['الْمَدْرَسَةِ', 'l’école', 1]], 'L’élève est allé le matin à l’école'],
      [[['وَمَعَهُ', 'et avec lui', 0], ['كِتَابٌ', 'un livre', 1], ['وَدَفْتَرٌ', 'et un cahier', 2, 'un cahier'], ['جَدِيدٌ', 'nouveau', 2, 'neuf']], 'avec un livre et un cahier neuf'],
      [[['ثُمَّ', 'puis', 0], ['جَلَسَ', 'il s’est assis', 2, 's’est assis'], ['مَعَ', 'avec', 0], ['أَصْدِقَائِهِ', 'ses amis', 2]], 'puis il s’est assis avec ses amis'],
      [[['وَقَرَأَ', 'et il a lu', 1, 'a lu'], ['الدَّرْسَ', 'la leçon', 1], ['وَكَتَبَ', 'et il a écrit', 1, 'écrit'], ['مَا', 'ce que', 0], ['فَهِمَ', 'il a compris', 2], ['مِنْهُ', 'de cela', 0]], 'et il a lu la leçon et écrit ce qu’il a compris'],
      [[['وَبَعْدَ', 'et après', 0], ['ذٰلِكَ', 'cela', 0], ['رَجَعَ', 'il est rentré', 2], ['إِلَى', 'à', 0], ['الْبَيْتِ', 'la maison', 1]], 'ensuite il est rentré à la maison'],
      [[['وَأَخْبَرَ', 'et il a raconté', 3, 'a raconté'], ['أَبَاهُ', 'son père', 1], ['بِمَا', 'ce que', 0], ['تَعَلَّمَ', 'il a appris', 2]], 'et il a raconté à son père ce qu’il a appris']],
    [[[['اِشْتَرَى', 'il a acheté', 2, 'a acheté'], ['الرَّجُلُ', 'l’homme', 1, 'L’homme'], ['خُبْزًا', 'du pain', 2], ['وَلَبَنًا', 'et du lait', 2, 'du lait'], ['مِنَ', 'de', 0], ['السُّوقِ', 'le marché', 2, 'au marché']], 'L’homme a acheté du pain et du lait au marché'],
      [[['وَوَضَعَهُمَا', 'et il les a mis', 3, 'les a mis'], ['فِي', 'dans', 0], ['زَنْبِيلٍ', 'un panier', 9]], 'et il les a mis dans un panier'],
      [[['ثُمَّ', 'puis', 0], ['حَمَلَهُمَا', 'il les a portés', 3], ['إِلَى', 'à', 0], ['بَيْتِ', 'la maison', 1], ['جَارِهِ', 'son voisin', 2], ['الْمَرِيضِ', 'malade', 2]], 'puis il les a portés à la maison de son voisin malade'],
      [[['وَسَأَلَهُ', 'et il lui a demandé', 2, 'lui a demandé'], ['عَنْ', 'à propos de', 0], ['حَالِهِ', 'son état', 3, 'comment il allait']], 'et il lui a demandé comment il allait'],
      [[['وَجَلَسَ', 'et il est resté assis', 2, 'est resté'], ['عِنْدَهُ', 'chez lui', 0], ['سَاعَةً', 'une heure', 1]], 'et il est resté une heure avec lui']]];
  const MOTS = PHR.map(p => p.flatMap(([l], g) => l.map(m => ({ ar: m[0], fr: m[1], n: m[2], d: m[3] || m[1], g })))), TOUS = MOTS.flat().filter(m => m.n);
  const PARVIDEO = 3, dureeMot = m => .34 + m.ar.replace(/[\u064b-\u0670]/g, '').length * .07;
  const DEBUTS = MOTS.map(p => { let t = 0; return p.map(m => { const d = t; t += dureeMot(m); return d; }).concat(t + .9); }), DUREES = DEBUTS.map(d => d.at(-1)), TOUR = DUREES.reduce((a, b) => a + b, 0);
  /* son niveau vient du test : les mots les plus courants sont tenus pour connus, et jamais montrés */
  const niveau = () => { const a = S().arabe; return a ? a.niv >= 5 ? 3 : a.niv >= 3 ? 2 : a.niv >= 1 ? 1 : 0 : 1; };
  const carteSue = w => CARTES.some((c, k) => c.ar === w && S().sus.has(k)), oublis = () => (S().oublis ||= new Set());
  const su = m => !m.n || S().connus.has(m.ar) || carteSue(m.ar) || m.n <= niveau() && !oublis().has(m.ar);
  const tousSus = () => TOUS.every(su), cleCours = l => l.s ? l.s + ':' + l.i : l.t0, pris = () => (S().pris ||= new Set());
  /* quelques mots par vidéo : les plus fréquents qu'il ne connaît pas, un seul par groupe de mots */
  const nouveaux = () => { const vus = new Set(), l = []; MOTS.forEach((p, i) => { for (let g = 0; g < PHR[i].length; g++) { const m = p.filter(x => x.g === g && x.n < 9 && !su(x) && !vus.has(x.ar)).sort((a, b) => a.n - b.n)[0]; if (m) { vus.add(m.ar); l.push(m); } } }); return l.sort((a, b) => a.n - b.n).slice(0, PARVIDEO); };
  const ou = () => { let t = S().l.t % TOUR, i = 0; while (t >= DUREES[i] && i < PHR.length - 1) t -= DUREES[i++]; let k = 0; while (k < MOTS[i].length - 1 && t >= DEBUTS[i][k + 1]) k++; return { i, k, g: MOTS[i][k].g }; };
  const mot = (i, k) => MOTS[i][k];
  function trad(o) {
    const x = S().mt; if (x && x.i === o.i) { const m = mot(x.i, x.k); return `<div class="motd" data-mt="1"><b class="ar" lang="ar">${m.ar}</b><span>${m.fr}</span>${m.n === 9 ? '<small>mot rare</small>' : m.n && !su(m) ? `<button data-a="connu" aria-label="Je connais déjà ce mot">${ic('Check')}</button>` : ''}</div>`; }
    if (S().sansTrad) return '';
    const [, fr] = PHR[o.i][o.g], n = nouveaux().find(m => MOTS[o.i].includes(m) && m.g === o.g); return `<p class="stf">${n ? esc(fr).replace(esc(n.d), '<span class="neuf">$&</span>') : esc(fr)}</p>`;
  }
  BLOC.st = () => { const o = ou(), n = nouveaux(); S().stA = o.i; S().stG = o.g + (S().mt ? 'm' : ''); 
    return `<small class="exlab">Exemple</small><div class="stc"><p class="ar stl" lang="ar">${MOTS[o.i].map((m, k) => `<button data-a="motp:${o.i}:${k}" class="${n.includes(m) ? 'foc' : ''} ${k < o.k ? 'lu1' : k === o.k ? 'lu1 ici1' : ''}">${m.ar}</button>`).join(' ')}</p></div><div class="strad">${trad(o)}</div>`; };
  const refait = () => { const e = q('#sta'); if (e) { e.innerHTML = BLOC.st(); place(true); } };
  /* la ligne qu'on entend et la suivante : le texte monte doucement, jamais plus de deux lignes */
  const place = direct => { const l = q('#sta .stl'), o = ou(), b = l?.children[o.k]; if (!b) return; const h = b.offsetHeight, max = Math.max(0, l.offsetHeight - 2 * h), y = Math.min(max, Math.max(0, b.offsetTop - l.children[0].offsetTop)); l.classList.toggle('va', !direct); l.style.transform = `translateY(${-y}px)`; };
  BLOC.suit = () => {
    const e = q('#sta'); if (!e) return; const s = S(), o = ou();
    if (o.i !== s.stA) { s.mt = null; refait(); e.classList.remove('entre2'); void e.offsetWidth; e.classList.add('entre2'); }
    else { [...e.querySelectorAll('.stl button')].forEach((b, k) => { b.classList.toggle('lu1', k <= o.k); b.classList.toggle('ici1', k === o.k); }); place(!e.dataset.pose); }
    e.dataset.pose = 1;
    if (s.mt && performance.now() > s.mt.fin) s.mt = null;
    const g = o.g + (s.mt ? 'm' : ''); if (g !== s.stG) { s.stG = g; const r = e.querySelector('.strad'); r.innerHTML = trad(o); r.classList.remove('entre2'); void r.offsetWidth; r.classList.add('entre2'); }
    fete(o);
  };
  /* deux petites joies, chacune une seule fois, qui partent seules et ne touchent pas au texte : une lueur sur la phrase, une étoile en haut pour le cours */
  const fete = o => { const s = S(), f = (s.fetes ||= new Set()), c = cleCours(s.l);
    if (tousSus()) { if (f.has(c)) return; f.add(c); (s.coursSus ||= new Set()).add(c); MOTS.forEach((_, i) => f.add(c + '/' + i)); return passe('bravoc', `<i>${ic('Star')}</i>Tout le cours`, 3200); }
    if (!MOTS[o.i].every(su) || f.has(c + '/' + o.i)) return; f.add(c + '/' + o.i); q('#sta .stc')?.classList.add('sue'); passe('bravop', `${ic('Check')}Toute la phrase`, 2000); };
  const passe = (cl, h, ms) => { const a = q('.vue'), e = document.createElement('div'); e.className = cl; e.setAttribute('role', 'status'); e.innerHTML = h; (cl === 'bravop' ? q('#sta') : a).append(e); setTimeout(() => { e.remove(); q('#sta .sue')?.classList.remove('sue'); }, ms); };
  /* toucher un mot : son sens à la place de la traduction, puis il s'en va. Un mot qu'il croyait connaître revient en carte */
  A.motp = (i, k) => { const s = S(), m = mot(+i, +k); s.mt = { i: +i, k: +k, fin: performance.now() + 6000 }; if (m.n && m.n < 9) { if (su(m)) { s.connus.delete(m.ar); if (carteSue(m.ar)) s.sus.delete(CARTES.findIndex(c => c.ar === m.ar)); oublis().add(m.ar); } pris().add(m.ar); } refait(); };
  A.connu = () => { const s = S(), x = s.mt; if (!x) return; const m = mot(x.i, x.k); s.connus.add(m.ar); pris().delete(m.ar); s.mt = null; refait(); BLOC.suit(); };
  /* l'instant où un mot nouveau est dit, pour les démonstrations */
  const instant = (i, k) => 12 * TOUR + DUREES.slice(0, i).reduce((a, b) => a + b, 0) + DEBUTS[i][k] + .1;

  /* ---------- 3. le test d'arabe : quelques phrases, on touche ce qu'on ne connaît pas ---------- */
  /* phrases d'exemple, de la plus facile (1) à la plus rare (6). Le vrai test prendra ses mots dans une liste de fréquence */
  const T = [
    [['هٰذَا', 'ceci est'], ['بَيْتٌ', 'une maison'], ['كَبِيرٌ', 'grande']],
    [['ذَهَبَ', 'il est allé'], ['الْوَلَدُ', 'le garçon'], ['إِلَى', 'à', 0], ['الْمَدْرَسَةِ', 'l’école'], ['صَبَاحًا', 'le matin']],
    [['قَرَأَ', 'il a lu'], ['الطَّالِبُ', 'l’élève'], ['كِتَابًا', 'un livre'], ['فِي', 'dans', 0], ['الْمَكْتَبَةِ', 'la bibliothèque']],
    [['يَحْتَاجُ', 'il a besoin'], ['الْمُسَافِرُ', 'le voyageur'], ['إِلَى', 'de', 0], ['خَرِيطَةٍ', 'une carte'], ['وَاضِحَةٍ', 'claire']],
    [['أَدْرَكَ', 'il a compris'], ['التَّاجِرُ', 'le commerçant'], ['قِيمَةَ', 'la valeur'], ['الْوَقْتِ', 'le temps'], ['بَعْدَ', 'après', 0], ['خَسَارَتِهِ', 'sa perte']],
    [['أَسْهَبَ', 'il s’est étendu'], ['الْكَاتِبُ', 'l’écrivain'], ['فِي', 'dans', 0], ['وَصْفِ', 'la description'], ['الْقَرْيَةِ', 'le village'], ['الْمَهْجُورَةِ', 'abandonné']]];
  const TI = [['يَتَعَلَّمُ', 'il apprend', 0], ['الطَّالِبُ', 'l’élève', 0], ['أَحْكَامَ', 'les règles'], ['الْوُضُوءِ', 'les ablutions'], ['وَالصَّلَاةِ', 'et la prière'], ['وَالصِّيَامِ', 'et le jeûne']];
  /* la dernière phrase est facile : on finit en confiance */
  const TF = [['أَنَا', 'je suis'], ['فِي', 'dans', 0], ['الْبَيْتِ', 'la maison']];
  const MOTSNIV = [0, 100, 300, 700, 1500, 3000, 5000], compte = m => m[2] !== 0;
  const phraseT = t => t.facile ? TF : t.isl ? TI : T[t.b - 1];
  A.testarabe = () => { const s = S(); if (s.l) api.pauseFilm(); s.ta = { b: 3, bas: 0, haut: 7, vues: [], sans: new Set(), isl: false, nIsl: 0, su: [], q: null, fin: false, n: 0, facile: false }; api.aller({ n: 'testarabe', k: 0 }); };
  const suitT = () => { S().ta.sans = new Set(); S().ta.der = null; api.vue().k++; api.dessine(false); };
  A.ta = (x, k) => {
    const s = S(), t = s.ta;
    if (x === 'mot') { if (t.sans.has(+k)) { t.sans.delete(+k); t.der = null; } else { t.sans.add(+k); t.der = +k; } return api.dessine(); }
    if (x === 'rien') { phraseT(t).forEach((m, i) => compte(m) && t.sans.add(i)); return A.ta('suite'); }
    if (x === 'suite') {
      const P = phraseT(t), C = P.map((m, i) => [m, i]).filter(y => compte(y[0])), ok = C.filter(y => !t.sans.has(y[1])).map(y => y[0]), part = ok.length / C.length; t.n++;
      if (t.facile) return finT();
      if (t.isl) { t.nIsl = ok.length; t.isl = false; t.pIsl = 1; const d = t.su.filter(m => m.b >= Math.max(...t.su.map(z => z.b))); if (!d.length) return finT();
        const m = d[d.length - 1], P2 = T.flat().filter(z => compte(z) && z[1] !== m.m[1]), g = [P2[(m.b * 5) % P2.length], P2[(m.b * 5 + 8) % P2.length]].map(z => z[1]); g.splice(m.b % 3, 0, m.m[1]); if (S().lang === 'ar') return finT(); t.q = { m, g }; return suitT(); }
      t.vues.push([t.b, part]); ok.forEach(m => t.su.push({ m, b: t.b })); (s.taSans ||= new Set()); P.forEach((m, i) => t.sans.has(i) && s.taSans.add(m[0]));
      if (part >= .75) t.bas = Math.max(t.bas, t.b); else if (part <= .4) { t.haut = part ? t.b : Math.min(t.b, 2); t.bas = Math.min(t.bas, t.haut - 1); } else { t.bas = Math.max(t.bas, t.b - 1 + part); t.haut = t.b; }
      const pas = t.haut - t.bas; if (pas > 1 && t.vues.length < 3) t.b = Math.round((Math.floor(t.bas) + t.haut) / 2) || 1; else if (t.vues.length < 2) t.b = Math.max(1, Math.min(6, part >= .5 ? t.b + 1 : t.b - 1)); else t.isl = true;
      return suitT();
    }
    if (x === 'dit') { if (t.q.g[k] !== t.q.m.m[1]) { t.bas = Math.max(0, t.bas - 1); t.su = t.su.filter(z => z !== t.q.m); } return finT(); }
    if (x === 'fini' || x === 'passe') {
      if (x === 'fini') { s.arabe = { niv: t.bas, isl: t.nIsl }; oublis().clear(); }
      const f = s.retourTest; s.retourTest = null; if (typeof f === 'function') return f(s.arabe); return A.retour();
    }
  };
  const finT = () => { const t = S().ta; t.q = null; if (t.facile) t.fin = true; else t.facile = true; suitT(); };
  const environ = n => { const a = Math.floor(n), v = MOTSNIV[a] + (n - a) * ((MOTSNIV[a + 1] || MOTSNIV[a]) - MOTSNIV[a]); return Math.round(v / 50) * 50; };
  E.testarabe = () => {
    const t = S().ta || (S().ta = { b: 3, bas: 0, haut: 7, vues: [], sans: new Set(), isl: false, nIsl: 0, su: [], q: null, fin: false, n: 0 }), et = t.facile ? 4 : t.q ? 3 : t.isl ? 2 : Math.min(1, t.vues.length);
    const haut = `<header class="tete">${bt('ta:passe', 'Close', 'Passer le test')}<span class="barres">${[0, 1, 2, 3, 4].map(i => `<i class="${i <= et ? 'on' : ''}"></i>`).join('')}</span><span class="icone"></span></header>`;
    if (t.fin) { const n = environ(t.bas), nI = TI.filter(compte).length; return { scene: 'village', type: 'plein', cl: 'testa', seul: 1, corps: `<div class="bravo taf"><h1>${n ? 'On connaît ton arabe' : 'On part du début'}</h1><div class="tar"><span><i>${ic('Chat')}</i><b>${n ? '≈ ' + n.toLocaleString('fr-FR') : 'Débutant'}</b><small>${n ? 'mots de tous les jours' : 'mots de tous les jours'}</small></span><span class="v"><i>${ic('OpenBook')}</i><b>${t.nIsl} sur ${nI}</b><small>mots des cours</small></span></div><ul class="points"><li>${ic('Next')}Durus saute les mots que tu connais.</li><li>${ic('Undo')}Une erreur ? Touche le mot, il revient.</li></ul><small class="exlab">Estimation, chiffres d’exemple</small></div>`, pied: `<button class="plein" data-a="ta:fini">${ic('Check')}C’est parti</button>` }; }
    if (t.q) return { scene: 'livres', type: 'plein', cl: 'testa', seul: 1, corps: `${haut}<div class="tap"><h1>Et ce mot, ici ?</h1><div class="st tas"><small class="exlab">Exemple</small><p class="ar phr" lang="ar">${T[t.q.m.b - 1].map(m => `<span class="${m === t.q.m.m ? 'foc' : ''}">${m[0]}</span>`).join(' ')}</p></div><div class="tac">${t.q.g.map((g, i) => `<button class="pale" data-a="ta:dit:${i}">${g}</button>`).join('')}</div></div>`, pied: `<button class="discret" data-a="ta:dit:9">Je ne sais plus</button>` };
    const P = phraseT(t), n = t.sans.size, m = t.der !== null && t.der !== undefined && P[t.der];
    return { scene: t.facile ? 'dunes' : t.isl ? 'livres' : 'dunes-nuit', type: 'plein', cl: 'testa', seul: 1, corps: `${haut}<div class="tap"><h1>Touche les mots de cette phrase que tu ne <span class="nc">connais pas</span></h1><div class="st tas"><small class="exlab">Exemple</small><p class="ar phr ${n ? '' : 'lue'}" lang="ar"><span class="gu">«</span>${P.map((m, i) => `<button data-a="ta:mot:${i}" style="--k:${i}" class="${t.sans.has(i) ? 'pris' : ''}" aria-pressed="${t.sans.has(i)}">${m[0]}</button>`).join(' ')}<span class="gu">»</span></p><p class="sensm">${m ? m[1] : '&nbsp;'}</p></div><button class="ecph" data-a="dire:La phrase, lue en arabe. Maquette, sans son">${ic('Sound')}Écouter la phrase</button></div>`,
      pied: `<button class="plein" data-a="ta:suite">${ic(n ? 'Right' : 'Check')}${n ? 'Suite' : 'Je connais tout'}</button><button class="discret" data-a="ta:rien">Je ne comprends rien</button>` };
  };
  NOMV.testarabe = 'Test d’arabe';
  const profilAvant = F.profil;
  F.profil = a => profilAvant(a).replace('<button class="ligne" data-a="feuille:phrases">', x => `<button class="ligne" data-a="testarabe">${ic('Text')}<span><b>Mon niveau d’arabe</b><small>${S().arabe ? 'Refaire le test' : 'Un test de 20 secondes'}</small></span></button>` + x);

  /* ---------- 4. finir débloque la suite ---------- */
  /* l'ordre est un exemple : les ablutions puis la prière (son idée), les fondements puis les 40 hadiths */
  const SUITE = { wudu: 'priere', fond: 'nawawi-1' };
  const avantQui = id => Object.keys(SUITE).find(k => SUITE[k] === id);
  const clos = s => { const a = avantQui(s.id); return a && !complet(sen(a)) && !(S().faits[s.id] > 0) && !S().ouverts?.has(s.id) && S().mon !== s.id; };
  const apres = s => s.livre ? sen(`${s.livre}-${s.chap + 1}`) : SUITE[s.id] && sen(SUITE[s.id]);
  const nomDe = s => s.livre && s.chap > 1 ? 'Chapitre ' + s.chap : s.nom;
  const vueDe = s => s.pas[0][3];
  const monAvant = A.mon; A.mon = id => { (S().ouverts ||= new Set()).add(id); monAvant(id); };
  /* « Reprendre » après un sentier fini : la suite débloquée, jamais un sentier encore fermé */
  const avance = () => { const s = sen(S().mon); if (!complet(s)) return; const x = apres(s), o = x && !complet(x) ? x : SENTIERS.find(y => !complet(y) && !clos(y) && (!y.livre || y.chap === 1 || complet(sen(`${y.livre}-${y.chap - 1}`)))); if (o) S().mon = o.id; };
  for (const k of ['reprendre', 'casque']) { const f = A[k]; A[k] = (...a) => { avance(); f(...a); }; }
  const sentiersAvant = F.sentiers;
  F.sentiers = a => sentiersAvant(a).split('<button').map(x => { const id = x.match(/data-a="mon:([^"]+)"/)?.[1], s = id && sen(id); return s && clos(s) ? x.replace(`mon:${id}`, `feuille:verrou:${id}`).replace(/class="([^"]*)">/, 'class="$1 closA">').replace(/<b>\d+<\/b>/, `<b>${cadenas()}</b>`).replace(/<small>.*?<\/small>/, `<small>Après « ${esc(sen(avantQui(id)).nom)} »</small>`) : x; }).join('<button');
  F.verrou = id => { const s = sen(id), a = sen(avantQui(id)), f = S().faits[a.id] || 0; return `<div class="porte petite"><i ${img(vueDe(s))}></i><em>${cadenas()}</em></div><h2 class="cen">${esc(s.nom)}</h2><p class="cen">Finis « ${esc(a.nom)} » pour <span class="nc">l’ouvrir.</span></p><span class="pmots gr" role="img" aria-label="${f} étapes sur ${a.pas.length}">${a.pas.map((_, k) => `<i class="${k < f ? 'on' : ''}"></i>`).join('')}</span><button class="plein" data-a="lecon:${a.id}:${ici(a)}">${ic('PlayFilled')}<span>${esc(a.nom)} <span class="nc">· étape ${ici(a) + 1}</span></span></button><button class="discret" data-a="mon:${id}">Ouvrir quand même</button>`; };
  NOMF.verrou = 'Sentier fermé';

  /* la lune : toujours en haut, elle se remplit à chaque étape */
  const lune = f => { const v = Math.max(.1, Math.min(1, f)), r = 20, x = Math.abs(1 - 2 * v) * r; return `<svg class="lune" viewBox="0 0 48 48" aria-hidden="true"><circle cx="24" cy="24" r="20" class="nuitl"/><path d="M24 4A20 20 0 0 1 24 44A${x.toFixed(1)} 20 0 0 ${v > .5 ? 1 : 0} 24 4Z"/></svg>`; };
  const sentierAvant = E.sentier;
  E.sentier = v => {
    const r = sentierAvant(v), s = sen(S().mon), f = S().faits[s.id] || 0, x = apres(s), fini = complet(s);
    r.corps = r.corps.replace(/<span>(\d+ sur \d+)<\/span><\/div>/, (_, t) => `<button class="blune" data-a="lune" aria-label="Voir la fin du sentier, ${t}">${lune(f / s.pas.length)}<span>${t}</span></button></div>`);
    if (x) r.corps = r.corps.replace(/<div class="sommet">[^]*?<\/div>/, m => `<div class="sommet"><div class="porte petite ${fini ? 'libre1' : ''}"><i ${img(vueDe(x))}></i><em>${fini ? ic('Check') : cadenas()}</em></div><small>${fini ? 'C’est ouvert' : 'Au bout, tu ouvres'}</small><b>${esc(nomDe(x))}</b>${m.match(/<span class="tranches"[^]*<\/span>/)?.[0] || ''}</div>`);
    if (fini && x) r.pied = `<button class="plein" data-a="mon:${x.id}">${ic('Right')}${esc(nomDe(x))}</button>`;
    if (['monts', 'route'].includes(r.scene)) r.cl += ' sansl';
    if (S().coursSus?.size) s.pas.forEach((p, j) => { if (S().coursSus.has(s.id + ':' + j)) r.corps = r.corps.replace(new RegExp(`(data-a="lecon:${s.id}:${j}"[^]*?<small>\\d[^<]*</small>)`), `$1<span class="dit2 tsu">${ic('Star')}Tous les mots</span>`); });
    return r;
  };
  /* à la fin d'une étape, la même lune, en grand : elle passe de l'étape d'avant à celle-ci sous ses yeux */
  const trace = f => { const v = Math.max(.02, Math.min(1, f)), x = Math.abs(1 - 2 * v) * 20; return `M24 4A20 20 0 0 1 24 44A${x.toFixed(2)} 20 0 0 ${v > .5 ? 1 : 0} 24 4Z`; };
  const grandeLune = (de, a, n, fait) => `<div class="glune ${fait ? 'faite' : ''}" data-de="${de / n}" data-a1="${a / n}" role="img" aria-label="La lune de ton sentier : ${a} sur ${n}"><u></u><svg viewBox="0 0 48 48" aria-hidden="true"><defs><radialGradient id="gl"><stop offset="0" stop-color="#fffaf0"/><stop offset="1" stop-color="#f7dca2"/></radialGradient></defs><circle cx="24" cy="24" r="20" class="nuitl"/><path d="${trace((fait ? a : de) / n)}" fill="url(#gl)"/><g class="crat"><circle cx="30" cy="17" r="3.200"/><circle cx="34" cy="28" r="2.200"/><circle cx="24" cy="33" r="3"/><circle cx="17" cy="20" r="2"/></g></svg>${anneauPas(a, n)}${eclats(22)}</div>`;
  document.addEventListener('pret', () => { const e = q('.glune:not(.faite)'); if (!e) return; const p = e.querySelector('path'), d = +e.dataset.de, a = +e.dataset.a1, t0 = performance.now(), ms = calme ? 1 : 1300;
    const pas = m => { if (!e.isConnected) return; const x = Math.min(1, Math.max(0, m - t0) / ms), y = 1 - (1 - x) ** 3; p.setAttribute('d', trace(d + (a - d) * y)); if (x < 1) return requestAnimationFrame(pas); e.classList.add('pleine'); try { navigator.vibrate?.(18); } catch { /* téléphone sans vibration */ } }; requestAnimationFrame(pas); });
  A.lune = () => { const z = q('.zone'), e = q('#ici'), haut = z.scrollTop < 60; z.scrollTo({ top: haut && e ? e.offsetTop + (e.offsetParent === z ? 0 : e.offsetParent.offsetTop) - z.clientHeight * .56 : 0, behavior: 'smooth' }); };

  /* ---------- 5. l'étape finie : une image nette et vivante, et la suite qui s'ouvre ---------- */
  const anneauPas = (f, n) => { const c = 100 / n; return `<svg class="seg1" viewBox="0 0 100 100" aria-hidden="true">${Array.from({ length: n }, (_, i) => `<circle cx="50" cy="50" r="47" pathLength="100" stroke-dasharray="${n < 2 ? '100 0' : (c - 2.6).toFixed(2) + ' ' + (102.6 - c).toFixed(2)}" stroke-dashoffset="${(-i * c - 1.3).toFixed(2)}" class="${i < f - 1 ? 'on' : i === f - 1 ? 'on neuf1' : ''}"/>`).join('')}</svg>`; };
  const finiAvant = E.fini;
  E.fini = v => {
    const s = v.s && sen(v.s); if (!s) return finiAvant(v);
    const p = s.pas[v.i], fini = complet(s), x = fini && apres(s), j = ici(s), nx = s.pas[j], cle = v.s + ':' + v.i, n = CARTES.length - S().sus.size, vus = Math.max(v.i + 1, S().faits[s.id] || 0), deja = S().luneVue === cle; S().luneVue = cle;
    const gestes = `<div class="gestes fins"><button data-a="parler:raconte" class="${S().recits[cle] ? 'fait' : ''}"><i>${ic(S().recits[cle] ? 'Check' : 'Mic')}</i>${S().recits[cle] ? 'Raconté' : 'Raconte'}</button><button data-a="parler:pratique" class="${S().pratique ? 'fait' : ''}"><i>${ic(S().pratique ? 'Check' : 'Leaf')}</i>Je l’applique</button></div>`;
    const cartes = `${ic('Words')}${n > 1 ? 'Tes ' + n + ' cartes' : 'Ta dernière carte'}`, tousM = S().coursSus?.has(cle) ? `<p class="toutsu">${ic('Star')}Tu connais tous ses mots</p>` : '';
    if (x) return { scene: 'dunes-nuit', type: 'plein', cl: 'finA', seul: 1, corps: `<div class="bravo"><small class="finip">${ic('Check')}${s.livre ? 'Chapitre ' + s.chap + ' fini' : '« ' + esc(s.nom) + ' », fini'}</small><div class="porte ouvre"><i ${img(vueDe(x))}></i>${anneauPas(1, 1)}<em>${cadenas('va')}</em>${eclats(18)}</div><small class="deb">Tu débloques</small><h1>${esc(nomDe(x))}</h1>${tousM}${gestes}</div>`,
      pied: `<button class="plein" data-a="mon:${x.id}">${ic('Right')}Découvrir</button><div class="deux">${n ? `<button class="pale" data-a="cartes">${cartes}</button>` : ''}<button class="pale" data-a="voirsentier">${ic('Montee')}Sentier</button></div>` };
    return { scene: nx[3], type: 'plein', cl: 'finA', seul: 1, corps: `<div class="bravo">${grandeLune(vus - 1, vus, s.pas.length, deja)}<h1>${fini ? '« ' + esc(s.nom) + ' », fini' : 'Étape ' + (v.i + 1) + ' finie'}</h1>${fini ? '' : `<p class="resteL">${s.pas.length - vus > 1 ? `Encore ${s.pas.length - vus} étapes, et ta lune est pleine` : 'Encore une étape, et ta lune est pleine'}</p>`}${tousM}
      ${fini ? '' : `<button class="nextA" data-a="lecon:${s.id}:${j}"><i ${img(nx[3])}><em>${cadenas('va')}</em></i><span><small>Débloquée · ${min(nx[2])}</small><b>${nb(nx[0])}</b></span>${ic('PlayFilled')}</button>`}${gestes}</div>`,
      pied: `${n ? `<button class="plein" data-a="cartes">${cartes}</button>` : fini ? `<button class="plein" data-a="feuille:sentiers">${ic('Path')}Choisir la suite</button>` : `<button class="plein" data-a="lecon:${s.id}:${j}">${ic('PlayFilled')}Étape suivante</button>`}<div class="deux"><button class="pale" data-a="voirsentier">${ic('Montee')}Sentier</button><button class="pale" data-a="onglet:jour">Terminer</button></div>` };
  };

  /* ---------- 6. la question du soir : un petit jeu à table. Deux questions, chacun allume une lumière ; ni score, ni perdant ---------- */
  const SOIRC = [2, 4], TOUS4 = ['moi', 'mere', 'pere', 'frere'], jeu = () => (S().jeu ||= { l: [], t: null });
  E.soir = () => {
    const o = S().soir, j = jeu(), N = SOIRC.length, c = CARTES[SOIRC[o.n % N]], d = S().dabord || 'jeune', nl = j.l.reduce((a, x) => a + x.length, 0) + (o.vu ? o.qui.size : 0);
    const haut = `<header class="tete">${bt('retour', 'Close', 'Fermer')}<span class="lampions" role="img" aria-label="${nl} lumières allumées ce soir">${Array.from({ length: N * 4 }, (_, i) => `<i class="${i < nl ? 'on' : ''}"></i>`).join('')}</span>${bt('dire:La question, lue à voix haute. Maquette, sans son', 'Sound', 'Lire la question à voix haute')}</header>`;
    if (o.fin) return { scene: 'village', type: 'plein', cl: 'soirq soirn', seul: 1, corps: `${haut}<div class="soirc"><div class="ciel" aria-hidden="true">${Array.from({ length: nl }, (_, i) => `<i style="--x:${12 + (i * 37) % 76}%;--y:${14 + (i * 53) % 62}%;--t:${(i * .18).toFixed(2)}s">${ic('Star')}</i>`).join('')}</div><h1>${nl ? nl + (nl > 1 ? ' lumières' : ' lumière') + ' ce soir' : 'À demain'}</h1><p class="hvoix">Les réponses oubliées reviennent demain.</p></div>`, pied: `<button class="plein" data-a="soir:fin">${ic('Check')}Bonne nuit</button>` };
    return { scene: 'the', type: 'plein', cl: 'soirq soirn', seul: 1, corps: `${haut}<div class="soirc"><h1>${c.q}</h1>${o.vu ? `<div class="soirr"><p>${c.r}</p><div class="ar" lang="ar">${c.a}</div><small>${c.s}</small></div><b>Qui le savait ?</b><div class="qui multi feux">${TOUS4.map(k => `<button data-a="soir:qui:${k}" class="${o.qui.has(k) ? 'on' : ''}" aria-pressed="${o.qui.has(k)}">${moi(k, 'gd')}<b>${GENS[k][0]}</b></button>`).join('')}</div>`
        : j.t ? `<div class="sablier" id="sablier" role="timer"><svg viewBox="0 0 100 100" aria-hidden="true"><circle cx="50" cy="50" r="46"/><circle class="s1" cx="50" cy="50" r="46" pathLength="100"/></svg><b>${Math.ceil(j.t.r)}</b></div><p class="hvoix">Répondez à voix haute.</p>`
        : `<div class="quid"><small>Qui commence ?</small><div class="deux" role="group" aria-label="Qui commence">${[['jeune', 'Le plus jeune', 'Leaf'], ['age', 'Le plus âgé', 'Star']].map(x => `<button class="${d === x[0] ? 'on' : ''}" data-a="dabord:${x[0]}" aria-pressed="${d === x[0]}">${ic(x[2])}${x[1]}</button>`).join('')}</div><button class="hasard" data-a="dire:Le hasard n’est pas décidé">${ic('Shuffle')}Au hasard<em>À décider</em></button></div>`}</div>`,
      pied: o.vu ? `<button class="plein" data-a="soir:suite">${ic(o.n % N + 1 < N ? 'Right' : 'Check')}${o.n % N + 1 < N ? 'Question suivante' : 'Finir'}</button>` : j.t ? `<button class="plein" data-a="soir:voir">${ic('Eye')}Voir la réponse</button>` : `<button class="plein" data-a="soir:va">${ic('PlayFilled')}À vous !</button>` };
  };
  A.dabord = x => { S().dabord = x; api.dessine(); };
  const DIX = 10;
  TICK.push((dt, n) => { const s = S(), t = s.jeu?.t; if (n !== 'soir' || !t || s.soir.vu || s.soir.fin) return; t.r = Math.max(0, t.r - dt); const e = q('#sablier'); if (e) { e.querySelector('b').textContent = Math.ceil(t.r); e.querySelector('.s1').style.strokeDashoffset = 100 - t.r / DIX * 100; } if (!t.r) A.soir('voir'); });
  A.soir = (x, k) => {
    const s = S(), o = s.soir;
    if (x === 'ouvre') { s.soir = { n: 0, vu: false, qui: new Set(), fait: false }; s.jeu = null; return api.aller({ n: 'soir' }); }
    if (x === 'va') { jeu().t = { r: DIX }; return api.dessine(); }
    if (x === 'voir') { o.vu = true; return api.dessine(); }
    if (x === 'qui') { o.qui.has(k) ? o.qui.delete(k) : o.qui.add(k); return api.dessine(); }
    if (x === 'suite') { const j = jeu(), c = SOIRC[o.n % SOIRC.length], non = TOUS4.filter(g => !o.qui.has(g)); j.l.push([...o.qui]); j.t = null; if (non.length) { s.revient = { c, l: [...new Set([...(s.revient?.l || []), ...non])] }; if (non.includes('moi')) s.sus.delete(c); } o.qui = new Set(); o.vu = false; if (o.n + 1 < SOIRC.length) o.n++; else o.fin = true; return api.dessine(); }
    o.fait = true; o.fin = false; A.retour(); api.dire('Demain, d’autres questions');
  };
  const familleAvant = E.famille;
  E.famille = v => { const r = familleAvant(v), x = S().revient; if (x) r.corps = r.corps.replace(/(<button class="cbar soirb"[^]*?<\/button>)/, `$1<div class="revient"><i ${img('monts')}>${ic('Undo')}</i><span><b>À revoir demain</b><small>Chez ${x.l.map(k => k === 'moi' ? 'toi' : GENS[k][0]).join(', ').replace(/, ([^,]+)$/, ' et $1')}</small></span><span class="tetes">${x.l.map(k => moi(k, 'mini1')).join('')}</span></div>`); return r; };

  /* ---------- démonstrations ---------- */
  const enCours = (t = 262) => { const s = S(); s.l = { joue: true, ...leconFilm('fond', 2), t }; s.son = 'film'; s.pile.push({ n: 'lecteur' }); };
  DEMO.calmelecon = ['', () => enCours(instant(0, 0))];
  DEMO.peudemots = ['', () => { enCours(instant(0, 8)); S().l.joue = false; }];
  DEMO.bravop = ['', () => { const s = S(); MOTS[0].forEach(m => m.ar !== MOTS[0][8].ar && s.connus.add(m.ar)); enCours(instant(0, 8)); s.l.joue = false; }];
  DEMO.bravoc = ['', () => { const s = S(); TOUS.forEach(m => m.ar !== MOTS[0][8].ar && s.connus.add(m.ar)); enCours(instant(0, 8)); s.l.joue = false; }];
  DEMO.testphrase = ['', () => A.testarabe()];
  DEMO.lunefin = ['', () => { const s = S(); s.faits.fond = 3; s.leconJour = true; s.pile.push({ n: 'fini', s: 'fond', i: 2 }); }];
  DEMO.debloque = ['', () => { const s = S(); s.mon = 'wudu'; s.faits.wudu = 3; s.leconJour = true; s.pile.push({ n: 'fini', s: 'wudu', i: 2 }); }];
  DEMO.lune = ['', () => { S().pile = [{ n: 'sentier' }]; }];
  DEMO.jeusoir = ['', () => { S().pile = [{ n: 'famille' }, { n: 'soir' }]; }];
});
(window.NEUFS_LOTS = window.NEUFS_LOTS || []).push(
  { v: 14, k: 'calmelecon', nom: 'La leçon, très calme', i: 'Leaf', im: 'dunes', d: 'Deux lignes, trois boutons. Le reste est sous les trois points.' },
  { v: 14, k: 'peudemots', nom: 'Peu de mots nouveaux', i: 'Text', im: 'plume', d: 'Un mot vert, parmi les plus courants. Touche-le pour son sens.' },
  { v: 14, k: 'bravop', nom: 'Toute la phrase', i: 'Check', im: 'lac', d: 'Touche le mot vert, puis la coche : une lueur, et c’est tout.' },
  { v: 14, k: 'bravoc', nom: 'Tout le cours', i: 'Star', im: 'lac-rose', d: 'Pareil, au dernier mot : une étoile passe en haut.' },
  { v: 14, k: 'testphrase', nom: 'Le test, une vraie phrase', i: 'Text', im: 'dunes-nuit', d: 'Touche les mots inconnus. La dernière phrase est facile.' },
  { v: 14, k: 'lunefin', nom: 'Ta lune se remplit', i: 'Crescent', im: 'route', d: 'À chaque étape finie. Au bout, la lune pleine ouvre la suite.' },
  { v: 14, k: 'jeusoir', nom: 'Le petit jeu du soir', i: 'Bulle', im: 'the', d: 'Touche « À vous ! ». Le tirage au hasard reste à décider.' },
  { k: 'debloque', nom: 'Finir ouvre la suite', i: 'Lock', im: 'eau', d: 'Les ablutions finies, la prière s’ouvre. Touche « Découvrir ».' },
  { k: 'lune', nom: 'La lune du sentier', i: 'Crescent', im: 'route', d: 'Elle se remplit à chaque étape. Un appui montre le bout.' });
