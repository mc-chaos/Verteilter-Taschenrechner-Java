# Per-user history, read rule, retention and test design

[README](../README.md) → [docs/index.md](index.md) →
**design-per-user-history-and-test-design.md**

**Task:** TASK-34.5.2 (story 34.5, design lane)
**Status:** design fixing for stories 34.6 and 34.7. It does not
implement anything and changes no specification text, no ADR,
and no PDR.
**Scope:** the `CALCULATION` schema extension with a
`NOT NULL` owner and the owner migration, the read rule for the
history list and for `GET /api/results/{id}`, per-user retention
for the cleanup job including dry-run and apply, and the test
design for authentication, authorisation, and per-user history
including the certificate checks.
**Out of scope:** login, session, token propagation, and role
sources. Those are fixed by TASK-34.5.1 in
[design-login-and-token-propagation.md](design-login-and-token-propagation.md);
this document cites them and does not repeat or contradict
them.

Every fixing cites its source with file and line. A behaviour
that is intended but not proven is written as a verification
condition with the owning story, never as a fact.

## 1. Decisions at a glance

1. The `calculation` table gains `owner`, `status`,
   `correlation_id`, `error_code`, and `resolved_at`.
   `owner` is `NOT NULL`. `correlation_id` is unique and
   `NOT NULL`. `status` is `NOT NULL` with the values
   `done`, `error`, `timeout`. `resolved_at` is `NOT NULL`
   and stamps the resolution decision. `result` becomes
   nullable so that an `error` row can store
   `result = null` (section 2).
2. Ownerless M1-M3 rows are migrated to the admin user. The
   migration also backfills `status = 'done'` and a
   deterministic, unique `correlation_id` per row, so the
   migrated rows satisfy FR-44 and can be opened (section 2.4,
   finding 34.3-R1; decided by the human, H-H1, section 9).
3. The owner always comes from the validated token `sub` and
   the admin flag from the validated `roles` claim, never
   from request input (section 4.1;
   docs/design-login-and-token-propagation.md:563-582).
4. The single-result read is one atomic server-side predicate
   on the stored row: owner match, or admin flag plus stored
   status `done` or `error`. A stored `timeout` row is
   readable by its owner only within 60 s of `resolved_at`;
   after that the predicate excludes it for every caller
   and the answer is the same uniform 404 as for an unknown
   ID (section 4.3, findings 34.2-R3, 34.2-R4, S1).
5. A foreign entry is refused to everyone but its owner,
   `admin` included, in every in-memory status, `pending`
   included. The timeout transition wins in both insert
   orders (sections 3 and 4.4; decided by the human, H-H2,
   section 9; findings S2 and F1).
6. Retention retains the newest 10 entries per non-admin owner
   and all entries of the admin owner. The job enumerates
   owners from the stored `owner` column; it needs and uses
   no `sub` of its own. An apply run whose admin exemption
   cannot be verified deletes nothing (section 5).
7. The admin union caps each owner at the newest 10 and has
   no outer limit; at most 30 rows follow from exactly
   three M4 users, not from the query (section 4.2;
   decided by the human, S6, section 10).
8. The frontend database role may write only timeout rows;
   all other writes stay with the backend. The originally
   intended procedure-only rule (no direct insert or update
   by the frontend role) is not enforceable in H2 2.5.252;
   the human accepted this deviation as option (a) for
   TASK-34.7.3.3. Binding the write to the caller's own
   correlation ID and owner remains an application-layer
   duty (section 3; F6 in section 10).
9. The automated checks are fixed in section 7 with subject,
   expected result, and owning story per check. Certificate
   verification is never disabled globally (invariant I8,
   docs/concept-authentication.md:207-208).

## 2. Schema extension and migration (AC 1)

### 2.1 Current state, read from the worktree

The table today has exactly six columns:
`backend/src/main/resources/schema.sql:1-10` creates
`id`, `a`, `b`, `operator`, `result`, `created_at`, with
`result` declared `NOT NULL`
(backend/src/main/resources/schema.sql:6), plus a
descending index on `id`
(backend/src/main/resources/schema.sql:10). There is no owner,
no status, and no correlation column. The backend insert
writes `(a, b, operator, result)` only
(`backend-java/calculation/CalculationRepository.java:16-23`).
The endpoint stores a row only on the success path, after
evaluation and before publishing the result
(`backend-java/ws/CalculationEndpoint.java:103-108`). On a
`CalculationException` it publishes an error reply with the
generic code and stores nothing
(`backend-java/ws/CalculationEndpoint.java:109-111`). The
endpoint code contains no path that returns a SOAP fault.
The
frontend history query is global:
`ORDER BY id DESC LIMIT 10`
(`frontend-java/history/HistoryRepository.java:18-27`), and
the history DTO has no status, correlation ID, or owner
(`frontend-java/api/ApiModels.java:26`). The specification
already names the target shape: section 5 of
`docs/SPECS.md:212-229` lists `owner`, `status`, and
`correlation_id` in addition to the existing columns, and
FR-44 requires all three fields per row
(`docs/SPECS.md:120`). This section fixes the concrete
extension, including the one column the specification text
implies but its table omits (section 2.3).

### 2.2 Target columns and constraints

| Column | Type | Null | Rule |
|--------|------|------|------|
| `owner` | `VARCHAR(255)` | no | token `sub` (FR-43) |
| `status` | `VARCHAR(255)` | no | `done`, `error`, `timeout` |
| `correlation_id` | `VARCHAR(255)` | no | unique, FR-32 UUID |
| `error_code` | `VARCHAR(255)` | yes | generic code only |
| `resolved_at` | `TIMESTAMP` | no | decision time of resolution |

- `owner` is `NOT NULL` (routed note N1,
  `docs/uebergabe-m4.md:381-383`). A stored value is always
  a validated `sub`; a token without `sub` is rejected
  before any write
  (docs/design-login-and-token-propagation.md:593-608).
- `status` carries only the three resolved values of
  `docs/SPECS.md:223`. `pending` is not a stored status; it
  exists only in the frontend in-memory store (section 3).
- `resolved_at` stamps when the resolution was decided:
  insert time for backend `done`/`error` rows, expiry time
  for frontend `timeout` rows. It is the age base for the
  60 s grace of stored `timeout` rows in section 4.3
  (finding S1, FR-31). Migrated legacy rows take their
  `created_at` value (section 2.5).
