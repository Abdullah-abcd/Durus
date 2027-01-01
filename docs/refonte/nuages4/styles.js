/* Quatre lieux dessinés à la manière des dunes, tout en code. Aucun être vivant. Des formes simples, des bords doux, une lumière qui se répand.
   Chaque style fabrique ses couches une fois (images gardées en mémoire), puis seuls le ciel vivant, la brume et les particules bougent. */
(() => {
  'use strict';
  const toile = document.getElementById('f'), g = toile.getContext('2d'), calme = matchMedia('(prefers-reduced-motion: reduce)').matches;
  let W = 0, H = 0, u = 1, R = 1;
  const de = n => () => (n = (n * 16807) % 2147483647) / 2147483647; // hasard rejouable
  const mix = (a, b, t) => a + (b - a) * t, TAU = Math.PI * 2;
  const rgba = (h, a) => `rgba(${parseInt(h.slice(1, 3), 16)},${parseInt(h.slice(3, 5), 16)},${parseInt(h.slice(5, 7), 16)},${a})`;
  const lin = (c, x0, y0, x1, y1, stops) => { const d = c.createLinearGradient(x0, y0, x1, y1); stops.forEach(([p, col]) => d.addColorStop(p, col)); return d; };
  /* une lumière qui se répand : jamais de trait */
  const halo = (c, x, y, r, col, a, mode = 'screen') => { const d = c.createRadialGradient(x, y, 0, x, y, r); d.addColorStop(0, rgba(col, a)); d.addColorStop(.3, rgba(col, a * .45)); d.addColorStop(.65, rgba(col, a * .12)); d.addColorStop(1, rgba(col, 0)); c.globalCompositeOperation = mode; c.fillStyle = d; c.fillRect(x - r, y - r, r * 2, r * 2); c.globalCompositeOperation = 'source-over'; };
  const toileN = (w = W, h = H) => { const c = document.createElement('canvas'); c.width = Math.ceil(w); c.height = Math.ceil(h); return [c, c.getContext('2d')]; };
  /* une couche : dessinée à part, puis posée avec un flou qui adoucit ses bords (plus loin = plus doux) */
  const couche = (flou, dessin) => { const [c, x] = toileN(); dessin(x); const [d, y] = toileN(); const m = flou * u * 2.5; y.filter = `blur(${(flou * u).toFixed(1)}px)`; y.drawImage(c, -m, -m, W + 2 * m, H + 2 * m); return d; };
  const ciel = (c, stops) => { c.fillStyle = lin(c, 0, 0, 0, H, stops); c.fillRect(0, 0, W, H); };
  const points = (c, n, r, hmax, taille, a) => { for (let i = 0; i < n; i++) { c.fillStyle = `rgba(255,248,235,${(a * (.3 + .7 * r())).toFixed(2)})`; c.beginPath(); c.arc(r() * W, r() ** 1.4 * hmax, taille * u * (.4 + r()), 0, TAU); c.fill(); } };
  const etoiles = (n, graine, hmax) => { const r = de(graine); return Array.from({ length: n }, () => [r() * W, r() ** 1.3 * hmax, (.6 + r() * 1.5) * u, r() * TAU, .5 + r()]); };
  const scintille = (l, t) => { for (const [x, y, s, p, v] of l) { g.fillStyle = `rgba(255,250,238,${(.25 + .6 * (.5 + .5 * Math.sin(t * v + p))) * (1 - y / H)})`; g.beginPath(); g.arc(x, y, s, 0, TAU); g.fill(); } };
  const eclat = (x, y, r, a) => { halo(g, x, y, r * 3, '#ffe9c8', a * .5); g.fillStyle = `rgba(255,246,230,${a})`; g.beginPath(); g.moveTo(x, y - r); for (const [cx, cy, px, py] of [[x, y, x + r, y], [x, y, x, y + r], [x, y, x - r, y], [x, y, x, y - r]]) g.quadraticCurveTo(cx, cy, px, py); g.fill(); };
  const derive = (img, t, v, amp) => { const dx = Math.sin(t * v) * amp * u; g.drawImage(img, dx - amp * u, 0, W + amp * u * 2, H); };
  const grain = () => { const [c, x] = toileN(180, 180), r = de(7), d = x.createImageData(180, 180); for (let i = 0; i < d.data.length; i += 4) { const v = r() * 255; d.data[i] = d.data[i + 1] = d.data[i + 2] = v; d.data[i + 3] = 11; } x.putImageData(d, 0, 0); return g.createPattern(c, 'repeat'); };

  const dune = (c, px, py, gauche, droite, bas, clair, ombre, brume) => {
    const h = bas - py, pied = px + droite * .12;
    const forme = () => { c.beginPath(); c.moveTo(px - gauche, bas); c.bezierCurveTo(px - gauche * .55, bas - h * .12, px - gauche * .28, py + h * .25, px, py); c.bezierCurveTo(px + droite * .25, py + h * .22, px + droite * .55, bas - h * .1, px + droite, bas); c.lineTo(px + droite, H + 9); c.lineTo(px - gauche, H + 9); c.closePath(); };
    forme(); c.fillStyle = lin(c, px, py, px + droite * .5, bas + h * .6, [[0, clair[0]], [1, clair[1]]]); c.fill();
    c.save(); forme(); c.clip(); c.beginPath(); c.moveTo(px, py); c.bezierCurveTo(px - droite * .16, py + h * .3, px + droite * .3, py + h * .52, pied, py + h * .74); c.bezierCurveTo(pied - gauche * .14, py + h * .9, pied + droite * .1, bas, pied - gauche * .1, H + 9); c.lineTo(px - gauche - 9, H + 9); c.lineTo(px - gauche - 9, py); c.closePath();
    c.fillStyle = lin(c, px, py, px - gauche * .4, bas + h * .5, [[0, ombre[0]], [1, ombre[1]]]); c.fill(); c.restore();
    c.fillStyle = lin(c, 0, bas - h * .45, 0, bas + h * .25, [[0, rgba(brume, 0)], [1, rgba(brume, .7)]]); forme(); c.fill();
  };
  const scene = (nom, dit, graine, fond, plans, haut = .36) => ({ nom, dit,
    fais() { this.c = [couche(0, fond), ...plans.map(([flou, d, v = 0, a = 0]) => [couche(flou, d), v, a])]; this.e = etoiles(60, graine, H * haut); const r = de(graine + 1); this.p = Array.from({ length: 36 }, () => [r(), r(), r()]); },
    peins(t) {
      const [f, ...l] = this.c; g.drawImage(f, 0, 0); if (this.nom === 'La porte de la lune') scintille(this.e, t); for (const [img, v, a] of l) v ? derive(img, t, v, a) : g.drawImage(img, 0, 0);
      for (const [a, b, s] of this.p) { const p = (a + t * (.008 + .012 * s)) % 1; g.fillStyle = `rgba(255,226,190,${.4 * Math.sin(p * Math.PI)})`; g.beginPath(); g.arc(W * p, H * (.68 + .24 * b) - 18 * u * Math.sin(p * 6 + b * 9), (.5 + s) * u, 0, TAU); g.fill(); }
    } });
  const eau = (c, hz, stops, sx, lueur) => { c.fillStyle = lin(c, 0, hz, 0, H, stops); c.fillRect(0, hz, W, H - hz); halo(c, sx, hz, W * .55, lueur, .5); const r = de(19); for (let i = 0; i < 120; i++) { const a = r(), b = r() ** 1.6, q = r(), y = hz + 3 * u + b * (H - hz), demi = (4 + 34 * b * q) * u; c.fillStyle = rgba(lueur, (.6 - .45 * b) * (1 - Math.abs(a - .5) * 1.3)); c.beginPath(); c.ellipse(sx + (a - .5) * W * (.14 + .75 * b), y, demi, (.7 + 1.3 * b) * u, 0, 0, TAU); c.fill(); } };
  const soleil = (c, x, y, r, a = .85) => { halo(c, x, y, r * 3.4, '#fff0c8', a); c.fillStyle = '#fff3d0'; c.beginPath(); c.arc(x, y, r, 0, TAU); c.fill(); };

  /* ---------- nuages en volume : des boules fondues entre elles, éclairées point par point. Pas de contour dessiné, pas de fond plat ---------- */
  const rgb = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16));
  const bruit = (() => { const r = de(99), T = Float32Array.from({ length: 4096 }, () => r()); const v = (x, y) => { const X = Math.floor(x), Y = Math.floor(y); let fx = x - X, fy = y - Y; fx *= fx * (3 - 2 * fx); fy *= fy * (3 - 2 * fy); const k = (i, j) => T[((j & 63) << 6) | (i & 63)]; return mix(mix(k(X, Y), k(X + 1, Y), fx), mix(k(X, Y + 1), k(X + 1, Y + 1), fx), fy); }; return (x, y) => v(x, y) * .57 + v(x * 2.1 + 7, y * 2.1 + 3) * .29 + v(x * 4.3 + 1, y * 4.3 + 9) * .14; })();
  const pas = (a, b, x) => { const t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); };
  /* B : boules [x, y, r] en pixels. o : ombre, milieu, clair, bord, sol (reflet du bas), lx/ly (soleil), air (bords effilochés), net (deux faces tranchées), etire */
  const volume = (c, B, o) => {
    let x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9, moy = 0; for (const [x, y, r] of B) { x0 = Math.min(x0, x - r); y0 = Math.min(y0, y - r); x1 = Math.max(x1, x + r); y1 = Math.max(y1, y + r); moy += r / B.length; }
    const m = moy * .5, pasP = 1.35; x0 = Math.max(-60, x0 - m); y0 = Math.max(-60, y0 - m); x1 = Math.min(W + 60, x1 + m); y1 = Math.min(H + 60, y1 + m);
    const w = Math.ceil((x1 - x0) / pasP), h = Math.ceil((y1 - y0) / pasP); if (w < 2 || h < 2) return;
    const Z = new Float32Array(w * h), D = new Float32Array(w * h).fill(1e9), ech = moy * .55, air = o.air ?? .25, liant = moy * .22;
    for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) {
      let px = x0 + i * pasP, py = y0 + j * pasP; const n1 = bruit(px / ech, py / ech) - .5, n2 = bruit(px / ech + 31, py / ech + 17) - .5; px += n1 * moy * air * .6; py += n2 * moy * air * .6;
      let s = 0, d = 1e9; for (const [x, y, r] of B) { const dx = px - x, dy = (py - y), q = Math.sqrt(dx * dx + dy * dy) - r; const k = Math.max(0, liant - Math.abs(d - q)) / liant; d = Math.min(d, q) - k * k * liant * .25; if (q < 0) { const z2 = r * r - dx * dx - dy * dy; s += z2 * z2 * z2; } }
      Z[j * w + i] = Math.cbrt(Math.sqrt(s)) + (bruit(px / ech * 2.3, py / ech * 2.3) - .5) * moy * air * .2; D[j * w + i] = d; }
    /* un lissage : les creux entre les boules deviennent doux */
    const L = new Float32Array(Z), rl = Math.max(2, Math.round(moy * .13 / pasP)), T = new Float32Array(w * h);
    for (let tour = 0; tour < 2; tour++) { for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) { let s = 0; for (let k = -rl; k <= rl; k++) s += L[j * w + Math.min(w - 1, Math.max(0, i + k))]; T[j * w + i] = s / (2 * rl + 1); } for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) { let s = 0; for (let k = -rl; k <= rl; k++) s += T[Math.min(h - 1, Math.max(0, j + k)) * w + i]; L[j * w + i] = s / (2 * rl + 1); } }
    const [cv, g2] = toileN(w, h), im = g2.createImageData(w, h), O = rgb(o.ombre), M = rgb(o.milieu), C = rgb(o.clair), Bd = rgb(o.bord), S = rgb(o.sol || o.ombre);
    const ll = Math.hypot(o.lx, o.ly, .55), lx = o.lx / ll, ly = o.ly / ll, lz = .55 / ll, doux = o.doux ?? moy * .12;
    for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) {
      const k = j * w + i, alpha = pas(doux * .5, -doux * .5, D[k]); if (!alpha) continue;
      let nx = -(L[j * w + Math.min(w - 1, i + 2)] - L[j * w + Math.max(0, i - 2)]) / (4 * pasP), ny = -(L[Math.min(h - 1, j + 2) * w + i] - L[Math.max(0, j - 2) * w + i]) / (4 * pasP), nz = .75; const n = Math.hypot(nx, ny, nz); nx /= n; ny /= n; nz /= n;
      const haut = 1 - (j / h), v = nx * lx + ny * ly + nz * lz + (haut - .5) * .5 + (bruit(i / 40, j / 40) - .5) * .06;
      const t1 = o.net ? pas(.42, .5, v) : pas(.12, .7, v), t2 = o.net ? pas(.82, .9, v) : pas(.55, 1.05, v), sol = pas(.45, 0, haut) * .7, bord = pas(-doux * 2.6, 0, D[k]) * pas(.15, .75, nx * lx + ny * ly);
      for (let q = 0; q < 3; q++) { let col = mix(mix(O[q], M[q], t1), C[q], t2); col = mix(col, S[q], sol); im.data[k * 4 + q] = mix(col, Bd[q], bord * .85); }
      im.data[k * 4 + 3] = 255 * alpha * (1 - (o.fond ?? 0) * pas(.35, 0, haut)); }
    g2.putImageData(im, 0, 0); c.imageSmoothingQuality = 'high'; c.drawImage(cv, x0, y0, w * pasP, h * pasP);
  };
  /* un amas : un cœur haut et des boules de tailles très différentes autour, jamais deux fois le même (graine) */
  const amas = (cx, cy, l, h, graine, n = 22, penche = 0) => { const r = de(graine), B = [];
    for (let k = 0; k < 6; k++) { const t = k / 5 - .5; B.push([cx + t * l * .66 + (r() - .5) * l * .08, cy - (1 - Math.abs(t + penche) * 1.5) * h * .22 + (r() - .5) * h * .2, h * (.2 + .2 * Math.max(0, 1 - Math.abs(t - penche) * 1.8) + .08 * r())]); }
    for (let k = 0; k < n; k++) { const p = B[Math.floor(r() * 6)], a = -Math.PI * (r() * 1.5 - .25), R = p[2] * (.28 + .4 * r()); B.push([p[0] + Math.cos(a) * p[2] * .95, p[1] + Math.sin(a) * p[2] * .8, R]); }
    for (let k = 0; k < 9; k++) B.push([cx + (r() - .5) * l * .9, cy + h * (.04 + .2 * r()), h * (.06 + .1 * r())]);
    return B; };
  const CIEL = (c, stops) => ciel(c, stops);
  const disque = (c, x, y, r, col, lueur) => { halo(c, x, y, r * 5, lueur, .7); c.fillStyle = col; c.beginPath(); c.arc(x, y, r, 0, TAU); c.fill(); };
  const merJ = c => eau(c, H * .7, [[0, '#bfe0d6'], [.14, '#4ea6c0'], [.5, '#1f6d9c'], [1, '#0d3563']], W * .7, '#f4ffe8');

  /* 1. le bleu aimé : des nuages légers aux bords effilochés, petits au loin */
  const LEGER = scene('Légers sur le bleu', 'Bords effilochés, de près et de loin', 9,
    c => CIEL(c, [[0, '#1b5da8'], [.36, '#3d90c8'], [.57, '#8accd6'], [.7, '#eef4d6'], [1, '#eef4d6']]),
    [[0, c => { const p = { ombre: '#86b6da', milieu: '#cfe7f0', clair: '#ffffff', bord: '#fffdf0', sol: '#9fd2d8', lx: .8, ly: -.7, air: .4 };
       for (const [x, y, l, h, g] of [[.16, .655, .2, .03, 3], [.62, .668, .14, .022, 5], [.88, .63, .24, .04, 8]]) volume(c, amas(W * x, H * y, W * l, H * h, g, 12), { ...p, fond: .6 }); }, .004, 6],
     [0, c => { const p = { ombre: '#74a9d6', milieu: '#c6e2ee', clair: '#ffffff', bord: '#fffdf0', sol: '#a9d8dc', lx: .8, ly: -.7, air: .45 };
       volume(c, amas(W * .72, H * .27, W * .52, H * .11, 21, 26, .12), p); volume(c, amas(W * .1, H * .44, W * .36, H * .065, 47, 20, -.15), p); volume(c, amas(W * .52, H * .52, W * .2, H * .03, 61, 12), p); }, .011, 14],
     [.6, merJ]], .06);
  /* 2. une haute tour qui sort du bord droit */
  const TOUR = scene('La grande montagne', 'Haute, pleine d’épaisseur, sur le côté', 13,
    c => { CIEL(c, [[0, '#24407c'], [.32, '#4f72ae'], [.55, '#b99ac0'], [.72, '#ffcfa4'], [1, '#ffcfa4']]); halo(c, W * .08, H * .66, W * .9, '#ffe0a8', .75); },
    [[0, c => { /* quatre étages de bouillons, larges en bas, une tête ronde en haut */
       const B = [[.95, .66, .3], [.66, .675, .17], [1.1, .6, .3], [.47, .69, .09], [.33, .698, .06], [.23, .703, .04],
         [.82, .585, .17], [.63, .62, .1], [.97, .5, .23], [.73, .515, .13], [.86, .43, .16], [1.04, .39, .17], [.68, .455, .075],
         [.88, .335, .17], [.73, .355, .1], [1.02, .3, .11], [.8, .28, .1], [.95, .265, .09]].map(([x, y, r]) => [W * x, H * y, W * r]);
       volume(c, B, { ombre: '#6d5f9e', milieu: '#d69aae', clair: '#ffe6c4', bord: '#fff6da', sol: '#b98cae', lx: -.9, ly: -.55, air: .12 }); }, .004, 5],
     [.6, c => eau(c, H * .7, [[0, '#f3b79a'], [.14, '#8d6a9a'], [.5, '#3f4a80'], [1, '#161f4a']], W * .12, '#ffe2b0')]], .25);
  /* 3. la même langue que les dunes : de longues courbes en S, des pointes, une face claire et une face à l'ombre */
  const crete = (c, x, y, l, h, cl, om) => {
    const f = () => { c.beginPath(); c.moveTo(x - l * .62, y); c.bezierCurveTo(x - l * .36, y - h * .06, x - l * .34, y - h * .62, x - l * .16, y - h * .6); c.bezierCurveTo(x - l * .08, y - h * .6, x - l * .06, y - h * 1.06, x + l * .12, y - h); c.bezierCurveTo(x + l * .3, y - h * .94, x + l * .26, y - h * .3, x + l * .62, y - h * .12); c.bezierCurveTo(x + l * .34, y - h * .06, x + l * .3, y + h * .26, x + l * .02, y + h * .16); c.bezierCurveTo(x - l * .2, y + h * .1, x - l * .34, y + h * .24, x - l * .62, y); c.closePath(); };
    f(); c.fillStyle = lin(c, x, y - h, x + l * .4, y + h * .2, [[0, cl[0]], [1, cl[1]]]); c.fill();
    c.save(); f(); c.clip(); c.beginPath(); c.moveTo(x + l * .12, y - h); c.bezierCurveTo(x - l * .06, y - h * .62, x + l * .2, y - h * .42, x + l * .06, y - h * .22); c.bezierCurveTo(x - l * .08, y - h * .04, x + l * .14, y + h * .04, x - l * .04, y + h * .3); c.lineTo(x - l, y + h); c.lineTo(x - l, y - h * 2); c.lineTo(x + l * .12, y - h * 2); c.closePath(); c.fillStyle = lin(c, x, y - h, x - l * .5, y + h * .3, [[0, om[0]], [1, om[1]]]); c.fill(); c.restore(); };
  const DUNE = scene('Taillés comme les dunes', 'Des pointes et de longues courbes', 17,
    c => { CIEL(c, [[0, '#32386e'], [.3, '#6d5a92'], [.55, '#d88590'], [.74, '#ffbe90'], [1, '#ffbe90']]); halo(c, W * .95, H * .6, W, '#ffdca6', .7); },
    [[.5, c => { crete(c, W * .42, H * .26, W * .72, H * .085, ['#ffd9b4', '#f59a8e'], ['#8d649c', '#b57a9e']); c.save(); c.translate(W * 1.56, 0); c.scale(-1, 1); crete(c, W * .78, H * .44, W * .62, H * .048, ['#ffc9a8', '#ee8f90'], ['#83609a', '#ab769c']); crete(c, W * .86, H * .405, W * .34, H * .05, ['#ffd2ae', '#f29a92'], ['#8d649c', '#b57a9e']); c.restore(); }, .01, 12],
     [.8, c => { crete(c, W * .16, H * .5, W * .4, H * .038, ['#ffd0b0', '#ee9a98'], ['#9a70a0', '#bc849e']); crete(c, W * .66, H * .57, W * .26, H * .022, ['#ffd8b8', '#f2a69c'], ['#ac7ea4', '#c890a0']); }, .006, 8],
     [1, c => dune(c, W * .72, H * .75, W * .8, W * .6, H * .95, ['#ff9a76', '#d96a72'], ['#564580', '#72507f'], '#cf6f7c')],
     [.7, c => dune(c, W * .1, H * .85, W * .5, W * .95, H * 1.1, ['#dd6c5f', '#7e3a5e'], ['#332a58', '#34264e'], '#4e2e54')]], .2);
  /* 4. la nuit : deux grands bords de nuages, deux tons tranchés, la lune libre au milieu */
  const NUIT = scene('La porte de la lune', 'Deux grands nuages sur les côtés', 33,
    c => { CIEL(c, [[0, '#070b26'], [.36, '#16215a'], [.62, '#3d4a92'], [.78, '#8a86bc'], [1, '#8a86bc']]); disque(c, W * .52, H * .24, W * .085, '#f6f3e4', '#cfdcff'); },
    [[0, c => { const p = { ombre: '#232a66', milieu: '#48559c', clair: '#b4c4f4', bord: '#eef4ff', sol: '#5a68ae', net: true, air: .22, doux: 2.5 * u };
       volume(c, amas(-W * .04, H * .36, W * .72, H * .15, 71, 18, .18), { ...p, lx: .9, ly: -.4 }); volume(c, amas(W * 1.06, H * .5, W * .78, H * .17, 83, 18, -.18), { ...p, lx: -.9, ly: -.6 }); }, .005, 7],
     [1.2, c => dune(c, W * .8, H * .72, W * .8, W * .6, H * .9, ['#8b93d0', '#5a64a8'], ['#2b3270', '#343a78'], '#7c7fbc')],
     [.8, c => dune(c, W * .22, H * .8, W * .6, W * .95, H * 1.05, ['#6d74b8', '#3c4486'], ['#1c2256', '#1e2252'], '#4a4f90')]], .55);
  /* 5. vus d'en haut : une mer de nuages en plans, comme des rangées de dunes */
  const MER = scene('Au-dessus des nuages', 'Une mer en plans, tous différents', 41,
    c => { CIEL(c, [[0, '#1f2f6a'], [.3, '#4a5c9e'], [.52, '#c79ab4'], [.63, '#ffd2a6'], [1, '#c9a4c0']]); disque(c, W * .7, H * .56, W * .07, '#fff2cc', '#ffe0a0'); },
    [[0, c => { const rang = (y, ech, g, o) => { const r = de(g), B = []; for (let x = -.1; x < 1.15; x += ech * (.35 + .4 * r())) { const R = W * ech * (.25 + .75 * r() * r()); B.push([W * x, H * y + R * (.35 - .4 * r()), R]); B.push([W * (x + ech * .3), H * y + W * ech * .7, W * ech]); } volume(c, B, { lx: .7, ly: -.8, air: .18, ...o }); };
       rang(.635, .07, 3, { ombre: '#b493b8', milieu: '#e8b4b4', clair: '#ffe4c0', bord: '#fff4d4' });
       rang(.69, .11, 11, { ombre: '#8f7cae', milieu: '#d59cb0', clair: '#ffdcbc', bord: '#fff0d0' });
       rang(.775, .17, 29, { ombre: '#66639a', milieu: '#b286ac', clair: '#ffcfb4', bord: '#ffe9cc' });
       rang(.9, .25, 58, { ombre: '#3f4478', milieu: '#80699c', clair: '#eeb0ac', bord: '#ffdcc4' }); }]], .3);
  /* 6. étirés par le vent, en biais, à l'or du matin */
  const OR = scene('Étirés dans l’or', 'Longs, épais, en biais, jamais lisses', 57,
    c => { CIEL(c, [[0, '#46609c'], [.34, '#8d8fb8'], [.56, '#eeb39c'], [.72, '#ffe0a2'], [1, '#ffe0a2']]); halo(c, W * .24, H * .7, W * .9, '#fff0b8', .75); },
    [[.6, c => soleil(c, W * .24, H * .655, W * .07)],
     [0, c => { const bande = (x0, y0, x1, y1, ep, g) => { const r = de(g), B = []; for (let k = 0; k < 46; k++) { const t = r(), gros = Math.sin(Math.PI * t) ** .7; B.push([W * mix(x0, x1, t), H * mix(y0, y1, t) - H * .02 * Math.sin(t * 9) + (r() - .5) * H * ep * gros, H * ep * (.18 + .62 * gros * r())]); } volume(c, B, { ombre: '#a5748f', milieu: '#eea58c', clair: '#fff0bc', bord: '#fffbe4', sol: '#d69a9a', lx: -.5, ly: -.9, air: .55 }); };
       bande(-.1, .36, .86, .2, .055, 4); bande(.3, .5, 1.12, .4, .04, 14); bande(-.05, .56, .42, .52, .022, 24); }, .009, 12],
     [.6, c => eau(c, H * .71, [[0, '#f6c995'], [.14, '#b98896'], [.5, '#5d5688'], [1, '#232a58']], W * .24, '#ffe6b0')]], .12);
  /* ====================== la page ====================== */
  const LISTE = [LEGER, TOUR, DUNE, NUIT, MER, OR], cle = ['legers', 'montagne', 'pointes', 'porte', 'audessus', 'etires'];
  let i = 0, motif = null, t = 0, avant = 0, dernier = 0;
  const taille = () => { R = Math.min(1.6, devicePixelRatio || 1); W = toile.width = Math.round(innerWidth * R); H = toile.height = Math.round(innerHeight * R); u = Math.max(.6, Math.min(W, H * .62) / 390); motif = grain(); LISTE.forEach(s => (s.c = null)); };
  const nom = document.getElementById('nom'), aimeB = document.querySelector('[data-a="aime"]'), aimes = new Set();
  const dis = () => { const s = LISTE[i]; nom.innerHTML = `${i + 1} · ${s.nom}<small>${s.dit}</small>`; aimeB.classList.toggle('on', aimes.has(cle[i])); aimeB.setAttribute('aria-pressed', aimes.has(cle[i])); };
  const va = n => { i = (n + 6) % 6; try { localStorage.setItem('nuages4', i); } catch { /* rien */ } dis(); dernier = 0; };
  let base = null; (async () => { try { base = await window.claude?.use?.('db') || null; if (!base) return; const r = await base.collection('choix').get(); for (const d of r.docs) { const x = d.data(); if (x.aime && cle.includes(x.style)) aimes.add(x.style); } dis(); } catch { /* la page marche sans */ } })();
  const actes = { avant: () => va(i - 1), apres: () => va(i + 1), voir: () => document.body.classList.add('seul'),
    aime: () => { const k = cle[i], on = !aimes.has(k); on ? aimes.add(k) : aimes.delete(k); dis(); base?.doc('choix/' + k).set({ style: k, nom: LISTE[i].nom, aime: on, le: new Date().toISOString() }).catch(() => {}); } };
  document.getElementById('cote').addEventListener('click', e => { const b = e.target.closest('[data-a]'); if (b) { e.stopPropagation(); actes[b.dataset.a](); } });
  toile.addEventListener('click', () => document.body.classList.toggle('seul'));
  addEventListener('keydown', e => { if (e.target !== document.body) return; if (e.key === 'ArrowUp' || e.key === 'ArrowLeft') va(i - 1); if (e.key === 'ArrowDown' || e.key === 'ArrowRight') va(i + 1); });
  addEventListener('resize', () => { taille(); dernier = 0; });
  /* le savant et sa voix ; les mots qui s'allument */
  const mots = 'ذَهَبَ الطَّالِبُ فِي الصَّبَاحِ إِلَى الْمَدْرَسَةِ وَمَعَهُ كِتَابٌ'.split(' '), ar = document.getElementById('ar'); ar.innerHTML = mots.map(m => `<span>${m}</span>`).join(' ');
  const v = document.querySelector('#savant canvas'), vg = v.getContext('2d'), haut = new Float32Array(36); let niv = 0;
  const voix = s => { const L = v.clientWidth, D = Math.min(2, devicePixelRatio || 1); if (!L) return; if (v.width !== Math.round(L * D)) v.width = v.height = Math.round(L * D);
    const k = Math.floor(s / .62) % (mots.length + 2), dit = k < mots.length; [...ar.children].forEach((e, n) => e.classList.toggle('lu', n <= k));
    niv += ((dit ? .35 + .65 * Math.sin((s / .62 % 1) * Math.PI) : .04) - niv) * .15; const m = L / 2, r = L * .3; vg.setTransform(D, 0, 0, D, 0, 0); vg.clearRect(0, 0, L, L); vg.lineCap = 'round'; vg.lineWidth = Math.max(2, L * .016);
    for (let n = 0; n < 36; n++) { haut[n] += (niv * (.3 + .7 * Math.abs(Math.sin(n * .9 + s * 3) * Math.sin(n * .37 - s * 1.7))) - haut[n]) * .25; const l = 1 + L * .14 * haut[n];
      for (const c of [1, -1]) { const a = Math.PI / 2 + c * (n + .5) * Math.PI / 36; vg.strokeStyle = `rgba(255,220,150,${.45 + .5 * haut[n]})`; vg.beginPath(); vg.moveTo(m + Math.cos(a) * r, m + Math.sin(a) * r); vg.lineTo(m + Math.cos(a) * (r + l), m + Math.sin(a) * (r + l)); vg.stroke(); } } };
  const tour = ms => { requestAnimationFrame(tour); if (document.hidden || ms - avant < 30) return; const d = Math.min(.1, (ms - avant) / 1000); avant = ms; if (!calme) t += d;
    voix(t); if (calme && dernier) return; dernier = ms; const s = LISTE[i]; if (!s.c) s.fais(); s.peins(t); g.fillStyle = motif; g.fillRect(0, 0, W, H); };
  taille(); try { i = +localStorage.getItem('nuages4') || 0; } catch { /* rien */ } const h = +location.hash.slice(1); if (h) i = h - 1; va(i); requestAnimationFrame(tour);
})();
