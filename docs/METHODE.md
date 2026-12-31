# Méthode de travail (détails sortis de CLAUDE.md)

À lire avant d'écrire dans le QG, de lancer un agent ou de changer `CLAUDE.md`. Même force que `CLAUDE.md`.

## Agents
- Do the work yourself. An agent only to read a very large volume (about 30,000 tokens or more) where only the result matters, for truly
  parallel work, or for a fresh look when being wrong costs a lot: for a `doing` task, its T-xxx id in the prompt, a narrow brief, the
  cheapest model that is enough.
- One agent = one task: it returns a short result and is finished. Never resume or reuse it; stop any that hang.
- Choose by role, never by name: the cheapest model that passes the check. A stronger one only for hard work (difficult bugs, final review).
- The most capable model thinks and decides (architecture, what to add, design, hard or non-obvious problems), never executes or checks.
  When you use it, show him: say so before and at the end, with why.
- A `/goal` always ends with a limit.
- Let scripts handle large data. Never ask the owner to open a new chat to save context.

## Mémoire cachée
Write to `historique` as soon as the owner gives a rule, decision, idea or reminder, and after each finished step; close the entry
when done. Read the schema on the page. Never a key, password, address or private detail.

## Fiches du QG
- Lis le schéma dans la page. Une seule fiche par chat, tenue à jour au début, à chaque étape et à la fin ; une ligne de progrès par étape finie.
- Une question = une fiche `decisions` ou `actions`, jamais cachée dans le texte. Le travail continue pendant ce temps.
- Une action dit ce qu'il voit si c'est bon, et quoi faire sinon.

## Changer CLAUDE.md
- Court (taille contrôlée par `.github/workflows/claude-md.yml`). Les détails vont dans des fichiers lus au besoin.
- Consigne retirée ou déplacée : le jour même, l'écrire dans le QG (onglet Fait) avec son texte, et le dire à Abdullah.
