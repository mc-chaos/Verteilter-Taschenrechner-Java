# Distributed Calculator

Distributed Calculator is a browser-based demonstration of distributed
whole-number arithmetic. Its documented target design connects a WebUI and
services through REST, SOAP and messaging, stores calculation history, and
supports observability. See the [approved concept](docs/concept.md) and
[product specification](docs/SPECS.md) for the target behavior.

## Status: Restart v2

On 2026-12-28, at the human's direction in Workroot TASK-2, all previous
calculator software artifacts were removed. Development is restarting from
the existing documentation under M7 / epic TASK-156. The concept,
specification, architecture records and product decisions remain as
documentation and references; they do not indicate that the removed
implementation is currently available.

Work is tracked Backlog-First. Each task uses its own feature branch and
worktree; behavior changes start with a specification, followed by contract,
tests and implementation. Changes pass the project gates and CI and reach
`main` through a pull request.

## Project documentation

- [Documentation index](docs/index.md)
- [Project overview](docs/PROJECT.md)
- [Product specification](docs/SPECS.md)
- [Approved concept](docs/concept.md)
- [Workflow](docs/workflow.md)
- [Architecture decision records](docs/adr/README.md)
- [Product decision records](docs/pdr/README.md)
- [Project rules](AGENTS.md)
- [Backlog](backlog/)
- Repository: <https://github.com/mc-chaos/Verteilter-Taschenrechner-Java>
