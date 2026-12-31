#!/usr/bin/env python3
"""Essaie la logique de nouvelle.py sans telephone, en quelques secondes : python3 tests/phone/test_nouvelle.py
Un faux « adb » joue une petite Durus (ecrans, bases SQLite aux vrais schemas, lecteur) et une fausse horloge. Il prouve que l'essai suit
son chemin, attend un ecran lent, voit chaque panne au bon endroit et continue. Il ne prouve RIEN sur la vraie app : cela, c'est le telephone virtuel."""
import collections, glob, json, os, re, shutil, sqlite3, struct, sys, tempfile, unittest
from xml.sax.saxutils import quoteattr

ICI = os.path.dirname(os.path.abspath(__file__)); DEPOT = os.path.dirname(os.path.dirname(ICI)); TMP = tempfile.mkdtemp()
vrais, sys.argv = sys.argv, ["nouvelle.py", "app.apk", "com.durus.app", f"{TMP}/sortie"]; sys.path.insert(0, ICI)
import nouvelle as N
sys.argv = vrais

class Horloge:
    """Le temps passe sans attendre : chaque commande coute 0,3 s."""
    def __init__(s): s.t = 1_800_000_000.0
    def time(s): return s.t
    def sleep(s, n): s.t += n

ANCIENNE = ("progress(video_id TEXT PRIMARY KEY, position INTEGER, duration INTEGER, updated INTEGER)", "favorites(key TEXT PRIMARY KEY, kind TEXT, title TEXT, subtitle TEXT, thumbnail TEXT, ref TEXT, count INTEGER, added INTEGER)",
            "contexts(key TEXT PRIMARY KEY, title TEXT, items TEXT, idx INTEGER, position INTEGER, duration INTEGER, updated INTEGER, finished INTEGER)", "kv(k TEXT PRIMARY KEY, v TEXT)", "channels(url TEXT PRIMARY KEY, id TEXT, name TEXT, avatar TEXT)",
            "downloads(video_id TEXT PRIMARY KEY, title TEXT, channel_id TEXT, channel_name TEXT, scholar TEXT, duration INTEGER, published INTEGER, audio TEXT, thumb TEXT, subs TEXT, size INTEGER, done INTEGER, total INTEGER, status TEXT, added INTEGER, collection TEXT, collection_title TEXT, position INTEGER NOT NULL DEFAULT 0)")
PLUIE = N.ICI_TEL
ONGLETS = ("today", "paths", "onglet_shorts", "words", "explore")

