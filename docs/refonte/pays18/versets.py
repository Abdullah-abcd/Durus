import json,re,urllib.request,os,sys
V={'montagne':(78,7,'جبال'),'ciel':(88,18,'سم'),'terre':(88,20,'ارض'),'eau':(56,68,'ماء'),'mer':(45,12,'بحر'),'pluie':(50,9,'ماء'),'nuage':(56,69,'مزن'),'vent':(15,22,'ريح'),
'soleil':(91,1,'شمس'),'lune':(36,39,'قمر'),'etoiles':(37,6,'كواكب'),'plantes':(55,6,'شجر'),'fleurs':(50,7,'زوج'),'palmier':(50,10,'نخل'),'aube':(81,18,'صبح'),'crepuscule':(84,16,'شفق'),'nuit':(92,1,'يل')}
def get(u): return urllib.request.urlopen(urllib.request.Request(u,headers={'User-Agent':'generic-client'}),timeout=60).read()
out={}
for k,(s,a,mot) in V.items():
    d=json.loads(get(f'https://quranenc.com/api/v1/translation/aya/french_rashid/{s}/{a}'))['result']
    d['arabic_text']=json.loads(get(f'https://api.quran.com/api/v4/quran/verses/uthmani?verse_key={s}:{a}'))['verses'][0]['text_uthmani']
    n=json.loads(get(f'https://api.quran.com/api/v4/verses/by_key/{s}:{a}?fields=chapter_id'))
    nom=json.loads(get(f'https://api.quran.com/api/v4/chapters/{s}?language=fr'))['chapter']['name_simple']
    open(f'{k}.mp3','wb').write(get(f'https://everyayah.com/data/Husary_64kbps/{s:03d}{a:03d}.mp3'))
    tr=re.sub(r'^\s*\d+\.\s*','',d['translation']); tr=re.sub(r'\[\d+\]','',tr).strip()
    out[k]={'s':s,'a':a,'nom':nom,'ar':d['arabic_text'],'fr':tr,'mot':mot}
    print(k,s,a,nom,'|',d['arabic_text'],'|',tr)
json.dump(out,open('versets.json','w'),ensure_ascii=False)
