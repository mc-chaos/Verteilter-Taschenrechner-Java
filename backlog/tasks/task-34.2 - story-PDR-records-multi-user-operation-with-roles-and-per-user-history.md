---
id: TASK-34.2
title: '[story] PDR records multi-user operation with roles and per-user history'
status: Done
assignee:
  - governance
created_date: '2026-12-12 15:38'
updated_date: '2026-12-12 21:21'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
  - docs/PROJECT.md
documentation:
  - docs/pdr/
parent_task_id: TASK-34
type: task
ordinal: 36000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: a product decision record for M4 that decides multi-user operation.

Content: real multi-user operation, role model with Admin and User1 and User2, per-user history and the login page of the IdP as the accepted product decision.

Facts:
- Multi-user is intended by the human.
- The history is today global (ORDER BY id DESC LIMIT 10, FR-18) and needs a per-user assignment plus a schema change.
- The IdP runs in compose; the login page of the IdP is accepted.
- Open from story 1: whether Admin and User1 and User2 are three users or three roles and whether Admin sees the history of all users.
- The decision on the IdP candidate (Keycloak or Kanidm) belongs to the ADR; this PDR decides the product behaviour.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 A PDR under docs/pdr/ records multi-user operation as the product decision
- [x] #2 The role model with Admin and User1 and User2 is decided
- [x] #3 Per-user history is decided and the global history is named as replaced
- [x] #4 The login page of the IdP is accepted as the product decision
- [x] #5 The PDR names the triggering task ID back
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 18:37
---
Review finding from story 34.1: F9 Low (concept consistency). The governance lane checked all three points against the current file and found no contradiction; the result goes into the re-vote. Full text in TASK-34.1.
---

author: backlog
created: 2026-12-12 18:42
---
Review note from story 34.1: the heading of section 7 in the concept is editorial, because two of the five questions are decided. The documentation lane renames it. Full text in TASK-34.1.
---

author: validator
created: 2026-12-12 19:06
---
Verdict: FAIL

Scope: TASK-34.2 test gate on branch `M4/task-34-authentication`, worktree `/home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/worktrees/M4/task-34-authentication`, HEAD `71be4b0b6617db97322a2be8eb26c87312b19733` (clean worktree). Root checkout had unrelated modified/untracked `backlog/` files outside this worktree; not part of this validation.

Entered by the backlog lane on behalf of the validator lane, which has no backlog CLI in its session.

Checked commands (exit status):
- `git -C <worktree> diff --name-only main...HEAD` (listed 6 changed files: `CHANGELOG.md`, `docs/concept-authentication.md`, `docs/index.md`, `docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md`, `docs/pdr/README.md`, `docs/uebergabe-m4.md`) — exit 0
- `markdownlint --config /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/.markdownlint.yaml CHANGELOG.md docs/concept-authentication.md docs/index.md docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md docs/pdr/README.md docs/uebergabe-m4.md` (cwd: worktree) — exit 1
- `bash /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/scripts/doctor.sh` (cwd: worktree) — exit 0
- Manual evidence check (Python): path scope vs allowed set (`docs/`, `README.md`, `CHANGELOG.md`, `.agents/`, `.opencode/`, `AGENTS.md`/`CLAUDE.md`), per-commit `Role:` trailer/path-scope, EOF newline, `{{...}}` placeholder scan, basic secret-pattern scan — exit 0
- `podman run --rm -v <repo>:/repo:ro,Z ghcr.io/gitleaks/gitleaks:v8.30.1 git --log-opts=main..71be4b0 /repo` (main-repo mount; 11 commits scanned) — exit 0
- `podman run --rm -v <worktree>:/repo:ro,Z -w /repo docker.io/lycheeverse/lychee:0.24.2 --no-progress <6 changed md files>` — exit 0 (53 total, 53 OK, 0 errors)

Findings:
1. FAIL (MD047 / EOF newline, affects commit `8bddbcb` TASK-34.2, present at `71be4b0`): `docs/pdr/README.md` does not end with a trailing newline. Evidence: `markdownlint` reports `docs/pdr/README.md:103:21 error MD047/single-trailing-newline`; byte check confirms last bytes are not `\n`.
2. FAIL (EOF newline, affects commit `989448b` TASK-34.1, present at `71be4b0`): `CHANGELOG.md` does not end with a trailing newline. Evidence: byte check confirms file ends with `...HEAD -->` and no final `\n`.

