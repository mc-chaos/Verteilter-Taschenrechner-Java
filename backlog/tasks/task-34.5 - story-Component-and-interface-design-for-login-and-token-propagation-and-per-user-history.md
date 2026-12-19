---
id: TASK-34.5
title: >-
  [story] Component and interface design for login and token propagation and
  per-user history
status: Done
assignee:
  - governance
created_date: '2026-12-12 15:38'
updated_date: '2026-12-13 15:18'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
  - docs/architecture.md
parent_task_id: TASK-34
type: task
ordinal: 39000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: the component and interface design for M4.

Content: login flow, session, token propagation over SOAP and JMS, role checks per component, schema extension for the per-user history and the test design.

Facts:
- Every component authenticates, service-to-service included (WebUI, frontend, backend, operator services, OTLP endpoint).
- Authorization via roles Admin and User1 and User2.
- The history is today global (ORDER BY id DESC LIMIT 10, FR-18) and needs a per-user assignment plus a schema change.
- TLS terminates at nginx with step-ca leaf certificates on port 8443.
- E2E covers both browser login and API tests with a token.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The login flow through the IdP is described end to end
- [x] #2 Session handling and token propagation over SOAP and JMS are specified
- [x] #3 Role checks are specified for every component
- [x] #4 The schema extension for per-user history is specified
- [x] #5 The test design names the automated checks for authentication and authorization
- [x] #6 The design fixes the concrete session storage and the token lifetimes and the behaviour on page reload.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 18:33
---
Condition from the devil gate on story 34.1: G3 (browser token for the OTLP endpoint is a design problem) and G4 (ownership check for existing entries). Full text in TASK-34.1.
---

author: backlog
created: 2026-12-12 18:37
---
Review findings from story 34.1: F1 High (server-side ownership rule), F2 High (validate aud and typ), F3 Medium (one client per workload), F4 High (session and refresh constraints), F5 Medium (separate OTLP token). Full text in TASK-34.1.
---

author: backlog
created: 2026-12-12 18:42
---
Review notes from story 34.1: N1 Low (service tokens without sub must be rejected on user read paths and the owner column must be NOT NULL) and N2 Low (write path derives the owner from sub). Full text in TASK-34.1.
---

author: backlog
created: 2026-12-12 19:14
---
Devil conditions from story 34.2: C2 High (the read rule for foreign result entries and timeout entries, including admin), C4 Medium (retention semantics for admin, for orphaned owners and for the dry-run and confirmation of FR-19 and FR-35), C5 Medium (verification condition for the silent refresh), C7 Low (test evidence for the telemetry gap). Full text in TASK-34.2.
---

author: backlog
created: 2026-12-12 20:40
---
Devil conditions from story 34.2 (re-vote): C9 Medium (reconcile invariant I1 with the admin exception on normal entries; timeout entries stay under owner = sub), C4 Medium (retention semantics for admin and for the cleanup job without sub), C5 Medium (verification condition for the silent refresh), C7 Low (test evidence for the telemetry gap), C10 Medium (the fields the read rule needs). Full text in TASK-34.2.
---

author: backlog
created: 2026-12-12 20:44
---
Review findings from story 34.2: R1 Medium (reconcile invariant I1 with the admin read exception; timeout entries stay under owner = sub), R2 Medium (the fields the read rule needs), R3 Low (uniform refusal per caller), R4 Medium (the authorization must be one atomic server-side check on the stored row state; define the behaviour for pending foreign entries, the timeout transition wins), R5 Low (owner filter and admin flag from the token only, with a negative test), R6 Low (verification condition for the silent refresh). Full text in TASK-34.2.
---

author: backlog
created: 2026-12-12 21:11
---
Structure decision of the human on 2026-12-12: this story is split into the tasks 34.5.1 (identity, session, token propagation, role checks) and 34.5.2 (history schema, read rule, retention, test design). All five acceptance criteria of this story can be assigned to one of the two new tasks; AC3 stays visible only in the overall picture of the story across both tasks. The existing acceptance criteria are not changed automatically.
---

author: backlog
created: 2026-12-12 21:17
---
Human decision of 2026-12-12 on retention (Devil condition C4 of story 34.2): admin entries are kept in full, user1 and user2 keep their newest 10. The remaining part of C4 stays open here: how the cleanup job enumerates owners without a sub claim, and the FR-19 and FR-35 semantics for dry-run and confirmation. Full text in TASK-34.2.
---

author: backlog
created: 2026-12-12 22:06
---
Carry-over from the spikes of story 34.4 into the design, recorded 2026-12-12. From TASK-34.4.6: Spring Security 7.2 rejects typ at+jwt with its default validator list; disabling the type check alone is not sufficient, the validator list must be replaced, and iss, exp, the own aud and typ at+jwt must be checked explicitly. RS256 per client is the chosen signature algorithm because it needs no custom decoder; EdDSA needs a custom decoder. From TASK-34.4.8: the exchanged token carries aud=[frontend,backend], so the receiving service must require its own audience to be present and must reject a token without it. The exchange does not guarantee a sub; exchanging a service token keeps sub absent, so a user read path must reject a missing sub explicitly. The exchange works only when allowed_resources is set on the client, which the bootstrap path cannot set; only the admin API can, and without it the IdP answers HTTP 400 invalid_target. Client bootstrap therefore runs through the admin API under the secrets rules of invariant I7. From TASK-34.4.7: the collector extension checks audience but no scope, so the telemetry scope must be enforced at the IdP client. From ADR-013: the concrete session store is still open and belongs to this story. Open from ADR-012: the physical carrier of a token on the SOAP and JMS hops and the concrete audience and scope values per workload.
---

author: backlog
created: 2026-12-12 22:20
---
Correction of the carry-over of 2026-12-12 after a decision by the human on 2026-12-12: the OTLP endpoint is machine-to-machine communication and carries no client scope. The requirement is authentication together with the own audience of the endpoint; a scope is not enforced and not assigned to the telemetry client. The earlier sentence that the telemetry scope must be enforced at the IdP client is superseded by this correction.
---

author: backlog
created: 2026-12-12 22:28
---
Routed from the Devil gate and the Review gate of story 34.4 on 2026-12-12. Devil conditions: D3 — 34.5.1 fixes the physical token carrier on the SOAP hop and on the JMS hop and fixes whether sub crosses from backend to the operator services (ADR-012:73-83 and 106-112). D4 — 34.5.1 fixes the exact expected audience per workload and names the negative test for a token without that audience (ADR-012:58-71). D5 — the admin API bootstrap for allowed_resources is designed under invariant I7 and proven idempotent (ADR-010:91-109 and ADR-012:143-151). D6 — 34.5.1 fixes the concrete session store and the SameSite value and the CSRF protection and the proof for silent refresh and tests logout (ADR-013:52-69). D7 — 34.5.1 fixes the lifetime and the issuer of the OTLP token (ADR-014:41-50). Review findings: 34.4-R2 — narrow the claim in ADR-010:79-84 that ADR-013 and ADR-014 are spike covered. 34.4-R5 — SameSite value and CSRF protection for the session cookie (ADR-013:43-45).
---

author: backlog
created: 2026-12-12 23:01
---
Routed from the Review gate of story 34.3 on 2026-12-12: review finding 34.3-R1 (Medium). FR-45 migrates only the owner of entries from M1 to M3, but those rows have neither status nor correlation_id. After the migration they cannot satisfy FR-44 and cannot be opened through the result endpoint. This story must define the backfill values for status and correlation_id of migrated rows or exclude old rows explicitly; excluding them would contradict PDR-001 C3, so the backfill values have to be defined. Evidence: SPECS.md:118-119 and 217-219.
---

