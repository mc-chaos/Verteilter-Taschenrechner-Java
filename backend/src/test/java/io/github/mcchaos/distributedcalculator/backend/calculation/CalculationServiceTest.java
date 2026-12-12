package io.github.mcchaos.distributedcalculator.backend.calculation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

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
        assertThat(service.evaluate(a, b, operator).result()).isEqualTo(expected);
    }

    @ParameterizedTest(name = "{0} div {1} = {2}")
    @CsvSource({
            "-7, 2, -3",
            "7, -2, -3",
            "-7, -2, 3"
    })
    void integerDivisionTruncatesTowardZero(String a, String b, String expected) {
        assertThat(service.evaluate(a, b, "div").result()).isEqualTo(expected);
    }

    @Test
    void negativeOperandsAreAllowed() {
        assertThat(service.evaluate("-2", "3", "add").result()).isEqualTo("1");
        assertThat(service.evaluate("-5", "-3", "sub").result()).isEqualTo("-2");
    }

    @Test
    void zeroResultIsAllowed() {
        assertThat(service.evaluate("5", "5", "sub").result()).isEqualTo("0");
        assertThat(service.evaluate("-3", "3", "add").result()).isEqualTo("0");
    }

    @ParameterizedTest
    @ValueSource(strings = {"add", "sub", "mul"})
    void zeroOperandIsRejectedForEveryOperator(String operator) {
        assertThatThrownBy(() -> service.evaluate("0", "7", operator))
                .isInstanceOf(CalculationException.class)
                .hasMessage("INVALID_OPERAND");
        assertThatThrownBy(() -> service.evaluate("7", "0", operator))
                .isInstanceOf(CalculationException.class)
                .hasMessage("INVALID_OPERAND");
    }

    @Test
    void zeroDividendIsRejectedAndZeroDivisorIsADivisionError() {
        assertThatThrownBy(() -> service.evaluate("0", "7", "div"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("INVALID_OPERAND");
        assertThatThrownBy(() -> service.evaluate("7", "0", "div"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("DIVISION_BY_ZERO");
    }

    @Test
    void zeroOperandIsRejected() {
        assertThatThrownBy(() -> service.evaluate("0", "5", "add"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("INVALID_OPERAND");
        assertThatThrownBy(() -> service.evaluate("5", "-0", "mul"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("INVALID_OPERAND");
        assertThatThrownBy(() -> service.evaluate("5", "0", "div"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("DIVISION_BY_ZERO");
    }

    @Test
    void operandLengthIsLimitedToHundredDigits() {
        String hundred = "1" + "0".repeat(99);

        assertThat(service.evaluate(hundred, "2", "add").result())
                .isEqualTo(new BigInteger(hundred).add(BigInteger.TWO).toString());

        assertThatThrownBy(() -> service.evaluate(hundred + "0", "2", "add"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("OPERAND_TOO_LONG");
    }

    @Test
    void handlesHundredDigitOperandsExactly() {
        String nines = "9".repeat(100);

        assertThat(service.evaluate(nines, nines, "mul").result())
                .isEqualTo(new BigInteger(nines).multiply(new BigInteger(nines)).toString());
    }

    @Test
    void rejectsUnknownOperator() {
        assertThatThrownBy(() -> service.evaluate("2", "3", "pow"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("UNKNOWN_OPERATOR");
    }

    @Test
    void rejectsNonNumericOperand() {
        assertThatThrownBy(() -> service.evaluate("abc", "3", "add"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("INVALID_OPERAND");
    }
}
