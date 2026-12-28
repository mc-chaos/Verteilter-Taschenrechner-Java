---
id: TASK-148
title: 'Template alignment: add missing documentation files and document templates'
status: Done
assignee: []
created_date: '2026-12-28T12:22:04Z'
updated_date: '2026-12-28T13:29:45Z'
field_updated_at:
  status: '2026-12-28T13:29:45.219Z'
  content: '2026-12-28T13:29:45.219Z'
labels: []
dependencies: []
priority: high
type: docs
ordinal: 263000
workflow_history:
  - at: '2026-12-28T12:22:04Z'
    status: To Do
  - at: '2026-12-28T13:29:45Z'
    from: To Do
    status: Done
    checked: {ac: [1, 2, 3, 4]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Alignment with _tpl_Project (2026-12-28). Missing docs files: docs/abnahme.md, docs/agents.md, docs/best-practices-code-dokumentation.md, docs/communication.md, docs/post-finish.md, docs/skills-review.md, docs/threat-model.md. Missing templates under docs/templates/: analyse.md, backlog-config.yml, decision.md, epic.md, frage.md, meilensteine.md, meilenstein.md, pdr.md, planung.md, release.md, spike.md, story.md, task.md, votum.md. Adopt the template files, adapt to the Java project, and link them from docs/index.md.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Missing docs files adopted from the template or omitted with a documented project-specific reason
- [x] #2 docs/templates extended by the 14 missing templates and adapted to Java
- [x] #3 docs/index.md links all new files; relative links and anchors valid
- [x] #4 Docs gates green, CHANGELOG updated, change via branch and PR
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T13:29:45Z

---

Done via PR #135 (merge 468722e, commit e93d9c0 governance). Added 6 English docs (abnahme, agents, best-practices-code-dokumentation, communication, post-finish, threat-model) and 14 Java-adapted templates, updated docs/index.md and CHANGELOG. docs/skills-review.md delivered by TASK-150 (PR #137). check-docs --strict green (573 links/anchors on final main 75ea368).

---
<!-- COMMENTS:END -->
