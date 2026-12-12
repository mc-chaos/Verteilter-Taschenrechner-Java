# Handover M4 — Authentication (TASK-34)

[README](../README.md) → [docs/index.md](index.md) →
**uebergabe-m4.md**

**Date:** 2026-12-12
**Worktree:**
`worktrees/M4/task-34-authentication`
**Branch:** `M4/task-34-authentication`
**HEAD:** `c6a95f7` (the documentation-gate commit for
story 34.2 follows after it)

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

- Status: `In Progress` in the task file; AC 1 to 5 are
  checked (5/5). After this documentation gate the story is
  complete on this branch; merge and push stay with the other
  session (section 3).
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

- Status: `To Do`. AC 1 to 6 unchecked. Nothing delivered.
- Gates: none. Comments carry condition G4, finding F1 and note
  N2 from story 34.1 (see section 4).

### TASK-34.4 — Story: ADRs

- Status: `To Do`. AC 1 to 6 unchecked. Nothing delivered.
- Gates: none. Comments carry conditions G1 to G3 and findings
  F2, F3, F4, F6, F7 from story 34.1 (see section 4).

### TASK-34.5 — Story: design

- Status: `To Do`. AC 1 to 5 unchecked. Nothing delivered.
- Gates: none. Comments carry conditions G3, G4, findings F1 to
  F5 and notes N1, N2 from story 34.1 (see section 4).

### TASK-34.6 — Story: fine concept, task list

- Status: `To Do`. AC 1 to 4 unchecked. Nothing delivered.
- Gates: none. Comments carry condition G4, finding F1 and note
  N1 from story 34.1 (see section 4).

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

In order, oldest first. Nothing is pushed or merged.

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

## 3. Human decisions (2026-12-12)

Each decision below was made by the human on 2026-12-12.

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
    open normal result entries of other users, but not their
    timeout entries; a timeout entry stays readable only by
    its submitter, and retrieval of another user's timeout
    entry is refused without revealing its existence. The
    check is server-side.
  - C3 (entries without an owner): existing M1-M3 entries
    without user attribution are assigned to the admin user;
    nothing is deleted in the migration and nothing is kept
    invisible.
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

## 4. Open points and conditions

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
    the C2 admin read exception; carve out admin normal-entry
    reads, keep timeout entries under `owner = sub`. Blocks
    story 34.5. Stories 34.3 and 34.5.
  - C10: history list cannot express C2; the DTO needs status,
    correlation ID and owner per row. Must be handled in
    story 34.3. Stories 34.3 and 34.5.
  - C11: affected list in PDR-001 omits
    `GET /api/results/{correlationId}` and FR-30, both touched
    by the C2 refusal rule. Story 34.3.
  - C12: C3 statement "nothing is deleted" holds only for the
    migration; per-user retention will delete migrated admin
    entries beyond the newest 10. Stories 34.3 and 34.7.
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
git log --oneline -10
git status --short
```

## 7. Next steps

In the order in which they are due:

1. Story 34.2 is complete after this documentation gate
   (merge and push stay with the other session). Next step
   is story 34.4, with the preconditions from section 4.
2. Start story 34.4 after the conditions in section 4 are met:
   RS256 or custom decoder proved, Keycloak comparison marked
   as research, OTLP token path and collector extension fixed,
   service identity not based on `azp` alone.
3. Story 34.3 (SPEC delta), after the ADR, so that interfaces
   are not rewritten twice. It treats G4 and note N2.
4. Story 34.5 (design). It treats G3, G4, notes N1 and N2 and
   findings F1 to F5 via invariants I1 to I5.
5. Story 34.6 (fine concept and task list). It treats G4 and
   note N1.
6. Human decision on G5: whether story 34.7 is split.
7. Story 34.7 (implementation), then story 34.8 (acceptance).
8. TASK-34.8.1: transfer this file into `docs/uebergabe.md` in
   the main checkout, coordinated with the other session, after
   M4 is merged into `main` by the authorised lane.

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
