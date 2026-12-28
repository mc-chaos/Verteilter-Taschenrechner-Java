---
id: TASK-156.3.1
title: 'Walking skeleton: SOAP contract DTOs and hand-maintained WSDL'
status: Done
assignee: []
created_date: '2026-12-28T15:54:33Z'
updated_date: '2026-12-28T20:16:16Z'
field_updated_at:
  status: '2026-12-28T20:16:16.815Z'
  content: '2026-12-28T20:16:13.444Z'
labels: []
milestone: m-7
dependencies:
  - TASK-156.2
references:
  - docs/SPECS.md
  - docs/architecture.md
  - docs/concept.md
  - docs/adr/ADR-002-spring-web-services.md
  - docs/adr/ADR-003-async-soap-with-jms-request-reply.md
modified_files:
  - >-
    contract/src/main/java/io/github/mcchaos/distributedcalculator/contract/CalculationContract.java
  - >-
    contract/src/main/java/io/github/mcchaos/distributedcalculator/contract/CalculationRequest.java
  - >-
    contract/src/main/java/io/github/mcchaos/distributedcalculator/contract/CorrelationHeader.java
  - contract/src/main/resources/ws/calculator.wsdl
  - contract/pom.xml
  - >-
    contract/src/test/java/io/github/mcchaos/distributedcalculator/contract/CalculationContractTest.java
  - >-
    contract/src/test/java/io/github/mcchaos/distributedcalculator/contract/CalculationRequestTest.java
  - >-
    contract/src/test/java/io/github/mcchaos/distributedcalculator/contract/CorrelationHeaderTest.java
  - >-
    contract/src/test/java/io/github/mcchaos/distributedcalculator/contract/CalculatorWsdlTest.java
  - CHANGELOG.md
  - docs/architecture.md
  - codemap.md
  - contract/codemap.md
parent_task_id: TASK-156.3
type: feature
ordinal: 276000
workflow_history:
  - at: '2026-12-28T15:54:34Z'
    status: To Do
  - at: '2026-12-28T20:04:20Z'
    from: To Do
    status: In Progress
  - at: '2026-12-28T20:16:13Z'
    checked: {ac: [1, 2, 3, 4]}
  - at: '2026-12-28T20:16:16Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Walking skeleton contract slice (TASK-156.3.1): one-way SOAP operation calculate(a b operator) with namespace urn:mcchaos:calculator request element calculationRequest correlation ID SOAP header and hand-maintained WSDL versioned in the repository; message DTOs shared by frontend and backend; unit tests under contract/src/test.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Contract module defines the one-way SOAP request DTO with a and b and operator plus the correlation ID SOAP header under namespace urn:mcchaos:calculator
- [x] #2 Hand-maintained WSDL is versioned in contract and matches the request elements and header
- [x] #3 Unit tests cover the contract DTO constants and WSDL consistency
- [x] #4 PR is green and merged with main synced 0 0
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Prover: red tests under contract/src/test for contract DTO/header constants and WSDL consistency. Smith: contract message DTOs and correlation ID SOAP header plus hand-maintained WSDL under contract/src/main/resources. Governance: README/CHANGELOG/docs as needed. Orchestrator: codemap. Validate with ./mvnw -B -ntp verify; PR with green checks, merge, main synced 0 0.
<!-- SECTION:PLAN:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T20:16:13Z

---

Done via PR #151 (merge 870e459; commits 555d1c6 prover tests, 37df694 smith production, 8a099cc governance docs, 827df90 orchestrator codemap). contract defines CalculationContract OPERATION calculate and CORRELATION_HEADER correlationId, JAXB CalculationRequest (a, b, operator) and CorrelationHeader under urn:mcchaos:calculator, hand-maintained WSDL contract/src/main/resources/ws/calculator.wsdl for one-way calculate with SOAP address http://backend:8082/ws, and jakarta.xml.bind-api in contract/pom.xml. Evidence: red ./mvnw -B -ntp -pl contract test exit 1 before implementation; green contract 21 tests; ./mvnw -B -ntp verify exit 0 (contract 21, backend 5, frontend 5); markdownlint exit 0; check-docs --strict exit 0 (564 links); PR checks green; four DevSkim false-positive threads on XML namespace URI constants replied and resolved; main synced 0 0. Reload gate: src/test permission alignment becomes effective only after confirmed host reload; prover-authored tests were placed via a transitional write-capable role (TASK-156.2 analogy), no runtime claim.

---
<!-- COMMENTS:END -->

## Final Summary

<!-- SECTION:FINAL_SUMMARY:BEGIN -->
Contract slice adds the shared one-way SOAP request DTOs, correlation ID SOAP header and hand-maintained WSDL with unit tests for constants, DTOs and WSDL consistency. Verified by red/green contract tests and full Maven verify; PR #151 merged, main synced 0 0. Follow-ups: backend and frontend slices consume the contract; host reload still needed for prover src/test permissions.
<!-- SECTION:FINAL_SUMMARY:END -->
