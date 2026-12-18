# Test concept

[README](../README.md) → [docs/index.md](index.md) → **testing.md**

## 1. Purpose and scope

This document sets out binding rules for how tests are selected, designed and
proven before a merge. It supplements the
[documentation index](index.md) and the [basic principles](principles.md),
especially the principle "Spec before code".

The test levels are means of risk reduction, not a mandatory list for every
project. If a level is missing, the project decision must justify why it does
not fit the risk and shape of the system.

## 2. Test levels

### Unit tests

- **Check:** A small unit in isolation, such as a function or component
  logic, including its relevant edge cases.
- **Explicitly do not check:** interaction with real external systems or the
  complete user-relevant flow.
- **Useful:** For deterministic logic, validations, calculations and error
  handling. They provide fast, targeted feedback.

### Integration tests

- **Check:** The interaction of several components or a concrete boundary to
  an external system against the agreed contract.
- **Explicitly do not check:** all flows and environments of the overall
  system or all user-side interactions.
- **Useful:** When errors at interfaces, in configuration or in interaction
  are likely. External dependencies can be tested through controlled test
  instances or suitable test doubles.

### End-to-end tests

- **Check:** A user-relevant flow through the essential components via the
  intended interfaces.
- **Explicitly do not check:** every internal branch or all error
  combinations in detail.
- **Useful:** For critical flows whose success depends on the interaction of
  several components. The selection should stay limited to a few meaningful
  flows.

Not every project needs all three levels. A missing level and its
justification are documented in the project-specific test convention or a
traceable architecture decision.

## 3. Selecting the test level

Choose the smallest level that soundly tests the risk of the change:

- **Pure logic:** unit test; integration test only when the contract or the
  interaction is affected.
- **Boundary to an external system:** integration test for the contract and
  relevant error cases. Unit tests can complement the internal decision
  logic.
- **User-relevant flow:** end-to-end test for the critical path; supplementary
  tests check individual rules more specifically.

New non-trivial logic needs at least one test that fails without the
corresponding change. The test must check the expected behavior, not mimic
the concrete implementation.

## 4. The red test

A **red test** is a reproducible test that is run before implementation and
fails because the behavior is still missing or faulty. It proves that the
requirement is actually tested.

Before implementation the executed command and the meaningful output are
recorded: the command, the expected state `failed`, and the relevant error
output. An example command shape for this project is
`./mvnw -o -pl frontend test -Dtest=CalculationInputValidatorTest`.

