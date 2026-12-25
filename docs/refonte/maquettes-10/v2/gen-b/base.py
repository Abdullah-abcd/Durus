import json,base64,io,re
from PIL import Image,ImageFilter
D='/tmp/t14b/img/'
def b64(im,q=74):
    b=io.BytesIO();im.convert('RGB').save(b,'WEBP',quality=q,method=6);return 'data:image/webp;base64,'+base64.b64encode(b.getvalue()).decode()
def img(n,w,q=74,crop=None):
    im=Image.open(D+n+'.png').convert('RGB')
    if crop:im=im.crop(tuple(int(v*(im.width if i%2==0 else im.height)) for i,v in enumerate(crop)))
    return b64(im.resize((w,round(im.height*w/im.width)),Image.LANCZOS),q)
def bg(cls,n,w,q=74,crop=None):return f'.e .{cls}{{background-image:url({img(n,w,q,crop)})}}'
P={
'play':'<path d="M8 5.2v13.6a.8.8 0 0 0 1.2.7l11-6.8a.8.8 0 0 0 0-1.4l-11-6.8a.8.8 0 0 0-1.2.7z" fill="currentColor" stroke="none"/>',
'pause':'<rect x="6.500" y="5" width="4" height="14" rx="1.300" fill="currentColor" stroke="none"/><rect x="13.500" y="5" width="4" height="14" rx="1.300" fill="currentColor" stroke="none"/>',
'x':'<path d="M6 6l12 12M18 6L6 18"/>','back':'<path d="M15 5l-7 7 7 7"/>','chev':'<path d="M9 5l7 7-7 7"/>','down':'<path d="M5 9l7 7 7-7"/>',
'search':'<circle cx="10.800" cy="10.800" r="6.300"/><path d="M15.600 15.600L20.500 20.500"/>','mic':'<rect x="9" y="3" width="6" height="11.500" rx="3"/><path d="M5.500 11.500a6.500 6.500 0 0 0 13 0M12 18v3"/>',
'home':'<path d="M4 11l8-7 8 7v8.200a.8.8 0 0 1-.8.8H15v-5.500H9V20H4.800a.8.8 0 0 1-.8-.8z"/>',
'path':'<circle cx="6" cy="18.500" r="2.200"/><circle cx="18" cy="5.500" r="2.200"/><path d="M8.200 18.500H15a3.300 3.300 0 0 0 0-6.600H9a3.200 3.200 0 0 1 0-6.400h6.800"/>',
'cards':'<rect x="4" y="7.500" width="11.500" height="13" rx="2.200"/><path d="M8 4.500l9-1a2.200 2.200 0 0 1 2.400 2l1.200 9.500"/>',
'ear':'<path d="M4 15v-2.500a8 8 0 0 1 16 0V15"/><rect x="3.500" y="14" width="4.300" height="6.500" rx="1.800"/><rect x="16.200" y="14" width="4.300" height="6.500" rx="1.800"/>',
'heart':'<path d="M12 20S4 15.200 4 9.600A4.300 4.300 0 0 1 12 7.400a4.300 4.300 0 0 1 8 2.200C20 15.200 12 20 12 20z"/>',
'send':'<path d="M20.500 3.500L10.500 13.500M20.500 3.500l-6.300 17-3.700-7-7-3.700z"/>','check':'<path d="M5 12.500l4.700 4.700L19.500 7.300"/>',
'moon':'<path d="M20 14.300A8.300 8.300 0 0 1 9.700 4 8.300 8.300 0 1 0 20 14.300z"/>','sun':'<circle cx="12" cy="12" r="4"/><path d="M12 2.800v2.200M12 19v2.200M2.800 12H5M19 12h2.200M5.500 5.500L7 7M17 17l1.500 1.500M18.500 5.500L17 7M7 17l-1.500 1.500"/>',
'dawn':'<path d="M7.500 17a4.500 4.500 0 0 1 9 0M2.500 17H5M19 17h2.500M12 4v5M9.500 6.300L12 3.800l2.500 2.500M5.300 10.300L7 12M18.700 10.300L17 12M4 20.500h16"/>',
'timer':'<circle cx="12" cy="13" r="7.500"/><path d="M12 9v4l2.500 1.800M9.500 2.800h5"/>','next':'<path d="M6 5.800v12.400a.7.7 0 0 0 1.100.6l8.700-6.200a.7.7 0 0 0 0-1.200L7.100 5.200A.7.7 0 0 0 6 5.800z" fill="currentColor" stroke="none"/><path d="M18.500 5.500v13"/>',
'people':'<circle cx="9" cy="8.500" r="3.500"/><path d="M2.800 19.500a6.200 6.200 0 0 1 12.400 0M16 5.300a3.500 3.500 0 0 1 0 6.400M17.500 14.200a6.200 6.200 0 0 1 3.700 5.300"/>',
'grid':'<rect x="4" y="4" width="6.800" height="6.800" rx="1"/><rect x="13.200" y="4" width="6.800" height="6.800" rx="1"/><rect x="4" y="13.200" width="6.800" height="6.800" rx="1"/><rect x="13.200" y="13.200" width="6.800" height="6.800" rx="1"/>',
'layers':'<rect x="4" y="8.500" width="16" height="11.500" rx="2"/><path d="M6.500 5.500h11M8.500 2.800h7"/>','vol':'<path d="M4 9.500v5h3.500L12.500 19V5L7.500 9.500zM16 9a4.200 4.200 0 0 1 0 6M18.500 6.300a8 8 0 0 1 0 11.400"/>','mute':'<path d="M4 9.500v5h3.500L12.500 19V5L7.500 9.500zM16.500 9.500l5 5M21.500 9.500l-5 5"/>',
'video':'<rect x="3" y="6" width="12.500" height="12" rx="2.500"/><path d="M15.500 10.500l5.500-3v9l-5.500-3z"/>','plus':'<path d="M12 5v14M5 12h14"/>','week':'<rect x="4" y="5.500" width="16" height="14.500" rx="2.500"/><path d="M4 10h16M8.500 3v4M15.500 3v4"/>','redo':'<path d="M4.500 12a7.500 7.500 0 1 0 2.400-5.500L4.500 8.800M4.500 4v4.800h4.800"/>',
'eye':'<path d="M2.500 12S6 5.500 12 5.500 21.500 12 21.500 12 18 18.500 12 18.500 2.500 12 2.500 12z"/><circle cx="12" cy="12" r="2.800"/>','lamp':'<path d="M9 8h6l1.500 9.500h-9zM8 20.500h8M10 5.500h4M12 2.500v3"/>','rug':'<rect x="5.500" y="3" width="13" height="18" rx="1.500"/><path d="M9 17.500v-6.500c0-2 1.300-3.200 3-4.500 1.700 1.300 3 2.500 3 4.500v6.500z"/>','leaf':'<path d="M5 19C4 10 10 4.500 20 4.500 20 14 14.500 20 7 17.500M5 20.500c1.500-5 4.500-8 9-10"/>','book':'<path d="M12 6.500C10 5 7 4.500 3.500 4.500v13.500c3.500 0 6.500.5 8.500 2 2-1.500 5-2 8.500-2V4.500C17 4.500 14 5 12 6.500zM12 6.500V20"/>','boat':'<path d="M12 3v11M12 4l6.500 9H12M10 7l-4.500 6H10M3.500 16.500h17l-2.500 4H6z"/>','link':'<path d="M10 14a4 4 0 0 0 5.700 0l3.200-3.200a4 4 0 0 0-5.700-5.700L12 6.300M14 10a4 4 0 0 0-5.700 0l-3.200 3.200a4 4 0 0 0 5.700 5.700l1.200-1.200"/>'}
def ic(n,s=26,w=1.9):return f'<svg width="{s}" height="{s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="{w}" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">{P[n]}</svg>'
def sk(d,s=30):# saut de 10 s
    t='' if d<0 else 'transform="matrix(-1 0 0 1 24 0)"'
    return f'<svg width="{s}" height="{s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.700" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><g {t}><path d="M4.300 12.500a7.700 7.700 0 1 0 2.500-5.700L4.300 9M4.300 4.500V9h4.500"/></g><text x="12" y="15.400" font-size="7.200" font-weight="700" text-anchor="middle" fill="currentColor" stroke="none" font-family="system-ui,sans-serif">10</text></svg>'
