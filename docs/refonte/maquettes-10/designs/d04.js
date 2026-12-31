(function(){
var I=function(p,s){return '<svg viewBox="0 0 24 24" width="'+(s||24)+'" height="'+(s||24)+'" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">'+p+'</svg>'};
var PLAY='<path d="M8 5l11 7-11 7z" fill="currentColor"/>',BACK='<path d="M15 5l-7 7 7 7"/>',SON='<path d="M4 9h4l5-4v14l-5-4H4zM17 8.500a5 5 0 010 7"/>',OK='<path d="M5 12.500l4.5 4.500L19 7"/>';
var P=[[180,600],[262,566],[280,508],[206,478],[116,470],[76,416],[124,366],[214,356],[282,312],[240,254],[150,240],[180,172]];
var etoiles='';for(var i=0;i<60;i++)etoiles+='<circle cx="'+(i*97%357)+'" cy="'+(i*59%700)+'" r="'+(i%5?0.8:1.5)+'" fill="#bcd0ff" opacity="'+(i%3?0.45:0.9)+'"/>';
function lant(p,n,etat){var x=p[0],y=p[1],on=etat>0;
return '<g transform="translate('+x+' '+y+')">'+(etat===2?'<circle r="36" fill="#ffc857" opacity=".18"/><circle r="27" fill="#ffc857" opacity=".25"/>':'')+'<path d="M-6-18h12M-10-13h20l-3 26h-14z" fill="'+(on?'#ffc857':'#1a2752')+'" stroke="'+(on?'#ffe6a8':'#4a5d99')+'" stroke-width="2" stroke-linejoin="round"/><text y="5" text-anchor="middle" font-size="12" font-weight="700" fill="'+(on?'#3a2300':'#9fb0e0')+'">'+n+'</text></g>'}
function carte(fait){var d='M'+P[0].join(' ');for(var i=1;i<12;i++){var a=P[i-1],b=P[i];d+='Q'+a[0]+' '+b[1]+' '+b.join(' ')}
var s='<svg class="map" viewBox="0 0 360 738" width="100%" height="738"><rect width="100%" height="738" fill="#081030"/>'+etoiles+'<path d="M0 690Q90 640 180 680T360 660V738H0z" fill="#0d1a42"/><path d="'+d+'" fill="none" stroke="#2a3a72" stroke-width="12" stroke-linecap="round"/><path d="'+d+'" fill="none" stroke="#ffc857" stroke-width="2.500" stroke-dasharray="3 9" stroke-linecap="round"/>';
for(i=0;i<12;i++)s+=lant(P[i],i+1,i<fait?1:i===fait?2:0);return s+'</svg>'}
var cote=function(x,y,t){return '<button class="pan" data-go="k" style="left:'+x+'px;top:'+y+'px">'+t+'</button>'};
var vue=function(fait,titre,sous){return carte(fait)+'<div class="ti"><b>'+titre+'</b><span>'+sous+'</span></div>'+cote(10,96,'Coran')+cote(262,96,'Savants')+cote(10,282,'Arabe')+cote(278,414,'Livres')};
var haut=function(go){return '<div class="h"><button class="r" data-go="'+go+'" aria-label="Retour">'+I(BACK)+'</button>'+Maq.son('r')+'</div>'};
var NK=0;
var sent=function(t,l){return '<section><h3>'+t+'</h3><div>'+l.map(function(x){return '<button data-go="k'+(NK++)+'"><i></i>'+x+'</button>'}).join('')+'</div></section>'};
window.DESIGNS.push({n:4,nom:'La Route',idee:'Toute l’app est une carte de nuit : une route et 12 lanternes.',faiblesse:'La recherche n’a pas de place naturelle ; la carte est chargée sur un petit écran.',start:'a',k:{vue:vue},
css:'.e{background:#081030;color:#eaf0ff;font-family:system-ui,sans-serif}button{font:inherit;color:inherit;border:0;background:none;padding:0}.map{display:block;position:absolute;left:0;top:0}'+
'.ti{position:absolute;top:18px;left:0;right:0;text-align:center}.ti b{display:block;font:400 26px Georgia,serif;color:#ffe6a8}.ti span{color:#9fb0e0}'+
'.pan{position:absolute;min-width:72px;padding:13px 10px;background:#1c2a5e;border:1px solid #5a6fb5;clip-path:polygon(0 0,86% 0,100% 50%,86% 100%,0 100%);text-align:left;font-weight:600}'+
'.go{position:absolute;left:18px;right:18px;bottom:20px;height:68px;border-radius:34px;background:#ffc857;color:#2c1b00;font-size:20px;font-weight:800;display:flex;align-items:center;justify-content:center;gap:10px;box-shadow:0 0 34px #ffc85766;width:324px}'+
'.h{display:flex;justify-content:space-between;padding:14px 16px}.r{width:46px;height:46px;border-radius:50%;border:1px solid #3d5097;display:grid;place-items:center}'+
'.c{text-align:center;padding:0 22px}h1{font:400 27px Georgia,serif;color:#ffe6a8;margin:14px 0 8px}p{color:#9fb0e0;margin:0;line-height:1.4}'+
'.lec{display:flex;align-items:center;gap:14px;width:316px;margin:12px auto 0;padding:16px;border-radius:18px;background:#121f4d;border:1px solid #2a3a72;text-align:left}.lec i{flex:none;width:42px;height:42px;border-radius:50%;border:2px solid #ffc857;color:#ffc857;display:grid;place-items:center}'+
'.vid{display:grid;place-items:center;position:relative;height:250px;margin-top:10px}.vid svg.fd{position:absolute;left:0;top:0}.vid .pl{position:relative;width:76px;height:76px;border-radius:50%;background:#081030cc;display:grid;place-items:center;color:#ffc857}'+
'.br{height:5px;background:#2a3a72;margin:0 22px}.br i{display:block;width:80%;height:5px;background:#ffc857}'+
'.k{padding:0 14px}.k h1{text-align:center;margin:0 0 6px}section{margin-top:14px}section h3{margin:0 0 8px;font:400 19px Georgia,serif;color:#ffe6a8}section div{position:relative;display:flex;justify-content:space-between;background:linear-gradient(#2a3a72,#2a3a72) 0 9px/100% 3px no-repeat}section button{min-height:58px;display:flex;flex-direction:column;align-items:center;justify-content:flex-start;width:104px;text-align:center;font-size:13.500px;line-height:1.3}section i{display:block;width:20px;height:20px;margin:0 auto 8px;border-radius:50%;background:#ffc857;box-shadow:0 0 14px #ffc857}',
ecrans:{
a:vue(2,'Le Chemin','Étape 3 sur 12')+'<button class="go" data-go="h">'+I(PLAY)+'Continuer</button>',
h:haut('a')+'<div class="c"><svg width="130" height="130" viewBox="0 0 130 130" fill="none" stroke-width="10" stroke-linecap="round"><path d="M72 9a57 57 0 010 112" stroke="#2a3a72"/><path d="M58 121a57 57 0 010-112" stroke="#2a3a72"/><text x="65" y="78" text-anchor="middle" fill="#ffc857" font-size="40" font-family="Georgia">3</text></svg><h1>Les 6 piliers de la foi</h1><p>Les 6 piliers de la foi ; l’excellence (ihsân)</p><p style="margin-top:8px">Ibn Bâz, Leçons importantes · vérifié ✓</p></div><button class="lec" data-go="l"><i>'+I(PLAY,18)+'</i><b>Leçon 3</b></button><button class="lec" data-go="l5"><i>'+I(PLAY,18)+'</i><b>Leçon 5</b></button><button class="go" data-go="l">Commencer</button>',
l:haut('h')+'<div class="vid"><svg class="fd" width="100%" height="250" viewBox="0 0 360 250"><rect width="100%" height="250" fill="#121f4d"/><circle cx="290" cy="56" r="24" fill="#ffe6a8"/><path d="M0 190L90 110l70 70 70-90 130 110v50H0z" fill="#1c2f6e"/></svg>'+Maq.lire('pl',34)+'</div><div class="br" style="margin-top:14px"><i></i></div><div class="c"><h1>Leçon 3</h1><p>Ibn Bâz · vérifié ✓</p><h1 style="margin-top:44px;font-size:40px">الإيمان</h1><p>la foi</p></div><button class="go" data-go="f">'+I(OK)+'Carte vue, fini</button>',
f:vue(3,'Lanterne allumée','Étape 4 : Les catégories du tawhîd')+'<button class="go" data-go="h4">Continuer</button>',
k:haut('a')+'<div class="k"><h1>Chemins de côté</h1>'+sent('Coran',['As-Soudays','Al-Housarî','Ach-Chouraym'])+sent('Arabe',['Qawâ’id al-I’râb','Poème al-Yatîma','Lire et comprendre'])+sent('Livres',['40 Nawawi','Trois fondements','Livre du Tawhîd'])+sent('Savants',['Ibn Bâz','Ibn ’Outheymine','Sâlih al-Fawzân'])+'</div><button class="go" data-go="a">Revenir sur la route</button>'
}});
(function(){var d=window.DESIGNS[window.DESIGNS.length-1],E=d.ecrans,M=window.Maq;
var haut=function(go){return '<div class="h"><button class="r" data-go="'+go+'" aria-label="Retour"><svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="1.9"><path d="M15 5l-7 7 7 7"/></svg></button>'+M.son('r')+'</div>'};
E.l5=E.l.replace('<h1>Leçon 3</h1>','<h1>Leçon 5</h1>');
var vid=E.l.match(/<div class="vid">.*?<\/label><\/div>/)[0];
for(var s=4;s<=12;s++){var t=s===4?'Les catégories du tawhîd':'Étape '+s;
 E['h'+s]=haut(s===4?'f':'f'+(s-1))+'<div class="c"><h1 style="margin-top:60px;font-size:80px">'+s+'</h1><h1>'+t+'</h1><p>Étape '+s+' sur 12</p></div><button class="go" data-go="s'+s+'">Commencer</button>';
 E['s'+s]=haut('h'+s)+vid+'<div class="c"><h1>'+t+'</h1><p>Étape '+s+' sur 12</p></div><button class="go" data-go="f'+s+'">Fini</button>';
 E['f'+s]=d.k.vue(s,'Lanterne allumée',s<12?'Étape '+(s+1)+' sur 12':'12 sur 12')+(s<12?'<button class="go" data-go="h'+(s+1)+'">Continuer</button>':'<button class="go" data-go="a">Revoir depuis le début</button>');}
var G=[['Coran',['As-Soudays','Al-Housarî','Ach-Chouraym']],['Arabe',['Qawâ’id al-I’râb','Poème al-Yatîma','Lire et comprendre']],['Livres',['40 Nawawi','Trois fondements','Livre du Tawhîd']],['Savants',['Ibn Bâz','Ibn ’Outheymine','Sâlih al-Fawzân']]],n=0;
G.forEach(function(g){g[1].forEach(function(x){E['k'+(n++)]=haut('k')+vid+'<div class="c"><h1>'+x+'</h1><p>'+g[0]+'</p></div><button class="go" data-go="a">Revenir sur la route</button>'})});
})();
})();
