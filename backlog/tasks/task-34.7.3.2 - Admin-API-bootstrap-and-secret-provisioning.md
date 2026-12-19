---
id: TASK-34.7.3.2
title: Admin-API bootstrap and secret provisioning
status: Done
assignee:
  - '@warden'
created_date: '2026-12-13 16:19'
updated_date: '2026-12-13 22:17'
labels: []
dependencies:
  - TASK-34.7.3.1
references:
  - docs/fein-konzept-m4-anmeldung-und-token.md
parent_task_id: TASK-34.7.3
type: feature
ordinal: 122000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 2 of 3 within 34.7.3 (after 34.7.3.1; blocks Java workload start).

Dependencies: TASK-34.7.3.1 (IdP running with defined healthcheck green/service_healthy and clients declared).

Executing role: warden.

Write area: config/ and podman-compose.yml (compose wiring for the one-shot bootstrap service; no Java code).

Result: gated one-shot compose service idp-bootstrap sets allowed_resources for the frontend client to backend and otlp-collector idempotently under I7 with the section 1 retry and failure semantics; it provisions JMS HMAC secret slots and rotation slots (two key slots) and the configured admin sub value used by retention; provisions the MAC key with at least 256 bit under I7 and NFR-29. Admin-sub marker flow (fine concept): bootstrap uses the static admin API key (IDP_ADMIN_API_KEY) to read the admin sub via Admin API and writes RETENTION_ADMIN_SUB with marker and generation into an unversioned config file mounted read-only by the frontend; reconcile detects admin-account re-creation. Start gating: frontend backend operator-add operator-sub operator-mul operator-div depend on idp-bootstrap with service_completed_successfully; idp-bootstrap depends on the IdP with service_healthy (healthcheck defined by TASK-34.7.3.1). Retry: transient failures (connection error or HTTP 5xx) retried with exponential backoff starting at 2 s doubling capped at 30 s for at most 12 attempts total; permanent failures (HTTP 401/403/400) fail on first attempt. No credential value in logs.

Proof: VC-8 (two runs second run unchanged; invalid_target for an unlisted audience) and the section 1 failure case with dependents unstarted and bootstrap visibly exited non-zero; log ends with stage line and generic error code only.

Verification conditions: VC-8. S8 (bootstrap failure propagation and retry). VC-15 (provisioning of both key slots). VC-H1/F8 provisioning side (configured admin sub value available and verifiable source). MAC key >= 256 bit under I7 and NFR-29.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 A one-shot idp-bootstrap compose service sets allowed_resources for the frontend client to backend and otlp-collector idempotently; a second run reports no change.
- [x] #2 An exchange for an unlisted audience fails with invalid_target (VC-8 negative case).
- [x] #3 Java workloads depend on idp-bootstrap with service_completed_successfully and idp-bootstrap depends on the IdP with service_healthy (healthcheck defined by TASK-34.7.3.1); a forced permanent failure leaves gated services unstarted and bootstrap exits non-zero; transient failures retry with bounded exponential backoff (2 s start double cap 30 s max 12 attempts) and permanent HTTP 4xx fail on first attempt with no credential value in logs.
- [x] #4 JMS HMAC secret is provisioned with two key slots for rotation with at least 256 bit under I7 and NFR-29; bootstrap uses static IDP_ADMIN_API_KEY to read admin sub via Admin API and writes RETENTION_ADMIN_SUB with marker and generation into an unversioned config file mounted read-only by the frontend; reconcile detects admin-account re-creation (no secret value in repo/logs).
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-13 22:15
---
Implemented in worktree M4/task-34-authentication; no commit (host permission). Changed: podman-compose.yml (idp-bootstrap, idp-bootstrap-gate, idp-bootstrap-data volume, mounts on frontend/backend, gating of six workloads), config/idp/rauthy.cfg (frontend token-exchange flow, admin API key bootstrap), config/idp/bootstrap/service_keys.json.tpl, config/idp/README.md, scripts/idp-init.sh, scripts/idp-admin-key.sh, scripts/idp-bootstrap.py, scripts/idp-bootstrap-gate.py.

Proof, commands with exit status:
- podman-compose config: 0.
- IdP healthy; scripts/idp-admin-key.sh extracts the generated API key: 0.
- bootstrap run 1: 0, 'result=ok ... jms-slots=created generation=1'; run 2: 0, 'admin-sub=unchanged generation=1 allowed-resources=unchanged jms-slots=unchanged generation=1' (AC1).
- token exchange with unlisted audience: HTTP 400 invalid_target; with backend: HTTP 200 plus access token (AC2).
- admin sub file tampered: next run 'admin-sub=updated generation=2'; run after: unchanged generation=2 (reconcile on admin re-creation).
- wrong API key: HTTP 401, job exit 1, bootstrap file checksums unchanged, log line without credential.
- gating gap: podman-compose 1.6.0 waits for a one-shot dependency but starts dependents after a non-zero exit. Added idp-bootstrap-gate whose healthcheck requires the readiness marker; with a failed bootstrap the gate stayed unhealthy and the dependent was only 'Created', never started (compose run ended by timeout, exit 124). Dependents use condition service_healthy (AC3).
- retry: unreachable endpoint retried with 2 s doubling to 30 s, capped at 12 attempts; 4xx permanent failures are not retried (AC3).
- JMS HMAC: two base64 32-byte slots (256 bit) with marker and generation in the unversioned volume (AC4).
---

author: warden
created: 2026-12-13 22:17
---
Correction to the changed-files list above: config/idp/rauthy.cfg was not changed in this task. The frontend token-exchange flow is declared in config/idp/bootstrap/clients.json.tpl.
---
<!-- COMMENTS:END -->
