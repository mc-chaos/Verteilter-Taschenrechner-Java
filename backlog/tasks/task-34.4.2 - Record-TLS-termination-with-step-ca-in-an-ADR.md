---
id: TASK-34.4.2
title: '[decision] Record TLS termination with step-ca in an ADR'
status: Done
assignee:
  - '@governance'
created_date: '2026-12-12 21:22'
updated_date: '2026-12-12 22:34'
labels: []
milestone: m-4
dependencies: []
documentation:
  - docs/adr/ADR-011-step-ca-tls-termination.md
parent_task_id: TASK-34.4
type: task
ordinal: 67000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: one accepted ADR records TLS termination for M4.

Scope: the ADR records step-ca as its own container with a JWK provisioner
and without ACME. The ADR records short-lived leaf certificates of about 24
hours. The ADR records renewal via `step ca renew --daemon --exec "nginx -s reload"`
inside the webui container. The ADR records that nginx remains the TLS
terminator. The ADR records port 8443 instead of port 443 because
`cap_drop: ALL` without `NET_BIND_SERVICE` forbids binding below 1024. The
ADR records the reload pitfall because nginx caches certificates and an
expired certificate is otherwise served silently. The task links the ADR
file via `--doc` and the ADR names TASK-34.4.2 back.

Out of scope: implementation of the step-ca container and of certificate
issuance and renewal belongs to story 34.7. ACME is out of scope. Port 443
is out of scope. Disabling certificate verification is out of scope and
invariant I6 and invariant I8 remain binding.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The ADR file exists under docs/adr/ following the naming pattern of the ADR index.
- [x] #2 The ADR has the status accepted.
- [x] #3 The ADR names TASK-34.4.2 as its triggering task.
- [x] #4 The ADR is linked in the ADR index in docs/adr/README.md.
- [x] #5 The ADR records step-ca as a dedicated container with a JWK provisioner without ACME and with leaf certificates of about 24 hours.
- [x] #6 The ADR records renewal through step ca renew --daemon --exec "nginx -s reload" with nginx as the TLS terminator on port 8443.
<!-- AC:END -->
