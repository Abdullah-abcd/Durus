// Parcours complet, 3 tailles, nuit et jour. node essai.js [dossier des captures]
// Échoue sur une erreur JS, un débordement, un bouton trop petit ou sans effet, une demande réseau.
const { chromium } = require('playwright'), path = require('path'), out = process.argv[2] || '/tmp/m12';
require('fs').mkdirSync(out, { recursive: true });
const VITE = +process.env.VITE || 0;
(async () => {
  const b = await chromium.launch(); let n = 0; const err = [];
  for (const [w, h] of [[360, 780], [320, 640], [430, 930]].filter(t => process.env.TAILLE ? t[0] == process.env.TAILLE : !VITE || t[0] < 430)) {
    const ctx = await b.newContext({ viewport: { width: w, height: h }, hasTouch: true, isMobile: true, deviceScaleFactor: 2 }), p = await ctx.newPage();
    let ou = ''; const faute = m => err.push(`${w} ${ou} : ${m}`);
    p.on('pageerror', e => faute(e.message)); p.on('console', m => m.type() === 'error' && faute(m.text())); p.on('request', r => /^https?:/.test(r.url()) && faute('réseau ' + r.url())); p.on('requestfailed', r => faute('fichier absent ' + r.url()));
    const verifie = async nom => {
      ou = nom; await p.waitForTimeout(650);
      for (const x of await p.evaluate(() => {
        const L = [], W = innerWidth, t = document.querySelector('#tel').getBoundingClientRect();
        if (document.documentElement.scrollWidth > W) L.push('page trop large');
        const z = document.querySelector('.zone'); if (z && z.scrollWidth > z.clientWidth + 1) L.push('écran trop large ' + z.scrollWidth + '>' + z.clientWidth);
        for (const e of document.querySelectorAll('button,h1,h2,b,.ar,.ru,small')) {
          const r = e.getBoundingClientRect(); if (!r.width || e.closest('.defile,.recits,.etagere') || e.classList.contains('noeud')) continue;
          if (r.left < -1 || r.right > W + 1) L.push('sort de l’écran : ' + (e.className || e.textContent.slice(0, 30)));
          if (e.tagName === 'BUTTON' && !e.classList.contains('simu') && !e.closest('.pts,.segs') && (r.height < 34 || r.width < 34)) L.push(`bouton petit ${Math.round(r.width)}x${Math.round(r.height)} : ` + (e.dataset.a || e.dataset.c));
          const s = getComputedStyle(e); if (e.scrollWidth > e.clientWidth + 2 && e.clientWidth && s.display !== 'inline' && s.textOverflow !== 'ellipsis' && e.tagName !== 'BUTTON') L.push('texte coupé : ' + e.textContent.trim().slice(0, 30));
        }
        const ls = [...document.querySelectorAll('.noeud')].map(e => [e.querySelector('.l').getBoundingClientRect(), e.textContent.slice(0, 25)]);
        ls.forEach(([r, x], i) => { if (r.left < 4 || r.right > W - 4) L.push('étape coupée : ' + x); const s = ls[i + 1]?.[0]; if (s && s.bottom > r.top + 2 && s.left < r.right && r.left < s.right) L.push('étapes l’une sur l’autre : ' + x); });
        for (const b of document.querySelectorAll('.onglets button')) for (const s of b.querySelectorAll('span')) if (s.getBoundingClientRect().width > b.getBoundingClientRect().width + 1) L.push('onglet trop étroit : ' + s.textContent);
        if (/undefined|NaN|null|—/.test(document.querySelector('#page').innerText)) L.push('texte faux');
        const q = document.querySelector('.app'), v = document.querySelector('.vue'); if (q.scrollLeft || v.scrollLeft || Math.abs(v.getBoundingClientRect().left - q.getBoundingClientRect().left) > 1) L.push('écran décalé');
        if (t.height < innerHeight * .5) L.push('aperçu trop petit : ' + Math.round(t.height));
        return [...new Set(L)];
      })) faute(x);
      await p.screenshot({ path: `${out}/${w}-${String(++n).padStart(3, '0')}-${nom}.png` });
    };
    const t = async s => { ou = s; const l = p.locator(s).first(); await (await l.evaluate(e => e.classList.contains('noeud')).catch(() => 0) ? l.locator('.r') : l).click({ timeout: 4000 }); await p.waitForTimeout(120); };
    const a = x => t(`#tel [data-a="${x}"]`), c = x => t(`[data-c="${x}"]`);
    const vaut = async (s, attendu) => { const x = await p.locator(s).first().innerText({ timeout: 1500 }).catch(() => 'absent'); if (!x.includes(attendu)) faute(`« ${s} » : ${x} au lieu de ${attendu}`); };
    const passe = async ms => p.waitForTimeout(ms);
    await p.goto('file://' + path.join(__dirname, 'index.html')); await passe(700);
    // 1. les 4 questions
    for (const [k, nom] of [[0, 'couleur'], [1, 'ouverture'], [2, 'sentier'], [3, 'menu']]) { await c('pas:' + k); for (const v of ['A', 'B']) { await c('var:' + v); await verifie(nom + '-' + v); } }
    await c('pas:5'); await verifie('monappli-rien'); await c('pas:0'); await c('var:A'); await c('choisir'); await passe(500); await vaut('#question', 'ouvres');
    for (let i = 0; i < 3; i++) { await c('var:A'); await c('choisir'); await passe(500); }
    // 2. les 5 idées, une par une
    await vaut('#question', 'Idées'); for (let i = 0; i < 5; i++) { await verifie('idee-' + (i + 1)); await c(i === 3 ? 'idee:0' : 'idee:1'); await passe(650); }
    await vaut('#bas', 'Je valide'); await verifie('monappli');
    // les idées sont facultatives : c'est écrit
    await c('pas:4'); await c('idee:1'); await passe(100); await p.evaluate(() => { const x = JSON.parse(localStorage.getItem('durus-look-2')); delete x.idees.pratique; localStorage.setItem('durus-look-2', JSON.stringify(x)); }); await p.reload(); await passe(600); await c('pas:5'); await vaut('.reste', 'Facultatif'); await c('pas:4'); await c('idee:1'); await passe(1600);
    // ce qui part est ce qu'il voit : la couleur changée dans « Toi »
    if (await p.locator('#tel [data-a="feuille:profil"]').count()) { await a('feuille:profil'); await a('couleur:B'); const col = () => p.evaluate(() => JSON.parse(localStorage.getItem('durus-look-2')).choix.couleur); if (await col() !== 'B') faute('Jour affiché mais Nuit gardé'); await verifie('profil-jour-garde'); await a('couleur:A'); if (await col() !== 'A') faute('Nuit affiché mais Jour gardé'); await p.mouse.click(w / 2, await p.locator('#tel').evaluate(e => e.getBoundingClientRect().top + 20)); }
    else faute('pas de bouton « Toi »');
    // deux appuis à 450 ms : la question suivante, pas encore vue, n'est pas choisie
    await p.evaluate(() => { const x = JSON.parse(localStorage.getItem('durus-look-2')); x.choix = {}; x.pas = 0; localStorage.setItem('durus-look-2', JSON.stringify(x)); }); await p.reload(); await passe(600);
    const bc = await p.locator('[data-c="choisir"]').boundingBox(); await p.touchscreen.tap(bc.x + bc.width / 2, bc.y + bc.height / 2); await passe(450); const b2 = await p.locator('[data-c="choisir"]').boundingBox(); await p.touchscreen.tap(b2.x + b2.width / 2, b2.y + b2.height / 2); await passe(900);
    if (await p.evaluate(() => Object.keys(JSON.parse(localStorage.getItem('durus-look-2')).choix).join()) !== 'couleur') faute('le double appui a choisi la question suivante');
    for (let i = 0; i < 3; i++) { await c('choisir'); await passe(500); } await passe(600); await c('pas:5');
    // 3. la mise à jour : passer, puis la faire
    await c('plein'); await verifie('maj'); await a('maj:tard'); await vaut('.prat.maj', 'Mise à jour'); await c('plein'); await c('plein'); if (!await p.locator('.majf').count()) faute('mise à jour pas reproposée'); await a('maj:go'); await passe(1200); await verifie('maj-encours'); await passe(2600); await verifie('maj-prete'); await a('maj:fin'); await verifie('accueil');
    await p.evaluate(() => document.querySelector('.zone').scrollTo(0, 9999)); await verifie('accueil-bas');
    // 4. la leçon : quitter ne compte pas ; la fin propose les cartes ; la journée se complète
    await a('reprendre'); await verifie('lecon'); await a('garder'); await a('retour'); await vaut('.hmil', 'étape 3'); await a('onglet:sentier'); await verifie('montee'); await vaut('.mhaut', '2 sur 7');
    await a('feuille:etape:4'); await verifie('etape-fermee'); await p.mouse.click(w / 2, 90); await a('feuille:sentiers'); await verifie('choix-sentier'); await a('mon:wudu'); await verifie('montee-wudu'); await a('feuille:sentiers'); await a('mon:fond');
    await a('grimper'); await passe(1100); await vaut('.sous', 'Ibrâhîm'); await a('film:fin'); await verifie('etape-finie');
    await a('parler:raconte'); await passe(1300); await verifie('raconte'); await a('parle:raconte'); await passe(2900); await verifie('reponse'); await a('va:conv:famille'); await verifie('conversation-raconte'); await vaut('.fil', 'Très clair'); await a('retour');
    await a('parler:pratique'); await passe(1100); await a('parle:pratique'); await a('voirsentier'); await verifie('montee-apres'); await vaut('.mhaut', '3 sur 7'); await a('onglet:jour'); await vaut('.hmil', '5 cartes'); await verifie('accueil-cartes'); await a('pratiquefaite');
    await t('.geant'); await verifie('carte-face');
    // devant et dos : le mot et la phrase ne bougent pas
    const pos = () => p.evaluate(() => ['.motg', '.phrase'].map(s => Math.round(document.querySelector(s).getBoundingClientRect().top)).join()); const av = await pos(); await a('voir'); await passe(500); if (await pos() !== av) faute('la carte bouge entre devant et dos'); await verifie('carte-dos');
    await a('feuille:aide'); await verifie('coup-de-main'); await a('aide:mere'); await passe(2900); await verifie('aide-recue'); await passe(3600); await a('note:0');
    await a('oreille'); await verifie('sans-regarder'); await a('oreille:sais'); await vaut('.oeil', 'Je sais'); await a('retour');
    for (let i = 0; i < 5; i++) { await a('voir'); if (i > 0 && i < 4) await verifie('carte-dos-' + i); await a('note:1'); }
    await vaut('.bravo', 'Journée complète'); await verifie('journee-complete'); await a('onglet:jour'); await vaut('.hmil', 'Journée complète'); await verifie('accueil-libre'); await a('tard:0'); await a('retour');
    // 5. Coran : la suite part seule, en boucle, par cœur, la dernière revient à la première, le son reste
    await a('onglet:coran'); await verifie('coran'); await a('saut:80'); await verifie('coran-80');
    if (!await p.locator('#s80').evaluate(e => { const r = e.getBoundingClientRect(), z = document.querySelector('.zone').getBoundingClientRect(); return r.top >= z.top && r.bottom <= z.bottom; })) faute('80 pas visible');
    await a('sourate:80'); await verifie('coran-lecture'); await vaut('.num', '80'); await a('coran:fin'); await verifie('coran-suite'); await passe(3300); await vaut('.num', '81');
    await a('coran:boucle'); await a('coran:fin'); await passe(3300); await vaut('.num', '81'); await a('coran:boucle'); await a('coran:coeur'); await vaut('.phase', 'Écoute'); await passe(3200); await vaut('.phase', 'À toi'); await verifie('par-coeur'); await a('coran:coeur');
    await a('feuille:recit'); await verifie('recitateurs'); await a('recit:1'); await a('dodo'); await a('retour'); await a('sourate:114'); await a('coran:fin'); await passe(3300); await vaut('.num', '1'); await a('retour');
    await a('onglet:famille'); await vaut('.mini', 'Fatiha'); await verifie('famille'); await a('va:conv:mere'); await verifie('ecouter-en-discutant'); await a('feuille:joindre:mere'); await verifie('joindre'); await a('joint:mere:lecon');
    await p.fill('#msg', '<b>Salam</b>'); await p.press('#msg', 'Enter'); await vaut('.fil', '<b>Salam</b>'); await passe(1700); await vaut('.fil', 'Bien reçu'); await verifie('conversation'); await a('envoi:mere'); await passe(1100); await a('parle:conv,mere'); await a('retour'); await a('mini:stop');
    // 6. radio, compilations, Shorts, chercher
    await a('onglet:jour'); await a('va:radio'); await verifie('radio'); for (const x of ['coran', 'compil', 'mots']) { await a('chaine:1'); await verifie('radio-' + x); } await a('radio:suite'); await a('retour'); await vaut('.mini', 'Radio'); await a('mini:stop');
    await a('va:compils'); await verifie('compilations'); await a('compil:priere-1'); await a('extrait:1'); await vaut('.temps', 'Extrait 2'); await verifie('compilation'); await a('resterlong'); if (await p.locator('.segs').count()) faute('rester ne garde pas la leçon entière'); await a('film:fin'); await verifie('compilation-fin'); await a('retour'); await a('retour');
    await a('onglet:shorts'); await verifie('shorts'); await a('garder'); const x = await p.locator('.cbas .piste').boundingBox(); await p.mouse.click(x.x + x.width * .96, x.y + x.height / 2); await passe(2000); await verifie('short-fin'); await passe(2700); await vaut('.cbas', 'Parler arabe'); await a('rester'); await verifie('short-rester'); await a('retour');
    await a('va:chercher'); await verifie('chercher'); await p.fill('#q', 'pri'); await verifie('chercher-pri'); await p.fill('#q', 'zzz'); await vaut('#res', 'Rien'); await p.fill('#q', ''); await a('dicter'); await passe(1800); await vaut('#res', 'prière'); await p.fill('#q', ''); await a('sujet:0'); await verifie('sujet'); await a('retour'); await a('retour');
    await a('onglet:sentier'); await p.evaluate(() => document.querySelector('.zone').scrollTo(0, 0)); await verifie('sommet'); await p.evaluate(() => document.querySelector('.zone').scrollTo(0, 99999)); await a('va:test'); await verifie('test'); await a('rep:0'); await a('rep:suite'); await a('rep:6'); await verifie('test-juste'); await a('rep:suite'); await vaut('.bravo', 'C’est noté'); await verifie('test-fin'); await a('retour');
    await a('onglet:jour'); await a('feuille:profil'); await verifie('profil'); await a('couleur:B'); await verifie('profil-jour'); await a('emporter'); await passe(1800); await vaut('.feuille', 'Dans ton téléphone'); await p.mouse.click(w / 2, 80); await c('plein');
    // 7. tout ouvrir : chaque bouton, dans les 16 mélanges, sans erreur ni bouton mort
    if (!VITE) for (const m of 'ABCDEFGHIJKLMNOP') {
      const i = m.charCodeAt(0) - 65, l = k => 'AB'[i >> k & 1], cfg = { couleur: l(0), accueil: l(1), sentier: l(2), menu: l(3), neuf: true }; ou = 'mélange ' + JSON.stringify(cfg);
      (await p.evaluate(async cfg => {
        const T = document.querySelector('#tel'), L = [], z = () => T.querySelector('.zone').outerHTML + (T.querySelector('.voileb,.majf')?.outerHTML || '') + (T.querySelector('.dit:not([hidden])')?.textContent || '') + (T.querySelector('.pied')?.outerHTML || '');
        const M = v => MiniApp.monter(T, cfg, v);
        const essaie = (depart, nom) => { M(depart); const liste = [...new Set([...T.querySelectorAll('[data-a]')].map(x => x.dataset.a))];
          for (const x of liste) { M(depart); const e = T.querySelector(`[data-a="${CSS.escape(x)}"]`); if (e.disabled) continue; const avant = z(); try { e.click(); } catch (r) { L.push(nom + ' > ' + x + ' : ' + r.message); continue; } if (z() === avant && !/^(piste|saut|grimper|son|dicter|onglet|feuille|recit|film)/.test(x)) L.push('sans effet : ' + nom + ' > ' + x); if (/undefined|NaN|null/.test(T.innerText)) L.push('texte faux : ' + nom + ' > ' + x); for (const g of T.getAnimations({ subtree: true })) if (g.effect.getTiming().iterations !== Infinity) g.finish(); // une carte qui glisse n'est pas un débordement
          if (T.querySelector('.zone').scrollWidth > T.clientWidth + 1) L.push('trop large : ' + nom + ' > ' + x); } };
        for (const v of ['jour', 'sentier', 'coran', 'shorts', 'famille', 'chercher', 'compils', 'radio', 'lecteurcoran', 'test']) essaie({ vue: v }, v);
        for (const d of MiniApp.IDEES) essaie({ idee: d.k }, 'idée ' + d.k);
        return [...new Set(L)];
      }, cfg)).forEach(faute);
      for (const v of [[], ['sentier'], ['coran'], ['famille']]) { await p.evaluate(([cfg, v]) => MiniApp.monter(document.querySelector('#tel'), cfg, { vue: v }), [cfg, v[0]]); if (i < 8 && w === 360) await verifie(`mel-${m}-${v[0] || 'jour'}`); }
    }
    await p.reload(); await passe(500); await vaut('#bas', 'Je valide'); await verifie('rechargement');
    await ctx.close();
  }
  await b.close(); console.log(n + ' captures dans ' + out); if (err.length) { console.log('ÉCHEC\n' + [...new Set(err)].join('\n')); process.exit(1); } console.log('ok : aucune erreur, aucun débordement');
})().catch(e => { console.error(e.message.slice(0, 600)); process.exit(1); });
