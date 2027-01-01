/* Les moments de la journée, fabriqués à partir de la seule image de jour. Réglages communs à toutes les images ;
   une image n'ajoute que ses fenêtres (rectangles) et ses lueurs, et la place de la lune. */
window.Moments = (() => {
  const L = [ /* ombre et lumière : ce qu'on multiplie aux parties sombres et claires ; ciel : haut, milieu, horizon */
    { id: 'aube', nom: 'Aube', ombre: [.70, .66, .88], lumiere: [1.00, .87, .87], sat: .9, ciel: [[96, 112, 182], [197, 154, 196], [255, 202, 170]], nuage: [[255, 222, 210], [200, 160, 196]], soleil: [255, 205, 170], etoiles: .12, feux: .35 },
    { id: 'jour', nom: 'Jour' },
    { id: 'coucher', nom: 'Coucher', ombre: [.74, .52, .66], lumiere: [1.08, .82, .58], sat: 1.12, ciel: [[82, 112, 172], [232, 152, 122], [255, 208, 122]], nuage: [[255, 198, 142], [204, 122, 140]], soleil: [255, 190, 100], etoiles: 0, feux: .25 },
    { id: 'crepuscule', nom: 'Crépuscule', ombre: [.43, .40, .68], lumiere: [.74, .57, .74], sat: .95, ciel: [[38, 46, 106], [104, 84, 152], [230, 136, 140]], nuage: [[192, 138, 176], [102, 82, 142]], soleil: [255, 140, 120], etoiles: .45, feux: .85 },
    { id: 'nuit', nom: 'Nuit', ombre: [.22, .28, .50], lumiere: [.40, .50, .76], sat: .82, ciel: [[10, 18, 50], [22, 36, 84], [48, 66, 122]], nuage: [[66, 82, 134], [34, 46, 94]], soleil: null, etoiles: 1, feux: 1 },
  ];
  const toile = (w, h) => { const c = document.createElement('canvas'); c.width = w; c.height = h; return c; };
  const borne = v => v < 0 ? 0 : v > 1 ? 1 : v;
  /* le décor, les pièces et l'eau : une table de couleurs selon la clarté de chaque point */
  function teinter(image, m, fenetres) {
    const c = toile(image.width, image.height), x = c.getContext('2d', { willReadFrequently: true });
    x.drawImage(image, 0, 0);
    const d = x.getImageData(0, 0, c.width, c.height), p = d.data, t = [0, 1, 2].map(k => Float32Array.from({ length: 256 }, (_, l) => m.ombre[k] + (m.lumiere[k] - m.ombre[k]) * l / 255));
    for (let i = 0; i < p.length; i += 4) {
      if (!p[i + 3]) continue;
      const l = (p[i] * 77 + p[i + 1] * 150 + p[i + 2] * 29) >> 8, s = m.sat;
      p[i] = (l + (p[i] - l) * s) * t[0][l]; p[i + 1] = (l + (p[i + 1] - l) * s) * t[1][l]; p[i + 2] = (l + (p[i + 2] - l) * s) * t[2][l];
    }
    for (const [fx, fy, fw, fh] of fenetres || []) { /* les fenêtres s'allument : seuls les points sombres du rectangle */
      for (let y = fy; y < fy + fh; y++) for (let X = fx; X < fx + fw; X++) {
        const i = (y * c.width + X) * 4; if (!p[i + 3]) continue;
        const o = x.__jour || (x.__jour = (() => { const a = toile(c.width, c.height).getContext('2d'); a.drawImage(image, 0, 0); return a.getImageData(0, 0, c.width, c.height).data; })());
        const l = (o[i] * 77 + o[i + 1] * 150 + o[i + 2] * 29) >> 8;
        const a = borne((178 - l) / 24) * m.feux; if (!a) continue;
        const bas = (y - fy) / fh;
        p[i] += (255 - p[i]) * a; p[i + 1] += (214 - 50 * bas - p[i + 1]) * a; p[i + 2] += (130 - 60 * bas - p[i + 2]) * a;
      }
    }
    x.putImageData(d, 0, 0); return c;
  }
  /* le ciel à la hauteur y (0 = haut, 1 = horizon) */
  const teinteCiel = (m, v) => { const [a, b, z] = m.ciel, u = v < .55 ? v / .55 : (v - .55) / .45, [d, f] = v < .55 ? [a, b] : [b, z]; return d.map((q, k) => q + (f[k] - q) * borne(u)); };
  /* les nuages : clairs en haut, ombrés dessous, d'après leur clarté d'origine */
  function teinterNuages(image, m) {
    const c = toile(image.width, image.height), x = c.getContext('2d'); x.drawImage(image, 0, 0);
    const d = x.getImageData(0, 0, c.width, c.height), p = d.data;
    for (let i = 0; i < p.length; i += 4) {
      const v = borne((p[i] - 180) / 70);
      for (let k = 0; k < 3; k++) p[i + k] = m.nuage[1][k] + (m.nuage[0][k] - m.nuage[1][k]) * v;
    }
    x.putImageData(d, 0, 0); return c;
  }
  /* un ciel d'une seule image (les ruelles) : on sépare le bleu des nuages crème par la chaleur du point */
  function teinterCiel(image, m, bas) {
    const c = toile(image.width, image.height), x = c.getContext('2d'); x.drawImage(image, 0, 0);
    const d = x.getImageData(0, 0, c.width, c.height), p = d.data, ech = 1672 / c.height;
    for (let y = 0, i = 0; y < c.height; y++) {
      const ciel = teinteCiel(m, borne(y * ech / bas));
      for (let X = 0; X < c.width; X++, i += 4) {
        const n = borne((p[i] - p[i + 2] + 90) / 120), v = borne((p[i] - p[i + 2] + 50) / 100);
        for (let k = 0; k < 3; k++) { const nu = m.nuage[1][k] + (m.nuage[0][k] - m.nuage[1][k]) * v; p[i + k] = ciel[k] + (nu - ciel[k]) * n; }
      }
    }
    x.putImageData(d, 0, 0); return c;
  }
  const graine = i => { const v = Math.sin(i * 91.7) * 43758.5; return v - Math.floor(v); };
  /* étoiles, lueur du soleil et croissant : derrière les nuages et le décor */
  function astres(c, m, S, t, bas) {
    if (m.soleil) {
      const g = c.createRadialGradient(S.astre[0], bas, 0, S.astre[0], bas, 620), s = m.soleil.join(',');
      g.addColorStop(0, `rgba(${s},.95)`); g.addColorStop(.3, `rgba(${s},.45)`); g.addColorStop(1, `rgba(${s},0)`);
      c.fillStyle = g; c.fillRect(0, 0, 941, 1672);
    }
    if (m.etoiles) {
      c.fillStyle = '#fff6e0';
      for (let i = 0; i < 130; i++) {
        const y = graine(i + 500) * bas * .72, r = .9 + 2.1 * graine(i + 900) ** 3;
        c.globalAlpha = m.etoiles * (.45 + .4 * graine(i + 40)) * (.8 + .2 * Math.sin(t * (.6 + graine(i)) + i)) * (1 - y / bas);
        c.beginPath(); c.arc(graine(i) * 941, y, r, 0, 6.3); c.fill();
      }
      c.globalAlpha = 1;
    }
    if (m.etoiles >= .4) { /* un fin croissant */
      const [x, y] = S.astre, r = 30;
      const g = c.createRadialGradient(x, y, r, x, y, r * 4); g.addColorStop(0, 'rgba(255,240,205,.22)'); g.addColorStop(1, 'rgba(255,240,205,0)');
      c.fillStyle = g; c.fillRect(x - r * 4, y - r * 4, r * 8, r * 8);
      c.fillStyle = '#fff1cf'; c.beginPath(); c.arc(x, y, r, -1.25, 1.95); c.bezierCurveTo(x + r * .1, y + r * .62, x + r * .62, y - r * .12, x + r * Math.cos(-1.25), y + r * Math.sin(-1.25)); c.fill();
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
    (S.lueurs || []).forEach(([x, y, rx, ry], i) => halo(x, y, rx, ry, (.5 + .05 * Math.sin(t * 2.3 + i * 2)) * m.feux));
    c.restore();
  }
  return { liste: L, teinter, teinterNuages, teinterCiel, teinteCiel, astres, lueurs };
})();
