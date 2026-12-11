---
id: TASK-5
title: 'M0: Projekt-Dokument und ADRs schreiben'
status: Done
assignee:
  - documenter
created_date: '2026-12-11 13:49'
updated_date: '2026-12-11 15:26'
labels: []
milestone: m-0
dependencies: []
references:
  - docs/PROJECT.md
type: docs
ordinal: 5000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
docs/PROJECT.md und ADRs für die zentralen Technologieentscheidungen anlegen.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 docs/PROJECT.md enthält die Technologietabelle (Java 25 Maven Wrapper Spring Boot 4.2.0 Spring Web Services 5.1.0 ActiveMQ Artemis 2.57.0 H2 2.5.252 podman compose OTel Collector)
- [ ] #2 ADRs dokumentieren H2 statt HBase Spring Web Services statt CXF JMS Request-Reply scratch+jlink mit Spike Dispatch-Naht für M3 und /otlp/ ohne Authentifizierung als Demo-Risiko
- [ ] #3 Jede ADR nennt Entscheidung und Alternativen
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Technologietabelle und ADRs für H2, Spring WS, JMS Request-Reply, scratch+jlink-Spike, Dispatch-Naht und Demo-Risiko /otlp/ schreiben
<!-- SECTION:PLAN:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-11 15:21
---
Judge: pass. Alle 3 AK erfüllt: Technologietabelle, 8 ADRs im Vorlagenformat mit TASK-5/Alternativen, ADR-Index aktualisiert; markdownlint Exit 0, 17/17 Links ok. Vote: review/judge/TASK-5.md
---
<!-- COMMENTS:END -->
