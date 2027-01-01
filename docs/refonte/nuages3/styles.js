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
      const [f, ...l] = this.c; g.drawImage(f, 0, 0); if (this.nom === 'Sous la lune') scintille(this.e, t); for (const [img, v, a] of l) v ? derive(img, t, v, a) : g.drawImage(img, 0, 0);
      for (const [a, b, s] of this.p) { const p = (a + t * (.008 + .012 * s)) % 1; g.fillStyle = `rgba(255,226,190,${.4 * Math.sin(p * Math.PI)})`; g.beginPath(); g.arc(W * p, H * (.68 + .24 * b) - 18 * u * Math.sin(p * 6 + b * 9), (.5 + s) * u, 0, TAU); g.fill(); }
    } });
  const eau = (c, hz, stops, sx, lueur) => { c.fillStyle = lin(c, 0, hz, 0, H, stops); c.fillRect(0, hz, W, H - hz); halo(c, sx, hz, W * .55, lueur, .5); const r = de(19); for (let i = 0; i < 120; i++) { const a = r(), b = r() ** 1.6, q = r(), y = hz + 3 * u + b * (H - hz), demi = (4 + 34 * b * q) * u; c.fillStyle = rgba(lueur, (.6 - .45 * b) * (1 - Math.abs(a - .5) * 1.3)); c.beginPath(); c.ellipse(sx + (a - .5) * W * (.14 + .75 * b), y, demi, (.7 + 1.3 * b) * u, 0, 0, TAU); c.fill(); } };
  const soleil = (c, x, y, r, a = .85) => { halo(c, x, y, r * 3.4, '#fff0c8', a); c.fillStyle = '#fff3d0'; c.beginPath(); c.arc(x, y, r, 0, TAU); c.fill(); };

  /* ---------- les nuages : une forme fermée et ronde, même dessous (rien de coupé, rien de flou), une face claire, une face à l'ombre comme les dunes ---------- */
  /* contour : [x, y, gonflement] en parts de la largeur l et de la hauteur h, en tournant de la gauche par le haut puis le dessous */
  const contour = (c, x, y, l, h, pts) => () => { c.beginPath(); const P = pts.map(([a, b, k]) => [x + a * l, y + b * h, k]); c.moveTo(P[0][0], P[0][1]);
    P.forEach(([x0, y0, k], n) => { const [x1, y1] = P[(n + 1) % P.length], dx = x1 - x0, dy = y1 - y0; c.bezierCurveTo(x0 + dx * .04 + dy * k, y0 + dy * .04 - dx * k, x1 - dx * .04 + dy * k, y1 - dy * .04 - dx * k, x1, y1); }); c.closePath(); };
  /* lum : côté du soleil (1 à droite, -1 à gauche). crete : hauteur de la ligne d'ombre, en S comme la crête d'une dune */
  const nuage = (c, x, y, l, h, pts, { clair, ombre, bord, reflet, lueur, lum = 1, crete = .42, debout = false }) => {
    if (lueur) halo(c, x + lum * l * .2, y - h * .55, l * .75, lueur, .42);
    const f = contour(c, x, y, l, h, pts), e = Math.max(2, l * .03);
    c.save(); f(); c.fillStyle = bord; c.fill(); f(); c.clip();
    c.filter = `blur(${(1.6 * u).toFixed(1)}px)`; c.translate(-lum * e * .7, e); f(); c.filter = 'none'; c.fillStyle = lin(c, 0, y - h, 0, y + h * .2, [[0, clair[0]], [1, clair[1]]]); c.fill(); f(); c.clip(); c.translate(lum * e * .7, -e);
    const yc = y - h * crete; c.beginPath();
    if (debout) { const top = y - h * 1.1, H1 = h * 1.4, X = x + lum * l * .1; c.moveTo(X, top); c.bezierCurveTo(X - lum * l * .18, top + H1 * .34, X + lum * l * .2, top + H1 * .5, X - lum * l * .06, top + H1 * .72); c.bezierCurveTo(X - lum * l * .2, top + H1 * .86, X, top + H1 * .94, X - lum * l * .08, top + H1); c.lineTo(x - lum * l, top + H1); c.lineTo(x - lum * l, top); }
    else { c.moveTo(x - l, yc - lum * h * .06);
    c.bezierCurveTo(x - l * .3, yc - h * .2, x - l * .12, yc + h * .2, x + l * .1, yc + h * .06); c.bezierCurveTo(x + l * .26, yc - h * .08, x + l * .34, yc + h * .1, x + l, yc + lum * h * .06);
    c.lineTo(x + l, y + h); c.lineTo(x - l, y + h); }
    c.closePath(); c.fillStyle = lin(c, 0, (debout ? y - h * .7 : yc - h * .1), 0, y + h * .25, [[0, ombre[0]], [1, ombre[1]]]); c.filter = `blur(${(1.2 * u).toFixed(1)}px)`; c.fill(); c.filter = 'none';
    c.fillStyle = lin(c, 0, y - h * .18, 0, y + h * .24, [[0, rgba(reflet, 0)], [1, rgba(reflet, .75)]]); c.fillRect(x - l, y - h * .18, l * 2, h);
    c.restore();
  };
  /* des formes toutes différentes */
  const F = {
    droite: [[-.46, .06, .5], [-.34, -.26, .5], [-.08, -.44, .62], [.26, -.6, .5], [.45, -.2, .56], [.42, .12, .1]],
    tour: [[-.46, .06, .55], [-.3, -.26, .46], [-.14, -.48, .68], [.15, -.8, .42], [.25, -.46, .5], [.44, -.18, .58], [.42, .12, .1]],
    deux: [[-.45, .08, .55], [-.39, -.32, .66], [-.06, -.36, .2], [.02, -.34, .62], [.34, -.48, .5], [.46, .06, .14]],
    coussin: [[-.48, .04, .42], [-.3, -.4, .26], [.04, -.52, .24], [.4, -.3, .34], [.48, .08, .2]],
    galet: [[-.47, .1, .5], [-.16, -.44, .2], [.14, -.34, .28], [.46, -.08, .42], [.34, .16, .1]],
    dome: [[-.5, .08, .26], [-.34, -.16, .34], [-.2, -.5, .5], [.2, -.56, .34], [.34, -.2, .28], [.5, .08, .12]],
    petit: [[-.42, .08, .6], [-.24, -.32, .72], [.2, -.42, .62], [.42, .08, .14]]
  };
  const merOu = (c, hz, stops, sx, l) => eau(c, H * hz, stops, W * sx, l);
  const pose = (liste, style) => c => { for (const [forme, x, y, l, h, sens, s] of liste) nuage(c, W * x, H * y, W * l, W * l * h, sens < 0 ? F[forme] : F[forme], { ...style, ...(s || {}), lum: sens }); };
  /* le miroir d'une forme, pour ne jamais voir deux fois la même */
  F.gauche = F.droite.map(p => p); const miroir = f => { const n = f.length; return f.map((_, i) => { const j = (n - i) % n, [x, y] = f[j], k = f[(j - 1 + n) % n][2]; return [-x, y, k]; }); };
  F.tourG = miroir(F.tour); F.deuxG = miroir(F.deux);

  const JOUR = { clair: ['#ffffff', '#f4f1e4'], ombre: ['#b5d6e8', '#86b8da'], bord: '#fffdf0', reflet: '#bfeee0', lueur: '#dff4ff' };
  const BLEU = scene('Bleu, comme ton préféré', 'Les formes de droite, en trois tailles', 9,
    c => { ciel(c, [[0, '#1b5da8'], [.36, '#3d90c8'], [.57, '#8accd6'], [.7, '#eef4d6'], [1, '#eef4d6']]); halo(c, W * .86, H * .1, W * .8, '#fff6d0', .65); },
    [[.3, pose([['droite', .2, .6, .24, .62, 1], ['petit', .83, .64, .15, .62, 1]], JOUR), .006, 8],
     [.3, pose([['droite', .72, .29, .48, .66, 1], ['tour', .1, .43, .36, .66, 1], ['petit', .46, .5, .17, .6, 1]], JOUR), .012, 14],
     [.6, c => merOu(c, .7, [[0, '#bfe0d6'], [.14, '#4ea6c0'], [.5, '#1f6d9c'], [1, '#0d3563']], .7, '#f4ffe8')]], .08);
  const ROSE = { clair: ['#ffe6c6', '#ffbfa4'], ombre: ['#c9809f', '#8a689c'], bord: '#fff0cf', reflet: '#ffab88', lueur: '#ffc9a0' };
  const TOUR = scene('Une tête haute', 'Un nuage moyen, haut dans le ciel', 13,
    c => { ciel(c, [[0, '#32386e'], [.3, '#6d5a92'], [.55, '#d88590'], [.74, '#ffbe90'], [1, '#ffbe90']]); halo(c, W * .9, H * .68, W, '#ffdca6', .7); },
    [[.3, pose([['tour', .56, .37, .6, .68, 1]], ROSE), .009, 12],
     [.5, pose([['petit', .13, .47, .19, .6, 1], ['deux', .9, .53, .16, .55, 1]], ROSE), .014, 10],
     [2, c => dune(c, W * .1, H * .68, W * .5, W * .7, H * .82, ['#e08b8b', '#c77486'], ['#865c88', '#9a6789'], '#ea9385')],
     [1, c => dune(c, W * .72, H * .75, W * .8, W * .6, H * .95, ['#ff9a76', '#d96a72'], ['#564580', '#72507f'], '#cf6f7c')],
     [.7, c => dune(c, W * .1, H * .85, W * .5, W * .95, H * 1.1, ['#dd6c5f', '#7e3a5e'], ['#332a58', '#34264e'], '#4e2e54')]], .2);
  const OR = { clair: ['#fff4cf', '#ffd99a'], ombre: ['#e6a283', '#b57f94'], bord: '#fffbe0', reflet: '#ffdf9c', lueur: '#ffe6ad', crete: .3 };
  const COUSSIN = scene('Galets dorés', 'Formes lisses, presque sans bosses', 27,
    c => { ciel(c, [[0, '#4a62a0'], [.34, '#8d8fb8'], [.56, '#eeb39c'], [.72, '#ffe0a2'], [1, '#ffe0a2']]); halo(c, W * .28, H * .7, W * .9, '#fff0b8', .75); },
    [[.3, pose([['coussin', .34, .27, .56, .46, -1], ['galet', .82, .45, .4, .46, -1], ['galet', .13, .52, .22, .5, 1]], OR), .01, 14],
     [.6, c => soleil(c, W * .28, H * .655, W * .07)],
     [.6, c => merOu(c, .71, [[0, '#f6c995'], [.14, '#b98896'], [.5, '#5d5688'], [1, '#232a58']], .28, '#ffe6b0')]], .12);
  const LUNE = { clair: ['#c9d8ff', '#93a6e0'], ombre: ['#4a5596', '#333c74'], bord: '#eef4ff', reflet: '#6f86d0', lueur: '#8fa8ee', debout: true };
  const NUIT = scene('Sous la lune', 'Coupé en deux comme les dunes : clair et ombre', 33,
    c => { ciel(c, [[0, '#070b26'], [.36, '#16215a'], [.62, '#3d4a92'], [.78, '#8a86bc'], [1, '#8a86bc']]); halo(c, W * .78, H * .15, W * .7, '#cfdcff', .55); c.fillStyle = '#f6f3e4'; c.beginPath(); c.arc(W * .78, H * .15, W * .075, 0, TAU); c.fill(); },
    [[.3, pose([['deux', .28, .34, .5, .62, 1], ['petit', .82, .28, .22, .55, -1], ['droite', .74, .52, .38, .58, 1]], LUNE), .008, 12],
     [1.2, c => dune(c, W * .8, H * .68, W * .8, W * .6, H * .88, ['#8b93d0', '#5a64a8'], ['#2b3270', '#343a78'], '#7c7fbc')],
     [.8, c => dune(c, W * .22, H * .77, W * .6, W * .95, H * 1.04, ['#6d74b8', '#3c4486'], ['#1c2256', '#1e2252'], '#4a4f90')]], .55);
  const ETAGE = { clair: ['#fff1e4', '#f4c4c8'], ombre: ['#b7a0cc', '#8c86bc'], bord: '#fffaf0', reflet: '#f2b6c0', lueur: '#ffd9cf' };
  const FOND = { clair: ['#d9c6e4', '#b9aad6'], ombre: ['#9791c4', '#7f80b8'], bord: '#f3e6f4', reflet: '#c9a8cc', lueur: null };
  const RELIEF = scene('En relief', 'Trois formes l’une devant l’autre', 41,
    c => { ciel(c, [[0, '#28376e'], [.34, '#5868a4'], [.56, '#b293b8'], [.72, '#ffc6ae'], [1, '#ffc6ae']]); halo(c, W * .8, H * .7, W * .9, '#ffdcb4', .7); },
    [[.3, c => { nuage(c, W * .6, H * .33, W * .46, W * .34, F.tourG, { ...FOND, lum: 1 }); nuage(c, W * .39, H * .37, W * .44, W * .25, F.deux, { ...ETAGE, lum: 1 }); nuage(c, W * .65, H * .39, W * .42, W * .22, F.droite, { ...ETAGE, lum: 1 }); }, .009, 12],
     [.4, c => { nuage(c, W * .12, H * .56, W * .3, W * .15, F.coussin, { ...FOND, lum: 1 }); nuage(c, W * .22, H * .575, W * .2, W * .11, F.petit, { ...ETAGE, lum: 1 }); }, .013, 10],
     [.6, c => merOu(c, .7, [[0, '#f2b4a4'], [.14, '#9a7aa4'], [.5, '#47508a'], [1, '#151d48']], .78, '#ffdcc0')]], .14);
  const SOIE = { clair: ['#fff6e8', '#ffcdb4'], ombre: ['#d996a8', '#8f7cae'], bord: '#fffaf0', reflet: '#ffc2a0', lueur: '#ffd9b8', crete: .2 };
  const SOIR = scene('Le dôme refermé', 'Celui que tu aimais, en plus petit et en haut', 57,
    c => { ciel(c, [[0, '#213866'], [.34, '#4d649e'], [.57, '#c690a8'], [.72, '#ffd0a0'], [1, '#ffd0a0']]); halo(c, W * .22, H * .7, W * .9, '#ffe0a8', .7); },
    [[.8, c => nuage(c, W * .58, H * .34, W * .68, W * .46, F.dome, { ...SOIE, lum: -1 }), .009, 12],
     [.8, c => nuage(c, W * .2, H * .5, W * .28, W * .16, F.dome, { ...SOIE, lum: -1, lueur: null }), .014, 10],
     [.6, c => soleil(c, W * .22, H * .655, W * .07)],
     [.6, c => merSoir(c, H * .71, W * .22)]], .18);
  const merSoir = (c, hz, sx) => eau(c, hz, [[0, '#e8a58c'], [.16, '#9d6f96'], [.5, '#4b4b80'], [1, '#1d2552']], sx, '#ffe2b0');
  /* ====================== la page ====================== */
  const LISTE = [SOIR, BLEU, TOUR, NUIT, COUSSIN, RELIEF], cle = ['domeferme', 'bleu', 'tete', 'lune', 'galets', 'relief'];
  let i = 0, motif = null, t = 0, avant = 0, dernier = 0;
  const taille = () => { R = Math.min(1.6, devicePixelRatio || 1); W = toile.width = Math.round(innerWidth * R); H = toile.height = Math.round(innerHeight * R); u = Math.max(.6, Math.min(W, H * .62) / 390); motif = grain(); LISTE.forEach(s => (s.c = null)); };
  const nom = document.getElementById('nom'), aimeB = document.querySelector('[data-a="aime"]'), aimes = new Set();
  const dis = () => { const s = LISTE[i]; nom.innerHTML = `${i + 1} · ${s.nom}<small>${s.dit}</small>`; aimeB.classList.toggle('on', aimes.has(cle[i])); aimeB.setAttribute('aria-pressed', aimes.has(cle[i])); };
  const va = n => { i = (n + 6) % 6; try { localStorage.setItem('nuages3', i); } catch { /* rien */ } dis(); dernier = 0; };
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
  taille(); try { i = +localStorage.getItem('nuages3') || 0; } catch { /* rien */ } const h = +location.hash.slice(1); if (h) i = h - 1; va(i); requestAnimationFrame(tour);
})();
