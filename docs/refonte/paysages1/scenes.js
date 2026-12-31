  /* tour 4 : des lieux qui émerveillent. Les crêtes traversent l'écran, rien ne se rejoint au milieu, pas de sapins */
  const MONTS = scene('Les montagnes', 'Les sommets au lever du soleil', 61,
    c => { ciel(c, [[0, '#274a8c'], [.24, '#5c83c0'], [.42, '#c9a9c8'], [.54, '#ffd2b4'], [.7, '#ffe8cc'], [1, '#ffe8cc']]); halo(c, W * .02, H * .44, W * 1.1, '#ffdcae', .7);
      voile(c, W * .72, H * .2, W * .6, '#b9c8ee', .4); voile(c, W * .2, H * .32, W * .5, '#f4c4c8', .4); },
    [[.9, c => relief(c, [[-.2, .56], [.02, .47], [.14, .51], [.33, .43], [.47, .5], [.6, .46], [.78, .52], [.94, .42], [1.2, .55]], { pied: .62, roc: ['#8f8fc4', '#a9a8d0'], neige: ['#ffe4d6', '#d8c8e0'], ombre: 'rgba(86,92,160,.45)', brume: '#ffe0cc', graine: 11, rude: .28 })],
     [.4, c => relief(c, [[-.2, .66], [.04, .55], [.17, .585], [.36, .49], [.44, .485], [.62, .335], [.7, .41], [.74, .405], [.8, .49], [.9, .455], [.97, .5], [1.25, .66]], { pied: .71, calotte: .13, roc: ['#56629c', '#44598c'], neige: ['#fff0e2', '#bcc2e4'], ombre: 'rgba(34,40,100,.55)', brume: '#e8c8c4', graine: 23 })],
     [.6, c => collines(c, [[-.1, .66], [.18, .685], [.45, .72], [.75, .675], [1.1, .7]], ['#52689a', '#44608c'], '#d8c0c4', .77)],
     [.6, c => collines(c, [[-.1, .735], [.3, .765], [.6, .745], [.85, .775], [1.1, .735]], ['#38567c', '#2a4668'], '#8ca0c0', .86)],
     [.5, c => collines(c, [[-.1, .8], [.25, .815], [.55, .87], [1.1, .885]], ['#203a5a', '#122440'], 0, 1)]], .14);

  const loin = c => relief(c, [[-.3, .6], [-.02, .555], [.16, .585], [.34, .54], [.52, .575], [.7, .515], [.86, .57], [.98, .55], [1.3, .62]], { pied: .655, roc: ['#a868a8', '#cc80a4'], neige: ['#ffd4d0', '#e8a8c4'], ombre: 'rgba(112,56,136,.3)', brume: '#ffb8a4', bm: .65, graine: 41, rude: .3 });
  const grandMont = c => relief(c, [[-.3, .65], [-.06, .55], [.08, .5], [.14, .495], [.29, .37], [.37, .455], [.46, .42], [.54, .5], [.62, .515], [.72, .6], [.84, .66], [1.3, .69]], { pied: .668, calotte: .1, roc: ['#6e4290', '#a45a9a'], neige: ['#ffdcc8', '#dc98c0'], ombre: 'rgba(52,24,100,.48)', brume: '#f4a0a4', bm: .7, graine: 37, rude: .4 });
  const bords = c => collines(c, [[-.1, .618], [.14, .646], [.4, .656], [.66, .634], [.82, .645], [1.1, .61]], ['#4e2c74', '#3c2060'], '#d87c98', .668);
  const LAC = scene('Le lac au couchant', 'La neige rose et son reflet', 67,
    c => { ciel(c, [[0, '#3a2470'], [.24, '#86368a'], [.42, '#e05c98'], [.56, '#fc9a92'], [.66, '#ffd0a4'], [1, '#ffd0a4']]); halo(c, W * .84, H * .6, W * .9, '#ffd8a0', .8); soleil(c, W * .82, H * .555, W * .045, .5);
      nuee(c, W * .98, H * .38, W * .8, H * .09, '#b05490', .6, 7, ['#ffb4b0', -8]); voile(c, W * .34, H * .24, W * .55, '#ff9cc0', .35); voile(c, W * .66, H * .47, W * .5, '#ffc0b0', .4); },
    [[1.6, c => loin(c)],
     [.5, c => grandMont(c)],
     [.4, c => bords(c)],
     [1.2, c => { const hz = H * .668; eau(c, hz, [[0, '#ffc0a4'], [.2, '#c4649c'], [.55, '#6a3888'], [1, '#261a58']], W * .82, '#ffe0c0');
        const [t, k] = toileN(); loin(k); grandMont(k); bords(k); c.save(); c.globalAlpha = .42; c.beginPath(); c.rect(0, hz, W, H); c.clip(); c.translate(0, hz * 2); c.scale(1, -1); c.drawImage(t, 0, 0); c.restore();
        voile(c, W * .28, hz + 3 * u, W * .8, '#ffc8c0', .5); voile(c, W * .72, H * .76, W * .5, '#ff9cb4', .25); }],
     [.5, c => { c.beginPath(); c.moveTo(-9, H * .79); c.bezierCurveTo(W * .35, H * .8, W * .1, H * .845, W * .5, H * .875); c.bezierCurveTo(W * .9, H * .9, W * .6, H * .935, W + 9, H * .95); c.lineTo(W + 9, H + 9); c.lineTo(-9, H + 9); c.closePath(); c.fillStyle = degr(c, H * .79, H, '#3c2060', '#140c30'); c.fill(); }]], .16);

  /* le bord de l'eau, décalé de dy pour l'écume */
  const rive = (c, dy) => { c.beginPath(); c.moveTo(W + 40, H * .668 + dy); c.bezierCurveTo(W * .7, H * .678 + dy, W * .96, H * .72 + dy, W * .58, H * .742 + dy); c.bezierCurveTo(W * .2, H * .764 + dy, W * .56, H * .8 + dy, -40, H * .86 + dy); c.lineTo(-40, H + 40); c.lineTo(W + 40, H + 40); c.closePath(); };
  const MER = scene('La mer sous la lune', 'Depuis la tente', 71,
    c => { ciel(c, [[0, '#0c1c4a'], [.26, '#1f477e'], [.44, '#4c84bc'], [.57, '#a8d4e8'], [.62, '#fbe4cc'], [1, '#fbe4cc']]); lune(c, W * .72, H * .27, W * .05);
      nuee(c, W * .16, H * .47, W * .8, H * .09, '#8cb8dc', .55, 11, ['#e0f0ff', 8]); nuee(c, W * .9, H * .545, W * .75, H * .065, '#c8e4f0', .65, 15); voile(c, W * .36, H * .33, W * .45, '#7ca4d4', .3); },
    [[.6, c => { eau(c, H * .615, [[0, '#fbe8d0'], [.1, '#d8c8d4'], [.35, '#6c88bc'], [.7, '#243c74'], [1, '#0e1a40']], W * .72, '#fff4e0');
        /* un cap d'un seul côté : il descend dans la mer */
        c.beginPath(); c.moveTo(-9, H * .545); c.bezierCurveTo(W * .12, H * .548, W * .16, H * .588, W * .27, H * .59); c.bezierCurveTo(W * .37, H * .592, W * .4, H * .612, W * .52, H * .617); c.lineTo(-9, H * .619); c.closePath(); c.fillStyle = degr(c, H * .545, H * .619, '#2c5890', '#5284b4'); c.fill(); }],
     [.5, c => { rive(c, 0); c.fillStyle = degr(c, H * .66, H, '#8c84a0', '#2c2848'); c.fill();
        c.save(); rive(c, 0); c.clip(); const r = de(53); for (let i = 0; i < 900; i++) { const y = H * (.66 + .34 * r()); c.fillStyle = r() < .5 ? 'rgba(255,230,214,.16)' : 'rgba(20,16,44,.18)'; c.fillRect(r() * W, y, 1.4 * u, 1.1 * u); }
        c.filter = `blur(${5 * u}px)`; rive(c, 0); c.strokeStyle = 'rgba(40,40,80,.55)'; c.lineWidth = 16 * u; c.stroke(); c.restore(); }],
     /* l'ouverture : presque rien, deux pans de toile dans les coins du haut */
     [.6, c => { for (const s of [1, -1]) { c.save(); if (s < 0) { c.translate(W, 0); c.scale(-1, 1); } c.beginPath(); c.moveTo(-9, -9); c.lineTo(W * .4, -9); c.quadraticCurveTo(W * .24, H * .13, W * .035, H * .235); c.quadraticCurveTo(W * .09, H * .27, -9, H * .36); c.closePath(); c.fillStyle = degr(c, 0, H * .6, '#141030', '#2a2250'); c.fill(); c.strokeStyle = 'rgba(232,206,150,.55)'; c.lineWidth = 1.6 * u; c.beginPath(); c.moveTo(W * .4, -2); c.quadraticCurveTo(W * .24, H * .13, W * .035, H * .235); c.quadraticCurveTo(W * .09, H * .27, -2, H * .36); c.stroke(); c.restore(); } }]], .4,
    t => { for (const [d, a, v, p] of [[0, .85, .7, 0], [-13, .35, .7, 1.6]]) { const av = Math.sin(t * v + p) * 6 * u + d * u; rive(g, av); g.save(); g.strokeStyle = `rgba(255,244,234,${a * (.75 + .25 * Math.cos(t * v + p))})`; g.lineWidth = (d ? 1.6 : 2.8) * u; g.lineCap = 'round'; g.setLineDash(d ? [22 * u, 9 * u, 6 * u, 12 * u] : []); g.stroke(); g.restore(); } });

  const DUNES = scene('Les grandes dunes', 'Le désert jusqu’à l’horizon', 73,
    c => { ciel(c, [[0, '#453a70'], [.24, '#76568a'], [.44, '#bc6c88'], [.6, '#ec7078'], [.7, '#ffa47c'], [1, '#ffa47c']]); halo(c, W * .92, H * .62, W, '#ffb474', .7); nuee(c, W * .1, H * .5, W * .7, H * .055, '#90608c', .5, 23); voile(c, W * .74, H * .46, W * .6, '#f09a9c', .3); },
    [[1.6, c => collines(c, [[-.1, .628], [.2, .612], [.48, .634], [.8, .622], [1.1, .63]], ['#c2708a', '#a86488'], '#f08c7c', .69)],
     [1, c => grande(c, .78, .605, .3, .68, 1.5, .73, .76, ['#d8787a', '#b06080'], ['#80588a', '#946090'])],
     [.5, c => grande(c, .2, .65, -.45, .74, 1.05, .8, .86, ['#ff8a5c', '#b85c7c'], ['#4c4478', '#68548c'])],
     [.5, c => grande(c, .86, .8, -.5, .885, 1.5, .92, 1.05, ['#f0806c', '#8c4874'], ['#3c3466', '#544480'])]], .34,
    t => eclat(W * .36, H * .29, 15 * u * (1 + .12 * Math.sin(t * 1.3)), .95));

