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
  const scene = (nom, dit, graine, fond, plans, haut = .36, vie) => ({ nom, dit, vie,
    fais() { this.c = [couche(0, fond), ...plans.map(([flou, d, v = 0, a = 0]) => [couche(flou, d), v, a])]; this.e = etoiles(60, graine, H * haut); const r = de(graine + 1); this.p = Array.from({ length: 36 }, () => [r(), r(), r()]); },
    peins(t) {
      const [f, ...l] = this.c; g.drawImage(f, 0, 0); scintille(this.e, t); for (const [img, v, a] of l) v ? derive(img, t, v, a) : g.drawImage(img, 0, 0); this.vie?.(t);
      for (const [a, b, s] of this.p) { const p = (a + t * (.008 + .012 * s)) % 1; g.fillStyle = `rgba(255,226,190,${.4 * Math.sin(p * Math.PI)})`; g.beginPath(); g.arc(W * p, H * (.68 + .24 * b) - 18 * u * Math.sin(p * 6 + b * 9), (.5 + s) * u, 0, TAU); g.fill(); }
    } });
  const eau = (c, hz, stops, sx, lueur) => { c.fillStyle = lin(c, 0, hz, 0, H, stops); c.fillRect(0, hz, W, H - hz); halo(c, sx, hz, W * .55, lueur, .5); const r = de(19); for (let i = 0; i < 120; i++) { const a = r(), b = r() ** 1.6, q = r(), y = hz + 3 * u + b * (H - hz), demi = (4 + 34 * b * q) * u; c.fillStyle = rgba(lueur, (.6 - .45 * b) * (1 - Math.abs(a - .5) * 1.3)); c.beginPath(); c.ellipse(sx + (a - .5) * W * (.14 + .75 * b), y, demi, (.7 + 1.3 * b) * u, 0, 0, TAU); c.fill(); } };
  const soleil = (c, x, y, r, a = .85) => { halo(c, x, y, r * 3.4, '#fff0c8', a); c.fillStyle = '#fff3d0'; c.beginPath(); c.arc(x, y, r, 0, TAU); c.fill(); };

  /* les paysages de la maquette, redessinés comme les dunes : une face claire, une face à l'ombre, la coupure en S, la brume au pied, la lumière qui déborde */
  const nu = (c, x, y, l, h, liste, cl, om, dx, dy) => modele(c, dome(c, x, y, l, h, liste), y - h, y, cl, om, dx, dy, 5);
  const degr = (c, y0, y1, a, b) => lin(c, 0, y0, 0, y1, [[0, a], [1, b]]);
  const poly = (c, pts) => { c.beginPath(); const n = pts.length; for (let i = 0; i < n; i++) { const [x, y, r = 0] = pts[i], [ax, ay] = pts[(i + n - 1) % n], [bx, by] = pts[(i + 1) % n], la = Math.hypot(ax - x, ay - y) || 1, lb = Math.hypot(bx - x, by - y) || 1, ka = Math.min(r * u, la / 2) / la, kb = Math.min(r * u, lb / 2) / lb, px = x + (ax - x) * ka, py = y + (ay - y) * ka; i ? c.lineTo(px, py) : c.moveTo(px, py); c.quadraticCurveTo(x, y, x + (bx - x) * kb, y + (by - y) * kb); } c.closePath(); };
  const brumeBas = (c, y0, y1, col, a = .8) => { c.save(); c.globalCompositeOperation = 'source-atop'; c.fillStyle = degr(c, y0, y1, rgba(col, 0), rgba(col, a)); c.fillRect(0, y0, W, H - y0); c.restore(); };
  /* une masse à deux faces : la forme en clair, puis tout ce qui est d'un côté d'une ligne en S en ombre */
  const masse = (c, forme, x0, y0, x1, y1, part, cote, cl, om, bord) => {
    forme(); c.fillStyle = degr(c, y0, y1, cl[0], cl[1]); c.fill();
    const X = x0 + (x1 - x0) * part, l = x1 - x0, h = y1 - y0, s = cote;
    c.save(); forme(); c.clip(); c.beginPath(); c.moveTo(X, y0 - 9); if (bord === 'mur') c.lineTo(X, y1 + 9); else if (bord === 'dome') { c.lineTo(x0 + l * .5, y0); c.bezierCurveTo(x0 + l * .66, y0 + h * .3, X + s * l * .2, y0 + h * .5, X + s * l * .14, y1 + 9); } else c.bezierCurveTo(X - s * l * .16, y0 + h * .28, X + s * l * .16, y0 + h * .46, X, y0 + h * .68); c.bezierCurveTo(X - s * l * .12, y0 + h * .84, X + s * l * .06, y0 + h * .94, X - s * l * .04, y1 + 9);
    const fin = s > 0 ? x1 + 20 : x0 - 20; c.lineTo(fin, y1 + 9); c.lineTo(fin, y0 - 9); c.closePath(); c.fillStyle = degr(c, y0, y1, om[0], om[1]); c.fill(); c.restore(); };
  const sol = (c, y, cl, om, brume) => { dune(c, W * .8, y, W * .9, W * .6, y + H * .12, cl, om, brume); dune(c, W * .12, y + H * .07, W * .5, W * 1.0, y + H * .24, [cl[1], om[1]], [om[1], om[0]], brume); };
  const lueur = (x, y, r, col, a) => t => halo(g, W * x, H * y, W * r * (1 + .025 * Math.sin(t * 7) + .02 * Math.sin(t * 13)), col, a * (.88 + .12 * Math.sin(t * 9.3)));
  const lune = (c, x, y, r) => { halo(c, x, y, r * 7, '#ffd9a0', .4); const [m, k] = toileN(r * 3, r * 3); k.fillStyle = '#ffeccb'; k.beginPath(); k.arc(r * 1.5, r * 1.5, r, 0, TAU); k.fill(); k.globalCompositeOperation = 'destination-out'; k.beginPath(); k.arc(r * 2.02, r * 1.18, r * .86, 0, TAU); k.fill(); c.drawImage(m, x - r * 1.5, y - r * 1.5); };

  /* 1. la ville et sa mosquée */
  const fenetre = (c, x, y, w, h, a = 1) => { halo(c, x, y - h * .3, h * 2.2, '#ffb45a', .3 * a); c.fillStyle = degr(c, y - h, y, '#fff0c0', '#ffb860'); c.beginPath(); c.moveTo(x - w / 2, y); c.lineTo(x - w / 2, y - h * .65); c.quadraticCurveTo(x - w / 2, y - h * .9, x, y - h); c.quadraticCurveTo(x + w / 2, y - h * .9, x + w / 2, y - h * .65); c.lineTo(x + w / 2, y); c.closePath(); c.fill(); };
  const coupole = (c, x, y, r, cl, om) => { const f = () => { c.beginPath(); c.moveTo(x - r, y); c.bezierCurveTo(x - r * 1.14, y - r * .8, x - r * .5, y - r * 1.05, x, y - r * 1.5); c.bezierCurveTo(x + r * .5, y - r * 1.05, x + r * 1.14, y - r * .8, x + r, y); c.closePath(); }; masse(c, f, x - r, y - r * 1.5, x + r, y, .56, 1, cl, om, 'dome'); c.strokeStyle = '#ffd98f'; c.lineWidth = 2 * u; c.beginPath(); c.moveTo(x, y - r * 1.48); c.lineTo(x, y - r * 1.85); c.stroke(); };
  const minaret = (c, x, y, w, h, cl, om) => { masse(c, () => poly(c, [[x - w / 2, y], [x - w / 2, y - h, 2], [x + w / 2, y - h, 2], [x + w / 2, y]]), x - w / 2, y - h, x + w / 2, y, .55, 1, cl, om, 'mur'); masse(c, () => poly(c, [[x - w * .85, y - h], [x - w * .85, y - h - w * .5, 3], [x + w * .85, y - h - w * .5, 3], [x + w * .85, y - h]]), x - w * .85, y - h - w * .5, x + w * .85, y - h, .6, 1, cl, om, 'mur'); coupole(c, x, y - h - w * .5, w * .62, cl, om); };
  const ilot = (c, y0, graine, n, hmin, hmax, cl, om, allume) => { const r = de(graine); for (let i = 0; i < n; i++) { const w = W * (.13 + .1 * r()), x = -W * .08 + (W * 1.1) * i / n + r() * W * .05, h = H * mix(hmin, hmax, r()), y = y0 + r() * H * .015;
      masse(c, () => poly(c, [[x, y + H * .2], [x, y - h, 7], [x + w, y - h, 7], [x + w, y + H * .2]]), x, y - h, x + w, y + H * .12, .64, 1, cl, om, 'mur');
      c.fillStyle = cl[0]; for (let k = 0; k < 4; k++) { poly(c, [[x + w * (.06 + .25 * k), y - h + 2 * u], [x + w * (.06 + .25 * k), y - h - 8 * u, 3], [x + w * (.19 + .25 * k), y - h - 8 * u, 3], [x + w * (.19 + .25 * k), y - h + 2 * u]]); c.fill(); }
      for (let k = 0; k < 3; k++) if (r() < allume) fenetre(c, x + w * (.18 + .5 * r()), y - h + (28 + 34 * k) * u, 8 * u, 15 * u); } };
  const VILLE = scene('La ville le soir', 'Mosquée et maisons, lumières aux fenêtres', 61,
    c => { ciel(c, [[0, '#1e1238'], [.34, '#55305e'], [.55, '#b4656e'], [.68, '#f5ae70'], [1, '#f5ae70']]); halo(c, W * .5, H * .66, W * .95, '#ffc98a', .65); lune(c, W * .22, H * .14, W * .055); },
    [[2.2, c => { dune(c, W * .14, H * .63, W * .5, W * .7, H * .74, ['#c9808a', '#b4707f'], ['#8a5a7e', '#9a6480'], '#e8a080'); }],
     [.9, c => { const cl = ['#d98a78', '#8c4c68'], om = ['#7a466c', '#4a2c54']; const x = W * .5, y = H * .66;
        masse(c, () => poly(c, [[x - W * .24, y + H * .1], [x - W * .24, y - H * .05, 5], [x + W * .24, y - H * .05, 5], [x + W * .24, y + H * .1]]), x - W * .24, y - H * .05, x + W * .24, y + H * .1, .68, 1, cl, om, 'mur');
        minaret(c, x - W * .29, y + H * .06, W * .055, H * .2, cl, om); minaret(c, x + W * .29, y + H * .06, W * .055, H * .2, cl, om);
        coupole(c, x - W * .17, y - H * .05, W * .07, cl, om); coupole(c, x + W * .17, y - H * .05, W * .07, cl, om); coupole(c, x, y - H * .05, W * .15, ['#eba080', '#a85a6c'], om);
        for (const k of [-.16, -.08, .08, .16]) fenetre(c, x + W * k, y - H * .008, W * .026, H * .026); fenetre(c, x, y + H * .012, W * .06, H * .05); brumeBas(c, y, y + H * .08, '#d9856f', .7); }],
     [.6, c => { ilot(c, H * .77, 5, 7, .03, .09, ['#b06a6c', '#6a3858'], ['#5c3258', '#382046'], .5); brumeBas(c, H * .72, H * .8, '#c47872', .45); }],
     [.5, c => { c.fillStyle = degr(c, H * .86, H, '#4a2a50', '#1e1232'); c.fillRect(0, H * .91, W, H * .1); ilot(c, H * .9, 9, 9, .04, .13, ['#7c4664', '#2e1a3e'], ['#3c2450', '#1e1232'], .6); }]], .3);

  /* 2. la tente au bord du lac */
  const tente = (c, x, y, l, h) => { const a = [x, y - h], g1 = [x - l * .5, y], d1 = [x + l * .5, y], m = [x + l * .12, y + h * .05];
    halo(c, x, y, l * .9, '#ffb45a', .5);
    const face = (p, q, col) => { c.beginPath(); c.moveTo(...a); c.quadraticCurveTo((a[0] + p[0]) / 2 + l * .03, (a[1] + p[1]) / 2 + h * .06, ...p); c.lineTo(...q); c.quadraticCurveTo((a[0] + q[0]) / 2 - l * .03, (a[1] + q[1]) / 2 + h * .06, ...a); c.closePath(); c.fillStyle = lin(c, x, y - h, x, y, col); c.fill(); };
    face(g1, m, [[0, '#3c6a70'], [1, '#e0a066']]); face(m, d1, [[0, '#14343f'], [1, '#5c4a44']]);
    c.beginPath(); c.moveTo(x - l * .09, y - h * .72); c.quadraticCurveTo(x - l * .12, y - h * .3, x - l * .25, y); c.lineTo(x + l * .03, y + h * .03); c.quadraticCurveTo(x - l * .04, y - h * .35, x - l * .09, y - h * .72); c.fillStyle = degr(c, y - h * .72, y, '#ffcf80', '#fff0bc'); c.fill();
    c.strokeStyle = '#14343f'; c.lineWidth = 3 * u; c.beginPath(); c.moveTo(...a); c.lineTo(x, y - h * 1.14); c.stroke(); };
  const flamme = (x, y, s) => t => { const fx = W * x, fy = H * y; halo(g, fx, fy - s * u, W * .34 * (1 + .03 * Math.sin(t * 11)), '#ff9a40', .42);
    for (const [k, col] of [[1, '#ff8a3c'], [.66, '#ffc058'], [.36, '#fff0b8']]) { const h = s * 2.3 * u * k * (1 + .12 * Math.sin(t * 9 + k * 5)), w = s * .8 * u * k, p = Math.sin(t * 6 + k * 3) * w * .35; g.fillStyle = col; g.beginPath(); g.moveTo(fx - w, fy); g.bezierCurveTo(fx - w, fy - h * .45, fx + p - w * .1, fy - h * .6, fx + p, fy - h); g.bezierCurveTo(fx + p + w * .1, fy - h * .6, fx + w, fy - h * .45, fx + w, fy); g.quadraticCurveTo(fx, fy + w * .55, fx - w, fy); g.fill(); } };
  const reflets = (c, x, y, col, n) => { const r = de(31); for (let i = 0; i < n; i++) { const b = r(); c.fillStyle = rgba(col, .6 * (1 - b)); c.beginPath(); c.ellipse(x + (r() - .5) * W * (.04 + .14 * b), y + b * H * .2, (4 + 24 * r()) * u * (.4 + b), (.8 + b) * u, 0, 0, TAU); c.fill(); } };
  const LAC = scene('La tente au bord du lac', 'Le feu éclaire la toile et l’eau', 67,
    c => { ciel(c, [[0, '#05202c'], [.3, '#0f4452'], [.52, '#3f7d7c'], [.66, '#b8cda4'], [1, '#b8cda4']]); halo(c, W * .76, H * .56, W * .9, '#f0e6b0', .5); lune(c, W * .76, H * .16, W * .065); },
    [[2.4, c => dune(c, W * .16, H * .52, W * .6, W * .8, H * .68, ['#6c9a94', '#4f807e'], ['#356668', '#44746f'], '#a8c0a0')],
     [1.2, c => dune(c, W * .74, H * .555, W * .85, W * .5, H * .69, ['#4f8884', '#2c5c62'], ['#163e48', '#245056'], '#7fa494')],
     [.6, c => { eau(c, H * .66, [[0, '#8fb49c'], [.12, '#3c7474'], [.45, '#154750'], [1, '#06222c']], W * .76, '#fff0c0'); reflets(c, W * .34, H * .76, '#ffb45a', 40); }],
     [.6, c => { dune(c, W * .24, H * .715, W * .6, W * 1.1, H * .8, ['#8f8a5e', '#4c5a48'], ['#203c3c', '#2c4642'], '#b09060'); tente(c, W * .3, H * .735, W * .44, H * .14); halo(c, W * .6, H * .75, W * .24, '#ff9a40', .5);
        c.strokeStyle = '#201a1c'; c.lineCap = 'round'; c.lineWidth = 5 * u; c.beginPath(); c.moveTo(W * .575, H * .752); c.lineTo(W * .645, H * .741); c.moveTo(W * .575, H * .741); c.lineTo(W * .645, H * .752); c.stroke(); }],
     [.8, c => dune(c, W * .9, H * .86, W * .85, W * .5, H * 1.1, ['#2f5a58', '#102e34'], ['#06181e', '#081c22'], '#1c3c40')]], .4,
    flamme(.61, .742, 11));

  /* 3. les grands rochers d'Al-Oula */
  const roche = (c, pts, part, cl, om, brume) => { const xs = pts.map(q => q[0]), ys = pts.map(q => q[1]), x0 = Math.min(...xs), x1 = Math.max(...xs), y0 = Math.min(...ys), y1 = Math.max(...ys), f = () => poly(c, pts);
    masse(c, f, x0, y0, x1, y1, part, 1, cl, om);
    c.save(); f(); c.clip(); c.filter = `blur(${2 * u}px)`; for (const [k, a] of [[.2, .16], [.33, .1], [.52, .14], [.68, .09]]) { const y = y0 + (y1 - y0) * k; c.strokeStyle = `rgba(60,20,50,${a})`; c.lineWidth = (y1 - y0) * .035; c.beginPath(); c.moveTo(x0 - 9, y); c.bezierCurveTo(x0 + (x1 - x0) * .3, y + 9 * u, x0 + (x1 - x0) * .6, y - 7 * u, x1 + 9, y + 4 * u); c.stroke(); }
    c.filter = 'none'; c.strokeStyle = 'rgba(255,220,170,.55)'; c.lineWidth = 5 * u; c.filter = `blur(${2 * u}px)`; f(); c.save(); c.translate(3 * u, 2 * u); c.stroke(); c.restore(); c.filter = 'none';
    c.fillStyle = degr(c, y0 + (y1 - y0) * .55, y1, rgba(brume, 0), rgba(brume, .85)); c.fillRect(x0, y0, x1 - x0, y1 - y0); c.restore(); };
  const P = l => l.map(([x, y, r]) => [W * x, H * y, r]);
  const ROCHERS = scene('Les rochers', 'Le grès au soleil couchant', 71,
    c => { ciel(c, [[0, '#27163c'], [.32, '#6e2f55'], [.54, '#cf6a5c'], [.7, '#ffbe72'], [1, '#ffbe72']]); halo(c, W * .3, H * .6, W * .95, '#ffd590', .75); },
    [[.6, c => soleil(c, W * .3, H * .57, W * .085)],
     [1.6, c => roche(c, P([[.22, .75], [.26, .65, 14], [.31, .625, 10], [.37, .63, 14], [.42, .66, 8], [.46, .75]]), .5, ['#e58a68', '#b9606a'], ['#98506a', '#a85c6c'], '#f0a878')],
     [.8, c => roche(c, P([[.5, .8], [.55, .7, 6], [.57, .42, 18], [.64, .395, 14], [.68, .36, 8], [.82, .345, 16], [.86, .385, 6], [.93, .4, 20], [.96, .6, 10], [1.08, .8]]), .6, ['#f09a70', '#a94e64'], ['#8a3c62', '#5e2c56'], '#e8906c'), 0],
     [.9, c => roche(c, P([[-.12, .82], [-.08, .52, 16], [.02, .47, 14], [.09, .485, 8], [.13, .56, 14], [.18, .66, 10], [.24, .82]]), .46, ['#d97a66', '#8a4060'], ['#70325a', '#4c244c'], '#c9706a')],
     [.8, c => sol(c, H * .71, ['#f09a6c', '#b45c66'], ['#74385e', '#8c4664'], '#f0a476')],
     [.7, c => dune(c, W * .7, H * .86, W * .8, W * .55, H * 1.1, ['#8c4660', '#3a1c40'], ['#24102e', '#281232'], '#4c2444')]], .28);

  /* 4. la lanterne sous l'arche */
  const arche = (c, m, haut, bas) => { c.moveTo(m, bas); c.lineTo(m, haut + H * .14); c.bezierCurveTo(m, haut + H * .05, W * .36, haut + H * .02, W / 2, haut); c.bezierCurveTo(W * .64, haut + H * .02, W - m, haut + H * .05, W - m, haut + H * .14); c.lineTo(W - m, bas); c.closePath(); };
  const lanterne = (c, x, y, l, h) => { const verre = () => poly(c, [[x - l * .34, y - h * .1], [x - l * .48, y - h * .55, 14], [x - l * .3, y - h * .72, 4], [x + l * .3, y - h * .72, 4], [x + l * .48, y - h * .55, 14], [x + l * .34, y - h * .1]]);
    halo(c, x, y - h * .4, l * 2.6, '#ffaa48', .6); verre(); c.fillStyle = lin(c, x - l * .5, 0, x + l * .5, 0, [[0, '#c9702c'], [.42, '#ffe9ac'], [.62, '#ffc45c'], [1, '#8c3e22']]); c.fill(); halo(c, x, y - h * .36, l * .5, '#fffbe0', .95);
    const metal = (f, y0, y1) => masse(c, f, x - l * .5, y0, x + l * .5, y1, .55, 1, ['#8a5a4a', '#4a2a34'], ['#2c1628', '#1c0e1e']);
    metal(() => poly(c, [[x - l * .42, y], [x - l * .36, y - h * .11, 5], [x + l * .36, y - h * .11, 5], [x + l * .42, y]]), y - h * .11, y);
    metal(() => { c.beginPath(); c.moveTo(x - l * .4, y - h * .71); c.bezierCurveTo(x - l * .36, y - h * .86, x - l * .1, y - h * .83, x, y - h * .94); c.bezierCurveTo(x + l * .1, y - h * .83, x + l * .36, y - h * .86, x + l * .4, y - h * .71); c.closePath(); }, y - h * .94, y - h * .71);
    c.strokeStyle = '#3a1e2a'; c.lineWidth = l * .045; c.beginPath(); c.arc(x, y - h * .99, l * .11, 0, TAU); c.stroke();
    c.lineWidth = l * .035; for (const k of [-.19, .19]) { c.beginPath(); c.moveTo(x + l * k * .9, y - h * .72); c.quadraticCurveTo(x + l * k * 1.7, y - h * .45, x + l * k * 1.2, y - h * .1); c.stroke(); } };
  const LAMPE = scene('La lanterne', 'Sa lumière sur les murs', 73,
    c => { ciel(c, [[0, '#14163c'], [.34, '#3c2c60'], [.56, '#9c5670'], [.68, '#e8956a'], [1, '#e8956a']]); lune(c, W * .66, H * .3, W * .048); },
    [[2, c => { dune(c, W * .28, H * .57, W * .5, W * .7, H * .68, ['#c07078', '#94546c'], ['#64406a', '#7a4c6c'], '#d88c74'); dune(c, W * .82, H * .6, W * .7, W * .4, H * .72, ['#a45c74', '#6c3c62'], ['#48305c', '#553460'], '#b86c70'); }],
     [.7, c => { const bas = H * .75, mur = () => { c.beginPath(); c.rect(-9, -9, W + 18, H + 18); arche(c, W * .15, H * .21, bas); };
        mur(); c.fillStyle = degr(c, 0, H, '#170d26', '#24122a'); c.fill('evenodd');
        c.save(); mur(); c.clip('evenodd'); halo(c, W / 2, H * .66, W * .95, '#ff9a50', .55); c.restore();
        /* l'épaisseur du mur : un côté éclairé, l'autre non */
        c.save(); c.beginPath(); arche(c, W * .15, H * .21, bas); arche(c, W * .2, H * .235, bas); c.clip('evenodd'); c.fillStyle = lin(c, W * .15, 0, W * .85, 0, [[0, '#5c2c44'], [.3, '#a85a52'], [.5, '#c9785c'], [.7, '#8c4450'], [1, '#3c1c38']]); c.fillRect(0, 0, W, bas); c.fillStyle = degr(c, H * .2, bas, 'rgba(20,8,30,.6)', 'rgba(20,8,30,0)'); c.fillRect(0, 0, W, bas); c.restore();
        c.fillStyle = degr(c, bas, bas + H * .03, '#e09a68', '#8a4650'); c.fillRect(0, bas, W, H * .03); c.fillStyle = degr(c, bas + H * .03, H, '#4a2238', '#140a22'); c.fillRect(0, bas + H * .03, W, H);
        halo(c, W / 2, bas, W * .6, '#ffb45a', .65); }],
     [.5, c => { c.fillStyle = 'rgba(30,8,24,.45)'; c.beginPath(); c.ellipse(W / 2, H * .754, W * .17, H * .009, 0, 0, TAU); c.fill(); lanterne(c, W / 2, H * .752, W * .27, H * .2); }]], .3,
    lueur(.5, .675, .3, '#ffb050', .22));

  /* ====================== la page ====================== */
  const LISTE = [VILLE, LAC, ROCHERS, LAMPE], cle = ['ville', 'tente', 'rochers', 'lanterne'];
  let i = 0, motif = null, t = 0, avant = 0, dernier = 0;
  const taille = () => { R = Math.min(1.6, devicePixelRatio || 1); W = toile.width = Math.round(innerWidth * R); H = toile.height = Math.round(innerHeight * R); u = Math.max(.6, Math.min(W, H * .62) / 390); motif = grain(); LISTE.forEach(s => (s.c = null)); };
  const nom = document.getElementById('nom'), aimeB = document.querySelector('[data-a="aime"]'), aimes = new Set();
  const dis = () => { const s = LISTE[i]; nom.innerHTML = `${i + 1} · ${s.nom}<small>${s.dit}</small>`; aimeB.classList.toggle('on', aimes.has(cle[i])); aimeB.setAttribute('aria-pressed', aimes.has(cle[i])); };
  const va = n => { i = (n + 4) % 4; try { localStorage.setItem('paysages1', i); } catch { /* rien */ } dis(); dernier = 0; };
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
  taille(); try { i = +localStorage.getItem('paysages1') || 0; } catch { /* rien */ } const h = +location.hash.slice(1); if (h) i = h - 1; va(i); requestAnimationFrame(tour);
})();
