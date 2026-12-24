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
  'lecteur-v7', 'lecteur-v8', 'lecteur-v18', 'lecteur-t2', 'lecteur-v6-refus', 'lecteur-arabe1x1-c-arabe1', 'lecteur-priere1x6-c-priere1', 'savant-ibnbaz', 'cartes'];
const SIZES = [[360, 740], [390, 844], [320, 640]];
/* variantes d'un écran : un script joué après l'arrivée */
const EXTRA = {
  'explorer': [null, "document.querySelector('[data-k=v]').click()",
    "(()=>{const q=document.querySelector('#q');q.value='zzzz';q.dispatchEvent(new Event('input',{bubbles:true}))})()"],
  'lecteur-v7': [null, "document.querySelector('[data-act=word][data-k=\"1\"]').click()"],
  'fil': [null, "document.querySelector('[data-t=fait]').click()", "document.querySelector('[data-f=livres]').click()", "document.querySelector('[data-f=dl]').click()"],
  'cartes': [null, "document.querySelector('[data-act=flip]')&&document.querySelector('[data-act=flip]').click()"]
};
const SEL = '#phone a[href]:not([aria-current]),#phone button:not([disabled])'; /* l'onglet de l'écran où l'on est déjà n'a rien à changer */
const SHEET = '#sheet button,#sheet a[href]';
const fails = []; let clicks = 0;

