# Fine concept M4 — login, token propagation, OTLP, operation

[README](../README.md) → [docs/index.md](index.md) →
**fein-konzept-m4-anmeldung-und-token.md**

**Task:** TASK-34.6 (story 34.6, fine concept, this lane)
**Scope:** login, session, token propagation, OTLP token
path, and operation for M4. This document fixes the open
implementation-shaping points of the design and proposes the
task breakdown. The backlog lane enters the tasks; this lane
writes no backlog file. Per-user history schema, the read
rule in detail, and test design belong to the sibling design
lane (tasks 34.7.7 and 34.7.10) and are named here only as
dependencies.

Normative basis: the design document
[design-login-and-token-propagation.md](design-login-and-token-propagation.md),
[docs/SPECS.md](SPECS.md), ADR-010 to ADR-014 in
[docs/adr/](adr/README.md),
[concept-authentication.md](concept-authentication.md), and
the test rules in [docs/testing.md](testing.md) and
[docs/task-management.md](task-management.md) section 3.

Path convention: the prefixes `backend-java/`, `frontend-java/`,
and `operator-java/` are abbreviations defined only here; they
are not directory names. Each one maps to a real directory that
exists in this worktree, verified before writing:

- `backend-java/` maps to
  `backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/`
- `frontend-java/` maps to
  `frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/`
- `operator-java/` maps to the concatenated directory
  `backend/operator-service/src/main/java/io/github/mcchaos/`
  `distributedcalculator/operator/`

A prefixed reference resolves by concatenation: prefix plus the
remaining package path. Resource references keep their literal
path. No reference in this document points to a file that does
not exist in the worktree.

## 1. S8 — bootstrap failure propagation and retry

### 1.1 Decision

The admin-API bootstrap of section 9 of the design document
runs as its own one-shot compose service `idp-bootstrap`, in
story 34.7.3. It runs after the IdP is healthy, sets
`allowed_resources` for the `frontend` client to `backend`
and `otlp-collector`, and exits. It is idempotent: it reads
the client state first and writes only on a difference.

Authentication mode: the job authenticates with the static
admin API key of the IdP, the same mechanism the exchange
spike used for its admin-API call
(TASK-34.4.8, comment line 55). A login as the admin user
is rejected: the job is a machine-to-machine one-shot step
without a user session, and the static key is the narrower
credential for exactly these admin-API calls. The secret
is named `IDP_ADMIN_API_KEY`. Under invariant I7 it comes
from the environment of the `idp-bootstrap` service or from
an unversioned read-only mounted file, is configured with
the same value on the IdP side by the operator, and is
never in the repository, in an image, in a log line, or in
the environment of any other service
(docs/concept-authentication.md:203-206, I7;
docs/SPECS.md:292, NFR-29).

Admin `sub`: the static key carries no user identity, so
the job reads the `sub` of the `admin` user from the IdP
admin API (user lookup by the fixed username `admin`) and
writes exactly that one value as `RETENTION_ADMIN_SUB`
into a generated, unversioned configuration file on a
bootstrap volume that the job writes and the frontend
service mounts read-only. The cleanup job reads that one
configured value; the retention exception of TASK-48 —
only this one configured admin `sub` is exempt — connects
to this file, and a missing or unverifiable value aborts
retention before the first deletion (proof in TASK-34.7.7.5).

Start gating: `frontend`, `backend`, `operator-add`,
`operator-sub`, `operator-mul`, and `operator-div` declare a
dependency on `idp-bootstrap` with completion semantics
(`service_completed_successfully` in long compose syntax);
`idp-bootstrap` itself depends on the IdP with health
semantics (`service_healthy`). A failed or never-run
bootstrap therefore blocks every Java workload; none of them
starts against an IdP that cannot perform the exchange.
Infrastructure services (step-ca, nginx, IdP, H2, Artemis,
collector) are prerequisites, not dependents, and are not
gated by the bootstrap.

Retry: transient failures (IdP unreachable, connection
error, HTTP 5xx) are retried with exponential backoff
starting at 2 s, doubling per attempt, capped at 30 s, for
at most 12 attempts in total. Permanent failures (HTTP
401/403 for the admin credential, HTTP 400 for the payload)
are not retried and fail on the first attempt. A rejected
admin-API call — wrong key, or the `admin` user not found —
follows the same rule: the job exits non-zero, the gated
services stay unstarted, no configuration file is written,
and there is no fallback to a user login and no guessed
admin `sub`.

