# Akzeptanzprotokoll M4 (TASK-34.8)

- **Datum:** 2026-12-15
- **Branch:** `M4/task-34-authentication`
- **Worktree:** `worktrees/M4/task-34-authentication`
- **Commit-Stand:** Commits bis `491f21c` (vom Orchestrator
  übermittelter Stand; kein eigener Commit in dieser Aufgabe)
- **Aufgabe:** TASK-34.8, Story zur M4-Abnahme mit E2E-Nachweis,
  Metriken und Retro
- **Begleitdateien:**
  [Metriken](TASK-34.8-metriken.md),
  [Retro](TASK-34.8-retro.md)

## 1. Belegbasis

Belegt wird nur der übermittelte und in Dateien auffindbare Stand.
Eine eigene Messung (Shell, Testlauf, Git-Abfrage) fand in dieser
Dokumentations-Lane nicht statt; sie stand nicht zur Verfügung.

| Beleg | Stand / Ergebnis | Quelle |
| --- | --- | --- |
| Maven-Tests | 224 Tests, grün | Übermittelter Stand |
| Security-Suite | 19 von 19 bestanden | Übermittelter Stand; `docs/uebergabe.md` (M4-Checkpoint) |
| Transport-E2E | 3 von 3 bestanden | Übermittelter Stand |
| UI-Test | 1 von 1 bestanden | Übermittelter Stand |
| mTLS-Laufzeit | 5 von 5 PASS | [TASK-34.7.20](TASK-34.7.20.md) |
| Commit-Stand | bis `491f21c` | Übermittelter Stand |

Älterer Stand in `docs/uebergabe.md`: 211 Maven-Tests. Die Zahl 224
stammt aus dem übermittelten aktuelleren Stand. Beide Zahlen sind
nicht gegeneinander nachgemessen; die Differenz bleibt als
Datenstand vermerkt.

Die mTLS-Datei `docs/nachweise/TASK-34.7.20.md` nennt als Basis
`9287272`. Sie belegt die fünf Laufzeitprüfungen, nicht den
späteren Stand `491f21c`.

## 2. Abnahme je M4-Kriterium (Epic TASK-34)

Bewertung je Kriterium aus `backlog/tasks/task-34 - epic-M4-...md`:

| Nr. | Kriterium (Kurzform) | Bewertung | Beleg |
| --- | --- | --- | --- |
| 1 | Jede Komponente lehnt Unauthentifiziertes ab, Dienst-zu-Dienst authentifiziert | belegt | Security 19/19; mTLS 5/5 (Operator ohne Client-Zertifikat abgelehnt, Session 401); `tests/security/README.md` |
| 2 | Rollenmodell dokumentiert und überall durchgesetzt | belegt | `docs/pdr/PDR-001-...md`; SPECS FR-40 bis FR-52; Maven 224 grün |
| 3 | Mehrere Nutzer parallel, jeder sieht nur eigene Historie | belegt | Transport-E2E 3/3, Fall PARALLEL-ISO-1 in `tests/e2e/m4/README.md` |
| 4 | IdP im Compose-Setup, WebUI-Anmeldung läuft darüber | belegt | ADR-010; mTLS-Nachweis Punkte 2 und 3 (Discovery und Anmeldeseite HTTP 200 über `https://localhost:8443`); UI-Test 1/1 |
| 5 | Lokales TLS mit Blättern einer eigenen Dev-CA | belegt | ADR-011; CERT-Prüfungen der Security-Suite; mTLS-Nachweis 5/5 |
| 6 | Alle acht Stories abgeschlossen und ihre Ergebnisse belegt | belegt | Epic TASK-34 ist Done, AC6 ist abgehakt; alle acht Stories 34.1 bis 34.8 sind Done (Stand 2026-12-19) |

Zu Kriterium 6: Epic TASK-34 ist Done und AC6 ist abgehakt
(`backlog/tasks/task-34 - epic-M4-...md`). `docs/uebergabe.md` führt
unter „Offene Punkte": „Epic TASK-34 ist Done; alle sechs
Epic-Akzeptanzkriterien sind abgehakt". Alle acht Stories 34.1 bis
34.8 sind Done. Dieser Punkt gilt daher als belegt.

## 3. E2E-Nachweis (TASK-34.8, Kriterium 2)

Die Aufgabe verlangt beides: Anmeldung im Browser und API-Zugriff
mit Token.

