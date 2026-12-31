# Dessiner un personnage (gratuit, sur la machine, rien n'est envoyé)
1. Modèle libre FLUX.2-klein-4B (Apache-2.0, huggingface.co) ; `python3 peins.py travaux.json`, un travail = {out,w,h,seed,p,im:[image de départ]}. Environ 2 min 20 par image 640 x 640 sans carte graphique.
2. Une seule image de départ et « change la pose » : le style et l'homme restent les mêmes.
3. Pose refusée par le modèle (dos plat, front au sol) : la découper et la tourner soi-même (collage*.py), puis demander « Clean up this rough collage, keep the same pose ».
4. Visage et cou : `gr.py image x0 y0 x1 y1` montre une grille, on écrit les contours dans zones/*.json, `gomme.py` les efface et refait le fond. On garde barbe, bonnet, oreille.
5. `sers.py` écrit img/g-*.webp de la maquette. L'écran est gestes.js.
Juger la posture avec la source citée (VOIR dans gestes.js), jamais de mémoire.

Mains ratées : découper la zone (128 px), l'agrandir 4 fois, faire repeindre « seulement les mains », puis la recoller au même endroit avec un bord adouci (31 déc., Al-Fatiha : bien meilleur que de les dessiner à la main).
