# PDR-001: Multi-user operation, roles, and per-user history

[README](../../README.md) → [docs/index.md](../index.md) →
**pdr/PDR-001-multi-user-roles-and-per-user-history.md**

## Date/author

- **Date:** 2026-12-12
- **Author:** governance

## Task ID

`TASK-34.2`

## Status

`proposed`

The decisions in the Decision section that the human has already taken
are recorded as decided. The open questions at the end are not decided
by this record. This PDR becomes `accepted` only after the human
answers them.

## Context

M4 introduces authentication and authorization for every component of
the Distributed Calculator. The rough concept in
[concept-authentication.md](../concept-authentication.md) already
records human decisions on scope, TLS, and the role model, and it
names open questions for stories 34.4 to 34.6. This PDR records the
product decisions for multi-user operation. It does not change the
specification and it does not pre-empt architecture decisions.

Today the product is single-user: FR-22 in [SPECS.md](../SPECS.md)
states "Single user; no authentication", section 1 lists multi-user
support and authentication as non-goals, and NFR-18 states that
multi-user support is out of scope. The history is global: FR-18
displays the newest 10 rows for everybody, the `CALCULATION` table in
section 5 has no user attribution, and the cleanup job in FR-19 keeps
only the last 10 entries overall. FR-29 and FR-31 fix the reply TTL
at 4 s and the timeout grace period at 60 s for the one user. Section
10 of the specification names multi-user preconditions as deferred.

The IdP spike (TASK-34.1.1.3 and TASK-34.1.1.4) proved facts this
PDR relies on, without deciding product behaviour:

- The access token is a signed JWT that carries a `roles` claim.
  `admin` maps to the admin role, `user1` and `user2` to the user
  role.
- `client_credentials` is advertised in discovery and its token is
  verifiable offline via JWKS. Such a token has no `sub` claim; it
  identifies a client, not a user.
- Authorization Code with PKCE (S256) works against the candidate
  IdP from a Spring Boot client.
- RP-initiated logout is advertised by the candidate IdP, and the
  spike proved the logout round trip back to the application.

Which identity provider is used, how tokens propagate, and where a
session is stored are architecture questions. They belong to the ADR
in story 34.4 and the design in story 34.5, not to this PDR.

## Decision

### Decided by the human (recorded here)

1. **Real multi-user operation.** M4 replaces the single-user
   assumption (FR-22, NFR-18). Several users work at the same time
   from the same deployment; each calculation is attributed to the
   user who submitted it.
2. **Two roles and three users.** The roles are `admin` and `user`.
   There are three users: `admin` with the admin role, and `user1`
   and `user2` with the user role. The username matches the role for
   the admin user. There are no further roles or users in M4.
3. **Per-user history replaces the global history.** The global
   display rule in FR-18 (newest 10 rows overall) is replaced by
   per-user attribution. How many entries each user sees is an open
   question below. The schema change this requires is specified in
   story 34.3 and built in story 34.7; this PDR only decides the
   product behaviour.
4. **The IdP login page is the login.** The WebUI has no login form
   of its own. Signing in happens on the login page of the identity
   provider that runs in the compose stack.
5. **The cleanup job is not a user.** The manual cleanup job acts
   without a user context (its service token carries no user
   identity, as proven in TASK-34.1.1.4). It must never appear as an
   author in a user's history.

### Open questions for the human

Each question below needs a human decision before the story named
with it starts. The recommendation is this PDR's proposal, not a
decision.

#### Q1 — Who sees whose history entries?

Owner: story 34.5 (design). Due: before story 34.5 starts.

- Option A: `admin` sees the history entries of all users, while
  `user1` and `user2` each see only their own entries. Pro: the
  admin role has a visible product effect, which fits an oversight
  role in a demo. Con: the admin user can read calculations of the
  other users.
- Option B: every user, including `admin`, sees only their own
  entries. Pro: uniform privacy, no cross-user reading. Con: in M4
  the admin role then has no decided product-visible difference;
  somebody must name another admin-only behaviour or the role is
  distinction without effect.
