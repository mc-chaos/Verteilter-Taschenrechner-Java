---
id: TASK-159
title: Make inherited OTEL MCP start in nested project roots
status: Done
assignee:
  - '@omos'
created_date: '2026-12-31T16:38:21Z'
updated_date: '2026-12-31T19:04:59Z'
field_updated_at:
  content: '2026-12-31T19:04:59.879Z'
  status: '2026-12-31T19:04:59.879Z'
labels: []
dependencies: []
references:
  - opencode.jsonc
  - ../_tpl_Project/opencode.jsonc
priority: medium
type: bug
ordinal: 284000
workflow_history:
  - at: '2026-12-31T16:38:23Z'
    author: '@omos'
    status: In Progress
  - at: '2026-12-31T19:04:53Z'
    checked: {ac: [1, 2]}
  - at: '2026-12-31T19:04:59Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The inherited parent-checkout OTEL command did not resolve from either nested project. Project-local overrides were not effective because the inherited configuration took precedence. After user approval, set the inherited server working directory to the shared parent root while keeping the path account-independent.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The inherited OTEL server resolves scripts/run-otel-mcp.sh from both nested project roots using cwd .. without an account-specific path
- [x] #2 GET /api/mcp reports OTEL connected from both nested project locations
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Confirm that the inherited root configuration is the effective OTEL definition for both nested project roots.
2. Set the inherited OTEL server cwd to .. while retaining scripts/run-otel-mcp.sh and existing user path choices.
3. Verify the effective configuration and OTEL connection from both nested project roots.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Inherited root fix merged as workspace commit 1280ffd after user approval. /home/omos/bin/opencode debug config from both project roots confirmed the inherited scripts/run-otel-mcp.sh command and cwd: ..; JSON parse and git diff --check passed. Live GET /api/mcp returned HTTP 200 with otel connected for both locations. The CLI opencode mcp list was not run because port 4319 already had listeners/processes; no reload or process changes were made. The template bus server still fails because its local script is absent and is outside this task.
<!-- SECTION:NOTES:END -->

## Final Summary

<!-- SECTION:FINAL_SUMMARY:BEGIN -->
Set the inherited root OTEL server cwd to .. while preserving the saved command path choices; merged as 1280ffd. JSON parsing and git diff --check passed, and OpenCode debug config from both nested project roots confirmed command scripts/run-otel-mcp.sh with cwd ..; the live MCP API returned HTTP 200 with otel connected at both locations. opencode mcp list was not run because port 4319 was occupied; no process was restarted. The unrelated template bus server still fails because its script is missing.
<!-- SECTION:FINAL_SUMMARY:END -->
