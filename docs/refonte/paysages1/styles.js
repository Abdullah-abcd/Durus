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
  const miroir = (hzf, o) => { let vu = null; return { vivant: t => { const hz = Math.round(H * hzf), pas = Math.max(1, Math.round(u * 1.6)), fond = H - hz;
    /* le ciel est copié une seule fois par image, puis découpé : bien plus léger sur un téléphone */
    if (!vu || vu[0].width !== W || vu[0].height !== hz) vu = toileN(W, hz); vu[1].drawImage(toile, 0, 0, W, hz, 0, 0, W, hz);
    if (o.efface) { const [ex, ey, er, col] = o.efface, x = W * ex, y = H * ey, R2 = W * er * 2.2, d = vu[1].createRadialGradient(x, y, 0, x, y, R2); d.addColorStop(0, col); d.addColorStop(.5, col); d.addColorStop(1, rgba(col, 0)); vu[1].fillStyle = d; vu[1].fillRect(x - R2, y - R2, R2 * 2, R2 * 2); }
    for (let y = hz; y < H; y += pas) { const d = (y - hz) / fond, q = 1 / (.12 + d), src = Math.max(0, hz - (y - hz) * o.etire - pas), dx = (Math.sin(q * o.f1 * .55 + t * o.v) * .75 + Math.sin(q * o.f2 * .55 - t * o.v * 1.7 + 2) * .25) * o.amp * u * d * 1.3;
      g.drawImage(vu[0], 0, src, W, pas, dx - o.amp * 2 * u, y, W + o.amp * 4 * u, pas);
    }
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
    const n = 3 + Math.floor(r() * 4);
    for (let i = 0; i < n; i++) { const lg = i === 0 ? L * .9 : L * (.18 + .5 * r()), cx = lg / 2 + r() * (L - lg), cy = h + (i - (n - 1) / 2) * (6.5 + 3 * r()) * u, e = (i === 0 ? 2.3 : .9 + 1.2 * r()) * u * epais;
      x.fillStyle = lin(x, cx - lg / 2, 0, cx + lg / 2, 0, sens > 0 ? [[0, rgba(col, .55)], [1, rgba(clair, .95)]] : [[0, rgba(clair, .95)], [1, rgba(col, .55)]]); lame(x, cx, cy, lg / 2, e); }
    return c; };
  const ciels = (P, hz, v, sx) => { let imgs = null, cle = '';
    const gris = mouille(P), col = gris ? melange(P.trait, '#7c87a0', .65) : melange(P.trait, P.ciel[2], .12), clair = gris ? melange(col, '#ffffff', .15) : melange(P.trait, '#ffffff', .45);
    return { vivant: t => { const k = W + '-' + H; if (cle !== k) { const d = (v * 3 + Math.max(0, Object.values(MOMENTS).findIndex(q => q.ciel === P.ciel))) % BANCS.length, n = [0, 4, 11, 30][nuees];
          imgs = Array.from({ length: n }, (_, i) => { const [px, dy] = BANCS[(d + i) % BANCS.length], q = ((i + d) * .618) % 1, L = Math.round(W * (nuees === 3 ? .4 + .55 * q : .24 + .42 * q));
            return { c: fuseaux(col, clair, L, d * 7 + i, nuees === 3 ? 1.5 : 1, px < sx ? 1 : -1), px: (px + Math.floor((d + i) / BANCS.length) * .31) % 1, dy: dy + Math.floor(i / BANCS.length) * .045, v: 1.4 + 2 * q }; }); cle = k; }
        g.save(); if (nuees === 3) { g.fillStyle = lin(g, 0, 0, 0, H * hz, [[0, rgba(col, .26)], [.7, rgba(col, .14)], [1, rgba(col, 0)]]); g.fillRect(0, 0, W, H * hz);
          for (let i = 0; i < 6; i++) { const r = de(431 + i); r(); r(); r(); const X = (((r() + t * .004 * (1 + r())) % 1.4) - .2) * W; g.save(); g.translate(X, H * hz * (.15 + .7 * r())); g.scale(1, .13); halo(g, 0, 0, W * (.4 + .3 * r()), col, .34, 'source-over'); g.restore(); } }
        for (const o of imgs) { const L = o.c.width, tour = W + L, X = (((o.px * W - L / 2 + t * o.v * u + L) % tour) + tour) % tour - L; g.globalAlpha = P.astre.lune ? .4 : .82; g.drawImage(o.c, X, H * (hz - o.dy) - o.c.height / 2); } g.restore(); } }; };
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
  const firmament = hz => { let img = null, vives = [];
    const peindre = () => { const [c, x] = toileN(W, H * hz), r = de(97); for (let i = 0; i < 6; i++) r();
      x.save(); x.translate(W * .42, H * hz * .3); x.rotate(-.62); for (let i = 0; i < 26; i++) { const q = (i / 26 - .5) * W * 1.9; halo(x, q, (r() - .5) * 46 * u, (50 + 60 * r()) * u, i % 3 ? '#8ca8ff' : '#c8a8ff', .075); }
      for (let i = 0; i < 520; i++) { x.fillStyle = `rgba(226,234,255,${.15 + .5 * r() * r()})`; x.fillRect((r() - .5) * W * 1.8, (r() + r() + r() - 1.5) * 52 * u, (.5 + r()) * u, (.5 + r()) * u); } x.restore();
      for (let i = 0; i < 460; i++) { const y = H * hz * .94 * r() ** 1.25; x.fillStyle = `rgba(240,244,255,${(.2 + .7 * r() * r()) * (1 - y / (H * hz) * .8)})`; x.beginPath(); x.arc(r() * W, y, (.35 + 1.1 * r() ** 3) * u, 0, TAU); x.fill(); }
      vives = Array.from({ length: 34 }, () => [r() * W, H * hz * .7 * r() ** 1.3, (.9 + 1.2 * r()) * u, r() * TAU, .6 + 1.6 * r()]); return c; };
    return { vivant: t => { if (!img || img.width !== Math.ceil(W)) img = peindre(); g.drawImage(img, 0, 0);
      for (const [x, y, s, p, v] of vives) { const k = .5 + .5 * Math.sin(t * v + p); halo(g, x, y, s * 5, '#cfe0ff', .3 * k); g.fillStyle = `rgba(255,252,244,${.45 + .55 * k})`; g.beginPath(); g.arc(x, y, s, 0, TAU); g.fill(); }
      eclat(W * .13, H * .235, 13 * u * (1 + .14 * Math.sin(t * 1.3)), .95);
      const cyc = t % 8.5; if (cyc < .9) { const k = cyc / .9, n = Math.floor(t / 8.5), x = W * (.25 + .6 * ((n * .618) % 1)) - k * W * .24, y = H * (.05 + .2 * ((n * .377) % 1)) + k * H * .08, d = g.createLinearGradient(x, y, x + W * .11, y - H * .037); d.addColorStop(0, `rgba(255,255,255,${.95 * Math.sin(Math.PI * k)})`); d.addColorStop(1, 'rgba(255,255,255,0)'); g.strokeStyle = d; g.lineWidth = 1.8 * u; g.lineCap = 'round'; g.beginPath(); g.moveTo(x, y); g.lineTo(x + W * .11, y - H * .037); g.stroke(); } } }; };
  /* la neige qui tombe en trois profondeurs avec quelques gros flocons tout doux et des paillettes au sol, ou la pluie en traits nets */
  const meteo = kind => ({ vivant: t => { g.save(); if (kind === 'neige') { for (const [n, s, v, a] of [[170, 1, .022, .6], [90, 1.8, .04, .8], [34, 2.9, .066, .95]]) { const r = de(501 + n); r(); r(); r(); g.fillStyle = `rgba(255,255,255,${a})`; g.beginPath(); for (let i = 0; i < n; i++) { const x0 = r(), y0 = r(), ph = r() * TAU, y = ((y0 + t * v * (.8 + .4 * r())) % 1) * H, x = x0 * W + Math.sin(t * .8 + ph) * 9 * u * s / 2; g.moveTo(x + s * u, y); g.arc(x, y, s * u, 0, TAU); } g.fill(); }
        const r = de(557); r(); r(); r(); for (let i = 0; i < 9; i++) { const x0 = r(), y0 = r(), ph = r() * TAU, v = .03 + .03 * r(), y = ((y0 + t * v) % 1.1 - .05) * H; halo(g, x0 * W + Math.sin(t * .5 + ph) * 26 * u, y, (7 + 9 * r()) * u, '#ffffff', .5); }
        const q = de(577); q(); q(); q(); for (let i = 0; i < 46; i++) { const x = q() * W, y = H * (.63 + .33 * q()), ph = q() * TAU, k = Math.max(0, Math.sin(t * (.9 + 1.4 * q()) + ph)) ** 6; if (k > .02) eclat(x, y, (3 + 4 * q()) * u * k, .9 * k); } }
      else { g.fillStyle = 'rgba(24,40,68,.16)'; g.fillRect(0, 0, W, H); g.lineCap = 'round'; for (const [n, l, v, a, e] of [[170, 14, .75, .22, .9], [70, 26, 1.15, .42, 1.3]]) { const r = de(601 + n); r(); r(); r(); g.strokeStyle = `rgba(214,232,244,${a})`; g.lineWidth = e * u; g.beginPath(); for (let i = 0; i < n; i++) { const x0 = r(), y = ((r() + t * v * (.85 + .3 * r())) % 1) * (H + 40 * u) - 20 * u, x = ((x0 * 1.2 - y / H * .12) % 1.2) * W; g.moveTo(x, y); g.lineTo(x - l * u * .14, y + l * u); } g.stroke(); } } g.restore(); } });
  /* les ronds de la pluie sur l'eau */
  const ronds = hz => ({ vivant: t => { g.save(); g.lineWidth = 1.1 * u; for (let i = 0; i < 26; i++) { const r = de(701 + i); r(); r(); r(); const q = t * (.6 + .5 * r()) + r(), p = q % 1, s = de(801 + i * 31 + (Math.floor(q) % 97)); s(); s(); s(); const x = s() * W, d = s(), y = H * (hz + .012 + .2 * d), R = (3 + 16 * p) * u * (.5 + d); g.strokeStyle = `rgba(214,232,244,${.5 * (1 - p)})`; g.beginPath(); g.ellipse(x, y, R, R * .26, 0, 0, TAU); g.stroke(); } g.restore(); } });
  let saison = 'ete', temps = 'clair', nuees = 1;
  const mouille = P => temps === 'pluie' && !P.meteo;
  /* les feuilles d'automne et les pétales du printemps, portés par le vent */
  const tombe = kind => ({ vivant: t => { const feuille = kind === 'automne', n = feuille ? 34 : 60; g.save(); for (let i = 0; i < n; i++) { const r = de(907 + i * 13); r(); r(); r(); const x0 = r(), y0 = r(), d = r(), ph = r() * TAU, v = (.02 + .03 * d) * (feuille ? 1.2 : .8), y = ((y0 + t * v) % 1.08 - .04) * H, x = (((x0 + t * v * .35) % 1.1) - .05) * W + Math.sin(t * (.7 + r()) + ph) * 24 * u, s = (feuille ? 4 + 6 * d : 2.2 + 3 * d) * u;
        g.save(); g.translate(x, y); g.rotate(t * (.5 + d) * (i % 2 ? 1 : -1) + ph); g.scale(1, .35 + .65 * Math.abs(Math.sin(t * 1.4 + ph))); g.fillStyle = feuille ? ['#e8772e', '#c8432a', '#f0a830', '#a8362c'][i % 4] : ['#ffd0dc', '#ffb6cc', '#fff0f4'][i % 3];
        g.beginPath(); g.moveTo(-s, 0); g.quadraticCurveTo(0, -s * (feuille ? .85 : 1.1), s, 0); g.quadraticCurveTo(0, s * (feuille ? .85 : 1.1), -s, 0); g.fill(); if (feuille) { g.strokeStyle = 'rgba(70,20,10,.45)'; g.lineWidth = .7 * u; g.beginPath(); g.moveTo(-s * 1.3, 0); g.lineTo(s * .7, 0); g.stroke(); } g.restore(); } g.restore(); } });
  /* l'arc-en-ciel : un grand arc doux posé sur l'horizon */
  const arc = (P, hz) => ({ vivant: t => { const R0 = Math.max(W * .82, H * .24), X = W * .42, Y = H * hz + R0 * .18, a = (P.astre.lune ? .16 : .42) * (.92 + .08 * Math.sin(t * .6)); g.save(); g.beginPath(); g.rect(0, 0, W, H * hz); g.clip(); g.globalCompositeOperation = 'screen';
      const d = g.createRadialGradient(X, Y, R0 * .86, X, Y, R0 * 1.02), teintes = P.astre.lune ? ['#c8d8ff', '#e0e8ff', '#ffffff', '#e8f0ff', '#d8e0ff', '#c8c8f0'] : ['#9a6cff', '#4c9cff', '#5ce0a0', '#ffe86c', '#ffa448', '#ff6470']; d.addColorStop(0, rgba(teintes[0], 0)); teintes.forEach((c, i) => d.addColorStop(.14 + i * .14, rgba(c, a))); d.addColorStop(1, rgba(teintes[5], 0)); g.fillStyle = d; g.beginPath(); g.arc(X, Y, R0 * 1.02, 0, TAU); g.arc(X, Y, R0 * .86, 0, TAU, true); g.fill(); g.restore(); } });
  /* la brume : des bancs qui traversent devant le paysage */
  const brouillard = (P, hz) => ({ vivant: t => { const col = melange(P.brume, '#ffffff', P.astre.lune ? .1 : .35); g.save(); g.fillStyle = lin(g, 0, H * (hz - .22), 0, H, [[0, rgba(col, 0)], [.35, rgba(col, .32)], [1, rgba(col, .06)]]); g.fillRect(0, H * (hz - .22), W, H);
      for (let i = 0; i < 12; i++) { const r = de(953 + i); r(); r(); r(); const X = (((r() + t * (.008 + .012 * r())) % 1.6) - .3) * W; g.save(); g.translate(X, H * (hz - .13 + .3 * r())); g.scale(1, .11); halo(g, 0, 0, W * (.35 + .35 * r()), col, P.astre.lune ? .34 : .55, 'source-over'); g.restore(); } g.restore(); } });
  const ajoute = (P, hz, plans, v, sx = P.astre.x, sy = hz - P.astre.dy) => [...(P.astre.lune ? [firmament(hz)] : []), ...(P.voiles ? [voiles(hz)] : []),
    ...(temps === 'arc' ? [arc(P, hz)] : []),
    ...(v !== undefined && nuees && !(nuees === 1 && (P.astre.lune || P.meteo)) ? [ciels(P, hz, v, sx)] : []), ...plans, ...(P.ciel === MOMENTS.jour.ciel && temps === 'clair' && nuees < 3 ? [eclats(sx, sy)] : []),
    ...(temps === 'brume' ? [brouillard(P, hz)] : []), ...(saison === 'automne' || saison === 'printemps' ? [tombe(saison)] : []), ...(P.meteo ? [meteo(P.meteo)] : mouille(P) ? [meteo('pluie')] : [])];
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
  const LES_DUNES = m => { const P = MOMENTS[m], natif = m === 'nuit';
    const p = couches(G_NUIT, natif && C_NUIT, P, [1.6, 1.1, .6, .5, .6]);
    return scene('Les dunes', '', 111, natif ? CIEL_NUIT : cielP(P.astre.lune ? P : { ...P, astre: { ...P.astre, dy: Math.max(P.astre.dy, .13) } }, .6, P.astre.lune ? P.astre.x : .8), ajoute(P, .6, p, 0, P.astre.lune ? P.astre.x : .8, .6 - Math.max(P.astre.dy, .13)), natif ? .42 : P.etoiles, natif ? VIE_NUIT : grains(P, .56)); };
  const GRANDES_DUNES = m => { const P = MOMENTS[m], natif = m === 'couchant';
    const fl = [1.8, 1.8, 1.6, 1.1, .6, .4, .6].slice(-G_DUNES.length), p = couches(G_DUNES, natif && C_DUNES, P, fl);
    const haut2 = { ...P, astre: { ...P.astre, dy: Math.max(P.astre.dy, P.astre.lune ? P.astre.dy : .14) } };
    return scene('Les grandes dunes', '', 73, natif ? CIEL_DUNES : cielP(haut2, .6, m === 'jour' ? .78 : .82), ajoute(P, .6, p, 3, m === 'jour' ? .78 : .82, .6 - Math.max(P.astre.dy, .14)), natif ? .34 : P.etoiles, natif ? VIE_DUNES : grains(P, .54, 300)); };
  /* le bord de l'eau, décalé de dy pour l'écume */
  const rive = (c, dy) => { c.beginPath(); c.moveTo(W + 40, H * .668 + dy); c.bezierCurveTo(W * .7, H * .678 + dy, W * .96, H * .72 + dy, W * .58, H * .742 + dy); c.bezierCurveTo(W * .2, H * .764 + dy, W * .56, H * .8 + dy, -40, H * .86 + dy); c.lineTo(-40, H + 40); c.lineTo(W + 40, H + 40); c.closePath(); };
  const reflet = (hz, x, col, fort = 1, bas = .045) => !fort ? { vivant: () => {} } : ({ vivant: t => { const X = W * x, r = S() * .06, y0 = H * hz; g.save(); g.globalCompositeOperation = 'screen';
    g.save(); g.translate(X, y0 + H * .055); g.scale(.34, 1); halo(g, 0, 0, H * .1, col, .42 * fort); g.restore();
    for (let i = 0; i < 22; i++) { const d = i / 22, y = y0 + 4 * u + H * .15 * d ** 1.15, rond = Math.sqrt(Math.max(0, 1 - ((d - .32) / .34) ** 2)), h1 = Math.abs(Math.sin(i * 127.1) * 43758.5) % 1, h2 = Math.abs(Math.sin(i * 311.7) * 24634.6) % 1, l = r * (1.1 * rond + .22 + .5 * h1) * (1 + .14 * Math.sin(t * 1.3 + i * 1.9));
      g.fillStyle = rgba(col, Math.min(1, fort * (.3 + .55 * rond) * (1 - d * .6)) * (y < y0 + H * bas + r ? .12 : 1)); lame(g, X + (h2 - .5) * r * (.35 + 1.1 * d) + Math.sin(t * .8 + i * 2.3) * (1.5 + 6 * d) * u, y + (h1 - .5) * 3 * u, l, (.9 + .9 * d) * u); }
    /* le rond lui-même dans l'eau : presque rond, le bord à peine ondulé */
    if (bas !== null) { const Y = y0 + H * bas, R2 = S() * .043; halo(g, X, Y, R2 * 2.6, col, .18 * Math.min(1, fort)); g.fillStyle = rgba(col, .9); g.beginPath();
    for (let k = 0; k <= 48; k++) { const a = k / 48 * TAU, sy = Math.sin(a); g.lineTo(X + Math.cos(a) * R2 + Math.sin(t * 1.5 + sy * 4) * u, Y + sy * R2 * 1.04); } g.fill(); }
    g.restore(); } });
  /* de longues rides claires qui viennent lentement vers le bord */
  const houle = (hz, col) => ({ vivant: t => { g.save(); for (let k = 0; k < 7; k++) { const p = (t * .045 + k / 7) % 1, y = H * (hz + .014 + .22 * p ** 1.5), a = Math.sin(Math.PI * p) * .42; g.fillStyle = rgba(col, a);
      for (let j = 0; j < 4; j++) { const r = de(311 + k * 17 + j * 5); r(); r(); r(); const x = W * ((j + r()) / 4) + Math.sin(t * .4 + j + k) * 12 * u; lame(g, x, y + Math.sin(x / W * 9 + t + k) * 2.5 * u, W * (.05 + .09 * p), (.6 + 1.4 * p) * u); } } g.restore(); } });
  const ecume = col => t => { const vague = Math.sin(t * .6), av = vague * 12 * u; g.save(); g.lineCap = 'round';
    for (const [dy, large, a] of [[8, 20, .08], [5, 13, .12], [1, 7, .22], [-1, 2.2, .8], [-15 - 5 * vague, 1.6, .2]]) { rive(g, av + dy * u); g.strokeStyle = rgba(col, a * (.8 + .2 * Math.cos(t * .6))); g.lineWidth = large * u; g.stroke(); }
    g.restore(); };
  /* roche, ombre, neige, trois collines : choisis à l'œil pour chaque moment */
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
    /* une île : deux sommets doux à crête nette, une face claire et une face à l'ombre, une frange de sable ; un îlot au loin ; son reflet tremble */
    const [, , sn, s1, s2, s3] = TEINTES[m], jour = m === 'jour', vert = jour ? ['#86b48c', '#3c7468'] : [melange(s1, sn, .12), s3], sable = melange(P.sable[0], sn, .3), y0 = H * hz;
    const mont2 = (c, px, haut, g1, d1) => { const X = W * px, Y = y0 - H * haut, G = W * g1, D = W * d1, h = y0 - Y, forme = () => { c.beginPath(); c.moveTo(X - G, y0); c.bezierCurveTo(X - G * .62, y0 - h * .1, X - G * .46, Y + h * .06, X - G * .08, Y + h * .02); c.quadraticCurveTo(X, Y - h * .02, X + D * .1, Y + h * .04); c.bezierCurveTo(X + D * .48, Y + h * .14, X + D * .6, y0 - h * .1, X + D, y0); c.closePath(); };
      forme(); c.fillStyle = degr(c, Y, y0, vert[0], melange(vert[0], vert[1], .5)); c.fill(); c.save(); forme(); c.clip(); c.beginPath(); c.moveTo(X, Y - 3); c.bezierCurveTo(X + D * .14, Y + h * .34, X - G * .2, Y + h * .56, X - G * .04, y0 + 3); c.lineTo(X - G - 3, y0 + 3); c.lineTo(X - G - 3, Y - 3); c.closePath(); c.fillStyle = degr(c, Y, y0, melange(vert[0], vert[1], .7), vert[1]); c.fill(); c.restore();
      c.save(); forme(); c.clip(); c.filter = `blur(${u}px)`; forme(); c.strokeStyle = rgba(sn, .7); c.lineWidth = 2.4 * u; c.stroke(); c.restore(); };
    const terre = c => { mont2(c, .15, .05, .11, .13); mont2(c, .28, .082, .13, .17); mont2(c, .41, .034, .09, .1);
      c.beginPath(); c.moveTo(W * .025, y0); c.quadraticCurveTo(W * .27, y0 - H * .013, W * .535, y0); c.closePath(); c.fillStyle = sable; c.fill(); touffes(c); };
    const ilot = c => { c.save(); c.globalAlpha = .55; c.beginPath(); c.moveTo(W * .52, y0); c.bezierCurveTo(W * .55, y0 - H * .004, W * .57, y0 - H * .022, W * .6, y0 - H * .022); c.bezierCurveTo(W * .63, y0 - H * .02, W * .645, y0 - H * .004, W * .68, y0); c.closePath(); c.fillStyle = melange(vert[1], P.brume, .35); c.fill(); c.restore(); };
    const ile = c => { ilot(c); terre(c); };
    /* des palmiers, que le vent balance : un tronc courbe annelé et sept palmes découpées en folioles qui retombent */
    const tronc = melange(vert[1], '#1c1020', .3), feuille = jour ? '#2c6a4a' : melange(vert[1], sn, .06), feuille2 = melange(feuille, sn, .2);
    const palme = (c, x, y, a, L, chute, col) => { const P1 = k => { const b = 1 - k; return [x + 2 * b * k * Math.cos(a) * L * .62 + k * k * Math.cos(a) * L, y + 2 * b * k * (Math.sin(a) * L * .62 - L * .16) + k * k * (Math.sin(a) * L * .55 + chute * L)]; };
      const N = 11, dos = [], bas = [], haut = []; for (let i = 0; i <= N; i++) dos.push(P1(i / N));
      for (let i = 1; i < N; i++) { const [px, py] = dos[i], [qx, qy] = dos[i + 1], dx = qx - px, dy = qy - py, n = Math.hypot(dx, dy) || 1, ex = dx / n, ey = dy / n, l = L * .3 * Math.sin(Math.PI * (i / N) * .85 + .15);
        const s = ex >= 0 ? 1 : -1; bas.push([px + (ex * .7 - ey * s * .55) * l, py + (ey * .7 + ex * s * .55) * l + l * .42]); haut.push([px + (ex * .8 + ey * s * .4) * l * .72, py + (ey * .8 - ex * s * .4) * l * .72 + l * .12]); }
      c.fillStyle = col; c.beginPath(); c.moveTo(x, y); for (let i = 1; i < N; i++) { c.lineTo(...dos[i]); c.lineTo(...bas[i - 1]); c.lineTo(...dos[i]); } c.lineTo(...dos[N]); for (let i = N - 1; i >= 1; i--) { c.lineTo(...dos[i]); c.lineTo(...haut[i - 1]); c.lineTo(...dos[i]); } c.closePath(); c.fill();
      c.strokeStyle = col; c.lineWidth = 1.3 * u; c.lineJoin = 'round'; c.stroke(); };
    const palmier = (c, px, py, haut, penche, t, ph) => { const x0 = W * px, y0p = y0 - H * py, Hp = H * haut, vent = Math.sin(t * 1.05 + ph) * .6 + Math.sin(t * 2.2 + ph * 2) * .22, x1 = x0 + penche * Hp + vent * 2.6 * u, y1 = y0p - Hp, cx = x0 + penche * Hp * .08, cy = y0p - Hp * .62;
      c.fillStyle = tronc; c.beginPath(); c.moveTo(x0 - 2.8 * u, y0p); c.quadraticCurveTo(cx - 1.9 * u, cy, x1 - 1.4 * u, y1); c.lineTo(x1 + 1.4 * u, y1); c.quadraticCurveTo(cx + 2.2 * u, cy, x0 + 2.8 * u, y0p); c.fill();
      c.strokeStyle = rgba(sn, .28); c.lineWidth = u; for (let i = 1; i < 9; i++) { const k = i / 10, b = 1 - k, X = b * b * x0 + 2 * b * k * cx + k * k * x1, Y = b * b * y0p + 2 * b * k * cy + k * k * y1, e = (2.6 - 1.3 * k) * u; c.beginPath(); c.moveTo(X - e, Y - .5 * u); c.lineTo(X + e, Y + .6 * u); c.stroke(); }
      const L = Hp * .56; [[-2.55, .34], [-.6, .34], [-3.14, .5], [.02, .5], [-2.1, .12], [-1.05, .12], [-1.58, .1], [-2.85, .2], [-.3, .2]].forEach(([a, ch], k) => palme(c, x1, y1, a + vent * .07 + Math.sin(t * 2.4 + ph + k * 1.7) * .03, L * (k === 6 ? .72 : k > 6 ? .86 : 1), ch, k > 3 && k !== 7 ? feuille2 : feuille));
      c.fillStyle = tronc; for (const [dx, dy] of [[-2.4, 2], [2.2, 2.4], [0, 3.6]]) { c.beginPath(); c.arc(x1 + dx * u, y1 + dy * u, 2.3 * u, 0, TAU); c.fill(); } };
    const palmes = (c, t) => { palmier(c, .2, .045, .082, -.3, t, 0); palmier(c, .285, .066, .108, .1, t, 2.1); palmier(c, .375, .03, .07, .38, t, 4.3); };
    /* la verdure au pied des palmiers : des touffes rondes qui adoucissent le rivage */
    const touffes = c => { c.fillStyle = vert[1]; for (const [px, r] of [[.085, 4], [.105, 6], [.13, 3.5], [.325, 4.5], [.35, 7], [.372, 4], [.455, 4.5], [.47, 3]]) { c.beginPath(); c.arc(W * px, y0 - 1.5 * u, r * u, Math.PI, 0); c.fill(); } };
    let dessous = null;
    const miroirIle = { vivant: t => { if (!dessous || dessous.width !== Math.ceil(W)) { const [e, x] = toileN(); terre(x); palmes(x, 0); ilot(x); dessous = e; } const pas = Math.max(2, Math.round(2 * u)), Hm = Math.round(H * .13), bas = Math.round(y0);
      g.save(); for (let k = 0; k < Hm; k += pas) { g.globalAlpha = .5 * (1 - k / Hm); g.drawImage(dessous, 0, bas - (k + pas) / .8, W, pas / .8, Math.sin(k / (5 * u) + t * 1.8) * (.6 + 2.6 * k / Hm) * u, bas + k, W, pas); } g.restore(); } };
    return scene('La plage', '', 113, fond, ajoute(P, hz, [
      miroir(hz, { etire: 1.05, amp: 2.4, f1: 9, f2: 17, v: .8, force: .45, ride: P.reflet, teinte: P.eau, rides: false, efface: P.astre.sans ? undefined : [x, hz - P.astre.dy, P.astre.r * 1.5, m === 'couchant' ? '#ffb896' : melange(P.ciel[3], P.ciel[4], .4)] }),
      { vivant: fils(hz, P.reflet, x, { large: 1.05, force: P.force * (nuit ? .45 : .65), n: 200 }) }, reflet(hz, x, P.reflet, P.astre.sans ? 0 : nuit ? .75 : 1), [0, ile], miroirIle, { vivant: t => palmes(g, t) }, houle(hz, melange(P.reflet, P.eau[0], .25)), ...(mouille(P) ? [ronds(hz)] : []),
      [.5, c => { rive(c, 0); c.fillStyle = degr(c, H * .66, H, P.sable[0], P.sable[1]); c.fill();
        c.save(); rive(c, 0); c.clip(); const r = de(53); for (let i = 0; i < 700; i++) { const y = H * (.66 + .34 * r()); c.fillStyle = r() < .5 ? rgba(P.grain, .16) : 'rgba(30,14,44,.14)'; c.fillRect(r() * W, y, 1.4 * u, 1.1 * u); }
        c.filter = `blur(${5 * u}px)`; rive(c, 0); c.strokeStyle = rgba(P.eau[1], .5); c.lineWidth = 16 * u; c.stroke(); c.restore();
        if (nuit) { c.save(); rive(c, 0); c.clip(); halo(c, W * x, H * .76, W * .7, P.astre.halo, .14); c.restore(); } }], lueurP(P, hz)], 1), P.etoiles, ecume(nuit ? P.astre.col : '#fff0e8')); };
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
      ...(mouille(P) ? [ronds(hz)] : [])], 4, x, natif ? .625 : hz - P.astre.dy), natif ? .3 : P.etoiles,
      t => { const h = natif ? '#ffdca0' : P.astre.halo, ref = natif ? '#ffe6c8' : P.reflet; g.save(); g.translate(W * x, H * .7); g.scale(1, .42); halo(g, 0, 0, W * .5, h, .55 + .05 * Math.sin(t * .9)); g.restore();
        fils(.7, ref, x, { force: natif ? 1.3 : P.force * .9, n: 230 })(t);
        for (let i = 0; i < 4; i++) { const r = de(421 + i), q = (r() + t * (.008 + .008 * r())) % 1.6 - .3; g.save(); g.translate(W * q, H * (.69 + .03 * r())); g.scale(1, .06); halo(g, 0, 0, W * .5, natif ? '#ffd8c4' : P.brume, .3); g.restore(); } }); };
  /* les montagnes et la vallée : une arête cassée, un côté clair et un côté à l'ombre, la neige en coulées, des sapins minuscules qui donnent la taille */
  /* une crête cassée : chaque segment est coupé en deux et déplacé, toujours pareil */
  const brise = (pts, graine, force = .16, tours = 5) => { const r = de(graine * 57 + 11); for (let i = 0; i < 6; i++) r(); let q = pts;
    for (let k = 0; k < tours; k++) { const n = [q[0]]; for (let i = 1; i < q.length; i++) { const [ax, ay] = q[i - 1], [bx, by] = q[i], l = Math.hypot(bx - ax, by - ay), j = (r() - .5) * l * force * (k ? 1 : 1.3); n.push([(ax + bx) / 2 + (r() - .5) * l * .12, (ay + by) / 2 + j], q[i]); } q = n; } return q; };
  const trace = (c, q, neuf = true) => { if (neuf) c.beginPath(); q.forEach(([x, y], i) => i || !neuf ? c.lineTo(x, y) : c.moveTo(x, y)); };
  /* une rangée de pinede lointains : minuscules, c'est eux qui disent que la montagne est immense */
  const pinede = (c, yDe, x0, x1, hMin, hMax, col, graine, pas = .5) => { const r = de(graine * 97 + 5); for (let i = 0; i < 6; i++) r(); c.fillStyle = col;
    for (let x = W * x0; x < W * x1;) { const h = (hMin + (hMax - hMin) * r() ** 1.6) * u, l = h * .24, y = yDe(x) + 2 * u; c.beginPath(); c.moveTo(x, y - h);
      for (const [dx, dy] of [[.55, .34], [.25, .36], [.8, .62], [.4, .64], [1, .92], [.1, .9], [.1, 1], [-.1, 1], [-.1, .9], [-1, .92], [-.4, .64], [-.8, .62], [-.25, .36], [-.55, .34]]) c.lineTo(x + dx * l, y - h + dy * h); c.fill(); x += l * 2 * pas * (.6 + .9 * r()); } };
  const versants = (P, brume, roc, om, snow, sn, s3) => { const air = (col, k) => melange(col, brume, k), lac = .74;
    const XY = l => l.map(([a, b]) => [W * a, H * b]);
    /* une montagne : la silhouette, l'arête maîtresse qui sépare la lumière de l'ombre, des contreforts, puis la neige en coulées */
    const massif = (c, o) => { const k = o.air, [A, Bb] = [o.sommet, o.pied], crete = brise(XY(o.crete), o.graine, o.rude || .17), top = Math.min(...crete.map(p => p[1])), base = H * Bb;
      const g1 = (col, haut = 0) => lin(c, 0, top, 0, base, [[0, air(col, k + haut)], [1, air(col, Math.min(1, k + .3))]]);
      const forme = () => { trace(c, crete); c.lineTo(crete[crete.length - 1][0], H + 9); c.lineTo(crete[0][0], H + 9); c.closePath(); };
      forme(); c.fillStyle = g1(roc); c.fill(); c.save(); forme(); c.clip();
      const faces = o.faces.map((f, i) => brise(XY(f), o.graine + 3 + i, .2, 5));
      c.fillStyle = g1(om); for (const f of faces) { trace(c, f); c.closePath(); c.fill(); }
      /* la neige : au-dessus d'une ligne en langues, qui descend dans les couloirs */
      const nl = brise(XY(o.neige), o.graine + 20, .34, 4), neigeF = () => { c.beginPath(); c.moveTo(-9, -9); c.lineTo(W + 9, -9); for (let i = nl.length - 1; i >= 0; i--) c.lineTo(...nl[i]); c.closePath(); };
      c.save(); if (sn) c.translate(0, H * .09); neigeF(); c.clip(); if (sn) c.translate(0, -H * .09); forme(); c.fillStyle = lin(c, 0, top, 0, base, [[0, air(snow, k * .55)], [1, air(melange(snow, roc, .22), k)]]); c.fill();
      c.fillStyle = lin(c, 0, top, 0, base, [[0, air(melange(snow, om, sn ? .8 : .45), k * .8)], [1, air(melange(snow, om, sn ? .95 : .62), k)]]); for (const f of faces) { trace(c, f); c.closePath(); c.fill(); }
      /* des nervures de roche percent la neige */
      const rn = de(o.graine * 13 + 1); for (let i = 0; i < 6; i++) rn(); c.fillStyle = rgba(om, .55 * (1 - k)); for (let i = 0; i < (o.nervures || 0); i++) { const p = crete[Math.floor(crete.length * (.2 + .6 * rn()))], dx = (p[0] - W * A[0]) * (.15 + .25 * rn()), y0 = p[1] + H * (.015 + .03 * rn()), L = H * (.03 + .06 * rn()); c.beginPath(); c.moveTo(p[0] + dx * .2, y0); c.lineTo(p[0] + dx * 1.3, y0 + L); c.lineTo(p[0] + dx * .7, y0 + L * .65); c.fill(); }
      c.restore(); c.restore();
      /* le fil de lumière sur la crête */
      c.save(); forme(); c.clip(); trace(c, crete); c.strokeStyle = rgba(snow, .55 * (1 - k)); c.lineWidth = 2.6 * u; c.stroke(); c.restore(); };
    const nappe = (c, y, h, a, col = brume) => { c.fillStyle = lin(c, 0, H * (y - h), 0, H * (y + h * .7), [[0, rgba(col, 0)], [.62, rgba(col, a)], [1, rgba(col, 0)]]); c.fillRect(0, H * (y - h), W, H * h * 1.7); };
    const foret = (c, pts, k, hMin, hMax, graine, pas) => { const q = brise(XY(pts), graine, .08, 4), yDe = X => { for (let i = 1; i < q.length; i++) if (q[i][0] >= X) { const [ax, ay] = q[i - 1], [bx, by] = q[i]; return ay + (by - ay) * Math.max(0, Math.min(1, (X - ax) / (bx - ax || 1))); } return q[q.length - 1][1]; };
      const col = air(sn ? melange(om, '#1d3050', .45) : s3, k); trace(c, q); c.lineTo(q[q.length - 1][0], H * lac); c.lineTo(q[0][0], H * lac); c.closePath(); c.fillStyle = col; c.fill(); pinede(c, yDe, q[0][0] / W, q[q.length - 1][0] / W, hMin, hMax, col, graine, pas); };
    const glace = c => { const Y = H * lac; c.fillStyle = lin(c, 0, Y, 0, H, [[0, rgba(snow, .5)], [.35, rgba(melange(snow, om, .3), .6)], [1, rgba(melange(snow, om, .18), .78)]]); c.fillRect(0, Y, W, H - Y);
      const r = de(977); r(); r(); r(); for (let i = 0; i < 16; i++) { const y = Y + (H - Y) * r() ** 1.3, d = (y - Y) / (H - Y), x = r() * W, l = W * (.08 + .3 * d); c.fillStyle = rgba(snow, .28 + .3 * r()); lame(c, x, y, l, (1.2 + 5 * d) * u); }
      c.strokeStyle = rgba(snow, .95); c.lineJoin = 'round'; for (let i = 0; i < 7; i++) { let x = r() * W, y = Y + (H - Y) * (.05 + .7 * r()); c.lineWidth = (.7 + 1.3 * (y - Y) / (H - Y)) * u; c.beginPath(); c.moveTo(x, y); for (let j = 0; j < 4; j++) { x += (r() - .35) * W * .09; y += (r() - .3) * H * .03; c.lineTo(x, y); if (r() < .4) { c.lineTo(x + (r() - .5) * W * .08, y + r() * H * .02); c.moveTo(x, y); } } c.stroke(); }
      c.globalCompositeOperation = 'screen'; for (const [x0, l] of [[.18, .05], [.3, .018], [.7, .08]]) { c.fillStyle = 'rgba(255,255,255,.07)'; c.beginPath(); c.moveTo(W * x0, Y); c.lineTo(W * (x0 + l), Y); c.lineTo(W * (x0 + l - .2), H); c.lineTo(W * (x0 - .2), H); c.fill(); } c.globalCompositeOperation = 'source-over'; };
    return { air, lac, XY, massif, nappe, foret, glace }; };
  const MONTS = m => { const B = MOMENTS[m], lun = B.astre.lune, hz = .6, x = .82;
    const P = { ...B, astre: { ...B.astre, x, dy: Math.max(B.astre.dy, .29) } };
    const brume = melange(P.ciel[4], P.ciel[3], .35), [roc, om, snow, s1, s2, s3] = TEINTES[m], sn = P.meteo === 'neige';
    const { air, lac, XY, massif, nappe, foret, glace } = versants(P, brume, roc, om, snow, sn, s3), sa = P.astre.sans;
      const loin = c => { massif(c, { air: .72, graine: 41, pied: lac, sommet: [.9, .47], crete: [[-.1, .6], [.02, .52], [.12, .565], [.3, .6], [.66, .545], [.8, .47], [.9, .515], [.98, .48], [1.12, .57]], faces: [[[.02, .52], [-.1, .6], [-.1, .75], [.05, .75]], [[.8, .47], [.66, .545], [.56, .75], [.82, .75], [.84, .6]], [[.98, .48], [.9, .515], [.93, .75], [1.01, .6]]], neige: [[-.1, .57], [.1, .56], [.3, .6], [.6, .6], [.75, .53], [.85, .56], [.95, .52], [1.12, .57]] }); nappe(c, .64, .09, .75); };
      const grande = c => { massif(c, { air: .12, graine: 7, pied: lac, sommet: [.4, .29], nervures: 16, crete: [[-.14, .7], [.04, .58], [.13, .565], [.25, .43], [.3, .42], [.4, .29], [.47, .365], [.53, .355], [.66, .485], [.74, .49], [.9, .61], [1.14, .72]],
          faces: [[[.4, .29], [.3, .42], [.25, .43], [.13, .565], [.04, .58], [-.14, .7], [-.14, .76], [.2, .76], [.23, .65], [.31, .56], [.31, .49], [.39, .41], [.37, .36]], [[.53, .355], [.5, .43], [.57, .52], [.54, .6], [.66, .76], [.5, .76], [.46, .6], [.49, .5], [.46, .4], [.47, .365]], [[.74, .49], [.72, .57], [.82, .66], [.86, .76], [.74, .76], [.68, .62]], [[.3, .42], [.33, .52], [.27, .6], [.31, .7], [.25, .56]]],
          neige: [[-.14, .7], [.06, .6], [.13, .65], [.17, .55], [.22, .57], [.27, .48], [.3, .59], [.35, .47], [.39, .54], [.43, .44], [.47, .57], [.51, .45], [.56, .5], [.6, .48], [.65, .56], [.71, .53], [.78, .6], [.85, .6], [1.14, .72]] }); nappe(c, .675, .085, .6); };
      const bois1 = c => { foret(c, [[-.05, .665], [.12, .69], [.28, .722], [.46, .736], [.66, .72], [.84, .695], [1.05, .67]], .34, 7, 17, 3, .42); nappe(c, .735, .03, .35); c.fillStyle = rgba(snow, .45); c.fillRect(0, H * lac - u, W, 1.3 * u); };
      const bois2 = c => { foret(c, [[.62, .752], [.76, .728], [.9, .7], [1.06, .662]], .05, 16, 44, 9, .5); foret(c, [[-.06, .695], [.08, .718], [.2, .742], [.3, .756]], .05, 16, 40, 12, .5); };
    return scene('Les montagnes', '', 61, cielP(P, hz, x), ajoute(P, hz, [[.6, loin], [0, grande], [0, bois1], [0, bois2],
      miroir(lac, { etire: 1.05, amp: sn ? 0 : 1.5, f1: 8, f2: 17, v: sn ? 0 : .8, force: .5, ride: P.reflet, teinte: [melange(P.ciel[2], om, .35), melange(P.ciel[1], s3, .45)], rides: false }),
      ...(sn ? [[0, glace], reflet(lac, x, P.reflet, sa ? 0 : .3)] : [{ vivant: fils(lac, P.reflet, x, { large: .8, force: P.force * .45, n: 110 }) }, reflet(lac, x, P.reflet, sa ? 0 : lun ? .75 : .8), houle(lac, melange(P.reflet, P.ciel[2], .4))]),
      ...(mouille(P) ? [ronds(lac)] : [])], 2, x), P.etoiles); };
  const VALLEE = m => { const B = MOMENTS[m], lun = B.astre.lune, hz = .6, x = .82;
    const P = { ...B, astre: { ...B.astre, x, dy: Math.max(B.astre.dy, .29) } };
    const brume = melange(P.ciel[4], P.ciel[3], .35), [roc, om, snow, s1, s2, s3] = TEINTES[m], sn = P.meteo === 'neige';
    const { air, lac, XY, massif, nappe, foret, glace } = versants(P, brume, roc, om, snow, sn, s3), sa = P.astre.sans;
      /* vu de haut : des chaînes les unes derrière les autres, la brume entre elles, une rivière qui serpente au fond */
      const haute = c => { massif(c, { air: sn ? .22 : .42, graine: 23, pied: .66, sommet: [.34, .33], nervures: 12, rude: .19, crete: [[-.12, .56], [.04, .46], [.12, .48], [.22, .385], [.27, .4], [.34, .325], [.42, .42], [.5, .4], [.6, .5], [.68, .47], [.78, .405], [.84, .45], [.92, .43], [1.12, .55]],
          faces: [[[.34, .325], [.27, .4], [.22, .385], [.12, .48], [.04, .46], [-.12, .56], [-.12, .7], [.16, .7], [.2, .55], [.27, .48], [.32, .4]], [[.5, .4], [.47, .48], [.54, .56], [.56, .7], [.42, .7], [.45, .52], [.42, .42]], [[.78, .405], [.68, .47], [.6, .5], [.66, .7], [.74, .7], [.72, .53], [.77, .47]], [[.92, .43], [.9, .5], [.98, .57], [1.0, .7], [.88, .56], [.84, .45]]],
          neige: [[-.12, .56], [.04, .52], [.12, .55], [.2, .46], [.25, .51], [.3, .43], [.34, .5], [.39, .44], [.45, .5], [.52, .47], [.6, .55], [.7, .52], [.77, .48], [.82, .54], [.9, .49], [1.12, .57]] }); nappe(c, .565, .085, .92); };
      const chaine = (c, pts, k, graine, brumeY, forets) => { const q = brise(XY(pts), graine, .14, 5), top = Math.min(...q.map(p => p[1])); trace(c, q); c.lineTo(q[q.length - 1][0], H + 9); c.lineTo(q[0][0], H + 9); c.closePath(); const base = sn ? melange(om, '#1d3050', .25 * (1 - k)) : melange(om, s3, 1 - k);
        c.fillStyle = lin(c, 0, top, 0, top + H * .17, [[0, air(base, k)], [1, air(base, Math.min(1, k + .3))]]); c.fill();
        c.save(); trace(c, q); c.strokeStyle = rgba(snow, .5 * (1 - k)); c.lineWidth = 2 * u; c.stroke(); c.restore();
        if (forets) pinede(c, X => { for (let i = 1; i < q.length; i++) if (q[i][0] >= X) { const [ax, ay] = q[i - 1], [bx, by] = q[i]; return ay + (by - ay) * Math.max(0, Math.min(1, (X - ax) / (bx - ax || 1))); } return q[q.length - 1][1]; }, -.02, 1.02, forets[0], forets[1], air(base, k), graine, forets[2]);
        nappe(c, brumeY, .06, .8); };
      const Y0 = .665, chemin = [[.66, Y0, .006], [.54, .69, .012], [.66, .725, .022], [.42, .77, .04], [.56, .835, .075], [.3, .93, .13], [.36, 1.02, .19]];
      const riviere = c => {
        const bord = s => chemin.map(([a, b, l]) => [W * (a + s * l), H * b]); const trc = (q, neuf) => { if (neuf) { c.beginPath(); c.moveTo(...q[0]); } else c.lineTo(...q[0]); for (let i = 1; i < q.length - 1; i++) c.quadraticCurveTo(q[i][0], q[i][1], (q[i][0] + q[i + 1][0]) / 2, (q[i][1] + q[i + 1][1]) / 2); c.lineTo(...q[q.length - 1]); };
        trc(bord(-1), true); trc(bord(1).reverse(), false); c.closePath(); c.fillStyle = lin(c, 0, H * Y0, 0, H, [[0, melange(P.reflet, brume, .25)], [.45, P.ciel[3]], [1, melange(P.ciel[2], om, .3)]]); c.fill(); };
      const val = c => { c.fillStyle = lin(c, 0, H * .66, 0, H, [[0, air(melange(s1, om, .3), .35)], [1, sn ? melange(snow, om, .35) : s3]]); trace(c, brise(XY([[-.1, .655], [.16, .675], [.4, .652], [.66, .668], [.86, .648], [1.1, .665]]), 31, .12)); c.lineTo(W + 9, H + 9); c.lineTo(-9, H + 9); c.fill(); nappe(c, .668, .03, .65); };
      const eauVive = t => { const n = chemin.length - 1; g.save(); g.globalCompositeOperation = 'screen'; for (let i = 0; i < 70; i++) { const r = de(1201 + i); r(); r(); r(); const q = (r() + t * (.012 + .01 * r())) % 1, z = q * n, j = Math.min(n - 1, Math.floor(z)), f = z - j, [a, b, l] = chemin[j], [a2, b2, l2] = chemin[j + 1], large = (l + (l2 - l) * f) * W, X = W * (a + (a2 - a) * f) + (r() - .5) * large * .9, Y = H * (b + (b2 - b) * f), k = Math.sin(t * (1.5 + 2 * r()) + i) * .5 + .5; g.fillStyle = rgba('#ffffff', (.1 + .5 * k) * Math.min(1, q * 6, (1 - q) * 6)); lame(g, X, Y, large * (.08 + .14 * r()) + 2 * u, (.6 + 1.8 * q) * u); } g.restore(); };
      const c3 = c => chaine(c, [[-.1, .56], [.08, .6], [.24, .575], [.42, .64], [.6, .655], [.76, .6], [.9, .615], [1.1, .56]], .52, 51, .665, [3, 8, .45]);
      const bordG = c => chaine(c, [[-.1, .66], [.06, .665], [.18, .71], [.34, .74], [.44, .8], [.5, .9], [.2, 1.1]].slice(0, 6).concat([[.5, 1.1]]), .2, 61, .8, [8, 20, .5]);
      const flanc = (c, pts, k, graine, f) => { const q = brise(XY(pts), graine, .1, 5); trace(c, q); c.closePath(); const col = sn ? melange(om, '#1d3050', .3) : s3; c.fillStyle = air(col, k); c.fill(); const haut = q.filter(p => p[1] < H * .99).sort((a, b) => a[0] - b[0]);
        pinede(c, X => { for (let i = 1; i < haut.length; i++) if (haut[i][0] >= X) { const [ax, ay] = haut[i - 1], [bx, by] = haut[i]; return ay + (by - ay) * Math.max(0, Math.min(1, (X - ax) / (bx - ax || 1))); } return haut[haut.length - 1][1]; }, f[3], f[4], f[0], f[1], air(col, k), graine, f[2]); };
      const g1 = c => { flanc(c, [[-.1, .69], [.14, .715], [.33, .755], [.4, .79], [.3, .82], [-.1, .86]], .28, 63, [7, 17, .42, -.05, .41]); };
      const d1 = c => { flanc(c, [[1.1, .665], [.9, .7], [.76, .735], [.62, .775], [.68, .8], [1.1, .85]], .2, 67, [8, 19, .42, .62, 1.05]); nappe(c, .81, .05, .55); };
      const g2 = c => { flanc(c, [[-.1, .8], [.08, .83], [.22, .88], [.24, .93], [.1, 1.05], [-.1, 1.1]], .03, 71, [18, 46, .5, -.05, .24]); };
      const d2 = c => { flanc(c, [[1.1, .79], [.92, .83], [.76, .89], [.66, .96], [.62, 1.1], [1.1, 1.1]], .03, 73, [18, 52, .5, .66, 1.05]); };
    return scene('La vallée', '', 67, cielP(P, hz, x), ajoute(P, hz, [[.6, haute], [0, c3], [0, val], [0, riviere], { vivant: eauVive }, [0, g1], [0, d1], [0, g2], [0, d2]], 2, x), P.etoiles); };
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
    const loin = k => melange(clairN(k), P.ciel[4], (1 - k) * .5);
    const p = [[.645, 30, 0, 3, 3, .5], [.69, 52, .25, 21, 6, .3], [.765, 76, .5, 44, 11, 0], [.87, 104, .75, 67, 19, 0], [1.0, 128, 1, 90, 30, .5]]
      .map(([y, taille, k, graine, v, flou]) => defile(y, taille, loin(k), melange(ombreN(k), P.ciel[4], (1 - k) * .35), graine, v, flou, sens));
    const fond = c => { ciel5(c, P, hz + .04); astreP(c, P, hz, x); };
    return scene('Au-dessus des nuages', '', 137, fond, ajoute(P, hz, calmeN ? p : [...p, lueurP(P, hz, x)], undefined, x), P.etoiles, grains(P, .5, 90)); };
  /* ====================== la page ====================== */
  /* les lieux et leurs cinq moments ; chaque lieu s'ouvre sur le moment qu'il a approuvé */
  const LIEUX = [['dunes', LES_DUNES, 'nuit'], ['plage', PLAGE, 'couchant'], ['grandes', GRANDES_DUNES, 'couchant'], ['mer', PLEINE_MER, 'matin'], ['monts', MONTS, 'matin'], ['nuages', NUAGES, 'jour'], ['vallee', VALLEE, 'matin']];
  const HEURES = [['aube', 'Aube'], ['matin', 'Matin'], ['jour', 'Jour'], ['couchant', 'Couchant'], ['nuit', 'Nuit'], ['aurore', 'Aurores']];
  let i = 0, motif = null, t = 0, avant = 0, dernier = 0, faits = {};
  const choisi = LIEUX.map(l => l[2]);
  /* les trois choix en plus : la saison, le temps, les nuages. Un toucher passe au suivant */
  const CHOIX = { saison: [['ete', 'Été'], ['automne', 'Automne'], ['hiver', 'Hiver'], ['printemps', 'Printemps']], temps: [['clair', ''], ['pluie', 'Pluie'], ['arc', 'Arc-en-ciel'], ['brume', 'Brume']], nuees: [[1, ''], [2, 'Nuageux'], [3, 'Très nuageux'], [0, 'Ciel dégagé']] };
  const SIGNE = { ete: '', automne: '^', hiver: '*', printemps: '~' };
  const etat = k => k === 'saison' ? saison : k === 'temps' ? temps : nuees;
  const courant2 = () => { const [c, faire] = LIEUX[i], m = choisi[i] + SIGNE[saison], k = [c, m, temps, nuees].join('/'); if (!faits[k] && Object.keys(faits).length > 8) faits = {}; return faits[k] || (faits[k] = faire(m)); };
  const taille = () => { R = Math.min(2, devicePixelRatio || 1); W = toile.width = Math.round(innerWidth * R); H = toile.height = Math.round(innerHeight * R); u = Math.max(.6, Math.min(W, H * .62) / 390); motif = grain(); faits = {}; };
  const nom = document.getElementById('nom'), aimeB = document.querySelector('[data-a="aime"]'), heures = document.getElementById('heures'), aimes = new Set();
  const cleDe = () => LIEUX[i][0] + '-' + choisi[i];
  const choix = document.getElementById('choix');
  const dis = () => { document.getElementById('bascule').hidden = i >= 6; const s = courant2(), mots = [HEURES.find(h => h[0] === choisi[i])[1]];
    for (const b of choix.querySelectorAll('[data-c]')) { const k = b.dataset.c, l = CHOIX[k].find(v => v[0] === etat(k)); [...b.children].forEach(e => e.toggleAttribute('hidden', e.dataset.e !== String(etat(k)))); b.classList.toggle('on', etat(k) !== CHOIX[k][0][0]); b.disabled = k === 'nuees' && LIEUX[i][0] === 'nuages'; if (l[1] && !b.disabled) mots.push(l[1]); }
    nom.innerHTML = `${i + 1} · ${s.nom}<small>${mots.join(' · ')}</small>`; aimeB.classList.toggle('on', aimes.has(cleDe())); aimeB.setAttribute('aria-pressed', aimes.has(cleDe()));
    [...heures.children].forEach(b => { const on = b.dataset.h === choisi[i]; b.classList.toggle('on', on); b.setAttribute('aria-pressed', on); }); son.regle(); };
  /* le son d'ambiance, fabriqué sur place, coupé tant qu'on ne le demande pas : pluie, vagues ou vent */
  const son = (() => { let ac = null, pl, mer, vent, actif = false;
    const bruit = (brun) => { const n = ac.sampleRate * 3, buf = ac.createBuffer(1, n, ac.sampleRate), d = buf.getChannelData(0); let v = 0; for (let k = 0; k < n; k++) { const w = Math.random() * 2 - 1; v = (v + .02 * w) / 1.02; d[k] = brun ? v * 3.5 : w * .5; } const src = ac.createBufferSource(); src.buffer = buf; src.loop = true; src.start(); return src; };
    const voie = (brun, type, freq, houle = 0, vit = .1) => { const f = ac.createBiquadFilter(); f.type = type; f.frequency.value = freq; const onde = ac.createGain(), vol = ac.createGain(); vol.gain.value = 0; bruit(brun).connect(f); f.connect(onde); onde.connect(vol); vol.connect(ac.destination); if (houle) { const o = ac.createOscillator(), k = ac.createGain(); o.frequency.value = vit; k.gain.value = houle; o.connect(k); k.connect(onde.gain); o.start(); } return vol; };
    const regle = () => { if (!ac) return; const c = LIEUX[i][0], eau = ['plage', 'mer', 'monts', 'vallee'].includes(c) && saison !== 'hiver', p = actif && temps === 'pluie' && saison !== 'hiver';
      pl.gain.setTargetAtTime(p ? .16 : 0, ac.currentTime, .4); mer.gain.setTargetAtTime(actif && eau ? (c === 'monts' || c === 'vallee' ? .08 : .22) : 0, ac.currentTime, .6); vent.gain.setTargetAtTime(actif && !eau ? (saison === 'hiver' ? .2 : .11) : 0, ac.currentTime, .6); };
    return { regle, bascule() { actif = !actif; if (actif && !ac) { ac = new AudioContext(); pl = voie(false, 'bandpass', 2200); mer = voie(true, 'lowpass', 900, .75, .11); vent = voie(true, 'bandpass', 420, .5, .07); } if (actif) ac.resume(); regle(); return actif; } }; })();
  choix.addEventListener('click', e => { const b = e.target.closest('button'); if (!b) return; e.stopPropagation(); if (b.id === 'son') { const on = son.bascule(); b.classList.toggle('on', on); b.setAttribute('aria-pressed', on); return; }
    const k = b.dataset.c, l = CHOIX[k], v = l[(l.findIndex(x => x[0] === etat(k)) + 1) % l.length][0]; if (k === 'saison') saison = v; else if (k === 'temps') temps = v; else nuees = v; dis(); dernier = 0; });
  /* avant / après : la même vue, animée, dans la version d'avant */
  const bascule = document.getElementById('bascule'); let voirAvant = false;
  const compare = () => { [...bascule.children].forEach(b => { const on = (b.dataset.v === '1') === voirAvant; b.classList.toggle('on', on); b.setAttribute('aria-pressed', on); }); };
  bascule.addEventListener('click', e => { const b = e.target.closest('[data-v]'); if (b) { e.stopPropagation(); voirAvant = b.dataset.v === '1'; compare(); dernier = 0; } });
  const va = n => { i = (n + LIEUX.length) % LIEUX.length; try { localStorage.setItem('paysages15', i); } catch { /* rien */ } dis(); dernier = 0; };
  let base = null; (async () => { try { base = await window.claude?.use?.('db') || null; if (!base) return; const r = await base.collection('choix').get(); for (const d of r.docs) { const x = d.data(); if (x.aime) aimes.add(x.style); } dis(); } catch { /* la page marche sans */ } })();
  const actes = { avant: () => va(i - 1), apres: () => va(i + 1), voir: () => document.body.classList.add('seul'),
    aime: () => { const k = cleDe(), on = !aimes.has(k); on ? aimes.add(k) : aimes.delete(k); dis(); base?.doc('choix/' + k).set({ style: k, nom: courant2().nom, aime: on, le: new Date().toISOString() }).catch(() => {}); } };
  document.getElementById('cote').addEventListener('click', e => { const b = e.target.closest('[data-a]'); if (b) { e.stopPropagation(); actes[b.dataset.a](); } });
  heures.addEventListener('click', e => { const b = e.target.closest('[data-h]'); if (b) { e.stopPropagation(); choisi[i] = b.dataset.h; dis(); dernier = 0; } });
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
  const tour = ms => { requestAnimationFrame(tour); if (document.hidden || ms - avant < 30) return; const d = Math.min(.1, (ms - avant) / 1000); avant = ms; if (!calme) t += d;
    voix(t); if (calme && dernier) return; dernier = ms; if (voirAvant && window.AVANT && i < 6) { AVANT.peins(i, choisi[i] === 'aube' ? 'matin' : choisi[i], t, W, H, u, saison === 'hiver' ? 'neige' : temps === 'pluie' ? 'pluie' : ''); return; }
    const s = courant2(); if (!s.c) s.fais(); s.peins(t); g.fillStyle = motif; g.fillRect(0, 0, W, H); };
  taille(); try { i = +localStorage.getItem('paysages15') || 0; } catch { /* rien */ } const [h, m] = location.hash.slice(1).split('.'); if (+h) i = +h - 1; if (!LIEUX[i]) i = 0; if (m) { const [mm, sa, te, nu] = m.split('+'); choisi[i] = mm; if (sa) saison = sa; if (te) temps = te; if (nu) nuees = +nu; } va(i); requestAnimationFrame(tour);
})();
