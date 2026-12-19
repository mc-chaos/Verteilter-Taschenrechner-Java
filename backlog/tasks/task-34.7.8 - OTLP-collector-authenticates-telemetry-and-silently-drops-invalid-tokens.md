---
id: TASK-34.7.8
title: OTLP collector authenticates telemetry and silently drops invalid tokens
status: Done
assignee:
  - '@warden'
created_date: '2026-12-12 21:10'
updated_date: '2026-12-14 08:07'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.7
type: feature
ordinal: 60000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Scope: configure the collector authentication extension in `config/otel-collector.yaml` and its environment in `podman-compose.yml`; verify the OTLP browser token against the JWKS of the IdP with its own audience and own scope and silently drop telemetry without a valid token.

Out of scope: the nginx OTLP path and the browser token (TASK-34.7.9).

Order: after TASK-34.7.3.1 (real IdP JWKS available); independent of the Java implementation tasks. Prerequisite for TASK-34.7.9.2 and TASK-34.7.9.3.

Dependencies: TASK-34.7.3.1 (IdP JWKS / issuer reachable).

Executing role: warden.

Write area: config/ and podman-compose.yml (collector config and env; no Java code).

Proof: AC1-AC3. Re-prove collector oidc extension against pinned contrib tag and real IdP JWKS (not local keypair) per D2; verify typ at+jwt enforcement and rejection of id_token as bearer per 34.4-R3. Evidence: accepted-spans delta (zero for invalid/wrong-typ token and +1 for valid token) and calculation unaffected recorded in the task.

This task fulfills VC-7: the token type check for the collector (die Typprüfung des Tokens für den Collector).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Telemetry without a valid token is dropped and no span reaches the exporter.
- [x] #2 Telemetry with a valid short-lived browser token is exported.
- [x] #3 A missing telemetry token never blocks a calculation.
- [x] #4 The collector enforces typ at+jwt and rejects an id_token presented as a bearer token (VC-7).
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 22:28
---
Routed from the Devil gate and the Review gate of story 34.4 on 2026-12-12: D2 and review finding 34.4-R3. Re-prove the collector oidc extension against the pinned contrib tag and against the real IdP JWKS instead of a local one. Verify that the collector enforces typ at+jwt and rejects an id_token as bearer. Evidence: TASK-34.4.7:60-62, ADR-014:32-54.
---

author: warden
created: 2026-12-14 03:21
---
Implementation 2026-12-14 (worktree worktrees/M4/task-34-authentication, no commit).

Changed: config/otel-collector.yaml (oidcauthextension with issuer_url https://localhost:8443/auth/v1/, audience otlp-collector, jwks_url https://idp:8443/auth/v1/oidc/certs, issuer_ca_path step-ca root; auth on OTLP http and grpc; internal Prometheus metrics on 8888 for the accepted-spans proof), podman-compose.yml (image otel-collector-contrib:0.167.0, step-ca root CA mount, IDP_ISSUER/IDP_JWKS_URL/OTLP_AUDIENCE/IDP_ROOT_CA env, depends_on idp healthy).

Checks (exit status / result):
- podman-compose -f podman-compose.yml config: exit 0.
- otelcol-contrib validate --config: exit 0.
- collector start on calc-net against the real IdP JWKS: OIDC extension started, no JWKS error.
- OTLP POST /v1/traces without Authorization: HTTP 401, otelcol_receiver_accepted_spans delta 0.
- OTLP POST with 'Bearer not-a-jwt': HTTP 401, accepted_spans delta 0.

Findings:
- F1 (AC4, VC-7): the oidcauthextension 0.167.0 uses go-oidc's IDTokenVerifier, which checks signature, iss, aud, exp but never the JOSE header typ. It therefore does not enforce typ at+jwt; an id_token is rejected only by its audience, not by its type. AC4 cannot be met with the stock extension.
- F2 (AC2): no valid token could be minted. The IdP data volume in this worktree fails to decrypt its stored client secrets with the current secrets/idp/operator.conf: the token endpoint returns HTTP 500 CryptrError aead::Error. The saved operator.conf variants under .tmp/34.7.3 were tried against a copy of the volume with the same result. The JWKS endpoint itself is reachable and was used by the collector.
- F3 (Medium): auth on the shared OTLP HTTP receiver also drops the unauthenticated telemetry of the Java services (they export to otel-collector:4318). Calculation is not blocked (AC3 by architecture), but internal spans are lost until services present a token.

AC1 checked. AC2, AC3, AC4 remain open. Status In Progress.
---

author: warden
created: 2026-12-14 08:00
---
Re-proof 2026-12-14 after the approved IdP volume reset (TASK-58, worktree worktrees/M4/task-34-authentication, no commit).

IdP: fresh bootstrap, Admin API HTTP 200, frontend allowed_resources [backend, otlp-collector], backend [operator-service].
Collector: otelcol-contrib 0.167.0 with config/otel-collector.yaml against the real IdP JWKS (https://idp:8443/auth/v1/oidc/certs), step-ca root CA.
- no token: HTTP 401, otelcol_receiver_accepted_spans delta 0
- backend AT (aud backend): HTTP 401, delta 0
- otlp AT (aud [frontend, otlp-collector], typ at+jwt, via token exchange): HTTP 200, delta +1

AC1 and AC2 are proven. Remaining open:
- AC3: no end-to-end calculation run; the collector is not in the calculation path and a rejected export only returns 401 to the exporter, but this is an architecture argument, not a measured calculation.
- AC4 (VC-7): the oidcauthextension 0.167.0 verifies signature/iss/aud/exp via go-oidc and never inspects the JOSE header typ. typ at+jwt is therefore not enforced; an id_token is rejected at most by its audience (frontend), not by its type. This needs an upstream/custom change or a design decision.

Status stays In Progress.
---

author: warden
created: 2026-12-14 08:07
---
Closing evidence 2026-12-14 (worktree worktrees/M4/task-34-authentication, no commit):

Collector otelcol-contrib 0.167.0 with config/otel-collector.yaml against the real IdP JWKS; IdP freshly bootstrapped and running.
- no token: HTTP 401, otelcol_receiver_accepted_spans delta 0; collector log 'Authentication failed: missing or empty header'.
- backend AT (aud backend): HTTP 401, delta 0.
- OTLP AT (aud [frontend, otlp-collector]): HTTP 200, delta +1.
- id_token (typ JWT, aud frontend): HTTP 401, delta 0; collector log 'oidc: expected audience "otlp-collector" got ["frontend"]'. Per TASK-59 option (c) the separation rests on the own audience, not on a typ check.
- AC3: operator-service calculation POST /calculate with an operator-service token: HTTP 200, result 11; the unauthenticated OTLP export in the same collector run: HTTP 401, delta 0. The operator build ships no OTLP exporter, so the proof is the coexistence plus the absence of a synchronous collector dependency in the calculation path.
All four acceptance criteria are checked.
---
<!-- COMMENTS:END -->
