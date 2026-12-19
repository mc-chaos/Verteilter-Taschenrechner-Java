---
id: TASK-34.1.1
title: IdP spike answers the five blocking questions for Rauthy versus Keycloak
status: Done
assignee: []
created_date: '2026-12-12 15:41'
updated_date: '2026-12-12 18:53'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
parent_task_id: TASK-34.1
type: spike
ordinal: 43000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Candidates: Rauthy `ghcr.io/sebadob/rauthy:0.38.3` (Rust; embedded Hiqlite DB; roles as a `roles` claim directly in the access token; `client_credentials` advertised in discovery with an offline-verifiable JWT via JWKS; declarative JSON bootstrap with `reconcile`; RP-initiated and backchannel logout; `/health` and `/ready`; 0.x maturity with breaking-change risk; no official Spring Boot example; exact origin and proxy configuration required) versus Keycloak in dev mode (embedded H2; realm import; roles in the access token; standards-compliant `client_credentials`; RP logout; HTTP allowed in dev mode; significantly larger memory footprint).

Kanidm 1.12.3 remains an evaluated but not selected candidate for this spike (small; embedded SQLite; no realm import; roles only in `id_token` and `userinfo`; `client_credentials` yields an opaque token and is not advertised in discovery; no RP-initiated logout; TLS mandatory even behind nginx; PKCE enforced even for confidential clients; access token lifetime fixed to 15 minutes; issuer and audience are per client; on master / 1.13-dev access tokens become encrypted JWE).

Known pitfall: verify with Spring Boot 4.2 that the chosen token format and header claims are accepted; do not assume.

This is a spike per docs/project-start.md section 3: timeboxed; learning goal instead of delivery goal; result is a decision plus a short report. Spike code is NOT merged but discarded or rewritten.

The spike does not replace the ADR; it only provides the decision basis for story 34.4.

The human approved starting M4 even though M1 through M3 are still formally active in the backlog.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The spike documents how a role (admin or user) reaches the backend and operator services when the forwarded access token carries no roles and confirms whether the operator-hop 1-second budget remains met.
- [x] #2 The spike identifies which token carries service-to-service calls and the cleanup job and confirms whether it is offline-verifiable via JWKS or requires introspection.
- [x] #3 The spike demonstrates that the Authorization Code flow with PKCE works from Spring Security against the chosen IdP without insecure exceptions.
- [x] #4 The spike confirms the IdP runs behind nginx with a step-ca certificate matching origin and domain and that browser login is reachable.
- [x] #5 The spike confirms the IdP can be bootstrapped idempotently without a realm import so that podman compose up and CI are reproducible.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-12 17:02
---
Judge zu den fuenf Spike-Fragen (Belege 34.1.1.3/#1-4, 34.1.1.4/#1-6):

Q1 beantwortet: Rollen stehen direkt im AT (roles-Claim); Service-Token ohne Rollen via azp autorisieren; Operator-Hop median 4.1ms/p95 6.6ms, 1s-Budget eingehalten.
Q2 beantwortet: client_credentials-JWT, offline via JWKS verifizierbar (200 mit gestopptem Rauthy); Cleanup-Job braucht eigenen Service-Token, keinen Nutzer-Token.
Q3 beantwortet: AC+PKCE S256 aus Spring Security 7.2, Login belegt, kein insecure exception; Vorbehalt EdDSA-Default abgelehnt, Spike RS256.
Q4 teilweise beantwortet: IdP hinter nginx, Origin/pub_url passend, Browser-Login erreichbar - aber mit Wegwerf-Zertifikat; step-ca-Integration erst Story 34.7 (daher Parent-AC4 nicht abgehakt).
Q5 beantwortet: deklaratives JSON-Bootstrap mit reconcile, Zweitlauf 0 created/0 updated, kein Realm-Import.

Fazit: Fragen ausreichend beantwortet, um die IdP-Entscheidung in Story 34.4 zu tragen; die Entscheidung selbst faellt dort. Offene Punkte F2/F4 im Judge-Votum in TASK-34.1.
---

author: judge
created: 2026-12-12 18:29
---
Judge (Neuabstimmung): Alle fuenf Spike-Fragen jetzt beantwortet. Q1 Rollenpfad (roles im AT, Service via azp, Hop median 4.1ms/p95 6.6ms). Q2 client_credentials offline via JWKS, Cleanup-Job mit eigenem Service-Token. Q3 AC+PKCE S256 aus Spring Security belegt (Vorbehalt EdDSA/RS256 fuer 34.4). Q4 hinter nginx mit Wegwerf-Zertifikat und passendem Origin belegt, Browser-Login erreichbar; step-ca-Weg ausdruecklich Story 34.7 (concept:121-124). Q5 deklaratives Bootstrap mit reconcile, idempotent, kein Realm-Import. Parent-ACs 1-5 damit abgehakt; IdP-Entscheidung bleibt Story 34.4.
---

author: backlog
created: 2026-12-12 18:53
---
Status set to Done by decision of the human on 2026-12-12. All acceptance criteria are checked and the spike evidence is recorded in TASK-34.1.1.3 and TASK-34.1.1.4. The merge into main is deliberately deferred: the other session owns merges, pushes and the cleanup of branches and worktrees. The work stays on branch M4/task-34-authentication.
---
<!-- COMMENTS:END -->
