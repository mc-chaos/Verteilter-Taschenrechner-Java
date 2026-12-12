# Judge-Votum TASK-22 — M1.4: Härtung und Nachweis (Neuprüfung)

- **Task:** TASK-22 (Abnahmekriterien #1–#3)
- **Gate:** judge
- **Datum:** 2026-12-12
- **Geprüfter Stand:** Worktree `worktrees/m1-task-22-hardening`, Branch
  `M1/task-22-hardening`, Commit `7e5c43f` (HEAD `3103a05` fügt nur dieses
  Votum hinzu; `ca122b7`, `df3c231`, `7ad9a5a`, `a93d87c` seit `ae97992`)
- **Votum:** `pass` (ersetzt `fail-mit-Auflagen` vom Erstvotum)

## Eigener Nachweis

- Robot-E2E gegen den laufenden Stack: `.venv/bin/robot
  tests/e2e/calculator.robot` → Exit 0, `4 tests, 4 passed, 0 failed`
  (eigener Lauf; deckt sich mit dem Validator-Gate).
- Observability-Proof: `bash tests/observability/trace_propagation.sh` →
  Exit 0, `PASS: trace ee4f46002eab8aa722aa7ecee0b3ddbe continued across
  frontend -> backend`, Frontend-Span `93ac9b4e77c879ff`, Backend-Span
  `1e2bf4cc42fe3d57`, Correlation-ID `be20962b-d508-4037-8c50-cd5232ec25ac`
  (eigener Lauf; deckt sich mit dem Validator-Nachweis
  `6c7421a47da8ffddb242092e4146c1f7`).
- `nginx -t` im WebUI-Container → Exit 0 (`syntax is ok`, `test is
  successful`; nur die vorbekannte MIME-Warnung).
- Keine neuen `TODO`-Kommentare ohne Task (`git diff ae97992..HEAD` →
  keine Treffer).

## Abnahmekriterien

- **#1 E2E-Tests grün gegen den frischen Stack: erfüllt.** Eigener
  Robot-Lauf oben (Exit 0, 4/4). Die Suite
  (`tests/e2e/calculator.robot:11-14`) prüft u. a. `6 * 7 = 42` inkl.
  History; API-Spot-Check gegen denselben Stack: `POST /api/calculate`
  `6 mul 7` → `{"status":"done","result":"42"}`.
- **#2 Observability-Test grün: erfüllt.** Eigener Lauf oben (Exit 0).
  Die seinerseits geforderten Eigenschaften sind im Skript hart geprüft:
  genau ein Trace zur Correlation-ID als Span-Attribut
  (`tests/observability/trace_propagation.sh:121`), Frontend- und
  Backend-Span desselben Trace (`:129-131`), verschiedene Span-IDs
  (Schlussprüfung im Skript). Voraussetzungen im Code:
  `CalculationController.java:94-95` taggt `correlationId`/`correlation.id`
  auf dem Frontend-Span; `nginx.conf:27-30,44` leitet eine 16-Hex-Span-ID
  aus `$request_id` ab (W3C-`traceparent`); `config/otel-collector.yaml:20`
  setzt `verbosity: detailed`. Die Härtung in `ca122b7` ist vorhanden:
  `CleanupCli.java:116` verweigert `--apply` ohne interaktives Terminal
  (Exit 2), `:186-190` hängt den Rollback-Fehler als suppressed an, statt
  die `SQLException` zu maskieren.
- **#3 CHANGELOG aktualisiert: erfüllt (nach Auflage A1).** Commit
  `7e5c43f` (`Role: governance`) ergänzt unter `## [Unreleased]`
  (`CHANGELOG.md:9`) fünf Einträge zu M1.4: Correlation-ID-Tagging
  (`:34`), Trace-Propagation-Nachweis (`:36`), Collector-Debug-`detailed`
  (`:55`), Cleanup-CLI-Härtung (`:70`) und 16-Hex-W3C-Span-ID (`:73`).
  Beleg: `git diff ae97992..HEAD -- CHANGELOG.md` zeigt genau diese
  13 eingefügten Zeilen. Im Erstvotum war #3 nicht erfüllt (leerer Diff,
  kein M1.4-Eintrag); das ist durch A1 geschlossen.

## Auflagen aus früheren Gates

Keine offenen Auflagen zu TASK-22. Das Judge-Votum zu TASK-21 ist `pass`
(Erstauflagen A1–A3 geschlossen, `review/judge/TASK-21.md:8,19-36`); kein
früheres Votum nennt TASK-22 (`grep -rn TASK-22 review/` → keine Treffer
vor diesem Votum). Die dort vermerkte fehlende `--help`-Option der
Cleanup-CLI ist kein Abnahmekriterium und bleibt Hinweis, keine Auflage.

## Auflage aus dem Erstvotum — geschlossen

- **A1:** geschlossen durch `7e5c43f` (siehe Kriterium #3 oben). Seit
  `a93d87c` ändern `7e5c43f` und `3103a05` nur `CHANGELOG.md` und dieses
  Votum (`git diff --stat a93d87c..HEAD` → 2 Dateien); #1 und #2 sind
  daher wie im Erstvotum angekündigt nicht erneut geprüft, ihre
  Nachweise oben gelten unverändert. Keine weiteren Auflagen offen.

## Hinweise (keine Auflagen)

- Container-Härtung laut Aufgabenbeschreibung ist Bestand aus
  M1.1/M1.3, in diesem Task unverändert (`podman-compose.yml:21-28`
  u. a. `read_only`, `tmpfs`, `cap_drop: ALL`, `user: "1001:1001"`); sie
  ist nicht Teil der Abnahmekriterien #1–#3 und wurde nicht als
  Mangel gewertet.

Nur Abnahmekriterien und Nachweise geprüft, nicht Stil oder Architektur.
