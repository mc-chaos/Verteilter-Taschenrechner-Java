# Workflow

[README](../README.md) → [docs/index.md](index.md) → **workflow.md**

Regeln für Branches, Commits und den Weg nach `main`.
Rückverweis: [AGENTS.md](../AGENTS.md)

## 1. Branch-Namenskonvention

Zwei Phasen:

### Pre-Projekt-Phase

Solange `backlog/` nicht existiert:

- Branch und Worktree-Ordner: `{{branch-name}}` (kurzer Slug).
- Es gibt keine Task-ID und keine Branch-Musterprüfung; der Pull Request ist
  der Nachweis.

### Ab Projektstart

Ab Projektstart gehört jeder Feature-Branch und jeder Worktree genau zu einem
Task. Das Task-Muster lautet:

```text
^M[0-9]+(\.[0-9]+)?/task-[0-9]+(\.[0-9]+)?(-[a-z0-9-]+)?$
```

Zusätzlich ist für den Backlog der tägliche Branch `backlog/<JJJJ-MM-TT>`
zulässig. Er ist eine Ausnahme vom Task-Branch und braucht keinen eigenen
Worktree:

1. Tagsüber wird der Backlog im Haupt-Checkout und immer über die `backlog`-CLI
    geändert — auch von Lanes, die in einem Worktree arbeiten.
2. Am Ende des Arbeitstages, spätestens vor einer Übergabe, legt
    `fast-generic` im Haupt-Checkout den Branch `backlog/<datum>` an und
    committet dort den Backlog-Stand mit dem Trailer `Role: backlog`.
3. Dieser Commit darf ausschließlich Pfade unter `backlog/` enthalten. Jeder
    andere Pfad im selben Commit fällt unter die Goldene Regel.
4. Der Branch wird mit `git merge --no-ff` nach `main` gemergt.

Bis zum Merge sind die Backlog-Änderungen nur im Haupt-Checkout sichtbar.
`pre-push/010-prevent-main-push` lässt `backlog/<JJJJ-MM-TT>` neben dem
Task-Muster zu; ein Push auf `main` bleibt blockiert, auch wenn er einen Merge
enthält. Mit Remote wird `main` deshalb über einen Pull Request aus dem
Backlog-Branch aktualisiert. Ohne Remote genügt der lokale Merge.

Beispiele:

| Branch | Bedeutung |
| --- | --- |
| `{{branch-name}}` | Pre-Projekt |
| `M1/task-12` | Milestone M1, Task 12 |
| `M2/task-7-fix-lychee` | Milestone M2, Task 7, Slug `fix-lychee` |
| `M1.1/task-3.2` | Unter-Milestone M1.1, Task 3.2 |
| `backlog/2026-12-09` | täglicher Backlog-Branch |

