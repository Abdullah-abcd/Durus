/* Les moments de la journée, fabriqués à partir de la seule image de jour. Réglages communs à toutes les images ;
   une image n'ajoute que ses fenêtres (rectangles) et ses lueurs, et la place de la lune. */
window.Moments = (() => {
  const L = [ /* ombre et lumière : ce qu'on multiplie aux parties sombres et claires ; ciel : haut, milieu, horizon */
    { id: 'aube', nom: 'Aube', disque: true, ombre: [.68, .63, .90], lumiere: [1.05, .89, .85], sat: .95, ciel: [[72, 96, 168], [210, 148, 190], [255, 192, 150]], nuage: [[255, 216, 204], [190, 148, 196]], soleil: [255, 208, 165], etoiles: .12, feux: .35 },
    { id: 'jour', nom: 'Jour' },
    { id: 'coucher', nom: 'Coucher', disque: true, ombre: [.66, .43, .66], lumiere: [1.15, .80, .51], sat: 1.2, ciel: [[68, 78, 150], [236, 118, 106], [255, 194, 82]], nuage: [[255, 178, 112], [180, 94, 134]], soleil: [255, 168, 72], etoiles: 0, feux: .3 },
    { id: 'crepuscule', nom: 'Crépuscule', ombre: [.43, .40, .68], lumiere: [.74, .57, .74], sat: .95, ciel: [[38, 46, 106], [104, 84, 152], [230, 136, 140]], nuage: [[192, 138, 176], [102, 82, 142]], soleil: [255, 140, 120], etoiles: .45, feux: .85 },
    { id: 'nuit', nom: 'Nuit', ombre: [.22, .28, .50], lumiere: [.40, .50, .76], sat: .82, ciel: [[10, 18, 50], [22, 36, 84], [48, 66, 122]], nuage: [[66, 82, 134], [34, 46, 94]], soleil: null, etoiles: 1, feux: 1 },
  ];
  const toile = (w, h) => { const c = document.createElement('canvas'); c.width = w; c.height = h; return c; };
  const borne = v => v < 0 ? 0 : v > 1 ? 1 : v;
  /* le décor, les pièces et l'eau : une table de couleurs selon la clarté de chaque point */
  function* teinter(image, m, fenetres) { /* par petites tranches : jamais de saccade pendant que ça calcule */
    const c = toile(image.width, image.height), x = c.getContext('2d', { willReadFrequently: true });
    x.drawImage(image, 0, 0);
    const d = x.getImageData(0, 0, c.width, c.height), p = d.data, t = [0, 1, 2].map(k => Float32Array.from({ length: 256 }, (_, l) => m.ombre[k] + (m.lumiere[k] - m.ombre[k]) * l / 255));
    for (let i = 0; i < p.length; i += 4) {
      if (i && !(i % 480000)) yield;
      if (!p[i + 3]) continue;
      const l = (p[i] * 77 + p[i + 1] * 150 + p[i + 2] * 29) >> 8, s = m.sat;
      p[i] = (l + (p[i] - l) * s) * t[0][l]; p[i + 1] = (l + (p[i + 1] - l) * s) * t[1][l]; p[i + 2] = (l + (p[i + 2] - l) * s) * t[2][l];
    }
    if (fenetres && fenetres.length) { /* la forme exacte de chaque fenêtre : le trou sombre au milieu du rectangle */
      const a0 = toile(c.width, c.height).getContext('2d', { willReadFrequently: true }); a0.drawImage(image, 0, 0);
      for (const [fx0, fy0, fw0, fh0] of fenetres) {
        const fx = fx0 - 4, fy = fy0 - 4, fw = fw0 + 8, fh = fh0 + 8, o = a0.getImageData(fx, fy, fw, fh).data;
        const clarte = Float32Array.from({ length: fw * fh }, (_, i) => (o[i * 4] * 77 + o[i * 4 + 1] * 150 + o[i * 4 + 2] * 29) / 256);
        const milieu = [];
        for (let y = fh * .3 | 0; y < fh * .8; y++) for (let X = fw * .3 | 0; X < fw * .7; X++) milieu.push(clarte[y * fw + X]);
        milieu.sort((a, b) => a - b);
        const tri = Array.from(clarte).sort((a, b) => a - b), mur = tri[tri.length * .8 | 0], noir = milieu[milieu.length * .25 | 0], seuil = noir + (mur - noir) * .72;
        const dans = new Uint8Array(fw * fh), pile = [];
        const voir = (X, y) => { const i = y * fw + X; if (X >= 1 && X < fw - 1 && y >= 1 && y < fh - 1 && !dans[i] && clarte[i] < seuil) { dans[i] = 1; pile.push(i); } };
        for (let y = fh * .35 | 0; y < fh * .7; y++) for (let X = fw * .35 | 0; X < fw * .65; X++) voir(X, y);
        while (pile.length) { const i = pile.pop(), X = i % fw, y = i / fw | 0; voir(X + 1, y); voir(X - 1, y); voir(X, y + 1); voir(X, y - 1); }
        /* toute la fenêtre, sans trait oublié : une fenêtre est une forme bombée, on prend l'enveloppe de son intérieur sombre */
        const pts = [];
        for (let y = 0; y < fh; y++) { let a = -1, b = -1; for (let X = 0; X < fw; X++) if (dans[y * fw + X]) { if (a < 0) a = X; b = X; } if (a >= 0) pts.push([a, y], [b + 1, y], [a, y + 1], [b + 1, y + 1]); }
        pts.sort((p, q) => p[0] - q[0] || p[1] - q[1]);
        const tour = l => { const h = []; for (const p of l) { while (h.length > 1) { const [a, b] = h.slice(-2); if ((b[0] - a[0]) * (p[1] - a[1]) - (b[1] - a[1]) * (p[0] - a[0]) > 0) break; h.pop(); } h.push(p); } h.pop(); return h; };
        const env = tour(pts).concat(tour(pts.slice().reverse()));
        for (let y = 0; y < fh; y++) for (let X = 0; X < fw; X++) if (env.every((a, k) => { const b = env[(k + 1) % env.length]; return (b[0] - a[0]) * (y + .5 - a[1]) - (b[1] - a[1]) * (X + .5 - a[0]) >= 0; }) && env.length > 2) dans[y * fw + X] = 1;
        const part = (X, y) => { let n = 0; for (let k = -1; k <= 1; k++) for (let j = -1; j <= 1; j++) n += dans[(y + k) * fw + X + j] || 0; return n / 9; }; /* bord doux */
        for (let y = 0; y < fh; y++) for (let X = 0; X < fw; X++) {
          const q = X > 0 && X < fw - 1 && y > 0 && y < fh - 1 ? part(X, y) : 0; if (!q) continue;
          const i = ((fy + y) * c.width + fx + X) * 4, a = m.feux * Math.min(1, q * 1.5), bas = y / fh;
          p[i] += (255 - p[i]) * a; p[i + 1] += (214 - 50 * bas - p[i + 1]) * a; p[i + 2] += (130 - 60 * bas - p[i + 2]) * a;
        }
      }
    }
    yield; x.putImageData(d, 0, 0); return c;
  }
  /* le ciel à la hauteur y (0 = haut, 1 = horizon) */
  const teinteCiel = (m, v) => { const [a, b, z] = m.ciel, u = v < .55 ? v / .55 : (v - .55) / .45, [d, f] = v < .55 ? [a, b] : [b, z]; return d.map((q, k) => q + (f[k] - q) * borne(u)); };
  /* les nuages sont dessinés en entier par le moteur : jamais coupés, jamais troués, aux couleurs du moment */
  function peint(largeur, germe, m, filet) { /* le style des nuages peints des images : bosses crème, base plate effilée, ombre bleu pâle */
    const [clair, ombre] = m.nuage || [[254, 239, 222], [201, 227, 236]];
    const w = Math.round(largeur), h = Math.round(w * (filet ? .2 : .4)), bas = h - 4, c = toile(w, h), x = c.getContext('2d');
    const h1 = i => { const v = Math.sin((germe * 17 + i) * 78.233) * 43758.5; return v - Math.floor(v); };
    if (h1(9) > .5) { x.translate(w, 0); x.scale(-1, 1); }
    const rond = (u, r, haut) => { x.moveTo(w * u + w * r, bas - w * haut); x.arc(w * u, bas - w * haut, w * r, 0, 6.3); };
    const lentille = (u0, u1, y, e) => { const a = w * u0, b = w * u1; x.moveTo(a, y); x.bezierCurveTo(a + (b - a) * .12, y - e * 1.5, b - (b - a) * .3, y - e * 1.25, b, y); x.bezierCurveTo(b - (b - a) * .25, y + e * .25, a + (b - a) * .2, y + e * .25, a, y); };
    x.beginPath(); x.rect(0, 0, w, bas); x.save(); x.clip(); x.fillStyle = `rgb(${clair})`; x.beginPath();
    if (filet) { lentille(.02, .98, bas - 1, w * .045); lentille(.2 + .1 * h1(1), .7, bas - w * .035, w * .05); lentille(.38, .6 + .1 * h1(2), bas - w * .07, w * .04); }
    else {
      const k = i => .85 + .3 * h1(i);
      rond(.2, .1 * k(1), .06); rond(.39, .17 * k(2), .1); rond(.56, .12 * k(3), .11); rond(.69, .085 * k(4), .06); rond(.79, .048, .03); rond(.86, .03, .018);
      lentille(.02, .99, bas - 1, w * .05);
    }
    x.fill(); x.restore();
    x.globalCompositeOperation = 'source-atop'; x.fillStyle = `rgb(${ombre})`; x.beginPath();
    if (filet) { x.rect(0, bas - w * .018, w, w * .03); lentille(.25, .8, bas - w * .012, w * .022); }
    else { rond(.45 + .08 * h1(5), .13, -.045); rond(.23, .065, -.02); rond(.66, .05, -.008); x.rect(0, bas - w * .03, w, w * .04); }
    x.fill(); x.globalCompositeOperation = 'source-over'; x.setTransform(1, 0, 0, 1, 0, 0); x.clearRect(0, bas, w, 8);
    return c;
  }
  function nuage(largeur, germe, m, genre) {
    if (genre) return peint(largeur, germe, m, genre === 2);
    const [clair, ombre] = m.nuage || [[253, 240, 222], [196, 228, 236]];
    const w = Math.round(largeur), h = Math.round(w * .46), bas = h - 4, c = toile(w, h), x = c.getContext('2d');
    const h1 = i => { const v = Math.sin((germe * 13 + i) * 91.7) * 43758.5; return v - Math.floor(v); };
    const bosses = [[.14, .085], [.27, .13], [.44, .19], [.61, .165], [.76, .12], [.88, .075]].map(([u, r], i) => [w * u, w * r * (.82 + .3 * h1(i))]);
    const forme = (dx, dy, k, socle) => { x.beginPath(); for (const [cx, R] of bosses) { x.moveTo(cx + dx + R * k, bas - R * .72 + dy); x.arc(cx + dx, bas - R * .72 + dy, R * k, 0, 6.3); } if (socle) x.roundRect(w * .02, bas - w * .085, w * .96, w * .085, w * .042); x.fill(); };
    x.fillStyle = `rgb(${ombre})`; forme(0, 0, 1, true);           // une seule forme, à base plate
    x.globalCompositeOperation = 'source-atop';                   // puis la lumière par-dessus, sans sortir de la forme
    x.fillStyle = `rgb(${clair})`; forme(-w * .012, -w * .038, .97, false);
    x.beginPath(); x.rect(0, bas - w * .1, w, w * .055); x.fill();
    x.globalCompositeOperation = 'source-over'; x.clearRect(0, bas, w, 8);
    return c;
  }
  const graine = i => { const v = Math.sin(i * 91.7) * 43758.5; return v - Math.floor(v); };
  /* le temps est continu : u va de 0 (aube) à 5 (l'aube suivante). Tout se déduit de u. */
  const mel = (a, b, q) => a + (b - a) * q, mel3 = (a, b, q) => a.map((v, k) => Math.round(mel(v, b[k], q)));
  const doux = q => { q = borne(q); return q * q * (3 - 2 * q); };
  const ARRETS = [0, .28, .55, .78, 1];
  function cielDe(m, S, bas) { /* cinq couleurs du haut à l'horizon ; le jour prend celles de l'image */
    if (m.id !== 'jour') return ARRETS.map(v => teinteCiel(m, v));
    return ARRETS.map(v => { const y = v * bas, c = S.ciel; let i = 0; while (i < c.length - 2 && c[i + 1][0] < y) i++; const [y0, ...a] = c[i], [y1, ...b] = c[i + 1] || c[i]; return mel3(a, b, borne((y - y0) / ((y1 - y0) || 1))); });
  }
  function instant(u) {
    const i = Math.floor(u) % 5, j = (i + 1) % 5, q = doux(u - Math.floor(u)), a = L[i], b = L[j];
    const de = (k, d) => mel(a[k] ?? d, b[k] ?? d, q);
    return { u, i, j, q, a, b, feux: de('feux', 0), etoiles: de('etoiles', 0), lumiere: a.lumiere || b.lumiere ? mel3((a.lumiere || [1, 1, 1]).map(v => v * 100), (b.lumiere || [1, 1, 1]).map(v => v * 100), q).map(v => v / 100) : null,
      nuage: mel3((a.nuage || [[253, 240, 222]])[0], (b.nuage || [[253, 240, 222]])[0], q), nuit: (i === 3) ? q : i === 4 ? 1 - q : 0, jour: i === 0 ? q : i === 1 ? 1 - q : 0 };
  }
  /* où est le soleil : il se lève derrière les murs à gauche, monte, se couche à droite, puis reste caché */
  function soleil(S, u) {
    const [x0, y0] = S.lever, [x2, y2] = S.coucher, haut = 190, x1 = (x0 + x2) / 2, c = 2 * haut - (y0 + y2) / 2;
    if (u <= 2) { const t = u / 2; return [mel(mel(x0, x1, t), mel(x1, x2, t), t), mel(mel(y0, c, t), mel(c, y2, t), t)]; }
    if (u <= 3) { const t = u - 2; return [x2 + 30 * t, y2 + 230 * t]; }
    if (u < 4.3) return null;
    const t = (u - 4.3) / .7; return [x0 - 30 * (1 - t), y0 + 230 * (1 - t)];
  }
  /* le soleil arrive et repart en douceur : sa lumière ne s'allume ni ne s'éteint jamais d'un coup */
  const presence = u => u >= 4 ? doux((u - 4.3) / .6) : u > 2.4 ? 1 - doux((u - 2.4) / .6) : 1;
  function lune(S, u) { /* jamais avec le soleil : elle monte après son coucher et s'efface avant son lever */
    if (u < 2.7 || u > 4.55) return null;
    const [x, y] = S.astre, m = doux((u - 2.7) / 1.1);
    return [x - 70 * (1 - m) + 40 * Math.max(0, u - 4), y + 430 * (1 - m), doux((u - 2.7) / .5) * (1 - doux((u - 4.15) / .4))];
  }
  function astres(c, T, S, t, bas) {
    const sol = soleil(S, T.u);
    const eclat = (m, d) => m.soleil || d;
    const chaud = mel3(eclat(T.a, [255, 226, 180]), eclat(T.b, [255, 226, 180]), T.q), force = mel(T.a.soleil ? 1 : 0, T.b.soleil ? 1 : 0, T.q);
    if (force > .01) { /* la lueur chaude suit le soleil */
      const gx = sol ? sol[0] : T.u >= 3.9 ? S.lever[0] - 30 : S.coucher[0], g = c.createRadialGradient(gx, bas, 0, gx, bas, 620), k = chaud.join(',');
      g.addColorStop(0, `rgba(${k},${.95 * force})`); g.addColorStop(.3, `rgba(${k},${.45 * force})`); g.addColorStop(1, `rgba(${k},0)`);
      c.fillStyle = g; c.fillRect(0, 0, 941, 1672);
    }
    if (T.etoiles > .01) {
      c.fillStyle = '#fff6e0';
      for (let i = 0; i < 130; i++) {
        const y = graine(i + 500) * bas * .72, r = .9 + 2.1 * graine(i + 900) ** 3;
        c.globalAlpha = T.etoiles * (.45 + .4 * graine(i + 40)) * (.8 + .2 * Math.sin(t * (.6 + graine(i)) + i)) * (1 - y / bas);
        c.beginPath(); c.arc(graine(i) * 941, y, r, 0, 6.3); c.fill();
      }
      c.globalAlpha = 1;
    }
    if (sol) {
      const [sx, sy] = sol, pres = doux((sy - 250) / 450), k = chaud.join(',');
      const h = c.createRadialGradient(sx, sy, 40, sx, sy, 250); h.addColorStop(0, `rgba(${k},${.3 + .5 * pres})`); h.addColorStop(1, `rgba(${k},0)`);
      c.globalAlpha = presence(T.u); c.fillStyle = h; c.fillRect(sx - 250, sy - 250, 500, 500); c.globalAlpha = 1;
      c.fillStyle = `rgb(${mel3([255, 250, 232], [255, 232, 176], pres)})`; c.beginPath(); c.arc(sx, sy, mel(38, 54, pres), 0, 6.3); c.fill();
    }
    if (T.etoiles > .5) { /* une étoile filante, rarement */
      const n = Math.floor(t / 23), q = (t / 23 - n) * 23 / 1.1;
      if (q < 1) {
        const x = 120 + 620 * graine(n + 7) + 260 * q, y = 60 + 220 * graine(n + 31) + 120 * q, d = c.createLinearGradient(x - 130, y - 60, x, y);
        d.addColorStop(0, 'rgba(255,246,224,0)'); d.addColorStop(1, `rgba(255,246,224,${Math.sin(q * 3.14) * T.etoiles})`);
        c.strokeStyle = d; c.lineWidth = 2.5; c.lineCap = 'round'; c.beginPath(); c.moveTo(x - 130, y - 60); c.lineTo(x, y); c.stroke();
      }
    }
    const l = lune(S, T.u);
    if (l) { /* un fin croissant */
      const [x, y, al] = l, r = 30;
      c.globalAlpha = al;
      const g = c.createRadialGradient(x, y, r, x, y, r * 4); g.addColorStop(0, 'rgba(255,240,205,.22)'); g.addColorStop(1, 'rgba(255,240,205,0)');
      c.fillStyle = g; c.fillRect(x - r * 4, y - r * 4, r * 8, r * 8);
      c.fillStyle = '#fff1cf'; c.beginPath(); c.arc(x, y, r, -1.25, 1.95); c.bezierCurveTo(x + r * .1, y + r * .62, x + r * .62, y - r * .12, x + r * Math.cos(-1.25), y + r * Math.sin(-1.25)); c.fill();
      c.globalAlpha = 1;
    }
  }
  /* halos chauds autour des fenêtres et dans les arches */
  function lueurs(c, m, S, t) {
    if (!m.feux) return;
    c.save(); c.globalCompositeOperation = 'lighter';
    const halo = (x, y, rx, ry, a) => {
      c.save(); c.translate(x, y); c.scale(1, ry / rx);
      const g = c.createRadialGradient(0, 0, 0, 0, 0, rx); g.addColorStop(0, `rgba(255,170,70,${a})`); g.addColorStop(1, 'rgba(255,170,70,0)');
      c.fillStyle = g; c.fillRect(-rx, -rx, rx * 2, rx * 2); c.restore();
    };
    for (const [x, y, w, h] of S.fenetres || []) halo(x + w / 2, y + h / 2, w * 1.7, h * 1.2, .2 * m.feux);
    for (const [x, y, w] of S.portes || []) { /* un rai de lumière sous la porte, qui s'étale sur le sol */
      const g = c.createLinearGradient(0, y, 0, y + w * .55); g.addColorStop(0, `rgba(255,180,80,${.55 * m.feux})`); g.addColorStop(1, 'rgba(255,180,80,0)');
      c.fillStyle = g; c.beginPath(); c.moveTo(x, y); c.lineTo(x + w, y); c.lineTo(x + w * 1.28, y + w * .55); c.lineTo(x - w * .28, y + w * .55); c.fill();
      c.fillStyle = `rgba(255,224,150,${.95 * m.feux})`; c.fillRect(x + 2, y - 4, w - 4, 4);
    }
    (S.lueurs || []).forEach(([x, y, rx, ry], i) => halo(x, y, rx, ry, (.5 + .05 * Math.sin(t * 2.3 + i * 2)) * m.feux));
    c.restore();
  }
  /* quand le soleil est bas, sa lumière vient d'un côté et réchauffe ce qui est près de lui */
  function eclairage(c, T, S) {
    const sol = soleil(S, T.u), f = mel(T.a.soleil && T.a.disque ? 1 : 0, T.b.soleil && T.b.disque ? 1 : 0, T.q) * presence(T.u);
    if (!sol || f < .02) return;
    const [x, y] = sol, k = mel3(T.a.soleil || [255, 208, 165], T.b.soleil || [255, 208, 165], T.q).join(',');
    c.save(); c.globalCompositeOperation = 'screen'; /* bien moins lourd que soft-light : la journée reste fluide */
    const g = c.createRadialGradient(x, y, 0, x, y, 1500); g.addColorStop(0, `rgba(${k},${.26 * f})`); g.addColorStop(.55, `rgba(${k},${.1 * f})`); g.addColorStop(1, `rgba(${k},0)`);
    c.fillStyle = g; c.fillRect(0, 0, 941, 1672); c.restore();
  }
  return { soleil, lune, presence, liste: L, teinter, nuage, instant, cielDe, ARRETS, astres, lueurs, eclairage };
})();
