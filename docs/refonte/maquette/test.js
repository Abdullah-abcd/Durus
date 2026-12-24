/* Test automatique de la maquette Durus.
   Usage : node test.js [chemin/index.html]
   Pour chaque écran, en 2 états (premier jour, après 3 semaines) et 3 tailles : clique chaque bouton et chaque lien,
   puis chaque bouton des feuilles et des messages ouverts.
   Échoue sur : erreur JS, appel réseau, débordement horizontal, bouton mort, texte de moins de 13 px, cible de moins de 44 px. */
const path = require('path');
const { chromium } = require('playwright');
const FILE = 'file://' + path.resolve(process.argv[2] || path.join(__dirname, 'index.html'));
const ROUTES = ['bienvenue', 'aujourdhui', 'explorer', 'mots', 'fil', 'reglages', 'livres', 'livre-tawhid', 'livre-yatima',
  'savant-qasim', 'savant-uthaymin', 'sujet-aqida', 'sujet-fiqh', 'compilations', 'coran', 'courts', 'courts-v11',
  'lecteur-v7', 'lecteur-v8', 'lecteur-v18', 'lecteur-t2', 'lecteur-v6-refus', 'lecteur-arabe1x1-c-arabe1', 'lecteur-priere1x6-c-priere1', 'savant-ibnbaz', 'cartes', 'cartes-v7', 'savant-sfawzan', 'savants', 'bio-ibnbaz', 'sources-ibnbaz', 'sources-sfawzan-2', 'sujet-rappels', 'lecteur-jeune1x1'];
const SIZES = [[360, 740], [390, 844], [320, 640]];
/* variantes d'un écran : un script joué après l'arrivée */
const EXTRA = {
  'explorer': [null, "ACT.affiner();ACT.ftog({k:'v'});ACT.closeSheet()", "ACT.affiner()", "ACT.allMat()", "ACT.mat({m:'hadith'})",
    "(()=>{const q=document.querySelector('#q');q.value='zzzz';q.dispatchEvent(new Event('input',{bubbles:true}))})()"],
  'lecteur-v7': [null, "document.querySelector('[data-act=word][data-k=\"1\"]').click()"],
  'fil': [null, "document.querySelector('[data-t=fait]').click()", "document.querySelector('[data-f=livres]').click()", "document.querySelector('[data-f=dl]').click()"],
  'aujourdhui': [null, "S.evO=false;render()", "ACT.ramadan();document.querySelector('#toast').hidden=true", "ACT.hijri()"],
  'lecteur-v8': [null, "S.src={t:'v8',m:null};S.chain=3;finish()"],
  'cartes': [null, "ACT.flip()", "ACT.flip();ACT.faux()", "ACT.carteRegl()", "S.son='net';render()", "S.faux[CS.q[0]&&CS.q[0].a]=1;render()", "for(let i=0;i<30&&CS.i<CS.q.length;i++){ACT.flip();ACT.grade({g:1})}"]
};
const SEL = '#phone a[href]:not([aria-current]):not([target]),#phone button:not([disabled])'; /* l'onglet de l'écran où l'on est déjà n'a rien à changer */
const SHEET = '#sheet button,#sheet a[href]:not([target])';
const fails = []; let clicks = 0;

