---
id: TASK-66
title: >-
  [feature] Add more GitHub workflows (deps review, lint, scorecard, release,
  coverage, links)
status: Done
assignee: []
created_date: '2026-12-15 07:37'
updated_date: '2026-12-16 07:04'
labels: []
dependencies: []
type: feature
ordinal: 181000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Human approved the proposed set: dependency-review, shellcheck, markdownlint, actionlint, hadolint, ossf-scorecard, commitlint, tag-driven release, coverage artifact upload and lychee link checker. Each workflow minimal permissions, SHA-pinned actions. Stale bot and nightly E2E stay deferred.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The approved workflows exist: dependency-review, shellcheck, markdownlint, actionlint, hadolint, scorecard, commitlint, release, coverage and lychee.
- [x] #2 Each workflow has minimal permissions and SHA-pinned actions with the tag as a trailing comment.
- [x] #3 The new workflows are green on the pull request itself (markdownlint limited to real sources, review/** excluded with a documented reason).
- [x] #4 Stale bot and nightly E2E stay deferred.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-16 06:44
---
Judge-Gate TASK-66 (HEAD 55d6cee, Branch M4/task-66-workflows): FAIL (fail-mit-Auflagen)

AC1 PASS: Alle 10 freigegebenen Workflows existieren (.github/workflows/: dependency-review.yml, shellcheck.yml, markdownlint.yml, actionlint.yml, hadolint.yml, scorecard.yml, commitlint.yml, release.yml, coverage.yml, lychee.yml); git diff origin/main...HEAD zeigt genau diese 10 neuen Dateien (+scripts/demo.sh, +docs-Fixes, AGENTS.md).

