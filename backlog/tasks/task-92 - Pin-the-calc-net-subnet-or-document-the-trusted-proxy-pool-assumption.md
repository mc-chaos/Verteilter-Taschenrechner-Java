---
id: TASK-92
title: Pin the calc-net subnet or document the trusted-proxy pool assumption
status: Done
assignee: []
created_date: '2026-12-15 21:58'
updated_date: '2026-12-17 17:11'
labels:
  - config
  - m4
dependencies: []
type: task
ordinal: 207000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F2 of TASK-73: the assumption '10.89.0.0/16 is the rootless podman pool' is only proven on this host. If the pool differs, nginx is not trusted, forwarded headers are ignored and all clients appear as the nginx IP (rate limiting and audits break; not spoofable). Option: pin calc-net with a fixed subnet and use /24, or document the assumption.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-17 17:05
---
Judge-Votum TASK-92: PASS
Geprueft gegen HEAD 365be23 (Branch M4/task-92-calcnet-subnet, Role warden, Task TASK-92) ueber origin/main 6919aaf, nur gelesen, keine Datei geaendert. TASK-92 definiert keine Abnahmekriterien; geprueft wurde die Option aus der Task-Beschreibung ("pin ... or document the assumption") in der vom Orchestrator vorgegebenen Konkretisierung. Diff: nur config/idp/README.md, +18 Zeilen (git diff origin/main..HEAD).

1) Option "dokumentieren" vollstaendig und ehrlich erfuellt: JA
- Annahme als Annahme benannt, nicht als bewiesen ausgegeben: config/idp/README.md:87-90 ("This assumes the rootless-Podman default pool 10.89.0.0/16, from which each Compose project receives one /24 for calc-net; there is deliberately no pinned subnet").
- Pruefkommando angegeben: config/idp/README.md:92-94. Von mir auf diesem Host ausgefuehrt (podman network inspect <netz> --format '{{range .Subnets}}{{.Subnet}}{{end}}'): Ausgabe "10.89.0.0/24", Exit 0 - Kommando und Template-Syntax sind real funktionsfaehig.
- Anpassungsstellen benannt: config/idp/README.md:96-97 (TRUSTED_PROXIES in podman-compose.yml UND Erwartungswert in tests/unit/trusted-proxies-config.bats gemeinsam). Beide Stellen existieren und sind die einzigen funktionalen: podman-compose.yml:630 ist die einzige aktive Definition (Bats-Test 66-87 erzwingt genau eine), rauthy.cfg traegt keinen aktiven Wert (config/idp/rauthy.cfg:23-28, Bats-Test 89-99).
- Folge bei abweichendem Pool korrekt und ehrlich beschrieben: config/idp/README.md:98-101 (nginx nicht vertraut, X-Forwarded-For ignoriert, Clients erscheinen unter der nginx-Adresse, client-IP-Rate-Limiting und Audit brechen, "not spoofable"). Deckt sich woertlich mit der Task-Beschreibung von TASK-92 und mit services/webui/idp-proxy.conf:14 (nginx setzt X-Forwarded-For $remote_addr).

2) Entscheidung gegen Pinning nachvollziehbar begruendet: JA
- README:89-90 dokumentiert das bewusste Nicht-Pinnen plus die /24-pro-Projekt-Vergabe aus dem Pool.
- Die tragende Begruendung steht im zitierten Bestand, auf den die Notiz verweist: podman-compose.yml:626-628 ("calc-net has no pinned subnet, so rootless podman assigns each compose project a /24 out of its 10.89.0.0/16 pool; the /16 is the smallest stable superset across hosts and projects") und config/idp/rauthy.cfg:25-26 (Pool "assigned per host and per compose project"). Host- und Projektvarianz als Grund gegen ein festes Subnetz ist damit im Repo nachvollziehbar; ein festes /24 loeste die Varianz nicht und kollidierte im geteilten Pool. Doku-Notiz und Compose-Kommentar widersprechen sich nicht, sie ergaenzen sich.

3) Technische Korrektheit gegen die zitierten Stellen: JA, keine Abweichung gefunden
- podman-compose.yml:624-630: TRUSTED_PROXIES=10.89.0.0/16 im idp-Service, Kommentar nennt nginx/webui als einzigen TLS-Entry und einzige erwartete Proxy-Instanz auf calc-net. calc-net selbst ist ohne gepinntes Subnetz definiert (podman-compose.yml:7, driver bridge, kein ipam-Subnet).
- config/idp/rauthy.cfg:22-28: proxy_mode=true, trusted_proxies bewusst nicht gesetzt, Env als einzige Quelle - konsistent zur README-Aussage (README:87 verweist auf dieselbe Quelle).
- tests/unit/trusted-proxies-config.bats:5-8 nennt dieselbe Invariante (nginx einziger Entry/Proxy, genau eine Definition 10.89.0.0/16); Test 101-124 belegt webui als einzigen publizierten Entry (8443:8443) und idp nur intern exponiert (podman-compose.yml:637-638 expose 8443). Die README-Aussagen zu Entry- und Vertrauenslage sind damit gedeckt.

4) Platzhalter {{...}}: keine offenen
- Einziger {{...}}-Treffer im geaenderten Abschnitt ist config/idp/README.md:93, die legitime Go-Template-Syntax des podman --format (oben live mit Exit 0 ausgefuehrt). <project> ist ein gewollter Shell-Platzhalter fuer den Projektnamen, kein unersetztes {{...}}-Template. Sonst keine Platzhalter im Diff.

5) Uebrige Judge-Pruefpunkte
- Vorherige Gate-Auflagen: keine offenen zu TASK-92 (Task ohne Kommentare vor diesem Votum, Status In Progress). Der Vorgaenger TASK-73 (F2-Ursprung) ist Done; die aus TASK-91 stammende Bats-Absicherung ist in origin/main enthalten.
- Doku im selben Task aktualisiert: ja, der README-Abschnitt ist der Task-Inhalt selbst; Commit 365be23 beruehrt ausschliesslich config/idp/README.md.
- Neue TODO-Kommentare ohne Task: keine (grep TODO im Diff leer).

Ergebnis: PASS, keine Auflagen. Der Task erfuellt die Dokumentations-Option vollstaendig; gegen das Pinnen ist die Entscheidung aus README plus Compose-Kommentar nachvollziehbar begruendet, die Aussagen sind gegen podman-compose.yml, rauthy.cfg und trusted-proxies-config.bats belegt.
---

author: orchestrator
created: 2026-12-17 17:11
---
Decision: document, do not pin (a fixed /24 inside the shared rootless pool would collide across compose projects and does not remove the host variance). Judge: PASS. Review: PASS (F1-F4 incorporated). Docs gate: no CHANGELOG entry. Merged via PR https://github.com/mc-chaos/Verteilter-Taschenrechner-Java/pull/72, commit 00597155b2f49a9076994f1ec48f3e9ce25ecbb5.
---
<!-- COMMENTS:END -->
