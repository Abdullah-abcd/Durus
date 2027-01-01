"""Contrôle : des restes des nuages peints d'origine restés collés au décor. python3 nuages.py dossier noms... (--corrige)"""
import numpy as np, sys
from PIL import Image
from scipy import ndimage
corrige = '--corrige' in sys.argv
dossier, *noms = [a for a in sys.argv[1:] if a != '--corrige']
for n in noms:
    f = np.array(Image.open(f"{dossier}/{n}-fond.webp").convert("RGB")).astype(int)
    d = np.array(Image.open(f"{dossier}/{n}-decor.webp").convert("RGBA")); al = d[..., 3]
    ciel = al < 20
    pales = ciel & (f[..., 0] > 190) & (f[..., 1] > 220) & (f[..., 2] > 205)
    if pales.sum() < 3000: print(n, "pas de nuage peint"); continue
    q = (f[pales] // 6); u, c = np.unique(q, axis=0, return_counts=True)
    teintes = [u[i] * 6 + 3 for i in np.argsort(c)[::-1][:3] if c[i] > .06 * c.sum()]
    pareil = (al > 0) & np.any([np.abs(f - t).max(2) <= 8 for t in teintes], axis=0)
    pareil = ndimage.binary_opening(pareil, iterations=1)
    lab, k = ndimage.label(pareil); m = np.zeros(al.shape, bool); boites = []
    for i, bo in enumerate(ndimage.find_objects(lab), 1):
        g = tuple(slice(max(0, s.start - 4), s.stop + 4) for s in bo); c = lab[g] == i
        anneau = ndimage.binary_dilation(c, iterations=3) & ~c
        if c.sum() > 80 and ciel[g][anneau].mean() > .25: m[g] |= c; boites.append((bo[1].start, bo[0].start, bo[1].stop, bo[0].stop, int(c.sum()), round(float(ciel[g][anneau].mean()), 2)))
    print(n, "teintes", [t.tolist() for t in teintes], "restes", boites)
    o = np.array(Image.fromarray(d).convert("RGBA")); fondm = np.zeros(o.shape, np.uint8); fondm[...] = (255, 0, 255, 255)
    im = Image.alpha_composite(Image.fromarray(fondm), Image.fromarray(o)).convert("RGB"); a = np.array(im); a[m] = (0, 0, 0); Image.fromarray(a).save(f"v10/vue/nu-{n}.png")
    if corrige:
        zone = ndimage.binary_dilation(m, iterations=12)
        al[zone & np.any([np.abs(f - t).max(2) <= 14 for t in teintes], axis=0)] = 0
        bleu = (f[..., 2] > f[..., 0] + 15) & (f[..., 1] > 215)   # l'ombre bleutée des nuages
        al[zone & bleu] = 0
        Image.fromarray(d, "RGBA").save(f"{dossier}/{n}-decor.webp", quality=93, method=6)