author: backlog
created: 2026-12-13 00:27
---
Routed from the Devil gate of story 34.3 on 2026-12-13: condition 1 of the Devil vote. The merge of main added /actuator/health and /actuator/info to the backend, the frontend and the operator service, while FR-40 requires every component to authenticate and the specification is silent about these endpoints. This story must decide how the actuator endpoints are treated under FR-40 and NFR-14; story 34.7 implements the decision. Evidence: docs/SPECS.md FR-40 and section 10, backend/src/main/resources/application.yml, frontend/src/main/resources/application.yml, backend/operator-service/src/main/resources/application.yml.
---

author: backlog
created: 2026-12-13 00:33
---
Routed from the Review gate of story 34.3 on 2026-12-13: review finding 34.3-F3 (Low). FR-42 lets admin open entries with status error but the specification does not define what such an entry stores; section 5 has no error column. The design must fix that result stays null and that the error object carries only the generic code from FR-38 and FR-39, never an exception message or a stack trace. Evidence: docs/SPECS.md FR-42, FR-38, FR-39 and section 5.
---

author: validator
created: 2026-12-13 12:06
---
Entered verbatim by the backlog lane on behalf of the validator lane which has no backlog CLI. | PASS 2026-12-13 Story 34.5 Design Test-Gate role=validator; checks: step1 git-status+git-log EXIT:0 clean worktree, step2 diff-md EXIT:0 17 files (incl docs/design-login-and-token-propagation.md and docs/design-per-user-history-and-test-design.md; deleted backlog/tasks/task-39 - Record-the-M1-M3-requirements-in-the-traceability-section.md skipped for content checks), step3 markdownlint EXIT:0 no findings, step4 placeholder-grep EXIT:0 hits but only preexisting intentional template markers in docs/adr/README.md docs/pdr/README.md docs/index.md (index states intentional) and no TODO/FIXME/TBD/XXX, step5 line-length-grep EXIT:0 hits but classification adopted from tmp/validator/task-34.5-linelength-classification.log: 101 lines over 80 in 5 files (100 table lines, 0 code blocks, 1 breadcrumb docs/concept-authentication.md:3 with no breakable space), none prose with breakable spaces; binding rule is MD013 line_length 80 tables false code_blocks false per .markdownlint.yaml and markdownlint PASS confirms compliance so no gate violation, step6 file-end EXIT:0 all 16 existing changed md files end with 0a, step7 lychee offline via podman EXIT:0 25 total 25 OK 0 errors for both new design docs, step8 role-check 36 commits 0 violations 0 non-merge commits without Role trailer (1 merge eda6323 without trailer allowed), step9 mvn verify EXIT:0 BUILD SUCCESS 65 tests 0 failures 0 errors 0 skipped; logs: /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.5-step1-status.log /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.5-step1-log.log /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.5-step2-diff-md.log /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.5-step3-markdownlint.log /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.5-step4-placeholders.log /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.5-step5-linelength.log /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.5-step5-linelength-newlines.log /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.5-step6-fileend.log /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.5-step7-lychee.log /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.5-step8-commits.log /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.5-step8-roles.log /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.5-step9-mvn-verify.log /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/tmp/validator/task-34.5-linelength-classification.log
---

