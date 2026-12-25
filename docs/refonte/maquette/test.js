/* Test automatique de la maquette Durus.
   Usage : node test.js [chemin/index.html]
   Pour chaque écran, en 2 états (premier jour, après 3 semaines) et 3 tailles : clique chaque bouton et chaque lien,
   puis chaque bouton des feuilles et des messages ouverts.
   Échoue sur : erreur JS, appel réseau, débordement horizontal, bouton mort, texte de moins de 13 px, cible de moins de 44 px. */
const path = require('path');
const { chromium } = require('playwright');
const FILE = 'file://' + path.resolve(process.argv[2] || path.join(__dirname, 'index.html'));
const ROUTES = ['arabe', 'arabe-niveau', 'arabe-estimer', 'zayd', 'zayd-1', 'zayd-fin', 'mots-arabe', 'mots-science', 'bienvenue', 'aujourdhui', 'explorer', 'mots', 'fil', 'reglages', 'livres', 'livre-tawhid', 'livre-yatima',
  'chemin', 'chemin-arabe', 'etape-1', 'etape-2', 'etape-5', 'etape-11', 'regles', 'progres', 'etapefaite-2', 'reglages-langue', 'reglages-apparence', 'reglages-temps', 'reglages-son', 'reglages-rappel', 'reglages-apropos', 'vrai', 'savant-qasim', 'savant-uthaymin', 'sujet-aqida', 'sujet-fiqh', 'compilations', 'coran', 'courts', 'courts-v11',
  'lecteur-v7', 'lecteur-v8', 'lecteur-v18', 'lecteur-t2', 'lecteur-v6-refus', 'lecteur-arabe1x1-c-arabe1', 'lecteur-priere1x6-c-priere1', 'savant-ibnbaz', 'cartes', 'cartes-v7', 'savant-sfawzan', 'savants', 'bio-ibnbaz', 'savant-ibnbaz-vie', 'savant-ibnbaz-fiabilite', 'savant-sfawzan-vie', 'savant-rabi', 'savant-rabi-vie', 'savant-rabi-fiabilite', 'questions', 'liens', 'widget', 'dehors', 'sujet-rappels', 'lecteur-jeune1x1', 'debut-mots', 'debut-rappel', 'fini', 'chemin-science', 'etape-7', 'coran-soudays', 'emporter', 'ia', 'ia-2', 'ia-3', 'lecteur-e2c'];
const SIZES = [[360, 740], [390, 844], [320, 640]];
/* variantes d'un écran : un script joué après l'arrivée */
const EXTRA = {
  'explorer': [null, "ACT.affiner();ACT.ftog({k:'v'});ACT.closeSheet()", "ACT.essaiQ();render()", "ACT.affiner()", "ACT.allMat()", "ACT.mat({m:'hadith'})",
    "(()=>{const q=document.querySelector('#q');q.value='zzzz';q.dispatchEvent(new Event('input',{bubbles:true}))})()"],
  'savant-rabi-fiabilite': [null, "ACT.pvt({v:'date'})", "ACT.pvf({v:'c'})", "ACT.pvTout()"],
  'savant-ibnbaz-vie': [null, "J().lg='ar';langue();render()"],
  'questions': [null, "ACT.essaiR();render()"],
  'lecteur-v7': [null, "document.querySelector('[data-act=word][data-k=\"1\"]').click()"],
  'fil': [null, "document.querySelector('[data-f=livres]').click()", "document.querySelector('[data-f=dl]').click()"],
  'aujourdhui': [null, "ACT.petit()", "FINIR();render()", "monFil().pas.slice(0,1).forEach(p=>marque(p));render()", "majSheet()", "S.evO=false;render()", "ACT.ramadan();document.querySelector('#toast').hidden=true", "ACT.hijri()"],
  'lecteur-v8': [null, "S.src={t:'v8',m:null};S.chain=3;finish()"],
  'reglages': [null, "document.querySelectorAll('.ess3').forEach(d=>d.open=true)", "ACT.autreNb()", "ACT.rap({v:'20'})", "J().lg='en';langue();render()", "J().lg='ar';langue();render()"],
  'fini': ["FINIR();render()"],
  'cartes': [null, "J().cas='longue';CS=null;render()", "J().cas='longue';CS=null;render();ACT.flip()", "J().cas='seul';render();ACT.flip()", "J().cas='sonseul';render()", "ACT.flip()", "ACT.flip();ACT.faux()", "ACT.carteRegl()", "S.son='net';render()", "S.faux[CS.q[0]&&CS.q[0].a]=1;render()", "for(let i=0;i<30&&CS.i<CS.q.length;i++){ACT.flip();ACT.grade({g:1})}"]
};
const SEL = '#phone a[href]:not([aria-current]):not([target]),#phone button:not([disabled])'; /* l'onglet de l'écran où l'on est déjà n'a rien à changer */
const SHEET = '#sheet button:not([disabled]),#sheet a[href]:not([target])';
/* finir un pas du fil comme le ferait une vraie journée */
const INIT = () => { window.__freeze = true; window.__now = window.__now || '2026-12-24T12:00:00'; /* les contrôles nomment des dates : même jour quel que soit le jour réel */ window.marque = p => { if (p.t === 'm') S.jr.push({ o: 0, t: 'w', id: p.n }); else { S.pos[p.id] = p.cible || 1; if (!p.cible) S.done[p.id] = 1; S.jr.push({ o: 0, t: 'v', id: p.id }); } }; window.FINIR = () => { S.first = false; S.asked = true; monFil().pas.forEach(p => { if (!pasFait(p)) marque(p); }); }; };
const fails = []; let clicks = 0;

