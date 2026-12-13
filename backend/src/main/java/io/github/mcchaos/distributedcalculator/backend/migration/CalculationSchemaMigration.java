package io.github.mcchaos.distributedcalculator.backend.migration;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Extends an existing {@code calculation} table to the per-user schema of DH
 * section 2 and migrates ownerless M1-M3 rows (FR-45).
 *
 * <p>The migration is idempotent: every step only touches rows that still
 * carry nulls and every DDL statement is guarded ({@code IF NOT EXISTS} or a
 * repeated {@code SET}/{@code DROP} that is a no-op). A second run changes
 * nothing. No row is deleted or hidden.</p>
 */
public final class CalculationSchemaMigration {

    /** Fixed namespace of the deterministic legacy correlation IDs (DH 2.4). */
    static final String LEGACY_CORRELATION_NAMESPACE = "m1-m3-migration:";

    private final JdbcTemplate jdbc;
    private final AdminSubSource adminSubSource;

    public CalculationSchemaMigration(JdbcTemplate jdbc, AdminSubSource adminSubSource) {
        this.jdbc = jdbc;
        this.adminSubSource = adminSubSource;
    }

    public void migrate() {
        addColumns();
        backfillOwner();
        backfillResolvedState();
        backfillCorrelationIds();
        verifyComplete();
        enforceConstraints();
    }

    /** Step 1: add the columns as nullable when they are absent. */
    private void addColumns() {
        jdbc.execute("ALTER TABLE calculation ADD COLUMN IF NOT EXISTS owner VARCHAR(255)");
        jdbc.execute("ALTER TABLE calculation ADD COLUMN IF NOT EXISTS status VARCHAR(255)");
        jdbc.execute("ALTER TABLE calculation ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(255)");
        jdbc.execute("ALTER TABLE calculation ADD COLUMN IF NOT EXISTS error_code VARCHAR(255)");
        jdbc.execute("ALTER TABLE calculation ADD COLUMN IF NOT EXISTS resolved_at TIMESTAMP");
    }

    /**
     * Step 2a: ownerless rows belong to the admin user. The admin {@code sub}
     * is only read when such a row exists, so an idempotent re-run needs no
     * bootstrap file.
     */
    private void backfillOwner() {
        Long ownerless = jdbc.queryForObject(
                "SELECT COUNT(*) FROM calculation WHERE owner IS NULL", Long.class);
        if (ownerless != null && ownerless > 0) {
            String adminSub = adminSubSource.resolve();
            jdbc.update("UPDATE calculation SET owner = ? WHERE owner IS NULL", adminSub);
        }
    }

    /**
     * Step 2b: legacy rows were stored only after a successful evaluation, so
     * they are {@code done}; their resolution time is their creation time.
     */
    private void backfillResolvedState() {
        jdbc.update("UPDATE calculation SET status = 'done' WHERE status IS NULL");
        jdbc.update("UPDATE calculation SET resolved_at = created_at WHERE resolved_at IS NULL");
    }

    /**
     * Step 2c: one deterministic UUID per legacy row, derived from its id so a
     * repeated run produces the same value.
     */
    private void backfillCorrelationIds() {
        List<Long> ids = jdbc.queryForList(
                "SELECT id FROM calculation WHERE correlation_id IS NULL ORDER BY id", Long.class);
        for (Long id : ids) {
            jdbc.update("UPDATE calculation SET correlation_id = ? WHERE id = ?",
                    legacyCorrelationId(id), id);
        }
    }

    static String legacyCorrelationId(long id) {
        String name = LEGACY_CORRELATION_NAMESPACE + id;
        return UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)).toString();
    }

    /** Step 3: never serve a row that violates FR-44. */
    private void verifyComplete() {
        Long incomplete = jdbc.queryForObject(
                "SELECT COUNT(*) FROM calculation WHERE owner IS NULL OR status IS NULL"
                        + " OR correlation_id IS NULL OR resolved_at IS NULL",
                Long.class);
        if (incomplete != null && incomplete > 0) {
            throw new IllegalStateException("calculation migration left " + incomplete
                    + " incomplete rows; refusing to start");
        }
    }

    /** Step 4: final constraints, uniqueness and the per-owner index. */
    private void enforceConstraints() {
        jdbc.execute("ALTER TABLE calculation ALTER COLUMN owner SET NOT NULL");
        jdbc.execute("ALTER TABLE calculation ALTER COLUMN status SET NOT NULL");
        jdbc.execute("ALTER TABLE calculation ALTER COLUMN correlation_id SET NOT NULL");
        jdbc.execute("ALTER TABLE calculation ALTER COLUMN resolved_at SET NOT NULL");
        jdbc.execute("ALTER TABLE calculation ALTER COLUMN result DROP NOT NULL");
        jdbc.execute("ALTER TABLE calculation ADD CONSTRAINT IF NOT EXISTS"
                + " ux_calculation_correlation_id UNIQUE (correlation_id)");
        jdbc.execute("CREATE INDEX IF NOT EXISTS idx_calculation_owner_id_desc"
                + " ON calculation (owner, id DESC)");
    }
}
