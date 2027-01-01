#!/usr/bin/env python3
"""Deux téléphones virtuels se servent de l'appli (fausse clé d'accès). Usage : deux_telephones.py APK DOSSIER
Un serveur local tout neuf doit tourner sur le port 8797."""
import os, re, subprocess, sys, time
import xml.etree.ElementTree as ET

APK, OUT = sys.argv[1], sys.argv[2]
PKG = "fr.durus.essai.messages"
A, B = "emulator-5554", "emulator-5556"
os.makedirs(OUT, exist_ok=True)

def adb(t, *a, raw=False):
    r = subprocess.run(["adb", "-s", t, *a], capture_output=True, timeout=120)
    return r.stdout if raw else (r.stdout + r.stderr).decode("utf8", "replace")

def noeuds(t):
    adb(t, "shell", "rm", "-f", "/sdcard/u.xml")
    adb(t, "shell", "uiautomator", "dump", "/sdcard/u.xml")
    s = adb(t, "exec-out", "cat", "/sdcard/u.xml")
    try:
        racine = ET.fromstring(s[s.find("<?xml"):s.rfind(">") + 1])
    except ET.ParseError:
        return []
    out = []
    for n in racine.iter("node"):
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
        out.append((n.get("text", ""), (x1 + x2) // 2, (y1 + y2) // 2))
    return out

def photo(t, nom):
    open(f"{OUT}/{nom}.png", "wb").write(adb(t, "exec-out", "screencap", "-p", raw=True))

def couleurs(t, x0, x1, y0, y1):
    """Nombre de teintes dans un rectangle de l'écran (en fractions). Un fond uni ou une vidéo noire : 1."""
    b = adb(t, "exec-out", "screencap", raw=True)
    l, h = int.from_bytes(b[0:4], "little"), int.from_bytes(b[4:8], "little")
    debut = len(b) - l * h * 4
    vues = set()
    for y in range(int(h * y0), int(h * y1), 12):
        for x in range(int(l * x0), int(l * x1), 12):
            i = debut + (y * l + x) * 4
            vues.add(tuple(v >> 5 for v in b[i:i + 3]))
    return len(vues)

def image(t, zone, quoi, delai=30):
    fin = time.time() + delai
    while time.time() < fin:
        n = couleurs(t, *zone)
        if n >= 3:
            return ok(f"{quoi} : image affichée ({n} teintes)")
        time.sleep(2)
    photo(t, "echec-image")
    raise SystemExit(f"ÉCHEC : {quoi} : aucune image")

def chercher(t, motif, delai=90):
    """Attend un texte (expression régulière, sans casse), en faisant défiler s'il faut."""
    fin, tour = time.time() + delai, 0
    while time.time() < fin:
        vus = noeuds(t)
        if any("isn't responding" in n[0] and "Messages essai" not in n[0] for n in vus):  # le système, pas l'appli
            for texte, x, y in vus:
                if texte == "Wait":
                    adb(t, "shell", "input", "tap", str(x), str(y))
            vus = noeuds(t)
        for texte, x, y in vus:
            if re.search(motif, texte, re.I):
                return texte, x, y
        tour += 1
        if tour % 3 == 0:
            adb(t, "shell", "input", "swipe", "500", "1600", "500", "900" if tour % 12 < 9 else "2200", "300")
        time.sleep(1)
    if os.path.exists("/tmp/relais.log"):
        print("relais :", "".join(open("/tmp/relais.log", errors="replace").readlines()[-40:]))
    for autre in (A, B):  # la cause est parfois sur l'autre téléphone
        photo(autre, f"echec-{autre}")
        print(autre, "écran :", [n[0] for n in noeuds(autre) if n[0]])
        print(adb(autre, "logcat", "-d", "-b", "crash")[-6000:])
        print("\n".join([l for l in adb(autre, "logcat", "-d").splitlines() if re.search(r"essai-appel|E AndroidRuntime|libjingle|org\.webrtc|System\.err|E rtc|SecurityException|DEBUG  *:", l) and "paquets-son" not in l][-60:]))
    journal = adb(t, "logcat", "-d").splitlines()
    print("\n".join([l for l in journal if re.search(r"durus|ANR in|Skipped \d+ frames", l)][-60:]))
    print(adb(t, "shell", "pidof", PKG), adb(t, "shell", "cat", "/proc/loadavg"))
    raise SystemExit(f"ÉCHEC sur {t} : « {motif} » introuvable. Écran : {[n[0] for n in noeuds(t) if n[0]]}")

def toucher(t, motif):
    _, x, y = chercher(t, motif)
    adb(t, "shell", "input", "tap", str(x), str(y))
    time.sleep(1.5)

def ecrire(t, motif, valeur):
    toucher(t, motif)
    adb(t, "shell", "input", "text", "'" + valeur.replace(" ", "%s") + "'")
    time.sleep(0.5)
    if "mInputShown=true" in adb(t, "shell", "dumpsys", "input_method"):
        adb(t, "shell", "input", "keyevent", "4")
        time.sleep(1)

def lancer(t, compte, neuf=True):
    # Fermer puis attendre : sinon Android tue l'appli relancée en finissant de retirer l'ancienne (vu le 30/12).
    adb(t, "shell", "am", "force-stop", PKG)
    time.sleep(5)
    if neuf:
        adb(t, "shell", "pm", "clear", PKG)
        time.sleep(5)
    adb(t, "shell", "am", "start", "-n", f"{PKG}/.Ecran", "--es", "compte_essai", compte)
    time.sleep(3)

def ok(quoi):
    print("ok :", quoi, flush=True)

for t in (A, B):
    print(adb(t, "install", "-r", APK))
    adb(t, "logcat", "-b", "crash", "-c")

# La première personne crée la famille ; la seconde arrive par un lien d'invitation. Aucun code à taper.
lancer(A, "ali")
ecrire(A, "^Ton prénom$", "Ali"); toucher(A, "^Créer la famille$"); chercher(A, "Bonjour Ali")
chercher(A, "^Version 6$"); toucher(A, "Inviter quelqu'un"); lien = chercher(A, "^http.*/i/")[0]; photo(A, "0-invitation")
toucher(A, "^Retour$")
adb(B, "shell", "pm", "clear", PKG); time.sleep(5)
lancer(B, "bilal", neuf=False)
ecrire(B, "Colle ici le lien", lien); toucher(B, "^Utiliser ce lien$"); chercher(B, "Tu es invité"); photo(B, "0b-invite")
ecrire(B, "^Ton prénom$", "Bilal"); toucher(B, "^Rejoindre$"); chercher(B, "Bonjour Bilal"); ok("invitation par lien collé, sans code")
toucher(A, "^Bilal$")
ecrire(A, "^Message$", "salam Bilal"); toucher(A, "^Envoyer$"); chercher(A, "^salam Bilal$")
toucher(B, "^Ali$"); chercher(B, "^salam Bilal$"); photo(B, "1-bilal-recoit")
ecrire(B, "^Message$", "wa alaykum"); toucher(B, "^Envoyer$")
chercher(A, "^wa alaykum$"); photo(A, "2-ali-conversation"); ok("message privé dans les deux sens")
toucher(A, "‹"); toucher(A, "carte \\(\\+1\\)"); chercher(A, "1 cartes apprises"); photo(A, "3-ali-accueil")

# Quitter puis revenir seul, sans rien réinstaller.
toucher(A, "Quitter ce compte"); toucher(A, "^Quitter$"); toucher(A, "^Me connecter$"); chercher(A, "Bonjour Ali"); chercher(A, "1 cartes apprises")
ok("quitter puis revenir seul")

# Changement de téléphone : données effacées, même clé d'accès.
lancer(A, "ali"); toucher(A, "^Me connecter$"); chercher(A, "Bonjour Ali"); chercher(A, "1 cartes apprises")
lancer(A, "ali", neuf=False); toucher(A, "^Bilal$"); chercher(A, "^salam Bilal$"); chercher(A, "^wa alaykum$")
photo(A, "4-nouveau-telephone"); ok("téléphone neuf : compte, messages et progrès retrouvés")

# Clé d'accès perdue : Bilal se porte garant avec le code (la caméra n'est pas essayée ici).
lancer(A, "ali", neuf=False)
toucher(A, "Quitter ce compte"); toucher(A, "^Quitter$"); toucher(A, "J'ai perdu mon accès"); ecrire(A, "^Ton prénom$", "Ali"); toucher(A, "^Continuer$"); chercher(A, "Montre ce code"); photo(A, "5-code-de-secours")
code = chercher(A, "^DURUS:")[0]
toucher(B, "‹"); toucher(B, "Aider un proche à revenir"); toucher(B, "^Ali$")
chercher(B, "en vidéo"); photo(B, "6-bilal-confirme")
ecrire(B, "ou colle le code ici", code); toucher(B, "Valider le code collé")
chercher(B, "C'est fait : 2 messages rendus"); toucher(B, "^OK$")
chercher(A, "Bonjour Ali", 60); chercher(A, "1 cartes apprises"); toucher(A, "^Bilal$"); chercher(A, "^salam Bilal$"); chercher(A, "^wa alaykum$")
chercher(A, "rendu par Bilal"); photo(A, "7-revenu"); ok("secours par un proche : messages et progrès rendus")

# Appels : micro et caméra autorisés d'avance, relais local (les téléphones virtuels ne se joignent pas entre eux).
for t in (A, B):
    for droit in ("RECORD_AUDIO", "CAMERA"):
        adb(t, "shell", "pm", "grant", PKG, f"android.permission.{droit}")
for genre, qui_coupe in (("audio", A), ("vidéo", B)):
    toucher(A, f"^Appel {genre}$"); chercher(B, "Ali t'appelle"); photo(B, f"8-sonne-{genre}")
    toucher(B, "^Répondre$")
    chercher(A, "En communication avec Bilal", 60); chercher(B, "En communication avec Ali", 60)
    time.sleep(3); photo(A, f"9-appel-{genre}")
    if genre == "vidéo":
        photo(B, "9-appel-vidéo-bilal")
        for tel, nom in ((A, "Ali"), (B, "Bilal")):
            image(tel, (0.1, 0.6, 0.3, 0.6), f"{nom} voit l'autre")
            image(tel, (0.76, 0.92, 0.80, 0.86), f"{nom} se voit")
    toucher(qui_coupe, "^Raccrocher$")
    chercher(A, f"^Appel {genre}$"); chercher(B, f"^Appel {genre}$")
    ok(f"appel {genre} : sonne, répond, relié, raccroché des deux côtés")

toucher(A, "^Appel audio$"); chercher(B, "Ali t'appelle"); toucher(B, "^Refuser$")
chercher(A, "a refusé"); toucher(A, "^OK$"); ok("appel refusé : l'appelant le sait")

# Groupe : A ouvre la salle, B rejoint ; le micro ne part que pendant qu'on appuie.
def paquets(t):
    return [int(v) for v in re.findall(r"paquets-son=(\d+)", adb(t, "logcat", "-d", "-s", "essai-appel"))]
toucher(A, "‹"); toucher(A, "^Toute la famille$"); toucher(B, "‹")
toucher(A, "^Groupe audio$"); chercher(A, "Toi seul"); toucher(B, "^Rejoindre$")
chercher(A, "Bilal · relié", 60); chercher(B, "Ali · relié", 60); photo(B, "10-groupe")
def envoyes():
    for t in (A, B): adb(t, "logcat", "-c")
    time.sleep(4)
    p = paquets(A)
    return p[-1] - p[0] if len(p) > 1 else 0
muet = envoyes()
_, x, y = chercher(A, "^Maintenir pour parler$")
for t in (A, B): adb(t, "logcat", "-c")
adb(A, "shell", "input", "swipe", str(x), str(y), str(x), str(y), "5000")
p = paquets(A); appuye = p[-1] - p[0] if len(p) > 1 else 0
relache = envoyes()
print("paquets de son envoyés : muet", muet, "appuyé", appuye, "relâché", relache)
if not (muet <= 2 and appuye >= 50 and relache <= 2):
    raise SystemExit("ÉCHEC : le micro ne suit pas le bouton")
ok(f"groupe : micro coupé ({muet} paquets), parle en appuyant ({appuye}), coupé au relâché ({relache})")
toucher(B, "^Quitter l'appel$"); chercher(A, "Toi seul")
toucher(A, "^Quitter l'appel$"); ok("groupe : on quitte")
toucher(A, "^Groupe vidéo$"); chercher(A, "Toi seul"); toucher(B, "^(Rejoindre|Groupe vidéo)$")
chercher(A, "Bilal · relié", 60); chercher(B, "Ali · relié", 60); time.sleep(3); photo(A, "11-groupe-video")
for tel, nom in ((A, "Ali"), (B, "Bilal")):
    image(tel, (0.1, 0.9, 0.22, 0.35), f"groupe, {nom} : sa tuile")
    image(tel, (0.1, 0.9, 0.43, 0.55), f"groupe, {nom} : la tuile de l'autre")
toucher(B, "^Quitter l'appel$"); toucher(A, "^Quitter l'appel$")

# Groupe audio, l'autre entre avec la caméra : on doit la voir.
toucher(A, "^Groupe audio$"); chercher(A, "Toi seul"); time.sleep(5)
if any(n[0] == "Plus tard" for n in noeuds(B)):
    toucher(B, "^Plus tard$")
toucher(B, "^Groupe vidéo$"); chercher(A, "Bilal · relié", 60); time.sleep(3); photo(A, "12-groupe-melange")
image(A, (0.1, 0.9, 0.22, 0.35), "groupe audio : la caméra de celui qui entre")
toucher(B, "^Quitter l'appel$"); toucher(A, "^Quitter l'appel$")

plantages = "".join(adb(t, "logcat", "-d", "-b", "crash") for t in (A, B))
if PKG in plantages or any(f"ANR in {PKG}" in adb(t, "logcat", "-d") for t in (A, B)):
    print(plantages[-4000:])
    raise SystemExit("ÉCHEC : l'appli a planté")
ok("aucun plantage")
