# Threat model

[README](../README.md) → [docs/index.md](index.md) → **threat-model.md**

This document is the product threat model of the Distributed Calculator. It
names the threats of the architecture and their countermeasures, fills the
generic template with the concrete system and covers every component from
[architecture.md](architecture.md) (criterion AB4.3 in
[abnahme.md](abnahme.md)).
The security view of the architecture with the detailed controls is in
[security-architecture.md](security-architecture.md); this model assigns
stable threat and control IDs and records residual risks and assumptions.

## 1. Purpose and system boundary

- **In the model:** the complete `podman compose` stack plus the static WebUI:
  nginx (`webui`), step-ca, the Rauthy IdP, frontend, backend, the operator
  services (`operator-add`, `operator-sub`, `operator-mul`, `operator-div`),
  H2, Artemis, the OTel Collector and the cleanup job, including all data
  flows and trust boundaries from [architecture.md](architecture.md). The
  deployment helpers `db-init`, `db-init-gate`, `idp-bootstrap` and
  `idp-bootstrap-gate` are covered through the provisioning controls in
  [security-architecture.md](security-architecture.md) section 3.1.
- **Not in the model:** `otel-tui` and `otel-mcp` on the host as receivers of
  exported telemetry (plaintext OTLP egress is noted as residual risk R11);
  the developer workstation and the storage of the unversioned `.operator-env`
  and `secrets/` files; GitHub Actions as build-only CI; the public internet.

The system boundary follows [architecture.md](architecture.md); when it
changes, this model is updated as well (see section 9).

## 2. Assets

Protected assets of the project `Verteilter-Taschenrechner-Java`:

| Asset | Protection need | Where processed |
| --- | --- | --- |
| User credentials at the IdP and issued access, ID and refresh tokens | high | Rauthy, nginx, frontend (BFF session), backend, operator services, OTel Collector |
| Opaque session cookie and server-side BFF session | high | browser, nginx, frontend |
| Calculation history in H2 with owner attribution | high | backend, frontend, H2, cleanup job |
| Reply messages on Artemis (current result) | medium | backend, Artemis, frontend |
| OTLP telemetry and its bearer tokens | medium | browser WebUI, nginx, OTel Collector, host tools |
| Private keys: step-ca provisioner key, TLS leaves, IdP encryption key, JMS HMAC secret | high | step-ca, nginx, IdP, frontend, unversioned `secrets/` tree |
| Availability of the calculation | high | all components |

## 3. Actors and attacker model

| Actor | Access / capabilities | Assumptions |
| --- | --- | --- |
| Unauthenticated user | Can reach nginx on port 8443 and the IdP login page | No valid session; every `/api/` call is rejected |
| Authenticated user (`admin`, `user1`, `user2`) | Valid session at the frontend, role `user` or `admin` | Cannot break the server-side owner checks or read foreign entries |
| Malicious or misdirected agent | Runs with project permissions, can read repo and tools according to its role | The role hook and host permissions bound writes; gates and review check changes |
| Compromised foreign skill | Code or instructions from `.agents/skills/` loaded by an agent | Skills are reviewed before use; lockfile pins origin and hash |
| Insider / project owner | Full local access to repository, `.operator-env` and `secrets/` | Trusted for local operation; accidental leaks are still prevented by secret hygiene |
| Supply chain | Dependencies, container images, tools and build artefacts | Versions are pinned where possible; images and actions are scanned/reviewed |
| Local attacker / host compromise | Can access container runtime, volumes and host files | Outside the main threat boundary; host compromise is not fully mitigated |

## 4. Data flow diagram with trust boundaries

The data flow diagram is in [architecture.md](architecture.md) and is
referenced here; it is not duplicated. Trust boundaries are the ones defined
in [security-architecture.md](security-architecture.md) section 2:

