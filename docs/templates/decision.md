# Template for a decision task

[README](../../README.md) → [docs/index.md](../index.md) →
**templates/decision.md**

A decision task pursues an architecture or product decision. The binding rules
are in
[Task management, section 4](../task-management.md#4-task-types-and-hierarchy),
[ADR process](../adr/README.md#task-obligation) and
[PDR process](../pdr/README.md#task-obligation).

Run the backlog CLI through the wrapper `scripts/backlog.sh`; it always
operates on the main checkout.

## Fields and title

- **Title:** `[decision] {{decision-title}}`
- **CLI type:** `task`
- **Document:** mandatory field `--doc`, pointing to exactly one record:
  `docs/adr/ADR-NNN-{{short-title}}.md` or
  `docs/pdr/PDR-NNN-{{short-title}}.md`.
- **Milestone:** `{{milestone-id}}`, set with `--milestone`.
- **Mandatory fields:** description (`-d`), `--assignee`, `--ref` for the
  specification and sources, and individually verifiable `--ac` criteria.

The ADR or PDR names the triggering task ID in its task field. `--doc` is
required; details on structure, status and index are in the
[ADR template](adr.md), the [PDR template](pdr.md) and the respective process
documents.

## Description text

### Decision question and context

{{question-constraints-and-affected-area}}

### Acceptance criteria

- {{decision-and-record-are-traceable}}
- {{record-names-the-task-id-and-is-linked-in-the-index}}

### Definition of Ready

- The decision question and its context are described.
- The associated ADR or PDR path is fixed.
- The specification and sources are linked via `--ref`.

### Definition of Done

- The linked record has status `accepted` or the rejection is justified there.
- The record names the task ID back and is maintained in the responsible
  index.

## CLI command

```bash
scripts/backlog.sh task create "[decision] {{decision-title}}" \
  --type task \
  --description "{{decision-question-and-context}}" \
  --assignee {{role}} \
  --milestone {{milestone-id}} \
  --doc docs/adr/ADR-NNN-{{short-title}}.md \
  --ref docs/SPECS.md#3-functional-requirements \
  --ac "{{decision-and-record-traceable}}" \
  --ac "{{record-names-task-id-and-is-in-index}}"
```
