  /* tour 4 : des lieux qui émerveillent. Les crêtes traversent l'écran, rien ne se rejoint au milieu, pas de sapins */
  /* un versant : une longue pente qui descend d'un bord vers le ruisseau, un liseré de lumière sur la crête */
  const versant = (c, a, b, d, cl) => { const p = ([x, y]) => [W * x, H * y], haut = () => { c.moveTo(...p(a)); c.bezierCurveTo(...p(b[0]), ...p(b[1]), ...p(b[2])); }; c.beginPath(); haut(); c.quadraticCurveTo(...p(d[0]), ...p(d[1])); c.closePath(); c.fillStyle = degr(c, H * a[1], H * d[1][1], cl[0], cl[1]); c.fill(); c.strokeStyle = 'rgba(214,206,232,.42)'; c.lineWidth = 2 * u; c.beginPath(); haut(); c.stroke(); };
  /* les deux ou trois traits très fins d'une eau calme */
  /* le reflet en petits traits (son image du 31 déc., envoyée deux fois) : très fins, courts, inégaux, à peine plus clairs que l'eau,
     serrés sous l'astre et de plus en plus rares vers les bords. Jamais de contour ni de rang régulier */
  const fils = (hz, col, sx, { n = 190, large = 1, bas = .85 } = {}) => t => { const r = de(89); for (let i = 0; i < 4; i++) r(); g.fillStyle = col;
    for (let i = 0; i < n; i++) { const d = r() ** 1.25, a = (r() + r() + r() - 1.5) / 1.5, loin = i % 9 === 0, ph = r() * TAU, v = .35 + .8 * r();
      const x = (loin ? r() : sx + a * (.1 + .26 * d) * large) * W + Math.sin(t * v * .6 + ph) * (2 + 7 * d) * u, y = H * (hz + .006 + d * (1 - hz) * bas * .8) + (r() - .5) * 4 * u;
      g.globalAlpha = Math.max(0, (.34 + .34 * Math.sin(t * v + ph)) * (1 - d * .45) * (loin ? .55 : 1 - Math.abs(a) * .55));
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
  /* la porte : une silhouette plate et haute, comme ses images, sans épaisseur */
  const ARC = (c, d = 0) => { const x0 = W * .17 - d, x1 = W * .83 + d, m = W * .5, sp = H * .4, top = H * .13 - d * 1.6, bas = H * .84; c.moveTo(x0, bas); c.lineTo(x0, sp); c.bezierCurveTo(x0, H * .27, W * .34 - d * .5, H * .17 - d, m, top); c.bezierCurveTo(W * .66 + d * .5, H * .17 - d, x1, H * .27, x1, sp); c.lineTo(x1, bas); c.closePath(); };
  const cadre = (c, { mur, bord, sol, lueur }) => { const bas = H * .84;
    c.beginPath(); c.rect(-9, -9, W + 18, H + 18); ARC(c, 9 * u); c.fillStyle = mur; c.fill('evenodd');
    c.beginPath(); ARC(c, 9 * u); ARC(c, 0); c.fillStyle = bord; c.fill('evenodd');
    c.fillStyle = degr(c, bas, bas + H * .055, sol[0], sol[1]); c.fillRect(W * .17 - 9 * u, bas, W * .66 + 18 * u, H * .055);
    c.save(); c.filter = `blur(${12 * u}px)`; c.fillStyle = degr(c, H * .9, H, rgba(lueur, .2), rgba(lueur, 0)); c.beginPath(); c.moveTo(W * .2, H * .897); c.lineTo(W * .8, H * .897); c.lineTo(W * .9, H + 30); c.lineTo(W * .1, H + 30); c.fill(); c.restore(); };
  /* la brume qui glisse entre les plans */
  const brumes = (y0, ecart, col, a, n = 6) => t => { for (let i = 0; i < n; i++) { const r = de(311 + i), y = y0 + ecart * r(), q = (r() + t * (.006 + .012 * r())) % 1.6 - .3; g.save(); g.translate(W * q, H * y); g.scale(1, .09 + .05 * r()); halo(g, 0, 0, W * (.35 + .3 * r()), col, a * (.6 + .4 * r())); g.restore(); } };

  const MONTS = scene('Les montagnes à l’aube', 'Nouveau style', 61,
    c => { ciel(c, [[0, '#1d3566'], [.2, '#4a6ca6'], [.36, '#a9a6cc'], [.48, '#f4c4bc'], [.6, '#ffe2c6'], [1, '#ffe2c6']]); astre(c, W * .7, H * .395, W * .06, '#ffe0b8', .75);
      traits(c, '#f6d4d8', [[.24, .2, .5, .5], [.42, .215, .3, .35], [.8, .29, .4, .45], [.14, .33, .32, .4]]); },
    [[1.3, c => plan(c, [[-.1, .5], [.14, .455], [.32, .5], [.52, .48], [.72, .515], [.9, .45], [1.1, .49]], 4, ['#d9b4cc', '#e8c0c8'], '#ffe0c8', 0, { pied: .57 })],
     [.6, c => plan(c, [[-.15, .6], [.16, .52], [.42, .375], [.58, .46], [.7, .47], [.86, .545], [1.15, .58]], 12, ['#a89ac4', '#b8a6c6'], '#f6d0c8', ['#7872a8', '#9c8eb8'], { pied: .65 })],
     [.5, c => plan(c, [[-.1, .56], [.2, .6], [.48, .68], [.66, .645], [.86, .575], [1.1, .61]], 27, ['#8486b4', '#9896bc'], '#e8c4cc', ['#64689c', '#8486ae'], { pied: .72 })],
     [.5, c => plan(c, [[-.1, .69], [.18, .665], [.42, .74], [.64, .765], [.86, .73], [1.1, .745]], 33, ['#5c6a9c', '#7480a8'], '#c4b0c4', 0, { pied: .8 })],
     [.5, c => plan(c, [[-.1, .77], [.22, .81], [.48, .835], [.72, .785], [.88, .76], [1.1, .78]], 41, ['#3a4c7c', '#4a5c88'], '#8c90b4', 0, { pied: .89, bm: .65 })],
     [.4, c => plan(c, [[-.1, .88], [.2, .865], [.44, .915], [.68, .93], [1.1, .875]], 47, ['#1c2a50', '#101a36'], '#1c2a50', 0, { pied: 1, bm: 0 })]], .14,
    brumes(.62, .22, '#ffdcd0', .24, 8));

  const loin = c => plan(c, [[-.1, .575], [.12, .5], [.3, .59], [.66, .56], [.83, .49], [1.1, .58]], 8, ['#c880ac', '#e094a8'], '#ffb8a4', ['#a266a2', '#c07ca4'], { pied: .668 });
  const grandMont = c => plan(c, [[-.25, .69], [.07, .575], [.38, .34], [.68, .555], [1.1, .69]], 19, ['#94508e', '#a8609c'], '#e890a0', ['#522878', '#74428a'], { pied: .668 });
  const bords = c => collines(c, [[-.1, .618], [.14, .646], [.4, .656], [.66, .634], [.82, .645], [1.1, .61]], ['#4e2c74', '#3c2060'], '#d87c98', .668);
  const LAC = scene('Le lac au couchant', 'Même style', 67,
    c => { ciel(c, [[0, '#3a2470'], [.24, '#86368a'], [.42, '#e05c98'], [.56, '#fc9a92'], [.66, '#ffd0a4'], [1, '#ffd0a4']]); halo(c, W * .84, H * .6, W * .9, '#ffd8a0', .8); soleil(c, W * .82, H * .555, W * .042, .5);
      nuee(c, W * .98, H * .38, W * .8, H * .09, '#b05490', .6, 7, ['#ffb4b0', -8]); voile(c, W * .34, H * .24, W * .55, '#ff9cc0', .35); voile(c, W * .66, H * .47, W * .5, '#ffc0b0', .4); },
    [[1.6, c => loin(c)],
     [.5, c => grandMont(c)],
     [.4, c => bords(c)],
     miroir(.668, { etire: 1.05, amp: 1.6, f1: 8, f2: 15, v: .8, force: .4, ride: '#ffd0c4', teinte: ['#6a3888', '#241650'], rides: false }),
     [1.2, c => voile(c, W * .28, H * .672, W * .8, '#ffc8c0', .5)],
     { vivant: fils(.668, '#ffdcae', .82) },
     [.5, c => { c.beginPath(); c.moveTo(-9, H * .79); c.bezierCurveTo(W * .35, H * .8, W * .1, H * .845, W * .5, H * .875); c.bezierCurveTo(W * .9, H * .9, W * .6, H * .935, W + 9, H * .95); c.lineTo(W + 9, H + 9); c.lineTo(-9, H + 9); c.closePath(); c.fillStyle = degr(c, H * .79, H, '#3c2060', '#140c30'); c.fill(); }]], .16,);

  /* le bord de l'eau, décalé de dy pour l'écume */
  const rive = (c, dy) => { c.beginPath(); c.moveTo(W + 40, H * .668 + dy); c.bezierCurveTo(W * .7, H * .678 + dy, W * .96, H * .72 + dy, W * .58, H * .742 + dy); c.bezierCurveTo(W * .2, H * .764 + dy, W * .56, H * .8 + dy, -40, H * .86 + dy); c.lineTo(-40, H + 40); c.lineTo(W + 40, H + 40); c.closePath(); };
  const MER = scene('La mer sous la lune', 'Lune petite', 71,
    c => { ciel(c, [[0, '#0c1c4a'], [.26, '#1f477e'], [.44, '#4c84bc'], [.57, '#a8d4e8'], [.62, '#fbe4cc'], [1, '#fbe4cc']]); lune(c, W * .42, H * .5, W * .055);
      nuee(c, W * .16, H * .47, W * .8, H * .09, '#8cb8dc', .55, 11, ['#e0f0ff', 8]); nuee(c, W * .9, H * .545, W * .75, H * .065, '#c8e4f0', .65, 15); voile(c, W * .36, H * .33, W * .45, '#7ca4d4', .3); },
    [[.6, c => {
        /* un cap d'un seul côté : il descend dans la mer */
        c.beginPath(); c.moveTo(-9, H * .545); c.bezierCurveTo(W * .12, H * .548, W * .16, H * .588, W * .27, H * .59); c.bezierCurveTo(W * .37, H * .592, W * .4, H * .612, W * .52, H * .617); c.lineTo(-9, H * .619); c.closePath(); c.fillStyle = degr(c, H * .545, H * .619, '#2c5890', '#5284b4'); c.fill(); }],
     miroir(.617, { etire: 1.05, amp: 2.4, f1: 9, f2: 17, v: .8, force: .45, ride: '#dce8ff', teinte: ['#2c4474', '#0e1a40'], rides: false }),
     { vivant: fils(.617, '#f0f4ff', .42) },
     [.5, c => { rive(c, 0); c.fillStyle = degr(c, H * .66, H, '#8c84a0', '#2c2848'); c.fill();
        c.save(); rive(c, 0); c.clip(); const r = de(53); for (let i = 0; i < 900; i++) { const y = H * (.66 + .34 * r()); c.fillStyle = r() < .5 ? 'rgba(255,230,214,.16)' : 'rgba(20,16,44,.18)'; c.fillRect(r() * W, y, 1.4 * u, 1.1 * u); }
        c.filter = `blur(${5 * u}px)`; rive(c, 0); c.strokeStyle = 'rgba(40,40,80,.55)'; c.lineWidth = 16 * u; c.stroke(); c.restore(); }]], .4,
    t => { /* l'écume : un seul ruban doux qui monte et se retire, puis la trace mouillée qu'il laisse */
      const vague = Math.sin(t * .6), av = vague * 7 * u; g.save(); g.lineCap = 'round';
      for (const [dy, large, a, f] of [[6, 16, .16, 5], [1, 7, .34, 2.5], [-1, 2.2, .8, .7], [-15 - 5 * vague, 1.4, .22, 1]]) { rive(g, av + dy * u); g.filter = `blur(${f * u}px)`; g.strokeStyle = `rgba(255,244,238,${a * (.8 + .2 * Math.cos(t * .6))})`; g.lineWidth = large * u; g.stroke(); }
      g.restore(); });

  const DUNES = scene('Les grandes dunes', 'Inchangé, vous l’aimiez', 73,
    c => { ciel(c, [[0, '#453a70'], [.22, '#76568a'], [.4, '#bc6c88'], [.53, '#ec7078'], [.6, '#ffa47c'], [1, '#ffa47c']]); halo(c, W * .9, H * .52, W, '#ffcc88', .75); halo(c, W * .84, H * .485, W * .3, '#ffd8a0', .8); c.save(); c.filter = `blur(${1.6 * u}px)`; soleil(c, W * .84, H * .485, W * .042, .72); c.restore(); halo(c, W * .84, H * .485, W * .11, '#fff2d0', .45); nuee(c, W * .1, H * .42, W * .7, H * .055, '#90608c', .5, 23); voile(c, W * .66, H * .36, W * .6, '#f09a9c', .3); },
    [[1.8, c => { duneV(c, { S: [.22, .552], G: [-.6, .6], cg: [-.05, .59], D: [1.3, .605], cd: [.46, .568], A: [[.27, .565], [.2, .578], [.3, .605]], clair: ['#e08890', '#ee8c88'], ombre: ['#bc7090', '#d07c88'], brume: '#ff9c80', bas: .608 });
        duneV(c, { S: [.78, .566], G: [-.1, .615], cg: [.55, .6], D: [1.8, .61], cd: [.98, .578], A: [[.74, .58], [.82, .592], [.74, .62]], clair: ['#e8888c', '#e88488'], ombre: ['#b4688c', '#cc7888'], brume: '#ff9c80', bas: .624 }); }],
     /* des étendues qui reculent : chaque dune naît loin hors de l'écran et s'étale, aucune ne tombe d'un coup */
     [1.6, c => duneV(c, { S: [.7, .582], G: [-.7, .63], cg: [.3, .622], D: [1.8, .628], cd: [.98, .598], A: [[.64, .596], [.8, .606], [.66, .66]], clair: ['#f49a84', '#e08478'], ombre: ['#a86488', '#c07884'], brume: '#f89880', bas: .66 })],
     [1.1, c => duneV(c, { S: [.26, .6], G: [-.9, .66], cg: [-.05, .652], D: [1.7, .672], cd: [.6, .624], A: [[.33, .618], [.14, .636], [.34, .71]], cote: -1, clair: ['#f89c7c', '#dc7874'], ombre: ['#94587c', '#b06c7c'], brume: '#f48c7c', bas: .7 })],
     [.6, c => duneV(c, { S: [.68, .452], G: [-.45, .76], cg: [.34, .69], D: [1.75, .74], cd: [.9, .6], A: [[.56, .53], [.86, .6], [.46, .78]], clair: ['#ffae78', '#e86c64'], ombre: ['#6c3470', '#b06478'], brume: '#f2807a', bas: .76 })],
     [.4, c => duneV(c, { S: [.14, .575], G: [-1, .84], cg: [-.12, .74], D: [1.7, .88], cd: [.46, .75], A: [[.34, .65], [-.06, .73], [.48, .93]], cote: -1, clair: ['#ff9c70', '#cc5868'], ombre: ['#663870', '#8c4c74'], brume: '#e8726e', bas: .9 })],
     [.6, c => duneV(c, { S: [.8, .82], G: [-1.3, .96], cg: [.3, .93], D: [2.2, .97], cd: [1.16, .87], A: [[.62, .87], [.98, .91], [.4, 1.04]], clair: ['#d8646c', '#90386a'], ombre: ['#42245c', '#5c3070'], bas: 1.1 })]], .34,
    t => { eclat(W * .36, H * .24, 15 * u * (1 + .12 * Math.sin(t * 1.3)), .95);
      /* le vent dans l'air : des voiles de sable larges et pâles qui traversent tout, et des grains fins emportés avec eux */
      for (let i = 0; i < 9; i++) { const r = de(211 + i), y = .68 + .3 * r(), v = .025 + .05 * r(), q = (r() + t * v) % 1.6 - .3, l = .35 + .4 * r(); g.save(); g.translate(W * q, H * y + Math.sin(t * .5 + i) * 6 * u); g.rotate(-.03); g.scale(1, .06 + .05 * r()); halo(g, 0, 0, W * l, '#ffd0a8', .14 + .12 * r()); g.restore(); }
      const r = de(29); for (let i = 0; i < 420; i++) { const d = r(), q = (r() + t * (.05 + .16 * d)) % 1.2 - .1, y = H * (.54 + .46 * r() ** .8) + Math.sin(t * (1 + r()) + i) * 5 * u; g.fillStyle = `rgba(255,224,188,${(.12 + .4 * r()) * (.4 + .6 * d)})`; g.beginPath(); g.ellipse(W * q, y, (.7 + 3.4 * d * r()) * u, (.35 + .5 * d) * u, -.04, 0, TAU); g.fill(); } });

  /* venu de la page des nuages : le matin qu'il aime, avec le vrai reflet */
  const MATIN = scene('Le matin sur la mer', 'Inchangé, vous l’aimiez', 9,
    c => { ciel(c, [[0, '#2d4a86'], [.34, '#5c74ae'], [.56, '#d795a4'], [.7, '#ffd4a2'], [1, '#ffd4a2']]); halo(c, W * .2, H * .7, W * .9, '#ffe0a8', .7); },
    [[.6, c => soleil(c, W * .22, H * .625, W * .075)],
     [.8, c => nuee(c, W * .04, H * .575, W * .8, H * .085, '#b889b4', .95, 41, ['#ffdcc0', -9]), .003, 14],
     [.8, c => nuee(c, W * 1.02, H * .645, W * .5, H * .055, '#a983ac', .93, 9, ['#ffdcc0', -9]), .005, 8],
     [.8, c => voile(c, W * .34, H * .48, W * .55, '#ffc9c0', .35), .003, 16],
     miroir(.7, { etire: 1.05, amp: 2.6, f1: 7, f2: 13, v: 1, force: .5, ride: '#ffd9c0', teinte: ['#5a4a84', '#1c2250'], rides: false }),
     [.8, c => nuee(c, W * .84, H * .6, W * .95, H * .14, '#f4a0a4', .98, 5, ['#ffdcc0', -9]), .004, 10]], .3,
    t => { g.save(); g.translate(W * .22, H * .7); g.scale(1, .42); halo(g, 0, 0, W * .5, '#ffdca0', .55 + .05 * Math.sin(t * .9)); g.restore(); fils(.7, '#ffe6c8', .22)(t); g.save(); g.globalCompositeOperation = 'screen'; for (let i = 0; i < 9; i++) { const r = de(401 + i), q = (i / 9 + t * .018) % 1, d = q * q, y = H * (.704 + .3 * d); g.fillStyle = `rgba(255,208,190,${.2 * Math.sin(Math.PI * q)})`; lame(g, W * (r() * 1.2 - .1) + Math.sin(t * .4 + i) * 12 * u * q, y, W * (.04 + .3 * d) * (.6 + r()), (.4 + 1.6 * d) * u); } g.restore();
      for (let i = 0; i < 4; i++) { const r = de(421 + i), q = (r() + t * (.008 + .008 * r())) % 1.6 - .3; g.save(); g.translate(W * q, H * (.69 + .03 * r())); g.scale(1, .06); halo(g, 0, 0, W * .5, '#ffd8c4', .34); g.restore(); } });

  const FENETRE = scene('La porte sur les montagnes', 'Porte plate, comme vos images', 91,
    c => { ciel(c, [[0, '#8c2a34'], [.2, '#c4463c'], [.34, '#ee6c44'], [.48, '#ffab62'], [.6, '#ffd29a'], [1, '#ffd29a']]); halo(c, W * .5, H * .4, W * .7, '#ffd9a0', .75); soleil(c, W * .5, H * .39, W * .065, .7);
      voile(c, W * .3, H * .27, W * .5, '#ff9a6a', .5); voile(c, W * .74, H * .32, W * .45, '#ffc080', .55); },
    [[1.2, c => plan(c, [[0, .5], [.22, .425], [.44, .52], [.7, .455], [1, .5]], 3, ['#f0805a', '#f6986a'], '#ffc490', ['#d86850', '#f08862'], { rude: .09 })],
     [.7, c => plan(c, [[0, .45], [.2, .49], [.42, .565], [.62, .545], [.82, .4], [1, .48]], 11, ['#c4504c', '#d4665a'], '#ffac7c', ['#a23c48', '#c05456'], { rude: .09 })],
     [.5, c => plan(c, [[0, .47], [.13, .45], [.24, .52], [.34, .545], [.45, .598], [.6, .6], [.72, .545], [.86, .53], [1, .49]], 23, ['#7c2c44', '#9a3e4e'], '#e8806a', ['#5e1e3a', '#7c2e46'])],
     [.4, c => plan(c, [[0, .545], [.15, .56], [.28, .585], [.4, .6], [.62, .602], [.75, .585], [.9, .565], [1, .57]], 31, ['#48182e', '#5c2036'], '#a04454')],
     miroir(.602, { etire: 1.3, amp: 4, f1: 8, f2: 15, v: .8, force: .4, ride: '#ffc8a8', teinte: ['#6a2440', '#2c0e22'], rides: false, efface: [.5, .39, .09, '#f8945e'] }),
     [0, c => cadre(c, { mur: '#1d0f16', bord: '#3c1a28', sol: ['#8c3440', '#4a1c2a'], lueur: '#ff9c78' })]], 0,
    t => { g.save(); g.beginPath(); ARC(g, 0); g.clip();
      /* la colonne du soleil : large, aux bords découpés en lamelles, qui s'élargit vers nous et ondule */
      const hz = H * .602, fin = H * .84, r = de(67);
      g.save(); g.translate(W * .5, hz); g.scale(.5, 1); halo(g, 0, 0, (fin - hz), '#ffc49a', .5); g.restore();
      fils(.602, '#fff0cc', .5, { n: 240, large: .65, bas: 1.15 })(t);
      g.restore(); });

  /* sa première image : ciel bleu-vert qui tombe dans l'orange, collines de plus en plus sombres, eau calme, le soleil retourné */
  const coteau = (c, pts, graine, cl, bas) => { const l = crete(pts, .09, graine), f = tracer(c, l, H * .745); f(); c.fillStyle = degr(c, Math.min(...l.map(q => q[1])), H * .745, cl[0], cl[1]); c.fill(); if (bas) { f(); c.fillStyle = degr(c, H * .69, H * .745, rgba(bas, 0), rgba(bas, .7)); c.fill(); } };
  const COUCHANT = scene('Le soleil se couche', 'Soleil plus petit', 97,
    c => { ciel(c, [[0, '#06303f'], [.24, '#0e5260'], [.38, '#7a5650'], [.52, '#e8643c'], [.66, '#ffa23a'], [.745, '#ffb23c'], [1, '#ffb23c']]); halo(c, W * .5, H * .655, W * .85, '#ffc04a', .85); soleil(c, W * .5, H * .665, W * .065, .65);
      for (const [x, y, l, a] of [[.2, .41, .5, .8], [.34, .428, .36, .6], [.78, .5, .4, .7], [.12, .53, .28, .55]]) { c.fillStyle = `rgba(255,178,84,${a})`; lame(c, W * x, H * y, W * l / 2, 1.3 * u); } },
    [[1.3, c => coteau(c, [[0, .625], [.16, .655], [.3, .648], [.46, .694], [.6, .7], [.76, .664], [.9, .676], [1, .64]], 5, ['#c4484c', '#e8663e'], '#ff9a3c')],
     [.8, c => coteau(c, [[0, .668], [.12, .66], [.26, .692], [.42, .712], [.62, .714], [.74, .7], [.86, .688], [1, .668]], 17, ['#7c2c50', '#b44448'], '#f0783c')],
     [.5, c => coteau(c, [[0, .692], [.14, .71], [.3, .712], [.44, .73], [.64, .737], [.82, .722], [1, .73]], 29, ['#1c1c40', '#34223e'])],
     miroir(.743, { etire: 1.35, amp: 2.2, f1: 8, f2: 15, v: .8, force: .4, ride: '#ffd0a0', teinte: ['#e8603c', '#a8323c'], rides: false })], .2,
    fils(.743, '#ffe49a', .5, { large: 1.15 }));

  /* la même fenêtre, la nuit, sur les dunes */
  const FENDUNES = scene('La porte sur les dunes', 'Porte plate, sable éclairé', 101,
    c => { ciel(c, [[0, '#0c2430'], [.2, '#123a48'], [.42, '#22606c'], [.56, '#5a9c9c'], [.62, '#b4d8c8'], [1, '#b4d8c8']]); lune(c, W * .6, H * .27, W * .05); const r = de(71); c.fillStyle = 'rgba(240,252,248,.85)'; for (let i = 0; i < 60; i++) { c.beginPath(); c.arc(W * (.15 + .7 * r()), H * (.16 + .3 * r()), (.5 + 1.1 * r()) * u, 0, TAU); c.fill(); } },
    [[1.4, c => duneV(c, { S: [.34, .558], G: [-.5, .62], cg: [.06, .61], D: [1.4, .63], cd: [.6, .58], A: [[.4, .575], [.32, .59], [.44, .63]], clair: ['#7cb8b4', '#4c9098'], ombre: ['#356c7c', '#4c8890'], brume: '#a8d0c4', bas: .632 })],
     [.8, c => duneV(c, { S: [.72, .575], G: [-.3, .68], cg: [.4, .65], D: [1.7, .66], cd: [.96, .59], A: [[.66, .6], [.8, .63], [.62, .69]], cote: -1, clair: ['#64a8ac', '#38808c'], ombre: ['#1e5064', '#346c7c'], brume: '#88bcb4', bas: .695 })],
     [.5, c => duneV(c, { S: [.3, .655], G: [-.8, .76], cg: [0, .72], D: [1.8, .78], cd: [.62, .68], A: [[.4, .69], [.18, .72], [.44, .82]], clair: ['#4c949c', '#1e5868'], ombre: ['#0e2e40', '#1c4a5a'], bas: .84 })],
     [0, c => cadre(c, { mur: '#0a1418', bord: '#163038', sol: ['#24565e', '#10282e'], lueur: '#8cd0c8' })]], 0,
    t => { g.save(); g.beginPath(); ARC(g, 0); g.clip(); eclat(W * .3, H * .3, 9 * u * (1 + .15 * Math.sin(t * 1.3)), .9);
      for (let i = 0; i < 5; i++) { const r = de(611 + i), q = (r() + t * (.015 + .02 * r())) % 1.4 - .2; g.save(); g.translate(W * q, H * (.62 + .16 * r())); g.scale(1, .07); halo(g, 0, 0, W * .35, '#bce4d8', .2); g.restore(); }
      const r = de(37); for (let i = 0; i < 130; i++) { const d = r(), q = (r() + t * (.04 + .1 * d)) % 1; g.fillStyle = `rgba(214,244,234,${.12 + .3 * r()})`; g.beginPath(); g.ellipse(W * (.13 + .74 * q), H * (.6 + .2 * r()) + Math.sin(t + i) * 4 * u, (.6 + 2 * d) * u, .5 * u, 0, 0, TAU); g.fill(); }
      g.restore(); });

  /* les dunes validées, la nuit */
  const NUIT = scene('Les dunes la nuit', 'Nouvelle, même recette', 111,
    c => { ciel(c, [[0, '#0a1430'], [.25, '#182a54'], [.44, '#34568a'], [.56, '#7c9cbc'], [.62, '#c4d4d8'], [1, '#c4d4d8']]); astre(c, W * .74, H * .34, W * .05, '#cfe0ff', .4); traits(c, '#b8ccec', [[.22, .3, .45, .35], [.4, .315, .25, .25], [.8, .45, .35, .3]]); },
    [[1.6, c => duneV(c, { S: [.22, .552], G: [-.6, .6], cg: [-.05, .59], D: [1.3, .605], cd: [.46, .568], A: [[.27, .565], [.2, .578], [.3, .605]], clair: ['#8ca4c8', '#7c94bc'], ombre: ['#546c9c', '#647cac'], brume: '#b8c8d8', bas: .61 })],
     [1.1, c => duneV(c, { S: [.72, .59], G: [-.3, .68], cg: [.4, .655], D: [1.7, .66], cd: [.96, .605], A: [[.66, .615], [.8, .64], [.62, .7]], cote: -1, clair: ['#7c98c0', '#4c68a0'], ombre: ['#2c4478', '#48609c'], brume: '#9cb0cc', bas: .7 })],
     [.6, c => duneV(c, { S: [.34, .47], G: [-.45, .77], cg: [.02, .7], D: [1.75, .74], cd: [.58, .61], A: [[.46, .545], [.18, .61], [.56, .78]], cote: -1, clair: ['#92acd0', '#3c5890'], ombre: ['#1c2c5c', '#3c5488'], brume: '#8ca0c4', bas: .77 })],
     [.5, c => duneV(c, { S: [.82, .66], G: [-.7, .88], cg: [.3, .8], D: [2, .84], cd: [1.12, .72], A: [[.66, .72], [.96, .78], [.46, .93]], clair: ['#5c78ac', '#2c4074'], ombre: ['#131f48', '#283c70'], brume: '#5c70a0', bas: .91 })],
     [.6, c => duneV(c, { S: [.2, .85], G: [-1, .97], cg: [-.1, .93], D: [2.2, .99], cd: [.6, .9], A: [[.34, .89], [.04, .93], [.44, 1.04]], cote: -1, clair: ['#2c3c70', '#1a2450'], ombre: ['#0c1434', '#162048'], bas: 1.1 })]], .42,
    t => { const r = de(29); for (let i = 0; i < 240; i++) { const d = r(), q = (r() + t * (.04 + .12 * d)) % 1.2 - .1; g.fillStyle = `rgba(206,222,255,${(.1 + .3 * r()) * (.4 + .6 * d)})`; g.beginPath(); g.ellipse(W * q, H * (.56 + .44 * r()) + Math.sin(t * (1 + r()) + i) * 5 * u, (.7 + 2.8 * d * r()) * u, (.35 + .45 * d) * u, -.04, 0, TAU); g.fill(); } });

  /* la plage validée, au couchant */
  const PLAGE = scene('La plage au couchant', 'Nouvelle, même recette', 113,
    c => { ciel(c, [[0, '#2a2a62'], [.22, '#5c4684'], [.4, '#b4628c'], [.52, '#f28c84'], [.62, '#ffd0a0'], [1, '#ffd0a0']]); astre(c, W * .66, H * .545, W * .055, '#ffd0a0', .8); traits(c, '#ffb4a8', [[.26, .34, .5, .5], [.44, .356, .28, .35], [.82, .43, .38, .45], [.16, .47, .34, .4]]); },
    [[.8, c => plan(c, [[-.1, .545], [.12, .565], [.3, .59], [.54, .616]], 8, ['#6c4484', '#8c5c94'], '#f4a0a0', 0, { pied: .619, roc: .02 })],
     miroir(.617, { etire: 1.05, amp: 2.4, f1: 9, f2: 17, v: .8, force: .45, ride: '#ffd8c8', teinte: ['#6c4880', '#201848'], rides: false, efface: [.66, .545, .08, '#ffb896'] }),
     { vivant: fils(.617, '#ffdcae', .66, { large: 1.2 }) },
     [.5, c => { rive(c, 0); c.fillStyle = degr(c, H * .66, H, '#b47c80', '#34204c'); c.fill();
        c.save(); rive(c, 0); c.clip(); const r = de(53); for (let i = 0; i < 700; i++) { const y = H * (.66 + .34 * r()); c.fillStyle = r() < .5 ? 'rgba(255,222,200,.15)' : 'rgba(30,14,44,.18)'; c.fillRect(r() * W, y, 1.4 * u, 1.1 * u); }
        c.filter = `blur(${5 * u}px)`; rive(c, 0); c.strokeStyle = 'rgba(70,30,70,.5)'; c.lineWidth = 16 * u; c.stroke(); c.restore(); }]], .22,
    t => { const vague = Math.sin(t * .6), av = vague * 7 * u; g.save(); g.lineCap = 'round';
      for (const [dy, large, a, f] of [[6, 16, .16, 5], [1, 7, .34, 2.5], [-1, 2.2, .8, .7], [-15 - 5 * vague, 1.4, .22, 1]]) { rive(g, av + dy * u); g.filter = `blur(${f * u}px)`; g.strokeStyle = `rgba(255,236,224,${a * (.8 + .2 * Math.cos(t * .6))})`; g.lineWidth = large * u; g.stroke(); }
      g.restore(); });
