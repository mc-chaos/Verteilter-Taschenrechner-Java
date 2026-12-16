# Review: {{title}}

## Assignment and scope

Review {{task-id}} and the associated diff: {{files-branch-or-pr}}. Besides
the diff also read the affected code, callers, tests and relevant
documentation. Follow the actual data flow and consider the expected load
documented in the project.

## Check categories

- **Bug:** wrong result, crash, edge case or damaged caller.
- **Risk:** security gap, data loss or fragile error handling.
- **Scale:** failure under the expected load, such as races or unbounded
  growth.
- **Missing test:** risky new logic without a test that exposes an error.
- **Speed:** relevant slowdown or measurable effort in a hot path.
- **Lean:** unnecessary code, existing reuse or unjustified abstraction.

## Check rules

- Every finding needs a concrete case: this input or situation leads to this
  wrong result. Without a demonstrable case, no finding.
- Before the report, re-read the affected lines and check callers, boundary
  conditions and evidence against the actual code.
- A `shortcut:` comment with a named boundary and escalation point is a
  documented decision, not a finding. Only if the expected usage already
  exceeds the boundary is it relevant.
- Propose the smallest working fix. No vague requests such as "consider
  refactoring".
- Formulate compactly: one finding per line or clearly separated block. No
  introductions such as "I noticed that …", no hedging and no repetition of
  what the diff already shows.
- Use exact line numbers and write symbol names in backticks. When uncertain,
  ask a real question instead of a finding disguised as a suggestion.
- Every finding contains four parts: **What is this?**, **Problem**, **Fix**
  and **What happens if we leave it?**

## Result and filing

File the vote as a comment in the backlog task; a longer report may
additionally lie under `docs/nachweise/{{task-id}}.md`. Use exclusively the
project schema:

- `pass` — no blocking findings.
- `fail` — at least one concretely demonstrated, still open defect; with
  file, line and evidence.
- `fail-with-conditions` — approval with individually verifiable conditions.

List the check categories and findings compactly. Do not adopt a deviating
verdict schema. If something relevant could not be checked, name it
explicitly.
