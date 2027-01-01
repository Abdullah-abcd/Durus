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
  const scintille = (l, t) => { for (const [x, y, s, p, v] of l) { g.fillStyle = `rgba(255,250,238,${(.25 + .6 * (.5 + .5 * Math.sin(t * v + p))) * (1 - y / H)})`; g.beginPath(); g.arc(x, y, s * (.78 + .34 * Math.sin(t * v * 1.9 + p * 2)), 0, TAU); g.fill(); if (s > 1.75 * u) { const k = Math.max(0, Math.sin(t * v + p)) ** 6 * (1 - y / H); if (k > .03) { g.fillStyle = `rgba(255,250,238,${.75 * k})`; lame(g, x, y, s * 4 * k, .45 * u); g.fillRect(x - .35 * u, y - s * 3.4 * k, .7 * u, s * 6.8 * k); } } } };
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
    fais() { this.c = [couche(0, fond), ...plans.map(p => p.vivant ? [null, 0, 0, p.vivant] : [couche(p[0], p[1]), p[2] || 0, p[3] || 0])]; this.e = haut ? etoiles(60, graine, H * haut) : []; const r = de(graine + 1); this.p = Array.from({ length: 36 }, () => [r(), r(), r()]); },
    peins(t) {
      const [f, ...l] = this.c; g.drawImage(f, 0, 0); scintille(this.e, t); for (const [img, v, a, vivant] of l) vivant ? vivant(t) : v ? derive(img, t, v, a) : g.drawImage(img, 0, 0); this.vie?.(t);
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

  /* tout est vu de loin : le paysage d'abord, les choses petites et posées sur le sol */
  const fenetre = (c, x, y, w, h, a = 1) => { halo(c, x, y - h * .3, h * 2.2, '#ffb45a', .3 * a); c.fillStyle = degr(c, y - h, y, '#fff0c0', '#ffb860'); c.beginPath(); c.moveTo(x - w / 2, y); c.lineTo(x - w / 2, y - h * .65); c.quadraticCurveTo(x - w / 2, y - h * .9, x, y - h); c.quadraticCurveTo(x + w / 2, y - h * .9, x + w / 2, y - h * .65); c.lineTo(x + w / 2, y); c.closePath(); c.fill(); };
  const coupole = (c, x, y, r, cl, om) => { const f = () => { c.beginPath(); c.moveTo(x - r, y); c.bezierCurveTo(x - r * 1.14, y - r * .8, x - r * .5, y - r * 1.05, x, y - r * 1.5); c.bezierCurveTo(x + r * .5, y - r * 1.05, x + r * 1.14, y - r * .8, x + r, y); c.closePath(); }; masse(c, f, x - r, y - r * 1.5, x + r, y, .56, 1, cl, om, 'dome'); c.strokeStyle = '#ffd98f'; c.lineWidth = 2 * u; c.beginPath(); c.moveTo(x, y - r * 1.48); c.lineTo(x, y - r * 1.85); c.stroke(); };
  const reflets = (c, x, y, col, n) => { const r = de(31); for (let i = 0; i < n; i++) { const b = r(); c.fillStyle = rgba(col, .6 * (1 - b)); c.beginPath(); c.ellipse(x + (r() - .5) * W * (.04 + .14 * b), y + b * H * .2, (4 + 24 * r()) * u * (.4 + b), (.8 + b) * u, 0, 0, TAU); c.fill(); } };
  const bloc = (c, x, y, w, h, cl, om, ombre = .7) => masse(c, () => poly(c, [[x, y], [x, y - h, 2], [x + w, y - h, 2], [x + w, y]]), x, y - h, x + w, y, ombre, 1, cl, om, 'mur');
  const minaret = (c, x, y, w, h, cl, om) => { bloc(c, x - w / 2, y, w, h, cl, om, .6); bloc(c, x - w * .85, y - h + w * .6, w * 1.7, w * .5, cl, om, .6); bloc(c, x - w * .35, y - h, w * .7, w * 1.3, cl, om, .6); coupole(c, x, y - h - w * 1.3, w * .42, cl, om); };
  /* un village : des maisons basses de largeurs différentes, toits plats ou petits dômes, serrées en grappe sur la colline */
  const village = (c, y, x0, x1, graine, n, hmin, hmax, cl, om, allume) => { const r = de(graine); for (let i = 0; i < n; i++) { const w = W * (.05 + .06 * r()), x = mix(x0, x1, (i + r() * .7) / n) * W, h = H * mix(hmin, hmax, r()), yy = y + r() * H * .006; bloc(c, x, yy + H * .02, w, h + H * .02, cl, om, .68); if (r() < .22) coupole(c, x + w / 2, yy - h, w * .34, cl, om); if (r() < allume) fenetre(c, x + w * (.25 + .25 * r()), yy - h * .3, 4.5 * u, 8 * u, .8); if (r() < allume * .5) fenetre(c, x + w * .75, yy - h * .55, 4 * u, 7 * u, .7); } };
  /* 2. la tente au loin, au bord du lac */
  const tente = (c, x, y, l, h) => { halo(c, x - l * .1, y - h * .3, l * .9, '#ffb45a', .4);
    const toit = (col, pts) => { c.beginPath(); pts(); c.closePath(); c.fillStyle = lin(c, 0, y - h, 0, y, col); c.fill(); };
    /* grande toile : un faîte, des pans qui retombent en creux, un flanc à l'ombre */
    toit([[0, '#7c6a5c'], [1, '#e2b478']], () => { c.moveTo(x - l * .52, y); c.quadraticCurveTo(x - l * .3, y - h * .18, x - l * .2, y - h); c.quadraticCurveTo(x - l * .02, y - h * .8, x + l * .18, y - h * .9); c.quadraticCurveTo(x + l * .2, y - h * .3, x + l * .24, y); });
    toit([[0, '#1c3038'], [1, '#54463e']], () => { c.moveTo(x + l * .18, y - h * .9); c.quadraticCurveTo(x + l * .34, y - h * .25, x + l * .52, y); c.lineTo(x + l * .24, y); c.quadraticCurveTo(x + l * .2, y - h * .3, x + l * .18, y - h * .9); });
    toit([[0, '#ffd890'], [1, '#fff2c4']], () => { c.moveTo(x - l * .2, y - h * .66); c.quadraticCurveTo(x - l * .2, y - h * .25, x - l * .33, y); c.lineTo(x - l * .03, y); c.quadraticCurveTo(x - l * .16, y - h * .25, x - l * .2, y - h * .66); });
    c.strokeStyle = 'rgba(30,30,34,.55)'; c.lineWidth = 1.3 * u; c.beginPath(); c.moveTo(x - l * .2, y - h); c.lineTo(x - l * .66, y + h * .04); c.moveTo(x + l * .18, y - h * .9); c.lineTo(x + l * .66, y + h * .04); c.stroke(); };
  /* un petit feu : la lueur fait tout, trois langues fines et quelques braises qui montent */
  const flamme = (x, y) => t => { const fx = W * x, fy = H * y; halo(g, fx, fy - 6 * u, W * .2 * (1 + .04 * Math.sin(t * 11)), '#ff9a40', .5);
    g.fillStyle = '#2a1c1c'; for (const d of [-9, -3, 4, 10]) { g.beginPath(); g.ellipse(fx + d * u, fy + 2 * u, 4.5 * u, 2.6 * u, 0, 0, TAU); g.fill(); }
    for (const [d, h, w, col, v] of [[-3, 13, 4, '#ff8a3c', 8], [3, 16, 4.5, '#ff9e46', 11], [0, 9, 3, '#ffe29a', 14]]) { const hh = h * u * (1 + .16 * Math.sin(t * v)), px = fx + d * u + Math.sin(t * v * .7) * 1.6 * u; g.fillStyle = col; g.beginPath(); g.moveTo(fx + d * u - w * u, fy); g.quadraticCurveTo(fx + d * u - w * u * .6, fy - hh * .55, px, fy - hh); g.quadraticCurveTo(fx + d * u + w * u * 1.1, fy - hh * .4, fx + d * u + w * u, fy); g.closePath(); g.fill(); }
    for (let k = 0; k < 5; k++) { const p = (t * .25 + k * .21) % 1; g.fillStyle = `rgba(255,190,110,${.8 * (1 - p)})`; g.beginPath(); g.arc(fx + Math.sin(p * 7 + k) * 7 * u, fy - (14 + p * 46) * u, 1.1 * u, 0, TAU); g.fill(); } };
  /* 3. un massif de grès posé sur le sable */
  const P = l => l.map(([x, y, r]) => [W * x, H * y, r]);
  const roche = (c, pts, part, cl, om) => { const xs = pts.map(q => q[0]), ys = pts.map(q => q[1]), x0 = Math.min(...xs), x1 = Math.max(...xs), y0 = Math.min(...ys), y1 = Math.max(...ys), f = () => poly(c, pts);
    masse(c, f, x0, y0, x1, y1, part, 1, cl, om);
    c.save(); f(); c.clip(); c.filter = `blur(${1.5 * u}px)`; for (const [k, a] of [[.22, .16], [.4, .11], [.6, .13]]) { const y = y0 + (y1 - y0) * k; c.strokeStyle = `rgba(60,20,50,${a})`; c.lineWidth = (y1 - y0) * .04; c.beginPath(); c.moveTo(x0 - 9, y); c.bezierCurveTo(x0 + (x1 - x0) * .3, y + 3 * u, x0 + (x1 - x0) * .6, y - 3 * u, x1 + 9, y + 2 * u); c.stroke(); } c.filter = 'none'; c.restore(); };
  /* 4. la fenêtre d'une maison, le soir : le mur, le rebord, le rideau, le tapis */
  const arche = (c, x0, x1, haut, bas) => { const m = (x0 + x1) / 2, l = x1 - x0; c.moveTo(x0, bas); c.lineTo(x0, haut + l * .52); c.bezierCurveTo(x0, haut + l * .2, m - l * .2, haut + l * .1, m, haut); c.bezierCurveTo(m + l * .2, haut + l * .1, x1, haut + l * .2, x1, haut + l * .52); c.lineTo(x1, bas); c.closePath(); };
  const lanterne = (c, x, y, l, h) => { const verre = () => poly(c, [[x - l * .34, y - h * .1], [x - l * .5, y - h * .6, 6], [x - l * .34, y - h * .7, 3], [x + l * .34, y - h * .7, 3], [x + l * .5, y - h * .6, 6], [x + l * .34, y - h * .1]]);
    halo(c, x, y - h * .42, l * 3.4, '#ffaa48', .6); verre(); c.fillStyle = lin(c, x - l * .5, 0, x + l * .5, 0, [[0, '#c9702c'], [.42, '#ffe9ac'], [.62, '#ffc45c'], [1, '#8c3e22']]); c.fill(); halo(c, x, y - h * .38, l * .55, '#fffbe0', .95);
    const metal = (f, y0, y1) => masse(c, f, x - l * .5, y0, x + l * .5, y1, .55, 1, ['#8a5a4a', '#4a2a34'], ['#2c1628', '#1c0e1e'], 'mur');
    metal(() => poly(c, [[x - l * .42, y], [x - l * .34, y - h * .11, 3], [x + l * .34, y - h * .11, 3], [x + l * .42, y]]), y - h * .11, y);
    metal(() => { c.beginPath(); c.moveTo(x - l * .44, y - h * .69); c.bezierCurveTo(x - l * .34, y - h * .78, x - l * .08, y - h * .8, x, y - h * .92); c.bezierCurveTo(x + l * .08, y - h * .8, x + l * .34, y - h * .78, x + l * .44, y - h * .69); c.closePath(); }, y - h * .92, y - h * .69);
    c.strokeStyle = '#3a1e2a'; c.lineWidth = l * .07; c.beginPath(); c.arc(x, y - h * .955, l * .14, 0, TAU); c.stroke();
    c.lineWidth = l * .05; c.beginPath(); for (const k of [-.17, .17]) { c.moveTo(x + l * k * .8, y - h * .69); c.lineTo(x + l * k * 1.1, y - h * .1); } c.stroke(); };
  /* ---------- grands paysages : seules de grandes choses, les formes simples y suffisent ---------- */
  /* un nuage discret : presque la couleur du ciel, un haut bosselé doux, le bas qui se dissout. h = hauteur, a = force. lum = [couleur, dx] : un liseré de lumière côté soleil ou lune */
  const nuee = (c, x, y, l, h, col, a, graine = 3, lum) => { const r = de(graine * 977 + 13); for (let i = 0; i < 4; i++) r();
    /* chaque graine donne une forme à elle : nombre de bosses, sommet décalé, largeurs inégales */
    const n = 6 + Math.floor(r() * 5), sommet = (r() - .5) * .5, liste = []; for (let i = 0; i < n; i++) { const m = -.44 + .88 * (i + .2 + .6 * r()) / n, env = Math.max(.16, 1 - Math.abs(m - sommet) * 1.7); liste.push([m, .14 + .26 * r() * env + .06, env * (.45 + .55 * r())]); } const [t, k] = toileN(), f = dome(k, x, y, l, h, liste);
    f(); k.fillStyle = degr(k, y - h, y, rgba(lum ? lum[0] : col, a), rgba(col, 0)); k.fill();
    if (lum) { k.save(); f(); k.clip(); k.filter = `blur(${3 * u}px)`; k.translate(lum[1] * u, 7 * u); f(); k.fillStyle = degr(k, y - h, y, rgba(col, a), rgba(col, 0)); k.globalCompositeOperation = 'source-atop'; k.fill(); k.restore(); }
    c.filter = `blur(${2.2 * u}px)`; c.drawImage(t, 0, 0); c.filter = 'none'; };
  /* une nappe : de longues bandes effilées, posées en escalier, le dessus éclairé */
  const nappe = (c, x, y, l, e, col, lum, a) => { c.save(); c.filter = `blur(${1.6 * u}px)`; for (const [dx, dy, k, q] of [[0, 0, 1, 1], [.2, 1.5, .72, .75], [-.24, -1.2, .55, .6]]) { const cx = x + dx * l, cy = y + dy * e * u, d = l * k / 2, th = e * q * u; c.beginPath(); c.moveTo(cx - d, cy); c.bezierCurveTo(cx - d * .45, cy - th * .3, cx - d * .2, cy - th * 1.3, cx + d * .15, cy - th); c.bezierCurveTo(cx + d * .4, cy - th * .8, cx + d * .6, cy - th * .25, cx + d, cy); c.bezierCurveTo(cx + d * .4, cy + th * .35, cx - d * .5, cy + th * .35, cx - d, cy); c.fillStyle = degr(c, cy - th, cy + th * .35, rgba(lum, a), rgba(col, a * .55)); c.fill(); } c.restore(); };
  /* un voile : deux ou trois traînées fines et floues, pour un ciel presque nu */
  const voile = (c, x, y, l, col, a) => { c.save(); c.filter = `blur(${2.5 * u}px)`; c.fillStyle = rgba(col, a); for (const [dx, dy, k, e] of [[0, 0, 1, 7], [.22, 13, .7, 5], [-.18, -11, .5, 4]]) { c.beginPath(); c.ellipse(x + dx * l, y + dy * u, l * k / 2, e * u, 0, 0, TAU); c.fill(); } c.restore(); };
  /* une chaîne : sommets [x, y] en parts de l'écran, des pentes un peu creuses, la face droite ou gauche à peine plus sombre, la brume au pied */
  const chaine = (c, pts, pied, haut, bas, brume, a = .9, face) => { const Q = pts.map(([x, y]) => [W * x, H * y]), f = () => { c.beginPath(); c.moveTo(Q[0][0], H); c.lineTo(...Q[0]); for (let i = 1; i < Q.length; i++) { const [ax, ay] = Q[i - 1], [bx, by] = Q[i]; c.quadraticCurveTo((ax + bx) / 2, (ay + by) / 2 + Math.abs(by - ay) * .16, bx, by); } c.lineTo(Q[Q.length - 1][0], H); c.closePath(); };
    const top = Math.min(...Q.map(q => q[1])); f(); c.fillStyle = degr(c, top, H * pied, haut, bas); c.fill();
    if (face) { c.save(); f(); c.clip(); c.fillStyle = face; for (let i = 1; i < Q.length - 1; i++) { const [x, y] = Q[i]; if (y > Q[i - 1][1] || y > Q[i + 1][1]) continue; const [bx, by] = Q[i + 1]; c.beginPath(); c.moveTo(x, y); c.lineTo(bx, by); c.quadraticCurveTo(x + (bx - x) * .45, by + 6 * u, x + (bx - x) * .2, y + (H * pied - y) * .75); c.quadraticCurveTo(x - 4 * u, y + (by - y) * .6, x, y); c.fill(); } c.restore(); }
    f(); c.fillStyle = degr(c, H * pied - H * .075, H * pied + H * .012, rgba(brume, 0), rgba(brume, a)); c.fill(); };
  /* une crête de sapins au loin : une seule masse dentelée, jamais un arbre détaillé */
  const sapins = (c, crete, hmin, hmax, col, bas, graine) => { const r = de(graine), y = x => { const k = x / W; let i = 1; while (i < crete.length - 1 && crete[i][0] < k) i++; const [ax, ay] = crete[i - 1], [bx, by] = crete[i]; return H * (ay + (by - ay) * Math.max(0, Math.min(1, (k - ax) / (bx - ax || 1)))); };
    c.fillStyle = degr(c, H * Math.min(...crete.map(q => q[1])) - hmax * u, H * bas, col[0], col[1]); c.beginPath(); c.moveTo(-9, H); c.lineTo(-9, y(0)); let x = -9; while (x < W + 9) { const h = (hmin + (hmax - hmin) * r() ** 1.5) * u, w = h * (.34 + .1 * r()), yy = y(x + w / 2) + 3 * u; c.lineTo(x, yy); for (const k of [1, 2]) { c.lineTo(x + w / 2 - w * .16 * k, yy - h * (1 - k * .3)); c.lineTo(x + w / 2 - w * .09 * k, yy - h * (1 - k * .3)); } c.lineTo(x + w / 2, yy - h); for (const k of [2, 1]) { c.lineTo(x + w / 2 + w * .09 * k, yy - h * (1 - k * .3)); c.lineTo(x + w / 2 + w * .16 * k, yy - h * (1 - k * .3)); } c.lineTo(x + w, yy); x += w * (.62 + .5 * r()); } c.lineTo(W + 9, H); c.closePath(); c.fill(); };
  /* une haute dune : la crête part du sommet en S, une face au soleil, une face à l'ombre */
  const grande = (c, px, py, gx, gy, dx, dy, bas, clair, ombre) => { const X = W * px, Y = H * py, Gx = W * gx, Gy = H * gy, Dx = W * dx, Dy = H * dy, B = H * bas, h = B - Y;
    const f = () => { c.beginPath(); c.moveTo(Gx, Gy); c.quadraticCurveTo(Gx + (X - Gx) * .65, Gy + (Y - Gy) * .35, X, Y); c.quadraticCurveTo(X + (Dx - X) * .3, Y + (Dy - Y) * .72, Dx, Dy); c.lineTo(Dx, H + 9); c.lineTo(Gx, H + 9); c.closePath(); };
    f(); c.fillStyle = degr(c, Y, B, ombre[0], ombre[1]); c.fill();
    c.save(); f(); c.clip(); c.beginPath(); c.moveTo(X, Y - 2); c.bezierCurveTo(X - W * .09, Y + h * .26, X + W * .12, Y + h * .34, X + W * .03, Y + h * .56); c.bezierCurveTo(X - W * .08, Y + h * .76, X - W * .2, Y + h * .84, X - W * .12, H + 9); c.lineTo(W + 99, H + 9); c.lineTo(W + 99, Y - 2); c.closePath(); c.fillStyle = lin(c, X, Y, X + W * .25, B, [[0, clair[0]], [1, clair[1]]]); c.fill(); c.restore(); };
  /* ---------- paysages naturels : des crêtes irrégulières qui traversent tout l'écran ---------- */
  /* une crête : les points de contrôle [x, y] en parts de l'écran. Entre deux, la pente se creuse (le sommet reste pointu) et s'effrite sans former de carré */
  const crete = (pts, rude, graine) => { const r = de(graine * 131 + 7), l = [[W * pts[0][0], H * pts[0][1], 1]]; for (let i = 1; i < pts.length; i++) { const [ax, ay] = l[l.length - 1], bx = W * pts[i][0], by = H * pts[i][1], dy = Math.abs(by - ay), long = Math.hypot(bx - ax, by - ay), bruit = []; for (let o = 0; o < 4; o++) { const f = 2 ** (o + 1); bruit.push(Array.from({ length: f + 1 }, (_, k) => (k === 0 || k === f) ? 0 : (r() - .5) * long * rude * .42 / f ** .9)); }
      for (let k = 1; k <= 32; k++) { const q = k / 32; let e = 0; for (const n of bruit) { const p = q * (n.length - 1), j = Math.min(n.length - 2, Math.floor(p)); e += n[j] + (n[j + 1] - n[j]) * (p - j); } l.push([ax + (bx - ax) * q, ay + (by - ay) * q + Math.sin(Math.PI * q) * dy * .16 + e, k === 32 ? 1 : 0]); } } return l; };
  const tracer = (c, l, bas) => () => { c.beginPath(); c.moveTo(l[0][0], bas); for (const [x, y] of l) c.lineTo(x, y); c.lineTo(l[l.length - 1][0], bas); c.closePath(); };
  /* une montagne : la roche, la neige en langues, puis la face à l'ombre qui descend de chaque sommet (soleil à gauche si cote = 1) ; la brume au pied */
  const relief = (c, pts, { pied, roc, neige, ombre, brume, bm = .9, cote = 1, graine = 5, rude = .34, calotte = .085 }) => { const l = crete(pts, rude, graine), B = H * pied, top = Math.min(...l.map(q => q[1])), f = tracer(c, l, H), r = de(graine + 9);
    f(); c.fillStyle = degr(c, top, B, roc[0], roc[1]); c.fill(); c.save(); f(); c.clip();
    const cles = l.map((q, i) => [q, i]).filter(([q]) => q[2]).map(([, i]) => i);
    for (let k = 1; k < cles.length - 1; k++) { const i = cles[k], [x, y] = l[i]; if (y > l[cles[k - 1]][1] || y > l[cles[k + 1]][1]) continue; const h = B - y;
      /* la calotte : elle suit la crête, et descend en langues douces de longueurs inégales */
      if (neige) { const n = Math.min(h * .42, H * calotte); let g0 = i, g1 = i; while (g0 > 0 && l[g0 - 1][1] < y + n * .8) g0--; while (g1 < l.length - 1 && l[g1 + 1][1] < y + n * .8) g1++; const [ax, ay] = l[g0], [bx, by] = l[g1];
        c.beginPath(); c.moveTo(ax, ay - 2); for (let m = g0; m <= g1; m++) c.lineTo(l[m][0], l[m][1] - 2); /* le bas de la neige : une ligne irrégulière, sans motif qui se répète */ const bord = [[bx / W, by / H]]; for (let t = 1; t < 5; t++) { const q = (t + (r() - .5) * .8) / 5; bord.push([(bx + (ax - bx) * q) / W, (by + (ay - by) * q + n * (t & 1 ? .5 + .7 * r() : .15 + .35 * r())) / H]); } bord.push([ax / W, ay / H]); for (const [ex, ey] of crete(bord, .55, graine + i, 4)) c.lineTo(ex, ey); c.closePath(); c.fillStyle = degr(c, y, y + n * 1.4, neige[0], neige[1]); c.fill(); } }
    for (let k = 1; k < cles.length - 1; k++) { const i = cles[k], [x, y] = l[i]; if (y > l[cles[k - 1]][1] || y > l[cles[k + 1]][1]) continue; const j = cles[k + cote], h = B - y;
      c.beginPath(); c.moveTo(x, y); for (let n = i; n !== j; n += cote) c.lineTo(l[n + cote][0], l[n + cote][1]); const fx = x + cote * h * .12, fond = crete([[fx / W, B / H], [(x + cote * h * .1) / W, (y + h * .55) / H], [x / W, y / H]], .5, graine + k); c.lineTo(l[j][0] * .5 + fx * .5, B); for (const [ex, ey] of fond) c.lineTo(ex, ey); c.closePath(); c.fillStyle = ombre; c.fill();
      for (const [u0, v0, u1, v1] of [[-.05, .2, -.24, .56], [.12, .4, .3, .7]]) { const ra = crete([[(x + cote * h * u0) / W, (y + h * v0) / H], [(x + cote * h * u1) / W, (y + h * v1) / H]], .5, graine + k + 3); c.beginPath(); ra.forEach(([ex, ey], n) => n ? c.lineTo(ex, ey) : c.moveTo(ex, ey)); for (let n = ra.length - 1; n >= 0; n--) c.lineTo(ra[n][0] + h * .035 * (n / ra.length), ra[n][1]); c.closePath(); c.globalAlpha = .5; c.fillStyle = ombre; c.fill(); c.globalAlpha = 1; } }
    c.restore(); if (brume) { f(); c.fillStyle = lin(c, 0, B - H * .17, 0, B, [[0, rgba(brume, 0)], [.55, rgba(brume, bm * .75)], [1, rgba(brume, bm)]]); c.fill(); } };
  /* des collines douces, d'un bord à l'autre, la brume au pied */
  const collines = (c, pts, cl, brume, bas) => { const Q = pts.map(([x, y]) => [W * x, H * y]), f = () => { c.beginPath(); c.moveTo(Q[0][0], H + 9); c.lineTo(...Q[0]); for (let i = 1; i < Q.length; i++) { const [ax, ay] = Q[i - 1], [bx, by] = Q[i], m = (ax + bx) / 2; c.bezierCurveTo(m, ay, m, by, bx, by); } c.lineTo(Q[Q.length - 1][0], H + 9); c.closePath(); };
    const top = Math.min(...Q.map(q => q[1])); f(); c.fillStyle = degr(c, top, H * bas, cl[0], cl[1]); c.fill(); if (brume) { f(); c.fillStyle = lin(c, 0, H * bas - H * .07, 0, H * bas, [[0, rgba(brume, 0)], [1, rgba(brume, .75)]]); c.fill(); } };
  /* l'eau est un miroir : le ciel et ce qu'il porte (soleil, lune, nuages, montagnes) y reviennent à l'envers, brisés par les rides. Chaque ciel fait donc son propre reflet.
     hz : la ligne d'eau ; o : étirement, ampleur et finesse des rides, teinte de l'eau, éclats là où tombe la lumière */
  const miroir = (hzf, o) => { let vu = null; return { vivant: t => { const hz = Math.round(H * hzf), pas = Math.max(1, Math.round(u * (o.fin ? .8 : 1.6))), fond = H - hz;
    /* le ciel est copié une seule fois par image, puis découpé : bien plus léger sur un téléphone */
    if (!vu || vu[0].width !== W || vu[0].height !== hz) vu = toileN(W, hz); vu[1].drawImage(toile, 0, 0, W, hz, 0, 0, W, hz);
    if (o.efface) { const [ex, ey, er] = o.efface, x = W * ex, y = H * ey, R2 = W * er * 2.6, sx = x + R2 < W - 2 ? x + R2 : Math.max(0, x - R2), [e, c2] = toileN(Math.ceil(R2 * 2), Math.ceil(R2 * 2)); /* le ciel voisin, ligne par ligne : aucune tache d'une autre teinte */
      c2.drawImage(vu[0], sx, y - R2, 1, R2 * 2, 0, 0, R2 * 2, R2 * 2); const d = c2.createRadialGradient(R2, R2, 0, R2, R2, R2); d.addColorStop(0, '#000'); d.addColorStop(.55, '#000'); d.addColorStop(1, 'rgba(0,0,0,0)'); c2.globalCompositeOperation = 'destination-in'; c2.fillStyle = d; c2.fillRect(0, 0, R2 * 2, R2 * 2); vu[1].drawImage(e, x - R2, y - R2); }
    for (let y = hz; y < H; y += pas) { const d = (y - hz) / fond, q = 1 / (.12 + d), src = Math.max(0, hz - (y - hz) * o.etire - pas), a = o.amp ? Math.max(1.5, o.amp) : 0, vv = o.v * 1.7, dx = (Math.sin(q * o.f1 * .55 + t * vv) * .62 + Math.sin(q * o.f2 * .55 - t * vv * 1.7 + 2) * .26 + Math.sin(y / (5.5 * u) - t * 2.4 + Math.sin(y / (31 * u)) * 3) * .3 * d) * a * u * (.12 + d) * 3.1, dy = a ? Math.sin(q * o.f1 * .3 - t * vv * .8) * a * u * d * 2.2 : 0;
      g.drawImage(vu[0], 0, Math.max(0, Math.min(hz - pas, src + dy)), W, pas, dx - a * 5 * u, y, W + a * 10 * u, pas);
    }
    /* des paillettes : de petits traits de lumière qui s'allument, dérivent et s'éteignent sur toute l'eau */
    if (o.amp) { const r = de(167); g.globalCompositeOperation = 'screen'; g.fillStyle = o.ride; for (let i = 0; i < 110; i++) { const d = r() ** 1.5, x0 = r(), ph = r() * TAU, v = .5 + 1.3 * r(), vif = Math.max(0, Math.sin(t * v + ph)) ** 4; if (vif < .04) continue; g.globalAlpha = vif * (.75 - .3 * d); lame(g, ((x0 * W + t * (4 + 16 * d) * u) % (W + 40 * u)) - 20 * u, hz + 4 * u + d * fond, (2 + 13 * d) * u * (.5 + .5 * vif), (.5 + .9 * d) * u); } g.globalAlpha = 1; g.globalCompositeOperation = 'source-over'; }
    /* des rides : de courts traits de lumière, tous différents, jamais une ligne d'un bord à l'autre */
    if (o.rides !== false) { const r = de(83); for (let i = 0; i < 150; i++) { const d = r() ** 1.4, x = r() * W, ph = r() * TAU, vif = Math.sin(t * o.v * (.6 + r()) + ph); if (vif < .2) continue; g.fillStyle = rgba(o.ride, (vif - .2) * o.force * (.25 + d * .5)); g.beginPath(); g.ellipse(x + Math.sin(t * o.v * .5 + ph) * 8 * u, hz + 4 * u + d * fond * .8, (3 + 16 * d * r()) * u, (.4 + d) * u, 0, 0, TAU); g.fill(); } }
    g.fillStyle = lin(g, 0, hz, 0, H, [[0, rgba(o.teinte[0], 0)], [.25, rgba(o.teinte[0], .2)], [.6, rgba(o.teinte[0], .5)], [1, rgba(o.teinte[1], .85)]]); g.fillRect(0, hz, W, fond);
    if (o.rides !== false) { g.fillStyle = rgba(o.ride, .16); g.fillRect(0, hz, W, u); }
    if (o.chemin) { const [sx, rs, teinte = '#ffe9b8', lueur = '#fff0cc', force = 1] = o.chemin, X = W * sx, R0 = W * rs, r = de(131);
      g.globalCompositeOperation = 'screen';
      /* une colonne de lumière continue et douce, puis des rides fines : des rangs serrés au loin, espacés près de nous */
      g.save(); g.beginPath(); g.rect(0, hz, W, fond); g.clip(); g.translate(X, hz); g.scale(R0 * 2.6 / (fond * .9), 1); halo(g, 0, 0, fond * .9, lueur, .42 * force, 'screen'); g.restore(); g.globalCompositeOperation = 'screen';
      for (let y = hz + 2 * u, n = 0; y < H; n++) { const d = (y - hz) / fond, large = R0 * (.9 + 3.2 * d);
        for (let k = 0; k < 3; k++) { const ph = r() * TAU, v = .4 + r() * .9, a = (r() - .5) * 2, x = X + a * large * .8 + Math.sin(t * v * .7 + ph) * (3 + 9 * d) * u, vif = .5 + .5 * Math.sin(t * v + ph);
          g.fillStyle = rgba(teinte, .6 * force * (.35 + .65 * vif) * (1 - d * .7) * (1 - Math.abs(a) * .7)); const yy = y + (r() - .5) * 3 * u, ll = large * (.18 + .42 * r()) * (.7 + .3 * vif), ee = (.45 + .75 * d) * u; lame(g, x, yy, ll, ee); g.fillStyle = rgba(lueur, .09 * force * vif * (1 - d * .6)); lame(g, x, yy, ll * 1.3, ee * 4.5); }
        y += (2.6 + 9 * d) * u; }
      g.globalCompositeOperation = 'source-over';
      /* la ligne d'horizon, doucement lumineuse sous le soleil */
      g.save(); g.translate(X, hz); g.scale(1, .045); halo(g, 0, 0, W * .6, lueur, .55 * force); g.restore(); }
    /* des éclats : de petits points de lumière qui naissent et s'éteignent */
    if (o.eclats) { const [sx, col, n] = o.eclats, r = de(61); for (let i = 0; i < n; i++) { const d = r() ** 1.5, a = r() + r() - 1, ph = r() * TAU, v = .6 + r() * 1.6, vif = Math.max(0, Math.sin(t * v + ph)) ** 6; if (vif < .03) continue; const x = W * sx + a * W * (.04 + .2 * d), y = hz + 3 * u + d * fond * .85, s = (.7 + 1.6 * d) * u * vif; halo(g, x, y, s * 6, col, .28 * vif, 'lighter'); g.fillStyle = rgba(col, .9 * vif); g.beginPath(); g.ellipse(x, y, s * 2.6, s * .55, 0, 0, TAU); g.ellipse(x, y, s * .55, s * 1.5, 0, 0, TAU); g.fill(); } } } }; };
  /* une dune dessinée à la main, avec du volume : arête vive qui brille, flanc à l'ombre qui reprend la lumière en bas, rides de sable près de nous.
     Tout est en parts de l'écran : sommet S, pieds G et D, leurs courbes, puis l'arête en S (deux points d'appui et l'arrivée). cote = 1 : ombre à droite */
  const duneV = (c, { S, G, cg, D, cd, A, cote = 1, clair, ombre, rides = 0, graine = 1, brume, bas }) => { const p = ([x, y]) => [W * x, H * y], [sx, sy] = p(S), [gx, gy] = p(G), [dx, dy] = p(D), a = A.map(p), B = H * bas;
    const forme = () => { c.beginPath(); c.moveTo(gx, H + 9); c.lineTo(gx, gy); c.quadraticCurveTo(...p(cg), sx, sy); c.quadraticCurveTo(...p(cd), dx, dy); c.lineTo(dx, H + 9); c.closePath(); };
    const arete = () => { c.moveTo(sx, sy); c.bezierCurveTo(...a[0], ...a[1], ...a[2]); };
    const face = n => { c.beginPath(); arete(); c.lineTo(a[2][0], H + 9); c.lineTo(n > 0 ? W + 99 : -99, H + 9); c.lineTo(n > 0 ? W + 99 : -99, sy - 9); c.lineTo(sx, sy - 9); c.closePath(); };
    forme(); c.fillStyle = lin(c, sx, sy, sx - cote * W * .35, B, [[0, clair[0]], [1, clair[1]]]); c.fill();
    c.save(); forme(); c.clip();
    /* la face claire s'arrondit : plus chaude et plus sombre vers son pied */
    c.fillStyle = lin(c, 0, sy + (B - sy) * .25, 0, B + H * .03, [[0, rgba(ombre[1], 0)], [1, rgba(ombre[1], .5)]]); c.fillRect(0, sy, W, H - sy);
    /* la lumière court le long de l'arête, côté soleil */
    c.filter = `blur(${7 * u}px)`; c.strokeStyle = 'rgba(255,214,160,.6)'; c.lineWidth = 16 * u; c.beginPath(); arete(); c.stroke(); c.filter = 'none';
    face(cote); c.fillStyle = lin(c, sx, sy, sx + cote * W * .18, B, [[0, ombre[0]], [1, ombre[1]]]); c.fill(); c.clip();
    /* au pied du flanc à l'ombre, le sable d'en face renvoie un peu de lumière */
    halo(c, sx + cote * W * .3, B + H * .02, W * .45, clair[0], .35);
    c.restore();
    c.save(); c.filter = `blur(${.8 * u}px)`; c.strokeStyle = 'rgba(255,232,196,.75)'; c.lineWidth = 1.5 * u; c.beginPath(); c.moveTo(gx, gy); c.quadraticCurveTo(...p(cg), sx, sy); if (cote < 0) c.quadraticCurveTo(...p(cd), dx, dy); c.stroke(); c.restore();
    if (brume) { forme(); c.fillStyle = lin(c, 0, B - H * .09, 0, B + H * .015, [[0, rgba(brume, 0)], [1, rgba(brume, .8)]]); c.fill(); } };
  /* une ligne de roche : on casse le segment en deux, encore et encore, avec de moins en moins d'écart. Jamais deux fois la même */
  const casse = (a, b, r, ampl, n = 5) => { let l = [a, b], k = ampl * Math.hypot(b[0] - a[0], b[1] - a[1]); for (let o = 0; o < n; o++) { const m = [l[0]]; for (let i = 1; i < l.length; i++) { const [ax, ay] = l[i - 1], [bx, by] = l[i], d = Math.hypot(bx - ax, by - ay) || 1, e = (r() - .5) * k; m.push([(ax + bx) / 2 - (by - ay) / d * e, (ay + by) / 2 + (bx - ax) / d * e], l[i]); } l = m; k *= .52; } return l; };
  const suivre = (c, l) => { for (const [x, y] of l) c.lineTo(x, y); };
  /* une montagne : une crête irrégulière, à chaque sommet un éperon qui descend (à sa droite, l'ombre), la neige qui coule dans les creux, la brume au pied.
     pts : [x, y, 1 ou 2 pour un sommet] en parts de l'écran */
  const mont = (c, { pts, pied, clair, ombre, brume, neige, cote = 1 }) => { const Q = pts.map(([x, y, s]) => [W * x, H * y, s]), B = H * pied, top = Math.min(...Q.map(q => q[1])), r = de(1 + Math.abs(Math.round(pts.reduce((m, [x, y]) => m * 31 + x * 977 + y * 613, 7))) % 2147483000);
    for (let i = 0; i < 6; i++) r();
    const crete = [Q[0].slice(0, 2)], ou = [0];
    for (let i = 1; i < Q.length; i++) { const [ax, ay] = Q[i - 1], [bx, by] = Q[i], l = casse([ax, ay], [bx, by], r, .08), creux = Math.abs(by - ay) * .2; l.forEach((q, k) => { if (k) crete.push([q[0], q[1] + Math.sin(Math.PI * k / (l.length - 1)) * creux]); }); ou.push(crete.length - 1); }
    const forme = () => { c.beginPath(); c.moveTo(crete[0][0], H); suivre(c, crete); c.lineTo(crete[crete.length - 1][0], H); c.closePath(); };
    forme(); c.fillStyle = lin(c, 0, top, 0, B, [[0, clair[0]], [1, clair[1]]]); c.fill(); c.save(); forme(); c.clip();
    const d = cote, faces = [];
    for (let i = 1; i < Q.length - 1; i++) { const [x, y, s] = Q[i]; if (!s) continue; const h = B - y, j = i + d, col = Q[j] || Q[i];
      const eperon = casse([x, y], [x + d * h * (.06 + .14 * r()), B + 40], r, .09, 6);
      const ravin = casse([col[0], col[1]], [col[0] + d * h * (.05 + .25 * r()), B + 40], r, .14, 5);
      const face = () => { c.beginPath(); c.moveTo(x, y); const a0 = ou[Math.min(i, j)], a1 = ou[Math.max(i, j)]; suivre(c, d > 0 ? crete.slice(a0, a1 + 1) : crete.slice(a0, a1 + 1).reverse()); suivre(c, ravin); suivre(c, [...eperon].reverse()); c.closePath(); };
      face(); c.fillStyle = lin(c, 0, y, 0, B, [[0, ombre[0]], [1, ombre[1]]]); c.fill(); faces.push(face);
      /* deux ravines fines sur le versant clair : longueurs et places au hasard */
      for (let n = 0; n < 2; n++) { const q0 = .16 + .22 * n + .14 * r(), x0 = x - d * h * q0 * (.18 + .3 * r()), y0 = y + h * q0, x1 = x0 - d * h * (.08 + .2 * r()), y1 = y0 + h * (.22 + .3 * r());
        const bordA = casse([x0, y0], [x1, y1], r, .2, 4), bordB = casse([x1, y1], [x0 + d * h * (.02 + .05 * r()), y0 + h * (.1 + .08 * r())], r, .2, 4); c.beginPath(); c.moveTo(x0, y0); suivre(c, bordA); suivre(c, bordB); c.closePath(); c.globalAlpha = .42; c.fillStyle = ombre[0]; c.fill(); c.globalAlpha = 1; } }
    /* la neige : elle coiffe le haut sommet et coule en langues arrondies, chacune à sa longueur */
    const sommet = Q.findIndex((q, i) => q[2] > 1 && i > 0 && i < Q.length - 1);
    if (neige && sommet > 0) { const [x, y] = Q[sommet], n = (B - y) * .25; let g0 = ou[sommet], g1 = ou[sommet]; while (g0 > 0 && crete[g0 - 1][1] < y + n) g0--; while (g1 < crete.length - 1 && crete[g1 + 1][1] < y + n) g1++;
      const [ax, ay] = crete[g0], [bx, by] = crete[g1], N = 6, pts2 = [[bx, by]];
      for (let k = 1; k < N; k++) { const q = (k + (r() - .5) * .5) / N, px = bx + (ax - bx) * q, bas = k & 1; pts2.push([px + (px - x) * (bas ? .12 : -.04), by + (ay - by) * q + n * (bas ? .12 + .34 * r() : -.2 + .16 * r())]); }
      pts2.push([ax, ay]); const lisiere = []; for (let k = 1; k < pts2.length; k++) lisiere.push(...casse(pts2[k - 1], pts2[k], r, .11, 3));
      const calotte = () => { c.beginPath(); c.moveTo(ax, ay - 14); for (let m = g0; m <= g1; m++) c.lineTo(crete[m][0], crete[m][1] - 6); c.lineTo(bx, by - 14); suivre(c, lisiere); c.closePath(); };
      calotte(); c.fillStyle = neige[0]; c.fill(); for (const face of faces) { c.save(); face(); c.clip(); calotte(); c.fillStyle = neige[1]; c.fill(); c.restore(); } }
    c.restore();
    c.save(); c.filter = `blur(${1.2 * u}px)`; c.strokeStyle = 'rgba(255,230,205,.45)'; c.lineWidth = 1.5 * u; c.lineJoin = 'round'; c.beginPath(); suivre(c, crete); c.stroke(); c.restore();
    if (brume) { forme(); c.fillStyle = lin(c, 0, B - (B - top) * .5, 0, B, [[0, rgba(brume, 0)], [1, rgba(brume, .94)]]); c.fill(); } };
  /* une rivière au fond de la vallée : des points [x, y, demi-largeur], et la lumière qui descend le courant */
  const lit = pts => { const L = [], R = []; for (let i = 0; i < pts.length - 1; i++) for (let k = 0; k < 16; k++) { const q = k / 16, p0 = pts[Math.max(0, i - 1)], p1 = pts[i], p2 = pts[i + 1], p3 = pts[Math.min(pts.length - 1, i + 2)], v = j => .5 * (2 * p1[j] + (p2[j] - p0[j]) * q + (2 * p0[j] - 5 * p1[j] + 4 * p2[j] - p3[j]) * q * q + (3 * p1[j] - p0[j] - 3 * p2[j] + p3[j]) * q * q * q); L.push([W * (v(0) - v(2)), H * v(1)]); R.push([W * (v(0) + v(2)), H * v(1)]); } return [L, R]; };
  const riviere = (c, pts, cl) => { const [L, R] = lit(pts); c.beginPath(); c.moveTo(...L[0]); suivre(c, L); suivre(c, R.reverse()); c.closePath(); c.fillStyle = degr(c, H * pts[0][1], H, cl[0], cl[1]); c.fill(); };
  /* un trait de lumière effilé aux deux bouts */
  const lame = (c, x, y, l, e) => { c.beginPath(); c.moveTo(x - l, y); c.quadraticCurveTo(x, y - e * 2, x + l, y); c.quadraticCurveTo(x, y + e * 2, x - l, y); c.fill(); };
  const courant = (pts, col) => { let cache = null; return t => { if (!cache || cache.W !== W || cache.H !== H) cache = { W, H, l: lit(pts) }; const [L, R] = cache.l, r = de(47), n = L.length; for (let i = 0; i < 90; i++) { const q = (r() + t * (.012 + .02 * r())) % 1, k = Math.floor(q * (n - 1)), a = .2 + .6 * r(), [x0, y] = L[k], x1 = R[k][0], w = x1 - x0; g.fillStyle = rgba(col, .55 * Math.sin(Math.PI * q) * (.5 + .5 * Math.sin(t * 1.4 + i))); lame(g, x0 + w * a, y, w * (.08 + .1 * r()), (.5 + q) * u); } }; };
  /* tour 4 : des lieux qui émerveillent. Les crêtes traversent l'écran, rien ne se rejoint au milieu, pas de sapins */
  /* un versant : une longue pente qui descend d'un bord vers le ruisseau, un liseré de lumière sur la crête */
  const versant = (c, a, b, d, cl) => { const p = ([x, y]) => [W * x, H * y], haut = () => { c.moveTo(...p(a)); c.bezierCurveTo(...p(b[0]), ...p(b[1]), ...p(b[2])); }; c.beginPath(); haut(); c.quadraticCurveTo(...p(d[0]), ...p(d[1])); c.closePath(); c.fillStyle = degr(c, H * a[1], H * d[1][1], cl[0], cl[1]); c.fill(); c.strokeStyle = 'rgba(214,206,232,.42)'; c.lineWidth = 2 * u; c.beginPath(); haut(); c.stroke(); };
  /* les deux ou trois traits très fins d'une eau calme */
  /* le reflet en petits traits (son image du 31 déc., envoyée deux fois) : très fins, courts, inégaux, à peine plus clairs que l'eau,
     serrés sous l'astre et de plus en plus rares vers les bords. Jamais de contour ni de rang régulier */
  const fils = (hz, col, sx, { n = 190, large = 1, bas = .85, force = 1 } = {}) => t => { const r = de(89); for (let i = 0; i < 4; i++) r(); g.fillStyle = col;
    for (let i = 0; i < n; i++) { const d = r() ** 1.25, a = (r() + r() + r() - 1.5) / 1.5, loin = i % 9 === 0, ph = r() * TAU, v = .35 + .8 * r();
      const x = (loin ? r() : sx + a * (.1 + .26 * d) * large) * W + Math.sin(t * v * .6 + ph) * (2 + 7 * d) * u, y = H * (hz + .006 + d * (1 - hz) * bas * .8) + (r() - .5) * 4 * u;
      g.globalAlpha = Math.max(0, force * (.34 + .34 * Math.sin(t * v + ph)) * (1 - d * .45) * (loin ? .55 : 1 - Math.abs(a) * .55));
      lame(g, x, y, (2.5 + 15 * r() ** 2 + 5 * d) * u * (loin ? .8 : 1), (.45 + .45 * d) * u); }
    g.globalAlpha = 1; };
  /* une arête rocheuse : de grandes pentes et de petites dents, jamais de bosse */
  const rocher = (pts, ampl, graine) => { const r = de(graine * 53 + 11); for (let i = 0; i < 6; i++) r(); const l = [[W * pts[0][0], H * pts[0][1]]]; for (let i = 1; i < pts.length; i++) { const a = l[l.length - 1], b = [W * pts[i][0], H * pts[i][1]], d = Math.abs(b[1] - a[1]); casse(a, b, r, ampl, 6).forEach(([x, y], k, m) => { if (k) l.push([x, y + Math.sin(Math.PI * k / (m.length - 1)) * d * .14]); }); } return l; };
  /* un plan de montagnes : une seule couleur, une crête nette sans petites bosses, au plus une limite d'ombre qui descend du sommet, la brume au pied */
  const plan = (c, pts, graine, cl, brume, ombre, { pied = .62, roc = .03, bm = .85, lum = 'rgba(255,232,206,.5)' } = {}) => { const l = rocher(pts, roc, graine), B = H * pied, f = tracer(c, l, H), top = Math.min(...l.map(q => q[1])); f(); c.fillStyle = degr(c, top, B, cl[0], cl[1]); c.fill();
    if (ombre) { const [x, y] = l.reduce((a, q) => q[1] < a[1] ? q : a), h = B - y, r = de(graine * 7 + 5); r(); r(); r(); const k = .05 + .09 * r(), j = .03 + .07 * r();
      c.save(); f(); c.clip(); c.beginPath(); c.moveTo(x, y - 3); c.bezierCurveTo(x + h * k, y + h * .3, x - h * j, y + h * .52, x + h * .04, y + h * .72); c.bezierCurveTo(x + h * k, y + h * .86, x - h * .04, B, x - h * .1, B + 40); c.lineTo(W * 2, B + 40); c.lineTo(W * 2, y - 3); c.closePath(); c.fillStyle = degr(c, y, B, ombre[0], ombre[1]); c.fill(); c.restore(); }
    c.save(); f(); c.clip(); c.filter = `blur(${2 * u}px)`; c.beginPath(); suivre(c, l); c.strokeStyle = lum; c.lineWidth = 3.4 * u; c.stroke(); c.restore();
    f(); c.fillStyle = degr(c, B - H * .11, B, rgba(brume, 0), rgba(brume, bm)); c.fill(); };
  /* un astre : petit, un grand halo doux */
  const disque = (c, x, y, r, col) => { const d = c.createRadialGradient(x, y, 0, x, y, r * 1.22); d.addColorStop(0, col); d.addColorStop(.7, col); d.addColorStop(.84, rgba(col, .82)); d.addColorStop(1, rgba(col, 0)); c.fillStyle = d; c.beginPath(); c.arc(x, y, r * 1.22, 0, TAU); c.fill(); };
  /* la lune : un rond net, petit, avec une lueur très légère. C'est ce qui la distingue du soleil */
  const luneR = (c, x, y, col, h) => { const r = S() * .045; halo(c, x, y, r * 7, h, .46); halo(c, x, y, r * 2.3, col, .5); c.fillStyle = col; c.beginPath(); c.arc(x, y, r, 0, TAU); c.fill(); };
  /* le soleil net : un rond franc, entouré de lumière */
  const solNet = (c, x, y, r, h, a, col) => { halo(c, x, y, r * 6.5, h, a); c.fillStyle = col; c.beginPath(); c.arc(x, y, r, 0, TAU); c.fill(); halo(c, x, y, r * 2.2, '#ffffff', .25); };
  const astre = (c, x, y, r, halo1, a = .7, col = '#fff3d0') => { halo(c, x, y, r * 8, halo1, a); halo(c, x, y, r * 3, col, .55); disque(c, x, y, r, col); };
  /* les nuages : de simples traits effilés */
  const traits = (c, col, liste) => { for (const [x, y, l, a, e = 2] of liste) { c.fillStyle = rgba(col, a); lame(c, W * x, H * y, W * l / 2, e * u); } };

  /* la brume qui glisse entre les plans */
  const brumes = (y0, ecart, col, a, n = 6) => t => { for (let i = 0; i < n; i++) { const r = de(311 + i), y = y0 + ecart * r(), q = (r() + t * (.006 + .012 * r())) % 1.6 - .3; g.save(); g.translate(W * q, H * y); g.scale(1, .09 + .05 * r()); halo(g, 0, 0, W * (.35 + .3 * r()), col, a * (.6 + .4 * r())); g.restore(); } };

  /* ================== un même lieu à cinq moments ==================
     Chaque lieu est dessiné une fois ; seules les couleurs, l'astre et les étoiles changent avec le moment.
     Le moment d'origine de chaque lieu garde ses couleurs approuvées. */
  const melange = (a, b, t) => '#' + [1, 3, 5].map(i => Math.round(mix(parseInt(a.slice(i, i + 2), 16), parseInt(b.slice(i, i + 2), 16), t)).toString(16).padStart(2, '0')).join('');
  const S = () => Math.min(W, H * .62);
  const MOMENTS = {
    matin: { ciel: ['#2d4a86', '#5c74ae', '#a99ac0', '#e8aaa4', '#ffd4a2'], astre: { x: .4, dy: .05, r: .058, col: '#fff3d0', halo: '#ffe0a8', a: .7 }, clair: ['#f6c2b0', '#e8907c'], ombre: ['#b890b8', '#3c2c60'], brume: '#ffd4c4', lum: 'rgba(255,226,208,.5)', trait: '#ffd4cc', nuage: ['#b889b4', '#ffdcc0'], mont: ['#e6afaa', '#1e1c3e'], eau: ['#6a5a90', '#1c2250'], reflet: '#ffe6c8', force: 1, sable: ['#d8a0a0', '#3c2a58'], etoiles: .24, grain: '#ffe0c8' },
    jour: { ciel: ['#2f6fb8', '#4c90d0', '#7cb4e0', '#b4dcee', '#e4f4f4'], astre: { x: .68, dy: .3, r: .058, col: '#fffdf0', halo: '#fff4c8', a: .75 }, clair: ['#eccaa4', '#f2bc80'], ombre: ['#c89c98', '#8c5448'], brume: '#d8ecf4', lum: 'rgba(255,248,228,.6)', trait: '#ffffff', nuage: ['#e8f2fa', '#ffffff'], mont: ['#a4c4e0', '#1c3c5c'], eau: ['#48a4c0', '#0c4878'], reflet: '#ffffff', force: 1.1, sable: ['#f0dcb8', '#b48c68'], etoiles: 0, grain: '#ffffff' },
    couchant: { ciel: ['#2a2a62', '#5c4684', '#b4628c', '#f28c84', '#ffd0a0'], astre: { x: .66, dy: .07, r: .058, col: '#fff0cc', halo: '#ffd0a0', a: .8, doux: true }, clair: ['#f89c7c', '#d8646c'], ombre: ['#bc7090', '#42245c'], brume: '#ff9c80', lum: 'rgba(255,222,196,.55)', trait: '#ffb4a8', nuage: ['#90608c', '#ffc0a8'], mont: ['#e09898', '#1e1438'], eau: ['#6c4880', '#201848'], reflet: '#fff0c8', force: 1.8, sable: ['#b47c80', '#34204c'], etoiles: .22, grain: '#ffe0bc' },
    nuit: { ciel: ['#081230', '#122456', '#1d3770', '#2c4c86', '#3e6294'], astre: { x: .82, dy: .29, r: .058, col: '#ffeaa6', halo: '#ffe08c', a: .85, lune: true }, clair: ['#8ca4c8', '#3c5488'], ombre: ['#546c9c', '#0c1434'], brume: '#9cb8d8', lum: 'rgba(255,232,170,.55)', trait: '#c8d4f0', nuage: ['#4c6ca8', '#ffeab0'], mont: ['#6c8cc0', '#060c22'], eau: ['#244074', '#08102c'], reflet: '#ffe79a', force: 1.9, sable: ['#6c7098', '#141834'], etoiles: .5, grain: '#cedeff' },
    aurore: { ciel: ['#040a20', '#0a1a3c', '#103054', '#1c5468', '#4c9490'], astre: { x: .8, dy: .4, r: .034, col: '#f4f8e8', halo: '#c8ffe8', a: .5, lune: true }, clair: ['#6cb4b0', '#24485c'], ombre: ['#2c5c74', '#060e20'], brume: '#70c4ac', lum: 'rgba(170,255,218,.5)', trait: '#a8e8d0', nuage: ['#2c6474', '#b4ffdc'], mont: ['#4c94a0', '#030a18'], eau: ['#14485c', '#040c20'], reflet: '#a8ffd8', force: 1.5, sable: ['#3c6870', '#08121f'], etoiles: .55, grain: '#c8ffe8', voiles: true } };
  /* la neige est un temps qu'il peut faire à toute heure : le matin a sa palette de rêve, les autres moments gardent leur ciel et le sol blanchit dans leur lumière */
  const AUBE_NEIGE = { ciel: ['#24346c', '#4a5c9c', '#8c92c8', '#dcb6d2', '#ffdcd0'], astre: { x: .7, dy: .2, r: .046, col: '#fff6ea', halo: '#ffd8c8', a: .8 }, clair: ['#ffffff', '#e2e6fa'], ombre: ['#aab4e0', '#5c68a4'], brume: '#e8dcee', lum: 'rgba(255,232,226,.75)', trait: '#ffffff', nuage: ['#b4c2dc', '#eef2fa'], mont: ['#aab8d8', '#3c4a74'], eau: ['#8088b8', '#2a3468'], reflet: '#ffeadc', force: .8, sable: ['#fbf6ff', '#a4acda'], etoiles: .28, grain: '#ffffff', meteo: 'neige' };
  const ciel5 = (c, P, hz) => { ciel(c, [...P.ciel.map((col, i) => [hz * [0, .36, .66, .86, 1][i], col]), [1, P.ciel[4]]]); };
  /* l'astre : soleil, ou une lune chaude qui brille et pose sa lumière sur le monde */
  const astreP = (c, P, hz, x = P.astre.x) => { const A = P.astre, X = W * x, Y = H * (hz - A.dy);
    if (A.sans) return; if (A.lune) return luneR(c, X, Y, A.col, A.halo);
    const d = A.doux ? .6 : 1; halo(c, X, Y, W * .9, A.halo, .4 * d); solNet(c, X, Y, S() * A.r, A.halo, A.a * d, A.col); };
  const cielP = (P, hz, x) => c => { ciel5(c, P, hz); astreP(c, P, hz, x); };
  /* des nuages en longs voiles effilés qui glissent. Ils prennent la couleur de l'air et s'allument du côté de l'astre :
     ils font partie de l'image, ce ne sont pas des objets posés dessus. Cinq compositions [x, hauteur sur l'horizon, longueur] */
  /* des traits effilés, nets, de longueurs variées, groupés en petits bancs qui glissent. Quatre ciels au choix : dégagé, quelques traits, nuageux, très nuageux */
  const BANCS = [[.22, .31], [.8, .2], [.56, .38], [.14, .17], [.86, .33], [.4, .24], [.68, .12], [.3, .44], [.74, .47], [.1, .39], [.52, .15], [.9, .09], [.34, .08], [.62, .29]];
  const fuseaux = (col, clair, L, graine, epais, sens) => { const h = 34 * u, [c, x] = toileN(L, h * 2), r = de(graine * 41 + 5); r(); r(); r();
    const n = 1 + Math.floor(r() * 2.4);
    for (let i = 0; i < n; i++) { const lg = i === 0 ? L * .9 : L * (.2 + .3 * r()), cx = lg / 2 + r() * (L - lg), cy = h + (i - (n - 1) / 2) * (15 + 5 * r()) * u, e = (i === 0 ? 2.3 : .9 + 1.2 * r()) * u * epais;
      x.fillStyle = lin(x, cx - lg / 2, 0, cx + lg / 2, 0, sens > 0 ? [[0, rgba(col, 0)], [.3, rgba(col, .65)], [.82, rgba(clair, .95)], [1, rgba(clair, 0)]] : [[0, rgba(clair, 0)], [.18, rgba(clair, .95)], [.7, rgba(col, .65)], [1, rgba(col, 0)]]); lame(x, cx, cy, lg / 2, e); }
    return c; };
  /* un nuage net, fait comme ceux d'au-dessus des nuages : des boules inégales réunies en une masse, éclairée par le haut, le bas qui se fond dans le ciel */
  const bancNuage = (clair, ombre, L, R0, graine) => { const h = R0 * 3.4, [c, x] = toileN(L, h), r = de(graine * 193 + 29); for (let i = 0; i < 7; i++) r(); const base = h * .78, boules = [];
    /* cinq silhouettes différentes : haut dôme, deux bosses, long et bas, rond et ramassé, trois têtes inégales */
    const PICS = [[[.46, .2, 1.05]], [[.3, .14, .9], [.68, .16, .72]], [[.25, .12, .42], [.52, .24, .55], [.8, .1, .34]], [[.5, .3, .9]], [[.22, .09, .5], [.47, .13, .98], [.76, .11, .64]]][graine % 5];
    for (let X = R0 * 1.1; X < L - R0 * 1.1;) { const t = X / L, env = Math.max(...PICS.map(([p, e, a]) => a * Math.exp(-(((t - p) / e) ** 2)))), bout = Math.sin(Math.PI * t) ** .5, rr = R0 * (.2 + env) * bout * (.68 + .55 * r()) + R0 * .08; boules.push([X, base - rr * (.25 + .5 * r() * Math.min(1, env)), rr]); X += rr * (.62 + .6 * r()); }
    const forme = () => { x.beginPath(); for (const [bx, by, br] of boules) { x.moveTo(bx + br * 1.2, by); x.ellipse(bx, by, br * 1.2, br * .82, 0, 0, TAU); } x.moveTo(L * .84, base); x.ellipse(L * .5, base, L * .34, R0 * .3, 0, 0, TAU); };
    const haut = Math.min(...boules.map(b => b[1] - b[2]));
    x.filter = `blur(${.5 * u}px)`; forme(); x.fillStyle = clair; x.fill(); x.filter = 'none';
    x.save(); forme(); x.clip(); x.filter = `blur(${R0 * .16}px)`; x.translate(R0 * .1, R0 * .34); forme(); x.fillStyle = lin(x, 0, haut, 0, base, [[0, melange(clair, ombre, .3)], [.55, melange(clair, ombre, .72)], [1, ombre]]); x.fill(); x.restore();
    x.globalCompositeOperation = 'destination-out'; x.fillStyle = lin(x, 0, base - R0 * .55, 0, base + R0 * .5, [[0, 'rgba(0,0,0,0)'], [1, 'rgba(0,0,0,1)']]); x.fillRect(0, base - R0 * .55, L, h); x.globalCompositeOperation = 'source-over';
    return c; };
  /* où les placer : [départ, hauteur au-dessus de l'horizon, longueur, grosseur, vitesse] ; petits et lents au loin, gros et plus rapides devant */
  const PARC = [[.07, .12, .3, 8, .5, 2], [.6, .165, .34, 10, .8, 4], [.2, .235, .5, 15, 1.3, 1], [.78, .33, .48, 20, 2, 3], [.3, .455, .82, 30, 3, 0]];
  const ciels = (P, hz, v, sx) => { let imgs = null, cle = '';
    const gris = mouille(P), col = gris ? melange(P.trait, '#7c87a0', .65) : melange(P.trait, P.ciel[2], .2), clair = gris ? melange(col, '#ffffff', .2) : melange(P.trait, '#ffffff', .5);
    return { vivant: t => { const k = W + '-' + H; if (cle !== k) { const d = (v * 3 + Math.max(0, Object.values(MOMENTS).findIndex(q => q.ciel === P.ciel))) % BANCS.length, n = [0, 3, 0, 0][nuees];
          imgs = Array.from({ length: n }, (_, i) => { const px = BANCS[(d + i) % BANCS.length][0], dy = [.135, .28, .43][i] + ((d * 7 + i * 3) % 5 - 2) * .012, q = ((i + d) * .618) % 1, L = Math.round(W * (.24 + .42 * q));
            return { c: fuseaux(col, clair, L, d * 7 + i, 1, px < sx ? 1 : -1), px: (px + Math.floor((d + i) / BANCS.length) * .31) % 1, dy, v: ((nuees === 1 ? 1.4 : .8) + q) * (1.5 + i * 1.9), a: .82 }; });
          if (nuees >= 2) { const nu = P.astre.lune, c0 = nu ? melange('#8ea4d4', P.ciel[3], .3) : melange(melange(P.nuage[1], '#ffffff', gris ? .1 : .35), P.astre.halo, .18), o0 = nu ? melange(P.ciel[2], P.ciel[0], .35) : melange(melange(P.ciel[2], P.nuage[0], .3), P.ombre[1], .12);
            imgs = PARC.map(([px, dy, large, gros, vit, type], i) => { const loin = Math.max(0, 1 - gros / 36), clairB = melange(gris ? melange(c0, '#9aa6bc', .5) : c0, P.ciel[3], loin * .45), ombreB = melange(gris ? melange(o0, '#56627c', .45) : o0, P.ciel[3], loin * .4);
              return { c: bancNuage(clairB, ombreB, Math.round(W * large), gros * u * 1.15, type + 5 * (d + i)), px: (px + d * .23) % 1, dy, v: vit * (1.5 + gros * .17), a: 1 }; }); }
          cle = k; }
        g.save(); if (nuees === 3) { g.fillStyle = lin(g, 0, 0, 0, H * hz, [[0, rgba(col, .34)], [.7, rgba(col, .16)], [1, rgba(col, 0)]]); g.fillRect(0, 0, W, H * hz); }
        for (const o of imgs) { const L = o.c.width, tour = W + L, X = (((o.px * W - L / 2 + t * o.v * u + L) % tour) + tour) % tour - L; g.globalAlpha = o.a * (P.astre.lune ? .48 : 1); g.drawImage(o.c, X, H * (hz - o.dy) - o.c.height / 2); } g.restore(); } }; };
  /* le jour, le soleil vu comme à travers un objectif : de longs rayons qui tournent à peine et quelques reflets ronds */
  const eclats = (x, y) => { let img = null;
    const peindre = () => { const R0 = S() * .62, [c, k] = toileN(R0 * 2, R0 * 2); k.translate(R0, R0);
      for (let i = 0; i < 14; i++) { const r = de(911 + i); r(); r(); r(); const a = i / 14 * TAU + r() * .2, L = R0 * (i % 2 ? .45 + .25 * r() : .75 + .25 * r()), e = .012 + .012 * r(); const d = k.createRadialGradient(0, 0, S() * .06, 0, 0, L); d.addColorStop(0, 'rgba(255,248,224,.55)'); d.addColorStop(1, 'rgba(255,248,224,0)'); k.fillStyle = d; k.beginPath(); k.moveTo(0, 0); k.lineTo(Math.cos(a - e) * L, Math.sin(a - e) * L); k.lineTo(Math.cos(a + e) * L, Math.sin(a + e) * L); k.fill(); }
      return c; };
    return { vivant: t => { if (!img || img.width !== Math.ceil(S() * 1.24)) img = peindre(); const X = W * x, Y = H * y; g.save(); g.globalCompositeOperation = 'screen';
      for (const [sens, a] of [[1, .55], [-1, .3]]) { g.save(); g.translate(X, Y); g.rotate(sens * t * .025 + (sens < 0 ? .22 : 0)); g.globalAlpha = a * (.85 + .15 * Math.sin(t * .9 + sens)); g.drawImage(img, -img.width / 2, -img.height / 2); g.restore(); }
      const bx = W * .5 - X, by = H * .58 - Y; for (const [d, r, col, a] of [[.34, .028, '#ffe2a8', .2], [.62, .062, '#a8e4ff', .1], [.86, .018, '#ffffff', .26], [1.22, .105, '#d8c8ff', .075], [1.5, .04, '#b8ffe0', .12]]) { const px = X + bx * d + Math.sin(t * .35 + d * 5) * 3 * u, py = Y + by * d, R2 = S() * r; g.fillStyle = rgba(col, a * (.85 + .15 * Math.sin(t * .7 + d * 9))); g.beginPath(); g.arc(px, py, R2, 0, TAU); g.fill(); g.strokeStyle = rgba(col, a * .9); g.lineWidth = 1.2 * u; g.stroke(); }
      g.restore(); } }; };
  /* le même soleil partout, y compris sur les images approuvées */
  const soleilP = (c, x, y, col, lum, d = 1) => { halo(c, x, y, W * .9, lum, .4 * d); solNet(c, x, y, S() * .058, lum, .75 * d, col); };
  /* la lumière de l'astre qui se répand sur ce qui est devant */
  const lueurP = (P, hz, x = P.astre.x) => P.astre.sans ? { vivant: () => {} } : ({ vivant: t => { g.save(); g.translate(W * x, H * (hz + .1)); g.scale(1, .7); halo(g, 0, 0, W * .75, P.astre.halo, (P.astre.lune ? .2 : .12) + .02 * Math.sin(t * .8)); g.restore(); } });
  /* les aurores : deux rideaux au bord bas clair, faits de fins rayons, qui ondulent. Calculés point par point par la puce graphique : aucun escalier */
  const GLSL = `precision highp float; uniform vec2 T; uniform float t, hz;
    float n(float x){ float i=floor(x), f=fract(x); f=f*f*(3.-2.*f); return mix(fract(sin(i*91.7)*43758.5), fract(sin((i+1.)*91.7)*43758.5), f); }
    vec4 rideau(float q, float y, float y0, float amp, float ph, float haut, float sens, float fort){
      float base=y0+amp*sin(q*4.6+ph+t*.22*sens)+amp*.45*sin(q*10.3+ph*2.-t*.35)+amp*.16*sin(q*23.+t*.6)-.06*sens*(q-.5);
      float d=(base-y)/haut; float bord=smoothstep(-.11,.05,d);
      float corps=bord*exp(-max(d,0.)*3.1);
      float rayons=.62+.38*n(q*34.+ph*9.+t*.55*sens+sin(q*7.+t*.3)*1.6); rayons*=.78+.22*n(q*90.-t*.9);
      float plis=.66+.34*sin(q*9.-t*(.7+.2*sens)+ph*3.);
      float a=corps*mix(1.,rayons,smoothstep(.02,.3,d))*plis*fort*smoothstep(-.02,.22,.5-abs(q-.5)+.06);
      vec3 c=mix(vec3(.72,1.,.86), vec3(.27,.96,.66), smoothstep(0.,.14,d)); c=mix(c, vec3(.24,.75,.82), smoothstep(.14,.5,d)); c=mix(c, vec3(.6,.4,1.), smoothstep(.45,.95,d));
      return vec4(c*a, a); }
    void main(){ float q=gl_FragCoord.x/T.x, y=(1.-gl_FragCoord.y/T.y)*hz;
      vec4 a=rideau(q,y,hz*.34,hz*.075,.2,hz*.27,1.,.95), b=rideau(q,y,hz*.57,hz*.055,2.9,hz*.22,-1.,.62);
      gl_FragColor=a+b*(1.-a.a); }`;
  let puce = null;
  const aurorePuce = () => { if (puce !== null) return puce; const c = document.createElement('canvas'), gl = c.getContext('webgl', { premultipliedAlpha: true }); if (!gl) return puce = false;
    const prg = gl.createProgram(); for (const [type, src] of [[gl.VERTEX_SHADER, 'attribute vec2 p; void main(){ gl_Position=vec4(p,0.,1.); }'], [gl.FRAGMENT_SHADER, GLSL]]) { const sh = gl.createShader(type); gl.shaderSource(sh, src); gl.compileShader(sh); gl.attachShader(prg, sh); }
    gl.linkProgram(prg); if (!gl.getProgramParameter(prg, gl.LINK_STATUS)) { console.error(gl.getProgramInfoLog(prg)); return puce = false; } gl.useProgram(prg);
    gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW); const p = gl.getAttribLocation(prg, 'p'); gl.enableVertexAttribArray(p); gl.vertexAttribPointer(p, 2, gl.FLOAT, false, 0, 0);
    return puce = { c, gl, T: gl.getUniformLocation(prg, 'T'), t: gl.getUniformLocation(prg, 't'), hz: gl.getUniformLocation(prg, 'hz') }; };
  const voiles = hz => ({ vivant: t => { const L = aurorePuce(); if (!L) return; const w = Math.round(W * .85), h = Math.round(H * hz * .85); if (L.c.width !== w || L.c.height !== h) { L.c.width = w; L.c.height = h; L.gl.viewport(0, 0, w, h); }
    L.gl.uniform2f(L.T, w, h); L.gl.uniform1f(L.t, t); L.gl.uniform1f(L.hz, hz); L.gl.drawArrays(L.gl.TRIANGLES, 0, 3);
    g.save(); g.globalCompositeOperation = 'screen'; g.drawImage(L.c, 0, 0, W, H * hz); g.restore(); } });
  /* la nuit : un ciel rempli d'étoiles, une voie lactée à peine visible, l'étoile du Nord, et parfois une étoile filante */
  const firmament = hz => { let img = null, vives = [], groupes = [];
    const peindre = () => { const [c, x] = toileN(W, H * hz), r = de(97); for (let i = 0; i < 6; i++) r();
      x.save(); x.translate(W * .42, H * hz * .3); x.rotate(-.62); for (let i = 0; i < 26; i++) { const q = (i / 26 - .5) * W * 1.9; halo(x, q, (r() - .5) * 46 * u, (50 + 60 * r()) * u, i % 3 ? '#8ca8ff' : '#c8a8ff', .075); }
      for (let i = 0; i < 520; i++) { x.fillStyle = `rgba(226,234,255,${.15 + .5 * r() * r()})`; x.fillRect((r() - .5) * W * 1.8, (r() + r() + r() - 1.5) * 52 * u, (.5 + r()) * u, (.5 + r()) * u); } x.restore();
      groupes = [0, 1, 2, 3].map(() => toileN(W, H * hz)); for (let i = 0; i < 520; i++) { const y = H * hz * .94 * r() ** 1.25, x = groupes[i % 4][1]; x.fillStyle = `rgba(240,244,255,${(.2 + .7 * r() * r()) * (1 - y / (H * hz) * .8)})`; x.beginPath(); x.arc(r() * W, y, (.35 + 1.1 * r() ** 3) * u, 0, TAU); x.fill(); }
      vives = Array.from({ length: 48 }, () => [r() * W, H * hz * .7 * r() ** 1.3, (.9 + 1.2 * r()) * u, r() * TAU, .6 + 1.6 * r()]); return c; };
    return { vivant: t => { if (!img || img.width !== Math.ceil(W)) img = peindre(); g.drawImage(img, 0, 0); groupes.forEach(([e], i) => { g.globalAlpha = .62 + .38 * Math.sin(t * (1.1 + i * .47) + i * 1.9); g.drawImage(e, 0, 0); }); g.globalAlpha = 1;
      for (const [x, y, s, p, v] of vives) { const k = .5 + .5 * Math.sin(t * v + p); halo(g, x, y, s * 5, '#cfe0ff', .3 * k); g.fillStyle = `rgba(255,252,244,${.45 + .55 * k})`; g.beginPath(); g.arc(x, y, s, 0, TAU); g.fill(); }
      eclat(W * .13, H * .235, 13 * u * (1 + .14 * Math.sin(t * 1.3)), .95);
      etoileNaturelle(t, 11, 0, H * hz * .62, .8); } }; };
  /* la neige qui tombe en trois profondeurs avec quelques gros flocons tout doux et des paillettes au sol, ou la pluie en traits nets */
  const meteo = kind => ({ vivant: t => { g.save(); if (kind === 'neige') { for (const [n, s, v, a] of [[170, 1, .022, .6], [90, 1.8, .04, .8], [34, 2.9, .066, .95]]) { const r = de(501 + n); r(); r(); r(); g.fillStyle = `rgba(255,255,255,${a})`; g.beginPath(); for (let i = 0; i < n; i++) { const x0 = r(), y0 = r(), ph = r() * TAU, y = ((y0 + t * v * (.8 + .4 * r())) % 1) * H, x = x0 * W + Math.sin(t * .8 + ph) * 9 * u * s / 2; g.moveTo(x + s * u, y); g.arc(x, y, s * u, 0, TAU); } g.fill(); }
        const r = de(557); r(); r(); r(); for (let i = 0; i < 9; i++) { const x0 = r(), y0 = r(), ph = r() * TAU, v = .03 + .03 * r(), y = ((y0 + t * v) % 1.1 - .05) * H; halo(g, x0 * W + Math.sin(t * .5 + ph) * 26 * u, y, (7 + 9 * r()) * u, '#ffffff', .5); }
        const q = de(577); q(); q(); q(); for (let i = 0; i < 46; i++) { const x = q() * W, y = H * (.63 + .33 * q()), ph = q() * TAU, k = Math.max(0, Math.sin(t * (.9 + 1.4 * q()) + ph)) ** 6; if (k > .02) eclat(x, y, (3 + 4 * q()) * u * k, .9 * k); } }
      else { g.fillStyle = 'rgba(24,40,68,.16)'; g.fillRect(0, 0, W, H); g.lineCap = 'round'; for (const [n, l, v, a, e] of [[170, 14, .75, .22, .9], [70, 26, 1.15, .42, 1.3]]) { const r = de(601 + n); r(); r(); r(); g.strokeStyle = `rgba(214,232,244,${a})`; g.lineWidth = e * u; g.beginPath(); for (let i = 0; i < n; i++) { const x0 = r(), y = ((r() + t * v * (.85 + .3 * r())) % 1) * (H + 40 * u) - 20 * u, x = ((x0 * 1.2 - y / H * .12) % 1.2) * W; g.moveTo(x, y); g.lineTo(x - l * u * .14, y + l * u); } g.stroke(); } } g.restore(); } });
  /* les ronds de la pluie sur l'eau */
  const ronds = hz => ({ vivant: t => { g.save(); g.lineWidth = 1.1 * u; for (let i = 0; i < 26; i++) { const r = de(701 + i); r(); r(); r(); const q = t * (.6 + .5 * r()) + r(), p = q % 1, s = de(801 + i * 31 + (Math.floor(q) % 97)); s(); s(); s(); const x = s() * W, d = s(), y = H * (hz + .012 + .2 * d), R = (3 + 16 * p) * u * (.5 + d); g.strokeStyle = `rgba(214,232,244,${.5 * (1 - p)})`; g.beginPath(); g.ellipse(x, y, R, R * .26, 0, 0, TAU); g.stroke(); } g.restore(); } });
  let saison = 'ete', temps = 'clair', nuees = 1;
  const mouille = P => temps.startsWith('pluie') && !P.meteo;
  /* le bord de l'eau : le sable mouillé garde un peu du ciel */
  const ecumeSable = P => t => { g.save(); g.globalCompositeOperation = 'screen'; g.translate(W * P.astre.x, H * .69); g.scale(1, .12); halo(g, 0, 0, W * .5, P.reflet, .22 + .05 * Math.sin(t * .6)); g.restore(); };
  /* feuilles et pétales : de simples formes douces, un peu floues, sans nervures */
  const FEUILLES = {};
  const image = (kind, v, flou) => { const k = kind + v + flou; if (FEUILLES[k]) return FEUILLES[k]; const [e, c] = toileN(128, 128); c.translate(64, 64); c.filter = `blur(${flou}px)`;
    const degra = (a, b) => lin(c, -20, -40, 20, 40, [[0, a], [1, b]]);
    if (kind === 'petale') { const [a, b] = [['#fff6f9', '#ff9fbe'], ['#ffeaf2', '#ff8db2'], ['#ffffff', '#ffc4d8']][v % 3]; c.fillStyle = degra(a, b); c.beginPath(); c.moveTo(0, 40); c.bezierCurveTo(-32, 22, -36, -22, -12, -38); c.quadraticCurveTo(0, -24, 12, -38); c.bezierCurveTo(36, -22, 32, 22, 0, 40); c.fill(); }
    else { const [a, b] = [['#ffc652', '#e65320'], ['#ff8844', '#b42428'], ['#ffdc6c', '#ea8c20'], ['#f0643a', '#8c1c34']][v % 4]; c.fillStyle = degra(a, b); c.beginPath();
      if (v % 2) { c.moveTo(0, -46); c.bezierCurveTo(34, -24, 30, 16, 0, 40); c.bezierCurveTo(-30, 16, -34, -24, 0, -46); }
      else { c.moveTo(0, -46); for (const [cx, cy, x, y] of [[6, -20, 20, -30], [14, -12, 44, -20], [30, -2, 40, 6], [22, 14, 26, 26], [8, 16, 0, 40], [-8, 16, -26, 26], [-22, 14, -40, 6], [-30, -2, -44, -20], [-14, -12, -20, -30], [-6, -20, 0, -46]]) c.quadraticCurveTo(cx, cy, x, y); }
      c.fill(); c.save(); c.clip(); c.fillStyle = 'rgba(70,10,20,.2)'; c.beginPath(); c.moveTo(0, -50); c.quadraticCurveTo(5, -4, 0, 44); c.lineTo(60, 44); c.lineTo(60, -50); c.fill(); c.fillStyle = lin(c, -30, -30, 10, 10, [[0, 'rgba(255,246,190,.42)'], [1, 'rgba(255,246,190,0)']]); c.fillRect(-60, -60, 120, 120); c.restore();
      c.strokeStyle = 'rgba(255,232,170,.6)'; c.lineCap = 'round'; c.lineWidth = 1.7; c.beginPath(); c.moveTo(0, 38); c.quadraticCurveTo(4, -2, 0, -38); c.stroke(); c.lineWidth = .9; for (const y of [20, 5, -11]) for (const s of [-1, 1]) { c.beginPath(); c.moveTo(1.6, y); c.quadraticCurveTo(s * 8, y - 5, s * (19 - Math.abs(y - 4) * .35), y - 15); c.stroke(); }
      c.strokeStyle = b; c.lineWidth = 3; c.beginPath(); c.moveTo(0, 38); c.quadraticCurveTo(-1, 50, 7, 57); c.stroke(); }
    return FEUILLES[k] = e; };
  /* elles tombent en se balançant ; une partie se pose sur le sable, l'herbe ou l'eau et y reste, les autres continuent : on regarde lesquelles se posent */
  const tombe = (kind, P, pose) => { const feuille = kind === 'automne', nom = feuille ? 'feuille' : 'petale', nu = P.astre.lune, eau = !!pose?.eau, zone = pose?.eau || pose?.sol, max = feuille ? 70 : 130;
    let avant = null, graine = 1409; const vol = [], tas = [], hasard = () => (graine = (graine * 16807) % 2147483647) / 2147483647;
    const neuve = (enHaut, i) => { const d = i < 2 ? .9 + .1 * hasard() : hasard() ** 1.3 * .85, pres = i < 2, posera = zone && !pres && hasard() < .6;
      return { d, i, pres, x: hasard() * 1.1 - .05, y: enHaut ? -.04 - hasard() * .12 : hasard() * 1.05 - .05, sol: posera ? zone[0] + (zone[1] - zone[0]) * Math.min(1, d * 1.1 + .1 * hasard()) : 1.1, ph: hasard() * TAU, w: .8 + .9 * hasard(), v: (.026 + .045 * d) * (feuille ? 1 : .72), vr: (hasard() - .5) * 1.2, fl: 1 + 1.4 * hasard(), k: Math.floor(hasard() * 12) }; };
    const taille = q => (feuille ? 11 + 25 * q.d : 7 + 15 * q.d) * u * (q.pres ? 1.7 : 1);
    const posee = q => ({ d: q.d, x: q.x, y: q.sol, a: q.ph * 3, k: q.k, s: taille(q) * 1.05, ne: 0 });
    return { vivant: t => { if (avant === null) { const n = feuille ? 30 : 60; for (let i = 0; i < n; i++) vol.push(neuve(false, i)); if (zone) for (let i = 0; i < max * .25; i++) { const q = neuve(false, 9); q.sol = zone[0] + (zone[1] - zone[0]) * q.d; tas.push({ ...posee(q), ne: -99 }); } avant = t; }
      const dt = Math.min(.1, Math.max(0, t - avant)); avant = t; g.save();
      for (const q of tas) { if (eau) { q.x += dt * .006 * (.5 + q.d); if (q.x > 1.05) q.x -= 1.1; } const x = q.x * W, y = q.y * H + (eau ? Math.sin(t * 1.1 + q.a) * 1.4 * u : 0), age = t - q.ne;
        if (eau && age < 3) { g.strokeStyle = `rgba(255,255,255,${.34 * (1 - age / 3)})`; g.lineWidth = 1.2 * u; g.beginPath(); g.ellipse(x, y, q.s * (.6 + age * .6), q.s * (.6 + age * .6) * .3, 0, 0, TAU); g.stroke(); }
        g.save(); g.translate(x, y); g.scale(1, .42); g.rotate(q.a); g.globalAlpha = (nu ? .6 : .92) * (q.fin ? Math.max(0, 1 - (t - q.fin) / 3) : 1); g.drawImage(image(nom, q.k, 4), -q.s / 2, -q.s / 2, q.s, q.s); g.restore(); }
      for (let j = 0; j < vol.length; j++) { const q = vol[j], souffle = Math.sin(t * .23 + q.ph) * .6 + Math.sin(t * .11 + q.ph * 2) * .4, bal = Math.sin(t * q.w + q.ph);
        q.y += dt * q.v * (1 + .55 * Math.sin(t * q.w * 2 + q.ph * 2)); q.x += dt * q.v * .22 + dt * souffle * .012;
        const s = taille(q), x = q.x * W + bal * (8 + 30 * q.d) * u * (feuille ? 1.2 : 1), y = q.y * H, pli = Math.cos(t * q.fl + q.ph);
        if (q.y >= q.sol) { if (q.sol < 1.05) { tas.push({ ...posee(q), x: x / W, ne: t }); if (tas.length > max) { const v = tas.find(o => !o.fin); if (v) v.fin = t; } } vol[j] = neuve(true, q.i); continue; }
        if (q.x > 1.1) q.x -= 1.2;
        g.save(); g.translate(x, y); g.rotate(bal * .8 + q.ph + t * q.vr * .4); g.scale(1, .3 + .7 * Math.abs(pli)); g.globalAlpha = (q.pres ? .7 : .6 + .4 * q.d) * (nu ? .7 : 1); g.drawImage(image(nom, q.k, q.pres ? 10 : q.d < .15 ? 6 : 3.5), -s / 2, -s / 2, s, s); g.restore(); }
      while (tas[0]?.fin && t - tas[0].fin > 3) tas.shift();
      g.restore(); } }; };
  /* l'hiver sur l'eau : pas de glaçons, une eau très claire et froide, comme une surface qui commence à prendre */
  const glacee = (P, hz) => ({ vivant: () => { const nu = P.astre.lune, pale = nu ? melange('#7c9cd0', P.ciel[2], .35) : melange('#dcf2ff', P.ciel[3], .2), bleu = nu ? melange('#3c5890', P.ciel[1], .35) : melange('#8cc4ee', P.ciel[2], .25), y = H * hz;
    g.save(); g.fillStyle = lin(g, 0, y, 0, H, [[0, rgba(pale, .25)], [.12, rgba(pale, .5)], [.55, rgba(bleu, .46)], [1, rgba(bleu, .34)]]); g.fillRect(0, y, W, H - y); g.restore(); } });
  /* la brume : une lumière vaporeuse qui monte du sol, des halos ronds qui glissent, des rayons à peine visibles et des grains de lumière */
  const brouillard = (P, hz) => { let img = null; const nu = P.astre.lune;
    const peindre = () => { const R0 = S() * .9, [c, k] = toileN(R0 * 2, R0 * 2), r = de(419); r(); r(); r(); k.translate(R0, R0); k.filter = `blur(${14 * u}px)`; for (let i = 0; i < 7; i++) { const a = .5 + i * .34 + r() * .12, e = .03 + .05 * r(), d = k.createRadialGradient(0, 0, 0, 0, 0, R0); d.addColorStop(0, rgba(P.astre.halo, .5)); d.addColorStop(1, rgba(P.astre.halo, 0)); k.fillStyle = d; k.beginPath(); k.moveTo(0, 0); k.lineTo(Math.cos(a - e) * R0, Math.sin(a - e) * R0); k.lineTo(Math.cos(a + e) * R0, Math.sin(a + e) * R0); k.fill(); } return c; };
    return { vivant: t => { const col = melange(P.brume, nu ? '#aebcf0' : '#fff4ea', nu ? .3 : .4), X0 = W * P.astre.x, Y0 = H * (hz - P.astre.dy);
      if (!img || img.width !== Math.ceil(S() * 1.8)) img = peindre();
      g.save(); g.fillStyle = lin(g, 0, H * (hz - .3), 0, H, [[0, rgba(col, 0)], [.3, rgba(col, .2)], [.52, rgba(col, nu ? .3 : .42)], [.75, rgba(col, .18)], [1, rgba(col, .05)]]); g.fillRect(0, H * (hz - .3), W, H);
      for (let i = 0; i < 9; i++) { const r = de(953 + i); r(); r(); r(); const R2 = W * (.28 + .3 * r()), X = (((r() + t * (.006 + .01 * r())) % 1.6) - .3) * W; g.save(); g.translate(X, H * (hz - .08 + .3 * r()) + Math.sin(t * .2 + i) * 6 * u); g.scale(1, .5 + .2 * r()); halo(g, 0, 0, R2, col, nu ? .16 : .26, 'source-over'); g.restore(); }
      g.globalCompositeOperation = 'screen';
      if (!P.astre.sans) { halo(g, X0, Y0, S() * .5, P.astre.halo, nu ? .16 : .24); g.save(); g.translate(X0, Y0); g.rotate(Math.sin(t * .06) * .12); g.globalAlpha = (nu ? .2 : .34) * (.85 + .15 * Math.sin(t * .5)); g.drawImage(img, -img.width / 2, -img.height / 2); g.restore(); }
      for (let i = 0; i < 46; i++) { const r = de(211 + i * 3); r(); r(); r(); const X = ((r() + Math.sin(t * .09 + i) * .02) % 1) * W, Y = H * (hz + .34 - ((r() * .55 + t * (.004 + .006 * r())) % .55)), a = .5 + .5 * Math.sin(t * (.6 + r()) + i * 2), R2 = (1 + 2.6 * r() * r()) * u; g.fillStyle = rgba(P.astre.halo, .2 * a); g.beginPath(); g.arc(X, Y, R2 * 3, 0, TAU); g.fill(); g.fillStyle = rgba('#fffaf0', .75 * a); g.beginPath(); g.arc(X, Y, R2, 0, TAU); g.fill(); }
      g.restore(); } }; };
  let voieOn = 0, eruption = 0;
  const voieLactee = hz => { let img = null, cle = ''; return { vivant: () => { const k = W + '-' + H; if (cle !== k) { cle = k; const [e, c] = toileN(), r = de(613); for (let i = 0; i < 6; i++) r(); const Y = H * hz, A = [W * .02, Y * 1.02], B2 = [W * .98, Y * .04], dx = B2[0] - A[0], dy = B2[1] - A[1], d = Math.hypot(dx, dy), nx = -dy / d, ny = dx / d;
    for (let i = 0; i < 46; i++) { const q = r(), ec = (r() - .5) * S() * .16; halo(c, A[0] + dx * q + nx * ec, A[1] + dy * q + ny * ec, S() * (.08 + .13 * r()), ['#8a7cd8', '#c89cd0', '#6ca8e0', '#ffe0c8'][i % 4], .12 + .08 * r()); }
    for (let i = 0; i < 2200; i++) { const q = r(), ec = (r() + r() + r() - 1.5) * S() * .2, X = A[0] + dx * q + nx * ec, Yp = A[1] + dy * q + ny * ec; if (Yp > Y - 3 * u) continue; const s = r() ** 5; c.fillStyle = rgba(['#ffffff', '#cfe0ff', '#ffe8d0'][i % 3], .3 + .65 * r()); c.fillRect(X, Yp, (.6 + 2 * s) * u, (.6 + 2 * s) * u); } img = e; }
    g.save(); g.globalCompositeOperation = 'screen'; g.drawImage(img, 0, 0); g.restore(); } }; };
  const ajoute = (P, hz, plans, v, sx = P.astre.x, sy = hz - P.astre.dy, pose, dessus) => { const tombent = !dessus && (saison === 'automne' || saison === 'printemps');
    return [...(P.astre.lune ? [firmament(hz)] : []), ...(voieOn && P.astre.lune ? [voieLactee(hz)] : []), ...(P.voiles ? [voiles(hz)] : []),
    ...(v !== undefined && nuees && !(nuees === 1 && (P.astre.lune || P.meteo)) ? [ciels(P, hz, v, sx)] : []), ...plans, ...(P.ciel === MOMENTS.jour.ciel && temps === 'clair' && nuees < 3 ? [eclats(sx, sy)] : []),
    ...(!dessus && (temps === 'brume' || temps === 'pluiebrume') ? [brouillard(P, hz)] : []), ...(tombent && pose?.arbres ? [tombe(saison, P, pose)] : []), ...(dessus ? [] : P.meteo ? [meteo(P.meteo)] : mouille(P) ? [meteo('pluie')] : [])]; };
  const grains = (P, y0, n = 240) => t => { const r = de(29); for (let i = 0; i < n; i++) { const d = r(), q = (r() + t * (.04 + .12 * d)) % 1.2 - .1; g.fillStyle = rgba(P.grain, (.1 + .3 * r()) * (.4 + .6 * d)); g.beginPath(); g.ellipse(W * q, H * (y0 + (1 - y0) * r()) + Math.sin(t * (1 + r()) + i) * 5 * u, (.7 + 2.8 * d * r()) * u, (.35 + .45 * d) * u, -.04, 0, TAU); g.fill(); } };
  /* couleurs d'une dune selon son éloignement (0 = au fond) */
  const tons = (P, t) => { const c = melange(P.clair[0], P.clair[1], t), o = melange(P.ombre[0], P.ombre[1], t); return { clair: [c, melange(c, o, .45)], ombre: [melange(o, P.ombre[1], .3 * t), melange(o, c, .3)], brume: melange(P.brume, o, t * .35) }; };
  const G_NUIT = [
    { S: [.22, .552], G: [-.6, .6], cg: [-.05, .59], D: [1.3, .605], cd: [.46, .568], A: [[.27, .565], [.2, .578], [.3, .605]], bas: .61 },
    { S: [.72, .59], G: [-.3, .68], cg: [.4, .655], D: [1.7, .66], cd: [.96, .605], A: [[.66, .615], [.8, .64], [.62, .7]], cote: -1, bas: .7 },
    { S: [.34, .47], G: [-.45, .77], cg: [.02, .7], D: [1.75, .74], cd: [.58, .61], A: [[.46, .545], [.18, .61], [.56, .78]], cote: -1, bas: .77 },
    { S: [.82, .66], G: [-.7, .88], cg: [.3, .8], D: [2, .84], cd: [1.12, .72], A: [[.66, .72], [.96, .78], [.46, .93]], bas: .91 },
    { S: [.2, .85], G: [-1, .97], cg: [-.1, .93], D: [2.2, .99], cd: [.6, .9], A: [[.34, .89], [.04, .93], [.44, 1.04]], cote: -1, bas: 1.1 }];
  const C_NUIT = [
    { clair: ['#8ca4c8', '#7c94bc'], ombre: ['#546c9c', '#647cac'], brume: '#b8c8d8' },
    { clair: ['#7c98c0', '#4c68a0'], ombre: ['#2c4478', '#48609c'], brume: '#9cb0cc' },
    { clair: ['#92acd0', '#3c5890'], ombre: ['#1c2c5c', '#3c5488'], brume: '#8ca0c4' },
    { clair: ['#5c78ac', '#2c4074'], ombre: ['#131f48', '#283c70'], brume: '#5c70a0' },
    { clair: ['#2c3c70', '#1a2450'], ombre: ['#0c1434', '#162048'] }];
  const G_DUNES = [
    { S: [.22, .552], G: [-.6, .6], cg: [-.05, .59], D: [1.3, .605], cd: [.46, .568], A: [[.27, .565], [.2, .578], [.3, .605]], bas: .608 },
    { S: [.78, .566], G: [-.1, .615], cg: [.55, .6], D: [1.8, .61], cd: [.98, .578], A: [[.74, .58], [.82, .592], [.74, .62]], bas: .624 },
    { S: [.7, .582], G: [-.7, .63], cg: [.3, .622], D: [1.8, .628], cd: [.98, .598], A: [[.64, .596], [.8, .606], [.66, .66]], bas: .66 },
    { S: [.26, .6], G: [-.9, .66], cg: [-.05, .652], D: [1.7, .672], cd: [.6, .624], A: [[.33, .618], [.14, .636], [.34, .71]], cote: -1, bas: .7 },
    { S: [.68, .452], G: [-.45, .76], cg: [.34, .69], D: [1.75, .74], cd: [.9, .6], A: [[.56, .53], [.86, .6], [.46, .78]], bas: .76 },
    { S: [.14, .575], G: [-1, .84], cg: [-.12, .74], D: [1.7, .88], cd: [.46, .75], A: [[.34, .65], [-.06, .73], [.48, .93]], cote: -1, bas: .9 },
    { S: [.8, .82], G: [-1.3, .96], cg: [.3, .93], D: [2.2, .97], cd: [1.16, .87], A: [[.62, .87], [.98, .91], [.4, 1.04]], bas: 1.1 }];
  const C_DUNES = [
    { clair: ['#e08890', '#ee8c88'], ombre: ['#bc7090', '#d07c88'], brume: '#ff9c80' },
    { clair: ['#e8888c', '#e88488'], ombre: ['#b4688c', '#cc7888'], brume: '#ff9c80' },
    { clair: ['#f49a84', '#e08478'], ombre: ['#a86488', '#c07884'], brume: '#f89880' },
    { clair: ['#f89c7c', '#dc7874'], ombre: ['#94587c', '#b06c7c'], brume: '#f48c7c' },
    { clair: ['#ffae78', '#e86c64'], ombre: ['#6c3470', '#b06478'], brume: '#f2807a' },
    { clair: ['#ff9c70', '#cc5868'], ombre: ['#663870', '#8c4c74'], brume: '#e8726e' },
    { clair: ['#d8646c', '#90386a'], ombre: ['#42245c', '#5c3070'] }];
  const CIEL_NUIT = c => { ciel(c, [[0, '#0a1430'], [.25, '#182a54'], [.44, '#34568a'], [.56, '#7c9cbc'], [.62, '#c4d4d8'], [1, '#c4d4d8']]); luneR(c, W * .74, H * .34, '#ffedb2', '#ffe8a8'); };
  const CIEL_DUNES = c => { ciel(c, [[0, '#453a70'], [.22, '#76568a'], [.4, '#bc6c88'], [.53, '#ec7078'], [.6, '#ffa47c'], [1, '#ffa47c']]); halo(c, W * .9, H * .52, W, '#ffcc88', .75); halo(c, W * .84, H * .485, W * .3, '#ffd8a0', .48); soleilP(c, W * .84, H * .485, '#fff0cc', '#ffd0a0', .6); };
  const couches = (G, C, P, flous) => G.map((geom, i) => [flous[i] * .45, c => { const k = i / (G.length - 1); duneV(c, { ...geom, ...(C ? C[i] : tons(P, k)) }); }]);
  const VIE_DUNES =
    t => { eclat(W * .36, H * .24, 15 * u * (1 + .12 * Math.sin(t * 1.3)), .95);
      /* le vent dans l'air : des voiles de sable larges et pâles qui traversent tout, et des grains fins emportés avec eux */
      for (let i = 0; i < 9; i++) { const r = de(211 + i), y = .68 + .3 * r(), v = .025 + .05 * r(), q = (r() + t * v) % 1.6 - .3, l = .35 + .4 * r(); g.save(); g.translate(W * q, H * y + Math.sin(t * .5 + i) * 6 * u); g.rotate(-.03); g.scale(1, .06 + .05 * r()); halo(g, 0, 0, W * l, '#ffd0a8', .14 + .12 * r()); g.restore(); }
      const r = de(29); for (let i = 0; i < 420; i++) { const d = r(), q = (r() + t * (.05 + .16 * d)) % 1.2 - .1, y = H * (.54 + .46 * r() ** .8) + Math.sin(t * (1 + r()) + i) * 5 * u; g.fillStyle = `rgba(255,224,188,${(.12 + .4 * r()) * (.4 + .6 * d)})`; g.beginPath(); g.ellipse(W * q, y, (.7 + 3.4 * d * r()) * u, (.35 + .5 * d) * u, -.04, 0, TAU); g.fill(); } };
  const VIE_NUIT =
    t => { const r = de(29); for (let i = 0; i < 240; i++) { const d = r(), q = (r() + t * (.04 + .12 * d)) % 1.2 - .1; g.fillStyle = `rgba(206,222,255,${(.1 + .3 * r()) * (.4 + .6 * d)})`; g.beginPath(); g.ellipse(W * q, H * (.56 + .44 * r()) + Math.sin(t * (1 + r()) + i) * 5 * u, (.7 + 2.8 * d * r()) * u, (.35 + .45 * d) * u, -.04, 0, TAU); g.fill(); } };
  const plumes = (G, col) => { let grain = null, cleP = ''; return { vivant: t => { if (cleP !== col) { const [e, x] = toileN(64, 64); halo(x, 32, 32, 32, col, 1, 'source-over'); grain = e; cleP = col; } g.save(); g.globalCompositeOperation = 'screen'; G.forEach((d, n) => { const [px, py] = d.S, force = .35 + .65 * Math.max(0, Math.sin(t * .42 + n * 2.1)) ; if (px < -.05 || px > 1.05) return;
      for (let i = 0; i < 46; i++) { const h1 = (i * .618 + n * .31) % 1, h2 = (i * .377 + n * .73) % 1, q = (t * (.16 + .16 * h2) + h1) % 1, x = W * (px + (.05 + .17 * h2) * q) - 2 * u, y = H * py + (q * q * (6 + 30 * h1) - Math.sin(q * Math.PI) * (3 + 9 * h2) + Math.sin(t * 2.3 + i) * 2 * q) * u, a = (1 - q) * Math.min(1, q * 9) * force;
        g.globalAlpha = .17 * a; const lg = (10 + 46 * q * (.4 + h1)) * u, ht = (4 + 11 * q) * u; g.drawImage(grain, x - lg * .2, y - ht / 2, lg, ht); g.globalAlpha = .75 * a; g.fillStyle = col; g.fillRect(x + (h1 - .5) * 20 * q * u, y + (h2 - .5) * 10 * q * u, 1.2 * u, .9 * u); } }); g.globalAlpha = 1; g.restore(); } }; };
  const LES_DUNES = m => { const P = MOMENTS[m], natif = m === 'nuit';
    const p = couches(G_NUIT, natif && C_NUIT, P, [1.6, 1.1, .6, .5, .6]);
    return scene('Les dunes', '', 111, natif ? CIEL_NUIT : cielP(P.astre.lune ? P : { ...P, astre: { ...P.astre, dy: Math.max(P.astre.dy, .13) } }, .6, P.astre.lune ? P.astre.x : .8), ajoute(P, .6, [...p, plumes([G_NUIT[0], G_NUIT[2], G_NUIT[3]], melange(P.grain, P.brume, .4))], 0, P.astre.lune ? P.astre.x : .8, .6 - Math.max(P.astre.dy, .13), { sol: [.78, .99] }), natif ? .42 : P.etoiles, natif ? VIE_NUIT : grains(P, .56)); };
  const GRANDES_DUNES = m => { const P = MOMENTS[m], natif = m === 'couchant';
    const fl = [1.8, 1.8, 1.6, 1.1, .6, .4, .6].slice(-G_DUNES.length), p = couches(G_DUNES, natif && C_DUNES, P, fl);
    const haut2 = { ...P, astre: { ...P.astre, dy: Math.max(P.astre.dy, P.astre.lune ? P.astre.dy : .14) } };
    return scene('Les grandes dunes', '', 73, natif ? CIEL_DUNES : cielP(haut2, .6, m === 'jour' ? .78 : .82), ajoute(P, .6, [...p, plumes(G_DUNES.slice(-4), melange(P.grain, P.brume, .4))], 3, m === 'jour' ? .78 : .82, .6 - Math.max(P.astre.dy, .14), { sol: [.78, .99] }), natif ? .34 : P.etoiles, natif ? VIE_DUNES : grains(P, .54, 300)); };
  /* le bord de l'eau, décalé de dy pour l'écume */
  const rive = (c, dy) => { c.beginPath(); c.moveTo(W + 40, H * .668 + dy); c.bezierCurveTo(W * .7, H * .678 + dy, W * .96, H * .72 + dy, W * .58, H * .742 + dy); c.bezierCurveTo(W * .2, H * .764 + dy, W * .56, H * .8 + dy, -40, H * .86 + dy); c.lineTo(-40, H + 40); c.lineTo(W + 40, H + 40); c.closePath(); };
  const rive2 = (c, dy, seul) => { if (seul) c.beginPath(); c.moveTo(W + 40, H * .668 + dy); c.bezierCurveTo(W * .7, H * .678 + dy, W * .96, H * .72 + dy, W * .58, H * .742 + dy); c.bezierCurveTo(W * .2, H * .764 + dy, W * .56, H * .8 + dy, -40, H * .86 + dy); if (!seul) { c.lineTo(-40, H + 40); c.lineTo(W + 40, H + 40); c.closePath(); } };
  const reflet = (hz, x, col, fort = 1, bas = .045) => !fort ? { vivant: () => {} } : ({ vivant: t => { const X = W * x, r = S() * .06, y0 = H * hz; g.save(); g.globalCompositeOperation = 'screen';
    g.save(); g.translate(X, y0 + H * .055); g.scale(.34, 1); halo(g, 0, 0, H * .1, col, .42 * fort); g.restore();
    for (let i = 0; i < 22; i++) { const d = i / 22, y = y0 + 4 * u + H * .15 * d ** 1.15, rond = Math.sqrt(Math.max(0, 1 - ((d - .32) / .34) ** 2)), h1 = Math.abs(Math.sin(i * 127.1) * 43758.5) % 1, h2 = Math.abs(Math.sin(i * 311.7) * 24634.6) % 1, l = r * (1.1 * rond + .22 + .5 * h1) * (1 + .14 * Math.sin(t * 1.3 + i * 1.9));
      g.fillStyle = rgba(col, Math.min(1, fort * (.3 + .55 * rond) * (1 - d * .6)) * (y < y0 + H * bas + r ? .12 : 1)); lame(g, X + (h2 - .5) * r * (.35 + 1.1 * d) + Math.sin(t * .8 + i * 2.3) * (1.5 + 6 * d) * u, y + (h1 - .5) * 3 * u, l, (.9 + .9 * d) * u); }
    /* le rond lui-même dans l'eau : brisé par les rides en tranches qui glissent, jamais une tache pleine */
    if (bas !== null) { const Y = y0 + H * bas, R2 = S() * .043, N = 9, h = R2 * 2 / N; halo(g, X, Y, R2 * 2.6, col, .18 * Math.min(1, fort)); 
      for (let k = 0; k < N; k++) { const v = (k + .5) / N * 2 - 1, demi = R2 * Math.sqrt(1 - v * v) * (1.06 + .12 * Math.sin(t * 2.1 + k * 2.6)), dx = Math.sin(t * 1.6 + k * 1.5) * (.8 + k * .45) * u; g.fillStyle = rgba(col, .82 - k * .055); lame(g, X + dx, Y + v * R2 * 1.12, demi * 1.15, h * .36); } }
    g.restore(); } });
  /* de longues rides claires qui viennent lentement vers le bord */
  const houle = (hz, col) => ({ vivant: t => { g.save(); for (let k = 0; k < 7; k++) { const p = (t * .045 + k / 7) % 1, y = H * (hz + .014 + .22 * p ** 1.5), a = Math.sin(Math.PI * p) * .42; g.fillStyle = rgba(col, a);
      for (let j = 0; j < 4; j++) { const r = de(311 + k * 17 + j * 5); r(); r(); r(); const x = W * ((j + r()) / 4) + Math.sin(t * .4 + j + k) * 12 * u; lame(g, x, y + Math.sin(x / W * 9 + t + k) * 2.5 * u, W * (.05 + .09 * p), (.6 + 1.4 * p) * u); } } g.restore(); } });
  /* la vague, comme à la plage : une crête arrive du large en grossissant, se brise, la nappe monte vite sur le sable puis ralentit,
     et se retire lentement en laissant une dentelle d'écume et le sable mouillé qui sèche. Deux vagues se suivent, jamais pareilles */
  const VAGUE = 8.4;
  /* le bord de l'eau : les deux courbes de la rive, point par point, de gauche à droite */
  const bordEau = () => { const P = [[[1.1, .668], [.7, .678], [.96, .72], [.58, .742]], [[.58, .742], [.2, .764], [.56, .8], [-.1, .86]]], pts = [];
    for (const [a, b, c, d] of P) for (let i = 0; i <= 44; i++) { const q = i / 44, v = 1 - q, f = j => v * v * v * a[j] + 3 * v * v * q * b[j] + 3 * v * q * q * c[j] + q * q * q * d[j]; pts.push([W * f(0), H * f(1)]); } return pts.reverse(); };
  let dentelle = null;
  const faireDentelle = () => { const s = 240, [e, x] = toileN(s, s), r = de(311); for (let i = 0; i < 6; i++) r(); x.strokeStyle = '#ffffff'; x.fillStyle = '#ffffff';
    for (let i = 0; i < 520; i++) { const X = r() * s, Y = r() * s, R2 = (2 + 9 * r() * r()) * Math.max(1, u * .8); x.lineWidth = (.5 + 1.4 * r()) * u; x.globalAlpha = .35 + .6 * r(); for (const dx of [-s, 0, s]) for (const dy of [-s, 0, s]) { if (X + dx < -30 || X + dx > s + 30 || Y + dy < -30 || Y + dy > s + 30) continue; x.beginPath(); x.ellipse(X + dx, Y + dy, R2 * 1.25, R2 * .7, 0, 0, TAU); x.stroke(); } }
    for (let i = 0; i < 900; i++) { x.globalAlpha = .3 + .7 * r(); x.beginPath(); x.arc(r() * s, r() * s, (.4 + 1.3 * r() * r()) * u, 0, TAU); x.fill(); } return e; };
  /* peinte à demi-définition dans sa bande seulement, puis posée : quatre fois moins de points à remplir */
  let calqueVague = null, vueVague = -1;
  const ecume = (col, eau) => t => { const y0 = Math.floor(H * .52), h = Math.ceil(H - y0); if (!calqueVague || calqueVague[0].width !== Math.ceil(W / 2) || calqueVague[0].height !== Math.ceil(h / 2)) { calqueVague = toileN(W / 2, h / 2); vueVague = -1; }
    const [e, c] = calqueVague; if (vueVague < 0 || Math.abs(t - vueVague) > .03) { vueVague = t; c.setTransform(1, 0, 0, 1, 0, 0); c.clearRect(0, 0, e.width, e.height); c.setTransform(.5, 0, 0, .5, 0, -y0 / 2); peindreVague(c, col, eau, t); } g.drawImage(e, 0, y0, e.width * 2, e.height * 2); };
  const peindreVague = (g, col, eau, t) => { if (!dentelle) dentelle = faireDentelle(); const bord = bordEau(), motifE = g.createPattern(dentelle, 'repeat');
    g.save(); g.lineCap = g.lineJoin = 'round';
    for (const dec of [0, .5]) { const n = Math.floor(t / VAGUE + dec), p = (t / VAGUE + dec) % 1, r = de(n * 977 + (dec ? 5 : 9)); for (let i = 0; i < 6; i++) r(); const ph = [r() * TAU, r() * TAU, r() * TAU], amp = .8 + .4 * r();
      const bosse = (x, f) => Math.sin(x / (61 * u) + ph[0] + p * 2.2 * f) * .5 + Math.sin(x / (27 * u) + ph[1] - p * 3 * f) * .33 + Math.sin(x / (11 * u) + ph[2]) * .17;
      if (p < .42) {
        /* au large : la crête grossit, son creux s'assombrit devant elle, puis elle blanchit */
        const q = p / .42, dy = -H * .085 * (1 - q) ** 1.25, ligne = bord.map(([x, y]) => [x, y + dy + bosse(x, 1) * (3 + 5 * q) * u - 2 * u]), fort = Math.min(1, q * 2.2);
        g.save(); g.beginPath(); g.moveTo(-60, 0); g.lineTo(W + 60, 0); for (let i = bord.length - 1; i >= 0; i--) g.lineTo(bord[i][0], bord[i][1] + H * .004); g.closePath(); g.clip();
        const trait = (d, e, coul) => { g.strokeStyle = coul; g.lineWidth = e; g.beginPath(); ligne.forEach(([x, y], i) => i ? g.lineTo(x, y + d) : g.moveTo(x, y + d)); g.stroke(); };
        trait((7 + 5 * q) * u, (6 + 12 * q) * u, `rgba(16,60,90,${.2 * fort * q})`); trait(0, (5 + 7 * q) * u, rgba(eau, .5 * fort)); trait(-(1 + 2 * q) * u, (1 + 2.6 * q) * u, rgba(col, (.25 + .7 * q * q) * fort));
        if (q > .55) { const k = (q - .55) / .45; g.fillStyle = rgba(col, .9 * k); for (let i = 0; i < 90; i++) { const [x, y] = ligne[Math.floor(r() * ligne.length)]; g.beginPath(); g.ellipse(x + (r() - .5) * 14 * u, y + (r() - .6) * 9 * k * u, (1 + 3.4 * r()) * k * u, (.8 + 2 * r()) * k * u, 0, 0, TAU); g.fill(); } }
        g.restore(); }
      else {
        const q = (p - .42) / .58, monte = q < .34, av = monte ? Math.sin(q / .34 * Math.PI / 2) : 1 - .55 * ((q - .34) / .66) ** 1.5, fin = monte ? 1 : 1 - (q - .34) / .66, haut = H * .062 * amp;
        const front = bord.map(([x, y]) => [x, y + haut * av + bosse(x, monte ? 1 : 1.6) * (5 + 9 * av) * u]), plusLoin = bord.map(([x, y]) => [x, y + haut * (monte ? av : 1) + bosse(x, 1) * 12 * u]);
        const nappe = l => { g.beginPath(); bord.forEach(([x, y], i) => i ? g.lineTo(x, y - 14 * u) : g.moveTo(x, y - 14 * u)); for (let i = l.length - 1; i >= 0; i--) g.lineTo(...l[i]); g.closePath(); };
        const lg = (d, e, coul) => { g.strokeStyle = coul; g.lineWidth = e; g.beginPath(); front.forEach(([x, y], i) => i ? g.lineTo(x, y + d) : g.moveTo(x, y + d)); g.stroke(); };
        /* le sable mouillé : il garde la forme la plus haute et sèche peu à peu, avec un reflet du ciel */
        const sec = monte ? 1 : 1 - ((q - .34) / .66) ** 2;
        nappe(plusLoin); g.fillStyle = `rgba(52,36,72,${.24 * sec * Math.min(1, q * 6)})`; g.fill(); g.fillStyle = rgba(eau, .12 * sec); g.fill();
        /* l'eau : transparente, plus mince vers le bord */
        nappe(front); g.fillStyle = lin(g, 0, H * .67, 0, H * .92, [[0, rgba(eau, .62 * (.35 + .65 * fin))], [1, rgba(eau, .3 * (.35 + .65 * fin))]]); g.fill();
        /* la dentelle d'écume : serrée derrière le front, elle s'ouvre et disparaît au retrait */
        g.save(); nappe(front); g.clip(); g.fillStyle = motifE; const glisse = av * haut; g.translate(0, glisse);
        for (const [large, al] of [[46, .42], [24, .6], [12, .9]]) { g.save(); g.beginPath(); front.forEach(([x, y], i) => i ? g.lineTo(x, y - glisse) : g.moveTo(x, y - glisse)); for (let i = front.length - 1; i >= 0; i--) g.lineTo(front[i][0], front[i][1] - glisse - large * u * (1 + .5 * bosse(front[i][0] * 1.7, 1))); g.closePath(); g.clip(); g.globalAlpha = al * (monte ? 1 : fin ** .7); g.fillRect(-60, -glisse, W + 120, H); g.restore(); }
        g.restore();
        /* le bourrelet d'écume au front */
        lg(2.5 * u, 5 * u, `rgba(30,20,60,${.14 * fin})`); lg(-3 * u, 11 * u, rgba(col, .26 * fin)); lg(-1 * u, (monte ? 5.5 : 1.5 + 3 * fin) * u, rgba(col, .96 * Math.min(1, fin * 1.4) * Math.min(1, q * 8)));
        g.fillStyle = rgba(col, .92 * fin); for (let i = 0; i < 110; i++) { const [x, y] = front[Math.floor(r() * front.length)], s = (.7 + 2.8 * r() * r()) * u * (monte ? 1 : fin), vie = (t * (1.5 + r()) + r() * 9) % 1; g.beginPath(); g.arc(x + (r() - .5) * 10 * u, y - r() * r() * 20 * u + (r() - .5) * 4 * u, s * (.6 + .4 * Math.sin(vie * Math.PI)), 0, TAU); g.fill(); }
      } }
    g.restore(); };
  const TEINTES = { matin: ['#9c789c', '#5c4a7c', '#ffe6dc', '#a07e9c', '#705886', '#403262'], jour: ['#6488ac', '#3e5e88', '#ffffff', '#86b094', '#528a76', '#2e605a'], couchant: ['#94587c', '#542e62', '#ffc4ac', '#985070', '#663864', '#36204e'],
    nuit: ['#405c98', '#1e3066', '#dce6ff', '#2e4680', '#1c2e62', '#0c1840'], aurore: ['#2c6878', '#123850', '#c0ffe4', '#1e5464', '#103a4a', '#061e2c'], neige: ['#8c9cc4', '#56668e', '#ffffff', '#e4ecfa', '#c2d0ea', '#94a6cc'], pluie: ['#5c7488', '#344a60', '#c4d6de', '#546c78', '#3a525e', '#20343e'] };
  /* l'aube : la nuit qui s'en va, une bande rose au ras du sol */
  MOMENTS.aube = { ciel: ['#0e1440', '#27306c', '#5c5496', '#c87c9c', '#ffb894'], astre: { x: .6, dy: .035, r: .05, col: '#ffe6d0', halo: '#ffb0a0', a: .8, doux: true }, clair: ['#d8949c', '#9c5c84'], ombre: ['#74548c', '#241844'], brume: '#e8a0a8', lum: 'rgba(255,200,190,.5)', trait: '#f0a8b8', nuage: ['#6c5890', '#ffb0a8'], mont: ['#a87494', '#171232'], eau: ['#44407c', '#121638'], reflet: '#ffd0c0', force: 1.3, sable: ['#8c6488', '#241a40'], etoiles: .4, grain: '#ffd8d0' };
  TEINTES.aube = ['#7c5c8c', '#3c2c60', '#ffd0d0', '#6c4c7c', '#483464', '#221a44'];
  const BASES = ['aube', 'matin', 'jour', 'couchant', 'nuit', 'aurore'];
  const NEIGE_DE = { aube: .2, jour: .04, couchant: .16, nuit: .14, aurore: .16 };
  MOMENTS['matin*'] = AUBE_NEIGE; TEINTES['matin*'] = ['#8c9cc4', '#56668e', '#ffffff', '#e4ecfa', '#c2d0ea', '#94a6cc'];
  for (const [m, k] of Object.entries(NEIGE_DE)) { const P = MOMENTS[m], nu = P.astre.lune, blanc = melange('#ffffff', P.ciel[3], k), bleu = melange(blanc, P.ciel[1], nu ? .3 : .42), creux = melange(blanc, P.ciel[0], nu ? .44 : .5);
    MOMENTS[m + '*'] = { ...P, clair: [blanc, melange(blanc, bleu, .45)], ombre: [bleu, creux], brume: melange(blanc, P.ciel[3], .4), sable: [blanc, bleu], mont: [bleu, creux], grain: '#ffffff', force: P.force * .7, meteo: 'neige' };
    TEINTES[m + '*'] = [melange(bleu, creux, .25), creux, blanc, melange(blanc, bleu, .25), melange(blanc, bleu, .65), creux]; }
  /* automne (^) : la terre rousse. Printemps (~) : la terre verte et rose. La nuit, les couleurs restent discrètes */
  for (const m of BASES) { const P = MOMENTS[m], T = TEINTES[m], k = P.astre.lune ? .3 : m === 'aube' ? .4 : .58, x = (a, b, f = 1) => melange(a, b, k * f);
    MOMENTS[m + '^'] = { ...P, clair: [x(P.clair[0], '#f09038'), x(P.clair[1], '#d0582c')], ombre: [x(P.ombre[0], '#a43c2c'), x(P.ombre[1], '#4c1620')], sable: [x(P.sable[0], '#e09c50'), x(P.sable[1], '#8c3c24')] };
    TEINTES[m + '^'] = [x(T[0], '#a8584c', .7), x(T[1], '#5c2c3c', .7), T[2], x(T[3], '#e8862c', 1.2), x(T[4], '#bc4a24', 1.2), x(T[5], '#621e1c', 1.1)];
    MOMENTS[m + '~'] = { ...P, clair: [x(P.clair[0], '#f8b0bc', .8), x(P.clair[1], '#c87ca0', .8)], ombre: [x(P.ombre[0], '#7c8c74', .7), x(P.ombre[1], '#2c5048', .7)], sable: [x(P.sable[0], '#f4d8c0', .6), x(P.sable[1], '#a87c74', .6)] };
    TEINTES[m + '~'] = [x(T[0], '#7c94a8', .5), x(T[1], '#3c5c7c', .5), T[2], x(T[3], '#a0d46c', 1.2), x(T[4], '#5cac68', 1.2), x(T[5], '#24604c', 1)]; }
  const PLAGE = m => { const P = MOMENTS[m], x = P.astre.x, hz = .617, nuit = P.astre.lune;
    const fond = c => { ciel5(c, P, hz); astreP(c, P, hz); };
    const rive2 = m === 'couchant' ? ['#a05c8c', '#c4749a', '#6c4484', '#8c5c94', '#f4a0a0'] : [melange(P.mont[0], P.mont[1], .15), melange(P.mont[0], P.mont[1], .05), melange(P.mont[0], P.mont[1], .55), melange(P.mont[0], P.mont[1], .3), P.brume];
    const sable = 0, sn = TEINTES[m][2];
    return scene('La plage', '', 113, fond, ajoute(P, hz, [
      miroir(hz, { etire: 1.05, amp: 2.4, f1: 9, f2: 17, v: .8, force: .45, ride: P.reflet, teinte: P.eau, rides: false, efface: P.astre.sans ? undefined : [x, hz - P.astre.dy, P.astre.r * 1.5, m === 'couchant' ? '#ffb896' : melange(P.ciel[3], P.ciel[4], .4)] }),
      { vivant: fils(hz, P.reflet, x, { large: 1.05, force: P.force * (nuit ? .45 : .65), n: 200 }) }, reflet(hz, x, P.reflet, P.astre.sans ? 0 : nuit ? .75 : 1), { vivant: ecumeSable(P) }, houle(hz, melange(P.reflet, P.eau[0], .25)), ...(saison === 'hiver' ? [glacee(P, hz)] : []), ...(mouille(P) ? [ronds(hz)] : []),
      [.5, c => { const gel = saison === 'hiver', haut = gel ? melange(P.sable[0], P.ciel[2], .26) : P.sable[0], bas = gel ? melange(P.sable[1], P.ciel[0], .3) : P.sable[1]; rive(c, 0); c.fillStyle = degr(c, H * .66, H, haut, bas); c.fill();
        if (gel) { c.save(); rive(c, 0); c.clip(); c.filter = `blur(${6 * u}px)`; for (const [px, py, rx, ry] of [[.1, .9, .6, .045], [.85, .86, .55, .05], [.45, 1.0, .8, .07], [.95, .99, .5, .05]]) { c.fillStyle = lin(c, 0, H * (py - ry), 0, H * (py + ry), [[0, rgba('#ffffff', nuit ? .34 : .85)], [1, rgba(bas, 0)]]); c.beginPath(); c.ellipse(W * px, H * py, W * rx, H * ry, 0, Math.PI, TAU); c.ellipse(W * px, H * py, W * rx, H * ry, 0, 0, Math.PI); c.fill(); } c.restore(); }
        c.save(); rive(c, 0); c.clip(); const r = de(53); for (let i = 0; i < (gel ? 0 : 700); i++) { const y = H * (.66 + .34 * r()); c.fillStyle = r() < .5 ? rgba(P.grain, .16) : 'rgba(30,14,44,.14)'; c.fillRect(r() * W, y, 1.4 * u, 1.1 * u); }
        c.filter = `blur(${5 * u}px)`; rive(c, 0); c.strokeStyle = rgba(P.eau[1], .5); c.lineWidth = 16 * u; c.stroke(); c.restore();
        if (nuit) { c.save(); rive(c, 0); c.clip(); halo(c, W * x, H * .76, W * .7, P.astre.halo, .14); c.restore(); } }], lueurP(P, hz)], 1, undefined, undefined, { sol: [.76, .98] }), P.etoiles, ecume(nuit ? P.astre.col : '#ffffff', saison === 'hiver' ? melange('#bfe6ff', P.ciel[2], .3) : P.eau[0])); };
  /* la pleine mer : le matin qu'il aime, composé pour le téléphone debout */
  const PLEINE_MER = m => { const B = MOMENTS[m], natif = m === 'matin', hz = .7, lune = B.astre.lune, x = m === 'jour' ? .83 : lune ? B.astre.x : .42;
    /* la lune reste au-dessus des sous-titres */
    const P = lune || m === 'jour' ? { ...B, astre: { ...B.astre, x, dy: hz - .31 } } : B;
    const fond = natif ? c => { ciel(c, [[0, '#2d4a86'], [.34, '#5c74ae'], [.56, '#d795a4'], [.7, '#ffd4a2'], [1, '#ffd4a2']]); halo(c, W * x, H * .7, W * .9, '#ffe0a8', .7); } : c => { ciel5(c, P, hz); };
    const sol = c => natif ? soleilP(c, W * x, H * .625, '#fff3d0', '#ffe0a8') : astreP(c, P, hz, x);
    return scene('La pleine mer', '', 9, fond, ajoute(P, hz, [
      [0, sol],
      miroir(hz, { etire: 1.05, amp: 2.6, f1: 7, f2: 13, v: 1, force: .5, ride: natif ? '#ffd9c0' : P.reflet, teinte: natif ? ['#5a4a84', '#1c2250'] : P.eau, rides: false, efface: P.astre.sans ? undefined : [x, natif ? .625 : hz - P.astre.dy, .1, natif ? '#ffd4a2' : melange(P.ciel[3], P.ciel[4], .7)] }),
      reflet(hz, x, natif ? '#ffe6c8' : P.reflet, P.astre.sans ? 0 : m === 'jour' ? .7 : 1),
      /* le matin et le jour, la ligne d'horizon reste nette */
      ...(lune ? [] : [{ vivant: () => { g.fillStyle = lin(g, 0, 0, W, 0, [[0, 'rgba(255,240,225,.15)'], [x, 'rgba(255,246,232,.85)'], [1, 'rgba(255,240,225,.15)']]); g.fillRect(0, H * hz - .7 * u, W, 1.4 * u); } }]),
      ...(saison === 'hiver' ? [glacee(B, hz)] : []),
      ...(mouille(P) ? [ronds(hz)] : [])], 4, x, natif ? .625 : hz - P.astre.dy, saison === 'hiver' ? undefined : { eau: [.79, .99] }), natif ? .3 : P.etoiles,
      t => { const h = natif ? '#ffdca0' : P.astre.halo, ref = natif ? '#ffe6c8' : P.reflet; g.save(); g.translate(W * x, H * .7); g.scale(1, .42); halo(g, 0, 0, W * .5, h, .55 + .05 * Math.sin(t * .9)); g.restore();
        fils(.7, ref, x, { force: natif ? 1.3 : P.force * .9, n: 230 })(t);
        for (let i = 0; i < 4; i++) { const r = de(421 + i), q = (r() + t * (.008 + .008 * r())) % 1.6 - .3; g.save(); g.translate(W * q, H * (.69 + .03 * r())); g.scale(1, .06); halo(g, 0, 0, W * .5, natif ? '#ffd8c4' : P.brume, .3); g.restore(); } }); };
  /* les montagnes et la vallée : une arête cassée, un côté clair et un côté à l'ombre, la neige en coulées, des sapins minuscules qui donnent la taille */
  /* une crête cassée : chaque segment est coupé en deux et déplacé, toujours pareil */
  const brise = (pts, graine, force = .16, tours = 5) => { const r = de(graine * 57 + 11); for (let i = 0; i < 6; i++) r(); let q = pts;
    for (let k = 0; k < tours; k++) { const n = [q[0]]; for (let i = 1; i < q.length; i++) { const [ax, ay] = q[i - 1], [bx, by] = q[i], l = Math.hypot(bx - ax, by - ay), j = (r() - .5) * l * force * (k ? 1 : 1.3); n.push([(ax + bx) / 2 + (r() - .5) * l * .12, (ay + by) / 2 + j], q[i]); } q = n; } return q; };
  const trace = (c, q, neuf = true) => { if (neuf) c.beginPath(); q.forEach(([x, y], i) => i || !neuf ? c.lineTo(x, y) : c.moveTo(x, y)); };
  /* une rangée de pinede lointains : minuscules, c'est eux qui disent que la montagne est immense */
  /* un sapin : des étages de branches tombantes et dentelées, un côté à la lumière, l'autre à l'ombre, la neige posée dessus. Dessiné une fois puis réutilisé */
  const SAPINS = new Map();
  const sapin = (col, clair, neige, v) => { const k = col + clair + neige + v; let c = SAPINS.get(k); if (c) return c; if (SAPINS.size > 240) SAPINS.clear();
    const [e, x] = toileN(120, 220), r = de(4001 + v * 131); for (let i = 0; i < 6; i++) r(); const n = 12, et = [];
    for (let i = 0; i < n; i++) { const f = i / (n - 1), y = 26 + f * 166, w = (7 + 46 * f ** .85) * (.78 + .4 * r()); et.push({ y, g: w * (.85 + .3 * r()), d: w * (.85 + .3 * r()), a: r(), b: r() }); }
    const etage = (q, i) => { const haut = q.y - 26 - 6 * q.a, pointe = (s, w, j) => { x.quadraticCurveTo(60 + s * w * .35, q.y - 8, 60 + s * w, q.y + 7 + 8 * j); x.lineTo(60 + s * w * .72, q.y + 5); x.lineTo(60 + s * w * .66, q.y + 13); x.lineTo(60 + s * w * .45, q.y + 7); x.lineTo(60 + s * w * .34, q.y + 16); x.lineTo(60 + s * w * .16, q.y + 9); };
      x.beginPath(); x.moveTo(60, haut); pointe(1, q.d, q.a); x.lineTo(60, q.y + 15); x.lineTo(60 - q.g * .16, q.y + 9); x.lineTo(60 - q.g * .34, q.y + 16); x.lineTo(60 - q.g * .45, q.y + 7); x.lineTo(60 - q.g * .66, q.y + 13); x.lineTo(60 - q.g * .72, q.y + 5); x.lineTo(60 - q.g, q.y + 7 + 8 * q.b); x.quadraticCurveTo(60 - q.g * .35, q.y - 8, 60, haut); x.closePath(); };
    x.fillStyle = col; x.fillRect(57, 176, 6, 44);
    for (let i = n - 1; i >= 0; i--) { const q = et[i]; etage(q, i); x.fillStyle = col; x.fill(); x.save(); x.clip();
      x.fillStyle = lin(x, 56, 0, 60 + q.d, 0, [[0, rgba(clair, 0)], [1, clair]]); x.fillRect(58, 0, 62, 220);
      x.fillStyle = lin(x, 0, q.y - 30, 0, q.y + 17, [[0, rgba(clair, .6)], [.45, rgba(clair, 0)], [.7, 'rgba(8,6,26,0)'], [1, 'rgba(8,6,26,.42)']]); x.fillRect(0, q.y - 40, 120, 62); x.restore();
      if (neige) { x.lineCap = 'round'; x.strokeStyle = 'rgba(244,248,255,.92)'; x.lineWidth = 4.6; for (const [s, w, j] of [[1, q.d, q.a], [-1, q.g, q.b]]) { x.beginPath(); x.moveTo(60 + s * 3, q.y - 14); x.quadraticCurveTo(60 + s * w * .38, q.y - 6, 60 + s * w * .9, q.y + 4 + 8 * j); x.stroke(); } } }
    if (neige) { x.fillStyle = 'rgba(244,248,255,.95)'; x.beginPath(); x.moveTo(60, 0); x.lineTo(65, 16); x.lineTo(55, 16); x.fill(); }
    SAPINS.set(k, e); return e; };
  /* un seul sapin, pied posé en (x, y), de hauteur h */
  const givre = col => melange(col, '#d4e2f6', .42);
  const pousse = (c, x, y, h, col, clair, neige, v) => c.drawImage(neige ? sapin(givre(col), melange(givre(col), '#ffffff', .4), false, v) : sapin(col, clair, false, v), x - h * .3, y - h, h * .6, h * 1.02);
  /* une rangée de forêt : des bouquets serrés, des trouées, des hauteurs très variées */
  const pinede = (c, yDe, x0, x1, hMin, hMax, col, graine, pas = .5, neige = false, clair = melange(col, '#ffd8c0', .14)) => { const r = de(graine * 97 + 5); for (let i = 0; i < 6; i++) r();
    for (let x = W * x0; x < W * x1;) { const groupe = .5 + .5 * Math.sin(x / (W * .045) + graine) * Math.sin(x / (W * .017) + graine * 2.7), h = (hMin + (hMax - hMin) * r() ** 1.3) * u * (.62 + .62 * groupe);
      pousse(c, x, yDe(x) + h * .07 + r() * h * .14, h, col, clair, neige, Math.floor(r() * 5)); x += h * .3 * pas * 2 * (.5 + .9 * r()) * (groupe < .18 ? 2.4 : 1); } };
  const versants = (P, brume, roc, om, snow, sn, s3, lac = .74) => { const air = (col, k) => melange(col, brume, k);
    const XY = l => l.map(([a, b]) => [W * a, H * b]);
    const nu = P.astre.lune, or = nu ? '#c3d2ff' : melange(P.astre.halo, P.reflet, .3), froid = nu ? '#10163f' : melange(P.ciel[1], '#241048', .5), rose = melange(roc, P.ciel[3], .45);
    /* o : ciel = la silhouette de gauche à droite ; lignes = [rang du point de silhouette, points vers le bas], tour à tour arête puis couloir ;
       pied ; air = éloignement ; neige = le bas de la neige ; soleil = 1 s'il vient de la droite */
    const pic = (c, o) => { const k = o.air, base = H * o.pied, g0 = o.graine;
      const sil = [], rang = []; const pts = XY(o.ciel); pts.forEach((p, i) => { rang[i] = sil.length; if (i === pts.length - 1) sil.push(p); else sil.push(...brise([p, pts[i + 1]], g0 + i, o.rude || .12, 3).slice(0, -1)); });
      const top = Math.min(...sil.map(p => p[1])), L = o.lignes.map(([i, ...q], n) => ({ i: rang[i], p: brise([sil[rang[i]], ...XY(q)], g0 + 40 + n, .1, 4) }));
      const forme = x => { trace(x, sil); x.lineTo(sil[sil.length - 1][0], base); x.lineTo(sil[0][0], base); x.closePath(); };
      const bandes = []; for (let n = 0; n <= L.length; n++) { const a = L[n - 1], b = L[n], poly = []; if (a) poly.push(...a.p.slice().reverse()); else poly.push([sil[0][0], base]); poly.push(...sil.slice(a ? a.i : 0, (b ? b.i : sil.length - 1) + 1)); if (b) poly.push(...b.p); else poly.push([sil[sil.length - 1][0], base]);
        /* l'arête de la bande (rang pair dans lignes) et ce qui lui fait face */
        const arete = n % 2 ? a : b, autre = n % 2 ? b : a, droite = n % 2 === 1, lum = o.soleil > 0 ? droite : !droite;
        const P0 = arete ? arete.p[0] : L[L.length - 1].p[0], P1 = arete ? arete.p[arete.p.length - 1] : L[L.length - 1].p[L[L.length - 1].p.length - 1];
        const M = [(P0[0] + P1[0]) / 2, (P0[1] + P1[1]) / 2], N = autre ? autre.p[Math.floor(autre.p.length / 2)] : [droite ? sil[sil.length - 1][0] : sil[0][0], base];
        let nx = P1[1] - P0[1], ny = P0[0] - P1[0]; const d = Math.hypot(nx, ny) || 1; nx /= d; ny /= d; if (nx * (droite ? 1 : -1) < 0) { nx = -nx; ny = -ny; }
        const large = Math.max(W * .05, Math.min(W * .34, Math.abs((N[0] - M[0]) * nx + (N[1] - M[1]) * ny)));
        bandes.push({ poly, lum, A: M, B: [M[0] + nx * large, M[1] + ny * large] }); }
      const [e, x] = toileN(), peindre = tons => { for (const b of bandes) { const d = x.createLinearGradient(b.A[0], b.A[1], b.B[0], b.B[1]); for (const [p, col] of tons[b.lum ? 0 : 1]) d.addColorStop(p, col); x.fillStyle = d; trace(x, b.poly); x.closePath(); x.fill(); x.strokeStyle = d; x.lineWidth = u; x.stroke(); } };
      const eperons = (sombre, clair) => { const r = de(g0 * 31 + 7); for (let i = 0; i < 6; i++) r(); for (let n = 0; n < L.length; n += 2) { const q = L[n].p; for (const [f, cote] of [[.14, 1], [.34, -1], [.52, 1], [.7, -1]]) { const i = Math.min(q.length - 3, Math.max(0, Math.round((f + .08 * r()) * (q.length - 1)))), p = q[i], p2 = q[Math.min(q.length - 1, i + 2 + Math.floor(3 * r()))], sens = cote * -o.soleil, l = (.035 + .045 * r()) * W, h = (.04 + .05 * r()) * H, T = [p[0] + sens * l, p[1] + h];
        const d = x.createLinearGradient(p[0], p[1], T[0], T[1]), col = cote > 0 ? sombre : clair; d.addColorStop(0, rgba(col, cote > 0 ? .62 : .42)); d.addColorStop(1, rgba(col, 0)); x.fillStyle = d; x.beginPath(); x.moveTo(p[0], p[1]); x.quadraticCurveTo(p[0] + sens * l * .7, p[1] + h * .45, T[0], T[1]); x.quadraticCurveTo(p[0] + sens * l * .25, p[1] + h * .72, p2[0], p2[1]); x.fill(); } } };
      x.save(); forme(x); x.clip();
      const jour = P.ciel[0] === MOMENTS.jour.ciel[0], gl = nu ? '#b7a6f6' : melange(P.astre.halo, jour ? '#ffb884' : '#ff6f61', jour ? .45 : .55);
      const roche = [[[0, melange(roc, or, .82)], [.2, melange(roc, gl, .66)], [.46, melange(roc, gl, .26)], [.72, roc], [1, melange(rose, P.ciel[2], .4)]], [[0, melange(om, froid, .72)], [.3, melange(om, froid, .36)], [.58, melange(om, P.ciel[1], .32)], [.82, melange(om, rose, .5)], [1, melange(om, gl, .36)]]];
      /* le grain de la pierre : de fines stries qui suivent chaque pente, claires d'un côté, sombres de l'autre */
      const stries = (sombre, clair, n, a) => { const r = de(g0 * 53 + 17); for (let i = 0; i < 6; i++) r();
        for (let i = 0; i < n; i++) { const b = i % bandes.length, q = L[Math.min(L.length - 1, Math.max(0, b - (r() < .5 ? 0 : 1)))].p, j = Math.floor(r() * (q.length - 3)), p = q[j], p2 = q[Math.min(q.length - 1, j + 3)];
          const dx = p2[0] - p[0], dy = p2[1] - p[1], d = Math.hypot(dx, dy) || 1, ecart = (r() - .5) * W * .13, X = p[0] + ecart, Y = p[1] + Math.abs(ecart) * .5 + r() * H * .02, l = (.02 + .06 * r()) * H, e = (.8 + 2.6 * r()) * u, clairIci = bandes[b].lum;
          x.fillStyle = rgba(clairIci ? clair : sombre, a * (.35 + .65 * r())); x.beginPath(); x.moveTo(X, Y); x.quadraticCurveTo(X + dx / d * l * .5 + e, Y + dy / d * l * .5, X + dx / d * l, Y + dy / d * l); x.quadraticCurveTo(X + dx / d * l * .45 - e, Y + dy / d * l * .55, X, Y); x.fill(); } };
      x.fillStyle = roc; x.fillRect(0, 0, W, H);
      if (o.glace) { const n = (c, t) => nu ? melange(c, froid, t) : c;
        peindre([[[0, n(melange('#ffffff', or, .2), .2)], [.3, n(melange('#eefaff', gl, .26), .34)], [.64, n(melange('#c4e8f6', gl, .3), .42)], [1, n(melange('#86d8e4', P.ciel[2], .25), .42)]], [[0, n(melange('#b4dcf6', P.ciel[1], .3), .34)], [.38, n(melange('#72b4e6', P.ciel[1], .4), .42)], [.72, n(melange('#4a98cc', P.ciel[2], .3), .44)], [1, n(melange('#3cbcc8', gl, .14), .4)]]]);
        stries(n('#2f76ac', .4), n('#ffffff', .25), 90, .3); eperons(n('#3f86be', .4), n('#ffffff', .25)); }
      else { peindre(roche); eperons(melange(om, froid, .5), melange(roc, or, .7)); stries(melange(om, froid, .65), melange(roc, or, .86), 240, .34); }
      /* la neige, avec ses propres dégradés versant par versant */
      const nl = brise(XY(o.neige || [[0, 0], [1, 0]]), g0 + 20, .36, 4), bas = sn ? H * .09 : 0; if (!o.glace && !o.nu) { x.save(); x.beginPath(); x.moveTo(-9, -9); x.lineTo(W + 9, -9); for (let i = nl.length - 1; i >= 0; i--) x.lineTo(nl[i][0], nl[i][1] + bas); x.closePath(); x.clip();
      const neige = [[[0, melange('#ffffff', or, .24)], [.22, melange(snow, gl, .28)], [.5, melange(snow, gl, sn ? .3 : .55)], [.76, melange(snow, rose, .55)], [1, melange(snow, P.ciel[2], .5)]], [[0, melange(snow, froid, sn ? .52 : .78)], [.32, melange(snow, P.ciel[1], sn ? .46 : .66)], [.62, melange(snow, om, sn ? .42 : .56)], [.84, melange(snow, rose, sn ? .3 : .52)], [1, melange(snow, P.ciel[2], .5)]]];
      if (o.blanc) for (const face of neige) for (const t of face) t[1] = melange(t[1], '#ffffff', nu ? o.blanc * .45 : o.blanc);
      x.fillStyle = snow; x.fillRect(0, 0, W, H); peindre(neige); eperons(melange(snow, froid, .6), melange('#ffffff', or, .25)); stries(melange(snow, froid, .62), '#ffffff', 190, .3); x.restore();
      /* la neige reste dans les creux plus bas : des coulées fines qui descendent */
      const enBas = X => { for (let i = 1; i < nl.length; i++) if (nl[i][0] >= X) return nl[i - 1][1] + (nl[i][1] - nl[i - 1][1]) * Math.max(0, Math.min(1, (X - nl[i - 1][0]) / (nl[i][0] - nl[i - 1][0] || 1))) + bas; return nl[nl.length - 1][1] + bas; };
      for (let n = 0; n < (o.nu ? 0 : L.length); n++) { const q = L[n].p, r = de(g0 * 71 + 3 + n * 13); for (let i = 0; i < 6; i++) r();
        for (const [dec, part] of [[0, 1], [(r() < .5 ? -1 : 1) * (.012 + .016 * r()), .55]]) { const j0 = q.findIndex(p => p[1] > enBas(p[0] + dec * W) - H * .012); if (j0 < 0) continue; const lg = (.05 + .09 * r()) * H * part, e = (2 + 3.6 * r()) * u * part, fil = [];
          for (let j = j0; j < q.length && q[j][1] - q[j0][1] < lg; j++) fil.push(q[j]); if (fil.length < 3) continue; const t = j => e * (1 - j / (fil.length - 1)) * (.75 + .25 * Math.sin(j * 2.1 + n));
          x.fillStyle = rgba(melange(snow, n % 2 ? froid : or, n % 2 ? .4 : .18), .8); x.beginPath(); fil.forEach(([px, py], j) => x.lineTo(px + dec * W - t(j), py)); for (let j = fil.length - 1; j >= 0; j--) x.lineTo(fil[j][0] + dec * W + t(j), fil[j][1] + (j ? 0 : -e)); x.fill(); } } }
      /* la lumière du lieu passe sur toute la montagne : dorée en haut, le ciel dans le bas, plus chaude du côté du soleil */
      const voile = (x0, y0, x1, y1, stops) => { x.fillStyle = lin(x, x0, y0, x1, y1, stops); x.fillRect(0, 0, W, H); };
      voile(0, top, 0, base, [[0, rgba(gl, .34)], [.24, rgba(gl, .1)], [.45, rgba(froid, 0)], [.68, rgba(P.ciel[1], .24)], [.86, rgba(P.ciel[2], .2)], [1, rgba(P.ciel[2], .36)]]);
      const xs = o.soleil > 0 ? [W, 0] : [0, W]; voile(xs[0], 0, xs[1], 0, [[0, rgba(or, .26)], [.5, rgba(or, 0)], [1, rgba(froid, .28)]]);
      voile(0, top, 0, base, [[0, rgba(brume, k * .8)], [.6, rgba(brume, k)], [1, rgba(brume, Math.min(1, k + .34))]]);
      /* les arêtes accrochent la lumière, de moins en moins vers le bas */
      x.lineJoin = x.lineCap = 'round'; const fil = lin(x, 0, top, 0, base, [[0, rgba('#ffffff', .85 * (1 - k))], [.45, rgba(or, .5 * (1 - k))], [.85, rgba(or, 0)]]);
      for (let n = 0; n < L.length; n += 2) { x.save(); x.filter = `blur(${4 * u}px)`; x.globalAlpha = .6; x.strokeStyle = fil; x.lineWidth = 7 * u; x.translate(o.soleil * 3 * u, 0); trace(x, L[n].p); x.stroke(); x.restore(); x.strokeStyle = fil; x.lineWidth = 1.3 * u; trace(x, L[n].p); x.stroke(); }
      x.strokeStyle = fil; x.lineWidth = 2.6 * u; trace(x, sil); x.stroke(); x.restore();
      c.drawImage(e, 0, 0); };
    /* une chaîne lointaine : une seule silhouette, claire sur la crête, fondue dans l'air vers le bas */
    const chaineLoin = (c, pts, pied, k, graine, col = om) => { const q = brise(XY(pts), graine, .14, 5), top = Math.min(...q.map(p => p[1])), base = H * pied; trace(c, q); c.lineTo(q[q.length - 1][0], base); c.lineTo(q[0][0], base); c.closePath();
      c.fillStyle = lin(c, 0, top, 0, base, [[0, air(melange(col, or, .34), k)], [.4, air(col, k)], [1, air(col, Math.min(1, k + .3))]]); c.fill(); trace(c, q); c.strokeStyle = rgba(or, .55 * (1 - k)); c.lineWidth = 1.4 * u; c.stroke(); };
    const nappe = (c, y, h, a, col = brume) => { const y0 = H * (y - h * 3.2), y1 = H * (y + h * 2.4); c.fillStyle = lin(c, 0, y0, 0, y1, [[0, rgba(col, 0)], [.3, rgba(col, a * .1)], [.55, rgba(col, a * .34)], [.75, rgba(col, a * .2)], [1, rgba(col, 0)]]); c.fillRect(0, y0, W, y1 - y0); };
    const foret = (c, pts, k, hMin, hMax, graine, pas) => { const q = brise(XY(pts), graine, .08, 4), yDe = X => { for (let i = 1; i < q.length; i++) if (q[i][0] >= X) { const [ax, ay] = q[i - 1], [bx, by] = q[i]; return ay + (by - ay) * Math.max(0, Math.min(1, (X - ax) / (bx - ax || 1))); } return q[q.length - 1][1]; };
      const col = air(sn ? melange(om, '#1d3050', .45) : s3, k); trace(c, q); c.lineTo(q[q.length - 1][0], H * lac); c.lineTo(q[0][0], H * lac); c.closePath(); c.fillStyle = col; c.fill(); const a = q[0][0] / W, z = q[q.length - 1][0] / W; if (sn) { c.fillStyle = givre(col); c.fill(); } pinede(c, yDe, a, z, hMin, hMax, col, graine, pas, sn, melange(col, snow, .16));
      for (let n = 1; n < 4; n++) { const cn = melange(col, n % 2 ? snow : '#0c1424', n % 2 ? .07 : .16); pinede(c, X => Math.min(H * lac, yDe(X) + n * hMax * u * .55), a, z, hMin, hMax * .9, cn, graine + n * 7, pas * 1.1, sn, melange(cn, snow, .14)); } };
    const glace = c => { const Y = H * lac; c.fillStyle = lin(c, 0, Y, 0, H, [[0, rgba(snow, .5)], [.35, rgba(melange(snow, om, .3), .6)], [1, rgba(melange(snow, om, .18), .78)]]); c.fillRect(0, Y, W, H - Y);
      const r = de(977); r(); r(); r(); c.save(); c.filter = `blur(${7 * u}px)`; for (let i = 0; i < 7; i++) { const y = Y + (H - Y) * r() ** 1.3, d = (y - Y) / (H - Y), x = r() * W; c.fillStyle = rgba(snow, .3); lame(c, x, y, W * (.14 + .3 * d), (3 + 9 * d) * u); } c.restore();
      c.globalCompositeOperation = 'screen'; for (const [x0, l] of [[.18, .05], [.3, .018], [.7, .08]]) { c.fillStyle = 'rgba(255,255,255,.07)'; c.beginPath(); c.moveTo(W * x0, Y); c.lineTo(W * (x0 + l), Y); c.lineTo(W * (x0 + l - .2), H); c.lineTo(W * (x0 - .2), H); c.fill(); } c.globalCompositeOperation = 'source-over'; };
    return { air, lac, XY, pic, chaineLoin, nappe, foret, glace }; };
  /* sur la glace le reflet ne tremble pas : il est flou, étiré de haut en bas, pâle */
  const reflGel = hzf => { let v = null; return { vivant: () => { const hz = Math.round(H * hzf), fond = H - hz, w = Math.ceil(W / 3), h = Math.ceil(fond / 5); if (!v || v[0].width !== w || v[0].height !== h) v = toileN(w, h); v[1].clearRect(0, 0, w, h); v[1].filter = 'blur(1.6px)'; v[1].drawImage(toile, 0, Math.max(0, hz - fond), W, Math.min(hz, fond), 0, 0, w, h); v[1].filter = 'none';
    g.save(); g.imageSmoothingQuality = 'high'; g.translate(0, hz); g.scale(1, -1); g.globalAlpha = .5; g.drawImage(v[0], 0, -fond, W, fond); g.restore(); } }; };
  const MONTS = m => { const B = MOMENTS[m], lun = B.astre.lune, hz = .6, x = .82;
    const P = { ...B, astre: { ...B.astre, x, dy: Math.max(B.astre.dy, .29) } };
    const brume = melange(P.ciel[4], P.ciel[3], .35), [roc, om, snow, s1, s2, s3] = TEINTES[m], sn = P.meteo === 'neige';
    const { air, lac, XY, pic, chaineLoin, nappe, foret, glace } = versants(P, brume, roc, om, snow, sn, s3), sa = P.astre.sans;
      const loin = c => { pic(c, { air: .5, graine: 41, pied: lac, soleil: 1,
          ciel: [[-.24, .68], [-.08, .56], [.02, .495], [.08, .525], [.14, .555], [.22, .535], [.31, .62], [.46, .745]],
          lignes: [[2, [.0, .58], [-.07, .68], [-.1, .76]], [2, [.055, .575], [.05, .66], [.025, .76]], [5, [.215, .6], [.2, .67], [.22, .76]], [5, [.265, .62], [.31, .69], [.34, .76]]],
          neige: [[-.24, .7], [-.07, .59], [-.01, .61], [.04, .54], [.09, .59], [.14, .595], [.22, .575], [.3, .66], [.46, .76]] });
        pic(c, { air: .28, graine: 43, pied: lac, soleil: 1,
          ciel: [[.6, .745], [.68, .65], [.74, .57], [.78, .58], [.84, .47], [.885, .425], [.93, .485], [.975, .465], [1.03, .52], [1.1, .5], [1.22, .6]],
          lignes: [[3, [.77, .65], [.73, .76]], [5, [.855, .52], [.82, .6], [.815, .68], [.79, .76]], [5, [.9, .5], [.89, .58], [.92, .66], [.9, .76]], [7, [.95, .55], [.98, .63], [.96, .76]], [7, [1.0, .54], [1.05, .66], [1.04, .76]], [9, [1.12, .6], [1.14, .76]]],
          neige: [[.6, .76], [.68, .67], [.75, .6], [.79, .64], [.83, .53], [.865, .585], [.9, .5], [.935, .575], [.975, .53], [1.02, .59], [1.1, .555], [1.22, .66]] }); nappe(c, .675, .05, .34); };
      const grande = c => { pic(c, { air: .02, graine: 7, pied: lac + .02, soleil: 1,
          ciel: [[-.16, .7], [.0, .6], [.09, .535], [.17, .515], [.24, .41], [.3, .395], [.37, .3], [.43, .252], [.48, .31], [.54, .322], [.61, .42], [.69, .435], [.745, .525], [.8, .57], [.87, .66], [.93, .75]],
          lignes: [[4, [.17, .5], [.065, .57], [-.035, .66], [-.1, .78]], [5, [.265, .47], [.17, .565], [.11, .67], [.01, .78]], [7, [.4, .33], [.355, .425], [.27, .5], [.25, .6], [.175, .68], [.15, .78]], [7, [.438, .37], [.395, .46], [.37, .555], [.315, .66], [.3, .78]],
            [7, [.465, .35], [.525, .43], [.495, .52], [.55, .61], [.52, .69], [.565, .78]], [9, [.58, .43], [.64, .53], [.7, .64], [.74, .78]], [11, [.73, .52], [.775, .61], [.8, .7], [.84, .78]]],
          neige: [[-.16, .72], [.0, .625], [.08, .65], [.15, .555], [.215, .6], [.27, .465], [.315, .545], [.37, .42], [.41, .53], [.455, .41], [.5, .52], [.55, .43], [.6, .55], [.665, .49], [.71, .6], [.76, .565], [.82, .66], [.93, .76]] }); nappe(c, .7, .05, .45); };
      /* les sapins aussi ont leurs dégradés : cimes touchées par la lumière, pieds profonds et plus froids */
      const teinter = (peindre, haut) => c => { const [e, x] = toileN(); peindre(x); x.globalCompositeOperation = 'source-atop'; x.fillStyle = lin(x, 0, H * haut, 0, H * lac, [[0, rgba(sn ? '#ffffff' : lun ? '#9fb4f4' : melange(P.astre.halo, P.reflet, .35), lun ? .34 : .5)], [.45, rgba(P.ciel[2], .12)], [1, rgba(P.ciel[0], sn ? .14 : .42)]]); x.fillRect(0, 0, W, H); c.drawImage(e, 0, 0); };
      const bois1 = c => { foret(c, [[-.05, .665], [.12, .69], [.28, .722], [.46, .736], [.66, .72], [.84, .695], [1.05, .67]], .34, 7, 17, 3, .42); };
      const bois2 = c => { foret(c, [[.62, .752], [.76, .728], [.9, .7], [1.06, .662]], .05, 16, 44, 9, .5); foret(c, [[-.06, .695], [.08, .718], [.2, .742], [.3, .756]], .05, 16, 40, 12, .5); };
    return scene('Les montagnes', '', 61, cielP(P, hz, x), ajoute(P, hz, [[.6, loin], [0, grande], [0, teinter(bois1, .66)], [0, teinter(bois2, .65)],
      miroir(lac, { etire: 1.05, amp: sn ? 0 : .7, f1: 4, f2: 7, fin: true, v: sn ? 0 : .8, force: .5, ride: P.reflet, teinte: [melange(P.ciel[2], om, .35), melange(P.ciel[1], s3, .45)], rides: false }),
      ...(sn ? [[0, glace], reflGel(lac), reflet(lac, x, P.reflet, sa ? 0 : .3)] : [{ vivant: fils(lac, P.reflet, x, { large: .8, force: P.force * .45, n: 110 }) }, reflet(lac, x, P.reflet, sa ? 0 : lun ? .75 : .8), houle(lac, melange(P.reflet, P.ciel[2], .4))]),
      ...(mouille(P) ? [ronds(lac)] : [])], 2, x, undefined, { eau: [.78, .99], arbres: true }), P.etoiles); };
  /* ================= les paysages d'eau : une seule ligne d'eau, tout s'y reflète ================= */
  const eaux = (m, o) => { const B = MOMENTS[m], lun = B.astre.lune, x = o.x, lac = o.lac || .665;
    const P = { ...B, astre: { ...B.astre, x, dy: Math.max(B.astre.dy, o.dy || .2) } };
    const brume = melange(P.ciel[4], P.ciel[3], .35), [roc, om, snow, s1, s2, s3] = TEINTES[m], sn = P.meteo === 'neige', sa = P.astre.sans;
    const V = versants(P, brume, roc, om, snow, sn, s3, lac);
    const nu = lun, or = nu ? '#c3d2ff' : melange(P.astre.halo, P.reflet, .3), froid = nu ? '#10163f' : melange(P.ciel[1], '#241048', .5);
    const K = { P, lac, brume, roc, om, snow, sn, lun, or, froid, ...V };
    const ligne = c => { const Y = H * lac; c.fillStyle = lin(c, 0, 0, W, 0, [[0, rgba(P.reflet, .3)], [.55, rgba(sn ? '#ffffff' : P.reflet, .85)], [1, rgba(P.reflet, .3)]]); c.fillRect(0, Y, W, 1.3 * u); };
    const fondEau = { vivant: () => { g.fillStyle = lin(g, 0, H * lac, 0, H, [[0, rgba(P.ciel[2], 0)], [.3, rgba(P.ciel[1], sn ? .08 : .2)], [1, rgba(P.ciel[0], sn ? .2 : .55)]]); g.fillRect(0, H * lac + 1.2 * u, W, H * (1 - lac)); } };
    const eau = miroir(lac, { etire: o.etire || 1.3, amp: sn ? 0 : .75, f1: 4, f2: 7, fin: true, v: sn ? 0 : .8, force: .5, ride: P.reflet, teinte: [melange(P.ciel[2], om, .2), melange(P.ciel[1], s3, .35)], rides: false });
    return scene(o.nom, '', o.graine, cielP(P, .6, x), ajoute(P, .6, [...o.plans(K), [0, ligne], eau, fondEau, ...(o.sous && !sn ? o.sous(K) : []),
      ...(sn ? [[0, V.glace], reflGel(lac), reflet(lac, x, P.reflet, sa ? 0 : .3)] : [{ vivant: fils(lac, P.reflet, x, { large: 1, force: P.force * .6, n: 200 }) }, reflet(lac, x, P.reflet, sa ? 0 : lun ? .75 : .85), houle(lac, melange(P.reflet, P.ciel[2], .4))]),
      ...(mouille(P) ? [ronds(lac)] : [])], 2, x, undefined, { eau: [.72, .98], arbres: true }), P.etoiles); };

  /* les icebergs : un seul grand iceberg blanc qui flotte, et sous l'eau sa masse turquoise, bien plus grosse */
  let houleVue = null;
  const ondule = (Y, t) => { const h = H - Y, pas = Math.max(2, Math.round(2.4 * u)); if (!houleVue || houleVue[0].width !== W || houleVue[0].height !== h) houleVue = toileN(W, h); houleVue[1].drawImage(toile, 0, Y, W, h, 0, 0, W, h);
    for (let y = 0; y < h; y += pas) { const d = y / h, dx = (Math.sin(y / (17 * u) - t * 1.5) * .7 + Math.sin(y / (6.5 * u) - t * 2.6) * .3) * (3.2 - 1.8 * d) * u; g.drawImage(houleVue[0], 0, y, W, pas, dx - 6 * u, Y + y, W + 12 * u, pas); } };
  const VALLEE = m => { const B = MOMENTS[m], lun = B.astre.lune, hz = .52, x = .84, P = { ...B, astre: { ...B.astre, x, dy: Math.max(B.astre.dy, .3) } };
    const or = lun ? '#c3d2ff' : melange(P.astre.halo, P.reflet, .3), nuit = c => lun ? melange(c, '#101a48', .38) : c;
    const blanc = nuit(melange('#ffffff', or, .12)), clair = nuit(melange('#e2f1fc', P.ciel[3], .12)), bleu = nuit(melange('#9cc4ea', P.ciel[1], .22)), creux = nuit(melange('#5c90cc', P.ciel[1], .28));
    /* l'iceberg que tout le monde connaît : une petite pointe au soleil, un immense cône sous l'eau.
       Il est peint avec le pinceau des montagnes : versants, arêtes, stries et dégradés, éclairés par l'astre */
    let img = null, cle = '';
    const mesures = () => { const BD = Math.min(W * .86, H * .4); return { Y: Math.round(H * hz), BD, HD: BD * 1.08, BW: BD * .82, HU: BD * .82 * .56 }; };
    const peindre = () => { const { Y, BW, HU, BD, HD } = mesures(), lac = Y / H;
      const glace = (roc, om, neige) => versants(P, P.ciel[3], nuit(roc), nuit(om), neige, false, om, lac);
      const monter = (V, c, large, haut, sil, lignes, o) => { const p = ([a, h]) => [.5 + a * large / W, (Y - haut * h) / H];
        V.pic(c, { air: 0, pied: lac, soleil: 1, rude: .085, ciel: sil.map(p), lignes: lignes.map(([i, ...q]) => [i, ...q.map(p)]), neige: [[-.4, 1.2], [1.4, 1.2]], ...o }); };
      /* au-dessus : la pointe */
      const [a, ca] = toileN(), VA = glace('#5c9cd4', '#2c5c9c', '#f8fcff');
      monter(VA, ca, BW, HU, [[-.51, 0], [-.44, .23], [-.38, .25], [-.3, .47], [-.245, .4], [-.2, .69], [-.15, .55], [-.03, 1], [.08, .69], [.12, .54], [.19, .7], [.245, .5], [.33, .39], [.41, .14], [.49, 0]],
        [[1, [-.4, .1], [-.42, 0]], [3, [-.3, .26], [-.33, 0]], [5, [-.21, .42], [-.2, .2], [-.22, 0]], [7, [-.06, .7], [-.085, .42], [-.06, .22], [-.1, 0]], [7, [.02, .62], [0, .35], [.06, .16], [.03, 0]], [10, [.17, .42], [.13, .22], [.17, 0]], [10, [.24, .42], [.3, .16], [.29, 0]], [12, [.37, .2], [.38, 0]]], { graine: 19, blanc: .3, rude: .045 });
      /* sous l'eau : on peint une grande montagne, puis on la retourne */
      const [b, cb] = toileN(), VB = glace('#2c9cc0', '#0c4478', '#b8f4f0');
      monter(VB, cb, BD, HD, [[-.46, 0], [-.485, .1], [-.42, .2], [-.45, .32], [-.36, .46], [-.29, .62], [-.16, .71], [-.14, .83], [-.02, 1], [.04, .86], [.13, .8], [.19, .62], [.28, .56], [.29, .41], [.41, .32], [.44, .18], [.53, .1], [.47, 0]],
        [[1, [-.38, .05], [-.3, 0]], [3, [-.3, .2], [-.24, .1], [-.2, 0]], [5, [-.2, .44], [-.19, .22], [-.1, 0]], [8, [-.07, .75], [-.11, .52], [-.04, .3], [-.06, 0]], [8, [.03, .72], [.02, .46], [.1, .24], [.06, 0]], [12, [.19, .4], [.16, .22], [.2, 0]], [14, [.3, .2], [.29, 0]], [16, [.42, .05], [.38, 0]]], { graine: 27, rude: .045 });
      cb.globalCompositeOperation = 'source-atop';
      cb.fillStyle = lin(cb, 0, Y, 0, Y - HD, [[0, rgba(lun ? '#5cc4e4' : '#7cf4e4', .42)], [.3, rgba('#2c94c0', .34)], [.65, rgba('#14548c', .6)], [1, rgba('#08264c', .88)]]); cb.fillRect(0, 0, W, Y);
      halo(cb, W * .5 + BD * .24, Y - HD * .22, BD * .5, lun ? '#90b8ff' : '#e0fff4', .34, 'source-atop');
      cb.globalCompositeOperation = 'source-over';
      const [e, c] = toileN();
      c.save(); c.translate(0, Y * 2); c.scale(1, -1); c.save(); c.filter = `blur(${14 * u}px)`; c.globalAlpha = .45; c.drawImage(b, 0, 0); c.restore(); c.drawImage(b, 0, 0); c.restore();
      c.drawImage(a, 0, 0);
      /* l'encoche que les vagues creusent au ras de l'eau */
      c.save(); c.globalCompositeOperation = 'source-atop'; c.fillStyle = lin(c, 0, Y - HU * .14, 0, Y, [[0, rgba('#5cc0dc', 0)], [1, rgba('#1c74ac', .75)]]); c.fillRect(0, Y - HU * .14, W, HU * .14); c.restore();
      return e; };
    const berg = t => { const k = W + '-' + H; if (cle !== k) { img = peindre(); cle = k; } g.drawImage(img, 0, Math.sin(t * .4) * 2.5 * u); };
    const loin = c => { for (const [px, l, h] of [[.05, .1, .011], [.94, .12, .016]]) { const Y = H * hz, X = W * px, L = W * l / 2, Hh = H * h; trace(c, [[X - L, Y], [X - L * .7, Y - Hh * .7], [X - L * .2, Y - Hh], [X + L * .35, Y - Hh * .75], [X + L, Y]]); c.closePath(); c.fillStyle = melange(blanc, P.ciel[3], .5); c.fill(); } };
    let fondMer = null, cleMer = '';
    const mer = { vivant: t => { const { Y } = mesures(), k = W + '-' + H; if (cleMer !== k) { const [e, c] = toileN(); c.fillStyle = lin(c, 0, Y, 0, H, [[0, melange('#1c7c9c', P.ciel[2], lun ? .5 : .26)], [.32, melange('#0e4878', P.ciel[1], .24)], [1, '#03112a']]); c.fillRect(0, Y, W, H - Y); fondMer = e; cleMer = k; }
      g.drawImage(fondMer, 0, 0); } };
    const dessous = { vivant: t => { const { Y } = mesures();
      g.save(); g.beginPath(); g.rect(0, Y, W, H - Y); g.clip(); berg(t); ondule(Y, t);
      g.globalCompositeOperation = 'screen'; for (let i = 0; i < 6; i++) { const X = W * ((i * .19 + .05 + Math.sin(t * .11 + i) * .03) % 1.1), l = W * (.03 + .025 * (i % 3)); g.fillStyle = lin(g, 0, Y, 0, H, [[0, rgba('#a8f4f0', .15)], [.75, rgba('#a8f4f0', 0)]]); g.beginPath(); g.moveTo(X, Y); g.lineTo(X + l, Y); g.lineTo(X + l - W * .16, H); g.lineTo(X - l - W * .16, H); g.fill(); }
      /* de petites bulles qui montent */
      const r = de(419); for (let i = 0; i < 6; i++) r(); for (let i = 0; i < 34; i++) { const q = (r() + t * (.012 + .02 * r())) % 1, bx = r() * W, s = (.7 + 1.6 * r()) * u; g.fillStyle = rgba('#d8ffff', .5 * Math.sin(Math.PI * q)); g.beginPath(); g.arc(bx + Math.sin(t + i) * 3 * u, H - (H - Y) * q, s, 0, TAU); g.fill(); }
      g.restore();
      for (const [a, ep, dec] of [[.9, 2, 0], [.35, 6, 1.6]]) { g.strokeStyle = rgba('#e8ffff', a * (lun ? .7 : 1)); g.lineWidth = ep * u; g.beginPath(); for (let X = 0; X <= W + 8; X += 8 * u) g.lineTo(X, Y + (Math.sin(X / (34 * u) + t * 1.1 + dec) + .6 * Math.sin(X / (13 * u) - t * 1.7)) * 1.5 * u); g.stroke(); } } };
    const emerge = { vivant: t => { const { Y } = mesures(); g.save(); g.beginPath(); g.rect(0, 0, W, Y + 1); g.clip(); berg(t); g.restore(); } };
    return scene('Les icebergs', '', 67, cielP(P, hz, x), [...ajoute(P, hz, [[0, loin], emerge], 2, x), mer, dessous], P.etoiles); };

  /* les mêmes réglages pour tous : la lumière du moment, l'ombre, la brume du lointain, la saison */
  const climat = (m, x, hz, dy) => { const B = MOMENTS[m], lun = B.astre.lune, P = { ...B, astre: { ...B.astre, x, dy: Math.max(B.astre.dy, dy) } };
    const brume = melange(P.ciel[4], P.ciel[3], .35), or = lun ? '#c3d2ff' : melange(P.astre.halo, P.reflet, .3), froid = lun ? '#0c1236' : melange(P.ciel[1], '#241048', .5), sn = P.meteo === 'neige';
    const teinte = (col, k = 0, nuit = .55) => melange(melange(col, lun ? '#10163f' : m === 'jour' ? col : P.ciel[2], lun ? nuit : .16), brume, k);
    return { B, P, lun, brume, or, froid, sn, teinte, hz, x }; };
  const choixSaisons = (ete, automne, printemps, hiver) => saison === 'automne' ? automne : saison === 'printemps' ? printemps : saison === 'hiver' ? hiver : ete;
  /* une colline lisse : la crête, un flanc qui prend la lumière, l'ombre au creux */
  const colline = (c, K, pts, col, k, sens = 1) => { const q = pts.map(([a, b]) => [W * a, H * b]), top = Math.min(...q.map(p => p[1])), trait = () => { c.beginPath(); c.moveTo(q[0][0], q[0][1]); for (let i = 1; i < q.length - 1; i++) c.quadraticCurveTo(q[i][0], q[i][1], (q[i][0] + q[i + 1][0]) / 2, (q[i][1] + q[i + 1][1]) / 2); c.lineTo(q[q.length - 1][0], q[q.length - 1][1]); };
    const ferme = () => { trait(); c.lineTo(q[q.length - 1][0], H + 9); c.lineTo(q[0][0], H + 9); c.closePath(); };
    /* les collines riches : chaque crête porte une ombre douce sur celle de derrière */
    if (K.riche) { c.save(); c.filter = `blur(${11 * u}px)`; c.translate(-sens * 10 * u, -13 * u); ferme(); c.fillStyle = rgba(K.teinte(melange(col, K.froid, .85), k), .5 - .3 * k); c.fill(); c.restore(); }
    ferme(); c.fillStyle = lin(c, 0, top, 0, top + H * .17, [[0, K.teinte(melange(col, K.or, .55), k, .5)], [.3, K.teinte(melange(col, K.or, .12), k)], [1, K.teinte(melange(col, K.froid, .72), k)]]); c.fill();
    c.save(); ferme(); c.clip();
    /* les sillons des champs : des lignes qui épousent la colline */
    if (k < .5) for (let j = 1; j < 16; j++) { const d = j * j * .55 + j * 4; c.save(); c.translate(sens * j * 5 * u, d * u * (1.5 - k)); trait(); c.strokeStyle = j % 2 ? rgba(K.teinte(melange(col, K.or, .6), k, .5), .26) : rgba(K.teinte(melange(col, K.froid, .7), k), .28); c.lineWidth = (2 + j * .55) * u; c.stroke(); c.restore(); }
    c.filter = `blur(${16 * u}px)`; for (let i = 1; i < q.length - 1; i += 2) { c.fillStyle = rgba(K.teinte(melange(col, K.froid, .75), k), .58); c.beginPath(); c.ellipse(q[i][0] - sens * W * .17, q[i][1] + H * .075, W * .17, H * .045, sens * .38, 0, TAU); c.fill(); c.fillStyle = rgba(K.teinte(melange(col, K.or, .66), k, .5), .5); c.beginPath(); c.ellipse(q[i][0] + sens * W * .12, q[i][1] + H * .035, W * .13, H * .024, sens * .3, 0, TAU); c.fill(); }
    /* un côté franchement au soleil, l'autre franchement à l'ombre : les couleurs restent vives */
    if (K.riche) { c.filter = 'none'; const g0 = sens > 0 ? W : 0, g1 = W - g0; c.globalCompositeOperation = 'soft-light'; c.fillStyle = lin(c, g0, 0, g1, 0, [[0, rgba('#fff2b0', 1)], [.5, rgba('#ffffff', 0)], [1, rgba('#001838', .7)]]); c.fillRect(0, top - 2, W, H - top + 2);
      c.globalCompositeOperation = 'overlay'; c.fillStyle = lin(c, 0, top, 0, top + H * .15, [[0, rgba('#fff0a0', .65 * (1 - k))], [.45, rgba('#ffffff', 0)], [1, rgba('#00204c', .4 * (1 - k))]]); c.fillRect(0, top - 2, W, H - top + 2); c.globalCompositeOperation = 'source-over'; }
    c.restore();
    trait(); c.strokeStyle = rgba(K.teinte(melange(col, K.or, .8), k, .3), .55 * (1 - k)); c.lineWidth = 1.5 * u; c.stroke(); return ferme; };
  /* le chemin : un tronçon par colline, coupé par sa propre crête, de plus en plus fin au loin */
  const TRONCONS = { 2: [[[.46, .2], [.3, .14], [.47, .09], [.39, .03]], 5, 1.4], 3: [[[.68, .34], [.9, .22], [.62, .19], [.5, .11]], 14, 4.5], 4: [[[.48, .46], [.3, .38], [.5, .32], [.66, .23]], 44, 15] };
  const chemin = (c, K, hz, i, cretes) => { const [p, l0, l1] = TRONCONS[i], G1 = [], D = [];
    for (let k = 0; k <= 40; k++) { const t = k / 40, v = 1 - t, X = W * (v * v * v * p[0][0] + 3 * v * v * t * p[1][0] + 3 * v * t * t * p[2][0] + t * t * t * p[3][0]), Y = H * (hz + v * v * v * p[0][1] + 3 * v * v * t * p[1][1] + 3 * v * t * t * p[2][1] + t * t * t * p[3][1]), l = (l1 + (l0 - l1) * v ** 1.5) * u; G1.push([X - l, Y]); D.push([X + l, Y]); }
    c.save(); cretes(); c.clip(); trace(c, [...G1, ...D.reverse()]); c.closePath();
    c.fillStyle = lin(c, 0, H * (hz + .07), 0, H, [[0, K.teinte(melange('#f6e0b8', K.or, .4), .25, .6)], [1, K.teinte(melange('#d8b898', K.froid, .3), 0, .65)]]); c.fill(); c.restore(); };
  /* un cyprès : une flamme sombre, un côté touché par le soleil */
  const cypres = (c, K, x, y, h, k = 0) => { const X = W * x, Y = H * y, Hh = H * h, l = Hh * .14, col = K.teinte(choixSaisons('#27503f', '#4a4a2c', '#2c5c48', '#3c5468'), k, .65);
    const f = (dx, coul) => { c.fillStyle = coul; c.beginPath(); c.moveTo(X, Y - Hh); c.bezierCurveTo(X + l * dx, Y - Hh * .7, X + l * 1.25 * dx, Y - Hh * .2, X, Y); c.bezierCurveTo(X - l * 1.25, Y - Hh * .2, X - l, Y - Hh * .7, X, Y - Hh); c.fill(); };
    f(1, col); c.fillStyle = K.teinte(melange(choixSaisons('#6c9c5c', '#c89c4c', '#80b86c', '#e4ecfa'), K.or, .25), k, .65); c.beginPath(); c.moveTo(X, Y - Hh); c.bezierCurveTo(X + l, Y - Hh * .7, X + l * 1.25, Y - Hh * .2, X, Y); c.bezierCurveTo(X + l * .5, Y - Hh * .25, X + l * .45, Y - Hh * .65, X, Y - Hh); c.fill(); };
  /* un bosquet : des boules d'arbres, un côté au soleil, et leur ombre couchée sur l'herbe */
  const bosquet = (c, K, x, y, r, n, k, graine) => { const h = de(graine), col = choixSaisons('#2e5c38', '#8c4424', '#3c7444', '#54688c'), jour = choixSaisons('#a8c870', '#f0b050', '#c8e088', '#f0f6ff'), sens = K.x < .5 ? -1 : 1;
    for (let i = 0; i < 6; i++) h();
    for (let i = 0; i < n; i++) { const grand = i === 1 || i === n - 1, X = W * x + (i - n / 2) * r * u * .95 + (h() - .5) * r * u * .5, Y = H * y + (h() - .5) * r * u * .5, R1 = r * u * (grand ? 1.35 + .25 * h() : .6 + .35 * h());
      c.save(); c.filter = `blur(${2.5 * u}px)`; c.fillStyle = rgba(K.teinte(melange(col, K.froid, .7), k), .45); c.beginPath(); c.ellipse(X - sens * R1 * 1.5, Y + R1 * .15, R1 * 1.9, R1 * .34, 0, 0, TAU); c.fill(); c.restore();
      c.fillStyle = lin(c, X + sens * R1, Y - R1 * 2, X - sens * R1, Y, [[0, K.teinte(melange(jour, K.or, .25), k, .55)], [.5, K.teinte(melange(col, K.or, .1), k, .6)], [1, K.teinte(melange(col, K.froid, .65), k)]]); c.beginPath(); c.ellipse(X, Y - R1 * .95, R1 * .92, R1 * 1.05, 0, 0, TAU); c.ellipse(X - R1 * .5, Y - R1 * .6, R1 * .65, R1 * .65, 0, 0, TAU); c.ellipse(X + R1 * .45, Y - R1 * 1.5, R1 * .55, R1 * .6, 0, 0, TAU); c.fill(); } };
  const lesCollines = (K, hz) => { const col = choixSaisons(['#8cae74', '#7ca45c', '#5c8c4c', '#43703c', '#2f5a34'], ['#d8a864', '#c88c48', '#b06c34', '#8c4c2c', '#6c3424'], ['#a8cc8c', '#8cc070', '#6cac58', '#4c8c48', '#386c3c'], ['#dce4f4', '#e8eefa', '#d4dcf0', '#c4cce8', '#aab4d8']);
    const L = [[[[-.1, .03], [.12, -.012], [.34, .022], [.55, -.02], [.78, .02], [1.1, -.008]], .66], [[[-.1, .03], [.18, .055], [.42, .022], [.66, .06], [.88, .03], [1.1, .05]], .46], [[[-.1, .07], [.16, .055], [.4, .11], [.7, .075], [.9, .1], [1.1, .085]], .26], [[[-.1, .16], [.2, .175], [.45, .135], [.68, .17], [.9, .13], [1.1, .15]], .1], [[[-.1, .25], [.15, .22], [.4, .26], [.65, .3], [.9, .255], [1.1, .28]], 0]];
    K = { ...K, riche: true, froid: melange(K.froid, choixSaisons('#0c4434', '#541c14', '#0e5438', '#20407c'), .62) }; return L.map(([pts, k], i) => c => { const forme = colline(c, K, pts.map(([a, b]) => [a, hz + b]), col[i], k, i % 2 ? -1 : 1);
      if (TRONCONS[i]) chemin(c, K, hz, i, forme);
      if (i === 1) { bosquet(c, K, .42, hz + .048, 4.5, 5, .4, 61); bosquet(c, K, .9, hz + .05, 4, 4, .4, 62); }
      if (i === 2) { bosquet(c, K, .14, hz + .08, 8, 5, .2, 63); bosquet(c, K, .68, hz + .086, 7, 3, .2, 64); }
      if (i === 3) bosquet(c, K, .17, hz + .182, 13, 4, .08, 65);
      if (i === 1) for (const [x, y, h] of [[.16, .05, .03], [.19, .05, .022], [.7, .055, .026]]) cypres(c, K, x, hz + y, h, .4);
      if (i === 3) for (const [x, y, h] of [[.73, .162, .085], [.79, .152, .11], [.845, .147, .07]]) cypres(c, K, x, hz + y, h, .08);
      if (i < 3) { const y = hz + [.022, .055, .1][i]; c.fillStyle = lin(c, 0, H * (y - .04), 0, H * (y + .06), [[0, rgba(K.brume, 0)], [.55, rgba(K.brume, .55 - i * .13)], [1, rgba(K.brume, 0)]]); c.fillRect(0, H * (y - .04), W, H * .1); } }); };
  const LES_COLLINES = m => { const K = climat(m, .34, .56, .1), { P, hz, x } = K;
    const nappes = { vivant: t => { g.save(); for (let i = 0; i < 3; i++) { const q = (i * .37 + t * (.006 + .003 * i)) % 1.6 - .3; g.save(); g.translate(W * q, H * (hz + .03 + i * .045)); g.scale(1, .08); halo(g, 0, 0, W * .5, K.brume, K.lun ? .14 : .28); g.restore(); } g.restore(); } };
    const l = lesCollines(K, hz);
    return scene('Les collines', '', 83, cielP(P, hz, x), ajoute(P, hz, [[.5, l[0]], [.25, l[1]], [0, l[2]], nappes, [0, l[3]], [0, l[4]], lueurP(P, hz, x)], 2, x, undefined, { sol: [.8, .99], arbres: true }), P.etoiles, grains(P, .62, 90)); };

  /* sous la mer : des récifs peints avec le pinceau des montagnes (versants, arêtes, dégradés), noyés dans le bleu,
     des rais de soleil flous qui se déplacent, le filet de lumière de la surface, des filets de bulles. Rien de dessiné au trait, aucun être animé */
  const FONDS_MARINS = { aube: ['#d8b4cc', '#4a5c9c', '#101446', '#ffdce4'], matin: ['#bce8e0', '#2884b4', '#0a2460', '#fff4dc'], jour: ['#98f4e8', '#1294bc', '#062e64', '#eefff4'], couchant: ['#f8c4ac', '#5c64a0', '#14104a', '#ffd8b0'], nuit: ['#4c78b4', '#12325c', '#02081e', '#b4d0ff'], aurore: ['#80ecbc', '#106c80', '#02162c', '#bcffdc'] };
  const SOUS_LA_MER = m => { const [haut, milieu, fond, rai] = FONDS_MARINS[m], lun = MOMENTS[m].astre.lune, B = MOMENTS[m];
    const P = { ...B, meteo: null, ciel: [haut, haut, milieu, melange(milieu, fond, .35), fond], reflet: rai, astre: { ...B.astre, halo: rai, x: .68, dy: .5 } };
    const mer = c => { c.fillStyle = lin(c, 0, 0, 0, H, [[0, haut], [.12, melange(haut, milieu, .5)], [.42, milieu], [.74, melange(milieu, fond, .66)], [1, fond]]); c.fillRect(0, 0, W, H); halo(c, W * .68, -H * .03, W * 1.05, rai, lun ? .45 : .8); };
    /* une roche : un contour doux et irrégulier, un dégradé du dessus éclairé vers l'ombre, des pans de lumière, le filet du soleil qui tombe dessus. Aucun trait */
    const roche = (c, pts, o) => { const r = de(o.graine), P2 = pts.map(([x, y]) => [W * x, H * y]), bord = [];
      for (let i = 0; i < P2.length - 1; i++) { const [a, b] = [P2[i], P2[i + 1]]; for (let j = 0; j < 12; j++) { const q = j / 12, k = Math.sin(q * Math.PI); bord.push([a[0] + (b[0] - a[0]) * q, a[1] + (b[1] - a[1]) * q - k * (9 + 8 * r()) * u * o.bosse + (r() - .5) * 4 * u]); } } bord.push(P2[P2.length - 1]);
      const ymin = Math.min(...bord.map(p => p[1])); const [e, x] = toileN(); const forme = () => { x.beginPath(); x.moveTo(bord[0][0], H + 20); for (const [X, Y] of bord) x.lineTo(X, Y); x.lineTo(bord[bord.length - 1][0], H + 20); x.closePath(); };
      const clair = melange(melange(o.roc, milieu, o.air), fond, lun ? .4 : 0), sombre = melange(melange('#0a2438', milieu, o.air * .9), fond, lun ? .55 : .12);
      forme(); x.fillStyle = lin(x, 0, ymin, 0, H, [[0, clair], [.4, melange(clair, sombre, .62)], [1, sombre]]); x.fill(); x.save(); forme(); x.clip();
      /* les pans : de grandes taches floues, claires à gauche des bosses, sombres à droite */
      x.filter = `blur(${7 * u}px)`; for (let i = 2; i < bord.length - 2; i += 6) { const [X, Y] = bord[i], l = (16 + 30 * r()) * u, h = (60 + 130 * r()) * u; x.fillStyle = lin(x, X, Y, X, Y + h, [[0, rgba(rai, (lun ? .14 : .3) * (1 - o.air * .5))], [1, rgba(rai, 0)]]); x.beginPath(); x.moveTo(X, Y - 6 * u); x.lineTo(X - l, Y + h); x.lineTo(X - l * .1, Y + h * .8); x.fill(); x.fillStyle = lin(x, X, Y, X, Y + h * 1.3, [[0, rgba('#041424', .34 * (1 - o.air))], [1, rgba('#041424', 0)]]); x.beginPath(); x.moveTo(X, Y + 8 * u); x.lineTo(X + l * 1.2, Y + h * 1.3); x.lineTo(X + l * .2, Y + h); x.fill(); }
      /* le liseré de lumière sur le dessus */
      x.filter = `blur(${3.5 * u}px)`; x.strokeStyle = rgba(rai, (lun ? .3 : .55) * (1 - o.air * .6)); x.lineWidth = 7 * u; x.beginPath(); bord.forEach(([X, Y], i) => i ? x.lineTo(X, Y + 1.5 * u) : x.moveTo(X, Y)); x.stroke(); x.restore();
      c.save(); if (o.flou) c.filter = `blur(${o.flou * u}px)`; c.drawImage(e, 0, 0); c.restore(); };
    /* les gorgones : de fines ramures en éventail, en contre-jour, posées sur la roche */
    const eventail = (c, px, py, t, teinte, graine) => { const r = de(graine), X = W * px, Y = H * py, T = H * t; const [o, x] = toileN(); x.strokeStyle = teinte; x.lineCap = 'round';
      const br = (x0, y0, l, a, e, n) => { const X1 = x0 + Math.cos(a) * l, Y1 = y0 + Math.sin(a) * l; x.lineWidth = e; x.beginPath(); x.moveTo(x0, y0); x.quadraticCurveTo(x0 + Math.cos(a + (r() - .5) * .7) * l * .55, y0 + Math.sin(a + (r() - .5) * .7) * l * .55, X1, Y1); x.stroke(); if (n) for (let i = 0; i < (r() < .45 ? 3 : 2); i++) br(X1, Y1, l * (.68 + .16 * r()), a + (r() - .5) * 1.1 + (-Math.PI / 2 - a) * .12, e * .66, n - 1); };
      for (const a of [-2.35, -1.95, -1.57, -1.2, -.8]) br(X, Y, T * (.24 + .08 * r()), a, T * .03, 5);
      x.globalCompositeOperation = 'source-atop'; x.fillStyle = lin(x, 0, Y - T, 0, Y, [[0, rgba(rai, .3)], [.6, rgba(rai, 0)], [1, rgba(fond, .6)]]); x.fillRect(0, 0, W, H);
      const bx = Math.max(0, Math.floor(X - T * 1.5)), by = Math.max(0, Math.floor(Y - T * 1.55)), bw = Math.min(W, Math.ceil(X + T * 1.5)) - bx, bh = Math.min(H, Math.ceil(Y + T * .1)) - by, [o2, x2] = toileN(bw, bh); x2.filter = `blur(${.8 * u}px)`; x2.globalAlpha = .9; x2.drawImage(o, -bx, -by); gorgones.push({ img: o2, bx, by, X, Y, ph: graine }); };
    const balance = { vivant: t => { for (const e of gorgones) { g.save(); g.translate(e.X, e.Y); g.transform(1, 0, Math.sin(t * .55 + e.ph) * .055 + Math.sin(t * 1.3 + e.ph * 2) * .014, 1, 0, 0); g.drawImage(e.img, e.bx - e.X, e.by - e.Y); g.restore(); } } };
    /* le filet de lumière de la surface, projeté sur les roches : deux mailles qui glissent l'une sur l'autre */
    let maille = null, masque = null, calque = null, cleC = '';
    const faireMaille = () => { const s = 256, [e, x] = toileN(s, s); x.strokeStyle = '#ffffff'; x.lineCap = 'round'; x.filter = 'blur(1.6px)'; for (let j = 0; j < 7; j++) for (const [a, ep] of [[.9, 2.2], [.3, 6]]) { x.globalAlpha = a; x.lineWidth = ep; x.beginPath(); for (let X = -8; X <= s + 8; X += 4) x.lineTo(X, j * s / 7 + Math.sin(X / s * TAU * 2 + j * 2.4) * 13 + Math.sin(X / s * TAU * 3 - j) * 7); x.stroke(); x.beginPath(); for (let Y = -8; Y <= s + 8; Y += 4) x.lineTo(j * s / 7 + Math.sin(Y / s * TAU * 2 + j * 1.7) * 15 + Math.sin(Y / s * TAU * 4 + j) * 6, Y); x.stroke(); } return e; };
    const filet = { vivant: t => { const k = W + '-' + H; if (cleC !== k) { maille = faireMaille(); const [m, x] = toileN(W / 3, H / 3); x.scale(1 / 3, 1 / 3); pres(x); gorgones.splice(gorgones.length / 2); masque = m; calque = toileN(W / 3, H / 3); cleC = k; } const [e, x] = calque, p = x.createPattern(maille, 'repeat'), s = u * .34;
      x.globalCompositeOperation = 'source-over'; x.clearRect(0, 0, e.width, e.height); for (const [vx, vy, ech] of [[5, 3, 1.25], [-4, 2, 1.75]]) { x.save(); x.scale(s * ech, s * ech); x.translate((t * vx) % 256, (t * vy + Math.sin(t * .4) * 9) % 256); x.fillStyle = p; x.globalAlpha = .55; x.fillRect(-256, -256, e.width / (s * ech) + 512, e.height / (s * ech) + 512); x.restore(); }
      x.globalAlpha = 1; x.globalCompositeOperation = 'destination-in'; x.drawImage(masque, 0, 0); x.globalCompositeOperation = 'destination-in'; x.fillStyle = lin(x, 0, e.height * .55, 0, e.height, [[0, 'rgba(0,0,0,1)'], [1, 'rgba(0,0,0,.25)']]); x.fillRect(0, 0, e.width, e.height);
      g.save(); g.globalCompositeOperation = 'screen'; g.globalAlpha = lun ? .11 : .22; g.drawImage(e, 0, 0, e.width * 3, e.height * 3); g.restore(); } };
    const gorgones = [];
    const teinte = col => melange(melange(col, milieu, .42), fond, lun ? .5 : .08);
    const lointain = c => { roche(c, [[-.1, .7], [.04, .55], [.15, .6], [.24, .7], [.36, .76], [.46, .86], [.6, .98]], { air: .66, roc: '#2c6c84', graine: 51, bosse: 1, flou: 1.4 });
      roche(c, [[.44, .98], [.58, .82], [.68, .74], [.76, .6], [.87, .5], [.95, .57], [1.12, .52]], { air: .6, roc: '#2c6c84', graine: 57, bosse: 1.1, flou: 1.2 }); };
    const pres = c => { eventail(c, .1, .815, .13, teinte('#a44c74'), 5); eventail(c, .9, .668, .19, teinte('#c06c50'), 9);
      roche(c, [[-.1, .8], [.05, .775], [.14, .82], [.23, .875], [.35, .9], [.45, .95], [.54, 1.02]], { air: .16, roc: '#3c9494', graine: 61, bosse: 1.2, flou: .25 });
      roche(c, [[.46, 1.02], [.58, .91], [.69, .86], [.78, .74], [.89, .65], [1.0, .69], [1.1, .64]], { air: .16, roc: '#3c9494', graine: 67, bosse: 1.2, flou: .25 });
      eventail(c, .3, .87, .07, teinte('#8864a4'), 13); eventail(c, .73, .88, .085, teinte('#a44c74'), 17);
      roche(c, [[-.1, .92], [.08, .89], [.2, .93], [.3, 1.02]], { air: 0, roc: '#1c5c68', graine: 71, bosse: 1.3, flou: .8 });
      roche(c, [[.7, 1.02], [.83, .92], [.95, .87], [1.1, .89]], { air: 0, roc: '#1c5c68', graine: 73, bosse: 1.3, flou: .8 }); };
    /* les rais : peints une fois, très flous, puis deux nappes qui glissent l'une sur l'autre */
    let rais = null, cle = '';
    const peindreRais = graine => { const [e, x] = toileN(W, H), r = de(graine); for (let i = 0; i < 6; i++) r(); x.filter = `blur(${9 * u}px)`; for (let i = 0; i < 11; i++) { const X = W * (r() * 1.3), l = W * (.008 + .035 * r() ** 2), long = H * (.45 + .45 * r()); x.fillStyle = lin(x, X, 0, X - long * .28, long, [[0, rgba(rai, .34 + .3 * r())], [.45, rgba(rai, .14)], [1, rgba(rai, 0)]]); x.beginPath(); x.moveTo(X - l, -20); x.lineTo(X + l, -20); x.lineTo(X + l * 3.4 - long * .34, long); x.lineTo(X - l * 3.4 - long * .34, long); x.fill(); } return e; };
    const lumiere = { vivant: t => { const k = W + '-' + H; if (cle !== k) { cle = k; rais = [peindreRais(71), peindreRais(137)]; }
      g.save(); g.globalCompositeOperation = 'screen'; rais.forEach((e, i) => { g.globalAlpha = (lun ? .34 : .62) * (.7 + .3 * Math.sin(t * .21 + i * 2.4)); g.drawImage(e, Math.sin(t * .055 * (i ? -1 : 1.3) + i) * W * .07 - W * .1, 0, W * 1.2, H); }); g.globalAlpha = 1;
      /* le filet de lumière sous la surface : des mailles qui se déforment lentement */
      g.lineCap = 'round'; for (let j = 0; j < 7; j++) { const y = H * (.008 + j * j * .0024 + j * .006), a = (lun ? .18 : .42) * (1 - j / 7); g.strokeStyle = rgba(rai, a); g.lineWidth = (.9 + j * .4) * u; g.beginPath(); for (let X = -10; X <= W + 10; X += 6 * u) g.lineTo(X, y + (Math.sin(X / ((19 + j * 5) * u) + t * .7 + j * 2.1) * Math.sin(X / ((47 + j * 7) * u) - t * .43 + j)) * (3 + j * 1.5) * u); g.stroke(); }
      g.restore(); } };
    /* des filets de bulles : fines, en grappes, plus claires sur le dessus ; et la poussière de mer */
    const bulles = { vivant: t => { g.save(); for (const [px, y0, v, n, g0] of [[.17, .72, .045, 26, 1], [.84, .68, .038, 22, 2], [.61, .92, .052, 16, 3]]) for (let i = 0; i < n; i++) { const h1 = (i * .618 + g0 * .31) % 1, h2 = (i * .377 + g0 * .17) % 1, q = (t * v * (.85 + .3 * h2) + i / n + h1 * .05) % 1, s = (.8 + 4.2 * h1 ** 3) * u * (.7 + .5 * q), X = W * px + Math.sin(t * 1.3 + i * 2.3 + q * 7) * (2 + 11 * q) * u + (h2 - .5) * 34 * u * q, Y = H * y0 * (1 - q), a = Math.min(1, q * 9) * Math.min(1, (1 - q) * 4) * (lun ? .7 : 1);
        g.fillStyle = lin(g, X, Y - s, X, Y + s, [[0, rgba('#ffffff', .6 * a)], [.45, rgba(rai, .08 * a)], [1, rgba(rai, .4 * a)]]); g.beginPath(); g.ellipse(X, Y, s * (1 + .08 * Math.sin(t * 5 + i)), s, 0, 0, TAU); g.fill(); g.strokeStyle = rgba(rai, .45 * a); g.lineWidth = .7 * u; g.stroke(); }
      for (let i = 0; i < 8; i++) { const h1 = (i * .618 + .13) % 1, q = (t * (.028 + .012 * h1) + h1) % 1, s = (4 + 5 * h1) * u, X = W * ((i * .377 + .08) % 1) + Math.sin(t * .9 + i * 2) * 16 * u, Y = H * (1.04 - 1.1 * q), a = Math.min(1, q * 5) * Math.min(1, (1 - q) * 5) * (lun ? .6 : .95), ecr = .1 * Math.sin(t * 4.2 + i * 3); g.strokeStyle = rgba(rai, .6 * a); g.lineWidth = 1.1 * u; g.beginPath(); g.ellipse(X, Y, s * (1 + ecr), s * (1 - ecr), 0, 0, TAU); g.stroke(); g.fillStyle = rgba(rai, .1 * a); g.fill(); g.fillStyle = rgba('#ffffff', .85 * a); g.beginPath(); g.ellipse(X - s * .38, Y - s * .42, s * .26, s * .15, -.7, 0, TAU); g.fill(); g.strokeStyle = rgba('#ffffff', .35 * a); g.beginPath(); g.arc(X, Y, s * .72, .35, 1.35); g.stroke(); }
      for (let i = 0; i < 70; i++) { const h1 = (i * .618) % 1, h2 = (i * .377) % 1, X = W * ((h1 + t * .003 * (1 + h2)) % 1), Y = H * ((h2 + .02 * Math.sin(t * .3 + i)) % 1); g.fillStyle = rgba(rai, .06 + .2 * Math.max(0, Math.sin(t * .7 + i * 1.7)) ** 2); g.beginPath(); g.arc(X, Y, (.5 + 1.1 * h1 * h2) * u, 0, TAU); g.fill(); } g.restore(); } };
    /* les algues : de longs rubans sombres et souples, au tout bord */
    const algues = { vivant: t => { g.save(); g.lineCap = 'round'; for (const [px, h, e, ph] of [[.005, .42, 9, 0], [.05, .3, 6, 2.1], [.095, .19, 5, 4], [.995, .46, 10, 1.2], [.945, .31, 7, 3.3], [.9, .18, 5, 5.1]]) { const pts = []; for (let i = 0; i <= 20; i++) { const q = i / 20; pts.push([W * px + Math.sin(t * .5 + ph + q * 4.2) * q * 20 * u + (px < .5 ? 1 : -1) * q * q * 22 * u, H * (1 - h * q)]); }
        const larg = i => e * u * (1 - (i / 20) ** 2) * (.65 + .35 * Math.abs(Math.sin(i * .7 + ph + t * .4))) + .6 * u;
        trace(g, [...pts.map(([x, y], i) => [x - larg(i), y]), ...pts.map(([x, y], i) => [x + larg(i), y]).reverse()]); g.closePath(); g.fillStyle = lin(g, 0, H * (1 - h), 0, H, [[0, melange(melange('#4cb490', milieu, .45), fond, lun ? .5 : 0)], [1, melange('#0c3440', fond, .5)]]); g.fill(); trace(g, pts); g.strokeStyle = rgba(rai, .16); g.lineWidth = 1.2 * u; g.stroke(); } g.restore(); } };
    return scene('Sous la mer', '', 149, mer, [[.4, lointain], lumiere, [0, pres], balance, filet, algues, bulles], 0); };

  /* les grands nuages sur la mer : des tours de nuages posées au bout d'une eau calme, qui les double */
  const monceau = (L, Hh, graine, clair, ombre, sens, penche) => { const [e, c] = toileN(L, Hh * 1.12), r = de(graine * 97 + 11), base = Hh * 1.08; for (let i = 0; i < 6; i++) r();
    /* cinq étages, du sommet (au fond) jusqu'au pied (devant) : chacun est une forme à boules, claire en haut, bleutée dessous */
    const ETAGES = [[.98, .34, penche], [.83, .52, penche * .5 - .1], [.65, .64, -penche * .5 + .11], [.45, .8, -.08], [.26, .94, .02]];
    ETAGES.forEach(([h, larg, dec], k) => { const boules = [], w = L * larg * .84, cx = L * (.5 + dec * .42), R0 = Math.min(Hh * (.085 + .012 * k), L * .1), n = Math.max(5, Math.round(w / (R0 * .8)));
      for (let i = 0; i < n; i++) { const m = (i + .5) / n - .5, env = 1 - (2 * m) ** 2, rr = R0 * (.55 + .5 * env) * (.6 + .85 * r()); boules.push([cx + m * (w - R0), base - Hh * h * (.62 + .3 * env) + rr * .35 + (r() - .5) * R0 * 1.1, rr]); }
      /* les flancs descendent en boules, jamais en ligne droite */
      for (const [bx, by, br] of [boules[0], boules[n - 1]]) { const d = bx < cx ? -1 : 1; let Y = by + br * .8, q = br; while (Y < base) { boules.push([bx + d * (r() - .35) * q, Y, q]); q *= .9 + .25 * r(); Y += q * .8; } }
      for (const [bx, by, br] of boules.slice()) for (let j = 0; j < 3; j++) { const a = -Math.PI * (.18 + .64 * r()); boules.push([bx + Math.cos(a) * br * .86, by + Math.sin(a) * br * .86, br * (.24 + .2 * r())]); }
      const forme = () => { c.beginPath(); for (const [bx, by, br] of boules) { c.moveTo(bx + br, by); c.arc(bx, by, br, 0, TAU); } c.moveTo(cx - w / 2, base); for (const [bx, by] of boules.slice(0, n)) c.lineTo(bx, by); c.lineTo(cx + w / 2, base); c.closePath(); };
      const haut = Math.min(...boules.map(b => b[1] - b[2]));
      c.save(); c.filter = `blur(${1.4 * u}px)`; forme(); c.fillStyle = clair; c.fill(); c.restore();
      c.save(); forme(); c.clip(); c.filter = `blur(${R0 * .22}px)`; c.translate(-sens * R0 * .22, R0 * .5); forme(); c.fillStyle = lin(c, 0, haut, 0, base, [[0, melange(clair, ombre, .2)], [.42, melange(clair, ombre, .66)], [.75, ombre], [1, melange(ombre, clair, .35)]]); c.fill(); c.restore();
      /* chaque boule du bord prend la lumière sur son épaule */
      const [li, lx] = toileN(L, Hh * 1.12), trait = (dx, dy) => { lx.beginPath(); for (const [bx, by, br] of boules) { lx.moveTo(bx + dx + br, by + dy); lx.arc(bx + dx, by + dy, br, 0, TAU); } lx.fill(); };
      lx.fillStyle = melange(clair, '#ffffff', .6); trait(0, 0); lx.globalCompositeOperation = 'destination-out'; lx.filter = `blur(${2.5 * u}px)`; trait(-sens * 5 * u, 7 * u); lx.filter = 'none'; lx.fillStyle = lin(lx, 0, base - Hh * .42, 0, base - Hh * .18, [[0, 'rgba(0,0,0,0)'], [1, 'rgba(0,0,0,1)']]); lx.fillRect(0, base - Hh * .42, L, Hh);
      c.save(); forme(); c.clip(); c.drawImage(li, 0, 0); c.restore();
      c.save(); forme(); c.clip(); for (const [bx, by, br] of boules) halo(c, bx + sens * br * .3, by - br * .4, br * 1.25, clair, .42, 'source-over'); c.restore(); });
    c.globalCompositeOperation = 'destination-out'; c.fillStyle = lin(c, 0, base - Hh * .2, 0, base + Hh * .02, [[0, 'rgba(0,0,0,0)'], [1, 'rgba(0,0,0,.9)']]); c.fillRect(0, base - Hh * .2, L, Hh); c.globalCompositeOperation = 'source-over';
    return e; };
  const GRANDS_NUAGES = m => { const K = climat(m, .16, .68, .34), { P, hz, x, brume, lun } = K;
    const calme = lun, clair = calme ? melange('#8ea4d4', P.ciel[3], .3) : melange(P.nuage[1], P.astre.halo, .45), ombre = calme ? melange(P.ciel[2], P.ciel[0], .45) : melange(melange(P.ciel[1], P.nuage[0], .3), P.ombre[1], .3);
    const sens = x < .5 ? -1 : 1;
    let tours = null, petits = [], cle = '';
    const nuages = { vivant: t => { const k = W + '-' + H; if (cle !== k) { const Y = H * hz, voile = c => melange(c, brume, .4);
          tours = [[.07, H * .2, W * .66, voile(clair), voile(ombre), 12, .1, .35], [.68, Math.min(H * .47, W * 1.25), W * 1.04, clair, ombre, 5, -.16, 1]].map(([px, h, l, cl, om, g0, penche, v]) => ({ px, v, img: monceau(l, h, g0, cl, om, sens, penche), h, l }));
          petits = [[.2, .34, .2, 6, 3, .7], [.75, .41, .26, 9.5, 8, .85], [.45, .47, .22, 15, 12, .9], [.95, .29, .15, 4, 5, .6]].map(([px, dy, l, v, g1, a], i) => ({ px, dy, v, a, img: monceau(W * l, W * l * .34, g1 + 30 + i, melange(clair, '#ffffff', lun ? .08 : .3), melange(ombre, clair, .6), sens, 0) })); cle = k; }
        for (const o of petits) { const tour = W + o.img.width, X = (((o.px * W + t * o.v * u + o.img.width) % tour) + tour) % tour - o.img.width; g.globalAlpha = o.a * (lun ? .6 : .92); g.drawImage(o.img, X, H * (hz - o.dy) - o.img.height + Math.sin(t * .3 + o.px * 9) * 2 * u); } g.globalAlpha = 1;
        const Y = H * hz; tours.forEach((o, i) => { const s = 1 + .028 * Math.sin(t * .16 + i * 2.6), L = o.img.width * (1 + .018 * Math.sin(t * .21 + i)), h = o.img.height * s, X = W * o.px + Math.sin(t * (i ? .045 : .07) + i * 2) * W * (i ? .075 : .14); g.drawImage(o.img, X - o.l / 2 - (L - o.img.width) / 2, Y - o.h * 1.08 * s, L, h); });
        /* des rayons doux qui tombent de derrière la grande tour */
        if (!lun) { g.save(); g.globalCompositeOperation = 'screen'; const X = W * x, Ya = H * (hz - P.astre.dy); for (let i = 0; i < 7; i++) { const a = .25 + i * .42 + Math.sin(t * .09 + i * 2) * .06, l = S() * 1.5, e = .045 + .025 * (i % 3); g.fillStyle = lin(g, X, Ya, X + Math.cos(a) * l, Ya + Math.sin(a) * l, [[0, rgba(P.astre.halo, .13)], [1, rgba(P.astre.halo, 0)]]); g.beginPath(); g.moveTo(X, Ya); g.lineTo(X + Math.cos(a - e) * l, Ya + Math.sin(a - e) * l); g.lineTo(X + Math.cos(a + e) * l, Ya + Math.sin(a + e) * l); g.fill(); } g.restore(); } } };
    const ligne = c => { c.fillStyle = lin(c, 0, 0, W, 0, [[0, rgba(P.reflet, .2)], [x, rgba('#ffffff', .8)], [1, rgba(P.reflet, .2)]]); c.fillRect(0, H * hz - .6 * u, W, 1.3 * u); };
    return scene('Les grands nuages', '', 131, cielP(P, hz, x), ajoute(P, hz, [nuages,
      miroir(hz, { etire: 1.05, amp: 1.1, f1: 6, f2: 12, v: .7, force: .4, ride: P.reflet, teinte: [melange(P.ciel[3], P.ciel[2], .5), melange(P.ciel[1], P.ciel[0], .4)], rides: true, chemin: [x, .05] }),
      [0, ligne], lueurP(P, hz, x)], 2, x), P.etoiles, grains(P, .68, 90)); };

  /* une étoile filante comme on la voit : moins d'une seconde, un trait très fin qui s'étire, s'illumine puis s'éteint, et sa trace qui disparaît aussitôt */
  const etoileNaturelle = (t, periode, graine, bas, force) => { const tt = t + graine * 2.37, k = Math.floor(tt / periode), r = de(k * 131 + graine * 17 + 5); for (let i = 0; i < 6; i++) r();
    const age = tt - k * periode - r() * periode * .5, dur = .42 + .5 * r(), reste = .45; if (age < 0 || age > dur + reste) return;
    const sens = r() < .5 ? -1 : 1, a = .22 + .85 * r(), l = S() * (.22 + .42 * r() * r() + .1 * r()), dx = sens * Math.cos(a), dy = Math.sin(a), x0 = W * (sens > 0 ? .06 + .6 * r() : .94 - .6 * r()), y0 = H * .02 + r() * Math.max(0, bas - H * .02 - l * dy), vif = (.55 + .45 * r());
    const p = Math.min(1, age / dur), tete = l * p, apres = Math.max(0, (age - dur) / reste), queue = Math.max(0, tete - l * .5 * Math.sin(Math.PI * Math.min(.85, p * .9 + .08))) + apres * l * .3;
    const eclat = force * vif * (p < 1 ? Math.sin(Math.PI * (.08 + .87 * p)) ** .8 : 0), trace = force * vif * (1 - apres) ** 2 * Math.min(1, p * 2);
    const pt = d => [x0 + dx * d, y0 + dy * d];
    const fuseau = (d0, d1, e, al, col) => { if (d1 - d0 < 2 || al <= .01) return; const [X0, Y0] = pt(d0), [X1, Y1] = pt(d1), [Xm, Ym] = pt(d0 + (d1 - d0) * .8), nx = -dy * e * u / 2, ny = dx * e * u / 2; g.fillStyle = lin(g, X0, Y0, X1 + .01, Y1 + .01, [[0, rgba(col, 0)], [.6, rgba(col, al * .55)], [.9, rgba(col, al)], [1, rgba(col, 0)]]); g.beginPath(); g.moveTo(X0, Y0); g.quadraticCurveTo(Xm + nx, Ym + ny, X1, Y1); g.quadraticCurveTo(Xm - nx, Ym - ny, X0, Y0); g.fill(); };
    g.save(); g.globalCompositeOperation = 'lighter';
    fuseau(Math.max(0, tete - l * .8), tete, 1.5, .3 * trace, '#a8c4ff');
    fuseau(queue, tete, 7, .16 * eclat, '#8cb0ff'); fuseau(queue, tete, 2.5, eclat, '#f2f7ff');
    if (eclat > .05) { const [X, Y] = pt(tete - 2 * u); halo(g, X, Y, 7 * u, '#dce8ff', .6 * eclat); }
    g.restore(); };
  const filantes = (t, lieu, m) => { const P = MOMENTS[m], force = P.astre.lune ? 1 : .7, ymax = { vallee: .24, volcan: .22, monts: .26, collines: .45, miroir: .45 }[lieu] || .36;
    [[2.9, 1], [4.7, 2], [7.9, 3]].forEach(([p, n]) => etoileNaturelle(t, p, n, H * ymax, force * (n === 3 ? 1.15 : 1))); };

  /* les bateaux en plus : les mêmes voiliers, posés sur les autres eaux. [départ, ligne d'eau, taille, modèle, vitesse, brume] */
  const FLOTTES = { monts: [[.3, .815, .075, 'sloop', .003, 0], [.74, .768, .042, 'boutre', -.0018, .2]], volcan: [[.26, .8, .075, 'boutre', .0028, 0], [.76, .742, .042, 'sloop', -.0017, .2]], vallee: [[.09, .527, .07, 'sloop', .0016, .1], [.9, .523, .045, 'goelette', -.0012, .25]], plage: [[.24, .652, .06, 'sloop', .004, .15], [.74, .632, .034, 'goelette', -.002, .35], [.52, .624, .018, 'boutre', .0012, .5]],
    mer: [[.24, .81, .13, 'sloop', .005, 0], [.72, .738, .068, 'goelette', -.003, .2], [.5, .713, .034, 'boutre', .0018, .45]],
    miroir: [[.22, .77, .12, 'boutre', .0035, 0], [.72, .675, .058, 'sloop', -.0022, .2], [.46, .651, .028, 'goelette', .0014, .45]],
    grandnuages: [[.3, .815, .13, 'sloop', .0045, 0], [.78, .73, .062, 'boutre', -.0026, .22], [.55, .694, .03, 'goelette', .0015, .45]] };

  /* les montgolfières : de vraies formes, des fuseaux de couleur ; elles prennent la lumière du ciel où elles volent */
  const ballon = (K, couleurs, k, amb, cote) => { const s = 200, [e, x] = toileN(s, s * 1.5), mi = s / 2, R0 = s * .44, col = v => K.teinte(v, k, .45);
    const corps = f => { x.beginPath(); x.moveTo(mi, 6); x.bezierCurveTo(mi + R0 * 1.3 * f, 6, mi + R0 * 1.2 * f, s * .66, mi + s * .09 * f, s * 1.04); x.lineTo(mi - s * .09 * f, s * 1.04); x.bezierCurveTo(mi - R0 * 1.2 * f, s * .66, mi - R0 * 1.3 * f, 6, mi, 6); x.closePath(); };
    [1, .82, .56, .22].forEach((f, i) => { corps(f); x.fillStyle = col(couleurs[i % 2]); x.fill(); });
    x.save(); corps(1); x.clip(); x.fillStyle = lin(x, 0, 0, s, s, [[0, rgba(col(K.or), .5)], [.45, rgba(col(K.or), 0)], [1, rgba(K.froid, .62)]]); x.fillRect(0, 0, s, s * 1.1);
    x.fillStyle = col(couleurs[2]); x.beginPath(); x.moveTo(0, s * .46); x.quadraticCurveTo(mi, s * .55, s, s * .46); x.lineTo(s, s * .56); x.quadraticCurveTo(mi, s * .65, 0, s * .56); x.globalAlpha = .9; x.fill(); x.globalAlpha = 1;
    if (K.lun) { const d = x.createRadialGradient(mi, s * .96, 0, mi, s * .96, s * .7); d.addColorStop(0, 'rgba(255,200,110,.95)'); d.addColorStop(1, 'rgba(255,140,60,0)'); x.globalCompositeOperation = 'lighter'; x.fillStyle = d; x.fillRect(0, 0, s, s * 1.1); x.globalCompositeOperation = 'source-over'; } x.restore();
    x.strokeStyle = col('#5c3c44'); x.lineWidth = 1.6; for (const d of [-1, -.35, .35, 1]) { x.beginPath(); x.moveTo(mi + d * s * .085, s * 1.04); x.lineTo(mi + d * s * .06, s * 1.2); x.stroke(); }
    x.fillStyle = col('#8c5c3c'); x.fillRect(mi - s * .07, s * 1.2, s * .14, s * .1); x.fillStyle = col('#5c3824'); x.fillRect(mi - s * .078, s * 1.2, s * .156, s * .022);
    /* l'air du lieu : la couleur du ciel voile la toile, le côté de l'astre reste chaud */
    x.globalCompositeOperation = 'source-atop'; x.fillStyle = rgba(amb, Math.min(.72, .28 + .5 * k + (K.lun ? .12 : 0))); x.fillRect(0, 0, s, s * 1.5);
    const X0 = cote > 0 ? s : 0; x.fillStyle = lin(x, X0, s * .2, s - X0, s * .8, [[0, rgba(K.or, .5 * (1 - k))], [.38, rgba(K.or, 0)], [.62, rgba(amb, 0)], [1, rgba(melange(amb, '#080820', .55), .6)]]); x.fillRect(0, 0, s, s * 1.5);
    x.globalCompositeOperation = 'source-over'; return e; };
  let nacelles = null, cleB = '';
  const montgolfieres = (t, m, lieu) => { const K = climat(m, .7, .66, .12);
    const jeux = [['#e8605c', '#ffd8a0', '#8c3c6c'], ['#3c8cb4', '#f4f0e4', '#f0a848'], ['#f0a040', '#fbe8c4', '#c84c54'], ['#7c5cac', '#f4c4d4', '#4c9c9c']];
    const vol = [[.2, .4, .21, 0, 0], [.8, .3, .15, 1, .12], [.58, .47, .085, 2, .3], [.08, .24, .065, 3, .4], [.41, .5, .045, 0, .5]], id = [W, H, m, saison, lieu, temps, nuees].join('/');
    /* la couleur de l'air à l'endroit de chaque ballon, lue une fois sur le paysage */
    if (cleB !== id) { const cote = { plage: -1, monts: -1, collines: -1, miroir: 1, voiliers: -1, grandnuages: -1 }[lieu] || 1;
      nacelles = vol.map(([bx, by, t0, j, k]) => { const d = g.getImageData(Math.max(0, Math.min(W - 9, Math.round(W * bx + S() * t0 * .6))), Math.round(H * by), 8, 8).data; let R1 = 0, V = 0, B = 0; for (let q = 0; q < d.length; q += 4) { R1 += d[q]; V += d[q + 1]; B += d[q + 2]; }
        const n = d.length / 4, hex = v => Math.round(v / n).toString(16).padStart(2, '0'); return ballon(K, jeux[j], k, '#' + hex(R1) + hex(V) + hex(B), cote); }); cleB = id; }
    for (let i = vol.length - 1; i >= 0; i--) { const [bx, by, t0] = vol[i], w = S() * t0, X = W * bx + Math.sin(t * .05 + i * 2) * 16 * u, Y = H * by + Math.sin(t * .11 + i * 1.7) * 11 * u; g.drawImage(nacelles[i], X - w / 2, Y - w * .6, w, w * 1.5);
      if (K.lun) halo(g, X, Y, w * .9, '#ffb060', .14 + .08 * Math.sin(t * 2.2 + i * 3)); } };

  /* le grand volcan : roche sombre sans neige, la lave qui coule, le panache en boules nettes */
  const LE_VOLCAN = m => eaux(m, { nom: 'Le volcan', graine: 93, x: .84, dy: .27, etire: 1.05, lac: .69,
    plans: K => { const { P, lac, brume, or, froid, sn, lun, roc, om, snow } = K;
      const V = versants(P, brume, melange(roc, '#3c1c28', .55), melange(om, '#120814', .55), snow, sn, '#140c1c', lac);
      const mont = c => V.pic(c, { nu: true, air: .03, graine: 33, pied: lac, soleil: 1, rude: .022,
        ciel: [[-.22, .692], [.01, .668], [.17, .622], [.28, .556], [.36, .478], [.418, .398], [.452, .338], [.478, .35], [.515, .357], [.552, .347], [.578, .334], [.615, .396], [.675, .478], [.76, .556], [.87, .622], [1.02, .668], [1.22, .692]],
        lignes: [[4, [.29, .555], [.2, .63], [.11, .7]], [5, [.39, .48], [.34, .58], [.29, .7]], [6, [.445, .45], [.43, .57], [.41, .7]], [8, [.525, .46], [.535, .58], [.55, .7]], [10, [.6, .45], [.64, .57], [.7, .7]], [12, [.72, .56], [.8, .63], [.89, .7]]] });
      /* les coulées : des rubans de lave qui s'affinent en descendant */
      const COULEES = [[[.483, .352], [.47, .43], [.39, .49], [.36, .61], 9], [[.515, .357], [.54, .45], [.49, .53], [.535, .65], 11], [[.548, .35], [.57, .43], [.66, .49], [.655, .58], 7]];
      const point = (l, q) => { const v = 1 - q; return [0, 1].map(i => (i ? H : W) * (v * v * v * l[0][i] + 3 * v * v * q * l[1][i] + 3 * v * q * q * l[2][i] + q * q * q * l[3][i])); };
      const ruban = (c, l, e, col) => { const G = [], D = []; for (let k = 0; k <= 30; k++) { const q = k / 30, [X, Y] = point(l, q), w = e * u * (1 - q * .85) * (1 + .18 * Math.sin(k * 1.3)); const z = Math.sin(q * 17 + l[3][0] * 40) * 4 * u * q; G.push([X + z - w / 2, Y]); D.push([X + z + w / 2, Y]); } trace(c, [...G, ...D.reverse()]); c.closePath(); c.fillStyle = col; c.fill(); };
      const lave = c => { for (const l of COULEES) { c.save(); c.filter = `blur(${7 * u}px)`; ruban(c, l, l[4] * 2.4, rgba('#ff4818', .75)); c.restore(); ruban(c, l, l[4], lin(c, 0, H * .35, 0, H * .65, [[0, '#ffb040'], [1, '#e83418']])); ruban(c, l, l[4] * .4, lin(c, 0, H * .35, 0, H * .65, [[0, '#fff0a8'], [1, '#ff8030']])); } };
      const cratere = c => { const p = (x, y) => [W * x, H * y], bouche = () => { c.beginPath(); c.moveTo(...p(.452, .338)); c.quadraticCurveTo(...p(.515, .322), ...p(.578, .334)); c.lineTo(...p(.552, .347)); c.quadraticCurveTo(...p(.515, .366), ...p(.478, .35)); c.closePath(); };
        bouche(); c.fillStyle = lin(c, 0, H * .328, 0, H * .36, [[0, '#240810'], [.55, '#8c2418'], [1, '#ffb040']]); c.fill(); };
      const feu = { vivant: t => { g.save(); g.globalCompositeOperation = 'screen'; g.translate(W * .515, H * .34); g.scale(1, .7); halo(g, 0, 0, S() * .2, '#ff7030', .7 + .15 * Math.sin(t * 1.7)); g.restore();
        g.save(); for (const [n, l] of COULEES.entries()) for (let j = 0; j < 3; j++) { const q = (t * .07 + j / 3 + n * .21) % 1, [X, Y] = point(l, q); halo(g, X, Y, (13 - 8 * q) * u, '#ffd060', .85 * Math.sin(Math.PI * q)); }
        const r = de(733); for (let i = 0; i < 6; i++) r(); for (let i = 0; i < (eruption ? 46 : 9); i++) { const q = (r() + t * (.12 + .14 * r())) % 1, cote = r() - .5, X = W * .515 + cote * W * .4 * q + Math.sin(t * 1.3 + i) * 6 * u, Y = H * .345 - H * .19 * q * (.5 + .5 * r()), s = (4 - 2.6 * q) * u; g.fillStyle = rgba('#ff7020', .3 * (1 - q)); g.beginPath(); g.arc(X, Y, s * 2.6, 0, TAU); g.fill(); g.fillStyle = rgba(q < .35 ? '#fff0a8' : '#ffb040', 1 - q * q); g.beginPath(); g.arc(X, Y, s, 0, TAU); g.fill(); }
        /* les blocs de lave lancés par le cratère, qui retombent sur les flancs */
        g.lineCap = 'round'; for (let i = 0; i < (eruption ? 7 : 0); i++) { const q = (t * (.16 + .018 * i) + i * .379) % 1, d = (i % 2 ? 1 : -1) * (.07 + .04 * (i % 4)), haut = .07 + .022 * ((i * 3) % 5), ou = s2 => [W * (.515 + d * s2 * 1.5), H * (.344 - 4 * haut * s2 * (1 - s2) + .09 * s2 * s2)];
          for (let j = 9; j >= 0; j--) { const s2 = q - j * .012; if (s2 < 0) continue; const [X, Y] = ou(s2); g.strokeStyle = rgba(j < 2 ? '#fff0b0' : '#ff7828', (1 - j / 10) * Math.min(1, (1 - q) * 4)); g.lineWidth = (6 - j * .5) * u; g.beginPath(); g.moveTo(X, Y); g.lineTo(...ou(Math.max(0, s2 - .012))); g.stroke(); } const [X, Y] = ou(q); halo(g, X, Y, 20 * u, '#ff8030', .6 * Math.min(1, (1 - q) * 4)); } g.restore(); } };
      /* le panache : des boules nettes, éclairées d'en haut, orangées par la lave au départ */
      let toileF = null, vuF = -9;
      const fume = { vivant: t => { if (!toileF || toileF[0].width !== Math.ceil(W / 3) || toileF[0].height !== Math.ceil(H * .36 / 1.5)) { toileF = toileN(W / 3, H * .36 / 1.5); toileF[1].scale(1 / 3, 1 / 3); vuF = -9; } const [e, x] = toileF; if (Math.abs(t - vuF) < .1) { g.drawImage(e, 0, 0, e.width * 3, e.height * 3); return; } vuF = t; x.clearRect(0, 0, W, H);
        const boules = []; const gros = eruption ? 1 : .52; for (let i = 0; i < 40; i++) { const a = (t * .018 + i / 40) % 1, r = gros * S() * (.027 + .12 * a ** .8) * (.8 + .35 * Math.abs(Math.sin(i * 3.3))) * Math.min(1, .4 + a * 8) * Math.min(1, (1 - a) * 4);
          const roule = t * (.25 + .1 * Math.sin(i)) + i; boules.push([W * .515 + S() * .36 * a ** 1.6 + Math.sin(i * 7.3) * r * .55 + Math.cos(roule) * r * .09, H * .334 - H * .22 * a ** .82 + Math.cos(i * 4.1) * r * .45 + Math.sin(roule) * r * .09, r]); }
        const union = (dx, dy, k) => { x.beginPath(); for (const [X, Y, r] of boules) { x.moveTo(X + dx * r + r * k, Y + dy * r); x.arc(X + dx * r, Y + dy * r, r * k, 0, TAU); } };
        const clairF = melange(lun ? '#a8a4d4' : '#fff6f0', or, .16), sombreF = melange(P.ciel[1], '#6c4a68', .5);
        union(0, 0, 1); x.fillStyle = lin(x, 0, H * .34, 0, H * .2, [[0, '#ff8440'], [.35, melange(sombreF, '#ff8440', .25)], [1, melange(clairF, sombreF, .5)]]); x.fill();
        x.save(); union(0, 0, 1); x.clip(); for (const [X, Y, r] of boules) { const haut = Math.max(0, Math.min(1, (H * .33 - Y) / (H * .1))); halo(x, X - r * .3, Y - r * .4, r * 1.15, clairF, .25 + .45 * haut, 'source-over'); } x.restore();
        x.globalCompositeOperation = 'destination-out'; x.fillStyle = lin(x, W * .515 + S() * .22, H * .19, W * .515 + S() * .52, H * .07, [[0, 'rgba(0,0,0,0)'], [1, 'rgba(0,0,0,.92)']]); x.fillRect(0, 0, W, H); x.globalCompositeOperation = 'source-over';
        g.drawImage(e, 0, 0, e.width * 3, e.height * 3); } };
      const loin = c => { colline(c, { ...K, teinte: (col, k = 0) => melange(melange(col, lun ? '#10163f' : P.ciel[2], lun ? .5 : .16), brume, k) }, [[-.1, .655], [.1, .628], [.26, .665], [.5, .69], [.74, .66], [.92, .622], [1.1, .645]], K.om, .6); };
      const bois = c => { K.foret(c, [[-.05, .668], [.12, .676], [.3, .686], [.5, .692], [.7, .684], [.88, .672], [1.05, .66]], .2, 8, 22, 5, .42); };
      return [[0, mont], [0, lave], [0, cratere], fume, feu, [.3, loin], [0, bois], [0, c => K.nappe(c, .692, .008, .4)]]; } });

  /* un voilier : peint une fois sur sa petite toile (voiles gonflées, ombres, coutures, lumière de l'astre), puis posé avec son reflet qui tremble */
  const VOILIERS_PEINTS = new Map();
  const peindreVoilier = (Hh, type, k, B, sens) => { const lun = B.astre.lune, or = lun ? '#c3d2ff' : melange(B.astre.halo, B.reflet, .3), froid = lun ? '#121a48' : melange(B.ciel[1], '#241048', .45), air = c => melange(c, melange(B.ciel[4], B.ciel[3], .4), k);
    const [e, g] = toileN(Hh * 1.8, Hh * 1.3); g.translate(Hh * .9, Hh * 1.16); g.scale(sens, 1); const aDroite = (B.astre.x > .5 ? 1 : -1) * sens;
    const clair = melange('#fffaf2', or, lun ? .5 : .22), ombre = melange('#c8a8c0', froid, lun ? .6 : .3), ocre = melange('#e89c5c', froid, lun ? .55 : .06), bois = melange(type === 'boutre' ? '#8c4c34' : '#74405c', froid, lun ? .6 : .14);
    const voile = (p, c0, c1) => { const forme = () => { g.beginPath(); g.moveTo(p[0] * Hh, p[1] * Hh); g.quadraticCurveTo(p[2] * Hh, p[3] * Hh, p[4] * Hh, p[5] * Hh); g.quadraticCurveTo(p[6] * Hh, p[7] * Hh, p[0] * Hh, p[1] * Hh); g.closePath(); };
      const xs = [p[0], p[2] * .75 + p[0] * .25, p[4]].map(v => v * Hh), x0 = Math.min(...xs), x1 = Math.max(...xs), y0 = p[1] * Hh, y1 = p[5] * Hh, L = x1 - x0, h = y1 - y0;
      forme(); g.fillStyle = lin(g, x0, 0, x1, 0, [[0, air(melange(c1, froid, .12))], [.3, air(melange(c0, c1, .35))], [.66, air(c0)], [1, air(melange(c0, c1, .6))]]); g.fill(); g.save(); forme(); g.clip();
      /* le ventre de la voile, l'ombre près du mât et en bas, les coutures */
      halo(g, x0 + L * .62, y0 + h * .58, Math.max(L, h * .4), or, lun ? .22 : .4); g.fillStyle = lin(g, 0, y0, 0, y1, [[0, rgba(air(or), .25)], [.5, rgba(air(froid), 0)], [1, rgba(air(froid), lun ? .5 : .34)]]); g.fillRect(x0 - L, y0, L * 3, h);
      for (let i = 1; i < 5; i++) { const y = y0 + h * (.14 + i * .17); g.lineWidth = Math.max(.7, Hh * .005); g.strokeStyle = rgba(air(froid), .2); g.beginPath(); g.moveTo(x0, y); g.quadraticCurveTo(x0 + L * .5, y + h * .075, x1 + L * .3, y - h * .02); g.stroke(); g.strokeStyle = rgba('#ffffff', lun ? .08 : .22); g.beginPath(); g.moveTo(x0, y + Hh * .009); g.quadraticCurveTo(x0 + L * .5, y + h * .075 + Hh * .009, x1 + L * .3, y - h * .02 + Hh * .009); g.stroke(); }
      g.restore(); g.strokeStyle = rgba(air(or), lun ? .5 : .85); g.lineWidth = Math.max(.8, Hh * .007); g.beginPath(); g.moveTo(p[0] * Hh, p[1] * Hh); g.quadraticCurveTo(p[2] * Hh, p[3] * Hh, p[4] * Hh, p[5] * Hh); g.stroke(); };
    const mat = (X2, haut) => { const w = Math.max(1, .018 * Hh); g.fillStyle = lin(g, X2 * Hh - w / 2, 0, X2 * Hh + w / 2, 0, [[0, air(melange(bois, froid, .35))], [1, air(melange(bois, or, .45))]]); g.fillRect(X2 * Hh - w / 2, -haut * Hh, w, haut * Hh - .05 * Hh); };
    if (type === 'sloop') { mat(0, 1.04); voile([.012, -1, .52, -.6, .4, -.14, .012, -.14], clair, ombre); voile([-.014, -.9, -.18, -.4, -.38, -.13, -.014, -.13], melange(clair, ombre, .35), melange(ombre, froid, .25)); }
    else if (type === 'goelette') { mat(.2, .98); mat(-.2, .83); voile([.212, -.94, .54, -.56, .48, -.13, .212, -.13], clair, ombre); voile([-.188, -.8, .14, -.48, .11, -.13, -.188, -.13], clair, ombre); voile([.222, -.84, .42, -.34, .66, -.12, .222, -.13], melange(clair, ombre, .4), melange(ombre, froid, .2)); }
    else { mat(.04, .76); voile([-.16, -.98, .54, -.64, .44, -.15, -.02, -.24], melange(ocre, '#fff0d8', .45), melange(ocre, froid, .28)); g.strokeStyle = air(bois); g.lineCap = 'round'; g.lineWidth = Math.max(1, .022 * Hh); g.beginPath(); g.moveTo(-.19 * Hh, -1.005 * Hh); g.lineTo(.42 * Hh, -.14 * Hh); g.stroke(); }
    const coque = () => { g.beginPath(); if (type === 'boutre') { g.moveTo(-.48 * Hh, -.18 * Hh); g.quadraticCurveTo(-.2 * Hh, -.055 * Hh, .52 * Hh, -.125 * Hh); g.quadraticCurveTo(.36 * Hh, .045 * Hh, .14 * Hh, .045 * Hh); g.lineTo(-.24 * Hh, .045 * Hh); g.quadraticCurveTo(-.41 * Hh, -.01 * Hh, -.48 * Hh, -.18 * Hh); }
      else { const L = type === 'goelette' ? 1.25 : 1; g.moveTo(-.4 * L * Hh, -.1 * Hh); g.quadraticCurveTo(0, -.07 * Hh, .5 * L * Hh, -.125 * Hh); g.quadraticCurveTo(.38 * L * Hh, .035 * Hh, .2 * Hh, .042 * Hh); g.lineTo(-.24 * L * Hh, .042 * Hh); g.quadraticCurveTo(-.36 * L * Hh, -.008 * Hh, -.4 * L * Hh, -.1 * Hh); } g.closePath(); };
    coque(); g.fillStyle = lin(g, 0, -.13 * Hh, 0, .045 * Hh, [[0, air(melange(bois, or, .45))], [.4, air(bois)], [1, air(melange(bois, '#0c0824', .65))]]); g.fill(); g.save(); coque(); g.clip(); halo(g, aDroite * .3 * Hh, -.08 * Hh, .34 * Hh, or, lun ? .25 : .55);
    g.strokeStyle = rgba(air(or), .75); g.lineWidth = Math.max(.8, .013 * Hh); g.beginPath(); g.moveTo(-.5 * Hh, -.075 * Hh); g.quadraticCurveTo(0, -.045 * Hh, .62 * Hh, -.095 * Hh); g.stroke(); g.restore();
    if (lun) { g.fillStyle = '#ffd890'; g.beginPath(); g.arc(.1 * Hh, -.05 * Hh, Math.max(1, .016 * Hh), 0, TAU); g.fill(); halo(g, .1 * Hh, -.06 * Hh, Hh * .2, '#ffb860', .55); }
    return e; };
  const bateau = (t, [x0, py, h, type, v, k], B) => { const lun = B.astre.lune, or = lun ? '#c3d2ff' : melange(B.astre.halo, B.reflet, .3), Hh = H * h, sens = Math.sign(v), X = W * ((((x0 + t * v + .25) % 1.5) + 1.5) % 1.5 - .25), Y = H * py + Math.sin(t * .7 + x0 * 9) * Hh * .012, air = c => melange(c, melange(B.ciel[4], B.ciel[3], .4), k);
    const cle = [Math.round(Hh), type, k, sens, B.ciel.join(), B.reflet, B.astre.halo, B.astre.x].join('/'); let e = VOILIERS_PEINTS.get(cle); if (!e) { if (VOILIERS_PEINTS.size > 40) VOILIERS_PEINTS.clear(); e = peindreVoilier(Hh, type, k, B, sens); VOILIERS_PEINTS.set(cle, e); }
    const ox = e.width / 2, oy = Hh * 1.16, eau = Y + .04 * Hh;
    /* le reflet : la silhouette retournée, découpée en bandes qui ondulent et s'effacent */
    g.save(); const pas = Math.max(2, Hh * .028); for (let d = 0, n = 0; d < Hh * .75; d += pas, n++) { const q = d / (Hh * .75), sy = oy + .04 * Hh - d - pas; g.globalAlpha = (lun ? .34 : .42) * (1 - q) ** 1.3; g.drawImage(e, 0, Math.max(0, sy), e.width, pas, X - ox + Math.sin(t * 1.4 + n * .9 + x0 * 5) * (.5 + 5 * q) * u, eau + d, e.width, pas + .6); }
    g.globalAlpha = 1; for (let n = 0; n < 9; n++) { const d = n / 9; g.fillStyle = rgba(air(melange('#fff6ec', or, .25)), (lun ? .22 : .36) * (1 - d)); lame(g, X + Math.sin(t * 1.1 + n * 1.3) * (1 + 6 * d) * u, Y + Hh * (.08 + .66 * d), Hh * .28 * (1 - d * .6) * (.6 + .4 * Math.sin(n * 2.7 + x0 * 9)), (.6 + 1.2 * d) * u); }
    g.fillStyle = rgba(air('#ffffff'), lun ? .25 : .45); lame(g, X - sens * Hh * .42, Y + .05 * Hh, Hh * .34, Math.max(u, .01 * Hh)); lame(g, X + sens * Hh * .1, Y + .052 * Hh, Hh * .42, Math.max(u * .8, .008 * Hh));
    g.translate(X, Y); g.rotate(Math.sin(t * .55 + x0 * 7) * .018); g.drawImage(e, -ox, -oy); g.restore(); };
  /* les voiliers : la pleine mer, et des bateaux tous différents qui passent */
  const LES_VOILIERS = m => { const o = PLEINE_MER(m), B = MOMENTS[m], lun = B.astre.lune, or = lun ? '#c3d2ff' : melange(B.astre.halo, B.reflet, .3), froid = lun ? '#121a48' : melange(B.ciel[1], '#241048', .45);
    /* départ, ligne d'eau, taille, modèle, vitesse (le signe donne le sens) */
    const FLOTTE = [[.22, .82, .19, 'sloop', .006, 0], [.74, .755, .115, 'goelette', -.0045, .1], [.52, .718, .06, 'boutre', .0028, .36], [.06, .706, .03, 'sloop', -.0018, .5]];
    return { ...o, nom: 'Les voiliers', peins(t) { o.peins.call(this, t); for (let i = FLOTTE.length - 1; i >= 0; i--) bateau(t, FLOTTE[i], B); } }; };

  /* le grand miroir : une eau plate à perte de vue, qui double le ciel ; la nuit, la Voie lactée */
  const LE_MIROIR = m => { const K = climat(m, .7, .64, .1), { P, hz, x, brume, or, froid, lun } = K;
    const voie = c => { const r = de(613); for (let i = 0; i < 6; i++) r(); const Y = H * hz, A = [W * .02, Y * 1.02], B2 = [W * .98, Y * .04], dx = B2[0] - A[0], dy = B2[1] - A[1], d = Math.hypot(dx, dy), nx = -dy / d, ny = dx / d;
      c.save(); c.globalCompositeOperation = 'screen'; for (let i = 0; i < 46; i++) { const q = r(), e = (r() - .5) * S() * .16; halo(c, A[0] + dx * q + nx * e, A[1] + dy * q + ny * e, S() * (.08 + .13 * r()), ['#8a7cd8', '#c89cd0', '#6ca8e0', '#ffe0c8'][i % 4], .1 + .08 * r()); }
      for (let i = 0; i < 2600; i++) { const q = r(), e = (r() + r() + r() - 1.5) * S() * .2, X = A[0] + dx * q + nx * e, Yp = A[1] + dy * q + ny * e; if (Yp > Y - 3 * u) continue; const s = r() ** 5; c.fillStyle = rgba(['#ffffff', '#cfe0ff', '#ffe8d0'][i % 3], .3 + .65 * r()); c.fillRect(X, Yp, (.6 + 2 * s) * u, (.6 + 2 * s) * u); }
      c.restore(); };
    const loin = c => { colline(c, K, [[-.1, hz - .012], [.08, hz - .045], [.2, hz - .02], [.34, hz - .006], [.5, hz - .002], [.66, hz - .012], [.8, hz - .05], [.92, hz - .03], [1.1, hz - .055]], melange(P.ciel[1], P.ciel[2], .45), .5); c.clearRect(0, H * hz, W, H); };
    const ligne = c => { c.fillStyle = lin(c, 0, 0, W, 0, [[0, rgba(P.reflet, .25)], [x, rgba('#ffffff', .85)], [1, rgba(P.reflet, .25)]]); c.fillRect(0, H * hz - .6 * u, W, 1.3 * u); };
    const fond = cielP(P, hz, x);
    return scene('Le grand miroir', '', 127, lun ? c => { fond(c); voie(c); } : fond, ajoute(P, hz, [[0, loin],
      miroir(hz, { etire: 1, amp: .22, f1: 3, f2: 6, v: .6, force: .15, ride: P.reflet, teinte: [melange(P.ciel[3], '#ffffff', .1), melange(P.ciel[1], P.ciel[2], .4)], rides: false }),
      [0, ligne], { vivant: t => { g.save(); const r = de(421); for (let i = 0; i < 6; i++) r(); for (let i = 0; i < 26; i++) { const d = r(), px = (r() + t * .004 * (.3 + d)) % 1.3 - .15, Y = H * (hz + .02 + d * d * (1 - hz)); g.fillStyle = rgba(or, (.08 + .14 * r()) * (.6 + .4 * Math.sin(t * .7 + i))); lame(g, W * px, Y, W * (.03 + .13 * d), (.5 + 1.2 * d) * u); } g.restore(); } }], 2, x), lun ? 1 : P.etoiles); };

  /* le mode lumineux, sur tous les paysages : la mer s'allume, des lucioles montent sur la terre */
  const EAUX = { plage: .668, mer: .7, monts: .74, vallee: .52, volcan: .69, sousmarin: .06, voiliers: .7, miroir: .64, grandnuages: .68 };
  const lueurs = (t, lieu, m) => { const P = MOMENTS[m], force = P.astre.lune ? 1 : m === 'aube' || m === 'couchant' ? .8 : .45, hz = EAUX[lieu];
    g.save(); g.globalCompositeOperation = 'lighter'; g.lineCap = 'round';
    if (lieu === 'plage') { const courbe = (p, dy) => { const seg = p < .5 ? [[W + 40, H * .668], [W * .7, H * .678], [W * .96, H * .72], [W * .58, H * .742]] : [[W * .58, H * .742], [W * .2, H * .764], [W * .56, H * .8], [-40, H * .86]], q = (p % .5) * 2, v = 1 - q;
        return [0, 1].map(i => v * v * v * seg[0][i] + 3 * v * v * q * seg[1][i] + 3 * v * q * q * seg[2][i] + q * q * q * seg[3][i] + (i ? dy : 0)); };
      for (const [dec, poids] of [[0, 1], [.5, .55]]) { const p = (t / 7.5 + dec) % 1, monte = p < .42 ? Math.sin(p / .42 * Math.PI / 2) : (1 + Math.cos((p - .42) / .58 * Math.PI)) / 2, av = monte * H * .055, vif = force * poids * (.35 + .65 * monte);
        for (const [large, a, col] of [[46, .07, '#1488ff'], [24, .12, '#18b4ff'], [10, .24, '#40e0ff'], [3, .75, '#c8ffff']]) { rive2(g, av + (dec ? -22 * u : 0), true); g.strokeStyle = rgba(col, a * vif); g.lineWidth = large * u; g.stroke(); }
        const r = de(131 + (dec ? 7 : 0)); for (let i = 0; i < 6; i++) r(); for (let i = 0; i < 170; i++) { const q = r(), e = (r() - .72) * 46 * u, s = r(), ph = r() * TAU, v = vif * Math.max(0, Math.sin(t * (1 + 2 * r()) + ph)); if (v < .05) continue; const [px, py] = courbe(q, av + e); g.fillStyle = rgba('#8cf4ff', v); g.beginPath(); g.arc(px, py, (.5 + 1.7 * s * s) * u, 0, TAU); g.fill(); } } }
    else if (hz) { for (let i = 0; i < 6; i++) { const p = (t * .035 + i / 6) % 1, Y = H * (hz + .012 + (.98 - hz) * p ** 1.4), a = Math.sin(Math.PI * p) * force, X = W * ((i * .618 + .13) % 1); g.save(); g.translate(X + Math.sin(t * .3 + i) * W * .05, Y); g.scale(1, .07 + .05 * p); halo(g, 0, 0, W * (.2 + .3 * p), '#20c8ff', .55 * a); g.restore(); g.fillStyle = rgba('#b8fcff', .55 * a); lame(g, X + Math.sin(t * .3 + i) * W * .05, Y, W * (.08 + .14 * p), (.8 + 1.6 * p) * u); }
      const r = de(149); for (let i = 0; i < 6; i++) r(); for (let i = 0; i < 150; i++) { const d = r(), X = r() * W, ph = r() * TAU, v = force * Math.max(0, Math.sin(t * (.6 + 1.6 * r()) + ph)) ** 2; if (v < .06) continue; g.fillStyle = rgba('#8cf4ff', v); g.beginPath(); g.arc(X + Math.sin(t * .2 + i) * 5 * u, H * (hz + .01 + (.99 - hz) * d), (.5 + 2 * d) * u, 0, TAU); g.fill(); } }
    else { const r = de(167); for (let i = 0; i < 6; i++) r(); for (let i = 0; i < 44; i++) { const d = r(), x0 = r(), y0 = r(), ph = r() * TAU, X = W * x0 + Math.sin(t * (.12 + .2 * r()) + ph) * 30 * u, Y = H * (.62 + .36 * y0) + Math.cos(t * (.15 + .2 * r()) + ph) * 18 * u, v = force * (.25 + .75 * Math.max(0, Math.sin(t * (.5 + r()) + ph))); halo(g, X, Y, (6 + 12 * d) * u, '#ffc860', .5 * v); g.fillStyle = rgba('#fff0b8', v); g.beginPath(); g.arc(X, Y, (.9 + 1.4 * d) * u, 0, TAU); g.fill(); } }
    g.restore(); };

  /* au-dessus des nuages : on est dans le ciel, des bancs qui glissent à des vitesses différentes */
  /* un banc de nuages qui se répète sans couture : des boules inégales réunies en une seule masse, éclairée par le haut */
  const defile = (y, taille, clair, ombre, graine, v, flou, sens) => { let img = null, cle = '';
    const peindre = () => { const [c, x] = toileN(W, H), r = de(graine * 131 + 3); for (let i = 0; i < 5; i++) r(); const boules = []; let X = 0;
      while (X < W) { const gros = .55 + r() * r(), R0 = taille * gros * 1.2 * u, n = 1 + Math.floor(gros * 1.7);
        for (let i = 0; i < n; i++) { const m = (i + .5) / n - .5, rr = R0 * (.48 + .24 * r()) * (1 - Math.abs(m) * .7); boules.push([X + m * R0 * 2, H * y - (1 - Math.abs(m) * 1.8) * R0 * .42 * (.6 + .8 * r()), rr]); }
        boules.push([X, H * y + R0 * .1, R0 * .62]); X += R0 * (.9 + .7 * r()); }
      const forme = () => { x.beginPath(); for (const [bx, by, br] of boules) for (const d of [-W, 0, W]) { x.moveTo(bx + d + br * 1.28, by); x.ellipse(bx + d, by, br * 1.28, br * .72, 0, 0, TAU); } x.rect(-taille * u, H * y, W + 2 * taille * u, H); };
      const haut = H * y - taille * u * 1.2, bas = H * y + taille * u * 1.1;
      x.save(); forme(); x.fillStyle = clair; x.fill(); forme(); x.clip(); x.filter = `blur(${(3 + taille * .05) * u}px)`; x.translate(sens * 3 * u, (4 + taille * .11) * u); forme(); x.fillStyle = lin(x, 0, haut, 0, bas, [[0, melange(clair, ombre, .42)], [.5, melange(clair, ombre, .78)], [1, ombre]]); x.fill(); x.restore();
      if (!flou) return c; const [d, z] = toileN(W, H); const [e, y3] = toileN(c.width * 3, H); for (const k of [0, 1, 2]) y3.drawImage(c, k * c.width, 0); z.filter = `blur(${flou * u}px)`; z.drawImage(e, -c.width, 0); return d; };
    return { vivant: t => { const k = W + '-' + H; if (cle !== k) { img = peindre(); cle = k; } const dx = Math.floor(((t * v * u + graine * 37) % W + W) % W); g.drawImage(img, -dx, 0); g.drawImage(img, img.width - dx, 0); } }; };
  const NUAGES = m => { const P = MOMENTS[m], hz = .62, x = m === 'jour' ? .72 : P.astre.x, sens = x < .5 ? -1 : 1;
    const calmeN = P.astre.lune && !P.voiles;
    const clairN = k => calmeN ? melange(melange('#7d93c4', P.ciel[3], .3), P.ciel[2], k * .35) : melange(melange(P.nuage[1], P.astre.halo, .35), P.nuage[0], k * .12);
    const ombreN = k => calmeN ? melange(P.ciel[2], P.ciel[0], .25 + .6 * k) : melange(melange(P.ciel[2], P.nuage[0], .4), P.ombre[1], .08 + .42 * k);
    /* la saison change la couleur des nuages : or en automne, rose au printemps, bleu de glace en hiver */
    const [ts, fs] = { automne: ['#ffac54', .42], printemps: ['#ff9cc4', .38], hiver: ['#cfe6ff', .5] }[saison] || ['#ffffff', 0], f = calmeN ? fs * .45 : fs, teinte = c => melange(c, ts, f);
    const loin = k => teinte(melange(clairN(k), P.ciel[4], (1 - k) * .5));
    const p = [[.645, 30, 0, 3, 3, .5], [.69, 52, .25, 21, 6, .3], [.765, 76, .5, 44, 11, 0], [.87, 104, .75, 67, 19, 0], [1.0, 128, 1, 90, 30, .5]]
      .map(([y, taille, k, graine, v, flou]) => defile(y, taille, loin(k), melange(melange(ombreN(k), ts, f * .35), P.ciel[4], (1 - k) * .35), graine, v, flou, sens));
    const fond = c => { ciel5(c, P, hz + .04); astreP(c, P, hz, x); };
    return scene('Au-dessus des nuages', '', 137, fond, ajoute(P, hz, calmeN ? p : [...p, lueurP(P, hz, x)], undefined, x, undefined, undefined, true), P.etoiles, grains(P, .5, 90)); };
  /* ====================== la page ====================== */
  /* les lieux et leurs cinq moments ; chaque lieu s'ouvre sur le moment qu'il a approuvé */
  const LIEUX = [['dunes', LES_DUNES, 'nuit'], ['plage', PLAGE, 'couchant'], ['grandes', GRANDES_DUNES, 'couchant'], ['mer', PLEINE_MER, 'matin'], ['monts', MONTS, 'matin'], ['nuages', NUAGES, 'jour'], ['vallee', VALLEE, 'matin'], ['volcan', LE_VOLCAN, 'aube'], ['collines', LES_COLLINES, 'couchant'], ['miroir', LE_MIROIR, 'nuit'], ['voiliers', LES_VOILIERS, 'couchant'], ['grandnuages', GRANDS_NUAGES, 'couchant'], ['sousmarin', SOUS_LA_MER, 'jour']];
  const HEURES = [['aube', 'Aube'], ['matin', 'Matin'], ['jour', 'Jour'], ['couchant', 'Couchant'], ['nuit', 'Nuit'], ['aurore', 'Aurores']];
  let i = 0, motif = null, t = 0, avant = 0, dernier = 0, faits = {};
  const choisi = LIEUX.map(l => l[2]);
  /* les trois choix en plus : la saison, le temps, les nuages. Un toucher passe au suivant */
  const CHOIX = { saison: [['ete', 'Été'], ['automne', 'Automne'], ['hiver', 'Hiver'], ['printemps', 'Printemps'], ['auto', 'Comme dehors']], temps: [['clair', ''], ['pluie', 'Pluie'], ['pluiebrume', 'Pluie et brume'], ['brume', 'Brume']], nuees: [[1, ''], [2, 'Nuageux'], [0, 'Ciel dégagé']], lumiere: [[0, ''], [1, 'Lumineux']], ballons: [[0, ''], [1, 'Montgolfières']], filantes: [[0, ''], [1, 'Étoiles filantes']], voie: [[0, ''], [1, 'Voie lactée']], eruption: [[0, ''], [1, 'Éruption']], bateaux: [[0, ''], [1, 'Voiliers']], passe: [[0, ''], [1, 'Le temps passe']] };
  let lumiere = 0, ballons = 0, filant = 0, bateaux = 0, passe = 0;
  /* « le temps passe » : l'aube, le matin, le jour, le couchant, la nuit se suivent ; chaque moment se fond dans le suivant */
  const FIL = ['aube', 'matin', 'jour', 'couchant', 'nuit'], DUREE = 22, FONDU = 6; let depuis = 0, fondu = null;
  /* un mode n'est proposé que là où il va bien avec le paysage */
  const BALLONS_OK = ['plage', 'monts', 'collines', 'miroir', 'voiliers', 'grandnuages'], SOIR = ['aube', 'couchant', 'nuit', 'aurore'];
  const permis = k => k === 'passe' ? true : k === 'ballons' ? BALLONS_OK.includes(LIEUX[i][0]) : k === 'bateaux' ? !!FLOTTES[LIEUX[i][0]] && saison !== 'hiver' : k === 'filantes' ? LIEUX[i][0] !== 'sousmarin' : k === 'voie' ? !['sousmarin', 'miroir'].includes(LIEUX[i][0]) : k === 'eruption' ? LIEUX[i][0] === 'volcan' : k === 'saison' ? LIEUX[i][0] !== 'sousmarin' : k === 'lumiere' || !['nuages', 'sousmarin'].includes(LIEUX[i][0]);
  const SIGNE = { ete: '', automne: '^', hiver: '*', printemps: '~' };
  /* « comme dehors » : la saison suit le mois, l'heure suit l'horloge */
  let choixSaison = 'ete';
  const deSaison = () => ['hiver', 'hiver', 'printemps', 'printemps', 'printemps', 'ete', 'ete', 'ete', 'automne', 'automne', 'automne', 'hiver'][new Date().getMonth()];
  const deHeure = () => { const h = new Date().getHours(); return h < 5 || h >= 20 ? 'nuit' : h < 8 ? 'aube' : h < 12 ? 'matin' : h < 17 ? 'jour' : 'couchant'; };
  const etat = k => k === 'passe' ? passe : k === 'saison' ? choixSaison : k === 'temps' ? temps : k === 'lumiere' ? lumiere : k === 'ballons' ? ballons : k === 'filantes' ? filant : k === 'voie' ? voieOn : k === 'eruption' ? eruption : k === 'bateaux' ? bateaux : nuees;
  const courant2 = () => { const [c, faire] = LIEUX[i], m = choisi[i] + SIGNE[saison], k = [c, m, temps, nuees, voieOn, eruption].join('/'); if (!faits[k] && Object.keys(faits).length > 8) faits = {}; return faits[k] || (faits[k] = faire(m)); };
  const taille = () => { R = Math.min(2, devicePixelRatio || 1); W = toile.width = Math.round(innerWidth * R); H = toile.height = Math.round(innerHeight * R); u = Math.max(.6, Math.min(W, H * .62) / 390); motif = grain(); faits = {}; };
  const nom = document.getElementById('nom'), aimeB = document.querySelector('[data-a="aime"]'), heures = document.getElementById('heures'), aimes = new Set();
  const cleDe = () => LIEUX[i][0] + '-' + choisi[i];
  const choix = document.getElementById('choix');
  const dis = () => { const s = courant2(), mots = [HEURES.find(h => h[0] === choisi[i])[1]];
    for (const b of choix.querySelectorAll('[data-c]')) { const k = b.dataset.c, l = CHOIX[k].find(v => v[0] === etat(k)); [...b.children].forEach(e => e.toggleAttribute('hidden', e.dataset.e !== String(etat(k)))); b.classList.toggle('on', etat(k) !== CHOIX[k][0][0]); b.disabled = !permis(k); b.hidden = b.disabled; if (b.disabled) b.classList.remove('on'); if (l[1] && !b.disabled) mots.push(l[1]); }
    nom.innerHTML = `${i + 1} · ${s.nom}<small>${mots.join(' · ')}</small>`; aimeB.classList.toggle('on', aimes.has(cleDe())); aimeB.setAttribute('aria-pressed', aimes.has(cleDe()));
    [...heures.children].forEach(b => { const on = b.dataset.h === choisi[i]; b.classList.toggle('on', on); b.setAttribute('aria-pressed', on); }); son.regle(); };
  /* le son d'ambiance : de vrais enregistrements (pluie, vagues, vent, ruisseau), chargés seulement si on les demande, coupés par défaut.
     Chaque son est rejoué par morceaux pris au hasard, fondus l'un dans l'autre : la suite n'est jamais deux fois la même */
  const son = (() => { let ac = null, actif = false; const voies = {};
    const voie = nom => { if (voies[nom]) return voies[nom]; const vol = ac.createGain(); vol.gain.value = 0; vol.connect(ac.destination); const o = voies[nom] = { vol, buf: null, fin: 0 };
      const s = document.createElement('script'); s.src = 'sons/' + nom + '.js'; s.onload = () => { const b = atob(window.SONS[nom]), a = new Uint8Array(b.length); for (let k = 0; k < b.length; k++) a[k] = b.charCodeAt(k); delete window.SONS[nom]; ac.decodeAudioData(a.buffer, buf => { o.buf = buf; suite(); }); }; document.head.append(s); return o; };
    const suite = () => { if (!ac || !actif) return; for (const o of Object.values(voies)) { if (!o.buf || o.fin - ac.currentTime > 6) continue; const F = 5, d = Math.min(o.buf.duration - 1, 24 + 22 * Math.random()), t0 = Math.max(ac.currentTime, o.fin - F), src = ac.createBufferSource(), g1 = ac.createGain(); src.buffer = o.buf;
      g1.gain.setValueAtTime(0, t0); g1.gain.linearRampToValueAtTime(1, t0 + F); g1.gain.setValueAtTime(1, t0 + d - F); g1.gain.linearRampToValueAtTime(0, t0 + d); src.connect(g1); g1.connect(o.vol); src.start(t0, Math.random() * (o.buf.duration - d), d); o.fin = t0 + d; } };
    const regle = () => { if (!ac) return; const c = LIEUX[i][0], h = saison === 'hiver', p = temps.startsWith('pluie') && !h && c !== 'nuages' && c !== 'sousmarin', v = { pluie: p ? .9 : 0, mer: 0, vent: 0, ruisseau: 0 };
      if (c === 'sousmarin') v.mer = .25; else if (c === 'plage' && !h) v.mer = .5; else if ((c === 'plage' || c === 'mer' || c === 'voiliers' || c === 'grandnuages') && !h) v.mer = 1; else if ((c === 'monts' || c === 'volcan') && !h) v.ruisseau = .35; else v.vent = h ? .9 : .7;
      if (p) for (const k of ['mer', 'vent', 'ruisseau']) v[k] *= .45;
      for (const [nom, a] of Object.entries(v)) { if (actif && a) voie(nom); voies[nom]?.vol.gain.setTargetAtTime(actif ? a : 0, ac.currentTime, .7); } suite(); };
    setInterval(suite, 2000);
    /* les petits bruits proches : tous faits de souffle filtré et de gouttes, sans aucune note tenue */
    let blanc = null, brun = null, fond = null, prochain = {}, phases = [];
    const tampon = roux => { const b = ac.createBuffer(1, ac.sampleRate * 4, ac.sampleRate), d = b.getChannelData(0); let v = 0; for (let n = 0; n < d.length; n++) { const w = Math.random() * 2 - 1; if (roux) { v = (v + .02 * w) / 1.02; d[n] = v * 3.5; } else d[n] = w; } return b; };
    const sortie = pan => { if (!ac.createStereoPanner) return ac.destination; const p = ac.createStereoPanner(); p.pan.value = pan; p.connect(ac.destination); return p; };
    /* un souffle : type de filtre, fréquence de départ et d'arrivée, montée, descente, force */
    const souffle = (type, f0, f1, monte, descend, force, { roux = false, q = .7, pan = 0, quand = 0 } = {}) => { const s = ac.createBufferSource(), f = ac.createBiquadFilter(), v = ac.createGain(), t0 = ac.currentTime + .02 + quand, fin = t0 + monte + descend; s.buffer = roux ? brun : blanc; s.loop = true; f.type = type; f.Q.value = q; f.frequency.setValueAtTime(f0, t0); f.frequency.exponentialRampToValueAtTime(f1, fin);
      v.gain.setValueAtTime(.0001, t0); v.gain.linearRampToValueAtTime(force, t0 + monte); v.gain.exponentialRampToValueAtTime(.0001, fin); s.connect(f); f.connect(v); v.connect(sortie(pan)); s.start(t0, Math.random() * 3); s.stop(fin + .05); };
    /* une goutte : un « ploc » très court dont la hauteur remonte, comme dans l'eau */
    const goutte = (f, force, pan = 0, quand = 0) => { const o = ac.createOscillator(), v = ac.createGain(), t0 = ac.currentTime + .02 + quand; o.type = 'sine'; o.frequency.setValueAtTime(f, t0); o.frequency.exponentialRampToValueAtTime(f * 1.9, t0 + .055); v.gain.setValueAtTime(.0001, t0); v.gain.linearRampToValueAtTime(force, t0 + .006); v.gain.exponentialRampToValueAtTime(.0001, t0 + .09); o.connect(v); v.connect(sortie(pan)); o.start(t0); o.stop(t0 + .12); };
    const hasard = (a, b) => a + (b - a) * Math.random(), large = () => hasard(-.7, .7);
    const chaque = (cle, min, max, f) => { if (!(cle in prochain)) prochain[cle] = ac.currentTime + hasard(.2, min); if (ac.currentTime >= prochain[cle]) { prochain[cle] = ac.currentTime + hasard(min, max); f(); } };
    const franchit = (a, b, s) => a <= b ? a < s && b >= s : a < s || b >= s;
    const tick = t => { if (!actif || !ac || ac.state !== 'running') return; if (!blanc) { blanc = tampon(false); brun = tampon(true); }
      const c = LIEUX[i][0], h = saison === 'hiver';
      /* un grondement continu et très bas : la mer profonde, le volcan */
      const bas = c === 'sousmarin' ? [260, .16] : c === 'volcan' ? [110, eruption ? .34 : .18] : null;
      if (bas && !fond) { const s = ac.createBufferSource(), f = ac.createBiquadFilter(), v = ac.createGain(); s.buffer = brun; s.loop = true; f.type = 'lowpass'; v.gain.value = 0; s.connect(f); f.connect(v); v.connect(ac.destination); s.start(); fond = { f, v }; }
      if (fond) { fond.f.frequency.setTargetAtTime(bas ? bas[0] : 200, ac.currentTime, .5); fond.v.gain.setTargetAtTime(bas ? bas[1] : 0, ac.currentTime, .8); }
      if (c === 'plage' && !h) [0, .5].forEach((dec, n) => { const p = (t / 8.4 + dec) % 1, a = phases[n] ?? p; phases[n] = p; if ((p - a + 1) % 1 > .2) return;
        if (franchit(a, p, .22)) souffle('lowpass', 180, 900, 1.7, .8, .3, { roux: true, pan: .2 });
        if (franchit(a, p, .42)) { souffle('bandpass', 1500, 500, .22, 2.1, .3, { q: .5 }); souffle('lowpass', 420, 160, .1, 1.3, .36, { roux: true }); souffle('highpass', 5200, 3600, .7, 3.6, .075, { pan: -.25, quand: .25 }); for (let k = 0; k < 26; k++) souffle('bandpass', hasard(3000, 7800), 3000, .004, .03, hasard(.02, .07), { q: 3, pan: large(), quand: hasard(.5, 3.2) }); }
        if (franchit(a, p, .62)) souffle('highpass', 2600, 1300, .9, 1.9, .06, { pan: .3 }); });
      if (['mer', 'voiliers', 'grandnuages', 'vallee', 'miroir', 'monts'].includes(c) && !h) chaque('clapot', 1.3, c === 'miroir' || c === 'monts' ? 6 : 3.4, () => { const p = large(); souffle('bandpass', hasard(500, 900), hasard(220, 380), .16, hasard(.4, .8), hasard(.07, .15), { q: 1.4, pan: p }); if (Math.random() < .35) goutte(hasard(380, 720), .05, p, hasard(.1, .4)); });
      if (c === 'miroir') chaque('goutte', 2.5, 7, () => { const p = large(); goutte(hasard(600, 1100), .09, p); goutte(hasard(900, 1500), .025, p, .16); });
      if (c === 'vallee') chaque('glace', 7, 18, () => { const p = large(); for (let k = 0, q = 0; k < 9; k++) { q += hasard(.015, .09); souffle('bandpass', hasard(700, 2600), 500, .003, hasard(.03, .11), hasard(.06, .17), { q: 5, pan: p, quand: q }); } souffle('lowpass', 150, 60, .05, 1.4, .3, { roux: true, pan: p }); });
      if (c === 'sousmarin') { chaque('bulles', 1.1, 3.2, () => { const p = large(); for (let k = 0, q = 0, n = 2 + Math.floor(Math.random() * 7); k < n; k++) { q += hasard(.04, .13); goutte(hasard(320, 950), hasard(.025, .08), p, q); } }); chaque('courant', 5, 9, () => souffle('lowpass', 240, 520, 2.4, 3, .16, { roux: true, pan: large() })); }
      if (c === 'volcan') { chaque('crepite', .06, eruption ? .16 : .5, () => souffle('bandpass', hasard(900, 3800), 700, .002, hasard(.01, .05), hasard(.025, .11), { q: 2.5, pan: large() })); if (eruption) chaque('coup', 5, 9, () => { souffle('lowpass', 320, 55, .08, 3.2, .6, { roux: true }); souffle('bandpass', 900, 300, .3, 2.2, .07, { q: .6 }); }); }
      if (['dunes', 'grandes'].includes(c)) chaque('sable', 4, 8, () => souffle('bandpass', hasard(2600, 3800), hasard(4200, 6000), 2, 2.6, .05, { q: .8, pan: large() }));
      if (['collines', 'monts', 'nuages', 'grandnuages'].includes(c)) chaque('rafale', 6, 11, () => { const p = large(); souffle('bandpass', 420, 900, 2.2, 2.8, .1, { q: .9, pan: p }); if (c === 'collines' || c === 'monts') souffle('highpass', 3800, 5200, 2.6, 2.4, .035, { pan: -p }); });
      if (temps.startsWith('pluie') && !h && c !== 'nuages' && c !== 'sousmarin') chaque('averse', .09, .34, () => goutte(hasard(700, 2400), hasard(.012, .05), large())); };
    return { tick, regle, bascule() { actif = !actif; if (actif && !ac) ac = new (window.AudioContext || window.webkitAudioContext)(); if (actif) ac.resume(); regle(); return actif; } }; })();
  choix.addEventListener('click', e => { const b = e.target.closest('button'); if (!b) return; e.stopPropagation(); if (b.id === 'son') { const on = son.bascule(); b.classList.toggle('on', on); b.setAttribute('aria-pressed', on); return; }
    const k = b.dataset.c, l = CHOIX[k], v = l[(l.findIndex(x => x[0] === etat(k)) + 1) % l.length][0]; if (k === 'saison') { choixSaison = v; saison = v === 'auto' ? deSaison() : v; if (v === 'auto') choisi.fill(deHeure()); } else if (k === 'temps') temps = v; else if (k === 'lumiere') lumiere = v; else if (k === 'ballons') ballons = v; else if (k === 'filantes') { filant = v; if (v && !SOIR.includes(choisi[i])) choisi[i] = 'nuit'; } else if (k === 'voie') { voieOn = v; if (v && !['nuit', 'aurore'].includes(choisi[i])) choisi[i] = 'nuit'; } else if (k === 'eruption') eruption = v; else if (k === 'bateaux') bateaux = v; else if (k === 'passe') { passe = v; depuis = t - DUREE + 3; fondu = null; } else nuees = v; dis(); dernier = 0; });
  /* avant / après : la même vue, animée, dans la version d'avant */
  const bascule = document.getElementById('bascule'); let voirAvant = false;
  const compare = () => { [...bascule.children].forEach(b => { const on = (b.dataset.v === '1') === voirAvant; b.classList.toggle('on', on); b.setAttribute('aria-pressed', on); }); };
  bascule.addEventListener('click', e => { const b = e.target.closest('[data-v]'); if (b) { e.stopPropagation(); voirAvant = b.dataset.v === '1'; compare(); dernier = 0; } });
  const va = n => { i = (n + LIEUX.length) % LIEUX.length; depuis = t; fondu = null; try { localStorage.setItem('paysages35', i); } catch { /* rien */ } dis(); dernier = 0; };
  let base = null; (async () => { try { base = await window.claude?.use?.('db') || null; if (!base) return; const r = await base.collection('choix').get(); for (const d of r.docs) { const x = d.data(); if (x.aime) aimes.add(x.style); } dis(); } catch { /* la page marche sans */ } })();
  const actes = { avant: () => va(i - 1), apres: () => va(i + 1), voir: () => document.body.classList.add('seul'),
    aime: () => { const k = cleDe(), on = !aimes.has(k); on ? aimes.add(k) : aimes.delete(k); dis(); base?.doc('choix/' + k).set({ style: k, nom: courant2().nom, aime: on, le: new Date().toISOString() }).catch(() => {}); } };
  document.getElementById('cote').addEventListener('click', e => { const b = e.target.closest('[data-a]'); if (b) { e.stopPropagation(); actes[b.dataset.a](); } });
  heures.addEventListener('click', e => { const b = e.target.closest('[data-h]'); if (b) { e.stopPropagation(); choisi[i] = b.dataset.h; depuis = t; fondu = null; dis(); dernier = 0; } });
  toile.addEventListener('click', () => document.body.classList.toggle('seul'));
  addEventListener('keydown', e => { if (e.target !== document.body) return; if (e.key === 'ArrowUp' || e.key === 'ArrowLeft') va(i - 1); if (e.key === 'ArrowDown' || e.key === 'ArrowRight') va(i + 1); });
  addEventListener('resize', () => { taille(); dis(); dernier = 0; });
  /* le savant et sa voix ; les mots qui s'allument */
  const mots = 'ذَهَبَ الطَّالِبُ فِي الصَّبَاحِ إِلَى الْمَدْرَسَةِ وَمَعَهُ كِتَابٌ'.split(' '), ar = document.getElementById('ar'); ar.innerHTML = mots.map(m => `<span>${m}</span>`).join(' ');
  const v = document.querySelector('#savant canvas'), vg = v.getContext('2d'), haut = new Float32Array(36); let niv = 0;
  const voix = s => { const L = v.clientWidth, D = Math.min(2, devicePixelRatio || 1); if (!L) return; if (v.width !== Math.round(L * D)) v.width = v.height = Math.round(L * D);
    const k = Math.floor(s / .62) % (mots.length + 2), dit = k < mots.length; [...ar.children].forEach((e, n) => e.classList.toggle('lu', n <= k));
    niv += ((dit ? .35 + .65 * Math.sin((s / .62 % 1) * Math.PI) : .04) - niv) * .15; const m = L / 2, r = L * .3; vg.setTransform(D, 0, 0, D, 0, 0); vg.clearRect(0, 0, L, L); vg.lineCap = 'round'; vg.lineWidth = Math.max(2, L * .016);
    for (let n = 0; n < 36; n++) { haut[n] += (niv * (.3 + .7 * Math.abs(Math.sin(n * .9 + s * 3) * Math.sin(n * .37 - s * 1.7))) - haut[n]) * .25; const l = 1 + L * .14 * haut[n];
      for (const c of [1, -1]) { const a = Math.PI / 2 + c * (n + .5) * Math.PI / 36; vg.strokeStyle = `rgba(255,220,150,${.45 + .5 * haut[n]})`; vg.beginPath(); vg.moveTo(m + Math.cos(a) * r, m + Math.sin(a) * r); vg.lineTo(m + Math.cos(a) * (r + l), m + Math.sin(a) * (r + l)); vg.stroke(); } } };
  const tour = ms => { requestAnimationFrame(tour); if (document.hidden || ms - avant < 30) return; const d = Math.min(.1, (ms - avant) / 1000); avant = ms; t += d;
    voix(t); son.tick(t); dernier = ms; bascule.style.visibility = i < 7 ? '' : 'hidden'; if (voirAvant && window.AVANT && i < 7) { AVANT.peins(i, choisi[i], t, W, H, u, saison, temps === 'pluiebrume' ? 'pluie' : temps, nuees); return; }
    if (passe && t - depuis > DUREE) { const [e, x] = toileN(); x.drawImage(toile, 0, 0); fondu = { e, t0: t }; depuis = t; choisi[i] = FIL[(FIL.indexOf(choisi[i]) + 1) % FIL.length]; dis(); }
    const s = courant2(); if (!s.c) s.fais(); s.peins(t); const c = LIEUX[i][0]; if (filant && permis('filantes') && SOIR.includes(choisi[i])) filantes(t, c, choisi[i]); if (bateaux && permis('bateaux')) for (let n = FLOTTES[c].length - 1; n >= 0; n--) bateau(t, FLOTTES[c][n], MOMENTS[choisi[i]]); if (ballons && permis('ballons')) montgolfieres(t, choisi[i], c); if (lumiere) lueurs(t, LIEUX[i][0], choisi[i]); g.fillStyle = motif; g.fillRect(0, 0, W, H);
    if (fondu) { const q = (t - fondu.t0) / FONDU; if (q >= 1 || fondu.e.width !== W) fondu = null; else { g.globalAlpha = 1 - q * q * (3 - 2 * q); g.drawImage(fondu.e, 0, 0); g.globalAlpha = 1; } } };
  taille(); try { i = +(localStorage.getItem('paysages35') ?? 6); } catch { /* rien */ } const [h, m] = location.hash.slice(1).split('.'); if (+h) i = +h - 1; if (!LIEUX[i]) i = 0; if (m) { const [mm, sa, te, nu, lu, ba, fi, bo, vl, er] = m.split('+'); if (vl) voieOn = +vl ? 1 : 0; if (er) eruption = +er ? 1 : 0; if (fi) filant = +fi ? 1 : 0; if (bo) bateaux = +bo ? 1 : 0; if (ba) ballons = +ba ? 1 : 0; if (lu) lumiere = +lu ? 1 : 0; choisi[i] = mm; if (sa) { choixSaison = sa; saison = sa === 'auto' ? deSaison() : sa; } if (te && te !== 'arc') temps = te; if (nu) nuees = Math.min(2, +nu); } va(i); requestAnimationFrame(tour);
})();
