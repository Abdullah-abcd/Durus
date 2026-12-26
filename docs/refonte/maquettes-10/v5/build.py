import re,json,base64,os
src=open('/home/user/pub/v4c/index.html').read().split('\n')
fonts='\n'.join(src[1:3])            # @font-face Fig + Nas, tels quels
assert fonts.count('@font-face')==2
i0=next(i for i,l in enumerate(src) if l.startswith('<script>/* coeurs'))
i1=next(i for i in range(i0,len(src)) if src[i].endswith('</script>'))
coeurs='\n'.join(src[i0:i1+1])       # script des coeurs, tel quel
p0=next(i for i,l in enumerate(src) if l.startswith("<script>(function(){var h=document.querySelector('retour-micro')"))
place='\n'.join(src[p0:p0+4])        # la barre monte quand le panneau du micro s'ouvre, tel quel
assert place.rstrip().endswith('</script>')
micro=open('/mnt/project-files/qg/retour-micro/retour-micro.js').read().strip()   # le micro du jour
assert 'window.RetourMicro' in micro and '</script' not in micro
cap={'data':'data:image/jpeg;base64,'+base64.b64encode(open('/tmp/t18/capture.jpg','rb').read()).decode(),
 'nom':'صالح الفوزان','chaine':'العلامة الدكتور صالح الفوزان','url':'https://www.youtube.com/watch?v=48Fi6QOyoNw',
 'credit':'CC BY 3.0 d’après <a href="https://commons.wikimedia.org/wiki/File:Saleh_Al-Fawzan.jpg" target="_blank" rel="noopener">Wikimedia Commons</a>'}
css=open('/tmp/t18/app.css').read(); js=open('/tmp/t18/app.js').read()
page='''<!DOCTYPE html><html lang="fr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"><title>Durus, 3 cartes (5e essai)</title><style>
'''+fonts+'\n'+css+'''</style></head><body>
<main><header class="top"><span data-retour-qg></span><button type="button" class="nom" id="nom" data-retour-contexte=""></button></header><div id="carte" class="e"></div></main>
<section id="pan" hidden aria-label="Réglages de l’image"></section>
<nav aria-label="Versions, choix et cas"><div class="onglets"><span id="on"></span><span id="op"></span></div><div class="cas" id="cas"></div></nav>
'''+coeurs+'\n<script>var CAPTURE='+json.dumps(cap,ensure_ascii=False)+';\n'+js+'</script>\n<script>'+micro+'''</script>
<script>RetourMicro.init({maquette:'durus-3-cartes-v5',projet:'Durus',bas:2});</script>
'''+place+'\n</body></html>\n'
os.makedirs('/home/user/pub/v5c',exist_ok=True)
open('/home/user/pub/v5c/index.html','w').write(page);print(len(page))
