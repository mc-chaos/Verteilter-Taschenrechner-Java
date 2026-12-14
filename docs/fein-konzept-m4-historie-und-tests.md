# Fine concept — Per-user history, read rule and tests

[README](../README.md) → [docs/index.md](index.md) →
**fein-konzept-m4-historie-und-tests.md**

**Task:** TASK-34.6 (fine concept, history part)
**Status:** fine concept for implementation tasks 34.7.7 and
34.7.10. The admin lifecycle point was decided by the
human on 2026-12-13 (TASK-48, section 2).
**Base:** [design document](design-per-user-history-and-test-design.md)
(TASK-34.5.2, cited below as the design with `DH:` lines).

No earlier fine-concept file was found in the worktree, so
this file is new. The backlog lane maintains the task list;
section 8 only proposes the decomposition and order for it
to enter.

Path convention for code references in this document. Each
prefix stands for one real directory in this worktree:

- `backend-java/` stands for
  `backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/`
- `frontend-java/` stands for
  `frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/`
- `operator-java/` stands for the concatenated prefix
  `backend/operator-service/src/main/java/io/github/mcchaos/`
  `distributedcalculator/operator/`
- `frontend-test-java/` stands for
  `frontend/src/test/java/io/github/mcchaos/distributedcalculator/frontend/`

The remainder after a prefix is the package path. Resource
references keep their literal path.

## 1. Scope and sources

This document settles the open implementation points of the
design for the per-user history: the remainder of finding
S7 (admin identity lifecycle), the parallel-request
isolation check of finding S9, the field values of the
frontend timeout row (N1), the admin read inside the grace
window (N2), and the sufficiency of the shared reply selector
and queue bound (C8). It then maps verification conditions
VC-H1 to VC-H7 of the design to tasks (section 7), reviews
tasks 34.7.7 and 34.7.10 against the Definition of Ready
(`docs/task-management.md:74-88`) and proposes a decomposition
(section 8), and fixes order and dependencies (section 9).

Sources: the design (DH), `docs/SPECS.md` (FR-17 at line 93,
FR-30 to FR-35 at lines 106-111, FR-41 to FR-45 at lines
117-121, NFR-26 at line 289), PDR-001
(`docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md`),
`docs/task-management.md` section 3 (lines 74-88) and section
7 (lines 236-249), and the current code cited per decision.
Tasks 34.7.1 to 34.7.6, 34.7.8, and 34.7.9 belong to another
lane; this document names only their dependencies.

## 2. S7 remainder — admin account lifecycle

Status: **decided by the human on 2026-12-13 (TASK-48).**
The design decided the exemption key (the configured
admin `sub`, human decision H-H3, DH section 9) and the
fail-closed rule (missing or mismatched value aborts
retention before any deletion, DH section 5.3). The
verification source is fixed in section 2.1 below. The human
has now also decided what a re-created admin account or
a second admin `sub` means for existing rows (2.1).

### 2.1 Decision

**Decision (2026-12-13, TASK-48):** Option A of section
2.3 applies. Only the one configured admin `sub` keeps
the retention exemption of PDR-001 C4. After a
re-creation of the admin account, retention stands still
and deletes nothing until the configuration is adjusted;
the rows of the former admin are then treated like those
of an ordinary owner and are capped at ten. A second
admin `sub` receives no exemption. The confirmation text
of the human is recorded as a comment in TASK-48.
**Rationale:** PDR-001 fixes exactly three users and one
admin user in M4
(`docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md:76-79`),
so a second admin `sub` or a re-created admin account
stays outside the decided user set, and the single
configured identity keeps the exemption unambiguous.
**Verification source (binding mechanism).** The source
of truth for the exempted admin `sub` is the configured
value in the cleanup job configuration. The job compares
only against that configured value; it does not read the
IdP admin identity, needs no privileged read access, and
presents its token to no resource server (DH section 6.5).
The configured value is produced by the bootstrap step
of task 34.7.3 (other lane): that step reads the admin
`sub` through the IdP admin API with its bootstrap
credential and writes the value together with a
verification marker into the job configuration, which
the `warden` role owns (`config/` in
`docs/workflow.md` section 7). The bootstrap reconcile
runs at every stack start; it writes the marker only
when the IdP admin `sub` still equals the configured
value, and withholds it on any mismatch. Form chosen
(finding F5): a trusted, bootstrap-generated value with
a documented staleness boundary — not a live IdP read by
the job. The marker carries the bootstrap generation and
write time; the job accepts it only for the current
stack generation delivered with its configuration. The
value is trusted as of the last successful bootstrap
reconcile. Detection of a re-created admin account
therefore happens at the bootstrap reconcile, never in
the job itself, and operationally a bootstrap re-run is
required before the next apply after such a change —
from that point retention stands still until the
`warden` role adjusts the configuration, exactly as
TASK-48 decides. No formulation in this document assigns
the job a live check against the IdP admin identity.
The job-side check is implemented in 34.7.7.5 (`smith`,
frontend cleanup package).
**Failure behaviour.** Missing value, missing marker, or
mismatched value aborts the apply run before the first
deletion: exit code nonzero, a visible error message,
zero deletions. There is no fallback to deleting without
the exemption — on failure nothing is deleted at all.
**Task 34.7.7.5 criterion 2** (verification before every
deletion) is thereby fulfillable without any IdP call by
the job: the verification is the presence-and-match check
of configured value and marker. Proof in 34.7.10.1:
apply with missing marker and with mismatched value each
delete nothing and exit nonzero; apply with valid
configuration applies Option A.

