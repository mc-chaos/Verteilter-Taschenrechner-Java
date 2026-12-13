# frontend/

## Responsibility
Maven module of the frontend service: a Spring Boot web application that exposes the REST API for the WebUI, forwards calculation requests one-way over SOAP to the backend, consumes the asynchronous reply from Artemis and reads the stored calculations from H2.

## Design
- Spring Boot application (`FrontendApplication`) with component scanning over the `frontend` package tree.
- Layered packages: `api` (REST controllers, JSON models, error mapping), `validation` (input rules), `soap` (outbound SOAP client), `reply` (JMS reply consumer), `pending` (in-memory correlation store), `history` (JDBC read access), `cleanup` (manual maintenance CLI), `config` (servlet filter).
- Asynchronous request/response pattern: `POST /api/calculate` returns a correlation ID immediately; the result is polled via `GET /api/results/{correlationId}`.
- The `contract` module supplies shared SOAP/JMS constants.

## Flow
- WebUI JSON in → `CalculationController` → `CalculationInputValidator` → `ReplyConsumer.arm` + `SoapCalculationClient.send` (SOAP to backend) → correlation ID out.
- Backend reply → Artemis queue `calculator.results` → `ReplyConsumer` → `PendingResults.complete` → polled by `CalculationController.result`.
- H2 `calculation` table → `HistoryRepository` → `GET /api/history`.

## Integration
- Depends on the `contract` module, Spring Web MVC, Actuator, Web Services (SAAJ), Artemis JMS, Data JDBC, H2 and Micrometer/OTLP tracing.
- Packaged as an executable Spring Boot jar (`spring-boot-maven-plugin`); configuration in `src/main/resources/application.yml`.
- Consumed by the WebUI; depends on the backend SOAP endpoint, Artemis broker, H2 database and OTLP collector.
