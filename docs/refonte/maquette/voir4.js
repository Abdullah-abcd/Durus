/* ================= voir4.js : regarder et chercher (maquette 4, développeur C) =================
   EXPERIENCE-4.md §6 (lecteur), §7 (Coran, savant), §8 (Emporter), §9 (chercher).
   Tout est dans une fonction : rien ne fuit, sauf window.D4 (contrat entre les trois parties). */
window.D4=window.D4||{};D4.nouveautes=D4.nouveautes||[];
Object.assign(ICONS,{
 casque:'<path d="M4 14.500v-2a8 8 0 0116 0v2"/><rect x="3.500" y="13.500" width="4" height="6.500" rx="1.800"/><rect x="16.500" y="13.500" width="4" height="6.500" rx="1.800"/>',
 coller:'<rect x="5" y="4.500" width="14" height="16" rx="2.500"/><path d="M9 4.500V3.500h6v2H9zM12 10v6M9.300 13.500L12 16.200l2.700-2.700"/>',
 envoyer:'<path d="M20 4L10.500 13.500M20 4l-6 16-3.500-6.500L4 10z"/>',
 etincelle:'<path d="M12 4l1.700 5.300L19 11l-5.300 1.700L12 18l-1.700-5.300L5 11l5.300-1.700zM18.500 16.500v4M16.500 18.500h4"/>',
 bouclierp:'<path d="M12 3.500l7 2.600v5.400c0 4.300-2.900 7.600-7 9-4.100-1.400-7-4.700-7-9V6.100z" fill="currentColor"/><path d="M8.800 12l2.300 2.300 4.200-4.600" style="stroke:var(--surface,var(--sf))"/>',
 bouclierc:'<path d="M12 3.500l7 2.600v5.400c0 4.300-2.900 7.600-7 9-4.100-1.400-7-4.700-7-9V6.100z"/><path d="M8.800 12l2.300 2.300 4.200-4.600"/>',
 pause4:'<path d="M9 6v12M15 6v12"/>'});
