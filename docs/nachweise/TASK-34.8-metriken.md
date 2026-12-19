# Meilenstein-Metriken M4 (TASK-34.8)

- **Datum:** 2026-12-15
- **Aufgabe:** TASK-34.8 (Metriken zu M4)
- **Grundlage:** übermittelter Stand bis Commit `491f21c`,
  `docs/uebergabe.md`, `docs/nachweise/TASK-34.7.20.md`
- **Maßstab:** `docs/project-start.md` Abschnitt 7

Erfasst wird nur Nachmessbares aus den genannten Quellen.
Nicht belegte Felder bleiben offen und werden nicht geschätzt.

## 1. Belegte Zahlen

| Größe | Wert | Quelle |
| --- | --- | --- |
| Maven-Tests gesamt | 224, grün | Übermittelter Stand |
| Maven-Tests, älterer Checkpoint | 211 | `docs/uebergabe.md` |
| Security-Suite | 19 von 19 | Übermittelter Stand; `docs/uebergabe.md` |
| Transport-E2E | 3 von 3 | Übermittelter Stand |
| UI-Test | 1 von 1 | Übermittelter Stand |
| mTLS-Laufzeitprüfungen | 5 von 5 PASS | `docs/nachweise/TASK-34.7.20.md` |
| Robot-Dryrun (alter Checkpoint) | 23 von 23 | `docs/uebergabe.md` |
| Commit-Stand der Abnahme | bis `491f21c` | Übermittelter Stand |
| Basis des mTLS-Nachweises | `9287272` | `docs/nachweise/TASK-34.7.20.md` |

Aus den E2E-Suiten ergibt sich keine weitere Testzahl; die
Zählung 23 von 23 stammt aus dem älteren Checkpoint und wird
nicht mit dem Stand bis `491f21c` gleichgesetzt.

## 2. Abgeleitete Beobachtungen

- Die Testzahl ist zwischen Checkpoint (211) und übermitteltem
  Stand (224) gestiegen. Zeitraum und Zuordnung zu einzelnen
  Tasks sind nicht belegt; eine Rate wird nicht abgeleitet.
- Die Security-Suite ist in beiden Ständen mit 19 von 19
  genannt. Eine Änderung der Suite-Größe ist nicht belegt.
- Service-zu-Service-Absicherung (mTLS) wurde nachträglich
  (ADR-015, TASK-34.7.20) in den Stand aufgenommen und mit
  5 von 5 Laufzeitprüfungen belegt.

## 3. Nicht belegte Pflichtfelder

`docs/project-start.md` Abschnitt 7 verlangt je Meilenstein:

| Feld | Stand |
| --- | --- |
| Zykluszeit je Task (Median) | offen, nicht belegt |
| Nacharbeitsanteil | offen, nicht belegt |
| Gate-Fehlerquote | offen, nicht belegt |
| Blockierte Zeit | offen, nicht belegt |
| Token je Start (Bytes / 4) | offen, nicht belegt |
| Rote Vorfälle | offen, nicht belegt |

Ohne diese Felder ist Kriterium 3 von TASK-34.8 nur teilweise
erfüllt. Sie sind aus Zeitstempeln im Backlog und aus
Gate-Kommentaren nachmessbar; diese Nachmessung erfordert eine
Lane mit Shell-Zugriff und war nicht Teil dieser
Dokumentations-Aufgabe.

## 4. Offene Punkte

1. Pflichtfelder aus Abschnitt 3 aus Backlog-Zeitstempeln und
   Gate-Voten erheben und hier nachragen.
2. Die Zahlen 224, 19/19, 3/3 und 1/1 durch eine Lane mit
   Shell-Zugriff gegen den Stand `491f21c` nachmessen und die
   Läufe als Nachweis verlinken.
3. Klären, ob die Differenz 211 zu 224 vollständig den Commits
   bis `491f21c` zuzuordnen ist.

### Disposition je Punkt (Stand 2026-12-19)

1. **Durch den Menschen akzeptiert am 2026-12-15.** TASK-79 (Done):
   „Die M4-Metriken werden als nicht erhoben akzeptiert." Die
   Felder bleiben ohne Zahlen und werden nicht nachträglich als
   Pflichtnachweis geführt.
2. **Durch den Menschen akzeptiert am 2026-12-19.** Die Nachmessung
   von 224, 19/19, 3/3 und 1/1 ist nicht belegt. TASK-34.8,
   Kommentar #7: „die verbleibenden Punkte (Nachmessung der
   M4-Metriken) sind damit akzeptiert." Owner bleibt eine Lane mit
   Shell-Zugriff.
3. **Durch den Menschen akzeptiert am 2026-12-19.** Die Differenz
   211 zu 224 ist den Commits bis `491f21c` nicht zugeordnet.
   `docs/uebergabe.md` nennt 224 nur als aktuelleren Stand, der 211
   ersetzt, ohne Zuordnung. Ebenso akzeptiert (TASK-34.8,
   Kommentar #7); Owner bleibt eine Lane mit Shell-Zugriff.

## 5. Verwandte Dokumente

- Akzeptanzprotokoll: [TASK-34.8.md](TASK-34.8.md)
- Retro: [TASK-34.8-retro.md](TASK-34.8-retro.md)
- Maßstab: [../project-start.md](../project-start.md)
  Abschnitt 7