SAV=dict(f='Sâlih al-Fawzân',u='Ibn ’Outheymine',b='’Abd ar-Razzâq al-Badr',l='Sâlih al-Louhaydân',z='Ibn Bâz',a='Sâlih Âl ach-Chaykh',az='’Abd al-’Azîz al-Fawzân',m='’Abdallâh al-Moutlaq',k='’Abd al-Karîm al-Khoudayr',r='Soulaymân ar-Rouhaylî',an='’Azîz al-’Anazî',sq='Sâmî as-Souqayr',c='Mouhammad al-Moukhtâr ach-Chinqîtî',g='’Abdallâh al-Ghounaymân')
F3=[('Les 4 questions obligatoires',526),('Al-’Asr et les trois questions',1113),('Religion d’Ibrâhîm et Tawhîd',726),('Votre Seigneur, c’est Allah',605),('Les types d’adoration',582),('Preuves des types d’adoration',539),('Piliers de l’islam et de la foi',757),('La foi et l’excellence (ihsân)',676),('Le hadith de Jibrîl',588),('Le Prophète ﷺ et l’émigration',824)]
Q4=[('Les trois signes du bonheur',670),('Pas d’adoration sans Tawhîd',720),('Les deux premières règles',756),('L’intercession et la 3e règle',939),('La 3e règle et Dhât Anwât',750),('La 4e règle et des questions',640)]
L={f'f{i+1}':(t,'f',d) for i,(t,d) in enumerate(F3)};L.update({f'q{i+1}':(t,'f',d) for i,(t,d) in enumerate(Q4)})
L.update(j1=('Ce qui annule le jeûne, en résumé','f',199),j2=('Les huit choses qui annulent le jeûne','u',212),j3=('Les trois conditions : s’en souvenir, savoir, le vouloir','u',165),
p1=('Oubli ou sommeil : prier dès qu’on s’en souvient','l',40),p2=('Les rattraper toutes ensemble, sans attendre','u',64),p3=('Dans l’ordre, jour après jour, et si elles sont nombreuses','f',74),p4=('Quand on ne connaît pas leur nombre','z',58),p5=('Avec ou sans excuse : les deux avis des savants','u',182),p6=('À voix haute ou basse, et la prière délaissée volontairement','z',138),
a1=('Les non-Arabes aussi peuvent maîtriser l’arabe','f',63),a2=('Parler arabe au quotidien','f',131),a3=('La grammaire d’abord, la morphologie ensuite','u',130),a4=('Les dictionnaires : les lire, pas les apprendre par cœur','f',30),a5=('Lire de la littérature pour garder l’énergie','a',136),a6=('L’histoire du « chameau d’al-Fourou’ »','u',116),
c1=('Comment adopter un bon comportement','b',118),c2=('Le comportement du Prophète ﷺ','b',3090),c3=('Un conseil sur la médisance','c',75),c4=('Aimer le bien pour autrui','m',525),
e1=('Élever les enfants en arabe, pour comprendre le Coran et la Sunna','f',239),e2=('Message aux parents et aux enfants pour la période des examens','az',246),
w1=('Comment faire les ablutions','an',2636),w2=('Les grandes ablutions','u',193),w3=('Ce qui annule les ablutions','sq',1271),w4=('Se purifier après les toilettes','sq',765),
h1=('Le Hajj complet','r',4255),h2=('L’invocation la plus fréquente du Prophète ﷺ le jour de ’Arafat','c',59),
s1=('L’istikhâra : comment la faire','k',147),s2=('La prière pour demander la pluie','m',552),s3=('Malade : quand laisser la prosternation ?','k',155),
n1=('« Les actes ne valent que par les intentions »','u',3324),n2=('Le Livre de la foi, Sahîh al-Boukhârî','g',896),
v1=('Le remède contre les pensées qui reviennent (waswâs)','f',15),v2=('L’interdiction de croire aux mauvais présages','f',16))
def T(i):return L[i][0]
def S(i):return SAV[L[i][1]]
def du(i):
    d=L[i][2];return f'{d//3600} h {d%3600//60:02d}' if d>=3600 else (f'{round(d/60)} min' if d>=60 else f'{d} s')
