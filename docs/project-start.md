# Projektstart

[README](../README.md) → [docs/index.md](index.md) → **project-start.md**

Was ab dem Startschuss gilt. Pre-Projekt-Regeln: [workflow.md](workflow.md).
Rückverweis: [AGENTS.md](../AGENTS.md)

## 1. Startschuss

Projektstart ist erreicht, wenn:

- `backlog init` ausgeführt ist,
- Milestone `M1` definiert ist,
- die Task-Pflicht aktiv ist,
- die Klärungsfragen beantwortet sind.

### Klärung vor dem Startschuss

**Grundsatz:** Der Orchestrator trifft keine Annahmen über Werkzeuge,
Versionen, Versionsmanager, Frameworks, Paketmanager, Teststrategie,
Schnittstellen oder Zielumgebung. Kann er eine Entscheidung nicht aus der
Projektbeschreibung belegen, fragt er. Viele Rückfragen sind erwünscht, nicht
lästig.

**Fehlende Werkzeuge:** Fehlt ein Werkzeug, meldet der Orchestrator das und
fragt. Er installiert es nicht, ersetzt es nicht und unterstellt keine
Version.

**Fragekatalog:** Vor dem Start klärt der Orchestrator:

- Runtime und Version,
- Versionsmanager (`nvm`, `volta`, `fnm`, `asdf`, `uv`, `rustup`) und ob er
  vorhanden ist,
- Paketmanager,
- Testframework und Testarten,
- Web-UI und Frontend-Stack,
- Datenbank und Migrationen,
- Schnittstellen und Protokolle,
- Deployment, Container und Zielumgebung,
- Namens- und Sprachkonventionen,
- Abnahmekriterien und Definition of Done.

**Ablauf:** Fragen werden in zusammengefassten Blöcken gestellt, nicht einzeln.
Die Antwort des Menschen ist verbindlich. Antworten werden an den vorhandenen
Stellen festgehalten: in der Technologietabelle von
[docs/PROJECT.md](PROJECT.md), als Annahmen in Abschnitt 8 von
[docs/SPECS.md](SPECS.md) und bei Entscheidungen mit Alternativen als ADR unter
`docs/adr/`. Versionen gehören in die Abhängigkeitsdatei des Projekts
(`engines` in `package.json`, `.nvmrc`, `requires-python` in `pyproject.toml`),
nicht in [docs/tools.md](tools.md), das bewusst versionsfrei bleibt.

**Blockade:** Eine offene Frage blockiert den Start. „Vorläufig“ zu entscheiden
ist nicht erlaubt. Nur eine ausdrückliche Anweisung des Menschen, selbst zu
entscheiden, ist eine Ausnahme; die Entscheidung wird dann mit Begründung als
ADR festgehalten.

**Selbsttest:** Kann der Orchestrator nicht auf die Stelle in der
Projektbeschreibung verweisen, die eine Frage beantwortet, fragt er.

**Verdachtsmoment:** Ein Projektstart ohne eine einzige Rückfrage ist
verdächtig, sofern die Beschreibung nicht nachweislich vollständig ist.

