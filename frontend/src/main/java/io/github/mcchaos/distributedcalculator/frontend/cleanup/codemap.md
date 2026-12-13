# frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/cleanup/

## Responsibility
Manual maintenance job that trims the `calculation` table in H2 to the newest 10 rows. Runs as a CLI (`java -jar frontend.jar cleanup [--apply]`) without a Spring context or web server.

## Design
- `CleanupCli`: utility class with a private constructor; static, testable entry points.
- `run(...)` overloads: one opens a JDBC connection from `H2_URL`/`H2_USER`/`H2_PASSWORD`, one accepts an existing `Connection` so tests can use an in-memory database.
- Dry-run by default; `--apply` requires interactive confirmation (`System.console()` check refuses on non-interactive stdin).
- `deleteExcess` runs in a single transaction with `SELECT ... FOR UPDATE`, serialising concurrent runs so the newest rows always survive.

## Flow
- args → `parseApply` (`--apply` or dry-run) → JDBC connection → `excessIds` (read-only snapshot) → optional confirmation → `deleteExcess` (lock, batch delete, commit) → count printed to stdout.
- Errors go to stderr with exit codes: `0` success/abort, `1` SQL failure, `2` usage or confirmation refusal.

## Integration
- Invoked from `FrontendApplication.main` when the first argument is `cleanup`.
- Talks directly to the H2 database via JDBC; shares the table schema with `HistoryRepository`.
- Tested by `CleanupCliTest` against an in-memory connection.
