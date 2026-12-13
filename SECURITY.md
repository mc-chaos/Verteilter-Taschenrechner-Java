# Security Policy

## Supported versions

Only the current release line is supported with security fixes. The current
version is the value in `VERSION` (1.0.0 at the time of writing).

| Version | Supported |
| ------- | --------- |
| 1.0.x | Yes |
| < 1.0.0 | No |

Older versions receive no security fixes. Upgrade to a supported version to
receive fixes for reported vulnerabilities.

Update this table when `VERSION` moves to a new release line; the supported
line is always the current `VERSION`.

## Reporting a vulnerability

Report suspected vulnerabilities privately through GitHub security
advisories: open the repository's **Security** tab and choose
**Report a vulnerability**. This creates a private advisory visible only to
the reporter and the maintainers.

Do not report vulnerabilities in public issues, pull requests, or commits,
and do not include secrets, credentials, or private data in a report.

## What a report should contain

Include as much of the following as applies:

- Affected component and version (include the `VERSION` value).
- Description of the vulnerability and its potential impact.
- Steps to reproduce, including relevant configuration (without secrets).
- A proof of concept or test case, if available.
- Suggested remediation, if known.

## What to expect

- The report stays private in the GitHub security advisory until disclosure.
- Maintainers acknowledge receipt, assess the report, and keep the reporter
  informed through updates to the private advisory.
- If the report is confirmed, maintainers develop a fix, prepare a release
  for the supported version, and coordinate disclosure with the reporter.
- If the report is not confirmed as a vulnerability, maintainers explain
  the assessment in the advisory.

No fixed response time is promised; maintainers aim to acknowledge reports
promptly and keep the reporter updated on progress.

## Disclosure policy

- Vulnerabilities are handled under coordinated disclosure: details remain
  private until a fix is available or maintainers and the reporter agree on
  disclosure.
- Reporters are asked not to disclose the vulnerability publicly, or to
  exploit it beyond what is necessary to demonstrate it, before disclosure
  is coordinated.
- On disclosure, the fix is released for the supported version and the
  advisory is published with a description of the issue and the fix.
- Credit is given to the reporter in the advisory if the reporter wishes.

## Scope

This policy covers all components of the distributed calculator in this
repository.

Internal security rules for agents and contributors (such as handling
secrets and destructive commands) are in
[docs/security.md](docs/security.md). This file is the public policy for
reporting vulnerabilities.
