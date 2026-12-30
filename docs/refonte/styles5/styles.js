/* Quatre manières de dessiner un fond, tout en code. Aucun être vivant. Des formes simples, des bords doux, une lumière qui se répand.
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
  /* un nuage rond : une silhouette, puis la lumière posée dessus, d'un seul côté */
  const nuage = (c, x, y, l, h, graine, ombre, clair, lx, ly) => {
    const r = de(graine), [n, a] = toileN(), boules = [];
    for (let i = 0; i < 26; i++) { const t = i / 25, b = Math.sin(t * Math.PI), rr = h * (.16 + .34 * b * (.6 + .6 * r())); boules.push([x - l / 2 + l * t + (r() - .5) * l * .05, y - rr * .45 - h * .42 * b * r(), rr]); }
    a.fillStyle = ombre; for (const [bx, by, br] of boules) { a.beginPath(); a.arc(bx, by, br, 0, TAU); a.fill(); } a.fillRect(x - l * .46, y - h * .2, l * .92, h * .24);
    a.globalCompositeOperation = 'source-atop';
    for (const [bx, by, br] of boules) { const d = a.createRadialGradient(bx + lx * br * .6, by + ly * br * .6, 0, bx + lx * br * .4, by + ly * br * .4, br * 1.15); d.addColorStop(0, rgba(clair, .85)); d.addColorStop(.55, rgba(clair, .35)); d.addColorStop(1, rgba(clair, 0)); a.fillStyle = d; a.beginPath(); a.arc(bx, by, br, 0, TAU); a.fill(); }
    c.drawImage(n, 0, 0);
  };
  const derive = (img, t, v, amp) => { const dx = Math.sin(t * v) * amp * u; g.drawImage(img, dx - amp * u, 0, W + amp * u * 2, H); };
  const grain = () => { const [c, x] = toileN(180, 180), r = de(7), d = x.createImageData(180, 180); for (let i = 0; i < d.data.length; i += 4) { const v = r() * 255; d.data[i] = d.data[i + 1] = d.data[i + 2] = v; d.data[i + 3] = 11; } x.putImageData(d, 0, 0); return g.createPattern(c, 'repeat'); };

  /* ====================== 1. DUNES : grands aplats, une face claire, une face à l'ombre ====================== */
  const dune = (c, px, py, gauche, droite, bas, clair, ombre, brume) => {
    const h = bas - py, pied = px + droite * .12;
    const forme = () => { c.beginPath(); c.moveTo(px - gauche, bas); c.bezierCurveTo(px - gauche * .55, bas - h * .12, px - gauche * .28, py + h * .25, px, py); c.bezierCurveTo(px + droite * .25, py + h * .22, px + droite * .55, bas - h * .1, px + droite, bas); c.lineTo(px + droite, H + 9); c.lineTo(px - gauche, H + 9); c.closePath(); };
    forme(); c.fillStyle = lin(c, px, py, px + droite * .5, bas + h * .6, [[0, clair[0]], [1, clair[1]]]); c.fill();
    c.save(); forme(); c.clip(); c.beginPath(); c.moveTo(px, py); c.bezierCurveTo(px - droite * .16, py + h * .3, px + droite * .3, py + h * .52, pied, py + h * .74); c.bezierCurveTo(pied - gauche * .14, py + h * .9, pied + droite * .1, bas, pied - gauche * .1, H + 9); c.lineTo(px - gauche - 9, H + 9); c.lineTo(px - gauche - 9, py); c.closePath();
    c.fillStyle = lin(c, px, py, px - gauche * .4, bas + h * .5, [[0, ombre[0]], [1, ombre[1]]]); c.fill(); c.restore();
    c.fillStyle = lin(c, 0, bas - h * .45, 0, bas + h * .25, [[0, rgba(brume, 0)], [1, rgba(brume, .7)]]); forme(); c.fill();
  };
  const DUNES = { nom: 'Dunes', dit: 'Grandes formes, deux tons',
    fais() {
      const fond = couche(0, c => { ciel(c, [[0, '#3f3a66'], [.28, '#8a6390'], [.52, '#d97c85'], [.68, '#f6a283'], [1, '#f6a283']]); halo(c, W * .5, H * .66, W * .9, '#ffd0a0', .55); });
      const nues = couche(5, c => { const d = 'rgba(116,82,122,.55)'; nuage(c, W * .12, H * .47, W * .6, H * .055, 31, d, '#e8919a', .3, -.8); nuage(c, W * .93, H * .39, W * .55, H * .05, 5, d, '#d98aa0', -.3, -.8); });
      const loin = couche(2.2, c => { dune(c, W * .2, H * .6, W * .5, W * .55, H * .72, ['#d7848a', '#c77486'], ['#8d6089', '#9a6789'], '#ea9385'); dune(c, W * .82, H * .57, W * .45, W * .6, H * .72, ['#e08b8b', '#c77486'], ['#865c88', '#9a6789'], '#ea9385'); });
      const milieu = couche(1, c => dune(c, W * .66, H * .64, W * .75, W * .7, H * .86, ['#ff9a76', '#d96a72'], ['#5f4c83', '#7c5684'], '#cf6f7c'));
      const pres = couche(.7, c => { dune(c, W * .08, H * .74, W * .55, W * .95, H * .99, ['#f8876c', '#a94f68'], ['#46396c', '#5c4272'], '#8c4768'); dune(c, W * 1.02, H * .83, W * .95, W * .4, H * 1.12, ['#e5735f', '#8c3f5e'], ['#3a2f5f', '#3d2b55'], '#59335a'); });
      this.c = { fond, nues, loin, milieu, pres }; this.e = etoiles(70, 3, H * .36); const r = de(11); this.sable = Array.from({ length: 70 }, () => [r(), r(), r()]);
    },
    peins(t) {
      const c = this.c; g.drawImage(c.fond, 0, 0); scintille(this.e, t); eclat(W * .5, H * .29, 9 * u * (1 + .15 * Math.sin(t * .8)), .95); derive(c.nues, t, .02, 26); g.drawImage(c.loin, 0, 0); g.drawImage(c.milieu, 0, 0);
      for (const [a, b, s] of this.sable) { const p = (a + t * (.012 + .018 * s)) % 1; g.fillStyle = `rgba(255,214,170,${.5 * Math.sin(p * Math.PI)})`; g.beginPath(); g.arc(W * p, H * (.66 + .2 * b) - 24 * u * Math.sin(p * 6 + b * 9), (.5 + s) * u, 0, TAU); g.fill(); }
      g.drawImage(c.pres, 0, 0);
    } };

  /* ====================== 2. BRUME : couches pâles, soleil bas, neige ====================== */
  const crete = (c, y, amp, graine, col, col2, sapins = 0) => {
    const r = de(graine), p = [r() * 6, r() * 6, r() * 6], f = x => y + amp * (Math.sin(x / W * 3.1 + p[0]) * .6 + Math.sin(x / W * 7 + p[1]) * .28 + Math.sin(x / W * 13 + p[2]) * .12);
    c.fillStyle = lin(c, 0, y - amp, 0, y + amp * 3, [[0, col], [1, col2]]); c.beginPath(); c.moveTo(-20, H); for (let x = -20; x <= W + 20; x += 6) c.lineTo(x, f(x)); c.lineTo(W + 20, H); c.fill();
    if (sapins) { c.fillStyle = col; for (let x = 0; x < W; x += (3 + r() * 7) * u) { const h = sapins * u * (.4 + r() * .9); c.beginPath(); c.moveTo(x - h * .24, f(x) + 4 * u); c.quadraticCurveTo(x, f(x) - h * .4, x, f(x) - h); c.quadraticCurveTo(x, f(x) - h * .4, x + h * .24, f(x) + 4 * u); c.fill(); } }
  };
  const tronc = (c, x, bas, ep, graine, col) => {
    const r = de(graine); c.fillStyle = col; c.beginPath(); c.moveTo(x - ep, bas); c.bezierCurveTo(x - ep * .62, bas - H * .25, x - ep * .5, H * .3, x - ep * .34, -20); c.lineTo(x + ep * .34, -20); c.bezierCurveTo(x + ep * .5, H * .3, x + ep * .62, bas - H * .25, x + ep, bas); c.quadraticCurveTo(x, bas + ep, x - ep, bas); c.fill();
    const branche = (bx, by, dx, dy, w, n) => { const ex = bx + dx, ey = by + dy; c.beginPath(); c.moveTo(bx, by - w); c.quadraticCurveTo(bx + dx * .5, by + dy * .15 - w, ex, ey); c.quadraticCurveTo(bx + dx * .5, by + dy * .35 + w, bx, by + w * 1.4); c.fill(); c.strokeStyle = 'rgba(244,226,255,.5)'; c.lineWidth = Math.max(1, w * .4); c.lineCap = 'round'; c.beginPath(); c.moveTo(bx + dx * .12, by + dy * .08 - w * 1.1); c.quadraticCurveTo(bx + dx * .5, by + dy * .16 - w, bx + dx * .8, by + dy * .7 - w * .5); c.stroke(); if (n > 0) { branche(bx + dx * .45, by + dy * .34, dx * .34, dy * .2 - H * .045, w * .5, n - 1); branche(bx + dx * .68, by + dy * .6, dx * .3, H * .012, w * .35, n - 1); } };
    const cote = x < W / 2 ? 1 : -1; for (let i = 0; i < 4; i++) branche(x, H * (.05 + i * .1 + r() * .04), cote * W * (.12 + r() * .16), -H * (.02 + r() * .06), ep * .26, 1);
  };
  const BRUME = { nom: 'Brume', dit: 'Couches pâles, soleil bas',
    fais() {
      const sx = W * .66, sy = H * .625;
      const fond = couche(0, c => { ciel(c, [[0, '#5d55a0'], [.26, '#9a6fb0'], [.46, '#e58aa8'], [.6, '#ffc095'], [1, '#ffc095']]); halo(c, sx, sy, W * 1.1, '#ffd9a0', .75);
        for (const [k, a] of [[3.6, .13], [2.5, .17], [1.7, .22]]) { c.fillStyle = `rgba(255,230,190,${a})`; c.beginPath(); c.arc(sx, sy, W * .09 * k, 0, TAU); c.fill(); } });
      const astre = couche(1.4, c => { halo(c, sx, sy, W * .3, '#fff0c8', .9); c.fillStyle = '#fff3d2'; c.beginPath(); c.arc(sx, sy, W * .085, 0, TAU); c.fill(); });
      const loin = couche(2.6, c => crete(c, H * .665, H * .028, 21, '#c9819f', '#e9a0a0'));
      const bois = couche(1.6, c => crete(c, H * .715, H * .022, 8, '#9a679b', '#c886a4', 30));
      const pres = couche(1.1, c => crete(c, H * .765, H * .016, 77, '#70558e', '#a678a8', 58));
      const neige = couche(.9, c => {
        const bosse = (y, a, b, col, col2, o) => { c.fillStyle = lin(c, 0, y - H * .07, 0, H, [[0, col], [1, col2]]); c.beginPath(); c.moveTo(-20, y + a); c.bezierCurveTo(W * .3, y - H * .07 + o, W * .6, y + H * .02, W + 20, y + b); c.lineTo(W + 20, H); c.lineTo(-20, H); c.fill(); };
        bosse(H * .81, H * .02, -H * .02, '#d8b4d6', '#8a78b8', H * .03); halo(c, W * .62, H * .8, W * .55, '#ffcf9e', .55);
        bosse(H * .89, -H * .03, H * .04, '#c3a8d8', '#64609e', 0); bosse(H * .965, H * .02, -H * .05, '#9d8cc6', '#4b4a84', H * .02); });
      const arbres = couche(.8, c => { tronc(c, W * .045, H * .9, W * .045, 4, '#392a5c'); tronc(c, W * .965, H * .84, W * .03, 9, '#4a3670'); });
      const loinArbre = couche(4, c => { tronc(c, W * .9, H * .77, W * .018, 15, 'rgba(138,97,156,.55)'); });
      const voile = couche(14, c => { const r = de(5); for (let i = 0; i < 9; i++) { c.fillStyle = 'rgba(255,214,200,.22)'; c.beginPath(); c.ellipse(r() * W, H * (.69 + .1 * r()), W * (.25 + .3 * r()), H * .014, 0, 0, TAU); c.fill(); } });
      this.c = { fond, astre, loin, bois, pres, neige, arbres, loinArbre, voile }; this.e = etoiles(30, 9, H * .2); const r = de(13); this.flocons = Array.from({ length: 90 }, () => [r(), r(), r()]);
    },
    peins(t) {
      const c = this.c; g.drawImage(c.fond, 0, 0); scintille(this.e, t); g.drawImage(c.astre, 0, 0); g.drawImage(c.loin, 0, 0); derive(c.voile, t, .045, 30); g.drawImage(c.bois, 0, 0); derive(c.voile, t + 40, .033, 44); g.drawImage(c.loinArbre, 0, 0); g.drawImage(c.pres, 0, 0); g.drawImage(c.neige, 0, 0); g.drawImage(c.arbres, 0, 0);
      for (const [a, b, s] of this.flocons) { const y = (b + t * (.012 + .022 * s)) % 1, x = (a * W + Math.sin(t * .5 + b * 30) * 14 * u); g.fillStyle = `rgba(255,244,250,${.35 + .45 * s})`; g.beginPath(); g.arc(x, y * H, (.5 + 1.7 * s * s) * u, 0, TAU); g.fill(); }
    } };

  /* ====================== 3. NUIT : horizon qui luit, étoiles, sapins en silhouette ====================== */
  const sapins = (c, base, amp, h, graine, col) => {
    const r = de(graine), p = r() * 6, sol = x => base + amp * Math.sin(x / W * 4 + p); c.fillStyle = col; c.beginPath(); c.moveTo(-20, H); for (let x = -20; x <= W + 20; x += 8) c.lineTo(x, sol(x)); c.lineTo(W + 20, H); c.fill();
    for (let x = -10; x < W + 10; x += h * (.12 + r() * .24) * u) { const t = h * u * (.45 + r() * .75), y = sol(x) + 5 * u, l = t * (.17 + r() * .05); c.beginPath(); c.moveTo(x, y - t); for (let i = 1; i <= 4; i++) { const k = i / 4; c.quadraticCurveTo(x + l * k * .35, y - t * (1 - k) - t * .04, x + l * k, y - t * (1 - k) * .92); c.lineTo(x + l * k * .45, y - t * (1 - k) * .95); } c.lineTo(x, y + 4 * u); for (let i = 4; i >= 1; i--) { const k = i / 4; c.lineTo(x - l * k * .45, y - t * (1 - k) * .95); c.lineTo(x - l * k, y - t * (1 - k) * .92); c.quadraticCurveTo(x - l * k * .35, y - t * (1 - k) - t * .04, x, y - t * (1 - k + .2)); } c.fill(); }
  };
  const mont = (c, pts, col, col2, bord) => { const chemin = () => { c.beginPath(); c.moveTo(-20, H); c.lineTo(-20, pts[0][1] * H); for (let i = 0; i < pts.length - 1; i++) { const [x, y] = pts[i], [x2, y2] = pts[i + 1]; c.bezierCurveTo((x + (x2 - x) * .45) * W, y * H, (x + (x2 - x) * .6) * W, y2 * H, x2 * W, y2 * H); } c.lineTo(W + 20, H); c.closePath(); };
    chemin(); c.fillStyle = lin(c, 0, H * .62, 0, H * .82, [[0, col], [1, col2]]); c.fill(); c.save(); chemin(); c.clip(); c.strokeStyle = bord; c.lineWidth = 9 * u; c.filter = `blur(${5 * u}px)`; chemin(); c.stroke(); c.restore(); };
  const NUIT = { nom: 'Nuit', dit: 'Horizon qui luit, étoiles',
    fais() {
      const fond = couche(0, c => { ciel(c, [[0, '#040a26'], [.34, '#0b2557'], [.58, '#1c5a86'], [.72, '#6fc0c4'], [.78, '#d6efd8'], [1, '#d6efd8']]); halo(c, W * .52, H * .76, W * .95, '#fff0cc', .8); points(c, 260, de(41), H * .55, .7, .55); });
      const nues = couche(6, c => { const d = 'rgba(30,86,130,.42)'; nuage(c, W * .18, H * .6, W * .85, H * .065, 12, d, '#7cc0cc', .2, -.9); nuage(c, W * .86, H * .66, W * .8, H * .06, 29, d, '#a6dccf', -.2, -.9); nuage(c, W * .62, H * .5, W * .7, H * .04, 44, 'rgba(22,58,108,.4)', '#3d7fae', 0, -.9); });
      const m1 = couche(1.6, c => mont(c, [[-.05, .75], [.14, .695], [.34, .76], [.52, .735], [.83, .675], [1.05, .74]], '#4597b4', '#8fd0c8', 'rgba(190,240,232,.5)'));
      const m2 = couche(1.1, c => mont(c, [[-.05, .73], [.2, .775], [.45, .79], [.7, .76], [1.05, .715]], '#1f5f8c', '#3c8aa4', 'rgba(130,215,220,.45)'));
      const bois = couche(.9, c => sapins(c, H * .825, H * .012, 62, 17, '#0c2a50'));
      const colline = couche(.9, c => { c.fillStyle = lin(c, 0, H * .84, 0, H, [[0, '#15426a'], [1, '#061331']]); c.beginPath(); c.moveTo(-20, H * .885); c.bezierCurveTo(W * .25, H * .84, W * .5, H * .93, W * .72, H * .9); c.bezierCurveTo(W * .88, H * .875, W, H * .87, W + 20, H * .86); c.lineTo(W + 20, H); c.lineTo(-20, H); c.fill(); halo(c, W * .5, H * .875, W * .4, '#6fc0c4', .25); });
      const devant = couche(.7, c => { sapins(c, H * 1.04, H * .02, 150, 63, '#030a1f'); c.clearRect(W * .24, 0, W * .5, H * .93); });
      this.c = { fond, nues, m1, m2, bois, colline, devant }; this.e = etoiles(110, 23, H * .5);
    },
    peins(t) {
      const c = this.c; g.drawImage(c.fond, 0, 0); scintille(this.e, t); eclat(W * .24, H * .31, 6 * u, .7 + .3 * Math.sin(t)); eclat(W * .8, H * .44, 4 * u, .6 + .4 * Math.sin(t * 1.3 + 2));
      const f = (t % 9) / 1.1; if (f < 1) { const x = W * (.92 - .5 * f), y = H * (.08 + .16 * f); for (let i = 0; i < 14; i++) { g.fillStyle = `rgba(255,248,230,${(1 - i / 14) * Math.sin(f * Math.PI)})`; g.beginPath(); g.arc(x + i * 5 * u, y - i * 1.7 * u, 1.6 * u * (1 - i / 18), 0, TAU); g.fill(); } }
      derive(c.nues, t, .025, 34); g.drawImage(c.m1, 0, 0); g.drawImage(c.m2, 0, 0); halo(g, W * .5, H * .79, W * .7, '#cdf3e0', .14 + .04 * Math.sin(t * .4)); g.drawImage(c.bois, 0, 0); g.drawImage(c.colline, 0, 0); g.drawImage(c.devant, 0, 0);
    } };

  /* ====================== 4. NUAGES : grands cumulus ronds, rochers, eau calme ====================== */
  const roc = (c, x, haut, l, bas, clair, ombre) => {
    const forme = () => { c.beginPath(); c.moveTo(x - l * .62, bas); c.lineTo(x - l * .5, haut + H * .07); c.quadraticCurveTo(x - l * .46, haut + H * .012, x - l * .22, haut + H * .008); c.lineTo(x + l * .1, haut - H * .012); c.quadraticCurveTo(x + l * .42, haut, x + l * .46, haut + H * .05); c.lineTo(x + l * .55, bas); c.closePath(); };
    forme(); c.fillStyle = lin(c, 0, haut, 0, bas, [[0, ombre], [1, '#b86a6e']]); c.fill(); c.save(); forme(); c.clip(); c.fillStyle = lin(c, x - l * .6, haut, x, bas, [[0, clair], [1, '#e88f78']]); c.beginPath(); c.moveTo(x - l, haut - H * .05); c.lineTo(x - l * .06, haut - H * .03); c.lineTo(x - l * .16, haut + (bas - haut) * .34); c.lineTo(x - l * .02, haut + (bas - haut) * .6); c.lineTo(x - l * .2, bas); c.lineTo(x - l, bas); c.fill(); c.restore();
  };
  const NUAGES = { nom: 'Nuages', dit: 'Grands ronds, lumière chaude',
    fais() {
      const eau = H * .84;
      const fond = couche(0, c => { ciel(c, [[0, '#2f7fa8'], [.3, '#63bcc4'], [.55, '#f4cfa0'], [.72, '#ffe6b0'], [1, '#ffe6b0']]); halo(c, W * .18, H * .68, W * 1.05, '#fff2c4', .85); });
      const grand = couche(1.6, c => { nuage(c, W * .7, H * .56, W * 1.15, H * .3, 3, '#e48e80', '#ffd2a4', -.75, .2); });
      const bas1 = couche(1.3, c => { nuage(c, W * .08, H * .72, W * .95, H * .17, 19, '#f0a387', '#ffeaba', .1, -.9); });
      const bas2 = couche(1, c => { nuage(c, W * .72, H * .83, W * 1.2, H * .14, 8, '#d97d7c', '#ffc295', -.6, -.7); nuage(c, W * .12, H * .86, W * .8, H * .1, 51, '#c96f78', '#ffb48e', .2, -.9); });
      const rocs = couche(.8, c => { roc(c, W * .86, H * .56, W * .24, eau + 4 * u, '#c96c6c', '#8e4664'); roc(c, W * 1.02, H * .68, W * .2, eau + 4 * u, '#b35a68', '#7a3b5e'); roc(c, W * .09, H * .75, W * .15, eau + 4 * u, '#b9626a', '#84425f'); roc(c, W * .24, H * .805, W * .09, eau + 4 * u, '#a95568', '#733a5a'); });
      const [eauC, x] = toileN(); { const scene = toileN(); for (const i of [fond, grand, bas1, bas2, rocs]) scene[1].drawImage(i, 0, 0); x.save(); x.translate(0, eau * 2); x.scale(1, -1); x.filter = `blur(${2.5 * u}px)`; x.drawImage(scene[0], 0, 0); x.restore(); x.clearRect(0, 0, W, eau); x.fillStyle = lin(x, 0, eau, 0, H, [[0, 'rgba(255,214,170,.12)'], [1, 'rgba(98,52,100,.72)']]); x.fillRect(0, eau, W, H - eau); }
      const bord = couche(.8, c => { c.fillStyle = '#5c2f52'; for (const [px, py, rx, ry] of [[.03, .995, .28, .045], [.95, 1, .34, .055], [.74, .965, .07, .014]]) { c.beginPath(); c.ellipse(W * px, H * py, W * rx, H * ry, 0, Math.PI, TAU); c.fill(); c.fillRect(W * (px - rx), H * py - 1, W * rx * 2, H); } });
      this.c = { fond, grand, bas1, bas2, rocs, eauC, bord }; this.eau = eau; const r = de(27); this.pollen = Array.from({ length: 34 }, () => [r(), r(), r()]);
    },
    peins(t) {
      const c = this.c, eau = this.eau; g.drawImage(c.fond, 0, 0); derive(c.grand, t, .02, 18); derive(c.bas1, t, .03, 26); derive(c.bas2, t + 30, .024, 20); g.drawImage(c.rocs, 0, 0);
      /* la chute d'eau, sur le grand rocher */
      const x0 = W * .842, y0 = H * .578, haut = eau - y0; g.filter = `blur(${1.2 * u}px)`; g.fillStyle = lin(g, 0, y0, 0, eau, [[0, 'rgba(255,240,226,.75)'], [1, 'rgba(255,240,226,.25)']]); g.beginPath(); g.moveTo(x0 - 3 * u, y0); g.lineTo(x0 + 4 * u, y0); g.lineTo(x0 + 9 * u, eau); g.lineTo(x0 - 6 * u, eau); g.fill(); g.filter = 'none';
      for (let i = 0; i < 16; i++) { const p = (i / 16 + t * .22) % 1; g.fillStyle = `rgba(255,255,255,${.55 * Math.sin(p * Math.PI)})`; g.beginPath(); g.ellipse(x0 + Math.sin(i * 7) * 4 * u, y0 + p * haut, 1.3 * u, 9 * u, 0, 0, TAU); g.fill(); }
      /* l'eau : le reflet, coupé en fines bandes qui ondulent */
      const pas = Math.max(2, 3 * u); for (let y = eau; y < H; y += pas) { const k = (y - eau) / (H - eau); g.drawImage(c.eauC, 0, y, W, pas + 1, Math.sin(y / (7 * u) + t * 1.2) * (1 + 5 * k) * u - 6 * u, y, W + 12 * u, pas + 1); }
      halo(g, x0, eau, 34 * u, '#fff4e4', .7); halo(g, W * .2, eau + 10 * u, W * .5, '#ffe3b0', .3 + .05 * Math.sin(t * .7)); g.drawImage(c.bord, 0, 0);
      for (const [a, b, s] of this.pollen) { const y = 1 - ((b + t * (.004 + .008 * s)) % 1); g.fillStyle = `rgba(255,236,190,${(.25 + .5 * s) * Math.abs(Math.sin(t * s + a * 9))})`; g.beginPath(); g.arc(a * W + Math.sin(t * .3 + b * 20) * 20 * u, H * (.45 + .55 * y), (.7 + 1.3 * s) * u, 0, TAU); g.fill(); }
    } };

  /* ====================== la page ====================== */
  const LISTE = [DUNES, BRUME, NUIT, NUAGES], cle = ['dunes', 'brume', 'nuit', 'nuages'];
  let i = 0, motif = null, t = 0, avant = 0, dernier = 0;
  const taille = () => { R = Math.min(1.6, devicePixelRatio || 1); W = toile.width = Math.round(innerWidth * R); H = toile.height = Math.round(innerHeight * R); u = Math.max(.6, Math.min(W, H * .62) / 390); motif = grain(); LISTE.forEach(s => (s.c = null)); };
  const nom = document.getElementById('nom'), aimeB = document.querySelector('[data-a="aime"]'), aimes = new Set();
  const dis = () => { const s = LISTE[i]; nom.innerHTML = `${i + 1} · ${s.nom}<small>${s.dit}</small>`; aimeB.classList.toggle('on', aimes.has(cle[i])); aimeB.setAttribute('aria-pressed', aimes.has(cle[i])); };
  const va = n => { i = (n + 4) % 4; try { localStorage.setItem('fonds5', i); } catch { /* rien */ } dis(); dernier = 0; };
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
