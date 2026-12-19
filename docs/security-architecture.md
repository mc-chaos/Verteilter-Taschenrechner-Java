# Security architecture and threat model

[README](../README.md) → [docs/index.md](index.md) →
**security-architecture.md**

This document describes how the distributed calculator is secured
and which threats remain. It is the product security view. The
internal rules for agents and contributors are in
[security.md](security.md), the public reporting policy is
[SECURITY.md](../SECURITY.md), and the structural view is
[architecture.md](architecture.md).

## 1. Purpose and scope

- Covers the architecture parts named by TASK-40.12: WebUI/nginx,
  frontend, backend, operator services, H2, Artemis and the OTel
  collector. The IdP, step-ca and the cleanup job are covered as
  supporting components.
- Sources are `podman-compose.yml`, the nginx configuration under
  `services/webui/`, `config/otel-collector.yaml`, the ADRs and
  the M4 design documents listed in section 6.
- A control that rests on a design decision rather than on
  runtime proof is attributed to the design document and not
  presented as proven behaviour.

## 2. Assets and trust boundaries

Protected assets:

- user credentials at the IdP and the issued access, ID and
  refresh tokens,
- the opaque session cookie and the server-side BFF session,
- the calculation history in H2 with its owner attribution,
- the reply messages on Artemis,
- the OTLP telemetry and its tokens,
- private keys: the step-ca provisioner key, the TLS leaves, the
  IdP encryption key and the JMS HMAC secret,
- availability of the calculation.

Trust boundaries and the authentication on each:

| ID | Boundary | Authentication |
|----|----------|----------------|
| TB1 | browser to nginx | public HTTPS; session cookie or bearer token |
| TB2 | nginx to frontend | mutual TLS (ADR-015) |
| TB3 | frontend to backend | mutual TLS plus exchanged user token |
| TB4 | backend to operator services | mutual TLS plus service token |
| TB5 | workloads to H2 | per-workload database credentials |
| TB6 | workloads to Artemis | broker credentials plus reply MAC |
| TB7 | browser to OTLP collector | bearer token, audience `otlp-collector` |
| TB8 | nginx to IdP | verified server TLS against step-ca |
| TB9 | workloads to step-ca and secrets | file permissions and dedicated UIDs |

```text
browser
  | TB1 HTTPS :8443
  v
webui (nginx) --TB8--> idp (Rauthy)
  | TB2 mTLS
  v
frontend (BFF session holder)
  | TB3 mTLS + exchanged token        | TB5 JDBC
  v                                  v
backend                            h2
  | TB4 mTLS + service token         | TB6 JMS
  v                                  v
operator-*                         artemis
browser --TB7 bearer--> /otlp/ --> otel-collector
webui, frontend, backend, operator-* --TB9--> step-ca / secrets
```

## 3. Component security architecture

| Component | Transport | Authentication | Authorization | Data and secrets |
|-----------|-----------|----------------|---------------|------------------|
| WebUI/nginx | TLS 1.2/1.3 on 8443, leaf from step-ca; mTLS client to frontend | server certificate; client leaf to the frontend | path allow-list; IdP admin paths answered with 403 | static UI only; CSP and `X-Frame-Options: DENY`; provisioner key unreadable for nginx |
| frontend | HTTPS on 8080 with `client-auth: need` (mTLS profile) | BFF session cookie or bearer token | CSRF token; session and role checks; bearer `aud` exactly `frontend` | tokens only in the server-side session; H2 role `FRONTEND_CALC`; client secret from `secrets/idp/frontend.conf` |
| backend | HTTPS on 8082 with mTLS | exchanged user token | `iss`, `exp`, `aud` `backend`, `typ` `at+jwt`, non-empty `sub`; owner from `sub` | SAAJ message factory with 1 MB limit; HMAC-signed replies; owner H2 credentials; client secret from `secrets/idp/backend.conf` |
| operator services | HTTPS on 8082 with mTLS | service token | `aud` `operator-service`, scope `operator.invoke`, assigned `azp`; `sub` not evaluated | stateless; operator selected by `CALCULATOR_OPERATOR`; no IdP client secret mounted |
| H2 | TCP server mode, no TLS | database credentials per workload | SQL grants per role; triggers for the frontend role | `h2-data` volume; no published port |
| Artemis | TCP, no TLS/mTLS | broker credentials from the operator environment | reply MAC verified by the frontend | no user token in the broker; `artemis-data` volume |
| OTel collector | HTTP OTLP on 4318/4317 | OIDC `oidcauthextension` | audience `otlp-collector`; no scope; no `typ` check | invalid exports silently dropped; metrics port 8888 internal only |
| IdP | HTTPS behind nginx | OIDC clients and user login | OIDC paths only; admin paths blocked | read-only `rauthy.cfg`, `secrets/idp/` mounts; `idp-data` volume |
| step-ca | HTTPS on 9000 | JWK provisioner | leaf issuance for the named workloads | CA password in `secrets/step-ca/`; provisioner key in `secrets/provisioner/`, read by the renewal daemon only |
| cleanup job | outbound only: H2, IdP token endpoint | own OIDC client `cleanup-job` | own H2 role `CLEANUP_CALC`; no user context | `secrets/idp/cleanup.conf` as the only IdP client secret; bootstrap data and truststore read-only; dry-run by default |

