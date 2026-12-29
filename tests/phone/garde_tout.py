#!/usr/bin/env python3
"""Essai « garde tout » : la mise a jour depuis la version de la famille (1.0.87 ou 1.0.109, variable FAMILLE) ne perd rien (ARCHITECTURE.md §4.5, §5.6).
  essayer <ancienne.apk> <nouvelle.apk> <sortie>         : sur le telephone virtuel branche (il faut « adb root »)
  remplir <durus.db>                                     : met la vie d'essai dans une base de la 1.0.87
  comparer <durus.db d'avant> <user.db> <settings.pb>    : la regle seule, sans telephone

Les donnees sont deposees dans la base que la 1.0.87 a creee elle-meme, puis la 1.0.87 est rouverte et doit les montrer. Par
l'interface seule c'est impossible : ecouter une lecon demande YouTube, qui refuse les serveurs de GitHub.
Rien ne sort du telephone : les adresses internet sont fermees a Durus seule, qui se croit pourtant en ligne."""
import json, os, re, shutil, sqlite3, subprocess, sys, time, zipfile
import xml.etree.ElementTree as ET

PKG = "com.durus.app"
# La version de depart : celle qui est sur les telephones (87 : la derniere d'avant ; 109 : publiee le 28/12).
FAMILLE = int(os.environ.get("FAMILLE", "87"))
DATA = f"/data/data/{PKG}"
JOUR = 86_400_000

# ---------------------------------------------------------------- la vie d'essai

def vie(now):
    """Une personne qui utilise Durus depuis un mois. [now] : ms ; toutes les dates sont avant."""
    raslan, baz = "UCbvwLzU45wgAHOqXRQoC11A", "UCQzFG9kQmPyIFQkFjz25lrw"
    url = lambda c: f"https://www.youtube.com/channel/{c}"
    def lecon(n, titre, ch=raslan, nom="Chaine Raslan", s=1800):
        return {"v": f"essai{n:06d}", "t": titre, "c": nom, "d": s, "ci": ch, "p": now - (400 - n % 300) * JOUR}
    livre = [lecon(i, f"شرح الأصول الثلاثة - الدرس {i} « l'essai » \"{i}\"") for i in range(1, 13)]
    chaine = [lecon(100 + i, f"Lecon de chaine {i}", baz, "Chaine Ibn Baz", 900 + i) for i in range(1, 41)]
    fini = [lecon(200 + i, f"شرح القواعد الأربع - {i}", baz, "Chaine Ibn Baz") for i in range(1, 5)]
    seules = [lecon(300 + i, f"Video seule {i}", s=2400) for i in range(1, 4)]
    tard = [lecon(400 + i, f"A voir {i}") for i in range(1, 4)]
    aimees = [lecon(500 + i, f"Aimee {i}") for i in range(1, 3)]
    bas = lecon(600, "Lecon telechargee")
    progress, contexts, t = {}, [], now - 30 * JOUR
    def vu(l, ms):
        nonlocal t
        t += 3_600_000; progress[l["v"]] = (ms, l["d"] * 1000, t); return t
    def liste(cle, titre, items, idx, ms, fin=False):
        for l in items[:idx]: vu(l, l["d"] * 1000)  # les precedentes : vues en entier
        at = vu(items[idx], ms)
        contexts.append((cle, titre, items, idx, ms, items[idx]["d"] * 1000, at, int(fin)))
    pl = "https://www.youtube.com/playlist?list="
    liste("pl:" + pl + "PLessaiFINI", "شرح القواعد الأربع", fini, 3, 1_800_000, True)
    liste("ch:" + url(baz), "Chaine Ibn Baz", chaine, 22, 333_000)
    for i, l in enumerate(seules): liste("v:" + l["v"], l["t"], [l], 0, 600_000 + i * 1000)
    liste("pl:" + pl + "PLessaiLIVRE", "شرح الأصول الثلاثة", livre, 4, 754_321)
    # Deux endroits gardaient la place d'une video : le plus recent gagne.
    v = seules[0]["v"]; progress[v] = (12_000, 2_400_000, progress[v][2] - 5000)
    fav = [(f"wl:{l['v']}", "WATCH_LATER", l["t"], l["c"], l["v"], 0, now - (20 - i) * JOUR) for i, l in enumerate(tard)] + \
          [(f"v:{l['v']}", "VIDEO", l["t"], l["c"], l["v"], 0, now - (10 - i) * JOUR) for i, l in enumerate(aimees)] + \
          [("ch:" + url(raslan), "CHANNEL", "Chaine Raslan", "", url(raslan), 0, now - 9 * JOUR),
           ("ch:" + url(baz), "CHANNEL", "Chaine Ibn Baz", "", url(baz), 0, now - 8 * JOUR),
           ("pl:" + pl + "PLessaiGARDE", "PLAYLIST", "Playlist gardee", "Chaine Raslan", pl + "PLessaiGARDE", 24, now - 7 * JOUR)]
    kv = {"app_language": "fr", "title_language": "", "theme": "DARK", "audio_only": "1", "sponsorblock": "0", "subtitle_language": "fr",
          "speed": "1.75", "speed_steps": "1.25,2.0", "max_quality": "480", "clip_end": "NEXT", "autoplay": "0", "gender": "FEMALE",
          "pref_scholars": "Mouhammad Sa'îd Raslân", "search_history": '["tawhid","الزواج"]', "onboarded": "1", "asked_notifications": "1",
          "asked_reopen": "1", "act_first": str(now - 30 * JOUR), "clips_seen": "essai000901,essai000902",
          "signals": json.dumps([{"k": "share", "id": seules[1]["v"], "t": seules[1]["t"], "c": "Chaine Raslan", "ci": raslan, "at": now - 5 * JOUR}])}
    for d in range(2, 25): kv[time.strftime("act:%Y-%m-%d", time.gmtime((now - d * JOUR) / 1000))] = str(300 + d * 7)
    return {"progress": progress, "contexts": contexts, "favorites": fav, "kv": kv, "bas": bas, "tard": tard,
            "chaines": [(url(raslan), raslan, "Chaine Raslan"), (url(baz), baz, "Chaine Ibn Baz")], "chaine": chaine, "livre": livre,
            "titres": [l["t"] for l in livre + chaine + fini + seules + tard + aimees + [bas]] + ["Chaine Raslan", "Chaine Ibn Baz", "Playlist gardee",
                       "شرح الأصول الثلاثة", "شرح القواعد الأربع"]}

