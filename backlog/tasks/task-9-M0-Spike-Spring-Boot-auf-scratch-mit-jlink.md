---
id: TASK-9
title: 'M0: Spike - Spring Boot on scratch with jlink'
status: Done
assignee:
  - warden
created_date: '2026-12-11 13:50'
updated_date: '2026-12-12 02:54'
labels: []
milestone: m-0
dependencies: []
references:
  - docs/architecture.md
type: spike
ordinal: 9000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Minimal Spring Boot service as a jlink runtime on scratch for the feasibility check.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Minimaler Spring-Boot-Dienst läuft als jlink-Laufzeit auf scratch
- [ ] #2 CA-Zertifikate Zeitzone Locale und beschreibbares /tmp sind nachgewiesen
- [ ] #3 Ergebnis ist dokumentiert (bei negativem Ergebnis Wechsel auf JRE-Image)
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
jlink-Laufzeit auf scratch mit Spring Boot 4 spiken und Ergebnis dokumentieren
<!-- SECTION:PLAN:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-11 16:35
---
Judge: fail-mit-Auflagen. /tmp tmpfs prerequisite undocumented; plain run fails, --tmpfs reproduces /health. Vote: review/judge/TASK-9.md
---

author: judge
created: 2026-12-11 16:40
---
Judge (final): pass. A1 geschlossen: --tmpfs /tmp dokumentiert (Containerfile:1, architecture.md:92-93), Lauf mit tmpfs reproduziert, ACs #1-#3 erfüllt. Vote: review/judge/TASK-9.md
---
<!-- COMMENTS:END -->
