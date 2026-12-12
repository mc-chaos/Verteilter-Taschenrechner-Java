---
id: TASK-6
title: 'M0: Align the agent configuration with the project roles'
status: Done
assignee:
  - warden
created_date: '2026-12-11 13:49'
updated_date: '2026-12-12 09:32'
labels: []
milestone: m-0
dependencies: []
references:
  - .opencode/oh-my-opencode-slim.json
type: chore
ordinal: 6000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Document the alignment of .opencode/oh-my-opencode-slim.json with the actual project skills/roles. Permission blocks are changed only with the human's explicit approval — this task records the change and does not decide it.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 25 verweisende nicht mehr vorhandene Skill-Namen sind identifiziert und dokumentiert
- [x] #2 Fehlende Java-Skills sind benannt
- [x] #3 Abgleich ist dokumentiert
- [x] #4 Keine Änderung an permission-Blöcken ohne ausdrückliche Menschen-Freigabe
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Fehlende Skill-Referenzen bereinigen und Java-Skills zuordnen, Berechtigungsänderungen nur nach Freigabe
<!-- SECTION:PLAN:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-12 09:32
---
Alignment of .opencode/oh-my-opencode-slim.json with project skills (commit 3628a0e).

Removed grants per agent (derived from git show 3628a0e):
- orchestrator: find-skills
- smith: simplify, verification-planning, step-back, rust-best-practices, python-code-style, python-design-patterns, python-performance-optimization, python-configuration, typescript-advanced-types
- prover: verification-planning, deanchor, python-testing-patterns, rf-requests
- warden: bash-linux

Java skills added:
- smith: java-coding-standards, java-junit, java-springboot, java-docs
- prover: java-junit

Validator result: 0 stale skill references (55 skill dirs); JSON valid. Granted Java skills all exist in .agents/skills/.

No permission/allow/deny block changed (commit 3628a0e touched only skill-list lines, +6/-17).

Human approval: explicit "ja".

Note: the task's original count of 25 stale references is per-occurrence from the analysis; the remaining stale count is now 0.
---
<!-- COMMENTS:END -->
