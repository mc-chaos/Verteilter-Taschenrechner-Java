# Handover M4 — Authentication (TASK-34)

[README](../README.md) → [docs/index.md](index.md) →
**uebergabe-m4.md**

> **Status:** transferred. The M4 state is carried into
> [uebergabe.md](uebergabe.md) (TASK-34.8.1); this file remains as the
> detailed M4 record.

**Date:** 2026-12-13
**Worktree:**
`worktrees/M4/task-34-authentication`
**Branch:** `M4/task-34-authentication`
**HEAD:** `a4c5792` (ahead of `main`; not pushed, not merged)

## Purpose

This file is the M4 handover for the case that the orchestrator
session loses its context. A new session must be able to continue
without the chat history. The human decided that the M4 handover
lives in this file, not in `docs/uebergabe.md`, because another
session maintains that file in the main checkout. TASK-34.8.1
transfers the content at the end of the milestone. Backlog files
live under `backlog/tasks/` in the main checkout only; they are
unversioned there and are not visible in the worktree.

## 1. State per task (M4)

Status values are quoted from the task files in the main checkout
at the time of writing. Acceptance criteria (AC) are quoted from
the same files.

### TASK-34 — Epic M4

- Status: `To Do`. AC 1 to 6 unchecked.
- Delivered: epic description, story structure and the human
  decisions E1 (story order) and E2 (handover file), recorded as
  comments on 2026-12-12.
- Gates: none recorded. The epic closes only when all eight
  stories are complete and proven.

### TASK-34.1 — Story: rough concept

- Status field: `Done` by decision of the human on 2026-12-12.
  AC 1 to 5 are checked (5/5). The merge into `main` is
  deliberately deferred, because the other session owns
  merges, pushes and the cleanup of branches and worktrees.
- Delivered: `docs/concept-authentication.md` (rough concept,
  decision basis, security invariants I1 to I8 in section 8).
- Gates: Judge `FAIL` with conditions first, then Judge PASS on
  re-vote (2026-12-12, 18:29). Devil (skeptic): go with
  conditions G1 to G5 (18:33). Review (paladin): FAIL first with
  findings F1 to F9, then PASS on re-vote (18:41); F1 to F9 are
  closed by section 8 of the concept. The re-vote notes a Test
  PASS on commit `e7ff83b` as reported, not repeated there.
  Documentation gate: commit `989448b` (see section 2).
  Conditions G1 to G5 and notes N1, N2 remain for later stories
  (see section 4).

### TASK-34.1.1 — Spike parent task

- Status field: `Done` by decision of the human on 2026-12-12.
  AC 1 to 5 are checked (5/5). The merge into `main` is
  deliberately deferred, because the other session owns
  merges, pushes and the cleanup of branches and worktrees.
- Delivered: answers to the five spike questions, evidenced in
  TASK-34.1.1.3 and TASK-34.1.1.4 and summarised in the Judge
  re-vote on this task (2026-12-12, 18:29). Spike code is not
  merged.
- Gates: Judge PASS on re-vote. No separate Test, Devil or
  Review votes are recorded on this task itself.

### TASK-34.1.1.1 — Kanidm spike (token and bootstrap)

- Status: `To Do`. AC 1 to 5 unchecked.
- Delivered: partial evidence from a stopped run (comments by
  warden, 2026-12-12, 16:01): Kanidm 1.12.3 reachable through
  nginx; bootstrap blocked by missing admin permissions; no
  OAuth2 client could be created, so no end-to-end flow ran.
- Gates: none. The task is superseded: the human switched the
  candidate from Kanidm to Rauthy on 2026-12-12 (comment by
  backlog, 16:03). The spike was not executed to completion.

### TASK-34.1.1.2 — Kanidm Spring Security spike

- Status: `To Do`. AC 1 to 5 unchecked.
- Delivered: nothing beyond the superseding comment (backlog,
  2026-12-12, 16:03). Depends on TASK-34.1.1.1.
- Gates: none. Superseded together with TASK-34.1.1.1.

### TASK-34.1.1.3 — Rauthy spike (token and bootstrap)

- Status: `Done`. AC 1 to 5 checked.
- Delivered: evidence comments (warden): Rauthy 0.38.3 behind
  nginx with matching `pub_url`, `proxy_mode` and
  `trusted_proxies`; idempotent JSON bootstrap with `reconcile`
  (second run 0 created, 0 updated); authorization-code flow
  with PKCE S256 proved (access token signed, `roles` claim
  present, offline JWKS verification); `client_credentials`
  advertised in discovery and offline-verifiable; role and
  group claims proved in access token, `id_token` and userinfo.
