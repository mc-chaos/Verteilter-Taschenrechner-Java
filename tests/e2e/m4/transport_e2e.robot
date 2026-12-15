*** Settings ***
Documentation     Full-stack transport proof for TASK-34.7.10.4:
...               PARALLEL-ISO-1 over the real SOAP/JMS path, the division
...               guard and the SOAP-hop token exchange against the running
...               compose stack.
...               Three principals sign in through the HTTPS entry point, are
...               released together and prove owner-only delivery, the uniform
...               foreign 404 and owner attribution. The exchange is proven by
...               the IdP issuing a token-exchange grant for a calculation.
...               Passwords are never stored here; pass them in the
...               environment (synthetic users from
...               secrets/idp/bootstrap/users.json).
Library           Browser
Library           Process
Resource          resources/m4_variables.resource
Suite Setup       Open Transport Session
Suite Teardown    Close Browser

*** Variables ***
${USER1}           %{M4_USER1=user1@example.com}
${USER1_PASSWORD}  %{M4_USER1_PASSWORD=}
${USER2}           %{M4_USER2=user2@example.com}
${USER2_PASSWORD}  %{M4_USER2_PASSWORD=}
${ADMIN_USER}      %{M4_ADMIN_USER=admin@example.com}
${ADMIN_PASSWORD}  %{M4_ADMIN_PASSWORD=}
${IDP_CONTAINER}   %{M4_IDP_CONTAINER=task-34-authentication_idp_1}
${RESULT_TIMEOUT}  %{M4_RESULT_TIMEOUT=20s}

*** Test Cases ***
Parallel Round Keeps Principals Isolated
    [Documentation]    PARALLEL-ISO-1: user1, user2 and admin are released
    ...    together; each receives exactly its own result under its own
    ...    correlation id, a foreign read is the uniform 404 and the listings
    ...    stay attributed to their owners.
    [Tags]    parallel
    Switch Context    ${CTX1}
    Start Calculation    6    mul    7
    Switch Context    ${CTX2}
    Start Calculation    8    add    9
    Switch Context    ${CTX3}
    Start Calculation    20    div    4

    Switch Context    ${CTX1}
    ${accepted1}=    Await Calculation
    Assert Accepted    ${accepted1}
    ${id1}=    Correlation Id    ${accepted1}
    Switch Context    ${CTX2}
    ${accepted2}=    Await Calculation
    Assert Accepted    ${accepted2}
    ${id2}=    Correlation Id    ${accepted2}
    Switch Context    ${CTX3}
    ${accepted3}=    Await Calculation
    Assert Accepted    ${accepted3}
    ${id3}=    Correlation Id    ${accepted3}

    Log    ids=${id1} ${id2} ${id3}
    Switch Context    ${CTX1}
    ${own1}=    Wait For Result    ${id1}
    Verify Result    ${own1}    42
    Switch Context    ${CTX2}
    ${own2}=    Wait For Result    ${id2}
    Verify Result    ${own2}    17
    Switch Context    ${CTX3}
    ${own3}=    Wait For Result    ${id3}
    Verify Result    ${own3}    5

    # Uniform 404 for a regular user's foreign read, identical to an unknown id.
    Switch Context    ${CTX2}
    ${unknown2}=    Read Result    no-such-correlation-id
    ${foreign1}=    Read Result    ${id1}
    Verify Uniform NotFound    ${foreign1}    ${unknown2}    ${id1}
    Switch Context    ${CTX1}
    ${unknown1}=    Read Result    no-such-correlation-id
    ${foreign2}=    Read Result    ${id2}
    Verify Uniform NotFound    ${foreign2}    ${unknown1}    ${id2}

    # The admin is privileged: a foreign read is allowed and returns the row.
    Switch Context    ${CTX3}
    ${admin1}=    Read Result    ${id1}
    Verify Result    ${admin1}    42
    ${admin2}=    Read Result    ${id2}
    Verify Result    ${admin2}    17

    # Listings: each regular user sees only its own owner, admin the union.
    Switch Context    ${CTX1}
    ${owners1}=    Listing Owners
    Verify Owner    ${owners1}    ${SUB1}
    Switch Context    ${CTX2}
    ${owners2}=    Listing Owners
    Verify Owner    ${owners2}    ${SUB2}
    Switch Context    ${CTX3}
    ${owners3}=    Listing Owners
    ${roles3}=    Session Roles
    Log    owners1=${owners1} owners2=${owners2} owners3=${owners3} admin_roles=${roles3}
    Should Contain    ${owners3}    ${SUB1}
    Should Contain    ${owners3}    ${SUB2}
    Should Contain    ${owners3}    ${SUB3}

