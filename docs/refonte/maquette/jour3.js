/* ===== Maquette 3, partie A : cartes, mots par jour, son, fil d'aujourd'hui, événement, calendrier, badge, lecteur, mise à jour =====
   Inséré par build.py juste avant le démarrage. Son état est dans S.j, pour ne pas toucher à celui d'app.js. */
Object.assign(ICONS,{
 annuler:'<path d="M8.500 5L4 9.500 8.500 14M4.500 9.500H14a5.500 5.500 0 0 1 0 11h-3"/>',
 oreille:'<path d="M7 9.500a5.500 5.500 0 0 1 11 0c0 3.500-3 4.200-3.500 7-.3 2-1.500 3.500-3.500 3.500-1.800 0-3-1.200-3-3M10 10a2.500 2.500 0 0 1 5 0c0 1.500-1.500 1.800-1.500 3.200"/>',
 globe:'<circle cx="12" cy="12" r="8.500"/><path d="M3.500 12h17M12 3.500c2.500 2.500 3.500 5.500 3.500 8.500s-1 6-3.500 8.500c-2.500-2.500-3.500-5.500-3.500-8.500s1-6 3.500-8.500"/>',
 cc:'<rect x="3" y="5.500" width="18" height="13" rx="3"/><path d="M7 11h4M14 11h3M7 14.500h7M17 14.500h.01"/>',
 drapeau:'<path d="M6 21V4M6 5h11l-2.500 4L17 13H6"/>',
 moins:'<path d="M6 12h12"/>',plus:'<path d="M12 6v12M6 12h12"/>',
 bouclier:'<path d="M12 3.500l7 2.500v5.500c0 4.500-3 7.500-7 9-4-1.500-7-4.500-7-9V6z"/>'});
/* première ouverture : la langue du navigateur (les essais figés restent en français, sauf window.__nav) */
function navLg(){if(window.__freeze&&!window.__nav)return 'fr';const l=String(navigator.languages&&navigator.languages[0]||navigator.language||'fr').slice(0,2).toLowerCase();return l==='ar'||l==='fr'?l:'en'}
function J(){return S.j||(S.j={T:15,petit:null,complet:null,fil:null,fete:null,conn:0,niv:{},non:{},q:0,sa:1,sf:1,rap:null,cas:null,maj:null,majVu:0,prop:null,aideL:0,veille:{},lg:navLg(),mois:0,soir:0})}
const N3=n=>String(n).replace(/\B(?=(\d{3})+$)/g,' ');
const LET=()=>({fr:'LMMJVSD',en:'MTWTFSS',ar:'نثرخجسح'})[J().lg];
const ouvert=()=>!$('#sheet').hidden;

/* ---------- mots : ordre, mots écartés, piles ---------- */
const NONV=new Set(['وَالطَّالِبُ']); /* exemple d'un mot sans sens vérifié : jamais pris tout seul */
let ORD3=null;
/* un mot nouveau par phrase d'abord, plutôt que toute la première phrase */
function nouveaux(){if(!ORD3){ORD3=[];for(const k of[1,0,2,3,4])for(const l of[...SUB.slice(1),SUB[0]]){const w=l.w[k];if(w&&!ORD3.includes(w[0])&&!NONV.has(w[0]))ORD3.push(w[0])}}
 return ORD3.filter(a=>!S.words[a]&&!J().non[a])}
const resteNv=()=>Math.max(0,S.nvMax-nvFaits());
/* le nombre de mots du jour : calculé ici et nulle part ailleurs. Le fil, l'onglet Mots, la séance et la fin le lisent tous. */
const premier=()=>!S.jr.some(e=>e.o<0);
function cibleMots(petit=estPetit()){const f=cartesFaites(),d=dueW().length,avant=d+f-Math.min(f,nvFaits()),nv=avant>=10&&S.nvMax<=15?0:Math.min(nouveaux().length,resteNv()),n=f+d+nv;
 return Math.min(n,petit||premier()&&!J().nbC||J().T===5&&S.nvMax<=5?5:n)}
/* les mots qui restent aujourd'hui : d'abord à revoir, puis nouveaux. Une séance les prend tous ; la barre marque un repère tous les 10. */
function pile(){const p=filPas('m'),k=Math.max(0,(p?p.n:cibleMots())-cartesFaites()),d=dueW().map(x=>x[0]).slice(0,k);return[...d,...nouveaux().slice(0,Math.max(0,Math.min(k-d.length,resteNv())))]}
const cartesFaites=()=>S.jr.filter(e=>e.o===0&&e.t==='w').reduce((a,e)=>a+e.id,0)+(CS&&!CS.note?CS.fait:0);
const nbMots=()=>J().conn+Object.keys(S.words).length;
const nbConnus=()=>J().conn+Object.values(S.words).filter(x=>x.st==='known').length;

/* ---------- difficulté : part de mots connus. Valeurs d'exemple : la maquette n'a pas les textes. ---------- */
const PART={v5:[97,6],v7:[96,9],v6:[87,8],v9:[95,5],v8:[91,7],v10:[72,11],v13:[78,9]}, NUIT=['v5','v6','v7','v8','v9','v10'];
const nbTexte=v=>Math.round(v.d*1.9/10)*10;
function part(v){if(!v||!v.st||!PART[v.id]||nbTexte(v)<150||nbConnus()<300)return null;
 return S.done[v.id]||S.pos[v.id]||NUIT.includes(v.id)?PART[v.id][0]:null}
/* vert dès 90 % (l'exemple d'Abdullah), orange de 75 à 89, rouge doux en dessous */
const ton=p=>p>=90?'ve':p>=75?'or':'ro';
/* demande 14 : dans l'appli, toute leçon aura son texte. Ici les sous-titres sont un exemple ; seule la vidéo de l'essai « Vidéo sans texte » n'en a pas. */
const SANSTX='v18',aTexte=v=>!!v&&v.k!=='r'&&v.id!==SANSTX;
const badgeEn=(v,p)=>`<span class="bg3 ${ton(p)}" data-badge="${v.id}" role="button" aria-label="${p} % de mots connus"><i></i>${p} %</span>`;
function badge(v){const p=part(v);return p==null?'':badgeEn(v,p)}
function facil(v){const p=part(v);return p==null?0:p>=90?8:p>=75?4:-50}
function badgeSheet(v){const p=part(v),n=nbTexte(v);sheet(`<div class="bgs"><span class="bg3 gr ${ton(p)}"><i></i>${p} %</span><h2>${p>=90?'Facile pour toi':p>=75?'Avec les sous-titres':'Avec la traduction'}</h2><p>${p} % des mots de cette leçon sont dans tes mots connus.</p><p class="s">Compté sur ${N3(n)} mots. ${PART[v.id][1]} % n’ont pas été reconnus et ne comptent pas.</p><span class="tag ex">Exemple</span></div><button class="btn q" data-act="closeSheet">Fermer</button>`)}
document.addEventListener('click',e=>{const b=e.target.closest('[data-badge]');if(!b)return;e.preventDefault();e.stopImmediatePropagation();badgeSheet(V(b.dataset.badge))},true);

/* ---------- la carte : une seule grille, devant et derrière ---------- */
/* exemple de phrase longue, faite avec les mots des autres phrases */
const LONG={long:1,fr:'Aujourd’hui, nous lisons un nouveau chapitre et nous écrivons la leçon dans le cahier ; le maître explique et l’élève écoute.',
 t:['اَلْيَوْمَ','نَقْرَأُ','بَابًا','جَدِيدًا،','وَنَكْتُبُ','الدَّرْسَ','فِي','الدَّفْتَرِ،','وَالْمُعَلِّمُ','يَشْرَحُ','وَالطَّالِبُ','يَسْمَعُ.'],q:['جَدِيدًا','الدَّرْسَ','يَسْمَعُ','اَلْيَوْمَ','يَشْرَحُ']};
const nu=w=>w.replace(/[،.؛]/g,'');
/* au plus 9 mots autour du mot, coupés à la ponctuation si possible */
function coupe(t,a){const i=t.findIndex(w=>nu(w)===a);if(t.length<=9||i<0)return{t,i,g:false,d:false};
 const fin=j=>/[،.؛]/.test(t[j]);let s=i,e=i;while(s>0&&!fin(s-1))s--;while(e<t.length-1&&!fin(e))e++;
 if(e-s+1>9){s=Math.max(s,i-4);e=Math.min(e,s+8);if(i>e)e=i}
 for(let ok=true;ok;){ok=false;let k=s-1;if(s>0){while(k>0&&!fin(k-1))k--;if(e-k+1<=9){s=k;ok=true;continue}}k=e+1;if(e<t.length-1){while(k<t.length-1&&!fin(k))k++;if(k-s+1<=9){e=k;ok=true}}}
 return{t:t.slice(s,e+1),i:i-s,g:s>0,d:e<t.length-1}}
const K3=()=>{const it=CS.q[CS.i],a=it.a,cs=J().cas,faux=S.faux[a]!=null,ex=cs==='longue'?LONG:PH(a),x=mot(a);
 return{it,a,x,ex,faux,seul:!ex||faux||cs==='seul',vid:CS.vl&&CS.vl.includes(a)?CS.lecon:leconDe(a),ph:cs==='sonseul'?0:S.cv.ph,im:S.cv.im,son:S.cv.son&&!faux,cas:cas(),ar:J().lg==='ar'}};