- Gates: no separate gate votes on this task. Its evidence was
  checked in the Judge votes on TASK-34.1 and TASK-34.1.1.

### TASK-34.1.1.4 — Rauthy Spring Security spike

- Status: `Done`. AC 1 to 5 checked.
- Delivered: evidence comments (smith): minimal Spring Boot 4.2
  client against Rauthy; Authorization Code with PKCE S256
  works (PKCE forced with `withPkce()` because Rauthy does not
  require it for confidential clients); roles mapped to Spring
  authorities; operator hop median 4.1 ms, p95 6.6 ms, inside
  the 1-second budget; offline validation via JWKS proved
  (HTTP 200 with Rauthy stopped); service path proved with
  `client_credentials`, the cleanup job needs its own token;
  RP-initiated logout round trip proved. Report is comment 5 on
  the task.
- Gates: no separate gate votes on this task. Its evidence was
  checked in the Judge votes on TASK-34.1 and TASK-34.1.1.

### TASK-34.2 — Story: PDR

- Status: `Done`; AC 1 to 5 are checked (5/5). The
  documentation gate is complete on this branch; merge and
  push stay with the other session (section 3).
- Delivered: PDR-001 in `docs/pdr/` with status `accepted`
  (human decisions Q1 to Q4 and Devil conditions C1 to C3 of
  2026-12-12), the index entry in `docs/pdr/README.md`, and
  the `CHANGELOG.md` entry under Unreleased. The built
  product still has no authentication; implementation is
  story 34.7.
- Gates: Test (validator) PASS at `c6a95f7` after the fix in
  `24abcba`; Judge PASS with AC 1 to 5 checked; Devil
  (skeptic) first No-Go with conditions C1 to C8, then Go at
  `c6a95f7` after the human decisions on C1 to C3 (C1 to C3
  closed; C4 to C8 open and referred to later stories, C9 to
  C12 new; see section 4); Review (paladin) PASS with
  non-blocking findings R1 to R6, all referred to later
  stories (section 4); Documentation: this gate.

### TASK-34.3 — Story: SPEC delta

- Status: not yet set to `Done`; AC 1 to 6 are checked. On the
  merged state all four gates are green (section 2). Open for
  this story are only the documentation gate and setting the
  status (section 7).
- Delivered: the SPEC delta in `docs/SPECS.md` (non-goals,
  FR-22, NFR-18, actors, new requirements FR-40 to FR-52 and
  NFR-27 to NFR-29, sections 4, 5, 8, 9 and 10).
- Gates: Test PASS on the second run (the first run was FAIL
  because of a pre-existing gap from `main`; the test vote was
  additionally entered in English); Judge PASS; Devil Go with
  conditions (2 conditions: actuator endpoints under FR-40,
  and the `smith` permissions, aligned by human decision on
  2026-12-13, section 3); Review PASS with six findings
  34.3-F1 to 34.3-F6 (section 4). Comments carry condition G4,
  finding F1 and note N2 from story 34.1 (see section 4).

### TASK-34.4 — Story: ADRs

- Status: `Done`; AC 1 to 6 are checked (6/6), as are all
  criteria of its eight children. The documentation gate is
  complete on this branch; merge and push stay with the other
  session.
- Delivered: five accepted ADRs — ADR-010 Rauthy 0.38.3 as
  the IdP in compose with its login page as sign-in
  (Keycloak comparison research only, Kanidm rejected);
  ADR-011 step-ca TLS termination by nginx on port 8443
  with about 24-hour leaves and renewal reload; ADR-012
  one client per workload and a frontend token exchange
  preserving `sub` with the backend audience; ADR-013
  HttpOnly, Secure and SameSite session cookie, no
  refresh token in `localStorage`, access token in memory
  only and RP-initiated logout; ADR-014 authenticated
  OTLP endpoint via the collector `oidcauthextension`
  against the IdP JWKS. ADR-006 is `superseded` by
  ADR-014, the ADR index is updated, and invariant I5 in
  `docs/concept-authentication.md` carries the OTLP
  exception of 2026-12-12.
