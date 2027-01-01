"""Chaque rectangle de fenêtre est recalé tout seul sur le creux sombre entier (rien d'oublié sur un côté). python3 fenetres.py dossier noms..."""
import numpy as np, json, sys
from PIL import Image
from scipy import ndimage
dossier = sys.argv[1]
for nom in sys.argv[2:]:
    t = open(f"{dossier}/{nom}.js").read(); deb = t.index("]=") + 2; d = json.loads(t[deb:].rstrip().rstrip(";"))
    if not d.get("fenetres"): continue
    f = np.array(Image.open(f"{dossier}/{nom}-fond.webp").convert("L")).astype(float); n = 0; sorties = []
    for x, y, w, h in d["fenetres"]:
        P = 28; z = f[y-P:y+h+P, x-P:x+w+P]; r = f[y-4:y+h+4, x-4:x+w+4]
        mur = np.percentile(r, 80); noir = np.percentile(f[y+int(h*.3):y+int(h*.8), x+int(w*.3):x+int(w*.7)], 25)
        lab, _ = ndimage.label(z < noir + (mur - noir) * .72)
        coeur = lab[P+int(h*.35):P+int(h*.65)+1, P+int(w*.35):P+int(w*.65)+1]; ids = coeur[coeur > 0]
        if not len(ids): sorties.append([x, y, w, h]); continue
        yy, xx = np.where(lab == np.bincount(ids).argmax())
        x0, x1, y0, y1 = xx.min(), xx.max() + 1, yy.min(), yy.max() + 1
        touche = x0 == 0 or y0 == 0 or x1 == z.shape[1] or y1 == z.shape[0]     # déborde : ce n'est plus la fenêtre seule
        if not touche and (x1 - x0) * (y1 - y0) < 2.3 * w * h and (x1 - x0) * (y1 - y0) > .8 * w * h:
            sorties.append([int(x - P + x0), int(y - P + y0), int(x1 - x0), int(y1 - y0)]); n += 1
        else: sorties.append([x, y, w, h])
    d["fenetres"] = sorties
    open(f"{dossier}/{nom}.js", "w").write(t[:deb] + json.dumps(d, separators=(",", ":"), ensure_ascii=False) + ";\n")
    print(nom, "fenêtres recalées", n, "sur", len(sorties))
