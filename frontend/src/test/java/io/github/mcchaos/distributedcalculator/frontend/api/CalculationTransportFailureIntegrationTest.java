package io.github.mcchaos.distributedcalculator.frontend.api;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.github.mcchaos.distributedcalculator.frontend.FrontendApplication;
import io.github.mcchaos.distributedcalculator.frontend.support.ApiAssertions;
import io.github.mcchaos.distributedcalculator.frontend.support.JmsProbe;
import io.github.mcchaos.distributedcalculator.frontend.support.TestHttp;
import jakarta.jms.ConnectionFactory;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        classes = FrontendApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "management.server.port=0",
                "management.health.jms.enabled=false",
                "spring.datasource.url=jdbc:h2:mem:frontend-transport-it;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.sql.init.mode=always",
                "spring.artemis.mode=embedded",
                "spring.artemis.embedded.enabled=true",
                "spring.artemis.embedded.persistent=false",
                "spring.artemis.embedded.queues=calculator.results",
                "spring.artemis.user=",
                "spring.artemis.password=",
                "calculator.reply-timeout=300ms"
        })
class CalculationTransportFailureIntegrationTest {

    private static final int UNREACHABLE_PORT = findClosedPort();

    @DynamicPropertySource
    static void backendProperties(DynamicPropertyRegistry registry) {
        registry.add("calculator.backend.uri",
                () -> "http://" + TestHttp.loopbackHostLiteral() + ":" + UNREACHABLE_PORT);
    }

    @LocalServerPort
    private int serverPort;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private ConnectionFactory connectionFactory;

    private JmsProbe probe;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @BeforeEach
    void setUp() {
        probe = new JmsProbe(connectionFactory);
        probe.purge(CalculationContract.REPLY_QUEUE);
        new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(dataSource);
        jdbcTemplate.update("DELETE FROM calculation");
    }

    @Test
    void unreachableBackendReturnsGeneric503AndLeavesNoPendingOrTimeoutRow() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(TestHttp.uri(serverPort, "/api/calculate"))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(TestHttp.jsonBody("2", "3", "add")))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        ApiAssertions.assertGenericError(response, 503, "SERVICE_UNAVAILABLE");
        assertThat(response.body()).doesNotContain("ConnectException").doesNotContain("Fault");

        Thread.sleep(500);

        Integer rows = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM calculation", Integer.class);
        assertThat(rows).as("no timeout row for a transport failure").isZero();
        assertThat(probe.receive(CalculationContract.REPLY_QUEUE))
                .as("no reply message for a transport failure")
                .isNull();
    }

    private static int findClosedPort() {
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            return socket.getLocalPort();
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }
}
