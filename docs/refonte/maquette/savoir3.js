/* ================= savoir3.js : recherche (§7), liens reçus (§8), page du savant (§10), questions et widget (§11) =================
   Chargé juste avant la première ouverture. Ne remplace que : exBody, SCR.savant(s), SCR.sources ; complète explorer, lecteur, fil, réglages. */
Object.assign(ICONS,{
 bouclier:'<path d="M12 3.5l7 2.6v5.4c0 4.3-2.9 7.6-7 9-4.1-1.4-7-4.7-7-9V6.1z"/>',
 quest:'<circle cx="12" cy="12" r="8.5"/><path d="M9.7 9.6a2.4 2.4 0 114 1.9c-.9.7-1.7 1.2-1.7 2.3"/><path d="M12 16.6v.1"/>',
 bang:'<path d="M12 4.5l8.5 14.8h-17z"/><path d="M12 10.3v4"/><path d="M12 16.8v.1"/>',
 reponse:'<path d="M9 7l-4.5 4.5L9 16"/><path d="M4.5 11.5H14a5 5 0 015 5v1.5"/>',
 plus:'<path d="M12 5.5v13M5.5 12h13"/>'});
const neuf3=()=>{S.quest=S.quest||[];S.liens3=S.liens3||[];S.pv=S.pv||{f:'tout',t:'fort'}};

/* ---------- §7 recherche ---------- */
/* même lettres que norm(), plus les hamzas posées sur ya et waw (صائم = صايم) */
const nf=s=>norm(String(s).normalize('NFD').replace(/[\u0653-\u0655]/g,''));
const rac=w=>/^[a-z]/.test(w)?w.replace(/^(.{3,})[sx]$/,'$1').replace(/^(.{4,})h$/,'$1'):w.replace(/^[وف]?(?:ال|لل|بال)(?=.{2})/,'');
const lst=s=>nf(s).split(' ').filter(Boolean).map(rac);
/* mots sans sujet, en français, anglais et arabe */
const VIDE3=new Set(lst(`la le les de des du d un une et en sur au aux ce cet cette ces al as at ar an ad ach comment que quoi quel quelle quels quelles qu est c l s n t j m
 video videos lecon lecons cours extrait conseil conseils quand tu es je suis il elle on nous vous ils elles mon ma mes ton ta tes son sa ses moi toi veux voudrais cherche trouver trouve peut peux puis faut faire fait dois doit doivent si ou ne pas plus pendant avec dans pour par qui dont savoir connaitre sujet propos parle parler explique expliquer regle regles statut avoir a ai as ont sont etre y meme aussi apres avant dois lors
 the a an of in on to for and or is are be do does can when while during what how why who you i my your about video lesson with if it ruling
 في من على عن ما ماذا هل كيف متى او هو هي الى مع عند اثناء خلال فيديو درس حكم اذا كنت انت انا هذا هذه التي الذي و يا لا
 livre kitab book كتاب باب شرح`));
