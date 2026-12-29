package io.github.mcchaos.distributedcalculator.frontend.validation;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import java.math.BigInteger;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Validates the REST calculation body according to the specification.
 */
@Component
public class InputValidator {

    public static final String INVALID_REQUEST = "INVALID_REQUEST";
    public static final String INVALID_OPERAND = "INVALID_OPERAND";
    public static final String OPERAND_TOO_LONG = "OPERAND_TOO_LONG";
    public static final String UNKNOWN_OPERATOR = "UNKNOWN_OPERATOR";

    private static final Pattern OPERAND_PATTERN = Pattern.compile("-?[0-9]+");
    private static final int MAX_DIGITS = 100;

    private final ObjectMapper objectMapper;

    public InputValidator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ValidCalculation validate(String body) {
        JsonNode root;
        try {
            root = body == null || body.isBlank() ? null : objectMapper.readTree(body);
        } catch (RuntimeException ex) {
            throw new InvalidRequestException(INVALID_REQUEST, "Invalid request");
        }
        if (root == null || !root.isObject()) {
            throw invalidRequest();
        }
        String a = requiredText(root, "a");
        String b = requiredText(root, "b");
        String operator = requiredText(root, "operator");

        if (!CalculationContract.OPERATORS.contains(operator)) {
            throw new InvalidRequestException(UNKNOWN_OPERATOR, "Unknown operator");
        }
        validateOperand(a);
        validateOperand(b);
        return new ValidCalculation(a, b, operator);
    }

    private static String requiredText(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isTextual()) {
            throw invalidRequest();
        }
        return node.asText();
    }

    private static void validateOperand(String operand) {
        if (operand == null || !OPERAND_PATTERN.matcher(operand).matches()) {
            throw new InvalidRequestException(INVALID_OPERAND, "Invalid operand");
        }
        String digits = operand.startsWith("-") ? operand.substring(1) : operand;
        if (digits.length() > MAX_DIGITS) {
            throw new InvalidRequestException(OPERAND_TOO_LONG, "Operand too long");
        }
        if (new BigInteger(operand).signum() == 0) {
            throw new InvalidRequestException(INVALID_OPERAND, "Invalid operand");
        }
    }

    private static InvalidRequestException invalidRequest() {
        return new InvalidRequestException(INVALID_REQUEST, "Invalid request");
    }
}
