# Template for a milestone

[README](../../README.md) → [docs/index.md](../index.md) →
**templates/meilenstein.md**

This template records the goal, gate evidence and completion of a milestone.
The binding rules are in
[Task management, section 6](../task-management.md#6-milestones) and
[Project start, section 2](../project-start.md#2-milestones).
The milestone table is maintained in
[docs/PROJECT.md](../PROJECT.md#11-milestones).

Run the backlog CLI through the wrapper `scripts/backlog.sh`; it always
operates on the main checkout.

## Fields and title

- **ID:** `{{M1-or-M1.1}}`
- **Title:** `{{milestone-title}}`
- **Status:** `planned` / `active` / `completed` / `cancelled`
- **Target date:** `{{YYYY-MM-DD}}` or `{{open}}`

The ID follows `M<number>` or `M<number>.<number>`. The name used in the CLI is
recorded in the milestone table of
[docs/PROJECT.md](../PROJECT.md#11-milestones) with ID, target and status
after creation.

## Description text

### Goal

{{measurable-milestone-result}}

### Exit criteria

- [ ] {{verifiable-exit-criterion-1}}
- [ ] {{verifiable-exit-criterion-2}}

### Mandatory epics

- [ ] `[epic] {{implementation-epic}}`
- [ ] `[epic] {{test-epic}}`
- [ ] `[epic] {{documentation-epic}}`
- [ ] `[epic] {{review-and-hardening-epic}}`
- [ ] {{project-specific-component-epics-or-none}}

Every piece of work belongs to exactly one milestone. Epics receive
`--milestone`; children are linked via `--parent`. See the
[milestone structure](meilensteine.md).

### Planning check before status `active`

Check each point verifiably; evidence and result are recorded in the milestone
task or in a linked planning record.

- [ ] Every story has at least one task. **Evidence:** {{evidence}}
- [ ] Every task fulfils the Definition of Ready and has an assignee.
  **Evidence:** {{evidence}}
- [ ] The dependency graph is acyclic. **Evidence:** {{evidence}}
- [ ] Exit criteria are formulated for every level. **Evidence:** {{evidence}}

Only after the complete check set the milestone status to `active`. Without
the recorded check the milestone does not become `active`.

### Completion

- **Metrics:** {{result-and-measured-values}}
- **Retro:** {{lessons-and-follow-up-actions}}
- **Gate evidence:** {{links-or-paths-to-evidence}}
- **Completion record:** {{task-comment-or-document}}

A milestone is completed when all assigned epics, stories and tasks are `Done`,
gate evidence is linked, metrics are recorded and the retro is documented. The
complete status and completion rules are in
[Task management](../task-management.md#6-milestones).

## Command

```bash
scripts/backlog.sh milestone add --description "{{milestone-goal}}" \
  --due-date "{{YYYY-MM-DD}}" "{{milestone-title}}"
scripts/backlog.sh milestone list --plain
```

After creation read the assigned ID with
`scripts/backlog.sh milestone list --plain` and update the milestone table in
`docs/PROJECT.md`.
