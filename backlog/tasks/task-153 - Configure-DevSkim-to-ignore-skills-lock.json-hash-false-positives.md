---
id: TASK-153
title: Configure DevSkim to ignore skills-lock.json hash false positives
status: Done
assignee: []
created_date: '2026-12-28T13:13:55Z'
updated_date: '2026-12-28T13:29:44Z'
field_updated_at:
  status: '2026-12-28T13:29:44.551Z'
  content: '2026-12-28T13:29:44.551Z'
labels: []
dependencies: []
priority: high
type: chore
ordinal: 268000
workflow_history:
  - at: '2026-12-28T13:13:56Z'
    status: To Do
  - at: '2026-12-28T13:29:44Z'
    from: To Do
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
DevSkim code-scanning reports DS173237 ('Do not store tokens or keys in source code') for every commit/computedHash hex field in skills-lock.json. Existing 115 alerts on main were manually dismissed as false positives; TASK-150 adds 48 new alerts on PR #137. Configure DevSkim (workflow ignore-globs or .devskim.json) to exclude skills-lock.json so new skill PRs do not fail the devskim code-scanning check. Refs: TASK-150 PR #137.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T13:29:44Z

---

Done via PR #138 (merge 463cf23; commits b9e4fb9 warden, d83cda5 governance). DevSkim workflow ignore-globs includes skills-lock.json (root + glob) alongside .git/bin; DS173237 false positives on lockfile hashes no longer fail devskim code-scanning check; real secret detection remains active repo-wide. Code-scanning devskim green, all checks green.

---
<!-- COMMENTS:END -->
