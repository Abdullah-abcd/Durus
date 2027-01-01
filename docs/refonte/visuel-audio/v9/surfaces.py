"""Une image quelconque → carte des surfaces pour la pluie, sans rien dessiner à la main.
python3 surfaces.py image... → image-surf.png (R = proximité, G = nature ×50, B = 0) et image-surf.jpg (contrôle).
Natures : 0 rien (ciel), 1 sol, 2 eau, 3 dessus d'objet (feuilles, toits), 4 paroi (on ne la touche pas)."""
import sys, time, numpy as np, torch
from PIL import Image
from scipy import ndimage
from transformers import OneFormerProcessor, OneFormerForUniversalSegmentation, AutoImageProcessor, AutoModelForDepthEstimation
import os
M = os.environ.get('SEG', 'shi-labs/oneformer_ade20k_swin_large'); D = os.environ.get('PROF', 'depth-anything/Depth-Anything-V2-Small-hf')  # licences MIT et Apache-2.0
t = time.time()
pr = OneFormerProcessor.from_pretrained(M); seg = OneFormerForUniversalSegmentation.from_pretrained(M).eval()
pp = AutoImageProcessor.from_pretrained(D); prof = AutoModelForDepthEstimation.from_pretrained(D).eval()
lab = {int(k): v for k, v in seg.config.id2label.items()}
ids = lambda *mots: [i for i, n in lab.items() if n.split(',')[0] in mots]
CIEL, EAU = ids('sky'), ids('water', 'river', 'sea', 'lake', 'fountain', 'swimming pool', 'waterfall')
SOL = ids('floor', 'earth', 'grass', 'road', 'sidewalk', 'path', 'sand', 'field', 'rug', 'land', 'dirt track', 'stairs', 'stairway', 'step', 'runway', 'mountain', 'hill')
print('chargement %.1f s' % (time.time() - t))
for f in sys.argv[1:]:
    t = time.time(); im = Image.open(f).convert('RGB'); W, H = im.size; n = f.rsplit('.', 1)[0]
    with torch.no_grad():
        o = seg(**pr(images=im, task_inputs=['semantic'], return_tensors='pt'))
        s = pr.post_process_semantic_segmentation(o, target_sizes=[(H, W)])[0].numpy()
        d = prof(**pp(images=im, return_tensors='pt')).predicted_depth
        d = torch.nn.functional.interpolate(d[None], size=(H, W), mode='bicubic')[0, 0].numpy()
    d = (d - d.min()) / (d.max() - d.min())
    ciel, eau, sol = np.isin(s, CIEL), np.isin(s, EAU), np.isin(s, SOL)
    g = ndimage.gaussian_filter(d, 2.5); gy = np.gradient(g, axis=0)
    # le plan du sol : proximité attendue à chaque hauteur, ajustée sur ce qui est reconnu comme sol ou eau
    base = sol | eau; ys = [y for y in range(H) if base[y].sum() > W * .08]
    y0 = np.array(ys); m0 = np.array([np.percentile(d[y][base[y]], 30) for y in ys])
    a, b = np.polyfit(y0, m0, 1)
    for _ in range(3):
        k = np.abs(a * y0 + b - m0) < np.percentile(np.abs(a * y0 + b - m0), 75); a, b = np.polyfit(y0[k], m0[k], 1)
    Y = np.arange(H)[:, None]; plan = a * Y + b; hor = -b / a
    dessus_plan = d - plan                     # ce qui dépasse du sol : des objets
    sous = (Y > hor + 20) & ~ciel
    objet = sous & (dessus_plan > .045) | (~sous & ~ciel)
    # une berge ou une terrasse est plus haute que le plan, mais elle monte comme le sol : c'est du sol aussi
    couche = sous & ~ciel & (gy > .55 * a) & (gy < 1.9 * a) & ((dessus_plan < .2) | sol)
    couche |= sous & sol & (gy > .45 * a) & (gy < 2.4 * a)
    couche = ndimage.binary_opening(couche, iterations=4)
    objet = ndimage.binary_opening(objet & ~couche, iterations=2)
    plat = sous & ~objet
    paroi = plat & (gy < .45 * a) & ~eau       # à peine plus proche quand on descend : c'est vertical
    paroi = ndimage.binary_opening(paroi, structure=np.ones((3, 3)))
    paroi = ndimage.binary_dilation(paroi, iterations=3) & plat & ~eau
    nat = np.zeros((H, W), np.uint8)
    nat[plat] = 1; nat[eau & plat] = 2; nat[paroi] = 4
    # le dessus des objets : juste au-dessus, on voit plus loin
    haut = np.roll(d, 9, axis=0); haut[:9] = d[:9]
    bord = ~ciel & (d - haut > .03)
    nat[ndimage.binary_dilation(bord, iterations=3) & ~ciel] = 3
    Image.fromarray(np.dstack([(d * 255).astype(np.uint8), nat * 50, np.zeros_like(nat)])).resize((W // 2, H // 2), Image.NEAREST).save(n + '-surf.png', optimize=True)
    pal = np.array([[0, 0, 0], [60, 200, 80], [40, 120, 255], [255, 220, 0], [255, 40, 40]])
    v = np.array(im) * .45 + pal[nat] * .55; v[nat == 0] = np.array(im)[nat == 0]
    Image.fromarray(v.astype(np.uint8)).save(n + '-surf.jpg')
    print(f, '%.1f s' % (time.time() - t), {k: round(float((nat == i).mean()) * 100, 1) for i, k in enumerate(['rien', 'sol', 'eau', 'objet', 'paroi'])})
