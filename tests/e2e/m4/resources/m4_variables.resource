*** Settings ***
Documentation     Configuration of the M4 browser login and session suite
...               (TASK-34.7.10.2). Everything is overridable by environment
...               variables so the suite runs against the compose stack of the
...               task without hard-coded local state.

*** Variables ***
# HTTPS entry point of the stack (nginx, ADR-011). Not the M1 port 8080.
${BASE_URL}                %{M4_BASE_URL=https://localhost:8443}
${BROWSER}                 %{M4_BROWSER=chromium}
${HEADLESS}                %{M4_HEADLESS=True}
${TIMEOUT}                 %{M4_TIMEOUT=20s}

# Synthetic IdP user from secrets/idp/bootstrap/users.json (unversioned).
# The password is never stored in the repository; pass it in the environment.
${IDP_USER}                %{IDP_TEST_USER=user1@example.com}
${IDP_PASSWORD}            %{IDP_TEST_PASSWORD=}

# Spring's default server-side session cookie (application.yml sets no name).
${SESSION_COOKIE}          JSESSIONID

# Containers of the task stack, restarted by the session-lifecycle cases.
${FRONTEND_CONTAINER}      %{M4_FRONTEND_CONTAINER=task-34-authentication_frontend_1}
${WEBUI_CONTAINER}         %{M4_WEBUI_CONTAINER=task-34-authentication_webui_1}

# AUTH-REFRESH-CC needs a deliberately short access-token lifetime
# (docs/design-login-and-token-propagation.md VC-1). The IdP client
# "frontend" must be configured to this lifetime; the value here is only what
# the test waits for.
${ACCESS_TOKEN_LIFETIME}   %{M4_ACCESS_TOKEN_LIFETIME=3600}
${SHORT_TOKEN_MAX}         ${120}
