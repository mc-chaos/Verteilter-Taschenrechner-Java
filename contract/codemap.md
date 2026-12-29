# contract/ - Shared contract module

Maven module `contract` (artifactId `contract`) of the Distributed Calculator.
It holds protocol constants shared by the backend and frontend services.

## Contents

- `pom.xml` - module POM inheriting from the root `distributed-calculator` POM.
- `src/main/java/io/github/mcchaos/distributedcalculator/contract/CalculationContract.java`
  SOAP namespace `urn:mcchaos:calculator`, request element
  `calculationRequest`, response element `calculationResponse`
  (`RESPONSE_ELEMENT`), reply queue `calculator.results`, the allow-listed
  operator names `add`, `sub`, `mul`, `div`, the operation name `calculate`
  (`OPERATION`), the header names `correlationId`
  (`CORRELATION_HEADER`), `traceparent` (`TRACEPARENT_HEADER`) and
  `tracestate` (`TRACESTATE_HEADER`), the reply error flag property `error`
  (`ERROR_FLAG_PROPERTY`) and the generic error codes `INVALID_OPERAND`
  (`ERROR_INVALID_OPERAND`) and `DIVISION_BY_ZERO`
  (`ERROR_DIVISION_BY_ZERO`).
- `src/main/java/io/github/mcchaos/distributedcalculator/contract/CalculationRequest.java`
  SOAP request message DTO for `calculationRequest` with Jakarta XML Bind
  annotations.
- `src/main/java/io/github/mcchaos/distributedcalculator/contract/CalculationResponse.java`
  SOAP reply message DTO for `calculationResponse` with Jakarta XML Bind
  annotations and optional `result` and `errorCode` elements.
- `src/main/java/io/github/mcchaos/distributedcalculator/contract/CorrelationHeader.java`
  SOAP header DTO for the `correlationId` element with Jakarta XML Bind
  annotations.
- `src/main/resources/ws/calculator.wsdl` - hand-maintained one-way SOAP
  WSDL for `calculate` in namespace `urn:mcchaos:calculator` with request
  element `calculationRequest` and the correlation ID SOAP header.
- `src/test/java/io/github/mcchaos/distributedcalculator/contract/CalculationContractTest.java`
  unit test for the contract constants, including response element,
  trace headers, error flag property and generic error codes.
- `src/test/java/io/github/mcchaos/distributedcalculator/contract/CalculationRequestTest.java`
  unit test for the request DTO.
- `src/test/java/io/github/mcchaos/distributedcalculator/contract/CalculationResponseTest.java`
  unit test for the response DTO.
- `src/test/java/io/github/mcchaos/distributedcalculator/contract/CorrelationHeaderTest.java`
  unit test for the correlation header DTO.
- `src/test/java/io/github/mcchaos/distributedcalculator/contract/CalculatorWsdlTest.java`
  unit test for the hand-maintained WSDL.

## Boundaries

Plain library jar without a Spring Boot application or web endpoints. It holds
the protocol constants, the shared SOAP message DTOs (`CalculationRequest`,
`CalculationResponse`, `CorrelationHeader`) with Jakarta XML Bind annotations
and the hand-maintained WSDL.
