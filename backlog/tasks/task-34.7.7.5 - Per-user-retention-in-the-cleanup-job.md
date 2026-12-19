---
id: TASK-34.7.7.5
title: Per-user retention in the cleanup job
status: Done
assignee:
  - '@smith'
created_date: '2026-12-13 16:16'
updated_date: '2026-12-14 03:10'
labels: []
dependencies:
  - TASK-34.7.7.1
  - TASK-34.7.3.2
references:
  - docs/fein-konzept-m4-historie-und-tests.md
parent_task_id: TASK-34.7.7
type: feature
ordinal: 116000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 5 of 5 within 34.7.7 (needs only 34.7.7.1 columns/owner plus the admin sub source; can run alongside 34.7.7.4).

Dependencies: TASK-34.7.7.1 (schema and owner column exist). TASK-34.7.3.2 (configured admin sub value provisioned; IdP clients available via 34.7.3.2/34.7.3.1; other lane) as verification source.

Executing role: smith.

Write area: frontend/ (cleanup package only).

Result: per-owner retention with dry-run and apply; verification-before-delete abort (DH section 5) implementing Option A of fine concept section 2 (TASK-48 decision 2026-12-13). Only the one configured admin sub keeps the retention exemption of PDR-001 C4. Retention checks only the configured RETENTION_ADMIN_SUB value with marker (written by bootstrap TASK-34.7.3.2) and never reads the IdP; missing marker or mismatch/invalid value aborts before the first deletion (fail closed). If the admin account is re-created (detected by bootstrap reconcile in TASK-34.7.3.2) retention stands still and deletes nothing until configuration is adjusted; rows of the former admin are then treated as an ordinary owner and capped at newest 10. A second admin sub receives no exemption.

Proof: RET tests in TASK-34.7.10.1 run by prover including the TASK-48 retention cases (re-created admin and second admin sub); evidence recorded in TASK-34.7.10.1.

Verification conditions: VC-H1 (retention verifies configured admin sub before deleting).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Retention keeps newest 10 entries per non-admin owner and keeps all entries of the one configured admin sub (PDR-001 C4) with dry-run and apply modes.
- [x] #2 Retention verifies only the configured RETENTION_ADMIN_SUB value with marker before any delete and never reads the IdP; missing marker or mismatch/invalid value aborts fail closed before the first deletion and no rows are deleted.
- [x] #3 After admin account re-creation (detected by bootstrap reconcile in TASK-34.7.3.2) retention deletes nothing until configuration is adjusted; afterwards former admin rows are capped at newest 10 and a second admin sub receives no exemption (TASK-48 Option A).
<!-- AC:END -->
