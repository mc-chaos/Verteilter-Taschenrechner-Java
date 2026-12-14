package io.github.mcchaos.distributedcalculator.backend.calculation;

import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/** Chooses the local or the remote calculation path by configuration. */
@Configuration
@EnableConfigurationProperties(CalculatorProperties.class)
public class DispatchConfig {

    @Bean
    @ConditionalOnProperty(name = "calculator.dispatch", havingValue = "remote")
    public Calculator remoteCalculator(
            CalculatorProperties properties,
            @Value("${calculator.idp.token-uri}") String tokenUri,
            @Value("${calculator.idp.client-id}") String clientId,
            @Value("${calculator.idp.client-secret}") String clientSecret,
            @Value("${calculator.operator-service.audience:operator-service}") String audience,
            @Value("${calculator.operator-service.scope:operator:invoke}") String scope) {
        // The backend identity is its own client; the token is cached in
        // memory by the provider and refreshed shortly before expiry.
        ServiceTokenProvider tokenProvider = new ClientCredentialsTokenProvider(
                RestClient.builder(), tokenUri, clientId, clientSecret, audience, scope,
                Clock.systemUTC());
        return new RemoteCalculator(properties.getOperators(), properties.getTimeout(), tokenProvider);
    }

    @Bean
    @ConditionalOnProperty(name = "calculator.dispatch", havingValue = "local", matchIfMissing = true)
    public Calculator localCalculator(CalculationService calculationService) {
        return new LocalCalculator(calculationService);
    }
}
