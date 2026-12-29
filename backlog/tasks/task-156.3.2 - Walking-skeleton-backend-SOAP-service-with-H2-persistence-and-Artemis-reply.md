---
id: TASK-156.3.2
title: 'Walking skeleton: backend SOAP service with H2 persistence and Artemis reply'
status: Done
assignee: []
created_date: '2026-12-28T15:54:38Z'
updated_date: '2026-12-29T00:06:19Z'
field_updated_at:
  status: '2026-12-29T00:06:19.881Z'
  content: '2026-12-29T00:06:17.637Z'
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
modified_files:
  - >-
    contract/src/main/java/io/github/mcchaos/distributedcalculator/contract/CalculationContract.java
  - >-
    contract/src/main/java/io/github/mcchaos/distributedcalculator/contract/CalculationResponse.java
  - >-
    contract/src/test/java/io/github/mcchaos/distributedcalculator/contract/CalculationContractTest.java
  - >-
    contract/src/test/java/io/github/mcchaos/distributedcalculator/contract/CalculationResponseTest.java
  - backend/pom.xml
  - backend/src/main/resources/application.yml
  - backend/src/main/resources/schema.sql
  - >-
    backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/calculation/CalculationService.java
  - >-
    backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/calculation/CalculationRepository.java
  - >-
    backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/reply/ReplyPublisher.java
  - >-
    backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/ws/CalculationEndpoint.java
  - >-
    backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/ws/WebServiceConfig.java
  - >-
    backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/ws/GenericFaultResolver.java
  - >-
    backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/ws/OneWayMessageDispatcherServlet.java
  - >-
    backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/ws/ProtocolException.java
  - >-
    backend/src/test/java/io/github/mcchaos/distributedcalculator/backend/SoapCalculationIntegrationTest.java
  - >-
    backend/src/test/java/io/github/mcchaos/distributedcalculator/backend/TracePropagationIntegrationTest.java
  - >-
    backend/src/test/java/io/github/mcchaos/distributedcalculator/backend/calculation/CalculationServiceTest.java
  - >-
    backend/src/test/java/io/github/mcchaos/distributedcalculator/backend/reply/ReplyPublisherTest.java
  - >-
    backend/src/test/java/io/github/mcchaos/distributedcalculator/backend/ws/WebServiceConfigMessageFactoryTest.java
  - CHANGELOG.md
  - README.md
  - docs/architecture.md
  - docs/observability.md
  - codemap.md
  - contract/codemap.md
  - backend/codemap.md
  - review/judge/TASK-156.3.2.md
parent_task_id: TASK-156.3
type: feature
ordinal: 277000
workflow_history:
  - at: '2026-12-28T15:54:39Z'
    status: To Do
  - at: '2026-12-28T20:27:18Z'
    from: To Do
    status: In Progress
  - at: '2026-12-29T00:06:17Z'
    checked: {ac: [1, 2, 3, 4, 5]}
  - at: '2026-12-29T00:06:19Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Walking skeleton backend slice (TASK-156.3.2): backend Spring Boot service exposes the one-way SOAP calculate endpoint from the shared contract computes whole-number arithmetic with BigInteger persists each calculation to H2 publishes replies or error messages with the correlation ID to Artemis queue calculator.results propagates W3C trace context and provides a container image.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Backend exposes the one-way SOAP calculate endpoint and accepts a b operator and the correlation ID SOAP header
- [x] #2 Backend computes add sub mul div per SPECS calculation rules and persists each accepted calculation to H2
- [x] #3 Backend publishes result or error reply messages with the correlation ID to Artemis queue calculator.results
- [x] #4 Backend propagates W3C trace context and includes the correlation ID in its spans
- [x] #5 Unit and integration tests are green and PR is merged with main synced 0 0
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Worktree branch M7/task-156.3.2-backend-soap from synced main 75587fe.
2. Contract extension: CalculationResponse JAXB DTO with result and errorCode under urn:mcchaos:calculator, plus CalculationContract constants RESPONSE_ELEMENT, ERROR_FLAG_PROPERTY, TRACEPARENT_HEADER and TRACESTATE_HEADER; WSDL stays the one-way calculate contract.
3. Prover drafts tests under tests/task-156.3.2-draft (contract response DTO and constants; backend calculation rules, H2 persistence, Artemis reply envelope, SOAP endpoint, trace propagation) and smith places them mechanically into contract/src/test and backend/src/test until host reload is confirmed.
4. Smith implements backend slice: Spring WS one-way endpoint at /ws consuming CalculationRequest and correlation header; BigInteger arithmetic with zero-operand rejection, truncating division and defensive divisor guard; H2 schema on startup and persistence; Artemis reply XML payload to calculator.results with JMSCorrelationID, error flag property and 4 s TTL; W3C trace context extraction and calculate span with correlationId attribute.
5. Governance updates CHANGELOG.md and architecture/observability docs; codemaps updated; red/green evidence and ./mvnw -B -ntp verify green; PR checks; merge; cleanup; sync 0 0; TASK-156.3.2 Done.
6. Skeleton scope note: M4 authentication is excluded, so owner is nullable and stored NULL for now; status done/error and resolved_at are stored as per target schema.
<!-- SECTION:PLAN:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-29T00:06:17Z

---

Done via PR #155 (merge 147e8ce; commits ae4dd9d prover tests, dc2aa09 smith contract/backend, 44416d5 governance docs, fd19bf2 orchestrator codemaps, 1067181 judge vote, 5cee36f prover trace-id DevSkim fix, f209ece judge line wrap). Implementation: one-way SOAP calculate at /ws with hand-maintained WSDL, contract constants and CalculationResponse DTO; BigInteger rules, truncation toward zero, zero operand INVALID_OPERAND, defensive DIVISION_BY_ZERO guard, FR-34 no backend operand-length validation; H2 schema and done/error persistence with unique correlation_id; Artemis XML calculationResponse reply to calculator.results with JMSCorrelationID, boolean error property and 4 s TTL; W3C traceparent/tracestate continuation in calculate span with correlationId attribute and reply publish inside the span; generic SOAP client/server faults without internals; hardened 1 MB SAAJ message factory with XXE/parameter-entity/XInclude guard tests. Verification: ./mvnw -B -ntp verify exit 0 (/tmp/opencode/task-156.3.2-final-verify2.log): contract 33, backend 48, frontend 5, 0 failures/errors/skipped; red evidence /tmp/opencode/task-156.3.2-red.log and red2.log; markdownlint exit 0; scripts/check-docs.sh --strict exit 0 (564 links/anchors). Review: paladin initial NO-GO on F1/F2/F3, fixes verified with GO; remaining F4-F11 documented as follow-ups/deferrals outside walking-skeleton scope. Judge gate vote in review/judge/TASK-156.3.2.md: conditional PASS AC1-AC4; condition A1 (PR, green checks, main sync 0 0) now satisfied. CI: 32 checks pass/skipped; 13 DevSkim false-positive threads replied and resolved. Main synced origin/main...main 0 0; worktree and branch cleaned up.

---
<!-- COMMENTS:END -->

## Final Summary

<!-- SECTION:FINAL_SUMMARY:BEGIN -->
Implemented and merged backend SOAP walking skeleton (PR #155): one-way calculate at /ws, H2 persistence, Artemis reply with 4 s TTL, W3C trace continuation, generic client/server faults and 1 MB SAAJ/XXE hardening; tests green contract 33/backend 48/frontend 5, docs checks green, paladin GO and judge condition met. Follow-ups F4-F11 remain for later hardening tasks.
<!-- SECTION:FINAL_SUMMARY:END -->