### 3.1 Notes on the controls

- **Token validation (FR-48, invariant I2).** Every Java resource
  server verifies the signature against the IdP JWKS, `iss`,
  `exp`, its own audience and `typ: at+jwt`. An `id_token` is
  never accepted as a bearer token. The OTel collector is the
  documented exception: its extension checks no token type, so
  an `id_token` is kept out by the endpoint's own audience,
  which an `id_token` cannot carry (TASK-59 option (c), R3).
- **Readable access tokens (TASK-128).** The IdP must issue access
  tokens as signed, readable JWTs carrying the `roles` claim. Role
  detection is fail-closed: an opaque or JWE access token cannot be
  read for roles, so the frontend invalidates the session and
  redirects to the login page with a return URL. Opaque or JWE
  access token deployments are therefore not supported.
- **mTLS scope (ADR-015).** Mutual TLS covers nginx to frontend,
  frontend to backend and backend to operator services. It is
  CA-level: it proves "a certificate of this CA", not a specific
  workload, so workload identity stays with the token layer
  (R4).
- **Uncovered hops (ADR-015).** Services to the IdP use verified
  server TLS plus the OAuth client secret. The OTLP export is
  plain HTTP authenticated by the OIDC audience. H2 and Artemis
  have no client-certificate authentication (R1, R2, R9).
- **Container hardening (`podman-compose.yml`).** Every service
  runs with a read-only root filesystem, `cap_drop: ALL`,
  `no-new-privileges` and a non-root user. `/tmp` is a hardened
  tmpfs, except that code execution from `/tmp` stays at the
  engine default for the Java services (R10).
- **Provisioning jobs.** `db-init` creates the restricted database
  roles and triggers, `idp-bootstrap` sets `allowed_resources`, the
  retention admin subject and the JMS HMAC slots. Both are one-shot
  jobs, and their readiness gates keep dependents from starting on
  failure (`podman-compose.yml`).
- **Management surface.** `health` stays exposed without
  authentication on a separate management port that nginx does
  not route and compose does not publish; `info` is not exposed
  over the web. This is the documented FR-40 exception for the
  status-only probe (R12).

## 4. Threat model

### 4.1 Method and reading

Each architecture part is examined with the STRIDE categories.
Only threats with a concrete path in this stack are listed. A
control is named with the source that implements or decides it.
The residual risks carry unique labels `R1` to `R13`, defined once
in section 5; component-specific residual notes stay in their
table row.

### 4.2 WebUI / nginx

| Threat | Category | Control | Residual risk |
|--------|----------|---------|---------------|
| Forged client address towards the IdP | Spoofing | `idp-proxy.conf` overwrites `X-Forwarded-For` with the real peer and drops `Forwarded` | none known |
| Reaching IdP admin APIs through the proxy | Elevation | explicit `403` locations for admin paths, `404` fallback below `/auth/` (`nginx.conf`) | none known |
| OTLP flood with a captured token | Denial of service | `limit_req` 20 r/s, burst 40, `429` before the collector | many source addresses share the per-address limit |
| TLS downgrade or weak ciphers | Information disclosure | TLS 1.2 and 1.3 only, session tickets off | none known |
| Clickjacking or script injection on the own UI | Tampering | CSP and `X-Frame-Options: DENY` scoped to the static location | the IdP page keeps Rauthy's own headers |
| Reading the step-ca provisioner key | Information disclosure | key mounted for the renewal daemon only; the nginx user cannot read it | R6 |

