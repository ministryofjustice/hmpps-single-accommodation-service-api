---
title: Architectural Decision Records
weight: 20
---

# Architectural Decision Records

This directory contains Architecture Decision Records for the Single Accommodation Service API. ADRs document important architectural decisions, their context, and consequences.

## What are ADRs?

Architecture Decision Records are documents that capture important architectural decisions made along with their context and consequences. They help:

- **Document decisions**: Record why decisions were made, not just what was decided
- **Share knowledge**: Help team members understand the reasoning behind architectural choices
- **Track evolution**: Show how architecture evolves over time
- **Onboard new team members**: Provide context for architectural decisions

## ADR Status

- **Proposed**: Decision is proposed and under review
- **Accepted**: Decision has been accepted and is being implemented
- **Deprecated**: Decision has been superseded by a newer ADR
- **Rejected**: Decision was considered but not adopted

## How to Create a New ADR

1. Create a new file following the naming convention: `NNNN-title-with-dashes.md`
2. Use the next sequential number (e.g., if the highest is 0008, use 0009)
3. Follow the ADR template structure:
    - Title
    - Date
    - Status
    - Context
    - Decision
    - Consequences (Benefits, Trade-offs, Implementation Considerations)
    - References

## ADR Template

```markdown
# N. Title of Decision

Date: YYYY-MM-DD

## Status

Proposed

## Context

[Describe the context and problem statement]

## Decision

[Describe the decision and approach]

## Consequences

### Benefits
- [List benefits]

### Trade-offs
- [List trade-offs]

### Implementation Considerations
- [List implementation considerations]

## References
- [Links to related ADRs and documentation]
```
