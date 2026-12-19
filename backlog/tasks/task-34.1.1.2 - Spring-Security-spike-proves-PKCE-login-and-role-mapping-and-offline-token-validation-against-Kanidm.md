---
id: TASK-34.1.1.2
title: >-
  Spring Security spike proves PKCE login and role mapping and offline token
  validation against Kanidm
status: Done
assignee:
  - '@smith'
created_date: '2026-12-12 15:45'
updated_date: '2026-12-18 18:19'
labels: []
milestone: m-4
dependencies:
  - TASK-34.1.1.1
references:
  - docs/SPECS.md
parent_task_id: TASK-34.1.1
type: spike
ordinal: 45000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Spike per `docs/project-start.md` section 3: timeboxed, goal is learning (decision plus short report), not delivery. Spike code is NOT merged; it is discarded or rewritten.

Working area for throwaway artifacts is `.tmp/34.1.1/` in worktree `worktrees/M4/task-34-authentication`; nothing there is committed.

Evidence belongs as a comment on the respective task (`backlog task edit <id> --comment ... --comment-author <agent>`), not as a file under `docs/`.

Kanidm must remain pinned to `1.12.3`: on `master` / 1.13-dev access tokens for OIDC clients become encrypted JWE and no opt-out is merged.

Subtask 2 (smith) depends on subtask 1 (warden): this subtask sets `--dep` to subtask 1.

The real step-ca integration is NOT part of this spike; it comes only in Story 34.7. The spike uses a throwaway certificate.

Role model per human decision: two groups (admin and user), three users (admin, user1, user2) whose usernames match their role.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 A minimal Spring Boot 4.2 client signs in against the Kanidm from subtask 1 with Authorization Code and PKCE and without any unsafe exception.
- [ ] #2 The roles from `id_token` or `userinfo` are mapped to Spring authorities and one role reaches the backend within the 1-second budget of the operator hop.
- [ ] #3 A resource server validates the access token offline via JWKS and the Nimbus version of Spring Boot 4.2 accepts `typ: at+jwt`.
- [ ] #4 The service-to-service path is proven with a concrete token including the question whether the cleanup job needs its own token.
- [ ] #5 The answer to the five spike questions is recorded as a short report in the task comment with command and output as evidence.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 16:03
---
Superseded by the human decision on 2026-12-12: the IdP candidate switched from Kanidm to Rauthy. This Kanidm spike is not executed. The setup findings from the stopped run are reported in the session, not in this task.
---

author: orchestrator
created: 2026-12-15 06:16
---
Closed: Kanidm was ruled out; the spike result is not needed. See TASK-34.9.
---

author: Mensch
created: 2026-12-18 18:19
---
Decision (TASK-50, option A): superseded by ADR-010 (Rauthy instead of Kanidm) - the spike was never executed. Closed as Done.
---
<!-- COMMENTS:END -->
