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
    return int.from_bytes(d[16:20], "big") > int.from_bytes(d[20:24], "big")  # couche ?
def nodes(encore=3):
    # L'ancien fichier est efface : une lecture ratee ne doit pas faire appuyer sur un ecran deja quitte.
    sh("rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml", 30); s = adb("exec-out", "cat", "/sdcard/u.xml")
    m = re.search(r'resource-id="android:id/aerr_wait"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', s)
    if m and encore and not crash():
        # « Pixel Launcher ne repond pas » : le telephone virtuel cache l'app. « Attendre », puis relire. (Durus bloquee : crash() le dit.)
        x1, y1, x2, y2 = map(int, m.groups()); sh(f"input tap {(x1 + x2) // 2} {(y1 + y2) // 2}"); time.sleep(2); return nodes(encore - 1)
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
def strict(name):
    """Acces au disque ou au reseau sur le fil de l'ecran (build -Pstrict=true) : comptes, pas encore bloquants."""
    L = [l for l in adb("logcat", "-d", "-s", "StrictMode").splitlines() if "StrictMode" in l]
    if L: open(f"{OUT}/{name}-strictmode.log", "w").write("\n".join(L)[-200000:])
    return sum("policy violation" in l for l in L)
def calme():
    """Apres un effacement, un changement de reseau ou de taille, Android a du retard (24/12 : l'app lancee 19 s trop tard).
    On attend qu'il ait fini SES annonces ; le temps laisse a l'app ne change pas."""
    sh("timeout 60 am wait-for-broadcast-idle", 70)
def clavier():
    if "mInputShown=true" in sh("dumpsys input_method | grep mInputShown"): sh("input keyevent 111"); time.sleep(1)
def start(): sh(f"monkey -p {PKG} -c android.intent.category.LAUNCHER 1"); time.sleep(6)

def scene(name, lang, before, after=(), fresh=True):
    if fresh: sh(f"pm clear {PKG}"); sh(f"pm grant {PKG} android.permission.POST_NOTIFICATIONS")
    adb("logcat", "-b", "all", "-c"); [sh(c) for c in [loc(lang), *before]]; calme(); TEXTES.clear(); t0 = time.time(); start()
    while not front() and not crash() and time.time() - t0 < 20: time.sleep(1)  # telephone virtuel lent : on mesure au lieu de deviner
    r = {"scene": name, "ouvert": front(), "secondes_ouverture": round(time.time() - t0, 1), "gestes": [], "petits_boutons": [], "sans_nom": 0}
    if not r["ouvert"]: open(f"{OUT}/{name}-demarrage.log", "w").write(adb("logcat", "-d", "-v", "time", "-s", "ActivityTaskManager", "ActivityManager", "Zygote")[-200000:])
    shot(f"{name}-00"); clavier(); seen, sizes = set(), {}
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
        clavier(); r["gestes"].append(w or f"({x},{y})"); shot(f"{name}-{i:02d}")
        if crash(): break
    nodes(); r["langue"] = langue(lang)
    # Les captures du 24/12 etaient toutes debout avec le reglage seul : on le demande aussi au gestionnaire de fenetres.
    sh("settings put system user_rotation 1; wm user-rotation lock 1"); time.sleep(4)
    r["paysage"] = shot(f"{name}-paysage"); sh("settings put system user_rotation 0; wm user-rotation lock 0"); time.sleep(2)
    sh(f"monkey -p {PKG} --throttle 120 --pct-syskeys 0 -s 7 250", 120); time.sleep(2)
    r["plantage"] = crash(); r["touches"] = sum(1 for g in r["gestes"] if g != "retour")
    r["reussi"] = r["ouvert"] and not r["plantage"] and r["touches"] >= 5 and r["langue"]["ok"]  # rien touche = rien prouve
    r["strictmode"] = strict(name)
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
    adb("logcat", "-b", "all", "-c"); sh(loc("fr")); sh("svc wifi disable"); sh("svc data disable"); time.sleep(3); calme(); start()
    clavier()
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

