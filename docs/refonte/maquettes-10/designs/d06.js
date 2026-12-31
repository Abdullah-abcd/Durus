(function(){
var I=function(p,s){return '<svg width="'+(s||24)+'" height="'+(s||24)+'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">'+p+'</svg>'};
var LOUPE='<circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/>',MIC='<rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5 11a7 7 0 0 0 14 0M12 18v3"/>',BACK='<path d="M15 5l-7 7 7 7"/>',PLAY='<path d="M8 5l11 7-11 7z" fill="currentColor"/>',CH='<path d="M9 5l7 7-7 7"/>',
TAPIS='<rect x="6" y="3" width="12" height="18" rx="1"/><path d="M9 21v-9a3 3 0 0 1 6 0v9"/>',EAU='<path d="M12 3s6 7 6 11a6 6 0 0 1-12 0c0-4 6-11 6-11z"/>',ONDE='<path d="M4 10v4M8 7v10M12 4v16M16 8v8M20 11v2"/>',LANG='<path d="M4 6h16M4 12h10M4 18h7"/>',ETOILE='<path d="M12 3l2.6 5.6 6 .7-4.5 4.1 1.2 6L12 16.5l-5.3 2.9 1.2-6-4.500-4.100 6-.7z"/>',SOL='<circle cx="12" cy="12" r="4"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M19 5l-2 2M7 17l-2 2"/>',
MARQUE='<path d="M6 3h12v18l-6-4-6 4z"/>',ENV='<path d="M21 3L10 14M21 3l-7 18-4-7-7-4z"/>';
var QI=[];
function tete(go,t){return '<div class="h"><button class="ret" data-go="'+go+'" aria-label="Retour">'+I(BACK)+'</button><h3>'+t+'</h3></div>'}
function tuile(c,ic,n,go){return '<button class="t '+c+'" data-go="'+go+'">'+I(ic,34)+'<b>'+n+'</b></button>'}
var QS=[];function q(t,qui,d){var k=QS.indexOf(t);if(k<0){k=QS.push(t)-1;QI.push([t,qui,d])}return '<button class="q" data-go="r'+k+'"><span><b>'+t+'</b><small>'+qui+' ✓ · '+d+'</small></span>'+I(CH,20)+'</button>'}
function video(){return '<div class="vid"><svg viewBox="0 0 358 210" width="100%" height="210" preserveAspectRatio="xMidYMid slice"><rect width="358" height="210" fill="#232a5c"/><circle cx="270" cy="60" r="30" fill="#ffc857"/><path d="M0 160Q90 100 190 150T358 130V210H0z" fill="#3a3f7d"/><path d="M0 190Q120 140 240 180T358 170V210H0z" fill="#14183a"/></svg>'+Maq.lire('pl',30)+'<div class="bar"><i></i></div></div>'}
window.DESIGNS.push({n:6,nom:'Les Questions',idee:'On entre par une question de la vraie vie et on arrive au passage qui y répond.',faiblesse:'On picore : les bases ne viennent pas toujours dans l’ordre.',
css:`details.d{width:100%;flex:none}details.d summary{list-style:none;cursor:pointer}details.d summary::-webkit-details-marker{display:none}details.d[open] summary{display:none}details.d p{margin:0;text-align:center}.e{background:#12142b;color:#f6f1e7}.s{height:738px;display:flex;flex-direction:column;padding:18px 16px 16px;gap:12px}
button{font:inherit;color:inherit;border:0;background:none;padding:0;text-align:left}
h2{font:700 34px/1.12 Georgia,serif;margin:14px 0 2px}h2 em{color:#ffc857;font-style:normal}
.ch{display:flex;align-items:center;gap:10px;background:#f6f1e7;color:#12142b;border-radius:40px;padding:8px 8px 8px 18px}.ch span{flex:1;color:#5b5d75}
.mic{flex:none;width:48px;height:48px;border-radius:50%;background:#ff6f59;color:#fff;display:flex;align-items:center;justify-content:center}
.g{display:grid;grid-template-columns:1fr 1fr;gap:10px}
.t{height:104px;padding:14px;display:flex;flex-direction:column;justify-content:space-between;border-radius:34px 10px 34px 10px;color:#12142b}
.t b{font-size:16px}.c1{background:#ffc857}.c2{background:#7fd8e8}.c3{background:#ff8f7a}.c4{background:#c3b1ff}.c5{background:#f6f1e7}.c6{background:#f4a9d0}
.vert{margin-top:auto;background:#2fbf71;color:#07240f;border-radius:22px;padding:14px 16px;display:flex;align-items:center;gap:12px}.vert span{flex:1}.vert b,.vert small{display:block}
.h{display:flex;align-items:center;gap:12px}.h h3{margin:0;font:700 24px Georgia,serif;flex:1}
.ret{width:48px;height:48px;border-radius:50%;background:#23264a;display:flex;align-items:center;justify-content:center;flex:none}
.q{width:100%;display:flex;align-items:center;gap:10px;padding:16px 4px;border-bottom:1px solid #2e3160}.q span{flex:1}.q b{display:block;font:600 17px/1.35 Georgia,serif}.q small,.src{color:#a9abcf;font-size:13px;display:block;margin-top:5px}
.vid{position:relative;border-radius:22px;overflow:hidden;height:210px;flex:none}.vid svg{display:block}.pl{position:absolute;left:147px;top:73px;width:64px;height:64px;border-radius:50%;background:#f6f1e7;color:#12142b;display:flex;align-items:center;justify-content:center}
.bar{position:absolute;left:14px;right:14px;bottom:12px;height:6px;background:#fff4;border-radius:3px}.bar i{display:block;margin-left:42%;width:22%;height:6px;background:#ffc857;border-radius:3px}
.titre{font:700 22px/1.3 Georgia,serif;margin:6px 0 0}
.gros{background:#ff6f59;color:#1d0703;border-radius:40px;height:58px;display:flex;align-items:center;justify-content:center;gap:10px;font-weight:700;flex:none}
.deux{display:grid;grid-template-columns:1fr 1fr;gap:10px}.b2{background:#23264a;border-radius:18px;height:64px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px;font-size:13px;text-align:center}
.bas{margin-top:auto;display:flex;flex-direction:column;gap:10px}`,
start:'a',k:{tete:tete,q:q,video:video,QI:QI,I:I,MIC:MIC,MARQUE:MARQUE,ENV:ENV,CH:CH},ecrans:{
a:'<div class="s"><h2>Que veux-tu<br><em>savoir ?</em></h2><div class="ch">'+I(LOUPE)+'<span>Écris ou parle</span><button class="mic" data-go="mic" aria-label="Parler">'+I(MIC)+'</button></div><div class="g">'+tuile('c1',TAPIS,'Prière','s')+tuile('c2',EAU,'Ablutions','t1')+tuile('c3',ONDE,'Coran','t2')+tuile('c4',LANG,'Arabe','t3')+tuile('c5',ETOILE,'Croyance','t4')+tuile('c6',SOL,'Vie de tous les jours','t5')+'</div><button class="t c5" data-go="m" style="height:52px;flex-direction:row;align-items:center;justify-content:center;gap:10px;border-radius:18px;background:#23264a;color:#f6f1e7">'+I(MARQUE)+'<b>Mes questions</b></button><button class="vert" data-go="l">'+I(PLAY,26)+'<span><b>Suite de ton chemin</b><small>Kitâb at-Tawhîd · Leçon 2</small></span>'+I(CH)+'</button></div>',
s:'<div class="s">'+tete('a','Prière')+'<div>'+q('Faire 70 km par jour : raccourcit-on la prière ?','Ibn ’Outheymine','1 min')+q('Malade : quand peut-on laisser la prosternation dans la prière ?','’Abd al-Karîm al-Khoudayr','3 min')+q('Prier le ’Ichâ derrière un imam qui prie le Tarâwîh ?','’Abd al-’Azîz al-Fawzân','2 min')+q('L’istikhâra : comment la faire, et où placer l’invocation','’Abd al-Karîm al-Khoudayr','2 min')+q('La prière pour demander la pluie : définition, statut et lieu','’Abdallâh al-Moutlaq','9 min')+'</div></div>',
r:'<div class="s">'+tete('s','Réponse')+video()+'<p class="titre">Faire 70 km par jour : raccourcit-on la prière ?</p><span class="src">Ibn ’Outheymine ✓ · source : la vidéo</span><div class="bas"><button class="gros" data-go="s">Question suivante '+I(CH)+'</button><div class="deux"><button class="b2" data-go="m">'+I(MARQUE)+'Garder en carte</button><details class="d"><summary class="b2">'+I(ENV)+'Envoyer à quelqu’un</summary><p class="b2">Lien prêt ✓</p></details></div><button class="b2" data-go="l" style="height:50px">Voir toute la leçon</button></div></div>',
l:'<div class="s">'+tete('a','Leçon entière')+video()+'<p class="titre">Leçon 2 · Explication de « Kitâb at-Tawhîd »</p><span class="src">Ibn ’Outheymine ✓</span><div class="bas"><button class="gros" data-go="a">Fini</button></div></div>',
m:'<div class="s">'+tete('a','Mes questions')+'<span class="src">Gardées</span><div>'+q('Faire 70 km par jour : raccourcit-on la prière ?','Ibn ’Outheymine','1 min')+'</div><span class="src">Pour plus tard</span><div>'+q('La foi est-elle le tawhîd (l’unicité d’Allah) ?','Ibn ’Outheymine','3 min')+'</div><div class="bas"><button class="gros" data-go="a">Nouvelle question</button></div></div>'
}});
(function(){var d=window.DESIGNS[window.DESIGNS.length-1],E=d.ecrans,M=window.Maq;
var k=d.k,I=k.I,q=k.q;
var C=[['s','Prière',null],
['t1','Ablutions',[['Les ablutions : comment les faire ?','Ibn Bâz','leçons 12 à 14']]],
['t2','Coran',[['Sourates ad-Douhâ et ach-Charh','’Abd al-Mouhsin al-Qâsim','3 min']]],
['t3','Arabe',[['Poème al-Yatîma, leçon 3','’Abdallâh al-Fawzân','8 min']]],
['t4','Croyance',[['La foi est-elle le tawhîd (l’unicité d’Allah) ?','Ibn ’Outheymine','3 min'],['La différence entre l’islam et la foi','Ibn ’Outheymine','3 min']]],
['t5','Vie de tous les jours',[['Le mérite de l’aumône','’Abdallâh al-Moutlaq','4 min'],['Des méfaits du divorce','Ibn ’Outheymine','5 min'],['Le mauvais œil est une réalité','Sâlih Âl ach-Chaykh','4 min']]]];
var de={};
C.forEach(function(c){if(c[2]){E[c[0]]='<div class="s">'+k.tete('a',c[1])+'<div>'+c[2].map(function(x){return q(x[0],x[1],x[2])}).join('')+'</div></div>'}
 (E[c[0]].match(/data-go="r\d+"/g)||[]).forEach(function(m){de[m.slice(9,-1)]=c[0]})});
var r=E.r;delete E.r;
k.QI.forEach(function(x,i){var cat=de['r'+i]||'s',freres=k.QI.map(function(_,j){return j}).filter(function(j){return (de['r'+j]||'s')===cat}),n=freres[(freres.indexOf(i)+1)%freres.length];
 E['r'+i]='<div class="s">'+k.tete(cat,'Réponse')+k.video()+'<p class="titre">'+x[0]+'</p><span class="src">'+x[1]+' ✓ · source : la vidéo</span><div class="bas">'+(n!==i?'<button class="gros" data-go="r'+n+'">Question suivante '+I(k.CH)+'</button>':'')+'<div class="deux">'+M.tg('b2',I(k.MARQUE)+'Garder en carte',I(k.MARQUE)+'Gardée ✓','Garder en carte')+M.tg('b2',I(k.ENV)+'Envoyer à quelqu’un','Lien prêt ✓','Envoyer')+'</div><button class="b2" data-go="l'+i+'" style="height:50px">Voir toute la leçon</button></div></div>';
 E['l'+i]='<div class="s">'+k.tete('r'+i,'Leçon entière')+k.video()+'<p class="titre">'+x[0]+'</p><span class="src">'+x[1]+' ✓</span><div class="bas"><button class="gros" data-go="a">Fini</button></div></div>'});
E.mic='<div class="s">'+k.tete('a','Parler')+'<div class="ecoute">'+I(k.MIC,70)+'</div><p class="titre" style="text-align:center">J’écoute…</p><div class="bas"><button class="gros" data-go="s">La prière '+I(k.CH)+'</button></div></div>';
d.plus='.tg.b2{font-size:13px;height:64px}.tg.b2>span{gap:4px}.tg.b2 input:checked~.b{color:#6ee7a8}.ecoute{width:160px;height:160px;border-radius:50%;background:#ff6f59;display:grid;place-items:center;margin:90px auto 20px;box-shadow:0 0 0 20px #ff6f5933}';
})();
})();