- `correlation_id` is `UNIQUE`. The frontend generates one
  UUID per request (`docs/SPECS.md:108`, FR-32; current code
  `frontend-java/api/CalculationController.java:55`), and the
  in-memory store already rejects a duplicate arm
  (`frontend-java/pending/PendingResults.java:111-115`).
  The database constraint is the durable form of the same
  rule and is the technical base of the atomic read
  predicate in section 4.3.
- Indexes: retain `idx_calculation_id_desc` for the admin
  union ordering, add `(owner, id DESC)` for the per-user
  newest-10 query and for per-owner retention counting.
  The unique index on `correlation_id` serves the
  single-result read.

### 2.3 The `error_code` column and the stored error row

Finding 34.3-F3 fixes the stored content of an `error` row:
`result` stays `null`, and the error object carries only
the generic code under FR-38 and FR-39, never an exception
message, a stack trace, or an internal path
(`docs/SPECS.md:118`, FR-42; `docs/SPECS.md:227-229`,
section 5; `docs/uebergabe-m4.md:504-507`). The section 5
table has no error column, although its text says only the
generic code is kept (`docs/SPECS.md:228-229`). This design
adds `error_code` as the storage place for that code:

- `status = 'error'` implies `result IS NULL` and
  `error_code` holds the generic code, for example
  `DIVISION_BY_ZERO` or `INVALID_OPERAND` as produced today
  (`backend-java/calculation/CalculationService.java:38-45`).
- `status = 'done'` implies `error_code IS NULL` and a
  non-null `result`.
- `status = 'timeout'` implies `result IS NULL`; whether an
  `error_code` is stored for timeout rows follows the
  pending-store convention today (`errorCode = TIMEOUT`,
  `frontend-java/pending/PendingResults.java:58`) and is fixed in
  story 34.6.
  The read rule does not depend on it.

Removing the `NOT NULL` constraint from `result` is a
deliberate schema change against
backend/src/main/resources/schema.sql:6; without it
no `error` or `timeout` row can be stored at all. The
alternative — retaining the error text only in the in-memory
pending store — fails once that store sweeps resolved
entries after the 60 s grace period
(`frontend-java/pending/PendingResults.java:144-151`) while the row
must stay
readable in the per-user listing.

### 2.4 Migration of ownerless M1-M3 rows (34.3-R1)

FR-45 assigns ownerless M1-M3 rows to the admin user and
states that the migration deletes nothing and hides no
entry (`docs/SPECS.md:121`); PDR-001 C3 decides the same
(`docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md:296-301`).
Finding 34.3-R1 adds the missing part: those rows have
neither `status` nor `correlation_id`, so after an
owner-only migration they would violate FR-44 and could not
be opened through the result endpoint
(`docs/uebergabe-m4.md:516-518`). Excluding the old rows is
not an option; it would contradict C3. This design fixes
the backfill values:

- **`owner`:** the `sub` value of the admin user. The
  username `admin` is not assumed to equal `sub`; story
  34.7 must read the admin `sub` from the IdP bootstrap
  data and fail closed if it cannot (verification condition
  VC-H1, section 8). PDR-001 fixes the username-to-role
  match only at the user level
  (`docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md:76-79`).
- **`status`:** `'done'` for every migrated row. Reason:
  the M1-M3 write path stored a row only after a successful
  evaluation and always with a non-null `result`
  (backend-java/ws/CalculationEndpoint.java:103-108;
  backend-java/calculation/CalculationRepository.java:16-23;
  backend/src/main/resources/schema.sql:6). A stored
  legacy row is therefore semantically a completed
  calculation, never an error or a timeout.
- **`correlation_id`:** one deterministic UUID per row,
  derived from the row `id` under a fixed migration
  namespace (for example a name-based UUID over the string
  `m1-m3-migration:` plus the decimal `id`). The value is
  unique per row, stable across a repeated migration run,
  and satisfies the UUID shape of FR-32 so the row can be
  opened through `GET /api/results/{correlationId}`.

Rejected alternatives:

- *Leave `correlation_id` null:* violates FR-44 and makes
  the row unopenable; also blocks the `NOT NULL` and the
  unique constraint.
- *One shared constant for all legacy rows:* destroys
  uniqueness; opening by correlation ID would be ambiguous
  and the uniform-404 rule could not be evaluated per row.
- *A fresh random UUID per migration run:* works once, but
  a partially applied migration that is re-run produces
  different values for rows not yet stamped and is not
  auditable against the row `id`. Deterministic derivation
  makes the migration idempotent by construction.
- *Derive the value from `created_at`:* timestamps are not
  unique per row and collide on bulk-seeded data.

Decision (2026-12-13, H-H1): a synthetic legacy correlation
ID is acceptable as an FR-32 value. Migrated rows receive
`status = 'done'` and one deterministic UUID per row,
derived from the row `id` (section 9). The functional
requirement — every migrated row openable by its admin
owner — cannot be met without some stamped value.

### 2.5 Migration order and idempotence

The schema is initialised on startup (`docs/SPECS.md:109`,
FR-33; `CREATE TABLE IF NOT EXISTS` in
backend/src/main/resources/schema.sql:1 only covers a
fresh database). Story 34.7 therefore needs an
explicit, ordered migration for an existing table:

1. Add `owner`, `status`, `correlation_id`, `error_code`,
   `resolved_at` as nullable columns if absent.
2. Backfill `owner` for rows where it is null (section
   2.4); backfill `status = 'done'` and the deterministic
   `correlation_id` where they are null; backfill
   `resolved_at` from `created_at` where it is null.
3. Verify no null remains in `owner`, `status`,
   `correlation_id`, or `resolved_at`; fail startup loudly
   otherwise instead of serving rows that violate FR-44.
4. Set `owner`, `status`, `correlation_id`, `resolved_at`
   to `NOT NULL`,
   remove the `NOT NULL` constraint from `result`, add the
   unique constraint on `correlation_id` and the
   `(owner, id DESC)` index.

Every step touches only rows still carrying nulls, so a
second run changes nothing; the migration is idempotent.
It deletes no row and hides no row (FR-45). That statement
covers the migration only. Retention deletes later, under
section 5 (condition C12, `docs/uebergabe-m4.md:422-424`).

## 3. Write path: attribution and stored state

The read rule in section 4 stands or falls with what the
write path stores. Three fixings, all for story 34.7:

