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
  Model: `sonnet` by default, `opus` for hard work (difficult bugs, final review). `fable` only for the founding architecture of an app
  (structure, cloud, payments, data, security) or an extremely difficult check where accuracy is decisive, with a `PRECISION MAX: <reason>` line in the prompt.
- Accuracy comes before saving tokens: verify against the source, never guess, say what is not confirmed. Done once, right.
- A `/goal` always ends with a limit, such as "or stop after 20 turns". Answers are always concise.
- When a hook gives a 🟠 or 🔴 line, copy it at the top of the reply.
- Search before reading, read ranges, let scripts handle large data.
- When compacting, aim for about 10% of the current size. Keep: goal, decisions and reasons, open tasks, changed files,
  failing builds, next step. Drop tool output and file contents. Never ask the owner to open a new chat for this.
