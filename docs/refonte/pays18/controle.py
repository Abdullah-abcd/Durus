"""Contrôle à lancer en dernier : python3 controle.py dossier noms...
Au repos, le décor plus les morceaux qui bougent doit redonner exactement l'image d'origine.
Toute tache différente (trou, rocher mangé, plante coupée, rond sur une feuille) est signalée."""
import json, sys, numpy as np
from PIL import Image
from scipy import ndimage
d = sys.argv[1]; mauvais = 0
for nom in sys.argv[2:]:
    t = open(f"{d}/{nom}.js").read(); j = json.loads(t[t.index("]=") + 2:].rstrip(";\n"))
    fond = Image.open(f"{d}/{nom}-fond.webp").convert("RGB"); dec = Image.open(f"{d}/{nom}-decor.webp").convert("RGBA")
    img = dec.copy()
    for atl, l in (("touffes", j.get("touffes", [])), ("pieces", j["pieces"])):
        if not l: continue
        A = Image.open(f"{d}/{nom}-{atl}.webp").convert("RGBA")
        for q in l:
            ax, ay, w, h, x, y = q[:6]; img.alpha_composite(A.crop((ax, ay, ax + w, ay + h)), (max(0, x), max(0, y)), (max(0, -x), max(0, -y)))
    # un tronc ou une feuille effacés avec le ciel (même reliés au ciel) : on les remet ; puis on ôte le liseré de ciel au bord
    v = np.array(dec); f = np.array(fond).astype(int); ciel = np.median(f[:40].reshape(-1, 3), 0); loin = np.abs(f - ciel).max(2)
    r, g, b = f[..., 0], f[..., 1], f[..., 2]
    perdu = (v[..., 3] <= 128) & (loin > 60) & ((r > b + 15) | (g > b + 20)) & (f.min(2) < 180)
    couvert = np.zeros(loin.shape, bool)                      # jamais sous un morceau qui bouge : il se dédoublerait
    for atl, l in (("touffes", j.get("touffes", [])), ("pieces", j["pieces"])):
        if not l: continue
        A = np.array(Image.open(f"{d}/{nom}-{atl}.webp").convert("RGBA"))
        for q in l:
            ax, ay, w, h, x, y = q[:6]; y0, x0, y1, x1 = max(y, 0), max(x, 0), min(y + h, loin.shape[0]), min(x + w, loin.shape[1])
            couvert[y0:y1, x0:x1] |= A[ay + y0 - y:ay + y1 - y, ax + x0 - x:ax + x1 - x, 3] > 40
    couvert = ndimage.binary_dilation(couvert, iterations=3)
    perdu = ndimage.binary_opening(perdu) & ~couvert
    if perdu.sum():
        perdu = ndimage.binary_dilation(perdu, iterations=2) & (v[..., 3] <= 128) & (loin > 35) & (f.min(2) < 180)
        perdu &= ~couvert; v[perdu, :3] = f[perdu]; v[perdu, 3] = 255; print(f"{nom}: {int(perdu.sum())} points de tronc ou de feuille rendus")
    for _ in range(2):
        lisere = (v[..., 3] > 128) & (np.abs(v[..., :3].astype(int) - ciel).max(2) < 30) & ndimage.binary_dilation(v[..., 3] <= 128)
        v[..., 3][lisere] = 0
    dec = Image.fromarray(v, "RGBA"); dec.save(f"{d}/{nom}-decor.webp", quality=93, method=6, exact=True)
    img = dec.copy()
    for atl, l in (("touffes", j.get("touffes", [])), ("pieces", j["pieces"])):
        if not l: continue
        A = Image.open(f"{d}/{nom}-{atl}.webp").convert("RGBA")
        for q in l:
            ax, ay, w, h, x, y = q[:6]; img.alpha_composite(A.crop((ax, ay, ax + w, ay + h)), (max(0, x), max(0, y)), (max(0, -x), max(0, -y)))
    a = np.array(img).astype(int); f = np.array(fond).astype(int)
    faux = (a[..., 3] > 128) & (np.abs(a[..., :3] - f).max(2) > 40)
    ciel = np.median(f[:40].reshape(-1, 3), 0)
    vide, _ = ndimage.label(a[..., 3] <= 128); haut = [i for i in np.unique(vide[0]) if i]     # le vrai ciel touche le haut de l'image
    faux |= (a[..., 3] <= 128) & ~np.isin(vide, haut) & (np.abs(f - ciel).max(2) > 70) & (f[..., 0] > f[..., 2])
    faux = ndimage.binary_opening(faux, structure=np.ones((3, 3)))
    lab, n = ndimage.label(faux)
    taches = [(int(s), lab == i + 1) for i, s in enumerate(ndimage.sum(faux, lab, range(1, n + 1))) if s > 60]
    petites = [m for s, m in taches if s < 1500]        # un bout manquant : on remet l'image d'origine à cet endroit
    if petites:
        v = np.array(dec); m = ndimage.binary_dilation(np.any(petites, axis=0), iterations=1)
        v[m, :3] = np.array(fond)[m]; v[m, 3] = 255; Image.fromarray(v, "RGBA").save(f"{d}/{nom}-decor.webp", quality=93, method=6)
        print(f"{nom}: {len(petites)} petits bouts réparés")
    taches = [(s, m) for s, m in taches if s >= 1500]
    total = sum(s for s, _ in taches); mauvais += total > 400
    print(f"{nom}: {len(taches)} taches, {total} points" + ("   À REGARDER" if total > 400 else ""))
    if taches:
        v = np.array(fond); m = np.any([m for _, m in taches], axis=0); v[ndimage.binary_dilation(m, iterations=2)] = (255, 0, 255)
        Image.fromarray(v).save(f"{d}/../vue/controle-{nom}.png")
print("scènes à regarder :", mauvais)
