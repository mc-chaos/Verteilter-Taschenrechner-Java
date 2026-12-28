---
id: TASK-142
title: Allow the orchestrator to use backlog, backlog.sh and git log
status: Done
assignee:
  - warden
created_date: '2026-12-26T02:38:35Z'
updated_date: '2026-12-26T02:51:43Z'
field_updated_at:
  status: '2026-12-26T02:51:43.866Z'
  content: '2026-12-26T02:51:43.866Z'
labels: []
dependencies: []
references:
  - opencode.jsonc
  - AGENTS.md
  - docs/workflow.md
type: chore
ordinal: 257000
workflow_history:
  - at: '2026-12-26T02:38:36Z'
    status: To Do
  - at: '2026-12-26T02:51:43Z'
    from: To Do
    status: Done
    checked: {ac: [1, 2, 3]}
---

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 opencode.jsonc erlaubt dem orchestrator bei bash und shell zusaetzlich 'backlog *', '*backlog.sh*' und 'git log*'; '*' bleibt deny
- [x] #2 AGENTS.md, docs/workflow.md, docs/quality.md, docs/task-management.md und .githooks/hooks/commit-msg/020-role-write-scope sind konsistent nachgezogen (Rolle orchestrator darf backlog/ via CLI)
- [x] #3 scripts/backlog.sh liegt im Projekt (vom Workroot kopiert), ist ausfuehrbar und ueber warden committet
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-26T02:51:43Z

---

Done via PR #128 (merge b8ba75599d19282244a2ee5ef6cc4bd41f7272f1). Commits: 5a52263 (warden, config/hook/scripts/backlog.sh), d7de4d5 (governance, docs+CHANGELOG), f462a7a (orchestrator, AGENTS.md). All PR checks green; merged to main.

---
<!-- COMMENTS:END -->
