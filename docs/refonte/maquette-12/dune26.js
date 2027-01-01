/* Le sentier (maquette 26) : UNE seule grande dune. Son arête serpente du bas jusqu'au sommet, comme le vent la dessine ; chaque étape est posée sur un vrai virage.
   La lumière vient de la droite : chaque pixel connaît sa distance à l'arête, donc le sable s'assombrit et se ride tout seul.
   DUNE26.arete(noeuds, W, H, sommet)  les points de l'arête, du sommet au bas ;  DUNE26.peins(froid, chaud, …)  le même sable la nuit et au couchant. */
window.DUNE26 = (() => {
  'use strict';
  const mix = (a, b, t) => a + (b - a) * t, borne = (x, a = 0, b = 1) => x < a ? a : x > b ? b : x, doux = t => (t = borne(t)) * t * (3 - 2 * t);
  const hex = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16)), m3 = (a, b, t) => [mix(a[0], b[0], t), mix(a[1], b[1], t), mix(a[2], b[2], t)], rgb = (c, a = 1) => `rgba(${c[0] | 0},${c[1] | 0},${c[2] | 0},${a})`;
  /* entre deux virages : on quitte l'étape presque droit, on glisse en travers, on arrive par-dessous */
  const morceau = (p, q) => { const s = Math.sign(p[0] - q[0]) || 1, dy = q[1] - p[1], l = Math.abs(p[0] - q[0]); return [p, [p[0] + s * l * .2, p[1] + dy * .5], [q[0] - s * l * .16, q[1] - dy * .62], q]; };
  const points = (b, n = 36) => Array.from({ length: n + 1 }, (_, i) => { const t = i / n, u = 1 - t; return [0, 1].map(k => u ** 3 * b[0][k] + 3 * u * u * t * b[1][k] + 3 * u * t * t * b[2][k] + t ** 3 * b[3][k]); });
  const d = b => `M${b[0].map(x => x.toFixed(1)).join(' ')}C${b.slice(1).map(p => p.map(x => x.toFixed(1)).join(' ')).join(' ')}`;
  /* bruit très doux, sans motif qui se répète */
  const tir = (x, y) => { const s = Math.sin(x * 127.1 + y * 311.7) * 43758.5453; return s - Math.floor(s); };
  const bruit = (x, y) => { const i = Math.floor(x), j = Math.floor(y), a = doux(x - i), b = doux(y - j); return mix(mix(tir(i, j), tir(i + 1, j), a), mix(tir(i, j + 1), tir(i + 1, j + 1), a), b); };
  /* distance de chaque point à l'arête (deux passages, exact) */
  const distances = (pts, w, h) => { const G = 1e9, f = new Float32Array(w * h).fill(G); for (let i = 1; i < pts.length; i++) { const [a, b] = pts[i - 1], [c, e] = pts[i], n = Math.ceil(Math.hypot(c - a, e - b)) + 1; for (let k = 0; k <= n; k++) { const x = Math.round(mix(a, c, k / n)), y = Math.round(mix(b, e, k / n)); if (x >= 0 && y >= 0 && x < w && y < h) f[y * w + x] = 0; } }
    const passe = (n, lire, ecrire) => { const v = new Int32Array(n), z = new Float32Array(n + 1), g = new Float32Array(n); return k => { for (let q = 0; q < n; q++) g[q] = lire(k, q); let j = 0; v[0] = 0; z[0] = -G; z[1] = G; for (let q = 1; q < n; q++) { let s; do { const r = v[j]; s = (g[q] + q * q - g[r] - r * r) / (2 * q - 2 * r); } while (s <= z[j] && --j > -1); j++; v[j] = q; z[j] = s; z[j + 1] = G; } j = 0; for (let q = 0; q < n; q++) { while (z[j + 1] < q) j++; ecrire(k, q, (q - v[j]) ** 2 + g[v[j]]); } }; };
    const col = passe(h, (x, y) => f[y * w + x], (x, y, r) => { f[y * w + x] = r; }), lig = passe(w, (y, x) => f[y * w + x], (y, x, r) => { f[y * w + x] = r; }); for (let x = 0; x < w; x++) col(x); for (let y = 0; y < h; y++) lig(y); return f; };
  const SABLE = { /* [près de l'arête, loin] côté lumière, puis côté ombre ; en bas de la dune, puis en haut */
    chaud: { l: [['#ff9f6a', '#a94f74'], ['#ffc38c', '#c9708a']], o: [['#4b3068', '#6e4079'], ['#6d4a80', '#a2658c']], rim: '#ffeccb' },
    froid: { l: [['#6f69ab', '#36346d'], ['#a49ad0', '#5d5796']], o: [['#1f1f4c', '#2f2d64'], ['#383672', '#524d8c']], rim: '#d9d2ff' } };
  for (const s of Object.values(SABLE)) { s.l = s.l.map(p => p.map(hex)); s.o = s.o.map(p => p.map(hex)); s.rim = hex(s.rim); }

  const memo = new Map();
  /* toiles : {froid, chaud} ; nd : [x, y] de chaque étape, de bas en haut ; som : le sommet */
  const peins = (toiles, W, H, nd, som, arc) => {
    const cle = [W, H, nd.join()].join('|'); let r = memo.get(cle);
    if (!r) { const e = .5, w = Math.round(W * e), h = Math.round(H * e), dist = distances(arc.map(p => p.map(v => v * e)), w, h), haut = som[1], R = Math.min(2, devicePixelRatio || 1);
      /* le relief, une fois pour les deux lumières : 0 = au bord de l'arête, 1 = loin */
      const base = new Float32Array(w * h), grain = new Float32Array(w * h);
      for (let j = 0, i = 0; j < h; j++) { const y = j / e, voisins = nd.filter(p => Math.abs(p[1] - y) < 260); for (let k = 0; k < w; k++, i++) { const x = k / e, D = Math.sqrt(dist[i]) / e, n1 = bruit(x / 92 + 3, y / 58), n2 = bruit(x / 37 + 9, y / 21 + 4);
        let v = 1 - Math.exp(-D / 86); v += (n1 - .5) * .2 * Math.min(1, D / 30);
        /* à chaque virage, une épaule de sable part vers le bord : claire dessus, sombre dessous */
        for (const [px, py] of voisins) { const s = px > W / 2 ? 1 : -1, a = (x - px) * s; if (a <= -34) continue; const ye = py + 16 + .34 * a + .0016 * a * a, q = y - ye, f = doux((a + 34) / 70); v += f * (q > 0 ? .62 * Math.exp(-q / 46) * borne(q / 3) : -.2 * Math.exp(q / 34)); }
        base[i] = v; grain[i] = Math.sin(D / 2.3 + n1 * 9 + n2 * 2) * .05 * doux((D - 6) / 26) * doux((130 - D) / 90) * doux((n2 - .25) * 2.2) + (tir(x, y) - .5) * .022; } }
      const champ = (S, cote) => { const c = document.createElement('canvas'); c.width = w; c.height = h; const g = c.getContext('2d'), im = g.createImageData(w, h), D = im.data; for (let j = 0, i = 0; j < h; j++) { const t = Math.pow(borne(1 - (j / e - haut) / (H - haut)), 1.2), a = m3(S[cote][0][0], S[cote][1][0], t), b = m3(S[cote][0][1], S[cote][1][1], t); for (let k = 0; k < w; k++, i++) { const v = borne(base[i], -.25, 1.35), z = 1 + grain[i] * (cote === 'l' ? 1 : .5), q = i * 4; for (let m = 0; m < 3; m++) D[q + m] = mix(a[m], b[m], v) * z; D[q + 3] = 255; } } g.putImageData(im, 0, 0); return c; };
      const contour = (g, bord) => { g.beginPath(); g.moveTo(-14, H + 9); g.lineTo(-14, som[1] + 232); g.bezierCurveTo(W * .12, som[1] + 188, W * .32, som[1] + 96, ...som); g.bezierCurveTo(W * .6, som[1] + 84, W * .84, som[1] + 158, W + 14, som[1] + 186); if (!bord) { g.lineTo(W + 14, H + 9); g.closePath(); } };
      const toile = nom => { const S = SABLE[nom], c = document.createElement('canvas'); c.width = Math.round(W * R); c.height = Math.round(H * R); const g = c.getContext('2d'); g.scale(R, R); g.imageSmoothingQuality = 'high'; g.save(); contour(g); g.clip(); g.drawImage(champ(S, 'o'), 0, 0, W, H);
        g.save(); g.beginPath(); g.moveTo(...arc[0]); for (const p of arc) g.lineTo(...p); g.lineTo(W + 20, H + 40); g.lineTo(W + 20, 0); g.lineTo(som[0], 0); g.closePath(); g.clip(); g.drawImage(champ(S, 'l'), 0, 0, W, H); g.restore();
        g.lineJoin = 'round'; for (const [l, a] of [[9, .07], [4, .12], [1.5, .5]]) { g.beginPath(); arc.forEach((p, i) => i ? g.lineTo(...p) : g.moveTo(...p)); g.strokeStyle = rgb(S.rim, a); g.lineWidth = l; g.stroke(); }
        g.restore(); return c; };
      r = { froid: toile('froid'), chaud: toile('chaud') }; memo.set(cle, r); if (memo.size > 3) memo.delete(memo.keys().next().value); }
    for (const k of ['froid', 'chaud']) { const c = toiles[k]; if (!c) continue; c.width = r[k].width; c.height = r[k].height; c.getContext('2d').drawImage(r[k], 0, 0); }
  };
  return { morceau, points, d, peins };
})();
