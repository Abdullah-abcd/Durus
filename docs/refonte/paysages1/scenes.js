  /* tour 4 : des lieux qui émerveillent. Les crêtes traversent l'écran, rien ne se rejoint au milieu, pas de sapins */
  /* un versant : une longue pente qui descend d'un bord vers le ruisseau, un liseré de lumière sur la crête */
  const versant = (c, a, b, d, cl) => { const p = ([x, y]) => [W * x, H * y], haut = () => { c.moveTo(...p(a)); c.bezierCurveTo(...p(b[0]), ...p(b[1]), ...p(b[2])); }; c.beginPath(); haut(); c.quadraticCurveTo(...p(d[0]), ...p(d[1])); c.closePath(); c.fillStyle = degr(c, H * a[1], H * d[1][1], cl[0], cl[1]); c.fill(); c.strokeStyle = 'rgba(214,206,232,.42)'; c.lineWidth = 2 * u; c.beginPath(); haut(); c.stroke(); };
  /* les deux ou trois traits très fins d'une eau calme */
  /* le reflet en petits traits (son image du 31 déc., envoyée deux fois) : très fins, courts, inégaux, à peine plus clairs que l'eau,
     serrés sous l'astre et de plus en plus rares vers les bords. Jamais de contour ni de rang régulier */
  const fils = (hz, col, sx, { n = 190, large = 1, bas = .85, force = 1 } = {}) => t => { const r = de(89); for (let i = 0; i < 4; i++) r(); g.fillStyle = col;
    for (let i = 0; i < n; i++) { const d = r() ** 1.25, a = (r() + r() + r() - 1.5) / 1.5, loin = i % 9 === 0, ph = r() * TAU, v = .35 + .8 * r();
      const x = (loin ? r() : sx + a * (.1 + .26 * d) * large) * W + Math.sin(t * v * .6 + ph) * (2 + 7 * d) * u, y = H * (hz + .006 + d * (1 - hz) * bas * .8) + (r() - .5) * 4 * u;
      g.globalAlpha = Math.max(0, force * (.34 + .34 * Math.sin(t * v + ph)) * (1 - d * .45) * (loin ? .55 : 1 - Math.abs(a) * .55));
      lame(g, x, y, (2.5 + 15 * r() ** 2 + 5 * d) * u * (loin ? .8 : 1), (.45 + .45 * d) * u); }
    g.globalAlpha = 1; };
  /* une arête rocheuse : de grandes pentes et de petites dents, jamais de bosse */
  const rocher = (pts, ampl, graine) => { const r = de(graine * 53 + 11); for (let i = 0; i < 6; i++) r(); const l = [[W * pts[0][0], H * pts[0][1]]]; for (let i = 1; i < pts.length; i++) { const a = l[l.length - 1], b = [W * pts[i][0], H * pts[i][1]], d = Math.abs(b[1] - a[1]); casse(a, b, r, ampl, 6).forEach(([x, y], k, m) => { if (k) l.push([x, y + Math.sin(Math.PI * k / (m.length - 1)) * d * .14]); }); } return l; };
  /* un plan de montagnes : une seule couleur, une crête nette sans petites bosses, au plus une limite d'ombre qui descend du sommet, la brume au pied */
  const plan = (c, pts, graine, cl, brume, ombre, { pied = .62, roc = .03, bm = .85, lum = 'rgba(255,232,206,.5)' } = {}) => { const l = rocher(pts, roc, graine), B = H * pied, f = tracer(c, l, H), top = Math.min(...l.map(q => q[1])); f(); c.fillStyle = degr(c, top, B, cl[0], cl[1]); c.fill();
    if (ombre) { const [x, y] = l.reduce((a, q) => q[1] < a[1] ? q : a), h = B - y, r = de(graine * 7 + 5); r(); r(); r(); const k = .05 + .09 * r(), j = .03 + .07 * r();
      c.save(); f(); c.clip(); c.beginPath(); c.moveTo(x, y - 3); c.bezierCurveTo(x + h * k, y + h * .3, x - h * j, y + h * .52, x + h * .04, y + h * .72); c.bezierCurveTo(x + h * k, y + h * .86, x - h * .04, B, x - h * .1, B + 40); c.lineTo(W * 2, B + 40); c.lineTo(W * 2, y - 3); c.closePath(); c.fillStyle = degr(c, y, B, ombre[0], ombre[1]); c.fill(); c.restore(); }
    c.save(); f(); c.clip(); c.filter = `blur(${2 * u}px)`; c.beginPath(); suivre(c, l); c.strokeStyle = lum; c.lineWidth = 3.4 * u; c.stroke(); c.restore();
    f(); c.fillStyle = degr(c, B - H * .11, B, rgba(brume, 0), rgba(brume, bm)); c.fill(); };
  /* un astre : petit, un grand halo doux */
  const astre = (c, x, y, r, halo1, a = .7) => { halo(c, x, y, r * 7, halo1, a); soleil(c, x, y, r, .5); };
  /* les nuages : de simples traits effilés */
  const traits = (c, col, liste) => { for (const [x, y, l, a, e = 2] of liste) { c.fillStyle = rgba(col, a); lame(c, W * x, H * y, W * l / 2, e * u); } };

  /* la brume qui glisse entre les plans */
  const brumes = (y0, ecart, col, a, n = 6) => t => { for (let i = 0; i < n; i++) { const r = de(311 + i), y = y0 + ecart * r(), q = (r() + t * (.006 + .012 * r())) % 1.6 - .3; g.save(); g.translate(W * q, H * y); g.scale(1, .09 + .05 * r()); halo(g, 0, 0, W * (.35 + .3 * r()), col, a * (.6 + .4 * r())); g.restore(); } };

  /* ================== un même lieu à cinq moments ==================
     Chaque lieu est dessiné une fois ; seules les couleurs, l'astre et les étoiles changent avec le moment.
     Le moment d'origine de chaque lieu garde ses couleurs approuvées. */
  const melange = (a, b, t) => '#' + [1, 3, 5].map(i => Math.round(mix(parseInt(a.slice(i, i + 2), 16), parseInt(b.slice(i, i + 2), 16), t)).toString(16).padStart(2, '0')).join('');
  const S = () => Math.min(W, H * .62);
  const MOMENTS = {
    matin: { ciel: ['#2d4a86', '#5c74ae', '#a99ac0', '#e8aaa4', '#ffd4a2'], astre: { x: .4, dy: .05, r: .07, col: '#fff3d0', halo: '#ffe0a8', a: .7 }, clair: ['#f6c2b0', '#e8907c'], ombre: ['#b890b8', '#3c2c60'], brume: '#ffd4c4', lum: 'rgba(255,226,208,.5)', trait: '#ffd4cc', nuage: ['#b889b4', '#ffdcc0'], mont: ['#e6afaa', '#1e1c3e'], eau: ['#6a5a90', '#1c2250'], reflet: '#ffe6c8', force: 1, sable: ['#d8a0a0', '#3c2a58'], etoiles: .24, grain: '#ffe0c8' },
    jour: { ciel: ['#2f6fb8', '#4c90d0', '#7cb4e0', '#b4dcee', '#e4f4f4'], astre: { x: .68, dy: .3, r: .048, col: '#fffdf0', halo: '#fff4c8', a: .75 }, clair: ['#eccaa4', '#f2bc80'], ombre: ['#c89c98', '#8c5448'], brume: '#d8ecf4', lum: 'rgba(255,248,228,.6)', trait: '#ffffff', nuage: ['#e8f2fa', '#ffffff'], mont: ['#a4c4e0', '#1c3c5c'], eau: ['#48a4c0', '#0c4878'], reflet: '#ffffff', force: 1.1, sable: ['#f0dcb8', '#b48c68'], etoiles: 0, grain: '#ffffff' },
    couchant: { ciel: ['#2a2a62', '#5c4684', '#b4628c', '#f28c84', '#ffd0a0'], astre: { x: .66, dy: .07, r: .055, col: '#fff3d0', halo: '#ffd0a0', a: .8 }, clair: ['#f89c7c', '#d8646c'], ombre: ['#bc7090', '#42245c'], brume: '#ff9c80', lum: 'rgba(255,222,196,.55)', trait: '#ffb4a8', nuage: ['#90608c', '#ffc0a8'], mont: ['#e09898', '#1e1438'], eau: ['#6c4880', '#201848'], reflet: '#fff0c8', force: 1.8, sable: ['#b47c80', '#34204c'], etoiles: .22, grain: '#ffe0bc' },
    nuit: { ciel: ['#081230', '#14285a', '#24488c', '#4874b0', '#8cb0d0'], astre: { x: .83, dy: .29, r: .065, col: '#fff0b4', halo: '#ffe08c', a: .85, lune: true }, clair: ['#8ca4c8', '#3c5488'], ombre: ['#546c9c', '#0c1434'], brume: '#9cb8d8', lum: 'rgba(255,232,170,.55)', trait: '#c8d4f0', nuage: ['#4c6ca8', '#ffeab0'], mont: ['#6c8cc0', '#060c22'], eau: ['#244074', '#08102c'], reflet: '#ffe79a', force: 1.9, sable: ['#6c7098', '#141834'], etoiles: .5, grain: '#cedeff' },
    aurore: { ciel: ['#040a20', '#0a1a3c', '#103054', '#1c5468', '#4c9490'], astre: { x: .8, dy: .4, r: .034, col: '#f4f8e8', halo: '#c8ffe8', a: .5, lune: true }, clair: ['#6cb4b0', '#24485c'], ombre: ['#2c5c74', '#060e20'], brume: '#70c4ac', lum: 'rgba(170,255,218,.5)', trait: '#a8e8d0', nuage: ['#2c6474', '#b4ffdc'], mont: ['#4c94a0', '#030a18'], eau: ['#14485c', '#040c20'], reflet: '#a8ffd8', force: 1.5, sable: ['#3c6870', '#08121f'], etoiles: .55, grain: '#c8ffe8', voiles: true } };
  const ciel5 = (c, P, hz) => { ciel(c, [...P.ciel.map((col, i) => [hz * [0, .36, .66, .86, 1][i], col]), [1, P.ciel[4]]]); };
  /* l'astre : soleil, ou une lune chaude qui brille et pose sa lumière sur le monde */
  const astreP = (c, P, hz, x = P.astre.x) => { const A = P.astre, X = W * x, Y = H * (hz - A.dy), r = S() * A.r;
    halo(c, X, Y, W * (A.lune ? .85 : .9), A.halo, A.lune ? .34 : .4); halo(c, X, Y, r * 6.5, A.halo, A.a);
    if (!A.lune) { c.fillStyle = A.col; c.beginPath(); c.arc(X, Y, r, 0, TAU); c.fill(); halo(c, X, Y, r * 2.2, '#ffffff', .25); return; }
    halo(c, X, Y, r * 2.4, A.col, .8); c.save(); c.filter = `blur(${.8 * u}px)`; c.fillStyle = A.col; c.beginPath(); c.arc(X, Y, r, 0, TAU); c.fill(); c.fillStyle = 'rgba(214,170,90,.16)'; for (const [dx, dy, k] of [[-.34, -.18, .36], [.22, .3, .28], [.34, -.34, .17]]) { c.beginPath(); c.arc(X + r * dx, Y + r * dy, r * k, 0, TAU); c.fill(); } c.restore(); };
  const cielP = (P, hz, x, o = {}) => c => { ciel5(c, P, hz); astreP(c, P, hz, x); traits(c, P.trait, o.traits || [[.24, hz - .3, .46, .34], [.4, hz - .285, .26, .24], [.82, hz - .2, .38, .28]]); };
  /* la lumière de l'astre qui se répand sur ce qui est devant */
  const lueurP = (P, hz, x = P.astre.x) => ({ vivant: t => { g.save(); g.translate(W * x, H * (hz + .1)); g.scale(1, .7); halo(g, 0, 0, W * .75, P.astre.halo, (P.astre.lune ? .2 : .12) + .02 * Math.sin(t * .8)); g.restore(); } });
  /* les aurores : des rideaux de lumière peints une fois, qui ondulent doucement */
  const voiles = hz => { let img = null; const peindre = () => { const [c, x] = toileN(W, H * hz); const r = de(131); for (let i = 0; i < 4; i++) r(); x.globalCompositeOperation = 'lighter';
      for (const [y0, amp, h, col, col2, a, x0, x1] of [[.6, .09, .46, '#48ff9c', '#3c78ff', .6, -.1, 1.1], [.4, .06, .3, '#5cf0c8', '#c064ff', .34, .1, 1.1]]) {
        const ph = r() * TAU, ph2 = r() * TAU, pas = 1.5 * u; for (let X = W * x0; X < W * x1; X += pas) { const q = X / W, Y = H * hz * (y0 + amp * Math.sin(q * 5 + ph) + amp * .35 * Math.sin(q * 11 + ph2));
          const rayon = .5 + .3 * Math.sin(q * 61 + ph) * Math.sin(q * 23 + ph2) + .2 * Math.sin(q * 140), bord = Math.sin(Math.PI * Math.min(1, Math.max(0, (q - x0) / (x1 - x0)))), hh = H * hz * h * (.45 + .55 * rayon), k = a * bord * (.35 + .65 * rayon);
          x.fillStyle = lin(x, 0, Y - hh, 0, Y + 5 * u, [[0, rgba(col2, 0)], [.35, rgba(col2, k * .32)], [.72, rgba(col, k * .38)], [.95, rgba(col, k)], [1, rgba(col, 0)]]); x.fillRect(X, Y - hh, pas, hh + 5 * u); } }
      const [d, y] = toileN(W, H * hz); y.filter = `blur(${2.2 * u}px)`; y.drawImage(c, 0, 0); y.filter = `blur(${14 * u}px)`; y.globalCompositeOperation = 'lighter'; y.globalAlpha = .5; y.drawImage(c, 0, 0); return d; };
    return { vivant: t => { if (!img || img.width !== W) img = peindre(); g.save(); g.globalCompositeOperation = 'screen';
      g.globalAlpha = .75 + .2 * Math.sin(t * .35); g.drawImage(img, Math.sin(t * .16) * 22 * u - 26 * u, Math.sin(t * .23) * 6 * u, W + 52 * u, H * hz);
      g.globalAlpha = .35 + .2 * Math.sin(t * .5 + 2); g.drawImage(img, -Math.sin(t * .12) * 40 * u - 45 * u, 8 * u, W + 90 * u, H * hz * .94); g.restore(); } }; };
  const ajoute = (P, hz, plans) => P.voiles ? [voiles(hz), ...plans] : plans;
  const grains = (P, y0, n = 240) => t => { const r = de(29); for (let i = 0; i < n; i++) { const d = r(), q = (r() + t * (.04 + .12 * d)) % 1.2 - .1; g.fillStyle = rgba(P.grain, (.1 + .3 * r()) * (.4 + .6 * d)); g.beginPath(); g.ellipse(W * q, H * (y0 + (1 - y0) * r()) + Math.sin(t * (1 + r()) + i) * 5 * u, (.7 + 2.8 * d * r()) * u, (.35 + .45 * d) * u, -.04, 0, TAU); g.fill(); } };
  /* couleurs d'une dune selon son éloignement (0 = au fond) */
  const tons = (P, t) => { const c = melange(P.clair[0], P.clair[1], t), o = melange(P.ombre[0], P.ombre[1], t); return { clair: [c, melange(c, o, .45)], ombre: [melange(o, P.ombre[1], .3 * t), melange(o, c, .3)], brume: melange(P.brume, o, t * .35) }; };
  const G_NUIT = [
    { S: [.22, .552], G: [-.6, .6], cg: [-.05, .59], D: [1.3, .605], cd: [.46, .568], A: [[.27, .565], [.2, .578], [.3, .605]], bas: .61 },
    { S: [.72, .59], G: [-.3, .68], cg: [.4, .655], D: [1.7, .66], cd: [.96, .605], A: [[.66, .615], [.8, .64], [.62, .7]], cote: -1, bas: .7 },
    { S: [.34, .47], G: [-.45, .77], cg: [.02, .7], D: [1.75, .74], cd: [.58, .61], A: [[.46, .545], [.18, .61], [.56, .78]], cote: -1, bas: .77 },
    { S: [.82, .66], G: [-.7, .88], cg: [.3, .8], D: [2, .84], cd: [1.12, .72], A: [[.66, .72], [.96, .78], [.46, .93]], bas: .91 },
    { S: [.2, .85], G: [-1, .97], cg: [-.1, .93], D: [2.2, .99], cd: [.6, .9], A: [[.34, .89], [.04, .93], [.44, 1.04]], cote: -1, bas: 1.1 }];
  const C_NUIT = [
    { clair: ['#8ca4c8', '#7c94bc'], ombre: ['#546c9c', '#647cac'], brume: '#b8c8d8' },
    { clair: ['#7c98c0', '#4c68a0'], ombre: ['#2c4478', '#48609c'], brume: '#9cb0cc' },
    { clair: ['#92acd0', '#3c5890'], ombre: ['#1c2c5c', '#3c5488'], brume: '#8ca0c4' },
    { clair: ['#5c78ac', '#2c4074'], ombre: ['#131f48', '#283c70'], brume: '#5c70a0' },
    { clair: ['#2c3c70', '#1a2450'], ombre: ['#0c1434', '#162048'] }];
  const G_DUNES = [
    { S: [.22, .552], G: [-.6, .6], cg: [-.05, .59], D: [1.3, .605], cd: [.46, .568], A: [[.27, .565], [.2, .578], [.3, .605]], bas: .608 },
    { S: [.78, .566], G: [-.1, .615], cg: [.55, .6], D: [1.8, .61], cd: [.98, .578], A: [[.74, .58], [.82, .592], [.74, .62]], bas: .624 },
    { S: [.7, .582], G: [-.7, .63], cg: [.3, .622], D: [1.8, .628], cd: [.98, .598], A: [[.64, .596], [.8, .606], [.66, .66]], bas: .66 },
    { S: [.26, .6], G: [-.9, .66], cg: [-.05, .652], D: [1.7, .672], cd: [.6, .624], A: [[.33, .618], [.14, .636], [.34, .71]], cote: -1, bas: .7 },
    { S: [.68, .452], G: [-.45, .76], cg: [.34, .69], D: [1.75, .74], cd: [.9, .6], A: [[.56, .53], [.86, .6], [.46, .78]], bas: .76 },
    { S: [.14, .575], G: [-1, .84], cg: [-.12, .74], D: [1.7, .88], cd: [.46, .75], A: [[.34, .65], [-.06, .73], [.48, .93]], cote: -1, bas: .9 },
    { S: [.8, .82], G: [-1.3, .96], cg: [.3, .93], D: [2.2, .97], cd: [1.16, .87], A: [[.62, .87], [.98, .91], [.4, 1.04]], bas: 1.1 }];
  const C_DUNES = [
    { clair: ['#e08890', '#ee8c88'], ombre: ['#bc7090', '#d07c88'], brume: '#ff9c80' },
    { clair: ['#e8888c', '#e88488'], ombre: ['#b4688c', '#cc7888'], brume: '#ff9c80' },
    { clair: ['#f49a84', '#e08478'], ombre: ['#a86488', '#c07884'], brume: '#f89880' },
    { clair: ['#f89c7c', '#dc7874'], ombre: ['#94587c', '#b06c7c'], brume: '#f48c7c' },
    { clair: ['#ffae78', '#e86c64'], ombre: ['#6c3470', '#b06478'], brume: '#f2807a' },
    { clair: ['#ff9c70', '#cc5868'], ombre: ['#663870', '#8c4c74'], brume: '#e8726e' },
    { clair: ['#d8646c', '#90386a'], ombre: ['#42245c', '#5c3070'] }];
  const CIEL_NUIT = c => { ciel(c, [[0, '#0a1430'], [.25, '#182a54'], [.44, '#34568a'], [.56, '#7c9cbc'], [.62, '#c4d4d8'], [1, '#c4d4d8']]); astre(c, W * .74, H * .34, S() * .05, '#cfe0ff', .4); traits(c, '#b8ccec', [[.22, .3, .45, .35], [.4, .315, .25, .25], [.8, .45, .35, .3]]); };
  const CIEL_DUNES = c => { ciel(c, [[0, '#453a70'], [.22, '#76568a'], [.4, '#bc6c88'], [.53, '#ec7078'], [.6, '#ffa47c'], [1, '#ffa47c']]); halo(c, W * .9, H * .52, W, '#ffcc88', .75); halo(c, W * .84, H * .485, W * .3, '#ffd8a0', .48); c.save(); c.filter = `blur(${1.6 * u}px)`; soleil(c, W * .84, H * .485, S() * .042, .72); c.restore(); halo(c, W * .84, H * .485, W * .11, '#fff2d0', .22); traits(c, '#ffb6a4', [[.26, .33, .5, .38], [.42, .345, .28, .26], [.74, .42, .36, .32], [.18, .47, .3, .28]]); };
  const couches = (G, C, P, flous) => G.map((geom, i) => [flous[i], c => { const k = i / (G.length - 1); duneV(c, { ...geom, ...(C ? C[i] : tons(P, k)) }); }]);
  const VIE_DUNES =
    t => { eclat(W * .36, H * .24, 15 * u * (1 + .12 * Math.sin(t * 1.3)), .95);
      /* le vent dans l'air : des voiles de sable larges et pâles qui traversent tout, et des grains fins emportés avec eux */
      for (let i = 0; i < 9; i++) { const r = de(211 + i), y = .68 + .3 * r(), v = .025 + .05 * r(), q = (r() + t * v) % 1.6 - .3, l = .35 + .4 * r(); g.save(); g.translate(W * q, H * y + Math.sin(t * .5 + i) * 6 * u); g.rotate(-.03); g.scale(1, .06 + .05 * r()); halo(g, 0, 0, W * l, '#ffd0a8', .14 + .12 * r()); g.restore(); }
      const r = de(29); for (let i = 0; i < 420; i++) { const d = r(), q = (r() + t * (.05 + .16 * d)) % 1.2 - .1, y = H * (.54 + .46 * r() ** .8) + Math.sin(t * (1 + r()) + i) * 5 * u; g.fillStyle = `rgba(255,224,188,${(.12 + .4 * r()) * (.4 + .6 * d)})`; g.beginPath(); g.ellipse(W * q, y, (.7 + 3.4 * d * r()) * u, (.35 + .5 * d) * u, -.04, 0, TAU); g.fill(); } };
  const VIE_NUIT =
    t => { const r = de(29); for (let i = 0; i < 240; i++) { const d = r(), q = (r() + t * (.04 + .12 * d)) % 1.2 - .1; g.fillStyle = `rgba(206,222,255,${(.1 + .3 * r()) * (.4 + .6 * d)})`; g.beginPath(); g.ellipse(W * q, H * (.56 + .44 * r()) + Math.sin(t * (1 + r()) + i) * 5 * u, (.7 + 2.8 * d * r()) * u, (.35 + .45 * d) * u, -.04, 0, TAU); g.fill(); } };
  const LES_DUNES = m => { const P = MOMENTS[m], natif = m === 'nuit';
    const p = couches(G_NUIT, natif && C_NUIT, P, [1.6, 1.1, .6, .5, .6]);
    return scene('Les dunes', '', 111, natif ? CIEL_NUIT : cielP(P, .6), natif ? p : ajoute(P, .6, p), natif ? .42 : P.etoiles, natif ? VIE_NUIT : grains(P, .56)); };
  const GRANDES_DUNES = m => { const P = MOMENTS[m], natif = m === 'couchant';
    const fl = [1.8, 1.8, 1.6, 1.1, .6, .4, .6].slice(-G_DUNES.length), p = couches(G_DUNES, natif && C_DUNES, P, fl);
    const haut2 = { ...P, astre: { ...P.astre, dy: Math.max(P.astre.dy, P.astre.lune ? P.astre.dy : .14) } };
    return scene('Les grandes dunes', '', 73, natif ? CIEL_DUNES : cielP(haut2, .6, m === 'jour' ? .78 : .82), natif ? p : ajoute(P, .6, p), natif ? .34 : P.etoiles, natif ? VIE_DUNES : grains(P, .54, 300)); };
  /* le bord de l'eau, décalé de dy pour l'écume */
  const rive = (c, dy) => { c.beginPath(); c.moveTo(W + 40, H * .668 + dy); c.bezierCurveTo(W * .7, H * .678 + dy, W * .96, H * .72 + dy, W * .58, H * .742 + dy); c.bezierCurveTo(W * .2, H * .764 + dy, W * .56, H * .8 + dy, -40, H * .86 + dy); c.lineTo(-40, H + 40); c.lineTo(W + 40, H + 40); c.closePath(); };
  const ecume = col => t => { const vague = Math.sin(t * .6), av = vague * 7 * u; g.save(); g.lineCap = 'round';
    for (const [dy, large, a, f] of [[6, 16, .16, 5], [1, 7, .34, 2.5], [-1, 2.2, .8, .7], [-15 - 5 * vague, 1.4, .22, 1]]) { rive(g, av + dy * u); g.filter = `blur(${f * u}px)`; g.strokeStyle = rgba(col, a * (.8 + .2 * Math.cos(t * .6))); g.lineWidth = large * u; g.stroke(); }
    g.restore(); };
  const PLAGE = m => { const P = MOMENTS[m], x = P.astre.x, hz = .617, nuit = P.astre.lune;
    const fond = c => { ciel5(c, P, hz); astreP(c, P, hz);
      if (m === 'couchant') traits(c, P.trait, [[.26, .34, .5, .5], [.44, .356, .28, .35], [.82, .43, .38, .45], [.16, .47, .34, .4]]);
      else { nuee(c, W * .1, H * .575, W * .8, H * .07, P.nuage[0], m === 'jour' ? .9 : .6, 11, [P.nuage[1], 8]); nuee(c, W * .96, H * .545, W * .75, H * .09, P.nuage[0], m === 'jour' ? .95 : .55, 15, [P.nuage[1], -8]); traits(c, P.trait, [[.24, .3, .46, .3], [.4, .316, .26, .2]]); } };
    const cap = c => plan(c, [[-.1, .545], [.12, .565], [.3, .59], [.54, .616]], 8, m === 'couchant' ? ['#6c4484', '#8c5c94'] : [melange(P.mont[0], P.mont[1], .45), melange(P.mont[0], P.mont[1], .2)], m === 'couchant' ? '#f4a0a0' : P.brume, 0, { pied: .619, roc: .02 });
    return scene('La plage', '', 113, fond, ajoute(P, hz, [[.8, cap],
      miroir(hz, { etire: 1.05, amp: 2.4, f1: 9, f2: 17, v: .8, force: .45, ride: P.reflet, teinte: P.eau, rides: false, efface: [x, hz - P.astre.dy, P.astre.r * 1.5, m === 'couchant' ? '#ffb896' : melange(P.ciel[3], P.ciel[4], .4)] }),
      { vivant: fils(hz, P.reflet, x, { large: 1.05, force: P.force, n: 300 }) },
      [.5, c => { rive(c, 0); c.fillStyle = degr(c, H * .66, H, P.sable[0], P.sable[1]); c.fill();
        c.save(); rive(c, 0); c.clip(); const r = de(53); for (let i = 0; i < 700; i++) { const y = H * (.66 + .34 * r()); c.fillStyle = r() < .5 ? rgba(P.grain, .16) : 'rgba(30,14,44,.14)'; c.fillRect(r() * W, y, 1.4 * u, 1.1 * u); }
        c.filter = `blur(${5 * u}px)`; rive(c, 0); c.strokeStyle = rgba(P.eau[1], .5); c.lineWidth = 16 * u; c.stroke(); c.restore();
        if (nuit) { c.save(); rive(c, 0); c.clip(); halo(c, W * x, H * .76, W * .7, P.astre.halo, .22); c.restore(); } }], lueurP(P, hz)]), P.etoiles, ecume(nuit ? P.astre.col : '#fff0e8')); };
  /* la pleine mer : le matin qu'il aime, composé pour le téléphone debout */
  const PLEINE_MER = m => { const B = MOMENTS[m], natif = m === 'matin', hz = .7, lune = B.astre.lune, x = m === 'jour' ? .83 : lune ? B.astre.x : .42;
    /* la lune reste au-dessus des sous-titres */
    const P = lune || m === 'jour' ? { ...B, astre: { ...B.astre, x, dy: hz - .31 } } : B;
    const col = natif ? ['#b889b4', '#a983ac', '#f4a0a4', '#ffdcc0', '#ffc9c0'] : [P.nuage[0], melange(P.nuage[0], P.eau[0], .25), melange(P.nuage[0], P.ciel[3], .4), P.nuage[1], P.nuage[1]];
    const fond = natif ? c => { ciel(c, [[0, '#2d4a86'], [.34, '#5c74ae'], [.56, '#d795a4'], [.7, '#ffd4a2'], [1, '#ffd4a2']]); halo(c, W * x, H * .7, W * .9, '#ffe0a8', .7); } : c => { ciel5(c, P, hz); if (m !== 'jour') traits(c, P.trait, [[.24, .34, .46, .3], [.4, .356, .26, .2]]); };
    const sol = c => natif ? soleil(c, W * x, H * .625, S() * .075) : astreP(c, P, hz, x);
    return scene('La pleine mer', '', 9, fond, ajoute(P, hz, [
      [.6, sol],
      [.8, c => nuee(c, W * .04, H * .575, W * .8, H * .085, col[0], .95, 41, [col[3], -9]), .003, 14],
      [.8, c => nuee(c, W * 1.02, H * .645, W * .5, H * .055, col[1], .93, 9, [col[3], -9]), .005, 8],
      [.8, c => voile(c, W * .34, H * .48, W * .55, col[4], .35), .003, 16],
      miroir(hz, { etire: 1.05, amp: 2.6, f1: 7, f2: 13, v: 1, force: .5, ride: natif ? '#ffd9c0' : P.reflet, teinte: natif ? ['#5a4a84', '#1c2250'] : P.eau, rides: false }),
      [.8, c => nuee(c, W * .84, H * .6, W * .95, H * .14, col[2], .98, 5, [col[3], -9]), .004, 10]]), natif ? .3 : P.etoiles,
      t => { const h = natif ? '#ffdca0' : P.astre.halo, ref = natif ? '#ffe6c8' : P.reflet; g.save(); g.translate(W * x, H * .7); g.scale(1, .42); halo(g, 0, 0, W * .5, h, .55 + .05 * Math.sin(t * .9)); g.restore();
        fils(.7, ref, x, { force: natif ? 1.3 : P.force * .9, n: 230 })(t);
        for (let i = 0; i < 4; i++) { const r = de(421 + i), q = (r() + t * (.008 + .008 * r())) % 1.6 - .3; g.save(); g.translate(W * q, H * (.69 + .03 * r())); g.scale(1, .06); halo(g, 0, 0, W * .5, natif ? '#ffd8c4' : P.brume, .3); g.restore(); } }); };
  /* les montagnes : de longues pentes qui se croisent au loin */
  const PENTES = [[[[-.1, .6], [.08, .575], [.2, .592], [.34, .584], [.52, .622], [.72, .59], [.82, .598], [.94, .57], [1.1, .585]], 4, ['#e6afaa', '#f8d4bc'], .64],
    [[[-.1, .584], [.1, .606], [.3, .638], [.5, .656], [.7, .648], [1.1, .66]], 12, ['#cc919f', '#f0c4b8'], .675],
    [[[-.1, .675], [.3, .672], [.52, .66], [.7, .63], [.86, .606], [1.1, .598]], 27, ['#ac7c98', '#e4b4b4'], .7],
    [[[-.1, .624], [.12, .646], [.28, .682], [.46, .704], [.66, .73], [1.1, .74]], 33, ['#8a6890', '#cca0ae'], .748],
    [[[-.1, .762], [.34, .75], [.54, .718], [.72, .682], [.88, .668], [1.1, .648]], 41, ['#685684', '#b08ca4'], .79],
    [[[-.1, .712], [.1, .724], [.3, .772], [.52, .806], [.8, .82], [1.1, .83]], 47, ['#4a4472', '#907898'], .85],
    [[[-.1, .87], [.36, .852], [.6, .82], [.8, .776], [1.1, .744]], 53, ['#2f305a', '#66587e'], .92],
    [[[-.1, .822], [.2, .856], [.46, .916], [.74, .94], [1.1, .925]], 59, ['#171a38', '#262648'], 1]];
  const MONTS = m => { const P = MOMENTS[m], natif = m === 'matin', x = natif ? .56 : P.astre.x, hz = .6;
    const p = PENTES.map(([pts, graine, cl, pied], i) => [.6, c => { const l = rocher(pts, .022, graine), top = H * Math.min(...pts.map(q => q[1])); tracer(c, l, H)();
      const k = i / (PENTES.length - 1), t = melange(P.mont[0], P.mont[1], k ** .85); const [a, b] = natif ? cl : [t, melange(t, P.brume, .45 * (1 - k * .8))]; c.fillStyle = degr(c, top, H * pied, a, b); c.fill();
      if (!natif && P.astre.lune) { c.save(); c.clip(); c.filter = `blur(${2 * u}px)`; c.beginPath(); suivre(c, l); c.strokeStyle = P.lum; c.lineWidth = 2.6 * u; c.stroke(); c.restore(); } }]);
    const fond = natif ? c => { ciel(c, [[0, '#2a3a66'], [.2, '#51699a'], [.38, '#a79cbc'], [.5, '#eeb9ac'], [.6, '#fbdcb6'], [1, '#fbdcb6']]); astre(c, W * x, H * .555, S() * .07, '#ffe2b8', .65); traits(c, '#f3cfca', [[.22, .29, .46, .35], [.38, .305, .26, .22], [.8, .39, .38, .3]]); } : cielP(P, hz);
    return scene('Les montagnes', '', 61, fond, ajoute(P, hz, [...p, lueurP(P, hz, x)]), natif ? .26 : P.etoiles, brumes(.62, .16, natif ? '#fbdcc8' : P.brume, .2, 8)); };
  /* au-dessus des nuages : on est dans le ciel, des bancs qui glissent à des vitesses différentes */
  const NUAGES = m => { const P = MOMENTS[m], hz = .62, x = m === 'jour' ? .66 : P.astre.x;
    /* un nuage : le corps dans l'ombre, puis le même nuage en plus petit et clair posé vers la lumière, comme la face éclairée des dunes */
    const gros = (c, cx, cy, l, h, col, lum, graine, sens) => { nuee(c, cx, cy, l, h, lum, .98, graine); nuee(c, cx - sens * 5 * u, cy + 8 * u, l * .98, h * .94, col, .99, graine); };
    const clairN = k => melange(melange(P.nuage[1], P.astre.halo, .3), P.nuage[0], k * .25);
    const ombreN = k => melange(melange(P.ciel[3], P.nuage[0], .55), P.ombre[1], .12 + .5 * k);
    const sens = x < .5 ? 1 : -1;
    const banc2 = (y, l, h, k, graine, liste) => c => { liste.forEach(([px, py, e], i) => gros(c, W * px, H * (y + py), W * l * e, H * h * e, ombreN(k), clairN(k), graine + i * 7, sens));
      const col = ombreN(k); c.fillStyle = degr(c, H * (y - .025), H * (y + .07), rgba(col, 0), rgba(col, .95)); c.fillRect(-40, H * (y - .025), W + 80, H); };
    const tour = (px, y, k, graine, dx0) => c => { for (const [dx, dy, l, h, g2] of [[0, -.085, .4, .11, 0], [-.13, -.04, .48, .095, 5], [.15, -.025, .46, .08, 9], [.02, .012, .85, .09, 13]]) gros(c, W * (px + dx * dx0), H * (y + dy), W * l, H * h, ombreN(k), clairN(k), graine + g2, sens); };
    const p = [[1.4, tour(.02, .655, .2, 31, -1), .002, 10], [1.4, tour(1.02, .7, .45, 57, 1), .0025, 12], [1.6, banc2(.645, .42, .035, 0, 3, [[.1, 0, 1], [.42, .004, .7], [.72, -.003, .9], [1, .002, .7]]), .002, 8],
      [1.1, banc2(.69, .62, .075, .25, 21, [[.02, .012, .8], [.36, .006, .6], [.82, 0, 1.15]]), .003, 14],
      [.8, banc2(.765, .8, .11, .5, 44, [[.2, 0, 1.1], [.66, .022, .7], [1.02, .01, .75]]), .004, 18],
      [.7, banc2(.86, 1, .13, .75, 67, [[.86, -.01, 1.05], [.34, .03, .7], [-.04, .012, .8]]), .005, 22],
      [.6, banc2(.985, 1.2, .14, 1, 90, [[.08, 0, 1], [.7, .02, .9]]), .006, 26]];
    const fond = c => { ciel5(c, P, hz + .04); astreP(c, P, hz, x); traits(c, P.trait, [[.24, hz - .34, .46, .3], [.4, hz - .325, .26, .2], [.8, hz - .22, .36, .26]]); };
    return scene('Au-dessus des nuages', '', 137, fond, ajoute(P, hz, [...p, lueurP(P, hz, x)]), P.etoiles, grains(P, .5, 90)); };
