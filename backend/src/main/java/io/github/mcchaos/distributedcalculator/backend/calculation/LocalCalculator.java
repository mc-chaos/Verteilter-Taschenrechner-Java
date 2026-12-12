package io.github.mcchaos.distributedcalculator.backend.calculation;

/** In-process calculation, kept as the default and fallback path. */
public class LocalCalculator implements Calculator {

    private final CalculationService calculationService;

    public LocalCalculator(CalculationService calculationService) {
        this.calculationService = calculationService;
    }

    @Override
    public CalculationService.Evaluation evaluate(String a, String b, String operator) {
        return calculationService.evaluate(a, b, operator);
    }
}
