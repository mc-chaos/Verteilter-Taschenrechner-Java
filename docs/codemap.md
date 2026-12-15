# Codemap

[README](../README.md) → [docs/index.md](index.md) → **codemap.md**

Generated orientation maps of the repository structure.
Back-reference: [AGENTS.md](../AGENTS.md), [Workflow](workflow.md#7-write-authority)

## What `create codemap` produces

The command `create codemap` produces three levels of output:

1. `codemap.md` files per directory or module — mainly under `src/` and,
   for Java, also under `<service-name>/src/`.
2. A root `codemap.md` that summarizes the per-directory and per-module
   codemaps.
3. `.slim/codemap.json`, versioned in the repository.

## Why it exists

The codemap gives orientation in the repository and documents its
structure: the per-directory and per-module files describe their area,
and the root `codemap.md` summarizes them at project level.

## When it is run

The orchestrator runs the command `create codemap` on demand — when
the human asks for it or when a current map of the repository is needed,
for example after larger structural changes.

## Permissions

Running `create codemap` writes exactly these paths: `codemap.md`,
`*/codemap.md`, `**/codemap.md` and `.slim/codemap.json`. The
orchestrator therefore needs `edit` / `write` on exactly those paths;
its write right in [Workflow section 7](workflow.md#7-write-authority)
lists them alongside `AGENTS.md`.

No other role is needed: the orchestrator is the role that runs the
command, so it also holds the write access to the generated files.
