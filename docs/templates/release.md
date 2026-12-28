# Template for a release task

[README](../../README.md) → [docs/index.md](../index.md) →
**templates/release.md**

A release is a task without a level prefix with CLI type `chore`. It belongs to
a release branch. Binding rules are the
[SemVer and release rules](../workflow.md#5-semver-and-release-rules) and the
general [workflow commands](../workflow.md#3-workflow-commands).

Run the backlog CLI through the wrapper `scripts/backlog.sh`; it always
operates on the main checkout.

## Fields and title

- **Title:** `{{release-result}}` — without a level prefix.
- **CLI type:** `chore`.
- **Milestone:** `{{milestone-id}}`.
- **Assignee:** `{{role}}`.
- **Version sources:** the first non-empty line of `VERSION` (read by
  `.githooks/hooks/pre-push/020-tag-version-consistency`) and the `<version>`
  in the root `pom.xml`; both must carry the same version value.
- **Target version:** `{{version-from-version-source}}`.

The branch follows the task pattern from
[Workflow, section 1](../workflow.md#1-branch-naming-convention) and the
release pattern from section 5:
`M{{milestone-id}}/task-{{task-id}}-release`.

## Description and acceptance criteria

### Release scope

{{release-scope-and-relevant-commits}}

### Acceptance criteria

- The target version matches the result of `cz bump`, `VERSION` and
  `<version>` in the root `pom.xml`.
- `CHANGELOG.md` was updated manually in Keep a Changelog format; `cz bump`
  does not write this file.
- Before the first release a baseline tag with `v` plus the full value of the
  version source is present.
- The release branch was opened as a pull request and the PR checks were
  awaited.
- After the merge the tag `v{{version}}` lies on `main` and matches exactly
  `v` plus the full value of the version source.

## Procedure

1. Create the release branch and worktree as described in section 5.
2. Preview and apply the version change:

   ```bash
   uvx --from commitizen==4.20.1 cz bump --dry-run --yes
   uvx --from commitizen==4.20.1 cz bump --files-only --yes
   ```

3. Update `CHANGELOG.md` manually.
4. Commit the release change and push the branch. The release consists of two
   commits with their own `Role:` trailer each: first `smith` (`VERSION` and
   `pom.xml`), then `governance` (`CHANGELOG.md`).
5. Open the pull request, await the checks and merge it after review. The
   general PR commands are in
   [Workflow, section 3](../workflow.md#3-workflow-commands).
6. On `main` set the tag `v{{version}}` and push it.

A baseline tag before the first release also uses `v` plus the full version
value including an existing pre-release suffix. The tag must match the source
value exactly.

## CLI command

```bash
scripts/backlog.sh task create "{{release-result}}" \
  --type chore \
  --description "{{release-scope-and-target-version}}" \
  --assignee {{role}} \
  --milestone {{milestone-id}} \
  --ref docs/workflow.md#5-semver-and-release-rules \
  --ac "{{version-sources-and-target-version-match}}" \
  --ac "{{changelog-is-updated-manually}}" \
  --ac "{{release-pr-is-merged-and-tag-matches-version-source-exactly}}"
```