| ID | Boundary | From → to | Protection |
| --- | --- | --- | --- |
| TB1 | Browser to nginx | browser → nginx (`webui`) | public HTTPS 8443; session cookie or bearer token |
| TB2 | nginx to frontend | nginx → frontend | mutual TLS (ADR-015) |
| TB3 | frontend to backend | frontend → backend | mutual TLS plus exchanged user token |
| TB4 | backend to operator services | backend → operator-* | mutual TLS plus service token |
| TB5 | workloads to H2 | backend/frontend/cleanup → H2 | per-workload database credentials |
| TB6 | workloads to Artemis | backend → Artemis → frontend | broker credentials plus reply MAC |
| TB7 | browser to OTLP collector | browser → nginx → OTel Collector | bearer token with audience `otlp-collector` |
| TB8 | nginx to IdP | nginx → IdP | verified server TLS against step-ca |
| TB9 | workloads to step-ca and secrets | nginx/frontend/backend → step-ca / secrets | file permissions and dedicated UIDs |

For every flow across a boundary, see the component table in
[security-architecture.md](security-architecture.md) section 3 and the threat
rows below.

## 5. Component list

Every component from [architecture.md](architecture.md) is listed here.

| Component | Responsibility | In architecture.md |
| --- | --- | --- |
| nginx (`webui`) | sole entry point and TLS terminator on 8443; serves static WebUI; proxies `/api/`, `/oauth2/`, `/login/`, `/logout`, `/otlp/` and required OIDC paths; injects trace tag | section 4, services view, deployment view |
| step-ca | CA with JWK provisioner (no ACME); issues about 24 h leaf certificates for nginx | section 4 |
| IdP (Rauthy) | login page and OIDC endpoints; three users, two roles | section 4 |
| frontend | REST API, input validation, SOAP client, JMS reply consumer, H2 reader, BFF session, token exchange, OTLP token endpoint | section 4, data flow |
| backend | SOAP endpoint `calculate`, computation, H2/Artemis writes, router to operator services, owner enforcement | section 4, data flow |
| operator-add/sub/mul/div | stateless per-operator service selected by `CALCULATOR_OPERATOR` | section 4, M3 microservices view |
| H2 | calculation history in TCP server mode with a restricted frontend role | section 4, data model |
| Artemis | broker carrying the current result on the reply queue | section 4, data flow |
| otel-collector | authenticated OTLP receiver via nginx; nginx metric scrape; exports to `otel-tui` and `otel-mcp` | section 4, deployment view |
| cleanup | manual CLI job applying the retention rule | section 4 |
| `db-init` / `db-init-gate` | one-shot job creating restricted database roles and triggers; readiness gate | section 7 (deployment) |
| `idp-bootstrap` / `idp-bootstrap-gate` | one-shot job setting allowed resources, admin subject and JMS HMAC slots; readiness gate | section 7 (deployment) |

## 6. Threats per component (STRIDE)

STRIDE categories, spelled out:

- **S**poofing – pretending to be another identity
- **T**ampering – manipulating data
- **R**epudiation – denying an action
- **I**nformation Disclosure – revealing information
- **D**enial of Service – availability attack
- **E**levation of Privilege – privilege escalation

The IDs `T1`, `T2`, ... are stable and never reused; an ID names exactly one
threat and is referencable in findings and tasks. `Target type/target` names a
component, data flow, zone/boundary or the whole system with the concrete
name. `Triage` is `mitigate` for every threat below; residual risk is recorded
in section 7. `Status` is `handled` where the countermeasure is implemented.

