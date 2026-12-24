const {chromium}=require('playwright');
const out='/tmp/fable/';
(async()=>{const b=await chromium.launch();
 for(const [w,h] of [[360,740],[390,844]])for(const th of ['light','dark']){
  const ctx=await b.newContext({viewport:{width:w,height:h},deviceScaleFactor:2,colorScheme:th});const p=await ctx.newPage();
  await p.goto('file:///tmp/fable/build/index.html');const tag=`${w}-${th==='light'?'clair':'sombre'}`;
  const shot=async n=>{await p.waitForTimeout(450);await p.screenshot({path:`${out}${n}-${tag}.png`})};
  const go=async h=>{await p.evaluate(h=>location.hash=h.replace(/\//g,'-'),h)};
  const click=async s=>{await p.evaluate(s=>document.querySelector(s).click(),s)};
  await shot('01-bienvenue');
  await go('#lecteur/v5');await p.waitForTimeout(2500);await shot('02-lecteur');
  await click('[data-act=word][data-k="2"]');await shot('03-mot');
  await click('[data-act=keepWord]');await p.waitForTimeout(300);await click('[data-act=word][data-k="0"]');await click('[data-act=keepWord]');await shot('04-garde');
  await click('[data-act=seek]');await click('[data-act=seek]');await click('[data-act=seek]');await p.waitForSelector('.end',{timeout:15000});await shot('05-fin');
  await go('#aujourdhui');await shot('06-aujourdhui-premier-soir');
  await click('[data-act=seed]').catch(()=>{});await go('#reglages');await p.waitForTimeout(200);await click('[data-act=seed]');await shot('07-aujourdhui');
  await p.evaluate(()=>document.querySelector('#view').scrollTo(0,9999));await shot('08-aujourdhui-bas');
  await go('#fil');await shot('09-fil');await click('.row [data-act=day]');await shot('10-prevoir');await click('#veil');
  await click('[data-t=fait]');await shot('11-deja-fait');await p.evaluate(()=>document.querySelector('#view').scrollTo(0,9999));await shot('12-ligne-du-temps');
  await go('#explorer');await shot('13-explorer');await p.evaluate(()=>document.querySelector('#view').scrollTo(0,420));await shot('14-explorer-bas');
  await click('[data-k=v]');await shot('15-filtres');await click('[data-k=m]');await shot('16-filtre-matiere');await click('#veil');
  await go('#livre/tawhid');await shot('17-livre');await click('[data-act=find]');await shot('18-trouver-livre');await click('#veil');
  await go('#savant/mutlaq');await shot('19-savant');await p.evaluate(()=>document.querySelector('#view').scrollTo(0,9999));await shot('20-savant-bas');
  await go('#mots');await shot('21-mots');await go('#cartes');await shot('22-carte');await click('[data-act=flip]');await shot('23-carte-sens');
  await go('#lecteur/v7');await p.waitForTimeout(600);await click('[data-act=share]');await shot('24-partage');await click('#veil');
  await click('[data-act=pip]');await p.waitForTimeout(500);await shot('25-petite-fenetre');
  await go('#courts');await shot('26-courts');await go('#lecteur/v18');await shot('27-sans-sous-titres');await go('#lecteur/v6/refus');await shot('28-refus-youtube');
  await go('#livres');await shot('29-livres');await go('#sujet/aqida');await shot('30-sujet');await go('#coran');await shot('31-coran');
  await go('#reglages');await shot('32-reglages');await click('[data-act=offline]');await go('#aujourdhui');await shot('33-sans-reseau');
  await ctx.close()}
 /* ordinateur */
 const c=await b.newContext({viewport:{width:1280,height:900}});const p=await c.newPage();await p.goto('file:///tmp/fable/build/index.html');await p.waitForTimeout(500);await p.screenshot({path:out+'40-ordinateur.png'});
 await b.close()})().catch(e=>{console.error(e);process.exit(1)});