Division By Zero Is Refused Without A Stored Row
    [Documentation]    The guard path: division by zero is rejected and no
    ...    correlation id is handed out. The frontend rejects a zero operand
    ...    before the SOAP hop, so the backend guard stays unreachable through
    ...    the public API by design.
    [Tags]    guard
    Switch Context    ${CTX1}
    ${response}=    Calculate    6    div    0
    Should Be Equal As Integers    ${response['status']}    400
    ...    Expected the division guard to refuse, got ${response}
    Should Contain    ${response['body']}    INVALID_OPERAND
    Should Not Contain    ${response['body']}    correlationId

Soap Hop Exchanges The User Token Into A Backend Token
    [Documentation]    VC-4: a calculation through the stack makes the IdP
    ...    issue a token-exchange grant for the frontend client, and the
    ...    backend accepts the exchanged token by answering the calculation.
    ...    A request without a session and a forged bearer token are both
    ...    rejected with 401: there is no anonymous fallback.
    [Tags]    soap-hop
    ${before}=    Count Token Exchanges
    Switch Context    ${CTX1}
    ${response}=    Calculate    2    mul    3
    Assert Accepted    ${response}
    ${id}=    Correlation Id    ${response}
    ${result}=    Wait For Result    ${id}
    Verify Result    ${result}    6
    ${after}=    Count Token Exchanges
    Should Be True    ${after} > ${before}
    ...    No token-exchange grant was issued (before=${before} after=${after})

    # No fallback: a fresh context has no session; a forged bearer token is
    # rejected as well.
    ${anonymous}=    New Context    ignoreHTTPSErrors=True    baseURL=${BASE_URL}
    New Page
    Go To    ${BASE_URL}/
    ${missing}=    Calculate    2    mul    3
    Should Be Equal As Integers    ${missing['status']}    401
    ...    A request without a session must be rejected, got ${missing}
    ${forged}=    Calculate With Bearer    forged-token
    Should Be Equal As Integers    ${forged['status']}    401
    ...    A forged bearer token must be rejected, got ${forged}
    Switch Context    ${anonymous}
    Close Context
    Switch Context    ${CTX1}

*** Keywords ***
Open Transport Session
    Should Not Be Empty    ${USER1_PASSWORD}    M4_USER1_PASSWORD is not set
    Should Not Be Empty    ${USER2_PASSWORD}    M4_USER2_PASSWORD is not set
    Should Not Be Empty    ${ADMIN_PASSWORD}    M4_ADMIN_PASSWORD is not set
    New Browser    ${BROWSER}    headless=${HEADLESS}
    ${CTX1}=    New Context    ignoreHTTPSErrors=True    baseURL=${BASE_URL}
    New Page
    Set Browser Timeout    ${TIMEOUT}
    Sign In    ${USER1}    ${USER1_PASSWORD}
    ${SUB1}=    Session Subject
    ${CTX2}=    New Context    ignoreHTTPSErrors=True    baseURL=${BASE_URL}
    New Page
    Sign In    ${USER2}    ${USER2_PASSWORD}
    ${SUB2}=    Session Subject
    ${CTX3}=    New Context    ignoreHTTPSErrors=True    baseURL=${BASE_URL}
    New Page
    Sign In    ${ADMIN_USER}    ${ADMIN_PASSWORD}
    ${SUB3}=    Session Subject
    Set Suite Variable    ${CTX1}
    Set Suite Variable    ${CTX2}
    Set Suite Variable    ${CTX3}
    Set Suite Variable    ${SUB1}
    Set Suite Variable    ${SUB2}
    Set Suite Variable    ${SUB3}
    Log    SUB1=${SUB1} SUB2=${SUB2} SUB3=${SUB3}
    Switch Context    ${CTX1}

Sign In
    [Arguments]    ${email}    ${password}
    Go To    ${BASE_URL}/
    Click    id=sign-in
    Wait For Elements State    css=input[name="email"]    visible
    Fill Text    css=input[name="email"]    ${email}
    Click    css=button[type="submit"]
    Wait For Elements State    css=input[name="password"]    visible
    Fill Text    css=input[name="password"]    ${password}
    Click    css=button[type="submit"]
    Wait Until Keyword Succeeds    30s    1s    Session Is Usable
    Go To    ${BASE_URL}/
    Wait For Elements State    id=app-main    visible

Session Is Usable
    ${status}=    Evaluate JavaScript    ${None}
    ...    async () => (await fetch('/api/session')).status
    Should Be Equal As Integers    ${status}    200

Session Subject
    ${subject}=    Evaluate JavaScript    ${None}
    ...    async () => (await (await fetch('/api/session')).json()).subject
    RETURN    ${subject}