def mmss(i):
    d=L[i][2];h=d//3600;return (f'{h}:' if h else '')+(f'{d%3600//60:02d}' if h else str(d//60))+f':{d%60:02d}'
PH='<img src="{{photo1}}" alt="Sâlih al-Fawzân" class="ph">'
PH2='<img src="{{photo2}}" alt="’Abd al-’Azîz Âl ach-Chaykh" class="ph">'
def savant(i):return (f'<span class="av">{PH}</span>' if L[i][1]=='f' else '')+f'<span class="sn">{S(i)}</span>'
def tg(id):return f'<input type="checkbox" id="{id}" class="h">'
CARTES=[('كِتَاب','livre','اَلْجَوَابُ فِي الْكِتَابِ.','La réponse est dans le livre.'),('مَاء','eau','أَشْرَبُ الْمَاءَ فِي الصَّبَاحِ.','Je bois de l’eau le matin.'),('سُؤَال','question','هٰذَا سُؤَالٌ مُهِمٌّ.','C’est une question importante.')]
BASE='''.e{-webkit-tap-highlight-color:transparent;-webkit-font-smoothing:antialiased;user-select:none}.e button{font:inherit;color:inherit;background:none;border:0;padding:0;margin:0;cursor:pointer;text-align:inherit}.e label{cursor:pointer}.h{position:absolute;opacity:0;pointer-events:none;width:1px;height:1px;top:0}
.s{position:absolute;inset:0;overflow:hidden}.sc{position:absolute;inset:0;overflow-y:auto;scrollbar-width:none}.sc::-webkit-scrollbar{display:none}.fl{display:flex;align-items:center}.cv{background-size:cover;background-position:center}svg{display:block;flex:none}
.ph{width:100%;height:100%;object-fit:cover;object-position:50% 12%;display:block}.av{width:26px;height:26px;border-radius:50%;overflow:hidden;display:inline-block;flex:none}
.ar{direction:rtl;font-family:"Noto Naskh Arabic","Geeza Pro","Amiri","Scheherazade New","Traditional Arabic",serif;font-weight:500}
.e h1,.e h2,.e p{margin:0;text-wrap:balance}
@keyframes ent{from{opacity:0}to{opacity:1}}.s{animation:ent .28s ease}
.if1,.on>.no{display:none}[data-go]:active,label:active{opacity:.75}'''
def ecrire(n,nom,idee,faib,css,start,ec):
    go=set(re.findall(r'data-go="([^"]+)"',''.join(ec.values())));m=go-set(ec);assert not m,(n,m)
    vus={start};f=[start]
    while f:
        for g in re.findall(r'data-go="([^"]+)"',ec[f.pop()]):
            if g not in vus:vus.add(g);f.append(g)
    if set(ec)-vus:
        print(n,'inaccessibles retires',set(ec)-vus);ec={k:v for k,v in ec.items() if k in vus}
    o=dict(n=n,nom=nom,idee=idee,faiblesse=faib,css=BASE+css,start=start,ecrans=ec)
    s='window.DESIGNS.push('+json.dumps(o,ensure_ascii=False).replace('</','<\\/')+');\n'
    open(f'/tmp/t14/designs/d{n:02d}.js','w').write(s);print(n,nom,len(ec),'ecrans',len(s)//1000,'k')