1. **Owner at submission.** The frontend arms the pending
   entry bound to the validated principal `sub`. The
   principal comes from the BFF session for browser clients
   and from the validated bearer token for non-browser API
   clients; both paths carry a validated `sub` (finding
   F5; docs/design-login-and-token-propagation.md:376-384).
   Today the frontend arms without an owner
   (frontend-java/api/CalculationController.java:58-61;
   the Entry class in
   frontend-java/pending/PendingResults.java:34-40 has no
   owner field). The backend takes the owner from the exchanged
   token `sub`, never from the SOAP body or header
   (docs/design-login-and-token-propagation.md:426-430;
   `docs/SPECS.md:119`, FR-43).
2. **Persist before publish, errors included.** Today the
   backend stores only success rows and publishes errors
   without a row (backend-java/ws/CalculationEndpoint.java:103-111).
   M4
   requires the error row in the database (section 2.3):
   the backend inserts the row with `owner`, `status`,
   `correlation_id`, `error_code`, and `resolved_at`
   before publishing the
   reply, for `done` and for `error` alike. A calculation
   error retains the existing reply channel with the generic
   code (`docs/SPECS.md:115`, FR-39); only the missing row
   is added.
3. **Timeout row and the timeout-wins race (S2, F6).**
   A timeout is decided in the frontend when the scheduled
   `expire()` runs after 4 s
   (`frontend-java/pending/PendingResults.java:53-61`;
   `frontend-java/pending/PendingResults.java:116-121`).
   Authority rule: the frontend timeout decision wins over
   any stored row for the same correlation ID, in both
   insert orders. The user therefore sees `timeout`, and
   no foreign caller can open the row. Mechanism, in one
   frontend transaction at expiry: insert the `timeout`
   row with the armed principal owner, `result = null`,
   and `resolved_at` set to the expiry time. If the unique
   constraint on `correlation_id` rejects the insert
   because a backend `done`/`error` row landed first, the
   same transaction supersedes that single row: it sets
   `status = 'timeout'`, `result = null`, and
   `resolved_at` to the expiry time, still with the armed
   principal as owner. If instead the backend insert lands
   second, its unique conflict discards it with a generic
   log entry and no user-visible detail. Either way
   exactly one stored row remains and it says `timeout`.
   The rejected alternative — the backend or a backend
   sweep writes the timeout row — is not chosen for M4:
   the backend never learns that the frontend consumer
   expired, a sweep would need a second decision channel
   and would supersede only after the fact, and the
   specification puts H2 writing with the backend only
   for calculation rows.

   **Accepted deviation from the procedure-only rule
   (TASK-34.7.3.3, option (a), decided by the human).**
   The fine concept intended that the frontend role may
   write a timeout row only through a procedure, with no
   direct `INSERT` or `UPDATE`. H2 2.5.252 cannot enforce
   that split: it has no grantable `EXECUTE` right, no
   column-level grants, and an alias runs with the
   caller's rights, so no definer-rights procedure exists.
   The enforceable boundary implemented instead (commit
   `61fdfc7`; mechanism and evidence in
   `config/db/README.md`) is: no `DELETE` grant for the
   frontend role, plus triggers that restrict inserts to
   the timeout-row shape of the fine concept (section 4
   of that document) and restrict a supersede to a
   `done`/`error` row becoming `timeout`, changing only
   `status`, `result`, `error_code`, and `resolved_at`;
   `owner`, `correlation_id`, and the operands are
   immutable under the update trigger. What the database
   still cannot enforce is the binding of the write to
   the specific row and caller: the frontend uses one
   shared database identity and passes `correlation_id`
   and `owner` as parameters, so whether the updated row
   is the caller's own correlation ID and whether the
   owner matches the token `sub` remains an
   application-layer duty. Implementation routes to
   story 34.7.7, the role configuration to the `warden`
   role; the underlying decision was taken by the human
   on 2026-12-13 (F6, section 10).
   A late
   backend reply also expires by its 4 s TTL
   (`docs/SPECS.md:105`, FR-29) and cannot complete the
   pending entry after expiry: `complete()` looks the
   entry up by correlation ID and delegates to `resolve()`
   (`frontend-java/pending/PendingResults.java:124-128`),
   and `resolve()` refuses when the entry is no longer
   pending (`frontend-java/pending/PendingResults.java:41-44`).
   The invariant — one row per correlation ID, timeout
   wins once decided — is fixed here; remaining sweep
   and TTL questions stay with story 34.6 (section 6).

## 4. Read rule (AC 2)

### 4.1 Sources: token only, never request input

The owner filter is the validated token `sub`. The admin
flag is membership of `admin` in the validated `roles`
claim (authority `ROLE_ADMIN`). Neither is read from query
parameters, headers, bodies, or the correlation ID itself
(docs/design-login-and-token-propagation.md:563-582,570-577;
`docs/SPECS.md:117`, FR-41). This closes routed finding
34.2-R5; its negative test is HIST-NEG-PARAM in section 7.

### 4.2 History list queries

FR-44 requires `status`, `correlationId`, and `owner` per
row in addition to the existing fields
(`docs/SPECS.md:120`; `docs/SPECS.md:154-155`, section 4);
the DTO today lacks them (frontend-java/api/ApiModels.java:26) and
gains them
in story 34.7. Two queries, decided by the admin flag only:

**Regular user** (`user1`, `user2` — any non-admin `sub`):

```sql
SELECT id, a, b, operator, result, status,
       correlation_id, owner
FROM calculation
WHERE owner = :sub
ORDER BY id DESC
LIMIT 10
```

**Admin:** the union of the newest 10 per owner (PDR-001
C1, `docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md:271-278`;
`docs/SPECS.md:94`, FR-18). The query has no outer limit
(finding S6; decided by the human, section 10):

```sql
SELECT id, a, b, operator, result, status,
       correlation_id, owner
FROM (
  SELECT *, ROW_NUMBER() OVER (
    PARTITION BY owner ORDER BY id DESC) AS rn
  FROM calculation
) WHERE rn <= 10
ORDER BY id DESC
```

`admin` sees foreign `timeout` rows in this list but cannot
open them (FR-42, `docs/SPECS.md:158-160`). List visibility
does not change when a single-result read is refused
(`docs/SPECS.md:106`, FR-30). The window-function form is
not yet proven against the pinned H2 version; it is
verification condition VC-H2 for story 34.7. An
application-side per-owner merge is the fallback if VC-H2
fails, with the same outer ordering and per-owner cap.

