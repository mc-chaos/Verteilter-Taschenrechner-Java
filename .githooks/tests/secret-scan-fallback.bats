#!/usr/bin/env bats
# Tests for the minimal fallback of .githooks/hooks/pre-commit/030-secret-scan.
#
# Each test builds a scratch Git repository, stages one file and invokes the
# hook directly. PATH is reduced to the commands the hook needs plus a stub
# `podman` that reports no gitleaks image, so the fallback branch runs
# deterministically and the real gitleaks path is never touched.
#
# The test lives next to the hook because `tests/` belongs to the prover
# role; the warden's write authority covers `.githooks/`.
#
# All temporary paths live under <worktree>/tmp/ (gitignored); TMPDIR points
# there, not at the system default. Cleanup happens in teardown via
# `find -depth -delete` (rm is locked for this lane).

setup() {
	WT_ROOT="$(cd "$BATS_TEST_DIRNAME/../.." && pwd -P)"
	HOOK="$WT_ROOT/.githooks/hooks/pre-commit/030-secret-scan"
	if [ ! -f "$HOOK" ]; then
		fail "hook not found: $HOOK"
	fi

	SCRATCH="$WT_ROOT/tmp/secret-scan-bats.$BATS_TEST_NUMBER"
	# Remove leftovers from an aborted earlier run.
	if [ -d "$SCRATCH" ]; then
		find "$SCRATCH" -depth -delete
	fi
	TEST_REPO="$SCRATCH/repo"
	mkdir -p "$SCRATCH/tmpdir"
	export TMPDIR="$SCRATCH/tmpdir"

	# --template= suppresses global hook templates.
	git init -q --template= "$TEST_REPO"
	cd "$TEST_REPO" || return 1

	# Reduced PATH for the hook: it must not find a real gitleaks and the
	# stub podman must report no image, so the fallback is always
	# exercised. Staging still runs with the normal PATH.
	BIN="$SCRATCH/bin"
	mkdir -p "$BIN"
	local cmd
	for cmd in bash git tr; do
		ln -s "$(command -v "$cmd")" "$BIN/$cmd"
	done
	printf '#!/bin/bash\nexit 1\n' >"$BIN/podman"
	chmod +x "$BIN/podman"
}

teardown() {
	if [ -n "${SCRATCH:-}" ] && [ -d "$SCRATCH" ]; then
		find "$SCRATCH" -depth -delete
	fi
}

# stage_content <path> <line>: create the file with one line and stage it.
stage_content() {
	local file="$1" line="$2"
	mkdir -p "$(dirname "$file")"
	printf '%s\n' "$line" >"$file"
	git update-index --add "$file"
}

run_hook() {
	run env PATH="$BIN" bash "$HOOK"
}

@test "method call assignment is not flagged" {
	stage_content Calculator.java 'String refreshToken = session.refreshToken();'

	run_hook

	[ "$status" -eq 0 ]
	[[ "$output" == *"no known secret patterns"* ]]
}

@test "getter assignment is not flagged" {
	stage_content Calculator.java 'this.token = authentication.getToken();'

	run_hook

	[ "$status" -eq 0 ]
	[[ "$output" == *"no known secret patterns"* ]]
}

@test "form field with a secret name and a variable value is not flagged" {
	stage_content Login.java 'form.add("client_secret", clientSecret);'

	run_hook

	[ "$status" -eq 0 ]
	[[ "$output" == *"no known secret patterns"* ]]
}

@test "quoted string literal is flagged" {
	local fake_value
	fake_value="$(printf '%s%s' 'hunter2' 'hunter2')"
	stage_content Config.java "String password = \"$fake_value\";"

	run_hook

	[ "$status" -eq 1 ]
	[[ "$output" == *"possible secret patterns"* ]]
}

@test "quoted api key is flagged" {
	local fake_value
	fake_value="$(printf '%s%s' 'abcdef' '1234567890')"
	stage_content Config.java "api_key: \"$fake_value\""

	run_hook

	[ "$status" -eq 1 ]
	[[ "$output" == *"possible secret patterns"* ]]
}

@test "unquoted high-entropy value is flagged" {
	local fake_value
	fake_value="$(printf '%s%s%s' 'wJalrXUtnFEMI/' 'K7MDENG/' 'bPxRfiCYq9ZrK')"
	stage_content Config.java "secret = $fake_value"

	run_hook

	[ "$status" -eq 1 ]
	[[ "$output" == *"possible secret patterns"* ]]
}

@test "numeric token is not flagged" {
	stage_content Config.java 'token = 1234567890123456'

	run_hook

	[ "$status" -eq 0 ]
	[[ "$output" == *"no known secret patterns"* ]]
}

@test "documentation placeholder is not flagged" {
	stage_content Config.java 'password = "changeme"'

	run_hook

	[ "$status" -eq 0 ]
	[[ "$output" == *"no known secret patterns"* ]]
}
