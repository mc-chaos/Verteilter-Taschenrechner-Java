---
id: TASK-34.4
title: >-
  [story] ADRs record IdP choice and TLS and token propagation and session
  storage
status: Done
assignee:
  - governance
created_date: '2026-12-12 15:38'
updated_date: '2026-12-12 22:34'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
  - docs/architecture.md
documentation:
  - docs/adr/
parent_task_id: TASK-34
type: task
ordinal: 38000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: the architecture decisions for M4 as accepted ADRs under docs/adr/.

Decisions to record:
- IdP choice: Kanidm as a small alternative to Keycloak is under evaluation; the comparison of both candidates ends here. The IdP runs in compose.
- TLS termination with step-ca as its own container (smallstep), JWK provisioner without ACME, short-lived leaf certificates (about 24 h), renewal via 'step ca renew --daemon --exec "nginx -s reload"' inside the webui container; nginx remains the TLS terminator; port 8443 instead of 443 because of cap_drop: ALL.
- Token propagation in the service-to-service path over SOAP and JMS, including the operator services.
- Where the session is stored.
- How the OTLP endpoint is protected.

Facts: authentication and authorization apply to every component, service-to-service included. The login page of the IdP is accepted. Each ADR names the triggering task ID back.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 An ADR names the chosen IdP and the rejected alternatives
- [x] #2 An ADR records TLS termination with step-ca and a dev CA and port 8443
- [x] #3 An ADR records how tokens travel in the service-to-service path over SOAP and JMS
- [x] #4 An ADR records where the session is stored
- [x] #5 An ADR records how the OTLP endpoint is protected
- [x] #6 Every ADR is accepted and names its triggering task ID
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 18:33
---
Condition from the devil gate on story 34.1: G1 (service identity must not rely on azp alone; separate client per workload with own audience and scope; user tokens must never pass the service route), G2 (prove RS256 configuration or a custom decoder; state in the ADR that the Keycloak comparison is research only), G3 (name the OTLP token path and the collector authenticator extension, and define how telemetry gaps become visible in tests). Full text in TASK-34.1.
---

author: backlog
created: 2026-12-12 18:37
---
Review findings from story 34.1: F2 High (validate aud and typ), F3 Medium (one client per workload), F4 High (session and refresh constraints), F6 Medium (limit the IdP paths behind nginx), F7 Medium (secret handling). Full text in TASK-34.1.
---

author: backlog
created: 2026-12-12 19:14
---
Devil conditions from story 34.2: C5 Medium (the silent refresh until the IdP session ends is an intent with a verification condition, not a proven behaviour), C6 Low (clarify that there are no further end-user roles or users, while service clients are not users), C7 Low (name the test evidence expectation for the telemetry gap). Full text in TASK-34.2.
---

author: backlog
created: 2026-12-12 20:40
---
Devil conditions from story 34.2 (re-vote): C5 Medium (the silent refresh is an intent with a verification condition), C6 Low (service clients are not end users), C7 Low (test evidence for the telemetry gap). Full text in TASK-34.2.
---

author: backlog
created: 2026-12-12 20:44
---
Review finding from story 34.2: R6 Low (rephrase the silent refresh as intent with a verification condition). Full text in TASK-34.2.
---

author: backlog
created: 2026-12-12 21:23
---
Structure decision of the human on 2026-12-12: this story is split into five decision tasks 34.4.1 to 34.4.5 (one ADR each, ADR-010 to ADR-014, linked with --doc as the ADR index requires) and two spike tasks 34.4.6 (token verification in a Java service) and 34.4.7 (OTLP collector authentication). The spikes must deliver their evidence before the ADRs on the IdP choice and on the OTLP endpoint can be written. ADR-006 (unauthenticated OTLP endpoint) is superseded by 34.4.5; its status change is part of that task.
---

author: backlog
created: 2026-12-12 21:25
---
Correction of 2026-12-12: the five decision tasks 34.4.1 to 34.4.5 were created with type docs and without title prefix. The project convention in docs/task-management.md is a title prefix [decision] with CLI type task, and the existing ADR tasks of M1 to M3 follow that pattern. The five tasks were corrected accordingly; description, acceptance criteria, parent, assignee, milestone, status and the --doc link are unchanged. Note: docs/adr/README.md still demands a task of type decision, which the backlog CLI rejects; that inconsistency is reported and not yet corrected.
---

author: judge
created: 2026-12-12 22:13
---
Judge-Gate Story 34.4: fail

