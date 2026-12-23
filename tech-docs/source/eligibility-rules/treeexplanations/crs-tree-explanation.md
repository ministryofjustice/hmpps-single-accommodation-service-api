# How the CRS rules graph determines a status

Date: 2026-12-23

## Purpose

This document explains how the CRS (Commissioned Rehabilitative Services) tree in the eligibility rules engine turns a person's data into one CRS status, and why the tree is ordered the way it is. The tree is built in `CrsEligibilityTreeProvider`; the interactive graph next to this panel is generated from that code, so the graph is always the source of truth for the exact shape.

## How to read the graph

- A **ruleset** node contains one rule. If the rule fails, evaluation follows the **FAIL** edge; otherwise it follows the **PASS** edge.
- **Naming:** a ruleset is named after what you need to pass it (for example "PASS if the person is not Male"). A rule is named after what makes it fail (for example `MaleRule` fails when the person is male). A ruleset and the rule inside it can therefore read as opposites; this is intentional.
- An **outcome** node ends evaluation with a fixed status, such as `CRS_SUBMITTED`.
- A **context updater** sets a provisional status, such as `CRS_NOT_STARTED_REFERRAL`, and evaluation continues. That provisional status is returned only if every later check passes.
- `CRS_UPCOMING_ACCOMMODATION_REFERRAL` and `CRS_UPCOMING_REFERRAL` both come from one context updater that ends evaluation straight away, so the graph shows it as an outcome. It also sets an action start date.
- `CRS_NOT_REQUIRED` is returned with the failure reason `IS_SETTLED`, the only rule that leads to it. No other CRS status carries a failure reason. This tree never returns a "not eligible" status: a person who does not need a referral is shown as not required.

Evaluation always starts at the top and stops at the first outcome it reaches, so **earlier checks take priority over later ones**.

## Evaluation order

The tree has three stages. Each stage only runs if the previous stage did not produce a status.

### Stage 1: is there already a live referral?

| Check | Data read | Result |
|---|---|---|
| CRS referral status is `LIVE` | `commissionedRehabilitativeServices.status` | `CRS_SUBMITTED`, with the CRS UI URL |
| Anything else (`COMPLETED`, `WITHDRAWN`, or no referral) | | set provisional status (below), go to Stage 2 |

The provisional status depends on sex:

| Sex | Provisional status |
|---|---|
| `M` | `CRS_NOT_STARTED_ACCOMMODATION_REFERRAL` |
| Any other value, including not recorded | `CRS_NOT_STARTED_REFERRAL` |

Both provisional statuses carry the CRS UI URL.

**Why first:** a live referral is existing work, so the practitioner should see it regardless of anything else. The scenarios prove this: a settled person with a live referral still gets `CRS_SUBMITTED` (scenario 30), as does someone with an end date more than 12 weeks away (scenario 17). A `COMPLETED` or `WITHDRAWN` referral is treated the same as no referral, so the practitioner is pointed towards a new one.

### Stage 2: does the person need a referral?

| Check | Data read | Result on failure |
|---|---|---|
| Current accommodation is not settled | `currentAccommodationTypeEntity.settledType` | `CRS_NOT_REQUIRED` (`IS_SETTLED`), with the CRS UI URL |

If the check passes, evaluation goes to Stage 3.

**Why:**

- **Not required, rather than not eligible.** This check describes whether a new referral is needed, not whether the person qualifies. A settled person has no accommodation need for a referral to address.
- **Only `SETTLED` fails the check.** A `TRANSIENT` settled type passes, and so does a missing accommodation type (no `currentAccommodationTypeEntity`), so missing data never hides the action.
- **Settled is checked before timing.** A settled person gets `CRS_NOT_REQUIRED` whatever their end date, including one more than 12 weeks away (scenario 29).
- **The not-required result includes the CRS UI URL.** `CRS_NOT_REQUIRED` is a fixed outcome built with the CRS UI URL, so the URL is returned alongside `IS_SETTLED`.
- **After Stage 1.** This check runs only when there is no live referral, so it never hides existing work.

