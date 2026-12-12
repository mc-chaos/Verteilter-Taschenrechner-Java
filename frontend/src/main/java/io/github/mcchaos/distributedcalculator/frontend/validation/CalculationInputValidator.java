package io.github.mcchaos.distributedcalculator.frontend.validation;

import io.github.mcchaos.distributedcalculator.frontend.api.ApiModels;
import io.github.mcchaos.distributedcalculator.frontend.api.InputException;
import java.math.BigInteger;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Validates calculation input before anything is sent or stored.
 *
 * <p>Operands are whole numbers with an optional leading minus, at most 100
 * digits, and must not be zero. Operators are allow-listed.</p>
 */
@Component
public class CalculationInputValidator {

    public static final int MAX_DIGITS = 100;
    public static final Set<String> OPERATORS = Set.of("add", "sub", "mul", "div");

    /** A validated input, ready to be sent over SOAP. */
    public record ValidatedInput(String a, String b, String operator) {
    }

    public ValidatedInput validate(ApiModels.CalculationInput input) {
        if (input == null) {
            throw new InputException("INVALID_REQUEST", "Request body is required");
        }
        String a = operand(input.a());
        String b = operand(input.b());
        if (!OPERATORS.contains(input.operator())) {
            throw new InputException("UNKNOWN_OPERATOR", "Unknown operator");
        }
        return new ValidatedInput(a, b, input.operator());
    }

    private String operand(String raw) {
        if (raw == null) {
            throw new InputException("INVALID_OPERAND", "Operand is required");
        }
        String value = raw.trim();
        String digits = value.startsWith("-") ? value.substring(1) : value;
        if (digits.isEmpty() || !digits.chars().allMatch(Character::isDigit)) {
            throw new InputException("INVALID_OPERAND", "Operand must be a whole number");
        }
        if (digits.length() > MAX_DIGITS) {
            throw new InputException("OPERAND_TOO_LONG", "Operand must not exceed 100 digits");
        }
        BigInteger number = new BigInteger(value);
        if (number.signum() == 0) {
            throw new InputException("INVALID_OPERAND", "Operand must not be zero");
        }
        return value;
    }
}
