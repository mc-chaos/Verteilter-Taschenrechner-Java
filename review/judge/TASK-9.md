# Votum: judge — TASK-9

- **Task-ID:** `TASK-9`
- **Gate:** `judge`
- **Prüfer (Rolle oder Agent):** judge
- **Datum:** `2026-12-11`
- **Votum:** `pass`

## Befunde

Geprüfter Stand: Worktree `worktrees/m0-task-9-spike`, Branch
`M0/task-9-spike` (uncommitted: `docs/adr/`, `docs/architecture.md`,
`pom.xml`, `services/`, `src/`, `scripts/build-jlink-runtime.sh`).
Vorgängervotum dieses Gates: `fail-mit-Auflagen` (Backlog-Kommentar
#1) mit der einzigen Auflage A1 — die für den Pass-Lauf erforderliche
`--tmpfs /tmp`-Voraussetzung zu dokumentieren. Keine weiteren offenen
Auflagen; keine neuen `TODO`-Kommentare (`grep -rn TODO pom.xml src
services scripts docs/architecture.md
docs/adr/ADR-004-scratch-with-jlink.md` ohne Treffer). Vom Prüfer
nachgeprüft: `markdownlint` auf den geänderten Doku-Dateien Exit 0,
`shellcheck scripts/build-jlink-runtime.sh` Exit 0, Containerlauf
gegen `localhost/dc-spike` mit `--tmpfs /tmp` (s. u.).

- **A1 (Vorvotum, zu F1): geschlossen.** Die tmpfs-Voraussetzung ist
  jetzt an beiden geforderten Stellen dokumentiert:
  `services/backend/Containerfile:1` („Requires --tmpfs /tmp at
  runtime; the app writes temp files and fails without it") und
  `docs/architecture.md:92-93` („image requires a writable /tmp tmpfs
  mount (--tmpfs /tmp), otherwise startup fails"). Der Lauf ist damit
  aus den Artefakten allein reproduzierbar: Build über
  `scripts/build-jlink-runtime.sh` (`docs/architecture.md:82`;
  Modulliste `:20`, `jlink`-Aufruf `:31`, Host-Libs `:34-36`,
  Crypto-Policies `:39`), Port 8080 aus `Containerfile:11`.
  Nachprüfung des Prüfers: `podman run -d --tmpfs /tmp -p
  18082:8080 localhost/dc-spike` antwortet auf `/health` mit
  `{"status":"ok","javaVersion":"25.0.4","timeZone":"Europe/Berlin","locale":"en-US","tmpWritable":true,"httpsReachable":true,"httpsStatus":200,"user":"?"}`.
- **#1 Minimaler Spring-Boot-Dienst läuft als jlink-Laufzeit auf
  scratch: erfüllt.** `pom.xml:9,26` (Spring-Boot-Parent,
  `spring-boot-starter-web`), `SpikeApplication.java:6,10`;
  `services/backend/Containerfile:2-6,12` (`FROM scratch`,
  jlink-`target/runtime` nach `/opt/java`, Entrypoint `java -jar`);
  `scripts/build-jlink-runtime.sh:20,31` (festes Modullset,
  `jlink`-Erzeugung von `target/runtime`, `bin/java` im Worktree
  vorhanden); `docs/architecture.md:76-82` (Modulliste, Runtime-
  Größe, Build-Skript). Lauf mit dem dokumentierten tmpfs reproduziert
  (s. A1).
- **#2 CA-Zertifikate, Zeitzone, Locale und beschreibbares `/tmp`
  nachgewiesen: erfüllt.** CA-Zertifikate/HTTPS:
  `HealthController.java:52-66` (HTTPS-HEAD-Probe) mit
  `httpsStatus: 200` im Prüflauf und `docs/architecture.md:87-89,99`;
  Crypto-Material `Containerfile:5`, `scripts/build-jlink-runtime.sh:38-39`.
  Zeitzone: `timeZone: Europe/Berlin` (`docs/architecture.md:88,100`),
  `Containerfile:9`. Locale: `de-DE` nachgewiesen, Default `en-US`
  transparent dokumentiert (`docs/architecture.md:88,91,103`; der
  Prüflauf ohne Sprach-Flags ergab folgerichtig `en-US`).
  `/tmp` beschreibbar: `tmpWritable: true` im Prüflauf,
  Voraussetzung in `Containerfile:1` und `docs/architecture.md:92-93,101`
  dokumentiert. Nicht-Root: `Containerfile:10` (`USER 1001:1001`),
  per `podman image inspect` als `User=1001:1001` bestätigt (der
  `user.name`-Wert ist auf scratch ohne passwd nicht aussagekräftig,
  `docs/architecture.md:90`).
- **#3 Ergebnis dokumentiert (bei negativem Ergebnis Wechsel auf
  JRE-Image): erfüllt.** `docs/architecture.md:74-106` (Abschnitt
  „jlink spike" mit Modulliste, Build-Skript, `/health`-JSON,
  tmpfs-Voraussetzung und Kriterien-Tabelle `:96-103`);
  `docs/adr/ADR-004-scratch-with-jlink.md:14-17` Status `accepted`
  nach bestandenem TASK-9-Spike, Entscheidung und Pass-Kriterien
  `:27-33` (JRE-Fallback `:29-31,44` bei Fehlschlag — nicht
  ausgelöst).
- **Dokumentation im selben Task: erfüllt.** Architektur-Abschnitt,
  ADR-004 und Build-Skript wurden im selben Worktree/Task
  aktualisiert; die A1-Dokumentation ist Teil desselben Stands.

Nur Vollständigkeit und Konsistenz geprüft, nicht Stil oder
Architektur.

Hinweis ohne Auflage: Die in der Judge-Skill referenzierte Vorlage
`docs/templates/votum.md` existiert im Projekt nicht; das Format
folgt den vorhandenen Voten in `review/judge/` (z. B.
`review/judge/TASK-8.md:1-7`) und dem Schema in
`docs/templates/review.md:48-51`. Ablageort `review/judge/` folgt
`docs/workflow.md:255,261-262`.

## Auflagen

- [ ] keine — A1 aus dem Vorvotum ist geschlossen.