### 2.2 Facts the options build on

- The stored owner is a `sub`, not a username (DH section
  2.4). Re-creating the admin account at the IdP therefore
  produces a new owner value on new rows; old rows keep
  the old value.
- The admin union query partitions by stored owner (DH
  section 4.2), so rows of a former admin `sub` would form
  their own partition in the listing as long as they exist.
- Retention enumerates owners from the table (DH section
  5.2); an owner that is not the configured admin `sub`
  falls under the newest-10 cap today.

### 2.3 Options with consequences

**Option A — single configured identity (decided).**
The configured admin `sub` is the only exemption identity.
If the admin account is re-created, the bootstrap
reconcile of section 2.1 detects the changed `sub`,
withholds the verification marker, and retention aborts
without deleting anything until the `warden` role
reconfigures the configured value. Old
admin rows then become an ordinary non-admin owner set:
the newest-10 cap applies to them from that point. A
second admin `sub` receives no exemption and is capped
like every non-admin owner. Consequences: no IdP
enumeration in the job, C4 holds for the one configured
identity, and the fail-closed rule protects old rows
during any transition. Cost: reconfiguration is a manual
operational step before retention runs again.

**Option B — exemption follows the verified admin set
(rejected).** Every `sub` the IdP verifies as admin at
verification time would be exempt, at the cost of a
privileged IdP read in the job against invariant I3
(`docs/concept-authentication.md:186-189`).

**Option C — transition dual exemption (rejected).** Old
and new admin `sub` would both stay exempt until the old
rows age out, leaving a second configured identity with
no natural end to the transition.

Rejected outright in all options: keying the exemption on
the username `admin` (DH section 2.4) and assuming the
username equals the `sub` after re-creation.

**Implementation task:** 34.7.7.5 (retention) implements
Option A with the fail-closed abort of DH section 5.3.
**Proof:** retention tests for the re-created-admin and
second-admin cases in 34.7.10.1. TASK-48 carries the
decision as a comment.

## 3. S9 remainder — parallel multi-user isolation check

### 3.1 Decision

**Decision:** one automated end-to-end check,
`PARALLEL-ISO-1`, proves that concurrent requests of
several users stay isolated end to end. It is implemented
as part of task 34.7.10.4 (section 8) and is a precondition
for acceptance in story 34.8.

**Test setup:** three authenticated principals (`user1`,
`user2`, `admin`) submit calculations in parallel against
the same running stack. The submits are released together
behind a barrier so that SOAP sends, replies, and repeated
reads interleave. Each principal uses distinct operands
with a distinct expected result; one round includes a
division by zero through the backend guard path and one
round includes a foreign repeated read of another
principal's correlation ID.

**Expected results:**

1. Every principal receives exactly its own result under
   its own correlation ID; no principal receives another
   principal's result or error.
2. A foreign repeated read (regular user or foreign
   pending read) returns the uniform 404 of DH section 4.
3. After the parallel round, each regular user's listing
   shows only its own newest entries and the admin listing
   shows the union, newest first (DH section 4.2).
4. No row is attributed to the wrong owner; the timeout
   and error entries of the round carry their submitter
   as owner.

**Rationale:** the design binds ownership at arm time and
stores it from the token (DH section 3), but only a
concurrent run proves that selector delivery under the
shared queue (section 6) cannot cross-deliver results
between users. Story 34.8 acceptance depends on this check
because sequential tests cannot exercise the race.

