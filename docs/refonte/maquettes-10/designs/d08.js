(function(){
var I=function(p,s){return '<svg width="'+(s||24)+'" height="'+(s||24)+'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">'+p+'</svg>'};
var ROND='<circle cx="12" cy="12" r="8"/><circle cx="12" cy="4" r="2" fill="currentColor"/><circle cx="19" cy="16" r="2" fill="currentColor"/><circle cx="5" cy="16" r="2" fill="currentColor"/>',EXP='<circle cx="12" cy="12" r="9"/><path d="M15.500 8.500l-2 5-5 2 2-5z"/>',PLAY='<path d="M8 5l11 7-11 7z" fill="currentColor"/>',PLUS='<path d="M12 5v14M5 12h14"/>',BACK='<path d="M15 5l-7 7 7 7"/>';
function nav(on){return '<nav><button data-go="a" class="'+(on==='a'?'on':'')+'">'+I(ROND)+'Cercle</button><button data-go="x" class="'+(on==='x'?'on':'')+'">'+I(EXP)+'Explorer</button></nav>'}
function membre(l,n,f){return '<div class="m'+(n==='Toi'?' toi':'')+'"><span class="'+(f?'plein':'vide')+'">'+l+'</span><small>'+n+'</small></div>'}
function disque(go,c){return '<button class="disque" data-go="'+go+'"><svg width="230" height="230" viewBox="0 0 230 230"><circle cx="115" cy="115" r="113" fill="#e8805a"/><circle cx="115" cy="115" r="90" fill="#f2b56b"/><circle cx="115" cy="115" r="66" fill="#fbe0a8"/></svg><span>'+I(PLAY,44)+'</span></button>'}
function ret(go){return '<button class="ret" data-go="'+go+'" aria-label="Retour">'+I(BACK)+'</button>'}
var NP=0;
function prop(t,q){var k=NP++;return '<div class="p"><button class="pv" data-go="x'+k+'" aria-label="Écouter">'+I(PLAY,18)+'</button><span><b>'+t+'</b><small>'+q+'</small></span>'+Maq.tg('plus',I(PLUS,20),'✓','Proposer au cercle')+'</div>'}
window.DESIGNS.push({n:8,nom:'Le Cercle',idee:'La famille ou les amis suivent la même leçon cette semaine.',faiblesse:'Il faut des comptes, et une personne seule en profite peu.',
css:`details.d{width:100%;flex:none}details.d summary{list-style:none;cursor:pointer}details.d summary::-webkit-details-marker{display:none}details.d[open] summary{display:none}details.d p{margin:0;text-align:center}.e{background:#10231f;color:#fdf3e3}.s{height:738px;display:flex;flex-direction:column;align-items:center;padding:20px 18px 14px;gap:12px;text-align:center}
button{font:inherit;color:inherit;border:0;background:none;padding:0}
h2{margin:0;font-size:25px;font-weight:800}p{margin:0}small{font-size:13px;color:#9fc3b7}
.disque{position:relative;width:230px;height:230px;flex:none}.disque svg{display:block}.disque span{position:absolute;inset:0;display:flex;align-items:center;justify-content:center;color:#5a2410}
.lec{font-size:18px;font-weight:700;line-height:1.35}
.ms{display:flex;justify-content:center;gap:14px;margin-top:6px}.m{display:flex;flex-direction:column;align-items:center;gap:5px}.m span{width:58px;height:58px;border-radius:50%;display:flex;align-items:center;justify-content:center;font-size:21px;font-weight:800}
.plein{background:#7fe0b0;color:#0c2a20}.vide{border:3px dashed #5d857a;color:#9fc3b7}
.gros{width:100%;height:58px;border-radius:30px;background:#e8805a;color:#2a0d03;font-weight:800;display:flex;align-items:center;justify-content:center;gap:10px;flex:none}
.sec{width:100%;height:54px;border-radius:30px;background:#1d3a33;display:flex;align-items:center;justify-content:center;gap:10px;font-weight:700;flex:none}
nav{margin-top:auto;display:flex;gap:4px;background:#1d3a33;border-radius:40px;padding:6px}nav button{display:flex;align-items:center;gap:8px;padding:0 20px;height:48px;border-radius:30px;font-weight:700}nav .on{background:#fdf3e3;color:#10231f}
.ret{align-self:flex-start;width:48px;height:48px;border-radius:50%;background:#1d3a33;display:flex;align-items:center;justify-content:center;flex:none}
.mot{width:100%;height:66px;border-radius:34px 34px 34px 8px;background:#fdf3e3;color:#10231f;font-weight:800;font-size:17px;flex:none}
.p{width:100%;display:flex;align-items:center;gap:12px;background:#1d3a33;border-radius:40px;padding:10px;text-align:left}.p span{flex:1}.p b{display:block;font-size:15px;line-height:1.3}
.pv,.plus{width:48px;height:48px;border-radius:50%;flex:none;display:flex;align-items:center;justify-content:center;background:#f2b56b;color:#3a1d05}.plus{background:#7fe0b0}
.bas{margin-top:auto;width:100%;display:flex;flex-direction:column;gap:10px}`,
start:'a',ecrans:{
a:'<div class="s"><h2>Notre cercle</h2><small>La leçon de la semaine</small>'+disque('v')+'<p class="lec">Aimer le bien pour autrui</p><small>’Abdallâh al-Moutlaq ✓</small><div class="ms">'+membre('T','Toi',0)+membre('A','A.',1)+membre('M','M.',1)+membre('S','S.',0)+'</div><details class="d" style="margin-top:8px"><summary class="sec">'+I(PLUS)+'Inviter</summary><p class="sec">Lien prêt à envoyer ✓</p></details><button data-go="z" style="min-height:44px;color:#9fc3b7;text-decoration:underline">Seul, sans cercle</button>'+nav('a')+'</div>',
v:'<div class="s">'+ret('a')+disque('f')+'<p class="lec">Aimer le bien pour autrui</p><small>’Abdallâh al-Moutlaq ✓ · 9 min</small><div class="bas"><button class="gros" data-go="f">J’ai fini</button></div></div>',
f:'<div class="s">'+ret('v')+'<h2 style="margin-top:30px">Un mot au cercle ?</h2><small>Un seul geste</small><div class="bas" style="margin-top:40px;gap:16px"><button class="mot" data-go="m0">Terminé</button><button class="mot" data-go="m1">À écouter ensemble ?</button><button class="mot" data-go="m2">Merci</button></div><div class="bas"><button class="sec" data-go="a">Sans mot</button></div></div>',
z:'<div class="s">'+ret('a')+'<h2>Mon chemin</h2>'+disque('vz')+'<p class="lec">Leçon 2 · Kitâb at-Tawhîd</p><small>Ibn ’Outheymine ✓</small><div class="bas"><button class="sec" data-go="a">'+I(PLUS)+'Créer un cercle</button></div></div>',
x:'<div class="s"><h2>Explorer</h2><small>Touche + pour proposer au cercle</small>'+prop('Sourates ad-Douhâ et ach-Charh','Coran · ’Abd al-Mouhsin al-Qâsim ✓')+prop('Les Quarante Hadiths d’an-Nawawî','Livre · Sâlih ibn Houmayd ✓')+prop('Le mérite de l’aumône','’Abdallâh al-Moutlaq ✓')+prop('Un conseil sur la médisance','Mouhammad al-Moukhtâr ach-Chinqîtî ✓')+nav('x')+'</div>'
}});
(function(){var d=window.DESIGNS[window.DESIGNS.length-1],E=d.ecrans,M=window.Maq;
var disq=E.a.match(/<button class="disque".*?<\/button>/)[0].replace(/^<button class="disque" data-go="v">/,'').replace(/<span>.*<\/span><\/button>$/,'');
var ret=function(go){return E.v.match(/<button class="ret".*?<\/button>/)[0].replace('data-go="a"','data-go="'+go+'"')};
var page=function(back,t,s){return '<div class="s">'+ret(back)+'<div class="disque">'+disq+M.lire('jj',44)+'</div><p class="lec">'+t+'</p><small>'+s+'</small><div class="bas"><button class="gros" data-go="f">J’ai fini</button></div></div>'};
E.v=page('a','Aimer le bien pour autrui','’Abdallâh al-Moutlaq ✓ · 9 min');
E.vz=page('z','Leçon 2 · Kitâb at-Tawhîd','Ibn ’Outheymine ✓');
[['Sourates ad-Douhâ et ach-Charh','’Abd al-Mouhsin al-Qâsim ✓'],['Les Quarante Hadiths d’an-Nawawî','Sâlih ibn Houmayd ✓'],['Le mérite de l’aumône','’Abdallâh al-Moutlaq ✓'],['Un conseil sur la médisance','Mouhammad al-Moukhtâr ach-Chinqîtî ✓']].forEach(function(x,i){E['x'+i]=page('x',x[0],x[1])});
['Terminé','À écouter ensemble ?','Merci'].forEach(function(m,i){E['m'+i]='<div class="s">'+ret('f')+'<h2 style="margin-top:150px">'+m+'</h2><small>Envoyé au cercle ✓</small><div class="bas"><button class="gros" data-go="a">Retour au cercle</button></div></div>'});
d.plus='.tg.jj{position:absolute;inset:0;border-radius:50%;color:#5a2410}.tg.plus{font-weight:800;font-size:22px}';
})();
(function(){var d=window.DESIGNS[window.DESIGNS.length-1];
d.plus+='.e.fait .m.toi span{border:0;background:#7fe0b0;color:#0c2a20}';
document.addEventListener('click',function(ev){var p=ev.composedPath(),t=p[0],sec=document.getElementById('d8');if(!sec||p.indexOf(sec)<0)return;
 var e=sec.querySelector('.tel').shadowRoot.querySelector('.e');
 if(t.closest&&t.closest('.bas [data-go="f"]')&&e.dataset.ecran==='v')e.classList.add('fait');
 else if(t.closest&&t.closest('#d8>.bas>button'))e.classList.remove('fait')},true);
})();
})();
