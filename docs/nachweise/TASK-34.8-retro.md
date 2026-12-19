# Retro zu M4 (TASK-34.8)

- **Datum:** 2026-12-15
- **Aufgabe:** TASK-34.8 (Retro zu M4)
- **Belege:** `docs/nachweise/TASK-34.8.md`,
  `docs/nachweise/TASK-34.8-metriken.md`,
  `docs/nachweise/TASK-34.7.20.md`, `docs/uebergabe.md`
- **Grenze:** Diese Aufzeichnung stammt aus den genannten
  Belegen. Teilnehmer, Dauer und Zykluszeiten sind nicht
  belegt und werden nicht behauptet.

## 1. Was funktioniert hat

- Die Gate-Kette hat Substanz gefunden: Devil- und
  Review-Gate nannten nach `docs/uebergabe.md` einen Blocker
  (B1) und die Punkte M1 bis M11; sie wurden als TASK-34.7.13
  bis TASK-34.7.31 auf Done gesetzt.
- Entscheidungen sind an festen Orten abgelegt: PDR-001 zu
  Rollen und sichtbarer Historie, ADR-010 bis ADR-015 zu IdP,
  TLS, Token-Verbreitung, Session, OTLP-Schutz und mTLS.
- Sicherheit ist prüfgestützt statt nur behauptet:
  Security-Suite 19 von 19, Transport-E2E 3 von 3 mit drei
  Principals über den echten SOAP/JMS-Pfad und mTLS-Laufzeit
  5 von 5 ohne protokollierte Geheimwerte.
- Gestoppte Nachweise wurden ehrlich gestrichen statt
  geschönt: Das stille Auffrischen im Browser (AUTH-REFRESH-CC)
  bleibt nach TASK-60 Entscheidung auf Unit-/BFF-Ebene, mit
  Begründung aus Token-Laufzeiten.
- Der Checkpoint in `docs/uebergabe.md` hielt Stand, Fallstricke
  und Verifikationsbefehle fest, bevor der Kontext wechselte.

## 2. Was schwierig war

- mTLS kam spät und breit dazu: Entscheidung zu ADR-015 und
  TASK-34.7.20, danach mussten Zertifikats-Skript, Proxy und
  Profile nachgezogen und die Gates für Story 34.7 erneut
  laufen. Der Turnus des Nachweises (Basis `9287272`) und der
  Abnahme-Stand (`491f21c`) fallen auseinander.
- Testzahlen in Dokumenten laufen dem Stand hinterher:
  211 im Checkpoint gegenüber 224 im übermittelten Stand,
  ohne datierte Zwischenmessung in dieser Lane.
- Die Meilenstein-Metriken nach `docs/project-start.md`
  Abschnitt 7 (Zykluszeit, Nacharbeit, Gate-Fehlerquote,
  Blockierzeit, Token je Start, rote Vorfälle) waren bei der
  Abnahme nicht erhoben. Ohne Zahlen bleibt der Retro
  begrenzt (siehe Metrik-Datei).
- Umgebung blieb fehleranfällig: `docs/uebergabe.md` nennt
  den Sentinel als Schreibblocker, einen abweichenden
  Hook-Stand im Haupt-Checkout und Worktree-Basisregeln.
  Solche Reibung kostet Lane-Zeit, ohne im Produkt sichtbar
  zu sein.
- Epic TASK-34 und Story 34.7 standen zum Abnahmezeitpunkt
  noch auf `To Do`; Story 34.8 selbst trägt keine Assignee.
  Verantwortung für die Abnahme ist damit verteilt und muss
  im Backlog explizit belegt werden.

## 3. Gelernte Regeln für den nächsten Meilenstein

1. **Belege am selben Tag wie der Stand.** Testzahlen und
   Commit-Bezug gehören in den Nachweis, nicht nur in den
   Chat oder eine übermittelte Zusammenfassung.
2. **Metriken laufend erheben.** Die Pflichtfelder aus
   `docs/project-start.md` Abschnitt 7 je Task aus den
   Backlog-Zeitstempeln ableiten, statt sie am Meilensteinende
   nachträglich zu rekonstruieren.
3. **Späte Querschnitts-Entscheidungen einpreisen.** Eine
   Entscheidung wie mTLS (ADR-015) zieht Gate-Wiederholung
   nach sich; im Plan gehört dafür ein eigener Puffer mit
   erneuten Judge-, Devil- und Review-Läufen.
4. **Gestrichelte Nachweise offen führen.** Wie bei TASK-60
   und bei Epic-Kriterium 6: streichen oder als offen markieren,
   nie als erfüllt buchen.
5. **Umgebungs-Fallstricke als Task führen.** Hook-Abweichung
   und Sentinel-Blocker sind wiederkehrende Kosten; sie
   gehören als benannte Punkte in den Checkpoint, bis sie
   behoben sind.

## 4. Offene Punkte aus diesem Retro

1. Epic-Kriterium 6 (alle acht Stories abgeschlossen und
   belegt) ist nach [TASK-34.8.md](TASK-34.8.md) offen.
2. Die Metrik-Pflichtfelder sind offen
   (siehe [TASK-34.8-metriken.md](TASK-34.8-metriken.md),
   Abschnitt 3).
3. Nachmessung von 224 Maven-Tests, 19/19 Security, 3/3
   Transport und 1/1 UI durch eine Lane mit Shell-Zugriff
   steht aus; ebenso Markdown-Lint und Git-Status.
4. Cleanup von Worktrees, alten Branches und
   Meilenstein-Abschlüssen ist laut TASK-34.8 ausdrücklich
   nicht Teil von M4 und bleibt bei einer anderen Session.

### Disposition je Punkt (Stand 2026-12-19)

1. **Geschlossen.** Epic TASK-34 ist Done (2026-12-15), AC6 ist
   abgehakt; TASK-34.8 ist Done mit AC1 bis AC4 abgehakt
   (`docs/uebergabe.md`: „Keine offenen Punkte aus M4").
2. **Durch den Menschen akzeptiert am 2026-12-15.** TASK-79 (Done):
   die M4-Metriken werden als nicht erhoben akzeptiert.
3. **Teilweise geschlossen, Rest durch den Menschen akzeptiert am
   2026-12-19.** markdownlint der Nachweisdateien lief am 2026-12-19
   mit Exit 0. Die Nachmessung der Testzahlen und die Prüfung des
   Git-Status sind nicht erledigt (M4-Worktree nicht sauber); sie sind
   mit den verbleibenden Punkten akzeptiert (TASK-34.8, Kommentar #7).
   Owner bleibt eine Lane mit Shell-Zugriff.
4. **Durch den Menschen akzeptiert am 2026-12-19.** Der Cleanup
   bleibt bei einer anderen Session; die M4-Worktrees existieren am
   2026-12-19 noch. Er ist mit den verbleibenden Punkten akzeptiert
   (TASK-34.8, Kommentar #7).

## 5. Verwandte Dokumente

- Akzeptanzprotokoll: [TASK-34.8.md](TASK-34.8.md)
- Metriken: [TASK-34.8-metriken.md](TASK-34.8-metriken.md)
- mTLS-Nachweis: [TASK-34.7.20.md](TASK-34.7.20.md)
- Checkpoint: [../uebergabe.md](../uebergabe.md)
