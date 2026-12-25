#!/usr/bin/env python3
"""Fabrique livre4-data.js : la planche du livre (3 pages) et ses images, VRAIMENT coupées ici.
Aucune femme ni aucun visage ne reste dans les données. Usage : python3 mklivre.py <dossier livre> <sortie.js> [dossier de contrôle]"""
import sys,json,base64,io
from PIL import Image,ImageDraw,ImageFilter
src,out=sys.argv[1:3];ctl=sys.argv[3] if len(sys.argv)>3 else None
# gauche, haut, droite, bas. p04 : hauteur réduite pour garder toute la largeur de l'écran. p09b : 628 au lieu de 640, le bout des doigts de la mère commence à 634.
COUPE={'ch01-p01':None,'ch01-p04':(500,155,900,448),'ch01-p09a':(0,0,480,234),'ch01-p09b':(0,0,628,234)}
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
pl=json.load(open(f'{src}/planche.json',encoding='utf-8'))
open(out,'w',encoding='utf-8').write('/* fabriqué par mklivre.py : ne pas modifier à la main */\nconst LIV4='+json.dumps(pl,ensure_ascii=False,separators=(',',':'))+';\nconst LIM4='+json.dumps(im)+';\n')
