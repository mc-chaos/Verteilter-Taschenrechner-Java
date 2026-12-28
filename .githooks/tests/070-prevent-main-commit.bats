#!/usr/bin/env bats
# Tests for the pre-commit hook .githooks/hooks/pre-commit/070-prevent-main-commit.
#
# Each test builds a scratch Git repository and invokes the hook directly.
# All temporary paths live under <worktree>/tmp/ (gitignored); TMPDIR points
# there, not at the system default. Cleanup happens in teardown via
# `find -depth -delete`.

setup() {
  WT_ROOT="$(cd "$BATS_TEST_DIRNAME/../.." && pwd -P)"
  HOOK="$WT_ROOT/.githooks/hooks/pre-commit/070-prevent-main-commit"
  if [ ! -f "$HOOK" ]; then
    fail "hook not found: $HOOK"
  fi

  SCRATCH="$WT_ROOT/tmp/prevent-main-commit-bats.$BATS_TEST_NUMBER"
  if [ -d "$SCRATCH" ]; then
    find "$SCRATCH" -depth -delete
  fi
  TEST_REPO="$SCRATCH/repo"
  mkdir -p "$SCRATCH/tmpdir"
  export TMPDIR="$SCRATCH/tmpdir"

  # --template= suppresses global hook templates.
  git init -q --template= "$TEST_REPO"
  git -C "$TEST_REPO" symbolic-ref HEAD refs/heads/main
  git -C "$TEST_REPO" config user.email "tests@example.invalid"
  git -C "$TEST_REPO" config user.name "bats"
  cd "$TEST_REPO" || return 1

  printf 'base\n' >base.txt
  git add base.txt
  git commit -q -m "base"
}

teardown() {
  if [ -n "${SCRATCH:-}" ] && [ -d "$SCRATCH" ]; then
    find "$SCRATCH" -depth -delete
  fi
}

# stage_file <path>: create a file and stage it.
stage_file() {
  local file="$1"
  printf 'content\n' >"$file"
  git add -- "$file"
}

# run_hook: invoke the hook from inside the scratch repository.
run_hook() {
  run env -u PROTECTED_BRANCHES bash "$HOOK"
}

@test "direct commit on main is rejected" {
  stage_file change.txt

  run_hook

  [ "$status" -eq 1 ]
  [[ "$output" == *"direct commits on 'main'"* ]]
}

@test "merge in progress on main is allowed" {
  git checkout -q -b feature
  printf 'feature\n' >feature.txt
  git add feature.txt
  git commit -q -m "feature"
  git checkout -q main

  git merge --no-commit --no-ff feature >/dev/null

  run_hook

  [ "$status" -eq 0 ]
}

@test "commit on a feature branch is allowed" {
  git checkout -q -b feature
  stage_file change.txt

  run_hook

  [ "$status" -eq 0 ]
}

@test "detached HEAD is allowed" {
  git checkout -q --detach
  stage_file change.txt

  run_hook

  [ "$status" -eq 0 ]
}
