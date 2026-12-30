/* scenes.js : les recettes de peinture. Une scène = une composition + une graine (heure, côté du soleil, relief, arbres, nuages).
   Aucun être vivant animal ou humain. Compositions originales. */
const PI = Math.PI;
const choix = (g, l) => l[g % l.length];
const poly = (x, pts, c) => { x.fillStyle = c; x.beginPath(); pts.forEach((p, i) => i ? x.lineTo(...p) : x.moveTo(...p)); x.closePath(); x.fill(); };
const ligne = (f, bas = 0, pas = 100) => { const p = [[-.02, bas]]; for (let i = 0; i <= pas; i++) p.push([-.02 + 1.04 * i / pas, f(-.02 + 1.04 * i / pas)]); p.push([1.02, bas]); return p; };
const degr = (x, y0, y1, l) => { const g = x.createLinearGradient(0, y0, 0, y1); l.forEach((c, i) => g.addColorStop(i / (l.length - 1), css(c))); return g; };

/* une boule de feuilles : le dessous sombre d'abord, les touches au soleil à la fin */
function feuillage(c, cx, cy, rx, ry, p, L, n, t, o = {}) {
  const a = [];
  for (let i = 0; i < n; i++) {
    const an = c.r() * 2 * PI, ra = Math.sqrt(c.r()) * (1 + (c.r() - .5) * .22), X = Math.cos(an) * ra, Y = Math.sin(an) * ra, z = Math.sqrt(Math.max(0, 1 - ra * ra));
    const lu = .44 + .40 * (X * L[0] + Y * L[1]) + .16 * z + (c.n(X * 3.3 + cx * 40, Y * 3.3 + cy * 40) - .5) * .55;
    a.push([lu + (c.r() - .5) * .22, X, Y, lu]);
  }
  a.sort((u, v) => u[0] - v[0]);
  for (const [, X, Y, lu] of a) { const k = t * c.e(.6, 1.35); c.pose(cx + X * rx, cy + Y * ry, k * .55, k * c.e(1.1, 1.9), c.e(-1.3, 1.3) + X * .8, mel(rampe(p, lu), o.air || p[0], o.voile || 0), o.al || .96, 0, { so: .28 }); }
}
function arbre(c, x, y, h, p, L, tronc, o = {}) {
  const pen = c.e(-.08, .08), n = o.n || 9;
  c.pose(x, y - h * .02, h * .030, h * .62, pen, tronc, 1, 1, { so: .02 }); c.pose(x + h * .01, y + h * .22, h * .014, h * .40, pen + .55, tronc, 1, 1, { b: -.15 }); c.pose(x - h * .01, y + h * .25, h * .014, h * .36, pen - .6, tronc, 1, 1, { b: .15 });
  const b = []; for (let i = 0; i < n; i++) { const v = i / (n - 1), a = c.e(-1, 1); b.push([x + a * h * (.36 - .20 * v) + pen * h * .5, y + h * (.38 + .52 * v) + c.e(-.03, .03) * h, h * c.e(.15, .235) * (1.12 - .35 * v), h * c.e(.11, .155)]); }
  b.sort((u, v) => u[1] - v[1]);
  for (const q of b) feuillage(c, ...q, p, L, o.d || 150, h * (o.t || .030), o);
}
function conifere(c, x, y, h, col, clair, cote, al = 1) {
  c.pose(x, y, h * .018, h, 0, col, al, 1);
  const n = Math.max(5, Math.round(h * 90)); for (let i = 0; i < n; i++) { const v = i / n, w = h * .23 * (1 - v) * c.e(.75, 1.15); for (const s of [-1, 1]) c.pose(x, y + h * (.10 + .86 * v), h * .030 * (1.2 - v * .6), w, s * (1.95 - .35 * v), s === cote ? mel(col, clair, c.e(.15, .6)) : col, al, 1, { b: -s * .2, so: .1 }); }
}
/* une pente : des touches couchées dans le sens du terrain */
function pente(c, f, bas, p, L, n, t, o = {}) {
  const a = []; for (let i = 0; i < n; i++) { const x = c.e(-.02, 1.02), top = f(x), v = Math.pow(c.r(), o.pu || .9); a.push([top - (top - bas) * v, x, v]); }
  a.sort((u, v) => v[0] - u[0]);
  for (const [y, x, v] of a) { const s = (f(x + .02) - f(x - .02)) / .04, k = t * (.5 + 1.1 * v) * c.e(.7, 1.3), lu = (o.base ?? .5) - s * L[0] * .55 + (c.f(x * 3.2 + bas * 9, y * (o.fy || 9)) - .5) * 1.25 - v * (o.ombre ?? .18) + (v < .05 ? .25 : 0); c.pose(x, y - k * .3, k * .42, k * c.e(1.6, 3), PI / 2 - Math.atan(s) * (1 - v * .5) + c.e(-.2, .2), rampe(p, lu + (c.r() - .5) * .16), o.al || .9, 0, { so: .3 }); }
}
function rocher(c, x, y, w, h, p, mousse, L) {
  for (let i = 0; i < 26; i++) c.pose(x + c.e(-.8, .8) * w, y + c.e(-.1, .7) * h, w * .30, w * .42, c.e(0, 3), p[0], 1, 0, { so: .12 });
  const a = []; for (let i = 0; i < 120; i++) { const X = c.e(-1, 1), Y = c.e(-.25, 1), r2 = X * X * .9 + Y * Y; if (r2 > 1) continue; const fac = Math.round(c.n(X * 1.3 + x * 50, Y * 1.3 + y * 50) * 3) / 3; a.push([Y + c.e(-.2, .2), X, Y, .30 + .28 * (X * L[0]) + .42 * Y * L[1] + (fac - .5) * .55]); }
  a.sort((u, v) => u[3] - v[3]); for (const [, X, Y, lu] of a) c.pose(x + X * w, y + Y * h, w * c.e(.10, .19), w * c.e(.26, .52), 1.2 + X * .9 + c.e(-.3, .3), rampe(p, lu), .92, 0, { so: .2 });
  if (mousse) for (let i = 0; i < 90; i++) { const X = c.e(-.92, .92), top = Math.sqrt(1 - X * X * .9), Y = top - Math.pow(c.r(), 2) * .55; c.pose(x + X * w, y + Y * h, w * c.e(.05, .10), w * c.e(.13, .26), 1.3 + X + c.e(-.5, .5), rampe(mousse, .35 + .5 * (X * L[0]) + .5 * (Y - top + .4) + c.e(-.15, .2)), .95, 0, { so: .3 }); }
}
/* une bande de brins, du fond vers l'avant */
function herbes(c, n, y0, y1, h0, h1, p, o = {}) {
  const a = []; for (let i = 0; i < n; i++) a.push(Math.pow(c.r(), o.pu || .8)); a.sort((u, v) => u - v);
  for (const v of a) {
    const x = c.e(-.05, 1.05), y = y0 + (y1 - y0) * v + (o.f ? o.f(x) * (1 - v) : 0), l = (h0 + (h1 - h0) * v) * c.e(.55, 1.25), lu = c.f(x * 3.5 + 7, v * 5) * 1.35 - .12 + c.e(-.12, .12) - (o.ombre || 0) * v;
    c.pose(x, y, l * (o.w || .035) * c.e(.7, 1.3), l, c.e(-.34, .34), rampe(p, lu), 1, 1, { b: c.e(-.35, .35), v: o.v ?? .5, so: o.so || .05 });
    if (o.fl && c.r() < o.fl) { const co = o.cf[Math.floor(c.r() * o.cf.length)], ph = c.r(), k = l * c.e(.055, .10), b = c.e(-.25, .25), an = c.e(-.2, .2), L2 = l * 1.12; c.pose(x, y, l * .010, L2, an, rampe(p, .5), 1, 1, { b, v: o.v ?? .5, ph }); c.pose(x, y, k, L2, an, co, 1, 18, { b, v: o.v ?? .5, ph, ext: 1, z: k * .72 }); }
  }
}
const pollen = (c, n, col, t = .010) => { for (let i = 0; i < n; i++) c.pose(c.r(), c.r() * H, t * c.e(.5, 1.5), 0, 0, col, c.e(.35, .9), 7); };

