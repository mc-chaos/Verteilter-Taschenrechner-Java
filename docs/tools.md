# Tools and sources

[README](../README.md) → [docs/index.md](index.md) → **tools.md**

## 1. Purpose and scope

This file lists the sources and binary tools of the project. It is the
maintenance point for everything the project obtains externally or provides
as a binary: agent skills, language servers, container images and tools the
hooks call.

**Deliberately without version numbers.** This states where something comes
from and how it is procured project-locally — not in which version. Version
information in documentation becomes outdated faster than it is maintained and
leads to outdated versions being installed. Where a version must be recorded,
it belongs in the project's dependency file (`package.json`) or in
`skills-lock.json`, which pins commits. The hooks pin their container images
in code; this file names only the source.

Exception: the section "Verified on 2026-12-11" names versions as a dated
snapshot of the local environment. It is an explicit exception to this rule;
versions the project depends on belong in the dependency files.

## 2. Sources

| Item | Source | License | Location in project |
| --- | --- | --- | --- |
| Agent skills | per skill in `skills-lock.json` and [suggested_skills.md](suggested_skills.md) | per source, as `LICENSE` in the skill directory | `.agents/skills/<name>/` |
| Language server | see section 3 | per tool | `.tools/` or `node_modules/` |
| Container images of the hooks | `ghcr.io/gitleaks/gitleaks`, `docker.io/lycheeverse/lychee` | per image | loaded on demand, not versioned |

## 3. Binary tools

All tools are procured project-locally; global installations are not
permitted (see [AGENTS.md](../AGENTS.md), section 5).

| Tool | Purpose | Project-local procurement | Invocation |
| --- | --- | --- | --- |
| `pyright` | Language server for Python | `npm install --save-dev pyright` | `npx pyright-langserver --stdio` |
| `python-lsp-server` | Alternative for Python | `uv add --dev python-lsp-server` | `uv run pylsp` |
| `typescript-language-server` | Language server for TypeScript and JavaScript | `npm install --save-dev typescript-language-server typescript` | `npx typescript-language-server --stdio` |
| `gopls` | Language server for Go | see official gopls installation documentation | `go tool gopls` |
| `marksman` | Language server for Markdown | place release binary under `.tools/marksman` | `.tools/marksman server` |
| `vscode-json-languageserver` | Language server for JSON | `npm install --save-dev vscode-json-languageserver` | `npx vscode-json-languageserver --stdio` |
| `yaml-language-server` | Language server for YAML | `npm install --save-dev yaml-language-server` | `npx yaml-language-server --stdio` |
| `bash-language-server` | Language server for Bash | `npm install --save-dev bash-language-server` | `npx bash-language-server start` |
| `dockerfile-language-server-nodejs` | Language server for Dockerfiles | `npm install --save-dev dockerfile-language-server-nodejs` | `npx docker-langserver --stdio` |
| `robotframework-lsp` | Language server for Robot Framework | `uv add --dev robotframework-lsp` | `uv run robotframework_ls` |
| `rust-analyzer`, `jdtls`, `clangd` | Language servers without package manager | place binary under `.tools/` | path in `opencode.jsonc` |
| `gitleaks` | Secret scan in the `pre-commit` hook | locally or as Podman image | called by the hook |
| `lychee` | Markdown link check in the `pre-commit` hook | locally or as Podman image | called by the hook |
| `markdownlint-cli` | Markdown lint in the `pre-commit` hook, hint only | `npm install --save-dev markdownlint-cli` | `node_modules/.bin/markdownlint` |

### Marksman

Marksman is a standalone binary; the releases ship ready binaries for Linux,
macOS and Windows. After download rename, make executable and place under
`.tools/marksman`. `.tools/` is excluded in `.gitignore`. On macOS the
quarantine blocks the binary; then `xattr -d com.apple.quarantine .tools/marksman`
helps.

Marksman needs a project root folder: either a Git repository or a
`.marksman.toml` in the root directory. Without it the server works in single
file mode and finds no references across file boundaries.

### robotframework-lsp

