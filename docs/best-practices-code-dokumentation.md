# Best practices for source-code documentation (code-level docs)

Documentation directly at the code (docstrings, JavaDoc, rustdoc, pdoc, JSDoc)
serves primarily as an **API reference and developer guide directly in the
IDE**. It forms the bridge between the raw source text and a knowledgeable
third party who needs to call or maintain classes, functions or modules.

While tools such as `rustdoc` or `Sphinx` generate static websites from it, the
developer usually reads this documentation directly via **mouse-over
(IntelliSense)** while programming.

---

## 1. The key questions at code level

A method `calculateDiscount(user, cart)` reveals only types from its signature,
but not the business rules. Code documentation must answer:

* **"What must be true beforehand for this to work?"** (Preconditions: for
  example, *"`cart` must not be empty and must already contain validated
  prices."*)
* **"What does this method change behind the scenes?"** (Side effects: for
  example, *"Writes an audit log entry and clears the cache."*)
* **"How do I react to errors?"** (Exceptions and error types: not only *which*
  exception is thrown, but *when* and *how* the caller should handle it.)
* **"Is this thread-safe, idempotent or expensive?"** (Runtime behavior: for
  example, *"Makes an external HTTP call — do not call in loops!"* or *"Not
  thread-safe."*)
* **"Why is this strange code here?"** (Inline comments for maintenance: for
  example, *"Workaround for bug #412 in the payment API; can be removed once v2
  is live."*)

---

## 2. Best practices for usage (public API and interfaces)

For a third party who calls your classes and methods from another application
(black-box view):

* **The contract instead of implementation details:** describe *what* the
  method guarantees, not *how* it calculates it internally. If you switch
  internally from an `ArrayList` to a `HashSet`, the documentation must not
  become outdated.
* **Executable code examples (`@example`, doctests, JavaDoc examples):** short
  usage examples are especially valuable in `rustdoc` or Python
  (`doctest`/`Sphinx`); in JavaDoc use `{@code ...}` or a `{@snippet ...}`
  block. They show immediately how objects are initialized and chained — and in
  some build setups they are even tested automatically for correctness.
* **Clear limits on parameters and return values:** document units (seconds
  versus milliseconds), allowed value ranges (for example `0.0` to `1.0`) and
  the behavior for `null` (is `null` returned or an exception thrown?). In
  JavaDoc
  document parameters with `@param`, return values with `@return` and thrown
  exceptions with `@throws`; for example the calculation method
  `calculate(String a, String b, String operator)` documents the operand
  limit and the division-by-zero case in these tags.
* **Module and package overviews (`package-info.java`, `lib.rs`,
  `__init__.py`):** use the entry points of the documentation generators for a
  short overview: *"This package handles X. Start with class Y."*
* **Deprecation notes with migration path:** with `@deprecated`, do not write
  only "Deprecated", but always name the replacement method or class to use
  instead.

---

## 3. Best practices for maintenance (private methods and inline comments)

For a third party who opens, understands and changes the code (white-box view):

* **Do not repeat the signature:** avoid comment noise such as
  `// Sets the name` above `setName(String name)`. That trains developers to
  ignore comments.
* **Document invariant conditions:** for complex classes or algorithms, explain
  which states must be valid at all times (for example, *"`startIndex` is always
  less than or equal to `endIndex`"*).
* **Explain regex, bit operations and complex SQL/LINQ queries:** anything not
  readable at a glance gets a short comment above it stating the business goal
  of the expression (for regex, ideally with an example match).
* **Enable doc linters in the CI/CD pipeline:** use tools such as `checkstyle`
  (Java), `clippy` (Rust), `ruff`/`flake8-docstrings` (Python) or
  `eslint-plugin-jsdoc` (JS/TS). This ensures that every new public method is
  documented and no dead parameter tags (`@param`) remain. Whether a tool is
  configured in this project is stated in [quality.md](quality.md).

---

## Comparison: what matters according to the audience

| Aspect | Focus: usage (other app) | Focus: maintenance (code change) |
| :--- | :--- | :--- |
| **Where?** | Public classes, interfaces, methods, modules | Private helper methods, complex logic blocks |
| **What?** | Preconditions and postconditions, error cases, units, examples | Why an algorithm was chosen, edge cases, workarounds |
| **Taboo** | Revealing internal implementation details | Translating obvious code into prose |
