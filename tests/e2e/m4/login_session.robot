*** Settings ***
Documentation     Browser login, session and logout checks over the HTTPS
...               entry point on port 8443 (TASK-34.7.10.2).
...               Covers the design checks LOGIN, LOGOUT, RELOAD,
...               AUTH-REFRESH-CC and VC-11 of
...               docs/design-per-user-history-and-test-design.md section 7.1
...               and docs/design-login-and-token-propagation.md section 12.
...               The browser context is the only place where certificate
...               verification is relaxed (ignoreHTTPSErrors); chain and expiry
...               checks stay in the dedicated certificate tests of
...               TASK-34.7.10.3 (docs/testing.md, invariant I8).
Library           Browser
Library           Process
Library           String
Library           Collections
Resource          resources/m4_variables.resource
Resource          resources/m4_assertions.resource
Suite Setup       Open Browser Session
Suite Teardown    Close Browser
Test Setup        Require Test Credentials

*** Test Cases ***
Browser Login Over Https Entry Point
    [Documentation]    LOGIN-1/LOGIN-2: sign-in starts at the WebUI, completes
    ...    with PKCE at the IdP and returns to an authenticated WebUI. The
    ...    session cookie is HttpOnly, Secure and SameSite=Lax and no token
    ...    reaches browser storage.
    [Tags]    login
    Sign In As Test User
    Assert Signed In
    ${url}=    Get Url
    Should Start With    ${url}    ${BASE_URL}
    ${cookie}=    Get Cookie    ${SESSION_COOKIE}
    Verify Session Cookie    ${cookie}
    ${storage}=    Browser Storage Dump
    Verify No Tokens In Browser Storage    ${storage}

Page Reload Preserves The Session
    [Documentation]    RELOAD-1: after a reload the session cookie alone
    ...    re-establishes the usable state; the cookie is not rotated.
    [Tags]    reload
    Sign In As Test User
    ${before}=    Get Cookie    ${SESSION_COOKIE}
    Reload
    Assert Signed In
    ${after}=    Get Cookie    ${SESSION_COOKIE}
    Should Be Equal    ${after.value}    ${before.value}
    ...    A page reload must not rotate or drop the session cookie
    ${storage}=    Browser Storage Dump
    Verify No Tokens In Browser Storage    ${storage}

Rp Initiated Logout Ends Idp And Application Session
    [Documentation]    LOGOUT-1/VC-10: logout invalidates the application
    ...    session, ends the IdP session and every protected view demands a
    ...    new sign-in.
    [Tags]    logout
    Sign In As Test User
    Click    id=sign-out
    Wait For Elements State    id=sign-in    visible
    Assert Signed Out
    ${status}=    Session Api Status
    Verify Session Ended    ${status}
    # The IdP session is gone too: sign-in shows the login form instead of
    # silently logging the browser back in.
    Click    id=sign-in
    Wait For Elements State    css=input[name="email"]    visible

State Changing Request Without Csrf Token Is Rejected
    [Documentation]    VC-11: a state-changing session request without a valid
    ...    CSRF token is rejected and does not end the session.
    [Tags]    vc-11
    Sign In As Test User
    ${status}=    Evaluate JavaScript    ${None}
    ...    async () => (await fetch('/logout', {method: 'POST', credentials: 'same-origin'})).status
    Verify Status    ${status}    403
    Reload
    Assert Signed In

Cross Site Post Does Not Ride The Session
    [Documentation]    VC-11: a cross-site POST with the real CSRF token does
    ...    not ride the SameSite=Lax session cookie; the session survives.
    [Tags]    vc-11
    Sign In As Test User
    ${token}=    Evaluate JavaScript    ${None}
    ...    async () => (await (await fetch('/api/csrf')).json()).token
    Should Not Be Empty    ${token}
    # A form POST from a foreign origin is a real cross-site request: unlike
    # fetch it needs no CORS grant, so the server sees the request and the
    # SameSite=Lax cookie decides whether it rides the session.
    Go To    data:text/html,<html><body></body></html>
    Evaluate JavaScript    ${None}
    ...    (token) => { const f = document.createElement('form'); f.method = 'post'; f.action = '${BASE_URL}/logout'; const i = document.createElement('input'); i.type = 'hidden'; i.name = '_csrf'; i.value = token; f.appendChild(i); document.body.appendChild(f); f.submit(); }
    ...    arg=${token}
    Go To    ${BASE_URL}/
    Assert Signed In

