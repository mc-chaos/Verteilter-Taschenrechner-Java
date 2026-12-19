---
id: TASK-34.7.5.1.1
title: '[bug] Frontend JVM does not trust the IdP certificate'
status: Done
assignee:
  - '@warden'
created_date: '2026-12-14 12:51'
updated_date: '2026-12-14 14:53'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.7.5.1
type: bug
ordinal: 151000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
TlsProbe against https://idp:8443/auth/v1/oidc/certs inside the frontend container on calc-net fails with SSLHandshakeException: PKIX path building failed. The frontend JVM cacerts contain no step-ca root and the frontend service in podman-compose.yml mounts no IDP_ROOT_CA (unlike idp-bootstrap and operator-service).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 the frontend trusts the IdP certificate without disabling verification
- [x] #2 TlsProbe against https://idp:8443/auth/v1/oidc/certs succeeds in the frontend container
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-14 12:55
---
Fix: scripts/frontend-truststore.sh builds a combined PKCS12 truststore (jlink cacerts + step-ca root) under secrets/frontend/; podman-compose.yml mounts it read-only into the frontend and selects it via JDK_JAVA_OPTIONS (verification stays on). compose-up.sh regenerates it on up/start/restart. The root is folded into the store instead of a separate mount. Proof: TlsProbe https://idp:8443/auth/v1/oidc/certs in frontend -> status=200 (was PKIX path building failed, exit 1); discovery via https://localhost:8443 -> 200; /api/session -> 401.
---

author: warden
created: 2026-12-14 13:36
---
Follow-up: the same PKIX failure hit backend and the four operator services (JWKS fetch from https://idp:8443). scripts/frontend-truststore.sh is now a wrapper around scripts/service-truststore.sh, which maps services to their jlink runtime and writes secrets/frontend/truststore.pkcs12 and secrets/backend/truststore.pkcs12. podman-compose.yml mounts the store read-only into backend and operator-add/sub/mul/div (tmpfs /run/secrets, JDK_JAVA_OPTIONS, SELinux :z), verification stays on. Proof per container (backend, operator-add/sub/mul/div): TlsProbe https://idp:8443/auth/v1/oidc/certs -> status=200, no PKIX. Discovery 200, /api/session 401, /api/calculate -> 403 Forbidden (auth layer; no 503 anymore), no PKIX/JWK errors in the service logs. A calculation with a valid session is not verifiable without a browser.
---

author: orchestrator
created: 2026-12-14 14:53
---
Nachweis (Auftrag): TlsProbe https://idp:8443/auth/v1/oidc/certs -> status=200 im Frontend-Container sowie in backend/operator-add/sub/mul/div (Task-Kommentar #2). Verifikation bleibt aktiv (Truststore aus jlink-cacerts + step-ca-Root, read-only). AC1+AC2 damit belegt.
---
<!-- COMMENTS:END -->
