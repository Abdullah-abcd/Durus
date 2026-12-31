#!/usr/bin/env python3
"""Essai de la lecture video sur le telephone virtuel, avec le faux YouTube (faux_youtube.py).
Chaque etape est jugee par 3 temoins independants : la seconde lue dans l'image a l'ecran, ce qu'Android
sait du lecteur (dumpsys media_session) et les morceaux demandes au serveur.
SANS_TOUCHER=1 : meme essai sans ouvrir la video ; il doit echouer (code 0 seulement s'il echoue bien pour cela).
Usage : essai_lecteur.py APK PAQUET DOSSIER. Code de sortie 1 si une etape echoue."""
import json, os, re, struct, subprocess, sys, time
from faux_youtube import BITS, Serveur, lire_seconde
APK, PKG, OUT = sys.argv[1:4]
SANS_TOUCHER = os.environ.get("SANS_TOUCHER") == "1"
VIDEO = "https://www.youtube.com/watch?v=ESSAI000001"
os.makedirs(OUT, exist_ok=True)
R = {"etapes": {}, "mesures": {}, "a_savoir": []}

def adb(*a, t=60, raw=False):
    try: r = subprocess.run(["adb", *a], capture_output=True, timeout=t)
    except subprocess.TimeoutExpired: return b"" if raw else ""
    return r.stdout if raw else (r.stdout + r.stderr).decode("utf8", "replace")
def sh(c, t=60): return adb("shell", c, t=t)
def photo(n):
    d = adb("exec-out", "screencap", "-p", raw=True)
    if d[:4] == b"\x89PNG": open(f"{OUT}/lecteur-{n}.png", "wb").write(d)
def ecran():
    d = adb("exec-out", "screencap", raw=True)
    if len(d) < 16: return None
    w, h = struct.unpack("<II", d[:8]); o = len(d) - w * h * 4
    if o < 0: return None
    return (lambda x, y: tuple(d[o + (y * w + x) * 4:o + (y * w + x) * 4 + 3])), w, h
def seconde():
    e = ecran(); return lire_seconde(*e) if e else None
def cadre():
    """Haut et bas de l'image de la video a l'ecran."""
    e = ecran()
    if not e: return None
    p, w, h = e
    L = [y for y in range(0, h, 8) if lire_seconde(lambda x, _: p(x, y), w, 64) is not None]
    return (L[0], L[-1], w) if len(L) > 20 else None
def lecteur():
    """(etat, position en s maintenant) d'apres Android. 3 = lecture, 2 = pause, 6 = attente, 7 = erreur."""
    d = sh("dumpsys media_session; cat /proc/uptime"); up = re.findall(r"^([\d.]+) [\d.]+\s*$", d, re.M)
    for bloc in re.split(r"\n(?=\s+\S.*\(userId=)", d):
        if f"package={PKG}" not in bloc: continue
        m = re.search(r"state=PlaybackState \{state=(?:[A-Z_]+\()?(\d+)\)?, position=(-?\d+).*?speed=([\d.]+), updated=(\d+)", bloc)
        if not m: continue
        etat, pos, v, maj = int(m[1]), int(m[2]) / 1000, float(m[3]), int(m[4]) / 1000
        return etat, round(pos + ((float(up[-1]) - maj) * v if etat == 3 and up else 0), 1)
    return None, None
