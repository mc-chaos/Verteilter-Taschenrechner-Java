# Template for Product Decision Records

This template is the fillable PDR template. Naming convention, status values,
index and process are in [docs/pdr/README.md](../pdr/README.md).
A new PDR file is named `PDR-NNN-{{short-title}}.md`; number and short title
are inserted according to that convention.

The status values are fixed identifiers and keep this spelling. Replace all
other placeholders with verified information. Remove optional sections that
are not needed. Additional subsections are allowed when they make the decision
easier to understand.

````markdown
# PDR-NNN: {{title}}

## Date/author

- **Date:** {{YYYY-MM-DD}}
- **Author:** {{name-or-role}}

## Task ID

`{{task-id}}`

## Status

`proposed`

## Context

{{product-problem-goals-scope-and-decision-question}}

## Decision

{{product-decision}}

## Consequences

- Positive: {{positive-effects}}
- Negative: {{negative-effects-or-none}}
- Risks: {{risks-and-mitigation-or-none}}

## Alternatives

- **{{alternative}}:** rejected, because {{reason}}.

## References

- {{specification-evidence-or-related-record}}
````

## Maintenance after acceptance

A later product decision that replaces a PDR is documented as a new PDR. The
earlier record stays in place and receives status `superseded` plus a link to
the successor when replaced. The replacing record is linked from the earlier
record; otherwise the status stays unchanged. Supplementary explanations or
limited clarifications are added as a dated note at the end of the record. A
note neither changes the original decision retroactively nor automatically
changes its status. Add only the subsections required for the concrete
decision.
