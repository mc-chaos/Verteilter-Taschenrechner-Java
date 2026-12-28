package io.github.mcchaos.distributedcalculator.backend.calculation;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.github.mcchaos.distributedcalculator.contract.CalculationResponse;
import java.math.BigInteger;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

/**
 * Pure whole-number arithmetic with generic error codes.
 */
@Service
public class CalculationService {

    private static final Pattern OPERAND_PATTERN = Pattern.compile("-?[0-9]+");

    public CalculationResponse calculate(String a, String b, String operator) {
        if (operator == null || !CalculationContract.OPERATORS.contains(operator)) {
            return invalidOperand();
        }
        if (!isValidOperand(a) || !isValidOperand(b)) {
            return invalidOperand();
        }

        BigInteger first = new BigInteger(a);
        BigInteger second = new BigInteger(b);

        if ("div".equals(operator) && second.signum() == 0) {
            return new CalculationResponse(null, CalculationContract.ERROR_DIVISION_BY_ZERO);
        }
        if (first.signum() == 0 || second.signum() == 0) {
            return invalidOperand();
        }

        BigInteger result = switch (operator) {
            case "add" -> first.add(second);
            case "sub" -> first.subtract(second);
            case "mul" -> first.multiply(second);
            case "div" -> first.divide(second);
            default -> null;
        };
        if (result == null) {
            return invalidOperand();
        }
        return new CalculationResponse(result.toString(), null);
    }

    private static boolean isValidOperand(String operand) {
        return operand != null && OPERAND_PATTERN.matcher(operand).matches();
    }

    private static CalculationResponse invalidOperand() {
        return new CalculationResponse(null, CalculationContract.ERROR_INVALID_OPERAND);
    }
}
