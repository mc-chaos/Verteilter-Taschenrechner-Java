# frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/reply/

## Responsibility
Per-request JMS consumer that receives the backend's asynchronous calculation replies from Artemis and feeds them into the pending-result store.

## Design
- `ReplyConsumer`: Spring `@Component` holding a single shared JMS `Connection` and a `ConcurrentHashMap` of per-correlation handles.
- `Handle` record bundles `Session` and `MessageConsumer`; a JMS selector on `JMSCorrelationID` isolates concurrent requests.
- `arm(correlationId)` creates the selector consumer, registers a message listener, then arms the timeout in `PendingResults`; duplicate IDs are rejected. `disarm(correlationId)` closes consumer and session idempotently.
- Reply XML is parsed with a hardened `DocumentBuilderFactory` (DOCTYPE and external entities disabled, no external DTD) and read by namespace-aware local names from the `CalculationContract`.
- `@PreDestroy` disarms all handles and closes the connection.

## Flow
`arm` → session/queue/selector consumer on `calculator.results` → message listener → `parse(xml)` → `Reply(result, errorCode)` → `PendingResults.complete(...)` → `disarm` in `finally`.
Timeout callback from `PendingResults` → `disarm`.

## Integration
- Depends on the JMS `ConnectionFactory` (Artemis), `PendingResults` and the `CalculationContract` constants.
- Armed by `CalculationController` before the SOAP request is sent.
- Tested by `ReplyConsumerTest`.
