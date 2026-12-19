---
id: TASK-34.7.1
title: >-
  step-ca container with JWK provisioner and CA trust anchor in the compose
  stack
status: Done
assignee:
  - '@warden'
created_date: '2026-12-12 21:09'
updated_date: '2026-12-13 21:26'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.7
type: feature
ordinal: 53000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Scope: run step-ca as its own hardened container in `podman-compose.yml` with a JWK provisioner without ACME; initialise the CA and define the short-lived leaf profile of about 24 hours under `config/`; take CA material and provisioner keys from environment variables or unversioned read-only files; point the entry URL in `scripts/demo.sh` to HTTPS on port 8443. The webui/nginx service publishes port 8443; step-ca publishes no host port.

Out of scope: nginx TLS configuration and the renewal daemon (TASK-34.7.2); Java changes of any kind.

Order: 1st in the M4 chain (trust anchor; everything else verifies against it).

Dependencies: none. Prerequisite for TASK-34.7.2.

Executing role: warden.

Write area: config/ and podman-compose.yml and scripts/demo.sh (no Java code).

Provisioner-key mount contract (interface with TASK-34.7.2, invariant I7): the source is an unversioned operator file under invariant I7 (not in repository/image). It is mounted read-only into the webui container at /run/secrets/stepca-provisioner.key with mode 0400 and owned by a dedicated renewal-daemon UID distinct from nginx UIDs; only the renewal daemon process uses this key and no other process may read or use it.

Proof: AC1-AC4. Verification criterion and fallback for the never-spiked step-ca core (JWK provisioner and renewal daemon with reload) per D1/ADR-011; step-ca and nginx image versions pinned (34.4-R4); provisioner key and CA password storage under invariant I7 (34.4-R1). Evidence: command output / compose health / certificate inspection recorded in the task.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The step-ca container starts and its health endpoint answers inside the compose network.
- [x] #2 The provisioner issues a leaf certificate for the WebUI service with a lifetime of about 24 hours.
- [x] #3 CA material and provisioner keys come from unversioned read-only operator files under invariant I7 and appear neither in the repository nor in the image; the provisioner key is mounted read-only at /run/secrets/stepca-provisioner.key with mode 0400 owned by a dedicated renewal-daemon UID distinct from nginx UIDs; proof shows the nginx user cannot read the key.
- [x] #4 The webui/nginx service publishes port 8443 and the old host publication of port 8080 is removed from podman-compose.yml; the step-ca container publishes no host port; the stack stays green between the tasks.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 22:28
---
Routed from the Devil gate and the Review gate of story 34.4 on 2026-12-12: D1 and review findings 34.4-R1 and 34.4-R4. The step-ca core was never spiked; this task needs a verification criterion and a fallback for the JWK provisioner and for the renewal daemon with reload. The storage of the provisioner key and of the CA password follows invariant I7. Pin the step-ca and nginx image versions. Evidence: ADR-011:25-49.
---

author: warden
created: 2026-12-13 20:21
---
Implementation complete in worktree M4/task-34-authentication, uncommitted. Changed: podman-compose.yml, config/step-ca/leaf-profile.json, config/step-ca/README.md, scripts/step-ca-init.sh, scripts/demo.sh, .gitignore, .containerignore. Checks: podman-compose config 0, yamllint 0, markdownlint 0, bash -n 0, shellcheck step-ca-init 0 (demo.sh keeps 3 pre-existing findings). Proof: step-ca healthy; health from calc-net returns ok; leaf webui.test issued via the renewal provisioner with 24h1m validity; nginx uid 101 denied on the provisioner mount, renewal uid 10001 reads it. Commit blocked: the warden host permission denies git add and git commit; route the commit to fast-generic. Suggested message: feat(m4): add step-ca with JWK provisioner and CA trust anchor. Trailer: Role: warden.
---

author: warden
created: 2026-12-13 21:26
---
Committed as 6c3a8c6 'feat(m4): add step-ca trust anchor and TLS entry' on branch M4/task-34-authentication (7 files: .containerignore, .gitignore, config/step-ca/README.md, config/step-ca/leaf-profile.json, podman-compose.yml, scripts/demo.sh, scripts/step-ca-init.sh). All four acceptance criteria are checked.
---
<!-- COMMENTS:END -->
