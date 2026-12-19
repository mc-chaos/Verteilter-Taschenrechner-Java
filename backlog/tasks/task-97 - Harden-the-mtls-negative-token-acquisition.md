---
id: TASK-97
title: Harden the mtls negative token acquisition
status: Done
assignee: []
created_date: '2026-12-16 05:57'
updated_date: '2026-12-16 07:57'
labels:
  - security
  - testing
  - m4
dependencies: []
type: task
ordinal: 212000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F7-F9 of TASK-70 (tests/security/mtls_negative.sh): F7 - a token request failure degrades MTLS-7/8 to a skip instead of a failure; distinguish missing material from a broken IdP/secret, use --data-urlencode for the client secret and check curl on the host. F8 - the client secret is briefly visible in the process list; pass it via --config or --data @-. F9 - MTLS-8 does not assert the tampered bearer is non-empty, so a failed file transfer could pass vacuously.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Missing material (no backend conf, secret, jq or curl) still skips with a clear message, but a token request failure with the material present fails the run instead of skipping.
- [x] #2 The client secret is no longer visible in the process list (passed via stdin or a protected temporary config that the trap removes).
- [x] #3 MTLS-8 asserts the tampered bearer is non-empty before accepting a 401.
- [x] #4 The documented run is green (mtls 8/8 with the backend secret) and the failure path is proven with a deliberately broken secret.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-16 07:21
---
Judge-Gate TASK-97: PASS
Geprüft: Commit 04d809c auf M4/task-97-mtls-token (1 Commit über origin/main, tests/security/mtls_negative.sh + tests/security/README.md, Worktree nach allen Läufen sauber per git status). In TASK-97 lagen vorher keine Gate-Voten vor; F7-F9 aus TASK-70 sind der Task selbst. Keine neuen TODO/FIXME im Diff (grep ohne Treffer).

AC1 (fehlendes Material = Skip, Token-Fehler mit Material = FAIL) — erfüllt:
- Code: tests/security/mtls_negative.sh:139-152 setzt auth_skip_reason bei fehlendem curl/jq, fehlender BACKEND_CONF bzw. leerem IDP_BACKEND_CLIENT_SECRET; :166 setzt auth_fail_reason, wenn die Token-Anfrage mit vorhandenem Material keinen access_token liefert; Auswertung :279-285 (fail MTLS-7/8 bzw. skip mit Grund), Exit 1 bei FAILED (:292-293), Exit 2 bei SKIPPED (:294-295).
- Eigenläufe im Worktree: ohne M4_BACKEND_CONF (Default secrets/idp/backend.conf existiert im Worktree nicht) -> "SKIP MTLS-7/8 no valid operator token (secrets/idp/backend.conf with IDP_BACKEND_CLIENT_SECRET is missing)", passed=6 failed=0 skipped=1, EXIT=2. Leeres Secret in Test-conf -> SKIP mit "...IDP_BACKEND_CLIENT_SECRET is not set...", EXIT=2. curl/jq-Pfade per PATH-Farm ohne jq bzw. ohne curl reproduziert: SKIP-Gründe "jq is not available" / "curl is not available on the host" (:139-142; die übrigen Farm-Fehler sind PATH-Artefakte im Container-exec, nicht die Skip-Logik).

AC2 (Client-Secret nicht in Prozessliste) — erfüllt:
tests/security/mtls_negative.sh:155-161: printf '%s' "$idp_client_credential" | curl ... --data-urlencode client_secret@- (stdin). grep auf client_secret/IDP_BACKEND_CLIENT_SECRET zeigt keine Stelle, an der das Secret als Argument übergeben wird (einziges Vorkommen :161 client_secret@-). Der 8/8-Lauf unten beweist, dass der stdin-Weg gegen den echten IdP funktioniert.

AC3 (MTLS-8 assertet nicht-leeren Tampered-Bearer) — erfüllt:
Zweifach: im Container-Script :227-234 wird nur mit nicht-leerem TAMPERED angefragt, sonst "operator-tampered-token empty"; hostseitig :269-278: leer/empty -> fail "the tampered token is empty, the expected 401 would be vacuous", erst bei status=401 ein pass. Damit kann ein fehlgeschlagener Transfer kein vakantes 401-Grün erzeugen.

AC4 (dokumentierter Lauf grün + Fehlerpfad) — erfüllt, selbst reproduziert:
- backend.conf per find nur unter ./worktrees/M4/task-34-authentication/secrets/idp/backend.conf vorhanden (Haupt-Checkout: keines). Lauf mit M4_BACKEND_CONF=<dieser Pfad> M4_DEV_CA=<task-34>/secrets/step-ca/certs/root_ca.crt bash tests/security/mtls_negative.sh -> PASS MTLS-1..8, "passed=8 failed=0 skipped=0", EXIT=0.
- Fehlerpfad: Kopie der backend.conf in /tmp mit absichtlich falschem IDP_BACKEND_CLIENT_SECRET -> MTLS-1..6 PASS, "FAIL MTLS-7 ... returned no access token (IdP unreachable, or client secret/scope wrong)", "FAIL MTLS-8 ... [no tampered token (...)]", passed=6 failed=2, EXIT=1. Kein Secret in der Ausgabe.
- Dokumentation im selben Task aktualisiert: tests/security/README.md:79-86 (Skip- vs Fail-Fälle, Secret via stdin, nicht-leerer Tampered-Token).

ShellCheck-Workflow (gepinnt v0.12.0) — kein NEW-Befund:
Workflow-Logik aus .github/workflows/shellcheck.yml:23-48,59-70 exakt nachvollzogen (find-Set des Worktrees: 32 Dateien; podman statt docker mit koalaman/shellcheck:v0.12.0@sha256:58f379... wie in Zeile 39 gepinnt; -f gcc; Baseline-Vergleich). Ergebnis: alle 10 Befunde deckungsgleich mit der Baseline, davon mtls_negative.sh:72:1:SC2329 (unveränderte Zeile, cleanup vor dem Diff), NEW_FINDINGS=0. Unter v0.12.0 wird SC2016 nicht gemeldet; die lokale ShellCheck-Version 0.11.0 meldet zusätzlich SC2016 mtls_negative.sh:185:51 — Versionsdivergenz, kein Workflow-Befund, daher keine Auflage.

Verdict: PASS, keine Auflagen.
---

author: orchestrator
created: 2026-12-16 07:57
---
Judge: PASS. Review: PASS (F1-F4 fixed). Shellcheck baseline entry removed after the root cause fix. Merged via PR 62, commit dac2426.
---
<!-- COMMENTS:END -->
