/* Le voyage du jour (maquette 22) : on marche vers le village de sa famille. Tout est tracé, aucun être vivant.
   Une seule caméra : `cam` va de 0 (la leçon) à 3 (le village). Tout, dunes, chemin, lanternes, maisons, passe par la même perspective : on avance vraiment.
   Voyage.sur(boite)      pose la toile dans l'appli ;  Voyage.va(k, saut)  marche jusqu'à l'arrêt k (saut : tout de suite)
   Voyage.lieu(k)         {x, y, s} de l'arrêt k en pixels ;  Voyage.maisons()  la place des maisons ;  Voyage.suivi = f  appelé à chaque image de marche
   Voyage.lumieres        [moi, père, mère, frère] : la fenêtre de chacun, allumée ou non */
window.Voyage = (() => {
  'use strict';
  const calme = matchMedia('(prefers-reduced-motion: reduce)').matches, TAU = Math.PI * 2;
  const toile = document.createElement('canvas'), g = toile.getContext('2d'), decor = document.createElement('canvas'), dg = decor.getContext('2d');
  toile.className = 'voy'; toile.setAttribute('aria-hidden', 'true');
  let W = 0, H = 0, R = 1, u = 1, cam = 0, marche = null, sale = true, dernier = 0, api = {}, haut = 0, hsol = .635;
  const mix = (a, b, t) => a + (b - a) * t, borne = (x, a = 0, b = 1) => Math.max(a, Math.min(b, x)), doux = t => t * t * (3 - 2 * t);
  const de = n => () => (n = (n * 16807) % 2147483647) / 2147483647;
  const hex = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16)), rgba = (c, a = 1) => `rgba(${c[0] | 0},${c[1] | 0},${c[2] | 0},${a})`, m3 = (a, b, t) => a.map((x, i) => mix(x, b[i], t));
  const lin = (c, x0, y0, x1, y1, s) => { const d = c.createLinearGradient(x0, y0, x1, y1); for (const [p, col] of s) d.addColorStop(p, col); return d; };
  const halo = (c, x, y, r, col, a) => { if (r < .5 || a <= 0) return; const d = c.createRadialGradient(x, y, 0, x, y, r); for (const [p, k] of [[0, 1], [.25, .5], [.6, .13], [1, 0]]) d.addColorStop(p, rgba(col, a * k)); c.save(); c.globalCompositeOperation = 'screen'; c.fillStyle = d; c.fillRect(x - r, y - r, r * 2, r * 2); c.restore(); };
  /* le jour avance avec la marche : couchant, rose, bleu, nuit */
  const HEURES = [
    { ciel: ['#33264f', '#8d4a68', '#e98a63', '#ffcf94'], clair: ['#f3a873', '#c9685c'], ombre: ['#74436a', '#4b2f56'], brume: '#f2a277', sol: ['#e2895f', '#8a4458', '#23162c'], astre: '#ffe3ae' },
    { ciel: ['#26244f', '#6d4675', '#d27a76', '#f7b98f'], clair: ['#dc8d7c', '#a2566a'], ombre: ['#5c4075', '#3d2c5a'], brume: '#d98a86', sol: ['#c0766f', '#6b3d5e', '#1c1530'], astre: '#ffdcb4' },
    { ciel: ['#141d42', '#37366f', '#80598a', '#cf8f97'], clair: ['#9d78a0', '#64507f'], ombre: ['#3d3868', '#2a2750'], brume: '#94749f', sol: ['#80648e', '#40386a', '#121730'], astre: '#f3dcd2' },
    { ciel: ['#0a132c', '#182850', '#34467c', '#6d74a4'], clair: ['#6977ab', '#3f4c80'], ombre: ['#28335f', '#1a2347'], brume: '#5a6699', sol: ['#4c5a8c', '#26315c', '#0b1420'], astre: '#e9ecf6' },
  ].map(h => Object.fromEntries(Object.entries(h).map(([k, v]) => [k, Array.isArray(v) ? v.map(hex) : hex(v)])));
  const teinte = c => { const i = Math.min(2, Math.floor(c)), t = c - i, a = HEURES[i], b = HEURES[i + 1], f = (x, y) => Array.isArray(x[0]) ? x.map((q, k) => m3(q, y[k], t)) : m3(x, y, t); return Object.fromEntries(Object.keys(a).map(k => [k, f(a[k], b[k])])); };

  /* ---------- la perspective ---------- */
  const PX = [[-2, -.3], [-1, .35], [0, 0], [1, .46], [2, .02], [3, .3], [4, .22], [6, .2]];
  const chemin = z => { let i = 0; while (i < PX.length - 2 && z > PX[i + 1][0]) i++; const [a, x] = PX[i], [b, y] = PX[i + 1]; return mix(x, y, doux(borne((z - a) / (b - a)))); };
  const HZ = () => haut + (H - haut) * .255, SOL = () => haut + (H - haut) * hsol, P = .5;
  /* un point du sol : z le long du chemin, x à côté (en largeurs d'écran, à la distance d'un arrêt) */
  const pt = (z, x = 0) => { const s = P ** (z - cam); return { x: W / 2 + (chemin(z) + x - chemin(cam)) * W * s, y: HZ() + (SOL() - HZ()) * s, s }; };

  /* ---------- les pièces ---------- */
  /* une dune : la face au soleil, la face à l'ombre, une arête en S (la recette des dunes qu'il aime) */
  const part = document.createElement('canvas'), pg = part.getContext('2d');
  const dune = (c0, px, py, g1, d1, bas, T, loin) => {
    const X0 = Math.max(-8, px - g1), X1 = Math.min(W + 8, px + d1), Y0 = py - 6, Y1 = Math.min(H + 8, bas); if (X1 <= X0 || Y1 <= Y0) return;
    const c = pg, bw = Math.ceil((X1 - X0) * R), bh = Math.ceil((Y1 - Y0) * R); if (part.width < bw) part.width = bw; if (part.height < bh) part.height = bh;
    c.setTransform(1, 0, 0, 1, 0, 0); c.globalCompositeOperation = 'source-over'; c.clearRect(0, 0, part.width, part.height); c.setTransform(R, 0, 0, R, -X0 * R, -Y0 * R);
    const h = bas - py, pied = px + d1 * .12, cl = T.clair.map(k => m3(k, T.brume, loin)), om = T.ombre.map(k => m3(k, T.brume, loin * .85)), fond = Math.min(H + 9, bas + h);
    const forme = () => { c.beginPath(); c.moveTo(px - g1, bas); c.bezierCurveTo(px - g1 * .55, bas - h * .12, px - g1 * .28, py + h * .25, px, py); c.bezierCurveTo(px + d1 * .25, py + h * .22, px + d1 * .55, bas - h * .1, px + d1, bas); c.closePath(); };
    forme(); c.fillStyle = lin(c, px, py, px + d1 * .5, fond, [[0, rgba(cl[0])], [1, rgba(cl[1])]]); c.fill();
    c.save(); forme(); c.clip(); c.beginPath(); c.moveTo(px, py); c.bezierCurveTo(px - d1 * .16, py + h * .3, px + d1 * .3, py + h * .52, pied, py + h * .74); c.bezierCurveTo(pied - g1 * .1, py + h * .88, pied + d1 * .06, bas, pied - g1 * .06, bas + 9); c.lineTo(px - g1 - 9, bas + 9); c.lineTo(px - g1 - 9, py); c.closePath();
    c.fillStyle = lin(c, px, py, px - g1 * .4, fond, [[0, rgba(om[0])], [1, rgba(om[1])]]); c.fill(); c.restore();
    /* le pied se fond dans le sable : jamais de bord droit */
    c.globalCompositeOperation = 'destination-out'; c.fillStyle = lin(c, 0, py + h * .3, 0, bas - h * .02, [[0, 'rgba(0,0,0,0)'], [.45, 'rgba(0,0,0,.3)'], [.8, 'rgba(0,0,0,.82)'], [1, '#000']]); c.fillRect(X0 - 2, Y0, X1 - X0 + 4, Y1 - Y0 + 2);
    c0.save(); c0.setTransform(1, 0, 0, 1, 0, 0); c0.drawImage(part, 0, 0, bw, bh, X0 * R, Y0 * R, bw, bh); c0.restore();
  };
  /* [z, x à côté du chemin, hauteur, largeur gauche, largeur droite] : hautes au loin, jamais devant le chemin */
  const DUNES = [[5.3, -1.7, .4, 1.5, 1.7], [5.1, 2.1, .46, 1.8, 1.5], [3.9, -1.5, .36, 1.2, 1.4], [3.3, 1.55, .37, 1.35, 1.2], [2.5, -1.3, .34, 1.05, 1.2], [1.9, 1.4, .33, 1.15, 1.05], [1.05, -1.22, .3, .95, 1.05], [.55, 1.3, .27, 1.05, .9]];
  const sol = (c, T) => {
    const y = HZ(); c.fillStyle = lin(c, 0, y, 0, H, [[0, rgba(m3(T.ciel[3], T.brume, .6))], [.12, rgba(m3(T.brume, T.sol[0], .75))], [.2, rgba(T.sol[0])], [.5, rgba(T.sol[1])], [.86, rgba(T.sol[2])], [1, rgba(T.sol[2])]]); c.fillRect(0, y, W, H - y);
  };
  const ruban = (c, z0, z1, l, col, a) => { const G = [], D = []; const n = 70; for (let i = 0; i <= n; i++) { const p = pt(mix(z0, z1, i / n)); G.push([p.x - l * W * p.s, p.y]); D.push([p.x + l * W * p.s, p.y]); } c.beginPath(); G.concat(D.reverse()).forEach(([x, y], i) => i ? c.lineTo(x, y) : c.moveTo(x, y)); c.closePath(); const bas = pt(z0).y, h = pt(z1).y; c.fillStyle = lin(c, 0, h, 0, bas, [[0, rgba(col, a)], [.55, rgba(col, a * .8)], [1, rgba(col, 0)]]); c.fill(); };
  /* l'horizon : trois longues crêtes très douces, chacune fondue dans la brume ; elles glissent un peu quand on tourne */
  const cretes = (c, T) => { for (const [dy, amp, f, ph, k] of [[-.006, .02, 1.1, .4, .1], [.012, .017, 1.6, 2.3, .4], [.036, .016, 1.3, 4.4, .7]]) { const y = HZ() + dy * H, gl = chemin(cam) * W * .05 * (1 + k * 3), Y = x => y - amp * H * (.55 + .45 * Math.sin((x + gl) / W * f * 4.2 + ph)) * (.75 + .25 * Math.sin((x + gl) / W * 2.1 + ph * 2)); c.beginPath(); c.moveTo(-9, H); for (let x = -9; x <= W + 9; x += 9) c.lineTo(x, Y(x)); c.lineTo(W + 9, H); c.closePath(); const col = m3(m3(T.ciel[3], T.brume, .55), T.sol[0], k), b = m3(T.ombre[0], T.brume, .72 - k * .1); c.fillStyle = lin(c, 0, y - amp * H, 0, y + .055 * H, [[0, rgba(m3(col, b, .5))], [.55, rgba(m3(col, b, .16), .75)], [1, rgba(col, 0)]]); c.fill(); } };
  /* une lanterne posée au bord du chemin : elle éclaire le sable à son pied */
  const lanterne = (c, z, cote, allume, vie) => {
    const p = pt(z, cote * .15), s = p.s * W; if (p.s > 2 || p.y > H + 40) return; const a = borne((2 - p.s) / .5) * (1 - repos * borne((p.y - SOL() + H * .045) / (H * .03))), h = s * .058, l = s * .032, x = p.x, y = p.y;
    c.globalAlpha = a;
    if (allume) { c.save(); c.translate(x, y); c.scale(1, .3); halo(c, 0, 0, s * .2, [255, 176, 96], .5 * a * vie); c.restore(); halo(c, x, y - h * .55, s * .13, [255, 190, 110], .6 * a * vie); }
    c.fillStyle = '#1b1526'; c.beginPath(); c.moveTo(x - l * .5, y); c.lineTo(x - l * .4, y - h * .16); c.lineTo(x + l * .4, y - h * .16); c.lineTo(x + l * .5, y); c.closePath(); c.fill();
    c.fillStyle = allume ? '#ffdf9e' : '#4a3b56'; c.beginPath(); c.roundRect(x - l * .34, y - h * .74, l * .68, h * .6, l * .1); c.fill();
    c.fillStyle = '#1b1526'; c.beginPath(); c.moveTo(x - l * .5, y - h * .72); c.quadraticCurveTo(x - l * .3, y - h * 1.02, x, y - h * 1.1); c.quadraticCurveTo(x + l * .3, y - h * 1.02, x + l * .5, y - h * .72); c.closePath(); c.fill();
    c.globalAlpha = 1;
  };
  /* le village : une maison par personne et la mosquée au milieu, posés sur la même crête */
  const MAISONS = [{ x: -.06, l: .19, h: .16, dome: 0 }, { x: -.435, l: .17, h: .2, dome: 1 }, { x: .27, l: .18, h: .175, dome: 1 }, { x: -.245, l: .13, h: .125, dome: 0 }], ZV = 4;
  const echV = () => { const t = borne(cam / 3); return mix(.17, .86, t ** 1.7); };
  const posV = () => { const t = borne(cam / 3), p = pt(ZV); return { x: mix(p.x, W * .5, t), y: mix(HZ() + (SOL() - HZ()) * .045, haut + (H - haut) * .5, t ** 1.7), s: echV() * W }; };
  const village = (c, T) => {
    const { x: vx, y, s } = posV(), t = borne(cam / 3), clair = m3(T.clair[0], [255, 226, 196], .16), ombre = T.ombre[0], mur = (x, yb, l, h) => { c.fillStyle = lin(c, x, 0, x + l, 0, [[0, rgba(m3(ombre, clair, .12))], [.42, rgba(m3(ombre, clair, .3))], [1, rgba(m3(ombre, clair, .8))]]); c.fillRect(x, yb - h, l, h + 1); };
    const coupole = (x, yb, r, k = 1) => { c.fillStyle = lin(c, x - r, 0, x + r, 0, [[0, rgba(m3(ombre, clair, .15))], [.45, rgba(m3(ombre, clair, .4))], [1, rgba(m3(clair, [255, 240, 220], .15))]]); c.beginPath(); c.moveTo(x - r, yb + 1); c.bezierCurveTo(x - r * 1.04, yb - r * .7 * k, x - r * .5, yb - r * 1.05 * k, x, yb - r * 1.32 * k); c.bezierCurveTo(x + r * .5, yb - r * 1.05 * k, x + r * 1.04, yb - r * .7 * k, x + r, yb + 1); c.closePath(); c.fill(); };
    /* la butte qui porte tout */
    c.fillStyle = lin(c, 0, y - s * .02, 0, y + s * .5, [[0, rgba(m3(T.clair[0], T.brume, .35))], [.4, rgba(m3(T.sol[0], T.brume, .2))], [1, rgba(T.sol[0], 0)]]); c.beginPath(); c.moveTo(vx - s * 1.5, y + s * .3); c.bezierCurveTo(vx - s * .9, y + s * .08, vx - s * .6, y - s * .012, vx, y - s * .012); c.bezierCurveTo(vx + s * .6, y - s * .012, vx + s * .9, y + s * .08, vx + s * 1.5, y + s * .3); c.lineTo(vx + s * 1.5, y + s * .5); c.lineTo(vx - s * 1.5, y + s * .5); c.closePath(); c.fill();
    /* la mosquée, derrière */
    const mx = vx + s * .1, my = y - s * .035; mur(mx - s * .15, my, s * .3, s * .16); coupole(mx, my - s * .16, s * .105, 1.05); mur(mx + s * .185, my, s * .046, s * .37); c.fillStyle = rgba(m3(ombre, clair, .55)); c.fillRect(mx + s * .172, my - s * .345, s * .072, s * .014); coupole(mx + s * .208, my - s * .37, s * .026, 1.5);
    c.strokeStyle = rgba(m3(clair, [255, 240, 210], .5)); c.lineWidth = Math.max(.6, s * .005); for (const [x, yy] of [[mx, my - s * .16 - s * .1385], [mx + s * .208, my - s * .4215]]) { c.beginPath(); c.moveTo(x, yy); c.lineTo(x, yy - s * .018); c.stroke(); c.beginPath(); c.arc(x, yy - s * .029, s * .011, -.9, 3.9); c.stroke(); }
    c.fillStyle = rgba(m3(ombre, [255, 200, 120], .5 + .3 * t)); for (const k of [-1, 0, 1]) { const x = mx + k * s * .075, l = s * .017; c.beginPath(); c.moveTo(x - l, my - s * .05); c.lineTo(x - l, my - s * .1); c.quadraticCurveTo(x - l, my - s * .125, x, my - s * .138); c.quadraticCurveTo(x + l, my - s * .125, x + l, my - s * .1); c.lineTo(x + l, my - s * .05); c.fill(); }
    MAISONS.forEach((m, i) => {
      const x = vx + m.x * s, l = m.l * s, h = m.h * s, on = api.lumieres?.[i], yb = y + (i === 0 ? s * .03 : i === 3 ? s * .015 : 0);
      if (m.dome) coupole(x + l * .5, yb - h, l * .3, .9); mur(x, yb, l, h); c.fillStyle = rgba(m3(ombre, clair, .92)); c.fillRect(x - s * .006, yb - h - s * .012, l + s * .012, s * .016);
      /* la porte, à l'ombre */ c.fillStyle = rgba(m3(ombre, [10, 12, 30], .35)); const px = x + l * .72, pl = l * .1, ph = h * .46; c.beginPath(); c.moveTo(px - pl, yb + 1); c.lineTo(px - pl, yb - ph * .7); c.quadraticCurveTo(px - pl, yb - ph, px, yb - ph * 1.08); c.quadraticCurveTo(px + pl, yb - ph, px + pl, yb - ph * .7); c.lineTo(px + pl, yb + 1); c.fill();
      const f = fen(i); c.fillStyle = on ? '#ffe2a0' : rgba(m3(ombre, [12, 14, 34], .45)); arche(c, f); c.fill();
      if (on && s > 90) { c.strokeStyle = '#a8662f'; c.lineWidth = f.l * .13; c.beginPath(); c.moveTo(f.x, f.y + f.h / 2); c.lineTo(f.x, f.y - f.h * .5); c.moveTo(f.x - f.l / 2, f.y); c.lineTo(f.x + f.l / 2, f.y); c.stroke(); }
    });
  };
  const fen = i => { const { x, y, s } = posV(), m = MAISONS[i], yb = y + (i === 0 ? s * .03 : i === 3 ? s * .015 : 0); return { x: x + (m.x + m.l * .34) * s, y: yb - m.h * s * .55, l: m.l * s * .24, h: m.h * s * .36 }; };
  const arche = (c, f) => { const l = f.l / 2, h = f.h / 2; c.beginPath(); c.moveTo(f.x - l, f.y + h); c.lineTo(f.x - l, f.y - h * .35); c.quadraticCurveTo(f.x - l, f.y - h * .85, f.x, f.y - h * 1.1); c.quadraticCurveTo(f.x + l, f.y - h * .85, f.x + l, f.y - h * .35); c.lineTo(f.x + l, f.y + h); c.closePath(); };

  /* ---------- une image ---------- */
  const astre = () => ({ x: W * mix(.27, .2, cam / 3), y: haut + (H - haut) * mix(.215, .135, cam / 3), r: W * mix(.15, .062, borne(cam / 2.4)) });
  let etoiles = [];
  function peinsDecor() {
    const c = dg, T = teinte(cam); c.setTransform(R, 0, 0, R, 0, 0);
    c.fillStyle = lin(c, 0, 0, 0, HZ() + H * .06, [[0, rgba(T.ciel[0])], [.42, rgba(T.ciel[1])], [.8, rgba(T.ciel[2])], [1, rgba(T.ciel[3])]]); c.fillRect(0, 0, W, H);
    const s = astre(); halo(c, s.x, s.y, s.r * 4.6, T.astre, .62); c.fillStyle = lin(c, s.x, s.y - s.r, s.x, s.y + s.r, [[0, rgba(m3(T.astre, [255, 255, 255], .35))], [1, rgba(m3(T.astre, T.brume, .3))]]); c.beginPath(); c.arc(s.x, s.y, s.r, 0, TAU); c.fill();
    const L = DUNES.map(d => [d, pt(d[0], d[1])]).filter(([, p]) => p.s < 2.6), loins = L.filter(([d]) => d[0] > 4.5), pres = L.filter(([d]) => d[0] <= 4.5);
    const tr = ([d, p]) => { const w = W * p.s, h = d[2] * H * .55 * p.s ** .72; dune(c, p.x, p.y - h, d[3] * w, d[4] * w, p.y + h * .08, T, borne((d[0] - cam - 1.2) / 6, 0, .62)); };
    sol(c, T); 
    cretes(c, T); loins.forEach(tr);
    for (let k = 0; k < 7; k++) ruban(c, cam - 1.4, ZV - .03, .112 - k * .0115, m3(T.clair[0], [255, 238, 210], .3 + k * .05), .16);
    if (cam < 3) village(c, T);
    pres.forEach(tr); if (cam >= 3) village(c, T);
    /* le bas s'assombrit : le titre et le bouton s'y lisent */
    c.fillStyle = lin(c, 0, H * .52, 0, H, [[0, rgba(T.sol[2], 0)], [.45, rgba(T.sol[2], .62)], [1, rgba(T.sol[2], .96)]]); c.fillRect(0, H * .52, W, H * .48);
    c.fillStyle = lin(c, 0, 0, 0, H * .16, [[0, 'rgba(8,10,28,.5)'], [1, 'rgba(8,10,28,0)']]); c.fillRect(0, 0, W, H * .16);
  }
  function peins(t) {
    if (sale) { peinsDecor(); sale = false; }
    g.setTransform(1, 0, 0, 1, 0, 0); g.drawImage(decor, 0, 0); g.setTransform(R, 0, 0, R, 0, 0);
    const nuit = borne(cam / 3), hz = HZ(); for (const [x, y, r, p, v] of etoiles) { const a = (.14 + nuit * .7) * (.55 + .45 * Math.sin(t * v + p)) * (1 - y); if (a > .02) { g.fillStyle = `rgba(255,248,232,${a})`; g.beginPath(); g.arc(x * W, y * hz * .8, r * u, 0, TAU); g.fill(); } }
    for (let i = 12; i >= -3; i--) { const z = i * .27 + .16; if (Math.abs(z - Math.round(z)) < .09 && z > 0) continue; lanterne(g, z, i % 2 ? 1 : -1, 1, borne(1.25 - (z - cam) * .3, .35, 1) * (.86 + .14 * Math.sin(t * 2.3 + i * 1.9) * Math.sin(t * 1.1 + i))); }
    MAISONS.forEach((m, i) => { if (!api.lumieres?.[i]) return; const f = fen(i), a = .8 + .1 * Math.sin(t * 1.3 + i * 2), k = i === 0 ? borne(api.eclat ?? 1) : 1; halo(g, f.x, f.y, Math.max(7 * u, f.h * 2.6), [255, 188, 104], a * k); });
    /* le sable dans la lumière, très lent */
    const T = teinte(cam); for (const [x, y, r, p, v] of etoiles.slice(0, 22)) { const q = (x + t * .006 * v) % 1; g.fillStyle = rgba(T.astre, .34 * Math.sin(q * Math.PI)); g.beginPath(); g.arc(q * W, H * (.4 + .3 * y) + Math.sin(t * .4 + p) * 5 * u, r * .8 * u, 0, TAU); g.fill(); }
  }
  function tour(ms) {
    if (!toile.isConnected) { tourne = false; return; } requestAnimationFrame(tour);
    if (toile.hidden || document.hidden || !W) return;
    if (marche) { const f = borne((ms - marche.t0) / marche.d); cam = mix(marche.de, marche.a, f < .5 ? 4 * f ** 3 : 1 - (-2 * f + 2) ** 3 / 2); sale = true; if (f >= 1) { cam = marche.a; const fin = marche.fin; marche = null; api.suivi?.(cam); fin?.(); } else api.suivi?.(cam); }
    else if (ms - dernier < (repos < 1 ? 15 : 48)) return;
    repos = borne(repos + (marche ? -.05 : .04));
    dernier = ms; peins(calme ? 0 : ms / 1000);
  }
  /* à l'arrêt, les lanternes proches s'effacent : rien ne passe derrière le texte */
  let repos = 1, tourne = false;
  const taille = () => { const b = toile.parentElement; if (!b) return; const w = b.clientWidth, h = b.clientHeight; if (!w || !h) return; const r = Math.min(2, devicePixelRatio || 1) * (w > 500 ? .7 : 1); if (w === W && h === H && r === R) return; W = w; H = h; R = r; u = W / 360; haut = 0; for (const t of [toile, decor]) { t.width = W * R; t.height = H * R; } const a = de(41); etoiles = Array.from({ length: 70 }, () => [a(), a() ** 1.4, .5 + a() * .9, a() * TAU, .4 + a()]); sale = true; };
  new ResizeObserver(() => { taille(); if (!toile.hidden && W) { peins(performance.now() / 1000); api.suivi?.(cam); } }).observe(toile);
  return api = {
    toile, calme, lumieres: [false, true, true, false], suivi: null, eclat: 1,
    /* le sol remonte quand le texte a besoin de place : le titre ne touche jamais la photo */
    pose(y) { const n = Math.max(.44, Math.min(.635, H ? y / H : .635)); if (Math.abs(n - hsol) > .002) { hsol = n; sale = true; } },
    sur(boite) { if (toile.parentElement !== boite) { boite.insertBefore(toile, boite.querySelector('.vue')); } if (!tourne) { tourne = true; requestAnimationFrame(tour); } taille(); },
    montre(x) { if (toile.hidden === !x) return; toile.hidden = !x; if (x) { taille(); sale = true; dernier = 0; if (W) peins(performance.now() / 1000); } },
    va(k, saut, fin, ms) { if (saut || calme || Math.abs(k - cam) < .01) { cam = k; marche = null; sale = true; api.suivi?.(cam); fin?.(); return; } marche = { de: cam, a: k, t0: performance.now(), d: ms || 1500 + 1500 * Math.abs(k - cam), fin }; },
    lieu: k => pt(k), maisons: () => MAISONS.map((m, i) => { const { x, y, s } = posV(); return { x: x + (m.x + m.l / 2) * s, y: y + s * .05, l: m.l * s, h: m.h * s }; }), refait() { sale = true; }, get cam() { return cam; }, get marche() { return !!marche; },
  };
})();
