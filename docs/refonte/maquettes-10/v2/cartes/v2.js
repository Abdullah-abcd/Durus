(function(){
/* textes : repris tels quels de la maquette précédente (sources.txt) */
var CAS=[
{id:'note',p:'Mot<br>+ note',l:'mot + note',t:'mot',im:'photo1',ar:'بَابًا',fr:'un chapitre',ph:'اَلْيَوْمَ نَقْرَأُ <b class="v">بَابًا</b> جَدِيدًا',d:'Aujourd’hui, nous lisons un nouveau <b class="v">chapitre</b>.',n:'vient de <span class="ar">بَاب</span> · porte, chapitre'},
{id:'mot',p:'Mot<br>seul',l:'mot seul',t:'mot',im:'photo1',ar:'سُؤَالٌ',fr:'une question',ph:'هٰذَا <b class="v">سُؤَالٌ</b> مُهِمٌّ',d:'C’est <b class="v">une question</b> importante.'},
{id:'question',p:'Question',l:'question',t:'q',q:'Qu’est-ce que <span class="v">l’excellence</span> <small>(Ihsân)</small> ?',r:'<span class="v">L’excellence</span> est d’adorer Allah comme si tu Le voyais, bien que tu ne puisses pas Le voir, Lui te voit.',a:'أن تعبد الله كأنك تراه، فإن لم تكن تراه فإنه يراك',s:'Ibn Bâz, Leçons importantes, p. 19'},
{id:'six',p:'6<br>points',l:'6 points',t:'l',q:'Quelles sont les six <span class="v">obligations</span> des ablutions ?',fr:['Se laver le visage, y compris se rincer la bouche et le nez.','Se laver les bras jusqu’aux coudes.','Passer les mains mouillées sur toute la tête, y compris les oreilles.','Se laver les pieds jusqu’aux chevilles.','Observer l’ordre de ces obligations.','Les exécuter sans interruption.'],ar:['غسل الوجه ومنه المضمضة والاستنشاق','غسل اليدين مع المرفقين','مسح جميع الرأس ومنه الأذنان','غسل الرجلين مع الكعبين','الترتيب','الموالاة']},
{id:'neuf',p:'Mot<br>neuf',l:'mot neuf',t:'mot',nv:1,im:'photo2',ar:'نَكْتُبُ',fr:'nous écrivons',ph:'<b class="v">نَكْتُبُ</b> الدَّرْسَ فِي الدَّفْتَرِ',d:'<b class="v">Nous écrivons</b> la leçon dans le cahier.',n:'vient de <span class="ar">كَتَبَ</span> · écrire (il a écrit)'},
{id:'hadith',p:'Hadith',l:'hadith',t:'c',q:'Que devient ce qu’on ajoute à la religion ?',a:'من أحدث في أمرنا هذا ما ليس منه فهو رد',r:'Quiconque introduit dans notre affaire (cette religion) ce qui n’en fait pas partie, cela est rejeté.',s:'Al Bukhârî et Muslim · 40 Nawawi, hadith 5'}];
var NOMS={A:'Deux blocs',B:'Carré',C:'Rideau',D:'Tuiles',E:'Épurée',F:'Carte photo'},FACON={A:1,E:5,C:2,F:6,D:3,B:4};
var ici={k:'A',c:0},$=function(i){return document.getElementById(i)};
var D=function(k,h){return '<div class="'+k+'">'+(h||'')+'</div>'},P=function(k,h,l){return '<p class="'+k+'"'+(l?' lang="ar"':'')+'>'+h+'</p>'};
function image(K,c){if(!c.im)return '';var f=PHOTOS[c.im],i='<img alt="'+f.nom+'" src="'+f.data+'"';
  return K==='C'||K==='F'?D('bande'+(c.im==='photo2'?' b2':''),i+'>'):i+' class="im'+(K==='D'?'':' rond')+'">'}
function mots(K,c){var z1,z2,n='',im=image(K,c),pl=function(h){return D('pl',h)},sep='';
  if(c.t==='mot'){z1=P('m ar a1',c.ar,1)+pl(P('t k a2',c.fr));sep=K==='A'?D('sep'+(c.nv?' a4':' k')):'';
    z2=P('p ar a3',c.ph,1)+sep+pl(P('d k a4',c.d));if(c.n)n=D('n k a5','<b>NOTE</b>'+c.n)}
  else{var tu=function(h){return K==='D'?D('tu',h):h};z1=P('q',c.q);z2=c.t==='q'?pl(tu(P('r k',c.r))+tu(P('ra ar k',c.a,1))):pl(tu(D('g k','“')+P('ha ar k',c.a,1))+tu(P('hf k',c.r)+P('src hs k',c.s)));if(c.t==='q')n=P('src k',c.s)}
  z1=D('z1',z1);z2=D('z2',z2);
  if(K==='B')return D('z',im+z1+D('sep')+z2)+n;
  if(K==='F')return D('z',im+z1+z2)+n;
  if(K==='E')return im+z1+D('pt')+z2+n;
  return im+z1+z2+n}
function six(f,c,retour){var q=P('q',c.q),li=function(h,i,k){return '<li><button type="button" class="li '+(k||'')+'" data-i="'+i+'" aria-label="Point '+(i+1)+'"><i class="no">'+(i+1)+'</i>'+h+'</button></li>'};
  if(f===1)return D('c f1',q+'<ol>'+c.fr.map(function(x,i){return li('<span class="fr k">'+x+'</span>',i)}).join('')+'</ol><ol>'+c.ar.map(function(x,i){return li('<span class="ar k" lang="ar">'+x+'</span>',i)}).join('')+'</ol>'+(retour?'<button type="button" class="tv">Un par un</button>':''));
  if(f===2||f===3)return D('c f'+f,q+'<ol>'+c.fr.map(function(x,i){var F='<span class="fr">'+x+'</span>',A='<span class="ar" lang="ar">'+c.ar[i]+'</span>';return li('<span class="x k">'+(f===2?F+A:A+F)+'</span>',i,f===2&&!i?'suite':'')}).join('')+'</ol>');
  var num=c.fr.map(function(x,i){return i});
  if(f===5)return D('c f5',q+'<ol>'+num.map(function(i){return li('<span class="x k"><span class="fr">'+c.fr[i]+'</span><span class="ar" lang="ar">'+c.ar[i]+'</span></span>',i)}).join('')+'</ol>');
  if(f===6)return D('c f6',q+'<ol>'+num.map(function(i){return li('<span class="x k"><span class="ar" lang="ar">'+c.ar[i]+'</span><span class="fr">'+c.fr[i]+'</span></span>',i)}).join('')+'</ol><button type="button" class="lg k" aria-label="Changer de langue" aria-pressed="false"><span lang="ar">ع</span><span>Fr</span></button>');
  return D('c f4',q+D('z','<i class="no">1</i>'+D('pile',c.fr.map(function(x,i){return '<div class="'+(i?'':'ici')+'"><div class="'+(retour?'k':'')+'">'+P('ar',c.ar[i],1)+P('fr',x)+'</div></div>'}).join('')))+D('pas',c.fr.map(function(x,i){return '<button type="button" data-p="'+i+'" aria-label="Point '+(i+1)+'" aria-pressed="'+!i+'">'+(i+1)+'</button>'}).join(''))+'<button type="button" class="tv k">Tout voir</button>')}
var tout=false; /* B, 6 points : un par un, ou la liste */
function peint(dos){var K=ici.k,c=CAS[ici.c],f=c.t==='l'?(K==='B'&&tout?1:FACON[K]):0;
  $('nom').innerHTML='<b>'+K+'</b>'+NOMS[K];
  var e=$('carte');e.className='e '+K+' '+c.id+(c.im?' photo':'')+(c.n?'':' sansn')+(c.nv?' nv':'')+(c.nv||dos?' dos':'');
  e.innerHTML=D('h',(c.nv?'<b>NOUVEAU</b>':'')+'<i></i>7/20')+(f?six(f,c,K==='B'):D('c',mots(K,c)))+
    D('bt',c.nv?'<button type="button" class="oui plein" data-b="rejoue">Suivant</button>':'<button type="button" class="voir" data-b="voir">'+(f&&f!==4?'Tout voir':'Voir')+'</button><button type="button" class="non k" data-b="devant">À revoir</button><button type="button" class="oui k" data-b="devant">Je sais</button>');
  var vieux=document.querySelector('.onglets .coeur');if(vieux)vieux.remove();
  document.querySelector('.onglets').appendChild(Coeur.bouton('v2-carte-'+K+'-'+c.id,NOMS[K]+' / '+c.id));
  [].forEach.call($('on').children,function(b){b.setAttribute('aria-pressed',b.dataset.k===K)});
  [].forEach.call($('cas').children,function(b,i){b.setAttribute('aria-pressed',i===ici.c)})}
function point(i){var e=$('carte');[].forEach.call(e.querySelectorAll('.pile>div'),function(x,j){x.className=i===j?'ici':''});
  [].forEach.call(e.querySelectorAll('.pas button'),function(x,j){x.setAttribute('aria-pressed',i===j)});e.querySelector('.z .no').textContent=i+1;suivant()}
/* B, un par un : un seul bouton, « Voir » le point affiché puis « Suivant » ; « Je sais » quand les 6 sont vus */
function courant(){return +$('carte').querySelector('.z .no').textContent-1}
function suivant(){var e=$('carte'),v=e.querySelector('.voir');v.textContent=e.querySelector('.pile>div:nth-child('+(courant()+1)+')>.k')?'Voir':'Suivant'}
function voirPoint(){var e=$('carte'),i=courant(),x=e.querySelector('.pile>div:nth-child('+(i+1)+')>div'),p=e.querySelectorAll('.pas button');
  if(x.classList.contains('k')){x.classList.remove('k');p[i].classList.add('vu');if(!e.querySelector('.pile .k'))e.classList.add('dos');else suivant()}
  else for(var n=1;n<6;n++){var j=(i+n)%6;if(!p[j].classList.contains('vu'))return point(j)}}
function ouvre(b){b.classList.add('vu');var k=b.querySelector('.k');if(k)k.classList.remove('k')}
$('carte').addEventListener('click',function(ev){var e=$('carte'),t=ev.target,dos=e.classList.contains('dos'),b=t.closest('[data-b]'),c=CAS[ici.c];
  if(b){if(b.dataset.b==='voir'){if(e.querySelector('.f4'))return voirPoint();e.classList.add('dos');[].forEach.call(e.querySelectorAll('.suite'),function(x){x.classList.remove('suite')})}else peint();return}
  if(t.closest('.tv')){tout=!tout;return peint(true)}
  if(c.t!=='l'){if(!dos)e.classList.add('dos');return}
  if(t=ev.target.closest('[data-p]'))return point(+t.dataset.p);
  if(ev.target.closest('.f4 .z')){if(!dos)return voirPoint();return point((courant()+1)%6)}
  var lg=ev.target.closest('.lg');if(lg){var fr=lg.getAttribute('aria-pressed')!=='true';lg.setAttribute('aria-pressed',fr);[].forEach.call(e.querySelectorAll('.li'),function(x){x.classList.toggle('tr',fr)});return}
  var li=ev.target.closest('.li');if(!li||dos&&!li.closest('.f1,.f6'))return;
  if(li.closest('.f1')){var i=li.dataset.i,deja=li.classList.contains('on');[].forEach.call(e.querySelectorAll('.li'),function(x){var y=x.dataset.i===i;x.classList.toggle('on',y&&!deja);if(y&&!dos&&!x.classList.contains('vu'))ouvre(x)})}
  else if(li.closest('.f2')){var s=e.querySelector('.suite');if(s){ouvre(s);s.classList.remove('suite');var n=e.querySelector('.li:not(.vu)');if(n)n.classList.add('suite')}}
  else if(li.closest('.f5')){var a=li.dataset.i&~1;[a,a+1].forEach(function(n){ouvre(e.querySelector('.li[data-i="'+n+'"]'))})}
  else if(li.closest('.f6')){if(dos||li.classList.contains('vu'))li.classList.toggle('tr');else ouvre(li)}
  else if(!li.classList.contains('vu'))ouvre(li);
  if(!e.querySelector('.li:not(.vu)'))e.classList.add('dos')});
Object.keys(NOMS).forEach(function(K){var b=document.createElement('button');b.type='button';b.dataset.k=K;b.innerHTML='<i>'+K+'</i>';b.setAttribute('aria-label','Carte '+K+', '+NOMS[K]);b.onclick=function(){ici.k=K;tout=false;peint();scrollTo(0,0)};$('on').appendChild(b)});
CAS.forEach(function(c,i){var b=document.createElement('button');b.type='button';b.dataset.cas=c.id;b.innerHTML=c.p;b.onclick=function(){ici.c=i;tout=false;peint();scrollTo(0,0)};$('cas').appendChild(b)});
$('credits').innerHTML='Photos : '+Object.keys(PHOTOS).map(function(k){var p=PHOTOS[k];return '<a href="'+p.url+'" target="_blank" rel="noopener"><bdi>'+p.nom+'</bdi></a>, <bdi dir="ltr">'+p.credit+'</bdi>'}).join('<br>');
peint();
})();
