package io.github.mcchaos.distributedcalculator.backend.calculation;

import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.ssl.SslBundle;
import org.springframework.boot.ssl.SslBundles;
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
            ObjectProvider<SslBundles> sslBundles,
            @Value("${calculator.idp.token-uri}") String tokenUri,
            @Value("${calculator.idp.client-id}") String clientId,
            @Value("${calculator.idp.client-secret}") String clientSecret,
            @Value("${calculator.operator-service.audience:operator-service}") String audience,
            @Value("${calculator.operator-service.scope:operator:invoke}") String scope,
            @Value("${spring.http.client.ssl.bundle:}") String sslBundleName,
            MeterRegistry meterRegistry) {
        // The backend identity is its own client; the token is cached in
        // memory by the provider and refreshed shortly before expiry.
        ServiceTokenProvider tokenProvider = new ClientCredentialsTokenProvider(
                RestClient.builder(), tokenUri, clientId, clientSecret, audience, scope,
                Clock.systemUTC());
        return new MeteredCalculator(new RemoteCalculator(properties.getOperators(), properties.getTimeout(),
                tokenProvider, resolveSslBundle(sslBundles, sslBundleName)), meterRegistry);
    }

    @Bean
    @ConditionalOnProperty(name = "calculator.dispatch", havingValue = "local", matchIfMissing = true)
    public Calculator localCalculator(CalculationService calculationService, MeterRegistry meterRegistry) {
        return new MeteredCalculator(new LocalCalculator(calculationService), meterRegistry);
    }

    /**
     * Resolves the configured client bundle. Without the {@code mtls} profile
     * the property is empty and the operator hop keeps running over plain HTTP.
     */
    static SslBundle resolveSslBundle(ObjectProvider<SslBundles> sslBundles, String bundleName) {
        if (bundleName == null || bundleName.isBlank()) {
            return null;
        }
        SslBundles bundles = sslBundles.getIfAvailable();
        return bundles == null ? null : bundles.getBundle(bundleName);
    }
}
