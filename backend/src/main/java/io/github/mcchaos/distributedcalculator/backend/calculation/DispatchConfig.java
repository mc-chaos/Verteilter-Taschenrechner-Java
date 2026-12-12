package io.github.mcchaos.distributedcalculator.backend.calculation;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Chooses the local or the remote calculation path by configuration. */
@Configuration
@EnableConfigurationProperties(CalculatorProperties.class)
public class DispatchConfig {

    @Bean
    @ConditionalOnProperty(name = "calculator.dispatch", havingValue = "remote")
    public Calculator remoteCalculator(CalculatorProperties properties) {
        return new RemoteCalculator(properties.getOperators(), properties.getTimeout());
    }

    @Bean
    @ConditionalOnProperty(name = "calculator.dispatch", havingValue = "local", matchIfMissing = true)
    public Calculator localCalculator(CalculationService calculationService) {
        return new LocalCalculator(calculationService);
    }
}
