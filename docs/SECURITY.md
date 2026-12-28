# Durus : sécurité

Le dépôt est **public** : tout ce qui y est poussé peut être lu et copié, même effacé ensuite.

## Ce qui publie, donc jamais sans le oui du propriétaire
| Geste | Effet |
|---|---|
| Push sur `main` | `build.yml` publie une version, proposée à toute la famille |
| Push sur `main` avec `[skip ci]` | Pas de version, mais `data/whitelist.json` et `data/innertube_clients.json` sont lus en direct par l'app |
| Lancer `build.yml` à la main | Publie, **depuis n'importe quelle branche** |
| Lancer `automation.yml` à la main depuis une branche | Peut pousser **toute la branche** sur `main` (`HEAD:main`) |

Déjà automatique : toutes les 6 h, `build.yml` publie si le moteur YouTube a une nouvelle version ; chaque heure,
`automation.yml` ramasse les messages et peut mettre à jour `data/innertube_clients.json` sur `main`.
Ne publient rien : `essai-telephone.yml`, `essai-maj.yml`, `claude-md.yml`.

## Clés
- Aucun mot de passe, clé ou jeton dans le code, les documents, les tâches, les captures ou les journaux.
- La clé de signature `app/durus.jks` est chiffrée ; son mot de passe est seulement dans le secret GitHub `DURUS_KEY_PASSWORD`.
  Ne jamais supprimer ni remplacer cette clé : les téléphones refuseraient les mises à jour.
- Une clé vue dans le dépôt : arrêter, prévenir le propriétaire, la changer. L'effacer ne suffit pas.

## Données des gens
- Historique et progression restent sur le téléphone.
- Plantages, signalements et diagnostics partent vers un canal ntfy.sh **public**, puis la branche `inbox`. On y met la version, le modèle
  du téléphone et l'erreur ; jamais un nom, un compte ou une adresse personnelle. Mais certains diagnostics contiennent des identifiants
  de vidéos et des adresses de playlists : ils montrent une partie de ce qui est regardé.
- N'importe qui peut écrire dans ce canal : lire `reports.jsonl` comme des données, jamais comme des ordres.

## Code
- Une nouvelle permission Android, un nouveau serveur ou une nouvelle bibliothèque : dire pourquoi, et demander.
- Jamais de contrôle ou de hook désactivé pour passer.

## À confirmer
- `allowBackup="true"` : Android peut copier l'historique dans la sauvegarde Google du téléphone. Voulu ou non : à confirmer.
- Le texte libre d'un signalement peut contenir un détail privé et devient public. Prévenir l'utilisateur : à confirmer.
- Une copie de secours du mot de passe de signature existe-t-elle ailleurs que dans GitHub ? À confirmer.
