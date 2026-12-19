*** Settings ***
Documentation     Counter-check of the M5 acceptance harness helpers
...               (TASK-40.1). Runs without a stack and proves that the
...               arithmetic expectation, the trace-tag parsing and the result
...               comparison reject the defects they name: a positive fixture
...               passes, the mutated fixture fails. This is the red-test
...               evidence for the parts whose system behaviour already exists
...               (docs/testing.md section 4).
Library           OperatingSystem
Library           resources/rounds.py

Suite Setup       Init Rounds    4242    100


*** Test Cases ***
Addition Expectation Is Computed Independently
    ${result}=    Expected Result    add    6    7
    Should Be Equal As Integers    ${result}    13

Subtraction Expectation Is Computed Independently
    ${result}=    Expected Result    sub    6    7
    Should Be Equal As Integers    ${result}    -1

Multiplication Expectation Is Computed Independently
    ${result}=    Expected Result    mul    6    7
    Should Be Equal As Integers    ${result}    42

Division Expectation Truncates Toward Zero
    ${result}=    Expected Result    div    7    2
    Should Be Equal As Integers    ${result}    3
    ${negative}=    Expected Result    div    -7    2
    Should Be Equal As Integers    ${negative}    -3

Division By Zero Is Rejected
    Run Keyword And Expect Error    *division by zero*
    ...    Expected Result    div    5    0

Unknown Operation Is Rejected
    Run Keyword And Expect Error    *unknown operation*
    ...    Expected Result    pow    2    3

Random Operands Are Non-Zero And Bounded
    Init Rounds    1234    100
    FOR    ${index}    IN RANGE    200
        ${operand}=    Random Operand
        Should Be True    ${operand} >= 1    operand ${operand} must not be zero or negative
        Should Be True    ${operand} <= 100    operand ${operand} exceeds the bound
    END

Random Operands Repeat With The Same Seed
    Init Rounds    99    100
    ${first}=    Random Operand
    ${second}=    Random Operand
    Init Rounds    99    100
    ${again}=    Random Operand
    ${second_again}=    Random Operand
    Should Be Equal As Integers    ${again}    ${first}
    Should Be Equal As Integers    ${second_again}    ${second}
    Init Rounds    4242    100

Valid Trace Tag In Full Html Is Parsed
    ${trace}=    Parse Trace Id From Html
    ...    <html><head><meta name="traceparent" content="00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"></head></html>
    Should Be Equal    ${trace}    4bf92f3577b34da6a3ce929d0e0e4736

Valid Trace Tag Content Is Parsed
    ${trace}=    Parse Trace Id From Html
    ...    00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01
    Should Be Equal    ${trace}    4bf92f3577b34da6a3ce929d0e0e4736

Missing Trace Tag Is Rejected
    Run Keyword And Expect Error    *no trace tag*
    ...    Parse Trace Id From Html    ${None}

Html Without Trace Tag Is Rejected
    Run Keyword And Expect Error    *malformed trace tag*
    ...    Parse Trace Id From Html    <html><head></head><body></body></html>

Malformed Trace Tag Is Rejected
    Run Keyword And Expect Error    *malformed trace tag*
    ...    Parse Trace Id From Html    not-a-traceparent

All-Zero Trace Id Is Rejected
    Run Keyword And Expect Error    *invalid trace ID*
    ...    Parse Trace Id From Html    00-00000000000000000000000000000000-00f067aa0ba902b7-01

Non-Hex Trace Id Is Rejected
    Run Keyword And Expect Error    *invalid trace ID*
    ...    Parse Trace Id From Html    00-zzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzz-00f067aa0ba902b7-01

Matching Result Passes
    Verify Displayed Result    Result: 42    42

Mismatching Result Is Rejected
    Run Keyword And Expect Error    *does not match*
    ...    Verify Displayed Result    Result: 41    42

Round Record Stores The Trace Id With The Result
    ${path}=    Set Variable    ${TEMPDIR}/m5-selfcheck-rounds.jsonl
    Reset Records    ${path}
    Record Round    ${path}    1    add    2    3    5    Result: 5
    ...    4bf92f3577b34da6a3ce929d0e0e4736
    ${content}=    Get File    ${path}
    Should Contain    ${content}    "trace_id": "4bf92f3577b34da6a3ce929d0e0e4736"
    Should Contain    ${content}    "expected": 5
    Should Contain    ${content}    "displayed": "Result: 5"
    Remove File    ${path}
