# Maquette 14 : consignes (son avis : ../SES-MOTS-10-maquette.md, à lire en entier ; règles communes : LOTS.md)
Son point principal : **c'est devenu trop chargé**. En écoutant la science on doit être apaisé et concentré. Retirer et cacher d'abord ; chaque écran : UNE chose à faire, le reste à un toucher. Vise « mille fois meilleur » par le calme, la fluidité et des liens entre les parties que les autres applis n'ont pas.

## Partage (les deux agents travaillent en même temps)
- **Agent « calme »** : tout ce qui existe (app.js, app.css, lot-a, lot-b, lot-c, choix.js, essai*.js). Ne touche pas lot-d.
- **Agent « nouveau »** : lot-d.js et lot-d.css seulement.
- Liaison : le lot d fournit les actions `d_parler` (parler arabe), `d_hifz` (mémoriser le Coran), `d_invoc` (toutes les invocations), `d_guide` (guide prière et ablutions), `d_preuves` (hadiths et dictionnaire). L'agent calme pose les entrées : sur Aujourd'hui, parler arabe (fonction à part, pas un genre de vidéo) et la prière (toucher = d_guide) ; dans Coran, d_hifz et d_invoc ; d_preuves discret en bas d'Explorer.
- Tuiles : `(window.NEUFS_LOTS ||= []).push({ v: 14, k, nom, i, im, d })` avec `DEMO[k]`. Les tuiles avec v: 14 sont « Nouveau », les autres passent sous « Avant » (retire celles qui montrent une chose disparue).
- Religion : texte seulement avec sa source citable ; sinon bloc vide marqué « à venir ». Aucun ordre d'étapes, aucune formule, aucun verset écrit de mémoire. Aucun être vivant ni corps dessiné.
- Pas de commit, rien publier. Ne lance pas essai.js en entier avant d'avoir fini (il dure 10 min) ; regarde tes captures à 320 et 360.