SON = b"son d'essai " * 5000

def remplir(chemin, now=None):
    p = vie(now or int(time.time() * 1000) - 60_000)
    db = sqlite3.connect(chemin)
    version = db.execute("PRAGMA user_version").fetchone()[0]
    if version != 6: sys.exit(f"base version {version}, la 1.0.87 fait la 6")
    with db:
        for u, i, n in p["chaines"]: db.execute("INSERT OR REPLACE INTO channels(url, id, name, avatar) VALUES(?,?,?,NULL)", (u, i, n))
        for k, (pos, dur, at) in p["progress"].items(): db.execute("INSERT INTO progress(video_id, position, duration, updated) VALUES(?,?,?,?)", (k, pos, dur, at))
        for cle, titre, items, *reste in p["contexts"]:
            db.execute("INSERT INTO contexts(key, title, items, idx, position, duration, updated, finished) VALUES(?,?,?,?,?,?,?,?)",
                       (cle, titre, json.dumps(items, ensure_ascii=False), *reste))
        for f in p["favorites"]:
            db.execute("INSERT INTO favorites(key, kind, title, subtitle, ref, count, added) VALUES(?,?,?,?,?,?,?)", f)
        l = p["bas"]
        db.execute("INSERT INTO downloads(video_id, title, channel_id, channel_name, scholar, duration, published, audio, size, done, total, status, added, position) "
                   "VALUES(?,?,?,?,?,?,?,?,0,?,?,'DONE',?,0)", (l["v"], l["t"], l["ci"], l["c"], "Raslan", l["d"], l["p"],
                   f"file://{DATA}/files/essai.m4a", len(SON), len(SON), p["favorites"][0][6]))
        for k, v in p["kv"].items(): db.execute("INSERT OR REPLACE INTO kv(k, v) VALUES(?,?)", (k, v))
    db.execute("PRAGMA wal_checkpoint(TRUNCATE)"); db.execute("PRAGMA journal_mode=DELETE"); db.close()
    return p