(()=>{
const D=window.D4,LG=()=>J().lg,Ex='<span class="tag ex">Exemple</span>';
const E4=()=>S.c4||(S.c4={rec:[],paq:{},libre:41}); /* état de cette partie */

/* ---------- vidéos en plus : les récitations, les passages des compilations, les leçons entières ---------- */
const PL={};
const pose=v=>{PL[v.id]=v;IMG[v.id]=[APLAT];v.ni=1;if(v.y)YT[v.id]=v.y;if(v.en)D3.en[cle(v.fr)]=v.en;D3.ar[cle(v.fr)]=v.ar;return v};
const Q4={e2c:'Que veut dire l’attestation de foi ?',e2b:'Sur quoi l’islam est-il bâti ?'}; /* la question à laquelle une leçon du Chemin répond */
const SOU=D.sourates;
/* leçon entière d'un court : exemple. Le passage est coupé dans cette leçon (compilation validée), la durée de la leçon n'est pas connue. */
pose({id:'ent1',y:'JM3uSjrDhPk',s:'uthaymin',m:'fiqh',d:2520,c:'T',st:0,fr:'Ce qui annule le jeûne : la leçon entière',en:'What breaks the fast: the full lesson',ar:'مفطرات الصيام: الدرس كاملًا',ex4:1});
const ENTIERE={jeune1x2:{id:'ent1',fin:283}}; /* court → leçon entière, lien sûr seulement */

/* leçons du Chemin (chemin4.js), dans l'ordre à suivre : l'étape demandée, les étapes ouvertes, puis les autres.
   Dans une étape : l'ordre de la série, la langue de l'appli d'abord. */
const etVids=n=>[...D.lecons(n),...D.autres(n)];
const etape=()=>D.etapeEnCours()||1;
const cheminL=k=>[...new Set([...(k?[k]:[]),...D.ordreEtapes(),2,3,4,5,6,7,8,9,10,11,12,1])].flatMap(etVids);
D.videosEtape=etVids;

/* ---------- Coran : récitateurs. Lecture (Hafs) lue sur mp3quran.net le 24/12/2026. Hors de la liste des savants (clé cachée). ---------- */
const REC=[['soudays','As-Soudays','As-Sudais','عبد الرحمن السديس'],['mouayqili','Al-Mou’ayqilî','Al-Muaiqly','ماهر المعيقلي'],['housari','Al-Housarî','Al-Husary','محمود خليل الحصري'],['dawsari','Yâsir ad-Dawsarî','Yasser Al-Dosari','ياسر الدوسري'],['jouhani','Al-Jouhanî','Al-Juhany','عبد الله عواد الجهني'],['houdhayfi','Al-Houdhayfî','Al-Hudhaify','علي الحذيفي'],['qasim','’Abd al-Mouhsin al-Qâsim','Abdul Muhsin Al-Qasim','عبد المحسن القاسم'],['thoubayti','Ath-Thoubaytî','Al-Thubaity','عبد البارئ الثبيتي'],['chouraym','Ach-Chouraym','Al-Shuraim','سعود الشريم']];
const rec=k=>REC.find(r=>r[0]===k);
for(const[k,fr,en,ar]of REC){Object.defineProperty(SAV,'q'+k,{value:{fr,ar},enumerable:false});D3.en[cle(fr)]=en;D3.ar[cle(fr)]=ar}
const AUTRES={soudays:2,mouayqili:1}; /* exemple : autres vidéos trouvées pour la même sourate */
D.v=id=>{if(PL[id])return PL[id];const m=/^q([a-z]+?)(\d{1,3})([abc]?)$/.exec(id||'');if(!m||!rec(m[1])||!SOU[m[2]-1]||m[3]&&'abc'.indexOf(m[3])>=(AUTRES[m[1]]||0))return undefined;
 const x=SOU[m[2]-1],b=m[3]?' (autre vidéo'+(m[3]==='a'?'':' 2')+')':'',b2={en:b?' (another video'+(m[3]==='a'?'':' 2')+')':'',ar:b?' (مقطع آخر'+(m[3]==='a'?'':' 2')+')':''};
 return pose({id,q4:m[1],n4:x.n,s:'q'+m[1],m:'coran',k:'r',d:Math.max(40,x.a*9),dx:1/* durée inconnue : jamais affichée dans une liste */,c:'T',st:0,cal:'سورة '+x.ar,fr:`Sourate ${x.t}${b}`,en:`Surah ${x.t}${b2.en}`,ar:`سورة ${x.ar}${b2.ar}`})};
const qid=(r,n)=>'q'+r+n;

/* ---------- lecteur : audio seul ---------- */
const stL=v=>LG()==='ar'?v.st>0:v.l||v.lg?(v.l||v.lg)===LG():LG()==='fr'?v.st===2||!!v.tr:false; /* sous-titres dans la langue de l'appli */
const pilA=()=>`<span class="pa4">${ic('casque')}<span>${E4().vieux?'Audio seul':'Audio seul · moins de données'}</span></span>`;
const audDom=()=>{const p=$('#pl');if(!p)return;p.classList.toggle('aud',!!S.aud);const b=$('[data-act=aud4]');if(b){b.classList.toggle('on',!!S.aud);b.setAttribute('aria-pressed',!!S.aud)}const x=$('.pa4',p);if(S.aud&&!x)p.insertAdjacentHTML('beforeend',pilA());else if(!S.aud&&x)x.remove();const t=$('.th',p);if(S.aud)t.classList.remove('live')
 ;else if(IMG[P.id]&&IMG[P.id].length>1)t.classList.add('live')};
ACT.aud4=()=>{S.aud=!S.aud;audDom()}; /* le son ne se coupe pas : rien n'est redessiné */
const garde4=id=>S.plan[id]&&!S.plan[id].auto;
const dem4=(id,cls)=>{const g=garde4(id),d=g&&S.plan[id].d,t=!g||d===1?'Demain':'Gardé';return`<button class="dm4${g?' on':''}${cls?' '+cls:''}" data-act="dem4" data-id="${id}" aria-label="${g?'Gardé, changer le jour':'Garder pour demain'}">${ic(g?'check':'plus')}<span>${t}</span></button>`};
const demDom=id=>$$(`[data-act=dem4][data-id="${id}"]`).forEach(b=>{b.outerHTML=dem4(id,b.classList.contains('col')?'col':'')});
let long4=0,longT=0;
ACT.dem4=d=>{if(long4){long4=0;return}if(garde4(d.id)){daySheet(d.id);return}setPlan(d.id,1);demDom(d.id)};
/* appui long : la feuille « Quand ? » */
addEventListener('pointerdown',e=>{const b=e.target.closest&&e.target.closest('[data-act=dem4]');clearTimeout(longT);long4=0;if(b)longT=setTimeout(()=>{long4=1;daySheet(b.dataset.id)},550)});
for(const g of['pointerup','pointercancel','pointermove'])addEventListener(g,e=>{if(g!=='pointermove'||Math.abs(e.movementY)>4)clearTimeout(longT);if(g!=='pointermove')setTimeout(()=>long4=0,60)});
const rang4=v=>{const dl=S.dl[v.id],r=v.k==='r';return`<div class="act4"><button data-act="aud4" class="${S.aud?'on':''}" aria-pressed="${!!S.aud}">${ic('casque')}<span>Audio seul</span></button>${r?'':`<button data-act="ccSheet"${aTexte(v)?'':' disabled'}>${ic('cc')}<span>Sous-titres</span></button>`}${dem4(v.id,'col')}<button class="${dl===100?'on':''}" data-act="dl" data-id="${v.id}" id="dlb">${ic(dl===100?'check':dl==='wait'?'clock':'dl')}<span>${dl===100?'Emporté':dl==='wait'?'En attente':dl?dl+' %':'Emporter'}</span></button></div>`};

/* ---------- « Après cette leçon » : quatre places, chacune sa règle ---------- */
const LARGES=new Set(['croyance','fiqh','hadith','tafsir','Sira','famille','comportement','au-delà','langue arabe','foi','Coran']);
const themes=v=>{const w=[...lst(v.fr),...lst(v.ar)];return CONS.filter(c=>!LARGES.has(c.k)&&ici(w,{v:c.v})).map(c=>c.k)};
function places(v){const now=new Set(S.jr.filter(e=>e.o===0&&e.t==='v').map(e=>(V(e.id)||{}).s)),f=filJr(),prop=J().prop;
 const libre=x=>x&&x.id!==v.id&&!D.vue(x)&&!S.nope[x.id]&&!S.plan[x.id]&&x.k!=='r'&&!x.ex4&&(!S.off||S.dl[x.id]===100)&&(!horsSaison(x)||horsSaison(v)&&x.m===v.m)&&!(prop&&prop.de===v.id&&prop.id===x.id);
 const tri4=l=>l.map((x,i)=>({x,i,k:[stL(x)?0:1,Math.abs(x.d-600)>1200?2:Math.abs(x.d-600)>300?1:0,now.has(x.s)?1:0]})).sort((a,b)=>a.k[0]-b.k[0]||a.k[1]-b.k[1]||a.k[2]-b.k[2]||a.i-b.i).map(o=>o.x);
 const tout=[...VID,...SEG].filter(x=>libre(x)&&!(x.b&&x.n>1)),n=etape();
 const chem=k=>cheminL(k).filter(libre);
 const serie=v.b?lessons(v.b).filter(x=>x.n===v.n+1&&libre(x)):v.serie?D.leconsChemin.filter(x=>x.serie===v.serie&&x.sn===v.sn+1&&libre(x)):[],court=!!v.sh&&!ENTIERE[v.id];
 const src=S.src||{},ev=src.ev?evVids(src.ev).filter(libre):[],E=(t,l)=>l.map(x=>({x,t}));
 const p1=court?E('Le même sujet, par le même savant',tri4(tout.filter(x=>x.s===v.s&&x.m===v.m))):[...E('La suite',serie),...ev.map(x=>({x,t:(EV.find(e=>e.id===src.ev)||{nom:'Vendredi'}).nom}))];
 p1.push(...E('La suite de ton chemin',chem(n)));
 const T=themes(v),ms=tout.filter(x=>x.m===v.m&&x.s!==v.s&&x.d<=600),p2=[...E('Même sujet',tri4(ms.filter(x=>themes(x).some(t=>T.includes(t))))),...E('Même matière',tri4(ms))];
 const p3=E('Fait avancer ton chemin',chem(n)),p3b=E('Fait avancer ton chemin',chem(1));
 const mv=new Set(Object.keys(S.done).map(V).filter(Boolean).map(x=>x.m)),p4=[...E('Facile pour toi',tri4(tout.filter(x=>part(x)>=90&&mv.has(x.m)))),...E('Même savant',tri4(tout.filter(x=>x.s===v.s))),...E('À découvrir',tri4(tout))];
 return{p1,p2,p3,p3b,p4}}
function idees(v,tour){const p=places(v),pris=new Set(),o=[];
 const prend=l=>{const vus=new Set(),u=l.filter(c=>!pris.has(c.x.id)&&!vus.has(c.x.id)&&vus.add(c.x.id));if(!u.length)return null;const c=u[tour%u.length];pris.add(c.x.id);o.push({id:c.x.id,t:c.t});return c};
 const a=prend(p.p1);prend(p.p2);prend(a&&a.t==='La suite de ton chemin'?p.p3b:p.p3);prend(p.p4);return o}
D.idees=(id,t)=>idees(V(id),t||0);
const ligne4=(x,t)=>{const q=QST[x.id]||Q4[x.id];return`<div class="row r4"><a class="row" href="#lecteur-${x.id}" style="padding:0;flex:1;min-width:0">${th(x)}<span class="mid"><span class="c4et${/chemin/.test(t)?' ch':''}">${t}</span><b class="t2 clip2">${esc(x.fr)}</b>${q?`<span class="s c4q clip2">${esc(q)}</span>`:''}<span class="s">${esc(SAV[x.s].fr)}${badge(x)}</span></span></a>${dem4(x.id)}</div>`};
function apres4(v){const k=v.id+'|'+!!P.ended+'|'+(S.off?1:0)+'|'+etape();if(!S.id4||S.id4.k!==k)S.id4={k,n:0,l:idees(v,0)};
 const l=S.id4.l.filter(c=>V(c.id));return l.length?`<h2>Après cette leçon</h2><div class="reco">${l.map(c=>ligne4(V(c.id),c.t)).join('')}</div>${S.off?'':`<button class="btn t" data-act="idees4">${ic('hasard')}D’autres idées</button>`}`:`<h2>Après cette leçon</h2><p class="s">Rien d’autre dans le téléphone pour l’instant.</p>`}
ACT.idees4=()=>{const v=V(P.id),n=S.id4.n+1;S.id4={...S.id4,n,l:idees(v,n)};render()};
/* sous une récitation : autres vidéos de la même sourate, puis la sourate suivante, qui part seule */
const sousSou=v=>{const a='abc'.slice(0,AUTRES[v.q4]||0).split('').filter(Boolean).map(c=>V(qid(v.q4,v.n4)+c)).filter(x=>x&&x.id!==v.id),n=v.n4<114?V(qid(v.q4,v.n4+1)):null,L=x=>`<a class="row" href="#lecteur-${x.id}">${th(x)}<span class="mid"><b class="t2">${esc(x.fr)}</b></span>${ic('play')}</a>`;
 return(a.length?`<h2>Même sourate, même récitateur${Ex}</h2><div class="list">${a.map(L).join('')}</div>`:'')+(n?`<h2>Sourate suivante<span class="s">part toute seule</span></h2><div class="list">${L(n)}</div>`:'')+`<a class="btn t" href="#coran-${v.q4}">Les 114 sourates</a>`};
bas=function(v){if(v.q4)return sousSou(v);if(v.k==='r')return'';
 const fin=P.ended,f=filJr(),dans=f&&f.pas.some(p=>p.id===v.id)&&f.pas.some(p=>p.t==='m'),plan=duJour(),trop=fin&&(S.chain||0)>=3&&plan&&plan.v.id!==v.id,ml=fin&&!dans&&!S.motsNon[v.id]?motsLecon(v):[];let h='';
 if(trop)h+=`<div class="end"><p class="kick">Ton plan</p>${row(plan.v)}<a class="btn play" href="${lk(plan.v)}" data-plan="1">${ic('play')}Reprendre mon plan</a></div>`;
 else if(ml.length)h+=`<div class="end mots"><p class="t1">${ml.length} mot${ml.length>1?'s':''} de cette leçon · 1 min</p><p class="mpu">${ml.map(a=>`<span class="ar">${a}</span>`).join('')}</p><a class="btn" href="#cartes-${v.id}">${ic('cards')}Les voir</a><button class="btn t" data-act="motsTard" data-id="${v.id}">Plus tard</button></div>`;
 return h+apres4(v)};

/* ---------- le court, puis la leçon entière ; les arrêts prévus ---------- */
const min4=s=>Math.round(s/60);
const fin0=finish;
finish=function(){const v=V(P.id);if(!v)return fin0();
 /* sourate suivante : elle part seule */
 if(v.q4&&!P.ended){S.pos[v.id]=1;S.done[v.id]=1;if(!S.jr.some(e=>e.o===0&&e.t==='v'&&/^q/.test(e.id)))addJr('v',v.id);const id=qid(v.q4,v.n4+1);
  if(v.n4<114&&V(id)&&(!S.off||S.dl[id]===100)){S.pos[id]=0;if(S.mini){P={id,pos:0,playing:true,ended:false,q:null};S.mini=id;S.last=id;E4().cor={r:v.q4,n:v.n4+1};renderMini();save();return}go('#lecteur-'+id);return}}
 /* lien sûr : la leçon entière continue, et on le dit */
 const L=ENTIERE[v.id];if(L&&!P.q&&P.mode==null&&!S.mini&&!E4().pasSur&&(!S.off||S.dl[L.id]===100)){const e=V(L.id);S.done[v.id]=1;S.pos[v.id]=1;delete S.plan[v.id];addJr('v',v.id);const pos=L.fin/e.d;S.pos[e.id]=pos;S.last=e.id;
  P={id:e.id,mode:undefined,pos,playing:true,ended:false,q:null,qi:0,de4:v.id,stop4:Math.min(.98,pos+1200/e.d)};if(e.d-L.fin<=1500)P.stop4=null;avisFin();go('#lecteur-'+e.id);return}
 fin0()};
let avT=0;const avisFin=()=>{clearTimeout(avT);if(window.__freeze)return;avT=setTimeout(()=>{P.vu4=1;const a=$('.av4');if(a)a.remove()},4000)};
ACT.stop4=()=>{const c=P.de4;if(!c)return;clearTimeout(avT);P={id:c,mode:undefined,pos:1,playing:false,ended:true,q:null,qi:0};S.last=c;go('#lecteur-'+c)};
const halte=k=>{P.playing=false;P.halte4=k;render()};
const tick4=tickDom;tickDom=function(){tick4();if(!P.playing||P.ended||route().n!=='lecteur')return;if(P.stop4&&P.pos>=P.stop4){P.stop4=null;halte(1);return}
 const f=filJr(),p=f&&f.pas.find(x=>x.id===P.id);if(p&&p.cible){if(P.pos<p.cible)P.av4=1;else if(P.av4){P.av4=0;halte(1)}}};
ACT.cont4=()=>{P.halte4=0;P.playing=true;render()};
ACT.gard4=()=>{P.halte4=0;setPlan(P.id,1);location.hash='#aujourdhui';toast('Prévu pour demain.')};

/* ---------- l'écran du lecteur, remis en ordre ---------- */
const lec4=SCR.lecteur;
SCR.lecteur=(id,mode)=>{const v=V(id);if(v&&P.id!==id&&S.mob&&S.audMob)S.aud=true;if(v&&v.q4)E4().cor={r:v.q4,n:v.n4};
 const o=lec4(id,mode);if(!v||P.id!==id)return o;let h=o.html;const refus=mode==='refus';
 h=h.replace(/<div class="acts">[\s\S]*?<\/div>/,'').replace(/(<div class="inf">[\s\S]*?)(<p class="t1">[\s\S]*?<\/p>)/,(m,a,b)=>`${a}<div class="ti4">${b}<button class="ib" data-act="share" data-id="${id}" aria-label="Partager">${ic('share')}</button></div>`);
 if(v.q4)h=h.replace(`#savant-${v.s}`,`#coran-${v.q4}`).replace(/<p class="ar">[^<]*<\/p>/,m=>m+`<p style="margin:.25rem 0">${Ex}</p>`);
 if(v.ex4)h=h.replace('<div class="inf">',m=>m+Ex);
 if(!P.ended&&!refus){const i=[h.indexOf('<div class="fs3'),h.indexOf('<div class="inf">')].filter(x=>x>0).sort((a,b)=>a-b)[0];h=h.slice(0,i)+rang4(v)+h.slice(i)}
 if(S.aud&&!P.ended&&!refus&&!P.wait)h=h.replace('<div class="pl','<div class="aud pl').replace('class="th live"','class="th"').replace('<div class="ov">',m=>pilA()+m);
 if(P.halte4&&!P.playing)h=h.replace('<div class="ov">',m=>`<div class="msg c4h"><b class="t1">On s’arrête là&nbsp;?</b><button class="mb" data-act="cont4">Continuer la leçon</button><button class="ml" data-act="gard4">Garder la suite pour demain</button></div>`+m);
 if(P.de4&&!P.vu4&&!P.ended&&!P.halte4){const m=/<div class="subs|<div class="act4"/.exec(h);h=h.slice(0,m.index)+`<div class="av4" role="status"><div><span>Tu es dans la leçon entière · ${min4(v.d)} min</span><button data-act="stop4">M’arrêter ici</button></div></div>`+h.slice(m.index)}
 if(P.q&&C(v.x)){const c=C(v.x);h=h.replace(/<p class="kick" style="margin-bottom:.375rem">[^<]*<\/p>/,`<p class="kick c4co"><b>${P.qi+1} sur ${P.q.length}</b><span>${esc(c.fr)}</span>${c.ex4?Ex:''}</p>`)
  .replace(/<i><b id="pb"[^>]*><\/b><\/i>/,`<span class="c4sg">${P.q.map((x,i)=>`<i style="flex:${V(x).d} 1 0">${i<P.qi?'<b style="width:100%"></b>':i===P.qi?`<b id="pb" style="width:${P.pos*100}%"></b>`:''}</i>`).join('')}</span>`)}
 o.html=h;return o};
/* barre en morceaux : on touche un passage, il part */
const seek4=ACT.seek;ACT.seek=(d,el,ev)=>{if(P.q&&P.q.length>1&&ev&&ev.clientX){const l=$$('.c4sg i',el).map(e=>e.getBoundingClientRect()),i=l.findIndex(r=>ev.clientX<=r.right+1);if(i>=0&&i!==P.qi){go('#lecteur-'+P.q[i]+'-'+P.mode);return}if(i>=0){P.pos=Math.max(0,Math.min(.985,(ev.clientX-l[i].left)/l[i].width));S.pos[P.id]=P.pos;tickDom();if(!P.playing){P.playing=true;syncPlay()}return}}seek4(d,el,ev)};

/* ---------- petit lecteur ---------- */
const mini4=renderMini;renderMini=function(){mini4();const m=$('#mini');if(m.hidden||!V(S.mini))return;const v=V(S.mini),t=$('.th',m),n=$('a .clip1',m);m.classList.toggle('aud',!!S.aud);
 if(S.aud)t.innerHTML=ic('casque');else if(v.ni){t.classList.add('ni');if(!$('.nmc',t))t.insertAdjacentHTML('beforeend',nmc(v))}n.outerHTML=`<span class="mi4"><b class="clip1">${esc(v.fr)}</b><span class="clip1">${esc(SAV[v.s].fr)}</span></span>`};

/* ---------- compilations : le format du projet {id,titre,passages:[{videoId,debut,fin,titre,sousTitres?}]} ---------- */
D.compilation=c=>{const q=c.passages.map((p,i)=>{const id=c.id+'x'+(i+1);pose({id,x:c.id,y:p.videoId,t:p.debut,d:p.fin-p.debut,s:p.savant,m:c.matiere||'rappels',c:'T',st:p.sousTitres?2:1,sr:p.sousTitres,l:p.langue,fr:p.titre,en:p.en,ar:p.ar||p.titre});return id});
 CMP.push({id:c.id,m:c.matiere||'rappels',fr:c.titre,ar:c.ar||c.titre,kw:c.mots||[],q,ex4:c.exemple?1:0});if(c.en)D3.en[cle(c.titre)]=c.en;D3.ar[cle(c.titre)]=c.ar||c.titre;return c.id};
D.compilation({id:'sourates3',titre:'Trois courtes sourates, expliquées',en:'Three short surahs, explained',ar:'تفسير ثلاث سور قصيرة',matiere:'tafsir',exemple:1,mots:['sourate','الإخلاص','الفلق','الناس'],
 passages:[112,113,114].map(n=>{const v=D.lecon('s'+n);return{videoId:v.y,debut:0,fin:v.d,titre:v.fr,en:v.en,ar:v.ar,savant:'badr',langue:'fr'}})});
const rayC=()=>`<h2>Compilations<a href="#compilations">Tout voir${ic('right')}</a></h2><div class="hs hs4">${CMP.slice().sort((a,b)=>(a.m==='arabe')-(b.m==='arabe')).map(c=>`<a class="cp4" href="#lecteur-${c.q[0]}-c-${c.id}"><span class="th" style="background-image:url(${IMG[c.q[c.im||0]][0]})">${V(c.q[0]).ni?nmc(V(c.q[0])):''}<span class="bd du">${dur(cdur(c))}</span></span><b class="clip2">${esc(c.fr)}</b><span class="s">${c.q.length} extraits à la suite</span>${c.ex4?Ex:''}</a>`).join('')}</div>`;

/* ================= Coran ================= */
const lettre=ar=>ar.split(' ').pop().replace(/^ال/,'').slice(0,1);
const nomQ=x=>`<span class="ar">${x.ar}</span>${LG()==='ar'?'':`<span class="s" lang="ar-Latn" dir="ltr">${x.t}</span>`}`;
let corR=null;
const souListe=q=>{q=(q||'').trim();const n=/^\d+$/.test(q)?q:null,w=nf(q).replace(/^(سوره |sourate |surah )/,''),l=SOU.filter(x=>!q||(n?String(x.n).startsWith(n):nf(x.ar).replace(/^ال/,'').startsWith(w.replace(/^ال/,''))||nf(x.t).replace(/(.)\1/g,'$1').split(/[ -]/).some(p=>p.startsWith(w.replace(/(.)\1/g,'$1').replace(/^a[a-z]{1,2}[ -]/,'')))));
 const c=E4().cor;return l.length?`<div class="list c4so">${l.map(x=>`<a class="set" href="#lecteur-${qid(corR,x.n)}"><b class="c4n">${x.n}</b><span class="mid">${nomQ(x)}</span>${c&&c.r===corR&&c.n===x.n?'<span class="tag">En cours</span>':''}${S.off&&S.dl[qid(corR,x.n)]!==100?ic('nuageoff'):ic('play')}</a>`).join('')}</div>`:empty('wave','Aucune sourate à ce nom.','Essaie son numéro, de 1 à 114.')};
SCR.coran=a=>{const r=rec(a),c=E4().cor,cs=E4().corS;
 if(r){corR=a;return{html:head(esc(r[1]))+`<label class="field" style="margin-top:.875rem">${ic('search')}<input id="cq" type="search" placeholder="Numéro ou nom" autocomplete="off" aria-label="Chercher une sourate"></label><div id="crb">${souListe('')}</div>`,tab:'explorer',titre:'Coran'}}
 const x=c&&SOU[c.n-1];
 return{html:head('Choisis un récitateur',cs?{kick:`Sourate ${cs}`}:{})+(c&&!cs?`<a class="btn play" href="#lecteur-${qid(c.r,c.n)}" style="margin-top:1rem">${ic('play')}Reprendre · sourate ${c.n}</a><p class="s rp4">${esc(rec(c.r)[1])}</p>`:'')+`<div class="gr4">${REC.map(r=>`<a href="${cs?'#lecteur-'+qid(r[0],cs):'#coran-'+r[0]}"><span class="c4rd rq">${lettre(r[3])}</span><b>${esc(r[1])}</b><span class="s">Hafs</span></a>`).join('')}</div>`,tab:'explorer',titre:'Coran'}};
corBody=q=>souListe(q);
/* contrat : une sourate, avec le dernier récitateur écouté, sinon on le choisit d'abord */
D.ouvrirCoran=n=>{n=Math.max(1,Math.min(114,+n||1));const c=E4().cor;E4().corS=null;if(c)location.hash='#lecteur-'+qid(c.r,n);else{E4().corS=n;vers('#coran')}};

/* ================= Savant : badge, preuves, biographie ================= */
/* le titre vient du dossier (métiers sourcés), jamais de nous */
const TIT4={ibnbaz:'p7',sfawzan:'p4'};
const titre4=s=>{const p=PRV[s];if(!p||!TIT4[s]||E4().savV===s)return null;const e=p.vie.el.find(e=>e.id===TIT4[s]);if(!e)return null;/* mort d'après la fiche : le titre se dit au passé */
 const a=t=>FICHE[s]&&FICHE[s].death?'Ancien '+t.charAt(0).toLowerCase()+t.slice(1):t;return{t:a(e.t),k:a(court(s,e))}};
const eloges=s=>{const g=new Set((PRV[s]?PRV[s].c:[]).filter(c=>c.t==='e').map(c=>nf(c.by)));return g.size};
const verif=s=>!!(PRV[s]&&PRV[s].niv);
const mention=s=>{const t=titre4(s);return t?`<span class="s bl4">${ic('bouclierp')}${esc(t.k)}</span>`:verif(s)?`<span class="s bl4">${ic('bouclierc')}Vérifié</span>`:''};
savRow3=s=>`<a class="set" href="#savant-${s}"><span class="nmp rq">${SAV[s].ar}</span><span class="mid"><b class="t2">${esc(SAV[s].fr)}</b>${mention(s)}</span>${ic('right')}</a>`;
const sav4=SCR.savant;
SCR.savant=(s,ong)=>{const k=SAV[s];if(!k||/^q/.test(s)&&!Object.keys(SAV).includes(s))return SCR.savants();const p=PRV[s];neuf3();
 if(p&&(ong==='fiabilite'||ong==='vie'))return{html:head(ong==='vie'?'Biographie':'Preuves',{kick:esc(k.fr)})+`<div class="ong3 no4"></div>`+(ong==='vie'?vie(s):fiab(s)),tab:'explorer',titre:k.fr};
 const o=sav4(s,'lecons'),t=titre4(s),n=eloges(s);
 o.html=o.html.replace(/<\/h1>\s*<p class="s okl[\s\S]*?<\/p>/,()=>`</h1>${t?`<p class="c4tt">${esc(t.t)}</p>`:''}${p?`<div class="bg4"><a class="bad4" href="#savant-${s}-fiabilite">${ic(t?'bouclierp':verif(s)?'bouclierc':'bouclier')}<span><b>${t?'Titre officiel':verif(s)?'Vérifié par le projet Savants':'Voir les preuves'}</b>${verif(s)&&n?`<span class="s">Recommandé par ${n} savant${n>1?'s':''}</span>`:''}</span>${ic('right')}</a><a class="btn t" href="#savant-${s}-vie">Biographie</a></div>${E4().savV===s?`<p style="margin-top:.5rem">${Ex}</p>`:''}`:`<p class="s okl" style="margin-top:.25rem">${ic('clock')}Preuves en cours de vérification.</p>`}`)
 .replace(/<div class="seg ong3"[\s\S]*?<\/div>/,'');return o};

/* ================= Chercher ================= */
D.passe=v=>{const f=S.filt;return(!f.fa||facil(v)>0)&&(!f.se||!!v.b)&&(!f.c10||v.d<600)&&(!f.stl||stL(v))&&(!f.tel||S.dl[v.id]===100)};
const PAS4=()=>[['se','Séries complètes'],['c10','Moins de 10 min'],['stl',LG()==='en'?'Sous-titres anglais':LG()==='ar'?'Sous-titres arabes':'Sous-titres français'],['fa','Facile pour moi'],['tel','Dans le téléphone']];
/* la barre des 11 matières reste toujours là (règle d'E2) ; les cinq pastilles viennent dessous pendant une recherche */
const bar4=()=>matBar(S.mat)+(S.q.trim()||PAS4().some(x=>S.filt[x[0]])?`<div class="chips c4p">${PAS4().map(([k,t])=>`<button class="chip${S.filt[k]?' on':''}" data-act="p4" data-k="${k}" aria-pressed="${!!S.filt[k]}">${S.filt[k]?ic('check'):''}${t}</button>`).join('')}</div>`:'');
ACT.p4=d=>{if(S.filt[d.k])delete S.filt[d.k];else S.filt[d.k]=true;render()};
puces=function(){const f=S.filt,o=[];if(f.v)o.push(['v','On voit le savant']);if(f.du!=null)o.push(['du',DUR[f.du][0]]);if(f.s)o.push(['s',SAV[f.s].fr]);if(f.tr)o.push(['tr','Chaîne traduite']);
 return o.length?`<div class="chips wrap pfl">${o.map(x=>`<button class="chip on" data-act="fset" data-k="${x[0]}" data-v="" aria-label="Enlever : ${esc(x[1])}">${esc(x[1])}${ic('x')}</button>`).join('')}</div>`:''};
const serTag=v=>v.b?`<span class="tag c4se">Série · ${v.n} sur ${LIV[v.b].tot}</span>`:'';
const r30=row3;row3=function(v,T,sq){const h=r30(v,T,sq);return v.b?h.replace(/<\/span><\/a>/,m=>serTag(v)+m):h};
const row0=row;row=function(v,o){const h=row0(v,o);return S.filt.se&&v.b&&route().n==='explorer'?h.replace(/<\/span><\/a>/,m=>serTag(v)+m):h};
{const a0=ACT.affiner;ACT.affiner=()=>{a0();const b=$('#sheet [data-act=ftog][data-k=fa]');if(b)b.insertAdjacentHTML('afterend',[['se','layers','Séries complètes'],['tel','dl','Dans le téléphone']].map(([k,i,t])=>`<button class="set${S.filt[k]?' on':''}" data-act="ftog" data-k="${k}">${ic(i)}<span class="mid"><b class="t2">${t}</b></span><span class="sw"></span></button>`).join(''))}}
/* récentes */
let recO=0,recF='tout';
const note=(q,t)=>{q=String(q).trim();if(q.length<3)return;const e=E4();e.rec=[{q,cle:t?t:null,t:t?'ia':'r',f:{...S.filt},m:S.mat},...e.rec.filter(x=>nf(x.q)!==nf(q))].slice(0,20);save()};
const recHtml=()=>{if(!recO||S.q.trim())return'';const e=E4(),g=S.quest||[];if(!e.rec.length&&!g.length)return'';
 const l=recF==='garde'?g.map((x,i)=>`<div class="set"><button class="set mid" data-act="redemande" data-i="${i}" style="padding:0">${ic('quest')}<span class="mid"><b class="t2" lang="">${esc(x.q)}</b></span></button><button class="ib" data-act="oteQ" data-i="${i}" aria-label="Enlever cette question">${ic('x')}</button></div>`)
  :e.rec.map((x,i)=>[x,i]).filter(([x])=>recF==='tout'||x.t==='ia').slice(0,6).map(([x,i])=>`<div class="set"><button class="set mid" data-act="recV" data-i="${i}" style="padding:0">${ic(x.t==='ia'?'etincelle':'clock')}<span class="mid"><b class="t2" lang="">${esc(x.q)}</b></span></button><button class="ib" data-act="recX" data-i="${i}" aria-label="Enlever de la liste">${ic('x')}</button></div>`);
 return`<section class="rc4"><h2>Récentes</h2><div class="chips wrap pfl">${[['tout','Toutes'],['ia','Recherche IA'],['garde','Gardées']].map(x=>`<button class="chip${recF===x[0]?' on':''}" data-act="recF" data-v="${x[0]}">${x[1]}</button>`).join('')}</div>${l.length?`<div class="list">${l.join('')}</div>`:`<p class="s" style="margin-top:.75rem">Rien ici pour l’instant.</p>`}</section>`};
const recDom=()=>{const e=$('#rec4');if(e)e.innerHTML=recHtml()};
D.recentes=()=>{recO=1;recDom()};
ACT.recF=d=>{recF=d.v;recDom()};
ACT.recX=d=>{E4().rec.splice(+d.i,1);recDom()};
ACT.recV=d=>{const x=E4().rec[+d.i];if(!x)return;S.q=x.cle||x.q;S.filt={...x.f};S.mat=x.m||null;render();$('#view').scrollTop=0};
document.addEventListener('focusin',e=>{if(e.target.id==='q'&&!recO){recO=1;recDom()}});
document.addEventListener('change',e=>{if(e.target.id==='q')note(S.q)});
document.addEventListener('input',e=>{if(e.target.id==='q'){const b=$('#bar4');if(b&&!!$('.c4p',b)!==!!S.q.trim())b.innerHTML=bar4();recDom()}});
const ex4=SCR.explorer;
SCR.explorer=()=>{const o=ex4(),m=S.sansVoix?'':`<button class="ib mic4" data-act="voix" aria-label="Chercher à la voix">${ic('mic')}</button>`;
 o.html=o.html.replace('</label><button class="ib aff"',`${m}</label><button class="ib aff"`).replace(matBar(S.mat),()=>`<div id="bar4">${bar4()}</div><div id="rec4">${recHtml()}</div>`);return o};
const exb4=exBody;
exBody=function(){let h=exb4();const q=S.q.trim(),b=c=>`<button class="btn${c}" data-act="ia4">${ic('etincelle')}Demander à mon IA</button>`;
 if(!active())return h.replace('<h2>Rayons</h2>',m=>rayC()+m);if(!q||S.off)return h;
 if(/Rien trouvé pour ces mots\./.test(h))return h.replace(/<button class="btn"( data-act="(?:unmot|fclear)")/,(m,a)=>b('')+'<button class="btn t"'+a);
 const i=h.lastIndexOf('<div class="gq">');return i<0?h+b(' q ia4'):h.slice(0,i)+b(' q ia4')+h.slice(i)};
/* la voix : la fenêtre d'Android, jouée ici */
const DIT={fr:'jeûner quand on a des invités',en:'fasting when you have guests',ar:'الصيام مع الضيوف'};let vxT=0;
const voixS=()=>{const l=E4().vx||LG();clearTimeout(vxT);if(!window.__freeze)vxT=setTimeout(()=>{if($('#sheet .vx4'))ACT.voixOk()},2600);
 sheet(`<div class="vx4"><div class="chips wrap">${LANGS.map(x=>`<button class="chip${l===x[0]?' on':''}" data-act="voixL" data-v="${x[0]}">${x[1]}</button>`).join('')}</div><button class="mi4b" data-act="voixOk" aria-label="J’ai fini de parler">${ic('mic')}</button><b class="t1">Parle maintenant</b><span class="tag ex">Exemple : la fenêtre vocale d’Android</span></div>`,()=>clearTimeout(vxT))};
ACT.voix=voixS;ACT.voixL=d=>{E4().vx=d.v;voixS()};
ACT.voixOk=()=>{S.q=DIT[E4().vx||LG()];S.mat=null;S.filt={};note(S.q);closeSheet();vers('#explorer')};

/* ================= Demander à mon IA ================= */
const APPS=['ChatGPT','Claude','Gemini','Une autre'];
/* texte copié : il demande des mots, jamais une réponse */
D.texteIA=q=>`Give 5 to 8 search keywords for this question, in French, English and Arabic. Answer with one line only, starting with DURUS: and keywords separated by commas. Do not answer the question itself. Question: ${q}`;
/* lit la réponse : la ligne DURUS:, 8 mots courts au plus. Sinon rien. Le reste n'est jamais montré. */
D.lireIA=t=>{const m=/^[\s>*_`"«-]*DURUS\s*:[ \t*_`]*([^\n]+)/im.exec(String(t||''));if(!m)return null;const l=[...new Set(m[1].split(/[,،;؛]/).map(x=>x.replace(/[<>*_`"«»[\](){}.]/g,'').trim()).filter(x=>x.length>1&&x.length<=32&&x.split(' ').length<=4))].slice(0,8);return l.length?l:null};
/* les mots reconnus par la recherche d'abord ; puis un seul mot de plus */
const motsIA=l=>{const g=[],lib=[];for(const w of l)for(const t of comprendre(w))if(t.c){if(!g.includes(t.k))g.push(t.k)}else if(t.lib&&!lib.includes(t.k)&&(LG()==='ar')===/[\u0600-\u06ff]/.test(t.k))lib.push(t.k);return[...g.map(k=>tx(k)),...lib].slice(0,2).join(' ')||l[0]};
const REP={ok:'DURUS: jeûne, invités, hôte, fasting, guests, الصيام, الضيف',non:'Voici une réponse longue, sans la ligne demandée.'};
const appIA=()=>E4().app||'ChatGPT',nomA=()=>appIA()==='Une autre'?'mon IA':appIA();
const GST=()=>`<div class="gs4">${[['coller','Colle'],['envoyer','Envoie'],['copy','Copie la réponse']].map((x,i)=>`<figure><span>${ic(x[0])}</span><figcaption>${x[1]}</figcaption></figure>`).join('<i></i>')}</div>`;
const hIA=(n,t)=>`<div class="top"><button class="ib" data-act="back" aria-label="Retour">${ic('back')}</button><span class="sp"></span></div><p class="nu4"><b>${n}</b><span class="s">sur 3</span></p><h1>${t}</h1>`;
SCR.ia=a=>{const q=E4().iaQ||S.q.trim()||DIT[LG()];E4().iaQ=q;let h;
 if(a==='2')h=hIA(2,`Dans ${nomA()}`)+GST()+`<p style="text-align:center;margin-top:1rem"><span class="tag ex">Exemple : ton IA s’ouvre ici</span></p><div class="ba4"><a class="btn" href="#ia-3">${ic('check')}J’ai copié la réponse</a></div>`;
 else if(a==='3')h=E4().iaE?hIA(3,'Colle la réponse ici.')+`<div class="cz4 er">${ic('bang')}<b class="t2">Je n’ai pas trouvé de mots dans cette réponse.</b></div><div class="ba4"><button class="btn" data-act="iaR">${ic('retry')}Réessayer</button><a class="btn t" href="#explorer">Chercher moi-même</a></div>`
  :hIA(3,'Colle la réponse ici.')+`<div class="cz4">${ic('coller')}<p class="s">Durus y prend seulement des mots à chercher. Les réponses viennent des savants.</p></div><div class="ba4"><button class="btn" data-act="iaC">${ic('coller')}Coller</button></div>`;
 else h=hIA(1,'Durus prépare ta question.')+`<p class="qi4" lang="">« ${esc(q)} »</p>${E4().app&&!E4().appO?`<div class="ap4"><span class="s">Mon IA :</span><button class="chip" data-act="iaO">${E4().app}${ic('down')}</button></div>`:`<h2>Quelle IA as-tu ?</h2><div class="chips wrap pfl">${APPS.map(x=>`<button class="chip${appIA()===x?' on':''}" data-act="iaA" data-v="${x}">${x}</button>`).join('')}</div>`}<h2>Ensuite, trois gestes</h2>${GST()}<div class="ba4"><button class="btn" data-act="iaGo">${ic('copy')}${appIA()==='Une autre'?'Copier la question':`Copier et ouvrir ${appIA()}`}</button></div>`;
 return{html:h,tab:'explorer',titre:'Demander à mon IA',cls:'ia4s'}};
ACT.ia4=()=>{E4().iaQ=S.q.trim();E4().iaE=0;E4().appO=0;note(S.q);location.hash='#ia'};
ACT.iaA=d=>{E4().app=d.v;E4().appO=1;render()};ACT.iaO=()=>{E4().appO=1;render()};
ACT.iaGo=()=>{const e=E4();e.app=appIA();e.appO=0;e.iaE=0;try{navigator.clipboard&&navigator.clipboard.writeText(D.texteIA(e.iaQ)).catch(()=>{})}catch(x){}location.hash='#ia-2'};
ACT.iaC=()=>{const e=E4(),l=D.lireIA(e.iaBad?REP.non:REP.ok);if(!l){e.iaE=1;render();return}S.filt={};S.mat=null;S.q=motsIA(l);const q=S.q;note(e.iaQ,q);recO=0;vers('#explorer')};
ACT.iaR=()=>{const e=E4();e.iaE=0;e.iaBad=0;location.hash='#ia'};

/* ================= Emporter ================= */
/* Go = heures × 22 Mo (léger) ou × 58 Mo (normal) ; nuits = leçons ÷ 80, au-dessus. FAITS-4 §3. Heures : exemples, sauf le Coran (mesuré). */
const TX={leger:22,normal:58},moP=(p,q)=>p.go?p.go*1000:p.h*TX[q],nuits=p=>Math.max(1,Math.ceil(p.l/80));
D.mo=(h,q)=>h*TX[q];D.nuits=l=>Math.max(1,Math.ceil(l/80));
const poids=mo=>{const g=Math.round(mo/100)/10;return mo<950?Math.max(1,Math.round(mo))+'\u00a0Mo':g.toFixed(1).replace('.',LG()==='fr'?',':'.')+'\u00a0Go'};
/* le Chemin : ses vraies leçons et leurs vraies durées */
const hDe=l=>l.reduce((a,v)=>a+v.d,0)/3600,tousF=()=>[...new Set(D.etapes.flatMap(e=>D.lecons(e.n)))],suiv20=()=>cheminL().filter(v=>!D.vue(v)&&D.lecons(1).concat(tousF()).includes(v)).slice(0,20);
const PAQ={suite:{t:'La suite de mon chemin',i:'route',get l(){return suiv20().length},get h(){return hDe(suiv20())}},fond:{t:'Les fondements',i:'layers',get l(){return tousF().length},get h(){return hDe(tousF())}},an:{t:'Un an tranquille',i:'cal',l:547,h:91}};
const paqEt=n=>{const l=D.lecons(n);return{t:`Étape ${n}`,i:'route',l:l.length,h:hDe(l),vrai:1}};
D.poidsEtape=n=>poids(moP(paqEt(n),'leger'));
const MATP=['aqida','priere','fiqh','hadith','tafsir','comportement','arabe','sira','famille'];
const LST={mat:['Une matière',()=>MATP.map((m,i)=>['m-'+m,{t:MAT[m].fr,i:MAT[m].ic,l:60+i*22,h:12+i*5}])],
 suj:['Un sujet',()=>[['s-mariage',{t:'Mariage',i:'maison',l:48,h:9}],['s-parents',{t:'Parents et enfants',i:'heart',l:36,h:6}],['s-voyage',{t:'Voyage',i:'route',l:22,h:3}],['s-heritage',{t:'Héritage',i:'scale',l:40,h:11}]]],
 eve:['Un événement',()=>[['e-ramadan',{t:'Ramadan',i:'croissant',l:60,h:10}],['e-dix',{t:'Dix jours de Dhoul-Hijja',i:'sun',l:24,h:4}],['e-arafat',{t:'Jour de ’Arafat',i:'sun',l:12,h:2}],['e-achoura',{t:'Achoura',i:'sun',l:8,h:1}],['e-blancs',{t:'Jours blancs',i:'croissant',l:10,h:1.5}]]],
 cor:['Coran et livres',()=>[['c-soudays',{t:'As-Soudays',i:'wave',l:114,go:1.2,q:1}],['c-mouayqili',{t:'Al-Mou’ayqilî',i:'wave',l:114,go:1.4,q:1}],['c-housari',{t:'Al-Housarî',i:'wave',l:114,go:2.8,q:1}],['l-zayd',{t:'Un livre pour Zayd',i:'book',l:2,go:.002,liv:1}]]]};
const paq=id=>PAQ[id]||(/^e\d+$/.test(id)?paqEt(+id.slice(1)):null)||Object.values(LST).flatMap(x=>x[1]()).concat().reduce((a,x)=>a||(x[0]===id?x[1]:null),null);
const heures=h=>h<1?Math.round(h*60)+' min':Math.round(h)+' heures';
const sousP=(id,p)=>{const e=E4().paq[id];if(e)return e.pr>=p.l?'Tout est dans le téléphone':`${e.pr} ${p.q?'sourates':'leçons'} prêtes sur ${p.l}`;return p.liv?'Moins de 1 Mo par chapitre':p.go?`Entier · ${poids(p.go*1000)}`:`${p.l} leçons · ${poids(moP(p,'leger'))}`};
const ligneP=(id,p)=>{const e=E4().paq[id];return`<div class="set pq4"><button class="set mid" data-act="paq" data-id="${id}" style="padding:0">${ic(p.i)}<span class="mid"><b class="t2">${esc(p.t)}</b><br><span class="s">${sousP(id,p)}${p.liv||p.vrai||id==='suite'||id==='fond'?'':' '+Ex}</span>${e?`<i class="ju4"><b style="width:${Math.max(2,e.pr/p.l*100)}%"></b></i>`:''}</span>${e?'':ic('right')}</button>${e&&e.pr<p.l?`<button class="chip" data-act="paqP" data-id="${id}">${ic(e.pa?'play':'pause4')}${e.pa?'Reprendre':'Pause'}</button>`:''}</div>`};
SCR.emporter=()=>{const e=E4(),s=PAQ.suite,on=e.paq.suite,plus=Object.keys(e.paq).filter(i=>!PAQ[i]&&paq(i)),L=(k)=>`<button class="set" data-act="paqL" data-k="${k}">${ic({mat:'grid',suj:'heart',eve:'croissant',cor:'wave'}[k])}<span class="mid"><b class="t2">${LST[k][0]}</b></span>${ic('right')}</button>`;
 return{html:head('Emporter')+`<p class="s">${poids(e.libre*1000).replace(/[.,]0\u00a0/,'\u00a0')} libres dans ce téléphone</p><section class="card em4"><span class="lg4">${ic('route')}<b class="t1">La suite de mon chemin</b></span>${on?ligneP('suite',s):`<p class="s">Les ${s.l} prochaines leçons et leurs cartes · ${poids(moP(s,'leger'))}</p><button class="btn" data-act="paq" data-id="suite">${ic('dl')}Emporter</button>`}</section>
 <div class="list">${plus.map(i=>ligneP(i,paq(i))).join('')}${ligneP('fond',PAQ.fond)}${L('mat')}${L('suj')}${L('eve')}${ligneP('an',PAQ.an)}${L('cor')}</div><p style="margin-top:1rem"><span class="tag ex">Exemple : heures pas encore comptées</span></p>`,tab:'chemin',titre:'Emporter'}};
ACT.paqL=d=>{const x=LST[d.k];sheet(`<h2>${x[0]}</h2><div class="list">${x[1]().map(([i,p])=>ligneP(i,p)).join('')}</div>`)};
let suite4=null,paqQ='leger',paqP='entier';
const PART4={sourate:['Une sourate',1/114],partie:['Une partie',1/30],entier:['Entier',1]};
const feuP=id=>{const p=paq(id);if(!p)return;const e=E4(),deja=e.paq[id],lib=e.libre*1000;let corps,ok=true;
 if(p.liv)corps=`<p class="s">2 chapitres écrits · moins de 1 Mo par chapitre</p>`;
 else if(p.go){const mo=p.go*1000*PART4[paqP][1];ok=mo<=lib;corps=`<div class="seg">${Object.keys(PART4).map(k=>`<button class="${paqP===k?'on':''}" data-act="paqPt" data-id="${id}" data-v="${k}">${PART4[k][0]}</button>`).join('')}</div><p class="t2 ph4">${ok?poids(mo):`Il manque ${poids(mo-lib)}`}</p>${paqP==='entier'?`<p class="s">En Wi-Fi et en charge.</p>`:''}`}
 else{const miss=q=>moP(p,q)-lib;if(miss(paqQ)>0)paqQ='leger';ok=miss(paqQ)<=0;const n=nuits(p);
  corps=`<p class="s">${p.l} leçons · ${heures(p.h)}</p><div class="ti2">${[['leger','Son léger'],['normal','Son normal']].map(([q,t])=>`<button class="${paqQ===q&&ok?'on':''}" aria-pressed="${paqQ===q&&ok}" data-act="paqQ" data-id="${id}" data-v="${q}"${miss(q)>0||miss('normal')>0?' disabled':''}><b class="t2">${t}</b><span>${miss(q)>0?`Il manque ${poids(miss(q))}`:poids(moP(p,q))}</span></button>`).join('')}</div><p class="ph4">Environ ${n} nuit${n>1?'s':''}, en Wi-Fi et en charge. Les prochaines leçons d’abord : utile dès ce soir.</p>`}
 sheet(`<div class="fp4"><h2>${esc(p.t)}${p.liv||p.vrai?'':Ex}</h2>${corps}${deja?`<p class="t2 dj4">${sousP(id,p)}</p><button class="btn q" data-act="paqX" data-id="${id}">Enlever du téléphone</button>`:ok?`<button class="btn" data-act="paqOk" data-id="${id}">${ic('dl')}Emporter</button>`:`<button class="btn q" data-act="closeSheet">Fermer</button>`}</div>`)};
ACT.paq=d=>{paqP='entier';feuP(d.id)};ACT.paqQ=d=>{paqQ=d.v;feuP(d.id)};ACT.paqPt=d=>{paqP=d.v;feuP(d.id)};
ACT.paqOk=d=>{E4().paq[d.id]={q:paqQ,pr:0};closeSheet();if(route().n==='emporter')render();toast('C’est lancé. Durus attend le Wi-Fi et la charge.')};
ACT.paqP=d=>{const e=E4().paq[d.id];e.pa=!e.pa;if(ouvert())closeSheet();render()};ACT.paqX=d=>{delete E4().paq[d.id];closeSheet();render()};
D.ouvrirEmporter=n=>{const f=()=>{if(n)feuP(typeof n==='number'||/^\d+$/.test(n)?'e'+n:n)};if(route().n==='emporter'){render();f()}else{suite4=f;location.hash='#emporter'}};

/* ================= réglages, essais, nouveautés ================= */
D.audioSeul=oui=>{S.aud=!!oui;audDom()}; /* partie A : « je préfère écouter » */
D.donneesHtml=()=>`<div class="mo4"><h2>Avec les données mobiles</h2>${seg3('audMob',S.audMob?'1':'0',[['1','Audio seul'],['0','Comme d’habitude']])}</div>`;
ACT.audMob=d=>{S.audMob=d.v==='1';render()};
const ess=(f,h)=>()=>{const c={sv:S.sansVoix};essaiBase();neuf3();S.aud=false;if(f)f();vers(h)};
const ESS=[
 ['essAud','casque','Audio seul',ess(()=>{S.aud=true},'#lecteur-v7'),'Vidéos'],['essAudV','casque','Audio seul, vieille vidéo',ess(()=>{S.aud=true;E4().vieux=1},'#lecteur-v7'),'Vidéos'],['essMob','casque','En données mobiles',ess(()=>{S.mob=1;S.audMob=true},'#lecteur-v9'),'Vidéos'],
 ['essCL','court','Court → leçon entière',ess(()=>{S.pos.jeune1x2=.93},'#lecteur-jeune1x2'),'Vidéos'],['essCN','court','Court, lien pas sûr',ess(()=>{P={id:'v20',mode:undefined,pos:1,playing:false,ended:true,q:null}},'#lecteur-v20'),'Vidéos'],['essCo','layers','Compilation',ess(null,'#lecteur-priere1x1-c-priere1'),'Vidéos'],['essHal','clock','On s’arrête là ?',ess(()=>{P={id:'ent1',mode:undefined,pos:.55,playing:false,ended:false,q:null,halte4:1}},'#lecteur-ent1'),'Vidéos'],
 ['essQ0','wave','Coran : jamais écouté',ess(()=>{E4().cor=null},'#coran'),'Coran et savants'],['essQ1','wave','Coran : à reprendre',ess(()=>{E4().cor={r:'soudays',n:103}},'#coran'),'Coran et savants'],
 ['essS1','bouclier','Savant : titre officiel',ess(null,'#savant-sfawzan'),'Coran et savants'],['essS2','bouclier','Savant : vérifié',ess(()=>{E4().savV='ibnbaz'},'#savant-ibnbaz'),'Coran et savants'],['essS3','bouclier','Savant : sans données',ess(null,'#savant-uthaymin'),'Coran et savants'],
 ['essP1','dl','En cours, nuit 2',ess(()=>{E4().paq.an={q:'leger',pr:164}},'#emporter'),'Emporter'],['essP2','dl','Place manquante',()=>{ess(()=>{E4().libre=4.1})();D.ouvrirEmporter('an')},'Emporter'],
 ['essI1','etincelle','Mon IA : étape 3',ess(()=>{E4().iaQ=DIT.fr},'#ia-3'),'Recherche et liens'],['essI2','etincelle','Mon IA : réponse illisible',ess(()=>{E4().iaQ=DIT.fr;E4().iaBad=1;E4().iaE=1},'#ia-3'),'Recherche et liens'],['essV','mic','Pas de service vocal',ess(()=>{S.sansVoix=1},'#explorer'),'Recherche et liens']];
for(const x of ESS){ACT[x[0]]=x[3];D.essais.push({g:x[4],id:x[0],i:x[1],titre:x[2],jouer:x[3]})}
{const av=render;render=function(a){if(route().n!=='explorer')recO=0;if(route().n!=='coran'&&route().n!=='bienvenue'&&!(route().n==='lecteur'&&!E4().cor))E4().corS=null;av(a);if(suite4&&route().n==='emporter'){const f=suite4;suite4=null;f()}}}
const sd4=seed;seed=function(){sd4();S.c4={rec:[{q:'ce qui annule le jeûne',cle:null,t:'r',f:{},m:null},{q:'jeûner quand on a des invités',cle:'jeûne invités',t:'ia',f:{},m:null}],paq:{},libre:41,cor:{r:'soudays',n:103}};save()};
const G=ess,N=(id,titre,groupe,note,ouvrir)=>D.nouveautes.push({id,titre,groupe,note,ouvrir});
N('audio','Audio seul','vrai','Environ 5 à 8 fois moins de données.',ACT.essAud);
N('mini','Petit lecteur sombre','vrai','',ess(()=>{P={id:'v7',pos:.2,playing:true,ended:false};S.mini='v7'},'#explorer'));
N('demain','+ Demain et D’autres idées','vrai','',ess(null,'#lecteur-v7'));
N('coran','Coran : récitateur, puis sourate','vrai','Par YouTube.',ACT.essQ0);
N('series','Séries complètes','vrai','',ess(()=>{S.filt={se:true}},'#explorer'));
N('voix','Recherche à la voix','vrai','Arabe : justesse à essayer.',ess(()=>{setTimeout(voixS,60)},'#explorer'));
N('ia','Demander à mon IA','vrai','Copier, puis coller.',ess(()=>{S.q=DIT.fr;E4().iaQ=DIT.fr},'#ia'));
N('histo','Recherches récentes','vrai','',ess(()=>{recO=1;setTimeout(D.recentes,60)},'#explorer'));
N('entiere','Du court à la leçon entière','travail','Il faut une table relue.',ACT.essCL);
N('apres','Une idée du Chemin après chaque leçon','travail','Il faut relire les vidéos des étapes.',ess(()=>{P={id:'v6',mode:undefined,pos:1,playing:false,ended:true,q:null}},'#lecteur-v6'));
N('compil','Compilations','travail','Il faut fixer le format.',ACT.essCo);
N('savant','Savant : badge et preuves','travail','Viennent du projet Savants.',ACT.essS1);
N('emporter','Emporter','travail','Attend ta décision sur YouTube.',ess(null,'#emporter'));
N('coranaudio','Coran sans Internet','travail','Il faut écrire à mp3quran.',()=>D.ouvrirEmporter('c-soudays'));
N('paquets','Contenu et taille des paquets','maquette','Les heures sont des exemples.',ACT.essP1);
})();
