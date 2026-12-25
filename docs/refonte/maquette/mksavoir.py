#!/usr/bin/env python3
"""Fabrique savoir3-data.js : preuves, critiques, réponses et vie de 3 savants, recopiées du projet Savants (branche relais, dossiers/).
Usage : python3 mksavoir.py <dossiers> <dossier wb>. Rien n'est inventé : citation, source et date viennent des fiches ; ici on choisit seulement le passage surligné (toujours un morceau exact)."""
import json,sys,pathlib,re
D=pathlib.Path(sys.argv[1]);W=pathlib.Path(sys.argv[2])
J=lambda p:json.load(open(p,encoding='utf-8'))
NOM={l.split('\t')[0]:l.split('\t')[1:3] for l in (D/'noms.tsv').read_text(encoding='utf-8').splitlines() if l.count('\t')>1}
MAI=J(D/'maitres.json');CLA=J(D/'classement.json');REF=J(D/'referents.json');GRANDS=set(REF['niveau1_valide'])
FERMES=('abdullah-asad.com','almanhaj.net')
def ap(s):return re.sub(r"'",'’',s or '')
def nomfr(s):return ap(re.sub(r"\s*\(juge de Riyad\)",'',s)).replace(' Al-',' al-').replace(' An-',' an-').replace(' Ach-',' ach-').replace(' As-',' as-').strip().replace("Muhammad","Mouhammad")
# ordre voulu (les plus forts d'abord), passage arabe surligné, passage français surligné
CHOIX={
'S005':[('p29','مفتي عام المملكة العربية السعودية','mufti général du royaume d’Arabie saoudite'),('p28','الرئيس\nعبد العزيز بن عبد الله بن باز','Le président : ’Abd al-’Azîz ibn ’Abdallah ibn Bâz'),
 ('p1','رسالة جليلة نافعة في بابها','une épître remarquable et utile en son domaine'),('p21','نشهد لهم أولًا بالعلم النافع وثانيًا بالعمل الصالح','nous témoignons premièrement de la science utile et deuxièmement de l’œuvre pieuse'),
 ('p2','ينهجون منهج أهل السنة وأهل الحديث','suivent la voie des gens de la Sunna et du hadith'),('p19','لا أعلم له مثيلًا في المملكة','Je ne lui connais pas d’égal dans le royaume'),
 ('p20','شيخنا السلفي الأثري','notre cheikh le salafi, attaché aux textes transmis'),('p4','مجدِّد القرن الخامس عشر','rénovateur du XVe siècle'),('p5','تنطبق عليه أوصاف المجددين','répond à la description du rénovateur'),
 ('p22','يصرحون بالدعوة إلى العمل بالكتاب والسنة','appellent ouvertement à pratiquer le Livre et la Sounna'),('p3','أحسن العلماء اتباعًا للكتاب والسنة','le meilleur des savants dans le suivi du Livre et de la Sunna'),
 ('p7','محتاج إلى ألف شخص مثل الشيخ ابن باز','besoin de mille personnes comme Ibn Bâz'),('p8','الذي ننصح به، أن يراسلوا أهل العلم','Nous conseillons d’écrire aux gens de science'),
 ('p23','لا يمكن أن يكون هناك دليل صواب','il ne peut exister aucune preuve juste')],
'S034':[('p21','مفتياً عاماً للمملكة العربية السعودية','nommé grand mufti du royaume d’Arabie saoudite'),('p25','الأخ الكريم العلامة','Le noble frère, le grand savant'),('p1','وقد أجاد وأفاد وأحسن','a très bien fait, a été utile et excellent'),
 ('p26','وقد أجاد وأفاد جزاه الله خيرًا','Il a très bien parlé et été utile'),('p3','في سماع أشرطتهم وكلامهم خير كثير','apporte beaucoup de bien, de science et de profit'),('p22','من أئمة أهل السنة في هذا العصر','des imams des gens de la Sounna à notre époque'),
 ('p23','معروف بالضبط والتجويد والتحري والإتقان','connu pour son exactitude, son soin, sa vérification et sa maîtrise'),('p24','أو غيرهم من أهل العلم','ou d’autres savants'),('p2','من هم العلماء السلفيون في هذا العصر','qui sont les savants salafis de cette époque'),
 ('p5','يعتبرون رؤوس أهل السنة','considérés comme les têtes des gens de la Sounna'),('p4','والشيخ صالح الفوزان حفظه الله مذكور بالخير','le cheikh Sâlih al-Fawzân est mentionné en bien')],
'S024':[('p3','ما نأخذ على الدكتور ربيع من الناحية العلمية شيئًا','nous ne reprochons rien au docteur Rabî’ sur le plan de la science'),('p35','وصاحب عقيدة سلفية صحيحة','il a une croyance salafie authentique'),
 ('p7','علمية منصفة','scientifique et équitable'),('p30','من العلماء الذين يسمع إليهم','l’un des savants qu’on écoute'),('p36','الشيخ ربيع من العلماء','le cheikh Rabî’ est du nombre des savants'),('p31','له جهود جيدة وعظيمة في الاشتغال بالسنة','il a de bons et grands efforts au service de la Sunna'),
 ('p6','ومن أحسن ما وقفت عليه','Parmi les meilleures réfutations'),('p5','المشتغلين في السنة والأقياء في ذلك','qui travaillent sur la Sunna et y sont forts'),('p1','الذين أنصح بالأخذ عنهم','Ceux auprès de qui je conseille d’apprendre'),('p2','يكشف الحزبيين','démasque les partisans'),
 ('p37','لما فيه من التحامل الشديد','à cause du parti pris très fort qu’il contient'),('p41','وقد وقع الشيخ ربيع في الاثنتين','le cheikh Rabî’ est tombé dans les deux'),('p4','نأخذ عليه شدته وقسوته في الرد','nous lui reprochons sa sévérité et sa dureté'),('p32','بعض أمور لا نوافقه عليها','certaines choses sont venues de lui que nous n’approuvons pas'),
 ('p38','ليس في كتابي تحامل على سيد قطب','Il n’y a pas dans mon livre de parti pris contre Sayyid Qutb'),('p39','هؤلاء يريدون أن يفرقوا بين الأحبة','Ceux-là veulent diviser des gens qui s’aiment'),('p42','وكتبي قد حكم فيها العلماء وأيدوها','les savants ont déjà jugé mes livres et les ont soutenus'),('p33','وأنا لا أطعن فيه، ولا أحذر منه','je ne l’attaque pas et je ne mets pas en garde contre lui')]}
