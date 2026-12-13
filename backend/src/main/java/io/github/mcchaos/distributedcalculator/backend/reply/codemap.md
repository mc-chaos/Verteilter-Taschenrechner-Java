# backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/reply/
## Responsibility
Publishes calculation results and business error codes to the shared JMS reply queue for the frontend.
## Design
`ReplyPublisher` is a Spring `@Component` that delegates to `JmsTemplate`. A `CalculationResponse` is serialized to a hand-built XML string with XML-escaped values and sent as a `TextMessage` whose JMS correlation ID is the SOAP correlation ID and which carries a boolean `error` property.
## Flow
In: correlation ID plus result or error code - `publishResult` / `publishError` -> `publish` -> `jmsTemplate.send` - out: XML `TextMessage` on `CalculationContract.REPLY_QUEUE`.
## Integration
Called by `ws.CalculationEndpoint`; depends on Artemis JMS, the `contract` module for queue name, namespace and response element, and is consumed by the frontend.
