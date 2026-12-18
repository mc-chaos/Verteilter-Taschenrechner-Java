package io.github.mcchaos.distributedcalculator.backend.config;

import io.github.mcchaos.distributedcalculator.backend.calculation.ClientCredentialsTokenProvider;
import io.micrometer.registry.otlp.OtlpMetricsSender;
import io.opentelemetry.exporter.otlp.http.logs.OtlpHttpLogRecordExporterBuilder;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporterBuilder;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.micrometer.tracing.opentelemetry.autoconfigure.otlp.OtlpHttpSpanExporterBuilderCustomizer;
import org.springframework.boot.opentelemetry.autoconfigure.logging.otlp.OtlpHttpLogRecordExporterBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * Attaches the collector bearer token to every OTLP exporter of this service.
 *
 * <p>The token comes from the same client-credentials acquisition the backend
 * already uses for its service hops, only with the collector as resource. The
 * backend client must therefore be allowed to request the
 * {@code otlp-collector} audience at the IdP; without it the IdP rejects the
 * request and telemetry is sent unauthenticated (and dropped by the
 * collector).</p>
 */
@Configuration(proxyBeanMethods = false)
class OtlpExporterAuthConfig {

    private static final String OTLP_TOKEN = "otlpAccessToken";
    private static final String COLLECTOR_AUDIENCE = "otlp-collector";

    @Bean
    @Qualifier(OTLP_TOKEN)
    Supplier<String> otlpAccessToken(
            @Value("${calculator.idp.token-uri}") String tokenUri,
            @Value("${calculator.idp.client-id}") String clientId,
            @Value("${calculator.idp.client-secret:}") String clientSecret) {
        ClientCredentialsTokenProvider provider = new ClientCredentialsTokenProvider(
                RestClient.builder(), tokenUri, clientId, clientSecret,
                COLLECTOR_AUDIENCE, "", Clock.systemUTC());
        return () -> {
            try {
                return provider.token();
            } catch (RuntimeException unavailable) {
                return null;
            }
        };
    }

    @Bean
    OtlpHttpSpanExporterBuilderCustomizer otlpSpanAuthorization(
            @Qualifier(OTLP_TOKEN) Supplier<String> token) {
        return builder -> authorize(builder, token);
    }

    @Bean
    OtlpHttpLogRecordExporterBuilderCustomizer otlpLogAuthorization(
            @Qualifier(OTLP_TOKEN) Supplier<String> token) {
        return builder -> authorize(builder, token);
    }

    /**
     * The Micrometer OTLP registry has no builder customizer, so the sender is
     * decorated instead: every metrics request gets the same Authorization
     * header as the trace and log exporters.
     */
    @Bean
    static BeanPostProcessor otlpMetricsAuthorization(
            @Qualifier(OTLP_TOKEN) ObjectProvider<Supplier<String>> tokenProvider) {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) {
                if (bean instanceof OtlpMetricsSender sender && "otlpMetricsSender".equals(beanName)) {
                    return new AuthorizedMetricsSender(sender, tokenProvider);
                }
                return bean;
            }
        };
    }

    private static void authorize(OtlpHttpSpanExporterBuilder builder, Supplier<String> token) {
        builder.setHeaders(() -> authorization(token.get()));
    }

    private static void authorize(OtlpHttpLogRecordExporterBuilder builder, Supplier<String> token) {
        builder.setHeaders(() -> authorization(token.get()));
    }

    static Map<String, String> authorization(String token) {
        return token == null || token.isBlank()
                ? Map.of()
                : Map.of("Authorization", "Bearer " + token);
    }

    private record AuthorizedMetricsSender(OtlpMetricsSender delegate,
                                           ObjectProvider<Supplier<String>> tokenProvider)
            implements OtlpMetricsSender {

        @Override
        public void send(Request request) throws Exception {
            Supplier<String> token = tokenProvider.getIfAvailable();
            String value = token == null ? null : token.get();
            if (value == null || value.isBlank()) {
                delegate.send(request);
                return;
            }
            Map<String, String> headers = new LinkedHashMap<>(
                    request.getHeaders() == null ? Map.of() : request.getHeaders());
            headers.put("Authorization", "Bearer " + value);
            delegate.send(Request.builder(request.getMetricsData())
                    .address(request.getAddress())
                    .headers(headers)
                    .compressionMode(request.getCompressionMode())
                    .build());
        }
    }
}
