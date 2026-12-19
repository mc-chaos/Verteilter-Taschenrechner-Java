# Judge-Votum TASK-40.3 — OTLP exporter + log correlation

- **Task:** TASK-40.3 (Abnahmekriterien in
  `backlog/tasks/task-40.3 - OTLP-exporters-for-all-services-with-log-correlation.md`)
- **Gate:** judge
- **Datum:** 2026-12-18
- **Geprüfter Stand:** Worktree `worktrees/M5/task-40-3-otlp-exporters`,
  Branch `M5/task-40-3-otlp-exporters`, HEAD `b59f746`
  (`02f1b66` smith Code, `b59f746` governance Docs; Basis `3001821`
  = PR #90) · PR #91
- **Votum:** `fail-mit-Auflagen` (bedingtes PASS: AC1/AC3 erfüllt,
  AC2 nicht verifiziert)

## Eigener Nachweis

- Eigener Lauf `./mvnw -q -o test` im Worktree auf HEAD `b59f746` →
  Exit 0; Surefire-XML danach: **287 Tests, 0 Failures, 0 Errors,
  0 Skipped** (deckt sich mit dem vorgelegten Nachweis). Der Lauf war
  nötig, weil die vorgefundenen Surefire-Artefakte von 17:25 stammen,
  die Commits aber erst 17:54/17:57 entstanden sind.
- Test-Log enthält
  `OtlpMeterRegistry ... Publishing metrics ... to http://otel-collector:4318/v1/metrics`
  → die Metriken zielen tatsächlich auf den Collector.
- `git diff 3001821..HEAD --stat` → 22 Dateien; **keine** Datei unter
  `src/test` (keine neuen Tests).
- `git diff 3001821..HEAD | grep TODO` → keine neuen `TODO`/`FIXME`.
- Endpoint-Auflösung der drei Signale gegen Spring Boot 4.2.0 geprüft
  (`javap` auf `OtlpProperties.resolveEndpoint` in den
  Tracing-/Logging-ConnectionDetails, `OtlpMetricsExportAutoConfiguration`):
  alle lesen die gemeinsame Property `management.opentelemetry.otlp.endpoint`.

## Kriterien

- **#1 Backend/Frontend/Operator exportieren traces/metrics/logs per
  OTLP zum Collector: erfüllt auf Konfigurationsebene.** Alle drei
  Module bringen `spring-boot-starter-opentelemetry`,
  `opentelemetry-exporter-otlp`, `micrometer-registry-otlp` und
  `opentelemetry-logback-appender-1.0` (`backend/pom.xml:61-82`,
  `frontend/pom.xml:62-82`,
  `backend/operator-service/pom.xml:30-50`); die Endpoint-Property ist je
  Dienst gesetzt (`backend/src/main/resources/application.yml:47-51`,
  `frontend/.../application.yml:79-83`,
  `backend/operator-service/.../application.yml:32-36`), die Appender-
  Verkabelung steht in den drei `logback-spring.xml:13-21` plus
  `OtlpLoggingConfig.java:22-25`. Die tatsächliche Zustellung aller drei
  Signale bis zum Collector ist damit noch nicht beobachtet (siehe
  Auflage 2).
- **#2 Log-Records tragen Trace-ID und Span-ID des aktiven Requests:
  NICHT verifiziert.** Statische Stütze vorhanden (OTel-Appender,
  `captureMdcAttributes traceId,spanId`, Installation des SDK), aber
  weder ein Test noch ein Laufzeit-Nachweis zeigt einen exportierten
  Log-Record mit den IDs des aktiven Requests. Die AC verlangt
  Laufzeitverhalten; „läuft“ ist keine Aussage.
- **#3 Kein Dienst exportiert an ein zweites Ziel: erfüllt.** Je Dienst
  genau ein Endpoint (`management.opentelemetry.otlp.endpoint`, ohne
  signal-spezifische Überschreibung), keine Zipkin/Jaeger-/zweite
  Exporter-Konfiguration im Repo (`grep` nach `4317|4318|zipkin|jaeger`:
  nur Collector-seitige Einträge und die eine Service-Adresse); das WebUI
  sendet ausschließlich an `/otlp/v1/traces` (`services/webui/otel.js:115`).
  Die mehreren Exporter des Collectors (`config/otel-collector.yaml:36-44`)
  sind Collectoren, keine Dienste.

## Warum AC2 offen ist

Der Compose-Stack ist nicht gesund startbar (fehlende `secrets/`,
`idp`/`step-ca` unhealthy) und otel-tui ist ein Host-Tool; ein
Ende-zu-Ende-Blick auf einen Log-Record ist hier nicht möglich. Ein
automatisierter Test, der innerhalb eines aktiven Spans loggt und die
Trace-/Span-ID am exportierten Record prüft, fehlt ebenfalls. Die
Konfiguration ist plausibel, aber nicht belegt.

## Auflagen (einzeln prüfbar)

1. Auf einem gesunden Stack einen Log-Record aus jedem der drei Dienste
   (backend, frontend, operator) in otel-tui bzw. `debug`-Exporter
   zeigen, dessen `trace_id`/`span_id` zur ID des auslösenden Requests
   passt (AC2).
2. Mindestens je einen Span, eine Metrik und einen Log pro Dienst beim
   Collector ankommen sehen und das als Kommentar/Nachweis zum Task
   belegen (Ende-zu-Ende-Teil von AC1).
3. Erst danach AC2 (und AC1 vollständig) abhaken; AC1 und AC3 dürfen in
   der Konfigurations-Bedeutung bereits als erfüllt gelten.

## Auflagen aus früheren Gates

Keine offenen aus früheren Gates zu diesem Task; die offenen AC3/AC4 von
TASK-40.2 sind Sache des Parent-Tasks, keine Auflage dieses Tasks.

## Hinweis

Das PR-Diff ändert in `backend/src/main/resources/application.yml:74`
den Default von `calculator.idp.client-secret` von leer auf
`replace-me`. Das ist kein AC-Mangel, untergräbt aber den kommentierten
Fail-closed-Gedanken („a missing value fails the operator call closed“)
und gehört ins Review.

Nur Abnahmekriterien und Nachweise geprüft, nicht Stil oder Architektur.