author: judge
created: 2026-12-13 12:06
---
Entered verbatim by the backlog lane on behalf of the judge lane which has no backlog CLI. | PASS
TASK-34.5 AC1 PASS Login-Fluss Ende zu Ende mit PKCE S256 und RP-initiated Logout docs/design-login-and-token-propagation.md:76-166
TASK-34.5 AC2 PASS Session-Handling und Token-Weitergabe über SOAP und JMS docs/design-login-and-token-propagation.md:168-247 und docs/design-login-and-token-propagation.md:374-557
TASK-34.5 AC3 PASS Rollenprüfungen je Komponente docs/design-login-and-token-propagation.md:559-644
TASK-34.5 AC4 PASS Schema-Erweiterung für Historie pro Nutzer docs/design-per-user-history-and-test-design.md:61-248
TASK-34.5 AC5 PASS Testdesign mit automatisierten Prüfungen für Authentifizierung und Autorisierung docs/design-per-user-history-and-test-design.md:559-727
TASK-34.5 AC6 PASS Konkreter Session-Speicher, Token-Lebensdauern und Verhalten beim Seiten-Reload docs/design-login-and-token-propagation.md:179-228 und docs/design-login-and-token-propagation.md:127-132
TASK-34.5.1 AC1 PASS Login-Fluss inklusive PKCE und RP-initiated Logout docs/design-login-and-token-propagation.md:76-166
TASK-34.5.1 AC2 PASS Session-Handling und Token-Weitergabe über SOAP und JMS inklusive Verifikationsbedingung für Silent Refresh docs/design-login-and-token-propagation.md:168-247 und docs/design-login-and-token-propagation.md:374-557
TASK-34.5.1 AC3 PASS Rollenprüfungen je Komponente inklusive Admin-Flag aus dem Token und Ablehnung von Service-Tokens auf Nutzer-Lesepfaden docs/design-login-and-token-propagation.md:561-644
TASK-34.5.1 AC4 PASS im Sinne der Entscheidung des Menschen gewertet: eigene Audience otlp-collector erfüllt, Scope-Wortlaut durch Entscheidung vom 2026-12-12 und Bestätigung vom 2026-12-13 überstimmt, kein Client-Scope docs/design-login-and-token-propagation.md:648-666 und docs/adr/ADR-014-authenticated-otlp-endpoint.md:41-47
TASK-34.5.2 AC1 PASS Schema-Erweiterung mit NOT NULL Owner und Owner-Migration docs/design-per-user-history-and-test-design.md:96-248
TASK-34.5.2 AC2 PASS Leseregel für Liste und GET /api/results/{id} nach PDR-001 inklusive Admin-Ausnahme für done und error und Ablehnung fremder timeout-Einträge docs/design-per-user-history-and-test-design.md:301-449 und docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md:280-330
TASK-34.5.2 AC3 PASS Retention pro Nutzer inklusive Dry-Run und Apply docs/design-per-user-history-and-test-design.md:451-531
TASK-34.5.2 AC4 PASS Testdesign mit automatisierten Prüfungen inklusive Zertifikatsprüfungen docs/design-per-user-history-and-test-design.md:559-727 und docs/design-per-user-history-and-test-design.md:672-698
Geroutete Punkte aus Story 34.1:
G3 geschlossen Browser-OTLP-Token-Pfad über authentifizierten Frontend-Endpunkt mit Exchange docs/design-login-and-token-propagation.md:668-717
G4 geschlossen Ownership-Prüfung auf dem Lesepfad inklusive Admin-Sicht und timeout-Einträge docs/design-per-user-history-and-test-design.md:301-449
F1 geschlossen Serverseitige Ownership-Regel als eine atomare Prädikatsabfrage auf der gespeicherten Zeile docs/design-per-user-history-and-test-design.md:359-406
F2 geschlossen Validierung von iss, exp, eigener aud und typ at+jwt mit ersetzter Validatorliste docs/design-login-and-token-propagation.md:249-286
F3 geschlossen Ein OIDC-Client je Workload mit eigener Audience und kleinster Scope-Anzahl docs/design-login-and-token-propagation.md:293-345
F4 geschlossen Session- und Refresh-Beschränkungen mit serverseitigem Refresh und Verifikationsbedingung VC-1 docs/design-login-and-token-propagation.md:168-247 und docs/design-login-and-token-propagation.md:882-890
F5 geschlossen Separater OTLP-Token-Pfad mit eigener Audience docs/design-login-and-token-propagation.md:646-727
N1 geschlossen Ablehnung von Tokens ohne sub auf Nutzerpfaden und NOT NULL Owner docs/design-login-and-token-propagation.md:584-608 und docs/design-per-user-history-and-test-design.md:100-109
N2 geschlossen Owner kommt immer aus dem validierten sub, nie aus Request-Eingaben docs/design-login-and-token-propagation.md:563-569 und docs/design-per-user-history-and-test-design.md:250-263
Geroutete Punkte aus Story 34.2:
C4-Rest geschlossen Job findet Owner aus der owner-Spalte ohne eigenes sub, Dry-Run- und Apply-Semantik nach FR-19 und FR-35 docs/design-per-user-history-and-test-design.md:465-531
C7 geschlossen Telemetrie-Lücke im Test über Metrik otelcol_receiver_accepted_spans sichtbar docs/design-per-user-history-and-test-design.md:705-721
C10 beziehungsweise R2 geschlossen DTO-Felder status, correlationId und owner für die Leseregel docs/design-per-user-history-and-test-design.md:313-320 und docs/design-per-user-history-and-test-design.md:614-615
R3 geschlossen Einheitliche 404-Ablehnung ohne Hinweis auf Existenz der Zeile docs/design-per-user-history-and-test-design.md:384-391
R4 geschlossen Atomare serverseitige Prüfung auf gespeicherter Zeile, fremde pending-Einträge abgelehnt, timeout-Übergang gewinnt docs/design-per-user-history-and-test-design.md:359-449
R5 geschlossen Owner-Filter und Admin-Flag nur aus dem Token mit Negativtest HIST-NEG-PARAM docs/design-per-user-history-and-test-design.md:303-311 und docs/design-per-user-history-and-test-design.md:633-636
Geroutete Punkte aus Story 34.4:
D3 geschlossen Fysischer Token-Träger auf SOAP- und JMS-Hop und sub kreuzt nicht zu Operator-Services docs/design-login-and-token-propagation.md:386-557
D4 geschlossen Exakte Audience je Workload und benannte Negativtests für fehlende Audience docs/design-login-and-token-propagation.md:302-372
D5 geschlossen Admin-API-Bootstrap für allowed_resources unter Invariante I7 als Designfestlegung mit Nachweislast VC-8 in Story 34.7.3 docs/design-login-and-token-propagation.md:729-769 und docs/design-login-and-token-propagation.md:926-931
D6 geschlossen Konkreter Session-Speicher, SameSite Lax, CSRF-Schutz, Beweisbedingung VC-1 für Silent Refresh und Logout-Test VC-10 docs/design-login-and-token-propagation.md:168-247 und docs/design-login-and-token-propagation.md:196-205 und docs/design-login-and-token-propagation.md:939-947
D7 geschlossen Lebensdauer 300 s und globaler Issuer des OTLP-Tokens docs/design-login-and-token-propagation.md:695-701
34.4-R2 geschlossen Spike-Coverage-Behauptung in ADR-010 eng gelesen und unbelegte Punkte benannt docs/design-login-and-token-propagation.md:835-874
34.4-R5 geschlossen SameSite Lax und CSRF-Synchronizer-Token für das Session-Cookie docs/design-login-and-token-propagation.md:188-205
Geroutete Punkte aus Story 34.3:
34.3-R1 geschlossen Backfill-Werte status done und deterministische correlation_id aus der Zeilen-id für migrierte M1-M3-Zeilen docs/design-per-user-history-and-test-design.md:163-221
34.3-F3 geschlossen Gespeicherter Fehlerinhalt: result bleibt null, error_code trägt nur den generischen Code docs/design-per-user-history-and-test-design.md:127-161
Bedingung 1 und 34.3-F2 geschlossen Actuator-Endpunkte unter FR-40: nur status-only health auf internem Management-Port, info nicht exponiert, human decision H1 docs/design-login-and-token-propagation.md:771-833
Prüfung der Entscheidungen des Menschen vom 2026-12-13:
H1 korrekt wiedergegeben docs/design-login-and-token-propagation.md:788-810 und docs/design-login-and-token-propagation.md:982-989
H2 korrekt wiedergegeben docs/design-login-and-token-propagation.md:648-666 und docs/design-login-and-token-propagation.md:990-997
H3 korrekt wiedergegeben docs/design-login-and-token-propagation.md:329-338 und docs/design-login-and-token-propagation.md:998-1001
H4 korrekt wiedergegeben docs/design-login-and-token-propagation.md:471-547 und docs/design-login-and-token-propagation.md:492-507 und docs/design-login-and-token-propagation.md:1002-1014
H5 korrekt wiedergegeben docs/design-login-and-token-propagation.md:212-219 und docs/design-login-and-token-propagation.md:431-434 und docs/design-login-and-token-propagation.md:1015-1018
H6 korrekt wiedergegeben docs/design-login-and-token-propagation.md:675-692 und docs/design-login-and-token-propagation.md:1019-1022
H-H1 korrekt wiedergegeben docs/design-per-user-history-and-test-design.md:184-198 und docs/design-per-user-history-and-test-design.md:216-221 und docs/design-per-user-history-and-test-design.md:771-777
H-H2 korrekt wiedergegeben docs/design-per-user-history-and-test-design.md:419-449 und docs/design-per-user-history-and-test-design.md:778-783
H-H3 korrekt wiedergegeben docs/design-per-user-history-and-test-design.md:481-494 und docs/design-per-user-history-and-test-design.md:784-792
Abzuhakende Kriterien:
TASK-34.5 AC1
TASK-34.5 AC2
TASK-34.5 AC3
TASK-34.5 AC4
TASK-34.5 AC5
TASK-34.5 AC6
TASK-34.5.1 AC1
TASK-34.5.1 AC2
TASK-34.5.1 AC3
TASK-34.5.1 AC4
TASK-34.5.2 AC1
TASK-34.5.2 AC2
TASK-34.5.2 AC3
TASK-34.5.2 AC4
Nicht abzuhakende Kriterien:
Keine
Offene Bedingungen:
Keine offenen Bedingungen für TASK-34.5, TASK-34.5.1 und TASK-34.5.2 in diesem Gate. Die Verifikationsbedingungen VC-1 bis VC-14 in docs/design-login-and-token-propagation.md:876-968 und VC-H1 bis VC-H5 in docs/design-per-user-history-and-test-design.md:729-763 sind Nachweislasten für Story 34.6 und 34.7 und keine offenen Designbedingungen. Der Punkt C8 bleibt ausdrücklich an Story 34.6 geroutet docs/design-per-user-history-and-test-design.md:533-557.
---

author: skeptic
created: 2026-12-13 12:19
---
Entered verbatim by the backlog lane on behalf of the skeptic lane which has no backlog CLI. | Go, 2026-12-13, Rolle skeptic

Steel-Man: Beide Dokumente sind ungewöhnlich diszipliniert. Sie trennen bewiesene Spike-Fakten von Absicht mit Verifikationsbedingung, zitieren Quelle und Zeile, routen offene Punkte an konkrete Stories und halten die Entscheidungen des Menschen vom 2026-12-13 als nicht neu entscheidbar fest. Die Kernkette (Exchange mit erhaltenem sub, Pflicht zur eigenen Audience, Ablehnung ohne sub, uniformes 404, atomares Prädikat, unique correlation_id) trägt. Die Bedingungen unten sind Lücken und verborgene Annahmen, kein Widerspruch zur Richtung.

Abkürzungen: DL = design-login-and-token-propagation.md, DH = design-per-user-history-and-test-design.md.

S1 [High] Gespeicherte Timeout-Zeilen verfallen nie auf 404 (FR-31). DH:394-396.
Problem: FR-31 verlangt 200 mit Status timeout nur für 60 s, danach 404. Das Design liest die gespeicherte Zeile und gibt sie dem Owner unbegrenzt zurück, solange die Zeile existiert; der 60-s-Sweep betrifft nur den In-Memory-Store. Nach dem Sweep bleibt die DB-Zeile und damit der 200-Pfad. Es fehlt eine zeitgebundene Regel oder Löschung für gespeicherte Timeout-Zeilen.
Story: 34.6 (Regel), 34.7 (Umsetzung).

