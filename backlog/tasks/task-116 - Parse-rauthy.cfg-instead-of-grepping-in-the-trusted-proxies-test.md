---
id: TASK-116
title: Parse rauthy.cfg instead of grepping in the trusted-proxies test
status: Done
assignee: []
created_date: '2026-12-17 20:19'
updated_date: '2026-12-18 08:39'
labels:
  - m4
dependencies: []
ordinal: 231000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From the TASK-105 review (PASS, non-blocking F3): cfg_trusted_proxies_active (trusted-proxies-config.bats:60) only detects 'trusted_proxies = ...' at line start (after whitespace). A TOML dotted key (server.trusted_proxies = [...]) or a differently named env alias would not be caught, and the positive control covers only the simple form. Harden the check with an INI/TOML-capable parser (e.g. tomllib) instead of grep.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-18 08:39
---
Merged via PR #86 (M4/task-116-rauthy-cfg-parse → main), merge commit 9995303.
---
<!-- COMMENTS:END -->