Final failure is visible in three places: the bootstrap
service exits non-zero, so the start of all dependents
stays blocked; `podman compose ps` shows the bootstrap
service in an exited failed state while the gated services
never start; and the bootstrap log ends with one stage line
naming the failed step and a generic error code, without
any credential value. A healthy IdP login page alone never
counts as readiness of the stack.

Proof obligation: story 34.7.3 demonstrates the gating with
the pinned compose implementation actually used in this
project, including the long-syntax dependency. If that
implementation does not honour completion semantics, the
task reports the gap and implements the same gating through
the strongest mechanism the pinned tool supports; the
fail-closed property, not the syntax, is the requirement.

### 1.2 Rationale

Without `allowed_resources` every exchange fails with HTTP
400 `invalid_target`
(docs/design-login-and-token-propagation.md section 9), so a
stack that starts its Java services anyway would only fail
later, per request, and less visibly. Failing at start is
cheaper and unambiguous. Transient IdP unavailability during
compose startup is normal (the IdP boots its embedded
store), so a bounded retry absorbs it; wrong credentials or
a wrong payload would never heal by retrying.

### 1.3 Rejected alternatives

- *Start all services and let exchanges fail per request.*
  Rejected: silent partial failure; users see login work
  while every calculation fails later at the exchange.
- *Retry without an upper bound.* Rejected: a permanently
  broken bootstrap would hang the stack start invisibly
  instead of failing loudly.
- *Retry permanent HTTP 4xx failures as well.* Rejected:
  credential and payload errors do not heal; retrying only
  delays the visible failure.
- *Gate only the frontend.* Rejected: backend and operator
  services without the exchange path form a half-running
  stack that invites debugging in the wrong place.
- *Log in as the admin user instead of the static key.*
  Rejected: a user login gives the job a session-scoped
  user credential with sign-in machinery it does not need;
  the static admin API key is narrower and spike-proven.

### 1.4 Implementation and proof

Implementation: story 34.7.3 (proposed split 34.7.3.2 in
section 6), role `warden`. Proof: two consecutive bootstrap
runs (second run changes nothing), one forced transient
failure recovered by retry inside the bound, one forced
permanent failure leaving the gated services unstarted with
the bootstrap service visibly exited non-zero. Authentication
proof, also in 34.7.3.2: the job succeeds with the static
key only; a wrong key yields HTTP 401/403, a non-zero exit,
unstarted dependents, and no generated configuration file;
the written `RETENTION_ADMIN_SUB` equals the `sub` the IdP
returns for user `admin`. Retention proof, in TASK-34.7.7.5:
cleanup reads exactly that one configured value, exempts
only rows with that owner, and aborts before the first
deletion when the value is missing or unverifiable.

## 2. S10 — numeric lifetimes and silent refresh

### 2.1 Decision

| Token or session | Lifetime | Set in |
|------------------|----------|--------|
| User access token (`frontend` client) | 3600 s | 34.7.3 |
| Refresh token (rolling) | 7200 s per issue (effective) | 34.7.3 |
| Exchanged backend token | 300 s | 34.7.3 |
| Backend service token (operator hop) | 300 s | 34.7.3 |
| Cleanup service token | 300 s | 34.7.3 |
| Browser OTLP token | 300 s | 34.7.3 |
| IdP session (absolute) | 28800 s (8 h) | 34.7.3 |
| BFF server session (absolute) | 28800 s (8 h) | 34.7.6 |
| BFF server session (idle) | 3600 s sliding | 34.7.6 |