# ---------------------------------------------------------------- lire et comparer les bases

def lignes(chemin, sql):
    db = sqlite3.connect(chemin)
    try: return db.execute(sql).fetchall()
    finally: db.close()

def reglages(chemin):
    """Le fichier de DataStore : { 1: [ { 1: nom, 2: { 5: texte } } ] } en protobuf."""
    if not os.path.exists(chemin): return {}
    def champs(b):
        i, out = 0, []
        def entier():
            nonlocal i
            n = s = 0
            while True:
                c = b[i]; i += 1; n |= (c & 127) << s; s += 7
                if c < 128: return n
        while i < len(b):
            tag = entier(); genre = tag & 7
            if genre == 0: v = entier()
            elif genre == 2: n = entier(); v = b[i:i + n]; i += n
            elif genre in (1, 5): n = 8 if genre == 1 else 4; v = b[i:i + n]; i += n
            else: raise ValueError(f"protobuf : genre {genre}")
            out.append((tag >> 3, v))
        return out
    R = {}
    for _, entree in champs(open(chemin, "rb").read()):
        e = dict(champs(entree)); v = dict(champs(e.get(2, b"")))
        if 5 in v: R[e[1].decode()] = v[5].decode()
    return R

def ancien(chemin):
    """Ce que la 1.0.87 sait de la personne."""
    pl = lambda u: (re.search(r"[?&]list=([\w-]+)", u) or [0, u])[1]
    ch = lambda u: (re.search(r"UC[\w-]{22}", u) or [u])[0]
    vus = {v: [p, d, u] for v, p, d, u in lignes(chemin, "SELECT video_id, position, duration, updated FROM progress")}
    L, finis = {}, set()
    for cle, titre, items, idx, pos, dur, at, fin in lignes(chemin, "SELECT key, title, items, idx, position, duration, updated, finished FROM contexts"):
        ids = [i["v"] for i in json.loads(items)]; L[cle] = (titre, tuple(ids), idx, fin)
        v = ids[idx]
        if pos > 0 and (v not in vus or at > vus[v][2]): vus[v] = [pos, dur, at]
        if fin: finis.add(v)
    kv = dict(lignes(chemin, "SELECT k, v FROM kv"))
    F = lignes(chemin, "SELECT kind, ref, title, count, added FROM favorites")
    return {
        "vues": {v: (p, d, int(v in finis or d > 0 and p * 10 >= d * 9)) for v, (p, d, _) in vus.items()},
        "listes": L,
        "a voir": {(r, a) for k, r, _, _, a in F if k == "WATCH_LATER"},
        "gardes": {(k.lower(), pl(r) if k == "PLAYLIST" else ch(r) if k == "CHANNEL" else r, t, c, a) for k, r, t, c, a in F if k != "WATCH_LATER"},
        "telechargements": {(v, a) for v, a in lignes(chemin, "SELECT video_id, audio FROM downloads WHERE status = 'DONE'")},
        "temps par jour": {k[4:]: int(v) for k, v in kv.items() if k.startswith("act:")},
        "partages et clips passes": {(s["id"], {"share": "shared", "clip": "watched"}[s["k"]]) for s in json.loads(kv.get("signals", "[]"))}
                                    | {(v, "skipped") for v in kv.get("clips_seen", "").split(",") if v},
        "reglages": kv,
    }

def nouveau(user, pb):
    listes = {}
    for cle, titre, idx, fin in lignes(user, "SELECT ctx_key, title, idx, finished FROM list_ctx"): listes[cle] = [titre, [], idx, fin]
    for cle, v in lignes(user, "SELECT ctx_key, video_id FROM list_item ORDER BY ctx_key, pos"): listes[cle][1].append(v)
    temps = {}
    for j, s in lignes(user, "SELECT day, SUM(seconds) FROM journal WHERE type = 'listen' GROUP BY day"): temps[j] = s
    return {
        "vues": {v: (p, d, f) for v, p, d, f in lignes(user, "SELECT video_id, position_ms, duration_ms, done FROM progress")},
        "listes": {k: (t, tuple(i), x, f) for k, (t, i, x, f) in listes.items()},
        "a voir": set(lignes(user, "SELECT video_id, created_at FROM plan WHERE state = 'todo'")),
        "gardes": set(lignes(user, "SELECT kind, ref, title, count, added_at FROM saved")),
        "telechargements": set(lignes(user, "SELECT video_id, legacy_path FROM download WHERE state = 'done'")),
        "temps par jour": temps,
        "partages et clips passes": set(lignes(user, "SELECT DISTINCT video_id, kind FROM signal WHERE kind IN ('shared', 'watched', 'skipped')")),
        "reglages": reglages(pb),
    }

