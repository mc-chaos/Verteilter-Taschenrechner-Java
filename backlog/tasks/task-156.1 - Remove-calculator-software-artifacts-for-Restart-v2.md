---
id: TASK-156.1
title: Remove calculator software artifacts for Restart v2
status: Done
assignee: []
created_date: '2026-12-28T15:20:39Z'
updated_date: '2026-12-28T15:49:00Z'
field_updated_at:
  status: '2026-12-28T15:49:00.039Z'
  content: '2026-12-28T15:49:00.039Z'
labels: []
milestone: m-7
dependencies: []
references:
  - docs/SPECS.md
  - docs/PROJECT.md
  - AGENTS.md
  - docs/workflow.md
parent_task_id: TASK-156
type: chore
ordinal: 272000
workflow_history:
  - at: '2026-12-28T15:20:39Z'
    status: To Do
  - at: '2026-12-28T15:21:39Z'
    from: To Do
    status: In Progress
  - at: '2026-12-28T15:49:00Z'
    from: In Progress
    status: Done
    checked: {ac: [1, 2, 3, 4]}
---

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 All calculator software artifacts are deleted on the restart branch while docs ADRs PDRs README AGENTS.md workflow and pipeline rules VERSION and backlog remain
- [x] #2 CI workflows and required checks are green in the reset state without the deleted artifacts
- [x] #3 Documentation and CHANGELOG reflect the reset without dead relative links and codemap artifacts are updated
- [x] #4 PR is merged and main is synced 0 0 with _tpl_Project untouched and pre-existing review/judge files preserved
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Create worktree branch from synced main. 2. Delete calculator artifacts in role-scoped commits (smith prover warden). 3. Align CI workflows and docs/CHANGELOG links and update codemap. 4. Validate open PR watch checks merge sync main 0 0 clean up.
<!-- SECTION:PLAN:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T15:49:00Z

---

Done via PR #145 (merge 2054e65; reset commits 8649be9 smith, eefa2fe prover, 66770ca warden, 761e19b governance, 24feee1 orchestrator). Removed 292 old calculator software files (backend, frontend, contract, operator-service, services, tests, 13 runtime scripts, runtime config, podman-compose.yml, pom.xml/mvnw/.mvn build files, root environment example template) while keeping docs, ADRs, PDRs, README, AGENTS.md, workflow/pipeline/backlog and VERSION. CI guards in ci.yml, osv-scanner.yml and pmd.yml; docs/README/CHANGELOG and codemap updated. Note: TASK-156.2 scaffold was added on the same Restart v2 branch because required checks build-test and Analyze (java-kotlin) need a buildable Java project. PR checks green (30 pass, 2 skip); main synced 0 0; _tpl_Project untouched; pre-existing review/judge files preserved. Local evidence: check-docs --strict 564 links, markdownlint, yamllint, PyYAML, json.tool, git diff --check.

---
<!-- COMMENTS:END -->
