---
id: TASK-142
title: Allow the orchestrator to use backlog, backlog.sh and git log
status: To Do
assignee:
  - warden
created_date: '2026-12-26T02:38:35Z'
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
---

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 opencode.jsonc erlaubt dem orchestrator bei bash und shell zusaetzlich 'backlog *', '*backlog.sh*' und 'git log*'; '*' bleibt deny
- [ ] #2 AGENTS.md, docs/workflow.md, docs/quality.md, docs/task-management.md und .githooks/hooks/commit-msg/020-role-write-scope sind konsistent nachgezogen (Rolle orchestrator darf backlog/ via CLI)
- [ ] #3 scripts/backlog.sh liegt im Projekt (vom Workroot kopiert), ist ausfuehrbar und ueber warden committet
<!-- AC:END -->