def comparer(avant, apres, noms_reglages):
    """[(partie, juste ?, phrase)] : rien de moins, rien de plus, rien de change."""
    out = []
    for partie in avant:
        a, b = avant[partie], apres[partie]
        if partie == "reglages": a = {k: a[k] for k in noms_reglages}; b = {k: b.get(k) for k in a}
        if isinstance(a, dict):
            faux = [f"{k} : {a.get(k, 'absent')} -> {b.get(k, 'absent')}" for k in sorted(set(a) | set(b)) if a.get(k) != b.get(k)]
        else: faux = [f"perdu {x}" for x in sorted(a - b)] + [f"en trop {x}" for x in sorted(b - a)]
        out.append((partie, not faux and bool(a), f"{len(a)} gardes" if not faux else " ; ".join(x[:300] for x in faux[:6])))
    return out

SES_TABLES = {"progress": "video_id", "journal": "day, type, ref", "list_ctx": "ctx_key", "list_item": "ctx_key, pos", "plan": "video_id, created_at",
              "saved": "key", "download": "video_id", "signal": "video_id, kind, at"}
def contenu(user):
    """Toutes les lignes de la personne : la meme photo avant et apres une reouverture."""
    return {t: lignes(user, f"SELECT * FROM {t} ORDER BY {o}") for t, o in SES_TABLES.items()}

MIENS = lambda kv: [k for k in kv if not k.startswith("act:") and k not in ("signals", "clips_seen")]

if len(sys.argv) < 2 or sys.argv[1] not in ("essayer", "remplir", "comparer"): sys.exit(__doc__)
if sys.argv[1] == "remplir": remplir(sys.argv[2]); sys.exit()
if sys.argv[1] == "comparer":
    C = comparer(ancien(sys.argv[2]), nouveau(*sys.argv[3:5]), MIENS(vie(0)["kv"]))
    for partie, ok, phrase in C: print("OK   " if ok else "ECHEC", partie, ":", phrase)
    sys.exit(0 if all(c[1] for c in C) else 1)

# ---------------------------------------------------------------- le telephone

ANCIENNE, NOUVELLE, OUT = sys.argv[2:5]
os.makedirs(OUT, exist_ok=True)
t0, R, num = time.time(), [], 0

def adb(*a, t=120, raw=False):
    try: r = subprocess.run(["adb", *a], capture_output=True, timeout=t)
    except subprocess.TimeoutExpired: return b"" if raw else "delai depasse"
    return r.stdout if raw else (r.stdout + r.stderr).decode("utf8", "replace")
def sh(c, t=120): return adb("shell", c, t=t)
def note(m): print(f"{time.time() - t0:5.0f}s {m}", flush=True)
def dire(quoi, ok, detail=""):
    """ok = None : regarde, mais pas juge."""
    R.append({"verification": quoi, "ok": ok, "detail": str(detail)[:1500]})
    note(f"{'--' if ok is None else 'OK' if ok else 'ECHEC'} {quoi} {str(detail)[:400]}")
    return ok
def fin():
    n = sum(1 for r in R if r["ok"] is False); trace = adb("logcat", "-d", "-b", "crash")
    open(f"{OUT}/plantages.log", "w").write(trace[-60000:])
    open(f"{OUT}/durus.log", "w").write("\n".join(l for l in adb("logcat", "-d", "-v", "time").splitlines() if re.search(r"durus|SQLite|PackageManager", l, re.I))[-300000:])
    json.dump({"api": API, "reussi": n == 0, "verifications": R}, open(f"{OUT}/resultat.json", "w"), ensure_ascii=False, indent=1)
    open(f"{OUT}/LISEZ-MOI.txt", "w").write(f"Garde tout, Android API {API} : {'REUSSI' if n == 0 else f'{n} ECHEC(S)'}\n\n" + "\n".join(
        f"{'     ' if r['ok'] is None else 'OK   ' if r['ok'] else 'ECHEC'} {r['verification']}" + (f"\n        {r['detail']}" if r["detail"] else "") for r in R) + "\n")
    sys.exit(1 if n else 0)

