package io.github.mcchaos.distributedcalculator.backend.calculation;

import java.math.BigInteger;
import java.util.Map;
import java.util.function.BinaryOperator;
import org.springframework.stereotype.Service;

/**
 * Validates and evaluates a calculation.
 *
 * <p>Operators are dispatched through an allow-list map, so user input is
 * never interpolated into routing. The divisor guard is defence in depth:
 * the input validation already rejects zero operands, but a zero divisor
 * that ever reaches this service still produces a business error instead of
 * an {@link ArithmeticException}.</p>
 */
@Service
public class CalculationService {

    private static final int MAX_DIGITS = 100;

    private static final Map<String, BinaryOperator<BigInteger>> OPERATIONS = Map.of(
            "add", BigInteger::add,
            "sub", BigInteger::subtract,
            "mul", BigInteger::multiply,
            "div", BigInteger::divide);

    /** A validated input together with its computed result. */
    public record Evaluation(BigInteger a, BigInteger b, String operator, String result) {
    }

    public Evaluation evaluate(String rawA, String rawB, String operator) {
        BigInteger a = parseOperand(rawA);
        BigInteger b = parseOperand(rawB);

        BinaryOperator<BigInteger> operation = OPERATIONS.get(operator);
        if (operation == null) {
            throw new CalculationException("UNKNOWN_OPERATOR");
        }
        if ("div".equals(operator) && b.signum() == 0) {
            throw new CalculationException("DIVISION_BY_ZERO");
        }
        if (a.signum() == 0 || b.signum() == 0) {
            throw new CalculationException("INVALID_OPERAND");
        }

        return new Evaluation(a, b, operator, operation.apply(a, b).toString());
    }

    private BigInteger parseOperand(String raw) {
        if (raw == null) {
            throw new CalculationException("INVALID_OPERAND");
        }
        String digits = raw.startsWith("-") ? raw.substring(1) : raw;
        if (digits.isEmpty() || !digits.chars().allMatch(Character::isDigit)) {
            throw new CalculationException("INVALID_OPERAND");
        }
        if (digits.length() > MAX_DIGITS) {
            throw new CalculationException("OPERAND_TOO_LONG");
        }
        return new BigInteger(raw);
    }
}
