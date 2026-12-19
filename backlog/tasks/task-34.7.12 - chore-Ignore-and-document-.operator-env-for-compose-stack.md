---
id: TASK-34.7.12
title: '[chore] Ignore and document .operator-env for compose stack'
status: Done
assignee: []
created_date: '2026-12-14 11:44'
updated_date: '2026-12-14 11:48'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.7
type: chore
ordinal: 147000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Add .operator-env to .gitignore and document the compose stack operator environment. Required variables are FRONTEND_DB_PASSWORD H2_PASSWORD ARTEMIS_USER ARTEMIS_PASSWORD. Default is H2_USER=sa.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 .operator-env is listed in .gitignore and git check-ignore reports it as ignored
- [x] #2 The compose stack operator environment is documented with the required variables and the H2_USER default
- [x] #3 No secret value is committed
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-14 11:48
---
Warden lane: .operator-env added to .gitignore (check-ignore exit 0). Operator env documented without values in config/operator-env/README.md (readme is governance-owned, so the doc lives under warden-owned config/). Required: FRONTEND_DB_PASSWORD, H2_PASSWORD, ARTEMIS_USER, ARTEMIS_PASSWORD; default H2_USER=sa; FRONTEND_DB_CREDENTIAL derived; IdP secrets via env_file from secrets/idp/. markdownlint exit 0. No commit (host permission).
---
<!-- COMMENTS:END -->
