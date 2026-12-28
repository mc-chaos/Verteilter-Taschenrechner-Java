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
- In documentation, refer to values by variable or file name only; never
  document a filled-in secret value.

## 2. Commands

- No destructive commands (recursive deletion, global permission changes,
  `sudo` without need) without explicit confirmation.

## 3. Foreign code and skills

- New skills undergo a security review before use.
- Every foreign skill under `.agents/skills/` has an entry in the skill
  review register (`docs/skills-review.md`) with the hash from
  `skills-lock.json`. If the hash of a skill changes, a new review is
  required; a skill without an entry is not used.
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

## 5. Operator environment of the compose stack

- The compose stack reads its operator values from the process
  environment, usually loaded from `.operator-env` in the project root:
  unversioned, mode 600, listed in `.gitignore`, never committed and
  never copied into documentation. Only variable names are documented
  ([../config/operator-env/README.md](../config/operator-env/README.md));
  agents do not read the file's values.
- IdP client secrets, the IdP admin API key and the step-ca material
  (CA password, provisioner key) are not environment variables: they
  live in the gitignored `secrets/` tree and reach containers only
  through read-only mounts (invariant I7). The step-ca provisioner key
  is readable only by the renewal daemon, not by nginx.
- nginx is the sole entry point on HTTPS port 8443 (TLS from step-ca).
  Behind it, only the required OIDC paths of the IdP are exposed; IdP
  admin paths are rejected. Certificate verification against the
  step-ca trust anchor is never disabled globally (scripts and tests
  pin the dev CA explicitly).
- The actuator surface stays internal: status-only `health` on separate
  management ports, not routed by nginx and not published by compose;
  `info` is not exposed over the web (FR-40 interpretation in
  [SPECS.md](SPECS.md)).
- Internal workload hops use mutual TLS (ADR-015): nginx to
  frontend, frontend to backend (SOAP) and backend to the
  operator services. nginx proxies `https://frontend:8080`
  (`services/webui/frontend-proxy.conf`): it verifies the
  frontend leaf against the step-ca trust anchor and presents
  the WebUI leaf as its client certificate; leaf and key are
  written by the renewal daemon, not by
  `scripts/mtls-init.sh` (which issues no webui leaf). The
  frontend serves HTTPS with `client-auth: need`
  (`frontend/src/main/resources/application-mtls.yml`). For the
  JVM hops, the leaves (one per workload, SAN = service name)
  live in the gitignored `secrets/mtls/<service>/` tree and are
  issued from the development step-ca by
  `scripts/mtls-init.sh` — daily or on `up`, because the leaves
  live 24 hours. After a renewal the JVM services must be
  restarted to load the new leaf. For client authentication the
  truststore holds only the step-ca root.
