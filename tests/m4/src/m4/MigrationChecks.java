package m4;

import io.github.mcchaos.distributedcalculator.backend.calculation.CalculationRepository;
import io.github.mcchaos.distributedcalculator.backend.calculation.CalculationService;
import io.github.mcchaos.distributedcalculator.backend.migration.AdminSubSource;
import io.github.mcchaos.distributedcalculator.backend.migration.CalculationSchemaMigration;
import io.github.mcchaos.distributedcalculator.frontend.history.HistoryRepository;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** MIG-1 to MIG-4: schema migration, backfill, idempotence and new writes. */
final class MigrationChecks {

    static final String ADMIN_SUB = "admin-sub-1";

    private MigrationChecks() {
    }

    static void run(Checks c) throws Exception {
        String url = "jdbc:h2:mem:m4mig;DB_CLOSE_DELAY=-1";
        DriverManagerDataSource dataSource = new DriverManagerDataSource(url, "sa", "");
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);

        jdbc.execute("""
                CREATE TABLE calculation (
                    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
                    a          VARCHAR(255) NOT NULL,
                    b          VARCHAR(255) NOT NULL,
                    operator   VARCHAR(8)   NOT NULL,
                    result     VARCHAR(255) NOT NULL,
                    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
                )""");
        jdbc.update("INSERT INTO calculation (a,b,operator,result) VALUES ('1','2','+','3')");
        jdbc.update("INSERT INTO calculation (a,b,operator,result) VALUES ('5','3','-','2')");
        jdbc.update("INSERT INTO calculation (a,b,operator,result) VALUES ('2','4','*','8')");

        Path adminFile = Files.createTempFile("m4-admin-sub", ".properties");
        Files.writeString(adminFile, "marker=idp-bootstrap\nretention.admin.sub=" + ADMIN_SUB + "\n",
                StandardCharsets.UTF_8);

        CalculationSchemaMigration migration =
                new CalculationSchemaMigration(jdbc, new AdminSubSource(adminFile));
        migration.migrate();

        // MIG-1: ownerless legacy rows get the configured admin sub, done
        // status and a unique UUID-shaped correlation id.
        List<String> owners = jdbc.queryForList("SELECT owner FROM calculation", String.class);
        c.check("MIG-1", "every migrated row has the configured admin sub as owner",
                owners.stream().allMatch(ADMIN_SUB::equals), owners.toString());
        List<String> statuses = jdbc.queryForList("SELECT status FROM calculation", String.class);
        c.check("MIG-1b", "every migrated row is done",
                statuses.stream().allMatch("done"::equals), statuses.toString());
        List<String> correlations =
                jdbc.queryForList("SELECT correlation_id FROM calculation", String.class);
        boolean uuidShaped = correlations.stream().allMatch(MigrationChecks::isUuid);
        c.check("MIG-1c", "every migrated row has a UUID-shaped correlation id", uuidShaped,
                correlations.toString());
        c.check("MIG-1d", "the correlation ids are unique",
                correlations.size() == (int) correlations.stream().distinct().count(),
                correlations.toString());
        c.check("MIG-1f", "resolved_at is filled from created_at",
                jdbc.queryForObject("SELECT COUNT(*) FROM calculation WHERE resolved_at IS NULL",
                        Long.class) == 0L, "null resolved_at rows");

        // MIG-2: no row is deleted or hidden.
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM calculation", Long.class);
        c.equal("MIG-2", "the migration keeps every row", 3L, count);
        List<Long> ids = jdbc.queryForList("SELECT id FROM calculation ORDER BY id", Long.class);
        c.equal("MIG-2b", "the row ids are unchanged", List.of(1L, 2L, 3L), ids);

        HistoryRepository history = new HistoryRepository(jdbc);
        List<?> adminUnion = history.findHistory(ADMIN_SUB, true);
        c.equal("MIG-2c", "admin sees the migrated rows in the union", 3, adminUnion.size());
        boolean adminOpens = true;
        boolean userBlocked = true;
        for (String correlation : correlations) {
            Optional<HistoryRepository.StoredResult> opened =
                    history.findReadable(correlation, ADMIN_SUB, true, Instant.now());
            adminOpens &= opened.isPresent();
            userBlocked &= history.findReadable(correlation, "user-sub", false, Instant.now()).isEmpty();
        }
        c.check("MIG-2d", "admin opens each migrated row", adminOpens, correlations.toString());
        c.check("MIG-2e", "regular users get the uniform 404 for migrated rows", userBlocked,
                correlations.toString());

        // MIG-3: idempotence and NOT NULL afterwards.
        List<String> before = dump(jdbc);
        migration.migrate();
        c.equal("MIG-3", "a second migration changes nothing", before, dump(jdbc));
        boolean rejected = false;
        try {
            jdbc.update("INSERT INTO calculation (a,b,operator,result,status,correlation_id,resolved_at)"
                    + " VALUES ('1','1','+','2','done','no-owner',CURRENT_TIMESTAMP)");
        } catch (RuntimeException expected) {
            rejected = true;
        }
        c.check("MIG-3b", "an insert without owner fails after the migration", rejected,
                "owner NOT NULL");

        // MIG-4: new writes after migration carry owner, status and id.
        CalculationRepository repository = new CalculationRepository(jdbc);
        CalculationService.Evaluation evaluation =
                new CalculationService.Evaluation(BigInteger.ONE, BigInteger.TWO, "+", "3");
        repository.saveDone(evaluation, "owner-x", "corr-done");
        repository.saveError("1", "0", "/", "owner-x", "corr-error", "DIVISION_BY_ZERO");
        c.check("MIG-4", "a done write stores owner, status and correlation id",
                rowMatches(jdbc, "corr-done", "owner-x", "done", "3", null), "corr-done");
        c.check("MIG-4b", "an error write stores a null result and the generic code",
                rowMatches(jdbc, "corr-error", "owner-x", "error", null, "DIVISION_BY_ZERO"),
                "corr-error");
    }

    private static boolean rowMatches(JdbcTemplate jdbc, String correlation, String owner,
                                      String status, String result, String errorCode) {
        return jdbc.query("SELECT owner, status, result, error_code FROM calculation"
                        + " WHERE correlation_id = ?",
                (ResultSet rows) -> {
                    if (!rows.next()) {
                        return false;
                    }
                    return owner.equals(rows.getString("owner"))
                            && status.equals(rows.getString("status"))
                            && java.util.Objects.equals(result, rows.getString("result"))
                            && java.util.Objects.equals(errorCode, rows.getString("error_code"));
                }, correlation);
    }

    private static boolean isUuid(String value) {
        try {
            UUID.fromString(value);
            return true;
        } catch (RuntimeException error) {
            return false;
        }
    }

    private static List<String> dump(JdbcTemplate jdbc) {
        return jdbc.query("SELECT id, owner, status, correlation_id, result, error_code,"
                        + " resolved_at FROM calculation ORDER BY id",
                (ResultSet rows) -> {
                    List<String> lines = new ArrayList<>();
                    while (rows.next()) {
                        lines.add(rows.getLong(1) + "|" + rows.getString(2) + "|"
                                + rows.getString(3) + "|" + rows.getString(4) + "|"
                                + rows.getString(5) + "|" + rows.getString(6) + "|"
                                + rows.getTimestamp(7));
                    }
                    return lines;
                });
    }
}