- Option C: `admin` sees own entries by default and all entries only
  after an explicit switch in the UI. Pro: combines both. Con: adds
  UI scope that no other document asks for.

Recommendation: Option A.

Decision needed from the human: Does `admin` see the history
entries of all users while `user1` and `user2` see only their own,
or does every user see only their own history entries?

#### Q2 — History depth and timeout rules with several users

Owner: story 34.6 (fine concept), with the specification delta in
story 34.3. Due: before story 34.6 starts.

Today FR-18 shows the newest 10 entries overall, FR-29 expires
replies after a 4 s TTL, and FR-31 keeps a timed-out result
readable for 60 s. With several users, "the last 10" can mean two
different things:

- Option A: the last 10 entries **per user**. Pro: every user
  always sees 10 of their own entries, independent of the others.
  Con: the cleanup job must retain 10 entries per user instead of
  10 overall, which changes FR-19 and FR-35.
- Option B: the last 10 entries **overall**, filtered per user.
  Pro: FR-19 and FR-35 stay unchanged. Con: a user can see far
  fewer than 10 own entries, or none, depending on the activity of
  the others; the displayed count becomes unpredictable.

For the timeout rules the options are to keep the 4 s TTL and the
60 s grace period unchanged per calculation, or to re-tune them for
multi-user load. Keeping them unchanged is recommended: FR-29
discards late replies regardless of the user, FR-31 marks only the
timed-out correlation ID, and a timeout result must be readable
only by the user who submitted that calculation. How concurrent
requests are isolated technically (for example by correlation ID
selector or by per-client queues) is a design question for stories
34.5 and 34.6 and is deliberately not decided here.

Recommendation: Option A for the per-user depth of 10, and unchanged
4 s / 60 s rules per calculation.

Decision needed from the human: Does "last 10" mean the last 10
entries per user, and do the 4 s TTL (FR-29) and 60 s grace period
(FR-31) stay unchanged when several users calculate at the same
time?

#### Q3 — Telemetry when the browser has no valid token

Owner: story 34.4 (ADR) for securing the OTLP endpoint, story 34.5
(design) for the browser token. Due: before story 34.4 starts.

The concept decides that every component authenticates, including
the OTLP endpoint; this replaces the accepted risk in ADR-006. If
the endpoint requires authentication, the browser SDK needs a token
to send telemetry. That token can expire or be missing while the
user keeps calculating. The product behaviour in that case is open:

- Option A: unauthenticated telemetry is rejected, the calculation
  itself keeps working, and the user is not told. Pro: the core
  product never fails because of telemetry. Con: telemetry has
  silent gaps until the token works again.
- Option B: unauthenticated telemetry is rejected and the user gets
  a visible notice, but calculation keeps working. Pro: the gap is
  visible. Con: adds a user-facing state for an internal concern.
- Option C: without a valid telemetry token the calculation is
  blocked too. Pro: no gap can go unnoticed. Con: telemetry couples
  into the core product path; a token problem would stop the demo.

Which token the browser uses and how it is refreshed is a design
question for story 34.5. This PDR decides only the visible product
behaviour. Recommendation: Option A, with the gap visible to the
operator (for example in logs or metrics), not to the user.

Decision needed from the human: If the browser token for telemetry
is missing or expired, is telemetry silently rejected while
calculation continues, is the user shown a notice, or is calculation
blocked as well?

#### Q4 — Session and logout behaviour

Owner: story 34.4 (ADR) for session storage, story 34.5 (design).
Due: before story 34.5 starts.

Where a session is stored (for example server-side or in the
browser) is an architecture decision and stays open here. The
product-visible behaviour after logout is open:

- Option A: logout ends the session at the identity provider (the
  candidate supports RP-initiated logout, proven in the spike) and
  in the application. Afterwards every protected view requires a
  new sign-in, and polling for results stops. Pro: logout really
  signs the user out everywhere in this product. Con: the user
  signs in again at the IdP page for the next calculation.
