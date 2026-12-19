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
 * Proves TASK-40.10: the health of the database and the message queue is
 * exported as OTLP metrics next to the aggregate actuator health metric.
 *
 * <p>The external contract is a gauge {@code health.component.status} tagged
 * with {@code component=<name>} and {@code status=UP|DOWN}. The component
 * names are the actuator health contributor names {@code db} (H2 via the
 * {@code DataSource}) and {@code jms} (ActiveMQ Artemis via the JMS
 * {@code ConnectionFactory}). The gauge is registered in the OTLP meter
 * registry, so an operator sees it in otel-tui next to
 * {@code health.status}.</p>
 *
 * <p>The H2 component is exercised against the real in-memory database. No
 * Artemis broker runs in the unit test environment, so the {@code jms}
 * contributor is supplied by a toggleable test indicator under the same
 * component name that Boot's Artemis/JMS health auto-configuration uses. The
 * actual broker round trip and the otel-tui display (AC2) stay runtime
 * checks for the acceptance run.</p>
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:db-mq-health-metrics-frontend;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "management.health.jms.enabled=false",
        "management.tracing.enabled=false",
        "management.endpoint.health.cache.time-to-live=0ms",
        "management.otlp.metrics.export.url=http://localhost:4318/v1/metrics",
        "management.otlp.metrics.export.step=1h"
})
class DatabaseAndMessageQueueHealthMetricsTest {

    private static final String COMPONENT_METRIC = "health.component.status";
    private static final String COMPONENT_TAG = "component";
    private static final String STATUS_TAG = "status";
    private static final String DATABASE = "db";
    private static final String MESSAGE_QUEUE = "jms";
    private static final String UP = "UP";
    private static final String DOWN = "DOWN";

    @Autowired
    private MeterRegistry registry;

    @AfterEach
    void resetForcedDown() {
        JmsHealth.DOWN.set(false);
    }

    @Test
    void databaseHealthIsExportedAsComponentMetric() {
        assertThat(componentStatusValue(DATABASE, UP))
                .as("gauge %s{component=%s,status=%s}", COMPONENT_METRIC, DATABASE, UP)
                .isEqualTo(1.0);
    }

    @Test
    void messageQueueHealthIsExportedAsComponentMetric() {
        assertThat(componentStatusValue(MESSAGE_QUEUE, UP))
                .as("gauge %s{component=%s,status=%s}", COMPONENT_METRIC, MESSAGE_QUEUE, UP)
                .isEqualTo(1.0);
    }

    @Test
    void componentHealthMetricsTravelThroughTheOtlpPipeline() {
        MeterRegistry otlp = otlpRegistry(registry);

        assertThat(otlp)
                .as("a MeterRegistry exporting over OTLP (management.otlp.metrics.export)")
                .isNotNull();
        assertThat(otlp.find(COMPONENT_METRIC).tag(COMPONENT_TAG, DATABASE).tag(STATUS_TAG, UP).gauge())
                .as("database health gauge registered in the OTLP registry")
                .isNotNull();
        assertThat(otlp.find(COMPONENT_METRIC).tag(COMPONENT_TAG, MESSAGE_QUEUE).tag(STATUS_TAG, UP).gauge())
                .as("message queue health gauge registered in the OTLP registry")
                .isNotNull();
    }

    @Test
    void downMessageQueueFlipsOnlyItsOwnGauges() {
        JmsHealth.DOWN.set(true);

        awaitComponentStatusValue(MESSAGE_QUEUE, DOWN, 1.0);
        assertThat(componentStatusValue(MESSAGE_QUEUE, UP))
                .as("gauge %s{component=%s,status=%s}", COMPONENT_METRIC, MESSAGE_QUEUE, UP)
                .isEqualTo(0.0);
        assertThat(componentStatusValue(DATABASE, UP))
                .as("gauge %s{component=%s,status=%s} stays up", COMPONENT_METRIC, DATABASE, UP)
                .isEqualTo(1.0);
    }

    private double componentStatusValue(String component, String status) {
        Gauge gauge = registry.find(COMPONENT_METRIC)
                .tag(COMPONENT_TAG, component)
                .tag(STATUS_TAG, status)
                .gauge();
        return gauge == null ? Double.NaN : gauge.value();
    }

    private void awaitComponentStatusValue(String component, String status, double expected) {
        long deadline = System.nanoTime() + Duration.ofSeconds(2).toNanos();
        while (System.nanoTime() < deadline) {
            if (Double.compare(componentStatusValue(component, status), expected) == 0) {
                return;
            }
            LockSupport.parkNanos(Duration.ofMillis(25).toNanos());
        }
        assertThat(componentStatusValue(component, status))
                .as("gauge %s{component=%s,status=%s} within 2s", COMPONENT_METRIC, component, status)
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

    /**
     * Supplies the {@code jms} health component without a running Artemis
     * broker, so the metric wiring can be toggled UP/DOWN in-process.
     */
    @TestConfiguration(proxyBeanMethods = false)
    static class JmsHealth {

        static final AtomicBoolean DOWN = new AtomicBoolean();

        @Bean
        HealthIndicator jms() {
            return () -> DOWN.get()
                    ? Health.down().withDetail("test", "forced down").build()
                    : Health.up().build();
        }
    }
}
