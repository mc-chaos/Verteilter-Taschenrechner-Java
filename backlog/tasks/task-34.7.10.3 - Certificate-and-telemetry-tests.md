---
id: TASK-34.7.10.3
title: Certificate and telemetry tests
status: Done
assignee:
  - '@prover'
created_date: '2026-12-13 16:17'
updated_date: '2026-12-14 14:42'
labels: []
dependencies:
  - TASK-34.7.1
  - TASK-34.7.2
  - TASK-34.7.8
  - TASK-34.7.9
  - TASK-34.7.5
references:
  - docs/fein-konzept-m4-historie-und-tests.md
parent_task_id: TASK-34.7.10
type: feature
ordinal: 119000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 3 of 4 within 34.7.10 (follows its dependencies; independent of 34.7.10.1/34.7.10.2 except shared environment).

Dependencies: TASK-34.7.1 and TASK-34.7.2 (HTTPS entry point and dev CA; other lane). TASK-34.7.8 (authenticated collector; other lane). TASK-34.7.9 (browser token/OTLP path; other lane). TASK-34.7.5 (resource server validation for token rejection checks; other lane).

Executing role: prover.

Write area: tests/ only.

Result: CERT and OTLP checks of the design with the dev CA pinned. Certificate chain and expiry are checked without globally disabling verification. Also covers token-negative checks API-2 (expired token rejected) and API-6 (missing token rejected).

Proof: green run of this subtask recorded as evidence in the task (command plus output or report file under docs/nachweise/TASK-34.7.10.3.md linked from the task). Evidence includes API-2 and API-6 results.

Verification conditions: CERT and OTLP design checks; API-2 API-6. Supports acceptance that browser tests check certificate chain and expiry and do not disable verification globally.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 CERT tests verify certificate chain and expiry with the dev CA pinned and without globally disabling verification.
- [x] #2 OTLP tests verify the authenticated telemetry path per design (positive and negative cases as defined by OTLP checks).
- [x] #3 API-2 proves an expired token is rejected and API-6 proves a missing token is rejected on protected paths.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: prover
created: 2026-12-14 09:50
---
Prover report 2026-12-14: blocked before start. Dependency TASK-34.7.9 is open (container To Do because subtask TASK-34.7.9.3 'Collector audience consistency' is To Do). The OTLP negative case (AC#2) depends on that collector audience consistency. No tests written, no files changed, task stays To Do. Other dependencies are Done (34.7.1, 34.7.2, 34.7.8, 34.7.5). TASK-34.7.10.2 is In Progress but is not a dependency of this task; its runtime-environment blockers (WebUI/frontend not serving the branch state, IdP 502) may also affect the shared environment for CERT/OTLP/API runs.
---

created: 2026-12-14 14:42
---
Prover report 2026-12-14: tests written and green.

Dependency note: TASK-34.7.9 is still marked To Do as a container, but all its subtasks (34.7.9.1, 34.7.9.2, 34.7.9.3) are Done; the orchestrator confirmed 34.7.9.3 Done, so the technical dependency is satisfied.

New files (tests/security/): cert_telemetry.sh (CERT-1..4, OTLP-1..3), api_token_checks.sh and src/m4/SecurityTokenChecks.java (API-2, API-6), run.sh, README.md.

Command: bash tests/security/run.sh
Exit: 0
Result: CERT 8 PASS, OTLP 4 PASS, API 7 PASS, 0 FAIL, 0 SKIP.

CERT (dev CA pinned, verification never disabled): CERT-1 HTTPS 200 with --cacert step-ca root; CERT-2 same request without pin fails (curl exit 60); CERT-3 chain validates to dev CA, leaf valid, lifetime 86460 s (about 24 h), wrong CA rejected, chain rejected at notAfter+1h as expired; CERT-4 IdP discovery through nginx with issuer https://localhost:8443/auth/v1/ (nginx verifies the IdP upstream against the step-ca root).
OTLP (otelcol_receiver_accepted_spans): OTLP-1 valid otlp-collector token accepted (200, +1); OTLP-2a invalid token dropped (401, +0); OTLP-2b missing token dropped (401, +0); OTLP-3 API access token (audience backend) dropped at /otlp/ (401, +0).
API (frontend harness, in-memory H2, local test issuer): API-2 expired token rejected 401 on /api/history and /api/results/{id}; API-6 no token rejected 401 on both paths with no history disclosed; counter-checks: valid token 200 on history and 404 on unknown result id.

Limits: OTLP deltas assume no concurrent telemetry producer; certificate renewal is a 24 h daemon cycle and is not observed (short lifetime and validity window are checked instead).

No files outside tests/ changed. No commit, no push.
---
<!-- COMMENTS:END -->
