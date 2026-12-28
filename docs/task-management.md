# Task management

[README](../README.md) → [docs/index.md](index.md) → **task-management.md**

Task management with backlog.md. The backlog is not yet initialized after
cloning; for that the project must run `backlog init`.
Back-reference: [AGENTS.md](../AGENTS.md)

## 1. Tool

- Task management via **backlog.md** (CLI `backlog`).
- Matching agent skill: **`project-manager-backlog`**.
- Tasks live under `backlog/tasks/`.

## 2. Commands

```bash
# Initialize backlog (once)
# --agent-instructions none prevents backlog from writing its own AGENTS.md
# and overwriting the project rules.
backlog init "{{projekt-name}}" --agent-instructions none

# List tasks
backlog task list --plain

# Create a new task: one --ac per criterion, no commas in the text.
# The level stands in the title, not in the type; see section 4.
backlog task create "[epic] {{epic-title}}" \
  --type task \
  --ref docs/SPECS.md#4-functional-requirements \
  --ac "{{epic-acceptance-criterion}}"

backlog task create "[story] {{story-title}}" \
  --type task \
  --parent {{epic-task-id}} \
  --ref docs/SPECS.md#4-functional-requirements \
  --ac "{{story-acceptance-criterion}}"

backlog task create "{{task-title}}" \
  --type feature \
  --parent {{parent-task-id}} \
  --dep {{dependency-task-id}} \
  --ref docs/SPECS.md#4-functional-requirements \
  --doc docs/architecture.md \
  --ac "{{acceptance-criterion-1}}" \
  --ac "{{acceptance-criterion-2}}"

# Create an architecture or product decision
backlog task create "[decision] {{decision-title}}" \
  --type task \
  --doc docs/adr/ADR-NNN-{{short-title}}.md \
  --ref docs/SPECS.md#4-functional-requirements \
  --ac "{{decision-and-record-traceable}}"

# Add fields later when they are only known later
backlog task edit {{task-id}} \
  --modified-file {{file-path-1}} \
  --modified-file {{file-path-2}} \
  --plan "1. Define contract 2. Create implementation"
```

**No commas in `--ac` values.** The CLI splits commas into separate
criteria; nine become twenty-one fragments. Formulate enumerations with
"and", "—" or ":".

The implementation plan belongs in the backlog field `--plan` or in the
task, not in `docs/SPECS.md`: the specification lives in
[docs/SPECS.md](SPECS.md), the plan in the task. The coding session follows
the order specification → contract → test → implementation; the task names
the specification via `--ref` (see [workflow.md](workflow.md) section 9).
Only the orchestrator clarifies open questions with the human; subagents do
not ask (see [Basic principles](principles.md)).

The orchestrator maintains the backlog through the `backlog` CLI or
`scripts/backlog.sh` (create and edit tasks, set status, query status) and
routes. The technical work in the task file belongs to the lane.

## 3. Definition of Ready (leaf)

A task is startable when all points are fulfilled:

1. Result describable in one sentence.
2. Acceptance criteria individually verifiable, no OR conditions.
3. Exactly one executing role.
4. Write need fully within one area.
5. Completable in one session without context switch.
6. Dependencies named and done or marked as precondition.
7. Test type and evidence named.
8. No open question that only the human can answer.
9. Specification existing in [docs/SPECS.md](SPECS.md) and named via `--ref`;
   for a behaviour change with a spec delta. Pure refactorings justify why no
   specification is needed.

If a task violates a point, it is broken down. After three unsuccessful
breakdown attempts: `Blocked` and an analysis task.

## 4. Task types and hierarchy

This section is the **only** declaration of task types. `AGENTS.md` refers
here and does not repeat the list.

### Types accepted by the CLI

`backlog task create --type` accepts in the common version 1.49.2
exclusively:

`bug`, `feature`, `enhancement`, `task`, `chore`, `docs`, `spike`

A call with `--type epic`, `--type story` or `--type decision` aborts with
`Invalid type`.

### Functional levels

The functional level is independent of this and is marked in the **title**:

| Level | Title prefix | CLI type |
| --- | --- | --- |
| Epic | `[epic]` | `task` |
| Story | `[story]` | `task` |
| Decision | `[decision]` | `task` |
| Task | without prefix | `feature`, `enhancement`, `task`, `chore`, `docs`, `spike`, `bug` |
| Subtask | without prefix | like Task |

Example: `backlog task create "[decision] Redis Streams instead of AMQP"
--type task --doc docs/adr/ADR-001-....md`.

The prefix is mandatory so that `backlog task list --plain` shows the level
without a second type source existing. The `--parent` link remains unchanged
and carries the hierarchy.

### Why not the type

A type the CLI does not know is not an abstraction but a contract the tool
breaks. Leading the level in the title keeps the hierarchy visible and the
task file still valid.

The hierarchy is linked with `--parent` in each case:

| Level | Meaning |
| --- | --- |
| Epic | An epic bundles a larger result into stories; it is not a single implementable task. |
| Story | A story describes a user- or domain-visible result within an epic; it is not an implementation task. |
| Task | A task delivers an independently verifiable result for a story or directly for an epic; it is not a collection point for several independent results. |
| Subtask | A subtask breaks a task into a smaller work step; it is not a standalone replacement for the overarching result. |

Linkage: `Epic → Story → Task → Subtask`. A child receives the ID of its
direct parent via `--parent`. Tasks may also lie directly under an epic when
no story level is required.

### Definition of Ready by level

- **Epic:** Goal, scope and measurable result are described; the stories can
  be derived from them.
