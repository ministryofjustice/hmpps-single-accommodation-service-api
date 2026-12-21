# How the CAS2 rules graph determines a status

Date: 2026-12-16

## Purpose

This document explains how the CAS2 (Short-term accommodation (ISR)) tree in the eligibility rules engine turns a
person's data into one CAS2 status, and why the tree is ordered the way it is. The tree is built in
`Cas2EligibilityTreeProvider`; the interactive graph next to this panel is generated from that code, so the graph is
always the source of truth for the exact shape.

## How to read the graph

- A **ruleset** node contains one or more rules. Every rule in the ruleset is evaluated. If any rule fails, evaluation
  follows the **FAIL** edge; otherwise it follows the **PASS** edge.
- **Naming:** a ruleset is named after what you need to pass it (for example `NotMaleRuleSet` passes when the person is
  not male). A rule is named after what makes it fail (for example `MaleRule` fails when the person is male). A ruleset
  and the rule inside it can therefore read as opposites; this is intentional.
- An **outcome** node ends evaluation with a fixed status, such as `CAS2_ARRIVED`.
- A **context updater** sets a provisional status, such as `CAS2_NOT_STARTED`, and evaluation continues. That
  provisional status is returned only if every later check passes. In this tree, context updaters sit on both PASS and
  FAIL edges.
- `CAS2_UPCOMING` is drawn as a terminal context updater: it replaces the provisional status, and evaluation then ends
  with that status.
- `CAS2_NOT_ELIGIBLE` is returned with the failure reasons of **every** failing rule in the ruleset that failed, so one
  ruleset can return more than one reason.

Evaluation always starts at the top and stops at the first outcome it reaches, so **earlier checks take priority over
later ones**.

## Evaluation order

The tree has four stages. Each stage only runs if the previous stage did not produce a status.

### Stage 1: has a CAS2 application been submitted?

| Check                                                   | Data read                                                      | Result                                            |
|---------------------------------------------------------|----------------------------------------------------------------|---------------------------------------------------|
| No CAS2 application                                     | `cas2Application`                                              | set provisional `CAS2_NOT_STARTED`, go to Stage 3 |
| Application exists but has not been submitted (a draft) | `cas2Application.application.submittedApplication.submittedAt` | `CAS2_NOT_SUBMITTED`                              |
| Application submitted                                   |                                                                | go to Stage 2                                     |

**Why first:** whether there is an application, and whether it has been submitted, decides which kind of status is
possible. A submitted application has live or finished work at CAS2, which Stage 2 describes. A draft is treated as
in-flight work: the practitioner has already started it, so they are shown `CAS2_NOT_SUBMITTED` and a link to finish it,
without eligibility or timing being checked (application scenarios 1 and 53). With no application, the practitioner
needs to start one, but only if the person is eligible. Stage 3 decides that.

### Stage 2: what has the assessment reached?

First, the tree checks whether the assessor has set a status at all:

| Check                                                                                                                                              | Data read                                                                 | Result                                  |
|----------------------------------------------------------------------------------------------------------------------------------------------------|---------------------------------------------------------------------------|-----------------------------------------|
| No assessment status                                                                                                                               | `cas2Application.application.submittedApplication.latestAssessmentStatus` | `CAS2_SUBMITTED`                        |
| Assessment status is active (`MORE_INFO_REQUESTED`, `AWAITING_DECISION`, `ON_WAITING_LIST`, `PLACE_OFFERED`, `OFFER_ACCEPTED`, `PLACEMENT_BOOKED`) | as above                                                                  | continue to **active assessment** below |
| Any other status (`OFFER_DECLINED`, `CANCELLED`, `WITHDRAWN`)                                                                                      | as above                                                                  | continue to **closed assessment** below |

**Active assessment.** The checks run in this order and the first match wins:

| Order | Check                                           | Data read                                     | Result                         |
|-------|-------------------------------------------------|-----------------------------------------------|--------------------------------|
| 1     | Person has been marked as arrived               | `submittedApplication.markedAsArrived`        | `CAS2_ARRIVED`                 |
| 2     | Status is `PLACEMENT_BOOKED`                    | `submittedApplication.latestAssessmentStatus` | `CAS2_PLACEMENT_BOOKED`        |
| 3     | Status is `OFFER_ACCEPTED`                      | as above                                      | `CAS2_OFFER_ACCEPTED`          |
| 4     | Status is `PLACE_OFFERED`                       | as above                                      | `CAS2_PLACE_OFFERED`           |
| 5     | Status is `ON_WAITING_LIST`                     | as above                                      | `CAS2_ON_WAITING_LIST`         |
| 6     | Status is `MORE_INFO_REQUESTED`                 | as above                                      | `CAS2_MORE_INFORMATION_NEEDED` |
| 7     | Anything else (in practice `AWAITING_DECISION`) |                                               | `CAS2_AWAITING_DECISION`       |