The 3600 s value for the user access token rests on the
human decision H5, confirmed by the human on 2026-12-13
(TASK-54); the design document is unchanged. The exchanged,
service, cleanup, and OTLP tokens keep their design value
of 300 s (design sections 3, 6, and 8; VC-2). The effective
refresh lifetime is 7200 s per issue, as implemented and
reported by story 34.7.3.1; this value is admissible. The
refresh token therefore outlives the 3600 s user access
token by one hour: the overlap for silent renewal extends
to one hour past access expiry, and the proactive threshold
of point 1 below stays unchanged. The refresh token rolls:
each successful refresh issues a new refresh token with a
fresh effective 7200 s window and invalidates the presented
one. The longer per-issue window cannot cross the absolute
bounds, because a refresh is used only while both absolute
clocks allow it (point 2) and the session is destroyed at
either bound (point 4); the 8 h cap of TASK-47 therefore
still holds. Whether the pinned IdP rotates refresh tokens
in this way is part of the silent-refresh proof (VC-1) and
is an explicit proof duty: a renewal at the proactive
threshold of point 1 below must return a new refresh token
with a fresh effective 7200 s lifetime (VC-1 and VC-2).
Stop condition, unchanged: if the IdP instead caps refresh
tokens absolutely at their effective expiry from sign-in
rather than per issue, the 8 h absolute bound becomes
unreachable and the effective session maximum shrinks to
two hours; the design must then be re-reviewed before
implementation and the refresh lifetime re-decided. This
check is a proof duty, not an open decision.

Interplay with silent refresh, all server-side in the BFF
session (design section 3):

1. The frontend refreshes proactively once an access token
   reaches half its life (1800 s age, 1800 s remaining), and
   on demand before an exchange if less than 300 s remain.
   The proactive half-life threshold leaves a full
   half-life of overlap in which the presented refresh
   token is still valid, so rotation can succeed even after
   transient IdP delays. The 300 s on-demand margin equals
   the longest downstream token lifetime (the exchanged
   token) plus clock-skew room, so a token used for an
   exchange is still valid when the backend receives it.
2. A refresh succeeds only while three clocks all allow it:
   the presented refresh token is younger than 7200 s, the
   IdP session has not reached its 28800 s absolute end,
   and the BFF session is inside both its absolute and its
   idle bound.
3. Each successful refresh restarts the 7200 s refresh
   window and the sliding idle window, but never the two
   absolute 28800 s bounds. The IdP session end is the hard
   cap of the decided intent to refresh until the IdP
   session ends
   (docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md:252-257).
4. At any bound — refresh refused, IdP session ended, BFF
   session expired — the session is destroyed, protected
   views require a new sign-in, and polling stops. Logout
   ends all three immediately regardless of remaining time.

The 28800 s absolute bounds and the 3600 s idle bound were
decided by the human on 2026-12-13 (TASK-47; section 8).

### 2.2 Rationale

The 3600 s user access token (H5, TASK-54) is held only
server-side in the BFF session, so its longer life does
not widen browser exposure; the BFF refresh makes the
cadence invisible to the active user, at one server-side
refresh per hour per active session. The rolling
7200 s refresh window keeps an active user working
without a fixed total
grant, while the absolute 8 h caps bound the exposure
window that ADR-013 names as the IdP session itself
(docs/adr/ADR-013-session-storage.md:91-94). Aligning the BFF
absolute bound with the IdP bound prevents a server session
from outliving the IdP session it depends on.

### 2.3 Rejected alternatives

- *Shorten the user access token to 300 s.* Rejected: the
  human decision H5, confirmed on 2026-12-13 (TASK-54),
  fixes 3600 s; the earlier 300 s draft value is withdrawn.
- *No absolute cap, rolling refresh only.* Rejected: an
  unbounded session has no defined end against the decided
  intent and no bounded exposure window.
- *Browser-held refresh token to reach the same lifetimes.*
  Rejected by invariant I4 and ADR-013; the refresh token
  stays server-side (design section 3).

### 2.4 Implementation and proof

Values are configured on the IdP clients in story 34.7.3
(role `warden`) — including per-client RS256, per-grant
lifetimes where the IdP supports them, and the rolling
refresh behaviour — and proven in story 34.7.6 (role
`smith`) under VC-1 and VC-2 with a deliberately shortened
test configuration. VC-2 checks the user access token
lifetime of 3600 s (and 300 s for the exchanged, service,
cleanup, and OTLP tokens); VC-1 checks the renewal at the
proactive threshold returning a fresh effective 7200 s
refresh token. The 8 h absolute cap was decided by
the human on 2026-12-13 (TASK-47, recorded as a comment
there; section 8).

