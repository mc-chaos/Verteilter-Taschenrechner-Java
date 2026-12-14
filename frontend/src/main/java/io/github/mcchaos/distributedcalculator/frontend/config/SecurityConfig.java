package io.github.mcchaos.distributedcalculator.frontend.config;

import io.github.mcchaos.distributedcalculator.frontend.session.BffLoginSuccessHandler;
import io.github.mcchaos.distributedcalculator.frontend.session.BffSessionFilter;
import io.github.mcchaos.distributedcalculator.frontend.session.BffSessionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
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

    @Bean
    SecurityFilterChain frontendSecurityFilterChain(
            HttpSecurity http,
            BffSessionService bffSessionService,
            ObjectProvider<ClientRegistrationRepository> clientRegistrations) throws Exception {
        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/health", "/error", "/api/csrf",
                                "/login/**", "/oauth2/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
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
            OAuth2AuthorizedClientRepository authorizedClients =
                    new HttpSessionOAuth2AuthorizedClientRepository();
            DefaultOAuth2AuthorizationRequestResolver resolver =
                    new DefaultOAuth2AuthorizationRequestResolver(
                            registrations, "/oauth2/authorization");
            // Rauthy does not require PKCE for confidential clients; Spring
            // Security adds it automatically only for public clients.
            resolver.setAuthorizationRequestCustomizer(OAuth2AuthorizationRequestCustomizers.withPkce());
            http.oauth2Login(oauth -> oauth
                    .loginPage("/oauth2/authorization/" + REGISTRATION_ID)
                    .authorizationEndpoint(endpoint ->
                            endpoint.authorizationRequestResolver(resolver))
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
    Converter<Jwt, AbstractAuthenticationToken> jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new RolesClaimConverter());
        return converter;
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
