package io.github.mcchaos.distributedcalculator.frontend;

import io.github.mcchaos.distributedcalculator.frontend.cleanup.CleanupCli;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class FrontendApplication {

    public static void main(String[] args) {
        // The manual cleanup job runs without a Spring context or web server.
        if (args.length > 0 && "cleanup".equals(args[0])) {
            System.exit(CleanupCli.run(args, System.in, System.out, System.err));
        }
        SpringApplication.run(FrontendApplication.class, args);
    }
}
