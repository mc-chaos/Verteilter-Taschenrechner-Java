---
id: TASK-7
title: 'M0: Extend the role table for Java'
status: Done
assignee:
  - warden
created_date: '2026-12-11 13:50'
updated_date: '2026-12-12 02:54'
labels: []
milestone: m-0
dependencies: []
references:
  - docs/workflow.md
type: chore
ordinal: 7000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Extend docs/workflow.md section 7 for Java artifacts and check the hook.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 docs/workflow.md Abschnitt 7 weist smith pom.xml settings.xml mvnw .mvn/ zu
- [ ] #2 skills-lock.json ist einer Rolle zugeordnet (Vorschlag: governance) und dokumentiert
- [ ] #3 Hook 060-role-write-scope ist auf Konsistenz mit der Tabelle geprüft
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Rollentabelle für Java erweitern, skills-lock.json zuordnen, Hook prüfen
<!-- SECTION:PLAN:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-11 15:35
---
Judge: pass. Alle 3 AK erfüllt: Java-Pfade bei smith, skills-lock.json bei governance, Hook role_paths für alle 6 Rollen deckungsgleich mit Tabelle. Vote: review/judge/TASK-7.md
---
<!-- COMMENTS:END -->