### 4.3 Frontend

| Threat | Category | Control | Residual risk |
|--------|----------|---------|---------------|
| Session theft through script | Spoofing | `HttpOnly`, `Secure`, `SameSite=Lax` cookie; tokens never in browser storage | script running in the page still acts in the session |
| CSRF on state-changing calls | Tampering | synchronizer token on calculate, logout and OTLP-token requests | none known |
| Replayed token from another audience | Spoofing | bearer path demands exactly `frontend` and rejects `otlp-collector`; `iss`, `exp`, `typ`, `sub` checked | token theft from a client remains |
| Stale roles after a role change | Elevation | session destroyed on role change or issuer mismatch | none known |
| Refresh race or session fixation | Elevation | serialized refresh, in-flight marker, lock on the session identity, 8 h absolute cap | R7 |
| Reading foreign history through the DB role | Information disclosure | server-side read predicate `owner = sub`, admin rule as role check | R13 |

### 4.4 Backend

| Threat | Category | Control | Residual risk |
|--------|----------|---------|---------------|
| Unexchanged or foreign token | Spoofing | requires `aud` `backend`, `typ` `at+jwt`, `iss`, `exp` and a non-empty `sub` | none known |
| Owner spoofing in the SOAP body | Tampering | owner taken from the token `sub` only; the body carries operands and operator | none known |
| XXE, entity expansion, oversized SOAP | Denial of service, information disclosure | SAAJ factory with 1 MB limit; DTD and external entities refused; guard tests | parser flags are not settable inside SAAJ |
| Forged result reply | Tampering | HMAC-SHA256 over correlation ID, error flag and payload; constant-time check at the frontend | R2 |
| Direct database tampering | Tampering | the backend owns the schema; credentials from the operator environment | R1 |

### 4.5 Operator services

| Threat | Category | Control | Residual risk |
|--------|----------|---------|---------------|
| Calling with a user token | Spoofing, elevation | `aud` `operator-service`, scope `operator.invoke`, assigned `azp`; mTLS | none known |
| Arbitrary operator or target URL | Tampering | operator chosen by `CALCULATOR_OPERATOR`; URLs allow-listed; no user input in routing | none known |
| Slow or hanging calls | Denial of service | 1 s connect and read timeout | the 2 s worst case stays below the 4 s reply budget |

### 4.6 H2

| Threat | Category | Control | Residual risk |
|--------|----------|---------|---------------|
| Network access from another container | Spoofing | per-workload credentials; no published port | R1, R9 |
| Frontend writing arbitrary rows | Tampering | restricted role with triggers; only timeout rows for its own correlation IDs | R1 |
| Reading other users' rows | Information disclosure | application-level read predicate, not a database row policy | R13 |

### 4.7 Artemis

| Threat | Category | Control | Residual risk |
|--------|----------|---------|---------------|
| Injecting a forged reply | Spoofing, tampering | broker credentials plus HMAC; the frontend discards unverified replies | R2 |
| Reading replies in transit | Information disclosure | no user token on the hop; only a bound MAC value | R2 |
| Replaying a reply | Tampering | unique correlation ID, 4 s TTL, armed-consumer binding | none known |
| Credentials leaking through the dead-letter queue | Information disclosure | the dead-letter queue holds only the bound MAC, no secret | none known |

### 4.8 OTel collector

| Threat | Category | Control | Residual risk |
|--------|----------|---------|---------------|
| Forged telemetry | Spoofing | OIDC extension verifies signature, issuer, audience and expiry against the IdP JWKS | R3 |
| `id_token` presented as bearer token | Elevation | audience `otlp-collector` cannot be carried by an `id_token` | R3 |
| Using the OTLP token as an API token | Elevation | the frontend bearer path rejects any token carrying `otlp-collector` | none known |
| Exhausting the collector | Denial of service | nginx rate limit; no host port published | R9 |
| Telemetry leaking confidential data | Information disclosure | no secrets in logs; invalid exports dropped | telemetry content is caller-controlled |

