# Méthode de travail (détails sortis de CLAUDE.md)

À lire avant d'écrire dans le QG, de lancer un agent ou de changer `CLAUDE.md`. Même force que `CLAUDE.md`.

## Agents
- Tiny things: the main chat does them itself. Real work goes to an agent, for a `doing` task, with its T-xxx id in the prompt.
- One agent = one task: it returns a short result and is finished. Never resume or reuse it; stop any that hang.
- Choose by role: the standard model (`sonnet`) by default, the strong one (`opus`) for hard work (difficult bugs, final review).
- The expert (`fable`, the most capable) thinks and decides: architecture, how to add a feature so it fits the app, which features to add,
  design and UI, creative work, hard or non-obvious problems. It gives the orders, other models do the tasks.
  Never to execute or check. Add a `PRECISION MAX: <reason>` line in the prompt.
- A `/goal` always ends with a limit, such as "or stop after 20 turns".
- Let scripts handle large data. Never ask the owner to open a new chat to save context.

## Mémoire cachée
Write to `historique/<id>` as soon as the owner gives a rule, decision, idea or reminder, and after each finished step:
`{project, type, t (200 letters max), at, from, open}`. Types: regle, decision, tache, plan, rappel, promesse, echec, ou,
attente, consigne-retiree. Set `open: false` when done. Never a key, password, address or private detail.

## Fiches du QG
- Au début du travail, à chaque étape et à la fin, une seule fiche : `chats/durus` =
  `{project: "Durus", name, state: working|waiting|done|ready|paused, now: "8 mots au plus", skills: ["skills en cours"], updatedAt}`.
- Une fois par étape terminée : `progress` avec `chat` (nom de ce chat). Chaque tâche a `desc` (le but, en une phrase simple) et `chat`.
- Une question = une fiche `decisions` ou `actions`, jamais cachée dans le texte. Le travail continue pendant ce temps.
- Une action a toujours `expect: ["ce qu'il voit si c'est bon"]` et `otherwise: "quoi faire sinon"`.

## Changer CLAUDE.md
- 200 lignes au plus (contrôlé par `.github/workflows/claude-md.yml`). Les détails vont dans des fichiers lus au besoin.
- Consigne retirée ou déplacée : le jour même, l'écrire dans le QG (onglet Fait) avec son texte, et le dire à Abdullah.