def textes():
    sh("rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml", 30); s = adb("exec-out", "cat", "/sdcard/u.xml").replace("&apos;", "'")
    return {m[0]: ((int(m[1]) + int(m[3])) // 2, (int(m[2]) + int(m[4])) // 2)
            for m in re.findall(r'<node[^>]*? text="([^"]+)"[^>]*? bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', s)}
def appuyer(mot):
    p = textes().get(mot)
    if p: sh(f"input tap {p[0]} {p[1]}")
    return bool(p)
def alerte():
    """« Pixel Launcher ne repond pas » (telephone virtuel lent) cache l'app : appuyer sur Attendre."""
    p = next((v for k, v in textes().items() if k in ("Wait", "Attendre")), None)
    if p: sh(f"input tap {p[0]} {p[1]}"); time.sleep(3)
def attendre(f, s, pas=1):
    fin = time.time() + s
    while time.time() < fin:
        x = f()
        if x: return x
        time.sleep(pas)
    return None
def crash():
    c = adb("logcat", "-d", "-b", "crash"); a = sh(f"logcat -d -s ActivityManager:E | grep 'ANR in {PKG}'")
    return (c[-3000:] if PKG in c else "") + (a if "ANR in" in a else "")
def reseau(on): sh(f"svc wifi {'enable' if on else 'disable'}; svc data {'enable' if on else 'disable'}")
def ouvrir(n): sh(f"am start -W -n {PKG}/com.durus.app.ui.MainActivity -a android.intent.action.VIEW -d '{VIDEO[:-1]}{n}'")
def premier_plan():
    """Android garde le service de lecture vivant ecran eteint (service de premier plan)."""
    return "isForeground=true" in sh(f"dumpsys activity services {PKG}/com.durus.app.player2.PlaybackService")
def avance_son(duree=12):
    """Ecran eteint : pas d'image a lire. Android dit « lecture » et la position avance."""
    t0, (e0, p0) = time.time(), lecteur(); time.sleep(duree)
    t1, (e1, p1) = time.time(), lecteur(); dt = t1 - t0
    return e0 == e1 == 3 and dt * .6 <= p1 - p0 <= dt * 1.4 + 1, {"android": [[e0, p0], [e1, p1]], "service_garde": premier_plan()}
def vide():
    """Coupure jusqu'a ce que la reserve soit vide : le lecteur ne lit plus. Rend (etat, position)."""
    attendre(lambda: lecteur()[0] != 3, 150, 2); time.sleep(3); return lecteur()

def avance(duree=12):
    """Juge unique de « la video avance ». Sert aussi au temoin ou rien n'a ete touche : il doit dire non."""
    t0, s0, (e0, p0) = time.time(), seconde(), lecteur(); time.sleep(duree)
    t1, s1, (e1, p1) = time.time(), seconde(), lecteur(); dt = t1 - t0
    m = {"duree": round(dt, 1), "image": [s0, s1], "android": [[e0, p0], [e1, p1]]}
    ok = None not in (s0, s1, p0, p1) and e0 == e1 == 3 and dt * .6 <= s1 - s0 <= dt * 1.4 + 1 \
        and dt * .6 <= p1 - p0 <= dt * 1.4 + 1 and abs(p1 - s1) < 6
    return ok, m
def etape(nom, ok, mesure=None):
    R["etapes"][nom] = bool(ok); R["mesures"][nom] = mesure
    photo(f"{len(R['etapes']):02d}-{nom}"); print("OK   " if ok else "ECHEC", nom, mesure, flush=True); return ok
def bouton(voulu):
    """Comme un doigt : un appui sur l'image montre les boutons, un appui au milieu fait pause / lecture."""
    for essai in range(4):
        if lecteur()[0] == voulu: return essai
        y, x = (haut + bas) // 2, largeur // 2
        if essai % 2 == 0: sh(f"input tap {largeur // 5} {y}; sleep 0.6; input tap {x} {y}")
        else: sh(f"input tap {x} {y}")  # les boutons etaient deja visibles
        if attendre(lambda: lecteur()[0] == voulu, 4, .5): return essai + 1
        time.sleep(4)
    return 0

srv = Serveur(); print(srv.details)
print(adb("install", "-r", "-g", APK, t=180).strip()[-200:])
sh("settings put system accelerometer_rotation 0; settings put global hide_error_dialogs 1; locksettings set-disabled true")
sh(f"pm clear {PKG}; pm grant {PKG} android.permission.POST_NOTIFICATIONS; cmd locale set-app-locales {PKG} --locales fr")
adb("logcat", "-b", "all", "-c")

def essai():
    global haut, bas, largeur
    # Temoin : app ouverte, rien touche. Si le juge dit « oui », tout l'essai est sans valeur.
    sh(f"monkey -p {PKG} -c android.intent.category.LAUNCHER 1"); time.sleep(10); alerte()
    ok, m = avance(6)
    etape("temoin-rien-touche", PKG in sh("dumpsys activity activities | grep -i ResumedActivity") and not ok and not srv.depuis(0), m)
    attendre(lambda: appuyer("Passer"), 60, 3); time.sleep(3); alerte()

    t = time.time()
    if not SANS_TOUCHER: print(sh(f"am start -W -n {PKG}/com.durus.app.ui.MainActivity -a android.intent.action.VIEW -d '{VIDEO}'"))
    vu = attendre(lambda: (seconde() or 0) >= 1, 90)
    if not etape("ouverture", vu and srv.depuis(t, ("video",)) and srv.depuis(t, ("audio",)), {"delai": round(time.time() - t, 1), "lecteur": lecteur()}): return
    time.sleep(4)
    if not etape("lecture-avance", *avance()): return
    haut, bas, largeur = cadre() or (0, 0, 0)

    n = bouton(2); time.sleep(4); s0 = seconde(); ok, m = avance(10); s1 = seconde()
    if not etape("pause", n and lecteur()[0] == 2 and s0 is not None and s0 == s1 and not ok, {"appuis": n, "image": [s0, s1], **m}): return
    n = bouton(3); s2 = seconde(); time.sleep(5); ok, m = avance()
    etape("reprise", n and ok and s2 is not None and s1 <= s2 <= s1 + 12, {"appuis": n, "avant": s1, "apres": s2, **m})

    # Coupure courte : la reserve du lecteur suffit, rien ne doit se voir.
    reseau(False); time.sleep(3); hors = "none" in sh("dumpsys connectivity | grep -i 'active default network'").lower()
    ok, m = avance(10); etape("coupure-courte", hors and ok, {"hors_ligne": hors, **m}); reseau(True)
    attendre(lambda: "none" not in sh("dumpsys connectivity | grep -i 'active default network'").lower(), 60, 2)
    time.sleep(5); etape("apres-coupure-courte", *avance())

    # Coupure longue : la reserve se vide, la lecture s'arrete, puis repart au meme endroit au retour.
    reseau(False); time.sleep(3); t = time.time(); dernier = [seconde(), time.time()]
    def arretee():
        s = seconde()
        if s is not None and s != dernier[0]: dernier[:] = [s, time.time()]
        return time.time() - dernier[1] > 25
    stop = attendre(arretee, 200, 2); arret = dernier[0]; vus = [x for x in textes() if len(x) > 3][:6]
    etape("coupure-longue", stop and not srv.depuis(t), {"arret_image": arret, "lecteur": lecteur(), "ecran": vus, "demandes": srv.depuis(t)})
    etape("message-coupure", any("reprendra tout seul" in x for x in vus) and "Réessayer" not in vus, vus)
    # Au retour du reseau, personne ne touche l'ecran.
    t = time.time(); reseau(True)
    seul = attendre(lambda: lecteur()[0] == 3 and seconde() is not None and srv.depuis(t), 60, 2)
    if not seul: photo("retour-sans-toucher")
    s = seconde(); time.sleep(4); ok, m = avance()
    etape("retour-reseau", seul and ok and s is not None and arret is not None and arret - 6 <= s <= arret + 20 and srv.depuis(t),
          {"seul": bool(seul), "arret": arret, "reprise": s, "demandes": srv.depuis(t), **m})
    if not seul: appuyer("Réessayer") or bouton(3); attendre(lambda: lecteur()[0] == 3, 60, 2)  # pour essayer quand meme la suite

    # Ecran eteint (son seul), coupure longue de plus d'une minute apres la fin de la reserve.
    sh("input keyevent 223"); time.sleep(8); t = time.time(); ok, m = avance_son(20)
    etape("ecran-eteint", ok and m["service_garde"] and not srv.depuis(t, ("video",)), {**m, "demandes_image": srv.depuis(t, ("video",))})
    reseau(False); e, arret = vide(); time.sleep(60); e2, arret2 = lecteur(); garde = premier_plan(); t = time.time(); reseau(True)
    seul = attendre(lambda: lecteur()[0] == 3, 60, 2); s = lecteur()[1]; ok, m = avance_son()
    etape("ecran-eteint-retour-reseau", e == e2 == 6 and garde and seul and ok and m["service_garde"] and abs(s - arret) < 8 and srv.depuis(t, ("audio",)),
          {"pendant": [e, arret, e2, arret2], "service_garde_pendant": garde, "delai": round(time.time() - t - 12, 1), "reprise": s, **m})

    # Autre video. Ecran eteint, passage du Wi-Fi au reseau mobile : les anciens liens sont refuses (403), il en faut de nouveaux.
    sh("input keyevent 224; wm dismiss-keyguard"); time.sleep(2); ouvrir(2)
    attendre(lambda: srv.depuis(t, ("details",)) and lecteur()[0] == 3 and (lecteur()[1] or 99) < 30, 60); time.sleep(3)
    sh("input keyevent 223"); time.sleep(8); p0 = lecteur()[1]; t = time.time()
    srv.jeton += 1; sh("svc wifi disable"); attendre(lambda: srv.depuis(t, ("details",)), 150, 2); neufs = time.time(); time.sleep(20)
    ok, m = avance_son(); reel = time.time() - t; p1 = lecteur()[1]
    etape("wifi-vers-mobile", ok and m["service_garde"] and srv.depuis(t, ("refus",)) and srv.depuis(neufs, ("audio",)) and reel - 20 < p1 - p0 < reel + 5,
          {"avant": p0, "apres": p1, "secondes_reelles": round(reel), "refus": srv.depuis(t, ("refus",)), "liens_demandes": srv.depuis(t, ("details",)), **m})
    sh("svc wifi enable"); time.sleep(8)

    # Mis en pause pendant la coupure : rien ne repart au retour du reseau, puis « lecture » reprend au meme endroit.
    reseau(False); e, arret = vide(); sh("cmd media_session dispatch pause"); time.sleep(3); e2 = lecteur()[0]
    reseau(True); time.sleep(30); e3, p3 = lecteur(); sh("cmd media_session dispatch play")
    repris = attendre(lambda: lecteur()[0] == 3, 30, 2); s = lecteur()[1]; ok, m = avance_son()
    etape("pause-pendant-coupure", e == 6 and e2 == e3 == 2 and abs(p3 - arret) < 3 and repris and abs(s - arret) < 8 and ok, {"etats": [e, e2, e3], "arret": arret, "apres_retour": p3, "reprise": s, **m})

    # Video ouverte sans reseau, puis une autre choisie : au retour, seule la derniere demarre.
    sh("cmd media_session dispatch pause; input keyevent 224; wm dismiss-keyguard"); reseau(False); time.sleep(4); t0 = time.time()
    ouvrir(3); time.sleep(8); ouvrir(4); time.sleep(20); vus = [x for x in textes() if len(x) > 3][:6]; photo("ouverture-hors-ligne"); t = time.time(); reseau(True)
    seul = attendre(lambda: lecteur()[0] == 3 and (seconde() or 0) >= 1, 60, 2); ok, m = avance(); demandees = sorted({d[4][-1] for d in list(srv.demandes) if d[0] >= t and d[1] == "video"})
    etape("ouverture-hors-ligne", seul and ok and "4" in demandees and "3" not in demandees, {  # « 2 » : la video en pause, qui remplit sa reserve
         "ecran": vus, "videos_demandees": demandees, "reponses": [[round(d[0] - t0, 1), d[1], d[4][-1:]] for d in list(srv.demandes) if d[0] >= t0][:12], "retour_a": round(t - t0, 1), **m})

    # Refus du serveur alors que le reseau marche : quelques essais, puis un message. Jamais de boucle.
    srv.panne = True; t = time.time(); message = attendre(lambda: "Réessayer" in textes(), 180, 3); n = srv.depuis(t, ("details", "refus")); time.sleep(40)
    n2 = srv.depuis(t, ("details", "refus")); srv.panne = False; appuye = appuyer("Réessayer"); attendre(lambda: lecteur()[0] == 3 and seconde() is not None, 30, 2); time.sleep(3); ok, m = avance()
    etape("refus-sans-boucle", message and 0 < n == n2 <= 40 and appuye and ok, {"demandes": n, "demandes_40s_apres": n2, **m})

ATTENDU = ["temoin-rien-touche", "ouverture", "lecture-avance", "pause", "reprise", "coupure-courte", "apres-coupure-courte", "coupure-longue", "message-coupure", "retour-reseau",
    "ecran-eteint", "ecran-eteint-retour-reseau", "wifi-vers-mobile", "pause-pendant-coupure", "ouverture-hors-ligne", "refus-sans-boucle"]
try: essai()
except Exception as e: R["erreur"] = repr(e); print("ERREUR", repr(e))
finally: reseau(True)
R["plantage"] = crash(); R["reussi"] = all(R["etapes"].get(k) for k in ATTENDU) and not R["plantage"] and "erreur" not in R
R["demandes"] = [[round(d[0] - srv.demandes[0][0], 1), *d[1:]] for d in srv.demandes]
json.dump(R, open(f"{OUT}/lecteur.json", "w"), ensure_ascii=False, indent=1)
open(f"{OUT}/lecteur-logcat.txt", "w").write(sh("logcat -d -t 3000 | grep -iE 'durus|exoplayer|codec' | tail -400"))
print("RESULTAT", "OK" if R["reussi"] else "ECHEC", R["a_savoir"], R["plantage"][:1500], flush=True)
if SANS_TOUCHER:
    bon = not R["reussi"] and R["etapes"] == {"temoin-rien-touche": True, "ouverture": False} and "erreur" not in R and not R["plantage"]
    print("CONTROLE sans rien toucher :", "l'essai echoue bien" if bon else "ANORMAL", flush=True); sys.exit(0 if bon else 1)
sys.exit(0 if R["reussi"] else 1)