Details: [Abschnitt 8](principles.md#8-keine-annahmen-über-das-ziel)
und
[AGENTS.md, Abschnitt 0](../AGENTS.md#0-der-orchestrator-macht-nichts-selbst).

Bis dahin gelten die Pre-Projekt-Regeln: Branch und Worktree nach
`{{branch-name}}`, kein Meilenstein, keine Task-ID.

## 2. Milestones

Milestones verwenden `M<Zahl>` und bei Bedarf `M<Zahl>.<Zahl>` (zum Beispiel
`M1` und `M1.1`). Ihre Statuswerte sind `geplant`, `aktiv`, `abgeschlossen`
und `abgebrochen`.

Jeder Milestone wird im Backlog angelegt und in der Milestone-Tabelle von
[docs/PROJECT.md](PROJECT.md) geführt. Die Tabelle pflegt eine andere Lane und
wird hier nicht dupliziert. Ab Projektstart gehört jeder Branch und Worktree
genau zu einem Task und folgt dem
[Branch-Muster](workflow.md#1-branch-namenskonvention).

Ein Milestone ist abgeschlossen, wenn alle zugeordneten Tasks abgeschlossen,
Gate-Nachweise verlinkt, seine Metriken erfasst und eine Retro durchgeführt
sind. Abgeschlossene und abgebrochene Milestones bleiben mit ihrem Status in
der Tabelle; ihre Tasks wandern ins Backlog-Archiv.

### M1: Walking Skeleton

- Dünner End-to-End-Schnitt durch alle geplanten Komponenten.
- Lokal startbar, mit mindestens einem durchgehenden Abnahmetest.
- Erst danach Breite und Tiefe ausbauen.
- Ein Milestone M1 ohne lauffähigen Durchstich ist keine Stufe, sondern eine
  Sammlung von Teilen.

## 3. Spikes

- Zeitboxed, Erkenntnisziel statt Lieferziel.
- Ergebnis: Decision plus Kurzbericht.
- Spike-Code wird nicht gemerged; er wird verworfen oder neu geschrieben.
- Ein Spike ohne Antwort auf die Ausgangsfrage ist ein verlorener Task.

## 4. Decisions und Spec-Delta

Jede Entscheidung mit Alternativen wird festgehalten: Kontext, Optionen,
gewählte Option, Begründung, Konsequenzen, Datum, Autor. Ablage: ADR unter
`docs/adr/` nach der [verbindlichen ADR-Vorlage](adr/README.md).

Ändert eine Entscheidung die Spezifikation, gehört ein Delta dazu:

- vorher (wortgleich),
- nachher (vollständig),
- Grund,
- Auswirkungen auf Verträge und Tests.

Eine stille Neufassung ist Drift und ein Befund.

## 5. Gates

Reihenfolge: **Test → Judge → Devil → Review → Merge.**

- **Test — Validator-Agent:** prüft Formatter, Linter und Tests und liefert
  Befehle, Exit-Codes und Logs. Prüft nicht, ob die Abnahmekriterien erfüllt
  sind.
- **Judge — Skill `judge` (`.agents/skills/judge/`):** prüft, ob alle
  Abnahmekriterien erfüllt und alle Nachweise vorhanden sind. Prüft nicht die
  Codequalität. Der Skill wird von einer anderen Lane erstellt.
- **Devil:** vor der Umsetzung versucht der Agent `skeptic` (falls im Host
  installiert), den Vorschlag gezielt zu brechen; bei fertigen Änderungen
  übernimmt das der Security-Agent `paladin`. Ist `skeptic` nicht verfügbar,
  übernimmt der Orchestrator die Gegenposition und vermerkt das im Votum.
- **Review — `paladin` plus Review-Methode aus
  [docs/templates/review.md](templates/review.md):** prüft Security und
  Review-Befunde. Mögliche Voten: `pass`, `fail`,
  `fail-mit-Auflagen`.
- **Merge — Orchestrator:** merged nur, wenn alle Gates grün sind.

Jeder prüfende Agent schreibt sein Votum **selbst in den Backlog-Task**:

```bash
backlog task edit <task-id> \
  --comment "Test: pass. Elf Prüfungen exit 0, 105 Tests. Nachweis:
docs/nachweise/<task-id>.md" \
  --comment-author validator
```

Der Orchestrator transkribiert kein Votum. Er prüft mit
`backlog task view <task-id>`, ob alle vier Voten vorliegen, und routet.
Lange Nachweise liegen als Datei unter `docs/nachweise/<task-id>.md` und
werden aus dem Task verlinkt.

- `fail` ohne benennbaren Mangel ist ungültig.
- **Der Orchestrator baut nicht und prüft nicht.** Er hat kein Schreibrecht;
  siehe [AGENTS.md, Abschnitt 0](../AGENTS.md#0-der-orchestrator-macht-nichts-selbst).
  Ein Befund geht an die Lane zurück, die die Datei geschrieben hat.
- Maximal drei Durchläufe pro Task und Gate, danach `Blocked`.
- Derselbe Fehler in zwei Tasks: Pflicht-Retro.

### Rueckgabevertrag fuer pruefende Agenten

Ein pruefender Agent schreibt sein Votum in den Backlog-Task und antwortet
dem Orchestrator mit **hoechstens 150 Woertern**:

- dem Verdikt,
- je offener Auflage eine Zeile mit `Datei:Zeile`,
- dem Pfad der Nachweisdatei, falls er eine angelegt hat.

Die Begruendung gehoert in den Task-Kommentar, nicht in die Antwort. Ein
Bericht von 1500 Woertern kostet den Orchestrator Kontext, ohne eine
Entscheidung zu ermöglichen. Der Orchestrator liest ihn nicht.

Ein Agent, der diese Grenze nicht einhaelt, ist ein Befund gegen den Auftrag,
nicht gegen die gepruefte Aenderung.

### Wellen-Gates

Bei parallelen Lanes derselben Welle darf eine gemeinsame Gate-Kette statt
einer Kette je Task laufen, wenn alle beteiligten Tasks dieselbe Basis, dieselbe
Toolchain und disjunkte Schreibbereiche teilen.

Der Orchestrator muss das im Task-Kommentar begruenden. Ohne Begruendung gilt
die Kette je Task.

### Reihenfolge der Gates einhalten

Die Gates laufen **nacheinander**, nicht parallel. Judge prüft, ob die
Abnahmekriterien erfüllt **und die Nachweise vorhanden** sind. Startet Judge,
bevor das Test-Gate sein Votum abgelegt hat, findet es die Nachweise nicht
und muss `fail` vergeben — obwohl die Sache inhaltlich in Ordnung ist. Das
ist ein Prozessfehler und kein Mangel der Änderung.

Verbindliche Reihenfolge:

1. **Test** ausführen und das Votum ablegen.
2. **Judge** mit dem Test-Votum als Eingabe ausführen.
3. **Devil** und **Review** ausführen.
4. **Merge** erst, wenn alle vier Voten vorliegen und grün sind.

Devil und Review dürfen parallel zu Schritt 1 und 2 laufen, weil sie den Code
und nicht die Testnachweise prüfen. Judge darf das nicht.

### Prüfer ohne Schreibberechtigung

Ein lesender Prüfer kann eine Datei nicht anlegen. Er kann aber die
`backlog`-CLI aufrufen — das ist ein normales Werkzeug und kein
Schreibzugriff auf eine Datei, die ihm verwehrt wäre.

Verbindliches Vorgehen:

- Der Prüfer schreibt sein Votum selbst mit
  `backlog task edit <task-id> --comment ... --comment-author <agent>`.
- Die Transkription durch den Orchestrator ist **unzulässig**. Sie bläht den
  Orchestrator-Kontext auf und verletzt
  [AGENTS.md, Abschnitt 0](../AGENTS.md#0-der-orchestrator-macht-nichts-selbst).
- Hat ein Prüfer wirklich kein CLI-Werkzeug, wird er nicht als Prüfer
  eingesetzt, sondern ein schreibender Agent wendet die Prüfmethode an. Der
  Judge-Skill ist dafür das Vorbild.
- Der Orchestrator nimmt in keinem Fall ein Votum als Text entgegen.

### Formatregeln für Voten

Ein Votum ist eine versionierte Markdown-Datei und unterliegt denselben
Prüfungen wie jede andere Datei. Für `.editorconfig` gilt `indent_size = 2`;
der `EDITORCONFIG_EDITORCONFIG_CHECKER` weist jede Zeile zurück, deren
führende Leerzeichen kein Vielfaches von zwei sind. Fortsetzungszeilen unter
einer nummerierten Liste werden deshalb mit **vier** Leerzeichen eingerückt,
nicht mit drei oder fünf.

`scripts/normalize-markdown.sh` korrigiert das vor dem Commit:

```bash
scripts/normalize-markdown.sh docs/nachweise/
```

Voten stehen im Backlog-Task und werden von der CLI erzeugt; sie unterliegen
dieser Prüfung nicht.

Das Skript ändert nur die Einrückung, nie den Inhalt.

Grundlagen für die Gates: [Testing](testing.md) und
[Observability](observability.md).

## 6. Task-Abschluss und Nachweise

Die verbindliche allgemeine Definition of Done steht in
[AGENTS.md, Abschnitt 6](../AGENTS.md#6-definition-of-done). Dieser Abschnitt
beschreibt die taskbezogenen Gate-Nachweise und ersetzt oder dupliziert sie
nicht.

Für den Task-Gate-Nachweis vor dem Merge:

1. Abnahmekriterien erfüllt und belegt.
2. Roter Test dokumentiert, der ohne die Änderung fehlschlägt.
3. Formatter, Linter, Tests grün.
4. Review `pass`, kein offenes Veto, kein offener Security-Befund „hoch“.
5. Doku im selben Task aktualisiert.
6. Keine neuen `TODO`-Kommentare ohne Task.

Nach dem Merge:

1. Der Plattform-Standardbetreff des Merge-Commits bleibt unverändert; Task-ID
    und Meilenstein müssen dort nicht stehen und werden im Task und Pull Request
    nachgewiesen.
2. Verifikation auf dem Merge-Ergebnis ist grün.
3. Nachweise im Task verlinkt.

## 7. Metriken

Pro Milestone: Zykluszeit pro Task (Median), Anteil Nacharbeit, Gate-Fehlerquote,
blockierte Zeit, Token pro Start (Bytes / 4), rote Vorfälle.

Ohne Zahlen ist die Retro ein Gespräch, keine Verbesserung.

## 8. Startprobe

```bash
scripts/doctor.sh
```

Prüft Hook-Installation (einschließlich `core.hooksPath` und Symlink-Ziel),
Ausführbarkeit der Hook-Skripte sowie `uv`/`python3`, wenn `pyproject.toml`
oder `uv.lock` vorhanden ist. `skills-lock.json` wird mit `jq`, ersatzweise
mit `python3`, validiert; ohne beide Werkzeuge gibt es eine Warnung. Ein
fehlendes `backlog/` wird ebenfalls als Warnung gemeldet. Exit 1 gibt es nur
bei echten Fehlern.
