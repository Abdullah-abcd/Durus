/* Assemble ../index.html : une seule page, sans rien d'autre à charger. VIGNETTES=1 refait aussi les petites images. */
const fs = require('fs'), M = __dirname + '/../../maquette-12/', D = __dirname + '/', lit = f => fs.readFileSync(f, 'utf8'), b64 = (f, t) => `data:${t};base64,` + fs.readFileSync(f).toString('base64');
(async () => {
  if (process.env.VIGNETTES || !fs.existsSync(D + 'vignettes.json')) {
    const { chromium } = require('playwright'), b = await chromium.launch({ executablePath: process.env.CHROME || undefined, args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] }), p = await b.newPage();
    await p.addScriptTag({ path: D + 'scenes.js' });
    const v = await p.evaluate(() => { const r = {}, W = 624, H = 1350, c = document.createElement('canvas'), gl = c.getContext('webgl', { preserveDrawingBuffer: true, antialias: false }), o = document.createElement('canvas'); c.width = W; c.height = H; o.width = 156; o.height = 338; gl.bindBuffer(34962, gl.createBuffer()); gl.bufferData(34962, new Float32Array([-1, -1, 3, -1, -1, 3]), 35044); gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, 5126, false, 0, 0); gl.viewport(0, 0, W, H);
      Paysages.LISTE.forEach((k, i) => { const p = gl.createProgram(); for (const [t, s] of [[35633, 'attribute vec2 a;void main(){gl_Position=vec4(a,0.,1.);}'], [35632, Paysages.code(k)]]) { const h = gl.createShader(t); gl.shaderSource(h, s); gl.compileShader(h); gl.attachShader(p, h); } gl.bindAttribLocation(p, 0, 'a'); gl.linkProgram(p); gl.useProgram(p); gl.uniform2f(gl.getUniformLocation(p, 'R'), W, H); gl.uniform1f(gl.getUniformLocation(p, 'T'), 120); gl.uniform1f(gl.getUniformLocation(p, 'G'), i + 3); gl.drawArrays(4, 0, 3); const g = o.getContext('2d'); g.imageSmoothingQuality = 'high'; g.drawImage(c, 0, 0, 156, 338); r[k] = o.toDataURL('image/webp', .72); }); return r; });
    fs.writeFileSync(D + 'vignettes.json', JSON.stringify(v)); await b.close();
  }
  const R = JSON.parse(lit(D + 'ecran.json')), V = lit(D + 'vignettes.json'), E = lit(M + 'lot-e.js');
  const css = R.css.replace(/@media \(max-height: 700px\)/g, '@media (max-height:774px)').replace(/url\("?(f\/[^")]+)"?\)/g, (_, f) => `url(${b64(M + f, 'font/woff2')})`).replace(/(?<!-webkit-)backdrop-filter:\s*([^;}]+)/g, '-webkit-backdrop-filter:$1;backdrop-filter:$1');
  const html = R.html.replace(/(class="vsav rondv") style="[^"]*"/, '$1').replace(/(id="av") style="[^"]*"/, '$1').replace('img/fawzan.jpeg', b64(M + 'img/fawzan.jpeg', 'image/jpeg')).replace(/<div class="bsl">.*?<\/div><\/div>/s, x => x);
  /* les phrases d'exemple et la voix viennent de la maquette, sans une lettre changée */
  const i = E.indexOf('const PAGES = ['), pages = E.slice(i, E.indexOf('const TOUS', i)), a = E.indexOf('let niv = 0, lent = 0'), z = E.indexOf('  BLOC.voix = ', a);
  let voix = E.slice(a, z).replace(/  function force\(ms\) \{[^]*?\n  \}\n/, `  function force(ms) {
    if (!joue()) return 0; const t = temps0(); if (t !== dernierT) { dernierT = t; quand = ms; }
    const o = pos(t + Math.min(.22, (ms - quand) / 1000)); if (!o.parle) return .03;
    const c = o.i + ':' + o.k; if (c !== dernierMot) { dernierMot = c; if (o.k >= 0) goutte = PAGES[o.p].m[o.k].n ? 2.6 : 1.2; }
    return .22 + .78 * Math.exp(-(((o.x - .38) / .3) ** 2)) * (.82 + .18 * Math.sin(ms / 47));
  }
`).replace(/if \(window\.Fonds\?\.actif\) \{.*else paysage\(ms\);/, '');
  if (/Fonds|paysage\(|ici\(\)/.test(voix)) throw Error('la voix de la maquette a changé');
  const js = `const VIGNETTES=${V},PAUSE=${JSON.stringify(R.pause)},JOUE=${JSON.stringify(R.joue)},COCHE='<svg class="ic" viewBox="0 0 24 24" aria-hidden="true"><path d="M5 12.5l4.5 4.5L19 7.5"/></svg>';\n${pages}\n` + lit(D + 'page.js').replace('/*VOIX*/', () => voix);
  fs.writeFileSync(D + '../index.html', `<!DOCTYPE html>
<html lang="fr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"><meta name="theme-color" content="#06101a"><title>Les paysages, dans la langue de l’océan (maquette)</title>
<style>${css}\n${lit(D + 'page.css')}</style></head><body>
<div id="page"><div id="fondp" aria-hidden="true"><div id="image"></div><canvas id="toile"></canvas><canvas id="voile"></canvas></div>
<main id="tel" aria-label="Écran d’écoute"><div class="app nuit ty-plein viv hn" data-tx="0"><div class="brume"></div><div class="vue">${html}</div></div></main>
<div id="nom" role="status"></div><nav id="rang" aria-label="Paysages"></nav></div>
<script>${lit(D + 'scenes.js')}</script>
<script>${js}</script></body></html>`);
  console.log('index.html', Math.round(fs.statSync(D + '../index.html').size / 1024) + ' Ko');
})();
