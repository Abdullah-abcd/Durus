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

  /* 1. rubans, sur des dunes au couchant */
  const RUBANS = scene('Rubans', 'Longs fuseaux éclairés par-dessous', 3,
    c => { ciel(c, [[0, '#3f3a66'], [.28, '#8a6390'], [.52, '#d97c85'], [.68, '#f6a283'], [1, '#f6a283']]); halo(c, W * .5, H * .66, W * .9, '#ffd0a0', .55); },
    [[.5, c => { for (const [x, y, l, h] of [[.22, .46, .95, 17], [.8, .5, .8, 12], [.72, .36, .72, 14], [.18, .565, .6, 8], [.62, .6, .5, 6], [.3, .28, .42, 7]]) modele(c, fuseau(c, W * x, H * y, W * l, h * u), H * y - h * u, H * y + 4 * u, ['#ffd0ac', '#ffab90'], ['#a86a98', '#c9798f'], 3, -5); }, .02, 22],
     [2, c => { dune(c, W * .8, H * .64, W * .55, W * .6, H * .76, ['#e08b8b', '#c77486'], ['#865c88', '#9a6789'], '#ea9385'); }],
     [1, c => dune(c, W * .3, H * .69, W * .7, W * .85, H * .9, ['#ff9a76', '#d96a72'], ['#5f4c83', '#7c5684'], '#cf6f7c')],
     [.7, c => dune(c, W * .86, H * .8, W * .95, W * .5, H * 1.08, ['#e5735f', '#8c3f5e'], ['#3a2f5f', '#3d2b55'], '#59335a')]]);
  /* 2. un grand dôme, sur la mer */
  const DOME = scene('Grand dôme', 'Un seul beau nuage, sur la mer', 9,
    c => { const hz = H * .7; ciel(c, [[0, '#2d4a86'], [.34, '#5c74ae'], [.56, '#d795a4'], [.7, '#ffd4a2'], [1, '#ffd4a2']]); halo(c, W * .2, hz, W * .9, '#ffe0a8', .7); },
    [[.6, c => soleil(c, W * .22, H * .625, W * .075)],
     [.5, c => { const x = W * .66, y = H * .697, l = W * 1.02, h = H * .24; modele(c, dome(c, x, y, l, h, [[-.3, .34, .42], [-.08, .46, .8], [.14, .4, 1], [.33, .32, .56], [-.42, .18, .22], [.44, .16, .26]]), y - h, y, ['#fff0d8', '#f7ab98'], ['#e2a5ae', '#8d78a8'], 15, 13, 5);
        modele(c, dome(c, W * .46, y + 3 * u, W * .66, H * .085, [[-.3, .36, .6], [-.02, .42, 1], [.27, .38, .7]]), y - H * .085, y, ['#ffd9bc', '#e992a0'], ['#b782a6', '#75689c'], 10, 9, 3); }, .012, 12],
     [.6, c => eau(c, H * .7, [[0, '#e8a58c'], [.16, '#9d6f96'], [.5, '#4b4b80'], [1, '#1d2552']], W * .2, '#ffe2b0')],], .3);
  /* 3. mer de nuages, des sommets qui en sortent */
  const MERDN = scene('Mer de nuages', 'On est au-dessus, au matin', 21,
    c => { ciel(c, [[0, '#24407a'], [.3, '#4f78b0'], [.5, '#a9bcd6'], [.6, '#ffdcc0'], [1, '#ffdcc0']]); halo(c, W * .68, H * .6, W * .85, '#fff0cc', .8); },
    [[.3, c => soleil(c, W * .68, H * .565, W * .08)],
     [.8, c => modele(c, banc(c, H * .635, H * .04, 4), H * .59, H * .72, ['#fff2e0', '#f3c6c2'], ['#e7bcc4', '#c7abc8'], -7, 8, 2), .016, 18],
     [1, c => dune(c, W * .2, H * .585, W * .34, W * .46, H * .78, ['#e9a89a', '#a97894'], ['#59598e', '#6c6598'], '#d8b4c4')],
     [.6, c => modele(c, banc(c, H * .735, H * .055, 12), H * .68, H * .84, ['#ffeede', '#d8aec6'], ['#c6a2c4', '#8f86b8'], -9, 11, 3), .022, 20],
     [.6, c => dune(c, W * .86, H * .7, W * .42, W * .4, H * .93, ['#d9928e', '#73557f'], ['#3c3f74', '#453f70'], '#8d79a4')],
     [.6, c => modele(c, banc(c, H * .87, H * .07, 33), H * .8, H, ['#e8c4d8', '#6f6ba6'], ['#8d83b8', '#45497e'], -11, 14, 4), .028, 22]], .26);
  /* 4. volutes, une nuit de lune */
  const VOLUTES = scene('Volutes', 'Le vent dessine, la nuit', 23,
    c => { ciel(c, [[0, '#040a22'], [.34, '#0f2358'], [.56, '#2a4f8c'], [.7, '#6b8fc0'], [1, '#6b8fc0']]); halo(c, W * .7, H * .4, W * .8, '#bcd6ff', .5); points(c, 240, de(41), H * .55, .7, .55); },
    [[.4, c => { halo(c, W * .7, H * .4, W * .24, '#eaf2ff', .65); c.fillStyle = '#fdf6e4'; c.beginPath(); c.arc(W * .7, H * .4, W * .085, 0, TAU); c.fill(); }],
     [.5, c => { for (const [x, y, l, h, e] of [[-.1, .5, .95, .075, 16], [.34, .565, .86, .06, 12], [-.16, .625, .7, .045, 10], [.5, .325, .62, .035, 8]]) modele(c, volute(c, W * x, H * y, W * l, H * h, e * u), H * (y - h), H * y + e * u, ['#d5e6fb', '#7ba0d2'], ['#33558f', '#3f6399'], -3, 6, 2); }, .018, 18],
     [1.6, c => dune(c, W * .18, H * .66, W * .5, W * .6, H * .8, ['#6f8fc0', '#5a78ac'], ['#34508a', '#40598e'], '#6d8cbc')],
     [.8, c => dune(c, W * .74, H * .72, W * .8, W * .6, H * .93, ['#5e7fb6', '#2f4a80'], ['#1b2d5c', '#263a6a'], '#314a7e')],
     [.7, c => dune(c, W * .1, H * .83, W * .5, W * 1.0, H * 1.1, ['#33518a', '#10204a'], ['#0a1432', '#0b1634'], '#13224a')]], .5);
  /* 5. petits nuages en rangées, mer en plein jour */
  const RANGEES = scene('En rangées', 'Petits, de plus en plus loin', 31,
    c => { const hz = H * .69; ciel(c, [[0, '#1d63ad'], [.34, '#3f93c8'], [.56, '#8fcbd6'], [.69, '#eaf3d8'], [1, '#eaf3d8']]); halo(c, W * .86, H * .2, W * .8, '#fff6d0', .6); },
    [[.3, c => { for (const [x, y, l, k] of [[.2, .4, .46, 1], [.8, .465, .42, 2], [.42, .535, .3, 3], [.04, .59, .22, 1], [.72, .6, .2, 2], [.34, .642, .14, 3], [.94, .648, .12, 1], [.56, .668, .09, 2], [.16, .672, .08, 3]]) { const L = W * l, h = L * .3, d = [[[-.24, .42, .6], [.04, .5, 1], [.3, .38, .5]], [[-.28, .36, .5], [-.04, .44, .76], [.22, .46, 1]], [[-.2, .5, 1], [.14, .42, .7], [.34, .28, .4]]][k - 1]; modele(c, dome(c, W * x, H * y, L, h, d), H * y - h, H * y, ['#ffffff', '#f4ecd8'], ['#bcd6e4', '#86b4d4'], L / u * .02, L / u * .045, L / u * .012); } }, .014, 16],
     [.6, c => eau(c, H * .69, [[0, '#bfe0d6'], [.14, '#4ea6c0'], [.5, '#1f6d9c'], [1, '#0d3563']], W * .7, '#f4ffe8')],
     [.8, c => { dune(c, W * .86, H * .8, W * .8, W * .45, H * 1.08, ['#f0cf9a', '#b98a6c'], ['#4a5f86', '#35456c'], '#6b6a80'); }]], .12);
  /* 6. la grande tour, derrière les dunes, fin d'après-midi */
  const TOUR = scene('La tour', 'Un géant qui monte, or et violet', 51,
    c => { ciel(c, [[0, '#2a2c68'], [.3, '#4c5296'], [.56, '#c4789a'], [.72, '#ffc187'], [1, '#ffc187']]); halo(c, W * .06, H * .62, W, '#ffe1a0', .7); },
    [[.6, c => { const y = H * .8; modele(c, dome(c, W * .66, y, W * .9, H * .4, [[.02, .34, 1], [-.14, .34, .72], [.18, .36, .66], [-.3, .34, .42], [.34, .34, .38], [.06, .5, .82]]), y - H * .4, y, ['#ffe6bd', '#ff9d7e'], ['#b0749f', '#6a5590'], 22, 12, 9);
        modele(c, dome(c, W * .3, y, W * .72, H * .17, [[-.26, .36, .6], [.02, .4, 1], [.3, .34, .56]]), y - H * .17, y, ['#ffd2a8', '#f4857f'], ['#8f5f92', '#5d4a84'], 16, 9, 6); }, .01, 10],
     [2, c => dune(c, W * .12, H * .655, W * .5, W * .66, H * .78, ['#e08b8b', '#c77486'], ['#865c88', '#9a6789'], '#ea9385')],
     [1, c => dune(c, W * .76, H * .71, W * .8, W * .6, H * .92, ['#ffa070', '#d96a72'], ['#564580', '#72507f'], '#cf6f7c')],
     [.7, c => dune(c, W * .18, H * .83, W * .5, W * .95, H * 1.1, ['#dd6c5f', '#7e3a5e'], ['#332a58', '#34264e'], '#4e2e54')]]);

  /* ====================== la page ====================== */
  const LISTE = [RUBANS, DOME, MERDN, VOLUTES, RANGEES, TOUR], cle = ['rubans', 'dome', 'merdenuages', 'volutes', 'rangees', 'tour'];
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
