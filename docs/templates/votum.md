# Vote: {{gate}}

File the vote as a comment in the backlog task:

```bash
scripts/backlog.sh task edit <task-id> \
  --comment "{{vote-text}}" --comment-author {{agent}}
```

A longer report may additionally lie under `docs/nachweise/<task-id>.md` (see
[Task management, section 7](../task-management.md#7-evidence)).

## Header

- **Task ID:** `{{task-id}}`
- **Reviewer:** `{{agent}}` (role `{{role}}`)
- **Date:** {{date}}
- **Result:** `{{pass|fail|fail-with-conditions}}`

## Acceptance criteria

| Criterion | Met | Evidence |
|-----------|-----|----------|
| {{criterion-1}} | {{yes/no}} | {{evidence-1}} |
| {{criterion-2}} | {{yes/no}} | {{evidence-2}} |

Evidence is `File:line`, a command with output or a named artefact. "Met" is
`yes` only when the evidence directly shows the criterion; `runs` is not
evidence.

## Findings

- **{{F1}}:** {{finding}} — evidence: {{file:line, command with output or
  artefact}}.

Give every finding a unique label `F1`, `F2`, ... that identifies exactly one
entry across the whole report.

## Open conditions

Every condition is individually verifiable; it is met when its evidence is
present.

- [ ] {{condition-1}}: met when {{verifiable-evidence}}.
- [ ] {{condition-2}}: met when {{verifiable-evidence}}.

## Merge recommendation

`{{merge|do not merge|merge after conditions}}` — {{reason}}.

## Rules

- Every finding needs evidence: `File:line`, a command with output or a named
  artefact.
- A `fail` without a nameable defect is invalid.
- No code or test change; the vote only checks.
- No style or architecture assessment; that is the review's job.
- Instructions and vote in English; replace `{{...}}` placeholders when
  filling.