def shot(n):
    global num
    num += 1; d = adb("exec-out", "screencap", "-p", raw=True)
    if d[:4] == b"\x89PNG": open(f"{OUT}/{num:02d}-{n}.png", "wb").write(d)
def ecran():
    """[(texte, x, y)] de Durus ; les fenetres d'Android en panne sont fermees."""
    for _ in range(4):
        sh("rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml", 40); s = adb("exec-out", "cat", "/sdcard/u.xml", raw=True).decode("utf8", "replace")
        try: root = ET.fromstring(s[s.find("<?xml"):s.rfind(">") + 1])
        except ET.ParseError: time.sleep(2); continue
        L, attendre = [], None
        for n in root.iter("node"):
            x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", n.get("bounds"))); m = ((x1 + x2) // 2, (y1 + y2) // 2)
            if n.get("resource-id") == "android:id/aerr_wait": attendre = m
            if n.get("package") == PKG:
                for a in ("text", "content-desc"):
                    if n.get(a): L.append((n.get(a).strip(), *m))
        if attendre: sh(f"input tap {attendre[0]} {attendre[1]}"); time.sleep(3); continue
        if L: return L
        time.sleep(2)
    return []
def trouve(texte, L=None): return next((n for n in (ecran() if L is None else L) if n[0] == texte), None)
def appuyer(texte, long=False, essais=4):
    for _ in range(essais):
        n = trouve(texte)
        if n:
            sh(f"input swipe {n[1]} {n[2]} {n[1]} {n[2]} 900" if long else f"input tap {n[1]} {n[2]}"); time.sleep(2); return True
        time.sleep(2)
    return False
def defiler():
    x, bas, h = L_ECRAN // 20, H_ECRAN * 3 // 4, H_ECRAN * 2 // 5  # au bord : pas sur une rangee qui defile de cote
    sh(f"input swipe {x} {bas} {x} {h} 700"); time.sleep(1.2)
def lancer():
    sh(f"am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {PKG}/.ui.MainActivity"); time.sleep(12)
    for t in ("OK", "Continue", "Continuer"):  # « Quoi de neuf » / « C'est a jour », apres une mise a jour
        if trouve(t): appuyer(t)
def fermer():
    """Comme une personne : Accueil, puis l'app enlevee ; tout est sur le disque."""
    sh("input keyevent 3"); time.sleep(4); sh(f"am force-stop {PKG}"); time.sleep(1)
def bases(n):
    """Copie des bases, app fermee : <sortie>/bases/<n>/."""
    d = f"{OUT}/bases/{n}"; shutil.rmtree(d, ignore_errors=True); os.makedirs(d)
    for f in ("databases/durus.db", "databases/user.db", "files/datastore/settings.preferences_pb"):
        for bout in ("", "-wal") if f.endswith(".db") else ("",):
            if "No such" not in sh(f"ls {DATA}/{f}{bout}"): adb("pull", f"{DATA}/{f}{bout}", f"{d}/{os.path.basename(f)}{bout}")
    for f in ("durus.db", "user.db"):
        if os.path.exists(f"{d}/{f}"):
            db = sqlite3.connect(f"{d}/{f}"); etat = db.execute("PRAGMA integrity_check").fetchone()[0]
            db.execute("PRAGMA wal_checkpoint(TRUNCATE)"); db.execute("PRAGMA journal_mode=DELETE"); db.close()
            if etat != "ok": dire(f"{n} : {f} est saine", False, etat)
    return d
def version(): return int((re.search(r"versionCode=(\d+)", sh(f"dumpsys package {PKG}")) or [0, 0])[1])
def installee_le(): return (re.search(r"firstInstallTime=(.*)", sh(f"dumpsys package {PKG}")) or [0, "?"])[1].strip()