The PyPI package is named `robotframework-lsp`, the command however
`robotframework_ls` — with `ls`, not `lsp`. The server starts without a flag
over stdio; `--tcp`, `--host` and `--port` are only for TCP operation.
License: Apache-2.0. The package pulls `robotframework` as a dependency.

The project description on PyPI points out that the server is maintained
primarily for customers of Robocorp and Sema4.ai and that support for the
latest Robot Framework versions is not guaranteed. A project checks the
start with a test call before relying on it.

### Known gap in the hook tools

`markdownlint` the hook resolves project-locally. `yamllint`, `typos` and
`megalinter` it still calls via `PATH`: a project-local installation of
these four tools is only recognized by the hook when it is on `PATH`. The
rule from [AGENTS.md](../AGENTS.md) section 5 is therefore not yet
fulfilled for them; closing the gap is an open task.

They can be procured project-locally like this:

| Tool | Project-local procurement | Invocation |
| --- | --- | --- |
| `yamllint` | `uv add --dev yamllint` | `uv run yamllint` |
| `typos` | place release binary under `.tools/typos` | `.tools/typos` |
| `megalinter` | `uv add --dev megalinter` | `uv run megalinter run --runtimes auto` |

### `uvx` as fallback of two hooks

Two hooks use `uvx` as fallback: `commit-msg/010` for
`conventional-pre-commit` and `pre-push/040` for `commitizen`, each with
pinned version. Both prefer the locally installed tool and only fall back to
`uvx`. `uvx` runs a tool in an isolated cache environment and creates no
project dependency: it is therefore not a project-local reference, but also
not a global installation.

## 4. Maintenance

- Every new tool and every new source gets a line in section 2 or 3 —
  without version number.
- If a version is needed, it belongs in the dependency file or in
  `skills-lock.json`, not here.
- If the procurement of a tool changes, the line is adjusted and the
  invocation in `opencode.jsonc` or in the hook is checked.
- The configuration of the language servers stands in [lsp.md](lsp.md); this
  file lists only the procurement.

## 5. Relation to other documents

- [lsp.md](lsp.md) — how language servers are configured
- [suggested_skills.md](suggested_skills.md) — agent skills and their sources
- `skills-lock.json` — pinned commits of the skills
- [quality.md](quality.md) — hooks and check tools

## Verified on 2026-12-11

The following tools were checked on this host on 2026-12-11. This table is a
dated snapshot of the local environment and is an explicit exception to the
version-free rule in section 1; versions the project depends on belong in
dependency files. The entries are not a project requirement and must not be
treated as pinned.

| Tool | Status | Detail |
| --- | --- | --- |
| `java` | present | 25.0.5.1 (Red Hat) |
| `javac` | present | 25.0.5.1 |
| `JAVA_HOME` | not set | must be set by the developer or the shell |
| `mvn` | present | Apache Maven 3.9.11 (Red Hat build) |
| Maven Wrapper | generated | `mvnw`, `mvnw.cmd`, `.mvn/wrapper/` from Maven 3.10.3 |
| `podman` | present | 6.2.1 |
| `docker` | absent | not needed; podman is used |
| `gh` | present | 2.104.0, authenticated as `mc-chaos`, scopes `gist`, `read:org`, `repo`, `workflow` |
| Network | OK | Maven Central HTTP 200 |
| Resources | present | 16 CPUs, 27 GiB RAM, 412 GiB free |

`JAVA_HOME` is not set on this host. Only `mvnw --version` was measured and
it succeeded; no claim is made about how `./mvnw` resolves `java`.

The Maven Wrapper is prepared and pinned to Maven 3.10.3 (see
`.mvn/wrapper/maven-wrapper.properties`); the actual build definition
arrives with the project's `pom.xml` in M1. The JDK and Maven on this host
are system-level installations; their install provenance was not measured
and is stated here only as the human's account. Tools are installed
project-locally, never globally (see [AGENTS.md](../AGENTS.md),
section 5); the system-level JDK and Maven above are the only exception and
are not project dependencies.
