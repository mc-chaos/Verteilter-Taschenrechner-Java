---
id: TASK-19
title: 'M1.1: Project scaffold'
status: Done
assignee: []
created_date: '2026-12-11 16:44'
updated_date: '2026-12-12 02:54'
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
Maven multi-module scaffold (parent pom.xml; modules backend, frontend and shared SOAP contract modules); package io.github.mcchaos.distributedcalculator; empty Spring Boot apps that build and start under ./mvnw verify.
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
