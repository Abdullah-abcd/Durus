// Une version plus récente arrive pendant qu'il parle : il la voit, rien ne se recharge, ses mots restent. node essai-version.js [dossier d'images]
const { chromium } = require('playwright'), path = require('path'), out = process.argv[2];
const ok = (c, m) => { console.log(c ? 'ok   ' : 'ÉCHEC', m); if (!c) process.exitCode = 1; };
(async () => {
  const b = await chromium.launch();
  for (const [w, h] of [[360, 780], [320, 640]]) {
    const p = await (await b.newContext({ viewport: { width: w, height: h }, hasTouch: true, isMobile: true })).newPage(), T = w + ' : ';
    p.on('pageerror', e => ok(false, e.message));
    await p.addInitScript(() => {
      window.J = { suite: null };
      const vide = { exists: false, data: () => null, metadata: {} };
      const db = { doc: k => ({ set: async () => {}, get: async () => vide, onSnapshot: f => { if (k === 'version/suivante') J.suite = v => f({ exists: !!v, data: () => v }); f(vide); return () => {}; } }), collection: () => ({ orderBy() { return this; }, limit() { return this; }, get: async () => ({ docs: [] }), onSnapshot: () => () => {} }) };
      const dictation = { start: async () => J.etat?.({ state: 'listening' }), stop: async () => J.etat?.({ state: 'idle' }), onPartial(f) { J.partiel = f; }, onFinal() {}, onState(f) { J.etat = f; } };
      window.claude = { use: async n => n === 'db' ? db : n === 'dictation' ? dictation : null };
    });
    await p.goto('file://' + path.join(__dirname, 'index.html')); await p.waitForTimeout(900);
    const N = await p.evaluate(() => { window.meme = 1; return VERSION; }), bande = p.locator('#suivante');
    ok((await p.innerText('#question h1')).includes('Version ' + N) && !(await bande.isVisible()), T + 'le numéro se lit, pas de bande sans nouveauté');
    await p.evaluate(() => J.suite({ n: VERSION, url: 'https://claude.ai/artifact/x' })); ok(!(await bande.isVisible()), T + 'même version : pas de bande');
    await p.evaluate(() => J.suite({ n: 99, url: 'https://exemple.com' })); ok(!(await bande.isVisible()), T + 'autre site : pas de bande');
    for (const grand of [false, true]) {
      const G = T + (grand ? 'en grand, ' : '');
      if (grand) { await p.evaluate(() => J.suite(null)); await p.click('[data-c="plein"]'); await p.waitForTimeout(600); }
      else await p.click('[data-c="parler"]');
      await p.waitForTimeout(500); await p.evaluate(() => J.partiel({ text: 'je parle de cet écran' }));
      await p.evaluate(() => J.suite({ n: VERSION + 1, url: 'https://claude.ai/artifact/x' })); await p.waitForTimeout(500);
      const r = await p.evaluate(() => { const q = e => { const r = e.getBoundingClientRect(); return { h: r.top, b: r.bottom, l: r.left, d: r.right }; }, s = document.querySelector('retour-micro').shadowRoot; return { s: q(document.querySelector('#suivante')), m: q(s.querySelector('.barre')), c: q(document.querySelector('#cadre')), t: s.querySelector('textarea').value, meme: window.meme, large: document.documentElement.scrollWidth }; });
      ok(await bande.isVisible() && (await bande.innerText()).includes('Version ' + (N + 1)), G + 'la bande apparaît');
      ok(r.meme === 1 && r.t.includes('je parle de cet écran'), G + 'rien ne se recharge, ses mots restent');
      ok(r.m.h >= r.s.b - 1 && r.c.h >= r.s.b - 1 && r.s.d <= w && r.large <= w, G + 'elle ne cache ni le micro ni la maquette');
      if (out) await p.screenshot({ path: `${out}/version-${w}${grand ? '-grand' : ''}.png` });
    }
  }
  await b.close();
})().catch(e => { console.error(e.message.slice(0, 500)); process.exit(1); });
