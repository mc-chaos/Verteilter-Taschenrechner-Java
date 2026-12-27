---
id: TASK-144
title: Migrate the OMO plugin agent permissions to native opencode.jsonc
status: To Do
assignee:
  - warden
created_date: '2026-12-27T11:26:10Z'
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
---

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Baseline vor der Aenderung gesichert; opencode.jsonc traegt fuer jeden Agenten mit permission-Block in .opencode/oh-my-opencode-slim.json agents.<id>.permissions exakt mit dem gesicherten effektiven Array in gleicher Reihenfolge; das alte agent-Objekt ist entfernt
- [ ] #2 In .opencode/oh-my-opencode-slim.json ist bei diesen Agenten nur der Schluessel permission entfernt; alle uebrigen Felder sind unveraendert
- [ ] #3 Regeln/Doku/Hooks/Tests sind angepasst; opencode debug agents nach der Aenderung liefert unter Plugin 3.0.9 ein identisches effektives permissions-Array wie die Baseline; JSONC/JSON gueltig, PR gruen und gemergt
- [ ] #4 Worktree/Branch aufgeraeumt, main sauber
<!-- AC:END -->
