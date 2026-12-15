# Contributing

Thanks for your interest in the Distributed Calculator.

## Rules

`AGENTS.md` is the binding source of truth for all project rules. Read it
before you start.

## Workflow

1. Pick or open a backlog task.
2. Create a feature branch and a worktree for it.
3. Make your change, add tests.
4. Open a pull request against `main`.

Direct pushes to `main` are not allowed.

## Tests

Run the test suite with:

```bash
./mvnw -o test
```

No commit with red checks; no merge without green checks.

## Commits

Use Conventional Commits and add a `Role:` trailer:

```text
feat(module): short summary

Role: developer
```

## Language

All project material is English: code, comments, tests, documentation,
commit messages and task content.

## Questions

Open an issue at
<https://github.com/mc-chaos/Verteilter-Taschenrechner-Java/issues>.