Geprueft gegen die Acceptance Criteria der acht Kinder, die ADR-Dateien im Worktree (ADR-010 bis ADR-014, ADR-006, Index docs/adr/README.md), docs/concept-authentication.md, docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md und die Spike-Kommentare in TASK-34.1.1.3, TASK-34.1.1.4, TASK-34.4.6, TASK-34.4.7 und TASK-34.4.8. Test-Gate PASS (Protokolle tmp/validator/task-34.4-*.log). Dem Ausschluss der Backlog-Aenderungen im Haupt-Checkout stimme ich zu: alle Eintraege in tmp/validator/task-34.4-arbeitsbaum.log liegen unter backlog/, und AGENTS.md Abschnitt 1 (Exception: backlog) verlangt die Pflege des Backlogs immer im Haupt-Checkout ueber die CLI.

Ergebnis je Task (erfuellt/offen):
- TASK-34.4.1: 6/6 erfuellt, 0 offen. ADR-010 accepted (docs/adr/ADR-010-rauthy-as-identity-provider.md:14), nennt TASK-34.4.1 (:10, :162), Index docs/adr/README.md:100, Rauthy in compose mit IdP-Loginseite (:45-47), Kanidm outdated (:120-127), Keycloak nur Desk-Research (:113-119), RS256-Beleg TASK-34.4.6 (:69-75).
- TASK-34.4.2: 6/6 erfuellt, 0 offen. ADR-011 accepted (:14), nennt TASK-34.4.2 (:10), Index :101, eigener Container/JWK ohne ACME/24h (:35-37), Renewal-Kommando, nginx-Terminator, Port 8443 (:40-44).
- TASK-34.4.3: 6/6 erfuellt, 0 offen. ADR-012 accepted (:14), nennt TASK-34.4.3 (:10), Index :102, ein Client je Workload mit eigener Audience/Scope (:39-45), Backend bis Operator-Services (:73-75), kein unveraendertes User-Token auf der Serviceroute, Exchange am Frontend (:58-63), Service-Token ohne sub auf Nutzer-Lesepfaden abzulehnen (:75-76, :124-126). Der offene physische Traeger auf SOAP/JMS ist in ADR-012:106-112 ausdruecklich an Story 34.5 verwiesen und kein Kriterium dieses Tasks.
- TASK-34.4.4: 5/6 erfuellt, 1 offen (J2). ADR-013 accepted (:14), nennt TASK-34.4.4 (:10), Index :103, kein Refresh-Token in localStorage, Access-Token nur im Speicher (:43-45), RP-Logout mit id_token_hint und festem post_logout_redirect_uri, Silent Refresh nur als Absicht mit Verifikationsbedingung (:47-58).
- TASK-34.4.5: 6/6 erfuellt, 0 offen in den Kriterien dieses Tasks; die Scope-Durchsetzung bleibt als J3 offen. ADR-014 accepted (:14), nennt TASK-34.4.5 (:10), Index :104, oidcauthextension gegen IdP-JWKS, eigene Audience/Scope, nie API-Token (:32-45), stilles Verwerfen bei gueltiger Rechnung (:47-48), Test-Sichtbarkeit ueber otelcol_receiver_accepted_spans (:54-57), ADR-006 superseded (docs/adr/ADR-006-unauthenticated-otlp-endpoint.md:14; Index :96).
- TASK-34.4.6: 5/5 erfuellt, 0 offen. Spike-Kommentar: RS256 ohne Custom-Decoder moeglich, EdDSA braucht Custom-Decoder, iss/exp/aud/typ explizit, id_token als Bearer abgelehnt, Offline-JWKS belegt; kein gemergter Spike-Code (Validator commit-hygiene: nur Markdown-Dateien).
- TASK-34.4.7: 4/5 erfuellt, 1 offen (J3). Extension, stilles Verwerfen, unveraenderte Rechnung und Bericht belegt; Scope-Check nicht belegt.
- TASK-34.4.8: 5/6 erfuellt, 1 offen (J1). TLS-Einstieg, Exchange mit Fehlerfall, sub-Erhalt, Backend-Audience/typ at+jwt/Offline-JWKS und Aufraeumen belegt; Ablehnung ohne sub auf dem Produkt-Lesepfad nicht belegt.
- TASK-34.4 (Story): 5/6 erfuellt, 1 offen (J2 ueber AC4). ACs 1, 2, 3, 5, 6 abgehakt; alle fuenf ADR accepted und mit Task-ID, Index korrekt inklusive ADR-006 superseded.

