---
id: TASK-127
title: 'Repair the Codacy and PMD workflow failures on PR #44 and #40'
status: Done
assignee:
  - warden
created_date: '2026-12-18 18:43'
updated_date: '2026-12-18 18:59'
labels: []
dependencies: []
type: chore
ordinal: 242000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
PR #44 (M4/task-67-codeql-setup) and PR #40 (dependabot codacy-analysis-cli-action 1.1.0->4.4.7) have red checks whose causes lie outside the PR code (inspection 2026-12-18):
* build-and-pipeline-scan: codacy-analysis-cli-action exits 255 and produces no results.json -> ENOENT on upload.
* pmd-code-scan: pmd-github-action fails with "Cannot read properties of undefined (reading 'browser_download_url')".
* PR #40 additionally: CodeQL advanced workflow uploads SARIF while the repo default setup is enabled ("CodeQL analyses from advanced configurations cannot be processed when the default setup is enabled"); Codacy Security Scan fails with a SARIF category conflict; and the bumped codacy action 4.4.7 itself fails.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Root cause per failing check documented and a decision recorded (fix workflow/action config or pin a version or close the PR)
- [x] #2 PR #44 and PR #40 are either green or closed with a recorded rationale
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-18 18:53
---
Inspection 2026-12-18 against origin/main (b31ca6d) and the failing runs.

Root cause per check:
1. build-and-pipeline-scan (PR #44 and #40) is the Veracode workflow, not Codacy. pipeline-scan runs with empty VERACODE_API_ID/VERACODE_API_KEY, exits 255, and the following SARIF conversion fails with ENOENT results.json (runs 49508870647, 49485235653). origin/main already guards the scan on the secrets and the convert/upload steps on hashFiles (veracode.yml). Both PR branches are 343/349 commits behind main and carry the old unguarded version.
2. pmd-code-scan: the branches pin pmd-github-action v1.2.0 (967a81f). That version resolves PMD latest and expects an asset named pmd-bin-<version>.zip. PMD 7.30.0 publishes pmd-dist-7.30.0-bin.zip, so browser_download_url is undefined. origin/main pins v2.0.0 (d9c1f3c) and pmd is green (run 50357234506).
3. Codacy Security Scan on PR #40: codacy-analysis-cli-action 4.4.7 (562ee3e) emits a SARIF file with multiple runs and upload-sarif rejects multiple runs with the same category. origin/main pins 1.1.0 (d840f88) and is green (run 50357234242).
4. CodeQL on PR #40: the branch adds the advanced codeql.yml while the repository default setup is configured (state: configured), so Analyze fails. PR #44 exists to drop that file; origin/main has no codeql.yml.

Decision: no workflow change on main is needed; main is green for pmd, Codacy and Veracode. Recommendation: close PR #44 and PR #40 as superseded. PR #44's goal is already on main, and PR #40 bumps Codacy to a version that breaks the SARIF upload and re-adds the conflicting advanced CodeQL workflow. If a branch is kept, merge origin/main into it instead of editing main workflows.

Blocker for AC2: the warden host permissions deny git worktree/add/commit/push (docs/workflow.md section 7), so I cannot create a worktree or deliver a branch/PR. Closing or merging the PRs is outside my authority.
---

author: orchestrator
created: 2026-12-18 18:58
---
AC2 evidence (2026-12-18): PR #44 and #40 closed as superseded. #44: fix already on main (4c1a000), branch stale and would regress 13 files (+7/-462). #40: codacy action 4.4.7 SARIF category conflict; main pins 1.1.0 and passes. CodeQL advanced-vs-default conflict resolved on main. No main workflow change needed.
---

author: orchestrator
created: 2026-12-18 18:59
---
Closing as Done: no main workflow change was needed. #44 and #40 are closed as superseded (see comment #2), root causes documented.
---
<!-- COMMENTS:END -->
