---
id: TASK-34.7.3.3
title: Frontend calculation DB role with enforced write scope
status: Done
assignee:
  - '@warden'
created_date: '2026-12-13 18:11'
updated_date: '2026-12-13 23:03'
labels: []
dependencies:
  - TASK-34.7.7.1
modified_files:
  - podman-compose.yml
  - services/db/Containerfile
  - services/db/README.md
  - config/db/init/10-frontend-calculation-role.sql.tpl
  - config/db/README.md
parent_task_id: TASK-34.7.3
type: feature
ordinal: 138000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: after TASK-34.7.7.1 (schema exists) and before/required by TASK-34.7.7.3 (frontend timeout write uses this role).

Dependencies: TASK-34.7.7.1 (CALCULATION schema/columns exist). This task is a named prerequisite for TASK-34.7.7.3.

Executing role: warden.

Write area: config/ only (DB role/provisioning config and stored-procedure DDL/init artifacts; no Java code, no scripts/). No compose change is required if existing config/init and secret mounts already wire the role and procedure into H2 and the frontend container.

Result: provision a dedicated frontend database role for the calculation DB. Mechanism (explicit, DB-enforced where possible): the role is granted EXECUTE on a stored procedure/alias that performs the allowed timeout insert/supersede and is granted no direct INSERT UPDATE DELETE on the CALCULATION table. The procedure enforces no delete, a restricted update field set (only status result error_code resolved_at for a supersede) and that only the row named by the passed correlation_id is written. Owner/correlation-id ownership cannot be proven by the DB session because frontend uses a shared DB identity and passes parameters; owner binding remains an application-layer duty supported by the atomic predicate rule in TASK-34.7.7.4. H2 has no native row-level GRANT; the stored procedure is the enforcement mechanism for the enforceable properties (not an application convention).

Proof: negative evidence that the frontend DB role cannot delete rows and cannot update outside the restricted field set and cannot affect a row other than the one named by the passed correlation_id; role name and config location named (no secret values). Verification conditions: VC-H3 precondition (enforceable DB boundary) and supports S2 residual / F6 residual; ownership check remains application-layer per TASK-34.7.7.4.

Where configured: config/ (compose/env wiring and DB init/provisioning artifacts); credentials from unversioned secret source per I7/NFR-29.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 A dedicated frontend database role exists with credentials provisioned via config/ (unversioned secret source, no secret values in repo) and is the only DB identity used by the frontend timeout/supersede path.
- [x] #2 Mechanism (accepted deviation, option (a), TASK-57): H2 cannot grant EXECUTE on a procedure or column-level rights, so the enforceable boundary is no DELETE right for the frontend role plus triggers that restrict an insert to the timeout-row shape and a supersede to a done/error row becoming timeout with only status, result, error_code and resolved_at changed. The procedure-only rule is not enforceable in H2 and is documented as a deviation.
- [x] #3 Evidence shows the frontend role cannot delete rows and cannot change owner, correlation_id or the operands, that the insert form is restricted, and that a duplicate correlation_id is rejected. Binding the write to the caller's correlation_id and owner is explicitly documented as an application-layer duty supported by the TASK-34.7.7.4 atomic predicate rule.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-13 22:30
---
Warden work on 2026-12-13. Prepared and locally validated the config artifacts, task left open.

Changed files (worktree M4/task-34-authentication, uncommitted):
- config/db/README.md
- config/db/init/10-frontend-calculation-role.sql.tpl
- config/db/verify/frontend-role-negative.sql

Open reasons:
1. Dependency TASK-34.7.7.1 (schema extension) is still To Do: CALCULATION has no owner, status, correlation_id, error_code or resolved_at. The procedure/triggers reference those columns; nothing can be applied to the running stack yet.
2. Content problem F1: H2 2.5.252 has table-level rights only. There is no grantable EXECUTE right (GRANT EXECUTE ON ALIAS is a syntax error; EXECUTE is parsed as a role name), no column-level grant (GRANT UPDATE(col) fails), and an alias runs with the caller's rights (a CALL inserting into a table without rights fails with 'Not enough rights'). The required 'EXECUTE on a procedure only, no direct INSERT/UPDATE/DELETE' mechanism is therefore not implementable in H2. A definer-rights procedure does not exist.
3. The enforceable boundary implemented instead: no DELETE grant, INSERT/UPDATE only, plus BEFORE INSERT/UPDATE/DELETE triggers that restrict the row shape (timeout insert; supersede only from done/error with only status/result/error_code/resolved_at changed; id/a/b/operator/created_at/owner/correlation_id immutable). Owner binding and targeting the row named by the passed correlation_id remain application-layer duties (TASK-34.7.7.4), as the task itself notes for ownership.
4. No compose wiring: the role cannot be created before 34.7.7.1 adds the columns, and a configuration that cannot be validated must not be applied. The existing stack has no DB init/secret mounts for the role; the task's precondition ('no compose change required if ...') is not met.

Evidence (H2 jar 2.5.252 from ~/.m2, mirror of the DH section 2 schema, not the real schema):
- template applied twice: exit 0 both times (idempotent)
- negative checks as FRONTEND_CALC (8 statements, -continueOnError): all 8 rejected, exit 0 for the run; messages: insert status/result/error_code, supersede owner/correlation_id/a/status, no DELETE right
- valid timeout insert: exit 0; valid supersede: exit 0; second supersede: exit 1; backend (sa) insert/update/delete: exit 0
Full command list and results are in config/db/README.md.

