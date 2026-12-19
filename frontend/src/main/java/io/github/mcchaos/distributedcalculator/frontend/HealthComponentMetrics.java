package io.github.mcchaos.distributedcalculator.frontend;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.health.contributor.CompositeHealthContributor;
import org.springframework.boot.health.contributor.HealthContributor;
import org.springframework.boot.health.contributor.HealthContributors;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.boot.health.registry.HealthContributorRegistry;
import org.springframework.stereotype.Component;

/**
 * Exposes the health of individual actuator components as Micrometer gauges.
 *
 * <p>For every watched component (the database {@code db} and the message
 * queue {@code jms}) and every known status a gauge
 * {@code health.component.status} tagged with {@code component=<name>} and
 * {@code status=<code>} reports {@code 1} while that status applies and
 * {@code 0} otherwise. Bound to the application {@link MeterRegistry}, the
 * gauges travel over whatever metrics pipeline is configured (OTLP in the
 * deployed services) next to the aggregate {@code health.status} gauges.</p>
 */
@Component
class HealthComponentMetrics {

    private static final String METRIC = "health.component.status";
    private static final String COMPONENT_TAG = "component";
    private static final String STATUS_TAG = "status";
    private static final String[] COMPONENTS = {"db", "jms"};
    private static final String[] STATUSES = {"UP", "DOWN", "OUT_OF_SERVICE", "UNKNOWN"};
    private static final String UP = "UP";
    private static final String DOWN = "DOWN";

    HealthComponentMetrics(MeterRegistry registry, HealthContributorRegistry contributorRegistry) {
        for (String component : COMPONENTS) {
            for (String status : STATUSES) {
                Gauge.builder(METRIC, () -> statusValue(contributorRegistry, component, status))
                        .tag(COMPONENT_TAG, component)
                        .tag(STATUS_TAG, status)
                        .register(registry);
            }
        }
    }

    private static double statusValue(HealthContributorRegistry registry, String component, String status) {
        return status(registry.getContributor(component)).equals(status) ? 1.0 : 0.0;
    }

    private static String status(HealthContributor contributor) {
        if (contributor instanceof HealthIndicator indicator) {
            return indicator.health().getStatus().getCode();
        }
        if (contributor instanceof CompositeHealthContributor composite) {
            boolean allUp = true;
            for (HealthContributors.Entry entry : composite) {
                String child = status(entry.contributor());
                if (DOWN.equals(child)) {
                    return DOWN;
                }
                allUp &= UP.equals(child);
            }
            return allUp ? UP : "UNKNOWN";
        }
        return "UNKNOWN";
    }
}