Proof level for silent refresh (decided by the human on
2026-12-14, TASK-60): the proof of silent refresh stays
at unit/BFF level (story 34.7.6, split 34.7.6.1, VC-1);
the browser end-to-end proof AUTH-REFRESH-CC (story
34.7.10, split 34.7.10.2) is dropped and documented as
dropped. Framing recorded in TASK-60 and
TASK-34.7.10.2: the configured IdP user access-token
lifetime is 3600 s, while the browser suite would need a
deliberately short lifetime (at most 120 s) to observe a
renewal, and a freshly issued refresh token carries
`nbf = iat + 2520 s`, which is later than the proactive
refresh threshold of 1800 s (point 1 above); with `nbf`
enforced, the proactive refresh is rejected with
"Token is not valid yet". The unit/BFF proof in
34.7.6.1 ran with `DISABLE_REFRESH_TOKEN_NBF=true` on a
separate proof IdP; the project IdP configuration was
not changed. This decision covers only the proof level:
the lifetimes and thresholds of section 2.1 and the
project IdP configuration stay unchanged, and no
IdP/`nbf` configuration change is decided here.

## 3. S11 — flooding bound for the collector-audience token

### 3.1 Decision

The flooding risk of a collector-audience token has three
bounds; all three are decided here, implemented in story
34.7.9:

1. **Mint rate (primary bound):** the frontend OTLP-token
   endpoint mints at most one token per 30 s and at most
   30 tokens per rolling hour, per authenticated session.
   Normal use needs one mint per 150 s (half-life renewal,
   design section 8.2), so the bound stays clear of normal
   operation. Excess requests are rejected with HTTP 429
   and a generic error; the WebUI then sends no telemetry.
2. **Path rate at nginx:** the `/otlp/` location carries a
   request-rate limit of 20 requests per second with a
   burst of 40, per client address. A calculation-paced
   browser exporter stays orders of magnitude below this;
   a flooding exporter is throttled at the single entry
   point before it reaches the collector.
3. **Lifetime:** the token keeps its 300 s lifetime and
   audience `otlp-collector` only. A captured token can
   therefore flood for at most five minutes, and within
   the nginx rate bound, and it opens no other path because
   the frontend bearer path rejects it (FE-OTLP-NEG).

On every exceeding case the behaviour is the decided one
for invalid telemetry: dropped silently, calculation
continues, the user is not told
(docs/SPECS.md:128, FR-52). The gap stays measurable through
`otelcol_receiver_accepted_spans` for tests
(docs/adr/ADR-014-authenticated-otlp-endpoint.md:56-59).

### 3.2 Rationale

The collector extension checks audience but no scope, no
token type, and no per-token identity, so the audience token
alone cannot be rate-bound at the collector per user. The
absent `typ` check is the boundary behind TASK-59 option
(c): the `oidcauthextension` 0.167.0 (go-oidc) checks no
token type, so the separation from an `id_token` rests on
the minted token's own audience `otlp-collector`, which an
`id_token` cannot carry (design sections 8.2 and 12, VC-7).
The mint endpoint is
the one place bound to an authenticated session, so the
primary bound lives there; the nginx rate bound covers
presenters who bypass minting with a captured token for its
remaining lifetime.

### 3.3 Rejected alternatives

- *Lifetime shortening only (for example 60 s).* Rejected
  as the sole bound: it multiplies mint traffic in normal
  use and still allows a burst inside every window.
- *Per-token quota at the collector.* Rejected: the
  extension offers no such check (design section 8);
  building a custom collector component for a demo-scale
  bound is disproportionate.
- *No bound, accept the flood risk.* Rejected: an unbounded
  authenticated path contradicts the point of protecting
  the endpoint (docs/adr/ADR-014-authenticated-otlp-endpoint.md:25-28).

### 3.4 Implementation and proof

Implementation: mint endpoint and its limit in story
34.7.9.1 (role `smith`); nginx rate zone in story 34.7.9.2
(role `smith`, `services/webui/`); collector audience
consistency in story 34.7.9.3 (role `warden`, `config/`),
on top of the collector authentication of story 34.7.8.
Proof: minting beyond the
bound returns 429 and no token; exports beyond the path
rate receive 429 from nginx while a calculation in parallel
succeeds; the accepted-spans delta shows the drop.

## 4. S5 — single-instance operating assumption

### 4.1 Decision

