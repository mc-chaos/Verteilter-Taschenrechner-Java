---
id: TASK-62
title: '[decision] Dependabot scope: security only or also version updates'
status: Done
assignee:
  - Mensch
created_date: '2026-12-14 20:37'
updated_date: '2026-12-14 20:38'
labels: []
dependencies: []
type: task
ordinal: 158000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Vulnerability alerts and automated security fixes are already active on mc-chaos/Verteilter-Taschenrechner-Java. Only a .github/dependabot.yml for version updates is missing. Options: (a) security only, nothing to do; (b) add dependabot.yml for maven and github-actions, weekly, open-pull-requests-limit 5; (c) other ecosystems or schedule. Related: TASK-61.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-14 20:38
---
Decision (human): security + version updates. Add .github/dependabot.yml for maven and github-actions, weekly, open-pull-requests-limit 5.
---
<!-- COMMENTS:END -->
