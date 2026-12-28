---
id: TASK-156.2
title: 'Restart v2: project scaffold with Maven multi-module build'
status: Done
assignee: []
created_date: '2026-12-28T15:20:41Z'
updated_date: '2026-12-28T15:49:03Z'
field_updated_at:
  status: '2026-12-28T15:49:03.206Z'
  content: '2026-12-28T15:49:03.207Z'
labels: []
milestone: m-7
dependencies:
  - TASK-156.1
references:
  - docs/SPECS.md
  - docs/concept.md
  - docs/architecture.md
  - docs/adr/ADR-007-java-25-and-maven.md
parent_task_id: TASK-156
type: feature
ordinal: 273000
workflow_history:
  - at: '2026-12-28T15:20:42Z'
    status: To Do
  - at: '2026-12-28T15:34:36Z'
    from: To Do
    status: In Progress
  - at: '2026-12-28T15:49:03Z'
    from: In Progress
    status: Done
    checked: {ac: [1, 2, 3, 4]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Restart v2 first implementation increment: recreate the Maven multi-module project scaffold per docs/concept.md and docs/SPECS.md: parent pom.xml (groupId io.github.mcchaos artifactId distributed-calculator package io.github.mcchaos.distributedcalculator Java 25 Spring Boot parent), modules contract backend frontend, Spring Boot apps that build and expose status-only health endpoints, maven wrapper and base podman-compose file.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Maven multi-module scaffold with parent pom and modules contract backend frontend builds and tests green under ./mvnw verify
- [x] #2 Spring Boot applications start and expose a status-only health endpoint as specified
- [x] #3 podman compose config validates the compose file
- [x] #4 PR green and merged with main synced 0 0
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T15:49:03Z

---

Done via PR #145 (merge 2054e65; commits 7cf4659 prover tests, 5cc6907 smith scaffold, edf5d69 warden compose, 74c0c33 governance docs, c00e953 orchestrator codemap, 1eced13 prover loopback fix, 0c190fa warden compose fix). Root pom (Spring Boot 4.2.0, Java 25, modules contract/backend/frontend), Maven Wrapper 3.10.3, CalculationContract constants, BackendApplication/FrontendApplication with status-only actuator health on separate management ports 9082/9080 (FR-40), application ports 8082/8080, base podman-compose.yml without host ports. ./mvnw verify: 14 tests green (contract 4, backend 5, frontend 5); podman compose config exit 0; PR checks green including build-test, pmd-code-scan and CodeQL Analyze Java; DevSkim findings fixed; main synced 0 0. Finding F1: prover opencode.jsonc edit/write patterns use src/tests typo and lack src/test; smith applied the mechanical loopback test edit; permission alignment tracked in the new human task.

---
<!-- COMMENTS:END -->
