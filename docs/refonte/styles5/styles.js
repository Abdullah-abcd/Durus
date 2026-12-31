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
  /* ---------- les nuages : la même langue que les dunes. Une forme simple, une face claire, une face à l'ombre, un dégradé ---------- */
  /* la forme remplie de la couleur éclairée, puis la même forme décalée à l'opposé de la lumière, remplie de l'ombre : il reste un liseré net du côté du soleil */
  const modele = (c, forme, y0, y1, clair, ombre, dx, dy, doux = 1.5) => {
    c.save(); forme(); c.fillStyle = lin(c, 0, y0, 0, y1, [[0, clair[0]], [1, clair[1]]]); c.fill(); forme(); c.clip();
    c.filter = `blur(${doux * u}px)`; c.translate(dx * u, dy * u); forme(); c.fillStyle = lin(c, 0, y0, 0, y1, [[0, ombre[0]], [1, ombre[1]]]); c.fill(); c.restore();
  };
  /* un fuseau : un ruban aux deux pointes */
  const fuseau = (c, x, y, l, h) => () => { c.beginPath(); c.moveTo(x - l / 2, y); c.bezierCurveTo(x - l * .28, y - h * .2, x - l * .14, y - h * 1.15, x + l * .06, y - h); c.bezierCurveTo(x + l * .2, y - h * .9, x + l * .24, y - h * .15, x + l / 2, y); c.bezierCurveTo(x + l * .2, y + h * .22, x - l * .22, y + h * .28, x - l / 2, y); c.closePath(); };
  /* un nuage à base plate : des dômes larges et inégaux, dessinés à la main. dômes : [milieu, largeur, hauteur] en parts de l et h */
  const dome = (c, x, y, l, h, liste) => () => { c.beginPath(); for (const [m, w, t] of liste) { const cx = x + m * l, rw = w * l / 2, th = t * h; c.moveTo(cx - rw, y); c.bezierCurveTo(cx - rw, y - th * .75, cx - rw * .55, y - th, cx, y - th); c.bezierCurveTo(cx + rw * .55, y - th, cx + rw, y - th * .75, cx + rw, y); c.closePath(); } c.moveTo(x - l * .5, y - h * .09); c.lineTo(x + l * .5, y - h * .09); c.quadraticCurveTo(x + l * .56, y + h * .03, x + l * .42, y + h * .03); c.lineTo(x - l * .42, y + h * .03); c.quadraticCurveTo(x - l * .56, y + h * .03, x - l * .5, y - h * .09); c.closePath(); };
  /* une volute : un long trait qui s'affine, avec la même courbe en S que les crêtes des dunes */
  const volute = (c, x, y, l, h, ep) => () => { c.beginPath(); c.moveTo(x, y); c.bezierCurveTo(x + l * .3, y + h * .15, x + l * .42, y - h * 1.05, x + l * .72, y - h); c.bezierCurveTo(x + l * .9, y - h * .97, x + l * .93, y - h * .5, x + l * .8, y - h * .44); c.bezierCurveTo(x + l * .86, y - h * .66, x + l * .76, y - h * .8 + ep, x + l * .66, y - h * .66 + ep); c.bezierCurveTo(x + l * .46, y - h * .4 + ep, x + l * .34, y + h * .5 + ep, x, y); c.closePath(); };
  /* un banc : le haut d'une mer de nuages, bosses inégales */
  const banc = (c, y, amp, graine) => { const r = de(graine), pts = []; let x = -40; while (x < W + 40) { const w = (40 + r() * 90) * u; pts.push([x, w, (.25 + r() * r()) * amp]); x += w * (.72 + r() * .2); }
    return () => { c.beginPath(); for (const [px, w, t] of pts) { c.moveTo(px, y); c.bezierCurveTo(px + w * .05, y - t * 1.25, px + w * .95, y - t * 1.25, px + w, y); c.closePath(); } c.rect(-40, y - 1, W + 80, H - y + 40); }; };
  const scene = (nom, dit, graine, fond, plans, haut = .36) => ({ nom, dit,
    fais() { this.c = [couche(0, fond), ...plans.map(([flou, d, v = 0, a = 0]) => [couche(flou, d), v, a])]; this.e = etoiles(60, graine, H * haut); const r = de(graine + 1); this.p = Array.from({ length: 36 }, () => [r(), r(), r()]); },
    peins(t) {
      const [f, ...l] = this.c; g.drawImage(f, 0, 0); scintille(this.e, t); for (const [img, v, a] of l) v ? derive(img, t, v, a) : g.drawImage(img, 0, 0);
      for (const [a, b, s] of this.p) { const p = (a + t * (.008 + .012 * s)) % 1; g.fillStyle = `rgba(255,226,190,${.4 * Math.sin(p * Math.PI)})`; g.beginPath(); g.arc(W * p, H * (.68 + .24 * b) - 18 * u * Math.sin(p * 6 + b * 9), (.5 + s) * u, 0, TAU); g.fill(); }
    } });
  const eau = (c, hz, stops, sx, lueur) => { c.fillStyle = lin(c, 0, hz, 0, H, stops); c.fillRect(0, hz, W, H - hz); halo(c, sx, hz, W * .55, lueur, .5); const r = de(19); for (let i = 0; i < 120; i++) { const a = r(), b = r() ** 1.6, q = r(), y = hz + 3 * u + b * (H - hz), demi = (4 + 34 * b * q) * u; c.fillStyle = rgba(lueur, (.6 - .45 * b) * (1 - Math.abs(a - .5) * 1.3)); c.beginPath(); c.ellipse(sx + (a - .5) * W * (.14 + .75 * b), y, demi, (.7 + 1.3 * b) * u, 0, 0, TAU); c.fill(); } };
  const soleil = (c, x, y, r, a = .85) => { halo(c, x, y, r * 3.4, '#fff0c8', a); c.fillStyle = '#fff3d0'; c.beginPath(); c.arc(x, y, r, 0, TAU); c.fill(); };

  /* un nuage doux : des dômes, la même face claire et face à l'ombre que les dunes, et un bas qui se fond dans le ciel (aucun trait droit) */
  const doux = (c, x, y, l, h, liste, clair, ombre, dx, dy, flou, fondu = .5) => {
    const bx = Math.floor(x - l * .85), by = Math.floor(y - h * 1.2), bw = Math.ceil(l * 1.7), bh = Math.ceil(h * 1.55); if (bx > W || bx + bw < 0) return; const [n, a] = toileN(bw, bh); a.translate(-bx, -by); /* juste la place du nuage : des centaines tiennent sur un téléphone */
    const forme = () => { a.beginPath(); for (const [m, w, t] of liste) { const cx = x + m * l, rw = w * l / 2, th = t * h; a.moveTo(cx - rw, y); a.bezierCurveTo(cx - rw, y - th * .75, cx - rw * .56, y - th, cx, y - th); a.bezierCurveTo(cx + rw * .56, y - th, cx + rw, y - th * .75, cx + rw, y); a.bezierCurveTo(cx + rw * .6, y + th * .16, cx - rw * .6, y + th * .16, cx - rw, y); } };
    modele(a, forme, y - h, y, clair, ombre, dx, dy, flou);
    a.globalCompositeOperation = 'destination-out'; a.fillStyle = lin(a, 0, y - h * fondu, 0, y + h * .06, [[0, 'rgba(0,0,0,0)'], [.55, 'rgba(0,0,0,.55)'], [1, '#000']]); a.fillRect(bx, y - h * fondu, bw, bh);
    c.drawImage(n, bx, by);
  };
  const DOME_A = [[-.33, .34, .3], [-.14, .42, .66], [.08, .44, 1], [.29, .34, .58], [.41, .22, .28]], DOME_B = [[-.34, .3, .42], [-.12, .5, .82], [.16, .34, .6], [.34, .3, .36]], DOME_C = [[-.3, .36, .5], [-.04, .36, .7], [.14, .32, 1], [.33, .34, .46]];
  const merSoir = (c, hz, sx) => eau(c, hz, [[0, '#e8a58c'], [.16, '#9d6f96'], [.5, '#4b4b80'], [1, '#1d2552']], sx, '#ffe2b0');
  /* 1. le dôme aimé, le bas fondu */
  const DOUX = scene('Dôme fondu', 'Le même dôme, sans bord net', 9,
    c => { const hz = H * .7; ciel(c, [[0, '#2d4a86'], [.34, '#5c74ae'], [.56, '#d795a4'], [.7, '#ffd4a2'], [1, '#ffd4a2']]); halo(c, W * .2, hz, W * .9, '#ffe0a8', .7); },
    [[.6, c => soleil(c, W * .2, H * .615, W * .072)],
     [.8, c => { doux(c, W * .64, H * .695, W * 1.1, H * .27, DOME_A, ['#fff0d8', '#f7ab98'], ['#e2a5ae', '#8d78a8'], 16, 14, 7, .5); doux(c, W * .4, H * .705, W * .62, H * .09, DOME_B, ['#ffd9bc', '#e992a0'], ['#b782a6', '#75689c'], 9, 8, 4, .6); }, .012, 10],
     [.6, c => merSoir(c, H * .7, W * .2)]], .3);
  /* 2. deux dômes à deux distances, penchés */
  const DUO = scene('Deux dômes', 'Un grand, un loin, sur les dunes', 13,
    c => { ciel(c, [[0, '#3a3a6e'], [.3, '#7a5f96'], [.54, '#d9808a'], [.7, '#ffb58c'], [1, '#ffb58c']]); halo(c, W * .9, H * .66, W, '#ffd7a0', .65); },
    [[1.6, c => doux(c, W * .16, H * .52, W * .52, H * .1, DOME_C, ['#ffd0bc', '#d88aa0'], ['#a878a4', '#7d6498'], -8, 8, 4, .55), .014, 14],
     [.8, c => doux(c, W * .7, H * .69, W * .98, H * .3, [[-.3, .36, .34], [-.06, .46, .62], [.17, .42, 1], [.34, .28, .66]], ['#ffe2c0', '#ff9f8c'], ['#c4809f', '#73609a'], -19, 14, 8, .48), .008, 8],
     [2, c => dune(c, W * .1, H * .66, W * .5, W * .7, H * .8, ['#e08b8b', '#c77486'], ['#865c88', '#9a6789'], '#ea9385')],
     [1, c => dune(c, W * .72, H * .73, W * .8, W * .6, H * .94, ['#ff9a76', '#d96a72'], ['#564580', '#72507f'], '#cf6f7c')],
     [.7, c => dune(c, W * .1, H * .84, W * .5, W * .95, H * 1.1, ['#dd6c5f', '#7e3a5e'], ['#332a58', '#34264e'], '#4e2e54')]], .34);
  /* 3. plein de nuages les uns derrière les autres */
  const AMAS = scene('Amas', 'Des dômes les uns derrière les autres', 27,
    c => { ciel(c, [[0, '#1f3570'], [.3, '#46609c'], [.52, '#a88ab4'], [.68, '#ffcaa0'], [1, '#ffcaa0']]); halo(c, W * .5, H * .66, W * .9, '#ffe2b0', .7); },
    [[2.4, c => { for (const [x, y, l, h, k] of [[.1, .63, .6, .2, DOME_B], [.52, .6, .55, .17, DOME_C], [.95, .62, .7, .23, DOME_A]]) doux(c, W * x, H * y, W * l, H * h, k, ['#f2c4c0', '#c795b4'], ['#a98ab4', '#8577a8'], 9, 11, 6, .5); }, .006, 8],
     [1.4, c => { for (const [x, y, l, h, k] of [[.26, .68, .66, .17, DOME_C], [.8, .675, .62, .14, DOME_B]]) doux(c, W * x, H * y, W * l, H * h, k, ['#ffd8bc', '#f098a0'], ['#a678a8', '#70649c'], 11, 12, 6, .5); }, .01, 10],
     [.8, c => { for (const [x, y, l, h, k] of [[-.02, .735, .7, .12, DOME_A], [.52, .755, .62, .1, DOME_B], [1.02, .735, .6, .13, DOME_C]]) doux(c, W * x, H * y, W * l, H * h, k, ['#ffe8c8', '#f4968e'], ['#8d62a0', '#584c88'], 10, 11, 5, .55); }, .015, 12],
     [.8, c => dune(c, W * .7, H * .78, W * .9, W * .6, H * 1.02, ['#e07a70', '#8c4466'], ['#3f3266', '#3c2c58'], '#7a5080')],
     [.7, c => dune(c, W * .08, H * .85, W * .5, W * .95, H * 1.12, ['#c5606a', '#6a3458'], ['#2c2450', '#2a2046'], '#40264c')]], .34);
  /* 4. une vraie mer de nuages : des centaines, petits au loin, grands près de nous */
  const flots = (c, rangs, y0, y1, graine) => { const r = de(graine); for (const k of rangs) { const t = k / 10, y = H * (y0 + (y1 - y0) * t ** 1.5), l = W * (.1 + .5 * t ** 1.4); for (let x = -l * r(); x < W + l * .4; x += l * (.34 + r() * .4)) { const L = l * (.55 + r() * .8), h = L * (.2 + r() * .22), liste = [[-.24 + r() * .08, .4 + r() * .1, .4 + r() * .4], [.02 + r() * .1, .44 + r() * .12, .7 + r() * .3], [.27 + r() * .08, .34 + r() * .1, .3 + r() * .4]]; doux(c, x, y + (r() - .5) * l * .08, L, h, liste, t < .45 ? ['#ffe9d8', '#eebfc4'] : ['#fff0e0', '#e9b4c2'], t < .45 ? ['#d4b0c6', '#c1a6c6'] : ['#a892c0', '#7b74ac'], -L / u * .035, L / u * .045, Math.max(1, L / u * .014), .75); } } };
  const MERDN = scene('Mer de nuages', 'Des centaines, jusqu’à l’horizon', 21,
    c => { ciel(c, [[0, '#24407a'], [.3, '#4f78b0'], [.5, '#a9bcd6'], [.6, '#ffdcc0'], [1, '#ffdcc0']]); halo(c, W * .68, H * .6, W * .85, '#fff0cc', .8); c.fillStyle = lin(c, 0, H * .6, 0, H, [[0, 'rgba(241,207,200,0)'], [.08, '#f1cfc8'], [.4, '#a996c0'], [1, '#4d5390']]); c.fillRect(0, H * .6, W, H * .4); },
    [[.3, c => soleil(c, W * .68, H * .56, W * .08)],
     [.5, c => flots(c, [0, 1, 2, 3, 4], .622, .98, 4)],
     [.4, c => { dune(c, W * .2, H * .585, W * .34, W * .46, H * .74, ['#e9a89a', '#a97894'], ['#59598e', '#6c6598'], '#d8b4c4'); c.globalCompositeOperation = 'destination-out'; c.fillStyle = lin(c, 0, H * .63, 0, H * .72, [[0, 'rgba(0,0,0,0)'], [1, '#000']]); c.fillRect(0, H * .63, W, H); c.globalCompositeOperation = 'source-over'; }],
     [.5, c => flots(c, [5, 6, 7], .622, .98, 12), .012, 10],
     [.5, c => flots(c, [8, 9, 10, 11], .622, .98, 33), .02, 14]], .26);
  /* 5. petits nuages doux au-dessus de l'océan */
  const FLOTTE = scene('Petits flottants', 'Ronds dessous aussi, rien de coupé', 31,
    c => { ciel(c, [[0, '#1d63ad'], [.34, '#3f93c8'], [.56, '#8fcbd6'], [.69, '#eaf3d8'], [1, '#eaf3d8']]); halo(c, W * .86, H * .2, W * .8, '#fff6d0', .6); },
    [[.4, c => { const F = [DOME_A, DOME_B, DOME_C]; [[.22, .41, .52], [.82, .49, .46], [.36, .56, .32], [.02, .61, .24], [.72, .625, .22], [.4, .65, .15], [.94, .66, .13], [.6, .675, .09], [.14, .678, .08]].forEach(([x, y, l], k) => { const L = W * l; doux(c, W * x, H * y, L, L * (.3 + .06 * (k % 3)), F[(k * 2 + 1) % 3], ['#ffffff', '#f6ecd8'], ['#bcd8e6', '#8fbcd8'], L / u * .03, L / u * .045, Math.max(1, L / u * .016), .42); }); }, .012, 14],
     [.6, c => eau(c, H * .69, [[0, '#bfe0d6'], [.14, '#4ea6c0'], [.5, '#1f6d9c'], [1, '#0d3563']], W * .7, '#f4ffe8')]], .12);
  /* 6. un géant posé sur l'horizon, au milieu, qui s'étale */
  const GEANT = scene('Le géant', 'Posé sur la mer, au milieu', 51,
    c => { const hz = H * .72; ciel(c, [[0, '#141a4e'], [.3, '#3b3f86'], [.55, '#a56aa0'], [.72, '#ffb088'], [1, '#ffb088']]); halo(c, W * .5, hz, W, '#ffd9a0', .7); },
    [[1, c => doux(c, W * .5, H * .715, W * 1.0, H * .34, [[-.38, .3, .22], [-.22, .36, .48], [-.03, .38, .82], [.1, .3, 1], [.25, .34, .6], [.39, .26, .28]], ['#ffd9b0', '#ff9480'], ['#8a5c98', '#564a86'], 0, 17, 10, .42), .006, 6],
     [.8, c => { doux(c, W * .2, H * .722, W * .7, H * .1, DOME_B, ['#ffc0a0', '#f07c84'], ['#6e4c88', '#48427c'], 6, 11, 5, .55); doux(c, W * .84, H * .722, W * .62, H * .085, DOME_A, ['#ffc0a0', '#f07c84'], ['#6e4c88', '#48427c'], -6, 11, 5, .55); }, .012, 10],
     [.6, c => eau(c, H * .72, [[0, '#f0a088'], [.14, '#8a5a90'], [.5, '#33346c'], [1, '#111638']], W * .5, '#ffd8a8')]], .3);

  /* ====================== la page ====================== */
  const LISTE = [DOUX, DUO, AMAS, MERDN, FLOTTE, GEANT], cle = ['domefondu', 'deuxdomes', 'amas', 'mer2', 'flottants', 'geant'];
  let i = 0, motif = null, t = 0, avant = 0, dernier = 0;
  const taille = () => { R = Math.min(1.6, devicePixelRatio || 1); W = toile.width = Math.round(innerWidth * R); H = toile.height = Math.round(innerHeight * R); u = Math.max(.6, Math.min(W, H * .62) / 390); motif = grain(); LISTE.forEach(s => (s.c = null)); };
  const nom = document.getElementById('nom'), aimeB = document.querySelector('[data-a="aime"]'), aimes = new Set();
  const dis = () => { const s = LISTE[i]; nom.innerHTML = `${i + 1} · ${s.nom}<small>${s.dit}</small>`; aimeB.classList.toggle('on', aimes.has(cle[i])); aimeB.setAttribute('aria-pressed', aimes.has(cle[i])); };
  const va = n => { i = (n + 6) % 6; try { localStorage.setItem('fonds5', i); } catch { /* rien */ } dis(); dernier = 0; };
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
  taille(); try { i = +localStorage.getItem('fonds5') || 0; } catch { /* rien */ } const h = +location.hash.slice(1); if (h) i = h - 1; va(i); requestAnimationFrame(tour);
})();
