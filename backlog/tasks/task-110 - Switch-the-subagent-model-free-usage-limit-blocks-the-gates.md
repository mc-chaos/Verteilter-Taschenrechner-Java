---
id: TASK-110
title: 'Switch the subagent model: free usage limit blocks the gates'
status: Done
assignee:
  - Mensch
created_date: '2026-12-17 19:21'
updated_date: '2026-12-18 19:36'
labels:
  - m4
dependencies: []
ordinal: 225000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Judge and documentation subagents fail with 'Free usage limit reached. This workspace has OpenCode Go: switch to an OpenCode Go model to keep going (in OpenCode, /connect → OpenCode Go, then /models).' TASK-102 is In Progress with commit b9d20e0 and a passing test gate, but its judge and documentation gates cannot run until a working model quota is available. Action for the human: select an OpenCode Go model (or wait for the free quota reset), then the orchestrator resumes.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: Mensch
created: 2026-12-18 19:36
---
Human confirmed: close as Done - the subagents run again in this session (prover/smith/fast-generic/warden succeeded repeatedly). If a judge or documentation gate hits the free usage limit again, reopen it.
---
<!-- COMMENTS:END -->
