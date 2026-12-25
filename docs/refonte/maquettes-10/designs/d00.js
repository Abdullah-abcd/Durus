/* aides communes : bascules (lecture, son, fait) et feuilles */
(function(){
var S=function(p,s){return '<svg viewBox="0 0 24 24" width="'+(s||24)+'" height="'+(s||24)+'" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">'+p+'</svg>'};
var PLAY='<path d="M8 5l11 7-11 7z" fill="currentColor"/>',PAUSE='<path d="M8 5v14M16 5v14" stroke-width="3.500"/>',SON='<path d="M4 9h4l5-4v14l-5-4H4zM17 8.500a5 5 0 010 7"/>',MUET='<path d="M4 9h4l5-4v14l-5-4H4zM17 9.500l5 5M22 9.500l-5 5"/>';
function tg(cls,a,b,nom){return '<label class="tg '+(cls||'')+'" aria-label="'+(nom||'Lecture')+'"><input type="checkbox"><span class="a">'+a+'</span><span class="b">'+b+'</span></label>'}
window.Maq={tg:tg,
 lire:function(cls,s){return tg(cls,S(PLAY,s),S(PAUSE,s),'Lecture ou pause')},
 son:function(cls,s){return tg(cls,S(SON,s),S(MUET,s),'Son')},
 feuille:function(fond,retour,titre,ops){return fond+'<div class="fx"><div><h3>'+titre+'</h3>'+ops.map(function(o){return tg('op',o[0],o[1]+' ✓',o[0])}).join('')+'<button class="fermer" data-go="'+retour+'">Fermer</button></div></div>'},
 css:'.e .tg{cursor:pointer;min-width:44px;min-height:44px;-webkit-tap-highlight-color:transparent}.tg{display:grid;place-items:center}.tg input{display:none}.tg>span{display:grid;place-items:center}.tg>span.b{display:none}.tg input:checked~.a{display:none}.tg input:checked~.b{display:grid}'+
 '.e .fx{position:absolute;inset:0;z-index:5;background:#000b;display:flex;flex-direction:column;justify-content:flex-end;text-align:center;font-family:system-ui,sans-serif}.e .fx>div{background:#22262d;color:#fff;border-radius:28px 28px 0 0;padding:6px 18px 18px;display:flex;flex-direction:column;gap:10px}.e .fx h3{margin:14px 0 6px;font:700 21px system-ui,sans-serif;color:#fff}.e .fx .op{min-height:56px;border-radius:16px;background:#343a44;font:600 17px system-ui}.e .fx .op input:checked~.b{color:#6ee7a8}.e .fx .fermer{min-height:52px;text-align:center;font:600 16px system-ui;color:#aeb6c4}'};
})();
