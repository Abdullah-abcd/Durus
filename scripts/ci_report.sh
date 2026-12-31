#!/usr/bin/env bash
# Puts the result of a build on the "ci-report" branch, where Claude reads it. The working folder is not touched.
#   ci_report.sh "<status line>" [log file]
set -euo pipefail
export GIT_AUTHOR_NAME="github-actions[bot]" GIT_AUTHOR_EMAIL="41898282+github-actions[bot]@users.noreply.github.com"
export GIT_COMMITTER_NAME="$GIT_AUTHOR_NAME" GIT_COMMITTER_EMAIL="$GIT_AUTHOR_EMAIL"
entry() { printf '100644 blob %s\t%s\n' "$(git hash-object -w --stdin)" "$1"; }
tree=$({
  echo "$1" | entry status.txt
  # "Info: Class … malformed" : thousands of harmless lines that would hide the errors.
  if [ -f "${2:-}" ]; then { grep -v '^Info: Class ' "$2" || true; } | tail -c 300000 | entry build.log; fi
} | git mktree)
git push -qf origin "$(git commit-tree "$tree" -m "$1"):refs/heads/ci-report"