Decision S6 (decided by the human, section 10):
PDR-001 C1 assumes exactly the three M4 users, so the
union holds at most 30 rows by user count. An outer
`LIMIT 30` would be correct only under that assumption;
with a fourth owner it could cut one owner's whole set
and contradict the union rule of FR-18. This design
therefore drops the outer limit and keeps only the
per-owner cap of 10. The rejected alternative — keep
`LIMIT 30` and name the three-owner assumption as a
known limitation — is rejected because the truncation
would be silent and owner-dependent.

### 4.3 Single-result read: one atomic predicate

`GET /api/results/{correlationId}` today reads only the
in-memory pending store
(frontend-java/api/CalculationController.java:71-83) and
answers with a `status` field in both branches: HTTP 202
with `status` pending while unresolved
(frontend-java/api/CalculationController.java:78-80), then
the resolved result response with its `status` field
(frontend-java/api/CalculationController.java:81-82). M4
adds the stored-row read with one atomic server-side
predicate on the stored
state (finding 34.2-R4, `docs/uebergabe-m4.md:436-439`).
The authorisation is part of the query, not a read followed
by an application-side check:

```sql
SELECT a, b, operator, result, status, error_code,
       correlation_id, owner
FROM calculation
WHERE correlation_id = :id
  AND ((owner = :sub AND (status <> 'timeout'
        OR resolved_at >= :now - INTERVAL 60 SECOND))
       OR (:admin AND status IN ('done', 'error')))
```

- Exactly one row may match, by the unique constraint.
- If no row matches — unknown ID, cleaned-up row, foreign
  row for a regular user, or foreign `timeout` row for
  `admin` — the response is the uniform 404 of FR-30/FR-41:
  same status, same generic error body (the `code` and
  `message` fields), for every caller (finding 34.2-R3,
  `docs/uebergabe-m4.md:433-435`). The body must not carry
  `owner`, `status`, or any hint whether a row exists.
- A matched `error` row returns `result = null` and the
  generic error object from `error_code` only (section
  2.3).
- Stored `timeout` rows follow FR-31 with a time bound
  (finding S1): the age base is `resolved_at`, the
  timestamp of the timeout decision (section 2.2). The
  60 s grace is checked inside this same predicate: the
  owner branch admits a `timeout` row only while
  `resolved_at` lies within 60 s of the request time
  bound as `:now` by the server. Within the grace the
  owner reads status `timeout`; `admin` and every other
  user get the uniform 404 at any time. After the grace
  the predicate excludes the row for every caller, owner
  included, and the answer is the same uniform 404 as
  for an unknown ID. The row itself stays in the table:
  it remains visible in the listing under FR-42 and is
  removed only by retention under section 5. The in-memory
  60 s sweep alone never governs a stored row; the exact
  H2 interval form is verification condition VC-H6.
- Migrated legacy rows are ordinary `done` rows owned by
  `admin` after section 2.4, so `admin` opens them through
  exactly this predicate and regular users get the uniform
  404.

Because status is evaluated inside the single query, there
is no time-of-check/time-of-use gap between reading the
status and deciding: a row that changes state during the
request is decided by the state the query actually read.

### 4.4 Pending entries and the timeout transition (34.2-R4)

`pending` lives only in the frontend in-memory store
(frontend-java/pending/PendingResults.java:14-21;
frontend-java/pending/PendingResults.java:25-32). The
fixings:

- The pending entry stores the validated principal `sub`
  at arm time — from the BFF session or from a bearer
  token, never from request input (section 3, item 1;
  finding F5). Repeated reads of it are allowed for that
  principal only and return `202` while unresolved
  (frontend-java/api/CalculationController.java:78-80
  retains this shape).
- **The in-memory store serves its owner only, in every
  status** (finding F1). Today the controller returns
  resolved in-memory entries to any caller who knows the
  correlation ID
  (frontend-java/api/CalculationController.java:71-83).
  M4 fixes the opposite: `pending`, `done`, `error`, and
  `timeout` snapshots in the store are returned to the
  armed principal only. A foreign caller — `admin`
  included — gets the uniform 404 also for a resolved
  entry inside the 60 s grace window, as long as the
  entry is read from the store. Resolved states outside
  the store follow the stored-row predicate of section
  4.3, which for foreign `done`/`error` rows admits
  `admin` and for `timeout` rows admits nobody but the
  owner within grace. Test READ-1 runs inside the grace
  window for exactly this reason (section 7).
- **A foreign pending entry is refused to `admin` as well**,
  with the same uniform 404 as for an unknown ID. Reason:
  a pending entry may still become `timeout`, and `admin`
  must never open a foreign timeout row (PDR-001 C2 as
  amended 2026-12-13,
  `docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md:321-330`).
  Admitting `admin` while pending would let the caller
  observe the transient
  state and would race the transition. Failing closed on
  pending costs `admin` nothing: once resolved to `done`
  or `error`, the stored-row predicate of section 4.3
  admits `admin`; once resolved to `timeout`, it refuses.
- **The timeout transition wins.** The snapshot is taken
  under the entry lock (`frontend-java/pending/PendingResults.java:63-65`),
  and
  the owner check is applied to that same locked snapshot,
  so a repeated read either sees the pre-transition state
  with its owner, or the timeout state — never a mixture.
  After the transition, the stored-row predicate governs
  subject to the supersede of section 3, item 3: the
  stored row says `timeout` in both insert orders, the
  owner reads `timeout` within grace, and `admin` and
  every other user get the uniform 404. No caller can
  turn the entry into a `done` read by timing a request,
  because the backend insert either loses the unique
  race or is superseded by the frontend expiry
  transaction (finding S2).

Decision (2026-12-13, H-H2): this pending rule is decided
by the human (section 9). It sits within finding 34.2-R4's
frame ("the timeout transition wins",
`docs/uebergabe-m4.md:438-439`); PDR-001 and FR-42 decide
the resolved states and this rule fixes the transient
one.

## 5. Retention for the cleanup job (AC 3)

### 5.1 Rule

