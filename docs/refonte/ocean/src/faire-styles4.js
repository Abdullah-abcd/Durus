/* Assemble ../styles4.html : la page d'index.html, les images peintes par peints/*.py (sorties dans /tmp/st9), ce qui bouge dans styles4.js. */
const fs = require('fs'), D = __dirname + '/', lit = f => fs.readFileSync(D + f, 'utf8');
/* images4.json et vignettes-styles4.json : faits par peints/images.py */
let styles = 'const IMAGES = ' + lit('images4.json') + ';\n' + lit('styles4.js'); let peintre = lit('peintre3.js');
/* le vent ne touche que les feuillages (repère b) ; l'eau ondule */
const rp = (a, b) => { if (!peintre.includes(a)) throw Error('absent : ' + a); peintre = peintre.replace(a, () => b); }; rp('f.r*(sin(T*1.1', 'f.b*(sin(T*1.1'); rp('l.vent ?', "l.vent === 2 ? 'g+=vec2(1.,.30)*f.b*((n(vec2(p.x*14.+T*.25,p.y*120.+T*.55))-.5)*.0070+(n(vec2(p.x*5.-T*.2,p.y*40.-T*.35))-.5)*.0060);' : l.vent ?");
(async () => {
  let h = fs.readFileSync(D + '../index.html', 'utf8'); const rem = (a, b) => { const n = h.split(a).length - 1; if (n !== 1) throw Error(n + ' fois : ' + String(a).slice(0, 80)); h = h.replace(a, () => b); };
  const entre = (a, z, b) => { const i = h.indexOf(a), j = h.indexOf(z, i); if (i < 0 || j < 0) throw Error('absent : ' + a); h = h.slice(0, i) + b + h.slice(j); };
  h = h.replace(/<title>[^<]*/, '<title>Une manière, quatre lieux (maquette)').replaceAll('74px', '128px').replaceAll('max-height:774px', 'max-height:800px');
  rem('</style>', '\n' + lit('styles.css') + '#choix nav#rang{justify-content:space-around}#choix nav#rang button{width:70px}#lieux{visibility:hidden}\n' + '</style>');
  rem('<nav id="rang" aria-label="Paysages"></nav>', '<div id="choix"><div id="ligne"><nav id="lieux" aria-label="Paysages"></nav><button id="aime"></button></div><nav id="rang" aria-label="Styles"></nav></div>');
  rem(lit('scenes.js'), styles + peintre); rem(lit('vignettes.json'), lit('vignettes-styles4.json'));
  rem('L = Paysages.LISTE,', 'L = Styles.LISTE, S = Styles.S, lieu = Styles.lieu,'); rem("$('#voile'), fixe = $('#image'); let gl = null, prg = {},", "$('#voile'), fixe = $('#image'); let gl = null, P = null,");
  entre('const prepare = () =>', 'const boucle = ms', `const prepare = () => { P = Peintre(gl); };
const programme = k => P.pret(k);
const peins = k => { const w = toile.clientWidth, h = toile.clientHeight, q = Math.min(2, devicePixelRatio || 1) * ech, W = Math.round(w * q), H = Math.round(h * q); if (!W || !H) return false; if (toile.width !== W || toile.height !== H) { toile.width = W; toile.height = H; } return P.peins(k, W, H, T, V); };
`);
  rem('if (!prg[n]) programme(n);', 'programme(n);');
  entre('const rang = $(', 'const tourne = d', lit('page-styles.js').replaceAll('styles-lieu', 'styles4-lieu').replaceAll('styles-aimes', 'styles4-aimes').replace('J’aime le style ', 'J’aime : ')); 
  rem("rang.addEventListener('click', e => { const b = e.target.closest('button'); if (b) va(b.dataset.k); });", "rang.addEventListener('click', e => { const b = e.target.closest('button'); if (b) va(b.dataset.s + '-' + (dernier[b.dataset.s] || Object.keys(S[b.dataset.s].lieux)[0])); }); lieux.addEventListener('click', e => { const b = e.target.closest('button'); if (b) va(b.dataset.k); });");
  rem('`url(${VIGNETTES[veut]})`', '`url(${lieu[veut].img[0]})`'); rem('filter:blur(6px);transform:scale(1.04)', '');
  h = h.replaceAll("'ocean-paysage'", "'styles4-lieu'"); rem('rates: L.filter(k => prg[k]?.rate)', 'rates: P ? Object.keys(P.prg).filter(k => P.prg[k].rate) : [], aimes: [...aimes]'); rem('Ici, on choisit le paysage', 'Ici, on choisit le lieu');
  fs.writeFileSync(D + '../styles4.html', h); console.log('styles4.html', Math.round(h.length / 1024) + ' Ko');
})();
