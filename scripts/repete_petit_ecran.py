#!/usr/bin/env python3
"""Rejoue N fois la scene « petit-ecran » de tests/phone/essai.py et compte les plantages. Diagnostic, rien de publie.
Usage : repete_petit_ecran.py APK PAQUET DOSSIER N"""
import os, re, sys
N = int(sys.argv[4]); sys.argv = sys.argv[:4]
src = os.path.abspath("tests/phone/essai.py")
G = {"__file__": src, "__name__": "essai"}
exec(compile(open(src).read().split('\nprint(adb("install"')[0], src, "exec"), G)
print(G["adb"]("install", "-r", "-g", sys.argv[1], t=180).strip()[-200:])
G["sh"]("settings put system accelerometer_rotation 0; settings put global hide_error_dialogs 1")
G["loc"] = lambda l: f"cmd locale set-app-locales {sys.argv[2]} --locales {l}"
plantages = 0
for i in range(1, N + 1):
    r = G["scene"]("petit-ecran", "fr", ["wm size 720x1280", "wm density 320"], ["wm size reset", "wm density reset"])
    if r["plantage"]:
        plantages += 1
        c = G["adb"]("logcat", "-d", "-b", "crash")
        open(f"{sys.argv[3]}/plantage-{i}.log", "w").write(c)
        cle = [l for l in c.splitlines() if re.search(r"signal |Abort message|Cmdline|>>> |FATAL|Exception|Process: |#0[0-9] |#1[0-5] |^.{0,60}\s+at ", l)]
        print("\n".join(cle[:60]), flush=True)
    print(f"PASSAGE {i} plantage={int(bool(r['plantage']))} touches={r['touches']} derniers_gestes={r['gestes'][-3:]}", flush=True)
print(f"BILAN plantages={plantages} sur {N}")
