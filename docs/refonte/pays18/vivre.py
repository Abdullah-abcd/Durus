"""Plantes vivantes sans découpe visible, commun à toutes les images, après prep / propre / fusion.
L'image d'origine reste entière derrière ; chaque morceau qui bouge est une copie un peu agrandie qui la recouvre.
Le script mesure lui-même, morceau par morceau, jusqu'où il peut tourner sans rien découvrir : au-delà, c'est interdit.
python3 vivre.py dossier noms..."""
import numpy as np, json, sys, cv2, os
from PIL import Image
from scipy import ndimage
args = sys.argv[1:]; sys.argv = sys.argv[:1]
import propre; propre.pieces = lambda *a: None

def couleurs(rgb):
    r, g, b = [rgb[..., k].astype(int) for k in range(3)]
    vert = (g > b - 8) & (g > r - 28) & (g - b > 18) & (g < 225) & (r < 205)
    sombre = (g - r > 12) & (g < 165) & (r < 130) & (g > b + 4)                       # feuillage bleu-vert foncé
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

def terre_cuite(f):
    r, g, b = [f[..., c].astype(int) for c in range(3)]
    return (r - g > 80) & (r - b > 75) & (b < g - 15) & (r > 120)         # orangé, jamais le rose d'une fleur

def les_pots(f):
    """Chaque pot de terre cuite, ouverture et terre comprises (son enveloppe)."""
    lab, k = ndimage.label(ndimage.binary_closing(terre_cuite(f), iterations=2)); m = np.zeros(lab.shape, np.uint8)
    for i, bo in enumerate(ndimage.find_objects(lab), 1):
        yy, xx = np.where(lab[bo] == i)
        if 900 < len(yy) < 40000 and len(yy) > .35 * lab[bo].size:       # un pot : plein et de petite taille, pas un rocher
            cv2.fillConvexPoly(m, cv2.convexHull(np.c_[xx + bo[1].start, yy + bo[0].start].astype(np.int32)), 1)
    return m > 0