Session Roles
    ${roles}=    Evaluate JavaScript    ${None}
    ...    async () => JSON.stringify((await (await fetch('/api/session')).json()).roles)
    RETURN    ${roles}

Start Calculation
    [Arguments]    ${a}    ${operator}    ${b}
    Evaluate JavaScript    ${None}
    ...    (input) => { window.__calc = (async () => { const csrf = await (await fetch('/api/csrf')).json(); const r = await fetch('/api/calculate', {method: 'POST', headers: {'Content-Type': 'application/json', [csrf.headerName]: csrf.token}, body: JSON.stringify(input)}); return {status: r.status, body: await r.text()}; })(); return 'started'; }
    ...    arg=${{ {'a': '${a}', 'b': '${b}', 'operator': '${operator}'} }}

Await Calculation
    ${response}=    Evaluate JavaScript    ${None}
    ...    async () => await window.__calc
    RETURN    ${response}

Calculate
    [Arguments]    ${a}    ${operator}    ${b}
    ${response}=    Evaluate JavaScript    ${None}
    ...    async (input) => { const csrf = await (await fetch('/api/csrf')).json(); const r = await fetch('/api/calculate', {method: 'POST', headers: {'Content-Type': 'application/json', [csrf.headerName]: csrf.token}, body: JSON.stringify(input)}); return {status: r.status, body: await r.text()}; }
    ...    arg=${{ {'a': '${a}', 'b': '${b}', 'operator': '${operator}'} }}
    RETURN    ${response}

Calculate With Bearer
    [Arguments]    ${token}
    ${response}=    Evaluate JavaScript    ${None}
    ...    async (token) => { const r = await fetch('/api/calculate', {method: 'POST', headers: {'Content-Type': 'application/json', 'Authorization': 'Bearer ' + token}, body: JSON.stringify({a: '2', b: '3', operator: 'mul'})}); return {status: r.status, body: await r.text()}; }
    ...    arg=${token}
    RETURN    ${response}

Correlation Id
    [Arguments]    ${response}
    ${id}=    Evaluate    json.loads($response['body'])['correlationId']    modules=json
    RETURN    ${id}

Read Result
    [Arguments]    ${correlation}
    ${response}=    Evaluate JavaScript    ${None}
    ...    async (id) => { const r = await fetch('/api/results/' + encodeURIComponent(id)); return {status: r.status, body: await r.text()}; }
    ...    arg=${correlation}
    RETURN    ${response}

Wait For Result
    [Arguments]    ${correlation}
    ${response}=    Wait Until Keyword Succeeds    ${RESULT_TIMEOUT}    500ms    Read Settled Result    ${correlation}
    RETURN    ${response}

Read Settled Result
    [Arguments]    ${correlation}
    ${response}=    Read Result    ${correlation}
    Should Be Equal As Integers    ${response['status']}    200    ${response}
    Should Contain    ${response['body']}    "status":"done"    ${response}
    RETURN    ${response}

Listing Owners
    ${owners}=    Evaluate JavaScript    ${None}
    ...    async () => JSON.stringify((await (await fetch(
    ...    '/api/history')).json()).map(
    ...    function (entry) { return entry.owner; }))
    RETURN    ${owners}

Count Token Exchanges
    ${result}=    Run Process    podman    logs    ${IDP_CONTAINER}
    Should Be Equal As Integers    ${result.rc}    0    podman logs failed: ${result.stderr}
    ${count}=    Evaluate    $result.stdout.count('token-exchange')
    RETURN    ${count}

Assert Accepted
    [Arguments]    ${response}
    Should Be Equal As Integers    ${response['status']}    202    ${response}

Verify Result
    [Arguments]    ${response}    ${expected}
    Should Be Equal As Integers    ${response['status']}    200    ${response}
    # SPECS.md: result is a string (or null). Compare the displayed value,
    # not the JSON type.
    ${body}=    Evaluate    json.loads($response['body'])    modules=json
    Should Be Equal As Strings    ${body['result']}    ${expected}    ${response}

Verify Uniform NotFound
    [Arguments]    ${actual}    ${unknown}    ${correlation}
    Should Be Equal As Integers    ${actual['status']}    404
    ...    Foreign read of ${correlation} must be 404, got ${actual}
    Should Be Equal    ${actual['body']}    ${unknown['body']}
    ...    The foreign read of ${correlation} must be indistinguishable from an unknown id

Verify Owner
    [Arguments]    ${owners}    ${expected}
    ${decoded}=    Evaluate    json.loads($owners)    modules=json
    FOR    ${owner}    IN    @{decoded}
        Should Be Equal    ${owner}    ${expected}
    END
