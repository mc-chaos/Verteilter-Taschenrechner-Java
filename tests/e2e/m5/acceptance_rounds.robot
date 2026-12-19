*** Settings ***
Documentation     Acceptance harness for the distributed calculator (TASK-40.1).
...               Four Playwright rounds against the compose stack, one per
...               basic operation (addition, subtraction, multiplication,
...               division). Each round draws random whole-number operands
...               (never zero), compares the displayed result with an
...               independently computed expectation and stores the trace ID
...               read from the initial HTML together with the round result.
...               A round without a trace tag or with a mismatching result
...               fails the harness. The records are the basis for the trace
...               assertions (TASK-40.4).
...               Entry point is nginx on ${BASE_URL} (TLS, port 8443).
Library           Browser
Library           OperatingSystem
Library           resources/rounds.py
Resource          resources/m5_variables.resource
Suite Setup       Open Acceptance Session
Suite Teardown    Close Browser
Test Setup        Start Fresh Round Page


*** Test Cases ***
Addition Round
    [Documentation]    Round 1: a + b with random non-zero operands.
    [Tags]    acceptance    add
    Run Round    add    add    1

Subtraction Round
    [Documentation]    Round 2: a - b with random non-zero operands.
    [Tags]    acceptance    sub
    Run Round    sub    sub    2

Multiplication Round
    [Documentation]    Round 3: a * b with random non-zero operands.
    [Tags]    acceptance    mul
    Run Round    mul    mul    3

Division Round
    [Documentation]    Round 4: a / b with random non-zero operands. The
    ...    operators divide as integers (BigInteger.divide), so the
    ...    expectation truncates toward zero as well.
    [Tags]    acceptance    div
    Run Round    div    div    4


*** Keywords ***
Open Acceptance Session
    New Browser    ${BROWSER}    headless=${HEADLESS}
    New Context    ignoreHTTPSErrors=True    baseURL=${BASE_URL}
    New Page
    Set Browser Timeout    ${TIMEOUT}
    Init Rounds    ${SEED}    ${MAX_OPERAND}
    Reset Records    ${RECORD_FILE}
    Require Test Credentials
    Sign In As Test User
    Use English Labels
    Wait For Elements State    id=app-main    visible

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
    Wait For Elements State    css=input[name="email"]    visible
    Fill Text    css=input[name="email"]    ${IDP_USER}
    Click    css=button[type="submit"]
    Wait For Elements State    css=input[name="password"]    visible
    Fill Text    css=input[name="password"]    ${IDP_PASSWORD}
    Click    css=button[type="submit"]
    Wait Until Keyword Succeeds    30s    1s    Session Api Status Is Ok
    Go To    ${BASE_URL}/
    Assert Signed In

Assert Signed In
    Wait For Elements State    id=app-main    visible
    Wait For Elements State    id=sign-out    visible
    Wait For Elements State    id=sign-in    hidden

Session Api Status
    ${status}=    Evaluate JavaScript    ${None}
    ...    async () => { try { return (await fetch('/api/session')).status; } catch (e) { return 0; } }
    RETURN    ${status}

Session Api Status Is Ok
    ${status}=    Session Api Status
    Should Be Equal As Integers    ${status}    200

Use English Labels
    # The result area is asserted verbatim ("Result: <n>"); a language choice
    # left in localStorage by another suite must not change the labels.
    Evaluate JavaScript    ${None}
    ...    () => localStorage.setItem('lang', 'en')
    Reload
    Wait For Elements State    id=app-main    visible

Start Fresh Round Page
    # A fresh navigation delivers the initial HTML again, so the trace tag is
    # the untouched server value and the page's round counter is back at zero:
    # the round runs under exactly the trace ID read here.
    Go To    ${BASE_URL}/
    Wait For Elements State    id=app-main    visible

Run Round
    [Arguments]    ${operation}    ${operator}    ${round_no}
    ${trace_tag}=    Read Trace Tag From Initial Html
    ${trace_id}=    Parse Trace Id From Html    ${trace_tag}
    ${a}=    Random Operand
    ${b}=    Random Operand
    ${expected}=    Expected Result    ${operation}    ${a}    ${b}
    Calculate    ${a}    ${operator}    ${b}
    ${displayed}=    Wait For Displayed Result
    Record Round    ${RECORD_FILE}    ${round_no}    ${operation}
    ...    ${a}    ${b}    ${expected}    ${displayed}    ${trace_id}
    Log    round ${round_no} ${operation}: ${a} ${operator} ${b} = ${expected} (trace ${trace_id})
    ...    console=True
    Verify Displayed Result    ${displayed}    ${expected}

Read Trace Tag From Initial Html
    # nginx injects <meta name="traceparent"> into the initial HTML only; the
    # meta element is read before any calculation, so it still holds that
    # server value.
    ${content}=    Evaluate JavaScript    ${None}
    ...    () => { const m = document.querySelector('meta[name="traceparent"]'); return m ? m.getAttribute('content') : null; }
    RETURN    ${content}

Calculate
    [Arguments]    ${a}    ${operator}    ${b}
    Fill Text    id=a    ${a}
    Select Options By    id=operator    value    ${operator}
    Fill Text    id=b    ${b}
    Click    id=calculate

Wait For Displayed Result
    Wait Until Keyword Succeeds    ${TIMEOUT}    250ms    Result Area Shows A Number
    ${text}=    Get Text    id=result-area
    RETURN    ${text}

Result Area Shows A Number
    ${text}=    Get Text    id=result-area
    Should Match Regexp    ${text}    ^(Result|Ergebnis): -?[0-9]+$
    ...    The result area must show a numeric result, got: ${text}