- Spikes (evidence as task comments, no code in the
  branch): TASK-34.4.6 proved RS256 per client verified
  by Spring Security 7.2 without a custom decoder with
  explicit `iss`, `exp`, `aud` and `typ` checks and an
  `id_token` rejected as bearer; EdDSA needs a custom
  decoder. TASK-34.4.7 proved the collector extension
  (contrib 0.167.0) checks the audience but no scope, a
  missing token yields HTTP 401 with the calculation
  unaffected, and `otelcol_receiver_accepted_spans`
  proves the gap. TASK-34.4.8 proved the RFC 8693
  exchange preserves `sub`, carries the backend audience
  and `typ: at+jwt`, verifies offline via JWKS, and that
  exchanging a service token keeps `sub` absent.
- Gates: Test PASS (validator logs
  `tmp/validator/task-34.4-*.log` in the project root);
  Judge first FAIL with conditions J1 to J3, then PASS on
  re-vote at `16794f6` after the human decisions closed
  them; Devil (skeptic) Go with conditions D1 to D7,
  routed to stories 34.5 and 34.7 (section 4); Review
  (paladin) PASS with non-blocking findings 34.4-R1 to
  34.4-R5, likewise routed (section 4); Documentation gate
  complete on this branch.

### TASK-34.5 — Story: design

- Delivered: the two design documents
  `docs/design-login-and-token-propagation.md` (TASK-34.5.1)
  and `docs/design-per-user-history-and-test-design.md`
  (TASK-34.5.2), commits `335ce94` and `bb89960`.
- Gates: Test PASS, Judge PASS, Devil Go and Review PASS;
  all four gates are green. Findings F3 and F7 from the
  Review gate are closed with this documentation lane
  (ADR-012 precisions, section 4).
- Open points: S7 (rest), S8, S9 (rest), S10, S11, N1 and N2
  are routed to story 34.6 and to implementation tasks
  34.7.3, 34.7.5, 34.7.6, 34.7.7, 34.7.9 and 34.7.10.
  Next step is story 34.6.

### TASK-34.6 — Story: fine concept, task list

- Content: complete. Delivered: the fine concepts
  `docs/fein-konzept-m4-anmeldung-und-token.md` and
  `docs/fein-konzept-m4-historie-und-tests.md`, commits
  `2323bf2` and `a4c5792`. They fix login, session, token
  propagation, OTLP and operation, and per-user history, the
  read rule, retention and the test design. The human
  decisions of 2026-12-13 are incorporated: an absolute
  session cap of 8 hours (TASK-47), the retention exception
  under Option A (TASK-48), and the user access token staying
  at 3600 seconds with renewal at 1800 seconds of age and
  300 seconds remaining and a stop condition at the absolute
  IdP refresh limit (TASK-54). The bootstrap authenticates
  with a static admin API key; the admin `sub` is configured
  with marker and generation; retention never reads the IdP.
  The provisioner key gets its own UID and mode 0400 and
  cannot be read by nginx. The task list for story 34.7 is
  implemented and checked; the chain now has 36 tasks,
  including the new 34.7.5.6 (frontend SOAP token exchange),
  34.7.5.7 (backend operator-service token) and 34.7.3.3
  (frontend database role with a restricted procedure).
- Gates: all green. Test PASS in several rounds; the final
  check (round 6) is PASS with no open findings over the 36
  tasks: 0 cycles, all To Do, 29 leaf tasks with at most 4
  acceptance criteria each, VC-1 to VC-16 and VC-H1 to VC-H7
  fully assigned. Judge PASS for all four acceptance
  criteria of TASK-34.6. Devil re-vote Go; S1 to S14 are
  closed. Review re-vote PASS without a blocker; F1 is
  closed, the remaining findings are closed or routed into
  the tasks as conditions. The Documentation gate is this
  lane. All routed conditions from the earlier gates are
  thus decided or anchored in tasks.
- TASK-55 (two decisions, both taken by the human on
  2026-12-19): the queue-limits test is 1A (no extra
  queue-bound exhaustion test) and TASK-34.7.3.2 is not split
  (2A, already Done); its density for one session stays noted.
- Notes without a blocker: the release of AC 7 of story
  34.7 is evidenced only indirectly via FR-48; task
  34.7.5.1 reads densely for a single session; the six
  container tasks fulfil a write area only structurally,
  via their subtasks.

### TASK-34.7 — Story: implementation

