# contract/src/main/java/io/github/mcchaos/distributedcalculator/contract/
## Responsibility
The single Java package of the contract module: it holds the protocol constants and the two DTO records that frontend and backend exchange.
## Design
`CalculationContract` is a non-instantiable constants class (private constructor) naming the XML namespace `urn:mcchaos:calculator`, the one-way SOAP operation `calculate`, the root elements `calculationRequest`/`calculationResponse`, the header element `correlationId` and the JMS reply queue `calculator.results`. `CalculationRequest(a, b, operator)` and `CalculationResponse(result, errorCode)` are immutable records mapped to XML with JAXB field access.
## Flow
Data in: a `CalculationRequest` built by the frontend or the backend's remote calculator, a `CalculationResponse` parsed from the reply message. Key calls: JAXB marshalling/unmarshalling of the records; constant lookup by the SOAP and JMS clients. Data out: XML elements in the contract namespace and the queue name used to address the result channel.
## Integration
Consumed by `frontend` (SOAP client and reply consumer) and `backend` (calculation service). It depends only on the JAXB annotations from `jakarta.xml.bind-api`; `jaxb-runtime` supplies the implementation at runtime.
