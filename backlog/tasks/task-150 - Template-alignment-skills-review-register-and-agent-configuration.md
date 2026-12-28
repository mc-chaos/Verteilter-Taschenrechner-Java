---
id: TASK-150
title: 'Template alignment: skills, review register and agent configuration'
status: Done
assignee: []
created_date: '2026-12-28T12:22:05Z'
updated_date: '2026-12-28T14:46:52Z'
field_updated_at:
  status: '2026-12-28T14:46:52.783Z'
  content: '2026-12-28T14:46:52.783Z'
labels: []
dependencies: []
priority: high
type: chore
ordinal: 265000
workflow_history:
  - at: '2026-12-28T12:22:06Z'
    status: To Do
  - at: '2026-12-28T13:29:44Z'
    from: To Do
    status: In Progress
    checked: {ac: [1, 2, 3]}
  - at: '2026-12-28T14:46:52Z'
    from: In Progress
    status: Done
    checked: {ac: [4]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Alignment with _tpl_Project (2026-12-28). 28 of 74 template skills are missing in .agents/skills: agent-bus, architecture-blueprint-generator, audit-integrity, bash-linux, bash-scripting, breakdown-epic-pm, breakdown-feature-prd, breakdown-test, ci-cd-security, codeql, create-architectural-decision-record, create-implementation-plan, dependabot, editorconfig, fedora-linux-triage, github-actions-hardening, multi-stage-dockerfile, prd, repo-standardizer, rf-requests, secret-scanning, security-review, structured-autonomy-generate, structured-autonomy-implement, structured-autonomy-plan, test-gap-audit, threat-model-analyst, verification-planning. skills-lock.json is 24571 bytes (template 27799). docs/skills-review.md and scripts/skills-review-check.sh are missing. Native agents (5) and top-level slim agents lack chronicler/documenter (template has 7); AGENTS.md says documentation is run by chronicler; governance was dropped during the OMO migration (TASK-144). Note: permission changes need human approval before implementation. bus-watcher plugin is present.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Missing template skills reviewed and adopted or omitted with a documented project-specific reason
- [x] #2 skills-lock.json updated; hashes match the files
- [x] #3 docs/skills-review.md review register added and checked with scripts/skills-review-check.sh
- [x] #4 chronicler/documenter agent configuration restored as in the template (permission change approved by the human first)
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T13:29:44Z

---

AC1-3 done via PR #137 (merge 61f9bd0; commits db37e36 warden hook, d9b8292 governance, 4fb7768 warden lock, 4a62d13/bd... merge). 28 template skills byte-identical adopted (89 total), skills-lock.json 89 entries, docs/skills-review.md 89 passed, paladin security review overall PASS; skills-review-check --strict green; check-docs --strict green; devskim green after TASK-153. OPEN AC4: chronicler/documenter agent configuration (opencode.jsonc native permissions and top-level .opencode/oh-my-opencode-slim.json agents/skills) not changed — needs express human approval before implementation (TASK-152).

---

author: orchestrator
created: 2026-12-28T14:46:52Z

---

TASK-150 AC4 completed via PR #141 (merge dc6e14a; commits f852809 warden config, 88d078f governance docs/CHANGELOG). Express human approval TASK-152 A obtained 2026-12-28 before implementation. opencode.jsonc: top-level agents chronicler and documenter (default deny; read/glob/grep/ast_grep_search; edit/write/apply_patch without path scoping, write boundary via role hook; bus_*; 10-skill whitelist; chronicler additionally context7_*/gh_grep_* and shell only git add*/git commit*/scripts/backlog.sh*; documenter no shell; browser/subagent deny). .opencode/oh-my-opencode-slim.json: top-level agents.documenter/chronicler skills_add 8; five missing skills added to both presets opencode-go and free; models unchanged. docs/agents.md and CHANGELOG updated. JSONC/JSON validation and check-docs --strict green; PR checks green. Reload gate: runtime availability of chronicler/documenter only after confirmed host reload; no runtime claim.

---
<!-- COMMENTS:END -->