Non-blocking observations:
- All 11 branch commits declare `Role: governance` and touch only governance-allowed paths (`docs/*`, `CHANGELOG.md`); no file outside `docs/`, `README.md`, `CHANGELOG.md`, `.agents/`, `.opencode/`, `AGENTS.md`/`CLAUDE.md` changed.
- No secret-pattern hits in changed files; gitleaks scanned 11 commits with no leaks.
- `{{...}}` tokens exist in changed files but are template/example/meta context (`docs/pdr/README.md` template block, `docs/index.md` intentional-placeholder note, pre-existing CHANGELOG example/history lines not introduced by this branch diff); not treated as open unresolved placeholders.
- A first gitleaks attempt mounting the worktree directly scanned 0 commits due worktree gitdir reference (invalid evidence); the main-repo-mount scan above is the valid one.

Logs (complete): `/home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.2-20261212-200040/` (`markdownlint.log`, `doctor.log`, `manual-checks.log`, `commit-scope.log`, `gitleaks-podman-main.log`, `gitleaks-podman.log`, `lychee.log`).
---

author: validator
created: 2026-12-12 19:09
---
Verdict: PASS

Scope: TASK-34.2 revote (test gate) on branch `M4/task-34-authentication`, worktree `/home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/worktrees/M4/task-34-authentication`, HEAD `24abcbaa26344a52f1365abe2b945ca5eef524e9` (clean worktree). Previous FAIL findings rechecked at this state.

Entered by the backlog lane on behalf of the validator lane, which has no backlog CLI in its session.

Status of previous findings:
1. FIXED (`docs/pdr/README.md` missing trailing newline, MD047; previously on commit `8bddbcb`, present at `71be4b0`): file now ends with LF (`last_byte=10`); `markdownlint` reports no issue.
2. FIXED (`CHANGELOG.md` missing trailing newline; previously on commit `989448b`, present at `71be4b0`): file now ends with LF (`last_byte=10`).

Fix commit verification (`24abcba`, `docs: add the missing trailing newlines`, trailers `Role: governance`, `Task: 34.2`): touches only `CHANGELOG.md` and `docs/pdr/README.md`; diff contains only the two missing-trailing-newline additions (no other content change). Trailer matches path scope (governance may write `docs/` and `CHANGELOG.md`).

Checked commands (exit status):
- `git -C <worktree> show --name-only --format= 24abcba` / `git -C <worktree> show --unified=5 --format= 24abcba -- CHANGELOG.md docs/pdr/README.md` (verified fix commit scope/content) — exit 0
- `markdownlint --config /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/.markdownlint.yaml CHANGELOG.md docs/concept-authentication.md docs/index.md docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md docs/pdr/README.md docs/uebergabe-m4.md` (cwd: worktree) — exit 0
- Byte EOF check (Python) for all 6 changed markdown files — exit 0; all `endswith_lf=True`
- Branch/path/role check (Python): `git diff --name-only main...HEAD` (6 files, all within allowed scope) and per-commit trailer/path validation for all commits `main..HEAD` (12 commits, all `Role: governance`, no out-of-scope paths) — exit 0
- `podman run --rm -v <project-root>:/repo:ro,Z ghcr.io/gitleaks/gitleaks:v8.30.1 git --log-opts=main..24abcba /repo` (valid scan: project-root mount, not worktree mount; 12 commits scanned, ~46157 bytes) — exit 0, no leaks
- `podman run --rm -v <worktree>:/repo:ro,Z -w /repo docker.io/lycheeverse/lychee:0.24.2 --no-progress <6 changed md files>` — exit 0 (53 total, 53 OK, 0 errors)

New findings: none.

Logs (complete): `/home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.2-revote-20261212-200712/` (`markdownlint.log`, `eof-check.log`, `scope-and-roles.log`, `gitleaks-podman-main.log`, `lychee.log`).
---

author: judge
created: 2026-12-12 19:10
---
Judge: PASS (English vote per docs/project-start.md gate format).

Scope verified by judge: worktree HEAD 24abcba (git rev-parse), clean status, diff vs main limited to CHANGELOG.md, docs/concept-authentication.md, docs/index.md, docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md, docs/pdr/README.md, docs/uebergabe-m4.md.

Per acceptance criterion:
- #1 fulfilled: PDR status accepted with human decisions dated 2026-12-12 (PDR-001:17-21); real multi-user operation decided (PDR-001:65-68); index line accepted (docs/pdr/README.md:94); CHANGELOG entry (CHANGELOG.md:57-61).
- #2 fulfilled: two roles and three users decided (PDR-001:69-72); admin visibility decided in Q1 (PDR-001:101-102,116-121).
- #3 fulfilled: per-user history decided, global history named as replaced (PDR-001:73-80); depth per user in Q2 (PDR-001:153-158).
- #4 fulfilled: IdP login page accepted, no WebUI login form (PDR-001:81-83,230).
- #5 fulfilled: triggering task named back (PDR-001:11-13,295).

