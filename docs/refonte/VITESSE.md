# Vitesse (lot B14)

## R8 : l'APK léger
- `-PavecR8` : l'APK passe de 22,5 à 6,4 Mo. **Éteint par défaut** : une vraie leçon YouTube doit d'abord jouer sur un vrai téléphone.
- R8 9.1.57 remplace celui d'AGP 8.13 (`settings.gradle.kts`) : [Kotlin 2.4 demande R8 9.1.29 ou plus](https://developer.android.com/build/kotlin-support). AGP, Gradle et KSP ne changent pas.
- Règles : `app/proguard-rules.pro`. Contrôle : `python3 scripts/verifie_r8.py ordinaire.apk r8.apk` (rien de ce qui est cherché par son nom ne manque).
- Pour l'essayer : workflow « Release », canal `essai`, case `r8`. Le canal `famille` refuse cette version.
- Un rapport de plantage R8 garde les noms mais plus les lignes : `retrace mapping.txt rapport.txt`, avec le fichier « mapping » de la même version (gardé 90 jours).
- À vérifier sur le téléphone : lire une leçon, écran éteint, télécharger, ouvrir la barre du savant, attendre une mise à jour.
- Si tout va bien : `avecR8=true` dans `gradle.properties`, et garder « mapping » à chaque version (retirer son `if` dans `release.yml`), puis une version d'essai ordinaire.

## Démarrage
- Après la première image seulement : WorkManager, noms des savants, nettoyages, connexion au lecteur (`DurusApp`, `AppGraph`, `MainActivity`).
- Reste avant : la veille des plantages, l'ouverture de la base et les réglages (l'ancienne interface les lit sur le fil principal jusqu'à B16).
- `-Pstrict=true` écrit dans le journal chaque accès disque ou réseau du fil principal.
- Workflow « Vitesse » (à la main) : mesure le démarrage et écrit `baseline-prof.txt` et `startup-prof.txt`, à ranger dans `app/src/main/baselineProfiles/`.

## Grandes listes
- `SpeedTest` : 50 000 vidéos simulées. `DURUS_SPEED=1 gradle :app:testReleaseUnitTest --tests '*SpeedTest'` écrit `app/build/reports/speed.txt`.
- Ne jamais mettre `extra` en tête d'un index de `video` : la recherche passe de 24 à 916 ms, l'étagère d'Explorer de 0,6 à 43 s.
- Étagère d'Explorer (sur PC, 50 000 leçons) : 487 ms avant ; 70 ms ensuite, quand la liste choisie est déjà gardée dans `cache/explorer.txt` ; 354 ms la première fois, et après chaque nouveau catalogue.
- La recherche de l'ancienne interface est en mémoire (`SearchIndex`, 20 à 90 ms). La requête `LIKE` qui coûtait 104 ms n'était plus appelée : retirée.

## Compose
- `-PcomposeReports` écrit dans `app/build/compose` ce que Compose peut sauter. `app/compose_stability.conf` lui dit quelles valeurs ne changent jamais.