S2 [High] Gespeicherte done-Zeile kann die In-Memory-Timeout-Entscheidung überstimmen. DH:275-299 und DH:431-442.
Problem: Die unique correlation_id entscheidet nur, welcher Insert zuerst landet. Der Backend-Insert erfolgt vor dem Publish, unabhängig davon, ob die Antwort noch im 4-s-Fenster ankommt. Landet der done-Insert vor dem Timeout-Insert (Backend kurz vor 4 s fertig, Antwort verloren oder verspätet), sieht der Nutzer timeout, die Zeile ist aber done, und admin darf sie öffnen. Die Aussage timeout gewinnt gilt nur bei Reihenfolge Timeout zuerst. Es fehlt die Autoritätsregel zwischen aufgelöstem In-Memory-Zustand und gespeicherter Zeile.
Story: 34.6 (VC-H3 schärfen), 34.7.

S3 [Medium] Der MAC deckt den Error-Flag nicht und die Kanonisierung ist offen. DL:492-547 und DL:958-968.
Problem: Die Antwort trägt laut Design Korrelations-ID, Error-Flag und XML-Payload; der MAC geht über Payload und Korrelations-ID. Ein Inhaber von Broker-Credentials könnte das Error-Flag ändern, ohne den MAC zu brechen, und die Semantik der Antwort kippen. Zudem fehlen MAC-Algorithmus, Zeichenkodierung und Längenpräfixierung, also die exakte Bytesemantik, sowie der Konstantzeit-Vergleich.
Story: 34.6 (Algorithmus und Feldliste), 34.7.5.

S4 [Medium] Schlüsselrotation des geteilten JMS-Geheimnisses ist nicht entworfen. DL:492-547 und DL:765-769.
Problem: Das Geheimnis wird als Bootstrap-Secret unter I7 und NFR-29 geführt, aber es gibt kein Rotationsverfahren. Bei Rotation verwirft der Frontend alle noch laufenden Antworten mit dem alten Schlüssel und fällt in den Timeout-Pfad; ohne Übergangsfenster mit zwei Schlüsseln ist jede Rotation ein Ausfallfenster.
Story: 34.5.1 (Nachtrag), 34.6, 34.7.3.

S5 [Medium] Die Ein-Instanz-Grenze des Session-Speichers ist nicht benannt. DL:179-187.
Problem: Der Server-Session-Store liegt im Frontend-Prozess. Neustart beendet alle Sitzungen, das ist gesagt. Nicht gesagt ist, dass M4 genau eine Frontend-Instanz betreibt, und was bei einer zweiten Instanz oder einem Rolling Restart gilt (Sticky Sessions oder gemeinsamer Store). Das ist eine verborgene Annahme, keine benannte Grenze.
Story: 34.5.1 (Nachtrag), 34.6.

S6 [Medium] Die Admin-Union ist auf genau drei Owner hart begrenzt. DH:333-357, DH:465-495.
Problem: LIMIT 30 ist nur bei drei Ownern korrekt. Die Retention hält für einen gelöschten Nutzer dauerhaft zehn Zeilen, und jeder unbekannte sub wird zu einem weiteren Owner. Bei vier Ownern schneidet das äußere LIMIT 30 die Union der neuesten zehn je Owner ab und kann einem Owner seine gesamte Menge nehmen, entgegen FR-18.
Story: 34.6.

S7 [Medium] Retention für unbekannte und gelöschte Owner sowie die Admin-Ausnahme sind unterbestimmt. DH:465-495 und DH:735-740.
Problem: Ein gelöschter Nutzer behält für immer zehn Zeilen, ohne Löschpfad. Die Admin-Ausnahme hängt an genau einem konfigurierten sub. Wird der Admin-Account neu angelegt, verlieren die alten Admin-Zeilen die Ausnahme und werden auf zehn gekappt, obwohl PDR-001 C4 volle Aufbewahrung fordert. Auch ein zweiter Admin-sub gewinnt keine Ausnahme.
Story: 34.6.

S8 [Medium] Fehlerfortpflanzung und Wiederholung des Admin-API-Bootstraps sind nicht konkret. DL:741-769 und DL:926-931.
Problem: Fällt geschlossen ist zugesagt, aber es ist nicht festgelegt, was meldet bedeutet: ob der Compose-Start der davon abhängigen Dienste blockiert wird und ob bei vorübergehend nicht erreichbarer IdP ein Retry mit begrenzter Zahl erfolgt oder der Job endgültig scheitert. Ohne diese Festlegung kann der Exchange-Pfad still kaputt bleiben.
Story: 34.6, 34.7.3.

S9 [Low] Das Testdesign lässt drei Fälle offen, die 34.8 braucht. DH:559-727.
Problem: Es fehlen automatisierte Checks für den Silent Refresh (nur VC-1 in DL), für das 60-s-Verhalten der Timeout-Zeile und für den Fremd-Pending-Lesezugriff eines regulären Nicht-Admin-Nutzers (READ-4 deckt nur admin). Die Multi-User-Parallelisolation ist nach 34.6 geroutet, hängt aber an der Abnahme 34.8.
Story: 34.6.

S10 [Low] Lebensdauern bleiben Designwerte, aber die Sitzungs- und Refresh-Lebensdauer ist gar nicht fixiert. DL:212-228 und DL:891-898.
Problem: 300 s und 3600 s sind als Designwerte unter VC-2 tragfähig. VC-1 prüft den Mechanismus über zwei Abläufe, aber nicht das Zusammenspiel mit einer endlichen Refresh- oder IdP-Sitzungsdauer. Es fehlt mindestens die Aussage, welche IdP-seitigen Werte in 34.7.3 gesetzt werden.
Story: 34.6, 34.7.6.

S11 [Low] Das Flutungsrisiko des Collector-Audience-Tokens ist in 34.5.1 nicht adressiert. DL:695-727.
Problem: D7 verlangt, dass 34.7.9 das Flutungsrisiko eines Collector-Tokens adressiert. Das Design fixiert Lebensdauer und Issuer, benennt aber keine Begrenzung (Rate, Audience, Client-Bindung).
Story: 34.6, 34.7.9.

Tragfähig geprüft und befunden:
- BFF-Entscheidung und Cookie-Attribute für M4; SameSite Lax ist gegenüber Strict begründet, CSRF ist nicht allein auf SameSite gebaut.
- Exchange ist Pflicht, ohne Service-Token-Fallback; die Audience-Tabelle je Workload ist konsistent mit ADR-012 und FR-49, die vier Negativtests sind benannt.
- Ablehnung eines Tokens ohne sub als separate Autorisierungsregel nach der Validierung, konsistent mit dem Spike-Befund.
- OTLP-Pfad mit eigener Audience, ohne Scope, stiller Verfall, Nachweis über otelcol_receiver_accepted_spans; die Abweichung von der AC-4-Wortlaut ist offen benannt und durch H2 bestätigt.
- Actuator-Entscheidung: status-only health auf internem Management-Port, info nicht exponiert, nginx routet nicht, Host veröffentlicht nicht.
- Migration: deterministische UUID je Zeile aus der id, Idempotenz durch Nur-Null-Behandlung, Fail-closed bei fehlendem Admin-sub, kein Löschen und kein Verstecken.
- Leseregel als ein atomares Prädikat mit eindeutiger Zeile, uniformes 404 ohne Existenzhinweis, admin nur für done und error.
- Retention über GROUP BY owner statt hartkodierter Nutzernamen, Admin-Ausnahme über konfigurierten sub; Dry-Run ohne Schreibsperre, Apply in einer Transaktion mit Lock.
- Testebenen und Zertifikatsprüfung (CERT-2 beweist, dass die Prüfung aktiv ist; keine globale Abschaltung) entsprechen testing.md und I8.

