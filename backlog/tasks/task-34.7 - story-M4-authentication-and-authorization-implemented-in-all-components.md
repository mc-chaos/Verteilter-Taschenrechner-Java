---
id: TASK-34.7
title: '[story] M4 authentication and authorization implemented in all components'
status: Done
assignee: []
created_date: '2026-12-12 15:38'
updated_date: '2026-12-15 15:02'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
  - docs/architecture.md
parent_task_id: TASK-34
type: task
ordinal: 41000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: the implementation of M4 in all components.

Content: IdP in compose, TLS with step-ca and dev CA, authentication and authorization in WebUI and frontend and backend and operator services and the OTLP endpoint, service-to-service included; multi-user history with a schema change; automated tests.

Facts:
- step-ca runs as its own container (smallstep) with JWK provisioner without ACME and short-lived leaf certificates (about 24 h); renewal via 'step ca renew --daemon --exec "nginx -s reload"' inside the webui container; nginx remains the TLS terminator; port 8443 instead of 443 because of cap_drop: ALL.
- Users/roles per the human: Admin, User1, User2.
- The history is today global (ORDER BY id DESC LIMIT 10, FR-18) and becomes per-user.
- IdP candidate: Kanidm as a small alternative to Keycloak; the ADR decides.
- No assignee: the work spans the write areas of smith and warden and prover.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Every component rejects unauthenticated requests and service-to-service calls authenticate
- [x] #2 Role checks are enforced in WebUI and frontend and backend and operator services and OTLP endpoint
- [x] #3 The step-ca container issues leaf certificates and nginx terminates TLS on port 8443
- [x] #4 The IdP runs in compose and the WebUI login uses it
- [x] #5 Each user sees only their own entries and the admin sees the union of the newest ten entries per user
- [x] #6 Automated tests cover authentication and authorization and per-user history
- [x] #7 A user read path of the product rejects a token without a sub claim with HTTP 401 and a test covers this.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 18:33
---
Condition from the devil gate on story 34.1: G5 (story 34.7 covers all components plus schema, OTLP and TLS and may be too large; the split is an open decision for the human). Full text in TASK-34.1.
---

author: backlog
created: 2026-12-12 18:38
---
Review findings from story 34.1: F6 Medium (limit the IdP paths behind nginx), F7 Medium (secret handling), F8 Low (do not disable certificate checking in browser tests). Full text in TASK-34.1.
---

author: backlog
created: 2026-12-12 18:42
---
Review note from story 34.1: I7 does not restrict which process may use the step-ca provisioner key; that is a 34.7 hardening detail. Full text in TASK-34.1.
---

author: backlog
created: 2026-12-12 19:14
---
Devil condition from story 34.2: C3 Medium (execution of the migration decision for rows without an owner). Full text in TASK-34.2.
---

author: backlog
created: 2026-12-12 20:40
---
Devil condition from story 34.2 (re-vote): C12 Low (the migration assigns ownerless entries to admin; retention may delete migrated entries later). Full text in TASK-34.2.
---

author: backlog
created: 2026-12-12 20:44
---
Review finding from story 34.2: R6 Low (migrated entries may be deleted later by per-user retention). Full text in TASK-34.2.
---

author: backlog
created: 2026-12-12 21:11
---
Structure decision of the human on 2026-12-12: this story is split into the eleven tasks 34.7.1 to 34.7.11 with exactly one write area per task. Two points from the split need attention. First, AC5 of this story reads "Each user sees only their own history", which contradicts PDR-001 Q1, where admin sees the entries of all users; proposed rewording: "Each user sees their own entries and the admin view follows the read rule decided in PDR-001." The existing acceptance criteria are not changed automatically. Second, the step-ca provisioner key is mounted in 34.7.1 and used by the renewal daemon in 34.7.2, so the restriction of the key to one process (invariant I7) becomes an interface between two tasks; both scopes name the mount bindingly.
---

author: backlog
created: 2026-12-12 22:06
---
Carry-over from the spikes of story 34.4 into the implementation, recorded 2026-12-12. From TASK-34.4.7: the OIDC authentication extension of the collector is not in the pinned core image otel/opentelemetry-collector:0.167.0; the collector image must change to the contrib distribution 0.167.0 or a custom build. A test asserts the delta of otelcol_receiver_accepted_spans, zero for an invalid token and plus one for a valid token, together with the 401 of the exporter and the unchanged calculation response; otelcol_receiver_refused_spans is not a usable signal. nginx stays the sole entry point and forwards the Authorization header unchanged. From ADR-011: the step-ca configuration itself was never spiked and is proven in this story; without the renewal reload nginx serves an expired certificate. From TASK-34.4.8: the admin API call that sets allowed_resources on the frontend client is part of the bootstrap and must not put credentials into the repository or the image.
---

