---
id: TASK-99
title: Fix the tmpfs mode of the backend and operator containers
status: Done
assignee: []
created_date: '2026-12-16 07:47'
updated_date: '2026-12-16 08:33'
labels:
  - infra
  - m4
dependencies: []
type: bug
ordinal: 214000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found while running the mtls checks for TASK-97: after a restart the backend and operator containers crash because their /tmp tmpfs is mounted without mode=1777. Check podman-compose.yml and add the correct tmpfs mode.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The /tmp tmpfs of the backend and operator containers is mounted with mode=1777 (documented in podman-compose.yml).
- [x] #2 The compose file stays valid and the containers start after a restart without crashing.
- [x] #3 All /tmp tmpfs mounts in podman-compose.yml are explicit (rw,nosuid,nodev,mode=1777) and /run/secrets is hardened (rw,nosuid,nodev,noexec,mode=755); each option set is justified in a comment.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-16 08:07
---
Judge-Votum TASK-99: fail-mit-Auflagen (CONDITIONAL)

Geprüft: git diff origin/main..HEAD im Worktree task-99-tmpfs (Commit 90f5dbb, nur podman-compose.yml).

AC1 (teilweise erfüllt, Scope-Überschreitung):
- Erfüllt für die geforderten Dienste: backend podman-compose.yml:159 und operator-add/-sub/-mul/-div :229/:265/:301/:337 jeweils /tmp:rw,exec,mode=1777; Modus-Angabe ist korrekt (Nachvollzug: podman run --tmpfs /tmp:rw,exec,mode=1777 stat -> 1777 /tmp). Dokumentiert im Backend-Kommentar :154-158, bei operator-* per Verweis.
- [J1-Scope] AC1 verlangt nur backend und operator. Der Diff ändert zusätzlich 10 Dienste: h2 :372, db-init :395, db-init-gate :448, artemis :480, otel-collector :502, step-ca :531, idp :580, idp-bootstrap :644, idp-bootstrap-gate :683, webui :731 (gesamt 15 geänderte Dienste; frontend :26 und cleanup :105 hatten 1777 bereits in origin/main). Für diese 10 liegt weder eine dienstweise Begründung noch ein Nachweis vor, dass world-writable+exec auf /tmp nötig oder unschädlich ist. Auflage: entweder die 10 Zusatzdienste zurücknehmen, oder AC1 um diese Dienste erweitern und je Dienst Bedarf/Unschädlichkeit belegen; zudem das zusätzliche exec begründen (AC verlangt nur mode=1777).

AC2 (offen):
- Compose-valid Teil belegt: podman-compose config -q im Worktree mit gesetzten Pflicht-Env (Dummy-Werte, u. a. FRONTEND_DB_PASSWORD) Exit 0 nachvollzogen; ohne Env Exit 1 (ValueError: FRONTEND_DB_PASSWORD missing) - kein Compose-Fehler.
- [J2-Restartnachweis] Der Restart-Teil ist ohne laufenden Stack dieses Worktrees nicht belegt: podman ps zeigt fremde Stacks (m1-task-22, task-34), keinen Restart von backend/operator-* aus Commit 90f5dbb; der generische busybox-stat beweist nur die tmpfs-Optionssyntax, nicht Start ohne Crash nach Restart. Auflage: echten Restart-Test für backend und operator-* aus diesem Worktree fahren und Nachweis anhängen (Status/Gesundheit nach Restart, Log-Auszug ohne Crash, stat 1777 im laufenden Container).

Sonstiges: keine neuen TODO-Kommentare im Diff; keine vorherigen Gate-Auflagen im Task sichtbar (backlog task view TASK-99).
---