Nicht geprüft: HEAD 10e3e43 und der saubere Arbeitsbaum wurden nicht nachgeprüft; ich habe keinen Shell-Zugriff. Alle Aussagen stützen sich auf die gelesenen Dateien.

Nächster sinnvoller Schritt: S1 und S2 in TASK-34.6 vor der Umsetzung der Leseregel schließen, weil sie die Semantik von GET /api/results und die Autorität zwischen In-Memory-Zustand und DB-Zeile betreffen; S3 bis S8 als Bedingungen der jeweiligen 34.6er und 34.7er Tasks eintragen.
---

author: paladin
created: 2026-12-13 12:27
---
Entered verbatim by the backlog lane on behalf of the paladin lane which has no backlog CLI. | PASS 2026-12-13 paladin - HEAD 10e3e43 konnte nicht selbst verifiziert werden, weil diese Lane keine Shell hat.

Votum: PASS mit Auflagen. Kein Befund ist ein Blocker für dieses Gate. F1, F2 und F6 sind vor der Umsetzung in 34.6 und 34.7 zu schließen. Grundlage: die beiden Design-Dokumente im Worktree, SPECS.md, concept-authentication.md, PDR-001, ADR-010 bis ADR-014, architecture.md, uebergabe-m4.md, testing.md sowie die Backlog-Tasks 34.1, 34.5, 34.5.1, 34.5.2, 34.7.5, 34.7.7, 34.7.10 und 34.8. Ein laufendes System, ein IdP oder eine Shell standen nicht zur Verfügung.

Befunde

F1 [Medium] - design-per-user-history-and-test-design.md Zeilen 359 bis 442 (Abschnitte 4.3 und 4.4), frontend CalculationController.java Zeilen 71 bis 83.
Problem: Die Leseregel ist für pending (202) und für timeout (404) explizit, aber nicht für einen fremden done- oder error-Eintrag, der noch im 60-Sekunden-Gnadenfenster des In-Memory-Stores liegt. Der heutige Controller liest zuerst den In-Memory-Store und gibt aufgelöste Einträge an jeden zurück, der die Correlation ID kennt. Eine Umsetzung, die diese Reihenfolge beibehält, würde die Autorisierung in diesem Fenster umgehen. Das ist eine Lücke in der Formulierung, keine bestätigte Schwachstelle.
Änderung: Festschreiben, dass der In-Memory-Store in jedem Status nur dem Owner dient und fremde Aufrufer das uniforme 404 erhalten, oder dass aufgelöste Zustände ausschließlich über das gespeicherte Zeilenprädikat gelesen werden. READ-1 muss ausdrücklich innerhalb des Gnadenfensters laufen.
Story: 34.6 und 34.7.7, Test in 34.7.10.

F2 [Medium] - design-login-and-token-propagation.md Zeilen 267 bis 272, 681 bis 687 und 133 bis 138; concept-authentication.md Zeilen 194 bis 199 (I5).
Problem: Das Design lässt fremde Audiences im Token zu und stützt sich für den Backend-Tausch auf aud=[frontend,backend]. Beim OTLP-Tausch ist damit zu erwarten, dass das Browser-Token weiterhin frontend enthält und vom Frontend als Bearer-API-Token akzeptiert wird. Es wäre dann faktisch auch ein API-Token und überlebte einen Logout für seine Laufzeit. Annahme: Rauthy ersetzt die Audience-Liste beim Tausch nicht. Ersetzt sie sie, entfällt der Befund.
Änderung: Exakte Audience frontend für Frontend-Bearer-Tokens fordern oder frontend beim OTLP-Tausch entfernen oder Tokens mit otlp-collector am Frontend ablehnen; einen negativen Test ergänzen.
Story: 34.7.5 und 34.7.9.

F3 [Low] - ADR-012 Zeilen 66 bis 68 gegen design-login-and-token-propagation.md Zeilen 636 bis 644.
Problem: ADR-012 sagt, das Backend setze owner = sub durch und wende die Admin-Regeln von PDR-001 serverseitig an. Das Design sagt, das Frontend sei die einzige Komponente, die das Admin-Flag braucht, und im Backend gebe es keine Admin-Operation.
Änderung: Entweder die Formulierung in ADR-012 präzisieren (der Dienst mit dem Lesepfad) oder im Design ausdrücklich festhalten, dass die Admin-Regel im Frontend liegt und das Backend sub nur für die Attribution nutzt.
Story: 34.5.1 Doku-Lane, 34.6.

F4 [Low] - design-login-and-token-propagation.md Zeilen 492 bis 540; backend ReplyPublisher.java Zeilen 36 bis 44.
Problem: Die MAC deckt Payload und Correlation ID, aber nicht das boolesche error-Property. Ein Angreifer mit Broker-Zugriff könnte das Property ohne MAC-Bruch umschalten, wenn das Frontend es statt des signierten Payloads auswertet. Zudem sind MAC-Algorithmus, Schlüssellänge und konstantzeitiger Vergleich nicht festgelegt.
Änderung: Alle ausgewerteten Properties in die MAC-Eingabe aufnehmen oder den Status ausschließlich aus dem signierten Payload ableiten; HMAC-SHA256 und konstantzeitigen Vergleich festschreiben.
Story: 34.7.5.

F5 [Low] - design-per-user-history-and-test-design.md Zeilen 250 bis 263 und 414 bis 418 gegen design-login-and-token-propagation.md Zeilen 133 bis 138.
Problem: Das Pending-Entry wird an die Session-sub gebunden, obwohl das Frontend auch Bearer-Clients ohne Session akzeptiert.
Änderung: Die validierte Principal-sub (Session oder Bearer) formulieren.
Story: 34.6 und 34.7.7.

F6 [Medium] - design-per-user-history-and-test-design.md Zeilen 275 bis 299; SPECS.md Zeilen 57 bis 59.
Problem: Das Frontend schreibt Timeout-Zeilen in H2, obwohl die Spezifikation es als H2-Reader führt und das Backend der Schreiber ist. Das erweitert die DB-Rechte des Frontends und lässt es bei Kompromittierung Zeilen mit beliebigem Owner anlegen.
Änderung: Die Timeout-Zeile durch das Backend oder einen Backend-Sweep schreiben oder die Frontend-DB-Rolle auf einen eng begrenzten Insert beschränken und die Architekturänderung dokumentieren.
Story: 34.6 und 34.7.7.

F7 [Low] - design-login-and-token-propagation.md Zeilen 465 bis 547 gegen ADR-012 Zeilen 41 bis 42.
Problem: ADR-012 sagt, Hops ohne Nutzerbezug tragen das Service-Token der aufrufenden Workload. Der JMS-Rückhop trägt nach H4 gar kein Token, sondern Broker-Credentials plus MAC.
Änderung: Die Ablösung der ADR-Regel für diesen Hop explizit festhalten oder ADR-012 ergänzen.
Story: 34.5.1 Doku-Lane.

F8 [Low] - design-per-user-history-and-test-design.md Zeilen 465 bis 494 und 735 bis 740.
Problem: Die Admin-Ausnahme hängt an einem konfigurierten sub. Ein falscher Wert führt dazu, dass Admin-Zeilen wie fremde Zeilen auf 10 gekürzt werden; fail closed ist nicht als Abbruch ohne Löschung definiert.
Änderung: Bei fehlendem oder nicht zur IdP-Admin-Identität passendem Wert den Apply-Lauf ohne Löschung abbrechen und den Wert vor dem Löschen verifizieren.
Story: 34.7.3 und 34.7.7.

