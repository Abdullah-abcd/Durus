const { chromium } = require('playwright');
// Une seule image de plusieurs écrans, pour se relire avant de montrer. node cap.js out.png w h spec... ; spec = JSON {vue|demo, clic:[...], js, scroll, t, n}
(async()=>{const [,,out,w,h,...sp]=process.argv;const b=await chromium.launch();const ctx=await b.newContext({viewport:{width:+w,height:+h},hasTouch:true,isMobile:true,deviceScaleFactor:1.25});const shots=[];
const p=await ctx.newPage();p.on('pageerror',e=>console.log('ERR',e.message));p.on('console',m=>m.type()==='error'&&console.log('CON',m.text(),m.location().url));
await p.goto('file://'+__dirname+'/index.html');await p.waitForTimeout(500);await p.locator('#liste [data-c]').first().click();await p.locator('[data-c="plein"]').first().click();
for(const s0 of sp){const s=JSON.parse(s0);if(!s.suite)await p.evaluate(d=>MiniApp.monter(document.querySelector('#tel'),{},d),s.demo?{demo:s.demo}:{vue:s.vue});await p.waitForTimeout(350);
for(const c of s.clic||[]){await p.evaluate(x=>{const e=[...document.querySelectorAll(`#tel [data-a="${x}"]`)].filter(e=>e.offsetParent!==null).pop()||document.querySelector(`#tel [data-a="${x}"]`);if(!e)console.log('manque '+x);else e.click();},c);await p.waitForTimeout(400);}
if(s.js)await p.evaluate(s.js);if(s.scroll)await p.evaluate(y=>{const z=document.querySelector('#tel .zone');z.scrollTop=y},s.scroll);await p.waitForTimeout(s.t||900);shots.push((await p.screenshot()).toString('base64'));}
const q=await ctx.newPage();await q.setContent('<!doctype html><body style="margin:0;background:#444;align-items:flex-start;height:'+h+'px;display:flex;gap:8px;width:max-content">'+shots.map(x=>`<img style="height:${h}px" src="data:image/png;base64,${x}">`).join(''));await q.waitForTimeout(300);
await (await q.$('body')).screenshot({path:out});await b.close();})();
