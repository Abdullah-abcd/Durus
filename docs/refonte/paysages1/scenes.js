  /* tour 4 : des lieux qui émerveillent. Les crêtes traversent l'écran, rien ne se rejoint au milieu, pas de sapins */
  /* un versant : une longue pente qui descend d'un bord vers le ruisseau, un liseré de lumière sur la crête */
  const versant = (c, a, b, d, cl) => { const p = ([x, y]) => [W * x, H * y], haut = () => { c.moveTo(...p(a)); c.bezierCurveTo(...p(b[0]), ...p(b[1]), ...p(b[2])); }; c.beginPath(); haut(); c.quadraticCurveTo(...p(d[0]), ...p(d[1])); c.closePath(); c.fillStyle = degr(c, H * a[1], H * d[1][1], cl[0], cl[1]); c.fill(); c.strokeStyle = 'rgba(214,206,232,.42)'; c.lineWidth = 2 * u; c.beginPath(); haut(); c.stroke(); };
  const EAU = [[.6, .668, .004], [.52, .7, .012], [.66, .735, .022], [.44, .785, .04], [.34, .845, .065], [.58, .92, .11], [.5, 1.02, .17]];
  const MONTS = scene('Les montagnes', 'Nouveau : flancs plus naturels, ruisseau fondu', 61,
    c => { ciel(c, [[0, '#274a8c'], [.22, '#5c83c0'], [.38, '#c9a9c8'], [.52, '#ffd2b4'], [.7, '#ffe8cc'], [1, '#ffe8cc']]); halo(c, W * .02, H * .42, W * 1.1, '#ffdcae', .7);
      voile(c, W * .76, H * .16, W * .6, '#b9c8ee', .4); voile(c, W * .2, H * .28, W * .5, '#f4c4c8', .4); },
    [[1.4, c => { mont(c, { pts: [[-.3, .66], [.02, .5], [.13, .455, 1], [.3, .545], [.62, .665]], pied: .66, clair: ['#c9b4d2', '#e4ccd2'], ombre: ['#a498c4', '#c4b4cc'], brume: '#ffe0cc' });
        mont(c, { pts: [[.55, .665], [.76, .53], [.83, .545], [.93, .43, 1], [1.12, .55], [1.4, .66]], pied: .66, clair: ['#c4aed0', '#e4ccd2'], ombre: ['#9c90c0', '#c0b0ca'], brume: '#ffe0cc' }); }],
     [.45, c => mont(c, { pts: [[-.3, .72], [.1, .625], [.33, .5], [.39, .505], [.55, .3, 2], [.68, .44], [.75, .435, 1], [.93, .6], [1.3, .72]], pied: .7, clair: ['#8a86b8', '#9a9cc6'], ombre: ['#455089', '#6e78a8'], neige: ['#fff0e6', '#aab2da'], brume: '#e8c8c4' })],
     /* la plaine de la vallée et son ruisseau, aux bords fondus dans la brume */
     [1.2, c => { collines(c, [[-.1, .665], [.2, .678], [.45, .668], [.7, .67], [1.1, .655]], ['#6a78a4', '#22385c'], 0, .9);
        c.save(); c.filter = `blur(${7 * u}px)`; c.globalAlpha = .45; riviere(c, EAU.map(([x, y, l]) => [x, y, l * 1.5]), ['#d8c0cc', '#48689c']); c.filter = `blur(${2.5 * u}px)`; c.globalAlpha = .72; riviere(c, EAU, ['#ffe2c4', '#6a8abc']); c.restore();
        voile(c, W * .55, H * .685, W * .8, '#ecd4d4', .55); }],
     [1, c => versant(c, [-.12, .722], [[.2, .725], [.34, .775], [.47, .8]], [[.3, .85], [-.12, .9]], ['#46608e', '#243860'])],
     [.8, c => versant(c, [1.12, .755], [[.82, .77], [.66, .845], [.42, .875]], [[.66, .935], [1.12, .97]], ['#344e7a', '#182a4e'])],
     [.6, c => versant(c, [-.12, .865], [[.14, .875], [.26, .94], [.56, .985]], [[.3, 1.05], [-.12, 1.05]], ['#22365a', '#0e1a34'])]], .14,
    (() => { const eau = courant(EAU, '#fff4dc'); return t => { eau(t);
      /* la brume du matin glisse au pied des montagnes */
      for (let i = 0; i < 6; i++) { const r = de(311 + i), y = .655 + .11 * r(), q = (r() + t * (.006 + .012 * r())) % 1.6 - .3; g.save(); g.translate(W * q, H * y); g.scale(1, .1 + .05 * r()); halo(g, 0, 0, W * (.35 + .3 * r()), '#ffe4d4', .3 + .2 * r()); g.restore(); } }; })());

  const fils = (hz, col, sx) => t => { const r = de(89); for (let i = 0; i < 9; i++) { const d = .06 + .9 * r() ** 1.2, x = (i < 4 ? sx + (r() - .5) * .22 : r()) * W + Math.sin(t * (.3 + .3 * r()) + i) * 14 * u, y = H * (hz + (1 - hz) * d * .8); g.fillStyle = rgba(col, (.34 + .3 * Math.sin(t * .7 + i * 2)) * (1 - d * .4)); lame(g, x, y, W * (.05 + .14 * d * r() + .04), (.6 + .7 * d) * u); } };
  const loin = c => { mont(c, { pts: [[-.3, .668], [-.04, .575], [.1, .525, 1], [.24, .595], [.44, .668]], pied: .668, clair: ['#c880ac', '#e094a8'], ombre: ['#a266a2', '#c07ca4'], brume: '#ffb8a4' });
    mont(c, { pts: [[.36, .668], [.54, .56], [.61, .575], [.72, .515, 1], [.86, .6], [1.02, .668]], pied: .668, clair: ['#c47cae', '#e094a8'], ombre: ['#9c60a0', '#c07ca4'], brume: '#ffb8a4' }); };
  const grandMont = c => mont(c, { pts: [[-.34, .69], [-.02, .61], [.18, .505], [.23, .51], [.37, .34, 2], [.49, .465], [.56, .46, 1], [.74, .6], [1.02, .69]], pied: .668, clair: ['#94508e', '#a8609c'], ombre: ['#522878', '#74428a'], neige: ['#ffd8c8', '#b482bc'], brume: '#e890a0' });
  const bords = c => collines(c, [[-.1, .618], [.14, .646], [.4, .656], [.66, .634], [.82, .645], [1.1, .61]], ['#4e2c74', '#3c2060'], '#d87c98', .668);
  const LAC = scene('Le lac au couchant', 'Nouveau : miroir calme, comme votre image', 67,
    c => { ciel(c, [[0, '#3a2470'], [.24, '#86368a'], [.42, '#e05c98'], [.56, '#fc9a92'], [.66, '#ffd0a4'], [1, '#ffd0a4']]); halo(c, W * .84, H * .6, W * .9, '#ffd8a0', .8); soleil(c, W * .82, H * .555, W * .045, .5);
      nuee(c, W * .98, H * .38, W * .8, H * .09, '#b05490', .6, 7, ['#ffb4b0', -8]); voile(c, W * .34, H * .24, W * .55, '#ff9cc0', .35); voile(c, W * .66, H * .47, W * .5, '#ffc0b0', .4); },
    [[1.6, c => loin(c)],
     [.5, c => grandMont(c)],
     [.4, c => bords(c)],
     miroir(.668, { etire: 1.05, amp: 1.6, f1: 8, f2: 15, v: .8, force: .4, ride: '#ffd0c4', teinte: ['#6a3888', '#241650'], rides: false }),
     [1.2, c => voile(c, W * .28, H * .672, W * .8, '#ffc8c0', .5)],
     [.5, c => { c.beginPath(); c.moveTo(-9, H * .79); c.bezierCurveTo(W * .35, H * .8, W * .1, H * .845, W * .5, H * .875); c.bezierCurveTo(W * .9, H * .9, W * .6, H * .935, W + 9, H * .95); c.lineTo(W + 9, H + 9); c.lineTo(-9, H + 9); c.closePath(); c.fillStyle = degr(c, H * .79, H, '#3c2060', '#140c30'); c.fill(); }]], .16,
    fils(.668, '#ffe0c8', .82));

  /* le bord de l'eau, décalé de dy pour l'écume */
  const rive = (c, dy) => { c.beginPath(); c.moveTo(W + 40, H * .668 + dy); c.bezierCurveTo(W * .7, H * .678 + dy, W * .96, H * .72 + dy, W * .58, H * .742 + dy); c.bezierCurveTo(W * .2, H * .764 + dy, W * .56, H * .8 + dy, -40, H * .86 + dy); c.lineTo(-40, H + 40); c.lineTo(W + 40, H + 40); c.closePath(); };
  const MER = scene('La mer sous la lune', 'Nouveau : reflet doux qui scintille', 71,
    c => { ciel(c, [[0, '#0c1c4a'], [.26, '#1f477e'], [.44, '#4c84bc'], [.57, '#a8d4e8'], [.62, '#fbe4cc'], [1, '#fbe4cc']]); lune(c, W * .42, H * .25, W * .05);
      nuee(c, W * .16, H * .47, W * .8, H * .09, '#8cb8dc', .55, 11, ['#e0f0ff', 8]); nuee(c, W * .9, H * .545, W * .75, H * .065, '#c8e4f0', .65, 15); voile(c, W * .36, H * .33, W * .45, '#7ca4d4', .3); },
    [[.6, c => {
        /* un cap d'un seul côté : il descend dans la mer */
        c.beginPath(); c.moveTo(-9, H * .545); c.bezierCurveTo(W * .12, H * .548, W * .16, H * .588, W * .27, H * .59); c.bezierCurveTo(W * .37, H * .592, W * .4, H * .612, W * .52, H * .617); c.lineTo(-9, H * .619); c.closePath(); c.fillStyle = degr(c, H * .545, H * .619, '#2c5890', '#5284b4'); c.fill(); }],
     miroir(.617, { etire: 1.15, amp: 6, f1: 9, f2: 17, v: .8, force: .45, ride: '#dce8ff', teinte: ['#2c4474', '#0e1a40'], rides: false, chemin: [.42, .05, '#eef2ff', '#dfe8ff'], eclats: [.42, '#f4f7ff', 26] }),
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

  /* la vue d'une fenêtre en arc (ses images du 31 déc.) : des plans de montagnes d'une couleur chacun, fondus dans la brume, un grand soleil, sa colonne dans l'eau */
  const ARC = (c, d = 0) => { const x0 = W * .13 + d, x1 = W * .87 - d, m = W * .5, sp = H * .37, top = H * .14 + d, bas = H * .805; c.moveTo(x0, bas); c.lineTo(x0, sp); c.bezierCurveTo(x0, H * .26, W * .3, H * .18 + d, m, top); c.bezierCurveTo(W * .7, H * .18 + d, x1, H * .26, x1, sp); c.lineTo(x1, bas); c.closePath(); };
  const plan = (c, pts, graine, cl, brume, ombre) => { const l = crete(pts, .2, graine), f = tracer(c, l, H * .62), top = Math.min(...l.map(q => q[1])); f(); c.fillStyle = degr(c, top, H * .62, cl[0], cl[1]); c.fill();
    if (ombre) { const [x, y] = l.reduce((a, q) => q[1] < a[1] ? q : a), h = H * .62 - y, r = de(graine + 5), bord = casse([x, y], [x + h * .1, H * .64], r, .16, 6); c.save(); f(); c.clip(); c.beginPath(); c.moveTo(x, y - 4); suivre(c, bord); c.lineTo(W + 9, H * .64); c.lineTo(W + 9, y - 4); c.closePath(); c.fillStyle = degr(c, y, H * .62, ombre[0], ombre[1]); c.fill(); c.restore(); }
    f(); c.fillStyle = degr(c, H * .5, H * .62, rgba(brume, 0), rgba(brume, .85)); c.fill(); };
  const FENETRE = scene('La vue de la fenêtre', 'Nouveau : d’après vos images', 91,
    c => { ciel(c, [[0, '#8c2a34'], [.2, '#c4463c'], [.34, '#ee6c44'], [.48, '#ffab62'], [.6, '#ffd29a'], [1, '#ffd29a']]); halo(c, W * .5, H * .4, W * .7, '#ffd9a0', .75); soleil(c, W * .5, H * .395, W * .15, .6);
      voile(c, W * .3, H * .27, W * .5, '#ff9a6a', .5); voile(c, W * .74, H * .32, W * .45, '#ffc080', .55); },
    [[1.2, c => plan(c, [[0, .5], [.18, .47], [.3, .5], [.46, .43], [.55, .465], [.68, .42], [.84, .49], [1, .46]], 3, ['#f0805a', '#f6986a'], '#ffc490')],
     [.7, c => plan(c, [[0, .43], [.16, .475], [.27, .46], [.42, .54], [.6, .555], [.74, .47], [.8, .49], [.9, .41], [1, .44]], 11, ['#c4504c', '#d4665a'], '#ffac7c', ['#a23c48', '#c05456'])],
     [.5, c => plan(c, [[0, .47], [.13, .45], [.24, .52], [.34, .545], [.45, .598], [.6, .6], [.72, .545], [.86, .53], [1, .49]], 23, ['#7c2c44', '#9a3e4e'], '#e8806a', ['#5e1e3a', '#7c2e46'])],
     [.4, c => plan(c, [[0, .545], [.15, .56], [.28, .585], [.4, .6], [.62, .602], [.75, .585], [.9, .565], [1, .57]], 31, ['#48182e', '#5c2036'], '#a04454')],
     miroir(.602, { etire: 1.3, amp: 4, f1: 8, f2: 15, v: .8, force: .4, ride: '#ffc8a8', teinte: ['#6a2440', '#2c0e22'], rides: false, efface: [.5, .395, .17, '#f48a58'] }),
     [0, c => { const bas = H * .805;
        c.beginPath(); c.rect(-9, -9, W + 18, H + 18); ARC(c); c.fillStyle = degr(c, 0, H, '#24101a', '#180a12'); c.fill('evenodd');
        /* l'épaisseur du mur, qui prend la lumière du dehors */
        c.beginPath(); ARC(c); ARC(c, 11 * u); c.fillStyle = degr(c, H * .14, bas, '#7a2a34', '#4a1a2c'); c.fill('evenodd'); c.beginPath(); ARC(c, 11 * u); c.strokeStyle = 'rgba(255,170,130,.55)'; c.lineWidth = 1.4 * u; c.stroke();
        /* le rebord et la lumière qui entre */
        c.beginPath(); c.moveTo(W * .13, bas); c.lineTo(W * .87, bas); c.lineTo(W * .93, bas + H * .04); c.lineTo(W * .07, bas + H * .04); c.closePath(); c.fillStyle = degr(c, bas, bas + H * .04, '#a8444a', '#6c2838'); c.fill();
        c.fillStyle = '#3c1626'; c.fillRect(W * .07, bas + H * .04, W * .86, H * .012);
        c.beginPath(); c.moveTo(W * .2, bas + H * .052); c.lineTo(W * .8, bas + H * .052); c.lineTo(W * .92, H + 9); c.lineTo(W * .08, H + 9); c.closePath(); c.fillStyle = degr(c, bas, H, 'rgba(216,86,80,.42)', 'rgba(216,86,80,0)'); c.fill(); }]], 0,
    t => { g.save(); g.beginPath(); ARC(g, 11 * u); g.clip();
      /* la colonne du soleil : large, aux bords découpés en lamelles, qui s'élargit vers nous et ondule */
      const hz = H * .602, fin = H * .805, r = de(67);
      halo(g, W * .5, hz, W * .3, '#ffc890', .5);
      const g0 = [], d0 = []; for (let y = hz, n = 0; y < fin + 8 * u; n++) { const d = (y - hz) / (fin - hz), demi = W * (.035 + .14 * d), o = () => (r() - .35) * demi * .7 + Math.sin(t * 1.2 + n * 1.9) * 3 * u, a = o(), b = o(), h = (2 + 6 * r()) * u * (.5 + d); g0.push([W * .5 - demi - a, y], [W * .5 - demi - a, y + h * .7]); d0.push([W * .5 + demi + b, y], [W * .5 + demi + b, y + h * .7]); y += h; }
      g.beginPath(); g.moveTo(...g0[0]); suivre(g, g0); suivre(g, d0.reverse()); g.closePath(); g.fillStyle = degr(g, hz, fin, 'rgba(255,190,140,.92)', 'rgba(244,110,96,.78)'); g.fill();
      for (let i = 0; i < 46; i++) { const d = r(), y = hz + 3 * u + d * (fin - hz), demi = W * (.035 + .14 * d); g.fillStyle = i % 2 ? rgba('#b23c48', .5 * (.5 + .5 * Math.sin(t + i))) : rgba('#ffd4ac', .55); lame(g, W * .5 + (r() - .5) * demi * 2.6 + Math.sin(t * .8 + i) * 7 * u, y, demi * (.2 + .5 * r()), (.7 + 1.3 * d) * u); }
      g.restore(); });

  /* sa première image : ciel bleu-vert qui tombe dans l'orange, collines de plus en plus sombres, eau calme, le soleil retourné */
  const coteau = (c, pts, graine, cl, bas) => { const l = crete(pts, .09, graine), f = tracer(c, l, H * .745); f(); c.fillStyle = degr(c, Math.min(...l.map(q => q[1])), H * .745, cl[0], cl[1]); c.fill(); if (bas) { f(); c.fillStyle = degr(c, H * .69, H * .745, rgba(bas, 0), rgba(bas, .7)); c.fill(); } };
  const COUCHANT = scene('Le soleil se couche', 'Nouveau : d’après votre première image', 97,
    c => { ciel(c, [[0, '#06303f'], [.24, '#0e5260'], [.38, '#7a5650'], [.52, '#e8643c'], [.66, '#ffa23a'], [.745, '#ffb23c'], [1, '#ffb23c']]); halo(c, W * .5, H * .655, W * .85, '#ffc04a', .85); soleil(c, W * .5, H * .655, W * .11, .55);
      for (const [x, y, l, a] of [[.2, .41, .5, .8], [.34, .428, .36, .6], [.78, .5, .4, .7], [.12, .53, .28, .55]]) { c.fillStyle = `rgba(255,178,84,${a})`; lame(c, W * x, H * y, W * l / 2, 1.3 * u); } },
    [[1.3, c => coteau(c, [[0, .625], [.16, .655], [.3, .648], [.46, .694], [.6, .7], [.76, .664], [.9, .676], [1, .64]], 5, ['#c4484c', '#e8663e'], '#ff9a3c')],
     [.8, c => coteau(c, [[0, .668], [.12, .66], [.26, .692], [.42, .712], [.62, .714], [.74, .7], [.86, .688], [1, .668]], 17, ['#7c2c50', '#b44448'], '#f0783c')],
     [.5, c => coteau(c, [[0, .692], [.14, .71], [.3, .712], [.44, .73], [.64, .737], [.82, .722], [1, .73]], 29, ['#1c1c40', '#34223e'])],
     miroir(.743, { etire: 1.35, amp: 2.2, f1: 8, f2: 15, v: .8, force: .4, ride: '#ffd0a0', teinte: ['#e8603c', '#a8323c'], rides: false })], .2,
    fils(.743, '#ffd878', .5));

  /* la même fenêtre, la nuit, sur les dunes */
  const FENDUNES = scene('La fenêtre sur les dunes', 'Nouveau : la nuit, depuis la fenêtre', 101,
    c => { ciel(c, [[0, '#0c2430'], [.2, '#123a48'], [.42, '#22606c'], [.56, '#5a9c9c'], [.62, '#b4d8c8'], [1, '#b4d8c8']]); lune(c, W * .6, H * .27, W * .07); const r = de(71); c.fillStyle = 'rgba(240,252,248,.85)'; for (let i = 0; i < 60; i++) { c.beginPath(); c.arc(W * (.15 + .7 * r()), H * (.16 + .3 * r()), (.5 + 1.1 * r()) * u, 0, TAU); c.fill(); } },
    [[1.4, c => duneV(c, { S: [.34, .558], G: [-.5, .62], cg: [.06, .61], D: [1.4, .63], cd: [.6, .58], A: [[.4, .575], [.32, .59], [.44, .63]], clair: ['#7cb8b4', '#4c9098'], ombre: ['#356c7c', '#4c8890'], brume: '#a8d0c4', bas: .632 })],
     [.8, c => duneV(c, { S: [.72, .575], G: [-.3, .68], cg: [.4, .65], D: [1.7, .66], cd: [.96, .59], A: [[.66, .6], [.8, .63], [.62, .69]], cote: -1, clair: ['#64a8ac', '#38808c'], ombre: ['#1e5064', '#346c7c'], brume: '#88bcb4', bas: .695 })],
     [.5, c => duneV(c, { S: [.3, .655], G: [-.8, .76], cg: [0, .72], D: [1.8, .78], cd: [.62, .68], A: [[.4, .69], [.18, .72], [.44, .82]], clair: ['#4c949c', '#1e5868'], ombre: ['#0e2e40', '#1c4a5a'], bas: .84 })],
     [0, c => { const bas = H * .805; c.beginPath(); c.rect(-9, -9, W + 18, H + 18); ARC(c); c.fillStyle = degr(c, 0, H, '#0e1c22', '#081216'); c.fill('evenodd');
        c.beginPath(); ARC(c); ARC(c, 11 * u); c.fillStyle = degr(c, H * .14, bas, '#245058', '#123038'); c.fill('evenodd'); c.beginPath(); ARC(c, 11 * u); c.strokeStyle = 'rgba(160,224,214,.5)'; c.lineWidth = 1.4 * u; c.stroke();
        c.beginPath(); c.moveTo(W * .13, bas); c.lineTo(W * .87, bas); c.lineTo(W * .93, bas + H * .04); c.lineTo(W * .07, bas + H * .04); c.closePath(); c.fillStyle = degr(c, bas, bas + H * .04, '#2c626a', '#163a42'); c.fill();
        c.fillStyle = '#0c222a'; c.fillRect(W * .07, bas + H * .04, W * .86, H * .012);
        c.beginPath(); c.moveTo(W * .2, bas + H * .052); c.lineTo(W * .8, bas + H * .052); c.lineTo(W * .92, H + 9); c.lineTo(W * .08, H + 9); c.closePath(); c.fillStyle = degr(c, bas, H, 'rgba(90,170,170,.3)', 'rgba(90,170,170,0)'); c.fill(); }]], 0,
    t => { g.save(); g.beginPath(); ARC(g, 11 * u); g.clip(); eclat(W * .3, H * .3, 9 * u * (1 + .15 * Math.sin(t * 1.3)), .9);
      for (let i = 0; i < 5; i++) { const r = de(611 + i), q = (r() + t * (.015 + .02 * r())) % 1.4 - .2; g.save(); g.translate(W * q, H * (.62 + .16 * r())); g.scale(1, .07); halo(g, 0, 0, W * .35, '#bce4d8', .2); g.restore(); }
      const r = de(37); for (let i = 0; i < 130; i++) { const d = r(), q = (r() + t * (.04 + .1 * d)) % 1; g.fillStyle = `rgba(214,244,234,${.12 + .3 * r()})`; g.beginPath(); g.ellipse(W * (.13 + .74 * q), H * (.6 + .2 * r()) + Math.sin(t + i) * 4 * u, (.6 + 2 * d) * u, .5 * u, 0, 0, TAU); g.fill(); }
      g.restore(); });
