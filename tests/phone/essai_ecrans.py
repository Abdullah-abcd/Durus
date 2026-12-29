#!/usr/bin/env python3
"""Essai des demandes d'Abdullah du 23/12/2026 sur le telephone virtuel, avec le faux YouTube :
petite fenetre, Shorts qui ne defilent pas seuls, recherche dans le Coran, listes completes avec recherche, niveaux.
L'app est remplie d'avance (200 shorts, 40 lecons vues, 12 commencees, favoris) en ecrivant dans sa base.
PARTIE=shorts, fenetre+listes... : seulement ces parties. TEMOIN=1 (avec PARTIE=shorts) : sur l'ancienne version. Code 0 seulement si les Shorts s'ouvrent, puis defilent seuls au retour.
Usage : essai_ecrans.py APK PAQUET DOSSIER. Code de sortie 1 si une etape echoue."""
import json, os, re, sqlite3, struct, subprocess, sys, time
import xml.etree.ElementTree as ET
from faux_youtube import Serveur, lire_seconde
APK, PKG, OUT = sys.argv[1:4]
TEMOIN, PARTIE = os.environ.get("TEMOIN") == "1", os.environ.get("PARTIE", "")
ACT, BASE = f"{PKG}/com.durus.app.ui.MainActivity", f"/data/data/{PKG}/databases"
CHAINES = ["UC09AgCx5QN47QDiuMc75enw", "UCQzFG9kQmPyIFQkFjz25lrw", "UCUbM_res4CmdHobsbNfCAoA"]
os.makedirs(OUT, exist_ok=True)
R = {"etapes": {}, "mesures": {}}

def adb(*a, t=60, raw=False):
    try: r = subprocess.run(["adb", *a], capture_output=True, timeout=t)
    except subprocess.TimeoutExpired: return b"" if raw else ""
    return r.stdout if raw else (r.stdout + r.stderr).decode("utf8", "replace")
def sh(c, t=60): return adb("shell", c, t=t)
def photo(n):
    d = adb("exec-out", "screencap", "-p", raw=True)
    if d[:4] == b"\x89PNG": open(f"{OUT}/ecrans-{n}.png", "wb").write(d)
def seconde(zone=None):
    """Seconde lue dans l'image : tout l'ecran, ou seulement la petite fenetre (x1, y1, x2, y2)."""
    d = adb("exec-out", "screencap", raw=True)
    if len(d) < 16: return None
    w, h = struct.unpack("<II", d[:8]); o = len(d) - w * h * 4
    if o < 0: return None
    x1, y1, x2, y2 = zone or (0, 0, w, h)
    x1, y1, x2, y2 = max(x1, 0), max(y1, 0), min(x2, w), min(y2, h)
    return lire_seconde(lambda x, y: tuple(d[o + ((y1 + y) * w + x1 + x) * 4:][:3]), x2 - x1, y2 - y1)
def noeuds():
    sh("rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml", 30); s = adb("exec-out", "cat", "/sdcard/u.xml")
    try: root = ET.fromstring(s[s.find("<?xml"):s.rfind(">") + 1])
    except Exception: return []
    L = []
    for n in root.iter("node"):
        t = n.get("text") or n.get("content-desc")
        if t: x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", n.get("bounds"))); L.append((t, (x1 + x2) // 2, (y1 + y2) // 2, n.get("class", "")))
    att = [n for n in L if n[0] in ("Wait", "Attendre")]  # « Pixel Launcher ne repond pas » (telephone virtuel lent)
    if att: sh(f"input tap {att[0][1]} {att[0][2]}"); time.sleep(3); return noeuds()
    return L
def textes(): return [n[0] for n in noeuds()]
def attendre(f, s, pas=1):
    fin = time.time() + s
    while time.time() < fin:
        x = f()
        if x: return x
        time.sleep(pas)
    return None
def trouver(motif): return [n for n in noeuds() if re.search(motif, n[0])]
def toucher(n, pause=2.5): sh(f"input tap {n[1]} {n[2]}"); time.sleep(pause)
def appuyer(motif, s=15):
    n = attendre(lambda: trouver(motif), s)
    if n: toucher(n[-1])
    return n[-1] if n else None
