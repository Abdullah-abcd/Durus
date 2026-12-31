#!/usr/bin/env python3
"""Essai de la NOUVELLE interface (docs/refonte/UI2.md) sur un telephone Android virtuel. Sans IA, sans token.
  nouvelle.py <app.apk> <com.durus.app> <sortie>       (telephone virtuel branche, « adb root » possible)

Elle est cachee : on l'allume par le vrai geste (Ma liste > Reglages > 7 appuis sur la version > « Nouvelle interface »). Rien n'est ajoute a l'app pour cela.
Les mots cherches a l'ecran sont lus dans app/src/main/res : un texte change ne casse pas l'essai.
Chaque verification ratee garde une capture, l'ecran lu et le journal, puis l'essai continue. Rapport : rapport.json et LISEZ-MOI.txt. Code de sortie 1 s'il y a un echec.
« non verifie » : ce que ce telephone ne peut pas montrer (YouTube refuse souvent les serveurs de GitHub). Jamais compte comme reussi.

Lecons : le catalogue publie s'il arrive ; sinon 36 vraies lecons (docs/refonte/echantillon.csv) sont deposees dans la base de l'app, et le rapport le dit.
Une lecon est « deja telechargee » : un fichier SILENCIEUX fabrique ici, jamais un son de YouTube. Elle sert a essayer le lecteur sans YouTube.
La logique de ce fichier s'essaie sans telephone : python3 tests/phone/test_nouvelle.py"""
import csv, hashlib, json, os, re, shutil, sqlite3, statistics, subprocess, sys, time, traceback, unicodedata, uuid, wave
import xml.etree.ElementTree as ET

APK, PKG, OUT = sys.argv[1:4]
ICI = os.path.dirname(os.path.abspath(__file__)); DEPOT = os.path.dirname(os.path.dirname(ICI))
DATA = f"/data/data/{PKG}"
LIMITE = float(os.environ.get("MINUTES", "65")) * 60  # au-dela, le reste est dit « pas essaye »
LIEN = "https://youtu.be/"
PAS_AU_CATALOGUE = "mo7TSY0ySdM"                       # la lecon de essai.py : l'app doit demander a YouTube de quelle chaine elle est
os.makedirs(OUT, exist_ok=True)
T0, R, MESURES = time.time(), [], {}
etape_en_cours, num, langue = "", 0, "fr"

# ---------------------------------------------------------------- les mots de l'app

def net(s): return re.sub(r"\s+", " ", "".join(c for c in s if unicodedata.category(c) != "Cf")).strip()  # sans les signes invisibles de sens
def mots(dossier):
    M = {}
    for f in sorted(os.listdir(d := f"{DEPOT}/app/src/main/res/{dossier}")):
        if f.startswith("strings"):
            for n in ET.parse(f"{d}/{f}").getroot():
                x = lambda e: "".join(e.itertext()).replace("\\n", "\n").replace("\\'", "'").replace('\\"', '"').strip('"')
                if n.tag == "string": M[n.get("name")] = x(n)
                if n.tag == "plurals": M[n.get("name")] = [x(i) for i in n]
    return M
MOTS = {"en": mots("values"), "fr": mots("values-fr"), "ar": mots("values-ar")}
def motif(cle):
    """L'expression qui reconnait un texte de l'app ; %1$s devient « n'importe quoi ». Une cle inconnue arrete tout : l'essai est a mettre a jour."""
    v = MOTS[langue].get(cle) or MOTS["en"][cle]
    un = lambda t: ".+?".join(re.escape(net(p).replace("%%", "%")).join(("\\ *" if p[:1].isspace() else "", "\\ *" if p[-1:].isspace() else "")) for p in re.split(r"%\d*\$?[sd]", t))
    return re.compile("|".join(un(t) for t in (v if isinstance(v, list) else [v])))
def dit(cle): return net(MOTS[langue].get(cle) or MOTS["en"][cle])

# ---------------------------------------------------------------- le telephone

def adb(*a, t=60, raw=False):
    try: r = subprocess.run(["adb", *a], capture_output=True, timeout=t)
    except subprocess.TimeoutExpired: return b"" if raw else ""
    return r.stdout if raw else (r.stdout + r.stderr).decode("utf8", "replace")
def sh(c, t=60): return adb("shell", c, t=t)
def souffler(s): time.sleep(s)  # le temps qu'un geste parte ; ce qu'on attend VRAIMENT passe par attendre()
def attendre(quoi, s):
    """Demande jusqu'a obtenir oui (la reponse est rendue), [s] secondes au plus. Au moins deux essais."""
    fin, n = time.time() + s, 0
    while True:
        r = quoi(); n += 1
        if r or n > 1 and time.time() > fin: return r
        souffler(1)
def note(t): print(f"[{time.time() - T0:5.0f} s] {t}", flush=True)
def nom(t): return re.sub(r"[^a-z0-9]+", "-", unicodedata.normalize("NFKD", t.lower()).encode("ascii", "ignore").decode()).strip("-")[:50]
def capture(n):
    """Rend (fichier, l'ecran est couche ?)."""
    global num
    num += 1; d = adb("exec-out", "screencap", "-p", raw=True); f = f"{num:02d}-{nom(n)}.png"
    if d[:4] != b"\x89PNG": return None, False
    open(f"{OUT}/{f}", "wb").write(d); return f, int.from_bytes(d[16:20], "big") > int.from_bytes(d[20:24], "big")
def clarte():
    """0 (noir) a 255 (blanc), sur quelques milliers de points."""
    d = adb("exec-out", "screencap", raw=True); p = d[16:]
    v = [sum(p[i:i + 3]) / 3 for i in range(0, len(p) - 4, 4 * 997)]
    return statistics.mean(v) if v else -1

