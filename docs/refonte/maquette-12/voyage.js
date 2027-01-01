/* Le paysage du jour (maquette 23) : un seul tableau, dessiné d'un bloc. Une immense dune ; son arête est le chemin ; une lumière la monte à chaque étape finie.
   Tout est tracé, aucun être vivant, aucun objet. cam va de 0 (la leçon) à 2 (le sommet) ; le soir tombe en même temps.
   Voyage.sur(boite)  pose la toile ;  Voyage.va(k, saut, fin)  la lumière monte jusqu'à l'étape k ;  Voyage.lieu(k)  {x, y, s} de l'étape k en pixels ;  Voyage.suivi = f  appelé à chaque image */
window.Voyage = (() => {
  'use strict';
  const TAU = Math.PI * 2, toile = document.createElement('canvas'), g = toile.getContext('2d'), decor = document.createElement('canvas'), dg = decor.getContext('2d');
  toile.className = 'voy'; toile.setAttribute('aria-hidden', 'true');
  let W = 0, H = 0, R = 1, u = 1, cam = 0, lum = 0, marche = null, sale = true, dernier = 0, api = {}, vise = .47, viseA = .47, tourne = false, eclos = 0, allait = false;
  const mix = (a, b, t) => a + (b - a) * t, borne = (x, a = 0, b = 1) => Math.max(a, Math.min(b, x)), doux = t => t * t * (3 - 2 * t);
  const de = n => () => (n = (n * 16807) % 2147483647) / 2147483647;
  const hex = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16)), rgba = (c, a = 1) => `rgba(${c[0] | 0},${c[1] | 0},${c[2] | 0},${a})`, m3 = (a, b, t) => a.map((x, i) => mix(x, b[i], t));
  const lin = (c, x0, y0, x1, y1, s) => { const d = c.createLinearGradient(x0, y0, x1, y1); for (const [p, col] of s) d.addColorStop(p, col); return d; };
  const halo = (c, x, y, r, col, a) => { if (r < .5 || a <= 0) return; const d = c.createRadialGradient(x, y, 0, x, y, r); for (const [p, k] of [[0, 1], [.25, .5], [.6, .13], [1, 0]]) d.addColorStop(p, rgba(col, a * k)); c.save(); c.globalCompositeOperation = 'screen'; c.fillStyle = d; c.fillRect(x - r, y - r, r * 2, r * 2); c.restore(); };
  const enHeures = l => l.map(h => Object.fromEntries(Object.entries(h).map(([k, v]) => [k, Array.isArray(v) ? v.map(hex) : hex(v)])));
  let HEURES = [
    { ciel: ['#3f376e', '#7c5689', '#cf6f88', '#fb9a78'], clair: ['#ffa269', '#c05f78'], ombre: ['#5a4680', '#3b2f63'], pres: ['#46386f', '#1c1636'], brume: '#f39080', or: '#ffdca6' },
    { ciel: ['#232a5e', '#494a8b', '#a06b9b', '#f0a08e'], clair: ['#e08f8c', '#84568a'], ombre: ['#433d76', '#2a2854'], pres: ['#322c60', '#13142f'], brume: '#c98598', or: '#ffd79c' },
    { ciel: ['#0c1434', '#1f2c62', '#46508c', '#c08a86'], clair: ['#a987a6', '#4f4c85'], ombre: ['#2f3166', '#1a1f48'], pres: ['#232551', '#0c1129'], brume: '#7d74a2', or: '#ffd08c' },
  ]; HEURES = enHeures(HEURES); const DUNES = HEURES;
  /* un autre sentier, un autre paysage (maquette 28) : la peinture du sentier au loin, et des collines de sa couleur. f : où est l'horizon dans la peinture ; k : sa largeur */
  const soir = { brume: '#7d86a6', or: '#ffd58c' }, LIEUX = {
    colline: { f: .3, k: 1.5, cx: .53, h: [{ ciel: ['#4fb0b4', '#7cccc9', '#bfe3d2', '#f6e7bd'], clair: ['#a9cf73', '#4c9a6e'], ombre: ['#3a7f6b', '#22555a'], pres: ['#2b6a5e', '#122c3a'], brume: '#b9dcae', or: '#fff0b8' }, { ciel: ['#2f7f96', '#5fa9ae', '#bccfb0', '#f5cf98'], clair: ['#8fb866', '#3f8266'], ombre: ['#2f6a62', '#1c464f'], pres: ['#235551', '#0f2431'], brume: '#9dbf98', or: '#ffe0a0' }, { ciel: ['#12304f', '#27566f', '#5d8a8c', '#c9ad86'], clair: ['#6f9a68', '#2f6660'], ombre: ['#265257', '#163743'], pres: ['#1a4046', '#0b1a28'], brume: '#6d9186', or: '#ffd58c' }] },
    escalier: { f: .47, k: 1.25, cx: .5, h: [{ ciel: ['#58bcc6', '#8fd3d6', '#cfe6ea', '#f6e9dc'], clair: ['#c9d6f5', '#8197d2'], ombre: ['#6b7fc0', '#3f4f94'], pres: ['#4b5da6', '#1b2350'], brume: '#c6d4f0', or: '#fff0c8' }, { ciel: ['#3f86a8', '#7ba9c6', '#c3b9d3', '#f2c6b4'], clair: ['#a9b4e2', '#667bb9'], ombre: ['#5567a8', '#34427f'], pres: ['#3c4b8c', '#161d44'], brume: '#a9b0d8', or: '#ffe0b0' }, { ciel: ['#15244f', '#33477f', '#6b74a6', '#c39a98'], clair: ['#7f8bc0', '#47578f'], ombre: ['#3c4a82', '#232f60'], pres: ['#2a3568', '#0e1434'], brume: '#7480ad', or: '#ffd58c' }] },
    riviere: { f: .6, k: 1.15, cx: .5, h: [{ ciel: ['#55bfca', '#8ad5d6', '#c8e9df', '#f5ead0'], clair: ['#f1e6dc', '#b9aec6'], ombre: ['#5fa9a4', '#2b7a7e'], pres: ['#2f8a86', '#0e3742'], brume: '#bfe4da', or: '#fff3cc' }, { ciel: ['#3587a4', '#6fb0bb', '#c3c9c0', '#f4caa6'], clair: ['#dcc6c4', '#988ab0'], ombre: ['#478f92', '#22636d'], pres: ['#26706f', '#0b2b37'], brume: '#a3c4bd', or: '#ffe0aa' }, { ciel: ['#10294b', '#2a5270', '#5d8490', '#c6a188'], clair: ['#9c90b2', '#5d5a8a'], ombre: ['#2f6a75', '#184553'], pres: ['#1a4d56', '#081d2a'], brume: '#6d8f98', or: '#ffd58c' }] },
    ruelle: { f: .36, k: 1.2, cx: .5, h: [{ ciel: ['#58bfc4', '#93d5d0', '#dcead9', '#fbe8cf'], clair: ['#ffd9c6', '#e59a8d'], ombre: ['#b98aa8', '#7a5f92'], pres: ['#8f6c9b', '#33254d'], brume: '#f6cfc4', or: '#fff0c8' }, { ciel: ['#4489a6', '#86aebb', '#dcc1bd', '#f9c3a4'], clair: ['#f2b7a6', '#c27a84'], ombre: ['#936d98', '#5f4b80'], pres: ['#70548a', '#281d42'], brume: '#dba9ac', or: '#ffe0ac' }, { ciel: ['#172650', '#3f4a7e', '#7f779f', '#cf9f90'], clair: ['#b98a9a', '#775a86'], ombre: ['#5b4b80', '#3a3160'], pres: ['#40356a', '#171233'], brume: '#8f7c9f', or: '#ffd58c' }] } };
  LIEUX.village = { ...LIEUX.colline, f: .28, k: 1.6, cx: .5 }; LIEUX.arche = { ...LIEUX.ruelle, f: .6, cx: .5, k: 1.3, h: LIEUX.riviere.h }; LIEUX.pave = { ...LIEUX.arche, h: LIEUX.ruelle.h };
  let lieuIci = null, peinture = null; const choisis = n => { if (n === lieuIci) return; lieuIci = n; const L = LIEUX[n]; HEURES = L ? (L.H ||= enHeures(L.h)) : DUNES; peinture = null; sale = true; if (L) { const im = L.im ||= Object.assign(new Image(), { src: `img/p-${n}.webp` }); const ok = () => { if (lieuIci === n) { peinture = im; sale = true; } }; im.complete && im.naturalWidth ? ok() : im.addEventListener('load', ok, { once: true }); } };
  const teinte = c => { const i = Math.min(1, Math.floor(c)), t = c - i, a = HEURES[i], b = HEURES[i + 1], f = (x, y) => Array.isArray(x[0]) ? x.map((q, k) => m3(q, y[k], t)) : m3(x, y, t); return Object.fromEntries(Object.keys(a).map(k => [k, f(a[k], b[k])])); };

  /* ---------- l'arête : une seule courbe, du bas de l'écran au sommet ---------- */
  const ARETE = [[.5, .225], [.5, .262, .665, .285, .63, .352], [.585, .428, .33, .40, .4, .5], [.46, .586, .82, .64, .72, .84], [.66, .96, .4, 1.1, .5, 1.5]];
  const pts = (() => { const l = []; let [x, y] = ARETE[0]; for (const [a, b, c, d, X, Y] of ARETE.slice(1)) { for (let i = l.length ? 1 : 0; i <= 40; i++) { const t = i / 40, q = 1 - t; l.push([q ** 3 * x + 3 * q * q * t * a + 3 * q * t * t * c + t ** 3 * X, q ** 3 * y + 3 * q * q * t * b + 3 * q * t * t * d + t ** 3 * Y]); } x = X; y = Y; } return l; })();
  /* étape 0 : la leçon, 1 : les mots, 2 : le sommet (rang dans la courbe) */
  const RANG = [80, 38, 0], rang = c => c <= 1 ? mix(RANG[0], RANG[1], c) : mix(RANG[1], RANG[2], c - 1);
  const surA = r => { const i = Math.min(pts.length - 2, Math.floor(r)), t = r - i; return [mix(pts[i][0], pts[i + 1][0], t), mix(pts[i][1], pts[i + 1][1], t)]; };
  /* la caméra : ce qui est près bouge plus que ce qui est loin */
  const plan = p => { const c = cam, [fx, fy] = surA(rang(c)), z = 1 + .16 * c * p, X = mix(.4, mix(.52, .55, borne(c - 1)), borne(c)); return { z, dx: (X - fx) * p, dy: (vise - .03 * borne(c - 1) - .5 - (fy - .5)) * p, fx, fy }; };
  const pose = (P, x, y) => [W * (P.fx + (x - P.fx) * P.z + P.dx), H * (P.fy + (y - P.fy) * P.z + P.dy)];

  /* une dune : la pente à gauche, l'arête en S, la pente à droite. arete : du sommet vers le bas, en points */
  const dune = (c, P, g0, arete, d1, clair, ombre, bas, rond) => {
    const A = arete.map(([x, y]) => pose(P, x, y)), [sx, sy] = A[0], G = pose(P, ...g0), D = pose(P, ...d1), B = Math.max(H + 9, pose(P, 0, bas)[1]);
    const forme = () => { c.beginPath(); c.moveTo(G[0], B); c.lineTo(...G); if (rond) { const l = rond * W * P.z; c.bezierCurveTo(mix(G[0], sx, .52), mix(G[1], sy, .2), sx - l, sy, sx, sy); c.bezierCurveTo(sx + l, sy, mix(sx, D[0], .48), mix(sy, D[1], .8), ...D); } else { c.bezierCurveTo(mix(G[0], sx, .48), mix(G[1], sy, .14), mix(G[0], sx, .8), mix(G[1], sy, .7), sx, sy); c.bezierCurveTo(mix(sx, D[0], .13), mix(sy, D[1], .46), mix(sx, D[0], .4), mix(sy, D[1], .88), ...D); } c.lineTo(D[0], B); c.closePath(); };
    const yb = pose(P, 0, bas)[1]; forme(); c.fillStyle = lin(c, mix(G[0], sx, .4), sy, sx, yb, [[0, rgba(ombre[0])], [1, rgba(ombre[1])]]); c.fill();
    c.save(); forme(); c.clip(); c.beginPath(); c.moveTo(sx, sy - 3); for (const a of A) c.lineTo(...a); c.lineTo(W + 99, B); c.lineTo(W + 99, sy - 3); c.closePath(); c.fillStyle = lin(c, sx, sy, sx + W * .3 * P.z, yb, [[0, rgba(clair[0])], [.45, rgba(m3(clair[0], clair[1], .62))], [1, rgba(clair[1])]]); c.fill();
    /* la lumière frise l'arête, l'ombre garde un peu de chaud */
    c.lineJoin = 'round'; for (const [l, a] of [[26, .05], [14, .06], [6, .09]]) { c.beginPath(); A.forEach((q, i) => i ? c.lineTo(...q) : c.moveTo(...q)); c.strokeStyle = rgba(m3(clair[0], [255, 240, 214], .5), a); c.lineWidth = l * u; c.stroke(); }
    c.restore();
  };
  const courbe = (x, y, l, h) => { const o = []; for (const [a, b] of [[0, [[0, 0], [-.3, .24], [.42, .3], [.12, .55]]], [1, [[.12, .55], [-.2, .82], [-.62, .84], [-.4, 1.5]]]]) for (let i = a; i <= 24; i++) { const t = i / 24, q = 1 - t, f = k => q ** 3 * b[0][k] + 3 * q * q * t * b[1][k] + 3 * q * t * t * b[2][k] + t ** 3 * b[3][k]; o.push([x + l * f(0), y + h * f(1)]); } return o; };
  const LOIN = courbe(.17, .335, .16, .2), LOIN2 = courbe(.99, .325, .13, .16), PRES = courbe(.1, .8, .3, .34);
  /* les maisons des siens : deux crêtes de chaque côté du sommet. Chaque crête est une courbe connue, donc chaque maison touche le sable */
  const CRETES = [
    { x: .02, P: .5, y: t => .305 - .035 * Math.sin((t + .1) * 2.4) }, { x: .02, P: .7, y: t => .375 - .03 * Math.sin((t + .32) * 2.5) }];
  /* côté gauche : u va de 0 (le bord) à 1 (vers le milieu) ; le droit est son reflet, un peu décalé */
  const crete = (k, g, x) => { const t = g ? x : 1 - x; return CRETES[k].y(t * 1.7) + (g ? 0 : -.012); };
  const PLACES = { 1: [[1, 0, .16]], 2: [[1, 0, .14], [1, 1, .86]], 3: [[1, 0, .13], [1, 1, .86], [0, 0, .27]], 4: [[1, 0, .13], [1, 1, .87], [0, 0, .28], [0, 1, .73]], 5: [[1, 0, .12], [1, 1, .88], [0, 0, .285], [0, 1, .72], [0, 0, .07]], 6: [[1, 0, .12], [1, 1, .88], [0, 0, .285], [0, 1, .72], [0, 0, .07], [0, 1, .935]],
    10: [[1, 0, .2], [1, 1, .8], [1, 0, .07], [1, 1, .93], [0, 0, .3], [0, 1, .7], [0, 0, .175], [0, 1, .825], [0, 0, .05], [0, 1, .95]] };
  const maisons = () => { const l = (api.lumieres || []).slice(0, 10), pl = PLACES[l.length] || PLACES[10], h = Math.min(l.length <= 3 ? 92 : l.length <= 6 ? 76 : 62, H * .1 * (l.length <= 3 ? 1.2 : 1)) * Math.min(1.2, u); return l.map((q, i) => { const [k, d, x] = pl[i], P = plan(CRETES[k].P), [px, py] = pose(P, x, crete(k, !d, x)); return { ...q, n: i, k, x: px, y: py, h: h * P.z * (k ? 1 : .92) }; }); };
  /* ta maison, au bout du chemin, sur le sommet */
  const tienne = () => { const P = plan(1), [x, y] = pose(P, ...pts[0]), f = borne(cam - 1); return { ...(api.toi || {}), x, y: y + 2, h: Math.min(76, H * .108) * Math.min(1.2, u) * P.z * (1 + .3 * doux(f)), lueur: api.toi?.on && !marche ? 1 : doux(borne((lum - 1.42) / .58)) }; };
  const poser = (c, q) => { const L = q.lueur, e = q.dessin?.(L === undefined ? undefined : false); if (!e?.pret) return; const w = q.h * .75; c.fillStyle = 'rgba(24,16,60,.32)'; c.beginPath(); c.ellipse(q.x - w * .1, q.y + q.h * .012, w * .44, q.h * .045, 0, 0, TAU); c.fill(); const pose1 = i => c.drawImage(i, q.x - w / 2, q.y - q.h * (150 / 160) + q.h * .02, w, q.h); pose1(e);
    /* ta maison s'allume peu à peu, à mesure que la lumière approche : la même maison, éclairée, par-dessus */
    if (L > 0) { const a = q.dessin(true); if (a?.pret) { c.save(); c.globalAlpha = L; pose1(a); c.restore(); } } };
  const bande = (c, k, T, voile) => { const P = plan(CRETES[k].P), base = m3(T.ombre[0], T.brume, voile), clair = m3(T.clair[0], T.brume, voile * .8), trace = dy => { for (const g of [1, 0]) { c.beginPath(); for (let i = 0; i <= 30; i++) { const x = (g ? -.25 : .5) + .75 * i / 30, [px, py] = pose(P, x, crete(k, g, x)); i ? c.lineTo(px, py + dy) : c.moveTo(px, py + dy); } const [xb] = pose(P, g ? .5 : 1.25, 0), [xa] = pose(P, g ? -.25 : .5, 0); c.lineTo(xb, H); c.lineTo(xa, H); c.closePath(); const [, yt] = pose(P, 0, .27 + .07 * k); c.fillStyle = lin(c, xa, yt, g ? xb : mix(xa, xb, .7), yt + H * .16, g ? [[0, rgba(base)], [.55, rgba(m3(base, clair, .25))], [1, rgba(clair)]] : [[0, rgba(base)], [.35, rgba(m3(base, clair, .55))], [1, rgba(clair)]]); c.fill(); if (!dy) { c.save(); c.clip(); c.lineWidth = 9 * u; c.strokeStyle = rgba(m3(clair, [255, 240, 214], .5), .16); c.beginPath(); for (let i = 0; i <= 30; i++) { const x = (g ? -.25 : .5) + .75 * i / 30, q = pose(P, x, crete(k, g, x)); i ? c.lineTo(...q) : c.moveTo(...q); } c.stroke(); c.restore(); } } };
    trace(0); const l = maisons().filter(q => q.k === k); if (!l.length) return; for (const q of l) poser(c, q);
    /* le sable revient sur le pied des murs */
    c.save(); c.beginPath(); for (const q of l) c.rect(q.x - q.h * .5, q.y - 3, q.h, q.h * .2); c.clip(); trace(2.5 * u); c.restore(); };
  let etoiles = [], grain = null;
  function peinsDecor() {
    const c = dg, T = teinte(cam), P0 = plan(.34), P1 = plan(.55), P2 = plan(1), P3 = plan(1.45); c.setTransform(R, 0, 0, R, 0, 0);
    const hz = pose(P0, 0, .43)[1];
    c.fillStyle = lin(c, 0, 0, 0, hz + H * .05, [[0, rgba(T.ciel[0])], [.42, rgba(T.ciel[1])], [.8, rgba(T.ciel[2])], [1, rgba(T.ciel[3])]]); c.fillRect(0, 0, W, H);
    /* la lumière du couchant, derrière la dune ; elle descend, elle ne s'éteint jamais tout à fait */
    halo(c, W * .93, hz - H * .02, W * mix(.95, .8, cam / 2), T.or, mix(.75, .34, cam / 2)); halo(c, W * .15, hz, W * .8, T.brume, .3);
    if (peinture) { const L = LIEUX[lieuIci], w = W * L.k, h = w * peinture.naturalHeight / peinture.naturalWidth, y = Math.min(0, hz - L.f * h), x = Math.max(W - w, Math.min(0, W / 2 - L.cx * w)); c.save(); c.globalAlpha = 1; c.drawImage(peinture, x, y, w, h); c.restore(); if (cam > 0) { c.save(); c.globalCompositeOperation = 'multiply'; c.fillStyle = `rgba(${[38, 52, 108].join()},${.42 * cam})`; c.fillRect(0, 0, W, H); c.restore(); } halo(c, W * .8, hz, W * .8, T.or, .25); }
    else {
    /* la mer de sable au loin : deux longues lignes fondues dans la brume */
    for (const [y, a, ph, k] of [[.418, .012, .6, .25], [.445, .016, 2.6, .5]]) { const yy = x => pose(P0, 0, y + a * Math.sin(x / W * 4.4 + ph) * (.7 + .3 * Math.sin(x / W * 9 + ph)))[1]; c.beginPath(); c.moveTo(-9, H); for (let x = -9; x <= W + 9; x += 8) c.lineTo(x, yy(x)); c.lineTo(W + 9, H); c.closePath(); c.fillStyle = lin(c, 0, hz - H * .03, 0, hz + H * .16, [[0, rgba(m3(T.ciel[3], T.ombre[0], k))], [1, rgba(m3(T.ombre[0], T.brume, .4))]]); c.fill(); }
    }
    const voile = (col, t) => col.map(x => m3(x, T.brume, t));
bande(c, 0, T, .42); { const y = pose(plan(.5), 0, .4)[1]; c.fillStyle = lin(c, 0, y - H * .1, 0, y, [[0, rgba(T.brume, 0)], [1, rgba(T.brume, .3)]]); c.fillRect(0, y - H * .1, W, H); } bande(c, 1, T, .2);
    { const y = pose(P1, 0, .56)[1]; c.fillStyle = lin(c, 0, y - H * .14, 0, y, [[0, rgba(T.brume, 0)], [1, rgba(T.brume, .5)]]); c.fillRect(0, y - H * .14, W, H); }
    { const moi = tienne(), sable = () => dune(c, P2, [-.5, .66], pts, [1.5, .68], T.clair, T.ombre, 1.02, .085); sable(); poser(c, moi); c.save(); c.beginPath(); c.rect(moi.x - moi.h * .5, moi.y - 1, moi.h, moi.h * .12); c.clip(); c.translate(0, 3 * u); sable(); c.restore(); }
    dune(c, P3, [-.7, .92], PRES, [1.5, 1.1], [m3(T.clair[1], T.pres[0], .35), T.pres[1]], T.pres, 1.12);
    c.fillStyle = lin(c, 0, H * .56, 0, H, [[0, rgba(T.pres[1], 0)], [.3, rgba(T.pres[1], .55)], [.62, rgba(T.pres[1], .9)], [1, rgba(T.pres[1], 1)]]); c.fillRect(0, H * .56, W, H * .44);
    if (!grain) { grain = document.createElement('canvas'); grain.width = grain.height = 160; const k = grain.getContext('2d'), d = k.createImageData(160, 160), r = de(7); for (let i = 0; i < d.data.length; i += 4) { d.data[i] = d.data[i + 1] = d.data[i + 2] = r() > .5 ? 255 : 0; d.data[i + 3] = r() * 13; } k.putImageData(d, 0, 0); }
    c.fillStyle = c.createPattern(grain, 'repeat'); c.fillRect(0, 0, W, H);
  }
  const scintille = (c, x, y, r, a) => { halo(c, x, y, r * 5, [255, 236, 200], .5 * a); c.fillStyle = `rgba(255,248,232,${a})`; c.beginPath(); for (let i = 0; i < 8; i++) { const q = i * Math.PI / 4, k = i % 2 ? r * .2 : r; c.lineTo(x + Math.sin(q) * k, y - Math.cos(q) * k); } c.closePath(); c.fill(); };
  function peins(t) {
    if (sale) { peinsDecor(); sale = false; }
    g.setTransform(1, 0, 0, 1, 0, 0); g.drawImage(decor, 0, 0); g.setTransform(R, 0, 0, R, 0, 0);
    const T = teinte(cam), P2 = plan(1), P0 = plan(.34), hz = pose(P0, 0, .43)[1], nuit = borne(cam / 2);
    for (const [x, y, r, p, v] of etoiles) { const a = (.12 + nuit * .8) * (.6 + .4 * Math.sin(t * v + p)) * (1 - y * .9); if (a > .02) { const yy = y * hz * .86 + (P0.dy * .4) * H; g.fillStyle = `rgba(255,248,232,${a})`; g.beginPath(); g.arc(x * W, yy, r * u, 0, TAU); g.fill(); } }
    scintille(g, W * .24, H * (.235 - .03 * nuit), 7 * u * (1 + .06 * Math.sin(t * 1.7)), .35 + .6 * nuit);
    for (const q of [...maisons(), tienne()]) if (q.on || q.lueur > 0) { const age = eclos ? t - eclos : 99, d = q.lueur === undefined ? .5 + (q.n ?? 0) * .13 : 0, vague = age > d && age < d + 1.8 ? Math.sin(Math.PI * (age - d) / 1.8) : 0, bat = (.86 + .14 * Math.sin(t * 1.4 + (q.n ?? 9) * 2) + vague * .75) * (q.lueur ?? 1); halo(g, q.x, q.y - q.h * .26, q.h * .62, [255, 200, 120], .5 * bat); halo(g, q.x, q.y - q.h * .02, q.h * .5, [255, 214, 140], .42 * bat); }
    /* le chemin parcouru reste allumé ; ce qui reste se devine */
    const r0 = rang(lum), Q = i => pose(P2, ...surA(i)), trait = (a, b, l, col) => { g.beginPath(); let d = 1; for (let i = a; i < b; i += 1.5) { const q = Q(i); d ? g.moveTo(...q) : g.lineTo(...q); d = 0; } g.lineTo(...Q(b)); g.lineWidth = l * u; g.strokeStyle = typeof col === 'string' ? col : lin(g, 0, H * (vise + .07), 0, H * (vise + .24), [[0, rgba(...col)], [1, rgba(col[0], 0)]]); g.lineCap = 'round'; g.lineJoin = 'round'; g.stroke(); };
    if (r0 > 1) { g.setLineDash([.1, 9 * u]); trait(0, r0, 2.6, rgba(T.or, .6)); g.setLineDash([]); }
    g.save(); g.globalCompositeOperation = 'screen'; for (const [l, a] of [[30, .03], [23, .035], [17, .045], [12, .06], [8, .1], [4.5, .2]]) trait(r0, 128, l, [[255, 184, 96], a]); g.restore(); trait(r0, 128, 2, [[255, 230, 178], .95]);
    /* la lumière elle-même : elle éclaire le sable autour d'elle */
    const [lx, ly] = Q(r0), b = 1 + .04 * Math.sin(t * 1.6), fin = borne(lum - 1); halo(g, lx, ly, W * (.34 + .34 * fin) * b, [255, 170, 92], .42 + .2 * fin); halo(g, lx, ly, W * .13 * b * (1 + fin), [255, 214, 140], .85); if (marche && fin < .97 || api.nue) { g.fillStyle = '#fff6de'; g.beginPath(); g.arc(lx, ly, (4.5 + 2.5 * fin) * u, 0, TAU); g.fill(); }
    /* arrivé : une onde chaude part de ta maison et réveille celles des tiens, une par une */
    if (eclos && t - eclos < 3.2) { const a = (t - eclos) / 3.2, m = tienne(), e = 1 - (1 - a) ** 3, f = (1 - a) ** 1.6; halo(g, m.x, m.y - m.h * .3, W * (.2 + .95 * e), [255, 196, 118], .5 * f); for (let i = 0; i < 22; i++) { const w = i * 2.399, q = e * (.5 + (i * 7 % 10) / 12), x = m.x + Math.cos(w) * W * .5 * q, y = m.y - m.h * .4 + Math.sin(w) * W * .3 * q - 26 * u * a; g.fillStyle = rgba(T.or, f * .85); g.beginPath(); g.arc(x, y, (1 + i % 3 * .5) * u, 0, TAU); g.fill(); } }
    /* le sable dans la lumière, très lent */
    for (const [x, y, r, p, v] of etoiles.slice(0, 26)) { const q = (x + t * .007 * v) % 1; g.fillStyle = rgba(T.or, .42 * Math.sin(q * Math.PI)); g.beginPath(); g.arc(q * W, H * (.3 + .4 * y) + Math.sin(t * .4 + p) * 6 * u, r * .8 * u, 0, TAU); g.fill(); }
  }
  function tour(ms) {
    if (!toile.isConnected) { tourne = false; return; } requestAnimationFrame(tour);
    if (toile.hidden || document.hidden || !W) return;
    /* le tableau glisse vers sa nouvelle place, il ne saute jamais */
    const glisse = Math.abs(viseA - vise) > .0004; if (glisse) { vise += (viseA - vise) * (1 - Math.exp(-Math.min(60, ms - dernier) / 420)); sale = true; if (!marche) api.suivi?.(cam); }
    if (marche) { const f = borne((ms - marche.t0) / marche.d), e = x => doux(borne(x)); lum = mix(marche.de, marche.a, e(f * 1.22)); cam = mix(marche.de, marche.a, e((f - .16) / .84)); sale = true; if (f >= 1) { cam = lum = marche.a; const fin = marche.fin; marche = null; if (cam === 2) eclos = ms / 1000; api.suivi?.(cam); fin?.(); } else api.suivi?.(cam); }
    else if (!glisse && !(eclos && ms / 1000 - eclos < 3.3) && ms - dernier < 48) return;
    dernier = ms; peins(ms / 1000);
  }
  const taille = () => { const b = toile.parentElement; if (!b) return; const w = b.clientWidth, h = b.clientHeight; if (!w || !h) return; const r = Math.min(w > 500 ? 1.25 : 2.5, devicePixelRatio || 1); if (w === W && h === H && r === R) return; W = w; H = h; R = r; u = W / 360; for (const t of [toile, decor]) { t.width = W * R; t.height = H * R; } const a = de(41); etoiles = Array.from({ length: 90 }, () => [a(), a() ** 1.3, .5 + a() * .9, a() * TAU, .4 + a()]); sale = true; };
  new ResizeObserver(() => { taille(); if (!toile.hidden && W && performance.now() - dernier > 60) peins(performance.now() / 1000); if (!toile.hidden && W) api.suivi?.(cam); }).observe(toile);
  return api = {
    toile, pays: choisis, lumieres: [], toi: null, suivi: null, nue: false, get maisons() { return W ? [...maisons(), tienne()] : []; },
    /* l'étape en cours reste au-dessus du texte, quelle que soit la taille du téléphone */
    pose(y) { const n = borne(H ? y / H : .47, .33, .5); viseA = n; if (!allait) { vise = n; sale = true; } allait = true; },
    sur(boite) { if (toile.parentElement !== boite) boite.insertBefore(toile, boite.querySelector('.vue')); if (!tourne) { tourne = true; requestAnimationFrame(tour); } taille(); },
    montre(x) { if (!x) { allait = false; eclos = 0; } if (toile.hidden === !x) return; toile.hidden = !x; if (x) { const [w, h] = [W, H]; taille(); if (w !== W || h !== H) sale = true; if (W) { dernier = performance.now(); peins(dernier / 1000); } } },
    va(k, saut, fin, ms) { if (saut || Math.abs(k - cam) < .01) { cam = lum = k; marche = null; sale = true; api.suivi?.(cam); fin?.(); return; } marche = { de: cam, a: k, t0: performance.now(), d: ms || 3200 * Math.abs(k - cam), fin }; },
    lieu: k => { const P = plan(1), [x, y] = pose(P, ...surA(RANG[k])); return { x, y, s: P.z }; }, refait() { sale = true; }, get cam() { return cam; }, get marche() { return !!marche; },
  };
})();
