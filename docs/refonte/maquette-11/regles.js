// Les 12 cas trouvés par le testeur, à la petite taille. node regles.js
const {chromium}=require('playwright');const path=require('path');(async()=>{const b=await chromium.launch();const p=await b.newPage({viewport:{width:320,height:568}});const err=[];p.on('pageerror',e=>err.push(e.message));
const U='file://'+path.join(__dirname,'index.html');await p.goto(U);const t=async s=>{await p.locator(s).first().click({timeout:4000});await p.waitForTimeout(500)};const n=()=>p.evaluate(()=>location.hash);
const ok=(c,m)=>{console.log(c?'ok  ':'ÉCHEC ',m);if(!c)process.exitCode=1};
await t('.reprise .gros');await t('[data-a=discuter]');await p.waitForTimeout(6000);ok((await p.locator('#fil').innerText()).includes('Tu regardes quoi'),'5 bulle dans le fil ouvert');
await p.fill('#msg','brouillon');await t('#mini [data-a=jouer]');ok(await p.inputValue('#msg')==='brouillon','6 brouillon gardé');
await t('#mini [data-a=couper]');await t('[data-a=retour]');ok(await n()==='#chemin','1 retour après arrêt: '+await n());
await t('.reprise .gros');await p.goBack();await p.waitForTimeout(500);ok(await n()==='#chemin'&&p.url().startsWith('file'),'4 retour du téléphone');
await p.reload();ok(await p.locator('#mini').isVisible(),'4 leçon gardée au rechargement');
await t('#onglets [data-a="onglet:cartes"]');await p.locator('.pied [data-a=voir]').dblclick();await p.waitForTimeout(500);ok((await p.locator('.cartes .jauge small').innerText())==='1 / 5','3 double appui ne note pas');
await t('[data-a="note:1"]');await t('.pied [data-a=voir]');await t('[data-a="note:1"]');await t('.pied [data-a=voir]');await t('[data-a="note:1"]');for(let i=0;i<6;i++)await t('.pied [data-a=voir]');
ok(await p.evaluate(()=>{const f=document.querySelector('.face').getBoundingClientRect(),l=document.querySelector('.points li:last-child').getBoundingClientRect();return l.bottom<=f.bottom+1}),'2 sixième point visible à 320');
await t('#onglets [data-a="onglet:chercher"]');for(const q of ['prière','croyance','al asr']){await p.fill('#q',q);await p.press('#q','Enter');await p.waitForTimeout(300);ok(await p.locator('#res .res').count()>0,'9 recherche '+q)}
await t('#res .res');await t('[data-a=retour]');await t('#onglets [data-a="onglet:shorts"]');await t('#onglets [data-a="onglet:chercher"]');ok((await p.locator('#mini [data-a=jouer] path.p').count())===1,'10 en pause après les shorts');
// repartir de zéro
const q=await b.newPage({viewport:{width:320,height:568}});await q.goto(U);await q.evaluate(()=>localStorage.clear());await p.close();await q.reload();q.on('pageerror',e=>err.push(e.message));
const u=async s=>{await q.locator(s).first().click({timeout:4000});await q.waitForTimeout(500)};
await u('[data-a=chemins]');await u('#feuille [data-a="chemin:arabe"]');ok(!(await q.locator('.sentier').innerText()).includes('Test'),'8 pas de test sur l’arabe');
await u('[data-a=chemins]');await u('#feuille [data-a="chemin:wudu"]');for(let i=0;i<3;i++){await u('.reprise .gros');await u('[data-a=terminer]');await q.fill('#prat','essai');if(i===0)await q.press('#prat','Enter');await u('.plein .x')}
ok((await q.locator('.page').innerText()).includes('essai'),'12 pratique gardée');ok((await q.locator('.reprise .gros').innerText()).includes('Faire le test'),'7 bouton « Faire le test »');await u('.reprise .gros');await u('[data-a="rep:6"]');ok(!(await q.locator('#ecran .plein').innerText()).includes('point de départ'),'7 texte de fin');
console.log('erreurs JS',err.length?err:0);await b.close()})().catch(e=>{console.error(e.message.slice(0,500));process.exit(1)});
