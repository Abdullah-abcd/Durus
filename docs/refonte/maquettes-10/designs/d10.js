(function(){
var I=function(p,s){return '<svg width="'+(s||24)+'" height="'+(s||24)+'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">'+p+'</svg>'};
var X='<path d="M6 6l12 12M18 6L6 18"/>',OK='<path d="M4 12l6 6L20 7"/>',PLAY='<path d="M8 5l11 7-11 7z" fill="currentColor"/>',BACK='<path d="M15 5l-7 7 7 7"/>',ENV='<path d="M12 15V3M8 7l4-4 4 4M5 12v8h14v-8"/>',PILE='<rect x="4" y="9" width="16" height="11" rx="2"/><path d="M6 6h12M8 3h8"/>';
function tete(go,t){return '<div class="h"><button data-go="'+go+'" aria-label="Retour">'+I(BACK)+'</button><b>'+t+'</b></div>'}
function anneau(c,p,t){return '<svg width="84" height="84" viewBox="0 0 84 84"><circle cx="42" cy="42" r="34" fill="none" stroke="#0003" stroke-width="10"/><circle cx="42" cy="42" r="34" fill="none" stroke="'+c+'" stroke-width="10" stroke-dasharray="'+p+' 214" transform="rotate(-90 42 42)" stroke-linecap="round"/></svg>'}
function paquet(c,n,p,go){return '<button class="pq" style="background:'+c+'" data-go="'+go+'">'+anneau('#111',p)+'<b>'+n+'</b></button>'}
var Q='Faire 70 km par jour : raccourcit-on la prière ?';
window.DESIGNS.push({n:10,nom:'Le Paquet',idee:'Une question d’abord : on cherche, puis le savant répond.',faiblesse:'Chaque carte doit être écrite et vérifiée à partir d’une vidéo.',
css:`details.d{width:100%;flex:none}details.d summary{list-style:none;cursor:pointer}details.d summary::-webkit-details-marker{display:none}details.d[open] summary{display:none}details.d p{margin:0;text-align:center}.e{background:#0d0d0f;color:#f4f4f0}.s{height:738px;display:flex;flex-direction:column;padding:18px 20px 18px;gap:14px}
button{font:inherit;color:inherit;border:0;background:none;padding:0}
h2{margin:0;font-size:40px;line-height:1.05;font-weight:900;letter-spacing:-.02em}
.h{display:flex;align-items:center;gap:12px}.h button{width:48px;height:48px;border:3px solid #f4f4f0;border-radius:12px;display:flex;align-items:center;justify-content:center}.h b{font-size:20px;font-weight:900}
.pile{position:relative;height:370px;flex:none;margin:14px 8px 0}.pile i{position:absolute;inset:0;border-radius:18px;border:3px solid #0d0d0f}
.carte{position:absolute;inset:0;border-radius:18px;background:#ffe14d;color:#111;border:3px solid #0d0d0f;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:16px;padding:22px;text-align:center}
.carte p{margin:0;font-size:29px;line-height:1.22;font-weight:900}.carte small{font-size:14px;font-weight:700}
.tags{display:flex;justify-content:center;gap:10px}.tags span{border:3px solid;border-radius:30px;padding:6px 14px;font-weight:800;display:flex;gap:8px;align-items:center;font-size:14px}
.gros{height:68px;border-radius:16px;font-weight:900;font-size:19px;display:flex;align-items:center;justify-content:center;gap:10px;flex:none;box-shadow:0 6px 0 #fff3}
.j{background:#ffe14d;color:#111}.v{background:#3ee089;color:#062b16}.r{background:#ff5d5d;color:#2b0505}.b{background:#f4f4f0;color:#111}
.duo{display:grid;grid-template-columns:1fr 1fr;gap:12px}.duo .gros{flex-direction:column;gap:2px;height:84px;font-size:16px}
.bas{margin-top:auto;display:flex;flex-direction:column;gap:14px;padding-bottom:6px}
.vid{height:220px;border-radius:18px;border:3px solid #f4f4f0;overflow:hidden;position:relative;flex:none}.vid svg{display:block}
.tas{height:250px;display:flex;flex-direction:column;justify-content:flex-end;align-items:center;gap:5px;flex:none}.tas i{width:220px;height:24px;border-radius:6px;background:#3ee089}
.pq{display:flex;align-items:center;gap:18px;border-radius:18px;color:#111;padding:20px;font-size:22px;text-align:left;flex:none}`,
start:'a',ecrans:{
a:'<div class="s"><h2>Paquet<br>du jour</h2><div class="pile"><i style="background:#ff8ac4;transform:rotate(7deg)"></i><i style="background:#62b6ff;transform:rotate(-6deg)"></i><i style="background:#3ee089;transform:rotate(2.5deg)"></i><div class="carte">'+I(PILE,76)+'<p>Prêt ?</p></div></div><div class="tags"><span style="color:#ffe14d">À revoir</span><span style="color:#62b6ff">Nouvelles</span></div><div class="bas"><button class="gros j" data-go="c">Commencer</button><button class="gros b" data-go="p" style="height:56px">'+I(PILE)+'Paquets</button></div></div>',
c:'<div class="s">'+tete('a','Carte')+'<div class="pile"><i style="background:#62b6ff;transform:rotate(4deg)"></i><div class="carte"><p>'+Q+'</p><small>Cherche dans ta tête</small></div></div><div class="bas"><div class="duo"><button class="gros r" data-go="r">'+I(X)+'Je ne sais pas</button><button class="gros v" data-go="f">'+I(OK)+'Je sais</button></div></div></div>',
r:'<div class="s">'+tete('c','Réponse')+'<div class="vid"><svg viewBox="0 0 312 214" width="100%" height="214" preserveAspectRatio="xMidYMid slice"><rect width="312" height="214" fill="#62b6ff"/><path d="M0 150Q80 90 170 130T312 110V214H0z" fill="#2c6fb0"/><path d="M130 214l22-90h12l30 90z" fill="#111"/><path d="M158 134v10M158 156v16M159 186v18" stroke="#ffe14d" stroke-width="3"/></svg>'+Maq.lire('lv',30)+'</div><p style="margin:0;font-size:20px;font-weight:800;line-height:1.3">'+Q+'</p><span style="color:#aaa">Ibn ’Outheymine ✓ · 1 min</span><div class="bas"><button class="gros j" data-go="c">Revoir la carte</button><button class="gros b" data-go="tl" style="height:56px">Voir toute la leçon</button></div></div>',
f:'<div class="s">'+tete('a','Bravo')+'<h2>Paquet<br>terminé</h2><div class="tas"><i></i><i></i><i></i><i style="background:#ffe14d"></i><i></i><i></i><i></i><i></i></div><p style="margin:0;text-align:center;color:#aaa">Acquis. Cette carte reviendra demain.</p><div class="bas"><details class="d"><summary class="gros j">'+I(ENV)+'Partager une carte</summary><p class="gros b">Carte prête à envoyer ✓</p></details><button class="gros b" data-go="a">Fini</button></div></div>',
p:'<div class="s">'+tete('a','Paquets')+paquet('#ffe14d','Bases · 12 étapes',60,'k0')+paquet('#62b6ff','Arabe',110,'k1')+paquet('#ff8ac4','Coran',35,'k2')+'</div>'
}});
(function(){var d=window.DESIGNS[window.DESIGNS.length-1],E=d.ecrans,M=window.Maq;
var t=E.p.match(/<div class="h">.*?<\/div>/)[0];
[['Bases · 12 étapes','#ffe14d','La foi est-elle le tawhîd (l’unicité d’Allah) ?','Ibn ’Outheymine répond'],['Arabe','#62b6ff','الإيمان','la foi'],['Coran','#ff8ac4','Quelle sourate vient après Al-Ikhlaas ?','Al-Falaq']].forEach(function(x,i){
 var ic=function(p){return '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="'+p+'"/></svg>'},X=ic('M6 6l12 12M18 6L6 18'),OK=ic('M4 12l6 6L20 7');
 var tete='<div class="s">'+t.replace('data-go="a"','data-go="p"').replace('>Paquets<','>'+x[0]+'<'),mot=i===1?'<p class="ar" lang="ar" dir="rtl">'+x[2]+'</p>':'<p>'+x[2]+'</p>';
 E['k'+i]=tete+'<div class="pile"><div class="carte" style="background:'+x[1]+'">'+mot+'<small>Cherche dans ta tête</small></div></div><div class="bas"><button class="gros b" data-go="q'+i+'">Voir la réponse</button><button class="gros j" data-go="p">Paquets</button></div></div>';
 E['q'+i]=tete.replace('data-go="p"','data-go="k'+i+'"')+'<div class="pile"><div class="carte" style="background:'+x[1]+'">'+mot+'<p class="rp">'+x[3]+'</p></div></div><div class="bas"><div class="duo"><button class="gros r" data-go="p">'+X+'Pas encore</button><button class="gros v" data-go="f">'+OK+'Je sais</button></div></div></div>'});
E.tl=E.r.replace('data-go="c" aria-label="Retour"','data-go="r" aria-label="Retour"').replace('>Réponse<','>Toute la leçon<').replace(/<div class="bas">.*<\/div><\/div>$/,'<div class="bas"><button class="gros j" data-go="a">Fini</button></div></div>');
d.plus='.tg.lv{position:absolute;left:50%;top:50%;margin:-70px 0 0 -32px;width:64px;height:64px;border-radius:50%;background:#f4f4f0;color:#111}.pq{min-height:48px}.carte p.ar{font-size:92px;line-height:1.3}.carte p.rp{font-size:34px;border-top:3px solid #111;padding-top:14px;align-self:stretch}';
})();
})();
