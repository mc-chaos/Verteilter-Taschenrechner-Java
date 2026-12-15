# Calculation database roles

This directory provisions the dedicated H2 calculation role of the
frontend (TASK-34.7.3.3). It contains no secret value (invariant I7).

## Files

- `init/10-frontend-calculation-role.sql.tpl` - idempotent role, grants and
  enforcement triggers. `__FRONTEND_DB_PASSWORD__` is replaced at
  provisioning time from the unversioned secret source; the value never
  enters the repository.
- `init/20-cleanup-role.sql.tpl` - idempotent cleanup role with `SELECT`,
  `UPDATE` and `DELETE` for the retention job (TASK-68).
  `__CLEANUP_DB_PASSWORD__` is replaced the same way.
- `verify/frontend-role-negative.sql` - negative checks, run as the
  frontend role. Every statement in it must fail.

## Secret source

The role passwords come from the unversioned operator material (I7,
NFR-29), the same way `secrets/idp/` feeds the IdP. They are not versioned
and not part of any build context. The role names are `FRONTEND_CALC`
(password from `FRONTEND_DB_PASSWORD`) and `CLEANUP_CALC` (password from
`CLEANUP_DB_PASSWORD`).

## Mechanism and its limits

The task asked for `EXECUTE` on a stored procedure only, with no direct
`INSERT`, `UPDATE` or `DELETE` on `calculation`. H2 2.5.252 cannot enforce
that split:

- H2 has table rights only: `SELECT`, `INSERT`, `UPDATE`, `DELETE`. There is
  no grantable `EXECUTE` right (`GRANT EXECUTE ON ALIAS ...` is a syntax
  error; `EXECUTE` is parsed as a role name), so an alias cannot be the
  privileged entry point.
- An H2 alias runs with the rights of the calling session (verified: a
  `CALL` of an alias that inserts into a table the caller may not write
  fails with "Not enough rights"). There is no definer-rights procedure.
- H2 has no column-level grants (`GRANT UPDATE(col) ON ...` is a syntax
  error).

The enforceable boundary is therefore:

| Property | Enforced by |
| --- | --- |
| no delete | no `DELETE` grant; `BEFORE DELETE` trigger as defence in depth |
| no free insert | `BEFORE INSERT` trigger: only a `timeout` row with `result = null`, `error_code = TIMEOUT`, `resolved_at`, `owner` and `correlation_id` set |
| restricted update field set | `BEFORE UPDATE` trigger: only `status`, `result`, `error_code`, `resolved_at` may change; `id`, `a`, `b`, `operator`, `created_at`, `owner` and `correlation_id` are immutable |
| supersede only | `BEFORE UPDATE` trigger: the old status must be `done` or `error`; the new status must be `timeout` |
| only the passed correlation ID | **not DB-enforceable** with a shared frontend identity; see residual |

The triggers act only for the `FRONTEND_CALC` session; the backend (`sa`)
is unaffected.

## Residual (application layer)

H2 cannot bind a privilege to a statement parameter, and the frontend uses
one shared DB identity that passes `correlation_id` and `owner` as
parameters. The DB cannot tell whether the updated row is the one named by
the caller's correlation ID, nor whether the owner matches the token. Both
remain application-layer duties, supported by the atomic predicate rule of
TASK-34.7.7.4. The DB boundary still prevents a compromised frontend from
deleting rows, changing operands or owners, or turning a timeout row back
into another state.

## Application

The init file requires the extended schema of TASK-34.7.7.1 (`owner`,
`status`, `correlation_id`, `error_code`, `resolved_at`). Apply it as the H2
admin after the backend created the schema:

```bash
java -cp /opt/h2/h2.jar org.h2.tools.RunScript \
  -url jdbc:h2:tcp://h2:9092/./data/calculator -user "$H2_USER" -password "$H2_PASSWORD" \
  -script /path/10-frontend-calculation-role.sql
```

The frontend service now receives `H2_USER=FRONTEND_CALC` and
`SPRING_DATASOURCE_PASSWORD` from the required `FRONTEND_DB_PASSWORD`
(unversioned operator environment; compose fails closed without it).
The cleanup job receives `H2_USER=CLEANUP_CALC` and `H2_PASSWORD` from the
required `CLEANUP_DB_PASSWORD`. `db-init` applies both files and
`db-init-gate` holds the frontend and cleanup until the readiness marker
exists.

## Runtime image (container evidence, 2026-12-13)

The H2 runtime image is a JRE and cannot compile trigger source. The trigger
classes are therefore precompiled in `services/db` (`mvn package` ->
`h2-triggers.jar`) and placed on the H2 server classpath by
`services/db/Containerfile`. Registration uses
`CALL 'fully.qualified.ClassName'` (H2 2.5.252: `AS` expects Java source).
Details: `services/db/README.md`.

In the running H2 container (`db-init` one-off job, exit 0, readiness marker
written), a client logging in as `FRONTEND_CALC` with the configured
password produced: valid timeout insert 0, invalid insert 1, valid supersede
0, second supersede 1, owner change 1, correlation_id change 1, DELETE 1
(no right). The trigger classes load in the server JVM from the jar; the
client does not carry them.

## Evidence (2026-12-13, H2 2.5.252)

Run against the migrated backend schema (TASK-34.7.7.1):
`backend/src/main/resources/schema.sql` plus the constraint DDL of
`CalculationSchemaMigration.enforceConstraints` (NOT NULL columns, the
unique constraint `ux_calculation_correlation_id`, the owner index). H2 jar:
`~/.m2/repository/com/h2database/h2/2.5.252/h2-2.5.252.jar`.

| Statement as `FRONTEND_CALC` | Exit | Result |
| --- | --- | --- |
| `SELECT` | 0 | read allowed |
| timeout insert (valid) | 0 | row written |
| insert with `status = done` | 1 | rejected |
| insert with non-null `result` | 1 | rejected |
| insert with `error_code = OTHER` | 1 | rejected |
| supersede of a `done` row | 0 | four fields changed |
| second supersede of the same row | 1 | rejected |
| supersede changing `owner` | 1 | rejected |
| supersede changing `correlation_id` | 1 | rejected |
| supersede setting `status = done` | 1 | rejected |
| supersede changing `a` | 1 | rejected |
| `DELETE` | 1 | no right |
| backend (`sa`) insert/update/delete | 0 | unaffected |
| duplicate `correlation_id` as `sa` | 1 | unique constraint |

Applying the role file twice exits 0 both times (idempotent).
