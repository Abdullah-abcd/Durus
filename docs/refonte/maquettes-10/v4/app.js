(function(){
/* jamais de vue décalée sur le côté, même après un rechargement */
try{history.scrollRestoration='manual'}catch(e){}
var droit=function(){if(scrollX)scrollTo(0,scrollY)};addEventListener('scroll',droit);addEventListener('pageshow',droit);
/* textes : repris tels quels de la maquette précédente (3e essai) */
var CAS=[
{id:'mot',p:'Mot',l:'mot + note',t:'mot',im:1,ar:'بَابًا',fr:'un chapitre',ph:'اَلْيَوْمَ نَقْرَأُ <b class="v">بَابًا</b> جَدِيدًا',d:'Aujourd’hui, nous lisons un nouveau <b class="v">chapitre</b>.',n:'vient de <span class="ar" lang="ar">بَاب</span> · porte, chapitre'},
{id:'question',p:'Question',l:'question',t:'q',q:'Qu’est-ce que <span class="v">l’excellence</span> <small>(Ihsân)</small> ?',r:'<span class="v">L’excellence</span> est d’adorer Allah comme si tu Le voyais, bien que tu ne puisses pas Le voir, Lui te voit.',a:'أن تعبد الله كأنك تراه، فإن لم تكن تراه فإنه يراك',s:'Ibn Bâz, Leçons importantes, p. 19'},
{id:'liste',p:'Liste',l:'liste de 6',t:'l',q:'Quelles sont les six <span class="v">obligations</span> des ablutions ?',fr:['Se laver le visage, y compris se rincer la bouche et le nez.','Se laver les bras jusqu’aux coudes.','Passer les mains mouillées sur toute la tête, y compris les oreilles.','Se laver les pieds jusqu’aux chevilles.','Observer l’ordre de ces obligations.','Les exécuter sans interruption.'],ar:['غسل الوجه ومنه المضمضة والاستنشاق','غسل اليدين مع المرفقين','مسح جميع الرأس ومنه الأذنان','غسل الرجلين مع الكعبين','الترتيب','الموالاة']},
{id:'neuf',p:'Nouveau',l:'mot nouveau',t:'mot',nv:1,im:1,ar:'نَكْتُبُ',fr:'nous écrivons',ph:'<b class="v">نَكْتُبُ</b> الدَّرْسَ فِي الدَّفْتَرِ',d:'<b class="v">Nous écrivons</b> la leçon dans le cahier.',n:'vient de <span class="ar" lang="ar">كَتَبَ</span> · écrire (il a écrit)'},
{id:'hadith',p:'Hadith',l:'hadith',t:'c',q:'Que devient ce qu’on ajoute à la religion ?',a:'من أحدث في أمرنا هذا ما ليس منه فهو رد',r:'Quiconque introduit dans notre affaire (cette religion) ce qui n’en fait pas partie, cela est rejeté.',s:'Al Bukhârî et Muslim · 40 Nawawi, hadith 5'}];
var VERS=['1','2','3'],NOMS={1:'Simple',2:'Vidéo',3:'Grand'};
/* façons de montrer un hadith : seul l'habillage change, jamais le texte */
var HAD=[{id:'guillemet',nom:'Guillemet'},{id:'chevrons',nom:'Chevrons'},{id:'filets',nom:'Filets'},{id:'cadre',nom:'Cadre'},{id:'source',nom:'Source en haut'}];
/* partie de la capture gardée pour chaque forme : [x,y,l,h] en parts de l'image ; r = largeur/hauteur */
var FORMES={rect:{nom:'rectangle',r:16/9,c:[0,0,.967,.967]},rond:{nom:'rond',r:1,c:[.192,0,.422,.75]}};
var ici={k:'1',c:0,h:0},num=7,vusH={},$=function(i){return document.getElementById(i)};
/* ses choix : mot en vert, petit trait, forme de l'image */
var R={vert:true,trait:false,forme:'rect'};
try{var r0=JSON.parse(localStorage.getItem('durus-v4-choix')||'{}');if(typeof r0.vert==='boolean')R.vert=r0.vert;if(typeof r0.trait==='boolean')R.trait=r0.trait;if(FORMES[r0.forme])R.forme=r0.forme}catch(e){}
var garde=function(){try{localStorage.setItem('durus-v4-choix',JSON.stringify(R))}catch(e){}};
var arabe=false,son=false,gel=0,L={n:0,i:0}; /* gel : après chaque « Voir » ou carte suivante, les appuis attendent */
var fige=function(){gel=performance.now()+450}; /* liste : arabe d'abord ? son ? combien de points vus, lequel est affiché */
var D=function(k,h){return '<div class="'+k+'">'+(h||'')+'</div>'},P=function(k,h){return '<p class="'+k+'"'+(/\bar\b/.test(k)?' lang="ar"':'')+'>'+h+'</p>'};
var pl=function(h){return D('pl',h)};

function image(){var F=FORMES[R.forme],c=F.c;
  return '<span class="sh"><img alt="'+CAPTURE.nom+'" src="'+CAPTURE.data+'" style="width:'+(100/c[2]).toFixed(3)+'%;height:'+(100/c[3]).toFixed(3)+'%;left:'+(-c[0]/c[2]*100).toFixed(3)+'%;top:'+(-c[1]/c[3]*100).toFixed(3)+'%"></span>'}

function hadith(c){var h=HAD[ici.h].id,s=c.s.replace(' · ','\u00a0· '),src=P('src hs k',s),ar=P('ha ar k',c.a),fr=P('hf k',c.r),cv=function(x){return '<i class="cv" aria-hidden="true">'+x+'</i>'};
  if(h==='guillemet')return D('g','“')+pl(ar+fr+src);
  if(h==='chevrons')return pl(P('ha ar k',cv('«')+c.a+cv('»'))+fr+src);
  if(h==='filets')return pl(D('fl k')+ar+D('fl k')+fr+src);
  if(h==='cadre')return pl(D('cd k',ar)+fr+src);
  return pl(P('src hs haut k',s)+ar+fr)}

/* le dos d'abord ; le devant = le dos moins les éléments « k » */
function corps(K,c){var tag=c.nv?'<b class="tag">NOUVEAU</b>':'',im=c.im?D('ph a1',image()):'';
  if(c.t==='mot'){var mot=P('m ar a1',c.ar)+pl(P('t k a2',c.fr)),phr=P('p ar a3',c.ph)+pl(P('d k a4',c.d)),note=D('n k a5','<b>NOTE</b>'+c.n);
    if(K==='1')return im+D('z1 bl',tag+mot)+D('z2 bl',phr)+note;
    if(K==='2')return D('z1 bl',tag+mot)+D('z2 bl',im+D('tx',phr))+note;
    return D('z1 bl rg',tag+im+D('tx',mot))+D('z2 bl',phr)+note}
  if(c.t==='q')return D('z1 bl',P('q',c.q))+D('z2 bl',pl(P('r k',c.r)+P('ra ar k',c.a)))+P('src k',c.s);
  return D('z1 bl',P('q',c.q))+D('z2 bl',hadith(c))}

/* liste : un point à la fois, les deux langues en grand, au même endroit */
function point(c,i){var o=arabe?['ar','fr']:['fr','ar'];
  return o.map(function(l,j){return '<span class="'+(j?'se ':'pr ')+l+'"'+(l==='ar'?' lang="ar"':'')+'>'+c[l][i]+'</span>'}).join('')}
function voix(){try{return speechSynthesis.getVoices().filter(function(v){return /^ar/i.test(v.lang)})[0]||null}catch(e){return null}}
function dire(t){if(!son||!voix())return;try{speechSynthesis.cancel();var u=new SpeechSynthesisUtterance(t);u.lang=voix().lang.replace('_','-');u.voice=voix();u.rate=.85;speechSynthesis.speak(u)}catch(e){}}
function liste(K,c){var n=c.fr.map(function(x,i){return i});
  var pile=D('pile',n.map(function(i){return D('it',point(c,i))}).join(''));
  var rail=K==='2'?D('rail num',n.map(function(i){return '<button type="button" data-j="'+i+'" aria-label="Point '+(i+1)+'">'+(i+1)+'</button>'}).join('')):D('rail',n.map(function(){return '<i></i>'}).join(''));
  /* les boutons de la liste sont en bas, sous le bloc : son à gauche, langue à droite */
  var bas=D('lb','<span class="g1"><button type="button" class="son" aria-label="Écouter l’arabe" aria-pressed="'+son+'"'+(voix()?'':' hidden')+'><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 9.500v5h3.500l4.500 3.500v-12L7.500 9.500z"/><path d="M16 9a4 4 0 0 1 0 6"/><path d="M18.800 6.500a8 8 0 0 1 0 11"/></svg></button></span>'+rail+
    '<span class="g3"><button type="button" class="lg" aria-label="Langue du haut : français ou arabe" aria-pressed="'+arabe+'"><span>Fr</span><span lang="ar">ع</span></button></span>');
  return D('z1 bl',P('q',c.q))+D('z2 bl st',(K==='2'?'':'<i class="no">1</i>')+pl(pile))+bas}
/* remet la liste dans l'état L (sert aussi après un changement de langue) */
function etat(){var e=$('carte'),fini=L.n>=6,no=e.querySelector('.st .no');
  [].forEach.call(e.querySelector('.pile').children,function(x,j){x.className='it'+(j===L.i?' ici':'')+(L.n?'':' k')});
  if(no)no.textContent=L.i+1;
  [].forEach.call(e.querySelector('.rail').children,function(x,j){x.className=(j<L.n?'vu':'')+(L.n&&j===L.i?' ici':'');if(x.tagName==='BUTTON')x.disabled=j>=L.n});
  e.classList.toggle('dos',fini);e.classList.toggle('vus',L.n>0);
  var b=e.querySelector('.voir');if(b)b.textContent=L.n?'Suivant':'Voir'}

function choix(){return (R.vert?'vert':'sans vert')+', '+(R.trait?'trait':'sans trait')+', image '+FORMES[R.forme].nom}
function peint(dos){var K=ici.k,c=CAS[ici.c],l=c.t==='l',H=c.t==='c'?HAD[ici.h]:null,html=document.documentElement;
  html.classList.toggle('sansvert',!R.vert);html.classList.toggle('trait',R.trait);
  var vieux=document.querySelector('.onglets>.coeur');if(vieux)vieux.remove();
  [].forEach.call($('on').children,function(b){b.setAttribute('aria-pressed',b.dataset.k===K)});
  [].forEach.call($('cas').children,function(b,i){b.setAttribute('aria-pressed',i===ici.c);
    if(CAS[i].t==='c')[].forEach.call(b.querySelectorAll('u'),function(u,j){u.className=j===ici.h?'ici':''})});
  [].forEach.call($('op').children,function(b){var o=b.dataset.o;b.setAttribute('aria-pressed',o==='forme'?R.forme==='rond':R[o]);b.disabled=o==='forme'?!c.im:o==='trait'?!!c.nv:false});
  $('nom').innerHTML='<b>'+K+'</b>'+NOMS[K]+(H?'<span>· '+H.nom+'</span>':'');
  $('nom').setAttribute('data-retour-contexte','Version '+K+' '+NOMS[K]+', '+c.l+(H?', '+H.nom:''));
  var e=$('carte');e.className='e v'+K+' '+c.id+(c.nv?' nv':'')+(c.nv||dos?' dos':'')+' f-'+R.forme+(H?' h-'+H.id:'');e.style.setProperty('--p',num/20*100+'%');
  e.innerHTML=D('h','<i></i><span>'+num+'/20</span>')+D('c',l?liste(K,c):corps(K,c))+
    D('bt',c.nv?'<button type="button" class="oui plein" data-b="oui">Suivant</button>':'<button type="button" class="voir" data-b="voir">Voir</button><button type="button" class="non k" data-b="non">À revoir</button><button type="button" class="oui k" data-b="oui">Je sais</button>');
  if(l)etat();
  document.querySelector('.onglets').appendChild(Coeur.bouton('v4-carte-'+K+'-'+c.id+(H?'-'+H.id:''),K+' '+NOMS[K]+' / '+c.l+(H?' / '+H.nom:'')+' ['+choix()+']'))}
function voir(){var e=$('carte'),c=CAS[ici.c];
  if(c.t!=='l'){fige();e.classList.add('dos');return}
  if(L.n>=6)return;fige();L.i=L.n;L.n++;etat();dire(c.ar[L.i])}
/* « Je sais » : la suite toute seule. Carte suivante ; au hadith, chaque habillage pas encore vu ; puis la version suivante */
function suite(){var c=CAS[ici.c];num=num%20+1;
  if(c.t==='c'){vusH[ici.h]=1;for(var j=1;j<=HAD.length;j++){var x=(ici.h+j)%HAD.length;if(!vusH[x]){ici.h=x;return}}
    vusH={};ici.h=0;ici.c=0;ici.k=VERS[(VERS.indexOf(ici.k)+1)%VERS.length];return}
  ici.c=(ici.c+1)%CAS.length}
$('carte').addEventListener('click',function(ev){var e=$('carte'),t=ev.target,b=t.closest('[data-b]'),c=CAS[ici.c],dos=e.classList.contains('dos'),p;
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
  b.onclick=function(){gel=0;ici.k=K;vusH={};L={n:0,i:0};peint();scrollTo(0,0)};$('on').appendChild(b)});
var S='<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">';
[['vert','Vert','Mot appris en vert',S+'<circle class="plein" cx="12" cy="12" r="6.500"/></svg>'],
 ['trait','Trait','Petit trait à la place de la réponse',S+'<path d="M6 12h12" stroke-width="2.600"/></svg>'],
 ['forme','Image','Image : rectangle ou rond',S+'<rect class="f1" x="3" y="6.500" width="18" height="11" rx="2.500"/><circle class="f2" cx="12" cy="12" r="7.500"/></svg>']
].forEach(function(o){var b=document.createElement('button');b.type='button';b.dataset.o=o[0];b.setAttribute('aria-label',o[2]);b.innerHTML='<i>'+o[3]+'</i><span>'+o[1]+'</span>';
  b.onclick=function(){if(o[0]==='forme')R.forme=R.forme==='rect'?'rond':'rect';else R[o[0]]=!R[o[0]];garde();peint($('carte').classList.contains('dos'))};$('op').appendChild(b)});
CAS.forEach(function(c,i){var b=document.createElement('button');b.type='button';b.dataset.cas=c.id;
  b.innerHTML='<span>'+c.p+'</span>'+(c.t==='c'?'<em aria-hidden="true">'+HAD.map(function(){return '<u></u>'}).join('')+'</em>':'');
  /* « Hadith » touché une 2e fois : l'habillage suivant */
  b.onclick=function(){gel=0;if(c.t==='c'&&ici.c===i)ici.h=(ici.h+1)%HAD.length;ici.c=i;L={n:0,i:0};peint();scrollTo(0,0)};$('cas').appendChild(b)});
$('credits').innerHTML='Image : <a href="'+CAPTURE.url+'" target="_blank" rel="noopener">vidéo YouTube</a> de la chaîne «\u00a0<bdi lang="ar">'+CAPTURE.chaine+'</bdi>\u00a0», '+CAPTURE.credit;
try{speechSynthesis.addEventListener('voiceschanged',function(){var b=document.querySelector('.son');if(b)b.hidden=!voix()})}catch(e){}
window.__v4={ici:ici,R:R};
peint();
})();
