# Language Server (LSP)

[README](../README.md) → [docs/index.md](index.md) → **lsp.md**

## 1. Purpose and scope

This document describes how a project integrates language servers through
OpenCode: what the `lsp` switch in OpenCode V2 actually does, how it is
configured, where the configuration lives and which prerequisites must be
fulfilled.

It is aimed at projects working with OpenCode. Projects without OpenCode can
ignore this document.

## 2. What `lsp` does — and what it does not

Two things are often confused:

- **The configuration field `lsp`** starts the built-in language servers for
  the languages detected in the project. The UI then shows diagnostics: type
  errors, unresolved symbols, unused imports. The server also provides a status
  endpoint.
- **The permission key `lsp`** exists in the V2 permission object and is used
  by agent configurations; the plugin of this environment grants it to its
  reading agents, for example. The published permission documentation
  simultaneously states that `lsp` is not a current V2 core permission.

For practice this means: whether an agent can actually use LSP data depends on
the OpenCode version, the agent configuration and the installed plugin. The
permission key is treated like a normal effect key (`allow`, `ask`, `deny`);
a plugin can grant it to its reading agents. In the environment in which this
template originated, the orchestrator had no LSP tool in its tool list — it
worked with search, file tools and the project's check tools. The reliable
benefit of `"lsp": true` lies with the client. A project best checks with a
test call what is actually available to its agents.

## 3. Configuration

The field `lsp` stands in `opencode.json` or `opencode.jsonc`. It knows two
forms:

```jsonc
// Enable all built-in language servers
{ "lsp": true }

// Configure or disable individual servers
{
  "lsp": {
    "pyright": {
      "command": ["pyright-langserver", "--stdio"],
      "extensions": [".py"]
    },
    "typescript": { "disabled": true }
  }
}
```

Fields of a server entry:

| Field | Mandatory | Meaning |
| --- | --- | --- |
| `command` | yes | Command and arguments as array |
| `extensions` | no | File extensions for which the server applies. Whether file names without extension such as `Dockerfile` match is checked by the project with a test call. |
| `env` | no | Environment variables for the server process |
| `initialization` | no | Initialization options |
| `disabled` | no | `true` disables a built-in server |

An entry with `disabled: true` is the only form that works without `command`;
it applies only to already built-in servers.

The shipped `opencode.jsonc` in the root directory contains both forms as an
example: `true` is active, the configuration block is commented out.

## 4. Location

OpenCode reads project configuration from two locations:

- `opencode.json` or `opencode.jsonc` in the project root directory
- `.opencode/opencode.json` or `.opencode/opencode.jsonc`

Both are merged; the file under `.opencode/` takes precedence over the file
in the root directory.

For this template, placement in the root directory is the right location:
`.opencode/` is excluded from versioning except for three exceptions (see
[AGENTS.md](../AGENTS.md), section 3, and [security.md](security.md)). The
shipped `opencode.jsonc` is therefore versioned and belongs to the template.

Configuration changes take effect without restart; `opencode reload` on the
command line forces a reload.

## 5. Prerequisites and installation

`lsp: true` alone is not enough: the language server of the respective
language must be installed.

**Language servers are always installed project-locally.** Global
installations such as `npm install -g`, `pip install --user` or `go install`
into a global directory change the machine, not the project: they are not
reproducible, stand in no dependency file and are missing on every other
machine. A project therefore installs its servers as development dependencies
and starts them through the project's package manager.

| Language | Language server | Project-local installation | Start command |
| --- | --- | --- | --- |
| Python | `pyright` | `npm install --save-dev pyright` | `npx pyright-langserver --stdio` |
| Python (alternative) | `python-lsp-server` | `uv add --dev python-lsp-server` | `uv run pylsp` |
| TypeScript, JavaScript | `typescript-language-server` | `npm install --save-dev typescript-language-server typescript` | `npx typescript-language-server --stdio` |
| Go | `gopls` | `go get -tool golang.org/x/tools/gopls@latest` (Go from 1.24) | `go tool gopls` |
| Markdown | `marksman` | Place release binary under `.tools/marksman` (see [tools.md](tools.md)) | `.tools/marksman server` |
| Robot Framework | `robotframework-lsp` | `uv add --dev robotframework-lsp` | `uv run robotframework_ls` |

For servers without a package manager — `rust-analyzer`, `jdtls`, `clangd` —
the project places the binary in a project-owned directory, for example
`.tools/`, and references it in the configuration. `.tools/` belongs in
`.gitignore`. Source and procurement are maintained by the project in
[tools.md](tools.md); a version belongs in the project's dependency file or
in `skills-lock.json`, not in the README.

The table lists examples, not obligations. A project enters its actual
servers in its configuration and maintains them in [tools.md](tools.md).

## 6. Examples by file type

The following entries show the form for typical file types. The package names
and binaries come from different sources: from the npm registry for the
Node-based servers, from PyPI for the Python-based servers, from the GitHub
releases for `marksman` and from a container registry for the Podman example.
A project checks the start commands with a test call before relying on them.