**Closed assessment:**

| Assessment status                   | Result                                                            |
|-------------------------------------|-------------------------------------------------------------------|
| `OFFER_DECLINED`                    | set provisional `CAS2_OFFER_DECLINED_OR_WITHDRAWN`, go to Stage 3 |
| `CANCELLED`                         | set provisional `CAS2_CANCELLED`, go to Stage 3                   |
| any other (in practice `WITHDRAWN`) | set provisional `CAS2_WITHDRAWN`, go to Stage 3                   |

**Why:**

- **Submitted with no assessment status is its own outcome.** The application is with CAS2 but nobody has acted on it
  yet, so `CAS2_SUBMITTED` is returned straight away.
- **Arrival is checked before the assessment status.** Once someone is marked as arrived, that is the most advanced
  point the case can reach, so `CAS2_ARRIVED` wins over any active assessment status. The scenarios prove this:
  `PLACEMENT_BOOKED` plus a recorded arrival gives `CAS2_ARRIVED` (application fixture row 12, by test case ID). Arrival
  is only looked at when the assessment status is active; it is not checked for a closed assessment or when there is no
  status.
- **The remaining checks follow the progression backwards.** Each active status is a single value, so after the arrival
  check only one of steps 2–6 can match. The order (arrival, awaiting arrival, offer accepted, place offered, waiting
  list, more information) reads from the most to the least advanced, with awaiting decision as the fallback.
- **Statuses that end here are not re-checked for eligibility.** These are submitted, in-progress applications. CAS2
  already has the case, and showing `CAS2_NOT_ELIGIBLE` would hide live work. The scenarios prove this: an ineligible
  person with a `PLACE_OFFERED` assessment still gets `CAS2_PLACE_OFFERED` (application fixture row 10, by test case
  ID).
- **Statuses that continue to Stage 3 all mean "start again".** A declined, cancelled or withdrawn application cannot
  progress, so the practitioner would need a new application. That is only correct if the person is eligible and the
  timing is right.

### Stage 3: is the person eligible for CAS2?

Stage 3 is reached only with a provisional status of `CAS2_NOT_STARTED`, `CAS2_OFFER_DECLINED_OR_WITHDRAWN`,
`CAS2_CANCELLED` or `CAS2_WITHDRAWN`. Missing PPC answers return `CAS2_HIDE` only when the PPC-free CAS1 tree says a new
CAS1 application could be started. If CAS1 would not be startable, CAS2 continues without PPC answers. When answers are
present, the enhanced-supervision check runs before the other eligibility checks:

| Order | Check                                                                                                            | Data read                                                                 | Result or next step                                                                              |
|-------|------------------------------------------------------------------------------------------------------------------|---------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------|
| 1a    | PPC answers have been submitted                                                                                  | `publicProtectionChecker`                                                 | If present (PASS), go to step 2; if missing (FAIL), go to step 1b                                |
| 1b    | A CAS1 application could be started: PPC-free CAS1 status is `UPCOMING`, `NOT_STARTED` or `APPLICATION_REJECTED` | PPC-free CAS1 tree                                                        | `CAS2_HIDE` on PASS; otherwise go to the person eligibility checks (step 3)                      |
| 2     | For completed answers, PPC outcome does not require enhanced supervision                                         | Public protection checker tree result                                     | On failure, `CAS2_NOT_ELIGIBLE` with `PPC_ENHANCED_SUPERVISION_REQUIRED`; otherwise go to step 3 |
| 3     | Person is 18 or over (not recorded passes)                                                                       | `dob`, today                                                              | `UNDER_18`                                                                                       |
| 3     | Tier is B or C (all other tiers and unrecorded tiers fail)                                                       | `tierScore`                                                               | `INVALID_TIER`                                                                                   |
| 3     | No sexual offence registrations                                                                                  | `sexualOffenceRegistrations`                                              | `SEXUAL_OFFENCE_REGISTRATIONS_PRESENT`                                                           |
| 4     | Not in prison without a release date                                                                             | `currentAccommodationTypeEntity.isPrison`, `currentAccommodation.endDate` | `IN_PRISON_NO_RELEASE_DATE`                                                                      |
| 5     | Not in CAS3 accommodation                                                                                        | `currentAccommodationTypeEntity.isCas3`                                   | `IN_CAS3_ACCOMMODATION`                                                                          |
| 5     | Not in CAS2 accommodation                                                                                        | `currentAccommodationTypeEntity.isCas2`                                   | `IN_CAS2_ACCOMMODATION`                                                                          |
| 5     | Not in the community: not prison, CAS1, CAS2 or CAS3 (no accommodation type recorded counts as community)        | `currentAccommodationTypeEntity`                                          | `IN_COMMUNITY`                                                                                   |
| 6     | No next accommodation                                                                                            | `nextAccommodations`                                                      | `HAS_NEXT_ACCOMMODATION`                                                                         |
| 7     | ROSH level is `HIGH`                                                                                             | `roshLevel`                                                               | `HAS_NO_HIGH_ROSH_LEVEL`                                                                         |

