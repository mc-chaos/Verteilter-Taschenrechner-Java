package io.github.mcchaos.distributedcalculator.frontend;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Contributes the frontend status to the actuator health endpoint.
 *
 * <p>The former hand-written {@code /health} controller is gone with this
 * class: health is served only on the internal management port as an actuator
 * endpoint, so no second unauthenticated status surface remains on the
 * application port (design section 10, point 3).
 */
@Component
class FrontendHealthIndicator implements HealthIndicator {

    @Override
    public Health health() {
        return Health.up().withDetail("service", "frontend").build();
    }
}
