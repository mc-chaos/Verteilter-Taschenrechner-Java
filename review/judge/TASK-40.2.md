# Judge-Votum TASK-40.2 — OTLP pipeline for traces / metrics / logs

- **Task:** TASK-40.2 (Abnahmekriterien in
  `backlog/tasks/task-40.2 - OTLP-pipeline-for-traces-metrics-logs.md`)
- **Gate:** judge
- **Datum:** 2026-12-18
- **Geprüfter Stand:** Worktree `worktrees/M5/task-40-2-otlp-pipeline`,
  Branch `M5/task-40-2-otlp-pipeline`, HEAD `95fee17`
  (`d900e46` warden `config/otel-collector.yaml`,
  `95fee17` governance `CHANGELOG.md`; Vergleichsbasis `origin/main` =
  `4275363`)
- **Votum:** `fail-mit-Auflagen` (bedingtes PASS: AC1/AC2 erfüllt,
  AC3/AC4 offen)

## Diff

`git diff origin/main...HEAD` → 2 Dateien:
`config/otel-collector.yaml` (+11/-0) und `CHANGELOG.md` (+5/-0).
Die zwei Commits sind sauber getrennt (Config von warden, Changelog von
governance).

## Eigener Nachweis

- `python3 -c "yaml.safe_load(...)"` → Exit 0;
  `service.pipelines` = `['traces','metrics','logs']`,
  `receivers` = `['otlp']`, `exporters` = `['otlp','otlphttp','debug']`.
- `yamllint -d relaxed config/otel-collector.yaml` → Exit 0.
- `otelcol-contrib validate --config=config/otel-collector.yaml` →
  **nicht reproduzierbar**: das lokal installierte
  `otelcol-contrib 0.75.0` kennt keinen `validate`-Unterbefehl
  (`Error: unknown command "validate"`, Exit 1). Der vom Lane gemeldete
  `validate`-Lauf (`Exit 0`) ist mit dem vorhandenen Werkzeug nicht
  nachvollziehbar; die Compose-Image-Version ist
  `opentelemetry-collector-contrib:0.167.0`
  (`podman-compose.yml:521`), dort existiert der Unterbefehl, er konnte
  hier aber nicht ausgeführt werden (Image/Stack nicht gestartet).
- Keine neuen `TODO`/`FIXME` ohne Task (`git diff origin/main...HEAD |
  grep -n TODO` → keine Treffer).

## Kriterien

- **#1 Receiver und Exporter für traces/metrics/logs definiert:
  erfüllt.** `config/otel-collector.yaml:24-34` (Receiver `otlp` mit
  http `:4318` und grpc `:4317`, deckt alle drei Signale ab),
  `:36-44` (Exporter `otlp`, `otlphttp`, `debug`), `:66-75` (drei
  Pipelines `traces`, `metrics`, `logs`, je `receivers: [otlp]` und
  `exporters: [otlp, otlphttp, debug]`).
- **#2 Dienste erreichen den Collector nur über nginx unter /otlp/:
  erfüllt.** `services/webui/nginx.conf:108-116` bedient
  `location /otlp/` und proxy't auf `http://otel-collector:4318/`
  (Präfix wird abgeschnitten: `/otlp/v1/{traces,metrics,logs}` →
  `/v1/*`). Der `otel-collector` veröffentlicht **keinen** Host-Port
  (`podman-compose.yml:518-545` ohne `ports:`), der externe OTLP-Zugang
  ist also ausschließlich nginx `/otlp/`. Der gemeinsame `otlp`-Receiver
  bedient alle drei Signale über denselben Pfad, daher deckt `/otlp/`
  nun /v1/traces, /v1/metrics und /v1/logs einheitlich ab. (Intern
  sprechen die Compose-Dienste den Collector direkt über
  `OTEL_EXPORTER_OTLP_ENDPOINT: http://otel-collector:4318` an,
  z. B. `podman-compose.yml:65,201`; das ist bestehende Architektur,
  vom Diff nicht berührt, und kein Host-Zugang.)
- **#3 otel-tui zeigt traces/metrics/logs aus dem Compose-Stack:
  NICHT verifiziert.** Kein Laufzeit-Nachweis vorgelegt; otel-tui ist ein
  Host-Tool (`config/otel-collector.yaml:1-3`), der Stack ist hier nicht
  gesund startbar (siehe unten). Keine Behauptung „erfüllt“ zulässig.
- **#4 Ein Neustart des Stacks hält die Pipeline funktionsfähig:
  NICHT verifiziert.** Der Config-Kommentar `:64-65` („stateless … no
  queue to drain“) ist eine Begründung, kein Nachweis. Ein echter
  Restart-Test fehlt.

## Warum AC3/AC4 offen sind

Der Compose-Stack ist im aktuellen Checkout nicht gesund startbar:

- `secrets/` fehlt sowohl im Worktree als auch im Haupt-Checkout
  (`ls secrets` → „Datei oder Verzeichnis nicht gefunden“); Compose mountet
  zahlreiche Secret-Dateien, z. B. `./secrets/idp/frontend.conf`,
  `./secrets/mtls/frontend/tls.crt` (`podman-compose.yml:79,86-90`).
- Im laufenden `task-34-authentication`-Stack sind `step-ca` und `idp`
  `Up … (unhealthy)` (`podman ps`), der Collector hängt per
  `depends_on: idp: service_healthy` an einem gesunden IdP
  (`podman-compose.yml:529-531`).

Ein Steckenbleiben an fehlenden Secrets bzw. ungesunden Abhängigkeiten
ist kein Mangel des Diffs, aber AC3/AC4 sind ohne gesunden Stack nicht
prüfbar und dürfen nicht abgehakt werden. Die Task-Datei zeigt alle vier
ACs unverändert als `- [ ]` (nicht fälschlich als erfüllt markiert).

## Auflagen (einzeln prüfbar)

1. Einen gesunden Compose-Stack herstellen (Secrets vorhanden,
   `idp`/`step-ca` healthy) und mit otel-tui je mindestens einen Span,
   eine Metrik und ein Log aus dem Stack empfangen; Ergebnis als
   Kommentar/Nachweis zum Task belegen (AC3).
2. Den Stack neu starten und erneut alle drei Signale in otel-tui
   nachweisen (AC4).
3. Erst danach AC3 und AC4 abhaken. AC1/AC2 dürfen abgehakt werden.

## Auflagen aus früheren Gates

Keine offen: `grep -rn "TASK-40.2" review/` vor diesem Votum → keine
Treffer; die Task-Datei enthält keine Gate-Kommentare.

## Hinweis zur Nachweislage

Der gemeldete `otelcol-contrib validate`-Nachweis ist mit dem lokal
installierten `0.75.0` nicht reproduzierbar (kein `validate`). Für die
statichen AC1/AC2 ist das nicht entscheidend (YAML-Parse und Struktur
sind oben selbst geprüft), für spätere Gate-Nachweise sollte aber das
tatsächlich verwendete Werkzeug samt Version genannt werden.

Nur Abnahmekriterien und Nachweise geprüft, nicht Stil oder Architektur.
