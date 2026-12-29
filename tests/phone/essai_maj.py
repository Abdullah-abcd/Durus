#!/usr/bin/env python3
"""Essai de la mise a jour depuis l'app, sur un telephone Android virtuel.
  preparer <dossier>              : met les adresses de test dans une copie du code (machine de test seulement)
  essayer <apks> <avant|apres> <sortie> : joue chaque situation, captures + resultat.json
Un faux serveur annonce la version 90002 ; l'app installee est la 90001. Le code « avant » ne fait jamais echouer
l'essai (il sert de comparaison), le code « apres » oui."""
import http.server, json, os, pathlib, re, subprocess, sys, threading, time
import xml.etree.ElementTree as ET

PKG, PORT, OLD, NEW = "com.durus.app", 8098, 90001, 90002
BASE = f"http://10.0.2.2:{PORT}"

def preparer(d):
    def sub(f, a, b):
        p = pathlib.Path(d, "app/src/main", f); s = p.read_text()
        if s.count(a) != 1: sys.exit(f"{f} : « {a} » trouve {s.count(a)} fois")
        p.write_text(s.replace(a, b))
    sub("java/com/durus/app/update/Updater.kt", "https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/latest", BASE + "/latest")
    sub("java/com/durus/app/core/Telemetry.kt", "https://ntfy.sh/$TOPIC", BASE + "/diag")
    sub("AndroidManifest.xml", "<application\n", "<application\n        android:usesCleartextTraffic=\"true\"\n")

if sys.argv[1] == "preparer": preparer(sys.argv[2]); sys.exit()
APKS, CODE, OUT = sys.argv[2:5]
os.makedirs(OUT, exist_ok=True)
diag = []

class Faux(http.server.BaseHTTPRequestHandler):
    def log_message(self, *a): pass
    def send(self, b, t):
        self.send_response(200); self.send_header("Content-Type", t); self.send_header("Content-Length", str(len(b))); self.end_headers()
        self.wfile.write(b)
    def do_GET(self):
        apk = pathlib.Path(APKS, "nouvelle.apk")
        if self.path == "/latest":
            self.send(json.dumps({"tag_name": f"v{NEW}", "assets": [{"name": "durus.apk", "size": apk.stat().st_size,
                "browser_download_url": BASE + "/durus.apk"}]}).encode(), "application/json")
        else: self.send(apk.read_bytes(), "application/vnd.android.package-archive")
    def do_POST(self):
        t = self.rfile.read(int(self.headers.get("Content-Length", 0))).decode("utf8", "replace")
        diag.append(t); note("diagnostic envoye : " + t.replace("\n", " ")[:200]); self.send(b'{"id":"x","event":"message"}', "application/json")

def adb(*a, t=90, raw=False):
    try: r = subprocess.run(["adb", *a], capture_output=True, timeout=t)
    except subprocess.TimeoutExpired: return b"" if raw else ""
    return r.stdout if raw else (r.stdout + r.stderr).decode("utf8", "replace")
def sh(c, t=90): return adb("shell", c, t=t)

cas, t0, steps, num = "", 0.0, [], 0
def note(m):
    steps.append(f"{time.time() - t0:5.0f}s {m}"); print(f"[{cas}] {steps[-1]}", flush=True)
def shot(n):
    global num
    num += 1; d = adb("exec-out", "screencap", "-p", raw=True)
    if d[:4] == b"\x89PNG": open(f"{OUT}/{cas}-{num:02d}-{n}.png", "wb").write(d)