Checks with the same order number are rules in the same ruleset. All of them are evaluated, and every one that fails
adds its reason. For example, an under-18 with a missing tier and a sexual offence registration gets all three reasons.
The current accommodation checks are mutually exclusive: a person has one current accommodation type, so the graph
previews those failure reasons separately.

**Why:**

- **PPC is conditional.** A new CAS2 application is hidden for missing PPC answers only when CAS1 would otherwise allow
  a new application (`CAS1_UPCOMING`, `CAS1_NOT_STARTED` or `CAS1_APPLICATION_REJECTED` in the PPC-free tree). If CAS1
  is not startable, CAS2 skips PPC checks and continues its own eligibility rules. With completed answers,
  `PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION` makes the person ineligible; other completed outcomes
  continue.
- **Personal eligibility is grouped.** Age, tier and sexual offence registrations are about the person, not their
  situation, so they are checked and reported together. A missing date of birth passes, so a missing record never
  excludes someone on age. A missing tier fails, because only tier B or C passes.
- **Prison without a release date.** Someone in prison with no end date has no known point at which they need
  accommodation, so the tree reports that rather than offering CAS2. This check runs before the accommodation-type
  check, so a prison case without a date sees this specific reason.
- **Current accommodation.** After the prison check, only people in prison or in CAS1 accommodation can pass. CAS2, CAS3
  and community accommodation each give their own reason. An unknown accommodation type is treated as community and
  fails.
- **Next accommodation.** If a next accommodation is already recorded, CAS2 is not offered.
- **ROSH level last.** Only `HIGH` qualifies for CAS2; no recorded level, `LOW`, `MEDIUM` and `VERY_HIGH` fail with
  `HAS_NO_HIGH_ROSH_LEVEL`. Because ROSH is checked last, a person who fails an earlier check sees that reason instead.
- **One ruleset at a time.** The PPC checks route the case as shown above. Once the service eligibility checks begin,
  the first failing ruleset stops evaluation and returns its reasons.

### Stage 4: is it too early to act?

| Check                                                           | Data read                             | Result                                                                   |
|-----------------------------------------------------------------|---------------------------------------|--------------------------------------------------------------------------|
| Current accommodation end date is more than 15 days after today | `currentAccommodation.endDate`, today | `CAS2_UPCOMING`, with an action start date of the end date minus 15 days |
| Within 15 days, in the past, or no end date                     |                                       | the provisional status from Stage 1 or Stage 2                           |

**Why:**

- **Timing is checked last.** Timing only matters for someone who is eligible and needs to act. An ineligible person
  should see "not eligible", not "come back later".
- **It applies to every provisional status.** Not started, offer declined, cancelled and withdrawn all mean the
  practitioner would start a new application. If that is not due yet, `CAS2_UPCOMING` replaces the provisional status
  and tells them when to come back. A draft never reaches this stage, so it is never shown as `CAS2_UPCOMING`.
- **Missing end date counts as within 15 days.** This is a fail-open choice: the practitioner is shown the action rather
  than told to wait. A person in prison without an end date never reaches this stage, because Stage 3 has already
  returned `IN_PRISON_NO_RELEASE_DATE`.

## Status summary