| ID | Component | Target type / target | STRIDE | Threat | Impact | Control | Triage | Justification | Status | Reference |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| T1 | nginx | Data flow: browser → nginx → IdP | Spoofing | Forged client address towards the IdP | IdP request attributes and rate limits are bypassed | C1 | mitigate | control overwrites forwarded headers | handled | security-architecture 4.2; `idp-proxy.conf` |
| T2 | nginx | Boundary: nginx → IdP admin paths | Elevation | Reaching IdP admin APIs through the proxy | Admin control of the IdP via public entry point | C2 | mitigate | admin paths blocked | handled | security-architecture 4.2; `nginx.conf` |
| T3 | nginx | Data flow: browser → `/otlp/` | Denial of Service | OTLP flood with a captured token | Collector overload and telemetry flooding | C3 | mitigate | residual: per-address limit shared by source addresses | handled | security-architecture 4.2 |
| T4 | nginx | Component: nginx TLS listener | Information Disclosure | TLS downgrade or weak ciphers | Session data readable or modifiable | C4 | mitigate | TLS 1.2/1.3 only | handled | security-architecture 4.2 |
| T5 | nginx | Component: static WebUI | Tampering | Clickjacking or script injection on own UI | Manipulated UI or stolen actions | C5 | mitigate | residual: IdP page keeps Rauthy's own headers | handled | security-architecture 4.2 |
| T6 | nginx | Component: nginx container | Information Disclosure | Reading the step-ca provisioner key | Issuing arbitrary leaf certificates | C6 | mitigate | residual R6 | handled | security-architecture 4.2 |
| T7 | frontend | Component: BFF session | Spoofing | Session theft through script | Acting in the user's session | C7 | mitigate | residual: script in the page still acts in the session | handled | security-architecture 4.3 |
| T8 | frontend | Data flow: browser → `/api/*` | Tampering | CSRF on state-changing calls | Unauthorized calculation, logout or token minting | C8 | mitigate | synchronizer token | handled | security-architecture 4.3 |
| T9 | frontend | Boundary: bearer token path | Spoofing | Replayed token from another audience | Using a token outside its audience | C9 | mitigate | residual: token theft from a client remains | handled | security-architecture 4.3 |
| T10 | frontend | Component: session | Elevation | Stale roles after a role change | Old role retained after change | C10 | mitigate | session destroyed on role/issuer change | handled | security-architecture 4.3 |
| T11 | frontend | Component: session refresh | Elevation | Refresh race or session fixation | Two parallel refresh or fixed session | C11 | mitigate | residual R7 | handled | security-architecture 4.3 |
| T12 | frontend | Data flow: frontend → H2 reads | Information Disclosure | Reading foreign history through the DB role | Cross-user history disclosure | C12 | mitigate | residual R13 | handled | security-architecture 4.3 |
| T13 | backend | Boundary: frontend → backend | Spoofing | Unexchanged or foreign token | Unauthorized computation or history write | C13 | mitigate | aud, typ, iss, exp and non-empty sub checked | handled | security-architecture 4.4 |
| T14 | backend | Data flow: SOAP request body | Tampering | Owner spoofing in the SOAP body | Writing entries under another owner | C14 | mitigate | owner from token `sub` only | handled | security-architecture 4.4 |
| T15 | backend | Data flow: SOAP XML | Denial of Service, Information Disclosure | XXE, entity expansion, oversized SOAP | Parser abuse or file disclosure | C15 | mitigate | residual: parser flags not settable inside SAAJ | handled | security-architecture 4.4 |
| T16 | backend/frontend | Data flow: backend → Artemis → frontend reply | Tampering | Forged result reply | Displaying a false calculation result | C16 | mitigate | residual R2 | handled | security-architecture 4.4 |
| T17 | backend | Data flow: backend → H2 | Tampering | Direct database tampering | Manipulated history rows | C17 | mitigate | residual R1 | handled | security-architecture 4.4 |
| T18 | operator services | Boundary: backend → operator-* | Spoofing, Elevation | Calling with a user token | Invoking operator services with user privileges | C18 | mitigate | audience, scope, `azp` and mTLS | handled | security-architecture 4.5 |
| T19 | operator services | Data flow: backend → operator request | Tampering | Arbitrary operator or target URL | Routing to unintended target or operator | C19 | mitigate | allow-lists; no user input in routing | handled | security-architecture 4.5 |
| T20 | operator services | Data flow: backend → operator call | Denial of Service | Slow or hanging calls | Blocked calculation requests | C20 | mitigate | residual: 2 s worst case below 4 s reply budget | handled | security-architecture 4.5 |
| T21 | H2 | Boundary: calc-net → H2 | Spoofing | Network access from another container | Direct database access without DB credentials | C21 | mitigate | residual R1, R9 | handled | security-architecture 4.6 |
| T22 | H2 | Data flow: frontend → H2 write | Tampering | Frontend writing arbitrary rows | Manipulated history or timeouts | C22 | mitigate | residual R1 | handled | security-architecture 4.6 |
| T23 | H2 | Data flow: frontend → H2 read | Information Disclosure | Reading other users' rows | Cross-user history disclosure | C12 | mitigate | residual R13 | handled | security-architecture 4.6 |
| T24 | Artemis | Data flow: backend → Artemis publish | Spoofing, Tampering | Injecting a forged reply | False result delivered to frontend | C16 | mitigate | residual R2 | handled | security-architecture 4.7 |
| T25 | Artemis | Data flow: broker transport | Information Disclosure | Reading replies in transit | Observing reply values on the broker | C24 | mitigate | residual R2 | handled | security-architecture 4.7 |
| T26 | Artemis | Data flow: reply queue | Tampering | Replaying a reply | Old reply applied to a new request | C23 | mitigate | unique correlation ID, TTL, consumer binding | handled | security-architecture 4.7 |
| T27 | Artemis | Component: dead-letter queue | Information Disclosure | Credentials leaking through the dead-letter queue | Secret exposure via DLQ | C24 | mitigate | DLQ holds only bound MAC | handled | security-architecture 4.7 |
| T28 | OTel Collector | Boundary: browser → OTel Collector | Spoofing | Forged telemetry | Injected telemetry into observability | C25 | mitigate | residual R3 | handled | security-architecture 4.8 |
| T29 | OTel Collector | Boundary: browser → OTel Collector | Elevation | `id_token` presented as bearer token | Using an ID token at the OTLP endpoint | C25 | mitigate | residual R3 | handled | security-architecture 4.8 |
| T30 | OTel Collector | Boundary: telemetry token | Elevation | Using the OTLP token as an API token | API access with telemetry-only token | C9 | mitigate | frontend bearer path rejects `otlp-collector` | handled | security-architecture 4.8 |
| T31 | OTel Collector | Boundary: browser → `/otlp/` | Denial of Service | Exhausting the collector | Telemetry or stack availability loss | C3 | mitigate | residual R9 | handled | security-architecture 4.8 |
| T32 | OTel Collector | Data flow: telemetry export | Information Disclosure | Telemetry leaking confidential data | Leaking request content or secrets | C26 | mitigate | residual: telemetry content is caller-controlled | handled | security-architecture 4.8 |
| T33 | IdP | Boundary: nginx → IdP | Elevation | Admin API reachable from outside | Full IdP administration via public entry point | C2 | mitigate | admin paths blocked by nginx | handled | security-architecture 4.9 |
| T34 | IdP | Data flow: nginx → IdP | Spoofing | Proxy header spoofing | Fake client address reaches IdP | C1 | mitigate | single trusted proxy source | handled | security-architecture 4.9 |
| T35 | IdP | Component: IdP secrets | Information Disclosure | Secret leakage | IdP secrets or encryption keys exposed | C27 | mitigate | residual: host compromise | handled | security-architecture 4.9 |
| T36 | IdP | Component: login page | Spoofing | Account takeover | Attacker uses an account | C28 | mitigate | residual R8 | handled | security-architecture 4.9 |
| T37 | step-ca | Component: provisioner key | Elevation | Provisioner key theft | Issuing certificates as the CA | C6 | mitigate | residual R5 | handled | security-architecture 4.10 |
| T38 | step-ca | Component: truststore | Spoofing | CA impersonation | Fake CA accepted by a client | C29 | mitigate | truststore contains only step-ca root | handled | security-architecture 4.10 |
| T39 | step-ca | Component: leaf certificates | Denial of Service | Expired leaves | TLS/mTLS hops fail | C30 | mitigate | residual R5 | handled | security-architecture 4.10 |
| T40 | cleanup job | Component: cleanup job | Elevation | Acting as a user | Deleting or reading with user rights | C31 | mitigate | own OIDC client, own H2 role | handled | security-architecture 4.11 |
| T41 | cleanup job | Data flow: cleanup → H2 | Tampering | Deleting beyond the retention rule | Loss of allowed history rows | C32 | mitigate | dry-run default; confirmation for `--apply` | handled | security-architecture 4.11 |

