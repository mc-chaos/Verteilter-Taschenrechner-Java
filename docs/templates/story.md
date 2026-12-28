# Template for a story

[README](../../README.md) → [docs/index.md](../index.md) →
**templates/story.md**

A story describes a user- or domain-visible result within an epic. The binding
rules are in
[Task management, section 4](../task-management.md#4-task-types-and-hierarchy)
and [section 5](../task-management.md#5-mandatory-and-desired-fields).

Run the backlog CLI through the wrapper `scripts/backlog.sh`; it always
operates on the main checkout.

## Field and title

- **Title:** `[story] {{story-title}}`
- **CLI type:** `task`
- **Parent epic:** `{{epic-task-id}}`, set with `--parent`.
- **Milestone:** `{{milestone-id}}`; every piece of work belongs to exactly one
  milestone and receives `--milestone`.
- **Mandatory fields:** description (`-d`), `--parent`, `--milestone`,
  `--assignee`, `--ref` for the specification and sources, and at least one
  individually verifiable `--ac`.

## Description text

### Benefit and result

{{user-or-domain-need-and-result}}

### Acceptance criteria

- {{individually-verifiable-story-criterion-1}}
- {{individually-verifiable-story-criterion-2}}

### Definition of Ready

- User or domain benefit and verifiable acceptance criteria are described.
- Dependencies and the associated epic are named.

### Definition of Done

- All assigned tasks are `Done` or `Cancelled`.
- The story criteria are proven.

Do not use commas in `--ac` values. Details on hierarchy and status are in
[Task management](../task-management.md#4-task-types-and-hierarchy).

## CLI command

```bash
scripts/backlog.sh task create "[story] {{story-title}}" \
  --type task \
  --description "{{story-benefit-and-context}}" \
  --parent {{epic-task-id}} \
  --milestone {{milestone-id}} \
  --assignee {{role}} \
  --ref docs/SPECS.md#3-functional-requirements \
  --ac "{{story-acceptance-criterion-1}}" \
  --ac "{{story-acceptance-criterion-2}}"
```
