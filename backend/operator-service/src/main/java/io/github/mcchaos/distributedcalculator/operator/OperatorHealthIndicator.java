package io.github.mcchaos.distributedcalculator.operator;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Contributes the operator status to the actuator health endpoint.
 *
 * <p>There is no hand-written {@code /health} controller in the operator
 * service: health is served only on the internal management port as an
 * actuator endpoint, so no second unauthenticated status surface remains on
 * the application port (design section 10, point 3).</p>
 */
@Component
class OperatorHealthIndicator implements HealthIndicator {

    @Override
    public Health health() {
        return Health.up().withDetail("service", "operator-service").build();
    }
}
