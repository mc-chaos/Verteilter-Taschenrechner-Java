# Workflow

[README](../README.md) → [docs/index.md](index.md) → **workflow.md**

Rules for branches, commits and the path to `main`.
Back-reference: [AGENTS.md](../AGENTS.md)

## 1. Branch naming convention

Two phases:

### Pre-project phase

As long as `backlog/` does not exist:

- Branch and worktree folder: `{{branch-name}}` (short slug).
- There is no task ID and no branch pattern check; the pull request is the
  evidence.

### From project start

From project start every feature branch and every worktree belongs to exactly
one task. The task pattern is:

```text
^M[0-9]+(\.[0-9]+)?/task-[0-9]+(\.[0-9]+)?(-[a-z0-9-]+)?$
```

Additionally, the daily branch `backlog/<YYYY-MM-DD>` is permitted for the
backlog. It is an exception from the task branch and needs no own worktree:

1. During the day the backlog is changed in the main checkout and always
    through the `backlog` CLI or `scripts/backlog.sh` — even by lanes working
    in a worktree. The orchestrator maintains `backlog/` this way as well.
2. At the end of the working day, at the latest before a handover,
    `fast-generic` creates the branch `backlog/<date>` in the main checkout
    and commits the backlog state there with the trailer `Role: backlog`.
3. This commit may contain only paths under `backlog/`. Any other path in the
    same commit falls under the golden rule.
4. The branch is merged into `main` with `git merge --no-ff`.

Until the merge the backlog changes are visible only in the main checkout.
`pre-push/010-prevent-main-push` allows `backlog/<YYYY-MM-DD>` alongside the
task pattern; a push to `main` stays blocked even if it contains a merge.
With a remote, `main` is therefore updated through a pull request from the
backlog branch. Without a remote the local merge suffices.

Examples:

| Branch | Meaning |
| --- | --- |
| `{{branch-name}}` | Pre-project |
| `M1/task-12` | Milestone M1, Task 12 |
| `M2/task-7-fix-lychee` | Milestone M2, Task 7, slug `fix-lychee` |
| `M1.1/task-3.2` | Sub-milestone M1.1, Task 3.2 |
| `backlog/2026-12-09` | daily backlog branch |

