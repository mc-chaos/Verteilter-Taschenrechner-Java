---
id: TASK-150
title: 'Template alignment: skills, review register and agent configuration'
status: To Do
assignee: []
created_date: '2026-12-28T12:22:05Z'
labels: []
dependencies: []
priority: high
type: chore
ordinal: 265000
workflow_history:
  - at: '2026-12-28T12:22:06Z'
    status: To Do
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Alignment with _tpl_Project (2026-12-28). 28 of 74 template skills are missing in .agents/skills: agent-bus, architecture-blueprint-generator, audit-integrity, bash-linux, bash-scripting, breakdown-epic-pm, breakdown-feature-prd, breakdown-test, ci-cd-security, codeql, create-architectural-decision-record, create-implementation-plan, dependabot, editorconfig, fedora-linux-triage, github-actions-hardening, multi-stage-dockerfile, prd, repo-standardizer, rf-requests, secret-scanning, security-review, structured-autonomy-generate, structured-autonomy-implement, structured-autonomy-plan, test-gap-audit, threat-model-analyst, verification-planning. skills-lock.json is 24571 bytes (template 27799). docs/skills-review.md and scripts/skills-review-check.sh are missing. Native agents (5) and top-level slim agents lack chronicler/documenter (template has 7); AGENTS.md says documentation is run by chronicler; governance was dropped during the OMO migration (TASK-144). Note: permission changes need human approval before implementation. bus-watcher plugin is present.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Missing template skills reviewed and adopted or omitted with a documented project-specific reason
- [ ] #2 skills-lock.json updated; hashes match the files
- [ ] #3 docs/skills-review.md review register added and checked with scripts/skills-review-check.sh
- [ ] #4 chronicler/documenter agent configuration restored as in the template (permission change approved by the human first)
<!-- AC:END -->
