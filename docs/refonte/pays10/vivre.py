"""Plantes vivantes sans découpe visible, commun à toutes les images, après prep / propre / fusion.
L'image d'origine reste entière derrière ; chaque morceau qui bouge est une copie un peu agrandie qui la recouvre.
Le script mesure lui-même, morceau par morceau, jusqu'où il peut tourner sans rien découvrir : au-delà, c'est interdit.
python3 vivre.py dossier noms..."""
import numpy as np, json, sys, cv2
from PIL import Image
from scipy import ndimage
args = sys.argv[1:]; sys.argv = sys.argv[:1]
import propre; propre.pieces = lambda *a: None

def couleurs(rgb):
    r, g, b = [rgb[..., k].astype(int) for k in range(3)]
    vert = (g > b - 8) & (g > r - 28) & (g - b > 18) & (g < 225) & (r < 205)
    sombre = (g - r > 12) & (g < 165) & (r < 130)                       # feuillage bleu-vert foncé
    rose = (r > 150) & (r - g > 40) & (b > 80) & (r - b > 20) & (g < 205)
    tige = (r < 160) & (r - g > 15) & (g < 110)
    return vert | sombre | tige, rose

def vivre(dossier, nom):
    t = open(f"{dossier}/{nom}.js").read(); deb = t.index("]=") + 2; d = json.loads(t[deb:].rstrip().rstrip(";"))
    if not d["pieces"]: return
    fond = np.array(Image.open(f"{dossier}/{nom}-fond.webp").convert("RGB")); H, W = fond.shape[:2]
    dec = np.array(Image.open(f"{dossier}/{nom}-decor.webp").convert("RGBA"))
    atlas = np.array(Image.open(f"{dossier}/{nom}-pieces.webp").convert("RGBA"))
    anciens = np.zeros((H, W), bool)
    for ax, ay, w, h, x, y, *_ in d["pieces"]: anciens[y:y+h, x:x+w] |= atlas[ay:ay+h, ax:ax+w, 3] > 90
    feuille, rose = couleurs(fond)
    buisson = not rose[anciens].mean() > .04          # des buissons (désert) : ni fleurs ni ciel derrière
    plante = (feuille | rose) if not buisson else anciens.copy()
    plante &= ndimage.binary_dilation(anciens, iterations=14)
    plante = ndimage.binary_opening(plante, iterations=1) | (plante & ndimage.binary_dilation(anciens, iterations=2))
    trous = ndimage.binary_fill_holes(plante) & ~plante; lab, k = ndimage.label(trous)
    for i, bo in enumerate(ndimage.find_objects(lab), 1):     # le coeur clair d'une fleur, jamais un bout de nuage entre des tiges
        bo = tuple(slice(max(0, s.start - 3), s.stop + 3) for s in bo); m = lab[bo] == i
        if m.sum() < 700 and rose[bo][ndimage.binary_dilation(m, iterations=2) & ~m].mean() > .55: plante[bo] |= m
    # l'image derrière : d'origine, entière (ciel seul transparent)
    plein = (dec[..., 3] > 127) | plante
    rgb = np.where(ndimage.binary_dilation(plante | anciens, iterations=8)[..., None], fond, dec[..., :3])
    Image.fromarray(np.dstack([rgb, plein * 255]).astype(np.uint8), "RGBA").save(f"{dossier}/{nom}-decor.webp", quality=93, method=6)
    propre.propre(dossier, nom, trous="ciel_uni" not in d)
    apres = np.array(Image.open(f"{dossier}/{nom}-decor.webp").convert("RGBA")); al_d = apres[..., 3]
    # le détourage ne grignote jamais une plante : ses points redeviennent pleins, bord adouci
    doux = np.clip(cv2.GaussianBlur((plante & (dec[..., 3] > 127)).astype(np.float32), (0, 0), .6) * 255, 0, 255).astype(np.uint8)
    remis = plante & (doux > al_d)
    apres[..., :3][remis] = fond[remis]; al_d[remis] = doux[remis]
    # ni petits points percés entre une fleur et sa feuille : près d'une plante, ce qui n'a pas la couleur du ciel reste plein
    vrai = dec[..., 3] < 20
    ys = [j for j in range(H) if vrai[j].sum() > 20]
    ciel = np.stack([np.interp(np.arange(H), ys, [np.median(fond[j][vrai[j], c]) for j in ys]) for c in range(3)], 1)
    loin = np.sqrt(((fond - ciel[:, None, :]) ** 2).sum(2)) > 55
    nuage = (fond[..., 0] > 200) & (fond[..., 1] > 205)
    perce = (al_d < 250) & loin & ~nuage & ndimage.binary_dilation(plante, iterations=3)
    apres[..., :3][perce] = fond[perce]; al_d[perce] = 255
    # du blanc de nuage resté coincé entre des tiges : il devient du ciel (les nuages du moteur passent derrière)
    r, g, b = [fond[..., i].astype(int) for i in range(3)]
    pale = (r > 205) & (g > 208) & (b > 185) & (r - g < 25) & (al_d > 0) & ~plante
    bas_ciel = np.where((dec[..., 3] < 20).sum(1) > 40)[0].max(initial=0)      # jusqu'où descend le ciel
    lab, k = ndimage.label(pale); n_blanc = 0
    for i, bo in enumerate(ndimage.find_objects(lab), 1):
        bo = tuple(slice(max(0, q.start - 3), q.stop + 3) for q in bo); m = lab[bo] == i
        anneau = ndimage.binary_dilation(m, iterations=2) & ~m
        if m.sum() < 1500 and (plante | (al_d < 20))[bo][anneau].mean() > .65 and feuille[bo][anneau].mean() > .18 and bo[0].start < bas_ciel: al_d[bo][ndimage.binary_dilation(m) & ~plante[bo]] = 0; n_blanc += 1
    print(nom, "poches blanches rendues au ciel", n_blanc)
    Image.fromarray(apres, "RGBA").save(f"{dossier}/{nom}-decor.webp", quality=93, method=6)
    # les morceaux qui bougent : seulement de la plante, avec la marge mesurée
    vign, lst, mesures = [], [], []
    for ax, ay, w, h, x, y, px, py, amp, vit, ph, bob in d["pieces"]:
        m = (atlas[ay:ay+h, ax:ax+w, 3] > 127) & plante[y:y+h, x:x+w]
        lab, k = ndimage.label(m)
        if k > 1: m = np.isin(lab, 1 + np.where(ndimage.sum(m, lab, np.arange(1, k+1)) > 40)[0])
        if m.sum() < 80: continue
        al = np.clip(cv2.GaussianBlur(m.astype(np.float32), (0, 0), .6), 0, 1)
        v = np.dstack([fond[y:y+h, x:x+w], (al * 255).astype(np.uint8)])
        yy, xx = np.where(m)
        piv = (xx.mean(), yy.max()) if buisson else (xx.mean(), yy.mean())
        coupe = x + xx.min() <= 1 or x + xx.max() >= W - 2 or y + yy.min() <= 1
        P = 24; grand = np.zeros((h + 2*P, w + 2*P), np.float32); grand[P:P+h, P:P+w] = m
        dur = ndimage.binary_erosion(grand > .5, iterations=1)
        def permis(e):
            best = 0
            for a in np.arange(.01, .161, .01):
                for s in (-1, 1):
                    M = cv2.getRotationMatrix2D((float(piv[0]+P), float(piv[1]+P)), float(np.degrees(a*s)), e)
                    couvre = cv2.warpAffine(grand, M, (w+2*P, h+2*P)) > .5
                    if (dur & ~couvre).sum() > .006 * dur.sum(): return best
                best = a
            return best
        ech, a = 1.0, 0.0
        if not coupe:
            for ech in (1.07, 1.11, 1.15):
                a = permis(ech)
                if a >= .06: break
        mesures.append(a)
        if a < .025: continue   # ne bougerait pas : l'image d'origine suffit, aucune copie (donc aucun défaut possible)
        vign.append(v)
        lst.append([w, h, x, y, round(float(x + piv[0]), 1), round(float(y + piv[1]), 1), round(float(a), 3), vit, ph, round(ech, 3)])
    AW = 1024; x = y = hl = 0; pos = []
    for v in vign:
        h, w = v.shape[:2]
        if x + w > AW: x = 0; y += hl + 2; hl = 0
        pos.append((x, y)); x += w + 2; hl = max(hl, h)
    A = np.zeros((y + hl, AW, 4), np.uint8)
    for (px, py), v in zip(pos, vign): A[py:py+v.shape[0], px:px+v.shape[1]] = v
    Image.fromarray(A, "RGBA").save(f"{dossier}/{nom}-pieces.webp", quality=93, method=6, exact=True)
    d["pieces"] = [[px, py, *p] for (px, py), p in zip(pos, lst)]
    open(f"{dossier}/{nom}.js", "w").write(t[:deb] + json.dumps(d, separators=(",", ":"), ensure_ascii=False) + ";\n")
    ms = np.array(mesures)
    print(f"{nom}: {len(ms)} morceaux mesurés, {int((ms > 0).sum())} bougent, angle permis moyen {ms[ms > 0].mean() if (ms>0).any() else 0:.3f}, immobiles (bord ou trop fragiles) {int((ms == 0).sum())}")

for n in args[1:]: vivre(args[0], n)