/* langue du sens : celle de l'interface ; en arabe, celle choisie dans la feuille des cartes, car aucun sens arabe n'existe dans les données */
const lgSens=()=>J().lg==='ar'?J().se||'fr':J().lg;
const sens=t=>{const L=lgSens();return L==='fr'||!t?t:D3[L][cle(t)]||t};
const seT=t=>J().lg==='ar'?`<bdi lang="${lgSens()}" dir="ltr">${esc(sens(t))}</bdi>`:esc(tx(t));
function sensHtml(k){const {a,x,ar}=k,b=x.b&&x.b!==a;
 return `<span class="m">${seT(x.fr)}</span>${b?ar?`<span class="v">أصل الكلمة: <span class="ar">${x.b}</span></span>`:`<span class="v">vient de <span class="ar">${x.b}</span>${meme(x.fr,x.bf)?'':' · '+esc(tx(x.bf))}</span>`:''}`}
/* C et E : le vrai texte est déjà là devant, invisible. La place est donc la même par construction. */
const zC=k=>`<span class="ret3">${sensHtml(k)}</span>`;
const zD=k=>{if(k.seul)return '';const c=coupe(k.ex.t||k.ex.w.map(w=>w[0]),k.a),long=c.g||c.d,ecrit=k.ph||!k.son||k.cas==='rien';
 return `<p class="phr3 ar${ecrit?'':' tu'}"${long?' data-act="entiere"':''}>${c.g?'… ':''}${c.t.map((w,i)=>i===c.i?`<span class="nw3" data-z="nw">${w}</span>`:w).join(' ')}${c.d?' …':''}</p>${ecrit?'':`<p class="eco3">${ic('oreille')}Écoute</p>`}`};
const zE=k=>k.seul?(k.faux?'<span class="ret3 s">Phrase mise de côté</span>':''):`<span class="ret3 trd3">${seT(k.ex.fr)}</span>`;
const zF=k=>{const v=V(k.vid),im=k.im&&v?(J().cas==='sansim'?`<span class="im3 vide" data-z="im">${ic('book')}</span>`:`<button class="im3 cimg${v.ni?' ni':''}" data-z="im" data-act="${k.son&&k.cas!=='rien'?'reecoute':'flip'}" tabindex="-1" aria-label="Image de la leçon" style="background-image:url(${IMG[v.id][0]})">${nmc(v)}</button>`):'';
 if(!k.son)return im;
 if(k.cas==='rien')return im+`<div class="so3 non" id="son" data-st=""><span class="ree3" data-z="ree">${ic('nuageoff')}</span><span class="l3">Le son arrive au prochain <span style="white-space:nowrap">Wi-Fi.</span></span></div>`;
 return im+`<div class="so3" id="son" data-st="${SN.st}"><button class="ree3${k.cas==='net'?' net':''}" data-z="ree" data-act="reecoute" aria-label="Réécouter">${ic('son')}<span class="eq"><b></b><b></b><b></b><b></b></span></button><span class="l3" id="snl">${labSon()}</span></div><div class="bo3"><button class="${SN.boucle?'on':''}" data-z="bou" data-act="boucle" aria-pressed="${!!SN.boucle}" aria-label="En boucle">${ic('boucle')}</button><span class="l3">En boucle</span></div>`};
const zH=()=>CS.flip?`<button class="btn q" data-act="grade" data-g="0">À revoir</button><button class="btn" data-act="grade" data-g="1">Je sais</button>`:`<button class="btn" data-act="flip">Voir le sens</button>`;
const zI=k=>CS.flip?(k.seul?'<span></span>':'<button data-act="faux">La phrase est fausse</button>')+(S.off&&S.dl[k.vid]!==100?`<span class="gris">${ic('nuageoff')}Voir dans la leçon</span>`:k.vid?`<button data-act="voirL" data-id="${k.vid}">Voir dans la leçon</button>`:'<span></span>'):'';
const labSon=()=>SN.st==='silence'?'Répète'+(SN.boucle?' · '+(SN.tour+1)+'/10':''):SN.st==='joue'?'Écoute'+(SN.boucle?' · '+(SN.tour+1)+'/10':''):'Réécouter';
function sonDom(){const e=$('#son');if(!e)return;e.dataset.st=SN.st;const l=$('#snl');if(l)l.textContent=labSon();$$('.cimg').forEach(x=>x.classList.toggle('lit',SN.st==='joue'))}
const barre=()=>{const n=CS.n,cour=CS.q[CS.i].bis?CS.q.findIndex(x=>x.a===CS.q[CS.i].a):CS.i;
 return n<=10?`<div class="dots" aria-hidden="true">${Array.from({length:n},(_,i)=>`<i class="${i===cour?'cu':i<CS.fait?'on':''}"></i>`).join('')}</div>`
 :`<div class="lg3" aria-hidden="true"><b style="width:${CS.fait/n*100}%"></b>${Array.from({length:Math.floor((n-1)/10)},(_,i)=>`<i style="left:${(i+1)*10/n*100}%"></i>`).join('')}</div>`};
const semaine=(cls,g)=>`<div class="week ${cls||''}"${g?' aria-hidden="true"':' aria-label="Ta semaine"'}>${weekOffs().map((o,i)=>`<span class="${o===0?'td ':''}${o===0?(filFini()?'dn':dayDone(0)?'mi':''):dayDone(o)?'dn':''}"><i></i>${LET()[i]}</span>`).join('')}</div>`;
/* ce qui manque encore au pas « mots » du jour */
function resteCartes(){return filPas('m')?pile().length:0}
SCR.cartes=lec=>{const L=lec&&V(lec);
 if(!CS||(CS.lecon||'')!==(L?L.id:'')){let l;if(J().cas==='longue')CS=seance(LONG.q);
  else if(L){const nl=motsLecon(L);l=[...nl,...dueW().map(x=>x[0]).filter(a=>!nl.includes(a))].slice(0,10);CS=seance(l.length?l:encorePile(5),L.id);if(nl.length)CS.vl=nl}
  else{l=pile();CS=seance(l.length?l:encorePile(5))}SN={st:'',n:0,tour:0};CS.auto=true}
 if(!CS.q[CS.i]){finCS();const r=resteCartes(),plus=encorePile(5),nn=CS.nv.length,p=filPas('m');
  return{tabs:false,cls:'carte',titre:'C’est fait',html:`<div class="cfin">${semaine('grand',1)}<h1>C’est fait.</h1><p class="t2 s">${CS.n} mot${CS.n>1?'s':''}${CS.lib?' relu'+(CS.n>1?'s':''):''}${nn&&nn<CS.n?' · '+nn+' nouveau'+(nn>1?'x':''):''}</p>${nn?`<div class="mpu">${CS.nv.slice(0,10).map(x=>`<span class="ar">${x}</span>`).join('')}</div>`:''}${r?`<p class="s">Aujourd’hui : ${Math.min(p.n,cartesFaites())} sur ${p.n} mots</p>`:''}</div><div class="bas">${r?`<button class="btn" data-act="encore">Encore ${r}</button><button class="btn t" data-act="finCards">Terminer</button>`:`<button class="btn" data-act="finCards">Terminer</button><button class="btn t" data-act="encore">Encore ${plus.length}</button>`}</div>`}}
 const k=K3(),{it,a}=k;const aide=k.son&&k.cas!=='rien'&&!J().aideL&&CS.i<3;if(CS.i>2)J().aideL=1;
 const h=`<div class="k3a"><button class="ib" data-z="x" data-act="closeCards" aria-label="Quitter">${ic('x')}</button><div class="tr" data-z="tr">${barre()}<span class="s">${it.bis?'Encore une fois':(CS.i+1)+' sur '+CS.n+(it.lib?' · relecture':'')}<span class="xp"> · </span><span class="exm">${k.son&&k.cas!=='rien'?'exemple sans son':'exemple'}</span></span></div><button class="ib" data-z="an" data-act="annule3" aria-label="Annuler la dernière réponse"${CS.av?'':' disabled'}>${ic('annuler')}</button><button class="ib" data-z="re" data-act="carteRegl" aria-label="Ce que montre la carte">${ic('gear')}</button></div>
 <div class="k3h${CS.flip?' dos':''}" data-act="flip" data-z="haut"><p class="mot3 ar" data-z="mot"><span>${a}</span></p><div class="zc" data-z="c">${zC(k)}</div><div class="zd" data-z="d">${zD(k)}</div><div class="ze" data-z="e">${zE(k)}</div></div>
 <div class="k3b" data-z="bas"><p class="ex3" data-z="ex">${aide?'<span class="aid">Reste appuyé pour écouter lentement.</span>':''}</p>${k.im||k.son?`<div class="zf${k.im?'':' si'}${k.son?'':' ss'}" data-z="f">${zF(k)}</div>`:''}<div class="zh" data-z="h">${zH()}</div><div class="zi" data-z="i">${zI(k)}</div></div>`;
 return{html:h,tabs:false,titre:'Cartes',cls:'carte3'}};
