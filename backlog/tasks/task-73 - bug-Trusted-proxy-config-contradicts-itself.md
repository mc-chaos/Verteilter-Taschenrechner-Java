---
id: TASK-73
title: '[bug] Trusted proxy config contradicts itself'
status: Done
assignee: []
created_date: '2026-12-15 15:05'
updated_date: '2026-12-15 22:01'
labels:
  - bug
  - m4
  - config
dependencies: []
ordinal: 188000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Context: M4/TASK-34.7. rauthy.cfg (line 23) contradicts podman-compose.yml (line 575) regarding trusted proxy configuration.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-15 21:54
---
Judge-Votum TASK-73: PASS
Commit a6771c1 (Branch M4/task-73-trusted-proxy), nur gelesen und geprueft, keine Datei geaendert.

1) Widerspruch beseitigt (eine Quelle, ein CIDR): ERFUELLT
- grep -RnE "TRUSTED_PROXIES=|trusted_proxies[[:space:]]*=" ueber podman-compose.yml, config/, scripts/ ergibt genau 1 Definition: podman-compose.yml:586 TRUSTED_PROXIES=10.89.0.0/16.
- config/idp/rauthy.cfg:23-28 traegt keinen Wert mehr, nur Begruendung mit Verweis auf die Env-Quelle.
- Diff a6771c1: in podman-compose.yml nur der Kommentar geaendert, CIDR unveraendert; in rauthy.cfg Wert durch Kommentar ersetzt.

2) Begruendung stichhaltig: JA (Kern verhaltensbewiesen)
- Env-Wirksamkeit, Rauthy 0.38.3 validate-config gegen die rauthy.cfg aus dem Worktree mit Dummy-Secrets: ohne TRUSTED_PROXIES Panic "server.proxy_mode is set but server.trusted_proxies is empty" (rc 139); mit TRUSTED_PROXIES=10.89.0.0/16 "Rauthy Config ... is valid" (rc 0). Die Env-Variable allein fuellt server.trusted_proxies wirksam; die behauptete Praezedenz Env vor Datei ist fuer den Ist-Zustand funktional irrelevant (Datei traegt keinen Wert) und nicht widerlegt.
- Rootless-Pool: podman network inspect auf diesem Host zeigt /24-Zuweisungen aus 10.89.0.0/16 (10.89.0.0/24, 10.89.4.0/24, 10.89.5.0/24); calc-net ist in podman-compose.yml:6-8 ohne festes Subnetz definiert. Der alte cfg-Wert /24 haette nur eine einzelne Projektzuweisung abgedeckt.
- Proxy-Abdeckung: nginx (webui auf calc-net) setzt X-Forwarded-For (services/webui/idp-proxy.conf:13) und proxied zu idp:8443; jede /24-Zuweisung aus dem Pool ist Teilmenge der /16, also abgedeckt.

3) Breite /16: Hinweis, kein Mangel dieses Tasks
- /16 umfasst 65536 statt 256 Adressen; eine /24 waere enger, ohne Subnetz-Pin aber nicht stabil (Host-Nachweise oben). Die Breite bestand schon vor a6771c1 (Compose-Wert unveraendert) und ist nicht Gegenstand von TASK-73. Innerhalb eines Stacks aendert sie die Vertrauenslage nicht wesentlich: alle 17 calc-net-Services erreichen idp:8443 direkt, ihre IPs liegen in der zugewiesenen /24, Teilmenge der /16. Subnetz-Pin oder feste webui-IP waere eine Architektur-/Review-Frage (vertretbarer Folge-Task), keine Auflage fuer TASK-73.

4) Uebrige Pruefpunkte
- Nachweise reproduziert: YAML-Parse OK; podman-compose config -q mit Dummy-Env Exit 0 (podman-compose 1.6.0).
- Keine neuen TODO-Kommentare im Diff; keine frueheren Auflagen vorhanden (Task ohne AC/DoD und ohne Kommentare).
- Dokumentation: Begruendungskommentare in beiden geaenderten Dateien; CHANGELOG-Eintrag zu TASK-73 liegt im Worktree vor (uncommitted, nicht Teil von a6771c1).

Urteil: PASS - der benannte Widerspruch ist beseitigt, die Loesung ist belegt.
---

author: orchestrator
created: 2026-12-15 22:01
---
Judge: PASS. Review (paladin): PASS with F1-F4/R1 filed as TASK-88..92 follow-ups (see TASK-90/91/92). Docs: CHANGELOG. Merged via PR 55, commit 9fa0cbe.
---
<!-- COMMENTS:END -->
