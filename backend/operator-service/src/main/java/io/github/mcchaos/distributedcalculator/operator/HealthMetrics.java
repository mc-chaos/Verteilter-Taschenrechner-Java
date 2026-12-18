package io.github.mcchaos.distributedcalculator.operator;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.health.actuate.endpoint.HealthEndpoint;
import org.springframework.stereotype.Component;

/**
 * Exposes the aggregate actuator health status as Micrometer gauges.
 *
 * <p>For every known status a gauge {@code health.status} tagged with
 * {@code status=<code>} reports {@code 1} while that status applies and
 * {@code 0} otherwise. Bound to the application {@link MeterRegistry}, the
 * gauges travel over whatever metrics pipeline is configured (OTLP in the
 * deployed services).</p>
 */
@Component
class HealthMetrics {

    private static final String METRIC = "health.status";
    private static final String STATUS_TAG = "status";

    HealthMetrics(MeterRegistry registry, HealthEndpoint healthEndpoint) {
        for (String status : new String[] {"UP", "DOWN", "OUT_OF_SERVICE", "UNKNOWN"}) {
            Gauge.builder(METRIC, () -> statusValue(healthEndpoint, status))
                    .tag(STATUS_TAG, status)
                    .register(registry);
        }
    }

    private static double statusValue(HealthEndpoint healthEndpoint, String status) {
        return healthEndpoint.health().getStatus().getCode().equals(status) ? 1.0 : 0.0;
    }
}