/* retourner : seuls C, E, H et I changent. Le reste n'est même pas redessiné. */
ACT.flip=()=>{if(!CS||CS.flip||!CS.q[CS.i]||route().n!=='cartes')return;CS.flip=true;const k=K3(),h=$('.k3h');if(!h){render();return}
 h.classList.add('dos');$('.zh').innerHTML=zH();$('.zi').innerHTML=zI(k)};
ACT.entiere=()=>{const k=K3();if(!CS.flip){ACT.flip();return}sheet(`<p class="ar ent3">${(k.ex.t||k.ex.w.map(w=>w[0])).map(w=>nu(w)===k.a?`<span class="nw3">${w}</span>`:w).join(' ')}</p><p class="trd" style="margin:.75rem 0 1rem">${seT(k.ex.fr)}</p><button class="btn q" data-act="closeSheet">Fermer</button>`)};
const grade0=ACT.grade;
ACT.grade=(d,...r)=>{const it=CS&&CS.q[CS.i];if(!it||!CS.flip)return;const cp=x=>x==null?x:JSON.parse(JSON.stringify(x)),av={a:it.a,w:cp(S.words[it.a]),nv:cp(S.nv),q:cp(CS.q),i:CS.i,fait:CS.fait,l:CS.nv.slice()};CS.av=av;grade0(d,...r)};
ACT.annule3=()=>{const v=CS&&CS.av;if(!v)return;stopSon();if(v.w)S.words[v.a]=v.w;else delete S.words[v.a];S.nv=v.nv;Object.assign(CS,{q:v.q,i:v.i,fait:v.fait,nv:v.l,flip:true,av:null,auto:false});render()};
ACT.encore=()=>{const r=resteCartes(),l=r?pile():encorePile(5);finCS();CS=seance(l);CS.auto=true;if(route().n==='cartes'&&!route().a)render(true);else{garde=true;if(route().n==='cartes')go('#cartes');else location.hash='#cartes'}};
ACT.finCards=()=>{const de=H[H.length-2];finCS();CS=null;location.hash=filFini()&&J().fete!==jourCle()?'#fini':de==='#mots'?'#mots':'#aujourdhui'};
ACT.reecoute=()=>{if(lentFait){lentFait=false;return}if(SN.st&&SN.boucle){stopSon();boucDom();return}jouer()};
/* « En boucle » ne montre plus de message : la carte ne doit pas bouger */
ACT.boucle=()=>{if(SN.boucle){stopSon();boucDom();return}SN.boucle=true;jouer();boucDom();sonDom()};
/* appui long sur Réécouter : une écoute lente */
let lentT=0,lentFait=false;
const lentUne=()=>{const o=S.lent;S.lent=true;jouer();S.lent=o;const l=$('#snl');if(l)l.textContent='Écoute lente'};
document.addEventListener('pointerdown',e=>{if(!e.target.closest('button.ree3'))return;lentFait=false;clearTimeout(lentT);lentT=setTimeout(()=>{lentFait=true;J().aideL=1;lentUne()},450)});
for(const t of['pointerup','pointercancel'])document.addEventListener(t,()=>{clearTimeout(lentT);setTimeout(()=>lentFait=false,60)});
document.addEventListener('contextmenu',e=>{if(e.target.closest('.ree3'))e.preventDefault()});
function carteSheet(){const c=S.cv,b=(k,t)=>`<button class="set${c[k]?' on':''}" data-act="cv" data-k="${k}"><span class="mid"><b class="t2">${t}</b></span><span class="sw"></span></button>`,sg=(act,cur,l)=>`<div class="seg">${l.map(o=>`<button class="${cur===o[0]?'on':''}" data-act="${act}" data-v="${o[0]}">${o[1]}</button>`).join('')}</div>`;
 sheet(`<h2>Ce que montre la carte</h2><div class="list">${b('im','Image')}${b('son','Son')}${b('ph','Phrase écrite')}${b('auto','Son au départ')}</div>${J().lg==='ar'?`<h2 style="margin-top:1rem">Sens en :</h2>${sg('sensL',lgSens(),[['fr','Français'],['en','English']])}`:''}<h2 style="margin-top:1rem">Vitesse du son</h2>${sg('vit',S.lent?'1':'0',[['0','Normale'],['1','Lente']])}<h2 style="margin-top:1rem"><span class="tag ex">Essai de la maquette</span></h2>${sg('cas',S.son,[['tel','Son prêt'],['net','Son en route'],['rien','Pas de son']])}<div class="colle"><button class="btn" data-act="closeSheet">Fermer</button></div>`)}
ACT.sensL=d=>{J().se=d.v;render();carteSheet()};
ACT.vit=d=>{S.lent=d.v==='1';render();carteSheet()};
/* gestes : glisser vers un bouton fait pareil que le bouton */
let G3=null;
addEventListener('touchstart',e=>{G3=null;const el=e.target.closest&&e.target.closest('.k3h');if(!el||ouvert()||e.touches.length>1)return;G3={el,x:e.touches[0].clientX,y:e.touches[0].clientY,dx:0,dy:0}},{passive:true});
addEventListener('touchmove',e=>{if(!G3)return;G3.dx=e.touches[0].clientX-G3.x;G3.dy=e.touches[0].clientY-G3.y;const h=CS&&CS.flip&&Math.abs(G3.dx)>12&&Math.abs(G3.dx)>Math.abs(G3.dy)*1.5;G3.el.style.transform=h?`translateX(${G3.dx}px)`:''},{passive:true});
addEventListener('touchend',()=>{if(!G3)return;const g=G3;G3=null;g.el.style.transform='';if(CS&&CS.flip&&Math.abs(g.dx)>70&&Math.abs(g.dx)>Math.abs(g.dy)*1.5)ACT.grade({g:(g.dx>0)!==(J().lg==='ar')?1:0});else if(CS&&!CS.flip&&g.dy<-60&&Math.abs(g.dy)>Math.abs(g.dx)*1.5&&g.el.scrollHeight<=g.el.clientHeight+1)ACT.flip()});

/* ---------- le fil d'aujourd'hui : composé une fois, figé pour la journée ---------- */
const court3=v=>v.b?`Leçon ${v.n} de ${LIV[v.b].fr}`:v.fr;
const dispo=v=>!S.off||S.dl[v.id]===100;
/* la matière qu'il aime : la première compte le plus */
const gouts=()=>{const o={};interets().forEach((m,i)=>o[m]=i===0?(S.interet===m?80:40):i===1?25:10);return o};
const reste=v=>v.d*(1-(S.pos[v.id]||0))/60;
const filJr=()=>{const f=J().fil;return f&&f.k===jourCle()?f:null};
const filPas=t=>{const f=filJr();return f?f.pas.find(p=>p.t===t):null};
const estPetit=()=>J().petit===jourCle()||revient()&&J().complet!==jourCle();
function revient(){const o=S.jr.map(e=>e.o).filter(o=>o<0);return o.length>0&&Math.max(...o)<=-3}
function pasFait(p){if(p.t==='z')return S.jr.some(e=>e.o===0&&e.t==='p');if(p.t==='m')return cartesFaites()>=p.n||cartesFaites()>0&&!pile().length;return !!S.done[p.id]||(S.pos[p.id]||0)>=Math.min(.98,p.cible||.98)}
const pasMin=p=>p.t==='m'?minutes(Math.max(1,p.n-cartesFaites())):Math.max(1,Math.round(pasFait(p)||p.t==='z'?p.min:p.cible?(p.cible-(S.pos[p.id]||0))*V(p.id).d/60:reste(V(p.id))));
const filFini=()=>{const f=filJr();return !!f&&f.pas.length>0&&f.pas.every(pasFait)};
/* le long : le livre suivi, puis la leçon entamée, puis une leçon de sa matière */
function choixLong(T){const ok=v=>aTexte(v)&&!vu(v)&&v.k!=='r'&&!(S.plan[v.id]&&S.plan[v.id].d>0);
 const e=V(S.last);if(ok(e)&&entame(e)&&reste(e)>10)return e;
 for(const b in S.books)if(S.books[b].follow){const n=nextLesson(b);if(ok(n))return n}
 const p=Object.keys(S.plan).map(V).filter(v=>ok(v)&&S.plan[v.id].d===0&&v.d>=600)[0];if(p)return p;
 const aime=gouts(),gros=jourNum()%2===0,l=VID.filter(v=>ok(v)&&!S.nope[v.id]&&!horsSaison(v)&&!(v.b&&v.n>1)&&(gros?v.d>1200:v.d>=600&&v.d<=1200));
 return(l.length?l:VID.filter(v=>ok(v)&&!S.nope[v.id]&&!horsSaison(v)&&!(v.b&&v.n>1)&&v.d>=600)).sort((a,b)=>(aime[b.m]||0)-(aime[a.m]||0)||score(b)-score(a))[0]||null}