F9 [Low] - design-per-user-history-and-test-design.md Abschnitt 7 gegen design-login-and-token-propagation.md VC-4 und VC-14 (Zeilen 904 bis 914 und 958 bis 968).
Problem: Für SOAP-Carrier und JMS-MAC gibt es Verifikationsbedingungen, aber keinen benannten automatisierten Check im Testdesign; die Abnahme in 34.8 braucht diese Belege.
Änderung: Checks ergänzen oder ausdrücklich an 34.7.10 verweisen.
Story: 34.6 und 34.7.10.

F10 [Low] - design-login-and-token-propagation.md Zeilen 648 bis 666 gegen TASK-34.5.1 Zeile 30.
Problem: Das Abnahmekriterium 4 verlangt einen eigenen Scope; das Design setzt keinen Scope und stützt sich auf den Mensch-Kommentar in TASK-34.5.1. Der Kriterientext bleibt unverändert.
Änderung: Kein Designfehler. Der Judge muss den Kommentar als maßgebliche Lesart anerkennen; ich vermerke es, damit die Abweichung nicht als offener Punkt verloren geht.
Story: 34.5.1.

Geprüft und tragfähig

- Token-Validierung: iss, exp, eigene aud und typ at+jwt; der Austausch der Default-Validator-Liste ist explizit gefordert, Offline-JWKS ist berücksichtigt, id_token wird als Bearer abgelehnt. Die Collector-Typ-Prüfung ist korrekt als offene VC-7 ausgewiesen.
- Audience-Prüfung: Die Tabelle pro Workload, die Pflicht zur eigenen Audience und die vier negativen Tests FE-AUD-NEG, BE-AUD-NEG, OP-AUD-NEG und OTLP-AUD-NEG sind nachvollziehbar. Die Koexistenz mehrerer Audiences entspricht ADR-012; daraus folgt lediglich F2.
- Ablehnung ohne sub: Die Trennung von Validierung und Autorisierung, die 401-Ablehnung auf Lese- und Schreibpfaden und die NOT-NULL-Owner-Spalte sind konsistent mit FR-48, N1 und N2.
- Session und CSRF: Server-seitiger Store, opaker Cookie mit HttpOnly, Secure, SameSite=Lax und Path=/, Synchronizer-Token auf allen zustandsändernden Requests, Bearer-Pfade ohne CSRF, Logout mit id_token_hint und festem Redirect. Silent Refresh ist korrekt nur als Absicht mit VC-1 formuliert.
- SOAP-Hop: Austausch statt Weiterleitung des Nutzer-Tokens, Transport-Header statt SOAP-Body oder SOAP-Header, Validierung vor dem Endpoint, kein Service-Token-Fallback. Das entspricht FR-50 und ADR-012.
- Operator-Hop: Service-Token per client_credentials, Autorisierung über Audience, Scope und zugewiesenes azp, keine sub-Auswertung. H3 ist als Mensch-Entscheidung dokumentiert.
- JMS-Rückhop: kein Nutzer-Token im Broker, getrennte Broker-Credentials, MAC über Payload und Correlation ID, Replay-Begrenzung über eindeutige Correlation ID, 4-Sekunden-TTL und Verwerfen in den Timeout-Pfad. Die Restrisiko-Formulierung ist ehrlich; F4 und F7 sind Ergänzungen.
- Geteiltes Geheimnis unter I7 und NFR-29: Umgebung oder unversionierter read-only Mount, nicht im Repository, Image, Log oder in gespeicherten Zeilen. Das ist tragfähig; die MAC-Details sind F4.
- Admin-API-Bootstrap: Reihenfolge, Inhalt frontend zu backend und otlp-collector, Idempotenz als VC-8, Credential unter I7, Abbruch bei Fehlschlag. Kein Repo- oder Image-Geheimnis.
- Browser-OTLP-Token: eigener Endpunkt über die authentifizierte Session, CSRF-Schutz, kurzlebig, nur im Speicher, Erneuerung zur Halbwertszeit und bei 401, stilles Verwerfen mit Metrik-Nachweis. Die Scope-Abweichung ist durch die Mensch-Entscheidung gedeckt (F10). Die Audience-Überlappung ist F2.
- Actuator: status-only health auf einem internen Management-Port, info nicht exponiert, keine nginx-Route, keine Host-Veröffentlichung. H1 ist dokumentiert; die Ausnahme zu FR-40 wird ausdrücklich benannt.
- Schema und Migration: owner NOT NULL, status, correlation_id unique, error_code, nullable result, deterministische UUIDs für Altzeilen, idempotente Reihenfolge, Fail-loud bei verbleibenden Nullen. Das entspricht FR-42 bis FR-45 und PDR-001 C3.
- Leseregel: Owner nur aus sub, Admin-Flag nur aus dem validierten Rollen-Claim, ein atomares Prädikat, uniformes 404 für unbekannt, fremd und fremd-timeout, pending nur im Speicher, Timeout-Übergang gewinnt. Das ist die stärkste Passage der beiden Dokumente; nur der In-Memory-Aufgelöst-Pfad ist F1.
- Retention: neueste 10 für jeden Nicht-Admin-Owner, Admin vollständig, Enumerierung aus der owner-Spalte, keine sub-Abhängigkeit des Jobs, Dry-run ohne Lock, Apply mit Bestätigung und Sperre. C4 und FR-19 sind eingehalten; die Admin-sub-Quelle ist F8.
- Testdesign: Login, Session, Logout, Reload, API-Token, Multi-User-Isolation, Leseregel inklusive pending und timeout, Migration, Retention, Zertifikatskette und Ablauf, Telemetrie-Metrik. Die Abdeckung trägt die Abnahme in 34.8 weitgehend; F9 nennt die Lücke.
- Die drei gerouteten Dokumentbefunde in Abschnitt 10 des zweiten Dokuments sind korrekt beschrieben: uebergabe-m4.md Zeilen 422 bis 424 widerspricht PDR-001 C4 und FR-19; SPECS.md Zeilen 214 bis 224 fehlt die Fehlerspalte und die Nullbarkeit von result; SPECS.md Zeile 223 nennt pending nicht, obwohl Abschnitt 4 es als 202 kennt.
- Die zitierten Code-Zeilen, die ich geprüft habe, stimmen: PendingResults.java 34 bis 40, 41 bis 44, 53 bis 61, 63 bis 65, 111 bis 115, 116 bis 121, 124 bis 128 und 144 bis 151; CalculationController.java 55, 58 bis 61 und 71 bis 83; schema.sql 1 bis 10; CalculationEndpoint.java 103 bis 111; CalculationRepository.java 16 bis 23; HistoryRepository.java 18 bis 27; ReplyPublisher.java 36 bis 44; CleanupCli.java 103 bis 131 und 159 bis 196.
- Die Mensch-Entscheidungen H1 bis H6 und H-H1 bis H-H3 sind in den Dokumenten vollständig und widerspruchsfrei wiedergegeben.

Anmerkung ohne Befundcharakter: Die statische WebUI bleibt unauthentifiziert. FR-40 nennt die WebUI, und das Design dokumentiert diese Lesart nicht als Ausnahme (anders als beim Actuator). Da die Shell keine Daten enthält und alle API-Pfade geschützt sind, werte ich das als Interpretation, nicht als Befund; eine explizite Notiz in 34.6 wäre dennoch hilfreich.

Nicht prüfbar

- HEAD 10e3e43, der Branch-Zustand, der saubere Arbeitsbaum und die 36 Commits vor main: keine Shell in dieser Lane.
- Laufendes System, echter IdP, Collector, Artemis, H2, Zertifikatskette und step-ca.
- Das Audience-Verhalten von Rauthy beim Tausch (Grundlage der Annahme in F2).
- Die Unterstützung der Window-Funktion durch H2 2.5.252 (VC-H2).
- Spike-Artefakte und die Kommentare der Tasks 34.1.1.3, 34.1.1.4, 34.4.6, 34.4.7 und 34.4.8; ich stütze mich auf die Dokumente, die sie zusammenfassen.
- Dateien, die ich nicht gelesen habe und deren Zeilenzitate ich daher nicht geprüft habe: application.yml der drei Dienste, README.md 120 bis 124, calculator.wsdl 24 und 49, OperatorController.java 21 bis 24, CalculationService.java 38 bis 45, ApiModels.java 26, CleanupCliTest.java 94 bis 127, testing.md 186 bis 198, workflow.md 236 bis 249, docs/index.md.
- Der Backlog-Zustand über die CLI und eine mögliche Abweichung zwischen Worktree- und Haupt-Checkout-Dokumenten.
---

