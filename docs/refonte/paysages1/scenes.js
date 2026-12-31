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
  const luneR = (c, x, y, col, h) => { const r = S() * .045; halo(c, x, y, r * 7, h, .46); halo(c, x, y, r * 2.3, col, .5); c.fillStyle = col; c.beginPath(); c.arc(x, y, r, 0, TAU); c.fill(); };
  /* le soleil net : un rond franc, entouré de lumière */
  const solNet = (c, x, y, r, h, a, col) => { halo(c, x, y, r * 6.5, h, a); c.fillStyle = col; c.beginPath(); c.arc(x, y, r, 0, TAU); c.fill(); halo(c, x, y, r * 2.2, '#ffffff', .25); };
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
    nuit: { ciel: ['#081230', '#122456', '#1d3770', '#2c4c86', '#3e6294'], astre: { x: .82, dy: .29, r: .058, col: '#ffeaa6', halo: '#ffe08c', a: .85, lune: true }, clair: ['#8ca4c8', '#3c5488'], ombre: ['#546c9c', '#0c1434'], brume: '#9cb8d8', lum: 'rgba(255,232,170,.55)', trait: '#c8d4f0', nuage: ['#4c6ca8', '#ffeab0'], mont: ['#6c8cc0', '#060c22'], eau: ['#244074', '#08102c'], reflet: '#ffe79a', force: 1.9, sable: ['#6c7098', '#141834'], etoiles: .5, grain: '#cedeff' },
    aurore: { ciel: ['#040a20', '#0a1a3c', '#103054', '#1c5468', '#4c9490'], astre: { x: .8, dy: .4, r: .034, col: '#f4f8e8', halo: '#c8ffe8', a: .5, lune: true }, clair: ['#6cb4b0', '#24485c'], ombre: ['#2c5c74', '#060e20'], brume: '#70c4ac', lum: 'rgba(170,255,218,.5)', trait: '#a8e8d0', nuage: ['#2c6474', '#b4ffdc'], mont: ['#4c94a0', '#030a18'], eau: ['#14485c', '#040c20'], reflet: '#a8ffd8', force: 1.5, sable: ['#3c6870', '#08121f'], etoiles: .55, grain: '#c8ffe8', voiles: true } };
  /* la neige est un temps qu'il peut faire à toute heure : le matin a sa palette de rêve, les autres moments gardent leur ciel et le sol blanchit dans leur lumière */
  const AUBE_NEIGE = { ciel: ['#24346c', '#4a5c9c', '#8c92c8', '#dcb6d2', '#ffdcd0'], astre: { x: .7, dy: .2, r: .046, col: '#fff6ea', halo: '#ffd8c8', a: .8 }, clair: ['#ffffff', '#e2e6fa'], ombre: ['#aab4e0', '#5c68a4'], brume: '#e8dcee', lum: 'rgba(255,232,226,.75)', trait: '#ffffff', nuage: ['#b4c2dc', '#eef2fa'], mont: ['#aab8d8', '#3c4a74'], eau: ['#8088b8', '#2a3468'], reflet: '#ffeadc', force: .8, sable: ['#fbf6ff', '#a4acda'], etoiles: .28, grain: '#ffffff', meteo: 'neige' };
  const ciel5 = (c, P, hz) => { ciel(c, [...P.ciel.map((col, i) => [hz * [0, .36, .66, .86, 1][i], col]), [1, P.ciel[4]]]); };
  /* l'astre : soleil, ou une lune chaude qui brille et pose sa lumière sur le monde */
  const astreP = (c, P, hz, x = P.astre.x) => { const A = P.astre, X = W * x, Y = H * (hz - A.dy);
    if (A.sans) return; if (A.lune) return luneR(c, X, Y, A.col, A.halo);
    const d = A.doux ? .6 : 1; halo(c, X, Y, W * .9, A.halo, .4 * d); solNet(c, X, Y, S() * A.r, A.halo, A.a * d, A.col); };
  const cielP = (P, hz, x) => c => { ciel5(c, P, hz); astreP(c, P, hz, x); };
  /* des nuages en longs voiles effilés qui glissent. Ils prennent la couleur de l'air et s'allument du côté de l'astre :
     ils font partie de l'image, ce ne sont pas des objets posés dessus. Cinq compositions [x, hauteur sur l'horizon, longueur] */
  /* des traits effilés, nets, de longueurs variées, groupés en petits bancs qui glissent. Quatre ciels au choix : dégagé, quelques traits, nuageux, très nuageux */
  const BANCS = [[.22, .31], [.8, .2], [.56, .38], [.14, .17], [.86, .33], [.4, .24], [.68, .12], [.3, .44], [.74, .47], [.1, .39], [.52, .15], [.9, .09], [.34, .08], [.62, .29]];
  const fuseaux = (col, clair, L, graine, epais, sens) => { const h = 34 * u, [c, x] = toileN(L, h * 2), r = de(graine * 41 + 5); r(); r(); r();
    const n = 3 + Math.floor(r() * 4);
    for (let i = 0; i < n; i++) { const lg = i === 0 ? L * .9 : L * (.18 + .5 * r()), cx = lg / 2 + r() * (L - lg), cy = h + (i - (n - 1) / 2) * (6.5 + 3 * r()) * u, e = (i === 0 ? 2.3 : .9 + 1.2 * r()) * u * epais;
      x.fillStyle = lin(x, cx - lg / 2, 0, cx + lg / 2, 0, sens > 0 ? [[0, rgba(col, .55)], [1, rgba(clair, .95)]] : [[0, rgba(clair, .95)], [1, rgba(col, .55)]]); lame(x, cx, cy, lg / 2, e); }
    return c; };
  /* un ciel chargé : un bruit à plusieurs échelles, étiré à l'horizontale, qui se répète sans couture ; le dessus des masses prend la lumière */
  const bancNuage = (col, clair, couvert, graine) => { const Lw = 256, Lh = 160, [c, x] = toileN(Lw, Lh), r = de(graine * 331 + 17); for (let i = 0; i < 8; i++) r();
    const grilles = [[3, 4], [6, 8], [12, 16], [24, 32], [48, 56]].map(([nx, ny]) => ({ nx, ny, v: Array.from({ length: nx * (ny + 1) }, r) })), doux = a => a * a * (3 - 2 * a);
    const bruit = (px, py) => { let s = 0, amp = .5; for (const q of grilles) { const X = px * q.nx, Y = py * q.ny, i = Math.floor(X), j = Math.min(q.ny - 1, Math.floor(Y)), a = doux(X - i), b = doux(Math.min(1, Y - j)), at = (ii, jj) => q.v[jj * q.nx + ((ii % q.nx) + q.nx) % q.nx];
        s += amp * mix(mix(at(i, j), at(i + 1, j), a), mix(at(i, j + 1), at(i + 1, j + 1), a), b); amp *= .52; } return s; };
    const im = x.createImageData(Lw, Lh), d = im.data, ch = h => [1, 3, 5].map(k => parseInt(h.slice(k, k + 2), 16)), A = ch(clair), B = ch(col), seuil = 1 - couvert;
    for (let j = 0; j < Lh; j++) { const fy = j / Lh, bord = Math.min(1, fy / .12, (1 - fy) / .4);
      for (let i = 0; i < Lw; i++) { const n = bruit(i / Lw, fy), m = doux(Math.max(0, Math.min(1, (n - seuil * .72 - .12) / .22))), dessus = bruit(i / Lw, fy - .055), lum = Math.max(0, Math.min(1, .5 + (n - dessus) * 5.5)), k = (j * Lw + i) * 4;
        for (let q = 0; q < 3; q++) d[k + q] = mix(B[q], A[q], lum); d[k + 3] = 255 * m * Math.max(0, bord) * .95; } }
    x.putImageData(im, 0, 0); return c; };
  const ciels = (P, hz, v, sx) => { let imgs = null, nappes = [], cle = '';
    const gris = mouille(P), col = gris ? melange(P.trait, '#7c87a0', .65) : melange(P.trait, P.ciel[2], .2), clair = gris ? melange(col, '#ffffff', .2) : melange(P.trait, '#ffffff', .5);
    return { vivant: t => { const k = W + '-' + H; if (cle !== k) { const d = (v * 3 + Math.max(0, Object.values(MOMENTS).findIndex(q => q.ciel === P.ciel))) % BANCS.length, n = [0, 4, 3, 0][nuees];
          imgs = Array.from({ length: n }, (_, i) => { const [px, dy] = BANCS[(d + i) % BANCS.length], q = ((i + d) * .618) % 1, L = Math.round(W * (.24 + .42 * q));
            return { c: fuseaux(col, clair, L, d * 7 + i, 1, px < sx ? 1 : -1), px: (px + Math.floor((d + i) / BANCS.length) * .31) % 1, dy, v: (nuees === 1 ? 1.4 : .8) + q, a: .82 }; });
          if (nuees >= 2) { for (const o of imgs) o.dy = Math.max(.24, o.dy); }
          nappes = nuees >= 2 ? [[bancNuage(col, clair, nuees === 3 ? .7 : .42, d + 3), -.14, .86, 2.2, 1], [bancNuage(melange(col, P.ciel[1], .25), clair, nuees === 3 ? .62 : .3, d + 11), -.1, .66, 4, .8]] : [];
          cle = k; }
        g.save(); if (nuees === 3) { g.fillStyle = lin(g, 0, 0, 0, H * hz, [[0, rgba(col, .34)], [.7, rgba(col, .16)], [1, rgba(col, 0)]]); g.fillRect(0, 0, W, H * hz); }
        for (const [img, haut, grand, v, a] of nappes) { const L = W * 2.2, dx = (t * v * u) % L, y = H * hz * haut, h = H * hz * grand; g.globalAlpha = a * (P.astre.lune ? .5 : 1); g.drawImage(img, -dx, y, L, h); g.drawImage(img, L - dx, y, L, h); }
        for (const o of imgs) { const L = o.c.width, tour = W + L, X = (((o.px * W - L / 2 + t * o.v * u + L) % tour) + tour) % tour - L; g.globalAlpha = o.a * (P.astre.lune ? .48 : 1); g.drawImage(o.c, X, H * (hz - o.dy) - o.c.height / 2); } g.restore(); } }; };
  /* le jour, le soleil vu comme à travers un objectif : de longs rayons qui tournent à peine et quelques reflets ronds */
  const eclats = (x, y) => { let img = null;
    const peindre = () => { const R0 = S() * .62, [c, k] = toileN(R0 * 2, R0 * 2); k.translate(R0, R0);
      for (let i = 0; i < 14; i++) { const r = de(911 + i); r(); r(); r(); const a = i / 14 * TAU + r() * .2, L = R0 * (i % 2 ? .45 + .25 * r() : .75 + .25 * r()), e = .012 + .012 * r(); const d = k.createRadialGradient(0, 0, S() * .06, 0, 0, L); d.addColorStop(0, 'rgba(255,248,224,.55)'); d.addColorStop(1, 'rgba(255,248,224,0)'); k.fillStyle = d; k.beginPath(); k.moveTo(0, 0); k.lineTo(Math.cos(a - e) * L, Math.sin(a - e) * L); k.lineTo(Math.cos(a + e) * L, Math.sin(a + e) * L); k.fill(); }
      return c; };
    return { vivant: t => { if (!img || img.width !== Math.ceil(S() * 1.24)) img = peindre(); const X = W * x, Y = H * y; g.save(); g.globalCompositeOperation = 'screen';
      for (const [sens, a] of [[1, .55], [-1, .3]]) { g.save(); g.translate(X, Y); g.rotate(sens * t * .025 + (sens < 0 ? .22 : 0)); g.globalAlpha = a * (.85 + .15 * Math.sin(t * .9 + sens)); g.drawImage(img, -img.width / 2, -img.height / 2); g.restore(); }
      const bx = W * .5 - X, by = H * .58 - Y; for (const [d, r, col, a] of [[.34, .028, '#ffe2a8', .2], [.62, .062, '#a8e4ff', .1], [.86, .018, '#ffffff', .26], [1.22, .105, '#d8c8ff', .075], [1.5, .04, '#b8ffe0', .12]]) { const px = X + bx * d + Math.sin(t * .35 + d * 5) * 3 * u, py = Y + by * d, R2 = S() * r; g.fillStyle = rgba(col, a * (.85 + .15 * Math.sin(t * .7 + d * 9))); g.beginPath(); g.arc(px, py, R2, 0, TAU); g.fill(); g.strokeStyle = rgba(col, a * .9); g.lineWidth = 1.2 * u; g.stroke(); }
      g.restore(); } }; };
  /* le même soleil partout, y compris sur les images approuvées */
  const soleilP = (c, x, y, col, lum, d = 1) => { halo(c, x, y, W * .9, lum, .4 * d); solNet(c, x, y, S() * .058, lum, .75 * d, col); };
  /* la lumière de l'astre qui se répand sur ce qui est devant */
  const lueurP = (P, hz, x = P.astre.x) => P.astre.sans ? { vivant: () => {} } : ({ vivant: t => { g.save(); g.translate(W * x, H * (hz + .1)); g.scale(1, .7); halo(g, 0, 0, W * .75, P.astre.halo, (P.astre.lune ? .2 : .12) + .02 * Math.sin(t * .8)); g.restore(); } });
  /* les aurores : deux rideaux au bord bas clair, faits de fins rayons, qui ondulent. Calculés point par point par la puce graphique : aucun escalier */
  const GLSL = `precision highp float; uniform vec2 T; uniform float t, hz;
    float n(float x){ float i=floor(x), f=fract(x); f=f*f*(3.-2.*f); return mix(fract(sin(i*91.7)*43758.5), fract(sin((i+1.)*91.7)*43758.5), f); }
    vec4 rideau(float q, float y, float y0, float amp, float ph, float haut, float sens, float fort){
      float base=y0+amp*sin(q*4.6+ph+t*.22*sens)+amp*.45*sin(q*10.3+ph*2.-t*.35)+amp*.16*sin(q*23.+t*.6)-.06*sens*(q-.5);
      float d=(base-y)/haut; float bord=smoothstep(-.11,.05,d);
      float corps=bord*exp(-max(d,0.)*3.1);
      float rayons=.62+.38*n(q*34.+ph*9.+t*.55*sens+sin(q*7.+t*.3)*1.6); rayons*=.78+.22*n(q*90.-t*.9);
      float plis=.66+.34*sin(q*9.-t*(.7+.2*sens)+ph*3.);
      float a=corps*mix(1.,rayons,smoothstep(.02,.3,d))*plis*fort*smoothstep(-.02,.22,.5-abs(q-.5)+.06);
      vec3 c=mix(vec3(.72,1.,.86), vec3(.27,.96,.66), smoothstep(0.,.14,d)); c=mix(c, vec3(.24,.75,.82), smoothstep(.14,.5,d)); c=mix(c, vec3(.6,.4,1.), smoothstep(.45,.95,d));
      return vec4(c*a, a); }
    void main(){ float q=gl_FragCoord.x/T.x, y=(1.-gl_FragCoord.y/T.y)*hz;
      vec4 a=rideau(q,y,hz*.34,hz*.075,.2,hz*.27,1.,.95), b=rideau(q,y,hz*.57,hz*.055,2.9,hz*.22,-1.,.62);
      gl_FragColor=a+b*(1.-a.a); }`;
  let puce = null;
  const aurorePuce = () => { if (puce !== null) return puce; const c = document.createElement('canvas'), gl = c.getContext('webgl', { premultipliedAlpha: true }); if (!gl) return puce = false;
    const prg = gl.createProgram(); for (const [type, src] of [[gl.VERTEX_SHADER, 'attribute vec2 p; void main(){ gl_Position=vec4(p,0.,1.); }'], [gl.FRAGMENT_SHADER, GLSL]]) { const sh = gl.createShader(type); gl.shaderSource(sh, src); gl.compileShader(sh); gl.attachShader(prg, sh); }
    gl.linkProgram(prg); if (!gl.getProgramParameter(prg, gl.LINK_STATUS)) { console.error(gl.getProgramInfoLog(prg)); return puce = false; } gl.useProgram(prg);
    gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW); const p = gl.getAttribLocation(prg, 'p'); gl.enableVertexAttribArray(p); gl.vertexAttribPointer(p, 2, gl.FLOAT, false, 0, 0);
    return puce = { c, gl, T: gl.getUniformLocation(prg, 'T'), t: gl.getUniformLocation(prg, 't'), hz: gl.getUniformLocation(prg, 'hz') }; };
  const voiles = hz => ({ vivant: t => { const L = aurorePuce(); if (!L) return; const w = Math.round(W * .85), h = Math.round(H * hz * .85); if (L.c.width !== w || L.c.height !== h) { L.c.width = w; L.c.height = h; L.gl.viewport(0, 0, w, h); }
    L.gl.uniform2f(L.T, w, h); L.gl.uniform1f(L.t, t); L.gl.uniform1f(L.hz, hz); L.gl.drawArrays(L.gl.TRIANGLES, 0, 3);
    g.save(); g.globalCompositeOperation = 'screen'; g.drawImage(L.c, 0, 0, W, H * hz); g.restore(); } });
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
  /* la neige qui tombe en trois profondeurs avec quelques gros flocons tout doux et des paillettes au sol, ou la pluie en traits nets */
  const meteo = kind => ({ vivant: t => { g.save(); if (kind === 'neige') { for (const [n, s, v, a] of [[170, 1, .022, .6], [90, 1.8, .04, .8], [34, 2.9, .066, .95]]) { const r = de(501 + n); r(); r(); r(); g.fillStyle = `rgba(255,255,255,${a})`; g.beginPath(); for (let i = 0; i < n; i++) { const x0 = r(), y0 = r(), ph = r() * TAU, y = ((y0 + t * v * (.8 + .4 * r())) % 1) * H, x = x0 * W + Math.sin(t * .8 + ph) * 9 * u * s / 2; g.moveTo(x + s * u, y); g.arc(x, y, s * u, 0, TAU); } g.fill(); }
        const r = de(557); r(); r(); r(); for (let i = 0; i < 9; i++) { const x0 = r(), y0 = r(), ph = r() * TAU, v = .03 + .03 * r(), y = ((y0 + t * v) % 1.1 - .05) * H; halo(g, x0 * W + Math.sin(t * .5 + ph) * 26 * u, y, (7 + 9 * r()) * u, '#ffffff', .5); }
        const q = de(577); q(); q(); q(); for (let i = 0; i < 46; i++) { const x = q() * W, y = H * (.63 + .33 * q()), ph = q() * TAU, k = Math.max(0, Math.sin(t * (.9 + 1.4 * q()) + ph)) ** 6; if (k > .02) eclat(x, y, (3 + 4 * q()) * u * k, .9 * k); } }
      else { g.fillStyle = 'rgba(24,40,68,.16)'; g.fillRect(0, 0, W, H); g.lineCap = 'round'; for (const [n, l, v, a, e] of [[170, 14, .75, .22, .9], [70, 26, 1.15, .42, 1.3]]) { const r = de(601 + n); r(); r(); r(); g.strokeStyle = `rgba(214,232,244,${a})`; g.lineWidth = e * u; g.beginPath(); for (let i = 0; i < n; i++) { const x0 = r(), y = ((r() + t * v * (.85 + .3 * r())) % 1) * (H + 40 * u) - 20 * u, x = ((x0 * 1.2 - y / H * .12) % 1.2) * W; g.moveTo(x, y); g.lineTo(x - l * u * .14, y + l * u); } g.stroke(); } } g.restore(); } });
  /* les ronds de la pluie sur l'eau */
  const ronds = hz => ({ vivant: t => { g.save(); g.lineWidth = 1.1 * u; for (let i = 0; i < 26; i++) { const r = de(701 + i); r(); r(); r(); const q = t * (.6 + .5 * r()) + r(), p = q % 1, s = de(801 + i * 31 + (Math.floor(q) % 97)); s(); s(); s(); const x = s() * W, d = s(), y = H * (hz + .012 + .2 * d), R = (3 + 16 * p) * u * (.5 + d); g.strokeStyle = `rgba(214,232,244,${.5 * (1 - p)})`; g.beginPath(); g.ellipse(x, y, R, R * .26, 0, 0, TAU); g.stroke(); } g.restore(); } });
  let saison = 'ete', temps = 'clair', nuees = 1;
  const mouille = P => temps.startsWith('pluie') && !P.meteo;
  /* le bord de l'eau : le sable mouillé garde un peu du ciel */
  const ecumeSable = P => t => { g.save(); g.globalCompositeOperation = 'screen'; g.translate(W * P.astre.x, H * .69); g.scale(1, .12); halo(g, 0, 0, W * .5, P.reflet, .22 + .05 * Math.sin(t * .6)); g.restore(); };
  /* feuilles et pétales : de simples formes douces, un peu floues, sans nervures */
  const FEUILLES = {};
  const image = (kind, v, flou) => { const k = kind + v + flou; if (FEUILLES[k]) return FEUILLES[k]; const [e, c] = toileN(128, 128); c.translate(64, 64); c.filter = `blur(${flou}px)`;
    const degra = (a, b) => lin(c, -20, -40, 20, 40, [[0, a], [1, b]]);
    if (kind === 'petale') { const [a, b] = [['#fff6f9', '#ff9fbe'], ['#ffeaf2', '#ff8db2'], ['#ffffff', '#ffc4d8']][v % 3]; c.fillStyle = degra(a, b); c.beginPath(); c.moveTo(0, 40); c.bezierCurveTo(-32, 22, -36, -22, -12, -38); c.quadraticCurveTo(0, -24, 12, -38); c.bezierCurveTo(36, -22, 32, 22, 0, 40); c.fill(); }
    else { const [a, b] = [['#ffc652', '#e65320'], ['#ff8844', '#b42428'], ['#ffdc6c', '#ea8c20'], ['#f0643a', '#8c1c34']][v % 4]; c.fillStyle = degra(a, b); c.beginPath();
      if (v % 2) { c.moveTo(0, -46); c.bezierCurveTo(34, -24, 30, 16, 0, 40); c.bezierCurveTo(-30, 16, -34, -24, 0, -46); }
      else { c.moveTo(0, -46); for (const [cx, cy, x, y] of [[6, -20, 20, -30], [14, -12, 44, -20], [30, -2, 40, 6], [22, 14, 26, 26], [8, 16, 0, 40], [-8, 16, -26, 26], [-22, 14, -40, 6], [-30, -2, -44, -20], [-14, -12, -20, -30], [-6, -20, 0, -46]]) c.quadraticCurveTo(cx, cy, x, y); }
      c.fill(); }
    return FEUILLES[k] = e; };
  /* elles tombent en se balançant ; une partie se pose sur le sable, l'herbe ou l'eau et y reste, les autres continuent : on regarde lesquelles se posent */
  const tombe = (kind, P, pose) => { const feuille = kind === 'automne', nom = feuille ? 'feuille' : 'petale', nu = P.astre.lune, eau = !!pose?.eau, zone = pose?.eau || pose?.sol, max = feuille ? 70 : 130;
    let avant = null, graine = 1409; const vol = [], tas = [], hasard = () => (graine = (graine * 16807) % 2147483647) / 2147483647;
    const neuve = (enHaut, i) => { const d = i < 2 ? .9 + .1 * hasard() : hasard() ** 1.3 * .85, pres = i < 2, posera = zone && !pres && hasard() < .6;
      return { d, i, pres, x: hasard() * 1.1 - .05, y: enHaut ? -.04 - hasard() * .12 : hasard() * 1.05 - .05, sol: posera ? zone[0] + (zone[1] - zone[0]) * Math.min(1, d * 1.1 + .1 * hasard()) : 1.1, ph: hasard() * TAU, w: .8 + .9 * hasard(), v: (.026 + .045 * d) * (feuille ? 1 : .72), vr: (hasard() - .5) * 1.2, fl: 1 + 1.4 * hasard(), k: Math.floor(hasard() * 12) }; };
    const taille = q => (feuille ? 11 + 25 * q.d : 7 + 15 * q.d) * u * (q.pres ? 1.7 : 1);
    const posee = q => ({ d: q.d, x: q.x, y: q.sol, a: q.ph * 3, k: q.k, s: taille(q) * 1.05, ne: 0 });
    return { vivant: t => { if (avant === null) { const n = feuille ? 30 : 60; for (let i = 0; i < n; i++) vol.push(neuve(false, i)); if (zone) for (let i = 0; i < max * .25; i++) { const q = neuve(false, 9); q.sol = zone[0] + (zone[1] - zone[0]) * q.d; tas.push({ ...posee(q), ne: -99 }); } avant = t; }
      const dt = Math.min(.1, Math.max(0, t - avant)); avant = t; g.save();
      for (const q of tas) { if (eau) { q.x += dt * .006 * (.5 + q.d); if (q.x > 1.05) q.x -= 1.1; } const x = q.x * W, y = q.y * H + (eau ? Math.sin(t * 1.1 + q.a) * 1.4 * u : 0), age = t - q.ne;
        if (eau && age < 3) { g.strokeStyle = `rgba(255,255,255,${.34 * (1 - age / 3)})`; g.lineWidth = 1.2 * u; g.beginPath(); g.ellipse(x, y, q.s * (.6 + age * .6), q.s * (.6 + age * .6) * .3, 0, 0, TAU); g.stroke(); }
        g.save(); g.translate(x, y); g.scale(1, .42); g.rotate(q.a); g.globalAlpha = (nu ? .6 : .92) * (q.fin ? Math.max(0, 1 - (t - q.fin) / 3) : 1); g.drawImage(image(nom, q.k, 4), -q.s / 2, -q.s / 2, q.s, q.s); g.restore(); }
      for (let j = 0; j < vol.length; j++) { const q = vol[j], souffle = Math.sin(t * .23 + q.ph) * .6 + Math.sin(t * .11 + q.ph * 2) * .4, bal = Math.sin(t * q.w + q.ph);
        q.y += dt * q.v * (1 + .55 * Math.sin(t * q.w * 2 + q.ph * 2)); q.x += dt * q.v * .22 + dt * souffle * .012;
        const s = taille(q), x = q.x * W + bal * (8 + 30 * q.d) * u * (feuille ? 1.2 : 1), y = q.y * H, pli = Math.cos(t * q.fl + q.ph);
        if (q.y >= q.sol) { if (q.sol < 1.05) { tas.push({ ...posee(q), x: x / W, ne: t }); if (tas.length > max) { const v = tas.find(o => !o.fin); if (v) v.fin = t; } } vol[j] = neuve(true, q.i); continue; }
        if (q.x > 1.1) q.x -= 1.2;
        g.save(); g.translate(x, y); g.rotate(bal * .8 + q.ph + t * q.vr * .4); g.scale(1, .3 + .7 * Math.abs(pli)); g.globalAlpha = (q.pres ? .7 : .6 + .4 * q.d) * (nu ? .7 : 1); g.drawImage(image(nom, q.k, q.pres ? 10 : q.d < .15 ? 6 : 3.5), -s / 2, -s / 2, s, s); g.restore(); }
      while (tas[0]?.fin && t - tas[0].fin > 3) tas.shift();
      g.restore(); } }; };
  /* l'hiver sur l'eau : pas de glaçons, une eau très claire et froide, comme une surface qui commence à prendre */
  const glacee = (P, hz) => ({ vivant: () => { const nu = P.astre.lune, pale = nu ? melange('#7c9cd0', P.ciel[2], .35) : melange('#dcf2ff', P.ciel[3], .2), bleu = nu ? melange('#3c5890', P.ciel[1], .35) : melange('#8cc4ee', P.ciel[2], .25), y = H * hz;
    g.save(); g.fillStyle = lin(g, 0, y, 0, H, [[0, rgba(pale, .25)], [.12, rgba(pale, .5)], [.55, rgba(bleu, .46)], [1, rgba(bleu, .34)]]); g.fillRect(0, y, W, H - y); g.restore(); } });
  /* la brume : des bancs qui traversent devant le paysage */
  const brouillard = (P, hz) => ({ vivant: t => { const col = melange(P.brume, '#ffffff', P.astre.lune ? .1 : .35); g.save(); g.fillStyle = lin(g, 0, H * (hz - .22), 0, H, [[0, rgba(col, 0)], [.35, rgba(col, .32)], [1, rgba(col, .06)]]); g.fillRect(0, H * (hz - .22), W, H);
      for (let i = 0; i < 12; i++) { const r = de(953 + i); r(); r(); r(); const X = (((r() + t * (.008 + .012 * r())) % 1.6) - .3) * W; g.save(); g.translate(X, H * (hz - .13 + .3 * r())); g.scale(1, .11); halo(g, 0, 0, W * (.35 + .35 * r()), col, P.astre.lune ? .34 : .55, 'source-over'); g.restore(); } g.restore(); } });
  const ajoute = (P, hz, plans, v, sx = P.astre.x, sy = hz - P.astre.dy, pose, dessus) => { const tombent = !dessus && (saison === 'automne' || saison === 'printemps');
    return [...(P.astre.lune ? [firmament(hz)] : []), ...(P.voiles ? [voiles(hz)] : []),
    ...(v !== undefined && nuees && !(nuees === 1 && (P.astre.lune || P.meteo)) ? [ciels(P, hz, v, sx)] : []), ...plans, ...(P.ciel === MOMENTS.jour.ciel && temps === 'clair' && nuees < 3 ? [eclats(sx, sy)] : []),
    ...(!dessus && (temps === 'brume' || temps === 'pluiebrume') ? [brouillard(P, hz)] : []), ...(tombent ? [tombe(saison, P, pose)] : []), ...(dessus ? [] : P.meteo ? [meteo(P.meteo)] : mouille(P) ? [meteo('pluie')] : [])]; };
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
  const CIEL_NUIT = c => { ciel(c, [[0, '#0a1430'], [.25, '#182a54'], [.44, '#34568a'], [.56, '#7c9cbc'], [.62, '#c4d4d8'], [1, '#c4d4d8']]); luneR(c, W * .74, H * .34, '#ffedb2', '#ffe8a8'); };
  const CIEL_DUNES = c => { ciel(c, [[0, '#453a70'], [.22, '#76568a'], [.4, '#bc6c88'], [.53, '#ec7078'], [.6, '#ffa47c'], [1, '#ffa47c']]); halo(c, W * .9, H * .52, W, '#ffcc88', .75); halo(c, W * .84, H * .485, W * .3, '#ffd8a0', .48); soleilP(c, W * .84, H * .485, '#fff0cc', '#ffd0a0', .6); };
  const couches = (G, C, P, flous) => G.map((geom, i) => [flous[i] * .45, c => { const k = i / (G.length - 1); duneV(c, { ...geom, ...(C ? C[i] : tons(P, k)) }); }]);
  const VIE_DUNES =
    t => { eclat(W * .36, H * .24, 15 * u * (1 + .12 * Math.sin(t * 1.3)), .95);
      /* le vent dans l'air : des voiles de sable larges et pâles qui traversent tout, et des grains fins emportés avec eux */
      for (let i = 0; i < 9; i++) { const r = de(211 + i), y = .68 + .3 * r(), v = .025 + .05 * r(), q = (r() + t * v) % 1.6 - .3, l = .35 + .4 * r(); g.save(); g.translate(W * q, H * y + Math.sin(t * .5 + i) * 6 * u); g.rotate(-.03); g.scale(1, .06 + .05 * r()); halo(g, 0, 0, W * l, '#ffd0a8', .14 + .12 * r()); g.restore(); }
      const r = de(29); for (let i = 0; i < 420; i++) { const d = r(), q = (r() + t * (.05 + .16 * d)) % 1.2 - .1, y = H * (.54 + .46 * r() ** .8) + Math.sin(t * (1 + r()) + i) * 5 * u; g.fillStyle = `rgba(255,224,188,${(.12 + .4 * r()) * (.4 + .6 * d)})`; g.beginPath(); g.ellipse(W * q, y, (.7 + 3.4 * d * r()) * u, (.35 + .5 * d) * u, -.04, 0, TAU); g.fill(); } };
  const VIE_NUIT =
    t => { const r = de(29); for (let i = 0; i < 240; i++) { const d = r(), q = (r() + t * (.04 + .12 * d)) % 1.2 - .1; g.fillStyle = `rgba(206,222,255,${(.1 + .3 * r()) * (.4 + .6 * d)})`; g.beginPath(); g.ellipse(W * q, H * (.56 + .44 * r()) + Math.sin(t * (1 + r()) + i) * 5 * u, (.7 + 2.8 * d * r()) * u, (.35 + .45 * d) * u, -.04, 0, TAU); g.fill(); } };
  const LES_DUNES = m => { const P = MOMENTS[m], natif = m === 'nuit';
    const p = couches(G_NUIT, natif && C_NUIT, P, [1.6, 1.1, .6, .5, .6]);
    return scene('Les dunes', '', 111, natif ? CIEL_NUIT : cielP(P.astre.lune ? P : { ...P, astre: { ...P.astre, dy: Math.max(P.astre.dy, .13) } }, .6, P.astre.lune ? P.astre.x : .8), ajoute(P, .6, p, 0, P.astre.lune ? P.astre.x : .8, .6 - Math.max(P.astre.dy, .13), { sol: [.78, .99] }), natif ? .42 : P.etoiles, natif ? VIE_NUIT : grains(P, .56)); };
  const GRANDES_DUNES = m => { const P = MOMENTS[m], natif = m === 'couchant';
    const fl = [1.8, 1.8, 1.6, 1.1, .6, .4, .6].slice(-G_DUNES.length), p = couches(G_DUNES, natif && C_DUNES, P, fl);
    const haut2 = { ...P, astre: { ...P.astre, dy: Math.max(P.astre.dy, P.astre.lune ? P.astre.dy : .14) } };
    return scene('Les grandes dunes', '', 73, natif ? CIEL_DUNES : cielP(haut2, .6, m === 'jour' ? .78 : .82), ajoute(P, .6, p, 3, m === 'jour' ? .78 : .82, .6 - Math.max(P.astre.dy, .14), { sol: [.78, .99] }), natif ? .34 : P.etoiles, natif ? VIE_DUNES : grains(P, .54, 300)); };
  /* le bord de l'eau, décalé de dy pour l'écume */
  const rive = (c, dy) => { c.beginPath(); c.moveTo(W + 40, H * .668 + dy); c.bezierCurveTo(W * .7, H * .678 + dy, W * .96, H * .72 + dy, W * .58, H * .742 + dy); c.bezierCurveTo(W * .2, H * .764 + dy, W * .56, H * .8 + dy, -40, H * .86 + dy); c.lineTo(-40, H + 40); c.lineTo(W + 40, H + 40); c.closePath(); };
  const rive2 = (c, dy, seul) => { if (seul) c.beginPath(); c.moveTo(W + 40, H * .668 + dy); c.bezierCurveTo(W * .7, H * .678 + dy, W * .96, H * .72 + dy, W * .58, H * .742 + dy); c.bezierCurveTo(W * .2, H * .764 + dy, W * .56, H * .8 + dy, -40, H * .86 + dy); if (!seul) { c.lineTo(-40, H + 40); c.lineTo(W + 40, H + 40); c.closePath(); } };
  const reflet = (hz, x, col, fort = 1, bas = .045) => !fort ? { vivant: () => {} } : ({ vivant: t => { const X = W * x, r = S() * .06, y0 = H * hz; g.save(); g.globalCompositeOperation = 'screen';
    g.save(); g.translate(X, y0 + H * .055); g.scale(.34, 1); halo(g, 0, 0, H * .1, col, .42 * fort); g.restore();
    for (let i = 0; i < 22; i++) { const d = i / 22, y = y0 + 4 * u + H * .15 * d ** 1.15, rond = Math.sqrt(Math.max(0, 1 - ((d - .32) / .34) ** 2)), h1 = Math.abs(Math.sin(i * 127.1) * 43758.5) % 1, h2 = Math.abs(Math.sin(i * 311.7) * 24634.6) % 1, l = r * (1.1 * rond + .22 + .5 * h1) * (1 + .14 * Math.sin(t * 1.3 + i * 1.9));
      g.fillStyle = rgba(col, Math.min(1, fort * (.3 + .55 * rond) * (1 - d * .6)) * (y < y0 + H * bas + r ? .12 : 1)); lame(g, X + (h2 - .5) * r * (.35 + 1.1 * d) + Math.sin(t * .8 + i * 2.3) * (1.5 + 6 * d) * u, y + (h1 - .5) * 3 * u, l, (.9 + .9 * d) * u); }
    /* le rond lui-même dans l'eau : presque rond, le bord à peine ondulé */
    if (bas !== null) { const Y = y0 + H * bas, R2 = S() * .043; halo(g, X, Y, R2 * 2.6, col, .18 * Math.min(1, fort)); g.fillStyle = rgba(col, .9); g.beginPath();
    for (let k = 0; k <= 48; k++) { const a = k / 48 * TAU, sy = Math.sin(a); g.lineTo(X + Math.cos(a) * R2 + Math.sin(t * 1.5 + sy * 4) * u, Y + sy * R2 * 1.04); } g.fill(); }
    g.restore(); } });
  /* de longues rides claires qui viennent lentement vers le bord */
  const houle = (hz, col) => ({ vivant: t => { g.save(); for (let k = 0; k < 7; k++) { const p = (t * .045 + k / 7) % 1, y = H * (hz + .014 + .22 * p ** 1.5), a = Math.sin(Math.PI * p) * .42; g.fillStyle = rgba(col, a);
      for (let j = 0; j < 4; j++) { const r = de(311 + k * 17 + j * 5); r(); r(); r(); const x = W * ((j + r()) / 4) + Math.sin(t * .4 + j + k) * 12 * u; lame(g, x, y + Math.sin(x / W * 9 + t + k) * 2.5 * u, W * (.05 + .09 * p), (.6 + 1.4 * p) * u); } } g.restore(); } });
  const ecume = (col, eau) => t => { const p = (t / 7.5) % 1, monte = p < .42 ? Math.sin(p / .42 * Math.PI / 2) : (1 + Math.cos((p - .42) / .58 * Math.PI)) / 2, av = monte * H * .055, haut = p < .42 ? monte : 1;
    const bande = dy => { g.beginPath(); g.rect(-60, 0, W + 120, H + 60); rive2(g, dy); };
    g.save(); rive(g, 0); g.clip();
    /* le sable mouillé, qui sèche lentement */
    bande(haut * H * .055); g.fillStyle = `rgba(40,30,70,${.17 * (p < .42 ? 1 : 1 - (p - .42) / .58)})`; g.fill('evenodd');
    /* la lame d'eau, claire et transparente, puis son écume */
    bande(av); g.fillStyle = lin(g, 0, H * .66, 0, H * .9, [[0, rgba(eau, .75)], [1, rgba(eau, .42)]]); g.fill('evenodd');
    g.lineCap = 'round'; for (const [dy, large, a] of [[0, 15, .2], [0, 6, .45], [0, 2.4, .95], [-13, 1.6, .24]]) { rive2(g, av + dy * u, true); g.strokeStyle = rgba(col, a * (.75 + .25 * monte)); g.lineWidth = large * u; g.stroke(); }
    g.restore(); };
  const TEINTES = { matin: ['#9c789c', '#5c4a7c', '#ffe6dc', '#a07e9c', '#705886', '#403262'], jour: ['#6488ac', '#3e5e88', '#ffffff', '#86b094', '#528a76', '#2e605a'], couchant: ['#94587c', '#542e62', '#ffc4ac', '#985070', '#663864', '#36204e'],
    nuit: ['#405c98', '#1e3066', '#dce6ff', '#2e4680', '#1c2e62', '#0c1840'], aurore: ['#2c6878', '#123850', '#c0ffe4', '#1e5464', '#103a4a', '#061e2c'], neige: ['#8c9cc4', '#56668e', '#ffffff', '#e4ecfa', '#c2d0ea', '#94a6cc'], pluie: ['#5c7488', '#344a60', '#c4d6de', '#546c78', '#3a525e', '#20343e'] };
  /* l'aube : la nuit qui s'en va, une bande rose au ras du sol */
  MOMENTS.aube = { ciel: ['#0e1440', '#27306c', '#5c5496', '#c87c9c', '#ffb894'], astre: { x: .6, dy: .035, r: .05, col: '#ffe6d0', halo: '#ffb0a0', a: .8, doux: true }, clair: ['#d8949c', '#9c5c84'], ombre: ['#74548c', '#241844'], brume: '#e8a0a8', lum: 'rgba(255,200,190,.5)', trait: '#f0a8b8', nuage: ['#6c5890', '#ffb0a8'], mont: ['#a87494', '#171232'], eau: ['#44407c', '#121638'], reflet: '#ffd0c0', force: 1.3, sable: ['#8c6488', '#241a40'], etoiles: .4, grain: '#ffd8d0' };
  TEINTES.aube = ['#7c5c8c', '#3c2c60', '#ffd0d0', '#6c4c7c', '#483464', '#221a44'];
  const BASES = ['aube', 'matin', 'jour', 'couchant', 'nuit', 'aurore'];
  const NEIGE_DE = { aube: .2, jour: .04, couchant: .16, nuit: .14, aurore: .16 };
  MOMENTS['matin*'] = AUBE_NEIGE; TEINTES['matin*'] = ['#8c9cc4', '#56668e', '#ffffff', '#e4ecfa', '#c2d0ea', '#94a6cc'];
  for (const [m, k] of Object.entries(NEIGE_DE)) { const P = MOMENTS[m], nu = P.astre.lune, blanc = melange('#ffffff', P.ciel[3], k), bleu = melange(blanc, P.ciel[1], nu ? .3 : .42), creux = melange(blanc, P.ciel[0], nu ? .44 : .5);
    MOMENTS[m + '*'] = { ...P, clair: [blanc, melange(blanc, bleu, .45)], ombre: [bleu, creux], brume: melange(blanc, P.ciel[3], .4), sable: [blanc, bleu], mont: [bleu, creux], grain: '#ffffff', force: P.force * .7, meteo: 'neige' };
    TEINTES[m + '*'] = [melange(bleu, creux, .25), creux, blanc, melange(blanc, bleu, .25), melange(blanc, bleu, .65), creux]; }
  /* automne (^) : la terre rousse. Printemps (~) : la terre verte et rose. La nuit, les couleurs restent discrètes */
  for (const m of BASES) { const P = MOMENTS[m], T = TEINTES[m], k = P.astre.lune ? .3 : m === 'aube' ? .4 : .58, x = (a, b, f = 1) => melange(a, b, k * f);
    MOMENTS[m + '^'] = { ...P, clair: [x(P.clair[0], '#f09038'), x(P.clair[1], '#d0582c')], ombre: [x(P.ombre[0], '#a43c2c'), x(P.ombre[1], '#4c1620')], sable: [x(P.sable[0], '#e09c50'), x(P.sable[1], '#8c3c24')] };
    TEINTES[m + '^'] = [x(T[0], '#a8584c', .7), x(T[1], '#5c2c3c', .7), T[2], x(T[3], '#e8862c', 1.2), x(T[4], '#bc4a24', 1.2), x(T[5], '#621e1c', 1.1)];
    MOMENTS[m + '~'] = { ...P, clair: [x(P.clair[0], '#f8b0bc', .8), x(P.clair[1], '#c87ca0', .8)], ombre: [x(P.ombre[0], '#7c8c74', .7), x(P.ombre[1], '#2c5048', .7)], sable: [x(P.sable[0], '#f4d8c0', .6), x(P.sable[1], '#a87c74', .6)] };
    TEINTES[m + '~'] = [x(T[0], '#7c94a8', .5), x(T[1], '#3c5c7c', .5), T[2], x(T[3], '#a0d46c', 1.2), x(T[4], '#5cac68', 1.2), x(T[5], '#24604c', 1)]; }
  const PLAGE = m => { const P = MOMENTS[m], x = P.astre.x, hz = .617, nuit = P.astre.lune;
    const fond = c => { ciel5(c, P, hz); astreP(c, P, hz); };
    const rive2 = m === 'couchant' ? ['#a05c8c', '#c4749a', '#6c4484', '#8c5c94', '#f4a0a0'] : [melange(P.mont[0], P.mont[1], .15), melange(P.mont[0], P.mont[1], .05), melange(P.mont[0], P.mont[1], .55), melange(P.mont[0], P.mont[1], .3), P.brume];
    const sable = 0, sn = TEINTES[m][2];
    return scene('La plage', '', 113, fond, ajoute(P, hz, [
      miroir(hz, { etire: 1.05, amp: 2.4, f1: 9, f2: 17, v: .8, force: .45, ride: P.reflet, teinte: P.eau, rides: false, efface: P.astre.sans ? undefined : [x, hz - P.astre.dy, P.astre.r * 1.5, m === 'couchant' ? '#ffb896' : melange(P.ciel[3], P.ciel[4], .4)] }),
      { vivant: fils(hz, P.reflet, x, { large: 1.05, force: P.force * (nuit ? .45 : .65), n: 200 }) }, reflet(hz, x, P.reflet, P.astre.sans ? 0 : nuit ? .75 : 1), { vivant: ecumeSable(P) }, houle(hz, melange(P.reflet, P.eau[0], .25)), ...(saison === 'hiver' ? [glacee(P, hz)] : []), ...(mouille(P) ? [ronds(hz)] : []),
      [.5, c => { const gel = saison === 'hiver', haut = gel ? melange(P.sable[0], P.ciel[2], .26) : P.sable[0], bas = gel ? melange(P.sable[1], P.ciel[0], .3) : P.sable[1]; rive(c, 0); c.fillStyle = degr(c, H * .66, H, haut, bas); c.fill();
        if (gel) { c.save(); rive(c, 0); c.clip(); c.filter = `blur(${6 * u}px)`; for (const [px, py, rx, ry] of [[.1, .9, .6, .045], [.85, .86, .55, .05], [.45, 1.0, .8, .07], [.95, .99, .5, .05]]) { c.fillStyle = lin(c, 0, H * (py - ry), 0, H * (py + ry), [[0, rgba('#ffffff', nuit ? .34 : .85)], [1, rgba(bas, 0)]]); c.beginPath(); c.ellipse(W * px, H * py, W * rx, H * ry, 0, Math.PI, TAU); c.ellipse(W * px, H * py, W * rx, H * ry, 0, 0, Math.PI); c.fill(); } c.restore(); }
        c.save(); rive(c, 0); c.clip(); const r = de(53); for (let i = 0; i < (gel ? 0 : 700); i++) { const y = H * (.66 + .34 * r()); c.fillStyle = r() < .5 ? rgba(P.grain, .16) : 'rgba(30,14,44,.14)'; c.fillRect(r() * W, y, 1.4 * u, 1.1 * u); }
        c.filter = `blur(${5 * u}px)`; rive(c, 0); c.strokeStyle = rgba(P.eau[1], .5); c.lineWidth = 16 * u; c.stroke(); c.restore();
        if (nuit) { c.save(); rive(c, 0); c.clip(); halo(c, W * x, H * .76, W * .7, P.astre.halo, .14); c.restore(); } }], lueurP(P, hz)], 1, undefined, undefined, { sol: [.76, .98] }), P.etoiles, ecume(nuit ? P.astre.col : '#ffffff', saison === 'hiver' ? melange('#bfe6ff', P.ciel[2], .3) : P.eau[0])); };
  /* la pleine mer : le matin qu'il aime, composé pour le téléphone debout */
  const PLEINE_MER = m => { const B = MOMENTS[m], natif = m === 'matin', hz = .7, lune = B.astre.lune, x = m === 'jour' ? .83 : lune ? B.astre.x : .42;
    /* la lune reste au-dessus des sous-titres */
    const P = lune || m === 'jour' ? { ...B, astre: { ...B.astre, x, dy: hz - .31 } } : B;
    const fond = natif ? c => { ciel(c, [[0, '#2d4a86'], [.34, '#5c74ae'], [.56, '#d795a4'], [.7, '#ffd4a2'], [1, '#ffd4a2']]); halo(c, W * x, H * .7, W * .9, '#ffe0a8', .7); } : c => { ciel5(c, P, hz); };
    const sol = c => natif ? soleilP(c, W * x, H * .625, '#fff3d0', '#ffe0a8') : astreP(c, P, hz, x);
    return scene('La pleine mer', '', 9, fond, ajoute(P, hz, [
      [0, sol],
      miroir(hz, { etire: 1.05, amp: 2.6, f1: 7, f2: 13, v: 1, force: .5, ride: natif ? '#ffd9c0' : P.reflet, teinte: natif ? ['#5a4a84', '#1c2250'] : P.eau, rides: false, efface: P.astre.sans ? undefined : [x, natif ? .625 : hz - P.astre.dy, .1, natif ? '#ffd4a2' : melange(P.ciel[3], P.ciel[4], .7)] }),
      reflet(hz, x, natif ? '#ffe6c8' : P.reflet, P.astre.sans ? 0 : m === 'jour' ? .7 : 1),
      /* le matin et le jour, la ligne d'horizon reste nette */
      ...(lune ? [] : [{ vivant: () => { g.fillStyle = lin(g, 0, 0, W, 0, [[0, 'rgba(255,240,225,.15)'], [x, 'rgba(255,246,232,.85)'], [1, 'rgba(255,240,225,.15)']]); g.fillRect(0, H * hz - .7 * u, W, 1.4 * u); } }]),
      ...(saison === 'hiver' ? [glacee(B, hz)] : []),
      ...(mouille(P) ? [ronds(hz)] : [])], 4, x, natif ? .625 : hz - P.astre.dy, saison === 'hiver' ? undefined : { eau: [.79, .99] }), natif ? .3 : P.etoiles,
      t => { const h = natif ? '#ffdca0' : P.astre.halo, ref = natif ? '#ffe6c8' : P.reflet; g.save(); g.translate(W * x, H * .7); g.scale(1, .42); halo(g, 0, 0, W * .5, h, .55 + .05 * Math.sin(t * .9)); g.restore();
        fils(.7, ref, x, { force: natif ? 1.3 : P.force * .9, n: 230 })(t);
        for (let i = 0; i < 4; i++) { const r = de(421 + i), q = (r() + t * (.008 + .008 * r())) % 1.6 - .3; g.save(); g.translate(W * q, H * (.69 + .03 * r())); g.scale(1, .06); halo(g, 0, 0, W * .5, natif ? '#ffd8c4' : P.brume, .3); g.restore(); } }); };
  /* les montagnes et la vallée : une arête cassée, un côté clair et un côté à l'ombre, la neige en coulées, des sapins minuscules qui donnent la taille */
  /* une crête cassée : chaque segment est coupé en deux et déplacé, toujours pareil */
  const brise = (pts, graine, force = .16, tours = 5) => { const r = de(graine * 57 + 11); for (let i = 0; i < 6; i++) r(); let q = pts;
    for (let k = 0; k < tours; k++) { const n = [q[0]]; for (let i = 1; i < q.length; i++) { const [ax, ay] = q[i - 1], [bx, by] = q[i], l = Math.hypot(bx - ax, by - ay), j = (r() - .5) * l * force * (k ? 1 : 1.3); n.push([(ax + bx) / 2 + (r() - .5) * l * .12, (ay + by) / 2 + j], q[i]); } q = n; } return q; };
  const trace = (c, q, neuf = true) => { if (neuf) c.beginPath(); q.forEach(([x, y], i) => i || !neuf ? c.lineTo(x, y) : c.moveTo(x, y)); };
  /* une rangée de pinede lointains : minuscules, c'est eux qui disent que la montagne est immense */
  /* un sapin : des étages de branches tombantes et dentelées, un côté à la lumière, l'autre à l'ombre, la neige posée dessus. Dessiné une fois puis réutilisé */
  const SAPINS = new Map();
  const sapin = (col, clair, neige, v) => { const k = col + clair + neige + v; let c = SAPINS.get(k); if (c) return c; if (SAPINS.size > 240) SAPINS.clear();
    const [e, x] = toileN(120, 220), r = de(4001 + v * 131); for (let i = 0; i < 6; i++) r(); const n = 12, et = [];
    for (let i = 0; i < n; i++) { const f = i / (n - 1), y = 26 + f * 166, w = (7 + 46 * f ** .85) * (.78 + .4 * r()); et.push({ y, g: w * (.85 + .3 * r()), d: w * (.85 + .3 * r()), a: r(), b: r() }); }
    const etage = (q, i) => { const haut = q.y - 26 - 6 * q.a, pointe = (s, w, j) => { x.quadraticCurveTo(60 + s * w * .35, q.y - 8, 60 + s * w, q.y + 7 + 8 * j); x.lineTo(60 + s * w * .72, q.y + 5); x.lineTo(60 + s * w * .66, q.y + 13); x.lineTo(60 + s * w * .45, q.y + 7); x.lineTo(60 + s * w * .34, q.y + 16); x.lineTo(60 + s * w * .16, q.y + 9); };
      x.beginPath(); x.moveTo(60, haut); pointe(1, q.d, q.a); x.lineTo(60, q.y + 15); x.lineTo(60 - q.g * .16, q.y + 9); x.lineTo(60 - q.g * .34, q.y + 16); x.lineTo(60 - q.g * .45, q.y + 7); x.lineTo(60 - q.g * .66, q.y + 13); x.lineTo(60 - q.g * .72, q.y + 5); x.lineTo(60 - q.g, q.y + 7 + 8 * q.b); x.quadraticCurveTo(60 - q.g * .35, q.y - 8, 60, haut); x.closePath(); };
    x.fillStyle = col; x.fillRect(57, 176, 6, 44);
    for (let i = n - 1; i >= 0; i--) { const q = et[i]; etage(q, i); x.fillStyle = col; x.fill(); x.save(); x.clip();
      x.fillStyle = lin(x, 56, 0, 60 + q.d, 0, [[0, rgba(clair, 0)], [1, clair]]); x.fillRect(58, 0, 62, 220); x.restore();
      if (neige) { x.lineCap = 'round'; x.strokeStyle = 'rgba(244,248,255,.92)'; x.lineWidth = 4.6; for (const [s, w, j] of [[1, q.d, q.a], [-1, q.g, q.b]]) { x.beginPath(); x.moveTo(60 + s * 3, q.y - 14); x.quadraticCurveTo(60 + s * w * .38, q.y - 6, 60 + s * w * .9, q.y + 4 + 8 * j); x.stroke(); } } }
    if (neige) { x.fillStyle = 'rgba(244,248,255,.95)'; x.beginPath(); x.moveTo(60, 0); x.lineTo(65, 16); x.lineTo(55, 16); x.fill(); }
    SAPINS.set(k, e); return e; };
  /* un seul sapin, pied posé en (x, y), de hauteur h */
  const givre = col => melange(col, '#d4e2f6', .42);
  const pousse = (c, x, y, h, col, clair, neige, v) => c.drawImage(neige ? sapin(givre(col), melange(givre(col), '#ffffff', .4), false, v) : sapin(col, clair, false, v), x - h * .3, y - h, h * .6, h * 1.02);
  /* une rangée de forêt : des bouquets serrés, des trouées, des hauteurs très variées */
  const pinede = (c, yDe, x0, x1, hMin, hMax, col, graine, pas = .5, neige = false, clair = melange(col, '#ffd8c0', .14)) => { const r = de(graine * 97 + 5); for (let i = 0; i < 6; i++) r();
    for (let x = W * x0; x < W * x1;) { const groupe = .5 + .5 * Math.sin(x / (W * .045) + graine) * Math.sin(x / (W * .017) + graine * 2.7), h = (hMin + (hMax - hMin) * r() ** 1.3) * u * (.62 + .62 * groupe);
      pousse(c, x, yDe(x) + h * .07 + r() * h * .14, h, col, clair, neige, Math.floor(r() * 5)); x += h * .3 * pas * 2 * (.5 + .9 * r()) * (groupe < .18 ? 2.4 : 1); } };
  const versants = (P, brume, roc, om, snow, sn, s3) => { const air = (col, k) => melange(col, brume, k), lac = .74;
    const XY = l => l.map(([a, b]) => [W * a, H * b]);
    /* une montagne : la silhouette, l'arête maîtresse qui sépare la lumière de l'ombre, des contreforts, puis la neige en coulées */
    const massif = (c, o) => { const k = o.air, [A, Bb] = [o.sommet, o.pied], crete = brise(XY(o.crete), o.graine, o.rude || .17), top = Math.min(...crete.map(p => p[1])), base = H * Bb;
      const g1 = (col, haut = 0) => lin(c, 0, top, 0, base, [[0, air(col, k + haut)], [1, air(col, Math.min(1, k + .3))]]);
      const forme = () => { trace(c, crete); c.lineTo(crete[crete.length - 1][0], H + 9); c.lineTo(crete[0][0], H + 9); c.closePath(); };
      forme(); c.fillStyle = g1(roc); c.fill(); c.save(); forme(); c.clip();
      const faces = o.faces.map((f, i) => brise(XY(f), o.graine + 3 + i, .2, 5));
      c.fillStyle = g1(om); for (const f of faces) { trace(c, f); c.closePath(); c.fill(); }
      /* la neige : au-dessus d'une ligne en langues, qui descend dans les couloirs */
      const nl = brise(XY(o.neige), o.graine + 20, .34, 4), neigeF = () => { c.beginPath(); c.moveTo(-9, -9); c.lineTo(W + 9, -9); for (let i = nl.length - 1; i >= 0; i--) c.lineTo(...nl[i]); c.closePath(); };
      c.save(); if (sn) c.translate(0, H * .09); neigeF(); c.clip(); if (sn) c.translate(0, -H * .09); forme(); c.fillStyle = lin(c, 0, top, 0, base, [[0, air(snow, k * .55)], [1, air(melange(snow, roc, .22), k)]]); c.fill();
      c.fillStyle = lin(c, 0, top, 0, base, [[0, air(melange(snow, om, sn ? .8 : .45), k * .8)], [1, air(melange(snow, om, sn ? .95 : .62), k)]]); for (const f of faces) { trace(c, f); c.closePath(); c.fill(); }
      /* des nervures de roche percent la neige */
      const rn = de(o.graine * 13 + 1); for (let i = 0; i < 6; i++) rn(); c.fillStyle = rgba(om, .55 * (1 - k)); for (let i = 0; i < (o.nervures || 0); i++) { const p = crete[Math.floor(crete.length * (.2 + .6 * rn()))], dx = (p[0] - W * A[0]) * (.15 + .25 * rn()), y0 = p[1] + H * (.015 + .03 * rn()), L = H * (.03 + .06 * rn()); c.beginPath(); c.moveTo(p[0] + dx * .2, y0); c.lineTo(p[0] + dx * 1.3, y0 + L); c.lineTo(p[0] + dx * .7, y0 + L * .65); c.fill(); }
      c.restore(); c.restore();
      /* le fil de lumière sur la crête */
      c.save(); forme(); c.clip(); trace(c, crete); c.strokeStyle = rgba(snow, .55 * (1 - k)); c.lineWidth = 2.6 * u; c.stroke(); c.restore(); };
    const nappe = (c, y, h, a, col = brume) => { c.fillStyle = lin(c, 0, H * (y - h), 0, H * (y + h * .7), [[0, rgba(col, 0)], [.62, rgba(col, a)], [1, rgba(col, 0)]]); c.fillRect(0, H * (y - h), W, H * h * 1.7); };
    const foret = (c, pts, k, hMin, hMax, graine, pas) => { const q = brise(XY(pts), graine, .08, 4), yDe = X => { for (let i = 1; i < q.length; i++) if (q[i][0] >= X) { const [ax, ay] = q[i - 1], [bx, by] = q[i]; return ay + (by - ay) * Math.max(0, Math.min(1, (X - ax) / (bx - ax || 1))); } return q[q.length - 1][1]; };
      const col = air(sn ? melange(om, '#1d3050', .45) : s3, k); trace(c, q); c.lineTo(q[q.length - 1][0], H * lac); c.lineTo(q[0][0], H * lac); c.closePath(); c.fillStyle = col; c.fill(); const a = q[0][0] / W, z = q[q.length - 1][0] / W; if (sn) { c.fillStyle = givre(col); c.fill(); } pinede(c, yDe, a, z, hMin, hMax, col, graine, pas, sn, melange(col, snow, .16));
      for (let n = 1; n < 4; n++) { const cn = melange(col, n % 2 ? snow : '#0c1424', n % 2 ? .07 : .16); pinede(c, X => Math.min(H * lac, yDe(X) + n * hMax * u * .55), a, z, hMin, hMax * .9, cn, graine + n * 7, pas * 1.1, sn, melange(cn, snow, .14)); } };
    const glace = c => { const Y = H * lac; c.fillStyle = lin(c, 0, Y, 0, H, [[0, rgba(snow, .5)], [.35, rgba(melange(snow, om, .3), .6)], [1, rgba(melange(snow, om, .18), .78)]]); c.fillRect(0, Y, W, H - Y);
      const r = de(977); r(); r(); r(); c.save(); c.filter = `blur(${7 * u}px)`; for (let i = 0; i < 7; i++) { const y = Y + (H - Y) * r() ** 1.3, d = (y - Y) / (H - Y), x = r() * W; c.fillStyle = rgba(snow, .3); lame(c, x, y, W * (.14 + .3 * d), (3 + 9 * d) * u); } c.restore();
      c.globalCompositeOperation = 'screen'; for (const [x0, l] of [[.18, .05], [.3, .018], [.7, .08]]) { c.fillStyle = 'rgba(255,255,255,.07)'; c.beginPath(); c.moveTo(W * x0, Y); c.lineTo(W * (x0 + l), Y); c.lineTo(W * (x0 + l - .2), H); c.lineTo(W * (x0 - .2), H); c.fill(); } c.globalCompositeOperation = 'source-over'; };
    return { air, lac, XY, massif, nappe, foret, glace }; };
  /* sur la glace le reflet ne tremble pas : il est flou, étiré de haut en bas, pâle */
  const reflGel = hzf => { let v = null; return { vivant: () => { const hz = Math.round(H * hzf), fond = H - hz; if (!v || v[0].width !== Math.ceil(W / 6)) v = toileN(W / 6, hz / 18); v[1].clearRect(0, 0, v[0].width, v[0].height); v[1].drawImage(toile, 0, Math.max(0, hz - fond), W, Math.min(hz, fond), 0, 0, v[0].width, v[0].height);
    g.save(); g.translate(0, hz); g.scale(1, -1); g.globalAlpha = .46; g.drawImage(v[0], 0, -fond, W, fond); g.restore(); g.fillStyle = 'rgba(235,245,255,.5)'; g.fillRect(0, hz, W, 1.4 * u); } }; };
  const MONTS = m => { const B = MOMENTS[m], lun = B.astre.lune, hz = .6, x = .82;
    const P = { ...B, astre: { ...B.astre, x, dy: Math.max(B.astre.dy, .29) } };
    const brume = melange(P.ciel[4], P.ciel[3], .35), [roc, om, snow, s1, s2, s3] = TEINTES[m], sn = P.meteo === 'neige';
    const { air, lac, XY, massif, nappe, foret, glace } = versants(P, brume, roc, om, snow, sn, s3), sa = P.astre.sans;
      const loin = c => { massif(c, { air: .72, graine: 41, pied: lac, sommet: [.9, .47], crete: [[-.1, .6], [.02, .52], [.12, .565], [.3, .6], [.66, .545], [.8, .47], [.9, .515], [.98, .48], [1.12, .57]], faces: [[[.02, .52], [-.1, .6], [-.1, .75], [.05, .75]], [[.8, .47], [.66, .545], [.56, .75], [.82, .75], [.84, .6]], [[.98, .48], [.9, .515], [.93, .75], [1.01, .6]]], neige: [[-.1, .57], [.1, .56], [.3, .6], [.6, .6], [.75, .53], [.85, .56], [.95, .52], [1.12, .57]] }); nappe(c, .64, .09, .75); };
      const grande = c => { massif(c, { air: .12, graine: 7, pied: lac, sommet: [.4, .29], nervures: 16, crete: [[-.14, .7], [.04, .58], [.13, .565], [.25, .43], [.3, .42], [.4, .29], [.47, .365], [.53, .355], [.66, .485], [.74, .49], [.9, .61], [1.14, .72]],
          faces: [[[.4, .29], [.3, .42], [.25, .43], [.13, .565], [.04, .58], [-.14, .7], [-.14, .76], [.2, .76], [.23, .65], [.31, .56], [.31, .49], [.39, .41], [.37, .36]], [[.53, .355], [.5, .43], [.57, .52], [.54, .6], [.66, .76], [.5, .76], [.46, .6], [.49, .5], [.46, .4], [.47, .365]], [[.74, .49], [.72, .57], [.82, .66], [.86, .76], [.74, .76], [.68, .62]], [[.3, .42], [.33, .52], [.27, .6], [.31, .7], [.25, .56]]],
          neige: [[-.14, .7], [.06, .6], [.13, .65], [.17, .55], [.22, .57], [.27, .48], [.3, .59], [.35, .47], [.39, .54], [.43, .44], [.47, .57], [.51, .45], [.56, .5], [.6, .48], [.65, .56], [.71, .53], [.78, .6], [.85, .6], [1.14, .72]] }); nappe(c, .675, .085, .6); };
      const bois1 = c => { foret(c, [[-.05, .665], [.12, .69], [.28, .722], [.46, .736], [.66, .72], [.84, .695], [1.05, .67]], .34, 7, 17, 3, .42); nappe(c, .735, .03, .35); c.fillStyle = rgba(snow, .45); c.fillRect(0, H * lac - u, W, 1.3 * u); };
      const bois2 = c => { foret(c, [[.62, .752], [.76, .728], [.9, .7], [1.06, .662]], .05, 16, 44, 9, .5); foret(c, [[-.06, .695], [.08, .718], [.2, .742], [.3, .756]], .05, 16, 40, 12, .5); };
    return scene('Les montagnes', '', 61, cielP(P, hz, x), ajoute(P, hz, [[.6, loin], [0, grande], [0, bois1], [0, bois2],
      miroir(lac, { etire: 1.05, amp: sn ? 0 : 1.5, f1: 8, f2: 17, v: sn ? 0 : .8, force: .5, ride: P.reflet, teinte: [melange(P.ciel[2], om, .35), melange(P.ciel[1], s3, .45)], rides: false }),
      ...(sn ? [[0, glace], reflGel(lac), reflet(lac, x, P.reflet, sa ? 0 : .3)] : [{ vivant: fils(lac, P.reflet, x, { large: .8, force: P.force * .45, n: 110 }) }, reflet(lac, x, P.reflet, sa ? 0 : lun ? .75 : .8), houle(lac, melange(P.reflet, P.ciel[2], .4))]),
      ...(mouille(P) ? [ronds(lac)] : [])], 2, x, undefined, sn ? undefined : { eau: [.78, .99] }), P.etoiles); };
  const VALLEE = m => { const B = MOMENTS[m], lun = B.astre.lune, hz = .6, x = .82;
    const P = { ...B, astre: { ...B.astre, x, dy: Math.max(B.astre.dy, .29) } };
    const brume = melange(P.ciel[4], P.ciel[3], .35), [roc, om, snow, s1, s2, s3] = TEINTES[m], sn = P.meteo === 'neige';
    const { air, lac, XY, massif, nappe, foret, glace } = versants(P, brume, roc, om, snow, sn, s3), sa = P.astre.sans;
      /* vu de haut : des chaînes les unes derrière les autres, la brume entre elles, une rivière qui serpente au fond */
      const haute = c => { massif(c, { air: sn ? .22 : .42, graine: 23, pied: .66, sommet: [.34, .33], nervures: 0, rude: .19, crete: [[-.12, .56], [.04, .46], [.12, .48], [.22, .385], [.27, .4], [.34, .325], [.42, .42], [.5, .4], [.6, .5], [.68, .47], [.78, .405], [.84, .45], [.92, .43], [1.12, .55]],
          faces: [[[.34, .325], [.27, .4], [.22, .385], [.12, .48], [.04, .46], [-.12, .56], [-.12, .7], [.16, .7], [.2, .55], [.27, .48], [.32, .4]], [[.5, .4], [.47, .48], [.54, .56], [.56, .7], [.42, .7], [.45, .52], [.42, .42]], [[.78, .405], [.68, .47], [.6, .5], [.66, .7], [.74, .7], [.72, .53], [.77, .47]], [[.92, .43], [.84, .45], [.81, .55], [.83, .7], [.93, .7], [.89, .55]]],
          neige: [[-.12, .56], [.04, .52], [.12, .55], [.2, .46], [.25, .51], [.3, .43], [.34, .5], [.39, .44], [.45, .5], [.52, .47], [.6, .55], [.7, .52], [.77, .48], [.82, .54], [.9, .49], [1.12, .57]] }); nappe(c, .565, .085, .92); };
      const lumiere = lun ? P.astre.halo : melange(P.astre.halo, '#ffffff', .15);
      const chaine = (c, pts, k, graine, brumeY, forets) => { const q = brise(XY(pts), graine, .14, 5), top = Math.min(...q.map(p => p[1])); trace(c, q); c.lineTo(q[q.length - 1][0], H + 9); c.lineTo(q[0][0], H + 9); c.closePath(); const base = sn ? melange(om, '#1d3050', .25 * (1 - k)) : melange(om, s3, 1 - k);
        c.fillStyle = lin(c, 0, top, 0, top + H * .17, [[0, air(base, k)], [1, air(base, Math.min(1, k + .3))]]); c.fill();
        if (!sn) { c.save(); trace(c, q); c.strokeStyle = rgba(snow, .5 * (1 - k)); c.lineWidth = 2 * u; c.stroke(); c.restore(); }
        const yDe = X => { for (let i = 1; i < q.length; i++) if (q[i][0] >= X) { const [ax, ay] = q[i - 1], [bx, by] = q[i]; return ay + (by - ay) * Math.max(0, Math.min(1, (X - ax) / (bx - ax || 1))); } return q[q.length - 1][1]; };
        for (let n = 0; n < 3; n++) { const cf = air(n % 2 ? melange(base, snow, .1) : base, k); pinede(c, X => yDe(X) + n * forets[1] * u * .6, -.02, 1.02, forets[0], forets[1], cf, graine + n * 5, forets[2], false, sn ? cf : air(melange(base, snow, .2), k)); }
        nappe(c, brumeY, .05, .75); };
      const Y0 = .668, chemin = [[.67, Y0, .007], [.56, .692, .014], [.67, .722, .024], [.45, .765, .042], [.55, .825, .072], [.37, .905, .12], [.44, 1.03, .2]];
      const bord = s => chemin.map(([a, b, l]) => [W * (a + s * l), H * b]);
      const lit = c => { const trc = (q, neuf) => { if (neuf) { c.beginPath(); c.moveTo(...q[0]); } else c.lineTo(...q[0]); for (let i = 1; i < q.length - 1; i++) c.quadraticCurveTo(q[i][0], q[i][1], (q[i][0] + q[i + 1][0]) / 2, (q[i][1] + q[i + 1][1]) / 2); c.lineTo(...q[q.length - 1]); }; trc(bord(-1), true); trc(bord(1).reverse(), false); c.closePath(); };
      /* le milieu et la demi-largeur de la rivière à la profondeur q (0 au fond, 1 au premier plan) */
      const au = q => { const n = chemin.length - 1, z = Math.min(.999, q) * n, j = Math.floor(z), f = z - j, [a, b, l] = chemin[j], [a2, b2, l2] = chemin[j + 1]; return [W * (a + (a2 - a) * f), H * (b + (b2 - b) * f), W * (l + (l2 - l) * f)]; };
      const pre = melange(s1, lumiere, lun ? .1 : .16), creux = melange(s3, '#14102c', .2);
      const terre = lun ? melange(s2, '#3c2c50', .4) : melange(s1, saison === 'automne' ? '#8c4428' : '#c49468', .62);
      const val = c => { const q = brise(XY([[-.1, .655], [.16, .675], [.4, .652], [.66, .668], [.86, .648], [1.1, .665]]), 31, .12);
        c.fillStyle = lin(c, 0, H * .65, 0, H, sn ? [[0, air(melange(snow, om, .3), .3)], [.5, melange(snow, om, .12)], [1, melange(snow, om, .42)]] : [[0, air(pre, .3)], [.3, melange(s1, s2, .5)], [.7, s2], [1, s3]]);
        trace(c, q); c.lineTo(W + 9, H + 9); c.lineTo(-9, H + 9); c.fill();
        /* des collines les unes devant les autres, comme les dunes : une crête à la lumière, un versant qui s'assombrit */
        const COLLINES = [[.69, .014, 1.1, .5], [.722, .022, 3.9, .1], [.765, .03, 2.2, .75], [.815, .036, 5.4, .25], [.875, .042, 0.7, .65], [.945, .048, 3.1, .15]];
        COLLINES.forEach(([y, a, ph, sommet], i) => { const pts = []; for (let k = -1; k <= 25; k++) { const X = k / 24; pts.push([W * X, H * (y - a * Math.exp(-(((X - sommet) / .3) ** 2)) - a * .5 * Math.sin(X * 4.2 + ph))]); }
          const top = Math.min(...pts.map(p => p[1])), forme = () => { trace(c, pts); c.lineTo(W * 1.1, H + 9); c.lineTo(-W * .1, H + 9); c.closePath(); };
          const lumi = sn ? melange(snow, lumiere, .2) : melange(pre, lumiere, i % 2 ? .22 : .1), corps = sn ? melange(snow, om, .2) : i % 3 === 1 ? melange(s1, terre, .45) : melange(s1, s2, .45), ombre = sn ? melange(snow, om, .48) : melange(s3, creux, i / 8);
          forme(); c.fillStyle = lin(c, 0, top, 0, top + H * .12, [[0, lumi], [.28, corps], [1, ombre]]); c.fill();
          c.save(); forme(); c.clip(); c.filter = `blur(${9 * u}px)`;
          /* le versant à l'ombre, sous le sommet */
          c.fillStyle = rgba(ombre, .55); c.beginPath(); c.moveTo(W * sommet, H * (y - a * 1.4)); c.bezierCurveTo(W * (sommet - .08), H * (y + .02), W * (sommet - .02), H * (y + .05), W * (sommet - .2), H * (y + .12)); c.lineTo(W * (sommet - .7), H * (y + .12)); c.lineTo(W * (sommet - .45), H * y); c.fill();
          if (!sn && i % 2 === 0) { c.fillStyle = rgba(terre, .55); for (const [dx, dy, l] of [[.22, .035, .2], [-.3, .05, .14]]) lame(c, W * (sommet + dx), H * (y + dy), W * l, H * .012); }
          if (saison === 'printemps' || saison === 'automne') { c.fillStyle = rgba(saison === 'printemps' ? '#ffd0e0' : '#ffb040', lun ? .18 : .42); for (const [dx, dy, l] of [[-.12, .03, .13], [.34, .045, .1]]) lame(c, W * (sommet + dx), H * (y + dy), W * l, H * .009); }
          c.restore(); });
        /* la lune ou le soleil posent leur lumière sur les prés */
        c.save(); c.translate(W * .72, H * .7); c.scale(1, .5); halo(c, 0, 0, W * .7, lumiere, P.astre.sans ? .08 : lun ? .3 : .22); c.restore();
        nappe(c, .668, .028, .65); };
      const riviere = c => { c.save(); lit(c); c.strokeStyle = sn ? rgba(snow, .9) : rgba(creux, .6); c.lineWidth = 4 * u; c.lineJoin = 'round'; c.stroke();
        lit(c); c.fillStyle = lin(c, 0, H * Y0, 0, H, [[0, melange(P.reflet, P.ciel[4], .3)], [.25, P.ciel[3]], [.6, P.ciel[2]], [1, P.ciel[1]]]); c.fill(); c.restore(); };
      let vu = null;
      const eauVive = t => { const y0 = Math.round(H * Y0), fond = H - y0, src = Math.round(Math.min(y0, fond * 1.25));
        if (!vu || vu[0].width !== Math.ceil(W / (sn ? 6 : 1)) ) vu = toileN(W / (sn ? 6 : 1), sn ? src / 16 : src);
        vu[1].clearRect(0, 0, vu[0].width, vu[0].height); vu[1].drawImage(toile, 0, y0 - src, W, src, 0, 0, vu[0].width, vu[0].height);
        g.save(); lit(g); g.clip();
        g.save(); g.translate(0, y0); g.scale(1, -1); g.globalAlpha = sn ? .6 : .8;
        if (sn) g.drawImage(vu[0], 0, -fond, W, fond);
        else { const pas = Math.max(2, Math.round(2 * u)); for (let y = 0; y < fond; y += pas) { const d = y / fond, sy = Math.max(0, src - (y + pas) * (src / fond)); g.drawImage(vu[0], 0, sy, W, pas * src / fond + 1, Math.sin(y / (7 * u) - t * 1.1) * (.5 + 4 * d) * u - 5 * u, -y - pas, W + 10 * u, pas + 1); } }
        g.restore();
        if (sn) { g.fillStyle = lin(g, 0, y0, 0, H, [[0, rgba(snow, .3)], [.5, rgba(melange(snow, P.ciel[2], .6), .4)], [1, rgba(melange(snow, P.ciel[1], .6), .55)]]); g.fillRect(0, y0, W, fond); }
        else { g.fillStyle = lin(g, 0, y0, 0, H, [[0, rgba(P.ciel[3], 0)], [1, rgba(melange(P.ciel[1], creux, .3), .45)]]); g.fillRect(0, y0, W, fond); }
        /* la traînée de lumière, comme sur la mer : de fins traits effilés qui scintillent au milieu du courant */
        if (!P.astre.sans) { g.globalCompositeOperation = 'screen'; g.fillStyle = P.reflet; const r = de(89); for (let i = 0; i < 4; i++) r();
          for (let i = 0; i < 140; i++) { const q = r() ** 1.1, a = (r() + r() + r() - 1.5) / 1.5, ph = r() * TAU, v = .35 + .8 * r(), [X, Y, l] = au(q);
            g.globalAlpha = Math.max(0, (.36 + .36 * Math.sin(t * v + ph)) * (1 - Math.abs(a) * .5) * (sn ? .45 : 1));
            lame(g, X + a * l * .7 + Math.sin(t * v * .6 + ph) * (1 + 4 * q) * u, Y + (r() - .5) * 4 * u, Math.min(l * .5, (2.5 + 15 * r() ** 2 + 5 * q) * u), (.45 + .45 * q) * u); } }
        g.restore(); };
      /* des bouquets d'arbres comme dans la nature : un grand, des plus petits serrés autour, leur ombre couchée loin de la lumière */
      const bois = sn ? melange(om, '#14243f', .5) : melange(s3, '#0c1830', .25);
      const bouquet = (c, px, py, n, h0, graine) => { const r = de(graine * 271 + 9); for (let i = 0; i < 6; i++) r(); const d = Math.max(0, (py - .66) / .34), k = Math.max(.03, .34 - d * .7), col = air(bois, k), clair = air(melange(bois, lumiere, lun ? .2 : .34), k), arbres = [];
        for (let i = 0; i < n; i++) { const h = h0 * u * (i ? .35 + .5 * r() : 1); arbres.push([W * px + (i ? (r() - .5) * h0 * u * (.35 + n * .16) : 0), H * py + (i ? (r() - .4) * h0 * u * .24 : 0), h, Math.floor(r() * 5)]); }
        for (const [x, y, h] of arbres) { c.save(); c.translate(x - h * .3, y); c.scale(1, .17); halo(c, 0, 0, h * .55, sn ? '#41598c' : '#0a0c22', .6, 'source-over'); c.restore(); }
        for (const [x, y, h, v] of arbres.sort((a, b) => a[1] - b[1])) pousse(c, x, y, h, col, clair, sn, v); };
      const BOUQUETS = [[.16, .694, 7, 17], [.4, .685, 3, 11], [.9, .69, 8, 18], [.78, .712, 4, 14], [.27, .732, 5, 27], [.05, .752, 6, 36], [.86, .762, 6, 40], [.73, .805, 3, 30], [.17, .83, 4, 58], [.93, .862, 5, 76], [.05, .93, 4, 104], [.86, .985, 3, 96], [.62, .7, 4, 13], [.1, .72, 4, 22], [.96, .72, 5, 24], [.66, .775, 2, 36], [.26, .9, 2, 50]];
      const bosquets = c => { BOUQUETS.forEach(([px, py, n, h], i) => bouquet(c, px, py, n, h, i + 3)); };
      const c3 = c => chaine(c, [[-.1, .56], [.08, .6], [.24, .575], [.42, .64], [.6, .655], [.76, .6], [.9, .615], [1.1, .56]], .5, 51, .665, [3, 10, .55]);
    return scene('La vallée', '', 67, cielP(P, hz, x), ajoute(P, hz, [[.6, haute], [0, c3], [0, val], [0, riviere], { vivant: eauVive }, [0, bosquets]], 2, x, undefined, { sol: [.76, .98] }), P.etoiles); };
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
    /* la saison change la couleur des nuages : or en automne, rose au printemps, bleu de glace en hiver */
    const [ts, fs] = { automne: ['#ffac54', .42], printemps: ['#ff9cc4', .38], hiver: ['#cfe6ff', .5] }[saison] || ['#ffffff', 0], f = calmeN ? fs * .45 : fs, teinte = c => melange(c, ts, f);
    const loin = k => teinte(melange(clairN(k), P.ciel[4], (1 - k) * .5));
    const p = [[.645, 30, 0, 3, 3, .5], [.69, 52, .25, 21, 6, .3], [.765, 76, .5, 44, 11, 0], [.87, 104, .75, 67, 19, 0], [1.0, 128, 1, 90, 30, .5]]
      .map(([y, taille, k, graine, v, flou]) => defile(y, taille, loin(k), melange(melange(ombreN(k), ts, f * .35), P.ciel[4], (1 - k) * .35), graine, v, flou, sens));
    const fond = c => { ciel5(c, P, hz + .04); astreP(c, P, hz, x); };
    return scene('Au-dessus des nuages', '', 137, fond, ajoute(P, hz, calmeN ? p : [...p, lueurP(P, hz, x)], undefined, x, undefined, undefined, true), P.etoiles, grains(P, .5, 90)); };
