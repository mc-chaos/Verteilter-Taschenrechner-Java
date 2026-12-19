---
id: TASK-34.7.7.1
title: Schema extension and owner migration
status: Done
assignee:
  - '@smith'
created_date: '2026-12-13 16:15'
updated_date: '2026-12-13 22:38'
labels: []
dependencies:
  - TASK-34.7.3.2
references:
  - docs/fein-konzept-m4-historie-und-tests.md
parent_task_id: TASK-34.7.7
type: feature
ordinal: 112000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 1 of 5 within 34.7.7 (first; every later 34.7.7 subtask writes or reads the new columns).

Dependencies: TASK-34.7.3.2 supplies the configured admin sub value used by the migration (other lane; provisioned there). No other 34.7.7 subtask is a prerequisite.

Executing role: smith.

Write area: backend/ (schema and migration code only).

Result: extend the CALCULATION schema with owner (NOT NULL) and status and correlation_id and error_code and resolved_at with the constraints and backfills of DH section 2; migration is idempotent and consumes the configured admin sub value (VC-H1 migration side). Existing rows without an owner are assigned to the configured admin sub.

Proof: migration integration test MIG-1 to MIG-3 in TASK-34.7.10.1 run by prover; evidence recorded in TASK-34.7.10.1.

Verification conditions: VC-H1 (admin sub source consumed by migration; value provided by 34.7.3.2 and configured by warden).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Schema adds owner and status and correlation_id and error_code and resolved_at with the constraints defined in DH section 2.
- [x] #2 Migration backfills existing rows without an owner to the configured admin sub and is idempotent.
- [x] #3 Migration reads the configured admin sub value supplied by TASK-34.7.3.2 and fails closed when the value is missing or unverifiable.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-13 22:38
---
Implemented in worktree M4/task-34-authentication (no commit, host permission). Changed: backend/src/main/resources/schema.sql, backend/src/main/resources/application.yml, backend/src/main/java/.../migration/{AdminSubSource,CalculationSchemaMigration,SchemaMigrationRunner}.java. Focused H2 checks: migration twice idempotent; owner backfill from configured admin sub with bootstrap marker; deterministic unique UUID correlation IDs; fails closed on missing file/marker/blank sub; NOT NULL owner enforced; duplicate correlation ID rejected; backend sa role can update/delete; warden frontend role triggers compile against the migrated schema (valid timeout insert/supersede 0, invalid insert/owner change/delete 1). mvnw -pl backend -am test: exit 0. MIG-1..MIG-3 proof stays with prover in TASK-34.7.10.1.
---
<!-- COMMENTS:END -->
