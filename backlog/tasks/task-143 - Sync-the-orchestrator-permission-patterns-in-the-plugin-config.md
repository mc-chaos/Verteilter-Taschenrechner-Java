---
id: TASK-143
title: Sync the orchestrator permission patterns in the plugin config
status: Done
assignee:
  - warden
created_date: '2026-12-26T02:56:05Z'
updated_date: '2026-12-26T03:01:49Z'
field_updated_at:
  status: '2026-12-26T03:01:49.145Z'
  content: '2026-12-26T03:01:49.146Z'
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
  - at: '2026-12-26T03:01:49Z'
    from: To Do
    status: Done
    checked: {ac: [1, 2, 3]}
---

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 .opencode/oh-my-opencode-slim.json erlaubt dem Agenten orchestrator bei bash und shell die Muster 'backlog *', '*backlog.sh*' und 'git log*'; '*' bleibt deny; edit/write/apply_patch fuer backlog/ bleiben gesperrt
- [x] #2 Die Plugin-Config stimmt mit opencode.jsonc ueberein; alle Hooks und PR-Checks sind gruen
- [x] #3 PR gegen main gemergt und TASK-143 Done
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-26T03:01:49Z

---

Done via PR #129 (merge fd79cb5298a42935f95cf93e75fd946301dd5f9d); commit 8eb1aa4. JSON valid, patterns aligned with opencode.jsonc.

---
<!-- COMMENTS:END -->
