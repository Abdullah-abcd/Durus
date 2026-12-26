(function(){
/* jamais de vue décalée sur le côté, même après un rechargement */
try{history.scrollRestoration='manual'}catch(e){}
var droit=function(){if(scrollX)scrollTo(0,scrollY)};addEventListener('scroll',droit);addEventListener('pageshow',droit);
/* textes : repris tels quels de la maquette précédente */
var CAS=[
{id:'mot',p:'Mot',l:'mot + note',t:'mot',im:'photo1',ar:'بَابًا',fr:'un chapitre',ph:'اَلْيَوْمَ نَقْرَأُ <b class="v">بَابًا</b> جَدِيدًا',d:'Aujourd’hui, nous lisons un nouveau <b class="v">chapitre</b>.',n:'vient de <span class="ar" lang="ar">بَاب</span> · porte, chapitre'},
{id:'question',p:'Question',l:'question',t:'q',q:'Qu’est-ce que <span class="v">l’excellence</span> <small>(Ihsân)</small> ?',r:'<span class="v">L’excellence</span> est d’adorer Allah comme si tu Le voyais, bien que tu ne puisses pas Le voir, Lui te voit.',a:'أن تعبد الله كأنك تراه، فإن لم تكن تراه فإنه يراك',s:'Ibn Bâz, Leçons importantes, p. 19'},
{id:'liste',p:'Liste',l:'liste de 6',t:'l',q:'Quelles sont les six <span class="v">obligations</span> des ablutions ?',fr:['Se laver le visage, y compris se rincer la bouche et le nez.','Se laver les bras jusqu’aux coudes.','Passer les mains mouillées sur toute la tête, y compris les oreilles.','Se laver les pieds jusqu’aux chevilles.','Observer l’ordre de ces obligations.','Les exécuter sans interruption.'],ar:['غسل الوجه ومنه المضمضة والاستنشاق','غسل اليدين مع المرفقين','مسح جميع الرأس ومنه الأذنان','غسل الرجلين مع الكعبين','الترتيب','الموالاة']},
{id:'neuf',p:'Nouveau',l:'mot nouveau',t:'mot',nv:1,im:'photo2',ar:'نَكْتُبُ',fr:'nous écrivons',ph:'<b class="v">نَكْتُبُ</b> الدَّرْسَ فِي الدَّفْتَرِ',d:'<b class="v">Nous écrivons</b> la leçon dans le cahier.',n:'vient de <span class="ar" lang="ar">كَتَبَ</span> · écrire (il a écrit)'},
{id:'hadith',p:'Hadith',l:'hadith',t:'c',q:'Que devient ce qu’on ajoute à la religion ?',a:'من أحدث في أمرنا هذا ما ليس منه فهو رد',r:'Quiconque introduit dans notre affaire (cette religion) ce qui n’en fait pas partie, cela est rejeté.',s:'Al Bukhârî et Muslim · 40 Nawawi, hadith 5'}];
var NOMS={A:'Deux blocs',B:'Un bloc',C:'Titre + bloc',D:'Tiroirs',E:'Cadres'},FACON={A:1,B:2,C:1,D:1,E:2};
/* formes de l'image : d'abord on coupe les bords inutiles, puis on arrondit. r = largeur/hauteur, a = arrondi (part de la hauteur) */
var FORMES=[{id:'rect',nom:'Rectangle',r:1.5,a:.24},{id:'large',nom:'Large',r:16/9,a:.24},{id:'rect2',nom:'Très rond',r:1.5,a:.4},
 {id:'carre',nom:'Carré',r:1,a:.25},{id:'carre2',nom:'Carré rond',r:1,a:.38},{id:'rond',nom:'Rond',r:1,a:.5},{id:'tout',nom:'Entière',r:0,a:.12}];
var ici={k:'A',c:0,img:false},num=7,$=function(i){return document.getElementById(i)};
var forme='rect';try{var f0=localStorage.getItem('durus-v3-forme');if(FORMES.some(function(f){return f.id===f0}))forme=f0}catch(e){}
var arabe=false,son=false,gel=0,L={n:0,i:0}; /* gel : après chaque « Voir » ou carte suivante, les appuis attendent */
var fige=function(){gel=performance.now()+450}; /* liste : arabe d'abord ? son ? combien de points vus, lequel est affiché */
var D=function(k,h){return '<div class="'+k+'">'+(h||'')+'</div>'},P=function(k,h){return '<p class="'+k+'"'+(/\bar\b/.test(k)?' lang="ar"':'')+'>'+h+'</p>'};
var pl=function(h){return D('pl',h)};

/* partie gardée de la photo pour une forme : [x,y,l,h] en parts de la photo */
function coupe(f,F){if(!F.r)return [0,0,1,1];var b=f.boite,bw=b[2]-b[0],bh=b[3]-b[1],r=F.r*f.h/f.w,w=bw,h=w/r;if(h>bh){h=bh;w=h*r}
  var x=Math.min(Math.max(f.vise[0]-w/2,b[0]),b[2]-w),y=Math.min(Math.max(f.vise[1]-h*.42,b[1]),b[3]-h);return [x,y,w,h]}
function image(cle,id){var f=PHOTOS[cle],F=FORMES.filter(function(x){return x.id===id})[0],c=coupe(f,F),r=F.r||f.w/f.h;
  return '<span class="sh" style="--r:'+r.toFixed(4)+';aspect-ratio:'+r.toFixed(4)+';border-radius:'+(F.a/r*100).toFixed(2)+'% / '+(F.a*100)+'%"><img alt="'+f.nom+'" src="'+f.data+'" style="width:'+(100/c[2]).toFixed(3)+'%;height:'+(100/c[3]).toFixed(3)+'%;left:'+(-c[0]/c[2]*100).toFixed(3)+'%;top:'+(-c[1]/c[3]*100).toFixed(3)+'%"></span>'}

/* le dos d'abord ; le devant = le dos moins les éléments « k » */
function corps(K,c){var a,b,bas='',im=c.im?D('ph a1',image(c.im,forme)):'',tag=c.nv?'<b class="tag">NOUVEAU</b>':'',g,src=(c.s||'').replace(' · ','\u00a0· ');
  if(c.t==='mot'){a=[P('m ar a1',c.ar),pl(P('t k a2',c.fr))];b=[P('p ar a3',c.ph),pl(P('d k a4',c.d))];bas=D('n k a5','<b>NOTE</b>'+c.n)}
  else if(c.t==='q'){a=[P('q',c.q),''];b=[pl(P('r k',c.r)),pl(P('ra ar k',c.a))];bas=P('src k',c.s)}
  else{a=[P('q',c.q),''];g=D('g','“');b=[g+pl(P('ha ar k',c.a)),pl(P('hf k',c.r)+P('src hs k',src))]}
  /* dans un seul bloc, arabe et traduction partagent le même petit trait */
  var un=function(x){return c.t==='mot'?x[0]+x[1]:c.t==='q'?pl(P('r k',c.r)+P('ra ar k',c.a)):g+pl(P('ha ar k',c.a)+P('hf k',c.r)+P('src hs k',src))};
  var A1=a[0]+a[1],B1=un(b);
  if(K==='A')return im+D('z1 bl',tag+A1)+D('z2 bl',B1)+bas;
  if(K==='B')return im+D('z bl',tag+D('z1',A1)+D('sep'+(c.nv?' a3':''))+D('z2',B1))+bas;
  if(K==='C')return im+D('t1',tag+A1)+D('z2 bl',B1)+bas;
  if(K==='D')return im+D('z1 bl',tag+D('hd',a[0])+(a[1]?D('dr',a[1]):''))+D('z2 bl',D('hd',b[0])+D('dr',b[1]))+bas;
  return im+D('z',tag+D('cl',A1)+D('cl',B1))+bas}

/* liste : chaque point = langue choisie en grand, l'autre en petit dessous */
function point(c,i,quoi){var pr=arabe?'ar':'fr',se=arabe?'fr':'ar',t=function(l,k){return '<span class="'+k+' '+l+'"'+(l==='ar'?' lang="ar"':'')+''+'>'+c[l][i]+'</span>'};
  return (quoi!=='se'?t(pr,'pr'):'')+(quoi!=='pr'?t(se,'se'):'')}
function liste(K,c){var q=P('q',c.q),n=c.fr.map(function(x,i){return i}),rail=D('rail',n.map(function(){return '<i></i>'}).join(''));
  var pile=function(quoi){return D('pile',n.map(function(i){return D('it'+(i?'':' ici k'),point(c,i,quoi))}).join(''))};
  var st='<i class="no">1</i>';
  if(K==='A')return D('z1',q)+D('z2 st',st+pl(pile()))+rail;
  if(K==='C')return D('t1',q)+D('z2 st',st+pl(pile()))+rail;
  if(K==='D')return D('z1',D('hd',q))+D('z2 st',D('hd',st+pl(pile('pr')))+D('dr',pl(pile('se'))))+rail;
  var rg='<ol class="rg">'+n.map(function(i){return '<li><div class="li" data-i="'+i+'"><i class="no">'+(i+1)+'</i><span class="x k">'+point(c,i)+'</span></div></li>'}).join('')+'</ol>';
  /* écran court : la seconde langue va dans une case réservée sous la liste, haute comme le plus long point */
  var sous=D('sous',pile('se'));
  if(K==='B')return D('z',D('z1',q)+D('sep')+rg+sous);
  return D('z',D('cl',q)+rg+sous)}
/* remet la liste dans l'état L (sert aussi après un changement de langue) */
function etat(){var e=$('carte'),c=CAS[ici.c],f=FACON[ici.k],fini=L.n>=6;
  [].forEach.call(e.querySelectorAll('.pile'),function(p){[].forEach.call(p.children,function(x,j){x.className='it'+(j===L.i?' ici':'')+(L.n?'':' k')})});
  if(f===1){e.querySelector('.st .no').textContent=L.i+1;[].forEach.call(e.querySelectorAll('.rail i'),function(x,j){x.className=j<L.n?'vu':''})}
  else [].forEach.call(e.querySelectorAll('.li'),function(x,j){var v=j<L.n;x.classList.toggle('vu',v);x.querySelector('.x').classList.toggle('k',!v)});
  e.classList.toggle('dos',fini);e.classList.toggle('vus',L.n>0);
  var b=e.querySelector('.voir');if(b)b.textContent=L.n?'Suivant':'Voir'}
function dire(t){if(!son||!voix())return;try{speechSynthesis.cancel();var u=new SpeechSynthesisUtterance(t);u.lang=voix().lang.replace('_','-');u.voice=voix();u.rate=.85;speechSynthesis.speak(u)}catch(e){}}
function voix(){try{return speechSynthesis.getVoices().filter(function(v){return /^ar/i.test(v.lang)})[0]||null}catch(e){return null}}
function outils(){return D('outils','<button type="button" class="son" aria-label="Écouter l’arabe" aria-pressed="'+son+'"'+(voix()?'':' hidden')+'><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 9.5v5h3.500l4.500 3.500v-12L7.500 9.500z"/><path d="M16 9a4 4 0 0 1 0 6"/><path d="M18.800 6.500a8 8 0 0 1 0 11"/></svg></button>'+
  '<button type="button" class="lg" aria-label="Langue en grand : français ou arabe" aria-pressed="'+arabe+'"><span>Fr</span><span lang="ar">ع</span></button>')}

function peint(dos){var K=ici.k,c=CAS[ici.c],l=c.t==='l';
  document.documentElement.classList.toggle('vide',ici.img);
  $('carte').hidden=ici.img;$('img').hidden=!ici.img;
  var vieux=document.querySelector('.onglets>.coeur');if(vieux)vieux.remove();
  [].forEach.call($('on').children,function(b){b.setAttribute('aria-pressed',ici.img?b.dataset.k==='img':b.dataset.k===K)});
  [].forEach.call($('cas').children,function(b,i){b.setAttribute('aria-pressed',!ici.img&&i===ici.c)});
  if(ici.img){$('nom').innerHTML='<b>Image</b>forme de la capture';return images()}
  $('nom').innerHTML='<b>'+K+'</b>'+NOMS[K];
  var e=$('carte');e.className='e '+K+' '+c.id+(c.nv?' nv':'')+(c.nv||dos?' dos':'');e.style.setProperty('--p',num/20*100+'%');
  e.innerHTML=D('h','<i></i>'+(l?outils():'')+'<span>'+num+'/20</span>')+D('c',l?liste(K,c):corps(K,c))+
    D('bt',c.nv?'<button type="button" class="oui plein" data-b="oui">Suivant</button>':'<button type="button" class="voir" data-b="voir">Voir</button><button type="button" class="non k" data-b="non">À revoir</button><button type="button" class="oui k" data-b="oui">Je sais</button>');
  if(l)etat();
  document.querySelector('.onglets').appendChild(Coeur.bouton('v3-carte-'+K+'-'+c.id,K+' '+NOMS[K]+' / '+c.l))}
function voir(){var e=$('carte'),c=CAS[ici.c];
  if(c.t!=='l'){fige();e.classList.add('dos');return}
  if(L.n>=6)return;fige();L.i=L.n;L.n++;etat();dire(c.ar[L.i])}
$('carte').addEventListener('click',function(ev){var e=$('carte'),t=ev.target,b=t.closest('[data-b]'),c=CAS[ici.c],dos=e.classList.contains('dos');
  if(t.closest('.lg')){arabe=!arabe;peint();return}
  if(t.closest('.son')){son=!son;t.closest('.son').setAttribute('aria-pressed',son);if(son&&L.n)dire(c.ar[L.i]);else try{speechSynthesis.cancel()}catch(x){}return}
  if((b||t.closest('.c'))&&performance.now()<gel)return;
  if(b){if(b.dataset.b==='voir')return voir();
    if(b.dataset.b==='oui'){num=num%20+1;ici.c=(ici.c+1)%CAS.length}
    L={n:0,i:0};fige();return peint()}
  if(!t.closest('.c'))return;
  if(!dos)return voir();
  /* liste finie : toucher le bloc fait repasser les points (façon 1), toucher une ligne la redit (façon 2) */
  if(c.t==='l'){var li=t.closest('.li');if(e.querySelector('.st')&&t.closest('.st')){L.i=(L.i+1)%6;etat();dire(c.ar[L.i])}else if(li){L.i=+li.dataset.i;etat();dire(c.ar[L.i])}}});

/* ---- page des images ---- */
function images(){var f=PHOTOS.photo1,F=FORMES.filter(function(x){return x.id===forme})[0],c=coupe(f,F),s=$('img');
  s.innerHTML=D('av',D('tt','<img alt="" src="'+f.data+'"><b style="left:'+c[0]*100+'%;top:'+c[1]*100+'%;width:'+c[2]*100+'%;height:'+c[3]*100+'%"></b>')+
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 12h15M13 6l6 6-6 6"/></svg>'+D('ap',image('photo1',forme)))+
    P('aide','Touche une forme : les 5 cartes la prennent.')+D('gr','');
  var g=s.querySelector('.gr');FORMES.forEach(function(x){var t=document.createElement('div');t.className='tu'+(x.id===forme?' oui':'');
    t.innerHTML='<button type="button" class="ch" data-f="'+x.id+'" aria-pressed="'+(x.id===forme)+'" aria-label="Choisir : '+x.nom+'">'+image('photo1',x.id)+'</button><div class="bas"><span>'+x.nom+'</span></div>';
    t.querySelector('.bas').appendChild(Coeur.bouton('v3-image-'+x.id,'Image / '+x.nom));g.appendChild(t)})}
$('img').addEventListener('click',function(ev){var b=ev.target.closest('[data-f]');if(!b)return;forme=b.dataset.f;try{localStorage.setItem('durus-v3-forme',forme)}catch(e){}images()});

Object.keys(NOMS).concat('img').forEach(function(K){var b=document.createElement('button');b.type='button';b.dataset.k=K;
  b.innerHTML=K==='img'?'<i><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="5" width="18" height="14" rx="4"/><circle cx="9" cy="10.500" r="1.600"/><path d="M4 17l5-4.500 3.500 3 3-2.500 4.500 4"/></svg></i>':'<i>'+K+'</i>';
  b.setAttribute('aria-label',K==='img'?'Forme de l’image':'Carte '+K+', '+NOMS[K]);
  b.onclick=function(){gel=0;if(K==='img')ici.img=true;else{ici.img=false;ici.k=K}L={n:0,i:0};peint();scrollTo(0,0)};$('on').appendChild(b)});
CAS.forEach(function(c,i){var b=document.createElement('button');b.type='button';b.dataset.cas=c.id;b.innerHTML=c.p;b.onclick=function(){gel=0;ici.c=i;L={n:0,i:0};peint();scrollTo(0,0)};$('cas').appendChild(b)});
$('credits').innerHTML='Photos : '+Object.keys(PHOTOS).map(function(k){var p=PHOTOS[k];return '<a href="'+p.url+'" target="_blank" rel="noopener"><bdi>'+p.nom+'</bdi></a>, <bdi dir="ltr">'+p.credit+'</bdi>'}).join('<br>');
try{speechSynthesis.addEventListener('voiceschanged',function(){var b=document.querySelector('.son');if(b)b.hidden=!voix()})}catch(e){}
peint();
})();
