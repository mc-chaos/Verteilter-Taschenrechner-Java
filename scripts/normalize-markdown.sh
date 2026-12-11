#!/usr/bin/env bash
# Linting: shellcheck scripts/normalize-markdown.sh
# Testing: bash -n scripts/normalize-markdown.sh; manual
# Frameworks: bash
#
# Corrects the indentation of Markdown files according to the rule in
# .editorconfig: the leading spaces of every line must be a multiple of
# indent_size. The EditorConfig checker rejects every other line.
#
# The script changes indentation only, and only outside of code blocks.
# Content inside code blocks is left untouched, because shifting by one
# space would destroy ASCII diagrams and indentation in code examples. The
# EditorConfig checker still checks code blocks: they must be written so
# that the leading spaces of every line are even.
#
# Usage:  scripts/normalize-markdown.sh <path> [<path> ...]
#
# Without arguments all versioned Markdown files outside .agents/ and
# backlog/ are processed.
#
# Background: agents writing votes or evidence frequently indent
# continuation lines under numbered lists with three or five spaces. With
# indent_size = 2 that is a gate finding. Instead of reminding every agent
# again, this script normalizes indentation before the commit.

set -euo pipefail

if [ "${BASH_VERSINFO[0]:-0}" -lt 4 ]; then
  echo "[normalize-markdown] ERROR: Bash 4 or newer is required." >&2
  exit 1
fi

repo_root="$(git rev-parse --show-toplevel 2>/dev/null || pwd -P)"
cd "$repo_root"

targets=()
if [ "$#" -gt 0 ]; then
  for arg in "$@"; do
    if [ -d "$arg" ]; then
      while IFS= read -r -d '' file; do
        targets+=("$file")
      done < <(find "$arg" -type f -name '*.md' -print0)
    elif [ -f "$arg" ]; then
      targets+=("$arg")
    else
      echo "[normalize-markdown] ERROR: $arg is neither file nor directory." >&2
      exit 1
    fi
  done
else
  while IFS= read -r -d '' file; do
    targets+=("$file")
  done < <(
    git ls-files -z -- '*.md' |
      grep -zv '^\.agents/' |
      grep -zv '^backlog/' ||
      true
  )
fi

if [ "${#targets[@]}" -eq 0 ]; then
  echo "[normalize-markdown] No Markdown files to process."
  exit 0
fi

changed_files=0
changed_lines=0

for file in "${targets[@]}"; do
  [ -f "$file" ] || continue
  result="$(
    python3 - "$file" <<'PY'
import pathlib
import sys

path = pathlib.Path(sys.argv[1])
try:
    original = path.read_text(encoding="utf-8")
except (OSError, UnicodeDecodeError):
    print("0 0")
    sys.exit(0)

lines = original.split("\n")
out = []
in_fence = False
changed = 0

for line in lines:
    stripped = line.lstrip(" ")
    if stripped.startswith("```"):
        in_fence = not in_fence
        out.append(line)
        continue
    if not in_fence and stripped:
        indent = len(line) - len(stripped)
        if indent % 2 == 1:
            line = " " * (indent + 1) + stripped
            changed += 1
    out.append(line)

if changed:
    path.write_text("\n".join(out), encoding="utf-8")

print(f"{changed} {1 if changed else 0}")
PY
  )"
  lines="${result%% *}"
  files="${result##* }"
  if [ "$files" = "1" ]; then
    changed_files=$((changed_files + 1))
    changed_lines=$((changed_lines + lines))
    echo "[normalize-markdown] $file: $lines lines adjusted"
  fi
done

echo "[normalize-markdown] Result: ${changed_files} file(s), ${changed_lines} line(s) adjusted."
exit 0