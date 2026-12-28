# Template for a question to the human

[README](../../README.md) → [docs/index.md](../index.md) →
**templates/frage.md**

Every question, decision or exception for the human is recorded as a backlog
task in addition to the chat message. The rules are in
[Task management, section 8](../task-management.md#8-rules) and
[Questions, decisions and approvals for the human](../task-management.md#questions-decisions-and-approvals-for-the-human).

Run the backlog CLI through the wrapper `scripts/backlog.sh`; it always
operates on the main checkout.

## Fields and title

- **Title:** `[{{question-id}}] {{question-title}}`, for example
  `[Q1] {{question-title}}`, `[E1] {{question-title}}` or
  `[A1] {{question-title}}`.
- **Assignee:** `Mensch`.
- **CLI type:** a type accepted by
  [Task management, section 4](../task-management.md#4-task-types-and-hierarchy).
- **Question and context:** {{complete-question-and-decision-context}}

The type prefixes mark the question ID: `Q` for questions, `E` for decisions
and `A` for exceptions. IDs are assigned consecutively within the session and
are not reused.

## Acceptance criteria

- {{question-is-presented-to-the-human-for-answer}}
- {{answer-is-recorded-in-the-task}}
- {{task-is-closed-after-the-answer}}

## Procedure

1. Create the task with the unique ID in the title and assign it to `Mensch`.
2. Record the answer in the task.
3. Close the task after the answer.

As long as the backlog is not initialized, the pre-project exception from
[Task management, section 8](../task-management.md#8-rules) applies.

## CLI command

```bash
scripts/backlog.sh task create "[{{question-id}}] {{question-title}}" \
  --type {{cli-type-from-section-4}} \
  --assignee Mensch \
  --description "{{question-and-context}}" \
  --ac "{{answer-is-recorded-in-the-task}}" \
  --ac "{{task-is-closed-after-the-answer}}"
```
