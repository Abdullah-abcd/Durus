import json,base64
C='/tmp/t14/cartes/';S='/tmp/t12/src/';lis=lambda p:open(p,encoding='utf-8').read()
f=lambda n:base64.b64encode(open(S+n,'rb').read()).decode()
fonts=''.join(f'@font-face{{font-family:{a};src:url(data:font/woff2;base64,{f(b)}) format("woff2");font-weight:{w}}}\n' for a,b,w in(('Fig','figtree.woff2','300 900'),('Nas','naskh.woff2','400 700')))
s=f'''<!DOCTYPE html><html lang="fr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"><title>Durus, cartes version 2</title><style>
{fonts}{lis(C+"v2.css")}</style></head><body>
<main><h1 class="nom" id="nom"></h1><div id="carte" class="e"></div></main>
<footer class="credits" id="credits"></footer>
<nav aria-label="Cartes et cas"><div class="onglets"><span id="on"></span></div><div class="cas" id="cas"></div></nav>
<script>{lis("/tmp/t14/commun.js")}</script>
<script>var PHOTOS={lis("/tmp/t14/photos.json")};
{lis(C+"v2.js")}</script>
<script>{lis("/mnt/project-files/qg/retour-micro/retour-micro.js")}</script>
<script>RetourMicro.init({{maquette:'durus-10-cartes-v2',projet:'Durus',bas:2}});</script>
<script>(function(){{var h=document.querySelector('retour-micro'),r=h&&h.shadowRoot;if(!r)return;var t=r.querySelector('.tout'),R=document.documentElement;
function place(){{var o=[].some.call(r.querySelectorAll('.barre,.mot,.arrive'),function(x){{return !x.hidden}}),m=o?Math.min(Math.ceil(innerHeight-t.getBoundingClientRect().top)+4,160):0,H=document.getElementById('carte').offsetHeight;
R.style.setProperty('--micro',m+'px');R.style.setProperty('--ech',(H-m)/H);R.classList.toggle('micro',m>0)}}
new MutationObserver(place).observe(r,{{subtree:true,attributes:true,attributeFilter:['hidden']}});new ResizeObserver(place).observe(t);addEventListener('resize',place);place()}})();</script>
</body></html>'''
open(C+'cartes.html','w',encoding='utf-8').write(s);print(len(s)//1024,'Ko')
