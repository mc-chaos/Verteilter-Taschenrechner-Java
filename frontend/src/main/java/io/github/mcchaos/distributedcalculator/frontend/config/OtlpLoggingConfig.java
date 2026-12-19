package io.github.mcchaos.distributedcalculator.frontend.config;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Installs the OpenTelemetry Logback appender declared in
 * {@code logback-spring.xml} with the application's OpenTelemetry SDK.
 *
 * <p>The appender is created by Logback before the Spring context exists, so
 * it cannot be wired by dependency injection. Once the SDK bean is available,
 * every log record is stamped with the trace ID and span ID of the active
 * request and exported over OTLP.</p>
 */
@Configuration(proxyBeanMethods = false)
class OtlpLoggingConfig {

    @Bean
    InitializingBean otlpLogbackAppenderInstaller(ObjectProvider<OpenTelemetry> openTelemetry) {
        return () -> openTelemetry.ifAvailable(OpenTelemetryAppender::install);
    }
}
