package io.github.mcchaos.distributedcalculator.frontend.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.mcchaos.distributedcalculator.frontend.api.ApiModels.CalculationInput;
import io.github.mcchaos.distributedcalculator.frontend.api.InputException;
import org.junit.jupiter.api.Test;

class CalculationInputValidatorTest {

    private final CalculationInputValidator validator = new CalculationInputValidator();

    @Test
    void acceptsNegativeOperands() {
        assertThat(validator.validate(new CalculationInput("-2", "3", "add")).a()).isEqualTo("-2");
    }

    @Test
    void acceptsHundredDigitOperands() {
        String hundred = "1" + "0".repeat(99);

        assertThat(validator.validate(new CalculationInput(hundred, "-" + hundred, "div")).b())
                .isEqualTo("-" + hundred);
    }

    @Test
    void rejectsZeroOperand() {
        assertThatThrownBy(() -> validator.validate(new CalculationInput("0", "2", "add")))
                .isInstanceOf(InputException.class)
                .hasMessageContaining("zero");
    }

    @Test
    void rejectsOperandLongerThanHundredDigits() {
        String tooLong = "1".repeat(101);

        assertThatThrownBy(() -> validator.validate(new CalculationInput(tooLong, "2", "mul")))
                .isInstanceOf(InputException.class)
                .hasMessageContaining("100 digits");
    }

    @Test
    void rejectsNonNumericOperand() {
        assertThatThrownBy(() -> validator.validate(new CalculationInput("abc", "2", "add")))
                .isInstanceOf(InputException.class)
                .hasMessageContaining("whole number");
    }

    @Test
    void rejectsUnknownOperator() {
        assertThatThrownBy(() -> validator.validate(new CalculationInput("2", "3", "pow")))
                .isInstanceOf(InputException.class)
                .hasMessageContaining("operator");
    }

    @Test
    void rejectsMissingRequest() {
        assertThatThrownBy(() -> validator.validate(null))
                .isInstanceOf(InputException.class)
                .hasMessageContaining("required");
    }
}
