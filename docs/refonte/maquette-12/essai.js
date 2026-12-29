// Parcours complet, 3 tailles. node essai.js [dossier des captures]. TAILLE=320 : une seule ; VITE=1 : sans les mélanges ; SUITE=1 : seulement les fonctions du 29/12
// Échoue sur une erreur JS, un débordement, un bouton trop petit ou sans effet, une demande réseau.
const { chromium } = require('playwright'), path = require('path'), out = process.argv[2] || '/tmp/m12';
require('fs').mkdirSync(out, { recursive: true });
const VITE = +process.env.VITE || 0;
const err = [];
(async () => {
  const b = await chromium.launch(); let n = 0;
  for (const [w, h] of [[360, 780], [320, 640], [430, 930]].filter(t => process.env.TAILLE ? t[0] == process.env.TAILLE : !VITE || t[0] < 430)) {
    const ctx = await b.newContext({ viewport: { width: w, height: h }, hasTouch: true, isMobile: true, deviceScaleFactor: 2 }), p = await ctx.newPage();
    let ou = ''; const faute = m => err.push(`${w} ${ou} : ${m}`);
    p.on('pageerror', e => faute(e.message + ' ' + (e.stack || '').split('\n')[1])); p.on('console', m => m.type() === 'error' && faute(m.text())); p.on('request', r => /^https?:/.test(r.url()) && faute('réseau ' + r.url())); p.on('requestfailed', r => faute('fichier absent ' + r.url()));
    const verifie = async nom => {
      ou = nom; await p.waitForTimeout(650);
      for (const x of await p.evaluate(nom => {
        const L = [], W = innerWidth, t = document.querySelector('#tel').getBoundingClientRect();
        if (document.documentElement.scrollWidth > W) L.push('page trop large');
        const z = document.querySelector('.zone'); if (z && z.scrollWidth > z.clientWidth + 1) L.push('écran trop large ' + z.scrollWidth + '>' + z.clientWidth);
        for (const e of document.querySelectorAll('button,h1,h2,b,.ar,.ru,small,.outils button')) {
          const r = e.getBoundingClientRect(); if (!r.width || e.closest('.defile,.recits,.vite,.mots') || !e.checkVisibility({ visibilityProperty: true }) || e.classList.contains('noeud')) continue;
          if (r.left < -1 || r.right > W + 1) L.push('sort de l’écran : ' + (e.className || e.textContent.slice(0, 30)));
          if (e.tagName === 'BUTTON' && !e.classList.contains('simu') && !e.closest('.segs') && (r.height < 34 || r.width < 34)) L.push(`bouton petit ${Math.round(r.width)}x${Math.round(r.height)} : ` + (e.dataset.a || e.dataset.c));
          const s = getComputedStyle(e); if (e.scrollWidth > e.clientWidth + 2 && e.clientWidth && s.display !== 'inline' && s.textOverflow !== 'ellipsis' && e.tagName !== 'BUTTON' && !e.closest('.conv,.mini')) L.push('texte coupé : ' + e.textContent.trim().slice(0, 30));
        }
        const ls = [...document.querySelectorAll('.noeud')].map(e => [e.querySelector('.l').getBoundingClientRect(), e.textContent.slice(0, 25)]);
        ls.forEach(([r, x], i) => { if (r.left < 4 || r.right > W - 4) L.push('étape coupée : ' + x); const s = ls[i + 1]?.[0]; if (s && s.bottom > r.top + 2 && s.left < r.right && r.left < s.right) L.push('étapes l’une sur l’autre : ' + x); });
        for (const b of document.querySelectorAll('.onglets button')) for (const s of b.querySelectorAll('span')) if (s.getBoundingClientRect().width > b.getBoundingClientRect().width + 1) L.push('onglet trop étroit : ' + s.textContent);
        // le message court ne cache aucun titre
        { const d = document.querySelector('.dit:not([hidden])')?.getBoundingClientRect(); if (d) for (const e of document.querySelectorAll('#tel h1,#tel h2')) { const r = e.getBoundingClientRect(), z = (e.closest('.zone,.feuille') || e).getBoundingClientRect(), a = Math.max(r.top, z.top), b = Math.min(r.bottom, z.bottom); if (e.checkVisibility() && b > a && a < d.bottom && b > d.top && r.left < d.right && r.right > d.left) L.push('message sur le titre : ' + e.textContent.slice(0, 30)); } }
        // sous-titres d'exemple : toujours marqués
        for (const s of document.querySelectorAll('.st')) { if (!s.querySelector('.exlab')?.checkVisibility()) L.push('sous-titre sans « exemple »'); }
        // question de la liste et carte : rien de coupé
        if (z) { const y = z.getBoundingClientRect(); for (const e of z.querySelectorAll(nom === 'change-carte' ? '.quest,.rep,.cite,.note' : '.liste .quest')) { const r = e.getBoundingClientRect(); if (r.height && (r.top < y.top - 1 || r.bottom > y.bottom + 1)) L.push('coupé : ' + e.className); } }
        // aucune ligne avec un mot tout seul à la fin ; l'arabe toujours plus grand que le français à côté
        const vus = e => e.checkVisibility({ visibilityProperty: true, opacityProperty: true }) && e.getBoundingClientRect().width;
        for (const e of document.querySelectorAll('#page *')) {
          if (!vus(e) || e.closest('.mini,.defile,.recits,.onglets,.vite,.mots,svg')) continue;
          const textes = [...e.childNodes].filter(x => x.nodeType === 3 && x.textContent.trim()); if (!textes.length) continue;
          const mots = []; for (const x of textes) for (const m of x.textContent.matchAll(/[^ \t\n]+/g)) { const r = document.createRange(); r.setStart(x, m.index); r.setEnd(x, m.index + m[0].length); const c = r.getClientRects()[0]; if (c) mots.push([Math.round(c.top + c.height / 2), m[0]]); }
          if (mots.length >= 4) { const y = mots.at(-1)[0]; if (mots.filter(m => Math.abs(m[0] - y) < 6).length === 1 && mots.some(m => m[0] < y - 8)) L.push('mot seul à la fin : ' + e.textContent.trim().slice(0, 50)); }
        }
        const fs = e => parseFloat(getComputedStyle(e).fontSize);
        for (const g of document.querySelectorAll('#tel :is(.serre,.lig,.st,.stm,.motd,.cartem,.oeil,.stmot,.soirr)')) {
          const ar = [...g.querySelectorAll('.ar,[lang=ar]')].filter(e => vus(e) && e.textContent.trim() && !e.closest('.note')); if (!ar.length) continue;
          const fr = [...g.querySelectorAll('*')].filter(e => vus(e) && !e.closest('.ar,[lang=ar],button.lsource,.exlab,.nvo,.note') && [...e.childNodes].some(x => x.nodeType === 3 && /[a-zà-ÿ]{2}/i.test(x.textContent)));
          const a = Math.min(...ar.map(fs)), f = Math.max(0, ...fr.map(fs)); if (a < f * 1.12) L.push(`arabe trop petit ${a} pour français ${f} : ${g.className}`);
        }
        if (/undefined|NaN|null|—/.test(document.querySelector('#page').innerText)) L.push('texte faux');
        const q = document.querySelector('.app'), v = document.querySelector('.vue'); if (q.scrollLeft || v.scrollLeft || Math.abs(v.getBoundingClientRect().left - q.getBoundingClientRect().left) > 1) L.push('écran décalé');
        if (t.height < innerHeight * .5) L.push('aperçu trop petit : ' + Math.round(t.height));
        return [...new Set(L)];
      }, nom)) faute(x);
      await p.screenshot({ path: `${out}/${w}-${String(++n).padStart(3, '0')}-${nom}.png` });
    };
    const t = async s => { ou = s; const l = p.locator(s).first(); await (await l.evaluate(e => e.classList.contains('noeud')).catch(() => 0) ? l.locator('.r') : l).click({ timeout: 4000 }); await p.waitForTimeout(120); };
    const a = x => t(`#tel [data-a="${x}"]`), c = x => t(`[data-c="${x}"]`);
    const vaut = async (s, attendu) => { const x = await p.locator(s).first().innerText({ timeout: 1500 }).catch(() => 'absent'); if (!x.includes(attendu)) faute(`« ${s} » : ${x} au lieu de ${attendu}`); };
    const passe = async ms => p.waitForTimeout(ms);
    await p.goto('file://' + path.join(__dirname, 'index.html')); await passe(700);
    const lire = () => p.evaluate(() => JSON.parse(localStorage.getItem('durus-look-3')));
    const ecran = async k => { await c('pas:0'); const i = await p.evaluate(k => [...document.querySelectorAll('#liste button')].findIndex(b => b.textContent.startsWith(k)), k); if (i < 0) return faute('tuile absente : ' + k); await c('neuf:' + i); };
    if (!process.env.SUITE) {
    // 1. ce qui a changé : le nouveau en haut, numéroté, puis chaque écran un par un
    const NB = await p.locator('#liste button').count(), NEUF = await p.locator('#liste .neuf1').count();
    if ((await p.locator('#liste em').allInnerTexts()).join() !== Array.from({ length: NEUF }, (_, i) => 'Nouveau ' + (i + 1)).join() || (await p.locator('#liste h2').allInnerTexts()).join() !== 'Nouveau,Avant') faute('le nouveau n’est pas numéroté en haut');
    await vaut('#question', 'Ce qui a changé'); await verifie('change-liste'); await p.locator('#bas .choisir').click();
    for (let i = 0; i < NB; i++) { const nom = (await lire()).vus.at(-1); await verifie('change-' + nom); if (i < NB - 1) await p.locator('#bas .choisir').click(); }
    if ((await lire()).vus.length !== NB) faute('un changement manque'); await c('liste'); await vaut('#bas', 'Voir le choix'); await ecran('Invocations'); await vaut('#question', 'Invocations'); await c('avant'); await vaut('#question', 'Coran');
    // 2. le choix qui reste ; un second appui trop rapide ne valide pas
    await c('pas:2'); await c('ouvrir'); await vaut('.reste', 'Longues listes'); await verifie('monappli-rien'); await c('fermer');
    await c('pas:1'); for (const v of ['B', 'A']) { await c('var:' + v); await verifie('liste-' + v); }
    const bc = await p.locator('[data-c="choisir"]').boundingBox(); await p.touchscreen.tap(bc.x + bc.width / 2, bc.y + bc.height / 2); await passe(450); await p.touchscreen.tap(bc.x + bc.width / 2, bc.y + bc.height / 2); await passe(900);
    if ((await lire()).envoi || (await lire()).choix.liste !== 'A') faute('le double appui a envoyé'); if (await p.locator('[data-c="fermer"]').count()) await p.locator('.tiroir [data-c="fermer"]').click();
    await vaut('#question', 'Mon appli'); await vaut('#bas', 'Fini'); await verifie('monappli'); await c('ouvrir'); await c('confirmer:validation'); await vaut('.tiroir', 'Confirmer'); await vaut('.mes', 'Ligne par ligne'); if ((await lire()).envoi) faute('un seul appui envoie'); await verifie('monappli-confirmer'); await c('retourt'); await c('fermer');
    // 3. la mise à jour : passer, puis la faire
    await c('plein'); await verifie('maj'); await a('maj:tard'); await vaut('.prat.maj', 'Mise à jour'); await c('plein'); await c('plein'); if (!await p.locator('.majf').count()) faute('mise à jour pas reproposée'); await a('maj:go'); await passe(1200); await verifie('maj-encours'); await passe(2600); await verifie('maj-prete'); await a('maj:fin'); await verifie('accueil');
    await p.evaluate(() => document.querySelector('.zone').scrollTo(0, 9999)); await verifie('accueil-bas');
    // la semaine annonce la veille et le jour même, les 7 jours
    const sem = await p.evaluate(() => { const d = Date, R = []; for (let i = 0; i < 7; i++) { window.Date = class extends d { constructor(...x) { super(...(x.length ? x : [2026, 11, 21 + i, 9])); } static now() { return d.now(); } }; MiniApp.monter(document.querySelector('#tel'), {}); R.push([...document.querySelectorAll('.annonce b')].map(x => x.textContent).join('+')); } window.Date = d; MiniApp.monter(document.querySelector('#tel'), {}); return R; });
    if (sem.join('|') !== 'Jeûne du lundi||Jeûne du jeudi|Jeûne du jeudi+Vendredi, la mosquée|Vendredi, la mosquée||Jeûne du lundi') faute('semaine : ' + sem.join('|'));
    // 4. la leçon : le son suit partout, la place est gardée ; quitter ne compte pas
    const t0 = () => p.locator('#mtps').innerText().then(x => { const [m, s] = x.split(' ')[0].split(':'); return m * 60 + +s; });
    await a('reprendre'); await verifie('lecon'); await a('garder'); await a('feuille:rate'); await verifie('jai-rate'); await a('rater:60'); await vaut('.dit', 'Repris'); await a('retour'); await vaut('.hmil', '3 sur 7'); await vaut('.mini', 'Ibrâhîm'); await verifie('petit-lecteur');
    await a('onglet:famille'); const x1 = await t0(); await a('mini:recule'); const x2 = await t0(); if (x1 - x2 < 12 || x1 - x2 > 16) faute('reculer de 15 : ' + x1 + ' puis ' + x2); await a('va:conv:mere'); await vaut('.mini', 'Ibrâhîm'); await verifie('ecouter-en-discutant');
    await a('envoi:mere'); await passe(1100); const x3 = await t0(); await a('parle:conv,mere'); await passe(500); if (await t0() < x3 || await t0() > x3 + 4 || !await p.locator('[data-a="mini:joue"][aria-label="Pause"]').count()) faute('le son ne reprend pas après le vocal'); await a('retour');
    await a('mini:joue'); const x4 = await t0(); await passe(4300); await a('mini:joue'); if (Math.abs(await t0() - (x4 - 5)) > 2) faute('ne reprend pas 5 s avant'); await a('mini:stop'); await a('onglet:jour'); await vaut('.hmil', 'Reprendre');
    await a('onglet:sentier'); await verifie('montee'); await vaut('.mhaut', '2 sur 7');
    await a('feuille:etape:4'); await verifie('etape-fermee'); await p.mouse.click(w / 2, 90); await a('feuille:sentiers'); await verifie('choix-sentier'); await a('mon:wudu'); await verifie('montee-wudu'); await a('feuille:sentiers'); await a('mon:fond');
    await a('grimper'); await passe(1100); await vaut('.vtitre', 'Ibrâhîm');
    // coup de main : un passage de la vidéo, la réponse revient dessus
    await a('demander'); if (await p.locator('.grandes.va').count()) faute('le son continue pendant le choix du passage'); await a('pass:-15'); await verifie('passage'); await a('aide:mere'); if (!await p.locator('.grandes.va').count()) faute('le son ne reprend pas après la demande'); await passe(2900); await verifie('aide-recue'); await t('.notif'); await vaut('.expl', 't’explique ce passage'); await verifie('passage-explique'); await a('retour');
    await a('onglet:famille'); await a('va:conv:frere'); await verifie('passage-demande'); await t('.fil .lecm'); await vaut('.expl', 'ne comprend pas'); await verifie('passage-a-expliquer'); await a('parler:repond'); await passe(1100); await a('parle:repond'); await a('retour'); await vaut('.fil', '3:00'); await a('retour');
    await a('onglet:jour'); await a('reprendre'); await a('film:fin'); await verifie('etape-finie');
    await a('parler:raconte'); await passe(1300); await verifie('raconte'); await a('parle:raconte'); await verifie('raconte-pour-qui'); await a('pour:mere'); await vaut('.feuille', 'Garder et envoyer'); await p.locator('.feuille .plein').click(); await vaut('.gestes', 'Raconté');
    await a('parler:pratique'); await passe(1100); await a('parle:pratique'); await a('voirsentier'); await verifie('montee-apres'); await vaut('.mhaut', '3 sur 7'); await vaut('.dit2', 'Ta voix'); await a('onglet:jour'); await vaut('.hmil', '5 cartes'); await verifie('accueil-cartes'); await a('pratiquefaite'); await vaut('.dit', 'La science se vit');
    // en écoute : la fin ramène deux mots, puis la suite part seule ; un mot su ne revient pas en carte
    await a('casque'); await verifie('ecouter'); await a('film:fin'); await vaut('.stmot', 'Ton mot'); await verifie('mots-entre-lecons'); await a('motr:sais'); await a('motr:passe'); await vaut('.vtitre', 'adoration'); await a('chaine:1'); await verifie('ecouter-compilations'); await a('retour'); await a('mini:stop'); await vaut('.hmil', '4 cartes');
    await t('.geant'); await verifie('carte-face');
    // devant et dos : le mot et la phrase ne bougent pas
    const pos = () => p.evaluate(() => ['.motg', '.phrase'].map(s => Math.round(document.querySelector(s).getBoundingClientRect().top)).join()); const av = await pos(); if (!await p.locator('.sonl .reecoute').isVisible()) faute('pas de réécouter au centre'); await a('voir'); await passe(500); if (await pos() !== av) faute('la carte bouge entre devant et dos'); await verifie('carte-dos');
    // la carte ramène à la seconde exacte, puis « retour » ramène à la carte
    await t('.lsource'); await passe(300); await vaut('#tps', '5:0'); await verifie('carte-video'); await a('retour'); if (!await p.locator('.serre.dos').count()) faute('la carte est perdue après la vidéo'); await a('note:1');
    await a('oreille'); await verifie('sans-regarder'); await a('oreille:sais'); await vaut('.oeil', 'Je sais'); await a('retour');
    await a('voir'); await verifie('carte-question'); await a('feuille:aide'); await verifie('aide-carte'); await a('aide:pere'); await a('note:1');
    // la liste : ligne par ligne, seule l'oubliée revient
    await verifie('liste-debut'); await a('ligne:1'); await a('ligne:1'); if (await p.locator('.lig:not(.cachee1)').count() !== 2) faute('deux lignes attendues'); await verifie('liste-2'); await a('ligne:tout'); await a('oubli:3'); await verifie('liste-oubli'); await a('note:0');
    await a('voir'); await verifie('carte-hadith'); await a('note:1'); if (await p.locator('.cachee1').count() !== 1) faute('la ligne oubliée ne revient pas seule'); await a('ligne:1'); await verifie('liste-revient'); await a('note:1');
    await vaut('.bravo', 'Journée complète'); await verifie('journee-complete'); await a('onglet:jour'); await vaut('.hmil', 'Journée complète'); await verifie('accueil-libre'); await a('va:conv:pere'); await verifie('carte-envoyee'); await a('retour');
    // 5. Coran : deux appuis, la suite part seule, jamais répété sans le demander, passages gardés
    await a('onglet:coran'); await verifie('coran'); await a('fav:0'); await vaut('.lcm', 'Baqara'); await a('retour'); await a('saut:80'); await verifie('coran-80');
    if (!await p.locator('#s80').evaluate(e => { const r = e.getBoundingClientRect(), z = document.querySelector('.zone').getBoundingClientRect(); return r.top >= z.top && r.bottom <= z.bottom; })) faute('80 pas visible');
    await a('sourate:80'); await verifie('coran-lecture'); await vaut('.num', '80'); await a('coran:garde'); await a('feuille:sens'); await vaut('.feuille', 'à venir'); await verifie('coran-comprendre'); await p.mouse.click(w / 2, 80); await a('coran:fin'); await verifie('coran-suite'); await passe(3300); await vaut('.num', '81');
    await a('coran:boucle'); await a('coran:fin'); await passe(3300); await vaut('.num', '81'); await a('coran:boucle'); await a('coran:coeur'); await vaut('.phase', 'Écoute'); await passe(3200); await vaut('.phase', 'À toi'); await verifie('apprendre'); await a('coran:coeur');
    await a('feuille:recit'); await verifie('recitateurs'); await a('recit:1'); await a('dodo'); await a('retour'); await vaut('.portee', 'Abasa'); await a('sourate:114'); await a('coran:fin'); await passe(3300); await vaut('.num', '1'); await a('retour');
    await a('onglet:famille'); await vaut('.mini', 'Fatiha'); await verifie('famille');
    // les invocations : dans l'ordre, sans rien toucher ; ligne par ligne ; sans le son
    await a('onglet:coran'); await a('zikr:soir'); await verifie('invocations'); await passe(7200); await vaut('.zmil', '2 sur 5'); await a('zk:rep'); await passe(2700); await vaut('.zphase', 'À toi'); await verifie('invocations-repete'); await a('zk:sens'); await vaut('.zsens', 'à venir'); await verifie('invocations-sens'); await a('zk:garde'); await a('zk:son'); await vaut('.zphase', 'Lis'); for (let i = 0; i < 4; i++) await a('zk:suite'); await vaut('.bravo', 'Invocations du soir'); await verifie('invocations-fin'); await a('retour'); await vaut('.portee', 'Soir, n°'); await p.evaluate(() => document.querySelector('.zone').scrollTo(0, 260)); await verifie('coran-passages');
    // 6. la famille
    await a('onglet:famille'); await a('va:conv:mere'); await vaut('.fil', 'Tu viens'); await t('.lire'); await vaut('.dit', 'voix haute'); await a('feuille:joindre:mere'); await verifie('joindre'); await a('joint:mere:carte');
    await p.fill('#msg', '<b>Salam</b>'); await p.press('#msg', 'Enter'); await vaut('.fil', '<b>Salam</b>'); await passe(1700); await vaut('.fil', 'Bien reçu'); await verifie('conversation'); await a('retour'); if (await p.locator('.mini').count()) await a('mini:stop');
    // 7. explorer : un short, puis ça continue
    await a('onglet:explorer'); await verifie('explorer'); await a('va:compils'); await verifie('compilations'); await a('compil:priere-1'); await a('extrait:1'); await vaut('.temps', 'Extrait 2'); await verifie('compilation'); await a('resterlong'); if (await p.locator('.segs').count()) faute('rester ne garde pas la leçon entière'); await a('film:fin'); await verifie('compilation-fin'); await a('retour'); await a('retour');
    await a('short:0'); await verifie('short'); await a('garder'); const x = await p.locator('.cbas .piste').boundingBox(); await p.mouse.click(x.x + x.width * .96, x.y + x.height / 2); await passe(2000); await verifie('short-fin'); await passe(2700); await vaut('.cbas', 'Parler arabe'); await a('rester'); await verifie('short-rester'); await a('retour'); await a('retour'); await vaut('#res', 'Plus tard'); await a('mini:stop');
    await p.fill('#q', 'pri'); await verifie('chercher-pri'); await p.fill('#q', 'zzz'); await vaut('#res', 'Rien'); await p.fill('#q', ''); await a('dicter'); await passe(1800); await vaut('#res', 'prière'); await p.fill('#q', ''); await a('sujet:0'); await verifie('sujet'); await a('retour');
    await a('onglet:sentier'); await p.evaluate(() => document.querySelector('.zone').scrollTo(0, 0)); await verifie('sommet'); await p.evaluate(() => document.querySelector('.zone').scrollTo(0, 99999)); await a('va:test'); await verifie('test'); await a('rep:0'); await a('rep:suite'); await a('rep:6'); await verifie('test-juste'); await a('rep:suite'); await vaut('.bravo', 'C’est noté'); await verifie('test-fin'); await a('retour');
    // recommander : un proche, discrètement ou avec le nom ; chez le proche, « Pour toi » parmi les vidéos, sans message ni alerte
    await p.evaluate(() => MiniApp.monter(document.querySelector('#tel'), {}, { demo: 'reco' })); await verifie('reco-lecon');
    await a('recommander'); await verifie('reco-qui'); await a('recoqui:mere'); await vaut('.feuille', 'Discrètement'); await verifie('reco-comment'); await a('recoenvoi:mere:0'); await verifie('reco-fait'); await a('chez:mere:0'); await vaut('.pourtoi', 'de ta famille'); await verifie('reco-chez');
    if (await p.locator('#tel .mini, #tel .notif, #tel .nb').count()) faute('le proche reçoit une alerte'); await a('pourtoi'); await verifie('reco-regarde'); await a('retour'); await vaut('.pourtoi', 'de ta famille'); await a('retour'); await a('recommander'); await a('recoqui:frere'); await a('recoenvoi:frere:1'); await a('chez:frere:1'); await vaut('.pourtoi', 'de ton frère'); await verifie('reco-nom');
    await p.evaluate(() => MiniApp.monter(document.querySelector('#tel'), {}, { vue: 'shorts' })); await a('recommander'); await a('recoqui:pere'); await a('recoenvoi:pere:0'); await a('chez:pere:0'); await verifie('reco-court-chez'); await a('pourtoi'); await verifie('reco-court'); await p.evaluate(() => MiniApp.monter(document.querySelector('#tel'), {}));
    // 8. à ma façon : jour gardé, écriture plus grosse sur les 5 onglets
    await a('feuille:profil'); await verifie('profil'); if (await p.locator('#tel [data-a^="couleur"]').count()) faute('le jour est encore proposé'); await a('emporter'); await passe(1800); await vaut('.feuille', 'Dans ton téléphone'); await a('opt:voix'); await a('opt:voix'); await a('opt:gros'); await p.mouse.click(w / 2, 75);
    for (const o of ['jour', 'sentier', 'coran', 'explorer', 'famille']) { await a('onglet:' + o); await verifie('gros-' + o); } await a('feuille:profil'); await a('opt:gros'); await p.mouse.click(w / 2, 75); await c('plein');
    }
    // envoyer un moment : 2 appuis, puis chez le proche 3 minutes sans longueur totale, puis la suite
    await c('pas:0'); await verifie('nouveau-liste'); await ecran('Envoyer un moment'); await verifie('moment-toi'); await a('moment'); await verifie('moment-qui'); if (!await p.evaluate(() => [...document.querySelectorAll('#tel .colle button')].every(e => { const r = e.getBoundingClientRect(); return e.contains(document.elementFromPoint(r.x + r.width / 2, r.y + r.height / 2)); }))) faute('WhatsApp ou une personne caché sans défiler'); if (!await p.evaluate(() => { const r = document.querySelector('#tel .durees .on').getBoundingClientRect(), h = document.elementFromPoint(r.x + r.width / 2, r.y + r.height / 2); return h?.closest('.durees'); })) faute('la longueur est cachée'); await vaut('.frise', 'Tu es ici'); const st1 = await p.locator('.stm .stf').innerText(), de = () => p.locator('.frise b').innerText(), d0 = await de(); await a('mom:-30'); if (await de() === d0 || await p.locator('.stm .stf').innerText() === st1) faute('30 s avant ne change ni le passage ni le sous-titre'); await a('momd:60'); await a('momd:300'); await verifie('moment-5min'); await a('momd:180'); await a('momenvoi:mere'); await vaut('.feuille', 'Envoyé à Mère'); await verifie('moment-envoye'); await t('#tel .feuille [data-a="cote:lui"]'); await vaut('.grandcourt', '3 min');
    const long = () => p.evaluate(() => /\d h \d|1:10:|\d+:\d\d:\d\d/.test(document.querySelector('#tel .vue').innerText)); if (await long()) faute('la longue durée se voit'); await verifie('moment-chez');
    await a('voirclip'); await vaut('#tps', '0:0'); if (await long()) faute('la longue durée se voit dans le passage'); await verifie('moment-passage'); await a('clip:fin'); await vaut('.finc', 'la suite'); if (await long()) faute('longue durée à la fin'); await verifie('moment-fin'); await a('clip:suite'); await vaut('.vtitre', ''); if (!await p.locator('#tel .vivant').count()) faute('la leçon entière ne s’ouvre pas'); await verifie('moment-suite');
    await a('retour'); await a('retour'); await a('retour'); if (await p.locator('.duo button.on').innerText() !== 'Toi') faute('retour à « Toi »');
    // réagir en direct : posé à la seconde, sans compteur, et l'autre le voit à ce moment
    await ecran('Réagir'); await verifie('reac-toi'); await a('reac:coeur'); await passe(200); await verifie('reac-coeur'); await a('reac:baraka'); await a('parler:moment'); await passe(1200); await verifie('reac-micro'); await a('parle:moment'); if (await p.locator('#tel .ep').count() !== 3) faute('3 marques attendues'); if (await p.locator('#tel .bm').count()) faute('on voit sa propre marque en bulle'); await verifie('reac-poses');
    await a('cote:lui'); await passe(1600); await vaut('.bm', 'ton fils'); await verifie('reac-chez'); await a('reac:coeur'); await a('clip:fin'); await a('parler:moment'); await passe(600); await a('parle:moment'); await verifie('reac-apres'); await a('cote:moi'); if (!await p.locator('#tel .ep').count()) faute('la réaction ne revient pas');
    await passe(2600); await vaut('.bm', 'Mère');
    // les réactions ne se recouvrent pas, chacune se touche et se rejoue (des deux côtés)
    const eps = async () => { const l = await p.evaluate(() => [...document.querySelectorAll('#tel .ep')].map(e => { const r = e.getBoundingClientRect(), h = document.elementFromPoint(r.x + r.width / 2, r.y + r.height / 2); return [r.left, r.right, e.contains(h), e.dataset.a]; })); l.forEach((x, i) => { if (!x[2]) faute('marque cachée ' + x[3]); if (i && x[0] < l[i - 1][1] - 3) faute('marques l’une sur l’autre'); }); return l; };
    for (const cote of ['lui', 'moi']) { await a('cote:' + cote); await passe(300); for (const x of await eps()) { await a(x[3]); if (!await p.locator('#tel .bm').count()) faute('la marque ne se rejoue pas ' + x[3]); } await verifie('reac-rejoue-' + cote); }
    // la fin du passage : la phrase reste visible dans le petit aperçu
    await ecran('Envoyer un moment'); await a('moment'); await a('momenvoi:mere'); await t('#tel .feuille [data-a="cote:lui"]'); await a('voirclip'); await a('clip:fin'); await verifie('fin-petit');
    if (!await p.evaluate(() => { const e = document.querySelector('#tel .finc p'), r = e.getBoundingClientRect(); return r.height > 0 && e.contains(document.elementFromPoint(r.x + r.width / 2, r.y + r.height / 2)); })) faute('« La leçon continue » est cachée');
    // vidéos reçues : une carte par personne, des points, on glisse ; envoyées dans le chat aussi
    const de1 = async () => (await p.locator('#tel .recug .pt').innerText()).trim(), glisse = d => p.evaluate(d => { const e = document.querySelector('#tel .recug'), t = x => [new Touch({ identifier: 1, target: e, clientX: x, clientY: 300 })]; e.dispatchEvent(new TouchEvent('touchstart', { bubbles: true, touches: t(180), changedTouches: t(180) })); e.dispatchEvent(new TouchEvent('touchend', { bubbles: true, touches: [], changedTouches: t(180 + d) })); }, d);
    await ecran('Tout ce que tu reçois'); await vaut('.attend', '8 autres'); if (await p.locator('#tel .pts button').count() !== 3 || await p.locator('#tel .nb').count()) faute('3 points, sans pastille'); await vaut('.recug', 'dans la discussion'); if (await de1() !== 'De Frère') faute('1re : ' + await de1());
    await glisse(-90); if (await de1() !== 'De Père et Frère') faute('2e : ' + await de1()); await verifie('recues-2'); await glisse(-90); if (await de1() !== 'De Mère') faute('3e : ' + await de1()); await glisse(-90); if (await de1() !== 'De Frère') faute('ne revient pas à la première'); await passe(400); await a('glis:2'); await vaut('.recug', 'rattraper'); await p.waitForTimeout(400);
    await t('#tel .recug'); if (!await p.locator('#tel .segs').count()) faute('la compilation reçue ne s’ouvre pas'); await a('film:fin'); await a('retour').catch(() => {}); await ecran('Tout ce que tu reçois'); await a('recu:0'); await a('reac:coeur'); await a('retour'); if (await p.locator('#tel [data-a="recu:0"]').count() !== 2) faute('la vidéo aimée manque'); await verifie('recues'); await a('retour'); await vaut('.recue1', 'Pour toi'); await verifie('recues-famille');
    // une vidéo envoyée dans la discussion et regardée là-bas compte comme vue ici
    await a('va:conv:famille'); await a('compil:priere-1'); await a('film:fin'); await a('retour'); await a('retour'); await a('va:recues'); if (!await p.locator('#tel section [data-a="recu:2"]').count()) faute('regardée dans le chat, pas marquée vue');
    // le chat expliqué : en bas jusqu'à la croix, le son continue
    await ecran('Le chat'); await vaut('.bienv', 'WhatsApp'); if (!await p.locator('#tel .mini').count()) faute('pas de son pendant le chat'); await verifie('chat-explique'); if (await p.evaluate(() => document.querySelector('#tel #msg').getBoundingClientRect().bottom > document.querySelector('#tel').getBoundingClientRect().bottom)) faute('la ligne « Écrire » est coupée'); await a('retour'); await a('va:conv:mere'); await vaut('.bienv', 'vidéos'); await a('chatvu'); if (await p.locator('#tel .bienv').count()) faute('la croix ne ferme pas'); await a('retour'); await a('va:conv:pere'); if (await p.locator('#tel .bienv').count()) faute('l’explication revient');
    // WhatsApp : dans Durus (le moment, puis rejoindre) ou juste la vidéo
    await ecran('Par WhatsApp'); await vaut('.wam', 'Durus'); await passe(500); if (!await p.evaluate(() => { const e = document.querySelector('#tel .wav'), r = e.getBoundingClientRect(); return e.contains(document.elementFromPoint(r.x + r.width / 2, r.y + r.height / 2)); })) faute('« Envoyer » caché'); await a('wamode:simple'); await vaut('.wam', '20:02'); await verifie('wa-simple'); await a('walien'); await vaut('.dit', 'YouTube'); await a('wamode:durus'); await a('walien'); await vaut('#tps', '0:0'); await vaut('.clipc', 'ablutions'); await verifie('wa-ouvert');
    await a('clip:10'); await vaut('#tps', '0:1'); await a('clip:-10'); const bb = await p.locator('#tel .clipc .piste').boundingBox(); await p.mouse.move(bb.x + 20, bb.y + bb.height / 2); await p.mouse.down(); await p.mouse.move(bb.x + bb.width / 2, bb.y + bb.height / 2, { steps: 4 }); await vaut('#tps', '1:'); await p.mouse.up(); await verifie('wa-glisse');
    // arriver dans la famille : la vidéo d'abord, son vrai prénom, puis un chat jamais vide
    await a('clip:fin'); await verifie('wa-fin'); await a('arr:1'); if (!await p.locator('#entrer').isDisabled()) faute('entrer sans prénom'); await p.fill('#prenom', 'xx99'); await vaut('#aidep', 'sans chiffre'); await p.fill('#prenom', 'Khadija'); await a('role:4'); if (await p.inputValue('#prenom') !== 'Khadija') faute('le prénom est perdu'); await verifie('arriver-qui'); await a('arr:2'); await vaut('.fil', 'Khadija, grand-mère'); await vaut('.convt', 'Privé'); await a('arr:dit:0'); await verifie('arriver-chat');
    await ecran('Arriver'); await vaut('.prive', 'Juste ta famille'); await passe(500); if (!await p.evaluate(() => { const r = document.querySelector('#tel .prive').getBoundingClientRect(), z = document.querySelector('#tel .zone').getBoundingClientRect(); return r.height > 0 && r.bottom <= z.bottom + 1; })) faute('« Juste ta famille » est caché'); await a('retour'); await a('feuille:inviter'); await verifie('inviter'); await a('waenvoi'); await vaut('.dit', 'rien n’est envoyé');
    // la semaine : la plus aimée passe ; proposer
    await a('va:ens'); await verifie('semaine-choix'); await vaut('.prop.tet', 'rattraper'); await a('voter:0'); await a('voter:2'); await vaut('.prop.tet', 'ablutions'); await verifie('semaine-vote'); await a('feuille:proposer'); await verifie('semaine-proposer'); await t('#tel .props .rang'); if (await p.locator('#tel .prop').count() !== 4) faute('la proposition manque'); await a('retour');
    // la question du soir
    await a('soir:ouvre'); await verifie('soir'); await a('soir:voir'); await a('soir:qui:frere'); await vaut('.pied', 'ses cartes'); await verifie('soir-reponse'); await a('soir:fin'); await vaut('.soirb', 'Demain'); await a('soir:ouvre'); await a('soir:voir'); await verifie('soir-2');
    // ses phrases : créées une fois, dans le chat et pendant une vidéo ; elles se posent sur la barre
    await ecran('Tes phrases'); await a('feuille:phrases'); await p.fill('#phr', 'Qu’on l’applique ensemble <b>'); await verifie('phrase-creer'); await a('phrgarde'); await a('phrase:0'); await vaut('.fil', 'applique ensemble <b>'); await verifie('phrase-envoyee'); await a('retour'); await a('ensemble'); await a('phrase:0'); await verifie('phrase-video'); if (await p.locator('#tel .ep').count() !== 4) faute('4 marques attendues sur la barre');
    // les cœurs de la famille : un appui y mène
    await ecran('Les cœurs'); await a('rejoue:1'); await vaut('#tps', '5:3'); await vaut('.bm', 'Mère'); await verifie('barre-marque');
    // le mot : le plus dur d'abord, puis le suivant, puis plus rien
    await ecran('Le mot qui compte'); const m0 = await p.locator('#tel .motd span').innerText(); await a('film:joue'); await t('#tel .motd button'); if (await p.locator('#tel .motd span').innerText() === m0) faute('le même mot revient'); await verifie('mot-suivant'); await t('#tel .motd button'); await t('#tel .motd button'); if (await p.locator('#tel .motd button').count()) await t('#tel .motd button'); await vaut('.toutsu', 'Tu connais'); await verifie('mot-tous');
    // le savant se retire dans les réglages
    if (!await p.locator('#tel .portr').count()) faute('pas de savant'); await p.evaluate(() => MiniApp.monter(document.querySelector('#tel'), {}, { demo: 'son', opt: { savant: false } })); if (await p.locator('#tel .portr').count()) faute('le savant reste'); await verifie('son-paysage');
    // un livre : chapitre fini, le livre se remplit, le suivant s'ouvre
    await ecran('Un livre'); await vaut('.mhaut', 'Chapitre 1'); await a('feuille:sentiers'); await verifie('livre-choix'); if (await p.locator('#tel .sg button').count() !== 5) faute('un livre doit tenir en une ligne'); await p.evaluate(() => document.querySelector('#tel .voileb').click()); for (let i = 2; i < 4; i++) { await a('lecon:nawawi-1:' + i); await a('film:fin'); if (i < 3) await a('voirsentier'); } await vaut('.bravo', 'Chapitre 1 fini'); await verifie('livre-chapitre-fini'); await a('voirsentier'); await a('mon:nawawi-2'); await vaut('.mhaut', 'Chapitre 2'); await verifie('livre-chapitre-2');
    // 3 minutes : la leçon avance, une carte, journée réussie
    await ecran('Que 3 minutes'); await a('troismin'); await vaut('.tro', '3 minutes'); await verifie('trois-lecon'); await a('film:fin'); await verifie('trois-fini'); await a('cartes'); if (await p.locator('#tel .barres i').count() !== 1) faute('une seule carte attendue'); await a('voir'); await a('note:1'); await vaut('.bravo', 'Journée complète'); await a('onglet:jour'); await vaut('.hmil', 'Journée complète'); await a('onglet:sentier'); await vaut('.mhaut', '2 sur 7');
    // les sortes de cartes : un paysage chacune
    const fonds = new Set(); for (const k of [0, 2, 3, 4]) fonds.add(await p.evaluate(k => { MiniApp.monter(document.querySelector('#tel'), {}, { demo: 'sortes' }); return MiniApp.fondCarte(k); }, k)); if (fonds.size !== 4) faute('deux sortes de cartes ont le même fond');
    // extrait d'une compilation : juste l'extrait, puis les autres
    await p.evaluate(() => MiniApp.monter(document.querySelector('#tel'), {}, { vue: 'compils' })); await a('compil:priere-1'); await a('extrait:1'); await a('moment'); await vaut('.durees .on', 'L’extrait'); await verifie('extrait-envoyer'); await a('momenvoi:mere'); await t('#tel .feuille [data-a="cote:lui"]'); await a('voirclip'); await a('clip:fin'); await vaut('.finc', 'autres extraits'); await a('clip:suite'); await vaut('.temps', 'Extrait 3'); await verifie('extrait-suite');
    await c('pas:2');
    if (!VITE) for (let i = 0; i < 8; i++) {
      const l = k => 'AB'[i >> k & 1], cfg = { liste: l(0), opt: { gros: l(1) === 'B', savant: l(2) === 'A' } }; ou = 'mélange ' + JSON.stringify(cfg);
      (await p.evaluate(async cfg => {
        const T = document.querySelector('#tel'), L = [], z = () => T.querySelector('.app').className + T.querySelector('.vue').innerHTML.replace(/<div class="etat".*?<\/div>/, '') + (T.querySelector('.dit:not([hidden])')?.textContent || '');
        const M = v => MiniApp.monter(T, cfg, { ...v, opt: cfg.opt });
        const essaie = (depart, nom) => { M(depart); const liste = [...new Set([...T.querySelectorAll('[data-a]')].map(x => x.dataset.a))];
          for (const x of liste) { M(depart); const e = T.querySelector(`[data-a="${CSS.escape(x)}"]`); if (e.disabled) continue; const avant = z(); try { e.click(); } catch (r) { L.push(nom + ' > ' + x + ' : ' + r.message); continue; } if (z() === avant && !/^(piste|saut|grimper|onglet|recit|couleur)/.test(x)) L.push('sans effet : ' + nom + ' > ' + x); if (/undefined|NaN|null/.test(T.innerText)) L.push('texte faux : ' + nom + ' > ' + x); for (const g of T.getAnimations({ subtree: true })) if (g.effect.getTiming().iterations !== Infinity) g.finish(); // une carte qui glisse n'est pas un débordement
          if (T.querySelector('.zone').scrollWidth > T.querySelector('.zone').clientWidth + 1) L.push('trop large : ' + nom + ' > ' + x); } };
        for (const v of ['jour', 'sentier', 'coran', 'explorer', 'famille', 'compils', 'shorts', 'lecteurcoran', 'test', 'recues', 'ens', 'soir', 'arrivee']) essaie({ vue: v }, v);
        for (const d of MiniApp.demos) essaie({ demo: d }, 'démo ' + d);
        return [...new Set(L)];
      }, cfg)).forEach(faute);
    }
    await p.reload(); await passe(500); await vaut('#bas', 'Fini'); await verifie('rechargement');
    await ctx.close();
  }
  await b.close(); console.log(n + ' captures dans ' + out); if (err.length) { console.log('ÉCHEC\n' + [...new Set(err)].join('\n')); process.exit(1); } console.log('ok : aucune erreur, aucun débordement');
})()  .catch(e => { console.log([...new Set(err)].join('\n')); console.error(e.stack.slice(0, 900)); process.exit(1); });