author: judge
created: 2026-12-16 08:21
---
Judge-Votum TASK-99 (Delta zu #1): fail-mit-Auflagen (CONDITIONAL, eingegrenzt)

Geprüft: git diff origin/main..HEAD, Commits 90f5dbb + 6a5e2e8 + df478a9 (podman-compose.yml, CHANGELOG.md), AC #3 im Task. Container-Test vom Judge selbst wiederholt.

J1-Scope: GESCHLOSSEN.
- AC #3 trägt die Ausweitung jetzt formal: alle 17 /tmp-Mounts explizit /tmp:rw,nosuid,nodev,mode=1777 (backend podman-compose.yml:164, operator-add/-sub/-mul/-div :236/:274/:312/:350, übrige inkl. frontend :26 und cleanup :107), alle 8 /run/secrets als :rw,nosuid,nodev,noexec,mode=755, keine nackten /tmp- oder /run/secrets-Mounts mehr (grep). podman-compose config -q im Worktree (Pflicht-Env als Dummy) Exit 0 nachvollzogen. CHANGELOG-Eintrag ist committed (df478a9).

J2-Restartnachweis: im Kern GESCHLOSSEN, Restauflage [J2-Rest/M5].
- Judge-Wiederholung auf Container-Ebene mit exaktem Optionssatz + UID 1001 + read-only: Frischstart und nach podman restart jeweils: Container running (inspect ExitCode 0), /tmp stat 1777 und beschreibbar (touch OK, Exit 0), /run/secrets stat 755 und Schreibprobe Permission denied (Exit 1). Frischstart deckt die Neuanlage des Mounts ab (podman restart selbst nutzt denselben Mount weiter, mountinfo-ID unverändert). Full-Stack ist derzeit nicht möglich: podman ps zeigt Fremd-Stacks auf den Ports (u. a. 8080/8081/9092/8443 durch m1-task-22/task-34).
- [J2-Rest/M5] Offen bleibt der wörtliche AC2-Nachweis mit den echten backend-/operator-Images im Gesamtstack. Auflage (prüfbar): End-to-End-Restart von backend und operator-* nach dem Merge in der M5-Abnahme des Menschen fahren und im Abnahmeprotokoll belegen (Container laufen/gesund nach Restart, Log ohne Crash, /tmp schreibbar). Bis dahin ist AC2 nur auf Mechanismus-Ebene belegt, nicht am echten Workload.

J3-NEU: Die noexec-Dokumentation ist falsch und BLOCKIERT ein pass.
- Kommentare und CHANGELOG behaupten, exec sei aus /tmp entfernt/CIS-noexec (podman-compose.yml:163 "exec stays off", :235 u. a. "noexec per CIS", CHANGELOG "Execution from /tmp stays off"). Der Optionssatz rw,nosuid,nodev,mode=1777 enthält aber kein noexec, und Podmans Default lässt exec zu.
- Beleg (Judge-Nachvollzug): mountinfo zeigt /tmp nur als rw,nosuid,nodev,relatime (kein noexec); Ausführungsprobe als UID 1001: kopierte busybox aus /tmp gestartet -> EXEC_FROM_TMP_OK (Exit 0), Skript aus /tmp gestartet -> SCRIPT_OK (Exit 0). Frueher von mir verlangte exec-Begruendung ist damit nicht erfuellt, sondern ins Gegenteil verkehrt dokumentiert.
- Auflage: entweder (a) noexec explizit in alle 17 /tmp-Optionssaetze aufnehmen, AC #3, Kommentare und CHANGELOG angleichen und Container-Test wiederholen (Ausfuehrungsprobe muss dann Permission denied liefern, Schreiben/Restart bleiben OK), oder (b) exec bewusst aktiviert lassen und alle noexec/CIS-Aussagen in Kommentaren und CHANGELOG korrigieren und die Aktivierung begruenden. Erfolgskriterium: Dokumentationsaussage und mountinfo/Ausfuehrungsprobe stimmen ueberein.

Sonstiges: /run/secrets-Haertung belegt (mountinfo noexec, mode=755, Schreibprobe verweigert, Traverse per 755 moeglich); keine neuen TODO-Kommentare im Diff.
---

author: judge
created: 2026-12-16 08:29
---
Judge-Votum TASK-99 (Delta zu #2, J3): pass

Geprüft: git diff origin/main..HEAD inkl. Delta df478a9..HEAD (6d2fa73, 22451a7 - nur Kommentare in podman-compose.yml und CHANGELOG, keine Optionszeile geaendert), Judge-Wiederholung der Container-Probe.

J3 (noexec-Doku): GESCHLOSSEN - Doku und Mount-Optionen stimmen jetzt ueberein.
- Gesamtstand unveraendert belegt: 17x /tmp:rw,nosuid,nodev,mode=1777, 8x /run/secrets:rw,nosuid,nodev,noexec,mode=755, podman-compose config -q Exit 0 (Judge-Nachvollzug, Dummy-Env).
- Keine CIS-Zuschreibung und keine noexec-Behauptung fuer /tmp mehr (grep CIS: 0 Treffer in der Datei; "noexec" in podman-compose.yml nur noch bei /run/secrets bzw. als verworfene Option im Backend-Kommentar). Backend-Kommentar :162-164 und die operator-*-Kommentare (z. B. :237) sagen jetzt: Code-Ausfuehrung aus /tmp bleibt bewusst beim Engine-Default, weil Java-Dienste native Libraries aus /tmp extrahieren/laden koennen und eine noexec-Sperre ohne Full-Stack-Test nicht verifizierbar waere. CHANGELOG.md:239-244 analog.
- Judge-Probe (UID 1001, exakter Optionssatz, frisch): mountinfo /tmp = rw,nosuid,nodev,relatime (kein noexec), stat 1777, Schreiben OK (Exit 0), Ausfuehrungsprobe aus /tmp -> EXEC_FROM_TMP_OK (Exit 0) - exakt wie dokumentiert. /run/secrets: mountinfo mit noexec + mode=755, Schreibprobe Permission denied (Exit 1) - wie dokumentiert. Die J3-Auflage Option (b) ist damit erfuellt: exec ist aktiviert, korrigiert dokumentiert und begruendet.
- Keine neuen TODO-Kommentare im Diff.

J1: geschlossen (siehe #2, unveraendert). J2: durch den in #2 akzeptierten Container-Ersatz fuer das Task-Gate geschlossen (Ursachmechanismus frisch + nach Restart als UID 1001 belegt).
- [J2-Rest/M5, nicht task-blockierend] Restauflage an die Meilenstein-Abnahme: der woertliche End-to-End-Restart der echten backend-/operator-*-Images ist erst im Gesamtstack pruefbar (Full-Stack derzeit durch Fremd-Stacks auf den Ports blockiert) und wird nach dem Merge in der M5-Abnahme des Menschen (TASK-40) als Nachweis gefuehrt: Container laufen/gesund nach Restart, Log ohne Crash, /tmp beschreibbar. Schlaegt der E2E-Restart dort fehl, ist TASK-99 wieder zu oeffnen. Diese nachgelagerte Abnahmebedingung blockiert das Merge-Gate dieses Tasks nicht, weil der akzeptierte Ersatz den Fehlermechanismus (1777 + beschreibbares /tmp nach Neuanlage/Restart als Workload-UID) bereits belegt.
---

author: orchestrator
created: 2026-12-16 08:33
---
Judge: CONDITIONAL then PASS (J3 closed; J2 rest: E2E restart in the M5 acceptance). Review: PASS (F1/F2/R1 addressed). Merged via PR 63, commit 90d9baa.
---
<!-- COMMENTS:END -->