(async () => {
  const b = await chromium.launch();
  const jobs = []; for (const [w, h] of SIZES) for (const mode of (w === 320 ? ['seed'] : ['first', 'seed'])) jobs.push([w, h, mode]);
  jobs.push([360, 740, 'seed', 1.3]); /* très grand texte */
  await Promise.all(jobs.map(async ([w, h, mode, K]) => {
    const ctx = await b.newContext({ viewport: { width: w, height: h }, reducedMotion: 'reduce' });
    const p = await ctx.newPage(); const tag = `[${w}x${h} ${mode === 'seed' ? 'après 3 semaines' : 'premier jour'}${K ? ' texte x' + K : ''}]`;
    p.on('pageerror', e => fails.push(`${tag} erreur JS : ${e.message}`));
    p.on('console', m => { if (m.type() === 'error') fails.push(`${tag} console : ${m.text()}`); });
    p.on('request', r => { const u = r.url(); if (!u.startsWith('file:') && !u.startsWith('data:')) fails.push(`${tag} appel réseau : ${u}`); });
    await p.addInitScript(() => { window.__freeze = true; });
    await p.goto(FILE);
    const go = async (r, extra) => {
      await p.evaluate(([m, r, K]) => { window.__reset(m === 'seed' ? 'seed' : ''); if (K) document.documentElement.style.setProperty('--k', K); history.replaceState(null, '', '#x'); location.hash = '#' + r; }, [mode, r, K]);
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
        for (const l of ph.querySelectorAll('a[href]')) if (/[^#A-Za-z0-9-]/.test(l.getAttribute('href'))) out.push('lien non simple : ' + l.getAttribute('href'));
        return [...new Set(out)];
      });
      for (const x of r) fails.push(`${tag} ${where} : ${x}`);
    };
    const count = sel => p.evaluate(sel => {
      window.__els = [...document.querySelectorAll(sel)].filter(e => { if (e.closest('[hidden]')) return false; /* déjà choisi, ou lien vers l'écran où l'on est : rien à changer */ if (e.matches('.seg button.on,[data-act=filF].on') || e.getAttribute('href') === location.hash) return false; const r = e.getBoundingClientRect(); return r.width > 0 && r.height > 0 && getComputedStyle(e).visibility !== 'hidden'; });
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
    await p.waitForSelector('.end', { timeout: 20000 }).catch(() => fails.push(`${tag} la leçon ne se termine pas`));
    if (!(await p.$('.end .btn'))) fails.push(`${tag} fin de leçon : pas de « La suite »`);
    const dup = await p.evaluate(() => { const h = [...document.querySelectorAll('.inf div.row > a.row')].map(a => a.getAttribute('href')); return h.length - new Set(h).size; });
    if (dup) fails.push(`${tag} doublon dans les suggestions de fin`);
    await p.evaluate(() => { window.__freeze = true; }); await check('fin de leçon');
    await ctx.close();
  }));
  await cas(b);
  await b.close();
  const u = [...new Set(fails)];
  console.log(clicks + ' clics. ' + (u.length ? u.length + ' défaut(s) :\n' + u.join('\n') : 'Aucun défaut.'));
  process.exit(u.length ? 1 : 0);
})();

/* ---------- cas trouvés par un testeur : chacun garde son contrôle ---------- */
async function cas(b) {
  const page = async (w, h) => { const c = await b.newContext({ viewport: { width: w, height: h }, reducedMotion: 'reduce' }); const p = await c.newPage(); p.on('pageerror', e => fails.push('[cas] erreur JS : ' + e.message));
    await p.addInitScript(() => { window.__freeze = true; }); await p.goto(FILE); await p.waitForTimeout(80); return p; };
  const ok = (v, m) => { if (!v) fails.push('[cas] ' + m); };
  const at = (p, h) => p.evaluate(h => { location.hash = h; }, h).then(() => p.waitForTimeout(90));
  const cl = (p, s) => p.evaluate(s => { const e = document.querySelector(s); if (!e) throw Error('absent : ' + s); e.click(); }, s).then(() => p.waitForTimeout(90));
  const txt = (p, s) => p.evaluate(s => [...document.querySelectorAll(s)].filter(e => !e.closest('[hidden]')).map(e => e.innerText).join('|'), s);
  const hash = p => p.evaluate(() => location.hash);
  const seed = async (p, h) => { await p.evaluate(() => { window.__reset('seed'); }); await at(p, '#x'); await at(p, h); };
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
  await at(p, '#lecteur-v7'); await p.evaluate(() => { ACT.word({ i: 0, k: 1 }); }); let s = await txt(p, '#sheet');
  ok(/nous lisons/.test(s) && /vient de/.test(s) && /il a lu/.test(s) && !/we read|forme simple/.test(s), 'feuille du mot : ' + s);
  await cl(p, '[data-act=keepWord]'); await at(p, '#cartes'); ok(/نقرأ/.test(await txt(p, '.fc .w')), 'la carte ne montre pas la forme gardée'); await cl(p, '[data-act=flip]'); ok(/nous lisons[\s\S]*il a lu/.test(await txt(p, '.fc')), 'carte : sens faux');
  /* cartes finies */
  await cl(p, '[data-g="1"]'); await cl(p, '[data-act=closeCards]'); s = await txt(p, '#view'); ok(/C’est tout pour ce soir/.test(s) && !/Réviser/.test(s), 'Mots annonce encore des cartes'); await at(p, '#aujourdhui'); ok(!/à revoir/.test(await txt(p, '#view')), 'Aujourd’hui annonce encore des cartes');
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
  await at(p, '#savant-uthaymin'); s = await txt(p, '#view'); ok(/vraies preuves viendront du projet Savants/.test(s) && !/Vérifié/.test(s), 'savant : la maquette semble prouver');
  /* livre entamé, livre suivi */
  await p.evaluate(() => { window.__reset(''); }); await at(p, '#livre-tawhid'); await p.evaluate(() => { S.first = false; S.pos.t1 = .3; render(); }); ok(/Reprendre · leçon 1/.test(await txt(p, '.btn.play')), 'livre entamé : ' + await txt(p, '.btn.play'));
  await cl(p, '[data-act=follow]'); await at(p, '#lecteur-t1'); ok(!/Gardé/.test(await txt(p, '.acts')) && await p.evaluate(() => !!S.plan.t1), 'suivre un livre met « Gardé »');
  /* prévu pour demain */
  await at(p, '#lecteur-v6-refus'); await cl(p, '[data-act=tomorrow]'); await p.waitForTimeout(100); ok(/Prévu pour demain/.test(await txt(p, '#toast')), '« Prévu pour demain » ne s’affiche pas');
  /* singulier */
  await p.evaluate(() => { window.__reset(''); S.first = false; S.done = { v11: 1 }; S.jr = [{ o: 0, t: 'v', id: 'v11' }]; S.filTab = 'fait'; }); await at(p, '#mots'); await at(p, '#fil'); s = (await txt(p, '.stat')).replace(/\s+/g, ' '); ok(/1 leçon terminée/.test(s) && /1 minute écoutée/.test(s), 'singulier : ' + s);
  /* courts : Retour sort */
  await at(p, '#explorer'); await cl(p, 'a[href="#courts"]'); for (let i = 0; i < 3; i++) await cl(p, '#snx'); await cl(p, '[data-act=back]'); await p.waitForTimeout(150); ok(await hash(p) === '#explorer', 'Courts : Retour mène à ' + await hash(p));
  /* anciennes adresses */
  await at(p, '#lecteur/v7'); ok(await hash(p) === '#lecteur-v7' && await p.$('#pl'), 'ancienne adresse : ' + await hash(p)); await at(p, '#lecteur-v25'); ok(await hash(p) === '#aujourdhui', 'vidéo retirée : ' + await hash(p));
  ok(await p.evaluate(() => !V('v25') && !IMG.v25 && !SAV.albani), 'v25 est encore là');
  /* compilations réelles */
  await at(p, '#compilations'); s = await txt(p, '#view'); ok(await p.evaluate(() => CMP.length === 6 && document.querySelectorAll('#view div.row').length === 6) && /Qu’est-ce qui annule le jeûne/.test(s) && /6 extraits/.test(s), 'compilations');
  await at(p, '#lecteur-jeune1x3-c-jeune1'); await p.evaluate(() => { finish(); }); ok(/Compilation terminée/.test(await txt(p, '.pl')) && await p.evaluate(() => S.done.jeune1 && !S.done.jeune1x3), 'fin de compilation');
  /* mini-lecteur : le bouton principal reste entièrement visible sans défiler */
  await seed(p, '#lecteur-v10'); await cl(p, '[data-act=pip]'); await at(p, '#aujourdhui'); ok(await p.evaluate(() => { const b = document.querySelector('.btn.play'), m = document.querySelector('#mini'); return !m.hidden && b.getBoundingClientRect().bottom <= m.getBoundingClientRect().top + 1; }), 'le mini-lecteur cache le bouton principal');
  await p.context().close();
  /* téléphone couché */
  for (const [w, h] of [[740, 360], [844, 390], [568, 320]]) { p = await page(w, h); await at(p, '#lecteur-v7'); const r = await p.evaluate(() => { const a = document.querySelector('.pl').getBoundingClientRect(), b = document.querySelector('.pl .bar').getBoundingClientRect(); return [a.top, a.bottom, b.bottom, innerHeight, document.querySelector('#view').scrollWidth - document.querySelector('#view').clientWidth]; }); ok(r[0] >= 0 && r[1] <= r[3] + 1 && r[2] <= r[3] + 1 && r[4] <= 1, `couché ${w}x${h} : la vidéo dépasse ` + r); await p.context().close(); }
}