```jsonc
{
  "$schema": "https://opencode.ai/config.json",
  "lsp": {
    // JSON
    "json": {
      "command": ["npx", "vscode-json-languageserver", "--stdio"],
      "extensions": [".json", ".jsonc"]
    },

    // YAML, with Kubernetes schema
    "yaml": {
      "command": ["npx", "yaml-language-server", "--stdio"],
      "extensions": [".yml", ".yaml"],
      "initialization": {
        "yaml": {
          "schemas": { "kubernetes": "k8s/**/*.yaml" },
          "kubernetesVersion": "1.31"
        }
      }
    },

    // Bash
    "bash": {
      "command": ["npx", "bash-language-server", "start"],
      "extensions": [".sh", ".bash"]
    },

    // Dockerfile and Containerfile
    "dockerfile": {
      "command": ["npx", "docker-langserver", "--stdio"],
      "extensions": ["Dockerfile", "Containerfile", ".dockerfile"]
    },

    // Markdown (Marksman, project-local under .tools/)
    "markdown": {
      "command": [".tools/marksman", "server"],
      "extensions": [".md", ".markdown"]
    },

    // Language server in container (Podman), project read-only.
    // Alternative to "yaml" above: only one of the two entries may be
    // active, because both claim the same file extensions.
    // "yaml-container": {
    //   "command": [
    //     "podman", "run", "--rm", "-i", "--userns=keep-id",
    //     "-v", "{env:PWD}:/workspace:ro", "-w", "/workspace",
    //     "quay.io/redhat-developer/yaml-language-server:latest"
    //   ],
    //   "extensions": [".yml", ".yaml"]
    // }
  }
}
```

On the entries:

- **JSON:** `vscode-json-languageserver` is the server. Similarly named
  packages such as `json-language-server` are placeholders without a server
  and must not be used.
- **YAML:** `yaml-language-server` ships the SchemaStore and the Kubernetes
  CRD store by default; both are active by default. The reserved keyword
  `kubernetes` in `yaml.schemas` loads the Kubernetes schemas,
  `yaml.kubernetesVersion` selects the version. Whether the field
  `initialization` reaches the settings as initialization options is checked
  by the project with a test call.
- **Podman and Docker:** Compose files are YAML and fall under the YAML
  server. The commented entry `yaml-container` shows how a server itself runs
  in a container: `-i` for standard input, `--rm` for a clean end,
  `--userns=keep-id` for rootless Podman so files belong to the user, and
  `:ro` as write protection. If the server needs write rights, `:ro` is
  dropped. Only one of `yaml` and `yaml-container` may be active. The block
  is JSONC: the trailing comma after `markdown` stays, so that
  `yaml-container` can be activated by removing the comment characters.
- **Dockerfile:** the package is named `dockerfile-language-server-nodejs`,
  the binary `docker-langserver`.
- **Kubernetes:** responsible is the YAML server with the keyword
  `kubernetes`; for custom resources the CRD store is active. Validation of
  finished manifests remains the task of `kubeconform` or `kubectl` — that is
  not a language server.
- **Markdown:** recommended is `marksman` — a regular language server with
  completion, definition, references, rename and diagnostics, shipped as a
  standalone binary for macOS, Linux and Windows. The path in the
  configuration is relative to the project root directory; if the server does
  not start, an absolute path helps. Marksman needs a project root folder:
  either a Git repository or a `.marksman.toml` in the root directory. The
  npm package `vscode-markdown-languageserver` is **not** an alternative: it
  has no binary, requires several of its own client requests
  (`markdown/fs/readFile`, watcher) and, per its own README, has not yet been
  tested with other clients. The linter is unaffected by this: `markdownlint`
  is already included as a hint in the `pre-commit` hook (see
  [quality.md](quality.md)).

## 7. Interaction with the hooks

- The `pre-commit` hook validates staged `*.json` files. `*.jsonc` is
  excluded from this, so comments in `opencode.jsonc` remain permissible.
- The project's linter configuration (`.editorconfig`, `.markdownlint.yaml`,
  `.megalinter.yaml`) applies unchanged; `opencode.jsonc` is a configuration
  file like any other.
- Diagnostics from language servers replace neither tests nor a hook. They
  show errors early, but replace no evidence in the gate.

## 8. Agent-side path

For agents there are two paths; neither is part of this template:

- **Natively via permissions:** the permission key `lsp` exists in the V2
  permission object. Whether it gives an agent LSP data depends on version,
  agent configuration and plugin; the published documentation currently does
  not classify it as a current V2 core permission. A project checks this
  best with a test call rather than assuming it.
- **Via an MCP server** that offers LSP functions as tools — finding
  definitions, finding references, reading types, checking diagnostics after a
  change. This is a separate building block, independent of the field `lsp`.

The advantages lie in precision: a search for a symbol name also returns
comments, strings and same-named symbols; a language server returns the actual
callers. Limits remain: a language server replaces neither tests nor an
architecture review.

## 9. Relation to tests and gates

Diagnostics are a hint, not evidence. What must be proven before a merge is
stated in [testing.md](testing.md) and [project-start.md](project-start.md).