(async () => {
  const b = await chromium.launch();
  const jobs = []; for (const [w, h] of SIZES) for (const mode of (w === 320 ? ['seed'] : ['first', 'seed'])) jobs.push([w, h, mode]);
  jobs.push([360, 740, 'seed', 1.3]); /* très grand texte */
  /* node test.js page.html clics:J:K/N : la taille J, un écran sur N, pour lancer en parallèle */
  const mc = /^clics:(\d+):(\d+)\/(\d+)$/.exec(process.argv[3] || ''); if (mc) { jobs.splice(0, 99, jobs[+mc[1]]); ROUTES.splice(0, 999, ...ROUTES.filter((_, i) => i % +mc[3] === +mc[2])); }
  /* clics:K/N : toutes les tailles, un écran sur N ; une demande inconnue ne passe jamais pour un essai réussi */
  const mk = /^clics:(\d+)\/(\d+)$/.exec(process.argv[3] || ''); if (mk) ROUTES.splice(0, 999, ...ROUTES.filter((_, i) => i % +mk[2] === +mk[1]));
  else if (!mc && process.argv[3] && !process.argv[3].split(',').every(c => ['cas', 'cas2', 'pos', 'cas3', 'casB', 'casL', 'casD', 'casT', 'casU'].includes(c))) { console.log('cas inconnu : ' + process.argv[3]); process.exit(2); }
  if (mc || mk) ; else if (process.argv[3]) jobs.length = 0; /* node test.js page.html cas,cas2 : seulement les cas */
  await Promise.all(jobs.map(async ([w, h, mode, K]) => {
    const ctx = await b.newContext({ viewport: { width: w, height: h }, reducedMotion: 'reduce' });
    const p = await ctx.newPage(); const tag = `[${w}x${h} ${mode === 'seed' ? 'après 3 semaines' : 'premier jour'}${K ? ' texte x' + K : ''}]`;
    p.on('pageerror', e => fails.push(`${tag} erreur JS : ${e.message}`));
    p.on('console', m => { if (m.type() === 'error') fails.push(`${tag} console : ${m.text()}`); });
    p.on('request', r => { const u = r.url(); if (!u.startsWith('file:') && !u.startsWith('data:')) fails.push(`${tag} appel réseau : ${u}`); });
    await p.addInitScript(INIT);
    await p.goto(FILE);
    const go = async (r, extra) => {
      await p.evaluate(([m, r, K]) => { window.__reset(m === 'seed' ? 'seed' : ''); if (K) { S.k = K; applyLook(); } history.replaceState(null, '', '#x'); location.hash = '#' + r; }, [mode, r, K]);
      await p.waitForTimeout(25);
      if (extra) { await p.evaluate(extra); await p.waitForTimeout(30); }
    };
    const snap = () => p.evaluate(() => location.hash + '|' + window.__state() + '|' + document.querySelector('#sheet').hidden + document.querySelector('#toast').hidden + document.querySelector('#toast').textContent + '|' + document.querySelector('#view').innerHTML.length + '|' + document.querySelector('#sheet').innerHTML);
    const check = async where => {
      const r = await p.evaluate(() => {
        const out = [], ph = document.querySelector('#phone'), pw = ph.getBoundingClientRect();
        if (document.documentElement.scrollWidth > innerWidth + 1) out.push('la page déborde en largeur');
        for (const c of [document.querySelector('#view'), document.querySelector('#sheet')]) if (c && !c.hidden && c.scrollWidth > c.clientWidth + 1) out.push('débordement horizontal dans ' + c.id);
        const tw = document.createTreeWalker(ph, NodeFilter.SHOW_TEXT); let n;
        while ((n = tw.nextNode())) {
          if (!n.nodeValue.trim()) continue; const e = n.parentElement;
          if (!e || e.closest('[hidden],svg,script,style')) continue; const cs = getComputedStyle(e);
          if (cs.display === 'none' || cs.visibility === 'hidden') continue; const r = e.getBoundingClientRect(); if (!r.width || !r.height) continue;
          if (parseFloat(cs.fontSize) < 13) out.push('texte de ' + cs.fontSize + ' : « ' + n.nodeValue.trim().slice(0, 30) + ' »');
          const scroller = e.closest('.chips:not(.wrap),.hs');
          if (!scroller && !e.closest('.clip1') && (r.right > pw.right + 1 || r.left < pw.left - 1)) out.push('texte hors écran : « ' + n.nodeValue.trim().slice(0, 30) + ' »');
        }
        for (const e of ph.querySelectorAll('a[href],button')) {
          if (e.closest('[hidden]')) continue; const r = e.getBoundingClientRect(); if (!r.width) continue;
          if (r.height < 43.5) out.push('cible de ' + Math.round(r.height) + ' px : ' + (e.getAttribute('aria-label') || e.textContent.trim().slice(0, 24)));
        }
        /* le message et le mini-lecteur ne recouvrent rien d'utile */
        const vis = e => e && !e.hidden && e.getBoundingClientRect(), S = document.querySelector('#sheet'), top = S.hidden ? document.querySelector('#view') : S;
        for (const id of ['#toast', '#mini']) { const m = document.querySelector(id), r = vis(m); if (!r) continue; if (id === '#mini' && !S.hidden) continue;
          for (const z of [top, S.hidden && document.querySelector('#tabs'), id === '#toast' && S.hidden && document.querySelector('#mini')]) { const q = vis(z); if (id === '#toast' && z.id === 'view' && document.querySelector('#phone').classList.contains('surcarte')) { for (const k of document.querySelectorAll('.k3b button,.mot3,.zc')) { const y = vis(k); if (y && y.height && r.top < y.bottom - 1 && r.bottom > y.top + 1) out.push('message sur la carte : ' + (k.textContent.trim().slice(0, 20) || k.dataset.z)); } continue; } if (q && q.height && r.top < q.bottom - 1 && r.bottom > q.top + 1) out.push(id + ' recouvre ' + z.id); }
          if (r.bottom > pw.bottom + 1 || r.top < pw.top - 1) out.push(id + ' sort de l’écran'); }
        if (/[^#A-Za-z0-9-]/.test(location.hash)) out.push('adresse non simple : ' + location.hash);
        for (const l of ph.querySelectorAll('a[href]:not([target])')) if (/[^#A-Za-z0-9-]/.test(l.getAttribute('href'))) out.push('lien non simple : ' + l.getAttribute('href'));
        return [...new Set(out)];
      });
      for (const x of r) fails.push(`${tag} ${where} : ${x}`);
    };
    const count = sel => p.evaluate(sel => {
      window.__els = [...document.querySelectorAll(sel)].filter(e => { if (e.closest('[hidden]') || !e.checkVisibility()) return false; /* déjà choisi, ou lien vers l'écran où l'on est : rien à changer */ if (e.matches('.seg button.on,.tm3 button.on,.ti2 button.on,.ra3 .chip.on,[data-act=filF].on,.mbar .chip.on')||(e.dataset.act==='closeSheet'&&document.querySelector('#sheet').hidden) || e.getAttribute('href') === location.hash) return false; const r = e.getBoundingClientRect(); return r.width > 0 && r.height > 0 && getComputedStyle(e).visibility !== 'hidden'; });
      return window.__els.length;
    }, sel);
    const clickNth = async (sel, i) => {
      const n = await count(sel); if (i >= n) return null;
      const before = await snap();
      const res = await p.evaluate(i => {
        const e = window.__els[i]; e.scrollIntoView({ block: 'center', inline: 'center' });
        const r = e.getBoundingClientRect(), t = document.elementFromPoint(r.left + r.width / 2, r.top + r.height / 2);
        const lab = e.getAttribute('aria-label') || e.textContent.trim().slice(0, 28) || e.dataset.act || e.getAttribute('href');
        const covered = !(t && e.contains(t)); e.click(); return { lab, covered };
      }, i);
      clicks++; await p.waitForTimeout(70); const after = await snap();
      if (res.covered) fails.push(`${tag} bouton recouvert : « ${res.lab} »`);
      return { lab: res.lab, dead: before === after };
    };
    for (const r of ROUTES) for (const extra of (EXTRA[r] || [null])) {
      const where = r + (extra ? ' (variante)' : '');
      await go(r, extra); await check(where);
      const inSheet = await p.evaluate(() => !document.querySelector('#sheet').hidden);
      const sel = inSheet ? SHEET : SEL;
      const n = await count(sel); if (!n) fails.push(`${tag} ${where} : aucun bouton`);
      for (let i = 0; i < n; i++) {
        await go(r, extra); const res = await clickNth(sel, i); if (!res) continue;
        if (res.dead) fails.push(`${tag} ${where} : bouton mort « ${res.lab} »`);
        await check(where + ' → ' + res.lab);
        const open = await p.evaluate(() => !document.querySelector('#sheet').hidden);
        if (open && !inSheet) {
          const m = await count(SHEET);
          for (let j = 0; j < m; j++) {
            await go(r, extra); await clickNth(sel, i); const r2 = await clickNth(SHEET, j);
            if (r2 && r2.dead) fails.push(`${tag} ${where} → ${res.lab} : bouton mort « ${r2.lab} »`);
            await check(where + ' → ' + res.lab + ' → ' + (r2 && r2.lab));
          }
        } else {
          const tb = await p.$('#toast:not([hidden]) button');
          if (tb) { const before = await snap(); await tb.click().catch(() => {}); clicks++; await p.waitForTimeout(70); if (before === await snap()) fails.push(`${tag} ${where} → ${res.lab} : bouton du message mort`); await check(where + ' → ' + res.lab + ' → message'); }
        }
      }
    }
    /* la lecture avance, va au bout, propose une suite, sans doublon */
    await go('lecteur-v5'); await p.evaluate(() => { window.__freeze = false; });
    const t0 = await p.evaluate(() => document.querySelector('#pb').style.width); await p.waitForTimeout(900);
    if (t0 === await p.evaluate(() => document.querySelector('#pb').style.width)) fails.push(`${tag} la lecture n’avance pas`);
    await p.evaluate(() => document.querySelector('[data-act=seek]').click()); await p.evaluate(() => document.querySelector('[data-act=seek]').click()); await p.evaluate(() => document.querySelector('[data-act=seek]').click());
    await p.waitForFunction(() => P.ended, null, { timeout: 20000 }).catch(() => fails.push(`${tag} la leçon ne se termine pas`));
    if (!/Après cette leçon/.test(await p.evaluate(() => document.querySelector('.inf').innerText)) || !(await p.$('.inf .r4'))) fails.push(`${tag} fin de leçon : pas d’idées`);
    const dup = await p.evaluate(() => { const h = [...document.querySelectorAll('.inf div.row > a.row')].map(a => a.getAttribute('href')); return h.length - new Set(h).size; });
    if (dup) fails.push(`${tag} doublon dans les suggestions de fin`);
    await p.evaluate(() => { window.__freeze = true; }); await check('fin de leçon');
    await ctx.close();
  }));
  const seul = process.argv[3]; await Promise.all([[cas, 'cas'], [cas2, 'cas2'], [pos, 'pos'], [cas3, 'cas3'], [casB, 'casB'], [casL, 'casL'], [casD, 'casD'], [casT, 'casT'], [casU, 'casU']].map(([f, n]) => !seul || seul.split(',').includes(n) ? f(b).catch(e => fails.push('[' + n + '] arrêté : ' + e.stack.split('\n').slice(0, 6).join(' '))) : 0));
  await b.close();
  if ((mc || mk) && !clicks) fails.push('aucun clic joué');
  const u = [...new Set(fails)];
  console.log(clicks + ' clics. ' + (u.length ? u.length + ' défaut(s) :\n' + u.join('\n') : 'Aucun défaut.'));
  process.exit(u.length ? 1 : 0);
})();

/* ---------- cas trouvés par un testeur : chacun garde son contrôle ---------- */
/* maquette 4 : « + Demain » garde d'un appui ; un second ouvre la feuille des jours */
const jourS = p => p.evaluate(() => { const b = () => document.querySelector('.act4 [data-act=dem4]'); if (!b().classList.contains('on')) b().click(); b().click(); });
function aides(b) {
  const page = async (w, h) => { const c = await b.newContext({ viewport: { width: w, height: h }, reducedMotion: 'reduce' }); const p = await c.newPage(); p.on('pageerror', e => fails.push('[cas] erreur JS : ' + e.message));
    await p.addInitScript(INIT); await p.goto(FILE); await p.waitForTimeout(80); return p; };
  const ok = (v, m) => { if (!v) fails.push('[cas] ' + m); };
  const at = (p, h) => p.evaluate(h => { location.hash = h; }, h).then(() => p.waitForTimeout(90));
  const cl = (p, s) => p.evaluate(s => { const e = document.querySelector(s); if (!e) throw Error('absent : ' + s); e.click(); }, s).then(() => p.waitForTimeout(90));
  const txt = (p, s) => p.evaluate(s => [...document.querySelectorAll(s)].filter(e => !e.closest('[hidden]')).map(e => e.innerText).join('|'), s);
  const hash = p => p.evaluate(() => location.hash);
  const seed = async (p, h) => { await p.evaluate(() => { window.__reset('seed'); }); await at(p, '#x'); await at(p, h); };
  const neuf = async (w, h, hs) => { const q = await page(w || 360, h || 740); await q.evaluate(() => { window.__reset(''); S.first = false; S.asked = true; }); await at(q, '#x'); await at(q, hs || '#aujourdhui'); return q; };
  const vue = (q, s) => q.evaluate(s => { const b = document.querySelector(s), v = document.querySelector('#view').getBoundingClientRect(), r = b && b.getBoundingClientRect(); return !!r && r.bottom <= v.bottom + 1 && r.top >= v.top - 1; }, s);
  return { page, ok, at, cl, txt, hash, seed, neuf, vue };
}
async function cas(b) {
  const { page, ok, at, cl, txt, hash, seed, neuf, vue } = aides(b); let s;
  let p = await page(360, 740);
  /* première vidéo réduite */
  await cl(p, '.btn.play'); ok(await hash(p) === '#lecteur-v5', 'la première leçon ne s’ouvre pas');
  await cl(p, '[data-act=back]'); await p.waitForTimeout(150);
  ok(await hash(p) === '#aujourdhui' && await p.evaluate(() => !document.querySelector('#tabs').hidden && !document.querySelector('#mini').hidden), 'réduire la première vidéo : ' + await hash(p));
  await at(p, '#bienvenue'); ok(await hash(p) === '#aujourdhui', 'l’écran de bienvenue revient après la première leçon');
  /* matière */
  await cl(p, '[data-act=repondre4]'); ok(/Quelle langue/.test(await txt(p, '#view')), 'premier jour : la langue d’abord'); await cl(p, '[data-act=langue][data-v=fr]'); ok(/Tu veux apprendre/.test(await txt(p, '#view')), 'premier jour : science ou arabe'); await cl(p, '[data-act=veut4][data-v=deux]'); ok(/Où en es-tu/.test(await txt(p, '#view')), 'premier jour : où en es-tu'); await cl(p, '[data-act=ou4][data-v=debut]'); ok(/Combien de temps/.test(await txt(p, '#view')), 'premier jour : le temps'); await cl(p, '[data-act=tempsQ][data-v="30"]');
  s = await txt(p, '#view'); ok(/Le fil d’aujourd’hui/.test(s) && await p.evaluate(() => S.asked && J().T === 30 && D4.lecons(2).some(v => v.id === monFil().pas[0].id) && monFil().pas.length === 2 && monFil().prem), 'premier jour : 4 questions puis 2 pas : ' + s);
  /* mots : sens de la forme et de la base, pas d'anglais */
  const mots = await p.evaluate(() => { const o = []; for (const l of SUB) for (const w of l.w) if (w.length !== 4 || w.some(x => !x) || /\b(the|we|he|and|today|book|new)\b/i.test(w[1] + w[3])) o.push(w[0]); return o; }); ok(!mots.length, 'mots incomplets : ' + mots);
  await at(p, '#lecteur-v7'); await p.evaluate(() => { J().non[SUB[0].w[1][0]] = 1; ACT.word({ i: 0, k: 1 }); }); s = await txt(p, '#sheet'); /* maquette 4 : sans « non », ce mot est déjà parmi les 5 premiers (ordre de la phrase) */
  ok(/nous lisons/.test(s) && /vient de/.test(s) && /il a lu/.test(s) && !/we read|forme simple/.test(s), 'feuille du mot : ' + s);
  await cl(p, '[data-act=keepWord]'); await at(p, '#cartes'); ok(/نَقْرَأُ/.test(await txt(p, '.phr3 .nw3')), 'la carte ne montre pas la forme gardée'); await cl(p, '.btn[data-act=flip]'); ok(/nous lisons[\s\S]*il a lu/.test(await txt(p, '.zc')), 'carte : sens faux');
  /* cartes finies */
  /* T-038 : rien encore regardé, la séance ne prend que le mot gardé */
  ok(await p.evaluate(() => CS.n === 1 && CS.q[0].a === 'نَقْرَأُ'), 'première séance : le mot gardé, et lui seul');
  await p.evaluate(() => { while (CS.i < CS.q.length) { ACT.flip(); ACT.grade({ g: 1 }); } }); await cl(p, '[data-act=finCards]'); await at(p, '#cartes'); await cl(p, '[data-act=courants]'); await p.evaluate(() => { while (CS.i < CS.q.length) { ACT.flip(); ACT.grade({ g: 1 }); } }); await cl(p, '[data-act=finCards]'); await at(p, '#aujourdhui'); s = await txt(p, '#view'); ok(/1 sur 2/.test(s) && /1 pas à finir/.test(s), 'après les cartes, le fil n’avance pas : ' + s); await at(p, '#aujourdhui'); ok(await p.$('.week .td.mi') !== null, 'le point du jour ne se remplit pas à moitié après les cartes');
  /* chaînes traduites : toutes les vidéos ouvertes ont des sous-titres */
  await at(p, '#lecteur-v18'); ok(/Le texte arrive dès qu’il est prêt\./.test(await txt(p, '.subs')), 'leçon sans texte : rien ne le dit'); await at(p, '#explorer'); await p.evaluate(() => ACT.trFilter()); const tr = await p.evaluate(() => results().map(v => v.st)); ok(tr.length && tr.every(x => x > 0), 'chaînes traduites sans sous-titres');
  /* hors ligne */
  await seed(p, '#lecteur-v7'); await p.evaluate(() => { ACT.offline(); }); await p.waitForTimeout(60);
  ok(/Pas de réseau/.test(await txt(p, '.pl')), 'hors ligne : la vidéo joue encore'); await cl(p, '#dlb'); ok(/attente/.test(await txt(p, '#toast')) && /En attente/.test(await txt(p, '#dlb')), 'hors ligne : téléchargement pas en attente'); await p.waitForTimeout(150); ok(await p.evaluate(() => S.dl.v7 === 'wait'), 'hors ligne : téléchargement réussi');
  await cl(p, '[data-act=netBack]'); ok(await p.evaluate(() => P.playing && !document.querySelector('.pl .msg')), 'réseau revenu : la leçon ne reprend pas'); await p.waitForTimeout(200); ok(await p.evaluate(() => S.dl.v7 === 100), 'réseau revenu : téléchargement pas parti');
  await seed(p, '#lecteur-v10'); await p.evaluate(() => { ACT.offline(); }); await at(p, '#reglages-son'); await cl(p, '[data-act=offline]'); ok(await p.evaluate(() => P.playing && S.mini === 'v10' && !document.querySelector('#mini').hidden), 'réseau revenu depuis Réglages : la leçon ne reprend pas');
  /* message et feuille */
  await seed(p, '#livre-tawhid'); await cl(p, '[data-act=find]'); await p.evaluate(() => toast('Essai de message')); ok(await p.evaluate(() => document.querySelector('#toast').getBoundingClientRect().bottom <= document.querySelector('#sheet').getBoundingClientRect().top), 'le message recouvre la feuille des vendeurs');
  /* savant */
  await at(p, '#savant-uthaymin'); s = await txt(p, '#view'); ok(/Preuves en cours de vérification\./.test(s) && !/Vérifié|Toutes les sources/.test(s) && !(await p.$('.pts')), 'savant : la maquette semble prouver');
  /* livre entamé, livre suivi */
  await p.evaluate(() => { window.__reset(''); }); await at(p, '#livre-tawhid'); await p.evaluate(() => { S.first = false; S.pos.t1 = .3; render(); }); ok(/Reprendre · leçon 1/.test(await txt(p, '.btn.play')), 'livre entamé : ' + await txt(p, '.btn.play'));
  await cl(p, '[data-act=follow]'); await at(p, '#lecteur-t1'); ok(!/Gardé/.test(await txt(p, '.acts')) && await p.evaluate(() => !!S.plan.t1), 'suivre un livre met « Gardé »');
  /* prévu pour demain */
  await at(p, '#lecteur-v6-refus'); await cl(p, '[data-act=tomorrow]'); await p.waitForTimeout(100); ok(/Prévu pour demain/.test(await txt(p, '#toast')), '« Prévu pour demain » ne s’affiche pas');
  /* singulier */
  await p.evaluate(() => { window.__reset(''); S.first = false; S.done = { v11: 1 }; S.jr = [{ o: 0, t: 'v', id: 'v11' }]; }); await at(p, '#mots'); await at(p, '#progres'); s = (await txt(p, '.stat')).replace(/\s+/g, ' '); ok(/1 jour /.test(s) && /0 mot /.test(s) && /0 carte de science/.test(s), 'singulier : ' + s);
  /* courts : Retour sort */
  await at(p, '#explorer'); await cl(p, '.ray a[href="#courts"]'); for (let i = 0; i < 3; i++) await cl(p, '#snx'); await cl(p, '[data-act=back]'); await p.waitForTimeout(150); ok(await hash(p) === '#explorer', 'Courts : Retour mène à ' + await hash(p));
  /* anciennes adresses */
  await at(p, '#lecteur/v7'); ok(await hash(p) === '#lecteur-v7' && await p.$('#pl'), 'ancienne adresse : ' + await hash(p)); await at(p, '#lecteur-v25'); ok(await hash(p) === '#aujourdhui', 'vidéo retirée : ' + await hash(p));
  ok(await p.evaluate(() => !V('v25') && !IMG.v25 && !SAV.albani), 'v25 est encore là');
  /* compilations réelles */
  await at(p, '#compilations'); s = await txt(p, '#view'); ok(await p.evaluate(() => CMP.length === 7 && document.querySelectorAll('#view div.row').length === 7) && /Qu’est-ce qui annule le jeûne/.test(s) && /6 extraits/.test(s), 'compilations');
  await at(p, '#lecteur-jeune1x3-c-jeune1'); await p.evaluate(() => { finish(); }); ok(/Compilation terminée/.test(await txt(p, '.pl')) && await p.evaluate(() => S.done.jeune1 && !S.done.jeune1x3), 'fin de compilation');
  /* mini-lecteur : le bouton principal reste entièrement visible sans défiler */
  await seed(p, '#lecteur-v10'); await cl(p, '[data-act=pip]'); await at(p, '#aujourdhui'); ok(await p.evaluate(() => { const b = document.querySelector('.btn.play'), m = document.querySelector('#mini'); return !m.hidden && b.getBoundingClientRect().bottom <= m.getBoundingClientRect().top + 1; }), 'le mini-lecteur cache le bouton principal');
  await p.context().close();
  /* T-012 */
  /* 1. hors ligne sans aucun téléchargement */
  p = await neuf(); await p.evaluate(() => { ACT.offline(); }); await p.waitForTimeout(60); s = await txt(p, '#view'); ok(/Les mots(\s·\spas\s\d+\s:)?\s(·\s)?1\smin/.test(await txt(p, '.ba3 .btn')) && await p.$('.f3 li.nr') !== null, '1 hors ligne, fil déjà fait : les mots d’abord');
  await p.evaluate(() => { J().fil = null; render(); }); await p.waitForTimeout(60); s = await txt(p, '#view'); ok(/Le fil a besoin d’Internet une fois\./.test(s), '1 hors ligne sans rien : ' + s);
  await cl(p, '#view .empty [data-act=offline]'); ok(await p.evaluate(() => !S.off && !!document.querySelector('.btn.play')), '1 « Revenir en ligne » ne ramène pas la leçon');
  await p.evaluate(() => { S.dl = { v5: 100 }; ACT.offline(); }); await p.waitForTimeout(60); s = await txt(p, '#view'); ok(/Commencer · 3 min|Les mots/.test(s) && /Ce qui est dans le téléphone marche/.test(s), '1 tout vu avec téléchargement : ' + s);
  await p.context().close();
  /* 2, 6, 7. suivre un livre */
  p = await neuf(360, 740, '#livre-tawhid'); ok(/La leçon 1 sera prévue aujourd’hui\./.test(await txt(p, '[data-act=follow]')), '7 promesse avant de suivre : ' + await txt(p, '[data-act=follow]'));
  await cl(p, '[data-act=follow]'); ok(/Leçon 1 prévue aujourd’hui\./.test(await txt(p, '[data-act=follow]')) && /Leçon 1 prévue aujourd’hui\./.test(await txt(p, '#toast')), '7 promesse après : ' + await txt(p, '#toast'));
  ok(await p.evaluate(() => S.plan.t1.d === 0 && !dayDone(0) && !S.jr.length), '6 suivre sans regarder coche le jour');
  await at(p, '#aujourdhui'); ok(await p.$('.week .dn') === null && /Leçon 1 ·/.test(await txt(p, '#view')), '7 la leçon 1 n’est pas proposée aujourd’hui');
  await at(p, '#progres'); await p.evaluate(() => document.querySelectorAll('details').forEach(d => { d.open = true; })); ok(!/Livre commencé/.test(await txt(p, '#view')), '6 « Livre commencé » sans rien regarder');
  await at(p, '#lecteur-t1'); await p.evaluate(() => { finish(); }); await at(p, '#fil'); s = await txt(p, '#view');
  ok(/Demain[\s\S]*Leçon 2/.test(s) && !/Rien de prévu\.\n/.test(s), '2 la leçon suivante manque dans Mon fil : ' + s);
  await at(p, '#progres'); await p.evaluate(() => document.querySelectorAll('details').forEach(d => { d.open = true; })); ok(/Livre commencé/.test(await txt(p, '#view')), '6 « Livre commencé » manque après la leçon');
  await at(p, '#aujourdhui'); ok(!/Leçon 2 ·/.test(await txt(p, '#view')), '7 leçon 2 promise demain mais proposée aujourd’hui');
  await at(p, '#livre-tawhid'); ok(/Leçon 2 prévue demain\./.test(await txt(p, '[data-act=follow]')), '7 page du livre : ' + await txt(p, '[data-act=follow]'));
  await p.context().close();
  p = await neuf(360, 740, '#livre-tawhid'); await p.evaluate(() => { S.jr = [{ o: 0, t: 'v', id: 'v5' }]; S.done = { v5: 1 }; render(); }); await cl(p, '[data-act=follow]');
  ok(/Leçon 1 prévue demain\./.test(await txt(p, '#toast')) && /Leçon 1 prévue demain\./.test(await txt(p, '[data-act=follow]')), '7 déjà fait aujourd’hui : ' + await txt(p, '#toast'));
  await at(p, '#aujourdhui'); ok(!/Leçon 1 ·/.test(await txt(p, '#view')), '7 leçon de demain proposée aujourd’hui'); await p.context().close();
  /* 3. retirer un dimanche, annuler */
  p = await neuf(360, 740, '#fil'); const dim = await p.evaluate(() => { const d = [1, 2, 3, 4, 5, 6, 0].find(o => dayAt(o).getDay() === 0); setPlan('v7', d); render(); return d; });
  await cl(p, '[data-act=day][data-id=v7]'); await cl(p, '[data-act=unplan]'); await cl(p, '#toast [data-act=keepBack]'); ok(await p.evaluate(d => S.plan.v7 && S.plan.v7.d === d, dim), '3 Annuler ne rend pas dimanche : ' + await p.evaluate(() => JSON.stringify(S.plan.v7)));
  /* 4. filtre Téléchargés puis prévoir */
  await cl(p, '[data-f=dl]'); await at(p, '#lecteur-v5'); await jourS(p); await cl(p, '[data-act=setDay][data-d="2"]'); await at(p, '#fil'); ok(await p.evaluate(() => S.filF === 'tout') && await p.$('#view [data-act=day][data-id=v5]') !== null, '4 la leçon prévue reste cachée par le filtre');
  /* 5. Retour du navigateur avec une feuille */
  await at(p, '#explorer'); await at(p, '#lecteur-v7'); await jourS(p); await p.goBack(); await p.waitForTimeout(150);
  ok(await hash(p) === '#lecteur-v7' && await p.evaluate(() => document.querySelector('#sheet').hidden && document.querySelector('#veil').hidden), '5 Retour avec une feuille : ' + await hash(p));
  await jourS(p); await cl(p, '#veil'); await p.waitForTimeout(100); await cl(p, '.ti4 [data-act=share]'); await cl(p, '[data-act=copy]'); await p.waitForTimeout(100); await p.goBack(); await p.waitForTimeout(150);
  ok(await hash(p) === '#explorer', '5 après une feuille fermée, Retour doit changer de page : ' + await hash(p)); await p.context().close();
  /* 8. vraie durée écoutée */
  p = await neuf(360, 740, '#lecteur-t1'); await p.evaluate(() => { finish(); }); await at(p, '#progres'); s = (await txt(p, '.stat')).replace(/\s+/g, ' ');
  ok(/1 jour /.test(s) && /carte de science/.test(s), '8 totaux du progrès : ' + s); ok(await p.evaluate(() => dur(3599) === '1 h 00' && dur(7199) === '2 h 00' && dur(45) === '45 s'), '8 arrondis des durées'); await p.context().close();
  /* 9. très grand texte : aucun titre de Mon fil coupé à une ligne */
  for (const w of [320, 360, 390]) { p = await neuf(w, 740); await p.evaluate(() => { window.__reset('seed'); S.k = 1.3; applyLook(); }); await at(p, '#x'); await at(p, '#fil');
    for (const t of ['venir', 'dl', 'fait']) { if (t === 'fait') { await at(p, '#progres'); await p.evaluate(() => document.querySelectorAll('details').forEach(d => { d.open = true; })); } else if (t === 'dl') await cl(p, '[data-f=dl]');
      const c = await p.evaluate(() => [...document.querySelectorAll('#view .row .clip2,#view .ev .clip3')].map(e => [e.getBoundingClientRect().width, e.innerText.slice(0, 20)]).filter(x => x[0] < 120)); ok(!c.length, `9 titres trop étroits (${w}, ${t}) : ` + c); }
    await p.context().close(); }
  /* 10. le message ne cache pas le bouton principal */
  for (const [w, h] of [[360, 740], [390, 844], [320, 640]]) for (const mini of [false, true]) { p = await neuf(w, h); await p.evaluate(m => { window.__reset('seed'); if (m) S.mini = 'v10'; }, mini); await at(p, '#x'); await at(p, '#aujourdhui');
    const avant = await vue(p, '.btn.play'); await p.evaluate(() => toast('Gardé pour plus tard.', 'Choisir un jour', 'day', { id: 'v5' })); await p.waitForTimeout(60);
    if (avant) ok(await vue(p, '.btn.play'), `10 le message cache « Reprendre » (${w}x${h}${mini ? ' mini' : ''})`); if (w === 360) ok(avant, '10 bouton principal hors écran avant le message');
    await at(p, '#explorer'); await at(p, '#aujourdhui'); if (avant) ok(await vue(p, '.btn.play'), '10 message gardé après changement d’écran'); await p.context().close(); }
  /* 11. courts hors ligne */
  p = await neuf(360, 740, '#courts'); await p.evaluate(() => { ACT.offline(); }); await p.waitForTimeout(60);
  ok(await p.evaluate(() => !P.playing && !document.querySelector('.sht [data-act=toggle]')) && /Pas de réseau/.test(await txt(p, '.sht')), '11 un court non téléchargé joue hors ligne');
  await cl(p, '#snx'); ok(await p.evaluate(() => !P.playing), '11 le court suivant joue hors ligne'); await p.evaluate(() => { ACT.toggle(); }); ok(await p.evaluate(() => !P.playing), '11 lecture forcée hors ligne');
  await p.evaluate(() => { ACT.offline(); }); await p.waitForTimeout(60); ok(await p.evaluate(() => P.playing && !document.querySelector('.sht .hl')), '11 réseau revenu : le court ne repart pas');
  await p.evaluate(() => { S.dl[P.id] = 100; ACT.offline(); }); await p.waitForTimeout(60); ok(await p.evaluate(() => P.playing), '11 un court téléchargé doit jouer'); await p.context().close();
  /* 12. le cadre ne recouvre pas l'en-tête */
  for (const [w, h] of [[700, 600], [768, 1024], [768, 700], [1024, 768], [1099, 800], [1100, 800], [1280, 800]]) { p = await page(w, h); const r = await p.evaluate(() => { const a = document.querySelector('#desk').getBoundingClientRect(), b = document.querySelector('#phone').getBoundingClientRect(); return { x: a.left < b.right + 11 && a.right > b.left - 11 && a.top < b.bottom + 11 && a.bottom > b.top - 11, bas: b.bottom <= innerHeight }; }); ok(!r.x && r.bas, `12 cadre sur l’en-tête à ${w}x${h}`); await p.context().close(); }
  /* téléphone couché */
  for (const [w, h] of [[740, 360], [844, 390], [568, 320]]) { p = await page(w, h); await at(p, '#lecteur-v7'); const r = await p.evaluate(() => { const a = document.querySelector('.pl').getBoundingClientRect(), b = document.querySelector('.pl .bar').getBoundingClientRect(); return [a.top, a.bottom, b.bottom, innerHeight, document.querySelector('#view').scrollWidth - document.querySelector('#view').clientWidth]; }); ok(r[0] >= 0 && r[1] <= r[3] + 1 && r[2] <= r[3] + 1 && r[4] <= 1, `couché ${w}x${h} : la vidéo dépasse ` + r); await p.context().close(); }

  /* ========== T-021 : l'expérience 2 ========== */
  const err = async (p, f, a) => p.evaluate(f, a);
  /* 1. les 11 matières dans CHAQUE état d'Explorer, avec « Toutes les matières » */
  const onze = p => p.evaluate(() => { const c = [...document.querySelectorAll('#view .mbar [data-act=mat]')].map(e => e.dataset.m).filter(Boolean), t = document.querySelector('#view .mbar [data-act=allMat]'); return [new Set(c).size, !!t && t.getBoundingClientRect().height > 40, MATS.length]; });
  const etats = { repos: '0', matière: "ACT.mat({m:'sira'})", filtre: "S.filt={v:true};render()", 'filtre sans résultat': "S.mat='sira';S.filt={v:true,du:4};render()", recherche: "S.q='tawhid';render()", 'recherche vide': "S.q='zzzz';render()", 'chaîne traduite': "ACT.trFilter();render()", 'hors ligne': "ACT.offline()", 'hors ligne sans rien': "S.dl={};ACT.offline()", 'matière hors ligne': "S.mat='famille';ACT.offline()", 'tout écarté': "for(const v of [...VID,...SEG])S.nope[v.id]=1;S.tir=null;render()", 'nouveau tirage': "ACT.newTir();ACT.newTir();ACT.newTir()", 'texte 130 %': "S.k=1.3;applyLook();render()", 'texte 200 %': "S.k=2;applyLook();render()" };
  for (const [w, h] of [[360, 740], [320, 640]]) for (const m of ['', 'seed']) { p = await page(w, h);
    for (const [n, js] of Object.entries(etats)) { await p.evaluate(m => { window.__reset(m); S.first = false; applyLook(); }, m); await at(p, '#x'); await at(p, '#explorer'); await p.evaluate(js + ';0'); await p.waitForTimeout(30); const o = await onze(p); ok(o[0] === 11 && o[1] && o[2] === 11, `matières absentes d’Explorer (${n}, ${w}, ${m || 'premier jour'}) : ` + o);
      await p.evaluate(() => ACT.allMat()); ok(await p.evaluate(() => document.querySelectorAll('#sheet [data-act=mat]').length === 11 && document.querySelectorAll('#sheet .ray a').length === 7), 'feuille des matières incomplète : ' + n); }
    for (const r of ['sujet-aqida', 'sujet-rappels', 'livres', 'savants', 'compilations']) { await seed(p, '#' + r); const o = await onze(p); ok(o[0] === 11 && o[1], 'matières absentes de ' + r); }
    await p.context().close(); }
  p = await page(360, 740); await seed(p, '#explorer');
  await p.evaluate(() => { const q = document.querySelector('#q'); q.value = 'zzzz'; q.dispatchEvent(new Event('input', { bubbles: true })); }); ok((await onze(p))[0] === 11, 'taper une lettre efface les matières');
  await cl(p, '#view .empty [data-act=fclear]'); ok(await p.evaluate(() => !S.q && !!document.querySelector('.tir')), '« Tout effacer » ne rend pas le tirage');
  await p.evaluate(() => { S.filt = { v: true }; S.mat = 'fiqh'; render(); }); ok(/On voit le savant/.test(await txt(p, '.pfl')), 'filtre actif pas écrit en clair');
  await at(p, '#mots'); await at(p, '#explorer'); ok(await p.evaluate(() => S.filt.v && S.mat === 'fiqh'), 'filtre perdu en changeant d’onglet'); await cl(p, '#tabs a[href="#explorer"]'); ok(await p.evaluate(() => !S.mat && !Object.keys(S.filt).length && document.querySelector('#view').scrollTop === 0), '2e appui sur Explorer n’efface pas tout');
  await p.evaluate(() => { S.filt = { v: true }; S.exT = Date.now() - 31 * 6e4; }); await at(p, '#mots'); await p.evaluate(() => { S.exT = Date.now() - 31 * 6e4; }); await at(p, '#explorer'); ok(await p.evaluate(() => !S.filt.v), 'après 30 min le filtre reste');
  /* matières vivantes */
  ok(await p.evaluate(() => !!document.querySelector('.mbar [data-m=priere] .nou')), 'pas de point « nouveau » sur Prière'); await cl(p, '.mbar [data-m=priere]'); ok(await p.evaluate(() => !document.querySelector('.mbar [data-m=priere] .nou')) && /nouvelles? cette semaine · 0 vue/.test(await txt(p, '.etat')), 'ouvrir une matière n’éteint pas le point : ' + await txt(p, '.etat'));
  await at(p, '#sujet-aqida'); s = await txt(p, '#view'); ok(/Nouveau[\s\S]*Pas encore vu[\s\S]*Déjà vu/.test(s), 'page matière : ' + s);
  /* 2. le tirage */
  for (const m of ['', 'seed']) { await p.evaluate(m => { window.__reset(m); S.first = false; }, m); await at(p, '#x'); await at(p, '#explorer');
    const d = await p.evaluate(() => { const o = [], vus = new Set(); for (let i = 0; i < 12; i++) { const t = i ? tirage(null, true) : tirage(null); const v = t.l.map(x => V(x.id)); o.push({ n: v.length, s: new Set(v.map(x => x.s)).size, m: new Set(v.map(mk).filter(Boolean)).size, i: v.filter(x => !mk(x)).length, d: new Set(v.map(x => x.id)).size, vu: v.filter(x => vu(x) || S.plan[x.id] || S.nope[x.id]).length, w: t.l.every(x => x.w) }); if (i === 4 && v[0]) { S.done[v[0].id] = 1; S.nope[v[1].id] = 1; } } return o; });
    d.forEach((x, i) => ok(x.n === 6 && x.d === 6 && x.s === 6 && x.m >= 4 && x.i <= 1 && !x.vu && x.w, `tirage ${i + 1} (${m || 'premier jour'}) : ` + JSON.stringify(x))); }
  await seed(p, '#explorer'); const ids = () => p.evaluate(() => [...document.querySelectorAll('.tir')].map(e => e.id).join()); let t1 = await ids(); await at(p, '#mots'); await at(p, '#explorer'); ok(t1 === await ids() && t1.split(',').length === 6, 'le tirage change en revenant');
  ok(/Tu as tout vu ici\./.test(await txt(p, '.tfin')) && /D’autres idées/.test(await txt(p, '.tfin .btn:not(.t)')), 'fin du tirage 1'); await cl(p, '[data-act=newTir]'); ok(t1 !== await ids(), 'nouveau tirage identique'); await cl(p, '[data-act=newTir]');
  ok(/Revenir à mon plan/.test(await txt(p, '.tfin .btn:not(.t)')) && /Encore d’autres idées/.test(await txt(p, '.tfin .btn.t')) && !/C’est tout/.test(await txt(p, '#view')), 'après 3 tirages : ' + await txt(p, '.tfin')); for (let i = 0; i < 5; i++) await cl(p, '[data-act=newTir]'); ok((await ids()).split(',').length === 6, 'le tirage bloque après 3');
  /* pas pour moi, annuler */
  t1 = await ids(); await cl(p, '.tir [data-act=nope]'); ok((await ids()).split(',').length === 5 && /Compris\./.test(await txt(p, '#toast')), '✕ ne retire pas la carte'); await cl(p, '#toast button'); ok(t1 === await ids(), 'Annuler ne rend pas la carte');
  /* maquette 4 : plus de boutons « tirage » ou « plan » sous une vidéo ; 4 idées au plus, jamais déjà vues */
  await cl(p, '.tir a'); ok(!(await p.$('#view [data-act=goTir],#view .ret')) && await p.evaluate(() => { const l = [...document.querySelectorAll('.reco .r4')]; return l.length === 4 && l.every(r => !vu(V(r.querySelector('a').getAttribute('href').slice(9).split('-')[0]))); }), 'après la leçon : 4 idées, jamais vues');
  await seed(p, '#lecteur-v7'); await p.evaluate(() => { delete S.plan.t2.auto; /* gardée à la main pour aujourd’hui */ }); for (let i = 0; i < 3; i++) { await p.evaluate(() => finish()); await cl(p, '.reco a.row'); } await p.evaluate(() => finish()); await p.waitForTimeout(40); ok(/Ton plan/.test(await txt(p, '.inf .end')) && /Reprendre mon plan/.test(await txt(p, '.inf .btn:not(.q):not(.t)')), 'après 3 recommandations, le plan n’est pas en premier');
  /* 3. séance de 10 */
  await seed(p, '#mots'); ok(/Réviser · 16 cartes · 2 min/.test(await txt(p, '.b4ba')) && !/retard/.test(await txt(p, '#view')), 'entrée des cartes : ' + await txt(p, '.b4ba')); await cl(p, '[data-act=reviser]');
  let e = await p.evaluate(() => ({ n: CS.n, neufs: CS.q.filter(x => !S.words[x.a]).length, mots: new Set(CS.q.map(x => x.a)).size, ph: document.querySelectorAll('.phr3 .nw3').length, r: document.querySelector('.ree3').getBoundingClientRect().width, dots: document.querySelectorAll('.dots i').length })); ok(e.n === 16 && e.neufs === 10 && e.mots === 16 && e.ph === 1 && e.r === 64, 'séance : ' + JSON.stringify(e));
  ok(!/<audio|new Audio\(/.test(await p.content()) && /exemple sans son/.test(await txt(p, '.exm')), 'son : étiquette absente ou voix de synthèse');
  await cl(p, '[data-act=boucle]'); ok(await p.evaluate(() => SN.boucle && document.querySelector('#son').dataset.st === 'joue'), 'En boucle'); await cl(p, '.btn[data-act=flip]'); ok(await p.evaluate(() => SN.boucle), 'retourner coupe la boucle');
  await cl(p, '[data-g="0"]'); ok(await p.evaluate(() => CS.q.length === 17 && CS.fait === 1 && CS.q[4].bis === 1), '« À revoir » ne revient pas une fois'); ok(/2 sur 16/.test(await txt(p, '.k3a')) && await p.evaluate(() => !SN.boucle), 'compteur, ou boucle gardée à la carte suivante');
  /* phrase fausse */
  await cl(p, '.btn[data-act=flip]'); await cl(p, '[data-act=faux]'); ok(await p.evaluate(() => document.querySelectorAll('#sheet [data-act=fauxOui]').length === 3), 'phrase fausse : 3 choix'); await cl(p, '[data-act=fauxOui][data-r="1"]'); ok(/Merci\. Cette phrase est mise de côté\./.test(await txt(p, '#toast')) && !(await p.$('.phr3')) && await p.$('.k3h') !== null && !(await p.$('#son')), 'phrase fausse : pas de carte mot seul');
  await cl(p, '#toast button'); ok(await p.$('.phr3') !== null, 'phrase fausse : Annuler'); await cl(p, '[data-act=faux]'); await cl(p, '[data-act=fauxOui]');
  await p.evaluate(() => { let n = 0; while (CS.i < CS.q.length && n++ < 40) { ACT.flip(); ACT.grade({ g: 1 }); } }); s = await txt(p, '#view'); ok(/C’est fait\./.test(s) && /16 mots · 10 nouveaux/.test(s) && /Terminer/.test(await txt(p, '.btn:not(.t)')) && /Encore 5/.test(await txt(p, '.btn.t')), 'fin de séance : ' + s);
  e = await p.evaluate(() => [S.nv.n, S.nvMax, S.jr.filter(x => x.o === 0 && x.t === 'w').map(x => x.id).join()]); ok(e[0] === 10 && e[2] === '16', 'mots du jour : ' + e);
  let tours = 0; while (await p.$('[data-act=encore]') && tours++ < 6) { await cl(p, '[data-act=encore]'); await p.evaluate(() => { while (CS.i < CS.q.length) { ACT.flip(); ACT.grade({ g: 1 }); } }); } ok(tours === 7 && await p.evaluate(() => S.nv.n === 15 && S.nvMax === 10 && CS.n === 5 && CS.lib) && /Encore 5/.test(await txt(p, '#view')) && /5 mots relus/.test(await txt(p, '#view')), 'C « Encore 5 » s’arrête, ou dépasse 15 mots nouveaux'); const co = await p.evaluate(() => JSON.stringify(Object.entries(S.words).map(x => [x[0], x[1].st, x[1].n]))); await cl(p, '[data-act=encore]'); ok(/relecture/.test(await txt(p, '.k3a')), 'C relecture pas dite'); await p.evaluate(() => { let n = 0; while (CS.i < CS.q.length && n++ < 20) { ACT.flip(); ACT.grade({ g: 0 }); } }); ok(co === await p.evaluate(() => JSON.stringify(Object.entries(S.words).map(x => [x[0], x[1].st, x[1].n]))), 'C la relecture libre change la mémoire'); await cl(p, '[data-act=finCards]'); ok(await hash(p) === '#mots' && /Encore 5/.test(await txt(p, '.b4ba .btn')) && !/Tout est vu/.test(await txt(p, '#view')), 'C après la séance'); await at(p, '#cartes'); ok(await p.evaluate(() => CS.n === 5), 'C séance vide');
  ok(await p.evaluate(() => { window.__reset('seed'); S.words = {}; TOUS.slice(0, 12).forEach(a => S.words[a] = { ...base(a), st: 'keep', n: 1, vu: 1 }); return pile().every(a => S.words[a]); }), 'des mots nouveaux alors que 10 cartes attendent');
  /* réglages de la carte, trois cas de son */
  await seed(p, '#cartes'); await cl(p, '[data-act=carteRegl]'); await cl(p, '#sheet [data-k=ph]'); ok(await p.evaluate(() => getComputedStyle(document.querySelector('.phr3')).visibility === 'hidden' && !!document.querySelector('.eco3')), 'phrase éteinte'); await cl(p, '#sheet [data-k=son]'); ok(/Il faut le son ou la phrase/.test(await txt(p, '#toast')) && await p.evaluate(() => S.cv.ph === 1 && S.cv.son === 0), 'son et phrase éteints ensemble'); await cl(p, '#sheet [data-k=son]');
  await cl(p, '#sheet [data-act=cas][data-v=net]'); ok(await p.$('.ree3.net') !== null, 'son en route'); await p.evaluate(() => { closeSheet(); ACT.offline(); }); await p.waitForTimeout(40); ok(/Le son arrive au prochain/.test(await txt(p, '#view')) && !(await p.$('[data-act=reecoute].ree3')) && await p.$('.phr3') !== null, 'sans son : carte incomplète');
  /* glisser */
  await seed(p, '#cartes'); const gl = (dx, dy, sel) => p.evaluate(([dx, dy, sel]) => { const e = document.querySelector(sel), t = (x, y) => new Touch({ identifier: 1, target: e, clientX: x, clientY: y }), f = (n, x, y) => e.dispatchEvent(new TouchEvent(n, { bubbles: true, touches: n === 'touchend' ? [] : [t(x, y)], changedTouches: [t(x, y)] })); f('touchstart', 200, 300); f('touchmove', 200 + dx, 300 + dy); f('touchend', 200 + dx, 300 + dy); }, [dx, dy, sel]);
  await gl(0, -120, '.k3h'); ok(await p.evaluate(() => CS.flip), 'glisser vers le haut'); await gl(130, 5, '.k3h'); ok(await p.evaluate(() => CS.i === 1 && CS.q.length === 16), 'glisser à droite = je sais'); await gl(0, -120, '.k3h'); await gl(-130, 5, '.k3h'); ok(await p.evaluate(() => CS.i === 2 && CS.q.length === 17), 'glisser à gauche = à revoir');
  await seed(p, '#mots-arabe'); const av = await p.evaluate(() => Object.values(S.words).filter(x => x.st === 'keep').length); await gl(130, 0, '.wrow[data-st=keep]'); ok(await p.evaluate(a => Object.values(S.words).filter(x => x.st === 'keep').length === a - 1, av), 'glisser un mot = connu');
  /* phrases : vocalisées, sens complet, un seul mot souligné */
  e = await p.evaluate(() => SUB.flatMap(l => l.w).filter(w => w.length !== 4 || !/[\u064b-\u0652\u0670]/.test(w[0]) || !w[1] || !w[3]).map(w => w[0])); ok(!e.length, 'mots non vocalisés : ' + e);
  /* 4. preuves et sources : mot pour mot */
  for (const [id, f] of [['ibnbaz', 'S005.json'], ['sfawzan', 'S034.json']]) { const pth = [path.join(__dirname, f), path.join(__dirname, 'src', f)].find(x => require('fs').existsSync(x)); if (!pth) { fails.push('[cas] fiche introuvable : ' + f); continue; } const F = JSON.parse(require('fs').readFileSync(pth, 'utf8'));
    /* page du savant : 3 onglets, un seul bouton plein, plus de « Pourquoi lui faire confiance » */
    await seed(p, '#savant-' + id); const page1 = await p.evaluate(() => document.querySelector('#view').textContent); ok(/Titre officiel/.test(page1) && /Biographie/.test(page1) && !/Pourquoi lui/.test(page1) && !(await p.$('.ong3')), 'savant ' + id);
    ok(await p.evaluate(() => document.querySelectorAll('#view .btn:not(.q):not(.t)').length) === 1, 'savant : plus d’un bouton plein');
    await cl(p, '.bad4'); ok(await hash(p) === `#savant-${id}-fiabilite`, 'onglet Fiabilité'); await p.evaluate(() => { if (!S.pvT) ACT.pvTout(); });
    const src = await p.evaluate(() => [...document.querySelectorAll('.cit3')].map(e => ({ n: e.dataset.n, t: e.textContent, u: (e.querySelector('a') || { getAttribute() { } }).getAttribute('href'), x: (e.querySelector('a') || {}).target }))), A = z => z.replace(/'/g, '’'), J = z => /^\d{4}-\d\d-\d\d$/.test(z) ? z.split('-').reverse().map((x, i) => i < 2 ? +x : x).join('/') : z;
    ok(F.proofs.every(q => { const c = src.find(x => x.n === q.n); return c && c.u === q.url && c.x === '_blank' && [q.quote_fr, q.by, q.source, q.page, J(q.date)].every(z => c.t.includes(A(z))) && c.t.includes(q.quote_ar.split('\n')[0]); }), 'sources recopiées : ' + id);
    await at(p, '#bio-' + id); const bio = await p.evaluate(() => [...document.querySelectorAll('.lire p')].map(e => e.textContent)); ok(JSON.stringify(bio) === JSON.stringify(F.bio.fr.map(b => b.text)), 'biographie recopiée : ' + id);
    await at(p, '#savant-' + id + '-fiabilite'); await p.evaluate(() => ACT.offline()); await p.waitForTimeout(40); ok(/Demande Internet/.test(await txt(p, '#view')) && !(await p.$('.cit3 a')), 'source hors ligne'); }
  await seed(p, '#explorer'); await cl(p, '.ray a[href="#savants"]'); ok(await p.evaluate(() => [...document.querySelectorAll('#view .list a')].slice(0, 2).map(a => a.getAttribute('href')).sort().join() === '#savant-ibnbaz,#savant-sfawzan'), 'savants vérifiés pas en premier');
  await p.context().close();
  /* 5. jour hégirien */
  const jour = async (iso) => { const c = await b.newContext({ viewport: { width: 360, height: 740 }, reducedMotion: 'reduce' }), q = await c.newPage(); await q.addInitScript(d => { window.__freeze = true; window.__now = d; }, iso); await q.goto(FILE); await q.evaluate(() => { window.__reset('seed'); }); await at(q, '#x'); await at(q, '#aujourdhui'); return q; };
  p = await jour('2026-12-24T20:00:00'); ok(/15 Rajab 1448/.test(await txt(p, '.hj')) && /Jours blancs · aujourd’hui/.test(await txt(p, '.evc')), '24/12/2026 : ' + await txt(p, '.hj')); ok(await vue(p, '.btn.play'), 'la carte de l’événement cache le bouton du jour');
  await cl(p, '[data-act=hijri]'); await cl(p, '#sheet [data-v="1"]'); ok(/16 Rajab 1448/.test(await txt(p, '.hj')) && !(await p.$('.evc,.evp')), '+ 1 jour'); await cl(p, '#sheet [data-v="-1"]'); ok(/14 Rajab 1448/.test(await txt(p, '.hj')) && /Jours blancs · aujourd’hui/.test(await txt(p, '#view')), '− 1 jour'); ok(await p.evaluate(() => { S.hij = { d: 1, mo: '1448-6' }; return decal() === 0; }), 'le décalage reste après le mois'); await cl(p, '#sheet [data-v="0"]'); ok(/15 Rajab 1448/.test(await txt(p, '.hj')), 'Calcul'); await p.evaluate(() => closeSheet());
  await cl(p, '.evc [data-act=evNon]'); ok(await p.$('.evc') === null && await p.$('.evp') !== null, '✕ ne laisse pas la puce'); await cl(p, '.evp'); await cl(p, '.evc .lien'); await p.evaluate(() => finish()); await p.waitForTimeout(40); ok(/Jours blancs/.test(await txt(p, '.reco')), 'fin de vidéo sans bloc de l’événement'); await p.evaluate(() => { save(); }); await at(p, '#aujourdhui'); await p.reload(); await p.waitForTimeout(80); ok(await p.$('.evc') === null && await p.$('.evp') !== null, '2e ouverture du jour : la carte revient'); await p.context().close();
  for (const [d, h, x] of [['2027-01-29', '21 Cha’bân 1448', /Ramadan · dans environ 10 jours/], ['2027-02-08', '1er Ramadan 1448', /Ramadan · aujourd’hui/], ['2027-02-20', '13 Ramadan 1448', /Ramadan · aujourd’hui/], ['2026-12-19', '10 Rajab 1448', /Jours blancs · dans 3 jours/], ['2026-12-18', '9 Rajab 1448', /Vendredi/], ['2027-05-19', '13 Dhoul-Hijja 1448', /Tachriq/], ['2027-05-20', '14 Dhoul-Hijja 1448', /Jours blancs/], ['2027-03-09', '1er Chawwâl 1448', /Aïd al-Fitr/]]) { p = await jour(d + 'T12:00:00'); ok((await txt(p, '.hj')).includes(h) && x.test(await txt(p, '.evc,.evp')), `${d} : ` + await txt(p, '.hj') + ' / ' + await txt(p, '.evc,.evp')); await p.context().close(); }
  p = await page(360, 740); await seed(p, '#reglages'); await cl(p, '[data-act=ramadan]'); await at(p, '#aujourdhui'); ok(/Ramadan · dans environ 10 jours/.test(await txt(p, '#view')), 'essai Ramadan'); await at(p, '#reglages'); await cl(p, '[data-act=ramadan]'); await cl(p, '[data-act=matin]'); ok(await hash(p) === '#aujourdhui' && await p.evaluate(() => S.evO), 'essai première ouverture');
  /* 6. trois pas : regarder, les mots de cette leçon, c'est fait */
  await seed(p, '#lecteur-v7'); await p.evaluate(() => finish()); await p.waitForTimeout(40); ok(/5 mots de cette leçon · 1 min/.test(await txt(p, '.end.mots')), 'mots de la leçon'); await cl(p, '.end.mots a.btn'); ok(await hash(p) === '#cartes-v7' && await p.evaluate(() => CS.n === 10), 'cartes de la leçon'); await p.evaluate(() => { while (CS.i < CS.q.length) { ACT.flip(); ACT.grade({ g: 1 }); } }); await cl(p, '[data-act=finCards]'); ok(await hash(p) === '#aujourdhui' && await p.evaluate(() => document.querySelectorAll('.f3 li').length === 4) && /10 sur 16 · encore 1 min/.test(await txt(p, '.f3')), 'mots de la leçon pas comptés dans le fil : ' + await txt(p, '.f3'));
  await p.context().close();
  /* 7. un seul bouton plein, rien ne déborde, à 200 % aussi */
  for (const [w, h, k] of [[360, 740, 1], [360, 740, 2], [320, 640, 1], [768, 1024, 1], [1280, 900, 1]]) { p = await page(w, h); for (const off of [0, 1]) for (const r of ['aujourdhui', 'explorer', 'mots', 'cartes', 'savant-ibnbaz', 'savant-uthaymin', 'savant-ibnbaz-vie', 'savant-rabi-fiabilite', 'savant-rabi-vie', 'liens', 'widget', 'questions', 'bio-sfawzan', 'savants', 'sujet-aqida', 'reglages', 'fil', 'lecteur-v7', 'livre-tawhid']) { await p.evaluate(([k, off]) => { window.__reset('seed'); S.k = k; S.off = !!off; applyLook(); }, [k, off]); await at(p, '#x'); await at(p, '#' + r); if (r === 'lecteur-v7' && !off) { await p.evaluate(() => finish()); await p.waitForTimeout(30); }
      const z = await p.evaluate(() => { const v = document.querySelector('#view'), pw = document.querySelector('#phone').getBoundingClientRect(), o = []; if (v.scrollWidth > v.clientWidth + 1) o.push('déborde'); const n = [...v.querySelectorAll('.btn:not(.q):not(.t):not(.gris)')].length; if (n > 1) o.push(n + ' boutons pleins'); for (const e of v.querySelectorAll('button,a[href]')) { if (e.closest('.chips:not(.wrap),.hs,[hidden]')) continue; const r = e.getBoundingClientRect(); if (r.width && (r.right > pw.right + 1 || r.left < pw.left - 1)) o.push('bouton hors écran : ' + e.textContent.slice(0, 20)); } return o; }); ok(!z.length, `${r} ${w}x${h} ×${k}${off ? ' hors ligne' : ''} : ` + z); } await p.context().close(); }
}

/* ---------- maquette 3 : recherche, liens, savant ---------- */
async function casB(b) {
  const { page, ok, at, cl, txt, hash, seed } = aides(b); let p = await page(360, 800); const E = f => p.evaluate(f), N = s => (s || '').replace(/\u00a0/g, ' ');
  const Q = async q => { await seed(p, '#explorer'); return p.evaluate(q => { const e = document.querySelector('#q'); e.value = q; e.dispatchEvent(new Event('input', { bubbles: true })); return { c: [...document.querySelectorAll('.cmp3 .chip')].map(x => x.textContent), s: [...document.querySelectorAll('.sec3')].map(x => x.firstElementChild.textContent), l: [...document.querySelectorAll('.r3 a')].map(a => a.getAttribute('href').split('-')[1]), m: document.querySelectorAll('.r3 mark').length, t: document.querySelector('#exb').textContent.replace(/\u00a0/g, ' ') }; }, q); };
  /* la phrase d'Abdullah, puis fautes, anglais, arabe : toujours les deux mêmes sujets */
  for (const q of ['une vidéo sur le jeûne quand tu es au Hajj', 'jeune hajj', 'le jeunne pendant le hadj', 'jeûen au Hajj', 'fasting during hajj', 'الصيام في الحج', 'صوم الحاج', 'siyam pèlerinage']) { const r = await Q(q); ok(r.c.join() === 'jeûne,Hajj' && /Aucune vidéo de cet essai ne parle des deux/.test(r.t) && r.s.join() === 'Parle de : jeûne,Parle de : Hajj' && ['v11', 'jeune1x1', 'v24'].every(i => r.l.includes(i)) && r.m > 3, `recherche « ${q} » : ` + JSON.stringify([r.c, r.s, r.l])); }
  let r = await Q('piqûre pendant le jeûne'); ok(r.s[0] === 'Parle des deux : piqûre + jeûne' && r.l[0] === 'v11', 'deux sujets dans une vidéo : ' + JSON.stringify(r));
  for (const [q, i] of [['ibn baz', 'ibnbaz'], ['صالح الفوزان', 'sfawzan'], ['ابن باز', 'ibnbaz'], ['ibn outheymin', 'uthaymin'], ['ربيع المدخلي', 'rabi']]) { r = await Q(q); ok(await p.evaluate(i => !!document.querySelector(`#exb a[href="#savant-${i}"]`), i) && r.c.length === 1, `savant « ${q} » : ` + r.c); }
  r = await Q('divorce'); ok(r.l.includes('e174') && r.l.length < 8, 'un sujet précis ramène toute la matière : ' + r.l);
  r = await Q('zzzz qqqq'); ok(/Rien trouvé pour ces mots/.test(r.t) && !!(await p.$('.mbar')), 'rien trouvé'); await cl(p, '[data-act=unmot]'); ok(await E(() => S.q.split(' ').length === 1), 'un seul mot');
  await Q('une vidéo sur le jeûne quand tu es au Hajj'); await cl(p, '.cmp3 [data-i="1"]'); ok(await E(() => S.q === 'jeûne' && document.querySelector('#q').value === 'jeûne' && document.querySelectorAll('.r3').length === 4), 'enlever une pastille');
  for (const q of ['<img src=x>', '???', '«»', 'le la les', 'a', '   ', '1', '()[', 'ﷺ']) { await Q(q); ok(!(await p.$('#exb img')), 'texte bizarre : ' + q); }
  /* questions */
  await Q('piqûre jeûne'); await cl(p, '[data-act=gardeQ]'); await at(p, '#questions'); ok(/Répond à ta question/.test(await txt(p, '#view')), 'une nouvelle vidéo répond'); await cl(p, '[data-act=demQ]'); ok(await E(() => S.plan.v11 && S.plan.v11.d === 1 && !document.querySelector('.repq')), 'Oui, demain'); await cl(p, '[data-act=oteQ]'); ok(await E(() => !S.quest.length), 'enlever la question');
  /* la question 3 s avant */
  await seed(p, '#explorer'); await E(() => { window.__quest = 1; location.hash = '#lecteur-' + Object.keys(QST).find(k => V(k)); }); await p.waitForTimeout(80); ok(!!(await p.$('.qav')) && await E(() => !P.playing), 'question avant'); await cl(p, '.qav'); ok(!(await p.$('.qav')) && await E(() => P.playing), 'question passée'); await E(() => { window.__quest = 0; });
  /* liens */
  await seed(p, '#reglages'); await cl(p, '[data-c=pas]'); await p.waitForTimeout(60); ok(/n’est pas dans Durus/.test(await txt(p, '#sheet')), 'lien pas dans Durus'); await cl(p, '#sheet .cont'); ok(await hash(p) === '#dehors' && /non vérifiée/.test(await txt(p, '#view')) && !(await p.$('#view .row')), 'hors de Durus');
  await seed(p, '#reglages'); await cl(p, '[data-c=liste]'); await p.waitForTimeout(60); ok(/seulement les vidéos/.test(await txt(p, '#sheet')), 'lien pas une vidéo'); await cl(p, '#sheet [data-act=closeSheet]'); await p.waitForTimeout(60);
  await cl(p, '[data-c=dans]'); await p.waitForTimeout(80); ok(await hash(p) === '#lecteur-v6' && /Ouvrir ces liens directement/.test(await txt(p, '#view')), 'lien dans Durus');
  await seed(p, '#reglages'); await cl(p, '[data-c=hors]'); await p.waitForTimeout(80); ok(/gardé pour plus tard/.test(await txt(p, '#sheet'))); await cl(p, '#sheet a[href="#fil"]'); await p.waitForTimeout(60); ok(/Liens gardés/.test(await txt(p, '#view')), 'lien gardé');
  await E(() => { S.off = false; render(); }); await cl(p, '[data-act=lienG]'); await p.waitForTimeout(80); ok(/n’est pas dans Durus/.test(await txt(p, '#sheet')) && await E(() => !S.liens3.length), 'lien gardé rouvert');
  await seed(p, '#liens'); await cl(p, '[data-act=lienRegl]'); await cl(p, '[data-act=lienFait]'); await p.waitForTimeout(60); ok(/Réglé/.test(await txt(p, '#view')), 'réglé');
  /* savant : données, réponses sous leur critique, frise */
  await seed(p, '#savant-uthaymin'); ok(await E(() => !document.querySelector('.bad4,.ong3')) && /Preuves en cours/.test(await txt(p, '#view')), 'sans données');
  await seed(p, '#savant-rabi-fiabilite'); await cl(p, '[data-v=c]'); ok(await E(() => { const n = s => [...document.querySelectorAll(s)].map(e => e.dataset.n).join(); return n('#view .res3>.cit3') === 'p37,p41,p4,p32' && n('.rep3 .cit3') === 'p38,p39,p42,p33' && document.querySelectorAll('.nr3').length === 1; }), 'critiques et réponses');
  ok(await E(() => Object.values(PRV).every(p => p.c.every(c => pas3(c.ar, c.ha).includes('<mark>') && pas3(c.fr, c.hf).includes('<mark>') && !/abdullah-asad|almanhaj/.test(c.u)))), 'surlignage ou site fermé');
  await E(() => ACT.pvt({ v: 'date' })); await cl(p, '[data-v=c]'); ok(await E(() => { const k = [...document.querySelectorAll('#view .res3>.cit3')].map(e => PRV.rabi.c.find(c => c.n === e.dataset.n).k).filter(x => x != null); return k.length > 3 && k.every((x, i) => !i || x >= k[i - 1]); }), 'tri par date');
  for (const s of ['ibnbaz', 'sfawzan', 'rabi']) for (const [w, k] of [[360, 1], [320, 1], [360, 2]]) { await p.setViewportSize({ width: w, height: 800 }); await seed(p, `#savant-${s}-vie`); await p.evaluate(k => { S.k = k; applyLook(); render(); }, k); ok(await E(() => !!document.querySelector('.fr3')) === (k < 2), 'frise ou liste');
    const z = await p.evaluate(s => { const o = [], V = PRV[s].vie, ks = new Set([...document.querySelectorAll('[data-act=moment]')].map(e => e.dataset.k)); for (const e of V.el) if (!ks.has(e.id)) o.push('absent : ' + e.t); const pw = document.querySelector('#phone').getBoundingClientRect(); for (const e of document.querySelectorAll('.fr3 .trx i,.lo,.axe span')) { const r = e.getBoundingClientRect(); if (r.left < pw.left || r.right > pw.right) o.push('hors écran ' + e.className); } const lo = [...document.querySelectorAll('.lo')].map(e => e.getBoundingClientRect().left); lo.forEach((x, i) => { if (i && x - lo[i - 1] < 30) o.push('losanges collés'); }); for (const x of ks) { ACT.moment({ s, k: x }); if (document.querySelector('#sheet').hidden || !document.querySelector('#sheet .pr3')) o.push('feuille sans source ' + x); } closeSheet(); return o; }, s); ok(!z.length, `vie ${s} ${w} ×${k} : ` + z); }
  await seed(p, '#savants'); await p.fill('#svq', 'الفوزان'); ok(await E(() => document.querySelectorAll('#svb a').length === 3), 'nom en arabe'); await p.fill('#svq', 'rabi'); ok(await E(() => document.querySelectorAll('#svb a').length === 1), 'nom en français');
  /* A et B ensemble */
  await seed(p, '#aujourdhui'); ok(!(await p.$('.repq')), 'aucune question : aucune carte'); await E(() => { ACT.essaiR(); }); await p.waitForTimeout(90);
  ok(await hash(p) === '#aujourdhui' && await E(() => document.querySelectorAll('.repq').length === 1 && document.querySelector('.f3').getBoundingClientRect().bottom <= document.querySelector('.repq').getBoundingClientRect().top + 1), '« Pour demain ? » sous le fil du jour');
  await cl(p, '[data-act=demQ]'); ok(await E(() => S.plan.v11.d === 1 && !document.querySelector('.repq')), 'Oui, demain, depuis Aujourd’hui'); await at(p, '#fil'); ok(/antidouleur/.test(await txt(p, '#view')), 'la réponse est dans Mon fil');
  await E(() => ACT.essaiR()); await p.waitForTimeout(90); await cl(p, '[data-act=nonQ]'); await at(p, '#explorer'); await at(p, '#aujourdhui'); ok(!(await p.$('.repq')), 'Non merci : ne revient pas');
  /* la fin d'une vidéo propose la même réponse, pas une autre vidéo */
  await E(() => ACT.essaiR()); await p.waitForTimeout(90); { const id = await E(() => monFil().pas.find(p => p.t === 'c').id); await at(p, '#lecteur-' + id); await E(() => finish()); await p.waitForTimeout(90); ok(/Répond à ta question/.test(await txt(p, '.de3')) && await E(() => J().prop.id === 'v11'), 'fin de vidéo : même proposition'); }
  /* badge dans les résultats : même valeur que dans une liste */
  await Q('aumône'); ok(await E(() => { const r = [...document.querySelectorAll('.r3')].map(e => V(e.querySelector('a').getAttribute('href').split('-')[1])), n = r.filter(v => part(v) != null).length; return n > 0 && document.querySelectorAll('.r3 .bg3').length === n; }), 'badge de difficulté dans les résultats');
  await cl(p, '.r3 .bg3'); ok(await hash(p) === '#explorer' && await E(() => !document.querySelector('#sheet').hidden), 'badge touché : explication, pas la vidéo'); await cl(p, '#sheet [data-act=closeSheet]'); await p.waitForTimeout(60);
  /* savant → onglet → lecteur → retour : même onglet, même endroit */
  await seed(p, '#savants'); await at(p, '#savant-sfawzan'); await E(() => { document.querySelector('#view').scrollTop = 160; }); const y0 = await E(() => document.querySelector('#view').scrollTop); await cl(p, '.scr .list a[href^="#lecteur"]'); ok(/^#lecteur/.test(await hash(p)), 'leçon ouverte depuis le savant'); await cl(p, '.pl [data-act=back]'); await p.waitForTimeout(90); ok(await hash(p) === '#savant-sfawzan' && Math.abs(await E(() => document.querySelector('#view').scrollTop) - y0) < 3, 'retour au savant, même endroit');
  await cl(p, '.bad4'); await cl(p, '.top [data-act=back]'); await p.waitForTimeout(90); ok(await hash(p) !== '#savant-sfawzan-fiabilite', 'retour depuis Fiabilité');
  /* widget : le même pas que le fil */
  await seed(p, '#aujourdhui'); { const h = await E(() => suivant().href); await at(p, '#widget'); ok(await p.evaluate(h => document.querySelector('.wid3 a').getAttribute('href') === h, h), 'widget = pas suivant du fil'); }
  /* essais : cinq groupes, rien de perdu, le groupe reste ouvert */
  await seed(p, '#reglages'); ok(await E(() => document.querySelectorAll('.ess3').length >= 7 && document.querySelectorAll('.ess3 .set').length >= 40 && [...document.querySelectorAll('.ess3 [data-act],.ess3 [href]')].every((e, i, l) => l.findIndex(x => x.outerHTML === e.outerHTML) === i)), 'groupes des essais : ' + await E(() => document.querySelectorAll('.ess3 .set').length)); await E(() => { document.querySelector('.ess3[data-g="4"]').open = true; }); await p.waitForTimeout(60); await cl(p, '[data-act=deux]'); ok(await E(() => document.querySelector('.ess3[data-g="4"]').open), 'groupe resté ouvert'); await cl(p, '[data-act=deux]');
  /* Rabî' al-Madkhalî : aucun niveau, aucun « validé », chaque critique et réponse du dossier montrée */
  for (const L of ['fr', 'en', 'ar']) for (const r of ['savants', 'savant-rabi', 'savant-rabi-vie', 'savant-rabi-fiabilite']) { await seed(p, '#x'); await p.evaluate(L => { J().lg = L; langue(); }, L); await at(p, '#' + r); if (r === 'savants') { const t = await txt(p, 'a[href="#savant-rabi"]'); ok(t && !/Niveau|Level|المرتبة|alid|pproved|اعتمد/.test(t), `rabi, ${r} ${L} : ` + t); } else { const t = await txt(p, '#view'); ok(!/Niveau|Level|المرتبة|Validé|pproved|اعتمد|confirmer|Mis de côté/.test(t), `rabi, ${r} ${L} : niveau montré`); } }
  ok(await E(() => PRV.rabi.niv === null && PRV.rabi.c.filter(c => c.t === 'r').every(r => r.ra.length && r.ra.every(n => PRV.rabi.c.some(c => c.n === n && c.t === 'c')))), 'réponse sans sa critique');
  await seed(p, '#savant-rabi-fiabilite'); ok(await E(() => { const v = [...document.querySelectorAll('.cit3')].map(e => e.dataset.n); return PRV.rabi.c.filter(c => c.t === 'c' || c.t === 'r').every(c => v.filter(n => n === c.n).length === 1); }), 'critique ou réponse cachée au premier regard');
}
const ECR = [['explorer', "S.q='une vidéo sur le jeûne quand tu es au Hajj';render()"], ['explorer', "S.q='grammaire coran parents mort';render()"], ['explorer', "S.q='ibn baz';render()"], ['explorer', "S.q='jeûne';S.mat='hadith';render()"], ['explorer', "S.q='zzzz qqqq';render()"], ['explorer', "S.quest=[{q:'piqûre jeûne'}];render()"], ['questions'], ['questions', "S.quest=[{q:'piqûre jeûne'}];render()"], ['aujourdhui', "S.quest=[{q:'piqûre jeûne'}];render()"], ['liens'], ['liens', 'ACT.lienRegl()'], ['liens', 'S.lienRegle=1;render()'], ['widget'], ['dehors'], ['fil', "S.off=true;S.liens3=[{u:'xxxxxxxxxxx',o:1}];render()"], ['reglages', "document.querySelectorAll('details').forEach(d=>d.open=true)"], ['reglages', "lienRecu('https://youtu.be/xxxxxxxxxxx')"], ['reglages', "lienRecu('https://x.fr')"], ['reglages', "S.off=true;lienRecu('https://youtu.be/xxxxxxxxxxx')"], ['lecteur-v24', "S.lien1='v24';render()"], ['savants'], ['savant-uthaymin'], ['bio-ibnbaz'],
    ...['ibnbaz', 'sfawzan', 'rabi'].flatMap(s => [['savant-' + s], [`savant-${s}-fiabilite`, "S.pvT=1;render();document.querySelectorAll('details').forEach(d=>d.open=true)"], [`savant-${s}-fiabilite`, "S.pv={f:'tout',t:'date'};S.pvT=1;S.off=true;render()"], [`savant-${s}-vie`], [`savant-${s}-vie`, 'S.k=2;applyLook();render()'], [`savant-${s}-vie`, '@' + s]])];
/* parties B, langue puis débordements : des lots à part, pour lancer en parallèle */
async function casL(b) {
  const { page, ok, at, seed } = aides(b); const p = await page(360, 800), E = f => p.evaluate(f);
  /* langue : aucun mot français ne reste, sauf les citations, sources et notes du dossier (lang="fr") et les mots tapés */
  const RESTE = () => { const o = [], fr = t => /[éèêàçùôâîûœ]|\b(le|la|les|des|du|une|un|tes|ses|mots|jour|jours|leçon|pas|est|dans|avec|et|sur|pour|sans|savant|début|fin|inconnue?s?|maître|vie)\b/i.test(t), w = document.createTreeWalker(document.querySelector('#phone'), 5); let n; while (n = w.nextNode()) { const e = n.nodeType === 3 ? n.parentElement : n; if (e.closest('[hidden],svg,[lang]:not(html),[data-act=langue]') || /La ilaha illa/.test(n.nodeValue)) continue; if (n.nodeType === 3) { if (fr(n.nodeValue)) o.push(n.nodeValue.trim()); } else for (const a of ['aria-label', 'placeholder']) { const v = e.getAttribute(a); if (v && fr(v.replace(/(Remove: |أزل: ).*/, ''))) o.push(a + ' ' + v); } } return o; };
  for (const L of ['en', 'ar']) { const reste = new Set(); for (const [r, e] of ECR) { await seed(p, '#x'); await p.evaluate(L => { closeSheet(); J().lg = L; langue(); }, L); await at(p, '#' + r); const ks = e && e[0] === '@' ? await E(() => [...document.querySelectorAll('[data-act=moment]')].map(x => x.dataset.k)) : [null]; for (const k of ks) { if (k) await p.evaluate(([s, k]) => ACT.moment({ s, k }), [e.slice(1), k]); else if (e) await p.evaluate(e); await p.waitForTimeout(k ? 5 : 40); (await p.evaluate(RESTE)).forEach(x => reste.add(r + ' : ' + x)); } } ok(!reste.size, `langue ${L}, reste en français : ` + [...reste].slice(0, 15).join(' | ')); }
  ok(await E(() => un('environ 2 min', 'ar') === 'نحو دقيقتين' && un('Dans 2 jours', 'ar') === 'بعد يومين' && un('2 mots nouveaux', 'ar') === 'كلمتان جديدتان' && un('12 cartes', 'ar') === '12 بطاقة' && un('5 mots courants', 'ar') === '5 كلمات شائعة'), 'nombres en arabe : ' + await E(() => ['environ 2 min', 'Dans 2 jours', '2 mots nouveaux', '12 cartes', '5 mots courants'].map(x => un(x, 'ar')).join(' | ')));
}
async function casD(b) {
  const { page, ok, at } = aides(b);
  /* rien ne déborde ni ne se coupe, dans les trois langues ; nombres en arabe : duel et accord */
  for (const [w, h, k] of [[360, 800, 1], [320, 640, 1], [412, 915, 1], [360, 800, 2], [1280, 900, 1]]) { const q = await page(w, h); for (const L of ['fr', 'en', 'ar']) for (const [r, e] of ECR.filter(x => !(x[1] || '').startsWith('@') && !/k=2/.test(x[1]))) { await q.evaluate(([k, L]) => { closeSheet(); window.__reset('seed'); S.k = k; J().lg = L; applyLook(); langue(); }, [k, L]); await at(q, '#x'); await at(q, '#' + r); if (e) await q.evaluate(e); await q.waitForTimeout(30);
      const z = await q.evaluate(() => { const P = document.querySelector('#phone').getBoundingClientRect(), o = []; for (const v of [document.querySelector('#view'), document.querySelector('#sheet')]) { if (v.hidden) continue; if (v.scrollWidth > v.clientWidth + 1) o.push('déborde de ' + (v.scrollWidth - v.clientWidth)); for (const e of v.querySelectorAll('button,a[href],h1,h2,b,p,.s,small')) { if (e.closest('.chips:not(.wrap),.hs,[hidden]')) continue; const r = e.getBoundingClientRect(), c = getComputedStyle(e); if (!r.width || c.visibility === 'hidden') continue; if (r.right > P.right + 1 || r.left < P.left - 1) o.push('hors écran : ' + e.textContent.trim().slice(0, 25)); if (!e.children.length && e.scrollWidth > e.clientWidth + 2 && c.display !== 'inline') o.push('coupé : ' + e.textContent.trim().slice(0, 25)); } } return [...new Set(o)]; }); ok(!z.length, `${r} ${(e || '').slice(0, 24)} ${w}x${h} ×${k} ${L} : ` + z.slice(0, 3)); } await q.context().close(); }
}

/* ---------- T-021, corrections A à M ---------- */
async function cas2(b) {
  const { page, ok, at, cl, txt, hash, seed, vue } = aides(b); let s, p = await page(360, 740); const cherche = q => p.evaluate(q => { const e = document.querySelector('#q'); e.value = q; e.dispatchEvent(new Event('input', { bubbles: true })); return { m: [...document.querySelectorAll('#exb .mres')].map(a => a.getAttribute('href').slice(1)), l: results().map(v => v.m), n: results().length }; }, q);
  /* A. recherche */
  for (const [m, qs] of Object.entries({ aqida: ['aqida', "'aqîda", '’aqîda', 'al-‘aqida', 'aqeedah', 'akida', 'tawhid', 'tawheed', 'croyance', 'la foi', 'عقيدة', 'العقيدة', 'توحيد'], priere: ['prière', 'priere', 'Prières', 'salat', 'salât', 'salah', 'الصلاة', 'صلاه', 'la prière'], fiqh: ['fiqh', 'jeûne', 'woudou', 'wudu', 'hajj', 'فقه'], hadith: ['hadiths', 'ḥadīth', 'حديث'], tafsir: ['tafsîr', 'tafseer', 'exégèse', 'تفسير'], famille: ['mariage', 'nikah', 'divorce'], audela: ['au-delà', 'paradis', 'akhira'], arabe: ['grammaire', 'nahw', 'langue arabe'], sira: ['sirah', 'biographie', 'سيرة'], comportement: ['akhlaq', 'أخلاق'], jahiliyya: ['jahiliya', 'Jâhiliyya'] }))
    for (const q of qs) { await seed(p, '#explorer'); const c = await cherche(q); ok(c.m.includes('sujet-' + m) && c.l[0] === m && c.l.filter(x => x === m).length === await p.evaluate(m => VID.filter(v => v.m === m).length, m), `A « ${q} » ne trouve pas ${m} : ` + JSON.stringify(c)); }
  await seed(p, '#explorer'); ok((await cherche('zzzz')).n === 0 && (await cherche('outheymine')).n > 5 && (await cherche('uthaymin')).n > 5 && (await cherche('Kitab at-Tawhid')).n >= 4, 'A savant, livre ou mot inconnu');
  await cherche('aqida'); await cl(p, '.mres'); ok(await hash(p) === '#sujet-aqida', 'A la matière trouvée ne s’ouvre pas');
  await seed(p, '#explorer'); await cl(p, '.mbar [data-m=sira]'); await cherche('prière'); s = await txt(p, '#exb'); ok(/Rien dans « Sira et biographies »/.test(s.replace(/\u00a0/g, ' ')) && /leçons/.test(s) && /pluie/.test(s), 'A la matière choisie bloque la recherche : ' + s.slice(0, 200)); await cherche('Héraclius'); ok(!/Rien dans/.test(await txt(p, '#exb')), 'A « Rien dans » à tort');
  /* B. changer de matière */
  await seed(p, '#explorer'); await p.evaluate(() => { S.filt = { v: true, du: 1, s: 'mutlaq' }; S.q = 'pluie'; render(); }); await cl(p, '.mbar [data-m=hadith]'); ok(await p.evaluate(() => S.mat === 'hadith' && !Object.keys(S.filt).length && !S.q && !!document.querySelector('.tir') && !document.querySelector('.aff .nb')), 'B les filtres restent en changeant de matière'); await p.evaluate(() => { S.filt = { v: true }; render(); }); await cl(p, '.mbar [data-m=""]'); ok(await p.evaluate(() => !S.mat && !S.filt.v), 'B « Tout » garde un filtre');
  /* D. tirets : même taille, courant ambre, faits pleins */
  const tirets = () => p.evaluate(() => { const d = [...document.querySelectorAll('.k3a .dots i')], c = getComputedStyle(document.documentElement), h = v => { const x = document.createElement('i'); x.style.color = c.getPropertyValue(v); document.body.append(x); const r = getComputedStyle(x).color; x.remove(); return r; }, am = h('--am'), tx = h('--tx'); return { t: new Set(d.map(e => { const r = e.getBoundingClientRect(); return r.width.toFixed(1) + 'x' + r.height.toFixed(1); })).size, s: d.map(e => { const b = getComputedStyle(e).backgroundColor; return b === am ? 'c' : b === tx ? 'f' : '-'; }).join('') }; });
  const cinq = async () => { await seed(p, '#aujourdhui'); await p.evaluate(() => { J().T = 5; S.nvMax = 5; J().fil = null; CS = null; }); await at(p, '#cartes'); };
  await cinq(); let ti = await tirets(); ok(ti.t === 1 && ti.s === 'c----', 'D tirets au départ : ' + JSON.stringify(ti)); await p.evaluate(() => { for (let i = 0; i < 4; i++) { ACT.flip(); ACT.grade({ g: i ? 1 : 0 }); } }); ti = await tirets(); ok(ti.t === 1 && ti.s === 'cfff-', 'D tirets à la 5e (la ratée revient après 3 cartes) : ' + JSON.stringify(ti)); await p.evaluate(() => { while (!CS.q[CS.i].bis) { ACT.flip(); ACT.grade({ g: 1 }); } }); ti = await tirets(); ok(ti.s === 'cfff-', 'D tirets, carte qui revient : ' + JSON.stringify(ti));
  /* E. un bouton Fermer */
  for (const [h, js] of [['#cartes', 'ACT.carteRegl()'], ['#aujourdhui', 'ACT.hijri()'], ['#explorer', 'ACT.affiner()']]) for (const [w, hh, k] of [[360, 740, 1], [320, 640, 1.3], [360, 740, 2]]) { const q = await page(w, hh); await q.evaluate(k => { window.__reset('seed'); S.k = k; applyLook(); }, k); await at(q, '#x'); await at(q, h); await q.evaluate(js + ';0'); const v = await q.evaluate(() => { const e = document.querySelector('#sheet .colle .btn'), r = e && e.getBoundingClientRect(); return !!e && e.innerText.trim() === 'Fermer' && r.bottom <= innerHeight && r.top > 0; }); ok(v, `E pas de bouton Fermer visible (${js}, ${w}, ×${k})`); if (v) await cl(q, '#sheet .colle .btn'); ok(await q.evaluate(() => document.querySelector('#sheet').hidden), 'E Fermer ne ferme pas'); await q.context().close(); }
  /* F. le message ne coupe ni la date ni un bouton */
  const coupe = q => q.evaluate(() => { const v = document.querySelector('#view').getBoundingClientRect(), o = [], d = document.querySelector('.hj'); if (d) { const r = d.getBoundingClientRect(); if (r.top < v.top - 1 && r.bottom > v.top + 1) o.push('date coupée'); if (document.querySelector('#view').scrollTop === 0 && r.top < v.top) o.push('date'); }
    for (const e of document.querySelectorAll('#view button,#view .btn,#view .chip,#view .lien')) { const r = e.getBoundingClientRect(); if (r.height && r.height < 90 && r.top < v.bottom - 1 && r.bottom > v.bottom + 1) o.push('bouton coupé : ' + (e.getAttribute('aria-label') || e.textContent.trim().slice(0, 24))); } return o; });
  for (const [w, h] of [[360, 740], [390, 844], [320, 640], [412, 915]]) for (const js of ["0", "S.evO=false;render()", "ACT.ramadan()", "S.evO=false;render();ACT.evVoir()", "S.mini='v10';render()"]) for (const h2 of ['#aujourdhui', '#explorer', '#mots', '#cartes', '#cartes ACT.flip()', '#lecteur-v7', '#savant-ibnbaz', '#livre-tawhid', '#reglages']) { if (js !== '0' && h2 !== '#aujourdhui') continue; const [ha, act] = h2.split(' '), q = await page(w, h); await seed(q, ha); if (act) await q.evaluate(act + ';0'); await q.evaluate(js + ';0'); await q.waitForTimeout(30); await q.evaluate(() => { document.querySelector('#toast').hidden = true; }); await q.waitForTimeout(30); const a0 = await q.evaluate(() => { const i = document.querySelector('.f3 .cu .th,.k3b .cimg'); return [document.querySelector('#view').scrollTop, i && i.getBoundingClientRect().height]; }), bv = await vue(q, '.btn.play');
    await q.evaluate(() => toast('Gardé pour plus tard. La date dépend de l’annonce officielle.', 'Choisir un jour', 'day', { id: 'v5' })); await q.waitForTimeout(50); const c = await coupe(q); ok(!c.length && (!bv || await vue(q, '.btn.play')), `F ${h2} ${w}x${h} (${js}) : ` + c + (bv ? ' ' + await vue(q, '.btn.play') : '')); if (ha === '#aujourdhui' && w === 360 && js === '0') ok(await q.evaluate(() => !!document.querySelector('.f3 .cu .s').getBoundingClientRect().height), 'F le savant s’efface sans besoin'); if (ha === '#aujourdhui') ok(await q.evaluate(() => document.querySelector('#view').scrollTop === 0), `F la date monte (${w}x${h}, ${js})`);
    await q.evaluate(() => { document.querySelector('#toast').hidden = true; }); await q.waitForTimeout(30); if (h2 !== '#livre-tawhid') ok(JSON.stringify(a0) === JSON.stringify(await q.evaluate(() => { const i = document.querySelector('.f3 .cu .th,.k3b .cimg'); return [document.querySelector('#view').scrollTop, i && i.getBoundingClientRect().height]; })), `F l’écran ne reprend pas sa place (${h2}, ${w})`); await q.context().close(); }
  /* G. une seule mention « Exemple » */
  for (const js of ['0', 'ACT.flip()', "S.son='net';render()", "S.son='rien';render()", "S.son='rien';ACT.flip()", 'S.cv.im=0;render()', 'S.cv.son=0;render()', 'ACT.reecoute()', 'ACT.boucle()', 'S.faux[CS.q[0].a]=1;render()']) { await seed(p, '#cartes'); await p.evaluate(js + ';0'); const c = await txt(p, '#view'); ok((c.match(/exemple/gi) || []).length === 1 && (c.match(/sans son/gi) || []).length <= 1, `G mentions « Exemple » (${js}) : ` + c.replace(/\s+/g, ' ').slice(0, 200)); }
  /* H. sources de la biographie */
  for (const [id, f] of [['ibnbaz', 'S005.json'], ['sfawzan', 'S034.json']]) { const pth = [path.join(__dirname, f), path.join(__dirname, 'src', f)].find(x => require('fs').existsSync(x)); if (!pth) continue; const F = JSON.parse(require('fs').readFileSync(pth, 'utf8')); await seed(p, '#bio-' + id);
    const g = await p.evaluate(() => [...document.querySelectorAll('.srg')].map(e => ({ t: e.querySelector('.ar,.adr').textContent, nom: !!e.querySelector('.ar'), l: [...e.querySelectorAll('a')].map(a => a.getAttribute('href') + '|' + a.textContent) }))), veut = new Set(F.bio.fr.flatMap(b => b.sources).map(x => x.url + '|' + x.page));
    ok(JSON.stringify([...new Set(g.flatMap(x => x.l))].sort()) === JSON.stringify([...veut].sort()), 'H liens ou pages perdus : ' + id); for (const x of g) ok(x.nom ? F.proofs.some(q => q.source.split(' — ')[0] === x.t) : decodeURIComponent(x.l[0].split('|')[0]).includes(x.t), 'H source inventée : ' + x.t); ok(g.some(x => x.nom) && g.some(x => !x.nom), 'H noms et adresses : ' + id); }
  /* I. matières vivantes */
  await p.evaluate(() => { window.__reset(''); S.first = false; S.asked = true; }); await at(p, '#x'); await at(p, '#explorer'); const d1 = await p.evaluate(() => [...document.querySelectorAll('.tir')].map(e => e.id).join()); await at(p, '#lecteur-t1'); await p.evaluate(() => finish()); await at(p, '#explorer'); ok(d1 === await p.evaluate(() => [...document.querySelectorAll('.tir')].map(e => e.id).join()), 'I le tirage en cours a changé');
  await cl(p, '[data-act=newTir]'); ok(/Déjà regardé\s:\sCroyance/.test(await txt(p, '.tir .why')) && await p.evaluate(() => { const c = [...document.querySelectorAll('.tir')].find(e => /Déjà regardé\s:\sCroyance/.test(e.textContent)); return V(c.id.slice(2)).m === 'aqida'; }), 'I le tirage suivant ignore la leçon vue : ' + await txt(p, '.tir .why'));
  await cl(p, '.mbar [data-m=aqida]'); ok(/ 1 vue$/.test((await txt(p, '.etat .ln')).trim()), 'I ligne d’état : ' + await txt(p, '.etat')); await at(p, '#sujet-aqida'); ok(/1 vue/.test(await txt(p, '.etl')) && /Déjà vu[\s\S]*Leçon 1/.test(await txt(p, '#view')), 'I page de la matière'); await at(p, '#lecteur-jeune1x1'); await p.evaluate(() => finish()); await at(p, '#sujet-fiqh'); ok(/1 vue/.test(await txt(p, '.etl')), 'I un extrait vu ne compte pas'); await seed(p, '#explorer'); ok(/Déjà regardé\s:\sComportement/.test(await p.evaluate(() => tirage(null, true).l.map(x => x.w).join('|'))), 'I dernière leçon vue après 3 semaines');
  /* J. sous une vidéo */
  for (const m of ['', 'seed']) { await p.evaluate(m => { window.__reset(m); S.first = false; }, m); await at(p, '#x'); const e = await p.evaluate(() => { const o = [], ram = /ramadan|tar[âa]w[îi]h|hajj/i; for (const v of [...VID, ...SEG]) { if (v.k === 'r') continue; const s = suite(v), l = [s.next, s.autre, ...s.loin, ...s.comp].filter(Boolean), res = [...VID, ...SEG].some(x => x.id !== v.id && x.m === v.m && x.s !== v.s && !vu(x) && !(x.b && x.n > 1) && !horsSaison(x)); if (l.length > 5 || new Set(l.map(x => x.id)).size !== l.length) o.push(v.id + ' ' + l.length + ' lignes'); if (res && !l.some(x => x.m === v.m && x.s !== v.s)) o.push(v.id + ' sans autre savant'); if (s.autre && (s.autre.m !== v.m || s.autre.s === v.s)) o.push(v.id + ' autre faux'); if (v.m === 'aqida' && l.some(x => ram.test(x.fr))) o.push(v.id + ' Ramadan'); } return o; }); ok(!e.length, `J suites (${m || 'premier jour'}) : ` + e); }
  await p.evaluate(() => { window.__reset(''); S.first = false; }); await at(p, '#x'); await at(p, '#lecteur-v18'); ok(/Même (sujet|matière)/.test(await txt(p, '.reco')), 'J pas d’autre savant'); ok(await p.evaluate(() => { S.essai = 'ramadan'; fixeNow(); const r = !horsSaison(V('v2')); S.essai = null; fixeNow(); return r && horsSaison(V('v2')); }), 'J saison');
  /* K. dos de la carte : au moins 85 % de la hauteur de l'image, cadrée en haut */
  for (const w of [320, 360, 390, 412]) { const q = await page(w, 740); await seed(q, '#cartes'); await q.evaluate(() => ACT.flip()); const c = await q.evaluate(() => { const e = document.querySelector('.cimg'), r = e.getBoundingClientRect(); return [r.height / Math.max(r.height, r.width * 9 / 16), parseFloat(getComputedStyle(e).backgroundPositionY)]; }); ok(c[0] >= .85 && c[1] <= 20, `K image du dos coupée (${w}) : ` + c); await q.context().close(); }
  /* L. titres longs et carte d'événement */
  for (const w of [360, 320]) { const q = await page(w, 740); await seed(q, '#explorer'); for (const id of ['e95', 'e177', 'e56']) { const c = await q.evaluate(id => { document.querySelector('#exb').innerHTML = tirCard(V(id), 'Au hasard') + list([V(id)]); return [...document.querySelectorAll('#exb b.t2')].map(e => e.scrollHeight > e.clientHeight + 2); }, id); ok(!c[0] && !c[1], `L titre ${id} coupé (${w}) : ` + c); await at(q, '#lecteur-' + id); ok(await q.evaluate(() => { const e = document.querySelector('.inf .t1'); return e.scrollHeight <= e.clientHeight + 2 && e.scrollWidth <= e.clientWidth + 1; }), 'L titre du lecteur ' + id); await at(q, '#explorer'); }
    for (const js of ['0', 'ACT.ramadan()']) { await seed(q, '#aujourdhui'); await q.evaluate(js + ';0'); await q.evaluate(() => { S.evO = true; S.mini = null; document.querySelector('#toast').hidden = true; render(); }); if (!(await q.$('.evc'))) continue; const c = await q.evaluate(() => { const e = document.querySelector('.evc .t2'); return [e.scrollWidth <= e.clientWidth + 1 && e.scrollHeight <= e.clientHeight + 2 && getComputedStyle(e).whiteSpace, Math.round(e.getBoundingClientRect().height / 20)]; }); ok(c[0] === 'normal' && c[1] <= (w === 360 ? 2 : 3), 'L titre de l’événement : ' + c); if (w === 360) ok(await vue(q, '.btn.play'), 'L l’événement pousse le bouton du jour'); } await q.context().close(); }
  /* M. compte à rebours : seulement la suite d'un livre, 8 s, annulable */
  const fini = async id => { await p.evaluate(() => { window.__reset(''); S.first = false; }); await at(p, '#x'); await at(p, '#lecteur-' + id); await p.evaluate(() => finish()); await p.waitForTimeout(40); return txt(p, '.pl .msg'); };
  ok(/Leçon 2 dans 8 s/.test(await fini('t1')), 'M pas de compte à rebours dans un livre'); await cl(p, '[data-act=cdNon]'); ok(/Revoir/.test(await txt(p, '.pl .msg')) && await p.evaluate(() => !CD), 'M Annuler');
  await fini('t1'); await p.evaluate(() => { for (let i = 0; i < 7; i++) cdTic(); }); ok(await hash(p) === '#lecteur-t1' && /dans 1 s/.test(await txt(p, '.pl .msg')), 'M 7 s'); await p.evaluate(() => cdTic()); await p.waitForTimeout(80); ok(await hash(p) === '#lecteur-t2' && await p.evaluate(() => P.playing && !CD), 'M la leçon 2 ne part pas');
  await fini('t1'); await cl(p, '[data-act=cdOui]'); ok(await hash(p) === '#lecteur-t2', 'M Maintenant'); await fini('t1'); await cl(p, '.ti4 [data-act=share]'); ok(await p.evaluate(() => !CD && !/dans/.test(document.querySelector('.msg').innerText)), 'M un autre bouton doit arrêter le compte'); await p.evaluate(() => closeSheet()); await fini('t1'); await p.evaluate(() => dispatchEvent(new Event('wheel'))); ok(await p.evaluate(() => !CD), 'M défiler doit arrêter le compte'); await fini('t1'); await at(p, '#aujourdhui'); ok(await p.evaluate(() => !CD), 'M le compte continue ailleurs');
  for (const id of ['v5', 'v7', 't2', 't47', 'jeune1x1']) ok(!/dans \d+ s/.test(await fini(id)), 'M compte à rebours hors suite de livre : ' + id);
  await p.context().close();
  /* 200 % : le fond de fin de leçon couvre toute la vidéo */
  p = await page(360, 740); for (const id of ['v18', 't1']) { await seed(p, '#lecteur-' + id); await p.evaluate(() => { S.k = 2; applyLook(); finish(); }); ok(await p.evaluate(() => { const a = document.querySelector('.pl').getBoundingClientRect(), m = document.querySelector('.pl .msg'), b = m.getBoundingClientRect(); return Math.abs(a.bottom - b.bottom) < 1.5 && m.scrollHeight <= m.clientHeight + 1; }), 'fin de leçon à 200 % : ' + id); } await p.context().close();
  /* M en vrai temps */
  p = await page(360, 740); await p.evaluate(() => { window.__reset(''); S.first = false; window.__freeze = false; }); await at(p, '#x'); await at(p, '#lecteur-t1'); await p.evaluate(() => finish()); await p.waitForTimeout(3500); ok(/dans [456] s/.test(await txt(p, '.pl .msg')), 'M le compte n’avance pas'); await p.waitForTimeout(5600); ok(await hash(p) === '#lecteur-t2', 'M pas parti après 8 s'); await p.context().close();
}
/* ---------- maquette 3, partie A ---------- */
/* Le point le plus important : retourner une carte ne déplace aucun élément commun, même d'un pixel. */
async function pos(b) {
  const { page, ok } = aides(b); let cartes = 0, mesures = 0;
  const prendre = () => { const r = e => { const q = e.getBoundingClientRect(); return [q.left, q.top, q.width, q.height].map(x => Math.round(x * 100) / 100).join(); }, o = {};
    for (const e of document.querySelectorAll('#phone [data-z]')) o[e.dataset.z] = r(e) + (['h', 'i', 'c', 'e'].includes(e.dataset.z) ? '' : '|' + getComputedStyle(e).fontSize);
    /* chaque mot de la phrase, une ligne à la fois */
    const ph = document.querySelector('.phr3'); if (ph) { const g = document.createRange(); g.selectNodeContents(ph); o.phrase = [...g.getClientRects()].map(q => [q.left, q.top, q.width, q.height].map(x => Math.round(x * 100) / 100).join()).join(' '); }
    const v = document.querySelector('#view'); o.defile = v.scrollTop + '/' + v.scrollHeight; return o; };
  const base = { im: true, son: true, ph: true, auto: true };
  const R = [['normal', {}], ['sans image', { cv: { im: false } }], ['sans son', { cv: { son: false } }], ['sans phrase', { cv: { ph: false } }], ['sans son au départ', { cv: { auto: false } }], ['sans image ni son', { cv: { im: false, son: false } }],
    ['son en route', { son: 'net' }], ['pas de son', { son: 'rien' }], ['leçon sans image', { cas: 'sansim' }], ['mot seul', { cas: 'seul' }], ['son seul', { cas: 'sonseul' }], ['phrase longue', { cas: 'longue' }],
    ['texte 1.15', { k: 1.15 }], ['texte 1.3', { k: 1.3 }], ['texte 200 %', { k: 2 }], ['texte 200 % phrase longue', { k: 2, cas: 'longue' }], ['texte 200 % son seul', { k: 2, cas: 'sonseul' }], ['texte 200 % sans image', { k: 2, cv: { im: false } }],
    ['sombre', { th: 'dark' }], ['anglais', { lg: 'en' }], ['arabe', { lg: 'ar' }], ['arabe phrase longue', { lg: 'ar', cas: 'longue' }]];
  await Promise.all([[360, 800], [320, 640], [412, 915], [800, 360]].map(async ([w, h]) => {
    const p = await page(w, h);
    for (const [nom, o] of R) {
      const n = await p.evaluate(([o, base]) => { window.__reset('seed'); S.cv = { ...base, ...(o.cv || {}) }; S.son = o.son || 'tel'; S.k = o.k || 1; S.theme = o.th || 'light'; J().cas = o.cas || null; J().lg = o.lg || 'fr'; applyLook(); location.hash = '#x';
        window.__l = o.cas === 'longue' ? LONG.q : [...new Set(SUB.flatMap(l => l.w.map(x => x[0])))]; return window.__l.length; }, [o, base]);
      await p.waitForTimeout(20); await p.evaluate(() => { CS = null; location.hash = '#cartes'; }); await p.waitForTimeout(40);
      const r = await p.evaluate(async src => { const prendre = eval(src), out = []; let m = 0, vus = 0;
        for (const a of window.__l) { CS = seance([a]); CS.auto = false; render(); await 0; await 0; const av = prendre();
          if (!av.mot) { out.push([a, 'pas de carte']); continue; } vus++;
          const bt = document.querySelector('.zh [data-act=flip]'); bt.click(); await 0; await 0; const ap = prendre(); render(); await 0; await 0; const re = prendre();
          if (!document.querySelector('.k3h.dos') || !document.querySelector('.zh [data-g="1"]')) out.push([a, 'pas retournée']);
          for (const [q, t] of [[ap, 'retourner'], [re, 'redessiner']]) for (const z in av) { m++; if (av[z] !== q[z]) out.push([a, t, z, av[z], q[z]]); }
          /* rien ne se touche : le haut de la carte finit avant le bas */
          const H = document.querySelector('.k3h').getBoundingClientRect(), B = document.querySelector('.k3b').getBoundingClientRect(); if (matchMedia('(orientation:portrait)').matches && H.bottom > B.top + 1) out.push([a, 'haut sur bas', Math.round(H.bottom - B.top)]);
        } return { out, m, vus }; }, '(' + prendre + ')');
      cartes += r.vus; mesures += r.m; ok(r.vus === n && !r.out.length, `POSITION ${w}x${h} ${nom} : ${r.out.length} écart(s), ex. ` + JSON.stringify(r.out.slice(0, 3)));
    }
    await p.context().close();
  }));
  console.log(`Positions : ${cartes} cartes retournées, ${mesures} mesures comparées.`);
}

/* le fil, la fin, l'événement, le calendrier, les mots, le lecteur, la langue */
async function cas3(b) {
  const { page, ok, at, cl, txt, hash, seed, vue } = aides(b); let s, p = await page(360, 800);
  /* 1. compris en 2 secondes : titre, ce qui reste, étapes, un seul bouton, le tout sans défiler */
  for (const [w, h, k] of [[360, 800, 1], [320, 640, 1], [412, 915, 1], [360, 640, 1], [360, 800, 1.3], [360, 800, 2]]) for (const n of [0, 1, 2]) { const q = await page(w, h); await q.evaluate(k => { window.__reset('seed'); S.k = k; applyLook(); }, k); await at(q, '#x'); await at(q, '#aujourdhui'); await q.evaluate(n => { monFil().pas.slice(0, n).forEach(marque); render(); }, n); await q.waitForTimeout(40);
    s = await txt(q, '#view'); const nom = `${w}x${h} ×${k}, ${n} pas faits`; ok(/Le fil d’aujourd’hui/.test(s) && s.includes(n + ' sur 3') && s.includes(3 - n + ' pas à finir · environ'), '2 s : texte, ' + nom);
    ok(await q.evaluate(() => document.querySelectorAll('#view .btn:not(.q):not(.t)').length === 1), '2 s : plus d’un bouton, ' + nom); ok(await vue(q, '.ti3 h1') && await vue(q, '.st3') && await vue(q, '.ct3') && await vue(q, '.ba3 .btn'), '2 s : il faut défiler, ' + nom);
    if (k === 1) ok(await q.evaluate(() => { const a = document.querySelector('.f3 .cu').getBoundingClientRect(), b = document.querySelector('.ba3 .btn').getBoundingClientRect(); return a.bottom <= b.top + 1; }), '2 s : l’étape à faire est cachée, ' + nom);
    ok(await q.evaluate(() => { const c = document.querySelector('.f3 .cu a').getAttribute('href'), d = document.querySelector('.ba3 .btn').getAttribute('href'); return c === d && document.querySelectorAll('.f3 .cu').length === 1; }), '2 s : le bouton n’ouvre pas l’étape entourée, ' + nom); await q.context().close(); }
  /* 2. le fil tient dans le temps choisi, reste figé, change si le temps change */
  for (const T of [5, 15, 30, 60]) { await seed(p, '#aujourdhui'); const f = await p.evaluate(T => { ACT.temps({ v: T }); const f = monFil(); return { t: f.pas.reduce((a, x) => a + pasMin(x), 0), k: f.pas.map(x => x.t).join(''), ids: JSON.stringify(f), re: JSON.stringify((render(), monFil())) }; }, T); ok(f.t <= T * 1.15 + (T === 5 ? 1 : 0) && f.ids === f.re && f.k === (T === 5 ? 'cm' : 'clm'), `fil de ${T} min : ` + f.t + ' ' + f.k); }
  await seed(p, '#aujourdhui'); await cl(p, '[data-act=petitF]'); await cl(p, '[data-act=pj4][data-v=\"0\"]'); ok(/2 pas à finir · environ [2-5] min/.test(await txt(p, '.st3')) && /Le fil complet/.test(await txt(p, '#view')), 'petit jour : ' + await txt(p, '.st3')); await cl(p, '[data-act=petitF]'); ok(/3 pas à finir/.test(await txt(p, '.st3')), 'retour au fil complet');
  /* 3. la fin */
  await seed(p, '#aujourdhui'); await p.evaluate(() => { const f = monFil(); f.pas.slice(0, 2).forEach(marque); }); await at(p, '#cartes'); for (let t = 0; t < 4 && !/fini/.test(await hash(p)); t++) { await p.evaluate(() => { let n = 0; while (CS && CS.i < CS.q.length && n++ < 60) { ACT.flip(); ACT.grade({ g: 1 }); } }); if (await p.$('.btn:not(.t)[data-act=encore]')) await cl(p, '[data-act=encore]'); else await cl(p, '[data-act=finCards]'); }
  s = await txt(p, '#view'); ok(await hash(p) === '#fini' && /Le fil d’aujourd’hui est fini\./.test(s) && /Étape 2 : 1 → 3 sur 3/.test(s) && /16 mots/.test(s) && await p.$('.week .td.dn') !== null, 'fin du fil : ' + await hash(p) + ' ' + s); await cl(p, '[data-act=finFil]'); s = await txt(p, '#view'); ok(await hash(p) === '#aujourdhui' && /Fini pour aujourd’hui/.test(s) && /À demain\./.test(s) && !(await p.$('#view .btn:not(.q):not(.t)')), 'après la fin : ' + s);
  /* 4. retour après 10 jours */
  await seed(p, '#aujourdhui'); await p.evaluate(() => { S.jr = S.jr.map(e => ({ ...e, o: e.o - 10 })); J().fil = null; render(); }); s = await txt(p, '#view'); ok(/Bon retour\./.test(s) && /On reprend doucement/.test(s) && !/retard|raté|perdu/i.test(s), 'retour : ' + s);
  /* 5. calendrier */
  await seed(p, '#progres'); ok(await p.evaluate(() => document.querySelectorAll('.gr3 span[aria-label]').length === 31 && document.querySelectorAll('.gr3 .td').length === 1 && document.querySelector('.gr3 .td').textContent === '24') && /Décembre 2026/.test(await txt(p, '.cal3')), 'calendrier'); await cl(p, '[data-act=mois][data-d="-1"]'); ok(/Novembre 2026/.test(await txt(p, '.cal3')) && await p.evaluate(() => document.querySelectorAll('.gr3 span[aria-label]').length === 30 && !document.querySelector('.gr3 .td')), 'mois précédent');
  /* 6. mots par jour : aucune limite cachée au-dessus de 15 */
  await seed(p, '#reglages-temps'); await cl(p, '[data-act=autreNb]'); for (let i = 0; i < 6; i++) await cl(p, '[data-act=nb][data-d="5"]'); s = await txt(p, '#sheet'); ok(/Choisir 50/.test(s) && /environ 36 min par jour/.test(s) && /environ 83 min par jour/.test(s) && /Tu peux revenir à 15/.test(s), '50 mots : ' + s); await cl(p, '[data-act=nbOk]'); await at(p, '#cartes'); ok(await p.evaluate(() => S.nvMax === 50 && CS.n > 15 && !!document.querySelector('.lg3')), 'plus de 15 mots : la suite est coupée ' + await p.evaluate(() => CS.n));
  /* 7. annuler la dernière réponse */
  await seed(p, '#cartes'); const m0 = await p.evaluate(() => JSON.stringify([S.words, S.nv, CS.q.map(x => x.a)])); ok(await p.evaluate(() => document.querySelector('[data-act=annule3]').disabled), 'annuler : actif sans réponse'); await cl(p, '.zh .btn'); await cl(p, '[data-g="0"]'); await cl(p, '[data-act=annule3]'); ok(m0 === await p.evaluate(() => JSON.stringify([S.words, S.nv, CS.q.map(x => x.a)])) && await p.evaluate(() => CS.i === 0 && CS.flip), 'annuler ne rend pas la carte');
  /* 8. pastille : couleur et pourcentage, cachée sous 300 mots connus */
  await seed(p, '#lecteur-v7'); ok(/96 %/.test(await txt(p, '.lb3')) && /Facile pour toi/.test(await txt(p, '.lb3')), 'pastille'); await p.evaluate(() => { J().conn = 0; render(); }); ok(!(await p.$('.bg3')), 'pastille avec peu de mots connus');
  /* 9. sous-titres : mots verts, quatre états, rien ne saute */
  await seed(p, '#lecteur-v7'); await p.evaluate(() => { S.hint = true; refreshSubs(); }); const haut = () => p.evaluate(() => document.querySelector('.inf').getBoundingClientRect().top), h0 = await haut();
  for (const [a, f] of [[1, 1], [1, 0], [0, 1], [0, 0]]) for (const po of [0, .3, .55, .8]) { await p.evaluate(([a, f, po]) => { J().sa = a; J().sf = f; P.pos = po; refreshSubs(); }, [a, f, po]); ok(await haut() === h0, `sous-titres ${a}${f} à ${po} : la page saute`); }
  await p.evaluate(() => { for (const l of SUB) for (const w of l.w) if (!S.words[w[0]]) J().non[w[0]] = 1; J().sa = J().sf = 1; P.pos = 0; refreshSubs(); }); const vt = () => p.evaluate(() => document.querySelectorAll('.s3 .l1 button.ve').length), v0 = await vt(); await p.evaluate(() => document.querySelector('.s3 .l1 button:not(.ve)').click()); await p.waitForTimeout(50); await cl(p, '[data-act=keepWord]'); ok(await vt() === v0 + 1, 'mot ajouté : pas vert'); await p.evaluate(() => document.querySelector('.s3 .l1 button.ve').click()); await p.waitForTimeout(50); await cl(p, '[data-act=motRet]'); ok(await vt() === v0, 'mot retiré : encore vert');
  /* 10. mise à jour : jamais pendant une leçon ni des cartes, « Plus tard » ferme */
  await seed(p, '#aujourdhui'); await p.evaluate(() => majSheet()); s = await txt(p, '#sheet'); ok(/Mettre à jour/.test(s) && /Plus tard/.test(s) && /Un seul bouton/.test(s), 'mise à jour : ' + s);
  /* 11. la ligne de l'événement et « la veille » */
  { const c = await b.newContext({ viewport: { width: 360, height: 800 }, reducedMotion: 'reduce' }), q = await c.newPage(); await q.addInitScript(() => { window.__now = '2026-12-21T12:00:00'; }); await q.addInitScript(INIT); await q.goto(FILE); await q.evaluate(() => window.__reset('seed')); await at(q, '#x'); await at(q, '#aujourdhui'); ok(/Jours blancs · dans/.test(await txt(q, '.evp')) || /Jours blancs · demain/.test(await txt(q, '.evp')), 'ligne de l’événement : ' + await txt(q, '.evp,.evc')); await cl(q, '.evp'); await cl(q, '[data-act=veille]'); ok(/« Jours blancs · demain », à 20 h/.test(await txt(q, '#sheet')) && await q.evaluate(() => J().veille && Object.keys(J().veille).length === 1), 'rappel la veille'); await c.close(); }
  /* 12. langue : tout suit, aucun mot français ne reste sur les écrans du quotidien */
  for (const L of ['en', 'ar']) { const reste = new Set(); for (const r of ['aujourdhui', 'cartes', 'mots', 'fil', 'reglages', 'debut-mots', 'debut-rappel', 'lecteur-v7', 'fini']) { await seed(p, '#x'); await p.evaluate(L => { J().lg = L; langue(); render(); }, L); await at(p, '#' + r); if (r === 'cartes') await cl(p, '.zh .btn'); if (r === 'fini') { await p.evaluate(() => { FINIR(); render(); }); } await p.waitForTimeout(40);
      const f = await p.evaluate(() => { const o = [], w = document.createTreeWalker(document.querySelector('#phone'), 4); let n; while (n = w.nextNode()) { const e = n.parentElement; if (e.closest('[hidden],svg,[lang]:not(html),[data-act=langue]') || /La ilaha illa/.test(n.nodeValue)) continue; if (/[éèêàçùô]|\b(le|la|les|des|une|tes|mots|jour|jours|leçon|pas|est|dans|avec)\b/i.test(n.nodeValue) && !/^['’\w\s-]*$/.test(n.nodeValue)) o.push(n.nodeValue.trim()); else if (/\b(les|des|une|tes|mots|jour|jours|dans|avec|et)\b/i.test(n.nodeValue)) o.push(n.nodeValue.trim()); } return o; }); f.forEach(x => reste.add(r + ' : ' + x)); }
    ok(!reste.size, `langue ${L}, reste en français : ` + [...reste].slice(0, 12).join(' | ')); ok(await p.evaluate(() => document.querySelector('#phone').dir) === (L === 'ar' ? 'rtl' : 'ltr'), 'sens de lecture ' + L); }
  await p.context().close();
  /* 13. rien ne déborde : langues, tailles, téléphone couché */
  for (const [w, h, k] of [[360, 800, 1], [320, 640, 1], [412, 915, 1], [360, 800, 2], [800, 360, 1], [1280, 900, 1]]) for (const L of ['fr', 'en', 'ar']) { const q = await page(w, h); for (const r of ['aujourdhui', 'cartes', 'cartes2', 'mots', 'fil', 'reglages', 'debut-mots', 'debut-rappel', 'fini', 'lecteur-v7', 'lecteur-v5']) {
      await q.evaluate(([k, L]) => { window.__reset('seed'); S.k = k; J().lg = L; applyLook(); langue(); render(); }, [k, L]); await at(q, '#x'); if (r === 'fini') await q.evaluate(() => FINIR()); await at(q, '#' + r.replace(/2$/, '')); if (r === 'cartes2') await cl(q, '.zh .btn');  if (r === 'lecteur-v5') { await q.evaluate(() => finish()); await q.waitForTimeout(40); }
      const z = await q.evaluate(() => { const v = document.querySelector('#view'), P = document.querySelector('#phone').getBoundingClientRect(), o = []; if (v.scrollWidth > v.clientWidth + 1) o.push('déborde de ' + (v.scrollWidth - v.clientWidth)); for (const e of v.querySelectorAll('button,a[href],h1,h2,b,p,.s')) { if (e.closest('.chips:not(.wrap),.hs,[hidden]')) continue; const r = e.getBoundingClientRect(), c = getComputedStyle(e); if (!r.width || c.visibility === 'hidden') continue; if (r.right > P.right + 1 || r.left < P.left - 1) o.push('hors écran : ' + e.textContent.trim().slice(0, 25)); if (!e.children.length && e.scrollWidth > e.clientWidth + 2 && c.display !== 'inline') o.push('coupé : ' + e.textContent.trim().slice(0, 25)); } return [...new Set(o)]; }); ok(!z.length, `${r} ${w}x${h} ×${k} ${L} : ` + z.slice(0, 4)); } await q.context().close(); }
}

/* ---------- T-033 : un contrôle par point ---------- */
async function casT(b) {
  const { page, ok, at, cl, txt, seed, neuf } = aides(b); const p = await page(360, 800), E = f => p.evaluate(f); let s;
  const lg = async l => { await p.evaluate(l => { J().lg = l; langue(); render(); }, l); await p.waitForTimeout(80); };
  const finir = q => q.evaluate(() => { let n = 0; while (CS.i < CS.q.length && n++ < 60) { ACT.flip(); ACT.grade({ g: 1 }); } });
  /* 1. un seul nombre de mots : fil, onglet Mots, séance, fin, réglages */
  for (const [nom, prep, n] of [['premier jour 5 min', q => q.evaluate(() => { window.__reset(''); S.first = false; S.asked = true; J().T = 5; S.nvMax = 5; J().fil = null; }), 5], ['premier jour', q => q.evaluate(() => { window.__reset(''); S.first = false; S.asked = true; }), 5], ['3 semaines', q => q.evaluate(() => { window.__reset('seed'); }), 16]]) {
    const q = await page(360, 800); await prep(q); await at(q, '#x'); await at(q, '#aujourdhui'); s = await txt(q, '.f3'); ok(new RegExp('\\b' + n + ' mots').test(s), `T1 ${nom}, fil : ` + s);
    await at(q, '#mots'); s = await txt(q, '#view'); ok(new RegExp('\\b' + n + ' (mot|carte)s').test(s), `T1 ${nom}, Mots : ` + s.slice(0, 120)); await at(q, '#reglages-temps'); ok(new RegExp('Aujourd’hui : ' + n + ' mots').test(await txt(q, '.dj3')), `T1 ${nom}, réglages`);
    await at(q, '#cartes'); if (await q.$('[data-act=courants]')) await cl(q, '[data-act=courants]'); ok(await q.evaluate(() => CS.n) === n && new RegExp('1 sur ' + n).test(await txt(q, '.k3a')), `T1 ${nom}, séance`); await finir(q); s = await txt(q, '#view'); ok(/C’est fait/.test(s) && new RegExp('\\b' + n + ' mots').test(s), `T1 ${nom}, fin : ` + s.slice(0, 90));
    await at(q, '#aujourdhui'); ok(await q.evaluate(() => pasFait(filPas('m'))), `T1 ${nom} : le pas n’est pas coché`); await q.context().close();
  }
  /* une séance arrêtée au milieu : le fil, l'onglet Mots et la reprise disent le même reste */
  await seed(p, '#cartes'); await E(() => { for (let i = 0; i < 11; i++) { ACT.flip(); ACT.grade({ g: 1 }); } }); await at(p, '#aujourdhui'); ok(/5 mots encore à voir/.test(await txt(p, '.f3')), 'T1 reste au fil : ' + await txt(p, '.f3')); await at(p, '#mots'); ok(/Réviser · 5 cartes/.test(await txt(p, '.b4ba')), 'T1 reste dans Cartes : ' + await txt(p, '.b4ba'));
  /* 2. frise : un trait = deux dates connues ; rien sans année ; axe cadré ; trait visible ; maîtres sans années en liste */
  for (const w of [360, 320]) for (const k of ['rabi', 'ibnbaz', 'sfawzan']) { await p.setViewportSize({ width: w, height: 800 }); await seed(p, `#savant-${k}-vie`); const z = await p.evaluate(k => { const o = [], V = PRV[k].vie, c = x => x === 'exacte' || x === 'vers';
    for (const e of V.el) { const r = document.querySelector(`.fr3 .rg3[data-k="${e.id}"]`), t = r && r.querySelector('.plein'), deux = !e.pt && e.a != null && e.b != null && c(e.ca) && c(e.cb); if (!!t !== deux) o.push('trait ' + e.t); if (e.a == null && e.b == null && r) o.push('sans année sur la frise ' + e.t); if (t && t.getBoundingClientRect().width < 14) o.push('trait invisible ' + e.t); }
    const x = [...document.querySelectorAll('.axe span')].map(e => e.getBoundingClientRect()); x.forEach((r, i) => { if (i && r.left < x[i - 1].right + 3) o.push('années collées'); });
    const an = V.el.map(e => place(k, e)).filter(Boolean).flatMap(y => [y.a, y.b]).filter(y => y != null), A = [...document.querySelectorAll('.axe span')].map(e => +e.textContent); if (Math.min(...an) - A[0] > 20 || A[A.length - 1] - Math.max(...an) > 35 || new Set(A.slice(1).map((y, i) => y - A[i])).size > 1) o.push('axe trop large');
    const sm = V.el.filter(e => e.g === 'm' && e.a == null && e.b == null).length; if (sm && (!/Ses maîtres \(années non trouvées\)/.test(document.querySelector('#view').textContent) || document.querySelectorAll('.mt3').length !== sm)) o.push('liste des maîtres'); return o; }, k); ok(!z.length, `T2 ${k} ${w} : ` + z); }
  ok(await E(() => PRV.rabi.vie.el.filter(e => e.dt).length === 5), 'T2 précisions de S024'); await p.setViewportSize({ width: 360, height: 800 });
  /* 3. interface arabe : un vrai sens en gros, la racine en petit, langue du sens au choix */
  await seed(p, '#cartes'); await lg('ar'); await E(() => ACT.flip()); await p.waitForTimeout(80); s = await txt(p, '#view'); ok(/aujourd’hui/.test(s) && /أصل الكلمة/.test(s), 'T3 sens français : ' + s.slice(0, 90)); ok(await E(() => { const f = t => { const w = document.createTreeWalker(document.querySelector('#view'), 4); let n; while (n = w.nextNode()) if (n.nodeValue.includes(t)) return parseFloat(getComputedStyle(n.parentElement).fontSize); }; return f('aujourd’hui') > f('أصل'); }), 'T3 la racine est plus grande que le sens');
  await E(() => ACT.carteRegl()); await p.waitForTimeout(60); ok(/المعنى/.test(await txt(p, '#sheet')), 'T3 choix du sens'); await cl(p, '#sheet [data-act=sensL][data-v=en]'); ok(/today/i.test(await txt(p, '#view')), 'T3 sens anglais');
  /* 4. fiabilité en anglais et en arabe : nos textes traduits, la citation reste */
  for (const k of ['rabi', 'ibnbaz', 'sfawzan']) for (const l of ['en', 'ar']) for (const o of ['fiabilite', 'vie']) { await seed(p, `#savant-${k}-${o}`); await lg(l); const z = await p.evaluate(l => { document.querySelectorAll('#view details').forEach(d => d.open = true); const r = [...document.querySelectorAll('#view [lang=fr]')].filter(e => !e.matches('.tq,.clip3') && !e.closest('.tq,.clip3')).map(e => e.textContent.slice(0, 40)); if (l === 'ar' && document.querySelector('.tq')) r.push('traduction française en arabe'); if (l === 'en' && document.querySelector('.tq') && document.querySelectorAll('.tf3').length !== document.querySelectorAll('.tq').length) r.push('« French translation » absent'); return r; }, l); ok(!z.length, `T4 ${k} ${o} ${l} : ` + z.slice(0, 4).join(' | ')); }
  await lg('fr');
  /* 5. 200 % */
  for (const w of [360, 320]) { await p.setViewportSize({ width: w, height: 800 }); await seed(p, '#explorer'); await E(() => { S.k = 2; applyLook(); S.mini = 'v7'; render(); renderMini(); }); await p.waitForTimeout(80);
    ok(await E(() => { const m = document.querySelector('#mini'), h = m.getBoundingClientRect().height, t = m.querySelector('.clip1').getBoundingClientRect(), B = [...m.querySelectorAll('button')].map(e => e.getBoundingClientRect()); return h <= 72 && t.width > 60 && B.every(r => r.left >= t.right - 1 && r.width >= 44); }), 'T5 mini-lecteur ' + w);
    await seed(p, '#aujourdhui'); await E(() => { S.k = 2; applyLook(); render(); }); await p.waitForTimeout(60); ok(await E(() => { const v = document.querySelector('#view'); for (const y of [0, 200, 400, 700, 9999]) { v.scrollTop = y; const a = document.querySelector('.ba3 .btn').getBoundingClientRect(); for (const e of document.querySelectorAll('.f3 li')) { const r = e.getBoundingClientRect(); if (r.bottom > a.top + 1 && r.top < a.bottom - 1) return false; } } return true; }), 'T5 Commencer couvre un pas ' + w); }
  await seed(p, '#cartes'); await E(() => { S.k = 2; applyLook(); render(); }); await p.waitForTimeout(60); ok(await E(() => { const g = document.createRange(), T = []; g.selectNodeContents(document.querySelector('.k3a .s')); T.push(...g.getClientRects()); return [...document.querySelectorAll('.k3a .ib .i')].every(e => { const r = e.getBoundingClientRect(); return T.every(x => x.right <= r.left || x.left >= r.right || x.bottom <= r.top || x.top >= r.bottom); }); }), 'T5 en-tête de la carte sous les boutons');
  await E(() => { S.mini = null; S.k = 1; applyLook(); }); await p.setViewportSize({ width: 360, height: 800 });
  /* 6. la semaine ouvre le calendrier */
  await seed(p, '#aujourdhui'); ok(await E(() => { const e = document.querySelector('.wk3'), r = e.getBoundingClientRect(); return e.tagName === 'BUTTON' && r.height >= 44 && document.querySelectorAll('.wc3 .i').length === 2; }), 'T6 ligne de la semaine'); await cl(p, '.wk3'); ok(await E(() => location.hash === '#progres' && !!document.querySelector('.cal3,.cal')) && /cette semaine/.test(await txt(p, '#view')), 'T6 calendrier');
  /* 7. petit jour : rien de long en plus */
  await seed(p, '#aujourdhui'); await E(() => { ACT.petit(); }); await p.waitForTimeout(80); ok(!/En plus|Encore une leçon/.test(await txt(p, '#view')), 'T7 en plus, avant'); await E(() => { FINIR(); render(); }); await p.waitForTimeout(80); s = await txt(p, '#view'); ok(!/En plus|Encore une leçon/.test(s), 'T7 en plus, après : ' + s.slice(0, 200)); await at(p, '#fini'); ok(!/En plus|Encore une leçon/.test(await txt(p, '#view')), 'T7 en plus, fin');
  /* 8. un filtre ou un tri se voit ; mots clairs */
  for (const l of ['fr', 'ar']) for (const js of ["ACT.pvf({v:'c'})", "ACT.pvf({v:'e'})", "ACT.pvt({v:'date'})"]) { await seed(p, '#savant-rabi-fiabilite'); await lg(l); await p.evaluate(js); await p.waitForTimeout(80); ok(await E(() => { const o = document.querySelector('.ong3').getBoundingClientRect(), f = document.querySelector('.flt3').getBoundingClientRect(), c = document.querySelector('.cit3').getBoundingClientRect(); return f.top >= o.bottom - 2 && f.top < o.bottom + 40 && c.top < 420; }), `T8 ${l} ${js} : le résultat ne se voit pas`); }
  await lg('fr'); ok(!/Savant de la liste/.test(await p.content()) && /Savant présent dans Durus/.test(await p.content()), 'T8 « Savant de la liste »');
  /* 9 et 10. durées et origine du nombre */
  await seed(p, '#reglages-temps'); s = await txt(p, '#view'); ok(/7 min dans un mois/.test(s) && /Aujourd’hui : 16 mots · 2 min/.test(s) && await E(() => minutes(16) === 2), 'T9 durées'); ok(/Temps par jour[\s\S]*Les vidéos et les cartes, ensemble\.\s+Mots nouveaux par jour/.test(s), 'T10 les deux rangées reliées');
  { const q = await neuf(360, 800); ok(/5 mots pour commencer, à changer ici/.test(await txt(q, '.nb3n')), 'T10 origine du nombre'); await cl(q, '.nb3n'); await q.waitForTimeout(150); ok(await q.evaluate(() => { const r = document.querySelector('#motsj').getBoundingClientRect(); return location.hash === '#reglages-temps' && r.top >= 0 && r.top < 400; }), 'T10 ouvre le bon réglage'); await q.context().close(); }
  /* 11. barre de temps de gauche à droite en arabe */
  await seed(p, '#lecteur-v8'); await lg('ar'); ok(await E(() => getComputedStyle(document.querySelector('.pl .bar')).direction === 'ltr' && (() => { const t = [...document.querySelectorAll('.pl .bar *')].filter(e => !e.children.length && /^\d+:\d\d$/.test(e.textContent.trim())).map(e => e.getBoundingClientRect().left); return t.length === 2 && t[0] < t[1]; })()), 'T11 barre en arabe'); await lg('fr');
  /* 12. petits points */
  await seed(p, '#cartes'); ok(/Reste appuyé pour écouter lentement/.test(await txt(p, '#view')), 'T12 aide lente'); ok(await E(() => { const v = filJr() || monFil(); return !!V(monFil().pas[0].id).st; }), 'T12 première vidéo sans texte');
  ok(await E(() => !/Tu as regardé/.test(tirage(null, true).l.map(x => x.w).join())), 'T12 « Tu as regardé le »'); ok(await E(() => Object.keys(QST).sort().join() === 'jeune1x3,priere1x4'), 'T12 question qui répète le titre');
  for (const t of ['priere voyageur', 'prière voyageur', 'prayer travel', 'صلاة المسافر']) { await seed(p, '#explorer'); await p.fill('#q', t); await p.waitForTimeout(350); s = await txt(p, '#view'); ok(!/ne parle des deux/.test(s) && /70 km/.test(s), 'T12 recherche ' + t + ' : ' + s.slice(0, 160)); }
  await seed(p, '#explorer'); ok(await E(() => !!document.querySelector('.tir .bg3')), 'T12 badge dès la première carte');
  await p.context().close();
}

/* ---------- T-033, retours du testeur : un contrôle par point ---------- */
async function casU(b) {
  const { page, ok, at, cl, txt, hash, seed, neuf } = aides(b); let s;
  /* 1. premier lancement : une vidéo, des cartes, puis les questions : le nouveau fil a encore un pas */
  for (const T of [5, 15, 30, 60]) for (const m of ['science', 'deux']) { const n = `U1 ${T} min ${m} : `, p = await page(360, 800); await p.evaluate(() => window.__reset('')); await at(p, '#x'); await at(p, '#bienvenue');
    await cl(p, '#view a.btn'); await p.waitForTimeout(60); ok(/^#lecteur-/.test(await hash(p)), n + 'Regarder'); await p.evaluate(() => finish()); await at(p, '#cartes'); await p.evaluate(() => { let n = 0; while (CS.i < CS.q.length && n++ < 60) { ACT.flip(); ACT.grade({ g: 1 }); } }); await p.waitForTimeout(60); await cl(p, '[data-act=finCards]'); await at(p, '#aujourdhui');
    await cl(p, '[data-act=repondre4]'); await cl(p, '[data-act=langue][data-v=fr]'); await p.waitForTimeout(60); await cl(p, `[data-act=veut4][data-v=${m}]`); await cl(p, '[data-act=ou4][data-v=debut]'); await cl(p, `[data-act=tempsQ][data-v="${T}"]`); await p.waitForTimeout(80); s = await txt(p, '#view');
    ok(!/Fini pour/.test(s) && /2 sur 3/.test(s) && /1 pas à finir/.test(s), n + s.slice(0, 160)); const f = await p.evaluate(() => monFil().pas.map(x => [x.t, x.id && V(x.id).m, pasFait(x), pasMin(x), x.id && !!D4.lecon(x.id)])); ok(f.filter(x => x[2]).length === 2 && f.find(x => !x[2])[4], n + JSON.stringify(f));
    /* il change encore d'avis : ce qui est fait reste, le reste suit */
    await p.evaluate(() => ACT.temps({ v: 15 })); await p.evaluate(() => ACT.interet({ m: 'comportement' })); s = await p.evaluate(() => [filFini(), monFil().pas.filter(pasFait).length]); ok(!s[0] && s[1] === 2, n + 'deuxième choix ' + s);
    /* fini pour de bon, puis rouvert : reste fini */
    await p.evaluate(() => { FINIR(); render(); }); ok(/Fini pour aujourd’hui/.test(await txt(p, '#view')), n + 'jamais fini'); await p.evaluate(() => { refaire(); render(); }); ok(/Fini pour aujourd’hui/.test(await txt(p, '#view')), n + 'se rouvre tout seul'); await p.context().close(); }
  let p = await page(360, 800); await seed(p, '#aujourdhui');
  for (const [de, a, fini] of [[15, 30, false], [30, 60, false], [30, 15, true], [30, 5, true]]) { await seed(p, '#aujourdhui'); await p.evaluate(de => { ACT.temps({ v: de }); }, de); await at(p, '#cartes'); s = await p.evaluate(a => { for (let n = 0; CS.i < CS.q.length && n < 60; n++) { ACT.flip(); ACT.grade({ g: 1 }); } finCS(); FINIR(); const av = monFil().pas.map(x => x.id); ACT.temps({ v: a }); const f = monFil(); return [filFini(), av.every(i => f.pas.some(x => x.id === i)), f.pas.length]; }, a); ok(s[0] === fini && s[1], `U1 fil fini, ${de} puis ${a} min : ` + s); }
  /* 2. « Mon fil » du jour = « Le fil d'aujourd'hui », dans tous les états */
  const deux = async nom => { const lis = () => p.evaluate(() => { const f = document.querySelector('#view .f3'); return f ? f.outerHTML : ''; }); await at(p, '#aujourdhui'); const a = await lis(); await p.evaluate(() => { S.filTab = 'venir'; S.filF = 'tout'; }); await at(p, '#fil'); const c = await lis(); ok(a && !c && await p.evaluate(() => !document.querySelector('.f3') && document.querySelector('#view h1').textContent === (J().lg === 'ar' ? 'المحفوظات' : 'Gardées')), 'U2 les gardées, sans le fil du jour : ' + nom); };
  for (const l of ['fr', 'ar']) for (const [nom, js] of [['rien de fait', '0'], ['un pas', 'marque(monFil().pas[0])'], ['deux pas', 'monFil().pas.slice(0,2).forEach(marque)'], ['fini', 'FINIR()'], ['petit jour', 'ACT.petit()'], ['60 min', 'ACT.temps({v:60})'], ['5 min', 'ACT.temps({v:5})'], ['leçon entamée', 'S.pos[monFil().pas[0].id]=.4'], ['cartes entamées', "S.jr.push({o:0,t:'w',id:7})"], ['sans Internet', 'monFil();S.off=true'], ['50 mots', 'ACT.nvMax({v:50})'], ['retour', 'S.jr=S.jr.map(e=>({...e,o:e.o-10}));J().fil=null'], ['rien de prévu', 'S.plan={};S.books={};J().fil=null'], ['plan retiré', "ACT.unplan&&ACT.unplan({id:'t2'})"]]) { await seed(p, '#aujourdhui'); await p.evaluate(l => { J().lg = l; langue(); render(); }, l); await p.evaluate(js + ';0'); await p.evaluate(() => closeSheet()); await at(p, '#x'); await deux(nom + ' ' + l); }
  { const q = p; p = await neuf(360, 800); await deux('premier jour'); await p.context().close(); p = q; }
  /* 3. le fil n'a que des leçons avec texte ; le message n'est que dans l'essai prévu */
  await seed(p, '#x'); s = await p.evaluate(() => { const o = []; for (const st of ['', 'seed']) for (const m of [null, ...MATS]) for (const T of [5, 15, 30, 60]) { window.__reset(st); S.first = false; S.asked = true; S.interet = m; J().T = T; J().fil = null; for (const x of monFil().pas) if (x.t !== 'm' && !aTexte(V(x.id))) o.push([st, m, T, x.id].join()); } for (const v of [...VID, ...SEG]) if (/pas3t/.test(subsHtml(v)) !== (v.id === 'v18')) o.push('message ' + v.id); return o; }); ok(!s.length, 'U3 : ' + s.slice(0, 6)); await seed(p, '#lecteur-v18'); ok(/Le texte arrive dès qu’il est prêt\./.test(await txt(p, '.subs')), 'U3 phrase');
  /* 4. devant de la carte : place gardée, aucun rectangle */
  for (const th of ['light', 'dark']) for (const k of [1, 2]) { await seed(p, '#cartes'); await p.evaluate(([th, k]) => { S.theme = th; S.k = k; applyLook(); render(); }, [th, k]); s = await p.evaluate(() => ['.zc', '.ze'].flatMap(z => { const e = document.querySelector(z), o = []; if (e.getBoundingClientRect().height < 30) o.push(z + ' sans place'); for (const x of [e, ...e.querySelectorAll('*')]) { const c = getComputedStyle(x); if (c.visibility !== 'hidden' && (c.backgroundColor !== 'rgba(0, 0, 0, 0)' || c.boxShadow !== 'none' || c.borderTopWidth !== '0px')) o.push(z + ' rectangle ' + x.className); } return o; })); ok(!s.length, `U4 ${th} ×${k} : ` + s); }
  await p.context().close();
  /* 5. cartes à 200 % : barres dans le bouton, image en petit, rien ne se touche */
  for (const [w, h] of [[360, 800], [320, 640], [412, 915]]) for (const l of ['fr', 'ar']) for (const c of [null, 'longue', 'sonseul']) { const q = await page(w, h); await seed(q, '#cartes'); await q.evaluate(([l, c]) => { S.k = 2; applyLook(); J().lg = l; J().cas = c; langue(); CS = null; render(); SN.st = 'joue'; sonDom(); }, [l, c]); await q.waitForTimeout(60);
    s = await q.evaluate(() => { const o = [], R = e => e.getBoundingClientRect(), t = (a, b) => a.right > b.left + .5 && a.left < b.right - .5 && a.bottom > b.top + .5 && a.top < b.bottom - .5, bt = R(document.querySelector('.ree3')), E = [...document.querySelectorAll('.ree3 .eq b')].map(R), im = document.querySelector('.im3'), ir = im && R(im), bo = R(document.querySelector('.bo3 button')); if (E.length !== 4 || E.some(r => r.left < bt.left + 12 || r.right > bt.right - 12 || r.top < bt.top + 8 || r.bottom > bt.bottom - 8)) o.push('barres'); if (ir && ir.width) o.push('image encore là à 200 %'); if (t(bt, bo)) o.push('boutons'); const f = R(document.querySelector('.zf')); if (bt.top < f.top - 1 || bt.bottom > f.bottom + 1) o.push('son hors ligne'); return o; }); ok(!s.length, `U5 ${w} ${l} ${c} : ` + s); await q.context().close(); }
  /* 6. badge : 90 et 75 ; 7. indication entière partout ; 8. phrase */
  p = await page(360, 800); await seed(p, '#lecteur-v8'); ok(/91 %/.test(await txt(p, '.lb3')) && /Facile pour toi/.test(await txt(p, '.lb3')) && await p.$('.lb3 .bg3.ve') !== null, 'U6 91 % doit être vert'); ok(await p.evaluate(() => [100, 90, 89, 75, 74, 0].map(ton).join() === 've,ve,or,or,ro,ro'), 'U6 seuils'); await at(p, '#lecteur-v13'); await p.evaluate(() => { S.pos.v13 = .1; render(); }); ok(/78 %[\s\S]*Avec les sous-titres/.test(await txt(p, '.lb3')), 'U6 78 % orange'); await p.evaluate(() => { S.pos.v10 = .1; }); await at(p, '#lecteur-v10'); ok(/72 %[\s\S]*Avec la traduction/.test(await txt(p, '.lb3')), 'U6 72 % rouge');
  await p.context().close();
  for (const w of [320, 360, 390, 412, 800, 1280]) for (const k of [1, 1.15, 1.3, 2]) for (const l of ['fr', 'en', 'ar']) { const q = await page(w, 800); await seed(q, '#explorer'); await q.evaluate(([k, l]) => { S.k = k; J().lg = l; applyLook(); langue(); render(); }, [k, l]); await q.waitForTimeout(40); s = await q.evaluate(() => { const e = document.querySelector('#q'), c = getComputedStyle(e, '::placeholder'), x = document.createElement('canvas').getContext('2d'); x.font = `${c.fontWeight} ${c.fontSize} ${c.fontFamily}`; return [Math.ceil(x.measureText(e.placeholder).width), e.clientWidth, e.placeholder]; }); ok(s[0] <= s[1] && s[2], `U7 indication coupée ${w} ×${k} ${l} : ` + s); await q.context().close(); }
}