(async () => {
  const b = await chromium.launch();
  const jobs = []; for (const [w, h] of SIZES) for (const mode of (w === 320 ? ['seed'] : ['first', 'seed'])) jobs.push([w, h, mode]);
  jobs.push([360, 740, 'seed', 1.3]); /* très grand texte */
  if (process.argv[3]) jobs.length = 0; /* node test.js page.html cas,cas2 : seulement les cas */
  await Promise.all(jobs.map(async ([w, h, mode, K]) => {
    const ctx = await b.newContext({ viewport: { width: w, height: h }, reducedMotion: 'reduce' });
    const p = await ctx.newPage(); const tag = `[${w}x${h} ${mode === 'seed' ? 'après 3 semaines' : 'premier jour'}${K ? ' texte x' + K : ''}]`;
    p.on('pageerror', e => fails.push(`${tag} erreur JS : ${e.message}`));
    p.on('console', m => { if (m.type() === 'error') fails.push(`${tag} console : ${m.text()}`); });
    p.on('request', r => { const u = r.url(); if (!u.startsWith('file:') && !u.startsWith('data:')) fails.push(`${tag} appel réseau : ${u}`); });
    await p.addInitScript(() => { window.__freeze = true; });
    await p.goto(FILE);
    const go = async (r, extra) => {
      await p.evaluate(([m, r, K]) => { window.__reset(m === 'seed' ? 'seed' : ''); if (K) { S.k = K; applyLook(); } history.replaceState(null, '', '#x'); location.hash = '#' + r; }, [mode, r, K]);
      await p.waitForTimeout(25);
      if (extra) { await p.evaluate(extra); await p.waitForTimeout(30); }
    };
    const snap = () => p.evaluate(() => location.hash + '|' + window.__state() + '|' + document.querySelector('#sheet').hidden + document.querySelector('#toast').hidden + document.querySelector('#toast').textContent + '|' + document.querySelector('#view').innerHTML.length + '|' + document.querySelector('#sheet').innerHTML.length);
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
          for (const z of [top, S.hidden && document.querySelector('#tabs'), id === '#toast' && S.hidden && document.querySelector('#mini')]) { const q = vis(z); if (q && q.height && r.top < q.bottom - 1 && r.bottom > q.top + 1) out.push(id + ' recouvre ' + z.id); }
          if (r.bottom > pw.bottom + 1 || r.top < pw.top - 1) out.push(id + ' sort de l’écran'); }
        if (/[^#A-Za-z0-9-]/.test(location.hash)) out.push('adresse non simple : ' + location.hash);
        for (const l of ph.querySelectorAll('a[href]:not([target])')) if (/[^#A-Za-z0-9-]/.test(l.getAttribute('href'))) out.push('lien non simple : ' + l.getAttribute('href'));
        return [...new Set(out)];
      });
      for (const x of r) fails.push(`${tag} ${where} : ${x}`);
    };
    const count = sel => p.evaluate(sel => {
      window.__els = [...document.querySelectorAll(sel)].filter(e => { if (e.closest('[hidden]')) return false; /* déjà choisi, ou lien vers l'écran où l'on est : rien à changer */ if (e.matches('.seg button.on,[data-act=filF].on,.mbar .chip.on')||(e.dataset.act==='closeSheet'&&document.querySelector('#sheet').hidden) || e.getAttribute('href') === location.hash) return false; const r = e.getBoundingClientRect(); return r.width > 0 && r.height > 0 && getComputedStyle(e).visibility !== 'hidden'; });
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
    await p.waitForSelector('.ret', { timeout: 20000 }); await p.waitForFunction(() => P.ended, null, { timeout: 20000 }).catch(() => fails.push(`${tag} la leçon ne se termine pas`));
    if (!/La suite/.test(await p.evaluate(() => document.querySelector('.inf').innerText)) || !(await p.$('.inf .btn:not(.q):not(.t)'))) fails.push(`${tag} fin de leçon : pas de « La suite »`);
    const dup = await p.evaluate(() => { const h = [...document.querySelectorAll('.inf div.row > a.row')].map(a => a.getAttribute('href')); return h.length - new Set(h).size; });
    if (dup) fails.push(`${tag} doublon dans les suggestions de fin`);
    await p.evaluate(() => { window.__freeze = true; }); await check('fin de leçon');
    await ctx.close();
  }));
  const seul = process.argv[3]; await Promise.all([[cas, 'cas'], [cas2, 'cas2']].map(([f, n]) => !seul || seul.split(',').includes(n) ? f(b).catch(e => fails.push('[' + n + '] arrêté : ' + e.stack.split('\n').slice(0, 6).join(' '))) : 0));
  await b.close();
  const u = [...new Set(fails)];
  console.log(clicks + ' clics. ' + (u.length ? u.length + ' défaut(s) :\n' + u.join('\n') : 'Aucun défaut.'));
  process.exit(u.length ? 1 : 0);
})();

/* ---------- cas trouvés par un testeur : chacun garde son contrôle ---------- */
function aides(b) {
  const page = async (w, h) => { const c = await b.newContext({ viewport: { width: w, height: h }, reducedMotion: 'reduce' }); const p = await c.newPage(); p.on('pageerror', e => fails.push('[cas] erreur JS : ' + e.message));
    await p.addInitScript(() => { window.__freeze = true; }); await p.goto(FILE); await p.waitForTimeout(80); return p; };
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
  await cl(p, '[data-act=interet][data-m=fiqh]'); ok(/Tu verras davantage/.test(await txt(p, '#toast')), 'message matière : ' + await txt(p, '#toast'));
  /* mots : sens de la forme et de la base, pas d'anglais */
  const mots = await p.evaluate(() => { const o = []; for (const l of SUB) for (const w of l.w) if (w.length !== 4 || w.some(x => !x) || /\b(the|we|he|and|today|book|new)\b/i.test(w[1] + w[3])) o.push(w[0]); return o; }); ok(!mots.length, 'mots incomplets : ' + mots);
  await at(p, '#lecteur-v7'); await p.evaluate(() => { ACT.word({ i: 0, k: 1 }); }); s = await txt(p, '#sheet');
  ok(/nous lisons/.test(s) && /vient de/.test(s) && /il a lu/.test(s) && !/we read|forme simple/.test(s), 'feuille du mot : ' + s);
  await cl(p, '[data-act=keepWord]'); await at(p, '#cartes'); ok(/نَقْرَأُ/.test(await txt(p, '.phr .nw')), 'la carte ne montre pas la forme gardée'); await cl(p, '.btn[data-act=flip]'); ok(/nous lisons[\s\S]*il a lu/.test(await txt(p, '.sens')), 'carte : sens faux');
  /* cartes finies */
  ok(await p.evaluate(() => CS.n === 6), 'première séance : 1 mot gardé + 5 nouveaux attendus');
  await p.evaluate(() => { while (CS.i < CS.q.length) { ACT.flip(); ACT.grade({ g: 1 }); } }); await cl(p, '[data-act=finCards]'); s = await txt(p, '#view'); ok(/C’est fait/.test(s) && !/Réviser/.test(s), 'Mots annonce encore la séance finie : ' + s); await at(p, '#aujourdhui'); ok(await p.$('.week .td.dn') !== null, 'le point du jour ne se remplit pas après les cartes');
  /* chaînes traduites : toutes les vidéos ouvertes ont des sous-titres */
  await at(p, '#lecteur-v18'); await cl(p, '[data-act=trFilter]'); const tr = await p.evaluate(() => results().map(v => v.st)); ok(tr.length && tr.every(x => x > 0), 'chaînes traduites sans sous-titres');
  /* hors ligne */
  await seed(p, '#lecteur-v7'); await p.evaluate(() => { ACT.offline(); }); await p.waitForTimeout(60);
  ok(/Pas de réseau/.test(await txt(p, '.pl')), 'hors ligne : la vidéo joue encore'); await cl(p, '#dlb'); ok(/attente/.test(await txt(p, '#toast')) && /En attente/.test(await txt(p, '#dlb')), 'hors ligne : téléchargement pas en attente'); await p.waitForTimeout(150); ok(await p.evaluate(() => S.dl.v7 === 'wait'), 'hors ligne : téléchargement réussi');
  await cl(p, '[data-act=netBack]'); ok(await p.evaluate(() => P.playing && !document.querySelector('.pl .msg')), 'réseau revenu : la leçon ne reprend pas'); await p.waitForTimeout(200); ok(await p.evaluate(() => S.dl.v7 === 100), 'réseau revenu : téléchargement pas parti');
  await seed(p, '#lecteur-v10'); await p.evaluate(() => { ACT.offline(); }); await at(p, '#reglages'); await cl(p, '[data-act=offline]'); ok(await p.evaluate(() => P.playing && S.mini === 'v10' && !document.querySelector('#mini').hidden), 'réseau revenu depuis Réglages : la leçon ne reprend pas');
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
  await p.evaluate(() => { window.__reset(''); S.first = false; S.done = { v11: 1 }; S.jr = [{ o: 0, t: 'v', id: 'v11' }]; S.filTab = 'fait'; }); await at(p, '#mots'); await at(p, '#fil'); s = (await txt(p, '.stat')).replace(/\s+/g, ' '); ok(/1 leçon terminée/.test(s) && /1 minute écoutée/.test(s), 'singulier : ' + s);
  /* courts : Retour sort */
  await at(p, '#explorer'); await cl(p, '.ray a[href="#courts"]'); for (let i = 0; i < 3; i++) await cl(p, '#snx'); await cl(p, '[data-act=back]'); await p.waitForTimeout(150); ok(await hash(p) === '#explorer', 'Courts : Retour mène à ' + await hash(p));
  /* anciennes adresses */
  await at(p, '#lecteur/v7'); ok(await hash(p) === '#lecteur-v7' && await p.$('#pl'), 'ancienne adresse : ' + await hash(p)); await at(p, '#lecteur-v25'); ok(await hash(p) === '#aujourdhui', 'vidéo retirée : ' + await hash(p));
  ok(await p.evaluate(() => !V('v25') && !IMG.v25 && !SAV.albani), 'v25 est encore là');
  /* compilations réelles */
  await at(p, '#compilations'); s = await txt(p, '#view'); ok(await p.evaluate(() => CMP.length === 6 && document.querySelectorAll('#view div.row').length === 6) && /Qu’est-ce qui annule le jeûne/.test(s) && /6 extraits/.test(s), 'compilations');
  await at(p, '#lecteur-jeune1x3-c-jeune1'); await p.evaluate(() => { finish(); }); ok(/Compilation terminée/.test(await txt(p, '.pl')) && await p.evaluate(() => S.done.jeune1 && !S.done.jeune1x3), 'fin de compilation');
  /* mini-lecteur : le bouton principal reste entièrement visible sans défiler */
  await seed(p, '#lecteur-v10'); await cl(p, '[data-act=pip]'); await at(p, '#aujourdhui'); ok(await p.evaluate(() => { const b = document.querySelector('.btn.play'), m = document.querySelector('#mini'); return !m.hidden && b.getBoundingClientRect().bottom <= m.getBoundingClientRect().top + 1; }), 'le mini-lecteur cache le bouton principal');
  await p.context().close();
  /* T-012 */
  /* 1. hors ligne sans aucun téléchargement */
  p = await neuf(); await p.evaluate(() => { ACT.offline(); }); await p.waitForTimeout(60); s = await txt(p, '#view');
  ok(/Rien de téléchargé/.test(s) && !/Tout est vu/.test(s), '1 hors ligne sans rien : ' + s);
  await cl(p, '#view .empty [data-act=offline]'); ok(await p.evaluate(() => !S.off && !!document.querySelector('.btn.play')), '1 « Revenir en ligne » ne ramène pas la leçon');
  await p.evaluate(() => { S.dl = { v5: 100 }; S.done = { v5: 1 }; ACT.offline(); }); await p.waitForTimeout(60); s = await txt(p, '#view'); ok(/Tout est vu/.test(s) && /Ce qui est dans le téléphone marche/.test(s), '1 tout vu avec téléchargement : ' + s);
  await p.context().close();
  /* 2, 6, 7. suivre un livre */
  p = await neuf(360, 740, '#livre-tawhid'); ok(/La leçon 1 sera prévue aujourd’hui\./.test(await txt(p, '[data-act=follow]')), '7 promesse avant de suivre : ' + await txt(p, '[data-act=follow]'));
  await cl(p, '[data-act=follow]'); ok(/Leçon 1 prévue aujourd’hui\./.test(await txt(p, '[data-act=follow]')) && /Leçon 1 prévue aujourd’hui\./.test(await txt(p, '#toast')), '7 promesse après : ' + await txt(p, '#toast'));
  ok(await p.evaluate(() => S.plan.t1.d === 0 && !dayDone(0) && !S.jr.length), '6 suivre sans regarder coche le jour');
  await at(p, '#aujourdhui'); ok(await p.$('.week .dn') === null && /Leçon 1 ·/.test(await txt(p, '.hero')), '7 la leçon 1 n’est pas proposée aujourd’hui');
  await at(p, '#fil'); await cl(p, '[data-t=fait]'); ok(!/Livre commencé/.test(await txt(p, '#view')), '6 « Livre commencé » sans rien regarder');
  await at(p, '#lecteur-t1'); await p.evaluate(() => { finish(); }); await at(p, '#fil'); await cl(p, '[data-t=venir]'); s = await txt(p, '#view');
  ok(/Demain[\s\S]*Leçon 2/.test(s) && !/Rien de prévu\.\n/.test(s), '2 la leçon suivante manque dans Mon fil : ' + s);
  await cl(p, '[data-t=fait]'); ok(/Livre commencé/.test(await txt(p, '#view')), '6 « Livre commencé » manque après la leçon');
  await at(p, '#aujourdhui'); ok(!/Leçon 2 ·/.test(await txt(p, '.hero')), '7 leçon 2 promise demain mais proposée aujourd’hui');
  await at(p, '#livre-tawhid'); ok(/Leçon 2 prévue demain\./.test(await txt(p, '[data-act=follow]')), '7 page du livre : ' + await txt(p, '[data-act=follow]'));
  await p.context().close();
  p = await neuf(360, 740, '#livre-tawhid'); await p.evaluate(() => { S.jr = [{ o: 0, t: 'v', id: 'v5' }]; S.done = { v5: 1 }; render(); }); await cl(p, '[data-act=follow]');
  ok(/Leçon 1 prévue demain\./.test(await txt(p, '#toast')) && /Leçon 1 prévue demain\./.test(await txt(p, '[data-act=follow]')), '7 déjà fait aujourd’hui : ' + await txt(p, '#toast'));
  await at(p, '#aujourdhui'); ok(!/Leçon 1 ·/.test(await txt(p, '.hero')), '7 leçon de demain proposée aujourd’hui'); await p.context().close();
  /* 3. retirer un dimanche, annuler */
  p = await neuf(360, 740, '#fil'); const dim = await p.evaluate(() => { const d = [1, 2, 3, 4, 5, 6, 0].find(o => dayAt(o).getDay() === 0); setPlan('v7', d); render(); return d; });
  await cl(p, '[data-act=day][data-id=v7]'); await cl(p, '[data-act=unplan]'); await cl(p, '#toast [data-act=keepBack]'); ok(await p.evaluate(d => S.plan.v7 && S.plan.v7.d === d, dim), '3 Annuler ne rend pas dimanche : ' + await p.evaluate(() => JSON.stringify(S.plan.v7)));
  /* 4. filtre Téléchargés puis prévoir */
  await cl(p, '[data-f=dl]'); await at(p, '#lecteur-v5'); await cl(p, '.acts [data-act=day]'); await cl(p, '[data-act=setDay][data-d="2"]'); await at(p, '#fil'); ok(await p.evaluate(() => S.filF === 'tout') && await p.$('#view [data-act=day][data-id=v5]') !== null, '4 la leçon prévue reste cachée par le filtre');
  /* 5. Retour du navigateur avec une feuille */
  await at(p, '#explorer'); await at(p, '#lecteur-v7'); await cl(p, '.acts [data-act=day]'); await p.goBack(); await p.waitForTimeout(150);
  ok(await hash(p) === '#lecteur-v7' && await p.evaluate(() => document.querySelector('#sheet').hidden && document.querySelector('#veil').hidden), '5 Retour avec une feuille : ' + await hash(p));
  await cl(p, '.acts [data-act=day]'); await cl(p, '#veil'); await p.waitForTimeout(100); await cl(p, '.acts [data-act=share]'); await cl(p, '[data-act=copy]'); await p.waitForTimeout(100); await p.goBack(); await p.waitForTimeout(150);
  ok(await hash(p) === '#explorer', '5 après une feuille fermée, Retour doit changer de page : ' + await hash(p)); await p.context().close();
  /* 8. vraie durée écoutée */
  p = await neuf(360, 740, '#lecteur-t1'); await p.evaluate(() => { finish(); }); await at(p, '#fil'); await cl(p, '[data-t=fait]'); s = (await txt(p, '.stat')).replace(/\s+/g, ' ');
  ok(/1 h 32 écoutées/.test(s) && !/2 heures/.test(s), '8 durée écoutée : ' + s); ok(await p.evaluate(() => dur(3599) === '1 h 00' && dur(7199) === '2 h 00' && dur(45) === '45 s'), '8 arrondis des durées'); await p.context().close();
  /* 9. très grand texte : aucun titre de Mon fil coupé à une ligne */
  for (const w of [320, 360, 390]) { p = await neuf(w, 740); await p.evaluate(() => { window.__reset('seed'); S.k = 1.3; applyLook(); }); await at(p, '#x'); await at(p, '#fil');
    for (const t of ['venir', 'dl', 'fait']) { if (t === 'fait') await cl(p, '[data-t=fait]'); else if (t === 'dl') await cl(p, '[data-f=dl]');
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
    for (const r of ['sujet-aqida', 'sujet-rappels', 'livres', 'coran', 'savants', 'compilations']) { await seed(p, '#' + r); const o = await onze(p); ok(o[0] === 11 && o[1], 'matières absentes de ' + r); }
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
  ok(/Tu as vu ce tirage\./.test(await txt(p, '.tfin')) && /Nouveau tirage/.test(await txt(p, '.tfin .btn:not(.t)')), 'fin du tirage 1'); await cl(p, '[data-act=newTir]'); ok(t1 !== await ids(), 'nouveau tirage identique'); await cl(p, '[data-act=newTir]');
  ok(/Revenir à mon plan/.test(await txt(p, '.tfin .btn:not(.t)')) && /Encore un tirage/.test(await txt(p, '.tfin .btn.t')) && !/C’est tout/.test(await txt(p, '#view')), 'après 3 tirages : ' + await txt(p, '.tfin')); for (let i = 0; i < 5; i++) await cl(p, '[data-act=newTir]'); ok((await ids()).split(',').length === 6, 'le tirage bloque après 3');
  /* pas pour moi, annuler */
  t1 = await ids(); await cl(p, '.tir [data-act=nope]'); ok((await ids()).split(',').length === 5 && /Compris\./.test(await txt(p, '#toast')), '✕ ne retire pas la carte'); await cl(p, '#toast button'); ok(t1 === await ids(), 'Annuler ne rend pas la carte');
  /* retour au tirage et au plan */
  const cible = await p.evaluate(() => { const e = document.querySelectorAll('.tir')[3]; e.querySelector('a').click(); return e.id; }); await p.waitForTimeout(120); ok(/^#lecteur-/.test(await hash(p)) && /À partir de cette leçon/.test(await txt(p, '.inf')) && await p.$('[data-act=goTir]') !== null, 'leçon du tirage sans retour');
  ok(await p.evaluate(() => { const l = [...document.querySelectorAll('.reco div.row')]; return l.length > 0 && l.length <= 5 && l.every(r => !vu(V(r.querySelector('a').getAttribute('href').slice(9).split('-')[0]))); }), 'recommandations : plus de 5, ou déjà vues');
  await cl(p, '.reco a.row'); ok(await p.$('[data-act=goTir]') !== null, 'le retour au tirage se perd de leçon en leçon'); await cl(p, '[data-act=goTir]'); await p.waitForTimeout(60);
  ok(await hash(p) === '#explorer' && await p.evaluate(i => { const r = document.getElementById(i).getBoundingClientRect(); return r.top >= 0 && r.top < 500; }, cible) && t1 === await ids(), 'Revenir au tirage : pas à la bonne carte');
  await cl(p, '.tir a'); await cl(p, '.ret [data-act=plan]'); ok(await hash(p) === '#aujourdhui', 'Revenir à mon plan'); ok(await p.evaluate(() => { location.hash = '#lecteur-v7'; return !S.src; }), 'source gardée après le plan'); await p.waitForTimeout(60);
  await seed(p, '#lecteur-v7'); for (let i = 0; i < 3; i++) { await p.evaluate(() => finish()); await cl(p, '.reco a.row'); } await p.evaluate(() => finish()); await p.waitForTimeout(40); ok(/Ton plan/.test(await txt(p, '.inf .end')) && /Reprendre mon plan/.test(await txt(p, '.inf .btn:not(.q):not(.t)')), 'après 3 recommandations, le plan n’est pas en premier');
  /* 3. séance de 10 */
  await seed(p, '#mots'); ok(/10 cartes · environ 3 min/.test(await txt(p, '.ce')) && !/retard/.test(await txt(p, '#view')), 'entrée des cartes : ' + await txt(p, '.ce')); await cl(p, '[data-act=reviser]');
  let e = await p.evaluate(() => ({ n: CS.n, neufs: CS.q.filter(x => !S.words[x.a]).length, mots: new Set(CS.q.map(x => x.a)).size, ph: document.querySelectorAll('.phr .nw').length, r: document.querySelector('.ree i').getBoundingClientRect().width, dots: document.querySelectorAll('.dots i').length })); ok(e.n === 10 && e.neufs <= 5 && e.neufs > 0 && e.mots === 10 && e.ph === 1 && e.r === 72 && e.dots === 10, 'séance : ' + JSON.stringify(e));
  ok(!/speechSynthesis|<audio|new Audio/.test(await p.content()) && /Exemple, sans son/.test(await txt(p, '.snl')), 'son : étiquette absente ou voix de synthèse');
  await cl(p, '[data-act=lent]'); ok(await p.evaluate(() => S.lent && document.querySelector('[data-act=lent]').getAttribute('aria-pressed') === 'true'), 'Lent'); await cl(p, '[data-act=boucle]'); ok(await p.evaluate(() => SN.boucle && document.querySelector('#son').dataset.st === 'joue'), 'En boucle'); await cl(p, '.btn[data-act=flip]'); ok(await p.evaluate(() => !SN.boucle && !SN.st), 'la boucle continue après le retournement');
  await cl(p, '[data-g="0"]'); ok(await p.evaluate(() => CS.q.length === 11 && CS.fait === 1 && CS.q[10].bis === 1), '« À revoir » ne revient pas une fois'); ok(/2 sur 10/.test(await txt(p, '.cb')), 'compteur');
  /* phrase fausse */
  await cl(p, '.btn[data-act=flip]'); await cl(p, '[data-act=faux]'); ok(await p.evaluate(() => document.querySelectorAll('#sheet [data-act=fauxOui]').length === 3), 'phrase fausse : 3 choix'); await cl(p, '[data-act=fauxOui][data-r="1"]'); ok(/Merci\. Cette phrase est mise de côté\./.test(await txt(p, '#toast')) && !(await p.$('.phr')) && await p.$('.motg') !== null && !(await p.$('#son')), 'phrase fausse : pas de carte mot seul');
  await cl(p, '#toast button'); ok(await p.$('.phr') !== null, 'phrase fausse : Annuler'); await cl(p, '[data-act=faux]'); await cl(p, '[data-act=fauxOui]');
  await p.evaluate(() => { let n = 0; while (CS.i < CS.q.length && n++ < 40) { ACT.flip(); ACT.grade({ g: 1 }); } }); s = await txt(p, '#view'); ok(/C’est fait\./.test(s) && /10 cartes · \d+ mots? nouveaux?/.test(s) && /Terminer/.test(await txt(p, '.btn:not(.t)')) && /Encore 5/.test(s) && await p.$('.week .td.dn') !== null, 'fin de séance : ' + s);
  await cl(p, '[data-act=encore]'); ok(await p.evaluate(() => CS.n === 5 && CS.i === 0), 'Encore 5'); await p.evaluate(() => { while (CS.i < CS.q.length) { ACT.flip(); ACT.grade({ g: 1 }); } }); e = await p.evaluate(() => [S.nv.n, S.nvMax, S.jr.filter(x => x.o === 0 && x.t === 'w').map(x => x.id).join()]); ok(e[0] <= 15 && e[2] === '15', 'mots nouveaux du jour : ' + e);
  let tours = 0; while (await p.$('[data-act=encore]') && tours++ < 6) { await cl(p, '[data-act=encore]'); await p.evaluate(() => { while (CS.i < CS.q.length) { ACT.flip(); ACT.grade({ g: 1 }); } }); } ok(tours === 7 && await p.evaluate(() => S.nv.n === 15 && S.nvMax === 10 && CS.n === 5 && CS.lib) && /Encore 5/.test(await txt(p, '#view')) && /5 cartes relues/.test(await txt(p, '#view')), 'C « Encore 5 » s’arrête, ou dépasse 15 mots nouveaux'); const co = await p.evaluate(() => JSON.stringify(Object.entries(S.words).map(x => [x[0], x[1].st, x[1].n]))); await cl(p, '[data-act=encore]'); ok(/relecture/.test(await txt(p, '.cb')), 'C relecture pas dite'); await p.evaluate(() => { let n = 0; while (CS.i < CS.q.length && n++ < 20) { ACT.flip(); ACT.grade({ g: 0 }); } }); ok(co === await p.evaluate(() => JSON.stringify(Object.entries(S.words).map(x => [x[0], x[1].st, x[1].n]))), 'C la relecture libre change la mémoire'); await cl(p, '[data-act=finCards]'); ok(await hash(p) === '#mots' && /Encore 5/.test(await txt(p, '.ce .btn')) && !/Tout est vu/.test(await txt(p, '#view')), 'C après la séance'); await at(p, '#cartes'); ok(await p.evaluate(() => CS.n === 5), 'C séance vide');
  ok(await p.evaluate(() => { window.__reset('seed'); S.words = {}; TOUS.slice(0, 12).forEach(a => S.words[a] = { ...base(a), st: 'keep', n: 1, vu: 1 }); return pile(10).every(a => S.words[a]); }), 'des mots nouveaux alors que 10 cartes attendent');
  /* réglages de la carte, trois cas de son */
  await seed(p, '#cartes'); await cl(p, '[data-act=carteRegl]'); await cl(p, '#sheet [data-k=ph]'); ok(await p.evaluate(() => document.querySelector('.son.gr .ree i').getBoundingClientRect().width === 96 && !document.querySelector('.phr')), 'phrase éteinte'); await cl(p, '#sheet [data-k=son]'); ok(/Il faut le son ou la phrase/.test(await txt(p, '#toast')) && await p.evaluate(() => S.cv.ph === 1 && S.cv.son === 0), 'son et phrase éteints ensemble'); await cl(p, '#sheet [data-k=son]');
  await cl(p, '#sheet [data-act=cas][data-v=net]'); ok(/depuis la vidéo/.test(await txt(p, '.snl')) && await p.$('.cimg.net') !== null, 'son par la vidéo'); await p.evaluate(() => { closeSheet(); ACT.offline(); }); await p.waitForTimeout(40); ok(/Pas de son sans Internet\./.test(await txt(p, '#view')) && !(await p.$('[data-act=lent]')) && await p.$('.phr') !== null, 'sans son : carte incomplète');
  /* glisser */
  await seed(p, '#cartes'); const gl = (dx, dy, sel) => p.evaluate(([dx, dy, sel]) => { const e = document.querySelector(sel), t = (x, y) => new Touch({ identifier: 1, target: e, clientX: x, clientY: y }), f = (n, x, y) => e.dispatchEvent(new TouchEvent(n, { bubbles: true, touches: n === 'touchend' ? [] : [t(x, y)], changedTouches: [t(x, y)] })); f('touchstart', 200, 300); f('touchmove', 200 + dx, 300 + dy); f('touchend', 200 + dx, 300 + dy); }, [dx, dy, sel]);
  await gl(0, -120, '.cc'); ok(await p.evaluate(() => CS.flip), 'glisser vers le haut'); await gl(130, 5, '.cc'); ok(await p.evaluate(() => CS.i === 1 && CS.q.length === 10), 'glisser à droite = je sais'); await gl(0, -120, '.cc'); await gl(-130, 5, '.cc'); ok(await p.evaluate(() => CS.i === 2 && CS.q.length === 11), 'glisser à gauche = à revoir');
  await seed(p, '#mots'); const av = await p.evaluate(() => Object.values(S.words).filter(x => x.st === 'keep').length); await gl(130, 0, '.wrow[data-st=keep]'); ok(await p.evaluate(a => Object.values(S.words).filter(x => x.st === 'keep').length === a - 1, av), 'glisser un mot = connu');
  /* phrases : vocalisées, sens complet, un seul mot souligné */
  e = await p.evaluate(() => SUB.flatMap(l => l.w).filter(w => w.length !== 4 || !/[\u064b-\u0652\u0670]/.test(w[0]) || !w[1] || !w[3]).map(w => w[0])); ok(!e.length, 'mots non vocalisés : ' + e);
  /* 4. preuves et sources : mot pour mot */
  for (const [id, f] of [['ibnbaz', 'S005.json'], ['sfawzan', 'S034.json']]) { const pth = [path.join(__dirname, f), path.join(__dirname, 'src', f)].find(x => require('fs').existsSync(x)); if (!pth) { fails.push('[cas] fiche introuvable : ' + f); continue; } const F = JSON.parse(require('fs').readFileSync(pth, 'utf8'));
    await seed(p, '#savant-' + id); const page1 = await p.evaluate(() => document.querySelector('#view').textContent); ok(F.points.every(x => page1.includes(x.text)) && page1.includes('Toutes les sources · ' + F.proofs.length) && /Vérifié par le projet Savants/.test(page1), 'savant ' + id);
    ok(await p.evaluate(() => document.querySelectorAll('#view .btn:not(.q):not(.t)').length) === 1, 'savant : plus d’un bouton plein');
    await cl(p, '.pts a'); ok(await p.evaluate(() => document.querySelectorAll('.prv').length) === F.points[0].proofs.length, 'un point n’ouvre pas sa source');
    await at(p, '#sources-' + id); const src = await p.evaluate(() => [...document.querySelectorAll('.prv')].map(e => ({ t: e.textContent, u: e.querySelector('a').getAttribute('href'), x: e.querySelector('a').target }))); ok(src.length === F.proofs.length && F.proofs.every((q, i) => src[i].u === q.url && src[i].x === '_blank' && [q.quote_fr, q.by, q.source, q.page, q.date].every(z => src[i].t.includes(z)) && src[i].t.includes(q.quote_ar.split('\n')[0])), 'sources recopiées : ' + id);
    await at(p, '#bio-' + id); const bio = await p.evaluate(() => [...document.querySelectorAll('.lire p')].map(e => e.textContent)); ok(JSON.stringify(bio) === JSON.stringify(F.bio.fr.map(b => b.text)), 'biographie recopiée : ' + id);
    await at(p, '#sources-' + id); await p.evaluate(() => ACT.offline()); await p.waitForTimeout(40); ok(/Le lien demande Internet/.test(await txt(p, '#view')) && !(await p.$('.prv a')), 'source hors ligne'); }
  await seed(p, '#explorer'); await cl(p, '.ray a[href="#savants"]'); ok(await p.evaluate(() => [...document.querySelectorAll('#view .list a')].slice(0, 2).map(a => a.getAttribute('href')).sort().join() === '#savant-ibnbaz,#savant-sfawzan'), 'savants vérifiés pas en premier');
  await p.context().close();
  /* 5. jour hégirien */
  const jour = async (iso) => { const c = await b.newContext({ viewport: { width: 360, height: 740 }, reducedMotion: 'reduce' }), q = await c.newPage(); await q.addInitScript(d => { window.__freeze = true; window.__now = d; }, iso); await q.goto(FILE); await q.evaluate(() => { window.__reset('seed'); }); await at(q, '#x'); await at(q, '#aujourdhui'); return q; };
  p = await jour('2026-12-24T20:00:00'); ok(/15 Rajab 1448/.test(await txt(p, '.hj')) && /Jours blancs · aujourd’hui/.test(await txt(p, '.evc')), '24/12/2026 : ' + await txt(p, '.hj')); ok(await vue(p, '.btn.play'), 'la carte de l’événement cache le bouton du jour');
  await cl(p, '[data-act=hijri]'); await cl(p, '#sheet [data-v="1"]'); ok(/16 Rajab 1448/.test(await txt(p, '.hj')) && !(await p.$('.evc,.evp')), '+ 1 jour'); await cl(p, '#sheet [data-v="-1"]'); ok(/14 Rajab 1448/.test(await txt(p, '.hj')) && /Jours blancs · aujourd’hui/.test(await txt(p, '#view')), '− 1 jour'); ok(await p.evaluate(() => { S.hij = { d: 1, mo: '1448-6' }; return decal() === 0; }), 'le décalage reste après le mois'); await cl(p, '#sheet [data-v="0"]'); ok(/15 Rajab 1448/.test(await txt(p, '.hj')), 'Calcul'); await p.evaluate(() => closeSheet());
  await cl(p, '.evc [data-act=evNon]'); ok(await p.$('.evc') === null && await p.$('.evp') !== null, '✕ ne laisse pas la puce'); await cl(p, '.evp'); await cl(p, '.evc .lien'); await p.evaluate(() => finish()); await p.waitForTimeout(40); ok(/Jours blancs/.test(await txt(p, '.inf h2')), 'fin de vidéo sans bloc de l’événement'); await p.evaluate(() => { save(); }); await at(p, '#aujourdhui'); await p.reload(); await p.waitForTimeout(80); ok(await p.$('.evc') === null && await p.$('.evp') !== null, '2e ouverture du jour : la carte revient'); await p.context().close();
  for (const [d, h, x] of [['2027-01-29', '21 Cha’bân 1448', /Ramadan · dans environ 10 jours/], ['2027-02-08', '1er Ramadan 1448', /Ramadan · aujourd’hui/], ['2027-02-20', '13 Ramadan 1448', /Ramadan · aujourd’hui/], ['2026-12-19', '10 Rajab 1448', /Jours blancs · dans 3 jours/], ['2026-12-18', '9 Rajab 1448', /Vendredi/], ['2027-05-19', '13 Dhoul-Hijja 1448', /Tachriq/], ['2027-05-20', '14 Dhoul-Hijja 1448', /Jours blancs/], ['2027-03-09', '1er Chawwâl 1448', /Aïd al-Fitr/]]) { p = await jour(d + 'T12:00:00'); ok((await txt(p, '.hj')).includes(h) && x.test(await txt(p, '.evc,.evp')), `${d} : ` + await txt(p, '.hj') + ' / ' + await txt(p, '.evc,.evp')); await p.context().close(); }
  p = await page(360, 740); await seed(p, '#reglages'); await cl(p, '[data-act=ramadan]'); await at(p, '#aujourdhui'); ok(/Ramadan · dans environ 10 jours/.test(await txt(p, '#view')), 'essai Ramadan'); await at(p, '#reglages'); await cl(p, '[data-act=ramadan]'); await cl(p, '[data-act=matin]'); ok(await hash(p) === '#aujourdhui' && await p.evaluate(() => S.evO), 'essai première ouverture');
  /* 6. trois pas : regarder, les mots de cette leçon, c'est fait */
  await seed(p, '#lecteur-v7'); await p.evaluate(() => finish()); await p.waitForTimeout(40); ok(/5 mots de cette leçon · 1 min/.test(await txt(p, '.end.mots')), 'mots de la leçon'); await cl(p, '.end.mots a.btn'); ok(await hash(p) === '#cartes-v7' && await p.evaluate(() => CS.n === 10), 'cartes de la leçon'); await p.evaluate(() => { while (CS.i < CS.q.length) { ACT.flip(); ACT.grade({ g: 1 }); } }); await cl(p, '[data-act=finCards]'); ok(await hash(p) === '#aujourdhui' && await p.evaluate(() => document.querySelectorAll('.pas .fa').length === 3), 'trois pas');
  await p.context().close();
  /* 7. un seul bouton plein, rien ne déborde, à 200 % aussi */
  for (const [w, h, k] of [[360, 740, 1], [360, 740, 2], [320, 640, 1], [768, 1024, 1], [1280, 900, 1]]) { p = await page(w, h); for (const off of [0, 1]) for (const r of ['aujourdhui', 'explorer', 'mots', 'cartes', 'savant-ibnbaz', 'savant-uthaymin', 'sources-ibnbaz', 'bio-sfawzan', 'savants', 'sujet-aqida', 'reglages', 'fil', 'lecteur-v7', 'livre-tawhid']) { await p.evaluate(([k, off]) => { window.__reset('seed'); S.k = k; S.off = !!off; applyLook(); }, [k, off]); await at(p, '#x'); await at(p, '#' + r); if (r === 'lecteur-v7' && !off) { await p.evaluate(() => finish()); await p.waitForTimeout(30); }
      const z = await p.evaluate(() => { const v = document.querySelector('#view'), pw = document.querySelector('#phone').getBoundingClientRect(), o = []; if (v.scrollWidth > v.clientWidth + 1) o.push('déborde'); const n = [...v.querySelectorAll('.btn:not(.q):not(.t):not(.gris)')].length; if (n > 1) o.push(n + ' boutons pleins'); for (const e of v.querySelectorAll('button,a[href]')) { if (e.closest('.chips:not(.wrap),.hs,[hidden]')) continue; const r = e.getBoundingClientRect(); if (r.width && (r.right > pw.right + 1 || r.left < pw.left - 1)) o.push('bouton hors écran : ' + e.textContent.slice(0, 20)); } return o; }); ok(!z.length, `${r} ${w}x${h} ×${k}${off ? ' hors ligne' : ''} : ` + z); } await p.context().close(); }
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
  const tirets = () => p.evaluate(() => { const d = [...document.querySelectorAll('.cb .dots i')], c = getComputedStyle(document.documentElement), h = v => { const x = document.createElement('i'); x.style.color = c.getPropertyValue(v); document.body.append(x); const r = getComputedStyle(x).color; x.remove(); return r; }, am = h('--am'), tx = h('--tx'); return { t: new Set(d.map(e => { const r = e.getBoundingClientRect(); return r.width.toFixed(1) + 'x' + r.height.toFixed(1); })).size, s: d.map(e => { const b = getComputedStyle(e).backgroundColor; return b === am ? 'c' : b === tx ? 'f' : '-'; }).join('') }; });
  await seed(p, '#cartes'); let ti = await tirets(); ok(ti.t === 1 && ti.s === 'c---------', 'D tirets au départ : ' + JSON.stringify(ti)); await p.evaluate(() => { for (let i = 0; i < 4; i++) { ACT.flip(); ACT.grade({ g: i ? 1 : 0 }); } }); ti = await tirets(); ok(ti.t === 1 && ti.s === 'ffffc-----', 'D tirets à la 5e : ' + JSON.stringify(ti)); await p.evaluate(() => { while (!CS.q[CS.i].bis) { ACT.flip(); ACT.grade({ g: 1 }); } }); ti = await tirets(); ok(ti.s === 'cfffffffff', 'D tirets, carte qui revient : ' + JSON.stringify(ti));
  /* E. un bouton Fermer */
  for (const [h, js] of [['#cartes', 'ACT.carteRegl()'], ['#aujourdhui', 'ACT.hijri()'], ['#explorer', 'ACT.affiner()']]) for (const [w, hh, k] of [[360, 740, 1], [320, 640, 1.3], [360, 740, 2]]) { const q = await page(w, hh); await q.evaluate(k => { window.__reset('seed'); S.k = k; applyLook(); }, k); await at(q, '#x'); await at(q, h); await q.evaluate(js + ';0'); const v = await q.evaluate(() => { const e = document.querySelector('#sheet .colle .btn'), r = e && e.getBoundingClientRect(); return !!e && e.innerText.trim() === 'Fermer' && r.bottom <= innerHeight && r.top > 0; }); ok(v, `E pas de bouton Fermer visible (${js}, ${w}, ×${k})`); if (v) await cl(q, '#sheet .colle .btn'); ok(await q.evaluate(() => document.querySelector('#sheet').hidden), 'E Fermer ne ferme pas'); await q.context().close(); }
  /* F. le message ne coupe ni la date ni un bouton */
  const coupe = q => q.evaluate(() => { const v = document.querySelector('#view').getBoundingClientRect(), o = [], d = document.querySelector('.hj'); if (d) { const r = d.getBoundingClientRect(); if (r.top < v.top - 1 && r.bottom > v.top + 1) o.push('date coupée'); if (document.querySelector('#view').scrollTop === 0 && r.top < v.top) o.push('date'); }
    for (const e of document.querySelectorAll('#view button,#view .btn,#view .chip,#view .lien')) { const r = e.getBoundingClientRect(); if (r.height && r.height < 90 && r.top < v.bottom - 1 && r.bottom > v.bottom + 1) o.push('bouton coupé : ' + (e.getAttribute('aria-label') || e.textContent.trim().slice(0, 24))); } return o; });
  for (const [w, h] of [[360, 740], [390, 844], [320, 640], [412, 915]]) for (const js of ["0", "S.evO=false;render()", "ACT.ramadan()", "S.evO=false;render();ACT.evVoir()", "S.mini='v10';render()"]) for (const h2 of ['#aujourdhui', '#explorer', '#mots', '#cartes', '#cartes ACT.flip()', '#lecteur-v7', '#savant-ibnbaz', '#livre-tawhid', '#reglages']) { if (js !== '0' && h2 !== '#aujourdhui') continue; const [ha, act] = h2.split(' '), q = await page(w, h); await seed(q, ha); if (act) await q.evaluate(act + ';0'); await q.evaluate(js + ';0'); await q.waitForTimeout(30); await q.evaluate(() => { document.querySelector('#toast').hidden = true; }); await q.waitForTimeout(30); const a0 = await q.evaluate(() => { const i = document.querySelector('.hero .th.big,.cc .cimg'); return [document.querySelector('#view').scrollTop, i && i.getBoundingClientRect().height]; }), bv = await vue(q, '.btn.play');
    await q.evaluate(() => toast('Gardé pour plus tard. La date dépend de l’annonce officielle.', 'Choisir un jour', 'day', { id: 'v5' })); await q.waitForTimeout(50); const c = await coupe(q); ok(!c.length && (!bv || await vue(q, '.btn.play')), `F ${h2} ${w}x${h} (${js}) : ` + c + (bv ? ' ' + await vue(q, '.btn.play') : '')); if (ha === '#aujourdhui' && w === 360 && js === '0') ok(await q.evaluate(() => !!document.querySelector('.hero .who').getBoundingClientRect().height), 'F le savant s’efface sans besoin'); if (ha === '#aujourdhui') ok(await q.evaluate(() => document.querySelector('#view').scrollTop === 0), `F la date monte (${w}x${h}, ${js})`);
    await q.evaluate(() => { document.querySelector('#toast').hidden = true; }); await q.waitForTimeout(30); if (h2 !== '#livre-tawhid') ok(JSON.stringify(a0) === JSON.stringify(await q.evaluate(() => { const i = document.querySelector('.hero .th.big,.cc .cimg'); return [document.querySelector('#view').scrollTop, i && i.getBoundingClientRect().height]; })), `F l’écran ne reprend pas sa place (${h2}, ${w})`); await q.context().close(); }
  /* G. une seule mention « Exemple » */
  for (const js of ['0', 'ACT.flip()', "S.son='net';render()", "S.son='rien';render()", "S.son='rien';ACT.flip()", 'S.cv.im=0;render()', 'S.cv.son=0;render()', 'ACT.reecoute()', 'ACT.boucle()', 'S.faux[CS.q[0].a]=1;render()']) { await seed(p, '#cartes'); await p.evaluate(js + ';0'); const c = await txt(p, '#view'); ok((c.match(/Exemple/g) || []).length === 1 && (c.match(/sans son/gi) || []).length <= 1, `G mentions « Exemple » (${js}) : ` + c.replace(/\s+/g, ' ').slice(0, 200)); }
  /* H. sources de la biographie */
  for (const [id, f] of [['ibnbaz', 'S005.json'], ['sfawzan', 'S034.json']]) { const pth = [path.join(__dirname, f), path.join(__dirname, 'src', f)].find(x => require('fs').existsSync(x)); if (!pth) continue; const F = JSON.parse(require('fs').readFileSync(pth, 'utf8')); await seed(p, '#bio-' + id);
    const g = await p.evaluate(() => [...document.querySelectorAll('.srg')].map(e => ({ t: e.querySelector('.ar,.adr').textContent, nom: !!e.querySelector('.ar'), l: [...e.querySelectorAll('a')].map(a => a.getAttribute('href') + '|' + a.textContent) }))), veut = new Set(F.bio.fr.flatMap(b => b.sources).map(x => x.url + '|' + x.page));
    ok(JSON.stringify([...new Set(g.flatMap(x => x.l))].sort()) === JSON.stringify([...veut].sort()), 'H liens ou pages perdus : ' + id); for (const x of g) ok(x.nom ? F.proofs.some(q => q.source.split(' — ')[0] === x.t) : decodeURIComponent(x.l[0].split('|')[0]).includes(x.t), 'H source inventée : ' + x.t); ok(g.some(x => x.nom) && g.some(x => !x.nom), 'H noms et adresses : ' + id); }
  /* I. matières vivantes */
  await p.evaluate(() => { window.__reset(''); S.first = false; S.asked = true; }); await at(p, '#x'); await at(p, '#explorer'); const d1 = await p.evaluate(() => [...document.querySelectorAll('.tir')].map(e => e.id).join()); await at(p, '#lecteur-t1'); await p.evaluate(() => finish()); await at(p, '#explorer'); ok(d1 === await p.evaluate(() => [...document.querySelectorAll('.tir')].map(e => e.id).join()), 'I le tirage en cours a changé');
  await cl(p, '[data-act=newTir]'); ok(/Tu as regardé la Croyance/.test(await txt(p, '.tir .why')) && await p.evaluate(() => { const c = [...document.querySelectorAll('.tir')].find(e => /Tu as regardé la Croyance/.test(e.textContent)); return V(c.id.slice(2)).m === 'aqida'; }), 'I le tirage suivant ignore la leçon vue : ' + await txt(p, '.tir .why'));
  await cl(p, '.mbar [data-m=aqida]'); ok(/ 1 vue$/.test((await txt(p, '.etat .ln')).trim()), 'I ligne d’état : ' + await txt(p, '.etat')); await at(p, '#sujet-aqida'); ok(/1 vue/.test(await txt(p, '.etl')) && /Déjà vu[\s\S]*Leçon 1/.test(await txt(p, '#view')), 'I page de la matière'); await at(p, '#lecteur-jeune1x1'); await p.evaluate(() => finish()); await at(p, '#sujet-fiqh'); ok(/1 vue/.test(await txt(p, '.etl')), 'I un extrait vu ne compte pas'); await seed(p, '#explorer'); ok(/Tu as regardé le Comportement/.test(await p.evaluate(() => tirage(null, true).l.map(x => x.w).join('|'))), 'I dernière leçon vue après 3 semaines');
  /* J. sous une vidéo */
  for (const m of ['', 'seed']) { await p.evaluate(m => { window.__reset(m); S.first = false; }, m); await at(p, '#x'); const e = await p.evaluate(() => { const o = [], ram = /ramadan|tar[âa]w[îi]h|hajj/i; for (const v of [...VID, ...SEG]) { if (v.k === 'r') continue; const s = suite(v), l = [s.next, s.autre, ...s.loin, ...s.comp].filter(Boolean), res = [...VID, ...SEG].some(x => x.id !== v.id && x.m === v.m && x.s !== v.s && !vu(x) && !(x.b && x.n > 1) && !horsSaison(x)); if (l.length > 5 || new Set(l.map(x => x.id)).size !== l.length) o.push(v.id + ' ' + l.length + ' lignes'); if (res && !l.some(x => x.m === v.m && x.s !== v.s)) o.push(v.id + ' sans autre savant'); if (s.autre && (s.autre.m !== v.m || s.autre.s === v.s)) o.push(v.id + ' autre faux'); if (v.m === 'aqida' && l.some(x => ram.test(x.fr))) o.push(v.id + ' Ramadan'); } return o; }); ok(!e.length, `J suites (${m || 'premier jour'}) : ` + e); }
  await p.evaluate(() => { window.__reset(''); S.first = false; }); await at(p, '#x'); await at(p, '#lecteur-v18'); ok(/Un autre savant, même sujet/.test(await txt(p, '.reco')), 'J pas d’autre savant'); ok(await p.evaluate(() => { S.essai = 'ramadan'; fixeNow(); const r = !horsSaison(V('v2')); S.essai = null; fixeNow(); return r && horsSaison(V('v2')); }), 'J saison');
  for (const [w, h] of [[360, 740], [320, 640], [390, 844]]) for (const id of ['v7', 't1', 'v18', 'e95']) { const q = await page(w, h); await seed(q, '#lecteur-' + id); await q.evaluate(id => { S.src = { t: id, m: null }; finish(); }, id); await q.waitForTimeout(40); ok(await vue(q, '[data-act=goTir]') && await q.evaluate(() => document.querySelector('#view').scrollTop === 0 && document.querySelectorAll('[data-act=goTir]').length === 1), `J « Revenir au tirage » pas visible (${id}, ${w}x${h})`); await q.context().close(); }
  /* K. dos de la carte : au moins 85 % de la hauteur de l'image, cadrée en haut */
  for (const w of [320, 360, 390, 412]) { const q = await page(w, 740); await seed(q, '#cartes'); await q.evaluate(() => ACT.flip()); const c = await q.evaluate(() => { const e = document.querySelector('.cimg'), r = e.getBoundingClientRect(); return [r.height / Math.max(r.height, r.width * 9 / 16), parseFloat(getComputedStyle(e).backgroundPositionY)]; }); ok(c[0] >= .85 && c[1] <= 20, `K image du dos coupée (${w}) : ` + c); await q.context().close(); }
  /* L. titres longs et carte d'événement */
  for (const w of [360, 320]) { const q = await page(w, 740); await seed(q, '#explorer'); for (const id of ['e95', 'e177', 'e56']) { const c = await q.evaluate(id => { document.querySelector('#exb').innerHTML = tirCard(V(id), 'Au hasard') + list([V(id)]); return [...document.querySelectorAll('#exb b.t2')].map(e => e.scrollHeight > e.clientHeight + 2); }, id); ok(!c[0] && !c[1], `L titre ${id} coupé (${w}) : ` + c); await at(q, '#lecteur-' + id); ok(await q.evaluate(() => { const e = document.querySelector('.inf .t1'); return e.scrollHeight <= e.clientHeight + 2 && e.scrollWidth <= e.clientWidth + 1; }), 'L titre du lecteur ' + id); await at(q, '#explorer'); }
    for (const js of ['0', 'ACT.ramadan()']) { await seed(q, '#aujourdhui'); await q.evaluate(js + ';0'); await q.evaluate(() => { S.evO = true; S.mini = null; document.querySelector('#toast').hidden = true; render(); }); if (!(await q.$('.evc'))) continue; const c = await q.evaluate(() => { const e = document.querySelector('.evc .t2'); return [e.scrollWidth <= e.clientWidth + 1 && e.scrollHeight <= e.clientHeight + 2 && getComputedStyle(e).whiteSpace, Math.round(e.getBoundingClientRect().height / 20)]; }); ok(c[0] === 'normal' && c[1] <= (w === 360 ? 2 : 3), 'L titre de l’événement : ' + c); if (w === 360) ok(await vue(q, '.btn.play'), 'L l’événement pousse le bouton du jour'); } await q.context().close(); }
  /* M. compte à rebours : seulement la suite d'un livre, 8 s, annulable */
  const fini = async id => { await p.evaluate(() => { window.__reset(''); S.first = false; }); await at(p, '#x'); await at(p, '#lecteur-' + id); await p.evaluate(() => finish()); await p.waitForTimeout(40); return txt(p, '.pl .msg'); };
  ok(/Leçon 2 dans 8 s/.test(await fini('t1')), 'M pas de compte à rebours dans un livre'); await cl(p, '[data-act=cdNon]'); ok(/Revoir/.test(await txt(p, '.pl .msg')) && await p.evaluate(() => !CD), 'M Annuler');
  await fini('t1'); await p.evaluate(() => { for (let i = 0; i < 7; i++) cdTic(); }); ok(await hash(p) === '#lecteur-t1' && /dans 1 s/.test(await txt(p, '.pl .msg')), 'M 7 s'); await p.evaluate(() => cdTic()); await p.waitForTimeout(80); ok(await hash(p) === '#lecteur-t2' && await p.evaluate(() => P.playing && !CD), 'M la leçon 2 ne part pas');
  await fini('t1'); await cl(p, '[data-act=cdOui]'); ok(await hash(p) === '#lecteur-t2', 'M Maintenant'); await fini('t1'); await cl(p, '.acts [data-act=share]'); ok(await p.evaluate(() => !CD && !/dans/.test(document.querySelector('.msg').innerText)), 'M un autre bouton doit arrêter le compte'); await p.evaluate(() => closeSheet()); await fini('t1'); await p.evaluate(() => dispatchEvent(new Event('wheel'))); ok(await p.evaluate(() => !CD), 'M défiler doit arrêter le compte'); await fini('t1'); await at(p, '#aujourdhui'); ok(await p.evaluate(() => !CD), 'M le compte continue ailleurs');
  for (const id of ['v5', 'v7', 't2', 't47', 'jeune1x1']) ok(!/dans \d+ s/.test(await fini(id)), 'M compte à rebours hors suite de livre : ' + id);
  await p.context().close();
  /* 200 % : le fond de fin de leçon couvre toute la vidéo */
  p = await page(360, 740); for (const id of ['v18', 't1']) { await seed(p, '#lecteur-' + id); await p.evaluate(() => { S.k = 2; applyLook(); finish(); }); ok(await p.evaluate(() => { const a = document.querySelector('.pl').getBoundingClientRect(), m = document.querySelector('.pl .msg'), b = m.getBoundingClientRect(); return Math.abs(a.bottom - b.bottom) < 1.5 && m.scrollHeight <= m.clientHeight + 1; }), 'fin de leçon à 200 % : ' + id); } await p.context().close();
  /* M en vrai temps */
  p = await page(360, 740); await p.evaluate(() => { window.__reset(''); S.first = false; window.__freeze = false; }); await at(p, '#x'); await at(p, '#lecteur-t1'); await p.evaluate(() => finish()); await p.waitForTimeout(3500); ok(/dans [456] s/.test(await txt(p, '.pl .msg')), 'M le compte n’avance pas'); await p.waitForTimeout(5600); ok(await hash(p) === '#lecteur-t2', 'M pas parti après 8 s'); await p.context().close();
}
