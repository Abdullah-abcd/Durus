/* Prière : alertes et dessins. node essai-priere.js [dossier des captures] */
const { chromium } = require('playwright'), out = process.argv[2];
(async () => {
  const b = await chromium.launch(); let rate = 0; const ok = (v, t) => { if (!v) rate++; console.log((v ? 'ok    ' : 'ÉCHEC ') + t); };
  for (const [w, h] of [[360, 780], [320, 640]]) for (const grand of [1, 0]) {
    const ctx = await b.newContext({ viewport: { width: w, height: h }, hasTouch: true, isMobile: true, deviceScaleFactor: 2 }), p = await ctx.newPage(), nom = `${w} ${grand ? 'en grand' : 'aperçu'} : `, err = [];
    p.on('pageerror', e => err.push(e.message)); p.on('console', m => m.type() === 'error' && err.push(m.text())); p.on('request', r => /^https?:/.test(r.url()) && err.push('réseau ' + r.url()));
    await p.goto('file://' + __dirname + '/index.html'); await p.waitForTimeout(500);
    await p.locator('#liste [data-c]').first().click(); if (grand) await p.locator('[data-c="plein"]').first().click();
    const demo = d => p.evaluate(d => MiniApp.monter(document.querySelector('#tel'), {}, d), d), a = async x => { await p.evaluate(x => document.querySelector(`#tel [data-a="${x}"]`).click(), x); await p.waitForTimeout(60); }, txt = s => p.locator('#tel ' + s).first().textContent();
    const cap = async n => { if (out) { await p.waitForTimeout(500); await p.screenshot({ path: `${out}/${w}-${grand ? 'g' : 'p'}-${n}.png` }); } };
    /* à 17 h 04 on touche Maghrib : c'est Maghrib. À 17 h 06, le nom de la carte suit l'heure */
    await demo({ vue: 'jour' }); const heure = async (hh, mm) => { await p.evaluate(([hh, mm]) => { const D = window.__D ||= Date; window.Date = class extends D { constructor(...x) { super(...x); if (!x.length) this.setHours(hh, mm, 0, 0); } static now() { return D.now(); } }; }, [hh, mm]); };
    await heure(17, 4); await demo({ vue: 'jour' }); ok((await txt('.priere')).includes('Maghrib · 17:05'), nom + 'carte : Maghrib avant 17:05'); await a('p_ouvre:3'); ok((await txt('.p-liste li.ouv')).includes('Maghrib') && (await txt('.p-liste li.ici')).includes('Maghrib'), nom + 'toucher Maghrib ouvre Maghrib');
    await a('p_ouvre:3'); await a('feuille:'); await heure(17, 6); await p.waitForTimeout(1500); ok((await txt('.priere small')).includes('Isha'), nom + 'à 17:06 la carte change de nom toute seule');
    await a('p_ouvre:3'); ok((await txt('.p-liste li.ouv')).includes('Maghrib'), nom + 'Maghrib touché après son heure : toujours Maghrib');
    /* la glissière, chaque valeur, sans toucher les autres prières */
    await p.waitForTimeout(500); for (const [v, t] of [[-30, '30 min avant'], [0, 'À l’heure'], [30, '30 min après']]) { await p.fill('#p-min', String(v)); ok(await txt('#p-quand') === t, nom + 'glissière ' + t); }
    ok((await txt('.p-liste li:nth-child(1) small')) === '10 min avant', nom + 'Fajr n’a pas bougé');
    await a('p_son:3:adhan'); ok((await txt('.p-regle .p-note')).includes('17:05') && (await txt('.p-liste li:nth-child(4) small')) === 'Adhan, puis 30 min après', nom + 'adhan à l’heure'); await a('p_son:3:doux'); await a('p_son:3:doux'); await a('p_son:3:rien'); await cap('alertes');
    await a('p_tous:3'); ok((await p.locator('#tel .p-liste small', { hasText: '30 min après · sans son' }).count()) === 5, nom + 'pareil pour les cinq'); await a('p_cloche:0'); ok((await txt('.p-liste li:nth-child(1) small')) === 'Coupée', nom + 'une prière coupée');
    /* chaque geste : dessin, texte et source visibles, le dessin bouge, la vidéo s'ouvre à sa place */
    for (const [g, n] of [['ablutions', 4], ['priere', 10]]) { await demo({ demo: 'f-ordre' }); if (g === 'priere') { await a('retour'); await a('d_guide:priere'); } await p.waitForTimeout(1100); await cap('ordre-' + g); ok(await p.locator('#tel .d-ordre .ps-des').count() === n, nom + n + ' dessins'); ok(await p.evaluate(() => { const z = document.querySelector('#tel .zone'); return z.scrollWidth <= z.clientWidth + 1; }), nom + 'tout l’ordre tient en largeur'); await a(`d_guide:${g}:0`);
      for (let i = 0; i < n; i++) { await p.waitForTimeout(450);
        const f = await p.evaluate(() => { const L = [], bas = document.querySelector('#tel .pied').getBoundingClientRect().top, W = document.querySelector('#tel').getBoundingClientRect(); for (const s of ['.d-cadre', '.ps-grand', '.d-bascule', '.d-fait b', '.d-srcb']) { const r = document.querySelector('#tel ' + s)?.getBoundingClientRect(); if (!r || !r.width || r.bottom > bas + 1 || r.right > W.right + 1 || r.left < W.left - 1) L.push(s); } const z = document.querySelector('#tel .zone'); if (z.scrollWidth > z.clientWidth + 1) L.push('trop large'); const v = document.querySelector('.d-bascule').getBoundingClientRect(), d = document.querySelector('.ps-bande'); if (d?.checkVisibility() && [...d.children].some(x => { const r = x.getBoundingClientRect(); return r.bottom > v.top + 1 && r.right > v.left + 1 && r.left < v.right - 1; })) L.push('image sous « Vidéo »'); return L; });
        ok(!f.length, `${nom}${g} ${i + 1} ${f.join(', ')}`);
        const lu = () => p.evaluate(() => { const z = document.querySelector('.gf'); return [z.dataset.i, z.querySelectorAll('.gf-s img').length, [...z.querySelectorAll('img')].every(x => x.naturalWidth > 500)]; }), x = await lu(); let y = x; for (let k = 0; k < 16 && x[1] > 1 && x[0] === y[0]; k++) { await p.waitForTimeout(300); y = await lu(); } if (x[1] === 1) y = await lu(); ok(y[2] && (y[1] === 1 || x[0] !== y[0]), nom + g + ' ' + (i + 1) + ' : images là, et elles passent'); await cap(g + (i + 1));
        if (!i) { await a('d_film'); ok((await txt('.d-vidc')).includes('À choisir, avec sa source'), nom + 'vidéo sur place'); await a('d_vjoue'); await p.waitForTimeout(700); await cap('video-' + g); await a('d_film'); }
        if (i < n - 1) await a('d_va:' + (i + 1)); } }
    ok(!err.length, nom + 'sans erreur ' + [...new Set(err)].join(' ')); await ctx.close();
  }
  const c = await b.newContext({ reducedMotion: 'reduce', viewport: { width: 360, height: 780 } }), p = await c.newPage(); await p.goto('file://' + __dirname + '/index.html'); await p.waitForTimeout(400); await p.locator('#liste [data-c]').first().click(); await p.evaluate(() => MiniApp.monter(document.querySelector('#tel'), {}, { demo: 'p-gestes' })); await p.waitForTimeout(900); const lit = () => p.evaluate(() => document.querySelector('.gf').dataset.i), x = await lit(); await p.waitForTimeout(1500); ok(x !== await lit(), 'animations réduites (son téléphone) : les images passent quand même');
  await b.close(); console.log(rate ? rate + ' échec(s)' : 'tout est bon'); process.exit(rate ? 1 : 0);
})();
