# Refonte de Durus : point de reprise (à lire en premier)

Branche : claude/project-thread-412c6y (partie de claude/project-thread-45k2r6, la version prête mais NON publiée).
Ne pas toucher main : durus--D-026 et D-025 attendent sa réponse dans le QG.
Compiler ici : ANDROID_HOME=/opt/android, script /tmp/build.sh (à refaire si la machine est neuve : sdkmanager platforms;android-35 build-tools;35.0.0). Pas d'émulateur ici (pas de /dev/kvm) : essai sur GitHub.

## Étapes
- [x] Ses mots relevés : SES-MOTS.md
- [x] FAITS-*.md
- [x] ARCHITECTURE.md (lots B0 a B16) et EXPERIENCE.md (Fable)
- [x] Maquette en ligne (privee) : https://claude.ai/artifact/QUyVa2QabjCPpsucRGTwhJ (artifact be2a15f4-2253-46e5-8a18-39ec01508679), sources docs/refonte/maquette. Question durus--D-028 ouverte au QG : NE PAS faire les ecrans B9 a B12 avant son oui.
- [ ] Maquette : 12 petits soucis du 2e testeur a corriger
- [x] Defauts graves repares
- [x] B0 a B5 finis et fusionnes ici (256 essais :core, 48 essais :app, APK compile)
- [ ] B6 (donnees Room), B7 (lecteur Android), correctifs B5 (norm.py tatweel, appel du CLI, sortie prevue apres une vraie baisse)
- [ ] Ensuite B8, B13, puis ecrans B9 a B12, B14 a B16 (ARCHITECTURE.md partie 10)

## A savoir pour la suite
- B3 : l'appelant met toutes les videos planifiees dans `kept` et appelle `refill` apres chaque done, rollOver ou changement de regle. Classement hors du fil d'affichage.
- B4 doit etre branche pour ecrire `word_known` dans le journal. `lemma_form` : cle (form, lemma).
- B1 : brancher PlayerLoop ; delai de 3 s avant NetChanged et delais HTTP 8/15/25 s a faire en B7. R8 doit garder les noms des exceptions NewPipe.
- B0 : ne pas fusionner sur main sans son accord. Apres fusion, la famille ne recoit plus rien sans lancement a la main (PUBLIER.md).
- Rien n'est publie, rien n'est essaye sur un vrai telephone.
