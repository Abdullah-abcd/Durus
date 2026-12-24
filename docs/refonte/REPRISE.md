# Refonte de Durus : point de reprise (à lire en premier)

Branche : claude/project-thread-412c6y (partie de claude/project-thread-45k2r6, la version prête mais NON publiée).
Ne pas toucher main : durus--D-026 et D-025 attendent sa réponse dans le QG.
Compiler ici : ANDROID_HOME=/opt/android, script /tmp/build.sh (à refaire si la machine est neuve : sdkmanager platforms;android-35 build-tools;35.0.0). Pas d'émulateur ici (pas de /dev/kvm) : essai sur GitHub.

## Étapes
- [x] Ses mots relevés : SES-MOTS.md
- [x] FAITS-*.md
- [x] ARCHITECTURE.md (lots B0 a B16) et EXPERIENCE.md (Fable)
- [ ] Maquette : sources les plus recentes dans docs/refonte/maquette (images et polices : /mnt/project-files/durus-maquette/src). Finir les 16 corrections, relancer test.js, publier en prive, question durus--D-028 au QG
- [x] Defauts graves repares (wip-fiabilite fusionnee, 40 tests verts)
- [x] B3 (classement, recommandations, plan, progression) et B4 (cartes, mots) finis et fusionnes ici
- [ ] B0, B1, B2, B5 : coupes par la limite de tokens. Travail partiel, NON verifie, dans docs/refonte/wip/lot-bN.patch (partir de 88dcc4b puis `git am`)
- [ ] Ensuite B6 (Room), B7, B8, B13, B9, B10-B12, B14-B16 (ARCHITECTURE.md, partie 10)

## Prochaine etape exacte
1. Maquette. 2. Finir B1 et B2, puis B0 et B5. 3. Fusionner, tous les tests, puis B6.

## A savoir pour la suite
- B3 : l'appelant met toutes les videos planifiees dans `kept` et appelle `refill` apres chaque done, rollOver ou changement de regle. Classement hors du fil d'affichage.
- B4 doit etre branche pour ecrire la ligne `word_known` du journal. `lemma_form` : cle (form, lemma), pas form seule.
- `ArabicForm` (B4) et `TextNorm` (B2) doivent donner les memes formes.
- Rien n'est publie, rien n'est essaye sur un vrai telephone.
Sauvegarde du 24/12 03:15 UTC. Aucun agent en cours a cette heure.