/* la courte : sa matière préférée, un savant pas écouté hier, on le voit d'abord */
function choixCourte(max,mL,non){const aime=gouts(),hier=new Set(S.jr.filter(e=>e.o===-1&&e.t==='v').map(e=>(V(e.id)||{}).s));
 const l=[...VID,...SEG].filter(v=>aTexte(v)&&!vu(v)&&!S.nope[v.id]&&!horsSaison(v)&&v.d<=max&&v.d>=(max>200?60:30)&&!(v.b&&v.n>1)&&v.id!==non&&dispo(v)&&!(S.plan[v.id]&&S.plan[v.id].d!==0));
 const c=v=>(v.m!==mL?1e3:0)+(hier.has(v.s)?0:500)+(mk(v)?200:0)+(aime[v.m]||0)*5+(v.c==='V'?200:v.c==='T'?0:30)+(v.st&&!(premier()&&S.interet&&v.m!==S.interet)?400:0)-(/^Révision|cas$/.test(v.fr)?300:0)+facil(v)*4+(S.suiv[v.s]?10:0)-(v.x?20:0)-(v.ni?60:0)-(max>240&&v.d<120?250:0);
 return l.sort((a,b)=>c(b)-c(a)||[...VID,...SEG].indexOf(a)-[...VID,...SEG].indexOf(b))[0]||null}
/* un pas de plus, choisi avec la matière et le temps qu'il vient de donner */
function pasEnPlus(T,pas){const aime=gouts(),pris=pas.map(p=>p.id),lib=Math.max(10,Math.round((T-pas.reduce((a,p)=>a+(p.t==='m'?minutes(p.n):p.min),0))/5)*5);
 const c=v=>(S.interet&&v.m===S.interet?1e4:0)+(aime[v.m]||0)*20+(T>5&&v.d>=600?1500:0)+(v.c==='V'?200:0)-(v.ni?60:0)-(v.d<60?300:0)-(v.x?500:0);
 const v=[...VID,...SEG].filter(v=>aTexte(v)&&!vu(v)&&!S.nope[v.id]&&!horsSaison(v)&&!(v.b&&v.n>1)&&!pris.includes(v.id)&&dispo(v)&&!(S.plan[v.id]&&S.plan[v.id].d!==0)&&(T>5||v.d<=240)).sort((a,b)=>c(b)-c(a))[0];
 if(!v)return null;const r=Math.max(1,Math.round(reste(v)));if(r<=lib)return{t:v.d<=600?'c':'l',id:v.id,min:r};
 const de=S.pos[v.id]||0;return{t:'l',id:v.id,min:lib,de,cible:de+lib*60/v.d}}
function compose(){const old=filJr(),petit=estPetit(),prem=premier(),T=petit?5:J().T,faits=old?old.pas.filter(p=>p.t!=='m'&&pasFait(p)):[];
 const n=cibleMots(petit);
 const mots=n>0?{t:'m',n}:null,mm=mots?minutes(n):0;let long=null,courte=null;
 const cf=faits.find(p=>p.t==='c'),lf=faits.find(p=>p.t==='l');
 /* une vidéo déjà finie aujourd'hui compte comme la courte */
 const vuJ=S.jr.filter(e=>e.o===0&&e.t==='v').map(e=>V(e.id)).find(v=>v&&v.k!=='r'&&v.d<=600);
 const z=faits.find(p=>p.t==='z')||window.D4&&D4.livrePas&&D4.livrePas(T,petit,prem)||null;/* maquette 4 : « 3 pages du livre » */
 const vL=T>5&&!prem&&!z?choixLong(T):null;
 if(cf)courte=cf;else if(vuJ)courte={t:'c',id:vuJ.id,min:Math.max(1,Math.round(vuJ.d/60))};
 else{const v=choixCourte(T===5?240:Math.min(600,T*20),vL&&vL.m,vL&&vL.id);if(v)courte={t:'c',id:v.id,min:Math.max(1,Math.round(v.d/60))}}
 const mc=courte?courte.min:0;
 if(lf)long=lf;else if(vL){const r=reste(vL),libre=T-mc-mm;if(r<=Math.max(10,libre+2))long={t:'l',id:vL.id,min:Math.max(1,Math.round(r))};
  else{let m=Math.max(10,Math.round(libre/5)*5);while(m>10&&mc+m+mm>T*1.15)m-=5;const p0=S.pos[vL.id]||0;long={t:'l',id:vL.id,min:m,de:p0,cible:p0+m*60/vL.d}}}
 const bonus=T===5&&!petit&&!prem&&jourNum()%3===0?choixLong(30):null;
 /* rien de fait n'est perdu */
 const pas=[courte,...faits.filter(p=>p!==cf&&p!==lf&&p!==z),long,z,mots].filter(Boolean),fait=pas.every(pasFait),avant=old&&old.pas.every(pasFait);
 /* il vient de choisir (premières questions, plus de temps, autre matière) : le nouveau fil n'est pas « fini » avant d'avoir commencé */
 if(!petit&&(fait&&(!old?prem:T>old.T||old.int!==S.interet||!avant&&(prem||T===old.T))||old&&!prem&&T>old.T&&lf&&!pas.some(p=>p.t!=='m'&&!pasFait(p)))){const x=pasEnPlus(T,pas);if(x){if(mots&&!pasFait(mots))pas.splice(pas.indexOf(mots),0,x);else pas.push(x)}}
 return{k:jourCle(),T,petit,retour:revient(),prem,int:S.interet,pas,bonus:bonus&&bonus.id}}
function monFil(){return filJr()||(J().fil=compose())}
const refaire=()=>{if(filJr())J().fil=compose()};
const aFaire=f=>f.pas.find(p=>!pasFait(p)&&(p.t==='m'||p.t==='z'||dispo(V(p.id))))||f.pas.find(p=>!pasFait(p)); /* sans Internet : d'abord ce qui marche */
const suivant=()=>{const f=filJr();if(!f)return null;const p=aFaire(f);return p?{p,href:p.t==='z'?'#zayd-1':p.t==='m'?'#cartes':lk(V(p.id)),lab:p.t==='m'?'Les mots':'Continuer',min:pasMin(p)}:null};
const nomPas=p=>{if(p.t==='z')return '3 pages du livre';if(p.t==='m'&&!pasFait(p)&&window.D4&&D4.nomCartes){const x=D4.nomCartes(p.n-cartesFaites(),cartesFaites()>0);if(x)return x}if(p.t==='m'&&!pasFait(p)&&cartesFaites()&&p.n>cartesFaites()){const r=p.n-cartesFaites();return`${r} mot${r>1?'s':''} encore à voir`}if(p.t==='m'&&pasFait(p)&&window.D4&&D4.autresCartes&&D4.autresCartes())return p.n+(p.n>1?' cartes':' carte');if(p.t==='m')return p.n+(p.n>1?' mots':' mot')+(filJr()&&filJr().prem?' de ta première vidéo':' à voir');const v=V(p.id);return p.cible?`${p.min} min de ${v.b?'la leçon '+v.n:'« '+v.fr+' »'}`:v.b?`Leçon ${v.n} · ${LIV[v.b].fr}`:v.fr};
function pasLi(p,i,f){const ok=pasFait(p),cu=!ok&&aFaire(f)===p,v=p.t==='m'||p.t==='z'?null:V(p.id),nr=v&&!dispo(v),meta=v?[(p.cible?'':dur(v.d)),v.b&&p.cible?LIV[v.b].fr:MAT[v.m].fr].filter(Boolean).map(esc).join(' · ')+badge(v):p.t==='z'?'Un livre pour Zayd · 5 min':(cartesFaites()&&!ok?`${cartesFaites()} sur ${p.n} · encore ${pasMin(p)} min`:pasMin(p)+' min');
 const im=v?`<span class="th${v.ni?' ni':''}" style="background-image:url(${IMG[v.id][0]})">${nmc(v)}${nr?`<span class="bd ho">${ic('nuageoff')}</span>`:''}</span>`:`<span class="th mo3">${ic(p.t==='z'?'book':'cards')}</span>`;
 return `<li class="${ok?'fa':cu?'cu':''}${nr?' nr':''}"><i class="pt3">${ok?ic('check'):i+1}</i><a href="${v?lk(v):p.t==='z'?'#zayd-1':'#cartes'}">${im}<span class="mid"><b class="clip3">${esc(nomPas(p))}</b><span class="s">${meta}</span></span></a></li>`}