**Rejected alternative:** sequential per-user tests only.
They prove the read rule but not delivery isolation under
the shared reply queue, which is the technical core of
C8.

**Implementation task:** test in 34.7.10.4; system
behaviour it relies on comes from 34.7.7.3 and 34.7.7.4
and the token validation of 34.7.5. **Proof:** green
`PARALLEL-ISO-1` run recorded as evidence in 34.7.10.4.

## 4. N1 — field values of the frontend timeout row

### 4.1 Decision

**Decision:** the frontend timeout write (DH section 3,
item 3) sets every column as follows. All values come from
the armed submission and the expiry decision; no value is
read from the reply, because at expiry no reply was
consumed.

Insert at expiry, when no row exists yet:

| Column | Value |
|--------|-------|
| `a`, `b`, `operator` | armed validated submit input |
| `result` | null |
| `error_code` | `TIMEOUT` |
| `status` | `timeout` |
| `correlation_id` | the armed correlation ID |
| `owner` | validated principal `sub` bound at arm time |
| `resolved_at` | expiry decision time (the `expire()` time) |
| `id`, `created_at` | database defaults |

Supersede, when a backend `done` or `error` row for the
same correlation ID already exists: only `status` (to
`timeout`), `result` (to null), `error_code` (to
`TIMEOUT`), and `resolved_at` (to the expiry decision
time) change. `a`, `b`, `operator`, `owner`, and
`correlation_id` stay as stored; the update is guarded by
correlation ID plus armed principal owner. A prior
`error_code` of an `error` row is therefore replaced by
`TIMEOUT`: the effective status is `timeout`, and keeping
the old code would contradict the status-to-error-code
invariant of DH section 2.3 (`error` rows carry the generic
code, `timeout` rows carry `TIMEOUT` as already fixed by
the pending-store convention,
`frontend-java/pending/PendingResults.java:58`).

The frontend holds `a`, `b`, and `operator` from the
validated submit input at arm time
(`frontend-java/api/CalculationController.java:51-61`), so
no extra source is needed. The reply consumer needs no
change for these values.

**Rationale:** one write shape for both orders of finding
S2, with the timeout decision as the single source for
status, error code, and timestamp. Copying the submitted
operands keeps the timeout row a complete history entry
in the sense of FR-44 (DH section 2.2).

**Rejected alternatives:** deriving `a`, `b`, `operator`
from the stored backend row on supersede (the insert path
has no row to copy from, so both paths would differ);
retaining a prior `error_code` on supersede (breaks the
status invariant above); leaving `error_code` null for
timeout rows (the pending store already fixes `TIMEOUT`
today, and the read rule of DH section 4.3 must not depend
on a second convention).

**Implementation task:** 34.7.7.3 for the write; the
frontend database role grant (timeout-write scope, DH
section 3) is configured by the `warden` role and is a
precondition of 34.7.7.3.
**Proof:** integration test in 34.7.10.4 asserting every
column of a timeout insert and of a superseded error row.

**Accepted deviation from the procedure-only rule
(TASK-34.7.3.3, option (a), decided by the human).** The
intended rule — the frontend role writes a timeout row
only through a procedure, never by direct `INSERT` or
`UPDATE` — cannot be enforced in H2 2.5.252: there is no
grantable `EXECUTE` right, no column-level grant, and an
alias runs with the caller's rights. The deviation is
accepted and documented here instead of the rule. What
is implemented and enforceable (commit `61fdfc7`;
`config/db/README.md`) is: no `DELETE` grant for the
frontend role, and triggers that restrict inserts to
the timeout shape above and a supersede to a
`done`/`error` row becoming `timeout` with only
`status`, `result`, `error_code`, and `resolved_at`
changing. The binding to the specific row — that the
updated row carries the caller's correlation ID and
owner — is not enforceable by the database under the
shared frontend identity and remains an
application-layer duty of 34.7.7.3; the update guard by
correlation ID plus armed principal owner stated above
is therefore an application rule, not a database grant.

## 5. N2 — admin read of foreign resolved entries in grace

### 5.1 Decision

**Decision:** no human decision is needed. The read path
has two ordered stages, and the second stage is exactly
the stored predicate of DH section 4.3:

1. If a pending-store entry exists **and** its armed
   principal equals the caller `sub`, serve the snapshot
   (202 while unresolved, resolved states within grace).
