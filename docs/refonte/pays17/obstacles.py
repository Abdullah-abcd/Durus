"""Les objets posés sur le sol (pots, plantes, rebords) : les pétales ne passent pas devant eux. python3 obstacles.py dossier noms..."""
import numpy as np, json, sys
from PIL import Image
from scipy import ndimage
dossier = sys.argv[1]
for nom in sys.argv[2:]:
    t = open(f"{dossier}/{nom}.js").read(); deb = t.index("]=") + 2; d = json.loads(t[deb:].rstrip().rstrip(";"))
    if not d["fleurs"]: continue
    f = np.array(Image.open(f"{dossier}/{nom}-fond.webp").convert("RGB")).astype(float); H, W = f.shape[:2]
    cibles = d["surface"] if d.get("petales") == "eau" else d["sols"]
    r, g, b = f[..., 0], f[..., 1], f[..., 2]
    vert = (g > b + 18) & (g > r - 22) & (r < 215); brique = (r - b > 75) & (g < 175) & (r > 120)     # feuillage, terre cuite
    obj = ndimage.binary_opening(vert | brique, iterations=3)
    lab, n = ndimage.label(obj); bas = min(p[1] for p in cibles)
    d["obstacles"] = [[int(s[1].start), int(s[0].start), int(s[1].stop - s[1].start), int(s[0].stop - s[0].start)]
                      for i, s in enumerate(ndimage.find_objects(lab), 1) if (lab[s] == i).sum() > 900 and s[0].stop > bas]
    open(f"{dossier}/{nom}.js", "w").write(t[:deb] + json.dumps(d, separators=(",", ":"), ensure_ascii=False) + ";\n")
    print(nom, "obstacles", len(d["obstacles"]))
