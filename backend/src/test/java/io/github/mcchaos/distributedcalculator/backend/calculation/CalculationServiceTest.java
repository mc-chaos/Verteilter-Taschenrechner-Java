package io.github.mcchaos.distributedcalculator.backend.calculation;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.github.mcchaos.distributedcalculator.contract.CalculationResponse;
import java.math.BigInteger;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class CalculationServiceTest {

    private final CalculationService service = new CalculationService();

    @ParameterizedTest(name = "{0} {2} {1} = {3}")
    @CsvSource({
            "2, 3, add, 5",
            "7, 2, sub, 5",
            "6, 7, mul, 42",
            "7, 2, div, 3"
    })
    void appliesEveryOperator(String a, String b, String operator, String expected) {
        CalculationResponse response = service.calculate(a, b, operator);

        assertThat(response.getResult()).isEqualTo(expected);
        assertThat(response.getErrorCode()).isNull();
    }

    @ParameterizedTest(name = "{0} div {1} = {2}")
    @CsvSource({
            "-7, 2, -3",
            "7, -2, -3",
            "-7, -2, 3"
    })
    void integerDivisionTruncatesTowardZero(String a, String b, String expected) {
        CalculationResponse response = service.calculate(a, b, "div");

        assertThat(response.getResult()).isEqualTo(expected);
        assertThat(response.getErrorCode()).isNull();
    }

    @Test
    void negativeOperandsAreAllowed() {
        assertThat(service.calculate("-2", "3", "add").getResult()).isEqualTo("1");
        assertThat(service.calculate("-5", "-3", "sub").getResult()).isEqualTo("-2");
    }

    @Test
    void zeroResultIsAllowed() {
        CalculationResponse response = service.calculate("5", "5", "sub");

        assertThat(response.getResult()).isEqualTo("0");
        assertThat(response.getErrorCode()).isNull();
    }

    @Test
    void zeroOperandIsRejectedWithGenericErrorCode() {
        for (String[] operands : new String[][]{
                {"0", "5", "add"},
                {"5", "0", "add"},
                {"-0", "5", "mul"},
                {"5", "-0", "mul"},
                {"0", "5", "div"}}) {
            CalculationResponse response = service.calculate(operands[0], operands[1], operands[2]);

            assertThat(response.getResult())
                    .as("result of %s %s %s", operands[0], operands[2], operands[1])
                    .isNull();
            assertThat(response.getErrorCode())
                    .as("error code of %s %s %s", operands[0], operands[2], operands[1])
                    .isEqualTo(CalculationContract.ERROR_INVALID_OPERAND);
        }
    }

    @Test
    void defensiveDivisorGuardProducesDivisionByZeroReplyCode() {
        for (String divisor : new String[]{"0", "-0"}) {
            CalculationResponse response = service.calculate("7", divisor, "div");

            assertThat(response.getResult()).as("result of 7 div %s", divisor).isNull();
            assertThat(response.getErrorCode())
                    .as("error code of 7 div %s", divisor)
                    .isEqualTo(CalculationContract.ERROR_DIVISION_BY_ZERO)
                    .doesNotContain("Exception")
                    .doesNotContain("java");
        }
    }

    @Test
    void hundredDigitOperandsAreComputedExactly() {
        String hundred = "1" + "0".repeat(99);
        String nines = "9".repeat(100);

        assertThat(service.calculate(hundred, "2", "add").getResult())
                .isEqualTo(new BigInteger(hundred).add(BigInteger.TWO).toString());
        assertThat(service.calculate(nines, nines, "mul").getResult())
                .isEqualTo(new BigInteger(nines).multiply(new BigInteger(nines)).toString());
    }

    @Test
    void operandLongerThanHundredDigitsIsComputedExactly() {
        String overlong = "1" + "0".repeat(100);

        CalculationResponse response = service.calculate(overlong, "2", "add");

        assertThat(response.getResult())
                .as("the backend does not validate operand length (FR-34)")
                .isEqualTo(new BigInteger(overlong).add(BigInteger.TWO).toString());
        assertThat(response.getErrorCode())
                .as("an over-long operand is not a backend error")
                .isNull();
    }

    @ParameterizedTest
    @MethodSource("invalidOperands")
    void rejectsOperandsThatAreNotDigitsWithOptionalLeadingMinus(String rawOperand) {
        CalculationResponse asFirst = service.calculate(rawOperand, "3", "add");
        CalculationResponse asSecond = service.calculate("2", rawOperand, "add");

        assertThat(asFirst.getResult()).as("result for first operand %s", rawOperand).isNull();
        assertThat(asFirst.getErrorCode())
                .as("error code for first operand %s", rawOperand)
                .isEqualTo(CalculationContract.ERROR_INVALID_OPERAND);
        assertThat(asSecond.getResult()).as("result for second operand %s", rawOperand).isNull();
        assertThat(asSecond.getErrorCode())
                .as("error code for second operand %s", rawOperand)
                .isEqualTo(CalculationContract.ERROR_INVALID_OPERAND);
    }

    private static Stream<String> invalidOperands() {
        return Stream.of(null, "", " ", "abc", "+2", "2.5", "--2", "2 ", "1_000");
    }

    @ParameterizedTest
    @ValueSource(strings = {"pow", "ADD", "add ", ""})
    void rejectsUnknownOperatorWithGenericErrorCode(String operator) {
        CalculationResponse response = service.calculate("2", "3", operator);

        assertThat(response.getResult()).isNull();
        assertThat(response.getErrorCode()).isEqualTo(CalculationContract.ERROR_INVALID_OPERAND);
    }

    @Test
    void rejectsMissingOperatorWithGenericErrorCode() {
        CalculationResponse response = service.calculate("2", "3", null);

        assertThat(response.getResult()).isNull();
        assertThat(response.getErrorCode()).isEqualTo(CalculationContract.ERROR_INVALID_OPERAND);
    }
}
