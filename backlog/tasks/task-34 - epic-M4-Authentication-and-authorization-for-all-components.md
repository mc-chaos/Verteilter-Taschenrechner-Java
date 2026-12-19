---
id: TASK-34
title: '[epic] M4 Authentication and authorization for all components'
status: Done
assignee: []
created_date: '2026-12-12 15:37'
updated_date: '2026-12-15 16:10'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
  - docs/PROJECT.md
  - docs/architecture.md
type: task
ordinal: 34000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: every component (WebUI, frontend, backend, operator services and the OTLP endpoint) authenticates and authorizes its callers, service-to-service included. Authorization follows a role model. The system supports real multi-user operation with a per-user history. The IdP runs in the compose setup and the login page of the IdP is accepted. Local TLS runs via a dedicated dev CA.

Context and binding facts:
- Every component authenticates — service-to-service included (WebUI, frontend, backend, operator services, OTLP endpoint).
- Multi-user is intended. The history is currently global (ORDER BY id DESC LIMIT 10, FR-18) and needs a per-user assignment plus a schema change.
- The IdP runs in compose; the login page of the IdP is accepted.
- Authentication and authorization both. Users/roles per the human: Admin, User1, User2. Open for story 1: whether these are three users or three roles and whether Admin sees the history of all users.
- TLS decision of the human: step-ca as its own container (smallstep), JWK provisioner without ACME, short-lived leaf certificates (about 24 h), renewal via 'step ca renew --daemon --exec "nginx -s reload"' inside the webui container; nginx remains the TLS terminator; port 8443 instead of 443 because of cap_drop: ALL.
- IdP candidate: Kanidm as a small alternative to Keycloak; the evaluation is still running and flows into PDR and ADR, not into the structure.
- E2E: both — browser login and API tests with a token.
- The human explicitly approved the start of M4 although M1 through M3 are formally still active in the backlog (exception from the milestone order).
- Cleanup of worktrees, old branches and milestone closures is explicitly not part of this milestone; another session handles it.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Every component — WebUI, frontend, backend, operator services and OTLP endpoint — rejects unauthenticated requests and service-to-service calls authenticate as well
- [x] #2 Authorization follows a documented role model and is enforced in every component
- [x] #3 Multiple users work in parallel and each user sees only the history assigned to them
- [x] #4 An IdP runs in the compose setup and the WebUI login is backed by it
- [x] #5 Local TLS is terminated with leaf certificates issued by a dedicated dev CA
- [x] #6 All eight stories are complete and their results are proven
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 17:38
---
Human decision E1 on 2026-12-12: the story order follows the proposal. Story 34.2 PDR runs in parallel to the IdP spike; then 34.4 ADR; then 34.3 SPEC delta; then 34.5 design; then 34.6 fine concept; then 34.7 implementation; then 34.8 acceptance. The SPEC delta is deliberately placed after the ADR so that interfaces are not rewritten twice.
---

author: backlog
created: 2026-12-12 17:38
---
Human decision E2 on 2026-12-12: the M4 handover is written to docs/uebergabe-m4.md in the M4 branch instead of docs/uebergabe.md because another session maintains docs/uebergabe.md in the main checkout. A separate task transfers the M4 handover into docs/uebergabe.md at the end of the milestone.
---

author: backlog
created: 2026-12-12 20:36
---
Human decision of 2026-12-12 on the Devil conditions of story 34.2: C1 = option B; C2 = option C; C3 = option B. Recorded by the backlog lane.
---

author: backlog
created: 2026-12-12 21:17
---
Human decision of 2026-12-12 on the Devil condition C4 of story 34.2: retention for admin. Per-user retention of the newest 10 entries applies to user1 and user2. The entries of the admin user are not trimmed to 10 and are kept in full. The display stays unchanged at decision C1: the admin view is the union of the newest 10 entries per user, up to 30 rows. Display and retention are two different rules. Recorded by the backlog lane.
---

