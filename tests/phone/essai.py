#!/usr/bin/env python3
"""Essai automatique sur un telephone Android virtuel. Sans IA, sans token.
Installe l'APK, ouvre l'app dans plusieurs situations, appuie sur les boutons, garde des captures,
et ecrit rapport.json. Code de sortie 1 si l'app plante ou se bloque."""
import json, os, re, subprocess, sys, time
import xml.etree.ElementTree as ET
APK, PKG, OUT = sys.argv[1], sys.argv[2], sys.argv[3]
TAPS = int(os.environ.get("TAPS", "14"))
AVOID = re.compile(r"delete|supprimer|effacer|reset|install|t[ée]l[ée]charger la|partager|share|report|signaler|حذف|^(english|fran[çc]ais|العربية)$", re.I)  # les 3 derniers changeraient la langue de l'app
FIRST = re.compile(r"^(passer|skip|plus tard|later|continuer|continue|suivant|next|commencer|start|ok|تخط|متابعة|التالي|ابدأ)", re.I)
os.makedirs(OUT, exist_ok=True)
TEXTES = set()  # tous les textes de l'app vus a l'ecran depuis la derniere remise a zero
def phrases(dossier):
    """Les textes de l'app dans une langue, lus dans le code. Ceux avec un nombre a completer sont ignores."""
    f = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../app/src/main/res", dossier, "strings.xml")
    L = {n.get("name"): re.sub(r"\\(.)", r"\1", "".join(n.itertext())).strip() for n in ET.parse(f).getroot().iter("string")}
    return {v for v in L.values() if len(v) > 1 and "%" not in v} - COMMUNS
COMMUNS = {"الشيخ"}  # « cheikh », ecrit en arabe a cote des noms dans toutes les langues
LANGUES = {"en": phrases("values"), "fr": phrases("values-fr"), "ar": phrases("values-ar")}
def langue(voulue):
    """Juge la langue de l'ecran : au moins 3 textes propres a la langue voulue, et aucun propre a une autre."""
    propres = {l: v - set().union(*(w for k, w in LANGUES.items() if k != l)) for l, v in LANGUES.items()}
    vus = {l: sorted(TEXTES & v) for l, v in propres.items()}; faux = {l: v[:8] for l, v in vus.items() if v and l != voulue}
    return {"voulue": voulue, "bons": len(vus[voulue]), "exemples": vus[voulue][:5], "faux": faux, "ok": len(vus[voulue]) >= 3 and not faux}

def adb(*a, t=60, raw=False):
    try: r = subprocess.run(["adb", *a], capture_output=True, timeout=t)
    except subprocess.TimeoutExpired: return b"" if raw else ""
    return r.stdout if raw else (r.stdout + r.stderr).decode("utf8", "replace")
def sh(c, t=60): return adb("shell", c, t=t)
def shot(n):
    d = adb("exec-out", "screencap", "-p", raw=True)
    if d[:4] == b"\x89PNG": open(f"{OUT}/{n}.png", "wb").write(d)
