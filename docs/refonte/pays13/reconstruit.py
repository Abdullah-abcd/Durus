"""Refait proprement ce qu'il y a derrière les plantes qui bougent : python3 reconstruit.py dossier noms...
Modèle libre LaMa (Apache-2.0), fichier lama.onnx de huggingface.co/Carve/LaMa-ONNX."""
import numpy as np, sys, os
import onnxruntime as ort
from PIL import Image
from scipy import ndimage
S = ort.InferenceSession(os.environ.get("LAMA", "lama.onnx"), providers=["CPUExecutionProvider"])
noms_in = [i.name for i in S.get_inputs()]
def lama(img, m):
    x = img.astype(np.float32).transpose(2, 0, 1)[None] / 255; k = (m > 0).astype(np.float32)[None, None]
    y = S.run(None, {noms_in[0]: x, noms_in[1]: k})[0][0].transpose(1, 2, 0)
    return np.clip(y if y.max() > 2 else y * 255, 0, 255).astype(np.uint8)
d0 = sys.argv[1]
for nom in sys.argv[2:]:
    o = np.array(Image.open(f"{d0}/{nom}-fond.webp").convert("RGB"))
    dec = np.array(Image.open(f"{d0}/{nom}-decor.webp").convert("RGBA"))
    H, W = o.shape[:2]
    change = (dec[..., 3] > 0) & (np.abs(dec[..., :3].astype(int) - o.astype(int)).max(2) > 22)
    change = ndimage.binary_opening(change)
    lab, n = ndimage.label(change)
    if not n: continue
    gros = np.isin(lab, [i for i, s in enumerate(ndimage.sum(change, lab, range(1, n + 1)), 1) if s > 250])
    if not gros.any(): continue
    trou = ndimage.binary_dilation(gros, iterations=7) & (dec[..., 3] > 0)
    plante = ndimage.binary_dilation(gros, iterations=2)
    ciel = dec[..., 3] == 0
    # le modèle voit l'image d'origine, la plante entière et un peu autour étant à refaire
    base = o.copy()
    r, g, b = [o[..., i].astype(int) for i in range(3)]
    # les pots : le modèle ne doit pas les voir (leur orange baverait), et leur intérieur garde sa terre
    terre = ndimage.binary_opening((r > 190) & (r - g > 55) & (g > 70) & (g < 180) & (b < 130), iterations=2)
    lt, nt = ndimage.label(terre); pots = np.zeros((H, W), bool)
    for i, bo in enumerate(ndimage.find_objects(lt), 1):
        m = lt[bo] == i
        if not 600 < m.sum() < 40000 or m.mean() < .35: continue
        bo = (slice(max(0, bo[0].start - 30), bo[0].stop), bo[1]); m = lt[bo] == i   # de la place pour le bord arrière
        ys, xs = np.nonzero(m)
        env = Image.new("L", (m.shape[1], m.shape[0]), 0)
        pts = sorted(set(zip(xs.tolist(), ys.tolist())))
        def demi(l):
            h = []
            for p in l:
                while len(h) > 1 and (h[-1][0]-h[-2][0])*(p[1]-h[-2][1]) - (h[-1][1]-h[-2][1])*(p[0]-h[-2][0]) <= 0: h.pop()
                h.append(p)
            return h[:-1]
        from PIL import ImageDraw
        ImageDraw.Draw(env).polygon(demi(pts) + demi(pts[::-1]), fill=255)
        coque = np.array(env) > 0
        # l'ouverture du pot est une ellipse : de la terre dedans, et au-dessus c'est le décor qui doit réapparaître
        larg = m.shape[1]; hautc = np.where(m.any(0), m.argmax(0), -1); bord = max(2, larg // 20)
        cotes = [h for h in np.concatenate([hautc[:bord], hautc[-bord:]]) if h >= 0]
        milieu = [h for h in hautc[larg//2 - bord:larg//2 + bord] if h >= 0]
        if cotes and milieu:
            cy = float(np.median(cotes)); a = larg * .46; bh = min(max(float(np.median(milieu)) - cy, a * .14), a * .3)
            gy, gx = np.mgrid[:m.shape[0], :larg]
            bouche = ((gx - larg / 2) / a) ** 2 + ((gy - cy) / bh) ** 2 <= 1
            change_la = ndimage.binary_dilation(ndimage.binary_closing(np.abs(dec[bo][..., :3].astype(int) - o[bo].astype(int)).max(2) > 22, iterations=3), iterations=3)
            dehors = coque & ~bouche & (gy < cy) & ~m
            terre_vue = bouche & ~m & change_la   # la moitié haute de l'ellipse dépasse l'enveloppe : on la garde aussi
            dec[bo][..., :3][terre_vue] = np.clip(np.array([112, 74, 52]) + ((gy - cy) / bh * 9)[terre_vue][:, None], 0, 255).astype(np.uint8)
            # bord arrière du pot, dans sa propre couleur : une ouverture ronde, jamais un trait droit
            anneau = bouche & (((gx - larg / 2) / (a - 5)) ** 2 + ((gy - cy) / max(bh - 4, 2)) ** 2 > 1) & (gy < cy) & ~m & change_la
            dec[bo][..., :3][anneau] = np.median(o[bo][m], axis=0).astype(np.uint8)
            coque = (coque & ~dehors) | (bouche & change_la)
        pots[bo] |= coque
    pots_large = ndimage.binary_dilation(pots, iterations=3)
    groupes, k = ndimage.label(ndimage.binary_dilation(trou, iterations=12))
    sortie = dec[..., :3].copy()
    for i, bo in enumerate(ndimage.find_objects(groupes), 1):
        cote = int(max(bo[0].stop - bo[0].start, bo[1].stop - bo[1].start) * 1.7) + 40
        cy, cx = (bo[0].start + bo[0].stop) // 2, (bo[1].start + bo[1].stop) // 2
        cote = min(max(cote, 192), W)
        y0 = int(np.clip(cy - cote // 2, 0, H - cote)); x0 = int(np.clip(cx - cote // 2, 0, W - cote))
        zone = (slice(y0, y0 + cote), slice(x0, x0 + cote))
        m = (trou & (groupes == i) & ~pots)[zone]
        if not m.any(): continue
        e = cote // 4   # au bord de l'image, un miroir donne du contexte au modèle
        img_m = np.pad(base[zone], ((e, e), (e, e), (0, 0)), mode="reflect")
        trou_m = np.pad((trou | pots_large)[zone], e, mode="reflect")
        petit = np.array(Image.fromarray(img_m).resize((512, 512), Image.LANCZOS))
        mp = np.array(Image.fromarray((trou_m * 255).astype(np.uint8)).resize((512, 512))) > 20
        res = np.array(Image.fromarray(lama(petit, mp)).resize((cote + 2 * e, cote + 2 * e), Image.LANCZOS))[e:e + cote, e:e + cote]
        sortie[zone][m] = res[m]
    dec[..., :3] = sortie
    Image.fromarray(dec, "RGBA").save(f"{d0}/{nom}-decor.webp", quality=93, method=6)
    print(nom, "fond refait derrière les plantes :", k, "zones,", int(trou.sum()), "points")

# chaque touffe ne garde que de la plante : un bout de marche ou de porte emporté avec elle ferait un trait qui bouge
import json
for nom in sys.argv[2:]:
    t = open(f"{d0}/{nom}.js").read(); d = json.loads(t[t.index("]=") + 2:].rstrip(";\n"))
    if not d.get("touffes"): continue
    A = np.array(Image.open(f"{d0}/{nom}-touffes.webp").convert("RGBA")); retire = 0
    B = np.array(Image.open(f"{d0}/{nom}-pieces.webp").convert("RGBA")) if d["pieces"] else None
    for q, atlas in [(q, A) for q in d["touffes"]] + [(q, B) for q in d["pieces"]]:
        ax, ay, w, h = q[:4]; v = atlas[ay:ay + h, ax:ax + w]; r, g, b = [v[..., i].astype(int) for i in range(3)]; dedans = v[..., 3] > 40
        vert = (g > b + 16) & (g > r - 30) & (r < 210)
        sapin = (g > r + 12) & (b < g + 14) & (r < 140)
        rose = (r > 185) & (r - g > 38) & (b > 80) & (g < 220)
        bois = (r > b + 15) & (r < 175) & (g < 135)
        coeur = (r > 215) & (g > 180) & ndimage.binary_erosion(ndimage.binary_closing(rose, iterations=9), iterations=3)
        plante = ndimage.binary_opening((vert | sapin | rose | bois) & dedans) | coeur
        plein = ndimage.binary_closing(np.pad(plante, 4), iterations=2)[4:-4, 4:-4] & dedans   # la plante seule, sans son liseré de fond
        lp, np_ = ndimage.label(plein)
        if np_: plein = np.isin(lp, 1 + np.where(ndimage.sum(plein, lp, range(1, np_ + 1)) >= 90)[0])
        garde = ndimage.gaussian_filter(plein.astype(float), .6) > .35
        retire += int((dedans & ~garde).sum()); v[..., 3] = np.where(garde, v[..., 3], 0)
    Image.fromarray(A, "RGBA").save(f"{d0}/{nom}-touffes.webp", quality=93, method=6, exact=True)
    if B is not None: Image.fromarray(B, "RGBA").save(f"{d0}/{nom}-pieces.webp", quality=93, method=6, exact=True)
    print(nom, "points qui n'étaient pas de la plante retirés :", retire)
