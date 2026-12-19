---
id: TASK-105
title: Harden the trusted-proxy config test
status: Done
assignee: []
created_date: '2026-12-17 16:59'
updated_date: '2026-12-18 07:47'
labels:
  - testing
  - config
  - m4
dependencies: []
type: task
ordinal: 220000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F2-F4 of TASK-91: F2 - the parsers are format-sensitive (mapping form with list value, quoted values, inline comments, quoted keys, YAML merge keys) and would report a semantically correct state as an error; F3 - network_mode: host on idp would not be detected; F4 - only podman-compose.yml is checked, an override file or COMPOSE_FILE entry point would be uncovered.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: paladin
created: 2026-12-17 20:19
---
Review: PASS (paladin). YAML-parser error paths are fail-closed (missing PyYAML -> setup fail, invalid YAML -> count 0, ports pipeline -> webui empty), real errors stay visible (/24 drift, duplicate, exact /16), F3 positive control is meaningful, no coverage weakened vs the older version. Non-blocking: F1 the F4 tripwire misses the second documented start path (step-ca-init.sh recommends podman-compose up without -f, which auto-loads compose.yaml/compose.yml/docker-compose.yml/docker-compose.yaml); F2 the pin is only checked for existence, not exclusivity (compose-up.sh ends on "$@", so -f other.yml could be merged); F3 the rauthy.cfg check is regex-based and would miss a TOML dotted key.
---

author: judge
created: 2026-12-18 06:50
---
Judge: PASS – Bewertet: Diff origin/main..HEAD (0e12e76..dc90ef5, nur tests/unit/trusted-proxies-config.bats und tests/unit/trusted_proxies_probe.py), `bats tests/unit/trusted-proxies-config.bats` = 6/6 ok im Worktree. Der Task hat keine Abnahmekriterien/DoD; bewertet wurde die Beschreibung (TASK-91-F2 bis F4) und das Review-Votum von paladin (PASS, keine Konditionen).

TASK-91-F2 (Format-Sensitivität) erfüllt: trusted_proxies_probe.py:31-38 liest per yaml.safe_load; trusted-proxies-config.bats:95-150 deckt Listeneintrag, Mapping-Skalar, quotierte Keys/Werte, Inline-Kommentar, Flow-/Block-Liste und Merge-Key ab; Negativkontrollen /24 und Duplikat in bats:152-165.
TASK-91-F3 (network_mode: host) erfüllt: bats:191-195 fordert leeren network_mode für idp, bats:200-210 belegt die Erkennung von host positiv.
TASK-91-F4 (Override/COMPOSE_FILE) im Kern erfüllt: bats:212-236 lehnt sechs Override-Dateinamen ab und prüft die Pin-Zeile in scripts/compose-up.sh:49. Restlücken siehe F1/F2, nicht blockierend.
Rauthy-cfg-Prüfung unverändert mit Positivkontrolle (bats:170-181), config/idp/rauthy.cfg:23 enthält nur den erklärenden Kommentar.

Nicht blockierende Findings:
F1: scripts/step-ca-init.sh:139 empfiehlt `podman-compose up --build` ohne `-f`; ein dort auto-geladenes compose.yaml/docker-compose.yml sähe die Drift-Prüfung nicht, da sie nur Override-Namen und die Pin-Zeile in compose-up.sh prüft.
F2: scripts/compose-up.sh:49 endet auf `"$@"`; ein zusätzliches `-f other.yml` würde gemerged, der Test prüft nur die Existenz der Pin-Zeile, nicht ihre Exklusivität.
F3: tests/unit/trusted-proxies-config.bats:59-61 erkennt trusted_proxies nur als Zuweisung am Zeilenanfang; ein TOML-Dotted-Key (z. B. server.trusted_proxies = ...) bliebe unentdeckt.
---

author: orchestrator
created: 2026-12-18 07:47
---
Merged via PR #79 (M4/task-34-merge → main), merge commit 034b9ea.
---
<!-- COMMENTS:END -->