M4 operates exactly one frontend instance. The in-memory
server-side session store of the design (section 3) lives in
that one process. A restart of the frontend ends all
sessions; users sign in again. A second frontend instance
or a rolling restart would require either sticky sessions
at nginx or a shared session store, plus a re-evaluation of
the CSRF token binding and the per-instance OTLP mint
limits of section 3. None of that is part of M4. This is a
stated boundary of the M4 operating model, not an open
question deferred to a later story; story 34.6 records it
here as the operating assumption for the task list.

### 4.2 Rationale

The design already fixes the in-memory store and names the
boundary (design section 3). One instance keeps the demo
operable without a cache component that no source document
names; the cost — all sessions end at a restart — is the
same cost every restart of the single-instance stack
already has for its users (re-login after any restart is
acceptable in the local compose demo).

### 4.3 Rejected alternatives

- *Shared session store from the start.* Rejected: adds a
  runtime component no document requires for M4
  (docs/adr/ADR-013-session-storage.md:110-113).
- *Sticky sessions now, store later.* Rejected: solves a
  scaling problem M4 does not have and complicates the
  single entry point for no M4 benefit.

### 4.4 Implementation and proof

Implementation: none beyond the single frontend service in
compose (story 34.7.3 and 34.7.6 keep one instance; no
replica configuration). Proof: the operating assumption is
stated in the task descriptions by the backlog lane, and
story 34.7.10 shows a frontend restart ending sessions with
a required new sign-in.

## 5. Assignment of VC-1 to VC-16

Each verification condition of design section 12 is discharged
by demonstrated behaviour in story 34.7, with evidence in the
task (docs/testing.md:160-175). The role named provides the
proof; re-checks by the test suite are noted where the design
already routes them.

- **VC-1 silent refresh:** 34.7.6 (split 34.7.6.1), role `smith`.
  The browser re-check AUTH-REFRESH-CC in 34.7.10
  (split 34.7.10.2) is dropped, documented under
  TASK-60 (section 2.4); the proof stays at
  unit/BFF level.
- **VC-2 lifetimes and exchange:** values including the
  3600 s user access token in 34.7.3.1, role `warden`;
  exchange-token lifetime behaviour in 34.7.5.6 and the
  receiving `exp` check in 34.7.5.2, role `smith`.
- **VC-3 audience negative tests:** 34.7.5.1, 34.7.5.2, 34.7.5.5,
  role `smith`; collector case 34.7.8, role `warden`.
- **VC-4 SOAP carrier:** implementing task 34.7.5.6
  (frontend exchange and Authorization header), receiving
  validation 34.7.5.2, role `smith`.
- **VC-5 JMS hop:** 34.7.5.3 and 34.7.5.4, role `smith`;
  re-check 34.7.10, role `prover`.
- **VC-6 operator authorisation:** implementing task
  34.7.5.7 (backend fetches the service token), receiving
  validation 34.7.5.5, role `smith`.
- **VC-7 collector `id_token` rejection via audience (not
  `typ`):** 34.7.8, role `warden`. The extension 0.167.0
  (go-oidc) checks signature, issuer, audience, and expiry
  only — no scope and no token type (TASK-59, option (c),
  decided by the human). Proof: the minted OTLP token with
  audience `otlp-collector` is accepted, an `id_token`
  presented at `/otlp/` is dropped because it does not carry
  that audience.
- **VC-8 allowed_resources bootstrap:** 34.7.3.2, role `warden`.
- **VC-9 browser OTLP token:** 34.7.9.1, role `smith`;
  path bound 34.7.9.2, role `smith`; collector audience
  consistency 34.7.9.3, role `warden`.
- **VC-10 logout:** 34.7.6.1, role `smith`; polling stop in
  the WebUI 34.7.6.2, role `smith`; end-to-end 34.7.10.
- **VC-11 cookie and CSRF:** 34.7.6.1, role `smith`.
- **VC-12 actuator surface:** management port per service in
  34.7.5.1, 34.7.5.2, and 34.7.5.5, role `smith`; no nginx
  route 34.7.4, role `smith`.
- **VC-13 validator replacement:** per service in 34.7.5.1,
  34.7.5.2, and 34.7.5.5, role `smith`.
- **VC-14 JMS reply signature:** signing 34.7.5.3, role `smith`;
  verifying 34.7.5.4, role `smith`; secret provisioning
  34.7.3.2, role `warden`.
