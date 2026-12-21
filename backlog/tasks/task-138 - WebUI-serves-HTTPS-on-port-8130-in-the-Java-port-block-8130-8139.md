---
id: TASK-138
title: WebUI serves HTTPS on port 8130 in the Java port block 8130-8139
status: To Do
assignee: []
created_date: '2026-12-21 20:29'
labels: []
milestone: m-6
dependencies: []
references:
  - docs/SPECS.md
  - docs/adr/ADR-011-step-ca-tls-termination.md
type: feature
ordinal: 253000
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
