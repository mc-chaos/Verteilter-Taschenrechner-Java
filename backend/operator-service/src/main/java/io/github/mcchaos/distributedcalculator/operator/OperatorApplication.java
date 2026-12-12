package io.github.mcchaos.distributedcalculator.operator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Serves exactly one arithmetic operator per instance.
 *
 * <p>The operator is selected at startup through {@code CALCULATOR_OPERATOR}
 * (property {@code calculator.operator}). Requests for any other operator are
 * rejected, so the instance can only ever compute the operation it was
 * started with.</p>
 */
@SpringBootApplication
public class OperatorApplication {

    public static void main(String[] args) {
        SpringApplication.run(OperatorApplication.class, args);
    }
}
