package io.github.mcchaos.distributedcalculator.frontend.validation;

/**
 * A validated calculation request ready to be sent to the backend.
 */
public record ValidCalculation(String a, String b, String operator) {
}