author: backlog
created: 2026-12-12 22:28
---
Routed from the Devil gate and the Review gate of story 34.4 on 2026-12-12. Devil conditions: D1 — 34.7.1 and 34.7.2 need a verification criterion and a fallback for the never spiked step-ca core: JWK provisioner and renewal daemon with reload (ADR-011:25-49). D2 — 34.7.8 re-proves the collector oidc extension against the pinned contrib tag and against the real IdP JWKS instead of a local one (TASK-34.4.7:60-62). D5 — 34.7.3 implements the admin API bootstrap for allowed_resources idempotently and without credentials in the repository or the image. D7 — 34.7.9 fixes the lifetime and the issuer of the OTLP token and addresses the flooding risk of a collector audience token. Review findings: 34.4-R1 — 34.7 defines the storage of the step-ca provisioner key and the CA password under invariant I7 (ADR-011:28-31). 34.4-R3 — 34.7 verifies that the collector enforces typ at+jwt and rejects an id_token as bearer (ADR-014:32-54). 34.4-R4 — 34.7 pins the step-ca and nginx image versions (ADR-011:35-44).
---

author: backlog
created: 2026-12-12 23:01
---
Routed from the Review gate of story 34.3 on 2026-12-12: review finding 34.3-R1 (Medium). The migration of entries from M1 to M3 must fill status and correlation_id with the values defined in story 34.5, so that migrated rows satisfy FR-44 and can be opened through the result endpoint. Evidence: SPECS.md:118-119 and 217-219.
---

