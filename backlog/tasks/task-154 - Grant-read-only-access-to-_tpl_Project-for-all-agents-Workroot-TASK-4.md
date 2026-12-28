---
id: TASK-154
title: Grant read-only access to _tpl_Project for all agents (Workroot TASK-4)
status: Done
assignee: []
created_date: '2026-12-28T14:46:38Z'
updated_date: '2026-12-28T14:53:01Z'
field_updated_at:
  status: '2026-12-28T14:53:01.887Z'
  content: '2026-12-28T14:53:01.887Z'
labels: []
dependencies: []
priority: high
type: chore
ordinal: 269000
workflow_history:
  - at: '2026-12-28T14:46:39Z'
    status: To Do
  - at: '2026-12-28T14:46:45Z'
    from: To Do
    status: In Progress
  - at: '2026-12-28T14:53:01Z'
    from: In Progress
    status: Done
    checked: {ac: [1, 2, 3]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Workroot TASK-4, human approval 2026-12-28: append four permission rules at the END of every agents.<id>.permissions list in opencode.jsonc (last matching rule wins): external_directory allow, edit deny, write deny, apply_patch deny for resource ~/opencode/opencode-slim-test/_tpl_Project/*. All current agents (judge, orchestrator, smith, prover, warden, chronicler, documenter). _tpl_Project itself is not touched; shell rules stay unchanged; read/env rules stay untouched. Runtime effect only after confirmed host reload.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Every top-level agent in opencode.jsonc ends its permissions list with the four approved rules (external_directory allow; edit/write/apply_patch deny for ~/opencode/opencode-slim-test/_tpl_Project/*)
- [x] #2 opencode.jsonc parses valid JSONC and an effective-permission check (last match wins) proves allow for external_directory and deny for edit, write and apply_patch on _tpl_Project paths for all agents
- [x] #3 CHANGELOG updated; PR/CI green and merged; local main synced 0 0; reload gate respected
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Warden appends the four approved permission rules at the end of every agents.<id>.permissions list in opencode.jsonc; governance updates CHANGELOG; validation via JSONC parse and effective-permission simulation; PR, checks, merge, sync 0 0; backlog Done.
<!-- SECTION:PLAN:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T14:53:01Z

---

Done via PR #143 (merge e9d287d; commits 5e49ff0 warden permissions, 4af05f0 governance docs/CHANGELOG). opencode.jsonc: all 7 top-level agents (judge, orchestrator, smith, prover, warden, chronicler, documenter) end their permissions list with the four approved rules (external_directory allow; edit/write/apply_patch deny for ~/opencode/opencode-slim-test/_tpl_Project/*; last rule wins). JSONC parse OK; effective check allow/deny/deny/deny for _tpl_Project/AGENTS.md for every agent; env/read and shell rules unchanged; _tpl_Project untouched externally. CHANGELOG Changed + docs/agents.md updated; check-docs --strict (574 links), markdownlint green; PR checks green; main sync 0 0. Reload gate: effective only after confirmed host reload; no runtime claim.

---
<!-- COMMENTS:END -->
