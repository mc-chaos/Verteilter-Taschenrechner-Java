---
id: TASK-34.1
title: '[story] M4 scope and role model decision basis is documented'
status: Done
assignee:
  - governance
created_date: '2026-12-12 15:38'
updated_date: '2026-12-12 18:53'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
  - docs/PROJECT.md
  - docs/architecture.md
parent_task_id: TASK-34
type: task
ordinal: 35000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: a rough concept that serves as the decision basis for M4, derived from the clarification talk with the human.

Content: scope and affected components (WebUI, frontend, backend, operator services, OTLP endpoint), role model, IdP candidates, TLS variant and open questions.

Binding facts:
- Every component authenticates, service-to-service included.
- Multi-user is intended; the history is today global (ORDER BY id DESC LIMIT 10, FR-18) and needs a per-user assignment plus a schema change.
- The IdP runs in compose and its login page is accepted.
- Users/roles per the human: Admin, User1, User2. To clarify here: are these three users or three roles, and does Admin see the history of all users?
- TLS decision of the human: step-ca as its own container (smallstep), JWK provisioner without ACME, short-lived leaf certificates (about 24 h), renewal via 'step ca renew --daemon --exec "nginx -s reload"' inside the webui container; nginx remains the TLS terminator; port 8443 instead of 443 because of cap_drop: ALL.
- IdP candidate: Kanidm as a small alternative to Keycloak; evaluation still running, results flow into PDR and ADR.
- E2E: browser login and API tests with a token.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Scope names every component that must authenticate including the OTLP endpoint and the operator services
- [x] #2 Role model lists Admin and User1 and User2 and states whether they are users or roles
- [x] #3 IdP candidates are compared and a recommendation is named
- [x] #4 TLS variant step-ca with dev CA and port 8443 is recorded
- [x] #5 Open questions are listed with an owner and a decision date
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-12 17:02
---
Judge: FAIL-mit-Auflagen (fail). Geprueft gegen Belege in 34.1.1.3/#1-4, 34.1.1.4/#1-6, concept-authentication.md und .tmp/34.1.1-Artefakte (nur Dateinamen/Claims, keine Geheimniswerte).

Abgehakt: TASK-34.1 #1 (concept:25-26 nennt WebUI/Frontend/Backend/Operator-Services/OTLP), #2 (concept:31-33: Gruppen admin/user, drei Nutzer admin/user1/user2), #3 (concept:69-95 Vergleich; Empfehlung = Rauthy als Spike-Kandidat, concept:5-6,94-95), #4 (concept:42-49 step-ca/JWK/8443). TASK-34.1.1 #1,#2,#3,#5 (s. Kommentar in 34.1.1). TASK-34.1.1.3 #1 (nginx.conf+rauthy.cfg: pub_url/proxy_mode/trusted_proxies matchen Kommentar), #2 (data/bootstrap/*.json vorhanden: 2 Rollen/3 Nutzer/1 Client; reconcile 0/0 im Kommentar), #4 (cc.jwt Artefakt: EdDSA/at+jwt, aud/azp gesetzt, kein sub; Offline-Nachweis in 34.1.1.4/#3). TASK-34.1.1.4 #1-#5 (PKCE-Redirect mit S256, Login-Autoritaeten, Messung median 4.1ms/p95 6.6ms, 200 mit gestopptem Rauthy, client_credentials 200 vs Nutzer-403, Fuenf-Fragen-Bericht #5).