- **VC-15 secret rotation:** provisioning of both key slots
  34.7.3.2, role `warden`; transition behaviour 34.7.5.3 and
  34.7.5.4, role `smith`.
- **VC-16 OTLP audience behaviour and FE-OTLP-NEG:** 34.7.5.1,
  role `smith`; browser path 34.7.9.1, role `smith`.

## 6. Review of the area tasks against the leaf rules

Checked against the Definition of Ready for leaf tasks
(docs/task-management.md:74-88): result in one sentence,
individually verifiable criteria, exactly one executing role,
write need within one area, completable in one session,
dependencies named, test type and evidence named, no open
human question.

| Task | Verdict | Reason |
|------|---------|--------|
| 34.7.1 step-ca container | keep as is | one area (`warden`), one result |
| 34.7.2 nginx TLS 8443 | keep as is | `smith`, `services/webui/` |
| 34.7.3 IdP bootstrap | **split** | two sessions, two proof kinds |
| 34.7.4 nginx OIDC paths | keep as is | `smith`, `services/webui/` |
| 34.7.5 resource servers | **split** | four services, several proofs |
| 34.7.6 WebUI login | **split** | BFF and WebUI are separable |
| 34.7.8 collector auth | keep as is | one area (`warden`), one result |
| 34.7.9 OTLP browser token | **split** | two roles, hence two areas |
| 34.7.11 documentation | keep as is | one area (`governance`) |

Every proposed task below declares exactly one executing
role and exactly one write area, matching the role table in
docs/workflow.md:241-249, plus its proof and its
dependencies. Where a first split still needed two roles or
two areas, it is split further (34.7.9.2 and 34.7.9.3).

### 6.1 Proposed splits for 34.7.3

- **34.7.3.1 IdP container and declarative bootstrap.**
  Result: pinned IdP runs in compose; declarative clients,
  users, and roles with RS256 per client and the section 2
  lifetimes. Role: `warden`. Write area: `config/`.
  Proof: discovery reachable internally over the compose
  network (the public-issuer proof needs TASK-34.7.4, which
  first routes the IdP path through nginx); section 2
  lifetimes observable on issued tokens; second bootstrap
  run reports zero created and zero updated.
  Depends on: none in this area (precondition 34.7.2).
- **34.7.3.2 admin-API bootstrap and secret provisioning.**
  Result: gated one-shot job authenticates with the static
  admin API key (`IDP_ADMIN_API_KEY`, section 1), sets
  `allowed_resources` idempotently under I7 with the
  section 1 retry and failure semantics, writes the admin
  `sub` as `RETENTION_ADMIN_SUB`, and provisions the JMS
  secret slots and rotation slots. Role: `warden`. Write
  area: `config/`. Proof: VC-8 (two runs, second run
  unchanged, `invalid_target` for an unlisted audience),
  the section 1 failure case with dependents unstarted,
  and the wrong-key case with no configuration written.
  Depends on: 34.7.3.1.

### 6.2 Proposed splits for 34.7.5

- **34.7.5.1 frontend resource server.** Result: bearer
  validation with exactly audience `frontend`, roles mapping
  for bearer tokens, FE-OTLP-NEG, management port. Role:
  `smith`. Write area: `frontend/`. Proof: VC-2 (half),
  VC-3 (FE-AUD-NEG), VC-13, VC-16 half (FE-OTLP-NEG), VC-12
  (frontend part). Depends on: 34.7.3.2, 34.7.6.1.
- **34.7.5.2 backend SOAP validation.** Result:
  pre-dispatch bearer validation (audience `backend`, `sub`
  required), owner from the exchanged token, BE-AUD-NEG,
  management port. Role: `smith`. Write area: `backend/`.
  Proof: VC-3 (BE-AUD-NEG), VC-4 (receiving half), VC-2
  (receiving `exp` half), VC-12 (backend part), VC-13
  (backend part). Depends on: 34.7.3.2.
- **34.7.5.3 backend JMS signing.** Result: HMAC-SHA256
  canonical encoding over correlation ID, error flag, and
  payload; signs with the new key during rotation. Role:
  `smith`. Write area: `backend/`. Proof: VC-14 (signing
  half, valid MAC accepted downstream), VC-15 (backend
  half). Depends on: 34.7.5.2, secret slots of 34.7.3.2.
