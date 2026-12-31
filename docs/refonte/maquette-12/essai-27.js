/* Les défauts signalés sur la maquette 26, pour qu'ils ne reviennent pas. node essai-27.js [largeur] [hauteur] */
const { chromium } = require('playwright'), [, , w = 360, h = 780] = process.argv;
(async () => {
  const b = await chromium.launch(), p = await (await b.newContext({ viewport: { width: +w, height: +h }, hasTouch: true, isMobile: true, reducedMotion: 'reduce' })).newPage(); let rate = 0; const ok = (v, t) => { console.log((v ? 'ok    ' : 'ÉCHEC ') + t); if (!v) rate++; };
  p.on('pageerror', e => ok(false, 'erreur ' + e.message)); p.on('requestfailed', r => ok(false, 'manque ' + r.url().split('/').pop()));
  await p.goto('file://' + __dirname + '/index.html'); await p.waitForTimeout(400); await p.locator('#liste [data-c]').first().click(); await p.locator('[data-c="plein"]').first().click(); await p.addStyleTag({ content: '#outils,.outilsm{display:none}' });
  const va = async (d, t = 900) => { await p.evaluate(d => MiniApp.monter(document.querySelector('#tel'), {}, { demo: d }), d); await p.waitForTimeout(t); };
  /* aucun débordement, aucun bouton hors de l'écran, dans chaque nouvelle vignette */
  const demos = await p.evaluate(() => (window.NEUFS_LOTS || []).filter(x => x.v === 27).map(x => x.demo)); ok(demos.length >= 14, demos.length + ' vignettes');
  for (const d of demos) { await va(d, 1100); const m = await p.evaluate(() => { const T = document.querySelector('#tel'), R = T.getBoundingClientRect(); const v = [...T.querySelectorAll('.pied button,.feuille button,.tete button')].filter(e => e.offsetParent && !e.closest('[style*="overflow"],.chips,.obj27,.def')).filter(e => { const r = e.getBoundingClientRect(); return r.right > R.right + 2 || r.left < R.left - 2; }).map(e => e.dataset.a); return [T.scrollWidth - T.clientWidth, v.join(',')]; }); ok(m[0] <= 1, `${d} : rien ne dépasse${m[1] ? ' (défile : ' + m[1] + ')' : ''}`); }
  /* seul, rien ne clignote dans la leçon */
  await va('calmelecon'); ok(!(await p.locator('#tel .inv27').count()), 'leçon seule : aucun « apprend aussi »');
  const txt = await p.evaluate(() => document.querySelector('#tel').innerText); ok(!/Dieu/.test(txt), '« Dieu » absent');
  await b.close(); process.exit(rate ? 1 : 0);
})();
