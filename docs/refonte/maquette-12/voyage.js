/* Le paysage du jour (maquette 23) : un seul tableau, dessiné d'un bloc. Une immense dune ; son arête est le chemin ; une lumière la monte à chaque étape finie.
   Tout est tracé, aucun être vivant, aucun objet. cam va de 0 (la leçon) à 2 (le sommet) ; le soir tombe en même temps.
   Voyage.sur(boite)  pose la toile ;  Voyage.va(k, saut, fin)  la lumière monte jusqu'à l'étape k ;  Voyage.lieu(k)  {x, y, s} de l'étape k en pixels ;  Voyage.suivi = f  appelé à chaque image */
window.Voyage = (() => {
  'use strict';
  const TAU = Math.PI * 2, toile = document.createElement('canvas'), g = toile.getContext('2d'), decor = document.createElement('canvas'), dg = decor.getContext('2d');
  toile.className = 'voy'; toile.setAttribute('aria-hidden', 'true');
  let W = 0, H = 0, R = 1, u = 1, cam = 0, lum = 0, marche = null, sale = true, dernier = 0, api = {}, vise = .47, tourne = false;
  const mix = (a, b, t) => a + (b - a) * t, borne = (x, a = 0, b = 1) => Math.max(a, Math.min(b, x)), doux = t => t * t * (3 - 2 * t);
  const de = n => () => (n = (n * 16807) % 2147483647) / 2147483647;
  const hex = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16)), rgba = (c, a = 1) => `rgba(${c[0] | 0},${c[1] | 0},${c[2] | 0},${a})`, m3 = (a, b, t) => a.map((x, i) => mix(x, b[i], t));
  const lin = (c, x0, y0, x1, y1, s) => { const d = c.createLinearGradient(x0, y0, x1, y1); for (const [p, col] of s) d.addColorStop(p, col); return d; };
  const halo = (c, x, y, r, col, a) => { if (r < .5 || a <= 0) return; const d = c.createRadialGradient(x, y, 0, x, y, r); for (const [p, k] of [[0, 1], [.25, .5], [.6, .13], [1, 0]]) d.addColorStop(p, rgba(col, a * k)); c.save(); c.globalCompositeOperation = 'screen'; c.fillStyle = d; c.fillRect(x - r, y - r, r * 2, r * 2); c.restore(); };
  const HEURES = [
    { ciel: ['#3f376e', '#7c5689', '#cf6f88', '#fb9a78'], clair: ['#ffa269', '#c05f78'], ombre: ['#5a4680', '#3b2f63'], pres: ['#46386f', '#1c1636'], brume: '#f39080', or: '#ffdca6' },
    { ciel: ['#232a5e', '#494a8b', '#a06b9b', '#f0a08e'], clair: ['#e08f8c', '#84568a'], ombre: ['#433d76', '#2a2854'], pres: ['#322c60', '#13142f'], brume: '#c98598', or: '#ffd79c' },
    { ciel: ['#0c1434', '#1f2c62', '#46508c', '#c08a86'], clair: ['#a987a6', '#4f4c85'], ombre: ['#2f3166', '#1a1f48'], pres: ['#232551', '#0c1129'], brume: '#7d74a2', or: '#ffd08c' },
  ].map(h => Object.fromEntries(Object.entries(h).map(([k, v]) => [k, Array.isArray(v) ? v.map(hex) : hex(v)])));
  const teinte = c => { const i = Math.min(1, Math.floor(c)), t = c - i, a = HEURES[i], b = HEURES[i + 1], f = (x, y) => Array.isArray(x[0]) ? x.map((q, k) => m3(q, y[k], t)) : m3(x, y, t); return Object.fromEntries(Object.keys(a).map(k => [k, f(a[k], b[k])])); };

  /* ---------- l'arête : une seule courbe, du bas de l'écran au sommet ---------- */
  const ARETE = [[.67, .2], [.57, .25, .755, .275, .7, .335], [.635, .405, .33, .40, .4, .5], [.46, .586, .82, .64, .72, .84], [.66, .96, .4, 1.1, .5, 1.5]];
  const pts = (() => { const l = []; let [x, y] = ARETE[0]; for (const [a, b, c, d, X, Y] of ARETE.slice(1)) { for (let i = l.length ? 1 : 0; i <= 40; i++) { const t = i / 40, q = 1 - t; l.push([q ** 3 * x + 3 * q * q * t * a + 3 * q * t * t * c + t ** 3 * X, q ** 3 * y + 3 * q * q * t * b + 3 * q * t * t * d + t ** 3 * Y]); } x = X; y = Y; } return l; })();
  /* étape 0 : la leçon, 1 : les mots, 2 : le sommet (rang dans la courbe) */
  const RANG = [80, 38, 0], rang = c => c <= 1 ? mix(RANG[0], RANG[1], c) : mix(RANG[1], RANG[2], c - 1);
  const surA = r => { const i = Math.min(pts.length - 2, Math.floor(r)), t = r - i; return [mix(pts[i][0], pts[i + 1][0], t), mix(pts[i][1], pts[i + 1][1], t)]; };
  /* la caméra : ce qui est près bouge plus que ce qui est loin */
  const plan = p => { const c = cam, [fx, fy] = surA(rang(c)), z = 1 + .16 * c * p, X = mix(.4, mix(.52, .55, borne(c - 1)), borne(c)); return { z, dx: (X - fx) * p, dy: (vise - .03 * borne(c - 1) - .5 - (fy - .5)) * p, fx, fy }; };
  const pose = (P, x, y) => [W * (P.fx + (x - P.fx) * P.z + P.dx), H * (P.fy + (y - P.fy) * P.z + P.dy)];

  /* une dune : la pente à gauche, l'arête en S, la pente à droite. arete : du sommet vers le bas, en points */
  const dune = (c, P, g0, arete, d1, clair, ombre, bas) => {
    const A = arete.map(([x, y]) => pose(P, x, y)), [sx, sy] = A[0], G = pose(P, ...g0), D = pose(P, ...d1), B = Math.max(H + 9, pose(P, 0, bas)[1]);
    const forme = () => { c.beginPath(); c.moveTo(G[0], B); c.lineTo(...G); c.bezierCurveTo(mix(G[0], sx, .48), mix(G[1], sy, .14), mix(G[0], sx, .8), mix(G[1], sy, .7), sx, sy); c.bezierCurveTo(mix(sx, D[0], .13), mix(sy, D[1], .46), mix(sx, D[0], .4), mix(sy, D[1], .88), ...D); c.lineTo(D[0], B); c.closePath(); };
    const yb = pose(P, 0, bas)[1]; forme(); c.fillStyle = lin(c, mix(G[0], sx, .4), sy, sx, yb, [[0, rgba(ombre[0])], [1, rgba(ombre[1])]]); c.fill();
    c.save(); forme(); c.clip(); c.beginPath(); c.moveTo(sx, sy - 3); for (const a of A) c.lineTo(...a); c.lineTo(W + 99, B); c.lineTo(W + 99, sy - 3); c.closePath(); c.fillStyle = lin(c, sx, sy, sx + W * .3 * P.z, yb, [[0, rgba(clair[0])], [.45, rgba(m3(clair[0], clair[1], .62))], [1, rgba(clair[1])]]); c.fill();
    /* la lumière frise l'arête, l'ombre garde un peu de chaud */
    c.lineJoin = 'round'; for (const [l, a] of [[26, .05], [14, .06], [6, .09]]) { c.beginPath(); A.forEach((q, i) => i ? c.lineTo(...q) : c.moveTo(...q)); c.strokeStyle = rgba(m3(clair[0], [255, 240, 214], .5), a); c.lineWidth = l * u; c.stroke(); }
    c.restore();
  };
  const courbe = (x, y, l, h) => { const o = []; for (const [a, b] of [[0, [[0, 0], [-.3, .24], [.42, .3], [.12, .55]]], [1, [[.12, .55], [-.2, .82], [-.62, .84], [-.4, 1.5]]]]) for (let i = a; i <= 24; i++) { const t = i / 24, q = 1 - t, f = k => q ** 3 * b[0][k] + 3 * q * q * t * b[1][k] + 3 * q * t * t * b[2][k] + t ** 3 * b[3][k]; o.push([x + l * f(0), y + h * f(1)]); } return o; };
  const LOIN = courbe(.17, .335, .16, .2), LOIN2 = courbe(.99, .325, .13, .16), PRES = courbe(.1, .8, .3, .34);
  let etoiles = [], grain = null;
  function peinsDecor() {
    const c = dg, T = teinte(cam), P0 = plan(.34), P1 = plan(.55), P2 = plan(1), P3 = plan(1.45); c.setTransform(R, 0, 0, R, 0, 0);
    const hz = pose(P0, 0, .43)[1];
    c.fillStyle = lin(c, 0, 0, 0, hz + H * .05, [[0, rgba(T.ciel[0])], [.42, rgba(T.ciel[1])], [.8, rgba(T.ciel[2])], [1, rgba(T.ciel[3])]]); c.fillRect(0, 0, W, H);
    /* la lumière du couchant, derrière la dune ; elle descend, elle ne s'éteint jamais tout à fait */
    halo(c, W * .93, hz - H * .02, W * mix(.95, .8, cam / 2), T.or, mix(.75, .34, cam / 2)); halo(c, W * .15, hz, W * .8, T.brume, .3);
    /* la mer de sable au loin : deux longues lignes fondues dans la brume */
    for (const [y, a, ph, k] of [[.418, .012, .6, .25], [.445, .016, 2.6, .5]]) { const yy = x => pose(P0, 0, y + a * Math.sin(x / W * 4.4 + ph) * (.7 + .3 * Math.sin(x / W * 9 + ph)))[1]; c.beginPath(); c.moveTo(-9, H); for (let x = -9; x <= W + 9; x += 8) c.lineTo(x, yy(x)); c.lineTo(W + 9, H); c.closePath(); c.fillStyle = lin(c, 0, hz - H * .03, 0, hz + H * .16, [[0, rgba(m3(T.ciel[3], T.ombre[0], k))], [1, rgba(m3(T.ombre[0], T.brume, .4))]]); c.fill(); }
    const voile = (col, t) => col.map(x => m3(x, T.brume, t));
    dune(c, P1, [-.5, .52], LOIN, [.62, .56], voile(T.clair, .34), voile(T.ombre, .42), .62); dune(c, P1, [.45, .53], LOIN2, [1.6, .5], voile(T.clair, .3), voile(T.ombre, .36), .6);
    { const y = pose(P1, 0, .56)[1]; c.fillStyle = lin(c, 0, y - H * .14, 0, y, [[0, rgba(T.brume, 0)], [1, rgba(T.brume, .5)]]); c.fillRect(0, y - H * .14, W, H); }
    dune(c, P2, [-.55, .66], pts, [1.75, .72], T.clair, T.ombre, 1.02);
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
    /* au sommet, les lumières des siens, toutes petites, au loin dans la plaine */
    const f = .3 + .7 * borne((cam - .6) / 1.2), gens = api.lumieres || [];
    /* chacun a son petit sommet à l'horizon, à sa couleur ; allumé s'il a appris aujourd'hui */
    gens.forEach((q, i) => { const n = gens.length, gauche = Math.ceil(n / 2), g1 = i % 2 === 0, k = i >> 1, m = g1 ? gauche : n - gauche, x = g1 ? .05 + .3 * (k + .5) / m : .73 + .25 * (k + .5) / Math.max(1, m), [px, py] = pose(P0, x, .436 + (n > 5 ? .016 * (k % 2) : .005 * (k % 2))), l = (n > 8 ? 9 : 13) * u, h = l * .8, c = hex(q.c), bat = .88 + .12 * Math.sin(t * 1.4 + i * 2);
      g.globalAlpha = .35 + .65 * f; for (const [cote, col] of [[-1, m3(c, T.ombre[0], .5)], [1, m3(c, T.or, q.on ? .4 : .08)]]) { g.beginPath(); g.moveTo(px, py - h); g.quadraticCurveTo(px + cote * l * .35, py - h * .3, px + cote * l, py + 1); g.lineTo(px + (cote < 0 ? l * .2 : -l * .05), py + 1); g.quadraticCurveTo(px - l * .18, py - h * .45, px, py - h); g.fillStyle = rgba(col); g.fill(); } g.globalAlpha = 1;
      if (!q.on) return; halo(g, px, py - h, 24 * u, m3(c, [255, 200, 120], .45), .95 * f * bat); g.fillStyle = `rgba(255,240,205,${f * bat})`; g.beginPath(); g.arc(px, py - h - 1, 2 * u, 0, TAU); g.fill(); });
    /* le chemin parcouru reste allumé ; ce qui reste se devine */
    const r0 = rang(lum), Q = i => pose(P2, ...surA(i)), trait = (a, b, l, col) => { g.beginPath(); let d = 1; for (let i = a; i < b; i += 1.5) { const q = Q(i); d ? g.moveTo(...q) : g.lineTo(...q); d = 0; } g.lineTo(...Q(b)); g.lineWidth = l * u; g.strokeStyle = typeof col === 'string' ? col : lin(g, 0, H * (vise + .07), 0, H * (vise + .24), [[0, rgba(...col)], [1, rgba(col[0], 0)]]); g.lineCap = 'round'; g.lineJoin = 'round'; g.stroke(); };
    if (r0 > 1) { g.setLineDash([.1, 9 * u]); trait(0, r0, 2.6, rgba(T.or, .6)); g.setLineDash([]); }
    g.save(); g.globalCompositeOperation = 'screen'; for (const [l, a] of [[30, .03], [23, .035], [17, .045], [12, .06], [8, .1], [4.5, .2]]) trait(r0, 128, l, [[255, 184, 96], a]); g.restore(); trait(r0, 128, 2, [[255, 230, 178], .95]);
    /* la lumière elle-même : elle éclaire le sable autour d'elle */
    const [lx, ly] = Q(r0), b = 1 + .04 * Math.sin(t * 1.6), fin = borne(lum - 1); halo(g, lx, ly, W * (.34 + .34 * fin) * b, [255, 170, 92], .42 + .2 * fin); halo(g, lx, ly, W * .13 * b * (1 + fin), [255, 214, 140], .85); if (marche || fin > .5 || api.nue) { g.fillStyle = '#fff6de'; g.beginPath(); g.arc(lx, ly, (4.5 + 2.5 * fin) * u, 0, TAU); g.fill(); }
    /* le sable dans la lumière, très lent */
    for (const [x, y, r, p, v] of etoiles.slice(0, 26)) { const q = (x + t * .007 * v) % 1; g.fillStyle = rgba(T.or, .42 * Math.sin(q * Math.PI)); g.beginPath(); g.arc(q * W, H * (.3 + .4 * y) + Math.sin(t * .4 + p) * 6 * u, r * .8 * u, 0, TAU); g.fill(); }
  }
  function tour(ms) {
    if (!toile.isConnected) { tourne = false; return; } requestAnimationFrame(tour);
    if (toile.hidden || document.hidden || !W) return;
    if (marche) { const f = borne((ms - marche.t0) / marche.d), e = x => doux(borne(x)); lum = mix(marche.de, marche.a, e(f * 1.22)); cam = mix(marche.de, marche.a, e((f - .16) / .84)); sale = true; if (f >= 1) { cam = lum = marche.a; const fin = marche.fin; marche = null; api.suivi?.(cam); fin?.(); } else api.suivi?.(cam); }
    else if (ms - dernier < 48) return;
    dernier = ms; peins(ms / 1000);
  }
  const taille = () => { const b = toile.parentElement; if (!b) return; const w = b.clientWidth, h = b.clientHeight; if (!w || !h) return; const r = Math.min(2, devicePixelRatio || 1) * (w > 500 ? .7 : 1); if (w === W && h === H && r === R) return; W = w; H = h; R = r; u = W / 360; for (const t of [toile, decor]) { t.width = W * R; t.height = H * R; } const a = de(41); etoiles = Array.from({ length: 90 }, () => [a(), a() ** 1.3, .5 + a() * .9, a() * TAU, .4 + a()]); sale = true; };
  new ResizeObserver(() => { taille(); if (!toile.hidden && W && performance.now() - dernier > 60) peins(performance.now() / 1000); if (!toile.hidden && W) api.suivi?.(cam); }).observe(toile);
  return api = {
    toile, lumieres: [], suivi: null, nue: false,
    /* l'étape en cours reste au-dessus du texte, quelle que soit la taille du téléphone */
    pose(y) { const n = borne(H ? y / H : .47, .33, .5); if (Math.abs(n - vise) > .002) { vise = n; sale = true; } },
    sur(boite) { if (toile.parentElement !== boite) boite.insertBefore(toile, boite.querySelector('.vue')); if (!tourne) { tourne = true; requestAnimationFrame(tour); } taille(); },
    montre(x) { if (toile.hidden === !x) return; toile.hidden = !x; if (x) { const [w, h] = [W, H]; taille(); if (w !== W || h !== H) sale = true; if (W) { dernier = performance.now(); peins(dernier / 1000); } } },
    va(k, saut, fin, ms) { if (saut || Math.abs(k - cam) < .01) { cam = lum = k; marche = null; sale = true; api.suivi?.(cam); fin?.(); return; } marche = { de: cam, a: k, t0: performance.now(), d: ms || 3200 * Math.abs(k - cam), fin }; },
    lieu: k => { const P = plan(1), [x, y] = pose(P, ...surA(RANG[k])); return { x, y, s: P.z }; }, refait() { sale = true; }, get cam() { return cam; }, get marche() { return !!marche; },
  };
})();