- Status: `To Do`. AC 1 to 6 unchecked. Nothing delivered.
- Gates: none. Comments carry condition G5, findings F6 to F8
  and the I7 provisioner-key note from story 34.1. Whether this
  story is split is an open human decision (see section 4).

### TASK-34.8 — Story: acceptance

- Status: `To Do`. AC 1 to 4 unchecked. Nothing delivered.
- Gates: none. Comment carries finding F8 from story 34.1
  (certificate expiry assertion in browser tests).

### TASK-34.8.1 — Handover transfer

- Status: `To Do`. AC 1 to 5 unchecked. Assignee in the file:
  `@documenter`; the description names governance as writing
  role and `fast-generic` for git operations.
- Delivered: nothing yet. It transfers the content of this file
  into `docs/uebergabe.md` after M4 is merged into `main`,
  coordinated with the session that maintains that file.
- Gates: none.

## 2. Commits in the branch

In order, oldest first. The branch is ahead of `main`; it
is not pushed and not merged into `main`.

| Commit | Content |
| --- | --- |
| `64e4eb7` | Rough concept |
| `0007593` | Role model |
| `2d688aa` | Rauthy as spike candidate |
| `4687eeb` | Line break of the status line |
| `8cfb1bb` | Spike scope and conditions for story 34.4 |
| `48dc59e` | PDR draft |
| `8bddbcb` | Human decisions in the PDR |
| `e7ff83b` | Spike findings in the concept |
| `10dfb59` | Security invariants |
| `989448b` | Documentation gate |
| `24abcba` | Trailing newlines in CHANGELOG and PDR README |
| `c6a95f7` | Human decisions C1 to C3 in PDR-001 |
| `686bb26` | Story 34.2 recorded, handover refreshed |
| `cec5ef6` | Retention rule for the admin user |
| `9b53a4e` | Task type required for an ADR corrected |
| `2e40ace` | Missing trailing newline in ADR index |
| `53c1d60` | TLS termination and OTLP protection |
| `ddb4d80` | Session constraints for the WebUI |
| `b4b7d99` | Token propagation by exchange |
| `9e72ae2` | Identity provider choice |
| `16794f6` | OTLP endpoint without client scope |
| `619f549` | Repairs D2, D3, D4, R2 in the specification |
| `eda6323` | Merge of `main` into the branch, conflict-free |
| `3e7d1bf` | D1, D5, R3 after human decisions |
| `69caaa6` | Actuator endpoints, stored error content, history |
| `3ba0720` | Alignment of the `smith` permissions |
| `2323bf2` | Fine concept (story 34.6) |
| `a4c5792` | Fine concept (story 34.6) |

## 3. Human decisions (2026-12-12 and 2026-12-13)

The first group below was made by the human on 2026-12-12; the
decisions of 2026-12-13 follow at the end of this section.

- Story order: 34.2 runs in parallel to the spike, then 34.4,
  then 34.3, then 34.5, 34.6, 34.7 and 34.8. Recorded as comment
  E1 on TASK-34.
- Handover: written to `docs/uebergabe-m4.md`; TASK-34.8.1
  transfers it into `docs/uebergabe.md` at the end of the
  milestone. Recorded as comment E2 on TASK-34.
- Role model: two roles, `admin` and `user`; three users,
  `admin`, `user1` and `user2`. The username of the admin user
  matches the admin role.
- PDR decisions in PDR-001:
  - `admin` sees the entries of all users; `user1` and `user2`
    see only their own entries (Q1, Option A).
  - The newest 10 entries are counted per user; the 4 s TTL in
    FR-29 and the 60 s grace period in FR-31 stay unchanged per
    calculation (Q2, Option A).
  - Telemetry without a valid token is silently discarded; the
    calculation keeps working; the user is not told (Q3,
    Option A).
  - RP-initiated logout ends the IdP session and the application
    session; an expiring token is refreshed silently until the
    IdP session ends (Q4, Option A).
- Devil-gate decisions in PDR-001 (human, 2026-12-12):
  - C1 (admin view depth): the admin view is the union of the
    newest 10 entries per user, up to 30 rows with the three
    M4 users; FR-15 and FR-18 are amended in story 34.3.
  - C2 (read rule for `GET /api/results/{id}`): `admin` may
    open other users' entries with status `done` or `error`,
    but not those with status `timeout`; a timeout entry stays
    readable only by its submitter, and retrieval of another
    user's timeout entry is refused without revealing its
    existence. The check is server-side. (The status split was
    clarified by the human on 2026-12-13; see the decisions of
    2026-12-13 below.)
  - C3 (entries without an owner): existing M1-M3 entries
    without user attribution are assigned to the admin user;
    nothing is deleted in the migration and nothing is kept
    invisible.