### Countermeasures

The IDs `C1`, `C2`, ... are stable and never reused; they are referencable in
findings and tasks. One measure may name several threats and one threat may
have several measures. `Type` is `preventive` (prevents the threat),
`detective` (detects it) or `corrective` (fixes it). `Status` is `planned`,
`implemented`, `verified` or `waived`; below all controls are `implemented`.

| ID | Threat (Tx) | Measure | Type | Status | Owner | Evidence |
| --- | --- | --- | --- | --- | --- | --- |
| C1 | T1, T34 | `idp-proxy.conf` overwrites `X-Forwarded-For` with the real peer and drops `Forwarded`; single trusted proxy source | preventive | implemented | warden | `services/webui/idp-proxy.conf`, `nginx.conf` |
| C2 | T2, T33 | explicit `403` locations for IdP admin paths and `404` fallback below `/auth/` | preventive | implemented | warden | `services/webui/nginx.conf` |
| C3 | T3, T31 | `limit_req` 20 r/s, burst 40, `429` before the collector; no host port for the collector | preventive | implemented | warden | `services/webui/nginx.conf`, `podman-compose.yml` |
| C4 | T4 | TLS 1.2 and 1.3 only, session tickets off | preventive | implemented | warden | `services/webui/nginx.conf` |
| C5 | T5 | CSP and `X-Frame-Options: DENY` scoped to the static location | preventive | implemented | warden | `services/webui/nginx.conf` |
| C6 | T6, T37 | provisioner key with own UID and mode 0400; only the renewal daemon can read it; nginx user cannot read it | preventive | implemented | warden | `podman-compose.yml`, `scripts/step-ca-init.sh` |
| C7 | T7 | `HttpOnly`, `Secure`, `SameSite=Lax` cookie; tokens never in browser storage | preventive | implemented | smith | frontend session code |
| C8 | T8 | synchronizer token on calculate, logout and OTLP-token requests | preventive | implemented | smith | frontend CSRF handling |
| C9 | T9, T30 | frontend bearer path demands exactly audience `frontend`, rejects `otlp-collector`, checks `iss`, `exp`, `typ`, `sub` | preventive | implemented | smith | frontend security filter/config |
| C10 | T10 | session destroyed on role change or issuer mismatch | preventive | implemented | smith | `BffSessionService` |
| C11 | T11 | serialized refresh, in-flight marker, lock on session identity, 8 h absolute cap | preventive | implemented | smith | `BffSessionService`, tests |
| C12 | T12, T23 | server-side read predicate `owner = sub`; admin rule as role check | preventive | implemented | smith | frontend history read, design-per-user-history |
| C13 | T13 | resource servers verify signature against IdP JWKS, `iss`, `exp`, own `aud`, `typ` `at+jwt`, non-empty `sub` | preventive | implemented | smith | backend/frontend/operator security config, tests |
| C14 | T14 | owner taken from token `sub` only; SOAP body carries operands and operator | preventive | implemented | smith | backend calculation service |
| C15 | T15 | SAAJ message factory with 1 MB limit; DTD and external entities refused; guard tests | preventive | implemented | smith | backend SOAP config and tests |
| C16 | T16, T24 | HMAC-SHA256 over correlation ID, error flag and payload; constant-time check at the frontend | preventive | implemented | smith | reply MAC code, tests |
| C17 | T17 | backend owns schema; DB credentials from `./.operator-env` | preventive | implemented | warden | `podman-compose.yml`, `config/db/` |
| C18 | T18 | operator services require audience `operator-service`, scope `operator.invoke`, assigned `azp` and mTLS | preventive | implemented | smith | operator service config, `tests/m4/` |
| C19 | T19 | operator selected by `CALCULATOR_OPERATOR`; operator URLs allow-listed; no user input in routing | preventive | implemented | smith | backend dispatch code |
| C20 | T20 | 1 s connect and read timeout on the operator hop | preventive | implemented | smith | backend dispatch config |
| C21 | T21 | per-workload H2 credentials; no published port | preventive | implemented | warden | `podman-compose.yml`, `config/db/` |
| C22 | T22 | restricted frontend DB role with triggers; only timeout rows for its own correlation IDs | preventive | implemented | warden | `config/db/`, `tests/m4/` |
| C23 | T26 | unique correlation ID, 4 s TTL, armed-consumer binding | preventive | implemented | smith | frontend reply consumer |
| C24 | T25, T27 | no user token on the Artemis hop, only a bound MAC; dead-letter queue holds only the bound MAC | preventive | implemented | smith | reply publish/consume code |
| C25 | T28, T29 | OIDC extension verifies signature, issuer, audience and expiry against IdP JWKS; audience `otlp-collector` cannot be carried by an `id_token` | preventive | implemented | warden | `config/otel-collector.yaml` |
| C26 | T32 | no secrets in logs; invalid exports silently dropped | preventive | implemented | smith | logging config, collector config |
| C27 | T35 | unversioned `secrets/idp/` tree, read-only mounts, `operator.conf` as environment file | preventive | implemented | warden | `podman-compose.yml`, `config/idp/README.md` |
| C28 | T36 | IdP login with proof of work; credential handling stays at the IdP | preventive | implemented | warden | `config/idp/` |
| C29 | T38 | truststore contains only the step-ca root for client authentication | preventive | implemented | warden | `scripts/*truststore*.sh` |
| C30 | T39 | 24 h leaf lifetime, renewal on `up`, restart hint for the JVM services | preventive | implemented | warden | `services/webui/entrypoint.sh`, docs |
| C31 | T40 | cleanup job has its own OIDC client without user context and its own H2 role `CLEANUP_CALC` | preventive | implemented | warden | `podman-compose.yml`, `config/idp/` |
| C32 | T41 | cleanup dry-run by default; `--apply` after confirmation; newest 10 per non-admin owner; admin entries in full | preventive | implemented | smith | cleanup CLI code, tests |