### 4.9 IdP

| Threat | Category | Control | Residual risk |
|--------|----------|---------|---------------|
| Admin API reachable from outside | Elevation | nginx blocks the admin paths | none known |
| Proxy header spoofing | Spoofing | single trusted-proxy source; nginx overwrites the forwarded address | none known |
| Secret leakage | Information disclosure | unversioned `secrets/idp/` tree, read-only mounts, `operator.conf` as environment file | host compromise |
| Account takeover | Spoofing | IdP login with proof of work; credential handling stays at the IdP | R8 |

### 4.10 step-ca

| Threat | Category | Control | Residual risk |
|--------|----------|---------|---------------|
| Provisioner key theft | Elevation | own UID and mode 0400; only the renewal daemon can read it | R5 |
| CA impersonation | Spoofing | the truststore contains only the step-ca root for client authentication | R5 |
| Expired leaves | Denial of service | 24 h lifetime, renewal on `up`, restart hint for the JVM services | R5 |

### 4.11 Cleanup job

| Threat | Category | Control | Residual risk |
|--------|----------|---------|---------------|
| Acting as a user | Elevation | own OIDC client without user context; own database role | none known |
| Deleting beyond the retention rule | Tampering | dry-run by default; `--apply` after confirmation; newest 10 per non-admin owner | none known |

## 5. Residual risks

| ID | Residual risk | Basis |
|----|---------------|-------|
| R1 | The H2 hop has no TLS and no client certificates; it relies on `calc-net` isolation and per-workload credentials | ADR-015 |
| R2 | A holder of broker credentials can read replies in transit but cannot inject an accepted reply without the HMAC secret | login design 6.4, ADR-015 |
| R3 | The collector checks neither scope nor token type; the `id_token` separation rests on the audience only | ADR-014, TASK-59 option (c) |
| R4 | mTLS is CA-level, not workload-level; a certificate proves CA membership, not a workload identity | ADR-015 |
| R5 | No CRL and no OCSP; the 24 h leaf lifetime is the countermeasure, and a missed renewal or restart breaks the hops | ADR-015 |
| R6 | The nginx master process runs as root to read the TLS key; the workers run unprivileged and compose hardening compensates | `nginx.conf`, `podman-compose.yml` |
| R7 | One frontend instance with an in-memory session store; a restart ends all sessions | ADR-013, login design 3 |
| R8 | Rauthy is a 0.x product, so breaking changes between versions are possible | ADR-010 |
| R9 | Uncovered hops rest on the assumption that `calc-net` stays isolated; if it ceases to be, ADR-015 must be revisited | ADR-015 |
| R10 | Code execution from `/tmp` is not locked for the Java services, because they may load extracted native libraries from there | `podman-compose.yml` (TASK-99) |
| R11 | OTLP egress from the collector to the host observability tools is plaintext | `config/otel-collector.yaml` |
| R12 | The actuator `health` endpoint is unauthenticated inside the network, status-only, on an unpublished management port | login design 10 |
| R13 | Per-user row filtering is enforced in the application; the database roles bound what a compromised workload can do, not which owner it reads | `config/db/`, login design 7 |

## 6. References

- [architecture.md](architecture.md) — structure, interfaces, data flow
- [security.md](security.md) — internal security rules
- [../SECURITY.md](../SECURITY.md) — vulnerability reporting policy
- [adr/README.md](adr/README.md) — ADR index, in particular
  [ADR-010](adr/ADR-010-rauthy-as-identity-provider.md),
  [ADR-011](adr/ADR-011-step-ca-tls-termination.md),
  [ADR-012](adr/ADR-012-token-propagation-service-to-service.md),
  [ADR-013](adr/ADR-013-session-storage.md),
  [ADR-014](adr/ADR-014-authenticated-otlp-endpoint.md) and
  [ADR-015](adr/ADR-015-mtls-between-services.md)
- [concept-authentication.md](concept-authentication.md) — invariants I1 to I8
- [design-login-and-token-propagation.md](design-login-and-token-propagation.md)
  — login, session, token propagation and role checks
- [Per-user history design](design-per-user-history-and-test-design.md)
  — per-user history, read rule and retention
- [SPECS.md](SPECS.md) — requirements FR-40 to FR-52 and NFR-27 to NFR-29
