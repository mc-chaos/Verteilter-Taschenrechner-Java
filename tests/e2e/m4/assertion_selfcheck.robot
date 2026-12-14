*** Settings ***
Documentation     Counter-check of the M4 browser assertions (TASK-34.7.10.2).
...               Runs without a stack and proves that every assertion rejects
...               the defect it names: a positive fixture passes, the mutated
...               fixture fails. This is the red-test evidence for assertions
...               whose system behaviour is already implemented
...               (docs/testing.md section 4).
Resource          resources/m4_assertions.resource
Library           Collections

*** Test Cases ***
Valid Session Cookie Passes
    &{cookie}=    Create Dictionary
    ...    name=JSESSIONID    value=8a1f    httpOnly=${True}    secure=${True}    sameSite=Lax
    Verify Session Cookie    ${cookie}

Cookie Without HttpOnly Is Rejected
    &{cookie}=    Create Dictionary
    ...    name=JSESSIONID    value=8a1f    httpOnly=${False}    secure=${True}    sameSite=Lax
    Run Keyword And Expect Error    *HttpOnly*    Verify Session Cookie    ${cookie}

Cookie Without Secure Is Rejected
    &{cookie}=    Create Dictionary
    ...    name=JSESSIONID    value=8a1f    httpOnly=${True}    secure=${False}    sameSite=Lax
    Run Keyword And Expect Error    *Secure*    Verify Session Cookie    ${cookie}

Cookie With SameSite None Is Rejected
    &{cookie}=    Create Dictionary
    ...    name=JSESSIONID    value=8a1f    httpOnly=${True}    secure=${True}    sameSite=None
    Run Keyword And Expect Error    *SameSite*    Verify Session Cookie    ${cookie}

Cookie Carrying A Jwt Is Rejected
    &{cookie}=    Create Dictionary
    ...    name=JSESSIONID    value=eyJhbGciOiJub25lIn0.eyJzdWIiOiJ1c2VyMSJ9.c2ln
    ...    httpOnly=${True}    secure=${True}    sameSite=Lax
    Run Keyword And Expect Error    *    Verify Session Cookie    ${cookie}

Empty Browser Storage Passes
    Verify No Tokens In Browser Storage    {"local":{},"session":{}}

Browser Storage With Access Token Is Rejected
    Run Keyword And Expect Error    *
    ...    Verify No Tokens In Browser Storage    {"local":{},"session":{"access_token":"x"}}

Browser Storage With Refresh Token Is Rejected
    Run Keyword And Expect Error    *
    ...    Verify No Tokens In Browser Storage    {"local":{"refresh_token":"x"},"session":{}}

Matching Status Passes
    Verify Status    401    401

Status Mismatch Is Rejected
    Run Keyword And Expect Error    *Expected HTTP 401, got 200*
    ...    Verify Status    200    401

Session Ended Assertion Rejects An Active Session
    Run Keyword And Expect Error    *
    ...    Verify Session Ended    200

Session Preserved Assertion Rejects An Ended Session
    Run Keyword And Expect Error    *
    ...    Verify Session Preserved    401