class Bout:
    """Un texte (ou le nom d'un bouton) a l'ecran."""
    def __init__(s, texte, cadre, choisi): s.texte, (s.x1, s.y1, s.x2, s.y2), s.choisi = net(texte), cadre, choisi
    x = property(lambda s: (s.x1 + s.x2) // 2); y = property(lambda s: (s.y1 + s.y2) // 2)
dernier_xml, dit_dump, lancement, LARGE, HAUT = "", "", "", 1080, 2400
def ecran():
    """Tout ce que Durus montre. Vide si l'ecran bouge encore : celui qui attend relit."""
    global dernier_xml, dit_dump, LARGE, HAUT
    dit_dump = sh("rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml", 40); s = adb("exec-out", "cat", "/sdcard/u.xml", raw=True).decode("utf8", "replace")
    try: racine = ET.fromstring(s[s.find("<?xml"):s.rfind(">") + 1])
    except ET.ParseError: return []
    dernier_xml, L = s, []
    def lire(n, choisi):
        c = list(map(int, re.findall(r"-?\d+", n.get("bounds", "")))) or [0, 0, 0, 0]
        choisi = choisi or "true" in (n.get("selected"), n.get("checked"))
        if n.get("resource-id") == "android:id/aerr_wait": sh(f"input tap {(c[0] + c[2]) // 2} {(c[1] + c[3]) // 2}")  # « … ne repond pas » : une autre app, Attendre
        if n.get("package") == PKG and c[2] > c[0] and c[3] > c[1]:
            L.extend(Bout(n.get(a), c, choisi) for a in ("text", "content-desc") if n.get(a, "").strip())
        for e in n: lire(e, choisi)
    lire(racine, False)
    un = next((n for n in racine.iter("node") if n.get("package") == PKG), None)
    if un is not None: _, _, LARGE, HAUT = map(int, re.findall(r"-?\d+", un.get("bounds")))
    return L
def cherche(quoi, L=None):
    """[quoi] : une cle de strings.xml, ou un motif. Le texte entier doit convenir."""
    m = motif(quoi) if isinstance(quoi, str) else quoi
    return [b for b in (ecran() if L is None else L) if m.fullmatch(b.texte)]
def exact(t): return re.compile(re.escape(net(t)))
def voir(*quoi, s=20):
    """Attend l'un de ces textes ; rend le bout trouve, ou None."""
    def un():
        L = ecran(); return next((b for q in quoi for b in cherche(q, L)), None)
    return attendre(un, s)
def toucher(b): sh(f"input tap {b.x} {b.y}"); souffler(1)
def zone():
    """(haut, bas) de ce qui defile sur le dernier ecran lu : sous un film ou au-dessus du petit lecteur, un geste a cote ne fait rien. None : rien ne defile."""
    try: C = [list(map(int, re.findall(r"-?\d+", n.get("bounds")))) for n in ET.fromstring(dernier_xml[dernier_xml.find("<?xml"):]).iter("node") if n.get("scrollable") == "true" and n.get("package") == PKG]
    except ET.ParseError: return None
    c = max(C, key=lambda c: (c[2] - c[0]) * (c[3] - c[1]), default=None)
    return (c[1], c[3]) if c and c[3] - c[1] > HAUT // 8 else None
def glisser(sens=1, vite=700, partout=False):
    """[partout] : toujours le meme geste, pour les mesures."""
    x, a, b = LARGE // 20, HAUT * 3 // 4, HAUT * 2 // 5  # au bord : pas sur une rangee qui defile de cote
    if not partout and (z := zone()): a, b = min(a, z[1] - (z[1] - z[0]) // 8), max(b, z[0] + (z[1] - z[0]) // 8)
    if sens < 0: a, b = b, a
    sh(f"input swipe {x} {a} {x} {b} {vite}"); souffler(0.8)
def trouver(quoi, fois=14, sens=1, note_=None):
    """Comme voir(), en faisant defiler jusqu'au bout. [note_] recoit chaque ecran lu."""
    b, avant = voir(quoi, s=6), None
    for _ in range(fois):
        L = ecran(); b = next(iter(cherche(quoi, L)), None)
        if note_ is not None: note_ += [x.texte for x in L]
        # Sous la barre des onglets ou colle au bord, un appui irait a cote.
        if b and HAUT * 0.05 < b.y < HAUT * 0.88: return b
        tout = [(x.texte, x.y) for x in L]
        if L and tout == avant: return b
        avant = tout; glisser(sens)
    return b
def retour(): sh("input keyevent 4"); souffler(1)
def devant(): return PKG in sh("dumpsys activity activities | grep -E 'topResumedActivity|mResumedActivity'")
def vivant(): return sh(f"pidof {PKG}").strip()
def ouvrir():
    global lancement
    t = time.time(); r = sh(f"am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {PKG}/.ui.MainActivity", 90)
    lancement = f"am start -W, {time.time() - t:.0f} s : {r.strip() or 'aucune reponse'}"; return r
def fermer(): sh("input keyevent 3"); souffler(3); sh(f"am force-stop {PKG}"); attendre(lambda: not vivant(), 10)  # Accueil d'abord : tout est ecrit
def reseau(oui): [sh(f"svc {x} {'enable' if oui else 'disable'}") for x in ("wifi", "data")]; calme()
def calme(): sh("timeout 60 am wait-for-broadcast-idle", 70)  # Android a du retard apres un changement de reseau ou de taille
def animations(oui): [sh(f"settings put global {x} {int(oui)}") for x in ("window_animation_scale", "transition_animation_scale", "animator_duration_scale")]
def plantage():
    c = adb("logcat", "-d", "-b", "crash"); c = c[-3000:] if f"Process: {PKG}" in c else ""
    return c + "\n".join(l for l in adb("logcat", "-d").splitlines() if f"ANR in {PKG}" in l)
def lecteur():
    """(joue, pause, place en ms, titre) : ce que l'app dit a Android, donc a la notification et a l'ecran verrouille."""
    b = sh("dumpsys media_session").split("package=" + PKG); b = b[1][:3000] if len(b) > 1 else ""
    s, p, t = re.search(r"state=(?:[A-Z_]+\()?(\d+)", b), re.search(r"position=(-?\d+)", b), re.search(r"description=([^\n]*)", b)
    return s is not None and s[1] == "3", s is not None and s[1] == "2", int(p[1]) if p else 0, net(t[1]) if t else ""
def media(touche): sh(f"cmd media_session dispatch {touche}"); souffler(1)

# ---------------------------------------------------------------- le rapport

class Stop(Exception): pass
INCONNU = object()
def verifie(quoi, ok, detail="", photo=None):
    """ok : quelque chose = bon ; rien = echec ; INCONNU = « non verifie » (le detail dit pourquoi)."""
    ok = None if ok is INCONNU else bool(ok)
    f = photo or (capture(f"echec-{quoi}")[0] if ok is False else None)
    if ok is False:
        base = f"{OUT}/{(f or f'{num:02d}-echec').removesuffix('.png')}"
        global dernier_xml
        dernier_xml = ""; ecran()  # jamais l'ecran d'une etape d'avant a la place de celui qu'on ne sait pas lire
        open(base + ".xml", "w").write(dernier_xml or f"ecran illisible : {dit_dump.strip()}")
        open(base + ".etat", "w").write(etat_app())
        open(base + ".log", "w").write("\n".join([l for l in adb("logcat", "-d", "-v", "time").splitlines() if "AccessibilityNodeInfoDumper" not in l][-3000:]))
    R.append({"etape": etape_en_cours, "verification": quoi, "ok": ok, "detail": str(detail)[:1500], "capture": f})
    note(f"{'--   ' if ok is None else 'OK   ' if ok else 'ECHEC'} {etape_en_cours} : {quoi} {str(detail)[:300]}")
    return ok
def etat_app():
    """Pour une app qui ne s'ouvre pas : le dernier lancement, ou en est son fil principal, et ses lignes du journal (le .log n'a que la fin)."""
    p = vivant().split()
    L = [l for l in adb("logcat", "-d", "-v", "threadtime").splitlines() if PKG in l or "ActivityTaskManager" in l or p and l.split()[2:3] == p[:1]]
    return "\n".join([lancement, f"pidof : {' '.join(p) or 'processus absent'}", sh("dumpsys activity activities | grep -E 'ResumedActivity|reportedDrawn|nowVisible|mLaunching'"),
                      "--- fils Java", sh(f"debuggerd -j {p[0]}", 40) if p else "", "--- journal de l'app", *L[-3000:]])
def il_faut(quoi, ok, detail=""):
    """La suite de l'etape n'a pas de sens sans cela."""
    if not verifie(quoi, bool(ok), detail): raise Stop
    return ok
def montre(quoi, cle, s=20, titre=None):
    """Attend un texte, garde toujours une capture : c'est elle qu'une personne regarde ensuite."""
    b = voir(cle, s=s); f = capture(titre or quoi)[0]
    il_faut(quoi, b, "" if b else f"cherche « {dit(cle) if isinstance(cle, str) else cle.pattern} », vu : {[x.texte for x in ecran()][:25]}")
    R[-1]["capture"] = R[-1]["capture"] or f
    return b
def appuyer(cle, s=20, loin=False):
    b = trouver(cle) if loin else voir(cle, s=s)
    if not b: il_faut(f"le bouton « {dit(cle) if isinstance(cle, str) else cle.pattern} » est la", False, [x.texte for x in ecran()][:25])
    toucher(b); return b

ETAPES = []
def etape(titre, remettre=None):
    def poser(f): ETAPES.append((titre, f, remettre)); return f
    return poser
def essayer(titre, f, remettre):
    global etape_en_cours
    etape_en_cours = titre
    if time.time() - T0 > LIMITE: return verifie("essaye", False, "le temps est ecoule : pas essaye")
    note(f"== {titre}"); adb("logcat", "-b", "all", "-c")
    try: f()
    except Stop: pass
    except Exception: verifie("l'essai lui-meme", False, traceback.format_exc()[-1200:])
    try:
        if remettre: remettre()
    except Exception: verifie("remettre le telephone comme avant", False, traceback.format_exc()[-1200:])
    p = plantage(); verifie("ni plantage ni blocage", not p, p)
def finir():
    animations(True); reseau(True); n = sum(r["ok"] is False for r in R); u = sum(r["ok"] is None for r in R)
    json.dump({"reussi": n == 0, "echecs": n, "non_verifies": u, "mesures": MESURES, "verifications": R}, open(f"{OUT}/rapport.json", "w"), ensure_ascii=False, indent=1)
    L, avant = [f"Nouvelle interface : {'REUSSI' if n == 0 else f'{n} ECHEC(S)'}, {sum(r['ok'] is True for r in R)} verifications bonnes, {u} non verifiees"], None
    for r in R:
        if r["etape"] != avant: avant = r["etape"]; L += ["", avant]
        L.append(f"  {'non verifie' if r['ok'] is None else 'OK' if r['ok'] else 'ECHEC'} : {r['verification']}{'  [' + r['capture'] + ']' if r['capture'] else ''}" + (f"\n      {r['detail']}" if r["detail"] and r["ok"] is not True else ""))
    L += ["", "Mesures (telephone virtuel sans carte graphique : a comparer entre elles, pas a un vrai telephone)"] + [f"  {k} : {json.dumps(v, ensure_ascii=False)}" for k, v in MESURES.items()]
    open(f"{OUT}/LISEZ-MOI.txt", "w").write("\n".join(L) + "\n"); print("\n".join(L), flush=True); return n

# ---------------------------------------------------------------- les bases

def tirer(chemin, vers):
    """Copie une base de l'app (fermee), journal compris, en un seul fichier."""
    for f in (vers, vers + "-wal"):
        if os.path.exists(f): os.remove(f)
    for bout in ("", "-wal"):
        if "No such" not in sh(f"ls {DATA}/{chemin}{bout}"): adb("pull", f"{DATA}/{chemin}{bout}", vers + bout)
    if not os.path.exists(vers): return False
    db = sqlite3.connect(vers); db.execute("PRAGMA wal_checkpoint(TRUNCATE)"); db.execute("PRAGMA journal_mode=DELETE"); db.close(); return True
def poser(local, chemin):
    """Le contenu seul est remplace : le fichier garde son proprietaire et ses droits. S'il est nouveau, on les lui donne."""
    adb("push", local, "/data/local/tmp/essai.bin", t=120); uid = sh(f"stat -c %u {DATA}").strip()
    sh(f"cat /data/local/tmp/essai.bin > {DATA}/{chemin}; rm -f {DATA}/{chemin}-wal {DATA}/{chemin}-shm /data/local/tmp/essai.bin; chown {uid}:{uid} {DATA}/{chemin}; restorecon {DATA}/{chemin}")
CLES = {"user.db": {"progress": "video_id", "saved": "key", "plan": "id", "card": "guid", "word_known": "lemma", "list_ctx": "ctx_key", "download": "video_id", "journal": "day || ' ' || type || ' ' || ref"},
        "durus.db": {"progress": "video_id", "favorites": "key", "contexts": "key", "downloads": "video_id"}}
def donnees(n):
    """{table: {cle: ligne}} de la personne ; Durus est fermee pour cela."""
    fermer(); D = {}; os.makedirs(d := f"{OUT}/bases", exist_ok=True)
    for base, tables in CLES.items():
        if not tirer(f"databases/{base}", f := f"{d}/{n}-{base}"): raise RuntimeError(f"{base} ne se lit pas")
        db = sqlite3.connect(f); db.row_factory = sqlite3.Row
        for t, cle in tables.items(): D[f"{base} {t}"] = {str(l[0]): {k: l[k] for k in l.keys()[1:]} for l in db.execute(f"SELECT {cle} AS cle_, * FROM {t}")}
        db.close()
    return D
def rien_perdu(quoi, a, b):
    faux = [f"{t} {k} : {'perdu' if k not in b[t] else {c: (v, b[t][k][c]) for c, v in l.items() if b[t][k][c] != v}}" for t in a for k, l in a[t].items() if b[t].get(k) != l]
    verifie(quoi, not faux and any(a.values()), " ; ".join(faux[:6]) or {t: len(l) for t, l in a.items() if l})

def ranger(t):
    """La colonne « norm » : assez proche de TextNorm.kt pour chercher « tawhid » ou « pluie »."""
    t = "".join(c for c in unicodedata.normalize("NFKD", t.lower()) if unicodedata.category(c)[0] in "LNZ" or c in "-'’ ")
    return " ".join(re.sub(r"^(وال|بال|ال|لل)(?=..)", "", m) for m in re.split(r"[^\w]+", t.translate(str.maketrans("ةىٱ", "هيا"))) if m)
def vraies_lecons():
    """Les lecons de la maquette retrouvees dans l'echantillon : identifiant, chaine, titre et duree de YouTube ; titre francais traduit a la main."""
    lignes = list(csv.DictReader(open(f"{DEPOT}/docs/refonte/echantillon.csv", encoding="utf-8-sig")))
    d = json.load(open(f"{DEPOT}/app/src/test/resources/explore.json")); L = []
    for v in d["videos"]:
        m = [l for l in lignes if v["ar"].strip()[:40] in l["titre"]]
        if len(m) == 1: L.append({"id": m[0]["video_id"], "chaine": m[0]["channel_id"], "nom": m[0]["chaine"], "ar": m[0]["titre"], "fr": v["fr"], "s": int(m[0]["duree_s"]), "matiere": v["m"], "savant": v["s"], "vue": {"V": "scholar", "T": "text"}.get(v["c"]), "livre": v.get("b") if v.get("b") == "tawhid" else None, "n": v.get("n")})
    return L, {s["id"]: s for s in d["scholars"]}
LECONS, SAVANTS = vraies_lecons()
ICI_TEL = next(l for l in LECONS if l["fr"].startswith("La prière pour demander la pluie"))  # celle qui est « deja telechargee »
LIVRE = [l for l in LECONS if l["livre"]]
def matieres():
    t = open(f"{DEPOT}/app/src/main/java/com/durus/app/ui2/data/KnownSubjects.kt").read()
    return re.findall(r'subject\("(\w+)", "([^"]+)", "([^"]+)", "([^"]+)", "([^"]*)"\)', t)
def deposer_catalogue(f):
    db = sqlite3.connect(f)
    def mettre(t, **v): db.execute(f"INSERT OR REPLACE INTO {t}({', '.join(v)}) VALUES({', '.join('?' * len(v))})", list(v.values()))
    ids = {l["savant"] for l in LECONS}
    with db:
        for i, (m, fr, en, ar, pres) in enumerate(matieres()): mettre("subject", id=m, ord=i, fr=fr, en=en, ar=ar, near=json.dumps(pres.split()), picks="[]")
        for i, s in enumerate(sorted(ids)): mettre("scholar", id=s, ord=i, name_fr=SAVANTS[s]["fr"], name_ar=SAVANTS[s]["ar"], specialties="[]")
        for c in {l["chaine"]: l for l in LECONS}.values(): mettre("channel", id=c["chaine"], name=c["nom"], scholar_id=c["savant"], langs='["ar"]', n=sum(l["chaine"] == c["chaine"] for l in LECONS))
        for l in LECONS:
            mettre("video", id=l["id"], channel_id=l["chaine"], title=l["ar"], title_fr=l["fr"], duration_s=l["s"], visual=l["vue"], book_id=l["livre"], lesson_no=l["n"] if l["livre"] else None, subjects=json.dumps([l["matiere"]]), tr="[]", extra=0, norm=ranger(l["ar"] + " " + l["fr"]))
            mettre("video_subject", subject_id=l["matiere"], video_id=l["id"])
        s = f"{LIVRE[0]['chaine']}:tawhid"
        mettre("book", id="tawhid", ord=1, title_ar="كتاب التوحيد", title_fr="Kitâb at-Tawhîd", subject="aqida", level=1, links="[]")
        mettre("series", id=s, book_id="tawhid", channel_id=LIVRE[0]["chaine"], scholar_id=LIVRE[0]["savant"], lessons=len(LIVRE))
        for l in LIVRE: mettre("series_item", series_id=s, lesson_no=l["n"], video_id=l["id"])
        mettre("meta", key="version", value="1")  # en dernier : l'app croit au catalogue quand cette ligne est la
    db.close()
def deposer_telechargee(f):
    """Un fichier silencieux de la bonne duree, et comme texte le vrai titre arabe, coupe en deux."""
    son, texte = f"{OUT}/silence.wav", f"{OUT}/texte.vtt"
    with wave.open(son, "wb") as w: w.setnchannels(1); w.setsampwidth(1); w.setframerate(8000); w.writeframes(b"\x80" * 8000 * ICI_TEL["s"])
    titre = ICI_TEL["ar"].split(" - ")[0].split(); h = lambda s: f"{s // 3600:02d}:{s // 60 % 60:02d}:{s % 60:02d}.000"
    open(texte, "w").write("WEBVTT\n\n" + "\n".join(f"{h(s)} --> {h(s + 6)}\n{' '.join(titre[:2] if s // 6 % 2 == 0 else titre[2:])}\n" for s in range(0, ICI_TEL["s"] - 6, 6)))
    taille = os.path.getsize(son); poser(son, "files/essai.wav"); poser(texte, "files/essai.vtt"); os.remove(son); os.remove(texte)
    db = sqlite3.connect(f)
    with db: db.execute("INSERT OR REPLACE INTO downloads(video_id, title, channel_id, channel_name, duration, published, audio, subs, size, done, total, status, added, position) VALUES(?,?,?,?,?,0,?,?,0,?,?,'DONE',?,0)",
                        (ICI_TEL["id"], ICI_TEL["ar"], ICI_TEL["chaine"], ICI_TEL["nom"], ICI_TEL["s"], f"file://{DATA}/files/essai.wav", f"file://{DATA}/files/essai.vtt", taille, taille, int(time.time() * 1000)))
    db.close()
LE_LIVRE = exact("Kitâb at-Tawhîd")
CARTES = [("صلاه", "صلاة", "prière", "prayer", ICI_TEL), ("فضل", "فضل", "mérite", "merit", next(l for l in LECONS if l["fr"].startswith("Le mérite de l’aumône")))]
def deposer_cartes(f):
    db = sqlite3.connect(f); now = int(time.time() * 1000)
    with db:
        for lemme, mot, fr, en, l in CARTES:
            guid = str(uuid.UUID(bytes=hashlib.md5(f"durus:{lemme}".encode()).digest(), version=3))
            db.execute("INSERT INTO card(guid, lemma, surface, sense_en, sense_fr, sense_state, sentence_ar, sentence_tr, video_id, start_ms, end_ms, state, due_at, reps, lapses, created_at) VALUES(?,?,?,?,?,'ok',?,?,?,0,6000,'new',?,0,0,?)",
                       (guid, lemme, mot, en, fr, l["ar"].split(" - ")[0], l["fr"], l["id"], now - 1000, now - 1000))
    db.close()

# ---------------------------------------------------------------- se deplacer

def onglet(cle, L=None):
    """L'onglet du bas (le titre de l'ecran peut porter le meme mot, plus haut)."""
    b = cherche(cle, L); b = max(b, key=lambda x: x.y) if b else None
    return b if b and b.y > HAUT * 0.7 else None
def aller(cle):
    """Sur cet onglet, a sa premiere page, d'ou que l'on vienne. Un essai rate avant celui-ci ne le gene pas."""
    for essai in range(9):
        b = attendre(lambda: onglet(cle), 8 if essai in (0, 6) else 3)
        if b:
            for _ in range(3): toucher(b)  # l'onglet, sa premiere page, puis tout en haut : Explorer oublie la recherche
            if attendre(lambda: (o := onglet(cle)) and o.choisi, 10): return
        elif essai == 5: fermer(); ouvrir()
        else: retour(); devant() or ouvrir()
    il_faut(f"l'onglet « {dit(cle)} » s'ouvre", False, [x.texte for x in ecran()][:25])
def mon_fil():
    """Plus d'onglet depuis les sentiers : un bouton d'Aujourd'hui y mene."""
    aller("ui2_today"); appuyer("ui2_thread", loin=True); il_faut("« Mon fil » s'ouvre depuis Aujourd'hui", voir("ui2_thread_coming"))
ONGLETS = ("ui2_today", "ui2_paths_title", "ui2_tab_shorts", "ui2_words", "ui2_explore")
def depuis_explorer(mot, titre):
    """Cherche une lecon et l'ouvre, comme une personne."""
    aller("ui2_explore"); appuyer("ui2_search_hint"); sh(f"input text {mot}"); souffler(1); sh("input keyevent 66")
    b = trouver(exact(titre)); il_faut(f"« {mot} » trouve la lecon", b, titre if not b else ""); toucher(b)
def rayon(cle):
    aller("ui2_explore"); appuyer(cle, loin=True); il_faut(f"le rayon « {dit(cle)} » s'ouvre", voir("ui2_back"))  # Explorer montre aussi des noms : on attend de l'avoir quitte
def reglages(): aller("ui2_today"); appuyer(re.compile("|".join((motif("ui2_settings").pattern, motif("ui2_set_with_update").pattern)))); il_faut("Reglages s'ouvre", voir("ui2_set_language"))
def choisir(cle):
    reglages(); b = trouver(cle); il_faut(f"Reglages propose « {b.texte if b else cle} »", b); toucher(b)
def allumer():
    """Le vrai geste, depuis l'ancienne interface."""
    if b := voir("my_list", s=20): toucher(b)
    appuyer("settings")
    for _ in range(4):
        if trouver("version_trial", 20): break
        v = trouver("version", 20); il_faut("ancienne interface : la version est ecrite en bas des Reglages", v)
        sh("for i in 1 2 3 4 5 6 7; do cmd input tap %d %d; done" % (v.x, v.y)); souffler(2)  # une seule commande : moins d'une seconde entre deux appuis
    b = trouver("ui2_try_title"); il_faut("7 appuis sur la version montrent « Nouvelle interface »", b); toucher(b)
def eteindre():
    reglages(); b = trouver("ui2_leave"); capture("reglages-bas"); il_faut("Reglages propose de revenir a l'ancienne interface", b); toucher(b)
    montre("l'ancienne interface est revenue", "my_list", 40)
def depart(langue_="fr"):
    # « pm clear » retire la tache ; 1 s apres (« Destroy timeout of remove-task »), Android tue tout processus de Durus,
    # meme celui qu'on vient de relancer : « failed to attach », l'app reste au logo. Fermer avant, puis laisser passer.
    fermer(); sh(f"pm clear {PKG}"); souffler(5); sh(f"pm grant {PKG} android.permission.POST_NOTIFICATIONS"); sh(f"cmd locale set-app-locales {PKG} --locales {langue_}"); calme(); ouvrir()
    if b := voir("skip", s=60): toucher(b)
def ancienne_deja_la(): return voir("my_list", s=30)

# ---------------------------------------------------------------- les etapes

@etape("01 Allumer")
def _():
    depart(); il_faut("l'ancienne interface s'ouvre", ancienne_deja_la()); verifie("la nouvelle interface est cachee au depart", not cherche("ui2_explore"))
    allumer(); il_faut("la nouvelle interface s'affiche", voir("ui2_welcome_title", "ui2_explore", s=40))

@etape("02 Bienvenue")
def _():
    montre("la premiere page", "ui2_welcome_title", 40, "bienvenue"); appuyer("ui2_welcome_level_1")
    verifie("« Je debute » reste choisi", attendre(lambda: any(b.choisi for b in cherche("ui2_welcome_level_1")), 10)); capture("bienvenue-choisi")
    appuyer("ui2_welcome_go"); il_faut("« Commencer » mene a Aujourd'hui", attendre(lambda: (o := onglet("ui2_today")) and o.choisi, 20))
    fermer(); ouvrir(); il_faut("elle ne revient pas", attendre(lambda: onglet("ui2_today"), 30) and not cherche("ui2_welcome_title"))

@etape("03 Les lecons arrivent")
def _():
    aller("ui2_today"); capture("aujourdhui-premier-jour")
    ici = attendre(lambda: any(cherche(k) for k in ("ui2_day_watch", "ui2_day_watch_plain")), 60)
    verifie("le catalogue publie est arrive", True if ici else INCONNU, "" if ici else "pas de catalogue publie pour cette app : 36 vraies lecons de docs/refonte/echantillon.csv sont deposees dans sa base")
    fermer(); f = f"{OUT}/depot.db"
    if not ici: il_faut("catalog.db existe", tirer("databases/catalog.db", f)); deposer_catalogue(f); poser(f, "databases/catalog.db")
    il_faut("durus.db existe", tirer("databases/durus.db", f)); deposer_telechargee(f); poser(f, "databases/durus.db")
    il_faut("user.db existe", tirer("databases/user.db", f)); deposer_cartes(f); poser(f, "databases/user.db"); os.remove(f)
    ouvrir(); il_faut("les lecons sont la", voir("ui2_day_watch", "ui2_day_watch_plain", s=60))

@etape("04 Aujourd'hui")
def _():
    aller("ui2_today"); montre("une lecon est proposee", re.compile(motif("ui2_day_watch").pattern + "|" + motif("ui2_day_watch_plain").pattern), 30, "aujourdhui")
    appuyer("ui2_day_plan"); montre("« Prevoir » ouvre le choix du jour", "ui2_day_tomorrow", 10, "prevoir"); appuyer("ui2_day_tomorrow")
    il_faut("la feuille se ferme", attendre(lambda: onglet("ui2_today"), 10)); glisser(); capture("aujourdhui-suite")

def titres_du_tirage():
    aller("ui2_explore"); il_faut("un tirage est la", voir("ui2_discover", s=40)); vus = []
    fin = trouver(re.compile("|".join(motif(k).pattern for k in ("ui2_draw_new", "ui2_draw_again"))), 40, note_=vus)
    return [t for t in dict.fromkeys(vus) if t in {net(l[k]) for l in LECONS for k in ("fr", "ar")}] or list(dict.fromkeys(vus)), fin
@etape("05 Explorer et tirage")
def _():
    aller("ui2_explore"); montre("Explorer montre un tirage", "ui2_discover", 40, "explorer"); un, fin = titres_du_tirage(); capture("tirage-fin")
    il_faut("la fin du tirage propose un nouveau tirage", fin); toucher(fin); voir("ui2_discover"); capture("tirage-nouveau"); deux, _ = titres_du_tirage()
    verifie("le nouveau tirage est different", un != deux, f"{un[:4]} / {deux[:4]}")

@etape("06 Filtre")
def _():
    aller("ui2_explore"); appuyer("ui2_filters"); montre("la feuille des filtres", "ui2_length_15", 10, "filtre"); appuyer("ui2_length_15")
    b = voir("ui2_see_lessons"); capture("filtre-choisi"); il_faut("le bouton dit combien de lecons", b)
    toucher(b); montre("le filtre reste ecrit au-dessus des resultats", "ui2_length_15", 10, "filtre-resultats"); appuyer("ui2_clear_all")
    verifie("« Tout effacer » revient au tirage", voir("ui2_discover"))

@etape("07 Matiere")
def _():
    m = max(matieres(), key=lambda m: sum(l["matiere"] == m[0] for l in LECONS)); aller("ui2_explore"); appuyer(exact(m[1])); appuyer("ui2_see_all"); montre("la page de la matiere", "ui2_subject", 20, "matiere")
    verifie("elle a des lecons", trouver("ui2_section_unseen") or trouver("ui2_section_new", sens=-1)); retour(); verifie("retour : Explorer", attendre(lambda: onglet("ui2_explore"), 10) and voir("ui2_see_all"))

@etape("08 Livre")
def _():
    rayon("ui2_books"); capture("livres"); b = voir(LE_LIVRE); il_faut("la liste des livres", b); toucher(b)
    montre("la page du livre", "ui2_book_follow", 20, "livre"); verifie("elle propose de commencer", voir("ui2_book_start", s=5)); appuyer("ui2_book_follow")
    verifie("« Suivre » reste allume", attendre(lambda: any(x.choisi for x in cherche("ui2_book_follow")), 10)); glisser(); capture("livre-lecons")

@etape("09 Savant")
def _():
    rayon("ui2_scholars"); capture("savants"); b = trouver(re.compile("Ibn [’']Outheymine")); il_faut("la liste des savants", b); toucher(b)
    il_faut("la page du savant a ses lecons", trouver("ui2_his_lessons")); capture("savant")

def ouvrir_telechargee():
    """La lecon « deja telechargee », en pause : un ecran qui bouge ne se lit pas."""
    depuis_explorer("pluie", ICI_TEL["fr"])
    il_faut("la lecon du telephone joue, sans YouTube", attendre(lambda: lecteur()[0], 40), lecteur()); capture("lecteur-joue")
    souffler(4); media("pause"); il_faut("elle avance, puis la pause l'arrete", attendre(lambda: (e := lecteur())[1] and e[2] > 1500, 10), lecteur())  # la place n'est juste qu'en pause
def quitter_lecteur(): media("pause"); aller("ui2_today")
COMPILATION = next(c for c in json.load(open(f"{DEPOT}/app/src/main/assets/compilations.json"))["items"] if c["id"] == "priere-1")
LECON_YOUTUBE = next(l for l in LECONS if l["fr"] == "Aimer le bien pour autrui")  # au catalogue, pas dans le telephone
def lien(id): sh(f"am start -a android.intent.action.VIEW -d {LIEN}{id} -p {PKG}"); souffler(1)
REFUS = ("ui2_play_refused", "ui2_play_gone", "ui2_play_no_network", "ui2_short_gone", "ui2_short_offline")
REPONSES = ("link_not_in_durus", "link_not_checked", "ui2_link_not_video", *REFUS)
@etape("9b Courts, Coran, compilations", quitter_lecteur)
def _():
    aller("ui2_explore"); appuyer("ui2_shorts", loin=True)
    def courts():
        if lecteur()[0]: media("pause")  # un ecran qui bouge ne se lit pas
        L = ecran(); return next((k for k in ("ui2_share", "ui2_short_none", "ui2_error") if cherche(k, L)), None)
    b = attendre(courts, 90); f = capture("courts")[0]; il_faut("Courts s'ouvre, avec un court ou une phrase claire", b and b != "ui2_error", b or [x.texte for x in ecran()][:20])
    verifie("un court est montre", True if b == "ui2_share" else INCONNU, "" if b == "ui2_share" else "aucun court n'est arrive de YouTube sur ce serveur", f)
    rayon("ui2_quran"); montre("Coran montre les recitateurs", "ui2_quran_reciters", 40, "coran"); appuyer("ui2_quran_hint"); sh("input text fatiha"); souffler(1); sh("input keyevent 66")
    b = montre("« fatiha » trouve la sourate", re.compile(r"Al-Fatiha.*"), 20, "coran-recherche"); toucher(b); montre("la sourate propose les recitateurs", "ui2_quran_listen", 20, "sourate")
    aller("ui2_today"); appuyer("ui2_quran", loin=True); montre("Coran s'ouvre depuis Aujourd'hui", "ui2_quran_reciters", 40, "coran-aujourdhui")
    b = trouver(exact("Al-Fatiha")); il_faut("la grille des sourates", b); toucher(b)  # un seul appui sur la sourate
    refus = ("ui2_quran_no_surah", "ui2_quran_failed", "ui2_quran_network", *REFUS)
    b = attendre(lambda: lecteur()[0] and "joue" or voir(*refus, s=1), 150); media("pause"); f = capture("coran-un-appui")[0]
    il_faut("un appui : la sourate joue, ou un message dit pourquoi", b, [x.texte for x in ecran()][:20])
    if b == "joue": verifie("le lecteur dit quelle sourate joue", cherche(re.compile(r".*1 · Al-Fatiha.*")), [x.texte for x in ecran()][:20], f)
    if b != "joue": verifie("ecouter une sourate", INCONNU, f"rien a jouer sur ce serveur : « {b.texte} »", f)
    rayon("ui2_compilations"); b = trouver(exact(COMPILATION["title_fr"])); capture("compilations"); il_faut("la liste des compilations", b); toucher(b); montre("la compilation", "ui2_comp_play", 20, "compilation")
    s = COMPILATION["segments"][0]; titre = s["label_fr"][:1].upper() + s["label_fr"][1:]; verifie("ses extraits ont leur titre et leur savant", trouver(exact(titre)) and cherche(exact(s["scholar"]))); trouver("ui2_comp_play", sens=-1); appuyer("ui2_comp_play")
    b = attendre(lambda: lecteur()[0] and "joue" or voir(*REFUS, s=1), 150); titre_dit = lecteur()[3]; media("pause"); f = capture("compilation-lecteur")[0]
    il_faut("l'extrait joue, ou un message dit pourquoi", b, [x.texte for x in ecran()][:20])
    if b == "joue": verifie("la notification porte le titre de l'extrait", titre_dit.startswith(net(titre)), titre_dit, f)
    else: verifie("ecouter un extrait", INCONNU, f"YouTube refuse ce serveur : « {b.texte} »", f)

@etape("10 Lecteur")
def _():
    ouvrir_telechargee(); montre("le lecteur", "ui2_player_small", 20, "lecteur"); L = ecran()
    verifie("un seul titre : liste, lecteur et notification", cherche(exact(ICI_TEL["fr"]), L) and lecteur()[3].startswith(net(ICI_TEL["fr"])), f"lecteur : {[b.texte for b in L][:12]} ; notification : {lecteur()[3]}")
    appuyer("ui2_player_small"); montre("le petit lecteur au-dessus des onglets", "ui2_close_player", 10, "petit-lecteur"); b = max(cherche(exact(ICI_TEL["fr"])), key=lambda b: b.y, default=None); il_faut("il porte le meme titre", b and b.y > HAUT * 0.7); toucher(b)
    verifie("il rouvre le grand", voir("ui2_player_small"))

@etape("11 Garder un passage", quitter_lecteur)
def _():
    if not voir("ui2_cards_add", s=5): ouvrir_telechargee()
    appuyer("ui2_cards_add"); titre = net(ICI_TEL["ar"].split(" - ")[0]).split()
    mot = attendre(lambda: next((b for m in titre for b in cherche(exact(m))), None), 40); f = capture("garder-passage")[0]
    il_faut("la feuille montre le texte de la lecon", mot, [b.texte for b in ecran()][:20]); R[-1]["capture"] = f
    attendre(lambda: not cherche("ui2_cards_add_translating"), 60)  # le bouton reste gris tant que la traduction n'est pas la
    b = attendre(lambda: next((b for k in ("ui2_cards_add_sentence", "ui2_cards_add_keep") for b in cherche(k)), None), 15); il_faut("un bouton pour garder", b); toucher(b)
    fait = voir("ui2_cards_add_done", s=10); capture("passage-garde")
    # Sans traduction, la phrase ne se garde pas encore : le bouton est gris, et l'ecran le dit.
    verifie("le passage est garde", True if fait else INCONNU if cherche("ui2_cards_add_no_translation") or cherche("ui2_cards_add_translating") else False, "" if fait else "la traduction de Google n'est pas venue sur ce serveur : la phrase ne peut pas etre gardee")
    if not fait and (x := voir("ui2_close", s=5)): toucher(x)

@etape("12 YouTube refuse", quitter_lecteur)
def _():
    lien(PAS_AU_CATALOGUE); b = voir("ui2_link_checking", *REPONSES, s=20); f = capture("lien-verifie")[0]
    verifie("un lien touche dehors a tout de suite une reponse dans Durus", b or lecteur()[0], [x.texte for x in ecran()][:20], f)
    b = attendre(lambda: lecteur()[0] and "joue" or voir(*REPONSES, s=1), 90); capture("lien-reponse")
    verifie("puis la lecon joue, ou une phrase dit pourquoi non", b, [x.texte for x in ecran()][:20])
    if b != "joue" and b and any(motif(k).fullmatch(b.texte) for k in REFUS): appuyer("ui2_player_small")
    elif b != "joue" and b: souffler(8); verifie("la reponse reste tant que personne ne l'a lue", cherche(exact(b.texte)))
    media("pause"); sh(f"am start -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT https://www.youtube.com/@canal -p {PKG}"); souffler(1)
    il_faut("un lien qui n'est pas une video recoit une phrase", voir("ui2_link_not_video", s=20)); capture("lien-pas-video"); appuyer("ui2_close"); verifie("« Fermer » enleve la phrase", attendre(lambda: (L := ecran()) and not cherche("ui2_link_not_video", L), 10))
    lien(LECON_YOUTUBE["id"])
    b = attendre(lambda: lecteur()[0] and "joue" or voir("ui2_play_refused", "ui2_play_gone", "ui2_play_no_network", s=1), 150); capture("youtube")
    il_faut("un lien YouTube joue, ou un message le dit", b, [x.texte for x in ecran()][:20])
    if b == "joue": return verifie("le message quand YouTube refuse", INCONNU, "YouTube a accepte ce serveur : le message n'a pas pu etre vu")
    il_faut("le message est celui de YouTube, pas « lecon disparue » ni « pas de reseau »", motif("ui2_play_refused").fullmatch(b.texte), b.texte)
    for k in ("ui2_retry", "ui2_play_tomorrow"): verifie(f"il propose « {dit(k)} »", voir(k, s=5))
    verifie("la lecon de secours est proposee", True if voir("ui2_play_official", s=3) else INCONNU, "le bouton n'apparait que si la lecon le permet")
    appuyer("ui2_retry"); verifie("« Reessayer » redonne un message, pas un ecran vide", attendre(lambda: lecteur()[0] or cherche("ui2_play_refused"), 150)); verifie("lecture d'une vraie lecon de YouTube", INCONNU, "YouTube refuse ce serveur : a voir sur un vrai telephone")

def reponses():
    """(les reponses donnees, l'etat de chaque carte), l'app restant ouverte."""
    if not tirer("databases/user.db", f := f"{OUT}/sans-regarder.db"): return None
    db = sqlite3.connect(f)
    try: return db.execute("SELECT id, rating, origin FROM review_log ORDER BY id").fetchall(), db.execute("SELECT guid, state, stability, difficulty, due_at, last_review_at, reps, lapses FROM card ORDER BY guid").fetchall()
    except sqlite3.DatabaseError: return None  # copiee pendant une ecriture : on relit
    finally: db.close()
def reglage(cle): return cle in sh(f"grep -ao {cle} {DATA}/files/datastore/*")
@etape("12b Sans regarder")
def _():
    """Avant les cartes : tout y est annule, les cartes de l'etape 13 sont donc intactes."""
    aller("ui2_words"); appuyer("ui2_words_review"); il_faut("une carte", voir("ui2_cards_see")); avant = attendre(reponses, 20); il_faut("la base se lit", avant)
    capture("sans-regarder-lien"); premiere = not reglage("card_eyes_free_known"); appuyer("ui2_eyes_link")
    # « Monte le son » : il attend, puis commence tout seul.
    if b := voir("ui2_eyes_louder", "ui2_eyes_got", "ui2_eyes_novoice", "ui2_eyes_nosound", s=60):
        if motif("ui2_eyes_louder").fullmatch(b.texte): capture("sans-regarder-son"); sh("cmd media_session volume --stream 3 --set 10")
    milieu = voir("ui2_eyes_got", "ui2_eyes_novoice", "ui2_eyes_nosound", s=30); capture("sans-regarder"); il_faut("le mode s'ouvre, ou dit ce qui manque", milieu)
    if not motif("ui2_eyes_got").fullmatch(milieu.texte):
        verifie("la feuille dit ce qui manque", True, milieu.texte); verifie("cliquer, reculer, sortir", INCONNU, f"ce telephone virtuel n'a pas la voix ou le son qu'il faut (« {milieu.texte} ») : a essayer sur un vrai telephone")
        retour(); verifie("la feuille se ferme, la carte est la", voir("ui2_cards_see")); retour(); return
    bas = voir("ui2_eyes_back"); il_faut("la zone du bas", bas)
    if premiere:
        # Un clic : « … pour entendre la reponse ». Puis rien, comme quelqu'un qui ne savait pas : « … Touche encore », bip, « ne fais rien », « la carte d'avant », toute seule.
        souffler(8); capture("sans-regarder-lecon")
        # Lent, ce telephone a pu laisser passer les trois consignes : elle est en pause, un clic la reprend.
        if voir("ui2_eyes_resume", "ui2_eyes_pause").texte == dit("ui2_eyes_resume"): toucher(milieu); souffler(3)
        toucher(milieu); verifie("la lecon continue seule et s'apprend sans second clic", attendre(lambda: reglage("card_eyes_free_known"), 60))
        r = attendre(reponses, 20); verifie("la petite lecon ne note rien", r == avant, r)
    def deux_clics():
        # Un clic pour entendre la reponse, un clic pour « Reussi ». Le second ne compte qu'une fois la reponse entendue : on recommence.
        toucher(milieu); toucher(milieu); r = reponses(); return r and any(o == "tap" for _, _, o in r[0]) and r
    r = attendre(deux_clics, 120); il_faut("deux clics : « Reussi », avec son origine, dans la base", r, reponses())
    def reculer(): toucher(bas); r = reponses(); return r and r[0] == avant[0] and r
    # Une carte a pu passer en silence pendant qu'on lisait la base : un clic par carte.
    r = attendre(reculer, 60); capture("sans-regarder-recule"); verifie("reculer : la reponse et l'etat de la carte sont annules", r and r[1] == avant[1], reponses())
    appuyer("ui2_eyes_close"); verifie("sortir : la carte, cote devant", voir("ui2_cards_see")); souffler(2); r = attendre(reponses, 20); verifie("rien d'autre n'est note", r == avant, r); retour()

@etape("13 Mots et cartes")
def _():
    aller("ui2_words"); montre("les mots gardes", "ui2_words_learn", 30, "mots"); verifie("un mot et son sens", cherche(exact("prière")) and cherche(exact("صلاة")), [b.texte for b in ecran()][:20])
    appuyer("ui2_words_review"); montre("une carte, le sens cache", "ui2_cards_see", 20, "carte")
    n = next((int(x[-1]) for b in cherche("ui2_cards_position") if (x := re.findall(r"\d+", b.texte))), len(CARTES))
    for i in range(n + 3):
        appuyer("ui2_cards_see"); b = voir("ui2_cards_know"); il_faut(f"carte {i + 1} : la reponse", b)
        if i == 0: capture("carte-reponse"); b = voir("ui2_cards_review_again")  # la premiere : « A revoir », elle doit revenir
        toucher(b)
        if not voir("ui2_cards_see", s=6): break
    capture("cartes-fin"); verifie("la carte « A revoir » est revenue", i + 1 == n + 1, f"{i + 1} reponses pour {n} cartes")
    aller("ui2_words"); verifie("Mots se rouvre", voir("ui2_words_learn", "ui2_words_known", s=15))

@etape("14 Mon fil")
def _():
    mon_fil(); montre("ce qui est a venir", "ui2_thread_coming", 20, "mon-fil"); appuyer("ui2_thread_books")
    verifie("le livre suivi est la", voir(LE_LIVRE), [b.texte for b in ecran()][:20], capture("mon-fil-livres")[0]); appuyer("ui2_thread_saved")
    verifie("la lecon telechargee est la, avec le meme titre", voir(exact(ICI_TEL["fr"])), [b.texte for b in ecran()][:20], capture("mon-fil-telecharges")[0]); appuyer("ui2_thread_done")
    souffler(2); capture("mon-fil-deja-fait"); verifie("« Deja fait » montre la ligne du temps", voir("ui2_thread_line", "ui2_thread_so_far", "ui2_thread_begins", s=15))

@etape("14b Sentiers")
def _():
    aller("ui2_paths_title"); montre("les sentiers prepares", "ui2_paths_all", 30, "sentiers")
    b = trouver("ui2_paths_wudu"); il_faut("le sentier des ablutions", b); toucher(b); montre("le sentier : son livre et son bouton", "ui2_paths_start", 20, "sentier")

@etape("15 Retour")
def _():
    aller("ui2_today")  # « Mon fil » est une page ouverte sur Aujourd'hui : revenir a sa premiere page avant de compter les retours
    rayon("ui2_books"); b = voir(LE_LIVRE); il_faut("la liste des livres", b); toucher(b); il_faut("le livre", voir("ui2_book_follow"))
    retour(); verifie("retour 1 : la liste des livres", voir(LE_LIVRE) and not cherche("ui2_book_follow")); retour(); verifie("retour 2 : Explorer", attendre(lambda: (o := onglet("ui2_explore")) and o.choisi, 10))
    retour(); verifie("retour 3 : Aujourd'hui", attendre(lambda: (o := onglet("ui2_today")) and o.choisi, 10)); retour(); verifie("retour 4 : on sort de Durus", attendre(lambda: not devant(), 10)); ouvrir()

def debout(): sh("settings put system user_rotation 0; wm user-rotation lock 0"); souffler(2); quitter_lecteur()
def couche(): sh("settings put system user_rotation 1; wm user-rotation lock 1"); souffler(3)
@etape("16 Rotation", debout)
def _():
    aller("ui2_explore"); couche(); L = attendre(lambda: cherche("ui2_explore"), 15); f, large = capture("couche-explorer"); verifie("couche : Explorer est toujours la", L and large, f"couche : {large}", f)
    debout(); ouvrir_telechargee(); place = lecteur()[2]; couche(); souffler(2); f, large = capture("couche-lecteur"); e = lecteur()
    verifie("couche : la lecon garde sa place, en pause", large and e[1] and abs(e[2] - place) < 3000, f"{place} -> {e}", f)

@etape("17 Coupure de reseau", lambda: (reseau(True), quitter_lecteur()))
def _():
    aller("ui2_explore"); reseau(False); montre("« Sans Internet » s'affiche", "ui2_offline_line", 40, "sans-internet"); ouvrir_telechargee(); media("play")
    verifie("la lecon telechargee joue sans reseau", attendre(lambda: lecteur()[0], 15)); media("pause"); aller("ui2_today"); capture("sans-internet-aujourdhui")
    lien(LECON_YOUTUBE["id"]); montre("une lecon de YouTube dit qu'il n'y a pas de reseau", "ui2_play_no_network", 60, "sans-internet-lecteur")
    reseau(True); aller("ui2_explore"); verifie("le reseau revient : la ligne s'en va seule", attendre(lambda: (L := ecran()) and not cherche("ui2_offline_line", L), 90))

@etape("18 Processus tue")
def _():
    rayon("ui2_books"); b = voir(LE_LIVRE); il_faut("la liste des livres", b); toucher(b); il_faut("le livre est ouvert", voir("ui2_book_follow"))
    pid = vivant(); sh("input keyevent 3"); attendre(lambda: not devant(), 10); souffler(4); sh(f"am kill {PKG}"); mort = attendre(lambda: vivant() != pid, 20)
    if not mort: sh(f"kill -9 {pid}"); mort = attendre(lambda: vivant() != pid, 10)  # un service la gardait ; Android fait pareil quand la memoire manque
    il_faut("Android a ferme Durus", mort); ouvrir(); montre("elle rouvre sur le meme livre", "ui2_book_follow", 40, "apres-processus-tue"); verifie("rien ne part seul", not lecteur()[0])

def theme_auto(): choisir("ui2_set_auto")
@etape("19 Sombre", theme_auto)
def _():
    choisir("ui2_set_light"); aller("ui2_today"); clair = clarte(); choisir("ui2_set_dark"); souffler(2); capture("sombre-reglages"); aller("ui2_today"); sombre = clarte()
    verifie("l'ecran devient sombre", 0 <= sombre < 90 < clair, f"clarte {clair:.0f} -> {sombre:.0f} sur 255", capture("sombre-aujourdhui")[0])
    aller("ui2_explore"); voir("ui2_discover"); capture("sombre-explorer"); ouvrir_telechargee(); capture("sombre-lecteur")

def en_francais():
    """Meme si le changement de langue a rate a mi-chemin."""
    global langue
    for langue in ("ar", "fr"):
        fermer(); ouvrir()
        if attendre(lambda: onglet("ui2_today"), 30): break
    if langue == "ar": choisir(exact("Français")); langue = "fr"
    il_faut("retour au francais", voir("ui2_today", "ui2_set_language", s=30))
@etape("20 Langue arabe", en_francais)
def _():
    global langue
    choisir(exact("العربية")); langue = "ar"; il_faut("les Reglages passent en arabe", voir("ui2_set_language", s=30)); capture("arabe-reglages"); aller("ui2_today"); capture("arabe-aujourdhui")
    L = ecran(); o = [onglet(k, L) for k in ONGLETS]; verifie("de droite a gauche", all(o) and [b.x for b in o] == sorted((b.x for b in o), reverse=True))
    depuis_explorer("pluie", ICI_TEL["ar"]); attendre(lambda: lecteur()[0], 40); media("pause"); voir("ui2_player_small"); L = ecran()
    verifie("un seul titre, l'original arabe : liste, lecteur et notification", cherche(exact(ICI_TEL["ar"]), L) and lecteur()[3].startswith(net(ICI_TEL["ar"])), f"notification : {lecteur()[3]}", capture("arabe-lecteur")[0])
    aller("ui2_explore"); voir("ui2_discover"); capture("arabe-explorer"); aller("ui2_words"); capture("arabe-mots"); aller("ui2_paths_title"); capture("arabe-sentiers"); mon_fil(); capture("arabe-mon-fil")

def tour(prefixe):
    """Les onglets, Mon fil, les Reglages et le lecteur : tout doit s'ouvrir, et le bouton principal etre entier a l'ecran."""
    for cle, principal_, attendu in (("ui2_today", "ui2_day_watch", re.compile("|".join(motif(k).pattern for k in ("ui2_day_watch", "ui2_day_watch_plain", "ui2_day_resume", "ui2_day_resume_piece")))), ("ui2_explore", "ui2_discover", "ui2_discover"), ("ui2_words", None, None), ("ui2_paths_title", None, None), ("ui2_thread", "ui2_thread_coming", "ui2_thread_coming")):
        mon_fil() if cle == "ui2_thread" else aller(cle); capture(f"{prefixe}-{nom(dit(cle))}")
        if attendu: b = trouver(attendu); verifie(f"{dit(cle)} : « {b.texte if b else dit(principal_)} » se lit en entier", b and b.x1 >= 0 and b.x2 <= LARGE)
    reglages(); capture(f"{prefixe}-reglages"); verifie("Reglages : le bas est accessible", trouver("ui2_leave", 25)); ouvrir_telechargee(); capture(f"{prefixe}-lecteur"); verifie("lecteur : « Garder ce passage » est accessible", trouver("ui2_cards_add"))
@etape("21 Texte a 200 %", lambda: (sh("settings put system font_scale 1.0"), souffler(3), quitter_lecteur()))
def _(): sh("settings put system font_scale 2.0"); souffler(4); tour("texte-200")
@etape("22 Petit ecran 320x640", lambda: (sh("wm size reset; wm density reset"), calme(), souffler(3), quitter_lecteur()))
def _(): sh("wm size 640x1280; wm density 320"); calme(); souffler(4); ouvrir(); tour("petit-ecran")

@etape("23 Retour a l'ancienne")
def _():
    a = donnees("avant-retour"); ouvrir(); eteindre(); aussi = "la nouvelle ne revient pas seule"; b = donnees("ancienne"); ouvrir(); verifie(aussi, ancienne_deja_la() and not cherche("ui2_explore"))
    rien_perdu("tout ce qui a ete fait dans la nouvelle est garde", a, b); allumer(); il_faut("elle se rallume", attendre(lambda: onglet("ui2_today"), 40)); c = donnees("rallumee"); rien_perdu("rallumee : tout est encore la", a, c)
    ouvrir(); mon_fil(); appuyer("ui2_thread_books"); verifie("rallumee : le livre suivi est toujours la", voir(LE_LIVRE))

# ---------------------------------------------------------------- une personne qui utilise deja Durus, et les mesures

def mesurer(n, page):
    """Le demarrage a froid (5 fois) et les images lentes, avec les memes gestes dans les deux interfaces. Regarde, pas juge."""
    animations(True); T = []
    for _ in range(6): fermer(); souffler(2); s = ouvrir(); t = re.search(r"TotalTime: (\d+)", s); T += [int(t[1])] if t and "COLD" in s else []
    m = MESURES[n] = {"demarrage_ms": T[1:], "demarrage_mediane_ms": statistics.median(T[1:]) if T[1:] else None}  # le premier rechauffe le telephone
    page(); souffler(3); sh(f"dumpsys gfxinfo {PKG} reset")
    for s in (1, 1, 1, 1, 1, 1, -1, -1, -1, -1, -1, -1): glisser(s, 250, partout=True)
    g = sh(f"dumpsys gfxinfo {PKG}"); v = lambda r: (x := re.search(r, g)) and x[1]
    m |= {"images": v(r"Total frames rendered: (\d+)"), "images_lentes": v(r"Janky frames: ([^\n]*)"), **{f"p{p}": v(rf"\n\s*{p}th percentile: (\w+)") for p in (50, 90, 99)}}
    capture(f"mesure-{n}"); animations(False); verifie(f"{n} : demarrage mesure", True if T[1:] else INCONNU, m); verifie(f"{n} : images mesurees", True if int(m["images"] or 0) > 60 else INCONNU, "" if int(m["images"] or 0) > 60 else f"trop peu d'images ({m['images']}) : la page ne defilait pas"); return m
def ma_liste():
    if b := ancienne_deja_la(): toucher(b); toucher(b)
    souffler(2); vus, avant = set(), None
    for _ in range(16):
        L = {b.texte for b in ecran()}
        if L and L == avant: break
        avant = L; vus |= L; glisser()
    return {t for t in vus if t in VIE}
VIE = {"A voir 1", "A voir 2", "A voir 3", "Aimee 1", "Aimee 2", "Playlist gardee", "Chaine Ibn Baz", "Chaine Raslan", "Lecon telechargee"}  # les titres d'essai de garde_tout.py
@etape("24 Une personne qui utilise deja Durus", lambda: animations(False))
def _():
    depart(); il_faut("l'ancienne interface s'ouvre", ancienne_deja_la()); fermer(); f = f"{OUT}/vie.db"; il_faut("durus.db existe", tirer("databases/durus.db", f))
    r = subprocess.run([sys.executable, f"{ICI}/garde_tout.py", "remplir", f], capture_output=True, text=True); il_faut("la vie d'essai est ecrite", r.returncode == 0, r.stderr[-800:])
    # Sans user.db ni reglages, comme quelqu'un qui vient de l'ancienne version : tout est repris de durus.db.
    poser(f, "databases/durus.db"); os.remove(f); sh(f"rm -f {DATA}/databases/user.db* {DATA}/files/datastore/*"); ouvrir(); avant = ma_liste(); capture("vie-ancienne")
    il_faut("Ma liste montre la vie d'essai", len(avant) >= 4, avant); mesurer("ancienne", lambda: toucher(voir("home", s=30)))
    a = donnees("vie-avant"); ouvrir(); allumer(); il_faut("la nouvelle interface s'ouvre", attendre(lambda: onglet("ui2_today"), 40)); verifie("pas de Bienvenue pour qui utilise deja Durus", not cherche("ui2_welcome_title")); capture("vie-aujourdhui")
    mon_fil(); verifie("Mon fil montre ce qui etait « a regarder plus tard »", trouver(exact("A voir 1")) or trouver(exact("A voir 3"), sens=-1)); capture("vie-mon-fil"); m = mesurer("nouvelle", lambda: aller("ui2_explore"))
    b = donnees("vie-nouvelle"); rien_perdu("rien n'est perdu en passant a la nouvelle", a, b); ouvrir(); eteindre(); apres = ma_liste(); capture("vie-retour")
    verifie("Ma liste montre la meme chose apres le retour", avant <= apres, f"disparu : {sorted(avant - apres)}"); rien_perdu("rien n'est perdu au retour", b, donnees("vie-retour"))

def principal():
    global etape_en_cours
    etape_en_cours = "00 Installer"; r = adb("install", "-r", "-g", APK, t=300); adb("root"); souffler(3); adb("wait-for-device")
    pret = verifie("l'app s'installe", "Success" in r, r.strip()[-300:]) and verifie("le telephone laisse lire les bases (adb root)", attendre(lambda: "uid=0" in sh("id"), 30))
    sh("settings put system accelerometer_rotation 0; settings put global hide_error_dialogs 1; settings put global heads_up_notifications_enabled 0"); animations(False)
    if pret:
        for e in ETAPES: essayer(*e)
    shutil.rmtree(f"{OUT}/bases", ignore_errors=True); return 1 if finir() else 0

if __name__ == "__main__": sys.exit(principal())
