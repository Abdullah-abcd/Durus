const{chromium}=require('playwright');const fs=require('fs');(async()=>{const b=await chromium.launch();let ko=0,mes=0,max=0,ids=new Set();const say=(...a)=>{ko++;console.log(...a)};
const lire=()=>{const E=document.getElementById('carte');const vis=x=>{for(let y=x;y&&y!==E;y=y.parentElement){const s=getComputedStyle(y);if(s.visibility==='hidden'||s.display==='none')return false;if(s.opacity==='0'&&!y.getAnimations().length)return false}return true};
 return [...E.querySelectorAll('*')].map((x,i)=>{const r=x.getBoundingClientRect();return{i,k:x.className,t:x.tagName,v:vis(x),r:[r.left,r.top,r.right,r.bottom].map(n=>Math.round(n*100)/100),txt:x.children.length?'':x.textContent.slice(0,20),fs:getComputedStyle(x).fontSize}})};
const taille=()=>{const o=[],E=document.getElementById('carte'),R=E.getBoundingClientRect(),nav=document.querySelector('nav').getBoundingClientRect(),bt=E.querySelector('.bt').getBoundingClientRect();
 if(document.documentElement.scrollWidth>innerWidth)o.push('page large');if(R.bottom>nav.top||R.top<0)o.push('carte sous la barre '+(R.bottom-nav.top));
 E.querySelectorAll('.c *').forEach(x=>{const r=x.getBoundingClientRect();if(!r.width||x.tagName==='IMG')return;if(r.bottom>bt.top+1)o.push(x.className+' dépasse en bas '+(r.bottom-bt.top).toFixed(0));if(r.left<R.left-1||r.right>R.right+1)o.push(x.className+' dépasse côté')});
 E.querySelectorAll('.z,.z1,.z2,ol,.li,.n,.pile').forEach(x=>{const c=x.getBoundingClientRect();[...x.children].forEach(y=>{const r=y.getBoundingClientRect();if(y.tagName!=='IMG'&&r.height&&(r.bottom>c.bottom+1||r.top<c.top-1||r.right>c.right+1||r.left<c.left-1))o.push(y.className+' sort de '+x.className+' '+(r.bottom-c.bottom).toFixed(0))})});
 const f=[...E.querySelectorAll('p,.li .fr,.li .ar,.n')].map(x=>[x,x.getBoundingClientRect()]).filter(a=>a[1].width&&!a[0].closest('.pile,.f6'));for(let i=0;i<f.length;i++)for(let j=i+1;j<f.length;j++){const p=f[i][1],q=f[j][1];if(!f[i][0].contains(f[j][0])&&Math.min(p.bottom,q.bottom)-Math.max(p.top,q.top)>2&&Math.min(p.right,q.right)-Math.max(p.left,q.left)>2)o.push('chevauche '+f[i][0].className+'/'+f[j][0].className)}
 // micro / grand écran
 let pris=[];for(const h of document.querySelectorAll('body *,html>*')){if(!h.shadowRoot)continue;h.shadowRoot.querySelectorAll('.rond,.plein').forEach(x=>{const r=x.getBoundingClientRect();if(r.width)pris.push([x.className,r])})}
 if(pris.length<1)o.push('micro introuvable');document.querySelectorAll('button').forEach(x=>{const r=x.getBoundingClientRect();pris.forEach(([n,q])=>{if(Math.min(r.bottom,q.bottom)>Math.max(r.top,q.top)&&Math.min(r.right,q.right)>Math.max(r.left,q.left))o.push(n+' cache '+x.className+x.textContent)})});
 pris.forEach(([n,q])=>{if(q.top<nav.top)o.push(n+' déborde sur la carte '+(nav.top-q.top))});
 const h=document.querySelectorAll('.coeur');if(h.length!==1)o.push('coeurs '+h.length);else{const r=h[0].getBoundingClientRect();if(r.bottom>innerHeight||document.elementFromPoint((r.left+r.right)/2,(r.top+r.bottom)/2)!==h[0])o.push('coeur caché')}return [...new Set(o)]};
for(const[w,H]of[[320,568],[360,640],[412,800]]){const c=await b.newContext({viewport:{width:w,height:H},deviceScaleFactor:2,hasTouch:true});const p=await c.newPage();
p.on('console',m=>{if(['error','warning'].includes(m.type()))say(w,m.text())});p.on('pageerror',e=>say(w,'ERR',e.message));p.on('request',r=>{if(!/^(file|data|blob)/.test(r.url()))say('ext',r.url())});
await p.goto('file:///tmp/t14/cartes/cartes.html');await p.evaluate(()=>document.fonts.ready);await p.waitForTimeout(300);
for(const cas of['note','mot','question','six','neuf','hadith'])for(const K of'ABCDEF'){await p.click(`[data-cas=${cas}]`);await p.click(`[data-k=${K}]`);await p.waitForTimeout(40);const n=`${w} ${K} ${cas}`;
 const im=s=>p.screenshot({path:`/tmp/t14/cartes/cap/${w}-${cas}-${K}-${s}.png`});
 (await p.evaluate(taille)).forEach(x=>say(n,'devant',x));
 if(cas==='neuf'){await p.waitForTimeout(3100);await im('2')}else{const a=await p.evaluate(lire);await im('1');await p.click('.voir');await p.waitForTimeout(260);const d=await p.evaluate(lire);await im('2');
 a.forEach((x,i)=>{if(!x.v||x.k==='voir')return;const y=d[i];mes++;if(!y.v)return say(n,'disparu',x.k,x.txt);const e=Math.max(...x.r.map((v,j)=>Math.abs(v-y.r[j])));max=Math.max(max,e);if(e>0||x.fs!==y.fs||x.txt!==y.txt)say(n,'BOUGE',x.k,e)});
 if(a.filter(x=>x.v).length>=d.filter(x=>x.v).length)say(n,'dos sans ajout')}
 (await p.evaluate(taille)).forEach(x=>say(n,'dos',x));
 if(w===360){await p.click('.coeur');}
}
if(w===360){const l=await p.evaluate(()=>Object.keys(localStorage).filter(k=>k.startsWith('coeurs:')));console.log('coeurs distincts',l.length);
 await p.reload();if(await p.textContent('.coeur')!=='♥')say('coeur non gardé');}
// gestes des 6 points, un par un, sans bouger
await p.click('[data-cas=six]');for(const K of'ACDEFB'){await p.click(`[data-k=${K}]`);const a=await p.evaluate(lire);const N=K==='B'?0:6;
 for(let i=0;i<N;i++){await p.locator('.li').nth(i).click();if(i===1)await p.screenshot({path:`/tmp/t14/cartes/cap/${w}-six-${K}-g.png`})}
 if(K==='B'){for(let i=0;i<11;i++){if(await p.isVisible('.oui')||await p.isVisible('.tv'))say(w,'B Je sais / Tout voir trop tôt',i);await p.click('.voir')}if(!await p.isVisible('.oui')||await p.isVisible('.voir'))say(w,'B boutons de fin');if(await p.textContent('.z .no')!=='6')say('B pas à 6')}
 const d=await p.evaluate(lire);if(!(await p.getAttribute('#carte','class')).includes('dos'))say(w,K,'pas dos');if(K!=='B')a.forEach((x,i)=>{if(x.v&&x.k!=='voir'&&x.r.some((v,j)=>v!==d[i].r[j]))say(w,K,'geste BOUGE',x.k)})}
await p.click('.tv');await p.waitForTimeout(200);(await p.evaluate(taille)).forEach(x=>say(w,'B liste',x));await p.screenshot({path:`/tmp/t14/cartes/cap/${w}-six-B-g.png`});await p.click('.tv');
for(const K of'ACDEF'){await p.click(`[data-k=${K}]`);const irr=await p.evaluate(()=>[...document.querySelectorAll('#carte ol')].map(o=>{const h=[...o.querySelectorAll('.li')].map(x=>x.parentElement.getBoundingClientRect().height-parseFloat(getComputedStyle(x.parentElement).paddingTop)-parseFloat(getComputedStyle(x.parentElement).borderTopWidth));return Math.max(...h)-Math.min(...h)}));if(irr.some(d=>d>1))say(w,K,'cases irrégulières',irr)}
const ouvert=()=>p.evaluate(()=>{const r=document.querySelector('retour-micro').shadowRoot,t=r.querySelector('.tout').getBoundingClientRect().top,n=document.querySelector('nav').getBoundingClientRect(),c=document.getElementById('carte').getBoundingClientRect(),o=[];if(n.bottom>t+1)o.push('panneau couvre la barre '+(n.bottom-t));if(c.bottom>n.top+1)o.push('carte sous la barre '+(c.bottom-n.top));const h=document.querySelector('.coeur'),q=h.getBoundingClientRect();if(document.elementFromPoint((q.left+q.right)/2,(q.top+q.bottom)/2)!==h)o.push('coeur caché');return o});
await p.evaluate(()=>document.querySelector('retour-micro').shadowRoot.querySelector('.rond').click());await p.waitForTimeout(400);(await ouvert()).forEach(x=>say(w,'micro',x));await p.screenshot({path:`/tmp/t14/cartes/cap/${w}-micro.png`});
await p.waitForTimeout(900);await p.click('retour-micro .fermer');await p.waitForTimeout(300);if(await p.evaluate(()=>document.documentElement.classList.contains('micro')))say(w,'micro fermé, place non rendue');
await p.evaluate(()=>scrollTo(0,9999));await p.waitForTimeout(100);await p.screenshot({path:`/tmp/t14/cartes/cap/${w}-bas.png`});
await c.close()}console.log('mesures',mes,'écart max',max,'px ; problèmes',ko);await b.close()})();
