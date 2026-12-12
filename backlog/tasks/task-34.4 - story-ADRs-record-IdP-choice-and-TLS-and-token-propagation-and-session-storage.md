---
id: TASK-34.4
title: >-
  [story] ADRs record IdP choice and TLS and token propagation and session
  storage
status: To Do
assignee:
  - governance
created_date: '2026-12-12 15:38'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
  - docs/architecture.md
documentation:
  - docs/adr/
parent_task_id: TASK-34
type: task
ordinal: 38000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: the architecture decisions for M4 as accepted ADRs under docs/adr/.

Decisions to record:
- IdP choice: Kanidm as a small alternative to Keycloak is under evaluation; the comparison of both candidates ends here. The IdP runs in compose.
- TLS termination with step-ca as its own container (smallstep), JWK provisioner without ACME, short-lived leaf certificates (about 24 h), renewal via 'step ca renew --daemon --exec "nginx -s reload"' inside the webui container; nginx remains the TLS terminator; port 8443 instead of 443 because of cap_drop: ALL.
- Token propagation in the service-to-service path over SOAP and JMS, including the operator services.
- Where the session is stored.
- How the OTLP endpoint is protected.

Facts: authentication and authorization apply to every component, service-to-service included. The login page of the IdP is accepted. Each ADR names the triggering task ID back.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 An ADR names the chosen IdP and the rejected alternatives
- [ ] #2 An ADR records TLS termination with step-ca and a dev CA and port 8443
- [ ] #3 An ADR records how tokens travel in the service-to-service path over SOAP and JMS
- [ ] #4 An ADR records where the session is stored
- [ ] #5 An ADR records how the OTLP endpoint is protected
- [ ] #6 Every ADR is accepted and names its triggering task ID
<!-- AC:END -->
