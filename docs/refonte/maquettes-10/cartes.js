(function(){
/* ---- textes : tous pris dans la maquette 4 (data.js, memoire4.js, chemin4.js) ; arabe des cas « question » et « six » : voir sources.txt ---- */
var CAS=[
{id:'note',p:'Mot<br>+ note',t:'mot',im:'porte',ar:'بَابًا',fr:'un chapitre',ph:'اَلْيَوْمَ نَقْرَأُ <b class="v">بَابًا</b> جَدِيدًا',d:'Aujourd’hui, nous lisons un nouveau <b class="v">chapitre</b>.',n:'vient de <span class="ar">بَاب</span> · porte, chapitre'},
{id:'mot',p:'Mot<br>seul',t:'mot',ar:'سُؤَالٌ',fr:'une question',ph:'هٰذَا <b class="v">سُؤَالٌ</b> مُهِمٌّ',d:'C’est <b class="v">une question</b> importante.'},
{id:'question',p:'Question',t:'q',q:'Qu’est-ce que <span class="v">l’excellence</span> (ihsân) ?',r:'<span class="v">L’excellence</span> est d’adorer Allah comme si tu Le voyais, bien que tu ne puisses pas Le voir, Lui te voit.',a:'أن تعبد الله كأنك تراه، فإن لم تكن تراه فإنه يراك',s:'Ibn Bâz, Leçons importantes, p. 19'},
{id:'six',p:'6<br>points',t:'l',q:'Quelles sont les six <span class="v">obligations</span> des ablutions ?',l:['Se laver le visage, y compris se rincer la bouche et le nez.','Se laver les bras jusqu’aux coudes.','Passer les mains mouillées sur toute la tête, y compris les oreilles.','Se laver les pieds jusqu’aux chevilles.','Observer l’ordre de ces obligations.','Les exécuter sans interruption.'],la:['غسل الوجه ومنه المضمضة والاستنشاق','غسل اليدين مع المرفقين','مسح جميع الرأس ومنه الأذنان','غسل الرجلين مع الكعبين','الترتيب','الموالاة'],s:'Ibn Bâz, Leçons importantes, p. 33'},
{id:'neuve',p:'Mot<br>neuf',t:'mot',nv:1,im:'plume',ar:'نَكْتُبُ',fr:'nous écrivons',ph:'<b class="v">نَكْتُبُ</b> الدَّرْسَ فِي الدَّفْتَرِ',d:'<b class="v">Nous écrivons</b> la leçon dans le cahier.',n:'vient de <span class="ar">كَتَبَ</span> · écrire (il a écrit)'},
{id:'citation',p:'Hadith',t:'c',q:'Que devient ce qu’on ajoute à la religion ?',a:'من أحدث في أمرنا هذا ما ليس منه فهو رد',r:'« Quiconque introduit dans notre affaire (cette religion) ce qui n’en fait pas partie, cela est rejeté. »',s:'Al Bukhârî et Muslim · 40 Nawawi, hadith 5'}];
/* ---- morceaux ---- */
var HP='<svg viewBox="0 0 24 24"><path d="M4 9.500v5h3.500L12 18.500v-13L7.500 9.500zM15.500 9a4 4 0 0 1 0 6M18 6.500a8 8 0 0 1 0 11"/></svg>';
var D=function(k,h){return '<div class="'+k+'">'+(h||'')+'</div>'};
function P(c,f){ /* f : 0 devant, 1 dos ; pour une carte neuve 0 = début, 1 = 3 s après */
  var o={};var att=c.nv&&!f;
  o.im=c.im?'<img class="im" alt="" src="'+PHOTO[c.im]+'">':'';
  o.m='<p class="m ar">'+c.ar+'</p>';o.t='<p class="t">'+c.fr+'</p>';
  o.p='<p class="p ar'+''+'">'+c.ph+'</p>';o.d='<p class="d">'+c.d+'</p>';
  o.hp='<div class="'+(c.nv&&f?'lit':'')+'"><span class="hp">'+HP+(att?'dans 3 s':c.nv?'2 fois':'')+'</span></div>';
  o.n=c.n?'<div class="n'+(att?' inv':'')+'"><b>Note</b>'+c.n+'</div>':'';
  o.q='<p class="q">'+c.q+'</p>';o.s='<p class="src">'+c.s+'</p>';
  o.r='<p class="r">'+c.r+'</p>'+D('g8')+'<p class="ra ar">'+c.a+'</p>';
  o.cit='<div class="cit"><p class="fr">'+c.r+'</p><p class="ar">'+c.a+'</p></div>';
  o.rep=c.t==='c'?o.cit+o.s:o.r+D('g16')+o.s;
  o.li=c.l?'<ol class="li'+(f?'':' o')+'">'+c.l.map(function(x,i){return '<li><i>'+(i+1)+'</i><div class="x">'+(f?'<p class="fr">'+x+'</p><p class="ar">'+c.la[i]+'</p>':'')+'</div></li>'}).join('')+'</ol>':'';
  return o}
/* ---- les 10 : chaque fonction rend le corps d'un écran ---- */
var V=[
{nom:'Fidèle',idee:'Ton Anki, plus propre',f:function(c,f,o){
  if(c.t==='mot')return !f&&!c.nv?o.im+D('milieu',o.m):o.im+(c.im?D('g8'):D('g28')+D('g28'))+o.m+o.t+D('mt')+o.p+o.d+D('g8')+o.hp+D('pousse')+o.n;
  if(c.t==='l')return o.q+D('g16')+o.li+(f?D('pousse')+o.s:'');
  return f?D('milieu',o.q+'<div class="mt" style="align-self:center"></div>'+o.rep):D('milieu',o.q)}},
{nom:'Fil',idee:'Tu descends, sans jamais remonter',f:function(c,f,o){
  var pt=function(h,y,k){return '<div class="pt'+(k?' k':'')+'" style="--y:'+y+'px">'+h+'</div>'};
  if(c.t==='mot')return !f&&!c.nv?D('g28')+pt(o.m,30,1):D('g28')+pt(o.m,30,1)+pt(o.t,6,1)+D('g28')+D('g8')+pt(o.d,7)+D('g8')+pt(o.p+o.hp,18)+(c.n?D('g28')+'<div class="pt'+(c.nv&&!f?' inv':'')+'" style="--y:14px">'+o.n+'</div>':'');
  if(c.t==='l')return pt(o.q,8,1)+D('g16')+o.li+(f?D('pousse')+o.s:'');
  return D('g28')+pt(o.q,9,1)+(f?D('g28')+(c.t==='c'?pt(o.cit,20)+D('g8')+o.s:pt('<p class="r">'+c.r+'</p>',8)+D('g16')+pt('<p class="ra ar" style="text-align:left">'+c.a+'</p>',14)+D('g16')+o.s):'')}},
{nom:'Deux blocs',idee:'Deux endroits à regarder, rien ne bouge',f:function(c,f,o){
  if(c.t==='mot')return !f&&!c.nv?D('A',o.m):D('A',o.m+o.t)+D('B',o.p+D('sep')+o.d+D('g8')+o.hp)+o.n;
  if(c.t==='l')return D('A',o.q)+D(f?'B':'B o',o.li+(f?D('g8')+o.s:''));
  return D('A',o.q)+(f?D('B',o.rep):D('B o'))}},
{nom:'Carré',idee:'Tout au centre, tes yeux ne bougent pas',f:function(c,f,o){
  if(c.t==='mot')return !f&&!c.nv?D('k',o.m):D('k',o.m+o.t+D('mt')+o.p+o.d+D('g8')+o.hp)+D('cale')+D('sous',o.n||'');
  if(c.t==='l')return o.q+D('k gr',o.li+(f?D('g8')+o.s:''));
  if(!f)return D('k',o.q.replace('"q"','"q" style="font-size:22px"'));
  return D('haute',o.q)+D('k',c.t==='c'?o.cit:o.r)+D('cale')+D('sous',o.s)}},
{nom:'Affiche',idee:'Très gros, aucun cadre',f:function(c,f,o){
  if(c.t==='mot')return !f&&!c.nv?D('milieu',o.m):o.m+o.t+D('pousse')+o.p+o.d+D('g8')+o.hp+D('pousse')+o.n+D('g16');
  if(c.t==='l')return D('lh',o.q+D('six','6'))+D('g8')+o.li+(f?D('pousse')+o.s+D('g8'):'');
  return f?D('g16')+o.q+D('milieu',o.rep):D('milieu',o.q)}},
{nom:'Rideau',idee:'La question reste, la réponse monte',f:function(c,f,o){
  var haut=c.t==='mot'?o.m:o.q;
  if(!f&&!c.nv)return D('hz',haut)+(c.l?'<div class="lf">'+o.li+'</div>':'')+D('pn pf','Voir la réponse');
  return D('hz',haut)+D('pn',c.t==='mot'?o.t+D('sep')+o.p+o.d+D('g8')+o.hp+D('pousse')+o.n:c.t==='l'?o.li+D('g8')+o.s:D('g16')+o.rep)}},
{nom:'Contexte',idee:'La phrase d’abord, tu devines le mot',f:function(c,f,o){
  if(c.t==='mot'){var b=D('bd',o.t+o.m);
    if(c.nv)return D('g28')+b+D('haut',o.p+o.d+D('g8')+o.hp)+D('pousse')+o.n;
    return D('haut',o.p)+(f?o.d+D('g8')+'<div style="text-align:center">'+o.hp+'</div>'+D('g28')+b+D('g16')+o.n:'')}
  if(c.t==='l')return o.q+D('g8')+o.li+(f?D('pousse')+o.s:'');
  return D('haut',o.q)+(f?D('g28')+D('rp',o.rep):'')}},
{nom:'Pouce',idee:'Tout en bas, près du pouce',f:function(c,f,o){
  if(c.t==='mot')return !f&&!c.nv?o.im+o.m:o.im+D('lg',o.t+o.m)+D('sep')+o.p+o.d+D('g8')+o.hp+D('g16')+(o.n||'');
  if(c.t==='l')return D('pousse')+o.li+(f?D('g8')+o.s:'')+D('sep')+o.q;
  return o.q+(f?D('sep')+o.rep:'')}},
{nom:'Tuiles',idee:'Chaque info a sa case, toujours la même',f:function(c,f,o){
  if(c.t==='mot'){var a=f||c.nv;return D('gr',!a?D('tu w2',o.m):D('tu',o.t)+D('tu',o.m)+D('tu w2',o.p+o.d+D('g8')+o.hp)+(c.n?o.n.replace('class="n','class="w2 n'):''))}
  if(c.t==='l')return D('gr','<div class="w2">'+o.q+'</div>'+c.l.map(function(x,i){return D('tu'+(f?'':' off'),(f?'<p class="fr"><i>'+(i+1)+'</i> '+x+'</p><p class="ar">'+c.la[i]+'</p>':'<i>'+(i+1)+'</i>'))}).join('')+(f?'<div class="w2">'+o.s+'</div>':''));
  if(!f)return D('gr',D('tu w2',o.q)+D('tu off')+D('tu off')+D('tu w2 off'));
  return D('gr',D('tu w2',o.q)+(c.t==='c'?D('tu w2',o.rep):D('tu w2','<p class="r">'+c.r+'</p>')+D('tu w2','<p class="ra ar">'+c.a+'</p>')+D('w2',o.s)))}},
{nom:'Sous-titre',idee:'Comme une vidéo : la phrase passe en bas',f:function(c,f,o){
  if(c.t==='mot')return !f&&!c.nv?D('ce',o.m):D('ce',o.m+o.t)+D('st',o.hp+o.p.replace('class="v"','class="v u"')+o.d)+o.n;
  if(c.t==='l')return o.q+D('g16')+o.li+(f?D('pousse')+o.s:'');
  return D('ce',o.q)+D('st',f?o.rep:'')}}];
/* ---- page ---- */
function ecran(n,c,f){var k='e L'+(n+1)+(f?' dos':' dev')+(c.nv?' nv':'')+(c.t!=='mot'?c.t==='l'?' lis':' sci':'')+(c.im?' i':'');
  if(c.nv)k=k.replace(' dev','');
  var b=f?D('bt',c.nv?'<span class="ok">Suivant</span>':'<span>À revoir</span><span class="ok">Je sais</span>'):c.nv?D('bt vide'):'';
  return '<div class="'+k+'">'+D('h',(c.nv?'<b>Nouveau</b>':'')+'<i></i>7/20')+D('c',V[n].f(c,f,P(c,f)))+b+'</div>'}
/* deux cœurs par version, toujours d'accord */
function jumeaux(a,b){[[a,b],[b,a]].forEach(function(x){x[0].addEventListener('click',function(){if(x[0].textContent!==x[1].textContent)x[1].click()})})}
var m=document.getElementById('m'),z=[];
V.forEach(function(v,n){var s=document.createElement('section');s.id='v'+(n+1);
  var t=document.createElement('div');t.className='tete';t.innerHTML='<div><h2>'+(n+1)+'. '+v.nom+'</h2><p>'+v.idee+'</p></div>';var h=Coeur.bouton('carte-'+(n+1),v.nom),b=Coeur.bouton('carte-'+(n+1),v.nom);jumeaux(h,b);t.appendChild(h);s.appendChild(t);
  var d=document.createElement('div');s.appendChild(d);z.push(d);var l=document.createElement('div');l.className='aime';l.innerHTML='<span>J’aime la '+(n+1)+'</span>';l.appendChild(b);s.appendChild(l);m.appendChild(s)});
var pu=document.getElementById('pu');
function montre(i){var c=CAS[i];z.forEach(function(d,n){d.innerHTML='<p class="et">'+(c.nv?'D’abord : tu lis':'Devant')+'</p>'+ecran(n,c,0)+'<p class="et">'+(c.nv?'3 secondes après : la phrase est lue':'Dos')+'</p>'+ecran(n,c,1)});
  [].forEach.call(pu.children,function(b,j){b.setAttribute('aria-pressed',i===j)})}
CAS.forEach(function(c,i){var b=document.createElement('button');b.type='button';b.innerHTML=c.p;b.dataset.cas=c.id;b.onclick=function(){montre(i)};pu.appendChild(b)});
montre(0);
})();
