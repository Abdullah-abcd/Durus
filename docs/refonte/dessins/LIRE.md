# Dessiner un personnage (gratuit, sur la machine, rien n'est envoyé)
1. Modèle libre FLUX.2-klein-4B (Apache-2.0, huggingface.co) ; `python3 peins.py travaux.json`, un travail = {out,w,h,seed,p,im:[image de départ]}. Environ 2 min 20 par image 640 x 640 sans carte graphique.
2. Une seule image de départ et « change la pose » : le style et l'homme restent les mêmes.
3. Pose refusée par le modèle (dos plat, front au sol) : la découper et la tourner soi-même (collage*.py), puis demander « Clean up this rough collage, keep the same pose ».
4. Visage et cou : `gr.py image x0 y0 x1 y1` montre une grille, on écrit les contours dans zones/*.json, `gomme.py` les efface et refait le fond. On garde barbe, bonnet, oreille.
5. `sers.py` écrit img/g-*.webp de la maquette. L'écran est gestes.js.
Juger la posture avec la source citée (VOIR dans gestes.js), jamais de mémoire.

Mains ratées : découper la zone (128 px), l'agrandir 4 fois, faire repeindre « seulement les mains », puis la recoller au même endroit avec un bord adouci (31 déc., Al-Fatiha : bien meilleur que de les dessiner à la main).

## Maquette 27
- `pied27.py` plie un pied bien dessiné (jamais d'orteils collés), `place27.py tout` le pose dans chaque image de la prière.
- `genou27.py oui` : main droite qui agrippe le genou. `doua27.py` : paumes vers le ciel. `fonds27.py` : jardin et masjid. `cc27.sh` : découpe des objets et icônes.
- Travaux de dessin : `n2-27.json`, `n3-27.json` (peins.py).

## Maquette 28
- `travaux28-*.json` : les demandes données à peins.py (masjid, pont, Wadi Rum, maisons, genou). Icônes du bas : une planche de cinq sur fond blanc, découpée par `decoupe27.py`.
- `index28.py` : l'index du tashahhud. `doua28.py` : les paumes vers le ciel.
- Gardé de côté : main au genou refaite (montre un genou plié et des doigts joints, contraire aux preuves : inclinaison debout, doigts écartés). Le rocher de Wadi Rum : trop étrange.

## Maquette 29 (1er janvier 2027)
- `v29-travaux.json` : toutes les consignes (icônes du menu, mots, arbres en 4 tailles, jardin, sentier, index, pied).
- Références réduites à 288 x 512 avant l'envoi : environ 45 s une image au lieu de 4 minutes, même style.
- `plantes29.py planche.png nom img` découpe une planche « 4 tailles sur une ligne » en nom1..4.webp.
- Sens des 8 mots vérifiés dans kaikki.org (Wiktionnaire), jamais de phrase arabe inventée.
