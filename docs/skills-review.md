# Skill review

[README](../README.md) → [docs/index.md](index.md) → **skills-review.md**

Review record for the agent skills under `.agents/skills/`.
Backreference: [AGENTS.md](../AGENTS.md), [Security](security.md)

## 1. Purpose

Every external skill under `.agents/skills/` has an entry here. The overview
shows which skills are installed, where they come from and whether they have
been reviewed. A skill without an entry is not used.

Source for origin, license and hash is
[skills-lock.json](../skills-lock.json).
The table shows the first 12 characters of the `computedHash`; the full hash
stands in the lock file.

## 2. Rule

- If a skill's hash changes, a new review is required.
- A skill without an entry is not used.
- The status is honest: without a completed review it stays `pending`, even
  if the skill is already in use.

## 3. Status values

| Status | Meaning |
| --- | --- |
| `pending` | Use allowed, review still open |
| `passed` | Reviewed and approved |
| `rejected` | Do not use |

## 4. Review checklist

- **Origin:** source and commit are traceable in `skills-lock.json`.
- **License:** declared and compatible with use in the project.
- **Executable files:** check scripts, hooks and binaries in the skill.
- **Network and secret access:** no unexpected calls, no reading or sending
  of credentials.
- **Write paths:** no writes outside the project root.

## 5. Overview

As of 2026-12-28: 89 entries, 89 `passed` and 0 `pending`.
`Reviewed on` names the date of the completed review.

