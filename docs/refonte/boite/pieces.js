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
