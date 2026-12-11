*** Settings ***
Documentation     End-to-end tests for the distributed calculator walking skeleton.
...               Entry point is nginx on ${URL}; the page is plain HTML/vanilla JS.
Library           Browser
Resource          resources/variables.resource
Suite Setup       Open Calculator
Suite Teardown    Close Browser
Test Setup        Go To    ${URL}


*** Test Cases ***
Multiplication Shows Result And Enters History
    [Documentation]    6 * 7 = 42, shown in the result area and listed in history.
    [Tags]    smoke    happy-path
    Calculate    6    mul    7
    Wait For Result    Result: 42
    Wait For History    42

Division By Zero Shows Error And No Result
    [Documentation]    5 / 0 must report an error, never a numeric result.
    [Tags]    smoke    error
    Calculate    5    div    0
    Wait For Error
    Result Area Should Not Contain    Result:

Invalid Operand Shows Error
    [Documentation]    A non-numeric operand must be rejected with an error message.
    [Tags]    smoke    error
    Calculate    abc    mul    7
    Wait For Error

Language Toggle Changes Labels And Persists Across Reload
    [Documentation]    Switching to German updates labels; the choice survives a reload
    ...                because it is stored in localStorage.
    [Tags]    smoke    i18n
    Title Should Be    ${TITLE_EN}
    ${german}=    Get Element By Role    button    name=DE
    Click    ${german}
    Wait Until Keyword Succeeds    ${TIMEOUT}    250ms    Title Should Be    ${TITLE_DE}
    Reload
    Wait Until Keyword Succeeds    ${TIMEOUT}    250ms    Title Should Be    ${TITLE_DE}
    ${stored}=    Evaluate JavaScript    ${None}    window.localStorage.getItem('lang')
    Should Be Equal    ${stored}    de


*** Keywords ***
Open Calculator
    New Browser    ${BROWSER}    headless=${HEADLESS}
    New Page    ${URL}
    Set Browser Timeout    ${TIMEOUT}

Calculate
    [Arguments]    ${a}    ${operator}    ${b}
    Fill Text    ${OPERAND_A}    ${a}
    Select Options By    ${OPERATOR}    value    ${operator}
    Fill Text    ${OPERAND_B}    ${b}
    ${button}=    Get Element By Role    button    name=${CALCULATE_EN}
    Click    ${button}

Title Should Be
    [Arguments]    ${expected}
    ${title}=    Get Text    h1
    Should Be Equal    ${title}    ${expected}

Result Area Should Contain
    [Arguments]    ${expected}
    ${text}=    Get Text    ${RESULT_AREA}
    Should Contain    ${text}    ${expected}

Result Area Should Not Contain
    [Arguments]    ${unexpected}
    ${text}=    Get Text    ${RESULT_AREA}
    Should Not Contain    ${text}    ${unexpected}

Wait For Result
    [Arguments]    ${expected}
    Wait Until Keyword Succeeds    ${TIMEOUT}    250ms    Result Area Should Contain    ${expected}

Wait For Error
    Wait Until Keyword Succeeds    ${TIMEOUT}    250ms    Result Area Should Contain    Error

History Should Contain
    [Arguments]    ${expected}
    ${text}=    Get Text    ${HISTORY_BODY}
    Should Contain    ${text}    ${expected}

Wait For History
    [Arguments]    ${expected}
    Wait Until Keyword Succeeds    ${TIMEOUT}    500ms    History Should Contain    ${expected}
