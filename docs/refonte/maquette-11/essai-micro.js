// Un retour envoyé par le micro doit être gardé ET prévenir Claude. node essai-micro.js [autre micro.js]
// Faux claude (base + commentaires) : rien n'est envoyé nulle part.
const {chromium}=require('playwright');const path=require('path'),fs=require('fs');
(async()=>{const b=await chromium.launch();const p=await b.newPage({viewport:{width:390,height:780}});
await p.addInitScript(()=>{window.J={docs:{},dits:[]};const snap=id=>({exists:!!J.docs[id],data:()=>J.docs[id],metadata:{fromCache:false}});
const db={doc:k=>({set:async v=>{J.docs[k]=v},get:async()=>snap(k),onSnapshot:f=>{setTimeout(()=>f(snap(k)));return()=>{}}}),collection:()=>({orderBy(){return this},limit(){return this},get:async()=>({docs:[]})})};
const comments={anchorFor:async()=>({}),sendToClaude:async o=>{J.dits.push(o.text);return{threadId:'t'}},canSendToClaude:async()=>'available'};
window.claude={use:async n=>n==='db'?db:n==='comments'?comments:null}});
if(process.argv[2])await p.route('**/micro.js',r=>r.fulfill({contentType:'text/javascript',body:fs.readFileSync(process.argv[2],'utf8')+"\n"}));
await p.goto('file://'+path.join(__dirname,'index.html'));await p.waitForTimeout(800);
const mot='ESSAI-AUTOMATIQUE-'+Date.now()+' (pas un avis)';
await p.locator('retour-micro .rond').click();await p.waitForTimeout(900);await p.locator('retour-micro textarea').fill(mot);await p.locator('retour-micro .envoyer').click();await p.waitForTimeout(3000);
const J=await p.evaluate(()=>window.J);const d=Object.entries(J.docs).find(([k,v])=>k.startsWith('retours/')&&v.texte===mot);
const ok=(c,m)=>{console.log(c?'ok   ':'ÉCHEC',m);if(!c)process.exitCode=1};
ok(!!d,'retour gardé dans la base');ok(!!d&&J.dits.some(t=>t.includes(mot)&&t.includes(d[0])),'Claude prévenu, avec le texte et son numéro');await b.close()})().catch(e=>{console.error(e.message.slice(0,300));process.exit(1)});