author: orchestrator
created: 2026-12-13 14:10
---
Entered by the backlog lane on behalf of the orchestrator; records the decision of the human of 2026-12-13. | Decision of the human of 2026-12-13 on the two confirmation points of the design for TASK-34.5.2. Verbatim answer of the human: F6: Empfehlung: OK; S6: OK. F6: the frontend writes the timeout row for its own correlation ID and may supersede a prior backend done or error row for that correlation ID to timeout within the same transaction (status timeout, result null, resolved_at at the expiry decision). The frontend database role is limited to exactly this one write transaction: no delete, no free owner choice, no other update; all other writes stay with the backend. Rejected alternative: the backend or a sweep writes the timeout row. S6: the outer LIMIT 30 is dropped; only the cap of ten entries per owner remains. With exactly three owners that is at most 30 rows. Rejected alternative: keep LIMIT 30 and document the three-owner assumption as the limitation boundary. Both decisions as recommended in section 10 of docs/design-per-user-history-and-test-design.md; the labels F6 and S6 are retained for traceability to the gate votes of skeptic and paladin.
---

author: orchestrator
created: 2026-12-13 14:10
---
Entered by the backlog lane on behalf of the orchestrator; records the decision of the human of 2026-12-13. | Decision of the human of 2026-12-13 on the two confirmation points of the design for TASK-34.5.2. Verbatim answer of the human: F6: Empfehlung: OK; S6: OK. F6: the frontend writes the timeout row for its own correlation ID and may supersede a prior backend done or error row for that correlation ID to timeout within the same transaction (status timeout, result null, resolved_at at the expiry decision). The frontend database role is limited to exactly this one write transaction: no delete, no free owner choice, no other update; all other writes stay with the backend. Rejected alternative: the backend or a sweep writes the timeout row. S6: the outer LIMIT 30 is dropped; only the cap of ten entries per owner remains. With exactly three owners that is at most 30 rows. Rejected alternative: keep LIMIT 30 and document the three-owner assumption as the limitation boundary. Both decisions as recommended in section 10 of docs/design-per-user-history-and-test-design.md; the labels F6 and S6 are retained for traceability to the gate votes of skeptic and paladin.
---

author: skeptic
created: 2026-12-13 14:39
---
Entered verbatim by the backlog lane on behalf of the skeptic lane which has no backlog CLI. | skeptic, 2026-12-13, vote: Go (re-vote on S1 to S11 after the revision of both design documents).

Abbreviations: DL = design-login-and-token-propagation.md, DH = design-per-user-history-and-test-design.md. Line numbers refer to the worktree state I was given.

S1 - Status: closed.
Evidence: DH:440-443 binds the grace inside the atomic predicate: owner = :sub AND (status <> timeout OR resolved_at >= :now - INTERVAL 60 SECOND). DH:456-471 states that resolved_at is the age base, that the 60 s grace is checked in the same predicate with a server-bound :now, and that after the grace every caller, owner included, gets the uniform 404 while the row stays for listing and retention. VC-H6 at DH:922-929 and the test READ-TIMEOUT-GRACE at DH:855-860 carry it.
Routing: none.

S2 - Status: closed.
Evidence: DH:304-324 fixes the authority rule: the frontend timeout decision wins over any stored row for the same correlation ID in both insert orders; the expiry transaction inserts the timeout row and, on a unique conflict, supersedes that single row to timeout. VC-H3 at DH:903-912 names both orders and the expected result, and DH:977-989 records the human decision F6 that the frontend may overwrite a prior done or error row in that one transaction.
Residual (routed, not a new finding): the restriction that the frontend database role may write only its own correlation IDs is application-level; story 34.7.7 must verify that the role cannot update rows outside those IDs. Routing: 34.7.7, role configuration to warden.

S3 - Status: closed.
Evidence: DL:40-49 fixes HMAC-SHA256 over a canonical UTF-8 encoding with a length prefix per field and constant-time verification; DL:529-540 signs every field the frontend evaluates, explicitly correlation ID, error-flag property and XML payload, in a fixed field order. VC-14 at DL:1036-1051 includes the flipped error flag as its own negative case.
Routing: none.

S4 - Status: closed.
Evidence: DL:551-564 designs the rotation with two separately provisioned key slots, the backend signing with the new key and the frontend accepting old and new during a window tied to the 4 s reply TTL plus the consumer window. VC-15 at DL:1052-1060 proves rotation without an outage window.
Routing: none.

S5 - Status: closed.
Evidence: DL:206-211 states the single-instance boundary explicitly: M4 operates exactly one frontend instance, a second instance or rolling restart would require sticky sessions or a shared store and is not part of M4, and story 34.6 records the operating assumption.
Routing: none (34.6 records it).

