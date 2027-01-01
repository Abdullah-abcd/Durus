"""Une nouvelle image (prompt « ciel nu ») devient une scène : python3 auto.py dossier
Par image, seulement : où est l'eau, le sol, les plantes, les fenêtres, la lune. Tout le reste est automatique."""
import numpy as np, json, sys, subprocess
from PIL import Image, ImageDraw
from scipy import ndimage
W, H = 941, 1672; U = "images/"
SCENES = {
 "djeddah": dict(f="cc7ee6d5", nom="Al-Balad, Djeddah", detail="Le quartier ancien, Arabie saoudite", penchant=.1, astre=[300, 160],
   sol=[(0,1440),(300,1340),(600,1290),(660,1440),(941,1600),(941,1672),(0,1672)], plantes=[(715,1250,940,1420)],
   fen=[(68,563,34,95),(130,563,36,100),(180,588,30,90),(227,614,30,90),(685,525,36,110),(738,485,34,110),(790,443,38,115),(858,433,32,105),(363,963,12,42),(386,967,13,42),(405,972,12,42),(423,978,11,38),(577,912,12,42),(594,903,13,44),(609,895,13,46),(634,884,16,46)]),
 "iskanderkul": dict(f="6c422e78", nom="Lac d’Iskanderkul", detail="Tadjikistan", penchant=-.08, astre=[330, 190],
   eau=[(0,1045),(941,1045),(941,1470),(870,1480),(720,1500),(590,1500),(470,1580),(360,1540),(200,1490),(60,1470),(0,1500)],
   sol=[(0,1500),(180,1520),(400,1580),(470,1600),(640,1520),(820,1540),(941,1500),(941,1672),(0,1672)], plantes=[(560,1340,830,1525)]),
 "kashan": dict(f="ca5a387c", nom="Jardin de Fin", detail="Kashan, Iran", penchant=.07, astre=[620, 190],
   eau=[[(300,1165),(450,1165),(941,1290),(941,1335),(520,1335)],[(535,1375),(941,1375),(941,1530),(690,1530)]],
   sol=[(0,1520),(340,1520),(340,1240),(440,1360),(440,1420),(690,1600),(941,1610),(941,1672),(0,1672)], plantes=[(35,1250,300,1475)],
   fen=[(200,852,62,86),(201,1003,62,112),(376,936,42,162),(325,932,22,166),(504,888,40,86),(491,1025,42,92)]),
 "maldives": dict(f="847f5eda", poches=890, nom="Plage de Fulhadhoo", detail="Maldives", penchant=.2, astre=[560, 180],
   eau=[[(0,965),(200,955),(430,985),(480,1010),(400,1060),(200,1130),(0,1190)],[(420,930),(941,920),(941,1320),(720,1240),(600,1150),(700,1040),(620,985),(450,950)]],
   sol=[(0,1250),(330,1100),(520,1010),(600,1040),(560,1150),(700,1280),(941,1360),(941,1672),(0,1672)], plantes=[(475,1320,845,1590),(0,595,200,760),(150,710,285,830),(255,775,345,865)]),
}
def poly(p):
    m = Image.new("L", (W, H), 0); ImageDraw.Draw(m).polygon(p, fill=255); return np.array(m) > 0
rng = np.random.default_rng(5)
def points(m, n):
    yy, xx = np.where(m); k = rng.choice(len(yy), min(n, len(yy)), replace=False); return [[int(xx[i]), int(yy[i])] for i in k]