- **Browser-Anmeldung:** UI-Test 1 von 1 bestanden (übermittelter
  Stand). Die Suite `tests/e2e/m4/login_session.robot` deckt
  Anmeldung, Cookie-Flags, Reload, Logout und CSRF-Fälle ab
  (siehe `tests/e2e/m4/README.md`).
- **API mit Token:** Transport-E2E 3 von 3 bestanden
  (übermittelter Stand). Darin: parallele Runden mit drei
  Principals über den echten SOAP/JMS-Pfad, Teilung-durch-Null-Abweise
  ohne gespeicherte Zeile und SOAP-Hop, der das Nutzer-Token in
  ein Backend-Token tauscht (VC-4, kein anonymer Rückfall).
- **Token-Negative:** Security-Suite 19 von 19, darunter
  API-2 (abgelaufenes Token) und API-6 (fehlendes Token), beide
  mit HTTP 401, sowie OTLP-Abweise ohne oder mit falschem Token
  (`tests/security/README.md`).

Grenze: Die Browser-E2E-Behauptung „stilles Auffrischen“ wurde
laut Mensch-Entscheidung TASK-60 ausdrücklich gestrichen; der
Nachweis bleibt auf Unit-/BFF-Ebene (siehe Abschnitt „Limits“ in
`tests/e2e/m4/README.md` und CHANGELOG-Eintrag zu TASK-60). Das
ändert die Bewertung der Anmeldung nicht.

## 4. Bewertung der TASK-34.8-Kriterien

| Nr. | Kriterium | Bewertung |
| --- | --- | --- |
| 1 | Jedes M4-Kriterium mit verlinktem Beleg geprüft | erfüllt: Epic TASK-34 ist Done, AC6 ist abgehakt, TASK-34.8 ist Done mit AC1 bis AC4 abgehakt; die Prüfung selbst liegt in Abschnitt 2 vor |
| 2 | E2E-Lauf belegt Browser-Anmeldung und API-Token | erfüllt, Belege in Abschnitt 3 |
| 3 | Meilenstein-Metriken erfasst | als nicht erhoben akzeptiert (Mensch-Entscheidung 2026-12-15, TASK-79 Done): verfügbare Zahlen in [TASK-34.8-metriken.md](TASK-34.8-metriken.md); die Pflichtfelder aus `docs/project-start.md` Abschnitt 7 werden nicht mehr als offene Nachmessung geführt |
| 4 | Retro zu M4 aufgezeichnet | erfüllt als Aufzeichnung in [TASK-34.8-retro.md](TASK-34.8-retro.md); Teilnahme und Zeiten sind nicht belegt |

Im Backlog sind Nr. 1 bis Nr. 4 abgehakt: Epic TASK-34 ist Done und
AC6 ist abgehakt (Nr. 1), und die M4-Metriken sind als nicht erhoben
akzeptiert (Nr. 3, Mensch-Entscheidung 2026-12-15, TASK-79 Done).

## 5. Offene Punkte

1. Epic-Kriterium 6: Status und Gate-Belege aller acht Stories
   (34.1 bis 34.8) im Backlog nachweisen, besonders die erneuten
   Judge-, Devil-, Review- und Doku-Gates für Story 34.7 nach dem
   mTLS-Stack-Lauf.
2. Metriken nach `docs/project-start.md` Abschnitt 7 vervollständigen
   (siehe Metrik-Datei, Abschnitt 3).
3. Eigene Nachmessung der Zahlen (Maven 224, Security 19/19,
   Transport 3/3, UI 1/1) durch eine Lane mit Shell-Zugriff;
   diese Dokumentations-Lane hat keine ausgeführt.
4. Markdown-Lint und Git-Status durch eine Lane mit Shell-Zugriff
   prüfen; hier nur manuell auf die Lint-Regeln geachtet.
5. Kein Commit in dieser Aufgabe. Cleanup von Worktrees und alten
   Branches sowie Meilenstein-Abschlüsse sind laut TASK-34.8
   ausdrücklich nicht Teil dieser Aufgabe.

### Disposition je Punkt (Stand 2026-12-19)

1. **Geschlossen.** Epic TASK-34 ist Done (2026-12-15), AC6 ist
   abgehakt; TASK-34.8 ist Done mit AC1 bis AC4 abgehakt.
   `docs/uebergabe.md` nennt „Keine offenen Punkte aus M4" und
   verweist auf Judge-PASS und Governance-Abschluss im Task.