# contexte : résumé simple des champs « pourquoi », « ou », « lu_autrement » de chaque fiche
MACH='Enregistrement écrit par une machine, pas encore vérifié par une oreille arabe.'
CTX={'S005':{'p23':'Un désaccord sur une fatwa d’Ibn Bâz : l’aide étrangère pendant la guerre du Golfe. Dans la même réponse, al-Albânî loue sa science.'},
'S034':{'p24':'Il conseille d’aller chez les grands savants plutôt que d’étudier près de chez soi, et cite al-Fawzân parmi eux.'},
'S024':{'p35':MACH,'p36':'Sur la lecture de ses livres. '+MACH,'p4':'Un reproche sur le ton. Dans la même réponse, al-Albânî dit n’avoir rien à lui reprocher en science, et le défend.',
 'p32':'Dit dans la même réponse que son éloge.','p37':'Sur son livre au sujet de Sayyid Qutb. La lettre est recopiée par Rabî’ lui-même ; l’original signé n’a pas été vu.',
 'p41':'Il lui reproche d’avoir refusé un arbitrage d’al-Albânî et d’Ibn Bâz. Les deux hommes se critiquent l’un l’autre ; aucun autre savant lu ne tranche.',
 'p39':'Parole rapportée par Rabî’, pas lue chez Bakr Abou Zayd.','p38':'Dans son livre de réponse à cette lettre.','p42':'Dans son livre contre ’Adnân al-’Ar’oûr.'}}