- Option B: logout ends only the application session; the IdP
  session continues, so the next sign-in can succeed without
  entering credentials again. Pro: faster re-entry. Con: "logged
  out" does not mean signed out at the IdP, which surprises users
  on shared machines.

Related and also undecided: when a token or session expires while
the user is active, the product either refreshes silently or asks
for a new sign-in. That choice interacts with Q3, because the
browser telemetry token is affected either way.

Recommendation: Option A for logout. For expiry, silent refresh
while the IdP session is valid, with a new sign-in only after the
IdP session ends.

Decision needed from the human: Does logout end the session at the
identity provider as well as in the application, and should an
expiring token be refreshed silently or force a new sign-in?

### Explicitly not part of M4

- A custom login form or login page in the WebUI.
- User self-service at the IdP (registration, password change or
  reset flows as product features) and administration UI for users.
- Further roles or users beyond `admin`, `user1`, and `user2`.
- The choice of the identity provider (story 34.4), the token
  propagation design (story 34.5), and the storage of the session
  (stories 34.4 and 34.5).
- Changes to `docs/SPECS.md` and `docs/PROJECT.md` by this PDR.
  Section 1 (goals and non-goals), section 2 (actor), FR-15, FR-18,
  FR-19, FR-22, FR-29, FR-31, FR-35, section 4 (`GET /api/history`),
  section 5 (user attribution in `CALCULATION`), NFR-18, NFR-20,
  sections 8 to 10 are affected and are updated by the SPEC delta in
  story 34.3, followed by the PROJECT.md update in the same story.
- Cleanup of the still formally active M1 to M3 backlog state,
  old worktrees, and old branches; the concept assigns that to
  another session.
- Production deployment beyond the local compose stack and CI.

## Consequences

- Positive: multi-user operation, the role model, and per-user
  attribution become traceable product decisions instead of implicit
  assumptions; the spike facts on the `roles` claim, offline
  validation, and RP-initiated logout support the decided behaviour.
- Positive: the replacement of the global history by per-user
  attribution is named once, so story 34.3 can derive the SPEC delta
  without re-deciding product behaviour.
- Negative: until the human answers Q1 to Q4, stories 34.3 to 34.6
  cannot fully specify history visibility, retention, telemetry
  failure behaviour, and session expiry.
- Negative: per-user attribution and per-user retention require a
  schema change and a rework of the cleanup job (FR-19, FR-35).
- Risks: the candidate IdP is a 0.x release; if the ADR in story
  34.4 picks another provider, the product decisions here still
  hold, but the proven token facts must be re-checked for that
  provider.

## Alternatives

- Keep the global history and only add logins — rejected, because
  the human decided real multi-user operation with per-user
  attribution, and a global history would show one user's
  calculations to the others.
- Three roles (`admin`, `user1`, `user2`) instead of two roles and
  three users — rejected, because the human decided two roles with
  usernames matching the role where applicable.
- Build a login form in the WebUI — rejected, because the IdP login
  page is accepted and a form of our own would duplicate the IdP
  sign-in.
- Decide the open questions inside this PDR without the human —
  rejected, because history visibility, telemetry failure
  behaviour, and logout scope are product decisions for the human.

## References

- [concept-authentication.md](../concept-authentication.md) —
  rough concept, decided scope, open questions in section 7
- [SPECS.md](../SPECS.md) — binding specification; changed only via
  the SPEC delta in story 34.3
- [PROJECT.md](../PROJECT.md) — project overview; updated via story
  34.3
- [PDR README](README.md) — format, naming, and status rules
- TASK-34.2 — this triggering story
- TASK-34.1.1.3 — spike evidence on token format, `roles` claim,
  `client_credentials`, and bootstrap
- TASK-34.1.1.4 — spike evidence on PKCE login, role mapping,
  offline validation, and RP-initiated logout
- Story 34.3 — SPEC delta for this decision
- Story 34.4 — ADR on the IdP choice, OTLP securing, and session
  storage
- Story 34.5 — design of login, token propagation, and per-user
  history
- Story 34.6 — fine concept, including timeout behaviour under
  concurrent use