/* le fil du jour, ou rien s'il ne peut pas encore se préparer : lu par Aujourd'hui et par Mon fil */
const filVu=()=>{if(S.first||!S.asked||S.off&&!filJr()&&!Object.values(S.dl).includes(100))return null;const f=monFil();return!f.pas.length||!f.pas.some(p=>p.t!=='m')&&!f.pas.some(pasFait)&&S.off?null:f};
const enPlus=f=>Object.keys(S.plan).map(V).filter(v=>v&&S.plan[v.id].d===0&&!f.pas.some(p=>p.id===v.id)&&!(S.done[v.id]&&!S.jr.some(e=>e.o===0&&e.id===v.id)));
const filOl=f=>{const nf=f.pas.filter(pasFait).length,fini=filFini();return `<ol class="f3${fini?' fini':''}" style="--n:${f.pas.length};--f:${nf}">${f.pas.map((p,i)=>pasLi(p,i,f)).join('')}<li class="bout${fini?' fa':''}"><i class="pt3">${ic(fini?'check':'drapeau')}</i><span>${fini?'C’est fini.':'Et c’est fini pour aujourd’hui.'}</span></li></ol>`};
SCR.aujourdhui=()=>{
 if(!S.first&&!S.asked)return debutQ();
 const f=S.off&&!filJr()&&!Object.values(S.dl).includes(100)?null:monFil(),tete=`<div class="top jr"><button class="hj" data-act="hijri"><b>${cap(JR[NOW.getDay()])} ${dayDate(0)}</b><span>${hijTxt(hij(0))}${ic('down')}</span></button><span class="sp"></span><a class="ib" href="#reglages" aria-label="Réglages${S.upd?'':', nouvelle version prête'}">${ic('gear')}${S.upd||S.first?'':'<i class="nou"></i>'}</a></div>`;
 if(!f)return{tab:'aujourdhui',titre:'Aujourd’hui',html:tete+'<h1>Le fil d’aujourd’hui</h1>'+empty('off','Le fil a besoin d’Internet une fois.','',`<button class="btn" data-act="offline">Revenir en ligne</button><button class="btn t" data-act="goDl">Mes téléchargements</button>`)};
 const nf=f.pas.filter(pasFait).length,fini=filFini(),n=f.pas.length,sv=suivant(),tot=f.pas.filter(p=>!pasFait(p)).reduce((a,p)=>a+pasMin(p),0),plus=enPlus(f);
 if(!f.pas.some(p=>p.t!=='m')&&!nf&&S.off)return{tab:'aujourdhui',titre:'Aujourd’hui',html:tete+'<h1>Le fil d’aujourd’hui</h1>'+empty('off','Le fil a besoin d’Internet une fois.','',`<button class="btn" data-act="offline">Revenir en ligne</button><button class="btn t" data-act="goDl">Mes téléchargements</button>`)};
 let h=tete+`<div class="ti3"><h1>${fini?'Fini pour aujourd’hui':f.retour&&!nf?'Bon retour.':'Le fil d’aujourd’hui'}</h1>${fini?'':`<span class="ct3" aria-label="${nf} pas faits sur ${n}">${nf} sur ${n}</span>`}</div><p class="st3">${fini?'À demain.':f.retour&&!nf?`On reprend doucement · ${n} pas · environ ${tot} min en tout`:`${n-nf} pas à finir · environ ${tot} min en tout`}</p>`;
 if(!fini&&!nf&&!f.petit&&J().T-tot>=5)h+=`<p class="s moins4">${f.prem?'Premier jour : on commence petit.':`Moins que tes ${J().T} min aujourd’hui.`}</p>`;
 h+=`<button class="wk3" data-act="calJour" aria-label="Ta régularité, voir le calendrier">${semaine('',1)}<span class="wc3">${ic('cal')}${ic('right')}</span></button>`+(window.D4&&D4.ligneChemin?D4.ligneChemin()+D4.carteSemaine():'')+evHtml();
 h+=filOl(f);
 if(f.prem&&!J().nbC&&!fini&&filPas('m'))h+=`<button class="nb3n" data-act="versMots"><span>${filPas('m').n} mots pour commencer, à changer ici</span>${ic('gear')}</button>`;
 if(f.bonus&&!fini&&V(f.bonus))h+=`<a class="bo3n" href="${lk(V(f.bonus))}">${ic('play')}<span>20 min de ta leçon, si tu as le temps</span></a>`;
 if(!fini&&!f.prem&&J().T>5)h+=`<button class="btn t pj3" data-act="petitF">${ic(f.petit?'fil':'leaf')}${f.petit?'Le fil complet':'Petit jour · 5 min'}</button>`;
 if(window.D4&&D4.ligneGardees)h+=D4.ligneGardees();
 h+=`<div class="ba3">${fini?`<a class="btn q" href="#explorer">${ic('compass')}Explorer</a>`:sv?`<a class="btn${sv.p.t==='m'||sv.p.t==='z'?'':' play'}" href="${sv.href}">${ic(sv.p.t==='m'?'cards':sv.p.t==='z'?'book':'play')}${sv.p.t==='m'?'Les mots':sv.p.t==='z'?'Lire':nf||sv.p.t!=='m'&&S.pos[sv.p.id]>.02&&nf?'Continuer':'Commencer'}\u00a0· pas\u00a0${f.pas.indexOf(sv.p)+1}\u00a0:\u00a0${sv.min}\u00a0min</a>`:''}</div>`;
 return{html:h,tab:'aujourdhui',titre:'Aujourd’hui',cls:'auj3'}};
ACT.petit=()=>{const k=jourCle();if(estPetit()){J().petit=null;J().complet=k}else{J().petit=k;J().complet=null}J().fil=compose();render()};
const temps3=v=>{J().T=v;if(v===5){S.nvMax=5;J().nbC=0}else if(!J().nbC)S.nvMax=10};
ACT.temps=d=>{temps3(+d.v);refaire();render()};
ACT.calJour=()=>{S.filTab='fait';J().mois=0;go('#fil')};
ACT.versMots=()=>{apres=()=>{const e=$('#motsj');if(e)$('#view').scrollTop=Math.max(0,e.offsetTop-16)};go('#reglages')};
/* suivre un livre, écarter : le fil pas commencé suit le choix */
for(const n of['follow','unplan','keepBack'])if(ACT[n]){const f0=ACT[n];ACT[n]=(...a)=>{const f=filJr();f0(...a);const l=f&&f.pas.find(p=>p.t==='l');if(n==='follow'&&f&&!f.prem&&!(l&&(pasFait(l)||(S.pos[l.id]||0)>(l.de||0)))){J().fil=compose();if(route().n==='aujourdhui')render()}}}

/* ---------- premier jour : 3 questions, puis un fil de 2 pas ---------- */
const TPS=[['5','5 min','Une courte et 5 mots'],['15','15 min','Une courte, un morceau de leçon, tes mots'],['30','30 min','Pour suivre un livre'],['60','1 heure','Une grande leçon par jour']];
const pas3q=(i,n)=>`<div class="pq3" aria-label="Question ${i+1} sur ${n}">${Array.from({length:n},(_,k)=>`<i class="${k<i?'on':k===i?'cu':''}"></i>`).join('')}</div>`;
function debutQ(){const q=J().q||0;let h=pas3q(q,3);
 if(q===0)h+=`<h1>Quelle langue&nbsp;?</h1><div class="ch3">${LANGS.map(l=>`<button data-act="langue" data-v="${l[0]}" data-q="1" class="${J().lg===l[0]?'on':''}"><b lang="${l[0]}">${l[1]}</b></button>`).join('')}</div>`;
 else if(q===1)h+=`<h1>Combien de temps par jour&nbsp;?</h1><div class="ch3">${TPS.map(t=>`<button data-act="tempsQ" data-v="${t[0]}"><b>${t[1]}</b><span>${t[2]}</span></button>`).join('')}</div>`;
 else h+=`<h1>Qu’est-ce qui t’intéresse&nbsp;?</h1><div class="tiles" style="margin-top:1.25rem">${MATS.map(m=>`<button class="tile in" data-act="interet" data-m="${m}">${ic(MAT[m].ic)}<span>${MAT[m].fr}</span></button>`).join('')}</div>`;
 h+=`<button class="btn t" data-act="passeQ">Passer</button>`;return{html:h,tab:'aujourdhui',titre:'Aujourd’hui',cls:'deb3'}}
ACT.passeQ=()=>{if((J().q||0)<2)J().q=(J().q||0)+1;else S.asked=true;render(true)};
ACT.tempsQ=d=>{temps3(+d.v);J().q=2;render(true)};
const int0=ACT.interet;ACT.interet=d=>{int0(d);refaire();render();$('#toast').hidden=true};
SCR.debut=a=>{const h0=pas3q(a==='rappel'?1:0,2);
 if(a==='rappel')return{tabs:false,titre:'Rappel',cls:'deb3',html:h0+`<h1>Un rappel par jour&nbsp;?</h1><p class="st3">Un seul, et jamais si le fil est fini.</p>${rappelHtml()}<div class="ba3"><button class="btn" data-act="debFin">C’est bon</button></div>`};
 return{tabs:false,titre:'Mots par jour',cls:'deb3',html:h0+`<h1>Combien de mots nouveaux par jour&nbsp;?</h1>${tuilesMots()}<div class="ba3"><button class="btn" data-act="debRap">Continuer</button></div>`}};
ACT.debRap=()=>go('#debut-rappel');ACT.debFin=()=>{J().soir=1;go('#aujourdhui')};

/* ---------- la fin : nette ---------- */
SCR.fini=()=>{const f=filJr();if(!f||!filFini())return SCR.aujourdhui();J().fete=jourCle();
 const l=f.pas.filter(p=>p.t!=='m'),m=l.reduce((a,p)=>a+p.min,0),mots=nvFaits(),c=cartesFaites();
 return{tabs:false,cls:'fin3',titre:'Le fil d’aujourd’hui est fini',html:`<div class="cf3"><svg class="co3" viewBox="0 0 96 96" aria-hidden="true"><circle cx="48" cy="48" r="44"/><path d="M29 49.500l13 13 26-28"/></svg><h1>Le fil d’aujourd’hui est fini.</h1><ul>${l.length?`<li>${ic('play')}${l.length} leçon${l.length>1?'s':''}</li><li>${ic('clock')}${m} min</li>`:''}<li>${ic('cards')}${c} mot${c>1?'s':''}${mots&&mots<c?` · ${mots} nouveau${mots>1?'x':''}`:''}</li></ul>${semaine('grand',1)}</div><div class="bas"><button class="btn" data-act="finFil">Terminer</button>${f.petit?"":`<a class="btn t" href="#explorer">Encore une leçon</a>`}</div>`}};
