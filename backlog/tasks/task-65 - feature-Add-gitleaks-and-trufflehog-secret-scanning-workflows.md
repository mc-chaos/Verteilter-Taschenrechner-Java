---
id: TASK-65
title: '[feature] Add gitleaks and trufflehog secret scanning workflows'
status: Done
assignee: []
created_date: '2026-12-15 07:20'
updated_date: '2026-12-16 06:21'
labels: []
dependencies: []
type: feature
ordinal: 180000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The GitHub options secret_scanning_non_provider_patterns and validity_checks are not available for this repo (API 422, no UI toggle). Add CI-based secret scanning with gitleaks (using the existing .githooks/gitleaks.toml) and trufflehog.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-16 06:21
---
Already implemented on origin/main: .github/workflows/gitleaks.yml runs gitleaks with --config .githooks/gitleaks.toml, and .github/workflows/trufflehog.yml runs the pinned trufflehog action (v3.100.1) on the PR/push diff. Both trigger on push to main and pull_request with permissions contents: read, and the last runs are green.
---
<!-- COMMENTS:END -->
