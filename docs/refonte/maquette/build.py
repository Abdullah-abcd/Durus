#!/usr/bin/env python3
"""Assemble index.html (un seul fichier autonome). Usage : python3 build.py <dossier src> <img.js> <dossier polices> <sortie>"""
import sys,base64,re,os
src,img,fonts,out=sys.argv[1:5]
R=lambda p:open(p,encoding='utf-8').read()
b64=lambda p:base64.b64encode(open(p,'rb').read()).decode()
ff=''.join(f"@font-face{{font-family:'{n}';src:url(data:font/woff2;base64,{b64(os.path.join(fonts,f))}) format('woff2');font-weight:{w};font-display:block}}\n" for n,f,w in[('Figtree','figtree.woff2','300 900'),('Noto Naskh Arabic','naskh.woff2','400 700'),('Aref Ruqaa','ruqaa.woff2','700'),('Scheherazade New','scheherazade.woff2','400')])
js=R(os.path.join(src,'app.js'))
# morceaux des maquettes 3 et 4 : ajoutés juste avant le démarrage, s'ils existent
EXTRA=[n for n in('jour3','langue3','savoir3-data','savoir3','langue3b','langue3c','chemin4','langue4a','livre4-data','memoire4','langue4b','voir4','langue4c')]
opt=lambda n:R(os.path.join(src,n)) if os.path.exists(os.path.join(src,n)) else ''
_boot='applyLook();fixeNow();ouverture();\n'
assert js.count(_boot)==1
js=js.replace(_boot,'\n'.join(opt(n+'.js') for n in EXTRA)+'\n'+_boot)
icons=dict(re.findall(r"^(\w+):'(.*)',?$",js.split('const ICONS={')[1].split('};')[0],re.M))
h=R(os.path.join(src,'shell.html'))
# fiches du projet Savants, recopiées telles quelles
import json
PREU='\n/* fiches vérifiées du projet Savants, recopiées telles quelles */\nconst FICHE='+json.dumps({k:json.load(open(os.path.join(src,f),encoding='utf-8'))for k,f in(('ibnbaz','S005.json'),('sfawzan','S034.json'))},ensure_ascii=False).replace('</','<\\/')+';\n'
fl=R('/mnt/project-files/qg/morceaux/fleches.html')
h=h.replace('/*FLECHES*/',fl).replace('/*FONTS*/',ff).replace('/*CSS*/',R(os.path.join(src,'app.css'))+''.join(opt(n+'.css') for n in EXTRA))
h=re.sub(r'/\*I:(\w+)\*/',lambda m:f'<svg class="i" viewBox="0 0 24 24" aria-hidden="true">{icons[m.group(1)]}</svg>',h)
h=h.replace('/*IMG*/',R(img)).replace('/*DATA*/',R(os.path.join(src,'comp.js'))+R(os.path.join(src,'data.js'))+PREU).replace('/*APP*/',js)
# le petit micro de retour, tel quel (dossier qg/retour-micro)
mic=R('/mnt/project-files/qg/retour-micro/retour-micro.js').replace('</script','<\\/script')
i=h.rindex('</body>')
h=h[:i]+"<script>"+mic+"</script>\n<script>RetourMicro.init({maquette:'durus-maquette-4',projet:'Durus',bas:72})</script>\n"+h[i:]
open(out,'w',encoding='utf-8').write(h)
print(out,len(h.encode())//1024,'Ko')
