# frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/history/

## Responsibility
Read-only persistence access to the stored calculations in H2.

## Design
- `HistoryRepository`: Spring `@Repository` wrapping a `JdbcTemplate` (Spring Data JDBC autoconfiguration).
- Single query method `findLastTen()` mapping rows to `ApiModels.HistoryEntry` with a lambda `RowMapper`.
- Ordered by `id DESC LIMIT 10`, so the API always returns the newest entries.

## Flow
`JdbcTemplate` → SQL `SELECT id, a, b, operator, result FROM calculation ORDER BY id DESC LIMIT 10` → `List<HistoryEntry>`.

## Integration
- Consumed by `CalculationController.history()` (`GET /api/history`).
- Reads the same `calculation` table that `CleanupCli` trims.
- Depends on the configured H2 datasource and the `HistoryEntry` DTO in `api`.
