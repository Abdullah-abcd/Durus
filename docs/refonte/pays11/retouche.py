"""Retouche d'une ancienne image de Mostar (nuage peint derrière la tour). Les nouvelles images, à ciel uni, n'en ont pas besoin."""
import numpy as np, sys
from PIL import Image
p = f"{sys.argv[1]}/mostar-decor.webp"
d = np.array(Image.open(p).convert("RGBA")); f = np.array(Image.open(p.replace("decor", "fond")).convert("RGB"))
y, x = np.mgrid[0:d.shape[0], 0:d.shape[1]].astype(float)
boite = (x >= 150) & (x < 216) & (y >= 300) & (y < 418)
toit = 326 + (x - 150) * .727                       # bord haut du toit
dehors = (y < toit - 1) | ((x > 200.5) & (y > 368)) | (x > 206)
d[..., 3][boite & dehors] = 0
mur = boite & (x <= 200) & (y >= toit + 1) & (y >= 366)
d[..., :3][mur] = f[mur]; d[..., 3][mur] = 255
Image.fromarray(d, "RGBA").save(p, quality=93, method=6)