def preparer(dossier, nom, c):
    im = np.array(Image.open(U + c["f"] + "-image.png").convert("RGB").resize((W, H))); f = im.astype(float)
    r, g, b = [im[..., i].astype(int) for i in range(3)]
    Image.fromarray(im).save(f"{dossier}/{nom}-fond.webp", quality=93, method=6)
    # le ciel est d'une seule couleur : on la remplit depuis le haut
    ref = np.median(f[:60].reshape(-1, 3), 0); d = np.sqrt(((f - ref) ** 2).sum(2))
    lab, n = ndimage.label(d < 22); haut = np.unique(lab[0]); ciel = np.isin(lab, haut[haut > 0])
    vert = (g > b + 15) & (g > r - 25) & (r < 215)
    poches = (d < 30) & ~ciel; lp, k = ndimage.label(poches)      # du ciel enfermé entre des feuilles
    for i, bo in enumerate(ndimage.find_objects(lp), 1):
        bo = tuple(slice(max(0, s.start - 3), s.stop + 3) for s in bo); m = lp[bo] == i
        a = ndimage.binary_dilation(m, iterations=2) & ~m
        if 8 < m.sum() and ((m.sum() < 4000 and vert[bo][a].mean() > .7 and bo[0].start < 1000) or bo[0].start < c.get("poches", 0)): ciel[bo] |= m
    Image.fromarray(np.dstack([im, np.where(ciel, 0, 255)]).astype(np.uint8), "RGBA").save(f"{dossier}/{nom}-decor.webp", quality=93, method=6)
    # plantes : fleurs et feuilles trouvées par leur couleur dans les rectangles donnés
    rose = (r > 190) & (r - g > 40) & (b > 90) & (g < 215)
    pieces, fleurs = [], []
    for x0, y0, x1, y1 in c.get("plantes", []):
        z = np.zeros((H, W), bool); z[max(0, y0 - 70):y1 + 70, max(0, x0 - 70):x1 + 70] = True   # large : rien n'est coupé par le rectangle
        fl = ndimage.binary_fill_holes(ndimage.binary_closing(rose & z, iterations=3))
        for m, vit in ((fl, 1.6), (vert & z & ~fl, 1.2)):
            m = ndimage.binary_opening(m, iterations=1)
            if vit < 1.5:   # chaque grande feuille à part (on coupe aux tiges), elle tourne autour de son coeur
                noyau, n_ = ndimage.label(ndimage.binary_erosion(m, iterations=9))
                if n_:
                    _, (iy, ix) = ndimage.distance_transform_edt(noyau == 0, return_indices=True)
                    lab = np.where(ndimage.binary_dilation(noyau > 0, structure=np.ones((3, 3)), iterations=18) & m, noyau[iy, ix], 0); k = n_
                else: lab, k = ndimage.label(m)
            else: lab, k = ndimage.label(m)
            for i in range(1, k + 1):
                q = lab == i
                if vit < 1.5: q = ndimage.binary_dilation(ndimage.binary_opening(q, iterations=4), structure=np.ones((3, 3)), iterations=6) & (lab == i)   # sans les tiges fines, elles restent derrière
                if q.sum() < 120: continue
                cy, cx = ndimage.center_of_mass(q)
                if not (x0 <= cx < x1 and y0 <= cy < y1): continue
                q = ndimage.binary_erosion(q, iterations=1); yy, xx = np.where(q)
                pieces.append((q, (xx.mean(), yy.mean()), vit))
                if vit > 1.5: fleurs.append([int(xx.mean()), int(yy.mean())])
    AW = 1024; x = y = hl = 0; lst = []; vign = []
    for q, piv, vit in pieces:
        yy, xx = np.where(q); a, e, b0, b1 = yy.min(), yy.max() + 1, xx.min(), xx.max() + 1; w, h = b1 - b0, e - a
        if x + w > AW: x = 0; y += hl + 2; hl = 0
        lst.append([int(x), int(y), int(w), int(h), int(b0), int(a), float(piv[0]), float(piv[1]), .12, float(vit + rng.uniform(0, .4)), float(rng.uniform(0, 6.3)), 1])
        vign.append(np.dstack([im[a:e, b0:b1], q[a:e, b0:b1] * 255]).astype(np.uint8)); x += w + 2; hl = max(hl, h)
    A = np.zeros((max(1, y + hl), AW, 4), np.uint8)
    for p, v in zip(lst, vign): A[p[1]:p[1]+p[3], p[0]:p[0]+p[2]] = v
    if lst: Image.fromarray(A, "RGBA").save(f"{dossier}/{nom}-pieces.webp", quality=93, method=6, exact=True)
    teinte = [int(v) for v in ref]; clair = [min(255, int(v + (255 - v) * .6)) for v in ref]
    d_ = dict(id=nom, nom=c["nom"], detail=c["detail"], meteo="pluie", penchant=c["penchant"], pieces=lst, fleurs=fleurs,
              sols=points(poly(c["sol"]), 500), murs=[], ciel=[[0, teinte[0] - 12, teinte[1] - 8, teinte[2]], [420, *teinte], [1100, *clair]], ciel_uni=True)
    if "eau" in c:
        zones = c["eau"] if isinstance(c["eau"][0], list) else [c["eau"]]
        e = np.zeros((H, W), bool)
        for z in zones: e |= poly(z)
        eau = (b - r > 25) & (g - r > 20)
        # un reflet (montagne rose, neige) est de l'eau aussi ; seuls les objets posés au bord de la zone ne bougent pas
        hautz = int(np.where(e.any(1))[0].min())
        lo, _ = ndimage.label(e & ~eau); bord = ndimage.binary_dilation(~e, iterations=3) & e; bord[:hautz + 25] = False
        fixes = np.isin(lo, [v for v in np.unique(lo[bord]) if v])
        e &= ~ndimage.binary_dilation(fixes, iterations=1)
        e = ndimage.binary_opening(e, iterations=1)
        top = int(np.where(e.any(1))[0].min()); d_["eau"] = top
        Image.fromarray(np.dstack([im, e * 255]).astype(np.uint8)[top:], "RGBA").save(f"{dossier}/{nom}-eau.webp", quality=92, method=6)
        d_["surface"] = points(e, 500)
        if fleurs: d_["petales"] = "eau" if nom == "iskanderkul" else None
    d_["astre"] = c["astre"]
    if c.get("fen"): d_["fenetres"] = [list(q) for q in c["fen"]]
    open(f"{dossier}/{nom}.js", "w").write(f'(window.SCENE=window.SCENE||{{}})["{nom}"]=' + json.dumps(d_, separators=(",", ":"), ensure_ascii=False) + ";\n")
    print(nom, "ciel %.0f%%" % (100 * ciel.mean()), "morceaux", len(lst), "fleurs", len(fleurs))

dossier = sys.argv[1]
for n, c in SCENES.items(): preparer(dossier, n, c)
subprocess.run([sys.executable, "vivre.py", dossier, *SCENES], check=True)
