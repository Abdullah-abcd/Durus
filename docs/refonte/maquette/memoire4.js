/* ===== Maquette 4, développeur B : mémoriser =====
   Cartes (grille, mot nouveau, science, ordre, choix), « Sans regarder », chemin arabe, lecteur de livre.
   Tout est dans une fonction : seuls window.D4, SCR et ACT sont partagés. L'état est dans S.m4. */
window.D4=window.D4||{};D4.nouveautes=D4.nouveautes||[];
(()=>{
Object.assign(ICONS,{
 oeilbarre:'<path d="M3 3l18 18M10 5.700A9.500 9.500 0 0 1 12 5.500c5 0 8.500 4 9.500 6.500a13 13 0 0 1-2.700 3.800M6.300 7.300A13 13 0 0 0 2.500 12c1 2.500 4.500 6.500 9.500 6.500 1.700 0 3.200-.4 4.500-1.100M9.900 9.900a3 3 0 0 0 4.200 4.200"/>',
 coche4:'<path d="M5 12.500l4.500 4.500L19 7.500"/>',lettres:'<path d="M3 18l4-11 4 11M4.500 14.500h5M14 18l3-8 3 8M15 15.500h4"/>'});

/* ---------- état ---------- */
const M=()=>S.m4||(S.m4={im:1,st:'c',ou:'p',co:'vert',sc:{},lv:{},pr:{},pg:0,ta:1,son:0,lent:0,niv:null,lu:0,non:{},srVu:0,conn:{},es:null,cas:null});
const L=()=>J().lg,jr=()=>jourNum();

/* ---------- étapes du Chemin (chemin4.js) ---------- */
const butDe=n=>T4(D4.etape(n).but);
/* une carte n'entre que si son étape est en cours, faite ou connue (§4.4) */
const etOuverte=n=>n===1||['cours','faite','connue'].includes(D4.etat(n));

/* ---------- cartes de science : PROGRAMME-FAITS §5, réponses mot pour mot. Aucune en anglais : aucun texte sûr. ---------- */
const LI='https://d1.islamhouse.com/data/fr/ih_books/single/fr_dourouss_Mouhimmah.pdf#page=',LIv='Leçons importantes',HE='https://hadeethenc.com/fr/browse/hadith/';
const li=(p,q)=>({t:`${LIv}, p. ${q||p}`,aut:'Ibn Bâz',de:'Leçons importantes pour toute la communauté · traduction islamhouse, 2008',url:LI+p});
const SC=[
{id:1,lg:'fr',et:2,th:'aqida',sv:'ibnbaz',q:'Que veut dire « Nulle divinité ne mérite d’être adorée sauf Allah » ?',r:'« Nulle divinité ne mérite d’être adorée » renie tout ce qui est adoré en dehors d’Allah. « Sauf Allah » affirme que l’adoration est réservée à Allah, sans aucun associé.',s:li(7)},
{id:2,lg:'fr',et:3,th:'aqida',sv:'ibnbaz',q:'Quels sont les six piliers de la foi ?',l:['Croire en Allah,','En Ses Anges,','En Ses Livres,','En Ses Messagers,','Au Jour Dernier,','Et croire au Destin, qu’il soit favorable ou défavorable, qui vient d’Allah le Très Haut.'],s:li(10)},
{id:3,lg:'fr',et:3,th:'aqida',sv:'ibnbaz',q:'Qu’est-ce que l’excellence (ihsân) ?',r:'L’excellence est d’adorer Allah comme si tu Le voyais, bien que tu ne puisses pas Le voir, Lui te voit.',s:li(19)},
{id:4,lg:'fr',et:4,th:'aqida',sv:'ibnbaz',q:'Quelles sont les trois catégories de l’unicité ?',l:['L’Unicité de la Seigneurie.','L’Unicité de la divinité.','L’Unicité des Noms et Attributs.'],s:li(11)},
{id:5,lg:'fr',et:4,th:'aqida',sv:'ibnbaz',q:'Qu’a répondu le Prophète ﷺ sur le polythéisme mineur ?',r:'« C’est l’ostentation. »',s:{...li(15,'15-16'),pas:'« Ce que je crains le plus pour vous c’est le polythéisme mineur. » Il fut questionné à son sujet et il répondit : « C’est l’ostentation. »',deg:'Rapporté par l’Imam Ahmed, El Tabarânî, El Bayhaqî, […] avec une bonne chaîne de transmission.'}},
{id:6,lg:'fr',et:5,th:'priere',sv:'ibnbaz',selon:'Selon Ibn Bâz',q:'Combien la prière a-t-elle de conditions ?',r:'Elles sont au nombre de neuf :',l:['L’Islam (être musulman).','La raison (être conscient).','L’âge de discernement (entre le bien et le mal) [c.-à-d. l’âge de raison].','La purification (ablutions majeures et mineures).','La suppression des impuretés.','Se couvrir les parties intimes.','L’entrée de l’heure de la Prière.','L’orientation vers la Qibla.','L’intention.'],s:li(20)},
{id:7,lg:'fr',et:7,th:'priere',sv:'ibnbaz',selon:'Selon Ibn Bâz',q:'Quelles sont les six obligations des ablutions ?',l:['Se laver le visage, y compris se rincer la bouche et le nez.','Se laver les bras jusqu’aux coudes.','Passer les mains mouillées sur toute la tête, y compris les oreilles.','Se laver les pieds jusqu’aux chevilles.','Observer l’ordre de ces obligations.','Les exécuter sans interruption.'],s:li(33)},
{id:8,lg:'ar',et:10,th:'aqida',q:'ما الأصول الثلاثة التي يجب على الإنسان معرفتها؟',r:'معرفة العبد ربه، ودينه، ونبيه محمدا صلى الله عليه وسلم.',s:{t:'متون طالب العلم، ص 48',aut:'جمع عبد المحسن القاسم',de:'الأصول الثلاثة وأدلتها · المكتبة الشاملة',url:'https://shamela.ws/book/570/41'}},
{id:9,lg:'fr',et:11,th:'hadith',q:'Que vaut un acte ?',r:'« Les actes ne valent que par les intentions, et chacun n’aura que ce qu’il a eu l’intention de faire. »',s:{t:'40 Nawawi, hadith 1',aut:'HadeethEnc',de:'hadeethenc.com',deg:'Authentique',url:HE+'66511'}},
{id:10,lg:'fr',et:11,th:'hadith',q:'Que devient ce qu’on ajoute à la religion ?',r:'« Quiconque introduit dans notre affaire (cette religion) ce qui n’en fait pas partie, cela est rejeté. »',s:{t:'40 Nawawi, hadith 5',aut:'HadeethEnc',de:'hadeethenc.com',deg:'Authentique. Rapporté par Al Bukhârî et Muslim',url:HE+'66514'}},
{id:11,lg:'fr',et:1,th:'tafsir',q:'Que dit le dernier verset d’al-Ikhlâs (112:4) ?',r:'Et nul dans Sa création n’est à même de L’égaler.',s:{t:'Coran 112:4, QuranEnc',aut:'Rachid Maach',de:'QuranEnc, traduction de Rachid Maach, version 1.0.6',url:'https://quranenc.com/fr/browse/french_rashid/112'}},
{id:12,lg:'ar',et:7,th:'priere',selon:'بحسب الزامل',q:'من استيقن الطهارة ثم شك، فما الأصل؟',r:'فمن استيقن الطهارة فالأصل بقاء الطهارة وصحة الطهارة، حتى تزول بيقين الحدث',s:{t:'شرح القواعد السعدية، ص 117',aut:'الزامل',de:'القاعدة الحادية عشرة · المكتبة الشاملة',url:'https://shamela.ws/book/16820/115'}}];
const scDe=id=>SC.find(c=>c.id===+id),scVus=()=>L()==='en'?[]:SC.filter(c=>c.lg===L()&&!(M().sc[c.id]||{}).non);
const scEtat=id=>(M().sc[id]||{}).st;/* undefined : jamais prise · neuf · keep · known */
D4.science=SC;

/* ---------- cartes du livre ---------- */
const PAGES=LIV4.chapitres[0].pages,LVC=PAGES.flatMap(p=>p.phrases.filter(f=>f.nouveau).map(f=>({id:f.id,p:p.n,n:f.n,f,im:p.images[f.image].replace('.webp','')})));
const lvDe=id=>LVC.find(c=>c.id===id),lvImg=c=>LIM4[c.im].d;

/* ---------- l'ordre (§4.3) : jamais de hasard ---------- */
/* une carte : {id,j:jour de découverte,src,pl:[place dans la source],r:jour de retour,neuf} */
const cmp=(a,b)=>{for(let i=0;i<Math.max(a.length,b.length);i++){const x=a[i]??-1,y=b[i]??-1;if(x!==y)return x<y?-1:1}return 0};
const cleN=c=>[c.j,c.src,...c.pl];
D4.trier=(l,jour)=>{const d=l.filter(c=>!c.neuf&&(jour==null||c.r<=jour)).sort((a,b)=>cmp([a.r,...cleN(a)],[b.r,...cleN(b)])),n=l.filter(c=>c.neuf).sort((a,b)=>cmp(cleN(a),cleN(b)));return[...d,...n]};
/* le retour : une sue s'éloigne, une ratée revient dès demain */
const PASJ=[1,3,7,16,35,80];
D4.noter=(c,ok,jour)=>{c.neuf=false;c.n=ok?Math.min((c.n||0)+1,PASJ.length):0;c.r=jour+(ok?PASJ[c.n-1]:1);return c};
/* une ratée repasse dans la séance après 3 autres cartes au moins, s'il en reste */
D4.replace=(q,i,c)=>{q.splice(Math.min(i+4,q.length),0,c);return q};
const LVI=id=>{const i=LV.indexOf(id);return 'v'+String(i<0?99:i).padStart(2,'0')};
function fiche(it){if(it.k==='sc'){const c=scDe(it.id),e=M().sc[it.id]||{};return{it,j:e.j||0,src:'e'+String(c.et).padStart(2,'0'),pl:[c.id],r:e.r||0,neuf:e.st==='neuf'}}
 if(it.k==='lv'){const c=lvDe(it.id),e=M().lv[it.id]||{};return{it,j:e.j||0,src:'zayd',pl:[1,c.p,c.n],r:e.r||0,neuf:e.st==='neuf'}}
 const x=S.words[it.a]||{};return{it,j:x.j||0,src:LVI(x.v),pl:[TOUS.indexOf(it.a)],r:x.r||0,neuf:false}}
const sc=id=>({k:'sc',id:+id,a:'sc:'+id}),lv=id=>({k:'lv',id,a:'lv:'+id});
const rend=l=>l.map(c=>c.it.k?c.it:c.it.a);
/* à revoir ce soir : mots, science et livre ensemble */
function due4(){const l=dueW().map(x=>({a:x[0]}));for(const c of scVus()){const e=M().sc[c.id];if(e&&e.st==='keep'&&!e.rev&&etOuverte(c.et))l.push(sc(c.id))}for(const id in M().lv){const e=M().lv[id];if(e.st==='keep'&&!e.rev)l.push(lv(id))}
 return rend(D4.trier(l.map(fiche)))}
/* nouvelles : ce qu'il a choisi ou lu d'abord, puis les mots courants, dans l'ordre des leçons */
nouveaux=function(){return TOUS.filter(a=>!NONV.has(a)&&!S.words[a]&&!J().non[a])};
/* s'il a choisi « La science », aucun mot d'arabe n'entre tout seul */
function nouv4(){const l=[];for(const c of scVus())if(scEtat(c.id)==='neuf'&&etOuverte(c.et))l.push(sc(c.id));for(const id in M().lv)if(M().lv[id].st==='neuf')l.push(lv(id));return[...rend(D4.trier(l.map(fiche))),...(D4.veutArabe()?nouveaux():[])]}
cibleMots=function(petit=estPetit()){const f=cartesFaites(),d=due4().length,avant=d+f-Math.min(f,nvFaits()),nv=avant>=10&&S.nvMax<=15?0:Math.min(nouv4().length,resteNv()),n=f+d+nv;return Math.min(n,petit||premier()&&!J().nbC||J().T===5&&S.nvMax<=5?5:n)};
pile=function(){const p=filPas('m'),k=Math.max(0,(p?p.n:cibleMots())-cartesFaites()),d=due4().slice(0,k);return[...d,...nouv4().slice(0,Math.max(0,Math.min(k-d.length,resteNv())))]};
encorePile=function(t){const d=due4().slice(0,t),n=nouv4().slice(0,Math.max(0,Math.min(t-d.length,Math.max(NVDUR,S.nvMax)-nvFaits()))),l=[...d,...n];
 const lire=Object.entries(S.words).filter(x=>!l.includes(x[0])).sort((a,b)=>(b[1].rev?1:0)-(a[1].rev?1:0)||(a[1].rl||0)-(b[1].rl||0)).slice(0,t-l.length).map(x=>({a:x[0],lib:1}));return[...l,...lire]};
const melee=()=>!!CS&&CS.q.some(x=>x.k);
const nCartes=n=>`${n} carte${n>1?'s':''}`;
/* le fil dit « cartes » dès qu'il n'y a pas que des mots */
D4.nomCartes=(n,r)=>pile().some(x=>x.k)?r?`${nCartes(n)} encore à voir`:`${nCartes(n)} à voir`:null;
{const m0=ACT.matin;ACT.matin=()=>{for(const o of[M().sc,M().lv])for(const i in o)delete o[i].rev;m0()}}

/* ---------- noter, annuler ---------- */
const cop=x=>x==null?x:JSON.parse(JSON.stringify(x));
const photo=()=>({w:cop(S.words),nv:cop(S.nv),sc:cop(M().sc),lv:cop(M().lv),q:cop(CS.q),i:CS.i,fait:CS.fait,l:CS.nv.slice(),n:CS.n,rl:cop(A4().rl),rat:A4().rat});
function remet(v){S.words=v.w;S.nv=v.nv;A4().rl=v.rl;A4().rat=v.rat;M().sc=v.sc;M().lv=v.lv;Object.assign(CS,{q:v.q,i:v.i,fait:v.fait,nv:v.l,n:v.n,av:null,auto:false})}
ACT.grade=d=>{const it=CS&&CS.q[CS.i];if(!it||!CS.flip)return;const ok=+d.g,av=photo(),a=it.a;stopSon();let x;
 if(it.k){const o=M()[it.k];x=o[it.id];if(!x||x.st==='neuf'){x=o[it.id]={st:'keep',n:0,j:x?x.j:jr()};S.nv={k:jourCle(),n:nvFaits()+1}}if(!x.vu){x.vu=1;if(it.k==='lv')CS.nv.push(motLv(lvDe(it.id)))}}
 else{x=S.words[a];if(!x){x=S.words[a]={...base(a),st:'keep',n:0,j:jr(),v:CS.lecon&&CS.vl&&CS.vl.includes(a)?CS.lecon:leconDe(a)};S.nv={k:jourCle(),n:nvFaits()+1}}if(!x.vu){x.vu=1;CS.nv.push(a)}}
 x.d=jr();if(!it.bis)CS.fait++;
 const revient=()=>D4.replace(CS.q,CS.i,{...it,bis:1});
 if(it.lib){x.rl=(x.rl||0)+1;if(!ok&&!it.bis)revient()}
 else{if(ok){x.n=(x.n||0)+1;x.rev=1;x.r=jr()+PASJ[Math.min(x.n,PASJ.length)-1];if(x.n>=2)x.st='known'}else{x.n=0;x.st='keep';x.r=jr()+1;if(it.bis)x.rev=1;else{revient();if(it.k==='sc')D4.ratee(scDe(it.id).et)}}
  if(ok&&it.bis)x.r=jr()+1}
 CS.av=av;CS.i++;CS.flip=false;CS.auto=true;if(CS.i>=CS.q.length)finCS();
 const s=CS.q[CS.i],f=$('.b4li'),meme=f&&s&&s.k==='lv'&&lvDe(s.id).im===f.dataset.im;render(meme?undefined:ok?'g1':'g0');
 /* deux cartes de la même image : l'image reste, seule la phrase change (§5.3) */
 if(meme&&$('.b4li')){$('.b4li').replaceWith(f);$('.b4ph').classList.add('b4fo')}};
ACT.annule3=()=>{const v=CS&&CS.av;if(!v)return;stopSon();remet(v);CS.flip=true;render()};

/* ---------- le mot nouveau : couleur et trait (§4.2) ---------- */
const CO={vert:['Vert','#1F6B4A','#7FD6A8'],jaune:['Jaune','#8A5A00','#F2C14E'],bleu:['Bleu','#1F5FBF','#8FC1FF'],rose:['Rose','#B0306A','#FF9EC0'],violet:['Violet','#6B3FA0','#C9A7F5']};
D4.couleurs=CO;
/* clair ou sombre : lu sur la couleur de fond, pour suivre les 6 thèmes sans connaître leurs noms */
function sombre(){const c=getComputedStyle(document.documentElement),h=(c.getPropertyValue('--fond')||c.getPropertyValue('--bg')).trim().replace('#','');if(h.length<6)return false;const v=[0,2,4].map(i=>parseInt(h.slice(i,i+2),16));return v[0]*.3+v[1]*.59+v[2]*.11<110}
const teinte=(k=M().co)=>CO[k][sombre()?2:1];
function habille(){const p=$('#phone'),m=M();p.style.setProperty('--b4n',teinte());p.style.setProperty('--b4u',m.co==='jaune'?'#F2C14E':teinte());p.classList.toggle('b4nuit',sombre())}
{const a0=applyLook;applyLook=function(){a0();habille()}}

/* ---------- la grille (§4.1) ---------- */
const nMot=i=>CS.q.slice(0,i+1).filter(x=>!x.bis).length;
function barre4(){const n=CS.n,it=CS.q[CS.i],u=CS.q.filter(x=>!x.bis),cour=u.findIndex(x=>x.a===it.a);
 return n<=10?`<div class="dots" aria-hidden="true">${u.map((_,i)=>`<i class="${i===cour?'cu':i<CS.fait?'on':''}"></i>`).join('')}</div>`:`<div class="lg3" aria-hidden="true"><b style="width:${CS.fait/n*100}%"></b>${Array.from({length:Math.floor((n-1)/10)},(_,i)=>`<i style="left:${(i+1)*10/n*100}%"></i>`).join('')}</div>`}
const compte4=()=>{const it=CS.q[CS.i];return it.bis?'Encore une fois':`${nMot(CS.i)} sur ${CS.n}${it.lib?' · relecture':''}`};
const tete4=(ou,ex)=>`<div class="k3a b4a"><button class="ib" data-z="x" data-act="closeCards" aria-label="Quitter">${ic('x')}</button><div class="tr" data-z="tr">${barre4()}<span class="s">${compte4()}<span class="xp"> · </span><span class="exm">${ex}</span></span><span class="b4o">${ou}</span></div><button class="ib" data-z="an" data-act="annule3" aria-label="Annuler la dernière note"${CS.av?'':' disabled'}>${ic('annuler')}</button><button class="ib" data-z="re" data-act="carteRegl" aria-label="Ce que montre la carte">${ic('gear')}</button></div>`;
const sr=`<button class="b4sr" data-act="b4sr">${ic('oeilbarre')}<span>Sans regarder</span></button>`;
const cls4=()=>`carte3 b4${M().st==='s'?' b4s':''}${M().ou==='pm'?' b4pm':''}${M().im?'':' b4bas'}`;
/* le mot : devant et derrière, F, B, C, D, E ne bougent pas */
function carteMot(){const k=K3(),v=V(k.vid),z=zF(k),i=z.indexOf('<div class="so3'),im=i<0?z:z.slice(0,i),son=i<0?'':z.slice(i),h=M().im,aide=k.son&&k.cas!=='rien'&&!J().aideL&&CS.i<3;if(CS.i>2)J().aideL=1;
 return tete4(v?`Leçon : ${esc(v.fr)}`:'Mots courants, hors vidéo',k.son&&k.cas!=='rien'?'exemple sans son':'exemple')+`<div class="k3h${CS.flip?' dos':''}" data-act="flip" data-z="haut">${h&&k.im?`<div class="b4f" data-z="f">${im}</div>`:''}<p class="mot3 ar" data-z="mot"><span>${k.a}</span></p><div class="zc" data-z="c">${zC(k)}</div><div class="zd" data-z="d">${zD(k)}</div><div class="ze" data-z="e">${zE(k)}</div></div>
 <div class="k3b" data-z="bas"><p class="ex3" data-z="ex">${aide?'<span class="aid">Reste appuyé pour écouter lentement.</span>':''}</p>${son||!h&&im?`<div class="zf${h||!im?' si':''}${son?'':' ss'}" data-z="son">${h?son:im+son}</div>`:''}<div class="zh" data-z="h">${zH()}</div><div class="zi" data-z="i">${zI4()}</div></div>`}
/* la science : la question, puis la réponse mot pour mot, et sa source en un appui */
/* « a-t-elle » ne se coupe pas en fin de ligne */
const insec=t=>esc(t).replace(/[^\s<>]+-[^\s<>]+/g,m=>`<span style="white-space:nowrap">${m}</span>`);
const zH4=()=>CS.flip?zH():`<button class="btn" data-act="flip">Voir la réponse</button>`;
const lgA=c=>c.lg==='ar'?' ar':'';
const repSc=c=>(c.selon?`<b class="b4se">${c.selon}</b>`:'')+(c.r?`<p>${esc(c.r)}</p>`:'')+(c.l?`<ol>${c.l.map(x=>`<li>${esc(x)}</li>`).join('')}</ol>`:'');
const lienS=c=>`<button class="b4so" data-act="b4src" data-id="${c.id}" data-z="son"><span lang="${c.lg}"><span class="b4sol">${c.lg==='ar'?'المصدر':'Source'}</span> : ${esc(c.s.t)}</span>${ic('right')}</button>`;
function carteSc(it){const c=scDe(it.id);
 return tete4(`Étape ${c.et}`,'exemple')+`<div class="k3h b4sc${CS.flip?' dos':''}" data-act="flip" data-z="haut"><div class="b4p" data-z="f"><i>${c.et}</i><b lang="${L()}">${esc(butDe(c.et))}</b></div><p class="b4q${lgA(c)}" data-z="mot" lang="${c.lg}"><span>${insec(c.q)}</span></p><div class="b4r${lgA(c)}" data-z="d" lang="${c.lg}"${CS.flip?' tabindex="0"':''}><div class="ret3">${repSc(c)}</div></div></div>
 <div class="k3b" data-z="bas">${lienS(c)}<div class="zh" data-z="h">${zH4()}</div><div class="zi" data-z="i">${zI4()}</div></div>`}
/* le livre : la phrase de l'histoire, sous l'image de sa page */
const marque4=(f,cl='nw3')=>{const n=f.nouveau,c=(t,ch)=>n&&n.champ===ch?esc(t.slice(0,n.debut))+`<span class="${cl}">${esc(t.slice(n.debut,n.fin))}</span>`+esc(t.slice(n.fin)):esc(t);return{et:f.etiquette?c(f.etiquette,'etiquette'):'',ar:c(f.ar,'ar')}};
const motLv=c=>{const n=c.f.nouveau;return(n.champ==='ar'?c.f.ar:c.f.etiquette).slice(n.debut,n.fin)};
const enAng=t=>`<span class="b4en" lang="en" dir="ltr">${esc(t)}</span>`,pasFr=()=>`<span class="v">Sens en français : pas encore</span>`,sensT=o=>L()==='en'?enAng(o.en):L()==='fr'&&o.fr?esc(o.fr):pasFr();
function carteLv(it){const c=lvDe(it.id),m=marque4(c.f),g=c.f.nouveau.genre==='grammaire',im=S.cv.im,h=M().im,I=`<div class="${h?'b4li':'im3 b4li'}" data-z="f" data-im="${c.im}" style="background-image:url(${lvImg(c)})"></div>`,son=M().son?`<div class="so3" id="son" data-st="${SN.st}"><button class="ree3" data-z="ree" data-act="reecoute" aria-label="Réécouter">${ic('son')}<span class="eq"><b></b><b></b><b></b><b></b></span></button><span class="l3" id="snl">${labSon()}</span></div>`:'';
 return tete4(`Zayd · p. ${c.p}`,'exemple')+`<div class="k3h b4lv${CS.flip?' dos':''}" data-act="flip" data-z="haut">${im&&h?I:''}<div class="b4ph" data-z="d">${m.et?`<span class="ar b4et v-${c.f.qui}">${m.et}</span>`:''}<p class="phr3 ar" lang="ar">${m.ar}</p></div><div class="zc" data-z="c"><span class="ret3"><span class="m">${g?'Grammaire':sensT(c.f.nouveau.sens)}</span></span></div><div class="ze" data-z="e"><span class="ret3 trd3">${g||L()==='en'||c.f.tr.fr?sensT(c.f.tr):''}${g?'':prov4()}</span></div></div>
 <div class="k3b" data-z="bas">${son||im&&!h?`<div class="zf${im&&!h?'':' si'}" data-z="son">${im&&!h?I:''}${son}</div>`:''}<div class="zh" data-z="h">${zH()}</div><div class="zi" data-z="i">${zI4()}</div></div>`}
const prov4=()=>L()==='fr'?'<small class="prov4">traduction provisoire · exemple</small>':'';
function zI4(){const it=CS.q[CS.i];if(!CS.flip)return sr;if(it.k==='sc')return `<button data-act="b4err" data-id="${it.id}">Signaler une erreur</button>`;if(it.k==='lv')return `<button data-act="b4page" data-p="${lvDe(it.id).p}">Voir dans le livre</button>`;return zI(K3())}
const cartes0=SCR.cartes;
SCR.cartes=lec=>{const Q=lec&&V(lec);
 if(!CS||(CS.lecon||'')!==(Q?Q.id:'')){let l;if(J().cas==='longue')CS=seance(LONG.q);
  else if(Q){const nl=motsLecon(Q);l=[...nl,...due4().filter(a=>!nl.includes(a))].slice(0,10);CS=seance(l.length?l:encorePile(5),Q.id);if(nl.length)CS.vl=nl}
  else{l=pile();
   /* rien de regardé, mais des mots gardés : la séance ne prend qu'eux */
   if(!vuesSrc().length&&S.courants!==jourCle()){const g=l.filter(a=>typeof a!=='string'||S.words[a]);if(g.some(a=>typeof a==='string'))l=g}
   CS=seance(l.length?l:encorePile(5))}SN={st:'',n:0,tour:0};CS.auto=true}
 const it=CS.q[CS.i];
 /* rien de regardé : on le dit, et les mots courants ne viennent que s'il les demande */
 if(it&&!it.k&&!it.lib&&!S.words[it.a]&&!CS.courants&&!vuesSrc().length){if(S.courants!==jourCle()){const q=filVu()&&filJr().pas.find(p=>p.t!=='m'&&p.t!=='z');CS=null;
   return{tab:'mots',titre:'Cartes',cls:'b4on',html:head('Cartes')+`<div class="gate4">${empty('cards','Tes cartes viennent de ce que tu regardes.','','')}</div><div class="b4ba"><a class="btn" href="${q?lk(V(q.id)):'#explorer'}">${ic('play')}Regarder d’abord</a><button class="btn t" data-act="courants">Commencer avec ${pile().length} mots courants</button></div>`}}CS.courants=1}
 if(!it){const o=cartes0(lec);if(melee())o.html=o.html.replace(/(\d+) mots? relus?/,(m,n)=>`${nCartes(+n)} relue${n>1?'s':''}`).replace(/(\d+) mots?\b/g,(m,n)=>nCartes(+n)).replace(/(\d+) nouveaux?/,(m,n)=>`${n} nouvelle${n>1?'s':''}`);
  if(CS.q3)o.html=o.html.replace('<h1>C’est fait.</h1>',`<h1>C’est retenu.</h1>`).replace(/<p class="t2 s">[\s\S]*?<\/p>/,`<p class="t2 s">Ces questions reviendront dans tes cartes.</p>`);
  if(CS.retour)o.html=o.html.replace(/<button class="btn t" data-act="encore">[\s\S]*?<\/button>/,'');return o}
 return{html:it.k==='sc'?carteSc(it):it.k==='lv'?carteLv(it):carteMot(),tabs:false,titre:'Cartes',cls:cls4()+(it.k?' b4'+it.k+'c':'')}};
/* retourner : seuls C, D ou E, H et I changent */
ACT.flip=()=>{if(!CS||CS.flip||!CS.q[CS.i]||route().n!=='cartes')return;CS.flip=true;const h=$('.k3h');if(!h){render();return}h.classList.add('dos');$('.zh').innerHTML=zH();$('.zi').innerHTML=zI4()};
{const f0=ACT.finCards;ACT.finCards=()=>{const r=CS&&CS.retour;if(!r)return f0();finCS();CS=null;location.hash=r}}
/* une séance avec sa propre file */
function ouvre(l,o){if(SR){srHist=false;srFerme()}const a=scVus();l=l.filter(x=>!x||x.k!=='sc'||a.some(c=>c.id===x.id));if(!l.length){location.hash='#mots';return}finCS();CS=seance(l);Object.assign(CS,o||{});CS.auto=true;SN={st:'',n:0,tour:0};garde=true;closeSheet(true);if(route().n==='cartes'&&!route().a){go('#cartes')}else location.hash='#cartes'}

/* ---------- feuilles d'une carte ---------- */
const etatTag=()=>`<span class="tag b4av">À valider</span><span class="tag ex">Exemple</span>`;
ACT.b4src=d=>{const c=scDe(d.id),s=c.s;sheet(`<p class="b4tg">${etatTag()}</p><h2 lang="${c.lg}"${lgA(c)?' class="ar"':''}>${esc(s.t)}</h2><p class="s" lang="${c.lg}">${[s.aut,s.de].filter(Boolean).map(esc).join(' · ')}</p><blockquote class="b4ci${lgA(c)}" lang="${c.lg}">${s.pas?`<p>${esc(s.pas)}</p>`:repSc({...c,selon:0})}</blockquote>${s.deg?`<p class="b4dg" lang="${c.lg}">${ic('bouclier')}<span>${esc(s.deg)}</span></p>`:''}<a class="btn" href="${s.url}" target="_blank" rel="noopener">${ic('link')}Ouvrir la page</a><button class="btn t" data-act="closeSheet">Fermer</button>`)};
ACT.b4err=d=>{sheet(`<h2>Signaler une erreur</h2><div class="list">${['La réponse est coupée','La source ne correspond pas','La question n’est pas claire'].map((t,i)=>`<button class="set" data-act="b4errOui" data-id="${d.id}">${ic(['text','link','quest'][i])}<span class="mid"><b class="t2">${t}</b></span></button>`).join('')}</div>`)};
ACT.b4errOui=d=>{const id=+d.id;M().sc[id]={...(M().sc[id]||{st:'neuf',j:jr()}),non:1};closeSheet();if(CS&&route().n==='cartes'){const av=CS.q[CS.i];CS.q=CS.q.filter((x,i)=>i<CS.i||x.a!==av.a);if(!av.bis)CS.n--;CS.flip=false;CS.av=null;if(CS.i>=CS.q.length)finCS()}render();toast('Merci. Cette carte est mise de côté.','Annuler','b4errNon',{id})};
ACT.b4errNon=d=>{const e=M().sc[d.id];if(e)delete e.non;$('#toast').hidden=true;render()};
ACT.b4page=d=>{M().pg=Math.max(0,PAGES.findIndex(p=>p.n===+d.p));location.hash='#zayd-1'};

/* réglages de la carte : le mot nouveau et la place de l'image, avec une carte témoin qui change tout de suite */
const segB=(act,cur,l)=>`<div class="seg">${l.map(o=>`<button class="${String(cur)===o[0]?'on':''}" data-act="${act}" data-v="${o[0]}" aria-pressed="${String(cur)===o[0]}">${o[1]}</button>`).join('')}</div>`;
const nvTxt=()=>`${CO[M().co][0]}, ${M().st==='c'?'coloré':'souligné'}`;
{const c0=carteSheet;carteSheet=function(){c0();const l=$('#sheet .list');if(!l)return;const d=document.createElement('div');d.innerHTML=`<button class="set" data-act="b4nv"><i class="b4pt" style="background:${teinte()}"></i><span class="mid"><b class="t2">Mot nouveau</b><br><span class="s">${nvTxt()}</span></span>${ic('right')}</button>`;l.append(d.firstChild)}}
ACT.b4nv=()=>{const m=M(),l=SUB[0],T=l.w[1][0],v5=V('v5');
 sheet(`<h2>Mot nouveau</h2><div class="b4te b4 ${m.st==='s'?'b4s':''} ${m.ou==='pm'?'b4pm':''} ${m.im?'':'b4bas'}" aria-hidden="true"><span class="b4ti${v5.ni?' ni':''}" style="background-image:url(${IMG.v5[0]})">${nmc(v5)}</span><p class="mot3 ar"><span>${T}</span></p><p class="phr3 ar">${l.w.slice(0,3).map(w=>w[0]===T?`<span class="nw3">${w[0]}</span>`:w[0]).join(' ')}</p></div>
 <div class="b4co" role="group" aria-label="Couleur">${Object.keys(CO).map(k=>`<button class="${m.co===k?'on':''}" data-act="b4co" data-v="${k}" aria-pressed="${m.co===k}" aria-label="${CO[k][0]}" style="--c:${teinte(k)}"><i>${m.co===k?ic('coche4'):''}</i></button>`).join('')}</div>
 ${segB('b4st',m.st,[['c','Coloré'],['s','Souligné']])}${segB('b4ou',m.ou,[['p','Dans la phrase'],['pm','Phrase et grand mot']])}<p class="kick b4k">Image</p>${segB('b4im',m.im,[['1','En haut'],['0','En bas']])}<div class="colle"><button class="btn" data-act="closeSheet">Fermer</button></div>`)};
const regl=(k,num)=>d=>{M()[k]=num?+d.v:d.v;const t=$('#sheet').scrollTop;render();ACT.b4nv();$('#sheet').scrollTop=t};
ACT.b4co=regl('co');ACT.b4st=regl('st');ACT.b4ou=regl('ou');ACT.b4im=regl('im',1);

/* ---------- onglet Cartes (§4.5) ---------- */
const nbSc=()=>scVus().filter(c=>['keep','known'].includes(scEtat(c.id))).length,nbLv=()=>Object.values(M().lv).filter(x=>x.st!=='neuf').length;
const nbAr=()=>nbMots()+nbLv();
const mots0=SCR.mots;
SCR.mots=a=>{
 if(a==='arabe'){const o=mots0(),i=o.html.indexOf('<div class="card ce"'),h=o.html;let l=i<0?h.slice(h.indexOf('</h1>')+5):h.slice(h.indexOf('</div>',h.indexOf('</button>',i))+6);return{html:head('Mes mots d’arabe')+l,tab:'mots',titre:'Mes mots d’arabe'}}
 if(a==='science')return listeSc();
 const w=nbAr(),q=pile(),n=q.length,pe=n?q:encorePile(5),faite=S.jr.some(e=>e.o===0&&e.t==='w'),vide=!Object.keys(S.words).length&&!nbSc()&&!nbLv();
 if(vide)return{html:`<h1 style="margin-top:.75rem">Cartes</h1>`+empty('cards','Touche un mot dans une leçon pour le garder.','',`<a class="btn" href="#lecteur-v7">Voir une leçon</a>${n?`<button class="btn t" data-act="courants">Commencer avec ${n} mots courants</button>`:''}`),tab:'mots',titre:'Cartes'};
 const en=L()==='en',ln=(h,i,t,s)=>`<a class="set b4l" href="${h}"><i class="b4ic">${ic(i)}</i><span class="mid"><b class="t2">${t}</b><span class="s">${s}</span></span>${ic('right')}</a>`,ns=nbSc();
 const p=pe[0],m=p?(typeof p==='string'?p:p.k==='lv'?motLv(lvDe(p.id)):p.k==='sc'?'':p.a):'',c=pe[0]&&pe[0].k==='sc'?scDe(pe[0].id):null,v=m&&!(p&&p.k)?V(leconDe(m)):null;
 const im=p&&p.k==='lv'?lvImg(lvDe(p.id)):v&&S.cv.im?IMG[v.id][0]:'';
 const h=`<h1 style="margin-top:.75rem">Cartes</h1><button class="b4pi" data-act="${n?'reviser':'encore'}" aria-label="${n?'Réviser':'Encore'}"><i></i><i></i><span class="b4pc">${c?`<i class="b4pn">${c.et}</i><b lang="${c.lg}" class="b4pq${lgA(c)}">${esc(c.q)}</b>`:`${im?`<span class="b4pv${v&&v.ni?' ni':''}" style="background-image:url(${im})">${v?nmc(v):''}</span>`:''}<b class="ar">${m}</b>`}</span></button>
 <div class="list b4ls">${ln('#mots-arabe','lettres','Arabe',`${w} mot${w>1?'s':''}`)}${en?`<div class="set b4l"><i class="b4ic">${ic('book')}</i><span class="mid"><b class="t2">Science</b><span class="s">Cartes de science : en français et en arabe pour l’instant.</span></span></div>`:ln('#mots-science','book','Science',ns?nCartes(ns):'Elles arrivent avec ton Chemin')}</div>
 <div class="b4ba"><button class="btn${n?'':' q'}" data-act="${n?'reviser':'encore'}">${ic('cards')}${n?`Réviser · ${nCartes(n)} · ${minutes(n)} min`:`${faite?'C’est fait · ':''}Encore ${pe.length}`}</button><button class="btn q b4ch" data-act="b4ch">Choisir quoi mémoriser</button></div>`;
 return{html:h,tab:'mots',titre:'Cartes',cls:'b4on'}};
function listeSc(){const l=scVus().filter(c=>scEtat(c.id)).sort((a,b)=>a.et-b.et||a.id-b.id);let h=head('Mes cartes de science');
 if(L()==='en')h+=empty('book','Cartes de science : en français et en arabe pour l’instant.','','');
 else if(!l.length)h+=empty('book','Elles arrivent avec ton Chemin.','',`<button class="btn" data-act="b4ch">Choisir quoi mémoriser</button>`);
 else{h+=`<p class="b4tg" style="margin-top:.5rem">${etatTag()}</p>`;for(const e of[...new Set(l.map(c=>c.et))])h+=`<h2><span>Étape ${e}</span></h2><div class="list">${l.filter(c=>c.et===e).map(c=>`<button class="set" data-act="b4sv" data-id="${c.id}"><span class="mid"><b class="t2${lgA(c)}" lang="${c.lg}">${esc(c.q)}</b><span class="s b4d">${esc(c.s.t)}</span></span>${scEtat(c.id)==='known'?ic('check'):ic('right')}</button>`).join('')}</div>`}
 return{html:h,tab:'mots',titre:'Mes cartes de science'}}
ACT.b4sv=d=>{const c=scDe(d.id);sheet(`<p class="b4tg">${etatTag()}</p><h2 lang="${c.lg}"${lgA(c)?' class="ar"':''}>${esc(c.q)}</h2><div class="b4ci${lgA(c)}" lang="${c.lg}">${repSc(c)}</div>${lienS(c)}<button class="btn q" data-act="closeSheet" style="margin-top:.75rem">Fermer</button>`)};

/* choisir quoi mémoriser : une leçon, un thème, un savant. Durus n'en fabrique jamais sur le moment. */
const leconEt=id=>{const e=D4.etapes.find(e=>e.videos.includes(id));return e?e.n:null};
const libres=f=>scVus().filter(c=>f(c)&&!scEtat(c.id));
function dispoSc(f){const l=libres(f);return{pr:l.filter(c=>etOuverte(c.et)),tard:l.filter(c=>!etOuverte(c.et)),deja:scVus().filter(c=>f(c)&&scEtat(c.id)).length}}
const motsDe=v=>nouveaux().slice(0,5);
const ditSc=o=>o.pr.length?`${nCartes(o.pr.length)} prête${o.pr.length>1?'s':''}`:o.tard.length?`À partir de l’étape ${Math.min(...o.tard.map(c=>c.et))}`:o.deja?'Déjà dans tes cartes':'Pas encore de cartes';
ACT.b4ch=()=>sheet(`<h2>Choisir quoi mémoriser</h2><div class="list">${[['l','play','Une leçon déjà vue'],['t','layers','Un thème'],['s','savant','Un savant']].map(x=>`<button class="set" data-act="b4chL" data-v="${x[0]}">${ic(x[1])}<span class="mid"><b class="t2">${x[2]}</b></span>${ic('right')}</button>`).join('')}</div><button class="btn t" data-act="closeSheet">Fermer</button>`);
const vues4=()=>{const o=[...S.jr].filter(e=>e.t==='v').sort((a,b)=>b.o-a.o).map(e=>e.id),l=[...new Set([...o,...Object.keys(S.done)])].map(V).filter(v=>v&&aTexte(v)&&SAV[v.s]);return[...l.filter(v=>leconEt(v.id)),...l.filter(v=>!leconEt(v.id))].slice(0,6)};
const THM=['aqida','priere','hadith','tafsir','comportement'],filt={l:id=>c=>c.et===leconEt(id),t:id=>c=>c.th===id,s:id=>c=>c.sv===id};
const ligneCh=(t,id,nom,im)=>{const o=dispoSc(filt[t](id)),mt=t==='l'?motsDe(V(id)).length:0;return `<button class="set" data-act="b4chO" data-t="${t}" data-id="${id}">${im||''}<span class="mid"><b class="t2 clip2">${esc(nom)}</b><span class="s b4d">${t==='l'&&!o.pr.length&&!o.tard.length&&!o.deja?mt?`${mt} mots d’arabe`:'Pas encore de cartes':ditSc(o)}</span></span>${ic('right')}</button>`};
ACT.b4chL=d=>{const t=d.v,h=t==='l'?vues4().map(v=>ligneCh('l',v.id,v.fr,`<span class="th b4th${v.ni?' ni':''}" style="background-image:url(${IMG[v.id][0]})">${nmc(v)}</span>`)):t==='t'?THM.map(m=>ligneCh('t',m,MAT[m].fr,ic(MAT[m].ic))):Object.keys(SAV).filter(s=>s==='ibnbaz'||S.suiv[s]).sort((a,b)=>(b==='ibnbaz')-(a==='ibnbaz')).map(s=>ligneCh('s',s,SAV[s].fr,ic('savant')));
 sheet(`<h2>${{l:'Une leçon déjà vue',t:'Un thème',s:'Un savant'}[t]}</h2>${h.length?`<div class="list">${h.join('')}</div>`:'<p class="s" style="margin-bottom:.75rem">Tes leçons vues viendront ici.</p>'}<button class="btn t" data-act="b4ch">Retour</button>`)};
const nomCh=d=>d.t==='l'?V(d.id).fr:d.t==='t'?MAT[d.id].fr:SAV[d.id].fr;
ACT.b4chO=d=>{const o=dispoSc(filt[d.t](d.id)),mt=d.t==='l'?motsDe(V(d.id)):[],k=d.t+d.id,n=o.pr.length,A=`data-t="${d.t}" data-id="${d.id}"`,bm=mt.length?`<button class="btn${n?' q':''}" data-act="b4aj" data-w="1" ${A}>${ic('lettres')}Les mots de cette leçon · ${mt.length}</button>`:'';
 sheet(`<h2>${esc(nomCh(d))}</h2><div class="b4gr">${n?`<b>${n}</b><span>${n>1?'cartes prêtes':'carte prête'}</span>`:`<span>${o.tard.length?`Ces cartes viendront à l’étape ${Math.min(...o.tard.map(c=>c.et))}.`:o.deja?'Déjà dans tes cartes.':d.t==='l'?'Pas encore de cartes pour cette leçon.':'Pas encore de cartes.'}</span>`}</div>${n?`<ul class="b4qs">${o.pr.slice(0,3).map(c=>`<li class="${lgA(c)}" lang="${c.lg}">${esc(c.q)}</li>`).join('')}</ul><button class="btn" data-act="b4aj" ${A}>${ic('plus')}${n>1?'Les ajouter':'L’ajouter'}</button>`:''}${bm}${!n&&!o.deja&&!o.tard.length?`<button class="btn${bm?' t':''}${M().pr[k]?' q':''}" data-act="b4pr" data-k="${k}" ${A}>${ic(M().pr[k]?'check':'bell')}${M().pr[k]?'Tu seras prévenu':'Me prévenir'}</button>`:''}<button class="btn t" data-act="b4chL" data-v="${d.t}">Retour</button>`)};
ACT.b4pr=d=>{if(M().pr[d.k])delete M().pr[d.k];else M().pr[d.k]=1;ACT.b4chO(d)};
ACT.b4aj=d=>{let n;if(d.w){const l=motsDe(V(d.id));n=l.length;for(const a of l)S.words[a]={...base(a),st:'keep',n:0,v:d.id,j:jr()};closeSheet();render();toast(`${n} mots ajoutés.`);return}
 const l=dispoSc(filt[d.t](d.id)).pr;n=l.length;for(const c of l)M().sc[c.id]={st:'neuf',n:0,j:jr()};closeSheet();render();toast(n>1?`${n} cartes ajoutées. Elles passent en premier.`:'1 carte ajoutée. Elle passe en premier.')};

/* ---------- trois questions après la leçon (idée 2) ---------- */
function q3De(id){const e=leconEt(id);if(M().cas==='q3'&&!M().non['q'+id])return scVus().slice(0,3).map(c=>sc(c.id));if(!e||M().non['q'+id])return[];const l=scVus().filter(c=>c.et===e&&scEtat(c.id)!=='known'),r=scVus().filter(c=>c.et<e&&scEtat(c.id)==='keep'&&!M().sc[c.id].rev);return[...l,...r].slice(0,3).map(c=>sc(c.id))}
D4.questionsApres=q3De;
/* ce que le Chemin peut demander */
/* cartes d'une étape : les vraies, dans la langue de l'appli */
D4.cartesEtape=n=>{const l=scVus().filter(c=>c.et===n);return{tot:l.length,su:l.filter(c=>['keep','known'].includes(scEtat(c.id))&&M().sc[c.id].n>0).length}};
D4.sues=n=>{for(const c of SC)if(c.et===n)M().sc[c.id]={st:'known',n:2,vu:1,j:1,r:jr()+16}};
D4.autresCartes=()=>[M().sc,M().lv].some(o=>Object.values(o).some(x=>x.d===jr()));D4.sciSues=nbSc;D4.sciJour=()=>Object.values(M().sc).filter(x=>x.d===jr()).length;D4.ouvrirLivre=()=>{location.hash='#zayd-1'};
D4.cartesHtml=n=>{const l=scVus().filter(c=>c.et===n);return l.length?`<div class="list">${l.map(c=>`<button class="set" data-act="b4sv" data-id="${c.id}"><span class="mid"><b class="t2${lgA(c)}" lang="${c.lg}">${esc(c.q)}</b><span class="s b4d" lang="${c.lg}">${esc(c.s.t)}</span></span>${scEtat(c.id)==='known'?ic('check'):ic('right')}</button>`).join('')}</div>`:`<p class="vide4 s">Pas encore de cartes.</p>`};
{const l0=SCR.lecteur;SCR.lecteur=(id,mode)=>{const o=l0(id,mode);if(!P.ended||P.id!==id)return o;const q=q3De(id);if(!q.length)return o;const pl=o.html.includes('data-plan="1"'),i=o.html.indexOf(pl?'<h2>Après cette leçon':'<div class="inf">');if(i<0)return o;const n=q.length; /* après trois idées de suite, « Ton plan » reste devant et garde le bouton plein */
 /* un seul bouton plein : « Répondre » ; celui posé sur la vidéo devient discret */
 o.html=(pl?o.html.slice(0,i):o.html.slice(0,i).replace(/class="btn( play)?"/g,'class="btn q$1"'))+`<div class="b4t"><p class="b4tq"><span aria-hidden="true">${q.map(()=>'<i>?</i>').join('')}</span><b class="t1">${n} question${n>1?'s':''} · ${n*10} s</b></p><div class="b4tr"><button class="btn t" data-act="b4q3n" data-id="${id}">Passer</button><button class="btn${pl?' q':''}" data-act="b4q3" data-id="${id}">Répondre</button></div></div>`+(pl?o.html.slice(i):o.html.slice(i).replace(/class="btn( play)?"/g,'class="btn q$1"'));return o}}
ACT.b4q3=d=>{const q=q3De(d.id);if(M().cas==='q3')M().cas=null;M().non['q'+d.id]=1;ouvre(q,{q3:1,retour:'#aujourdhui'})};
ACT.b4q3n=d=>{for(const x of q3De(d.id))if(!scEtat(x.id))M().sc[x.id]={st:'neuf',n:0,j:jr()};M().non['q'+d.id]=1;render()};

/* ---------- « Sans regarder » (SANS-REGARDER.md) ----------
   Une machine à phases, une seule horloge. 0 entrée · 1 question · 2 silence · 3 réponse · 4 attente · 5 bip.
   La maquette n'a pas les extraits : les bips sont vrais, les voix aussi si le téléphone en a une dans l'appareil ; sinon une ligne dit ce qu'on entendrait. */
const TPS4={entree:300,q0:400,silence:4000,r0:300,attente:2000,bip:300,double:400,absent:20000,appui:500,bouge:24};
D4.temps=TPS4;
let SR=null,AC=null;
const T={t1:'Touche le milieu pour entendre la réponse.',t1b:'Tu avais juste ? Touche encore.',t2:'Sinon, ne fais rien : le mot reviendra.',t3:'En bas : la carte d’avant.',t5:'Pause.',t6:'Tu es là ? Touche pour reprendre.',t18:'Tu avais juste ? Touche encore après la réponse.'};
function bip(q){const n={ok:[[660,0,70],[880,70,90]],non:[[330,0,200]],recul:[[440,0,40],[440,80,40]]}[q],v={ok:.5,non:.35,recul:.35}[q];SR&&SR.sons.push(q);if(window.__freeze)return;try{AC=AC||new(window.AudioContext||window.webkitAudioContext)();AC.resume();for(const[f,d,l]of n){const o=AC.createOscillator(),g=AC.createGain(),t=AC.currentTime+d/1000+.01,e=t+l/1000;o.frequency.value=f;g.gain.setValueAtTime(0,t);g.gain.linearRampToValueAtTime(v,t+.008);g.gain.setValueAtTime(v,e-.008);g.gain.linearRampToValueAtTime(0,e);o.connect(g).connect(AC.destination);o.start(t);o.stop(e)}}catch(e){}}
/* la voix du téléphone ne dit que le français et l'anglais : l'arabe vient toujours des leçons, jamais d'une voix de synthèse */
const voix=l=>{try{return window.__freeze||l==='ar'?null:speechSynthesis.getVoices().find(v=>v.localService&&v.lang.toLowerCase().startsWith(l))||null}catch(e){return null}};
const tais=()=>{if(SR)SR.parle=0;try{speechSynthesis.cancel()}catch(e){}};
/* dit un texte, rend sa durée prévue */
function dis(t,l){const v=voix(l),d=Math.max(900,t.length*68);if(!SR)return d;SR.dit.push(t);if(!v)return d;try{speechSynthesis.cancel();const u=new SpeechSynthesisUtterance(t),r=SR;u.voice=v;u.lang=v.lang;r.parle=u;u.onend=u.onerror=()=>{if(r.parle===u)r.parle=0};speechSynthesis.speak(u)}catch(e){SR.parle=0}return d}
const lgV=()=>L()==='ar'?'ar':L();
const disM=t=>dis(tx(t),lgV());
/* ce qu'une carte fait entendre */
function sons(it){if(it.k==='sc'){const c=scDe(it.id);return{mot:c.q,q:c.q,lq:c.lg,r:[c.selon,c.r,...(c.l||[])].filter(Boolean).join(' '),lr:c.lg,dq:'On entend la question.',dr:'On entend la réponse.',sens:[c.r,...(c.l||[])].filter(Boolean).join(' ')}}
 if(it.k==='lv'){const c=lvDe(it.id),m=motLv(c),lr=L()!=='en'&&c.f.nouveau.sens.fr?'fr':'en',s=c.f.nouveau.sens[lr];return{mot:m,ar:1,q:m,q2:m,lq:'ar',r:s,lr,dq:'On entend le mot, deux fois.',dr:'On entend le sens.',sens:s}}
 const k={it,a:it.a},x=mot(it.a),ph=PH(it.a)&&S.faux[it.a]==null&&S.son==='tel',s=sens(x.fr);return{mot:it.a,ar:1,q:it.a,q2:ph?null:it.a,phr:ph,lq:'ar',r:s,lr:lgSens(),dq:ph?'On entend le mot, puis sa phrase.':'On entend le mot, deux fois.',dr:'On entend le sens.',sens:s}}
const IC4={oreille:()=>ICONS.oreille,coche:()=>ICONS.coche4,lire:()=>'<path d="M8 5l12 7-12 7z" fill="currentColor" stroke="none"/>'};
function srHtml(){return `<div class="sra"><button class="ib" data-sr="x" aria-label="Quitter">${ic('x')}</button><div class="tr"></div><button class="ib" data-sr="p" aria-label="Pause">${ic('pause')}</button></div>
 <button class="srm" data-sr="m" aria-label="J’ai compris"><span class="srw"></span><span class="srs"></span><span class="sro"><svg viewBox="0 0 200 200" aria-hidden="true"><circle cx="100" cy="100" r="97"/><circle class="arc" cx="100" cy="100" r="97" pathLength="100"/></svg><svg class="i4" viewBox="0 0 24 24" aria-hidden="true"></svg></span><span class="srl" aria-live="off"></span></button>
 <button class="srr" data-sr="r" aria-label="Carte d’avant">${ic('annuler')}</button>`}
function srDom(){if(!SR)return;const e=SR.el,it=CS&&CS.q[CS.i],p=SR.pause,ph=SR.ph,s=it?sons(it):null;e.className=(p?'pa ':'')+(ph===3||ph===4?'re ':'')+(ph===4&&!p?'at ':'')+(ph===5&&SR.note===1?'ok ':'')+(SR.lec!=null&&(ph===1||ph===3)?'ba ':'')+(SR.hist.length&&SR.lec==null?'':'r0 ')+(SR.lec===4?'r1 ':'')+(CS&&it&&it.k==='sc'?'sc ':'');
 $('.tr',e).innerHTML=SR.lec!=null?'<span class="s">Pour essayer, sans note</span>':it?barre4()+`<span class="s">${compte4()}</span>`:'';
 const w=$('.srw',e),m=$('.srs',e);w.innerHTML=s?`<span${s.ar?' class="ar"':` lang="${it.k==='sc'?scDe(it.id).lg:'fr'}"`}>${esc(s.mot)}</span>`:'';
 m.innerHTML=s&&(ph===3||ph===4||ph===5)?`<span lang="${it.k==='sc'?scDe(it.id).lg:s.lr}" dir="${it.k==='sc'&&scDe(it.id).lg==='ar'?'rtl':'ltr'}">${esc(s.sens)}</span>`:'';
 $('.i4',e).innerHTML=p?IC4.lire():ph===3||ph===4||ph===5&&SR.note===1?IC4.coche():ph===5?'':IC4.oreille();
 const l=$('.srl',e);l.innerHTML=SR.ligne?`<b>${SR.ligne}</b>`:p?`<b>${SR.muet?'Monte le son':'Pause. Touche pour reprendre.'}</b>`:s&&!SR.fini?`<span>${ph<=1?s.dq:ph===2?'À toi de répondre.':ph===3?s.dr:ph===4?'Touche si tu savais.':SR.note===1?'Réussi.':'Elle reviendra.'}</span>${voix(s.lq)?'':'<em>Exemple sans voix</em>'}`:'';
 const b=$('[data-sr=p]',e);b.setAttribute('aria-label',tx(p?'Reprendre':'Pause'));$('[data-sr=m]',e).setAttribute('aria-label',tx(p?'Reprendre':'J’ai compris'))}
const srArc=()=>{const a=SR&&$('.arc',SR.el);if(a)a.style.strokeDashoffset=SR.ph===4&&!SR.pause?String(Math.min(100,SR.t/SR.dur*100)):'100'};
function srPhase(n){if(!SR)return;SR.ph=n;SR.t=0;SR.dur=0;SR.ligne='';const it=CS.q[CS.i];if(!it&&n<5){srFin();return}const s=it&&sons(it);
 if(n===0){SR.dur=TPS4.entree;SR.touche=0;SR.avantRep=0;SR.note=null}
 else if(n===1){SR.dur=dis(s.q,s.lq)+(s.phr?400+2200:s.q2?700+900:0);if(s.q2)SR.apres={t:SR.dur-900,f:()=>dis(s.q2,s.lq)}}
 else if(n===2)SR.dur=TPS4.silence;
 else if(n===3)SR.dur=dis(s.r,s.lr);
 else if(n===4)SR.dur=TPS4.attente;
 srDom();srArc()}
/* la note est écrite au moment du bip, par la même fonction que « Je sais » et « À revoir » */
function srNote(g){const it=CS.q[CS.i];tais();if(SR.lec!=null){srLecon(g?'ok':'non');return}
 if(!g&&!SR.touche)SR.sil++;else SR.sil=0;
 /* fin de la file sur un silence : d'abord « Tu es là ? », la note attend */
 if(!g&&!SR.touche&&(it.bis||it.lib&&it.bis)&&CS.i>=CS.q.length-1){srAbsent(1,true);return}
 if(g&&SR.touche)SR.rap=0;else if(!g&&SR.avantRep)SR.rap++;else SR.rap=0;
 srEcrit(g);SR.ph=5;SR.t=0;SR.note=g;SR.dur=(g?160:200)+TPS4.bip;bip(g?'ok':'non');srDom();srArc()}
function srEcrit(g){const it=CS.q[CS.i],bis=!!it.bis;CS.flip=true;ACT.grade({g});SR.hist.push({v:CS.av,g,bis});stopSon();clearTimeout(snT)}
function srSuite(){if(SR.sil>=4){srAbsent(4);return}if(SR.rap>=3&&!SR.rapDit&&CS.q[CS.i]){SR.rapDit=1;SR.rap=0;SR.inter={t:0,d:disM(T.t18),f:()=>srPhase(0)};SR.ligne=T.t18;srDom();return}srPhase(0)}
/* endormi, ou téléphone posé : 20 s pour répondre, sinon les notes par silence sont annulées */
function srAbsent(n,fin){SR.abs={t:0,n,fin};SR.sil=0;SR.ph=6;SR.ligne=T.t6;disM(T.t6);srDom();srArc()}
function srAnnule(){const h=SR.hist.pop();if(!h)return false;remet(h.v);CS.note=false;CS.flip=false;return true}
function srPause(dit=true){if(!SR||SR.pause||SR.fini)return;tais();SR.abs=null;SR.inter=null;SR.apres=null;SR.pause=1;SR.ligne='';if(dit)disM(T.t5);srDom();srArc()}
function srReprend(){if(SR.muet&&!SR.sonOk){return}SR.pause=0;SR.muet=0;tais();SR.lec!=null?srLecon(SR.lec):srPhase(0)}
function srRecule(){if(SR.pause||SR.fini||SR.abs||SR.lec!=null||!SR.hist.length)return;tais();SR.inter=null;SR.apres=null;SR.sil=0;SR.rap=0;srAnnule();render();bip('recul');srPhase(0)}
/* un appui au milieu */
function srClic(){const n=SR.T;if(n-SR.dern<TPS4.double)return;SR.dern=n;
 if(SR.pause){srReprend();return}if(SR.fini)return;
 if(SR.abs){const a=SR.abs;SR.abs=null;tais();SR.ligne='';if(a.fin){srEcrit(0);srFin()}else srPhase(0);return}
 if(SR.inter){const f=SR.inter.f;SR.inter=null;tais();f();return}
 const p=SR.ph;if(p===1&&SR.t<TPS4.q0||p===3&&SR.t<TPS4.r0||p===0||p===5){if(p!==5&&p!==0)SR.dern=-1e9;return}
 SR.touche=1;SR.apres=null;
 if(p===1||p===2){SR.avantRep=1;tais();SR.lec!=null?srLecon(2):srPhase(3)}
 else if(p===3||p===4)srNote(1)}
/* la première fois : on apprend en faisant, sur un exemple jamais noté */
function srLecon(n){SR.lec=n==='ok'||n==='non'?SR.lec:n;const j=()=>{let i=CS.q.length-1;while(i>0&&CS.q[i].bis)i--;return i};
 if(n===1){SR.i0=SR.i0==null?CS.i:SR.i0;CS.i=j();const s=sons(CS.q[CS.i]);SR.ph=1;SR.t=0;const d=dis(s.q,s.lq)+(s.phr?2600:1600);SR.dur=1e9;SR.redit=0;SR.apres={t:d,f:()=>srRedit()}}
 else if(n===2){const s=sons(CS.q[CS.i]);SR.ph=3;SR.t=0;const d=dis(s.r,s.lr);SR.dur=1e9;SR.apres={t:d,f:()=>{SR.ligne=T.t1b;const e=disM(T.t1b);srDom();SR.apres={t:SR.t+e+4000,f:()=>srLecon('non')}}}}
 else if(n==='ok'||n==='non'){const ok=n==='ok';SR.apres=null;SR.note=ok?1:0;SR.ph=5;SR.t=0;SR.dur=1e9;bip(n);SR.lec=3;SR.vuNon=!ok;srDom();SR.apres={t:600,f:()=>srLecon(3)}}
 else if(n===3){SR.ph=5;SR.note=0;SR.t=0;SR.dur=1e9;SR.ligne=T.t2;const d=disM(T.t2);SR.apres={t:d,f:()=>{if(!SR.vuNon)bip('non');SR.apres={t:SR.t+400,f:()=>srLecon(4)}}}}
 else if(n===4){SR.ph=5;SR.t=0;SR.dur=1e9;SR.ligne=T.t3;const d=disM(T.t3);SR.apres={t:Math.max(800,d),f:()=>{M().srVu=1;SR.lec=null;CS.i=SR.i0;srPhase(0)}}}
 srDom();srArc()}
function srRedit(){if(SR.redit>2){srPause();return}SR.ligne=T.t1;const d=disM(T.t1);SR.redit++;srDom();SR.apres={t:SR.t+d+6000,f:()=>srRedit()}}
function srFin(){if(SR.fini)return;SR.fini=1;SR.ph=6;const h=SR.hist.filter(x=>!x.bis),ok=h.filter(x=>x.g).length,t=`C’est fini. ${ok} sur ${h.length}.`;SR.ligne=t;const d=disM(t);srDom();SR.inter={t:0,d:d+1500,f:()=>srSort()}}
/* l'horloge */
function srAvance(ms){if(!SR)return;SR.T+=ms;if(SR.pause){if(SR.muet&&SR.sonOk)srReprend();return}
 if(SR.inter){SR.inter.t+=ms;if(SR.inter.t>=SR.inter.d&&!SR.parle){const f=SR.inter.f;SR.inter=null;f()}return}
 if(SR.abs){SR.abs.t+=ms;if(SR.abs.t>=TPS4.absent){const a=SR.abs;SR.abs=null;if(!a.fin)for(let i=0;i<a.n;i++)srAnnule();render();srPause(false)}return}
 SR.t+=ms;if(SR.apres&&SR.t>=SR.apres.t){const f=SR.apres.f;SR.apres=null;f();return}
 if(SR.ph===4)srArc();
 if(SR.t<SR.dur||SR.parle&&SR.t<SR.dur*3+3000)return;
 if(SR.ph===0)srPhase(1);else if(SR.ph===1)srPhase(2);else if(SR.ph===2)srPhase(3);else if(SR.ph===3)srPhase(4);else if(SR.ph===4){if(SR.lec==null)srNote(0)}else if(SR.ph===5)srSuite()}
function srGestes(e){let G=null;const z=t=>t.closest&&t.closest('[data-sr]'),act=d=>{if(d==='x')srSort();else if(d==='p')SR.pause?srReprend():srPause();else if(d==='r')srRecule();else srClic()};
 e.addEventListener('pointerdown',v=>{const b=z(v.target);if(!v.isPrimary){if(G)G.non=1;return}G=b?{d:b.dataset.sr,x:v.clientX,y:v.clientY,t:Date.now(),T:SR.T}:null});
 e.addEventListener('pointerup',v=>{const g=G;if(!v.isPrimary)return;G=null;if(!SR||!g||g.non||Date.now()-g.t>=TPS4.appui||Math.hypot(v.clientX-g.x,v.clientY-g.y)>=TPS4.bouge)return;SR.pt=Date.now();act(g.d)});
 e.addEventListener('pointercancel',()=>G=null);
 /* clavier, TalkBack : un clic sans doigt */
 e.addEventListener('click',v=>{v.stopPropagation();if(v.detail||!SR)return;const b=z(v.target);if(b)act(b.dataset.sr)})}
let srHist=false;
function srOuvre(o={}){if(SR||!CS||!CS.q[CS.i])return;stopSon();boucDom();const c=M().cas;
 if(c==='voix'){sheet(`<h2>${L()==='en'?'Il manque la voix anglaise sur ce téléphone.':'Il manque la voix française sur ce téléphone.'}</h2><button class="btn" data-act="b4voix">Installer la voix</button><button class="btn t" data-act="closeSheet">Fermer</button>`);return}
 if(c==='muet'&&!o.son){sheet(`<h2>Monte le son</h2><p class="s" style="margin:-.25rem 0 1rem">Ça commencera tout seul.</p><button class="btn" data-act="b4son">${ic('son')}Essai : je monte le son</button>`);return}
 CS.flip=false;const el=document.createElement('div');el.id='b4sr';el.setAttribute('role','dialog');el.setAttribute('aria-label','Sans regarder');el.innerHTML=srHtml();$('#phone').append(el);
 SR={el,ph:0,t:0,dur:0,T:0,dern:-1e9,hist:[],sil:0,rap:0,sons:[],dit:[],ligne:'',lec:null,note:null,h:0,sonOk:1};srGestes(el);render();
 try{history.pushState({sr4:1},'');srHist=true}catch(e){}
 let p=performance.now();SR.h=setInterval(()=>{const n=performance.now(),d=Math.min(400,n-p);p=n;if(!window.__freeze)srAvance(d)},50);
 M().srVu?srPhase(0):srLecon(1);try{$('[data-sr=m]',el).focus({preventScroll:true})}catch(e){}}
function srFerme(){if(!SR)return;const r=SR;clearInterval(r.h);tais();SR=null;r.el.remove();if(CS){if(r.lec!=null&&r.i0!=null)CS.i=r.i0;CS.flip=false;CS.auto=false;if(route().n==='cartes')render()}}
function srSort(){if(!SR)return;const h=srHist;srHist=false;srFerme();if(h){ignorer=true;history.back()}}
addEventListener('popstate',()=>{if(!SR||ignorer||piege)return;srHist=false;srFerme()},true);
document.addEventListener('visibilitychange',()=>{if(document.hidden&&SR)srPause(false)});
ACT.b4sr=()=>srOuvre();
ACT.b4voix=()=>{M().cas=null;closeSheet();toast('Ici, Android ouvre l’installation des voix.')};
ACT.b4son=()=>{M().cas=null;closeSheet(true);srOuvre({son:1})};
/* contrat : ouvre une file en « Sans regarder ». file : mots, {k:'sc',id} ou {k:'lv',id}, ou des numéros de cartes de science ; vide : la séance du jour */
D4.sansRegarder=file=>{let l=(file||[]).map(x=>typeof x==='number'?sc(x):x&&x.k?{...x,a:x.a||x.k+':'+x.id}:x).filter(Boolean);if(!l.length)l=pile();if(!l.length)l=encorePile(5);apres=()=>setTimeout(()=>srOuvre(),0);ouvre(l,{or4:1})};
D4.sr={etat:()=>SR,avance:(ms,pas=50)=>{for(let i=0;i<ms;i+=pas)srAvance(Math.min(pas,ms-i))},clic:()=>srClic(),recule:()=>srRecule(),pause:()=>srPause(),sort:()=>srSort()};

/* ---------- Chemin, bascule Arabe (§2.8) ---------- */
const NCH=16,ECR4=2,luCh=()=>Object.keys(M().conn).length||0,chLu=n=>M().conn[n]||n===1&&M().lu;
const chFaits=()=>[1,2].filter(chLu).length;
const LV_BAN='Livre en cours d’écriture. Pas encore relu par un professeur d’arabe.';
const MAR=[['Un livre pour Zayd','Tes 400 premiers mots'],['Tes mots dans de vraies leçons','Des leçons faciles pour toi'],['400 à 5 000 mots',''],['5 000 à 12 000 mots','Avec, à côté, les mots modernes'],['12 000 à 20 000 mots','']];
D4.cheminArabe=el=>{const nv=M().niv,c=nv==='lecons'?2:1,f=chFaits();
 /* mêmes marches que la bascule Science */
 el.innerHTML=`<p class="ban4">${ic('ouvert')}<span>${LV_BAN}</span></p><ol class="mar4">${MAR.map(([t,s],i)=>{const n=i+1,loin=n>2,in4=`<i class="rd4 ${loin?'non':n===c?'cours':'ouverte'}" style="--p:${n===1?Math.max(f,M().pg?.6:0)/NCH*100:0}"><b>${n}</b></i><span class="mid"><b>${t}</b><span class="s">${[loin?'À venir':'',s,n===1?`${f} chapitre${f>1?'s':''} sur ${NCH}`:''].filter(Boolean).join(n===1?'</span><span class="s">':' · ')}</span></span>${loin?'':ic('right')}`;
 return `<li class="${loin?'non':n===c?'cours':''}">${n===1?`<a href="#zayd">${in4}</a>`:n===2?`<button data-act="b4faciles">${in4}</button>`:`<div>${in4}</div>`}</li>`}).join('')}</ol><button class="btn t" data-act="b4niv">${ic('oreille')}Trouver mon niveau</button><div class="ba3">${c===2?`<button class="btn" data-act="b4faciles">Voir mes leçons faciles</button>`:`<a class="btn" href="#zayd-1">${ic('book')}${M().pg||f?'Reprendre':'Lire'} · chapitre 1</a>`}</div>`};
ACT.b4faciles=()=>{S.q='';S.mat=null;S.filt={fa:true};S.exT=0;location.hash='#explorer'};
ACT.b4niv=()=>{location.hash='#arabe-niveau'};
/* « Ton arabe ? » : aussi la question du premier jour */
const CHX=D4.arabeChoix=[['zero','Je commence à zéro','Un livre pour Zayd'],['peu','Je lis un peu','Zayd, et tu passes ce que tu sais'],['lecons','Je comprends déjà des leçons','Des leçons faciles pour toi']];
D4.niveauArabe=v=>{M().niv=v};
SCR.arabe=a=>{
 if(a==='niveau')return{tabs:false,titre:'Ton arabe',cls:'deb3',html:`<div class="top"><button class="ib" data-act="back" aria-label="Retour">${ic('back')}</button></div><h1>Ton arabe&nbsp;?</h1><div class="ch3">${CHX.map(c=>`<button data-act="b4nivO" data-v="${c[0]}" class="${M().niv===c[0]?'on':''}"><b>${c[1]}</b><span>${c[2]}</span></button>`).join('')}</div><button class="btn t" data-act="b4est">${ic('oreille')}Je ne sais pas · 1 minute</button>`};
 if(a==='estimer')return estimer();
 return SCR.chemin('arabe')};
ACT.b4nivO=d=>{M().niv=d.v;if(d.v==='lecons'){ACT.b4faciles();return}location.hash='#zayd'};
/* estimer : 10 phrases, 1 minute. Maquette seulement. */
const PHE=[1,2,0,8,5,6,7,9,12,4];
ACT.b4est=()=>{M().es={i:0,ok:0};if(route().n==='arabe'&&route().a==='estimer')go('#arabe-estimer');else location.hash='#arabe-estimer'};
function estimer(){const e=M().es||(M().es={i:0,ok:0}),X=`<div class="k3a b4a"><button class="ib" data-act="back" aria-label="Quitter">${ic('x')}</button><div class="tr"><div class="dots" aria-hidden="true">${PHE.map((_,i)=>`<i class="${i===e.i?'cu':i<e.i?'on':''}"></i>`).join('')}</div><span class="s">${Math.min(e.i+1,PHE.length)} sur ${PHE.length}</span></div><span class="b4v48"></span></div>`;
 if(e.i<PHE.length){const l=SUB[PHE[e.i]];return{tabs:false,titre:'Trouver mon niveau',cls:'carte3 b4 b4est',html:X+`<div class="b4eq"><button class="ree3" data-act="b4ree" aria-label="Réécouter">${ic('son')}<span class="eq"><b></b><b></b><b></b><b></b></span></button><p class="phr3 ar">${l.w.map(w=>w[0]).join(' ')}</p><span class="tag ex">Exemple sans son : lis la phrase</span></div><div class="k3b"><div class="zh"><button class="btn q b4eg" data-act="b4rep" data-v="0">Pas compris</button><button class="btn q b4eg" data-act="b4rep" data-v="1">Compris</button></div></div>`}}
 const n=e.ok*300,zay=e.ok<7;return{tabs:false,titre:'Trouver mon niveau',cls:'b4est b4res',html:`<div class="top"><button class="ib" data-act="back" aria-label="Quitter">${ic('x')}</button></div><div class="b4re"><p class="s">${e.ok} phrase${e.ok>1?'s':''} comprise${e.ok>1?'s':''} sur ${PHE.length}</p><h1>${n?`Environ ${N3(n)} mots`:'Moins de 100 mots'}</h1><p class="t2">On te propose&nbsp;:</p><div class="b4pr">${zay?`<span class="b4cv" style="background-image:url(${LIM4['ch01-p01'].d})"></span><span class="mid"><b class="t1">Un livre pour Zayd</b><span class="s">Tes 400 premiers mots</span></span>`:`<i class="b4ic">${ic('play')}</i><span class="mid"><b class="t1">Tes mots dans de vraies leçons</b><span class="s">Des leçons faciles pour toi</span></span>`}</div><span class="tag ex">Exemple de calcul</span></div><div class="b4ba"><button class="btn" data-act="${zay?'b4zayd':'b4faciles'}">C’est parti</button><button class="btn t" data-act="b4autre">Choisir un autre livre</button></div>`}}
ACT.b4rep=d=>{const e=M().es;e.ok+=+d.v;e.i++;render(true)};
ACT.b4ree=(d,el)=>{const b=el.closest('.b4eq');b.dataset.st='joue';if(!window.__freeze)setTimeout(()=>b.dataset.st='',1800)};
ACT.b4zayd=()=>{M().niv='zero';go('#zayd')};
ACT.b4autre=()=>sheet(`<h2>Choisir un autre livre</h2><div class="list">${MAR.map(([t,s],i)=>i<2?`<button class="set" data-act="${i?'b4faciles':'b4zayd'}">${ic(i?'play':'book')}<span class="mid"><b class="t2">${t}</b><br><span class="s">${s}</span></span>${ic('right')}</button>`:`<div class="set b4gri">${ic('book')}<span class="mid"><b class="t2">${t}</b><br><span class="s">À venir</span></span></div>`).join('')}</div><button class="btn t" data-act="closeSheet">Fermer</button>`);

/* ---------- le livre : chapitres, lecteur, fin (§5) ---------- */
const CH=[[1,'أَيْنَ أَبِي؟'],[2,'مَنْ جَاءَ فِي اللَّيْلِ؟']];
SCR.zayd=a=>{if(a==='1')return lecteur4();if(a==='fin')return finCh();
 const peu=M().niv==='peu';return{tab:'chemin',titre:'Un livre pour Zayd',cls:'b4on',html:`<div class="top"><button class="ib" data-act="back" aria-label="Retour">${ic('back')}</button></div><div class="b4ti2"><span class="b4cv" style="background-image:url(${LIM4['ch01-p01'].d})"></span><span class="mid"><h1>Un livre pour Zayd</h1><p class="ar" lang="ar">${LIV4.livre.titre.ar}</p><p class="s">400 mots · 16 chapitres</p></span></div><p class="ban4">${ic('ouvert')}<span>${LV_BAN}</span></p>
 <div class="list b4chs">${CH.map(([n,t])=>{const f=chLu(n);return `<div class="set"><button class="set mid" data-act="${n===1?'b4lire':'b4ch2'}"><i class="rd4 ${f?'faite':n===1?'cours':'ouverte'}" style="--p:0"><b>${f?ic('check'):n}</b></i><span class="mid"><b class="ar" lang="ar">${t}</b><span class="s b4d">15 pages</span></span></button>${peu?`<button class="chip${M().conn[n]?' on':''}" data-act="b4conn" data-n="${n}">${M().conn[n]?ic('check'):''}Je connais déjà</button>`:ic('right')}</div>`}).join('')}<div class="set b4gri"><i class="rd4 non"><b>3</b></i><span class="mid"><b class="t2">Chapitres 3 à 16</b><span class="s b4d">À venir</span></span></div></div><div class="ba3"><a class="btn" href="#zayd-1">${ic('book')}${M().pg||chLu(1)?'Reprendre':'Lire'} · chapitre 1</a></div>`}};
ACT.b4lire=()=>{location.hash='#zayd-1'};
ACT.b4ch2=()=>toast('Exemple : seul le chapitre 1 s’ouvre dans la maquette.');
ACT.b4conn=d=>{if(M().conn[d.n])delete M().conn[d.n];else M().conn[d.n]=1;render()};
let B4={ph:-1,mot:0,lit:0,h:0};
const TA=[.86,1,1.22];
function lecteur4(){const m=M(),pg=PAGES[m.pg]||PAGES[0],son=m.son,nx=PAGES[m.pg+1];let h='';
 pg.images.forEach((im,i)=>{const I=LIM4[im.replace('.webp','')];h+=`<img class="b4im${im.includes('p01')?' arche':I.w<200?' puits':''}" src="${I.d}" width="${I.w}" height="${I.h}" alt="">`;
  pg.phrases.forEach((f,k)=>{if(f.image!==i)return;const t=marque4(f,'b4nw');h+=`<button class="b4fr${B4.ph===k?' on':''}" data-act="b4phr" data-i="${k}" lang="ar">${t.et?`<span class="b4et v-${f.qui}">${t.et}</span>`:''}<span class="b4tx">${t.ar}</span></button>`})});
 return{tabs:false,titre:'Un livre pour Zayd',cls:'b4z',html:`<div class="k3a b4a"><button class="ib" data-act="b4quit" aria-label="Quitter">${ic('x')}</button><div class="tr"><span class="s">Page ${pg.n} sur 15</span><div class="b4p15" aria-hidden="true">${Array.from({length:15},(_,i)=>`<i class="${i+1===pg.n?'cu':i+1<pg.n?'on':''}"></i>`).join('')}</div></div><button class="ib b4aa" data-act="b4aa" aria-label="Taille du texte">Aa</button></div>
 <div class="b4pa" id="b4pa" dir="rtl" style="--ta:${TA[m.ta]}"><p class="b4exl" dir="${L()==='ar'?'rtl':'ltr'}"><span class="tag ex">Exemple · 3 pages · texte pas encore validé</span></p>${h}</div>
 <div class="b4bz"><div class="b4bd" id="b4bd"${B4.ph<0?' hidden':''}>${B4.ph<0?'':bande4(pg)}</div>${son?`<button class="b4lp${B4.lit?' on':''}" data-act="b4lp">${ic(B4.lit?'pause':'play')}<span>${B4.lit?'Arrêter':'Lire la page'}</span></button>`:''}<button class="btn" data-act="b4suiv">${nx?'Page suivante':'Finir le chapitre'}</button></div>`}}
function bande4(pg){const f=pg.phrases[B4.ph];if(!f)return'';const n=f.nouveau,mt=B4.mot&&n;return `<div class="mid">${mt?`<b class="ar" lang="ar">${(n.champ==='ar'?f.ar:f.etiquette).slice(n.debut,n.fin)}</b>`:''}<p>${sensT(mt?n.sens:f.tr)}</p>${prov4()}</div><button class="ib" data-act="b4bx" aria-label="Fermer">${ic('x')}</button>`}
function phDom(garde){const pg=PAGES[M().pg];$$('.b4fr').forEach((e,i)=>e.classList.toggle('on',+e.dataset.i===B4.ph));const b=$('#b4bd');if(!b)return;b.hidden=B4.ph<0;b.innerHTML=B4.ph<0?'':bande4(pg);
 const e=$(`.b4fr[data-i="${B4.ph}"]`),p=$('#b4pa');if(e&&p){const r=e.getBoundingClientRect(),q=p.getBoundingClientRect();if(r.bottom>q.bottom-4)p.scrollTop+=r.bottom-q.bottom+12;else if(r.top<q.top)p.scrollTop-=q.top-r.top+12}}
const litStop=()=>{clearTimeout(B4.h);B4.lit=0;const b=$('.b4lp');if(b){b.classList.remove('on');b.innerHTML=ic('play')+'<span>Lire la page</span>'}};
const duree4=f=>(700+f.ar.length*75)*(M().lent?1.5:1);
ACT.b4phr=(d,el,e)=>{litStop();const i=+d.i,m=!!(e&&e.target.closest&&e.target.closest('.b4nw'));if(B4.ph===i&&!!B4.mot===m)B4.ph=-1;else{B4.ph=i;B4.mot=m}phDom();if(B4.ph>=0&&M().son){el.classList.add('dit');if(!window.__freeze)setTimeout(()=>el.classList.remove('dit'),duree4(PAGES[M().pg].phrases[i]))}};
ACT.b4bx=()=>{litStop();B4.ph=-1;phDom()};
/* « Lire la page » : les phrases s'enchaînent, un appui l'arrête */
ACT.b4lp=()=>{if(B4.lit){litStop();return}B4.lit=1;B4.mot=0;B4.ph=-1;const b=$('.b4lp');b.classList.add('on');b.innerHTML=ic('pause')+'<span>Arrêter</span>';const l=PAGES[M().pg].phrases,go4=i=>{if(!B4.lit)return;if(i>=l.length||route().n!=='zayd'){litStop();B4.ph=-1;phDom();return}B4.ph=i;phDom();if(!window.__freeze)B4.h=setTimeout(()=>go4(i+1),duree4(l[i]))};go4(0)};
ACT.b4quit=()=>{litStop();B4.ph=-1;ACT.back()};
const pageLue=()=>{for(const f of PAGES[M().pg].phrases)if(f.nouveau&&!M().lv[f.id])M().lv[f.id]={st:'neuf',n:0,j:jr()};D4.pageLue()};
function tourne(s){litStop();B4.ph=-1;const m=M();if(s>0){pageLue();if(!PAGES[m.pg+1]){m.lu=1;m.pg=0;go('#zayd-fin');return}m.pg++}else if(m.pg>0)m.pg--;else return;render(true);const p=$('#b4pa');if(p)p.scrollTop=0}
ACT.b4suiv=()=>tourne(1);
const feuA=()=>{const m=M();sheet(`<h2>Taille du texte</h2>${segB('b4ta',m.ta,[['0','Petit'],['1','Moyen'],['2','Grand']])}${m.son?`<h2 style="margin-top:1.25rem">Voix</h2>${segB('b4lent',m.lent,[['0','Naturelle'],['1','Lente']])}`:''}<div class="colle"><button class="btn q" data-act="closeSheet">Fermer</button></div>`)};
ACT.b4aa=()=>{litStop();feuA()};ACT.b4ta=d=>{M().ta=+d.v;render();feuA()};ACT.b4lent=d=>{M().lent=+d.v;feuA()};
/* tourner du doigt : vers la droite pour avancer, comme un livre arabe */
{let G=null;addEventListener('touchstart',e=>{G=null;const p=e.target.closest&&e.target.closest('.b4pa');if(p&&!ouvert()&&e.touches.length===1)G={x:e.touches[0].clientX,y:e.touches[0].clientY,dx:0,dy:0}},{passive:true});
 addEventListener('touchmove',e=>{if(G){G.dx=e.touches[0].clientX-G.x;G.dy=e.touches[0].clientY-G.y}},{passive:true});
 addEventListener('touchend',()=>{const g=G;G=null;if(g&&Math.abs(g.dx)>60&&Math.abs(g.dx)>Math.abs(g.dy)*1.6)tourne(g.dx>0?1:-1)})}
const lvPretes=()=>LVC.filter(c=>M().lv[c.id]).sort((a,b)=>cmp([a.p,a.n],[b.p,b.n]));
function finCh(){const n=lvPretes().length||LVC.length;return{tabs:false,titre:'Chapitre 1 lu',cls:'fin3 b4fc',html:`<div class="cf3"><span class="b4cv gr" style="background-image:url(${LIM4['ch01-p01'].d})"></span><h1>Chapitre 1 lu</h1><p class="t2">33 nouveautés</p><span class="tag ex">Exemple : ${nCartes(n)} dans la maquette</span></div><div class="bas"><button class="btn" data-act="b4hist">${ic('cards')}Faire les cartes\u00a0· ${minutes(n)}\u00a0min</button><button class="btn t" data-act="b4zayd2">Plus tard</button></div>`}}
ACT.b4hist=()=>{let l=lvPretes();if(!l.length)l=LVC;ouvre(l.map(c=>lv(c.id)),{retour:'#zayd'})};
ACT.b4zayd2=()=>go('#zayd');

/* ---------- après chaque rendu ---------- */
D4.defile=()=>{const h=$('.b4 .k3h');if(!h)return;const n=h.querySelector('.defile4'),oui=document.documentElement.classList.contains('xxl')&&h.scrollHeight-h.scrollTop>h.clientHeight+8;if(oui&&!n){h.insertAdjacentHTML('beforeend',`<span class="defile4">${ic('down')}Fais défiler</span>`)}else if(!oui&&n)n.remove()};
document.addEventListener('scroll',e=>{if(e.target.classList&&e.target.classList.contains('k3h'))D4.defile()},true);
{const f0=ACT.flip;ACT.flip=(...x)=>{f0(...x);D4.defile()}}
{const r0=render;render=function(a){r0(a);habille();D4.defile();if(SR&&route().n!=='cartes')srFerme();if(route().n!=='zayd'&&B4.ph>=0){litStop();B4.ph=-1}}}

/* ---------- essais, et « Vrai ou maquette » ---------- */
function base4(et,cartes={}){essaiBase();if(et)D4.mettreEtape(et);M().sc=cop(cartes)}
/* chaque essai part avec deux cartes de science déjà sues, à revoir ce soir */
const SC0={11:{st:'keep',n:1,vu:1,j:1},1:{st:'keep',n:1,vu:1,j:2}};
{const b0=essaiBase;essaiBase=function(){b0();M().sc=cop(SC0)};const s0=ACT.seed;ACT.seed=()=>{s0();M().sc=cop(SC0);J().fil=null;render()}}
const scLg=(fr,ar)=>L()==='ar'?ar:fr;
const ES={
 b4e1:['book','Carte : science',()=>{base4(3);ouvre((L()==='ar'?[8,12]:[2,3,1]).map(sc))}],
 b4e2:['text','Science, réponse longue',()=>{base4(L()==='ar'?10:7);ouvre((L()==='ar'?[12,8]:[6,7]).map(sc))}],
 b4e3:['book','Carte du livre',()=>{base4(null,SC0);for(const c of LVC)M().lv[c.id]={st:'neuf',n:0,j:jr()};ouvre(LVC.map(c=>lv(c.id)))}],
 b4e4:['down','Image en bas',()=>{base4(null,SC0);M().im=0;vers('#cartes')}],
 b4e5:['palette','Mot nouveau : souligné jaune',()=>{base4(null,SC0);M().st='s';M().co='jaune';M().ou='pm';vers('#cartes')}],
 b4e6:['quest','Trois questions après la leçon',()=>{base4(3,SC0);if(L()==='ar')M().cas='q3';S.done.f3n7=1;garde=false;apres=()=>{P.pos=1;P.ended=true;P.playing=false;render()};vers('#lecteur-f3n7')}],
 b4e7:['cards','Choisir quoi mémoriser',()=>{base4(5,SC0);apres=()=>ACT.b4ch();if(location.hash==='#mots')render();else location.hash='#mots'}],
 b4e8:['oeilbarre','Sans regarder : première fois',()=>{base4(null,SC0);M().srVu=0;D4.sansRegarder()}],
 b4e9:['oeilbarre','Sans regarder : séance',()=>{base4(3,SC0);M().srVu=1;D4.sansRegarder(['اَلْيَوْمَ','جَدِيدًا',...(L()==='fr'?[sc(1)]:[]),'هٰذَا','مُهِمٌّ'])}],
 b4e10:['son','Sans regarder : son coupé',()=>{base4(null,SC0);M().srVu=1;M().cas='muet';D4.sansRegarder()}],
 b4e11:['oeilbarre','Sans regarder : voix absente',()=>{base4(null,SC0);M().cas='voix';D4.sansRegarder()}],
 b4e12:['book','Livre : sans son',()=>{base4(null,SC0);M().pg=1;vers('#zayd-1')}],
 b4e13:['son','Livre : avec son',()=>{base4(null,SC0);M().pg=1;M().son=1;vers('#zayd-1')}],
 b4e14:['leaf','Arabe : je commence',()=>{base4(null,SC0);vers('#chemin-arabe')}],
 b4e15:['check','Arabe : je comprends déjà',()=>{base4(null,SC0);M().niv='lecons';vers('#chemin-arabe')}],
 b4e16:['oreille','Estimer mon arabe',()=>{base4(null,SC0);M().es={i:0,ok:0};vers('#arabe-estimer')}]};
for(const k in ES)ACT[k]=()=>{closeSheet(true);if(L()==='en'&&['b4e1','b4e2','b4e6'].includes(k)){base4(3);vers('#mots');toast('Cartes de science : en français et en arabe pour l’instant.');return}ES[k][2]()};
const GR={b4e8:'Sans regarder',b4e9:'Sans regarder',b4e10:'Sans regarder',b4e11:'Sans regarder',b4e12:'Livre d’arabe',b4e13:'Livre d’arabe',b4e14:'Livre d’arabe',b4e15:'Livre d’arabe',b4e16:'Livre d’arabe'};
for(const k in ES)D4.essais.push({g:GR[k]||'Cartes',id:k,i:ES[k][0],titre:ES[k][1].replace(/^(Carte|Sans regarder|Livre|Arabe) : (.)/,(m,a,b)=>k==='b4e1'?m:b.toUpperCase()),jouer:()=>ACT[k]()});
const nouv=(id,titre,groupe,note,k)=>D4.nouveautes.push({id,titre,groupe,note,ouvrir:()=>ACT[k]()});
nouv('carte-image','Image en haut ou en bas','vrai','','b4nvImg');
nouv('mot-nouveau','Mot nouveau coloré ou souligné','vrai','Cinq couleurs','b4nvMot');
nouv('ordre','Cartes dans l’ordre de la leçon','vrai','Jamais au hasard','b4nvOrd');
nouv('sans-regarder','Sans regarder','vrai','À essayer sur le téléphone','b4e9');
nouv('carte-science','Cartes de science','travail','Il faut des textes autorisés et validés','b4e1');
nouv('choisir','Choisir quoi mémoriser','travail','Il faut des cartes validées','b4e7');
nouv('trois-questions','Trois questions après la leçon','travail','Il faut des cartes validées','b4e6');
nouv('livre','Un livre pour Zayd','travail','Il faut le texte validé et le français','b4e12');
nouv('cartes-histoire','Cartes de l’histoire','travail','Il faut le livre validé','b4e3');
nouv('livre-son','Lire la page, voix lente','maquette','Aucun son n’existe encore','b4e13');
nouv('livres-suite','Livres de 400 à 20 000 mots','maquette','Pas encore écrits','b4e14');
nouv('estimer','Estimer mon arabe','maquette','Il faut des phrases enregistrées','b4e16');
const surMots=f=>{closeSheet(true);base4(null,SC0);apres=f;if(location.hash==='#mots')render();else location.hash='#mots'};
ACT.b4nvMot=()=>surMots(()=>ACT.b4nv());
const feuIm=()=>{const v5=V('v5'),m=M();sheet(`<h2>Image</h2><div class="b4te b4 ${m.im?'':'b4bas'}" aria-hidden="true"><span class="b4ti${v5.ni?' ni':''}" style="background-image:url(${IMG.v5[0]})">${nmc(v5)}</span><p class="mot3 ar"><span>${SUB[0].w[1][0]}</span></p></div>${segB('b4im2',m.im,[['1','En haut'],['0','En bas']])}<div class="colle"><button class="btn" data-act="closeSheet">Fermer</button></div>`)};
ACT.b4im2=d=>{M().im=+d.v;render();feuIm()};
ACT.b4nvImg=()=>surMots(feuIm);
ACT.b4nvOrd=()=>surMots(()=>{const l=pile().filter(x=>typeof x==='string').concat(nouveaux()).filter((x,i,a)=>a.indexOf(x)===i).slice(0,8),v=V(vuesSrc()[0]);
 sheet(`<h2>L’ordre des cartes</h2><p class="t2">Une même leçon reste ensemble, dans son ordre. Jamais au hasard.</p><ol class="ord4">${l.map(a=>`<li><span class="ar" lang="ar">${a}</span></li>`).join('')}</ol>${v?`<p class="s">Leçon : ${esc(v.fr)} <span class="tag ex">Exemple</span></p>`:''}<button class="btn q" data-act="closeSheet" style="margin-top:.75rem">Fermer</button>`)});
})();
