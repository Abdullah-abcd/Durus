#!/usr/bin/env python3
"""Faux YouTube : sert une petite video a nous (faux_youtube/, fabriquee par « faux_youtube.py fabriquer ») comme YouTube (image et son separes,
adresse /videoplayback, morceaux demandes par &range=a-b). Rien ne vient d'internet.
L'image montre la seconde en cours : 10 colonnes, verte = 1, rouge = 0 (nombre binaire).
Rien a installer pour servir ; ffmpeg seulement pour fabriquer de nouveau les 2 fichiers."""
import json, os, re, struct, subprocess, sys, threading, time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlparse
BITS, SECONDES, PORT = 10, 400, 8099
ICI = os.path.join(os.path.dirname(os.path.abspath(__file__)), "faux_youtube")

def fabriquer(d=ICI):
    os.makedirs(d, exist_ok=True); v, a = f"{d}/video.mp4", f"{d}/audio.m4a"
    w = 640 // BITS
    bandes = ",".join(f"drawbox=x={i*w}:y=0:w={w}:h=360:color=0x00FF00:t=fill:enable='mod(floor(t/{2**(BITS-1-i)}),2)'" for i in range(BITS))
    frag = ["-movflags", "+frag_keyframe+empty_moov+default_base_moof+global_sidx"]
    run = lambda *c: subprocess.run(["ffmpeg", "-loglevel", "error", "-y", *c], check=True)
    run("-f", "lavfi", "-i", f"color=0xFF0000:s=640x360:r=10:d={SECONDES}", "-vf", bandes, "-c:v", "libx264", "-profile:v", "main",
        "-level", "3.0", "-pix_fmt", "yuv420p", "-g", "50", "-keyint_min", "50", "-sc_threshold", "0", "-bf", "0", *frag, v)
    run("-f", "lavfi", "-i", f"sine=frequency=330:sample_rate=44100:duration={SECONDES}", "-ac", "1", "-c:a", "aac", "-b:a", "24k",
        "-movflags", "+empty_moov+default_base_moof+global_sidx", "-frag_duration", "5000000", a)

def fiche(d=ICI):
    return {"title": "Video d'essai Durus", "duration": SECONDES, "video": infos(f"{d}/video.mp4", "avc1.4D401E"), "audio": infos(f"{d}/audio.m4a", "mp4a.40.2")}

def infos(f, codec):
    """Place de l'en-tete et de l'index dans le fichier, comme YouTube les donne."""
    b = open(f, "rb").read(200_000); p, L = 0, {}
    while p + 8 <= len(b) and "sidx" not in L:
        n, t = struct.unpack(">I4s", b[p:p + 8]); L[t.decode("latin1")] = (p, p + n - 1); p += n
    if "moov" not in L or "sidx" not in L: raise SystemExit(f"{f} : en-tete ou index absent {L}")
    taille = os.path.getsize(f)
    return {"codec": codec, "size": taille, "bitrate": taille * 8 // SECONDES, "durationMs": SECONDES * 1000,
            "initEnd": L["moov"][1], "indexStart": L["sidx"][0], "indexEnd": L["sidx"][1]}

class Serveur:
    def __init__(self, d=ICI):
        self.details = fiche(d); self.demandes = []  # (heure, quoi, octets, morceau, video)
        # jeton : change quand le telephone change de reseau, les anciens liens sont alors refuses (403), comme chez YouTube.
        # panne : True = tous les morceaux sont refuses (403) alors que le reseau marche.
        self.jeton, self.panne = 0, False
        corps = {k: open(f"{d}/{n}", "rb").read() for k, n in (("video", "video.mp4"), ("audio", "audio.m4a"))}
        moi = self
        class H(BaseHTTPRequestHandler):
            protocol_version = "HTTP/1.1"
            def do_GET(self):
                self.rfile.read(int(self.headers.get("Content-Length") or 0))
                u = urlparse(self.path); q = {k: x[0] for k, x in parse_qs(u.query).items()}; b, code = b"", 200
                if u.path == "/details": b, typ, quoi = json.dumps({**moi.details, "jeton": moi.jeton}).encode(), "application/json", "details"
                elif u.path == "/videoplayback" and (moi.panne or q.get("jeton") != str(moi.jeton)): code, typ, quoi = 403, "text/plain", "refus"
                elif u.path == "/videoplayback" and q.get("kind") in corps:
                    quoi = q["kind"]; b = corps[quoi]; typ = f"{quoi}/mp4"
                    m = re.match(r"(\d+)-(\d*)$", q.get("range", ""))
                    if m: b = b[int(m[1]):int(m[2]) + 1 if m[2] else None]
                else: code, typ, quoi = 404, "text/plain", "inconnu " + u.path
                moi.demandes.append((time.time(), quoi, len(b), q.get("range", ""), q.get("v", "")))
                self.send_response(code); self.send_header("Content-Type", typ); self.send_header("Content-Length", str(len(b))); self.end_headers()
                try: self.wfile.write(b)
                except OSError: pass
            do_POST = do_GET
            def log_message(self, *a): pass
        self.http = ThreadingHTTPServer(("0.0.0.0", PORT), H); self.http.daemon_threads = True
        threading.Thread(target=self.http.serve_forever, daemon=True).start()
    def depuis(self, t, quoi=("video", "audio")): return sum(1 for d in list(self.demandes) if d[0] >= t and d[1] in quoi)

def lire_seconde(pixel, largeur, hauteur):
    """Seconde montree par l'image, ou None. pixel(x, y) -> (r, g, b). Lignes masquees par un bouton : ignorees."""
    votes = {}
    for y in range(0, hauteur, 8):
        n = 0
        for i in range(BITS):
            r, g, _ = pixel(int((i + .5) * largeur / BITS), y)
            if max(r, g) < 70 or max(r, g) < 3 * min(r, g): break
            n = n * 2 + (g > r)
        else: votes[n] = votes.get(n, 0) + 1
    if not votes: return None
    n = max(votes, key=votes.get)
    return n if votes[n] >= 8 and votes[n] > .8 * sum(votes.values()) else None

if __name__ == "__main__":
    if sys.argv[1:] == ["fabriquer"]: fabriquer(); print(fiche())
    else: Serveur(); time.sleep(10**6)
