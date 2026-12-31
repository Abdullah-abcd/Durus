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
chemin:'<path d="M3 20h5v-5h5v-5h5V5h3"/>',
sun:'<circle cx="12" cy="12" r="4"/><path d="M12 2.500v2M12 19.500v2M2.500 12h2M19.500 12h2M5.300 5.300l1.400 1.400M17.300 17.300l1.400 1.400M5.300 18.700l1.400-1.400M17.300 6.700l1.400-1.400"/>',
text:'<path d="M4 18l4.500-11L13 18M5.500 14.500h6M15 18l3-7 3 7M16 16h4"/>',
bell:'<path d="M6 16.500V11a6 6 0 0 1 12 0v5.500l1.500 2h-15zM10 20.500a2.200 2.200 0 0 0 4 0"/>',
trash:'<path d="M5 7h14M10 7V4.500h4V7M7 7l1 13h8l1-13"/>',
link:'<path d="M14 5h5v5M19 5l-8 8M17 14v4.500a1.500 1.500 0 0 1-1.500 1.500h-10A1.500 1.500 0 0 1 4 18.500v-10A1.500 1.500 0 0 1 5.500 7H10"/>',
up:'<path d="M12 20V6M6.500 11.500L12 6l5.500 5.500M5 3.500h14"/>',
layers:'<path d="M12 4l8.500 4.500L12 13 3.500 8.500zM3.500 12.500L12 17l8.500-4.500M3.500 16.500L12 21l8.500-4.500"/>',
grid:'<rect x="4" y="4" width="6.500" height="6.500" rx="1.500"/><rect x="13.500" y="4" width="6.500" height="6.500" rx="1.500"/><rect x="4" y="13.500" width="6.500" height="6.500" rx="1.500"/><rect x="13.500" y="13.500" width="6.500" height="6.500" rx="1.500"/>',
filtre:'<path d="M4 7h16M7 12h10M10 17h4"/>',
tapis:'<rect x="6" y="3.500" width="12" height="17" rx="1.500"/><path d="M9 17.500V11c0-2 1.500-3 3-4.500 1.500 1.500 3 2.500 3 4.500v6.500z"/>',
ouvert:'<path d="M12 6.500C10 5 7 4.500 3.500 5v13c3.500-.5 6.500 0 8.500 1.500 2-1.500 5-2 8.500-1.500V5C17 4.500 14 5 12 6.500zM12 6.500v13"/>',
route:'<circle cx="6" cy="18" r="2"/><circle cx="18" cy="6" r="2"/><path d="M8 18h7a3 3 0 0 0 0-6H9a3 3 0 0 1 0-6h7"/>',
maison:'<path d="M4 11.500L12 5l8 6.500M6 10v9.500h12V10M10 19.500V14h4v5.500"/>',
horizon:'<path d="M3 18.500h18M6.500 18.500a5.500 5.500 0 0 1 11 0M12 6V3.500M5 9.500L3.500 8M19 9.500L20.500 8"/>',
sortie:'<path d="M14 4.500H6.500A1.500 1.500 0 0 0 5 6v12a1.500 1.500 0 0 0 1.500 1.500H14M10 12h10M16.500 8.500L20 12l-3.500 3.500"/>',
court:'<rect x="7" y="3" width="10" height="18" rx="2.500"/><path d="M11 9.500v5l3.500-2.500z"/>',
savant:'<path d="M4 20l1-4L16 5l3 3L8 19zM13.500 7.500l3 3M12 20h8"/>',
hasard:'<path d="M3.500 7H7l9 10h4.500M3.500 17H7l2.500-2.800M13 9.800L16 7h4.500M18 4.500L20.500 7 18 9.500M18 14.500l2.500 2.500-2.500 2.500"/>',
son:'<path d="M4 9.500v5h3.500L12 18.500v-13L7.500 9.500zM15.500 9a4.200 4.200 0 0 1 0 6M18 6.500a8 8 0 0 1 0 11"/>',
boucle:'<path d="M17 3.500L20 6.500l-3 3M20 6.500H8a4 4 0 0 0-4 4V12M7 20.500l-3-3 3-3M4 17.500h12a4 4 0 0 0 4-4V12"/>',
nuage:'<path d="M7 18.500a4 4 0 0 1-.5-8 5.500 5.500 0 0 1 10.600-1A4.500 4.500 0 0 1 17 18.500z"/>',
nuageoff:'<path d="M7 18.500a4 4 0 0 1-.5-8c.2-.8.6-1.500 1-2.100M10.500 6.200a5.500 5.500 0 0 1 6.600 3.300 4.500 4.500 0 0 1 3 7.300M16 18.500H7M4 4l16 16"/>',
croissant:'<path d="M19 14.500A8 8 0 1 1 10 4.500a6.500 6.500 0 0 0 9 10z"/>',
glisse:'<path d="M4 12h15M14 7l5 5-5 5M4 8v8"/>',
copy:'<rect x="8" y="8" width="12" height="12" rx="2.500"/><path d="M16 8V6.500A2.500 2.500 0 0 0 13.500 4h-7A2.500 2.500 0 0 0 4 6.500v7A2.500 2.500 0 0 0 6.500 16H8"/>'
};
const ic=n=>`<svg class="i" viewBox="0 0 24 24" aria-hidden="true">${ICONS[n]}</svg>`;
const $=(s,r=document)=>r.querySelector(s), $$=(s,r=document)=>[...r.querySelectorAll(s)];
const esc=s=>String(s).replace(/[&<>"]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c])).replace(/ ([?!:;»])/g,'\u00a0$1').replace(/« /g,'«\u00a0');

/* ---------- état ---------- */
const S0=()=>({first:true,asked:false,theme:'auto',k:1,pos:{},done:{},plan:{},words:{},books:{},suiv:{},dl:{},jr:[],upd:false,skip:[],interet:null,rappel:false,wifi:true,off:false,mini:null,filt:{},q:'',filTab:'venir',filF:'tout',last:null,seq:1,hint:false,mat:null,exT:0,vuM:{},nope:{},tir:null,tirH:{},src:null,chain:0,finie:null,motsNon:{},nv:null,nvMax:10,lent:false,son:'tel',faux:{},cv:{im:1,son:1,ph:1,auto:1},aideB:false,hij:null,ouv:null,evO:true,evX:{},essai:null});
let S=S0();
try{const j=sessionStorage.getItem('durus-maquette-2');if(j)S=Object.assign(S0(),JSON.parse(j))}catch(e){}
const save=()=>{try{sessionStorage.setItem('durus-maquette-2',JSON.stringify(S))}catch(e){}};
let P={id:null,pos:0,playing:false,ended:false,q:null};
let CS=null; /* séance de cartes */
function seed(){S=S0();Object.assign(S,{first:false,asked:true,ouv:jourCle(),finie:'v26',vuM:{aqida:1,comportement:1},interet:'aqida',hint:true,suiv:{uthaymin:1,mutlaq:1},books:{tawhid:{have:true,follow:true}},dl:{t2:100,v6:100},
 plan:{t2:{d:0,t:1},v6:{d:1,t:2},v10:{d:3,t:3},v24:{d:'later',t:4},v12:{d:'later',t:5}},seq:6,
 done:{v5:1,v27:1,v9:1,v23:1,t1:1,v18:1,v21:1,v19:1,v22:1,v20:1,v26:1},pos:{t2:.32},last:'t2',
 jr:[[-19,'v','v5'],[-18,'v','v27'],[-18,'w',3],[-16,'v','v9'],[-14,'v','v23'],[-12,'v','t1'],[-12,'b','tawhid'],[-11,'v','v18'],[-9,'v','v21'],[-8,'w',4],[-6,'v','v19'],[-5,'v','v22'],[-3,'v','v20'],[-3,'w',5],[-2,'w',5],[-1,'v','v26']].map(a=>({o:a[0],t:a[1],id:a[2]})),
 words:Object.fromEntries([[0,2,2],[1,1,2],[2,0,2],[2,2,3],[3,1,3],[0,0,0],[0,3,1],[1,2,0],[3,0,1],[3,3,0],[4,0,1]].map(([l,k,n])=>{const w=SUB[l].w[k];return [w[0],{fr:w[1],b:w[2],bf:w[3],st:n>1?'known':'keep',n,vu:1,v:LV[(l+k)%LV.length]}]}))});save()}

/* ---------- temps ---------- */
let NOW=new Date();
/* essai « Ramadan dans 10 jours » : 29/01/2027 (1er Ramadan 1448 = 08/02/2027 selon le calcul) */
function fixeNow(){NOW=S.essai==='ramadan'?new Date(2027,0,29,20):window.__now?new Date(window.__now):new Date()}
fixeNow();
const jourCle=()=>NOW.getFullYear()+'-'+(NOW.getMonth()+1)+'-'+NOW.getDate(),jourNum=()=>Math.floor((NOW-NOW.getTimezoneOffset()*6e4)/864e5);
const JR=['dimanche','lundi','mardi','mercredi','jeudi','vendredi','samedi'],MO=['janvier','février','mars','avril','mai','juin','juillet','août','septembre','octobre','novembre','décembre'];
const MOA=['janv.','févr.','mars','avr.','mai','juin','juil.','août','sept.','oct.','nov.','déc.'];
const cap=s=>s[0].toUpperCase()+s.slice(1);
const dayAt=o=>{const d=new Date(NOW);d.setDate(d.getDate()+o);return d};
const dayName=o=>o===0?'Aujourd’hui':o===1?'Demain':o===-1?'Hier':cap(JR[dayAt(o).getDay()]);
const dayDate=o=>{const d=dayAt(o);return d.getDate()+(d.getDate()===1?'er':'')+' '+MO[d.getMonth()]};
const dayDone=o=>S.jr.some(e=>e.o===o);
const weekOffs=()=>{const w=(NOW.getDay()+6)%7;return [0,1,2,3,4,5,6].map(i=>i-w)};

/* ---------- catalogue, classement, recommandations ---------- */
const V=id=>VID.find(v=>v.id===id)||SEG.find(v=>v.id===id)||(window.D4&&((D4.lecon&&D4.lecon(id))||(D4.v&&D4.v(id))))||undefined; /* maquette 4 : leçons du Chemin et du lecteur */
const vu=v=>!!S.done[v.id]||(S.pos[v.id]||0)>=.98||!!(v.x&&S.done[v.x]);
const lk=v=>S.done[v.id]&&v.x?'#lecteur-'+v.id:'#lecteur-'+v.id+(v.x?'-c-'+v.x:''); /* un extrait se rouvre dans sa compilation */
const dueW=()=>Object.entries(S.words).filter(x=>x[1].st==='keep'&&!x[1].rev); /* rev : déjà revu ce soir */
const entame=v=>{const p=S.pos[v.id]||0;return !S.done[v.id]&&p>.02&&p<.98};
const pl=(n,un,des)=>n>1?des:un;
const dur=s=>{if(s<60)return s+' s';const m=Math.round(s/60);return m<60?m+' min':Math.floor(m/60)+' h '+String(m%60).padStart(2,'0')};
const clock=s=>{s=Math.round(s);const h=Math.floor(s/3600),m=Math.floor(s%3600/60),x=String(s%60).padStart(2,'0');return h?h+':'+String(m).padStart(2,'0')+':'+x:m+':'+x};
const rang=c=>({V:0,F:1,P:1,T:2}[c]??1);
const score=v=>100*(2-rang(v.c))+20*(S.suiv[v.s]?1:0)+15*(S.interet===v.m?1:0)+10*(v.tr?1:0)-30*(S.done[v.id]?1:0)+facil(v);
const tri=l=>[...l].sort((a,b)=>score(b)-score(a)||VID.indexOf(a)-VID.indexOf(b));
const lessons=b=>VID.filter(v=>v.b===b).sort((a,b)=>a.n-b.n);
const nextLesson=b=>lessons(b).find(v=>!S.done[v.id]);
function duJour(){
 const free=v=>v&&!S.done[v.id]&&!S.skip.includes(v.id)&&(!S.off||S.dl[v.id]===100);
 const r=V(S.last);if(free(r)&&S.pos[r.id]>.02&&S.pos[r.id]<.98)return{v:r,why:'reprise'};
 const pl=Object.keys(S.plan).map(V).filter(free).sort((a,b)=>S.plan[a.id].t-S.plan[b.id].t);
 const p0=pl.find(v=>S.plan[v.id].d===0);if(p0)return{v:p0,why:S.plan[p0.id].auto?'livre':'plan'};
 for(const b in S.books)if(S.books[b].follow){const n=nextLesson(b);if(free(n)&&!S.plan[n.id])return{v:n,why:'livre'}}
 const pL=pl.find(v=>S.plan[v.id].d==='later');if(pL)return{v:pL,why:'tard'};
 const c=tri(VID.filter(v=>free(v)&&v.k!=='r'&&!v.sh&&!v.b&&v.d<=900));if(c[0])return{v:c[0],why:'choix'};
 const a=tri(VID.filter(v=>!S.done[v.id]&&(!S.off||S.dl[v.id]===100)));return a[0]?{v:a[0],why:'choix'}:null}
/* leçons d'une saison : jamais proposées en dehors de l'événement */
const SAISON=[[/ramadan|tar[âa]w[îi]h|رمضان|التراويح/i,['ramadan','nuits']],[/hajj|pèlerinage|’arafat|الحج|عرفة/i,['arafat','adha','dix','tachriq']]];
const horsSaison=v=>{const s=SAISON.find(x=>x[0].test(v.fr+' '+v.ar));if(!s)return false;const e=evenement();return!(e&&s[1].includes(e.e.id))};
function suite(v){
 const used=new Set([v.id]),ok=x=>!used.has(x.id)&&!vu(x)&&!S.nope[x.id]&&x.k!=='r'&&(!horsSaison(x)||horsSaison(v)&&x.m===v.m);let next=null;
 const prend=x=>{if(x)used.add(x.id);return x||null};
 if(v.b)next=lessons(v.b).find(x=>x.n>v.n&&ok(x));
 if(!next)next=tri(VID.filter(x=>ok(x)&&x.s===v.s&&x.m===v.m&&!(x.b&&x.n>1)))[0];
 prend(next);
 /* un autre savant sur le même sujet, dès que la réserve en a un */
 const autre=prend([...VID,...SEG].filter(x=>ok(x)&&x.m===v.m&&x.s!==v.s&&!(x.b&&x.n>1)).sort((a,b)=>score(b)-score(a))[0]);
 if(!next)next=prend(tri(VID.filter(x=>ok(x)&&x.m===v.m&&!x.b))[0]||tri(VID.filter(x=>ok(x)&&!x.b&&(VOISIN[v.m]||[]).includes(x.m)))[0]||tri(VID.filter(x=>ok(x)&&!x.b))[0]);
 const pick=(l,n)=>{const o=[],sv=new Set();for(const x of tri(l)){if(o.length>=n)break;if(!ok(x)||sv.has(x.s))continue;o.push(x);sv.add(x.s);used.add(x.id)}return o};
 const loin=pick(VID.filter(x=>x.m===v.m&&x.d>v.d&&!(x.b&&x.n>1)),autre?1:2);
 const comp=pick(VID.filter(x=>(VOISIN[v.m]||[]).includes(x.m)&&x.s!==v.s&&!x.b),2);
 return{next,autre,loin,comp}}
const C=id=>CMP.find(c=>c.id===id);
const cdur=c=>c.q.reduce((t,i)=>t+V(i).d,0);
/* recherche : mêmes lettres pour le français, l'arabe et les translittérations (’aqîda = aqida = 'aqeedah) */
const norm=s=>s.toLowerCase().normalize('NFD').replace(/(^|\s)[ldj]['’](?=\p{L})/gu,'$1').replace(/[\u0300-\u036f\u064b-\u0652\u0670\u0640’'‘ʿʾ`ʼ]/g,'').replace(/[أإآٱ]/g,'ا').replace(/ة/g,'ه').replace(/ى/g,'ي').replace(/[^\p{L}\p{N}]+/gu,' ')
 .replace(/ou|oo/g,'u').replace(/ee/g,'i').replace(/e[iy]/g,'ay').replace(/sh/g,'ch').replace(/dj/g,'j').replace(/([a-z])\1+/g,(m,c)=>m.length>2?m:c).trim();
const VIDE=new Set('la le les de des du l d un une et en sur au aux ce ces al as at ar an ad ach comment que quoi est'.split(' '));
const mots=s=>{const l=norm(s).split(' ').filter(Boolean),k=l.filter(w=>!VIDE.has(w));return(k.length?k:l).map(w=>/^[a-z]/.test(w)?w.replace(/^(.{3,})[sx]$/,'$1').replace(/^(.{4,})h$/,'$1'):w.replace(/^(وال|بال|لل|ال)(?=.{3})/,''))};
/* petits synonymes par matière : français, translittération, arabe */
const SYN={aqida:'croyance croire foi credo dogme aqida akida tawhid unicité iman islam sounna sunna chirk association monothéisme allah عقيدة توحيد إيمان شرك',
 priere:'prière prier salat namaz mosquée prosternation istikhara tarawih imam adhan rakat qibla fajr dhouhr asr maghrib icha صلاة سجود استخارة أذان',
 fiqh:'fiqh fikh droit règles jurisprudence halal haram ablutions woudou purification tahara jeûne siyam ramadan zakat aumône hajj pèlerinage oumra héritage فقه طهارة وضوء صيام زكاة حج أحكام',
 hadith:'hadith hadiths ahadith sunna sounna tradition prophète boukhari mouslim nawawi حديث أحاديث سنة',
 tafsir:'tafsir tafsîr exégèse coran sens sourate verset ayat تفسير قرآن سورة آية',
 comportement:'comportement caractère akhlaq adab moeurs morale médisance patience politesse éducation أخلاق أدب آداب غيبة',
 arabe:'arabe langue grammaire nahw sarf conjugaison irab vocabulaire عربية لغة نحو صرف إعراب',
 sira:'sira seerah biographie histoire prophète prophètes compagnons sahaba vie سيرة قصص صحابة أنبياء',
 famille:'famille mariage nikah divorce talaq parents enfants couple épouse mari أسرة نكاح زواج طلاق أولاد',
 audela:'audelà delà akhira mort tombe barzakh paradis jannah enfer résurrection jugement dernier آخرة موت قبر جنة نار قيامة',
 jahiliyya:'jahiliyya jahiliya ignorance coutumes superstition idoles innovation bida جاهلية بدعة',
 rappels:'rappel conseil exhortation cœur dhikr invocation doua repentir تذكير موعظة ذكر دعاء توبة',
 preches:'prêche sermon khoutba vendredi joumoua خطبة جمعة',coran:'coran quran récitation tilawa sourate قرآن تلاوة سورة'};
const SYW={};for(const m in MAT)SYW[m]=[...new Set(mots(SYN[m]+' '+MAT[m].fr))];
const synOk=(w,m)=>SYW[m].some(x=>w.length>2?x.startsWith(w):x===w);
const matDe=T=>T.length?Object.keys(MAT).filter(m=>T.every(w=>synOk(w,m))):[];
const trouve=(T,foin,m)=>{const h=norm(foin);return T.every(w=>h.includes(w)||(m&&synOk(w,m)))};
const DUR=[['Moins de 5 min',0,300],['5 à 15 min',300,900],['15 à 30 min',900,1800],['30 à 60 min',1800,3600],['Plus d’une heure',3600,1e9]];
function results(partout){const f=S.filt,T=S.q.trim()?mots(S.q):[],M=partout?null:S.mat,ms=matDe(T),rg=new Map();
 const l=tri(VID.filter(v=>(!M||v.m===M)&&(!f.b||v.b===f.b)&&(!f.s||v.s===f.s)&&(f.du==null||(v.d>=DUR[f.du][1]&&v.d<DUR[f.du][2]))&&(!f.v||v.c==='V')&&(!f.tr||v.tr)&&(!f.fa||facil(v)>0)&&(!window.D4||!D4.passe||D4.passe(v))&&(!f.niv||(v.b&&LIV[v.b].niv===f.niv))
  &&(!T.length||trouve(T,foin(v),v.m))));
 if(T.length)for(const v of l)rg.set(v.id,(ms.includes(v.m)?2:0)+(trouve(T,foin(v))?1:0));
 return T.length?l.map((v,i)=>[v,i]).sort((a,b)=>rg.get(b[0].id)-rg.get(a[0].id)||a[1]-b[1]).map(x=>x[0]):l}
const foin=v=>v.fr+' '+v.ar+' '+SAV[v.s].fr+' '+SAV[v.s].ar+' '+(v.b?LIV[v.b].fr+' '+LIV[v.b].sub+' '+LIV[v.b].ar:'')+' '+MAT[v.m].fr;
const active=()=>S.q.trim()||Object.values(S.filt).some(x=>x!=null&&x!==false&&x!=='');

/* ---------- morceaux ---------- */
function th(v,cls,live){const im=IMG[v.id],p=S.pos[v.id]||0,hx=S.off&&S.dl[v.id]!==100;
 return `<span class="th ${cls||''}${v.vt?' vt':''}${v.ni?' ni':''}${hx?' hx':''}${live&&im.length>1?' live':''}" style="background-image:url(${im[0]})">${live&&im.length>1?im.map((u,i)=>`<span class="fr${i?'':' on'}" style="background-image:url(${u})"></span>`).join(''):''}${nmc(v)}${hx?`<span class="bd ho">${ic('nuageoff')}</span>`:v.c==='V'&&!v.ni?`<span class="bd ey">${ic('eye')}${cls==='big'?'On voit le savant':''}</span>`:''}${v.dx?'':`<span class="bd du">${dur(v.d)}</span>`}${S.done[v.id]?`<span class="bd dn">${ic('check')}</span>`:p>.02?`<span class="pg" style="width:${p*100}%"></span>`:''}</span>`}
/* sans image : le nom du savant calligraphié sur le vert */
const nmc=v=>v.ni?`<span class="nmc rq">${v.cal||SAV[v.s].ar}</span>`:'';
const sub=v=>`${esc(SAV[v.s].fr)}${badge(v)}`;
const meme=(f,b)=>f===b||f.replace(/^(l’|le |la |les |une? )/,'')===b; /* même sens : ne pas le répéter */
const kept=id=>!!S.plan[id]&&!S.plan[id].auto; /* auto : posé par un livre suivi, pas gardé à la main */
function row(v,opt){opt=opt||{};const href=opt.href||lk(v);
 return `<div class="row${opt.cal?' rcal':''}"><a class="row" href="${href}" style="padding:0;flex:1;min-width:0">${th(v)}<span class="mid"><b class="t2 clip2">${esc(v.fr)}</b><span class="s clip1">${sub(v)}</span></span></a>${opt.cal?`<button class="ib" data-act="day" data-id="${v.id}" aria-label="Changer le jour">${ic('cal')}</button>`:`<button class="ib${kept(v.id)?' on':''}" data-act="keep" data-id="${v.id}" aria-label="${kept(v.id)?'Gardé, changer':'Garder pour plus tard'}">${ic('keep')}</button>`}</div>`}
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

/* ---------- le jour : date hégirienne (Umm al-Qura, calculée par le navigateur) et événements ---------- */
const HM=['Mouharram','Safar','Rabî’ al-Awwal','Rabî’ ath-Thânî','Joumâdâ al-Oûlâ','Joumâdâ ath-Thâniya','Rajab','Cha’bân','Ramadan','Chawwâl','Dhoul-Qi’da','Dhoul-Hijja'];
const HF=new Intl.DateTimeFormat('fr-FR-u-ca-islamic-umalqura-nu-latn',{day:'numeric',month:'numeric',year:'numeric'});
const hijBrut=d=>{const o={};for(const p of HF.formatToParts(d))o[p.type]=parseInt(p.value);return{d:o.day,m:o.month,y:o.year}};
/* le décalage vaut pour le mois en cours, puis revient au calcul */
const moisH=()=>{const h=hijBrut(NOW);return h.y+'-'+h.m};
const decal=()=>S.hij&&S.hij.mo===moisH()?S.hij.d:0;
const hij=o=>hijBrut(dayAt((o||0)+decal()));
const hijTxt=h=>h.d+(h.d===1?'er':'')+' '+HM[h.m-1]+' '+h.y;
/* occasions de FAITS-hegire.md §3. av : jours avant. ap : la date dépend de l'annonce. L'ordre départage deux événements du même jour. */
const EV=[
 {id:'fitr',nom:'Aïd al-Fitr',av:3,ap:1,t:h=>h.m===10&&h.d===1},{id:'adha',nom:'Aïd al-Adha',av:3,ap:1,t:h=>h.m===12&&h.d===10},
 {id:'arafat',nom:'Jour de ’Arafat',av:3,ap:1,t:h=>h.m===12&&h.d===9},{id:'achoura',nom:'Achoura',av:3,ap:1,t:h=>h.m===1&&h.d===10},
 {id:'tachriq',nom:'Jours de Tachriq',av:0,ap:1,t:h=>h.m===12&&h.d>10&&h.d<14},
 {id:'nuits',nom:'Dix dernières nuits',av:3,ap:1,t:h=>h.m===9&&h.d>20},{id:'dix',nom:'Dix jours de Dhoul-Hijja',av:3,ap:1,t:h=>h.m===12&&h.d<9},
 {id:'ramadan',nom:'Ramadan',av:10,ap:1,t:h=>h.m===9},
 {id:'blancs',nom:'Jours blancs',av:3,t:h=>h.m!==9&&h.d>12&&h.d<16&&!(h.m===12&&h.d===13)},
 {id:'chawwal',nom:'Six jours de Chawwâl',av:0,t:h=>h.m===10&&h.d>1}];
function evenement(){for(let o=0;o<11;o++){const h=hij(o);for(const e of EV)if(o<=e.av&&e.t(h))return{e,o}}
 return NOW.getDay()===5?{e:{id:'vendredi',nom:'Vendredi'},o:0}:null}
const evDelai=x=>x.o===0?'aujourd’hui':x.o===1?(x.e.ap?'demain environ':'demain'):'dans '+(x.e.ap?'environ ':'')+x.o+' jours';
const evVids=id=>(EVV[id]||[]).map(V).filter(v=>v&&!vu(v)&&v.d<=900&&(!S.off||S.dl[v.id]===100));
/* première ouverture de la journée : la carte ; ensuite, la puce seule */
function ouverture(){const k=jourCle();if(S.ouv!==k){S.ouv=k;const x=evenement();S.evO=!(x&&(S.evX[x.e.id]||0)>=2)}else S.evO=false}
function evHtml(){const x=evenement();if(!x)return '';const v=evVids(x.e.id)[0];
 if(v&&S.evO&&!S.mini)return `<div class="evc"><a class="th${v.ni?' ni':''}" href="#lecteur-${v.id}" data-ev="${x.e.id}" tabindex="-1" aria-hidden="true" style="background-image:url(${IMG[v.id][0]})">${v.ni?`<span class="nmc rq">${SAV[v.s].ar}</span>`:''}</a><span class="mid"><span class="s">${x.e.nom} · ${evDelai(x)}${/\d{4}$/.test(v.fr)?' <span class="tag ex">Exemple</span>':''}</span><b class="t2">${esc(v.fr)}</b><a class="lien" href="#lecteur-${v.id}" data-ev="${x.e.id}">${ic('play')}Regarder · ${dur(v.d)}</a></span><button class="ib" data-act="evNon" data-e="${x.e.id}" aria-label="Fermer">${ic('x')}</button></div>`;
 return `<button class="evp" data-act="evVoir">${ic('croissant')}<span>${x.e.nom} · ${evDelai(x)}</span></button>`}
/* ---------- le jour en trois pas ---------- */
function pasHtml(j){const vus=S.jr.filter(e=>e.o===0&&e.t==='v').map(e=>V(e.id)).filter(Boolean),d1=vus.length>0,v=d1?vus[vus.length-1]:j&&j.v,d2=S.jr.some(e=>e.o===0&&e.t==='w'),ml=v&&motsLecon(v).length,due=dueW().length;
 const p2=d2||ml||due,fini=d1&&(!p2||d2);if(!v)return '';
 const pt=(on,cur,t,href)=>{const c=`${on?'fa ':''}${cur?'cu':''}`,i=`<i>${on?ic('check'):''}</i><span>${t}</span>`;return href&&!on?`<a class="${c}" href="${href}">${i}</a>`:`<span class="${c}">${i}</span>`};
 return `<div class="pas${p2?'':' deux'}" aria-label="Le jour en trois pas">${pt(d1,!d1,'Regarder',lk(v))}${p2?pt(d2,d1&&!d2,ml||d2&&v.st?'Les mots de cette leçon':'Les cartes à revoir','#cartes'+(ml?'-'+v.id:'')):''}${pt(fini,false,'C’est fait')}</div>`}
SCR.aujourdhui=()=>{const j=duJour(),w=weekOffs();
 const ens=Object.keys(S.plan).map(V).filter(v=>!S.done[v.id]&&(!j||v.id!==j.v.id)).sort((a,b)=>{const da=S.plan[a.id].d,db=S.plan[b.id].d;return (da==='later'?99:da)-(db==='later'?99:db)||S.plan[a.id].t-S.plan[b.id].t}).slice(0,2);
 const WHY={reprise:'On reprend ici',plan:'Prévu aujourd’hui',livre:'Ton livre, la leçon suivante',tard:'Tu l’avais gardée',choix:dayDone(0)?'Fait pour aujourd’hui. Une de plus ?':'Le cours d’aujourd’hui'};
 let h=`<div class="top jr"><button class="hj" data-act="hijri"><b>${cap(JR[NOW.getDay()])} ${dayDate(0)}</b><span>${hijTxt(hij(0))}${ic('down')}</span></button><span class="sp"></span><a class="ib" href="#reglages" aria-label="Réglages${S.upd?'':', nouvelle version prête'}">${ic('gear')}${S.upd||S.first?'':'<i class="nou"></i>'}</a></div><h1>Aujourd’hui</h1>`;
 const rien=S.off&&!Object.values(S.dl).includes(100);
 h+=`<div class="week" aria-label="Ta semaine">${w.map((o,i)=>`<span class="${o===0?'td ':''}${dayDone(o)?'dn':''}"><i></i>${'LMMJVSD'[i]}</span>`).join('')}</div>`;
 h+=evHtml();
 if(!j&&rien)h+=empty('dl','Rien de téléchargé.','Reviens en ligne pour écouter une leçon ou la télécharger.',`<button class="btn" data-act="offline">Revenir en ligne</button>`);
 else if(!j)h+=empty('ok','Tout est vu.','Reviens demain, ou cherche une leçon.',`<a class="btn" href="#explorer">Explorer</a>`);
 else{const v=j.v,p=S.pos[v.id]||0,rest=Math.max(1,Math.round(v.d*(1-p)/60));
  h+=`<div class="hero"><p class="kick">${v.x&&S.pos[v.id]>.02?'Compilation · on reprend ici':WHY[j.why]}</p>
  <a href="${lk(v)}" style="display:block;margin-top:.5rem" aria-label="Regarder">${th(v,'big',1)}</a>
  <p class="t1">${esc(v.fr)}</p><p class="ar clip1">${esc(v.ar)}</p>
  <a class="who" href="#savant-${v.s}">${esc(SAV[v.s].fr)}${ic('right').replace('class="i"','class="i go"')}</a>
  <a class="btn play" href="${lk(v)}">${ic('play')}${p>.02&&p<.98?'Reprendre · il reste '+(v.d*(1-p)<60?Math.round(v.d*(1-p))+' s':rest+' min'):'Regarder · '+dur(v.d)}</a>
  <div class="pair" style="margin-top:.25rem"><button class="btn t" data-act="other">${ic('compass')}Autre chose</button><button class="btn t" data-act="day" data-id="${v.id}">${ic('cal')}Prévoir</button></div></div>`}
 h+=pasHtml(j);
 if(!S.asked&&!S.first)h+=`<div class="card" style="margin-top:1rem"><b class="t2">Qu’est-ce qui t’intéresse ?</b><div class="tiles" style="margin-top:.75rem">${['aqida','fiqh','arabe','comportement','priere','hadith'].map(m=>`<button class="tile in" data-act="interet" data-m="${m}">${ic(MAT[m].ic)}<span>${MAT[m].fr}<small>${MAT[m].d}</small></span></button>`).join('')}</div><button class="btn t" data-act="interet" data-m="">Plus tard</button></div>`;
 if(ens.length)h+=`<h2>Ensuite<a href="#fil">Mon fil${ic('right')}</a></h2>${list(ens,{cal:1})}`;
 return{html:h,tab:'aujourdhui',titre:'Aujourd’hui'}};

function subsHtml(v){
 if(v.st===0)return `<div class="subs"><div class="no"><b class="t2">Pas de sous-titres pour cette vidéo</b><p class="s">Le titre est traduit. La voix est en arabe.</p><a class="chip" href="#explorer" data-act="trFilter">${ic('lang')}Voir les chaînes traduites</a></div></div>`;
 const i=Math.floor(P.pos*NSUB*2)%NSUB,l=SUB[i];
 return `<div class="subs" id="subs" data-i="${i}"><div class="hd"><span class="tag ex">Exemple de sous-titres</span><span class="tag">${v.st===2?'Arabe + français':'Arabe · traduction automatique'}</span></div>
 <div class="l1 ar">${l.w.map((w,k)=>`<button class="ar${S.words[w[0]]?' kp':''}" data-act="word" data-i="${i}" data-k="${k}">${w[0]}</button>`).join('')}</div><p class="l2">${l.fr}</p>${S.hint?'':`<p class="s" style="text-align:center">Touche un mot pour voir son sens.</p>`}</div>`}
/* ---------- sous une leçon : « À partir de cette leçon », retour au tirage et au plan ---------- */
function bas(v){const fin=P.ended,s=suite(v),plan=duJour(),src=S.src||{},trop=fin&&(S.chain||0)>=3&&plan&&plan.v.id!==v.id,ml=fin&&!S.motsNon[v.id]?motsLecon(v):[];const tirBt=`<button class="btn t" data-act="goTir">${ic('hasard')}Revenir aux idées</button>`,planBt=`<button class="btn t" data-act="plan">${ic('today')}Revenir à mon plan</button>`;
 let h='',plein=false;
 /* leçon finie : les deux retours sont en haut, visibles sans défiler */
 if(fin&&src.t)h+=`<div class="pair ret haut">${tirBt}${planBt.replace('Revenir à mon plan','Mon plan')}</div>`;
 const bt=()=>{const c=plein?'btn q':'btn';plein=true;return c};
 if(trop){const p=plan.v;h+=`<div class="end"><p class="kick">Ton plan</p>${row(p)}<a class="${bt()} play" href="${lk(p)}" data-plan="1">${ic('play')}Reprendre mon plan</a></div>`}
 if(ml.length)h+=`<div class="end mots"><p class="t1">${ml.length} mot${ml.length>1?'s':''} de cette leçon · 1 min</p><p class="mpu">${ml.map(a=>`<span class="ar">${a}</span>`).join('')}</p><a class="${bt()}" href="#cartes-${v.id}">${ic('cards')}Les voir</a><button class="btn t" data-act="motsTard" data-id="${v.id}">Plus tard</button></div>`;
 const evl=fin&&src.ev?evVids(src.ev).filter(x=>x.id!==v.id).slice(0,2):[],ids=new Set(evl.map(x=>x.id));
 if(evl.length){const e=EV.find(x=>x.id===src.ev)||{nom:'Vendredi'};h+=`<h2>${e.nom}</h2><div class="reco">${list(evl)}</div>`}
 const sous=(t,l)=>{l=l.filter(x=>x&&!ids.has(x.id));return l.length?`<h3 class="kick">${t}</h3>${list(l)}`:''};
 const r=sous('La suite',[s.next])+(s.autre&&!ids.has(s.autre.id)?`<h3 class="kick">${mk(v)?'Un autre savant, même sujet':'Un autre savant'}</h3><div class="list">${row(s.autre,{href:'#lecteur-'+s.autre.id})}</div>`:'')+sous('Plus loin',s.loin)+sous('Pour compléter',s.comp);
 if(r)h+=`<h2>À partir de cette leçon</h2><div class="reco">${r}</div>`;
 if(fin&&!plein&&s.next&&!ids.has(s.next.id))h+=`<div class="reco"><a class="${bt()} play" href="#lecteur-${s.next.id}" style="margin-top:.75rem">${ic('play')}La suite · ${dur(s.next.d)}</a></div>`;
 return h+(fin&&src.t?'':`<div class="pair ret">${src.t?tirBt:''}${planBt}</div>`)}
/* suite d'un livre : la leçon juste après part toute seule au bout de 8 s, sauf si on annule. Rien d'autre ne s'enchaîne. */
let CD=null,cdT=0;
const cdStop=()=>{clearInterval(cdT);CD=null};
const REV='<button class="ml" data-act="replay">Revoir</button>';
/* on fait autre chose (un bouton, un défilement) : le compte à rebours s'arrête, sans rien bousculer */
const cdFin=()=>{if(!CD)return;cdStop();const z=$('#cdz');if(z)z.innerHTML=REV};
for(const g of['touchmove','wheel'])addEventListener(g,()=>cdFin(),{passive:true});
function cdPart(v){cdStop();const n=v.b&&lessons(v.b).find(x=>x.n===v.n+1);
 if(!n||S.done[n.id]||S.off&&S.dl[n.id]!==100||(S.chain||0)>=3)return;CD={de:v.id,id:n.id,n:8};if(!window.__freeze)cdT=setInterval(cdTic,1000)}
function cdTic(){if(!CD)return;if(!(P.ended&&P.id===CD.de&&route().n==='lecteur')){cdStop();return}CD.n--;if(CD.n<=0){ACT.cdOui();return}const e=$('#cd');if(e)e.textContent=CD.n}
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
 else if(P.ended)over=`<div class="msg" style="background:#0A1415E6">${ic('ok')}<b class="t2">${P.q?'Compilation terminée':'Leçon terminée'}</b><div id="cdz">${CD&&CD.de===id?`<p>Leçon ${V(CD.id).n} dans <b id="cd">${CD.n}</b> s</p><div class="cdb"><button class="mb" data-act="cdOui">Maintenant</button><button class="ml" data-act="cdNon">Annuler</button></div>`:REV}</div></div>`;
 let h=`<div class="pl${P.playing?' playing':''}" id="pl"><span class="th${v.ni?' ni':''}${im.length>1?' live':''}" style="background-image:url(${im[0]})">${im.map((u,i)=>`<span class="fr${i?'':' on'}" style="background-image:url(${u})"></span>`).join('')}${nmc(v)}</span>
 <div class="ov"><button class="ib tl" data-act="back" aria-label="Réduire">${ic('down')}</button><button class="ib tr" data-act="pip" aria-label="Petite fenêtre">${ic('pip')}</button>
 ${over?'':`<button class="big" data-act="toggle" aria-label="Lecture ou pause"><span id="ppi">${ic(P.playing?'pause':'play')}</span></button>
 <div class="bar"><span id="pt">${clock(P.pos*v.d)}</span><button class="tk" data-act="seek" aria-label="Avancer dans la leçon"><i><b id="pb" style="width:${P.pos*100}%"></b></i></button><span>${clock(v.d)}</span></div>`}</div>${over}</div>`;
 h+=offl?`<div class="subs"><div class="no"><span class="tag ex">Essai de la maquette</span><button class="chip" data-act="netBack">${ic('retry')}Le réseau revient</button></div></div>`:P.ended||refus?'':subsHtml(v);
 h+=`<div class="inf">${P.q?`<p class="kick" style="margin-bottom:.375rem">${esc(C(v.x).fr)} · extrait ${P.qi+1} sur ${P.q.length}</p>`:''}<p class="t1">${esc(v.fr)}</p><p class="ar">${esc(v.ar)}</p>
 <a class="who" href="#savant-${v.s}">${esc(SAV[v.s].fr)}${ic('right').replace('class="i"','class="i go"')}</a>
 ${bk?`<a class="card set" href="#livre-${v.b}" style="padding:.5rem 1rem;margin-bottom:.5rem">${ic('book')}<span class="mid"><b class="t2 clip1">${esc(bk.fr)}</b><span class="s">Leçon ${v.n}</span></span>${ic('right')}</a>`:''}
 <div class="acts"><button class="${kept(id)?'on kp':''}" data-act="keep" data-id="${id}">${ic('keep')}${kept(id)?'Gardé':'Garder'}</button><button data-act="day" data-id="${id}">${ic('cal')}Prévoir</button><button class="${dlp===100?'on':''}" data-act="dl" data-id="${id}" id="dlb">${ic(dlp===100?'check':dlp==='wait'?'clock':'dl')}<span>${dlp===100?'Téléchargé':dlp==='wait'?'En attente':dlp?dlp+' %':'Télécharger'}</span></button><button data-act="share" data-id="${id}">${ic('share')}Partager</button></div>
 ${P.q&&!(P.ended&&P.qi===P.q.length-1)?'':bas(v)}
 ${P.q?`<h2>Dans cette compilation</h2><div class="list">${P.q.map(V).map((x,i)=>`<a class="les${i<P.qi?' dn':i===P.qi?' nx':''}" href="#lecteur-${x.id}-${mode}"><span class="n">${i<P.qi?ic('check'):i+1}</span><span class="mid" style="flex:1;min-width:0"><b class="t2 clip1">${esc(x.fr)}</b><span class="s clip1">${sub(x)} · ${dur(x.d)}</span></span></a>`).join('')}</div>`:''}</div>`;
 return{html:h,tabs:false,flush:true,cls:'lec',titre:v.fr}};

/* ---------- Explorer : la barre des matières reste dans tous les états (« étage fixe ») ---------- */
const nouv=m=>VID.filter(v=>v.m===m&&v.nw&&!vu(v)).length;
const vuesM=m=>[...VID,...SEG].filter(v=>v.m===m&&S.done[v.id]); /* tout ce qui a été fini, livres et extraits compris */
const vuesTxt=k=>k+' vue'+(k>1?'s':'');
const vivant=m=>nouv(m)>0&&!S.vuM[m]; /* point ambre : s'éteint à l'ouverture de la matière */
const matBar=cur=>`<div class="mbar"><div class="chips" id="mch"><button class="chip${cur?'':' on'}" data-act="mat" data-m="">Tout</button>${MATS.map(m=>`<button class="chip${cur===m?' on':''}" data-act="mat" data-m="${m}">${ic(MAT[m].ic)}${MAT[m].fr}${vivant(m)?'<i class="nou" title="Du nouveau"></i>':''}</button>`).join('')}</div><button class="ib tt" data-act="allMat" aria-label="Toutes les matières">${ic('grid')}<span>Toutes les matières</span></button></div>`;
const nAff=()=>['v','du','s','tr','fa','se','c10','stl','tel'].filter(k=>S.filt[k]!=null&&S.filt[k]!==false).length;
SCR.explorer=()=>({html:`<h1 style="margin-top:.75rem">Explorer</h1><div class="chp"><label class="field">${ic('search')}<input id="q" type="search" placeholder="Sujet, livre, savant" value="${esc(S.q)}" autocomplete="off" aria-label="Chercher"></label><button class="ib aff" data-act="affiner" aria-label="Affiner">${ic('filtre')}${nAff()?`<i class="nb">${nAff()}</i>`:''}</button></div>${matBar(S.mat)}<div id="exb">${exBody()}</div>`,tab:'explorer',titre:'Explorer'});
const RAY=[['livres','book','Livres'],['courts','court','Courts'],['coran','wave','Coran'],['savants','savant','Savants'],['compilations','layers','Compilations'],['sujet-rappels','leaf','Rappels'],['sujet-preches','mic','Prêches']];
const rayons=()=>`<div class="tiles ray">${RAY.map(r=>`<a class="tile" href="#${r[0]}">${ic(r[1])}<span>${r[2]}</span></a>`).join('')}</div>`;
function puces(){const f=S.filt,o=[];if(f.v)o.push(['v','On voit le savant']);if(f.du!=null)o.push(['du',DUR[f.du][0]]);if(f.s)o.push(['s',SAV[f.s].fr]);if(f.tr)o.push(['tr','Chaîne traduite']);if(f.fa)o.push(['fa','Facile pour moi']);
 return o.length?`<div class="chips wrap pfl">${o.map(x=>`<button class="chip on" data-act="fset" data-k="${x[0]}" data-v="" aria-label="Enlever : ${esc(x[1])}">${esc(x[1])}${ic('x')}</button>`).join('')}</div>`:''}
function exBody(){const m=S.mat;let h=puces();
 if(active()){const T=S.q.trim()?mots(S.q):[],cq=T.length>0,comps=M=>cq&&!nAff()?CMP.filter(c=>(!M||c.m===M)&&trouve(T,c.fr+' '+c.ar+' '+c.kw.join(' '),c.m)):[];
  let M=m,r=results(),cs=comps(m);const vide=!!(m&&cq&&!r.length&&!cs.length);
  /* rien dans la matière choisie : on cherche partout, et on le dit */
  if(vide){M=null;r=results(true);cs=comps(null)}
  const sv=cq&&!nAff()&&!M?Object.keys(SAV).filter(s=>trouve(T,SAV[s].fr+' '+SAV[s].ar)).slice(0,3):[],ms=cq&&!nAff()?matDe(T).filter(x=>x!==M):[],quoi=r.length||cs.length||sv.length||ms.length;
  if(vide&&quoi)h+=`<p class="s ail">${ic('search')}Rien dans « ${MAT[m].fr} ». Voici le reste.</p>`;
  if(ms.length)h+=`<h2>${ms.length>1?'Matières':'Matière'}</h2><div class="list">${ms.slice(0,3).map(x=>`<a class="set mres" href="#${x==='coran'?'coran':'sujet-'+x}">${ic(MAT[x].ic)}<span class="mid"><b class="t2">${MAT[x].fr}</b><br><span class="s">${MAT[x].d}</span></span>${ic('right')}</a>`).join('')}</div>`;
  if(sv.length)h+=`<h2>Savants</h2><div class="list">${sv.map(savRow).join('')}</div>`;
  if(cs.length)h+=`<h2>Compilations</h2><div class="list">${cs.map(compRow).join('')}</div>`;
  if(r.length)return h+`<h2>${r.length} leçon${r.length>1?'s':''}${M?' · '+MAT[M].fr:''}<button data-act="fclear">Tout effacer</button></h2>${list(r)}`;
  if(quoi)return h+`<button class="btn t" data-act="fclear" style="margin-top:.75rem">Tout effacer</button>`;
  return h+empty('search',S.q.trim()&&!nAff()?'Rien pour « '+esc(S.q.trim())+' ».':'Rien avec ces filtres.',m?'Matière choisie : '+MAT[m].fr+'.':'',`<button class="btn" data-act="fclear">Tout effacer</button>`)}
 if(m){const n=VID.filter(v=>v.m===m&&v.nw).length,k=vuesM(m).length;
  h+=`<div class="etat"><span class="mid"><b class="t2">${MAT[m].fr}</b><span class="s">${MAT[m].d}</span></span><a class="chip" href="#sujet-${m}">Tout voir${ic('right')}</a><span class="s ln">${n?n+' nouvelle'+(n>1?'s':'')+' cette semaine · ':''}<b class="${k?'vues':''}">${k?ic('check'):''}${vuesTxt(k)}</b></span></div>`}
 return h+tirHtml(m)+`<h2>Rayons</h2>${rayons()}`}
const compRow=c=>{const hx=S.off&&!c.q.every(i=>S.dl[i]===100);return `<div class="row"><a class="row" href="#lecteur-${c.q[0]}-c-${c.id}" style="padding:0;flex:1;min-width:0"><span class="th${hx?' hx':''}" style="background-image:url(${IMG[c.q[c.im||0]][0]})">${hx?`<span class="bd ho">${ic('nuageoff')}</span>`:''}<span class="bd du">${dur(cdur(c))}</span></span><span class="mid"><b class="t2">${esc(c.fr)}</b><span class="s clip1">${c.q.length} extraits à la suite</span>${c.ex4?'<span class="tag ex">Exemple</span>':''}</span>${ic('play')}</a></div>`};

/* ---------- le tirage : 6 leçons, calculé sur le téléphone, figé par (jour, numéro, matière) ---------- */
const RNG=s=>{let h=2166136261;for(const c of s)h=Math.imul(h^c.charCodeAt(0),16777619);return()=>{h=h+0x6D2B79F5|0;let t=Math.imul(h^h>>>15,1|h);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}};
const mk=v=>MAT[v.m].r?null:v.m;
/* ce qui apprend de ses gestes : leçons vues, gardées ; jamais le temps passé devant une carte */
function interets(){const o={};if(S.interet)o[S.interet]=30;for(const i in S.done){const v=V(i);if(v&&mk(v))o[v.m]=(o[v.m]||0)+Math.min(20,v.d/60)+2}for(const i in S.plan){const v=V(i);if(v&&mk(v)&&!S.plan[i].auto)o[v.m]=(o[v.m]||0)+5}return Object.keys(o).sort((a,b)=>o[b]-o[a]||MATS.indexOf(a)-MATS.indexOf(b))}
const savVus=()=>new Set(Object.keys(S.done).map(V).filter(Boolean).map(v=>v.s));
/* jamais vue, ni gardée, ni écartée ; pas une leçon au milieu d'un livre ; pas dans les tirages des 7 derniers jours */
const reserve=(m,sansH)=>[...VID,...SEG].filter(v=>v.k!=='r'&&!vu(v)&&!S.plan[v.id]&&!S.nope[v.id]&&!(v.b&&v.n>1)&&(!m||v.m===m)&&(sansH||S.tirH[v.id]==null||jourNum()-S.tirH[v.id]>7));
function tirer(m,n,large){const R=RNG(jourCle()+'|'+n+'|'+(m||'tout')),un=l=>l[Math.floor(R()*l.length)],aime=interets(),conn=savVus(),neuf0=!Object.keys(S.done).length&&!aime.length;
 let base=reserve(m);const assez=b=>new Set(b.map(v=>v.s)).size>=(m?1:6)&&(m||new Set(b.map(mk).filter(Boolean)).size>=4);if(large||!assez(base)||(m&&base.length<4))base=reserve(m,1);
 const rf={};for(const i in S.nope){const v=V(i);if(v)rf[v.m]=(rf[v.m]||0)+1}
 let best=null;
 for(let t=0;t<60;t++){const L=[],sv=new Set(),pool=f=>base.filter(v=>!L.some(x=>x.v===v)&&!sv.has(v.s)&&(!f||f(v))),add=(v,w)=>{if(!v)return false;L.push({v,w});sv.add(v.s);return true};
  const parScore=l=>l.length?l.sort((a,b)=>(conn.has(a.s)?1:0)-(conn.has(b.s)?1:0)||score(b)-score(a))[Math.min(l.length-1,Math.floor(R()*Math.min(3,l.length)))]:null;
  const hasard=()=>{const pris=new Set(L.map(x=>mk(x.v))),l0=pool(v=>m||!pris.has(mk(v))),l=l0.length?l0:pool();if(!l.length)return false;
   const ms=[...new Set(l.map(mk))].filter(x=>!(rf[x]>=3)||R()<.5),mm=ms.length?un(ms):mk(l[0]),lm=l.filter(v=>mk(v)===mm),ss=un([...new Set(lm.map(v=>v.s))]);return add(un(lm.filter(v=>v.s===ss).sort((a,b)=>score(b)-score(a)).slice(0,20)),'Au hasard')};
  if(neuf0||m){while(L.length<6&&hasard());}
  else{/* place 1 : la matière qu'on vient de regarder ; place 2 : l'autre matière aimée, ou une voisine */
   const fin=V(S.finie),a=fin&&mk(fin)||aime[0],b0=aime.find(x=>x!==a),b=b0||(VOISIN[a]||[]).find(x=>!MAT[x].r),suit=m=>S.interet===m||Object.keys(S.plan).some(i=>V(i)&&V(i).m===m&&!S.plan[i].auto);
   const dit=m=>(suit(m)?'Tu suis : ':'Déjà regardé : ')+MAT[m].fr;
   const sec=m=>reserve(m,1).filter(v=>!sv.has(v.s)); /* matière presque épuisée : on reprend dans les tirages passés */
   if(!a||!add(parScore(pool(v=>v.m===a))||parScore(sec(a)),fin&&mk(fin)?'Déjà regardé : '+MAT[a].fr:dit(a)))hasard();
   if(!b||!add(parScore(pool(v=>v.m===b)),b0?dit(b):'Proche de : '+MAT[a].fr))hasard();
   const sf=fin&&suite(fin),c3=sf?[...(sf.autre?[[sf.autre,'Un autre savant, même sujet']]:[]),...sf.loin.map(v=>[v,'Plus loin que ta dernière leçon']),...sf.comp.map(v=>[v,'Pour compléter ta dernière leçon'])].find(x=>pool().includes(x[0])):null;
   if(!c3||!add(...c3))hasard();
   /* une leçon dont on connaît la part de mots connus, montrée d'abord */
   const ju=v=>part(v)>=75&&!(filJr()&&filJr().pas.some(p=>p.id===v.id));if(!L.some(x=>ju(x.v))){const v=pool(ju).sort((a,b)=>part(b)-part(a))[0];if(!add(v,'Assez facile pour toi'))hasard()}else hasard();
   hasard();
   const min=MATS.slice().sort((x,y)=>VID.filter(v=>v.m===x&&S.done[v.id]).length-VID.filter(v=>v.m===y&&S.done[v.id]).length),pris=new Set(L.map(x=>mk(x.v)));
   const j=pool(v=>mk(v)&&!conn.has(v.s)),j2=j.filter(v=>!pris.has(mk(v)));if(!add((j2.length?j2:j).sort((x,y)=>min.indexOf(x.m)-min.indexOf(y.m)||score(y)-score(x))[0],'Un savant que tu n’as pas encore écouté'))hasard()}
  /* matière choisie et peu de savants : on complète sans exiger des savants tous différents */
  if(m)while(L.length<6){const r=base.filter(v=>!L.some(x=>x.v===v));if(!r.length)break;L.push({v:un(r),w:'Au hasard'})}
  const q=[...L].map(x=>x.v),nb=f=>q.filter(f).length;
  const faute=(6-q.length)*200+(m?0:Math.max(0,4-new Set(q.map(mk).filter(Boolean)).size)*100+Math.max(0,nb(v=>!mk(v))-1)*60)+Math.max(0,4-nb(v=>v.c==='V'))*6+nb(v=>v.c==='T')*2+nb(v=>v.ni)*7+Math.max(0,2-nb(v=>v.d<=600))*3+Math.max(0,2-nb(v=>v.d>600&&v.d<=1800))*3+Math.max(0,1-nb(v=>v.d>1800))*3;
  if(!best||faute<best.faute)best={faute,L};if(!faute)break}
 if(!m&&!large&&(!best||best.faute>=60))return tirer(m,n,1);
 if(best&&!m){const i=best.L.findIndex(x=>part(x.v)!=null);if(i>0)best.L.unshift(...best.L.splice(i,1))}
 return best?best.L.map(x=>({id:x.v.id,w:x.w})):[]}
function tirage(m,encore){const k=jourCle();if(!S.tir||S.tir.k!==k)S.tir={k,by:{}};const c=m||'tout';let t=S.tir.by[c];
 if(!t||encore){const n=t?t.n+1:1;t=S.tir.by[c]={n,l:tirer(m,n)};for(const x of t.l)S.tirH[x.id]=jourNum()}return t}
let tirCard=(v,w)=>`<article class="tir" id="t-${v.id}"><a href="#lecteur-${v.id}" data-tir="1">${th(v,'big')}</a><div class="tl"><a class="mid" href="#lecteur-${v.id}" data-tir="1"><b class="t2">${esc(v.fr)}</b><span class="s clip1">${esc(SAV[v.s].fr)}</span><span class="s">${MAT[v.m].fr} · ${dur(v.d)}</span></a><button class="ib${kept(v.id)?' on':''}" data-act="keep" data-id="${v.id}" aria-label="${kept(v.id)?'Gardé, changer':'Garder'}">${ic('keep')}</button><button class="ib" data-act="nope" data-id="${v.id}" aria-label="Pas pour moi">${ic('x')}</button></div><p class="why">${ic(w==='Au hasard'?'hasard':w.startsWith('Un savant')?'savant':'fil')}${esc(w)}</p></article>`;
function tirHtml(m){
 if(S.off){const l=tri([...VID,...SEG].filter(v=>S.dl[v.id]===100&&!vu(v)&&(!m||v.m===m)));return `<h2 id="tirage">À découvrir</h2>`+(l.length?l.map(v=>tirCard(v,'Dans le téléphone')).join(''):empty('nuageoff','Les idées ont besoin d’Internet.','',`<button class="btn" data-act="goDl">Mes téléchargements</button>`))}
 const t=tirage(m),l=t.l.filter(x=>!S.nope[x.id]);
 if(!t.l.length)return empty('ok','Tu as tout vu ici pour l’instant.','',m?`<button class="btn" data-act="mat" data-m="">Voir tout</button>`:'');
 return `<h2 id="tirage">À découvrir<span class="s">${l.length} leçon${l.length>1?'s':''}</span></h2>${l.map(x=>tirCard(V(x.id),x.w)).join('')}<div class="tfin">${ic('ok')}<b class="t2">Tu as tout vu ici.</b>${t.n<3?`<button class="btn" data-act="newTir">${ic('hasard')}D’autres idées</button><button class="btn t" data-act="plan">Revenir à mon plan</button>`:`<button class="btn" data-act="plan">Revenir à mon plan</button><button class="btn t" data-act="newTir">${ic('hasard')}Encore d’autres idées</button>`}</div>`}

SCR.sujet=m=>{if(!MAT[m])return SCR.explorer();const toutes=tri(VID.filter(v=>v.m===m&&!v.b)),bs=Object.keys(LIV).filter(b=>LIV[b].m===m),c=CMP.filter(x=>x.m===m),vues=[...new Set([...vuesM(m),...toutes.filter(vu)])],nv=toutes.filter(v=>v.nw&&!vu(v)),pv=toutes.filter(v=>!v.nw&&!vu(v));
 if(!MAT[m].r){S.vuM[m]=jourNum()+1}
 let h=head(MAT[m].fr,{kick:MAT[m].d})+matBar(MAT[m].r?'-':m)+(vues.length?`<p class="s etl"><b class="vues">${ic('check')}${vuesTxt(vues.length)}</b></p>`:'');
 if(nv.length)h+=`<h2><span class="lv"><i class="nou"></i>Nouveau</span><span class="s">${nv.length}</span></h2>${list(nv)}`;
 if(pv.length)h+=`<h2>Pas encore vu<span class="s">${pv.length}</span></h2>${list(pv)}`;
 if(c.length)h+=`<h2>Compilations</h2><div class="list">${c.map(compRow).join('')}</div>`;
 if(bs.length)h+=`<h2>Livres</h2><div class="list">${bs.map(bookRow).join('')}</div>`;
 if(vues.length)h+=`<h2>Déjà vu<span class="s">${vues.length}</span></h2>${list(vues)}`;
 if(!nv.length&&!pv.length)h+=`<p class="s" style="margin-top:1.25rem">Tu as tout vu ici pour l’instant.</p>`;
 return{html:h,tab:'explorer',titre:MAT[m].fr}};
const bookProg=b=>{const l=lessons(b),d=l.filter(v=>S.done[v.id]).length;return{d,tot:LIV[b].tot,p:Math.round(d/LIV[b].tot*100)}};
const bookRow=b=>{const k=LIV[b],p=bookProg(b);return `<a class="set" href="#livre-${b}"><span class="cov sm rq">${k.ar.split(' ').slice(0,2).join(' ')}</span><span class="mid"><b class="t2 clip1">${esc(k.fr)}</b><span class="s clip1">${esc(SAV[k.s].fr)} · ${k.tot} leçons</span></span>${p.d?`<span class="ring" style="--p:${Math.max(p.p,4)}" data-t="${p.d}"></span>`:ic('right')}</a>`};
SCR.livres=()=>{let h=head('Livres expliqués',{kick:'Un livre, un savant, du début à la fin'})+`<label class="field" style="margin-top:.875rem">${ic('search')}<input id="lq" type="search" placeholder="Chercher un livre" autocomplete="off" aria-label="Chercher un livre"></label>${matBar('-')}<div id="lvb">${livBody('')}</div>`;return{html:h,tab:'explorer',titre:'Livres expliqués'}};
function livBody(q){q=q.trim()?mots(q):[];let h='';for(const n of[1,2,3,0]){const bs=Object.keys(LIV).filter(b=>LIV[b].niv===n&&trouve(q,LIV[b].fr+' '+LIV[b].ar+' '+LIV[b].sub+' '+SAV[LIV[b].s].fr+' '+SAV[LIV[b].s].ar,LIV[b].m));if(bs.length)h+=`<h2>${NIV[n]}</h2><div class="list">${bs.map(bookRow).join('')}</div>`}
 return h||empty('book','Aucun livre trouvé.','Essaie un autre mot.')}
SCR.livre=b=>{const k=LIV[b];if(!k)return SCR.livres();const l=lessons(b),nx=nextLesson(b),st=S.books[b]||{},p=bookProg(b);
 let rows='',prev=0;for(const v of l){if(v.n>prev+1)rows+=`<div class="les gap"><span class="n">…</span><span>${v.n-prev-1===1?'Leçon '+(prev+1):'Leçons '+(prev+1)+' à '+(v.n-1)}</span></div>`;
  rows+=`<a class="les${S.done[v.id]?' dn':nx&&nx.id===v.id?' nx':''}" href="#lecteur-${v.id}"><span class="n">${S.done[v.id]?ic('check'):v.n}</span><span class="mid" style="flex:1"><b class="t2">Leçon ${v.n}</b><br><span class="s">${dur(v.d)}${S.dl[v.id]===100?' · téléchargée':''}${S.pos[v.id]>.02&&!S.done[v.id]?' · en cours':''}</span></span>${ic('play')}</a>`;prev=v.n}
 if(prev<k.tot)rows+=`<div class="les gap"><span class="n">…</span><span>Leçons ${prev+1} à ${k.tot}</span></div>`;
 let h=head(esc(k.fr),{kick:esc(k.sub)})+`<div class="lvt" style="display:flex;gap:1rem;align-items:center;margin:1rem 0"><span class="cov rq" style="width:6.5rem;font-size:1.25rem;flex:none">${k.ar}</span><div style="flex:1;min-width:0"><a class="who" href="#savant-${k.s}" style="min-height:2.75rem">${esc(SAV[k.s].fr)}${ic('right').replace('class="i"','class="i go"')}</a>
 <p style="display:flex;gap:.375rem;flex-wrap:wrap">${k.niv?`<span class="tag">${NIV[k.niv]}</span>`:''}<span class="tag">${MAT[k.m].fr}</span></p><p class="s" style="margin-top:.5rem">${p.d} sur ${k.tot} leçons</p></div></div>
 ${nx?`<a class="btn play" href="#lecteur-${nx.id}">${ic('play')}${entame(nx)?'Reprendre':p.d?'Leçon suivante':'Commencer'} · leçon ${nx.n}</a>`:`<div class="btn q">${ic('check')}Tu es à jour</div>`}
 <div class="pair" style="margin-top:.5rem"><button class="chip${st.have?' on':''}" data-act="have" data-b="${b}" style="flex:1;justify-content:center">${ic(st.have?'check':'book')}J’ai le livre</button><button class="chip" data-act="find" data-b="${b}" style="flex:1;justify-content:center">${ic('link')}Trouver le livre</button></div>
 <button class="set${st.follow?' on':''}" data-act="follow" data-b="${b}" style="margin-top:.5rem">${ic('fil')}<span class="mid"><b class="t2">Suivre ce livre</b><br><span class="s">${suiviTxt(b)}</span></span><span class="sw"></span></button>
 <h2>Leçons</h2><div class="list">${rows}</div>`;
 return{html:h,tab:'explorer',titre:k.fr}};
/* ---------- savants : fiches reçues du projet Savants, affichées telles quelles ---------- */
const brut=s=>String(s).replace(/[&<>"]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c]));
const preuve=(f,n)=>f.proofs.find(p=>p.n===n);
const savRow=s=>`<a class="set" href="#savant-${s}"><span class="nmp rq">${SAV[s].ar}</span><span class="mid"><b class="t2">${esc(SAV[s].fr)}</b>${FICHE[s]?`<br><span class="s okl">${ic('ok')}${FICHE[s].proofs.length} sources</span>`:''}</span>${ic('right')}</a>`;
SCR.savants=()=>{const a=Object.keys(SAV).sort((x,y)=>(FICHE[y]?1:0)-(FICHE[x]?1:0));return{html:head('Savants')+matBar('-')+`<div class="list" style="margin-top:.5rem">${a.map(savRow).join('')}</div>`,tab:'explorer',titre:'Savants'}};
SCR.savant=s=>{const k=SAV[s];if(!k)return SCR.savants();const F=FICHE[s],l=tri(VID.filter(v=>v.s===s&&!v.b)),bs=Object.keys(LIV).filter(b=>LIV[b].s===s),ex=SEG.filter(v=>v.s===s),first=tri([...VID.filter(v=>v.s===s&&!vu(v)&&v.k!=='r')])[0]||ex.find(v=>!vu(v))||l[0]||ex[0];
 let h=`<div class="top"><button class="ib" data-act="back" aria-label="Retour">${ic('back')}</button><span class="sp"></span><button class="chip${S.suiv[s]?' on':''}" data-act="suivre" data-s="${s}" style="margin-right:.5rem">${S.suiv[s]?ic('check')+'Suivi':'Suivre'}</button></div><div class="calli rq" style="margin:.5rem 0 1rem">${k.ar}</div><h1>${esc(k.fr)}</h1>`;
 if(F){h+=`<p class="s okl" style="margin-top:.25rem">${ic('ok')}Vérifié par le projet Savants</p>`;
  if(F.bio&&F.bio.fr&&F.bio.fr.length)h+=`<h2>Biographie</h2><a class="card bio" href="#bio-${s}"><span class="clip3">${F.bio.fr.map(b=>brut(b.text)).join(' ')}</span><b class="t2">Lire la biographie${ic('right')}</b></a>`;
  h+=`<h2>Pourquoi lui faire confiance</h2><div class="card list pts">${F.points.map((p,i)=>`<a class="set" href="#sources-${s}-${i+1}">${ic('ok')}<span class="mid"><b class="t2">${brut(p.text)}</b><span class="s">${brut([...new Set(p.proofs.map(n=>preuve(F,n).by))].join(' · '))}</span></span>${ic('right')}</a>`).join('')}</div><a class="btn q" href="#sources-${s}" style="margin-top:.75rem">${ic('link')}Toutes les sources · ${F.proofs.length}</a>`}
 else h+=`<p class="s okl" style="margin-top:.5rem">${ic('clock')}Preuves en cours de vérification.</p>`;
 if(first)h+=`<a class="btn play" href="#lecteur-${first.id}" style="margin-top:${F?'.5rem':'1rem'}">${ic('play')}Commencer par une leçon</a>`;
 if(bs.length)h+=`<h2>Ses livres</h2><div class="list">${bs.map(bookRow).join('')}</div>`;
 if(l.length)h+=`<h2>Ses leçons</h2>${list(l)}`;
 if(ex.length)h+=`<h2>${l.length?'Extraits':'Ses leçons'}</h2>${list(ex)}`;
 return{html:h,tab:'explorer',titre:k.fr}};
/* nom du livre si la fiche le donne (même adresse, ou même livre, dans ses preuves) ; sinon l'adresse du site. Rien d'inventé. */
const livreId=u=>(u.match(/^(https?:\/\/[^/]+\/book\/\d+)/)||[])[1];
const nomSrc=(F,u)=>{const p=F.proofs.find(p=>p.url===u)||(livreId(u)&&F.proofs.find(p=>livreId(p.url)===livreId(u)));return p&&p.source?p.source.split(' — ')[0]:null};
const adresse=u=>{let a=u.replace(/^https?:\/\/(www\.)?/,'').replace(/\/$/,'');try{a=decodeURIComponent(a)}catch(e){}return a};
SCR.bio=s=>{const F=FICHE[s];if(!F)return SCR.savant(s);const g=new Map();
 for(const x of F.bio.fr.flatMap(b=>b.sources)){const nom=nomSrc(F,x.url),k=nom?(livreId(x.url)||x.url):x.url;if(!g.has(k))g.set(k,{nom,u:x.url,l:new Map()});g.get(k).l.set(x.url+'|'+x.page,x)}
 return{html:head('Biographie',{kick:esc(SAV[s].fr)})+`<div class="lire" lang="fr" dir="ltr">${F.bio.fr.map(b=>`<p>${brut(b.text)}</p>`).join('')}</div><h2>D’où vient ce texte</h2><div class="list">${[...g.values()].map(e=>`<div class="srg">${e.nom?`<p class="ar">${brut(e.nom)}</p><p class="s">${brut(adresse(e.u).split('/')[0])}</p>`:`<p class="t2 adr" dir="ltr">${brut(adresse(e.u))}</p>`}<div class="chips wrap pfl">${[...e.l.values()].map(x=>S.off?`<span class="chip gris">${ic('nuageoff')}<bdi lang="fr">${brut(x.page)}</bdi></span>`:`<a class="chip" href="${brut(x.url)}" target="_blank" rel="noopener noreferrer">${ic('link')}<bdi lang="fr">${brut(x.page)}</bdi></a>`).join('')}</div></div>`).join('')}</div>`,tab:'explorer',titre:'Biographie'}};
SCR.sources=(s,i)=>{const F=FICHE[s];if(!F)return SCR.savant(s);const pt=i&&F.points[+i-1],l=pt?pt.proofs.map(n=>preuve(F,n)):F.proofs;
 return{html:head(pt?(l.length>1?'Les sources':'La source'):'Toutes les sources',{kick:esc(SAV[s].fr)})+(pt?`<p class="t2" style="margin-top:.5rem">${brut(pt.text)}</p>`:'')+l.map(p=>`<article class="card prv"><p class="ar clipar">${brut(p.quote_ar).replace(/\n/g,'<br>')}</p><button class="chip pl3" data-act="lireTout" hidden>Lire tout l’arabe</button><p class="tq">${brut(p.quote_fr)}</p><p class="t2">${brut(p.by)}</p><p class="s"><bdi class="ar">${brut(p.source)}</bdi><br><bdi>${brut(p.page)}</bdi>${p.date?'<br>'+brut(p.date):''}</p>${S.off?`<div class="btn q gris">${ic('nuageoff')}Voir la source</div><p class="s" style="text-align:center">Le lien demande Internet.</p>`:`<a class="btn q" href="${brut(p.url)}" target="_blank" rel="noopener noreferrer">${ic('link')}Voir la source</a>`}</article>`).join('')+(pt?`<a class="btn t" href="#sources-${s}">Toutes les sources · ${F.proofs.length}</a>`:''),tab:'explorer',titre:'Sources'}};
SCR.compilations=()=>({html:head('Compilations',{kick:'Des extraits courts, à la suite, par sujet'})+matBar('-')+`<div class="list" style="margin-top:.5rem">${CMP.map(compRow).join('')}</div>`,tab:'explorer',titre:'Compilations'});
SCR.coran=()=>({html:head('Coran',{kick:'Récitations'})+`<label class="field" style="margin-top:.875rem">${ic('search')}<input id="cq" type="search" placeholder="Une sourate, un récitateur" autocomplete="off" aria-label="Chercher une sourate"></label>${matBar('-')}<div id="crb">${corBody('')}</div>`,tab:'explorer',titre:'Coran'});
function corBody(q){q=q.trim()?mots(q):[];const l=VID.filter(v=>v.k==='r'&&trouve(q,v.fr+' '+v.ar+' '+SAV[v.s].fr+' '+SAV[v.s].ar));return l.length?`<div style="margin-top:.75rem">${list(l)}</div>`:empty('wave','Aucune récitation trouvée.','Essaie le nom d’une sourate.')}
SCR.courts=id=>{const l=VID.filter(v=>v.sh),v=V(id)&&V(id).sh?V(id):l[0],i=l.indexOf(v),nx=l[(i+1)%l.length],im=IMG[v.id],vert=!!v.vt;
 if(P.id!==v.id||P.mode!=='court'){P={id:v.id,mode:'court',pos:0,playing:true,ended:false};S.mini=null}
 const hl=S.off&&S.dl[v.id]!==100;if(hl){P.playing=false;P.wait=true}else if(P.wait){P.wait=false;P.playing=true}
 return{tabs:false,flush:true,titre:'Courts',html:`<div class="sht" id="sht">${vert?im.map((u,k)=>`<span class="fr${k?'':' on'}" style="background-image:url(${u})"></span>`).join(''):`<span class="im" style="background-image:url(${im[0]});filter:blur(24px) brightness(.5);transform:scale(1.3)"></span>`+im.map((u,k)=>`<span class="fr im ct${k?'':' on'}" style="background-image:url(${u})"></span>`).join('')}<span class="sd"></span>
 <div class="tp"><button class="ib" data-act="back" aria-label="Retour">${ic('back')}</button><span>${i+1} / ${l.length}</span>${hl?'<span style="width:3rem"></span>':`<button class="ib" data-act="toggle" aria-label="Lecture ou pause"><span id="ppi">${ic(P.playing?'pause':'play')}</span></button>`}</div>
 ${hl?`<div class="hl">${ic('off')}<b class="t2">Pas de réseau.</b><span>Ce court n’est pas téléchargé.</span></div>`:''}
 <div class="side"><button class="ib${kept(v.id)?' on':''}" data-act="keep" data-id="${v.id}" aria-label="Garder">${ic('keep')}</button><button class="ib" data-act="share" data-id="${v.id}" aria-label="Partager">${ic('share')}</button></div>
 <div class="bt"><p class="t1">${esc(v.fr)}</p><p class="ar clip1">${esc(v.ar)}</p><a class="who" href="#savant-${v.s}">${esc(SAV[v.s].fr)}${ic('right').replace('class="i"','class="i go"')}</a>
 <div class="pr"><b id="pb" style="width:${P.pos*100}%"></b></div>
 <a class="btn${P.ended?'':' w'}" href="#courts-${nx.id}" id="snx">${ic('down')}Suivant</a></div></div>`}};

/* ---------- mots et cartes ---------- */
const PH=a=>SUB.find(l=>l.w.some(w=>w[0]===a));
const base=a=>{const l=PH(a),w=l&&l.w.find(w=>w[0]===a);return w?{fr:w[1],b:w[2],bf:w[3]}:{fr:'',b:a,bf:''}};
const TOUS=[...new Set(SUB.flatMap(l=>l.w.map(w=>w[0])))];
const mot=a=>S.words[a]||{...base(a),n:0,st:'neuf'};
/* les vidéos vraiment regardées, la dernière d'abord : un mot nouveau ne vient que de là (demande 3) */
const vuesSrc=()=>[...new Set([...S.jr.filter(e=>e.t==='v').sort((a,b)=>b.o-a.o).map(e=>e.id),...Object.keys(S.done).reverse()])].filter(i=>V(i)&&aTexte(V(i)));
const leconDe=a=>{const x=S.words[a];if(x&&'v' in x)return x.v||null;return CS&&CS.courants?null:vuesSrc()[0]||null};
const nvFaits=()=>S.nv&&S.nv.k===jourCle()?S.nv.n:0;
/* mots nouveaux possibles maintenant : 5 par séance, S.nvMax par jour, aucun si 10 cartes ou plus attendent */
const neufs=max=>nouveaux().slice(0,Math.max(0,Math.min(5,max,S.nvMax-nvFaits())));
/* « Encore 5 » : l'appui vaut accord. Les cartes à revoir, puis des mots nouveaux (15 par jour au plus), puis la relecture libre des cartes du jour. Jamais vide. */
const NVDUR=15;
function encorePile(taille){const d=dueW().map(x=>x[0]).slice(0,taille),n=nouveaux().slice(0,Math.max(0,Math.min(taille-d.length,Math.max(NVDUR,S.nvMax)-nvFaits()))),l=[...d,...n];
 const lire=Object.entries(S.words).filter(x=>!l.includes(x[0])).sort((a,b)=>(b[1].rev?1:0)-(a[1].rev?1:0)||(a[1].rl||0)-(b[1].rl||0)).slice(0,taille-l.length).map(x=>({a:x[0],lib:1}));
 return[...l,...lire]}
function pile(taille){const d=dueW().map(x=>x[0]);const q=d.slice(0,taille);return d.length>=10?q:[...q,...neufs(taille-q.length)]}
const motsLecon=v=>aTexte(v)?neufs(5):[];
const minutes=n=>Math.max(1,Math.round(n*8/60)); /* 8 s par carte (hypothèse, EXPERIENCE-3 §1.6) */
SCR.mots=()=>{const w=Object.entries(S.words),app=w.filter(x=>x[1].st==='keep'),kn=w.filter(x=>x[1].st==='known'),q=pile(),pe=encorePile(5);
 let h=`<h1 style="margin-top:.75rem">Mots</h1>`;
 const faite=S.jr.some(e=>e.o===0&&e.t==='w');
 if(!w.length)h+=empty('cards','Touche un mot dans une leçon pour le garder.','',`<a class="btn" href="#lecteur-v7">Voir une leçon</a><button class="btn t" data-act="courants">Commencer avec ${pile().length} mots courants</button>`);
 else{const plus=!q.length,n=plus?pe.length:q.length;h+=`<div class="card ce" style="margin-top:1rem"><p class="kick">${plus?faite?'C’est fait. Si tu veux :':'Rien à revoir. Si tu veux :':faite?'Il reste':'Aujourd’hui'}</p><p class="t1" style="margin:.25rem 0 .875rem">${plus?'Encore '+n:n} mot${n>1?'s':''} · environ ${minutes(n)} min</p><button class="btn${plus?' q':''}" data-act="${plus?'encore':'reviser'}">${ic('cards')}${plus?'Encore '+n:'Réviser'}</button></div>`;
  const li=(a,x)=>`<button class="set wrow" data-act="motVoir" data-w="${a}" data-st="${x.st}"><span class="ar">${a}</span><span class="mid"><b class="t2">${J().lg==='ar'?seT(x.fr):esc(x.fr)}</b>${x.b!==a?`<span class="s">vient de <span class="ar">${x.b}</span>${J().lg==='ar'||meme(x.fr,x.bf)?'':' · '+esc(x.bf)}</span>`:''}</span>${x.st==='known'?ic('check'):''}</button>`;
  if(app.length)h+=`<h2>À apprendre<span class="s">${app.length}</span></h2><p class="s glis">${ic('glisse')}Glisse à droite : je le connais</p><div class="list">${app.map(x=>li(...x)).join('')}</div>`;
  if(kn.length)h+=`<h2>Connus<span class="s">${kn.length}</span></h2><div class="list">${kn.map(x=>li(...x)).join('')}</div>`}
 return{html:h,tab:'mots',titre:'Mots'}};

/* séance : 10 cartes. Une carte « À revoir » revient une fois, sans compter en plus. */
function seance(l,lecon){return{q:l.map(a=>typeof a==='string'?{a}:a),lib:l.length>0&&l.every(a=>a.lib),n:l.length,i:0,flip:false,nv:[],fait:0,lecon:lecon||null}}
function finCS(){if(!CS||!CS.fait||CS.note)return;CS.note=true;const e=S.jr.find(e=>e.o===0&&e.t==='w');if(e)e.id+=CS.fait;else addJr('w',CS.fait);S.first=false}
/* son : la maquette n'a pas les extraits. On montre l'état, jamais une fausse voix. */
let SN={st:'',n:0,tour:0},snT=0;
const cas=()=>S.son==='rien'||(S.son==='net'&&S.off)?'rien':S.son==='net'?'net':'tel';
const SNL={'':'',attente:'Le passage arrive…',joue:'Écoute',silence:'À toi, répète'};
function sonDom(){const e=$('#son');if(!e)return;e.dataset.st=SN.st;const l=$('#snl');if(l)l.textContent=SNL[SN.st]+(SN.boucle&&SN.st?' · '+(SN.tour+1)+' sur 10':'');$$('.cimg').forEach(x=>x.classList.toggle('lit',SN.st==='joue'))}
function stopSon(){clearTimeout(snT);SN={st:'',n:SN.n,tour:0,boucle:false};sonDom()}
function jouer(){clearTimeout(snT);SN.n++;SN.tour=0;const D=S.lent?2900:2200,ph=()=>{SN.st='joue';sonDom();if(window.__freeze)return;snT=setTimeout(()=>{if(!SN.boucle){SN.st='';sonDom();return}SN.st='silence';sonDom();snT=setTimeout(()=>{SN.tour++;if(SN.tour>=10){stopSon();boucDom();return}ph()},D)},D)};
 if(cas()==='net'){SN.st='attente';sonDom();if(window.__freeze)return;snT=setTimeout(ph,700)}else ph()}
const boucDom=()=>{const b=$('[data-act=boucle]');if(b){b.classList.toggle('on',!!SN.boucle);b.setAttribute('aria-pressed',!!SN.boucle)}};
function sonHtml(seul){if(seul||!S.cv.son)return '';const c=cas(),gros=!S.cv.ph&&!CS.flip;
 if(c==='rien')return `<p class="rienson">${ic('nuageoff')}Pas de son sans Internet.</p>`;
 return `<div class="son${CS.flip?' pt':''}${gros?' gr':''}" id="son" data-st="${SN.st}"><button class="bsc${S.lent?' on':''}" data-act="lent" aria-pressed="${!!S.lent}"><i>0,75×</i>Lent</button><button class="ree" data-act="reecoute"><i>${ic('son')}<span class="eq"><b></b><b></b><b></b><b></b></span></i><span>Réécouter</span></button><button class="bsc${SN.boucle?' on':''}" data-act="boucle" aria-pressed="${!!SN.boucle}"><i>${ic('boucle')}</i>En boucle</button></div><p class="snl"><b id="snl">${SNL[SN.st]}</b>${c==='net'?`<span class="tag">${ic('nuage')}depuis la vidéo</span>`:''}<span class="tag ex">Exemple, sans son</span></p>`}
/* une seule mention « Exemple » par carte : avec le son, ou seule quand il n'y a pas de son */
const exTag=seul=>seul||!S.cv.son||cas()==='rien'?'<p class="snl"><span class="tag ex">Exemple</span></p>':'';
SCR.cartes=lec=>{const L=lec&&V(lec);
 if(!CS||(CS.lecon||'')!==(L?L.id:'')){let l;if(L){const nl=motsLecon(L);l=[...nl,...dueW().map(x=>x[0]).filter(a=>!nl.includes(a))].slice(0,10);CS=seance(l.length?l:encorePile(5),L.id);for(const a of nl)CS.vl=nl}else{const l=pile(10);CS=seance(l.length?l:encorePile(5))}SN={st:'',n:0,tour:0};CS.auto=true}
 const it=CS.q[CS.i],a=it&&it.a;
 let h='';
 if(!a){finCS();const plus=encorePile(5),nn=CS.nv.length,w=weekOffs();
  return{tabs:false,cls:'carte',titre:'C’est fait',html:`<div class="cfin"><div class="week grand" aria-hidden="true">${w.map((o,i)=>`<span class="${o===0?'td ':''}${dayDone(o)?'dn':''}"><i></i>${'LMMJVSD'[i]}</span>`).join('')}</div><h1>C’est fait.</h1><p class="t2 s">${CS.n} carte${CS.n>1?'s':''}${CS.lib?' relue'+(CS.n>1?'s':''):''}${nn?' · '+nn+' mot'+(nn>1?'s':'')+' nouveau'+(nn>1?'x':''):''}</p>${nn?`<div class="mpu">${CS.nv.map(x=>`<span class="ar">${x}</span>`).join('')}</div>`:''}</div><div class="bas"><button class="btn" data-act="finCards">Terminer</button><button class="btn t" data-act="encore">Encore ${plus.length}</button></div>`}}
 const x=mot(a),ex=PH(a),seul=!ex||S.faux[a]!=null,vid=CS.vl&&CS.vl.includes(a)?CS.lecon:leconDe(a),v=V(vid),ecrit=S.cv.ph||!S.cv.son||cas()==='rien'||CS.flip;
 const phr=`<p class="phr ar">${seul?'':ex.w.map(w=>w[0]===a?`<${CS.flip?'span':'button data-act="flip"'} class="ar nw">${w[0]}</${CS.flip?'span':'button'}>`:w[0]).join(' ')}</p>`;
 const cour=it.bis?CS.q.findIndex(x=>x.a===a):CS.i;
 h=`<div class="top cb"><button class="ib" data-act="closeCards" aria-label="Quitter">${ic('x')}</button><div class="tr"><div class="dots" aria-hidden="true">${Array.from({length:CS.n},(_,i)=>`<i class="${i===cour?'cu':i<CS.fait?'on':''}"></i>`).join('')}</div><span class="s">${it.bis?'Encore une fois':(CS.i+1)+' sur '+CS.n+(it.lib?' · relecture':'')}</span></div><button class="ib" data-act="carteRegl" aria-label="Ce que montre la carte">${ic('gear')}</button></div><div class="cc${CS.flip?' dos':''}">`;
 if(S.cv.im){const net=!seul&&S.cv.son&&cas()==='net';h+=`<button class="th cimg${net?' net':''}" data-act="${seul||!S.cv.son||cas()==='rien'?(CS.flip?'carteRegl':'flip'):'reecoute'}" aria-label="${seul||!S.cv.son||cas()==='rien'?'Image de la leçon':'Réécouter'}" style="background-image:url(${IMG[v.id][0]})">${net?`<span class="vd">${ic('play')}</span>`:''}</button>`}
 if(!CS.flip)h+=seul?`<p class="motg ar">${a}</p>${exTag(1)}`:(ecrit?phr:'')+sonHtml(seul)+exTag(seul);
 else h+=(seul?'':phr)+`<div class="sens"><p class="motg ar">${a}</p><p class="m">${seT(x.fr)}</p>${x.b!==a?`<p class="s">vient de <span class="ar">${x.b}</span>${J().lg==='ar'||meme(x.fr,x.bf)?'':' · '+esc(x.bf)}</p>`:''}</div>`+(seul?`<p class="s ecart">Phrase mise de côté</p>`:`<p class="trd">${esc(ex.fr)}${v.st===1?'<br><span class="tag">Traduction automatique</span>':''}</p>`)+sonHtml(seul)+exTag(seul);
 h+=`</div><div class="bas">${CS.flip?`<div class="pair"><button class="btn q" data-act="grade" data-g="0">À revoir</button><button class="btn" data-act="grade" data-g="1">Je sais</button></div><div class="pair liens">${seul?'':`<button class="btn t" data-act="faux">La phrase est fausse</button>`}${S.off&&S.dl[v.id]!==100?`<span class="btn t gris">${ic('nuageoff')}Voir dans la leçon</span>`:`<button class="btn t" data-act="voirL" data-id="${v.id}">Voir dans la leçon</button>`}</div>`:`<button class="btn" data-act="flip">Voir le sens</button>`}</div>`;
 return{html:h,tabs:false,titre:'Cartes',cls:'carte'}};
function carteSheet(){const c=S.cv,b=(k,t,s)=>`<button class="set${c[k]?' on':''}" data-act="cv" data-k="${k}"><span class="mid"><b class="t2">${t}</b>${s?`<br><span class="s">${s}</span>`:''}</span><span class="sw"></span></button>`;
 sheet(`<h2>Ce que montre la carte</h2><div class="list">${b('im','Image')}${b('son','Son')}${b('ph','Phrase écrite')}${b('auto','Son au départ')}</div><h2 style="margin-top:1rem"><span class="tag ex">Essai de la maquette</span></h2><div class="seg">${[['tel','Son gardé'],['net','Par Internet'],['rien','Sans son']].map(o=>`<button class="${S.son===o[0]?'on':''}" data-act="cas" data-v="${o[0]}">${o[1]}</button>`).join('')}</div><div class="colle"><button class="btn" data-act="closeSheet">Fermer</button></div>`)}

SCR.fil=()=>{const tab=S.filTab,f=S.filF;
 let h=`<h1 style="margin-top:.75rem">Mon fil</h1><div class="seg" style="margin-top:.875rem"><button class="${tab==='venir'?'on':''}" data-act="filTab" data-t="venir">À venir</button><button class="${tab==='fait'?'on':''}" data-act="filTab" data-t="fait">Déjà fait</button></div>`;
 if(tab==='venir'){
  h+=`<div class="chips" style="margin-top:.5rem">${[['tout','Tout'],['livres','Livres suivis'],['dl','Téléchargés']].map(x=>`<button class="chip${f===x[0]?' on':''}" data-act="filF" data-f="${x[0]}">${x[1]}</button>`).join('')}</div>`;
  if(f==='livres'){const bs=Object.keys(S.books).filter(b=>S.books[b].follow);h+=bs.length?`<div class="list" style="margin-top:.5rem">${bs.map(bookRow).join('')}</div>`:empty('book','Aucun livre suivi.','Choisis un livre : il avance ici, leçon par leçon.',`<a class="btn" href="#livres">Voir les livres</a>`)}
  else if(f==='dl'){const l=Object.keys(S.dl).filter(i=>S.dl[i]===100).map(V),at=Object.keys(S.dl).filter(i=>S.dl[i]!==100).map(V);h+=l.length||at.length?`${at.length?`<h2>${S.off?'En attente du réseau':'En cours'}</h2>${list(at)}${l.length?'<h2>Sur le téléphone</h2>':''}`:''}<div style="margin-top:.5rem">${list(l)}</div>`:empty('dl','Rien sur le téléphone.','Télécharge une leçon pour l’écouter sans réseau.',`<a class="btn" href="#explorer">Trouver une leçon</a>`)}
  else{const it=Object.keys(S.plan).map(V).filter(v=>!S.done[v.id]).sort((a,b)=>S.plan[a.id].t-S.plan[b.id].t);
   const fj=filVu(),pl0=fj?enPlus(fj):[];
   if(!it.length&&!fj)h+=empty('fil','Rien de prévu.','Garde une leçon : elle arrive ici.',`<a class="btn" href="#explorer">Trouver une leçon</a>`);
   else{h+=`<div class="fil" style="margin-top:1rem">`;for(const d of[0,1,2,3,4,5,6,'later']){const l=it.filter(v=>S.plan[v.id].d===d);if(!l.length&&d!==0)continue;
    h+=`<div class="day${d===0?' td':d==='later'?' lt':''}"><h3>${d==='later'?'Plus tard':dayName(d)}${d==='later'?'':`<small>${dayDate(d)}</small>`}</h3>${d===0&&fj?filOl(fj)+(pl0.length?`<h3 class="ep3">En plus</h3>${pl0.map(v=>row(v,{cal:1})).join('')}`:''):l.length?l.map(v=>row(v,{cal:1})).join(''):`<p class="s" style="padding:.25rem 0 .5rem">Rien de prévu aujourd’hui.</p>`}</div>`}
    h+=`</div>`}}}
 else{const days=[...new Set(S.jr.map(e=>e.o))].sort((a,b)=>b-a),wk=weekOffs().filter(o=>o<=0&&dayDone(o)).length,nd=Object.keys(S.done).length,sec=Object.keys(S.done).reduce((a,i)=>a+(V(i)?V(i).d:C(i)?cdur(C(i)):0),0),mn=Math.max(1,Math.round(sec/60)),kn=Object.values(S.words).filter(x=>x.st==='known').length;
  if(!days.length)h+=empty('fil','Ta ligne commence aujourd’hui.','Chaque leçon finie s’ajoute ici.',`<a class="btn" href="#aujourdhui">Le cours d’aujourd’hui</a>`);
  else{h+=calHtml();
   const bs=Object.keys(LIV).filter(b=>bookProg(b).d);if(bs.length)h+=`<h2>Livres</h2><div class="list">${bs.map(bookRow).join('')}</div>`;
   h+=`<h2>Ligne du temps</h2><div class="fil">`;
   for(const o of days){h+=`<div class="day ${o===0?'td':'dn'}"><h3>${dayName(o)}<small>${dayDate(o)}</small></h3>`;
    for(const e of S.jr.filter(e=>e.o===o)){if(e.t==='v'){const v=V(e.id);h+=`<a class="ev" href="#lecteur-${v.id}">${ic('play')}<span class="clip3">${esc(v.fr)}</span></a>`}else if(e.t==='w')h+=`<div class="ev">${ic('cards')}${e.id} mot${e.id>1?'s':''}</div>`;else if(e.t==='c')h+=`<div class="ev">${ic('layers')}<span class="clip1">${esc(C(e.id).fr)}</span></div>`;else if(e.t==='b')h+=`<div class="ev">${ic('book')}Livre commencé : ${esc(LIV[e.id].fr)}</div>`}
    h+=`</div>`}
   h+=`</div><p class="priv" style="margin-top:.5rem">${ic('lock')}Visible par toi seul.</p>`}}
 return{html:h,tab:'fil',titre:'Mon fil',cls:'mfil'}};

SCR.reglages=()=>{const seg=(act,cur,opts)=>`<div class="seg">${opts.map(o=>`<button class="${cur===o[0]?'on':''}" data-act="${act}" data-v="${o[0]}">${o[1]}</button>`).join('')}</div>`;
 const sw=(act,on,icn,t,s)=>`<button class="set${on?' on':''}" data-act="${act}">${ic(icn)}<span class="mid"><b class="t2">${t}</b>${s?`<br><span class="s">${s}</span>`:''}</span><span class="sw"></span></button>`;
 const maj=`${S.upd?`<div class="set">${ic('ok')}<span class="mid"><b class="t2">Durus est à jour</b><br><span class="s">Version 2.1</span></span></div>`:`<div class="set" id="upd">${ic('up')}<span class="mid"><b class="t2">Version 2.1 prête</b><span class="bar" hidden style="display:block;height:.25rem;border-radius:9px;background:var(--ln);overflow:hidden;margin-top:.375rem"><i style="display:block;height:100%;width:0;background:var(--am);transition:width 1.2s linear"></i></span></span><button class="chip on" data-act="update">Installer</button></div>`}`;
 return{tab:'aujourdhui',titre:'Réglages',html:head('Réglages')+(S.upd?'':'<div class="card" style="margin-top:1rem;padding:.25rem 1rem">'+maj+'</div>')+`
 <h2>Apparence</h2>${seg('theme',S.theme,[['auto','Auto'],['light','Clair'],['dark','Sombre']])}
 <h2>Taille du texte</h2>${seg('scale',String(S.k),[['1','Normal'],['1.15','Grand'],['1.3','Très grand']])}
 <h2>Mots nouveaux par jour</h2>${seg('nvMax',String(S.nvMax),[['5','5'],['10','10'],['15','15']])}
 <h2>Date hégirienne<span class="s">${hijTxt(hij(0))}</span></h2>${seg('decal',String(decal()),[['-1','− 1 jour'],['0','Calcul'],['1','+ 1 jour']])}
 <h2>Habitudes</h2><div class="list">${sw('rappel',S.rappel,'bell','Rappel du soir',S.rappel?'Une fois, à 21 h. Aucune relance.':'Éteint')}${sw('wifi',S.wifi,'dl','Télécharger en Wi-Fi seulement')}${sw('offline',S.off,'off','Mode hors ligne','Seulement les leçons téléchargées')}</div>
 <h2>Application</h2><div class="list">${S.upd?maj:''}
 <div class="set">${ic('lock')}<span class="mid"><b class="t2">Ta progression reste sur ton téléphone</b><br><span class="s">Sans compte, sans publicité</span></span></div></div>
 <h2>Essai de la maquette</h2><div class="list"><button class="set" data-act="matin">${ic('sun')}<span class="mid"><b class="t2">Première ouverture de la journée</b></span>${ic('right')}</button>${sw('ramadan',S.essai==='ramadan','croissant','Ramadan dans 10 jours')}${sw('deux',S.k===2,'text','Texte à 200 %')}<a class="set" href="#cartes">${ic('cards')}<span class="mid"><b class="t2">Une séance de cartes</b></span>${ic('right')}</a><button class="set" data-act="seed">${ic('fil')}<span class="mid"><b class="t2">Voir après 3 semaines</b></span>${ic('right')}</button><a class="set" href="#lecteur-v6-refus">${ic('retry')}<span class="mid"><b class="t2">Voir une panne de YouTube</b></span>${ic('right')}</a><button class="set" data-act="reset">${ic('trash')}<span class="mid"><b class="t2">Revenir au premier jour</b></span>${ic('right')}</button></div>`}};

/* ---------- feuilles, messages ---------- */
let sheetClose=null,toastT=0,toastAt=0,piege=false,ignorer=false; /* piege : une feuille ouverte compte comme un pas en arrière */
/* le message prend sa place au-dessus des onglets et ne recouvre rien ; si une feuille est ouverte, il passe au-dessus d'elle */
const placeToast=()=>$('#toast').classList.toggle('haut',!$('#sheet').hidden);
/* le message prend sa place en bas sans rien couper : la grande image se resserre, l'écran ne remonte pas (la date reste entière) ;
   un bouton qui tomberait à cheval sur le bord passe entier sous le bord */
const VIMG='.hero .th.big,.cc .cimg';
function degage(){const t=$('#toast'),v=$('#view'),im=$(VIMG,v);v.style.marginBottom='';v.classList.remove('serre');if(im)im.style.height=im.style.aspectRatio='';
 const b=$('.btn.play',v)||$('.btn:not(.t):not(.q)',v),bas=()=>v.getBoundingClientRect().bottom,man=()=>Math.ceil(b.getBoundingClientRect().bottom+4-bas());
 if(t.hidden||!$('#sheet').hidden)return;
 if(b&&man()>0&&man()<=t.offsetHeight+24){
  if(im){const h=im.getBoundingClientRect().height,min=Math.min(h,56),serrer=()=>{const x=h-man();im.style.aspectRatio='auto';im.style.height=Math.max(min,Math.floor(x))+'px'};serrer();
   /* petit écran : le savant et le titre arabe s'effacent le temps du message */
   if(man()>0){im.style.height=h+'px';v.classList.add('serre');if(man()>0)serrer()}}
  if(man()>0&&(v.scrollTop>0||!$('.hj',v)))v.scrollTop+=man()}
 for(let k=0,m=0;k<4;k++){const y=bas(),c=$$('button,.btn,.chip,.lien,.pas a',v).map(e=>e.getBoundingClientRect()).filter(q=>q.height&&q.height<130&&q.top<y-1&&q.bottom>y+1);if(!c.length)break;m+=Math.ceil(y-Math.min(...c.map(q=>q.top)));if(m>140)break;v.style.marginBottom=m+'px'}}
function sheet(html,onClose){$('#sheet').innerHTML=`<div class="grab"></div>`+html;$('#sheet').hidden=false;$('#veil').hidden=false;$('#sheet').scrollTop=0;placeToast();sheetClose=onClose||null;if(!piege)try{history.pushState({feuille:1},'');piege=true}catch(e){}}
/* garde : le pas en arrière est déjà parti (Retour, ou changement d'écran) */
function closeSheet(garde){if($('#sheet').hidden)return;if(piege){piege=false;if(!garde){ignorer=true;history.back()}}$('#sheet').hidden=true;$('#veil').hidden=true;placeToast();degage();const f=sheetClose;sheetClose=null;if(f)f()}
function toast(t,lab,act,data){const e=$('#toast');e.innerHTML=`<span>${t}</span>`+(lab?`<button data-act="${act}" ${Object.entries(data||{}).map(([k,v])=>`data-${k}="${v}"`).join(' ')}>${lab}</button>`:'');e.hidden=false;toastAt=Date.now();placeToast();clearTimeout(toastT);if(!window.__freeze)toastT=setTimeout(()=>e.hidden=true,4000)}
function daySheet(id){const cur=S.plan[id]&&S.plan[id].d;
 sheet(`<h2>Quand ?</h2><div class="days">${[0,1,2,3,4,5,6].map(d=>`<button class="${cur===d?'on':''}" data-act="setDay" data-id="${id}" data-d="${d}">${d<2?dayName(d):cap(JR[dayAt(d).getDay()]).slice(0,3)+'.'}<small>${dayAt(d).getDate()} ${MOA[dayAt(d).getMonth()]}</small></button>`).join('')}<button class="${cur==='later'?'on':''}" data-act="setDay" data-id="${id}" data-d="later">Plus tard</button></div>${cur!=null?`<button class="btn t" data-act="unplan" data-id="${id}" style="margin-top:.5rem">${ic('x')}Retirer de mon fil</button>`:''}`)}
const voirFil=()=>{S.filTab='venir';S.filF='tout'}; /* ce qu'on vient de prévoir doit se voir */
function setPlan(id,d){S.plan[id]={d,t:S.seq++};voirFil()}
/* une seule promesse pour un livre suivi : aujourd'hui si rien n'est encore fait aujourd'hui, sinon demain */
const jourLivre=()=>dayDone(0)?1:0;
const quand=d=>d==='later'?'gardée pour plus tard':'prévue '+(d<2?dayName(d).toLowerCase():dayName(d).toLowerCase()+' '+dayDate(d));
function planLivre(b){const n=nextLesson(b);if(n&&!S.plan[n.id]){S.plan[n.id]={d:jourLivre(),t:S.seq++,auto:1}}}
function suiviTxt(b){const n=nextLesson(b),f=S.books[b]&&S.books[b].follow;if(!n)return 'La leçon suivante arrive dans ton fil';
 if(!f)return 'La leçon '+n.n+' sera '+quand(S.plan[n.id]?S.plan[n.id].d:jourLivre())+'.';
 return S.plan[n.id]?'Leçon '+n.n+' '+quand(S.plan[n.id].d)+'.':'La leçon suivante arrive dans ton fil'}
function dlRun(id){const w=window.__freeze?20:160,step=()=>{if(!(S.dl[id]>0))return;if(S.off){S.dl[id]='wait';save();return}
 S.dl[id]=Math.min(100,S.dl[id]+(window.__freeze?99:9));const here=route().n==='lecteur'&&P.id===id,b=here&&$('#dlb span');
 if(S.dl[id]>=100){save();if(here||(route().n==='fil'&&S.filF==='dl'))render();toast('Téléchargé. Disponible sans réseau.')}else{if(b)b.textContent=S.dl[id]+' %';setTimeout(step,w)}};setTimeout(step,w)}
function addJr(t,id){S.jr.push({o:0,t,id})}

/* ---------- actions ---------- */
let oubli=null;
const ACT={
 back(){const p=H[H.length-2];if(p&&p!=='#bienvenue')history.back();else go(route().n==='courts'?'#explorer':'#aujourdhui')},
 netBack(){if(S.off)ACT.offline()},
 skipWelcome(){S.first=false;S.src=null;location.hash='#explorer'},
 other(){S.src=null;ACT.goTir()},
 plan(){S.src=null;S.chain=0;location.hash='#aujourdhui'},
 goTir(){const t=S.src&&S.src.t,m=t?S.src.m:null;S.q='';S.filt={};S.mat=m||null;const f=()=>{const e=t&&document.getElementById('t-'+t)||$('#tirage'),b=$('.mbar'),v=$('#view');if(e)v.scrollTop+=e.getBoundingClientRect().top-v.getBoundingClientRect().top-(b&&getComputedStyle(b).position==='sticky'?b.offsetHeight:0)-8};if(route().n==='explorer'){render();f()}else{apres=f;location.hash='#explorer'}},
 newTir(){tirage(S.mat,true);S.src=null;save();render();$('#view').scrollTop=0;ACT.goTir2()},
 goTir2(){const e=$('.tir'),b=$('.mbar'),v=$('#view');if(e)v.scrollTop+=e.getBoundingClientRect().top-v.getBoundingClientRect().top-(b&&getComputedStyle(b).position==='sticky'?b.offsetHeight:0)-8},
 nope(d){S.nope[d.id]=jourNum();render();toast('Compris.','Annuler','nopeBack',{id:d.id})},
 nopeBack(d){delete S.nope[d.id];$('#toast').hidden=true;render()},
 mat(d){const m=d.m||null,n=route().n;closeSheet();if(m)S.vuM[m]=jourNum()+1;if(n==='sujet'&&m&&MATS.includes(route().a)){go('#sujet-'+m);return}S.mat=m;S.filt={};S.q='';if(n==='explorer'){render();$('#view').scrollTop=0}else location.hash='#explorer'},
 allMat(){sheet(`<h2>Matières</h2><div class="tiles">${MATS.map(m=>`<button class="tile${S.mat===m?' sel':''}" data-act="mat" data-m="${m}">${ic(MAT[m].ic)}<span>${MAT[m].fr}${vivant(m)?' <i class="nou"></i>':''}<small>${MAT[m].d}${vuesM(m).length?' · '+vuesTxt(vuesM(m).length):''}</small></span></button>`).join('')}</div><h2 style="margin-top:1.25rem">Rayons</h2>${rayons()}`)},
 affiner(){const f=S.filt,n=results().length;sheet(`<h2>Affiner</h2><button class="set${f.v?' on':''}" data-act="ftog" data-k="v">${ic('eye')}<span class="mid"><b class="t2">On voit le savant</b></span><span class="sw"></span></button><button class="set${f.fa?' on':''}" data-act="ftog" data-k="fa">${ic('leaf')}<span class="mid"><b class="t2">Facile pour moi</b></span><span class="sw"></span></button><h3 class="kick">Durée</h3><div class="chips wrap pfl">${DUR.map((x,i)=>`<button class="chip${f.du===i?' on':''}" data-act="aset" data-k="du" data-v="${i}">${x[0]}</button>`).join('')}</div><h3 class="kick">Savant</h3><div class="chips wrap pfl">${Object.keys(SAV).map(s=>`<button class="chip${f.s===s?' on':''}" data-act="aset" data-k="s" data-v="${s}">${esc(SAV[s].fr)}</button>`).join('')}</div><div class="colle"><button class="btn" data-act="closeSheet">${active()?(n?'Voir '+n+' leçon'+(n>1?'s':''):'Aucune leçon'):'Fermer'}</button></div>`)},
 aset(d){const k=d.k,v=k==='du'?+d.v:d.v;if(S.filt[k]===v)delete S.filt[k];else S.filt[k]=v;ACT.reAff()},
 reAff(){const t=$('#sheet').scrollTop;render();ACT.affiner();$('#sheet').scrollTop=t},
 hijri(){const x=evenement();sheet(`<h2>Date hégirienne</h2><p class="t1" style="text-align:center;margin:.5rem 0 1rem">${hijTxt(hij(0))}</p><div class="seg">${[['-1','− 1 jour'],['0','Calcul'],['1','+ 1 jour']].map(o=>`<button class="${String(decal())===o[0]?'on':''}" data-act="decal" data-v="${o[0]}">${o[1]}</button>`).join('')}</div><p class="s" style="margin-top:.75rem">Le calcul peut différer d’un jour de l’annonce de ton pays. Ce choix vaut pour ce mois.</p><div class="colle"><button class="btn" data-act="closeSheet">Fermer</button></div>`)},
 decal(d){S.hij=+d.v?{d:+d.v,mo:moisH()}:null;render();if(!$('#sheet').hidden)ACT.hijri()},
 evVoir(){const x=evenement();if(!x)return;if(evVids(x.e.id).length&&!S.evO){S.evO=true;S.mini=null;P.playing=false;render();if(x.e.ap)toast('La date dépend de l’annonce officielle.');return}
  sheet(`<h2>${x.e.nom}</h2><p class="t2">${cap(evDelai(x))} · ${dayDate(x.o)}</p><p class="s" style="margin-top:.375rem">${x.e.ap?'La date dépend de l’annonce officielle.':hijTxt(hij(x.o))}</p>${S.off?'<p class="s">Sans Internet : seulement les leçons du téléphone.</p>':''}<button class="btn q" data-act="closeSheet" style="margin-top:1rem">Fermer</button>`)},
 evNon(d){S.evO=false;S.evX[d.e]=(S.evX[d.e]||0)+1;render()},
 matin(){S.ouv=null;S.nv=null;for(const a in S.words){delete S.words[a].rev;delete S.words[a].rl}S.evX={};S.mini=null;P.playing=false;S.first=false;ouverture();location.hash='#aujourdhui'},
 ramadan(){S.essai=S.essai?null:'ramadan';fixeNow();S.ouv=null;S.evX={};ouverture();render();toast(S.essai?'On fait comme si c’était le 29 janvier 2027.':'Retour à la vraie date.')},
 deux(){S.k=S.k===2?1:2;applyLook();render()},
 nvMax(d){S.nvMax=+d.v;render()},
 motsTard(d){S.motsNon[d.id]=1;render();toast('D’accord. Tes mots restent dans « Mots ».')},
 interet(d){S.asked=true;S.interet=d.m||null;render();toast(d.m?'C’est noté. Tu verras davantage de leçons « '+MAT[d.m].fr+' ».':'D’accord. Tu pourras choisir plus tard.')},
 update(d,el){const b=$('#upd');if(!b)return;el.disabled=true;el.textContent='…';const bar=$('.bar',b);bar.hidden=false;bar.style.display='block';requestAnimationFrame(()=>requestAnimationFrame(()=>$('i',bar).style.width='100%'));
  setTimeout(()=>{S.upd=true;save();render();toast('Durus est à jour.')},window.__freeze?50:1400)},
 keep(d){if(kept(d.id)){daySheet(d.id);return}if(S.plan[d.id]){delete S.plan[d.id].auto;render();toast('Gardé dans ton fil.','Choisir un jour','day',{id:d.id});return}setPlan(d.id,'later');render();toast('Gardé pour plus tard.','Choisir un jour','day',{id:d.id})},
 day(d){$('#toast').hidden=true;daySheet(d.id)},
 setDay(d){const dd=d.d==='later'?'later':+d.d;setPlan(d.id,dd);closeSheet();render();toast(dd==='later'?'Gardé pour plus tard.':'Prévu '+(dd<2?dayName(dd).toLowerCase():dayName(dd).toLowerCase()+' '+dayDate(dd))+'.')},
 unplan(d){oubli={id:d.id,p:S.plan[d.id]};delete S.plan[d.id];closeSheet();render();toast('Retiré de ton fil.','Annuler','keepBack',{id:d.id})},
 keepBack(d){if(oubli&&oubli.id===d.id&&oubli.p){S.plan[d.id]=oubli.p;voirFil()}else setPlan(d.id,'later');$('#toast').hidden=true;render()},
 tomorrow(d){setPlan(d.id,1);location.hash='#fil';toast('Prévu pour demain.')},
 retry(d){P.id=null;go('#lecteur-'+d.id)},
 goDl(){S.filTab='venir';S.filF='dl';location.hash='#fil'},
 toggle(){if(S.off&&P.id&&S.dl[P.id]!==100){toast('Pas de réseau.');return}if(P.ended){ACT.replay();return}P.playing=!P.playing;syncPlay()},
 replay(){if(P.q&&P.qi){go('#lecteur-'+P.q[0]+'-'+P.mode);return}P.pos=0;P.ended=false;P.playing=true;render()},
 seek(d,el,ev){const r=el.getBoundingClientRect();let x=ev&&ev.clientX?(ev.clientX-r.left)/r.width:Math.min(.97,P.pos+.3);P.pos=Math.max(0,Math.min(.985,x));P.ended=false;S.pos[P.id]=P.pos;tickDom();if(!P.playing){P.playing=true;syncPlay()}},
 pip(){if(P.ended||!P.id){toast('La leçon est terminée.');return}P.playing=true;S.mini=P.id;ACT.back()},
 cdOui(){if(!CD)return;const h='#lecteur-'+CD.id;cdStop();go(h)},
 cdNon(){cdStop();render()},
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
 motVoir(d){const a=d.w,x=S.words[a],l=PH(a);sheet(`<div class="wd"><p class="w ar">${a}</p><p class="m">${seT(x.fr)}</p>${x.b!==a?`<p class="s">vient de <span class="ar">${x.b}</span>${J().lg==='ar'||meme(x.fr,x.bf)?'':' · '+esc(x.bf)}</p>`:''}${l&&!S.faux[a]?`<p class="ar" style="font-size:1.25rem;margin-top:1rem">${l.w.map(w=>w[0]).join(' ')}</p><p class="s">${seT(l.fr)}</p><p style="margin-top:.5rem"><span class="tag ex">Exemple</span></p>`:''}</div>${x.st==='known'?`<button class="btn q" data-act="oublie" data-w="${a}">${ic('retry')}Le revoir</button>`:`<button class="btn" data-act="know" data-w="${a}">${ic('check')}Je le connais</button>`}`)},
 oublie(d){const x=S.words[d.w];x.st='keep';x.n=0;delete x.rev;closeSheet();render();toast('Il revient dans tes cartes.')},
 word(d){const w=SUB[d.i].w[d.k],l=SUB[d.i],was=P.playing,st=S.words[w[0]];P.playing=false;syncPlay();S.hint=true;
  sheet(`<div class="wd"><p class="w ar">${w[0]}</p><p class="m">${esc(w[1])}</p>${w[2]!==w[0]?`<p class="s">vient de <span class="ar">${w[2]}</span>${meme(w[1],w[3])?'':' · '+esc(w[3])}</p>`:''}<p class="ar" style="font-size:1.25rem;margin-top:1rem">${l.w.map(x=>x[0]).join(' ')}</p><p class="s">${seT(l.fr)}</p></div>
  ${st?`<div class="btn q">${ic('check')}${st.st==='known'?'Tu le connais':'Déjà gardé'}</div>`:`<button class="btn" data-act="keepWord" data-i="${d.i}" data-k="${d.k}">${ic('keep')}Garder</button><button class="btn t" data-act="knowWord" data-i="${d.i}" data-k="${d.k}">Je le connais</button>`}`,()=>{if(was&&route().n==='lecteur'){P.pos=Math.max(0,P.pos-.01);P.playing=true;syncPlay()}})},
 keepWord(d){const w=SUB[d.i].w[d.k];S.words[w[0]]={fr:w[1],b:w[2],bf:w[3],st:'keep',n:0,v:P.id};closeSheet();refreshSubs();toast('Gardé. Tu le reverras ce soir.','Mes mots','goto',{h:'#mots'})},
 knowWord(d){const w=SUB[d.i].w[d.k];S.words[w[0]]={fr:w[1],b:w[2],bf:w[3],st:'known',n:2,v:P.id};closeSheet();refreshSubs();toast('Noté : tu le connais.')},
 know(d){S.words[d.w].st='known';closeSheet();render();toast('Noté : tu le connais.')},
 goto(d){$('#toast').hidden=true;location.hash=d.h},
 trFilter(){S.filt={tr:true};S.q='';S.mat=null},
 fset(d){const k=d.k;if(d.v==='')delete S.filt[k];else S.filt[k]=(k==='du'||k==='niv')?+d.v:d.v;closeSheet();render()},
 ftog(d){S.filt[d.k]=!S.filt[d.k];if(!S.filt[d.k])delete S.filt[d.k];ACT.reAff()},
 fclear(){S.filt={};S.q='';render();$('#view').scrollTop=0},
 have(d){const b=S.books[d.b]=S.books[d.b]||{};b.have=!b.have;render();toast(b.have?'Parfait. Ouvre ton livre pendant la leçon.':'D’accord.')},
 find(d){const k=LIV[d.b];sheet(`<h2>Trouver « ${esc(k.fr)} »</h2><p class="s" style="margin:-.25rem 0 .5rem">Des liens simples. Durus ne gagne rien.</p><div class="list">${['Une librairie islamique','Amazon','Le lire en ligne, gratuitement'].map(t=>`<button class="set" data-act="vendor">${ic('link')}<span class="mid"><b class="t2">${t}</b></span><span class="tag ex">Exemple</span></button>`).join('')}</div>`)},
 vendor(){closeSheet();toast('Dans l’application, le site s’ouvre ici.')},
 follow(d){const b=S.books[d.b]=S.books[d.b]||{};b.follow=!b.follow;const n=nextLesson(d.b);if(b.follow){planLivre(d.b);voirFil()}else for(const v of lessons(d.b))if(S.plan[v.id]&&S.plan[v.id].auto)delete S.plan[v.id];render();toast(b.follow?(n?'Suivi. '+suiviTxt(d.b):'Livre suivi.'):'Tu ne suis plus ce livre.',b.follow?'Voir':null,'goto',{h:'#fil'})},
 suivre(d){S.suiv[d.s]=!S.suiv[d.s];if(!S.suiv[d.s])delete S.suiv[d.s];render();toast(S.suiv[d.s]?'Suivi. Ses leçons passent en premier.':'Tu ne le suis plus.')},
 lireTout(d,el){el.previousElementSibling.classList.remove('clipar');el.hidden=true},
 flip(){if(CS&&!CS.flip&&CS.q[CS.i]){stopSon();CS.flip=true;render()}},
 grade(d){const it=CS.q[CS.i];if(!it||!CS.flip)return;const a=it.a;stopSon();let x=S.words[a];if(!x){x=S.words[a]={...base(a),st:'keep',n:0,v:CS.lecon&&CS.vl&&CS.vl.includes(a)?CS.lecon:leconDe(a)};S.nv={k:jourCle(),n:nvFaits()+1}}
  if(!x.vu){x.vu=1;CS.nv.push(a)}if(!it.bis)CS.fait++;
  /* relecture libre : elle compte dans les cartes du jour, elle ne change pas la mémoire du mot */
  if(it.lib){x.rl=(x.rl||0)+1;if(!+d.g&&!it.bis)CS.q.push({a,bis:1,lib:1})}else if(+d.g){x.n=(x.n||0)+1;x.rev=1;if(x.n>=2)x.st='known'}else{x.n=0;if(it.bis)x.rev=1;else CS.q.push({a,bis:1})}
  CS.i++;CS.flip=false;CS.auto=true;if(CS.i>=CS.q.length)finCS();render(+d.g?'g1':'g0')},
 reviser(){CS=null;location.hash='#cartes'},
 encore(){const l=encorePile(5);finCS();CS=seance(l);CS.auto=true;if(route().n==='cartes'&&!route().a)render(true);else{garde=true;if(route().n==='cartes')go('#cartes');else location.hash='#cartes'}},
 courants(){S.courants=jourCle();CS=seance(pile());CS.courants=1;CS.auto=true;garde=true;if(route().n==='cartes')render(true);else location.hash='#cartes'},
 finCards(){const l=CS&&CS.lecon;finCS();CS=null;location.hash=l?'#aujourdhui':'#mots'},
 closeCards(){ACT.back()},
 reecoute(){if(SN.st&&SN.boucle){stopSon();boucDom();return}jouer()},
 lent(){S.lent=!S.lent;const b=$('[data-act=lent]');b.classList.toggle('on',S.lent);b.setAttribute('aria-pressed',S.lent);if(SN.st)jouer();else jouer()},
 boucle(){if(SN.boucle){stopSon();boucDom();return}SN.boucle=true;jouer();boucDom();sonDom();if(!S.aideB){S.aideB=true;toast('Écoute, puis répète pendant le silence.')}},
 carteRegl(){stopSon();boucDom();carteSheet()},
 cv(d){const c=S.cv;c[d.k]=c[d.k]?0:1;if(!c.son&&!c.ph){c[d.k==='son'?'ph':'son']=1;toast('Il faut le son ou la phrase.')}render();carteSheet()},
 cas(d){S.son=d.v;stopSon();render();carteSheet()},
 faux(){const a=CS.q[CS.i].a;sheet(`<h2>La phrase est fausse</h2><div class="list">${['L’arabe écrit ne correspond pas au son','La traduction est fausse','Le son est coupé'].map((t,i)=>`<button class="set" data-act="fauxOui" data-w="${a}" data-r="${i}">${ic(['text','lang','son'][i])}<span class="mid"><b class="t2">${t}</b></span></button>`).join('')}</div>`)},
 fauxOui(d){S.faux[d.w]=+d.r;closeSheet();stopSon();render();toast('Merci. Cette phrase est mise de côté.','Annuler','fauxNon',{w:d.w})},
 fauxNon(d){delete S.faux[d.w];$('#toast').hidden=true;render()},
 voirL(d){S.pos[d.id]=.3;S.src=null;location.hash='#lecteur-'+d.id},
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
 seed(){seed();fixeNow();P={id:null};CS=null;location.hash='#aujourdhui';render();toast('Voici Durus après 3 semaines.')},
 reset(){S=S0();fixeNow();S.ouv=jourCle();save();P={id:null};CS=null;applyLook();location.hash='#bienvenue'},
 closeSheet(){closeSheet()}
};

/* ---------- lecture simulée ---------- */
const simDur=v=>Math.max(14,Math.min(40,v.d/6));
function syncPlay(){const pl=$('#pl');if(pl)pl.classList.toggle('playing',P.playing);const pp=$('#ppi');if(pp)pp.innerHTML=ic(P.playing?'pause':'play');renderMini()}
function refreshSubs(){const s=$('#subs');if(s&&P.id){const d=document.createElement('div');d.innerHTML=subsHtml(V(P.id));s.replaceWith(d.firstChild)}}
function tickDom(){const v=V(P.id);if(!v)return;const pb=$('#pb'),pt=$('#pt');if(pb)pb.style.width=P.pos*100+'%';if(pt)pt.textContent=clock(P.pos*v.d);
 const s=$('#subs');if(s&&v.st&&!$('#sheet:not([hidden])')){const i=Math.floor(P.pos*NSUB*2)%NSUB;if(+s.dataset.i!==i)refreshSubs()}}
function finish(){const v=V(P.id);S.finie=v.id;P.playing=false;P.ended=true;P.pos=1;S.pos[v.id]=1;if(v.x&&P.q){if(P.qi===P.q.length-1&&!S.done[v.x]){S.done[v.x]=1;addJr('c',v.x)}}else if(!S.done[v.id]){S.done[v.id]=1;if(v.b&&!S.jr.some(e=>e.t==='b'&&e.id===v.b))addJr('b',v.b);addJr('v',v.id)}delete S.plan[v.id];if(v.b&&S.books[v.b]&&S.books[v.b].follow)planLivre(v.b);S.first=false;S.skip=[];if(!S.mini&&P.mode==null)cdPart(v);save();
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
function applyLook(){const dark=S.theme==='dark'||(S.theme==='auto'&&matchMedia('(prefers-color-scheme:dark)').matches);document.documentElement.dataset.theme=dark?'dark':'light';document.documentElement.style.setProperty('--k',S.k);document.documentElement.classList.toggle('xl',S.k>=1.3);document.documentElement.classList.toggle('xxl',S.k>=1.8)}
function renderMini(){const m=$('#mini'),r=route().n;$('#phone').classList.toggle('avecmini',!!S.mini);if(!S.mini||r==='lecteur'||r==='courts'||r==='cartes'||r==='bienvenue'){m.hidden=true;return}const v=V(S.mini);m.hidden=false;
 m.innerHTML=`<a href="${lk(v)}" aria-label="Rouvrir la leçon"><span class="th" style="background-image:url(${IMG[v.id][0]})"></span><span class="clip1" style="flex:1">${esc(v.fr)}</span></a><button class="ib" data-act="miniToggle" aria-label="Lecture ou pause">${ic(P.playing?'pause':'play').replace('class="i"','class="i pp"')}</button><button class="ib" data-act="miniClose" aria-label="Fermer">${ic('x')}</button>`}
const HAUT={};let retour=false; /* en revenant en arrière, on retrouve l'écran à la même hauteur */
let lastRoute='',apres=null,garde=false;
function render(anim){let r=route();if(!SCR[r.n]||(r.n==='lecteur'&&!V(r.a))||(r.n==='bienvenue'&&!S.first)){go(S.first&&r.n!=='bienvenue'?'#bienvenue':'#aujourdhui');return}
 if(CD&&!(r.n==='lecteur'&&r.a===CD.de))cdStop();
 const key=location.hash,same=key===lastRoute,view=$('#view'),top=view.scrollTop;
 if(r.n!=='lecteur'&&r.n!=='courts'&&P.id&&!S.mini){if(P.playing&&P.mode!=='court'&&!P.ended)S.mini=P.id;else if(P.mode==='court'||P.ended||!P.playing){P.playing=false}}
 if(r.n!=='cartes'){finCS();CS=null;stopSon()}else if(!garde&&lastRoute!==location.hash)CS=null;garde=false;
 if(r.n==='explorer'&&lastRoute!==location.hash){if(S.exT&&Date.now()-S.exT>18e5&&!apres){S.q='';S.filt={};S.mat=null}}
 if(r.n==='explorer'||r.n==='sujet')S.exT=Date.now();
 const o=SCR[r.n](r.a,r.b),mx=$('#mch')&&$('#mch').scrollLeft;
 /* sans Internet : une ligne fine sous le titre, partout */
 if(S.off&&o.tabs!==false)o.html=o.html.replace('</h1>','</h1><p class="offl">Sans Internet. Ce qui est dans le téléphone marche.</p>');
 view.innerHTML=`<div class="scr${o.flush?' flush':''}${o.cls?' '+o.cls:''}"${same&&!anim?' style="animation:none"':typeof anim==='string'?` data-a="${anim}"`:''}>${o.html}</div>`;
 if(!same&&lastRoute)HAUT[lastRoute]=top;view.scrollTop=same?top:retour?HAUT[key]||0:0;retour=false;lastRoute=key;
 $('#tabs').hidden=o.tabs===false;$$('#tabs a').forEach(a=>a.getAttribute('href')==='#'+o.tab||a.dataset.tab===o.tab?a.setAttribute('aria-current','page'):a.removeAttribute('aria-current'));
 { const c=$('#mch');if(c){const on=$('.on',c);if(mx!=null)c.scrollLeft=mx;if(on){const a=on.getBoundingClientRect(),b=c.getBoundingClientRect();if(a.left<b.left+8||a.right>b.right-8)c.scrollLeft+=a.left-b.left-(b.width-a.width)/2}}}
 $$('.clipar').forEach(e=>{if(e.scrollHeight>e.clientHeight+4)e.nextElementSibling.hidden=false});
 if(CS&&CS.auto&&r.n==='cartes'){CS.auto=false;const a=CS.q[CS.i];if(a&&S.cv.auto&&S.cv.son&&cas()!=='rien'&&S.faux[a.a]==null&&!window.__freeze)jouer()}
 renderMini();save();
 if(!same){if(Date.now()-toastAt>400)$('#toast').hidden=true;closeSheet(true);try{window.embed&&embed.emit({ecran:key,titre:o.titre})}catch(e){}}
 if(apres){const f=apres;apres=null;f()}
 degage()}
/* le message arrive ou part : la place est recalculée */
new MutationObserver(degage).observe($('#toast'),{attributes:true,attributeFilter:['hidden'],childList:true});
addEventListener('popstate',()=>{if(ignorer){ignorer=false;return}if(piege)closeSheet(true)});
addEventListener('hashchange',()=>{if(location.hash.includes('/'))history.replaceState(null,'',propre(location.hash));
 const h=location.hash;if(rep){H[Math.max(0,H.length-1)]=h;rep=false}else if(H[H.length-2]===h){H.pop();retour=true}else H.push(h);render()});
document.addEventListener('click',e=>{const l=e.target.closest('a[href^="#"]');if(!l)return;const n=l.getAttribute('href'),c=route().n;
 /* 2e appui sur l'onglet Explorer : retour en haut, tout effacé */
 if(l.closest('#tabs')&&n==='#explorer'&&c==='explorer'){S.q='';S.filt={};S.mat=null;render();$('#view').scrollTop=0;return}
 /* d'où vient la leçon : tirage, événement, recommandation ou plan */
 if(n.startsWith('#lecteur-')&&!l.closest('#mini')){if(l.closest('.reco'))S.chain=(S.chain||0)+1;else{S.chain=0;S.src=l.dataset.tir?{t:n.slice(9),m:S.mat}:l.dataset.ev?{ev:l.dataset.ev}:null}save()}
 /* la même vidéo dans une autre file : repartir proprement */
 /* de vidéo en vidéo et de court en court : « Retour » sort du lecteur */
 if((c==='lecteur'||c==='courts')&&n.startsWith('#'+c+'-')){e.preventDefault();go(n)}});
document.addEventListener('click',e=>{const el=e.target.closest('[data-act]');if(e.target.id==='veil'){closeSheet();return}if(!el)return;if(!/^cd/.test(el.dataset.act))cdFin();const f=ACT[el.dataset.act];if(f){f(el.dataset,el,e);save()}});
document.addEventListener('input',e=>{const t=e.target;if(t.id==='q'){S.q=t.value;$('#exb').innerHTML=exBody();save()}else if(t.id==='lq')$('#lvb').innerHTML=livBody(t.value);else if(t.id==='cq')$('#crb').innerHTML=corBody(t.value)});
try{matchMedia('(prefers-color-scheme:dark)').addEventListener('change',()=>applyLook())}catch(e){}
window.__reset=m=>{cdStop();clearTimeout(toastT);stopSon();CS=null;if(m==='seed')seed();else{S=S0();S.ouv=jourCle();save()}fixeNow();apres=null;garde=false;P={id:null};CS=null;lastRoute='';toastAt=0;H=[];applyLook();$('#toast').hidden=true;$('#sheet').hidden=true;$('#veil').hidden=true;sheetClose=null;piege=false;ignorer=false};
/* gestes : carte (haut = sens, gauche = à revoir, droite = je sais) ; mot (droite = je le connais) */
let G=null;
addEventListener('touchstart',e=>{G=null;if(!$('#sheet').hidden||e.touches.length>1)return;const t=e.target,c=route().n,el=c==='cartes'?t.closest('.cc'):c==='mots'?t.closest('.wrow[data-st=keep]'):null;if(el)G={el,c,x:e.touches[0].clientX,y:e.touches[0].clientY,dx:0,dy:0}},{passive:true});
addEventListener('touchmove',e=>{if(!G)return;G.dx=e.touches[0].clientX-G.x;G.dy=e.touches[0].clientY-G.y;if(Math.abs(G.dx)>12&&Math.abs(G.dx)>Math.abs(G.dy)*1.5&&(G.c==='mots'?G.dx>0:CS&&CS.flip))G.el.style.transform=`translateX(${G.dx}px)`;else G.el.style.transform=''},{passive:true});
addEventListener('touchend',()=>{if(!G)return;const g=G;G=null;const h=Math.abs(g.dx)>Math.abs(g.dy)*1.5&&Math.abs(g.dx)>70;g.el.style.transform='';
 if(g.c==='mots'){if(h&&g.dx>0)ACT.know({w:g.el.dataset.w})}
 else if(CS&&CS.flip&&h)ACT.grade({g:g.dx>0?1:0});
 else if(CS&&!CS.flip&&g.dy<-60&&Math.abs(g.dy)>Math.abs(g.dx)*1.5)ACT.flip()});
window.__state=()=>JSON.stringify(S)+JSON.stringify(P)+JSON.stringify(CS)+JSON.stringify(SN)+JSON.stringify(CD);
applyLook();fixeNow();ouverture();
try{const h=window.embed&&embed.input&&embed.input()?.hash;if(h&&!location.hash)history.replaceState(null,'',propre(h))}catch(e){}
if(location.hash.includes('/'))history.replaceState(null,'',propre(location.hash));
if(!location.hash||!SCR[route().n])history.replaceState(null,'',S.first?'#bienvenue':'#aujourdhui');
H=[location.hash];
render();