2. Otherwise — foreign caller or no store entry — never
   consult the snapshot; evaluate the stored predicate
   only. A foreign `pending` entry has no stored terminal
   row, so the predicate returns no row and the answer is
   the uniform 404. A foreign `done` or `error` row
   matches the admin branch of the predicate and is
   returned to `admin`; a foreign `timeout` row matches
   no branch and returns the uniform 404.

**Binding formulation for stage 1 (finding F10):** stage
1 is not open-only. It serves the snapshot to the armed
principal in every store status — unresolved (202) and
resolved within grace — regardless of whether a stored
row exists. In particular, an owner whose resolved
in-memory entry has no stored row (for example after a
failed timeout-row write) still reads that resolved entry
from the snapshot within grace; only after the grace
sweep, with no stored row, does the answer become 404.
TASK-34.7.7.4 criterion 3 (own open entry) is to be
aligned to this formulation by the backlog lane; the
foreign-caller rule of stage 2 is unchanged.

**Rationale:** FR-42 grants `admin` the `done`/`error`
read today, inside the grace window included, and
PDR-001 C2 as amended decides the same. Serving that read
from the stored predicate keeps one atomic authorisation
point (DH section 4.3) and does not weaken the owner-only
rule for the store (DH section 4.4, finding F1): the store
snapshot is never disclosed to a foreign caller, because
stage 2 does not read it for them. Existence is not
leaked: foreign pending, foreign timeout, and unknown IDs
all end in the same uniform 404.

**Rejected alternatives:** letting `admin` read snapshots
from the store (reintroduces the pending race of finding
S2 and the transient-state exposure of DH section 4.4);
making `admin` wait out the grace window (contradicts
FR-42, which grants the read without a time condition).

**Implementation task:** 34.7.7.4 (read path), building on
34.7.5 for principal derivation. **Proof:** READ-2 and
READ-4 of the design run inside the grace window in
34.7.10.1, plus `PARALLEL-ISO-1` in 34.7.10.4.

## 6. C8 — shared selector and queue bound for multi-user

### 6.1 Decision

**Decision:** the shared reply queue with a JMS selector
on the correlation ID (FR-17, `docs/SPECS.md:93`) and the
queue bound of NFR-26 (`docs/SPECS.md:289`) are sufficient
for multi-user operation in M4. No per-user queues are
introduced.

**Rationale:** isolation does not rest on the selector
alone. Four layers stack: (1) the consumer is created per
request with a selector on its own correlation ID
(`frontend-java/reply/ReplyConsumer.java:54-70`); (2) the
correlation ID is a fresh UUID per request and duplicate
arming is rejected
(`frontend-java/pending/PendingResults.java:111-115`);
(3) the pending entry and the stored row are bound to the
validated principal owner, so even a misdelivered reply
cannot widen a read (DH sections 3 and 4); (4) the JMS
reply MAC of TASK-34.5.1 (its VC-14) makes injected
replies unverifiable. The 4 s TTL bounds message lifetime
(FR-29), and the NFR-26 bound (1000 messages or 10 MB)
fails new publishes with a generic error instead of
growing without limit; for the M4 scale of three users
that is a safe degradation. DH section 6 already routed
the remainder of C8 here; this closes it.

**Rejected alternative:** per-user reply queues. They
would add broker configuration and consumer lifecycle per
user without a requirement, and FR-17 specifies the
shared queue with a selector. They also would not replace
layers (2) to (4), which carry the actual authorisation.

**Consequence:** no implementation task changes queue
topology. The residual risks — selector delivery under
load and the bound being reached — are covered by the
proof below, not by new design.

**Implementation task:** none for topology; behaviour
proof in 34.7.10.4 (`PARALLEL-ISO-1`, section 3).
**Proof:** green parallel-isolation run, including the
foreign-read and error rounds.

## 7. Mapping of VC-H1 to VC-H7

Each condition names the task that discharges it and the
role that provides the proof. Implementation roles follow
`docs/workflow.md` section 7 (`smith` for `backend/` and
`frontend/`, `prover` for `tests/` and `**/src/test/**`, `warden` for config).

- **VC-H1 — Admin `sub` source:** satisfied in 34.7.7.1
  (migration consumes the configured value) and 34.7.7.5
  (retention verifies before deleting); the value itself
  is provided by 34.7.3 (other lane) and configured by
  `warden`. Proof: migration and retention tests by
  `prover` in 34.7.10.1; role providing evidence: `prover`
  with `smith` implementation.