- Story 34.4 decisions (human, 2026-12-12):
  - The OTLP endpoint is machine-to-machine communication
    and carries no client scope; a valid token and the
    endpoint's own audience are required, and no scope is
    assigned or enforced (ADR-014, invariant I5).
  - The concrete session store is decided in story 34.5,
    not in ADR-013, which fixes only the browser-side
    constraints of invariant I4.
  - Rejection of a token without `sub` on a product user
    read path is anchored in story 34.7 (its AC 7).
- Open questions in the concept need an owner and a due anchor,
  not calendar dates. The Judge re-vote on TASK-34.1 accepts
  this reading for AC 5.
- No merge into `main`, no push, no milestone closures and no
  cleanup of worktrees or branches. That belongs to another
  session.
- The host security filter blocks orders that combine the
  English word for the German Verlauf term with a later
  greater-than sign. Lanes therefore write paths in full and
  avoid that word in commit messages.
- Decisions of the human on 2026-12-13:
  - `main` is merged into this branch (done, `eda6323`,
    conflict-free).
  - `admin` may open other users' entries with status `done`
    or `error`; status `timeout` stays refused. Implemented
    in FR-41, FR-42 and sections 2, 4, 8 and 9 of the
    specification, in invariant I1 of the concept and as an
    amendment in PDR-001.
  - The `smith` permissions are aligned with the role table:
    `backend/**`, `frontend/**`, `worktrees/**/backend/**`
    and `worktrees/**/frontend/**` in `edit` and `write`.
    Committed in this branch, entered uncommitted in the main
    checkout; the host reload is confirmed. The effect is
    project-local.
  - The orchestrator permissions in the host configuration
    stay unchanged, although section 0 of `AGENTS.md` denies
    the orchestrator a shell and worktree management. The
    contradiction remains open as finding 34.3-F6.
  - The traceability gap from `main` stays with the other
    session; this branch adds only FR-30 there.
  - The test-gate vote was additionally entered in English.

## 4. Open points and conditions

### State of these points (2026-12-19)

This file is the detailed M4 record; the status note says it was
transferred to [uebergabe.md](uebergabe.md). The points below are kept as
written. Every routing target (stories 34.3 to 34.8) is `Done`, and the
M4 epic TASK-34 is `Done` (2026-12-15). Per point, the state today:

- G1–G4 (stories 34.3 to 34.6): historical, the owning stories are Done.
- G5 (story 34.7): the operating-effort items were worked in story 34.7
  (Done); the split of TASK-34.7.3.2 is decided (TASK-55, Done,
  2026-12-19: option 2A, no split because it is already Done).
- N1, N2 (stories 34.3, 34.5, 34.6): historical, the owning stories are
  Done.
- C4–C7, C9–C12 (stories 34.3 to 34.7): historical, the owning stories
  are Done.
- C8 (story 34.6): per-user isolation is implemented in M4; the
  reply-queue backlog NFR-26 is a documented accepted limitation. The
  exhaustion test is decided (TASK-55, Done, 2026-12-19: option 1A, no
  extra queue-bound exhaustion test).
- R1–R6, D1–D7, 34.4-R1–R5, condition 1 (stories 34.3 to 34.7):
  historical, the owning stories are Done. Condition 1 (actuator
  endpoints) is recorded in FR-40 and section 10 of
  [SPECS.md](SPECS.md) (TASK-34.7.11, Done).
- Condition 2 and 34.3-F1 (smith permissions): closed by the human
  decision of 2026-12-13 (section 3).
- 34.3-F2 (actuator): see condition 1.
- 34.3-F3 (content of an `error` entry): implemented in story 34.7
  (Done).
- 34.3-F4: closed by commit `69caaa6`.
- 34.3-F5 (CHANGELOG): part of the documentation gate of story 34.3
  (Done).
- 34.3-F6 (orchestrator permissions): **still open.** The project-local
  `.opencode/oh-my-opencode-slim.json` still allows `git worktree`,
  `git merge` and `git branch` in `bash`, while `AGENTS.md` section 0
  says the orchestrator has no shell and manages no worktrees. Owner:
  the human / host configuration.