def touffes(dossier, nom, D=9):
    """Chaque touffe entière se balance autour de son attache. Le fond caché derrière elle est reconstruit,
    donc rien ne reste en place (ni trace, ni trou) et aucune touffe n'est laissée immobile."""
    t = open(f"{dossier}/{nom}.js").read(); deb = t.index("]=") + 2; d = json.loads(t[deb:].rstrip().rstrip(";"))
    if not d["pieces"] and nom not in SOURCES: return
    fond = np.array(Image.open(f"{dossier}/{nom}-fond.webp").convert("RGB")); H, W = fond.shape[:2]
    dec = np.array(Image.open(f"{dossier}/{nom}-decor.webp").convert("RGBA")); al = dec[..., 3]
    anciens = SOURCES[nom]
    feuille, rose = couleurs(fond)
    buisson = rose[anciens].mean() <= .04 and feuille[anciens].mean() < .7      # touffes sèches du désert
    plante = ((feuille | rose) if not buisson else anciens) & ndimage.binary_dilation(anciens, iterations=14) & (al > 60)
    # toute la plante d'un seul tenant : on suit sa couleur depuis les morceaux connus (aucune feuille laissée derrière)
    matiere = (feuille | rose) & (al > 60) if not buisson else plante          # tiges fines comprises
    if not buisson:
        entier = ndimage.binary_dilation(plante & matiere, structure=np.ones((3, 3)), mask=matiere, iterations=70)
        lb, kb = ndimage.label(entier, structure=np.ones((3, 3)))
        for i, bo in enumerate(ndimage.find_objects(lb), 1):      # une plante isolée : tout entière ; un massif lointain : on n'y touche pas
            m = lb[bo] == i
            if (m & plante[bo]).any() and (m.sum() < 25000 or (m.sum() < 60000 and m.sum() < 5 * (m & plante[bo]).sum())): plante[bo] |= m
    plante = ndimage.binary_closing(plante | (anciens & (al > 60)), iterations=3)
    plante = ndimage.binary_fill_holes(plante) | (plante & (al > 60))          # les coeurs clairs des fleurs en font partie
    plante &= al > 60
    pots = les_pots(fond)                                                                      # le pot et sa terre
    if not buisson: plante &= ~(pots & (fond[..., 1].astype(int) < fond[..., 0].astype(int) + 8))                            # seul le vert qui passe devant reste
    lab, k = ndimage.label(plante)
    garde = [i for i in range(1, k + 1) if (lab == i).sum() >= 150 and (anciens[lab == i].mean() > .2 or anciens[lab == i].sum() > 400)]
    pres = ndimage.binary_dilation(np.isin(lab, garde), iterations=22)          # un bout de tige à côté d'une touffe en fait partie
    garde += [i for i in range(1, k + 1) if i not in garde and (lab == i).sum() >= 40 and pres[lab == i].any() and anciens[lab == i].sum() >= 0 and (lab == i).sum() < 4000]
    toutes = np.isin(lab, garde)
    if not garde: return
    rgb = dec[..., :3].copy()
    r_, g_, b_ = [fond[..., c].astype(int) for c in range(3)]
    pot = pots & (not buisson) & ~toutes & (fond[..., 1].astype(int) < fond[..., 0].astype(int) + 8)   # le pot et sa terre restent tels quels
    R = ndimage.binary_dilation(toutes, iterations=5) & ~pot & (al > 0)          # large : aucune trace ni ombre pâle
    source = ~ndimage.binary_dilation(toutes, iterations=5) & ~pot
    _, (iy, ix) = ndimage.distance_transform_edt(~source, return_indices=True)    # aplats : la couleur voisine, nette, ou le ciel
    ciel = R & (al[iy, ix] < 128)
    lieu = rgb[iy, ix].copy()
    dans = pots & ~ndimage.binary_dilation(toutes, iterations=1) & (al > 250) & (fond.astype(int).sum(2) < 330)   # la terre visible
    if not buisson and dans.sum() > 100:                                        # dans l'ouverture d'un pot : de la terre, pas du mur
        _, (jy, jx) = ndimage.distance_transform_edt(~dans, return_indices=True)
        q = R & pots & ~ndimage.binary_erosion(terre_cuite(fond)); lieu[q] = rgb[jy[q], jx[q]]; ciel &= ~q
    fond_al = np.where(ciel, 0, np.where(R, 255, al)); fond_rgb = np.where(R[..., None], cv2.medianBlur(lieu.astype(np.uint8), 5), rgb)
    zone = ndimage.binary_dilation(toutes, iterations=9)                        # ni liseré fin qui resterait en place
    fond_al = np.where(zone & ~ndimage.binary_opening(fond_al > 60, structure=np.ones((3, 3)), iterations=2), 0, fond_al)
    vign, lst = [], []
    for n, i in enumerate(garde):
        c = ndimage.binary_dilation(lab == i, iterations=1) & (al > 0)
        yy, xx = np.where(c); x0, x1, y0, y1 = xx.min(), xx.max() + 1, yy.min(), yy.max() + 1
        v = np.dstack([rgb[y0:y1, x0:x1], np.where(c[y0:y1, x0:x1], al[y0:y1, x0:x1], 0)]).astype(np.uint8)
        g, dr, ha, ba = x0 <= 1, x1 >= W - 1, y0 <= 1, y1 >= H - 1
        M_ = 20                                       # au bord de l'image, la touffe continue hors champ
        v = cv2.copyMakeBorder(v, M_ * ha, M_ * ba, M_ * g, M_ * dr, cv2.BORDER_REPLICATE)
        ox0, oy0 = x0 - M_ * g, y0 - M_ * ha
        if g or dr or ha:                             # attachée au bord : elle tourne autour de ce bord
            bord = (g & (xx <= 1)) | (dr & (xx >= W - 2)) | (ha & (yy <= 1))
            px, py = float(xx[bord].mean()), float(yy[bord].mean())
        else:                                         # posée : elle tourne autour de son pied
            bas = yy >= y1 - max(3, (y1 - y0) // 12); px, py = float(xx[bas].mean()), float(y1 - 1)
        rayon = float(np.hypot(xx - px, yy - py).max())
        amp = round(min(.06, D / max(1, rayon)), 4)
        vign.append(v); lst.append([v.shape[1], v.shape[0], int(ox0), int(oy0), round(px, 1), round(py, 1), amp, round(.75 + .45 * (n * .618 % 1), 2), round(n * 2.4 % 6.28, 2)])
    AW = max(1024, max(v.shape[1] for v in vign)); x = y = hl = 0; pos = []
    for v in vign:
        h, w = v.shape[:2]
        if x + w > AW: x = 0; y += hl + 2; hl = 0
        pos.append((x, y)); x += w + 2; hl = max(hl, h)
    A = np.zeros((y + hl, AW, 4), np.uint8)
    for (px, py), v in zip(pos, vign): A[py:py+v.shape[0], px:px+v.shape[1]] = v
    Image.fromarray(A, "RGBA").save(f"{dossier}/{nom}-touffes.webp", quality=93, method=6, exact=True)
    Image.fromarray(np.dstack([fond_rgb, fond_al]).astype(np.uint8), "RGBA").save(f"{dossier}/{nom}-decor.webp", quality=93, method=6)
    # chaque petite fleur suit sa touffe
    d["touffes"] = []
    num = {i: n for n, i in enumerate(garde)}; enfants = [[] for _ in garde]
    for j, p in enumerate(d["pieces"]):
        x, y, w, h = p[4], p[5], p[2], p[3]; z = lab[y:y+h, x:x+w]; z = z[np.isin(z, garde)]
        if len(z): enfants[num[int(np.bincount(z).argmax())]].append(j)
    d["touffes"] = [[px, py, *q, e] for (px, py), q, e in zip(pos, lst, enfants)]
    open(f"{dossier}/{nom}.js", "w").write(t[:deb] + json.dumps(d, separators=(",", ":"), ensure_ascii=False) + ";\n")
    print(nom, "touffes", len(lst), "amplitude moyenne %.3f" % np.mean([q[6] for q in lst]))

def nettoie_uni(dossier, nom):
    """Ciel d'une seule couleur : on retire exactement cette couleur des bords (plus de liseré) et des recoins entre les feuilles."""
    t = open(f"{dossier}/{nom}.js").read()
    if '"ciel_uni":true' not in t: return
    f = np.array(Image.open(f"{dossier}/{nom}-fond.webp").convert("RGB")).astype(np.float32)
    dec = np.array(Image.open(f"{dossier}/{nom}-decor.webp").convert("RGBA")); al = dec[..., 3].astype(np.float32) / 255; rgb = dec[..., :3].astype(np.float32)
    ciel = al < .5; S = np.median(f[:60].reshape(-1, 3), 0); d = np.sqrt(((f - S) ** 2).sum(2))
    feuille, _ = couleurs(f.astype(np.uint8)); vege = feuille | ((f[..., 0] > f[..., 2] + 40) & (f[..., 0] < 235))     # feuillage ou tronc
    lab, k = ndimage.label((d < 48) & ~ciel); n = 0
    for i, bo in enumerate(ndimage.find_objects(lab), 1):
        bo = tuple(slice(max(0, q.start - 4), q.stop + 4) for q in bo); m = lab[bo] == i
        a = ndimage.binary_dilation(m, iterations=3) & ~m
        if 3 <= m.sum() < 3000 and (vege | ciel)[bo][a].mean() > .8 and vege[bo][a].mean() > .25 and np.median(d[bo][m]) < 36: ciel[bo] |= m; al[bo][m] = 0; n += 1
    bande = ndimage.binary_dilation(ciel, iterations=2) & ndimage.binary_dilation(~ciel, iterations=2)
    dp = np.where(ciel, 0, d)
    _, (iy, ix) = ndimage.distance_transform_edt(ndimage.maximum_filter(dp, 5) != dp, return_indices=True)   # la couleur franche la plus proche
    F = f[iy, ix]; u = F - S; nu = (u ** 2).sum(2)
    a = np.clip(((f - S) * u).sum(2) / np.maximum(nu, 1), 0, 1); a = np.clip((a - .1) / .8, 0, 1)
    net = bande & (nu > 45 ** 2)
    al = np.where(net, a, al)
    pur = np.clip((f - (1 - a[..., None]) * S) / np.maximum(a[..., None], .05), 0, 255)
    rgb = np.where((net & (a < .98))[..., None], np.where((a > .6)[..., None], pur, F), rgb)
    Image.fromarray(np.dstack([rgb, al * 255]).round().astype(np.uint8), "RGBA").save(f"{dossier}/{nom}-decor.webp", quality=95, method=6)
    print(nom, "ciel uni nettoyé, recoins", n)

SOURCES = {}
def anciens_de(dossier, nom):
    t = open(f"{dossier}/{nom}.js").read(); d = json.loads(t[t.index("]=") + 2:].rstrip().rstrip(";"))
    if not d["pieces"]: return
    atlas = np.array(Image.open(f"{dossier}/{nom}-pieces.webp").convert("RGBA")); m = np.zeros((1672, 941), bool)
    for ax, ay, w, h, x, y, *_ in d["pieces"]: m[y:y+h, x:x+w] |= atlas[ay:ay+h, ax:ax+w, 3] > 90
    SOURCES[nom] = m

for n in args[1:]:
    anciens_de(args[0], n); vivre(args[0], n)
    nettoie_uni(args[0], n)
    if n in SOURCES: touffes(args[0], n)
