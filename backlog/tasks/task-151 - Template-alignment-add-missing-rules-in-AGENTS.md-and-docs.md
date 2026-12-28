---
id: TASK-151
title: 'Template alignment: add missing rules in AGENTS.md and docs'
status: Done
assignee: []
created_date: '2026-12-28T12:22:06Z'
updated_date: '2026-12-28T13:29:44Z'
field_updated_at:
  status: '2026-12-28T13:29:44.464Z'
  content: '2026-12-28T13:29:44.464Z'
labels: []
dependencies: []
priority: high
type: docs
ordinal: 266000
workflow_history:
  - at: '2026-12-28T12:22:06Z'
    status: To Do
  - at: '2026-12-28T13:29:44Z'
    from: To Do
    status: Done
    checked: {ac: [1, 2, 3]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Rules present in _tpl_Project are missing in Java: Spec before code (AGENTS.md section 5, docs/principles.md section 6), approval of role and permission extensions before implementation (docs/workflow.md section 7), clarification duty before project start (docs/project-start.md), backlog CLI permission of the orchestrator (template AGENTS.md section 0), Agent-Bus/communication doc, Skill review rule. Present: Council, human assignee, X-Forwarded-For. Adopt and adapt the missing rules.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Missing rule texts added or deviations documented with reasons
- [x] #2 AGENTS.md and affected docs/* files are consistent
- [x] #3 CHANGELOG updated; docs gates green
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T13:29:44Z

---

Done via PR #139 (merge 75ea368). Commits d99290a (governance docs), 5ffdb8f (orchestrator AGENTS.md), 3bb76d2 merge. Added rules: spec before code (AGENTS/workflow section 9/principles 6/task-management/project-start), approval of role/permission extensions before implementation (AGENTS/workflow 7), clarification catalogue LSP/MCP/skills review (project-start), skill-review rule (AGENTS/security.md), agent-bus communication + bus_recv, hook name 090-main-commit-guard. Backlog CLI right of orchestrator already present. check-docs --strict (573 links), skills-review-check --strict, markdownlint green.

---
<!-- COMMENTS:END -->