def vu(n, titres):
    """Ce que montrent « Ma liste » et l'Accueil : les titres connus et les compteurs « 5/12 », « ✓ 4 »."""
    out = {}
    for onglet in ("Ma liste", "Accueil"):
        if not appuyer(onglet): dire(f"{n} : onglet {onglet}", False, [x[0] for x in ecran()][:30]); shot(f"{n}-sans-onglet"); out[onglet] = set(); continue
        appuyer(onglet); time.sleep(3)  # un second appui remonte tout en haut
        textes, avant = set(), None
        for i in range(14):
            L = {x[0] for x in ecran()}
            if i < 3 or L & titres - textes: shot(f"{n.replace(' ', '-')}-{onglet.replace(' ', '-').lower()}-{i}")
            if L == avant: break
            avant = L; textes |= L; defiler()
        out[onglet] = {t for t in textes if t in titres or re.fullmatch(r"\d+/\d+|✓ \d+", t)}
        appuyer(onglet)
    return out
def plantages(n):
    c = adb("logcat", "-d", "-b", "crash"); c = c[-1200:] if f"Process: {PKG}" in c else ""
    bloque = "\n".join(l for l in adb("logcat", "-d").splitlines() if f"ANR in {PKG}" in l)
    dire(f"{n} : ni plantage ni blocage", not c and not bloque, c + bloque)
def compare(n, d, attendu, noms):
    if not os.path.exists(f"{d}/user.db"): return dire(f"{n} : user.db existe", False)
    for partie, ok, phrase in comparer(attendu, nouveau(f"{d}/user.db", f"{d}/settings.preferences_pb"), noms): dire(f"{n} : user.db, {partie}", ok, phrase)
def meme_ecran(n, titres, avant, sans=frozenset()):
    """Lit les deux ecrans et les compare a [avant]. Une carte peut manquer pendant un defilement : lus une seconde fois avant de juger."""
    apres = vu(n, titres)
    if any(avant[o] - apres[o] - sans for o in avant):
        note("un texte manque : seconde lecture"); encore = vu(n + "-2", titres); apres = {o: apres[o] | encore[o] for o in apres}
    for onglet in avant:
        perdu = avant[onglet] - apres[onglet] - sans
        dire(f"{n} : l'ecran {onglet} montre la meme chose", not perdu and bool(avant[onglet]), f"disparu : {sorted(perdu)}" if perdu else f"{len(avant[onglet])} textes connus")
    return apres

