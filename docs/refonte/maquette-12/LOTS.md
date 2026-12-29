# Maquette 13 : consignes communes aux lots (son avis : ../SES-MOTS-9-maquette.md, à lire en entier)
But : la dernière maquette avant publication, « 100 fois meilleure » : une grand-mère, un enfant de 10 ans, un ado comprennent en 2 secondes, ont plaisir, savent quoi faire.

## Où écrire
- Seulement `lot-X.js` et `lot-X.css` (X = ta lettre). Pour changer un écran existant, enveloppe-le : `const avant = E.jour; E.jour = v => { const r = avant(v); ... return r; }`.
- Si c'est impossible sans toucher `app.js` ou `app.css` : petit Edit ciblé (d'autres agents éditent en même temps : relis juste avant, ne réécris jamais le fichier entier).
- `lot-X.js` : `(window.LOTS = window.LOTS || []).push(api => { const { E, F, A, DEMO, TICK, NOMF, NOMV } = api; ... });` Les autres aides d'`api` : voir la ligne `window.LOTS` à la fin d'app.js. `api.S` = l'état (créé à neuf à chaque démo : pose tes champs avec `||=`).
  E[nom](vue) rend `{scene, type, corps, pied?, seul?}` ; F[nom](arg) une feuille ; A[nom](...args) répond à `data-a="nom:arg"` ; TICK reçoit (dt, écran) ; NOMV/NOMF = nom lisible de tes écrans/feuilles.
- Démonstrations : `DEMO.cle = ['.selecteur-qui-brille', () => { api.S.pile = [{ n: 'jour' }, ...]; }]` et, hors de la fonction, `(window.NEUFS_LOTS = window.NEUFS_LOTS || []).push({ k: 'cle', nom: '3 à 5 mots', i: 'Icone', im: 'nom-image-img/', d: 'Une phrase : quoi toucher.' });`

## Règles
- Français simple, court, sans tiret long ; l'arabe toujours plus grand que le français à côté ; nuit seulement ; icônes et images plutôt que du texte ; gros boutons (44 px) ; aucun mot seul en fin de ligne.
- Religion : aucun verset, hadith, avis ni fait sur un savant écrit de mémoire. Lignes grises « Texte avec sa source, à venir » (`api.gris`, `api.VIENDRA`) ou « Exemple ». Aucune phrase d'IA présentée comme de la science. Aucun être vivant dessiné (le portrait existant seul).
- Aucun prénom réel. Aucune demande réseau. Ne retire rien qui marche.
- Vérifie avec Playwright à 320 et 360 de large (chaque bouton, captures regardées), sans erreur console. Pas de commit, ne publie rien. `essai.js` complet est lancé par le fil, pas par toi.
- Rends en 150 mots au plus : fait, pas fait, ce qui n'est que simulé, ce qu'une vraie version exigerait (coût, données), pour la question à poser au propriétaire.