ACT.finFil=()=>go(filJr().prem&&!J().soir?'#debut-mots':'#aujourdhui');

/* ---------- événement : la ligne reste toute la journée ---------- */
function evHtml(){const x=evenement();if(!x)return '';const v=evVids(x.e.id)[0];
 if(v&&S.evO&&!S.mini&&x.o===0)return `<div class="evc"><a class="th${v.ni?' ni':''}" href="#lecteur-${v.id}" data-ev="${x.e.id}" tabindex="-1" aria-hidden="true" style="background-image:url(${IMG[v.id][0]})">${v.ni?`<span class="nmc rq">${SAV[v.s].ar}</span>`:''}</a><span class="mid"><span class="s">${x.e.nom}${/\d{4}$/.test(v.fr)?' <span class="tag ex">Exemple</span>':' · '+evDelai(x)}</span><b class="t2">${esc(v.fr)}</b><a class="lien" href="#lecteur-${v.id}" data-ev="${x.e.id}">${ic('play')}Regarder · ${dur(v.d)}</a></span><button class="ib" data-act="evNon" data-e="${x.e.id}" aria-label="Fermer">${ic('x')}</button></div>`;
 return `<button class="evp l3g" data-act="evVoir">${ic('croissant')}<span>${x.e.nom}${x.o===0&&evVids(x.e.id).some(v=>/\d{4}$/.test(v.fr))?'':' · '+evDelai(x)}</span>${J().veille[x.e.id]?ic('bell'):''}</button>`}
const ev0=ACT.evVoir;
ACT.evVoir=()=>{const x=evenement();if(!x)return;if(x.o===0){ev0();return}const v=evVids(x.e.id)[0],on=J().veille[x.e.id];
 sheet(`<h2>${x.e.nom}</h2><p class="t2">${cap(evDelai(x))} · ${dayDate(x.o)}</p><p class="s" style="margin:.25rem 0 .75rem">${x.e.ap?'La date dépend de l’annonce officielle.':hijTxt(hij(x.o))}</p><button class="set${on?' on':''}" data-act="veille" data-e="${x.e.id}">${ic('bell')}<span class="mid"><b class="t2">Me le rappeler la veille</b>${on?`<br><span class="s">« ${x.e.nom} · demain », à ${J().rap||20} h</span>`:''}</span><span class="sw"></span></button>${v?`<div class="list">${row(v)}</div>`:''}<div class="colle"><button class="btn q" data-act="closeSheet">Fermer</button></div>`)};
ACT.veille=d=>{const o=J().veille;if(o[d.e])delete o[d.e];else o[d.e]=1;render();ACT.evVoir()};
const matin0=ACT.matin;ACT.matin=()=>{J().fil=null;J().fete=null;J().petit=J().complet=null;S.jr=S.jr.filter(e=>e.o<0);for(const i in S.plan)if(S.plan[i].d>0)S.plan[i].d--;/* gardée « pour demain » : c'est aujourd'hui */matin0();if(route().n==='aujourdhui')render()};

/* ---------- calendrier du mois ---------- */
function niveau(o){if(o>0)return 0;if(o===0)return filFini()?2:dayDone(0)?1:0;if(!dayDone(o))return 0;if(J().niv[o])return J().niv[o];const e=S.jr.filter(e=>e.o===o).map(e=>e.t);return e.includes('v')&&e.includes('w')?2:1}
function calHtml(){const b=new Date(NOW);b.setDate(1);b.setMonth(b.getMonth()+J().mois);const y=b.getFullYear(),m=b.getMonth(),nj=new Date(y,m+1,0).getDate(),d0=(b.getDay()+6)%7,off=d=>Math.round((new Date(y,m,d,12)-new Date(NOW.getFullYear(),NOW.getMonth(),NOW.getDate(),12))/864e5);
 const wk=weekOffs().filter(o=>o<=0&&dayDone(o)).length,js=new Set(S.jr.map(e=>e.o)).size,mo=nbMots(),sec=Object.keys(S.done).reduce((a,i)=>a+(V(i)?V(i).d:C(i)?cdur(C(i)):0),0),mn=Math.max(1,Math.round(sec/60));
 let g='';for(let l=0;l*7-d0<nj;l++){let nb=0,c='';for(let k=0;k<7;k++){const d=l*7+k-d0+1;if(d<1||d>nj){const o=off(d);if(dayDone(o)&&o<=0)nb++;c+='<span></span>';continue}const o=off(d),n=niveau(o);if(n)nb++;c+=`<span class="n${n}${o===0?' td':''}" aria-label="${d} ${MO[m]}${n===2?', fil fini':n?', petit jour':''}">${d}</span>`}g+=c+`<i class="et3">${nb>=5?ic('star'):''}</i>`}
 return `<div class="cal3"><div class="ca3h"><button class="ib" data-act="mois" data-d="-1" aria-label="Mois précédent">${ic('back')}</button><b class="t2">${cap(MO[m])} ${y}</b><button class="ib" data-act="mois" data-d="1" aria-label="Mois suivant"${J().mois>=0?' disabled':''}>${ic('right')}</button></div><div class="gr3">${[...LET()].map(x=>`<em>${x}</em>`).join('')}<em></em>${g}</div><p class="lgd3"><i class="n1"></i>Petit jour<i class="n2"></i>Fil fini${ic('star')}5 jours</p></div>
 <p class="t1" style="margin:1.25rem 0 .75rem">${wk} jour${wk>1?'s':''} cette semaine</p><div class="stat"><div><b>${js}</b><span>${pl(js,'jour','jours')}</span></div><div><b>${mo}</b><span>${pl(mo,'mot','mots')}</span></div><div><b style="white-space:nowrap">${mn<60?mn:dur(sec)}</b><span>${mn<60?pl(mn,'minute écoutée','minutes écoutées'):'écoutées'}</span></div></div>`}
ACT.mois=d=>{J().mois=Math.min(0,J().mois+ +d.d);render()};

/* ---------- mots par jour ---------- */
const unMois=n=>Math.max(1,Math.round(n*.72)),unAn=n=>Math.max(1,Math.round(n*1.65));
/* une fois les mots du jour faits, un nouveau nombre commence demain : le fil fini ne se rouvre pas */
const motsFaits=()=>{const p=filPas('m');return !!p&&pasFait(p)};
const refaireMots=()=>{J().nbC=1;if(!motsFaits())refaire()};
const ditJour=()=>{const p=filPas('m'),n=p?p.n:cibleMots();return motsFaits()?'Aujourd’hui : c’est fait. Ce nombre commence demain.':`Aujourd’hui : ${n} mot${n>1?'s':''}${premier()&&!J().nbC?' pour commencer':''} · ${minutes(n)} min`};
function tuilesMots(){const l=[5,10,15];if(!l.includes(S.nvMax))l.push(S.nvMax);
 return `<div class="tm3">${l.map(n=>`<button class="${S.nvMax===n?'on':''}" data-act="nvMax" data-v="${n}" aria-pressed="${S.nvMax===n}"><b>${n}</b><span>${unMois(n)} min dans un mois</span></button>`).join('')}</div><p class="s dj3">${ditJour()}</p><p class="s">Dans un mois, il y a aussi les anciens mots à revoir.</p><button class="btn t" data-act="autreNb">${ic('gear')}Un autre nombre</button>`}
let nbCh=20;
const nbDom=()=>{const s=$('#sheet');$('.nb3 b',s).textContent=nbCh;$('.n3a',s).textContent=`environ ${unMois(nbCh)} min par jour`;$('.n3b',s).textContent=`environ ${unAn(nbCh)} min par jour`;$('.n3c',s).style.visibility=nbCh>30?'':'hidden';$('[data-act=nbOk]',s).textContent='Choisir '+nbCh;$('[data-d="-5"]',s).disabled=nbCh<=20;$('[data-d="5"]',s).disabled=nbCh>=100};
ACT.autreNb=()=>{nbCh=S.nvMax>15?S.nvMax:20;sheet(`<h2>Un autre nombre</h2><div class="nb3"><button data-act="nb" data-d="-5" aria-label="Moins">${ic('moins')}</button><b aria-live="polite"></b><button data-act="nb" data-d="5" aria-label="Plus">${ic('plus')}</button></div><div class="nl3"><p><span>Dans un mois</span><b class="n3a"></b></p><p><span>Dans un an</span><b class="n3b"></b></p></div><p class="s n3c">Tu peux revenir à 15 quand tu veux. Rien n’est perdu.</p><button class="btn" data-act="nbOk"></button>`);nbDom()};
ACT.nb=d=>{nbCh=Math.max(20,Math.min(100,nbCh+ +d.d));nbDom()};
ACT.nbOk=()=>{S.nvMax=nbCh;closeSheet();refaireMots();render()};
ACT.nvMax=d=>{S.nvMax=+d.v;refaireMots();render()};