const FAIBLE=new Set(lst('ibn ben bin abd abou abu cheikh chaykh sheikh shaykh الشيخ شيخ ابن بن عبد ابو')); /* seuls, ils ne disent pas qui */
/* table français, anglais, arabe : [nom montré, mots liés, matière entière ?]. À relire par un arabophone. */
const CONS=[
 ['jeûne','jeûne jeûner jeûneur jeûneuse jeûnes fast fasting siyam siyem sawm saoum iftar صيام صوم صائم صائمين مفطر مفطرات فطور يصوم'],
 ['Ramadan','ramadan ramadhan ramazan رمضان'],
 ['Hajj','hajj hadj haj hadjj hadji pèlerinage pèlerin pilgrimage pilgrim arafat arafa ihram tawaf mina mouzdalifa حج حاج حجاج عرفة عرفات إحرام طواف'],
 ['’Oumra','oumra omra umrah umra عمرة'],
 ['prière','prière prier prie prières salat salah salate salaat namaz prayer pray praying rakat rakaa صلاة صلوات يصلي مصلي',"priere"],
 ['ablutions','ablution ablutions woudou wudu wudhu wodou وضوء نواقض'],
 ['purification','purification purifier tahara taharah toilettes istinja ghousl ghusl طهارة استنجاء غسل'],
 ['aumône','aumône aumônes sadaqa sadaka charity charité صدقة صدقات'],['zakat','zakat zakah zakaat zaket زكاة'],
 ['Coran','coran quran koran qoran sourate sourates surah sura verset versets قرآن سورة آية آيات'],
 ['invocation','invocation invocations invoquer doua dua douaa duaa supplication دعاء أدعية أدعو'],['dhikr','dhikr zikr dikr evocation ذكر أذكار'],
 ['tawhîd','tawhid tawheed tauhid unicité monothéisme توحيد'],['foi','foi iman imane faith belief إيمان'],
 ['divorce','divorce divorcer talaq طلاق'],['mariage','mariage marier mari épouse époux nikah marriage زواج نكاح'],
 ['parents','parents parent mère père mother father والدين آباء أبوين'],['enfants','enfants enfant fils fille children child kids أولاد أبناء أطفال'],
 ['mort','mort mourir décès death die موت وفاة ميت'],['tombe','tombe tombeau grave barzakh قبر قبور'],
 ['paradis','paradis paradise jannah janna jenna جنة'],['enfer','enfer hell jahannam جهنم نار'],['Résurrection','résurrection resurrection qiyama jugement قيامة'],
 ['péché','péché péchés sin sins معصية ذنب ذنوب معاصي'],['repentir','repentir tawba tawbah repent repentance pardon توبة استغفار'],
 ['héritage','héritage hériter héritier inheritance mirath farâid ميراث مواريث فرائض مناسخة'],
 ['pluie','pluie rain istisqa استسقاء مطر'],['istikhâra','istikhara istikharah استخارة'],['tarâwîh','tarawih taraweeh تراويح'],
 ['prosternation','prosternation sujud soujoud sajda سجود'],['voyage','voyage voyager voyageur voyageuse voyages raccourcir raccourcit raccourcie travel traveller traveler travelling safar musafir qasr سفر مسافر مسافرين يسافر سافر قصر يقصر'],['maladie','malade maladie malades sick illness مرض مريض'],['piqûre','piqûre piqûres injection إبر إبرة حقنة'],
 ['oubli','oubli oublier oublié oublie forget نسيان نسي'],['rumeur','rumeur rumeurs rumor إشاعة إشاعات شائعات'],
 ['grammaire','grammaire nahw nahou grammar نحو إعراب'],['vocabulaire','vocabulaire vocabulary مفردات'],['langue arabe','arabe arabic arabiya langue عربية لغة','arabe'],
 ['croyance','croyance aqida akida aqeeda aqeedah creed credo عقيدة','aqida'],['fiqh','fiqh fikh jurisprudence فقه','fiqh'],['hadith','hadith hadiths ahadith hadeeth حديث أحاديث','hadith'],
 ['tafsir','tafsir tafseer exégèse exegese تفسير','tafsir'],['Sira','sira sirah seerah seera biographie biography سيرة','sira'],['famille','famille family أسرة عائلة','famille'],
 ['comportement','comportement akhlaq akhlak caractère manners أخلاق آداب','comportement'],['au-delà','dela akhira akhirah hereafter آخرة','audela'],['Jâhiliyya','jahiliyya jahiliya جاهلية','jahiliyya']
].map(([k,w,m])=>({k,m,v:[...new Set(lst(w).filter(x=>x.length>1))]}));
const tete=(w,v)=>w===v||(v.length>=4&&w.length>v.length&&w.startsWith(v)&&w.length-v.length<=3);
const ici=(ws,t)=>ws.some(w=>t.v.some(v=>tete(w,v)));
/* lettres en trop, manquantes, changées ou inversées */
function ecart(a,b,mx){if(Math.abs(a.length-b.length)>mx)return 9;let p2=null,p=[...Array(b.length+1).keys()];for(let i=1;i<=a.length;i++){const c=[i];for(let j=1;j<=b.length;j++){c[j]=Math.min(p[j]+1,c[j-1]+1,p[j-1]+(a[i-1]===b[j-1]?0:1));if(p2&&i>1&&j>1&&a[i-1]===b[j-2]&&a[i-2]===b[j-1])c[j]=Math.min(c[j],p2[j-2]+1)}p2=p;p=c}return p[b.length]}
let FOIN3=null,DICO_S=null,MEMO={},LGS='';
/* en anglais, on cherche aussi dans le titre anglais */
const lgS=()=>{if(LGS!==J().lg){LGS=J().lg;FOIN3=DICO_S=null;MEMO={}}};const FO=()=>{lgS();if(FOIN3)return FOIN3;const o={};for(const v of[...VID,...SEG])o[v.id]={t:lst(v.fr+' '+v.ar+(LGS==='en'?' '+tx(v.fr):'')),b:v.b?lst(LIV[v.b].fr+' '+LIV[v.b].sub+' '+LIV[v.b].ar):[],s:lst(SAV[v.s].fr+' '+SAV[v.s].ar)};return FOIN3=o};
const dico=()=>{if(DICO_S)return DICO_S;const m=new Map();for(const c of CONS)for(const v of c.v)if(v.length>3)m.set(v,c);for(const s in SAV)for(const w of lst(SAV[s].fr+' '+SAV[s].ar))if(w.length>3&&!m.has(w))m.set(w,null);for(const f of Object.values(FO()))for(const w of[...f.t,...f.b])if(w.length>3&&!m.has(w)&&!VIDE3.has(w))m.set(w,null);return DICO_S=m};
/* phrase tapée → sujets compris, dans l'ordre : {k nom montré, v mots liés, m matière, s savant, o mots tapés} */
function comprendre(q){lgS();if(MEMO[q])return MEMO[q];
 const br=String(q).split(/\s+/).flatMap(x=>lst(x).map((w,i)=>({w,o:x})));let l=br.filter(x=>!VIDE3.has(x.w));if(!l.length)l=br;
 const T=[];
 /* un savant dit en deux mots ou plus : « ibn baz », « صالح الفوزان » */
 let mieux=null;for(const s in SAV)for(const nom of[SAV[s].fr,SAV[s].ar]){const N=lst(nom),h=l.filter(x=>N.some(n=>tete(n,x.w)||tete(x.w,n)||(x.w.length>4&&ecart(x.w,n,1)<=1)));if(h.length>1&&h.some(x=>!FAIBLE.has(x.w))&&h.length===new Set(h.map(x=>x.w)).size){const p=h.length/N.length+h.length;if(!mieux||p>mieux.p)mieux={s,h,p}}}
 if(mieux){T.push({k:SAV[mieux.s].fr,s:mieux.s,v:[],o:mieux.h.map(x=>x.o),i:l.indexOf(mieux.h[0])});l.forEach((x,i)=>{if(mieux.h.includes(x))x=null})}
 l.forEach((x,i)=>{if(mieux&&mieux.h.includes(x))return;if(FAIBLE.has(x.w)&&l.length>1)return;const w=x.w;
  let c=CONS.find(c=>c.v.includes(w)),mot=w,cor=0;
  if(!c&&!Object.values(FO()).some(f=>[...f.t,...f.b,...f.s].some(h=>h===w||(w.length>2&&h.startsWith(w))))){ /* mot inconnu : le plus proche */
   const mx=w.length>6?2:w.length>3?1:0;let b=null;if(mx)for(const[d,cc]of dico()){const e=ecart(w,d,mx);if(e<=mx&&(!b||e<b.e||(e===b.e&&cc&&!b.cc)))b={e,d,cc}}
   if(b){cor=1;c=b.cc||null;mot=b.d}}
  if(c){const d=T.find(t=>t.c===c);if(d){d.o.push(x.o);return}T.push({k:c.k,c,m:c.m,v:c.v,o:[x.o],i,cor})}
  else{const d=T.find(t=>t.v[0]===mot);if(d){d.o.push(x.o);return}T.push({k:cor?mot:x.o.replace(/^[«"'’(]+|[»"'’).,;:!?؟]+$/g,'')||x.o,v:[mot],o:[x.o],i,cor,lib:1})}});
 return MEMO[q]=T.sort((a,b)=>a.i-b.i)}
/* une vidéo parle d'un sujet si son titre (français ou arabe), son livre, ou sa matière entière le dit ; un nom tapé cherche aussi dans les savants */
const dit=(v,t)=>{const f=FO()[v.id];if(t.s)return v.s===t.s?3:0;const tl={v:t.v,};if(t.lib){const w=t.v[0],h=x=>x===w||(w.length>2&&x.startsWith(w));return f.t.some(h)?3:f.b.some(h)?2:f.s.some(h)?2:0}return ici(f.t,tl)?3:ici(f.b,tl)?2:t.m&&v.m===t.m?1:0};
const passe=(v,M)=>{const f=S.filt;return(!M||v.m===M)&&(!f.b||v.b===f.b)&&(!f.s||v.s===f.s)&&(f.du==null||(v.d>=DUR[f.du][1]&&v.d<DUR[f.du][2]))&&(!f.v||v.c==='V')&&(!f.tr||v.tr)&&(!f.niv||(v.b&&LIV[v.b].niv===f.niv))&&(!window.D4||!D4.passe||D4.passe(v))};
function chercher3(T,M){const n=T.length,o=[];for(const v of tri([...VID,...SEG])){if(!passe(v,M))continue;const p=T.map(t=>dit(v,t));if(p.some(x=>x))o.push({v,p,q:p.filter(x=>x).length,s:p.reduce((a,b)=>a+b,0)})}
 o.forEach((x,i)=>x.i=i);const par=l=>l.sort((a,b)=>b.s-a.s||a.i-b.i).map(x=>x.v);
 if(n<2)return[{ks:T,l:par(o)}];
 const S1=[{ks:T,l:par(o.filter(x=>x.q===n)),tous:1}],pris=new Set(S1[0].l);
 if(n>2){const g={};for(const x of o)if(x.q>1&&x.q<n){const k=x.p.map((y,i)=>y?i:'').join('');(g[k]=g[k]||[]).push(x)}for(const k of Object.keys(g).sort((a,b)=>b.length-a.length)){const l=par(g[k]);l.forEach(v=>pris.add(v));S1.push({ks:[...k].map(i=>T[i]),l})}}
 T.forEach((t,i)=>S1.push({ks:[t],l:par(o.filter(x=>x.p[i]&&!pris.has(x.v)).map(x=>({...x,s:x.p[i]}))) }));
 return S1}
/* mots trouvés, surlignés dans le titre */
const surl=(txt,T)=>String(txt).split(/([\p{L}\p{N}\p{M}’'ʿʾ]+)/u).map((p,i)=>i%2&&T.some(t=>t.s?false:t.lib?lst(p).some(w=>w===t.v[0]||(t.v[0].length>2&&w.startsWith(t.v[0]))):ici(lst(p),t))?`<mark>${esc(p)}</mark>`:esc(p)).join('');
/* la question à laquelle la vidéo répond, tirée du titre. Rien si le titre ne la dit pas, ou s'il est déjà une question. Texte à relire. */
const QST={v11:'Peut-on prendre une piqûre antidouleur ou un antibiotique en intraveineuse quand on jeûne ?',v6:'Comment et où fait-on la prière pour demander la pluie ?',v7:'Quel est le mérite de l’aumône ?',v8:'Pourquoi est-il dangereux de répandre des rumeurs ?',v18:'Quelle est la différence entre l’islam et la foi ?',v20:'Que faire contre les pensées qui reviennent sans cesse ?',v21:'Peut-on croire aux mauvais présages ?',v22:'Peut-on invoquer Allah contre ses enfants ?',v24:'Comment le Prophète ﷺ a-t-il fait le Hajj ?',v30:'Que devient l’héritage si un héritier meurt avant le partage ?',r43:'Qu’est-ce qui annule les ablutions ?',r17:'Comment se purifier après les toilettes ?',e216:'Que veut dire la sourate al-Ikhlâs ?',e204:'Que veut dire « oumma » dans le Coran ?',e174:'Quels sont les méfaits du divorce ?',e184:'Comment faire l’istikhâra ?',jeune1x1:'Qu’est-ce qui annule le jeûne ?',jeune1x2:'Quelles choses annulent le jeûne ?',jeune1x3:'À quelles conditions le jeûne est-il annulé ?',priere1x1:'Que faire après une prière oubliée ?',priere1x4:'Que faire si on ne sait plus combien de prières on a manquées ?'};
/* une question qui répète le titre n'apprend rien : on ne la montre pas */
{const G=/^(veut|dire|alla|fait|peut|prop|exis)/,r=t=>lst(t).filter(w=>w.length>2&&!VIDE3.has(w)&&!G.test(w)).map(w=>w.slice(0,4));for(const i in QST){const v=V(i),T=v?r(v.fr):[],Q=r(QST[i]);if(!v||Q.filter(w=>T.includes(w)).length>=Q.length*.6)delete QST[i]}}
const qLigne=id=>QST[id]?`<span class="qst">${ic('quest')}<i>${esc(QST[id])}</i></span>`:'';
function row3(v,T,sq){const L=J().lg,fr=surl(L==='fr'?v.fr:tx(v.fr),T),ar=L!=='ar'&&!/<mark>/.test(fr)?surl(v.ar,T):'',liv=!/<mark>/.test(fr+ar)&&v.b&&T.some(t=>!t.s&&dit(v,t)===2)?LIV[v.b].fr:'';
 return `<div class="row r3"><a class="row" href="${lk(v)}" style="padding:0;flex:1;min-width:0">${th(v)}<span class="mid"><b class="t2"${L==='fr'?'':` lang="${L}"`}>${fr}</b>${/<mark>/.test(ar)?`<span class="s ar">${ar}</span>`:''}${liv?`<span class="s">Livre : ${esc(liv)}</span>`:''}<span class="s">${esc(SAV[v.s].fr)} · <span class="nwr">${dur(v.d)}</span>${badge(v)}</span>${sq?'':qLigne(v.id)}</span></a>${sq?'':`<button class="ib${kept(v.id)?' on':''}" data-act="keep" data-id="${v.id}" aria-label="${kept(v.id)?'Gardé, changer':'Garder pour plus tard'}">${ic('keep')}</button>`}</div>`}
const PAGE3=6;let vus3={};
const bloc3=(l,T,k)=>{const n=vus3[k]?l.length:Math.min(l.length,l.length===PAGE3+1?l.length:PAGE3);return`<div class="list">${l.slice(0,n).map(v=>row3(v,T)).join('')}</div>${l.length>n?`<button class="btn t" data-act="plus3" data-k="${k}">Voir les ${l.length-n} autres${ic('down')}</button>`:''}`};
ACT.plus3=d=>{vus3[d.k]=1;$('#exb').innerHTML=exBody()};
const mot3=t=>t.lib?`<bdi lang="">${esc(t.k)}</bdi>`:`<bdi>${esc(t.k)}</bdi>`;
const cle3=t=>t.s||t.k.toLowerCase();
const qGardee=q=>S.quest.find(x=>nf(x.q)===nf(q));
exBody=function(){neuf3();const m=S.mat,q=S.q.trim();let h=puces();
 if(!active())return h+questHaut()+corps(m);
 if(!q){let r=results();return h+(r.length?`<h2>${r.length} leçon${r.length>1?'s':''}${m?' · '+MAT[m].fr:''}<button data-act="fclear">Tout effacer</button></h2>${list(r)}`:empty('search','Rien avec ces filtres.',m?'Matière choisie : '+MAT[m].fr+'.':'',`<button class="btn" data-act="fclear">Tout effacer</button>`))}
 const T=comprendre(q),n=T.length,aff=nAff();
 h+=`<div class="cmp3"><span class="s">Compris :</span>${T.map((t,i)=>`<button class="chip" data-act="motx" data-i="${i}" aria-label="Enlever : ${esc(t.k)}">${mot3(t)}${ic('x')}</button>`).join('')}</div>`;
 let M=m,R=chercher3(T,M);const compsDe=M=>aff?[]:CMP.filter(c=>(!M||c.m===M)&&T.every(t=>!t.s&&(ici(lst(c.fr+' '+c.ar+' '+c.kw.join(' ')),t)||(t.lib&&lst(c.fr+' '+c.ar).some(w=>w.startsWith(t.v[0]))))));
 let cs=compsDe(m),tot=R.reduce((a,x)=>a+x.l.length,0);const videM=!!(m&&!tot&&!cs.length);if(videM){M=null;R=chercher3(T,M);cs=compsDe(null);tot=R.reduce((a,x)=>a+x.l.length,0)}
 const sv=aff||M?[]:Object.keys(SAV).filter(s=>T.some(t=>t.s===s||(t.lib&&lst(SAV[s].fr+' '+SAV[s].ar).some(w=>w===t.v[0]||(t.v[0].length>2&&w.startsWith(t.v[0])))))).slice(0,4);
 const ms=aff?[]:[...new Set(T.flatMap(t=>t.m?[t.m]:t.c&&n===1?matDe(mots(t.o[0]).length?[mots(t.c.v[0])[0]]:[]):[]))].filter(x=>x!==M).slice(0,3);
 if(videM&&(tot||cs.length||sv.length||ms.length))h+=`<p class="s ail">${ic('search')}Rien dans « ${MAT[m].fr} ». Voici le reste.</p>`;
 const mh=ms.length?`<h2>${ms.length>1?'Matières':'Matière'}</h2><div class="list">${ms.map(x=>`<a class="set mres" href="#${x==='coran'?'coran':'sujet-'+x}">${ic(MAT[x].ic)}<span class="mid"><b class="t2">${MAT[x].fr}</b><br><span class="s">${MAT[x].d}</span></span>${ic('right')}</a>`).join('')}</div>`:'',
  sh=sv.length?`<h2>${sv.length>1?'Savants':'Savant'}</h2><div class="list">${sv.map(savRow3).join('')}</div>`:'',ch=cs.length?`<h2>Compilations</h2><div class="list">${cs.map(compRow).join('')}</div>`:'';
 if(n<2)h+=mh+sh+ch;
 if(!tot&&!cs.length&&!sv.length&&!ms.length)return h+empty('search','Rien trouvé pour ces mots.','',n>1?`<button class="btn" data-act="unmot">Essayer avec un seul mot</button><button class="btn t" data-act="fclear">Tout effacer</button>`:`<button class="btn" data-act="fclear">Tout effacer</button>`)+garderQ(q);
 if(n>1&&!R[0].l.length&&tot)h+=`<p class="s ail">${ic('search')}Aucune vidéo de cet essai ne parle ${n===2?'des deux':'de tout'}. Voici ce qui s’en approche.</p>`;
 for(const x of R){if(!x.l.length)continue;const kk=x.ks.map(cle3).join('+');
  h+=`<h2 class="sec3">${n<2?`<span>${x.l.length} leçon${x.l.length>1?'s':''}${M?' · '+MAT[M].fr:''}</span><button data-act="fclear">Tout effacer</button>`:`<span>Parle ${x.tous?(n===2?'des deux':'de tout'):x.ks[0].s&&x.ks.length<2?'':'de'} : ${x.ks.map(mot3).join(' + ')}</span><span class="s">${x.l.length}</span>`}</h2>${bloc3(x.l,x.ks,kk)}`.replace('Parle  : ','Avec : ')}
 if(n>1)h+=ch+sh+mh+`<button class="btn t" data-act="fclear" style="margin-top:.5rem">Tout effacer</button>`;
 return h+garderQ(q)};
const corps=m=>{let h='';if(m){const n=VID.filter(v=>v.m===m&&v.nw).length,k=vuesM(m).length;
  h+=`<div class="etat"><span class="mid"><b class="t2">${MAT[m].fr}</b><span class="s">${MAT[m].d}</span></span><a class="chip" href="#sujet-${m}">Tout voir${ic('right')}</a><span class="s ln">${n?n+' nouvelle'+(n>1?'s':'')+' cette semaine · ':''}<b class="${k?'vues':''}">${k?ic('check'):''}${vuesTxt(k)}</b></span></div>`}
 return h+tirHtml(m)+`<h2>Rayons</h2>${rayons()}`};
ACT.motx=d=>{const T=comprendre(S.q.trim()),r=T.filter((t,i)=>i!==+d.i);S.q=r.flatMap(t=>t.o).join(' ');vus3={};render()};
ACT.unmot=()=>{const T=comprendre(S.q.trim()),b=T.map(t=>[t,chercher3([t],null)[0].l.length]).sort((a,b)=>b[1]-a[1])[0][0];S.q=b.o[0];render()};
/* §11.2 Mes questions */
const garderQ=q=>q.length<3?'':`<div class="gq">${qGardee(q)?`<a class="chip" href="#questions">${ic('check')}Question gardée</a>`:`<button class="chip" data-act="gardeQ">${ic('quest')}Garder cette question</button>`}</div>`;
ACT.gardeQ=()=>{const q=S.q.trim();if(!qGardee(q))S.quest.unshift({q,o:jourCle()});$('#exb').innerHTML=exBody();toast('Question gardée. Durus te prévient si une vidéo y répond.')};
ACT.oteQ=d=>{S.quest.splice(+d.i,1);render()};
ACT.redemande=d=>{const x=S.quest[+d.i];if(!x)return;S.q=x.q;S.mat=null;S.filt={};location.hash='#explorer'};
/* une nouvelle vidéo répond si son titre parle de tous les sujets de la question. L'écran Aujourd'hui peut s'en servir pour « Pour demain ? ». */
const reponseQ=x=>{if(x.non)return null;const T=comprendre(x.q);return tri(VID.filter(v=>v.nw&&!S.done[v.id]&&!kept(v.id)&&!(filJr()&&filJr().pas.some(p=>p.id===v.id))&&T.every(t=>dit(v,t)>1)))[0]||null};
function reponseAUneQuestion(){neuf3();for(let i=0;i<S.quest.length;i++){const v=reponseQ(S.quest[i]);if(v)return{v,i,q:S.quest[i].q}}return null}
const repCarte=r=>`<article class="card repq"><p class="s okl">${ic('quest')}Répond à ta question</p><p class="t2" lang="">« ${esc(r.q)} »</p>${`<div class="list">${row3(r.v,comprendre(r.q),1)}</div>`}<p class="t2">Pour demain ?</p><div class="pair"><button class="btn q" data-act="demQ" data-i="${r.i}" data-id="${r.v.id}">${ic('cal')}Oui, demain</button><button class="btn t" data-act="nonQ" data-i="${r.i}">Non merci</button></div></article>`;
ACT.demQ=d=>{ACT.setDay?ACT.setDay({id:d.id,d:'1'}):0;S.quest[+d.i].non=1;render()};ACT.nonQ=d=>{S.quest[+d.i].non=1;render()};
/* Aujourd'hui, sous le fil : une seule carte, seulement si une nouvelle vidéo répond à une question qu'il a gardée lui-même. */
{const av=SCR.aujourdhui;SCR.aujourdhui=()=>{const o=av(),i=o.html.indexOf('<div class="ba3">');if(S.first||!filJr()||i<0)return o;const r=reponseAUneQuestion();if(r)o.html=o.html.slice(0,i)+repCarte(r)+o.html.slice(i);return o}}
const questHaut=()=>{const r=reponseAUneQuestion(),n=S.quest.length;return(r?repCarte(r):'')+(n?`<a class="set mq3" href="#questions">${ic('quest')}<span class="mid"><b class="t2">Mes questions</b></span><span class="s">${n}</span>${ic('right')}</a>`:'')};
SCR.questions=()=>{neuf3();const r=reponseAUneQuestion();return{html:head('Mes questions')+(r?repCarte(r):'')+(S.quest.length?`<div class="list" style="margin-top:.75rem">${S.quest.map((x,i)=>`<div class="set"><button class="set mid" data-act="redemande" data-i="${i}" style="padding:0">${ic('search')}<span class="mid"><b class="t2" lang="">${esc(x.q)}</b></span></button><button class="ib" data-act="oteQ" data-i="${i}" aria-label="Enlever cette question">${ic('x')}</button></div>`).join('')}</div>`:empty('quest','Aucune question gardée.','Cherche quelque chose, puis « Garder cette question ».',`<a class="btn" href="#explorer">Chercher</a>`)),tab:'explorer',titre:'Mes questions'}};
{const av=SCR.explorer;SCR.explorer=()=>{neuf3();const o=av();o.html=o.html.replace('placeholder="Sujet, livre, savant"','placeholder="Ta question"');return o}}
document.addEventListener('input',e=>{if(e.target.id==='q')vus3={}},true);

/* ---------- la question avant la vidéo (3 s) et sous le titre ---------- */
let qT=0;const qVue={};
{const av=SCR.lecteur;SCR.lecteur=(id,mode)=>{neuf3();const o=av(id,mode);if(!V(id))return o;
 if(QST[id]){o.html=o.html.replace(/(<div class="inf">[\s\S]*?<p class="t1">[\s\S]*?<\/p>)/,(m)=>m+`<p class="qst gd">${ic('quest')}<i>${esc(QST[id])}</i></p>`);
  if(P.playing&&!(P.pos>.01)&&!qVue[id]&&(!window.__freeze||window.__quest)){P.playing=false;clearTimeout(qT);const fin=()=>{clearTimeout(qT);qVue[id]=1;if(route().n==='lecteur'&&P.id===id&&!P.ended){P.playing=true;render()}else qVue[id]=0};ACT.qPasse=fin;qT=setTimeout(fin,3000);
   o.html=o.html.replace('<div class="ov">',`<button class="qav" data-act="qPasse" aria-label="Commencer la vidéo"><span>${ic('quest')}<b>${esc(QST[id])}</b></span><i></i></button><div class="ov">`)}}
 if(S.lien1&&S.lien1===id&&!S.lienRegle)o.html=o.html.replace(/<\/div>\s*$/,`<a class="set lga" href="#liens">${ic('link')}<span class="mid s">Ouvrir ces liens directement ?</span>${ic('right')}</a></div>`);
 return o}}

/* ---------- §8 liens reçus ---------- */
const feuilleL=(icn,t,s,b)=>sheet(`<div class="flien">${ic(icn)}<b class="t1">${t}</b>${s?`<p class="s">${s}</p>`:''}${b}</div>`);
const FER=`<button class="btn" data-act="closeSheet">Fermer</button>`;
function lienRecu(u){neuf3();const m=String(u).match(/(?:youtu\.be\/|[?&]v=|\/shorts\/|\/live\/)([\w-]{11})/);
 if(!m){feuilleL('link','Durus ouvre seulement les vidéos.','',FER);return}
 if(S.off){const v=Object.keys(YT).find(i=>YT[i]===m[1]&&S.dl[i]===100);if(!v){if(!S.liens3.some(x=>x.u===m[1]))S.liens3.unshift({u:m[1],o:jourCle()});save();feuilleL('nuageoff','Sans Internet.','Le lien est gardé pour plus tard.',`${FER}<a class="btn t" href="#fil">Voir dans Mon fil</a>`);return}}
 const id=Object.keys(YT).find(i=>YT[i]===m[1]);
 if(id){if(S.lien1==null)S.lien1=id;save();location.hash='#lecteur-'+id;return}
 feuilleL('bouclier','Cette vidéo n’est pas dans Durus.','Sa chaîne n’est pas dans la liste vérifiée, ou la vidéo est trop récente.',`${FER}<a class="btn cont" href="#dehors">Ouvrir quand même</a>`)}
ACT.lien=d=>{if(d.c==='hors')S.off=true;setTimeout(()=>{if(d.c==='hors')render();lienRecu({dans:'https://youtu.be/'+YT.v6,pas:'https://youtu.be/xxxxxxxxxxx',hors:'https://youtu.be/xxxxxxxxxxx',liste:'https://www.youtube.com/@exemple'}[d.c])},0)};
ACT.lienG=d=>{const x=S.liens3[+d.i];if(!x)return;if(!S.off)S.liens3.splice(+d.i,1);setTimeout(()=>{render();lienRecu('https://youtu.be/'+x.u)},0)};ACT.lienX=d=>{S.liens3.splice(+d.i,1);render()};
SCR.dehors=()=>{if(P.playing)P.playing=false;return{tabs:false,flush:true,titre:'Hors de Durus',html:`<div class="hd3"><span>${ic('bouclier')}Hors de Durus · non vérifiée</span></div><div class="pl"><span class="th" style="background:#0A1415"></span><div class="ov"><button class="ib tl" data-act="back" aria-label="Fermer la vidéo">${ic('down')}</button><span class="big">${ic('play')}</span></div></div><div class="inf"><p class="t1">Vidéo YouTube</p><p class="s" style="margin:.5rem 0 1rem">Durus ne connaît pas cette vidéo. Il ne propose rien autour d’elle.</p><span class="tag ex">Exemple : la vraie vidéo s’ouvre ici</span></div>`}};
{const av=SCR.fil;SCR.fil=()=>{neuf3();const o=av();if(S.filTab==='venir'&&S.liens3.length)o.html=o.html.replace(/(<div class="seg"[\s\S]*?<\/div>)/,m=>m+`<h2>Liens gardés</h2><div class="list">${S.liens3.map((x,i)=>`<div class="set"><button class="set mid" data-act="lienG" data-i="${i}" style="padding:0">${ic('link')}<span class="mid"><b class="t2">Lien YouTube</b><br><span class="s">${S.off?'Attend Internet':'Prêt à ouvrir'}</span></span></button><button class="ib" data-act="lienX" data-i="${i}" aria-label="Enlever ce lien">${ic('x')}</button></div>`).join('')}</div>`);return o}}
/* aide : deux cartes, dessins simples */
const TEL=(i,cap)=>`<figure><svg viewBox="0 0 72 96" aria-hidden="true"><rect x="8" y="3" width="56" height="90" rx="9" class="a"/>${i}</svg><figcaption>${cap}</figcaption></figure>`;
SCR.liens=()=>{const D1=TEL('<rect x="15" y="12" width="42" height="24" rx="3" class="b"/><path d="M33 19l8 5-8 5z" class="c"/><rect x="24" y="48" width="24" height="16" rx="8" class="d"/><path d="M31 58c0-4 3-5 8-5m-3-3l3 3-3 3" class="e"/>','Partager'),
 D2=TEL('<path d="M8 50h56v34a9 9 0 01-9 9H17a9 9 0 01-9-9z" class="b"/><rect x="16" y="60" width="16" height="16" rx="5" class="d"/><path d="M20.500 68.500l2.700 2.700 5-6" class="e"/><rect x="40" y="60" width="16" height="16" rx="5" class="f"/>','Durus'),
 E1=TEL('<path d="M16 17h22" class="t"/><rect x="14" y="28" width="44" height="13" rx="4" class="b"/><rect x="14" y="46" width="44" height="13" rx="4" class="d"/><path d="M19 52.500h20" class="e"/>','Ouvrir par défaut'),
 E2=TEL('<path d="M16 17h22" class="t"/><rect x="14" y="60" width="44" height="14" rx="7" class="d"/><path d="M36 63.500v7M32.500 67h7" class="e"/>','Ajouter un lien'),
 E3=TEL('<path d="M16 17h22" class="t"/><rect x="14" y="30" width="11" height="11" rx="3" class="d"/><path d="M17 35.500l2 2 3.500-4" class="e"/><path d="M30 35.500h24" class="t"/><rect x="14" y="48" width="11" height="11" rx="3" class="d"/><path d="M17 53.500l2 2 3.500-4" class="e"/><path d="M30 53.500h20" class="t"/>','Tout cocher');
 return{tab:'aujourdhui',titre:'Ouvrir les liens YouTube',html:head('Ouvrir les liens YouTube')+`<section class="card aid3"><h2>Le plus simple<span class="tag">Aucun réglage</span></h2><p>Dans YouTube : Partager, puis Durus.</p><div class="figs">${D1}${ic('right')}${D2}</div></section>
 <section class="card aid3"><h2>Toujours avec Durus${S.lienRegle?`<span class="s okl">${ic('ok')}Réglé</span>`:''}</h2><p>Un lien YouTube touché s’ouvre ici.</p><div class="figs">${E1}${E2}${E3}</div><p class="s ytb">${ic('phone' in ICONS?'phone':'play')}Si YouTube est installé : dans son réglage « Ouvrir par défaut », éteins d’abord « Ouvrir les liens compatibles ».</p><button class="btn${S.lienRegle?' q':''}" data-act="lienRegl">${S.lienRegle?'Revoir le réglage':'Ouvrir le réglage'}</button></section>`}};
ACT.lienRegl=()=>sheet(`<div class="flien"><span class="tag ex">Essai de la maquette</span><b class="t1">Ici, Android ouvre son réglage.</b><p class="s">Dans la vraie application, Durus voit tout seul si c’est fait.</p><button class="btn" data-act="lienFait">C’est fait</button><button class="btn t" data-act="closeSheet">Pas maintenant</button></div>`);
ACT.lienFait=()=>{S.lienRegle=1;closeSheet();setTimeout(render,0)};

/* §11.3 widget de l'écran d'accueil du téléphone : aperçu */
SCR.widget=()=>{if(!S.first)monFil();const p=(suivant()||{}).p,v=p&&p.t!=='m'?V(p.id):null,k=S.first?null:suivant();return{tab:'aujourdhui',titre:'Sur l’écran d’accueil',html:head('Sur l’écran d’accueil')+`<p class="s" style="margin-top:.375rem">Le pas suivant, sans ouvrir l’application. Il ne sonne pas.</p><div class="ecr3"><div class="wid3">${k?`<span class="s">Aujourd’hui · ${k.min} min</span><b class="t2 clip3">${esc(nomPas(p))}</b><a class="btn${v?' play':''}" href="${k.href}">${ic(v?'play':'cards')}Commencer</a>`:`<b class="t2">C’est fini pour aujourd’hui.</b>`}</div><div class="apps3">${'<i></i>'.repeat(4)}</div></div><p class="s" style="margin-top:.75rem"><span class="tag ex">Aperçu</span></p>`}};
/* essais de la maquette : un groupe par sujet, avec ceux de la maquette 4 (D4.essais {g,i,titre,jouer}) */
/* qui se déplient, noms courts. Une ligne inconnue va dans le dernier groupe. */
const GESS=[['Aujourd’hui',['matin','essPetit','essFini','essRetour','essBlancs','ramadan','essMaj','#widget']],
 ['Chemin',[]],
 ['Cartes',['#cartes','essCarte1','essCarte2','essCarte3','essCarte4','ess50','essDeb']],
 ['Sans regarder',[]],
 ['Livre d’arabe',[]],
 ['Vidéos',['essSans','#lecteur-v6-refus']],
 ['Coran et savants',['#savant-rabi-fiabilite','#savant-uthaymin']],
 ['Recherche et liens',['essaiQ','essaiR','lien:dans','lien:pas','lien:liste','lien:hors']],
 ['Emporter',[]],
 ['Thèmes',[]],
 ['Toute l’application',['deux','seed','reset']]];
const NESS={matin:'Première ouverture du jour',essCarte1:'Phrase longue',essCarte2:'Sans image',essCarte3:'Mot seul',essCarte4:'Son seul',essDeb:'Débutant, 40 mots connus',essPetit:'Petit jour',essFini:'Fil fini',essMaj:'Mise à jour prête',essSans:'Vidéo sans texte','#lecteur-v6-refus':'Panne de YouTube','#cartes':'Une séance normale',seed:'Après 3 semaines',reset:'Premier jour'};
const essO=new Set();document.addEventListener('toggle',e=>{const d=e.target.closest&&e.target.closest('.ess3');if(d)essO[d.open?'add':'delete'](d.dataset.g)},true);
function rangeEssais(h){const i=h.indexOf('<h2>Essai de la maquette</h2>');if(i<0)return h;const t=document.createElement('template');t.innerHTML=h.slice(i);const l=t.content.querySelector('.list'),m={};
 for(const e of[...l.children]){const k=e.getAttribute('href')||e.dataset.act+(e.dataset.c?':'+e.dataset.c:'');if(NESS[k])e.querySelector('b').textContent=NESS[k];m[k]=e.outerHTML}
 const G=GESS.map(([n,ks])=>[n,[...ks.filter(k=>m[k]).map(k=>{const x=m[k];delete m[k];return x}),...D4.essais.map((e,i)=>e.g===n?`<button class="set" data-act="ess4" data-i="${i}">${e.h||ic(e.i)}<span class="mid"><b class="t2">${e.titre}</b></span>${ic('right')}</button>`:'').filter(Boolean)]]);G[G.length-1][1].unshift(...Object.values(m));
 return h.slice(0,i)+`<h2>Essai de la maquette</h2><div class="plis" style="margin-top:0">${G.map(([n,x],k)=>`<details class="pli3 ess3" data-g="${k}"${essO.has(String(k))?' open':''}><summary><b class="t2">${n}</b><span class="s">${x.length}</span>${ic('down')}</summary><div class="list">${x.join('')}</div></details>`).join('')}</div>`}
{const av=SCR.reglages;SCR.reglages=()=>{const o=av(),ln=(a,i,t,s)=>`<${a[0]==='#'?`a class="set" href="${a}"`:`button class="set" ${a}`}>${ic(i)}<span class="mid"><b class="t2">${t}</b>${s?`<br><span class="s">${s}</span>`:''}</span>${ic('right')}</${a[0]==='#'?'a':'button'}>`;
 o.html=rangeEssais(o.html.replace('<h2>Application</h2><div class="list">',m=>m+ln('#liens','link','Ouvrir les liens YouTube',S.lienRegle?'Réglé':'')+ln('#widget','grid','Sur l’écran d’accueil','Le pas suivant, en un geste'))
 .replace('<button class="set" data-act="reset">',m=>ln('data-act="lien" data-c="dans"','link','Lien : dans Durus')+ln('data-act="lien" data-c="pas"','bouclier','Lien : pas dans Durus')+ln('data-act="lien" data-c="liste"','layers','Lien : une chaîne')+ln('data-act="lien" data-c="hors"','nuageoff','Lien : sans Internet')+ln('data-act="essaiQ"','search','Chercher « le jeûne au Hajj »')+ln('data-act="essaiR"','quest','Une vidéo répond à ma question')+ln('#savant-rabi-fiabilite','bouclier','Savant avec critiques et réponses')+ln('#savant-uthaymin','savant','Savant sans données')+m));return o}}
ACT.essaiQ=()=>{S.q='une vidéo sur le jeûne quand tu es au Hajj';S.mat=null;S.filt={};location.hash='#explorer'};
ACT.essaiR=()=>{essaiBase();neuf3();S.quest=[{q:'une piqûre pendant le jeûne',o:jourCle()}];delete S.done.v11;delete S.plan.v11;vers('#aujourdhui')};

/* ---------- §10 savant ---------- */
const nb=(n,a,b)=>`${n} ${n>1?b:a}`;
const cpt=s=>{const c=PRV[s].c,k=t=>c.filter(x=>x.t===t).length;return{e:k('e'),c:k('c'),r:k('r'),o:k('o')}};
const comptes=s=>{const n=cpt(s);return[nb(n.e,'éloge','éloges'),nb(n.c,'critique','critiques'),nb(n.r,'réponse','réponses')].map(x=>`<span class="nwr">${x}</span>`).join(' · ')};
/* niv vide : niveau pas encore tranché. On ne montre alors ni niveau, ni « validé » : seulement les comptes. */
const nivTxt=p=>'Niveau '+p.niv,icNiv=p=>p.niv?(p.nc?'bang':'ok'):'bouclier';
const avert=p=>p.nc?`Validé, avec ${nb(p.nc,'critique','critiques')} sur un point`:'Validé par le projet Savants';
let savRow3=s=>PRV[s]?`<a class="set" href="#savant-${s}"><span class="nmp rq">${SAV[s].ar}</span><span class="mid"><b class="t2">${esc(SAV[s].fr)}</b><br><span class="s okl${PRV[s].nc?' avt3':PRV[s].niv?'':' neu3'}">${ic(icNiv(PRV[s]))}${PRV[s].niv?nivTxt(PRV[s])+' · ':''}${nb(cpt(s).e,'éloge','éloges')}${cpt(s).c?' · '+nb(cpt(s).c,'critique','critiques'):''}</span></span>${ic('right')}</a>`:savRow(s);
const savListe=q=>{const w=lst(q||''),l=Object.keys(SAV).filter(s=>{const N=lst(SAV[s].fr+' '+SAV[s].ar);return w.every(x=>N.some(n=>n.startsWith(x)||(x.length>3&&ecart(x,n.slice(0,x.length+1),1)<=1)))}).sort((a,b)=>(PRV[a]?PRV[a].niv||8:9)-(PRV[b]?PRV[b].niv||8:9));return l.length?`<div class="list">${l.map(savRow3).join('')}</div>`:empty('search','Aucun savant à ce nom.','','')};
SCR.savants=()=>({html:head('Savants')+matBar('-')+`<label class="field" style="margin:.5rem 0">${ic('search')}<input id="svq" type="search" placeholder="Un nom, en français ou en arabe" autocomplete="off" aria-label="Chercher un savant"></label><div id="svb">${savListe('')}</div>`,tab:'explorer',titre:'Savants'});
document.addEventListener('input',e=>{if(e.target.id==='svq')$('#svb').innerHTML=savListe(e.target.value)});
const ONG=[['lecons','Leçons'],['vie','Vie'],['fiabilite','Fiabilité']];
ACT.onglet=d=>{if(!PRV[d.s]&&d.t!=='lecons')return;const v=$('#view'),y=v.scrollTop,o=$('.ong3'),h=o?o.offsetTop:0;apres=()=>{v.scrollTop=Math.min(y,Math.max(0,h-4))};go('#savant-'+d.s+(d.t==='lecons'?'':'-'+d.t))};
const srcL=(u,cls)=>{if(!u)return'';let n=u.replace(/^https?:\/\/(www\.)?/,'').split('/')[0];return S.off?`<span class="lsrc gris">${ic('nuageoff')}<span>Voir la source<small>Demande Internet</small></span></span>`:`<a class="lsrc" href="${brut(u)}" target="_blank" rel="noopener noreferrer">${ic('link')}<span>Voir la source<small dir="ltr">${brut(n)}</small></span></a>`};
/* surligne un morceau exact ; le reste est recopié tel quel */
const apo=t=>String(t).replace(/'/g,'’');
/* recopié du dossier, en français : la traduction de l’interface n’y touche pas. En arabe, les noms et les titres connus suivent la table. */
const dn=t=>{t=apo(t);return D3dit(t)?`<span>${brut(t)}</span>`:`<span lang="fr">${brut(t)}</span>`};
const D3dit=t=>J().lg!=='fr'&&D3[J().lg][cle(t)]!=null;
/* « t. 13, p. 148 » : les mots de repérage suivent la langue ; le titre du livre reste tel quel */
const ouT=t=>{t=apo(t);const L=J().lg;if(L==='fr')return t;const d=D3[L][cle(t)];if(d!=null)return d;for(const[f,e,a]of OUM)t=t.replace(f,L==='en'?e:a);return t};
/* la traduction du dossier est en français : ailleurs, on le dit */
const trF=(t,h)=>J().lg==='ar'?'':`${J().lg==='fr'?'':'<p class="s tf3">Traduction française</p>'}<p class="tq" lang="fr" dir="ltr">${pas3(t,h)}</p>`;
const pas3=(t,h)=>{t=apo(t);const i=h?t.indexOf(apo(h)):-1;return(i<0?brut(t):brut(t.slice(0,i))+'<mark>'+brut(t.slice(i,i+h.length))+'</mark>'+brut(t.slice(i+h.length))).replace(/\n/g,'<br>')};
const jourFr=d=>{const m=/^(\d{4})-(\d\d)-(\d\d)$/.exec(d);return m?`${+m[3]}/${+m[2]}/${m[1]}`:d};
const typ=c=>c.t==='c'?(c.ds?'Critique · désaccord sur un avis':'Critique'):c.t==='r'?'Réponse':c.t==='o'?'Poste officiel':'Éloge';
const srcT=c=>`<p class="s sr3">${c.so?`<bdi ${/[\u0600-\u06ff]/.test(c.so)?'class="ar" lang="ar"':'lang="fr"'}>${brut(c.so)}</bdi><br>`:''}<bdi lang="${J().lg}">${brut(ouT(c.ou))}</bdi></p>`;
function carte3(c,L){const rep=c.t==='c'?L.filter(x=>x.ra.includes(c.n)):[];
 return `<article class="card cit3" data-n="${c.n}"><p class="ets"><span class="tag">${typ(c)}</span><span class="s">${c.d?/[a-zà-ÿ]{2}/.test(c.d)?dn(c.d):brut(jourFr(c.d)):'Date inconnue'}</span></p><p class="t2">${brut(apo(c.by))}</p>${c.q?`<p class="s">${c.q}</p>`:''}<p class="ar">${pas3(c.ar,c.ha)}</p>${trF(c.fr,c.hf)}${c.x?`<p class="s ctx"><b>Contexte</b> ${dn(c.x)}</p>`:''}${srcT(c)}${srcL(c.u)}</article>${c.t==='c'?`<div class="rep3">${rep.length?rep.map(r=>carte3(r,[])).join(''):`<p class="s nr3">${ic('reponse')}Réponse : non trouvée à ce jour.</p>`}</div>`:''}`}
/* après un filtre ou un tri : les filtres se rangent sous les onglets, et le résultat juste dessous */
const amene=()=>{const v=$('#view'),f=$('.flt3'),o=$('.ong3');if(!f)return;if(J().lg!=='fr')trad(v);const fix=getComputedStyle(o).position==='sticky'?o.offsetHeight+8:0;v.scrollTop+=f.getBoundingClientRect().top-v.getBoundingClientRect().top-fix;const r=$('.res3');if(r)r.classList.add('neuf')};
ACT.pvf=d=>{S.pv={...S.pv,f:S.pv.f===d.v?'tout':d.v};S.pvT=0;render();amene()};ACT.pvt=d=>{S.pv={...S.pv,t:d.v};render();amene()};ACT.pvTout=()=>{S.pvT=1;render()};
const pli=(t,l,n)=>l.length?`<details class="pli3"><summary><b class="t2">${t}</b><span class="s">${n||l.length}</span>${ic('down')}</summary><ul>${l.map(x=>`<li>${x}</li>`).join('')}</ul></details>`:'';
function fiab(s){const p=PRV[s],n=cpt(s),f=S.pv.f,L=p.c,par=S.pv.t;let h=(p.niv?`<div class="card niv3">${ic(icNiv(p))}<div><b class="t1">${nivTxt(p)}</b><p class="s">${p.niv===2?'Un poste officiel et l’éloge d’un très grand savant, ou deux éloges.':avert(p)}</p></div>${p.nc&&p.ph?`<p class="ph3">${dn(p.ph)}</p>`:''}<p class="t2 cp3">${comptes(s)}</p></div>`:`<div class="card niv3 neu3">${ic('bouclier')}<div><b class="t2">${comptes(s)}</b><p class="s">Chaque critique est montrée avec sa réponse, si elle a été trouvée.</p></div></div>`)+`
 <div class="flt3"><div class="chips wrap">${[['tout','Tout'],['e','Éloges'],['c','Critiques']].map(x=>`<button class="chip${f===x[0]?' on':''}" data-act="pvf" data-v="${x[0]}">${x[1]}</button>`).join('')}</div>
 <div class="seg tri3">${[['fort','Plus forts d’abord'],['date','Par date']].map(x=>`<button class="${par===x[0]?'on':''}" data-act="pvt" data-v="${x[0]}">${x[1]}</button>`).join('')}</div></div><div class="res3">`;
 const E=L.filter(c=>c.t==='o'||c.t==='e'),K=L.filter(c=>c.t==='c'),cs=l=>l.map(c=>carte3(c,L)).join('');
 const lot=(l,max)=>S.pvT||l.length<=max+1?cs(l):cs(l.slice(0,max))+`<button class="btn q" data-act="pvTout" style="margin-top:.75rem">Voir les ${l.length-max} autres${ic('down')}</button>`;
 if(par==='date'){const l=f==='tout'?[...E,...K]:f==='e'?E.filter(c=>c.t==='e'):K,d=l.filter(c=>c.k!=null).sort((a,b)=>a.k-b.k),i=l.filter(c=>c.k==null);
  if(d.length)h+=`<h2>Du plus ancien au plus récent</h2>`+cs(d);if(i.length)h+=`<h2>Date inconnue<span class="s">${i.length}</span></h2>`+lot(i,9)}
 else{if(f!=='c')h+=`<h2>${n.o&&f==='tout'?'Postes et éloges':'Éloges'}</h2>`+lot(f==='e'?E.filter(c=>c.t==='e'):E,f==='tout'?4:20);
  if(f!=='e'){h+='<h2>Critiques et réponses</h2>';h+=K.length?cs(K):`<p class="s vd3">Aucune critique trouvée à ce jour.</p>`}}
 return h+`</div><div class="plis">${pli('À ne pas confondre avec',p.hom.map(x=>`<bdi class="ar">${brut(x.n)}</bdi><br><span class="s">${dn(x.d)}</span>`))}${pli('Non confirmé',p.non.map(x=>dn(x)))}${pli('Où on a cherché',[...p.ou.map(x=>ic('check')+'<span>'+brut(x)+'</span>'),...p.pl.map(x=>ic('x')+'<span>Pas lu : </span>'+dn(x))])}</div>`}

/* ---------- Vie : frise ---------- */
const COURT={ibnbaz:{e1:'Le Coran, puis les sciences religieuses, à Riyad',p1:'Juge à al-Kharj',p2:'Professeur, institut de Riyad',p3:'Professeur, faculté de charia',p4:'Vice-président, Université de Médine',p5:'Président, Université de Médine',p6:'Président des directions de la fatwa',p7:'Grand mufti du royaume',v1:'Il perd la vue'},sfawzan:{p1:'Enseignant, institut de Riyad',p2:'Directeur, Institut de la magistrature',p3:'Comité permanent de la fatwa',p4:'Grand mufti du royaume',e2:'École Faysaliyya, Bouraydah',e1:'École d’ach-Chammâsiyya'},rabi:{e4:'Université islamique de Médine',p1:'Enseignant, institut de Médine',p2:'Professeur, faculté du hadith',p3:'Chef du département de la Sunna'}};
const court=(s,e)=>(COURT[s]||{})[e.id]||e.t;
const GRP={m:['Maîtres','g1'],i:['Instituts','g2'],p:['Métiers','g3'],v:['Épreuve','g4']};
const el3=(s,id)=>PRV[s].vie.el.find(e=>e.id===id);
const parent=(s,e)=>e.pd?el3(s,e.pd):null;
/* Règle de la frise. Un trait : début et fin connus (année exacte ou « vers »). Un point plein : une seule année connue.
   Un point creux : on sait seulement « après » ou « au plus tard ». Aucune année : pas sur la frise, dans la liste dessous. */
const sur3=c=>c==='exacte'||c==='vers';
const place=(s,e)=>{const a=e.a!=null&&sur3(e.ca)?e.a:null,b=e.b!=null&&sur3(e.cb)?e.b:null;if(a!=null&&b!=null&&!e.pt)return{a,b};const x=a??b;if(x!=null)return{a:x,pt:1};const y=e.a??e.b;return y==null?null:{a:y,pt:1,cr:1}};
const sansH=t=>t.replace(/ H$/,'').replace(/^\d{1,2}\/\d{1,2}\/(\d{4})$/,'$1');
const quand3=(s,e)=>{const p=parent(s,e);if(e.pt)return e.ta;if(e.ta&&e.tb)return`${sansH(e.ta)} → ${sansH(e.tb)}`;if(e.ta)return e.ca==='exacte'?`depuis ${sansH(e.ta)}`:sansH(e.ta);if(e.tb)return e.cb==='exacte'?`fini en ${sansH(e.tb).replace(/^fin /,'')}`:sansH(e.tb);return p?'':''};
const quandL=(s,e)=>{const p=parent(s,e);let t=e.pt?(/^début /.test(e.ta)?`Au début de ${e.ta.slice(6)}`:`En ${e.ta}`):e.ta&&e.tb?`${e.ca==='exacte'?'De ':'Début : '}${e.ta}${e.ca==='exacte'?' à ':' · fin : '}${e.tb}`:e.ta?`Début : ${e.ta} · fin inconnue`:e.tb?`Début inconnu · fin : ${e.tb}`:p?'Années inconnues':'Dates inconnues';if(p)t+=` · pendant : ${court(s,p)}`;return t};
/* l'axe se cale sur ce qui est daté, pas sur la naissance et la mort */
function axe3(pos){const an=pos.flatMap(o=>[o.x.a,o.x.b]).filter(x=>x!=null),m=Math.min(...an),M=Math.max(...an);let r;for(const p of[5,10,20,50]){const a=Math.floor((m-1)/p)*p,b=Math.max(a+2*p,Math.ceil((M-.3)/p)*p);r={a,b,p};if((b-a)/p<=8)break}if((r.b-r.a)/r.p>4&&(r.b-r.a)/r.p%2)r.b+=r.p;return r}
function vie(s){const p=PRV[s],V=p.vie,F=FICHE[s],pos=V.el.filter(e=>place(s,e)).map(e=>({e,x:place(s,e)})).sort((a,b)=>a.x.a-b.x.a||(a.x.b||0)-(b.x.b||0));
 const sans=V.el.filter(e=>!place(s,e)),gros=S.k>=1.8;
 let h=`<div class="nd3">${V.bd.map((b,i)=>`<button data-act="moment" data-s="${s}" data-k="b${i}"><i></i><span class="mid"><b>${b.t}</b><span class="s">${esc(b.v)}</span></span></button>`).join('')}</div>`;
 if(!gros&&pos.length){const A=axe3(pos),X=a=>Math.min(100,(a-A.a)/(A.b-A.a)*100),tk=[];for(let a=A.a;a<=A.b;a+=A.p)tk.push(a);const un2=tk.length>5;
  h+=`<div class="card fr3"><div class="axe" aria-hidden="true">${tk.map((a,i)=>un2&&i%2?'':`<span style="inset-inline-start:${X(a)}%">${a}</span>`).join('')}</div><div class="grl" aria-hidden="true">${tk.map(a=>`<i style="inset-inline-start:${X(a)}%"></i>`).join('')}</div>
  ${['i','m','p','v'].map(g=>{const l=pos.filter(o=>o.e.g===g);if(!l.length)return'';return`<p class="grs ${GRP[g][1]}">${GRP[g][0]}</p>${l.map(({e,x})=>`<button class="rg3 ${GRP[g][1]}" data-act="moment" data-s="${s}" data-k="${e.id}"><span class="nmx"><b>${esc(court(s,e))}</b><small>${quand3(s,e)}</small></span><span class="trx"><i class="${x.pt?x.cr?'crx':'ptx':'plein'}" style="inset-inline-start:${x.pt?X(x.a):Math.min(X(x.a),96)}%${x.pt?'':`;width:${X(x.b)-X(x.a)}%`}"></i></span></button>`).join('')}`}).join('')}
  <p class="s lgs">${[['plein','début et fin connus',o=>!o.x.pt],['ptx','une seule année connue',o=>o.x.pt&&!o.x.cr],['crx','avant ou après cette année',o=>o.x.cr]].filter(l=>pos.some(l[2])).map(l=>`<span><i class="${l[0]}"></i>${l[1]}</span>`).join('')}</p></div>`}
 else if(pos.length)h+=`<h2>Sa vie, par dates</h2><div class="list">${pos.map(o=>`<button class="set" data-act="moment" data-s="${s}" data-k="${o.e.id}"><span class="mid"><b class="t2">${esc(o.e.t)}</b><br><span class="s">${esc(quandL(s,o.e))}</span></span>${ic('right')}</button>`).join('')}</div>`;
 const M=sans.filter(e=>e.g==='m'),au=sans.filter(e=>e.g!=='m');
 if(M.length)h+=`<h2>Ses maîtres (années non trouvées)<span class="s">${M.length}</span></h2><div class="list">${M.map(e=>{const pr=parent(s,e);return`<button class="set mt3" data-act="moment" data-s="${s}" data-k="${e.id}"><span class="mid"><b class="t2">${esc(e.t)}</b><span class="s">${[e.mt&&cap(e.mt),pr&&'pendant : '+court(s,pr)].filter(Boolean).map(esc).join(' · ')}</span></span>${e.r?`<span class="tag">${e.r}</span>`:''}${ic('right')}</button>`}).join('')}</div>`;
 if(au.length)h+=`<h2>Études et métiers (années non trouvées)</h2><div class="chips wrap sd3">${au.map(e=>`<button class="chip" data-act="moment" data-s="${s}" data-k="${e.id}"><i class="${GRP[e.g][1]}"></i>${esc(court(s,e))}</button>`).join('')}</div>`;
 if(V.mf.length)h+=`<h2>Moments forts</h2><div class="list mf3">${V.mf.map((m,i)=>[m,i]).sort((a,b)=>(+(a[0].q.match(/\d{4}/)||[0])[0])-(+(b[0].q.match(/\d{4}/)||[0])[0])).map(([m,i])=>`<button class="set" data-act="moment" data-s="${s}" data-k="f${i}"><span class="mid">${m.q?`<b class="s">${esc(m.q)}</b><br>`:''}<span class="t2">${dn(m.t)}</span></span>${ic('right')}</button>`).join('')}</div>`;
 if(F&&F.bio&&F.bio.fr&&F.bio.fr.length)h+=`<h2>Biographie</h2><a class="card bio" href="#bio-${s}">${J().lg==='fr'?'':'<span class="s">Texte en français</span>'}<span class="clip3" lang="fr">${F.bio.fr.map(b=>brut(b.text)).join(' ')}</span><b class="t2">Lire la biographie${ic('right')}</b></a>`;
 return h+`<div class="plis">${pli('Pas trouvé à ce jour',V.nt.map(x=>dn(x)))}</div>`}
ACT.moment=d=>{const p=PRV[d.s];if(!p)return;const V=p.vie;let t,l=[],P1,tag='Vie',ar='',don=0;
 if(/^b\d/.test(d.k)){const b=V.bd[+d.k.slice(1)];t=b.t;l=[b.v];P1=b.p}
 else if(/^f\d/.test(d.k)){const m=V.mf[+d.k.slice(1)];t=m.t;don=1;l=[m.q||'Date inconnue'];P1=m.p;tag='Moment fort'}
 else{const e=el3(d.s,d.k);t=e.t;ar=e.ar;tag=e.g==='m'?'Maître':e.g==='i'?'Études':e.g==='p'?'Métier':'Vie';l=[quandL(d.s,e),e.l,e.mt&&'Ce qu’il a étudié : '+e.mt,e.du&&'Durée dite : '+e.du,e.dt,e.r];P1=e.p}
 sheet(`<p class="ets"><span class="tag">${tag}</span></p><p class="t1">${don?dn(t):esc(t)}</p>${ar&&J().lg!=='ar'?`<p class="ar" style="font-size:1.25rem;text-align:left">${ar}</p>`:''}<div class="ds3">${l.filter(Boolean).map(x=>`<p>${esc(x)}</p>`).join('')}</div>${P1.map(c=>`<div class="pr3"><p class="ar">${brut(c.ar)}</p>${trF(c.fr)}<p class="s"><b>${brut(apo(c.by))}</b></p>${srcT(c)}${srcL(c.u)}</div>`).join('')}<button class="btn" data-act="closeSheet" style="margin-top:1rem">Fermer</button>`)};
SCR.savant=(s,ong)=>{neuf3();const k=SAV[s];if(!k)return SCR.savants();const p=PRV[s],t=p&&ONG.some(o=>o[0]===ong)?ong:'lecons';
 let h=`<div class="top"><button class="ib" data-act="back" aria-label="Retour">${ic('back')}</button><span class="sp"></span><button class="chip${S.suiv[s]?' on':''}" data-act="suivre" data-s="${s}" style="margin-inline-end:.5rem">${S.suiv[s]?ic('check')+'Suivi':'Suivre'}</button></div><div class="calli rq" style="margin:.5rem 0 1rem">${k.ar}</div><h1>${esc(k.fr)}</h1>`;
 h+=p?`<p class="s okl${p.nc?' avt3':p.niv?'':' neu3'}" style="margin-top:.25rem">${ic(icNiv(p))}${!p.niv?'Éloges, critiques et réponses, avec leurs sources':p.nc?avert(p):'Vérifié par le projet Savants'}</p>`:`<p class="s okl" style="margin-top:.25rem">${ic('clock')}Preuves en cours de vérification.</p>`;
 h+=`<div class="seg ong3" role="tablist">${ONG.map(o=>`<button role="tab" aria-selected="${o[0]===t}" class="${o[0]===t?'on':''}" data-act="onglet" data-s="${s}" data-t="${o[0]}"${!p&&o[0]!=='lecons'?' disabled':''}>${o[1]}</button>`).join('')}</div>`;
 if(t==='vie')h+=vie(s);else if(t==='fiabilite')h+=fiab(s);
 else{const l=tri(VID.filter(v=>v.s===s&&!v.b)),bs=Object.keys(LIV).filter(b=>LIV[b].s===s),ex=SEG.filter(v=>v.s===s),first=tri([...VID.filter(v=>v.s===s&&!vu(v)&&v.k!=='r')])[0]||ex.find(v=>!vu(v))||l[0]||ex[0];
  if(first)h+=`<a class="btn play" href="#lecteur-${first.id}" style="margin-top:1rem">${ic('play')}Commencer par une leçon</a>`;
  if(bs.length)h+=`<h2>Ses livres</h2><div class="list">${bs.map(bookRow).join('')}</div>`;
  if(l.length)h+=`<h2>Ses leçons</h2>${list(l)}`;
  if(ex.length)h+=`<h2>${l.length?'Extraits':'Ses leçons'}</h2>${list(ex)}`;
  if(!first&&!bs.length)h+=empty('book','Aucune leçon de lui ici pour l’instant.','','')}
 return{html:h,tab:'explorer',titre:k.fr}};
SCR.sources=s=>{S.pv={f:'tout',t:'fort'};return SCR.savant(s,'fiabilite')};