- 34.3-R1 (backfill of migrated rows): routed to stories 34.5 and 34.7
  (Done).

The current source is [uebergabe.md](uebergabe.md) and the named backlog
task.

- Story 34.2: gate chain up to Documentation complete (this
  gate); AC 1 to 5 checked. Merge and push stay with the
  other session. Open conditions and findings from its Devil
  and Review gates are listed below.
- Devil conditions from story 34.1 (skeptic, 2026-12-12):
  - G1: service identity must not rely on `azp` alone; one
    client per workload with its own audience and scope; user
    tokens must never pass the service route. Treats story 34.4
    first, also 34.5 (invariant I3).
  - G2: prove the RS256 configuration or a custom decoder;
    state in the ADR that the Keycloak comparison rests on
    research only. Story 34.4.
  - G3: name the OTLP token path and the collector
    authenticator extension; define how telemetry gaps become
    visible in tests. Stories 34.4 and 34.5.
  - G4: the admin view spans 10 entries per user (up to 30);
    per-user retention changes FR-19 and FR-35; entries without
    an owner and timeout entries need an ownership check on the
    result read path. Stories 34.3, 34.5 and 34.6.
  - G5: operating effort (24 h certificates, nginx reload,
    step-ca availability, Rauthy 0.x, bootstrap secrets, port
    8443 in docs and tests). Story 34.7 as one story for all
    components plus schema, OTLP and TLS may be too large.
    Whether story 34.7 is split is an open decision for the
    human.
- Review notes from story 34.1 (paladin re-vote, non-blocking):
  - N1: I1 does not state that service tokens (no `sub`) are
    rejected on user read paths, nor that the owner column is
    `NOT NULL`. Stories 34.5 and 34.6 must decide both.
  - N2: the write path must derive the owner from `sub`, never
    from request input. Stories 34.3 and 34.5.
- Before story 34.4 starts (concept section 4 and task 34.4):
  - Prove RS256 or a custom decoder for EdDSA verification.
  - Mark the Keycloak comparison as research, not as a spike.
  - Fix the OTLP token path and the collector extension (G3).
  - Do not base service identity on `azp` alone (G1).
- Devil conditions from story 34.2 (skeptic): C1 to C3 closed
  by the human decisions of 2026-12-12 (section 3). Open,
  non-blocking for story 34.2:
  - C4: per-user retention vs. a cleanup job without user
    identity is under-specified (admin retention, orphaned
    owners, FR-19/FR-35 dry-run and confirmation semantics).
    Stories 34.5 and 34.6.
  - C5: Q4 asserts silent refresh until the end of the IdP
    session as decided, though it depends on session design
    and IdP; phrase as intent with a verification condition.
    Stories 34.4 and 34.5.
  - C6: "no further roles or users" can be misread against
    service clients; clarify end-user roles and users vs.
    service clients. Story 34.4.
  - C7: Q3 names no test evidence for making the telemetry
    gap visible in tests. Stories 34.4 and 34.5.
  - C8: multi-user reply-queue precondition from SPECS
    section 10 not addressed (shared selector FR-17, queue
    bound NFR-26). Story 34.6.
  - C9: invariant I1 in the concept is not reconciled with
    the C2 admin read exception; carve out admin reads of
    entries with status `done` or `error`, keep timeout
    entries under `owner = sub`. Blocks story 34.5.
    Stories 34.3 and 34.5. (Carve-out now stated per status;
    see section 3, decisions of 2026-12-13.)
  - C10: history list cannot express C2; the DTO needs status,
    correlation ID and owner per row. Must be handled in
    story 34.3. Stories 34.3 and 34.5.
  - C11: affected list in PDR-001 omits
    `GET /api/results/{correlationId}` and FR-30, both touched
    by the C2 refusal rule. Story 34.3.
  - C12: C3 statement "nothing is deleted" holds only for the
    migration; per-user retention keeps the newest 10 entries
    per non-admin owner and all entries of the admin owner
    in full (PDR-001 C4, FR-19). The admin exemption keys on
    the configured admin `sub`. Stories 34.3 and 34.7.