const SCENES = {
  /* ===== 1. Gouache douce ===== */
  prairie(r, S, g) {
    const cote = S[0] < .5 ? -1 : 1, L = [cote * .78, .62];
    const h = choix(g, [
      { ciel: '#cfe6de #8fc6d8 #4a96c4 #2468a6 #174a84', n: '#5f86ae #94b4cf #f3e9d6 #fff8e6', br: '#b9d6de', herbe: '#12382f #1f5a3c #3f8646 #86b04e #dcd977', arb: '#0c2c2c #17493a #2f6f42 #6c9d48 #cfd070', mont: ['#6f9fbb', '#4f8399', '#33695f'], sol: '#fff0c4' },
      { ciel: '#f6d3a4 #e2a892 #a08aa8 #54699a #2b4577', n: '#66698f #ab8ea6 #fbd2a6 #fff0cf', br: '#e6bfa4', herbe: '#1a2c2e #36503a #6f7a3c #bf9e4a #ffdc86', arb: '#14232b #2b4038 #5a6638 #b18f45 #ffd27a', mont: ['#9d8ba0', '#746f86', '#4a5a5e'], sol: '#ffd08a' },
      { ciel: '#d8ecd8 #9fd2cd #5ba9bd #2f7ba3 #1b5480', n: '#6793a8 #a3c4c9 #f5f1dd #fffdf0', br: '#c6e2da', herbe: '#0f3a38 #1c6150 #45905a #95ba62 #e6e29a', arb: '#0b2e33 #16504a #33795a #7ba95c #d8d88a', mont: ['#7fb0ba', '#55909a', '#357468'], sol: '#fff6d8' }]);
    const he = pal(h.herbe), ar = pal(h.arb), mo = h.mont.map(hx), ho = .80;
    return {
      cote, clair: hx(h.sol), sombre: he[0], fond: 'ciel', air: [.0028, .34, .16, 0], souffle: 1.1,
      nuages: { L, B1: [ho + .10, 1.25, .92, .30], B2: [ho + .02, .55, .34, .28], cirrus: .55, lisere: .16, pinceau: 5, c: pal(h.n), brume: hx(h.br) },
      u: { C: pal(h.ciel), P: [ho - .05, 0, 0, 0], Lu: [.5 + cote * .62, 1.75, .22, 0], E: [0, 0, 0, 1.05], cl: hx(h.sol), ce: [0, 0, 0] },
      loin: c => {
        const m = [.115, .075, .06].map((a, i) => { const o = c.r() * 90; return x => ho - .01 - i * .045 + a * (c.f(x * (1.7 + i) + o, i * 7) - .30) * 1.7; });
        const c1 = x => .70 + .11 * Math.sin(x * 2.6 + S[1] * 6) * -cote + .03 * c.n(x * 4 + 3), c2 = x => .56 + cote * (x - .5) * .20 + .05 * Math.sin(x * 4.2 + S[2] * 6), c3 = x => .36 - cote * (x - .5) * .16 + .03 * c.n(x * 3 + 30);
        m.forEach((f, i) => pente(c, f, ho - .13 - i * .04, [mel(mo[i], he[0], .18), mo[i], mel(mo[i], hx(h.br), .30), mel(mo[i], hx(h.br), .55)], L, 520, .020, { base: .42, fy: 14 }));
        const voile = (k, v) => ({ air: mel(hx(h.br), mo[1], .45), voile: v });
        for (let i = 0; i < 26; i++) { const x = c.r(), t = c.e(.018, .034); feuillage(c, x, c1(x) + t * .3, t, t * .8, ar, L, 34, .010, voile(0, .42)); }
        pente(c, c1, .46, he.map(q => mel(q, hx(h.br), .26)), L, 1900, .017, { base: .60 });
        for (let i = 0; i < 9; i++) { const x = .5 - cote * c.e(-.12, .46); arbre(c, x, c2(x) - .01, c.e(.07, .15), ar, L, ar[0], { n: 6, d: 60, t: .055, ...voile(0, .20) }); }
        pente(c, c2, .22, he.map(q => mel(q, hx(h.br), .08)), L, 2600, .021, { base: .60 });
        const ax = .5 + cote * -.27; arbre(c, ax, c3(ax) + .02, .74, ar, L, mel(ar[0], hx('#4a3528'), .5), { n: 15, d: 330, t: .023 });
        for (let i = 0; i < 150; i++) c.pose(ax - cote * c.e(-.1, .42), c3(ax) - c.e(-.01, .06), .010, c.e(.05, .1), PI / 2 + c.e(-.15, .15), he[0], .30, 0, { so: .5 });
        pente(c, c3, -.02, he, L, 2300, .028, { base: .50, ombre: .34 });
        herbes(c, 2600, .33, .02, .035, .13, he, { f: x => -cote * (x - .5) * .16, v: 0, ombre: .25, fl: .05, cf: [hx('#fff6e0'), hx('#f7d667'), hx('#c9b4ea')] });
        return x => { m.forEach((f, i) => { poly(x, ligne(f), css(mo[i])); }); poly(x, ligne(c1), css(mel(he[2], hx(h.br), .3))); poly(x, ligne(c2), css(he[2])); poly(x, ligne(c3), degr(x, 0, .4, [he[0], he[1], he[2]])); };
      },
      vif: c => { herbes(c, 620, .10, -.10, .15, .34, he, { v: .42, ombre: .42, w: .026, fl: .09, cf: [hx('#fff6e0'), hx('#f7d667'), hx('#c9b4ea')] }); pollen(c, 26, hx(h.sol), .007); },
      voile: { R1: [.5 + cote * .75, 2.35, .26, .55], R2: [.10, 1.2, .55, .15], cr: hx(h.sol) },
    };
  },

  cascade(r, S, g) {
    const cote = S[0] < .5 ? -1 : 1, L = [cote * .55, .83];
    const h = choix(g, [
      { lu: '#fbf6c8 #cfe39a #86b86a #3f7f55 #174a42', f: '#07231f #0f3f33 #23694a #6aa24e #e2e27c', eau: '#0b3b42 #2b7f86 #96d0c8 #fbfff2', ro: '#14252a #2f4648 #6b7f78 #c0c2a2 #f4ebc4', sol: '#fff3bd' },
      { lu: '#ffe9b4 #f6bf78 #bd8a58 #6b5f4c #2a3a3e', f: '#101f23 #26392f #6a5a30 #cf8b3d #ffd778', eau: '#12333f #3a6f7c #b9ccc0 #fff8e4', ro: '#17212a #37424a #796f69 #cfae86 #ffe6b8', sol: '#ffdc98' },
      { lu: '#eafbe8 #b5e4cf #6bb9ac #2f7f86 #12475a', f: '#06222e #0c4048 #1f6f64 #5fae78 #cfeea4', eau: '#0a3550 #2675a0 #92cfe2 #f6ffff', ro: '#10222e #2a4452 #63808a #b4cbc6 #eefae6', sol: '#e6fff0' }]);
    const f = pal(h.f), lu = pal(h.lu), ro = pal(h.ro), xc = .5 + cote * .05, F = [[xc + cote * .16, .075, 1.27, 1.13], [xc + cote * .05, .125, 1.075, .84], [xc - cote * .03, .205, .77, .40]];
    return {
      cote, clair: hx(h.sol), sombre: f[0], fond: 'cascade', air2: [.0022, .22, .10, 0], souffle: .8,
      u: { F, Lu: [.5, 1.8, 1, 0], ...Object.fromEntries(pal(h.eau).map((c, i) => ['e' + i, c])) },
      loin: c => {
        const cx = xc + cote * .14;
        for (let i = 0; i < 900; i++) { const x = c.e(-.05, 1.05), y = c.e(1.0, H + .03), d = Math.hypot((x - cx) * 1.3, (y - 1.62) * .85); c.pose(x, y, c.e(.02, .05), c.e(.05, .11), c.e(-1, 1), rampe(lu, d * 1.25 + c.e(-.1, .1)), .75, 0, { so: .6 }); }
        for (let i = 0; i < 13; i++) { const x = c.e(-.02, 1.02), d = Math.abs(x - cx); c.pose(x, 1.12, c.e(.006, .013), 1.25, c.e(-.06, .06), mel(rampe(lu, .45 + d * .7), f[1], .25), .8, 1, { so: .3, b: c.e(-.05, .05) }); }
        for (let i = 0; i < 34; i++) { const x = c.r(), d = Math.abs(x - cx), y = 1.18 + d * d * 1.6 + c.e(-.04, .85) * (.25 + d); feuillage(c, x, y, c.e(.06, .11), c.e(.05, .08), f, L, 70, .022, { air: rampe(lu, .28 + d * .4), voile: borne(.80 - d * .95, .1, .75) }); }
        for (let k = 0; k < 2; k++) for (const s of [-1, 1]) for (let i = 0; i < 13; i++) { const v = i / 12, bx = .5 + s * (.62 - .20 * Math.sin(v * 2.6) + c.e(-.05, .04) - k * -.06), y = 1.0 + v * 1.2; feuillage(c, bx, y, c.e(.12, .17), c.e(.075, .11), f, L, 150, .021, { air: lu[2], voile: k ? .04 : .22 }); }
        pente(c, () => 1.24, .2, f.map(q => mel(q, lu[2], .10)), L, 1500, .03, { base: .42 });
        return x => { x.fillStyle = degr(x, .9, H, [lu[3], lu[1], lu[2], lu[4]]); x.fillRect(-1, -1, 4, 4); poly(x, ligne(() => 1.24), css(f[1])); };
      },
      pres: c => {
        const mur = (s, x0, y, w, hh) => { rocher(c, x0 + s * w * .72, y, w, hh, ro, f, L); };
        const bord = (F0, y0, y1, k) => { for (const s of [-1, 1]) { const n = 7; for (let i = 0; i < n; i++) { const v = i / (n - 1), y = y0 + (y1 - y0) * v; for (let j = 5; j >= 0; j--) { const x = F0[0] + s * (F0[1] * 1.02 + .02 + j * .085 * k + v * .03 + c.e(-.01, .02)); if (x < -.12 || x > 1.12) continue; const w = c.e(.05, .085) * k; rocher(c, x + s * w * .55, y + j * .018 - .03, w, w * c.e(.7, 1.05), ro.map(q => mel(q, f[1], borne(j * .16, 0, .6))), f, L); } } } };
        bord(F[0], F[0][2], F[0][3] + .01, .62); for (const s of [-1, 1]) for (let i = 0; i < 7; i++) { const x = F[0][0] + s * (.17 + i * .06); feuillage(c, x, 1.23 + i * .012, .06, .045, f, L, 80, .017, { air: lu[2], voile: .16 }); }
        bord(F[1], F[1][2] + .01, F[1][3] + .01, .85); for (const s of [-1, 1]) for (let i = 0; i < 7; i++) { const x = F[1][0] + s * (.24 + i * .07); feuillage(c, x, 1.03 + i * .02 + c.e(-.02, .02), .075, .055, f, L, 110, .019); }
        bord(F[2], F[2][2] + .015, F[2][3] - .02, 1.12);
        for (const s of [-1, 1]) for (let i = 0; i < 8; i++) { const x = F[2][0] + s * (.30 + i * .055); feuillage(c, x, .74 + c.e(-.05, .05) + i * .012, .085, .06, f, L, 130, .021); }
        for (const [x, y, w] of [[F[2][0] - .10, .365, .055], [F[2][0] + .17, .345, .07], [F[2][0] + .02, .31, .035]]) rocher(c, x, y, w, w * .7, ro, f, L);
        for (const s of [-1, 1]) for (let i = 0; i < 7; i++) { const v = i / 6, x = .5 + s * (.52 - .16 * v * (s === cote ? .4 : 1) + c.e(-.02, .02)); rocher(c, x, .36 - v * .34, .10 + v * .05, .08 + v * .04, ro.map(q => mel(q, f[0], v * .35)), f, L); }
        for (const s of [-1, 1]) for (let i = 0; i < 5; i++) { const x = .5 + s * c.e(.36, .50), y = c.e(.14, .62), l = c.e(.10, .17); for (let j = 0; j < 9; j++) { const a = -1.25 + j * .31 + c.e(-.1, .1); c.pose(x, y, l * .055, l * c.e(.8, 1.1), a, rampe(f, .32 + .45 * Math.sin(a) * L[0] + c.e(0, .35)), 1, 1, { b: Math.sign(a) * .35 }); } }
      },
      vif: c => {
        /* fougères et feuilles tout près, dans l'ombre : elles encadrent */
        for (const s of [-1, 1]) for (let i = 0; i < 5; i++) { const x = .5 + s * c.e(.40, .60), y = c.e(-.12, .02), a0 = -s * c.e(.10, .75), l = c.e(.24, .40), b = -s * c.e(.15, .4), ph = c.r(), co = rampe(f, c.e(.12, .42)); c.pose(x, y, .004, l, a0, co, 1, 1, { b, v: .16, ph }); for (let k = 2; k < 15; k++) { const u = k / 15; for (const z of [-1, 1]) { const px = x + Math.sin(a0) * u * l + Math.cos(a0) * b * l * u * u, py = y + Math.cos(a0) * u * l - Math.sin(a0) * b * l * u * u; c.pose(px, py, l * .030 * (1.15 - u), l * .30 * Math.sin(PI * Math.min(1, u * .8 + .22)), a0 + b * u + z * 1.15, mel(co, f[3], c.e(0, .30)), 1, 3, { v: .16, ph, b: -z * .2 }); } } }
        for (let i = 0; i < 70; i++) { const s = c.r() < .5 ? -1 : 1, a = c.r(); c.pose(.5 + s * (.62 - a * .34), H + .05 - a * .02, c.e(.013, .024), c.e(.06, .12) * (1.4 - a), PI + s * c.e(-.9, .5), rampe(f, c.e(.05, .45)), 1, 3, { v: .35, b: c.e(-.3, .3) }); }
        pollen(c, 34, hx(h.sol), .008);
      },
      voile: { R1: [.5 + cote * .42, 2.28, .85, .62], R2: [.20, 1.6, .60, .14], cr: hx(h.sol) },
    };
  },

  /* ===== 2. Ciel de film ===== */
  crepuscule(r, S, g) {
    const cote = S[0] < .5 ? -1 : 1, ho = .60;
    const h = choix(g, [
      { ciel: '#ffd9a0 #ff9f86 #d8689a #5b4aa8 #131a55', n: '#3a2f78 #8a4c9c #ff8f86 #ffe9b8', br: '#e98a98', sol: '#ffd29a', eau: '#1a1c4e', te: '#130f33 #2a1f52 #57346b', et: .8 },
      { ciel: '#ffe6b0 #ffb35c #e86a4c #7f3d72 #1d1c4c', n: '#4a2a5c #a3445f #ff9a55 #fff0b4', br: '#f59a62', sol: '#ffcf7a', eau: '#24173f', te: '#1a0f28 #3a1c3c #6e3148', et: .45 },
      { ciel: '#ffe0cf #f7a8b8 #86a4e0 #2f69bf #0c2a70', n: '#31559f #7c8fd0 #f9b9c6 #fff3e0', br: '#d9b0cf', sol: '#ffe0c4', eau: '#0d2c62', te: '#0a1a40 #17305e #3a5488', et: .55 },
      { ciel: '#c9fff0 #6fe0d2 #2b9fc0 #2a4fa6 #141a58', n: '#23407f #4b74b8 #ff9fae #ffeccc', br: '#7fcfd0', sol: '#ffd9b0', eau: '#0c2856', te: '#081a38 #123255 #2a5a7c', et: .7 }]);
    const te = pal(h.te), sx = .5 + cote * .24, L = [cote * .62, -.05];
    return {
      cote, clair: hx(h.sol), sombre: te[0], fond: 'ciel', air: [.0008, .0, .0, 0], souffle: .8,
      nuages: { L: [cote * .80, .42], B1: [ho + .20, 1.32, 1.02, .22], B2: [ho + .07, .50, .40, .22], cirrus: .95, lisere: .55, pinceau: 4, c: pal(h.n), brume: hx(h.br) },
      u: { C: pal(h.ciel), P: [ho, h.et, 1, 0], Lu: [sx, ho + .085, .95, 0], E: [.42, .95, 0, 1.0], cl: hx(h.sol), ce: hx(h.eau) },
      loin: c => {
        const f1 = x => ho + .012 + .10 * Math.pow(c.f(x * 2.3 + 4), 1.2) * (.35 + 1.1 * Math.abs(x - sx)), f2 = x => ho + .006 + .085 * Math.max(0, (cote * (.5 - x) + .12)) * 1.6 + .018 * c.n(x * 11);
        const m1 = mel(te[2], hx(h.br), .42), m2 = mel(te[1], te[2], .35);
        for (let i = 0; i < 260; i++) { const x = c.r(); c.pose(x, c.e(ho, f1(x)), .006, c.e(.02, .05), PI / 2 + c.e(-.5, .5), mel(m1, hx(h.sol), c.r() * .16), .6, 0, { so: .4 }); }
        for (let i = 0; i < 170; i++) { const x = c.e(-.02, 1.02), t = f2(x); if (t - ho < .02) continue; conifere(c, x, t - .012, c.e(.022, .050), mel(m2, te[0], c.r() * .6), te[2], cote); }
        /* des lumières de village, au loin sur la rive */
        const v0 = .5 - cote * .22; for (let i = 0; i < 46; i++) { const x = v0 + (c.r() + c.r() - 1) * .26, y = ho + .006 + c.r() * c.r() * .035; c.pose(x, y, .0022, .0032, 0, mel([1, .82, .5], [1, .95, .8], c.r()), 1, 0, { so: .4 }); c.pose(x, y, .012, .024, 0, [.6, .36, .16], .35, 5); }
        return x => { poly(x, ligne(f1, ho), css(m1)); poly(x, ligne(f2, ho - .001), css(m2)); };
      },
      vif: c => { for (let i = 0; i < 230; i++) { const u = c.r(), x = cote > 0 ? u * u * 1.1 - .06 : 1.06 - u * u * 1.1, l = c.e(.10, .36) * (1.15 - .6 * u); c.pose(x, -.06, l * .016, l, c.e(-.25, .25), mel(te[0], te[1], c.r() * .7), 1, 1, { b: c.e(-.35, .35), v: .35, so: .06 }); if (c.r() < .20) { const ph = c.r(), b = c.e(-.3, .3); c.pose(x, -.05, .0016, l * 1.18, 0, te[0], 1, 1, { b, v: .35, ph }); for (let k = 0; k < 6; k++) c.pose(x, -.05, .0055, l * 1.18, 0, mel(te[0], te[2], .35), 1, 10, { b, v: .35, ph, ext: 1.02 - k * .035, z: .009 }); } } for (let i = 0; i < 16; i++) c.pose(sx + c.e(-.2, .2), c.e(.10, ho - .03), .022, .044, 0, hx(h.sol), .7, 6, { v: .9 }); },
      voile: { R1: [sx, ho + .1, .0, 1], R2: [.12, 2.2, .50, .10], cr: hx(h.sol) },
    };
  },

  boreale(r, S, g) {
    const cote = S[0] < .5 ? -1 : 1, ho = .56;
    const h = choix(g, [
      { ciel: '#2f7f8e #1b4f78 #14305f #0d1c46 #070d2a', a: ['#2effb0', '#22b8e8', '#a44cf0'], te: '#050b1c #0c1a34 #22406a', br: '#3f93a0', eau: '#061327' },
      { ciel: '#7a5a9a #4a3f88 #2a2c6c #16194a #090b2a', a: ['#ff6fb0', '#b45cff', '#4c6cff'], te: '#0a0820 #171338 #40346e', br: '#8a6cb0', eau: '#0d0c2c' },
      { ciel: '#5fa58c #2c6f72 #174a5c #0d2b44 #061426', a: ['#a8ff6a', '#2ef0a4', '#2c9cf0'], te: '#041014 #0a2228 #1f4c50', br: '#5fa08c', eau: '#061a20' }]);
    const te = pal(h.te), nei = mel(hx(h.br), [.85, .95, 1], .35);
    return {
      cote, clair: hx(h.a[0]), sombre: te[0], fond: 'ciel', souffle: .5, air: [.0006, 0, 0, 0],
      aurore: { a1: hx(h.a[0]), a2: hx(h.a[1]), a3: hx(h.a[2]) },
      u: { C: pal(h.ciel), P: [ho, 1.25, 1, 0], Lu: [.5 - cote * .3, ho + .05, .16, 0], E: [.30, .35, 1, .95], cl: mel(hx(h.a[0]), hx(h.br), .5), ce: hx(h.eau) },
      loin: c => {
        const pic = (o, b, a, fq) => x => { let y = 0, k = 1; for (let i = 0; i < 5; i++) { y += k * Math.abs(c.n(x * fq * (1 << i) + o + i * 9) - .5) * 2; k *= .5; } return b + a * (1.62 - y) * 1.0; };
        const f0 = pic(3, ho + .02, .26, 2.3), f1 = x => pic(30, ho + .01, .15, 2.9)(x) + .06 * cote * (.5 - x), f2 = x => ho + .012 + .09 * Math.max(0, cote * (x - .5) + .05) + .012 * c.n(x * 9);
        const mont = (f, a, b, n, al) => { for (let i = 0; i < n; i++) { const x = c.e(-.02, 1.02), top = f(x), v = Math.pow(c.r(), 1.7), y = top - (top - ho) * v, s = (f(x + .012) - f(x - .012)) / .024, lit = -s * cote * .5 + .35 + (c.n(x * 13, y * 11) - .5) * .8; const k = lit > .50 && v < .70 ? mel(b, nei, borne(1 - v * 1.6)) : mel(a, te[0], v * .1); c.pose(x, y - .013, c.e(.005, .010), c.e(.016, .036), (s > 0 ? -.75 : .75) + PI / 2 * 0 + c.e(-.35, .35), k, al, 0, { so: .3 }); } };
        mont(f0, mel(te[2], hx(h.br), .32), mel(te[2], hx(h.br), .6), 1900, .8); mont(f1, mel(te[1], te[2], .7), mel(te[2], hx(h.br), .4), 1700, .85);
        for (let i = 0; i < 240; i++) c.pose(c.r(), ho + c.e(0, .05), .010, c.e(.10, .25), PI / 2, hx(h.br), .06, 0, { so: .9 });
        for (let i = 0; i < 190; i++) { const u = c.r(), x = .5 + cote * (.54 - u * u * .95); conifere(c, x, f2(x) - .015, c.e(.03, .085) * (1.15 - .6 * u), mel(te[0], te[1], c.r() * .8), te[2], -cote); }
        return x => { poly(x, ligne(f0, ho), css(mel(te[2], hx(h.br), .28))); poly(x, ligne(f1, ho), css(mel(te[1], te[2], .7))); poly(x, ligne(f2, ho - .002), css(te[0])); };
      },
      vif: c => { for (const s of [-1, 1]) for (let i = 0; i < 4; i++) { const x = .5 + s * c.e(.36, .56), l = c.e(.35, .85) * (s === cote ? 1.25 : .7); conifere(c, x, -.08, l, te[0], te[1], -cote); } for (let i = 0; i < 160; i++) { const l = c.e(.05, .15); c.pose(c.e(-.02, 1.02), -.05, l * .03, l, c.e(-.4, .4), te[0], 1, 1, { b: c.e(-.3, .3), v: .3 }); } },
      voile: { R1: [.5, 2, 0, 1], R2: [0, 1, .42, .08], cr: [0, 0, 0] },
    };
  },

  /* ===== 3. Lumière et détail ===== */
  rosee(r, S, g) {
    const cote = S[0] < .5 ? -1 : 1;
    const h = choix(g, [
      { f: '#0a2a20 #1f5a34 #6d9a3c #d6c65a #ffeeb0', v: '#06241c #125036 #3a8a3e #9cc64a #f2f08c', sol: '#fff0b0', bo: ['#fff2b8', '#cfe87a', '#ffd487'] },
      { f: '#0b2234 #1c5468 #4c9aa0 #a8d8c4 #f4fbe0', v: '#061f2c #0f4a52 #2a8478 #7cc8a0 #e4fbd0', sol: '#eafff0', bo: ['#dcfff4', '#8fe0d8', '#fff0c8'] },
      { f: '#251a30 #5a3550 #b0605a #f0a86a #ffe2ac', v: '#10201f #24453a #5a7a40 #d0a850 #ffe59a', sol: '#ffd89c', bo: ['#ffd49a', '#ff9f86', '#fff0c8'] }]);
    const v = pal(h.v), sol = hx(h.sol), lx = .5 + cote * .24;
    return {
      cote, clair: sol, sombre: v[0], fond: 'flou', souffle: .55,
      u: { C: pal(h.f).slice(), P: [0, 0, 0, 0], Lu: [lx, 1.66, .34, 0], cl: sol },
      vif: c => {
        for (let i = 0; i < 58; i++) { const d = c.r(), y = c.e(.25, H), pr = Math.exp(-Math.hypot((c.r() - .5) * .3, y - 1.5)); c.pose(borne(lx + (c.r() + c.r() - 1) * .85, -.05, 1.05), y, c.e(.018, .075) * (1 + .4 * d), 0, 0, hx(h.bo[i % 3]), c.e(.22, .75) * (.35 + pr), 2, { v: 1, so: .12 }); const q = c.d; q[q.length - 13] = 2 * q[q.length - 14]; }
        const brin = (x, y, w, l, a, b, lu, so, vt, n) => {
          const ph = c.r(); c.pose(x, y, w, l, a, rampe(v, lu), 1, 1, { b, v: vt, so, ph });
          for (let i = 0; i < n; i++) { const u = i ? c.e(.30, .95) : .985, k = w * (i ? c.e(.32, .72) : .70) + .004, z = k * (i ? c.e(.95, 1.1) : 1.18); if (!i) c.d; c.pose(x, y, k * 1.0, l, a, rampe(v, lu + .2), 1, 14, { b, v: vt, ph, ext: u, z }); if (c.r() < .5) c.pose(x, y, k * 3.4, l, a, sol, .55, 16, { b, v: 1.1, ph, ext: u + .008, z: k * 3.4 }); }
        };
        for (let i = 0; i < 34; i++) brin(c.e(-.1, 1.1), c.e(-.25, .05), c.e(.022, .042), c.e(.5, 1.25), c.e(-.6, .6), c.e(-.7, .7), c.e(.18, .55), 1.0, .3, 0);
        for (let i = 0; i < 26; i++) brin(c.e(-.1, 1.1), c.e(-.25, .0), c.e(.014, .030), c.e(.4, 1.1), c.e(-.6, .6), c.e(-.8, .8), c.e(.25, .70), .38, .3, 0);
        for (let i = 0; i < 17; i++) { const x = c.e(-.08, 1.08); brin(x, c.e(-.25, -.08), c.e(.020, .036), c.e(.45, 1.18), c.e(-.45, .45) - (x - .5) * .5, c.e(-.75, .75), c.e(.40, .82), .03, .22, i % 3 ? 2 + (c.r() * 4 | 0) : 0); }
        for (let i = 0; i < 6; i++) { const s = i % 2 ? 1 : -1; brin(.5 + s * c.e(.38, .62), -.25, c.e(.05, .085), c.e(.4, .75), -s * c.e(-.1, .5), c.e(-.3, .3), c.e(.02, .22), 1.1, .2, 0); }
        pollen(c, 40, sol, .009);
      },
      voile: { R1: [lx + cote * .2, 2.3, .55, .80], R2: [.07, 1.5, .60, .05], cr: sol },
    };
  },

  rive(r, S, g) {
    const cote = S[0] < .5 ? -1 : 1, ho = 1.16;
    const h = choix(g, [
      { f: '#0d2f3a #174f58 #3f8a7a #e8c27a #fff0c0', v: '#07261f #165236 #4a9440 #b6cf4c #fbf29a', sol: '#ffe6a4', bo: ['#fff0b8', '#ffd07a', '#d6f0a0'] },
      { f: '#1c1c40 #433468 #a8587c #ff9f70 #ffe2a4', v: '#1c1024 #5a1c2c #b83a30 #f28238 #ffd36e', sol: '#ffcb88', bo: ['#ffd292', '#ff9a78', '#fff0c8'] },
      { f: '#0a2748 #15508a #3f90c0 #a4d8e4 #f2ffff', v: '#062433 #0f5058 #2f9080 #92d49c #effbc4', sol: '#f2fbff', bo: ['#ffffff', '#a8e4ff', '#fff0d0'] }]);
    const v = pal(h.v), sol = hx(h.sol), lx = .5 + cote * .16, C = pal(h.f);
    return {
      cote, clair: sol, sombre: v[0], fond: 'flou', souffle: 1,
      u: { C: [C[0], C[1], C[3], C[2], C[1]], P: [ho, 0, 0, 0], Lu: [lx, 1.30, .46, 0], cl: sol },
      vif: c => {
        for (let i = 0; i < 26; i++) { const x = c.r(); c.pose(x, ho + c.e(-.005, .05) + .16 * Math.abs(x - lx), c.e(.08, .15), c.e(.10, .20), 0, mel(v[1], C[1], .5), .42, 0, { so: 1 }); }
        for (let i = 0; i < 130; i++) { const e = Math.pow(c.r(), 1.4), y = ho - .015 - e * 1.0; let t = .006 + e * .046; const x = lx + (c.r() + c.r() - 1) * (.30 + e * .62); t *= c.e(.6, 1.2); c.pose(x, y, t, t * 2, 0, hx(h.bo[i % 3]), c.e(.16, .62) * (1 - e * .45), 2, { v: 3.4, so: .16 }); }
        for (let i = 0; i < 26; i++) { const e = c.r(); c.pose(lx + (c.r() + c.r() - 1) * .4, ho - .03 - e * .7, .02 + e * .03, .04 + e * .06, 0, sol, .75, 6, { v: 1.3 }); }
        /* les branches : floues derrière, nettes devant, traversées par le soleil */
        const branche = (x, y, a, l, b, so, lu, n, t) => { const ph = c.r(); c.pose(x, y, .0075, l, a, mel(v[0], [.2, .12, .1], .5), 1, 1, { b, v: .05, so: Math.max(so, .05), ph }); for (let i = 0; i < n; i++) { const u = .12 + .88 * i / n, px = x + Math.sin(a) * u * l + Math.cos(a) * b * l * u * u, py = y + Math.cos(a) * u * l - Math.sin(a) * b * l * u * u; for (let k = 0; k < 3; k++) c.pose(px + c.e(-.01, .01), py + c.e(-.01, .01), t * c.e(.20, .30), t * c.e(.75, 1.3), PI + c.e(-1.15, 1.15), rampe(v, lu + c.e(-.26, .28)), 1, 3, { b: c.e(-.35, .35), v: .55, so, ph: c.r() }); } };
        const s = -cote; for (let i = 0; i < 5; i++) branche(.5 + s * c.e(.45, .66), H + c.e(-.42, .06), -s * c.e(1.5, 2.1), c.e(.45, .8), -s * -c.e(.1, .3), .75, .40, 14, .13);
        for (let i = 0; i < 6; i++) branche(.5 + s * c.e(.48, .62), H + c.e(-.50, .05), -s * c.e(1.55, 2.15), c.e(.40, .78), s * c.e(.05, .3), .035, .58, 17, .105);
        branche(.5 - s * .60, H + .02, s * 1.95, .52, -s * .2, .035, .55, 13, .10); 
        for (const z of [-1, 1]) for (let i = 0; i < 34; i++) { const l = c.e(.12, .42); c.pose(.5 + z * (.56 - Math.pow(c.r(), 1.6) * .36), -.08, l * .020, l, c.e(-.25, .25) - z * .12, rampe(v, c.e(.02, .42)), 1, 1, { b: c.e(-.4, .4), v: .4, so: i % 3 ? .06 : .8 }); }
        pollen(c, 26, sol, .008);
      },
      voile: { R1: [lx + cote * .3, 2.3, .40, .7], R2: [.06, 1.6, .60, .05], cr: sol },
    };
  },

  /* ===== 4. Aplats simples ===== */
  riziere(r, S, g) { return campagne(r, S, g, 0); },
  campagne(r, S, g) { return campagne(r, S, g, 1); },
};

