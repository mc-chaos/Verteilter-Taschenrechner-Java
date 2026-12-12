#!/usr/bin/env bats
# Tests for the hook dispatcher .githooks/autohook.sh.
#
# The dispatcher is invoked as Git would invoke it: via a symlink
# .git/hooks/<type> -> ../../.githooks/autohook.sh in a temporary
# Git repository. The copy of autohook.sh stays unchanged in content
# (cat redirect); only the execute bit is set. `pre-push` serves as the
# hook type so that the stdin path (temp file under <repo>/.tmp/) is
# exercised as well. Only stub hooks are executed.
#
# All temporary paths live under <worktree>/tmp/ (gitignored); TMPDIR
# points there, not at the system default. Cleanup happens in
# teardown via `find -depth -delete` (rm is locked for this lane).

setup() {
	WT_ROOT="$(cd "$BATS_TEST_DIRNAME/../.." && pwd -P)"
	AUTOHOOK_SRC="$WT_ROOT/.githooks/autohook.sh"
	if [ ! -f "$AUTOHOOK_SRC" ]; then
		fail "autohook.sh not found: $AUTOHOOK_SRC"
	fi

	SCRATCH="$WT_ROOT/tmp/autohook-bats.$BATS_TEST_NUMBER"
	# Remove leftovers from an aborted earlier run so that markers
	# cannot originate from an old run.
	if [ -d "$SCRATCH" ]; then
		find "$SCRATCH" -depth -delete
	fi
	TEST_REPO="$SCRATCH/repo"
	mkdir -p "$SCRATCH/tmpdir"
	export TMPDIR="$SCRATCH/tmpdir"

	# --template= suppresses global hook templates: no real hooks
	# in the test repository.
	git init -q --template= "$TEST_REPO"
	# Empty template: git then does not create .git/hooks itself either.
	mkdir -p "$TEST_REPO/.git/hooks"
	mkdir -p "$TEST_REPO/.githooks/hooks/pre-push"
	cat "$AUTOHOOK_SRC" >"$TEST_REPO/.githooks/autohook.sh"
	chmod +x "$TEST_REPO/.githooks/autohook.sh"
	ln -s ../../.githooks/autohook.sh "$TEST_REPO/.git/hooks/pre-push"
}

teardown() {
	if [ -n "${SCRATCH:-}" ] && [ -d "$SCRATCH" ]; then
		find "$SCRATCH" -depth -delete
	fi
}

# Create a stub hook: writes a marker and exits with the desired
# exit code. The marker proves that the dispatcher really executed
# the hook (otherwise exit 0 with missing hooks would be an empty victory).
make_stub() {
	local name="$1" code="$2"
	printf '#!/usr/bin/env bash\nprintf ran > "%s"\nexit %s\n' \
		"$TEST_REPO/marker-$name" "$code" \
		>"$TEST_REPO/.githooks/hooks/pre-push/$name"
	chmod +x "$TEST_REPO/.githooks/hooks/pre-push/$name"
}

@test "dispatcher exits 0 when all stub hooks exit 0" {
	make_stub 010-ok 0
	make_stub 020-ok 0

	cd "$TEST_REPO"
	run ./.git/hooks/pre-push </dev/null

	[ "$status" -eq 0 ]
	# Both hooks must have run, not just "dispatcher exited 0 somehow".
	[ -f "$TEST_REPO/marker-010-ok" ]
	[ -f "$TEST_REPO/marker-020-ok" ]
}

@test "dispatcher exits non-zero when a stub hook exits 7" {
	# The plan requires no particular number, only != 0. Actually
	# observed value: 7 (the dispatcher passes the hook exit code through).
	make_stub 010-fail 7

	cd "$TEST_REPO"
	run ./.git/hooks/pre-push </dev/null

	[ "$status" -ne 0 ]
	# The failure must originate from the hook, not from a dispatcher abort
	# before hook execution.
	[ -f "$TEST_REPO/marker-010-fail" ]
}
