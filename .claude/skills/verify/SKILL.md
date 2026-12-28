---
name: verify
description: Vérifie un changement de Durus avant de dire « fini » - contrôles rapides, vrai essai sur téléphone virtuel, agent testeur, captures. À utiliser après toute fonction ajoutée, changée ou réparée. Ne publie jamais rien.
---

# Vérifier un changement de Durus

But : prouver que ça marche pour quelqu'un qui utilise l'app, pas seulement que ça compile.

**Interdit ici :** pousser ou fusionner sur `main`, lancer `build.yml` (il publie depuis n'importe quelle branche) ou `automation.yml` (depuis une branche, il peut la pousser entière sur `main`), créer une release.
Vérifié ne veut pas dire publié : la publication attend le oui du propriétaire.

## 1. Contrôles rapides, ici
- `git diff origin/main --stat` : seulement ce qui était prévu, aucune clé, aucun détail privé.
- JSON changé : `python3 -m json.tool <fichier> > /dev/null`.
- Texte ajouté : présent dans `values`, `values-fr` et `values-ar`.
- Hook changé : `python3 .claude/hooks/test_tokens.py` doit dire `OK`.
- Texte religieux ajouté : ouvrir la source citée et comparer. Sans source : à corriger.

Seulement des documents changés ? S'arrêter ici et le dire.

## 2. Téléphone virtuel
Le SDK Android n'est en général pas dans la machine : GitHub compile et essaie.
1. Ajouter dans `tests/phone/essai.py` une scène avec les gestes de la fonction. Pour un bug, elle doit échouer avant la correction.
2. Pousser la branche `claude/...`, **sans** `[skip ci]` dans le dernier commit. `essai-telephone.yml` part si `app/**` ou `tests/phone/**`
   change : tests unitaires, compilation, puis français, arabe sombre, grand texte, sans internet, petit écran.
3. À la fin (45 min au plus) : `git fetch origin test-report && git show origin/test-report:status.txt`.
   Cette branche est partagée et réécrite à chaque essai : `sha` doit être **ton** commit. Sinon, ce n'est pas ta preuve.
4. Lire `rapport.json` (`reussi`, `plantage`, `petits_boutons`, `sans_nom`), puis **regarder les captures**. Échec : `build.log`, même branche.

Mise à jour dans l'app changée : aussi `essai-maj.yml` (il part si `tests/phone/essai_maj.py` change), résultat sur `maj-report`, même contrôle du `sha`.

`ci-report` ne parle que de `build.yml`, donc de `main` : le lire pour une version déjà publiée, jamais comme preuve pour ta branche.

## 3. Agent `testeur`
Lui donner la branche, le commit, ce que la fonction doit faire et le T-xxx. Corriger, refaire l'étape 2, puis lancer un **nouveau** `testeur`.
5 tours au plus, puis dire ce qui reste. Chaque cas trouvé devient un test automatique.

## 4. Relecture
`/code-review medium` sur le changement. Corriger les vrais problèmes, puis revérifier.

## 5. Réponse, courte
- **Réussi**, **à corriger** ou **pas pu vérifier**, avec le commit, les cas essayés et les captures.
- Un essai sauté ou rouge se dit. Ne jamais désactiver un test pour passer.
- Toujours finir par ce qui n'est pas prouvé sur un vrai téléphone.

## Ce que le téléphone virtuel ne prouve pas
- Lecture YouTube sur une vraie connexion : le blocage dépend de l'adresse du réseau.
- Écrans d'installation des marques (Xiaomi, Samsung), Play Protect, installation lente.
- Son écran éteint pendant longtemps, casque Bluetooth, appels, batterie et économie d'énergie.
- Vitesse et chaleur d'un vrai téléphone, réseau mobile faible, sensation des gestes.
- La justesse d'un texte religieux ou d'une traduction : seulement la source et une personne compétente.

Un essai sur un vrai téléphone, même réussi, ne couvre que ce modèle, cette version d'Android et ce réseau.