- Review findings from story 34.2 (paladin, PASS,
  non-blocking):
  - R1 (Medium): reconcile invariant I1 with the admin read
    exception; timeout entries stay under `owner = sub`.
    Stories 34.3 and 34.5.
  - R2 (Medium): history DTO needs status, correlation ID
    and owner per row (the fields the read rule needs).
    Stories 34.3 and 34.5.
  - R3 (Low): refusal must be uniform per caller and must
    not distinguish an unknown ID from a forbidden timeout
    entry. Stories 34.3 and 34.5.
  - R4 (Medium): authorization must be one atomic server-side
    check on the stored row state; define behaviour for
    pending foreign entries (the timeout transition wins).
    Story 34.5.
  - R5 (Low): owner filter and admin flag from the token
    only, never from request input; add a negative test.
    Stories 34.3 and 34.5.
  - R6 (Low): qualify "nothing is deleted" as migration-only
    (story 34.3; migrated entries may later be deleted by
    per-user retention, story 34.7), and rephrase the silent
    refresh as intent with a verification condition (stories
    34.4 and 34.5).
- Devil conditions from story 34.4 (skeptic, Go with
  conditions; routing comments on TASK-34.5 and TASK-34.7):
  - D1: story 34.7 (34.7.1 and 34.7.2) needs a verification
    criterion and a fallback for the never spiked step-ca
    core: JWK provisioner and renewal daemon with reload.
  - D2: story 34.7 (34.7.8) re-proves the collector `oidc`
    extension against the pinned contrib tag and against
    the real IdP JWKS instead of a local one.
  - D3: story 34.5 (34.5.1) fixes the physical token
    carrier on the SOAP hop and on the JMS hop and whether
    `sub` crosses from backend to the operator services.
  - D4: story 34.5 (34.5.1) fixes the exact expected
    audience per workload and names the negative test for
    a token without that audience.
  - D5: story 34.5 designs the admin API bootstrap for
    `allowed_resources` under invariant I7 and proves it
    idempotent; story 34.7 (34.7.3) implements it without
    credentials in the repository or the image.
  - D6: story 34.5 (34.5.1) fixes the concrete session
    store, the SameSite value and CSRF protection, the
    proof for silent refresh, and tests logout.
  - D7: story 34.5 (34.5.1) fixes the lifetime and issuer
    of the OTLP token; story 34.7 (34.7.9) fixes both and
    addresses the flooding risk of a collector token.
- Review findings from story 34.4 (paladin, PASS,
  non-blocking; routing comments on TASK-34.5 and
  TASK-34.7):
  - 34.4-R1 (Medium): story 34.7 defines the storage of
    the step-ca provisioner key and the CA password under
    invariant I7.
  - 34.4-R2 (Low): story 34.5 narrows the claim in
    ADR-010 that ADR-013 and ADR-014 are spike-covered.
  - 34.4-R3 (Low): story 34.7 verifies that the collector
    enforces `typ: at+jwt` and rejects an `id_token` as
    bearer token.
  - 34.4-R4 (Low): story 34.7 pins the step-ca and nginx
    image versions.
  - 34.4-R5 (Low): story 34.5 fixes the SameSite value
    and CSRF protection for the session cookie.
- Devil conditions from story 34.3 (second vote, 2026-12-13,
  Go with conditions):
  - Condition 1: the `/actuator/health` and
    `/actuator/info` endpoints in backend, frontend and
    operator service are reachable unauthenticated in the
    compose network since the `main` state; their relation
    to FR-40 is not regulated. They are not reachable via
    nginx, so NFR-14 holds. Story 34.5 decides, story 34.7
    implements (also section 10 of `docs/SPECS.md`).
  - Condition 2: the `smith` permissions aligned with the
    role table; closed by the human decision of 2026-12-13
    (section 3, commit `3ba0720`).
- Review findings from story 34.3 (paladin, PASS, 2026-12-13):
  - 34.3-F1: `smith` permissions; closed by the alignment
    decision of 2026-12-13 (section 3).
  - 34.3-F2: actuator endpoints under FR-40; see condition 1
    above.
  - 34.3-F3: the stored content of an `error` entry is now
    fixed in FR-42 and sections 4 and 5 of the specification
    (`result` stays `null`, only the generic code is kept);
    stories 34.5 and 34.7 must implement it.
  - 34.3-F4: change-history row for 2026-12-13; closed by
    commit `69caaa6`.
  - 34.3-F5: `CHANGELOG.md` lacks the SPEC delta; part of the
    documentation gate of story 34.3 (section 7).
  - 34.3-F6: the orchestrator permissions in the host
    configuration stay unchanged although section 0 of
    `AGENTS.md` denies the orchestrator a shell and worktree
    management; remains open (section 3).
  - 34.3-R1: routed to stories 34.5 and 34.7: backfill values
    for `status` and `correlation_id` of the migrated rows
    from M1 to M3.