NC={'S005':['Aucun acte officiel de nomination lu en original.','Aucun éloge écrit d’as-Sa’dî, de ’Afîfî ou d’ach-Chinqîtî trouvé dans leurs livres.'],
'S034':['« Qui interroger après toi ? — al-Fawzân », attribué à Ibn Bâz et à Ibn ’Outheymine : aucune source chez eux.','« J’atteste devant Allah que c’est l’homme de confiance », attribué à Ibn ’Outheymine : vu dans un article sans source.','Aucun éloge d’al-Albânî ou de ’Afîfî trouvé dans leurs livres.','Son site officiel n’a pas pu être lu.'],
'S024':['« حامل راية الجرح والتعديل », attribué à al-Albânî : retrouvé seulement dans une compilation.','Aucune parole d’Ibn ’Outheymine lue chez lui : seulement dans une compilation.','Lettres d’Ibn Bâz à Rabî’ : citées par cette compilation, originaux non vus.','La lettre de Bakr Abou Zayd : aucun retrait ni confirmation signés de sa main.','4 autres critiques lui sont attribuées à des savants, mais leurs mots n’ont pas pu être lus à la source. Elles ne sont pas montrées.']}
NC['S024'][4]='4 autres critiques sont attribuées à des savants. Leurs mots n’ont pas pu être vérifiés à la source : elles ne sont pas montrées.'
NC['S005'].append('1 critique est rapportée d’un homme qui n’est pas un savant, par celui qui la rejette : elle n’est pas montrée.')
FAIT={'concordance':'Les livres des savants, phrase par phrase','site_officiel':'Son site officiel','eloge':'Les éloges d’autres savants','tazkiya':'Les recommandations écrites','biographie':'Les biographies','avertissement':'Les mises en garde','refutation':'Les réfutations'}
PASLU={'S005':['Site binbaz.org.sa : quelques pages seulement.','Critiques venant d’autres courants : peu cherchées.'],'S034':['Audios et vidéos non écoutés.'],'S024':['Forums non remontés.','Site d’Ibn Jibrîn : ne s’ouvre pas.','Site binbaz.org.sa : aucune page trouvée à son nom.']}
APP={s:({p['n']:p for p in J(W/(s+'.json'))['proofs']} if s!='S024' else {}) for s in CHOIX}
DOS={s:J(D/'savants'/(s+'.json')) for s in ('S005','S034','S024','S004')}
P={s:{p['n']:p for p in d['preuves']} for s,d in DOS.items()}
def url(u):
    if any(f in (u or '') for f in FERMES):return ''
    return u or ''
def date(p,a):
    if a and a.get('date'):return a['date']
    d=p.get('date_avis') or {}
    if d:return '' if d.get('cert')=='inconnue' else d['texte'][0].upper()+d['texte'][1:]
    return p.get('date') or ''
def cle(p,a):
    d=p.get('date_avis') or {};v=(d.get('v') if d.get('cert')!='inconnue' else '') or '';cal=d.get('cal')
    if not v and not d:
        m=re.match(r'(\d{4})(?:-(\d\d))?',str((a or {}).get('date') or p.get('date') or ''));v=m.group(0) if m else '';cal='H' if v and int(v[:4])<1500 else 'M'
    if not v:return None
    q=[int(x) for x in v.split('-')];y=q[0]+((q[1]-1)/12 if len(q)>1 else 0)
    return round(y*0.970224+621.5774,2) if cal=='H' else round(y,2)
def qui(p,s):
    i=p['locuteur_id']
    if i==s:return ''
    if i in('ETAT','COMITE'):return 'Acte officiel'
    if i in GRANDS:return 'Grand savant'
    c=CLA.get(i) or {}
    return {'eloge':'Savant présent dans Durus','poste':'Savant présent dans Durus'}.get(c.get('entree'),'') # jamais d'étiquette négative sur celui qui critique
# paroles connues seulement par un autre : le dire dans le nom, sans rang
RAPPORTE={('S024','p39'):'Bakr Abou Zayd, rapporté par Rabî’ al-Madkhalî'}
# niveau à confirmer : le propriétaire n'a pas tranché. L'écran ne montre ni niveau, ni « validé », ni phrase de synthèse.
ATTENTE={'S024'}
LOC={'S014':'Bakr Abou Zayd','S146':'’Adnân al-’Ar’oûr','S024':'Rabî’ al-Madkhalî','S116':'Mouqbil al-Wâdi’î','S035':'’Abd al-Mouhsin al-’Abbâd'}
def src(p,a):
    if a:return a['source'],a['page']
    return p.get('titre_page') or '',p.get('ou') or ''
def esc_ou(s):return re.sub(r'\s*\((?:page : )https?://[^)]*\)','',s)
def carte(s,n,har,hfr):
    p=P[s][n];a=APP[s].get(n)
    ar=(a or {}).get('quote_ar') or p['citation'];fr=(a or {}).get('quote_fr') or p['traduction_fr']
    assert har in ar,(s,n,'ar',ar);assert hfr in ap(fr),(s,n,'fr',fr)
    t={'critique':'c','reponse':'r','fonction':'o'}.get(p['type'],'e');so,ou=src(p,a)
    return {'n':n,'t':t,'by':RAPPORTE.get((s,n)) or (a or {}).get('by') or LOC.get(p['locuteur_id']) or ap(p['qui']),'q':'' if (s,n) in RAPPORTE else qui(p,s),'ar':ar,'fr':fr,'ha':har,'hf':hfr,'so':so,'ou':esc_ou(ou),'d':date(p,a),'k':cle(p,a),'u':url((a or {}).get('url') if a else p.get('url')),'x':CTX[s].get(n,''),'ra':[r for r in (p.get('repond_a') or []) if r in [c[0] for c in CHOIX[s]]],'ds':1 if p.get('sens')=='desaccord' else 0}
