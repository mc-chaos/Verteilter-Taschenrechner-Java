# Handover / Checkpoint — Distributed Calculator

Date: 2026-12-12. Milestones M1, M2 and M3 complete. This file is the
orchestrator's checkpoint at compact boundaries (see `AGENTS.md` section 0).
Later checkpoints follow below (M4: 2026-12-15, M5: 2026-12-19) and
supersede the state above.

## State per task

- M0 (Done): TASK-1..5, 7-9 Done; TASK-6 (agent config cleanup)
  Done; epic TASK-10 Done.
- M1 (Done): TASK-19 (skeleton), TASK-20 (walking skeleton), TASK-21
  (breadth/error cases), TASK-22 (hardening/proof), TASK-27 (LSP setup),
  TASK-28 (gate findings) Done.
- M2 (Done): TASK-30 (demo) Done and merged (`cc9c460`): `scripts/demo.sh`
  plus a README demo section.
- M3 (Done): TASK-31 (microservices) Done and merged (`1716a27`): backend
  is a router to four operator services (add, sub, mul, div) on one shared
  image, internal HTTP/JSON with a 1 s timeout, SOAP/JMS contract unchanged,
  error-code parity, ADR-009. Stack on `http://localhost:8080` returns
  7+2=9, 7-2=5, 7*2=14, 7/2=3.
- In progress: TASK-25 (English unification); TASK-23, TASK-24, TASK-26 Done.

## Recent `main` commits

- `6e4e1fd` — `main` HEAD (local).
- `1716a27` — TASK-31 merge (M3 microservices).
- `cc9c460` — TASK-30 merge (M2 demo).
- `fe9b071` — TASK-22 merge.
- `ae97992` — TASK-21 merge.

## GitHub

Repository:
<https://github.com/mc-chaos/Verteilter-Taschenrechner-Java> (PRs #1-#5
merged).

## Running demo stack

Launched from `worktrees/m1-task-22-hardening`: 6 containers, single entry
`http://localhost:8080` (nginx). Worktrees still present:
`m1-task-22-hardening`, `m3-microservices`; `m1-task-20-skeleton` could not
be removed (permission).

## Known deviations

- `/otlp/` unauthenticated (ADR-006, accepted demo risk).
- 100-digit operand limit.
- Demo credentials are environment-provided.
- Local dispatch fallback remains (removed in a final commit if desired).

## Next steps

- Close TASK-6 with the human. (Done)
- Finish the backlog language (TASK-25). (Done)
- Optional final cleanup: remove the local dispatch fallback.
- Keep the demo documentation current.

## Verification commands

- `./mvnw -B clean verify`
- `bash scripts/demo.sh`
- `bash tests/observability/trace_propagation.sh`
- `podman compose -f podman-compose.yml ps`

## M4-Abschlussstand (TASK-34.8.1) — 2026-12-15

Stand: 2026-12-15. Dieser Abschnitt aktualisiert den M4-Stand auf
den Abschlussstand und ersetzt den früheren M4-Zwischenstand.
Die älteren Abschnitte oben bleiben unverändert erhalten, damit
kein Inhalt der anderen Session verloren geht.

### Zustand

- M4-Authentifizierung über Rauthy, step-ca und nginx ist
  implementiert und in allen Komponenten durchgesetzt.
- Story TASK-34.7 ist Done, Akzeptanzkriterien 1 bis 7 sind
  abgehakt. Alle Gates sind grün: Test PASS, Judge PASS,
  Devil GO, Review PASS, Dokumentation abgeschlossen.
  Befund F1 ist mit `fbf4420` behoben, die Restpunkte F2 bis
  F9 sind als eigene Tasks erfasst.
- Die Befunde aus Devil- und Review-Gate sind als
  TASK-34.7.13 bis TASK-34.7.31 bearbeitet und auf Done gesetzt
  (Beleg: Judge-PASS vom 2026-12-15 in TASK-34.7).
- Commit-Stand der M4-Arbeit: bis `491f21c`.
  Dokumentations-Paket: `a201209`.