| Skill | Source | License | Hash (skills-lock.json) | Status | Reviewed on | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| `agent-bus` | local | GPL-3.0 | — | passed | 2026-12-22 | not in `skills-lock.json`; license confirmed by the human |
| `ai-agent-security` | BagelHole/DevOps-Security-Agent-Skills | MIT | `cedf10fd7226` | passed | 2026-12-22 | — |
| `api-design-principles` | wshobson/agents | MIT | `cd8889e86d65` | passed | 2026-12-22 | example template binds 0.0.0.0 and CORS *, example code only |
| `architecture-blueprint-generator` | github/awesome-copilot | MIT | `c18a34455f29` | passed | 2026-12-24 | — |
| `audit-integrity` | github/awesome-copilot | MIT | `c6592ec70f25` | passed | 2026-12-24 | Markdown only; references .github/Security/ |
| `bash-defensive-patterns` | wshobson/agents | MIT | `ef4e019e1278` | passed | 2026-12-22 | — |
| `bash-linux` | local (copy of a global user skill) | MIT | — | passed | 2026-12-24 | local copy of a global user skill; license MIT confirmed by the human; documentation examples use /tmp paths, network calls and process termination |
| `bash-scripting` | local (copy of a global user skill) | MIT | — | passed | 2026-12-24 | local copy of a global user skill; license MIT confirmed by the human |
| `bats-testing-patterns` | wshobson/agents | MIT | `352fe7871adc` | passed | 2026-12-22 | — |
| `brainstorming` | obra/superpowers | MIT | `a7424777b7f8` | passed | 2026-12-22 | locally modified (telemetry off); server binds 127.0.0.1, writes to `/tmp` and `.superpowers/`, branding fetch disabled locally |
| `breakdown-epic-pm` | github/awesome-copilot | MIT | `4dbcfce6d8ff` | passed | 2026-12-24 | outputs under docs/ways-of-work/ |
| `breakdown-feature-prd` | github/awesome-copilot | MIT | `b4193e634ea5` | passed | 2026-12-24 | outputs under docs/ways-of-work/ |
| `breakdown-test` | github/awesome-copilot | MIT | `782a89222dbe` | passed | 2026-12-24 | templates under docs/ways-of-work/ |
| `caveman` | JuliusBrussee/caveman | Apache-2.0 | `b51af74aacda` | passed | 2026-12-22 | locally modified |
| `caveman-commit` | JuliusBrussee/caveman | Apache-2.0 | `2c1472fb59ee` | passed | 2026-12-22 | locally modified |
| `ci-cd-security` | superagent-ai/skills | MIT | `e867152a9265` | passed | 2026-12-22 | license confirmed by the human |
| `code-review-excellence` | wshobson/agents | MIT | `1cc17f0cc82c` | passed | 2026-12-22 | — |
| `codeql` | github/awesome-copilot | MIT | `6423300c8b76` | passed | 2026-12-24 | documentation names the GitHub token environment variable and a GitHub download; no secrets |
| `container-hardening` | BagelHole/DevOps-Security-Agent-Skills | MIT | `66d7207f8ed9` | passed | 2026-12-22 | — |
| `container-scanning` | BagelHole/DevOps-Security-Agent-Skills | MIT | `8be500a1655f` | passed | 2026-12-22 | — |
| `create-architectural-decision-record` | github/awesome-copilot | MIT | `39fdd31681a0` | passed | 2026-12-24 | creates ADR under docs/adr/ |
| `create-implementation-plan` | github/awesome-copilot | MIT | `c84cea419c51` | passed | 2026-12-24 | local grep/sed snippets only |
| `create-spring-boot-java-project` | github/awesome-copilot | Apache-2.0 (upstream), MIT (adapted) | `83878017e8d4` | passed | 2026-12-28 | project skill; adapted from dr-jskill (references/PROVENANCE.md) |
| `dependabot` | github/awesome-copilot | MIT | `e7dcdefae426` | passed | 2026-12-24 | examples with secret placeholders and registry URLs, no scripts |
| `docker-compose` | BagelHole/DevOps-Security-Agent-Skills | MIT | `825190e3b81a` | passed | 2026-12-22 | demo password is a placeholder, not a real secret |
| `documentation-writer` | github/awesome-copilot | MIT | `b2de0a266264` | passed | 2026-12-22 | locally modified |
| `e2e-testing-patterns` | wshobson/agents | MIT | `4cbd1f546414` | passed | 2026-12-22 | — |
| `editorconfig` | github/awesome-copilot | MIT | `e2950e14f775` | passed | 2026-12-24 | — |
| `fedora-linux-triage` | github/awesome-copilot | MIT | `96f363d593ab` | passed | 2026-12-22 | license confirmed by the human |
| `frontend-craft` | sentimony/skills | MIT | `08b00d4b0b31` | passed | 2026-12-22 | — |
| `frontend-design` | anthropics/skills | Apache-2.0 | `83485963700b` | passed | 2026-12-22 | — |
| `gh-cli` | logicrw/gh-cli-skill | MIT | `cc2f7d1ec645` | passed | 2026-12-22 | locally modified |
| `git-guardrails-claude-code` | mattpocock/skills | MIT | `7aa92e9d469c` | passed | 2026-12-22 | can write hooks to `~/.claude/` (user-initiated) |
| `github-actions-hardening` | github/awesome-copilot | MIT | `ce7df8e90622` | passed | 2026-12-24 | documentation with deliberately insecure examples, no execution |
| `grill-me` | mattpocock/skills | unknown | `ab1acb9fbd9e` | passed | 2026-12-28 | project skill; license not recorded in skills-lock.json |
| `grilling` | mattpocock/skills | MIT | `d5a97de4772c` | passed | 2026-12-22 | license confirmed by the human |
| `java-architect` | Jeffallan/claude-skills | MIT | `561bfc7d980a` | passed | 2026-12-28 | project skill; license from SKILL.md frontmatter, not in skills-lock.json |
| `java-code-review` | decebals/claude-code-java | MIT | `0e43e12b31d6` | passed | 2026-12-28 | project skill; license from SKILL.md frontmatter, not in skills-lock.json |
| `java-coding-standards` | affaan-m/ECC | unknown | `11df0ff4be3c` | passed | 2026-12-28 | project skill; license not recorded in skills-lock.json |
| `java-docs` | github/awesome-copilot | unknown | `07bb8073c5f2` | passed | 2026-12-28 | project skill; license not recorded in skills-lock.json |
| `java-fundamentals` | pluginagentmarketplace/custom-plugin-java | unknown | `3c5d017d268c` | passed | 2026-12-28 | project skill; license not recorded in skills-lock.json |
| `java-junit` | github/awesome-copilot | unknown | `53d2be39e3fe` | passed | 2026-12-28 | project skill; license not recorded in skills-lock.json |
| `java-maven` | pluginagentmarketplace/custom-plugin-java | unknown | `b35c39d7cc7c` | passed | 2026-12-28 | project skill; license not recorded in skills-lock.json |
| `java-refactoring-extract-method` | github/awesome-copilot | unknown | `4d55d3214ea2` | passed | 2026-12-28 | project skill; license not recorded in skills-lock.json |
| `java-springboot` | github/awesome-copilot | unknown | `7a3a5343773c` | passed | 2026-12-28 | project skill; license not recorded in skills-lock.json |
| `javascript-testing-patterns` | wshobson/agents | MIT | `df9a91c014dd` | passed | 2026-12-22 | — |
| `jpa-patterns` | angelmic/everything-claude-code-ios | unknown | `7ff0868ca0bb` | passed | 2026-12-28 | project skill; license not recorded in skills-lock.json |
| `judge` | local | project-owned | — | passed | 2026-12-22 | project skill, no upstream |
| `k8s-security-policies` | wshobson/agents | MIT | `e53f7f282fa2` | passed | 2026-12-22 | — |
| `linux-administration` | BagelHole/DevOps-Security-Agent-Skills | MIT | `d51da00919a7` | passed | 2026-12-22 | — |
| `linux-hardening` | BagelHole/DevOps-Security-Agent-Skills | MIT | `1d8e460d2145` | passed | 2026-12-22 | `harden-system.sh --apply` writes to `/etc` and `/tmp` (symlink race, mktemp recommended), `audit-system.sh` reads the password file under `/etc` |
| `mcp-server-security` | BagelHole/DevOps-Security-Agent-Skills | MIT | `f69ce1fab34d` | passed | 2026-12-22 | — |
| `modern-javascript-patterns` | wshobson/agents | MIT | `9b0a9226c700` | passed | 2026-12-28 | project skill; LICENSE file present |
| `multi-stage-dockerfile` | github/awesome-copilot | MIT | `c74ad7dbfdc5` | passed | 2026-12-22 | license confirmed by the human |
| `omoslim-free-model-config` | yekai1024/omoslim-free-model-config | MIT | — | passed | 2026-12-22 | hash not computed, locally adapted; remove the checked-in `.pyc` file |
| `opentelemetry` | grafana/skills | Apache-2.0 | `e4302d3369cb` | passed | 2026-12-22 | — |
| `playwright-best-practices` | currents-dev/playwright-best-practices-skill | MIT | `111e9d3e9d63` | passed | 2026-12-22 | — |
| `podman` | BagelHole/DevOps-Security-Agent-Skills | MIT | `7495b1893fde` | passed | 2026-12-22 | — |
| `podman-fedora-rootless` | local | MIT | — | passed | 2026-12-22 | project skill, no upstream; license confirmed by the human |
| `ponytail` | DietrichGebert/ponytail | MIT | `56d72677aca0` | passed | 2026-12-22 | locally modified |
| `postgresql-code-review` | github/awesome-copilot | MIT | `a847ed08b9b1` | passed | 2026-12-22 | — |
| `prd` | github/awesome-copilot | MIT | `424b3e518d54` | passed | 2026-12-24 | frontmatter MIT |
| `project-manager-backlog` | local | MIT | — | passed | 2026-12-28 | project skill, no upstream; refreshed from `_tpl_Project` ee06eb6; listed in `skills-lock.json` with local source and null computed hash; license confirmed by the human |
| `repo-standardizer` | github/awesome-copilot | MIT | `617dc57f3522` | passed | 2026-12-24 | documentation instructs gh calls and Git write commands; templates harmless |
| `rf-browser` | manykarim/robotframework-agentskills | Apache-2.0 | `753d41ee82f6` | passed | 2026-12-22 | — |
| `rf-language` | manykarim/robotframework-agentskills | Apache-2.0 | `9f82f4c4a6c0` | passed | 2026-12-22 | — |
| `rf-python-library` | manykarim/robotframework-agentskills | Apache-2.0 | `726ea07a2889` | passed | 2026-12-22 | — |
| `rf-requests` | manykarim/robotframework-agentskills | Apache-2.0 | `2e1a71700b72` | passed | 2026-12-22 | — |
| `rf-restinstance` | manykarim/robotframework-agentskills | Apache-2.0 | `5d9d5e1b2659` | passed | 2026-12-22 | — |
| `rf-selenium` | manykarim/robotframework-agentskills | Apache-2.0 | `254967e3cbfd` | passed | 2026-12-28 | project skill; LICENSE file and SKILL.md frontmatter |
| `rf-setup` | manykarim/robotframework-agentskills | Apache-2.0 | `a9afd3604efc` | passed | 2026-12-22 | — |
| `secret-hygiene` | sentimony/skills | MIT | `f0999f70028d` | passed | 2026-12-22 | — |
| `secret-scanning` | github/awesome-copilot | MIT | `8dde2bc195cf` | passed | 2026-12-24 | documentation names force-push and history cleanup (remediation) |
| `secrets-management` | wshobson/agents | MIT | `29151cb60e64` | passed | 2026-12-22 | — |
| `security-review` | github/awesome-copilot | MIT | `17a664332a57` | passed | 2026-12-24 | reference Markdown only, no scripts |
| `shellcheck-configuration` | wshobson/agents | MIT | `e4a65482cd93` | passed | 2026-12-22 | — |
| `sql-code-review` | github/awesome-copilot | MIT | `843182cd2360` | passed | 2026-12-22 | — |
| `structured-autonomy-generate` | github/awesome-copilot | MIT | `b087f589e439` | passed | 2026-12-24 | outputs under plans/ |
| `structured-autonomy-implement` | github/awesome-copilot | MIT | `daafe6123fc1` | passed | 2026-12-24 | — |
| `structured-autonomy-plan` | github/awesome-copilot | MIT | `914dcf21c0bd` | passed | 2026-12-24 | plans and stores under plans/ |
| `systematic-debugging` | obra/superpowers | MIT | `79ff05831753` | passed | 2026-12-22 | locally modified |
| `tdd` | mattpocock/skills | MIT | `e3e0f78ff1c2` | passed | 2026-12-22 | — |
| `test-gap-audit` | github/awesome-copilot | MIT | `e8bd97ba89af` | passed | 2026-12-24 | script coverage_map.py (stdlib+git, read-only); frontmatter MIT |
| `threat-model-analyst` | github/awesome-copilot | MIT | `bb880dee7f90` | passed | 2026-12-24 | Markdown references with documentation URLs only |
| `verification-planning` | local (copy from oh-my-opencode-slim, src/skills/verification-planning) | MIT | — | passed | 2026-12-24 | local copy from oh-my-opencode-slim (MIT package), no lock entry |
| `vitest` | antfu/skills | MIT | `bd95e41d66d7` | passed | 2026-12-28 | project skill; LICENSE file present |
| `web-design-reviewer` | github/awesome-copilot | MIT | `73ae10d78050` | passed | 2026-12-22 | — |
| `webapp-testing` | anthropics/skills | Apache-2.0 | `48cd9a742a59` | passed | 2026-12-22 | example scripts write outside the project root; `with_server.py` executes passed commands |
| `writing-plans` | obra/superpowers | MIT | `ef082ddb5354` | passed | 2026-12-22 | locally modified |

## 6. Maintenance

- A new skill is first recorded in `skills-lock.json` and then entered here
  with status `pending`.
- After a review, status, date and the result are added in the `Notes`
  column; details belong in `docs/nachweise/`.
- If a hash changes, the status is reset to `pending`.
- `scripts/skills-review-check.sh` compares the overview with
  `skills-lock.json`: it reports missing entries, differing hashes and
  skills with status `rejected`. A hash difference requires a new review
  (section 2).

Back to the [index](index.md).