class Faux:
    def __init__(s, panne=""):
        s.panne, s.d = panne, f"{TMP}/data"; s.tailles = (1080, 2400); s.tourne = False; s.net = True; s.xml = ""; s.crash = ""; s.temps = N.time; s.lent = 0; s.pid = 100; s.appli = False; s.root = False; s.nuit = False; s.efface = 0
        s.effacer()
    # ---- les donnees
    def effacer(s):
        shutil.rmtree(s.d, ignore_errors=True); [os.makedirs(f"{s.d}/{x}") for x in ("databases", "files/datastore")]
        s.trial = s.neuf = s.accueilli = False; s.langue = "fr"; s.passe = False; s.sombre = False; s.connue = False; s.tuer(); s.morte = None
    def creer(s):
        f = f"{s.d}/databases/durus.db"
        if not os.path.exists(f):
            with sqlite3.connect(f) as db: [db.execute("CREATE TABLE " + t) for t in ANCIENNE]; db.execute("PRAGMA user_version=6")
        for n in ("catalog", "user"):
            f = f"{s.d}/databases/{n}.db"
            if os.path.exists(f): continue
            j = json.load(open(max(glob.glob(f"{DEPOT}/app/schemas/*{n.capitalize()}Db/*.json"))))["database"]
            with sqlite3.connect(f) as db:
                for e in j["entities"]: [db.execute(q.replace("${TABLE_NAME}", e["tableName"])) for q in [e["createSql"]] + e.get("contentSyncTriggers", [])]
                if n == "user":  # reprise de l'ancienne version
                    for r, t, a in s.sql("durus", "SELECT ref, title, added FROM favorites WHERE kind='WATCH_LATER'"): db.execute("INSERT INTO plan(video_id, ord, state, slips, created_at) VALUES(?,0,'todo',0,?)", (r, a))
    def sql(s, base, q, v=()):
        db = sqlite3.connect(f"{s.d}/databases/{base}.db")
        try:
            with db: return db.execute(q, v).fetchall()
        finally: db.close()
    # ---- l'app
    def tuer(s): s.vit = False; s.pile = ["today"]; s.piles = {}; s.garde = 0; s.lien = None; s.haut = 0; s.feuille = None; s.joue = None; s.lecteur = False; s.sujet = None; s.filtre = False; s.texte = ""; s.saisie = False; s.tirage = 0; s.choisi = set(); s.titre = ""; s.cartes = None; s.ouverte = False; s.fil = "coming"; s.rate = False; s.bas = 0; s.yeux = None; s.lecon = None; s.reprise = s.finie = False; s.notes = []
    def lancer(s):
        if not s.vit:
            m, s.morte = s.morte, None; s.tuer(); s.vit = True; s.pid += 1; s.creer()
            if m and s.panne != "oubli": s.pile = m
        s.appli = True; s.bouge()
    def bouge(s): s.lent = s.temps.time() + (1e9 if s.panne == "gele" or s.panne == "demarrage" and N.etape_en_cours.startswith("24") else 3)
    def T(s, k, *a):
        v = N.MOTS[s.langue].get(k) or N.MOTS["en"][k]; v = v[-1] if isinstance(v, list) else v
        for i, x in enumerate(a, 1): v = v.replace(f"%{i}$s", str(x))
        return v
    def lecons(s): return s.sql("catalog", "SELECT id, title, title_fr, subjects, duration_s FROM video") if s.sql("catalog", "SELECT 1 FROM meta WHERE key='version'") else []
    def nom_(s, l): return l[2] if s.langue == "fr" else l[1]
    def aller(s, r): return lambda: (len(s.pile) <= 1 + (s.racine() != "today") and setattr(s, "garde", s.haut), s.pile.append(r), setattr(s, "haut", 0))
    def apprend(s):
        if s.lecon is not None and s.temps.time() - s.lecon >= 14 and s.panne != "attend": s.finie = True; s.connue = s.panne != "ignorante"  # « ignorante » : finie, mais pas retenue
    def mettre(s, **k): return lambda: [setattr(s, a, b) for a, b in k.items()]
    def jouer(s, i, t):
        def f():
            s.lecteur = True; s.rate = i != PLUIE["id"]; s.titre = "Autre titre" if s.panne == "titre" else t
            s.joue = None if s.rate else ["3", 0, s.temps.time(), i]
        return f
    def garder(s): s.sql("user", "INSERT OR REPLACE INTO saved(key, kind, ref, added_at, has_book, count) VALUES('book:x', 'book', 'x', 1, 0, 0)")
    def suivi(s): return bool(s.sql("user", "SELECT 1 FROM saved"))
    def page(s):
        """[(texte, geste, allume ?)] de haut en bas, puis la barre du bas."""
        T, rien = s.T, lambda: None
        if not s.neuf:
            if not s.passe: return [(T("skip"), s.mettre(passe=True), 0)], []
            bas = [(T("home"), s.mettre(pile=["home"], haut=0), 0), (T("my_list"), s.mettre(pile=["liste"], haut=0), 0)]
            if s.pile[-1] == "reglages": return [("Ligne %d" % i, rien, 0) for i in range(30)] + [(T("version_trial" if s.trial else "version", "1.0"), s.tape_version, 0)] + ([(T("ui2_try_title"), s.mettre(neuf=True, pile=["today"], haut=0), 0)] if s.trial else []) + [("Code", rien, 0)], bas
            if s.pile[-1] == "liste": return [(T("settings"), s.aller("reglages"), 0)] + [(t, rien, 0) for t, in s.sql("durus", "SELECT title FROM favorites")], bas
            return [("Une lecon %d" % i, rien, 0) for i in range(40)], bas
        if not s.accueilli and not s.sql("durus", "SELECT 1 FROM progress"):
            return [(T("ui2_welcome_title"), rien, 0), (T("ui2_welcome_level_1"), lambda: s.choisi.add(1), 1 in s.choisi), (T("ui2_welcome_go"), s.mettre(accueilli=True), 0)], []
        P = s.pile[-1]
        if s.feuille:
            f = {"son": [(T("ui2_eyes_louder"), rien, 0), (T("ui2_close"), s.mettre(feuille=None), 0)], "voix": [(T("ui2_eyes_novoice"), rien, 0), (T("ui2_eyes_install"), rien, 0)],
                 "jour": [(T("ui2_day_tomorrow"), lambda: (s.sql("user", "INSERT INTO plan(video_id, day, ord, state, slips, created_at) VALUES('x', '2027-01-16', 0, 'todo', 0, 1)"), s.mettre(feuille=None)()), 0)],
                 "filtres": [(T("ui2_close"), s.mettre(feuille=None), 0), (T("ui2_length_15"), s.mettre(filtre=True), s.filtre)] + ([(T("ui2_see_lessons", 7), s.mettre(feuille=None), 0)] if s.filtre else []),
                 "passage": [(T("ui2_close"), s.mettre(feuille=None), 0)] + [(m, rien, 0) for m in PLUIE["ar"].split()[:2]] + [(T("ui2_cards_add_no_translation"), rien, 0), (T("ui2_cards_add_sentence"), rien, 0)]}
            return f[s.feuille], []
        if s.lecteur:
            h = [(T("ui2_player_small"), s.mettre(lecteur=False), 0)]
            if s.rate: return h + ([(T("ui2_play_no_network"), rien, 0)] if not s.net else [(T("ui2_play_gone" if s.panne == "disparue" else "ui2_play_refused"), rien, 0)] + [(T(k), rien, 0) for k in ("ui2_retry", "ui2_play_tomorrow", "ui2_play_official")]), []
            return h + [(T("ui2_cards_add"), s.mettre(feuille="passage"), 0), (s.vrai_titre(), rien, 0)], []
        if P == "cartes" and s.yeux is not None:
            # Une petite Sans regarder : dans la lecon de la premiere fois, un clic pour la reponse, puis elle finit seule (s.apprend), rien n'est note ; puis reponse, puis « Reussi ».
            # Trop lent (« lentelecon ») : elle est en pause, le premier clic la reprend seulement.
            pause = s.panne == "lentelecon" and s.lecon is None and not s.connue and not s.reprise
            def clic():
                if pause: s.reprise = True; return
                s.apprend()
                if not (s.connue or s.finie):
                    if s.lecon is None: s.lecon = s.temps.time()
                    elif s.panne == "attend": s.connue = True  # l'ancien defaut : seul un second clic la finit
                    if s.panne != "lecon": return
                    s.yeux = 1
                s.yeux += 1
                if s.yeux % 2: return
                c = s.sql("user", "SELECT id, state, reps FROM card WHERE state='new' ORDER BY id")[0]; s.notes.append(c); s.sql("user", "UPDATE card SET state='review', reps=1 WHERE id=?", c[:1])
                s.sql("user", "INSERT INTO review_log(card_id, at, rating, elapsed_days, scheduled_days, origin) VALUES(?, 1, 3, 0, 1, 'tap')", c[:1])
            def recule():
                if not s.notes: return
                i, e, n = s.notes.pop(); s.sql("user", "DELETE FROM review_log WHERE id=(SELECT max(id) FROM review_log)")
                if s.panne != "recul": s.sql("user", "UPDATE card SET state=?, reps=? WHERE id=?", (e, n, i))
            return [(T("ui2_eyes_close"), s.mettre(yeux=None), 0), (T("ui2_eyes_got"), clic, 0), (T("ui2_eyes_back"), recule, 0), (T("ui2_eyes_resume" if pause else "ui2_eyes_pause"), rien, 0)], []
        if P == "cartes":
            if not s.cartes: return [("Fin", rien, 0), (T("ui2_close"), s.pile.pop, 0)], []
            def rep(encore):
                def f(): c = s.cartes.pop(0); s.ouverte = False; encore and s.panne != "carte" and s.cartes.append(-1)
                return f
            return [(T("ui2_cards_position", 1, 2), rien, 0)] + ([(T("ui2_cards_review_again"), rep(True), 0), (T("ui2_cards_know"), rep(False), 0)] if s.ouverte else [(T("ui2_cards_see"), s.mettre(ouverte=True), 0), (T("ui2_eyes_link"), s.mettre(feuille="voix") if s.panne == "sansvoix" else s.mettre(feuille="son") if s.panne == "zero" else s.mettre(yeux=0), 0)]), []
        r = [] if s.net else [(T("ui2_offline_line"), rien, 0)]
        # Le message du lien : « On verifie… » dix secondes, puis la reponse, qui reste jusqu'a « Fermer ».
        if s.lien is not None:
            d = s.temps.time() - s.lien; fini = s.pas_video or d >= 10
            if s.panne != "efface" or d < 14: r += [(T("ui2_link_not_video" if s.pas_video else "link_not_checked" if fini else "ui2_link_checking"), rien, 0)] + ([(T("ui2_close"), s.mettre(lien=None), 0)] if fini else [])
        dos = [(T("ui2_back"), lambda: s.retour(), 0)] if len(s.pile) > 1 else []
        L = s.lecons()
        ligne = lambda l: (s.nom_(l), s.jouer(l[0], s.nom_(l)), 0)
        if P == "today": r += [(T("ui2_thread"), s.aller("thread"), 0), (T("ui2_today"), rien, 0), (T("ui2_settings"), s.aller("set"), 0)] + ([(T("ui2_day_watch", "9 min"), rien, 0), (T("ui2_day_plan"), s.mettre(feuille="jour"), 0)] if L else [(T("ui2_day_coming"), rien, 0)]) + [(T("ui2_quran"), s.aller("quran"), 0)]
        if P == "explore":
            r += [(T("ui2_explore"), rien, 0), (T("ui2_search_hint"), s.mettre(saisie=True), 0), (T("ui2_filters"), s.mettre(feuille="filtres"), 0), ("Croyance" if s.langue == "fr" else "العقيدة", s.mettre(sujet="aqida"), 0)]
            if s.sujet: r += [(T("ui2_see_all"), s.aller("matiere"), 0)]
            if s.texte or s.filtre:
                r += ([(T("ui2_length_15"), rien, 1)] if s.filtre else []) + [(T("ui2_clear_all"), s.mettre(filtre=False, texte=""), 0)] + [ligne(l) for l in L if s.texte in (l[1] + l[2])]
            elif L: r += [(T("ui2_discover"), rien, 0)] + [ligne(l) for l in L[s.tirage * 10:][:10]] + ([(T("ui2_draw_new"), lambda: (s.mettre(tirage=0 if s.panne == "tirage" else (s.tirage + 1) % 3, haut=0)()), 0)]) + [(T("ui2_books"), s.aller("livres"), 0), (T("ui2_scholars"), s.aller("savants"), 0)] + [(T("ui2_" + k), s.aller(k), 0) for k in ("shorts", "quran", "compilations")]
            else: r += [("Lecon %d" % i, rien, 0) for i in range(30)]
        if P == "matiere": r += dos + [(T("ui2_subject"), rien, 0), (T("ui2_section_unseen"), rien, 0)] + [ligne(l) for l in L if "aqida" in l[3]]
        if P == "livres": r += dos + [(T("ui2_books"), rien, 0), ("Kitâb at-Tawhîd", s.aller("livre"), 0)]
        if P == "livre": r += dos + [("Kitâb at-Tawhîd", rien, 0), (T("ui2_book_start", 1), rien, 0), (T("ui2_book_follow"), s.garder, s.suivi())]
        if P == "shorts": r += dos + [(T("ui2_error" if s.panne == "courts" else "ui2_short_none"), rien, 0)]
        if P == "quran": r += dos + [(T("ui2_quran_hint"), s.mettre(saisie=True), 0)] + ([("Al-Fatiha · Sourate 1", s.aller("sourate"), 0)] if s.texte else [(T("ui2_quran_reciters"), rien, 0), ("Al-Fatiha", s.jouer("sourate-1", "1 · Al-Fatiha"), 0)])
        if P == "sourate": r += dos + [(T("ui2_quran_listen"), rien, 0)]
        if P == "compilations": r += dos + [(N.COMPILATION["title_fr"], s.aller("compilation"), 0)]
        if P == "compilation": x = N.COMPILATION["segments"][0]; r += dos + [(T("ui2_comp_play"), s.jouer("extrait", ""), 0), (x["label_fr"][:1].upper() + x["label_fr"][1:], rien, 0), ("Autre" if s.panne == "savant" else x["scholar"], rien, 0)]
        if P == "savants": r += dos + [("Ibn ’Outheymine", s.aller("savant"), 0)]
        if P == "savant": r += dos + [("Ibn ’Outheymine", rien, 0), (T("ui2_his_lessons"), rien, 0)]
        if P == "words":
            C = s.sql("user", "SELECT surface, sense_fr FROM card"); r += [(T("ui2_words"), rien, 0), (T("ui2_words_review"), lambda: (s.mettre(cartes=list(C), ouverte=False)(), s.pile.append("cartes")), 0), (T("ui2_words_learn"), rien, 0)] + [(x, rien, 0) for c in C for x in c]
        if P == "paths": r += [(T("ui2_paths_title"), rien, 0), (T("ui2_paths_all"), rien, 0), (T("ui2_paths_wudu"), s.aller("path"), 0)]
        if P == "path": r += dos + [(T("ui2_paths_start"), rien, 0)]
        if P == "onglet_shorts": r += [(T("ui2_short_none"), rien, 0)]
        if P == "thread":
            r += dos + [(T("ui2_thread"), rien, 0), (T("ui2_thread_coming"), s.mettre(fil="coming"), 0), (T("ui2_thread_done"), s.mettre(fil="done"), 0)] + [(T("ui2_thread_" + k), s.mettre(fil=k), 0) for k in ("books", "saved")]
            if s.fil == "books" and s.suivi(): r += [("Kitâb at-Tawhîd", rien, 0)]
            if s.fil == "saved": r += [(PLUIE["fr"], rien, 0)]
            if s.fil == "done": r += [(T("ui2_thread_line"), rien, 0)]
            if s.fil == "coming": r += [(t, rien, 0) for t, in s.sql("durus", "SELECT title FROM favorites WHERE kind='WATCH_LATER'")]
        if P == "set":
            r += dos + [(T("ui2_set_language"), rien, 0)] + [(m, s.mettre(langue=k), 0) for k, m in (("fr", "Français"), ("ar", "العربية"))] + [(T("ui2_set_light"), s.mettre(sombre=False), 0), (T("ui2_set_auto"), s.mettre(sombre=False), 0), (T("ui2_set_dark"), s.mettre(sombre=s.panne != "clair"), 0)]
            r += [("Reglage %d" % i, rien, 0) for i in range(20)] + ([] if s.panne == "enferme" else [(T("ui2_leave"), s.quitter, 0)])
        bas = [(T(cle), s.tab(k), s.pile[0] == k or len(s.pile) > 1 and s.racine() == k) for k, cle in zip(ONGLETS, N.ONGLETS)]
        if s.joue: r = r + [("\0" + s.vrai_titre(), s.mettre(lecteur=True), 0), ("\0" + T("ui2_close_player"), lambda: None, 0)]
        return r, bas[::-1] if s.langue == "ar" else bas
    def vrai_titre(s): return next((s.nom_(l) for l in s.lecons() if l[0] == PLUIE["id"]), PLUIE["fr"])
    def racine(s): return next((p for p in reversed(s.pile) if p in ONGLETS), None)
    def tab(s, k):
        def f():
            """Un autre onglet : comme on l'a laisse. Le meme : sa premiere page ou on l'avait laissee, puis tout en haut."""
            racine = ["today"] + ([k] if k != "today" else [])
            if s.racine() != k: s.piles[s.racine()] = (list(s.pile), s.haut, s.garde); s.pile, s.haut, s.garde = s.piles.pop(k, (racine, 0, 0))
            elif s.pile != racine: s.pile = racine; s.haut = s.garde
            else: s.haut = 0; s.texte = ""; s.filtre = False; s.sujet = None
        return f
    def quitter(s):
        s.neuf = False; s.pile = ["home"]
        if s.panne == "perte": s.sql("user", "DELETE FROM saved")
    def tape_version(s):
        s.taps = s.taps + [s.temps.time()] if getattr(s, "taps", None) and s.temps.time() - s.taps[-1] < 1 else [s.temps.time()]
        if len(s.taps) == 7: s.trial = not s.trial; s.taps = []
    def retour(s):
        if s.saisie: s.saisie = False
        elif s.feuille: s.feuille = None
        elif s.lecteur: s.lecteur = False
        elif len(s.pile) > 1: s.pile.pop(); s.haut = 0
        else: s.appli = False
    # ---- l'ecran
    def places(s):
        """[(texte, geste, allume, cadre)] de ce qui est visible."""
        w, h = s.tailles[::-1] if s.tourne else s.tailles; r, bas = s.page(); O = []
        petit = [x for x in r if x[0].startswith("\0")]; r = [x for x in r if not x[0].startswith("\0")]; pas = h // 18; place = 15 - 3 * bool(petit); s.zone = (pas, pas * (place + 1))
        s.haut = min(s.haut, max(0, len(r) - place))
        for i, (t, g, c) in enumerate(r[s.haut:s.haut + place]): O.append((t, g, c, (40, pas * (i + 1), w - 40, pas * (i + 2) - 4)))
        for i, (t, g, c) in enumerate(petit): O.append((t[1:], g, c, (i * w // 2, h - 3 * pas, (i + 1) * w // 2, h - 2 * pas)))
        for i, (t, g, c) in enumerate(bas): O.append((t, g, c, (i * w // len(bas), h - pas, (i + 1) * w // len(bas), h)))
        return O, w, h
    def lire(s):
        if not s.appli or not s.vit: s.xml = '<?xml version="1.0"?><hierarchy><node package="launcher" text="Accueil" bounds="[0,0][9,9]"/></hierarchy>'; return
        if s.temps.time() < s.lent or s.joue and s.joue[0] == "3" and s.lecteur: s.xml = "ERROR: could not get idle state."; return
        O, w, h = s.places(); s.xml = f'<?xml version="1.0"?><hierarchy><node package="com.durus.app" text="" bounds="[0,0][{w},{h}]"><node package="com.durus.app" scrollable="true" bounds="[0,{s.zone[0]}][{w},{s.zone[1]}]"/>' + "".join(
            f'<node package="com.durus.app" checked="{str(bool(c)).lower()}" bounds="[{a[0]},{a[1]}][{a[2]},{a[3]}]"><node package="com.durus.app" text={quoteattr(chr(0x2068) + t + chr(0x2069))} bounds="[{a[0]},{a[1]}][{a[2]},{a[3]}]"/></node>' for t, _, c, a in O) + "</node></hierarchy>"
    def tap(s, x, y):
        for t, g, _, a in s.places()[0] if s.appli else ():
            if a[0] <= x < a[2] and a[1] <= y < a[3]:
                if s.panne != "muet" or t != N.dit("ui2_book_follow"): g()
                if g != s.tape_version: s.bouge()
                if s.panne == "plante" and t == N.dit("ui2_scholars"): s.crash = "Process: com.durus.app, PID: 1\njava.lang.IllegalStateException"; s.vit = s.appli = False
                return
    # ---- adb
    def adb(s, *a, t=60, raw=False):
        s.temps.sleep(0.05 if a[0] == "logcat" else 0.3); r = s.commande(a)
        return r if raw or isinstance(r, bytes) else r or ""
    def ici(s, f): return f.replace(N.DATA, s.d) if f.startswith(N.DATA) else f"{TMP}/{os.path.basename(f)}"
    def commande(s, a):
        if a[0] == "install": return "Success"
        if a[0] == "root": s.root = s.panne != "ferme"
        if a[0] == "logcat": 
            if "-c" in a: s.crash = ""
            return s.crash if "crash" in a else ""
        if a[:2] == ("exec-out", "cat"): return s.xml.encode()
        if a[:2] == ("exec-out", "screencap"):
            w, h = s.tailles[::-1] if s.tourne else s.tailles
            return b"\x89PNG" + b"\0" * 12 + struct.pack(">II", w, h) if "-p" in a else b"\0" * 16 + bytes([20 if s.sombre else 240]) * 40000
        if a[0] == "pull": shutil.copy(s.ici(a[1]), a[2])
        if a[0] == "push": shutil.copy(a[1], s.ici(a[2]))
        if a[0] != "shell": return ""
        if a[1].startswith("for i in"): c = re.search(r"tap (\d+) (\d+)", a[1]); [(s.temps.sleep(0.1), s.tap(int(c[1]), int(c[2]))) for _ in range(7)]; return ""
        return "\n".join(filter(None, (s.un(c.strip()) for c in re.split(r"; ?|&&", a[1]))))
    def un(s, c):
        m = c.split()
        if c.startswith("uiautomator"): s.lire()
        elif c.startswith("input tap"): s.tap(int(m[2]), int(m[3]))
        elif c.startswith("input swipe") and s.places() and not s.zone[0] < int(m[3]) < s.zone[1]: pass
        elif c.startswith("input swipe"): s.haut = max(0, s.haut + (6 if int(m[3]) > int(m[5]) else -6))
        elif c.startswith("input text"): s.texte = {"pluie": PLUIE["fr"][:20]}.get(m[2], m[2]) if s.saisie else s.texte
        elif c == "input keyevent 66": s.saisie = False; s.bouge()
        elif c == "input keyevent 4": s.retour(); s.bouge()
        elif c == "input keyevent 3": s.appli = False
        elif c.startswith("am start -W"):
            froid = not s.vit; s.lancer()
            if s.temps.time() - s.efface < 2: s.lent = s.temps.time() + 1e9  # Android tue l'app relancee juste apres « pm clear »
            return f"LaunchState: {'COLD' if froid else 'HOT'}\nTotalTime: 900"
        elif c.startswith("am start -a"):
            s.lancer(); v = re.search(r"youtu.be/(\S+)", c); id = v and v[1]; s.pas_video = not v
            if any(l[0] == id for l in s.lecons()) and s.panne != "lien": s.jouer(id, "YouTube")()
            else: s.lien = None if s.panne == "lien" else s.temps.time()
        elif c.startswith("am force-stop"): s.tuer(); s.morte = None
        elif c.startswith("am kill"):
            if not s.appli: s.morte = list(s.pile); s.tuer()
        elif c.startswith("pidof"): return str(s.pid) if s.vit else ""
        elif c.startswith("pm clear"): s.effacer(); s.efface = s.temps.time()
        elif c.startswith("svc"): s.net = m[2] == "enable"
        elif c.startswith("dumpsys activity"): return "topResumedActivity=com.durus.app" if s.appli and s.vit else "launcher"
        elif c.startswith("dumpsys media_session"):
            if not s.joue: return ""
            return f"package=com.durus.app\n state=PlaybackState {{state={s.joue[0]}, position={int(s.joue[1])}}}\n description={s.vrai_titre() if s.panne != 'titre' else s.titre}, X, null"
        elif c.startswith("grep -ao card_eyes_free_known"): s.apprend(); return m[2] if s.connue else ""
        elif c.startswith("cmd media_session volume"):
            if s.feuille == "son": s.feuille = None; s.yeux = 0  # il commence tout seul
        elif c.startswith("cmd media_session") and s.joue:
            if m[-1] == "pause" and s.joue[0] == "3": s.joue[0] = "2"; s.joue[1] += (s.temps.time() - s.joue[2]) * 1000
            if m[-1] == "play": s.joue[0] = "3"; s.joue[2] = s.temps.time()
        elif c.startswith("dumpsys gfxinfo") and "reset" not in c: return "Total frames rendered: 400\nJanky frames: 40 (10.00%)\n50th percentile: 9ms\n90th percentile: 20ms\n99th percentile: 40ms"
        elif c.startswith("wm size"): s.tailles = tuple(map(int, m[2].split("x"))) if "x" in m[2] else (1080, 2400)
        elif c.startswith("wm user-rotation"): s.tourne = m[-1] == "1"
        elif c.startswith("id"): return "uid=0(root)" if s.root else "uid=2000(shell)"
        elif c.startswith("ls"): return "" if os.path.exists(s.ici(m[1])) else "No such file"
        elif c.startswith("stat"): return "10001"
        elif c.startswith("cat"): shutil.copy(s.ici(m[1]), s.ici(m[3]))
        elif c.startswith("rm -f"): [os.remove(f) for x in m[2:] for f in glob.glob(s.ici(x))]

def jouer(panne="", minutes=None):
    """Rend (code de sortie, rapport, {etape : [verifications ratees]}, minutes ecoulees)."""
    h = Horloge(); N.time = h; N.T0 = h.t; N.R.clear(); N.MESURES.clear(); N.num = 0; N.langue = "fr"; N.LIMITE = (minutes or 600) * 60
    shutil.rmtree(N.OUT, ignore_errors=True); os.makedirs(N.OUT); f = Faux(panne); N.adb = f.adb
    vrai, sys.stdout = sys.stdout, open(f"{TMP}/{panne or 'tout-va-bien'}.log", "w")
    try: code = N.principal()
    finally: sys.stdout.close(); sys.stdout = vrai
    r = json.load(open(f"{N.OUT}/rapport.json")); E = collections.defaultdict(list)
    for v in r["verifications"]:
        if v["ok"] is False: E[v["etape"].split()[0]].append(v)
    return code, r, E, (h.t - N.T0) / 60

class Essais(unittest.TestCase):
    def test_tout_va_bien(s):
        code, r, E, m = jouer(); s.assertEqual({}, {k: [(v["verification"], v["detail"]) for v in l] for k, l in E.items()}); s.assertEqual(0, code)
        faites = {v["etape"] for v in r["verifications"]}; s.assertEqual(len(N.ETAPES) + 1, len(faites)); s.assertEqual({"ancienne", "nouvelle"}, set(r["mesures"]))
        # Ce que ce telephone ne peut pas montrer est dit, jamais compte comme bon.
        s.assertTrue(any("YouTube refuse" in v["detail"] and v["ok"] is None for v in r["verifications"])); print(f"\n{len(r['verifications'])} verifications, environ {m:.0f} min de telephone")
    def panne(s, nom, etape, ailleurs=()):
        """La panne est vue dans [etape], seulement la, et la derniere etape a ete essayee quand meme."""
        code, r, E, _ = jouer(nom); s.assertEqual(1, code); s.assertEqual({etape, *ailleurs}, set(E), {k: [v["verification"] for v in l] for k, l in E.items()})
        s.assertTrue(any(v["etape"].startswith("24") for v in r["verifications"])); f = E[etape][0]["capture"]; s.assertTrue(f and os.path.exists(f"{N.OUT}/{f}")); s.assertTrue(all(os.path.exists(f"{N.OUT}/{f.removesuffix('.png')}.{x}") for x in ("log", "xml")))
        return E
    def test_plantage(s): s.assertTrue(any("IllegalState" in v["detail"] for v in s.panne("plante", "09")["09"]))
    def test_courts_en_erreur(s): s.panne("courts", "9b")
    def test_extrait_sans_savant(s): s.panne("savant", "9b")
    def test_tirage_toujours_pareil(s): s.panne("tirage", "05")
    def test_deux_titres(s): s.panne("titre", "10", ["20"])
    def test_lecon_dite_disparue(s): s.panne("disparue", "12")
    def test_reponse_qui_s_efface(s): s.panne("efface", "12")
    def test_lien_sans_reponse(s): s.panne("lien", "12", ["17"])
    def test_reculer_qui_n_annule_pas(s): s.panne("recul", "12b")
    def test_lecon_qui_note(s): s.panne("lecon", "12b")
    def test_lecon_jamais_apprise(s): s.panne("ignorante", "12b")
    def test_lecon_qui_attend_un_second_clic(s): s.panne("attend", "12b")
    def test_lecon_en_pause_sur_un_telephone_lent(s): code, r, E, _ = jouer("lentelecon"); s.assertEqual((0, {}), (code, dict(E)))
    def test_son_a_zero(s):
        code, r, E, _ = jouer("zero"); s.assertEqual((0, {}), (code, dict(E))); s.assertTrue(any(v["etape"].startswith("12b") and "annules" in v["verification"] and v["ok"] for v in r["verifications"]))
    def test_sans_voix(s):
        code, r, E, _ = jouer("sansvoix"); s.assertEqual((0, {}), (code, dict(E))); s.assertTrue(any(v["etape"].startswith("12b") and v["ok"] is None and "voix" in v["detail"] for v in r["verifications"]))
    def test_carte_qui_ne_revient_pas(s): s.panne("carte", "13")
    def test_page_oubliee(s): s.panne("oubli", "18")
    def test_sombre_qui_reste_clair(s): s.panne("clair", "19")
    def test_donnees_perdues(s): s.assertTrue(any("perdu" in v["detail"] for v in s.panne("perte", "23")["23"]))
    def test_bouton_qui_ne_fait_rien(s): s.panne("muet", "08", ["14", "23"])
    def test_enferme_dans_la_nouvelle(s): s.panne("enferme", "23", ["21", "22", "24"])
    def test_ecran_gele(s): code, r, E, m = jouer("gele", 65); s.assertEqual(1, code); s.assertLess(m, 80, "l'essai doit finir avant la limite du workflow")
    def test_app_qui_reste_au_logo(s):
        f = s.panne("demarrage", "24")["24"][0]; base = f"{N.OUT}/{f['capture'].removesuffix('.png')}"
        s.assertIn("ecran illisible", open(base + ".xml").read()); e = open(base + ".etat").read(); s.assertIn("am start -W", e); s.assertIn("pidof", e)
    def test_temps_ecoule(s): code, r, E, m = jouer(minutes=5); s.assertEqual(1, code); s.assertTrue(any("temps est ecoule" in v["detail"] for v in E["24"]))
    def test_sans_root(s): code, r, E, _ = jouer("ferme"); s.assertEqual((1, ["00"]), (code, list(E)))
    def test_mots(s):
        for k in ("ui2_today", "version", "ui2_see_lessons", "ui2_day_watch"): [s.assertTrue(N.MOTS[l][k]) for l in N.MOTS]
        with s.assertRaises(KeyError): N.motif("ui2_n_existe_pas")

if __name__ == "__main__":
    try: unittest.main(warnings="ignore")
    finally: shutil.rmtree(TMP, ignore_errors=True)
