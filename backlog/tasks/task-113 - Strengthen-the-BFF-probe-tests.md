---
id: TASK-113
title: Strengthen the BFF probe tests
status: Done
assignee: []
created_date: '2026-12-17 19:56'
updated_date: '2026-12-18 08:18'
labels:
  - m4
dependencies: []
ordinal: 228000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From the TASK-103 review (PASS, non-blocking F3-F5): F3 - ensureFreshOfAnInvalidatedSessionIsNotReportedAsAbsent asserts only isNotEqualTo(ABSENT); the reachable state is deterministically DESTROYED, so assert isEqualTo(State.DESTROYED). F4 - the comment in the renamed race test still says '(plain ABSENT today), not the invalidated probe' although the path now runs the probe and ends in DESTROYED. F5 - the race test can false-positive on an extremely slow machine (store thread must run within 2 s while the probe blocks for 5 s); couple the store start to the blocking probe via a latch instead of relying on timing.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-18 08:17
---
Merged via PR #82 (M4/task-113-bff-probe-tests → main), merge commit 5f1c85e.
---

author: orchestrator
created: 2026-12-18 08:18
---
Merged via PR #82 (M4/task-113-bff-probe-tests → main), merge commit 5f1c85e.
---
<!-- COMMENTS:END -->
