package io.github.mcchaos.distributedcalculator.operator;

import io.github.mcchaos.distributedcalculator.contract.CalculationRequest;
import java.math.BigInteger;
import java.util.Map;
import java.util.function.BinaryOperator;

/**
 * Computes exactly one allow-listed operator.
 *
 * <p>The instance is bound to a single operator at construction. A request
 * naming another operator is rejected instead of being computed, so one
 * instance never serves a foreign operation. The input rules mirror the
 * backend: whole numbers, at most 100 digits, zero operands invalid, a zero
 * divisor is its own error, division truncates toward zero.</p>
 */
public class OperatorCalculator {

    private static final int MAX_DIGITS = 100;

    private static final Map<String, BinaryOperator<BigInteger>> OPERATIONS = Map.of(
            "add", BigInteger::add,
            "sub", BigInteger::subtract,
            "mul", BigInteger::multiply,
            "div", BigInteger::divide);

    private final String operator;
    private final BinaryOperator<BigInteger> operation;

    public OperatorCalculator(String operator) {
        BinaryOperator<BigInteger> operation = OPERATIONS.get(operator);
        if (operation == null) {
            throw new IllegalArgumentException("Unsupported operator: " + operator);
        }
        this.operator = operator;
        this.operation = operation;
    }

    public String operator() {
        return operator;
    }

    public String calculate(CalculationRequest request) {
        if (request == null || !operator.equals(request.operator())) {
            throw new OperatorException("UNKNOWN_OPERATOR");
        }
        BigInteger a = parseOperand(request.a());
        BigInteger b = parseOperand(request.b());

        if ("div".equals(operator) && b.signum() == 0) {
            throw new OperatorException("DIVISION_BY_ZERO");
        }
        if (a.signum() == 0 || b.signum() == 0) {
            throw new OperatorException("INVALID_OPERAND");
        }
        return operation.apply(a, b).toString();
    }

    private static BigInteger parseOperand(String raw) {
        if (raw == null) {
            throw new OperatorException("INVALID_OPERAND");
        }
        String digits = raw.startsWith("-") ? raw.substring(1) : raw;
        if (digits.isEmpty() || !digits.chars().allMatch(Character::isDigit)) {
            throw new OperatorException("INVALID_OPERAND");
        }
        if (digits.length() > MAX_DIGITS) {
            throw new OperatorException("OPERAND_TOO_LONG");
        }
        return new BigInteger(raw);
    }
}
