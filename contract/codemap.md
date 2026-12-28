# contract/ - Shared contract module

Maven module `contract` (artifactId `contract`) of the Distributed Calculator.
It holds protocol constants shared by the backend and frontend services.

## Contents

- `pom.xml` - module POM inheriting from the root `distributed-calculator` POM.
- `src/main/java/io/github/mcchaos/distributedcalculator/contract/CalculationContract.java` - SOAP namespace `urn:mcchaos:calculator`, request element `calculationRequest`, reply queue `calculator.results` and the allow-listed operator names `add`, `sub`, `mul`, `div`.
- `src/test/java/io/github/mcchaos/distributedcalculator/contract/CalculationContractTest.java` - unit test for the contract constants.

## Boundaries

Plain library jar without a Spring Boot application or web endpoints. The SOAP WSDL and message DTOs follow in later tasks.
