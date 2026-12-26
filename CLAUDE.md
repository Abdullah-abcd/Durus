# Instructions for Claude

- Run `python3 .claude/brief.py` first: vision, decisions, roadmap, last 3 versions. Never read `docs/STATE.md` whole
  (it is long): grep it, or `python3 .claude/brief.py v25` for one version.
- Then read crash reports and user reports: `git fetch origin inbox && git show origin/inbox:reports.jsonl`.
- Answer the owner in French (simple words, he works from a phone).
- After each meaningful step, update `docs/STATE.md` and commit, so work survives if a session ends.
- The app has never been compiled locally (no Android SDK in the sandbox): rely on the GitHub
  workflow and read the `ci-report` branch for errors.
- Never commit passwords, keys or tokens.

## Tasks and tokens

- Task register: `tasks.json`, changed only with `python3 .claude/tasks.py add|set|list`. Register every request before
  starting it. Run `list` at the start of a session and after each compaction.
- The main chat only orchestrates and saves its context. Real work goes to an agent, for a `doing` task, with its T-xxx id
  in the prompt. Tiny things: the main chat does them itself.
- One agent = one task: it returns a short result and is finished. Never resume or reuse it; stop any that hang.
  Model: `sonnet` by default, `opus` for hard work (difficult bugs, final review). `fable` is the expert who thinks and decides: architecture,
  how to add a feature so it fits the app, which features to add, design and UI, creative work, hard or non-obvious problems.
  It gives the orders, other models do the tasks. Never to execute or check. Add a `PRECISION MAX: <reason>` line in the prompt.
- Accuracy comes before saving tokens: verify against the source, never guess, say what is not confirmed. Done once, right.
- A `/goal` always ends with a limit, such as "or stop after 20 turns". Answers are always concise.
- When a hook gives a 🔴 line, copy it at the top of the reply.
- Search before reading, read ranges, let scripts handle large data.
- When compacting, aim for about 10% of the current size. Keep: goal, decisions and reasons, open tasks, changed files,
  failing builds, next step. Drop tool output and file contents. Never ask the owner to open a new chat for this.

## Hidden memory
- At the start of a thread and after a compaction, read the QG collection `historique` (this project and `tous`, `open: true`).
  Write to `historique/<id>` as soon as the owner gives a rule, decision, idea or reminder, and after each finished step:
  `{project, type, t (200 letters max), at, from, open}`. Types: regle, decision, tache, plan, rappel, promesse, echec, ou,
  attente, consigne-retiree. Set `open: false` when done. Never a key, password, address or private detail.
- A request with `planDAbord: true`: build nothing for it; make a `decisions` card with a plan (5 lines max) and wait.

## QG des projets

- Artifact `b08d2a95-c16c-40f4-9d6e-9e6dc020cebd`. Au début du travail, à chaque étape et à la fin, mets à jour une seule fiche :
  `chats/durus` = `{project: "Durus", name, state: working|waiting|done|ready|paused, now: "8 mots au plus", skills: ["skills en cours"], updatedAt}`.
  Une fois par étape terminée : `progress` avec `chat` (nom de ce chat). Chaque tâche a `desc` (le but, en une phrase simple) et `chat`.
- Une question = une fiche `decisions` ou `actions`, jamais cachée dans le texte. Une action a toujours `expect: ["ce qu'il voit si c'est bon"]` et `otherwise: "quoi faire sinon"`. Le travail continue pendant ce temps.
- Tout ce que voit Abdullah : clean, minimaliste, soigné, compris en 2 secondes, icônes ou images plutôt que du texte. Jamais l'air d'un prototype.
- Avant de fabriquer une fonction, vérifie si une version officielle existe. Si elle est meilleure, prends-la et dis-le.

## Tester avant de montrer

- Après chaque fonction ajoutée ou changée : lance l'agent `testeur`, corrige, puis lance un **nouveau** testeur. 5 tours au plus, puis dis ce qui reste.
- « Fini » veut dire testé dans plusieurs situations, avec captures. Abdullah ne sert pas de testeur : il utilise.
- Garde chaque cas trouvé comme test automatique, pour qu'il ne revienne pas.
- Dis toujours ce qui n'a pas pu être vérifié sur un vrai téléphone.

## Ce fichier : 200 lignes au plus
- Consigne retirée ou déplacée : le jour même, l'écrire dans le QG (onglet Fait) avec son texte, et le dire à Abdullah.
- Les détails vont dans des fichiers de contexte, lus seulement au besoin.

## Compact instructions
Garde les mots exacts des demandes et des décisions d'Abdullah, les tâches ouvertes et ce qu'il a demandé de lui rappeler.
