# Concept — Authentication and authorization (M4)

[README](../README.md) → [docs/index.md](index.md) → **concept-authentication.md**

**Status:** Rough concept, decision basis only — not a decision. The IdP
candidate for the spike is Rauthy.
**Date:** 2026-12-12
**Task:** TASK-34.1 (M4: Authentication)
**Source:** Interview with the human; M4 approved to start.

## 1. Purpose and scope

This document is the rough concept for introducing authentication and
authorization into the distributed calculator. It records the decided scope,
the decided TLS approach, the open IdP decision and the open questions so
that later lanes (PDR, SPEC delta, ADR, design, fine concept, implementation,
acceptance) do not have to re-ask them. It is a decision basis, not a
decision: the IdP choice and the design details remain open and are settled
in stories 34.4 and 34.5.

Authentication and authorization are both in scope (not authentication alone).

## 2. Scope (decided by the human)

- Every component authenticates: WebUI, Frontend, Backend, Operator-Services
  and the OTLP endpoint. Service-to-service traffic is included.
- Real multi-user. The history is global today (`ORDER BY id DESC LIMIT 10`,
  FR-18) and needs per-user attribution plus a schema change.
- IdP runs in compose; the IdP's own login page is accepted (no custom
  login page in the WebUI).
- Roles are two groups: an admin group and a user group. Three users exist,
  with usernames matching their role: `admin` in the admin group, `user1`
  and `user2` in the user group.
- E2E covers both: login in the browser and API tests with a token.

Note: this supersedes the earlier accepted risk D1 (unauthenticated OTLP
endpoint, ADR-006) and the single-user assumption in `concept.md` (section 2,
item 21). Those documents are updated in stories 34.2-34.5, not here.

## 3. TLS (decided)

- step-ca (smallstep) as a dedicated container with a JWK provisioner,
  without ACME.
- Short-lived leaf certificates (about 24 h).
- Renewal via `step ca renew --daemon --exec "nginx -s reload"` inside the
  webui container.
- nginx remains the TLS terminator.
- Port 8443 instead of 443, because `cap_drop: ALL` without
  `NET_BIND_SERVICE` forbids binding below 1024.

Side effects (to be updated in stories 34.2-34.5, not here):

- `README.md`, `docs/uebergabe.md`, `tests/README.md`,
  `tests/observability/README.md` and `scripts/demo.sh` reference
  `http://localhost:8080`; these need updating to the HTTPS endpoint.
- Every `curl` needs `--cacert`.
- Browser tests need `ignoreHTTPSErrors` in the context; the real chain
  check belongs in RESTinstance (`ssl_verify`) and `curl --cacert`.
- `localStorage` for the language choice loses its value once, because
  scheme and port change.
- No healthcheck exists yet.

Pitfall: nginx caches SSL certificates since 1.27.2. Without a reload after
renewal the demo silently runs out (expired certificate). The renewal daemon
must trigger the reload.

## 4. IdP (open — decided in story 34.4)

Candidates:

- Rauthy `ghcr.io/sebadob/rauthy:0.38.3`: Rust, embedded Hiqlite (Postgres
  optional), memory in the tens of MB. Authorization Code with PKCE (S256),
  refresh tokens, `client_credentials` in discovery with offline-verifiable JWT
  via JWKS, introspection with client authentication, revocation, device flow,
  RP-initiated and backchannel logout. Roles as `roles` claim in the access
  token; groups only with the `groups` scope. Global issuer, audience per
  client; token lifetimes per client. Declarative JSON bootstrap for clients,
  users, roles and groups with `reconcile` on every start. `/health` and
  `/ready` endpoints. Risks: 0.x maturity with possible breaking changes, no
  official Spring Boot example, exact configuration of `pub_url`, `rp_id`,
  `rp_origin`, `proxy_mode` and `trusted_proxies` required.
- Kanidm `kanidm/server:1.12.3`: single container, embedded SQLite, 61 MB
  image. Roles only in `id_token` and `userinfo`, not in the access token.
  `client_credentials` returns an opaque JWE token and is not listed in
  discovery. No RP-initiated logout. No realm import. TLS mandatory even
  behind nginx. PKCE enforced even for confidential clients. Access-token
  lifetime fixed at 15 minutes. Issuer and audience per client. Evaluated but
  not selected for the spike; the started spike was abandoned.
- Keycloak in dev mode: embedded H2, realm import, roles in the access token,
  standard-compliant `client_credentials`, RP logout, HTTP allowed in dev
  mode, but substantially larger memory footprint.
- Zitadel: PostgreSQL mandatory, multiple containers, largest of the three.

The human decided the spike evaluates Rauthy against Keycloak; the IdP choice
itself remains in story 34.4.

Conditions for story 34.4:

- Spring Security 7.2 cannot verify EdDSA; Rauthy needs RS256 or a custom
  decoder, to be decided before the IdP choice in story 34.4.
- The Keycloak comparison rests on research, not on a spike; the story 34.4
  decision must account for that.

Kanidm must be pinned to `1.12.3`: on master / 1.13-dev, access tokens for
OIDC clients become encrypted JWE and no opt-out has been merged.

