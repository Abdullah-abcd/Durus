/* Assemble ../styles3.html : la page d'index.html, les images peintes par peints/*.py (sorties dans /tmp/st8), ce qui bouge dans styles3.js. */
const fs = require('fs'), D = __dirname + '/', lit = f => fs.readFileSync(D + f, 'utf8');
/* images3.json et vignettes-styles3.json : faits par peints/images.py */
const styles = 'const IMAGES = ' + lit('images3.json') + ';\n' + lit('styles3.js'), peintre = lit('peintre3.js');
(async () => {
  let h = fs.readFileSync(D + '../index.html', 'utf8'); const rem = (a, b) => { const n = h.split(a).length - 1; if (n !== 1) throw Error(n + ' fois : ' + String(a).slice(0, 80)); h = h.replace(a, () => b); };
  const entre = (a, z, b) => { const i = h.indexOf(a), j = h.indexOf(z, i); if (i < 0 || j < 0) throw Error('absent : ' + a); h = h.slice(0, i) + b + h.slice(j); };
  h = h.replace(/<title>[^<]*/, '<title>Quatre manières de dessiner (maquette)').replaceAll('74px', '128px').replaceAll('max-height:774px', 'max-height:800px');
  rem('</style>', '\n' + lit('styles.css') + '#choix nav#rang{justify-content:space-around}#choix nav#rang button{width:70px}\n' + '</style>');
  rem('<nav id="rang" aria-label="Paysages"></nav>', '<div id="choix"><div id="ligne"><nav id="lieux" aria-label="Paysages"></nav><button id="aime"></button></div><nav id="rang" aria-label="Styles"></nav></div>');
  rem(lit('scenes.js'), styles + peintre); rem(lit('vignettes.json'), lit('vignettes-styles3.json'));
  rem('L = Paysages.LISTE,', 'L = Styles.LISTE, S = Styles.S, lieu = Styles.lieu,'); rem("$('#voile'), fixe = $('#image'); let gl = null, prg = {},", "$('#voile'), fixe = $('#image'); let gl = null, P = null,");
  entre('const prepare = () =>', 'const boucle = ms', `const prepare = () => { P = Peintre(gl); };
const programme = k => P.pret(k);
const peins = k => { const w = toile.clientWidth, h = toile.clientHeight, q = Math.min(2, devicePixelRatio || 1) * ech, W = Math.round(w * q), H = Math.round(h * q); if (!W || !H) return false; if (toile.width !== W || toile.height !== H) { toile.width = W; toile.height = H; } return P.peins(k, W, H, T, V); };
`);
  rem('if (!prg[n]) programme(n);', 'programme(n);');
  entre('const rang = $(', 'const tourne = d', lit('page-styles.js').replaceAll('styles-lieu', 'styles3-lieu').replaceAll('styles-aimes', 'styles3-aimes')); 
  rem("rang.addEventListener('click', e => { const b = e.target.closest('button'); if (b) va(b.dataset.k); });", "rang.addEventListener('click', e => { const b = e.target.closest('button'); if (b) va(b.dataset.s + '-' + (dernier[b.dataset.s] || Object.keys(S[b.dataset.s].lieux)[0])); }); lieux.addEventListener('click', e => { const b = e.target.closest('button'); if (b) va(b.dataset.k); });");
  rem('`url(${VIGNETTES[veut]})`', '`url(${lieu[veut].img[0]})`'); rem('filter:blur(6px);transform:scale(1.04)', '');
  h = h.replaceAll("'ocean-paysage'", "'styles3-lieu'"); rem('rates: L.filter(k => prg[k]?.rate)', 'rates: P ? Object.keys(P.prg).filter(k => P.prg[k].rate) : [], aimes: [...aimes]'); rem('Ici, on choisit le paysage', 'Ici, on choisit le style');
  fs.writeFileSync(D + '../styles3.html', h); console.log('styles3.html', Math.round(h.length / 1024) + ' Ko');
})();