author: judge
created: 2026-12-15 16:09
---
Judge-Gate Epic TASK-34 (M4 Authentication and authorization): PASS

Geprueft gegen Akzeptanzprotokoll worktrees/M4/task-34-authentication/docs/nachweise/TASK-34.8.md, mTLS-Nachweis docs/nachweise/TASK-34.7.20.md (Worktree M4/task-34-authentication), Judge-PASS zu TASK-34.7 und Statusabfrage per backlog task --plain (34.1 bis 34.8, 34.8.1, 34.9, 34.10 je Done; Folge-Bugs TASK-34.7.13 bis .31 je Done).

AC1 belegt: Jede Komponente lehnt Unauthentifiziertes ab, Dienst-zu-Dienst authentifiziert. TASK-34.8.md:44 (Security 19/19, mTLS 5/5); TASK-34.7.20.md:29-31 Operator ohne Client-Zertifikat mit TLS-Alert abgelehnt, :71-73 /api/session 401, :85-87 /api/otlp-token 401.
AC2 belegt: Rollenmodell dokumentiert und ueberall durchgesetzt. TASK-34.8.md:45 (PDR-001, SPECS FR-40 bis FR-52, Maven 224); TASK-34.7 Judge-PASS task-34.7:217 und :231 (eigene Auszaehlung 224 Tests 0 Failures/Errors, Security 19/19).
AC3 belegt: Mehrere Nutzer parallel, jeder sieht nur zugeordnete Historie (Admin-Union als menschlich entschiedene Ausnahme PDR-001, TASK-34 Kommentare #3/#4). TASK-34.8.md:46 Transport-E2E 3/3 mit PARALLEL-ISO-1; task-34.7:202 3/3 PASS.
AC4 belegt: IdP im Compose-Setup, WebUI-Login darueber. TASK-34.8.md:47 (ADR-010, UI-Test 1/1); TASK-34.7.20.md:43-45 Discovery 200 und :57-59 Login-Seite 200 ueber localhost:8443.
AC5 belegt: Lokales TLS mit Blaettern eigener Dev-CA. TASK-34.8.md:48 (ADR-011, CERT-Pruefungen der Security-Suite, mTLS 5/5); Basis step-ca/root_ca in TASK-34.7.20.md:5-11.
AC6 belegt, jetzt nach Story-Abschluss (Reihenfolge aus TASK-34.8-Judge-Auflage J3 eingehalten, kein Zirkelschluss): Alle acht Stories 34.1 bis 34.8 Done per Statusabfrage; 34.7 alle Gates gruen (task-34.7:247); 34.8 Done mit AC1 bis AC4 abgehakt, Nachtrag TASK-34.8.md:122-150 (Auflage J1), Metriken-Entscheidung TASK-79 Done; 34.8.1 Done mit allen ACs abgehakt (Auflage J2; die Aussage TASK-34.8.md:140-142 zu 34.8.1 ist durch Done-Status und Governance-Kommentar in TASK-34.8 ueberholt).

Fruehere Auflagen: TASK-34.7 J3 geschlossen (task-34.7:229, TASK-34.7.20.md 5/5 PASS); TASK-34.8 J1 bis J3 erfuellt. Keine TODO/FIXME-Treffer in docs/nachweise des Worktrees (grep leer), keine offenen Folge-Bugs 34.7.13 bis .31. Teststand: Maven 224, Security 19/19, Transport 3/3, UI 1/1.

ACs 1 bis 6 werden per --check-ac abgehakt. Keine Statusaenderung des Epics durch den Judge; Schliessen bleibt bei der Lane. Die Nachweisdateien liegen im M4-Branch (Worktree worktrees/M4/task-34-authentication), der Merge nach main folgt nach den Gates.
---

author: governance
created: 2026-12-15 16:10
---
Epic abgeschlossen: Judge PASS für alle sechs ACs (Kommentar #5), Stories 34.1 bis 34.8 und 34.8.1 Done. Merge nach main folgt per PR.
---
<!-- COMMENTS:END -->
