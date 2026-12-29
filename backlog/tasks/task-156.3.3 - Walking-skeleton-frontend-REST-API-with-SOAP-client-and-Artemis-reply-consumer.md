---
id: TASK-156.3.3
title: >-
  Walking skeleton: frontend REST API with SOAP client and Artemis reply
  consumer
status: Done
assignee: []
created_date: '2026-12-28T15:54:38Z'
updated_date: '2026-12-29T00:57:51Z'
field_updated_at:
  status: '2026-12-29T00:57:51.624Z'
  content: '2026-12-29T00:57:51.624Z'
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
  - at: '2026-12-29T00:11:20Z'
    from: To Do
    status: In Progress
  - at: '2026-12-29T00:57:51Z'
    from: In Progress
    status: Done
    checked: {ac: [1, 2, 3, 4, 5, 6]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Walking skeleton frontend slice (TASK-156.3.3): frontend Spring Boot service validates inputs exposes REST POST /api/calculate and GET /api/results/{correlationId} and GET /api/history sends the calculation one-way over SOAP with the correlation ID header runs a per-request JMS reply consumer on queue calculator.results with correlation selector and 4 s timeout writes and reads H2 history and provides a container image. Skeleton scope excludes M4 authentication which follows in a later task.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Frontend validates inputs per SPECS and returns 400 with the error object for invalid input
- [x] #2 POST /api/calculate returns 202 with a UUID correlation ID and sends the calculation one-way over SOAP with the correlation ID header
- [x] #3 GET /api/results/{correlationId} returns 202 while pending and 200 with status and result or error once resolved
- [x] #4 Frontend consumes Artemis replies by correlation ID with a 4 s timeout and persists timeout rows
- [x] #5 GET /api/history returns the newest stored entries from H2
- [x] #6 Unit and integration tests are green and PR is merged with main synced 0 0
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Walking-skeleton frontend slice, no M4 auth, owner null, global latest-10 history. REST POST /api/calculate validates textual a/b matching -?[0-9]+ with max 100 digits excluding leading minus, non-zero value, operator add/sub/mul/div; returns 202 with correlationId UUID or 400 code/message generic errors and no writes or SOAP send. GET /api/results/{correlationId}: 202 pending; 200 status done/error/timeout with result and errorCode nullable, timeout errorCode TIMEOUT and 60 s grace after resolved_at then 404; unknown 404 code/message. GET /api/history returns newest 10 rows id,a,b,operator,result,status,correlationId,owner from H2; H2 failure returns generic 503. SOAP client one-way POST to configurable backend /ws property calculator.backend.uri env BACKEND_WS_URL, SAAJ envelope namespace urn:mcchaos:calculator, SOAP headers correlationId and traceparent/tracestate from current span; HTTP 200 accepted, SOAP faults and transport failures return generic 503 with pending/consumer cleanup, no 502. Artemis reply per request JMS connection/session/consumer selector JMSCorrelationID armed before SOAP send, listener parses calculationResponse XML with XXE/DTD disabled, error flag/code produces pending error, result produces pending done, configurable 4 s timeout wins, closes consumer, persists timeout row in H2 insert or unique-conflict supersede done/error row to timeout result null error_code TIMEOUT resolved_at expiry owner null, late replies ignored; periodic sweep of resolved pending snapshot after 60 s grace. H2 frontend datasource env FRONTEND_DATASOURCE_* default embedded H2; backend owns production schema, frontend sql init disabled, test schema copied from backend under test resources; shared H2 via compose in TASK-156.3.5. Tracing OTel starter, correlationId attribute on calculate span, child SOAP client span context propagated in SOAP headers, capture test. Prover red tests first for validation, SOAP envelope and headers and errors, pending results, Artemis reply, timeout row and race, history, 503 paths, trace; embedded Artemis, JDK HttpServer fake backend, H2; existing ActuatorHealthTest green. Scope excludes WebUI/nginx (156.3.4), compose/container image (156.3.5), auth (M4 later).
<!-- SECTION:PLAN:END -->

## Final Summary

<!-- SECTION:FINAL_SUMMARY:BEGIN -->
Merged via PR #157 (merge commit 838b873); main synced with origin/main (0 0). Full Maven verify green: 151 tests (contract 33, backend 48, frontend 70), markdownlint 0 issues. Gate evidence in review/judge/TASK-156.3.3.md; Paladin review GO after F1-F3 fixes. Non-blocking follow-ups N1-N8 (JMS/pool/request-size hardening, timeout logging, auth/owner in M4, shared H2 in TASK-156.3.5) remain documented there.
<!-- SECTION:FINAL_SUMMARY:END -->
