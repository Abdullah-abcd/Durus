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
  const disque = (c, x, y, r, col) => { const d = c.createRadialGradient(x, y, 0, x, y, r * 1.22); d.addColorStop(0, col); d.addColorStop(.7, col); d.addColorStop(.84, rgba(col, .82)); d.addColorStop(1, rgba(col, 0)); c.fillStyle = d; c.beginPath(); c.arc(x, y, r * 1.22, 0, TAU); c.fill(); };
  /* la lune : un rond net, petit, avec une lueur très légère. C'est ce qui la distingue du soleil */
  const luneR = (c, x, y, col, h) => { const r = S() * .042; halo(c, x, y, r * 6, h, .34); c.fillStyle = col; c.beginPath(); c.arc(x, y, r, 0, TAU); c.fill(); };
  const astre = (c, x, y, r, halo1, a = .7, col = '#fff3d0') => { halo(c, x, y, r * 8, halo1, a); halo(c, x, y, r * 3, col, .55); disque(c, x, y, r, col); };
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
    matin: { ciel: ['#2d4a86', '#5c74ae', '#a99ac0', '#e8aaa4', '#ffd4a2'], astre: { x: .4, dy: .05, r: .058, col: '#fff3d0', halo: '#ffe0a8', a: .7 }, clair: ['#f6c2b0', '#e8907c'], ombre: ['#b890b8', '#3c2c60'], brume: '#ffd4c4', lum: 'rgba(255,226,208,.5)', trait: '#ffd4cc', nuage: ['#b889b4', '#ffdcc0'], mont: ['#e6afaa', '#1e1c3e'], eau: ['#6a5a90', '#1c2250'], reflet: '#ffe6c8', force: 1, sable: ['#d8a0a0', '#3c2a58'], etoiles: .24, grain: '#ffe0c8' },
    jour: { ciel: ['#2f6fb8', '#4c90d0', '#7cb4e0', '#b4dcee', '#e4f4f4'], astre: { x: .68, dy: .3, r: .058, col: '#fffdf0', halo: '#fff4c8', a: .75 }, clair: ['#eccaa4', '#f2bc80'], ombre: ['#c89c98', '#8c5448'], brume: '#d8ecf4', lum: 'rgba(255,248,228,.6)', trait: '#ffffff', nuage: ['#e8f2fa', '#ffffff'], mont: ['#a4c4e0', '#1c3c5c'], eau: ['#48a4c0', '#0c4878'], reflet: '#ffffff', force: 1.1, sable: ['#f0dcb8', '#b48c68'], etoiles: 0, grain: '#ffffff' },
    couchant: { ciel: ['#2a2a62', '#5c4684', '#b4628c', '#f28c84', '#ffd0a0'], astre: { x: .66, dy: .07, r: .058, col: '#fff0cc', halo: '#ffd0a0', a: .8, doux: true }, clair: ['#f89c7c', '#d8646c'], ombre: ['#bc7090', '#42245c'], brume: '#ff9c80', lum: 'rgba(255,222,196,.55)', trait: '#ffb4a8', nuage: ['#90608c', '#ffc0a8'], mont: ['#e09898', '#1e1438'], eau: ['#6c4880', '#201848'], reflet: '#fff0c8', force: 1.8, sable: ['#b47c80', '#34204c'], etoiles: .22, grain: '#ffe0bc' },
    nuit: { ciel: ['#081230', '#122456', '#1d3770', '#2c4c86', '#3e6294'], astre: { x: .82, dy: .29, r: .058, col: '#fff2c0', halo: '#ffe08c', a: .85, lune: true }, clair: ['#8ca4c8', '#3c5488'], ombre: ['#546c9c', '#0c1434'], brume: '#9cb8d8', lum: 'rgba(255,232,170,.55)', trait: '#c8d4f0', nuage: ['#4c6ca8', '#ffeab0'], mont: ['#6c8cc0', '#060c22'], eau: ['#244074', '#08102c'], reflet: '#ffe79a', force: 1.9, sable: ['#6c7098', '#141834'], etoiles: .5, grain: '#cedeff' },
    aurore: { ciel: ['#040a20', '#0a1a3c', '#103054', '#1c5468', '#4c9490'], astre: { x: .8, dy: .4, r: .034, col: '#f4f8e8', halo: '#c8ffe8', a: .5, lune: true }, clair: ['#6cb4b0', '#24485c'], ombre: ['#2c5c74', '#060e20'], brume: '#70c4ac', lum: 'rgba(170,255,218,.5)', trait: '#a8e8d0', nuage: ['#2c6474', '#b4ffdc'], mont: ['#4c94a0', '#030a18'], eau: ['#14485c', '#040c20'], reflet: '#a8ffd8', force: 1.5, sable: ['#3c6870', '#08121f'], etoiles: .55, grain: '#c8ffe8', voiles: true } };
  const ciel5 = (c, P, hz) => { ciel(c, [...P.ciel.map((col, i) => [hz * [0, .36, .66, .86, 1][i], col]), [1, P.ciel[4]]]); };
  /* l'astre : soleil, ou une lune chaude qui brille et pose sa lumière sur le monde */
  const astreP = (c, P, hz, x = P.astre.x) => { const A = P.astre, X = W * x, Y = H * (hz - A.dy);
    if (A.lune) return luneR(c, X, Y, A.col, A.halo);
    const d = A.doux ? .6 : 1; halo(c, X, Y, W * .9, A.halo, .4 * d); astre(c, X, Y, S() * A.r, A.halo, A.a * d, A.col); };
  const cielP = (P, hz, x, o = {}) => c => { ciel5(c, P, hz); astreP(c, P, hz, x); traits(c, P.trait, o.traits || [[.24, hz - .3, .46, .34], [.4, hz - .285, .26, .24], [.82, hz - .2, .38, .28]]); };
  /* le même soleil partout, y compris sur les images approuvées */
  const soleilP = (c, x, y, col, lum, d = 1) => { halo(c, x, y, W * .9, lum, .4 * d); astre(c, x, y, S() * .058, lum, .75 * d, col); };
  /* la lumière de l'astre qui se répand sur ce qui est devant */
  const lueurP = (P, hz, x = P.astre.x) => ({ vivant: t => { g.save(); g.translate(W * x, H * (hz + .1)); g.scale(1, .7); halo(g, 0, 0, W * .75, P.astre.halo, (P.astre.lune ? .2 : .12) + .02 * Math.sin(t * .8)); g.restore(); } });
  /* les aurores : deux grands rubans simples et nets, au bord bas clair, qui ondulent lentement. Peints une fois à la taille de l'écran */
  const voiles = hz => { let imgs = null, cle = '';
    const peindre = () => { const [r, rx] = toileN(1, 256); rx.fillStyle = lin(rx, 0, 0, 0, 256, [[0, 'rgba(160,90,255,0)'], [.3, 'rgba(150,100,255,.2)'], [.6, 'rgba(60,200,200,.34)'], [.9, 'rgba(70,245,170,.78)'], [.975, 'rgba(225,255,235,.95)'], [1, 'rgba(120,255,190,0)']]); rx.fillRect(0, 0, 1, 256);
      return [[.34, .085, .2, .2, .9, 1], [.56, .06, 2.9, .17, .6, -1]].map(([y0, amp, ph, haut, a, sens]) => { const [c, x] = toileN(W, H * hz);
        for (let X = 0; X < Math.ceil(W); X++) { const q = X / W, base = H * hz * (y0 + amp * Math.sin(q * 5 + ph) + amp * .4 * Math.sin(q * 11 + ph * 2) - .06 * sens * (q - .5)), h = H * haut * (.8 + .2 * Math.sin(q * 7 + ph * 3)), plis = .72 + .28 * Math.sin(q * 17 + Math.sin(q * 6 + ph) * 2);
          x.globalAlpha = a * plis * Math.min(1, .35 + Math.min(q, 1 - q) * 4); x.drawImage(r, X, base - h, 1, h); }
        return c; }); };
    return { vivant: t => { const k = W + '-' + H; if (cle !== k) { imgs = peindre(); cle = k; } g.save(); g.globalCompositeOperation = 'screen';
      imgs.forEach((img, n) => { const pas = 3; g.globalAlpha = .88 + .12 * Math.sin(t * .5 + n * 2); for (let X = 0; X < img.width; X += pas) { const q = X / W; g.drawImage(img, X, 0, pas, img.height, X, (Math.sin(q * 6 + t * (.35 + .1 * n) + n) * 7 + Math.sin(q * 13 - t * .5) * 2.5) * u, pas, img.height); } });
      g.restore(); } }; };
  /* la nuit : un ciel rempli d'étoiles, une voie lactée à peine visible, l'étoile du Nord, et parfois une étoile filante */
  const firmament = hz => { let img = null, vives = [];
    const peindre = () => { const [c, x] = toileN(W, H * hz), r = de(97); for (let i = 0; i < 6; i++) r();
      x.save(); x.translate(W * .42, H * hz * .3); x.rotate(-.62); for (let i = 0; i < 26; i++) { const q = (i / 26 - .5) * W * 1.9; halo(x, q, (r() - .5) * 46 * u, (50 + 60 * r()) * u, i % 3 ? '#8ca8ff' : '#c8a8ff', .075); }
      for (let i = 0; i < 520; i++) { x.fillStyle = `rgba(226,234,255,${.15 + .5 * r() * r()})`; x.fillRect((r() - .5) * W * 1.8, (r() + r() + r() - 1.5) * 52 * u, (.5 + r()) * u, (.5 + r()) * u); } x.restore();
      for (let i = 0; i < 460; i++) { const y = H * hz * .94 * r() ** 1.25; x.fillStyle = `rgba(240,244,255,${(.2 + .7 * r() * r()) * (1 - y / (H * hz) * .8)})`; x.beginPath(); x.arc(r() * W, y, (.35 + 1.1 * r() ** 3) * u, 0, TAU); x.fill(); }
      vives = Array.from({ length: 34 }, () => [r() * W, H * hz * .7 * r() ** 1.3, (.9 + 1.2 * r()) * u, r() * TAU, .6 + 1.6 * r()]); return c; };
    return { vivant: t => { if (!img || img.width !== Math.ceil(W)) img = peindre(); g.drawImage(img, 0, 0);
      for (const [x, y, s, p, v] of vives) { const k = .5 + .5 * Math.sin(t * v + p); halo(g, x, y, s * 5, '#cfe0ff', .3 * k); g.fillStyle = `rgba(255,252,244,${.45 + .55 * k})`; g.beginPath(); g.arc(x, y, s, 0, TAU); g.fill(); }
      eclat(W * .13, H * .235, 13 * u * (1 + .14 * Math.sin(t * 1.3)), .95);
      const cyc = t % 8.5; if (cyc < .9) { const k = cyc / .9, n = Math.floor(t / 8.5), x = W * (.25 + .6 * ((n * .618) % 1)) - k * W * .24, y = H * (.05 + .2 * ((n * .377) % 1)) + k * H * .08, d = g.createLinearGradient(x, y, x + W * .11, y - H * .037); d.addColorStop(0, `rgba(255,255,255,${.95 * Math.sin(Math.PI * k)})`); d.addColorStop(1, 'rgba(255,255,255,0)'); g.strokeStyle = d; g.lineWidth = 1.8 * u; g.lineCap = 'round'; g.beginPath(); g.moveTo(x, y); g.lineTo(x + W * .11, y - H * .037); g.stroke(); } } }; };
  const ajoute = (P, hz, plans) => [...(P.astre.lune ? [firmament(hz)] : []), ...(P.voiles ? [voiles(hz)] : []), ...plans];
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
  const CIEL_NUIT = c => { ciel(c, [[0, '#0a1430'], [.25, '#182a54'], [.44, '#34568a'], [.56, '#7c9cbc'], [.62, '#c4d4d8'], [1, '#c4d4d8']]); luneR(c, W * .74, H * .34, '#f4f6ff', '#cfe0ff'); traits(c, '#b8ccec', [[.22, .3, .45, .35], [.4, .315, .25, .25], [.8, .45, .35, .3]]); };
  const CIEL_DUNES = c => { ciel(c, [[0, '#453a70'], [.22, '#76568a'], [.4, '#bc6c88'], [.53, '#ec7078'], [.6, '#ffa47c'], [1, '#ffa47c']]); halo(c, W * .9, H * .52, W, '#ffcc88', .75); halo(c, W * .84, H * .485, W * .3, '#ffd8a0', .48); soleilP(c, W * .84, H * .485, '#fff0cc', '#ffd0a0', .6); traits(c, '#ffb6a4', [[.26, .33, .5, .38], [.42, .345, .28, .26], [.74, .42, .36, .32], [.18, .47, .3, .28]]); };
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
    return scene('Les dunes', '', 111, natif ? CIEL_NUIT : cielP(P.astre.lune ? P : { ...P, astre: { ...P.astre, dy: Math.max(P.astre.dy, .13) } }, .6, P.astre.lune ? P.astre.x : .8), ajoute(P, .6, p), natif ? .42 : P.etoiles, natif ? VIE_NUIT : grains(P, .56)); };
  const GRANDES_DUNES = m => { const P = MOMENTS[m], natif = m === 'couchant';
    const fl = [1.8, 1.8, 1.6, 1.1, .6, .4, .6].slice(-G_DUNES.length), p = couches(G_DUNES, natif && C_DUNES, P, fl);
    const haut2 = { ...P, astre: { ...P.astre, dy: Math.max(P.astre.dy, P.astre.lune ? P.astre.dy : .14) } };
    return scene('Les grandes dunes', '', 73, natif ? CIEL_DUNES : cielP(haut2, .6, m === 'jour' ? .78 : .82), ajoute(P, .6, p), natif ? .34 : P.etoiles, natif ? VIE_DUNES : grains(P, .54, 300)); };
  /* le bord de l'eau, décalé de dy pour l'écume */
  const rive = (c, dy) => { c.beginPath(); c.moveTo(W + 40, H * .668 + dy); c.bezierCurveTo(W * .7, H * .678 + dy, W * .96, H * .72 + dy, W * .58, H * .742 + dy); c.bezierCurveTo(W * .2, H * .764 + dy, W * .56, H * .8 + dy, -40, H * .86 + dy); c.lineTo(-40, H + 40); c.lineTo(W + 40, H + 40); c.closePath(); };
  const reflet = (hz, x, col, fort = 1, bas = .045) => ({ vivant: t => { const X = W * x, r = S() * .06, y0 = H * hz; g.save(); g.globalCompositeOperation = 'screen';
    g.save(); g.translate(X, y0 + H * .055); g.scale(.34, 1); halo(g, 0, 0, H * .1, col, .42 * fort); g.restore();
    for (let i = 0; i < 22; i++) { const d = i / 22, y = y0 + 4 * u + H * .15 * d ** 1.15, rond = Math.sqrt(Math.max(0, 1 - ((d - .32) / .34) ** 2)), h1 = Math.abs(Math.sin(i * 127.1) * 43758.5) % 1, h2 = Math.abs(Math.sin(i * 311.7) * 24634.6) % 1, l = r * (1.1 * rond + .22 + .5 * h1) * (1 + .14 * Math.sin(t * 1.3 + i * 1.9));
      g.fillStyle = rgba(col, Math.min(1, fort * (.3 + .55 * rond) * (1 - d * .6)) * (y < y0 + H * bas + r ? .3 : 1)); lame(g, X + (h2 - .5) * r * (.35 + 1.1 * d) + Math.sin(t * .8 + i * 2.3) * (1.5 + 6 * d) * u, y + (h1 - .5) * 3 * u, l, (.9 + .9 * d) * u); }
    /* le rond lui-même, vu dans l'eau : presque entier, à peine tremblant */
    if (bas !== null) { const Y = y0 + H * bas, R2 = S() * .044; halo(g, X, Y, R2 * 2.6, col, .2 * Math.min(1, fort));
    for (let k = -7; k <= 7; k++) { const q = k / 7.6, l = R2 * Math.sqrt(1 - q * q); g.fillStyle = rgba(col, .9 - .25 * Math.max(0, q)); lame(g, X + Math.sin(t * 1.3 + k * .8) * (.5 + .8 * Math.max(0, q)) * u, Y + q * R2, l * 1.04, R2 * .09); } }
    g.restore(); } });
  /* de longues rides claires qui viennent lentement vers le bord */
  const houle = (hz, col) => ({ vivant: t => { g.save(); for (let k = 0; k < 7; k++) { const p = (t * .045 + k / 7) % 1, y = H * (hz + .014 + .22 * p ** 1.5), a = Math.sin(Math.PI * p) * .42; g.fillStyle = rgba(col, a);
      for (let j = 0; j < 4; j++) { const r = de(311 + k * 17 + j * 5); r(); r(); r(); const x = W * ((j + r()) / 4) + Math.sin(t * .4 + j + k) * 12 * u; lame(g, x, y + Math.sin(x / W * 9 + t + k) * 2.5 * u, W * (.05 + .09 * p), (.6 + 1.4 * p) * u); } } g.restore(); } });
  const ecume = col => t => { const vague = Math.sin(t * .6), av = vague * 12 * u; g.save(); g.lineCap = 'round';
    for (const [dy, large, a] of [[8, 20, .08], [5, 13, .12], [1, 7, .22], [-1, 2.2, .8], [-15 - 5 * vague, 1.6, .2]]) { rive(g, av + dy * u); g.strokeStyle = rgba(col, a * (.8 + .2 * Math.cos(t * .6))); g.lineWidth = large * u; g.stroke(); }
    g.restore(); };
  const PLAGE = m => { const P = MOMENTS[m], x = P.astre.x, hz = .617, nuit = P.astre.lune;
    const fond = c => { ciel5(c, P, hz); astreP(c, P, hz);
      traits(c, P.trait, [[.24, .3, .46, .34], [.4, .316, .26, .24], [.82, .4, .38, .3], [.2, .5, .34, .28], [.8, .54, .3, .24]]); };
    const rive2 = m === 'couchant' ? ['#a05c8c', '#c4749a', '#6c4484', '#8c5c94', '#f4a0a0'] : [melange(P.mont[0], P.mont[1], .15), melange(P.mont[0], P.mont[1], .05), melange(P.mont[0], P.mont[1], .55), melange(P.mont[0], P.mont[1], .3), P.brume];
    /* une petite île ronde, posée sur la ligne d'eau, et son reflet court */
    const forme = (c, sens) => { const y = H * hz, X = v => W * v, Y = v => y - v * H * sens; c.beginPath(); c.moveTo(X(.04), y); c.bezierCurveTo(X(.1), Y(.006), X(.13), Y(.04), X(.2), Y(.042)); c.bezierCurveTo(X(.25), Y(.043), X(.26), Y(.022), X(.29), Y(.022)); c.bezierCurveTo(X(.33), Y(.022), X(.37), Y(.004), X(.43), y); c.closePath(); };
    const ile = c => { c.save(); c.globalAlpha = .3; c.filter = `blur(${2 * u}px)`; forme(c, -.7); c.fillStyle = rive2[2]; c.fill(); c.restore(); forme(c, 1); c.fillStyle = degr(c, H * (hz - .045), H * hz, rive2[0], rive2[2]); c.fill();
      c.save(); forme(c, 1); c.clip(); c.filter = `blur(${2 * u}px)`; c.translate(-5 * u, 4 * u); forme(c, 1); c.fillStyle = rgba(rive2[2], .75); c.fill(); c.restore(); };
    return scene('La plage', '', 113, fond, ajoute(P, hz, [
      miroir(hz, { etire: 1.05, amp: 2.4, f1: 9, f2: 17, v: .8, force: .45, ride: P.reflet, teinte: P.eau, rides: false, efface: [x, hz - P.astre.dy, P.astre.r * 1.5, m === 'couchant' ? '#ffb896' : melange(P.ciel[3], P.ciel[4], .4)] }),
      { vivant: fils(hz, P.reflet, x, { large: 1.05, force: P.force * (nuit ? .45 : .65), n: 200 }) }, reflet(hz, x, P.reflet, nuit ? .75 : 1), [.4, ile], houle(hz, melange(P.reflet, P.eau[0], .25)),
      [.5, c => { rive(c, 0); c.fillStyle = degr(c, H * .66, H, P.sable[0], P.sable[1]); c.fill();
        c.save(); rive(c, 0); c.clip(); const r = de(53); for (let i = 0; i < 700; i++) { const y = H * (.66 + .34 * r()); c.fillStyle = r() < .5 ? rgba(P.grain, .16) : 'rgba(30,14,44,.14)'; c.fillRect(r() * W, y, 1.4 * u, 1.1 * u); }
        c.filter = `blur(${5 * u}px)`; rive(c, 0); c.strokeStyle = rgba(P.eau[1], .5); c.lineWidth = 16 * u; c.stroke(); c.restore();
        if (nuit) { c.save(); rive(c, 0); c.clip(); halo(c, W * x, H * .76, W * .7, P.astre.halo, .14); c.restore(); } }], lueurP(P, hz)]), P.etoiles, ecume(nuit ? P.astre.col : '#fff0e8')); };
  /* la pleine mer : le matin qu'il aime, composé pour le téléphone debout */
  const PLEINE_MER = m => { const B = MOMENTS[m], natif = m === 'matin', hz = .7, lune = B.astre.lune, x = m === 'jour' ? .83 : lune ? B.astre.x : .42;
    /* la lune reste au-dessus des sous-titres */
    const P = lune || m === 'jour' ? { ...B, astre: { ...B.astre, x, dy: hz - .31 } } : B;
    const fond = natif ? c => { ciel(c, [[0, '#2d4a86'], [.34, '#5c74ae'], [.56, '#d795a4'], [.7, '#ffd4a2'], [1, '#ffd4a2']]); halo(c, W * x, H * .7, W * .9, '#ffe0a8', .7); traits(c, '#ffcfc4', [[.24, .34, .46, .4], [.4, .356, .26, .28], [.82, .47, .4, .35]]); } : c => { ciel5(c, P, hz); traits(c, P.trait, [[.24, .34, .46, .3], [.4, .356, .26, .2], [.82, .47, .4, .26]]); };
    const sol = c => natif ? soleilP(c, W * x, H * .625, '#fff3d0', '#ffe0a8') : astreP(c, P, hz, x);
    return scene('La pleine mer', '', 9, fond, ajoute(P, hz, [
      [.6, sol],
      miroir(hz, { etire: 1.05, amp: 2.6, f1: 7, f2: 13, v: 1, force: .5, ride: natif ? '#ffd9c0' : P.reflet, teinte: natif ? ['#5a4a84', '#1c2250'] : P.eau, rides: false, efface: [x, natif ? .625 : hz - P.astre.dy, .1, natif ? '#ffd4a2' : melange(P.ciel[3], P.ciel[4], .7)] }),
      reflet(hz, x, natif ? '#ffe6c8' : P.reflet, m === 'jour' ? .7 : 1)]), natif ? .3 : P.etoiles,
      t => { const h = natif ? '#ffdca0' : P.astre.halo, ref = natif ? '#ffe6c8' : P.reflet; g.save(); g.translate(W * x, H * .7); g.scale(1, .42); halo(g, 0, 0, W * .5, h, .55 + .05 * Math.sin(t * .9)); g.restore();
        fils(.7, ref, x, { force: natif ? 1.3 : P.force * .9, n: 230 })(t);
        for (let i = 0; i < 4; i++) { const r = de(421 + i), q = (r() + t * (.008 + .008 * r())) % 1.6 - .3; g.save(); g.translate(W * q, H * (.69 + .03 * r())); g.scale(1, .06); halo(g, 0, 0, W * .5, natif ? '#ffd8c4' : P.brume, .3); g.restore(); } }); };
  /* les montagnes : une grande montagne enneigée aux versants creux, deux petites au loin, des collines douces devant.
     La face tournée vers l'astre est claire, l'autre à l'ombre : la même langue que les dunes */
  const pic = (c, px, py, wg, wd, pied, roc, om, neige, neigeO, brume) => { const X = W * px, Y = H * py, G = W * wg, D = W * wd, B = H * pied, h = B - Y;
    const forme = () => { c.beginPath(); c.moveTo(X - G, B); c.bezierCurveTo(X - G * .55, B - h * .16, X - G * .2, Y + h * .34, X - G * .025, Y + h * .012); c.quadraticCurveTo(X, Y - h * .012, X + D * .025, Y + h * .014); c.bezierCurveTo(X + D * .2, Y + h * .32, X + D * .55, B - h * .14, X + D, B); c.lineTo(X + D, H + 9); c.lineTo(X - G, H + 9); c.closePath(); };
    const ombre = () => { c.beginPath(); c.moveTo(X + D * .01, Y - 9 * u); c.bezierCurveTo(X + D * .06, Y + h * .28, X - G * .16, Y + h * .46, X - G * .02, Y + h * .66); c.bezierCurveTo(X + G * .08, Y + h * .8, X - G * .05, Y + h * .92, X + G * .04, H); c.lineTo(X - G - 9, H); c.lineTo(X - G - 9, Y - 9 * u); c.closePath(); };
    const calotte = () => { const n = h * .34; c.beginPath(); c.moveTo(X - G, Y - 20 * u); c.lineTo(X - G, Y + n * 1.1); c.lineTo(X - G * .2, Y + n * 1.04); for (const [a, b, cx, cy] of [[-.11, .82, -.15, .8], [-.05, 1.22, -.07, 1.2], [.01, .86, -.02, .84], [.07, 1.12, .045, 1.14], [.12, .84, .09, .82], [.2, 1.04, .16, 1.08]]) { const m = a < 0 ? G : D; c.quadraticCurveTo(X + cx * (cx < 0 ? G : D), Y + n * cy, X + a * m, Y + n * b); } c.lineTo(X + D, Y + n * .9); c.lineTo(X + D, Y - 20 * u); c.closePath(); };
    forme(); c.fillStyle = degr(c, Y, B, roc[0], roc[1]); c.fill();
    c.save(); forme(); c.clip(); ombre(); c.fillStyle = degr(c, Y, B, om[0], om[1]); c.fill();
    calotte(); c.clip(); c.fillStyle = degr(c, Y, Y + h * .45, neige[0], neige[1]); c.fill(); ombre(); c.fillStyle = degr(c, Y, Y + h * .45, neigeO[0], neigeO[1]); c.fill(); c.restore();
    c.save(); forme(); c.clip(); c.filter = `blur(${1.5 * u}px)`; forme(); c.strokeStyle = rgba(neige[0], .5); c.lineWidth = 3 * u; c.stroke(); c.restore();
    c.fillStyle = degr(c, B - h * .45, B, rgba(brume, 0), brume); c.fillRect(0, B - h * .45, W, H - B + h * .45); };
  /* une colline : une seule grande courbe, son bord pris par la lumière */
  const colline = (c, pts, haut, bas, lum) => { const Q = pts.map(([x, y]) => [W * x, H * y]), bord = () => { c.moveTo(...Q[0]); for (let i = 1; i < Q.length; i++) { const [ax, ay] = Q[i - 1], [bx, by] = Q[i], m = (ax + bx) / 2; c.bezierCurveTo(m, ay, m, by, bx, by); } };
    const forme = () => { c.beginPath(); bord(); c.lineTo(W + 9, H + 9); c.lineTo(-9, H + 9); c.closePath(); }, top = Math.min(...Q.map(q => q[1])); forme(); c.fillStyle = degr(c, top, top + H * .2, haut, bas); c.fill();
    c.save(); forme(); c.clip(); c.filter = `blur(${2 * u}px)`; c.beginPath(); bord(); c.strokeStyle = lum; c.lineWidth = 3.5 * u; c.stroke(); c.restore(); };
  const MONTS = m => { const B = MOMENTS[m], lun = B.astre.lune, hz = .6, x = .82;
    const P = { ...B, astre: { ...B.astre, x, dy: Math.max(B.astre.dy, .29) } };
    const brume = melange(P.ciel[4], P.ciel[3], .35), snow = melange(P.nuage[1], '#ffffff', lun ? .1 : .35);
    const air = (col, k) => melange(col, brume, k), mont = (k, c) => { const roc = melange(P.mont[0], P.mont[1], .38), om = melange(P.mont[0], P.mont[1], .72); return [[air(roc, k), air(roc, k + .25)], [air(om, k), air(om, k + .25)], [air(snow, k * .7), air(melange(snow, P.mont[0], .35), k)], [air(melange(snow, P.mont[1], .34), k), air(melange(snow, P.mont[1], .5), k)]]; };
    const loin = c => { pic(c, .13, .63, .34, .34, .745, ...mont(.5), brume); pic(c, .99, .65, .32, .3, .755, ...mont(.55), brume); };
    const grande = c => pic(c, .53, .57, .72, .66, .82, ...mont(.06), brume);
    const sols = [[[[-.05, .777], [.3, .799], [.62, .755], [1.05, .787]], .42], [[[-.05, .839], [.34, .823], [.7, .877], [1.05, .843]], .72], [[[-.05, .925], [.4, .945], [.74, .895], [1.05, .917]], 1]]
      .map(([pts, k]) => [.3, c => { const t = melange(melange(melange(P.mont[0], P.mont[1], .3 + .62 * k), P.ciel[1], .42 * (1 - k * .5)), brume, .3 * (1 - k)); colline(c, pts, t, melange(t, brume, .42 * (1 - k * .6)), rgba(snow, .5 - .25 * k)); }]);
    return scene('Les montagnes', '', 61, cielP(P, hz, x), ajoute(P, hz, [[1.2, loin], [0, grande], ...sols, lueurP(P, hz, x)]), P.etoiles, brumes(.78, .1, brume, .2, 4)); };
  /* au-dessus des nuages : on est dans le ciel, des bancs qui glissent à des vitesses différentes */
  /* un banc de nuages qui se répète sans couture : des boules inégales réunies en une seule masse, éclairée par le haut */
  const defile = (y, taille, clair, ombre, graine, v, flou, sens) => { let img = null, cle = '';
    const peindre = () => { const [c, x] = toileN(W, H), r = de(graine * 131 + 3); for (let i = 0; i < 5; i++) r(); const boules = []; let X = 0;
      while (X < W) { const gros = .55 + r() * r(), R0 = taille * gros * 1.2 * u, n = 1 + Math.floor(gros * 1.7);
        for (let i = 0; i < n; i++) { const m = (i + .5) / n - .5, rr = R0 * (.48 + .24 * r()) * (1 - Math.abs(m) * .7); boules.push([X + m * R0 * 2, H * y - (1 - Math.abs(m) * 1.8) * R0 * .42 * (.6 + .8 * r()), rr]); }
        boules.push([X, H * y + R0 * .1, R0 * .62]); X += R0 * (.9 + .7 * r()); }
      const forme = () => { x.beginPath(); for (const [bx, by, br] of boules) for (const d of [-W, 0, W]) { x.moveTo(bx + d + br * 1.28, by); x.ellipse(bx + d, by, br * 1.28, br * .72, 0, 0, TAU); } x.rect(-taille * u, H * y, W + 2 * taille * u, H); };
      const haut = H * y - taille * u * 1.2, bas = H * y + taille * u * 1.1;
      x.save(); forme(); x.fillStyle = clair; x.fill(); forme(); x.clip(); x.filter = `blur(${(3 + taille * .05) * u}px)`; x.translate(sens * 3 * u, (4 + taille * .11) * u); forme(); x.fillStyle = lin(x, 0, haut, 0, bas, [[0, melange(clair, ombre, .42)], [.5, melange(clair, ombre, .78)], [1, ombre]]); x.fill(); x.restore();
      if (!flou) return c; const [d, z] = toileN(W, H); const [e, y3] = toileN(c.width * 3, H); for (const k of [0, 1, 2]) y3.drawImage(c, k * c.width, 0); z.filter = `blur(${flou * u}px)`; z.drawImage(e, -c.width, 0); return d; };
    return { vivant: t => { const k = W + '-' + H; if (cle !== k) { img = peindre(); cle = k; } const dx = Math.floor(((t * v * u + graine * 37) % W + W) % W); g.drawImage(img, -dx, 0); g.drawImage(img, img.width - dx, 0); } }; };
  const NUAGES = m => { const P = MOMENTS[m], hz = .62, x = m === 'jour' ? .72 : P.astre.x, sens = x < .5 ? -1 : 1;
    const calmeN = P.astre.lune && !P.voiles;
    const clairN = k => calmeN ? melange(melange('#7d93c4', P.ciel[3], .3), P.ciel[2], k * .35) : melange(melange(P.nuage[1], P.astre.halo, .35), P.nuage[0], k * .12);
    const ombreN = k => calmeN ? melange(P.ciel[2], P.ciel[0], .25 + .6 * k) : melange(melange(P.ciel[2], P.nuage[0], .4), P.ombre[1], .08 + .42 * k);
    const loin = k => melange(clairN(k), P.ciel[4], (1 - k) * .5);
    const p = [[.645, 30, 0, 3, 3, 1.4], [.69, 52, .25, 21, 6, .8], [.765, 76, .5, 44, 11, .4], [.87, 104, .75, 67, 19, 0], [1.0, 128, 1, 90, 30, 1.6]]
      .map(([y, taille, k, graine, v, flou]) => defile(y, taille, loin(k), melange(ombreN(k), P.ciel[4], (1 - k) * .35), graine, v, flou, sens));
    const fond = c => { ciel5(c, P, hz + .04); astreP(c, P, hz, x); };
    return scene('Au-dessus des nuages', '', 137, fond, ajoute(P, hz, calmeN ? p : [...p, lueurP(P, hz, x)]), P.etoiles, grains(P, .5, 90)); };