Musterpruefung: TASK-34.4.1 bis TASK-34.4.5 tragen alle das Praefix [decision] im Titel, CLI-Typ task und --doc auf die jeweils richtige ADR-Datei (backlog task view je Task, Feld Documentation). Jede ADR nennt ihre ausloesende Task-ID zurueck (ADR-010:10, ADR-011:10, ADR-012:10, ADR-013:10, ADR-014:10). Statusangaben in Dateien und Index stimmen ueberein. Keine neuen TODO-Kommentare in docs/adr/ gefunden.

Fruehere Bedingungen: G1 geschlossen in ADR-012:47-56 (keine Service-Identitaet ueber azp allein; eigener Client/Audience/Scope; User-Token nie ueber die Serviceroute, vgl. :182-187). G2 geschlossen: RS256-Nachweis TASK-34.4.6, aufgenommen in ADR-010:69-75; Keycloak-Vergleich ausdruecklich nur Research (ADR-010:113-119). G3 entscheidungsseitig geschlossen in ADR-014:32-57 (OTLP-Tokenpfad, Extension, Test-Metrik); die Scope-Durchsetzung bleibt J3. C5/C6/C7 und R6 aus Story 34.2 sind in ADR-013:52-58 (C5/R6), ADR-012:77-83 (C6) und ADR-014:54-57 (C7) aufgenommen; C5 bis C12 und R1 bis R6 gehoeren laut Routing zu Stories 34.3, 34.5, 34.6, 34.7 und sind keine offenen Punkte dieser Story.

