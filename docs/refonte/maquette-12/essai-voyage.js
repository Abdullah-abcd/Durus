/* Le voyage du jour, touché comme une personne : leçon → mots → sommet, raconter au choix, puis chaque onglet. node essai-voyage.js [largeur] [hauteur] [image.png] */
const { chromium } = require('playwright'), [, , w = 360, h = 780, image] = process.argv;
(async () => {
  const b = await chromium.launch(), p = await (await b.newContext({ viewport: { width: +w, height: +h }, hasTouch: true, isMobile: true, reducedMotion: process.env.CALME ? 'reduce' : 'no-preference' })).newPage(); let rate = 0; const vues = [];
  const ok = (v, t) => { console.log((v ? 'ok    ' : 'ÉCHEC ') + t); if (!v) rate++; };
  const photo = async () => image && vues.push((await p.screenshot()).toString('base64'));
  p.on('pageerror', e => ok(false, 'erreur ' + e.message));
  await p.goto('file://' + __dirname + '/index.html'); await p.waitForTimeout(400); await p.locator('#liste [data-c]').first().click(); await p.locator('[data-c="plein"]').first().click();
  await p.evaluate(() => MiniApp.monter(document.querySelector('#tel'), {}, { demo: 'calme-guide' })); await p.waitForTimeout(500);
  await p.addStyleTag({ content: '#outils,.outilsm{display:none}' });
  const or = () => p.locator('#tel .pied .dore').first().innerText().catch(() => ''), titre = () => p.locator('#tel .voyt h1').innerText().catch(() => ''), tap = s => p.locator(`#tel ${s}`).filter({ visible: true }).last().click({ timeout: 1200, force: true }).catch(e => ok(false, 'touche ' + s + ' ' + e.message.split('\n')[0]));
  const cam = () => p.evaluate(() => Voyage.cam);
  ok(/Reprendre · 8 min/.test(await or()), 'départ : ' + await or()); await tap('.pied .dore'); await p.waitForTimeout(700); ok(await p.locator('#tel .voy').isHidden(), 'le chemin se cache pendant la leçon');
  for (const fin of ['lecon']) { await p.evaluate(() => { const x = document.createElement('button'); x.dataset.a = 'film:fin'; document.querySelector('#tel .vue').append(x); x.click(); }); await p.waitForTimeout(600); await photo(); ok(await p.locator('#tel .vfaitv').count(), 'fin de leçon : on revient sur le chemin'); }
  await p.waitForTimeout(4800); ok(await cam() === 1 && /mots/.test(await titre()), 'on a marché : ' + await titre()); await photo();
  await tap('.pied .dore'); await p.waitForTimeout(600); await photo();
  for (let i = 0; i < 70 && !(await p.locator('#tel .voyage').count()); i++) { await p.evaluate(() => { const v = [...document.querySelectorAll('#tel .pied button')].filter(e => e.offsetParent); (v.find(e => /^note:[1-9]/.test(e.dataset.a)) || v.find(e => /Tout voir/.test(e.textContent)) || v.find(e => /plein/.test(e.className)) || v[0])?.click(); }); await p.waitForTimeout(220); }
  ok(await p.locator('#tel .voyage').count(), 'les cartes finies ramènent sur le chemin'); await p.waitForTimeout(5200); ok(await cam() === 2 && /fini/.test(await titre()), 'au sommet : ' + await titre()); await photo();
  await tap('.pied [data-a="parler:raconte"]'); await p.waitForTimeout(900);
  await p.evaluate(() => document.querySelector('#tel [data-a="parle:raconte"]').click()); await p.waitForTimeout(900);
  await p.evaluate(() => document.querySelector('#tel [data-a^="raconter"]')?.click()); await p.waitForTimeout(1500); ok(!(await p.locator('#tel .feuille').filter({ visible: true }).count()), 'raconté : aucune feuille ne reste ouverte');
  ok(await cam() === 2 && /fini/.test(await titre()) && !(await p.locator('#tel [data-a="parler:raconte"]').count()), 'on reste au sommet, sans redemander de raconter');
  for (const o of ['sentier', 'coran', 'explorer', 'famille', 'jour']) { await tap(`[data-a="onglet:${o}"]`); await p.waitForTimeout(1300); const n = await p.locator('#tel .pied .plein').filter({ visible: true }).count(); ok(o === 'famille' ? n === 0 : n === 1, `${o} : ${n} bouton doré`); await photo(); }
  /* redire : toujours le même effet ; l'écriture et la photo ne changent pas de taille avec les façons d'aider */
  const mesure = async d => { await p.evaluate(d => MiniApp.monter(document.querySelector('#tel'), {}, { demo: d }), d); await p.waitForTimeout(700); if (d === 'davance') { await tap('.facons .plein'); await p.waitForTimeout(700); } return p.evaluate(() => { const l = document.querySelector('#tel .stl'); return `${getComputedStyle(l).fontSize} arabe, ${document.querySelector('#tel .rondv').offsetWidth}px photo${l.parentElement.classList.contains('glose') ? '' : ' '}`; }); };
  { const g = await mesure('davance'), n = await mesure('calmelecon'); ok(g.trim() === n.trim() && g !== n, `même taille avec et sans « Tes mots » : ${g} = ${n}`); await photo(); }
  for (let i = 0; i < 4; i++) { await tap('[data-a="redis"]'); await p.waitForTimeout(250); } ok(!(await p.locator('#tel .feuille').filter({ visible: true }).count()) && await p.locator('#tel #sta').count() && !(await p.locator('#tel .strad .stf:not(.davance)').count()), 'redire quatre fois : toujours la même phrase, rien d’autre');
  if (image) { const q = await b.newPage(); await q.setContent(`<!doctype html><body style="margin:0;display:flex;gap:8px;width:max-content;background:#444">` + vues.map(x => `<img src="data:image/png;base64,${x}">`).join('')); await q.waitForTimeout(300); await q.locator('body').screenshot({ path: image }); }
  await b.close(); process.exit(rate ? 1 : 0);
})();