Webui Restart Preserves The Session
    [Documentation]    A WebUI/nginx restart does not touch the server-side BFF
    ...    session; a reload afterwards is still signed in.
    [Tags]    restart
    Sign In As Test User
    Restart Container    ${WEBUI_CONTAINER}
    Wait Until Keyword Succeeds    90s    2s    Entry Point Answers
    Reload
    Assert Signed In

Frontend Restart Ends The Session
    [Documentation]    The BFF session is in-memory in the frontend process; a
    ...    frontend restart ends it and a new sign-in is required.
    [Tags]    restart
    Sign In As Test User
    Restart Container    ${FRONTEND_CONTAINER}
    # nginx resolves the upstream once at startup; the restarted container
    # may get a new address, so re-resolve before polling the BFF.
    Reload Webui Upstream
    Wait Until Keyword Succeeds    120s    2s    Frontend Reports Ended Session
    Reload
    Wait For Elements State    id=sign-in    visible
    Assert Signed Out

Calculate Button Sends Csrf And Shows The Result
    [Documentation]    TASK-34.7.13 AC2: the UI calculate action is the
    ...    #calculate submit of #calc-form, not a hand-written fetch. The test
    ...    proves the button path end to end: the POST /api/calculate request
    ...    carries the CSRF header and token served by /api/csrf, the result
    ...    area renders the result and the history lists the row. The
    ...    counter-check shows the same POST without the header is rejected,
    ...    so the header assertion is not vacuous.
    [Tags]    calculate
    Sign In As Test User
    Fill Text    id=a    6
    Fill Text    id=b    7
    Select Options By    id=operator    value    mul
    ${promise}=    Promise To    Wait For Response    **/api/calculate
    Click    id=calculate
    ${response}=    Wait For    ${promise}
    Should Be Equal As Integers    ${response.status}    202
    ...    Expected 202 Accepted from the calculate POST, got ${response.status}
    ${csrf}=    Evaluate JavaScript    ${None}
    ...    async () => await (await fetch('/api/csrf')).json()
    ${header}=    Convert To Lower Case    ${csrf}[headerName]
    Dictionary Should Contain Key    ${response.request.headers}    ${header}
    ...    The UI calculate request must carry the CSRF header ${csrf}[headerName]
    ${sent}=    Get From Dictionary    ${response.request.headers}    ${header}
    Should Not Be Empty    ${sent}
    ...    The CSRF header ${csrf}[headerName] must not be empty
    Wait Until Keyword Succeeds    20s    500ms    Result Area Shows    Result: 42
    Wait Until Keyword Succeeds    10s    500ms    History Lists    42
    # Counter-check: the same POST without the CSRF header is rejected, so
    # the header assertion above would fail if the button stopped sending it.
    ${without}=    Evaluate JavaScript    ${None}
    ...    async (input) => (await fetch('/api/calculate', {method: 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify(input)})).status
    ...    arg=${{ {'a': '6', 'b': '7', 'operator': 'mul'} }}
    Verify Status    ${without}    403

Access Token Is Silently Renewed
    [Documentation]    AUTH-REFRESH-CC/VC-1: with a deliberately short
    ...    access-token lifetime the BFF renews the access token silently; the
    ...    session and the protected API keep working past the expiry.
    [Tags]    refresh
    ${lifetime}=    Evaluate    int(${ACCESS_TOKEN_LIFETIME})
    Skip If    ${lifetime} > ${SHORT_TOKEN_MAX}
    ...    AUTH-REFRESH-CC needs a short access-token lifetime (<= ${SHORT_TOKEN_MAX}s) configured on the IdP client and M4_ACCESS_TOKEN_LIFETIME
    Sign In As Test User
    ${wait}=    Evaluate    ${lifetime} + 10
    Sleep    ${wait}s
    ${session_status}=    Session Api Status
    Verify Session Preserved    ${session_status}
    ${history_status}=    History Api Status
    Verify Session Preserved    ${history_status}
    ${storage}=    Browser Storage Dump
    Verify No Tokens In Browser Storage    ${storage}

