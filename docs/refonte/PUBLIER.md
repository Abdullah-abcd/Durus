# Publier Durus (`.github/workflows/release.yml`)

Un envoi sur `main` ne publie rien : `build.yml` compile et lance les essais, c'est tout.
Tout part de GitHub > Actions > **Release** > Run workflow, **branche `main`** (une autre branche ne fait rien).

| But | `canal` | Autre champ | Résultat |
|---|---|---|---|
| Version d'essai | `essai` | — | si tous les essais passent : version `v1001`, `v1002`… marquée « prerelease » |
| La donner à la famille | `famille` | `version` = 1002 | le même APK, sans recompiler, devient « latest » |
| Revenir en arrière | `essai` | `depuis` = v1002 | l'ancien code avec un numéro neuf ; puis `famille` |

- Avant un essai : 1 à 3 phrases simples « - … » dans `docs/nouveautes.txt`, sous `[fr]`, `[ar]`, `[en]`. La grande fenêtre de mise à
  jour les montre, avant puis après l'installation. Des lignes que la famille a déjà reçues ne sont pas répétées.
- La famille lit `releases/latest` : GitHub n'y met jamais une « prerelease ».
- Téléphone d'essai : installer la première version d'essai à la main (page Releases, fichier `.apk`, par-dessus l'app),
  puis Réglages > À propos > 7 appuis rapides sur la version : « · essai » s'affiche. Ensuite, tout est proposé seul.
- Toutes les 6 h : un nouveau moteur YouTube est essayé et publié **en essai seulement**. La famille ne le reçoit
  qu'après un lancement `famille` : si YouTube casse la lecture, c'est ce lancement qui répare chez eux.
- Retour refusé si l'ancienne version a une base de données plus ancienne. `depuis` = v87 devrait passer (même base),
  mais n'a jamais été essayé.
- Signature : le travail refuse tout APK dont le certificat n'est pas celui de 1.0.87. Mot de passe : secret
  `DURUS_KEY_PASSWORD`, jamais dans le dépôt.
- `data/` est à part : les téléphones lisent `data/whitelist.json` et `data/innertube_clients.json` directement
  sur `main`. Un changement là arrive chez tous sans version ni essai.
- Les anciennes branches gardent l'ancien `build.yml`, qui publie : ne jamais lancer « Build » à la main sur elles.
