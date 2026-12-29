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
      const dictation = { start: async () => { J.etat?.({ state: 'listening' }); }, stop: async () => { J.etat?.({ state: 'idle' }); }, onPartial() {}, onFinal() {}, onState(f) { J.etat = f; } };
      window.claude = { use: async n => n === 'db' ? db : n === 'comments' ? comments : n === 'dictation' && vocal ? dictation : null };
    }, [mode, vocal]);
    await p.goto('file://' + path.join(__dirname, 'index.html')); await p.waitForTimeout(600); return p;
  };
  const cl = async (p, x) => { await p.click(`[data-c="${x}"]`); await p.waitForTimeout(450); };
  const quatre = async (p, idees = true) => { for (let i = 0; i < 4; i++) { await cl(p, 'choisir'); await p.waitForTimeout(100); } if (!idees) return cl(p, 'pas:5'); for (let i = 0; i < 5; i++) { await cl(p, 'idee:' + (i === 1 ? 0 : 1)); await p.waitForTimeout(250); } };
  const bas = p => p.innerText('#bas'), J = p => p.evaluate(() => window.J);
  const fiches = j => Object.entries(j.docs).filter(([k]) => k.startsWith('choix/') && !k.includes('encours'));

  let p = await page('bien'); await quatre(p); ok((await J(p)).dits.length === 0, 'choisir ne réveille pas Claude');
  ok(Object.keys((await J(p)).docs).some(k => k.startsWith('choix/encours-')), 'mais chaque choix est déjà dans la base');
  await cl(p, 'envoyer:validation'); let j = await J(p), [[id, v]] = fiches(j);
  ok(fiches(j).length === 1 && v.type === 'validation' && JSON.stringify(v.choix) === '{"couleur":"A","accueil":"A","sentier":"A","menu":"A"}' && JSON.stringify(v.idees) === '{"coeur":true,"raconte":false,"aide":true,"mots":true,"pratique":true}', 'validation gardée dans la base');
  ok(j.dits.length === 1 && j.dits[0].startsWith('RETOUR DE MAQUETTE') && j.dits[0].includes(id) && ['Couleurs : A (Nuit', 'Ouverture : A (Un bouton', 'Sentier : A (La montée', 'Menu : A (5 onglets', '« Par cœur » : garder', '« Raconte » : enlever'].every(x => j.dits[0].includes(x)), 'Claude prévenu, avec les 4 choix et les 5 idées');
  ok((await bas(p)).includes('Claude est prévenu'), 'l’écran le dit'); await p.screenshot({ path: out + '/envoi-ok.png' });
  await p.reload(); await p.waitForTimeout(500); ok((await bas(p)).includes('Visuel validé'), 'toujours dit après rechargement');
  await cl(p, 'pas:0'); await cl(p, 'var:B'); await cl(p, 'choisir'); await cl(p, 'pas:5'); ok((await bas(p)).includes('Je valide ce visuel'), 'un choix changé se valide de nouveau');
  await cl(p, 'envoyer:validation'); await cl(p, 'pas:4'); await cl(p, 'nid:2'); await cl(p, 'idee:0'); await cl(p, 'pas:5'); ok((await bas(p)).includes('Je valide ce visuel'), 'une idée changée aussi');

  p = await page('bien'); await quatre(p, false); ok((await bas(p)).includes('5 idées'), 'sans répondre aux idées : l’écran le montre'); await cl(p, 'envoyer:validation'); j = await J(p); ok((j.dits[0].match(/pas répondu/g) || []).length === 5, 'et Claude lit « pas répondu », jamais « garder »');

  p = await page('bien'); await cl(p, 'choisir'); await cl(p, 'pas:5'); await cl(p, 'envoyer:partiel'); j = await J(p); [[id, v]] = fiches(j);
  ok(v.type === 'partiel' && v.reste.join() === 'accueil,sentier,menu' && j.dits[0].includes('pas encore choisi'), 'choix partiel envoyé, avec ce qui reste'); ok((await bas(p)).includes('Reste'), 'l’écran montre ce qui reste'); await p.screenshot({ path: out + '/envoi-partiel.png' });

  p = await page('refus'); await quatre(p); await cl(p, 'envoyer:validation'); let t = await bas(p);
  ok(t.includes('Claude n’est pas prévenu') && t.includes('Permission refusée') && !t.includes('validé'), 'refus : dit clairement, jamais « envoyé »'); await p.screenshot({ path: out + '/envoi-refus.png' });
  await cl(p, 'envoyer:validation'); await p.evaluate(() => { J.mode = 'bien'; }); await cl(p, 'envoyer:validation'); j = await J(p); ok(fiches(j).length === 1 && j.dits.length === 1 && (await bas(p)).includes('Claude est prévenu'), 'réessayer finit l’envoi, sans doublon');

  p = await page('refus'); await quatre(p); await cl(p, 'envoyer:validation'); await p.reload(); await p.waitForTimeout(500); ok((await bas(p)).includes('Réessayer'), 'refus : toujours proposé après rechargement');

  p = await page('base'); await quatre(p); await cl(p, 'envoyer:validation'); t = await bas(p); ok(t.includes('Envoi pas fini') && !t.includes('validé'), 'base en panne : pas dit envoyé');
  await p.evaluate(() => { J.mode = 'bien'; }); await cl(p, 'envoyer:validation'); j = await J(p); ok(fiches(j).length === 1 && j.dits.length === 1, 'réessayer ne prévient pas deux fois');
  p = await page('sans claude'); await quatre(p); await cl(p, 'envoyer:validation'); t = await bas(p); ok(t.includes('Pas envoyé') && t.includes('Réessayer'), 'sans Claude : « Pas envoyé »'); await p.screenshot({ path: out + '/envoi-rien.png' });

  for (const vocal of [false, true]) {
    p = await page('bien', vocal); await quatre(p); await cl(p, 'manque'); await p.waitForTimeout(700); await p.screenshot({ path: `${out}/micro-${vocal ? 'vocal' : 'clavier'}.png` });
    if (vocal) { await p.locator('retour-micro .m2').click(); await p.waitForTimeout(900); await p.screenshot({ path: out + '/micro-vocal-ouvert.png' }); }
    const mot = 'ESSAI-AUTOMATIQUE-' + Date.now() + ' (pas un avis)'; await p.locator('retour-micro textarea').fill(mot); await p.locator('retour-micro .envoyer').click(); await p.waitForTimeout(2500);
    j = await J(p); const d = Object.entries(j.docs).find(([k, x]) => k.startsWith('retours/') && x.texte === mot);
    ok(!!d && j.dits.some(x => x.includes(mot) && x.includes(d[0])), `« Il manque » ${vocal ? 'au micro' : 'au clavier'} : gardé et Claude prévenu`); await p.screenshot({ path: `${out}/micro-envoye.png` });
  }
  await b.close();
})().catch(e => { console.error(e.message.slice(0, 500)); process.exit(1); });