/* ---------- rappel : un seul, à son heure ---------- */
function rappelHtml(){const r=J().rap,v=V((filPas('l')||{}).id),std=[7,13,20],o=[...std.map(h=>[h,h+' h']),['autre',r&&!std.includes(r)?r+' h':'Autre'],['non','Pas de rappel']];
 return `<div class="chips wrap pfl ra3">${o.map(x=>`<button class="chip${x[0]===r||x[0]==='non'&&!r||x[0]==='autre'&&r&&!std.includes(r)?' on':''}" data-act="rap" data-v="${x[0]}">${x[1]}</button>`).join('')}</div>${r?`<div class="no3"><span class="lo3 rq pt">دروس</span><span class="mid"><span class="s">Durus · ${r} h</span><b class="t2">Ton fil : ${J().T} min${v?' · '+esc(court3(v)):''}</b></span></div>`:''}`}
let hCh=18;
ACT.rap=d=>{if(d.v==='autre'){hCh=J().rap||18;const dom=()=>$('#sheet .nb3 b').textContent=hCh+' h';sheet(`<h2>À quelle heure&nbsp;?</h2><div class="nb3"><button data-act="hr" data-d="-1" aria-label="Moins">${ic('moins')}</button><b aria-live="polite"></b><button data-act="hr" data-d="1" aria-label="Plus">${ic('plus')}</button></div><button class="btn" data-act="hrOk">Choisir</button>`);dom();return}
 J().rap=d.v==='non'?null:+d.v;S.rappel=!!J().rap;render()};
ACT.hr=d=>{hCh=(hCh+ +d.d+24)%24||24;$('#sheet .nb3 b').textContent=hCh+' h'};
ACT.hrOk=()=>{J().rap=hCh;S.rappel=true;closeSheet();render()};

/* ---------- lecteur : mots verts, deux bascules, place fixe ---------- */
const vert=a=>!!S.words[a]; /* vert = vraiment dans ses mots : un débutant n'en a aucun */
function subsHtml(v){
 if(v.k==='r')return '';
 if(!aTexte(v))return `<div class="subs sans3"><span class="pas3t">${ic('text')}Le texte arrive dès qu’il est prêt.</span></div>`;
 const ar=J().lg==='ar',i=Math.floor(P.pos*NSUB*2)%NSUB,l=SUB[i],A=J().sa,F=J().sf&&!ar;
 return `<div class="subs s3" id="subs" data-i="${i}"><div class="hd"><span class="tag ex">Exemple</span>${v.st!==2&&F?'<span class="tag">Traduction automatique</span>':''}<span class="sp"></span><button class="cc3" data-act="ccSheet" aria-label="Sous-titres">${ic('cc')}</button></div>
 <div class="emp">${SUB.slice(0,NSUB).map((x,n)=>n===i?`<div class="l1 ar${A?'':' tu'}">${x.w.map((w,k)=>`<button class="ar${vert(w[0])?' ve':''}" data-act="word" data-i="${i}" data-k="${k}"${A?'':' disabled'}>${w[0]}</button>`).join('')}</div>`:`<div class="l1 ar tu" aria-hidden="true">${x.w.map(w=>`<span class="ar">${w[0]}</span>`).join('')}</div>`).join('')}</div>
 ${ar?'':`<div class="emp">${SUB.slice(0,NSUB).map((x,n)=>`<p class="l2${n===i&&F?'':' tu'}"${n===i?'':' aria-hidden="true"'}>${esc(tx(x.fr))}</p>`).join('')}</div>`}${S.hint?'':`<p class="s hi3">${SUB[i].w.some(w=>vert(w[0]))?'<i></i>Vert : déjà dans tes mots. Touche un autre mot pour l’ajouter.':'Touche un mot pour l’ajouter.'}</p>`}</div>`}
ACT.ccSheet=()=>{const b=(k,t)=>`<button class="set${J()[k]?' on':''}" data-act="ccT" data-k="${k}"><span class="mid"><b class="t2">${t}</b></span><span class="sw"></span></button>`;
 sheet(`<h2>Sous-titres</h2><div class="list">${b('sa','Arabe')}${J().lg==='ar'?'':b('sf',J().lg==='en'?'Anglais':'Français')}</div><button class="btn q" data-act="closeSheet" style="margin-top:.75rem">Fermer</button>`)};
ACT.ccT=d=>{J()[d.k]=J()[d.k]?0:1;refreshSubs();ACT.ccSheet()};
ACT.word=d=>{const w=SUB[d.i].w[d.k],l=SUB[d.i],was=P.playing,a=w[0],sv=!NONV.has(a),ar=J().lg==='ar';P.playing=false;syncPlay();S.hint=true;
 sheet(`<div class="wd"><p class="w ar${vert(a)?' ve':''}">${a}</p>${sv?`<p class="m">${seT(w[1])}</p>${w[2]!==a?`<p class="s">vient de <span class="ar">${w[2]}</span>${ar||meme(w[1],w[3])?'':' · '+esc(tx(w[3]))}</p>`:''}`:'<p class="s">Pas encore de sens vérifié pour ce mot.</p>'}<p class="ar" style="font-size:1.25rem;margin-top:1rem">${l.w.map(x=>x[0]).join(' ')}</p><p class="s">${seT(l.fr)}</p></div>
 ${!sv?'<button class="btn q" data-act="closeSheet">Fermer</button>':vert(a)?`<p class="dej3">${ic('check')}Dans tes mots</p><button class="btn q" data-act="motRet" data-w="${a}">Retirer</button>`:`<button class="btn" data-act="keepWord" data-i="${d.i}" data-k="${d.k}">${ic('plus')}Ajouter à mes mots</button>`}`,()=>{refreshSubs();if(was&&route().n==='lecteur'){P.pos=Math.max(0,P.pos-.01);P.playing=true;syncPlay()}})};
ACT.keepWord=d=>{const w=SUB[d.i].w[d.k];delete J().non[w[0]];S.words[w[0]]={fr:w[1],b:w[2],bf:w[3],st:'keep',n:0,v:P.id};closeSheet();refreshSubs()};
ACT.motRet=d=>{delete S.words[d.w];J().non[d.w]=1;closeSheet();refreshSubs()};
/* le pas du fil, juste sous la vidéo */
const bande=v=>{const f=filJr();if(!f||P.mode==='refus')return '';const i=f.pas.findIndex(p=>p.id===v.id);if(i<0)return '';const p=f.pas[i],ok=pasFait(p);
 if(!ok)return `<div class="fs3"><span class="po3">${f.pas.map((q,k)=>`<i class="${pasFait(q)?'on':k===i?'cu':''}"></i>`).join('')}</span><span>Pas ${i+1} sur ${f.pas.length}</span><b id="fsm">encore ${pasMin(p)} min</b></div>`;
 const s=suivant(),fait=s?`<a class="btn${s.p.t==='m'?'':' play'}" href="${s.href}">${ic(s.p.t==='m'?'cards':'play')}${s.p.t==='m'?'Les mots':'Continuer'} · ${s.min} min</a>`:J().fete===jourCle()?'':`<a class="btn" href="#fini">${ic('check')}Finir le fil</a>`;
 let pr='';if(P.ended){const k=jourCle(),o=J().prop;if(!o||o.k!==k){const r=reponseAUneQuestion(),c=r&&r.v.id!==v.id?r.v:choixCourte(900,p.id&&V(p.id).m,v.id);if(c)J().prop={k,id:c.id,de:v.id,q:r&&r.v===c?1:0}}const q=J().prop;if(q&&q.k===k&&q.de===v.id&&V(q.id)){const c=V(q.id),mis=S.plan[c.id];pr=`<div class="de3"><span class="th${c.ni?' ni':''}" style="background-image:url(${IMG[c.id][0]})">${nmc(c)}</span><span class="mid"><span class="s">${q.q?'Répond à ta question':'Pour demain&nbsp;?'}</span><b class="clip2">${esc(c.fr)}</b></span>${mis?`<span class="chip on">${ic('check')}Demain</span>`:`<button class="chip" data-act="demain" data-id="${c.id}">${ic('plus')}Demain</button>`}</div>`}}
 return `<div class="fs3 ok" data-fait="1"><p>${ic('check')}Pas ${i+1} fait</p>${fait}${pr}</div>`};
ACT.demain=d=>{S.plan[d.id]={d:1,t:S.seq++};render()};
const lec0=SCR.lecteur;
SCR.lecteur=(id,mode)=>{const v=V(id),o=lec0(id,mode);if(!v||P.id!==id)return o;let h=o.html.replace(`${ic('cal')}Prévoir</button>`,`${ic('fil')}Au fil</button>`);
 const b=bande(v),i=h.indexOf('<div class="inf">');if(b){let bas=h.slice(i);if(b.includes('data-fait')&&b.includes('class="btn"'))bas=bas.replace(/class="btn( play)?"/g,'class="btn q$1"');h=h.slice(0,i)+b+bas}
 const p=part(v);if(p!=null)h=h.replace('</p>',m=>m).replace(/(<div class="inf">[\s\S]*?<a class="who"[^>]*>[\s\S]*?<\/a>)/,`$1<div class="lb3">${badgeEn(v,p)}<span class="s">${p>=90?'Facile pour toi':p>=75?'Avec les sous-titres':'Avec la traduction'}</span></div>`);
 o.html=h;return o};
