#!/usr/bin/env bats
# Tests for the pre-commit hook .githooks/hooks/pre-commit/050-markdown-links.
#
# Each test builds a scratch Git repository, stages Markdown files and
# invokes the hook directly. A stub `lychee` on PATH records the arguments
# the hook hands over, so the test never depends on the real lychee or on
# podman being reachable.
#
# Regression focus (TASK-131): git quotes non-ASCII paths without -z
# (core.quotePath), so "würdig.md" used to reach lychee as an octal-escaped
# quoted name and lychee failed with "Cannot parse inputs from arguments".
# The hook now reads NUL separated paths; the raw UTF-8 name must arrive
# unquoted.
#
# All temporary paths live under <worktree>/tmp/ (gitignored); TMPDIR points
# there, not at the system default. Cleanup happens in teardown via
# `find -depth -delete`.

setup() {
  WT_ROOT="$(cd "$BATS_TEST_DIRNAME/../.." && pwd -P)"
  HOOK="$WT_ROOT/.githooks/hooks/pre-commit/050-markdown-links"
  if [ ! -f "$HOOK" ]; then
    fail "hook not found: $HOOK"
  fi

  SCRATCH="$WT_ROOT/tmp/markdown-links-bats.$BATS_TEST_NUMBER"
  # Remove leftovers from an aborted earlier run.
  if [ -d "$SCRATCH" ]; then
    find "$SCRATCH" -depth -delete
  fi
  TEST_REPO="$SCRATCH/repo"
  mkdir -p "$SCRATCH/tmpdir"
  export TMPDIR="$SCRATCH/tmpdir"

  # --template= suppresses global hook templates.
  git init -q --template= "$TEST_REPO"
  git -C "$TEST_REPO" config user.email "tests@example.invalid"
  git -C "$TEST_REPO" config user.name "bats"
  # Deterministic quoting of non-ASCII paths, as on a default install.
  git -C "$TEST_REPO" config core.quotePath true
  cd "$TEST_REPO" || return 1

  # Stub lychee: records every argument, one per line.
  BIN="$SCRATCH/bin"
  mkdir -p "$BIN"
  export LYCHEE_ARGS="$SCRATCH/lychee-args"
  cat >"$BIN/lychee" <<'EOF'
#!/bin/bash
printf '%s\n' "$@" >"$LYCHEE_ARGS"
EOF
  chmod +x "$BIN/lychee"
}

teardown() {
  if [ -n "${SCRATCH:-}" ] && [ -d "$SCRATCH" ]; then
    find "$SCRATCH" -depth -delete
  fi
}

# stage_md <path>: create a Markdown file and stage it.
stage_md() {
  local file="$1"
  mkdir -p "$(dirname "$file")"
  printf '# Titel\n\nText.\n' >"$file"
  git add -- "$file"
}

# run_hook: invoke the hook from inside the scratch repository.
run_hook() {
  run env PATH="$BIN:$PATH" LYCHEE_ARGS="$LYCHEE_ARGS" bash "$HOOK"
}

@test "ASCII Markdown name arrives unquoted" {
  stage_md valid.md

  run_hook

  [ "$status" -eq 0 ]
  grep -Fx -- "valid.md" "$LYCHEE_ARGS"
}

@test "non-ASCII Markdown name arrives as raw UTF-8, not quoted or escaped" {
  local name='würdig.md'
  stage_md "$name"

  # Precondition: git quotes the non-ASCII path without -z.
  [[ "$(git diff --cached --name-only)" == *'"'* ]]

  run_hook

  [ "$status" -eq 0 ]
  # Exact raw name as one argument.
  grep -Fx -- "$name" "$LYCHEE_ARGS"
  # No octal escape of the UTF-8 bytes (ü = \303\274).
  if grep -q -- '\\303' "$LYCHEE_ARGS"; then
    fail "octal-escaped path reached lychee: $(cat "$LYCHEE_ARGS")"
  fi
}

@test "no staged Markdown skips the link check without calling lychee" {
  printf 'plain\n' >notes.txt
  git add notes.txt

  run_hook

  [ "$status" -eq 0 ]
  [[ "$output" == *"skipped"* ]]
  [ ! -e "$LYCHEE_ARGS" ]
}
