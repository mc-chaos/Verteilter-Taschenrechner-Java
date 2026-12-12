package io.github.mcchaos.distributedcalculator.operator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.mcchaos.distributedcalculator.contract.CalculationRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OperatorCalculatorTest {

    @ParameterizedTest(name = "{0}: {1}, {2} = {3}")
    @CsvSource({
            "add, 2, 3, 5",
            "sub, 7, 2, 5",
            "mul, 6, 7, 42",
            "div, 7, 2, 3"
    })
    void ownOperatorComputes(String operator, String a, String b, String expected) {
        OperatorCalculator calculator = new OperatorCalculator(operator);

        assertThat(calculator.calculate(new CalculationRequest(a, b, operator))).isEqualTo(expected);
    }

    @Test
    void foreignOperatorIsRejected() {
        OperatorCalculator add = new OperatorCalculator("add");

        assertThatThrownBy(() -> add.calculate(new CalculationRequest("2", "3", "sub")))
                .isInstanceOf(OperatorException.class)
                .hasMessage("UNKNOWN_OPERATOR");
    }

    @Test
    void divisionTruncatesTowardZeroAndGuardsTheDivisor() {
        OperatorCalculator div = new OperatorCalculator("div");

        assertThat(div.calculate(new CalculationRequest("-7", "2", "div"))).isEqualTo("-3");
        assertThat(div.calculate(new CalculationRequest("7", "-2", "div"))).isEqualTo("-3");
        assertThatThrownBy(() -> div.calculate(new CalculationRequest("7", "0", "div")))
                .isInstanceOf(OperatorException.class)
                .hasMessage("DIVISION_BY_ZERO");
    }

    @Test
    void zeroOperandIsRejected() {
        OperatorCalculator add = new OperatorCalculator("add");

        assertThatThrownBy(() -> add.calculate(new CalculationRequest("0", "3", "add")))
                .isInstanceOf(OperatorException.class)
                .hasMessage("INVALID_OPERAND");
        assertThatThrownBy(() -> add.calculate(new CalculationRequest("3", "0", "add")))
                .isInstanceOf(OperatorException.class)
                .hasMessage("INVALID_OPERAND");
    }

    @Test
    void nonNumericAndOverlongOperandsAreRejected() {
        OperatorCalculator mul = new OperatorCalculator("mul");

        assertThatThrownBy(() -> mul.calculate(new CalculationRequest("abc", "3", "mul")))
                .isInstanceOf(OperatorException.class)
                .hasMessage("INVALID_OPERAND");
        assertThatThrownBy(() -> mul.calculate(new CalculationRequest("1".repeat(101), "3", "mul")))
                .isInstanceOf(OperatorException.class)
                .hasMessage("OPERAND_TOO_LONG");
    }

    @Test
    void unsupportedConfiguredOperatorFailsAtStartup() {
        assertThatThrownBy(() -> new OperatorCalculator("pow"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
