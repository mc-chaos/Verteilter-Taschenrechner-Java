# Quality

[README](../README.md) → [docs/index.md](index.md) → **quality.md**

Language-neutral overview of hook contracts and quality checks. Back-reference:
[AGENTS.md](../AGENTS.md).

## 1. Installing and running hooks

Hooks live under `.githooks/hooks/{{hook-type}}/{{run-number}}-{{name}}`.
After a fresh clone they are not installed. Installation is manual:

```bash
bash .githooks/autohook.sh install
```

`autohook.sh` runs all scripts of the respective hook type and returns the
first failed exit code. On install it derives the types to install from the
directories under `.githooks/hooks/`; `AUTOHOOK_HOOKS` (comma-separated)
overrides this selection. `post-index-change` and `reference-transaction`
are not installed.

For hooks that read `stdin`, `autohook.sh` creates a temporary file under
`<repo_root>/.tmp/` and removes it on exit. Existing foreign hooks are moved
to `<target>.pre-autohook.bak` before replacement and the backup is reported.
If this backup already exists, installation aborts with a non-zero exit code
instead of overwriting the hook. After install, `autohook.sh` checks that
every configured entry exists and is executable.

## 2. Checks before commit

`pre-commit` checks only staged files, not the whole tree. The exception is
MegaLinter, which checks the whole tree because this version cannot accept
a file list.

| Hook | Check | Behavior |
|------|-------|----------|
| `pre-commit/010-lint-and-format` | YAML: staged `*.yml` and `*.yaml` with `yamllint` | Missing `yamllint`: hint, no blocker |
| `pre-commit/010-lint-and-format` | JSON: staged `*.json` with `python3 -m json.tool`, excluding `tsconfig*.json` | `*.jsonc` excluded; missing `python3`: hint, no blocker |
| `pre-commit/010-lint-and-format` | Markdown: `markdownlint` | Hint only, no blocker |
| `pre-commit/010-lint-and-format` | MegaLinter over the whole tree (exception to the restriction to staged files) | Only if installed; if missing: hint |
| `pre-commit/020-hygiene` | Conflict markers, case duplicates against the index and files over 1 MiB, each for staged files | Blocks the commit |
| `pre-commit/030-secret-scan` | Staged diff | Local `gitleaks git --staged`, then Podman image, then minimal fallback on the diff |
| `pre-commit/040-typos` | Staged text files of many extensions | Hint only, no blocker |
| `pre-commit/050-markdown-links` | Markdown links | Local `lychee`, then Podman image, otherwise clear message "skipped" |
| `pre-commit/060-webui-js-tests` | WebUI JavaScript unit tests, only if staged changes touch `services/webui/**` or `tests/unit/webui/**`: `node --test` over every `tests/unit/webui/**/*.test.mjs` in the index (nested files included), on the index state exported to a scratch directory | Missing `node`: hint, no blocker; Node older than 18: blocks the commit (`node --test` requires 18); staged WebUI source without any test file in the index, unmerged entries or a failing git query block the commit; a failing test blocks the commit |
| `pre-commit/070-project-start` | Project-start prerequisites (`git-repo`, `backlog`, `milestone-m1`, `gh`, `lsp-config`, `mcp-config`) and marker files under `docs/projekt-start/` (`<key>.ok`, waivers `<key>-entfaellt.ok`) | Inactive while `backlog/` is missing or `PROJECT_START_CHECK=off`; skipped with a notice while `docs/projekt-start/` is absent (this project predates the marker system); a missing item blocks the commit; requires Bash 4.4 |
| `pre-commit/080-backlog-worktree` | Staged paths under `backlog/` | Blocks commits that stage `backlog/` changes from a linked worktree; the main checkout is allowed |
| `pre-commit/090-main-commit-guard` | Direct commits on `main` | Blocks commits on `main` and the dynamically determined default branch; `PROTECTED_BRANCHES` adds further branches; merge in progress (`MERGE_HEAD`) allowed, detached HEAD allowed; renamed from `pre-commit/070-prevent-main-commit` |

