#!/usr/bin/env bats
# Tests for the pre-commit hook .githooks/hooks/pre-commit/060-webui-js-tests.
#
# Each test builds a scratch Git repository, stages the situation described
# in the test and invokes the hook directly, the way Git would invoke it.
# The hook gates the WebUI JavaScript tests: it runs `node --test` when the
# staged change touches services/webui/** or tests/unit/webui/**.
#
# Regression focus (TASK-118, review findings F3-F7 of TASK-106):
# - F3: git quotes non-ASCII paths without -z, so services/webui/ü.js is
#   not recognised as relevant and the hook skips.
# - F4: --diff-filter=ACMR misses typechange (T) and unmerged (U) entries.
# - F5: deleting all test files in the same commit silences the hook.
# - F6: process substitution swallows git exit codes (fail-open).
# - F7: only top-level *.test.mjs run; nested test files are ignored.
#
# The failing test lives in the INDEX while the working tree copy passes.
# That way a hook that tests the working tree instead of the index is
# caught as well: it would exit 0 although the committed state is red.
#
# All temporary paths live under <worktree>/tmp/ (gitignored); TMPDIR
# points there, not at the system default. Cleanup happens in teardown via
# `find -depth -delete` (rm is locked for this lane).

setup() {
	WT_ROOT="$(cd "$BATS_TEST_DIRNAME/../.." && pwd -P)"
	HOOK="$WT_ROOT/.githooks/hooks/pre-commit/060-webui-js-tests"
	if [ ! -f "$HOOK" ]; then
		fail "hook not found: $HOOK"
	fi
	command -v node >/dev/null 2>&1 || skip "node not installed"
	command -v git >/dev/null 2>&1 || skip "git not installed"

	SCRATCH="$WT_ROOT/tmp/webui-js-gate-bats.$BATS_TEST_NUMBER"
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
	# Deterministic quoting of non-ASCII paths (F3).
	git -C "$TEST_REPO" config core.quotePath true
	cd "$TEST_REPO" || return 1

	mkdir -p services/webui tests/unit/webui
	printf 'export const answer = 42;\n' >services/webui/app.js
	write_passing_test tests/unit/webui/example.test.mjs
	git add .
	git commit -q -m "base"
}

teardown() {
	if [ -n "${SCRATCH:-}" ] && [ -d "$SCRATCH" ]; then
		find "$SCRATCH" -depth -delete
	fi
}

# write_passing_test <path>: a node:test file that passes.
write_passing_test() {
	mkdir -p "$(dirname "$1")"
	cat >"$1" <<'EOF'
import { test } from 'node:test';
import assert from 'node:assert/strict';

test('passing', () => {
  assert.equal(1, 1);
});
EOF
}

# write_failing_test <path>: a node:test file that fails.
write_failing_test() {
	mkdir -p "$(dirname "$1")"
	cat >"$1" <<'EOF'
import { test } from 'node:test';
import assert from 'node:assert/strict';

test('failing on purpose', () => {
  assert.equal(1, 2);
});
EOF
}

# commit_failing_test_in_index <path>: HEAD and the index carry the failing
# test, the working tree carries a passing one (unstaged).
commit_failing_test_in_index() {
	local f="$1"
	write_failing_test "$f"
	git add "$f"
	git commit -q -m "failing test"
	write_passing_test "$f"
}

# run_hook: invoke the hook from inside the scratch repository.
run_hook() {
	run bash "$HOOK"
}

# Positive controls: a hook that always exits 1 must not pass the suite.
@test "control: a green index with staged webui source passes" {
	printf 'export const changed = 1;\n' >services/webui/app.js
	git add services/webui/app.js

	run_hook

	[ "$status" -eq 0 ]
}

@test "control: no webui change skips even with a failing test in the index" {
	# A hook that runs the tests unconditionally would fail here; only the
	# skip path can return 0 with this index state.
	write_failing_test tests/unit/webui/example.test.mjs
	git add tests/unit/webui/example.test.mjs
	git commit -q -m "failing test"
	printf '# unrelated\n' >README.md
	git add README.md

	run_hook

	[ "$status" -eq 0 ]
}

@test "F3: a non-ASCII webui path still gates the staged tests" {
	commit_failing_test_in_index tests/unit/webui/example.test.mjs
	printf 'export const x = 1;\n' >"services/webui/ü.js"
	git add "services/webui/ü.js"

	# Precondition: git quotes the non-ASCII path without -z.
	[[ "$(git diff --cached --name-only)" == *'"services/webui/'* ]]

	run_hook

	[ "$status" -ne 0 ]
}

@test "F4: a typechange (T) webui entry still gates the staged tests" {
	commit_failing_test_in_index tests/unit/webui/example.test.mjs
	# regular file -> symlink in the index: git reports typechange (T).
	local blob
	blob="$(printf 'other.js' | git hash-object -w --stdin)"
	git update-index --cacheinfo "120000,$blob,services/webui/app.js"

	# Precondition: the entry really is a typechange.
	[[ "$(git diff --cached --name-status)" == T* ]]

	run_hook

	[ "$status" -ne 0 ]
}

@test "F4: an unmerged (U) webui entry blocks the commit" {
	git checkout -q -b side
	printf 'side\n' >services/webui/app.js
	git add services/webui/app.js
	git commit -q -m side
	git checkout -q -
	printf 'main\n' >services/webui/app.js
	git add services/webui/app.js
	git commit -q -m main
	git merge side >/dev/null 2>&1 || true

	# Precondition: the index holds an unmerged entry.
	[[ "$(git diff --cached --name-status)" == U* ]]

	run_hook

	[ "$status" -ne 0 ]
}

@test "F5: staged webui source with no test files in the index fails" {
	printf 'export const changed = 1;\n' >services/webui/app.js
	git add services/webui/app.js
	# Only the INDEX loses the tests; the working tree keeps the passing one.
	git rm -q --cached tests/unit/webui/example.test.mjs
	[ -f tests/unit/webui/example.test.mjs ]

	run_hook

	[ "$status" -ne 0 ]
}

@test "F6: a failing git diff blocks instead of skipping" {
	local real_git
	real_git="$(command -v git)"
	mkdir -p "$SCRATCH/bin"
	cat >"$SCRATCH/bin/git" <<EOF
#!/usr/bin/env bash
if [ "\${1:-}" = "diff" ] && [ "\${2:-}" = "--cached" ]; then
  echo "fatal: simulated git failure" >&2
  exit 128
fi
exec "$real_git" "\$@"
EOF
	chmod +x "$SCRATCH/bin/git"

	printf 'export const changed = 1;\n' >services/webui/app.js
	"$real_git" add services/webui/app.js
	PATH="$SCRATCH/bin:$PATH"

	run_hook

	[ "$status" -ne 0 ]
}

@test "F7: a nested webui test file is run" {
	git rm -q tests/unit/webui/example.test.mjs
	write_failing_test tests/unit/webui/nested/deep.test.mjs
	git add tests/unit/webui/nested/deep.test.mjs

	run_hook

	[ "$status" -ne 0 ]
}
