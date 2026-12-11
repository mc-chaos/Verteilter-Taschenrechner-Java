# Architecture Decision Records (ADR)

[README](../../README.md) → [docs/index.md](../index.md) →
[architecture.md](../architecture.md) → **adr/README.md**

Dieses Verzeichnis enthält die Architecture Decision Records (ADRs) des Projekts.

## Zweck

ADRs dokumentieren wichtige Architektur- und Technologieentscheidungen
nachvollziehbar: Kontext, Entscheidung, Konsequenzen und Alternativen.

## Task-Pflicht

Ein ADR entsteht nie ohne Task. Sobald `backlog/` initialisiert ist, braucht
jeder ADR einen **eigenen Task vom Typ `decision`**, der den Record über
`--doc` verlinkt; der Record nennt die Task-ID zurück. Solange es kein
initialisiertes Backlog gibt (Pre-Projekt), entfällt die Task-ID, und der Pull
Request ist der Nachweis. Ab Projektstart gilt die Task-Pflicht ohne Ausnahme.
Siehe [Task-Management](../task-management.md) und
[Grundprinzipien](../principles.md).

## Namenskonvention

```text
ADR-NNN-{{kurztitel}}.md
```

- `NNN` dreistellig und fortlaufend (ADR-001, ADR-002, ...).
- `{{kurztitel}}` in kebab-case.
- Nur Buchstaben, Ziffern und `-`.

## Status-Werte

| Status | Bedeutung |
|--------|-----------|
| `proposed` | Vorschlag, noch nicht entschieden |
| `accepted` | angenommen und gültig |
| `rejected` | abgelehnt |
| `deprecated` | veraltet, aber noch referenziert |
| `superseded` | durch eine neuere ADR ersetzt (Verweis angeben) |

## Vorlage

Neue ADR-Datei anhand dieser Vorlage anlegen:

````markdown
# ADR-NNN: {{titel}}

## Datum und Autor

- **Datum:** {{YYYY-MM-DD}}
- **Autor:** {{Name oder Rolle}}

## Task-ID

`{{task-id}}`

## Status

`proposed`

## Kontext

{{warum-ist-eine-entscheidung-noetig}}

## Entscheidung

{{entscheidung}}

## Konsequenzen

- Positiv: {{positive-konsequenzen}}
- Negativ: {{negative-konsequenzen}}
- Risiken: {{risiken}}

## Alternativen

- {{alternative}} — verworfen, weil {{grund}}

## Referenzen

- {{referenzen}}
````

## Index

| ADR | Title | Status |
|-----|-------|--------|
| [ADR-001](ADR-001-h2-instead-of-hbase.md) | H2 instead of Apache HBase | accepted |
| [ADR-002](ADR-002-spring-web-services.md) | Spring Web Services with a hand-maintained WSDL | accepted |
| [ADR-003](ADR-003-async-soap-with-jms-request-reply.md) | Async SOAP with JMS request-reply | accepted |
| [ADR-004](ADR-004-scratch-with-jlink.md) | Java services on scratch with jlink | proposed |
| [ADR-005](ADR-005-dispatch-seam-for-m3.md) | Dispatch seam for M3 | accepted |
| [ADR-006](ADR-006-unauthenticated-otlp-endpoint.md) | Unauthenticated OTLP endpoint | accepted |
| [ADR-007](ADR-007-java-25-and-maven.md) | Java 25 LTS and Maven | accepted |
| [ADR-008](ADR-008-activemq-artemis.md) | ActiveMQ Artemis | accepted |

## Prozess

1. Feature-Branch erstellen (siehe [AGENTS.md](../../AGENTS.md)).
2. Neue ADR-Datei aus der Vorlage anlegen.
3. Die Task-ID des auslösenden Tasks in der Record-Datei nennen. Der Task hat
    den Typ `decision` und verlinkt die Datei über `--doc`.
4. Hier im Index eintragen und ggf. in
    [architecture.md](../architecture.md) verlinken.
5. Pull Request öffnen und mergen.
