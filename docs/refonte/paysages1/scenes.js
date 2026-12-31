  /* tour 4 : des lieux qui émerveillent. Les crêtes traversent l'écran, rien ne se rejoint au milieu, pas de sapins */
  const MONTS = scene('Les montagnes', 'Nouveau : de vrais reliefs, chacun différent', 61,
    c => { ciel(c, [[0, '#274a8c'], [.24, '#5c83c0'], [.42, '#c9a9c8'], [.54, '#ffd2b4'], [.7, '#ffe8cc'], [1, '#ffe8cc']]); halo(c, W * .02, H * .44, W * 1.1, '#ffdcae', .7);
      voile(c, W * .72, H * .2, W * .6, '#b9c8ee', .4); voile(c, W * .2, H * .32, W * .5, '#f4c4c8', .4); },
    [[.7, c => terrain(c, { h: monts(.66, [[.04, .47, 20, .34], [.3, .5, 22, .3], [.93, .43, 21, .36], [.62, .52, 23, .3]], 3), hz: .66, z0: 4, z1: 34, clair: ['#dcc0d4', '#ecd0cc'], ombre: ['#8c8cc4', '#b4aacc'], neige: ['#fff0e6', '#b0b4e0'], neigeA: 2.1, grain: 1.4, brume: '#ffe0cc', voile: .45, pied: .07 })],
     [.35, c => terrain(c, { h: monts(.69, [[.63, .385, 11, .5], [.9, .47, 10, .3], [.22, .5, 12, .36], [-.08, .53, 10, .3]], 19), hz: .69, z0: 2.5, z1: 20, clair: ['#c4a0bc', '#c49ca8'], ombre: ['#414a84', '#6a6c9c'], neige: ['#f8e4dc', '#98a0d4'], neigeA: 1.9, grain: 2.6, brume: '#eccac4', voile: .2, pied: .085 })],
     [.6, c => collines(c, [[-.1, .665], [.18, .69], [.45, .72], [.75, .68], [1.1, .7]], ['#52689a', '#44608c'], '#d8c0c4', .77)],
     [.6, c => collines(c, [[-.1, .735], [.3, .765], [.6, .745], [.85, .775], [1.1, .735]], ['#38567c', '#2a4668'], '#8ca0c0', .86)],
     [.5, c => collines(c, [[-.1, .8], [.25, .815], [.55, .87], [1.1, .885]], ['#203a5a', '#122440'], 0, 1)]], .14);

  const loin = c => terrain(c, { h: monts(.668, [[.02, .54, 24, .34], [.4, .525, 26, .28], [.68, .505, 25, .32], [1.02, .55, 23, .3]], 47, .9), hz: .668, z0: 5, z1: 36, clair: ['#e8a0b4', '#f4aca8'], ombre: ['#a466a8', '#c27ca8'], brume: '#ffb8a4', voile: .4, pied: .06 });
  const grandMont = c => terrain(c, { h: monts(.668, [[.29, .385, 12, .5], [.53, .5, 11, .28], [.02, .52, 10.5, .3], [.74, .6, 9, .24]], 29), hz: .668, z0: 2.5, z1: 20, clair: ['#d4789c', '#b86498'], ombre: ['#492a74', '#6c3c84'], neige: ['#ffdcc8', '#a878b8'], neigeA: 2.1, grain: 2.2, brume: '#f4a0a4', voile: .18, pied: .06 });
  const bords = c => collines(c, [[-.1, .618], [.14, .646], [.4, .656], [.66, .634], [.82, .645], [1.1, .61]], ['#4e2c74', '#3c2060'], '#d87c98', .668);
  const LAC = scene('Le lac au couchant', 'Nouveau : montagnes en relief, reflet sans traits', 67,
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
  const MER = scene('La mer sous la lune', 'Nouveau : on est sous la tente, plus d’écume', 71,
    c => { ciel(c, [[0, '#0c1c4a'], [.26, '#1f477e'], [.44, '#4c84bc'], [.57, '#a8d4e8'], [.62, '#fbe4cc'], [1, '#fbe4cc']]); lune(c, W * .42, H * .25, W * .05);
      nuee(c, W * .16, H * .47, W * .8, H * .09, '#8cb8dc', .55, 11, ['#e0f0ff', 8]); nuee(c, W * .9, H * .545, W * .75, H * .065, '#c8e4f0', .65, 15); voile(c, W * .36, H * .33, W * .45, '#7ca4d4', .3); },
    [[.6, c => {
        /* un cap d'un seul côté : il descend dans la mer */
        c.beginPath(); c.moveTo(-9, H * .545); c.bezierCurveTo(W * .12, H * .548, W * .16, H * .588, W * .27, H * .59); c.bezierCurveTo(W * .37, H * .592, W * .4, H * .612, W * .52, H * .617); c.lineTo(-9, H * .619); c.closePath(); c.fillStyle = degr(c, H * .545, H * .619, '#2c5890', '#5284b4'); c.fill(); }],
     miroir(.617, { etire: 1.15, amp: 6, f1: 9, f2: 17, v: .8, force: .45, ride: '#dce8ff', teinte: ['#2c4474', '#0e1a40'], eclats: [.42, '#eef4ff', 55] }),
     [.5, c => { rive(c, 0); c.fillStyle = degr(c, H * .66, H, '#8c84a0', '#2c2848'); c.fill();
        c.save(); rive(c, 0); c.clip(); const r = de(53); for (let i = 0; i < 900; i++) { const y = H * (.66 + .34 * r()); c.fillStyle = r() < .5 ? 'rgba(255,230,214,.16)' : 'rgba(20,16,44,.18)'; c.fillRect(r() * W, y, 1.4 * u, 1.1 * u); }
        c.filter = `blur(${5 * u}px)`; rive(c, 0); c.strokeStyle = 'rgba(40,40,80,.55)'; c.lineWidth = 16 * u; c.stroke(); c.restore(); }],
     /* on regarde depuis la tente : l'ouverture en pointe, les pans roulés, la bande tissée, les cordes */
     [.4, c => { const trait = (w, col) => { c.strokeStyle = col; c.lineWidth = w * u; c.stroke(); };
        for (const s of [1, -1]) { c.save(); if (s < 0) { c.translate(W, 0); c.scale(-1, 1); }
          const toile_ = () => { c.beginPath(); c.moveTo(-9, -9); c.lineTo(W * .5 + 1, -9); c.lineTo(W * .5 + 1, H * .045); c.bezierCurveTo(W * .36, H * .19, W * .17, H * .36, W * .035, H * .58); c.lineTo(W * .012, H * .9); c.lineTo(-9, H * .93); c.closePath(); };
          toile_(); c.fillStyle = lin(c, 0, 0, W * .3, H * .3, [[0, '#120c24'], [1, '#3a2444']]); c.fill(); c.save(); toile_(); c.clip();
          /* les coutures suivent la toile tendue depuis le sommet */
          c.filter = `blur(${2 * u}px)`; for (const [x, y] of [[-.02, .14], [-.02, .3], [-.02, .48]]) { c.beginPath(); c.moveTo(W * .5, H * .012); c.quadraticCurveTo(W * .22, H * (y * .5), W * x, H * y); trait(7, 'rgba(6,2,18,.55)'); c.beginPath(); c.moveTo(W * .5, H * .024); c.quadraticCurveTo(W * .23, H * (y * .5 + .02), W * x, H * (y + .022)); trait(3, 'rgba(190,140,170,.22)'); } c.filter = 'none'; c.restore();
          /* le bord de l'ouverture : une bande tissée, rouge, à petits losanges */
          const bord = () => { c.beginPath(); c.moveTo(W * .5, H * .045); c.bezierCurveTo(W * .36, H * .19, W * .17, H * .36, W * .035, H * .58); c.lineTo(W * .012, H * .9); };
          c.save(); c.lineCap = 'round'; bord(); trait(14, '#6c2838'); bord(); c.setLineDash([u, 8 * u]); trait(4, 'rgba(232,184,120,.75)'); c.setLineDash([]); c.translate(8 * u, 4 * u); bord(); trait(1.6, 'rgba(255,208,150,.7)'); c.restore();
          /* le pan relevé : un rouleau de toile le long du côté, noué deux fois */
          c.lineCap = 'round'; c.beginPath(); c.moveTo(W * .085, H * .52); c.bezierCurveTo(W * .045, H * .6, W * .06, H * .7, W * .045, H * .86); trait(17, '#4c2e50'); c.save(); c.translate(4 * u, -u); c.beginPath(); c.moveTo(W * .085, H * .53); c.bezierCurveTo(W * .045, H * .6, W * .06, H * .7, W * .045, H * .855); trait(4, 'rgba(226,170,150,.45)'); c.restore();
          for (const [x, y] of [[.064, .6], [.052, .76]]) { c.beginPath(); c.moveTo(W * x - 12 * u, H * y - 3 * u); c.lineTo(W * x + 11 * u, H * y + 3 * u); trait(4, '#d8a868'); c.beginPath(); c.moveTo(W * x + 8 * u, H * y + 3 * u); c.quadraticCurveTo(W * x + 16 * u, H * y + 14 * u, W * x + 12 * u, H * y + 26 * u); trait(2, '#d8a868'); }
          c.restore(); }
        /* le mât au sommet */
        c.beginPath(); c.moveTo(W * .5, -9); c.lineTo(W * .5, H * .05); trait(6, '#8c5c3c'); c.beginPath(); c.arc(W * .5, H * .05, 5 * u, 0, TAU); c.fillStyle = '#e8b878'; c.fill(); }]], .4,
    t => { /* l'écume : une frange en dentelle, faite de petites bulles, qui avance et se retire */
      const bords = [[W, .668, W * .7, .678, W * .96, .72, W * .58, .742], [W * .58, .742, W * .2, .764, W * .56, .8, -20, .86]];
      for (const [d, a, p] of [[0, 1, 0], [-14, .55, 1.6]]) { const av = Math.sin(t * .7 + p) * 7 * u + d * u, force = a * (.75 + .25 * Math.cos(t * .7 + p));
        rive(g, av); g.strokeStyle = `rgba(255,244,236,${force * .75})`; g.lineWidth = (d ? 1.4 : 2.6) * u; g.stroke();
        if (!d) { rive(g, av + 5 * u); g.strokeStyle = `rgba(255,236,230,${force * .2})`; g.lineWidth = 11 * u; g.stroke(); }
        const r = de(97 - d); for (let i = 0; i < 260; i++) { const [x0, y0, x1, y1, x2, y2, x3, y3] = bords[i & 1], q = r(), m = 1 - q, x = m * m * m * x0 + 3 * m * m * q * x1 + 3 * m * q * q * x2 + q * q * q * x3, y = H * (m * m * m * y0 + 3 * m * m * q * y1 + 3 * m * q * q * y2 + q * q * q * y3) + av + r() ** 2 * (d ? 7 : 16) * u; g.fillStyle = `rgba(255,246,240,${force * (.25 + .6 * r()) * (.6 + .4 * Math.sin(t * 2 + i))})`; g.beginPath(); g.ellipse(x, y, (.8 + 2.4 * r()) * u, (.5 + 1.1 * r()) * u, 0, 0, TAU); g.fill(); } } });

  const DUNES = scene('Les grandes dunes', 'Nouveau : cinq dunes toutes différentes, sable au vent', 73,
    c => { ciel(c, [[0, '#453a70'], [.22, '#76568a'], [.4, '#bc6c88'], [.53, '#ec7078'], [.6, '#ffa47c'], [1, '#ffa47c']]); halo(c, W * .9, H * .52, W, '#ffcc88', .75); soleil(c, W * .84, H * .485, W * .04, .6); nuee(c, W * .1, H * .42, W * .7, H * .055, '#90608c', .5, 23); voile(c, W * .66, H * .36, W * .6, '#f09a9c', .3); },
    [[1.6, c => terrain(c, { h: monts(.585, [[.1, .535, 30, .34], [.4, .555, 32, .26], [.98, .545, 29, .28]], 61, .8), hz: .585, z0: 8, z1: 40, clair: ['#d87890', '#e88888'], ombre: ['#9c5c94', '#b86c90'], brume: '#ff9c80', voile: .45, pied: .03 })],
     /* au milieu : une longue dune et deux petites pointes, toutes différentes */
     [1.3, c => duneV(c, { S: [.73, .575], G: [-.15, .655], cg: [.42, .642], D: [1.15, .645], cd: [.86, .618], A: [[.68, .6], [.82, .62], [.72, .68]], clair: ['#f4947c', '#d87478'], ombre: ['#8c5080', '#a46484'], brume: '#f88c7c', bas: .685 })],
     [.9, c => duneV(c, { S: [.4, .622], G: [-.3, .7], cg: [.2, .675], D: [.62, .69], cd: [.45, .655], A: [[.42, .638], [.35, .655], [.43, .7]], clair: ['#ffa478', '#e07874'], ombre: ['#804878', '#9c5c80'], brume: '#f4847c', bas: .71 })],
     /* la grande : haute, son arête ondule jusqu'à nos pieds */
     [.4, c => duneV(c, { S: [.24, .5], G: [-.6, .72], cg: [.04, .66], D: [1.05, .79], cd: [.4, .69], A: [[.17, .575], [.52, .62], [.3, .8]], clair: ['#ffb474', '#e4645c'], ombre: ['#6c3c74', '#a45478'], rides: 60, graine: 3, brume: '#f07c74', bas: .81 })],
     [.4, c => duneV(c, { S: [.84, .7], G: [-.4, .93], cg: [.55, .8], D: [1.5, .86], cd: [.95, .735], A: [[.74, .745], [.98, .79], [.62, .9]], cote: -1, clair: ['#f89870', '#b85470'], ombre: ['#58346c', '#7c4474'], rides: 40, graine: 8, brume: '#e06c74', bas: .9 })],
     [.6, c => duneV(c, { S: [.2, .855], G: [-.5, .93], cg: [-.02, .9], D: [1.3, 1.02], cd: [.62, .875], A: [[.34, .9], [-.02, .93], [.2, 1.05]], clair: ['#d86c6c', '#8c3c68'], ombre: ['#3c2458', '#54306c'], rides: 34, graine: 15, bas: 1.05 })]], .34,
    t => { eclat(W * .36, H * .24, 15 * u * (1 + .12 * Math.sin(t * 1.3)), .95);
      /* le vent arrache un peu de sable aux crêtes */
      const r = de(29); for (const [sx, sy, sens] of [[.24, .5, 1], [.73, .575, 1], [.84, .7, -1]]) for (let i = 0; i < 46; i++) { const q = (r() + t * (.12 + .1 * r())) % 1, v = r(); g.fillStyle = `rgba(255,214,170,${.55 * (1 - q) * Math.min(1, q * 8)})`; g.beginPath(); g.ellipse(W * sx + sens * q * W * .16, H * sy + (q * q * 26 + (v - .5) * 14 * q - 3 * Math.sin(q * 3)) * u, (1 + 4 * q * v) * u, .7 * u, sens * .15, 0, TAU); g.fill(); } });

  /* venu de la page des nuages : le matin qu'il aime, avec le vrai reflet */
  const MATIN = scene('Le matin sur la mer', 'Nouveau : le soleil se reflète comme sur une vraie eau', 9,
    c => { ciel(c, [[0, '#2d4a86'], [.34, '#5c74ae'], [.56, '#d795a4'], [.7, '#ffd4a2'], [1, '#ffd4a2']]); halo(c, W * .2, H * .7, W * .9, '#ffe0a8', .7); },
    [[.6, c => soleil(c, W * .22, H * .625, W * .075)],
     [.8, c => nuee(c, W * .82, H * .66, W * .95, H * .169, '#f4a0a4', .98, 5, ['#ffdcc0', -9]), .004, 10],
     [.8, c => nuee(c, W * .06, H * .69, W * .7, H * .098, '#d99ab4', .88, 41, ['#ffdcc0', -9]), .003, 14],
     [.8, c => nuee(c, W * .98, H * .7, W * .6, H * .085, '#a983ac', .93, 9, ['#ffdcc0', -9]), .005, 8],
     [.8, c => voile(c, W * .34, H * .48, W * .55, '#ffc9c0', .35), .003, 16],
     miroir(.7, { etire: 1.15, amp: 5, f1: 7, f2: 13, v: 1, force: .5, ride: '#ffd9c0', teinte: ['#5a4a84', '#1c2250'], eclats: [.22, '#ffe6b0', 18], chemin: [.22, .075] })], .3);

