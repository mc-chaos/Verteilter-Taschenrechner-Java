---
id: TASK-34.7.9.2
title: OTLP path bound at nginx
status: Done
assignee:
  - '@smith'
created_date: '2026-12-13 16:25'
updated_date: '2026-12-14 08:47'
labels: []
dependencies:
  - TASK-34.7.8
references:
  - docs/fein-konzept-m4-anmeldung-und-token.md
modified_files:
  - services/webui/nginx.conf
parent_task_id: TASK-34.7.9
type: feature
ordinal: 132000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 2 of 3 within 34.7.9 (after 34.7.8 collector auth is in place).

Dependencies: TASK-34.7.8 (collector authenticates telemetry).

Executing role: smith.

Write area: services/webui/ only (nginx configuration for /otlp/ location).

Result: rate zone on the /otlp/ location in nginx configuration limits to 20 requests per second with burst 40 per client address; /otlp/ forwards Authorization header unchanged (kept consistent with existing proxy behaviour).

Proof: exports beyond the section 3 path rate receive HTTP 429 from nginx while a parallel calculation succeeds. S11 (path rate bound).

Verification conditions: S11 (path rate bound at nginx). Supports VC-9 end-to-end path.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The /otlp/ nginx location enforces a request rate limit of 20 requests per second with burst 40 per client address.
- [x] #2 Exports beyond the path rate receive HTTP 429 from nginx while a parallel calculation succeeds.
- [x] #3 The /otlp/ proxy forwards the Authorization header unchanged to the collector upstream.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-14 08:47
---
Implemented in services/webui/nginx.conf: limit_req_zone $binary_remote_addr zone=otlp_per_ip:10m rate=20r/s; in location /otlp/: limit_req zone=otlp_per_ip burst=40 nodelay; limit_req_status 429; explicit proxy_set_header Authorization $http_authorization (unchanged; empty value is omitted). Proof harness: real nginx.conf mounted into nginx:1.27.5-alpine on a test network with stub frontend/collector upstreams (ports 8080/4318), self-signed TLS. nginx -t: exit 0, syntax ok. Flood of 100 requests to /otlp/: 43x200, 57x429; a parallel /api/calc request returned 200 during the flood. Request with 'Authorization: Bearer smith-otlp-proof-token' reached the collector stub unchanged (logged verbatim). Containers/network of the harness were removed afterwards; no commit (host permission).
---
<!-- COMMENTS:END -->
