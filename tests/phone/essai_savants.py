#!/usr/bin/env python3
"""Essai de la liste des savants EMBARQUEE : l'APK est compile avec un depot inexistant, la liste de main n'est donc
jamais telechargee. Choix des savants au 1er lancement, onglet Savants, recherche, fiche, arabe sombre, grand texte,
petit ecran, rotation, reouverture. Ecrit savants.json et savants-*.png. Usage : essai_savants.py APK PAQUET DOSSIER"""
import json, os, re, subprocess, sys, time
import xml.etree.ElementTree as ET
APK, PKG, OUT = sys.argv[1:4]
os.makedirs(OUT, exist_ok=True)
L = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../data/whitelist.json")))["channels"]
RETIRES = ["الطريفي", "الحويني", "العريفي", "الددو", "tarifi", "tarîfî", "houwayn", "huwayn", "arifi", "dadaw", "dedew"]
R = {"liste_embarquee": {"chaines": len(L), "savants_avec_chaine_dediee": len({c["dedicated_to"] for c in L if c.get("dedicated_to")})}, "etapes": {}}
def adb(*a, t=60, raw=False):
    try: r = subprocess.run(["adb", *a], capture_output=True, timeout=t)
    except subprocess.TimeoutExpired: return b"" if raw else ""
    return r.stdout if raw else (r.stdout + r.stderr).decode("utf8", "replace")
def sh(c, t=60): return adb("shell", c, t=t)
def photo(n):
    d = adb("exec-out", "screencap", "-p", raw=True)
    if d[:4] == b"\x89PNG": open(f"{OUT}/savants-{n}.png", "wb").write(d)
def noeuds():
    sh("rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml", 30); s = adb("exec-out", "cat", "/sdcard/u.xml")
    try: root = ET.fromstring(s[s.find("<?xml"):s.rfind(">") + 1])
    except Exception: return []
    att = [n for n in root.iter("node") if n.get("resource-id") == "android:id/aerr_wait"]
    L = []
    for n in att or root.iter("node"):
        t = n.get("text") or n.get("content-desc")
        if t:
            x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds"))); L.append((t, (x1 + x2) // 2, (y1 + y2) // 2, n.get("class", "")))
    if att: sh(f"input tap {L[0][1]} {L[0][2]}"); time.sleep(3); return noeuds()
    return L
def textes(): return [n[0] for n in noeuds()]
def appuyer(motif, s=20):
    fin = time.time() + s
    while True:
        n = [n for n in noeuds() if re.search(motif, n[0])]
        if n: sh(f"input tap {n[-1][1]} {n[-1][2]}"); time.sleep(2.5); return n[-1]
        if time.time() > fin: return None
        time.sleep(2)
def taille():
    w, h = map(int, re.findall(r"(\d+)x(\d+)", sh("wm size"))[-1]); return w, h
def glisser(n=1):
    w, h = taille()
    for _ in range(n): sh(f"input swipe {w // 2} {h * 3 // 4} {w // 2} {h // 3} 400"); time.sleep(1.2)
def clavier():
    if "mInputShown=true" in sh("dumpsys input_method | grep mInputShown"): sh("input keyevent 111"); time.sleep(1)
def lancer(s=8): sh(f"monkey -p {PKG} -c android.intent.category.LAUNCHER 1"); time.sleep(s)
def retires(t): return [x for x in t if any(w in x.lower() for w in RETIRES)]
def etape(nom, ok, m=None):
    R["etapes"][nom] = {"ok": bool(ok), "mesure": m}; photo(f"{len(R['etapes']):02d}-{nom}"); print("OK   " if ok else "ECHEC", nom, m, flush=True)
def ouvrir_savants(titre):
    """Ecran Savants : il n'a pas d'onglet, on y va par « Voir plus » a cote du titre sur l'Accueil."""
    fin = time.time() + 60
    while time.time() < fin:
        L = noeuds()
        t = [n for n in L if re.search(titre, n[0])]
        v = [n for n in L if re.search(r"^(Voir plus|See more|عرض المزيد)$", n[0]) and t and abs(n[2] - t[0][2]) < 60]
        if v: sh(f"input tap {v[0][1]} {v[0][2]}"); time.sleep(4); return True
        time.sleep(3)
    return False
def chercher(mot, nom):
    """Onglet Savants : tape un nom, rend les textes affiches."""
    if not appuyer(r"^(Chercher un savant|Search a scholar)$"): return []
    sh(f"input text {mot}"); time.sleep(2); clavier(); t = textes(); photo(nom); return t
def effacer(): appuyer(r"^(Effacer|Clear|مسح)", 5); clavier()

print(adb("install", "-r", "-g", APK, t=180).strip()[-200:])
sh("settings put system accelerometer_rotation 0; settings put global hide_error_dialogs 1")
root = adb("root"); time.sleep(5); adb("wait-for-device")
sh(f"pm clear {PKG}; pm grant {PKG} android.permission.POST_NOTIFICATIONS; cmd locale set-app-locales {PKG} --locales fr")
adb("logcat", "-b", "all", "-c"); lancer(10); clavier()

