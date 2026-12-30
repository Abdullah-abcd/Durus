/* Prend l'écran d'écoute de la maquette 12 tel qu'il est : son HTML, et seulement les règles CSS dont il se sert. Écrit ecran.json */
const { chromium } = require('playwright'), fs = require('fs'), M = __dirname + '/../../maquette-12';
(async () => {
  const b = await chromium.launch({ executablePath: process.env.CHROME || undefined }), p = await b.newPage({ viewport: { width: 390, height: 844 } });
  await p.route('**/*.css', r => r.continue()); await p.goto('file://' + fs.realpathSync(M) + '/index.html'); await p.waitForTimeout(500);
  /* les feuilles de style locales ne se lisent pas en file:// : on les remet en ligne */
  const css = [...fs.readFileSync(M + '/index.html', 'utf8').matchAll(/href="([^"]+\.css)"/g)].map(x => fs.readFileSync(M + '/' + x[1], 'utf8'));
  const R = await p.evaluate(async css => {
    document.querySelectorAll('.enliste').forEach(e => e.classList.remove('enliste')); const T = document.querySelector('#tel');
    const DOMS = [], prends = () => DOMS.push(T.cloneNode(true)), dort = ms => new Promise(r => setTimeout(r, ms));
    MiniApp.monter(T, {}, { demo: 'deuxlignes' }); await dort(900); const html = T.querySelector('.vue').innerHTML; prends();
    T.querySelector('[data-a="trad"]').click(); await dort(500); prends(); T.querySelector('[data-a="motp:0:3"]').click(); await dort(300); prends();
    T.querySelector('[data-a="film:joue"]').click(); await dort(500); const joue = T.querySelector('.disque').innerHTML; prends(); MiniApp.monter(T, {}, { demo: 'peudemots' }); await dort(500); prends();
    for (const d of DOMS.slice()) { const c = d.cloneNode(true); c.querySelector('.app').classList.add('nu'); c.querySelector('.st').classList.add('arseul', 'vient'); c.querySelectorAll('.stl button').forEach((x, i) => { x.classList.add('lu1', 'ici1', 'vient'); if (i % 2) x.classList.add('foc'); }); c.querySelectorAll('.strad i').forEach((x, i) => x.classList.add('dit1', 'la1', i % 2 ? 'v' : 'z')); c.querySelector('.dit').hidden = false; DOMS.push(c); }
    const page = document.createElement('div'); page.id = 'page'; const cadre = document.createElement('div'); page.append(cadre); document.body.append(page); DOMS.forEach(d => cadre.append(d)); document.querySelectorAll('#page')[0].remove();
    const anims = new Set(), sert = sel => sel.split(/,(?![^(]*\))/).filter(s => { const x = s.replace(/::[\w-]+(\([^)]*\))?/g, '').replace(/:(hover|active|focus-visible|focus|disabled)/g, '').trim() || '*'; if (/^(\*|html|body|:root)$/.test(x)) return true; try { return !!document.querySelector(x); } catch { return false; } });
    const lis = L => [...L].map(r => { if (r instanceof CSSStyleRule) { const s = sert(r.selectorText); if (!s.length) return ''; (r.style.cssText.match(/animation(?:-name)?:\s*[^;]+/g) || []).forEach(x => x.split(/[\s:,]+/).forEach(w => anims.add(w))); return s.join(',') + '{' + r.style.cssText + '}'; } if (r instanceof CSSKeyframesRule) return '\u0001' + r.name + '\u0002' + r.cssText + '\u0003'; if (r instanceof CSSFontFaceRule) return r.cssText; if (r.cssRules) { const i = lis(r.cssRules); return i ? r.cssText.slice(0, r.cssText.indexOf('{')) + '{' + i + '}' : ''; } return ''; }).join('');
    let out = ''; for (const c of css) { const s = new CSSStyleSheet(); s.replaceSync(c); out += lis(s.cssRules); }
    out = out.replace(/\u0001([^\u0002]*)\u0002([^\u0003]*)\u0003/g, (_, n, t) => anims.has(n) ? t : '');
    return { html, joue, pause: DOMS[0].querySelector('.disque').innerHTML, css: out };
  }, css);
  fs.writeFileSync(__dirname + '/ecran.json', JSON.stringify(R)); console.log(Object.entries(R).map(([k, v]) => k + ' ' + v.length).join(', ')); await b.close();
})();
