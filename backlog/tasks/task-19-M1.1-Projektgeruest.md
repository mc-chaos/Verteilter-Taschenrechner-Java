---
id: TASK-19
title: 'M1.1: Projektgerüst'
status: Done
assignee: []
created_date: '2026-12-11 16:44'
updated_date: '2026-12-11 17:29'
labels: []
milestone: M1
dependencies: []
references:
  - docs/SPECS.md
type: feature
ordinal: 19000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Maven-Multimodul-Gerüst (parent pom.xml; Module backend frontend und gemeinsame SOAP-Vertragsmodule); Package io.github.mcchaos.distributedcalculator; leere Spring-Boot-Apps die unter ./mvnw verify bauen und starten.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 ./mvnw verify exit 0
- [ ] #2 podman compose config validiert die Compose-Datei
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-11 16:55
---
Judge: pass. Beide Abnahmekriterien durch eigenen Lauf bestaetigt (mvnw clean verify Exit 0, podman compose config Exit 0). Vote: review/judge/TASK-19.md
---
<!-- COMMENTS:END -->
