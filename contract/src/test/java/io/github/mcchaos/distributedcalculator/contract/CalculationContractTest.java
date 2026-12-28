package io.github.mcchaos.distributedcalculator.contract;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CalculationContractTest {

    @Test
    void namespaceIsFixed() {
        assertThat(CalculationContract.NAMESPACE).isEqualTo("urn:mcchaos:calculator");
    }

    @Test
    void requestElementIsFixed() {
        assertThat(CalculationContract.REQUEST_ELEMENT).isEqualTo("calculationRequest");
    }

    @Test
    void replyQueueIsFixed() {
        assertThat(CalculationContract.REPLY_QUEUE).isEqualTo("calculator.results");
    }

    @Test
    void operatorsContainExactlyTheFourSupportedOperators() {
        assertThat(CalculationContract.OPERATORS)
                .hasSize(4)
                .containsExactlyInAnyOrder("add", "sub", "mul", "div");
    }

    @Test
    void operationIsCalculate() {
        assertThat(CalculationContract.OPERATION).isEqualTo("calculate");
    }

    @Test
    void correlationHeaderIsCorrelationId() {
        assertThat(CalculationContract.CORRELATION_HEADER).isEqualTo("correlationId");
    }
}
