package io.github.mcchaos.distributedcalculator.backend.calculation;

/**
 * Dispatch seam: evaluates a calculation, locally or through an operator
 * service.
 *
 * <p>The operator name is always looked up in an allow-list; user input is
 * never interpolated into a destination.</p>
 */
public interface Calculator {

    CalculationService.Evaluation evaluate(String a, String b, String operator);
}
