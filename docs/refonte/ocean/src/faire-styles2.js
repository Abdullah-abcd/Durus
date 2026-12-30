/* Assemble ../styles2.html à partir de la même page que index.html (faire.js d'abord). VIGNETTES=1 refait les petites images. */
const fs = require('fs'), D = __dirname + '/', lit = f => fs.readFileSync(D + f, 'utf8');
const scenes = lit('scenes.js').replace('return { LISTE,', 'return { COMMUN, EAU, LISTE,'), styles = lit('pinceau.js') + lit('styles2.js'), peintre = lit('peintre2.js');
(async () => {
  if (process.env.VIGNETTES || !fs.existsSync(D + 'vignettes-styles2.json')) {
    const { chromium } = require('playwright'), b = await chromium.launch({ executablePath: process.env.CHROME || undefined, args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] }), p = await b.newPage();
    for (const content of [scenes, styles, peintre]) await p.addScriptTag({ content });
    const v = await p.evaluate(() => { const c = document.createElement('canvas'), P = Peintre(c.getContext('webgl', { preserveDrawingBuffer: true })), o = document.createElement('canvas'), r = {}; c.width = 624; c.height = 1350; o.width = 156; o.height = 338; for (const k of Styles.LISTE) { let x, t = Date.now(); while (!(x = P.pret(k)) && Date.now() - t < 3e4); if (!x || x.rate) throw Error(k + ' ' + x?.err); P.peins(k, 624, 1350, 120, 0); const g = o.getContext('2d'); g.imageSmoothingQuality = 'high'; g.drawImage(c, 0, 0, 156, 338); r[k] = o.toDataURL('image/webp', .74); } return r; });
    fs.writeFileSync(D + 'vignettes-styles2.json', JSON.stringify(v)); await b.close();
  }
  let h = fs.readFileSync(D + '../index.html', 'utf8'); const rem = (a, b) => { const n = h.split(a).length - 1; if (n !== 1) throw Error(n + ' fois : ' + String(a).slice(0, 80)); h = h.replace(a, () => b); };
  const entre = (a, z, b) => { const i = h.indexOf(a), j = h.indexOf(z, i); if (i < 0 || j < 0) throw Error('absent : ' + a); h = h.slice(0, i) + b + h.slice(j); };
  h = h.replace(/<title>[^<]*/, '<title>Quatre styles à essayer (maquette)').replaceAll('74px', '128px').replaceAll('max-height:774px', 'max-height:800px');
  rem('</style>', '\n' + lit('styles.css') + '#choix nav#rang{justify-content:space-around}#choix nav#rang button{width:70px}\n' + '</style>');
  rem('<nav id="rang" aria-label="Paysages"></nav>', '<div id="choix"><div id="ligne"><nav id="lieux" aria-label="Paysages"></nav><button id="aime"></button></div><nav id="rang" aria-label="Styles"></nav></div>');
  rem(lit('scenes.js'), scenes + styles + peintre); rem(lit('vignettes.json'), lit('vignettes-styles2.json'));
  rem('L = Paysages.LISTE,', 'L = Styles.LISTE, S = Styles.S, lieu = Styles.lieu,'); rem("$('#voile'), fixe = $('#image'); let gl = null, prg = {},", "$('#voile'), fixe = $('#image'); let gl = null, P = null,");
  entre('const prepare = () =>', 'const boucle = ms', `const prepare = () => { P = Peintre(gl); };
const programme = k => P.pret(k);
const peins = k => { const w = toile.clientWidth, h = toile.clientHeight, q = Math.min(2, devicePixelRatio || 1) * ech, W = Math.round(w * q), H = Math.round(h * q); if (!W || !H) return false; if (toile.width !== W || toile.height !== H) { toile.width = W; toile.height = H; } return P.peins(k, W, H, T, V); };
`);
  rem('if (!prg[n]) programme(n);', 'programme(n);');
  entre('const rang = $(', 'const tourne = d', lit('page-styles.js').replaceAll('styles-lieu', 'styles2-lieu').replaceAll('styles-aimes', 'styles2-aimes').replaceAll("'choix/'", "'choix2/'").replaceAll("collection('choix')", "collection('choix2')")); 
  rem("rang.addEventListener('click', e => { const b = e.target.closest('button'); if (b) va(b.dataset.k); });", "rang.addEventListener('click', e => { const b = e.target.closest('button'); if (b) va(b.dataset.s + '-' + (dernier[b.dataset.s] || Object.keys(S[b.dataset.s].lieux)[0])); }); lieux.addEventListener('click', e => { const b = e.target.closest('button'); if (b) va(b.dataset.k); });");
  h = h.replaceAll("'ocean-paysage'", "'styles2-lieu'"); rem('rates: L.filter(k => prg[k]?.rate)', 'rates: P ? Object.keys(P.prg).filter(k => P.prg[k].rate) : [], aimes: [...aimes]'); rem('Ici, on choisit le paysage', 'Ici, on choisit le style');
  fs.writeFileSync(D + '../styles2.html', h); console.log('styles2.html', Math.round(h.length / 1024) + ' Ko');
})();
