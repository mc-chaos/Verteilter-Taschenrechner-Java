package io.github.mcchaos.distributedcalculator.backend.migration;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Runs the calculation schema migration once at backend startup, after the
 * schema initialisation.
 *
 * <p>The admin {@code sub} file is written by the IdP bootstrap job and
 * mounted read-only from the bootstrap volume. Its path is configurable so a
 * test can point at its own file.</p>
 */
@Component
public class SchemaMigrationRunner implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;
    private final Path adminSubFile;

    public SchemaMigrationRunner(JdbcTemplate jdbcTemplate,
            @Value("${calculator.migration.admin-sub-file:"
                    + "/run/bootstrap/retention-admin-sub.properties}") String adminSubFile) {
        this.jdbcTemplate = jdbcTemplate;
        this.adminSubFile = Path.of(adminSubFile);
    }

    @Override
    public void run(ApplicationArguments args) {
        new CalculationSchemaMigration(jdbcTemplate, new AdminSubSource(adminSubFile)).migrate();
    }
}
