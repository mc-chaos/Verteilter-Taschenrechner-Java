#!/usr/bin/env python3
"""Healthcheck of the idp-bootstrap-gate compose service.

Succeeds only when the idp-bootstrap job left its readiness marker. The gate
exists because the pinned podman-compose waits for a dependency to complete
but does not honour ``service_completed_successfully``: it starts dependents
even after a failed one-shot job. A gate that becomes healthy only on success
keeps the fail-closed property with ``condition: service_healthy``.
"""

import sys
from pathlib import Path

MARKER = "marker=idp-bootstrap"
READY_FILE = Path("/run/bootstrap/idp-bootstrap.ok")

try:
    content = READY_FILE.read_text(encoding="utf-8")
except OSError:
    sys.exit(1)

sys.exit(0 if MARKER in content and "bootstrap.result=ok" in content else 1)