*** Keywords ***
Open Browser Session
    New Browser    ${BROWSER}    headless=${HEADLESS}
    New Context    ignoreHTTPSErrors=True    baseURL=${BASE_URL}
    New Page
    Set Browser Timeout    ${TIMEOUT}

Require Test Credentials
    Should Not Be Empty    ${IDP_PASSWORD}
    ...    IDP_TEST_PASSWORD is not set; use a synthetic user from secrets/idp/bootstrap/users.json

Sign In As Test User
    Go To    ${BASE_URL}/
    ${status}=    Session Api Status
    IF    ${status} == 200
        Assert Signed In
        RETURN
    END
    Click    id=sign-in
    ${auto}=    Run Keyword And Return Status
    ...    Wait Until Keyword Succeeds    10s    1s    Session Api Status Is Ok
    IF    ${auto}
        Go To    ${BASE_URL}/
        Assert Signed In
        RETURN
    END
    Wait For Elements State    css=input[name="email"]    visible
    Fill Text    css=input[name="email"]    ${IDP_USER}
    Click    css=button[type="submit"]
    Wait For Elements State    css=input[name="password"]    visible
    Fill Text    css=input[name="password"]    ${IDP_PASSWORD}
    Click    css=button[type="submit"]
    # The success handler redirects to the request saved before the login
    # (possibly /api/session from the status poll), so wait for the session
    # and return to the application page before asserting.
    Wait Until Keyword Succeeds    30s    1s    Session Api Status Is Ok
    Go To    ${BASE_URL}/
    Assert Signed In

Assert Signed In
    Wait For Elements State    id=app-main    visible
    Wait For Elements State    id=sign-out    visible
    Wait For Elements State    id=sign-in    hidden
    ${subject}=    Get Text    id=session-user
    Should Not Be Empty    ${subject}

Assert Signed Out
    Wait For Elements State    id=sign-in    visible
    Wait For Elements State    id=app-main    hidden
    Wait For Elements State    id=sign-out    hidden

Browser Storage Dump
    ${storage}=    Evaluate JavaScript    ${None}
    ...    () => JSON.stringify({local: {...localStorage}, session: {...sessionStorage}})
    RETURN    ${storage}

Session Api Status Is Ok
    ${url}=    Get Url
    Should Start With    ${url}    ${BASE_URL}
    ${status}=    Session Api Status
    Should Be Equal As Integers    ${status}    200

Session Api Status
    ${status}=    Evaluate JavaScript    ${None}
    ...    async () => { try { return (await fetch('/api/session')).status; } catch (e) { return 0; } }
    RETURN    ${status}

History Api Status
    ${status}=    Evaluate JavaScript    ${None}
    ...    async () => { try { return (await fetch('/api/history')).status; } catch (e) { return 0; } }
    RETURN    ${status}

Restart Container
    [Arguments]    ${container}
    ${result}=    Run Process    podman    restart    ${container}
    Should Be Equal As Integers    ${result.rc}    0
    ...    podman restart ${container} failed: ${result.stderr}

Reload Webui Upstream
    ${result}=    Run Process    podman    exec    ${WEBUI_CONTAINER}
    ...    nginx    -s    reload
    Should Be Equal As Integers    ${result.rc}    0
    ...    nginx reload failed: ${result.stderr}

Entry Point Answers
    Go To    ${BASE_URL}/

Frontend Reports Ended Session
    ${status}=    Session Api Status
    Verify Session Ended    ${status}

Result Area Shows
    [Arguments]    ${expected}
    ${text}=    Get Text    id=result-area
    Should Contain    ${text}    ${expected}

History Lists
    [Arguments]    ${expected}
    ${text}=    Get Text    id=history-table
    Should Contain    ${text}    ${expected}