- The milestone identifier follows the
  [milestone rules](task-management.md#6-milestones). The branch carries the
  **project identifier** (`M1`, `M1.1`), not the backlog ID of the milestone
  (`m-0`). Backlog assigns this ID itself and does not allow renaming it.
- The task number in the branch is the number from the file name `task-<n>`
  under `backlog/tasks/`; the display ID `TASK-<n>` is the same number in
  upper case.
- Backlog creates an unknown milestone passed via `--milestone` without error.
  Check the assigned IDs with `backlog milestone list --plain` before naming a
  branch.
- Worktree names follow the branch name exactly.
- The commit type stands in the commit message, not in the branch name.

**Check by the hook:** `pre-push/010` checks the task pattern or the backlog
pattern as soon as `backlog/` exists in the repo root. `BRANCH_PATTERN`
replaces the pattern (POSIX-ERE), `BRANCH_CHECK=off` disables the branch
check. The lock for `main` and the default branch remains unaffected. Without
`backlog/` (pre-project) there is no branch check.

## 2. Commit convention (Conventional Commits)

Format: `{{type}}({{scope}}): {{result}}` — scope optional.

Allowed types: `feat`, `fix`, `docs`, `style`, `refactor`, `test`, `chore`,
`ci`, `build`, `perf`, `revert`, `bump`.

The `commit-msg` hook (`conventional-pre-commit`) enforces the format locally.
Merge commits (`Merge pull request ...`) are allowed. With
`gh pr merge --merge` the platform-generated default subject stays unchanged;
task ID and milestone need not stand in the merge commit. They are proven in
the task and pull request.

From project start additionally trailers:

```text
  Role: {{role}}
  Task: {{task-id}}
```

In the pre-project phase the `Task:` trailer is omitted.

Examples:

- `feat(api): add health endpoint`
- `docs: describe worktree workflow`
- `fix(hooks): correct megalinter invocation`
- `chore: ignore generated reports`

## 3. Workflow commands

```bash
# 0. checkpoint before a new milestone: local main must match origin/main
git fetch origin
git rev-list --left-right --count origin/main...main   # must print 0 and 0
# otherwise: bring outstanding commits to origin/main via branch and
# pull request, then update the local checkout:
git pull --ff-only origin main

# 1. update main
git checkout main
git pull origin main

# 2. create worktree + branch
git worktree add worktrees/{{branch-name}} -b {{branch-name}}

# 3. work and commit in the worktree
cd worktrees/{{branch-name}}

# 4. push branch
git push -u origin {{branch-name}}

# 5. open pull request
gh pr create --base main --head {{branch-name}}

# 6. merge PR (after review) and delete branch
gh pr merge {{pr-number}} --merge --delete-branch

# 7. remove worktree, update main
cd {{main-checkout}}
git worktree remove worktrees/{{branch-name}}
# A removed worktree directory can remain as a prunable entry.
# Without prune git branch -d refuses to delete the branch.
git worktree prune
git branch -d {{branch-name}}
git checkout main
git pull origin main
```

Local `main` is synchronised with `origin/main` regularly and at the latest
before starting a new milestone. Before new work starts
`git rev-list --left-right --count origin/main...main` must print `0` and `0`
(tab-separated). If it does not, bring the outstanding commits to
`origin/main` through a branch and a pull request, then update the local
checkout with `git pull --ff-only origin main`.

Push is part of the normal workflow and needs no separate human approval.
Direct pushes to `main` stay forbidden (GitHub branch protection,
`pre-push/010-prevent-main-push`). Direct commits on `main` are rejected
locally by `pre-commit/090-main-commit-guard`; merge commits from `git merge`
remain allowed.

## 4. Exception: bypassing a hook

Only when the human user explicitly instructs it may a hook be bypassed with
`git push --no-verify` or `git commit --no-verify`. This is the exception, not
the rule. Bypassing a hook still needs an explicit human instruction; a push
itself needs no approval (see section 3).

An isolated disposable probe used Backlog CLI 2.1.1 with
`auto_commit: true` and `bypass_git_hooks: true`; approval provenance for
those probe settings is not independently evidenced here. Separately, on
2027-01-01 the human confirmed making the Workroot configuration change and
authorized recording it as their decision. In the Workroot repository
`opencode-slim-test`, tracked `backlog/config.yml` has
`auto_commit: true` and `bypass_git_hooks: true` at HEAD
`3be9e85212bd8cafe58a362b8e78e7565b5a1110`; the latest commit touching the
file is `ea5215125dde7af079e1a7887c6bde5cf3fef4df`. This decision applies to
that Workroot configuration only, not to the disposable probe or the Java
project's separate tracked defaults. At the TASK-160.1 base, the Java
project's `backlog/config.yml` has both settings `false`. Creating a task in
the probe committed successfully without running its failing `pre-commit`
hook; a control with `bypass_git_hooks: false` ran the hook and failed. See
[TASK-160 evidence](nachweise/TASK-160.md).

Read-only inspection of the installed Backlog CLI 2.1.1 binary found that the
`commitChanges` flow appends Git's `--no-verify` option when
`bypass_git_hooks` is enabled. For that flow, `--no-verify` skips
`pre-commit` and `commit-msg`; it does not mean that every Git hook is
bypassed. A separate selected-path flow filters supplied paths and uses a
temporary index with `git commit-tree`; it skips its manual `pre-commit` and
`commit-msg` calls but still invokes `prepare-commit-msg` and `post-commit`.
These findings do not establish that every auto-commit entry point uses either
flow or that every CLI commit is restricted to `backlog/**`.

Because local hook enforcement can therefore be absent on a Backlog CLI commit,
reviewers must inspect each PR commit's changed paths against the authorized
role/path scope and verify its `Role:` trailer. They must also check the
aggregate PR diff against that scope: a net diff alone can omit an intermediate
change that was later reverted. Do not treat a successful local commit or the
role/path hook as proof that all commits and paths are in scope.

## 5. SemVer and release rules

SemVer and release apply to every project.

- Versioning according to [Semantic Versioning](https://semver.org/):
  `MAJOR.MINOR.PATCH`.
- The version source is the first existing file in this order: `version` in
  `package.json`, then the first non-empty line in `VERSION`.
- Pre-release suffixes are permitted when they stand in the version source. A
  tag must correspond exactly to `v` plus the full source value.
- Tags: `v{{major}}.{{minor}}.{{patch}}` (`tag_format = "v$version"`).
- Tool: commitizen (`cz`) with `cz_conventional_commits`.
- Mapping: `feat` → MINOR, `fix` → PATCH, `BREAKING CHANGE` → MAJOR.
- Before the first release a baseline tag is required so that `cz bump` can
  compute the next version.

### Release flow

```bash
# 1. create release worktree and branch
#    from project start the release branch belongs to a release task.
git worktree add worktrees/M{{milestone}}/task-{{task-id}}-release \
  -b M{{milestone}}/task-{{task-id}}-release

# 2. preview: derive next version from commits
uvx --from commitizen==4.20.1 cz bump --dry-run --yes

# 3. write version into version source (no commit, no tag)
uvx --from commitizen==4.20.1 cz bump --files-only --yes

# 4. commit, push, open PR
#    two commits with their own Role: trailer each:
#    1. smith: VERSION, pom.xml
#    2. governance: CHANGELOG.md
git commit -am "chore(release): bump version to {{version}}"
git push -u origin M{{milestone}}/task-{{task-id}}-release

# 5. after merge to main set and push the tag
git checkout main && git pull origin main
git tag v{{version}}
git push origin v{{version}}
```

- `CHANGELOG.md` stays manual (Keep a Changelog); `cz bump` does not write it.
- The tag comparison is an exact comparison with `v` plus version source.
  `pre-push/020` reads the first existing source in the order named above and
  skips the check with a hint when the source or the required tool is missing
  or the version is not readable.
- A baseline tag uses `v` plus the full version value, including an existing
  pre-release suffix.
- **Range check:** `pre-push/040` checks the commit range of the actually
  pushed refs against `origin/<default-branch>`, not against a baseline tag.
  The baseline tag is needed only for `cz bump` and for the version
  comparison. If the remote default branch or `cz`/`uvx` is missing, the hook
  skips with a hint.
- **Fresh remote:** with a newly created remote `origin/HEAD` is not set, and
  the hook cannot determine the default branch. Set it once with
  `git remote set-head origin -a`; afterwards the range check runs.

## 6. Worktrees (mandatory)

Development happens in a Git worktree. The main checkout stays on `main` and
clean.

- Worktree root: `worktrees/` (gitignored, inside the project)
- Folder and branch carry the same name:
  - Pre-project: `{{branch-name}}`, as long as `backlog/` does not exist.
  - From project start: the branch follows the task pattern from section 1.

```bash
# Pre-project
git worktree add worktrees/{{branch-name}} -b {{branch-name}}

# From project start
git worktree add worktrees/M1/task-12 -b M1/task-12

git worktree list
```

- Hooks apply automatically (shared `.git/hooks`).
- One worktree per task; no parallel changes in the same worktree.
- Creation is idempotent: if branch or worktree exists, it is reused, not
  recreated.
- A worktree with unversioned changes is not removed with `--force`; secure
  first, then remove.
- No direct commit on `main`, even in the main checkout.

### Cleanup

```bash
git worktree remove worktrees/{{branch-name}}
# remove prunable entries before deleting the branch
git worktree prune
git branch -d {{branch-name}}
```

## 7. Write authority

One branch, one role. Each role writes only in its area; foreign files are
requested via a task.

| Role | Write right | Agent |
| --- | --- | --- |
| `orchestrator` | `AGENTS.md`, `codemap.md`, `*/codemap.md`, `**/codemap.md`, `.slim/codemap.json`, `backlog/` (via `backlog` CLI or `scripts/backlog.sh`) | `orchestrator` |
| `governance` | `docs/`, `README.md`, `CHANGELOG.md`, `SECURITY.md`, `.agents/`, `CLAUDE.md` | `chronicler`, `documenter` |
| `smith` | `src/`, `crates/`, `backend/`, `frontend/`, `contract/`, `services/backend/`, `services/frontend/`, `services/webui/`, `Cargo.toml`, `Cargo.lock`, `package.json`, `package-lock.json`, `pnpm-lock.yaml`, `tsconfig.json`, `tests/Cargo.toml`, `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn/`, `VERSION` | `smith` |
| `prover` | `tests/`, `**/src/test/**` | `prover` |
| `warden` | `podman-compose.yml`, `config/`, `services/db/`, `services/otel/`, `scripts/`, `.githooks/`, `.tools/`, `opencode.jsonc`, `.megalinter.yaml`, `.yamllint`, `.markdownlint.yaml`, `.gitignore`, `.editorconfig`, `.dockerignore`, `.containerignore`, `.opencode/`, `skills-lock.json`, `.github/`, `.cursorrules`, `LICENSE`, `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `*.example` | `warden` |
| `backlog` | `backlog/` | `fast-generic` |
| `judge` | `review/judge/` | `judge` |

This table is enforced by the hook
`.githooks/hooks/commit-msg/020-role-write-scope`; if a role's write authority
changes, this table changes first and then the hook.

Extensions of role or write authority — this table and the role hook — need
the express approval of the human or a majority Council vote **before**
implementation; a later approval does not heal the missing prior approval.
Only after approval does the order apply: table → hook → host permissions.
This holds even when a subagent performs the change; see
[AGENTS.md](../AGENTS.md#permission-and-role-extensions-need-approval).

The role `judge` writes only its vote file under `review/judge/`.

A skill change is always two commits: the skill files under `.agents/skills/`
by `governance`, the `skills-lock.json` by `warden`, so that one role cannot
silently change it alone.

This table is the binding role and path assignment. The hook
`.githooks/hooks/commit-msg/020-role-write-scope` rejects a commit when
staged paths lie outside the associated write authority. Additionally `prover`
may not write manifest files under `tests/` or `**/src/test/**`. The hook
checks the base names `Cargo.toml`, `Cargo.lock`, `package.json`,
`package-lock.json`, `pnpm-lock.yaml`, `tsconfig.json` and `pom.xml`; if a
commit by `prover` contains such a file under `tests/` or `**/src/test/**`,
it is rejected.

- The orchestrator writes **only** `AGENTS.md`, the codemap artifacts and
  `backlog/**` through the `backlog` CLI or `scripts/backlog.sh`. The host
  permission allows it `git log*`, `backlog *` and `*backlog.sh*`;
  everything else is `deny`. See
  [AGENTS.md, section 0](../AGENTS.md#0-the-orchestrator-does-nothing-itself).
- **Smith and Prover do not write into each other.** The Prover does not
  touch `src/` outside `**/src/test/**`, the Smith does not touch `tests/`.
  This is the technical safeguard of TDD: whoever implements cannot weaken
  a test.
- `docs/` belongs to `governance`. Neither Smith nor Prover writes
  documentation; they report the need as a finding.
- `settings.xml` is user-local Maven configuration, can contain credentials,
  is never committed and lies outside the repository (or in `.gitignore`).
- A release consists of two commits: first `smith` (`VERSION` and `pom.xml`),
  then `governance` (`CHANGELOG.md`) — each with its own `Role:` trailer.
- A task spanning several areas is broken down.
- Before committing check the diff against one's own area.
- Every commit carries the `Role:` trailer. The hook
  `.githooks/hooks/commit-msg/020-role-write-scope` checks it against this
  table.
- There is **no** pre-project exception for write authority. The same table
  applies before the first commit.
- The orchestrator maintains the backlog through the `backlog` CLI or
  `scripts/backlog.sh` (create and edit tasks, set status). The lane that
  finishes the work reports the result.

### Role boundaries

The agents `smith`, `prover` and `warden` have mutating Bash patterns
locked in addition to `edit` and `write`: `sed -i`, `tee`, `cp`, `mv`,
`rm` as well as `git add`, `commit`, `push`, `merge`, `rebase`, `reset`,
`restore`, `stash`, `checkout`, `apply`, `worktree` and `branch`.

**Known gap:** an output redirection such as `cargo test > file` is still
possible. It can create a file, but not bring it into the index — the hook
checks the staged paths against the role, and an unclean working tree is
caught by the test gate. The hard barrier remains the host permission.

## 8. Temporary files

- Project temp: `.tmp/` in the project root, gitignored.
- Per task `.tmp/{{task-id}}/`; clean up at task end.
- Never commit `.tmp/`.
- No writing to `~`, `/var/tmp` or foreign project directories.
- Exception: harness-provided temp (`{{harness-temp}}`) for tool output.

## 9. Spec before code

Every coding session follows the order specification → contract → test →
implementation.

- Before the first line of code the specification exists in
  [docs/SPECS.md](SPECS.md); for a behaviour change the spec delta per
  [templates/spec-delta.md](templates/spec-delta.md) or a new specification
  per [templates/spec.md](templates/spec.md).
- The task names the specification via `--ref`.
- Only after that come the implementation plan (`--plan`), the red test and
  the code.
- Code without a specification is a process finding. The finding is recorded
  in the task and the work stops; no implementation lane starts without a
  specification.
