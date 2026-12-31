  /* tour 4 : des lieux qui émerveillent. Les crêtes traversent l'écran, rien ne se rejoint au milieu, pas de sapins */
  const MONTS = scene('Les montagnes', 'Nouveau : formes simples, comme les dunes', 61,
    c => { ciel(c, [[0, '#274a8c'], [.24, '#5c83c0'], [.42, '#c9a9c8'], [.54, '#ffd2b4'], [.7, '#ffe8cc'], [1, '#ffe8cc']]); halo(c, W * .02, H * .44, W * 1.1, '#ffdcae', .7);
      voile(c, W * .72, H * .2, W * .6, '#b9c8ee', .4); voile(c, W * .2, H * .32, W * .5, '#f4c4c8', .4); },
    [[1.4, c => { mont(c, { pts: [[-.3, .63], [-.02, .5], [.05, .515], [.14, .47, 1], [.24, .53], [.31, .545], [.55, .64]], pied: .65, clair: ['#c9b4d2', '#e4ccd2'], ombre: ['#a498c4', '#c4b4cc'], brume: '#ffe0cc' });
        mont(c, { pts: [[.55, .65], [.76, .53], [.82, .535], [.95, .445, 1], [1.01, .485], [1.06, .475], [1.3, .6]], pied: .65, clair: ['#c4aed0', '#e4ccd2'], ombre: ['#9c90c0', '#c0b0ca'], brume: '#ffe0cc' }); }],
     [.4, c => { mont(c, { pts: [[-.45, .74], [-.08, .585], [.03, .6], [.17, .515, 1], [.25, .56], [.33, .565], [.6, .72]], pied: .72, clair: ['#8c88ba', '#9496c0'], ombre: ['#59649a', '#7880ac'], brume: '#e8c8c4' });
        mont(c, { pts: [[.12, .73], [.33, .575], [.41, .545], [.45, .555], [.62, .355, 2], [.68, .43], [.735, .415], [.79, .495], [.88, .53], [1.2, .71]], pied: .72, clair: ['#8580b2', '#8e90bc'], ombre: ['#465089', '#6a74a4'], neige: ['#fff0e6', '#b4bade'], brume: '#e8c8c4' }); }],
     [.6, c => collines(c, [[-.1, .665], [.18, .69], [.45, .72], [.75, .68], [1.1, .7]], ['#52689a', '#44608c'], '#d8c0c4', .77)],
     [.6, c => collines(c, [[-.1, .735], [.3, .765], [.6, .745], [.85, .775], [1.1, .735]], ['#38567c', '#2a4668'], '#8ca0c0', .86)],
     [.5, c => collines(c, [[-.1, .8], [.25, .815], [.55, .87], [1.1, .885]], ['#203a5a', '#122440'], 0, 1)]], .14);

  const loin = c => { mont(c, { pts: [[-.3, .66], [-.04, .555], [.08, .545, 1], [.2, .6], [.36, .67]], pied: .668, clair: ['#c880ac', '#e094a8'], ombre: ['#a266a2', '#c07ca4'], brume: '#ffb8a4' });
    mont(c, { pts: [[.4, .668], [.56, .565], [.62, .57], [.74, .49, 1], [.82, .54], [.88, .535], [1.15, .66]], pied: .668, clair: ['#c47cae', '#e094a8'], ombre: ['#9c60a0', '#c07ca4'], brume: '#ffb8a4' }); };
  const grandMont = c => { mont(c, { pts: [[-.45, .7], [-.12, .53], [-.02, .55], [.07, .5, 1], [.16, .57], [.23, .585], [.4, .68]], pied: .668, clair: ['#9c5898', '#a8649e'], ombre: ['#6a3888', '#7c4890'], brume: '#e890a0' });
    mont(c, { pts: [[-.06, .69], [.1, .545], [.16, .53], [.31, .385, 2], [.37, .455], [.44, .44], [.49, .52], [.6, .565], [.86, .69]], pied: .668, clair: ['#94508e', '#a8609c'], ombre: ['#522878', '#6e3c84'], neige: ['#ffd8c8', '#b482bc'], brume: '#e890a0' }); };
  const bords = c => collines(c, [[-.1, .618], [.14, .646], [.4, .656], [.66, .634], [.82, .645], [1.1, .61]], ['#4e2c74', '#3c2060'], '#d87c98', .668);
  const LAC = scene('Le lac au couchant', 'Nouveau : montagnes en formes simples', 67,
    c => { ciel(c, [[0, '#3a2470'], [.24, '#86368a'], [.42, '#e05c98'], [.56, '#fc9a92'], [.66, '#ffd0a4'], [1, '#ffd0a4']]); halo(c, W * .84, H * .6, W * .9, '#ffd8a0', .8); soleil(c, W * .82, H * .555, W * .045, .5);
      nuee(c, W * .98, H * .38, W * .8, H * .09, '#b05490', .6, 7, ['#ffb4b0', -8]); voile(c, W * .34, H * .24, W * .55, '#ff9cc0', .35); voile(c, W * .66, H * .47, W * .5, '#ffc0b0', .4); },
    [[1.6, c => loin(c)],
     [.5, c => grandMont(c)],
     [.4, c => bords(c)],
     miroir(.668, { etire: 1.05, amp: 4, f1: 8, f2: 15, v: .8, force: .4, ride: '#ffd0c4', teinte: ['#6a3888', '#241650'], eclats: [.82, '#ffe0b0', 16], chemin: [.82, .045] }),
     [1.2, c => voile(c, W * .28, H * .672, W * .8, '#ffc8c0', .5)],
     [.5, c => { c.beginPath(); c.moveTo(-9, H * .79); c.bezierCurveTo(W * .35, H * .8, W * .1, H * .845, W * .5, H * .875); c.bezierCurveTo(W * .9, H * .9, W * .6, H * .935, W + 9, H * .95); c.lineTo(W + 9, H + 9); c.lineTo(-9, H + 9); c.closePath(); c.fillStyle = degr(c, H * .79, H, '#3c2060', '#140c30'); c.fill(); }]], .16);

  /* le bord de l'eau, décalé de dy pour l'écume */
  const rive = (c, dy) => { c.beginPath(); c.moveTo(W + 40, H * .668 + dy); c.bezierCurveTo(W * .7, H * .678 + dy, W * .96, H * .72 + dy, W * .58, H * .742 + dy); c.bezierCurveTo(W * .2, H * .764 + dy, W * .56, H * .8 + dy, -40, H * .86 + dy); c.lineTo(-40, H + 40); c.lineTo(W + 40, H + 40); c.closePath(); };
  const MER = scene('La mer sous la lune', 'Nouveau : sans tente, écume douce, reflet de lune', 71,
    c => { ciel(c, [[0, '#0c1c4a'], [.26, '#1f477e'], [.44, '#4c84bc'], [.57, '#a8d4e8'], [.62, '#fbe4cc'], [1, '#fbe4cc']]); lune(c, W * .42, H * .25, W * .05);
      nuee(c, W * .16, H * .47, W * .8, H * .09, '#8cb8dc', .55, 11, ['#e0f0ff', 8]); nuee(c, W * .9, H * .545, W * .75, H * .065, '#c8e4f0', .65, 15); voile(c, W * .36, H * .33, W * .45, '#7ca4d4', .3); },
    [[.6, c => {
        /* un cap d'un seul côté : il descend dans la mer */
        c.beginPath(); c.moveTo(-9, H * .545); c.bezierCurveTo(W * .12, H * .548, W * .16, H * .588, W * .27, H * .59); c.bezierCurveTo(W * .37, H * .592, W * .4, H * .612, W * .52, H * .617); c.lineTo(-9, H * .619); c.closePath(); c.fillStyle = degr(c, H * .545, H * .619, '#2c5890', '#5284b4'); c.fill(); }],
     miroir(.617, { etire: 1.15, amp: 6, f1: 9, f2: 17, v: .8, force: .45, ride: '#dce8ff', teinte: ['#2c4474', '#0e1a40'], eclats: [.42, '#eef4ff', 16], chemin: [.42, .05, '#eef2ff', '#dfe8ff'] }),
     [.5, c => { rive(c, 0); c.fillStyle = degr(c, H * .66, H, '#8c84a0', '#2c2848'); c.fill();
        c.save(); rive(c, 0); c.clip(); const r = de(53); for (let i = 0; i < 900; i++) { const y = H * (.66 + .34 * r()); c.fillStyle = r() < .5 ? 'rgba(255,230,214,.16)' : 'rgba(20,16,44,.18)'; c.fillRect(r() * W, y, 1.4 * u, 1.1 * u); }
        c.filter = `blur(${5 * u}px)`; rive(c, 0); c.strokeStyle = 'rgba(40,40,80,.55)'; c.lineWidth = 16 * u; c.stroke(); c.restore(); }]], .4,
    t => { /* l'écume : un seul ruban doux qui monte et se retire, puis la trace mouillée qu'il laisse */
      const vague = Math.sin(t * .6), av = vague * 7 * u; g.save(); g.lineCap = 'round';
      for (const [dy, large, a, f] of [[6, 16, .16, 5], [1, 7, .34, 2.5], [-1, 2.2, .8, .7], [-15 - 5 * vague, 1.4, .22, 1]]) { rive(g, av + dy * u); g.filter = `blur(${f * u}px)`; g.strokeStyle = `rgba(255,244,238,${a * (.8 + .2 * Math.cos(t * .6))})`; g.lineWidth = large * u; g.stroke(); }
      g.restore(); });

  const DUNES = scene('Les grandes dunes', 'Nouveau : sans traits, vent de sable dans l’air', 73,
    c => { ciel(c, [[0, '#453a70'], [.22, '#76568a'], [.4, '#bc6c88'], [.53, '#ec7078'], [.6, '#ffa47c'], [1, '#ffa47c']]); halo(c, W * .9, H * .52, W, '#ffcc88', .75); soleil(c, W * .84, H * .485, W * .04, .6); nuee(c, W * .1, H * .42, W * .7, H * .055, '#90608c', .5, 23); voile(c, W * .66, H * .36, W * .6, '#f09a9c', .3); },
    [[1.8, c => mont(c, { pts: [[-.2, .6], [.1, .545, 1], [.27, .57], [.4, .558, 1], [.6, .588], [.8, .572, 1], [.98, .548, 1], [1.2, .59]], pied: .6, clair: ['#d87c94', '#ee8c88'], ombre: ['#b0668c', '#d07c88'], brume: '#ff9c80' })],
     /* des étendues qui reculent : chaque dune naît loin hors de l'écran et s'étale, aucune ne tombe d'un coup */
     [1.6, c => duneV(c, { S: [.7, .582], G: [-.7, .63], cg: [.3, .622], D: [1.8, .628], cd: [.98, .598], A: [[.64, .596], [.8, .606], [.66, .66]], clair: ['#f49a84', '#e08478'], ombre: ['#a86488', '#c07884'], brume: '#f89880', bas: .66 })],
     [1.1, c => duneV(c, { S: [.26, .6], G: [-.9, .66], cg: [-.05, .652], D: [1.7, .672], cd: [.6, .624], A: [[.33, .618], [.14, .636], [.34, .71]], cote: -1, clair: ['#f89c7c', '#dc7874'], ombre: ['#94587c', '#b06c7c'], brume: '#f48c7c', bas: .7 })],
     [.6, c => duneV(c, { S: [.66, .57], G: [-.8, .74], cg: [.2, .7], D: [2, .735], cd: [1.02, .634], A: [[.56, .612], [.84, .66], [.5, .77]], clair: ['#ffa878', '#e86c64'], ombre: ['#804478', '#b06478'], brume: '#f2807a', bas: .76 })],
     [.4, c => duneV(c, { S: [.2, .665], G: [-1.2, .8], cg: [-.16, .778], D: [2.1, .86], cd: [.66, .712], A: [[.34, .71], [-.04, .76], [.52, .92]], cote: -1, clair: ['#ff9c70', '#cc5868'], ombre: ['#663870', '#8c4c74'], brume: '#e8726e', bas: .9 })],
     [.6, c => duneV(c, { S: [.8, .82], G: [-1.3, .96], cg: [.3, .93], D: [2.2, .97], cd: [1.16, .87], A: [[.62, .87], [.98, .91], [.4, 1.04]], clair: ['#d8646c', '#90386a'], ombre: ['#42245c', '#5c3070'], bas: 1.1 })]], .34,
    t => { eclat(W * .36, H * .24, 15 * u * (1 + .12 * Math.sin(t * 1.3)), .95);
      /* le vent dans l'air : des voiles de sable larges et pâles qui traversent tout, et des grains fins emportés avec eux */
      for (let i = 0; i < 9; i++) { const r = de(211 + i), y = .57 + .4 * r(), v = .025 + .05 * r(), q = (r() + t * v) % 1.6 - .3, l = .35 + .4 * r(); g.save(); g.translate(W * q, H * y + Math.sin(t * .5 + i) * 6 * u); g.rotate(-.03); g.scale(1, .06 + .05 * r()); halo(g, 0, 0, W * l, '#ffd0a8', .2 + .16 * r()); g.restore(); }
      const r = de(29); for (let i = 0; i < 420; i++) { const d = r(), q = (r() + t * (.05 + .16 * d)) % 1.2 - .1, y = H * (.54 + .46 * r() ** .8) + Math.sin(t * (1 + r()) + i) * 5 * u; g.fillStyle = `rgba(255,224,188,${(.12 + .4 * r()) * (.4 + .6 * d)})`; g.beginPath(); g.ellipse(W * q, y, (.7 + 3.4 * d * r()) * u, (.35 + .5 * d) * u, -.04, 0, TAU); g.fill(); } });

  /* venu de la page des nuages : le matin qu'il aime, avec le vrai reflet */
  const MATIN = scene('Le matin sur la mer', 'Nouveau : les nuages ne se referment plus dans l’eau', 9,
    c => { ciel(c, [[0, '#2d4a86'], [.34, '#5c74ae'], [.56, '#d795a4'], [.7, '#ffd4a2'], [1, '#ffd4a2']]); halo(c, W * .2, H * .7, W * .9, '#ffe0a8', .7); },
    [[.6, c => soleil(c, W * .22, H * .625, W * .075)],
     [.8, c => nuee(c, W * .84, H * .615, W * .95, H * .15, '#f4a0a4', .98, 5, ['#ffdcc0', -9]), .004, 10],
     [.8, c => nuee(c, W * .04, H * .575, W * .8, H * .085, '#b889b4', .95, 41, ['#ffdcc0', -9]), .003, 14],
     [.8, c => nuee(c, W * 1.02, H * .645, W * .5, H * .055, '#a983ac', .93, 9, ['#ffdcc0', -9]), .005, 8],
     [.8, c => voile(c, W * .34, H * .48, W * .55, '#ffc9c0', .35), .003, 16],
     miroir(.7, { etire: 1.7, amp: 8, f1: 7, f2: 13, v: 1, force: .5, ride: '#ffd9c0', teinte: ['#5a4a84', '#1c2250'], eclats: [.22, '#ffe6b0', 18], chemin: [.22, .075] })], .3);