def nodes(alerte=True):
    sh("rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml", 30); s = adb("exec-out", "cat", "/sdcard/u.xml")
    i = s.find("<?xml")
    try: root = ET.fromstring(s[i:s.rfind(">") + 1])
    except Exception: return []
    # « Pixel Launcher ne repond pas » cache l'app : appuyer sur Attendre. (Un blocage de Durus reste lu dans logcat.)
    att = [n for n in root.iter("node") if n.get("resource-id") == "android:id/aerr_wait"]
    if att and alerte:
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", att[0].get("bounds"))); sh(f"input tap {(x1 + x2) // 2} {(y1 + y2) // 2}"); time.sleep(3)
        return nodes(False)
    for n in root.iter("node"):
        if n.get("package") == PKG: TEXTES.update(x for x in (n.get("text"), n.get("content-desc")) if x)
    par, L = {c: p for p in root.iter() for c in p}, []
    for n in root.iter("node"):
        if n.get("clickable") != "true" or n.get("package") != PKG: continue
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
        w = " ".join(filter(None, [k.get(a, "") for k in n.iter("node") for a in ("text", "content-desc")]))[:60]
        if x2 > x1 and y2 > y1: L.append((w + (" [champ]" if "EditText" in n.get("class", "") else ""), (x1 + x2) // 2, (y1 + y2) // 2, x2 - x1, y2 - y1))
    return L
def front(): return PKG in sh("dumpsys activity activities | grep -E 'topResumedActivity|mResumedActivity'")
def crash():
    c = adb("logcat", "-d", "-b", "crash"); a = sh("logcat -d | grep 'ANR in " + PKG + "'")
    return (c[-3000:] if PKG in c else "") + (a if "ANR in" in a and "grep" not in a else "")
def start(): sh(f"monkey -p {PKG} -c android.intent.category.LAUNCHER 1"); time.sleep(6)

def scene(name, lang, before, after=(), fresh=True):
    if fresh: sh(f"pm clear {PKG}"); sh(f"pm grant {PKG} android.permission.POST_NOTIFICATIONS")
    adb("logcat", "-b", "all", "-c"); [sh(c) for c in [loc(lang), *before]]; TEXTES.clear(); t0 = time.time(); start()
    while not front() and not crash() and time.time() - t0 < 20: time.sleep(1)  # telephone virtuel lent : on mesure au lieu de deviner
    r = {"scene": name, "ouvert": front(), "secondes_ouverture": round(time.time() - t0, 1), "gestes": [], "petits_boutons": [], "sans_nom": 0}
    shot(f"{name}-00"); seen, sizes = set(), {}
    dens = int(re.findall(r"\d+", sh("wm density"))[-1]) / 160
    for i in range(1, TAPS + 1):
        if not front(): start()
        L = nodes()
        for w, x, y, a, b in L:
            if min(a, b) / dens < 40 and w and w not in r["petits_boutons"]: r["petits_boutons"].append(w)
        r["sans_nom"] = max(r["sans_nom"], sum(1 for n in L if not n[0].strip()))
        todo = [n for n in L if (n[0], n[2] // 60) not in seen and not AVOID.search(n[0])]
        if not todo: sh("input keyevent 4"); time.sleep(1); r["gestes"].append("retour"); continue
        # D'abord les boutons d'accueil, puis ce qui est nouveau ; les longues listes identiques et les champs en dernier.
        todo.sort(key=lambda n: (not FIRST.search(n[0].strip()), n[0].endswith("[champ]"), sizes.get((n[3] // 8, n[4] // 8), 0), -n[2]))
        w, x, y, a, b = todo[0]; sizes[(a // 8, b // 8)] = sizes.get((a // 8, b // 8), 0) + 1; seen.add((w, y // 60)); sh(f"input tap {x} {y}"); time.sleep(2.5)
        if "mInputShown=true" in sh("dumpsys input_method | grep mInputShown"): sh("input keyevent 111"); time.sleep(1)
        r["gestes"].append(w or f"({x},{y})"); shot(f"{name}-{i:02d}")
        if crash(): break
    nodes(); r["langue"] = langue(lang)
    sh("settings put system user_rotation 1"); time.sleep(2); shot(f"{name}-paysage"); sh("settings put system user_rotation 0")
    sh(f"monkey -p {PKG} --throttle 120 --pct-syskeys 0 -s 7 250", 120); time.sleep(2)
    r["plantage"] = crash(); r["touches"] = sum(1 for g in r["gestes"] if g != "retour")
    r["reussi"] = r["ouvert"] and not r["plantage"] and r["touches"] >= 5 and r["langue"]["ok"]  # rien touche = rien prouve
    [sh(c) for c in after]; print(name, "OK" if r["reussi"] else "ECHEC", r["touches"], "touches, langue", r["langue"], flush=True); return r

def coran_hors_ligne():
    """Coran ouvert la premiere fois sans internet : message + Reessayer, puis chargement seul au retour du reseau."""
    def textes():
        sh("rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml", 30)
        return re.findall(r'(?:text|content-desc)="([^"]+)"', adb("exec-out", "cat", "/sdcard/u.xml"))
    def attendre(oui, s):
        fin = time.time() + s
        while time.time() < fin:
            if oui(textes()): return True
            time.sleep(3)
        return False
    def appuyer(mot):
        n = [n for n in nodes() if n[0].strip().startswith(mot)]
        if n: sh(f"input tap {n[0][1]} {n[0][2]}"); time.sleep(2)
        return bool(n)
    sh(f"pm clear {PKG}"); sh(f"pm grant {PKG} android.permission.POST_NOTIFICATIONS")
    adb("logcat", "-b", "all", "-c"); sh(loc("fr")); sh("svc wifi disable"); sh("svc data disable"); time.sleep(3); start()
    if "mInputShown=true" in sh("dumpsys input_method | grep mInputShown"): sh("input keyevent 111"); time.sleep(1)
    r = {"scene": "coran-hors-ligne", "ouvert": front()}
    r["onglet"] = appuyer("Passer") and appuyer("Coran")
    r["message"] = attendre(lambda t: "Réessayer" in t, 30); shot("coran-hors-ligne-00")
    appuyer("Réessayer"); r["apres_reessayer"] = attendre(lambda t: "Réessayer" in t, 30)
    sh("svc wifi enable"); sh("svc data enable")
    # Plus de message et des recitateurs (boutons en plus des 5 onglets), sans rien toucher.
    r["chargement_auto"] = attendre(lambda t: "Réessayer" not in t and len(nodes()) > 7, 180); shot("coran-hors-ligne-01")
    # Donnees enregistrees : affichees sans internet.
    sh("svc wifi disable"); sh("svc data disable"); sh(f"am force-stop {PKG}"); start()
    r["enregistre"] = appuyer("Coran") and attendre(lambda t: "Réessayer" not in t, 15) and len(nodes()) > 7; shot("coran-hors-ligne-02")
    # Une sourate qui ne peut pas partir (pas d'internet) : l'app doit tenter de nous le signaler seule.
    onglets = ("Accueil", "Pour toi", "Shorts", "Coran", "Ma liste")
    faces = [n for n in nodes() if n[0].strip() and not n[0].endswith("[champ]") and not n[0].strip().startswith(onglets)]
    if faces: sh(f"input tap {faces[0][1]} {faces[0][2]}"); time.sleep(3)
    r["sourate"] = appuyer("1 "); fin = time.time() + 60
    while r["sourate"] and time.time() < fin and not re.search(r"signalement diag: (surah not found|playback failed)", sh("logcat -d -s Durus:I")): time.sleep(3)
    r["signale"] = bool(re.search(r"signalement diag: (surah not found|playback failed)", sh("logcat -d -s Durus:I"))); shot("coran-hors-ligne-03")
    sh("svc wifi enable"); sh("svc data enable")
    r["plantage"] = crash()
    r["reussi"] = all(r[k] for k in ("ouvert", "onglet", "message", "apres_reessayer", "chargement_auto", "enregistre", "sourate", "signale")) and not r["plantage"]
    print(r["scene"], "OK" if r["reussi"] else "ECHEC", r, flush=True); return r

def temoin_langue():
    """Controle du juge : app en anglais, il doit refuser le francais et accepter l'anglais."""
    sh(f"pm clear {PKG}"); sh(f"pm grant {PKG} android.permission.POST_NOTIFICATIONS"); sh(loc("en")); TEXTES.clear(); start()
    for _ in range(3): nodes(); time.sleep(2)
    n = [n for n in nodes() if n[0].strip().startswith("Skip")]
    if n: sh(f"input tap {n[0][1]} {n[0][2]}"); time.sleep(5); nodes()
    r = {"scene": "temoin-langue", "francais": langue("fr"), "anglais": langue("en")}
    r["reussi"] = not r["francais"]["ok"] and r["anglais"]["ok"]; shot("temoin-langue"); print(r["scene"], "OK" if r["reussi"] else "ECHEC", r, flush=True); return r

print(adb("install", "-r", "-g", APK, t=180).strip()[-200:])
sh("settings put system accelerometer_rotation 0")
sh("settings put global hide_error_dialogs 1")
loc = lambda l: f"cmd locale set-app-locales {PKG} --locales {l}"
R = [temoin_langue(),
     scene("francais", "fr", []),
     scene("arabe-sombre", "ar", ["cmd uimode night yes"], ["cmd uimode night no"]),
     scene("grand-texte", "en", ["settings put system font_scale 1.5"], ["settings put system font_scale 1.0"]),
     scene("sans-internet", "fr", ["svc wifi disable", "svc data disable"], ["svc wifi enable", "svc data enable"]),
     scene("petit-ecran", "fr", ["wm size 720x1280", "wm density 320"], ["wm size reset", "wm density reset"]),
     coran_hors_ligne()]
json.dump({"reussi": all(r["reussi"] for r in R), "scenes": R}, open(f"{OUT}/rapport.json", "w"), ensure_ascii=False, indent=1)
sys.exit(0 if all(r["reussi"] for r in R) else 1)
