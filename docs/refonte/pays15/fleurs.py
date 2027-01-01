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
    # une fleur entière = un coeur clair entouré de pétales de la même teinte, à peu près rond ; sinon on ne la touche pas
    coeur = zone & (r > 225) & (g > 190) & (b > 150) & ndimage.binary_erosion(ndimage.binary_closing(rose, iterations=9), iterations=4)
    lc, nc = ndimage.label(ndimage.binary_dilation(coeur, iterations=3))
    centres = [(int(y), int(x)) for y, x in ndimage.center_of_mass(coeur, lc, range(1, nc + 1)) if not np.isnan(y)]
    if not centres: continue
    yy_, xx_ = np.mgrid[0:H, 0:W]; choisis = []
    for y, x in sorted(centres):
        y0, x0, y1, x1 = max(0, y - 60), max(0, x - 60), min(H, y + 61), min(W, x + 61)
        sub = im[y0:y1, x0:x1].astype(int); ry, rx = yy_[y0:y1, x0:x1] - y, xx_[y0:y1, x0:x1] - x; dist = np.hypot(ry, rx)
        anneau = (dist > 7) & (dist < 17) & rose[y0:y1, x0:x1]
        if anneau.sum() < 120: continue
        teinte = np.median(sub[anneau], 0)
        meme = (np.sqrt(((sub - teinte) ** 2).sum(2)) < 30) | (coeur[y0:y1, x0:x1] & (dist < 14))
        # chaque point va à la fleur dont le coeur est le plus proche
        for cy, cx in centres:
            d2 = np.hypot(yy_[y0:y1, x0:x1] - cy, xx_[y0:y1, x0:x1] - cx)
            if (cy, cx) != (y, x) and np.hypot(cy - y, cx - x) > 14: meme &= dist <= d2
        meme = ndimage.binary_opening(meme)
        lab, k = ndimage.label(meme)
        if not k: continue
        garde = np.unique(lab[(dist < 14) & meme]); m = ndimage.binary_fill_holes(ndimage.binary_closing(np.isin(lab, garde[garde > 0]), iterations=2))
        if m.sum() < 400: continue
        R = float(np.percentile(dist[m], 97))
        angle = ((np.arctan2(ry, rx) + np.pi) / (2 * np.pi) * 10).astype(int) % 10
        portee = np.array([dist[m & (angle == k_)].max() if (m & (angle == k_)).any() else 0 for k_ in range(10)])
        cym, cxm = ndimage.center_of_mass(m)
        if not (16 <= R <= 52 and m.sum() / (np.pi * R * R) > .55 and portee.min() > .55 * R and np.hypot(cym + y0 - y, cxm + x0 - x) < .22 * R): continue
        dedans = ndimage.distance_transform_edt(np.pad(m, 1))[1:-1, 1:-1]
        if dedans[y - y0, x - x0] < .48 * R: continue                                  # le coeur est bien au milieu
        if (coeur[y0:y1, x0:x1] & m & (dist > .5 * R)).sum() > 25: continue             # un seul coeur : pas deux bouts de fleurs
        if all((y - a_) ** 2 + (x - c_) ** 2 > 50 ** 2 for a_, c_, *_ in choisis): choisis.append((y, x, R, y0, x0, m))
    choisis = sorted(choisis, key=lambda c: -c[2])[:9]
    if not choisis: continue
    chemin = f"{d0}/{nom}-pieces.webp"
    A = np.array(Image.open(chemin).convert("RGBA")) if d["pieces"] else np.zeros((1, 1024, 4), np.uint8)
    AW = A.shape[1]; base = A.shape[0] + 2; x_ = 0; hl = 0; y_ = base; ajout = []
    for y, x, R, my0, mx0, m in choisis:
        ys, xs = np.nonzero(m); y0, x0, y1, x1 = max(0, my0 + ys.min() - 3), max(0, mx0 + xs.min() - 3), min(H, my0 + ys.max() + 4), min(W, mx0 + xs.max() + 4)
        plein = np.zeros((H, W), bool); plein[my0:my0 + m.shape[0], mx0:mx0 + m.shape[1]] = m
        a = ndimage.gaussian_filter(ndimage.binary_dilation(plein[y0:y1, x0:x1]).astype(float), .8)
        h, w = a.shape
        if x_ + w > AW: x_ = 0; y_ += hl + 2; hl = 0
        ajout.append((x_, y_, np.dstack([im[y0:y1, x0:x1], a * 255]).astype(np.uint8)))
        d["pieces"].append([int(x_), int(y_), int(w), int(h), int(x0), int(y0), float(x), float(y), .2, float(2.1 + rng.uniform(0, .9)), float(rng.uniform(0, 6.3)), 1.09])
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