| Status                             | Reached when                                                                                                            |
|------------------------------------|-------------------------------------------------------------------------------------------------------------------------|
| `CAS2_ARRIVED`                     | Submitted, active assessment status, marked as arrived                                                                  |
| `CAS2_PLACEMENT_BOOKED`            | Submitted, assessment `PLACEMENT_BOOKED`, not marked as arrived                                                         |
| `CAS2_OFFER_ACCEPTED`              | Submitted, assessment `OFFER_ACCEPTED`, not marked as arrived                                                           |
| `CAS2_PLACE_OFFERED`               | Submitted, assessment `PLACE_OFFERED`, not marked as arrived                                                            |
| `CAS2_ON_WAITING_LIST`             | Submitted, assessment `ON_WAITING_LIST`, not marked as arrived                                                          |
| `CAS2_MORE_INFORMATION_NEEDED`     | Submitted, assessment `MORE_INFO_REQUESTED`, not marked as arrived                                                      |
| `CAS2_AWAITING_DECISION`           | Submitted, assessment `AWAITING_DECISION`, not marked as arrived                                                        |
| `CAS2_SUBMITTED`                   | Submitted, no assessment status yet                                                                                     |
| `CAS2_NOT_SUBMITTED`               | Application not yet submitted (draft); eligibility and timing are not checked                                           |
| `CAS2_OFFER_DECLINED_OR_WITHDRAWN` | Assessment `OFFER_DECLINED`, eligible, within 15 days                                                                   |
| `CAS2_CANCELLED`                   | Assessment `CANCELLED`, eligible, within 15 days                                                                        |
| `CAS2_WITHDRAWN`                   | Assessment `WITHDRAWN`, eligible, within 15 days                                                                        |
| `CAS2_NOT_STARTED`                 | No application, eligible, within 15 days                                                                                |
| `CAS2_UPCOMING`                    | Would be one of the previous four, but the end date is more than 15 days away                                           |
| `CAS2_NOT_ELIGIBLE`                | Would be one of the four provisional statuses above, but the enhanced supervision check or a later Stage 3 check failed |
| `CAS2_HIDE`                        | Would need a new application, PPC answers are missing, and the PPC-free CAS1 tree says CAS1 could be started            |

## Scenario fixtures

