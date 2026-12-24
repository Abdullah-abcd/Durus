/* Durus, maquette cliquable. Aucun appel réseau. État gardé pendant l'essai (sessionStorage si possible). */
const ICONS={
today:'<rect x="4" y="5" width="16" height="15" rx="3"/><path d="M8 3v4M16 3v4M4 10h16"/><circle cx="12" cy="15" r="1.4" fill="currentColor" stroke="none"/>',
compass:'<circle cx="12" cy="12" r="9"/><path d="M15.5 8.5l-2 5-5 2 2-5z"/>',
cards:'<rect x="7" y="4" width="13" height="16" rx="2.5"/><path d="M4 7.5v10A2.5 2.5 0 0 0 6.5 20"/><path d="M11 10h5M11 14h3"/>',
fil:'<circle cx="6" cy="5.5" r="2"/><circle cx="6" cy="18.5" r="2"/><path d="M6 7.5v9M11.5 5.5H20M11.5 12H17M11.5 18.5H20"/>',
play:'<path d="M8 5.5v13a1 1 0 0 0 1.5.86l11-6.5a1 1 0 0 0 0-1.72l-11-6.5A1 1 0 0 0 8 5.5z"/>',
pause:'<rect x="6.5" y="5" width="4" height="14" rx="1"/><rect x="13.5" y="5" width="4" height="14" rx="1"/>',
keep:'<path d="M7 4h10a1 1 0 0 1 1 1v15l-6-4-6 4V5a1 1 0 0 1 1-1z"/>',
cal:'<rect x="4" y="5" width="16" height="15" rx="3"/><path d="M8 3v4M16 3v4M4 10h16"/>',
dl:'<path d="M12 4v11M7.5 11l4.5 4.5 4.5-4.5M5 20h14"/>',
share:'<path d="M12 15V4M8 7.5L12 3.5l4 4M6 11H5a1 1 0 0 0-1 1v7a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-7a1 1 0 0 0-1-1h-1"/>',
pip:'<rect x="3" y="5" width="18" height="14" rx="2.5"/><rect x="12" y="11.5" width="6.5" height="5" rx="1" fill="currentColor" stroke="none"/>',
gear:'<path d="M4 7h9M19 7h1M4 17h1M11 17h9"/><circle cx="16" cy="7" r="2.500"/><circle cx="8" cy="17" r="2.500"/>',
check:'<path d="M5 12.5l4.5 4.5L19 7.5"/>',
ok:'<circle cx="12" cy="12" r="9"/><path d="M8 12.5l3 3 5-6"/>',
right:'<path d="M9 5l7 7-7 7"/>',down:'<path d="M5 9l7 7 7-7"/>',back:'<path d="M19 12H5M11 6l-6 6 6 6"/>',
x:'<path d="M6 6l12 12M18 6L6 18"/>',
eye:'<path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12z"/><circle cx="12" cy="12" r="2.75"/>',
lang:'<path d="M4 6h9M8.5 4v2M11 6c-.6 3.6-3 6.300-6.500 8M6.500 9.500c1 2 3 3.800 5 4.500M13 20l4-9 4 9M14.500 17h5"/>',
clock:'<circle cx="12" cy="12" r="9"/><path d="M12 7v5.500l3.500 2"/>',
book:'<path d="M5 4.500h10.500A2.500 2.500 0 0 1 18 7v13H7.500A2.500 2.500 0 0 1 5 17.500v-13z"/><path d="M5 17.500A2.500 2.500 0 0 1 7.500 15H18"/>',
search:'<circle cx="11" cy="11" r="6.500"/><path d="M16 16l4.500 4.500"/>',
off:'<path d="M3 3l18 18M8.500 16.500a5 5 0 0 1 7 0M5.500 13a9 9 0 0 1 3.300-2.200M2.500 9.500a14 14 0 0 1 3-2.300M10 5.200a14 14 0 0 1 11.500 4.300M14.500 10.300a9 9 0 0 1 4 2.700"/><circle cx="12" cy="20" r="1" fill="currentColor" stroke="none"/>',
retry:'<path d="M4 12a8 8 0 0 1 13.700-5.600L20 8.500M20 4v4.500h-4.500M20 12a8 8 0 0 1-13.700 5.600L4 15.500M4 20v-4.500h4.500"/>',
lock:'<rect x="5" y="10.500" width="14" height="9.500" rx="2.500"/><path d="M8 10.500V8a4 4 0 0 1 8 0v2.500"/>',
star:'<path d="M12 3.500l2.600 5.300 5.900.9-4.300 4.100 1 5.800-5.200-2.700-5.200 2.700 1-5.800L3.500 9.700l5.900-.9z"/>',
scale:'<path d="M12 4v16M7 20h10M5 7h14M5 7l-2.500 6a3 3 0 0 0 5 0L5 7zM19 7l-2.500 6a3 3 0 0 0 5 0L19 7z"/>',
heart:'<path d="M12 20s-7.500-4.500-7.500-10A4.300 4.300 0 0 1 12 7.500 4.300 4.300 0 0 1 19.500 10c0 5.500-7.500 10-7.500 10z"/>',
leaf:'<path d="M5 19c0-9 5-14 15-14 0 10-5 15-14 15M5 19c2-5 5-8 9-10"/>',
mic:'<rect x="9" y="3.500" width="6" height="10.500" rx="3"/><path d="M5.500 11.500a6.500 6.500 0 0 0 13 0M12 18v2.500"/>',
wave:'<path d="M4 10v4M8 7v10M12 4.500v15M16 8v8M20 10.500v3"/>',
next:'<path d="M6 5.500v13l10-6.500zM18.500 5v14"/>',
sun:'<circle cx="12" cy="12" r="4"/><path d="M12 2.500v2M12 19.500v2M2.500 12h2M19.500 12h2M5.300 5.300l1.400 1.400M17.300 17.300l1.400 1.400M5.300 18.700l1.400-1.400M17.300 6.700l1.400-1.400"/>',
text:'<path d="M4 18l4.500-11L13 18M5.500 14.500h6M15 18l3-7 3 7M16 16h4"/>',
bell:'<path d="M6 16.500V11a6 6 0 0 1 12 0v5.500l1.500 2h-15zM10 20.500a2.200 2.200 0 0 0 4 0"/>',
trash:'<path d="M5 7h14M10 7V4.500h4V7M7 7l1 13h8l1-13"/>',
link:'<path d="M14 5h5v5M19 5l-8 8M17 14v4.500a1.500 1.500 0 0 1-1.500 1.500h-10A1.500 1.500 0 0 1 4 18.500v-10A1.500 1.500 0 0 1 5.500 7H10"/>',
up:'<path d="M12 20V6M6.500 11.500L12 6l5.500 5.500M5 3.500h14"/>',
layers:'<path d="M12 4l8.500 4.500L12 13 3.500 8.500zM3.500 12.500L12 17l8.500-4.500M3.500 16.500L12 21l8.500-4.500"/>',
copy:'<rect x="8" y="8" width="12" height="12" rx="2.500"/><path d="M16 8V6.500A2.500 2.500 0 0 0 13.500 4h-7A2.500 2.500 0 0 0 4 6.500v7A2.500 2.500 0 0 0 6.500 16H8"/>'
};
const ic=n=>`<svg class="i" viewBox="0 0 24 24" aria-hidden="true">${ICONS[n]}</svg>`;
const $=(s,r=document)=>r.querySelector(s), $$=(s,r=document)=>[...r.querySelectorAll(s)];
const esc=s=>String(s).replace(/[&<>"]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c])).replace(/ ([?!:;»])/g,'\u00a0$1').replace(/« /g,'«\u00a0');

/* ---------- état ---------- */
const S0=()=>({first:true,asked:false,theme:'auto',k:1,pos:{},done:{},plan:{},words:{},books:{},suiv:{},dl:{},jr:[],upd:false,skip:[],interet:null,rappel:false,wifi:true,off:false,mini:null,filt:{},q:'',filTab:'venir',filF:'tout',last:null,seq:1,hint:false});
let S=S0();
try{const j=sessionStorage.getItem('durus-maquette-2');if(j)S=Object.assign(S0(),JSON.parse(j))}catch(e){}
const save=()=>{try{sessionStorage.setItem('durus-maquette-2',JSON.stringify(S))}catch(e){}};
let P={id:null,pos:0,playing:false,ended:false,q:null};
let CS=null; /* séance de cartes */
function seed(){S=S0();Object.assign(S,{first:false,asked:true,interet:'aqida',hint:true,suiv:{uthaymin:1,mutlaq:1},books:{tawhid:{have:true,follow:true}},dl:{t2:100,v6:100},
 plan:{t2:{d:0,t:1},v6:{d:1,t:2},v10:{d:3,t:3},v24:{d:'later',t:4},v12:{d:'later',t:5}},seq:6,
 done:{v5:1,v1:1,v9:1,v7:1,t1:1,v18:1,v8:1,v19:1,v13:1,v2:1,v26:1},pos:{t2:.32},last:'t2',
 jr:[[-19,'v','v5'],[-18,'v','v1'],[-18,'w',3],[-16,'v','v9'],[-14,'v','v7'],[-12,'v','t1'],[-12,'b','tawhid'],[-11,'v','v18'],[-9,'v','v8'],[-8,'w',4],[-6,'v','v19'],[-5,'v','v13'],[-3,'v','v2'],[-3,'w',5],[-2,'w',5],[-1,'v','v26']].map(a=>({o:a[0],t:a[1],id:a[2]})),
 words:Object.fromEntries([['الكتاب',3],['الدرس',3],['بابًا',2],['سؤال',2],['الجواب',2],['جديدًا',1],['اليوم',0],['مهم',0]].map(([f,n])=>{const w=SUB.flatMap(l=>l.w).find(w=>w[0]===f);return [f,{fr:w[1],b:w[2],bf:w[3],st:n>1?'known':'keep',n}]}))});save()}

/* ---------- temps ---------- */
const NOW=new Date();
const JR=['dimanche','lundi','mardi','mercredi','jeudi','vendredi','samedi'],MO=['janvier','février','mars','avril','mai','juin','juillet','août','septembre','octobre','novembre','décembre'];
const MOA=['janv.','févr.','mars','avr.','mai','juin','juil.','août','sept.','oct.','nov.','déc.'];
const cap=s=>s[0].toUpperCase()+s.slice(1);
const dayAt=o=>{const d=new Date(NOW);d.setDate(d.getDate()+o);return d};
const dayName=o=>o===0?'Aujourd’hui':o===1?'Demain':o===-1?'Hier':cap(JR[dayAt(o).getDay()]);
const dayDate=o=>{const d=dayAt(o);return d.getDate()+(d.getDate()===1?'er':'')+' '+MO[d.getMonth()]};
const dayDone=o=>S.jr.some(e=>e.o===o);
const weekOffs=()=>{const w=(NOW.getDay()+6)%7;return [0,1,2,3,4,5,6].map(i=>i-w)};

/* ---------- catalogue, classement, recommandations ---------- */
const V=id=>VID.find(v=>v.id===id)||SEG.find(v=>v.id===id);
const lk=v=>'#lecteur-'+v.id+(v.x?'-c-'+v.x:''); /* un extrait se rouvre dans sa compilation */
const dueW=()=>Object.entries(S.words).filter(x=>x[1].st==='keep'&&!x[1].rev); /* rev : déjà revu ce soir */
const entame=v=>{const p=S.pos[v.id]||0;return !S.done[v.id]&&p>.02&&p<.98};
const pl=(n,un,des)=>n>1?des:un;
const dur=s=>s<60?s+' s':s<3600?Math.round(s/60)+' min':Math.floor(s/3600)+' h '+String(Math.round(s%3600/60)).padStart(2,'0');
const clock=s=>{s=Math.round(s);const h=Math.floor(s/3600),m=Math.floor(s%3600/60),x=String(s%60).padStart(2,'0');return h?h+':'+String(m).padStart(2,'0')+':'+x:m+':'+x};
const rang=c=>({V:0,F:1,P:1,T:2}[c]??1);
const score=v=>100*(2-rang(v.c))+20*(S.suiv[v.s]?1:0)+15*(S.interet===v.m?1:0)+10*(v.tr?1:0)-30*(S.done[v.id]?1:0);
const tri=l=>[...l].sort((a,b)=>score(b)-score(a)||VID.indexOf(a)-VID.indexOf(b));
const lessons=b=>VID.filter(v=>v.b===b).sort((a,b)=>a.n-b.n);
const nextLesson=b=>lessons(b).find(v=>!S.done[v.id]);
function duJour(){
 const free=v=>v&&!S.done[v.id]&&!S.skip.includes(v.id)&&(!S.off||S.dl[v.id]===100);
 const r=V(S.last);if(free(r)&&S.pos[r.id]>.02&&S.pos[r.id]<.98)return{v:r,why:'reprise'};
 const pl=Object.keys(S.plan).map(V).filter(free).sort((a,b)=>S.plan[a.id].t-S.plan[b.id].t);
 const p0=pl.find(v=>S.plan[v.id].d===0);if(p0)return{v:p0,why:'plan'};
 for(const b in S.books)if(S.books[b].follow){const n=nextLesson(b);if(free(n))return{v:n,why:'livre'}}
 const pL=pl.find(v=>S.plan[v.id].d==='later');if(pL)return{v:pL,why:'tard'};
 const c=tri(VID.filter(v=>free(v)&&v.k!=='r'&&!v.sh&&!v.b&&v.d<=900));if(c[0])return{v:c[0],why:'choix'};
 const a=tri(VID.filter(v=>!S.done[v.id]&&(!S.off||S.dl[v.id]===100)));return a[0]?{v:a[0],why:'choix'}:null}
function suite(v){
 const used=new Set([v.id]),ok=x=>!used.has(x.id)&&!S.done[x.id]&&x.k!=='r';let next=null;
 if(v.b)next=lessons(v.b).find(x=>x.n>v.n&&ok(x));
 if(!next)next=tri(VID.filter(x=>ok(x)&&x.s===v.s&&x.m===v.m))[0]||tri(VID.filter(x=>ok(x)&&x.m===v.m&&!x.b))[0]||tri(VID.filter(x=>ok(x)&&!x.b))[0];
 if(next)used.add(next.id);
 const pick=l=>{const o=[],sv=new Set();for(const x of tri(l)){if(o.length>1)break;if(!ok(x)||sv.has(x.s))continue;o.push(x);sv.add(x.s);used.add(x.id)}return o};
 const loin=pick(VID.filter(x=>x.m===v.m&&x.d>v.d));
 const comp=pick(VID.filter(x=>(VOISIN[v.m]||[]).includes(x.m)&&x.s!==v.s&&!x.b));
 return{next,loin,comp}}
const C=id=>CMP.find(c=>c.id===id);
const cdur=c=>c.q.reduce((t,i)=>t+V(i).d,0);
const norm=s=>s.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f\u064b-\u0652\u0640’'ʿ]/g,'').replace(/[أإآ]/g,'ا').replace(/ة/g,'ه').replace(/ى/g,'ي');
const DUR=[['Moins de 5 min',0,300],['5 à 15 min',300,900],['15 à 30 min',900,1800],['30 à 60 min',1800,3600],['Plus d’une heure',3600,1e9]];
function results(){const f=S.filt,q=norm(S.q.trim());
 return tri(VID.filter(v=>(!f.m||v.m===f.m)&&(!f.b||v.b===f.b)&&(!f.s||v.s===f.s)&&(f.du==null||(v.d>=DUR[f.du][1]&&v.d<DUR[f.du][2]))&&(!f.v||v.c==='V')&&(!f.tr||v.tr)&&(!f.niv||(v.b&&LIV[v.b].niv===f.niv))
  &&(!q||norm(v.fr+' '+v.ar+' '+SAV[v.s].fr+' '+SAV[v.s].ar+' '+(v.b?LIV[v.b].fr+' '+LIV[v.b].ar:'')+' '+MAT[v.m].fr).includes(q))))}
const active=()=>S.q.trim()||Object.values(S.filt).some(x=>x!=null&&x!==false&&x!=='');

/* ---------- morceaux ---------- */
function th(v,cls,live){const im=IMG[v.id],p=S.pos[v.id]||0;
 return `<span class="th ${cls||''}${v.vt?' vt':''}${live&&im.length>1?' live':''}" style="background-image:url(${im[0]})">${live&&im.length>1?im.map((u,i)=>`<span class="fr${i?'':' on'}" style="background-image:url(${u})"></span>`).join(''):''}${v.c==='V'?`<span class="bd ey">${ic('eye')}${cls==='big'?'On voit le savant':''}</span>`:''}<span class="bd du">${dur(v.d)}</span>${S.done[v.id]?`<span class="bd dn">${ic('check')}</span>`:p>.02?`<span class="pg" style="width:${p*100}%"></span>`:''}</span>`}
const sub=v=>`${esc(SAV[v.s].fr)}`;
const meme=(f,b)=>f===b||f.replace(/^(l’|le |la |les |une? )/,'')===b; /* même sens : ne pas le répéter */
const kept=id=>!!S.plan[id]&&!S.plan[id].auto; /* auto : posé par un livre suivi, pas gardé à la main */
function row(v,opt){opt=opt||{};const href=opt.href||lk(v);
 return `<div class="row"><a class="row" href="${href}" style="padding:0;flex:1;min-width:0">${th(v)}<span class="mid"><b class="t2 clip2">${esc(v.fr)}</b><span class="s clip1">${sub(v)}</span></span></a>${opt.cal?`<button class="ib" data-act="day" data-id="${v.id}" aria-label="Changer le jour">${ic('cal')}</button>`:`<button class="ib${kept(v.id)?' on':''}" data-act="keep" data-id="${v.id}" aria-label="${kept(v.id)?'Gardé, changer':'Garder pour plus tard'}">${ic('keep')}</button>`}</div>`}
const list=(l,opt)=>`<div class="list">${l.map(v=>row(v,opt)).join('')}</div>`;
const head=(t,o)=>{o=o||{};return `<div class="top"><button class="ib" data-act="back" aria-label="Retour">${ic('back')}</button><span class="sp"></span>${o.right||''}</div>${o.kick?`<p class="kick">${o.kick}</p>`:''}<h1>${t}</h1>`};
const empty=(icn,t,s,btn)=>`<div class="empty">${ic(icn)}<b class="t2">${t}</b>${s?`<p class="s">${s}</p>`:''}${btn||''}</div>`;
const seal=s=>`<span class="seal rq">${esc(SAV[s].ar.split(' ').pop().replace(/^ال/,'').slice(0,1))}</span>`;

/* ---------- écrans ---------- */
const SCR={};
SCR.bienvenue=()=>{const v=V('v5');return{tabs:false,titre:'Bienvenue',html:`<div class="wel">
 <div class="logo"><span class="rq">دروس</span><i></i><b>Durus</b></div>
 <h1>De vrais savants.<br>Sans publicité.</h1>
 <a href="#lecteur-v5" aria-label="Regarder la première leçon">${th(v,'big',1)}</a>
 <p class="t1" style="margin-top:.875rem">${esc(v.fr)}</p>
 <p class="who" style="min-height:2.25rem">${esc(SAV[v.s].fr)}</p>
 <div class="gr"></div>
 <a class="btn play" href="#lecteur-v5">${ic('play')}Regarder · ${dur(v.d)}</a>
 <button class="btn t" data-act="skipWelcome">Je choisis moi-même</button>
 <p class="priv">${ic('lock')}Gratuit. Sans compte.</p></div>`,flush:true}};

SCR.aujourdhui=()=>{const j=duJour(),w=weekOffs(),due=dueW().length;
 const ens=Object.keys(S.plan).map(V).filter(v=>!S.done[v.id]&&(!j||v.id!==j.v.id)).sort((a,b)=>{const da=S.plan[a.id].d,db=S.plan[b.id].d;return (da==='later'?99:da)-(db==='later'?99:db)||S.plan[a.id].t-S.plan[b.id].t}).slice(0,2);
 const WHY={reprise:'On reprend ici',plan:'Prévu aujourd’hui',livre:'Ton livre, la leçon suivante',tard:'Tu l’avais gardée',choix:dayDone(0)?'Fait pour aujourd’hui. Une de plus ?':'Le cours d’aujourd’hui'};
 let h=`<div class="top" style="margin-bottom:0"><p class="kick" style="padding-left:.5rem">${cap(JR[NOW.getDay()])} ${dayDate(0)}</p><span class="sp"></span><a class="ib" href="#reglages" aria-label="Réglages">${ic('gear')}</a></div><h1>Aujourd’hui</h1>`;
 if(S.off)h+=`<div class="ban" style="margin-top:.75rem">${ic('off')}<span class="mid">Pas de réseau. Tes leçons téléchargées sont là.</span></div>`;
 else if(!S.upd&&!S.first)h+=`<div class="ban" id="upd" style="margin-top:.75rem"><span class="mid">Nouvelle version prête<span class="bar" hidden><i></i></span></span><button data-act="update">Installer</button></div>`;
 h+=`<div class="week" aria-label="Ta semaine">${w.map((o,i)=>`<span class="${o===0?'td ':''}${dayDone(o)?'dn':''}"><i></i>${'LMMJVSD'[i]}</span>`).join('')}</div>`;
 if(!j)h+=empty('ok','Tout est vu.','Reviens demain, ou cherche une leçon.',`<a class="btn" href="#explorer">Explorer</a>`);
 else{const v=j.v,p=S.pos[v.id]||0,rest=Math.max(1,Math.round(v.d*(1-p)/60));
  h+=`<div class="hero"><p class="kick">${v.x?'Compilation · on reprend ici':WHY[j.why]}</p>
  <a href="${lk(v)}" style="display:block;margin-top:.5rem" aria-label="Regarder">${th(v,'big',1)}</a>
  <p class="t1">${esc(v.fr)}</p><p class="ar clip1">${esc(v.ar)}</p>
  <a class="who" href="#savant-${v.s}">${esc(SAV[v.s].fr)}${ic('right').replace('class="i"','class="i go"')}</a>
  <a class="btn play" href="${lk(v)}">${ic('play')}${p>.02&&p<.98?'Reprendre · il reste '+(v.d*(1-p)<60?Math.round(v.d*(1-p))+' s':rest+' min'):'Regarder · '+dur(v.d)}</a>
  <div class="pair" style="margin-top:.25rem"><button class="btn t" data-act="other">Autre chose</button><button class="btn t" data-act="day" data-id="${v.id}">${ic('cal')}Prévoir</button></div></div>`}
 if(!S.asked&&!S.first)h+=`<div class="card" style="margin-top:1rem"><b class="t2">Qu’est-ce qui t’intéresse ?</b><div class="tiles" style="margin-top:.75rem">${['aqida','fiqh','arabe','comportement','rappels','hadith'].map(m=>`<button class="tile in" data-act="interet" data-m="${m}">${ic(MAT[m].ic)}<span>${MAT[m].fr}<small>${MAT[m].d}</small></span></button>`).join('')}</div><button class="btn t" data-act="interet" data-m="">Plus tard</button></div>`;
 if(due)h+=`<h2>Ce soir</h2><a class="card set" href="#cartes" style="padding:.75rem 1rem">${ic('cards')}<span class="mid"><b class="t2">${Math.min(5,due)} mot${due>1?'s':''} à revoir</b><br><span class="s">1 minute</span></span>${ic('right')}</a>`;
 if(ens.length)h+=`<h2>Ensuite<a href="#fil">Mon fil${ic('right')}</a></h2>${list(ens,{cal:1})}`;
 return{html:h,tab:'aujourdhui',titre:'Aujourd’hui'}};

function subsHtml(v){
 if(v.st===0)return `<div class="subs"><div class="no"><b class="t2">Pas de sous-titres pour cette vidéo</b><p class="s">Le titre est traduit. La voix est en arabe.</p><a class="chip" href="#explorer" data-act="trFilter">${ic('lang')}Voir les chaînes traduites</a></div></div>`;
 const i=Math.floor(P.pos*SUB.length*2)%SUB.length,l=SUB[i];
 return `<div class="subs" id="subs" data-i="${i}"><div class="hd"><span class="tag ex">Exemple de sous-titres</span><span class="tag">${v.st===2?'Arabe + français':'Arabe · traduction automatique'}</span></div>
 <div class="l1 ar">${l.w.map((w,k)=>`<button class="ar${S.words[w[0]]?' kp':''}" data-act="word" data-i="${i}" data-k="${k}">${w[0]}</button>`).join('')}</div><p class="l2">${l.fr}</p>${S.hint?'':`<p class="s" style="text-align:center">Touche un mot pour voir son sens.</p>`}</div>`}
function endHtml(v){const s=suite(v);let h='';
 if(P.q&&P.qi<P.q.length-1)return '';
 if(s.next)h+=`<div class="end"><p class="kick" style="margin-bottom:.5rem">La suite</p>${row(s.next)}<a class="btn play" href="#lecteur-${s.next.id}">${ic('play')}La suite · ${dur(s.next.d)}</a></div>`;
 if(s.loin.length)h+=`<h2>Plus loin</h2>${list(s.loin)}`;
 if(s.comp.length)h+=`<h2>Pour compléter</h2>${list(s.comp)}`;
 return h}
SCR.lecteur=(id,mode)=>{const v=V(id);if(!v)return SCR.aujourdhui();
 const refus=mode==='refus',offl=S.off&&S.dl[id]!==100,im=IMG[id];
 if(P.id!==id||P.mode!==mode){const q=mode&&mode.startsWith('c-')?(C(mode.slice(2))||{q:null}).q:null,cc=q&&q.includes(id)?q:null;
  P={id,mode,pos:(S.pos[id]||0)<.98?S.pos[id]||0:0,playing:!refus&&!offl,wait:offl,ended:false,q:cc,qi:cc?cc.indexOf(id):0};S.mini=null;S.last=id;S.first=false}
 else if(offl){P.playing=false;P.wait=true}
 else if(refus)P.playing=false;
 else if(P.wait){P.wait=false;P.playing=true}
 if(!refus&&!offl)P.wait=false;
 S.mini=null;
 const dlp=S.dl[id],bk=v.b&&LIV[v.b];
 let over='';
 if(refus)over=`<div class="msg">${ic('retry')}<b class="t2">YouTube ne répond pas pour l’instant.</b><button class="mb" data-act="retry" data-id="${id}">Réessayer</button><button class="ml" data-act="tomorrow" data-id="${id}">Prévoir pour demain</button></div>`;
 else if(offl)over=`<div class="msg">${ic('off')}<b class="t2">Pas de réseau.</b><p style="font-size:.9375rem;color:#C5D2CF">La leçon reprendra toute seule.</p><button class="mb" data-act="goDl">Mes téléchargements</button></div>`;
 else if(P.ended)over=`<div class="msg" style="background:#0A1415E6">${ic('ok')}<b class="t2">${P.q?'Compilation terminée':'Leçon terminée'}</b><button class="ml" data-act="replay">Revoir</button></div>`;
 let h=`<div class="pl${P.playing?' playing':''}" id="pl"><span class="th${im.length>1?' live':''}" style="background-image:url(${im[0]})">${im.map((u,i)=>`<span class="fr${i?'':' on'}" style="background-image:url(${u})"></span>`).join('')}</span>
 <div class="ov"><button class="ib tl" data-act="back" aria-label="Réduire">${ic('down')}</button><button class="ib tr" data-act="pip" aria-label="Petite fenêtre">${ic('pip')}</button>
 ${over?'':`<button class="big" data-act="toggle" aria-label="Lecture ou pause"><span id="ppi">${ic(P.playing?'pause':'play')}</span></button>
 <div class="bar"><span id="pt">${clock(P.pos*v.d)}</span><button class="tk" data-act="seek" aria-label="Avancer dans la leçon"><i><b id="pb" style="width:${P.pos*100}%"></b></i></button><span>${clock(v.d)}</span></div>`}</div>${over}</div>`;
 h+=offl?`<div class="subs"><div class="no"><span class="tag ex">Essai de la maquette</span><button class="chip" data-act="netBack">${ic('retry')}Le réseau revient</button></div></div>`:P.ended||refus?'':subsHtml(v);
 h+=`<div class="inf">${P.q?`<p class="kick" style="margin-bottom:.375rem">${esc(C(v.x).fr)} · extrait ${P.qi+1} sur ${P.q.length}</p>`:''}<p class="t1">${esc(v.fr)}</p><p class="ar">${esc(v.ar)}</p>
 <a class="who" href="#savant-${v.s}">${esc(SAV[v.s].fr)}${ic('right').replace('class="i"','class="i go"')}</a>
 ${bk?`<a class="card set" href="#livre-${v.b}" style="padding:.5rem 1rem;margin-bottom:.5rem">${ic('book')}<span class="mid"><b class="t2 clip1">${esc(bk.fr)}</b><span class="s">Leçon ${v.n}</span></span>${ic('right')}</a>`:''}
 <div class="acts"><button class="${kept(id)?'on kp':''}" data-act="keep" data-id="${id}">${ic('keep')}${kept(id)?'Gardé':'Garder'}</button><button data-act="day" data-id="${id}">${ic('cal')}Prévoir</button><button class="${dlp===100?'on':''}" data-act="dl" data-id="${id}" id="dlb">${ic(dlp===100?'check':dlp==='wait'?'clock':'dl')}<span>${dlp===100?'Téléchargé':dlp==='wait'?'En attente':dlp?dlp+' %':'Télécharger'}</span></button><button data-act="share" data-id="${id}">${ic('share')}Partager</button></div>
 ${P.ended?endHtml(v):(()=>{const s=suite(v);return s.next&&!P.q?`<h2>Ensuite</h2>${row(s.next)}`:''})()}
 ${P.q?`<h2>Dans cette compilation</h2><div class="list">${P.q.map(V).map((x,i)=>`<a class="les${i<P.qi?' dn':i===P.qi?' nx':''}" href="#lecteur-${x.id}-${mode}"><span class="n">${i<P.qi?ic('check'):i+1}</span><span class="mid" style="flex:1;min-width:0"><b class="t2 clip1">${esc(x.fr)}</b><span class="s clip1">${sub(x)} · ${dur(x.d)}</span></span></a>`).join('')}</div>`:''}</div>`;
 return{html:h,tabs:false,flush:true,cls:'lec',titre:v.fr}};

SCR.explorer=()=>{const f=S.filt;
 const chip=(k,lab,val)=>`<button class="chip${val?' on':''}" data-act="filt" data-k="${k}">${val||lab}${ic('down')}</button>`;
 const tog=(k,lab,icn)=>`<button class="chip${f[k]?' on':''}" data-act="ftog" data-k="${k}">${ic(icn)}${lab}</button>`;
 let h=`<h1 style="margin-top:.75rem">Explorer</h1><label class="field" style="margin-top:.875rem">${ic('search')}<input id="q" type="search" placeholder="Un sujet, un livre, un savant" value="${esc(S.q)}" autocomplete="off" aria-label="Chercher"></label>
 <div class="chips" style="margin-top:.5rem">${chip('m','Matière',f.m&&MAT[f.m].fr)}${tog('v','On voit le savant','eye')}${chip('du','Durée',f.du!=null&&DUR[f.du][0])}${chip('s','Savant',f.s&&SAV[f.s].fr)}${chip('b','Livre',f.b&&LIV[f.b].fr)}${tog('tr','Chaîne traduite','lang')}${chip('niv','Niveau',f.niv&&NIV[f.niv])}</div><div id="exb">${exBody()}</div>`;
 return{html:h,tab:'explorer',titre:'Explorer'}};
function exBody(){
 if(active()){const r=results(),cq=norm(S.q.trim()),cs=cq&&!Object.keys(S.filt).length?CMP.filter(c=>norm(c.fr+' '+c.ar+' '+c.kw.join(' ')).includes(cq)):[];return `${cs.length?`<h2>Compilations</h2><div class="list">${cs.map(compRow).join('')}</div>`:''}<h2>${r.length||'Aucune'} leçon${r.length>1?'s':''}<button data-act="fclear">Effacer</button></h2>${r.length?list(r):empty('search','Rien avec ces filtres.','Retire un filtre pour voir plus de leçons.',`<button class="btn q" data-act="fclear">Tout effacer</button>`)}`}
 return `<h2>Matières</h2><div class="tiles">${Object.keys(MAT).filter(m=>m!=='coran').map(m=>`<a class="tile" href="#sujet-${m}">${ic(MAT[m].ic)}<span>${MAT[m].fr}<small>${MAT[m].d}</small></span></a>`).join('')}<a class="tile" href="#coran">${ic('wave')}<span>Coran<small>${MAT.coran.d}</small></span></a></div>
 <h2>Livres expliqués<a href="#livres">Par niveau${ic('right')}</a></h2><div class="hs">${Object.keys(LIV).map(b=>`<a class="bk" href="#livre-${b}"><span class="cov rq">${LIV[b].ar}</span><b class="clip2">${esc(LIV[b].fr)}</b><span class="s clip1">${esc(SAV[LIV[b].s].fr)}</span></a>`).join('')}</div>
 <h2>Courts<a href="#courts">Tout voir${ic('right')}</a></h2><div class="hs">${VID.filter(v=>v.sh).slice(0,4).map((v,i)=>`<a href="#courts-${v.id}" style="width:7.5rem"><span class="th" style="aspect-ratio:9/14;background-image:url(${IMG[v.id][0]})"><span class="bd du">${dur(v.d)}</span></span><b class="clip2" style="display:block;margin-top:.5rem;font-size:.875rem;line-height:1.2rem">${esc(v.fr)}</b></a>`).join('')}</div>
 <h2>Compilations<a href="#compilations">Tout voir${ic('right')}</a></h2><div class="list">${['priere1','arabe1'].map(C).map(compRow).join('')}</div>
 <h2>Savants</h2><div class="hs">${Object.keys(SAV).slice(0,10).map(s=>`<a class="sv" href="#savant-${s}"><span class="nm rq">${SAV[s].ar}</span>${esc(SAV[s].fr)}</a>`).join('')}</div>`}
const compRow=c=>`<div class="row"><a class="row" href="#lecteur-${c.q[0]}-c-${c.id}" style="padding:0;flex:1;min-width:0"><span class="th" style="background-image:url(${IMG[c.q[c.im||0]][0]})"><span class="bd du">${dur(cdur(c))}</span></span><span class="mid"><b class="t2">${esc(c.fr)}</b><span class="s clip1">${c.q.length} extraits à la suite</span></span>${ic('play')}</a></div>`;

SCR.sujet=m=>{if(!MAT[m])return SCR.explorer();const l=tri(VID.filter(v=>v.m===m&&!v.b)),bs=Object.keys(LIV).filter(b=>LIV[b].m===m),c=CMP.filter(x=>x.m===m);
 let h=head(MAT[m].fr,{kick:MAT[m].d});
 if(c.length)h+=`<h2>Compilations</h2><div class="list">${c.map(compRow).join('')}</div>`;
 if(bs.length)h+=`<h2>Livres</h2><div class="list">${bs.map(bookRow).join('')}</div>`;
 h+=`<h2>Leçons</h2>${list(l)}`;
 return{html:h,tab:'explorer',titre:MAT[m].fr}};
const bookProg=b=>{const l=lessons(b),d=l.filter(v=>S.done[v.id]).length;return{d,tot:LIV[b].tot,p:Math.round(d/LIV[b].tot*100)}};
const bookRow=b=>{const k=LIV[b],p=bookProg(b);return `<a class="set" href="#livre-${b}"><span class="cov sm rq">${k.ar.split(' ').slice(0,2).join(' ')}</span><span class="mid"><b class="t2 clip1">${esc(k.fr)}</b><span class="s clip1">${esc(SAV[k.s].fr)} · ${k.tot} leçons</span></span>${p.d?`<span class="ring" style="--p:${Math.max(p.p,4)}" data-t="${p.d}"></span>`:ic('right')}</a>`};
SCR.livres=()=>{let h=head('Livres expliqués',{kick:'Un livre, un savant, du début à la fin'})+`<label class="field" style="margin-top:.875rem">${ic('search')}<input id="lq" type="search" placeholder="Chercher un livre" autocomplete="off" aria-label="Chercher un livre"></label><div id="lvb">${livBody('')}</div>`;return{html:h,tab:'explorer',titre:'Livres expliqués'}};
function livBody(q){q=norm(q);let h='';for(const n of[1,2,3,0]){const bs=Object.keys(LIV).filter(b=>LIV[b].niv===n&&(!q||norm(LIV[b].fr+' '+LIV[b].ar+' '+LIV[b].sub+' '+SAV[LIV[b].s].fr).includes(q)));if(bs.length)h+=`<h2>${NIV[n]}</h2><div class="list">${bs.map(bookRow).join('')}</div>`}
 return h||empty('book','Aucun livre trouvé.','Essaie un autre mot.')}
SCR.livre=b=>{const k=LIV[b];if(!k)return SCR.livres();const l=lessons(b),nx=nextLesson(b),st=S.books[b]||{},p=bookProg(b);
 let rows='',prev=0;for(const v of l){if(v.n>prev+1)rows+=`<div class="les gap"><span class="n">…</span><span>${v.n-prev-1===1?'Leçon '+(prev+1):'Leçons '+(prev+1)+' à '+(v.n-1)}</span></div>`;
  rows+=`<a class="les${S.done[v.id]?' dn':nx&&nx.id===v.id?' nx':''}" href="#lecteur-${v.id}"><span class="n">${S.done[v.id]?ic('check'):v.n}</span><span class="mid" style="flex:1"><b class="t2">Leçon ${v.n}</b><br><span class="s">${dur(v.d)}${S.dl[v.id]===100?' · téléchargée':''}${S.pos[v.id]>.02&&!S.done[v.id]?' · en cours':''}</span></span>${ic('play')}</a>`;prev=v.n}
 if(prev<k.tot)rows+=`<div class="les gap"><span class="n">…</span><span>Leçons ${prev+1} à ${k.tot}</span></div>`;
 let h=head(esc(k.fr),{kick:esc(k.sub)})+`<div style="display:flex;gap:1rem;align-items:center;margin:1rem 0"><span class="cov rq" style="width:6.5rem;font-size:1.25rem;flex:none">${k.ar}</span><div style="flex:1;min-width:0"><a class="who" href="#savant-${k.s}" style="min-height:2.75rem">${esc(SAV[k.s].fr)}${ic('right').replace('class="i"','class="i go"')}</a>
 <p style="display:flex;gap:.375rem;flex-wrap:wrap">${k.niv?`<span class="tag">${NIV[k.niv]}</span>`:''}<span class="tag">${MAT[k.m].fr}</span></p><p class="s" style="margin-top:.5rem">${p.d} sur ${k.tot} leçons</p></div></div>
 ${nx?`<a class="btn play" href="#lecteur-${nx.id}">${ic('play')}${entame(nx)?'Reprendre':p.d?'Leçon suivante':'Commencer'} · leçon ${nx.n}</a>`:`<div class="btn q">${ic('check')}Tu es à jour</div>`}
 <div class="pair" style="margin-top:.5rem"><button class="chip${st.have?' on':''}" data-act="have" data-b="${b}" style="flex:1;justify-content:center">${ic(st.have?'check':'book')}J’ai le livre</button><button class="chip" data-act="find" data-b="${b}" style="flex:1;justify-content:center">${ic('link')}Trouver le livre</button></div>
 <button class="set${st.follow?' on':''}" data-act="follow" data-b="${b}" style="margin-top:.5rem">${ic('fil')}<span class="mid"><b class="t2">Suivre ce livre</b><br><span class="s">La leçon suivante arrive dans ton fil</span></span><span class="sw"></span></button>
 <h2>Leçons</h2><div class="list">${rows}</div>`;
 return{html:h,tab:'explorer',titre:k.fr}};
SCR.savant=s=>{const k=SAV[s];if(!k)return SCR.explorer();const l=tri(VID.filter(v=>v.s===s&&!v.b)),bs=Object.keys(LIV).filter(b=>LIV[b].s===s),first=tri(VID.filter(v=>v.s===s&&!S.done[v.id]))[0];
 let h=head(esc(k.fr),{right:`<button class="chip${S.suiv[s]?' on':''}" data-act="suivre" data-s="${s}" style="margin-right:.5rem">${S.suiv[s]?ic('check')+'Suivi':'Suivre'}</button>`}).replace('<h1>','<div class="calli rq" style="margin:.5rem 0 1rem">'+k.ar+'</div><h1>')+
 `<div class="ban note" style="margin:.75rem 0"><span class="mid"><span class="tag ex">Maquette</span> Les vraies preuves viendront du projet Savants.</span></div>
 ${first?`<a class="btn play" href="#lecteur-${first.id}">${ic('play')}Commencer par une leçon</a>`:''}
 <h2>Pourquoi lui faire confiance<span class="tag ex">Exemple</span></h2>
 <div class="card list" style="padding:.25rem 1rem"><div class="set">${ic('ok')}<span class="mid"><b class="t2">Qui a témoigné pour lui</b><br><span class="s">Le nom du savant, ses mots, la source</span></span></div><button class="set" data-act="proof">${ic('link')}<span class="mid"><b class="t2">Voir la source</b><br><span class="s">Livre ou enregistrement, page ou minute</span></span>${ic('right')}</button></div>
 <p class="s" style="margin-top:.5rem">Rien n’est encore prouvé ici : cette partie montre seulement la forme. Durus n’écrit aucune preuve lui-même.</p>`;
 if(bs.length)h+=`<h2>Livres expliqués</h2><div class="list">${bs.map(bookRow).join('')}</div>`;
 if(l.length)h+=`<h2>Leçons</h2>${list(l)}`;
 const ex=SEG.filter(v=>v.s===s);if(ex.length)h+=`<h2>Extraits</h2>${list(ex)}`;
 return{html:h,tab:'explorer',titre:k.fr}};
SCR.compilations=()=>({html:head('Compilations',{kick:'Des extraits courts, à la suite, par sujet'})+`<div class="list" style="margin-top:1rem">${CMP.map(compRow).join('')}</div>`,tab:'explorer',titre:'Compilations'});
SCR.coran=()=>({html:head('Coran',{kick:'Récitations'})+`<label class="field" style="margin-top:.875rem">${ic('search')}<input id="cq" type="search" placeholder="Une sourate, un récitateur" autocomplete="off" aria-label="Chercher une sourate"></label><div id="crb">${corBody('')}</div>`,tab:'explorer',titre:'Coran'});
function corBody(q){q=norm(q);const l=VID.filter(v=>v.k==='r'&&(!q||norm(v.fr+' '+v.ar+' '+SAV[v.s].fr+' '+SAV[v.s].ar).includes(q)));return l.length?`<div style="margin-top:.75rem">${list(l)}</div>`:empty('wave','Aucune récitation trouvée.','Essaie le nom d’une sourate.')}
SCR.courts=id=>{const l=VID.filter(v=>v.sh),v=V(id)&&V(id).sh?V(id):l[0],i=l.indexOf(v),nx=l[(i+1)%l.length],im=IMG[v.id],vert=!!v.vt;
 if(P.id!==v.id||P.mode!=='court'){P={id:v.id,mode:'court',pos:0,playing:true,ended:false};S.mini=null}
 return{tabs:false,flush:true,titre:'Courts',html:`<div class="sht" id="sht">${vert?im.map((u,k)=>`<span class="fr${k?'':' on'}" style="background-image:url(${u})"></span>`).join(''):`<span class="im" style="background-image:url(${im[0]});filter:blur(24px) brightness(.5);transform:scale(1.3)"></span>`+im.map((u,k)=>`<span class="fr im ct${k?'':' on'}" style="background-image:url(${u})"></span>`).join('')}<span class="sd"></span>
 <div class="tp"><button class="ib" data-act="back" aria-label="Retour">${ic('back')}</button><span>${i+1} / ${l.length}</span><button class="ib" data-act="toggle" aria-label="Lecture ou pause"><span id="ppi">${ic(P.playing?'pause':'play')}</span></button></div>
 <div class="side"><button class="ib${kept(v.id)?' on':''}" data-act="keep" data-id="${v.id}" aria-label="Garder">${ic('keep')}</button><button class="ib" data-act="share" data-id="${v.id}" aria-label="Partager">${ic('share')}</button></div>
 <div class="bt"><p class="t1">${esc(v.fr)}</p><p class="ar clip1">${esc(v.ar)}</p><a class="who" href="#savant-${v.s}">${esc(SAV[v.s].fr)}${ic('right').replace('class="i"','class="i go"')}</a>
 <div class="pr"><b id="pb" style="width:${P.pos*100}%"></b></div>
 <a class="btn${P.ended?'':' w'}" href="#courts-${nx.id}" id="snx">${ic('down')}Suivant</a></div></div>`}};

SCR.mots=()=>{const w=Object.entries(S.words),due=dueW(),app=w.filter(x=>x[1].st==='keep'),kn=w.filter(x=>x[1].st==='known');
 let h=`<h1 style="margin-top:.75rem">Mots</h1>`;
 if(!w.length)h+=empty('cards','Tes mots arabes arrivent ici.','Dans une leçon, touche un mot pour le garder.',`<a class="btn" href="#lecteur-v7">Voir une leçon</a>`);
 else{h+=due.length?`<div class="card" style="margin-top:1rem"><p class="kick">Ce soir</p><p class="t1" style="margin:.25rem 0 .875rem">${Math.min(5,due.length)} carte${due.length>1?'s':''} · 1 minute</p><a class="btn" href="#cartes">${ic('cards')}Réviser</a></div>`
  :`<div class="card set" style="margin-top:1rem;padding:.75rem 1rem">${ic('ok')}<span class="mid"><b class="t2">C’est tout pour ce soir.</b><br><span class="s">${app.length?'Tes cartes reviennent demain.':'Garde des mots dans une leçon pour en ajouter.'}</span></span></div>`;
  const li=(a,x)=>`<div class="set wrow"><span class="ar" style="font-size:1.5rem;width:5rem;text-align:right;flex:none">${a}</span><span class="mid"><b class="t2" style="display:block">${esc(x.fr)}</b>${x.b!==a?`<span class="s">vient de <span class="ar">${x.b}</span>${meme(x.fr,x.bf)?'':' · '+esc(x.bf)}</span>`:''}</span>${x.st==='keep'?`<button class="chip" data-act="know" data-w="${a}">Je le connais</button>`:`<span class="tag">${ic('check')}Connu</span>`}</div>`;
  if(app.length)h+=`<h2>À apprendre<span class="s">${app.length}</span></h2><div class="list">${app.map(x=>li(...x)).join('')}</div>`;
  if(kn.length)h+=`<h2>Connus<span class="s">${kn.length}</span></h2><div class="list">${kn.map(x=>li(...x)).join('')}</div>`}
 return{html:h,tab:'mots',titre:'Mots'}};
SCR.cartes=()=>{if(!CS){const q=dueW().slice(0,5).map(x=>x[0]);CS={q,i:0,flip:false,n:q.length}}
 const a=CS.q[CS.i],x=a&&S.words[a];let h=`<div class="top"><button class="ib" data-act="closeCards" aria-label="Fermer">${ic('x')}</button><span class="sp"></span></div>`;
 if(!x){h+=empty('ok','C’est tout pour ce soir.',CS.n?CS.n+' mot'+(CS.n>1?'s':'')+' revu'+(CS.n>1?'s':'')+'. À demain.':'Rien à revoir.',`<button class="btn" data-act="closeCards">Terminer</button>`)}
 else{const ex=SUB.find(l=>l.w.some(w=>w[0]===a));
  h+=`<div class="dots">${CS.q.map((_,i)=>`<i class="${i<=CS.i?'on':''}"></i>`).join('')}</div>
  <${CS.flip?'div':'button'} class="fc${CS.flip?' back':''}" data-act="flip"><span class="w ar">${a}</span>${CS.flip?`<span class="m">${esc(x.fr)}</span>${x.b!==a?`<span class="s">vient de <span class="ar">${x.b}</span>${meme(x.fr,x.bf)?'':' · '+esc(x.bf)}</span>`:''}${ex?`<span class="ar" style="font-size:1.25rem;margin-top:.75rem">${ex.w.map(w=>w[0]).join(' ')}</span><span class="s">${ex.fr}</span>`:''}`:`<span class="s">Touche pour voir le sens</span>`}</${CS.flip?'div':'button'}>
  ${CS.flip?`<div class="pair"><button class="btn q" data-act="grade" data-g="0">À revoir</button><button class="btn" data-act="grade" data-g="1">Je sais</button></div>`:`<button class="btn" data-act="flip">Voir le sens</button>`}`}
 return{html:h,tabs:false,titre:'Cartes du soir'}};

SCR.fil=()=>{const tab=S.filTab,f=S.filF;
 let h=`<h1 style="margin-top:.75rem">Mon fil</h1><div class="seg" style="margin-top:.875rem"><button class="${tab==='venir'?'on':''}" data-act="filTab" data-t="venir">À venir</button><button class="${tab==='fait'?'on':''}" data-act="filTab" data-t="fait">Déjà fait</button></div>`;
 if(tab==='venir'){
  h+=`<div class="chips" style="margin-top:.5rem">${[['tout','Tout'],['livres','Livres suivis'],['dl','Téléchargés']].map(x=>`<button class="chip${f===x[0]?' on':''}" data-act="filF" data-f="${x[0]}">${x[1]}</button>`).join('')}</div>`;
  if(f==='livres'){const bs=Object.keys(S.books).filter(b=>S.books[b].follow);h+=bs.length?`<div class="list" style="margin-top:.5rem">${bs.map(bookRow).join('')}</div>`:empty('book','Aucun livre suivi.','Choisis un livre : il avance ici, leçon par leçon.',`<a class="btn" href="#livres">Voir les livres</a>`)}
  else if(f==='dl'){const l=Object.keys(S.dl).filter(i=>S.dl[i]===100).map(V),at=Object.keys(S.dl).filter(i=>S.dl[i]!==100).map(V);h+=l.length||at.length?`${at.length?`<h2>${S.off?'En attente du réseau':'En cours'}</h2>${list(at)}${l.length?'<h2>Sur le téléphone</h2>':''}`:''}<div style="margin-top:.5rem">${list(l)}</div>`:empty('dl','Rien sur le téléphone.','Télécharge une leçon pour l’écouter sans réseau.',`<a class="btn" href="#explorer">Trouver une leçon</a>`)}
  else{const it=Object.keys(S.plan).map(V).filter(v=>!S.done[v.id]).sort((a,b)=>S.plan[a.id].t-S.plan[b.id].t);
   if(!it.length)h+=empty('fil','Rien de prévu.','Garde une leçon : elle arrive ici.',`<a class="btn" href="#explorer">Trouver une leçon</a>`);
   else{h+=`<div class="fil" style="margin-top:1rem">`;for(const d of[0,1,2,3,4,5,6,'later']){const l=it.filter(v=>S.plan[v.id].d===d);if(!l.length&&d!==0)continue;
    h+=`<div class="day${d===0?' td':d==='later'?' lt':''}"><h3>${d==='later'?'Plus tard':dayName(d)}${d==='later'?'':`<small>${dayDate(d)}</small>`}</h3>${l.length?l.map(v=>row(v,{cal:1})).join(''):`<p class="s" style="padding:.25rem 0 .5rem">Rien de prévu aujourd’hui.</p>`}</div>`}
    h+=`</div>`}}}
 else{const days=[...new Set(S.jr.map(e=>e.o))].sort((a,b)=>b-a),wk=weekOffs().filter(o=>o<=0&&dayDone(o)).length,nd=Object.keys(S.done).length,mn=Math.max(1,Math.round(Object.keys(S.done).reduce((a,i)=>a+(V(i)?V(i).d:C(i)?cdur(C(i)):0),0)/60)),qt=mn<90?mn:Math.round(mn/60),kn=Object.values(S.words).filter(x=>x.st==='known').length;
  if(!days.length)h+=empty('fil','Ta ligne commence aujourd’hui.','Chaque leçon finie s’ajoute ici.',`<a class="btn" href="#aujourdhui">Le cours d’aujourd’hui</a>`);
  else{h+=`<p class="t1" style="margin:1.25rem 0 .75rem">${wk} jour${wk>1?'s':''} cette semaine</p><div class="stat"><div><b>${nd}</b><span>${pl(nd,'leçon terminée','leçons terminées')}</span></div><div><b>${qt}</b><span>${(mn<90?'minute':'heure')+pl(qt,' écoutée','s écoutées')}</span></div><div><b>${kn}</b><span>${pl(kn,'mot connu','mots connus')}</span></div></div>`;
   const bs=Object.keys(LIV).filter(b=>bookProg(b).d);if(bs.length)h+=`<h2>Livres</h2><div class="list">${bs.map(bookRow).join('')}</div>`;
   h+=`<h2>Ligne du temps</h2><div class="fil">`;
   for(const o of days){h+=`<div class="day ${o===0?'td':'dn'}"><h3>${dayName(o)}<small>${dayDate(o)}</small></h3>`;
    for(const e of S.jr.filter(e=>e.o===o)){if(e.t==='v'){const v=V(e.id);h+=`<a class="ev" href="#lecteur-${v.id}">${ic('play')}<span class="clip1">${esc(v.fr)}</span></a>`}else if(e.t==='w')h+=`<div class="ev">${ic('cards')}${e.id} mot${e.id>1?'s':''} revu${e.id>1?'s':''}</div>`;else if(e.t==='c')h+=`<div class="ev">${ic('layers')}<span class="clip1">${esc(C(e.id).fr)}</span></div>`;else if(e.t==='b')h+=`<div class="ev">${ic('book')}Livre commencé : ${esc(LIV[e.id].fr)}</div>`}
    h+=`</div>`}
   h+=`</div><p class="priv" style="margin-top:.5rem">${ic('lock')}Visible par toi seul.</p>`}}
 return{html:h,tab:'fil',titre:'Mon fil'}};

SCR.reglages=()=>{const seg=(act,cur,opts)=>`<div class="seg">${opts.map(o=>`<button class="${cur===o[0]?'on':''}" data-act="${act}" data-v="${o[0]}">${o[1]}</button>`).join('')}</div>`;
 const sw=(act,on,icn,t,s)=>`<button class="set${on?' on':''}" data-act="${act}">${ic(icn)}<span class="mid"><b class="t2">${t}</b>${s?`<br><span class="s">${s}</span>`:''}</span><span class="sw"></span></button>`;
 return{tab:'aujourdhui',titre:'Réglages',html:head('Réglages')+`
 <h2>Apparence</h2>${seg('theme',S.theme,[['auto','Auto'],['light','Clair'],['dark','Sombre']])}
 <h2>Taille du texte</h2>${seg('scale',String(S.k),[['1','Normal'],['1.15','Grand'],['1.3','Très grand']])}
 <h2>Habitudes</h2><div class="list">${sw('rappel',S.rappel,'bell','Rappel du soir',S.rappel?'Une fois, à 21 h. Aucune relance.':'Éteint')}${sw('wifi',S.wifi,'dl','Télécharger en Wi-Fi seulement')}${sw('offline',S.off,'off','Mode hors ligne','Seulement les leçons téléchargées')}</div>
 <h2>Application</h2><div class="list">${S.upd?`<div class="set">${ic('ok')}<span class="mid"><b class="t2">Durus est à jour</b><br><span class="s">Version 2.1</span></span></div>`:`<div class="set" id="upd">${ic('up')}<span class="mid"><b class="t2">Version 2.1 prête</b><span class="bar" hidden style="display:block;height:.25rem;border-radius:9px;background:var(--ln);overflow:hidden;margin-top:.375rem"><i style="display:block;height:100%;width:0;background:var(--am);transition:width 1.2s linear"></i></span></span><button class="chip on" data-act="update">Installer</button></div>`}
 <div class="set">${ic('lock')}<span class="mid"><b class="t2">Ta progression reste sur ton téléphone</b><br><span class="s">Sans compte, sans publicité</span></span></div></div>
 <h2>Essai de la maquette</h2><div class="list"><button class="set" data-act="seed">${ic('fil')}<span class="mid"><b class="t2">Voir après 3 semaines</b></span>${ic('right')}</button><a class="set" href="#lecteur-v6-refus">${ic('retry')}<span class="mid"><b class="t2">Voir une panne de YouTube</b></span>${ic('right')}</a><button class="set" data-act="reset">${ic('trash')}<span class="mid"><b class="t2">Revenir au premier jour</b></span>${ic('right')}</button></div>`}};

/* ---------- feuilles, messages ---------- */
let sheetClose=null,toastT=0,toastAt=0;
/* le message prend sa place au-dessus des onglets et ne recouvre rien ; si une feuille est ouverte, il passe au-dessus d'elle */
const placeToast=()=>$('#toast').classList.toggle('haut',!$('#sheet').hidden);
function sheet(html,onClose){$('#sheet').innerHTML=`<div class="grab"></div>`+html;$('#sheet').hidden=false;$('#veil').hidden=false;$('#sheet').scrollTop=0;placeToast();sheetClose=onClose||null}
function closeSheet(){if($('#sheet').hidden)return;$('#sheet').hidden=true;$('#veil').hidden=true;placeToast();const f=sheetClose;sheetClose=null;if(f)f()}
function toast(t,lab,act,data){const e=$('#toast');e.innerHTML=`<span>${t}</span>`+(lab?`<button data-act="${act}" ${Object.entries(data||{}).map(([k,v])=>`data-${k}="${v}"`).join(' ')}>${lab}</button>`:'');e.hidden=false;toastAt=Date.now();placeToast();clearTimeout(toastT);if(!window.__freeze)toastT=setTimeout(()=>e.hidden=true,4000)}
function daySheet(id){const cur=S.plan[id]&&S.plan[id].d;
 sheet(`<h2>Quand ?</h2><div class="days">${[0,1,2,3,4,5,6].map(d=>`<button class="${cur===d?'on':''}" data-act="setDay" data-id="${id}" data-d="${d}">${d<2?dayName(d):cap(JR[dayAt(d).getDay()]).slice(0,3)+'.'}<small>${dayAt(d).getDate()} ${MOA[dayAt(d).getMonth()]}</small></button>`).join('')}<button class="${cur==='later'?'on':''}" data-act="setDay" data-id="${id}" data-d="later">Plus tard</button></div>${cur!=null?`<button class="btn t" data-act="unplan" data-id="${id}" style="margin-top:.5rem">${ic('x')}Retirer de mon fil</button>`:''}`)}
function setPlan(id,d){S.plan[id]={d,t:S.seq++}}
function dlRun(id){const w=window.__freeze?20:160,step=()=>{if(!(S.dl[id]>0))return;if(S.off){S.dl[id]='wait';save();return}
 S.dl[id]=Math.min(100,S.dl[id]+(window.__freeze?99:9));const here=route().n==='lecteur'&&P.id===id,b=here&&$('#dlb span');
 if(S.dl[id]>=100){save();if(here||(route().n==='fil'&&S.filF==='dl'))render();toast('Téléchargé. Disponible sans réseau.')}else{if(b)b.textContent=S.dl[id]+' %';setTimeout(step,w)}};setTimeout(step,w)}
function addJr(t,id){S.jr.push({o:0,t,id})}

/* ---------- actions ---------- */
const ACT={
 back(){const p=H[H.length-2];if(p&&p!=='#bienvenue')history.back();else go(route().n==='courts'?'#explorer':'#aujourdhui')},
 netBack(){if(S.off)ACT.offline()},
 skipWelcome(){S.first=false;location.hash='#explorer'},
 other(){const j=duJour();if(j)S.skip.push(j.v.id);if(!duJour())S.skip=[];render(true)},
 interet(d){S.asked=true;S.interet=d.m||null;render();toast(d.m?'C’est noté. Tu verras davantage de leçons « '+MAT[d.m].fr+' ».':'D’accord. Tu pourras choisir plus tard.')},
 update(d,el){const b=$('#upd');if(!b)return;el.disabled=true;el.textContent='…';const bar=$('.bar',b);bar.hidden=false;bar.style.display='block';requestAnimationFrame(()=>requestAnimationFrame(()=>$('i',bar).style.width='100%'));
  setTimeout(()=>{S.upd=true;save();render();toast('Durus est à jour.')},window.__freeze?50:1400)},
 keep(d){if(kept(d.id)){daySheet(d.id);return}if(S.plan[d.id]){delete S.plan[d.id].auto;render();toast('Gardé dans ton fil.','Choisir un jour','day',{id:d.id});return}setPlan(d.id,'later');render();toast('Gardé pour plus tard.','Choisir un jour','day',{id:d.id})},
 day(d){$('#toast').hidden=true;daySheet(d.id)},
 setDay(d){const dd=d.d==='later'?'later':+d.d;setPlan(d.id,dd);closeSheet();render();toast(dd==='later'?'Gardé pour plus tard.':'Prévu '+(dd<2?dayName(dd).toLowerCase():dayName(dd).toLowerCase()+' '+dayDate(dd))+'.')},
 unplan(d){delete S.plan[d.id];closeSheet();render();toast('Retiré de ton fil.','Annuler','keepBack',{id:d.id})},
 keepBack(d){setPlan(d.id,'later');$('#toast').hidden=true;render()},
 tomorrow(d){setPlan(d.id,1);location.hash='#fil';toast('Prévu pour demain.')},
 retry(d){P.id=null;go('#lecteur-'+d.id)},
 goDl(){S.filTab='venir';S.filF='dl';location.hash='#fil'},
 toggle(){if(P.ended){ACT.replay();return}P.playing=!P.playing;syncPlay()},
 replay(){if(P.q&&P.qi){go('#lecteur-'+P.q[0]+'-'+P.mode);return}P.pos=0;P.ended=false;P.playing=true;render()},
 seek(d,el,ev){const r=el.getBoundingClientRect();let x=ev&&ev.clientX?(ev.clientX-r.left)/r.width:Math.min(.97,P.pos+.3);P.pos=Math.max(0,Math.min(.985,x));P.ended=false;S.pos[P.id]=P.pos;tickDom();if(!P.playing){P.playing=true;syncPlay()}},
 pip(){if(P.ended||!P.id){toast('La leçon est terminée.');return}P.playing=true;S.mini=P.id;ACT.back()},
 miniToggle(){if(P.wait){toast('Pas de réseau. La leçon reprendra toute seule.');return}P.playing=!P.playing;renderMini()},
 miniClose(){P.playing=false;P.wait=false;S.mini=null;renderMini()},
 dl(d){const id=d.id;if(S.dl[id]===100){delete S.dl[id];render();toast('Retiré du téléphone.');return}
  if(S.dl[id]==='wait'){delete S.dl[id];render();toast('Téléchargement annulé.');return}
  if(S.dl[id])return void toast('Téléchargement en cours.');
  if(S.off){S.dl[id]='wait';render();toast('Pas de réseau : mis en attente. Il partira tout seul.');return}
  S.dl[id]=1;render();dlRun(id)},
 share(d){const v=V(d.id),was=P.playing;P.playing=false;syncPlay();
  sheet(`<h2>Partager cette leçon</h2><div class="shr"><span class="th" style="background-image:url(${IMG[v.id][0]})"></span><div class="bx"><p class="rq">${SAV[v.s].ar}</p><p class="t2">${esc(v.fr)}</p><p class="mk"><i></i><b>Durus</b><span>${esc(SAV[v.s].fr)}</span></p></div></div>
  <button class="btn" data-act="shareImg" style="margin-top:1rem">${ic('share')}Partager l’image</button><button class="btn t" data-act="copy" data-id="${v.id}">${ic('copy')}Copier le lien</button>`,()=>{if(was){P.playing=true;syncPlay()}})},
 shareImg(){closeSheet();toast('Image prête. Choisis à qui l’envoyer.')},
 copy(d){try{navigator.clipboard&&navigator.clipboard.writeText('https://youtu.be/'+(YT[d.id]||V(d.id).y+'?t='+V(d.id).t)).catch(()=>{})}catch(e){}closeSheet();toast('Lien copié.')},
 word(d){const w=SUB[d.i].w[d.k],l=SUB[d.i],was=P.playing,st=S.words[w[0]];P.playing=false;syncPlay();S.hint=true;
  sheet(`<div class="wd"><p class="w ar">${w[0]}</p><p class="m">${esc(w[1])}</p>${w[2]!==w[0]?`<p class="s">vient de <span class="ar">${w[2]}</span>${meme(w[1],w[3])?'':' · '+esc(w[3])}</p>`:''}<p class="ar" style="font-size:1.25rem;margin-top:1rem">${l.w.map(x=>x[0]).join(' ')}</p><p class="s">${l.fr}</p></div>
  ${st?`<div class="btn q">${ic('check')}${st.st==='known'?'Tu le connais':'Déjà gardé'}</div>`:`<button class="btn" data-act="keepWord" data-i="${d.i}" data-k="${d.k}">${ic('keep')}Garder</button><button class="btn t" data-act="knowWord" data-i="${d.i}" data-k="${d.k}">Je le connais</button>`}`,()=>{if(was&&route().n==='lecteur'){P.pos=Math.max(0,P.pos-.01);P.playing=true;syncPlay()}})},
 keepWord(d){const w=SUB[d.i].w[d.k];S.words[w[0]]={fr:w[1],b:w[2],bf:w[3],st:'keep',n:0};closeSheet();refreshSubs();toast('Gardé. Tu le reverras ce soir.','Mes mots','goto',{h:'#mots'})},
 knowWord(d){const w=SUB[d.i].w[d.k];S.words[w[0]]={fr:w[1],b:w[2],bf:w[3],st:'known',n:2};closeSheet();refreshSubs();toast('Noté : tu le connais.')},
 know(d){S.words[d.w].st='known';render();toast('Noté : tu le connais.')},
 goto(d){$('#toast').hidden=true;location.hash=d.h},
 trFilter(){S.filt={tr:true};S.q=''},
 filt(d){const k=d.k,f=S.filt,o=k==='m'?Object.keys(MAT).map(m=>[m,MAT[m].fr]):k==='s'?Object.keys(SAV).map(s=>[s,SAV[s].fr]):k==='b'?Object.keys(LIV).map(b=>[b,LIV[b].fr]):k==='du'?DUR.map((x,i)=>[i,x[0]]):[1,2,3].map(n=>[n,NIV[n]]);
  sheet(`<h2>${{m:'Matière',s:'Savant',b:'Livre',du:'Durée',niv:'Niveau'}[k]}</h2>${k==='niv'?'<p class="s" style="margin:-.25rem 0 .75rem">Connu seulement pour certains livres.</p>':''}<div class="chips wrap" style="margin:0;padding:0">${o.map(x=>`<button class="chip${String(f[k])===String(x[0])?' on':''}" data-act="fset" data-k="${k}" data-v="${x[0]}">${esc(x[1])}</button>`).join('')}</div>${f[k]!=null&&f[k]!==''?`<button class="btn t" data-act="fset" data-k="${k}" data-v="" style="margin-top:.5rem">${ic('x')}Enlever ce filtre</button>`:''}`)},
 fset(d){const k=d.k;if(d.v==='')delete S.filt[k];else S.filt[k]=(k==='du'||k==='niv')?+d.v:d.v;closeSheet();render()},
 ftog(d){S.filt[d.k]=!S.filt[d.k];if(!S.filt[d.k])delete S.filt[d.k];render()},
 fclear(){S.filt={};S.q='';render()},
 have(d){const b=S.books[d.b]=S.books[d.b]||{};b.have=!b.have;render();toast(b.have?'Parfait. Ouvre ton livre pendant la leçon.':'D’accord.')},
 find(d){const k=LIV[d.b];sheet(`<h2>Trouver « ${esc(k.fr)} »</h2><p class="s" style="margin:-.25rem 0 .5rem">Des liens simples. Durus ne gagne rien.</p><div class="list">${['Une librairie islamique','Amazon','Le lire en ligne, gratuitement'].map(t=>`<button class="set" data-act="vendor">${ic('link')}<span class="mid"><b class="t2">${t}</b></span><span class="tag ex">Exemple</span></button>`).join('')}</div>`)},
 vendor(){closeSheet();toast('Dans l’application, le site s’ouvre ici.')},
 follow(d){const b=S.books[d.b]=S.books[d.b]||{};b.follow=!b.follow;const n=nextLesson(d.b);if(b.follow&&n&&!S.plan[n.id]){setPlan(n.id,1);S.plan[n.id].auto=1}if(!b.follow)for(const v of lessons(d.b))if(S.plan[v.id]&&S.plan[v.id].auto)delete S.plan[v.id];if(b.follow&&!S.jr.some(e=>e.t==='b'&&e.id===d.b))addJr('b',d.b);render();toast(b.follow?(n?'Suivi. La leçon '+n.n+' est dans ton fil.':'Livre suivi.'):'Tu ne suis plus ce livre.',b.follow?'Voir':null,'goto',{h:'#fil'})},
 suivre(d){S.suiv[d.s]=!S.suiv[d.s];if(!S.suiv[d.s])delete S.suiv[d.s];render();toast(S.suiv[d.s]?'Suivi. Ses leçons passent en premier.':'Tu ne le suis plus.')},
 proof(){toast('Ici s’ouvre la source, quand le projet Savants l’envoie.')},
 flip(){if(!CS.flip){CS.flip=true;render()}},
 grade(d){const a=CS.q[CS.i],x=S.words[a];if(+d.g){x.n=(x.n||0)+1;x.rev=1;if(x.n>=2)x.st='known'}else CS.q.push(a);CS.i++;CS.flip=false;if(CS.i>=CS.q.length)addJr('w',CS.n);render()},
 closeCards(){CS=null;location.hash='#mots'},
 filTab(d){S.filTab=d.t;render()},
 filF(d){S.filF=d.f;render()},
 theme(d){S.theme=d.v;applyLook();render()},
 scale(d){S.k=+d.v;applyLook();render()},
 rappel(){S.rappel=!S.rappel;render();toast(S.rappel?'Rappel à 21 h, une seule fois par jour.':'Rappel éteint.')},
 wifi(){S.wifi=!S.wifi;render()},
 offline(){S.off=!S.off;let m='Mode hors ligne.';
  if(S.off){if(P.id&&P.playing&&!P.ended&&S.dl[P.id]!==100){P.playing=false;P.wait=true}for(const i in S.dl)if(S.dl[i]!==100)S.dl[i]='wait'}
  else{m='Le réseau est revenu.';const at=Object.keys(S.dl).filter(i=>S.dl[i]==='wait');for(const i of at){S.dl[i]=1;dlRun(i)}
   if(at.length)m+=' Le téléchargement part.';
   if(P.id&&P.wait&&!P.ended){P.wait=false;P.playing=true;if(route().n!=='lecteur')S.mini=P.id;m+=' La leçon reprend.'}}
  render();toast(m)},
 seed(){seed();P={id:null};CS=null;location.hash='#aujourdhui';render();toast('Voici Durus après 3 semaines.')},
 reset(){S=S0();save();P={id:null};CS=null;applyLook();location.hash='#bienvenue'},
 closeSheet(){closeSheet()}
};

/* ---------- lecture simulée ---------- */
const simDur=v=>Math.max(14,Math.min(40,v.d/6));
function syncPlay(){const pl=$('#pl');if(pl)pl.classList.toggle('playing',P.playing);const pp=$('#ppi');if(pp)pp.innerHTML=ic(P.playing?'pause':'play');renderMini()}
function refreshSubs(){const s=$('#subs');if(s&&P.id){const d=document.createElement('div');d.innerHTML=subsHtml(V(P.id));s.replaceWith(d.firstChild)}}
function tickDom(){const v=V(P.id);if(!v)return;const pb=$('#pb'),pt=$('#pt');if(pb)pb.style.width=P.pos*100+'%';if(pt)pt.textContent=clock(P.pos*v.d);
 const s=$('#subs');if(s&&v.st&&!$('#sheet:not([hidden])')){const i=Math.floor(P.pos*SUB.length*2)%SUB.length;if(+s.dataset.i!==i)refreshSubs()}}
function finish(){const v=V(P.id);P.playing=false;P.ended=true;P.pos=1;S.pos[v.id]=1;if(v.x){if(P.q&&P.qi===P.q.length-1&&!S.done[v.x]){S.done[v.x]=1;addJr('c',v.x)}}else if(!S.done[v.id]){S.done[v.id]=1;addJr('v',v.id)}delete S.plan[v.id];S.first=false;S.skip=[];save();
 if(S.mini&&P.q&&P.qi<P.q.length-1){const n=P.q[P.qi+1];P={...P,id:n,qi:P.qi+1,pos:0,playing:true,ended:false};S.mini=n;S.last=n;renderMini();return}
 if(S.mini){S.mini=null;renderMini();toast('Leçon terminée.','La suite','goto',{h:lk(v)});if(['aujourdhui','fil'].includes(route().n))render();return}
 if(P.mode==='court'){const b=$('#snx');if(b)b.classList.remove('w');syncPlay();return}
 if(P.q&&P.qi<P.q.length-1){go('#lecteur-'+P.q[P.qi+1]+'-'+P.mode);return}
 render();$('#view').scrollTop=0}
let fc=0;
setInterval(()=>{if(window.__freeze)return;fc++;
 if(fc%10===0)$$('.live').forEach(t=>{const f=$$('.fr',t);if(f.length<2)return;if(t.closest('#pl')&&!P.playing)return;const i=f.findIndex(x=>x.classList.contains('on'));f[i].classList.remove('on');f[(i+1)%f.length].classList.add('on')});
 if(fc%10===5){const s=$('#sht');if(s&&P.playing){const f=$$('.fr',s);if(f.length>1){const i=f.findIndex(x=>x.classList.contains('on'));f[i].classList.remove('on');f[(i+1)%f.length].classList.add('on')}}}
 if(!P.id||!P.playing||P.ended)return;const v=V(P.id);P.pos+=.25/(P.mode==='court'?9:simDur(v));if(P.pos>=1){finish();return}S.pos[P.id]=P.pos;tickDom();if(fc%8===0)save()},250);

/* ---------- rendu ---------- */
/* adresses : #nom-id-mode, lettres, chiffres et tirets seulement (claude.ai). Les anciennes avec « / » sont converties. */
const propre=h=>(h||'').replace(/\//g,'-');
const route=()=>{const a=propre(location.hash).slice(1).split('-');return{n:a[0],a:a[1],b:a.slice(2).join('-')||undefined}};
let H=[],rep=false; /* chemin suivi dans la maquette */
function go(h){if(h===location.hash){render();return}rep=true;location.replace(h)} /* change d'écran sans ajouter de pas en arrière */
function applyLook(){const dark=S.theme==='dark'||(S.theme==='auto'&&matchMedia('(prefers-color-scheme:dark)').matches);document.documentElement.dataset.theme=dark?'dark':'light';document.documentElement.style.setProperty('--k',S.k)}
function renderMini(){const m=$('#mini'),r=route().n;$('#phone').classList.toggle('avecmini',!!S.mini);if(!S.mini||r==='lecteur'||r==='courts'||r==='cartes'||r==='bienvenue'){m.hidden=true;return}const v=V(S.mini);m.hidden=false;
 m.innerHTML=`<a href="${lk(v)}" aria-label="Rouvrir la leçon"><span class="th" style="background-image:url(${IMG[v.id][0]})"></span><span class="clip1" style="flex:1">${esc(v.fr)}</span></a><button class="ib" data-act="miniToggle" aria-label="Lecture ou pause">${ic(P.playing?'pause':'play').replace('class="i"','class="i pp"')}</button><button class="ib" data-act="miniClose" aria-label="Fermer">${ic('x')}</button>`}
let lastRoute='';
function render(anim){let r=route();if(!SCR[r.n]||(r.n==='lecteur'&&!V(r.a))||(r.n==='bienvenue'&&!S.first)){go(S.first&&r.n!=='bienvenue'?'#bienvenue':'#aujourdhui');return}
 const key=location.hash,same=key===lastRoute,view=$('#view'),top=view.scrollTop;
 if(r.n!=='lecteur'&&r.n!=='courts'&&P.id&&!S.mini){if(P.playing&&P.mode!=='court'&&!P.ended)S.mini=P.id;else if(P.mode==='court'||P.ended||!P.playing){P.playing=false}}
 if(r.n!=='cartes')CS=null;
 const o=SCR[r.n](r.a,r.b);
 view.innerHTML=`<div class="scr${o.flush?' flush':''}${o.cls?' '+o.cls:''}"${same&&!anim?' style="animation:none"':''}>${o.html}</div>`;
 view.scrollTop=same?top:0;lastRoute=key;
 $('#tabs').hidden=o.tabs===false;$$('#tabs a').forEach(a=>a.getAttribute('href')==='#'+o.tab?a.setAttribute('aria-current','page'):a.removeAttribute('aria-current'));
 renderMini();save();
 if(!same){if(Date.now()-toastAt>400)$('#toast').hidden=true;closeSheet();try{window.embed&&embed.emit({ecran:key,titre:o.titre})}catch(e){}}}
addEventListener('hashchange',()=>{if(location.hash.includes('/'))history.replaceState(null,'',propre(location.hash));
 const h=location.hash;if(rep){H[Math.max(0,H.length-1)]=h;rep=false}else if(H[H.length-2]===h)H.pop();else H.push(h);render()});
document.addEventListener('click',e=>{const l=e.target.closest('a[href^="#"]');if(!l)return;const n=l.getAttribute('href'),c=route().n;
 /* de vidéo en vidéo et de court en court : « Retour » sort du lecteur */
 if((c==='lecteur'||c==='courts')&&n.startsWith('#'+c+'-')){e.preventDefault();go(n)}});
document.addEventListener('click',e=>{const el=e.target.closest('[data-act]');if(e.target.id==='veil'){closeSheet();return}if(!el)return;const f=ACT[el.dataset.act];if(f){f(el.dataset,el,e);save()}});
document.addEventListener('input',e=>{const t=e.target;if(t.id==='q'){S.q=t.value;$('#exb').innerHTML=exBody();save()}else if(t.id==='lq')$('#lvb').innerHTML=livBody(t.value);else if(t.id==='cq')$('#crb').innerHTML=corBody(t.value)});
try{matchMedia('(prefers-color-scheme:dark)').addEventListener('change',applyLook)}catch(e){}
window.__reset=m=>{clearTimeout(toastT);if(m==='seed')seed();else{S=S0();save()}P={id:null};CS=null;lastRoute='';toastAt=0;H=[];applyLook();$('#toast').hidden=true;$('#sheet').hidden=true;$('#veil').hidden=true;sheetClose=null};
window.__state=()=>JSON.stringify(S)+JSON.stringify(P)+JSON.stringify(CS);
applyLook();
try{const h=window.embed&&embed.input&&embed.input()?.hash;if(h&&!location.hash)history.replaceState(null,'',propre(h))}catch(e){}
if(location.hash.includes('/'))history.replaceState(null,'',propre(location.hash));
if(!location.hash||!SCR[route().n])history.replaceState(null,'',S.first?'#bienvenue':'#aujourdhui');
H=[location.hash];
render();
