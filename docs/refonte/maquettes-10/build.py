import base64,io,json
from PIL import Image
R='/tmp/t13/';C=R+'cartes/';S='/tmp/t12/src/'
lis=lambda p:open(p,encoding='utf-8').read()
s=lis(R+'img.js');IMG=json.loads(s[s.index('{'):s.rindex('}')+1])
ouvre=lambda k:Image.open(io.BytesIO(base64.b64decode(IMG[k][0].split(',')[1]))).convert('RGB')
def uri(im):
    b=io.BytesIO();im.save(b,'JPEG',quality=80);return 'data:image/jpeg;base64,'+base64.b64encode(b.getvalue()).decode()
def porte(): # une porte, sans le titre du haut
    return ouvre('JM3uSjrDhPk').crop((0,42,309,216))
def plume(): # le titre et le numéro sont remplacés par le fond d'à côté
    im=ouvre('0UuEGQLROr8');px=im.load();W,H=im.size
    moy=lambda x0,x1,y:tuple(sum(px[x,y][c] for x in range(x0,x1))//(x1-x0) for c in range(3))
    haut,bas=moy(284,288,70),moy(240,245,132)
    for y in range(H):
        b=282 if y<76 else 275 if y<96 else 258 if y<132 else 238
        t=min(max((y-70)/62,0),1);g=moy(284,288,y) if y<70 else moy(b,b+5,y) if y>=132 else tuple(int(haut[c]*(1-t)+bas[c]*t) for c in range(3))
        for x in range(b):px[x,y]=g
        if 140<y<212:
            u,v=moy(318,323,y),moy(372,378,y)
            for x in range(323,372):t=(x-323)/49;px[x,y]=tuple(int(u[c]*(1-t)+v[c]*t) for c in range(3))
    return im.crop((0,10,384,206))
P={'porte':uri(porte()),'plume':uri(plume())}
f=lambda n:base64.b64encode(open(S+n,'rb').read()).decode()
fonts=f'''@font-face{{font-family:Fig;src:url(data:font/woff2;base64,{f("figtree.woff2")}) format("woff2");font-weight:300 900}}
@font-face{{font-family:Nas;src:url(data:font/woff2;base64,{f("naskh.woff2")}) format("woff2");font-weight:400 700}}'''
page=f'''<!DOCTYPE html><html lang="fr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Durus, 10 cartes</title><style>
{fonts}
{lis(C+"cartes.css")}</style></head><body>
<header class="intro"><h1>10 cartes, laquelle te donne envie ?</h1><p>Choisis un cas en bas, descends, mets un ♡.</p></header>
<nav class="puces" aria-label="Cas"><div id="pu"></div></nav><main id="m"></main>
<script>{lis(R+"commun.js")}</script>
<script>var PHOTO={json.dumps(P)};
{lis(C+"cartes.js")}</script>
<script>{lis("/mnt/project-files/qg/retour-micro/retour-micro.js")}</script>
<script>RetourMicro.init({{maquette:'durus-10-cartes',projet:'Durus'}});</script>
</body></html>'''
open(C+'cartes.html','w',encoding='utf-8').write(page);print(len(page)//1024,'Ko')
