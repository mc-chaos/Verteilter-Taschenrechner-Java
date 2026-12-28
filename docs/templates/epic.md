# Template for an epic

[README](../../README.md) → [docs/index.md](../index.md) →
**templates/epic.md**

An epic bundles a larger result within a milestone. The binding rules are in
[Task management, section 4](../task-management.md#4-task-types-and-hierarchy),
[section 5](../task-management.md#5-mandatory-and-desired-fields) and
[section 6](../task-management.md#6-milestones).

Run the backlog CLI through the wrapper `scripts/backlog.sh`; it always
operates on the main checkout.

## Field and title

- **Title:** `[epic] {{epic-title}}`
- **CLI type:** `task`
- **Mandatory fields:** description (`-d`), `--milestone`, `--assignee`,
  `--ref` for the specification and sources, and at least one individually
  verifiable `--ac`.
- **Parent:** none; the epic hangs directly off the milestone.

## Description text

### Goal, scope and measurable result

{{epic-goal-context-scope-and-result}}

### Acceptance criteria

- {{individually-verifiable-epic-criterion-1}}
- {{individually-verifiable-epic-criterion-2}}

### Definition of Ready

- Goal, scope and measurable result are described.
- The stories can be derived from the epic result.

### Definition of Done

- All assigned stories are `Done` or `Cancelled`.
- The epic result is proven against the acceptance criteria.

`--ac` values contain no commas. The complete definition and hierarchy are in
[Task management](../task-management.md#4-task-types-and-hierarchy).

## CLI command

```bash
scripts/backlog.sh task create "[epic] {{epic-title}}" \
  --type task \
  --description "{{epic-goal-and-context}}" \
  --milestone {{milestone-id}} \
  --assignee {{role}} \
  --ref docs/SPECS.md#3-functional-requirements \
  --ac "{{epic-acceptance-criterion-1}}" \
  --ac "{{epic-acceptance-criterion-2}}"
```