- **34.7.5.4 frontend JMS verification.** Result:
  constant-time verification before delivery, discard into
  the timeout path, one verified reply per armed consumer.
  Role: `smith`. Write area: `frontend/`. Proof: VC-5,
  VC-14 (verifying half, flipped error flag discarded).
  Depends on: canonical encoding of 34.7.5.3, session
  consumer of 34.7.6.1.
- **34.7.5.5 operator services.** Result: audience
  `operator-service`, scope `operator:invoke` (binding
  scope name; Rauthy rejects dots in scope names,
  implementation finding of 34.7.3.1), assigned
  `azp`, OP-AUD-NEG, management port in the shared operator
  image. Role: `smith`. Write area:
  `backend/operator-service/`. Proof: VC-3 (OP-AUD-NEG),
  VC-6 (receiving half), VC-12 (operator part), VC-13
  (operator part). Depends on: 34.7.3.2.
- **34.7.5.6 frontend token exchange.** Result: frontend
  exchanges the user token for audience `backend` and sets
  the `Authorization` header in the SOAP interceptor.
  Role: `smith`. Write area: `frontend/`. Proof: VC-4
  (implementing half), VC-2 (exchange-token lifetime
  half). Depends on: 34.7.3.2, 34.7.6.1.
- **34.7.5.7 backend service token.** Result: backend
  fetches the `client_credentials` token for
  `operator-service` and attaches it to the operator call.
  Role: `smith`. Write area: `backend/`. Proof: VC-6
  (implementing half). Depends on: 34.7.3.2.

### 6.3 Proposed splits for 34.7.6 and 34.7.9

- **34.7.6.1 BFF login, session, refresh, logout.** Result:
  PKCE login, session cookie and CSRF, server-side refresh
  with the section 2 clocks, RP-initiated logout (server
  half). Role: `smith`. Write area: `frontend/`. Proof:
  VC-1, VC-10 (server half), VC-11. Depends on: 34.7.3.2.
- **34.7.6.2 WebUI sign-in and token handling.** Result:
  sign-in entry point, polling stop on logout, in-memory
  OTLP token fetch and renewal cycle in the page. Role:
  `smith`. Write area: `services/webui/`. Proof: VC-10
  (page half), VC-9 (browser half). Depends on: 34.7.6.1,
  34.7.9.1.
- **34.7.9.1 OTLP token endpoint.** Result: exchange mint
  with the section 3 rate bounds, audience inspection half
  of VC-16. Role: `smith`. Write area: `frontend/`. Proof:
  VC-9 (mint half), VC-16 (endpoint half), mint bound
  returns HTTP 429 beyond section 3. Depends on: 34.7.6.1,
  34.7.3.2.
- **34.7.9.2 OTLP path bound at nginx.** Result: rate zone
  on the `/otlp/` location in the nginx configuration.
  Role: `smith`. Write area: `services/webui/`. Proof:
  exports beyond the section 3 path rate receive HTTP 429
  from nginx while a parallel calculation succeeds.
  Depends on: 34.7.8.
- **34.7.9.3 collector audience consistency.** Result:
  collector configuration keeps audience `otlp-collector`
  consistent with the minted tokens, no scope enforced.
  Role: `warden`. Write area: `config/`. Proof: VC-9
  (collector half): valid-audience export accepted,
  wrong-audience export dropped with accepted-spans delta
  zero. Depends on: 34.7.8, 34.7.3.1.

## 7. Order and dependencies

1. **34.7.1** (step-ca) first: the trust anchor everything
   else verifies against. Then **34.7.2** (nginx TLS), then
   **34.7.3.1** (IdP container, clients, lifetimes), whose
   precondition is 34.7.2 because the IdP is reached through
   the TLS entry point. Provisioner-key access in the
   `webui` container: nginx and the renewal daemon share
   this container, but only the renewal daemon may read the
   step-ca provisioner key. The renewal daemon therefore
   runs under its own UID, distinct from the nginx UIDs,
   and the key is a read-only mount at
   `/run/secrets/stepca-provisioner.key` with mode 0400
   owned by that UID, sourced from an unversioned operator
   file under I7. Stories 34.7.1 and 34.7.2 must demonstrate
   that the nginx user cannot read the key while renewal
   and the triggered nginx reload still work.
