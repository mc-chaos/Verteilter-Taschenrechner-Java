# Product Decision Records (PDR)

[README](../../README.md) → [docs/index.md](../index.md) → **pdr/README.md**

This directory contains the Product Decision Records (PDRs) of the project.

## Purpose and scope

PDRs hold product and scope decisions traceably. ADRs document architecture
decisions. Where they overlap, every decision that changes the architecture is
recorded as an ADR.

## Task obligation

A PDR never arises without a task. Once `backlog/` is initialized, every
PDR needs its **own task of type `decision`** that links the record via
`--doc`; the record names the task ID back. As long as there is no
initialized backlog (pre-project), the task ID is omitted and the pull
request is the evidence. From project start the task obligation applies
without exception. See [Task management](../task-management.md) and
[Basic principles](../principles.md).

## Naming convention

```text
PDR-NNN-{{short-title}}.md
```

- `NNN` is three digits, consecutive (PDR-001, PDR-002, ...).
- `{{short-title}}` in kebab-case.
- Only letters, digits and hyphen are permitted.

## Status values

| Status | Meaning |
|--------|---------|
| `proposed` | proposal, not yet decided |
| `accepted` | accepted and valid |
| `rejected` | rejected |
| `deprecated` | outdated but still referenced |
| `superseded` | replaced by a newer record |

When status is `superseded`, link the replacing record.

## Binding inline template

Create new PDR files using this template:

````markdown
# PDR-NNN: {{title}}

## Date/author

- **Date:** {{YYYY-MM-DD}}
- **Author:** {{name or role}}

## Task ID

`{{task-id}}`

## Status

`proposed`

## Context

{{why-is-a-decision-needed}}

## Decision

{{decision}}

## Consequences

- Positive: {{positive-consequences}}
- Negative: {{negative-consequences}}
- Risks: {{risks}}

## Alternatives

- {{alternative}} — rejected, because {{reason}}

## References

- {{references}}
````

## Index

Maintain the index manually:

| PDR | Title | Status |
|-----|-------|--------|
| [PDR-001](PDR-001-multi-user-roles-and-per-user-history.md) | Multi-user operation, roles, and per-user history | accepted |

## Process

1. Create branch (see [AGENTS.md](../../AGENTS.md)).
2. Create the PDR file using the binding template and name the task ID in it.
3. Maintain the index here.
4. Link the file in [docs/SPECS.md](../SPECS.md) and in the triggering task.
   The task has type `decision` and links the record via `--doc`.
5. Open pull request.
