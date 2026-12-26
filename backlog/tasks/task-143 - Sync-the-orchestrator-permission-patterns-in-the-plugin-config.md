---
id: TASK-143
title: Sync the orchestrator permission patterns in the plugin config
status: To Do
assignee:
  - warden
created_date: '2026-12-26T02:56:05Z'
labels: []
dependencies: []
references:
  - .opencode/oh-my-opencode-slim.json
  - opencode.jsonc
type: bug
ordinal: 258000
workflow_history:
  - at: '2026-12-26T02:56:06Z'
    status: To Do
---

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 .opencode/oh-my-opencode-slim.json erlaubt dem Agenten orchestrator bei bash und shell die Muster 'backlog *', '*backlog.sh*' und 'git log*'; '*' bleibt deny; edit/write/apply_patch fuer backlog/ bleiben gesperrt
- [ ] #2 Die Plugin-Config stimmt mit opencode.jsonc ueberein; alle Hooks und PR-Checks sind gruen
- [ ] #3 PR gegen main gemergt und TASK-143 Done
<!-- AC:END -->