Evidence checked: backlog task view 34.2 (5 criteria, comments #1-#3); PDR-001 lines above; docs/pdr/README.md:94; CHANGELOG.md:57-61; docs/concept-authentication.md:27-33,155-169,175-199 (no contradiction with PDR; Q1/Q2 marked decided 2026-12-12, Q3/Q4 consistent); TASK-34.1 review re-vote (F9 closed, heading note editorial) and devil conditions assigned to 34.3/34.4/34.5/34.6; test re-run logs tmp/validator/task-34.2-revote-20261212-200712/ (markdownlint, lychee, gitleaks EXIT:0; EOF check endswith_lf=True) and own byte check: docs/pdr/README.md and CHANGELOG.md last byte 0a.

Open conditions, not blocking these criteria: (a) concept section 7 heading rename still pending (concept-authentication.md:155) - documentation lane per TASK-34.2 comment #2; (b) validator PASS comment at 24abcba is not yet visible in this task (only FAIL #3 at 71be4b0) - backlog lane must transcribe it; logs were verified directly by judge; (c) follow-ups remain assigned: SPEC delta/schema/retention and admin aggregate view (34.3), IdP/session/OTLP design (34.4/34.5).

Extra content beyond the five criteria (Q3 telemetry, Q4 logout/session, cleanup job not a user) corresponds to concept section 7 questions and the human decisions named in PDR-001:19-21,89-95; no contradiction found. Status unchanged.
---

author: skeptic
created: 2026-12-12 19:14
---
## Devil gate vote — TASK-34.2 (PDR-001)

**Verdict: No-Go**

**Scope:** Worktree `/home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/worktrees/M4/task-34-authentication`, branch `M4/task-34-authentication`, HEAD `24abcba`. Read-only gate: no repository change, no git/backlog write, no container change.

Entered by the backlog lane on behalf of the skeptic lane, which has no backlog CLI in its session.

**What holds (steel-man):** The PDR is, for the most part, a product decision and not a technical solution text. Real multi-user operation (PDR-001:65-68), two roles and three users (69-72), per-user attribution replacing FR-18 (73-80), the IdP login page as the login (81-83), admin visibility (101-121), history depth (153-158), telemetry behaviour (189-192) and logout (221-226) are all answerable by a product owner. The four questions were put to the human, the rejected options stay marked, and the separation from ADR/design (PDR-001:57-59, 228-246) is clean. The problems are not “the PDR is too technical” but two unresolved product consequences and one contradiction.

### Conditions

**C1 [High — blocks 34.3] Admin history depth is neither stated nor confirmed, and contradicts FR-15/FR-18.**
PDR-001:76-78 and 116-121 say the admin sees the entries of all users; PDR-001:153-158 fixes 10 per user; PDR-001:118-119 says the admin view “spans the per-user sets of newest 10 entries”. With three users that is up to **30 rows**. FR-15 (SPECS:63), FR-18 (SPECS:66) and the acceptance scenario (SPECS:208-209) fix 10. The PDR lists FR-15 and section 8 as “affected” (PDR-001:238-242) but never states the new number, and none of the Q1 options (PDR-001:101-114) mentioned a row count, so the human never chose “admin sees 30”. 34.3 cannot write a precise requirement until this is decided (merged newest 10 vs. union of three 10-sets). The consequence at PDR-001:254-256 (“34.3 derives the delta without re-deciding product behaviour”) is therefore not true yet. Target: **34.3**, with a human confirmation and a PDR amendment.

**C2 [High — blocks 34.3 and 34.5] Q1 (admin sees all) contradicts Q2 (timeout readable only by the submitter) for `GET /api/results/{id}`.**
PDR-001:146-148 says a timeout result “must be readable only by the user who submitted that calculation”; PDR-001:101-121 gives admin visibility over all users; concept I1 (concept-authentication.md:175-177) says every read path enforces `owner = sub` while “admin is a server-side role check”. These three statements do not say whether admin may read another user’s result entry. If yes, Q2 is false; if no, admin sees history rows (including timeout entries) that admin cannot open, and the `owner = sub` rule has an undocumented exception. The PDR must decide the rule for result entries and timeout entries explicitly, including admin. Target: **34.3** (rule), **34.5** (design).

**C3 [Medium — blocks 34.3, affects 34.7] Existing rows without an owner are not decided.**
The M1-M3 history has no user attribution (SPECS:136-150; PDR-001:33-39). A per-user history with a `NOT NULL` owner needs a migration decision: delete, assign to admin, or keep invisible. The PDR does not name it; TASK-34.3 comment G4 already flags it (backlog/tasks/task-34.3:54). Target: **34.3** (requirement), **34.7** (execution).

**C4 [Medium — blocks 34.5/34.6, not 34.3] Per-user retention vs. a cleanup job without a user identity is under-specified.**
Decision 5 (PDR-001:84-87) says the cleanup job has no user identity; Q2 (PDR-001:133-141, 153-158) requires 10 per user. A token without `sub` cannot naturally enumerate owners. The PDR does not decide what retention means for the admin (own 10 only or all), for orphaned owners, or how the dry-run/confirmation of FR-19/FR-35 changes. PDR-001:261-262 names the rework but not these semantics. Target: **34.5/34.6**.

**C5 [Medium — blocks 34.4/34.5, not 34.3] Q4 asserts an unverified behaviour as decided.**
PDR-001:221-226 decides “an expiring token is refreshed silently until the IdP session ends; only then is a new sign-in required”. Whether the application can observe the end of the IdP session while it still holds a refresh token depends on the session design (34.4/34.5) and on the IdP; the PDR itself notes that a different IdP requires re-checking (PDR-001:263-266). This should be phrased as intent with a verification condition, not as a proven product behaviour. Target: **34.4/34.5**.

**C6 [Low — not blocking] “No further roles or users” can be misread.**
PDR-001:69-72 says there are no further roles or users, while decision 5 (84-87) and concept I3 (concept-authentication.md:181-184) require service clients. Clarify “no further end-user roles or users; service clients are not users”. Target: **34.4**.

**C7 [Low — not blocking] Q3 gives no way to make the telemetry gap visible in tests.**
Silent dropping (PDR-001:189-192) is a clean product decision, but the PDR should name the test evidence expectation; concept G3 (backlog/tasks/task-34.4:55) assigns it. Target: **34.4/34.5**.

**C8 [Low — not blocking] The multi-user reply-queue precondition from SPECS section 10 is not addressed.**
SPECS:255 defers “per-client reply queues, TTLs”. The PDR keeps the TTLs and leaves isolation to design (PDR-001:148-151), but it does not say whether FR-17’s shared selector (SPECS:65) and the queue bound NFR-26 (SPECS:193) remain sufficient. Target: **34.6**.

### Checked sources
- `docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md` (all 306 lines, worktree)
- `docs/pdr/README.md`, `CHANGELOG.md`, `docs/concept-authentication.md`, `docs/project-start.md` (worktree)
- `docs/SPECS.md` (project root, all 267 lines)
- Backlog task files TASK-34, 34.2, 34.3, 34.4, 34.5, 34.6, 34.7, 34.8, read directly from `backlog/tasks/` because this session has no backlog CLI
---

author: backlog
created: 2026-12-12 20:36
---
Human decision of 2026-12-12, answering the Devil conditions of this story. C1 (admin view depth): option B. The admin view is the union of the newest 10 entries per user; with three users that is up to 30 rows. FR-15 and FR-18 must be amended in the SPEC delta of story 34.3. C2 (read rule for GET /api/results/{id}): option C. The admin may open normal result entries of other users. The admin may not open timeout entries of other users; timeout entries stay readable only by the user who submitted the calculation. C3 (rows without an owner from M1 to M3): option B. Existing rows without an owner are assigned to the admin user. Source of the conditions: Devil gate vote in this task.
---

author: skeptic
created: 2026-12-12 20:41
---
## Devil gate revote — TASK-34.2 (PDR-001)

**Verdict: Go**

**Scope:** Worktree `/home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/worktrees/M4/task-34-authentication`, branch `M4/task-34-authentication`, HEAD `c6a95f7` (as stated; this session has no shell to re-verify). Read-only gate: no repository change, no git/backlog write, no container change.

Entered by the backlog lane on behalf of the skeptic lane, which has no backlog CLI in its session.

**Status of the previous conditions**

- **C1 — CLOSED.** PDR-001:248-254 records the union of the newest 10 entries per user (up to 30 rows) and the FR-15/FR-18 change in 34.3. The decision is carried consistently in decision 3 (75-86), Q1 (123-130), Q2 (163-170), the affected list (291-294) and the consequences (312-315). No contradictory 10-row statement remains.
- **C2 — CLOSED as a product rule.** PDR-001:256-268 decides: admin may open normal result entries of other users, may not open timeout entries, retrieval of a foreign timeout entry is refused without revealing existence, server-side. Q1 (126-128) and Q2 (156-158) point to it. Two follow-ups remain (C9, C10).
- **C3 — CLOSED.** PDR-001:270-274 assigns ownerless M1-M3 entries to the admin user; decision 3 (82-83) and the consequences (314-315) carry it. One wording issue remains (C12).
- **C4 — OPEN, non-blocking for 34.2.** Target 34.5/34.6. C3 removes the existing-orphan part, but the cleanup job still has no `sub` to enumerate owners, and the FR-19/FR-35 semantics are undecided.
- **C5 — OPEN, non-blocking.** Target 34.4/34.5. Q4 (233-238) still asserts silent refresh “until the IdP session ends” as decided, though this depends on the session design and the IdP.
- **C6 — OPEN, non-blocking.** Target 34.4. “No further roles or users” (71-74) vs. service clients (decision 5, 90-93; concept I3, 181-184).
- **C7 — OPEN, non-blocking.** Target 34.4/34.5. Q3 (201-204) still names no test evidence for the telemetry gap.
- **C8 — OPEN, non-blocking.** Target 34.6. The reply-queue precondition from SPECS:255 and NFR-26 (SPECS:193) is still not addressed.

**New conditions**

- **C9 [Medium; blocks 34.5, not 34.2]** Invariant I1 is not reconciled. Concept I1 (concept-authentication.md:175-177) still says every read path enforces `owner = sub` and admin is only a server-side role check. PDR C2 (256-268) declares an exception for admin on normal entries. The PDR names the exception, but the binding invariant is unchanged, so 34.3/34.5 read two normative texts. Update I1 (or add an explicit note) to carve out the admin normal-entry read and keep timeout entries under `owner = sub`. Target: **34.3/34.5**.
- **C10 [Medium; must be handled in 34.3]** The history list cannot express C2. The history DTO is `{id,a,b,operator,result}` (SPECS:100-101) with no status, correlation ID or owner. C2 requires the admin to see timeout rows in the list and to attempt opening them via `GET /api/results/{id}`. Without status and correlation ID on the history row (and owner), the decision is not implementable. The PDR should name these fields as part of the schema change; 34.3 must add them. Target: **34.3/34.5**.
- **C11 [Low; non-blocking]** The affected list is incomplete. PDR-001:285-294 names section 4 only as `GET /api/history` and omits `GET /api/results/{correlationId}` (SPECS:96-99) and FR-30 (SPECS:78), both touched by C2’s 404-without-revealing rule. Target: **34.3**.
- **C12 [Low; non-blocking]** C3 says “Nothing is deleted” (272-274), but per-user retention (Q2, 163-170) plus the cleanup job will delete migrated admin entries beyond the newest 10. The statement holds only for the migration; the PDR should say so. Target: **34.3/34.7**.

**Can 34.3 derive without re-deciding?** Yes for the product decisions C1-C3: the PDR states the outcomes and the affected requirements. PDR-001:306-311 is now accurate for product behaviour. C10 is a spec-completeness gap, not a missing product decision: 34.3 must add the fields, not choose the behaviour anew.

**Checked sources**
- `docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md` at `c6a95f7` (all 365 lines)
- `docs/concept-authentication.md` (section 7-8, worktree)
- `docs/SPECS.md` (FR table, sections 4-5, project root)
- `docs/project-start.md`, `docs/pdr/README.md`, `CHANGELOG.md`
- Backlog task files TASK-34 and TASK-34.2 (human decisions of 2026-12-12), and TASK-34.3 to 34.8 for the C4-C8 targets, read directly from `backlog/tasks/` because this session has no backlog CLI
---

author: validator
created: 2026-12-12 20:42
---
Verdict: PASS

Scope: TASK-34.2 revote (test gate) on branch `M4/task-34-authentication`, worktree `/home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/worktrees/M4/task-34-authentication`, HEAD `c6a95f7eaa354157e04371eb7aa4fa437584bca6` (clean worktree). Previous PASS was at `24abcba`; this revote covers the new commit `c6a95f7`.

Entered by the backlog lane on behalf of the validator lane, which has no backlog CLI in its session.

New-commit verification (`c6a95f7`, `docs(pdr): record the human decisions on admin view and ownership`, trailers `Role: governance`, `Task: 34.2`): touches only `docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md`; trailer matches path scope.

Checked commands (exit status):
- `git -C <worktree> show --name-only --format= c6a95f7` / `git -C <worktree> diff --name-only main...HEAD` (confirmed commit scope and branch scope: 6 changed md files, all within allowed docs/CHANGELOG scope) — exit 0
- `markdownlint --config /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/.markdownlint.yaml CHANGELOG.md docs/concept-authentication.md docs/index.md docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md docs/pdr/README.md docs/uebergabe-m4.md` (cwd: worktree) — exit 0
- Byte EOF check (Python) for all 6 changed markdown files — exit 0; all files end with LF
- Line-length check (Python secondary scan, excluding code blocks and table rows) + authoritative markdownlint MD013 result — markdownlint exit 0; secondary scan logged 3 pre-existing long lines (`CHANGELOG.md:31`, `CHANGELOG.md:70`, `docs/concept-authentication.md:3`) not flagged by configured markdownlint
- Placeholder scan (Python) over 6 changed markdown files — exit 0; hits are template/example/meta context only (`docs/pdr/README.md` template block, `docs/index.md` intentional-placeholder note, pre-existing CHANGELOG example/history lines), no open unresolved placeholders
- Branch/path/role check (Python): per-commit trailer/path validation for all commits `main..HEAD` (13 commits, all `Role: governance`, all paths within governance/allowed scope) — exit 0
- `podman run --rm -v <project-root>:/repo:ro,Z ghcr.io/gitleaks/gitleaks:v8.30.1 git --log-opts=main..c6a95f7 /repo` (valid scan: project-root mount; 13 commits scanned, ~49842 bytes) — exit 0, no leaks
- `podman run --rm -v <worktree>:/repo:ro,Z -w /repo docker.io/lycheeverse/lychee:0.24.2 --no-progress <6 changed md files>` — exit 0 (53 total, 32 unique, 53 OK, 0 errors)

Findings: none.

Logs (complete): `/home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.2-revote2-20261212-213836/` (`markdownlint.log`, `eof-check.log`, `line-length.log`, `placeholders.log`, `scope-and-roles.log`, `gitleaks-podman-main.log`, `lychee.log`).
---

author: paladin
created: 2026-12-12 20:44
---
## Review gate vote — TASK-34.2 (PDR-001)

**Verdict: PASS** (0 blocking, 6 non-blocking findings; every finding targets a follow-up story)

**Scope:** Worktree `worktrees/M4/task-34-authentication`, branch `M4/task-34-authentication`, HEAD `c6a95f7` as stated in the assignment. Read-only gate: no repository change, no git/backlog write, no container change. This session has no shell, so HEAD was not re-verified and the backlog CLI output was not reproduced; the task file was read directly from `backlog/tasks/`.

Entered by the backlog lane on behalf of the paladin lane, which has no backlog CLI in its session.

### Findings

**R1 [Medium, non-blocking] Invariant I1 still contradicts the admin read exception (confirms C9).**
- **What:** PDR-001:256-268 decides that admin may open normal entries of other users; concept-authentication.md:175-177 still requires every read path to enforce `owner = sub`, with admin only as a server-side role check, and foreign IDs to return 404.
- **Problem:** two normative texts give different rules, and the PDR does not restate the non-admin rule (foreign normal entry, 404).
- **Fix:** 34.3/34.5 update I1 with the carve-out (admin normal read; timeout stays `owner = sub`) and state the non-admin rule explicitly.
- **If left:** 34.5 can implement either reading; an implementer could grant admin reads on all entries or deny the decided exception.

**R2 [Medium, non-blocking] The history DTO cannot express C2 (confirms C10).**
- **What:** SPECS.md:100-101 defines `{id,a,b,operator,result}`; C2 needs status, correlation ID and owner per row.
- **Problem:** admin cannot see a timeout row or map a row to `GET /api/results/{id}` without the correlation ID; owner is needed for the per-user query.
- **Fix:** 34.3 adds `status`, `correlationId` and `owner` to the history DTO and to the query.
- **If left:** the decided rule is not implementable and 34.8 cannot test it.

**R3 [Low, non-blocking] "Without revealing its existence" is contradicted by the admin list.**
- **What:** PDR-001:262-264 says admin sees foreign timeout rows but retrieval is refused without revealing existence.
- **Problem:** the list already reveals existence (and operands/operator), so for admin the 404 hides nothing; the response must also not distinguish "unknown ID" from "timeout but forbidden" (same status, body, timing).
- **Fix:** 34.3/34.5 phrase the rule per caller: uniform 404 for non-admin foreign IDs; for admin a 404 on timeout entries with the same error shape as an unknown ID.
- **If left:** an implementation with a distinct error for "forbidden timeout" leaks entry type and state.

**R4 [Medium, non-blocking] The C2 rule depends on mutable state and is undefined for pending entries.**
- **What:** `GET /api/results/{id}` returns 202 while pending (SPECS.md:96-99); C2 distinguishes normal from timeout entries.
- **Problem:** a foreign entry can be pending when admin polls it and become timeout at 4 s; the PDR does not say whether admin may read a pending foreign entry, and a check-then-read race can return a result that has just become a timeout.
- **Fix:** 34.5 defines the authorization as one atomic server-side check on the stored row state and defines pending-entry behaviour (for example admin may read pending normal entries, but the timeout transition wins).
- **If left:** the timeout protection is racy and can be bypassed by fast polling.

**R5 [Low, non-blocking] Read-path authorization must be derived from the token only.**
- **What:** Q1/C1/C2 define visibility by role and owner but not where the filter values come from.
- **Problem:** if `GET /api/history` accepts an owner or user parameter or the admin flag from the client, the per-user rule is bypassable (same class as N2 on the write path).
- **Fix:** 34.3/34.5 require the owner filter from `sub` and the admin aggregate from the validated `roles` claim, never from request input; add a negative test.
- **If left:** a caller could read another user's entries by supplying their ID.

**R6 [Low, non-blocking] Q4 states an unverified behaviour as decided (confirms C5); C3 "nothing is deleted" holds only for the migration (confirms C12).**
- **What:** PDR-001:233-238 asserts silent refresh "until the IdP session ends"; PDR-001:270-274 says nothing is deleted.
- **Problem:** observing the end of the IdP session depends on the IdP and session design; per-user retention will delete migrated admin entries beyond the newest 10.
- **Fix:** 34.4/34.5 rephrase Q4 as intent with a verification condition; 34.3/34.7 qualify C3 as migration-only.
- **If left:** an acceptance criterion asserts behaviour that may not be implementable, and a reader expects migrated rows to be permanent.

**Not re-raised:** C4, C6, C7 and C8 remain valid and assigned to 34.4/34.5/34.6; I agree with their non-blocking classification.

**Could not be checked:** HEAD `c6a95f7` and the backlog CLI rendering (no shell in this session).

### Checked sources
- `docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md` (worktree, all 365 lines)
- `docs/pdr/README.md`
- `CHANGELOG.md`
- `docs/concept-authentication.md` (sections 7-8)
- `docs/SPECS.md` (project root, all 267 lines)
- `docs/project-start.md`, `docs/templates/review.md`
- Backlog task files TASK-34.2 and TASK-34.3 (read directly from `backlog/tasks/`)
---

author: validator
created: 2026-12-12 20:48
---
Verdict: PASS

Scope: TASK-34.2 final test-gate confirmation on branch `M4/task-34-authentication`, worktree `/home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/worktrees/M4/task-34-authentication`, HEAD `686bb26beb3c668e5fdffa2ade930c17953e621a` (clean worktree). Previous PASS was at `c6a95f7`; this confirmation covers new commit `686bb26`.

Entered by the backlog lane on behalf of the validator lane, which has no backlog CLI in its session.

New-commit verification (`686bb26`, `docs(m4): record story 34.2 and refresh the handover`, trailers `Role: governance`, `Task: 34.2`): touches exactly `CHANGELOG.md` and `docs/uebergabe-m4.md`; trailer matches path scope. Content review shows no secrets and no open/unresolved `{{...}}` placeholders introduced.

Checked commands (exit status):
- `git -C <worktree> show --name-only --format= 686bb26` / `git -C <worktree> diff --name-only main...HEAD` (confirmed commit scope and branch scope: 6 changed md files, all within allowed docs/CHANGELOG scope) — exit 0
- `markdownlint --config /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/.markdownlint.yaml CHANGELOG.md docs/concept-authentication.md docs/index.md docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md docs/pdr/README.md docs/uebergabe-m4.md` (cwd: worktree) — exit 0
- Byte EOF check (Python) for all 6 changed markdown files — exit 0; all files end with LF
- Line-length check (Python secondary scan, excluding code blocks and table rows) + authoritative markdownlint MD013 — markdownlint exit 0; secondary scan logged 3 pre-existing long lines (`CHANGELOG.md:31`, `CHANGELOG.md:70`, `docs/concept-authentication.md:3`) not flagged by configured markdownlint
- Placeholder scan (Python) over 6 changed markdown files — exit 0; hits are template/example/meta context only (`docs/pdr/README.md` template block, `docs/index.md` intentional-placeholder note, pre-existing CHANGELOG example/history lines), no open unresolved placeholders
- Branch/path/role check (Python): per-commit trailer/path validation for all commits `main..HEAD` (14 commits, all `Role: governance`, all paths within governance/allowed scope) — exit 0
- `podman run --rm -v <project-root>:/repo:ro,Z ghcr.io/gitleaks/gitleaks:v8.30.1 git --log-opts=main..686bb26 /repo` (valid scan: project-root mount; 14 commits scanned, ~55228 bytes) — exit 0, no leaks
- `podman run --rm -v <worktree>:/repo:ro,Z -w /repo docker.io/lycheeverse/lychee:0.24.2 --no-progress <6 changed md files>` — exit 0 (53 total, 32 unique, 53 OK, 0 errors)

Findings: none.

Logs (complete): `/home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.2-final-20261212-214720/` (`markdownlint.log`, `eof-check.log`, `line-length.log`, `placeholders.log`, `scope-and-roles.log`, `gitleaks-podman-main.log`, `lychee.log`).
---

author: backlog
created: 2026-12-12 20:53
---
Status set to Done by decision of the human on 2026-12-12. All five gates (Test at 686bb26, Judge with AC 1 to 5 checked, Devil Go after re-vote, Review PASS, Documentation in 686bb26) are green. The merge into main is deliberately deferred: the other session owns merges, pushes and the cleanup of branches and worktrees. The work stays on branch M4/task-34-authentication. Open conditions C4 to C12 and review findings R1 to R6 are referred to stories 34.3 to 34.7.
---

author: backlog
created: 2026-12-12 21:17
---
Human decision of 2026-12-12, answering Devil condition C4 in part: per-user retention of the newest 10 entries applies to user1 and user2; the entries of the admin user are kept in full and are not trimmed to 10. The display stays at decision C1 (union of the newest 10 entries per user, up to 30 rows). This decision does not close the rest of C4: how the cleanup job enumerates owners without a sub claim and how FR-19 and FR-35 change for dry-run and confirmation stay open for stories 34.5 and 34.6. Source: Devil gate vote in this task.
---

author: validator
created: 2026-12-12 21:21
---
Verdict: PASS

Scope: TASK-34.2 test-gate confirmation on branch `M4/task-34-authentication`, worktree `/home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/worktrees/M4/task-34-authentication`, HEAD `cec5ef62c12a51ed48f424c18667afb8965bd054` (clean worktree). Previous PASS was at `686bb26`; this confirmation covers new commit `cec5ef6`.

Entered by the backlog lane on behalf of the validator lane, which has no backlog CLI in its session.

New-commit verification (`cec5ef6`, `docs(pdr): record the retention rule for the admin user`, trailers `Role: governance`, `Task: 34.2`): touches only `docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md`; trailer matches path scope.

Checked commands (exit status):
- `git -C <worktree> show --name-only --format= cec5ef6` / `git -C <worktree> diff --name-only main...HEAD` (confirmed commit scope and branch scope: 6 changed md files, all within allowed docs/CHANGELOG scope) — exit 0
- `markdownlint --config /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/.markdownlint.yaml CHANGELOG.md docs/concept-authentication.md docs/index.md docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md docs/pdr/README.md docs/uebergabe-m4.md` (cwd: worktree) — exit 0
- Byte EOF check (Python) for all 6 changed markdown files — exit 0; all files end with LF
- Line-length check (Python secondary scan, excluding code blocks and table rows) + authoritative markdownlint MD013 — markdownlint exit 0; secondary scan logged 3 pre-existing long lines (`CHANGELOG.md:31`, `CHANGELOG.md:70`, `docs/concept-authentication.md:3`) not flagged by configured markdownlint
- Placeholder scan (Python) over 6 changed markdown files — exit 0; hits are template/example/meta context only (`docs/pdr/README.md` template block, `docs/index.md` intentional-placeholder note, pre-existing CHANGELOG example/history lines), no open unresolved placeholders
- Branch/path/role check (Python): per-commit trailer/path validation for all commits `main..HEAD` (15 commits, all `Role: governance`, all paths within governance/allowed scope) — exit 0
- `podman run --rm -v <project-root>:/repo:ro,Z ghcr.io/gitleaks/gitleaks:v8.30.1 git --log-opts=main..cec5ef6 /repo` (valid scan: project-root mount; 15 commits scanned, ~60161 bytes) — exit 0, no leaks
- `podman run --rm -v <worktree>:/repo:ro,Z -w /repo docker.io/lycheeverse/lychee:0.24.2 --no-progress <6 changed md files>` — exit 0 (53 total, 32 unique, 53 OK, 0 errors)

Findings: none.

Logs (complete): `/home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.2-confirm-20261212-222001/` (`markdownlint.log`, `eof-check.log`, `line-length.log`, `placeholders.log`, `scope-and-roles.log`, `gitleaks-podman-main.log`, `lychee.log`).
---
<!-- COMMENTS:END -->
