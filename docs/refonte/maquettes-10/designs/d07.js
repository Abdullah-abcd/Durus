(function(){
var I=function(p,s){return '<svg width="'+(s||24)+'" height="'+(s||24)+'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">'+p+'</svg>'};
var PLUS='<path d="M12 5v14M5 12h14"/>',REV='<path d="M4 12a8 8 0 1 0 3-6M4 3v4h4"/>',PLAY='<path d="M8 5l11 7-11 7z" fill="currentColor"/>',PLUME='<path d="M4 20l4-1L19 8l-3-3L5 16zM14 7l3 3"/>',ENV='<path d="M12 15V3M8 7l4-4 4 4M5 12v8h14v-8"/>';
function onglets(on){return '<nav>'+[['a','Cahier'],['p','Page'],['r','Revoir'],['s','Sommaire']].map(function(o){return '<button class="o'+(on===o[0]?' on':'')+'" data-go="'+o[0]+'">'+o[1]+'</button>'}).join('')+'</nav>'}
function ecran(on,c){return '<div class="s"><div class="spire"></div><div class="feuille">'+c+'</div>'+onglets(on)+'</div>'}
function gr(){var o='';for(var i=0;i<40;i++){var h=4+Math.round(Math.abs(Math.sin(i*.9)*Math.cos(i*.31))*18);o+='<rect x="'+(i*6)+'" y="'+(12-h/2)+'" width="3" height="'+h+'" rx="1.500"/>'}return '<svg class="son" width="100%" height="24" viewBox="0 0 237 24" preserveAspectRatio="none" fill="#9db8ff">'+o+'</svg>'}
function phrase(n){return '<div class="phr">'+Maq.tg('tps','▶ '+n,'❚❚ Pause','Écouter la '+n)+gr()+'</div>'}
function ligne(go,t,q){return '<button class="li" data-go="'+go+'"><b>'+t+'</b><small>'+q+'</small></button>'}
window.DESIGNS.push({n:7,nom:'Le Cahier',idee:'Chaque leçon laisse une page dans ton cahier.',faiblesse:'Les premiers jours, le cahier est presque vide.',
css:`details.d{width:100%;flex:none}details.d summary{list-style:none;cursor:pointer}details.d summary::-webkit-details-marker{display:none}details.d[open] summary{display:none}details.d p{margin:0;text-align:center}.e{background:#1a110d;color:#e9e2d0;font-family:Georgia,serif}.s{height:738px;position:relative;padding:14px 46px 14px 0}
button{font:inherit;color:inherit;border:0;background:none;padding:0;text-align:left}
.spire{position:absolute;left:6px;top:36px;bottom:36px;width:26px;z-index:2;background:repeating-linear-gradient(#0000 0 22px,#c9b27a 22px 27px,#0000 27px 38px);border-radius:6px}
.feuille{height:710px;margin-left:18px;border-radius:4px 16px 16px 4px;background:#25282c repeating-linear-gradient(#0000 0 31px,#3a4048 31px 32px);padding:18px 14px 16px 34px;display:flex;flex-direction:column;gap:12px;position:relative}
.feuille:before{content:'';position:absolute;left:24px;top:0;bottom:0;width:2px;background:#8b3a3a}
nav{position:absolute;right:0;top:80px;width:46px;display:flex;flex-direction:column;gap:6px}
.o{width:46px;height:112px;writing-mode:vertical-rl;display:flex;align-items:center;justify-content:center;border-radius:0 12px 12px 0;font-size:14px;color:#20140c}
.o:nth-child(1){background:#c9b27a}.o:nth-child(2){background:#8fb59a}.o:nth-child(3){background:#d58f7a}.o:nth-child(4){background:#9aa9d6}.o.on{width:46px;font-weight:700}
h3{margin:0;font-size:24px;line-height:1.3;font-weight:400;font-style:italic}small{color:#aaa595;font-size:13px}
.couv{height:270px;border-radius:6px 18px 18px 6px;background:linear-gradient(120deg,#6e2f24,#46190f);box-shadow:inset 14px 0 0 #0004,0 8px 20px #0007;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:12px;flex:none}
.etq{border:2px solid #c9b27a;padding:14px 26px;color:#f0dfae;font-size:24px;font-style:italic;border-radius:4px}
.apercu{background:#2f3338;border-radius:10px;padding:12px;display:block;box-shadow:4px 4px 0 #0005}.apercu b{display:block;font-weight:400;font-size:17px;margin:4px 0}
.gros{height:60px;border-radius:14px;background:#4f9d69;color:#06200e;display:flex;align-items:center;justify-content:center;gap:10px;font:700 17px system-ui;flex:none}
.sec{height:54px;border-radius:14px;border:1.5px solid #c9b27a;color:#f0dfae;display:flex;align-items:center;justify-content:center;gap:10px;font:600 15px system-ui;flex:none}
.bas{margin-top:auto;display:flex;flex-direction:column;gap:10px}
.vid{height:176px;border-radius:8px;background:#000;position:relative;overflow:hidden;flex:none}.vid svg{display:block}
.phr{display:block;background:#1d2125;border-radius:8px;padding:8px 10px}.tps{font:600 14px system-ui;color:#f0dfae;justify-items:start}
.li{display:block;width:100%;min-height:48px;padding:7px 0}.li b{display:block;font-weight:400;font-size:17px;line-height:1.35}
.src{background:#3b3426;border-left:3px solid #c9b27a;padding:10px;font-size:14px;line-height:1.5}
.et{font:700 12px system-ui;letter-spacing:.1em;color:#c9b27a;text-transform:uppercase}
.fiche{height:300px;background:#efe6cd;color:#2b2015;border-radius:12px;padding:20px;display:flex;flex-direction:column;justify-content:center;text-align:center;font-size:21px;line-height:1.4;transform:rotate(-1.5deg);box-shadow:0 10px 20px #0008}`,
start:'a',ecrans:{
a:ecran('a','<div class="couv">'+I('<path d="M4 19V5a2 2 0 0 1 2-2h13v16H6a2 2 0 0 0-2 2zM19 19v2H6"/>',44)+'<span class="etq">Mon cahier</span></div><span class="et">Dernière page</span><button class="apercu" data-go="p"><b>La vision d’Allah par les croyants</b><small>’Abd al-Mouhsin al-Qâsim ✓</small></button><div class="bas"><button class="gros" data-go="v">'+I(PLUS)+'Nouvelle page</button><button class="sec" data-go="r">'+I(REV)+'Revoir</button></div>'),
v:ecran('','<h3>La vision d’Allah par les croyants</h3><small>’Abd al-Mouhsin al-Qâsim ✓ · 3 min</small><div class="vid"><svg viewBox="0 0 270 176" width="100%" height="176" preserveAspectRatio="xMidYMid slice"><rect width="270" height="176" fill="#0f2430"/><circle cx="200" cy="50" r="22" fill="#f0dfae"/><path d="M0 130L70 70l50 45 45-35 105 70v26H0z" fill="#1e4650"/></svg>'+Maq.lire('lv',30)+'</div><div class="apercu">'+gr()+'</div><div class="bas"><button class="gros" data-go="p">'+I(PLUME)+'Garder cette phrase</button><button class="sec" data-go="p">Fini</button></div>'),
p:ecran('p','<h3>La vision d’Allah par les croyants</h3><small>’Abd al-Mouhsin al-Qâsim ✓</small><span class="et">Phrases gardées</span>'+phrase('Phrase 1')+phrase('Phrase 2')+'<span class="et">Citation exacte</span><div class="src">« Ici, les mots de la vidéo »<br><small>Source : la vidéo, au bon moment</small></div><div class="bas"><details class="d"><summary class="sec">'+I(ENV)+'Partager la page</summary><p class="sec">Image prête ✓</p></details></div>'),
r:ecran('r','<h3>Revoir</h3><div class="fiche">Qui explique « La vision d’Allah par les croyants » ?</div><details class="d"><summary class="gros">Voir la réponse</summary><p class="apercu">’Abd al-Mouhsin al-Qâsim</p></details><div class="bas"><button class="gros" data-go="a">Je sais</button><button class="sec" data-go="p">Revoir la page</button></div>'),
s:ecran('s','<h3>Sommaire</h3><span class="et">Chemin</span>'+ligne('p','La vision d’Allah par les croyants','Croyance')+ligne('p2','La différence entre l’islam et la foi','Croyance')+'<span class="et">Arabe</span>'+ligne('p3','Leçon 3 · al-Yatîma','’Abdallâh al-Fawzân ✓')+'<span class="et">Coran</span>'+ligne('p4','Sourates ad-Douhâ et ach-Charh','’Abd al-Mouhsin al-Qâsim ✓')+'<div class="bas"><button class="gros" data-go="v">'+I(PLUS)+'Nouvelle page</button></div>')
}});
(function(){var d=window.DESIGNS[window.DESIGNS.length-1],E=d.ecrans,M=window.Maq;
[['p2','La différence entre l’islam et la foi','Ibn ’Outheymine'],['p3','Leçon 3 · al-Yatîma','’Abdallâh al-Fawzân'],['p4','Sourates ad-Douhâ et ach-Charh','’Abd al-Mouhsin al-Qâsim']].forEach(function(x){
 E[x[0]]=E.p.replace('<h3>La vision d’Allah par les croyants</h3><small>’Abd al-Mouhsin al-Qâsim ✓</small>','<h3>'+x[1]+'</h3><small>'+x[2]+' ✓</small>')});
d.plus='.tg.lv{position:absolute;left:50%;top:50%;margin:-28px 0 0 -28px;width:56px;height:56px;border-radius:50%;background:#000a;color:#fff}';
})();
})();
