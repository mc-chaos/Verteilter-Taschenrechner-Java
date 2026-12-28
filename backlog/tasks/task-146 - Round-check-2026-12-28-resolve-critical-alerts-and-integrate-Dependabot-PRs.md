---
id: TASK-146
title: 'Round check 2026-12-28: resolve critical alerts and integrate Dependabot PRs'
status: Done
assignee: []
created_date: '2026-12-28T11:45:13Z'
updated_date: '2026-12-28T12:26:38Z'
field_updated_at:
  status: '2026-12-28T12:26:38.588Z'
  content: '2026-12-28T12:26:38.588Z'
labels: []
dependencies: []
priority: high
type: chore
ordinal: 261000
workflow_history:
  - at: '2026-12-28T11:45:13Z'
    status: To Do
  - at: '2026-12-28T12:26:38Z'
    from: To Do
    status: Done
    checked: {ac: [1, 2, 3, 4, 5]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
RUND-2026-12-28-GH-CHECK: GitHub inspection found three open critical Dependabot alerts for org.apache.tomcat.embed:tomcat-embed-core 11.0.27 (GHSA-hjgg-fgrg-v37h / CVE-2026-118028) in backend, backend/operator-service and frontend, six open Dependabot PRs, and one failed Codacy workflow run caused by an external 503. Spring Boot 4.2.1 manages Tomcat 11.0.30, so merging #120 and #124 resolves the critical alerts.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Dependabot PRs #119-#124 reviewed and merged when green, or rejection documented with reason.
- [x] #2 PR #120 and #124 merged; Tomcat critical Dependabot alerts no longer open.
- [x] #3 Failed Codacy run 52104278531 rerun and result recorded.
- [x] #4 Round report sent to opencode-slim-test with ticket ID RUND-2026-12-28-GH-CHECK.
- [x] #5 Worktree and branch cleaned up.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T12:26:38Z

---

Done via PR #133 (merge 9839a18) and Dependabot merges #119 (0df7a76), #120 (2bc3ccc), #124 (8328a0d); #121/#122/#123 closed as Superseded by #133. Codacy run 52104278531 rerun attempt 2 success. Dependabot API state=open 0, 3 Tomcat alerts state=fixed. Round report RUND-2026-12-28-GH-CHECK sent to opencode-slim-test.

---
<!-- COMMENTS:END -->
