# Security

[README](../README.md) → [docs/index.md](index.md) → **security.md**

Security rules for all agents and contributors.
Back-reference: [AGENTS.md](../AGENTS.md)

The public policy for reporting vulnerabilities is the root
[SECURITY.md](../SECURITY.md). This file covers the internal rules.

## 1. Secrets

- **No secrets** (passwords, tokens, API keys, IP addresses) in the repository.
- Sensitive values exclusively in the local configuration file that is listed
  in `.gitignore` — never in Markdown, code or commit history.
- Use placeholders (e.g. `{{api-key}}`).

## 2. Commands

- No destructive commands (recursive deletion, global permission changes,
  `sudo` without need) without explicit confirmation.

## 3. Foreign code and skills

- New skills undergo a security review before use.
- `.agents/` is excluded from the project linters (vendored foreign skills are
  not checked with our configuration).

## 4. Local LLM configuration

- `.claude/` and `.opencode/` are machine-bound and listed in `.gitignore`.
  They are not versioned, so that no LLM-specific paths enter the
  repository.
- **Exception:** `.opencode/plugins/` and `.opencode/commands/` are portable
  and versioned. For this, `.gitignore` uses the content pattern
  `.opencode/*` with negations; an ignored directory itself would make the
  exceptions ineffective.
- **Third exception:** `.opencode/omoslim-free-model-config/` is also
  versioned. The skill maintains the free preset of oh-my-opencode-slim and
  reads and writes the model configuration of the respective machine. It
  contains no credentials; a project without this setup removes it. The
  shipped copy lives under
  `.agents/skills/omoslim-free-model-config/`; the path under `.opencode/` is
  reserved for projects that install the skill there.
- Consequence: protection rules in the ignored configuration (e.g. deny
  rules for environment files or the `block-env` plugin) do not exist
  automatically after a fresh clone.
- Re-establish them locally during setup. The rules themselves belong in this
  file, not only in the local configuration.
- `.agents/` remains the place for portable agent knowledge;
  `.opencode/plugins/`, `.opencode/commands/` and
  `.opencode/omoslim-free-model-config/` are the versioned exceptions under
  `.opencode/`.