The red test must exist before implementation; it must not be adapted
afterwards to the already built behavior. The evidence belongs to the gate
evidence in
[Project start, section 6](project-start.md#6-task-completion-and-evidence).

### Red test for newly created modules

Section 4 requires a test that exists **before** implementation and fails
without it. That presupposes a code base against which the test can run. For
a module that does not yet exist on the base, the condition is not
fulfillable in this form: there can be no test there that compiles against
the base.

For a newly created module the equivalent evidence therefore applies:

1. The tests are written **first** and run. The run fails, usually when
   compiling, because the library is still missing.
2. Command, exit code and the concrete compiler output are recorded.
3. The evidence is filed in a versioned way, not under `tmp/`.

The subsequent reconstruction — copying the suite to the base and running it —
confirms that the suite does not compile against the base. It does **not**
replace the statement "the test existed before implementation"; that is
provable only by the process, not by an artifact.

A reviewer should not derive a defect from this when the library is provably
missing on the base. Such a defect would otherwise be a demand no lane can
fulfill.

## 5. Test location and naming convention

Project-specific convention:

- **Location:** the Maven standard layout per module, for example
  `frontend/src/test/java/`, `backend/src/test/java/` and
  `backend/operator-service/src/test/java/`. Language-independent suites
  live under `tests/`: `tests/unit` (bats and Python), `tests/security`
  (shell), `tests/m4` (Java harness), `tests/observability` (shell) and
  `tests/e2e` (Robot Framework).
- **File name:** `*Test.java` for JUnit classes, `*.bats` for shell suites,
  `*.robot` for E2E suites and `*.test.mjs` for the WebUI JavaScript tests.
- **Deviations or additional rules:** the WebUI JavaScript tests under
  `tests/unit/webui/` run with `node --test`.

The entries above are the actual directories and naming rules of this
project.

## 6. Tools and commands

The project documents the concretely chosen tools and commands:

- **Test framework:** JUnit 5 (`org.junit.jupiter`) via
  `spring-boot-starter-test`.
- **Assertion library:** AssertJ; Mockito for test doubles.
- **Runner command:** `./mvnw test` in a module, `./mvnw verify` for the
  full build.
- **Command for hook or CI:** `./mvnw verify` in the Coverage workflow;
  the shell suites run as `bats tests/unit`, `bash tests/security/run.sh`,
  `bash tests/m4/run.sh` and
  `bash tests/observability/trace_propagation.sh`; the E2E suite runs as
  `.venv/bin/robot --outputdir tmp/robot tests/e2e` against a running
  stack.
- **WebUI JavaScript gate command:** `node --test` over every indexed
  `tests/unit/webui/**/*.test.mjs` (nested files included).
  The pre-commit hook `.githooks/hooks/pre-commit/060-webui-js-tests`
  executes this command only when staged changes touch `services/webui/**`
  or `tests/unit/webui/**`, against the index state exported to a scratch
  directory. It requires `node` on `PATH` and Node 18 or newer
  (`node --test` requires 18). Without `node` the hook skips the WebUI
  JavaScript tests with a notice; Node older than 18 blocks the commit.

The gate configuration must execute the same documented test assignment.
Tool and command names are project-specific; this concept prescribes no
language, runtime or implementation.

## 7. Test data and mocking

- Test data is deterministic, traceable and limited to the test case.
- Real secrets, credentials and personal data belong neither in test files nor
  in test output. Use only suitable placeholders or synthetic data.
- Mocks and other test doubles are used at system boundaries, not arbitrarily
  for internal collaboration. This keeps tests meaningful without
  unnecessarily pinning implementation details.
- Tests must control their needed data and preconditions themselves; they
  must not silently depend on a random local state.

## 8. Coverage

Project status: **no minimum threshold is enforced**. The POMs configure no
JaCoCo plugin and no coverage limit; the Coverage workflow runs
`./mvnw verify` and uploads `**/target/site/jacoco/` and the surefire
reports when they are present. A threshold is therefore a documented
requirement only once it is configured.

If a threshold is introduced and the measured coverage falls below it, that
requires a documented decision with justification and scope. Coverage is a
hint about tested code, not proof that the tested expectations are
technically correct. Per the
[basic principles](principles.md#gate-manipulation), coverage exceptions
without a documented decision already count as a rule violation.

## 9. Tests in the gate and evidence

Before a merge the tests relevant to the change must run successfully. The
project defines which unit, integration and end-to-end tests are mandatory
in the hook or in CI; a skipped level is justified per section 2.

The WebUI JavaScript unit tests are mandatory in the hook for staged
changes under `services/webui/**` or `tests/unit/webui/**`:
`node --test` over every indexed `tests/unit/webui/**/*.test.mjs` (nested
files included), executed by the pre-commit hook
`.githooks/hooks/pre-commit/060-webui-js-tests` against the index state.
The hook requires `node` and Node 18 or newer. Without `node` on `PATH` the
hook skips the tests with a notice; it is not a hard gate without `node`.
The `CI` workflow also runs the tests with Node 22.

For the gate evidence at least the following are recorded:

- the actually executed command,
- the exit code,
- the meaningful log output or a permanent reference to it,
- the state on which the run was executed.

The evidence must belong to the tested change state. An earlier run or a
result from another state does not replace it.

### Binding evidence to an invariant, not a revision

Evidence that names the current HEAD becomes outdated with every commit that
only adds votes, evidence or documentation. The evidence then becomes the
reason for another gate round although nothing changed in the tested code.

Evidence therefore names:

- the revision that last changed the tested files,
- the command that proves their unchanged state, together with its output,
- the rule that it must be regenerated once one of the tested files
  changes.

A reviewing agent that names a revision instead of an invariant delivers
evidence that becomes invalid with the next commit. That is a finding.

### Evidence must be versioned

A protocol that exists only under `tmp/`, `/tmp` or another ignored
directory is **not** a permanent reference. The reviewer cannot quote it, and
after a clone it no longer exists. Evidence therefore belongs versioned in
the repository, under `docs/nachweise/<task-id>.md`. The verdict itself
stands as a comment in the backlog task.

Evidence that names a revision becomes outdated with every further commit.
It is better to bind it to an invariant: name the revision that last changed
the tested files, the command that proves their unchanged state, and the
rule that the evidence must be regenerated once one of the tested files
changes.

```text
Last change of the tested files: <revision>
Command: git diff --name-only <revision>..HEAD -- <tested paths>
Output: (empty)
Rule: If a commit changes one of the tested files, this evidence must be
      regenerated.
```

Content in code blocks must also be indented straight. The normalization
script deliberately does not touch code blocks, because a shift by one space
would destroy ASCII diagrams.

The general gate evidence is described in
[Project start](project-start.md#6-task-completion-and-evidence).
