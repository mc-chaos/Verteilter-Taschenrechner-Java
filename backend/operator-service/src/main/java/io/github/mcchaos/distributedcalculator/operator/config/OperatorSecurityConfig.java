package io.github.mcchaos.distributedcalculator.operator.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Resource-server configuration for the operator services.
 *
 * <p>Every request except the internal management health probe and the error
 * path needs a valid bearer token. The token is validated by
 * {@link OperatorJwtValidators}: issuer, expiry, operator-service audience,
 * header type {@code at+jwt}, scope {@code operator:invoke} and the assigned
 * {@code azp}. The filter runs before the calculation endpoint is dispatched,
 * so a rejected token causes no calculation.</p>
 */
@Configuration
@EnableWebSecurity
public class OperatorSecurityConfig {

    @Bean
    SecurityFilterChain operatorSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/health", "/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
                // Bearer-only machine surface: no cookie credentials, no CSRF.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        return http.build();
    }

    @Bean
    JwtDecoder jwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}") String jwkSetUri,
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuer,
            @Value("${calculator.allowed-azp}") String allowedAzp) {
        // The JWKS is cached by the decoder, so correctly signed tokens keep
        // verifying while the IdP is briefly unreachable.
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        decoder.setJwtValidator(OperatorJwtValidators.withIssuer(issuer, allowedAzp));
        return decoder;
    }
}