W, H = 1080, 2400
def glisser(y1=.75, y2=.33, ms=400): sh(f"input swipe {W // 2} {int(H * y1)} {W // 2} {int(H * y2)} {ms}"); time.sleep(1.2)
def chercher_en_bas(motif, n=25, haut=.12, bas=.82):
    """Fait defiler jusqu'a voir ce texte, assez loin des bords pour etre photographie."""
    for _ in range(n):
        v = [x for x in trouver(motif) if H * haut < x[2] < H * bas]
        if v: return v[0]
        glisser(.7, .4)
    return None
def voir_plus(titre):
    """Appuie sur « Voir plus » a cote de ce titre."""
    t = chercher_en_bas(titre)
    if not t: return False
    v = [n for n in noeuds() if n[0] == "Voir plus" and abs(n[2] - t[2]) < 70]
    if v: toucher(v[0], 3)
    return bool(v)
def ecrire(mot):
    champ = next((n for n in noeuds() if "EditText" in n[3]), None)
    if not champ:
        d = attendre(lambda: trouver(r"^(Rechercher dans cette liste|Récitateur ou sourate|Sourate : nom ou numéro)$"), 8)
        if not d: return False
        toucher(d[0], 1)
    else: toucher(champ, 1)
    sh("input text " + mot.replace(" ", "%s")); time.sleep(2)
    if "mInputShown=true" in sh("dumpsys input_method | grep mInputShown"): sh("input keyevent 111"); time.sleep(1)
    return True
def onglet(nom):
    b = [n for n in noeuds() if n[0] == nom and n[2] > H * .85]
    if b: toucher(b[-1], 3)
    return bool(b)
def retour(): sh("input keyevent 4"); time.sleep(2)
def lecteur():
    """(etat, position) d'apres Android. 3 = lecture, 2 = pause."""
    d = sh("dumpsys media_session; cat /proc/uptime"); up = re.findall(r"^([\d.]+) [\d.]+\s*$", d, re.M)
    for bloc in re.split(r"\n(?=\s+\S.*\(userId=)", d):
        m = f"package={PKG}" in bloc and re.search(r"state=PlaybackState \{state=(?:[A-Z_]+\()?(\d+)\)?, position=(-?\d+).*?speed=([\d.]+), updated=(\d+)", bloc)
        if m:
            e, pos, v, maj = int(m[1]), int(m[2]) / 1000, float(m[3]), int(m[4]) / 1000
            return e, round(pos + ((float(up[-1]) - maj) * v if e == 3 and up else 0), 1)
    return None, None
def fenetre():
    """Place de la petite fenetre a l'ecran, ou None."""
    for l in sh("dumpsys activity activities").splitlines():
        if "mWindowingMode=pinned" in l:
            m = re.search(r"mBounds=Rect\((-?\d+), (-?\d+) - (-?\d+), (-?\d+)\)", l)
            if m: return tuple(map(int, m.groups()))
    return None
def crash():
    c = adb("logcat", "-d", "-b", "crash"); a = sh(f"logcat -d -s ActivityManager:E | grep 'ANR in {PKG}'")
    return (c[-3000:] if PKG in c else "") + (a if "ANR in" in a else "")
def etape(nom, ok, mesure=None):
    R["etapes"][nom] = bool(ok); R["mesures"][nom] = mesure
    photo(f"{len(R['etapes']):02d}-{nom}"); print("OK   " if ok else "ECHEC", nom, mesure, flush=True); return ok

def ouvrir_video(n):
    sh(f"am start -W -n {ACT} -a android.intent.action.VIEW -d 'https://www.youtube.com/watch?v=ESSAI{n:06d}'")
    return attendre(lambda: lecteur()[0] == 3 and (seconde() or 0) >= 1, 60)
