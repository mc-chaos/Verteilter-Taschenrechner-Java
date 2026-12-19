---
id: TASK-115
title: Close the compose tripwire gaps of the trusted-proxies test
status: Done
assignee: []
created_date: '2026-12-17 20:19'
updated_date: '2026-12-18 08:29'
labels:
  - m4
dependencies: []
ordinal: 230000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From the TASK-105 review (PASS, non-blocking F1/F2): F1 - the override tripwire checks only six override names, but scripts/step-ca-init.sh:139 recommends 'podman-compose up --build' without -f, which auto-loads compose.yaml/compose.yml/docker-compose.yml/docker-compose.yaml and can silently displace the checked file. Extend the tripwire to the auto-loaded base names, or change the hint to scripts/compose-up.sh up --build. Validate by adding a compose.yaml temporarily and seeing the test red. F2 - the pin check only greps for 'podman compose -f podman-compose.yml'; compose-up.sh:49 ends on "$@", so './scripts/compose-up.sh -f other.yml up' merges another file while the test stays green. Also assert that compose-up.sh contains no further -f and no COMPOSE_FILE. Validate by adding a -f line and seeing the test red.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-18 08:29
---
Merged via PR #84 (M4/task-115-trusted-proxies-tripwire → main), merge commit 68aab5a.
---

author: orchestrator
created: 2026-12-18 08:29
---
Merged via PR #84 (M4/task-115-trusted-proxies-tripwire → main), merge commit 68aab5a.
---
<!-- COMMENTS:END -->
