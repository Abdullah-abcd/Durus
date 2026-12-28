// Parcours complet de la maquette à la taille d'un téléphone. node essai.js [dossier des captures]
const {chromium}=require('playwright');const path=require('path');const out=process.argv[2]||'/tmp/m11';require('fs').mkdirSync(out,{recursive:true});
(async()=>{const b=await chromium.launch();const p=await b.newPage({viewport:{width:390,height:780},hasTouch:true});const err=[];
p.on('pageerror',e=>err.push(e.message));p.on('console',m=>{if(m.type()==='error')err.push(m.text())});
await p.goto('file://'+path.join(__dirname,'index.html'));await p.waitForTimeout(600);
let n=0;const shot=async nom=>{await p.waitForTimeout(450);await p.screenshot({path:`${out}/${String(++n).padStart(2,'0')}-${nom}.png`})};
const t=async(sel,i=0)=>{await p.locator(sel).nth(i).click({timeout:4000});await p.waitForTimeout(500)};
await shot('accueil');
await t('.pas >> nth=0');await shot('test');await t('[data-a="rep:6"]');await t('[data-a="rep:0"]');await shot('test-fin');await t('[data-a="onglet:chemin"] >> nth=1');
await t('.reprise .gros');await shot('lecteur');await p.waitForTimeout(6500);await shot('notification');await t('#bandeau button');await shot('chat-mini');
await p.fill('#msg','Une leçon sur la prière');await p.press('#msg','Enter');await t('[data-a=joindre]');await shot('joindre');await t('[data-a="piece:lecon"]');await p.waitForTimeout(1900);await shot('chat-envoi');
await t('[data-a=retour]');await shot('retour-lecteur');await t('[data-a=terminer]');await p.fill('#prat','Prier à l’heure');await p.press('#prat','Enter');await shot('fin');
await t('.plein [data-a="onglet:cartes"]');await shot('carte-face');await t('.pied [data-a=voir]');await shot('carte-dos');await t('[data-a="note:1"]');await t('[data-a=voir] >> nth=1');await t('[data-a="note:1"]');await t('.pied [data-a=voir]');await shot('carte-question');await t('[data-a="note:0"]');
for(let i=0;i<6;i++)await t('.pied [data-a=voir]');await shot('carte-liste');await t('[data-a="note:1"]');await t('.pied [data-a=voir]');await shot('carte-hadith');await t('[data-a="note:1"]');await shot('cartes-fin');
await t('#onglets [data-a="onglet:chemin"]');await shot('accueil-apres');await p.evaluate(()=>document.querySelector('.page').scrollTo(0,9999));await shot('accueil-bas');
await t('[data-a=chemins]').catch(async()=>{await p.evaluate(()=>document.querySelector('.page').scrollTo(0,0));await t('[data-a=chemins]')});await shot('chemins');await t('#feuille [data-a="chemin:priere"]');await shot('chemin-priere');
await t('#onglets [data-a="onglet:shorts"]');await shot('shorts');await p.waitForTimeout(7300);await shot('shorts-choix');await p.waitForTimeout(3300);await shot('shorts-suivant');await t('.court >> nth=1 >> [data-a^=rester]');await shot('shorts-reste');
await t('[data-a=audio]');await t('[data-a=dodo]');await shot('ecoute');await t('[data-a=retour]');await shot('mini-sur-shorts');
await t('#onglets [data-a="onglet:famille"]');await shot('famille');await t('#onglets [data-a="onglet:chercher"]');await shot('chercher');await t('[data-a="sujet:1"]');await p.fill('#q','fawzan');await p.press('#q','Enter');await shot('recherche');
await p.reload();await shot('rechargement');
for(const [w,h] of [[320,568],[430,930]]){await p.setViewportSize({width:w,height:h});await p.reload();await shot('taille-'+w);await t('#onglets [data-a="onglet:cartes"]');await p.evaluate(()=>{localStorage.clear()});await p.reload();await t('#onglets [data-a="onglet:cartes"]');await shot('carte-'+w)}
console.log(n,'captures, erreurs:',err.length?err:0);await b.close()})().catch(e=>{console.error(e.message);process.exit(1)});
