# PDR-001: Multi-user operation, roles, and per-user history

[README](../../README.md) → [docs/index.md](../index.md) →
**pdr/PDR-001-multi-user-roles-and-per-user-history.md**

## Date/author

- **Date:** 2026-12-12
- **Author:** governance

## Task ID

`TASK-34.2`

## Status

`accepted`

The human decided the remaining questions Q1 to Q4 below on
2026-12-12. The options considered are retained in those sections
for traceability; the chosen and the rejected options are marked.
On the same date the human also decided conditions C1 to C3 from
the Devil gate to TASK-34.2; they are recorded below Q4. On
2026-12-12 the human also partially answered Devil-gate condition
C4 to TASK-34.2; the decision and the parts that remain open are
recorded in the C4 section below Q4. On 2026-12-13 the human
amended decision C2: entries with status `error` are treated
for `admin` like normal result entries (amendment below Q4).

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
   per-user attribution. Visibility and display depth are decided
   in Q1 and Q2 below and, for the admin view, in condition C1:
   `user1` and `user2` see their own newest 10 entries, while the
   admin view is the union of the newest 10 entries per user (up
   to 30 rows with the three M4 users). Display and retention are
   two different rules: retention keeps the newest 10 entries for
   `user1` and `user2`, but does not truncate the entries of the
   admin user to 10; condition C4 below decides this. Opening a
   result via `GET /api/results/{id}` follows condition C2 below,
   and existing entries without an owner follow condition C3. The
   schema change
   this requires is specified in
   story 34.3 and built in story 34.7; this PDR only decides the
   product behaviour.
4. **The IdP login page is the login.** The WebUI has no login form
   of its own. Signing in happens on the login page of the identity
   provider that runs in the compose stack.
5. **The cleanup job is not a user.** The manual cleanup job acts
   without a user context (its service token carries no user
   identity, as proven in TASK-34.1.1.4). It must never appear as an
   author in a user's history.

### Questions decided by the human on 2026-12-12

Each question below was decided by the human on 2026-12-12. The
options are retained so the alternatives stay traceable; the chosen
option and the rejected options are marked in each section. Parts
that belong to the ADR or the design stay with the story named in
each section.

#### Q1 — Who sees whose history entries?

Owner: story 34.5 (design). Due: before story 34.5 starts.

- **Option A — chosen:** `admin` sees the history entries of all
  users, while `user1` and `user2` each see only their own entries.
  Pro: the admin role has a visible product effect, which fits an
  oversight role in a demo. Con: the admin user can read
  calculations of the other users; condition C2 below limits this
  for opening timeout entries.
- **Option B — rejected:** every user, including `admin`, sees only
  their own entries. Pro: uniform privacy, no cross-user reading.
  Con: in M4 the admin role then has no decided product-visible
  difference; somebody must name another admin-only behaviour or
  the role is distinction without effect.
- **Option C — rejected:** `admin` sees own entries by default and
  all entries only after an explicit switch in the UI. Pro:
  combines both. Con: adds UI scope that no other document asks
  for.

**Decision (2026-12-12):** Option A is chosen. `admin` sees the
entries of all users; `user1` and `user2` see only their own
entries. Combined with Q2 and condition C1, the admin view is the
union of the newest 10 entries per user; this is the display rule
only and does not limit retention under condition C4 below.
Seeing a timeout row of
another user in that view does not permit opening it; condition
C2 governs retrieval. Reason: the admin role gets the visible
oversight effect decided for M4, while the entries of `user1` and
`user2` stay private to each regular user as against each other.

#### Q2 — History depth and timeout rules with several users

Owner: story 34.6 (fine concept), with the specification delta in
story 34.3. Due: before story 34.6 starts.

Today FR-18 shows the newest 10 entries overall, FR-29 expires
replies after a 4 s TTL, and FR-31 keeps a timed-out result
readable for 60 s. With several users, "the last 10" can mean two
different things:

- **Option A — chosen:** the last 10 entries **per user**. Pro:
  every user always sees 10 of their own entries, independent of
  the others. Con: the cleanup job must retain per user instead
  of 10 overall, which changes FR-19 and FR-35. Condition C4
  below later qualifies the retention part of this option: the
  10-entry retention cap applies to `user1` and `user2`, while
  the entries of the admin user are retained in full. The
  display part of this option is unchanged by C4.
- **Option B — rejected:** the last 10 entries **overall**,
  filtered per user. Pro: FR-19 and FR-35 stay unchanged. Con: a
  user can see far fewer than 10 own entries, or none, depending on
  the activity of the others; the displayed count becomes
  unpredictable.