Status values of threats:

- `handled` – countermeasure implemented and proven
- `accepted` – risk consciously accepted (see section 7)
- `open` – no countermeasure implemented yet

Triage values:

- `open` – decision still pending
- `accept` – risk consciously accepted
- `mitigate` – reduce through a countermeasure
- `delegate` – transfer responsibility to another area
- `eliminate` – remove the attack surface
- The `Justification` is mandatory as soon as the triage is `accept`,
  `delegate` or `eliminate`.

## 7. Residual risks and accepted risks

For each accepted risk, reason, effect and responsible owner are documented.
`Residual rating` is `low`, `medium` or `high`; `Decision` is `accept`,
`transfer`, `avoid` or `mitigate`. The review date is due at the next
architecture review, not a fixed calendar date (see section 9).

| Risk | Residual rating | Decision | Rationale | Owner | Review date | Reference |
| --- | --- | --- | --- | --- | --- | --- |
| R1: H2 hop has no TLS and no client certificates; relies on `calc-net` isolation and per-workload credentials | medium | accept | local demo stack; network isolation and DB roles bound the exposure | warden | at next architecture review | ADR-015 |
| R2: holder of broker credentials can read replies in transit but cannot inject an accepted reply without the HMAC secret | medium | accept | reply MAC prevents forgery; transit confidentiality not covered | smith | at next architecture review | login design 6.4, ADR-015 |
| R3: collector checks neither scope nor token type; `id_token` separation rests on the audience only | medium | accept | audience `otlp-collector` cannot be carried by an `id_token` | warden | at next architecture review | ADR-014, TASK-59 |
| R4: mTLS is CA-level, not workload-level; a certificate proves CA membership, not a workload identity | medium | accept | workload identity stays with the token layer | warden | at next architecture review | ADR-015 |
| R5: no CRL and no OCSP; 24 h leaf lifetime is the countermeasure; missed renewal or restart breaks hops | medium | mitigate | short lifetime and renewal on `up`; review on changes | warden | at next architecture review | ADR-015 |
| R6: nginx master process runs as root to read the TLS key; workers run unprivileged and compose hardening compensates | low | accept | only the master reads the key; workers and capabilities dropped | warden | at next architecture review | `nginx.conf`, `podman-compose.yml` |
| R7: one frontend instance with an in-memory session store; a restart ends all sessions | medium | accept | accepted for the local demo | smith | at next architecture review | ADR-013, login design 3 |
| R8: Rauthy is a 0.x product; breaking changes between versions are possible | medium | mitigate | version pinned to 0.38.3; check on upgrade | warden | at next architecture review | ADR-010 |
| R9: uncovered hops rest on the assumption that `calc-net` stays isolated | medium | accept | network isolation is part of compose; revisit if changed | warden | at next architecture review | ADR-015 |
| R10: code execution from `/tmp` is not locked for the Java services because they load extracted native libraries | medium | accept | required for the `jlink` runtime; noted in compose | warden | at next architecture review | `podman-compose.yml`, TASK-99 |
| R11: OTLP egress from the collector to the host observability tools is plaintext | low | accept | local host communication only | warden | at next architecture review | `config/otel-collector.yaml` |
| R12: actuator `health` is unauthenticated inside the network, status-only, on an unpublished management port | low | accept | status-only, not routed by nginx and not published | smith | at next architecture review | login design 10 |
| R13: per-user row filtering is enforced in the application; DB roles bound what a workload can do, not which owner it reads | medium | mitigate | server-side read predicate; per-user tests; review on changes | smith | at next architecture review | `config/db/`, login design 7 |