2. **Durch den Menschen akzeptiert am 2026-12-15.** TASK-79 (Done):
   „Die M4-Metriken werden als nicht erhoben akzeptiert." TASK-34.8
   AC3 ist abgehakt; die Felder werden nicht mehr als offene
   Nachmessung geführt.
3. **Durch den Menschen akzeptiert am 2026-12-19.** Eine eigene
   Nachmessung der Zahlen ist nicht belegt; `docs/uebergabe.md` sagt
   ausdrücklich, dass in der Dokumentations-Lane nicht nachgemessen
   wurde. TASK-34.8, Kommentar #7: „die verbleibenden Punkte
   (Nachmessung der M4-Metriken) sind damit akzeptiert." Owner bleibt
   eine Lane mit Shell-Zugriff (`validator` oder `fast-generic`).
4. **Markdown-Lint geschlossen, Git-Status durch den Menschen
   akzeptiert am 2026-12-19.** markdownlint über die drei
   TASK-34.8-Nachweisdateien lief am 2026-12-19 mit Exit 0
   (`.markdownlint.yaml`). Der M4-Worktree
   `worktrees/M4/task-34-authentication` ist nicht sauber:
   `git status` zeigt eine geänderte Backlog-Datei zu TASK-34.8.
   Die Bereinigung ist mit den verbleibenden Punkten akzeptiert
   (TASK-34.8, Kommentar #7); Owner: `fast-generic`.
5. **Commit geschlossen, Cleanup durch den Menschen akzeptiert am
   2026-12-19.** Die Dokumentation wurde von der verantwortlichen
   Lane committet (`a201209`, AC1-Nachtrag `3b78b98`). Der Cleanup
   bleibt laut TASK-34.8 bei einer anderen Session; die M4-Worktrees
   existieren am 2026-12-19 noch. Er ist mit den verbleibenden
   Punkten akzeptiert (TASK-34.8, Kommentar #7).

## 6. Verwandte Dokumente

- Epic: `backlog/tasks/task-34 - epic-M4-...md`
- Aufgabe: `backlog/tasks/task-34.8 - story-M4-...md`
- mTLS-Nachweis: [TASK-34.7.20](TASK-34.7.20.md)
- Metriken: [TASK-34.8-metriken.md](TASK-34.8-metriken.md)
- Retro: [TASK-34.8-retro.md](TASK-34.8-retro.md)
- Überblick: [../index.md](../index.md)

## 7. Nachtrag zur Judge-Auflage J1

Dieser Nachtrag ergänzt die Abschnitte 2 und 4 um den
übermittelten Stand nach der Judge-Auflage J1 zu TASK-34.8.
Die früheren Aussagen zu Epic-Kriterium 6 in Abschnitt 2 und
zu Nr. 1 und Nr. 3 in Abschnitt 4 bleiben als Stand zum
Zeitpunkt der ursprünglichen Fassung stehen; sie werden durch
die folgenden Feststellungen überholt, nicht ersetzt.

- Stories 34.1 bis 34.7 sind Done. Story 34.7 ist mit allen
  Gates grün abgeschlossen. Damit ist der in Abschnitt 2
  offene Punkt zu den erneuten Gates für Story 34.7 nach dem
  mTLS-Stack-Lauf gegenstandslos.
- AC3 der Story TASK-34.8 zu den Meilenstein-Metriken ist als
  nicht erhoben akzeptiert. Grundlage ist die
  Mensch-Entscheidung zu TASK-79, die Done ist. Fehlende
  Pflichtfelder werden daher nicht mehr als offene
  Nachmessung geführt.
- TASK-34.8.1: AC 2, AC 4 und AC 5 sind belegt (Commit
  `0370dd8`). AC 1 und AC 3 von TASK-34.8.1 sind in
  Bearbeitung.
- Reihenfolge laut Judge: zuerst die Auflagen, dann AC1 der
  Story TASK-34.8, danach Epic-Kriterium 6 separat belegen
  und erst dann das Epic TASK-34 schließen.

Epic-Kriterium 6 ist durch den Abschluss der Stories 34.1
bis 34.7 allein noch nicht als erfüllt zu werten. Es ist
nach der vorstehenden Reihenfolge gesondert zu belegen,
wenn auch Story 34.8 abgeschlossen ist.
