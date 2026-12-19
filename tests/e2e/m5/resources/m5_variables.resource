*** Settings ***
Documentation     Configuration of the M5 acceptance harness (TASK-40.1).
...               Everything is overridable by environment variables so the
...               harness runs against the compose stack without hard-coded
...               local state. The public entry point is nginx on 8443
...               (ADR-011), served over TLS.

*** Variables ***
# HTTPS entry point of the compose stack (nginx, ADR-011). Only webui
# publishes a port; every other service stays on calc-net.
${BASE_URL}         %{M5_BASE_URL=https://localhost:8443}
${BROWSER}          %{M5_BROWSER=chromium}
${HEADLESS}         %{M5_HEADLESS=True}
${TIMEOUT}          %{M5_TIMEOUT=20s}

# Synthetic IdP user from secrets/idp/bootstrap/users.json (unversioned).
# The password is never stored in the repository; pass it in the environment.
${IDP_USER}         %{IDP_TEST_USER=user1@example.com}
${IDP_PASSWORD}     %{IDP_TEST_PASSWORD=}

# Operand draw: whole numbers in [1, MAX_OPERAND], never zero. An empty seed
# draws fresh operands; a numeric seed reproduces a run exactly.
${SEED}             %{M5_SEED=}
${MAX_OPERAND}      %{M5_MAX_OPERAND=100}

# Where the per-round records (operands, displayed result, trace ID) land.
${RESULT_DIR}       %{M5_RESULT_DIR=tmp/m5-acceptance}
${RECORD_FILE}      ${RESULT_DIR}/rounds.jsonl