Acceptance criteria: #1 open (no actual role/identity wired), #2 open as written (EXECUTE-only mechanism not possible in H2; trigger boundary is narrower), #3 partially evidenced (delete and field-set proven; row targeting not DB-enforceable). A backlog task is needed to redefine the mechanism for H2 or to accept the trigger boundary. Follow-up: after 34.7.7.1, add compose init/secret wiring and switch the frontend identity.
---

author: warden
created: 2026-12-13 22:43
---
Warden re-check on 2026-12-13 after the schema of TASK-34.7.7.1 landed (uncommitted in this worktree) and option (a) was decided.

Verified against the migrated backend schema: backend/src/main/resources/schema.sql plus the constraint DDL of CalculationSchemaMigration.enforceConstraints (NOT NULL columns, unique ux_calculation_correlation_id, owner index). H2 2.5.252 jar from ~/.m2.

Commands and exit status:
- schema.sql: 0; constraints DDL: 0; role file: 0; role file again: 0 (idempotent); seed rows as sa: 0
- as FRONTEND_CALC: SELECT 0; valid timeout insert 0; insert status=done 1; insert non-null result 1; insert error_code=OTHER 1; supersede of done row 0; second supersede 1; owner change 1; correlation_id change 1; status=done 1; operand change 1; DELETE 1 (no right)
- as sa: insert/update/delete 0 (backend unaffected); duplicate correlation_id 1 (unique constraint)

Acceptance criteria:
- #1 OPEN. Role and credential provisioning are in config/db (placeholder from the unversioned secret source, no secret value in the repo), but the frontend still receives the shared H2_USER/password in podman-compose.yml; the dedicated identity is not yet the only one on the timeout path. Compose wiring is outside this round's write area (config/db only).
- #2 OPEN as written. The task text still demands EXECUTE-only with no direct INSERT/UPDATE/DELETE; H2 cannot do that. The accepted deviation (option (a)) is documented in docs/design-per-user-history-and-test-design.md and docs/fein-konzept-m4-historie-und-tests.md, and the enforceable trigger boundary is proven above, but the literal criterion is not fulfilled.
- #3 PARTIAL. Delete and the restricted field set are proven against the real schema; owner/correlation binding is documented as application-layer (TASK-34.7.7.4), but there is no evidence that a row other than the one named by the passed correlation_id cannot be affected, because the DB cannot check the passed parameter under a shared identity.

config/db/README.md was updated with the real-schema evidence (uncommitted). No commit, no push, no merge. Note: backend/ and docs/ are modified in this worktree by another lane; a later change to the schema would invalidate the run.
---

author: warden
created: 2026-12-13 22:51
---
Warden follow-up after TASK-57 (option (a)) and the schema of TASK-34.7.7.1.

AC2/AC3 reworded to the accepted deviation (procedure-only rule not enforceable in H2; docs/design-per-user-history-and-test-design.md and docs/fein-konzept-m4-historie-und-tests.md record it). They stay unchecked for a new reason: in the pinned H2 runtime the triggers cannot be created. H2 compiles trigger source in the server JVM, and the services/db image is a JRE without javac (error: Cannot run program "javac"). The role and grants are created, but the boundary is not, so db-init exits non-zero and db-init-gate keeps the frontend unstarted (fail-closed). Host evidence on the migrated schema is green (no DELETE, field set, insert shape, unique correlation_id, backend unaffected); it ran on a JDK.

AC1: podman-compose config is wired (frontend H2_USER=FRONTEND_CALC, SPRING_DATASOURCE_PASSWORD from required FRONTEND_DB_PASSWORD, db-init + gate). A client with those credentials reads, inserts and supersedes in the running H2; DELETE is denied. Not checked because the frontend service cannot start while the trigger provisioning fails.

Needed next: services/db fix (JDK runtime or a precompiled trigger jar on the server classpath), outside this round's config/db + podman-compose.yml write area.
---

author: warden
created: 2026-12-13 23:03
---
Warden completion after TASK-57 (option (a)) and the precompiled triggers from the smith lane.

Mechanism: services/db/Containerfile builds h2-triggers.jar in a JDK stage and puts it on the H2 server classpath of the JRE runtime. config/db/init registers the three classes with CALL 'fully.qualified.ClassName'. AC2/AC3 wording follows the accepted deviation (documented in docs/design-per-user-history-and-test-design.md and docs/fein-konzept-m4-historie-und-tests.md).

Commands and exit status:
- podman-compose config with FRONTEND_DB_PASSWORD: 0; without it: 1 (required variable, fail-closed)
- podman-compose build h2: 0; up -d --force-recreate h2: 0
- db-init one-off in calc-net: 0, readiness marker written
- as FRONTEND_CALC in the running H2: valid timeout insert 0; invalid insert (status done) 1; valid supersede 0; second supersede 1; owner change 1; correlation_id change 1; DELETE 1
- backend as sa: insert/update/delete 0
- host repeat on the migrated schema: role file twice 0; duplicate correlation_id 1

Changed: podman-compose.yml (frontend H2_USER=FRONTEND_CALC and SPRING_DATASOURCE_PASSWORD from required FRONTEND_DB_PASSWORD; db-init and db-init-gate; db-init-data volume), services/db/Containerfile, services/db/README.md, config/db/init/10-frontend-calculation-role.sql.tpl, config/db/README.md. No commit, no push, no merge.
---
<!-- COMMENTS:END -->
