# Template for an analysis task

[README](../../README.md) → [docs/index.md](../index.md) →
**templates/analyse.md**

An analysis task starts as an analysis; its result decides whether the work is
split into subtasks. Rules for splitting are in
[Task management, section 3](../task-management.md#3-definition-of-ready-leaf)
and [section 4](../task-management.md#4-task-types-and-hierarchy).

Run the backlog CLI through the wrapper `scripts/backlog.sh`; it always
operates on the main checkout.

## Fields and title

- **Title:** `{{analysis-goal}}` — without a level prefix.
- **CLI type:** an accepted type from
  [Task management, section 4](../task-management.md#4-task-types-and-hierarchy).
- **Trigger:** {{newly-discovered-work-or-cause-after-three-failed-splits}}
- **Analysis question:** {{concrete-question-the-analysis-answers}}
- **Assignee:** `{{role}}`.
- **Milestone:** `{{milestone-id}}`, if applicable.

Newly discovered work starts as an analysis task. After three unsuccessful
splitting attempts the blocked task becomes `Blocked`; an analysis task takes
over the cause.

## Acceptance criteria

- {{analysis-question-is-answered-and-result-recorded-in-the-task}}
- {{follow-up-work-or-no-further-action-is-named}}
- {{if-required-subtasks-are-derived-from-the-result}}

The analysis result decides whether and how the work is expanded into
subtasks; not every analysis must create subtasks.

## CLI command

```bash
scripts/backlog.sh task create "{{analysis-goal}}" \
  --type {{cli-type-from-section-4}} \
  --description "{{trigger-and-analysis-question}}" \
  --assignee {{role}} \
  --milestone {{milestone-id}} \
  --ref {{specification-or-source}} \
  --ac "{{analysis-result-is-recorded}}" \
  --ac "{{follow-up-work-is-named}}"
```

Use `--milestone` and `--ref` only when they apply.
