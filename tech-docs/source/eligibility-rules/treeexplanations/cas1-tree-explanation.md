# How the CAS1 rules graph determines a status

Date: 2026-12-23

## Purpose

This document explains how the CAS1 (Approved Premises) tree in the eligibility rules engine turns a person's data into
one CAS1 status, and why the tree is ordered the way it is. The tree is built in `Cas1TreeProvider`, and the person
eligibility checks are built as a separate subtree in `Cas1EligibilityTreeProvider`; the interactive graph next to this
panel is generated from that code, so the graph is always the source of truth for the exact shape.

## How to read the graph

- A **ruleset** node contains one or more rules. If any rule fails, evaluation follows the **FAIL** edge; otherwise it
  follows the **PASS** edge.
- **Naming:** a ruleset is named after what you need to pass it (for example "PASS if the person is not Male"). A rule
  is named after what makes it fail (for example `MaleRule` fails when the person is male). A ruleset and the rule
  inside it can therefore read as opposites; this is intentional.
- An **outcome** node ends evaluation with a fixed status, such as `CAS1_ARRIVED`.
- A **subtree** node runs another tree and follows the branch for the status it returns. The **CAS1 eligibility checks**
  subtree returns `ELIGIBLE` or `NOT_ELIGIBLE` (`Cas1EligibilityTreeStatus`) to this tree. These are internal outcomes,
  not API statuses or UI cards.
- A **context updater** can set a provisional status, such as `CAS1_NOT_STARTED`, and evaluation continues; the
  provisional status is returned only if every later check passes. The `CAS1_UPCOMING` context updater is terminal and
  replaces that provisional status.
- `CAS1_NOT_ELIGIBLE` is returned with the failure reason of the rule that failed.

Evaluation always starts at the top and stops at the first outcome it reaches, so **earlier checks take priority over
later ones**.

## Which application and placement the tree looks at

A person can have several CAS1 applications, and each can have several requests for placement. Before the tree runs,
`Cas1ApplicationDomainDataFactory` picks out three things:

| Field                                       | How it is chosen                                                                                                                                                                                            |
|---------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `cas1Application.activeApplication`         | The most recently created application that is not `EXPIRED`. Blank if there are none.                                                                                                                       |
| `cas1Application.currentOutcome`            | The request for placement with the earliest pending-arrival date that is today or later, if one exists. Otherwise the most recently updated request for placement without a pending arrival today or later. |
| `cas1Application.currentOutcomeApplication` | The application that `currentOutcome` belongs to.                                                                                                                                                           |

The current outcome can belong to a **different application** from the active one. For example, an older application can
have a booked placement while a newer application is being assessed. The tree reads placement and request-for-placement
statuses from `currentOutcome`, and application statuses from `activeApplication`.

## Evaluation order

The tree has four stages. Each stage only runs if the previous stage did not produce a status.

### Stage 1: is there an active placement or a submitted request without a placement?

| Check                                                                                                                     | Data read                                                                                | Result                             |
|---------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------|------------------------------------|
| Placement status is `ARRIVED`                                                                                             | `cas1Application.currentOutcome.placement.status`                                        | `CAS1_ARRIVED`                     |
| Placement status is `UPCOMING`                                                                                            | as above                                                                                 | `CAS1_PLACEMENT_BOOKED`            |
| There is no placement and the request for placement status is `REQUEST_SUBMITTED`, `AWAITING_MATCH` or `PLACEMENT_BOOKED` | `cas1Application.currentOutcome.placement`, `.currentOutcome.requestForPlacement.status` | `CAS1_PLACEMENT_REQUEST_SUBMITTED` |
| Anything else (including no current outcome)                                                                              |                                                                                          | go to Stage 2                      |

**Why first:** a person who is in, or booked into, an Approved Premises has a real placement regardless of anything
else. The placement's application may since have expired, there may be no active application, or the person may no
longer meet the eligibility criteria. Telling the practitioner to start a new application would still be wrong. This is
why Stage 1 runs before the active application and expiry checks, and before eligibility.

