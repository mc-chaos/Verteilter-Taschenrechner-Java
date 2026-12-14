package io.github.mcchaos.distributedcalculator.backend.calculation;

/**
 * Supplies the service token for the operator-service hop.
 *
 * <p>The token identifies the backend workload, never a user. Implementations
 * either return a usable bearer token or fail: there is deliberately no
 * method that returns an empty token, so a caller can never fall back to an
 * unauthenticated or user-token call (FR-50).</p>
 */
@FunctionalInterface
public interface ServiceTokenProvider {

    /**
     * Returns a non-blank bearer token for the operator-service audience.
     *
     * @throws ServiceTokenException if no token can be acquired or refreshed
     */
    String token();
}
