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
- An agent is launched only for a `doing` task, with its T-xxx id in the prompt. Small work: no agent.
- When a hook gives a 🟠 or 🔴 line, copy it at the top of the reply.
- Search before reading, read ranges, let scripts handle large data.
- When compacting, keep: goal, decisions and reasons, open tasks, changed files, failing builds, next step.