class Ecran:
    """Ce qui est affiche : liste de (texte, id, paquet, x, y, coche)."""
    def __init__(self):
        sh("rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml", 30); s = adb("exec-out", "cat", "/sdcard/u.xml")
        self.L = []
        try: root = ET.fromstring(s[s.find("<?xml"):s.rfind(">") + 1])
        except Exception: return
        for n in root.iter("node"):
            x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", n.get("bounds")))
            self.L.append((n.get("text") or n.get("content-desc") or "", n.get("resource-id", ""), n.get("package", ""),
                           (x1 + x2) // 2, (y1 + y2) // 2, n.get("class", "")))
    def find(self, text=None, rid=None, pkg=PKG, cls=None):
        for n in self.L:
            if pkg in n[2] and (text is None or re.fullmatch(text, n[0].strip(), re.I)) and (rid is None or n[1].endswith(rid)) and (cls is None or cls in n[5]): return n
    def etat(self):
        """banniere | installe (barre) | confirmation | autre"""
        if self.find(rid="id/button1", pkg="packageinstaller") and self.find(rid="id/button2", pkg="packageinstaller"): return "confirmation"
        if self.find(pkg="packageinstaller"): return "installeur"
        if self.find(r"Installing….*|Downloading update….*"): return "installation"
        if self.find(BOUTON): return "bouton"
        return "autre"
    def texte(self): return " | ".join(n[0] for n in self.L if n[0])[:300]

BOUTON = "Install|Update"  # la banniere dit « Install », la grande fenetre « Update »
def tap(n): sh(f"input tap {n[3]} {n[4]}"); time.sleep(1)
def version():
    m = re.search(r"versionCode=(\d+)", sh(f"dumpsys package {PKG} | grep versionCode")); return int(m[1]) if m else 0
def ouvrir(): sh(f"am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {PKG}/.ui.MainActivity"); time.sleep(2)

def attendre(voulus, s, pourquoi):
    """Attend un des etats voulus (ou 'version' : la nouvelle version est installee). Rend (etat, secondes)."""
    d, last = time.time(), None
    while time.time() - d < s:
        if version() == NEW:
            note(f"{pourquoi} : version {NEW} installee apres {time.time() - d:.0f} s"); return "version", time.time() - d
        e = Ecran(); st = e.etat()
        for t in ("Skip", "Close app", "Wait"):  # accueil de la 1re ouverture, fenetre d'un autre programme en panne
            n = e.find(t, pkg="" if t != "Skip" else PKG)
            if n: tap(n)
        if st != last: note(f"  ecran : {st}" + (f" ({e.texte()})" if st in ("autre", "installeur") else "")); last = st
        if st in voulus: note(f"{pourquoi} : {st} apres {time.time() - d:.0f} s"); return st, time.time() - d
        time.sleep(1)
    note(f"{pourquoi} : RIEN apres {s} s"); shot("rien"); return "rien", s

def installer(apk, permission=True):
    adb("uninstall", PKG); note(adb("install", "-g", f"{APKS}/{apk}.apk", t=240).strip()[-80:])
    if permission:
        sh(f"appops set {PKG} REQUEST_INSTALL_PACKAGES allow"); sh(f"appops set {PKG} SYSTEM_ALERT_WINDOW allow")
    ouvrir(); r = attendre(["bouton"], 90, "banniere de mise a jour"); time.sleep(8)  # telechargement d'avance
    shot("banniere"); return r[0] == "bouton"
def appuyer(quoi=BOUTON):
    n = Ecran().find(quoi)
    if not n: note(f"pas de bouton « {quoi} »"); return False
    tap(n); note(f"appui sur {quoi}"); return True
def accepter():
    n = Ecran().find(rid="id/button1", pkg="packageinstaller")
    if not n: note("pas de bouton pour accepter"); return False
    tap(n); note(f"accepte ({n[0]})"); return True
def bouton_revient(max_ok):
    e, s = attendre(["bouton"], 120, "le bouton Installer revient"); shot("bouton-revenu")
    return {"bouton_revenu_s": round(s) if e == "bouton" else None, "ok": e == "bouton" and s <= max_ok}
def fin():
    """Dernier appui sur Installer : la confirmation, puis la nouvelle version."""
    if not appuyer(): return {"ok": False, "fin": "pas de bouton"}
    e, s = attendre(["confirmation"], 60, "confirmation d'Android"); shot("confirmation-2")
    if e == "confirmation": accepter(); e, s = attendre([], 60, "installation")
    shot("fin"); return {"ok": e == "version", "fin": e}

def cas_accepter():
    if not appuyer(): return {"ok": False}
    e, s = attendre(["confirmation"], 60, "confirmation d'Android"); shot("apres-appui"); demande = e == "confirmation"
    if demande: accepter(); e, s = attendre([], 60, "installation")
    shot("fin"); return {"ok": e == "version", "android_demande": demande}
def quitter(geste):
    def f():
        if not appuyer(): return {"ok": False}
        e, _ = attendre(["confirmation"], 60, "confirmation d'Android"); shot("confirmation")
        if e != "confirmation": return {"ok": False, "fin": e}
        if geste == "annuler": tap(Ecran().find(rid="id/button2", pkg="packageinstaller"))
        elif geste == "retour": sh("input keyevent 4")
        else: sh("input keyevent 3"); time.sleep(3); shot("accueil"); ouvrir()
        note(geste); shot("apres-" + geste)
        if geste == "recents":
            for i in set(re.findall(r"taskId=(\d+)[^\n]*" + PKG, sh("am stack list"))): sh(f"am stack remove {i}")
            time.sleep(1); sh(f"am kill {PKG}"); time.sleep(2); note("app enlevee des recentes ; processus : " + (sh(f"pidof {PKG}").strip() or "aucun")); ouvrir()
        a = bouton_revient(20)
        if a["bouton_revenu_s"] is None: return a
        b = fin(); return {**a, **b, "ok": a["ok"] and b["ok"]}
    return f
def cas_permission():
    if not appuyer(): return {"ok": False}
    time.sleep(2); shot("dialogue"); appuyer("Not now"); time.sleep(3); shot("autorisation"); e = Ecran()
    n = e.find("Allow from this source", pkg="") or e.find(cls="Switch", pkg="")
    if not n: note("ecran d'autorisation absent : " + e.texte()); return {"ok": False}
    tap(n); note("autorise"); shot("autorise"); sh("input keyevent 4"); time.sleep(2); shot("retour")
    note("processus : " + (sh(f"pidof {PKG}").strip() or "aucun"))
    # La grande fenetre continue seule au retour ; sinon le bouton revient.
    e, s = attendre(["bouton", "confirmation", "installation"], 60, "retour dans l'app"); shot("au-retour")
    if e == "bouton": b = fin(); return {**b, "bouton_revenu_s": round(s)}
    if e == "confirmation": accepter()
    if e != "rien" and e != "version": e, _ = attendre([], 60, "installation")
    shot("fin"); return {"ok": e == "version", "fin": e}
def cas_reglages():
    """L'autre porte : Reglages > Check for updates > Install, puis Annuler."""
    if Ecran().find("Later"): appuyer("Later")  # la grande fenetre est par-dessus
    time.sleep(2)
    if Ecran().find("Skip"): appuyer("Skip"); time.sleep(2)  # l'accueil de la 1re ouverture, cache jusque-la
    n = Ecran().find("Settings")
    if not n: return {"ok": False, "fin": "pas de Reglages"}
    tap(n); time.sleep(3)
    if not appuyer("Check for updates"): shot("reglages-absent"); tap(Ecran().find("Settings") or n); time.sleep(3); appuyer("Check for updates")
    time.sleep(6); shot("reglages")
    return quitter("annuler")()

API = int(sh("getprop ro.build.version.sdk").strip() or 0)
demande = "" if API < 31 else "-demande"
CAS = [("1-accepter", "", True, cas_accepter)] + ([("1b-accepter-demande", demande, True, cas_accepter)] if demande else []) + [
    ("2-annuler", demande, True, quitter("annuler")), ("3a-accueil", demande, True, quitter("accueil")),
    ("3b-retour", demande, True, quitter("retour")), ("3c-recents", demande, True, quitter("recents")),
    ("4-autorisation", demande, False, cas_permission), ("5-reglages", demande, True, cas_reglages)]
threading.Thread(target=http.server.ThreadingHTTPServer(("0.0.0.0", PORT), Faux).serve_forever, daemon=True).start()
sh("settings put global heads_up_notifications_enabled 0")  # la notification cachait le bouton Reglages
R = {}
for nom, suffixe, perm, f in CAS:
    cas, t0, steps, num = nom, time.time(), [], 0
    adb("logcat", "-c")
    try: r = f() if installer(CODE + suffixe, perm) else {"ok": False, "fin": "pas de banniere"}
    except Exception as x: r = {"ok": False, "erreur": repr(x)}; shot("erreur")
    crash = adb("logcat", "-d", "-b", "crash")
    # Android lui-meme peut tomber en relancant l'app pendant l'echange (aucune ligne de Durus, code d'avant aussi).
    if "at " + PKG in crash: r["ok"] = False; r["plantage"] = crash[-1500:]
    open(f"{OUT}/{nom}.log", "w").write("\n".join(steps) + "\n\n" + "\n".join(
        l for l in adb("logcat", "-d").splitlines() if re.search(r"PackageInstaller|InstallStart|InstallInstalling|ActivityTaskManager: START|durus", l))[-60000:])
    R[nom] = r; print(f"RESULTAT api{API} {CODE} {nom} : {'OK' if r['ok'] else 'ECHEC'} {json.dumps(r, ensure_ascii=False)}", flush=True)
json.dump({"api": API, "code": CODE, "cas": R, "diag": diag}, open(f"{OUT}/resultat.json", "w"), ensure_ascii=False, indent=1)
sys.exit(1 if CODE == "apres" and not all(r["ok"] for r in R.values()) else 0)
