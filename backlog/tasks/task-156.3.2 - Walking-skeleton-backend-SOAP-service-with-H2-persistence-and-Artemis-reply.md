---
id: TASK-156.3.2
title: 'Walking skeleton: backend SOAP service with H2 persistence and Artemis reply'
status: To Do
assignee: []
created_date: '2026-12-28T15:54:38Z'
labels: []
milestone: m-7
dependencies:
  - TASK-156.3.1
references:
  - docs/SPECS.md
  - docs/architecture.md
  - docs/adr/ADR-001-h2-instead-of-hbase.md
  - docs/adr/ADR-003-async-soap-with-jms-request-reply.md
  - docs/adr/ADR-008-activemq-artemis.md
parent_task_id: TASK-156.3
type: feature
ordinal: 277000
workflow_history:
  - at: '2026-12-28T15:54:39Z'
    status: To Do
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Walking skeleton backend slice (TASK-156.3.2): backend Spring Boot service exposes the one-way SOAP calculate endpoint from the shared contract computes whole-number arithmetic with BigInteger persists each calculation to H2 publishes replies or error messages with the correlation ID to Artemis queue calculator.results propagates W3C trace context and provides a container image.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Backend exposes the one-way SOAP calculate endpoint and accepts a b operator and the correlation ID SOAP header
- [ ] #2 Backend computes add sub mul div per SPECS calculation rules and persists each accepted calculation to H2
- [ ] #3 Backend publishes result or error reply messages with the correlation ID to Artemis queue calculator.results
- [ ] #4 Backend propagates W3C trace context and includes the correlation ID in its spans
- [ ] #5 Unit and integration tests are green and PR is merged with main synced 0 0
<!-- AC:END -->
