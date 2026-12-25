import glob
micro=open('/mnt/project-files/qg/retour-micro/retour-micro.js').read()
commun=open('commun.js').read()
import json,os
photos=json.load(open('photos.json')) if os.path.exists('photos.json') else {}
mods=''.join('<script>\n'+open(f).read()+'\n</script>\n' for f in sorted(glob.glob('designs/d*.js')))
page='''<!DOCTYPE html><html lang="fr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Durus, 10 designs</title><style>
*{box-sizing:border-box}body{margin:0;background:#0b0d10;color:#eef;font:15px system-ui,sans-serif;padding:12px 8px 220px}
h1{font-size:19px;margin:4px 4px 2px}p.s{margin:0 4px 16px;color:#9aa}
section{margin:0 auto 130px;width:360px;max-width:100%}
.tete{display:flex;align-items:center;gap:8px}.tete h2{font-size:17px;margin:0;flex:1}
.coeur{font-size:26px;line-height:1;width:48px;height:48px;border:1px solid #333a44;border-radius:50%;background:#151a21;color:#ff6b81;cursor:pointer}
.idee{color:#9aa;margin:4px 0 10px;font-size:14px}
.tel{width:360px;height:740px;border:1px solid #333a44;border-radius:28px;overflow:hidden;background:#101418}
.ligne{display:flex;justify-content:flex-end;align-items:center;gap:8px;margin-top:6px;color:#9aa;font-size:13px}.ligne .coeur{width:40px;height:40px;font-size:22px}
.bas{display:flex;justify-content:space-between;margin-top:8px}.bas button{background:none;border:0;color:#8ab4ff;font:13px system-ui;padding:8px;cursor:pointer}
details{color:#9aa;font-size:13px}
</style></head><body><h1>10 designs de Durus</h1><p class="s">Touche les boutons dans le téléphone. ♡ sur ceux que tu aimes. Pour le reste, parle dans le micro.</p><main id="m"></main>
<script>window.DESIGNS=[];window.PHOTOS='''+json.dumps(photos)+''';</script>
'''+'<script>\n'+commun+'\n</script>\n'+mods+'''<script>
(function(){
var m=document.getElementById('m');
DESIGNS.sort(function(a,b){return a.n-b.n}).forEach(function(d){
  var s=document.createElement('section');s.id='d'+d.n;
  var t=document.createElement('div');t.className='tete';var h=document.createElement('h2');h.textContent=d.n+'. '+d.nom;t.appendChild(h);t.appendChild(Coeur.bouton('v2-design-'+d.n,d.nom));s.appendChild(t);
  var p=document.createElement('p');p.className='idee';p.textContent=d.idee;s.appendChild(p);
  var tel=document.createElement('div');tel.className='tel';s.appendChild(tel);
  var racine=tel.attachShadow({mode:'open'});
  var ligne=document.createElement('div');ligne.className='ligne';s.appendChild(ligne);var ecran=document.createElement('div');var st=document.createElement('style');
  st.textContent=':host{display:block}.e{width:100%;height:738px;overflow:hidden;position:relative;font:15px system-ui,sans-serif;color:#eef;background:#101418}.e *{box-sizing:border-box}[data-go]{cursor:pointer}'+(d.css||'');
  ecran.className='e';racine.appendChild(st);racine.appendChild(ecran);
  function aller(id){if(!d.ecrans[id])return;ecran.innerHTML=d.ecrans[id].replace(/\\{\\{(photo\\d+)\\}\\}/g,function(_,k){return PHOTOS[k]?PHOTOS[k].data:''});ecran.dataset.ecran=id;if(ligne){ligne.textContent='';var t2=document.createElement('span');t2.textContent='J’aime cet écran';ligne.appendChild(t2);ligne.appendChild(Coeur.bouton('v2-design-'+d.n+'-'+id,d.nom+' / '+id))}ecran.scrollTop=0}
  var origine=null; // designs 1 à 5 : le ✕ d'une vidéo revient à l'écran d'où on vient (chemin, sujet…)
  ecran.addEventListener('click',function(e){var b=e.target.closest('[data-go]');if(!b)return;var vers=b.getAttribute('data-go'),ici=ecran.dataset.ecran;
    if(d.n<=5){if(/^lecteur-/.test(vers)&&!/^(lecteur-|fin|bravo|acquis|envoi|envoye)/.test(ici))origine=ici;
      else if(/^lecteur-/.test(ici)&&b.classList.contains('lx')&&origine&&!/^accueil~/.test(origine))vers=origine}
    aller(vers)});
  aller(d.start);
  var bas=document.createElement('div');bas.className='bas';var r=document.createElement('button');r.textContent='↺ Recommencer';r.onclick=function(){aller(d.start)};bas.appendChild(r);
  var dt=document.createElement('details');var su=document.createElement('summary');su.textContent='Son point faible';dt.appendChild(su);dt.appendChild(document.createTextNode(d.faiblesse||''));bas.appendChild(dt);s.appendChild(bas);
  m.appendChild(s);
  if(tel.parentNode.clientWidth<360){var k=s.clientWidth/360;tel.style.transform='scale('+k+')';tel.style.transformOrigin='top left';tel.style.marginBottom=(740*k-740)+'px'}
});
var c=Object.keys(PHOTOS).map(function(k){return (PHOTOS[k].nom||'')+' : '+PHOTOS[k].credit});if(c.length){var x=document.createElement('details');var y=document.createElement('summary');y.textContent='D’où viennent les photos';x.appendChild(y);x.appendChild(document.createTextNode(c.join(' · ')));m.appendChild(x)}
})();
</script>
<script>
'''+micro+'''
RetourMicro.init({maquette:'durus-10-designs-v2',projet:'Durus'});
</script></body></html>'''
open('designs.html','w').write(page); print(len(page))