Offene Bedingungen:
- J1 (TASK-34.4.8 AC5, Story-AC nur mittelbar): Ein Token ohne sub muss auf einem Nutzer-Lesepfad des Produkts abgelehnt werden. Belegt ist nur die Ablehnung am userinfo-Endpunkt des IdP (TASK-34.4.8 Kommentar AC5: GET /oidc/userinfo -> HTTP 400 Not a user token); ADR-012:100-104 stellt selbst fest, dass die Ablehnung auf dem Produkt-Lesepfad damit nicht bewiesen ist. Das Haekchen an AC5 wurde zurueckgenommen.
- J2 (TASK-34.4.4 AC5 und Story TASK-34.4 AC4): Die ADR muss den Sitzungsspeicher festlegen. ADR-013:60-67 laesst offen, ob das Cookie Token traegt oder auf eine serverseitige BFF-Sitzung verweist, welcher konkrete Speicher das ist und welche Lebensdauern gelten; ADR-013:88-90 sagt selbst, die Implementierung lasse sich aus der ADR allein nicht ableiten. Der Verweis auf Story 34.5 steht zwar in docs/concept-authentication.md:165-166, aber die Abnahmekriterien von TASK-34.4.4 (AC5: fixes the session location; Scope: deciding between the options in invariant I4) geben diese Offenheit nicht her. AC5 blieb ungehaekt.
- J3 (TASK-34.4.7 AC2; beruehrt TASK-34.4.5/ADR-014): Die Spike-Fakten zeigen, dass die Extension die Audience prueft, den Scope aber nicht (wrong scope -> HTTP 200; als Facts im Kommentar TASK-34.4.7 #1), und ADR-014:69-80 haelt die fehlende Scope-Durchsetzung als offen fest. AC2 verlangt den Nachweis eines Audience- und Scope-Checks; das Haekchen wurde zurueckgenommen.

Abhakungen: 34 Kriterien neu abgehakt (TASK-34.4.1: 6, TASK-34.4.2: 6, TASK-34.4.3: 6, TASK-34.4.4: 5, TASK-34.4.5: 6, TASK-34.4: 5) und 2 Haekchen zurueckgenommen (TASK-34.4.7 AC2, TASK-34.4.8 AC5). Kein Status und keine Beschreibung geaendert.

Aussage: Story 34.4 besteht das Judge-Gate nicht (fail), solange J1, J2 und J3 offen sind.
---

author: judge
created: 2026-12-12 22:23
---
Judge-Gate Story 34.4, Nachpruefung: pass

Bezug: mein Votum fail in TASK-34.4 Kommentar #8 mit den offenen Bedingungen J1, J2 und J3. Geprueft gegen die neu gefassten Abnahmekriterien, Commit 16794f6 im Worktree (Branch M4/task-34-authentication, HEAD 16794f6), docs/adr/ADR-014-authenticated-otlp-endpoint.md und docs/concept-authentication.md im neuen Stand sowie die Spike-Kommentare in TASK-34.4.6, TASK-34.4.7 und TASK-34.4.8. Entscheidungen des Menschen vom 2026-12-12 laut Kommentar in TASK-34.4.5 #1 und den geaenderten Kriterien.

Stand der drei Bedingungen:
- J1 geschlossen. Das neue AC5 von TASK-34.4.8 verlangt nur den Nachweis am userinfo-Endpunkt des IdP, nimmt den Produkt-Lesepfad aus dem Spike heraus und verankert ihn in Story 34.7. Der Spike belegt die Ablehnung: client_credentials-Token mit sub=null, GET /oidc/userinfo -> HTTP 400 Not a user token, auch nach Exchange (TASK-34.4.8 Kommentar #1, Abschnitt AC5). Die Verlagerung steht in TASK-34.7 AC7: ein Nutzer-Lesepfad des Produkts weist ein Token ohne sub mit HTTP 401 zurueck, mit Test. AC5 von TASK-34.4.8 jetzt abgehakt.
- J2 geschlossen. Das neue AC5 von TASK-34.4.4 verlangt nur noch die browserseitigen Leitplanken der Invariante I4 und weist den konkreten Sitzungsspeicher ausdruecklich Story 34.5 zu. ADR-013 fixiert den browser-seitigen Anker als HttpOnly-, Secure- und SameSite-Cookie, verbietet Refresh-Tokens in localStorage und haelt das Access-Token nur im Speicher (docs/adr/ADR-013-session-storage.md:43-45); der konkrete serverseitige Speicher bleibt offen und ist an Story 34.5 verwiesen (:60-67). TASK-34.5 AC6 verankert die Festlegung des konkreten Sitzungsspeichers samt Token-Lebensdauern und Reload-Verhalten in der Designphase. AC5 von TASK-34.4.4 jetzt abgehakt; Story-AC4 von TASK-34.4 damit im Sinne der Entscheidung des Menschen ebenfalls belegt und abgehakt.
- J3 geschlossen. Die Entscheidung lautet: Der OTLP-Endpunkt ist Maschine-zu-Maschine-Kommunikation ohne Client-Scope; verlangt sind ein gueltiges Token und die eigene Audience des Endpunkts, kein Scope wird vergeben oder geprueft (TASK-34.4.5 Beschreibung und Kommentar #1; Invariante I5 mit Ausnahme in docs/concept-authentication.md:189-194). Das neue AC2 von TASK-34.4.7 verlangt den Konfigurationsnachweis mit gueltigem Token und Audience-Pruefung und ohne Scope-Pruefung; die Spike-Fakten belegen genau das: gueltiges Token -> 200, falsche Audience -> 401, falscher Scope -> 200, also keine Scope-Pruefung (TASK-34.4.7 Kommentar #1, Facts). AC2 von TASK-34.4.7 jetzt abgehakt.

ADR-014 im neuen Stand gegen jedes Abnahmekriterium von TASK-34.4.5:
- AC1/AC2/AC3/AC4 unveraendert erfuellt: Datei vorhanden, Status accepted (docs/adr/ADR-014-authenticated-otlp-endpoint.md:14), nennt TASK-34.4.5 (:10), im Index gefuehrt (docs/adr/README.md:104, Vorpruefung).
- AC5: eigene Audience ohne Scope und Extension benannt. Die ADR nennt oidcauthextension gegen die JWKS des IdP (:32-35), die eigene Audience otlp-collector mit kurzer Lebensdauer, Maschine-zu-Maschine ohne Client-Scope, kein Scope vergeben oder geprueft, nie das API-Token (:41-47).
- AC6: stilles Verwerfen ohne gueltiges Token bei weiterlaufender Rechnung (:49-50), Test-Sichtbarkeit ueber otelcol_receiver_accepted_spans (:56-59), ADR-006 superseded (:16-17; ADR-006-Datei und Index unveraendert aus der Vorpruefung).
- Kein Widerspruch zum Spike: Die ADR beschreibt nur, was die Spike-Fakten zeigen (Audience geprueft, Scope nicht geprueft, :71-74). Lediglich die alte Spike-Empfehlung eines telemetry.write-Scope am IdP wird durch die Entscheidung des Menschen ueberholt; die Fakten selbst bleiben durch die ADR korrekt wiedergegeben.

Verankerungen in den Folgestories (geprueft, nicht abgehakt):
- TASK-34.5 AC6 verlangt vom Design den konkreten Sitzungsspeicher, die Token-Lebensdauern und das Reload-Verhalten und traegt damit J2 vollstaendig.
- TASK-34.7 AC7 verlangt die Ablehnung eines Tokens ohne sub auf einem Produkt-Lesepfad mit HTTP 401 samt Test und traegt damit J1 vollstaendig.

Ergebnis je Task (erfuellt/offen):
- TASK-34.4 (Story): 6/6, 0 offen.
- TASK-34.4.1: 6/6, 0 offen.
- TASK-34.4.2: 6/6, 0 offen.
- TASK-34.4.3: 6/6, 0 offen.
- TASK-34.4.4: 6/6, 0 offen.
- TASK-34.4.5: 6/6, 0 offen.
- TASK-34.4.6: 5/5, 0 offen.
- TASK-34.4.7: 5/5, 0 offen.
- TASK-34.4.8: 6/6, 0 offen.

Anmerkung ohne Bedingung: Die Scope-Zeile in der Beschreibung von TASK-34.4.7 nennt noch die alte audience-and-scope-Formulierung; massgeblich sind das geaenderte AC2 und die Entscheidung des Menschen, dokumentiert in TASK-34.4.5 #1. Kein Status und keine Beschreibung geaendert.

Abhakungen: 4 Kriterien neu abgehakt (TASK-34.4.8 AC5, TASK-34.4.4 AC5, TASK-34.4.7 AC2, TASK-34.4 AC4). Keine weiteren offenen Bedingungen mit Kennung J.

Aussage: Story 34.4 besteht das Judge-Gate (pass).
---

author: paladin
created: 2026-12-12 22:27
---
Entered verbatim by the backlog lane on behalf of the paladin lane which has no backlog CLI. | PASS. Reviewed ADR-010 to ADR-014, ADR-006 (superseded), the ADR index and concept invariants I1-I8 against PDR-001, the spike comments (TASK-34.1.1.3, 34.1.1.4, 34.4.6, 34.4.7, 34.4.8) and the human decisions of 2026-12-12. No contradiction between the five ADRs was found; each ADR names its triggering task and the index is consistent. Findings, all non-blocking: | R1 Medium - ADR-011:28-31 names I6 and I8 but not I7. The step-ca provisioner key and CA password are not addressed, although I7 (concept-authentication.md:198-201) explicitly binds them to story 34.4. Story 34.7 must define their storage. | R2 Low - ADR-010:79-84 groups ADR-013 among the ADRs whose hard conditions are spike-covered, while ADR-013:52-58 marks silent refresh as an unproven intent; ADR-014's collector evidence comes from TASK-34.4.7, not the IdP spikes. Story 34.5 must narrow the claim. | R3 Low - ADR-014:32-54 does not state that the collector enforces `typ: at+jwt` and rejects an `id_token` as bearer (I2); TASK-34.4.7 did not test it. Story 34.7 must verify it. | R4 Low - ADR-011:35-44 pins no step-ca or nginx image version, unlike ADR-010:45 and ADR-014:37-39; reproducibility depends on the pin. Story 34.7. | R5 Low - ADR-013:43-45 fixes no `SameSite` value and no CSRF protection for the session cookie. Story 34.5. | 2026-12-12, paladin
---

author: skeptic
created: 2026-12-12 22:28
---
Entered verbatim by the backlog lane on behalf of the skeptic lane which has no backlog CLI. | Go with conditions. | The five ADRs state their limits honestly and the central claims are evidenced: Rauthy's exchange preserves `sub` (TASK-34.4.8), RS256 verifies in Spring Security 7.2 (TASK-34.4.6), and the collector checks audience (TASK-34.4.7). Seven gaps must be closed: | D1 ADR-011's operational core (JWK provisioner, `step ca renew --daemon --exec`, reload) was never spiked; 34.7.1/34.7.2 need a verification criterion and a fallback (ADR-011:25-49). | D2 ADR-014 pins contrib 0.167.0, but the spike used `contrib:latest` and a hand-made local JWKS, not Rauthy's; re-prove the oidc extension against the pinned tag and the real IdP JWKS in 34.7.8 (TASK-34.4.7:60-62). | D3 The SOAP/JMS token carrier and whether `sub` crosses backend to operator remain open; 34.5.1 must fix both (ADR-012:73-83,106-112). | D4 With `aud=[frontend,backend]`, 34.5.1 must fix the exact expected audience per workload and add a negative test (ADR-012:58-71). | D5 The admin-API bootstrap for `allowed_resources` must be designed under I7 and proven idempotent (ADR-010:91-109; ADR-012:143-151; TASK-34.4.8:55) in 34.5/34.7.3. | D6 ADR-013 leaves the store, SameSite value, CSRF and silent-refresh proof open; 34.5.1 must close them and test logout (ADR-013:52-69). | D7 The OTLP token's lifetime and issuer are unfixed, and no scope is enforced, so any collector-audience token can flood telemetry; 34.5.1/34.7.9 must fix both (ADR-014:41-50; TASK-34.4.7:86). | Date: 2026-12-12. Role: skeptic.
---
<!-- COMMENTS:END -->
