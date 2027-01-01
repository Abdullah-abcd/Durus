"""Contours nets autour d'un ciel remplacé, automatiquement : les pixels du bord qui gardaient la couleur de l'ancien ciel
reprennent la couleur de l'intérieur de l'objet, et le bord est lissé d'un pixel.
contours.py images(.js) nom_image[,nom_image] nom_masque (canal bleu = ciel)"""
import sys, re, base64, io, numpy as np
from PIL import Image
from scipy import ndimage
js, noms, masque = sys.argv[1], sys.argv[2].split(','), sys.argv[3]
s = open(js).read()
def lire(n):
    m = re.search(r'\b%s\s*[:=]\s*"data:image/(\w+);base64,([^"]+)"' % n, s); return m, Image.open(io.BytesIO(base64.b64decode(m.group(2))))
def ecrire(n, img, fmt, **k):
    global s
    b = io.BytesIO(); img.save(b, fmt, **k); m, _ = lire(n)
    s = s[:m.start(1)] + fmt.lower() + ';base64,' + base64.b64encode(b.getvalue()).decode() + s[m.end(2):]
SEUIL = 120
M = np.array(lire(masque)[1].convert('RGB')); ciel = M[..., 2] > 128
loin = ndimage.distance_transform_edt(~ciel)              # distance au ciel, côté objet
dedans = loin > 4
_, (iy, ix) = ndimage.distance_transform_edt(~dedans, return_indices=True)
bord = ~ciel & ~dedans
for n in noms:
    a = np.array(lire(n)[1].convert('RGB'))
    propre = a.copy(); src = a[iy, ix]
    # un détail trop fin pour avoir un intérieur garde sa couleur
    pres = np.hypot(iy - np.arange(a.shape[0])[:, None], ix - np.arange(a.shape[1])) <= 7
    q = bord & pres & (loin <= 3.5); propre[q] = src[q]
    ecrire(n, Image.fromarray(propre), 'WEBP', quality=93, method=6)
serre = ndimage.binary_dilation(ciel, structure=np.ones((3, 3)))   # on rogne le dernier pixel mélangé
M[..., 2] = np.clip(ndimage.gaussian_filter(serre.astype(float), .8) * 255, 0, 255)
# des éclats de ciel de quelques pixels entre un objet et un nuage peint : ce ne sont pas des trous, on les retire
lab, n = ndimage.label(M[..., 2] > 40); aire = np.bincount(lab.ravel()); eclat = (aire < SEUIL) & (np.arange(n + 1) > 0)
M[..., 2][eclat[lab]] = 0
# un petit « trou » dont la couleur d'origine n'est pas celle du ciel (nuage peint vu entre des feuilles) n'est pas du ciel
orig = np.array(lire(noms[0])[1].convert('RGB')); lab, n = ndimage.label(M[..., 2] > 40); aire = np.bincount(lab.ravel())
grand = 1 + int(np.argmax(aire[1:])); ref = np.median(orig[lab == grand], 0)
for i in range(1, n + 1):
    z = lab == i
    if i != grand and aire[i] < 1500 and np.linalg.norm(np.median(orig[z], 0) - ref) > 15: M[..., 2][z] = 0
ecrire(masque, Image.fromarray(M), 'PNG', optimize=True)
open(js, 'w').write(s)
print(js, 'bords refaits :', int(bord.sum()), 'pixels')
