# Refonte de Durus : point de reprise (à lire en premier)

Branche : claude/project-thread-412c6y (partie de claude/project-thread-45k2r6, la version prête mais NON publiée).
Ne pas toucher main : durus--D-026 et D-025 attendent sa réponse dans le QG.
Compiler ici : ANDROID_HOME=/opt/android, script /tmp/build.sh (à refaire si la machine est neuve : sdkmanager platforms;android-35 build-tools;35.0.0). Pas d'émulateur ici (pas de /dev/kvm) : essai sur GitHub.

## Étapes
- [x] Ses mots relevés : SES-MOTS.md
- [x] FAITS-*.md
- [x] ARCHITECTURE.md (lots B0 a B16) et EXPERIENCE.md (Fable)
- [ ] Maquette : /mnt/project-files/durus-maquette (src/build.py), corriger les 16 problemes puis publier dans le QG
- [x] Defauts graves repares (wip-fiabilite fusionnee, 40 tests)
- [ ] Vague 2 en cours : B0 a B5, chacun sur la branche locale lot-bN (worktree /home/user/w-bN), fusionnee ici par le pilote
