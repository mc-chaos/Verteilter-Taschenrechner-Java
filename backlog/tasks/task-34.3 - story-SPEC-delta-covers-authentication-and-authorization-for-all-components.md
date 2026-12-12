---
id: TASK-34.3
title: '[story] SPEC delta covers authentication and authorization for all components'
status: To Do
assignee:
  - governance
created_date: '2026-12-12 15:38'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
  - docs/PROJECT.md
documentation:
  - docs/SPECS.md
parent_task_id: TASK-34
type: task
ordinal: 37000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: the specification delta in docs/SPECS.md for M4.

Content: Non-Goals, FR-22, NFR-18, the actor section, section 10 open points, plus new requirements for authentication, authorization, multi-user, TLS and OTLP protection.

Facts:
- Every component authenticates, service-to-service included (WebUI, frontend, backend, operator services, OTLP endpoint).
- Authorization follows a role model with Admin and User1 and User2.
- Multi-user is intended; the history needs a per-user assignment plus a schema change (today ORDER BY id DESC LIMIT 10, FR-18).
- TLS via step-ca as its own container with JWK provisioner without ACME and short-lived leaf certificates (about 24 h); nginx remains the TLS terminator on port 8443.
- The OTLP endpoint must be protected as well.
- The spec is authoritative for product behaviour; code that deviates is a finding.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 docs/SPECS.md marks non-goals that M4 removes or narrows
- [ ] #2 FR-22 and NFR-18 are added and traceable
- [ ] #3 The actor section names authenticated users and service identities
- [ ] #4 Section 10 open points is updated for the remaining questions
- [ ] #5 New requirements cover authentication and authorization and multi-user and TLS and OTLP protection
- [ ] #6 Traceability links every new requirement to an M4 story
<!-- AC:END -->