- **VC-H2 — Admin union query:** 34.7.7.4 (`smith`);
  proof: HIST-1 and HIST-2 by `prover` in 34.7.10.1.
- **VC-H3 — Timeout persistence, both orders:** 34.7.7.3
  (`smith`, with the backend insert side from 34.7.7.2);
  proof: both-order timeout test by `prover` in
  34.7.10.4, role grant by `warden`.
- **VC-H4 — Atomic predicate under transition:** 34.7.7.4
  (`smith`); proof: READ-4 and READ-PENDING-REG by
  `prover` in 34.7.10.1 and 34.7.10.4.
- **VC-H5 — Error row end to end:** 34.7.7.2 (`smith`);
  proof: READ-2 and MIG-4 by `prover` in 34.7.10.1.
- **VC-H6 — Stored timeout grace 60 s:** predicate in
  34.7.7.4 (`smith`), decision basis this section and DH
  section 4.3; proof: READ-TIMEOUT-GRACE by `prover` in
  34.7.10.4. The task split itself is routed through
  story 34.6 (this document).
- **VC-H7 — In-memory store owner-only:** 34.7.7.4
  (`smith`); proof: READ-1 inside the grace window by
  `prover` in 34.7.10.1.

## 8. Task review and proposed decomposition

### 8.1 Findings against the Definition of Ready

`docs/task-management.md:74-88` requires one executing
role, one write area, and completion in one session.
Task 34.7.7 as titled bundles schema and migration, the
backend write path, the frontend timeout write, the read
rule, and retention — two write areas (`backend/`,
`frontend/`), two roles in effect (`smith` code plus
`warden` database role), and more than one session. Task
34.7.10 as titled bundles API tests, browser tests,
certificate and telemetry checks, and the parallel
isolation proof — likewise several sessions. Both violate
the leaf rules and are decomposed below. IDs continue the
existing numbering as subtasks of their parent.

### 8.2 Proposed subtasks of 34.7.7

- **34.7.7.1 — Schema extension and owner migration.**
  Role: `smith`. Write area:
  `backend/` (schema and migration code). Result: `owner`,
  `status`, `correlation_id`, `error_code`, `resolved_at`
  with the constraints and backfills of DH section 2,
  idempotent. Proof: migration integration test (MIG-1 to
  MIG-3) in 34.7.10.1, run by `prover`. Depends on:
  34.7.3 for the configured admin `sub` value (other lane).
- **34.7.7.2 — Backend write path with error rows.**
  Role: `smith`. Write area: `backend/` (backend
  packages). Result: owner, status, error code, and
  resolution time persisted for `done` and `error` before
  publish (DH section 3, item 2). Proof: VC-H5 test in
  34.7.10.1. Depends on: 34.7.7.1 and 34.7.5.
- **34.7.7.3 — Frontend timeout write and supersede.**
  Role: `smith`. Write area: `frontend/` (pending and
  controller packages). Result: section 4 of this document.
  Proof: timeout insert and supersede test in 34.7.10.4.
  Depends on: 34.7.7.1, 34.7.7.2, and 34.7.5; precondition
  is the frontend database role configured by `warden`.
- **34.7.7.4 — Read rule in the frontend.** Role:
  `smith`. Write area: `frontend/` (api and history
  packages). Result: principal binding, owner-only store,
  atomic predicate with 60 s grace, admin union without
  outer limit (DH sections 4.1 to 4.4, section 5 here).
  Proof: READ and HIST tests in 34.7.10.1. Depends on:
  34.7.7.1, 34.7.7.2, 34.7.7.3, 34.7.5, and 34.7.6.
- **34.7.7.5 — Per-user retention in the cleanup job.**
  Role: `smith`. Write area: `frontend/` (cleanup
  package). Result: per-owner retention with dry-run and
  apply, verification-before-delete abort (DH section 5)
  implementing Option A of section 2 (TASK-48). Proof: RET
  tests in 34.7.10.1. Depends on: 34.7.7.1 and 34.7.3 for
  the admin `sub` verification source.

### 8.3 Proposed subtasks of 34.7.10

Each subtask names one role, one write area, its proof,
and its dependencies in the same field format as section
8.2. The proof of each subtask is its own green run,
recorded as evidence in the subtask.