const bas0=bas;bas=function(v){const f=filJr(),dans=f&&f.pas.some(p=>p.id===v.id)&&f.pas.some(p=>p.t==='m'),o=S.motsNon[v.id];if(dans)S.motsNon[v.id]=1;const h=bas0(v);if(dans){if(o)S.motsNon[v.id]=o;else delete S.motsNon[v.id]}return h};
/* une leçon du fil ne s'enchaîne pas toute seule : le fil décide de la suite */
const cd0=cdPart;cdPart=function(v){const f=filJr();if(f&&f.pas.some(p=>p.id===v.id)){cdStop();return}cd0(v)};
const tick0=tickDom;tickDom=function(){tick0();const f=filJr(),p=f&&f.pas.find(p=>p.id===P.id),e=$('#fsm');if(!p||!e||route().n!=='lecteur')return;if(pasFait(p)){if(p.cible&&S.jr.every(x=>!(x.o===0&&x.id===p.id)))addJr('v',p.id);render()}else e.textContent=`encore ${pasMin(p)} min`};

/* ---------- mise à jour ---------- */
function majSheet(){sheet(`<div class="mj3"><span class="lo3 rq">دروس</span><h2>Une nouvelle version est prête</h2></div><ul class="ml3"><li>${ic('check')}Un seul bouton.</li><li>${ic('cards')}Tes cartes et ton fil restent.</li><li>${ic('retry')}Durus se ferme un instant et se rouvre seul.</li></ul><p class="s nv3"><b>Nouveau :</b> un fil par jour, facile à finir.</p>${J().majVu?'':`<p class="s nv3">${ic('lock')}Android demande une autorisation, une seule fois.</p>`}<button class="btn" data-act="majOui">Mettre à jour</button><button class="btn t" data-act="majNon">Plus tard</button><p class="mex3"><span class="tag ex">Essai : rien ne s’installe</span></p>`)}
ACT.majNon=()=>{J().maj=null;closeSheet()};
ACT.majOui=()=>{J().maj=null;J().majVu=1;closeSheet();const e=document.createElement('div');e.id='noir3';e.innerHTML=`<span class="rq">دروس</span><i></i>`;$('#phone').append(e);setTimeout(()=>{e.remove();S.upd=true;save();render();toast('Durus est à jour.')},window.__freeze?40:1900)};
ACT.essMaj=()=>{S.upd=false;J().maj='pret';S.mini=null;P.playing=false;if(!S.jr.some(e=>e.o<0))essaiBase();vers('#aujourdhui')};
ACT.update=ACT.majOui;

/* ---------- réglages ---------- */
const LANGS=[['fr','Français'],['en','English'],['ar','العربية']];
const seg3=(act,cur,l)=>`<div class="seg">${l.map(o=>`<button class="${String(cur)===o[0]?'on':''}" data-act="${act}" data-v="${o[0]}">${o[1]}</button>`).join('')}</div>`;
const reg0=SCR.reglages;
SCR.reglages=()=>{const o=reg0(),ess=(act,icn,t,on)=>`<button class="set${on?' on':''}" data-act="${act}">${ic(icn)}<span class="mid"><b class="t2">${t}</b></span>${on==null?ic('right'):'<span class="sw"></span>'}</button>`,n=nbMots(),off=S.off;let h=o.html;
 h=h.replace(/<h2>Apparence<\/h2>/,`<h2>Langue</h2>${seg3('langue',J().lg,LANGS)}<h2>Temps par jour</h2>${seg3('temps',J().T,[['5','5 min'],['15','15'],['30','30'],['60','60']])}<p class="s dj3">Les vidéos et les mots, ensemble.</p><h2 id="motsj">Mots nouveaux par jour</h2>${tuilesMots()}$&`);
 h=h.replace(/<h2>Mots nouveaux par jour<\/h2><div class="seg">[\s\S]*?<\/div>/,'');
 h=h.replace(/<h2>Habitudes<\/h2><div class="list"><button class="set[^"]*" data-act="rappel">[\s\S]*?<\/button>/,()=>`<h2>Rappel</h2>${rappelHtml()}<h2>Internet</h2><div class="list"><div class="set">${ic('son')}<span class="mid"><b class="t2">Son des cartes</b><br><span class="s">${n?`${n} dans le téléphone${S.son==="tel"?"":" · 3 en attente"} · ${Math.max(1,Math.round(n*.13))} Mo`:'Il se range ici tout seul'}</span></span></div>`);
 h=h.replace(/(data-act="deux">[\s\S]*?<\/button>)/,()=>RegExp.$1);
 const E=[ess('essCarte1','text','Carte : phrase longue'),ess('essCarte2','book','Carte : sans image'),ess('essCarte3','cards','Carte : mot seul'),ess('essCarte4','son','Carte : son seul'),ess('ess50','cards','50 mots par jour'),ess('essDeb','leaf','Débutant (40 mots connus)'),ess('essFini','ok','Fil fini'),ess('essPetit','leaf','Petit jour'),ess('essRetour','sun','Retour après 10 jours'),ess('essBlancs','croissant','Jours blancs dans 3 jours',S.essai==='blancs'),ess('essMaj','up','Mise à jour prête'),ess('essSans','text','Vidéo sans texte')].join('');
 h=h.replace(/(<h2>Essai de la maquette<\/h2><div class="list">)/,(m)=>m+E);
 o.html=h;return o};
/* chaque essai part de « après 3 semaines » */
function essaiBase(){const l=J().lg,k=S.k,t=S.theme;seed();S.k=k;S.theme=t;J().lg=l;fixeNow();P={id:null};CS=null}
const vers=h=>{if(location.hash===h)render();else location.hash=h};
const versCartes=c=>{essaiBase();J().cas=c;garde=false;vers('#cartes')};
ACT.essCarte1=()=>versCartes('longue');ACT.essCarte2=()=>versCartes('sansim');ACT.essCarte3=()=>versCartes('seul');ACT.essCarte4=()=>versCartes('sonseul');
ACT.ess50=()=>{essaiBase();S.nvMax=50;vers('#cartes')};
ACT.essDeb=()=>{essaiBase();J().conn=35;S.nvMax=5;J().T=15;vers('#aujourdhui')};
ACT.essFini=()=>{essaiBase();const f=monFil();for(const p of f.pas){if(p.t==='m')addJr('w',p.n);else{if(p.cible)S.pos[p.id]=p.cible;else S.done[p.id]=1;addJr('v',p.id)}}S.nv={k:jourCle(),n:4};vers('#fini')};
ACT.essPetit=()=>{essaiBase();J().petit=jourCle();vers('#aujourdhui')};
ACT.essRetour=()=>{essaiBase();S.jr.forEach(e=>e.o-=9);J().niv=Object.fromEntries(Object.entries(J().niv).map(([o,n])=>[o-9,n]));vers('#aujourdhui')};
ACT.essBlancs=()=>{const on=S.essai==='blancs';essaiBase();S.essai=on?null:'blancs';fixeNow();S.ouv=null;S.evX={};ouverture();J().fil=null;vers('#aujourdhui')};
ACT.essSans=()=>{essaiBase();vers('#lecteur-v18')};
/* la vraie date, avancée jusqu'à 3 jours avant les prochains jours blancs */
function fixeNow(){const v=()=>window.__now?new Date(window.__now):new Date();if(S.essai==='ramadan')NOW=new Date(2027,0,29,20);
 else if(S.essai==='blancs'){NOW=v();for(let i=0;i<60;i++){const x=evenement();if(x&&x.e.id==='blancs'&&x.o===3)break;NOW.setDate(NOW.getDate()+1)}}else NOW=v()}
const seed0=seed;
seed=function(){seed0();Object.assign(J(),{T:30,conn:304,niv:{'-18':2,'-14':2,'-12':2,'-9':2,'-8':1,'-6':2,'-5':2,'-3':2,'-2':2,'-1':2},soir:1,aideL:0,nbC:1,rap:20});S.rappel=true;save()};
const tir0=tirCard;tirCard=(v,w)=>tir0(v,w).replace(/( · [^<]*)(<\/span><\/a>)/,(m,a,b)=>a+badge(v)+b);
const mots0=SCR.mots;
SCR.mots=()=>{const o=mots0();o.html=o.html.replace('<p class="kick">Ce soir</p>','');if(J().conn)o.html=o.html.replace(/<h2>Connus<span class="s">\d+<\/span><\/h2>/,`<h2>Connus<span class="s">${nbConnus()}</span></h2><p class="s glis">Les derniers</p>`);return o};

/* ---------- après chaque rendu ---------- */
const render0=render;
render=function(a){render0(a);const r=route().n;$('#phone').classList.toggle('surcarte',r==='cartes'&&!!$('.carte3'));
 if(r!=='cartes'&&r!=='lecteur')J().cas=null;
 if(r==='aujourdhui'&&J().maj==='pret'&&!ouvert()&&!S.first&&S.asked&&!P.playing)majSheet()};
