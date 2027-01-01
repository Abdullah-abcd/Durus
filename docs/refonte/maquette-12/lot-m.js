/* Lot M (maquette 28) : une leçon par jour et c'est fini, un paysage par sentier, la masjid commune et pleine de monde, le rendez-vous du soir, deux familles, la pluie réglée. */
(window.LOTS = window.LOTS || []).push(api => {
  const { E, F, A, ic, esc, img, nb, min, moi, bt, GENS, sen } = api, X = window.FAM24, M = window.MAISONS, O = window.OASIS, S = () => api.S, { plan } = X.outils;
  const tpl = h => { const t = document.createElement('template'); t.innerHTML = h; return t; }, NOM = api.NOMF, pl = (n, m) => `${n} ${m}${n > 1 ? 's' : ''}`;
  const I = n => `img/v-${n}.webp`, vib = p => { try { navigator.vibrate?.(p); } catch { /* sans vibration */ } };
  const la = k => X.la(k), rond = (k, cl = '') => X.rond(k, 'net27 ' + cl), vivant = s => S() === s, borne = (x, a = 0, b = 1) => Math.max(a, Math.min(b, x));
  const st = () => { const s = S(), q = s.v28 ||= {}; return q.semaine ? q : (s.v28 = { soir: null, soirs: 0, semaine: [1, 1, 0, 1], projet: 41, choix: null, ...q }); };

  /* ================= LA PLUIE ET LA TERRE : la première étape du sentier ================= */
  const HADITH = [
    ['مَثَلُ مَا بَعَثَنِي اللَّهُ بِهِ مِنَ الْهُدَى وَالْعِلْمِ كَمَثَلِ الْغَيْثِ الْكَثِيرِ أَصَابَ أَرْضًا', '« La guidance et la science avec lesquelles Allah m’a envoyé sont comparables à une pluie abondante qui arrose le sol.', .1],
    ['فَكَانَ مِنْهَا نَقِيَّةٌ قَبِلَتِ الْمَاءَ فَأَنْبَتَتِ الْكَلأَ وَالْعُشْبَ الْكَثِيرَ', 'Ici, le terrain est fertile et absorbe l’eau en sorte que les plantes, herbes et arbustes y poussent en grand nombre.', 1],
    ['وَكَانَتْ مِنْهَا أَجَادِبُ أَمْسَكَتِ الْمَاءَ', 'Là, le terrain est aride et retient les eaux.', .45],
    ['فَنَفَعَ اللَّهُ بِهَا النَّاسَ فَشَرِبُوا وَسَقَوْا وَزَرَعُوا', 'Allah les fait servir aux hommes à boire, à abreuver les animaux et à cultiver.', .6],
    ['وَأَصَابَ مِنْهَا طَائِفَةً أُخْرَى إِنَّمَا هِيَ قِيعَانٌ', 'Enfin, il existe une autre catégorie de terrains, ce sont des terrains stériles', .12],
    ['لَا تُمْسِكُ مَاءً وَلَا تُنْبِتُ كَلأً', 'qui ne retiennent pas les eaux et où il ne pousse aucune herbe.', 0],
    ['فَذَلِكَ مَثَلُ مَنْ فَقِهَ فِي دِينِ اللَّهِ وَنَفَعَهُ مَا بَعَثَنِي اللَّهُ بِهِ', 'Telle est la semblance de ceux qui sont instruits dans la religion d’Allah et à qui profite ce avec quoi Allah m’a envoyé,', .7],
    ['فَعَلِمَ وَعَلَّمَ', 'de sorte qu’ils savent et enseignent ;', 1],
    ['وَمَثَلُ مَنْ لَمْ يَرْفَعْ بِذَلِكَ رَأْسًا', 'et la semblance de ceux qui ne daignent pas lever la tête', .3],
    ['وَلَمْ يَقْبَلْ هُدَى اللَّهِ الَّذِي أُرْسِلْتُ بِهِ', 'et qui n’acceptent point la guidance d’Allah avec laquelle j’ai été envoyé. »', 0]];
  const FLEURS = [[519, 1101], [79, 1283], [250, 1077], [41, 1343], [936, 1450], [201, 1200], [803, 1183], [711, 1051], [159, 1118], [840, 1589], [833, 1118], [91, 1516], [707, 1121], [883, 1284], [658, 1149], [448, 1115], [47, 1430], [183, 1550], [923, 1589], [713, 1182], [4, 1497], [86, 1151], [380, 1125], [246, 1164], [907, 1375], [878, 1517], [82, 1589], [783, 1517], [16, 1563], [710, 1598], [933, 1231], [173, 1049], [800, 1063], [825, 1274], [109, 1066], [871, 1229], [307, 1089], [827, 1450], [140, 1220], [726, 1501], [649, 1060], [935, 1098]];
  const DUR = HADITH.map((h, i) => 1.3 + h[1].length * .046 + (i ? 0 : .9)), NB = DUR.length;
  /* la carte de ce que la pluie touche (surf28.js) : terre, eau, dessus des choses */
  const LW = 470, LH = 836; let carte = null;
  const lis = () => { if (carte || !window.SURF28) return; const im = new Image(); im.onload = () => { const k = document.createElement('canvas'); k.width = LW; k.height = LH; const g = k.getContext('2d'); g.imageSmoothingEnabled = false; g.drawImage(im, 0, 0, LW, LH); const d = g.getImageData(0, 0, LW, LH).data, sol = [], objet = []; for (let y = 1; y < LH; y += 2) for (let x = 1; x < LW - 1; x += 2) { const i = (y * LW + x) * 4, n = Math.round(d[i + 1] / 50), eau = d[i + 2] > 128, pt = [x * 2, y * 2, d[i] / 255, eau, n === 1]; if (eau || n === 1) sol.push(pt); else if (n === 3) objet.push(pt); } carte = { d, sol, objet }; }; im.src = window.SURF28; };
  const alea = (i, k) => { const s = Math.sin(i * 127.1 + k * 311.7) * 43758.5453; return s - Math.floor(s); };
  const fleur = (c, x, y, r, k) => { c.fillStyle = k % 3 ? '#f58f97' : '#fbb4b4'; for (let i = 0; i < 5; i++) { const a = i * 1.2566 + k; c.beginPath(); c.arc(x + Math.cos(a) * r * .62, y + Math.sin(a) * r * .62, r * .5, 0, 7); c.fill(); } c.fillStyle = '#fff3dc'; c.beginPath(); c.arc(x, y, r * .26, 0, 7); c.fill(); };
  /* chaque goutte a son propre rythme, sur une horloge qui ne saute jamais : avancer le texte ne touche pas à la pluie */
  const goutte = (c, t, force, mouille) => { if (!carte || force <= .01) return; c.lineCap = 'round'; const N = 460;
    for (let i = 0; i < N; i++) { if (i / N > force) break; const obj = i % 6 === 0, liste = obj ? carte.objet : carte.sol, periode = .95 + alea(i, 1) * .8, temps = t + alea(i, 2) * periode, tour = Math.floor(temps / periode), ph = temps - tour * periode, pt = liste[Math.floor(alea(i, tour % 997 + 3) * liste.length)]; if (!pt) continue;
      const [X, Y, z, eau, sec] = pt; if (eau && !mouille && !sec) continue; const reste = periode - .24 - ph;
      if (reste > 0) { const y = Y - (900 + 1700 * z) * reste, l = 14 + 52 * z; if (y < -l) continue; const x = X + (Y - y) * .027, px = Math.round(x), py = Math.round(y); if (py >= 0 && px >= 0 && px < 940 && py < 1671 && carte.d[((py >> 1) * LW + (px >> 1)) * 4] / 255 > z + .06) continue; c.strokeStyle = `rgba(230,242,252,${.3 + .4 * z})`; c.lineWidth = 1.1 + 2 * z; c.beginPath(); c.moveTo(x + l * .027, y - l); c.lineTo(x, y); c.stroke(); continue; }
      const s = -reste / .24, k = .35 + 1.15 * z, a = 1 - s; if (eau && mouille) { c.strokeStyle = `rgba(232,246,252,${.8 * a})`; c.lineWidth = 1.8; c.beginPath(); c.ellipse(X, Y, (3 + 22 * s) * k, (1.2 + 7 * s) * k, 0, 0, 7); c.stroke(); } else { c.fillStyle = `rgba(255,255,255,${.9 * a})`; for (const q of [-1, .15, 1]) { c.beginPath(); c.arc(X + q * (2 + s * 11) * k, Y - Math.sin(s * 3.14) * (q === .15 ? 13 : 8) * k, 2.5 * k * (1 - s * .5), 0, 7); c.fill(); } } } };
  const SRC = '<small>Le Prophète ﷺ · al-Bukhari, n° 79 · traduction : sounah.com</small>';
  const texte = i => i >= NB ? `<div class="ar" lang="ar">فَعَلِمَ وَعَلَّمَ</div><p>« … ils savent et enseignent »</p>${SRC}` : `<p>${HADITH[i][1]}</p><div class="ar" lang="ar">${HADITH[i][0]}</div>${i === NB - 1 || !i ? SRC : ''}`;
  E.eveil26 = v => ({ scene: 'dunes', type: 'rien', seul: 1, cl: 'ev26 ev27 ev28', corps: `<div class="evi26" aria-hidden="true"><img src="img/o-sec.webp" alt=""><img class="ve" src="img/o-vert.webp" alt=""><canvas></canvas></div><div class="evt27"></div><div class="evz28"><button data-a="ev28:-1" aria-label="Phrase d’avant"></button><button data-a="ev28:1" aria-label="Phrase suivante"></button></div><span class="evb27 evb28">${HADITH.map(() => '<i><u></u></i>').join('')}</span><button class="evp28" data-a="evpause28" aria-label="Pause">${ic('PauseFilled')}</button><p class="eva28">Touche pour avancer. Garde le doigt pour faire pause.</p>`,
    pied: `<button class="plein ${v.fini ? '' : 'pasla29'}" data-a="eveil26" ${v.fini ? '' : 'disabled'}>${ic('Path')}Voir mon sentier</button>`,
    apres: z => { lis(); const ve = z.querySelector('.ve'), c = z.querySelector('.evi26 canvas'), tx = z.querySelector('.evt27'), pts = [...z.querySelectorAll('.evb28 u')], pb = z.querySelector('.evp28'); if (!ve) return; const g = c.getContext('2d'), R = Math.min(2, devicePixelRatio || 1); let L = 0, H = 0, on = -1, av = performance.now(); v.i ??= 0; v.q ??= 0; v.h ??= 0; v.f ??= 0; v.vert ??= 0; v.bl ??= 0;
      const taille = () => { L = c.parentElement.clientWidth; H = c.parentElement.clientHeight; c.width = L * R; c.height = H * R; c.style.cssText = `width:${L}px;height:${H}px`; };
      const pas = m => { if (!c.isConnected) return; if (c.parentElement.clientHeight !== H || c.parentElement.clientWidth !== L) taille(); const dt = Math.min(.06, Math.max(0, (m - av) / 1000)); av = m; v.h += dt; const stop = v.pause || v.doigt; if (!stop && v.i < NB) { v.q += dt / DUR[v.i]; if (v.q >= 1) { v.i++; v.q = 0; } }
        if (on !== v.i) { const un = on < 0; on = v.i; tx.classList.remove('la'); setTimeout(() => { if (!tx.isConnected || on !== v.i) return; tx.innerHTML = texte(on); tx.classList.add('la'); }, un ? 500 : 240); if (on >= NB && !v.fini) { v.fini = 1; const p = api.boite.querySelector('.pied'), b = p?.querySelector('[data-a="eveil26"]'); if (b) { b.className = 'plein pop28'; b.disabled = false; b.innerHTML = ic('Path') + 'Voir mon sentier'; } } }
        pts.forEach((e, j) => { const q = j < v.i ? 1 : j === v.i ? v.q : 0; e.style.transform = `scaleX(${q.toFixed(3)})`; }); z.querySelector('.ev28z')?.remove(); pb.classList.toggle('on', !!stop); pb.hidden = v.i >= NB;
        const pluie = v.i < NB ? 1 : 0; v.f += Math.max(-dt / 3, Math.min(dt / 3, pluie - v.f)); const cib = v.i >= NB ? 1 : HADITH[v.i][2]; v.vert += Math.max(-dt / 4, Math.min(dt / 4, cib - v.vert)); ve.style.opacity = v.vert * v.vert * (3 - 2 * v.vert);
        const k = Math.max(L / 941, H / 1672); g.setTransform(R, 0, 0, R, 0, 0); g.clearRect(0, 0, L, H); if (v.f > 0) { g.fillStyle = `rgba(62,72,110,${.2 * v.f})`; g.fillRect(0, 0, L, H); } g.setTransform(R * k, 0, 0, R * k, R * (L - 941 * k) / 2, R * (H - 1672 * k) / 2); goutte(g, v.h, v.f * .9, v.vert > .42);
        /* à la fin seulement, chaque fleur s'ouvre sur son buisson, du fond vers toi */
        if (v.i >= NB) v.bl += dt; if (v.bl) ORDRE.forEach((p, j) => { const q = Math.max(0, Math.min(1, (v.bl - .6 - j * .075) / 1.1)); if (q) fleur(g, p[0], p[1], (9 + (p[1] - 1000) / 50) * (1 - (1 - q) ** 3) * (1 + .18 * Math.sin(q * Math.PI)), j); });
        requestAnimationFrame(pas); }; requestAnimationFrame(pas); } });
  const ORDRE = [...FLEURS].sort((a, b) => a[1] - b[1]);
  const aEv = () => api.vue().n === 'eveil26' && api.vue();
  A.ev28 = d => { const v = aEv(); if (!v || v.tenu) { if (v) v.tenu = 0; return; } if (+d > 0) { if (v.i < NB) { v.i++; v.q = 0; } } else { if (v.i >= NB) return; if (v.q < .25 && v.i > 0) v.i--; v.q = 0; } v.pause = 0; };
  A.evpause28 = () => { const v = aEv(); if (v) v.pause = v.pause ? 0 : 1; vib(8); };
  /* garder le doigt posé : le texte attend, la pluie continue */
  let doigt = 0; addEventListener('pointerdown', e => { if (!e.target.closest?.('.evz28')) return; const v = aEv(); if (!v) return; clearTimeout(doigt); doigt = setTimeout(() => { v.doigt = 1; v.tenu = 1; }, 240); }, true);
  for (const n of ['pointerup', 'pointercancel', 'blur']) addEventListener(n, () => { clearTimeout(doigt); const v = S() && aEv(); if (v?.doigt) { v.doigt = 0; setTimeout(() => { v.tenu = 0; }, 60); } }, true);

  /* la scène finie : elle compte comme la première étape, et la lumière part vers la deuxième. C'est lui qui touche la leçon */
  A.eveil26 = () => { const s = S(), v = api.vue(), neuf = v.fini && !window.INTRO28(); if (v.de !== 'sentier') return A.retour(); if (!v.fini) return A.retour(); s.intro28 = 1; s.pile = [{ n: 'sentier' }]; s.anime = neuf; api.dessine(false); if (neuf) { vib([10, 50, 16]); setTimeout(() => vivant(s) && api.vue().n === 'sentier' && api.dire('Première étape faite. Touche la suivante'), 2300); } };

  /* ================= UN PAYSAGE PAR SENTIER ================= */
  /* r : largeur sur hauteur ; P : le chemin dans la peinture, du bas vers le haut ; som : là où il mène */
  const PAYS28 = {
    colline: { r: .478, P: [[.5, .9], [.5, .835], [.6, .734], [.66, .68], [.65, .63], [.56, .577], [.6, .53], [.63, .48], [.53, .435]], som: [.52, .245], ciel: '#82cdc8', sol: '#b9b0cf' },
    village: { r: .478, P: [[.48, .95], [.58, .87], [.6, .79], [.65, .71], [.66, .645], [.62, .575], [.5, .505], [.66, .455]], som: [.5, .24], ciel: '#7cc9c4', sol: '#b9b0cf' },
    escalier: { r: .563, P: [[.5, .94], [.58, .84], [.59, .76], [.6, .7], [.62, .64], [.6, .575]], som: [.6, .36], ciel: '#6fcbd0', sol: '#efe3dc' },
    arche: { r: .563, P: [[.5, .94], [.55, .86], [.53, .775], [.53, .715]], som: [.5, .5], ciel: '#77c5c6', sol: '#d9cbd8' },
    riviere: { r: .563, P: [[.62, .93], [.55, .85], [.66, .76], [.56, .67]], som: [.5, .4], ciel: '#68cdd2', sol: '#2d9a94' },
    ruelle: { r: .563, P: [[.5, .94], [.46, .84], [.47, .76], [.45, .69], [.45, .635]], som: [.45, .5], ciel: '#63c8cb', sol: '#f1e1d6' },
    pave: { r: .563, P: [[.5, .94], [.56, .86], [.54, .78], [.57, .71], [.58, .665]], som: [.58, .52], ciel: '#74c9cb', sol: '#e6d8d4' } };
  PAYS28.kasbah = { r: .478, P: [[.47, .9], [.5, .78], [.6, .65], [.53, .575], [.66, .485], [.52, .425]], som: [.53, .3], ciel: '#82cdc8', sol: '#5d8a4c' };
  const DE28 = { fond: 'kasbah', priere: 'escalier', wudu: 'riviere', arabe: 'arche' }, LIVRE28 = ['colline', 'village', 'pave', 'ruelle', 'pave', 'escalier', 'arche', 'riviere'];
  const pays28 = s => DE28[s.id] || (s.livre ? LIVRE28[(s.chap - 1) % LIVRE28.length] : null);
  X.pays28 = { PAYS28, pays28 };
  const courbe = l => { let d = `M${l[0][0].toFixed(1)} ${l[0][1].toFixed(1)}`; for (let i = 0; i < l.length - 1; i++) { const p = l[i - 1] || l[i], a = l[i], b = l[i + 1], c = l[i + 2] || b; d += `C${(a[0] + (b[0] - p[0]) / 6).toFixed(1)} ${(a[1] + (b[1] - p[1]) / 6).toFixed(1)} ${(b[0] - (c[0] - a[0]) / 6).toFixed(1)} ${(b[1] - (c[1] - a[1]) / 6).toFixed(1)} ${b[0].toFixed(1)} ${b[1].toFixed(1)}`; } return d; };
  const sentA = E.sentier;
  E.sentier = v => { const r = sentA(v), st0 = S(), s = sen(st0.mon), nom = pays28(s), Q = PAYS28[nom]; if (!Q) return r;
    const t = tpl(r.corps), m = t.content.querySelector('.montee'); m.querySelectorAll(':scope > svg,:scope > canvas').forEach(e => e.remove()); m.querySelectorAll('.n-test0,.n-compil,.n-test1').forEach(e => e.remove());
    const nd = [...m.querySelectorAll('.noeud')], N = nd.length, e0 = st0.opt.gros ? 1.14 : 1, W = (api.boite.clientWidth || 340) / e0, Z = (api.boite.clientHeight || 700) / e0, H = Math.max(Z * 1.28, N > 4 ? 1040 : 900), w = H * Q.r, cx = Q.P.reduce((a, p) => a + p[0], 0) / Q.P.length, g = Math.max(W - w, Math.min(0, W / 2 - cx * w)), at = p => [g + p[0] * w, p[1] * H];
    m.style.height = H + 'px';
    /* les étapes, à pas égaux sur le chemin ; plus loin, plus petites */
    const P = Q.P.map(at), lg = [0]; for (let i = 1; i < P.length; i++) lg.push(lg[i - 1] + Math.hypot(P[i][0] - P[i - 1][0], P[i][1] - P[i - 1][1]));
    const sur = u => { const L = u * lg.at(-1); let i = 1; while (i < P.length - 1 && lg[i] < L) i++; const q = (L - lg[i - 1]) / (lg[i] - lg[i - 1]); return [P[i - 1][0] + (P[i][0] - P[i - 1][0]) * q, P[i - 1][1] + (P[i][1] - P[i - 1][1]) * q]; };
    const pas = nd.map((_, n) => N < 2 ? sur(.3) : (u => sur(.06 + .94 * u))(1 - (1 - n / (N - 1)) ** 1.12)), ok = nd.map(e => e.classList.contains('ok')), der = ok.lastIndexOf(true), ou = nd.findIndex(e => e.classList.contains('ici')), anime = st0.anime && der >= 0;
    nd.forEach((e, n) => { const [x, y] = pas[n]; e.style.left = x + 'px'; e.style.top = y + 'px'; e.style.setProperty('--e', (1 - .26 * n / Math.max(1, N - 1)).toFixed(2)); const dr = n === ou ? x < W * .52 : n % 2 === 0; e.classList.toggle('g', dr); e.classList.toggle('d', !dr); e.style.setProperty('--m', Math.min(n === ou ? 190 : 150, (dr ? W - x : x) - (n === ou ? 60 : 46)) + 'px'); if (n !== ou) { const sm = e.querySelector('.l small:not(.tu)'); sm?.remove(); } });
    const avant = [W * .5, H + 30], seg = (a, b) => { const l = []; const ya = a < 0 ? avant[1] : pas[a][1], yb = pas[b][1]; for (let i = 0; i <= 14; i++) { const u = i / 14, y = ya + (yb - ya) * u; let x = null; for (let j = 1; j < P.length; j++) if (y <= P[j - 1][1] && y >= P[j][1]) { x = P[j - 1][0] + (P[j][0] - P[j - 1][0]) * (P[j - 1][1] - y) / (P[j - 1][1] - P[j][1]); break; } l.push([x ?? avant[0] + (P[0][0] - avant[0]) * borne((avant[1] - y) / (avant[1] - P[0][1])), y]); } return l; };
    const trait = pas.map((_, n) => { const d = courbe(seg(n - 1, n).filter((_, i) => i % 2 === 0)), fait = n <= (ou < 0 ? der : ou); return fait ? `<g class="or28 ${anime && n === ou ? 'va28' : ''}"><path d="${d}" pathLength="100"/><path d="${d}" pathLength="100"/></g>` : `<path class="pt28" d="${d}"/>`; }).join('');
    const som = t.content.querySelector('.sommet'), [sx, sy] = at(Q.som); if (som) { som.style.cssText = `top:${sy}px;left:${borne(sx, 84, W - 84)}px`; }
    m.insertAdjacentHTML('afterbegin', `<div class="pay28" style="left:${g}px;width:${w}px;height:${H}px"><img src="img/p-${nom}.webp" alt=""></div><svg class="ch28" width="${W}" height="${H}" viewBox="0 0 ${W} ${H}" aria-hidden="true">${trait}</svg>`);
    const arrive = st0.arr28 === s.id; if (arrive) { m.insertAdjacentHTML('afterend', `<div class="nom28" role="status"><b>${esc(s.nom)}</b><span>${s.livre ? 'Chapitre ' + s.chap : pl(s.pas.length, 'étape')}</span></div>`); r.vers = null; }
    r.pied = r.pied.replace(/<button[^>]*d_motive[^]*?<\/button>/, ''); r.corps = t.innerHTML; r.cl = (r.cl || '').replace('mont25', '') + ' pays28'; r.type = 'rien';
    r.apres = z => { z.style.setProperty('--sol', Q.sol); const im = z.querySelector('.pay28'), glisse = () => { im.style.transform = `translateY(${(z.scrollTop * .06).toFixed(1)}px)`; }; z.addEventListener('scroll', glisse, { passive: true }); glisse();
      if (arrive) { st0.arr28 = null; const ici = z.querySelector('#ici') || z.querySelector('.noeud'), but = borne((ici ? parseFloat(ici.style.top) : H) - z.clientHeight * .6, 0, z.scrollHeight - z.clientHeight); z.scrollTop = 0; let t0 = 0, rompu = 0; const stop = () => { rompu = 1; }; z.addEventListener('pointerdown', stop, { once: true }); const pas = m => { if (!z.isConnected || rompu) return fini(); t0 ||= m; const q = borne((m - t0 - 900) / 2600), e = q < .5 ? 4 * q ** 3 : 1 - (-2 * q + 2) ** 3 / 2; z.scrollTop = but * e; if (q < 1) return requestAnimationFrame(pas); fini(); }, fini = () => { z.closest('.app')?.classList.add('la28'); }; requestAnimationFrame(pas); setTimeout(() => z.isConnected && fini(), 4200); } else z.closest('.app')?.classList.add('la28');
      if (anime) { const i = z.querySelector('#ici'); i?.classList.add('att25'); vib(14); setTimeout(() => { z.querySelector('.va28')?.classList.add('part28'); }, 350); setTimeout(() => { i?.classList.remove('att25'); vib(10); }, 1900); } };
    return r; };
  const monA = A.mon; A.mon = id => { S().arr28 = id; monA(id); };
  /* Aujourd'hui aussi change de paysage avec le sentier */
  const jourP = E.jour; E.jour = v => { const r = jourP(v); window.Voyage.pays(pays28(sen(S().mon))); return r; };

  /* ================= DEUX FAMILLES, PUIS LES GROUPES ================= */
  Object.assign(GENS, { f1: ['Sara', 'p_flower-tulip', '#b8478c'], f2: ['Ibrâhîm', 'p_rocket-launch', '#2f6fb0'], f3: ['Khadîja', 'p_star', '#d08a1f'], gfoyer: ['Mon foyer', 'Home', '#2f8a78', 1] });
  for (const [k, f, h, l, on] of [['f1', 'coupoles', 1, 1, 1], ['f2', 'tente', 0, 1, 1], ['f3', 'pointe', 0, 0, 0]]) { X.maisons[k] = { f, h, l }; X.plus[k] = !!on; }
  const FOYER = ['moi', 'f1', 'f2', 'f3'], lieuxA = X.lieux;
  X.lieux = () => { const s = S(); if (s.sansGroupe) return lieuxA(); if (s.proches) s.proches.foyer = FOYER; const ou = X.vil().ou; return [['famille', 'Famille', 'Home'], ['foyer', 'Foyer', 'Heart'], ou === 'amis' ? ['amis', 'Amis', 'Gens'] : ou === 'loin' ? ['loin', 'Cousins', 'Gens'] : ['groupes', 'Groupes', 'Gens']]; };
  const lieuA = A.lieu24; A.lieu24 = k => { const s = S(); if (k === 'groupes' || (k === X.vil().ou && ['amis', 'loin'].includes(k))) { s.feuille = 'groupes28'; return api.dessine(); } lieuA(k); };
  F.groupes28 = () => `<h2>Tes groupes</h2><div class="gp28">${[['amis', 'Amis', X.outils.AMIS], ['loin', 'Cousins', X.outils.COUSINS]].map(([k, n, l]) => `<button data-a="groupe28:${k}"><span class="pile26">${l.slice(0, 4).map(q => rond(q)).join('')}</span><b>${n}</b><small>${l.length}</small>${ic('Right')}</button>`).join('')}</div><button class="pale" data-a="feuille:ajouter">${ic('Ajout')}Nouveau groupe</button>`;
  A.groupe28 = k => { S().feuille = null; lieuA(k); }; NOM.groupes28 = 'Tes groupes';

  /* ================= LA MASJID : la même pour tout le village. On voit les siens, assis, et sa place qui attend ================= */
  const FEMMES = ['mere', 'soeur', 'gmere', 'tan', 'cousine', 'cousi', 'niece', 'c1', 'c3', 'c5', 'c7', 'c9', 'f1', 'f3'];
  /* ceux qui suivent la même leçon sont côte à côte */
  const assis = l => { const g = {}; for (const k of l) (g[la(k)[0]] ||= []).push(k); return Object.values(g).sort((a, b) => b.length - a.length); };
  const RANG28 = { h: [.625, .86], f: [.835, 1.04] };
  E.masjid27 = v => { const s = S(), d = s.v27 || {}, ou = v.ou === 'foyer' ? 'foyer' : 'famille', tous = (ou === 'foyer' ? FOYER : X.dansF()).filter(k => k !== 'moi' && la(k)), plein = v.plein, gens = plein ? s.att29 || (ou === 'foyer' ? FOYER : X.dansF()).filter(k => k !== 'moi').slice(0, 7) : tous;
    const range = (l, c) => { const [y, e] = RANG28[c], g = plein ? [l] : assis(l), n = l.length + (c === 'h' ? 1 : 0), pas = Math.min(.25, .86 / Math.max(1, n)), x0 = .5 - pas * (n - 1) / 2; let i = 0, h = ''; const mil = c === 'h' ? Math.ceil((n - 1) / 2) : -1, pl = [];
      for (const q of g) for (const k of q) { if (i === mil) pl.push([null, i++]); pl.push([k, i++, q]); } if (mil >= i) pl.push([null, i]);
      for (const [k, j, q] of pl) { const x = x0 + pas * j, st = `left:${(x * 100).toFixed(1)}%;top:${(y + (j % 2 ? .012 : 0)) * 100}%;--e:${e};--d:${j * .09}s`; h += k ? `<button class="as28" style="${st}" data-a="feuille:joindre27/${k}" aria-label="Apprendre avec ${GENS[k][0]}${la(k) ? ', ' + la(k)[0] : ''}"><i class="ts28 ${q.length > 1 && !plein ? q.indexOf(k) ? 'dr' : 'ga' : ''}"></i>${rond(k)}<b>${GENS[k][0]}</b></button>` : `<button class="as28 ma28 ${v.la ? 'pris' : ''}" style="${st}" data-a="${plein ? 'rien28' : 'seul27'}" aria-label="Ta place. Commencer ta leçon"><i class="ts28"></i>${v.la ? moi('moi') : `<i class="rond26 vide28">${ic('Ajout')}</i>`}<b>${v.la ? 'Toi' : 'Ta place'}</b></button>`; }
      return h; };
    const H = gens.filter(k => !FEMMES.includes(k)), Fe = gens.filter(k => FEMMES.includes(k)), lum = borne(.25 + gens.length * .12);
    const go = v.c > 0 ? `<div class="cpt28" role="status"><b>${v.c}</b><span>${esc(SOIR[st().choix ?? 0][0])}</span></div>` : '';
    return { scene: 'dunes', type: 'rien', seul: 1, cl: 'mj27 mj28', corps: `<div class="sal28" style="--l:${lum}"><img src="img/p-salle.webp" alt=""><u></u><div class="pl28">${range(H, 'h')}${range(Fe, 'f')}</div></div><header class="tete">${bt('retour', 'Back', 'Retour', 'verre')}<h1>La masjid</h1><span class="droite">${plein ? '' : bt('feuille:voir27', d.cache ? 'Lock' : 'Eye', d.cache ? 'Tu es caché. Changer' : 'On te voit. Changer', 'verre')}</span></header>${go || (plein ? '' : `<button class="nb28" data-a="feuille:grande27">${ic('Mosquee')}<b>${nb(String((d.lecons || 1860)))}</b> leçons apprises ici</button>`)}`,
      pied: plein ? '' : `<button class="plein" data-a="seul27">${ic('PlayFilled')}M’asseoir et apprendre</button><button class="pale" data-a="va:soir28">${ic('Lanterne')}Ce soir, tous ensemble</button>` }; };
  A.rien28 = () => {};
  F.grande27 = () => { const d = S().v27 || { niv: 2, lecons: 1860 }, n = d.vu || d.niv; return `<div class="cg27"><img src="${I('m' + n)}" alt="" class="n${n}"></div><h2>La masjid de toute la famille</h2><p>La même pour tous. Chaque leçon de chacun la fait grandir.</p><div class="niv27">${[1, 2, 3].map(q => `<button data-a="niv27:${q}" class="${n === q ? 'on' : ''} ${q > d.niv ? 'loin' : ''}" aria-label="Étape ${q}"><img src="${I('m' + q)}" alt=""></button>`).join('')}</div><div class="bar27"><i style="width:${d.lecons / 25}%"></i></div><small class="ex27">Encore ${nb(String(2500 - d.lecons))} leçons, tous ensemble, et elle grandit</small>`; }; NOM.grande27 = 'La masjid de la famille';

  /* ================= LE RENDEZ-VOUS DU SOIR : une heure, une leçon, tout le monde ================= */
  const SOIR = [['La prière', 'tapis', '12 min'], ['Le bon comportement', 'dattes', '9 min'], ['Les ablutions', 'eau', '14 min']];
  const VIENT = ['mere', 'pere', 'soeur', 'gpere', 'gmere', 'frere', 'petit', 'onc', 'tan'], OUI = ['mere', 'pere', 'soeur', 'gmere'];
  const lant = (on, c) => `<svg viewBox="0 0 48 64" aria-hidden="true"><path d="M24 2v8" stroke="#f6d9a0" stroke-width="2.500"/><path d="M14 18C15 12 20 10 24 9c4 1 9 3 10 9z" fill="#e0a94e"/><path d="M12 18h24v3H12z" fill="#f4c970"/><path d="M14 21h20l3 24H11z" fill="${on ? '#ffe7a8' : '#40477a'}"/><path d="M14 21h20l3 24H11zM24 21v24M12.500 33h23" fill="none" stroke="#e0a94e" stroke-width="2"/><path d="M10 45h28l-3 7H13z" fill="#e0a94e"/>${on ? `<path d="M24 41c-5 0-6-4-4-7 1 1 2 1 2-1 0-3 1-5 3-6 0 3 4 5 4 9 0 3-2 5-5 5z" fill="#f58a2e"/>` : ''}</svg>`;
  E.soir28 = v => { const s = S(), q = st(), mien = q.soir, l = ['moi', ...VIENT.filter(k => k in GENS)], c = SOIR[q.choix ?? 0], n = OUI.length + (mien ? 1 : 0), jours = ['L', 'M', 'M', 'J', 'V', 'S', 'D'];
    return { scene: 'dunes-nuit', type: 'rien', seul: 1, cl: 'so28', corps: `<img class="int27" src="img/p-soir.webp" alt=""><header class="tete">${bt('retour', 'Back', 'Retour', 'verre')}<h1>Ce soir, ensemble</h1><span></span></header>
      <div class="he28"><b>20:30</b><span>${mien ? 'Tu viens. On te prévient' : `${n} viennent déjà`}</span></div><div class="lt28">${l.map((k, i) => { const on = k === 'moi' ? mien : OUI.includes(k); return `<span class="${on ? 'on' : ''} ${k === 'moi' ? 'mo' : ''}" style="--i:${i}">${lant(on)}${rond(k)}<b>${GENS[k][0]}</b></span>`; }).join('')}</div>
      <button class="ch28b" data-a="feuille:choix28"><i ${img(c[1])}></i><span><small>${q.choix === null ? 'Choisie par Mère' : 'Ton choix'} · ${c[2]}</small><b>${c[0]}</b></span>${ic('Pen')}</button>
      <div class="sm28">${jours.map((j, i) => `<span class="${i < 4 && q.semaine[i] ? 'on' : ''} ${i === 4 ? 'au' : ''}"><i></i>${j}</span>`).join('')}</div>`,
      pied: mien ? `<button class="plein" data-a="heure28">${ic('PlayFilled')}Voir ce qui se passe à 20:30</button><button class="to28 ${q.soirs ? 'on' : ''}" data-a="soirs28" aria-pressed="${!!q.soirs}"><i></i>Tous les soirs</button>` : `<button class="plein" data-a="viens28">${ic('Lanterne')}Je viens</button><button class="to28 ${q.soirs ? 'on' : ''}" data-a="soirs28" aria-pressed="${!!q.soirs}"><i></i>Tous les soirs</button>` }; };
  api.NOMV && (api.NOMV.soir28 = 'Ce soir, ensemble');
  A.viens28 = () => { st().soir = 1; api.dessine(); vib([10, 60, 14]); api.dire('Ta lanterne est allumée'); };
  A.soirs28 = () => { st().soirs = st().soirs ? 0 : 1; api.dessine(); vib(8); };
  F.choix28 = () => `<h2>La leçon de ce soir</h2><div class="cx28">${SOIR.map(([t, im, d], i) => `<button data-a="choix28:${i}" class="${(st().choix ?? 0) === i ? 'on' : ''}" aria-pressed="${(st().choix ?? 0) === i}"><i ${img(im)}></i><span><b>${t}</b><small>${d}</small></span></button>`).join('')}</div><p>Chacun choisit à son tour. Ce soir Mère, demain toi.</p>`; NOM.choix28 = 'La leçon de ce soir';
  A.choix28 = i => { st().choix = +i; S().feuille = null; api.dessine(); api.dire('Proposé à tout le monde'); };
  /* à l'heure dite : la masjid se remplit, trois secondes, et la leçon part chez tous en même temps */
  A.heure28 = () => { const s = S(); s.feuille = s.notif = null; const v = { n: 'masjid27', plein: 1, la: 1, c: 5 }; s.pile.push(v); api.dessine(); vib([12, 80, 12]); const pas = () => { if (!vivant(s) || api.vue() !== v) return; v.c--; if (v.c > 0) { const b = api.q$('.cpt28 b'); if (b) { b.textContent = v.c; b.style.animation = 'none'; void b.offsetWidth; b.style.animation = ''; } vib(6); return setTimeout(pas, 1000); } s.salle27 = { l: ['pere', 'mere', 'soeur', 'gmere'], arr: 1, soir: 1 }; s.pile = [{ n: 'jour' }]; A.reprendre(); vib([20, 50, 20]); }; setTimeout(pas, 1400); };

  /* ================= CE QU'ON CONSTRUIT TOUS ENSEMBLE ================= */
  const PROJ = [['Un puits', 'puits', 60, ['mere', 'pere', 'gpere', 'soeur']], ['Une bibliothèque', 'biblio', 120, []]];
  F.projet28 = () => { const s = S(), q = st(), fini = q.projet >= 60, [n, im, but, qui] = PROJ[0], f = borne(q.projet / but), lum = (s.v27?.lum ?? 14), don = Math.min(5, but - q.projet, lum);
    return `<div class="pj28"><img src="${I(im)}" alt=""><img class="co" src="${I(im)}" alt="" style="clip-path:inset(${(1 - f) * 100}% 0 0 0)"></div><h2>${fini ? 'Le puits est au village' : 'Un puits pour le village'}</h2>${fini ? '<p>Vous l’avez construit ensemble.</p>' : ''}<div class="pb28"><i style="width:${f * 100}%"></i><b>${ic('Star')}${q.projet} sur ${but}</b></div><div class="pg28">${[...(q.moi ? ['moi'] : []), ...qui].map(k => rond(k)).join('')}<span>ont donné</span></div>${fini ? `<button class="plein" data-a="feuille:">${ic('Check')}Al-hamdou lillah</button><p class="su28">Ensuite : une bibliothèque</p>` : `<button class="plein" data-a="donne28" ${don > 0 ? '' : 'disabled'}>${ic('Star')}Donner ${pl(don, 'lumière')}</button><p>Tu en as ${lum}. Une leçon en donne 3, et 6 à plusieurs.</p>`}`; }; NOM.projet28 = 'Construire ensemble';
  A.donne28 = () => { const s = S(), q = st(), v = s.v27 ||= { lum: 14 }, n = Math.min(5, 60 - q.projet, v.lum ?? 14); if (n <= 0) return; v.lum = (v.lum ?? 14) - n; q.projet += n; q.moi = 1; const fini = q.projet >= 60; api.dessine(); vib(fini ? [20, 60, 20, 60, 40] : 12); const e = api.q$('.pj28'); e?.classList.add(fini ? 'fait' : 'plus'); };
  const porteA = X.porte28 = z => { const e = z.querySelector('.v26'), q = e?._m; if (!q || X.vil().ou !== 'famille') return; e.querySelector('.pro28')?.remove(); const f = borne(st().projet / 60), w = q.w * .4; e.insertAdjacentHTML('beforeend', `<button class="pro28 ${f >= 1 ? 'fait' : ''}" data-a="feuille:projet28" style="left:${q.x - q.w * .5 - w * 1.05}px;top:${q.y - w * 1.12}px;width:${w}px" aria-label="Le puits, construit ensemble, ${Math.round(f * 100)} pour cent"><img src="${I('puits')}" alt=""><img class="co" src="${I('puits')}" alt="" style="clip-path:inset(${(1 - f) * 100}% 0 0 0)">${f < 1 ? `<u><i style="width:${f * 100}%"></i></u>` : ''}</button>`); };
  const ecrB = X.ecran; X.ecran = () => { const r = ecrB(), ap = r.apres, p0 = X.porte; r.apres = z => { ap?.(z); porteA(z); }; if (!p0._28) { const f = z => { p0(z); porteA(z); }; f._28 = 1; X.porte = f; } return r; };

  /* ================= LE GRAND JOUR : on voit chaque fleur s'ouvrir, puis ce qu'on a gagné ================= */
  const TEINT = ['#f58f97', '#f2703f', '#fff3dc', '#f6b945', '#d565a5'];
  X.floraison = (z, b) => { const s = S(), H = b.offsetHeight, W = b.clientWidth, P = []; (b._pl || []).forEach((p, i) => { for (let j = 0; j < 5; j++) { const a = (i * 2.3 + j * 1.256) % 6.283; P.push([p.x + Math.cos(a) * p.h * (.42 + j % 2 * .12), p.y - 2 + Math.sin(a) * p.h * .1 + (j % 3) * 4, p.h * (.085 + (j * 7 % 4) * .018)]); } });
    for (let i = 0; i < 12; i++) P.push([W * (.04 + .92 * ((i * 61.8) % 100) / 100), H * (.42 + .5 * ((i * 37) % 100) / 100), 8 + i % 3 * 2.5]); P.sort((a, c) => a[1] - c[1]);
    const y0 = P[0]?.[1] || 0, dy = (P.at(-1)?.[1] || 1) - y0 || 1; const svg = P.map(([x, y, r], i) => `<i style="left:${x.toFixed(0)}px;top:${y.toFixed(0)}px;--r:${r.toFixed(0)}px;--d:${(3.2 + (y - y0) / dy * 4 + (i % 4) * .12).toFixed(2)}s"><svg viewBox="-12 -12 24 24">${[0, 1, 2, 3, 4].map(k => `<ellipse cx="0" cy="-6.300" rx="4.600" ry="5.600" transform="rotate(${k * 72})" fill="${TEINT[i % 5]}"/>`).join('')}<circle r="2.800" fill="${i % 5 === 2 ? '#f6b945' : '#fff3dc'}"/></svg></i>`).join('');
    b.insertAdjacentHTML('beforeend', `<div class="flo28" aria-hidden="true">${svg}</div>`);
    setTimeout(() => { if (!vivant(s) || !b.isConnected) return; z.querySelector('.bravo26')?.remove(); z.insertAdjacentHTML('beforeend', `<div class="gain28" role="status"><svg class="gagne28" viewBox="-36 -52 72 62" aria-hidden="true">${O.BATI.pergola(0, 4, 1)}</svg><b>La pergola est au village</b><span>Gagnée ensemble, pour toujours</span></div>`); vib([14, 70, 14, 70, 30]); }, 8600); };

  /* ================= LE JARDIN : un cadeau par jour, arroser chez les autres ================= */
  A.cadeau28 = () => { const s = S(); s.feuille = 'cadeau28'; api.dessine(); vib([8, 40, 8]); };
  F.cadeau28 = () => `<div class="of27 pop28"><img src="${I('oranger')}" alt=""></div><h2>Mère t’offre un oranger</h2><div class="let28">${rond('mere')}<p>« Barak Allahou fik pour ta leçon d’hier »</p></div><button class="plein" data-a="pose28">${ic('Heart')}Le planter chez moi</button>`; NOM.cadeau28 = 'Un cadeau pour toi';
  A.pose28 = () => { const s = S(), d = s.v27; s.feuille = null; d.cadeau = 1; d.objs.push({ o: 'oranger', x: .68, y: .86, neuf: 1 }); api.dessine(); vib([8, 60, 14]); api.dire('Fais-le glisser où tu veux'); };
  A.arrose28 = k => { const s = S(), q = st(), sol = api.q$('.sol27'); if (!sol || (q.eau ||= {})[k]) return api.dire('Déjà arrosé aujourd’hui'); q.eau[k] = 1; vib([6, 50, 6, 50, 6]); sol.insertAdjacentHTML('beforeend', `<div class="arr28" aria-hidden="true">${Array.from({ length: 34 }, (_, i) => `<u style="left:${(i * 37 + 5) % 98}%;--y:${56 + i * 23 % 40}%;--d:${(i * .057).toFixed(2)}s"></u>`).join('')}${Array.from({ length: 12 }, (_, i) => `<i style="left:${(i * 29 + 8) % 92}%;top:${58 + i * 17 % 38}%;--d:${(1.1 + i * .12).toFixed(2)}s"><svg viewBox="-12 -12 24 24">${[0, 1, 2, 3, 4].map(k => `<ellipse cy="-6.300" rx="4.600" ry="5.600" transform="rotate(${k * 72})" fill="${TEINT[i % 5]}"/>`).join('')}<circle r="2.800" fill="#fff3dc"/></svg></i>`).join('')}</div>`); api.dire(`Le jardin de ${GENS[k][0]} fleurit grâce à toi`); };

  /* ================= L'ENTRAIDE : quelqu'un qui l'a déjà apprise répond ================= */
  F.aide28 = () => { const s = S(), q = st().aide; return q ? `<div class="att27">${rond(q, 'gd')}</div><h2>${GENS[q][0]} a ta question</h2><p>La réponse arrive ici, avec sa voix. Continue ta leçon.</p><button class="plein" data-a="feuille:">${ic('Check')}D’accord</button>` : `<h2>Demande à qui sait déjà</h2><p>Ils ont déjà appris cette leçon.</p><div class="ad28">${['gpere', 'mere', 'onc'].map(k => `<button data-a="aide28:${k}">${rond(k, 'gd')}<b>${GENS[k][0]}</b></button>`).join('')}</div>`; }; NOM.aide28 = 'Demander de l’aide';
  A.aide28 = k => { const s = S(), q = st(); q.aide = k; api.dessine(); vib(12); setTimeout(() => { if (!vivant(s)) return; q.aide = null; if (s.feuille === 'aide28') s.feuille = null; s.notif = { qui: k, nom: 'Ta question', t: `${GENS[k][0]} a répondu · 0:14`, a: 'rep28:' + k }; api.dessine(); }, 5200); };
  A.rep28 = k => { const s = S(); s.notif = null; api.dessine(); api.dire(`${GENS[k][0]} t’explique. Maquette, sans son`); };
  const ditA = A.dit27; A.dit27 = t => { if (!/question/.test(t)) return ditA(t); S().feuille = 'aide28'; api.dessine(); };

  /* ================= démonstrations ================= */
  const D = api.DEMO, ouvre = (n, f) => ['', () => { f?.(S()); S().pile = [{ n }]; }];
  D.v28pluie = ouvre('sentier', s => { s.faits.fond = 0; s.intro28 = 0; setTimeout(() => vivant(s) && A.d_motive('sentier'), 60); });
  D.v28suite = ouvre('sentier', s => { s.faits.fond = 0; s.intro28 = 1; s.anime = true; });
  for (const [k, id] of [['jhadiths', 'nawawi-1'], ['jpriere', 'priere'], ['jwudu', 'wudu'], ['jarabe', 'arabe'], ['jruelle', 'nawawi-2']]) D['v28' + k] = ouvre('jour', s => { s.mon = id; });
  for (const [k, id] of [['hadiths', 'nawawi-1'], ['hadiths2', 'nawawi-2'], ['hadiths3', 'nawawi-3'], ['priere', 'priere'], ['wudu', 'wudu'], ['arabe', 'arabe']]) D['v28' + k] = ouvre('jour', s => { setTimeout(() => vivant(s) && A.mon(id), 60); });
  D.v28fini = ouvre('jour', s => { s.faits.fond = 3; s.leconJour = true; s.arrive = true; s.cam = 2; api.CARTES.forEach((_, i) => s.sus.add(i)); });
  D.v28index = ['', () => { S().pile = [{ n: 'jour' }, { n: 'd_guide' }, { n: 'd_ordre', g: 'priere' }, { n: 'd_pas', g: 'priere', i: 8 }]; }]; D.v28dua = ouvre('coran');
  D.v28soir = ouvre('soir28'); D.v28viens = ouvre('soir28', s => { st().soir = 1; }); D.v28heure = ouvre('jour', s => { setTimeout(() => { if (!vivant(s)) return; s.notif = { i: 'Lanterne', nom: 'C’est l’heure', t: 'Mère et 5 autres t’attendent', a: 'heure28' }; api.dessine(); }, 700); });
  D.v28masjid = ['', () => { S().pile = [{ n: 'famille' }, { n: 'masjid27' }]; }]; D.v28foyer = ouvre('famille', s => { X.vil().ou = 'foyer'; }); D.v28groupes = ouvre('famille', s => { s.feuille = 'groupes28'; });
  D.v28puits = ouvre('famille', s => { s.feuille = 'projet28'; }); D.v28jour = ouvre('famille', s => { s.tous25 = true; s.pluie26 = 'tous'; });
  D.v28jardin = ['', () => { S().pile = [{ n: 'famille' }, { n: 'jardin27', k: 'moi' }]; }]; D.v28chez = ['', () => { S().pile = [{ n: 'famille' }, { n: 'jardin27', k: 'mere' }]; }]; D.v28aide = ouvre('jour', s => { setTimeout(() => { if (!vivant(s)) return; A.joint27('la', 'pere'); s.feuille = 'aide28'; api.dessine(); }, 60); });
});
(window.NEUFS_LOTS = window.NEUFS_LOTS || []).unshift(
  { v: 28, k: 'v28a', demo: 'v28pluie', nom: 'La pluie, puis ton sentier', i: 'Goutte', im: 'dunes', d: 'Touche pour avancer, garde le doigt pour faire pause.' },
  { v: 28, k: 'v28b', demo: 'v28hadiths', nom: 'Un nouveau sentier, un nouveau paysage', i: 'Montee', im: 'p-colline', d: 'Les 40 hadiths mènent à la masjid sur la colline.' },
  { v: 28, k: 'v28c', demo: 'v28hadiths2', nom: 'Chapitre 2, un autre village', i: 'Path', im: 'p-village', d: 'Chaque chapitre a le sien.' },
  { v: 28, k: 'v28d', demo: 'v28jhadiths', nom: 'Aujourd’hui change aussi', i: 'Sun', im: 'p-riviere', d: 'Le paysage suit ton sentier.' },
  { v: 28, k: 'v28e', demo: 'v28fini', nom: 'C’est fini pour aujourd’hui', i: 'Check', im: 'dunes-nuit', d: 'Une leçon par jour. Tu peux t’arrêter là.' },
  { v: 28, k: 'v28f', demo: 'v28soir', nom: 'Ce soir, tous ensemble', i: 'Lanterne', im: 'p-soir', d: 'Une heure, une leçon. Allume ta lanterne.' },
  { v: 28, k: 'v28g', demo: 'v28heure', nom: 'C’est l’heure', i: 'Bell', im: 'p-salle', d: 'La masjid se remplit, la leçon part chez tous.' },
  { v: 28, k: 'v28h', demo: 'v28masjid', nom: 'La masjid, pleine de monde', i: 'Mosquee', im: 'p-salle', d: 'La même pour toute la famille. Ta place t’attend.' },
  { v: 28, k: 'v28i', demo: 'v28foyer', nom: 'Deux familles, puis les groupes', i: 'Home', im: 'dunes', d: 'Tes parents et ton foyer, chacun son village.' },
  { v: 28, k: 'v28j', demo: 'v28puits', nom: 'Construire ensemble', i: 'Star', im: 'village', d: 'Chacun donne un peu de lumière. Un puits apparaît.' },
  { v: 28, k: 'v28k', demo: 'v28jour', nom: 'Le grand jour', i: 'Fleur', im: 'dunes', d: 'On voit chaque fleur s’ouvrir, puis ce qu’on a gagné.' },
  { v: 28, k: 'v28l', demo: 'v28jardin', nom: 'Ton jardin, repeint', i: 'Palmier', im: 'p-jardin', d: 'Un cadeau t’attend. Glisse, pose, range.' },
  { v: 28, k: 'v28m', demo: 'v28chez', nom: 'Chez Mère : arroser', i: 'Goutte', im: 'p-jardin', d: 'Et la flèche retour répond.' },
  { v: 28, k: 'v28n', demo: 'v27vote', nom: 'Le vote lance la leçon', i: 'PlayFilled', im: 'maison', d: 'Tout le monde a choisi : ça part tout seul.' },
  { v: 28, k: 'v28o', demo: 'v28aide', nom: 'Une question ? Quelqu’un sait', i: 'Chat', im: 'the', d: 'Celui qui l’a déjà apprise te répond.' },
  { v: 28, k: 'v28p', demo: 'v28index', nom: 'La main droite, l’index', i: 'Main', im: 'tapis', d: 'Fermée, paume vers le genou, l’index un peu courbé.' },
  { v: 28, k: 'v28q', demo: 'v28dua', nom: 'Les paumes vers le ciel', i: 'Dua', im: 'v-doua', d: 'Redessinées.' },
);