2. **34.7.4** (OIDC paths through nginx) after 34.7.2 and
   34.7.3.1, because its first acceptance criterion needs
   the running IdP. Then **34.7.3.2** (admin-API bootstrap):
   no Java service may depend on the exchange before
   `allowed_resources` exists, which is why every consumer
   below lists 34.7.3.2 as a precondition and compose gates
   the start (section 1).
3. **34.7.5.2** and **34.7.5.5** next: stateless validation
   halves that only need the IdP. **34.7.6.1** in parallel to
   them (different module), then **34.7.5.1** (bearer path on
   the frontend needs the session shapes of 34.7.6.1).
4. **34.7.5.3** after 34.7.5.2 (same module, the canonical
   MAC encoding is fixed there), then **34.7.5.4** — the
   verifier needs the encoding contract, not the signing
   code, so the dependency is on the fixed encoding.
5. **34.7.8** (collector) after 34.7.3.1 (real IdP JWKS),
   independent of the Java tasks. **34.7.9.1** after
   34.7.6.1 and 34.7.3.2; **34.7.9.2** and **34.7.9.3** after
   34.7.8; **34.7.6.2** last in this area because the page consumes
   both the session behaviour and the mint endpoint.
6. Dependencies into the other lane, named only:
   **34.7.7** (per-user history) depends on 34.7.5.2
   (owner-from-`sub` write path) and on 34.7.6.1 (session
   principal for the read paths). **34.7.10** (test suite)
   depends on every implementation task of sections 6 and 7
   above and re-checks VC-5 and VC-10 end to end; the VC-1
   browser re-check AUTH-REFRESH-CC is dropped under
   TASK-60 (sections 2.4 and 5).
   **34.7.11** (documentation) is last and records the
   decisions of this document for operators.

## 8. Human decision on the session cap (2026-12-13)

Decided by the human on 2026-12-13 (TASK-47, recorded as a
comment there): the absolute cap is 8 h for both the IdP
session and the application session, with an idle timeout
of 3600 s. Every successful refresh restarts the rolling
7200 s refresh window, but never the two absolute bounds
(section 2). The values are set in story 34.7.3 and proven
in story 34.7.6. This point is decided and no longer open.
The rejected alternatives remain rejected: Option B (no
absolute cap) and Option C (24 h cap). The token lifetimes
themselves (300 s / 3600 s) stay inside the decided
silent-refresh intent.

## 9. References

- [design-login-and-token-propagation.md](design-login-and-token-propagation.md)
  — design sections 3, 6.4, 8, 9, and 12 (VC-1 to VC-16)
- [docs/SPECS.md](SPECS.md) — FR-40 to FR-52 (lines 116-128),
  NFR-16 (line 279), NFR-24 (line 287), NFR-28 (line 291),
  NFR-29 (line 292)
- [ADR-010](adr/ADR-010-rauthy-as-identity-provider.md) —
  RS256 per client (lines 69-75), allowed-resources
  constraint (lines 91-109)
- [ADR-011](adr/ADR-011-step-ca-tls-termination.md) — entry
  point and trust anchor (lines 35-49)
- [ADR-012](adr/ADR-012-token-propagation-service-to-service.md)
  — exchange (lines 58-71), reply-hop rule replaced by H4
  for one hop (lines 41-42)
- [ADR-013](adr/ADR-013-session-storage.md) — browser anchor
  (lines 43-50), silent-refresh intent (lines 52-59),
  exposure window (lines 91-94), rejected stores
  (lines 105-121)
- [ADR-014](adr/ADR-014-authenticated-otlp-endpoint.md) —
  audience without scope (lines 41-47), silent drop
  (lines 49-50), proof metric (lines 56-59)
- [concept-authentication.md](concept-authentication.md) —
  invariants I2 to I7 (lines 183-206)
- [docs/task-management.md](task-management.md) — Definition
  of Ready for leaf tasks (lines 74-88), write authority by
  role is in [docs/workflow.md](workflow.md) section 7
  (lines 236-249)
- [docs/testing.md](testing.md) — level selection
  (lines 51-65), gate evidence (lines 154-168)
- `podman-compose.yml` — current service layout without
  start gating (services from line 15)
