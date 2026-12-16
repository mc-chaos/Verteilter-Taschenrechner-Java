package io.github.mcchaos.distributedcalculator.frontend.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import io.github.mcchaos.distributedcalculator.frontend.session.BffSession;
import io.github.mcchaos.distributedcalculator.frontend.session.BffSessionService;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoderFactory;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.util.MultiValueMap;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.filter.DelegatingFilterProxy;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

/**
 * The OIDC login checks the id token issuer itself (M3): the client
 * registration has no discovery provider details, so Spring's own validator
 * does not check {@code iss}.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:frontend-oidc-login;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "management.health.jms.enabled=false",
        "management.tracing.enabled=false",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks",
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://localhost:8443/auth/v1/",
        // No userinfo call: the id token carries the subject.
        "spring.security.oauth2.client.provider.rauthy.user-info-uri="
})
class OidcLoginIssuerTest {

    private static final String ID_TOKEN = "id-" + "token-value";
    private static final String ACCESS_TYPE = "at+jwt";
    private static final String ACCESS_ISSUER = "https://localhost:8443/auth/v1/";
    private static final KeyPair SIGNING_KEY = rsaKeyPair();
    private static final String ACCESS_JWT = signedAccessToken(List.of("frontend"));

    @Autowired
    private WebApplicationContext context;

    @org.springframework.beans.factory.annotation.Value("${calculator.idp.issuer-uri}")
    private String configuredIssuer;

    @MockitoBean
    private JwtDecoderFactory<ClientRegistration> idTokenDecoderFactory;

    /** The bearer decoder of the application; the access token of the login is decoded with it. */
    @TestBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> tokenResponseClient;

    private final JwtDecoder idTokenDecoder = mock(JwtDecoder.class);

    private MockMvc mockMvc;
    private String idTokenIssuer;
    private String nonce;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(new DelegatingFilterProxy("springSecurityFilterChain", context))
                .build();
        idTokenIssuer = configuredIssuer;
        nonce = null;
        Instant now = Instant.now();

        when(idTokenDecoderFactory.createDecoder(any())).thenReturn(idTokenDecoder);
        when(idTokenDecoder.decode(anyString()))
                .thenAnswer(invocation -> idToken(idTokenIssuer, nonce, now));
        when(tokenResponseClient.getTokenResponse(any())).thenReturn(
                OAuth2AccessTokenResponse.withToken(ACCESS_JWT)
                        .tokenType(OAuth2AccessToken.TokenType.BEARER)
                        .expiresIn(300)
                        .refreshToken("refresh-token")
                        .additionalParameters(Map.of("id_token", ID_TOKEN))
                        .build());
    }

    @Test
    void idTokenWithAnotherIssuerIsRejected() throws Exception {
        idTokenIssuer = "https://evil.example/auth/v1/";
        Login login = startLogin();

        MvcResult result = mockMvc.perform(get("/login/oauth2/code/rauthy")
                        .param("code", "code-1")
                        .param("state", login.state())
                        .session(login.session()))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        assertThat(result.getResponse().getRedirectedUrl()).contains("error");
        assertThat(login.session().getAttribute(BffSessionService.SESSION_ATTRIBUTE)).isNull();
    }

    @Test
    void idTokenWithConfiguredIssuerStartsTheBffSession() throws Exception {
        Login login = startLogin();

        mockMvc.perform(get("/login/oauth2/code/rauthy")
                        .param("code", "code-1")
                        .param("state", login.state())
                        .session(login.session()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/"));

        BffSession bffSession = (BffSession)
                login.session().getAttribute(BffSessionService.SESSION_ATTRIBUTE);
        assertThat(bffSession).isNotNull();
        assertThat(bffSession.subject()).isEqualTo("user-1");
        assertThat(bffSession.roles()).contains("ROLE_USER");
    }

    @Test
    void successfulLoginRotatesTheHttpSessionId() throws Exception {
        // Session fixation protection: the session that carried the
        // authorization request must not survive the login under the same id.
        Login login = startLogin();
        String before = login.session().getId();

        mockMvc.perform(get("/login/oauth2/code/rauthy")
                        .param("code", "code-1")
                        .param("state", login.state())
                        .session(login.session())
                        .with(request -> {
                            // A browser presents the id it was given. MockMvc's
                            // .session() only installs the object, so without a
                            // valid requested id Spring's fixation strategy
                            // does nothing (isRequestedSessionIdValid false).
                            request.setRequestedSessionId(before);
                            request.setRequestedSessionIdValid(true);
                            return request;
                        }))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/"));

        assertThat(login.session().getId())
                .as("login must issue a new session id (changeSessionId)")
                .isNotEqualTo(before);
        assertThat(login.session().getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .as("the BFF session must live in the rotated session")
                .isNotNull();
    }

    /** Starts the authorization request and returns the session, state and nonce it stored. */
    private Login startLogin() throws Exception {
        MvcResult result = mockMvc.perform(get("/oauth2/authorization/rauthy"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        MultiValueMap<String, String> query = UriComponentsBuilder
                .fromUriString(result.getResponse().getRedirectedUrl())
                .build()
                .getQueryParams();
        nonce = query.getFirst("nonce");
        return new Login(session, UriUtils.decode(query.getFirst("state"), StandardCharsets.UTF_8));
    }

    private static Jwt idToken(String issuer, String nonce, Instant now) {
        Jwt.Builder builder = Jwt.withTokenValue(ID_TOKEN)
                .header("alg", "none")
                .issuer(issuer)
                .subject("user-1")
                .audience(List.of("frontend"))
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300));
        if (nonce != null) {
            builder.claim("nonce", nonce);
        }
        return builder.build();
    }

    @Test
    void accessTokenWithoutTheFrontendAudienceIsRejectedByTheRealValidators() {
        assertThatThrownBy(() -> jwtDecoder.decode(signedAccessToken(List.of("backend"))))
                .isInstanceOf(JwtException.class);
    }

    /** The production decoder wiring over a locally generated key: real validators, no IdP. */
    static JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withPublicKey((RSAPublicKey) SIGNING_KEY.getPublic()).build();
        decoder.setJwtValidator(FrontendJwtValidators.withIssuer(ACCESS_ISSUER));
        return decoder;
    }

    private static KeyPair rsaKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException(error);
        }
    }

    /** A real RS256 access token signed with the test key. */
    private static String signedAccessToken(List<String> audience) {
        Instant now = Instant.now();
        try {
            SignedJWT jwt = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.RS256)
                            .type(new JOSEObjectType(ACCESS_TYPE)).build(),
                    new JWTClaimsSet.Builder()
                            .issuer(ACCESS_ISSUER)
                            .subject("user-1")
                            .audience(audience)
                            .claim("roles", List.of("user"))
                            .issueTime(Date.from(now))
                            .expirationTime(Date.from(now.plusSeconds(3600)))
                            .build());
            jwt.sign(new RSASSASigner(SIGNING_KEY.getPrivate()));
            return jwt.serialize();
        } catch (JOSEException error) {
            throw new IllegalStateException(error);
        }
    }

    private record Login(MockHttpSession session, String state) {
    }
}
