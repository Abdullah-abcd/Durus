  /* tour 4 : des lieux qui émerveillent. Les crêtes traversent l'écran, rien ne se rejoint au milieu, pas de sapins */
  const MONTS = scene('Les montagnes', 'Les sommets au lever du soleil', 61,
    c => { ciel(c, [[0, '#274a8c'], [.24, '#5c83c0'], [.42, '#c9a9c8'], [.54, '#ffd2b4'], [.7, '#ffe8cc'], [1, '#ffe8cc']]); halo(c, W * .02, H * .44, W * 1.1, '#ffdcae', .7);
      voile(c, W * .72, H * .2, W * .6, '#b9c8ee', .4); voile(c, W * .2, H * .32, W * .5, '#f4c4c8', .4); },
    [[.9, c => relief(c, [[-.2, .56], [.02, .47], [.14, .51], [.33, .43], [.47, .5], [.6, .46], [.78, .52], [.94, .42], [1.2, .55]], { pied: .62, roc: ['#8f8fc4', '#a9a8d0'], neige: ['#ffe4d6', '#d8c8e0'], ombre: 'rgba(86,92,160,.45)', brume: '#ffe0cc', graine: 11, rude: .28 })],
     [.4, c => relief(c, [[-.2, .66], [.04, .55], [.17, .585], [.62, .335], [.8, .49], [.9, .455], [1.25, .66]], { pied: .71, roc: ['#56629c', '#44598c'], neige: ['#fff0e2', '#bcc2e4'], ombre: 'rgba(34,40,100,.55)', brume: '#e8c8c4', graine: 23 })],
     [.6, c => collines(c, [[-.1, .66], [.18, .685], [.45, .72], [.75, .675], [1.1, .7]], ['#52689a', '#44608c'], '#d8c0c4', .77)],
     [.6, c => collines(c, [[-.1, .735], [.3, .765], [.6, .745], [.85, .775], [1.1, .735]], ['#38567c', '#2a4668'], '#8ca0c0', .86)],
     [.5, c => { collines(c, [[-.1, .8], [.25, .815], [.55, .87], [1.1, .885]], ['#203a5a', '#122440'], 0, 1);
        const f = () => { c.beginPath(); c.moveTo(W * .66, H * .862); c.bezierCurveTo(W * .5, H * .885, W * .92, H * .905, W * .6, H * .94); c.bezierCurveTo(W * .35, H * .965, W * .4, H * .985, W * .28, H + 9); c.lineTo(W * .78, H + 9); c.bezierCurveTo(W * .7, H * .97, W * 1.0, H * .93, W * .78, H * .905); c.bezierCurveTo(W * .62, H * .885, W * .72, H * .87, W * .69, H * .862); c.closePath(); }; f(); c.fillStyle = degr(c, H * .86, H, '#f4c8bc', '#5c6ca8'); c.fill(); }]], .14);

  const rives = c => { relief(c, [[-.3, .66], [-.04, .53], [.27, .385], [.46, .53], [.6, .5], [.8, .585], [.94, .545], [1.25, .64]], { pied: .665, roc: ['#7a4a94', '#a85c9c'], neige: ['#ffd8c8', '#e09cc0'], ombre: 'rgba(62,28,108,.5)', brume: '#f8a8a0', bm: .7, graine: 37 });
    collines(c, [[-.1, .622], [.16, .648], [.42, .655], [.68, .628], [.88, .64], [1.1, .618]], ['#5c3480', '#48286c'], '#d87c98', .668); };
  const LAC = scene('Le lac au couchant', 'La neige rose et son reflet', 67,
    c => { ciel(c, [[0, '#3a2470'], [.24, '#86368a'], [.42, '#e05c98'], [.56, '#fc9a92'], [.66, '#ffd0a4'], [1, '#ffd0a4']]); halo(c, W * .84, H * .6, W * .9, '#ffd8a0', .8); soleil(c, W * .82, H * .555, W * .045, .5);
      nuee(c, W * .98, H * .38, W * .8, H * .09, '#b05490', .6, 7, ['#ffb4b0', -8]); voile(c, W * .34, H * .24, W * .55, '#ff9cc0', .35); voile(c, W * .66, H * .47, W * .5, '#ffc0b0', .4); },
    [[.5, c => rives(c)],
     [1.2, c => { const hz = H * .668; eau(c, hz, [[0, '#ffc0a4'], [.2, '#c4649c'], [.55, '#6a3888'], [1, '#261a58']], W * .82, '#ffe0c0');
        const [t, k] = toileN(); rives(k); c.save(); c.globalAlpha = .42; c.beginPath(); c.rect(0, hz, W, H); c.clip(); c.translate(0, hz * 2); c.scale(1, -1); c.drawImage(t, 0, 0); c.restore();
        voile(c, W * .28, hz + 3 * u, W * .8, '#ffc8c0', .5); voile(c, W * .72, H * .76, W * .5, '#ff9cb4', .25); }],
     [.5, c => { c.beginPath(); c.moveTo(-9, H * .79); c.bezierCurveTo(W * .35, H * .8, W * .1, H * .845, W * .5, H * .875); c.bezierCurveTo(W * .9, H * .9, W * .6, H * .935, W + 9, H * .95); c.lineTo(W + 9, H + 9); c.lineTo(-9, H + 9); c.closePath(); c.fillStyle = degr(c, H * .79, H, '#3c2060', '#140c30'); c.fill(); }]], .16);

  const MER = scene('La mer sous la lune', 'Depuis la fenêtre', 71,
    c => { ciel(c, [[0, '#0c1c4a'], [.26, '#1f477e'], [.44, '#4c84bc'], [.57, '#a8d4e8'], [.62, '#fbe4cc'], [1, '#fbe4cc']]); lune(c, W * .72, H * .27, W * .05);
      nuee(c, W * .16, H * .47, W * .8, H * .09, '#8cb8dc', .55, 11, ['#e0f0ff', 8]); nuee(c, W * .9, H * .545, W * .75, H * .065, '#c8e4f0', .65, 15); voile(c, W * .36, H * .33, W * .45, '#7ca4d4', .3); },
    [[.6, c => { eau(c, H * .615, [[0, '#fbe8d0'], [.1, '#d8c8d4'], [.35, '#6c88bc'], [.7, '#243c74'], [1, '#0e1a40']], W * .72, '#fff4e0');
        /* un cap d'un seul côté : il descend dans la mer */
        c.beginPath(); c.moveTo(-9, H * .545); c.bezierCurveTo(W * .12, H * .548, W * .16, H * .588, W * .27, H * .59); c.bezierCurveTo(W * .37, H * .592, W * .4, H * .612, W * .52, H * .617); c.lineTo(-9, H * .619); c.closePath(); c.fillStyle = degr(c, H * .545, H * .619, '#2c5890', '#5284b4'); c.fill(); }],
     [.5, c => { c.beginPath(); c.moveTo(W + 9, H * .665); c.bezierCurveTo(W * .66, H * .675, W * .98, H * .71, W * .52, H * .728); c.bezierCurveTo(W * .18, H * .742, W * .66, H * .77, W * .1, H * .82); c.lineTo(-9, H * .84); c.lineTo(-9, H + 9); c.lineTo(W + 9, H + 9); c.closePath(); c.fillStyle = degr(c, H * .67, H * .82, '#34508c', '#111c44'); c.fill();
        c.strokeStyle = 'rgba(255,240,224,.55)'; c.lineWidth = 2 * u; c.beginPath(); c.moveTo(W + 9, H * .665); c.bezierCurveTo(W * .66, H * .675, W * .98, H * .71, W * .52, H * .728); c.bezierCurveTo(W * .18, H * .742, W * .66, H * .77, W * .1, H * .82); c.stroke(); }],
     /* la fenêtre de l'application : un arc pointu, un double filet doré, un rebord */
     [.3, c => { const x0 = W * .07, x1 = W * .93, hautF = H * .095, bas = H * .795, m = W / 2, l = x1 - x0;
        const arc = d => { c.moveTo(x0 - d, bas); c.lineTo(x0 - d, hautF + l * .46); c.bezierCurveTo(x0 - d, hautF + l * .2 - d, m - l * .16, hautF + l * .1 - d, m, hautF - d * 1.6); c.bezierCurveTo(m + l * .16, hautF + l * .1 - d, x1 + d, hautF + l * .2 - d, x1 + d, hautF + l * .46); c.lineTo(x1 + d, bas); };
        const mur = () => { c.beginPath(); c.rect(-9, -9, W + 18, H + 18); arc(0); c.closePath(); };
        mur(); c.fillStyle = degr(c, 0, H, '#0a2030', '#123244'); c.fill('evenodd');
        c.save(); mur(); c.clip('evenodd'); halo(c, m, bas, W * .8, '#5ca0b4', .28); c.restore();
        c.strokeStyle = '#d8ca9c'; c.lineWidth = 3 * u; c.beginPath(); arc(0); c.stroke(); c.strokeStyle = 'rgba(216,202,156,.45)'; c.lineWidth = 1.2 * u; c.beginPath(); arc(W * .03); c.stroke();
        c.fillStyle = degr(c, bas, bas + 14 * u, '#4c7078', '#1c3c48'); c.fillRect(0, bas, W, 14 * u); }]], .4);

  const DUNES = scene('Les grandes dunes', 'Le désert jusqu’à l’horizon', 73,
    c => { ciel(c, [[0, '#453a70'], [.24, '#76568a'], [.44, '#bc6c88'], [.6, '#ec7078'], [.7, '#ffa47c'], [1, '#ffa47c']]); halo(c, W * .92, H * .62, W, '#ffb474', .7); nuee(c, W * .1, H * .5, W * .7, H * .055, '#90608c', .5, 23); },
    [[1.4, c => { collines(c, [[-.1, .615], [.12, .6], [.3, .622], [.55, .592], [.72, .62], [.9, .605], [1.1, .618]], ['#c2708a', '#a86488'], '#f08c7c', .66); }],
     [1, c => { grande(c, .72, .625, .2, .69, 1.35, .7, .75, ['#d8787a', '#b06080'], ['#80588a', '#946090']); grande(c, .2, .632, -.35, .68, .75, .72, .75, ['#d8787a', '#b06080'], ['#80588a', '#946090']); }],
     [.6, c => { grande(c, .47, .66, -.2, .735, 1.3, .775, .82, ['#ee8470', '#ae5c7e'], ['#6a5086', '#7c588a']); }],
     [.4, c => grande(c, .24, .68, -.3, .775, 1.25, .9, .92, ['#ff8a5c', '#b85c7c'], ['#4c4478', '#68548c'])],
     [.4, c => grande(c, .8, .745, -.25, .9, 1.45, .85, .99, ['#ff9460', '#c06078'], ['#4e447a', '#6c5890'])],
     [.5, c => grande(c, .4, .85, -.3, .95, 1.4, 1.02, 1.08, ['#e8786c', '#7c3c6c'], ['#342c5c', '#4c3c74'])]], .34,
    t => eclat(W * .36, H * .29, 15 * u * (1 + .12 * Math.sin(t * 1.3)), .95));

