# backend/
## Responsibility
Maven aggregator area for the backend side of the distributed calculator: the SOAP/JMS backend service and the operator service module.
## Design
Parent module `backend` (child of the root `distributed-calculator` POM) with `operator-service` as a nested Maven module. Each subdirectory is an independent Spring Boot application.
## Flow
Build in: `mvn` resolves the shared `contract` artifact and Spring Boot starters - build out: two runnable Spring Boot jars.
## Integration
Depends on the root POM for dependency management and on the `contract` module for shared XML/JSON message types; the `frontend` module talks to the backend through SOAP and JMS.
