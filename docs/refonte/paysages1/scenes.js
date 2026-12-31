  /* tour 3 : de grands paysages seulement, des nuages fondus dans le ciel */
  const MONTS = scene('Les montagnes', 'La brume du matin, les sapins au loin', 61,
    c => { ciel(c, [[0, '#4f98d6'], [.26, '#93c6ea'], [.45, '#e6f3fb'], [.6, '#d4eaf6'], [1, '#d4eaf6']]);
      nuee(c, W * .9, H * .345, W * .75, H * .075, '#ffffff', .75, 5); nuee(c, W * .06, H * .385, W * .7, H * .05, '#ffffff', .6, 9); voile(c, W * .28, H * .27, W * .5, '#ffffff', .3); },
    [[1.2, c => chaine(c, [[-.1, .5], [.14, .455], [.3, .49], [.55, .425], [.74, .475], [.92, .445], [1.1, .48]], .56, '#a9cfe9', '#bcdcf0', '#e4f2fa')],
     [.8, c => chaine(c, [[-.1, .515], [.2, .545], [.42, .49], [.63, .552], [.84, .51], [1.1, .535]], .615, '#7fb0d8', '#9cc6e4', '#d8ecf7', .9, '#6a9cca55')],
     [.6, c => chaine(c, [[-.1, .565], [.12, .545], [.36, .62], [.6, .6], [.8, .555], [1.1, .6]], .68, '#5e93c0', '#7fafd4', '#cbe4f2')],
     [.7, c => { sapins(c, [[0, .655], [.3, .69], [.65, .715], [1, .66]], 10, 26, ['#46769f', '#5b8db4'], .75, 4); c.fillStyle = lin(c, 0, H * .66, 0, H * .84, [[0, rgba('#b9d8ea', 0)], [.5, rgba('#b9d8ea', .8)], [1, rgba('#b9d8ea', 0)]]); c.fillRect(0, H * .66, W, H * .18); }],
     [.5, c => { sapins(c, [[0, .735], [.4, .79], [.62, .8], [1, .74]], 16, 42, ['#27506f', '#38688a'], .84, 8); c.fillStyle = lin(c, 0, H * .75, 0, H * .93, [[0, rgba('#8fbad4', 0)], [.5, rgba('#8fbad4', .55)], [1, rgba('#8fbad4', 0)]]); c.fillRect(0, H * .75, W, H * .18); }],
     [.3, c => sapins(c, [[0, .84], [.22, .89], [.5, .945], [.78, .9], [1, .835]], 26, 92, ['#12304a', '#0a1c30'], 1, 12)]], 0);

  const soir = c => { const hz = H * .66;
    chaine(c, [[-.1, .6], [.12, .575], [.28, .6], [.47, .485], [.53, .505], [.58, .495], [.76, .6], [1.1, .63]], .66, '#a8488c', '#c4609a', '#f09a9a', .85, '#7a2c7655');
    chaine(c, [[-.1, .55], [.1, .595], [.24, .63], [.4, .655]], .668, '#7a3478', '#8c4084', '#d0789a', .6);
    chaine(c, [[.58, .66], [.76, .625], [.9, .575], [1.1, .555]], .668, '#863a7a', '#96488a', '#d87c98', .6);
    return hz; };
  const LAC = scene('Le lac au couchant', 'La montagne et son reflet', 67,
    c => { ciel(c, [[0, '#4a2470'], [.24, '#9c3686'], [.42, '#e65a98'], [.56, '#fc9a92'], [.66, '#ffc8a0'], [1, '#ffc8a0']]);
      const x = W * .76, y = H * .575; halo(c, x, y, W * .9, '#ffd0a0', .65); for (const [r, a] of [[.34, .07], [.25, .09], [.17, .12]]) { c.fillStyle = rgba('#ffe0b0', a); c.beginPath(); c.arc(x, y, W * r, 0, TAU); c.fill(); }
      c.fillStyle = '#fff6e0'; c.beginPath(); c.arc(x, y, W * .045, 0, TAU); c.fill();
      nuee(c, W * .02, H * .4, W * .85, H * .12, '#ffa0b8', .5, 7); voile(c, W * .42, H * .31, W * .42, '#ff9cc0', .35); voile(c, W * .8, H * .345, W * .3, '#ff9cc0', .28); },
    [[.8, c => soir(c)],
     [1.4, c => { const hz = H * .668; eau(c, hz, [[0, '#f4a0a0'], [.2, '#b05a94'], [.55, '#6a3480'], [1, '#2c1c5c']], W * .76, '#ffe0c0');
        const [t, k] = toileN(); soir(k); c.save(); c.globalAlpha = .3; c.beginPath(); c.rect(0, hz, W, H); c.clip(); c.translate(0, hz * 2); c.scale(1, -1); c.drawImage(t, 0, 0); c.restore();
        voile(c, W * .3, hz + 2 * u, W * .9, '#ffc0c0', .45); }],
     [.6, c => sapins(c, [[0, .83], [.3, .885], [.6, .91], [1, .84]], 14, 46, ['#3a2466', '#2a1c54'], .95, 21)],
     [.3, c => sapins(c, [[0, .9], [.35, .95], [.7, .955], [1, .885]], 18, 62, ['#1e1442', '#140d30'], 1, 33)]], .16);

  const MER = scene('La mer sous la lune', 'Vue depuis la fenêtre', 71,
    c => { ciel(c, [[0, '#0c1c4a'], [.28, '#24508c'], [.46, '#5c92c8'], [.6, '#b4dcec'], [.66, '#fbe4cc'], [1, '#fbe4cc']]); lune(c, W * .28, H * .29, W * .045);
      nuee(c, W * .88, H * .49, W * .9, H * .11, '#a4cce8', .55, 11); nuee(c, W * .1, H * .555, W * .8, H * .085, '#d4ecf4', .65, 15); voile(c, W * .66, H * .36, W * .4, '#8cb4e0', .25); },
    [[.7, c => chaine(c, [[-.1, .645], [.1, .625], [.22, .64], [.4, .66]], .665, '#3a6ea8', '#4a82b8', '#a8cce0', .5)],
     [.6, c => { chaine(c, [[.5, .662], [.68, .63], [.78, .64], [.9, .6], [1.1, .625]], .666, '#2c5a94', '#3c6ea6', '#98c0dc', .5); eau(c, H * .665, [[0, '#fbe8d0'], [.1, '#e8cccc'], [.35, '#7c92c0'], [.7, '#2c4880'], [1, '#101c48']], W * .28, '#fff4e0'); }],
     [.6, c => { c.beginPath(); c.moveTo(W + 9, H * .75); c.bezierCurveTo(W * .7, H * .765, W * .95, H * .795, W * .55, H * .815); c.bezierCurveTo(W * .2, H * .835, W * .75, H * .86, W * .35, H * .9); c.lineTo(W * .2, H + 9); c.lineTo(W + 9, H + 9); c.closePath(); c.fillStyle = degr(c, H * .75, H, '#2c4478', '#0c1438'); c.fill(); }],
     [.3, c => { const f = () => { c.beginPath(); c.rect(-9, -9, W + 18, H + 18); arche(c, W * .045, W * .955, H * .025, H * .93); }; f(); c.fillStyle = degr(c, 0, H, '#0c0c24', '#171334'); c.fill('evenodd');
        c.strokeStyle = 'rgba(190,210,255,.28)'; c.lineWidth = 2 * u; c.beginPath(); arche(c, W * .045, W * .955, H * .025, H * .93); c.stroke(); }]], .4);

  const DUNES = scene('Les grandes dunes', 'Le crépuscule et la première étoile', 73,
    c => { ciel(c, [[0, '#453a70'], [.24, '#76568a'], [.44, '#bc6c88'], [.62, '#ec7078'], [1, '#ec7078']]); halo(c, W * .9, H * .66, W, '#ffa070', .6);
      nuee(c, W * .98, H * .42, W * .6, H * .07, '#76588c', .6, 17); nuee(c, W * .12, H * .54, W * .7, H * .065, '#90608c', .55, 23); },
    [[1.2, c => grande(c, .06, .6, -.3, .66, .7, .78, .8, ['#c4707c', '#a86084'], ['#6c5084', '#80568a'])],
     [.5, c => grande(c, .27, .605, -.2, .7, .9, .845, .86, ['#ff8a5c', '#b85c7c'], ['#4c4478', '#68548c'])],
     [.5, c => grande(c, .83, .645, -.1, .86, 1.3, .8, .9, ['#ff9460', '#c06078'], ['#544a7e', '#6c5890'])],
     [.6, c => grande(c, .46, .805, -.1, .9, 1.2, .99, 1.05, ['#f0806c', '#8c4874'], ['#423a6c', '#584880'])]], .34,
    t => eclat(W * .36, H * .29, 15 * u * (1 + .12 * Math.sin(t * 1.3)), .95));

