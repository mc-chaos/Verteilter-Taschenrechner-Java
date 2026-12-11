---
id: TASK-7
title: 'M0: Rollentabelle für Java erweitern'
status: Done
assignee:
  - warden
created_date: '2026-12-11 13:50'
updated_date: '2026-12-11 15:42'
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
docs/workflow.md Abschnitt 7 für Java-Artefakte erweitern und Hook prüfen.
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
