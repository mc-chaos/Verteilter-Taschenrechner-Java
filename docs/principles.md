# Basic principles

[README](../README.md) → [docs/index.md](index.md) → **principles.md**

Binding working principles for all agents and contributors.
Back-reference: [AGENTS.md](../AGENTS.md)

## 1. One channel to the human

Only the lead agent speaks with the human. Subagents ask no questions of
the human, not even indirectly via files.

**Consequence:** Subagents report `Blocked` with a precise error message. The
lead agent consolidates open points into a decision question.

## 2. Knowledge lives in files

Any information a later session needs resides in a file in the project
directory. Chat history is ephemeral and does not count as a handover.

**Consequence:** Decisions in ADRs, tasks in `backlog/`, status in
`CHANGELOG.md`, rules in `AGENTS.md` and `docs/`. No handover only in chat.

## 3. Smallest verifiable unit

Every task is broken down until a single agent can complete it in one
session — with a clearly verifiable result.

**Consequence:** One task, one goal, at least one acceptance criterion, one
piece of evidence.

## 4. Traceability before speed

Every decision has a record, every change a task, every task evidence.

**Consequence:** Task ID in branch/PR, ADR for fundamental decisions,
commit history and checks as proof. Task and documentation refer to each
other in both directions: the task names documentation via `--doc` and
sources via `--ref`; ADRs, PDRs and `docs/SPECS.md` name the triggering
task ID. This back-reference does not apply to `CHANGELOG.md` as release
documentation.

## 5. Separation of making and checking

Whoever builds something does not check it alone. Whoever checks did not
build it.

**Consequence:** Review by another person or a separate agent. The author
does not merge on the basis of their own check alone. The orchestrator may
not approve its own changes; for them Judge and Review must be delegated
obligatorily.

## 6. Spec before code

First specification, then contract, then test, then implementation. Every
coding session follows this order; code without a prior specification is a
process finding.

**Consequence:** Requirements in `docs/SPECS.md`, interfaces in
`docs/architecture.md`, test before implementation (TDD). Before the first
line of code the specification exists — for a behaviour change the spec
delta — and the task names it via `--ref`. If behaviour changes, the
specification is updated first, then the test, then the implementation.
Details: `docs/workflow.md` section 9.

## 7. One branch, one role

Write rights are spatially limited. A branch belongs to exactly one role.

**Consequence:** Write areas in `docs/workflow.md` (section 7); no one
changes files outside their area. Conflicts are handed over as a task, not
silently co-edited.

## 8. No assumptions about the target

If information is missing, it is asked for — not invented.

**Consequence:** When unclear, stop and ask. No silent assumptions in code,
documentation or task description. At project start the
[clarification obligation](project-start.md#clarification-before-the-start-signal)
applies: every open question is asked before the first architecture
decision.

## 9. Conscious compromises and metrics

A conscious compromise is marked in the code with a comment of this form:

```text
shortcut: {{limit}}, {{when-to-escalate}}
```

Such a comment documents a decision and is not in itself a defect. Likewise,
no savings or improvement figures are claimed when no measured baseline
exists.

## Anti-goals

The undertaking has failed, even if the code runs, when:

- the human has to give the same information several times because it was
  not documented,
- tasks without acceptance criteria exist,
- tests were adapted to the implementation afterwards,
- decisions exist only in chat,
- an agent has written outside its authority,
- the result cannot be started without the human,
- no one can prove why a technology was chosen.

## Gate manipulation

Impermissible and a red incident:

- loosening, skipping or running tests with changed thresholds,
- adding coverage exceptions without a documented decision,
- using evidence from another run or state,
- bypassing hooks with `--no-verify` (exception only on explicit
  instruction by the human, documented),
- claiming a review vote without filing it as a file,
- setting one's own task status,
- installing skills or tools without an entry.

**Consequence:** red incident. Work stops, escalation to the human.
