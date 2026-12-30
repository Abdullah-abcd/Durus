/* Essai de la nature (fonds.js) : node essai-fonds.js [dossier de captures]. IMAGES=1 refait les images fixes de img/ avec les mêmes scènes (demande python3 et Pillow). */
const { chromium } = require('playwright'), { execFileSync } = require('child_process'), fs = require('fs');
const DOS = process.argv[2], ICI = __dirname;
/* image de img/ : [scène, graine] */
const IMAGES = { dattes: ['oasis', 7], the: ['feuille', 5], livres: ['aurore', 5], dunes: ['dunes', 8], 'dunes-nuit': ['dunes', 14], pierres: ['dunes', 5], monts: ['nuages', 6], pic: ['nuages', 8], route: ['etoiles', 4], lac: ['mer', 3], mer: ['mer', 14], eau: ['cascade', 5], 'lac-rose': ['oasis', 8] };
(async () => {
  const b = await chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] }); let rate = 0;
  const ok = (v, t) => { console.log((v ? 'ok    ' : 'ÉCHEC ') + t); if (!v) rate++; };
  const page = async (o, avant) => { const p = await b.newPage(o); p.err = []; p.on('pageerror', e => p.err.push(e.message)); p.on('console', m => m.type() === 'error' && p.err.push(m.text())); if (avant) await p.addInitScript(avant); return p; };
  const seul = async (o, avant) => { const p = await page(o, avant); await p.setContent('<style>body{margin:0;background:#000}canvas{position:absolute;inset:0;width:100%;height:100%}.avantf{display:none}</style><div id="f" style="position:fixed;inset:0"></div>'); await p.addScriptTag({ path: ICI + '/fonds.js' }); return p; };
  const montre = async (p, s, g) => { await p.evaluate(([s, g]) => { Fonds.montre(document.querySelector('#f'), s, g); }, [s, g]); await p.waitForFunction(s => Fonds.mesure().scene === s, s, { timeout: 30000 }); await p.waitForTimeout(900); };
  if (process.env.IMAGES) {
    const p = await seul({ viewport: { width: 640, height: 1200 } }); await p.evaluate(() => Fonds.qualite(1));
    for (const [n, [s, g]] of Object.entries(IMAGES)) { await montre(p, s, g); const t = `/tmp/${n}.png`; await p.screenshot({ path: t }); execFileSync('python3', ['-c', 'import sys;from PIL import Image;Image.open(sys.argv[1]).convert("RGB").save(sys.argv[2],quality=74,method=6)', t, `${ICI}/img/${n}.webp`]); console.log(n, fs.statSync(`${ICI}/img/${n}.webp`).size); }
    return b.close();
  }
  /* 1. chaque scène se dessine, bouge, et deux graines ne se ressemblent pas */
  let p = await seul({ viewport: { width: 360, height: 780 } }); const noms = await p.evaluate(() => Object.keys(Fonds.NOMS)); ok(noms.length === 12, '12 paysages');
  const vu = () => p.evaluate(() => new Promise(r => requestAnimationFrame(() => { const c = document.querySelector('.vivantf'), d = document.createElement('canvas'); d.width = 60; d.height = 130; const f = () => { const g = d.getContext('2d'); g.drawImage(c, 0, 0, 60, 130); const a = g.getImageData(0, 0, 60, 130).data; if (a.some((x, i) => i % 4 < 3 && x > 12)) r([...a]); else requestAnimationFrame(f); }; f(); })));
  const ecart = (a, b) => a.reduce((s, x, i) => s + Math.abs(x - b[i]), 0) / a.length;
  for (const s of noms) { await montre(p, s, 5); const a = await vu(); await p.waitForTimeout(1500); const c = await vu(), m = await p.evaluate(() => Fonds.mesure()); if (DOS) await p.screenshot({ path: `${DOS}/fond-${s}.png` }); await montre(p, s, 12); const d = await vu(); ok(ecart(a, c) > .1 && ecart(a, d) > 1, `${s} : bouge (${ecart(a, c).toFixed(2)}), change avec la vidéo (${ecart(a, d).toFixed(1)}), ${m.ips} images/s sans carte graphique, finesse ${m.echelle}`); }
  ok(!p.err.length, 'aucune erreur ' + p.err.join(' ')); await p.close();
  /* 2. animations réduites : une image, fixe */
  p = await seul({ viewport: { width: 360, height: 780 }, reducedMotion: 'reduce' }); await montre(p, 'mer', 5); const a = await p.screenshot(); await p.waitForTimeout(1200); ok(a.equals(await p.screenshot()), 'animations réduites : rien ne bouge'); await p.close();
  /* 3. sans WebGL : l'image fixe reste, sans erreur */
  p = await page({ viewport: { width: 360, height: 780 } }, () => { const g = HTMLCanvasElement.prototype.getContext; HTMLCanvasElement.prototype.getContext = function (t, o) { return /webgl/.test(t) ? null : g.call(this, t, o); }; });
  await p.goto('file://' + ICI + '/index.html'); await p.waitForTimeout(1500); ok(!p.err.length && await p.evaluate(() => !Fonds.actif && !!document.querySelector('.fond i')), 'sans WebGL : image fixe ' + p.err.join(' ')); await p.close();
  /* 4. dans l'appli : le fond reste après chaque changement d'écran ; le son s'allume, se coupe, se tait sous la voix */
  p = await page({ viewport: { width: 360, height: 780 } }); await p.goto('file://' + ICI + '/index.html'); await p.waitForTimeout(600); await p.addStyleTag({ content: '#liste{display:none!important}#tel{visibility:visible!important}' });
  const monte = async d => { await p.evaluate(d => MiniApp.monter(document.querySelector('#tel'), {}, d), d); await p.waitForTimeout(2600); }, son = () => p.evaluate(() => Fonds.etatSon());
  for (const d of [{ vue: 'jour' }, { vue: 'sentier' }, { vue: 'coran' }, { vue: 'famille' }, { demo: 'fpaysages' }, { demo: 'deuxlignes' }]) { await monte(d); ok(await p.evaluate(() => { const c = document.querySelector('.fond>.vivantf:not(.avantf)'); return !!c && getComputedStyle(c).opacity === '1' && !!c.clientHeight; }), 'fond vivant : ' + JSON.stringify(d)); }
  await monte({ demo: 'fpaysages' }); await p.locator('#tel [data-a="paysage:1"]').click(); await p.waitForTimeout(3500); let e = await son(); ok(e.joue === 'pluie' && e.gain > .4, 'le son suit le paysage ' + JSON.stringify(e));
  const mes = await p.evaluate(async () => { const f = Fonds.analyse(), l = []; for (let i = 0; i < 30; i++) { l.push(f()); await new Promise(r => setTimeout(r, 100)); } return l.reduce((a, b) => a + b) / 30; }); ok(mes > .001 && mes < .3, 'on entend quelque chose, doucement : ' + mes.toFixed(4));
  for (const k of ['mer', 'eau', 'pluie', 'vent', 'nuit']) { await p.evaluate(k => Fonds.choisir(k), k); await p.waitForTimeout(4500); const r = await p.evaluate(async () => { const f = Fonds.analyse(), l = []; for (let i = 0; i < 40; i++) { l.push(f()); await new Promise(r => setTimeout(r, 100)); } return [Math.min(...l), Math.max(...l)]; }); ok(r[1] > .001 && r[1] < .4, `son ${k} : de ${r[0].toFixed(4)} à ${r[1].toFixed(4)}`); }
  await p.locator('#tel .f-son').first().click(); await p.waitForTimeout(1500); e = await son(); ok(!e.on && e.gain < .02, 'coupé en un toucher ' + e.gain); await p.locator('#tel .f-son').first().click(); await p.waitForTimeout(1500); ok((await son()).gain > .2, 'rallumé en un toucher');
  await monte({ demo: 'deuxlignes' }); const parle = await p.evaluate(async () => { let pire = 0, n = 0; const v = Fonds.voix; let dit = null, t0 = 0; Fonds.voix = x => { if (x !== dit) { dit = x; t0 = performance.now(); } v(x); }; for (let i = 0; i < 60; i++) { await new Promise(r => setTimeout(r, 100)); if (dit !== false && performance.now() - t0 > 800) { n++; pire = Math.max(pire, Fonds.etatSon().gain); } } return [pire, n]; }); ok(parle[1] > 5 && parle[0] < .05, 'il parle : la nature se tait ' + parle);
  await monte({ vue: 'coran' }); await p.waitForTimeout(1500); ok((await son()).silence, 'Coran : silence'); ok(!p.err.length, 'appli sans erreur ' + p.err.join(' '));
  await b.close(); process.exit(rate ? 1 : 0);
})();
