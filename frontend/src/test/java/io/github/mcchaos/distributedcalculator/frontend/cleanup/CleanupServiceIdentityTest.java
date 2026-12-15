package io.github.mcchaos.distributedcalculator.frontend.cleanup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import io.github.mcchaos.distributedcalculator.frontend.config.FrontendJwtValidators;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * The cleanup job works only under its own {@code cleanup-job} client.
 * Its service token needs no {@code sub}; user read paths keep rejecting a
 * token without one.
 */
class CleanupServiceIdentityTest {

    private static final String TOKEN_URI = "https://idp:8443/auth/v1/oidc/token";
    private static final String ISSUER = "https://localhost:8443/auth/v1/";
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private MockRestServiceServer server;
    private CleanupServiceIdentity identity;

    private Connection connection;
    private String url;

    @BeforeEach
    void setUp() throws SQLException {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        identity = new CleanupServiceIdentity(
                builder, TOKEN_URI, CleanupServiceIdentity.CLIENT_ID, "cleanup-secret",
                Clock.fixed(NOW, ZoneOffset.UTC));

        url = "jdbc:h2:mem:cleanup-identity-" + System.nanoTime() + ";DB_CLOSE_DELAY=-1";
        connection = DriverManager.getConnection(url, "sa", "");
        try (Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE calculation (
                        id    BIGINT AUTO_INCREMENT PRIMARY KEY,
                        owner VARCHAR(255) NOT NULL
                    )""");
        }
    }

    @AfterEach
    void tearDown() throws SQLException {
        connection.close();
    }

    @Test
    void requestsOwnClientTokenOnceAndCachesIt() {
        String token = jwt("at+jwt", "cleanup-job", NOW.plusSeconds(300).getEpochSecond(), null);
        server.expect(requestTo(TOKEN_URI))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", startsWith("Basic ")))
                .andExpect(content().formDataContains(Map.of("grant_type", "client_credentials")))
                .andRespond(withSuccess(
                        "{\"access_token\":\"" + token + "\",\"token_type\":\"Bearer\"}",
                        MediaType.APPLICATION_JSON));

        CleanupServiceIdentity.ServiceToken first = identity.get();
        CleanupServiceIdentity.ServiceToken second = identity.get();

        assertThat(first.value()).isEqualTo(token);
        assertThat(second).isSameAs(first);
        assertThat(first.isValid(NOW)).isTrue();
        // A second get() must not hit the token endpoint again.
        server.verify();
    }

    @Test
    void rejectsNonBearerTokenType() {
        server.expect(requestTo(TOKEN_URI))
                .andRespond(withSuccess(
                        "{\"access_token\":\"" + jwt("at+jwt", "cleanup-job",
                                NOW.plusSeconds(300).getEpochSecond(), null)
                                + "\",\"token_type\":\"mac\"}",
                        MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> identity.get())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no usable access token");
    }

    @Test
    void rejectsResponseWithoutAccessToken() {
        server.expect(requestTo(TOKEN_URI))
                .andRespond(withSuccess("{\"token_type\":\"Bearer\"}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> identity.get())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no usable access token");
    }

    @Test
    void acceptsServiceTokenWithoutSubject() {
        // A client_credentials token has no sub; the cleanup job does not need one.
        String token = jwt("at+jwt", "cleanup-job", NOW.plusSeconds(300).getEpochSecond(), null);

        CleanupServiceIdentity.ServiceToken serviceToken =
                CleanupServiceIdentity.validate(token, NOW);

        assertThat(serviceToken.isValid(NOW)).isTrue();
        assertThat(serviceToken.expiresAt()).isEqualTo(NOW.plusSeconds(300));
    }

    @Test
    void rejectsIdTokenPresentedAsAccessToken() {
        String token = jwt("JWT", "cleanup-job", NOW.plusSeconds(300).getEpochSecond(), null);

        assertThatThrownBy(() -> CleanupServiceIdentity.validate(token, NOW))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at+jwt");
    }

    @Test
    void rejectsForeignAudience() {
        String token = jwt("at+jwt", "frontend", NOW.plusSeconds(300).getEpochSecond(), null);

        assertThatThrownBy(() -> CleanupServiceIdentity.validate(token, NOW))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("audience");
    }

    @Test
    void rejectsExpiredToken() {
        String token = jwt("at+jwt", "cleanup-job", NOW.minusSeconds(1).getEpochSecond(), null);

        assertThatThrownBy(() -> CleanupServiceIdentity.validate(token, NOW))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("expired");
    }

    @Test
    void protectedPathWithoutTokenDeletesNothing() throws SQLException {
        insertRows(12);

        Result result = runProtected(null);

        assertThat(result.exit()).isEqualTo(2);
        assertThat(result.err()).contains("no valid cleanup-job service token");
        assertThat(count()).isEqualTo(12);
    }

    @Test
    void protectedPathWithExpiredTokenDeletesNothing() throws SQLException {
        insertRows(12);
        CleanupServiceIdentity.ServiceToken expired = new CleanupServiceIdentity.ServiceToken(
                "stale", Instant.now().minusSeconds(60));

        Result result = runProtected(expired);

        assertThat(result.exit()).isEqualTo(2);
        assertThat(count()).isEqualTo(12);
    }

    @Test
    void protectedPathWithValidTokenRunsDryRun() throws SQLException {
        insertRows(12);
        CleanupServiceIdentity.ServiceToken valid = new CleanupServiceIdentity.ServiceToken(
                "service-token", Instant.now().plusSeconds(300));

        Result result = runProtected(valid);

        assertThat(result.exit()).isZero();
        assertThat(result.out()).contains("Dry run: would delete 2 entries");
        assertThat(count()).isEqualTo(12);
    }

    @Test
    void userReadPathStillRejectsTokenWithoutSubject() {
        OAuth2TokenValidator<Jwt> validator = FrontendJwtValidators.withIssuer(ISSUER);
        Jwt userPathJwt = Jwt.withTokenValue("service-token")
                .header("alg", "RS256")
                .header("typ", "at+jwt")
                .issuer(ISSUER)
                .audience(List.of("frontend"))
                .issuedAt(Instant.now().minusSeconds(5))
                .expiresAt(Instant.now().plusSeconds(300))
                .build();

        assertThat(validator.validate(userPathJwt).hasErrors()).isTrue();
    }

    private Result runProtected(CleanupServiceIdentity.ServiceToken token) throws SQLException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int exit = CleanupCli.applyPerOwner(
                false,
                new ByteArrayInputStream(new byte[0]),
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8),
                connection,
                "admin-1",
                token);
        return new Result(exit, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
    }

    private record Result(int exit, String out, String err) {
    }

    private void insertRows(int rows) throws SQLException {
        for (int i = 0; i < rows; i++) {
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO calculation (owner) VALUES ('user-1')")) {
                insert.executeUpdate();
            }
        }
    }

    private int count() throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM calculation")) {
            rows.next();
            return rows.getInt(1);
        }
    }

    private static String jwt(String typ, String audience, long expiresAt, String subject) {
        String header = encode("{\"alg\":\"RS256\",\"typ\":\"" + typ + "\"}");
        String claims = "{\"aud\":\"" + audience + "\",\"exp\":" + expiresAt
                + (subject == null ? "" : ",\"sub\":\"" + subject + "\"") + "}";
        return header + "." + encode(claims) + ".signature";
    }

    private static String encode(String json) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
