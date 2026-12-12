---
id: TASK-36
title: Add Spring Boot Actuator with a health endpoint to every service
status: Done
assignee:
  - smith
created_date: '2026-12-12 16:35'
updated_date: '2026-12-12 16:41'
labels: []
dependencies: []
type: feature
ordinal: 49000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
backend, frontend and operator-service: add spring-boot-starter-actuator, expose /actuator/health (web, health, info only), keep the existing /health controllers, add a test for the actuator endpoint and update the README. The otel collector does not query it; compose healthchecks are optional and out of scope unless trivial.
<!-- SECTION:DESCRIPTION:END -->