- The human confirmed on 2026-12-13 that the project
  remains at version `1.0.0` and that no minor-version
  successor is introduced. The documentation gate of
  story 34.3 therefore does not wait for a version decision.

## 5. Known pitfalls

- Rauthy signs access tokens with EdDSA and `typ: at+jwt`.
  Spring Security 7.2 cannot verify EdDSA, and `at+jwt` is
  rejected by default. The spike used RS256. Decision open for
  story 34.4.
- PKCE is not enforced for confidential clients in Rauthy.
  `withPkce()` is needed in Spring Security.
- Rauthy fails at startup when `pow.difficulty` is outside the
  range 10 to 99.
- In the spike the user token carries the same `azp` value as
  the service token (`confidential-app`). See G1.
- The service token has no `sub` claim; it identifies a client,
  not a user.
- step-ca leaf certificates run for 24 hours; nginx needs a
  reload after renewal, otherwise it keeps serving the expired
  certificate.
- The entry point is port 8443.
- Rauthy is version 0.x (spike: 0.38.3) with possible breaking
  changes.

## 6. Commands to verify the state

Run backlog commands in the main checkout (project root), where
`backlog/` exists. Run git commands in the worktree.

Working directory: project root (main checkout)

```bash
backlog task list --plain
backlog task view TASK-34
backlog task view TASK-34.1
backlog task view TASK-34.1.1
backlog task view TASK-34.2
backlog task view TASK-34.8.1
```

Working directory: `worktrees/M4/task-34-authentication`

```bash
git branch --show-current
git log --oneline main..HEAD
git status --short --branch
./mvnw -B --no-transfer-progress verify
```

The gate evidence lies under `tmp/validator/`, `tmp/judge/`,
`tmp/skeptic/` and `tmp/paladin/` in the project root. It
must not be deleted.

## 7. Next steps

In the order in which they are due:

1. Documentation gate for story 34.3 (carried out with this
   handover): `CHANGELOG.md`, this file and `README.md`
   checked; the project stays at `1.0.0`, as confirmed by the
   human on 2026-12-13. Then set story 34.3 and its children
   to `Done`.
2. Story 34.5 (design) is complete: commits `335ce94` and
   `bb89960`, all four gates green (Test PASS, Judge PASS,
   Devil Go, Review PASS). Findings F3 and F7 are closed
   with this documentation lane.
3. Story 34.6 (fine concept and task list) is complete:
   commits `2323bf2` and `a4c5792`, the task list for story
   34.7 implemented and checked (36 tasks). All gates are
   green: Test PASS (final round 6 without open findings),
   Judge PASS, Devil re-vote Go (S1 to S14 closed), Review
   re-vote PASS without a blocker; the Documentation gate
   is this lane. TASK-55 is decided (Done, 2026-12-19): 1A, no
   extra queue-limits test, and 2A, no split of TASK-34.7.3.2.
   The notes without a blocker are recorded under TASK-34.6 above.
4. Next follows the implementation of story 34.7 with
   tasks 34.7.1 to 34.7.11 and their subtasks, treating
   conditions D1, D2, D5 and D7 and findings 34.4-R1,
   34.4-R3 and 34.4-R4.
5. Story 34.8 (acceptance).
6. TASK-34.8.1: transfer this file into `docs/uebergabe.md`
   in the main checkout, coordinated with the other
   session, after M4 is merged into `main` by the
   authorised lane.

## Rules a follow-up session must know

From `docs/task-management.md` and `docs/project-start.md`:

- Backlog changes run in the main checkout through the `backlog`
  CLI, even for lanes working in a worktree. Until the daily
  branch merge they are visible only there.
- Gate votes are comments in the backlog task, written by the
  reviewing agent itself (`--comment`, `--comment-author`).
  The orchestrator transcribes no vote and reads no task file;
  it routes from `backlog task list --plain`.
- Gates run sequentially: Test and its vote first, then Judge
  with the test vote as input, then Devil and Review, then
  Merge only with all votes green.
- Spike code is not merged; a spike ends with a decision plus a
  short report.
- The orchestrator writes only `AGENTS.md`; every other change
  goes through a subagent lane. It has no shell; `fast-generic`
  runs commands.