author: backlog
created: 2026-12-13 00:27
---
Routed from the Devil gate of story 34.3 on 2026-12-13: condition 2 of the Devil vote. Before this story starts, the host permissions in .opencode/oh-my-opencode-slim.json must allow the smith lane to edit and write backend/** and frontend/**, including under worktrees/**; docs/workflow.md section 7 and the hook .githooks/hooks/commit-msg/020-role-write-scope already allow it, the host configuration denies it. This is a permission change and needs the express approval of the human; it is not decided yet.
---

author: backlog
created: 2026-12-13 00:30
---
Routed from the Devil gate of story 34.3 on 2026-12-13: condition 1 of the Devil vote. The actuator endpoints /actuator/health and /actuator/info exist in all three services since the merge of main and are not covered by the specification; this story must implement the treatment decided in story 34.5. Evidence: docs/SPECS.md FR-40 and section 10, the three application.yml files.
---

author: backlog
created: 2026-12-13 00:33
---
Routed from the Review gate of story 34.3 on 2026-12-13: review finding 34.3-F3 (Low). An entry with status error must store result null and an error object with only the generic code from FR-38 and FR-39, so that admin never sees an exception message or a stack trace when opening such an entry. Evidence: docs/SPECS.md FR-42, FR-38, FR-39 and section 5.
---

author: backlog
created: 2026-12-13 00:57
---
Routed from the Devil gate of story 34.3 on 2026-12-13: residual permission gap found while closing condition 2. The host permissions of the smith lane in .opencode/oh-my-opencode-slim.json still lack contract/** and pnpm-lock.yaml, although docs/workflow.md section 7 line 245 grants them. Whether these two patterns are needed for the M4 implementation is open; if they are needed, the change needs the express approval of the human. Evidence: .opencode/oh-my-opencode-slim.json smith block, docs/workflow.md line 245.
---

author: backlog
created: 2026-12-13 01:01
---
Closing note from the M4 session on 2026-12-13: the residual permission gap reported earlier is closed. The human approved on 2026-12-13 that the smith lane may additionally edit and write contract/**, worktrees/**/contract/**, pnpm-lock.yaml and worktrees/**/pnpm-lock.yaml. The patterns are committed on the branch M4/task-34-authentication as cb189c2 with the trailer Role: warden, next to commit 3ba0720 for backend/** and frontend/**; the same patterns are entered uncommitted in the main checkout, and the human confirmed the host reload. The effect is project-local.
---

author: orchestrator
created: 2026-12-13 14:44
---
Entered by the backlog lane on behalf of the orchestrator. | Routed from the Devil and Review gates of Story 34.5.
Story 34.7 carries the implementation verification conditions VC-1 to VC-16 of the login design and VC-H1 to VC-H7 of the per-user design. They are proof obligations, not open design conditions. The open design items are entered in TASK-34.6; the implementation duties are entered in TASK-34.7.3, TASK-34.7.5, TASK-34.7.6, TASK-34.7.7, TASK-34.7.9 and TASK-34.7.10.
---

author: orchestrator
created: 2026-12-13 17:33
---
Backlog-lane check (2026-12-13): git diff against the last commit shows AC5 reworded and AC7 added in TASK-34.7, plus the comments block and updated_date. This deviation does not come from the Story 34.6 task-list restructuring. Evidence for AC5: TASK-34.7 comment #7 (author backlog, 2026-12-12 21:11 UTC) records the human structure decision and states that AC5 text Each user sees only their own history contradicts PDR-001 Q1 where admin sees entries of all users, proposes rewording, and notes existing acceptance criteria are not changed automatically. Evidence for AC7: TASK-34.5 comment (author backlog, 2026-12-12 22:06 UTC, carry-over from spikes of story 34.4 into the design) states that token exchange does not guarantee a sub and that a user read path must reject a missing sub explicitly; TASK-34.6 comment #3 (author backlog, 2026-12-12 18:42 UTC) also routes the related N1 note about service tokens without sub on user read paths. No comment in TASK-34.7 documents the actual application of the AC5 rewording or the addition of AC7; the documented rationale predates the working-tree change.
---

author: orchestrator
created: 2026-12-13 17:41
---
Entered by the backlog lane on behalf of the orchestrator; completes the provenance record of comment 17. | Session record of the orchestrator: the rewording of AC5 to Each user sees only their own entries and the admin sees the union of the newest ten entries per user was applied after the human approved it in the session of 2026-12-12, together with the read rule of PDR-001; the earlier proposal in comment 7 is the documented rationale. AC7 A user read path of the product rejects a token without a sub claim with HTTP 401 and a test covers this was added as the acceptance anchor for FR-48 of docs/SPECS.md, which Story 34.3 approved with its gates; the carry-over comment in TASK-34.5 is the documented rationale. Both changes are part of the uncommitted backlog state of the main checkout; committing the backlog branch is owned by another session. No acceptance criterion was changed in this step.
---

author: judge
created: 2026-12-14 20:31
---
Judge-Gate Story TASK-34.7 (M4-Authentifizierung): fail-mit-Auflagen

Alle sieben Story-ACs sind gegen Subtask-Nachweise und Worktree-Realitaet (HEAD 35fcd86, Branch M4/task-34-authentication) belegt; die Auflage J1 betrifft nur die Dauerhaftigkeit eines Nachweises, nicht die Funktion.

AC-Tabelle:
- AC1 belegt: Jede Komponente weist Unauthentifizierte ab, s2s authentifiziert. TASK-34.7.5.1-34.7.5.7 alle ACs [x] (Frontend/Backend/Operator: iss/exp/aud/typ at+jwt/sub, FE-AUD-NEG, BE-AUD-NEG, OP-AUD-NEG; Token-Exchange 34.7.5.6, client_credentials 34.7.5.7); OTLP: TASK-34.7.8 AC1/AC2 (401/delta 0 ohne Token, 200/delta +1 mit OTLP-AT), TASK-34.7.9.1-9.3 [x].
- AC2 belegt: Rollen in WebUI/Frontend/Backend/Operator/OTLP. Admin-Converter-Fix (Commit e526ba3), danach TASK-34.7.10.1-Kommentar #2: bash tests/m4/run.sh EXIT 0, 80 Checks (HIST-2 30er-Union statt 10 eigene). Transport-Lauf TASK-34.7.10.4 #5/#6: EXIT 0, 3/3 PASS inkl. Admin-Union. OTLP-Rolle ueber eigene Audience gemaess Mensch-Entscheid TASK-59 Option (c), dokumentiert Commit c948057; TASK-34.7.8 #4: id_token 401, 'expected audience otlp-collector got [frontend]'.
- AC3 belegt: step-ca + nginx TLS 8443. TASK-34.7.1 und 34.7.2 alle ACs [x], Commits 6c3a8c6 und 6ad3a4d (nginx TLS 8443, Renewal 10001, Serialwechsel ohne Restart im Task-Kommentar belegt).
- AC4 belegt: IdP im Compose, WebUI-Login darueber. TASK-34.7.3.1/3.2/3.3 [x] (Discovery issuer https://localhost:8443/auth/v1/, Bootstrap-Reconcile 0/0, Clients je Workload), TASK-34.7.6.1/6.2 [x] (PKCE-S256-BFF, HttpOnly/Secure/SameSite, RP-Logout), Browserlauf TASK-34.7.10.2 #7: EXIT 0, 7 passed/0 failed gegen https://localhost:8443. Browser-Silent-Refresh (AUTH-REFRESH-CC) ist per Mensch-Entscheid TASK-60 als dropped dokumentiert (TASK-34.7.10.2 #8/#9, Proof auf Unit-Ebene BffSessionServiceTest) - gilt als entschieden.
- AC5 belegt: Pro-User-Historie, Admin-Union der neuesten 10 je User. TASK-34.7.7.1-7.5 alle ACs [x] (Owner aus sub, Migration auf admin-sub, Read-Rule PDR-001, Retention 10/User, admin unbegrenzt); TASK-34.7.10.1 #2 EXIT 0/80 Checks; Transport PARALLEL-ISO-1 gruen (34.7.10.4 #6, Commit bea3f9d).
- AC6 belegt mit Auflage J1: Automatisierte Tests vorhanden und stichprobenartig nachvollzogen: tests/e2e/m4/ und tests/m4/ sind getrackt (git ls-files, EXIT 0); mein Robot-Dryrun tmp/m4browser/venv/bin/robot --dryrun tests/e2e/m4 -> EXIT 0, 23/23 PASS (entspricht letztem Gate); Surefire-Berichte im Worktree: 196 Tests, 0 Failures+Errors (eigene Auszaehlung, einzige Quelle */target/surefire-reports). Harness-Nachweise der Subtasks: tests/m4 136 Checks EXIT 0 (34.7.10.4 #1), Browser 7 PASS (34.7.10.2 #7), Security-Suite TASK-34.7.10.3 #2: bash tests/security/run.sh EXIT 0, CERT 8/OTLP 4/API 7 PASS. Abweichung H2 statt Postgres-Prozedurgrenze: Mensch-Entscheid TASK-57 Option (a), TASK-34.7.3.3 AC2/AC3 entsprechend umformuliert und [x] - gilt als entschieden.
- AC7 belegt: Token ohne sub -> 401 auf User-Read-Path. TASK-34.7.5.1 AC1 (sub Pflicht, sonst 401), TASK-34.7.5 AC4 [x], Testanker TASK-34.7.10.1 AC4/API-4 (Token ohne sub auf /api/history und /api/results/{id} mit 401), grüner Re-Run #2 EXIT 0.

Auflage (einzeln prüfbar):
- J1: Die Security-Suite ist der einzige CERT-Nachweis (Kette/Ablauf 86460 s, Verifikation nie deaktiviert), liegt aber nur untracked im Worktree: `git ls-files tests/security` leer, `git log --oneline -- tests/security` ohne Commit, `git status --short` zeigt `?? tests/security/` bei HEAD 35fcd86. Siegel: tests/security/ (run.sh, cert_telemetry.sh, api_token_checks.sh, README.md, src/) auf Branch M4/task-34-authentication mit Role-Trailer committen, sodass `git ls-files tests/security` nicht leer ist und `git log --oneline -1 -- tests/security` den Commit zeigt. Robot-Artefakte aus dem Judge-Dryrun (output.xml, log.html, report.html, playwright-log.txt - mein Lauf, EXIT 0) und config/.warden-tmp/ nicht mitcommitten.

Keine TODO-Kommentare ohne Task in den geprüften Bereichen gefunden (grep TODO/FIXME in tests/, services/webui, Frontend/Backend-src ohne Treffer). Keine Code-/Testaenderung durch den Judge; Story nicht auf Done gesetzt (das bleibt beim Orchestrator ueber eine Lane, nach J1).

Befehle (Auswahl, Exit-Status): backlog task view TASK-34.7 --plain EXIT 0; Subtask-Statusuebersicht aller TASK-34.7.x EXIT 0 (alle Done ausser der Story selbst In Progress); git log --oneline -15 im Worktree EXIT 0 (HEAD 35fcd86); robot --dryrun (Venv) EXIT 0, 23/23; git status --short EXIT 0 (siehe J1).
---

author: orchestrator
created: 2026-12-14 20:51
---
Devil gate FAIL: see the new bug tasks for B1 and M1-M7 (B1 blocker first).
---

author: orchestrator
created: 2026-12-14 21:46
---
Review gate FAIL: findings tracked as new bug tasks (F1 major, F2-F11 minor).
---

author: judge
created: 2026-12-15 13:46
---
Judge-Gate Re-Vote TASK-34.7 (HEAD 9287272): CONDITIONAL (fail-mit-Auflagen)

Funktional belegt:
- AC1-AC7: Vor-Votum Kommentar judge 2026-12-14 (alle belegt) weiter gueltig; J1 geschlossen: Commit afc5058, git ls-files tests/security = 5 Dateien (tests/security/run.sh, cert_telemetry.sh, api_token_checks.sh, README.md, src/m4/SecurityTokenChecks.java).
- Maven /tmp/opencode/m4-testgate.log (2026-12-15 14:42): BUILD SUCCESS, Tests run 223 = Backend 70 + Frontend 137 + Operator 16, 0 Failures/Errors.
- Security-Suite /tmp/opencode/m4-security.log (14:43): 19/19 PASS (CERT/OTLP 12 + API 7), Exit 0.
- Transport-E2E /tmp/opencode/transport2.log: 3/3 PASS gegen https://localhost:8443 (PARALLEL-ISO-1, DivisionByZero, SOAP-Token-Exchange VC-4), Exit 0.
- Devil-Fixes code-seitig vorhanden: M1 services/webui/app.js:163-170 CSRF-Header bei /api/calculate; B1 podman-compose.yml:78 frontend.conf getrennt von :149 backend.conf, Commit 2b26789; M2 OperatorSecurityTest 6 Tests (401, falsche aud, fehlender Scope, falsches azp, id_token) im Maven-Lauf gruen; M3 frontend/src/main/resources/application.yml:59,91 issuer-uri; M4 BffSessionFilter.java:32-36 DESTROYED -> 401; M5 BffSessionServiceTest 12 Tests gruen (Maven-Lauf); M7/F4 OtlpMintRateLimiter.java:30,52,70 Sweep-Prune unter Lock, Test 5 gruen; M6/F1 ADR-015 accepted (docs/adr/README.md:105, CHANGELOG.md:84, docs/security.md:75), mTLS-Commits 9742180/7158b63/5d19d5f/31d1985/4665e44.
- Review F1-F11: TASK-34.7.21 bis .31 im Backlog Done.
- Keine TODO/FIXME ohne Task: git grep in services/webui, frontend/src, backend/src, tests Exit 1 (kein Treffer).

Auflagen (einzeln pruefbar):
- J2 Backlog-Abschluss der Devil-Tasks: TASK-34.7.13 bis .20 stehen im Haupt-Checkout weiterhin Status To Do, alle ACs ungeprueft, ohne Nachweis-Kommentare (backlog task view je Task). Das widerspricht docs/uebergabe.md bei 9287272 (behauptet Done) und laesst die Devil-Auflagen formal offen. Siegel: je Task ACs per --check-ac abgehakt und Status Done bzw. Nachweis-Kommentar mit Commit-/Log-Verweis eingetragen.
- J3 mTLS-Laufzeit-Artefakt: Der behauptete Lauf (ohne Client-Zertifikat abgelehnt, mit Zertifikat Discovery/Login 200, Session und OTLP 401) liegt in keinem benannten Log vor; Suche in /tmp/opencode/*.log und im Worktree ohne Treffer. transport2.log (3/3) und CERT-4 belegen Server-TLS, nicht die Client-Zertifikat-Pflicht. Siegel: benanntes Log bzw. docs/nachweise/TASK-34.7.20.md mit den vier Ergebnissen und Exit-Status, im Task verlinkt.

Keine Code-/Testaenderung durch den Judge; Story-Status nicht veraendert.
---

author: judge
created: 2026-12-15 14:19
---
Judge-Gate Re-Vote TASK-34.7 (HEAD f88fa0b): PASS

Vorvotum judge 2026-12-15 CONDITIONAL (J2/J3) geprueft; J1 war bereits geschlossen (afc5058). Saemtliche Story-ACs 1-7 jetzt abgehakt (Vorbelege judge 2026-12-14 plus untenstehende Re-Verifikation).

J2 geschlossen: TASK-34.7.13 bis .20 im Haupt-Checkout Done, alle ACs [x], Nachweis-Kommentar #2 je Task. Stichproben gegen HEAD verifiziert:
- .13: Commit fbaa4d8, tests/e2e/m4/login_session.robot neuer Test 'Calculate Button Sends Csrf And Shows The Result' (Klick #calculate, CSRF-Header, 202, Ergebnis 42, Gegenprobe ohne Header 403); Lauf tmp/robot-m4/calculate/output.xml: Test-Status PASS (1/1, 2026-12-15 15:09).
- .14: Commit 1c4ba45; podman-compose.yml cleanup-Service mit eigener cleanup.conf, scripts/idp-init.sh:73-88 migriert Cleanup-Secret aus frontend.conf; Frontend mountet nur noch frontend.conf.
- .15: Commit 22ada5e malformedBearerTokenIsRejected; Surefire OperatorSecurityTest 7 Tests gruen (Operator gesamt 17).
- .16/.18/.19: Governance-Kommentar #1 mit Code-/Testbelegen, Done.
- .17: ACs bewusst auf fail-closed umformuliert und im Task dokumentiert (Kommentar #2, Einspruch im Devil-Gate moeglich); Umsetzung frontend/.../BffSessionService.java:87-92 Session-Zerstoerung bei rolesChanged, Test BffSessionServiceTest.java:95 roleChangeOnRefreshDestroysTheSession gruen (Surefire 12/12). Herabgestufter Admin verliert Zugriff sofort; Re-Login statt Rollenuebernahme in laufender Session — als dokumentierte Abweichung vom urspruenglichen Wortlaut akzeptiert, Devil-Gate entscheidet ueber Einspruch.
- .20: siehe J3.

J3 geschlossen: docs/nachweise/TASK-34.7.20.md in Commit f88fa0b (Role: governance), in TASK-34.7.20 Kommentar #2 verlinkt; 5/5 PASS (Operator ohne Client-Zertifikat TLS-Alert certificate required, Discovery 200, Login 200, /api/session 401, /api/otlp-token 401), Rohlog .tmp/mtls-runtime-proof.log. Das Dokument nennt Commit-Basis 9287272; die spaeteren Commits 1c4ba45/22ada5e/fbaa4d8 aendern die geprueften mTLS-Hops nicht (Secret-Trennung bzw. Tests).

Test-Gate re-verifiziert (Surefire-Berichte im Worktree, eigene Auszaehlung): 224 Tests, 0 Failures/Errors/Skipped (Backend 70 + Frontend 137 + Operator 17; Au etc. enthaelt den neuen Malformed-Test — die im Auftrag genannten 223 sind der Stand vor 22ada5e). Security-Suite /tmp/opencode/m4-security.log: 19/19 PASS (CERT/OTLP 12 + API 7). Transport-E2E /tmp/opencode/transport2.log: 3/3 PASS gegen https://localhost:8443. UI-Test 1/1 PASS (s.o.).

Keine TODO/FIXME ohne Task in services/webui, frontend/src, backend/src, tests/e2e, tests/m4, tests/security (git grep ohne Treffer). Keine Code-/Testaenderung durch den Judge; Story-Status nicht veraendert (Done-Setzung bleibt Orchestrator/Lane nach Devil- und Review-Gate).

Befehle: backlog task view TASK-34.7.13-.20 --plain (alle Done, ACs [x]); git -C worktrees/M4/task-34-authentication log/show fbaa4d8 22ada5e 1c4ba45 f88fa0b; Surefire-Auszaehlung */target/surefire-reports = 224/0/0/0; grep PASS in /tmp/opencode/m4-security.log = 19; transport2.log Exit-Angabe 3/3 PASS; XML-Status des UI-Tests PASS.
---

author: judge
created: 2026-12-15 14:19
---
Korrektur zum Judge-PASS-Kommentar HEAD f88fa0b: Satzteil 'Au etc. enthaelt den neuen Malformed-Test' richtig: Die 224 enthalten den neuen Malformed-Test aus 22ada5e; alle Zahlen und das Votum PASS bleiben unveraendert.
---

author: governance
created: 2026-12-15 15:02
---
Alle Gates grün: Test PASS, Judge PASS, Devil GO, Review PASS (F1 behoben in fbf4420, Restpunkte F2-F9 als Tasks), Dokumentation abgeschlossen.
---
<!-- COMMENTS:END -->