def quitter(): sh("input keyevent 3"); time.sleep(4)
def rouvrir(): sh(f"monkey -p {PKG} -c android.intent.category.LAUNCHER 1"); time.sleep(4)
def avance_fenetre(duree=8):
    z = fenetre()
    if not z: return False, "pas de petite fenetre"
    t0, a, p0 = time.time(), seconde(z), lecteur(); time.sleep(duree)
    dt, b, p1 = time.time() - t0, seconde(fenetre()), lecteur()
    return None not in (a, b) and p0[0] == p1[0] == 3 and dt * .5 <= b - a <= dt * 1.5 + 2, {"place": z, "image": [a, b], "android": [p0, p1]}

def remplir():
    """200 shorts, 40 lecons vues (12 commencees, 1 serie), 8 aimees, 9 a regarder plus tard."""
    # App desactivee pendant l'ecriture : Android la relancait parfois tout seul, avec l'ancienne base encore ouverte.
    sh(f"am force-stop {PKG}; pm disable {PKG}"); time.sleep(2); d = "/tmp/durus-db"; subprocess.run(["rm", "-rf", d]); os.makedirs(d)
    for f in ("durus.db", "durus.db-wal"): adb("pull", f"{BASE}/{f}", d)
    c = sqlite3.connect(f"{d}/durus.db"); maintenant = int(time.time() * 1000)
    lecon = lambda i: "Les conditions de la prière" if i == 35 else f"Leçon de science numéro {i}"
    vid = lambda i: f"ESSAI{i:06d}"
    # Seulement nos shorts : les vrais, que l'app va chercher sur YouTube, ne sont ni gardes ni redemandes (12 h).
    c.execute("DELETE FROM videos WHERE short = 1")
    connues = {x["channel_id"] for x in json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../data/whitelist.json")))["channels"]}
    connues |= {x[0] for x in c.execute("SELECT id FROM channels WHERE id IS NOT NULL")}
    c.executemany("INSERT OR REPLACE INTO kv VALUES (?,?)", [(f"shorts:{x}", str(maintenant)) for x in connues])
    for i in range(1, 201):
        c.execute("INSERT OR REPLACE INTO videos (id,title,channel_id,channel_name,published,duration,short) VALUES (?,?,?,?,?,?,1)",
                  (vid(1000 + i), f"Petit rappel {i}", CHAINES[i % 3], "Essai", maintenant - i * 3600_000, 50))
    def contexte(cle, titre, items, idx, fini, age):
        js = json.dumps([{"v": v, "t": t, "c": "Cheikh Essai", "d": 400, "ci": CHAINES[0], "p": 0} for v, t in items])
        c.execute('INSERT OR REPLACE INTO contexts (key,title,items,idx,position,duration,updated,finished) VALUES (?,?,?,?,?,?,?,?)',
                  (cle, titre, js, idx, 400_000 if fini else 120_000, 400_000, maintenant - age * 3600_000, int(fini)))
        c.execute("INSERT OR REPLACE INTO progress VALUES (?,?,?,?)", (items[idx][0], 400_000 if fini else 120_000, 400_000, maintenant - age * 3600_000))
    for i in range(1, 41): contexte("v:" + vid(2000 + i), "", [(vid(2000 + i), lecon(i))], 0, i > 12, i)
    for i in range(1, 9): c.execute("INSERT OR REPLACE INTO favorites VALUES (?,?,?,?,?,?,?,?)", ("v:" + vid(2000 + i * 5), "VIDEO", lecon(i * 5), "Cheikh Essai", None, vid(2000 + i * 5), 0, maintenant - i))
    for i in range(1, 10): c.execute("INSERT OR REPLACE INTO favorites VALUES (?,?,?,?,?,?,?,?)", ("wl:" + vid(3000 + i), "WATCH_LATER", f"À voir numéro {i}", "Cheikh Essai", None, vid(3000 + i), 0, maintenant - i))
    # Abonne a ces 3 chaines : nos shorts passent devant les vrais, que YouTube refuse de lire ici.
    for x in CHAINES: c.execute("INSERT OR REPLACE INTO favorites VALUES (?,?,?,?,?,?,?,?)", ("ch:https://www.youtube.com/channel/" + x, "CHANNEL", "Essai", "", None, "https://www.youtube.com/channel/" + x, 0, maintenant))
    c.executemany("INSERT OR REPLACE INTO kv VALUES (?,?)", [("onboarded", "1"), ("swipe_hint", "9")])
    c.commit(); c.execute("PRAGMA wal_checkpoint(TRUNCATE)"); c.close()
    sh(f"rm -f {BASE}/durus.db-wal {BASE}/durus.db-shm"); print(adb("push", f"{d}/durus.db", f"{BASE}/durus.db").strip()[-120:])
    sh(f"chown $(stat -c %u:%g /data/data/{PKG}) {BASE}/durus.db; restorecon -R {BASE}; pm enable {PKG}"); time.sleep(3)

def short():
    """Le short montre a l'ecran : son titre, juste au-dessus de « chaine · date »."""
    L = noeuds()
    return next((a[0] for a, b in zip(L, L[1:]) if " · " in b[0] and H * .55 < b[2] < H * .92), None)
def shorts_vus(duree):
    fin, vus = time.time() + duree, []
    while time.time() < fin:
        s = short()
        if s is not None and (not vus or vus[-1] != s): vus.append(s)
    return vus

def filmer(nom, faire, duree=14):
    """Filme l'ecran pendant une action : un defilement rapide ne se voit pas autrement (la lecture des textes attend qu'il finisse)."""
    p = subprocess.Popen(["adb", "shell", f"screenrecord --size 540x1200 --time-limit {duree} /sdcard/{nom}.mp4"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    time.sleep(2); faire()
    try: p.wait(duree + 15)
    except subprocess.TimeoutExpired: p.kill()
    adb("pull", f"/sdcard/{nom}.mp4", f"{OUT}/ecrans-{nom}.mp4")
def short_en_grille():
    """Un short des grilles de « Pour toi » (colonne de gauche) : son titre, et la chaine seule juste dessous."""
    for _ in range(25):
        L = noeuds()
        for a, b in zip(L, L[1:]):
            if a[1] < W * .33 and b[1] < W * .33 and H * .15 < a[2] < b[2] < H * .74 and b[2] - a[2] < 160 and len(a[0]) > 8 and " · " not in b[0]: return a
        glisser(.7, .45)
    return None

def essai_shorts():
    onglet("Shorts"); premier = attendre(short, 40)
    vus = shorts_vus(8)
    if not etape("shorts-ouverture", premier and vus == [premier], {"premier": premier, "vus": vus}): return
    # Un geste = un short, jamais deux.
    passes = [premier]
    for _ in range(4): glisser(.72, .15, 220); time.sleep(2.5); passes.append(short())
    vus = shorts_vus(6)
    etape("shorts-un-par-un", None not in passes and len(set(passes)) == 5 and vus == [passes[-1]] and attendre(lambda: lecteur()[0] == 3, 20), {"passes": passes, "ensuite": vus})
    garde = passes[-1]
    # Le cas d'Abdullah : une lecon regardee, plus de 10 minutes apres il revient dans Shorts.
    # L'heure avance pendant la lecon : « retour » rouvre Shorts, et la liste est refaite a ce moment-la.
    ouvrir_video(1); sh("settings put global auto_time 0; date @$(( $(date +%s) + 900 ))"); t = time.time()
    filmer("shorts-retour", retour); vus = shorts_vus(12)
    etape("shorts-retour-sans-defiler", vus == [garde], {"garde": garde, "vus": vus, "videos_demandees": len({d[4] for d in list(srv.demandes) if d[0] >= t and d[1] == "video"})})
    glisser(.72, .15, 220); time.sleep(3); suivant = short(); vus = shorts_vus(8)
    etape("shorts-suivant-apres-retour", suivant not in (None, garde) and vus == [suivant], {"suivant": suivant, "vus": vus})
    # Encore 15 minutes, par l'Accueil cette fois.
    onglet("Accueil"); sh("date @$(( $(date +%s) + 900 ))"); garde = suivant; onglet("Shorts"); vus = shorts_vus(15)
    etape("shorts-retour-par-accueil", vus == [garde], {"garde": garde, "vus": vus})
    # Un short touche dans « Pour toi » s'ouvre lui-meme et reste.
    onglet("Pour toi"); n = short_en_grille()
    if n:
        photo("pour-toi-shorts"); filmer("shorts-pour-toi", lambda: toucher(n, 1)); debut = n[0][:30]
        vus = [any(t.startswith(debut) for t in textes()) for _ in range(5)]
        etape("shorts-depuis-pour-toi", all(vus), {"voulu": n[0], "vus": vus, "ecran": textes()[:10]})
    else: etape("shorts-depuis-pour-toi", False, textes()[:20])

def essai_fenetre():
    if not etape("video-ouverte", ouvrir_video(1), lecteur()): return
    # « Partager » ouvre un ecran par-dessus la video : ce n'est pas quitter l'app.
    p = appuyer("^Partager$"); time.sleep(3); etape("partager-pas-de-fenetre", p and fenetre() is None, fenetre()); retour()
    if PKG not in sh("dumpsys activity activities | grep -i ResumedActivity"): rouvrir()
    if lecteur()[0] != 3: sh("cmd media_session dispatch play"); time.sleep(3)
    quitter(); ok, m = avance_fenetre(); etape("fenetre-sur-accueil-android", ok, m)
    # Une autre app par-dessus, comme WhatsApp.
    sh("am start -W -a android.settings.SETTINGS"); time.sleep(4); ok, m = avance_fenetre()
    dessus = "com.android.settings" in sh("dumpsys activity activities | grep -i ResumedActivity"); etape("fenetre-sur-autre-app", ok and dessus, {"autre_app": dessus, **(m if isinstance(m, dict) else {"m": m})})
    p0 = lecteur()[1]; rouvrir(); s = seconde(); e, p1 = lecteur()
    etape("retour-plein-ecran", fenetre() is None and e == 3 and s is not None and abs(p1 - s) < 6 and p1 >= p0, {"image": s, "android": [e, p0, p1]})
    # Fenetre jetee en bas de l'ecran : la lecon s'arrete.
    quitter(); z = fenetre()
    if z: sh(f"input swipe {(z[0] + z[2]) // 2} {(z[1] + z[3]) // 2} {W // 2} {H - 120} 1500"); time.sleep(5)
    e = lecteur(); time.sleep(4); etape("fenetre-fermee-arrete", z and fenetre() is None and e[0] != 3 and lecteur()[0] != 3, {"avant": z, "apres": fenetre(), "android": e})
    # En pause, quitter n'ouvre pas de fenetre.
    rouvrir(); quitter(); etape("en-pause-pas-de-fenetre", fenetre() is None, fenetre())
    # Un short aussi continue dans la petite fenetre.
    rouvrir(); retour(); onglet("Shorts"); attendre(lambda: lecteur()[0] == 3 and seconde() is not None, 40); quitter()
    ok, m = avance_fenetre(); etape("fenetre-short", ok, m); rouvrir(); etape("retour-short", fenetre() is None and short() is not None, short())

def essai_listes():
    onglet("Ma liste"); photo("ma-liste")
    if etape("historique-voir-plus", voir_plus("^Historique$") and attendre(lambda: trouver("Leçon de science"), 10), textes()[:14]):
        ecrire("priere"); t = textes(); etape("historique-recherche", "Les conditions de la prière" in t and not any("Leçon de science" in x for x in t), t[:10])
        retour()
        if not trouver("^Mes favoris$|^Ma liste$|^Vidéos aimées$|^Historique$"): retour()
    onglet("Ma liste")
    etape("favoris-voir-plus", voir_plus("^Vidéos aimées$") and attendre(lambda: trouver("Rechercher dans cette liste"), 8), textes()[:14])
    ecrire("numero 20"); t = textes(); etape("favoris-recherche", "Leçon de science numéro 20" in t and "Leçon de science numéro 10" not in t, t[:10])
    onglet("Accueil"); [glisser(.35, .8, 200) for _ in range(3)]
    etape("continuer-voir-plus", voir_plus("^Continuer à regarder$") and attendre(lambda: trouver("Rechercher dans cette liste"), 8), textes()[:14])
    ecrire("numero 12"); t = textes(); etape("continuer-recherche", "Leçon de science numéro 12" in t and "Leçon de science numéro 3" not in t, t[:10])
    onglet("Accueil")

def essai_niveaux():
    onglet("Accueil"); n = chercher_en_bas("^Livres expliqués par niveau$", 30, .1, .5); photo("livres-debutant")
    def niveau(titre, nom):
        L = noeuds(); t = next((x for x in L if x[0] == titre), None)
        b = [x for x in L if x[0] == nom and t and x[2] > t[2]]
        if b: toucher(min(b, key=lambda x: x[2]), 3)
        return bool(b), [x[0] for x in noeuds() if t and t[2] < x[2] < t[2] + 900]
    a = [x[0] for x in noeuds() if n and n[2] < x[2] < n[2] + 900]
    ok, b = niveau("Livres expliqués par niveau", "Avancé"); etape("livres-par-niveau", n and ok and set(a) != set(b), {"debutant": a, "avance": b})
    n = chercher_en_bas("^Cours complets par niveau$", 8, .1, .5); ok, b = niveau("Cours complets par niveau", "Intermédiaire")
    etape("cours-par-niveau", n and ok, b)

def essai_coran():
    onglet("Coran"); t = attendre(lambda: (lambda x: x if len(x) > 8 else None)(textes()), 15) or []
    etape("coran-page", any("Récitateur ou sourate" in x for x in t), t[:20])
    ecrire("kahf"); t = textes(); etape("coran-sourate", any("Kahf" in x for x in t), t[:14])
    champ = next((n for n in noeuds() if "EditText" in n[3]), None)
    if champ: toucher(champ, 1); sh("input keyevent 123; for i in 1 2 3 4 5 6; do input keyevent 67; done"); time.sleep(1)
    ecrire("soudays"); t = textes(); etape("coran-recitateur", any("Soudays" in x for x in t), t[:14]); retour()
    # Le groupe « Coran et récitations » n'est pas une personne : son nom seul, dans l'onglet Coran et sur sa page.
    onglet("Accueil"); onglet("Coran"); champ = next((n for n in noeuds() if "EditText" in n[3]), None)
    if champ: toucher(champ, 1); sh("input keyevent 123; for i in 1 2 3 4 5 6 7 8; do input keyevent 67; done"); time.sleep(1); sh("input keyevent 111"); time.sleep(1)
    n = chercher_en_bas(r"Coran et récitations", 12, bas=.88); photo("coran-groupe")  # le dernier de la liste : rien a faire defiler plus loin
    ici = [x for x in textes() if "récitations" in x]
    if n: toucher(n, 4)
    page = [x for x in textes() if "récitations" in x]; etape("coran-groupe-nom", n and ici and page and set(ici + page) == {"Coran et récitations"}, {"onglet": ici, "page": page}); retour()
    # Une sourate choisie, puis un recitateur cherche par son nom : la sourate reste choisie.
    onglet("Accueil"); onglet("Coran"); ecrire("kahf"); n = trouver("^Al-Kahf$")
    if n: toucher(n[0], 2)
    ecrire("soudays"); t = textes(); etape("coran-sourate-puis-voix", any("Al-Kahf" in x for x in t) and any("Soudays" in x for x in t), t[:12]); retour(); retour()
    tout = []
    onglet("Accueil"); [glisser(.35, .8, 200) for _ in range(12)]
    for _ in range(25): tout += textes(); glisser(.7, .4)
    faux = sorted({x for x in tout if re.search(r"(Cheikh|Sheikh|Ch\.) (Coran|Quran)", x, re.I)}); etape("coran-sans-cheikh", not faux and tout, faux)

srv = Serveur()
print(adb("install", "-r", "-g", APK, t=180).strip()[-200:]); adb("root"); time.sleep(5); adb("wait-for-device")
sh("settings put system accelerometer_rotation 0; settings put global hide_error_dialogs 1; locksettings set-disabled true; settings put global auto_time 0")
sh(f"pm clear {PKG}; pm grant {PKG} android.permission.POST_NOTIFICATIONS; cmd locale set-app-locales {PKG} --locales fr"); adb("logcat", "-b", "all", "-c")
if int(sh("getprop ro.build.version.sdk") or 34) < 33:  # avant Android 13, pas de langue par app : tout le telephone en francais
    sh("setprop persist.sys.locale fr-FR; stop; sleep 2; start"); time.sleep(20)
    # sys.boot_completed reste a 1 apres « stop; start » : on attend que le gestionnaire de fenetres reponde vraiment.
    attendre(lambda: "1" in sh("getprop sys.boot_completed") and "package:" in sh(f"pm path {PKG}") and re.search(r"\d+x\d+", sh("wm size")), 120, 3); time.sleep(10); sh("input keyevent 82; wm dismiss-keyguard")
W, H = map(int, re.findall(r"(\d+)x(\d+)", sh("wm size"))[-1])
PARTIES = {
    "shorts": (essai_shorts, ["shorts-ouverture", "shorts-un-par-un", "shorts-retour-sans-defiler", "shorts-suivant-apres-retour", "shorts-retour-par-accueil", "shorts-depuis-pour-toi"]),
    "fenetre": (essai_fenetre, ["video-ouverte", "partager-pas-de-fenetre", "fenetre-sur-accueil-android", "fenetre-sur-autre-app", "retour-plein-ecran", "fenetre-fermee-arrete",
                                "en-pause-pas-de-fenetre", "fenetre-short", "retour-short"]),
    "listes": (essai_listes, ["historique-voir-plus", "historique-recherche", "favoris-voir-plus", "favoris-recherche", "continuer-voir-plus", "continuer-recherche"]),
    "niveaux": (essai_niveaux, ["livres-par-niveau", "cours-par-niveau"]),
    "coran": (essai_coran, ["coran-page", "coran-sourate", "coran-recitateur", "coran-groupe-nom", "coran-sourate-puis-voix", "coran-sans-cheikh"])}
CHOISIES = PARTIE.split("+") if PARTIE else list(PARTIES)
rouvrir(); time.sleep(8)
for _ in range(3):
    remplir(); rouvrir(); pret = attendre(lambda: onglet("Accueil"), 40, 3)
    if pret: break
photo("accueil"); R["app_remplie"] = bool(pret); print("App remplie :", bool(pret), flush=True)
for nom in CHOISIES if pret else []:
    try: PARTIES[nom][0]()
    except Exception as e: R["erreur"] = f"{nom} {e!r}"; print("ERREUR", R["erreur"], flush=True)
ATTENDU = [e for nom in CHOISIES for e in PARTIES[nom][1]]
R["plantage"] = crash(); R["reussi"] = all(R["etapes"].get(k) for k in ATTENDU) and not R["plantage"] and "erreur" not in R
json.dump(R, open(f"{OUT}/ecrans.json", "w"), ensure_ascii=False, indent=1)
open(f"{OUT}/ecrans-logcat.txt", "w").write(sh("logcat -d -t 4000 | grep -iE 'durus|AndroidRuntime' | tail -400"))
print("RESULTAT", "OK" if R["reussi"] else "ECHEC", [k for k in ATTENDU if not R["etapes"].get(k)], R["plantage"][:1500], flush=True)
if TEMOIN:
    bon = R["etapes"].get("shorts-ouverture") and False in [R["etapes"].get("shorts-" + x) for x in ("retour-sans-defiler", "suivant-apres-retour", "retour-par-accueil")]
    print("TEMOIN :", "l'ancienne version echoue bien" if bon else "ANORMAL, l'essai ne prouve rien", flush=True); sys.exit(0 if bon else 1)
sys.exit(0 if R["reussi"] else 1)
