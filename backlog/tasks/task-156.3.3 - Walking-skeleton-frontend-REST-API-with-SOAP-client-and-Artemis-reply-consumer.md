---
id: TASK-156.3.3
title: >-
  Walking skeleton: frontend REST API with SOAP client and Artemis reply
  consumer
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
  - docs/adr/ADR-002-spring-web-services.md
  - docs/adr/ADR-003-async-soap-with-jms-request-reply.md
  - docs/adr/ADR-008-activemq-artemis.md
parent_task_id: TASK-156.3
type: feature
ordinal: 278000
workflow_history:
  - at: '2026-12-28T15:54:39Z'
    status: To Do
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Walking skeleton frontend slice (TASK-156.3.3): frontend Spring Boot service validates inputs exposes REST POST /api/calculate and GET /api/results/{correlationId} and GET /api/history sends the calculation one-way over SOAP with the correlation ID header runs a per-request JMS reply consumer on queue calculator.results with correlation selector and 4 s timeout writes and reads H2 history and provides a container image. Skeleton scope excludes M4 authentication which follows in a later task.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Frontend validates inputs per SPECS and returns 400 with the error object for invalid input
- [ ] #2 POST /api/calculate returns 202 with a UUID correlation ID and sends the calculation one-way over SOAP with the correlation ID header
- [ ] #3 GET /api/results/{correlationId} returns 202 while pending and 200 with status and result or error once resolved
- [ ] #4 Frontend consumes Artemis replies by correlation ID with a 4 s timeout and persists timeout rows
- [ ] #5 GET /api/history returns the newest stored entries from H2
- [ ] #6 Unit and integration tests are green and PR is merged with main synced 0 0
<!-- AC:END -->
