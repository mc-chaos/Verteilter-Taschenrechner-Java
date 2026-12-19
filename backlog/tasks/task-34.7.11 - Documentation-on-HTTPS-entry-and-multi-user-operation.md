---
id: TASK-34.7.11
title: Documentation on HTTPS entry and multi-user operation
status: Done
assignee:
  - '@governance'
created_date: '2026-12-12 21:10'
updated_date: '2026-12-14 14:48'
labels: []
milestone: m-4
dependencies: []
modified_files:
  - README.md
  - CHANGELOG.md
  - docs/SPECS.md
  - docs/PROJECT.md
  - docs/security.md
parent_task_id: TASK-34.7
type: docs
ordinal: 63000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Scope: update `README.md` and the M4 documents under `docs/` for the HTTPS entry point on port 8443 and for multi-user operation with three users and two roles; add an Unreleased entry for M4 to `CHANGELOG.md`.

Out of scope: code and configuration changes; the demo script belongs to TASK-34.7.1 and the test READMEs belong to TASK-34.7.10.

Order: last in the M4 chain (after implementation tasks whose behaviour is documented).

Dependencies: TASK-34.7.1 TASK-34.7.2 TASK-34.7.3 TASK-34.7.4 TASK-34.7.5 TASK-34.7.6 TASK-34.7.7 TASK-34.7.8 TASK-34.7.9 TASK-34.7.10 (documentation reflects implemented behaviour and evidence).

Executing role: governance.

Write area: README.md CHANGELOG.md docs/ (no code/config changes).

Proof: AC1-AC3 satisfied by review of the updated docs; links/rendering checked; CHANGELOG entry present under Unreleased. Evidence: diff/review note recorded in the task.

Additional required content (routed by design documents): record the interpretation of FR-40 for the static WebUI and the actuator exception in the specification, as routed in the design documents (FR-40 scope for static assets/WebUI entry and the actuator handling/exception documented in SPECS/M4 docs).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 README and the M4 documents describe the HTTPS entry point on port 8443 and multi-user operation with two roles and three users.
- [x] #2 The admin view is described by reference to the valid decision in PDR-001 and not by a fixed row count.
- [x] #3 CHANGELOG.md holds an Unreleased entry for M4.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 21:17
---
Human decision of 2026-12-12 on retention (Devil condition C4 of story 34.2): the documentation must describe retention (admin entries kept in full, user1 and user2 keep their newest 10) separately from the display rule C1. Full text in TASK-34.2.
---

author: chronicler
created: 2026-12-14 14:47
---
Documentation done by chronicler (2026-12-14, worktree M4/task-34-authentication, no commit/push/merge): README.md describes the HTTPS entry point https://localhost:8443 (nginx TLS termination, step-ca leaf certificates, renewal reload), login on the Rauthy IdP page behind nginx (only required OIDC paths exposed, PKCE, RP-initiated logout), three users admin/user1/user2 in roles admin/user, per-user history (owner from token sub, uniform 404, admin open rule done/error vs timeout), authenticated OTLP entry, compose start via scripts/compose-up.sh and the operator environment by variable names only (.operator-env loaded, never read for values; config/operator-env/README.md). AC2: the admin view is described by reference to PDR-001 without a fixed total row count in README.md, docs/SPECS.md and docs/PROJECT.md; retention is described separately (newest 10 kept for user1/user2, admin entries in full). FR-40 interpretation recorded in docs/SPECS.md (FR-40 table row, new subsection in section 4, section 10 bullet, change-history row): static WebUI shell unauthenticated (no data), actuator exception status-only health on internal management ports, info not exposed, hand-written /health controllers replaced by indicators; implementation verified in the three application.yml files and HealthIndicator classes. AC3: CHANGELOG.md Unreleased Added entry for M4 (story 34.7) plus corrected actuator entry. docs/PROJECT.md and docs/security.md aligned (security: operator-env/secrets handling, names only). Checks: grep for {{ in the five changed files EXIT:1 (no matches); link/anchor check over the five files EXIT:0 (no broken links); scripts/normalize-markdown.sh on the five files EXIT:0 (0 lines adjusted); git diff --stat EXIT:0. Status deliberately remains In Progress: TASK-34.7.10.4 is still In Progress (container TASK-34.7.10 stays open, see its comment); TASK-34.7.9 was closed (all subtasks Done). Pre-existing dirty files in the worktree (frontend OtlpToken*.java, config/.warden-tmp/, tests/security/) were not touched. Note for the owning lane: scripts/demo.sh (TASK-34.7.1 scope) shows no login/session handling, so its authenticated use should be re-checked there.
---
<!-- COMMENTS:END -->
