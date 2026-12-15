*** Settings ***
Documentation     Assertions of the M4 browser login and session suite.
...               Kept free of Browser keywords so that assertion_selfcheck.robot
...               can prove each assertion detects its intended defect without a
...               running stack (counter-check, docs/testing.md section 4).

*** Keywords ***
Verify Session Cookie
    [Documentation]    LOGIN-2 / VC-11: the session cookie is HttpOnly, Secure,
    ...    SameSite=Lax and its value is opaque (no JWT, no token).
    [Arguments]    ${cookie}
    Should Be True    ${cookie.httpOnly}    Session cookie must be HttpOnly
    Should Be True    ${cookie.secure}    Session cookie must be Secure
    Should Be Equal    ${cookie.sameSite}    Lax    Session cookie must be SameSite=Lax
    Should Not Match Regexp    ${cookie.value}
    ...    [A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+

Verify No Tokens In Browser Storage
    [Documentation]    LOGIN-2 / RELOAD-1: no access, refresh or id token and no
    ...    JWT-shaped value in localStorage or sessionStorage.
    [Arguments]    ${storage}
    Should Not Match Regexp    ${storage}
    ...    (?i)(access_token|refresh_token|id_token|bearer|eyJ)

Verify Status
    [Documentation]    Compares an HTTP status with its expectation and names both.
    [Arguments]    ${actual}    ${expected}
    Should Be Equal As Integers    ${actual}    ${expected}
    ...    Expected HTTP ${expected}, got ${actual}

Verify Session Preserved
    [Documentation]    The BFF session is still usable (200).
    [Arguments]    ${status}
    Verify Status    ${status}    200

Verify Session Ended
    [Documentation]    The BFF session is gone and a protected view needs a new sign-in (401).
    [Arguments]    ${status}
    Verify Status    ${status}    401
