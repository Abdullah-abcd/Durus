  /* tour 4 : des lieux qui émerveillent. Les crêtes traversent l'écran, rien ne se rejoint au milieu, pas de sapins */
  /* un versant : une longue pente qui descend d'un bord vers le ruisseau, un liseré de lumière sur la crête */
  const versant = (c, a, b, d, cl) => { const p = ([x, y]) => [W * x, H * y], haut = () => { c.moveTo(...p(a)); c.bezierCurveTo(...p(b[0]), ...p(b[1]), ...p(b[2])); }; c.beginPath(); haut(); c.quadraticCurveTo(...p(d[0]), ...p(d[1])); c.closePath(); c.fillStyle = degr(c, H * a[1], H * d[1][1], cl[0], cl[1]); c.fill(); c.strokeStyle = 'rgba(214,206,232,.42)'; c.lineWidth = 2 * u; c.beginPath(); haut(); c.stroke(); };
  /* les deux ou trois traits très fins d'une eau calme */
  const fils = (hz, col, sx) => t => { const r = de(89); for (let i = 0; i < 9; i++) { const d = .06 + .9 * r() ** 1.2, x = (i < 4 ? sx + (r() - .5) * .22 : r()) * W + Math.sin(t * (.3 + .3 * r()) + i) * 14 * u, y = H * (hz + (1 - hz) * d * .8); g.fillStyle = rgba(col, (.34 + .3 * Math.sin(t * .7 + i * 2)) * (1 - d * .4)); lame(g, x, y, W * (.05 + .14 * d * r() + .04), (.6 + .7 * d) * u); } };
  /* une arête rocheuse : de grandes pentes et de petites dents, jamais de bosse */
  const rocher = (pts, ampl, graine) => { const r = de(graine * 53 + 11); for (let i = 0; i < 6; i++) r(); const l = [[W * pts[0][0], H * pts[0][1]]]; for (let i = 1; i < pts.length; i++) { const a = l[l.length - 1], b = [W * pts[i][0], H * pts[i][1]], d = Math.abs(b[1] - a[1]); casse(a, b, r, ampl, 6).forEach(([x, y], k, m) => { if (k) l.push([x, y + Math.sin(Math.PI * k / (m.length - 1)) * d * .14]); }); } return l; };
  /* un plan de montagnes : une seule couleur, une crête nette sans petites bosses, au plus une limite d'ombre qui descend du sommet, la brume au pied */
  const plan = (c, pts, graine, cl, brume, ombre, { pied = .62, rude = .2, neige, bm = .85, roc } = {}) => { const l = roc ? rocher(pts, roc, graine) : crete(pts, rude, graine), B = H * pied, f = tracer(c, l, H), top = Math.min(...l.map(q => q[1])); f(); c.fillStyle = degr(c, top, B, cl[0], cl[1]); c.fill();
    const [x, y] = l.reduce((a, q) => q[1] < a[1] ? q : a), h = B - y;
    if (ombre) { const r = de(graine + 5), bord = casse([x, y], [x + h * .06, B + 30], r, .13, 6), face = () => { c.beginPath(); c.moveTo(x, y - 4); suivre(c, bord); c.lineTo(W * 2, B + 30); c.lineTo(W * 2, y - 4); c.closePath(); };
      c.save(); f(); c.clip(); face(); c.fillStyle = degr(c, y, B, ombre[0], ombre[1]); c.fill();
      if (neige) { const n = h * .2, r2 = de(graine + 8), bas = [[x + n * 1.3, y + n * .9]]; for (let k = 1; k < 8; k++) bas.push([x + n * 1.3 - n * 2.6 * k / 8, y + n * (k & 1 ? 1.1 + .45 * r2() : .55 + .25 * r2())]); bas.push([x - n * 1.3, y + n * .95]);
          const calotte = () => { c.beginPath(); c.moveTo(x - n * 1.3, y - 20); c.lineTo(x + n * 1.3, y - 20); suivre(c, bas); c.closePath(); }; calotte(); c.fillStyle = neige[0]; c.fill(); face(); c.clip(); calotte(); c.fillStyle = neige[1]; c.fill(); }
      c.restore(); }
    f(); c.fillStyle = degr(c, B - H * .1, B, rgba(brume, 0), rgba(brume, bm)); c.fill(); };
  /* la brume qui glisse entre les plans */
  const brumes = (y0, ecart, col, a, n = 6) => t => { for (let i = 0; i < n; i++) { const r = de(311 + i), y = y0 + ecart * r(), q = (r() + t * (.006 + .012 * r())) % 1.6 - .3; g.save(); g.translate(W * q, H * y); g.scale(1, .09 + .05 * r()); halo(g, 0, 0, W * (.35 + .3 * r()), col, a * (.6 + .4 * r())); g.restore(); } };

  const MONTS = scene('Les montagnes', 'Redessinées : des plans de couleur, le soleil derrière le grand pic', 61,
    c => { ciel(c, [[0, '#0f4a58'], [.17, '#3f8c8a'], [.3, '#e6bc80'], [.42, '#ffbc6c'], [.56, '#ffd99a'], [1, '#ffd99a']]); halo(c, W * .6, H * .34, W * .95, '#ffd27a', .8); soleil(c, W * .6, H * .345, W * .17, .5);
      for (const [x, y, l, a] of [[.2, .2, .5, .5], [.42, .215, .3, .4], [.82, .27, .42, .55], [.1, .3, .34, .5]]) { c.fillStyle = `rgba(255,214,150,${a})`; lame(c, W * x, H * y, W * l / 2, 2.2 * u); } },
    [[1.3, c => plan(c, [[-.1, .47], [.14, .435], [.3, .475], [.48, .45], [.7, .49], [.88, .43], [1.1, .47]], 4, ['#ffae62', '#ffc47c'], '#ffd796', 0, { pied: .55, roc: .07 })],
     [.6, c => plan(c, [[-.15, .575], [.12, .52], [.44, .365], [.57, .425], [.66, .42], [.84, .51], [1.15, .545]], 12, ['#f47c48', '#f89456'], '#ffc078', ['#d0583e', '#e87a4c'], { pied: .62, roc: .075 })],
     [.5, c => plan(c, [[-.1, .52], [.2, .57], [.46, .645], [.68, .6], [.85, .525], [1.1, .565]], 27, ['#c4464a', '#d86450'], '#f8a46c', ['#9c3446', '#c4544a'], { pied: .68, roc: .085 })],
     [.5, c => plan(c, [[-.1, .655], [.16, .625], [.4, .705], [.62, .73], [.84, .695], [1.1, .715]], 33, ['#7c3450', '#a84c54'], '#e88c68', 0, { pied: .75, roc: .085 })],
     [.5, c => plan(c, [[-.1, .735], [.2, .775], [.46, .8], [.7, .745], [.86, .72], [1.1, .745]], 41, ['#1f5660', '#2a6468'], '#c08474', 0, { pied: .84, roc: .09, bm: .65 })],
     [.4, c => plan(c, [[-.1, .83], [.18, .815], [.42, .87], [.66, .885], [1.1, .835]], 47, ['#123a4a', '#0e2c3e'], '#4c8480', 0, { pied: .93, roc: .09, bm: .6 })],
     [.4, c => plan(c, [[-.1, .91], [.3, .945], [.56, .93], [.8, .885], [1.1, .9]], 57, ['#0a1e30', '#081626'], '#0a1e30', 0, { pied: 1, roc: .08, bm: 0 })]], .1,
    brumes(.62, .24, '#ffd8a8', .2, 8));

  const loin = c => plan(c, [[-.1, .575], [.12, .5], [.3, .59], [.66, .56], [.83, .49], [1.1, .58]], 8, ['#c880ac', '#e094a8'], '#ffb8a4', ['#a266a2', '#c07ca4'], { pied: .668, rude: .09 });
  const grandMont = c => plan(c, [[-.25, .69], [.07, .575], [.38, .34], [.68, .555], [1.1, .69]], 19, ['#94508e', '#a8609c'], '#e890a0', ['#522878', '#74428a'], { pied: .668, rude: .085, neige: ['#ffd8c8', '#b482bc'] });
  const bords = c => collines(c, [[-.1, .618], [.14, .646], [.4, .656], [.66, .634], [.82, .645], [1.1, .61]], ['#4e2c74', '#3c2060'], '#d87c98', .668);
  const LAC = scene('Le lac au couchant', 'Nouveau : traits derrière le premier plan, montagne refaite', 67,
    c => { ciel(c, [[0, '#3a2470'], [.24, '#86368a'], [.42, '#e05c98'], [.56, '#fc9a92'], [.66, '#ffd0a4'], [1, '#ffd0a4']]); halo(c, W * .84, H * .6, W * .9, '#ffd8a0', .8); soleil(c, W * .82, H * .555, W * .045, .5);
      nuee(c, W * .98, H * .38, W * .8, H * .09, '#b05490', .6, 7, ['#ffb4b0', -8]); voile(c, W * .34, H * .24, W * .55, '#ff9cc0', .35); voile(c, W * .66, H * .47, W * .5, '#ffc0b0', .4); },
    [[1.6, c => loin(c)],
     [.5, c => grandMont(c)],
     [.4, c => bords(c)],
     miroir(.668, { etire: 1.05, amp: 1.6, f1: 8, f2: 15, v: .8, force: .4, ride: '#ffd0c4', teinte: ['#6a3888', '#241650'], rides: false }),
     [1.2, c => voile(c, W * .28, H * .672, W * .8, '#ffc8c0', .5)],
     { vivant: fils(.668, '#ffe0c8', .82) },
     [.5, c => { c.beginPath(); c.moveTo(-9, H * .79); c.bezierCurveTo(W * .35, H * .8, W * .1, H * .845, W * .5, H * .875); c.bezierCurveTo(W * .9, H * .9, W * .6, H * .935, W + 9, H * .95); c.lineTo(W + 9, H + 9); c.lineTo(-9, H + 9); c.closePath(); c.fillStyle = degr(c, H * .79, H, '#3c2060', '#140c30'); c.fill(); }]], .16,);

  /* le bord de l'eau, décalé de dy pour l'écume */
  const rive = (c, dy) => { c.beginPath(); c.moveTo(W + 40, H * .668 + dy); c.bezierCurveTo(W * .7, H * .678 + dy, W * .96, H * .72 + dy, W * .58, H * .742 + dy); c.bezierCurveTo(W * .2, H * .764 + dy, W * .56, H * .8 + dy, -40, H * .86 + dy); c.lineTo(-40, H + 40); c.lineTo(W + 40, H + 40); c.closePath(); };
  const MER = scene('La mer sous la lune', 'Nouveau : la lune basse, reflétée dans une mer calme', 71,
    c => { ciel(c, [[0, '#0c1c4a'], [.26, '#1f477e'], [.44, '#4c84bc'], [.57, '#a8d4e8'], [.62, '#fbe4cc'], [1, '#fbe4cc']]); lune(c, W * .42, H * .5, W * .11);
      nuee(c, W * .16, H * .47, W * .8, H * .09, '#8cb8dc', .55, 11, ['#e0f0ff', 8]); nuee(c, W * .9, H * .545, W * .75, H * .065, '#c8e4f0', .65, 15); voile(c, W * .36, H * .33, W * .45, '#7ca4d4', .3); },
    [[.6, c => {
        /* un cap d'un seul côté : il descend dans la mer */
        c.beginPath(); c.moveTo(-9, H * .545); c.bezierCurveTo(W * .12, H * .548, W * .16, H * .588, W * .27, H * .59); c.bezierCurveTo(W * .37, H * .592, W * .4, H * .612, W * .52, H * .617); c.lineTo(-9, H * .619); c.closePath(); c.fillStyle = degr(c, H * .545, H * .619, '#2c5890', '#5284b4'); c.fill(); }],
     miroir(.617, { etire: 1.05, amp: 2.4, f1: 9, f2: 17, v: .8, force: .45, ride: '#dce8ff', teinte: ['#2c4474', '#0e1a40'], rides: false }),
     { vivant: fils(.617, '#e4eeff', .42) },
     [.5, c => { rive(c, 0); c.fillStyle = degr(c, H * .66, H, '#8c84a0', '#2c2848'); c.fill();
        c.save(); rive(c, 0); c.clip(); const r = de(53); for (let i = 0; i < 900; i++) { const y = H * (.66 + .34 * r()); c.fillStyle = r() < .5 ? 'rgba(255,230,214,.16)' : 'rgba(20,16,44,.18)'; c.fillRect(r() * W, y, 1.4 * u, 1.1 * u); }
        c.filter = `blur(${5 * u}px)`; rive(c, 0); c.strokeStyle = 'rgba(40,40,80,.55)'; c.lineWidth = 16 * u; c.stroke(); c.restore(); }]], .4,
    t => { /* l'écume : un seul ruban doux qui monte et se retire, puis la trace mouillée qu'il laisse */
      const vague = Math.sin(t * .6), av = vague * 7 * u; g.save(); g.lineCap = 'round';
      for (const [dy, large, a, f] of [[6, 16, .16, 5], [1, 7, .34, 2.5], [-1, 2.2, .8, .7], [-15 - 5 * vague, 1.4, .22, 1]]) { rive(g, av + dy * u); g.filter = `blur(${f * u}px)`; g.strokeStyle = `rgba(255,244,238,${a * (.8 + .2 * Math.cos(t * .6))})`; g.lineWidth = large * u; g.stroke(); }
      g.restore(); });

  const DUNES = scene('Les grandes dunes', 'Nouveau : soleil entre les deux', 73,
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
  const MATIN = scene('Le matin sur la mer', 'Nouveau : miroir calme, le soleil entier', 9,
    c => { ciel(c, [[0, '#2d4a86'], [.34, '#5c74ae'], [.56, '#d795a4'], [.7, '#ffd4a2'], [1, '#ffd4a2']]); halo(c, W * .2, H * .7, W * .9, '#ffe0a8', .7); },
    [[.6, c => soleil(c, W * .22, H * .625, W * .075)],
     [.8, c => nuee(c, W * .04, H * .575, W * .8, H * .085, '#b889b4', .95, 41, ['#ffdcc0', -9]), .003, 14],
     [.8, c => nuee(c, W * 1.02, H * .645, W * .5, H * .055, '#a983ac', .93, 9, ['#ffdcc0', -9]), .005, 8],
     [.8, c => voile(c, W * .34, H * .48, W * .55, '#ffc9c0', .35), .003, 16],
     miroir(.7, { etire: 1.05, amp: 2.6, f1: 7, f2: 13, v: 1, force: .5, ride: '#ffd9c0', teinte: ['#5a4a84', '#1c2250'], rides: false }),
     [.8, c => nuee(c, W * .84, H * .6, W * .95, H * .14, '#f4a0a4', .98, 5, ['#ffdcc0', -9]), .004, 10]], .3,
    t => { g.save(); g.translate(W * .22, H * .7); g.scale(1, .42); halo(g, 0, 0, W * .5, '#ffdca0', .55 + .05 * Math.sin(t * .9)); g.restore(); fils(.7, '#ffe6c8', .22)(t); g.save(); g.globalCompositeOperation = 'screen'; for (let i = 0; i < 9; i++) { const r = de(401 + i), q = (i / 9 + t * .018) % 1, d = q * q, y = H * (.704 + .3 * d); g.fillStyle = `rgba(255,208,190,${.2 * Math.sin(Math.PI * q)})`; lame(g, W * (r() * 1.2 - .1) + Math.sin(t * .4 + i) * 12 * u * q, y, W * (.04 + .3 * d) * (.6 + r()), (.4 + 1.6 * d) * u); } g.restore();
      for (let i = 0; i < 4; i++) { const r = de(421 + i), q = (r() + t * (.008 + .008 * r())) % 1.6 - .3; g.save(); g.translate(W * q, H * (.69 + .03 * r())); g.scale(1, .06); halo(g, 0, 0, W * .5, '#ffd8c4', .34); g.restore(); } });

  /* la fenêtre : un arc brisé dans un mur épais. L'épaisseur se voit, un côté prend la lumière, l'autre reste dans l'ombre, le rebord avance */
  const ARC = (c, d = 0) => { const x0 = W * .17 - d, x1 = W * .83 + d, m = W * .5, sp = H * .41, top = H * .17 - d * 1.5, bas = H * .775; c.moveTo(x0, bas); c.lineTo(x0, sp); c.bezierCurveTo(x0, H * .3 - d * .5, W * .34, H * .235 - d, m, top); c.bezierCurveTo(W * .66, H * .235 - d, x1, H * .3 - d * .5, x1, sp); c.lineTo(x1, bas); c.closePath(); };
  const cadre = (c, { mur, ombre, jour, lueur }) => { const bas = H * .775, t = 22 * u;
    c.beginPath(); c.rect(-9, -9, W + 18, H + 18); ARC(c, t); c.fillStyle = degr(c, 0, H, mur[0], mur[1]); c.fill('evenodd');
    c.save(); c.beginPath(); c.rect(-9, -9, W + 18, H + 18); ARC(c, t); c.clip('evenodd'); halo(c, W * .5, H * .5, W * .9, lueur, .22);
    c.restore();
    /* l'épaisseur : à gauche dans l'ombre, à droite éclairée */
    for (const [a, b, col] of [[-9, W * .5, ombre], [W * .5, W + 9, jour]]) { c.save(); c.beginPath(); c.rect(a, 0, b - a, bas); c.clip(); c.beginPath(); ARC(c, t); ARC(c, 0); c.fillStyle = degr(c, H * .17, bas, col[0], col[1]); c.fill('evenodd'); c.restore(); }
    c.beginPath(); ARC(c, 0); c.strokeStyle = rgba(lueur, .6); c.lineWidth = 1.2 * u; c.stroke();
    c.save(); c.filter = `blur(${6 * u}px)`; c.beginPath(); ARC(c, 0); c.strokeStyle = rgba(lueur, .28); c.lineWidth = 9 * u; c.stroke(); c.restore();
    /* le rebord : son dessus éclairé, sa tranche, son ombre sur le mur, puis la lumière au sol */
    const quad = (pts, y0, y1, a, b) => { c.beginPath(); pts.forEach(([x, y], i) => i ? c.lineTo(x, y) : c.moveTo(x, y)); c.closePath(); c.fillStyle = degr(c, y0, y1, a, b); c.fill(); };
    const x0 = W * .17, x1 = W * .83, av = bas + 26 * u;
    quad([[x0, bas - 1], [x1, bas - 1], [x1 + t + 8 * u, av], [x0 - t - 8 * u, av]], bas, av, jour[0], jour[1]);
    quad([[x0 - t - 8 * u, av], [x1 + t + 8 * u, av], [x1 + t + 8 * u, av + 11 * u], [x0 - t - 8 * u, av + 11 * u]], av, av + 11 * u, ombre[0], ombre[1]);
    c.save(); c.filter = `blur(${7 * u}px)`; quad([[x0 - t, av + 11 * u], [x1 + t, av + 11 * u], [x1, av + 30 * u], [x0, av + 30 * u]], av, av + 30 * u, 'rgba(0,0,0,.45)', 'rgba(0,0,0,0)');
    c.filter = `blur(${14 * u}px)`; quad([[W * .26, H * .87], [W * .74, H * .87], [W * .92, H + 30], [W * .08, H + 30]], H * .87, H, rgba(lueur, .3), rgba(lueur, .05)); c.restore(); };
  const FENETRE = scene('La vue de la fenêtre', 'Nouveau : vrai mur épais, reflet plus doux', 91,
    c => { ciel(c, [[0, '#8c2a34'], [.2, '#c4463c'], [.34, '#ee6c44'], [.48, '#ffab62'], [.6, '#ffd29a'], [1, '#ffd29a']]); halo(c, W * .5, H * .4, W * .7, '#ffd9a0', .75); soleil(c, W * .5, H * .395, W * .15, .6);
      voile(c, W * .3, H * .27, W * .5, '#ff9a6a', .5); voile(c, W * .74, H * .32, W * .45, '#ffc080', .55); },
    [[1.2, c => plan(c, [[0, .5], [.22, .425], [.44, .52], [.7, .455], [1, .5]], 3, ['#f0805a', '#f6986a'], '#ffc490', ['#d86850', '#f08862'], { rude: .09 })],
     [.7, c => plan(c, [[0, .45], [.2, .49], [.42, .565], [.62, .545], [.82, .4], [1, .48]], 11, ['#c4504c', '#d4665a'], '#ffac7c', ['#a23c48', '#c05456'], { rude: .09 })],
     [.5, c => plan(c, [[0, .47], [.13, .45], [.24, .52], [.34, .545], [.45, .598], [.6, .6], [.72, .545], [.86, .53], [1, .49]], 23, ['#7c2c44', '#9a3e4e'], '#e8806a', ['#5e1e3a', '#7c2e46'])],
     [.4, c => plan(c, [[0, .545], [.15, .56], [.28, .585], [.4, .6], [.62, .602], [.75, .585], [.9, .565], [1, .57]], 31, ['#48182e', '#5c2036'], '#a04454')],
     miroir(.602, { etire: 1.3, amp: 4, f1: 8, f2: 15, v: .8, force: .4, ride: '#ffc8a8', teinte: ['#6a2440', '#2c0e22'], rides: false, efface: [.5, .395, .17, '#f48a58'] }),
     [0, c => cadre(c, { mur: ['#2a1420', '#170a12'], ombre: ['#47182a', '#2e0f1e'], jour: ['#b4504a', '#742c3a'], lueur: '#ffb088' })]], 0,
    t => { g.save(); g.beginPath(); ARC(g, 0); g.clip();
      /* la colonne du soleil : large, aux bords découpés en lamelles, qui s'élargit vers nous et ondule */
      const hz = H * .602, fin = H * .78, r = de(67);
      /* la colonne : un cœur de lumière flou, puis des lames aux pointes fines qui se chevauchent */
      g.save(); g.translate(W * .5, hz); g.scale(.42, 1); halo(g, 0, 0, (fin - hz) * 1.25, '#ffb488', .75); g.restore();
      for (let y = hz + 2 * u, n = 0; y < fin; n++) { const d = (y - hz) / (fin - hz), large = W * (.05 + .14 * d);
        for (let k = 0; k < 2; k++) { const x = W * .5 + Math.sin(t * .7 + n * .8 + k * 2) * (2 + 6 * d) * u + (r() - .5) * large * .7; g.fillStyle = rgba(k ? '#ffd8b0' : '#ff9e7c', (k ? .5 : .55) * (1 - d * .35) * (.7 + .3 * Math.sin(t * 1.1 + n + k))); lame(g, x, y + k * 1.6 * u, large * (.65 + .75 * r()), (.8 + 1.7 * d) * u); }
        y += (2.2 + 3.4 * d) * u; }
      g.restore(); });

  /* sa première image : ciel bleu-vert qui tombe dans l'orange, collines de plus en plus sombres, eau calme, le soleil retourné */
  const coteau = (c, pts, graine, cl, bas) => { const l = crete(pts, .09, graine), f = tracer(c, l, H * .745); f(); c.fillStyle = degr(c, Math.min(...l.map(q => q[1])), H * .745, cl[0], cl[1]); c.fill(); if (bas) { f(); c.fillStyle = degr(c, H * .69, H * .745, rgba(bas, 0), rgba(bas, .7)); c.fill(); } };
  const COUCHANT = scene('Le soleil se couche', 'Inchangée, pas encore jugée', 97,
    c => { ciel(c, [[0, '#06303f'], [.24, '#0e5260'], [.38, '#7a5650'], [.52, '#e8643c'], [.66, '#ffa23a'], [.745, '#ffb23c'], [1, '#ffb23c']]); halo(c, W * .5, H * .655, W * .85, '#ffc04a', .85); soleil(c, W * .5, H * .655, W * .11, .55);
      for (const [x, y, l, a] of [[.2, .41, .5, .8], [.34, .428, .36, .6], [.78, .5, .4, .7], [.12, .53, .28, .55]]) { c.fillStyle = `rgba(255,178,84,${a})`; lame(c, W * x, H * y, W * l / 2, 1.3 * u); } },
    [[1.3, c => coteau(c, [[0, .625], [.16, .655], [.3, .648], [.46, .694], [.6, .7], [.76, .664], [.9, .676], [1, .64]], 5, ['#c4484c', '#e8663e'], '#ff9a3c')],
     [.8, c => coteau(c, [[0, .668], [.12, .66], [.26, .692], [.42, .712], [.62, .714], [.74, .7], [.86, .688], [1, .668]], 17, ['#7c2c50', '#b44448'], '#f0783c')],
     [.5, c => coteau(c, [[0, .692], [.14, .71], [.3, .712], [.44, .73], [.64, .737], [.82, .722], [1, .73]], 29, ['#1c1c40', '#34223e'])],
     miroir(.743, { etire: 1.35, amp: 2.2, f1: 8, f2: 15, v: .8, force: .4, ride: '#ffd0a0', teinte: ['#e8603c', '#a8323c'], rides: false })], .2,
    fils(.743, '#ffd878', .5));

  /* la même fenêtre, la nuit, sur les dunes */
  const FENDUNES = scene('La fenêtre sur les dunes', 'Même mur que la 4, pas encore jugée', 101,
    c => { ciel(c, [[0, '#0c2430'], [.2, '#123a48'], [.42, '#22606c'], [.56, '#5a9c9c'], [.62, '#b4d8c8'], [1, '#b4d8c8']]); lune(c, W * .6, H * .27, W * .07); const r = de(71); c.fillStyle = 'rgba(240,252,248,.85)'; for (let i = 0; i < 60; i++) { c.beginPath(); c.arc(W * (.15 + .7 * r()), H * (.16 + .3 * r()), (.5 + 1.1 * r()) * u, 0, TAU); c.fill(); } },
    [[1.4, c => duneV(c, { S: [.34, .558], G: [-.5, .62], cg: [.06, .61], D: [1.4, .63], cd: [.6, .58], A: [[.4, .575], [.32, .59], [.44, .63]], clair: ['#7cb8b4', '#4c9098'], ombre: ['#356c7c', '#4c8890'], brume: '#a8d0c4', bas: .632 })],
     [.8, c => duneV(c, { S: [.72, .575], G: [-.3, .68], cg: [.4, .65], D: [1.7, .66], cd: [.96, .59], A: [[.66, .6], [.8, .63], [.62, .69]], cote: -1, clair: ['#64a8ac', '#38808c'], ombre: ['#1e5064', '#346c7c'], brume: '#88bcb4', bas: .695 })],
     [.5, c => duneV(c, { S: [.3, .655], G: [-.8, .76], cg: [0, .72], D: [1.8, .78], cd: [.62, .68], A: [[.4, .69], [.18, .72], [.44, .82]], clair: ['#4c949c', '#1e5868'], ombre: ['#0e2e40', '#1c4a5a'], bas: .84 })],
     [0, c => cadre(c, { mur: ['#10222a', '#081216'], ombre: ['#143038', '#0c2028'], jour: ['#3c7c80', '#1e4a54'], lueur: '#a0e0d6' })]], 0,
    t => { g.save(); g.beginPath(); ARC(g, 0); g.clip(); eclat(W * .3, H * .3, 9 * u * (1 + .15 * Math.sin(t * 1.3)), .9);
      for (let i = 0; i < 5; i++) { const r = de(611 + i), q = (r() + t * (.015 + .02 * r())) % 1.4 - .2; g.save(); g.translate(W * q, H * (.62 + .16 * r())); g.scale(1, .07); halo(g, 0, 0, W * .35, '#bce4d8', .2); g.restore(); }
      const r = de(37); for (let i = 0; i < 130; i++) { const d = r(), q = (r() + t * (.04 + .1 * d)) % 1; g.fillStyle = `rgba(214,244,234,${.12 + .3 * r()})`; g.beginPath(); g.ellipse(W * (.13 + .74 * q), H * (.6 + .2 * r()) + Math.sin(t + i) * 4 * u, (.6 + 2 * d) * u, .5 * u, 0, 0, TAU); g.fill(); }
      g.restore(); });
