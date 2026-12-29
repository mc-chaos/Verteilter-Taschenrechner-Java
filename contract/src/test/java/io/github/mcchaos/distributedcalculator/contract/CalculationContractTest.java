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

    @Test
    void responseElementIsCalculationResponse() {
        assertThat(CalculationContract.RESPONSE_ELEMENT).isEqualTo("calculationResponse");
    }

    @Test
    void errorFlagPropertyIsError() {
        assertThat(CalculationContract.ERROR_FLAG_PROPERTY).isEqualTo("error");
    }

    @Test
    void traceparentHeaderIsFixed() {
        assertThat(CalculationContract.TRACEPARENT_HEADER).isEqualTo("traceparent");
    }

    @Test
    void tracestateHeaderIsFixed() {
        assertThat(CalculationContract.TRACESTATE_HEADER).isEqualTo("tracestate");
    }

    @Test
    void invalidOperandErrorCodeIsFixed() {
        assertThat(CalculationContract.ERROR_INVALID_OPERAND).isEqualTo("INVALID_OPERAND");
    }

    @Test
    void divisionByZeroErrorCodeIsFixed() {
        assertThat(CalculationContract.ERROR_DIVISION_BY_ZERO).isEqualTo("DIVISION_BY_ZERO");
    }
}
