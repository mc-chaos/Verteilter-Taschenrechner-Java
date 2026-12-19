"""Browser-free helpers for the M5 acceptance harness (TASK-40.1).

Everything here is plain Python with no Browser/Playwright dependency, so the
counter-check suite (assertion_selfcheck.robot) can prove the arithmetic, the
trace-tag parsing and the result comparison reject the defects they name
without a running stack (docs/testing.md section 4).

The harness itself (acceptance_rounds.robot) drives the WebUI with the Robot
Browser library and calls these keywords for the parts that must be
independent of the application.
"""

import json
import os
import random
import re

# The trace tag nginx injects into the initial HTML:
#   <meta name="traceparent" content="00-<trace id>-<span id>-<flags>">
_META = re.compile(
    r'<meta\s+name="traceparent"\s+content="([^"]*)"', re.IGNORECASE
)
# W3C trace ID: 32 lowercase hex digits, not all zero.
_TRACE_ID = re.compile(r"^[0-9a-f]{32}$")
_ALL_ZERO_TRACE_ID = "0" * 32


def _truncating_division(a, b):
    """Integer division that truncates toward zero, like BigInteger.divide."""
    if b == 0:
        raise ZeroDivisionError("division by zero")
    quotient = abs(a) // abs(b)
    if (a < 0) != (b < 0):
        quotient = -quotient
    return quotient


# --- random operands --------------------------------------------------------

_rng = random.Random()
_max_operand = 100


def init_rounds(seed="", max_operand=100):
    """Seeds the operand generator.

    An empty seed draws fresh random operands on every run; a numeric seed
    reproduces a run exactly (the harness prints the drawn operands anyway).
    """
    global _rng, _max_operand
    text = str(seed).strip()
    # Non-cryptographic on purpose: a seeded Mersenne Twister reproduces
    # test operands exactly; it never generates secrets.
    _rng = random.Random(int(text) if text else None)  # devskim: ignore DS148264
    _max_operand = int(max_operand)
    if _max_operand < 1:
        raise ValueError("max_operand must be at least 1")


def random_operand():
    """A whole number in [1, max_operand]: never zero, never negative."""
    return _rng.randint(1, _max_operand)


# --- independent expectation ------------------------------------------------

def expected_result(operation, a, b):
    """Computes the expected result from the operands, not from the app."""
    a, b = int(a), int(b)
    if operation == "add":
        return a + b
    if operation == "sub":
        return a - b
    if operation == "mul":
        return a * b
    if operation == "div":
        return _truncating_division(a, b)
    raise ValueError(f"unknown operation: {operation}")


# --- trace tag --------------------------------------------------------------

def parse_trace_id_from_html(text):
    """Extracts and validates the trace ID from the initial HTML trace tag.

    Accepts either the full HTML document or the raw meta content
    (``00-<trace id>-<span id>-<flags>``). Fails when the tag is missing,
    malformed or carries an invalid (all-zero / non-hex) trace ID.
    """
    if text is None:
        raise AssertionError(
            "no trace tag found: the initial HTML has no "
            '<meta name="traceparent"> content'
        )
    value = str(text)
    match = _META.search(value)
    if match:
        value = match.group(1)
    parts = value.split("-")
    if len(parts) != 4:
        raise AssertionError(
            f"malformed trace tag {value!r}: expected "
            "00-<trace id>-<span id>-<flags>"
        )
    trace_id = parts[1]
    if not _TRACE_ID.match(trace_id) or trace_id == _ALL_ZERO_TRACE_ID:
        raise AssertionError(
            f"invalid trace ID {trace_id!r}: expected 32 lowercase hex digits, "
            "not all zero"
        )
    return trace_id


# --- round record -----------------------------------------------------------

def reset_records(path):
    """Creates or truncates the JSON-lines record file of the rounds."""
    directory = os.path.dirname(str(path))
    if directory:
        os.makedirs(directory, exist_ok=True)
    open(path, "w", encoding="utf-8").close()


def record_round(path, round_no, operation, a, b, expected, displayed, trace_id):
    """Stores one round's operands, result and trace ID as a JSON line."""
    record = {
        "round": int(round_no),
        "operation": str(operation),
        "a": int(a),
        "b": int(b),
        "expected": int(expected),
        "displayed": str(displayed),
        "trace_id": str(trace_id),
    }
    with open(path, "a", encoding="utf-8") as handle:
        handle.write(json.dumps(record, sort_keys=True) + "\n")
    return record


# --- result comparison ------------------------------------------------------

def verify_displayed_result(displayed, expected):
    """The result area must show exactly the independently computed result."""
    text = str(displayed).strip()
    wanted = f"Result: {int(expected)}"
    if text != wanted:
        raise AssertionError(
            f"displayed result {text!r} does not match the independently "
            f"computed expectation {wanted!r}"
        )
