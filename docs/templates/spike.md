# Template for a spike

[README](../../README.md) → [docs/index.md](../index.md) →
**templates/spike.md**

A spike is a timeboxed task with an insight goal. Binding rules are in
[Task management, section 4](../task-management.md#4-task-types-and-hierarchy),
[Task management, section 8](../task-management.md#8-rules) and
[Project start, section 3](../project-start.md#3-spikes).

Run the backlog CLI through the wrapper `scripts/backlog.sh`; it always
operates on the main checkout.

## Fields and insight goal

- **Title:** `{{insight-goal}}` — without a level prefix.
- **CLI type:** `spike`.
- **Starting question:** {{concrete-question-the-spike-answers}}
- **Timebox:** {{timebox}}
- **Result:** {{expected-insight-or-decision}}
- **Assignee:** `{{role}}`.
- **Milestone:** `{{milestone-id}}`, if applicable.

The timebox and the insight goal belong in the description and criteria. No
separate CLI option is fixed for the timebox.

## Acceptance criteria

- {{starting-question-is-answered-or-absence-of-a-usable-answer-is-documented}}
- {{decision-is-recorded-in-the-record-or-task}}
- {{short-report-with-insights-and-evidence-is-in-the-task-or-linked}}

Spike code is not merged; it is discarded or rewritten. The rule and the result
format (decision plus short report) are also in
[Project start, section 3](../project-start.md#3-spikes).

## Status and completion

A spike always ends with `Done` or `Cancelled`; it does not stay open:

- **`Done`:** the starting question is answered and the decision is recorded
  in a record or in the task.
- **`Cancelled`:** there is no usable answer, the timebox was exceeded or the
  question is obsolete.

## CLI command

```bash
scripts/backlog.sh task create "{{insight-goal}}" \
  --type spike \
  --description "{{starting-question-timebox-and-insight-goal}}" \
  --assignee {{role}} \
  --milestone {{milestone-id}} \
  --ref {{specification-or-source}} \
  --ac "{{starting-question-and-result-are-traceable}}" \
  --ac "{{decision-is-recorded}}"
```

Use `--milestone` and `--ref` only when they apply.