AC2 PASS: Skriptpruefung aller uses:-Zeilen der 10 Dateien: durchgehend 40-stellige SHA + Tag als trailing comment (# v...), 0 Ausnahmen. Permissions minimal: contents:read (shellcheck/markdownlint/actionlint/hadolint/commitlint/coverage/lychee), dependency-review zusaetzlich pull-requests:write (dependency-review.yml:7-9), scorecard Job-Level actions:read+security-events:write mit Begruendung (scorecard.yml:10-22), release contents:write (release.yml:7-8). Anmerkung: Die zwei Docker-Images sind per sha256-Digest gepinnt mit Tag im Referenzstring statt trailing comment (shellcheck.yml:41 koalaman/shellcheck:v0.12.0@sha256:..., hadolint.yml:38 hadolint/hadolint:v2.16.1@sha256:...) - gepinnt, aber woertlich kein trailing comment.

AC3 FAIL - lokal exakt reproduziert, nicht nur geschaetzt:
- markdownlint PASS (exakt): markdownlint-cli2 (npx, v0.24.2) mit den exakten Globs aus markdownlint.yml:32-39 -> 72 Dateien, 0 issues, rc=0. Glob-Abgleich per Python-Emulation: 405 .md gesamt, 72 einbezogen, ausgeschlossen backlog/ (52), .agents/ (246), review/ (14), codemap.md (8). review/**-Ausschluss dokumentiert in markdownlint.yml:30-31.
- shellcheck FAIL (exakt, gepinnte Version): Binary aus dem gepinnten Image v0.12.0 extrahiert, im Dateimodus auf dem exakten find-Set des Workflows (32 Dateien) -> 12 Findings, rc=1. Die Baseline (shellcheck.yml:53-60, 6 Eintraege) entspricht exakt dem lokalen shellcheck v0.11.0 (6 Findings, Mengenvergleich gleich) - sie wurde mit der falschen Version gebaut. Unter v0.12.0: 8 NEUE Findings, nicht in der Baseline: .agents/skills/linux-hardening/scripts/audit-system.sh:93,99,109,113 SC2337; scripts/demo.sh:25,27 SC2337; tests/security/cert_telemetry.sh:96,161 SC2337. 2 Baseline-Eintraege unter v0.12.0 nicht mehr gesehen: tests/security/mtls_negative.sh:161:51 SC2016, tests/unit/role-write-scope.bats:38:2 SC2164. Workflow-Logik shellcheck.yml:82-85 beendet dann mit Exit 1 -> im PR rot.
- hadolint FAIL (exakt, gepinnte Version): hadolint v2.16.1 im Dateimodus auf dem exakten find-Set (9 Dateien) -> rc=1, 8 Findings, alle in .agents/skills/create-spring-boot-java-project/assets/Dockerfile* (DL3066, DL4006, SC2010); alle 5 services/*/Containerfile sauber. Das find in hadolint.yml:25-30 schliesst .agents/ nicht aus -> im PR rot.
- actionlint nur geschaetzt PASS: rhysd/actionlint 1.7.12 (Binary aus Image extrahiert) rc=0 auf den 10 Dateien; nicht die exakte raven-actions/actionlint-Dockerumgebung, ShellCheck-Integration des Runners nicht repliziert.
- lychee nur geschaetzt PASS: lychee 0.24.2 mit Workflow-Args (--exclude localhost/127.0.0.1, ./**/*.md) -> 376 total, 101 unique, 0 errors, rc=0; Action-Version v2.9.0 (lychee.yml:23) und CI-Netz nicht repliziert.
- commitlint: Die 3 Commit-Subjects (ci: add..., docs(markdown): fix..., docs: wrap...) sind Conventional-Commits-konform. dependency-review: keine Dependency-Dateien im Diff (kein pom.xml/package*.json) -> ohne Befund erwartbar.
- coverage/scorecard/release vor Push NICHT belegbar: scorecard triggert nur auf push nach main/schedule/branch_protection_rule (scorecard.yml:3-8), release nur auf Tags (release.yml:3-5) - beide laufen im PR gar nicht, ein PR-Gruen ist woertlich nicht herstellbar. coverage triggert auf PR (coverage.yml:4-6), erfordert aber ./mvnw verify - vom Judge nicht ausgefuehrt (keine Datei-/Testaenderungen); Java 25 passt zu pom.xml:29-30.

AC4 PASS: grep nach stale/nightly/e2e in .github/workflows/ und im Diff: keine Treffer. Stale Bot und Nightly E2E bleiben zurueckgestellt.

Auflagen (einzeln pruefbar):
J1 shellcheck-Baseline auf v0.12.0-Stand: Die 8 SC2337-Findings adressieren (scripts/demo.sh:25,27 durch die Lane selbst fixierbar; .agents/skills/linux-hardening/scripts/audit-system.sh und tests/security/cert_telemetry.sh liegen ausserhalb der warden-Schreibrechte - exakte Baseline-Eintraege oder dokumentierter Ausschluss durch deren Owner) und die 2 veralteten Baseline-Eintraege (mtls_negative SC2016, role-write-scope.bats SC2164) entfernen. Nachweis: gepinntes v0.12.0-Binary auf dem find-Set -> 0 NEW-Findings ausserhalb der Baseline.
J2 hadolint: .agents/-Template-Dockerfiles aus dem find-Set ausschliessen (mit dokumentierter Begruendung analog markdownlint.yml:28-29) oder durch Owner fixen; services/*/Containerfile bleiben geprueft. Nachweis: hadolint v2.16.1 Dateimodus auf dem find-Set -> rc=0.
J3 AC3-Nachweis im PR: Nach Push/PR sind die PR-triggernden Workflows (dependency-review, shellcheck, markdownlint, actionlint, hadolint, commitlint, coverage, lychee) mit Run-IDs/Links im Task als gruen zu belegen. Fuer scorecard/release den AC3-Wortlaut korrigieren (keine PR-Trigger) oder deren ersten gruen Lauf nach Merge/Tag belegen - vor dem Push ist AC3 fuer diese zwei nur abschaetzbar.
J4 review/**-Folgetask: markdownlint.yml:30-31 behauptet, review-Findings seien in einem Folgetask verfolgt; ein solcher Task existiert im Backlog nicht (Grep ueber backlog/tasks/ ohne Treffer ausser TASK-66 selbst). Folgetask erstellen und ID im Kommentar nennen oder Kommentar korrigieren.
J5 Dokumentation: Die 10 neuen Workflows sind in README.md/docs/ nicht dokumentiert (Grep: nur vorbestehende lychee-Erwähnungen in docs/quality.md:45,54 und docs/tools.md:30,51). In docs/quality.md oder docs/workflow.md im Task dokumentieren (Chronicler-Gate).

Keine vorherigen Gate-Voten/Auflagen zu TASK-66 im Task vorhanden (Task-Datei ohne Kommentare). Keine neuen TODO-Kommentare im Diff. Judge hat keine Repo-Dateien geaendert (Trockenlaeufe: ShellCheck-/Hadolint-/Actionlint-/Lychee-Binaries aus den gepinnten Images in /tmp/opencode extrahiert, markdownlint-cli2 per npx).
---

author: orchestrator
created: 2026-12-16 07:04
---
Judge: FAIL (J1-J5), all resolved: shellcheck baseline on the pinned version, hadolint scoped, PR green with run IDs, TASK-98 created for review markdown, docs in quality.md. Review: FAIL (F1/R1/F3/F4/R2 fixed, F2/R3/F5 refuted with evidence, H1 done). Merged via PR 61, commit 9987013.
---
<!-- COMMENTS:END -->
