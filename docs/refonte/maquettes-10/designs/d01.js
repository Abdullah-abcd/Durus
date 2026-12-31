(function(){
var I=function(p,s){return '<svg viewBox="0 0 24 24" width="'+(s||24)+'" height="'+(s||24)+'" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">'+p+'</svg>'};
var PLAY='<path d="M8 5l11 7-11 7z" fill="currentColor"/>',BACK='<path d="M15 5l-7 7 7 7"/>',SON='<path d="M4 9h4l5-4v14l-5-4H4zM17 8.5a5 5 0 010 7"/>',OK='<path d="M5 12.5l4.5 4.5L19 7"/>';
var haut=function(go){return '<div class="h">'+(go?'<button class="r" data-go="'+go+'" aria-label="Retour">'+I(BACK)+'</button>':'<span></span>')+''+Maq.son('r')+'</div>'};
function anneau(n){var o='';for(var i=0;i<12;i++){var a=(i*30-90+3)*Math.PI/180,b=(i*30-90+27)*Math.PI/180,R=142;
o+='<path d="M'+(150+R*Math.cos(a)).toFixed(1)+' '+(150+R*Math.sin(a)).toFixed(1)+'A142 142 0 0 1 '+(150+R*Math.cos(b)).toFixed(1)+' '+(150+R*Math.sin(b)).toFixed(1)+'" stroke="'+(i<n?'#34e39a':'#1f2a26')+'"/>'}
return '<svg viewBox="0 0 300 300" width="300" height="300" fill="none" stroke-width="8" stroke-linecap="round">'+o+'</svg>'}
var vue='<svg viewBox="0 0 360 420" width="100%" height="420" preserveAspectRatio="xMidYMid slice"><rect width="100%" height="420" fill="#071a14"/><circle cx="258" cy="112" r="38" fill="#d8ffe9" opacity=".85"/><path d="M0 300Q90 220 180 280T360 250V420H0z" fill="#0e3a2a"/><path d="M0 350Q110 290 210 345T360 325V420H0z" fill="#0a2a1f"/></svg>';
var tuile=function(id,ic,t){return '<label for="'+id+'">'+I(ic,40)+'<b>'+t+'</b></label>'};
var liste=function(id,t,l){return '<div class="l '+id+'"><label for="t0" class="ret">'+I(BACK,22)+'<b>'+t+'</b></label>'+l.map(function(x){return '<button data-go="i'+id+'_'+l.indexOf(x)+'">'+I(PLAY,18)+'<span>'+x+'</span></button>'}).join('')+'</div>'};
var LISTES=[['Coran',['Al-Faatiha','Al-Ikhlaas','Al-Falaq','An-Naas']],['Chercher',['Les ablutions','La prière','La croyance']],['Livres',['Les 40 hadiths de Nawawi','Trois fondements','Le Livre du Tawhîd']],['Savants',['Ibn ’Outheymine','Ibn Bâz','Sâlih al-Fawzân','’Abd ar-Razzâq al-Badr']]];
window.DESIGNS.push({n:1,nom:'Le Bouton',idee:'L’app décide tout : un seul gros bouton « Continuer ».',faiblesse:'Celui qui aime choisir peut se sentir enfermé.',start:'a',
css:'.e{background:#000;color:#f2fff8;text-align:center}button,label{font:inherit;color:inherit;border:0;background:none;padding:0;cursor:pointer}.h{display:flex;justify-content:space-between;padding:14px 16px}.r{width:48px;height:48px;border-radius:50%;background:#111715;display:grid;place-items:center}h1{font-size:30px;margin:6px 0 4px;font-weight:600}p{margin:0;color:#8ea79b}'+
'.an{position:relative;width:300px;height:300px;margin:26px auto 0}.go{position:absolute;left:34px;top:34px;width:232px;height:232px;border-radius:50%;background:#34e39a;color:#022015;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:6px;box-shadow:0 0 70px #34e39a55}.go b{font-size:25px}'+
'.pt{position:absolute;left:0;right:0;bottom:34px}.pill{display:inline-block;padding:14px 26px;border-radius:40px;background:#111715;font-size:16px}.vert{display:block;width:320px;margin:0 auto 12px;padding:19px;border-radius:44px;background:#34e39a;color:#022015;font-weight:700;font-size:19px}.gris{display:block;width:320px;margin:0 auto;padding:18px;border-radius:44px;background:#111715;font-size:17px}'+
'.v{position:relative;height:420px}.v .play{position:absolute;left:140px;top:170px;width:80px;height:80px;border-radius:50%;background:#000a;display:grid;place-items:center}.v .h{position:absolute;left:0;right:0;top:0}.barre{height:6px;background:#1f2a26}.barre i{display:block;width:62%;height:6px;background:#34e39a}h2{font-size:22px;margin:22px 20px 8px;font-weight:600}'+
'.carte{width:300px;height:380px;margin:20px auto 26px;border-radius:40px;background:#f2fff8;color:#052418;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:18px;box-shadow:14px 14px 0 -4px #1f4a38,28px 28px 0 -10px #12291f}.carte .ar{font-size:64px}.carte span{font-size:22px}.deux{display:flex;gap:12px;padding:0 20px}.deux button{flex:1;padding:22px 0;border-radius:44px;font-weight:700;font-size:18px}'+
'.rond{width:170px;height:170px;margin:30px auto 22px;border-radius:50%;background:#34e39a;color:#022015;display:grid;place-items:center}'+
'input{display:none}.g{display:grid;grid-template-columns:1fr 1fr;gap:14px;padding:26px 20px}.g label{height:180px;border-radius:50%;background:#111715;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:12px;color:#34e39a;width:153px;height:153px}.g label b{color:#f2fff8}.l{display:none;padding:14px 20px;text-align:left}.l .ret{display:flex;align-items:center;gap:8px;height:48px;font-size:22px;margin-bottom:12px}.l button{display:flex;align-items:center;gap:14px;width:100%;text-align:left;padding:20px 18px;border-radius:30px;background:#111715;margin-bottom:12px;font-size:16px}.l button svg{flex:none;color:#34e39a}'+
'#t1:checked~.g,#t2:checked~.g,#t3:checked~.g,#t4:checked~.g,#t1:checked~.tt,#t2:checked~.tt,#t3:checked~.tt,#t4:checked~.tt{display:none}#t1:checked~.l1,#t2:checked~.l2,#t3:checked~.l3,#t4:checked~.l4{display:block}',
ecrans:{
a:haut()+'<h1>Salam</h1><p>Étape 3 sur 12</p><div class="an">'+anneau(2)+'<button class="go" data-go="b">'+I(PLAY,64)+'<b>Continuer</b><span>Leçon · 3 min</span></button></div><div class="pt"><button class="pill" data-go="e">Autre chose</button></div>',
b:'<div class="v">'+vue+haut('a')+''+Maq.lire('play',34)+'</div><div class="barre"><i></i></div><h2>La différence entre l’islam et la foi</h2><p>Ibn ’Outheymine · vérifié ✓</p><div class="pt"><button class="vert" data-go="c">3 cartes pour retenir</button></div>',
c:haut('b')+'<p>Carte 1 sur 3</p><div class="carte"><b class="ar">الإيمان</b><span>la foi</span></div><div class="deux"><button data-go="d" style="background:#111715">Pas encore</button><button data-go="d" style="background:#34e39a;color:#022015">Je sais</button></div>',
d:haut('a')+'<div class="rond">'+I(OK,90)+'</div><h1>Fini pour aujourd’hui</h1><p style="margin:18px 30px 0">Demain : La foi est-elle le tawhîd ?</p><div class="pt"><button class="vert" data-go="b">Encore une</button><button class="gris" data-go="sh">Partager cette leçon</button></div>',
e:'<input type="radio" name="t" id="t0" checked><input type="radio" name="t" id="t1"><input type="radio" name="t" id="t2"><input type="radio" name="t" id="t3"><input type="radio" name="t" id="t4"><div class="tt">'+haut('a')+'<h1>Autre chose</h1></div><div class="g">'+tuile('t1','<path d="M3 12h2M8 7v10M12 4v16M16 8v8M19 12h2"/>','Coran')+tuile('t2','<circle cx="11" cy="11" r="6.500"/><path d="M16 16l4.500 4.500"/>','Chercher')+tuile('t3','<path d="M5 4h13v16H7a2 2 0 01-2-2zM5 18a2 2 0 012-2h11"/>','Livres')+tuile('t4','<path d="M12 3l8 3v6c0 5-4 8-8 9-4-1-8-4-8-9V6zM8.500 12l2.500 2.500 4.500-5"/>','Savants')+'</div>'+
LISTES.map(function(l,i){return liste('l'+(i+1),l[0],l[1])}).join('')
}});
(function(){var d=window.DESIGNS[window.DESIGNS.length-1],E=d.ecrans,M=window.Maq;
var SON='<path d="M4 9h4l5-4v14l-5-4H4zM17 8.500a5 5 0 010 7"/>';
var LISTES=[['Coran',['Al-Faatiha','Al-Ikhlaas','Al-Falaq','An-Naas']],['Chercher',['Les ablutions','La prière','La croyance']],['Livres',['Les 40 hadiths de Nawawi','Trois fondements','Le Livre du Tawhîd']],['Savants',['Ibn ’Outheymine','Ibn Bâz','Sâlih al-Fawzân','’Abd ar-Razzâq al-Badr']]];
var haut=function(go){return '<div class="h"><button class="r" data-go="'+go+'" aria-label="Retour"><svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M15 5l-7 7 7 7"/></svg></button>'+M.son('r')+'</div>'};
LISTES.forEach(function(l,i){var n=i+1;E['e'+n]=E.e.replace('id="t0" checked','id="t0"').replace('id="t'+n+'"','id="t'+n+'" checked');
 l[1].forEach(function(x,k){E['il'+n+'_'+k]=haut('e'+n)+'<h1 class="ti">'+x+'</h1><p>'+l[0]+'</p>'+M.lire('rond',70)+'<p>Toucher pour écouter</p>'})});
E.sh=M.feuille(E.d,'d','Partager cette leçon',[['Envoyer le lien','Lien prêt'],['Copier','Copié']]);
d.plus='.ti{margin:40px 24px 8px}.e .rond{margin-top:60px;cursor:pointer}.v .h{z-index:1}';
})();
(function(){var d=window.DESIGNS[window.DESIGNS.length-1],E=d.ecrans;
E.cr=E.c;
E.c=E.c.replace('<span>la foi</span>','').replace(/<div class="deux">.*<\/div>/,'<button class="vert" data-go="cr">Voir la réponse</button>');
})();
})();