## 8. Assumptions

Accepted risks often rest on assumptions; this table makes them visible so
their loss is recognised and reassessed.

| Assumption | Validity | Effect if it no longer holds | Owner |
| --- | --- | --- | --- |
| `calc-net` stays an isolated compose network; only `webui` publishes a host port | while `podman-compose.yml` keeps the network definition and port mapping | uncovered hops (R1, R9) lose their isolation | warden |
| Leaf renewal works and the JVM services restart or reload after renewal | while the renewal daemon and restart hint are in place | expired certificates break HTTPS/mTLS (R5) | warden |
| Rauthy stays pinned at 0.38.3 and is reviewed before upgrades | while the compose image tag is pinned | breaking changes or token behavior changes (R8) | warden |
| `.operator-env` and `secrets/` stay unversioned and readable only by their dedicated UIDs | while `.gitignore` and file permissions remain in place | secret exposure or missing credentials | warden |
| The Java services need execution from `/tmp` for extracted native libraries | while the `jlink` image design uses `/tmp` | hardening of `/tmp` conflicts with runtime (R10) | warden |
| OTLP egress to `otel-tui` / `otel-mcp` stays on the local host | while the collector exports to `host.containers.internal` | plaintext telemetry crosses a shared network (R11) | warden |
| The application-level owner predicate is enforced by frontend and backend code and covered by tests | while the read paths and tests stay in place | cross-user history disclosure (R13) | smith |

## 9. Maintenance

This document is updated with every architecture or data flow change, at the
latest when components, trust boundaries or assets in
[architecture.md](architecture.md) change. On every change check:

- Does every component from [architecture.md](architecture.md) appear in
  section 5?
- Are new threats included and assessed in section 6?
- Are residual risks in section 7 justified, owned and scheduled for review?
- Are the assumptions in section 8 still valid and is their effect if lost
  documented?
- Does [security-architecture.md](security-architecture.md) name the same
  controls and residual risk IDs?
