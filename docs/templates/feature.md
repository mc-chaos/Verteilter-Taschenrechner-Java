# Feature: {{title}}

Before implementation create a plan in the `--plan` field of the backlog task
or add it directly in the task. It covers affected files, approach, risks and
edge cases. The plan does not belong in `docs/SPECS.md`. Only the lead agent
clarifies open questions with the human; subagents do not ask.

> The actual tasks are stored in the task management tool **backlog.md**
> (CLI `backlog`), not in this template. See
> [Task management](../task-management.md).

## Context / problem

{{why-is-the-feature-needed}}

## Goal

{{desired-result}}

## Requirements

- {{requirement-1}}

## Acceptance criteria

- [ ] {{measurable-criterion-1}}
- [ ] {{measurable-criterion-2}}

## Not in scope

- {{deliberately-excluded}}

## Constraints

- {{technology-time-dependencies}}

## References

- `docs/SPECS.md`
- `docs/architecture.md`