function campagne(r, S, g, soir) {
  const cote = S[0] < .5 ? -1 : 1, L = [cote * .7, .72], ho = .86;
  const h = soir ? choix(g, [
    { ciel: '#ffd98e #ffab78 #ec7f86 #8d6aa8 #3f4a8e', n: '#8a5c96 #d9778c #ffc187 #fff0b8', m: ['#8a6a9c', '#5f5488', '#3a4270'], c: '#243452 #35506a #4f7a6c #86995c #d8b35a', sol: '#fff0b0', r: .070, et: 0, toit: '#4a3450 #6b4660 #ffd98a' },
    { ciel: '#5f86b8 #3f64a4 #2c4a8a #1e346c #14234e', n: '#29427c #3d5c98 #6f8fc0 #c4d6ea', m: ['#355488', '#28416f', '#1c2f56'], c: '#101f3a #183252 #23506a #37727a #7fae94', sol: '#fdf3cc', r: .062, et: 1, toit: '#172340 #22345a #ffd98a' },
    { ciel: '#ffe9c2 #ffc9a8 #e8a3b4 #a08cc4 #5a68ac', n: '#9a80b4 #dc9cb0 #ffd9b0 #fff6d4', m: ['#a08ab4', '#7170a0', '#4a5c86'], c: '#2c4a62 #3f6c74 #64957a #a9b56e #f0d183', sol: '#fff4cc', r: .066, et: 0, toit: '#5a4664 #7c5a74 #ffe2a0' }]) : choix(g, [
    { ciel: '#cdeee6 #8fd3e4 #55b0dc #3189c8 #2268ac', n: '#8fb8dc #bcd9ec #f4fbfb #ffffff', m: ['#7fb8c8', '#4f9a96', '#2f7a66'], c: '#1f5a48 #2f7f50 #58a552 #98c856 #dfe67a', sol: '#fffbe0', r: 0, et: 0, toit: '#3f4f6c #5a6d8c #f4ead0' },
    { ciel: '#f4f0cc #b8e2cc #79c8d0 #44a0c0 #2f7aa4', n: '#8fc0c8 #c4e0d8 #fbf8e4 #ffffff', m: ['#8cc4b4', '#5ea688', '#3a8660'], c: '#28603a #44853e #7bab42 #c0cc4e #f4ea84', sol: '#fff6c8', r: 0, et: 0, toit: '#7a4a40 #a0604a #f8ecd0' },
    { ciel: '#d6f0f4 #a4d4ee #74b0e4 #4c86d0 #3a66b0', n: '#94a8dc #c0cdf0 #f8f4fc #ffffff', m: ['#94b0d8', '#648cb8', '#3f7090'], c: '#1f5060 #2f7870 #52a078 #8cc880 #d8ec9c', sol: '#fff8ec', r: 0, et: 0, toit: '#34486c #4c6890 #f4ecdc' }]);
  const m = h.m.map(hx), k = pal(h.c), toit = pal(h.toit), so = [.5 + cote * .22, 1.30];
  return {
    cote, clair: hx(h.sol), sombre: k[0], fond: 'ciel', air: [.0, .13, .0, 0], souffle: .9,
    nuages: { L, B1: [ho + .20, .95, .86, soir ? .44 : .33], B2: [ho + .07, .42, .36, .42], cirrus: soir ? .8 : .5, aplat: 1, pinceau: 5, c: pal(h.n), brume: pal(h.ciel)[1] },
    u: { C: pal(h.ciel), P: [ho, h.et, 1, 1], Lu: [...so, soir ? .30 : 0, h.r], E: [.22, .0, 0, 1.0], cl: hx(h.sol), ce: mel(pal(h.ciel)[2], k[0], .35) },
    loin: c => x => {
      const f1 = x => ho + .02 + .15 * c.n(x * 2.2 + 3) + .03 * c.n(x * 7), f2 = x => ho + .0 + .13 * c.n(x * 2.9 + 40) * (1 - .4 * cote * (x - .5)), f3 = x => ho - .03 + .11 * Math.pow(borne(.5 + cote * (x - .42)), 1.5) + .02 * c.n(x * 8 + 70);
      /* massif d'arbres en trois tons plats */
      const bois = (f, n, t, tons, dy = 0) => { const b = []; for (let i = 0; i < n; i++) { const u = (i + c.r()) / n * 1.06 - .03; b.push([u, f(u) + dy + c.e(-.3, .3) * t, t * c.e(.7, 1.25)]); } tons.forEach((co, j) => { x.fillStyle = css(co); x.beginPath(); for (const [a, y, q] of b) { const s = q * (1 - j * .24), X = a + cote * q * j * .20, Y = y + q * j * .24; for (let z = 0; z < 7; z++) { const an = z / 7 * 2 * PI + a * 9; const u = X + Math.cos(an) * s * .52, w = Y + Math.sin(an) * s * .42, e = s * (.44 + .14 * Math.sin(z * 2.7 + a * 40)) * (j > 1 ? .72 : 1); if (j > 1 && Math.sin(an) < -.2) continue; x.moveTo(u + e, w); x.arc(u, w, e, 0, 7); } } x.fill(); }); };
      poly(x, ligne(f1, .3), css(m[0])); poly(x, ligne(u => f1(u) - .035 - .05 * c.n(u * 9 + 5), .3), css(mel(m[0], m[1], .22)));
      poly(x, ligne(f2, .3), css(m[1])); bois(f2, 34, .024, [m[1], mel(m[1], m[0], .30)]);
      poly(x, ligne(f3, .3), css(m[2])); bois(f3, 30, .036, [m[2], mel(m[2], k[2], .35), mel(m[2], k[3], .42)], .0);
      /* la plaine : bandes de rizières en perspective, l'eau laisse voir le ciel */
      const F = [.5 - cote * .30, ho + .02], sol = ho - .035; x.fillStyle = degr(x, -.1, sol, [k[1], k[2], mel(k[3], k[2], .3)]); x.fillRect(-.1, -.2, 1.3, sol + .2);
      const bandes = [0, .045, .10, .175, .28, .43, .64, .95]; const ray = [-7, -3.6, -1.7, -.62, .38, 1.4, 3.0, 6.5];
      const pt = (a, d) => [F[0] + cote * a * (d + .03), sol - d];
      if (soir) { /* une rivière paresseuse, l'eau laisse voir le ciel */
        const a0 = S[2] * .6, mi = d => F[0] + cote * (.05 + .62 * d + .20 * Math.sin(d * 7.5 + a0) * Math.sqrt(d + .02)), la = d => .010 + .34 * Math.pow(d, 1.15) + .02 * Math.sin(d * 19);
        for (let z = 0; z < 5; z++) { const q = [.05, .13, .24, .40, .62][z]; poly(x, ligne(u => sol - q + .02 * Math.sin(u * 6 + z * 2) + .012 * c.n(u * 11 + z * 9), -.2), css(mel(k[3], k[1], .10 + z * .20))); }
        const riv = e => { const p = []; for (let i = 0; i <= 60; i++) { const d = .004 + i / 60 * .95; p.push([mi(d) - la(d) - e * (.25 + d), sol - d]); } for (let i = 60; i >= 0; i--) { const d = .004 + i / 60 * .95; p.push([mi(d) + la(d) + e * (.25 + d), sol - d]); } return p; };
        poly(x, riv(.030).map(([a, b]) => [a, b + .004]), css(k[1])); poly(x, riv(.018), css(mel(k[4], k[1], .35))); x.globalCompositeOperation = 'destination-out'; poly(x, riv(0), '#000'); x.globalCompositeOperation = 'source-over';
        for (const [q, e] of [[.05, .017]]) { const f = u => { const v = (u - mi(q)) / 1; return Math.abs(v) < la(q) + .07 + e ? -1 : sol - q; }; bois(f, 13, e, [k[0], k[1], mel(k[2], k[1], .4)]); }
        const touf = []; for (let i = 0; i < 46; i++) { const d = .02 + Math.pow(c.r(), 1.5) * .8, s = c.r() < .5 ? -1 : 1; touf.push([mi(d) + s * (la(d) + c.e(.0, .5) * (d + .05)), sol - d, .008 + .05 * d]); } touf.sort((u, v) => v[1] - u[1]);
        for (const [X, Y, t] of touf) for (const [q, co] of [[1.25, k[0]], [1, k[1]], [.6, k[2]]]) { x.fillStyle = css(co); x.beginPath(); for (let z = -3; z <= 3; z++) { x.moveTo(X + z * t * .22 - t * .10 * q, Y); x.lineTo(X + z * t * .34 * q, Y + t * q * (1.2 - Math.abs(z) * .16)); x.lineTo(X + z * t * .22 + t * .10 * q, Y); } x.fill(); }
      } else for (let i = 0; i < bandes.length - 1; i++) for (let j = 0; j < ray.length - 1; j++) {
        const d0 = bandes[i] + .003 + i * .0011, d1 = bandes[i + 1] - .003 - i * .0011, a0 = ray[j] + .06, a1 = ray[j + 1] - .06, q = c.r(), eau = q < .40, P = [pt(a0, d0), pt(a1, d0), pt(a1, d1), pt(a0, d1)];
        if (j === 3) continue; /* le chemin */
        const co = [k[2], k[3], mel(k[3], k[4], .5)][Math.floor(c.r() * 3)];
        if (eau) { poly(x, P.map(([a, b]) => [a, b - .004 - i * .001]), css(k[1])); x.globalCompositeOperation = 'destination-out'; poly(x, P, '#000'); x.globalCompositeOperation = 'source-over';
          for (let z = 1; z < 7 + i * 2; z++) { const v = z / (7 + i * 2), d = d0 + (d1 - d0) * v, y = sol - d, n = 26; for (let w = 0; w < n; w++) { const a = a0 + (a1 - a0) * (w + .5) / n, X = F[0] + cote * a * (d + .03); if (X < -.02 || X > 1.02) continue; const t = .003 + .030 * d; for (const s of [-1, 0, 1]) { x.beginPath(); x.moveTo(X - t * .08, y); x.lineTo(X + t * .08, y); x.lineTo(X + s * t * .35, y + t * (s ? .8 : 1)); x.fillStyle = css(k[w % 3 ? 2 : 3]); x.fill(); } } } }
        else { poly(x, P, css(co)); const n = 5 + i; for (let z = 0; z < n; z++) { const d = d0 + (d1 - d0) * (z + .5) / n, ua = pt(a0, d)[0], ub = pt(a1, d)[0], u = Math.max(-.02, Math.min(ua, ub)), w = Math.min(1.02, Math.max(ua, ub)); if (w < u) continue; x.strokeStyle = css(mel(co, k[1], .30)); x.lineWidth = .0012 + d * .003; x.beginPath(); for (let s = u; s <= w; s += .012 + d * .02) { const e = .003 + d * .016; x.moveTo(s, sol - d); x.lineTo(s + e * .3 * cote, sol - d + e); } x.stroke(); } }
      }
      if (!soir) { const ch = [pt(ray[3] + .05, 0), pt(ray[4] - .05, 0), pt(ray[4] - .05, 1), pt(ray[3] + .05, 1)]; poly(x, ch, css(mel(k[2], k[3], .35)));
      for (const [a, b] of [[-.44, -.23], [.0, .21]]) poly(x, [pt(a, .002), pt(b, .002), pt(b, 1), pt(a, 1)], css(mel(mel(k[4], hx('#c8a880'), .55), k[1], soir ? .35 : .12))); }
      bois(() => sol + .002, 40, .017, [mel(k[0], m[2], .4), k[1], k[2]]);
      /* une petite maison au bord des arbres */
      const mx = .5 + cote * .25, my = sol - .008, e = .115; poly(x, [[mx - e * .5, my], [mx + e * .5, my], [mx + e * .5, my + e * .42], [mx - e * .5, my + e * .42]], css(mel(toit[2], k[0], soir ? .55 : .06))); poly(x, [[mx - e * .5, my + e * .30], [mx + e * .5, my + e * .30], [mx + e * .5, my + e * .42], [mx - e * .5, my + e * .42]], css(mel(toit[2], k[0], soir ? .7 : .32)));
      for (const u of [-.30, .02, .24]) { x.fillStyle = css(soir ? hx('#ffdf90') : mel(k[0], m[2], .4)); x.fillRect(mx + u * e, my + e * .06, e * .15, e * .24); }
      poly(x, [[mx - e * .70, my + e * .36], [mx + e * .70, my + e * .36], [mx + e * .42, my + e * .82], [mx - e * .42, my + e * .82]], css(toit[0])); poly(x, cote > 0 ? [[mx + e * .10, my + e * .36], [mx + e * .70, my + e * .36], [mx + e * .42, my + e * .82], [mx + e * .10, my + e * .82]] : [[mx - e * .70, my + e * .36], [mx - e * .10, my + e * .36], [mx - e * .10, my + e * .82], [mx - e * .42, my + e * .82]], css(toit[1]));
      /* poteaux et fils, le long du chemin */
      const po = [[.80, 1], [.36, .50], [.165, .26], [.07, .14]].map(([d, t]) => { const [a, b] = pt(.78, d); return [a, b, .62 * t]; }); x.strokeStyle = x.fillStyle = css(mel(k[0], m[2], .3));
      po.forEach(([a, b, t]) => { x.fillRect(a - t * .009, b, t * .018, t); x.fillRect(a - t * .085, b + t * .90, t * .17, t * .014); x.fillRect(a - t * .065, b + t * .82, t * .13, t * .012); });
      x.lineWidth = .0016; for (const s of [-.075, .075]) for (let i = 0; i < 3; i++) { const [a, b, t] = po[i], [a2, b2, t2] = po[i + 1]; x.beginPath(); x.moveTo(a + s * t, b + t * .91); x.quadraticCurveTo((a + a2) / 2, (b + t * .91 + b2 + t2 * .91) / 2 - .05 * t, a2 + s * t2, b2 + t2 * .91); x.stroke(); }
    },
    vif: c => { for (let q = 0; q < 3; q++) { const co = [mel(k[1], k[2], .5), k[1], k[0]][q]; for (let i = 0; i < 120; i++) { const l = c.e(.08, .19) * (1.1 - q * .12); const x = c.e(-.04, 1.04); c.pose(x, -.03 - q * .02 + (2 - q) * .035 + .10 * Math.pow(Math.abs(x - .5) * 2, 2), l * .050, l, c.e(-.28, .28), mel(co, k[2], c.r() * .25), 1, 1, { b: c.e(-.3, .3), v: .45 }); } } if (!soir) for (let i = 0; i < 16; i++) { const x = c.e(-.02, 1.02), l = c.e(.13, .22), ph = c.r(), b = c.e(-.2, .2), y = -.02 + .10 * Math.pow(Math.abs(x - .5) * 2, 2); c.pose(x, y, .002, l, 0, k[2], 1, 1, { b, v: .45, ph }); c.pose(x, y, .014, l, 0, [1, .98, .92], 1, 18, { b, v: .45, ph, ext: 1, z: .011 }); } },
    voile: { R1: [...so, 0, 1], R2: [soir ? .10 : 0, 2, .34, .05], cr: hx(h.sol) },
  };
}
