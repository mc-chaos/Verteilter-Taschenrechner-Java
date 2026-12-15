package io.github.mcchaos.distributedcalculator.frontend.config;

import io.github.mcchaos.distributedcalculator.frontend.session.BffLoginSuccessHandler;
import io.github.mcchaos.distributedcalculator.frontend.session.BffSessionFilter;
import io.github.mcchaos.distributedcalculator.frontend.session.BffSessionService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

/**
 * Frontend security: the browser path is the BFF session (Authorization Code
 * + PKCE with HttpOnly cookie and CSRF), the non-browser path is the bearer
 * resource server.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    static final String REGISTRATION_ID = "rauthy";

    /**
     * One repository for the whole OAuth2 login: the filter saves the
     * authorized client here and the success handler loads it from the same
     * source. Without the bean Spring Security 7 gives the login filter an
     * in-memory repository and the handler a separate session repository,
     * so the handler cannot find the client the filter saved.
     */
    @Bean
    OAuth2AuthorizedClientRepository authorizedClientRepository() {
        return new HttpSessionOAuth2AuthorizedClientRepository();
    }

    @Bean
    SecurityFilterChain frontendSecurityFilterChain(
            HttpSecurity http,
            BffSessionService bffSessionService,
            JwtAuthenticationConverter jwtAuthenticationConverter,
            JwtDecoder jwtDecoder,
            OAuth2AuthorizedClientRepository authorizedClients,
            ObjectProvider<ClientRegistrationRepository> clientRegistrations,
            @Value("${calculator.idp.issuer-uri}") String idpIssuer) throws Exception {
        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/health", "/error", "/api/csrf",
                                "/login/**", "/oauth2/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt ->
                        jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(new HttpSessionCsrfTokenRepository())
                        // Bearer requests carry no ambient cookie credential.
                        .ignoringRequestMatchers(new BearerTokenRequestMatcher()))
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .exceptionHandling(exceptions -> exceptions
                        .defaultAuthenticationEntryPointFor(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                                PathPatternRequestMatcher.withDefaults().matcher("/api/**")))
                // The logout is the CSRF-protected POST in SessionController.
                .logout(logout -> logout.disable())
                .addFilterAfter(new BffSessionFilter(bffSessionService),
                        SecurityContextHolderFilter.class);

        ClientRegistrationRepository registrations = clientRegistrations.getIfAvailable();
        if (registrations != null) {
            DefaultOAuth2AuthorizationRequestResolver resolver =
                    new DefaultOAuth2AuthorizationRequestResolver(
                            registrations, "/oauth2/authorization");
            // Rauthy does not require PKCE for confidential clients; Spring
            // Security adds it automatically only for public clients.
            resolver.setAuthorizationRequestCustomizer(OAuth2AuthorizationRequestCustomizers.withPkce());
            OidcUserService oidcUserService = new OidcUserService();
            http.oauth2Login(oauth -> oauth
                    .loginPage("/oauth2/authorization/" + REGISTRATION_ID)
                    .authorizationEndpoint(endpoint ->
                            endpoint.authorizationRequestResolver(resolver))
                    // The OIDC login's own authorities are the scopes. The
                    // IdP roles live in the access token, so they are mapped
                    // here and merged in; the same mapping the bearer path uses.
                    .userInfoEndpoint(userInfo -> userInfo.oidcUserService(request -> {
                        OidcUser user = oidcUserService.loadUser(request);
                        requireIdTokenIssuer(user.getIdToken(), idpIssuer);
                        return withIdpRoles(user,
                                jwtDecoder.decode(request.getAccessToken().getTokenValue()));
                    }))
                    .successHandler(new BffLoginSuccessHandler(
                            bffSessionService, authorizedClients, REGISTRATION_ID)));
        }
        return http.build();
    }

    @Bean
    JwtDecoder jwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}") String jwkSetUri,
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuer) {
        // The JWKS is cached by the decoder, so correctly signed tokens keep
        // verifying while the IdP is briefly unreachable.
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        decoder.setJwtValidator(FrontendJwtValidators.withIssuer(issuer));
        return decoder;
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new RolesClaimConverter());
        return converter;
    }

    /**
     * Rejects an id token whose {@code iss} is not the configured IdP issuer.
     *
     * <p>Spring's {@code OidcIdTokenValidator} checks {@code iss} only when the
     * client registration carries provider details (OIDC discovery). This
     * deployment configures discrete endpoint URIs instead, so the check is
     * made here explicitly.</p>
     */
    private static void requireIdTokenIssuer(OidcIdToken idToken, String issuer) {
        // OidcIdToken.getIssuer() is a java.net.URL, so compare its string
        // form; trailing slashes are normalized because an issuer with and
        // without one names the same entity.
        if (idToken == null || idToken.getIssuer() == null
                || !normalizeIssuer(issuer).equals(normalizeIssuer(idToken.getIssuer().toString()))) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("invalid_token"),
                    "The id token issuer does not match the configured issuer");
        }
    }

    /** Trims an issuer and drops trailing slashes for the comparison. */
    private static String normalizeIssuer(String issuer) {
        String normalized = issuer == null ? "" : issuer.trim();
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    /**
     * Merges the IdP roles of the access token into the OIDC user's
     * authorities. The scope authorities stay; the mapped roles
     * ({@code ROLE_ADMIN}, {@code ROLE_USER}) are added, never derived from
     * request input.
     */
    private static OidcUser withIdpRoles(OidcUser user, Jwt accessToken) {
        Collection<GrantedAuthority> mappedRoles =
                RolesClaimConverter.mapRoles(accessToken.getClaims().get(RolesClaimConverter.ROLES_CLAIM));
        if (mappedRoles.isEmpty()) {
            return user;
        }
        List<GrantedAuthority> authorities = new ArrayList<>(user.getAuthorities());
        authorities.addAll(mappedRoles);
        return new DefaultOidcUser(authorities, user.getIdToken(), user.getUserInfo());
    }

    /** Matches requests that authenticate with an {@code Authorization: Bearer} header. */
    static final class BearerTokenRequestMatcher implements RequestMatcher {

        @Override
        public boolean matches(HttpServletRequest request) {
            String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
            return authorization != null && authorization.regionMatches(
                    true, 0, "Bearer ", 0, "Bearer ".length());
        }
    }
}
