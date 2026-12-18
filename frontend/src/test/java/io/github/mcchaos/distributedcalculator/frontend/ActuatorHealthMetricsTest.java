package io.github.mcchaos.distributedcalculator.frontend;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.composite.CompositeMeterRegistry;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.LockSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Proves TASK-40.7: the actuator health status is exported as an OTLP metric.
 *
 * <p>The external contract (what an operator sees in otel-tui) is a gauge
 * {@code health.status} tagged with {@code status=UP} or {@code status=DOWN},
 * whose value is 1 for the aggregate status that currently applies. The
 * gauge is registered in the OTLP meter registry, so it travels over the
 * OTLP metrics pipeline instead of a local-only registry.</p>
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:actuator-health-metrics-frontend;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "management.health.jms.enabled=false",
        "management.tracing.enabled=false",
        "management.endpoint.health.cache.time-to-live=0ms",
        "management.otlp.metrics.export.url=http://localhost:4318/v1/metrics",
        "management.otlp.metrics.export.step=1h"
})
class ActuatorHealthMetricsTest {

    private static final String HEALTH_METRIC = "health.status";
    private static final String STATUS_TAG = "status";
    private static final String UP = "UP";
    private static final String DOWN = "DOWN";

    @Autowired
    private MeterRegistry registry;

    @AfterEach
    void resetForcedDown() {
        DownIndicator.DOWN.set(false);
    }

    @Test
    void healthMetricIsExportedThroughTheOtlpMetricsPipeline() {
        MeterRegistry otlp = otlpRegistry(registry);

        assertThat(otlp)
                .as("a MeterRegistry exporting over OTLP (management.otlp.metrics.export)")
                .isNotNull();
        assertThat(otlp.find(HEALTH_METRIC).tag(STATUS_TAG, UP).gauge())
                .as("health gauge registered in the OTLP registry")
                .isNotNull();
    }

    @Test
    void upStatusIsVisibleAsUpGauge() {
        assertThat(statusValue(UP))
                .as("gauge %s{status=%s}", HEALTH_METRIC, UP)
                .isEqualTo(1.0);
    }

    @Test
    void downStatusIsVisibleAsDownGauge() {
        DownIndicator.DOWN.set(true);

        awaitStatusValue(DOWN, 1.0);
    }

    private double statusValue(String status) {
        Gauge gauge = registry.find(HEALTH_METRIC).tag(STATUS_TAG, status).gauge();
        return gauge == null ? Double.NaN : gauge.value();
    }

    private void awaitStatusValue(String status, double expected) {
        long deadline = System.nanoTime() + Duration.ofSeconds(2).toNanos();
        while (System.nanoTime() < deadline) {
            if (Double.compare(statusValue(status), expected) == 0) {
                return;
            }
            LockSupport.parkNanos(Duration.ofMillis(25).toNanos());
        }
        assertThat(statusValue(status))
                .as("gauge %s{status=%s} within 2s", HEALTH_METRIC, status)
                .isEqualTo(expected);
    }

    private static MeterRegistry otlpRegistry(MeterRegistry candidate) {
        if (candidate instanceof CompositeMeterRegistry composite) {
            for (MeterRegistry child : composite.getRegistries()) {
                MeterRegistry found = otlpRegistry(child);
                if (found != null) {
                    return found;
                }
            }
            return null;
        }
        return candidate.getClass().getName().toLowerCase(Locale.ROOT).contains("otlp")
                ? candidate
                : null;
    }

    /** Forces the aggregate health status to DOWN without touching production code. */
    @TestConfiguration(proxyBeanMethods = false)
    static class DownIndicator {

        static final AtomicBoolean DOWN = new AtomicBoolean();

        @Bean
        HealthIndicator testDownHealthIndicator() {
            return () -> DOWN.get()
                    ? Health.down().withDetail("test", "forced down").build()
                    : Health.up().build();
        }
    }
}
