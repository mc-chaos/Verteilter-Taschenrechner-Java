package io.github.mcchaos.distributedcalculator.frontend;

import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        classes = FrontendApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"management.server.port=0"})
class ActuatorHealthTest {

    private static final String LOOPBACK_HOST = InetAddress.getLoopbackAddress().getHostAddress();

    @LocalServerPort
    private int serverPort;

    @LocalManagementPort
    private int managementPort;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private HttpResponse<String> get(int port, String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://" + LOOPBACK_HOST + ":" + port + path))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void managementPortDiffersFromApplicationPort() {
        assertThat(managementPort).isNotZero().isNotEqualTo(serverPort);
    }

    @Test
    void healthOnManagementPortReturnsStatusOnlyUp() throws Exception {
        HttpResponse<String> response = get(managementPort, "/actuator/health");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .contains("\"status\":\"UP\"")
                .doesNotContain("\"details\"")
                .doesNotContain("\"components\"");
    }

    @Test
    void infoIsNotExposedOnManagementPort() throws Exception {
        HttpResponse<String> response = get(managementPort, "/actuator/info");

        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void actuatorIsNotExposedOnApplicationPort() throws Exception {
        HttpResponse<String> response = get(serverPort, "/actuator/health");

        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void noHandwrittenHealthEndpointOnApplicationPort() throws Exception {
        HttpResponse<String> response = get(serverPort, "/health");

        assertThat(response.statusCode()).isEqualTo(404);
    }
}