### Nachweise

Belegbasis sind der Judge-PASS zu TASK-34.7 und die Dateien
unter `docs/nachweise/`; die Zahlen wurden in dieser
Dokumentations-Lane nicht nachgemessen. Der frühere
Zwischenstand nannte 211 Maven-Tests; die Zahl 224 ist der
aktuellere Stand und ersetzt sie.

- Maven: 224 Tests grün.
- Security-Suite: 19/19 bestanden.
- Transport-E2E: 3/3 bestanden.
- UI-Test: 1/1 bestanden.
- mTLS-Laufzeit: 5/5 PASS, Nachweis in
  [TASK-34.7.20.md](nachweise/TASK-34.7.20.md).
- Abnahme, Metriken und Retro zu M4:
  [TASK-34.8.md](nachweise/TASK-34.8.md),
  [TASK-34.8-metriken.md](nachweise/TASK-34.8-metriken.md) und
  [TASK-34.8-retro.md](nachweise/TASK-34.8-retro.md).

### Akzeptanzkriterien zu TASK-34.8

- [x] #1 Jedes M4-Kriterium mit verlinktem Beleg geprüft.
- [x] #2 E2E-Lauf belegt Browser-Anmeldung und API-Zugriff
  mit Token.
- [x] #3 Meilenstein-Metriken erfasst.
- [x] #4 Retro zu M4 aufgezeichnet.

### mTLS (TASK-34.7.20)

Entscheidung des Menschen. Committet sind Zertifikats-Skript,
SSL-Bundle-Verdrahtung, nginx-Client-Proxy und Spring-Profile
(Commits `9742180`, `7158b63`, `5d19d5f`, `31d1985`,
`4665e44`). Die lokale Operator-Konfiguration ist
bereitgestellt; der Stack-Lauf ist abgeschlossen: Operator
ohne Client-Zertifikat wird abgelehnt, Discovery und
Anmeldeseite liefern 200, Session-Abruf und OTLP-Token
liefern 401. Die Nachweisdatei nennt als Basis `9287272`;
die späteren Commits ändern die geprüften mTLS-Hops nicht.

### Restbefunde TASK-68 bis TASK-78

Alle elf Tasks sind Done:

- TASK-68: Cleanup-Job kann mit seiner Datenbankrolle nicht
  löschen.
- TASK-69: Rollenwechsel-Erkennung behandelt unlesbare Token
  als unverändert.
- TASK-70: M4-Testlücken aus dem Devil-Gate schließen.
- TASK-71: SOAP-XML-Auswertung härten.
- TASK-72: Vorübergehender IdP-Fehler zerstört die BFF-Sitzung.
- TASK-73: Vertrauenswürdige Proxy-Konfiguration widerspricht
  sich selbst.
- TASK-74: Ergebnis-Abruf beachtet Antwort 401 nicht.
- TASK-75: Klickschutz für die WebUI ergänzen.
- TASK-76: Fehlende Korrelations-Kopfzeile führt zu
  unbehandeltem SOAP-Fehler.
- TASK-77: `load` und `endSession` gegen eine ungültig
  gemachte Sitzung absichern.
- TASK-78: Sitzungs-Sperre nicht über den IdP-Aufruf halten.

### Offene Punkte

Keine offenen Punkte aus M4 (Stand 2026-12-15):

- Epic TASK-34 ist Done; alle sechs Epic-Akzeptanzkriterien sind
  abgehakt, Judge-PASS und Governance-Abschluss sind im Task
  dokumentiert.
- TASK-34.8 ist Done, die Akzeptanzkriterien 1 bis 4 sind abgehakt
  (AC 1 Belege je M4-Kriterium, AC 3 Meilenstein-Metriken in
  [TASK-34.8-metriken.md](nachweise/TASK-34.8-metriken.md)).
- TASK-34.8.1 ist Done: [uebergabe-m4.md](uebergabe-m4.md) trägt den
  Vermerk „transferred" und bleibt als ausführliche M4-Historie
  erhalten. Sie ist keine Statusquelle mehr; maßgeblich sind diese
  Datei und das Backlog.

