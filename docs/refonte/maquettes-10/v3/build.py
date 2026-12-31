import re,json,base64
src=open('/home/user/pub/v2c/index.html').read().split('\n')
fonts='\n'.join(src[1:3])            # @font-face Fig + Nas, tels quels
assert fonts.count('@font-face')==2
coeurs='\n'.join(src[216:233])       # script des coeurs, tel quel
assert coeurs.startswith('<script>/* coeurs') and coeurs.endswith('</script>')
micro='\n'.join(src[303:1496])       # retour-micro, tel quel
assert micro.startswith('<script>/*') and micro.rstrip().endswith('</script>') and 'window.RetourMicro' in micro
place='\n'.join(src[1497:1501])
assert place.startswith('<script>(function(){var h=document.querySelector(\'retour-micro\')')
P=json.loads(re.search(r'var PHOTOS=(\{.*?\});\n','\n'.join(src),re.S).group(1))
o1='data:image/jpeg;base64,'+base64.b64encode(open('/tmp/t15/o1.jpg','rb').read()).decode()
P['photo1'].update(data=o1,w=400,h=397,boite=[.03,.03,.97,.9],vise=[.47,.36])
P['photo2'].update(w=320,h=347,boite=[.02,.02,.98,.92],vise=[.5,.33])
css=open('/tmp/t15/app.css').read(); js=open('/tmp/t15/app.js').read()
page='''<!DOCTYPE html><html lang="fr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"><title>Durus, 5 cartes (3e essai)</title><style>
'''+fonts+'\n'+css+'''</style></head><body>
<main><header class="top"><span data-retour-qg></span><h1 class="nom" id="nom"></h1></header><div id="carte" class="e"></div><section id="img" hidden aria-label="Forme de l’image"></section></main>
<footer class="credits" id="credits"></footer>
<nav aria-label="Cartes et cas"><div class="onglets"><span id="on"></span></div><div class="cas" id="cas"></div></nav>
'''+coeurs+'\n<script>var PHOTOS='+json.dumps(P,ensure_ascii=False)+';\n'+js+'</script>\n'+micro+'''
<script>RetourMicro.init({maquette:'durus-5-cartes-v3',projet:'Durus',bas:2});</script>
'''+place+'\n</body></html>\n'
import os;os.makedirs('/home/user/pub/v3c',exist_ok=True)
open('/home/user/pub/v3c/index.html','w').write(page);print(len(page))
