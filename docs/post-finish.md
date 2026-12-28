# Milestone completion (Post-Finish)

[README](../README.md) → [docs/index.md](index.md) → **post-finish.md**

This document is the instruction template for the completion of a milestone.
It describes when the run starts, which preset it uses, how its tasks are
structured and how findings are handled.

## 1. Purpose

After all tasks of a milestone are closed (Done or Cancelled), the metrics are
recorded and the retro is conducted, the state is reassessed. The run checks
architecture, security settings, documentation, threat model, observability,
database design and API design and proposes simplifications and accelerations.

The goal is a real reassessment, not confirmation of the assumptions from
development. A run that only confirms what was built has missed its purpose.

## 2. Scope

- The run applies from milestone M2. M0 (bootstrap) and M1 (walking skeleton)
  are thin first stages and have no completion run.
- The run starts **automatically** as soon as the orchestrator sees the
  milestone as completed. The human does not release it.
- A milestone counts as completed under
  [Project start, section 2](project-start.md#2-milestones) and
  [Task management, section 6](task-management.md#6-milestones) when all tasks
  are complete, evidence is linked, metrics are recorded and the retro is
  conducted.

## 3. Own preset

The completion run uses a **different agent preset** than development: the
development preset of this project is `opencode-go`; the completion run uses a
different preset from `.opencode/oh-my-opencode-slim.json` (for example
`openai`, if configured). The preset used per phase is recorded in the result.

The reason is confirmation bias: if the same models and roles that wrote the
code check their own work, they tend to confirm the development assumptions.
Other models and roles force a second, independent view.

## 4. Instruction template

The following block is the assignment to the completion round. It is handed
over verbatim; insert the identifier of the completed milestone (for example
`M5`) in place of `M<n>`.

```text
Execute the milestone completion run for M<n>. Validate architecture,
security settings, documentation, threat model, observability, database
design and API design and propose simplifications and accelerations without
losing individual services (services are not merged or removed). Create one
equal-rank main task ([epic]) for each point and break it down into sub- and
sub-sub-tasks according to the rules for the smallest possible task
granularity (task-management.md sections 3 and 4). Work through all epics
including stories and tasks fully autonomously. For questions, ask all
sessions via the bus (Council) and follow the majority vote. The workroot
knows the exact rules and procedure.
```

## 5. Task structure

Eight equal-rank main tasks arise without a common root. Each carries `[epic]`
in the title; below it lie `[story]`, then tasks and subtasks. The `--parent`
link carries the hierarchy, as described in
[Task management, section 4](task-management.md#4-task-types-and-hierarchy).
Every leaf fulfils the
[Definition of Ready](task-management.md#3-definition-of-ready-leaf).

| Point | Responsible role | Expected evidence |
| --- | --- | --- |
| Architecture | `oracle` (+ `explorer`) | Assessment, target sketch, ADR draft |
| Security settings | `paladin` (+ `warden`) | Review report, configuration diff |
| Documentation | `chronicler` (governance) | Gap list, updated docs |
| Threat model | `paladin` (+ `skeptic`) | Updated threat model |
| Observability | `warden` + `oracle` | Metric and trace finding |
| Database design | `oracle` | Schema assessment, migration proposal |
| API design | `oracle` | API assessment, contract draft |
| Simplification/acceleration | `oracle` | Proposal list with effort and benefit |

## 6. Autonomy and Council

- The completion round works through all epics fully autonomously, including
  stories and tasks.
- Questions are sent via `bus_send` to `"*"` as described in
  [AGENTS.md, section 0](../AGENTS.md#0-the-orchestrator-does-nothing-itself)
  and [communication.md](communication.md) section 1. Council votes on the
  agent bus are autonomous for the orchestrator.
- The evaluation follows the majority of votes received in time. On a tie or
  zero votes the human decides.
- The workroot is a participant and knows the procedure.

## 7. Findings and completion

Every finding is assigned to a class:

| Class | Meaning | Consequence |
| --- | --- | --- |
| Blocker | Prevents safe or correct operation | Follow-up task in the backlog (mandatory) |
| Improvement | Fixable weakness without acute pressure | Normal task |
| Idea | Possible simplification or acceleration | Normal task, lower priority |

Only blockers are mandatory. Since the milestone is already completed, a
blocker is recorded as a **follow-up task** in the backlog instead of reopening
the milestone. Non-blockers are recorded as normal tasks and do not block.

Every decision from the run is documented as an **ADR** and linked with a
**backlog task** (`[decision]` title prefix, CLI type `task`, linked via
`--doc`; the ADR names the triggering task ID). See
[ADR process](adr/README.md#task-obligation),
[Task management, section 4](task-management.md#4-task-types-and-hierarchy)
and [Task management, section 7](task-management.md#7-evidence).

## 8. Checkpoint and handover

The run follows the existing checkpoint and handover rules in
[AGENTS.md, section 0](../AGENTS.md#0-the-orchestrator-does-nothing-itself):

- **Compact at epic and milestone boundaries:** before a compact the
  orchestrator writes a checkpoint (state per task, commits made, open
  findings, next step) and keeps `docs/uebergabe.md` current. The compact runs
  at the boundary before the next unit begins, not in the middle of a lane.
- **Handover on context loss:** when the context limit is reached, the
  orchestrator writes the handover to `docs/uebergabe.md`, tells the human and
  stops working; see [communication.md](communication.md) section 2.
- The state of the completion run and the next steps are recorded in
  `docs/uebergabe.md` via the governance lane.

## 9. Delimitation

The general Definition of Done in
[AGENTS.md, section 6](../AGENTS.md#6-definition-of-done) stays unchanged.
Post-Finish is an additional level per milestone, not a replacement for the
normal task process.
