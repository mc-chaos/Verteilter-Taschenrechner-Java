---
id: TASK-34.7.2
title: >-
  nginx terminates TLS on port 8443 with step-ca certificates and reloads after
  renewal
status: Done
assignee:
  - '@smith'
created_date: '2026-12-12 21:09'
updated_date: '2026-12-13 20:45'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.7
type: feature
ordinal: 54000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Scope: configure `services/webui/nginx.conf` to terminate TLS on port 8443 with the step-ca leaf certificate and CA chain; run the renewal daemon `step ca renew --daemon --exec "nginx -s reload"` inside the WebUI container; remove the plain HTTP listener once port 8443 is the only entry point.

Out of scope: the step-ca container and its secret mounts (TASK-34.7.1); the IdP location block (TASK-34.7.4); documentation and tests.

Order: 2nd in the M4 chain (after 34.7.1 trust anchor).

Dependencies: TASK-34.7.1 (step-ca container and CA/leaf material available).

Executing role: smith.

Write area: services/webui/ (nginx config and WebUI container wiring; no Java code).

Provisioner-key mount contract (interface with TASK-34.7.1, invariant I7): the source is an unversioned operator file under invariant I7 (created by TASK-34.7.1). It is mounted read-only into the webui container at /run/secrets/stepca-provisioner.key with mode 0400 and owned by a dedicated renewal-daemon UID distinct from nginx UIDs; only the renewal daemon process uses this key and no other process may read or use it. Renewal and the triggered nginx reload must continue to function.

Proof: AC1-AC4. A renewed certificate is served after reload without container restart (AC2) proving the renewal daemon + reload path; plain HTTP listener removed (AC3). Verification criterion/fallback for renewal daemon with reload per D1/ADR-011. Evidence: curl/openssl inspection and reload demonstration recorded in the task.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 nginx serves the WebUI over HTTPS on port 8443 with the step-ca leaf certificate and CA chain.
- [x] #2 A renewed certificate is served after the reload without a container restart (renewal and triggered nginx reload function).
- [x] #3 The plain HTTP listener is removed from the webui/nginx configuration; no certificate verification is disabled.
- [x] #4 The renewal daemon uses only the read-only provisioner key mount at /run/secrets/stepca-provisioner.key with mode 0400 owned by a dedicated renewal-daemon UID distinct from nginx UIDs; proof shows the nginx user cannot read the key while renewal and nginx reload still function.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 22:28
---
Routed from the Devil gate and the Review gate of story 34.4 on 2026-12-12: D1 and review findings 34.4-R1 and 34.4-R4. The step-ca core was never spiked; this task needs a verification criterion and a fallback for the JWK provisioner and for the renewal daemon with reload. The storage of the provisioner key and of the CA password follows invariant I7. Pin the step-ca and nginx image versions. Evidence: ADR-011:25-49.
---

author: smith
created: 2026-12-13 20:35
---
Implementation complete in worktree M4/task-34-authentication (services/webui/): nginx terminates TLS on 8443 with the step-ca leaf+chain, no plain listener; renewal runs as UID 10001 with the read-only provisioner key; nginx reloads via a reload request consumed by a root supervisor, no container restart.

Proof (podman, step-ca 0.28.1, nginx 1.27.5-alpine):
- nginx -t: exit 0.
- curl --cacert root_ca.crt https://localhost:8443/: HTTP 200, ssl_verify_result 0; openssl s_client: subject CN=webui, issuer Dev CA Intermediate CA, TLSv1.3, verify 0.
- netstat -ltn: only 0.0.0.0:8443; nginx.conf has only 'listen 8443 ssl'.
- key mount: mode 400 owner 10001; nginx user read: exit 1 (Permission denied); renewal user read: exit 0.
- renewal+reload: forced 'step ca renew' as UID 10001, served serial changed AA798CC4... -> F1E25C17..., container StartedAt unchanged and status running.

Blocked: this session's host permissions deny 'git add' and 'git commit', so no commit hash exists yet. Changed files: services/webui/nginx.conf, services/webui/Containerfile, services/webui/entrypoint.sh.
---

author: smith
created: 2026-12-13 20:45
---
Committed as 6ad3a4d 'feat(m4): terminate TLS in the webui nginx' on branch M4/task-34-authentication. Previous comment's commit blocker is resolved.
---
<!-- COMMENTS:END -->
