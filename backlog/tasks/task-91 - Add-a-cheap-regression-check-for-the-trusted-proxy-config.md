---
id: TASK-91
title: Add a cheap regression check for the trusted-proxy config
status: Done
assignee: []
created_date: '2026-12-15 21:58'
updated_date: '2026-12-17 16:59'
labels:
  - testing
  - config
  - m4
dependencies: []
type: task
ordinal: 206000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F3/F4 of TASK-73: no automated check prevents config drift (e.g. exactly one TRUSTED_PROXIES definition with /16, no value in rauthy.cfg) and the Env-over-file precedence is only assumed. Add a bats/grep test and mark the precedence as 'per Rauthy docs' or prove it once.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-17 16:50
---
Judge-Votum TASK-91: PASS
Geprueft gegen HEAD e3b0673 (Branch M4/task-91-trusted-proxy-check, Role: prover, Task: TASK-91) ueber origin/main. Keine formale AC im Task; geprueft gegen die Task-Beschreibung (Review F3/F4 von TASK-73). Keine Datei geaendert, Worktree-Status sauber.

1) Drift-Check exakt eine Definition mit /16 und kein Wert in rauthy.cfg: ERFUELLT
- tests/unit/trusted-proxies-config.bats:50-71 zaehlt aktive TRUSTED_PROXIES-Definitionen in podman-compose.yml (Listen- und Mapping-Syntax, Kommentare ignoriert, :40-42), verlangt genau 1 (:57-61), verlangt Lage im idp-Service mit Nichtleer- und Image-Kontrolle (:51-55, :64-65) und exakten Wert 10.89.0.0/16 (:68-70). Ist-Zustand: podman-compose.yml:630 - TRUSTED_PROXIES=10.89.0.0/16, einziger Treffer.
- :73-83 verlangt keine aktive trusted_proxies-Zuweisung in config/idp/rauthy.cfg; Ist-Zustand nur Kommentar :23-28, grep auf eine aktive Zuweisung liefert keine Zeile.

2) Nicht vakuum (Positivkontrolle und Drift-Gegenprobe): ERFUELLT
- Eingebaute Positivkontrolle :74-77: Das cfg-Praedikat muss die synthetische aktive Zeile trusted_proxies = ["10.89.0.0/16"] erkennen, sonst Fail. IdP-Block-Kontrolle :52-55 und Webui-Block :92-96 verhindern leere oder falsche Extraktion.
- Eigene In-Memory-Gegenproben mit den exakten Mustern der Datei: zweizeiliges Drift-Input (2 Definitionen, /16 und /24) -> Praedikat zaehlt 2 (Test verlangt 1, :59); /24-Input -> extrahierter Wert [10.89.0.0/24] ist ungleich gefordertem [10.89.0.0/16] (:69); synthetische cfg-Zeile wird erkannt, die echte rauthy.cfg liefert keine Trefferzeile. Die Prueflogik ist durchgehend grep, Zaehlung und Gleichheit ohne Leerpfad zum Bestehen.

3) Praezedenz Env vor Datei als unbelegt markiert: ERFUELLT
- :10-14: per Rauthy docs, environment variables take precedence, ausdruecklich mit This test does not prove that precedence at runtime; it is taken per Rauthy docs, plus erzwungener Konsequenz (Wert nur in der Compose-Env, kein aktiver cfg-Wert). Entspricht der Task-Alternative mark as per Rauthy docs or prove once.
- Hinweis H1 (keine Auflage, nicht Teil dieses Commits): config/idp/rauthy.cfg:23-24 und podman-compose.yml:629 formulieren die Praezedenz weiterhin unbedingt (environment overrides). Das ist Bestand aus TASK-73 und liegt ausserhalb der prover-Schreibrechte (config/ = warden); bei Gelegenheit durch warden/governance auf per Rauthy docs angleichen. Kein Mangel der Lieferung dieses Tasks.

4) Kein Produktionscode geaendert: ERFUELLT
- git diff origin/main..HEAD: 1 Datei, +105 Zeilen, nur tests/unit/trusted-proxies-config.bats (A), Commit e3b0673 mit Role: prover / Task: TASK-91. podman-compose.yml und config/idp/rauthy.cfg unveraendert.
- Zusaetzlich abgedeckt (Aufgabenkontext F3/F4, ueber die Mindestforderung hinaus): genau ein veroeffentlichter Port, Webui 8443:8443, IdP ohne ports mit expose (:85-105; Ist: podman-compose.yml:637-638 und :744-745).

5) Ausfuehrung und uebrige Pruefpunkte:
- bats tests/unit/trusted-proxies-config.bats im Worktree: 1..3, ok 1/2/3, EXIT=0.
- Keine neuen TODO-Kommentare im Diff (grep TODO leer). Keine offenen Auflagen aus frueheren Gates im Task; TASK-73-Judge PASS, die Review-Funde F3/F4 sind genau dieser Task. Git-Status des Worktrees nach der Pruefung sauber.
- Dokumentation im selben Task: Invarianten- und Praezedenzbegruendung im Testkopf :2-19; CHANGELOG/README sind Sache des Documentation-Gates (chronicler), nicht dieses prover-Commits.

Urteil: PASS - geforderter Drift-Check vorhanden, nicht vakuum, Praezedenz korrekt als per Rauthy docs unbelegt markiert.
---

author: orchestrator
created: 2026-12-17 16:59
---
Judge: PASS. Review: PASS (F1 fixed, F2-F4 filed as TASK-105). Test gate: PASS (3/3 new, 16/16 unit, shellcheck clean). Docs gate: no change needed. Merged via PR https://github.com/mc-chaos/Verteilter-Taschenrechner-Java/pull/71, commit 6919aaf8945d3e77093d33fb1346f039ef3eafad.
---
<!-- COMMENTS:END -->
