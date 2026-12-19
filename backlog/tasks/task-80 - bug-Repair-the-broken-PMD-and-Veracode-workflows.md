---
id: TASK-80
title: '[bug] Repair the broken PMD and Veracode workflows'
status: Done
assignee: []
created_date: '2026-12-15 17:18'
updated_date: '2026-12-15 17:31'
labels: []
dependencies: []
ordinal: 195000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
pmd.yml: pmd/pmd-github-action fails (browser_download_url undefined) and sourcePath 'src/main/java' does not exist in this multi-module Maven repo. veracode.yml: checkout with empty repository input, missing VERACODE_API_* secrets and a SARIF conversion that fails with ENOENT on results.json. Both checks are red on main as well. Goal: workflows run green without removing the security intent.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-15 17:31
---
PMD- und Veracode-Workflow repariert; PR #46 gemergt.
---
<!-- COMMENTS:END -->