**Why a submitted request is kept:** a submitted request for placement is still with CAS1 to be matched. The
practitioner should see `CAS1_PLACEMENT_REQUEST_SUBMITTED` whether the current outcome belongs to an active or expired
application, whether or not there is a newer active application, and regardless of eligibility.

### Stage 2: what stage has the existing application reached?

First, the tree checks whether there is an active application and whether the current outcome belongs to it:

| Check                                                                        | Data read                                          | Result                                                                                                         |
|------------------------------------------------------------------------------|----------------------------------------------------|----------------------------------------------------------------------------------------------------------------|
| No active application (no applications, or all are `EXPIRED`)                | `cas1Application.activeApplication`                | set provisional `CAS1_NOT_STARTED`, go to Stage 3                                                              |
| The current outcome's application is `EXPIRED` (and Stage 1 did not keep it) | `cas1Application.currentOutcomeApplication.status` | ignore that outcome's placement and request; use the active application's status in **Application only** below |
| Otherwise                                                                    |                                                    | continue with **Inactive placement** below                                                                     |

**Why:**

- **No active application means start again.** The practitioner needs a new application, but only if the person is
  eligible. Stage 3 decides that. This applies even if an expired application still has an inactive placement or a
  request for placement.
- **Other expired outcomes are ignored.** An inactive placement, or a request for placement that is rejected, withdrawn
  or unsubmitted, on an expired application is no longer the next action. The active application's status decides the
  result instead. An `ARRIVED` or `UPCOMING` placement, or a submitted request for placement without a placement, is
  still honoured in Stage 1.

If the current outcome is usable, the tree looks at the most advanced piece of work first: placement, then request for
placement, then the active application itself.

**Inactive placement** (`currentOutcome.placement` exists):

| Placement status                      | Result                               |
|---------------------------------------|--------------------------------------|
| `DEPARTED`                            | `CAS1_PLACEMENT_REQUEST_NOT_STARTED` |
| `CANCELLED`                           | `CAS1_PLACEMENT_CANCELLED`           |
| any other (for example `NOT_ARRIVED`) | `CAS1_NOT_ARRIVED`                   |

**Request for placement** (no placement, but `currentOutcome.requestForPlacement` exists):

| Request for placement status | Result                                 |
|------------------------------|----------------------------------------|
| `REQUEST_REJECTED`           | `CAS1_PLACEMENT_REQUEST_REJECTED`      |
| `REQUEST_WITHDRAWN`          | `CAS1_PLACEMENT_REQUEST_WITHDRAWN`     |
| `REQUEST_UNSUBMITTED`        | `CAS1_PLACEMENT_REQUEST_NOT_SUBMITTED` |