def pv(s,ref):
    q=s
    if '#' in ref:q,ref=ref.split('#')
    p=P[q].get(ref)
    if not p:return None
    a=(APP.get(q) or {}).get(ref);so,ou=src(p,a)
    return {'by':ap(p['qui']),'ar':p['citation'],'fr':p['traduction_fr'],'so':so,'ou':esc_ou(ou),'u':url(p.get('url'))}
def num(b,fin=False):
    if not b or not b.get('v') or b.get('cert')=='inconnue':return None
    q=[int(x) for x in b['v'].split('-')]
    if b.get('cal')=='M':return round((q[0]-621.5774)/0.970224,2)
    return q[0]+((q[1]-1)/12 if len(q)>1 else 0)
RANG={'grand':'Grand savant','liste':'Savant présent dans Durus','de_cote':'Mis de côté par le projet Savants'}
def rang(i):
    if i in GRANDS:return RANG['grand']
    c=(CLA.get(i) or {}).get('entree');return RANG['liste'] if c in('eloge','poste') else ''
def vie(s):
    V=J(D/'vie'/(s+'.json'));els=[]
    for e in V['elements']:
        m=e.get('maitre_id')
        if m:
            x=NOM.get(m);t=nomfr(x[1]) if x else nomfr(MAI[m]['nom_fr']);ar=x[0] if x else MAI[m]['nom_ar']
        else:t=ap(e['titre_fr']);ar=''
        d,f=e.get('debut') or {},e.get('fin') or {}
        els.append({'id':e['id'],'g':{'maitre':'m','etude':'i','poste':'p','evenement':'v'}[e['type']],'t':t,'ar':ar,'l':ap(e.get('lieu') or ''),'a':num(d),'b':num(f),'ta':ap(d.get('texte') or ''),'tb':ap(f.get('texte') or ''),'ca':d.get('cert') or '','cb':f.get('cert') or '','pt':1 if e.get('ponctuel') else 0,'pd':e.get('pendant') or '','mt':ap(e.get('matiere') or ''),'du':ap(e.get('duree') or ''),'r':rang(m) if m else '','p':[x for x in (pv(s,r) for r in e['preuves']) if x]})
    I=DOS[s]['identite'];bd=[]
    for k,t in(('naissance','Naissance'),('mort','Décès')):
        v=I.get(k) or {}
        if v.get('valeur'):bd.append({'t':t,'v':ap(v['valeur']),'a':{('S005','naissance'):1330.92,('S005','mort'):1420.07,('S034','naissance'):1354,('S024','naissance'):1351,('S024','mort'):1447.04}[(s,k)],'p':[x for x in (pv(s,r) for r in v['preuves']) if x]})
    return {'el':els,'bd':bd,'mf':[{'q':ap(m['quand']),'t':ap(m['phrase']),'p':[x for x in (pv(s,r) for r in m['preuves']) if x]} for m in V['moments_forts']],'nt':[ap(x) for x in V['non_trouve']]}
OUT={}
for k,s in(('ibnbaz','S005'),('sfawzan','S034'),('rabi','S024')):
    c=CLA[s];d=DOS[s]
    att=s in ATTENTE
    OUT[k]={'niv':None if att else c['niveau'],'nc':0 if att else c['critique_ouverte'],'ph':'' if att else ap(c['ordre']['phrase']) if c.get('ordre') and c['critique_ouverte'] else '','c':[carte(s,*x) for x in CHOIX[s]],
     'hom':[{'n':re.sub(r'\s*\(S\d+\)','',h['nom']),'d':ap(h['difference'])} for h in d['identite']['homonymes']],'non':NC[s],'ou':[FAIT[x] for x in d['couverture']['fait'] if x in FAIT],'pl':PASLU[s],'vie':vie(s)}
js='/* fabriqué par mksavoir.py : preuves, critiques, réponses et vie, recopiées du projet Savants */\nSAV.rabi={fr:"Rabî’ al-Madkhalî",ar:"ربيع المدخلي"};\nconst PRV='+json.dumps(OUT,ensure_ascii=False,separators=(',',':')).replace('</','<\\/')+';\n'
(W/'savoir3-data.js').write_text(js,encoding='utf-8')
print(len(js)//1024,'Ko')
for k,v in OUT.items():print(k,v['niv'],v['nc'],[(c['n'],c['t'],c['by'],c['q'],c['d'],c['k']) for c in v['c']])