def lecteur():
    """Lecteur (lot B7, essais P1 a P5) : ecran eteint, avion, app tuee, petite fenetre, theme change.
    YouTube refuse souvent les serveurs de GitHub : si rien ne joue, la scene dit « non verifie » et ne juge que les plantages."""
    LECON = "https://youtu.be/mo7TSY0ySdM"
    def etat():
        """(joue ?, pause ?, place en ms, titre) de Durus, vu par Android."""
        b = sh("dumpsys media_session").split("package=" + PKG)
        b = b[1][:3000] if len(b) > 1 else ""
        s, p = re.search(r"state=(?:[A-Z_]+\()?(\d+)", b), re.search(r"position=(-?\d+)", b)
        t = re.search(r"description=([^\n]*)", b)
        return s is not None and s[1] == "3", s is not None and s[1] == "2", int(p[1]) if p else 0, t[1].strip() if t else ""
    def attendre(oui, s):
        fin = time.time() + s
        while time.time() < fin:
            if oui(etat()): return True
            time.sleep(2)
        return False
    def reseau(oui): [sh(f"svc {x} {'enable' if oui else 'disable'}") for x in ("wifi", "data")]
    def touche(k): sh(f"cmd media_session dispatch {k}"); time.sleep(3)
    joue = lambda e: e[0]
    sh(f"pm clear {PKG}"); sh(f"pm grant {PKG} android.permission.POST_NOTIFICATIONS")
    adb("logcat", "-b", "all", "-c"); sh(loc("fr")); start()
    clavier()
    n = [n for n in nodes() if n[0].strip().startswith("Passer")]
    if n: sh(f"input tap {n[0][1]} {n[0][2]}"); time.sleep(3)
    r = {"scene": "lecteur", "ouvert": front()}
    sh(f"am start -a android.intent.action.VIEW -d {LECON} -p {PKG}")
    r["youtube"] = attendre(joue, 90); shot("lecteur-00"); juge = ["ouvert"]
    if r["youtube"]:
        # Theme change en pause : le lien ne doit pas etre rejoue.
        touche("pause"); sh("cmd uimode night yes"); time.sleep(6)
        r["theme_reste_en_pause"] = etat()[1]; sh("cmd uimode night no"); time.sleep(4); touche("play")
        r["reprend"] = attendre(joue, 20)
        # P4 : bouton Accueil pendant la video.
        sh("input keyevent 3"); time.sleep(4); shot("lecteur-petite-fenetre")
        r["petite_fenetre"] = "pinned" in sh(f"dumpsys activity activities | grep -B3 -A3 {PKG}"); r["petite_fenetre_joue"] = etat()[0]
        sh(f"am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -p {PKG}"); time.sleep(4)
        # P2 : avion pendant 40 s, puis reseau, sans rien toucher.
        reseau(False); time.sleep(40); shot("lecteur-avion"); reseau(True)
        r["avion_repart_seul"] = attendre(joue, 60)
        # P1 : ecran eteint, fin de la lecon, la suivante part seule.
        sh("input keyevent 223"); time.sleep(3); avant = etat()[3]
        r["ecran_eteint_joue"] = etat()[0]
        for _ in range(60):
            sh("for i in 1 2 3 4 5 6; do cmd media_session dispatch fast-forward; done"); time.sleep(1)
            if etat()[3] != avant: break
        r["suivante_ecran_eteint"] = attendre(lambda e: e[0] and e[3] != avant, 60)
        sh("input keyevent 224"); sh("wm dismiss-keyguard"); time.sleep(2); shot("lecteur-suivante")
        # P3 : en pause et derriere, Android ferme l'app ; a la reouverture rien ne part seul, puis Lecture reprend.
        touche("pause"); sh("input keyevent 3"); time.sleep(4)
        pid = sh(f"pidof {PKG}").strip(); sh(f"am kill {PKG}"); time.sleep(3)
        r["app_tuee"] = sh(f"pidof {PKG}").strip() != pid  # Non juge : Android peut garder un service.
        start(); r["rien_ne_part_seul"] = not etat()[0]; shot("lecteur-apres-fermeture")
        juge += ["theme_reste_en_pause", "reprend", "petite_fenetre", "petite_fenetre_joue", "avion_repart_seul", "ecran_eteint_joue", "suivante_ecran_eteint", "rien_ne_part_seul"]
    reseau(True); sh("cmd uimode night no")
    r["plantage"] = crash(); r["reussi"] = all(r[k] for k in juge) and not r["plantage"]
    print("lecteur", ("OK" if r["youtube"] else "NON VERIFIE (YouTube refuse ce serveur)") if r["reussi"] else "ECHEC", r, flush=True); return r

def temoin_langue():
    """Controle du juge : app en anglais, il doit refuser le francais et accepter l'anglais."""
    sh(f"pm clear {PKG}"); sh(f"pm grant {PKG} android.permission.POST_NOTIFICATIONS"); sh(loc("en")); TEXTES.clear(); start()
    for _ in range(3): nodes(); time.sleep(2)
    n = [n for n in nodes() if n[0].strip().startswith("Skip")]
    if n: sh(f"input tap {n[0][1]} {n[0][2]}"); time.sleep(5); nodes()
    r = {"scene": "temoin-langue", "francais": langue("fr"), "anglais": langue("en")}
    r["reussi"] = not r["francais"]["ok"] and r["anglais"]["ok"]; shot("temoin-langue"); print(r["scene"], "OK" if r["reussi"] else "ECHEC", r, flush=True); return r

print(adb("install", "-r", "-g", APK, t=180).strip()[-200:])
# « Pixel Launcher ne repond pas » cachait toutes les captures : aucune fenetre de panne ; celles de Durus se lisent dans le journal.
sh("settings put system accelerometer_rotation 0; settings put global hide_error_dialogs 1")
loc = lambda l: f"cmd locale set-app-locales {PKG} --locales {l}"
R = [temoin_langue(),
     scene("francais", "fr", []),
     scene("arabe-sombre", "ar", ["cmd uimode night yes"], ["cmd uimode night no"]),
     scene("grand-texte", "en", ["settings put system font_scale 1.5"], ["settings put system font_scale 1.0"]),
     scene("sans-internet", "fr", ["svc wifi disable", "svc data disable"], ["svc wifi enable", "svc data enable"]),
     scene("petit-ecran", "fr", ["wm size 720x1280", "wm density 320"], ["wm size reset", "wm density reset"]),
     coran_hors_ligne(),
     lecteur()]
json.dump({"reussi": all(r["reussi"] for r in R), "scenes": R}, open(f"{OUT}/rapport.json", "w"), ensure_ascii=False, indent=1)
sys.exit(0 if all(r["reussi"] for r in R) else 1)