The [CAS2 eligibility fixture](https://github.com/ministryofjustice/hmpps-single-accommodation-service-api/blob/main/query/src/test/resources/cas2-eligibility-scenarios.csv)
contains 19,250 rows.
The [CAS2 application fixture](https://github.com/ministryofjustice/hmpps-single-accommodation-service-api/blob/main/query/src/test/resources/cas2-application-scenarios.csv)
contains 560 rows. Both fixtures cover `upcomingOrStartable` and `notUpcomingOrStartable` CAS1 status groups.

Both scenario runners read the three PPC answer columns into `publicProtectionChecker`, expand the CAS1 status groups,
and exercise the real eligibility tree flows. Those flows consult the PPC tree when a new application is needed. The
fixtures contain the five valid PPC answer states; combinations with a follow-up answer that the PPC flow would not ask
have been removed. Expected status, URL and failure-reason columns are populated and asserted by the tests.

## Inputs that determine the outcome

These are the scenario columns that feed the tree and how the runner uses them:

| Scenario column                 | Test input                                                                                                                                                                                                                    |
|---------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `cas2ApplicationStatus`         | `cas2Application.application.submittedApplication.latestAssessmentStatus` (blank means no assessment status; `any` expands to every status)                                                                                   |
| `submittedAt`                   | `cas2Application.application.submittedApplication.submittedAt` (blank means the application has not been submitted)                                                                                                           |
| `markedAsArrived`               | `cas2Application.application.submittedApplication.markedAsArrived` (`TRUE` records an arrival)                                                                                                                                |
| `isEligible`                    | Shorthand for a passing (`TRUE`) or failing (`FALSE`) set of Stage 3 inputs; `FALSE` flags the current accommodation as CAS2                                                                                                  |
| `u18`                           | `dob` (`TRUE` is one day short of 18, `FALSE` is exactly 18, blank means not recorded)                                                                                                                                        |
| `tierScore`                     | `tierScore` (`B-C` expands to B and C; `NOT-B-OR-C` expands to A, D, E, F, G, `MISSING` and `NOT_SUPERVISED`)                                                                                                                 |
| `hasSexualOffenceRegistrations` | `sexualOffenceRegistrations`                                                                                                                                                                                                  |
| `cas1TreeStatus`                | Outcome override for the PPC-free CAS1 tree. `upcomingOrStartable` expands to `CAS1_UPCOMING`, `CAS1_NOT_STARTED` and `CAS1_APPLICATION_REJECTED`; `notUpcomingOrStartable` expands to all other statuses except `CAS1_HIDE`. |
| `isImminentRisk`                | `publicProtectionChecker.isImminentRisk` (blank means PPC answers were not submitted)                                                                                                                                         |
| `otherMeasuresReduceRisk`       | `publicProtectionChecker.otherMeasuresReduceRisk` (blank means this follow-up was not asked)                                                                                                                                  |
| `enhancedSupervisionNeeded`     | `publicProtectionChecker.enhancedSupervisionNeeded` (blank means this follow-up was not asked)                                                                                                                                |
| `currentAccommodationType`      | `currentAccommodation.type` and `currentAccommodationTypeEntity` (`HMP` is a prison, `A02` is CAS1, `A10`/`A11` are CAS2, `A17` is CAS3, anything else such as `A01A` is community; blank means no current accommodation)     |
| `currentAccommodationEndDate`   | `currentAccommodation.endDate`                                                                                                                                                                                                |
| `hasNextAccommodation`          | `nextAccommodations` (`TRUE` adds one next accommodation)                                                                                                                                                                     |
| `RiskLevel`                     | `roshLevel`                                                                                                                                                                                                                   |
| `referenceDate`                 | today, via the injected `Clock`                                                                                                                                                                                               |

The table below lists the values recorded in `cas2-eligibility-scenarios.csv` and `cas2-application-scenarios.csv`.
Update it when you add a scenario with a new value. _(blank)_ means the value is not recorded.

| Input field                     | Scenario file(s)                                                     | Values in the fixtures                                                                                                                                             |
|---------------------------------|----------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `referenceDate`                 | `cas2-eligibility-scenarios.csv`<br>`cas2-application-scenarios.csv` | `01/01/2025`                                                                                                                                                       |
| `RiskLevel`                     | `cas2-eligibility-scenarios.csv`                                     | _(blank)_, `HIGH`, `LOW`, `MEDIUM`, `VERY_HIGH`                                                                                                                    |
| `hasNextAccommodation`          | `cas2-eligibility-scenarios.csv`                                     | `FALSE`, `TRUE`                                                                                                                                                    |
| `u18`                           | `cas2-eligibility-scenarios.csv`                                     | _(blank)_, `FALSE`, `TRUE`                                                                                                                                         |
| `currentAccommodationType`      | `cas2-eligibility-scenarios.csv`                                     | _(blank)_, `A01A`, `A02`, `A10-A11`, `A17`, `HMP`                                                                                                                  |
| `currentAccommodationEndDate`   | `cas2-eligibility-scenarios.csv`<br>`cas2-application-scenarios.csv` | _(blank)_, `16/01/2025`, `17/01/2025`                                                                                                                              |
| `tierScore`                     | `cas2-eligibility-scenarios.csv`                                     | _(blank)_, `B-C`, `NOT-B-OR-C`                                                                                                                                     |
| `hasSexualOffenceRegistrations` | `cas2-eligibility-scenarios.csv`                                     | `FALSE`, `TRUE`                                                                                                                                                    |
| `cas1TreeStatus`                | `cas2-eligibility-scenarios.csv`<br>`cas2-application-scenarios.csv` | `upcomingOrStartable`, `notUpcomingOrStartable`                                                                                                                    |
| `isImminentRisk`                | both fixtures                                                        | _(blank)_, `FALSE`, `TRUE`                                                                                                                                         |
| `otherMeasuresReduceRisk`       | both fixtures                                                        | _(blank)_, `FALSE`, `TRUE`                                                                                                                                         |
| `enhancedSupervisionNeeded`     | both fixtures                                                        | _(blank)_, `FALSE`, `TRUE`                                                                                                                                         |
| `isEligible`                    | `cas2-application-scenarios.csv`                                     | `FALSE`, `TRUE`                                                                                                                                                    |
| `submittedAt`                   | `cas2-application-scenarios.csv`                                     | _(blank)_, `01/01/2025`                                                                                                                                            |
| `markedAsArrived`               | `cas2-application-scenarios.csv`                                     | `FALSE`, `TRUE`                                                                                                                                                    |
| `cas2ApplicationStatus`         | `cas2-application-scenarios.csv`                                     | _(blank)_, `awaitingArrival`, `awaitingDecision`, `cancelled`, `moreInfoRequested`, `offerAccepted`, `offerDeclined`, `onWaitingList`, `placeOffered`, `withdrawn` |
