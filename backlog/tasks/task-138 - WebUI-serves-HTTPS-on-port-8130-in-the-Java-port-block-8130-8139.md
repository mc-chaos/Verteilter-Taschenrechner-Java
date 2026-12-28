---
id: TASK-138
title: WebUI serves HTTPS on port 8130 in the Java port block 8130-8139
status: Done
assignee: []
created_date: '2026-12-21T20:29:00Z'
updated_date: '2026-12-28T19:59:00Z'
field_updated_at:
  status: '2026-12-28T19:59:00.343Z'
  content: '2026-12-28T19:59:00.343Z'
labels: []
milestone: m-6
dependencies: []
references:
  - docs/SPECS.md
  - docs/adr/ADR-011-step-ca-tls-termination.md
type: feature
ordinal: 253000
workflow_history:
  - at: '2026-12-28T19:59:00Z'
    from: To Do
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Directive of the human (2026-12-21): unified port assignment confirms the Java block 8130-8139 with the WebUI on port 8130. The WebUI access is encrypted with HTTPS/TLS on the WebUI port. The stack uses ports only from the assigned block.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The WebUI is reachable over HTTPS on port 8130 with a valid TLS certificate
- [ ] #2 The TLS termination uses the project certificate trust anchor and reloads after renewal
- [ ] #3 All published stack ports lie within the Java block 8130-8139
- [ ] #4 Unencrypted HTTP access to the WebUI port is not possible
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T19:59:00Z

---

Superseded and cancelled under Restart v2 (Workroot TASK-2, human decision 2026-12-28 via TASK-155): milestone m-6 Replace SOAP with gRPC is cancelled/superseded. This task was never executed; docs/adr/ADR-016-replace-soap-with-grpc.md does not exist. Any still-valid HTTPS/port requirement remains in docs/SPECS.md and ADR-011 and will be re-planned in M7. Closed with status Done per project convention for superseded tasks (TASK-50 option A).

---
<!-- COMMENTS:END -->
