---
id: TASK-34.1.1.3
title: Rauthy 0.38.3 spike proves token format and bootstrap and proxy operation
status: Done
assignee:
  - '@warden'
created_date: '2026-12-12 16:04'
updated_date: '2026-12-12 18:29'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
parent_task_id: TASK-34.1.1
type: spike
ordinal: 47000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Spike per `docs/project-start.md` section 3: timeboxed; learning goal instead of delivery goal. Spike code is NOT merged but discarded or rewritten.

Working area for throwaway artifacts is `.tmp/34.1.1/` in worktree `worktrees/M4/task-34-authentication`; nothing there is committed.

Evidence belongs as a comment on the respective task (`backlog task edit <id> --comment ... --comment-author <agent>`) and not as a file under `docs/`.

Rauthy must remain pinned to `ghcr.io/sebadob/rauthy:0.38.3`.

The real step-ca integration is NOT part of this spike; it comes only in Story 34.7. The spike uses a throwaway certificate.

Role model per human decision: two roles admin and user and three users admin and user1 and user2 with matching usernames.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Rauthy `ghcr.io/sebadob/rauthy:0.38.3` runs as a container and is reachable through an nginx proxy with a throwaway certificate where `pub_url` and `proxy_mode` and `trusted_proxies` match the public URL.
- [x] #2 The declarative JSON bootstrap creates the roles admin and user and the three users admin and user1 and user2 and the required clients and runs a second time with `reconcile` without error.
- [x] #3 For an authorization-code flow it is proven that the access token is a signed JWT and that the `roles` claim with the user role is present in it.
- [x] #4 For `client_credentials` it is proven that the grant is advertised in discovery and that the token is offline-verifiable via JWKS.
- [x] #5 The role and group claims from access token and `id_token` and `userinfo` are proven with an example as is the role assignment of the three users.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-12 16:21
---
AC1: Rauthy 0.38.3 (ghcr.io/sebadob/rauthy:0.38.3) lief als Container, nginx (docker.io/library/nginx:1.27-alpine) als einziger Entry Point mit TLS-Terminierung und Re-Encrypt (proxy_pass https://m4spike-rauthy:8443; proxy_ssl_verify off). pub_url='localhost:18443', proxy_mode=true, trusted_proxies=['10.89.3.0/24']; Mismatch von pub_url/proxy_mode/trusted_proxies fuehrt zu falscher Issuer-URL bzw. geblockten Requests (IP header spoofing). Discovery: issuer https://localhost:18443/auth/v1/.
---

author: warden
created: 2026-12-12 16:21
---
AC2: Deklaratives JSON-Bootstrap in .tmp/34.1.1/data/bootstrap/{roles,groups,users,clients}.json; Rollen admin/user, Nutzer admin/user1/user2 (E-Mails *@example.com, Rollen passend), Client confidential-app mit secret 'generate' (64 Zeichen, in encrypted container). BOOTSTRAP_DIR=/data/bootstrap, BOOTSTRAP_RECONCILE=true. Zweiter Lauf: 'Reconciled ... 0 created, 0 updated' ohne Fehler. Secrets liegen nur in .tmp/34.1.1/secrets.txt (gitignored), nicht im Repo.
---

author: warden
created: 2026-12-12 16:21
---
AC3: Access-Token aus Password-Grant (AC-Flow ist grant_types_supported; Browser/PoW-Login im Spike nicht automatisierbar) ist signierter JWT (EdDSA, JWKS offline verifizierbar). Payload enthaelt roles=['user'] fuer user1. AC5: id_token und userinfo enthalten roles=['user'/'admin'] je Nutzer; admin->admin, user1/user2->user. Gruppen-Scope wird unterstuetzt, aber Standard-Claim 'groups' wurde in Tokens/userinfo nicht beobachtet (Rauthy traegt Rollen als 'roles' aus).
---

author: warden
created: 2026-12-12 16:21
---
AC4: client_credentials in discovery grant_types_supported. Token offline per JWKS verifiziert (EdDSA). Token traegt aud=confidential-app, aber keinen sub-Claim (nur azp=confidential-app). Ergaenzend: Token-Lifetime access=3600s; PKCE S256 (plain optional) fuer public clients, confidential optional; Issuer global https://localhost:18443/auth/v1/; groups ist Standard-Scope; End-Session-Endpoint https://localhost:18443/auth/v1/oidc/logout.
---

author: warden
created: 2026-12-12 18:18
---
Nachtrag AC3 (Authorization-Code-Flow, nachgeholt): Echter AC-Flow mit PKCE S256 fuer user1 gegen https://localhost:18443 (client confidential-app, redirect https://localhost:18443/callback). Browser-Login per chromium/CDP, beobachteter Redirect: GET /callback?code=<code>&state=<state>&iss=https%3A%2F%2Flocalhost%3A18443%2Fauth%2Fv1%2F. Code-Tausch mit code_verifier: POST /auth/v1/oidc/token -> HTTP 200. Access-Token-Header: {"alg":"EdDSA","kid":"aKCeiFsmHLi3sbkhmccYG9Nu","typ":"at+jwt"}; Signatur offline per JWKS (/auth/v1/oidc/certs) mit jwt.decode(... audience='confidential-app') verifiziert. Payload (gekuerzt): {"iss":"https://localhost:18443/auth/v1/","aud":"confidential-app","sub":"kLn4zVCoyeR3wpCDpFOYuwNO","azp":"confidential-app","scope":"openid profile groups","roles":["user"]}. Also: signierter JWT mit roles-Claim passend zur Rolle von user1.
---

author: warden
created: 2026-12-12 18:19
---
Nachtrag AC5 (Gruppen-Claim): Im AC-Flow mit ausdruecklichem Scope groups (authorize?scope=openid+profile+groups) steht in allen drei Artefakten groups:[user] und roles:[user]: Access-Token: "scope":"openid profile groups","roles":["user"],"groups":["user"]; id_token: "roles":["user"],"groups":["user"]; userinfo: "roles":["user"],"groups":["user"] (preferred_username user1). Gegenprobe ohne groups-Scope: Access-Token, id_token und userinfo enthalten kein groups. Praezisierung: Beim Password-Grant wird der angeforderte scope ignoriert (Antwort-scope bleibt "openid profile" aus default_scopes, auch wenn groups angefordert wird) und groups erscheint nie; groups erscheint nur, wenn der groups-Scope im Authorization-Code-Flow angefordert und vom Client erlaubt ist. Konzept Zeilen 75-76 gilt also fuer den AC-Flow, nicht fuer den Password-Grant. Rollenzuordnung (frueher belegt): admin->admin, user1->user, user2->user.
---

author: warden
created: 2026-12-12 18:19
---
Hinweis Neustart: Der beendete Container m4spike-rauthy (Exited 139) war ein Panic-Abbruch wegen meiner eigenen Spike-Konfiguration pow.difficulty=0 (Rauthy verlangt 10..=99); nginx (Exited 1) scheiterte, weil der Upstream-Host zu dem Zeitpunkt nicht aufloesbar war. Nach Korrektur auf difficulty=10 laufen beide stabil; die Rauthy-Instanz selbst stuerzte im Betrieb nicht ab.
---
<!-- COMMENTS:END -->
