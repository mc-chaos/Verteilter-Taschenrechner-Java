---
id: TASK-96
title: Strengthen the XXE guard tests
status: Done
assignee: []
created_date: '2026-12-16 01:19'
updated_date: '2026-12-17 18:21'
labels:
  - testing
  - soap
  - m4
dependencies: []
type: task
ordinal: 211000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F2/F3 of TASK-71: the external-DTD test uses a plain text file that would fail parsing anyway, and the billion-laughs case has only four levels (~3 KB). Use a valid DTD that defines an entity referenced in the body with the canary as its value, and a real expansion bomb (9-10 levels).
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-17 18:16
---
Judge-Votum TASK-96 (Strengthen the XXE guard tests): PASS

Geprueft gegen HEAD b8a3486 ueber origin/main 254fb4b:
- git diff origin/main..HEAD: nur frontend/.../soap/SoapClientConfigXxeTest.java (+94/-7), kein Produktionscode.
- Eigener Lauf (sequenziell, Worktree task-96-xxe-guards): ./mvnw -o -pl frontend test -Dtest=SoapClientConfigXxeTest -> Tests run: 4, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS.

Zu den Review-F2/F3-Fragen:
1. Valide externe DTD, Entity im Body, Canary als Wert: attack.dtd enthaelt <!ENTITY xxe SYSTEM "<canary-uri>"> (Z.66-69), Payload <!DOCTYPE soapenv:Envelope SYSTEM "<dtd-uri>"> mit Body <leak>&xxe;</leak> (Z.72-74). Gegenprobe parseWithoutProtection (Z.76-79, 147-153) parst ungeschuetzt erfolgreich und der Text enthaelt die CANARY - die Payload scheitert also nicht mehr an einer reinen Textdatei als DTD. Das DTD ist syntaktisch valide, der DOCTYPE-Name passt zum Root-Element (Z.70-73).
2. Bombe 9-10 Ebenen: lol bis lol10, jede Stufe 10 Referenzen auf die vorherige (Z.90-99), Body referenziert &lol10; (Z.101). Gegenprobe per StAX ohne Ersetzung findet die EntityReference lol10 (Z.103-105, 162-179) - belastbar fuer DTD und Referenz, ohne die Expansion auszufuehren; die Kette ist aus Z.90-99 textuell pruefbar.
3. Richtiger Ablehnungsgrund: Alle Ablehnungsfaelle pruefen SoapMessageCreationException UND den wortwoertlichen JDK-Grund "Document Type Declaration is not allowed" (DOCTYPE_REJECTED, Z.48) in der gesamten Ursachekette (messagesOf Z.200-206): Bombenfall Z.107-114, gemeinsam genutzte Pruefung fuer externe Entitaet/externe DTD Z.128-139, dort zusaetzlich kein CANARY im Fehler (Z.137-139). Kein "irgendein Fehler" genuegt.
4. Belastbare Gegenproben: externe DTD loest ungeschuetzt tatsaechlich die CANARY auf (Z.76-79); benignSoapMessageIsAccepted (Z.117-126) beweist unveraendert die Positivannahme der Factory.
5. Keine Abschwaechung: Diff zeigt nur Verstaerkungen. Der externe-Generelle-Entitaet-Test (Z.53-61) behaelt Payload und Assertions und gewinnt die DOCTYPE-Grund-Pruefung hinzu; die Bombe waechst von lol4 auf lol10. Keine TODO-Kommentare in der Datei (grep ohne Treffer).

Nicht-blockierende Hinweise fuer Review/Dokumentations-Gate (keine Auflagen dieses Gates, Testaussage unberuehrt):
H1: Der Kommentar Z.86-87 nennt 3*10^10 Zeichen (~30 GB); rechnerisch sind es 10^9 Kopien von "lol" = 3*10^9 Zeichen (9 Expansionsstufen ueber 10 Entitaeten). Die Ablehnung erfolgt per DOCTYPE vor jeder Expansion, daher ohne Auswirkung auf die Schutzwirkung.
H2: Die Klassendoku Z.34-37 behauptet eine Gegenprobe fuer jeden Ablehnungsfall; externalGeneralEntityIsRejectedWithoutLeak (Z.53-61) hat keine ungeschuetzte Gegenprobe (vorbestehend, nicht Gegenstand von F2/F3). Formulierung einschranken oder Gegenprobe ergaenzen.

Auflagen: keine. PASS
---

author: orchestrator
created: 2026-12-17 18:21
---
Judge: PASS. Review: PASS (F1/F2 fixed). Test gate: PASS (xxe 4/4, all soap client tests 9/9). Docs: no change needed. Merged via PR https://github.com/mc-chaos/Verteilter-Taschenrechner-Java/pull/76, commit 1937144a66e119fe577c7f54fb3de06c5ca23737.
---
<!-- COMMENTS:END -->