For the timeout rules the options are to keep the 4 s TTL and the
60 s grace period unchanged per calculation, or to re-tune them for
multi-user load. Keeping them unchanged was recommended: FR-29
discards late replies regardless of the user, FR-31 marks only the
timed-out correlation ID, and a timeout result must be readable
only by the user who submitted that calculation — also against
`admin`; condition C2 below decides this. How concurrent
requests are isolated technically (for example by correlation ID
selector or by per-client queues) is a design question for stories
34.5 and 34.6 and is deliberately not decided here.

**Decision (2026-12-12):** "Last 10" means the last 10 entries per
user (Option A chosen, Option B rejected). For `admin` this yields
the union of the per-user sets under condition C1, not 10 rows
overall. This union is the display rule. Retention is a separate
rule, qualified by condition C4 below: the newest 10 entries are
retained for `user1` and `user2`, while the entries of the admin
user are not truncated to 10 and remain retained in full. The
4 s TTL in FR-29 and the 60 s grace period in FR-31 stay
unchanged per calculation; re-tuning them for multi-user load
is rejected. Reason: every user gets a predictable count of
their own entries, and the existing timeout semantics stay
valid per calculation.

#### Q3 — Telemetry when the browser has no valid token

Owner: story 34.4 (ADR) for securing the OTLP endpoint, story 34.5
(design) for the browser token. Due: before story 34.4 starts.

The concept decides that every component authenticates, including
the OTLP endpoint; this replaces the accepted risk in ADR-006. If
the endpoint requires authentication, the browser SDK needs a token
to send telemetry. That token can expire or be missing while the
user keeps calculating. The product behaviour in that case was
open:

- **Option A — chosen:** unauthenticated telemetry is rejected, the
  calculation itself keeps working, and the user is not told. Pro:
  the core product never fails because of telemetry. Con: telemetry
  has silent gaps until the token works again.
- **Option B — rejected:** unauthenticated telemetry is rejected
  and the user gets a visible notice, but calculation keeps
  working. Pro: the gap is visible. Con: adds a user-facing state
  for an internal concern.
- **Option C — rejected:** without a valid telemetry token the
  calculation is blocked too. Pro: no gap can go unnoticed. Con:
  telemetry couples into the core product path; a token problem
  would stop the demo.

Which token the browser uses and how it is refreshed is a design
question for story 34.5. This PDR decides only the visible product
behaviour.

**Decision (2026-12-12):** Option A is chosen. Telemetry without a
valid token is silently discarded, and calculation continues. The
user is not told. Reason: the core product must never fail because
of telemetry; silent telemetry gaps are accepted.

#### Q4 — Session and logout behaviour

Owner: story 34.4 (ADR) for session storage, story 34.5 (design).
Due: before story 34.5 starts.

Where a session is stored (for example server-side or in the
browser) is an architecture decision and stays open here. The
product-visible behaviour after logout was open:

- **Option A — chosen:** logout ends the session at the identity
  provider (the candidate supports RP-initiated logout, proven in
  the spike) and in the application. Afterwards every protected
  view requires a new sign-in, and polling for results stops. Pro:
  logout really signs the user out everywhere in this product.
  Con: the user signs in again at the IdP page for the next
  calculation.
- **Option B — rejected:** logout ends only the application
  session; the IdP session continues, so the next sign-in can
  succeed without entering credentials again. Pro: faster
  re-entry. Con: "logged out" does not mean signed out at the IdP,
  which surprises users on shared machines.

Related was the behaviour when a token or session expires while
the user is active: silent refresh, or a forced new sign-in. That
choice interacts with Q3, because the browser telemetry token is
affected either way.

**Decision (2026-12-12):** Option A is chosen for logout:
RP-initiated logout ends the IdP session and the application
session. An expiring token is refreshed silently until the IdP
session ends; only then is a new sign-in required. Option B is
rejected. Reason: logout must sign the user out everywhere in this
product, and silent refresh avoids interrupting an active user.

### Devil-gate conditions decided by the human (2026-12-12)

The Devil gate to TASK-34.2 formulated conditions C1 to C4 that
required product decisions. The human decided C1 to C3 on
2026-12-12, as recorded here, and partially answered C4 on the
same date. Story 34.3 derives the SPEC delta from these
decisions; it does not decide this product behaviour again. The
parts of C4 that remain open belong to stories 34.5 and 34.6, as
recorded in the C4 section below.

#### C1 — Admin view depth (Devil-gate condition C1 to TASK-34.2)

