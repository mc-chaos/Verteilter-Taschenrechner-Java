#!/usr/bin/env bats
# Tests for the commit-msg hook .githooks/hooks/commit-msg/020-role-write-scope.
#
# Each test builds a scratch Git repository, stages files, writes a commit
# message with a `Role:` trailer and invokes the hook directly, the way Git
# would invoke a commit-msg hook. The hook reads the staged list via
# `git diff --cached` and resolves the repository root via
# `git rev-parse --show-toplevel`.
#
# Regression focus: the hook matches the role patterns with `case`, so the
# patterns must not be pathname-expanded against the working tree. A nested
# codemap path must stay allowed even when `backend/codemap.md` exists on
# disk (the old `for prefix in $role_paths` expanded `*/codemap.md`).
#
# All temporary paths live under <worktree>/tmp/ (gitignored); TMPDIR
# points there, not at the system default. Cleanup happens in teardown via
# `find -depth -delete` (rm is locked for this lane).

setup() {
	WT_ROOT="$(cd "$BATS_TEST_DIRNAME/../.." && pwd -P)"
	HOOK="$WT_ROOT/.githooks/hooks/commit-msg/020-role-write-scope"
	if [ ! -f "$HOOK" ]; then
		fail "hook not found: $HOOK"
	fi

	SCRATCH="$WT_ROOT/tmp/role-write-scope-bats.$BATS_TEST_NUMBER"
	# Remove leftovers from an aborted earlier run.
	if [ -d "$SCRATCH" ]; then
		find "$SCRATCH" -depth -delete
	fi
	TEST_REPO="$SCRATCH/repo"
	mkdir -p "$SCRATCH/tmpdir"
	export TMPDIR="$SCRATCH/tmpdir"

	# --template= suppresses global hook templates.
	git init -q --template= "$TEST_REPO"
	MSG="$SCRATCH/msg"
	cd "$TEST_REPO"
}

teardown() {
	if [ -n "${SCRATCH:-}" ] && [ -d "$SCRATCH" ]; then
		find "$SCRATCH" -depth -delete
	fi
}

# stage <path>...: create the files and add them to the index.
stage() {
	local f
	for f in "$@"; do
		mkdir -p "$(dirname "$f")"
		printf 'content\n' >"$f"
	done
	git update-index --add "$@"
}

# write_msg <role>: commit message with the given Role trailer.
write_msg() {
	printf 'test: msg\n\nRole: %s\n' "$1" >"$MSG"
}

# run_hook: invoke the hook from inside the scratch repository.
run_hook() {
	run bash "$HOOK" "$MSG"
}

@test "orchestrator accepts AGENTS.md, a nested codemap and .slim/codemap.json" {
	local nested='backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/calculation/codemap.md'
	stage AGENTS.md "$nested" .slim/codemap.json
	write_msg orchestrator

	run_hook

	[ "$status" -eq 0 ]
	[[ "$output" == *"within write ownership"* ]]
}

@test "orchestrator accepts a nested codemap even when backend/codemap.md exists on disk" {
	# Regression: on-disk match for `*/codemap.md` used to expand the
	# pattern and reject the nested codemap path.
	local nested='backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/calculation/codemap.md'
	mkdir -p backend
	printf 'on disk, unstaged\n' >backend/codemap.md
	stage "$nested"
	write_msg orchestrator

	# Precondition: the file is really staged.
	[ -n "$(git diff --cached --name-only)" ]

	run_hook

	[ "$status" -eq 0 ]
	[[ "$output" == *"within write ownership"* ]]
}

@test "orchestrator rejects README.md" {
	stage README.md
	write_msg orchestrator

	run_hook

	[ "$status" -eq 1 ]
	[[ "$output" == *"may not write these paths"* ]]
	[[ "$output" == *"README.md"* ]]
}

@test "warden accepts the role-write-scope hook itself" {
	stage .githooks/hooks/commit-msg/020-role-write-scope
	write_msg warden

	run_hook

	[ "$status" -eq 0 ]
	[[ "$output" == *"within write ownership"* ]]
}

@test "warden rejects frontend/pom.xml" {
	stage frontend/pom.xml
	write_msg warden

	run_hook

	[ "$status" -eq 1 ]
	[[ "$output" == *"may not write these paths"* ]]
	[[ "$output" == *"frontend/pom.xml"* ]]
}

@test "missing Role trailer is rejected" {
	stage AGENTS.md
	printf 'test: msg without trailer\n' >"$MSG"

	run_hook

	[ "$status" -eq 1 ]
	[[ "$output" == *"no 'Role:' trailer"* ]]
}

@test "unknown role is rejected" {
	stage AGENTS.md
	write_msg wizard

	run_hook

	[ "$status" -eq 1 ]
	[[ "$output" == *"unknown role 'wizard'"* ]]
}

@test "empty index is accepted" {
	write_msg orchestrator

	run_hook

	[ "$status" -eq 0 ]
}

@test "governance accepts SECURITY.md" {
	stage SECURITY.md
	write_msg governance

	run_hook

	[ "$status" -eq 0 ]
	[[ "$output" == *"within write ownership"* ]]
}

@test "every non-governance role rejects SECURITY.md" {
	stage SECURITY.md
	local role
	for role in orchestrator smith prover warden backlog judge; do
		write_msg "$role"

		run_hook

		if [ "$status" -ne 1 ]; then
			fail "role '$role' was not rejected (status $status): $output"
		fi
		[[ "$output" == *"may not write these paths"* ]]
		[[ "$output" == *"SECURITY.md"* ]]
	done
}
