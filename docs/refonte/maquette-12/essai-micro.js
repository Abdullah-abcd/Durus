// Un choix envoyé doit être gardé ET prévenir Claude ; un refus ou une panne se voit et se réessaie. Le micro aussi. node essai-micro.js [captures]
// Faux claude (base + commentaires) : rien n'est envoyé nulle part.
const { chromium } = require('playwright'), path = require('path'), out = process.argv[2] || '/tmp/m12'; require('fs').mkdirSync(out, { recursive: true });
const ok = (c, m) => { console.log(c ? 'ok   ' : 'ÉCHEC', m); if (!c) process.exitCode = 1; };
(async () => {
  const b = await chromium.launch();
  const page = async (mode, vocal) => {
    const c = await b.newContext({ viewport: { width: 360, height: 780 }, hasTouch: true, isMobile: true, deviceScaleFactor: 2 }), p = await c.newPage();
    p.on('pageerror', e => ok(false, mode + ' : ' + e.message));
    await p.addInitScript(([mode, vocal]) => {
      if (mode === 'sans claude') return;
      window.J = { docs: {}, dits: [], mode };
      const snap = id => ({ exists: !!J.docs[id], data: () => J.docs[id], metadata: { fromCache: false } });
      const db = { doc: k => ({ set: async v => { if (J.mode === 'base') throw { code: 'unavailable' }; J.docs[k] = v; }, get: async () => snap(k), onSnapshot: f => { setTimeout(() => f(snap(k))); return () => {}; } }), collection: () => ({ orderBy() { return this; }, limit() { return this; }, get: async () => ({ docs: [] }) }) };
      const comments = { anchorFor: async () => ({}), sendToClaude: async o => { if (J.mode === 'refus') throw { code: 'consent_required' }; J.dits.push(o.text); return { threadId: 't' }; } };
      const dictation = { start: async () => { J.etat?.({ state: 'listening' }); }, stop: async () => { J.etat?.({ state: 'idle' }); }, onPartial(f) { J.partiel = f; }, onFinal(f) { J.final = f; }, onState(f) { J.etat = f; } };
      window.claude = { use: async n => n === 'db' ? db : n === 'comments' ? comments : n === 'dictation' && vocal ? dictation : null };
    }, [mode, vocal]);
    await p.goto('file://' + path.join(__dirname, 'index.html')); await p.waitForTimeout(600); return p;
  };
  const barreEnHaut = async (p, nom) => { const r = await p.evaluate(() => { const b = x => x.getBoundingClientRect(), o = document.querySelector('retour-micro').shadowRoot.querySelector('.barre'), a = b(o), h = [...document.querySelectorAll('#haut .hic')].map(b), t = b(document.querySelector('#cadre')); return { dedans: a.width > 120 && a.left >= h[0].right - 1 && a.right <= h.find(x => x.left > a.left).left + 1 && a.bottom <= t.top + 1, cadre: t.height / innerHeight, a: [a.left, a.right, a.bottom, t.top] }; }); ok(r.dedans, `barre en haut entre retour et micro (${nom}) ${r.dedans ? '' : r.a}`); };
  const cl = async (p, x) => { await p.click(`[data-c="${x}"]`); await p.waitForTimeout(450); };
  const choisir = async p => { await cl(p, 'neuf:5'); await cl(p, 'pas:1'); for (let i = 0; i < 2; i++) { await cl(p, 'choisir'); await p.waitForTimeout(600); } };
  const valider = async (p, t = 'validation') => { if (await p.locator('[data-c="ouvrir"]').count()) await cl(p, 'ouvrir'); if (await p.locator(`[data-c="confirmer:${t}"]`).count()) { await cl(p, 'confirmer:' + t); ok(!(await p.evaluate(() => window.J?.dits.length)), 'un appui n’envoie pas : confirmation d’abord'); } await cl(p, 'envoyer:' + t); };
  const bas = p => p.innerText('#bas'), J = p => p.evaluate(() => window.J);
  const fiches = j => Object.entries(j.docs).filter(([k]) => k.startsWith('choix/') && !k.includes('encours'));

  let p = await page('bien'); await choisir(p); ok((await J(p)).dits.length === 0, 'choisir ne réveille pas Claude');
  ok(Object.keys((await J(p)).docs).some(k => k.startsWith('choix/encours-')), 'mais chaque choix est déjà dans la base');
  await valider(p); let j = await J(p), [[id, v]] = fiches(j);
  ok(fiches(j).length === 1 && v.type === 'validation' && JSON.stringify(v.choix) === '{"liste":"A","ecoute":"A"}' && v.vus.join() === 'reco' && v.maquette === 'durus-look-v3', 'validation gardée dans la base');
  ok(j.dits.length === 1 && j.dits[0].startsWith('RETOUR DE MAQUETTE') && j.dits[0].includes(id) && ['Longues listes : A (Ligne par ligne', 'Écran du son : A (Le paysage', 'Changements regardés : 1 sur 18'].every(x => j.dits[0].includes(x)), 'Claude prévenu, avec les 2 choix');
  ok((await bas(p)).includes('Claude est prévenu'), 'l’écran le dit'); await p.screenshot({ path: out + '/envoi-ok.png' });
  await p.reload(); await p.waitForTimeout(500); ok((await bas(p)).includes('Visuel validé'), 'toujours dit après rechargement');
  await cl(p, 'fermer').catch(() => {}); await cl(p, 'pas:1'); await cl(p, 'var:B'); await cl(p, 'choisir'); await cl(p, 'pas:3'); await cl(p, 'ouvrir'); ok((await bas(p)).includes('Valider'), 'un choix changé se valide de nouveau');

  p = await page('bien'); await cl(p, 'pas:1'); await cl(p, 'choisir'); await cl(p, 'pas:3'); await valider(p, 'partiel'); j = await J(p); [[id, v]] = fiches(j);
  ok(v.type === 'partiel' && v.reste.join() === 'ecoute' && j.dits[0].includes('pas encore choisi'), 'choix partiel envoyé, avec ce qui reste'); ok((await bas(p)).includes('Reste'), 'l’écran montre ce qui reste'); await p.screenshot({ path: out + '/envoi-partiel.png' });

  p = await page('refus'); await choisir(p); await valider(p); let t = await bas(p);
  ok(t.includes('Claude n’est pas prévenu') && t.includes('Permission refusée') && !t.includes('validé'), 'refus : dit clairement, jamais « envoyé »'); await p.screenshot({ path: out + '/envoi-refus.png' });
  await valider(p); await p.evaluate(() => { J.mode = 'bien'; }); await valider(p); j = await J(p); ok(fiches(j).length === 1 && j.dits.length === 1 && (await bas(p)).includes('Claude est prévenu'), 'réessayer finit l’envoi, sans doublon');

  p = await page('refus'); await choisir(p); await valider(p); await p.reload(); await p.waitForTimeout(500); ok((await bas(p)).includes('Réessayer'), 'refus : toujours proposé après rechargement');

  p = await page('base'); await choisir(p); await valider(p); t = await bas(p); ok(t.includes('Envoi pas fini') && !t.includes('validé'), 'base en panne : pas dit envoyé');
  await p.evaluate(() => { J.mode = 'bien'; }); await valider(p); j = await J(p); ok(fiches(j).length === 1 && j.dits.length === 1, 'réessayer ne prévient pas deux fois');
  p = await page('sans claude'); await choisir(p); await valider(p); t = await bas(p); ok(t.includes('Pas envoyé') && t.includes('Réessayer'), 'sans Claude : « Pas envoyé »'); await p.screenshot({ path: out + '/envoi-rien.png' });

  for (const vocal of [false, true]) {
    p = await page('bien', vocal); await choisir(p); await cl(p, 'ouvrir'); await cl(p, 'manque'); await p.waitForTimeout(700); await p.screenshot({ path: `${out}/micro-${vocal ? 'vocal' : 'clavier'}.png` });
    await barreEnHaut(p, vocal);
    if (vocal) {
      await p.evaluate(() => { J.dire = 'je regarde le coran et le texte s’écrit pendant que je parle'; J.partiel({ text: J.dire }); }); await p.waitForTimeout(250);
      ok((await p.locator('retour-micro textarea').inputValue()).includes('pendant que je parle'), 'le texte s’écrit en direct');
      await cl(p, 'pas:0'); ok((await p.locator('retour-micro textarea').inputValue()).includes('[Ce qui a changé'), 'l’écran ouvert est noté dans le texte');
      await p.screenshot({ path: out + '/micro-direct.png' });
      await p.click('#haut [data-c="plein"]'); await p.waitForTimeout(600); await barreEnHaut(p, 'plein écran');
      await p.evaluate(() => J.partiel({ text: 'en plein écran aussi' })); await p.click('#tel [data-a="retour"], #tel [data-a="onglet:coran"]').catch(() => {}); await p.waitForTimeout(500);
      const t = await p.locator('retour-micro textarea').inputValue(); ok(t.includes('en plein écran aussi') && t.includes('en grand'), 'plein écran : le micro écrit aussi'); await p.screenshot({ path: out + '/micro-plein.png' });
    }
    const mot = 'ESSAI-AUTOMATIQUE-' + Date.now() + ' (pas un avis)'; await p.locator('retour-micro textarea').fill(mot); await p.locator('retour-micro .envoyer').click(); await p.waitForTimeout(2500);
    j = await J(p); const d = Object.entries(j.docs).find(([k, x]) => k.startsWith('retours/') && x.texte === mot);
    ok(!!d && j.dits.some(x => x.includes(mot) && x.includes(d[0])), `« Il manque » ${vocal ? 'au micro' : 'au clavier'} : gardé et Claude prévenu`); ok(await p.locator('retour-micro .arrive').isVisible() && (await p.locator('retour-micro .arrive').innerText()).includes('Claude est prévenu'), 'confirmation claire après l’envoi'); await p.screenshot({ path: `${out}/micro-envoye.png` });
  }
  await b.close();
})().catch(e => { console.error(e.message.slice(0, 500)); process.exit(1); });