Per PDR-001 C4 and FR-19/FR-35: the newest 10 entries are
retained for `user1` and `user2`; the entries of the admin
user are retained in full (`docs/SPECS.md:95`, FR-19;
`docs/SPECS.md:111`, FR-35; PDR-001 C4,
`docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md:305-313`).
Display (section 4.2) is a separate rule and truncates
nobody's storage. The
migration deletes nothing (section 2.5); retention deletes
later — only excess rows of non-admin owners.

### 5.2 How the job finds the owners without a `sub`

Finding C4's remainder asked exactly this
(`docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md:315-319`).
Answer: the job does not need a `sub` at all. The owner is stored per row
(section 2.2), so the job enumerates retention subjects
from the database itself:

```sql
SELECT owner, COUNT(*) FROM calculation
GROUP BY owner ORDER BY owner
```

- For each owner except the admin owner, the excess is
  every row beyond the newest 10 by `id DESC` for that
  owner.
- The admin owner is identified by the configured admin
  `sub` value (environment-provided at bootstrap, the same
  source as VC-H1). Its excess is always zero. Comparing
  against the literal username `admin` is rejected: the
  stored value is a `sub`, and username equality is not a
  proven property (section 2.4). If the configured admin
  `sub` is missing or cannot be verified (mechanism in
  section 5.3), retention fails closed: an
  apply run aborts before the first deletion and deletes
  nothing (findings S7 and F8; section 5.3).
- Unknown or deleted owners are ordinary non-admin
  owners in M4: the same newest-10 cap protects their
  rows, and there is no separate deletion path for them
  — in particular no path that removes all of an unknown
  owner's rows. Whether a newly created admin account or
  a second admin `sub` changes the exemption belongs to
  story 34.6 and is not decided here.
- Decision (2026-12-13, H-H3): the cap applies to *every*
  non-admin owner (rather than hardcoding the two
  usernames). It follows FR-35's per-owner wording and
  stays correct if a further user is ever bootstrapped.
  Hardcoding `user1` and `user2` subs in the job is the
  rejected alternative. The admin exemption keys on the
  configured admin `sub`; verification condition VC-H1
  for that source remains in force (sections 8 and 9).

### 5.3 Dry-run and apply semantics (FR-19, FR-35)

The current job already implements the interaction shape:
dry-run is the default and only prints a count, `--apply`
asks for interactive confirmation and refuses without a
terminal, deletion runs in one transaction behind a
locking select for update so concurrent runs serialise
(`frontend-java/cleanup/CleanupCli.java:103-131`;
`frontend-java/cleanup/CleanupCli.java:159-196`; concurrency proven
by `frontend-test-java/cleanup/CleanupCliTest.java:94-127`).
Per-user retention changes the accounting, not the shape:

- **Dry-run (default):** prints, per owner, the stored
  count and the would-delete count (`admin` always 0),
  plus the total. Deletes nothing and takes no write lock;
  it reads one consistent snapshot.
- **Apply:** first verifies the configured admin `sub`
  against the admin identity of the IdP, before any
  deletion. If the value is missing or the verification
  fails, the run aborts and deletes nothing (findings S7
  and F8). Only then does it print the same per-owner
  counts and ask for one confirmation for the total
  (`[y/N]`, accepting `y` or
  `yes` as today, frontend-java/cleanup/CleanupCli.java:121-126 and
  frontend-java/cleanup/CleanupCli.java:198-204), and refuses to run
  without an interactive terminal exactly as today
  (frontend-java/cleanup/CleanupCli.java:116-120). On
  confirmation it deletes, in a single transaction, each
  non-admin owner's rows beyond
  its newest 10, then commits. A second concurrent run
  blocks on the row locks and then sees the reduced table
  (frontend-java/cleanup/CleanupCli.java:148-155).
  Note: the fine concept
  (`docs/fein-konzept-m4-historie-und-tests.md` section
  2.1) fixes the binding verification mechanism — a
  trusted, bootstrap-generated value with marker and
  staleness boundary, no live IdP read by the job, and
  detection of a re-created admin account at the
  bootstrap reconcile — and replaces the verification
  wording above and in VC-H1 (section 8) for
  implementation.
- **Job identity:** the job retains its own H2 credentials
  from the environment
  (frontend-java/cleanup/CleanupCli.java:54-64) and its own OIDC
  client without a
  user context (docs/design-login-and-token-propagation.md:339-343,551-557;
  `docs/SPECS.md:127`, FR-51). It never writes the `owner`
  column, never appears as author in any listing, and its
  client token is presented to no resource server
  (invariant I3, `docs/concept-authentication.md:186-189`).

## 6. Routed remainder to story 34.6 (C8)

Condition C8 names the multi-user queue precondition from
SPECS section 10: answer queues, TTLs, the shared selector
of FR-17, and the queue bound of NFR-26
(`docs/uebergabe-m4.md:407-409`). This design fixes only
the part the read rule and retention depend on:

- The read rule never trusts a reply to prove ownership:
  ownership is bound at arm time from the validated
  principal `sub` and stored from the exchanged token
  `sub` (sections 3
  and 4.1). A reply arriving under a foreign correlation ID
  therefore cannot widen any read; at worst it resolves the
  owner's own pending entry, which the message signature
  of TASK-34.5.1 (VC-14 there) is designed to prevent.
- The correlation ID stays a selector, not a credential
  (docs/design-login-and-token-propagation.md:508-517).

Everything else — technical isolation of parallel requests
of several users, selector and queue-binding behaviour
under the NFR-26 bound (`docs/SPECS.md:289`), TTL tuning
evidence — is routed to story 34.6 unchanged
(`docs/SPECS.md:413-414`, section 10). Story 34.6 also
files the implementation tasks for sections 2-5 of this
document.

## 7. Test design (AC 4)

Levels follow `docs/testing.md:16-49`: unit tests for the
predicate and retention accounting, integration tests for
schema/migration and the two read queries against H2, and
end-to-end tests for browser login, multi-user isolation,
and telemetry visibility. Every check below is automated;
red tests precede the implementation per
`docs/testing.md:67-84`, and evidence is versioned per
`docs/testing.md:186-198`. Story 34.6 turns the groups into
tasks; story 34.7 implements them.

### 7.1 Browser login and session (story 34.7.6, e2e in 34.7.10)

- **LOGIN-1:** sign-in starts at the WebUI entry point,
  completes on the IdP login page with PKCE S256, lands
  back in the WebUI. Expected: authenticated view, no
  credential form in the WebUI (FR-46).
