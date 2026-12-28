# backend/ - Spring Boot backend

Maven module `backend` (artifactId `backend`) for the backend service of the Distributed Calculator. In the Restart v2 scaffold it contains the Spring Boot application with a status-only actuator health endpoint on a separate internal management port.

## Contents

- `pom.xml` - module POM with dependencies on `contract`, Spring Web, Actuator and the Spring Boot test starter.
- `src/main/java/io/github/mcchaos/distributedcalculator/backend/BackendApplication.java` - Spring Boot application entry point.
- `src/main/resources/application.yml` - application port 8082, management port 9082, only `health` exposed, `show-details: never` and `show-components: never`.
- `src/test/java/io/github/mcchaos/distributedcalculator/backend/ActuatorHealthTest.java` - tests that health answers status-only on the management port and that `/actuator/info`, `/actuator/health` on the application port and `/health` are not exposed.

## Boundaries

Calculation, SOAP endpoint, H2 and Artemis access follow in later tasks.
