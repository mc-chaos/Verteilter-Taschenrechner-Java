# Handover M4 — Authentication (TASK-34)

[README](../README.md) → [docs/index.md](index.md) →
**uebergabe-m4.md**

**Date:** 2026-12-12
**Worktree:**
`worktrees/M4/task-34-authentication`
**Branch:** `M4/task-34-authentication`
**HEAD:** `989448b`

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

- Status: `In Progress`. AC 1 to 5 unchecked in the task file.
- Delivered: PDR-001 in `docs/pdr/` with status `accepted`
  (human decisions Q1 to Q4 of 2026-12-12), plus the
  `CHANGELOG.md` entry under Unreleased.
- Gates: the gate chain for this story has not run yet. The task
  file holds only backlog notes (reading of review finding F9
  from story 34.1, and the editorial heading note). No Test,
  Judge, Devil, Review or Documentation vote is recorded on
  TASK-34.2 itself.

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

- Story 34.2 still needs its gate chain: Test, Judge, Devil,
  Review, Documentation, then Merge (order per
  `docs/project-start.md` section 5; the AGENTS.md gate chain
  also names Documentation before Merge). Its AC 1 to 5 are
  unchecked in the task file although PDR-001 is accepted.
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

1. Run the gate chain for story 34.2 and check its AC 1 to 5 in
   the task file.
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
