package io.github.mcchaos.distributedcalculator.operator;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Binds the single operator this instance serves. */
@Configuration
public class OperatorConfig {

    @Bean
    public OperatorCalculator operatorCalculator(
            @Value("${calculator.operator}") String operator) {
        return new OperatorCalculator(operator);
    }
}
