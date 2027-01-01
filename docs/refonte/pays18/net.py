"""Découpes propres, après reconstruit.py et avant fleurs.py : python3 net.py dossier noms...
1. Un végétal soudé à d'autres (palmier devant des buissons) ne bouge pas : le découper le trouerait.
2. Un petit buisson isolé est redécoupé depuis l'image d'origine : entier, et le fond refait seulement sous lui.
3. Amplitude : une plante en pot vibre à peine (le bout bouge de 2 points), les autres de 7 au plus."""
import json, sys, numpy as np
from PIL import Image
from scipy import ndimage
exec(open(__file__.rsplit("/", 1)[0] + "/lama.py").read())
def plante(a):
    r, g, b = [a[..., i].astype(int) for i in range(3)]
    vert = (g > b + 22) & (g > r - 30) & (r < 215)
    sapin = (g > r + 12) & (g > b + 6) & (r < 140)
    rose = (r > 185) & (r - g > 38) & (b > g - 12) & (g < 200)
    sec = (g - b > 55) & (r - g < 44) & (r < 238)          # buisson sec du désert, olive clair
    return vert | sapin | rose | sec
d0 = sys.argv[1]
for nom in sys.argv[2:]:
    t = open(f"{d0}/{nom}.js").read(); tete = t[:t.index("]=") + 2]; d = json.loads(t[len(tete):].rstrip(";\n"))
    if not d.get("touffes"): continue
    fond = np.array(Image.open(f"{d0}/{nom}-fond.webp").convert("RGB")); H, W = fond.shape[:2]
    dec = np.array(Image.open(f"{d0}/{nom}-decor.webp").convert("RGBA"))
    A = np.array(Image.open(f"{d0}/{nom}-touffes.webp").convert("RGBA"))
    r, g, b = [fond[..., i].astype(int) for i in range(3)]
    pot = ndimage.binary_opening((r > 190) & (r - g > 80) & (g > 70) & (g < 180) & (b < 125), iterations=2)
    lp, _ = ndimage.label(pot)                       # un pot : petit et plein, jamais une dune ni un rocher
    pot = np.isin(lp, [i for i, bo in enumerate(ndimage.find_objects(lp), 1) if 600 < (lp[bo] == i).sum() < 40000 and (lp[bo] == i).mean() > .55
                       and (bo[0].stop - bo[0].start) > .6 * (bo[1].stop - bo[1].start)])
    vertes = ndimage.binary_opening(plante(fond))
    garde = []; morts = set()
    for n, q in enumerate(d["touffes"]):
        ax, ay, w, h, x, y = q[:6]; v = A[ay:ay + h, ax:ax + w].copy()
        zone = np.zeros((H, W), bool); y0, x0, y1, x1 = max(y, 0), max(x, 0), min(y + h, H), min(x + w, W)
        zone[y0:y1, x0:x1] = v[y0 - y:y1 - y, x0 - x:x1 - x, 3] > 100
        ys, xs = np.nonzero(zone)
        if not len(ys): continue
        large = (slice(max(0, ys.min() - 20), min(H, ys.max() + 21)), slice(max(0, xs.min() - 20), min(W, xs.max() + 21)))
        potee = (pot & ndimage.binary_dilation(zone, iterations=14)).sum() > 60
        ciel = (dec[large][..., 3] < 128).mean()
        # la plante entière telle qu'elle est sur l'image, à partir du morceau découpé
        lab, k = ndimage.label(ndimage.binary_closing(vertes, iterations=3))
        autour = ndimage.binary_dilation(zone, iterations=12)
        p = np.isin(lab, [i for i in np.unique(lab[autour]) if i])          # toutes les feuilles, même détachées
        p = ndimage.binary_fill_holes(p)
        print(nom, n, "découpé", int(zone.sum()), "plante entière", int(p.sum()), "en pot" if potee else "", "ciel" if ciel >= .02 else "")
        if not potee and ciel < .02 and .3 * zone.sum() < p.sum() < max(25000, 0) and p.sum() < 2.2 * zone.sum():
            ancien = ndimage.binary_dilation(zone | p, iterations=12); dec[ancien, :3] = fond[ancien]; dec[..., 3][ancien] = 255
            trou = ndimage.binary_dilation(p, iterations=4)
            dec[..., :3] = combler(fond, dec[..., :3], trou)
            doux = ndimage.gaussian_filter(ndimage.binary_dilation(p, iterations=1).astype(float), .7)
            ys, xs = np.nonzero(doux > .05); bx, by, bX, bY = int(xs.min()), int(ys.min()), int(xs.max()) + 1, int(ys.max()) + 1
            v = np.dstack([fond[by:bY, bx:bX], (np.clip(doux[by:bY, bx:bX] * 1.15, 0, 1) * 255).astype(np.uint8)])
            q_ancien = q; q = [0, 0, bX - bx, bY - by, bx, by, (bx + bX) // 2, bY - 2, *q[8:]]
            morts |= set(q_ancien[11]); q[11] = []
            print(nom, "touffe", n, "redécoupée entière depuis l'image")
        elif not potee and p.any() and (p & ~ndimage.binary_dilation(zone, iterations=6)).sum() > .3 * p.sum():
            m = ndimage.binary_dilation(zone, iterations=9)
            dec[m, :3] = fond[m]
            ciel_la = np.abs(fond.astype(int) - np.median(fond[:40].reshape(-1, 3), 0)).max(2) < 18
            dec[..., 3][m] = np.where(ciel_la[m], 0, 255)
            morts |= set(q[11]); print(nom, "touffe", n, "soudée à d'autres végétaux : reste immobile"); continue
        cote = max(q[2], q[3])
        q[8] = round(min(q[8], (2.2 if potee else 7) / cote), 4)
        if potee: q += [] 
        garde.append((q, v, potee))
    # les petits morceaux d'une plante redécoupée ou immobile ne doivent plus se dessiner par-dessus
    nouveau = {}; restent = []
    for i, m in enumerate(d["pieces"]):
        if i not in morts: nouveau[i] = len(restent); restent.append(m)
    d["pieces"] = restent
    for q, _, _ in garde: q[11] = [nouveau[i] for i in q[11] if i in nouveau]
    # nouvel atlas
    AW = max([800] + [v.shape[1] for _, v, _ in garde]); x = y = hl = 0; pos = []
    for _, v, _ in garde:
        h, w = v.shape[:2]
        if x + w > AW: x = 0; y += hl + 2; hl = 0
        pos.append((x, y)); x += w + 2; hl = max(hl, h)
    if not garde: d["touffes"] = []
    else:
        B = np.zeros((y + hl, AW, 4), np.uint8); l = []
        for (px, py), (q, v, potee) in zip(pos, garde):
            B[py:py + v.shape[0], px:px + v.shape[1]] = v
            l.append([px, py, *q[2:12]] + [int(potee)])
        d["touffes"] = l
        Image.fromarray(B, "RGBA").save(f"{d0}/{nom}-touffes.webp", quality=93, method=6, exact=True)
    # au repos, tout ce qui n'est pas couvert par une plante est l'image d'origine (ni halo, ni trait autour des pots)
    union = np.zeros((H, W), bool); petits = np.zeros((H, W), bool)
    for q, v, potee in garde:
        x, y = q[4], q[5]; h, w = v.shape[:2]; y0, x0, y1, x1 = max(y, 0), max(x, 0), min(y + h, H), min(x + w, W)
        m = v[y0 - y:y1 - y, x0 - x:x1 - x, 3] > 60
        union[y0:y1, x0:x1] |= m
        if potee or w * h < 60000: petits[y0:y1, x0:x1] |= m
    rendre = ndimage.binary_dilation(petits, iterations=30) & ~ndimage.binary_dilation(union, iterations=1) & (dec[..., 3] > 128)
    dec[rendre, :3] = fond[rendre]
    Image.fromarray(dec, "RGBA").save(f"{d0}/{nom}-decor.webp", quality=93, method=6)
    open(f"{d0}/{nom}.js", "w").write(tete + json.dumps(d, separators=(",", ":"), ensure_ascii=False) + ";\n")