**Decision (2026-12-12):** The admin view is the union of the
newest 10 entries per user. With the three M4 users this is up to
30 rows. FR-15 and FR-18 today fix the count at 10 and must be
changed accordingly in the SPEC delta in story 34.3. This PDR
names that consequence only; it does not change `docs/SPECS.md`.
C1 is a display rule only. It remains unchanged by condition C4
below and does not state that the entries of the admin user are
retained only up to 10; retention is decided separately in C4.

#### C2 — Reading `GET /api/results/{id}` (Devil-gate condition C2)

**Decision (2026-12-12):** `admin` may open normal result entries
of other users via `GET /api/results/{id}`, but may not open
timeout entries of other users. A timeout entry remains readable
only by the user who submitted that calculation. `admin` sees
timeout rows of other users in the list, but cannot open them;
retrieval of another user's timeout entry is refused without
revealing its existence. That the admin may open other users'
normal entries is an exception to the rule `owner = sub` in
invariant I1 of the concept; timeout entries are excluded from
that exception, so for them `owner = sub` also applies against
`admin`. The check is performed server-side.

#### C3 — Entries without an owner (Devil-gate condition C3)

**Decision (2026-12-12):** Existing entries from M1 to M3 that
have no user attribution are assigned to the admin user. Nothing
is deleted and nothing is kept invisible. As entries of the
admin user, they fall under the retention rule in condition C4
below; whether more than the newest 10 of them are shown in the
admin view remains governed by the display rule in C1.

#### C4 — Retention for the admin (Devil-gate condition C4)

**Decision (2026-12-12):** This decision partially answers
Devil-gate condition C4 to TASK-34.2. Per-user retention of the
newest 10 entries applies to `user1` and `user2`. The entries of
the admin user are not truncated to 10; they remain retained in
full. Display and retention are therefore two different rules:
the display rule in C1 is unchanged, so the admin view remains
the union of the newest 10 entries per user, at most 30 rows
with the three M4 users, while retention of admin entries is
not limited to those displayed 10 per user.

C4 is only partially closed by this decision. Two parts remain
open and belong to stories 34.5 and 34.6: how the cleanup job,
which has no `sub`, determines the owners of entries, and the
semantics of FR-19 and FR-35, namely dry-run and confirmation.
This PDR does not decide those two parts.

#### Amendment of 2026-12-13 — `error` entries for `admin`

**Amendment (2026-12-13):** The human clarified decision C2
above: entries with status `error` are treated for `admin`
like normal result entries. `admin` may therefore open other
users' entries with status `done` or `error` via
`GET /api/results/{id}`; only entries with status `timeout`
remain refused to `admin` and readable only by the submitting
user. Decision C2 as recorded on 2026-12-12 is otherwise
unchanged.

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
  That delta must also implement the FR-15 and FR-18 count change
  required by C1, the read rule for `GET /api/results/{id}` in C2,
  the assignment of ownerless entries under C3, and the retention
  distinction in C4 (newest 10 retained for `user1` and `user2`,
  admin entries retained in full); it derives these from this
  PDR and does not decide them anew. FR-19 and FR-35 are affected
  by the retention distinction, but how the cleanup job without
  a `sub` determines owners and the FR-19 and FR-35 semantics
  (dry-run and confirmation) remain open under C4 and belong to
  stories 34.5 and 34.6.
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
  without re-deciding product behaviour. This also covers
  conditions C1 to C3 and the decided part of C4, including the
  FR-15 and FR-18 change in C1; story 34.3 implements them in the
  specification, it does not decide them anew.
- Negative: the admin view can show up to 30 rows (C1), and it
  lists timeout rows of other users that `admin` cannot open
  (C2); existing ownerless entries become entries of the admin
  user (C3). The entries of the admin user are retained in full
  and are not truncated to the 10 entries shown per user in the
  admin view (C4).
- Negative: the decisions are only product behaviour. The SPEC
  delta, the schema change, and the implementation still follow in
  stories 34.3 to 34.7; until then the specification stays
  single-user.
- Negative: per-user attribution and the retention distinction
  in C4 require a schema change and a rework of the cleanup job
  (FR-19, FR-35). Retention keeps the newest 10 entries for
  `user1` and `user2` and all entries of the admin user.
- Negative: condition C4 is only partially closed. How the
  cleanup job without a `sub` determines owners, and the
  semantics of FR-19 and FR-35 (dry-run and confirmation),
  remain open and belong to stories 34.5 and 34.6.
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
  The human decided Q1 to Q4 on 2026-12-12; the rejected options
  stay marked in those sections.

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
