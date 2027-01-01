"""Quelques fleurs qui bougent seules : python3 fleurs.py dossier noms...
On découpe des fleurs espacées dans l'image ; posées un peu plus grandes que l'originale, elles tournent sans rien découvrir."""
import numpy as np, json, sys
from PIL import Image
from scipy import ndimage
d0 = sys.argv[1]
rng = np.random.default_rng(3)
for nom in sys.argv[2:]:
    t = open(f"{d0}/{nom}.js").read(); tete = t[:t.index("]=") + 2]; d = json.loads(t[len(tete):].rstrip(";\n"))
    if not d.get("fleurs"): continue
    im = np.array(Image.open(f"{d0}/{nom}-fond.webp").convert("RGB")); r, g, b = [im[..., i].astype(int) for i in range(3)]
    H, W = r.shape
    # les fleurs ne sont prises que là où il y a déjà des plantes
    zone = np.zeros((H, W), bool)
    for x, y in d["fleurs"]: zone[max(0, y - 90):y + 90, max(0, x - 90):x + 90] = True
    rose = zone & (r > 190) & (r - g > 40) & (b > 90) & (g < 215)
    rose = ndimage.binary_fill_holes(ndimage.binary_closing(ndimage.binary_opening(rose), iterations=3))
    dist = ndimage.distance_transform_edt(rose)
    pics = np.argwhere((dist == ndimage.maximum_filter(dist, 25)) & (dist >= 6))
    pics = sorted(pics.tolist(), key=lambda p: -dist[p[0], p[1]])
    choisis = []
    for y, x in pics:
        if len(choisis) >= 11: break
        if all((y - a) ** 2 + (x - c) ** 2 > 62 ** 2 for a, c, _ in choisis): choisis.append((y, x, int(min(34, max(17, dist[y, x] * 2.1)))))
    if not choisis: continue
    chemin = f"{d0}/{nom}-pieces.webp"
    A = np.array(Image.open(chemin).convert("RGBA")) if d["pieces"] else np.zeros((1, 1024, 4), np.uint8)
    AW = A.shape[1]; base = A.shape[0] + 2; x_ = 0; hl = 0; y_ = base; ajout = []
    for y, x, R in choisis:
        y0, x0, y1, x1 = max(0, y - R), max(0, x - R), min(H, y + R), min(W, x + R)
        yy, xx = np.mgrid[y0:y1, x0:x1]; rond = np.hypot(yy - y, xx - x)
        a = ndimage.binary_dilation(rose[y0:y1, x0:x1], iterations=2) * np.clip((R - rond) / 4, 0, 1)
        h, w = a.shape
        if x_ + w > AW: x_ = 0; y_ += hl + 2; hl = 0
        ajout.append((x_, y_, np.dstack([im[y0:y1, x0:x1], a * 255]).astype(np.uint8)))
        d["pieces"].append([x_, y_, w, h, x0, y0, float(x), float(y), .2, float(2.1 + rng.uniform(0, .9)), float(rng.uniform(0, 6.3)), 1.09])
        x_ += w + 2; hl = max(hl, h)
        k = len(d["pieces"]) - 1
        for q in d.get("touffes", []):   # la fleur suit sa touffe
            ax, ay, qw, qh, qx, qy = q[:6]
            if qx <= x < qx + qw and qy <= y < qy + qh: q[11].append(k); break
    N = np.zeros((y_ + hl, AW, 4), np.uint8); N[:A.shape[0]] = A
    for px, py, v in ajout: N[py:py + v.shape[0], px:px + v.shape[1]] = v
    Image.fromarray(N, "RGBA").save(chemin, quality=93, method=6, exact=True)
    open(f"{d0}/{nom}.js", "w").write(tete + json.dumps(d, separators=(",", ":"), ensure_ascii=False) + ";\n")
    print(nom, "fleurs seules", len(choisis))