**Application only** (no placement and no request for placement, or the current outcome's application has expired).
These checks read `activeApplication.status`:

| Active application status                                                                                                                      | Result                                                                      |
|------------------------------------------------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------|
| `PENDING_PLACEMENT_REQUEST`                                                                                                                    | `CAS1_PLACEMENT_REQUEST_NOT_SUBMITTED`                                      |
| `REQUESTED_FURTHER_INFORMATION`                                                                                                                | `CAS1_INFO_REQUESTED`                                                       |
| other active statuses (`AWAITING_ASSESSMENT`, `UNALLOCATED_ASSESSMENT`, `ASSESSMENT_IN_PROGRESS`, `AWAITING_PLACEMENT`, `PLACEMENT_ALLOCATED`) | `CAS1_SUBMITTED`                                                            |
| draft status `STARTED`                                                                                                                         | `CAS1_NOT_SUBMITTED` (terminal outcome; do not check eligibility or timing) |
| `REJECTED`                                                                                                                                     | set provisional `CAS1_APPLICATION_REJECTED`, go to Stage 3                  |
| any other submitted but closed status (`INAPPLICABLE`, `WITHDRAWN`)                                                                            | set provisional `CAS1_NOT_STARTED`, go to Stage 3                           |

**Why:**

- **Most advanced work first.** The practitioner's next action depends on the furthest point the case has reached. A
  departed placement means a new placement request is needed, even though the application is still active. That is why
  placement is checked before request for placement, and request for placement before the application.
- **In-flight applications and submitted requests are not re-checked for eligibility.** This includes `STARTED` drafts:
  the practitioner has already begun the application, so the tree returns `CAS1_NOT_SUBMITTED` with a link to continue,
  even if the person is ineligible (scenario 10) or the release date is more than 28 weeks away (scenario 9). Submitted
  applications and placement requests likewise remain visible; an ineligible person with an `AWAITING_PLACEMENT`
  application still gets `CAS1_SUBMITTED` (scenario 1120).
- **Statuses that continue to Stage 3 mean "start again".** A rejected, inapplicable or withdrawn application, or no
  active application, means a new application may be needed. That is only correct if the person is eligible and the
  timing is right.

### Stage 3: is the person eligible for CAS1?

Stage 3 is reached only with a provisional status of `CAS1_NOT_STARTED` or `CAS1_APPLICATION_REJECTED`. The first check
routes the case according to whether PPC answers have been submitted. When answers exist, PPC checks run first; when
they do not, only the person checks run. The person checks run in the internal **CAS1 eligibility checks** subtree
(`CAS1_ELIGIBILITY`, built in `Cas1EligibilityTreeProvider`), which starts with “PASS if the person is not Male” and
ends with “PASS if the person has a ROSH level”. The parent maps `DomainData` to `Cas1EligibilityInput` when it reaches
the subtree, and the subtree starts with a fresh context. The subtree returns `ELIGIBLE` or `NOT_ELIGIBLE`; the parent
tree maps `NOT_ELIGIBLE` to `CAS1_NOT_ELIGIBLE` with the failed check's reason.

The person checks:

| Check                                                                                   | Data read                                            | Failure reason                                            |
|-----------------------------------------------------------------------------------------|------------------------------------------------------|-----------------------------------------------------------|
| Sex is `M`: tier must be A–C. Any other value, including not recorded: tier must be A–D | `sex`, `tierScore`                                   | `MALE_NOT_HIGH_RISK_TIER` / `NON_MALE_NOT_HIGH_RISK_TIER` |
| Current accommodation is a prison                                                       | `currentAccommodationTypeEntity.isPrison`            | `NOT_IN_PRISON`                                           |
| A ROSH level is recorded                                                                | `roshLevel`                                          | `HAS_NO_ROSH_LEVEL`                                       |

**PPC answers submitted:** the PPC answers are checked first, then the person checks, then Stage 4.

| Order  | Check                                                      | Data read                                           | Failure reason                            |
|--------|------------------------------------------------------------|-----------------------------------------------------|-------------------------------------------|
| 1      | Imminent risk is recorded as `true`                        | `publicProtectionChecker.isImminentRisk`            | `NO_IMMINENT_RISK`                        |
| 2      | Other measures are not sufficient to reduce risk (`false`) | `publicProtectionChecker.otherMeasuresReduceRisk`   | `RISK_CAN_BE_MANAGED_WITH_OTHER_MEASURES` |
| 3      | Enhanced supervision is needed (`true`)                    | `publicProtectionChecker.enhancedSupervisionNeeded` | `RISK_CAN_BE_MANAGED_WITH_OTHER_MEASURES` |
| 4 to 6 | The person checks, in the order shown above                |                                                     | as above                                  |

**No PPC answers:** the person checks run. If one fails, its reason is returned instead of `NO_PPC_ANSWERS`. If they all
pass, the result is `CAS1_NOT_ELIGIBLE` with `NO_PPC_ANSWERS`. Stage 4 is not reached.

**Why:**

- **Tier threshold by sex.** CAS1 is targeted at higher-tier cases. The threshold is A–C for male people and A–D for
  everyone else. Unknown sex uses the wider A–D rule, so a missing record never excludes someone who would otherwise
  qualify.
- **Current accommodation.** The tree only offers CAS1 to people currently in prison; anyone else, including people
  already in CAS1 accommodation, fails this check.
- **ROSH level.** The tree requires a recorded ROSH level before offering CAS1. Without one, the practitioner sees why
  the person is not eligible rather than being sent into an application that cannot progress.
- **Order of the checks.** When PPC answers exist, they take priority, so a PPC failure is reported even if a person
  check would also fail. When they are missing, the person checks still run, so a person who would fail CAS1 anyway gets
  the real reason rather than `NO_PPC_ANSWERS`. This matters because, in that case, the PPC tree returns
  `PPC_NOT_ELIGIBLE` (`CAS1_NOT_STARTABLE`), so asking the practitioner to complete the PPC would be a dead end. The
  graph shows the PPC answers gate once and the CAS1 eligibility checks subtree twice: after the PPC checks pass,
  `ELIGIBLE` goes to Stage 4; on the no-answers branch, `ELIGIBLE` goes to `CAS1_NOT_ELIGIBLE`, which reports
  `NO_PPC_ANSWERS` only because those checks passed.
- **The PPC tree uses a variant without these PPC checks.** `treeIgnoringPpc()` returns the same parent tree built
  without the PPC checks (`build(applyPpcChecks = false)`): Stage 3 runs the CAS1 eligibility checks subtree, then goes
  to Stage 4. It is not exposed for graph generation. The PPC tree uses it, through
  `Cas1StatusNotUpcomingOrStartableRule`, to prompt the practitioner to complete the PPC when CAS1 would otherwise be
  `CAS1_NOT_STARTED`, `CAS1_APPLICATION_REJECTED` or `CAS1_UPCOMING`. CAS2 and CAS3 use the same rule, inverted, to
  decide whether missing PPC answers make them `CAS2_NOT_ELIGIBLE` or `CAS3_NOT_ELIGIBLE` with `CAS1_STARTABLE`.

### Stage 4: is it too early to act?

| Check                                                            | Data read                             | Result                                                                    |
|------------------------------------------------------------------|---------------------------------------|---------------------------------------------------------------------------|
| Current accommodation end date is more than 28 weeks after today | `currentAccommodation.endDate`, today | `CAS1_UPCOMING`, with an action start date of the end date minus 28 weeks |
| Within 28 weeks, or no end date                                  |                                       | the provisional status from Stage 2                                       |

**Why:**

- **Timing is checked last.** Timing only matters for someone who is eligible and needs to act. An ineligible person
  should see "not eligible", not "come back later".
- **It applies to cases that need a new application, including rejected applications.** If the person is eligible but
  the release date is more than 28 weeks away, `CAS1_UPCOMING` replaces the provisional status and tells them when to
  come back. A `STARTED` draft never reaches this stage, so it is never shown as `CAS1_UPCOMING`.
- **Missing end date counts as within 28 weeks.** This is a deliberate fail-open choice: the practitioner is shown the
  action rather than told to wait indefinitely.

## Status summary

| Status                                 | Reached when                                                                                                                                                                                                                 |
|----------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `CAS1_ARRIVED`                         | Placement `ARRIVED` (Stage 1)                                                                                                                                                                                                |
| `CAS1_PLACEMENT_BOOKED`                | Placement `UPCOMING` (Stage 1)                                                                                                                                                                                               |
| `CAS1_PLACEMENT_REQUEST_NOT_STARTED`   | Usable application, placement `DEPARTED`                                                                                                                                                                                     |
| `CAS1_PLACEMENT_CANCELLED`             | Usable application, placement `CANCELLED`                                                                                                                                                                                    |
| `CAS1_NOT_ARRIVED`                     | Usable application, any other inactive placement status                                                                                                                                                                      |
| `CAS1_PLACEMENT_REQUEST_REJECTED`      | Request for placement `REQUEST_REJECTED`                                                                                                                                                                                     |
| `CAS1_PLACEMENT_REQUEST_WITHDRAWN`     | Request for placement `REQUEST_WITHDRAWN`                                                                                                                                                                                    |
| `CAS1_PLACEMENT_REQUEST_NOT_SUBMITTED` | Request for placement `REQUEST_UNSUBMITTED`, or application `PENDING_PLACEMENT_REQUEST`                                                                                                                                      |
| `CAS1_PLACEMENT_REQUEST_SUBMITTED`     | Request status `REQUEST_SUBMITTED`, `AWAITING_MATCH` or `PLACEMENT_BOOKED` with no placement (Stage 1)                                                                                                                       |
| `CAS1_INFO_REQUESTED`                  | Application `REQUESTED_FURTHER_INFORMATION`                                                                                                                                                                                  |
| `CAS1_SUBMITTED`                       | Any other in-flight submitted application status                                                                                                                                                                             |
| `CAS1_NOT_SUBMITTED`                   | Application `STARTED` (draft); eligibility and timing are not checked                                                                                                                                                        |
| `CAS1_APPLICATION_REJECTED`            | Application `REJECTED`, eligible, within 28 weeks                                                                                                                                                                            |
| `CAS1_NOT_STARTED`                     | No active application (none, or all expired), or an `INAPPLICABLE` or `WITHDRAWN` active application; eligible; within 28 weeks                                                                                              |
| `CAS1_UPCOMING`                        | Would be `CAS1_APPLICATION_REJECTED` or `CAS1_NOT_STARTED`, but the end date is more than 28 weeks away                                                                                                                      |
| `CAS1_NOT_ELIGIBLE`                    | No active application, a `REJECTED` application, or an `INAPPLICABLE`/`WITHDRAWN` application, but a Stage 3 check failed. With no PPC answers, `NO_PPC_ANSWERS` is reported only when tier, accommodation and ROSH all pass |

## Scenario fixtures

The scenarios used to exercise this tree are in
the [CAS1 eligibility scenarios](https://github.com/ministryofjustice/hmpps-single-accommodation-service-api/blob/main/query/src/test/resources/cas1-eligibility-scenarios.csv)
and [CAS1 application scenarios](https://github.com/ministryofjustice/hmpps-single-accommodation-service-api/blob/main/query/src/test/resources/cas1-application-scenarios.csv).

## Inputs that determine the outcome

These are the scenario columns that feed the tree. Each maps to the `DomainData` field it populates:

| Scenario column                 | `DomainData` field                                                                                                                                                                                                                                                                                        |
|---------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `cas1ActiveApplicationStatus`   | `cas1Application.activeApplication.status` (blank means no active application)                                                                                                                                                                                                                            |
| `isCurrentOutcomeStatusExpired` | `cas1Application.currentOutcomeApplication.status`: `TRUE` means the current outcome belongs to a separate `EXPIRED` application; `FALSE` means it belongs to the active application, or to another non-expired application when there is no active application. Ignored when there is no current outcome |
| `cas1RequestForPlacementStatus` | `cas1Application.currentOutcome.requestForPlacement.status` (blank means no current outcome)                                                                                                                                                                                                              |
| `cas1PlacementStatus`           | `cas1Application.currentOutcome.placement.status` (blank means none)                                                                                                                                                                                                                                      |
| `sex`                           | `sex` (`M` remains `M`; `notM` expands to blank, `F`, `N` and `NS`)                                                                                                                                                                                                                                       |
| `tierScore`                     | `tierScore` (`aToC`, `D`, `eToG` and `missingOrNotSupervised` expand to their individual values; any value outside A–C for male people or A–D otherwise fails)                                                                                                                                            |
| `currentAccommodationType`      | `currentAccommodation` and `currentAccommodationTypeEntity` (`HMP` is a prison, `notPrison` expands to every other accommodation type, including CAS1 (`A02`); blank means no current accommodation)                                                                                                     |
| `RiskLevel`                     | `roshLevel` (`true` expands to `LOW`, `MEDIUM`, `HIGH` and `VERY_HIGH`; `false` means blank)                                                                                                                                                                                                              |
| `currentAccommodationEndDate`   | `currentAccommodation.endDate` (not used when there is no current accommodation)                                                                                                                                                                                                                          |
| `isImminentRisk`                | `publicProtectionChecker.isImminentRisk` (all three PPC columns blank means no PPC answers)                                                                                                                                                                                                               |
| `otherMeasuresReduceRisk`       | `publicProtectionChecker.otherMeasuresReduceRisk` (blank means unanswered)                                                                                                                                                                                                                                |
| `enhancedSupervisionNeeded`     | `publicProtectionChecker.enhancedSupervisionNeeded` (blank means unanswered)                                                                                                                                                                                                                              |
| `referenceDate`                 | today, via the injected `Clock`                                                                                                                                                                                                                                                                           |
| `isEligible`                    | Shorthand for a passing (`TRUE`) or failing (`FALSE`) set of Stage 3 inputs: a male person in `HMP` accommodation with a `LOW` ROSH level and PPC answers that pass, with tier `A` (`TRUE`) or `D` (`FALSE`, which fails with `MALE_NOT_HIGH_RISK_TIER`)                                                  |

The table below lists every value the scenarios in `cas1-eligibility-scenarios.csv` and `cas1-application-scenarios.csv`
exercise. Update it when you add a scenario with a new value. _(blank)_ means the value is not recorded.

| Input field                     | Scenario file(s)                                                     | Values exercised by scenarios                                                                                                                                                                                                                       |
|---------------------------------|----------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `referenceDate`                 | `cas1-eligibility-scenarios.csv`<br>`cas1-application-scenarios.csv` | `01/01/2025`                                                                                                                                                                                                                                        |
| `RiskLevel`                     | `cas1-eligibility-scenarios.csv`                                     | `false` (blank), `true` (expands to `HIGH`, `LOW`, `MEDIUM`, `VERY_HIGH`)                                                                                                                                                                           |
| `currentAccommodationType`      | `cas1-eligibility-scenarios.csv`                                     | _(blank)_, `HMP`, `notPrison`                                                                                                                                                                                                                       |
| `currentAccommodationEndDate`   | `cas1-eligibility-scenarios.csv`<br>`cas1-application-scenarios.csv` | _(blank)_, `16/07/2025`, `17/07/2025`                                                                                                                                                                                                               |
| `isImminentRisk`                | `cas1-eligibility-scenarios.csv`                                     | _(blank)_, `false`, `true`                                                                                                                                                                                                                          |
| `otherMeasuresReduceRisk`       | `cas1-eligibility-scenarios.csv`                                     | _(blank)_, `false`, `true`                                                                                                                                                                                                                          |
| `enhancedSupervisionNeeded`     | `cas1-eligibility-scenarios.csv`                                     | _(blank)_, `false`, `true`                                                                                                                                                                                                                          |
| `sex`                           | `cas1-eligibility-scenarios.csv`                                     | `M`, `notM` (expands to _(blank)_, `F`, `N`, `NS`)                                                                                                                                                                                                  |
| `tierScore`                     | `cas1-eligibility-scenarios.csv`                                     | `aToC` (A–C), `D`, `eToG` (E–G), `missingOrNotSupervised` (blank, `MISSING`, `NOT_SUPERVISED`)                                                                                                                                                      |
| `isEligible`                    | `cas1-application-scenarios.csv`                                     | `FALSE`, `TRUE`                                                                                                                                                                                                                                     |
| `cas1ActiveApplicationStatus`   | `cas1-application-scenarios.csv`                                     | _(blank)_, `ASSESSMENT_IN_PROGRESS`, `AWAITING_ASSESSMENT`, `AWAITING_PLACEMENT`, `INAPPLICABLE`, `PENDING_PLACEMENT_REQUEST`, `PLACEMENT_ALLOCATED`, `REJECTED`, `REQUESTED_FURTHER_INFORMATION`, `STARTED`, `UNALLOCATED_ASSESSMENT`, `WITHDRAWN` |
| `isCurrentOutcomeStatusExpired` | `cas1-application-scenarios.csv`                                     | `FALSE`, `TRUE`                                                                                                                                                                                                                                     |
| `cas1RequestForPlacementStatus` | `cas1-application-scenarios.csv`                                     | _(blank)_, `AWAITING_MATCH`, `PLACEMENT_BOOKED`, `REQUEST_REJECTED`, `REQUEST_SUBMITTED`, `REQUEST_UNSUBMITTED`, `REQUEST_WITHDRAWN`                                                                                                                |
| `cas1PlacementStatus`           | `cas1-application-scenarios.csv`                                     | _(blank)_, `ARRIVED`, `CANCELLED`, `DEPARTED`, `NOT_ARRIVED`, `UPCOMING`                                                                                                                                                                            |
