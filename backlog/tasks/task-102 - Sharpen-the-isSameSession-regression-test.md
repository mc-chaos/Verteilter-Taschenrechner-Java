---
id: TASK-102
title: Sharpen the isSameSession regression test
status: Done
assignee: []
created_date: '2026-12-16 10:11'
updated_date: '2026-12-18 07:47'
labels:
  - testing
  - auth
  - m4
dependencies: []
type: task
ordinal: 217000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F1-F3 of TASK-86: F1 - the replacement is built with the same clock values that a wrong refresh would write, so the timestamp assertions cannot fail; use different timestamps and also assert the access token timestamps. F2 - the case 'different subject, same refresh token' is not covered. F3 - the stub assertion lives inside the refresh lambda; record the call explicitly and assert it afterwards so the test cannot silently become vacuous.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: paladin
created: 2026-12-17 19:22
---
Review: PASS (paladin). F1-F3 addressed: replacement timestamps differ from a wrong refresh and access-token timestamps are asserted; new subject-changed/same-refresh-token test is not vacuous (would fail on a mutant ignoring the subject); token calls recorded outside the lambda and asserted with containsExactly. Nothing weakened. Non-blocking hints: F1 - the subject test asserts only token strings, not timestamps of the replacement; F2 - the AND semantics are covered by two tests combined; F3 - presented list is not thread-safe (fine while the test runs synchronously). Test gate: PASS (50 BffSession tests, BffSessionServiceTest 3x green).
---

author: judge
created: 2026-12-18 06:47
---
Judge: PASS – Alle drei Review-Findings F1-F3 aus TASK-86 sind im Diff origin/main..HEAD (0e12e76..b9d20e0, einziger Commit b9d20e0) belegt und geschlossen. F1: In BffSessionServiceTest.java:217-223 hat das Replacement bewusst andere Werte als ein fälschlich angewandter Refresh (IssuedAt=now-900 statt now, ExpiresAt=now+1200 statt now+3600, RecordedAt=now-300 statt now); die Assertions in Zeilen 246-249 prüfen accessTokenIssuedAt, accessTokenExpiresAt, refreshTokenIssuedAt und lastAccessAt. Belegt über BffSession.applyRefresh (BffSession.java:107-124) und recordRefresh (BffSession.java:130-133), die genau now bzw. tokens-Werte schreiben. F2: Neuer Test refreshResultIsDiscardedWhenTheSubjectChangedButTheRefreshTokenDidNot (BffSessionServiceTest.java:252-285) nutzt subject user-2 bei unverändertem Refresh-Token refresh-1; er ist nicht vakuös, da ein Mutant ohne Subject-Vergleich (isSameSession, BffSessionService.java:244-248) applyRefresh auf das Replacement anwenden würde und die Assertions in Zeilen 282-283 (access-new/refresh-1) dann fehlschlagen. F3: presented-Liste wird im Lambda nur befüllt und außerhalb mit containsExactly("refresh-1") geprüft (Zeilen 225/239 und 268/280). Eigene Verifikation: ./mvnw -pl frontend test -Dtest=BffSessionServiceTest im Worktree auf b9d20e0 ausgeführt – Tests run: 33, Failures: 0, Errors: 0, Skipped: 0 (surefire-report vom 18.12. 07:46). Worktree ist clean, keine neuen TODOs. Keine offenen Findings; die nicht-blockierenden Hinweise des Reviews (Timestamps im Subject-Test, AND-Semantik über zwei Tests, nicht thread-sichere Liste) sind keine Abnahmekriterien.
---

author: orchestrator
created: 2026-12-18 07:47
---
Merged via PR #79 (M4/task-34-merge → main), merge commit 034b9ea.
---
<!-- COMMENTS:END -->
