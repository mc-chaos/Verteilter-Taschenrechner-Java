# Documentation — Index

[README](../README.md) → **docs/index.md** → [PROJECT.md](PROJECT.md)

Central entry point for the project documentation. From here all
existing documents under `docs/` are reachable. The README links to this
index and to `docs/PROJECT.md`.

## Documents

| Document | Path | Description |
|----------|------|-------------|
| README | [../README.md](../README.md) | Entry point, setup and usage |
| Basic principles | [principles.md](principles.md) | Binding working principles |
| Project start | [project-start.md](project-start.md) | Walking skeleton, spikes, gates, metrics |
| Project documentation | [PROJECT.md](PROJECT.md) | Project overview (target picture, scope, architecture) |
| Product concept (M0) | [concept.md](concept.md) | Approved concept: acceptance criteria, components and stack decisions (TASK-1) |
| Handover / checkpoint | [uebergabe.md](uebergabe.md) | Orchestrator checkpoint at compact boundaries, incl. the final M4 state (TASK-34.8.1) |
| Handover M4 (transferred) | [uebergabe-m4.md](uebergabe-m4.md) | Detailed M4 handover, transferred into uebergabe.md (TASK-34.8.1) |
| Architecture | [architecture.md](architecture.md) | Architecture foundation (C4, interfaces) |
| Specification | [SPECS.md](SPECS.md) | Requirements and specification foundation |
| Architecture decisions | [adr/README.md](adr/README.md) | ADR directory, template and process |
| Product decisions | [pdr/README.md](pdr/README.md) | PDR directory, template and process |
| Recommended skills | [suggested_skills.md](suggested_skills.md) | Recommended agent skills and installation |
| Workflow | [workflow.md](workflow.md) | Branches, commits, workflow commands |
| Codemap | [codemap.md](codemap.md) | Generated repository maps produced by `create codemap` |
| Quality | [quality.md](quality.md) | Hooks and language-neutral quality checks |
| Security | [security.md](security.md) | Security rules |
| Security policy | [../SECURITY.md](../SECURITY.md) | Reporting vulnerabilities and disclosure policy |
| Security architecture and threat model | [security-architecture.md](security-architecture.md) | Component security architecture and threat model (TASK-40.12) |
| Authentication concept | [concept-authentication.md](concept-authentication.md) | Rough concept for authentication and authorization (M4) |
| Design: login and token propagation | [design-login-and-token-propagation.md](design-login-and-token-propagation.md) | Login, session, token propagation and role checks (M4, TASK-34.5.1) |
| Design: per-user history and tests | [design-per-user-history-and-test-design.md](design-per-user-history-and-test-design.md) | Per-user history, read rule, retention and test design (M4, TASK-34.5.2) |
| Fine concept: login, token propagation, OTLP and operation | [fein-konzept-m4-anmeldung-und-token.md](fein-konzept-m4-anmeldung-und-token.md) | Login, session, token propagation, OTLP and operation (M4, TASK-34.6) |
| Fine concept: per-user history and tests | [fein-konzept-m4-historie-und-tests.md](fein-konzept-m4-historie-und-tests.md) | Per-user history, read rule, retention and test design (M4, TASK-34.6) |
| Acceptance log M4 | [nachweise/TASK-34.8.md](nachweise/TASK-34.8.md) | M4 acceptance protocol with evidence per criterion (TASK-34.8) |
| Milestone metrics M4 | [nachweise/TASK-34.8-metriken.md](nachweise/TASK-34.8-metriken.md) | Captured M4 metrics and open metric fields (TASK-34.8) |
| Retro M4 | [nachweise/TASK-34.8-retro.md](nachweise/TASK-34.8-retro.md) | Retro for M4 from the recorded evidence (TASK-34.8) |
| Walking skeleton proof | [nachweise/TASK-20.md](nachweise/TASK-20.md) | Evidence for the M1 walking skeleton (TASK-20) |
| mTLS runtime proof | [nachweise/TASK-34.7.20.md](nachweise/TASK-34.7.20.md) | Runtime proof for mutual TLS between services (TASK-34.7.20) |
| Task management | [task-management.md](task-management.md) | Backlog and tasks |
| Tests | [testing.md](testing.md) | Test strategy and test evidence |
| Observability | [observability.md](observability.md) | Logs, metrics and traces |
| Language Server | [lsp.md](lsp.md) | OpenCode configuration and language server |
| Tools and sources | [tools.md](tools.md) | Sources and project-local procurement of tools |
| Test automation (ATDD) | [robotframework-atdd.md](robotframework-atdd.md) | Robot Framework ATDD suites, setup and commands |
| Project guidelines | [../AGENTS.md](../AGENTS.md) | Agent rules and workflow |
| Judge skill | [../.agents/skills/judge/SKILL.md](../.agents/skills/judge/SKILL.md) | Examination in the Judge gate |

