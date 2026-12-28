# Agents

[README](../README.md) → [docs/index.md](index.md) → **agents.md**

Central overview of agents: roles, write authority, tasks and use.
Back-reference: [AGENTS.md](../AGENTS.md)

## 1. Purpose

This file is the central agent overview of the project. It contains the role
and path assignment in sync with
[workflow.md](workflow.md#7-write-authority) section 7, the boundaries of the
roles and the catalog of agents with task, use and return or vote. The binding
role table lies in `workflow.md`; both copies are maintained together.

When a question for the human is open, the orchestrator can ask the Council;
Council votes on the agent bus are autonomous (see
[AGENTS.md, section 0](../AGENTS.md#0-the-orchestrator-does-nothing-itself)).
The bus mechanism is described in
[communication.md](communication.md) section 1.

## 2. Roles and write authority

One branch, one role. Each role writes only in its area; foreign files are
requested via a task. The binding table is
[workflow.md](workflow.md#7-write-authority) section 7; it is repeated here for
the agent overview and must match it.

| Role | Write right | Agent |
| --- | --- | --- |
| `orchestrator` | `AGENTS.md`, `codemap.md`, `*/codemap.md`, `**/codemap.md`, `.slim/codemap.json`, `backlog/` (via `backlog` CLI or `scripts/backlog.sh`) | `orchestrator` |
| `governance` | `docs/`, `README.md`, `CHANGELOG.md`, `SECURITY.md`, `.agents/`, `CLAUDE.md` | `chronicler`, `documenter` |
| `smith` | `src/`, `crates/`, `backend/`, `frontend/`, `contract/`, `services/backend/`, `services/frontend/`, `services/webui/`, `Cargo.toml`, `Cargo.lock`, `package.json`, `package-lock.json`, `pnpm-lock.yaml`, `tsconfig.json`, `tests/Cargo.toml`, `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn/`, `VERSION` | `smith` |
| `prover` | `tests/`, `**/src/test/**` | `prover` |
| `warden` | `podman-compose.yml`, `config/`, `services/db/`, `services/otel/`, `scripts/`, `.githooks/`, `.tools/`, `opencode.jsonc`, `.megalinter.yaml`, `.yamllint`, `.markdownlint.yaml`, `.gitignore`, `.editorconfig`, `.dockerignore`, `.containerignore`, `.opencode/`, `skills-lock.json`, `.github/`, `LICENSE`, `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `*.example` | `warden` |
| `backlog` | `backlog/` | `fast-generic` |
| `judge` | `review/judge/` | `judge` |

This table is the binding role and path assignment. The hook
`.githooks/hooks/commit-msg/020-role-write-scope` rejects a commit when staged
paths lie outside the associated write authority. The role is read from the
`Role:` trailer of the commit message; a merge commit is skipped.

Additional rules from [workflow.md](workflow.md#7-write-authority):

- The role `judge` writes only its vote file under `review/judge/`.
- The orchestrator writes **only** `AGENTS.md`, the codemap artifacts and
  `backlog/**` (through the `backlog` CLI or `scripts/backlog.sh`). It may
  additionally write the bus directory `.bus/**` as runtime state; `.bus` is
  not versioned and the role hook does not allow it. See
  [AGENTS.md, section 0](../AGENTS.md#0-the-orchestrator-does-nothing-itself).
- **Smith and Prover do not write into each other.** The Prover does not touch
  `src/` outside `**/src/test/**`, the Smith does not touch `tests/`. This is
  the technical safeguard of TDD: whoever implements cannot weaken a test.
- `docs/` belongs to `governance`. Neither Smith nor Prover writes
  documentation; they report the need as a finding.
- `settings.xml` is user-local Maven configuration, can contain credentials, is
  never committed and lies outside the repository (or in `.gitignore`).
- A release consists of two commits: first `smith` (`VERSION` and `pom.xml`),
  then `governance` (`CHANGELOG.md`) — each with its own `Role:` trailer.
- A skill change is always two commits: the skill files under `.agents/skills/`
  by `governance`, the `skills-lock.json` by `warden`, so that one role cannot
  silently change it alone.
- Additionally `prover` may not write manifest files under `tests/` or
  `**/src/test/**`. The hook checks the base names `Cargo.toml`, `Cargo.lock`,
  `package.json`, `package-lock.json`, `pnpm-lock.yaml`, `tsconfig.json` and
  `pom.xml`; a commit by `prover` containing such a file under `tests/` or
  `**/src/test/**` is rejected.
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

## 3. Role boundaries

The agents `smith`, `prover` and `warden` have mutating Bash patterns locked in
addition to `edit` and `write`: `sed -i`, `tee`, `cp`, `mv`, `rm` as well as
`git add`, `commit`, `push`, `merge`, `rebase`, `reset`, `restore`, `stash`,
`checkout`, `apply`, `worktree` and `branch`.

The orchestrator has a restricted shell. The host permissions in
`opencode.jsonc` decide which commands run; the binding rule in AGENTS.md is
that it only queries the backlog, reads the history and maintains the backlog
and the project rules. Every other command runs through `fast-generic`, which
has `bash` but neither `edit` nor `write`. The host permissions for the agents
`judge`, `orchestrator`, `smith`, `prover`, `warden`, `chronicler` and
`documenter` are stored under `agents.<id>.permissions` in `opencode.jsonc`.
For other agents no project-local permission block is stored there; their
behavior follows the host configuration.

All seven of these agents have read-only access to the template project
`_tpl_Project`: their permission list ends with an `external_directory`
`allow` and `edit`, `write` and `apply_patch` `deny` rules for
`~/opencode/opencode-slim-test/_tpl_Project/*`, so reading needs no approval
while writing stays blocked. The rules take effect after a confirmed host
reload; the template project itself remains unchanged.

The host permissions for `prover` in `opencode.jsonc` are aligned with the
role table write area `tests/` and `**/src/test/**`, including the worktree
paths (`worktrees/**/tests/**` and `worktrees/**/src/test/**`): `edit` and
`write` cover these paths, replacing the earlier `src/tests` typo patterns;
all other rules are unchanged. The new patterns take effect only after a
confirmed host reload; until then no runtime claim is made about them.

The host permissions for `warden` in `opencode.jsonc` are aligned with the
role table write area `skills-lock.json`, including the worktree paths
(`worktrees/**/skills-lock.json`), via `edit` and `write` `allow` rules
placed before the closing `_tpl_Project` rules; all other rules are
unchanged. Human-approved on 2026-12-28; the rules take effect only after a
confirmed host reload. Until then no runtime claim is made about them, and
the `project-manager-backlog` license field in `skills-lock.json` remains
`unbekannt` pending the reload.

**Known gap:** an output redirection such as `./mvnw verify > file` is still
possible for roles with Bash access. It can create a file, but not bring it
into the index — the hook checks the staged paths against the role, and an
unclean working tree is caught by the test gate. The hard barrier remains the
host permission.

## 4. Agent catalog

Sources of this table are the `description` fields in
`.opencode/oh-my-opencode-slim.json` (section `agents`), the active preset
`opencode-go` under `presets`, the gates in
[project-start.md](project-start.md#5-gates), [AGENTS.md](../AGENTS.md)
sections 0 and 5, and [workflow.md](workflow.md). For agents without a
project-local `agents` entry, the preset and host agent configuration are the
task source; where no source documents a responsibility, the field stays
empty.

The per-agent permissions are not in this file, but natively in
`opencode.jsonc` under `agents.<id>.permissions`. For the agents `judge`,
`orchestrator`, `smith`, `prover`, `warden`, `chronicler` and `documenter`
they are stored there in full.
The `opencode-go` preset also lists `marketplace`; it is not an agent.

| Agent | Task | Use | Return/vote |
| --- | --- | --- | --- |
| `orchestrator` | Project lead: distributes tasks, routes findings, manages branches and worktrees, merges after green gates | Distributes and routes, checks status and integrates; writes `AGENTS.md`, codemap artifacts, `.bus/**` runtime state and — through the backlog CLI — `backlog/` | Checks with `backlog task view` whether all votes are present; transcribes no vote |
| `smith` | Implements product code; makes the Prover's red test green without touching it | Product code under `backend/`, `frontend/`, `contract/`, `services/` and the build manifests; not for tests, documentation or infrastructure | `PASS`, `FAIL` or `BLOCKED` with working directory, commands and exit status, changed files; under 150 words |
| `prover` | Writes tests before implementation and delivers the red test with failure evidence | Tests under `tests/` and `**/src/test/**`; not for implementing the tested behavior | `PASS`, `FAIL` or `BLOCKED` with working directory, commands and exit status, changed files; under 150 words |
| `warden` | Operational surface: compose, container configuration, database and collector setup, scripts, hooks and tool installation | Not for product code, tests or documentation | `PASS`, `FAIL` or `BLOCKED` with working directory, commands and exit status, changed files; under 150 words |
| `judge` | Skill `judge`: checks whether all acceptance criteria are fulfilled and all evidence is present; does not check code quality | Judge gate after the test gate; writes only under `review/judge/` | Vote itself in the backlog task |
| `chronicler` | Updates `CHANGELOG.md`, `README.md`, `SECURITY.md` and `docs/*.md` | Documentation gate; role `governance` | Vote itself in the backlog task |
| `documenter` | Agent of role `governance`; maintains documentation together with `chronicler` | Role `governance` | — |
| `fast-generic` | Runs commands the orchestrator may not run; has `bash` but neither `edit` nor `write` | Test runs and commands the orchestrator may not execute; creates the daily backlog branch in the main checkout | — |
| `validator` | Checks formatter, linter and tests; delivers commands, exit codes and logs. Does not check whether acceptance criteria are fulfilled | Test gate as first gate | Vote itself in the backlog task; answer to the orchestrator with at most 150 words |
| `paladin` | Security agent; checks security and review findings with the review method | Devil for finished changes and review gate | Votes `pass`, `fail`, `fail-with-conditions`; vote itself in the backlog task |
| `skeptic` | Tries to break the proposal deliberately before implementation | Devil before implementation, if installed in the host | Vote itself in the backlog task |
| `oracle` | Escalation for large architecture, high-risk trade-offs, simplification or debugging after two failed fixes | Not for routine verification | — |
| `explorer` | Read-only exploration of the codebase, parallel searches, official documentation, current APIs and tricky bugs | Directly reading known files and using facts already in the context | — |
| `observer` | Analysis of images, PDFs or diagrams, not of pure text | Hand over full file path and goal; requires a vision-capable model | — |
| `designer` | UI/UX as a whole: layout, hierarchy, motion, styling and responsive behavior | Check user-facing text separately without changing the visuals | — |
| `fixer` | Limited multi-file or mechanical changes | Not for investigation, design decisions, small clear fixes or context-heavy writing | — |

The tasks of `oracle`, `explorer`, `observer`, `designer` and `fixer` come from
the host agent configuration; no return contract is described there.

### Skills per agent

The assignment is the union of the `skills` field of the active preset
`opencode-go` and the `skills` or `skills_add` fields in the root `agents`
block of `.opencode/oh-my-opencode-slim.json`. It says which skills an agent
can load; the skills named are those from the configuration. Not every named
skill exists as a project-local copy under `.agents/skills/`; plugin- or
host-provided skills (for example `simplify`, `step-back`, `deanchor` and
`bash-linux`) are named in the configuration without a project-local copy.
The installed project-local skills are pinned in `skills-lock.json` and
described in [suggested_skills.md](suggested_skills.md).

| Agent | Skills |
| --- | --- |
| `orchestrator` | all skills except `using-superpowers`, `subagent-driven-development`, `executing-plans`, `dispatching-parallel-agents`, `using-git-worktrees`, `finishing-a-development-branch`, `diagnosing-superpowers` |
| `oracle` | `simplify`, `project-manager-backlog`, `ponytail`, `caveman` |
| `explorer` | `opentelemetry`, `project-manager-backlog`, `ponytail`, `caveman` |
| `designer` | `project-manager-backlog`, `ponytail`, `caveman`, `frontend-craft`, `frontend-design`, `web-design-reviewer`, `modern-javascript-patterns` |
| `fixer` | `simplify`, `systematic-debugging`, `bash-defensive-patterns`, `bats-testing-patterns`, `podman-fedora-rootless`, `opentelemetry`, `playwright-best-practices`, `fastapi-python`, `nodejs-backend-patterns`, `typescript-best-practices`, `vitest`, `project-manager-backlog`, `ponytail`, `caveman` |
| `observer` | `project-manager-backlog`, `ponytail`, `caveman` |
| `paladin` | `project-manager-backlog`, `ponytail`, `caveman`, `ai-agent-security`, `linux-hardening`, `container-hardening`, `container-scanning`, `mcp-server-security`, `secrets-management`, `secret-hygiene`, `k8s-security-policies`, `sql-code-review`, `postgresql-code-review` |
| `documenter` | `project-manager-backlog`, `ponytail`, `caveman`, `documentation-writer`, `writing-plans`, `breakdown-epic-pm`, `breakdown-feature-prd`, `create-architectural-decision-record`, `prd`, `architecture-blueprint-generator` |
| `chronicler` | `project-manager-backlog`, `ponytail`, `caveman`, `documentation-writer`, `writing-plans`, `breakdown-epic-pm`, `breakdown-feature-prd`, `create-architectural-decision-record`, `prd`, `architecture-blueprint-generator` |
| `validator` | `podman-fedora-rootless`, `playwright-best-practices`, `bats-testing-patterns`, `vitest`, `project-manager-backlog`, `ponytail`, `caveman` |
| `judge` | `judge`, `project-manager-backlog`, `ponytail`, `caveman` |
| `skeptic` | `project-manager-backlog`, `ponytail`, `caveman`, `step-back`, `code-review-excellence`, `deanchor` |
| `fast-generic` | `project-manager-backlog`, `ponytail`, `caveman`, `bash-linux`, `bash-defensive-patterns`, `bash-scripting`, `shellcheck-configuration`, `gh-cli` |
| `smith` | `systematic-debugging`, `modern-javascript-patterns`, `bash-defensive-patterns`, `shellcheck-configuration`, `frontend-craft`, `api-design-principles`, `java-coding-standards`, `java-junit`, `java-springboot`, `java-docs`, `project-manager-backlog`, `ponytail`, `caveman` |
| `prover` | `tdd`, `systematic-debugging`, `javascript-testing-patterns`, `bats-testing-patterns`, `e2e-testing-patterns`, `webapp-testing`, `playwright-best-practices`, `web-design-reviewer`, `rf-language`, `rf-python-library`, `rf-browser`, `rf-setup`, `java-junit`, `project-manager-backlog`, `ponytail`, `caveman` |
| `warden` | `podman`, `podman-fedora-rootless`, `container-hardening`, `container-scanning`, `docker-compose`, `linux-hardening`, `linux-administration`, `secret-hygiene`, `secrets-management`, `opentelemetry`, `ai-agent-security`, `mcp-server-security`, `k8s-security-policies`, `gh-cli`, `project-manager-backlog`, `ponytail`, `caveman` |

Whoever may run `backlog` or `scripts/backlog.sh` has
`project-manager-backlog`.

## 5. When which agent

Before the test chain comes the sequence from
[Basic principles](principles.md#6-spec-before-code): specification (or spec
delta) → contract → red test → implementation. No implementation lane starts
before the specification is named in the task.

The gate chain is **Test → Judge → Devil → Review → Documentation → Merge**.
The gates run one after the other; Judge runs only with the test vote as
input, and the merge takes place only when all votes (Test, Judge, Devil,
Review, Documentation) are present and green.

| Gate | Agent | Task in the gate |
| --- | --- | --- |
| Test | `validator` | Check formatter, linter and tests; deliver commands, exit codes and logs |
| Judge | Skill `judge` | Check acceptance criteria, evidence and spec reference |
| Devil | `skeptic` before implementation; `paladin` for finished changes | Deliberately break the proposal or the finished change; if `skeptic` is unavailable, the orchestrator takes the opposing position and notes it in the vote |
| Review | `paladin` plus review method from [docs/templates/review.md](templates/review.md) | Check security and review findings |
| Documentation | `chronicler` | Update `CHANGELOG.md`, `README.md`, `SECURITY.md` and `docs/*.md` |
| Merge | `orchestrator` | Merges only when all gates are green |

In addition, the rules from the agent assignments apply:

- `smith` implements product code only when the specification (or spec delta)
  is named in the task, and makes the Prover's red test green without writing
  tests, documentation or infrastructure.
- `prover` writes the red test under `tests/` or `**/src/test/**` first and
  delivers it with failure evidence before the implementation exists.
- `warden` is responsible for the operational surface, not for product code,
  tests or documentation.
- `fast-generic` runs what the orchestrator may not execute and cannot write a
  file itself.

## 6. Maintenance

- One topic per file: this file remains the only agent overview; the role table
  and boundaries are maintained here and not in a second list.
- Every extension of a role or write authority needs the approval of the human
  or a majority Council vote **before** implementation (see
  [AGENTS.md, section 0](../AGENTS.md#0-the-orchestrator-does-nothing-itself),
  "Permission and role extensions need approval"). Only afterwards follows the
  order table → hook → host permissions. A later approval does not cure a
  missing prior approval; the missing prior approval is recorded as a process
  finding in the task and the retro.
- If the write authority of a role changes, first the table in
  [workflow.md](workflow.md#7-write-authority) is adjusted, then the copy here
  in section 2 and then the hook
  `.githooks/hooks/commit-msg/020-role-write-scope`.
- New documents are entered in [docs/index.md](index.md) and added to the
  anchor chain.
