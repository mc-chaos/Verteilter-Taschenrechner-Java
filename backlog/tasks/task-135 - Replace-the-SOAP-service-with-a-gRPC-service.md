---
id: TASK-135
title: Replace the SOAP service with a gRPC service
status: To Do
assignee: []
created_date: '2026-12-21 20:29'
updated_date: '2026-12-21 20:29'
labels: []
milestone: m-6
dependencies:
  - TASK-134
references:
  - docs/SPECS.md
  - docs/adr/ADR-016-replace-soap-with-grpc.md
type: feature
ordinal: 250000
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