Pitfall: older Nimbus versions reject `typ: at+jwt` (Kanidm issue #4769,
fix PR #4757 closed and not merged). Verify with Spring Boot 4.2.

Pitfall: Rauthy panics at startup when `pow.difficulty` is outside the range
10 to 99.

A timeboxed spike answers five questions before the ADR:

1. Role path to the backend and to the Operator-Services within the
   1-second budget.
2. Token for service-to-service and the cleanup job: verifiable offline or
   via introspection. For Rauthy, `client_credentials` is listed in discovery
   and the token is expected to be offline-verifiable; to be verified.
3. PKCE with Spring Security.
4. Operation behind nginx with the step-ca certificate and a matching
   `origin`. The spike demonstrated operation behind nginx with a throwaway
   certificate; the step-ca path is not part of the spike and belongs to
   story 34.7.
5. Idempotent bootstrap without realm import.

Spike code is not merged.

## 5. Impact on existing documents (named only — changed in 34.2-34.5)

- `docs/SPECS.md`: Non-Goals, FR-22, NFR-18, actor in section 2, open point
  in section 10, new requirements.
- `docs/PROJECT.md`: Non-Goals, scope, section 9 (security), risks,
  milestone table.
- `docs/architecture.md`.

## 6. Milestone structure

Epic TASK-34 with stories:

1. 34.1 Rough concept (this document)
2. 34.2 PDR
3. 34.3 SPEC delta
4. 34.4 ADR (IdP choice)
5. 34.5 Design
6. 34.6 Fine concept
7. 34.7 Implementation
8. 34.8 Acceptance

The human approved starting M4 although M1-M3 are still formally active in
the backlog. This is recorded as a justified exception to the milestone
order rule. Cleanup of worktrees, old branches and milestone closures is
explicitly not part of M4; another session handles it.

## 7. Open questions and decisions

- Does Admin see the history of all users, while `user1` and `user2` see only
  their own? Owner: story 34.5. Decided: PDR-001 on 2026-12-12.
- Behaviour of the history and of the timeout rules (FR-29, FR-31) with
  multiple concurrent users. Owner: story 34.6. Decided: PDR-001 on
  2026-12-12.
- How the OTLP endpoint is secured. Product behaviour is decided in
  PDR-001: telemetry without a valid token is silently dropped, while
  calculating continues. Owner: story 34.4. Decided: ADR-014 (accepted,
  2026-12-12, TASK-34.4.5), which supersedes ADR-006.
- Whether and where a session is stored. Owner: story 34.5. Decided:
  ADR-013 (accepted, 2026-12-12, TASK-34.4.4).
- If the OTLP endpoint authenticates, the browser SDK needs a token — a
  design question for story 34.5, not mere server configuration. Owner:
  story 34.5. Decided: ADR-014 and invariant I5 (own short-lived audience,
  never the API token).

## 8. Security invariants

The following invariants are requirements for the named stories:

- **I1 Per-user authorization (stories 34.3, 34.5, 34.6):** Every read path
  must enforce `owner = sub` from the token; `admin` is a server-side role
  check, not a UI switch; foreign IDs must return 404.
  Exception: the `admin` read path (PDR-001, decisions C1 and C2;
  FR-41 and FR-42 in `docs/SPECS.md`): `admin` may open other
  users' entries with status `done` or `error`, but not those
  with status `timeout`;
  the refusal is a uniform 404 that does not reveal existence.
- **I2 Token validation (stories 34.4, 34.5):** Every resource server must
  check `iss`, `exp`, its own `aud` and `typ: at+jwt`; an `id_token` must
  never be accepted as a bearer token. Exception: the OTLP collector
  (I5) — the `oidcauthextension` 0.167.0 (go-oidc) checks no token
  type, so there an `id_token` is kept out by the endpoint's own
  audience, which it cannot carry (TASK-59, option (c), decided by
  the human).
- **I3 Service identity (stories 34.4, 34.5):** One client per workload,
  with the smallest scope and its own audience; assign `azp` to a role
  explicitly; the cleanup client must have no write access to the user
  assignment.
- **I4 Session (stories 34.4, 34.5):** No refresh tokens in `localStorage`;
  use HttpOnly, Secure and SameSite cookies or a BFF; keep the access
  token in memory; logout must use `id_token_hint` and a fixed
  `post_logout_redirect_uri`.
- **I5 OTLP browser token (story 34.5):** Use its own audience,
  short-lived, never the API token; silent dropping must remain.
  Exception: the OTLP endpoint is machine-to-machine
  communication without a client scope (ADR-014): a valid token
  for the endpoint's own audience is required, and no scope is
  assigned or enforced.
- **I6 IdP behind nginx (stories 34.4, 34.7):** Expose only the required
  OIDC paths and block admin paths; verify the upstream against the
  step-ca trust anchor instead of disabling verification.
- **I7 Secrets (stories 34.4, 34.7):** Bootstrap secrets and the step-ca
  provisioner key must come from environment variables or unversioned
  files, be mounted read-only, and must land neither in the repository
  nor in the image.
- **I8 Browser tests (stories 34.7, 34.8):** Do not disable certificate
  verification globally; keep chain verification and an expiry assertion.
