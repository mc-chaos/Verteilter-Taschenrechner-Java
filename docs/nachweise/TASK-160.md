# Evidence: TASK-160 Backlog CLI hook bypass

## Configuration and scope

The explicitly approved isolated probe used these settings in its disposable
repository:

```yaml
auto_commit: true
bypass_git_hooks: true
```

They describe the probe, not the committed project defaults. At the
TASK-160.1 base, the tracked `backlog/config.yml` has
`auto_commit: false` and `bypass_git_hooks: false`.

The installed Backlog CLI was version 2.1.1. The project does not contain a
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

Read-only inspection of the installed binary found that its `commitChanges`
flow appends `--no-verify` when `bypassGitHooks` is true. Git's `--no-verify`
option skips `pre-commit` and `commit-msg` for that flow.

Inspection also found a separate selected-path flow that filters supplied
paths, uses a temporary index and `git commit-tree`, skips its manual
`pre-commit` and `commit-msg` calls, and still invokes `prepare-commit-msg`
and `post-commit`.

This inspection does not prove that every auto-commit entry point uses either
flow, or that every CLI commit is restricted to `backlog/**`. It does not
establish that all Git hooks are bypassed. Since the repository has no source
checkout for the compiled CLI, the findings are limited to the installed
version and the paths inspected.

## Compensating review

For a pull request involving Backlog CLI commits, reviewers must inspect every
commit's changed paths against its authorized role/path scope and verify its
`Role:` trailer. They must also inspect the aggregate PR diff. The net diff
alone can omit an intermediate unauthorized change that was later reverted. A
successful local commit or absence of a hook failure is not evidence that the
paths are authorized. This evidence does not claim that CI or test gates
universally enforce role/path scope.
