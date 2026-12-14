package io.github.mcchaos.distributedcalculator.operator;

import java.util.Map;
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

    /** Default of the internal management port, next to the application port 8082. */
    static final String DEFAULT_MANAGEMENT_PORT = "8083";

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(OperatorApplication.class);
        // The management surface (aggregate health only) runs on its own port
        // in every operator instance: nginx does not route it and compose does
        // not publish it (design section 10, VC-12). The mock-based module
        // tests do not run this entry point and keep the actuator in the main
        // test context.
        application.setDefaultProperties(Map.of("management.server.port",
                System.getenv().getOrDefault("MANAGEMENT_SERVER_PORT", DEFAULT_MANAGEMENT_PORT)));
        application.run(args);
    }
}
