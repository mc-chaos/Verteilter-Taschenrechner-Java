package io.github.mcchaos.distributedcalculator.frontend.config;

import io.github.mcchaos.distributedcalculator.frontend.otlp.OtlpTokenHolder;
import io.micrometer.registry.otlp.OtlpMetricsSender;
import io.opentelemetry.exporter.otlp.http.logs.OtlpHttpLogRecordExporterBuilder;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporterBuilder;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.micrometer.tracing.opentelemetry.autoconfigure.otlp.OtlpHttpSpanExporterBuilderCustomizer;
import org.springframework.boot.opentelemetry.autoconfigure.logging.otlp.OtlpHttpLogRecordExporterBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Attaches the browser-minted OTLP token to the frontend's own exporters.
 *
 * <p>It reuses {@link OtlpTokenHolder}, which is filled by the existing
 * {@code /api/otlp-token} acquisition; no second token logic exists here. If
 * no browser token is valid, no Authorization header is sent and the
 * collector drops the telemetry.</p>
 */
@Configuration(proxyBeanMethods = false)
class OtlpExporterAuthConfig {

    private static final String OTLP_TOKEN = "otlpAccessToken";

    @Bean
    @Qualifier(OTLP_TOKEN)
    Supplier<String> otlpAccessToken(OtlpTokenHolder tokenHolder) {
        return tokenHolder::current;
    }

    @Bean
    OtlpHttpSpanExporterBuilderCustomizer otlpSpanAuthorization(
            @Qualifier(OTLP_TOKEN) Supplier<String> token) {
        return builder -> builder.setHeaders(() -> authorization(token.get()));
    }

    @Bean
    OtlpHttpLogRecordExporterBuilderCustomizer otlpLogAuthorization(
            @Qualifier(OTLP_TOKEN) Supplier<String> token) {
        return builder -> builder.setHeaders(() -> authorization(token.get()));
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