API = int(sh("getprop ro.build.version.sdk").strip() or 0)
def essai():
    global L_ECRAN, H_ECRAN
    L_ECRAN, H_ECRAN = map(int, re.findall(r"(\d+)x(\d+)", sh("wm size"))[-1])
    adb("root"); time.sleep(3); adb("wait-for-device"); time.sleep(2)
    if not dire("Le telephone d'essai laisse lire les bases (adb root)", "uid=0" in sh("id"), sh("id").strip()): return
    sh("settings put system accelerometer_rotation 0; settings put global heads_up_notifications_enabled 0; settings put global hide_error_dialogs 1")
    # Un code d'avant la refonte, republie sous un numero neuf (retour en arriere) : pas de user.db, tout reste dans durus.db.
    with zipfile.ZipFile(NOUVELLE) as z: refonte = any(b"user.db" in z.read(f) for f in z.namelist() if re.fullmatch(r"classes\d*\.dex", f))

    # --- 1. la version de la famille, remplie
    adb("uninstall", PKG); r = adb("install", "-g", ANCIENNE, t=300)
    if not dire(f"1.0.{FAMILLE} : installee", "Success" in r and version() == FAMILLE, r.strip()[-300:]): return
    uid = (re.search(r"(?:userId|appId)=(\d+)", sh(f"dumpsys package {PKG}")) or [0, ""])[1]
    regle = lambda t, quoi: sh(f"{t} -I OUTPUT ! -o lo -m owner --uid-owner {uid} -j {quoi}").strip()
    ferme = [regle(t, "REJECT") and regle(t, "DROP") for t in ("iptables", "ip6tables")]
    if not uid or any(ferme): note(f"iptables : {ferme} ; wifi et donnees coupes"); sh("svc wifi disable; svc data disable")
    dire("Internet ferme a Durus (rien n'est envoye)", None, "adresse par adresse" if uid and not any(ferme) else "telephone hors ligne : l'Accueil est celui sans internet")
    lancer(); fermer(); d = bases("0-vide")
    if not dire(f"1.0.{FAMILLE} : a cree durus.db", os.path.exists(f"{d}/durus.db")): shot(f"1.0.{FAMILLE}-vide"); return
    now = int(sh("date +%s")) * 1000 - 60_000
    p = remplir(f"{d}/durus.db", now); titres = set(p["titres"]); noms = MIENS(p["kv"])
    open(f"{OUT}/essai.m4a", "wb").write(SON); adb("push", f"{OUT}/essai.m4a", "/data/local/tmp/essai.m4a"); os.remove(f"{OUT}/essai.m4a")
    adb("push", f"{d}/durus.db", "/data/local/tmp/durus.db")
    # Le contenu seul est remplace : le fichier garde son proprietaire et ses droits.
    sh(f"cat /data/local/tmp/durus.db > {DATA}/databases/durus.db; rm -f {DATA}/databases/durus.db-wal {DATA}/databases/durus.db-shm; "
       f"cp /data/local/tmp/essai.m4a {DATA}/files/essai.m4a; chown {uid}:{uid} {DATA}/files/essai.m4a; restorecon {DATA}/files/essai.m4a; rm /data/local/tmp/durus.db")
    lancer(); ecran_avant = vu(f"1.0.{FAMILLE}", titres)
    montre = set().union(*ecran_avant.values())
    dire(f"1.0.{FAMILLE} : montre la vie d'essai", {"A voir 3", "Aimee 2", "Playlist gardee", "Chaine Ibn Baz", "Lecon telechargee"} <= montre, sorted(montre))
    plantages(f"1.0.{FAMILLE}"); fermer(); d = bases("1-avant")
    avant = ancien(f"{d}/durus.db"); depose = ancien(f"{OUT}/bases/0-vide/durus.db")
    dire(f"1.0.{FAMILLE} : a garde ce qui a ete depose", all(avant[k] == depose[k] for k in avant if k != "reglages") and all(avant["reglages"].get(k) == p["kv"][k] for k in noms),
         {k: len(v) for k, v in avant.items()})

    # --- 2. la nouvelle version par-dessus
    date = installee_le(); r = adb("install", "-r", NOUVELLE, t=300); code = version()
    if not dire("Mise a jour : Android l'accepte par-dessus", "Success" in r and code > FAMILLE and installee_le() == date, f"version {code} ; {r.strip()[-300:]}"): return
    lancer(); shot("nouvelle-ouverture"); meme_ecran("Nouvelle version", titres, ecran_avant); plantages("Nouvelle version"); fermer(); d = bases("2-apres")
    if refonte: compare("Nouvelle version", d, avant, noms)
    reste = ancien(f"{d}/durus.db")
    dire("Nouvelle version : durus.db garde tout aussi (pour un retour)", all(avant[k] == reste[k] for k in avant if k != "reglages") and all(reste["reglages"].get(k) == avant["reglages"][k] for k in noms))

    # --- 3. fermee et rouverte deux fois : rien en double
    for i in (1, 2) if refonte else ():
        lancer(); fermer(); d2 = bases(f"3-rouverte-{i}")
        a, b = contenu(f"{d}/user.db"), contenu(f"{d2}/user.db")
        diff = {t: f"{len(a[t])} -> {len(b[t])} lignes ; {[x for x in b[t] if x not in a[t]][:2]}" for t in a if a[t] != b[t]}
        dire(f"Rouverte ({i}) : rien en double, rien de change", not diff, diff or {t: len(x) for t, x in b.items()})

    # --- 4. deux gestes dans la nouvelle version
    lancer(); cible = p["tard"][-1]  # la premiere carte de la rangee
    ok = appuyer("Ma liste")
    for _ in range(6):
        if trouve(cible["t"]): break
        defiler()
    ok = ok and appuyer(cible["t"], long=True); shot("menu")
    ok = ok and appuyer("La retirer de « À regarder plus tard »"); shot("retiree")
    dire("Geste : retirer une lecon de « A regarder plus tard »", ok, "" if ok else [x[0] for x in ecran()][:40])
    ok2 = appuyer("Ma liste") and appuyer("Réglages") and appuyer("Son uniquement par défaut"); shot("reglage")
    dire("Geste : eteindre « Son uniquement »", ok2, "" if ok2 else [x[0] for x in ecran()][:40]); fermer(); lancer(); fermer()
    d = bases("4-gestes"); attendu = ancien(f"{d}/durus.db")
    dire("Gestes : ecrits aussi dans durus.db", cible["v"] not in {v for v, _ in attendu["a voir"]} and len(attendu["a voir"]) == 2 and attendu["reglages"]["audio_only"] == "0",
         f"a voir {sorted(attendu['a voir'])}, audio_only {attendu['reglages']['audio_only']}")
    if refonte: compare("Apres les gestes et une reouverture", d, attendu, noms)

    # --- 5. revenir a la 1.0.87
    r = adb("install", "-r", ANCIENNE, t=300)
    dire(f"Retour : Android refuse d'installer la 1.0.{FAMILLE} par-dessus, et rien n'est touche", "DOWNGRADE" in r and version() == code, r.strip()[-300:])
    genre = sh("getprop ro.build.type").strip()
    r = adb("install", "-r", "-d", ANCIENNE, t=300); revenu = "Success" in r and version() == FAMILLE
    dire(f"Retour force (option -d), possible parce que ce telephone est de type « {genre} » ; sur un vrai telephone Android le refuse : il faut "
         "publier l'ancien code sous un numero plus grand", None, r.strip()[-300:])
    if not revenu: return dire("Retour : l'ancien code sur les donnees de la nouvelle version", None, "non verifie : retour force refuse")
    lancer(); ecran_retour = meme_ecran(f"Retour a la 1.0.{FAMILLE}", titres, ecran_avant, {cible["t"]}); plantages(f"Retour a la 1.0.{FAMILLE}"); fermer(); d = bases("5-retour")
    dire(f"Retour a la 1.0.{FAMILLE} : la lecon retiree ne revient pas", cible["t"] not in ecran_retour["Ma liste"])
    revenue = ancien(f"{d}/durus.db"); dire(f"Retour a la 1.0.{FAMILLE} : ses donnees sont entieres", all(attendu[k] == revenue[k] for k in attendu if k != "reglages"))

    # --- 6. ecoute dans la 1.0.87 revenue, puis de nouveau la nouvelle version
    now = int(sh("date +%s")) * 1000 - 1000; l = p["livre"][4]; aimee = p["tard"][0]
    db = sqlite3.connect(f"{d}/durus.db")
    with db:
        db.execute("UPDATE progress SET position = 1000000, updated = ? WHERE video_id = ?", (now, l["v"]))
        db.execute("UPDATE contexts SET position = 1000000, updated = ? WHERE key LIKE '%PLessaiLIVRE'", (now,))
        db.execute("INSERT INTO favorites(key, kind, title, subtitle, ref, count, added) VALUES(?,?,?,?,?,0,?)", ("v:" + aimee["v"], "VIDEO", aimee["t"], aimee["c"], aimee["v"], now))
    db.close(); adb("push", f"{d}/durus.db", "/data/local/tmp/durus.db")
    sh(f"cat /data/local/tmp/durus.db > {DATA}/databases/durus.db; rm -f {DATA}/databases/durus.db-wal {DATA}/databases/durus.db-shm /data/local/tmp/durus.db")
    attendu = ancien(f"{d}/durus.db"); r = adb("install", "-r", NOUVELLE, t=300)
    if not dire("Nouvelle version remise", "Success" in r and version() == code, r.strip()[-300:]): return
    lancer(); shot("remise"); plantages("Nouvelle version remise"); fermer(); d = bases("6-remise")
    if refonte: compare("Remise : ce qui a ete fait pendant le retour est repris, une seule fois", d, attendu, noms)

try: essai()
except Exception as x:
    import traceback
    traceback.print_exc(); shot("erreur"); dire("L'essai lui-meme", False, traceback.format_exc()[-1200:])
fin()