### Stage 3: is it too early to act?

| Check | Data read | Result |
|---|---|---|
| Current accommodation end date is more than 12 weeks after today | `currentAccommodation.endDate`, today | `CRS_UPCOMING_ACCOMMODATION_REFERRAL` if sex is `M`, otherwise `CRS_UPCOMING_REFERRAL`; no URL; an action start date of the end date minus 12 weeks |
| Within 12 weeks (end date on or before today plus 12 weeks), or no end date | | the provisional status from Stage 1 |

**Why:**

- **Timing is checked last.** Timing only matters for someone who needs a referral. A person who does not need one should see "not required", not "come back later".
- **The upcoming status keeps the male / non-male split.** It mirrors the provisional status, so the practitioner is told which kind of referral to make and when to come back. No URL is returned because there is nothing to act on yet.
- **Missing end date counts as within 12 weeks.** The practitioner is shown the action rather than told to wait indefinitely. Exactly 12 weeks away also counts as within the window, because the comparison is `endDate <= today + 12 weeks`.

## Status summary

| Status | Reached when |
|---|---|
| `CRS_SUBMITTED` | CRS referral status is `LIVE` (Stage 1) |
| `CRS_NOT_REQUIRED` | No live referral and the person is settled (`IS_SETTLED`); includes the CRS UI URL |
| `CRS_NOT_STARTED_ACCOMMODATION_REFERRAL` | No live referral, sex `M`, not settled, within 12 weeks or no end date |
| `CRS_NOT_STARTED_REFERRAL` | As above, but sex is not `M` or not recorded |
| `CRS_UPCOMING_ACCOMMODATION_REFERRAL` | Would be `CRS_NOT_STARTED_ACCOMMODATION_REFERRAL`, but the end date is more than 12 weeks away |
| `CRS_UPCOMING_REFERRAL` | Would be `CRS_NOT_STARTED_REFERRAL`, but the end date is more than 12 weeks away |

## Scenario fixtures

The scenarios used to exercise this tree are in the [CRS eligibility scenarios](https://github.com/ministryofjustice/hmpps-single-accommodation-service-api/blob/main/query/src/test/resources/crs-eligibility-scenarios.csv).

## Inputs that determine the outcome

These are the scenario columns that feed the tree. Each maps to the `DomainData` field it populates:

| Scenario column | `DomainData` field |
|---|---|
| `referenceDate` | today, via the injected `Clock` |
| `sex` | `sex` (only `M` changes the outcome; blank means not recorded) |
| `currentAccommodationEndDate` | `currentAccommodation.endDate` (blank means no current accommodation) |
| `currentAccommodationSettledType` | `currentAccommodationTypeEntity.settledType` (blank means no accommodation type) |
| `crsSubmissionDate` | `commissionedRehabilitativeServices.sentAt`, at the start of the day in UTC (only used when `crsStatus` is set; it does not change the outcome) |
| `crsStatus` | `commissionedRehabilitativeServices.status` (blank means no referral) |

The table below lists every value the scenarios in `crs-eligibility-scenarios.csv` exercise. Update it when you add a scenario with a new value. _(blank)_ means the value is not recorded.

| Input field | Scenario file(s) | Values exercised by scenarios |
|---|---|---|
| `referenceDate` | `crs-eligibility-scenarios.csv` | `01/01/2025` |
| `sex` | `crs-eligibility-scenarios.csv` | _(blank)_, `M` |
| `currentAccommodationEndDate` | `crs-eligibility-scenarios.csv` | _(blank)_, `01/01/2025`, `01/07/2025` |
| `currentAccommodationSettledType` | `crs-eligibility-scenarios.csv` | _(blank)_, `SETTLED`, `TRANSIENT` |
| `crsSubmissionDate` | `crs-eligibility-scenarios.csv` | _(blank)_, `08/10/2024`, `09/10/2024` |
| `crsStatus` | `crs-eligibility-scenarios.csv` | _(blank)_, `COMPLETED`, `LIVE`, `WITHDRAWN` |