`pre-commit/020-hygiene`, `pre-commit/060-webui-js-tests` and
`commit-msg/020-role-write-scope` require Bash 4.4 or newer because they use
`mapfile -d`. `pre-commit/070-project-start` checks Bash 4.4 explicitly. The
other hooks with `mapfile` — `010-lint-and-format`, `040-typos`,
`050-markdown-links` and `080-backlog-worktree` — use `mapfile -t` and run
from Bash 4.0.

The secret scan uses the pinned container version
`ghcr.io/gitleaks/gitleaks:v8.30.1`; the link check uses
`docker.io/lycheeverse/lychee:0.24.2`. Both pins are to be adjusted when
needed. In a worktree the Podman path for the secret scan is not usable; the
hook reports this explicitly instead of silently reporting success.

Without `gitleaks` the fallback only detects known patterns (OpenAI, Stripe,
Slack webhooks, JWTs, database URLs with credentials and generic
assignments such as `password=`), but not arbitrary credentials. `gitleaks`
is the recommended prerequisite; without the tool the scan is a spot check,
not full protection.

## 3. Push and commit checks

| Hook | Check | Behavior |
|------|-------|----------|
| `pre-push/010` | Protected branches and branch binding to tasks | Blocks `main` and the dynamically determined default branch; `PROTECTED_BRANCHES` adds further branches, `main` always stays protected. With an existing `backlog/`, every pushed non-protected branch must match the task pattern `M<number>/task-<ID>` or `backlog/<YYYY-MM-DD>`; `BRANCH_PATTERN` replaces the pattern (POSIX-ERE), `BRANCH_CHECK=off` disables the branch check. Without `backlog/`: no branch check |
| `pre-push/020` | Push of tags against the project version | Only for actually pushed `refs/tags/v*`. Version source is the first existing file in this order: `package.json` (`.version` with `jq`), `VERSION` (first non-empty line, whitespace removed). The tag must be exactly `v` plus the version; if the source or the required tool is missing: hint and exit 0 |
| `pre-push/040` | Actually pushed refs against `origin/<default-branch>` | If the remote default branch or `cz`/`uvx` is missing: hint and exit 0 |
| `commit-msg/010` | Conventional-Commit format | `conventional-pre-commit`, then `uvx` with version `conventional-pre-commit==4.5.0`, then built-in Bash rule; format violations block even without external dependencies |

For the commit-message check `conventional-pre-commit==4.5.0` is pinned and
to be adjusted when needed. `commitizen==4.20.1` is also pinned. `typos` is
called by the hook as a local tool without version binding; there is no
pinned version for it.

## 4. Optional checks

The tag comparison reads the version only on an actual tag push and from the
first existing source (`package.json`, `VERSION`).

## 5. Start probe

`scripts/doctor.sh` checks the hooks including `core.hooksPath` and symlink
target as well as the executability of the hook scripts. `skills-lock.json`
is validated with `jq`, falling back to `python3`; if both tools are missing,
there is a warning. A missing `backlog/` is also reported as a warning.
Additionally the start probe checks the version source and — when `backlog/`
exists — the current branch against the task pattern (violation: warning).
Entries in `skills-lock.json` with `skillPathScope: "project"` are checked
against the actually existing file; if it is missing, there is a warning with
the affected paths. Entries with `skillPathScope: "upstream"` point to the
upstream repository and are not checked. Exit 1 is returned only on real
errors.

Since TASK-149 the start probe also runs advisory checks. Their lines
`[prefix] WARN|OK|SKIP|INFO text` are mapped to the doctor counters, and the
exit code of the script does not count:

- `scripts/skills-review-check.sh` compares `skills-lock.json` with
  `docs/skills-review.md`. While the register is missing it prints an info
  line and exits 0, also with `--strict`.
- `scripts/check-docs.sh` checks that every top-level document is linked in
  `docs/index.md`, that relative links point to existing files and that
  anchors exist as headings (anchors need `python3`).
- `scripts/backlog-hygiene.sh` runs its checks A to F (see section 10).
- Linked worktrees with non-empty `backlog/` status are reported as a
  warning.
- `scripts/lib/project-start-checks.sh` feeds the project-start check. While
  `backlog/` or `docs/projekt-start/` is absent, the check is reported as not
  applicable.

The `opencode.jsonc` check strips comments string-aware before it parses
`agents.orchestrator.permissions`; the probe also checks the Java
environment (`java`, `javac`, `mvnw`).

