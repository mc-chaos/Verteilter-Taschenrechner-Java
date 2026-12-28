---
id: TASK-135
title: Replace the SOAP service with a gRPC service
status: Done
assignee: []
created_date: '2026-12-21T20:29:00Z'
updated_date: '2026-12-28T19:58:59Z'
field_updated_at:
  status: '2026-12-28T19:58:59.820Z'
  content: '2026-12-28T19:58:59.820Z'
labels: []
milestone: m-6
dependencies:
  - TASK-134
references:
  - docs/SPECS.md
  - docs/adr/ADR-016-replace-soap-with-grpc.md
type: feature
ordinal: 250000
workflow_history:
  - at: '2026-12-28T19:58:59Z'
    from: To Do
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Directive of the human (2026-12-21): replace the SOAP service with a gRPC service. All Java SOAP components (backend SOAP handler and frontend SOAP client) are migrated to gRPC. The gRPC contract replaces the SOAP WSDL and the service is reachable over gRPC only.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The backend exposes the calculator as a gRPC service and the SOAP endpoint is removed
- [ ] #2 The frontend calls the backend over the gRPC contract instead of SOAP
- [ ] #3 The gRPC contract is versioned in the repository and covered by contract tests
- [ ] #4 All existing checks and tests are green after the migration
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T19:58:59Z

---

Superseded and cancelled under Restart v2 (Workroot TASK-2, human decision 2026-12-28 via TASK-155): milestone m-6 Replace SOAP with gRPC is cancelled/superseded. This gRPC migration was never executed; docs/adr/ADR-016-replace-soap-with-grpc.md does not exist. The Restart v2 walking skeleton uses SOAP per docs/SPECS.md; gRPC will be re-planned later. Closed with status Done per project convention for superseded tasks (TASK-50 option A).

---
<!-- COMMENTS:END -->
