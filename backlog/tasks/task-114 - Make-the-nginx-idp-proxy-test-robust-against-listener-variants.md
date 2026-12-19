---
id: TASK-114
title: Make the nginx idp-proxy test robust against listener variants
status: Done
assignee: []
created_date: '2026-12-17 20:02'
updated_date: '2026-12-18 08:22'
labels:
  - m4
dependencies: []
ordinal: 229000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From the TASK-104 review (PASS, non-blocking F1/F2): F1 - nginx-idp-xff.bats binds listen [::]:8081; in an IPv6-less container nginx aborts with 'socket() [::]:8081 failed (97: Address family not supported by protocol)' and all tests go red although the proxy is correct. Keep only listen 8081; (IPv4 suffices, proxy_pass http://localhost:8081 falls back) or gate the [::] listen behind an availability check. F2 - the concrete 127.0.0.1 assertion (nginx-idp-xff.bats:106-109) is coupled to listen 9443 being IPv4-only; if the public listener becomes dual-stack, curl may hit ::1 first and the failure message would mislead. Optionally also accept ^(127\\.0\\.0\\.1|::1)$ while keeping a single concrete address.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-18 08:22
---
Merged via PR #83 (M4/task-114-nginx-idp-proxy → main), merge commit 898056a.
---
<!-- COMMENTS:END -->