In the template's delivery state the hooks are not installed. The start probe
derives three expected hook types from the directories under
`.githooks/hooks/` and reports the three missing types as errors; fourteen
hook scripts lie there in total. It ends with exit 1. This is expected and not
a defect of the template; after `bash .githooks/autohook.sh install` it runs
without errors.

## 6. Normalize Markdown indentation

The `EDITORCONFIG_EDITORCONFIG_CHECKER` rejects every line whose leading
spaces are not a multiple of `indent_size`. Agents writing votes and evidence
frequently indent continuation lines under numbered lists with three or five
spaces — with `indent_size = 2` that is a gate finding.

`scripts/normalize-markdown.sh` corrects this before commit:

```bash
scripts/normalize-markdown.sh docs/nachweise/  # one directory
scripts/normalize-markdown.sh                  # all versioned Markdown files
```

The script changes only indentation, leaves content in code blocks
untouched and alters neither text nor structure.

## 7. Write authority of roles

`.githooks/hooks/commit-msg/020-role-write-scope` enforces the table from
[workflow.md](workflow.md) section 7 technically. The hook reads the `Role:`
trailer of the commit message and rejects every commit whose staged paths lie
outside the write authority of this role.

`Role: orchestrator` may write `AGENTS.md`, the codemap artifacts and
`backlog/` through the `backlog` CLI or `scripts/backlog.sh`. A commit
with this role that stages another path is rejected. See
[AGENTS.md, section 0](../AGENTS.md#0-the-orchestrator-does-nothing-itself).

The hook does not replace host permissions. The hard barrier is `deny` on
all write tools of the orchestrator in the host, except `edit` and `write`
on `AGENTS.md` and the codemap artifacts, and `deny` on every shell except
`git log*`, `backlog *` and `*backlog.sh*`; it must be set up in the
environment, not in the project.

## 8. Documentation

- Update documentation in the same task, before the merge.
- Delete outdated or wrong documentation, do not comment on it.
- Documentation describes the confirmed current state, not an intention.
- One topic per file; speaking file names.
- Comments explain the why, not the what.

## 9. GitHub workflows

The approved workflow set lives under `.github/workflows/` (TASK-66):

| Workflow | Purpose | Trigger |
| --- | --- | --- |
| `dependency-review.yml` | Reviews dependency changes of a pull request | `pull_request` |
| `shellcheck.yml` | Lints `*.sh` and `*.bats` files | push to `main`, `pull_request` |
| `markdownlint.yml` | Lints Markdown with `.markdownlint.yaml` | push to `main`, `pull_request` |
| `actionlint.yml` | Lints the GitHub Actions workflows | push to `main`, `pull_request` |
| `hadolint.yml` | Lints Containerfiles and Dockerfiles | push to `main`, `pull_request` |
| `scorecard.yml` | OpenSSF Scorecard supply-chain analysis, SARIF upload | push to `main`, weekly, `branch_protection_rule` |
| `commitlint.yml` | Lints commit messages (Conventional Commits) | `pull_request` |
| `release.yml` | Checks the tag against `VERSION`, creates a GitHub release | push of tags `v*` |
| `coverage.yml` | Builds with Maven and uploads JaCoCo/Surefire reports if present | push to `main`, `pull_request` |
| `lychee.yml` | Checks Markdown links, excluding localhost links | push to `main`, `pull_request` |

`markdownlint.yml` excludes `backlog/**`, `megalinter-reports/**`, the
generated `codemap.md` files (`codemap.md`, `**/codemap.md`) and
`.agents/**` (foreign skill documentation) via negative globs, because
the `ignores` key of `.markdownlint.yaml` is not applied when the file is
passed via `--config`. Gate reports under `review/` are not excluded and
must be written markdownlint-conform (MD013 with 80 characters, MD018,
MD038, …).

`shellcheck.yml` keeps a documented baseline: seven exact findings
(file:line:col:code) outside the workflow owner's write authority
(`tests/`, `.agents/`) are listed in the workflow script. They are not
excluded by path, so a new finding or a shifted line still fails the
check; fixing the baselined findings belongs to their owners.

## 10. Helper scripts

| Script | Purpose |
|--------|---------|
| `scripts/doctor.sh` | Start probe; runs the advisory checks listed in section 5 and checks the Java environment (`java`, `javac`, `mvnw`) |
| `scripts/backlog-hygiene.sh` | Backlog hygiene checks A to F: stale `In Progress` tasks (`BACKLOG_STALE_DAYS`, default 7), open PRs whose task is not `In Review`/`Done` (needs authenticated `gh`), open tasks without a milestone, more than one active milestone, active milestone without a `Planning-Gate: PASS` marker on its `[epic]` task, open `[epic]` tasks without child tasks. Exit 0 by default, 1 with `--strict` on warnings |
| `scripts/check-docs.sh` | Checks that every existing top-level document is linked in `docs/index.md`, relative links and anchors resolve. Documents that do not exist yet are not required. Exit 0 by default, 1 with `--strict` on findings |
| `scripts/skills-review-check.sh` | Compares `skills-lock.json` with `docs/skills-review.md` (missing skill, differing hash prefix, rejected status). While the register is missing it prints an info line and exits 0, also with `--strict` |
| `scripts/lib/project-start-checks.sh` | Shared project-start check logic, sourced by `pre-commit/070-project-start` and `scripts/doctor.sh`; prints `OK`/`MISSING` per item and honours waivers `docs/projekt-start/<key>-entfaellt.ok` |
| `scripts/normalize-markdown.sh` | Normalizes Markdown indentation (see section 6) |
| `scripts/clean-tmp.sh` | Removes orphaned scratch entries older than a threshold (dry-run by default, `--apply` to delete); never touches git-tracked paths, symlinks or gate evidence directories (`judge/`, `validator/`) |

`scripts/backlog-hygiene.sh` is adapted to this project's backlog: checks C
and F report only open tasks, and check F recognises both `parent_task_id`
(this project's schema) and the template key `parent`.

## 11. Template alignment and deviations

The hooks and scripts were aligned with `_tpl_Project` in TASK-149. The
remaining differences are intentional:

- `commit-msg/020-role-write-scope` stays in the `commit-msg` stage instead
  of the template's `pre-commit/060-role-write-scope`: the hook reads the
  `Role:` trailer from the commit message, which only exists at commit-msg
  time. The number 060 is used by `pre-commit/060-webui-js-tests`.
- The template's uv hooks (`post-checkout/010-uv-sync`,
  `post-merge/010-uv-sync`, `pre-push/030-uv-lock-check`) are not adopted.
  This is a Java/Maven project without `uv`, `pyproject.toml` or `uv.lock`.
- `pre-commit/090-main-commit-guard` is the renamed
  `pre-commit/070-prevent-main-commit`. Its logic is a superset of the
  template hook (default branch from `origin/HEAD`, `PROTECTED_BRANCHES`);
  the bats test is `.githooks/tests/090-main-commit-guard.bats`.
- `pre-commit/070-project-start` skips with a notice while
  `docs/projekt-start/` is absent, because this project predates the marker
  system; once the directory exists the full check runs.
- `scripts/doctor.sh` checks the Java environment instead of the template's
  Python/uv block, runs the advisory checks from section 5, and strips
  comments from `opencode.jsonc` string-aware before parsing.
- `scripts/clean-tmp.sh` protects gate evidence directories (`judge/`,
  `validator/`) from deletion. `scripts/clean-tmp.sh` and
  `scripts/normalize-markdown.sh` use English messages; behaviour matches
  the template otherwise.
- The PR template is present as `.github/pull_request_template.md`; the
  file name was checked and no rename was needed.

`.github/copilot-instructions.md` and `.cursorrules` are present and refer to
`AGENTS.md`; `warden` writes both. The host permissions for
`worktrees/**/.github/**`, `.cursorrules` and `worktrees/**/.cursorrules`
are set in `opencode.jsonc`, and `.cursorrules` is assigned to `warden` in
the role table in [workflow.md](workflow.md) section 7 and in the role hook
`commit-msg/020-role-write-scope` (TASK-152 B).

## 12. Further documents

- [Test concept](testing.md)
- [Observability concept](observability.md)
- [Test automation with Robot Framework](robotframework-atdd.md) — optional
  ATDD example (removed).
