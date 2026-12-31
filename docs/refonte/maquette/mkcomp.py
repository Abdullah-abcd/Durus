"""Ajoute les 6 compilations réelles : SEG/CMP dans comp.js et leurs images dans img.js. Usage : mkcomp.py <compilations-app.json> <dossier hqdefault> <img.js> <comp.js>"""
import sys,json,io,base64,re
from PIL import Image
src,D,img,out=sys.argv[1:5]
S={"Cheikh Ibn Bāz":"ibnbaz","Cheikh Ibn ʿUthaymīn":"uthaymin","Cheikh Muḥammad ibn Ṣāliḥ al-ʿUthaymīn":"uthaymin","Cheikh ʿAbd Allāh al-Fawzān":"afawzan","Cheikh ʿAbd al-Karīm al-Khuḍayr":"khudayr","Cheikh ʿAbd al-Razzāq al-Badr":"badr","Cheikh ʿAbd al-Salām al-Shuwayʿir":"shuwayir","Cheikh Ṣāliḥ al-Fawzān":"sfawzan","Cheikh Ṣāliḥ al-Luḥaydān":"luhaydan","Cheikh Ṣāliḥ al-ʿUṣaymī":"usaymi","Cheikh Ṣāliḥ Āl al-Shaykh":"alshaykh"}
M={"ARABIC":"arabe","PRAYER":"fiqh","FASTING":"fiqh"}
C=[];G=[];Y={}
for it in json.load(open(src))["items"]:
    cid=it["id"].replace("-","");q=[]
    for n,s in enumerate(it["segments"],1):
        k=f"{cid}x{n}";q.append(k);l=s["label_fr"]
        l=re.sub(r"[ʿʾ]","’",l).replace("Furū","Fourou")
        G.append(dict(id=k,s=S[s["scholar"]],m=M[it["subject"]],d=s["e"]-s["s"],c="T",st=0,x=cid,y=s["v"],t=s["s"],fr=re.sub(r"[^\W\d_]",lambda m:m.group().upper(),l,count=1),ar=it["title_ar"]));Y[s["v"]]=1
    C.append(dict(id=cid,m=M[it["subject"]],fr=it["title_fr"],ar=it["title_ar"],kw=it["keywords"],q=q))
open(out,"w").write("/* Fabriqué par mkcomp.py depuis compilations-app.json (6 groupes validés par le propriétaire). Ne pas modifier à la main. */\nconst CMP="+json.dumps(C,ensure_ascii=False)+";\nconst SEG=[\n"+",\n".join(json.dumps(g,ensure_ascii=False) for g in G)+"\n];\n")
t=open(img).read();o=json.loads(t[len("const IMG="):].rstrip().rstrip(";"));o.pop("v25",None);n=0
for y in Y:
    im=Image.open(f"{D}/{y}.jpg").convert("RGB").crop((0,45,480,315)).resize((384,216),Image.LANCZOS)
    b=io.BytesIO();im.save(b,"JPEG",quality=62,optimize=True,progressive=True);n+=len(b.getvalue());o[y]=["data:image/jpeg;base64,"+base64.b64encode(b.getvalue()).decode()]
open(img,"w").write("const IMG="+json.dumps(o,separators=(",",":"))+";\n");print(len(C),len(G),len(Y),n//1024,"Ko")
