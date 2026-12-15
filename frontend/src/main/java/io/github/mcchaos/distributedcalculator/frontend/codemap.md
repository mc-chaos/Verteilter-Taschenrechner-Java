# frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/

## Responsibility
Root package of the frontend service: bootstraps the Spring Boot application and provides the lightweight service health endpoint.

## Design
- `FrontendApplication`: `@SpringBootApplication` entry point. It branches on the first CLI argument: `cleanup` runs the context-free `CleanupCli` and exits, otherwise the web application starts.
- `HealthController`: `@RestController` exposing `GET /health`, returning an immutable `HealthResponse` record (`status`, `service`). Actuator additionally exposes `health` and `info`.

## Flow
- `main(args)` → optional `CleanupCli.run(...)` shortcut → `SpringApplication.run(...)`.
- HTTP `GET /health` → `HealthController.health()` → `{"status":"ok","service":"frontend"}`.

## Integration
- Parent of the `api`, `cleanup`, `config`, `history`, `pending`, `reply`, `soap` and `validation` subpackages.
- Depends on the `CleanupCli` in `cleanup` and on Spring Boot autoconfiguration.
