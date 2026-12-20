# Instructions for Claude

- Read `docs/STATE.md` first: vision, decisions, status, roadmap.
- Then read crash reports and user reports: `git fetch origin inbox && git show origin/inbox:reports.jsonl`.
- Answer the owner in French (simple words, he works from a phone).
- After each meaningful step, update `docs/STATE.md` and commit, so work survives if a session ends.
- The app has never been compiled locally (no Android SDK in the sandbox): rely on the GitHub
  workflow and read the `ci-report` branch for errors.
- Never commit passwords, keys or tokens.