- **LOGIN-2:** session cookie carries `HttpOnly`, `Secure`,
  `SameSite=Lax`; the cookie value is opaque — no token,
  no `sub`, no role (34.5.1 section 3).
- **LOGIN-3:** a state-changing request without a valid
  CSRF token is rejected; with it, accepted.
- **LOGOUT-1:** logout ends the application session and
  the IdP session (RP-initiated, fixed redirect); repeated
  reads stop and protected views require a new sign-in
  (FR-47).
- **RELOAD-1:** after a page reload the session alone
  re-establishes the usable state and the history loads;
  no token is read from browser storage.

### 7.2 API token checks (stories 34.7.5, 34.7.6)

- **API-1:** valid user token (audience `frontend`, `sub`
  present) reads own history and results.
- **API-2:** expired token is rejected with 401 before any
  endpoint logic runs.
- **API-3:** token with a wrong audience is rejected
  (34.5.1 `FE-AUD-NEG` and `BE-AUD-NEG`,
  docs/design-login-and-token-propagation.md:354-372).
- **API-4:** a validated service token without `sub` is
  rejected on every user read and write path (FR-48;
  34.5.1 section 7.2).
- **API-5:** an `id_token` presented as bearer token is
  rejected (invariant I2; 34.5.1 VC-13).
- **API-6:** no token at all: 401, no calculation, no row,
  no history disclosure (FR-40 acceptance).

### 7.3 Multi-user isolation and read rule (story 34.7.5)

- **HIST-1:** `user1` and `user2` each see exactly their
  own newest 10, newest first; neither sees the other's
  rows.
- **HIST-2:** `admin` sees the union: at most 10 per user,
  at most 30 rows with the three M4 users (the query has
  no outer limit, S6), ordered newest first overall.
- **HIST-3:** history rows carry `status`,
  `correlationId`, and `owner` (FR-44) for all three users.
- **READ-1:** `user2` opening `user1`'s `done` entry gets
  the uniform 404, identical in status and body to an
  unknown ID (FR-30, FR-41). The check runs inside the
  60 s grace window, while the resolved entry still sits
  in the in-memory store, so it proves the owner-only
  rule of finding F1 and not only the stored predicate.
- **READ-2:** `admin` opens foreign `done` and `error`
  entries; the `error` entry shows `result = null` and only
  the generic code — assert no exception text, no stack
  trace element, no internal path in body or stored row.
- **READ-3:** `admin` opening a foreign `timeout` entry
  gets the same uniform 404 as READ-1; the row stays
  visible to `admin` in the history list; the owner still
  opens it with status `timeout`.
- **READ-4:** `admin` repeated-reading a foreign `pending`
  entry gets the uniform 404; after resolution to `done`
  the same call succeeds; after resolution to `timeout` it
  stays 404 (section 4.4, timeout wins).
- **READ-5:** the owner repeated-reads own `pending` with
  202 until resolution, then reads the resolved result.
- **HIST-NEG-PARAM:** a request carrying a forged owner or
  admin parameter (query, header, or body field naming
  another user or a role) changes nothing: the caller sees
  exactly what their token allows (finding 34.2-R5).

### 7.4 Migration and backfill (story 34.7, tasks via 34.6)

- **MIG-1:** seeded ownerless M1-M3-shaped rows (section
  2.1 columns) exist before migration; after migration
  every row has the admin `sub` as owner, `status =
  'done'`, and a unique UUID-shaped `correlation_id`.
- **MIG-2:** no row is deleted or hidden by the migration:
  row count and ids are unchanged; `admin` sees the
  migrated rows in the union list and opens each through
  `GET /api/results/{correlationId}`; regular users get
  the uniform 404.
- **MIG-3:** running the migration twice changes nothing
  the second time (idempotence, section 2.5); `owner` is
  `NOT NULL` afterwards — an insert without owner fails.
- **MIG-4:** new writes after migration store owner,
  status, and correlation ID for `done` and `error` rows;
  `error` rows store `result = null` (section 2.3).

### 7.5 Retention (story 34.7, tasks via 34.6)

- **RET-1:** dry-run prints per-owner would-delete counts
  and deletes nothing (row counts unchanged afterwards).
- **RET-2:** apply with confirmation retains the newest 10
  of `user1` and of `user2`, deletes only their excess,
  and retains every `admin` row, migrated ones included.
- **RET-3:** apply without confirmation (answer `n`, or no
  interactive terminal) deletes nothing.
- **RET-4:** fewer than 10 rows for an owner is a no-op
  for that owner (FR-35); two concurrent applies serialise
  and leave exactly the newest 10 per non-admin owner.
- **RET-5:** after apply, owners whose excess was deleted
  read the uniform 404 for cleaned-up correlation IDs;
  the cleanup identity appears in no history row (FR-51).

### 7.6 Certificates, invariant I8 (stories 34.7.1, 34.7.2)

Certificate verification is never disabled globally
(docs/concept-authentication.md:207-208; ADR-011,
`docs/adr/ADR-011-step-ca-tls-termination.md:28-31,46-49`).
The dev CA is the trust anchor for tests, scripts, and the
IdP upstream check (ADR-011:46-47). The browser-test
exception of concept section 3 — a browser context that
cannot yet consume the dev CA — is narrowed by I8: chain
and expiry checks stay in RESTinstance and script checks,
and the browser exception, if used at all, is scoped to
the browser context only
(docs/concept-authentication.md:57-58 as narrowed by I8).

- **CERT-1:** the entry point answers over HTTPS with the
  dev CA pinned (`curl --cacert <dev-ca>` succeeds;
  RESTinstance `ssl_verify` with the same CA succeeds).
- **CERT-2:** the same request without the CA pin fails
  certificate verification — proves verification is active.
- **CERT-3:** the leaf certificate chain validates to the
  dev CA and is inside its validity window (about 24 h,
  ADR-011:36-37); an expired or wrong-CA certificate is
  rejected.
- **CERT-4:** the IdP login page loads through nginx with
  upstream verification against the step-ca anchor
  (invariant I6; `docs/SPECS.md:291`, NFR-28) — covered
  end-to-end by LOGIN-1, asserted here at the TLS layer.

How the dev CA reaches each runner (browser context,
RESTinstance, scripts) is fixed by the implementation
lane; what is fixed here is only that no runner disables
verification globally to get there.

### 7.7 Telemetry visibility (story 34.7.8, browser path 34.7.9)

