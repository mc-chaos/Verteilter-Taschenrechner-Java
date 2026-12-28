# Milestone planning

[README](../../README.md) → [docs/index.md](../index.md) →
**templates/planung.md**

Worked mini example for the breakdown milestone → epic → story → task. The
rules are in
[Task management, section 4](../task-management.md#4-task-types-and-hierarchy)
and [section 3](../task-management.md#3-definition-of-ready-leaf). For
individual backlog entries see the templates for [epic](epic.md),
[story](story.md) and [task/subtask](task.md); the
[milestone template](meilenstein.md) contains fields for planning checks and
completion.

Run the backlog CLI through the wrapper `scripts/backlog.sh`; it always
operates on the main checkout.

## Starting point

- Milestone: `M1` "{{milestone-goal}}"
- Exit criterion: {{measurable-result}}
- Specification: [SPECS.md](../SPECS.md#3-functional-requirements)

## Breakdown

| Level | Title | Parent | Result |
| --- | --- | --- | --- |
| Epic | `[epic] {{epic-title}}` | milestone `M1` | {{epic-result}} |
| Story | `[story] {{story-title}}` | `<epic-id>` | {{story-result}} |
| Task | `{{task-title}}` | `<story-id>` | {{task-result}} |
| Subtask | `{{subtask-title}}` | `<task-id>` | {{subtask-result}} |

## Commands in order

Parents first, children afterwards: `--parent` needs the ID of the parent.

```bash
# 1. Epic
scripts/backlog.sh task create "[epic] {{epic-title}}" --type task \
  --milestone M1 --assignee {{role}} \
  --ref docs/SPECS.md#3-functional-requirements \
  --ac "{{epic-acceptance-criterion}}"

# 2. Story under the epic
scripts/backlog.sh task create "[story] {{story-title}}" --type task \
  --parent <epic-id> --milestone M1 --assignee {{role}} \
  --ref docs/SPECS.md#3-functional-requirements \
  --ac "{{story-acceptance-criterion}}"

# 3. Task under the story
scripts/backlog.sh task create "{{task-title}}" --type feature \
  --parent <story-id> --milestone M1 --assignee {{role}} \
  --dep <precondition-task-id> \
  --ref docs/SPECS.md#3-functional-requirements \
  --doc docs/architecture.md \
  --ac "{{acceptance-criterion-1}}" \
  --ac "{{acceptance-criterion-2}}"

# 4. Subtask under the task
scripts/backlog.sh task create "{{subtask-title}}" --type chore \
  --parent <task-id> --milestone M1 --assignee {{role}} \
  --ac "{{subtask-acceptance-criterion}}"
```

## Order as waves

| Wave | Tasks | Write area |
| --- | --- | --- |
| 1 | `{{task-a}}`, `{{task-b}}` | `backend/{{path-a}}`, `docs/` |
| 2 | `{{task-c}}` | `backend/{{path-c}}` |

Wave 2 depends on wave 1 via `--dep`. Within a wave the write areas are
disjoint so the lanes can run in parallel.

## Prioritisation matrix

Topics are evaluated before the breakdown; higher `Priority` value is planned
first. `Effort` and `Risk` are in the denominator and therefore lower the
value.

| Topic | User Impact (1-5) | Strategic benefit (1-5) | Effort (1-5) | Risk (1-5) | Priority = (Impact × benefit) / (Effort × Risk) |
| --- | --- | --- | --- | --- | --- |
| `{{topic-a}}` | {{impact-a}} | {{benefit-a}} | {{effort-a}} | {{risk-a}} | {{priority-a}} |
| `{{topic-b}}` | {{impact-b}} | {{benefit-b}} | {{effort-b}} | {{risk-b}} | {{priority-b}} |

Scale: 1 = low, 5 = high.

- `User Impact`: benefit for the users of the result.
- `Strategic benefit`: contribution to the milestone and project goal.
- `Effort`: estimated implementation and coordination effort.
- `Risk`: technical, domain or organisational uncertainty.

The order of the waves follows the prioritisation as far as dependencies via
`--dep` and disjoint write areas allow.

## Planning check

- [ ] every story has at least one task
- [ ] every task has an assignee and fulfils the Definition of Ready
- [ ] the dependency graph is acyclic
- [ ] the exit criteria of the milestone are formulated

Only after this check is the milestone set to `active` (see
[Project start, section 2](../project-start.md#2-milestones) and
[Task management, section 6](../task-management.md#6-milestones)).