### Bekannte Fallstricke

- Der Security-Sentinel blockt Schreibvorgänge und Aufrufe mit
  bestimmten Inhalten; eine Ausnahme ist nur durch den Menschen
  möglich.
- Die installierte Hook-Kopie im Haupt-Checkout weicht beim
  Rollen-Scope ab; freigegebener Override:
  `AUTOHOOK_HOOKS_DIR`.
- Worktrees brauchen `origin/main` als Basis.
- `robot` liegt nur unter `tmp/m4browser/venv/bin`.

### Verifikation (M4)

Im Worktree ausführen:

- `./mvnw -o test`
- `bash tests/security/run.sh`
- `tmp/m4browser/venv/bin/robot --dryrun tests/e2e/m4`
- `markdownlint docs/uebergabe.md`
- `git status --porcelain`

## M5-Abschlussstand (TASK-133) — 2026-12-19

Stand: 2026-12-19. Dieser Abschnitt aktualisiert den M5-Stand auf den
Abschlussstand. Die älteren Abschnitte oben bleiben unverändert
erhalten, damit kein Inhalt der anderen Sessions verloren geht.

### Zustand

- Alle Tasks sind Done (Abfrage im Haupt-Checkout, 2026-12-19).
- Epic TASK-40 ist vom Menschen vollständig abgenommen (alle 11
  Akzeptanzkriterien).
- TASK-40.13 ist geschlossen: Befund F7 (git-Rechte des Orchestrators
  in der Host-Konfiguration) wurde vom Menschen abgelehnt, das
  Restrisiko ist akzeptiert.
- TASK-40.14 und TASK-40.15 sind abgenommen.
- TASK-55 ist entschieden: 1A (kein zusätzlicher Queue-Bound-Test),
  2A (keine Aufteilung).
- TASK-42.1 Done (Governance-Host-Recht für `SECURITY.md`).
- TASK-111 und TASK-117 Done (Presets).
- TASK-130 Done (`X-Forwarded-For` in nginx überschrieben,
  `clientAddress`-Vertrauensgrenze).
- TASK-131 Done (lychee-Hook verarbeitet Nicht-ASCII-Pfade).
- TASK-132 Done (MegaLinter auf die gestagten Dateien begrenzt).
- TASK-133: dieses Update am M5-Grenzpunkt.
- Die PRs #108-#115 sind auf GitHub `main` gemergt.
- Backlog: als `6a86715` auf `backlog/2026-12-19` committet und als
  `ba91ce1` in das lokale `main` gemergt. Ein abschließender
  Sync-Commit für die späteren Änderungen (TASK-40/40.13-Abschluss,
  TASK-133) steht noch aus.

### Offene Punkte und Entscheidungen

- F7 ist ein akzeptiertes Risiko: `AGENTS.md` sagt, der Orchestrator
  hat keine Shell; die Host-Konfiguration erlaubt ihm aber weiterhin
  git worktree/merge/branch. Der Mensch hat die Verschärfung
  abgelehnt.
- Im Haupt-Checkout liegen unversionierte Dateien `review/`,
  `judge/` und `TASK-40.13*.md`.
- Das lokale `main` ist hinter `origin/main` und trägt zusätzlich
  nicht gemergte Backlog-Commits. Agenten können `main` nicht
  nachziehen, weil der Push auf `main` gesperrt ist.

### Bekannte Fallstricke

- Der Push auf `main` ist gesperrt; Änderungen laufen über Branch
  und PR.
- Das Backlog wird im Haupt-Checkout über die `backlog`-CLI
  gepflegt, nicht im Worktree.
- Ein Worktree sieht nur den Backlog-Stand von dem Zeitpunkt, an
  dem er angelegt wurde.

### Verifikation (M5)

Im Haupt-Checkout ausführen:

- `backlog task list --plain`
- `git log --oneline -5`
- `git status --porcelain`

Im Worktree ausführen:

- `markdownlint docs/uebergabe.md`