Conditions C7/G3 require the silent telemetry gap to be
visible in tests through the collector metric
`otelcol_receiver_accepted_spans`
(docs/adr/ADR-014-authenticated-otlp-endpoint.md:56-59;
docs/design-login-and-token-propagation.md:713-717).

- **OTLP-1:** an export with a valid `otlp-collector`
  token raises `otelcol_receiver_accepted_spans` by 1;
  immediately afterwards, calculation still succeeds.
- **OTLP-2:** an export with an invalid or missing token
  is dropped with 401, the metric delta is 0, and the
  calculation in the same run succeeds with no user-visible
  error (FR-52).
- **OTLP-3:** the API access token presented at `/otlp/`
  is dropped (audience separation; 34.5.1 `OTLP-AUD-NEG`).

The audience negative tests named by TASK-34.5.1
(`FE-AUD-NEG`, `BE-AUD-NEG`, `OP-AUD-NEG`, `OTLP-AUD-NEG`,
its VC-3 and VC-7) are not repeated here; VC-7 there is the
collector `id_token` case, fulfilled via the endpoint's own
audience `otlp-collector`, not via a `typ` check
(docs/design-login-and-token-propagation.md sections 8.2
and 12; TASK-59, option (c)). The checks above
add only the history-, read-, retention-, and
certificate-specific parts.

### 7.8 Gate additions (findings S9 and F9)

- **AUTH-REFRESH-CC:** with a deliberately short token
  lifetime, an active user keeps calculating across at
  least two access-token lifetimes without entering
  credentials; after the IdP session ends, refresh fails
  and a new sign-in is required; no refresh token appears
  in browser storage. Story 34.7.6 (condition VC-1 of
  TASK-34.5.1). Decided by the human on 2026-12-14
  (TASK-60): the proof of this condition stays at
  unit/BFF level in story 34.7.6; the browser
  end-to-end proof in story 34.7.10 is dropped and
  documented as dropped
  ([fein-konzept-m4-anmeldung-und-token.md](fein-konzept-m4-anmeldung-und-token.md),
  section 2.4).
- **READ-TIMEOUT-GRACE:** a stored `timeout` row answers
  200 with status `timeout` for its owner within 60 s of
  `resolved_at`, and the uniform 404 for the owner and
  for `admin` after 60 s, while the row remains in the
  table for listing and retention (finding S1). Story
  34.7, tasks via 34.6, end-to-end in 34.7.10.
- **READ-PENDING-REG:** a regular non-admin user
  repeatedly reading a foreign `pending` entry gets the
  uniform 404, identical to an unknown ID (finding F1
  extended to regular users). Story 34.7.5, end-to-end
  in 34.7.10.
- **SOAP-CARRIER-CC:** the exchanged token travels only
  in the HTTP `Authorization` header of the SOAP
  transport — never in the SOAP body, never as a SOAP
  header element, never in stored rows or logs; a
  missing or invalid token produces no row and no JMS
  message (condition VC-4 of TASK-34.5.1). Implementation
  in story 34.7.5, check expressly in story 34.7.10.
- **JMS-MAC-CC:** a reply with a valid MAC over payload
  and correlation ID is accepted; a tampered payload, a
  missing signature, and a wrong correlation ID are each
  discarded, deliver no result, and leave the waiting
  request in the timeout path (condition VC-14 of
  TASK-34.5.1). Implementation in story 34.7.5, check
  expressly in story 34.7.10.

## 8. Verification conditions

Each condition names the story that must discharge it. A
condition is discharged by demonstrated behaviour in story
34.7, with evidence in the task, not by this document.

- **VC-H1 — Admin `sub` source (34.7, task via 34.6).**
  The bootstrap yields the admin user's actual `sub`
  value; the migration and the retention exemption consume
  that configured value. If it cannot be obtained, both
  fail closed and report, instead of assuming the string
  `admin`. For retention the verification against the
  IdP admin identity runs before the first deletion: a
  missing or unverifiable configured value aborts the
  apply run with zero deletions (findings S7 and F8,
  section 5.3).
- **VC-H2 — Admin union query on H2 (34.7).** The
  window-function form of section 4.2 runs on the pinned
  H2 version and returns at most 10 per owner with no
  outer limit (at most 30 rows with exactly three
  owners); otherwise the application-side merge fallback
  is built and proven with the same expectations.
- **VC-H3 — Timeout row persistence, both orders
  (34.7.7 proves it, task via 34.6).** A calculation that
  times out ends with exactly one stored `timeout` row
  owned by the submitter and `resolved_at` at expiry.
  Order one, timeout insert first: the late backend
  insert is discarded by the unique constraint. Order
  two, backend `done` row first: the frontend expiry
  transaction supersedes that single row to `timeout`.
  In both orders the user reads `timeout` and no foreign
  caller can open the row (finding S2, section 3).
- **VC-H4 — Atomic predicate under transition (34.7).**
  Concurrent repeated reads of a foreign entry across its
  `pending` to `timeout` transition never return the entry
  to `admin` or to another regular user, and never return
  a mixed snapshot to the owner.
- **VC-H5 — Error row end to end (34.7).** A business
  error stores one row with `result = null`, the generic
  `error_code`, and no exception text anywhere; `admin`
  and the owner read it per section 4.3.
- **VC-H6 — Stored timeout grace, 60 s (34.6 decides,
  34.7 proves it).** A stored `timeout` row answers 200
  with status `timeout` to its owner only while
  `resolved_at` is within 60 s, checked inside the
  atomic predicate of section 4.3 with a server-bound
  request time; afterwards every caller, owner included,
  gets the uniform 404 while the row remains for listing
  and retention (finding S1).
- **VC-H7 — In-memory store owner-only (34.7.7; test in
  34.7.10).** A resolved entry still in the in-memory
  store inside the grace window is returned to its
  armed principal only; foreign callers, `admin`
  included, get the uniform 404 also for resolved
  entries read from the store (finding F1, READ-1).

Story 34.6 turns sections 2-5 into its task list and
disposes of the section 6 remainder.

## 9. Human decisions of 2026-12-13

The human decided all three points below on 2026-12-13.
None of them is open. What remains is implementation and
proof under the verification conditions of section 8.

