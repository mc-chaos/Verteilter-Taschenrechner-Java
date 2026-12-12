---
id: TASK-2
title: 'M0: Check and document the environment'
status: Done
assignee:
  - fast-generic
created_date: '2026-12-11 13:49'
updated_date: '2026-12-12 02:54'
labels: []
milestone: m-0
dependencies: []
references:
  - docs/tools.md
type: chore
ordinal: 2000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Check the development environment and document the facts.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 JDK 25 (javac und JAVA_HOME) ist geprüft
- [ ] #2 Maven ist geprüft
- [ ] #3 podman 6.2.1 ist geprüft
- [ ] #4 gh-Authentifizierung ist geprüft
- [ ] #5 Netzwerk zu Maven Central ist geprüft
- [ ] #6 Alle Fakten sind in docs/tools.md festgehalten
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
javac, JAVA_HOME, Maven, podman, gh und Netz prüfen und festhalten
<!-- SECTION:PLAN:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-11 14:49
---
Judge: pass. Alle 6 AC in docs/tools.md:119-146 belegt, mvnw-Nachweis konsistent. Vote: review/judge/TASK-2.md
---
<!-- COMMENTS:END -->
