# backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/
## Responsibility
Root package of the backend service: application bootstrap and a simple HTTP health endpoint.
## Design
`BackendApplication` is the `@SpringBootApplication` entry point that component-scans the subpackages; `HealthController` is a `@RestController` returning a small record `HealthResponse`.
## Flow
In: `GET /health` - `HealthController.health` - out: JSON `{"status":"ok","service":"backend"}`.
## Integration
Hosts the `calculation`, `reply` and `ws` subpackages; Actuator and the SOAP/JMS infrastructure are configured from this application context.
