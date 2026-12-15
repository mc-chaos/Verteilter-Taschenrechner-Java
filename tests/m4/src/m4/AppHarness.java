package m4;

import io.github.mcchaos.distributedcalculator.frontend.FrontendApplication;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;

/** Boots the frontend service against an in-memory H2 database. */
final class AppHarness implements AutoCloseable {

    static final String DB_URL = "jdbc:h2:mem:m4app;DB_CLOSE_DELAY=-1";
    static final String DB_USER = "sa";

    private final ConfigurableApplicationContext context;
    private final int port;

    AppHarness(TestJwt jwt) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("server.port", "0");
        properties.put("spring.datasource.url", DB_URL);
        properties.put("spring.datasource.username", DB_USER);
        properties.put("spring.datasource.driver-class-name", "org.h2.Driver");
        properties.put("management.health.jms.enabled", "false");
        properties.put("management.tracing.enabled", "false");
        properties.put("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", jwt.jwksUri());
        properties.put("spring.security.oauth2.resourceserver.jwt.issuer-uri", TestJwt.ISSUER);

        SpringApplication application = new SpringApplication(FrontendApplication.class);
        application.setWebApplicationType(WebApplicationType.SERVLET);
        application.setDefaultProperties(properties);
        String[] args = properties.entrySet().stream()
                .map(entry -> "--" + entry.getKey() + "=" + entry.getValue())
                .toArray(String[]::new);
        context = application.run(args);
        port = context.getEnvironment().getProperty("local.server.port", Integer.class);
    }

    int port() {
        return port;
    }

    ConfigurableApplicationContext context() {
        return context;
    }

    String baseUrl() {
        return "http://localhost:" + port;
    }

    Connection connection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, "");
    }

    @Override
    public void close() {
        context.close();
    }
}