- **H-H1 — Legacy correlation IDs: decided 2026-12-13.**
  Migrated M1-M3 rows receive `status = 'done'` and one
  deterministic synthetic UUID per row as
  `correlation_id`, derived from the row `id` (section
  2.4). Without a stamped value the rows cannot satisfy
  FR-44, cannot carry the unique constraint, and cannot
  be opened, which would contradict PDR-001 C3.
- **H-H2 — Foreign pending entries: decided 2026-12-13.**
  `admin` gets the uniform 404 for a foreign `pending`
  entry, not a 202 peek (section 4.4). The timeout
  transition wins. The alternative (admin may
  repeated-read pending) would expose the transient
  state and race the transition.
- **H-H3 — Retention generalisation and admin owner:
  decided 2026-12-13.** The newest-10 cap applies to
  every owner who is not the admin user, and the admin
  exemption keys on the configured admin `sub`, not on a
  comparison with the username (section 5.2).
  Hardcoding usernames or subs in the job is the rejected
  alternative. Verification condition VC-H1 (section 8)
  for the source of the configured admin `sub` remains
  in force as an implementation duty.

## 10. Further human decisions of 2026-12-13

The human decided both points below on 2026-12-13, each
as recommended by this design. The confirmation text of
the human is recorded as a comment in TASK-34.5. The
labels F6 and S6 are retained so that the gate votes of
`skeptic` and `paladin` stay traceable to this section.

- **F6 — Frontend writes timeout rows: decided
  2026-12-13 (section 3, item 3).** The frontend writes
  the timeout row for its own correlation ID and may, in
  the same transaction, overwrite a prior backend `done`
  or `error` row for that correlation ID to `timeout`
  (status `timeout`, `result` null, `resolved_at` at the
  expiry decision; section 3). The frontend database
  role is confined to this write by the enforceable
  boundary accepted as option (a) for TASK-34.7.3.3
  (section 3): no `DELETE` grant and the supersede
  triggers; binding to the caller's correlation ID and
  owner stays an application-layer duty. All other
  writes stay with the backend. Rejected
  alternative: the backend or a sweep writes the timeout
  row. Implementation routes to story 34.7.7, the
  database role configuration to the `warden` role.
- **S6 — Admin union without outer limit: decided
  2026-12-13 (section 4.2).** The outer `LIMIT 30` is
  dropped; only the cap of ten entries per owner remains.
  With exactly three owners that is at most 30 rows
  (PDR-001 C1). Rejected alternative: keep `LIMIT 30`
  and document the three-owner assumption as the
  limitation boundary.

## 11. Routed findings in existing documents

Three findings in existing documents were reported by this
design and are not corrected here. The documentation lane
of story 34.5 corrects them; this design changes neither
`docs/uebergabe-m4.md` nor `docs/SPECS.md`. Each entry
names the finding and the place where this design resolves
the gap for implementation.

1. **Retention wording in the handover.** Finding:
   `docs/uebergabe-m4.md:422-424` states that per-user
   retention deletes migrated admin entries beyond the
   newest 10. That contradicts PDR-001 C4
   (`docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md:305-313`)
   and FR-19 (`docs/SPECS.md:95`), under which admin
   entries are
   retained in full. Resolution in this design: sections
   2.5 and 5.1 follow C4 and FR-19 and limit the
   statement that nothing is deleted to the migration;
   retention deletes only excess rows of non-admin
   owners.
2. **Missing error column in the data table.** Finding:
   the table in `docs/SPECS.md:214-224` has no error
   column and does not admit a null `result`, while the
   text in `docs/SPECS.md:227-229` requires a stored
   generic code with `result = null` for an `error` row.
   Resolution in this design: section 2.3 adds the
   `error_code` column and removes the `NOT NULL`
   constraint from `result`, so the specification text
   can be implemented as written.
3. **Pending state missing from the status column.**
   Finding: `docs/SPECS.md:223` lists only `done`,
   `error`, and `timeout` for the status column, although
   FR-31 (`docs/SPECS.md:107`) and section 4
   (`docs/SPECS.md:141-144`) know a `pending` state that
   answers HTTP 202. Resolution in this design: sections
   3 and 4.4 fix that `pending` exists only in the
   frontend in-memory store and is never a stored status.

## 12. References

Path convention for Java source references in this document:
`backend-java/` stands for
`backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/`,
`frontend-java/` stands for
`frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/`,
and `operator-java/` stands for the concatenated prefix
`backend/operator-service/src/main/java/io/github/mcchaos/`
`distributedcalculator/operator/`.
The remainder after the prefix is the package path.
Resource references keep their literal `src/main/resources`
path. One test source falls outside these three prefixes.
In this document, `frontend-test-java/` stands for
`frontend/src/test/java/io/github/mcchaos/distributedcalculator/frontend/`.

- [design-login-and-token-propagation.md](design-login-and-token-propagation.md)
  — TASK-34.5.1: claim names, audiences, session, token
  carriers, `sub` rejection, VC-1 to VC-14
- [SPECS.md](SPECS.md) — FR-15, FR-18, FR-19, FR-30,
  FR-35, FR-38 to FR-45, FR-51; section 4 (lines 132-164),
  section 5 (lines 212-246), section 10 (lines 394-427)
- [PDR-001](pdr/PDR-001-multi-user-roles-and-per-user-history.md)
  — Q1, Q2, C1 to C4, amendment of 2026-12-13
- [concept-authentication.md](concept-authentication.md)
  — invariants I1, I3, I8 (lines 171-208)
- [ADR-011](adr/ADR-011-step-ca-tls-termination.md),
  [ADR-012](adr/ADR-012-token-propagation-service-to-service.md),
  [ADR-014](adr/ADR-014-authenticated-otlp-endpoint.md)
- [testing.md](testing.md) — test levels, red test, evidence
- [observability.md](observability.md) — telemetry as test
  quantity (section 7)
- Code read in the worktree:
  `backend-java/calculation/CalculationRepository.java`,
  `backend-java/ws/CalculationEndpoint.java`,
  `backend-java/calculation/CalculationService.java`,
  `frontend-java/history/HistoryRepository.java`,
  `frontend-java/api/CalculationController.java`,
  `frontend-java/api/ApiModels.java`,
  `frontend-java/pending/PendingResults.java`,
  `frontend-java/reply/ReplyConsumer.java`,
  `frontend-java/cleanup/CleanupCli.java`,
  `frontend-test-java/cleanup/CleanupCliTest.java`,
  `backend/src/main/resources/schema.sql`
