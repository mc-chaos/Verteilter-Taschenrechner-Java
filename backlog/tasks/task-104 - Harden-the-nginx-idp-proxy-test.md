---
id: TASK-104
title: Harden the nginx idp-proxy test
status: Done
assignee: []
created_date: '2026-12-17 16:44'
updated_date: '2026-12-18 07:47'
labels:
  - security
  - config
  - m4
dependencies: []
type: task
ordinal: 219000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review T2/T3 of TASK-90: T2 - the test only compares XFF with X-Real-IP, which share the same source variable; assert the concrete loopback address instead. T3 - listen [::]:8081 relies on dual-stack; add an explicit IPv4 listen. T4 - consider covering the Forwarded header in the nginx -t check.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: paladin
created: 2026-12-17 20:02
---
Review: PASS (paladin). T2 correctly replaced by a concrete 127.0.0.1 assertion with a sound justification (listen 9443 is IPv4-only, curl falls back to IPv4). Negative probe: the test fails when XFF is not overwritten (missing header -> 203.0.113.7; proxy_add_x_forwarded_for -> comma list), when X-Real-IP is missing, and the fake-address grep plus Forwarded drop stay covered. No coverage weakened. Non-blocking: F1 listen [::]:8081 can make nginx abort in IPv6-less containers ('address family not supported') and turn all tests red although the proxy is correct; F2 the concrete-value assertion is coupled to the IPv4-only listener and would mislead if the public listener becomes dual-stack.
---

author: judge
created: 2026-12-18 06:48
---
Judge: PASS – selbst geprüft, Worktree M4/task-104-nginx-idp-proxy, HEAD cef1b6b, Diff origin/main..HEAD = nur tests/unit/nginx-idp-xff.bats (+16/-5). bats tests/unit/nginx-idp-xff.bats: 1..2, beide Tests ok, Exit 0; Worktree danach sauber.

Kriterien (aus der Beschreibung; AC/DoD sind nicht definiert):
- T2 erfüllt: Der Vergleich XFF==X-Real-IP ist durch konkrete 127.0.0.1-Assertions für beide Header ersetzt (tests/unit/nginx-idp-xff.bats:106-109), mit Begründung im Kommentar (:100-105, IPv4-only-Public-Listener listen 9443, curl-Fallback). Einzelwert-Prüfung (:110-112) und Sperre gegen 203.0.113.7 (:115-118) bleiben erhalten.
- T3 erfüllt: explizites listen 8081; ist ergänzt (:44) neben [::]:8081 (:45).
- T4 erledigt: Der Forwarded-Drop wird zur Laufzeit über den Echo-Upstream geprüft (:121-138); die bewusste Entscheidung gegen eine nginx -t-Prüfung ist tragfähig begründet dokumentiert (:132-134) – nginx -t prüft nur die Syntax, nicht das Laufzeit-Drop.

Offene, nicht blockierende Findings aus dem Review:
- F1: listen [::]:8081 bleibt erhalten; in Containern ohne IPv6 kann nginx mit 'address family not supported' abbrechen und alle Tests rot färben, obwohl der Proxy korrekt ist (tests/unit/nginx-idp-xff.bats:45).
- F2: Die konkrete 127.0.0.1-Assertion hängt am IPv4-only-Public-Listener und würde bei Dual-Stack-Werdung irreführen; im Kommentar :102-105 offengelegt.

Keine neuen TODO-Kommentare. CHANGELOG: test-only Änderung; auch TASK-90 hat keinen Eintrag – keine Inkonsistenz.
---

author: orchestrator
created: 2026-12-18 07:47
---
Merged via PR #79 (M4/task-34-merge → main), merge commit 034b9ea.
---
<!-- COMMENTS:END -->