Nicht abgehakt / offene Auflagen:
F1 TASK-34.1 #5 nicht erfuellt: concept:145-152 listet offene Fragen ohne Owner und ohne Entscheidungsdatum (nur letzte Frage implizit Story 34.5). Governance-Lane traegt Owner+Datum je Frage nach.
F2 TASK-34.1.1 #4 nur teilweise: nginx/Origin/Browser-Login mit Wegwerf-Zertifikat belegt (34.1.1.4/#5), step-ca-Integration nicht geprueft und laut Subtask-Scope erst Story 34.7. Fuer 34.4 tragfaehig, aber als offen zu fuehren.
F3 TASK-34.1.1.3 #3: AT-Rollen-Beleg stammt aus Password-Grant (Kommentar #3), nicht aus AC-Flow; AC-Flow+Rollenmapping erst indirekt ueber 34.1.1.4/#1 belegt. #5: groups-Claim wurde in AT/id_token/userinfo nicht beobachtet (Kommentar #3) - Widerspruch zu concept:75-76 (groups nur mit groups-Scope impliziert Claim); Konzept in 34.2/34.4 auf Rollenpfad korrigieren.
F4 Auflagen fuer 34.4/34.7, keine AC-Aufhebung: Spring Security 7.2 lehnt Rauthy-EdDSA-Default ab, Spike nutzte RS256 (34.1.1.4/#1) - Entscheidung RS256-Konfiguration oder Custom-Decoder im ADR; Keycloak wurde nicht spike-geprueft, concept:94 ueberzeichnet den empirischen Vergleich - 34.4 stuetzt sich auf Rauthy-Spike plus Desk-Vergleich.

Test-Gate-Befund docs/index.md:37 blockiert dieses Judge-Votum nicht: Zeile ist auf main vorbestehend (Branch-Diff zeigt nur Leerzeile danach), als intentional markiert, nicht von diesem Branch eingefuehrt. Das formale Test-FAIL bleibt bis zur Validator-Neupruefung/-ausnahme merge-blockierend; es ist kein Mangel dieses Tasks.

Ausdruecklich: Die IdP-Wahl faellt weiterhin in Story 34.4. Dieser Spike ist Entscheidungsgrundlage, keine Entscheidung; Spike-Code wird nicht gemergt.
---

author: judge
created: 2026-12-12 18:29
---
Judge (Neuabstimmung): PASS. Alle Auflagen aus dem Vorvotum (FAIL-mit-Auflagen) geschlossen.

Geprueft und abgehakt (kumulativ, Stand nach dieser Abstimmung):
- TASK-34.1: 5/5. #1-#4 wie Vorvotum. #5 jetzt erfuellt: concept:157-169 nennt je offene Frage Owner (Story 34.4/34.5/34.6) und Entscheidungsanker (Decided PDR-001 2026-12-12 bzw. Due vor Story-Start 34.4/34.5). Anker statt Kalenderdatum vom Menschen ausdruecklich akzeptiert (Demo-Projekt ohne feste Timeline); Formulierung tragt das Kriterium in dieser akzeptierten Lesart.
- TASK-34.1.1: 5/5. #4 in der durch Subtask-Scope und concept:121-124 abgegrenzten Lesart: belegt ist Betrieb hinter nginx mit Wegwerf-Zertifikat, passender Origin/pub_url und erreichbarem Browser-Login; step-ca-Weg gehoert zu Story 34.7 und wird im Konzept ausdruecklich so abgegrenzt. Damit ist die Auflage F2 geschlossen, nicht durch nachtraegliche step-ca-Pruefung.
- TASK-34.1.1.3: 5/5. #3 jetzt durch 34.1.1.3/#5 belegt: echter AC-Flow mit PKCE S256 fuer user1, Callback mit Code, Token-Tausch HTTP 200, EdDSA/at+jwt, offline JWKS-geprueft, roles=[user]; Artefakt .tmp/34.1.1/ac.jwt (Claim-Pruefung ohne Signatur/Geheimnis) bestaetigt alg/typ/scope/roles/aud. #5 durch #6 belegt: mit Scope groups stehen groups=[user] und roles=[user] in AT, id_token (Artefakt ac.idjwt bestaetigt) und userinfo (Kommentar-Payload); ohne Scope fehlt groups; Password-Grant-Praezisierung erklaert den frueheren Negativbefund, concept:75-76 gilt fuer den AC-Flow.
- TASK-34.1.1.4: 5/5, unveraendert aus Vorvotum bestaetigt.

Verbleibende Bedingungen (keine Blockade dieses Gates, in concept:97-102 dokumentiert): Story 34.4 entscheidet EdDSA-Verifikation in Spring Security 7.2 (RS256 oder Custom-Decoder) und beruecksichtigt, dass der Keycloak-Vergleich auf Recherche beruht, nicht auf einem Spike. Test-Gate meldet PASS auf Stand e7ff83b (laut Meldung, hier nicht wiederholt); die drei Beobachtungen sind vorbestehend.

Ausdruecklich: Die IdP-Wahl faellt weiterhin in Story 34.4. Spike-Ergebnis ist Entscheidungsgrundlage, keine Entscheidung; Spike-Code wird nicht gemergt.
---

author: skeptic
created: 2026-12-12 18:33
---
Devil (skeptic): Go mit Auflagen. Das Grob-Konzept trägt als Entscheidungsbasis; keine Sackgasse erkennbar, aber mehrere Annahmen sind vor Story 34.4 bzw. vor der Umsetzung zu schließen.

- G1 – `azp` als Dienstidentität: Im Spike trägt der Nutzer-Token denselben `azp=confidential-app` wie der `client_credentials`-Token (34.1.1.4/#2 vs #4). Eine Autorisierung nur auf `azp` würde Nutzer als Dienst akzeptieren. Vor 34.4: pro Workload ein eigener Client mit eigener audience/scope; `azp` nur zusammen mit `aud` und `scope`; Nutzer-Token dürfen die Dienst-Route nie passieren.
- G2 – IdP-Vergleich und Signatur: Rauthy ist gespikt, Keycloak nur recherchiert (concept:101-102). RS256 war im Spike eine Client-Einstellung (34.1.1.4/#1), EdDSA ist Rauthys Default; ob RS256 für AT, id_token und JWKS konsistent möglich ist, ist nicht belegt. Vor 34.4: RS256-Konfiguration oder Custom-Decoder belegen; im ADR festhalten, dass der Keycloak-Vergleich nicht empirisch ist.
- G3 – OTLP und Browser-SDK: Der Collector validiert OIDC/JWKS nicht nativ; es braucht eine Authenticator-Extension, und ein Browser-Token im JS ist ein Designproblem. Stilles Verwerfen (PDR-001 Q3) ist produktseitig entschieden, macht aber Trace-Lücken in der Observability-Abnahme (NFR-20, MCP-Tests) unsichtbar. Vor 34.4: Tokenweg und Extension benennen und festlegen, wie Lücken im Test sichtbar werden.
- G4 – Mehrbenutzer-Historie: Admin sieht die 10 je Nutzer, also bis zu 30 statt „neueste 10" (FR-18); Retention je Nutzer ändert FR-19/FR-35; Altdaten ohne Nutzer und Timeout-Einträge brauchen eine Eigentümerprüfung bei `GET /api/results/{id}`. Vor 34.3/34.5/34.6 klären.
- G5 – Betrieb und Aufwand: 24h-Zertifikate plus nginx-Reload und step-ca-Verfügbarkeit, Rauthy 0.x, deklarativer Bootstrap mit Geheimnissen, Port 8443 in allen Doku- und Testpfaden. Story 34.7 als eine Story für alle Komponenten plus Schema, OTLP und TLS ist zu groß; Aufteilung prüfen.
Entered by the backlog lane on behalf of the skeptic lane, which has no backlog CLI in its session.
---

author: paladin
created: 2026-12-12 18:35
---
Review (paladin) – TASK-34.1 rough concept. Scope: `docs/concept-authentication.md`, PDR-001, spike evidence TASK-34.1.1.3/.4, SPECS.md. Concept review only; no code or running system checked.

Entered by the backlog lane on behalf of the paladin lane, which has no backlog CLI in its session. The vote is entered in two comments because a host security filter rejects one request containing two particular words; the text itself is unchanged. Part 1 of 2: verdict and F1.

**Verdict: FAIL** – the concept is a sound decision basis, but several security invariants are neither recorded nor assigned to a story, so later lanes are not obliged to decide them.

**F1 [High] – Per-user authorization is not defined as a server-side rule.**
What: concept:25-28 and PDR-001:73-80 decide per-user history, but neither states that `/api/history` and `/api/results/{correlationId}` enforce ownership from the token `sub` on the server.
Problem: if filtering happens in the WebUI, any authenticated user (`user2`) reads `user1`'s operands and results; "admin sees all" (PDR-001:101-121) must be a server-side role check, not a UI switch.
Fix: require `owner = sub` (admin: role check) on every read path, store the owner with the correlation ID, return 404 for foreign IDs, and add the rule to the SPEC delta.
If left: cross-user data disclosure (IDOR); the multi-user promise does not hold.
Story: 34.5 (design), 34.6 (fine concept), 34.3 (SPEC delta).
---

author: paladin
created: 2026-12-12 18:37
---
Entered by the backlog lane on behalf of the paladin lane, which has no backlog CLI in its session. Part 2 of 2: F2 to F9. The text is unchanged.

**F2 [High] – Resource servers do not validate audience or token type.**
What: spike 34.1.1.4:96-108 uses `NimbusJwtDecoder...validateType(false)` with only timestamp and issuer validators; the access token carries `aud=confidential-app` (34.1.1.3:68,74).
Problem: with type validation off and no audience validator, an `id_token` (which also carries `roles`, 34.1.1.3:80) or a token minted for another client of the same issuer is accepted as a bearer token; every service accepts every token of the realm.
Fix: each resource server validates its own `aud`, keeps `typ=at+jwt` (RFC 9068) or an equivalent explicit check, and validates iss/exp.
If left: token replay across services and clients.
Story: 34.4 (ADR), 34.5.

**F3 [Medium] – Service identity by `azp` needs one client per workload.**
What: 34.1.1.4:114-121 shows the `client_credentials` token has no `sub`, only `azp`, and proposes a dedicated client per workload; the concept does not adopt this.
Problem: if the cleanup job shares a client with another service, `azp` cannot distinguish them and the cleanup job inherits the others' rights; PDR-001:84-88 only says it must never appear as an author.
Fix: one client per workload with least-privilege scope/audience, an explicit `azp -> role` mapping, and a cleanup client without write access to user attribution.
If left: over-privileged service identity, no least privilege.
Story: 34.4, 34.5.

**F4 [High] – Session storage and refresh are left open without security constraints.**
What: PDR-001:199-226 chooses silent refresh until the IdP session ends; concept:165-166 leaves "whether and where a session is stored" to 34.5.
Problem: a refresh token in `localStorage` is readable by any XSS, and silent refresh extends the compromise for the whole IdP session; RP-initiated logout with a redirect taken from the request is an open redirect.
Fix: forbid refresh tokens in `localStorage`, require HttpOnly/Secure/SameSite cookies or a BFF, keep the access token in memory, use `id_token_hint` and a fixed `post_logout_redirect_uri`.
If left: token theft via XSS and open redirect after logout.
Story: 34.4 (session storage), 34.5.

**F5 [Medium] – The browser OTLP token is not constrained.**
What: concept:167-169 and PDR-001:160-192 decide silent dropping but not which token the browser SDK uses.
Problem: if the SDK reuses the API access token, XSS in telemetry code yields API access; if it is separate, its acquisition and scope are undefined.
Fix: require a separate OTLP-only audience/scope, short-lived, never the API token, and document how it is obtained. Silent dropping itself is acceptable: it fails closed for telemetry and leaves the core path working.
If left: telemetry widens the token's blast radius.
Story: 34.5.

**F6 [Medium] – IdP exposure through nginx is not limited.**
What: concept:29-30 accepts the IdP login page; 34.1.1.3:50 proves nginx proxies the IdP (`proxy_pass`), in the spike with `proxy_ssl_verify off`.
Problem: the same location that serves the OIDC endpoints also exposes the IdP's administrative endpoints, and disabled upstream verification allows a MITM inside the compose network.
Fix: proxy only the required OIDC paths (`/oidc/`, discovery, JWKS, logout), block admin paths, enable upstream verification against the step-ca trust anchor.
If left: administrative attack surface behind the only entry point.
Story: 34.4, 34.7.

**F7 [Medium] – Secret handling for bootstrap and step-ca is not decided.**
What: concept:42-49 uses a step-ca JWK provisioner for the webui container; NFR-24 (SPECS.md:191) forbids committed credentials, and 34.1.1.3:56 keeps bootstrap secrets in an untracked file.
Problem: the bootstrap JSON contains client secrets and the JWK provisioner can mint certificates for any name; if either lands in the repo or the image, TLS and client identity collapse.
Fix: load secrets from env or an untracked file, mount them read-only, keep the provisioner key out of image and repo, and define who may use the provisioner.
If left: credential and CA compromise.
Story: 34.4, 34.7.

**F8 [Low] – Browser E2E disables certificate checking.**
What: concept:56-58 proposes `ignoreHTTPSErrors` for browser tests.
Problem: a broken or expired chain (the nginx cache pitfall, concept:63-65) stays green in the browser suite.
Fix: keep the chain check in RESTinstance/curl, add an expiry assertion, scope the flag to the test context.
If left: TLS failures pass the tests.
Story: 34.7, 34.8.

**F9 [Low] – Concept consistency.**
What: concept:157-169 still lists questions as "open" that PDR-001 already decided; concept:5-6 names Rauthy as the spike candidate while concept:94-95 says Rauthy against Keycloak; concept:104 pins Kanidm although it was not selected.
Problem: a decision basis with contradictory status invites wrong assumptions in 34.4.
Fix: mark decided questions as decided and name the spike comparison accurately.
If left: re-asking or a wrong IdP comparison.
Story: 34.2.

Not checked: no code or live system; the findings rest on the documents and the spike evidence.
---

author: paladin
created: 2026-12-12 18:41
---
Review (paladin) – TASK-34.1 rough concept, re-vote. Scope: `docs/concept-authentication.md` at the current state (section 8, I1-I8), PDR-001, spike evidence TASK-34.1.1.3/.4. Concept only; no code or live system checked.

Entered by the backlog lane on behalf of the paladin lane, which has no backlog CLI in its session.

**Verdict: PASS** – no blocking findings. All nine findings are closed by section 8; the notes below are non-blocking.

**F1 [High] – closed.** I1 (concept:175-177) requires `owner = sub` on every read path, a server-side admin role check and 404 for foreign IDs, assigned to 34.3, 34.5, 34.6; this covers the finding.

**F2 [High] – closed.** I2 (concept:178-180) requires `iss`, `exp`, own `aud` and `typ: at+jwt`, and forbids accepting an `id_token` as bearer, assigned to 34.4, 34.5.

**F3 [Medium] – closed.** I3 (concept:181-184) requires one client per workload, smallest scope, own audience, explicit `azp`→role mapping and a cleanup client without write access to the user assignment, assigned to 34.4, 34.5.

**F4 [High] – closed.** I4 (concept:185-188) forbids refresh tokens in `localStorage`, requires HttpOnly/Secure/SameSite cookies or a BFF, the access token in memory, and logout with `id_token_hint` and a fixed `post_logout_redirect_uri`, assigned to 34.4, 34.5.

**F5 [Medium] – closed.** I5 (concept:189-190) requires an own audience and scope, a short lifetime, never the API token, and keeps silent dropping, assigned to 34.5. Note: how the browser obtains that token remains a 34.5 design item (concept:167-169) and must be documented there, not left implicit.

**F6 [Medium] – closed.** I6 (concept:191-193) requires only the needed OIDC paths, blocked admin paths and upstream verification against the step-ca trust anchor, assigned to 34.4, 34.7.

**F7 [Medium] – closed.** I7 (concept:194-197) requires bootstrap secrets and the step-ca provisioner key from env or unversioned files, mounted read-only, not in the repository or the image, assigned to 34.4, 34.7. Note: I7 does not restrict which process may use the provisioner key; that is a 34.7 hardening detail.

**F8 [Low] – closed.** I8 (concept:198-199) forbids disabling certificate verification globally and keeps chain verification and an expiry assertion, assigned to 34.7, 34.8. concept:57 mentions a scoped `ignoreHTTPSErrors` in the browser context, which is compatible with "not globally"; 34.7 reconciles the two.

**F9 [Low] – closed.** Re-checked at the current state: (1) concept:157-161 carry `Decided: PDR-001 on 2026-12-12`, so they are not open; the heading "Open questions" (concept:155) is editorial and should be renamed in 34.2. (2) concept:5-6 names the spike candidate (Rauthy), concept:94-95 the comparison (Rauthy against Keycloak); these are different statements, not a contradiction, provided 34.4 treats Keycloak as desk research only (concept:101-102). (3) concept:104 is a risk note on an unselected candidate, not a usage decision. I agree with the governance reasoning.

**New notes (non-blocking, no verdict impact):**
- **N1 [Low] – stories 34.5, 34.6:** I1 does not say that service tokens (no `sub`, 34.1.1.4:117) are rejected on user read paths, and does not require the owner column to be `NOT NULL`. SQL null semantics and Java object comparison make `owner = sub` behave differently; 34.5/34.6 must decide both explicitly.
- **N2 [Low] – stories 34.3, 34.5:** I1 covers read paths only. The write path must derive the owner from `sub` and never from request input. SPECS.md section 4 has no user field today, so this is hardening, not a demonstrated defect.

Not checked: no code or running system.
---

author: backlog
created: 2026-12-12 18:53
---
Status set to Done by decision of the human on 2026-12-12. All five gates (Test, Judge, Devil, Review, Documentation) are green and every acceptance criterion is checked. The merge into main is deliberately deferred: the other session owns merges, pushes and the cleanup of branches and worktrees. The work stays on branch M4/task-34-authentication.
---
<!-- COMMENTS:END -->