# 1. Premier lancement : grille des savants, tiree de la seule liste embarquee. On la fait defiler jusqu'en bas.
vus, avant = [], None; photo("00-premier-lancement")
for i in range(45):
    t = textes()
    if t == avant: break
    avant = t; vus += [x for x in t if x not in vus]
    if i in (1, 4): photo(f"00-grille-{i}")
    glisser()
photo("00-grille-bas")
R["grille"] = vus
etape("grille-premier-lancement", len(vus) > 30 and not retires(vus), {"textes": len(vus), "retires": retires(vus)})

# 2. Onglet Savants (les rangees viennent des videos : on attend la fin de l'actualisation).
appuyer(r"^(Passer|Skip)$"); time.sleep(5)
appuyer(r"^(OK|Fermer|Plus tard|Compris)$", 4)
time.sleep(60); onglet = ouvrir_savants(r"^Savants$"); time.sleep(30)
t = textes(); etape("onglet-savants", onglet and any("chaîne" in x for x in t), t[:30])
tout = []
for _ in range(6): tout += [x for x in textes() if x not in tout]; glisser()
R["onglet"] = tout; etape("onglet-sans-retires", not retires(tout), retires(tout))
for mot, nom in (("Tarifi", "recherche-retire-tarifi"), ("Houwayn", "recherche-retire-houwayni")):
    t = chercher(mot, nom); etape(nom, t and not any("chaîne" in x for x in t), t[:10]); effacer()

# 3. Fiche d'un savant.
t = chercher("Baz", "recherche-baz"); etape("recherche-baz", any("chaîne" in x for x in t), t[:14])
n = [n for n in noeuds() if re.search(r"chaînes?$", n[0])]
if n: sh(f"input tap {n[0][1] - 100} {n[0][2]}"); time.sleep(20)
t = textes(); etape("page-savant", any("biographie" in x for x in t) or any("chaîne" in x.lower() for x in t), t[:25])
if appuyer(r"^Voir sa biographie$"):
    t = textes(); etape("fiche-savant", "Chaînes" in t or any("Biographie bientôt" in x for x in t), t[:25])
    sh("settings put system user_rotation 1"); time.sleep(3); t = textes(); etape("fiche-rotation", any("Biographie" in x or "Chaînes" in x for x in t), t[:20])
    sh("settings put system user_rotation 0"); time.sleep(3)
    sh("input keyevent 4"); time.sleep(2); etape("retour-ferme-fiche", "Chaînes" not in textes(), textes()[:8])
else: etape("fiche-savant", False, textes()[:25])

# 4. Fermeture puis reouverture, dans les autres situations.
def situation(nom, lang, onglet, avant, apres):
    sh(f"am force-stop {PKG}"); sh(f"cmd locale set-app-locales {PKG} --locales {lang}"); [sh(c) for c in avant]; lancer(10)
    ok = ouvrir_savants(onglet); t = textes(); etape(f"{nom}-onglet", ok and not retires(t), t[:25])
    n = [n for n in noeuds() if re.search(r"(channels|chaînes|قنوات)$", n[0])]
    if n:
        w, _ = taille(); sh(f"input tap {w // 2} {n[0][2]}"); time.sleep(15); t = textes(); etape(f"{nom}-page", t and not retires(t), t[:25])
        if appuyer(r"^(Voir sa biographie|See his biography|سيرته)$"): t = textes(); etape(f"{nom}-fiche", not retires(t), t[:25])
    [sh(c) for c in apres]
situation("arabe-sombre", "ar", r"^العلماء$", ["cmd uimode night yes"], ["cmd uimode night no"])
situation("grand-texte", "en", r"^Scholars$", ["settings put system font_scale 1.5"], ["settings put system font_scale 1.0"])
situation("petit-ecran", "fr", r"^Savants$", ["wm size 720x1280", "wm density 320"], ["wm size reset", "wm density reset"])
situation("sans-internet", "fr", r"^Savants$", ["svc wifi disable", "svc data disable"], ["svc wifi enable", "svc data enable"])

# Preuve que la liste de main n'a pas remplace la liste embarquee.
f = sh(f"ls /data/data/{PKG}/files/")
R["fichiers_app"] = f; etape("liste-embarquee-seule", "Permission denied" not in f and "whitelist.json" not in f and f.strip(), {"root": root.strip(), "files": f.split()})
c = adb("logcat", "-d", "-b", "crash"); R["plantage"] = c[-3000:] if PKG in c else ""
R["reussi"] = all(e["ok"] for e in R["etapes"].values()) and not R["plantage"]
json.dump(R, open(f"{OUT}/savants.json", "w"), ensure_ascii=False, indent=1)