- **Story:** User or domain benefit and verifiable acceptance criteria are
  described; dependencies and the associated epic are named.
- **Task and subtask:** The eight binding leaf-task rules from section 3 apply
  completely and unchanged.

### Definition of Done by level

- **Epic:** All assigned stories are complete and the epic result is proven
  against its criteria.
- **Story:** All assigned tasks are complete and the story criteria are
  proven.
- **Task and subtask:** Acceptance criteria fulfilled, tests and evidence
  present, changes reviewed and backlog status complete.
- **Decision:** The linked record is `accepted` or the decision was
  justifiedly rejected there; the record names the task ID back.

A `decision` task concerns an architecture or product decision. Mandatory
field `--doc` points to `docs/adr/ADR-NNN-{{short-title}}.md` or
`docs/pdr/PDR-NNN-{{short-title}}.md`; the record file names the triggering
task ID. See [ADR process](adr/README.md) and
[PDR process](pdr/README.md).

### Link between task and documentation

The task refers with `--doc` to the associated documentation and with `--ref`
to specifications and further sources. An ADR, PDR or
[docs/SPECS.md](SPECS.md) names the ID of the task that triggered the entry.
This back-reference does not apply to `CHANGELOG.md`, since it is release
documentation. Templates: [Specification](templates/spec.md),
and [Spec delta](templates/spec-delta.md).

## 5. Mandatory and desired fields

Mandatory (the CLI enforces only the title, functionally more applies):

- Title as result formulation
- `-d` description: result and context, with reference to the specification
- `--ac` per acceptance criterion, individually verifiable
- Write area: `--ref` for spec/sources and affected paths
- Executing role (`--assignee`)
- Test type and evidence

Fill when possible (should, not must):

| Field | Flag | When |
| --- | --- | --- |
| Type | `--type` | always; allowed types in section 4 |
| Parent | `--parent <ID>` | for stories, tasks and subtasks; only on `create` |
| Dependencies | `--depends-on` / `--dep` | when precondition tasks exist |
| References | `--ref` | specification, sources, affected files |
| Documentation | `--doc` | associated docs; mandatory for `decision` |
| Changed files | `--modified-file` | after the work, project-root-relative |
| Plan | `--plan` | at work start; on `create` only allowed in active status |
| Milestone | `--milestone` | from project start; rules in section 6 |
| Labels | `--labels` (create), `--add-label` (edit) | when sensible |
| Priority | `--priority` | when sensible |
| DoD | `--dod` | project-specific points in addition to the defaults |

Rule: fill a field only when the information exists. Do not invent it. If
it is missing, note it as an open question in the task or set the task to
`Blocked`.

## 6. Milestones

The identifier follows `M<number>`, optionally with a sub-level
`M<number>.<number>`, for example `M1` or `M1.1`. Permitted status values
are `planned`, `active`, `completed` and `cancelled`.

A milestone is created in the backlog and led in the milestone table of
[docs/PROJECT.md](PROJECT.md); that table is maintained by another lane and
is not duplicated here. The associated branch follows the pattern in
[workflow.md](workflow.md#1-branch-naming-convention).

A milestone is `completed` when all assigned tasks are complete, gate
evidence linked, milestone metrics captured and a retro conducted. Completed
and cancelled milestones remain with their status in the table; their tasks
move into the backlog archive.

## 7. Evidence

- Status, comments, acceptance criteria and other backlog data are changed
  during the day in the main checkout and always through the `backlog` CLI —
  even by lanes working in a worktree. No own worktree is needed for this.
- At the end of the working day, at the latest before a handover,
  `fast-generic` creates the daily branch `backlog/<YYYY-MM-DD>` in the
  main checkout, commits the backlog state with the trailer `Role: backlog`
  and merges it with `git merge --no-ff` into `main`.
- The commit may contain only paths under `backlog/`; any other path in the
  same commit falls under the golden rule. Until the merge the changes are
  visible only in the main checkout.
- Every change has evidence: command plus output, file or test result.
- "Runs" is not a statement.
- Handover to the next role as a file, not via memory.
- Suggestion: `.handoff/{{task-id}}.md` with goal, changes, commands,
  results and risks. At most 15 lines, details in linked files.
- Votes of the review role as **comment in the task**:
  `backlog task edit <task-id> --comment "..." --comment-author <agent>`.
- Acceptance criteria are checked off by the reviewer with `--check-ac <index>`.
- The status is maintained through the `backlog` CLI or `scripts/backlog.sh`:
  the lane that finishes the work reports the result, the orchestrator sets
  the status.
- Long evidence lies as a file under `docs/nachweise/<task-id>.md` and is
  linked from the task. A protocol under `tmp/` is not a permanent
  reference; see [Test concept](testing.md#evidence-must-be-versioned).

## 8. Rules

- Create tasks according to the skill rules: atomic, testable, one PR per
  task.
- Backlog changes go through the daily branch exception in section 7, not
  through an own worktree; with an existing remote, `main` is updated via a
  pull request from the backlog branch. Without a remote the local merge
  suffices.
- **Pre-project exception:** as long as there is no initialized backlog,
  milestone and task ID are omitted. The PR is then the evidence. From
  project start the task obligation applies without exception.
- Task gate evidence:
  [project-start.md](project-start.md#6-task-completion-and-evidence).

### Questions, decisions and approvals for the human

- Every question, decision or approval item for the human becomes a backlog
  task, or a subtask of the task it belongs to.
- The assignee is consistently `Mensch`, so one dashboard filter shows all
  open items waiting for the human.
- A chat message may accompany the item but does not replace the task.
- The task is closed with the answer recorded in the task, or by the human.