S6 - Status: closed.
Evidence: DH:384-396 removes the outer LIMIT 30 and keeps only the per-owner cap of ten; DH:407-417 justifies it (with a fourth owner an outer limit could cut one owner's whole set); DH:990-996 records the human decision S6; VC-H2 at DH:897-902 and HIST-2 at DH:725-727 are aligned.
Routing: none.

S7 - Status: partially closed.
Evidence: DH:587-593 decides that unknown or deleted owners are ordinary non-admin owners, protected by the same newest-10 cap, with no separate deletion path; DH:582-586 and DH:619-623 make retention fail closed when the configured admin sub is missing or unverifiable; VC-H1 at DH:887-896 carries it.
Missing: DH:591-593 explicitly routes to story 34.6 the question whether a newly created admin account or a second admin sub changes the exemption. Routing: 34.6.

S8 - Status: open.
Evidence: DL:807-847 is unchanged in substance. It states only that the step fails closed and that story 34.7.3 reports failure instead of starting services with a silently broken exchange path. It does not say which service starts are blocked, nor whether a transiently unreachable IdP at start is retried with a bound. VC-8 at DL:1004-1009 still covers only idempotence, successful exchanges, the invalid_target refusal and secret handling.
Missing: concrete failure propagation (compose dependency) and retry semantics. Routing: 34.6 task, implementation in 34.7.3.

S9 - Status: partially closed.
Evidence: DH:846-879 adds AUTH-REFRESH-CC, READ-TIMEOUT-GRACE, READ-PENDING-REG, SOAP-CARRIER-CC and JMS-MAC-CC, so the silent refresh, the 60 s stored-timeout grace and the foreign pending read by a regular user are now automated checks.
Missing: concurrent multi-user isolation is still routed unchanged to story 34.6 (DH:664-670), and the acceptance of 34.8 depends on it. Routing: 34.6.

S10 - Status: open.
Evidence: DL:244-252 still fixes no numeric session or refresh lifetime and names the IdP-side values only as part of the 34.7.3 bootstrap. VC-2 at DL:969-976 is unchanged and covers only the exchange and service-token lifetimes.
Missing: the actual IdP-side session and refresh values and the interaction of VC-1 with a finite IdP session. Routing: 34.6 task, values in 34.7.3, proof in 34.7.6.

S11 - Status: open.
Evidence: DL:773-795 fixes lifetime and issuer of the OTLP token only; there is no flooding or rate bound for the collector-audience token.
Missing: a named mitigation for the flooding risk that D7 assigns to 34.7.9. Routing: 34.6 task, mitigation in 34.7.9.

Sufficiency: the conditions from my original vote are sufficient to proceed into stories 34.6 and 34.7, provided the still-open S8, S10 and S11 and the routed remainders of S7 and S9 are entered as 34.6 tasks. Every High condition (S1, S2) is closed. The remaining items are Low or Medium, none blocks the design direction, and the revision created no new gap beyond the residual noted under S2.

Commit state: I could not verify the commit state (335ce94, bb89960, b58abb6, 10e3e43) because this session has no shell. This vote rests on reading the two documents in the worktree as provided.
---

author: paladin
created: 2026-12-13 14:42
---
Entered verbatim by the backlog lane on behalf of the paladin lane which has no backlog CLI. | Role: paladin
Date: 2026-12-13
Vote: PASS - follow-up review of findings F1 to F10 only; no new gate.

F1 - CLOSED.
Evidence: design-per-user-history-and-test-design.md lines 496-511, 730-735, 930-935. The in-memory store now serves its owner only in every status; a foreign caller, admin included, gets the uniform 404 for a resolved entry inside the grace window; READ-1 runs inside the grace window for exactly this reason; VC-H7 owns the proof.
Routing: none needed. 34.7.7 and 34.7.10 discharge VC-H7.

F2 - CLOSED for the design gate.
Evidence: design-login-and-token-propagation.md lines 65-72, 147-156, 291-301, 751-765, 1061-1067. The frontend bearer path demands exactly audience frontend and rejects any token carrying otlp-collector; the unverified Rauthy audience behaviour is marked as an assumption and carries the named negative test FE-OTLP-NEG under VC-16. The security property no longer depends on the exchange outcome.
Assessment: this is sufficient for a design gate. I do not require a further design change before implementation, but VC-16 with FE-OTLP-NEG must be discharged in 34.7.5 and 34.7.9 before acceptance.

F3 - PARTIALLY CLOSED.
Evidence: design-login lines 693-708. The design now states that the admin read rule is enforced in the frontend, that the backend uses sub only for attribution, and that ADR-012 states this more broadly; the precision is routed to the documentation lane of story 34.5. ADR-012 itself is still unchanged.
Routing: documentation lane of 34.5 must correct ADR-012 lines 66-68.

F4 - CLOSED.
Evidence: design-login lines 43-50, 529-550, 1036-1051. HMAC-SHA256 with a key of at least 256 bit over all evaluated fields including the error flag, fixed field order, UTF-8 with a length prefix per field, constant-time comparison without partial acceptance, and a flipped-error-flag negative case in VC-14.

F5 - CLOSED.
Evidence: design-per-user lines 278-283 and 489-495. The pending entry is bound to the validated principal sub, from the BFF session or from a bearer token, never from request input.

F6 - CLOSED by human decision.
Evidence: design-per-user lines 304-348 and 977-989. The human confirmed the recommendation. The frontend timeout write and the supersede of a prior done or error row are bounded to the one timeout transaction.
Residual: ordinary H2 grants cannot enforce own correlation IDs or no free owner choice. The enforceable mechanism is a warden duty in 34.7.7 and should be named there.

F7 - PARTIALLY CLOSED.
Evidence: design-login lines 494-506. The design records that H4 replaces the ADR-012 service-token rule for this hop and routes a supplement to the documentation lane of 34.5. ADR-012 is still unchanged.
Routing: documentation lane of 34.5.

F8 - CLOSED.
Evidence: design-per-user lines 582-586, 619-623, 887-896. An apply run aborts before the first deletion and deletes nothing when the configured admin sub is missing or cannot be verified against the IdP admin identity; VC-H1 owns the proof.

F9 - CLOSED.
Evidence: design-per-user lines 846-879. SOAP-CARRIER-CC and JMS-MAC-CC are added with their expected results, and both are expressly checked in 34.7.10.

F10 - PARTIALLY CLOSED.
Evidence: design-login lines 712-730 and 1089-1096; the TASK-34.5.1 comment records that AC4 is read as own audience without a client scope and that the criterion text itself is not changed. The deviation is documented, but the literal criterion remains unmet.
Routing: the judge gate of 34.5.1 must accept the recorded human comment. No design change remains.

Static WebUI note: the statement from my earlier observation is now in design-login lines 88-93; it records the interpretation of FR-40 and routes the specification note to the documentation lane of 34.7.

New findings created by the revision:

N1 [Low] - Missing field values for the frontend timeout row.
Evidence: design-per-user lines 304-337. The insert names the owner, result null and resolved_at; the supersede names status, result and resolved_at. It does not name a, b, operator (all NOT NULL in the table of section 2.2) or error_code. The insert or update would fail or leave a stale error code.
Routing: 34.6 and 34.7.7 must fix these values.

N2 [Low] - The owner-only in-memory rule also refuses admin a foreign done or error entry during the 60 s grace window.
Evidence: design-per-user lines 496-511. FR-42 permits that read, and a done or error entry cannot transition to timeout because resolve cancels the timeout task. The over-restriction is fail-closed but contradicts the design's own rationale that the stored predicate admits admin once resolved.
Routing: 34.6 and 34.7.7 should serve done and error through the stored predicate or admit admin for a locked done or error snapshot.

Statement: the findings from the original vote are adequately addressed before implementation. F1, F2, F4, F5, F6, F8 and F9 are closed; F3, F7 and F10 have documentation or judge-gate remainders, not design blockers; several implementation verification conditions (VC-16, VC-H1, VC-H2, VC-H6) remain with 34.7. N1 and N2 are low and belong to 34.6 and 34.7.7. I see no blocker for starting stories 34.6 and 34.7.

Commit state: I could not verify HEAD, the commits 10e3e43, b58abb6, 335ce94 and bb89960, or the branch state, because this lane has no shell. This vote rests on reading the two documents at the given paths.
---

author: orchestrator
created: 2026-12-13 14:43
---
Entered by the backlog lane on behalf of the orchestrator. | Gate closure record for Story 34.5. Human decision of 2026-12-13: F6 and S6 confirmed as recommended, recorded in comment 19. Devil re-vote: Go; S1 to S6 closed; S7 and S9 partially closed; S8, S10 and S11 open. Review re-vote: PASS; F1, F2, F4, F5, F6, F8 and F9 closed; F3 and F7 partially closed, because the precision and the supplement for ADR-012 are routed to the documentation lane of Story 34.5; F10 is discharged because the judge vote in comment 16 accepted the recorded human decision as the binding reading of AC4 of TASK-34.5.1. New review findings N1 and N2 are low and routed to 34.6 and 34.7.7. Design commits on branch M4/task-34-authentication: 335ce94 for TASK-34.5.1 and bb89960 for TASK-34.5.2. All remaining conditions are entered as routing comments in TASK-34.6, TASK-34.7, TASK-34.7.3, TASK-34.7.5, TASK-34.7.6, TASK-34.7.7, TASK-34.7.9 and TASK-34.7.10.
---

author: orchestrator
created: 2026-12-13 14:57
---
Entered by the backlog lane on behalf of the orchestrator. | Correction note: comment 20 is a byte-identical duplicate of comment 19, created by a repeated CLI call that had already stored the first one. Comment 19 is the authoritative record of the human decision of 2026-12-13 on F6 and S6. Comment 20 carries no additional content and is to be disregarded.
---

author: orchestrator
created: 2026-12-13 15:18
---
Entered by the backlog lane on behalf of the orchestrator. | Story 34.5 gate chain complete. Test gate PASS, judge PASS, devil Go, review PASS, documentation gate committed as 949a7a2 on branch M4/task-34-authentication (index, changelog, M4 handover, specification data table, ADR-012 addenda for F3 and F7). All fourteen acceptance criteria are ticked per the judge vote. The branch is not merged; merging and cleanup are owned by another session.
---
<!-- COMMENTS:END -->
