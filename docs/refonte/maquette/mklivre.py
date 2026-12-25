#!/usr/bin/env python3
"""Fabrique livre4-data.js : la planche du livre (3 pages) et ses images, VRAIMENT coupées ici.
Aucune femme ni aucun visage ne reste dans les données. Usage : python3 mklivre.py <dossier livre> <sortie.js> [dossier de contrôle]"""
import sys,json,base64,io
from PIL import Image,ImageDraw,ImageFilter
src,out=sys.argv[1:3];ctl=sys.argv[3] if len(sys.argv)>3 else None
# gauche, haut, droite, bas. p04 : la ville et la route seules (ni le corps de l'enfant, coupé, ni le bras de la mère).
# p09a : le bol et la cruche seuls, sans les bras ni les doigts. p09b : 628 au lieu de 640, le bout des doigts de la mère commence à 634.
COUPE={'ch01-p01':None,'ch01-p04':(264,6,500,164),'ch01-p09b':(0,8,178,180)} # p09 : le puits seul (aucune main, aucun corps)
im={}
for n,c in COUPE.items():
    i=Image.open(f'{src}/{n}.webp').convert('RGB')
    if c:i=i.crop(c)
    else: # page entière : les coins de papier autour de l'arche deviennent transparents
        m=i.copy()
        for p in((0,0),(i.width-1,0)):ImageDraw.floodfill(m,p,(255,0,255),thresh=14)
        a=Image.new('L',i.size,255);a.putdata([0 if q==(255,0,255) else 255 for q in m.getdata()]);a=a.filter(ImageFilter.MinFilter(5)).filter(ImageFilter.GaussianBlur(1));i.putalpha(a)
    b=io.BytesIO();i.save(b,'WEBP',quality=80,method=6)
    im[n]={'d':'data:image/webp;base64,'+base64.b64encode(b.getvalue()).decode(),'w':i.width,'h':i.height}
    if ctl:Image.open(io.BytesIO(b.getvalue())).save(f'{ctl}/{n}.png')
    print(n,i.size,len(b.getvalue())//1024,'Ko')

# traduction française PROVISOIRE de l'histoire (écrite d'après l'arabe et l'anglais du livre, pas relue par un professeur)
FR={'c01.p01.s01':'Une route.','c01.p01.s02':'Un vieil homme.','c01.p01.s03':'Une ville.',
'c01.p04.s01':'La mère dit : « Zayd ! »','c01.p04.s02':'Zayd dit : « Dans la maison ! »','c01.p04.s03':'Zayd dit : « Où est mon père ? »','c01.p04.s04':'La mère dit : « Zayd… Où est l’eau ? »','c01.p04.s05':'Le vieil homme est dans la ville.',
'c01.p09.s01':'Zayd dit : « Maman ! Le vieil homme est arrivé ! »','c01.p09.s02':'La mère dit : « Il y a peu d’eau. Elle est pour le vieil homme. »','c01.p09.s03':'Zayd dit : « Non ! Elle est pour mon père ! »','c01.p09.s04':'La mère dit : « Zayd… Il n’y a pas d’eau sur la route. »','c01.p09.s05':'Zayd dit : « …Et mon père est sur la route. »'}
MOTS={'road':'une route','oldman':'un vieil homme','city':'une ville','zayd':'Zayd','he-said':'il a dit','myfather':'mon père','water':'l’eau'}
TITRES_FR={'A Book for Zayd':'Un livre pour Zayd','Where Is My Father?':'Où est mon père ?'}
nb=lambda t:t.replace('« ','«\u00a0').replace(' »','\u00a0»').replace(' :','\u00a0:').replace(' !','\u00a0!').replace(' ?','\u00a0?')
pl=json.load(open(f'{src}/planche.json',encoding='utf-8'))
pl['livre']['titre']['fr']=TITRES_FR[pl['livre']['titre']['en']]
for ch in pl['chapitres']:
    ch['titre']['fr']=nb(TITRES_FR.get(ch['titre']['en'],''))
    for pg in ch['pages']:
        if pg['n']==9:pg['images']=['ch01-p09b.webp']
        for f in pg['phrases']:
            f['tr']['fr']=nb(FR[f['id'].split('.',1)[1]])
            if pg['n']==9:f['image']=0
            m=f.get('nouveau')
            if m and 'sens' in m:m['sens']['fr']=nb(MOTS[m['mot']])
open(out,'w',encoding='utf-8').write('/* fabriqué par mklivre.py : ne pas modifier à la main */\nconst LIV4='+json.dumps(pl,ensure_ascii=False,separators=(',',':'))+';\nconst LIM4='+json.dumps(im)+';\n')
