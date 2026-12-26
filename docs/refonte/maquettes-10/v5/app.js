(function(){
/* jamais de vue décalée sur le côté, même après un rechargement */
try{history.scrollRestoration='manual'}catch(e){}
var droit=function(){if(scrollX)scrollTo(0,scrollY)};addEventListener('scroll',droit);addEventListener('pageshow',droit);
/* textes : repris tels quels de la maquette précédente (4e essai) */
var CAS=[
{id:'mot',p:'Mot',l:'mot + note',t:'mot',im:1,ar:'بَابًا',fr:'un chapitre',ph:'اَلْيَوْمَ نَقْرَأُ <b class="v">بَابًا</b> جَدِيدًا',d:'Aujourd’hui, nous lisons un nouveau <b class="v">chapitre</b>.',n:'vient de <span class="ar" lang="ar">بَاب</span> · porte, chapitre'},
{id:'question',p:'Question',l:'question',t:'q',q:'Qu’est-ce que <span class="v">l’excellence</span> <small>(Ihsân)</small> ?',r:'<span class="v">L’excellence</span> est d’adorer Allah comme si tu Le voyais, bien que tu ne puisses pas Le voir, Lui te voit.',a:'أن تعبد الله كأنك تراه، فإن لم تكن تراه فإنه يراك',s:'Ibn Bâz, Leçons importantes, p. 19'},
{id:'liste',p:'Liste',l:'liste de 6',t:'l',q:'Quelles sont les six <span class="v">obligations</span> des ablutions ?',fr:['Se laver le visage, y compris se rincer la bouche et le nez.','Se laver les bras jusqu’aux coudes.','Passer les mains mouillées sur toute la tête, y compris les oreilles.','Se laver les pieds jusqu’aux chevilles.','Observer l’ordre de ces obligations.','Les exécuter sans interruption.'],ar:['غسل الوجه ومنه المضمضة والاستنشاق','غسل اليدين مع المرفقين','مسح جميع الرأس ومنه الأذنان','غسل الرجلين مع الكعبين','الترتيب','الموالاة']},
{id:'neuf',p:'Nouveau',l:'mot nouveau',t:'mot',nv:1,im:1,ar:'نَكْتُبُ',fr:'nous écrivons',ph:'<b class="v">نَكْتُبُ</b> الدَّرْسَ فِي الدَّفْتَرِ',d:'<b class="v">Nous écrivons</b> la leçon dans le cahier.',n:'vient de <span class="ar" lang="ar">كَتَبَ</span> · écrire (il a écrit)'},
{id:'hadith',p:'Hadith',l:'hadith',t:'c',q:'Que devient ce qu’on ajoute à la religion ?',a:'من أحدث في أمرنا هذا ما ليس منه فهو رد',r:'Quiconque introduit dans notre affaire (cette religion) ce qui n’en fait pas partie, cela est rejeté.',s:'Al Bukhârî et Muslim · 40 Nawawi, hadith 5'}];
var VERS=['1','2','3'],NOMS={1:'Doux',2:'Serré',3:'Clair'};
var ici={k:'1',c:0},num=7,$=function(i){return document.getElementById(i)},html=document.documentElement;
/* ses réglages : traduction du mot en vert ; image = coupe ↔, coupe ↕, arrondi (100 = rond), taille, incrustée */
var DEF={tv:false,ch:20,cv:36,ar:20,sz:100,inc:true},LIM={ch:[0,50],cv:[0,60],ar:[0,100],sz:[60,100]},R={},ar0=20,CLE='durus-v5-reglages';
for(var k0 in DEF)R[k0]=DEF[k0];
try{var r0=JSON.parse(localStorage.getItem(CLE)||'{}');for(var k1 in DEF){var x0=r0[k1];if(typeof DEF[k1]==='boolean'){if(typeof x0==='boolean')R[k1]=x0}else if(typeof x0==='number'&&x0>=LIM[k1][0]&&x0<=LIM[k1][1])R[k1]=x0}if(R.ar<100)ar0=R.ar}catch(e){}
function choix(){return 'trad='+(R.tv?'verte':'grise')+' coupeH='+R.ch+' coupeV='+R.cv+' arrondi='+(R.ar>=100?'rond':R.ar)+' taille='+R.sz+' incrustee='+(R.inc?'oui':'non')}
var tBase=0;
function garde(){try{localStorage.setItem(CLE,JSON.stringify(R))}catch(e){}
  /* dans la base aussi, pour relire ses réglages : coeurs/v5-reglages {v,nom,at} */
  clearTimeout(tBase);tBase=setTimeout(function(){try{Coeur.ecrire('v5-reglages',true,choix())}catch(e){}},900);majCoeur()}
/* partie de la capture gardée, autour du savant ; r = largeur/hauteur de l'image montrée */
var FX=.43,FY=.38,IMG='';
function appl(){var rond=R.ar>=100,wf=1-R.ch/100,hf=1-R.cv/100,r;
  if(rond){var s=Math.min(640*wf,360*hf);wf=s/640;hf=s/360;r=1}else r=16/9*wf/hf;
  var x=Math.min(Math.max(FX-wf/2,0),1-wf),y=Math.min(Math.max(FY-hf/2,0),1-hf);
  IMG='width:'+(100/wf).toFixed(3)+'%;height:'+(100/hf).toFixed(3)+'%;left:'+(-x/wf*100).toFixed(3)+'%;top:'+(-y/hf*100).toFixed(3)+'%';
  html.style.setProperty('--r',r.toFixed(4));html.style.setProperty('--sz',R.sz/100);html.style.setProperty('--ar',R.ar/100);
  html.classList.toggle('inc',R.inc);html.classList.toggle('rond',rond);html.classList.toggle('tv',R.tv);
  var im=document.querySelector('#carte .sh img');if(im)im.style.cssText=IMG}
var arabe=false,son=false,gel=0,L={n:0,i:0}; /* gel : après chaque « Voir » ou carte suivante, les appuis attendent */
var fige=function(){gel=performance.now()+450};
var D=function(k,h){return '<div class="'+k+'">'+(h||'')+'</div>'},P=function(k,h){return '<p class="'+k+'"'+(/\bar\b/.test(k)?' lang="ar"':'')+'>'+h+'</p>'};

function image(){return '<button type="button" class="sh a1" aria-label="Voir l’image entière"><img alt="'+CAPTURE.nom+'" src="'+CAPTURE.data+'" style="'+IMG+'"></button>'}
/* le dos d'abord ; le devant = le dos moins les éléments « k ». Toujours : place de l'image, bloc 1, bloc 2, pied. */
function corps(c){var tag=c.nv?'<b class="tag">NOUVEAU</b>':'',haut=D('sp1',c.im?image():''),bas=D('sp2');
  if(c.t==='mot')return haut+D('z1',tag+P('m ar a1',c.ar)+P('t k a2',c.fr))+D('z2',P('p ar a3',c.ph)+P('d k a4',c.d))+D('ft',D('n k a5','<b>NOTE</b>'+c.n))+bas;
  if(c.t==='q')return haut+D('z1',P('q',c.q))+D('z2',P('r k',c.r)+P('ra ar k',c.a))+D('ft',P('src k',c.s))+bas;
  if(c.t==='c'){var s=c.s.split(' · ');
    return haut+D('z1',P('q',c.q))+D('z2',D('g','“')+P('ha ar k',c.a)+P('hf k',c.r))+D('ft',P('src hs k',s[0]+'\u00a0· <b>'+s[1]+'</b>'))+bas}
  return haut+D('z1',P('q',c.q))+D('z2 st',liste(c))+D('ft',pied(c))+bas}

/* liste : un point à la fois, les deux langues en grand, au même endroit */
function point(c,i){var o=arabe?['ar','fr']:['fr','ar'];
  return o.map(function(l,j){return '<span class="'+(j?'se ':'pr ')+l+'"'+(l==='ar'?' lang="ar"':'')+'>'+c[l][i]+'</span>'}).join('')}
function voix(){try{return speechSynthesis.getVoices().filter(function(v){return /^ar/i.test(v.lang)})[0]||null}catch(e){return null}}
function dire(t){if(!son||!voix())return;try{speechSynthesis.cancel();var u=new SpeechSynthesisUtterance(t);u.lang=voix().lang.replace('_','-');u.voice=voix();u.rate=.85;speechSynthesis.speak(u)}catch(e){}}
function liste(c){return D('pile',c.fr.map(function(x,i){return D('it',point(c,i))}).join(''))}
/* sous le bloc : son à gauche, numéros 1 à 6 au milieu, langue à droite */
function pied(c){var rail=D('rail',c.fr.map(function(x,i){return '<button type="button" data-j="'+i+'" aria-label="Point '+(i+1)+'">'+(i+1)+'</button>'}).join(''));
  return D('lb','<span class="g1"><button type="button" class="son" aria-label="Écouter l’arabe" aria-pressed="'+son+'"'+(voix()?'':' hidden')+'><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 9.500v5h3.500l4.500 3.500v-12L7.500 9.500z"/><path d="M16 9a4 4 0 0 1 0 6"/><path d="M18.800 6.500a8 8 0 0 1 0 11"/></svg></button></span>'+rail+
    '<span class="g3"><button type="button" class="lg" aria-label="Langue du haut : français ou arabe" aria-pressed="'+arabe+'"><span>Fr</span><span lang="ar">ع</span></button></span>')}
function etat(){var e=$('carte'),fini=L.n>=6;
  [].forEach.call(e.querySelector('.pile').children,function(x,j){x.className='it'+(j===L.i?' ici':'')+(L.n?'':' k')});
  [].forEach.call(e.querySelector('.rail').children,function(x,j){x.className=(j<L.n?'vu':'')+(L.n&&j===L.i?' ici':'');x.disabled=j>=L.n});
  e.classList.toggle('dos',fini);
  var b=e.querySelector('.voir');if(b)b.textContent=L.n?'Suivant':'Voir'}

function majCoeur(){var K=ici.k,c=CAS[ici.c],vieux=document.querySelector('.onglets>.coeur');if(vieux)vieux.remove();
  document.querySelector('.onglets').appendChild(Coeur.bouton('v5-carte-'+K+'-'+c.id,K+' '+NOMS[K]+' / '+c.l+' ['+choix()+']'))}
function majBarre(){[].forEach.call($('op').children,function(b){b.setAttribute('aria-pressed',b.dataset.o==='tv'?R.tv:!$('pan').hidden)})}
function peint(dos){var K=ici.k,c=CAS[ici.c],l=c.t==='l';
  appl();
  [].forEach.call($('on').children,function(b){b.setAttribute('aria-pressed',b.dataset.k===K)});
  [].forEach.call($('cas').children,function(b,i){b.setAttribute('aria-pressed',i===ici.c)});
  majBarre();
  $('nom').innerHTML='<b>'+K+'</b>'+NOMS[K];
  $('nom').setAttribute('data-retour-contexte','Version '+K+' '+NOMS[K]+', '+c.l);
  var e=$('carte');e.className='e v'+K+' '+c.id+(c.nv?' nv':'')+(c.nv||dos?' dos':'');e.style.setProperty('--p',num/20*100+'%');
  e.innerHTML=D('h','<i></i><span>'+num+'/20</span>')+D('c',corps(c))+
    D('bt',c.nv?'<button type="button" class="oui plein" data-b="oui">Suivant</button>':'<button type="button" class="voir" data-b="voir">Voir</button><button type="button" class="non k" data-b="non">À revoir</button><button type="button" class="oui k" data-b="oui">Je sais</button>');
  if(l)etat();
  majCoeur()}
function voir(){var e=$('carte'),c=CAS[ici.c];
  if(c.t!=='l'){fige();e.classList.add('dos');return}
  if(L.n>=6)return;fige();L.i=L.n;L.n++;etat();dire(c.ar[L.i])}
/* « Je sais » : la suite toute seule. Carte suivante ; après le hadith, la version suivante */
function suite(){num=num%20+1;
  if(ici.c===CAS.length-1){ici.c=0;ici.k=VERS[(VERS.indexOf(ici.k)+1)%VERS.length];return}
  ici.c++}
/* l'image entière, le temps d'un appui (un 2e appui n'importe où la referme) */
function entier(){var z=document.createElement('div');z.className='zoom';z.innerHTML='<img alt="'+CAPTURE.nom+'" src="'+CAPTURE.data+'"><p>'+CREDIT+'</p>';$('carte').querySelector('.c').appendChild(z)}
$('carte').addEventListener('click',function(ev){var e=$('carte'),t=ev.target,b=t.closest('[data-b]'),c=CAS[ici.c],dos=e.classList.contains('dos'),p,z=e.querySelector('.zoom');
  if(z){z.remove();if(!b)return}
  if(t.closest('.sh')){entier();return}
  if(t.closest('.lg')){arabe=!arabe;peint();return}
  if(t.closest('.son')){son=!son;t.closest('.son').setAttribute('aria-pressed',son);if(son&&L.n)dire(c.ar[L.i]);else try{speechSynthesis.cancel()}catch(x){}return}
  if((p=t.closest('[data-j]'))){if(+p.dataset.j<L.n){L.i=+p.dataset.j;etat();dire(c.ar[L.i])}return}
  if(t.closest('.lb'))return;
  if((b||t.closest('.c'))&&performance.now()<gel)return;
  if(b){if(b.dataset.b==='voir')return voir();
    if(b.dataset.b==='oui')suite();
    L={n:0,i:0};fige();return peint()}
  if(!t.closest('.c'))return;
  if(!dos)return voir();
  /* liste finie : toucher le bloc fait repasser les points */
  if(c.t==='l'&&t.closest('.st')){L.i=(L.i+1)%6;etat();dire(c.ar[L.i])}});

/* ---- barre du bas : versions, choix, cas ---- */
VERS.forEach(function(K){var b=document.createElement('button');b.type='button';b.dataset.k=K;b.innerHTML='<i>'+K+'</i>';b.setAttribute('aria-label','Version '+K+', '+NOMS[K]);
  b.onclick=function(){gel=0;ici.k=K;L={n:0,i:0};peint();scrollTo(0,0)};$('on').appendChild(b)});
var S='<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">';
[['tv','Vert','Traduction du mot en vert',S+'<circle class="plein" cx="12" cy="12" r="6.500"/></svg>'],
 ['reg','Image','Réglages de l’image',S+'<path d="M4 8h9M17 8h3M4 16h3M11 16h9"/><circle cx="15" cy="8" r="2"/><circle cx="9" cy="16" r="2"/></svg>']
].forEach(function(o){var b=document.createElement('button');b.type='button';b.dataset.o=o[0];b.setAttribute('aria-label',o[2]);b.innerHTML='<i>'+o[3]+'</i><span>'+o[1]+'</span>';
  b.onclick=function(){if(o[0]==='tv'){R.tv=!R.tv;appl();garde();majBarre();return}
    var ouvre=$('pan').hidden;$('pan').hidden=!ouvre;
    /* pour régler l'image, il faut en voir une : on va au mot */
    if(ouvre&&!CAS[ici.c].im){ici.c=0;L={n:0,i:0};gel=0;peint()}else majBarre()};$('op').appendChild(b)});
CAS.forEach(function(c,i){var b=document.createElement('button');b.type='button';b.dataset.cas=c.id;b.innerHTML='<span>'+c.p+'</span>';
  b.onclick=function(){gel=0;ici.c=i;L={n:0,i:0};peint();scrollTo(0,0)};$('cas').appendChild(b)});

/* ---- le panneau : 4 curseurs, 2 choix ---- */
var GL=[['ch','Largeur','Couper la gauche et la droite','<path d="M8 5v14M16 5v14M3 12h3M21 12h-3"/>',2],
 ['cv','Hauteur','Couper le haut et le bas','<path d="M5 8h14M5 16h14M12 3v3M12 21v-3"/>',2],
 ['ar','Arrondi','Arrondi des coins, le dernier cran fait un rond','<path d="M5 19V11a6 6 0 0 1 6-6h8"/>',5],
 ['sz','Taille','Taille de l’image','<path d="M4 20 20 4M13 4h7v7M4 13v7h7"/>',5]];
$('pan').innerHTML=GL.map(function(g){return '<label><span>'+S+g[3]+'</svg>'+g[1]+'</span><input type="range" data-g="'+g[0]+'" min="'+LIM[g[0]][0]+'" max="'+LIM[g[0]][1]+'" step="'+g[4]+'" aria-label="'+g[2]+'"><output></output></label>'}).join('')+
  '<div class="bas"><button type="button" data-p="inc">Incrustée</button><button type="button" data-p="rond">Rond</button><button type="button" data-p="def">Défaut</button><button type="button" class="fin" data-p="fin" aria-label="Fermer les réglages">✕</button></div>'+
  '<p class="aide">Touche l’image pour la voir entière</p>';
function majPan(){[].forEach.call($('pan').querySelectorAll('input'),function(i){var g=i.dataset.g,v=R[g];i.value=v;
    i.nextElementSibling.textContent=g==='ar'?(v>=100?'rond':v===0?'carré':v+' %'):g==='sz'?v+' %':(v?'−':'')+v+' %'});
  $('pan').querySelector('[data-p=inc]').setAttribute('aria-pressed',R.inc);$('pan').querySelector('[data-p=rond]').setAttribute('aria-pressed',R.ar>=100)}
$('pan').addEventListener('input',function(ev){var g=ev.target.dataset.g;if(!g)return;R[g]=+ev.target.value;if(g==='ar'&&R.ar<100)ar0=R.ar;appl();majPan();garde()});
$('pan').addEventListener('click',function(ev){var b=ev.target.closest('[data-p]');if(!b)return;var p=b.dataset.p;
  if(p==='fin'){$('pan').hidden=true;majBarre();return}
  if(p==='inc')R.inc=!R.inc;
  if(p==='rond')R.ar=R.ar>=100?ar0:100;
  if(p==='def'){var tv=R.tv;for(var k in DEF)R[k]=DEF[k];R.tv=tv;ar0=DEF.ar}
  appl();majPan();garde()});

var CREDIT='Image : <a href="'+CAPTURE.url+'" target="_blank" rel="noopener">vidéo YouTube</a> de la chaîne «\u00a0<bdi lang="ar">'+CAPTURE.chaine+'</bdi>\u00a0», '+CAPTURE.credit;
try{speechSynthesis.addEventListener('voiceschanged',function(){var b=document.querySelector('.son');if(b)b.hidden=!voix()})}catch(e){}
window.__v5={ici:ici,R:R,pose:function(o){for(var k in o)R[k]=o[k];appl();majPan();garde()}};
majPan();peint();
})();
