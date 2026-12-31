  /* tour 4 : des lieux qui émerveillent. Les crêtes traversent l'écran, rien ne se rejoint au milieu, pas de sapins */
  const EAU = [[.6, .668, .004], [.52, .7, .012], [.66, .735, .022], [.44, .785, .04], [.34, .845, .065], [.58, .92, .11], [.5, 1.02, .17]];
  const MONTS = scene('Les montagnes', 'Nouveau : plus hautes, et une rivière dans la vallée', 61,
    c => { ciel(c, [[0, '#274a8c'], [.22, '#5c83c0'], [.38, '#c9a9c8'], [.52, '#ffd2b4'], [.7, '#ffe8cc'], [1, '#ffe8cc']]); halo(c, W * .02, H * .42, W * 1.1, '#ffdcae', .7);
      voile(c, W * .76, H * .16, W * .6, '#b9c8ee', .4); voile(c, W * .2, H * .28, W * .5, '#f4c4c8', .4); },
    [[1.4, c => { mont(c, { pts: [[-.3, .66], [.02, .5], [.13, .455, 1], [.3, .545], [.62, .665]], pied: .66, clair: ['#c9b4d2', '#e4ccd2'], ombre: ['#a498c4', '#c4b4cc'], brume: '#ffe0cc' });
        mont(c, { pts: [[.55, .665], [.76, .53], [.83, .545], [.93, .43, 1], [1.12, .55], [1.4, .66]], pied: .66, clair: ['#c4aed0', '#e4ccd2'], ombre: ['#9c90c0', '#c0b0ca'], brume: '#ffe0cc' }); }],
     [.45, c => mont(c, { pts: [[-.25, .72], [.02, .58], [.13, .6], [.24, .48], [.34, .47], [.55, .31, 2], [.69, .41], [.78, .39, 1], [.92, .54], [1.05, .57], [1.35, .72]], pied: .7, clair: ['#8a86b8', '#9a9cc6'], ombre: ['#455089', '#6e78a8'], neige: ['#fff0e6', '#aab2da'], brume: '#e8c8c4' })],
     /* la plaine de la vallée et sa rivière qui descend vers nous */
     [.5, c => { collines(c, [[-.1, .665], [.2, .678], [.45, .668], [.7, .67], [1.1, .655]], ['#6a78a4', '#22385c'], 0, .9); riviere(c, EAU, ['#ffe2c4', '#5c7cb4']); }],
     [.5, c => { c.beginPath(); c.moveTo(-9, H * .71); c.bezierCurveTo(W * .2, H * .73, W * .42, H * .775, W * .34, H * .81); c.bezierCurveTo(W * .26, H * .85, W * .12, H * .87, -9, H * .875); c.closePath(); c.fillStyle = degr(c, H * .71, H * .875, '#3e5884', '#263c64'); c.fill();
        c.beginPath(); c.moveTo(W + 9, H * .73); c.bezierCurveTo(W * .84, H * .75, W * .66, H * .8, W * .69, H * .845); c.bezierCurveTo(W * .72, H * .89, W * .9, H * .92, W + 9, H * .925); c.closePath(); c.fillStyle = degr(c, H * .73, H * .925, '#34507c', '#1e3258'); c.fill(); }],
     [.6, c => collines(c, [[-.1, .84], [.08, .87], [.22, .94], [.26, 1.05]], ['#1c3052', '#0e1a34'], 0, 1)],
     [.6, c => collines(c, [[.8, 1.05], [.86, .945], [.96, .9], [1.1, .885]], ['#1c3052', '#0e1a34'], 0, 1)]], .14,
    (() => { const eau = courant(EAU, '#fff4dc'); return t => { eau(t);
      /* la brume du matin glisse au pied des montagnes */
      for (let i = 0; i < 6; i++) { const r = de(311 + i), y = .655 + .11 * r(), q = (r() + t * (.006 + .012 * r())) % 1.6 - .3; g.save(); g.translate(W * q, H * y); g.scale(1, .1 + .05 * r()); halo(g, 0, 0, W * (.35 + .3 * r()), '#ffe4d4', .3 + .2 * r()); g.restore(); } }; })());

  const loin = c => { mont(c, { pts: [[-.3, .668], [-.04, .575], [.1, .525, 1], [.24, .595], [.44, .668]], pied: .668, clair: ['#c880ac', '#e094a8'], ombre: ['#a266a2', '#c07ca4'], brume: '#ffb8a4' });
    mont(c, { pts: [[.36, .668], [.54, .56], [.61, .575], [.72, .515, 1], [.86, .6], [1.02, .668]], pied: .668, clair: ['#c47cae', '#e094a8'], ombre: ['#9c60a0', '#c07ca4'], brume: '#ffb8a4' }); };
  const grandMont = c => mont(c, { pts: [[-.3, .69], [-.04, .555], [.05, .57], [.15, .49], [.22, .48], [.37, .36, 2], [.49, .445], [.57, .43, 1], [.68, .57], [.76, .59], [.98, .69]], pied: .668, clair: ['#94508e', '#a8609c'], ombre: ['#522878', '#74428a'], neige: ['#ffd8c8', '#b482bc'], brume: '#e890a0' });
  const bords = c => collines(c, [[-.1, .618], [.14, .646], [.4, .656], [.66, .634], [.82, .645], [1.1, .61]], ['#4e2c74', '#3c2060'], '#d87c98', .668);
  const LAC = scene('Le lac au couchant', 'Nouveau : montagne plus haute, reflet lisse', 67,
    c => { ciel(c, [[0, '#3a2470'], [.24, '#86368a'], [.42, '#e05c98'], [.56, '#fc9a92'], [.66, '#ffd0a4'], [1, '#ffd0a4']]); halo(c, W * .84, H * .6, W * .9, '#ffd8a0', .8); soleil(c, W * .82, H * .555, W * .045, .5);
      nuee(c, W * .98, H * .38, W * .8, H * .09, '#b05490', .6, 7, ['#ffb4b0', -8]); voile(c, W * .34, H * .24, W * .55, '#ff9cc0', .35); voile(c, W * .66, H * .47, W * .5, '#ffc0b0', .4); },
    [[1.6, c => loin(c)],
     [.5, c => grandMont(c)],
     [.4, c => bords(c)],
     miroir(.668, { etire: 1.05, amp: 4, f1: 8, f2: 15, v: .8, force: .4, ride: '#ffd0c4', teinte: ['#6a3888', '#241650'], rides: false }),
     [1.2, c => voile(c, W * .28, H * .672, W * .8, '#ffc8c0', .5)],
     [.5, c => { c.beginPath(); c.moveTo(-9, H * .79); c.bezierCurveTo(W * .35, H * .8, W * .1, H * .845, W * .5, H * .875); c.bezierCurveTo(W * .9, H * .9, W * .6, H * .935, W + 9, H * .95); c.lineTo(W + 9, H + 9); c.lineTo(-9, H + 9); c.closePath(); c.fillStyle = degr(c, H * .79, H, '#3c2060', '#140c30'); c.fill(); }]], .16);

  /* le bord de l'eau, décalé de dy pour l'écume */
  const rive = (c, dy) => { c.beginPath(); c.moveTo(W + 40, H * .668 + dy); c.bezierCurveTo(W * .7, H * .678 + dy, W * .96, H * .72 + dy, W * .58, H * .742 + dy); c.bezierCurveTo(W * .2, H * .764 + dy, W * .56, H * .8 + dy, -40, H * .86 + dy); c.lineTo(-40, H + 40); c.lineTo(W + 40, H + 40); c.closePath(); };
  const MER = scene('La mer sous la lune', 'Nouveau : reflet de lune en rides fines, sans taches', 71,
    c => { ciel(c, [[0, '#0c1c4a'], [.26, '#1f477e'], [.44, '#4c84bc'], [.57, '#a8d4e8'], [.62, '#fbe4cc'], [1, '#fbe4cc']]); lune(c, W * .42, H * .25, W * .05);
      nuee(c, W * .16, H * .47, W * .8, H * .09, '#8cb8dc', .55, 11, ['#e0f0ff', 8]); nuee(c, W * .9, H * .545, W * .75, H * .065, '#c8e4f0', .65, 15); voile(c, W * .36, H * .33, W * .45, '#7ca4d4', .3); },
    [[.6, c => {
        /* un cap d'un seul côté : il descend dans la mer */
        c.beginPath(); c.moveTo(-9, H * .545); c.bezierCurveTo(W * .12, H * .548, W * .16, H * .588, W * .27, H * .59); c.bezierCurveTo(W * .37, H * .592, W * .4, H * .612, W * .52, H * .617); c.lineTo(-9, H * .619); c.closePath(); c.fillStyle = degr(c, H * .545, H * .619, '#2c5890', '#5284b4'); c.fill(); }],
     miroir(.617, { etire: 1.15, amp: 6, f1: 9, f2: 17, v: .8, force: .45, ride: '#dce8ff', teinte: ['#2c4474', '#0e1a40'], rides: false, chemin: [.42, .05, '#eef2ff', '#dfe8ff'] }),
     [.5, c => { rive(c, 0); c.fillStyle = degr(c, H * .66, H, '#8c84a0', '#2c2848'); c.fill();
        c.save(); rive(c, 0); c.clip(); const r = de(53); for (let i = 0; i < 900; i++) { const y = H * (.66 + .34 * r()); c.fillStyle = r() < .5 ? 'rgba(255,230,214,.16)' : 'rgba(20,16,44,.18)'; c.fillRect(r() * W, y, 1.4 * u, 1.1 * u); }
        c.filter = `blur(${5 * u}px)`; rive(c, 0); c.strokeStyle = 'rgba(40,40,80,.55)'; c.lineWidth = 16 * u; c.stroke(); c.restore(); }]], .4,
    t => { /* l'écume : un seul ruban doux qui monte et se retire, puis la trace mouillée qu'il laisse */
      const vague = Math.sin(t * .6), av = vague * 7 * u; g.save(); g.lineCap = 'round';
      for (const [dy, large, a, f] of [[6, 16, .16, 5], [1, 7, .34, 2.5], [-1, 2.2, .8, .7], [-15 - 5 * vague, 1.4, .22, 1]]) { rive(g, av + dy * u); g.filter = `blur(${f * u}px)`; g.strokeStyle = `rgba(255,244,238,${a * (.8 + .2 * Math.cos(t * .6))})`; g.lineWidth = large * u; g.stroke(); }
      g.restore(); });

  const DUNES = scene('Les grandes dunes', 'Nouveau : fond de dunes, soleil plus doux', 73,
    c => { ciel(c, [[0, '#453a70'], [.22, '#76568a'], [.4, '#bc6c88'], [.53, '#ec7078'], [.6, '#ffa47c'], [1, '#ffa47c']]); halo(c, W * .9, H * .52, W, '#ffcc88', .75); halo(c, W * .84, H * .485, W * .3, '#ffd8a0', .8); c.save(); c.filter = `blur(${3.5 * u}px)`; soleil(c, W * .84, H * .485, W * .042, .75); c.restore(); halo(c, W * .84, H * .485, W * .11, '#fff2d0', .7); nuee(c, W * .1, H * .42, W * .7, H * .055, '#90608c', .5, 23); voile(c, W * .66, H * .36, W * .6, '#f09a9c', .3); },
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
  const MATIN = scene('Le matin sur la mer', 'Nouveau : reflet fin et houle qui avance', 9,
    c => { ciel(c, [[0, '#2d4a86'], [.34, '#5c74ae'], [.56, '#d795a4'], [.7, '#ffd4a2'], [1, '#ffd4a2']]); halo(c, W * .2, H * .7, W * .9, '#ffe0a8', .7); },
    [[.6, c => soleil(c, W * .22, H * .625, W * .075)],
     [.8, c => nuee(c, W * .04, H * .575, W * .8, H * .085, '#b889b4', .95, 41, ['#ffdcc0', -9]), .003, 14],
     [.8, c => nuee(c, W * 1.02, H * .645, W * .5, H * .055, '#a983ac', .93, 9, ['#ffdcc0', -9]), .005, 8],
     [.8, c => voile(c, W * .34, H * .48, W * .55, '#ffc9c0', .35), .003, 16],
     miroir(.7, { etire: 1.7, amp: 8, f1: 7, f2: 13, v: 1, force: .5, ride: '#ffd9c0', teinte: ['#5a4a84', '#1c2250'], rides: false, chemin: [.22, .075, '#ffe9b8', '#fff0cc', .8], efface: [.22, .625, .075, '#ffdda6'] }),
     [.8, c => nuee(c, W * .84, H * .6, W * .95, H * .14, '#f4a0a4', .98, 5, ['#ffdcc0', -9]), .004, 10]], .3,
    t => { g.save(); g.globalCompositeOperation = 'screen'; for (let i = 0; i < 26; i++) { const r = de(401 + i), q = (i / 26 + t * .018) % 1, d = q * q, y = H * (.704 + .3 * d); g.fillStyle = `rgba(255,208,190,${.2 * Math.sin(Math.PI * q)})`; lame(g, W * (r() * 1.2 - .1) + Math.sin(t * .4 + i) * 12 * u * q, y, W * (.04 + .3 * d) * (.6 + r()), (.4 + 1.6 * d) * u); } g.restore();
      for (let i = 0; i < 4; i++) { const r = de(421 + i), q = (r() + t * (.008 + .008 * r())) % 1.6 - .3; g.save(); g.translate(W * q, H * (.69 + .03 * r())); g.scale(1, .06); halo(g, 0, 0, W * .5, '#ffd8c4', .34); g.restore(); } });

