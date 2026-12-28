# Milestone structure

[README](../../README.md) → [docs/index.md](../index.md) →
**templates/meilensteine.md**

## Purpose and obligation

This template is an **orienting baseline** for the milestone structure of a
project. It summarises common ground from several analysed projects and
ensures that every milestone is a backlog record and every piece of work hangs
on exactly one milestone. The milestones agreed for this project are listed in
[docs/PROJECT.md](../PROJECT.md#11-milestones).

The human can cancel or rename milestones, but only explicitly. Silent
omission is not allowed; the agreed structure applies. The rules for creating
and completing milestones are in
[Task management, section 6](../task-management.md#6-milestones) and
[Project start, section 2](../project-start.md#2-milestones).

A fillable template for goal, planning check and completion is
[meilenstein.md](meilenstein.md); individual templates for backlog children
are in [epic.md](epic.md), [story.md](story.md), [task.md](task.md) and
[decision.md](decision.md).

## Milestone sequence

| ID | Name | Goal |
| --- | --- | --- |
| M-1 | Pre-start (phase) | Interview, skills, repo setup |
| M0 | Skeleton & Bootstrap | Repo, hooks, backlog, LSP |
| M1 | Walking Skeleton | one function end to end |
| M2 | Domain core | domain model and rules |
| M3 | Services | application services and interfaces |
| M4 | Infrastructure & observability | operation, logs, metrics, traces |
| M5 | Acceptance & E2E | acceptance matrix and E2E tests |
| M6 | Documentation | project documentation complete and current |
| M7 | CI & Release | pipeline, version, release |
| M8 | Auth & Security | only with authentication |
| M9 | Human Acceptance | acceptance by the human |
| Mx | Directive | one milestone per directive, at the end |

## M-1 Pre-start

M-1 is a **phase and not a backlog milestone**: before the start signal there
is no backlog, and the pre-project exception applies. Contents:

- Pre-start interview with the human (questions on runtime, tools, test paths,
  skills, repository visibility; see
  [Project start](../project-start.md#1-start-signal)).
- Installation of language-, framework- and technology-specific skills for the
  roles of the project, project-local under `.agents/skills/` (see
  [AGENTS.md](../../AGENTS.md)).
- Repository setup (GitHub repository, branch protection, topics).

Phase results:

- ADR/PDR from the interview.
- `docs/PROJECT.md` with the technology table.
- `docs/SPECS.md` with the requirements and assumptions.

## M0 Skeleton & Bootstrap

- Repository scaffold, hooks installed, backlog initialized
  (`scripts/backlog.sh init`), LSP set up project-locally.
- The **ADR/PDR from the pre-start interview** are created, indexed and linked
  from the affected documents.
- Exit criterion: `scripts/doctor.sh` is green.

## M1 Walking Skeleton

- One function end to end through all planned components.
- Compose stack for local dependencies.
- First E2E test that accepts the end-to-end path.
- Only then build breadth and depth.

## M2 to M9 and Mx

- **M2 Domain core:** domain model, rules, validation.
- **M3 Services:** application services, interfaces, persistence.
- **M4 Infrastructure & observability:** operation, logs, metrics, traces.
- **M5 Acceptance & E2E:** acceptance matrix and E2E tests (rule below).
- **M6 Documentation:** project documentation complete, current and linked.
- **M7 CI & Release:** pipeline, versioning (SemVer), release.
- **M8 Auth & Security:** only when the project has authentication; otherwise
  cancel explicitly.
- **M9 Human Acceptance:** acceptance by the human, then completion.
- **Mx Directive:** one own milestone per directive, always at the end.

### M5 rule

- For every ADR/PDR there is at least one E2E test.
- The E2E matrix covers every surface-relevant function **positive**,
  **negative** and **across functions**.

## Mandatory epics per milestone

Every milestone contains at least these epics:

- **Implementation** of the planned function.
- **Tests:** E2E, observability and documentation tests.
- **Documentation:** affected `docs/*.md`, `README.md`, `CHANGELOG.md`.
- **Review/hardening:** review findings, security, robustness.
- **Project-specific component epics:** one epic per component when the
  project has several.

## Hard rules

- **Every milestone is a backlog record**, not a convention over task titles.
  A milestone name in the title does not replace a record.
- **Every piece of work hangs on exactly one milestone.**
- **Every epic is a `[epic]` task with `--milestone`.**
- **Children hang via `--parent`** on their epic, story or task.
- **Planning check before `active`:** a milestone becomes active only after
  the planning check is passed and its result is recorded in the milestone
  task (see [meilenstein.md](meilenstein.md)).
- **Task before start `In Progress`** with assignee and plan.
- **Checked technically:** the task branch pattern and the main lock are
  checked by `.githooks/hooks/pre-push/010-prevent-main-push`; the branch and
  worktree rule is in [Workflow](../workflow.md#1-branch-naming-convention).

## Decision checkpoints

- **Judge gate per `[decision]` task:** `--doc` points to the ADR/PDR and the
  record names the task ID.
- **Milestone completion:** all `[decision]` tasks are `Done` and all records
  are `accepted`.
- **Documentation tests:** every record exists, is entered in the index and is
  current.

## Anti-patterns

- Milestone only as a task title instead of a backlog record.
- Epics without a milestone.
- Tasks without a milestone assignment.
- Hierarchy used differently per milestone (sometimes epic → story → task,
  sometimes flat).

## Command example

Parents first, children afterwards: `--parent` needs the ID of the parent. The
first call with a new `--milestone` creates the milestone record in the
backlog; the assigned IDs are shown by
`scripts/backlog.sh milestone list --plain`.

```bash
# 1. Epic in the milestone
scripts/backlog.sh task create "[epic] Implementation {{component}}" \
  --type task --milestone M1 --assignee {{role}} \
  --ref docs/SPECS.md#3-functional-requirements \
  --ac "{{epic-acceptance-criterion}}"

# 2. Story under the epic
scripts/backlog.sh task create "[story] {{story-title}}" --type task \
  --parent <epic-id> --milestone M1 --assignee {{role}} \
  --ac "{{story-acceptance-criterion}}"

# 3. Task under the story
scripts/backlog.sh task create "{{task-title}}" --type feature \
  --parent <story-id> --milestone M1 --assignee {{role}} \
  --doc docs/architecture.md \
  --ac "{{acceptance-criterion-1}}" --ac "{{acceptance-criterion-2}}"
```
