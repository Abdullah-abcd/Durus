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

  /* ---------- les nuages : une matière en bruit, éclairée d'un côté, comme dans les films d'animation peints ---------- */
  const alea2 = (x, y, s) => { let h = (x * 374761393 + y * 668265263 + s * 1442695041) | 0; h = Math.imul(h ^ (h >>> 13), 1274126177); return ((h ^ (h >>> 16)) >>> 0) / 4294967295; };
  const bruit = (x, y, s) => { const X = Math.floor(x), Y = Math.floor(y), fx = x - X, fy = y - Y, a = fx * fx * (3 - 2 * fx), b = fy * fy * (3 - 2 * fy); return mix(mix(alea2(X, Y, s), alea2(X + 1, Y, s), a), mix(alea2(X, Y + 1, s), alea2(X + 1, Y + 1, s), a), b); };
  /* des bosses rondes (distance au point le plus proche), de grosses à petites : le chou-fleur d'un cumulus */
  const bosses = (x, y, s) => { const X = Math.floor(x), Y = Math.floor(y); let m = 9; for (let j = -1; j < 2; j++) for (let i = -1; i < 2; i++) { const dx = X + i + alea2(X + i, Y + j, s) - x, dy = Y + j + alea2(X + i, Y + j, s + 1) - y, q = dx * dx + dy * dy; if (q < m) m = q; } return 1 - Math.min(1, Math.sqrt(m)); };
  const bouillon = (x, y, s) => bosses(x, y, s) * .56 + bosses(x * 2.2 + 5, y * 2.2 + 9, s + 7) * .28 + bosses(x * 4.7 + 3, y * 4.7 + 1, s + 13) * .12 + bruit(x * 9, y * 9, s + 19) * .09;
  const lisse = (a, b, v) => { const t = Math.max(0, Math.min(1, (v - a) / (b - a))); return t * t * (3 - 2 * t); };
  const hex = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16));
  /* x, y : le milieu de la base ; l, h : largeur et hauteur ; [ox, oy] : d'où vient la lumière ; teintes : ombre, milieu, clair, liseré */
  const cumulus = (c, x, y, l, h, graine, [ox, oy], teintes, fort = 1) => {
    const k = .72, m = h * .35, mx = l * .22, cw = Math.ceil((l + mx * 2) * k), ch = Math.ceil((h + m * 2) * k), [n, a] = toileN(cw, ch), d = a.createImageData(cw, ch), [o, mi, cl, li] = teintes.map(hex), r = de(graine * 7 + 3);
    /* la forme d'ensemble : une base large et quelques tours, de tailles très différentes */
    /* la forme d'ensemble : une base large, une grande tour, des épaules */
    const lobes = [[0, .12, .5, .17]], tx = (r() - .5) * .3;
    for (const [dx, cy, rx, ry] of [[0, .62, .15, .34], [-.17, .42, .15, .26], [.19, .36, .15, .24], [.04, .38, .2, .3], [-.32, .22, .13, .17], [.34, .2, .12, .15]]) lobes.push([tx + dx + (r() - .5) * .08, cy * (.8 + .35 * r()), rx * (.85 + .3 * r()), ry * (.85 + .3 * r())]);
    const f = 7.5 / l;
    const dens = (px, py) => { const nx = px / l, ny = -py / h; let e = -1; for (const [cx, cy, rx, ry] of lobes) { const q = 1 - Math.hypot((nx - cx) / rx, (ny - cy) / ry); if (q > e) e = q; }
      const wx = px * f + bruit(px * f * .9, py * f * .9, graine + 90) * .45, wy = py * f + bruit(px * f * .9, py * f * .9, graine + 91) * .45;
      return Math.max(-.6, e) * .8 + (bouillon(wx, wy, graine) - .46) * .95 - lisse(-.03, .09, -ny) * 1.6; };
    const pas = h * .075, grille = new Float32Array(cw * ch);
    for (let j = 0; j < ch; j++) for (let i = 0; i < cw; i++) grille[j * cw + i] = dens(i / k - mx - l / 2, j / k - m - h);
    const lu = (i, j) => { i = Math.max(0, Math.min(cw - 1, i | 0)); j = Math.max(0, Math.min(ch - 1, j | 0)); return grille[j * cw + i]; };
    for (let j = 0; j < ch; j++) for (let i = 0; i < cw; i++) { const v = grille[j * cw + i]; if (v <= -.03) continue;
      const q = pas * k, v1 = lu(i + ox * q, j + oy * q), v2 = lu(i + ox * q * 2.6, j + oy * q * 2.6), haut = 1 - (j / k - m) / h;
      const jour = Math.max(0, Math.min(1, .34 + (v - v1) * 1.35 * fort + (.3 - v2) * .55 + (haut - .45) * .45)), bord = (1 - lisse(.02, .22, v)) * lisse(.0, .45, v - v2);
      const t1 = lisse(.08, .55, jour), t2 = lisse(.52, .96, jour), p = (j * cw + i) * 4;
      for (let z = 0; z < 3; z++) d.data[p + z] = mix(mix(mix(o[z], mi[z], t1), cl[z], t2), li[z], bord * .7);
      d.data[p + 3] = 255 * lisse(-.03, .13, v) * (1 - .5 * lisse(.14, 0, haut)) * lisse(0, cw * .08, Math.min(i, cw - 1 - i)); }
    a.putImageData(d, 0, 0); c.drawImage(n, x - l / 2 - mx, y - h - m, l + mx * 2, h + m * 2);
  };
  /* des voiles fins et étirés, éclairés par-dessous : jamais de ronds */
  const voile = (c, x, y, l, ep, haut, bas, graine) => {
    const r = de(graine);
    for (let i = 0; i < 9; i++) { const w = l * (.35 + .65 * r()), cx = x + (r() - .5) * l * .7, cy = y + (r() - .5) * ep * u * 2.6, h = ep * u * (.25 + .75 * r()), a = .28 + .5 * r();
      c.fillStyle = lin(c, 0, cy - h, 0, cy + h * .7, [[0, rgba(haut, 0)], [.45, rgba(haut, a * .8)], [1, rgba(bas, a)]]);
      c.beginPath(); c.moveTo(cx - w / 2, cy); c.bezierCurveTo(cx - w * .18, cy - h * 1.3, cx + w * .12, cy - h * .7, cx + w / 2, cy - h * .15); c.bezierCurveTo(cx + w * .15, cy + h * .35, cx - w * .2, cy + h * .75, cx - w / 2, cy); c.fill(); }
  };
  /* ====================== 1. DUNES ====================== */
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
      const nues = couche(1.5, c => { voile(c, W * .2, H * .47, W * .95, 13, '#8d5f8c', '#ffb49a', 31); voile(c, W * .9, H * .405, W * .85, 10, '#7d5788', '#f39aa0', 5); voile(c, W * .62, H * .53, W * .7, 6, '#b06c86', '#ffcfa8', 8); voile(c, W * .12, H * .36, W * .5, 4, '#6f5286', '#d98aa8', 12); });
      const gros = couche(.6, c => { const L = [-.75, -.15], T = ['#8a5a92', '#d9788f', '#ffc3a0', '#fff0d0']; cumulus(c, W * .16, H * .612, W * 1.05, H * .26, 31, [.7, .45], T); cumulus(c, W * .97, H * .585, W * .8, H * .19, 5, [-.7, .45], T); cumulus(c, W * .78, H * .345, W * .5, H * .06, 12, [-.6, .8], ['#7a5a90', '#b46e94', '#f39aa0', '#ffd2b0']); });
      const loin = couche(2.2, c => { dune(c, W * .2, H * .6, W * .5, W * .55, H * .72, ['#d7848a', '#c77486'], ['#8d6089', '#9a6789'], '#ea9385'); dune(c, W * .82, H * .57, W * .45, W * .6, H * .72, ['#e08b8b', '#c77486'], ['#865c88', '#9a6789'], '#ea9385'); });
      const milieu = couche(1, c => dune(c, W * .66, H * .64, W * .75, W * .7, H * .86, ['#ff9a76', '#d96a72'], ['#5f4c83', '#7c5684'], '#cf6f7c'));
      const pres = couche(.7, c => { dune(c, W * .08, H * .74, W * .55, W * .95, H * .99, ['#f8876c', '#a94f68'], ['#46396c', '#5c4272'], '#8c4768'); dune(c, W * 1.02, H * .83, W * .95, W * .4, H * 1.12, ['#e5735f', '#8c3f5e'], ['#3a2f5f', '#3d2b55'], '#59335a'); });
      this.c = { fond, gros, nues, loin, milieu, pres }; this.e = etoiles(70, 3, H * .36); const r = de(11); this.sable = Array.from({ length: 70 }, () => [r(), r(), r()]);
    },
    peins(t) {
      const c = this.c; g.drawImage(c.fond, 0, 0); scintille(this.e, t); eclat(W * .5, H * .29, 9 * u * (1 + .15 * Math.sin(t * .8)), .95); derive(c.gros, t, .014, 14); derive(c.nues, t, .02, 26); g.drawImage(c.loin, 0, 0); g.drawImage(c.milieu, 0, 0);
      for (const [a, b, s] of this.sable) { const p = (a + t * (.012 + .018 * s)) % 1; g.fillStyle = `rgba(255,214,170,${.5 * Math.sin(p * Math.PI)})`; g.beginPath(); g.arc(W * p, H * (.66 + .2 * b) - 24 * u * Math.sin(p * 6 + b * 9), (.5 + s) * u, 0, TAU); g.fill(); }
      g.drawImage(c.pres, 0, 0);
    } };

  /* ====================== 2. SOMMETS : la même façon de dessiner, en montagnes ====================== */
  const pic = (c, px, py, g1, d1, bas, clair, ombre, brume) => {
    const h = bas - py, forme = () => { c.beginPath(); c.moveTo(px - g1, bas); c.bezierCurveTo(px - g1 * .62, bas - h * .22, px - g1 * .3, py + h * .3, px - 5 * u, py + 3 * u); c.quadraticCurveTo(px, py - 2 * u, px + 6 * u, py + 4 * u); c.bezierCurveTo(px + d1 * .28, py + h * .36, px + d1 * .6, bas - h * .2, px + d1, bas); c.lineTo(px + d1, H + 9); c.lineTo(px - g1, H + 9); c.closePath(); };
    forme(); c.fillStyle = lin(c, px, py, px + d1 * .4, bas, [[0, clair[0]], [1, clair[1]]]); c.fill();
    c.save(); forme(); c.clip(); c.beginPath(); c.moveTo(px, py - 4 * u); c.lineTo(px + d1 * .02, py + h * .2); c.quadraticCurveTo(px - g1 * .06, py + h * .36, px + d1 * .1, py + h * .55); c.quadraticCurveTo(px - g1 * .02, py + h * .76, px + d1 * .14, H + 9); c.lineTo(px - g1 - 9, H + 9); c.lineTo(px - g1 - 9, py - 9); c.closePath(); c.fillStyle = lin(c, px, py, px - g1 * .4, bas, [[0, ombre[0]], [1, ombre[1]]]); c.fill(); c.restore();
    c.fillStyle = lin(c, 0, bas - h * .55, 0, bas + h * .1, [[0, rgba(brume, 0)], [1, rgba(brume, .92)]]); forme(); c.fill();
  };
  const SOMMETS = { nom: 'Sommets', dit: 'Montagnes, matin clair',
    fais() {
      const fond = couche(0, c => { ciel(c, [[0, '#2c4a7c'], [.3, '#6a7fb4'], [.52, '#d6a9b8'], [.66, '#ffd3ae'], [1, '#ffd3ae']]); halo(c, W * .74, H * .6, W * .95, '#ffe4b8', .7); });
      const nues = couche(1.5, c => { voile(c, W * .3, H * .4, W * .9, 11, '#7d86b8', '#ffc9b0', 17); voile(c, W * .85, H * .33, W * .7, 7, '#6c79ac', '#f2b4b8', 23); voile(c, W * .66, H * .5, W * .6, 5, '#b890ac', '#ffe0c0', 3); });
      const gros = couche(.6, c => { const T = ['#7480b6', '#c3a3c2', '#ffe3cd', '#fffaf0']; cumulus(c, W * .3, H * .6, W * 1.2, H * .27, 77, [.75, .1], T); cumulus(c, W * 1.0, H * .5, W * .7, H * .13, 14, [-.4, .7], T); cumulus(c, W * .13, H * .27, W * .5, H * .065, 9, [.7, .6], ['#5f74ac', '#8f9cc6', '#f0d6da', '#fff4ea']); });
      const loin = couche(1.8, c => { pic(c, W * .2, H * .555, W * .5, W * .55, H * .73, ['#e3b0bd', '#cfa3bc'], ['#9a8fbc', '#a99cc4'], '#f0c3bc'); pic(c, W * .9, H * .535, W * .5, W * .5, H * .73, ['#e8b4ba', '#cfa3bc'], ['#948ab8', '#a99cc4'], '#f0c3bc'); });
      const milieu = couche(.9, c => pic(c, W * .63, H * .575, W * .72, W * .66, H * .84, ['#ffc3a2', '#c97f94'], ['#6b6aa6', '#84709f'], '#c89aae'));
      const pres = couche(.7, c => { pic(c, W * .06, H * .69, W * .6, W * .85, H * .97, ['#e79c92', '#8a5a80'], ['#43487f', '#4b4274'], '#6d5a8c'); pic(c, W * 1.0, H * .76, W * .85, W * .5, H * 1.08, ['#b9758a', '#5c3f6c'], ['#2f3563', '#2e2c56'], '#423a68'); });
      const nappe = couche(12, c => { const r = de(5); for (let i = 0; i < 8; i++) { c.fillStyle = 'rgba(255,226,212,.26)'; c.beginPath(); c.ellipse(r() * W, H * (.72 + .1 * r()), W * (.28 + .3 * r()), H * .016, 0, 0, TAU); c.fill(); } });
      this.c = { fond, gros, nues, loin, milieu, pres, nappe }; this.e = etoiles(40, 9, H * .24); const r = de(13); this.pollen = Array.from({ length: 34 }, () => [r(), r(), r()]);
    },
    peins(t) {
      const c = this.c; g.drawImage(c.fond, 0, 0); scintille(this.e, t); derive(c.gros, t, .013, 14); derive(c.nues, t, .02, 24); g.drawImage(c.loin, 0, 0); derive(c.nappe, t, .045, 30); g.drawImage(c.milieu, 0, 0); derive(c.nappe, t + 40, .033, 46); g.drawImage(c.pres, 0, 0);
      for (const [a, b, s] of this.pollen) { const y = 1 - ((b + t * (.003 + .007 * s)) % 1); g.fillStyle = `rgba(255,236,200,${(.2 + .45 * s) * Math.abs(Math.sin(t * s + a * 9))})`; g.beginPath(); g.arc(a * W + Math.sin(t * .3 + b * 20) * 20 * u, H * (.55 + .45 * y), (.6 + 1.2 * s) * u, 0, TAU); g.fill(); }
    } };

  /* ====================== 3. MER : deux caps, un soleil qui se couche ====================== */
  const MER = { nom: 'Mer', dit: 'Calme, soir doré',
    fais() {
      const hz = H * .675, sx = W * .5;
      const fond = couche(0, c => { ciel(c, [[0, '#2d2f63'], [.3, '#6f4f86'], [.5, '#d46d7e'], [.62, '#ffa878'], [.675, '#ffd9a0'], [1, '#ffd9a0']]); halo(c, sx, hz, W * .9, '#ffd59a', .75);
        c.fillStyle = lin(c, 0, hz, 0, H, [[0, '#e99a86'], [.16, '#a96a8c'], [.5, '#4e4478'], [1, '#1d2250']]); c.fillRect(0, hz, W, H - hz); halo(c, sx, hz, W * .55, '#ffd9a0', .5); });
      const astre = couche(1.2, c => { c.save(); c.beginPath(); c.rect(0, 0, W, hz); c.clip(); halo(c, sx, hz, W * .34, '#fff0c8', .85); c.fillStyle = '#fff1cc'; c.beginPath(); c.arc(sx, hz - 4 * u, W * .11, 0, TAU); c.fill(); c.restore(); });
      const nues = couche(1.5, c => { voile(c, W * .22, H * .5, W * .95, 12, '#8a4f7e', '#ffb08c', 41); voile(c, W * .85, H * .44, W * .85, 10, '#74477a', '#f58f92', 2); voile(c, W * .55, H * .575, W * .75, 6, '#c26c7c', '#ffd6a4', 29); voile(c, W * .1, H * .34, W * .6, 5, '#5c4278', '#c87898', 6); });
      const gros = couche(.6, c => { const T = ['#6a4583', '#cc6584', '#ffb184', '#fff0c4']; cumulus(c, W * .08, hz - H * .012, W * 1.0, H * .26, 41, [.7, .5], T); cumulus(c, W * .95, hz - H * .006, W * .95, H * .2, 63, [-.7, .5], T); cumulus(c, W * .66, H * .36, W * .65, H * .085, 2, [-.25, .95], ['#5b4280', '#9c5a8c', '#f08890', '#ffd0a8']); });
      const caps = couche(.8, c => { c.save(); c.beginPath(); c.rect(0, 0, W, hz + 2 * u); c.clip(); pic(c, W * .03, hz - H * .085, W * .4, W * .5, hz + 14 * u, ['#b9677c', '#8e5478'], ['#5d3f70', '#6a4574'], '#8e5c7e'); pic(c, W * .99, hz - H * .05, W * .36, W * .26, hz + 10 * u, ['#9a5a7a', '#7d4c74'], ['#543a6c', '#614070'], '#80507a'); c.restore(); });
      const sable = couche(.8, c => { dune(c, W * .02, H * .86, W * .5, W * 1.0, H * 1.04, ['#c9707a', '#5a345c'], ['#2c2650', '#2a2248'], '#3c2a52'); });
      this.c = { fond, astre, gros, nues, caps, sable }; this.hz = hz; this.sx = sx; this.e = etoiles(50, 51, H * .3); const r = de(19); this.reflets = Array.from({ length: 130 }, () => [r(), r(), r()]);
    },
    peins(t) {
      const c = this.c, hz = this.hz; g.drawImage(c.fond, 0, 0); scintille(this.e, t); g.drawImage(c.astre, 0, 0); derive(c.gros, t, .012, 12); derive(c.nues, t, .018, 22);
      /* le reflet : des traits fins en fuseau, serrés au loin, larges près de soi */
      for (const [a, b, s] of this.reflets) { const k = b ** 1.6, y = hz + 3 * u + k * (H - hz), demi = (4 + 34 * k * s) * u, x = this.sx + (a - .5) * W * (.14 + .75 * k) + Math.sin(t * .6 + a * 20) * 5 * u * k, v = (.25 + .65 * Math.abs(Math.sin(t * (.5 + s) + a * 40))) * (1 - k) ** .6 * (1 - Math.abs(a - .5) * 1.3);
        g.fillStyle = `rgba(255,222,172,${v.toFixed(3)})`; g.beginPath(); g.ellipse(x, y, demi, (.7 + 1.3 * k) * u, 0, 0, TAU); g.fill(); }
      g.drawImage(c.caps, 0, 0); g.drawImage(c.sable, 0, 0);
    } };

  /* ====================== 4. NUIT DE LUNE : les dunes, la nuit ====================== */
  const LUNE = { nom: 'Lune', dit: 'Dunes sous les étoiles',
    fais() {
      const lx = W * .72, ly = H * .5;
      const fond = couche(0, c => { ciel(c, [[0, '#050b24'], [.34, '#10235a'], [.56, '#2b4f8c'], [.68, '#6d8fbe'], [1, '#6d8fbe']]); halo(c, lx, ly, W * .8, '#bcd6ff', .5); points(c, 280, de(41), H * .55, .7, .55); });
      const lune = couche(.8, c => { halo(c, lx, ly, W * .26, '#eaf2ff', .6); const [n, a] = toileN(); a.fillStyle = '#fdf6e4'; a.beginPath(); a.arc(lx, ly, W * .075, 0, TAU); a.fill(); a.globalCompositeOperation = 'destination-out'; a.beginPath(); a.arc(lx - W * .036, ly - W * .022, W * .067, 0, TAU); a.fill(); c.drawImage(n, 0, 0); });
      const nues = couche(1.8, c => { voile(c, W * .28, H * .5, W * .9, 9, '#1d3a70', '#7ea6d0', 15); voile(c, W * .85, H * .565, W * .8, 7, '#27467c', '#a8c4e4', 33); });
      const gros = couche(.6, c => { const T = ['#152a5c', '#34558f', '#8fb0de', '#eef6ff']; cumulus(c, W * .2, H * .625, W * 1.0, H * .23, 19, [.8, -.45], T); cumulus(c, W * .98, H * .635, W * .75, H * .11, 27, [-.6, -.75], T); });
      const loin = couche(1.8, c => { dune(c, W * .22, H * .605, W * .5, W * .55, H * .72, ['#6f8fc0', '#5a78ac'], ['#34508a', '#40598e'], '#6d8cbc'); dune(c, W * .84, H * .59, W * .45, W * .6, H * .72, ['#7594c4', '#5a78ac'], ['#314c86', '#40598e'], '#6d8cbc'); });
      const milieu = couche(.9, c => dune(c, W * .36, H * .66, W * .7, W * .75, H * .87, ['#5e7fb6', '#2f4a80'], ['#1b2d5c', '#263a6a'], '#314a7e'));
      const pres = couche(.7, c => { dune(c, W * .94, H * .75, W * .9, W * .5, H * 1.0, ['#3e5c92', '#182a55'], ['#0f1c40', '#132148'], '#1a2b55'); dune(c, W * .05, H * .85, W * .5, W * .95, H * 1.12, ['#2c4576', '#0d1836'], ['#08112a', '#0a1330'], '#0f1a3a'); });
      this.c = { fond, lune, gros, nues, loin, milieu, pres }; this.e = etoiles(110, 23, H * .5); const r = de(11); this.sable = Array.from({ length: 40 }, () => [r(), r(), r()]);
    },
    peins(t) {
      const c = this.c; g.drawImage(c.fond, 0, 0); scintille(this.e, t); eclat(W * .22, H * .33, 5 * u, .6 + .4 * Math.sin(t)); g.drawImage(c.lune, 0, 0); derive(c.gros, t, .012, 12); derive(c.nues, t, .022, 26); g.drawImage(c.loin, 0, 0); g.drawImage(c.milieu, 0, 0); g.drawImage(c.pres, 0, 0);
      for (const [a, b, s] of this.sable) { const p = (a + t * (.008 + .012 * s)) % 1; g.fillStyle = `rgba(190,214,255,${.4 * Math.sin(p * Math.PI)})`; g.beginPath(); g.arc(W * p, H * (.68 + .2 * b) - 20 * u * Math.sin(p * 6 + b * 9), (.5 + s) * u, 0, TAU); g.fill(); }
    } };

  /* ====================== la page ====================== */
  const LISTE = [DUNES, SOMMETS, MER, LUNE], cle = ['dunes2', 'sommets', 'mer', 'lune'];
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
