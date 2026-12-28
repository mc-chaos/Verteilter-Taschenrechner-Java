# Template for a task

[README](../../README.md) → [docs/index.md](../index.md) →
**templates/task.md**

A task delivers an independently verifiable result for a story or directly for
an epic. The binding rules are in
[Task management, section 3](../task-management.md#3-definition-of-ready-leaf),
[section 4](../task-management.md#4-task-types-and-hierarchy) and
[section 5](../task-management.md#5-mandatory-and-desired-fields).

Run the backlog CLI through the wrapper `scripts/backlog.sh`; it always
operates on the main checkout.

## Fields and title

- **Title:** `{{task-title}}` — without a level prefix.
- **CLI type:** `bug`, `feature`, `enhancement`, `task`, `chore`, `docs` or
  `spike`.
- **Parent:** `{{story-or-epic-task-id}}`, set with `--parent`. For a subtask
  the parent is the task ID of the parent task.
- **Milestone:** `{{milestone-id}}`, set with `--milestone`.
- **Dependencies:** one `--dep {{task-id}}` entry per precondition.
- **References:** `--ref` points to the specification and relevant sources;
  `--doc` points to associated documentation, if present.
- **Acceptance criteria:** one `--ac` entry per individually verifiable
  criterion; no commas inside a value.
- **Plan:** `--plan` describes the approach and risks at the start of work.
  With `scripts/backlog.sh task create`, `--plan` is only allowed in active
  status.
- **Additional Definition of Done:** `--dod`, if project-specific completion
  conditions are needed.

### Special forms

Subtasks use the same template without a prefix. They follow the same mandatory
field, milestone and dependency rules as tasks.

- Own task templates: [spike](spike.md), [analysis task](analyse.md),
  [release task](release.md) and [question to the human](frage.md).
- For decision tasks see [decision.md](decision.md).
- [feature.md](feature.md), [bug.md](bug.md) and [refactor.md](refactor.md)
  remain content patterns for the respective work, not level or special forms.

### Dependencies and waves

Precondition tasks are linked with `--dep`. Tasks of the same wave can run in
parallel when their write areas are disjoint. A task with a dependency belongs
to a later wave; the dependency graph must be acyclic. Details are in
[Task management, section 4](../task-management.md#4-task-types-and-hierarchy).

## Description text

### Result and context

{{independently-verifiable-result-and-context}}

### Write area

{{affected-paths}}

### Definition of Ready

- Result is describable in one sentence.
- Acceptance criteria are individually verifiable and contain no OR conditions.
- Exactly one executing role and one write area are named.
- The work can be completed in one session.
- Dependencies are named and done or marked as a precondition.
- Test type and evidence are named.
- There is no open question that only the human can answer.
- The specification stands in `docs/SPECS.md` and is named via `--ref`; for
  behaviour changes a spec delta is present
  ([Project start, section 4](../project-start.md#4-decisions-and-spec-delta)).
  For a pure refactoring the reason why no specification is needed is stated.

### Definition of Done

- Acceptance criteria are fulfilled.
- Tests and evidence are present and the changes are reviewed.
- The pull request is merged and the backlog status is `Done`.

Details and rules on splitting are in
[Task management](../task-management.md#3-definition-of-ready-leaf).

## CLI command

```bash
scripts/backlog.sh task create "{{task-title}}" \
  --type {{cli-type}} \
  --description "{{result-and-context}}" \
  --assignee {{role}} \
  --milestone {{milestone-id}} \
  --parent {{story-or-epic-task-id}} \
  --dep {{precondition-task-id}} \
  --ref docs/SPECS.md#3-functional-requirements \
  --doc {{documentation-path}} \
  --ac "{{acceptance-criterion-1}}" \
  --ac "{{acceptance-criterion-2}}" \
  --dod "{{additional-project-specific-completion-condition}}"
```

The example shows optional fields for orientation. Use `--dep`, `--doc` and
`--dod` only when the information applies. `--plan` can only be passed on
creation in active status; otherwise add it at the start of work.