- **34.7.10.1 — API, migration, read-rule, retention
  tests.** Role: `prover`. Write area: `tests/`. Result:
  automated API and integration checks MIG, READ, HIST,
  and RET of the design, including READ-1 inside the
  grace window and the TASK-48 retention cases. Proof:
  green run of this subtask recorded as evidence.
  Depends on: 34.7.5 and 34.7.7.1 to 34.7.7.5.
- **34.7.10.2 — Browser login and session tests.**
  Role: `prover`. Write area: `tests/`. Result: browser
  checks LOGIN, LOGOUT, and RELOAD of the design over
  HTTPS. Proof: green run of this subtask recorded as
  evidence. Depends on: 34.7.6 and, for the HTTPS entry
  point, 34.7.1 and 34.7.2.
- **34.7.10.3 — Certificate and telemetry tests.**
  Role: `prover`. Write area: `tests/`. Result: CERT and
  OTLP checks of the design with the dev CA pinned.
  Proof: green run of this subtask recorded as evidence.
  Depends on: 34.7.1, 34.7.2, 34.7.8, and 34.7.9.
- **34.7.10.4 — Parallel isolation, timeout, carrier,
  and MAC tests.** Role: `prover`. Write area: `tests/`.
  Result: `PARALLEL-ISO-1` (section 3), the both-order
  timeout proof of VC-H3, SOAP-CARRIER-CC, and JMS-MAC-CC.
  Proof: green run of this subtask recorded as evidence.
  Depends on: 34.7.7.3, 34.7.7.4, and 34.7.5.

## 9. Order and dependencies

Within this lane: 34.7.7.1 first, because every later
subtask writes or reads the new columns. 34.7.7.2 and
34.7.7.3 follow in parallel after 34.7.7.1 — the backend
insert and the frontend timeout write are independent
code, and only their interaction (the unique conflict and
the supersede) joins them, which the both-order test in
34.7.10.4 covers. 34.7.7.4 follows 34.7.7.2 and 34.7.7.3
because the read predicate must see error rows and
superseded timeout rows. 34.7.7.5 needs only 34.7.7.1
(columns and owner) plus the admin `sub` source, so it can
run alongside 34.7.7.4. The 34.7.10 subtasks each follow
their implementation subtasks above; 34.7.10.4 closes the
area because it proves the interactions.

Dependencies to the other lane: 34.7.3 supplies the admin
`sub` value and the IdP clients (precondition for
34.7.7.1, 34.7.7.4, and 34.7.7.5); 34.7.5 supplies token
validation and principal derivation on every Java service
(precondition for 34.7.7.2 to 34.7.7.4 and for
34.7.10.1); 34.7.6 supplies the session principal and the
browser token carrier (precondition for 34.7.7.3,
34.7.7.4, and 34.7.10.2); 34.7.1 and 34.7.2 supply the
HTTPS entry point and dev CA (precondition for the real
chain checks in 34.7.10.2 and 34.7.10.3); 34.7.8 and
34.7.9 supply the authenticated collector and the browser
token (precondition for 34.7.10.3). The frontend database
role grant for 34.7.7.3 is a `warden` configuration action
and a precondition, not a subtask of 34.7.7.

## 10. Human decision on the admin lifecycle

The admin identity lifecycle of section 2 was decided by
the human on 2026-12-13 (TASK-48, Option A): only the one
configured admin `sub` keeps the retention exemption of
PDR-001 C4; after a re-creation of the admin account
retention stands still and deletes nothing until the
configuration is adjusted, and the rows of the former
admin are then treated like those of an ordinary owner
and capped at ten; a second admin `sub` receives no
exemption. No point of this document remains open for
the human.

## 11. References

- [design document](design-per-user-history-and-test-design.md)
  — TASK-34.5.2 design, VC-H1 to VC-H7 in its section 8
- [SPECS.md](SPECS.md) — FR-17, FR-29 to FR-35, FR-41 to
  FR-45, NFR-26
- [PDR-001](pdr/PDR-001-multi-user-roles-and-per-user-history.md)
  — Q1, Q2, C1 to C4 and the amendment of 2026-12-13
- [concept-authentication.md](concept-authentication.md)
  — invariants I1, I3, I8
- [testing.md](testing.md) — test levels and evidence
- [task-management.md](task-management.md) — Definition of
  Ready (section 3) and evidence (section 7)
- [workflow.md](workflow.md) — write authority (section 7)
- Code cited: `frontend-java/api/CalculationController.java`,
  `frontend-java/pending/PendingResults.java`,
  `frontend-java/reply/ReplyConsumer.java`
