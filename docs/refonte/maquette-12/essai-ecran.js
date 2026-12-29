/* La maquette, montrée dans une autre page, dit le nom de chaque écran ; ouverte seule, elle marche sans erreur. */
const { chromium } = require('playwright');
(async () => {
  const b = await chromium.launch(); let rate = 0;
  const ok = (v, t) => { console.log((v ? 'ok    ' : 'ÉCHEC ') + t); if (!v) rate++; };
  const url = 'file://' + __dirname + '/index.html';
  for (const embarque of [true, false]) {
    const p = await b.newPage({ viewport: { width: 360, height: 780 } }), erreurs = [], dits = [];
    p.on('pageerror', e => erreurs.push(e.message));
    await p.exposeFunction('dit', x => dits.push(x));
    if (embarque) await p.addInitScript(() => { window.claude = { use: async n => n === 'embed' ? { emit: j => window.dit(j.ecran) } : null }; });
    await p.goto(url); await p.waitForTimeout(800);
    if (embarque) ok(dits.length === 1, 'premier écran envoyé au chargement : ' + dits[0]);
    const tuiles = await p.locator('#liste [data-c]').count(), liste = () => p.locator('#liste [data-c]').first().isVisible();
    for (let i = 0; i < Math.min(tuiles, 6); i++) {
      const avant = dits.length;
      if (!(await liste())) await p.locator('#haut [data-c="pas:0"]').click(); await p.locator('#liste [data-c]').nth(i).click(); await p.waitForTimeout(400);
      if (embarque) ok(dits.length > avant, 'tuile ' + (i + 1) + ' : ' + dits.at(-1));
      const a = dits.length;
      await p.locator('#haut [data-c="avant"]').click().catch(() => {}); await p.waitForTimeout(400);
      if (embarque) ok(dits.length > a, 'retour : ' + dits.at(-1));
    }
    ok(tuiles > 0 && !erreurs.length, (embarque ? 'dans une page' : 'seule') + ' : sans erreur ' + erreurs.join(' '));
    await p.close();
  }
  await b.close(); process.exit(rate ? 1 : 0);
})();
