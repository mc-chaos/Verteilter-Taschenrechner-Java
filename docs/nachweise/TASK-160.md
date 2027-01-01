# Evidence: TASK-160 Backlog CLI hook bypass

## Configuration and scope

The isolated probe used these settings in its disposable repository:

```yaml
auto_commit: true
bypass_git_hooks: true
```

Approval provenance for the disposable probe settings is not independently
evidenced here. At the TASK-160.1 base, the Java project's tracked
`backlog/config.yml` has `auto_commit: false` and
`bypass_git_hooks: false`.

On 2027-01-01, the human confirmed making the Workroot configuration change
and authorized recording the values as their decision. In the Workroot
repository `opencode-slim-test`, tracked `backlog/config.yml` has
`auto_commit: true` and `bypass_git_hooks: true` at HEAD
`3be9e85212bd8cafe58a362b8e78e7565b5a1110`; the latest commit touching the
file is `ea5215125dde7af079e1a7887c6bde5cf3fef4df`. This decision concerns
the Workroot configuration only; it does not approve the Java project's
separate `false/false` configuration or establish approval provenance for
the disposable probe.

The inspected Backlog CLI was version 2.1.1. The project does not contain a
source checkout of this compiled CLI. The probe used an isolated disposable
repository; no credentials were used.

## Isolated hook probe

A `pre-commit` hook in the disposable repository logged each invocation and
exited with status 42.

| Setting and operation | Result |
| --- | --- |
| `bypass_git_hooks: true`; `backlog task create 'Bypass true probe' --type task --ac 'Task created by isolated hook probe'` | Exit 0; task committed; hook log absent |
| Control with `bypass_git_hooks: false`; same create operation with a control title | Exit 1; hook ran three times; no second commit was created |

The disposable repository was cleaned after the probe.

## Read-only CLI inspection and limits

Read-only inspection of the compiled CLI binary found the following method
snippets at these byte offsets:

| Method | Byte offset |
| --- | ---: |
| `commitChanges` | 77193592 |
| `commitFiles` | 77193842 |
| `commitStagedPaths` | 77195290 |

The `commitChanges` flow builds `git commit -m ...` and appends
`--no-verify` when `bypassGitHooks` is true. Git's `--no-verify` skips
`pre-commit` and `commit-msg` for this flow; it does not bypass every hook.

The separate selected-path flow filters the supplied paths in `commitFiles`
and calls `commitStagedPaths`, which uses a temporary index and
`git commit-tree`. It skips its manual `pre-commit` and `commit-msg` calls
but still invokes `prepare-commit-msg` and `post-commit`.

This inspection does not prove that every auto-commit entry point uses either
flow, or that every CLI commit is restricted to `backlog/**`. A read-only
Python byte-string scan of the compiled binary exited 0 and located the
snippets; since the repository has no source checkout for that CLI, the
findings are limited to the inspected version and flows.

## Compensating review

For a pull request involving Backlog CLI commits, reviewers must inspect every
commit's changed paths against its authorized role/path scope and verify its
`Role:` trailer. They must also inspect the aggregate PR diff. The net diff
alone can omit an intermediate unauthorized change that was later reverted. A
successful local commit or absence of a hook failure is not evidence that the
paths are authorized. This evidence does not claim that CI or test gates
universally enforce role/path scope.
