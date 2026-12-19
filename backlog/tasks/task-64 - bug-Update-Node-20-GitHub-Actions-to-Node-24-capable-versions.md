---
id: TASK-64
title: '[bug] Update Node 20 GitHub Actions to Node 24 capable versions'
status: Done
assignee: []
created_date: '2026-12-15 06:49'
updated_date: '2026-12-15 07:06'
labels: []
dependencies: []
type: bug
ordinal: 179000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
GitHub deprecates Node 20: actions/checkout, actions/upload-artifact and github/codeql-action/upload-sarif in the remote workflows (osv-scanner, codacy, devskim, ossar, pmd, veracode) still target Node 20. Update the pinned actions to Node 24 capable versions.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-15 07:06
---
Merged via PR #34 (commit de1f40e).
---
<!-- COMMENTS:END -->