## Templates

> Note: `{{...}}` placeholders in the template files below are intentional
> fill-in fields, not open TODOs.

- [feature.md](templates/feature.md) — Feature prompt template
- [bug.md](templates/bug.md) — Bug prompt template
- [refactor.md](templates/refactor.md) — Refactoring prompt template
- [review.md](templates/review.md) — Review prompt template
- [adr.md](templates/adr.md) — ADR prompt template
- [spec-delta.md](templates/spec-delta.md) — Specification change
- [spec.md](templates/spec.md) — Template for a new specification

## Anchor chain

The documents refer to each other in a fixed order:

```text
README.md  ->  docs/index.md  ->  docs/PROJECT.md
README.md  ->  docs/index.md  ->  docs/concept.md
README.md  ->  docs/index.md  ->  docs/uebergabe.md
README.md  ->  docs/index.md  ->  docs/uebergabe-m4.md
README.md  ->  docs/index.md  ->  docs/principles.md
README.md  ->  docs/index.md  ->  docs/project-start.md
README.md  ->  docs/index.md  ->  docs/architecture.md
README.md  ->  docs/index.md  ->  docs/adr/README.md
README.md  ->  docs/index.md  ->  docs/pdr/README.md
README.md  ->  docs/index.md  ->  docs/SPECS.md
README.md  ->  docs/index.md  ->  docs/suggested_skills.md
README.md  ->  docs/index.md  ->  docs/workflow.md
README.md  ->  docs/index.md  ->  docs/codemap.md
README.md  ->  docs/index.md  ->  docs/quality.md
README.md  ->  docs/index.md  ->  docs/security.md
README.md  ->  docs/index.md  ->  SECURITY.md
README.md  ->  docs/index.md  ->  docs/security-architecture.md
README.md  ->  docs/index.md  ->  docs/concept-authentication.md
README.md  ->  docs/index.md  ->  docs/design-login-and-token-propagation.md
README.md  ->  docs/index.md  ->  docs/design-per-user-history-and-test-design.md
README.md  ->  docs/index.md  ->  docs/fein-konzept-m4-anmeldung-und-token.md
README.md  ->  docs/index.md  ->  docs/fein-konzept-m4-historie-und-tests.md
README.md  ->  docs/index.md  ->  docs/nachweise/TASK-34.8.md
README.md  ->  docs/index.md  ->  docs/nachweise/TASK-34.8-metriken.md
README.md  ->  docs/index.md  ->  docs/nachweise/TASK-34.8-retro.md
README.md  ->  docs/index.md  ->  docs/nachweise/TASK-20.md
README.md  ->  docs/index.md  ->  docs/nachweise/TASK-34.7.20.md
README.md  ->  docs/index.md  ->  docs/task-management.md
README.md  ->  docs/index.md  ->  docs/templates/feature.md
README.md  ->  docs/index.md  ->  docs/templates/bug.md
README.md  ->  docs/index.md  ->  docs/templates/refactor.md
README.md  ->  docs/index.md  ->  docs/templates/review.md
README.md  ->  docs/index.md  ->  docs/templates/adr.md
README.md  ->  docs/index.md  ->  docs/templates/spec-delta.md
README.md  ->  docs/index.md  ->  docs/templates/spec.md
README.md  ->  docs/index.md  ->  docs/testing.md
README.md  ->  docs/index.md  ->  docs/observability.md
README.md  ->  docs/index.md  ->  docs/lsp.md
README.md  ->  docs/index.md  ->  docs/tools.md
README.md  ->  docs/index.md  ->  docs/robotframework-atdd.md
```

- [README.md](../README.md) links to this index.
- This index links all documents under `docs/`; the individual ADRs and
  PDRs are reachable through [adr/README.md](adr/README.md) and
  [pdr/README.md](pdr/README.md).
- The detail docs (`workflow`, `quality`, `security`, `task-management`,
  `project-start`) link back to `AGENTS.md` and this index.

## Backlog

- The backlog lives under `backlog/`; the tasks are in `backlog/tasks/`
  and are managed with the `backlog` CLI (see
  [Task management](task-management.md)). A project without a backlog
  runs `backlog init` first.

## Notes

- One topic per file (short, focused Markdown files).
- New documents are registered here in the index and added to the anchor
  chain.
