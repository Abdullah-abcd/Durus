// La page se recharge pendant qu'il parle : aucun mot perdu, la barre revient. node essai-brouillon.js
// Faux claude : la « base » vit ici, hors de la page, comme la vraie.
const { chromium } = require('playwright'), path = require('path');
const ok = (c, m) => { console.log(c ? 'ok   ' : 'ÉCHEC', m); if (!c) process.exitCode = 1; };
(async () => {
  const b = await chromium.launch();
  for (const videLocal of [false, true]) { // true : le navigateur a tout oublié, il ne reste que la base
    const docs = {}, nom = videLocal ? 'base seule : ' : 'navigateur : '; let ecrits = 0;
    const c = await b.newContext({ viewport: { width: 360, height: 780 }, hasTouch: true, isMobile: true }), p = await c.newPage();
    p.on('pageerror', e => ok(false, e.message));
    await p.exposeFunction('_set', (k, v) => { if (k.startsWith('brouillons/')) !k.endsWith('signe') && ecrits++; docs[k] = v; }); await p.exposeFunction('_get', k => docs[k] ?? null);
    await p.addInitScript(() => {
      window.J = {};
      const snap = v => ({ exists: !!v, data: () => v, metadata: { fromCache: false } });
      const db = { doc: k => ({ set: v => _set(k, v), get: async () => snap(await _get(k)), onSnapshot: f => { _get(k).then(v => f(snap(v))); return () => {}; } }), collection: () => ({ orderBy() { return this; }, limit() { return this; }, get: async () => ({ docs: [] }), onSnapshot: () => () => {} }) };
      const dictation = { start: async () => J.etat?.({ state: 'listening' }), stop: async () => J.etat?.({ state: 'idle' }), onPartial(f) { J.partiel = f; }, onFinal(f) { J.final = f; }, onState(f) { J.etat = f; } };
      window.claude = { use: async n => n === 'db' ? db : n === 'dictation' ? dictation : n === 'comments' ? { anchorFor: async () => ({}), sendToClaude: async () => ({ threadId: 't' }) } : null };
    });
    const va = async () => { await p.goto('file://' + path.join(__dirname, 'index.html')); await p.waitForTimeout(1500); };
    const lit = () => p.locator('retour-micro textarea').inputValue(), barre = () => p.locator('retour-micro .barre').isVisible();
    await va(); await p.click('[data-c="parler"]'); await p.waitForTimeout(700);
    let dit = ''; // il parle 6 s sans jamais s'arrêter
    for (let i = 0; i < 30; i++) { dit += ' mot' + i; await p.evaluate(t => J.partiel({ text: t }), dit); await p.waitForTimeout(200); }
    const k = Object.keys(docs).find(x => x.startsWith('brouillons/') && !x.endsWith('signe'));
    ok(k && docs[k].texte.includes('mot15') && docs[k].parlait > 0 && ecrits <= 4, nom + `écrit dans la base pendant qu'il parle, sans excès (${ecrits} fois)`);
    ok(docs['brouillons/signe']?.vu > Date.now() - 12000, nom + 'signe de vie pendant que la barre est ouverte');
    await p.waitForTimeout(videLocal ? 2300 : 0);
    if (videLocal) await p.evaluate(() => { Object.defineProperty(window, 'fini', { value: 1 }); localStorage.clear(); });
    await va();
    const t = await lit();
    ok(t.includes('mot0') && t.includes('mot29') && t.split('mot29').length === 2, nom + 'rechargée en pleine phrase : tous les mots, une seule fois');
    ok(await barre(), nom + 'la barre est rouverte');
    await p.evaluate(() => J.partiel({ text: 'la suite' })); await p.waitForTimeout(300);
    ok((await lit()).includes('mot29') && (await lit()).includes('la suite'), nom + 'le micro continue à la suite');
    await p.locator('retour-micro .envoyer').click(); await p.waitForTimeout(5000);
    ok(Object.entries(docs).some(([x, v]) => x.startsWith('retours/') && v.texte.includes('mot29')) && docs[k].texte === '', nom + 'envoyé, brouillon vidé');
    await va(); ok(!(await lit()).includes('mot') , nom + 'un texte envoyé ne revient pas');
    await c.close();
  }
  await b.close();
})().catch(e => { console.error(e.message.slice(0, 500)); process.exit(1); });
