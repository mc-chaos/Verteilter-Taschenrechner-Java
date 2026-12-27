---
id: TASK-144
title: Migrate the OMO plugin agent permissions to native opencode.jsonc
status: Done
assignee:
  - warden
created_date: '2026-12-27T11:26:10Z'
updated_date: '2026-12-27T11:49:35Z'
field_updated_at:
  status: '2026-12-27T11:49:35.643Z'
  content: '2026-12-27T11:49:35.643Z'
labels: []
dependencies: []
references:
  - opencode.jsonc
  - .opencode/oh-my-opencode-slim.json
type: chore
ordinal: 259000
workflow_history:
  - at: '2026-12-27T11:26:10Z'
    status: To Do
  - at: '2026-12-27T11:49:35Z'
    from: To Do
    status: Done
    checked: {ac: [1, 2, 3, 4]}
---

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Baseline vor der Aenderung gesichert; opencode.jsonc traegt fuer jeden Agenten mit permission-Block in .opencode/oh-my-opencode-slim.json agents.<id>.permissions exakt mit dem gesicherten effektiven Array in gleicher Reihenfolge; das alte agent-Objekt ist entfernt
- [x] #2 In .opencode/oh-my-opencode-slim.json ist bei diesen Agenten nur der Schluessel permission entfernt; alle uebrigen Felder sind unveraendert
- [x] #3 Regeln/Doku/Hooks/Tests sind angepasst; opencode debug agents nach der Aenderung liefert unter Plugin 3.0.9 ein identisches effektives permissions-Array wie die Baseline; JSONC/JSON gueltig, PR gruen und gemergt
- [x] #4 Worktree/Branch aufgeraeumt, main sauber
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-27T11:49:35Z

---

Done via PR #130 (merge d0529b8fdc57ae39b934a4a8974aecee069506c8). Commits: c64fbe7 (warden), 16a6d2f (governance), 285758b (orchestrator). Static equality (62/142/177/91/167) + isolated block/tail proof PASS: block_start=4 prefix_len=4 tail_len=2 tail_ok=True governance_present=False. Governance entry removed per Option a (no effective agent/baseline).

---
<!-- COMMENTS:END -->
