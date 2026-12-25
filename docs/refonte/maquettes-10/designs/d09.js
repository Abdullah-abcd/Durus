(function(){
var I=function(p,s){return '<svg width="'+(s||24)+'" height="'+(s||24)+'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">'+p+'</svg>'};
var LOUPE='<circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/>',G='<path d="M15 5l-7 7 7 7"/>',D='<path d="M9 5l7 7-7 7"/>',HAUT='<path d="M6 15l6-6 6 6"/>',BAS='<path d="M6 9l6 6 6-6"/>',TARD='<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',ENV='<path d="M21 3L10 14M21 3l-7 18-4-7-7-4z"/>',SON='<path d="M5 9v6h4l5 4V5L9 9zM18 9l4 6M22 9l-4 6"/>',MIC='<rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5 11a7 7 0 0 0 14 0M12 18v3"/>',REV='<path d="M4 12a8 8 0 1 0 3-6M4 3v4h4"/>';
function fond(t){var s='<svg class="fond" viewBox="0 0 358 738" width="358" height="738" preserveAspectRatio="xMidYMid slice">';
 if(t===1){s+='<rect width="358" height="738" fill="#160b33"/><circle cx="250" cy="220" r="70" fill="#ff9d5c"/><path d="M0 420Q100 300 220 400T358 360V738H0z" fill="#7b2d6b"/><path d="M0 500Q140 390 260 480T358 460V738H0z" fill="#45185a"/><path d="M0 600Q120 520 358 590V738H0z" fill="#0d0620"/>'}
 else{s+='<rect width="358" height="738" fill="#021c24"/><circle cx="90" cy="180" r="44" fill="#d9fbf2"/><circle cx="108" cy="168" r="40" fill="#021c24"/>';for(var i=0;i<34;i++)s+='<circle cx="'+(i*97%350+4)+'" cy="'+(i*53%300+20)+'" r="'+(i%3?1:2)+'" fill="#bff5e6"/>';s+='<path d="M0 440h358v298H0z" fill="#063642"/>';for(var j=0;j<9;j++)s+='<path d="M'+(20+j*9)+' '+(470+j*26)+'h'+(318-j*18)+'" stroke="#2fd3b5" stroke-width="3" opacity="'+(.6-j*.06)+'"/>'}
 return s+'</svg>'}
function onde(){var s='<div class="onde">';[18,34,60,44,80,52,96,64,40,72,30,50,22].forEach(function(h){s+='<i style="height:'+h+'px"></i>'});return s+'</div>'}
function lecture(o){return '<div class="s">'+fond(o.f)+'<div class="voile"></div><header><button data-go="'+o.g+'" aria-label="Chaîne précédente">'+I(G)+'</button><div><b>'+o.ch+'</b><p>'+[0,1,2,3,4].map(function(i){return '<i class="'+(i===o.i?'on':'')+'"></i>'}).join('')+'</p></div><button data-go="'+o.d+'" aria-label="Chaîne suivante">'+I(D)+'</button><button data-go="s" aria-label="Chercher">'+I(LOUPE)+'</button></header>'+Maq.tg('muet',I(SON,18)+'Touche pour le son','Son activé ✓','Son')+'<label class="centre"><input type="checkbox" aria-label="Pause">'+onde()+'<span class="pz">'+I('<path d="M8 5l11 7-11 7z" fill="currentColor"/>',80)+'</span></label><footer><h2>'+o.t+'</h2>'+(o.q?'<span>'+o.q+' ✓</span>':'')+'<div class="bar"><i></i></div><div class="act">'+Maq.tg('tard',I(TARD)+'Plus tard',I(TARD)+'Ajouté ✓','Plus tard')+'<button data-go="p">'+I(HAUT)+'Programme</button><details><summary>'+I(ENV)+'Partager</summary><span>Lien prêt ✓</span></details></div></footer></div>'}
var LP=[];function prog(t,q,on){var k=LP.length;LP.push([t,q]);return '<button class="pr'+(on?' on':'')+'" data-go="'+(on?'a':'n'+k)+'"><span></span><div><b>'+t+'</b><small>'+q+'</small></div></button>'}
var A={f:1,ch:'Mon chemin',i:0,g:'b4',d:'b1',t:'La différence entre l’islam et la foi',q:'Ibn ’Outheymine'};
var C={f:2,ch:'Coran',i:2,g:'b1',d:'b3',t:'Sourates ad-Douhâ et ach-Charh',q:'’Abd al-Mouhsin al-Qâsim'};
window.DESIGNS.push({n:9,nom:'Les Chaînes',idee:'On ouvre et ça joue déjà ; on change de chaîne comme à la télé.',faiblesse:'On peut regarder sans retenir, et cela use les données du téléphone.',
css:`details{min-width:80px;min-height:48px;text-align:center;font-size:13px}summary{list-style:none;cursor:pointer;display:flex;flex-direction:column;align-items:center;gap:4px}summary::-webkit-details-marker{display:none}details[open] summary{display:none}details span{display:block;line-height:44px;color:#e8ff52}.centre{cursor:pointer}.centre input{position:absolute;opacity:0;width:1px;height:1px}.pz{display:none}.centre input:checked~.onde{display:none}.centre input:checked~.pz{display:block}.e{background:#000;color:#fff}.s{height:738px;position:relative;display:flex;flex-direction:column}
button{font:inherit;color:inherit;border:0;background:none;padding:0}
.fond{position:absolute;inset:0;display:block}.voile{position:absolute;inset:0;background:linear-gradient(#000a 0,#0000 25%,#0000 55%,#000e 90%)}
header,footer,.muet,.centre{position:relative}
header{display:flex;align-items:center;gap:4px;padding:14px 8px}header button{width:48px;height:48px;display:flex;align-items:center;justify-content:center;flex:none}header div{flex:1;text-align:center}header b{font-size:19px;letter-spacing:.06em;text-transform:uppercase}header p{display:flex;justify-content:center;gap:5px;margin:8px 0 0}header p i{width:16px;height:4px;background:#fff5;border-radius:2px}header p i.on{width:30px;background:#e8ff52}
.muet{align-self:center;display:flex;gap:8px;align-items:center;background:#0008;border-radius:30px;padding:8px 14px;font-size:13px}
.centre{flex:1;display:flex;align-items:center;justify-content:center}.onde{display:flex;align-items:center;gap:6px}.onde i{width:8px;border-radius:4px;background:#e8ff52}
footer{padding:0 16px 16px}footer h2{margin:0 0 6px;font-size:25px;line-height:1.2}footer>span{color:#ddd;font-size:14px}
.bar{height:3px;background:#fff4;margin:14px 0 10px}.bar i{display:block;width:35%;height:3px;background:#e8ff52}
.act{display:flex;justify-content:space-between}.act button{display:flex;flex-direction:column;align-items:center;gap:4px;font-size:13px;min-width:80px;min-height:48px}
.page{padding:14px 16px 16px;gap:12px;background:#000}
.haut{display:flex;align-items:center;gap:12px}.haut h3{margin:0;flex:1;font-size:20px;text-transform:uppercase;letter-spacing:.06em}.haut button{width:48px;height:48px;border:2px solid #333;border-radius:4px;display:flex;align-items:center;justify-content:center}
.pr{display:flex;gap:12px;align-items:center;text-align:left;border-bottom:1px solid #222;padding:8px 0}.pr span{width:96px;height:62px;flex:none;background:linear-gradient(160deg,#45185a,#ff9d5c);border-radius:4px}.pr.on span{outline:3px solid #e8ff52}.pr div{flex:1}.pr b{display:block;font-size:15px;line-height:1.3}.pr small{color:#999;font-size:13px}
.gros{height:58px;border-radius:4px;background:#e8ff52;color:#000;font-weight:800;display:flex;align-items:center;justify-content:center;gap:10px;flex:none;text-transform:uppercase}
.bas{margin-top:auto;display:flex;flex-direction:column;gap:10px}
.champ{display:flex;align-items:center;gap:10px;border-bottom:3px solid #e8ff52;padding:6px 0;color:#999}.champ span{flex:1}.champ .mi{min-width:48px;height:48px;color:#e8ff52}`,
start:'a',k:{lecture:lecture,LP:LP},ecrans:{
a:lecture(A),
c:lecture(C),
p:'<div class="s page"><div class="haut"><h3>Programme</h3><button data-go="a" aria-label="Fermer">'+I(BAS)+'</button></div>'+prog('La différence entre l’islam et la foi','Ibn ’Outheymine ✓',1)+prog('La foi est-elle le tawhîd (l’unicité d’Allah) ?','Ibn ’Outheymine ✓')+prog('La vision d’Allah par les croyants','’Abd al-Mouhsin al-Qâsim ✓')+prog('La sécurité et la foi','’Abd ar-Razzâq al-Badr ✓')+'<div class="bas"><button class="gros" data-go="p2">'+I(REV)+'Rafraîchir</button><button class="gros" data-go="h" style="background:#222;color:#fff">Finir la chaîne</button></div></div>',
h:'<div class="s">'+fond(2)+'<div class="voile"></div><div style="position:relative;margin-top:auto;padding:0 16px 16px;display:flex;flex-direction:column;gap:12px"><h2 style="margin:0;font-size:38px;line-height:1.1">Fini pour aujourd’hui</h2><p style="margin:0 0 30px;color:#cdd">Demain : La foi est-elle le tawhîd (l’unicité d’Allah) ?</p><button class="gros" data-go="s">Explorer</button><button class="gros" data-go="a" style="background:#fff2;color:#fff">Revoir</button></div></div>',
s:'<div class="s page"><div class="haut"><h3>Chercher</h3><button data-go="a" aria-label="Retour">'+I(G)+'</button></div><div class="champ">'+I(LOUPE)+'<span>Un sujet</span>'+Maq.tg('mi',I(MIC),'J’écoute…','Parler')+'</div>'+prog('Le mérite de l’aumône','’Abdallâh al-Moutlaq ✓')+prog('Des méfaits du divorce','Ibn ’Outheymine ✓')+prog('Le mauvais œil est une réalité','Sâlih Âl ach-Chaykh ✓')+'</div>'
}});
(function(){var d=window.DESIGNS[window.DESIGNS.length-1],E=d.ecrans,M=window.Maq;
var LP=d.k.LP;
E.b1=d.k.lecture({f:2,ch:'Savants',i:1,g:'a',d:'c',t:'Le mérite de l’aumône',q:'’Abdallâh al-Moutlaq'});
E.b3=d.k.lecture({f:1,ch:'Livres',i:3,g:'c',d:'b4',t:'Les Quarante Hadiths d’an-Nawawî',q:'Sâlih ibn Houmayd'});
E.b4=d.k.lecture({f:2,ch:'Arabe',i:4,g:'b3',d:'a',t:'Qawâ’id al-I’râb',q:''});
LP.forEach(function(x,i){E['n'+i]=d.k.lecture({f:1+i%2,ch:i<4?'Programme':'Chercher',i:i<4?0:-1,g:'b4',d:'b1',t:x[0],q:x[1].replace(' ✓','')})});
var items=E.p.match(/<button class="pr.*?<\/button>/g);
E.p2=E.p.replace(items.join(''),items.slice().reverse().join('')).replace('>Programme</h3>','>Programme <em>à jour ✓</em></h3>').replace('data-go="p2"','data-go="p"');
d.plus='.tg.tard{min-width:80px;min-height:48px;font-size:13px}.tg.tard>span{gap:4px}.tg.tard input:checked~.b{color:#e8ff52}.tg.muet{display:flex;cursor:pointer}.tg.muet>span{display:flex;gap:8px;align-items:center}.tg.muet>span.b{display:none}.tg.muet input:checked~.b{display:flex}.haut h3 em{display:block;font:600 13px system-ui;color:#e8ff52;text-transform:none;letter-spacing:0}';
})();
})();
