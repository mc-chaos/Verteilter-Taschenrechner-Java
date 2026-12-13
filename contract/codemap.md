# contract/
## Responsibility
Maven module that defines the shared wire contract between frontend and backend: the JAXB-annotated request and response records plus the protocol constants (XML namespace, SOAP operation and element names, correlation-ID header, JMS reply queue). It contains no business logic and no runtime services.
## Design
A pure API/library module: immutable Java records annotated with JAXB (`@XmlRootElement`, `@XmlAccessorType(FIELD)`) and one final constants holder with a private constructor. The module is built as a plain JAR and is consumed by both peers so that producer and consumer cannot drift apart.
## Flow
Data in: operands and operator from the frontend (`CalculationRequest`), a computed result or error code from the backend (`CalculationResponse`). Key calls: none at runtime - the types are only serialized/deserialized. Data out: SOAP request payload on the frontend side, JMS reply payload on the result queue (`calculator.results`), correlated by the header element `correlationId`.
## Integration
Declared as a Maven module of the parent `distributed-calculator` build and depended on by `frontend` and `backend` (and their tests). External dependencies: `jakarta.xml.bind-api` (compile) and `jaxb-runtime` (runtime scope) for XML binding.
