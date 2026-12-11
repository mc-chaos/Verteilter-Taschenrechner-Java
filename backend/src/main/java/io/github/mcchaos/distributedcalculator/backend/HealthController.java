package io.github.mcchaos.distributedcalculator.backend;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    public record HealthResponse(String status, String service) {
    }

    @GetMapping("/health")
    public HealthResponse health() {
        return new HealthResponse("ok", "backend");
    }
}