- Die Milestone-Kennung folgt den
  [Milestone-Regeln](task-management.md#6-milestones). Im Branch steht die
  **Projekt-Kennung** (`M1`, `M1.1`), nicht die Backlog-ID der Milestone
  (`m-0`). Backlog vergibt diese ID selbst und lässt sie sich nicht umbenennen.
- Die Task-Nummer im Branch ist die Zahl aus dem Dateinamen `task-<n>` unter
  `backlog/tasks/`; die Anzeige-ID `TASK-<n>` ist dieselbe Nummer in
  Großschreibung.
- Backlog legt eine unbekannte Milestone, die als `--milestone` übergeben wird,
  ohne Fehler neu an. Prüfe die vergebenen IDs mit
  `backlog milestone list --plain`, bevor du einen Branch benennst.
- Worktree-Namen folgen exakt dem Branch-Namen.
- Der Commit-Typ steht in der Commit-Nachricht, nicht im Branch-Namen.

**Prüfung durch den Hook:** `pre-push/010` prüft das Task-Muster oder das
Backlog-Muster, sobald `backlog/` im Repo-Root existiert. `BRANCH_PATTERN`
ersetzt das Muster (POSIX-ERE), `BRANCH_CHECK=off` deaktiviert die
Branch-Prüfung. Die Sperre für `main` und den Default-Branch bleibt davon
unberührt. Ohne `backlog/` (Pre-Projekt) gibt es keine Branch-Prüfung.

## 2. Commit-Konvention (Conventional Commits)

Format: `{{typ}}({{bereich}}): {{ergebnis}}` — Bereich optional.

Erlaubte Typen: `feat`, `fix`, `docs`, `style`, `refactor`, `test`, `chore`,
`ci`, `build`, `perf`, `revert`, `bump`.

Der `commit-msg`-Hook (`conventional-pre-commit`) erzwingt das Format lokal.
Merge-Commits (`Merge pull request ...`) sind erlaubt. Bei
`gh pr merge --merge` bleibt der plattformseitig erzeugte Standard-Betreff
unverändert; Task-ID und Meilenstein müssen nicht im Merge-Commit stehen. Sie
werden im Task und Pull Request nachgewiesen.

Ab Projektstart zusätzlich Trailer:

```text
  Role: {{rolle}}
  Task: {{task-id}}
```

In der Pre-Projekt-Phase entfällt der `Task:`-Trailer.

Beispiele:

- `feat(api): add health endpoint`
- `docs: describe worktree workflow`
- `fix(hooks): correct megalinter invocation`
- `chore: ignore generated reports`

## 3. Workflow-Befehle

```bash
# 1. main aktualisieren
git checkout main
git pull origin main

# 2. Worktree + Branch anlegen
git worktree add worktrees/{{branch-name}} -b {{branch-name}}

# 3. im Worktree arbeiten und committen
cd worktrees/{{branch-name}}

# 4. Branch pushen
git push -u origin {{branch-name}}

# 5. Pull Request öffnen
gh pr create --base main --head {{branch-name}}

# 6. PR mergen (nach Review) und Branch löschen
gh pr merge {{pr-nummer}} --merge --delete-branch

# 7. Worktree entfernen, main aktualisieren
cd {{haupt-checkout}}
git worktree remove worktrees/{{branch-name}}
# Ein entferntes Worktree-Verzeichnis kann als prunable Eintrag zurückbleiben.
# Ohne prune verweigert git branch -d das Löschen des Branches.
git worktree prune
git branch -d {{branch-name}}
git checkout main
git pull origin main
```

## 4. Ausnahme: Hook umgehen

Nur wenn der menschliche Anwender es ausdrücklich anweist, darf der
`pre-push`-Hook mit `git push --no-verify` umgangen werden. Das ist die
Ausnahme, nicht die Regel.

## 5. SemVer- und Release-Regeln

SemVer und Release gelten für jedes Projekt.

- Versionierung nach [Semantic Versioning](https://semver.org/lang/de/):
  `MAJOR.MINOR.PATCH`.
- Versionsquelle ist die erste vorhandene Datei in dieser Reihenfolge:
  `version` in `package.json`, dann die erste nichtleere Zeile in `VERSION`.
- Pre-Release-Suffixe sind zulässig, wenn sie in der Versionsquelle stehen.
  Ein Tag muss exakt `v` plus dem vollständigen Quellwert entsprechen.
- Tags: `v{{major}}.{{minor}}.{{patch}}` (`tag_format = "v$version"`).
- Tool: commitizen (`cz`) mit `cz_conventional_commits`.
- Zuordnung: `feat` → MINOR, `fix` → PATCH, `BREAKING CHANGE` → MAJOR.
- Vor dem ersten Release ist ein Baseline-Tag erforderlich, damit `cz bump` die
  nächste Version berechnen kann.

### Release-Ablauf

```bash
# 1. Release-Worktree und Branch anlegen
#    Ab Projektstart gehört der Release-Branch zu einem Release-Task.
git worktree add worktrees/M{{meilenstein}}/task-{{task-id}}-release \
  -b M{{meilenstein}}/task-{{task-id}}-release

# 2. Vorschau: naechste Version aus den Commits ableiten
uvx --from commitizen==4.20.1 cz bump --dry-run --yes

# 3. Version in der Versionsquelle schreiben (kein Commit, kein Tag)
uvx --from commitizen==4.20.1 cz bump --files-only --yes

# 4. Committen, pushen, PR oeffnen
#    Zwei Commits mit je eigenem Role:-Trailer:
#    1. smith: VERSION, pom.xml
#    2. governance: CHANGELOG.md
git commit -am "chore(release): bump version to {{version}}"
git push -u origin M{{meilenstein}}/task-{{task-id}}-release

# 5. Nach dem Merge auf main den Tag setzen und pushen
git checkout main && git pull origin main
git tag v{{version}}
git push origin v{{version}}
```

- `CHANGELOG.md` bleibt manuell (Keep a Changelog); `cz bump` schreibt es
  nicht.
- Der Tag-Abgleich ist ein exakter Vergleich mit `v` plus Versionsquelle.
  `pre-push/020` liest die erste vorhandene Quelle in der oben genannten
  Reihenfolge und überspringt die Prüfung mit Hinweis, wenn die Quelle oder
  das nötige Werkzeug fehlt oder die Version nicht lesbar ist.
- Ein Baseline-Tag verwendet `v` plus den vollständigen Versionswert,
  einschließlich eines vorhandenen Pre-Release-Suffixes.
- **Range-Check:** `pre-push/040` prüft die Commit-Range der tatsächlich
  gepushten Refs gegen `origin/<default-branch>`, nicht gegen ein
  Baseline-Tag. Das Baseline-Tag ist nur für `cz bump` und für den
  Versionsvergleich nötig. Fehlt der Remote-Default-Branch oder `cz`/`uvx`,
  überspringt der Hook mit Hinweis.
- **Frisches Remote:** Bei einem neu angelegten Remote ist `origin/HEAD` nicht
  gesetzt, und der Hook kann den Default-Branch nicht ermitteln. Setze ihn
  einmalig mit `git remote set-head origin -a`; danach läuft der Range-Check.

## 6. Worktrees (Pflicht)

Entwicklung findet in einem Git-Worktree statt. Der Haupt-Checkout bleibt auf
`main` und sauber.

- Worktree-Wurzel: `worktrees/` (gitignored, innerhalb des Projekts)
- Ordner und Branch tragen denselben Namen:
  - Pre-Projekt: `{{branch-name}}`, solange `backlog/` nicht existiert.
  - Ab Projektstart: der Branch folgt dem Task-Muster aus Abschnitt 1.

```bash
# Pre-Projekt
git worktree add worktrees/{{branch-name}} -b {{branch-name}}

# Ab Projektstart
git worktree add worktrees/M1/task-12 -b M1/task-12

git worktree list
```

- Hooks gelten automatisch (gemeinsames `.git/hooks`).
- Ein Worktree pro Task; keine parallelen Änderungen im selben Worktree.
- Anlage ist idempotent: existiert Branch oder Worktree, wird er
  weiterverwendet, nicht neu erzeugt.
- Ein Worktree mit nicht versionierten Änderungen wird nicht mit `--force`
  entfernt; erst sichern, dann entfernen.
- Kein direkter Commit auf `main`, auch nicht im Haupt-Checkout.

### Aufräumen

```bash
git worktree remove worktrees/{{branch-name}}
# prunable Einträge entfernen, bevor der Branch gelöscht wird
git worktree prune
git branch -d {{branch-name}}
```

## 7. Schreibhoheit

Ein Zweig, eine Rolle. Jede Rolle schreibt nur in ihrem Bereich; fremde Dateien
werden per Task angefordert.

| Rolle | Schreibrecht | Agent |
| --- | --- | --- |
| `orchestrator` | `AGENTS.md` | `orchestrator` |
| `governance` | `docs/`, `README.md`, `CHANGELOG.md`, `.agents/` | `chronicler`, `documenter` |
| `smith` | `src/`, `crates/`, `backend/`, `frontend/`, `contract/`, `services/backend/`, `services/frontend/`, `services/webui/`, `Cargo.toml`, `Cargo.lock`, `package.json`, `package-lock.json`, `pnpm-lock.yaml`, `tsconfig.json`, `tests/Cargo.toml`, `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn/`, `VERSION` | `smith` |
| `prover` | `tests/` | `prover` |
| `warden` | `podman-compose.yml`, `config/`, `services/db/`, `services/otel/`, `scripts/`, `.githooks/`, `.tools/`, `opencode.jsonc`, `.megalinter.yaml`, `.yamllint`, `.gitignore`, `.editorconfig`, `.dockerignore`, `.containerignore`, `.opencode/`, `skills-lock.json`, `.github/` | `warden` |
| `backlog` | `backlog/` | `fast-generic` |
| `judge` | `review/judge/` | `judge` |

Diese Tabelle wird durch den Hook `.githooks/hooks/commit-msg/020-role-write-scope`
durchgesetzt; ändert sich die Schreibhoheit einer Rolle, ändert sich zuerst
diese Tabelle und danach der Hook.

Die Rolle `judge` schreibt ausschließlich ihre Votum-Datei unter
`review/judge/`.

Eine Skill-Änderung sind stets zwei Commits: die Skill-Dateien unter
`.agents/skills/` durch `governance`, die `skills-lock.json` durch `warden`,
damit eine Rolle sie nicht stillschweigend allein ändern kann.

Diese Tabelle ist die verbindliche Rollen- und Pfadzuordnung. Der Hook
`.githooks/hooks/commit-msg/020-role-write-scope` lehnt einen Commit ab, wenn
gestagte Pfade außerhalb der zugehörigen Schreibhoheit liegen. Zusätzlich darf
`prover` unter `tests/` keine Manifest-Dateien schreiben. Der Hook prüft dafür
die Basisnamen `Cargo.toml`, `Cargo.lock`,
`package.json`, `package-lock.json`, `pnpm-lock.yaml`, `tsconfig.json` und
`pom.xml`;
enthält ein Commit von `prover` eine solche Datei unter `tests/`, wird er
abgelehnt.

- Der Orchestrator schreibt **ausschließlich** `AGENTS.md`. Sonst keine
  Datei; siehe
  [AGENTS.md, Abschnitt 0](../AGENTS.md#0-der-orchestrator-macht-nichts-selbst).
- **Smith und Prover schreiben nicht ineinander.** Der Prover kommt nicht
  an `src/`, der Smith nicht an `tests/`. Das ist die technische
  Absicherung von TDD: wer implementiert, kann keinen Test abschwächen.
- `docs/` gehört `governance`. Weder Smith noch Prover schreiben
  Dokumentation; sie melden den Bedarf als Befund.
- `settings.xml` ist benutzerlokale Maven-Konfiguration, kann
  Zugangsdaten enthalten, wird nie committet und liegt außerhalb des
  Repositories (oder in `.gitignore`).
- Ein Release besteht aus zwei Commits: zuerst `smith` (`VERSION` und
  `pom.xml`), dann `governance` (`CHANGELOG.md`) — jeweils mit eigenem
  `Role:`-Trailer.
- Ein Task über mehrere Bereiche wird zerlegt.
- Vor dem Commit den Diff gegen den eigenen Bereich prüfen.
- Jeder Commit trägt den `Role:`-Trailer. Der Hook
  `.githooks/hooks/commit-msg/020-role-write-scope` prüft ihn gegen diese
  Tabelle.
- Es gibt **keine** Pre-Projekt-Ausnahme für Schreibrechte. Vor dem ersten
  Commit gilt dieselbe Tabelle.
- Der Status eines Tasks wird von der Rolle gesetzt, die die Arbeit beendet
  hat, nicht vom Orchestrator.

### Grenzen der Rollen

Die Agenten `smith`, `prover` und `warden` haben zusätzlich zu `edit` und
`write` auch mutierende Bash-Muster gesperrt: `sed -i`, `tee`, `cp`, `mv`,
`rm` sowie `git add`, `commit`, `push`, `merge`, `rebase`, `reset`,
`restore`, `stash`, `checkout`, `apply`, `worktree` und `branch`.

**Bekannte Lücke:** Eine Ausgabeumleitung wie `cargo test > datei` ist
weiterhin möglich. Sie kann eine Datei erzeugen, aber nicht in den Index
bringen — der Hook prüft die gestagten Pfade gegen die Rolle, und ein
unsauberer Arbeitsbaum fällt dem Test-Gate auf. Die harte Schranke bleibt
die Host-Berechtigung.

## 8. Temporäre Dateien

- Projekt-Temp: `.tmp/` im Projekt-Root, gitignored.
- Pro Task `.tmp/{{task-id}}/`; am Task-Ende aufräumen.
- `.tmp/` nie committen.
- Kein Schreiben nach `~`, `/var/tmp` oder in fremde Projektverzeichnisse.
- Ausnahme: vom Harness bereitgestelltes Temp (`{{harness-temp}}`) für
  Werkzeug-Ausgaben.
