# How the CAS3 rules graph determines a status

Date: 2026-12-23

## Purpose

This document explains how the CAS3 (Temporary accommodation) tree in the eligibility rules engine turns a person's data into one CAS3 status, and why the tree is ordered the way it is. The tree is built in `Cas3EligibilityTreeProvider`, whose service name is "Temporary accommodation". The interactive graph next to this panel is generated from that code, so the graph is always the source of truth for the exact shape.

## How to read the graph

- A **ruleset** node contains one or more rules. If any rule fails, evaluation follows the **FAIL** edge; otherwise it follows the **PASS** edge.
- **Naming:** a ruleset is named after what you need to pass it (for example "PASS if the person is not Male"). A rule is named after what makes it fail (for example `MaleRule` fails when the person is male). A ruleset and the rule inside it can therefore read as opposites; this is intentional.
- An **outcome** node ends evaluation with a fixed status, such as `CAS3_ARRIVED`.
- A **context updater** sets a provisional status, such as `CAS3_NOT_STARTED`, and evaluation continues. That provisional status is returned only if every later check passes.
- Some context updaters are terminal: they set the final status directly. `CAS3_UPCOMING` and the `CAS3_CANNOT_START_YET_*` statuses are set this way, replacing any provisional status.
- `CAS3_NOT_ELIGIBLE` is returned with the failure reason of the rule that failed. The `CAS3_CANNOT_START_YET_*` statuses keep the failure reasons of the DTR and CRS checks (`DTR_REFERRAL_EXPIRED`, `CRS_NOT_LIVE`). Every other status is returned without failure reasons.

Evaluation always starts at the top and stops at the first outcome it reaches, so **earlier checks take priority over later ones**.

## Evaluation order

The tree has five stages. Each stage only runs if the previous stage did not produce a status.

### Stage 1: is there a bedspace booking?

All booking data comes from `cas3Application.submittedApplication.latestBooking.status`. A booking with no status counts as no booking.

| Check | Data read | Result |
|---|---|---|
| No CAS3 application, no submitted application, no latest booking, or booking status not recorded | `cas3Application.submittedApplication.latestBooking.status` | go to Stage 2 |
| Booking status is `DEPARTED` or `CLOSED` | as above | set provisional `CAS3_NOT_STARTED_NEW`, go to Stage 3 |
| Otherwise | | continue below |

**Active booking** (status is not `DEPARTED` or `CLOSED`). The statuses are checked in this order:

| Booking status | Result |
|---|---|
| `CONFIRMED` | `CAS3_BOOKING_CONFIRMED` |
| `ARRIVED` | `CAS3_ARRIVED` |
| `PROVISIONAL` | `CAS3_BEDSPACE_OFFERED` |
| `NOT_MINUS_ARRIVED` | `CAS3_NOT_ARRIVED` |
| any other (in practice `CANCELLED`) | `CAS3_BOOKING_CANCELLED` |

**Why first:**

- **A booking is the most advanced piece of work.** If a bedspace has been offered, confirmed, arrived at, missed or cancelled, that booking is what the practitioner needs to see. The booking is checked before the assessment and application statuses, so an `ARRIVED` booking is shown even when the assessment is `CLOSED` (application scenario 5).
- **Active bookings are not re-checked for eligibility.** These outcomes end evaluation immediately. An ineligible person with a `PROVISIONAL` booking still gets `CAS3_BEDSPACE_OFFERED`. A `CANCELLED` booking also ends here, as `CAS3_BOOKING_CANCELLED`.
- **A finished booking means "start again".** `DEPARTED` and `CLOSED` bookings set `CAS3_NOT_STARTED_NEW`, but only if the person passes the later stages.

### Stage 2: what stage has the referral reached?

Stage 2 runs only when there is no booking status. The checks run in this order:

| Order | Check | Data read | Result |
|---|---|---|---|
| 1 | Assessment status is `CLOSED` | `cas3Application.submittedApplication.assessmentStatus` | set provisional `CAS3_NOT_STARTED_NEW`, go to Stage 3 |
| 2 | Assessment status is `REJECTED`, **or** there is no assessment status and the application status is `REJECTED` | `assessmentStatus`, `cas3Application.applicationStatus` | set provisional `CAS3_REJECTED`, go to Stage 3 |
| 3 | The application has been submitted (a submitted application exists) | `cas3Application.submittedApplication` | `CAS3_SUBMITTED` |
| 4 | A CAS3 application exists (so it is an `IN_PROGRESS` draft) | `cas3Application` | `CAS3_NOT_SUBMITTED` |
| 5 | No CAS3 application | | set provisional `CAS3_NOT_STARTED`, go to Stage 3 |

A CAS3 application has a submitted application for every status except `IN_PROGRESS`, so check 3 passes for `SUBMITTED`, `REQUESTED_FURTHER_INFORMATION` and `REJECTED` applications that reach it.

**Why:**

- **Closed or rejected referrals are checked before "submitted".** Both mean the existing referral cannot progress, so the practitioner needs to start a new one. Checking them first stops a dead referral from being shown as `CAS3_SUBMITTED`.
- **Assessment status is always prioritised before application status.** The assessment is the later stage of a referral, so whenever an assessment status exists it decides the outcome and the application status is ignored. The application status is used only when there is no assessment. For example, an application with status `REJECTED` but an `IN_REVIEW` assessment is shown as `CAS3_SUBMITTED` (application scenario 12).
- **Submitted referrals are not re-checked for eligibility.** `CAS3_SUBMITTED` ends evaluation immediately, so live work is not hidden behind `CAS3_NOT_ELIGIBLE`.
- **A draft is treated as in-flight work.** An `IN_PROGRESS` application ends evaluation with `CAS3_NOT_SUBMITTED`, so the practitioner is shown a link to finish it. Eligibility, the DTR and CRS checks and timing are not checked (application scenarios 2 and 1377).
- **Every provisional status means "do something new".** That might be starting or re-referring. Asking someone to do that is only correct if they are eligible, can start, and the timing is right. Stages 3 to 5 decide that.

### Stage 3: is the person eligible for CAS3?

Stage 3 is reached only with a provisional status of `CAS3_NOT_STARTED`, `CAS3_NOT_STARTED_NEW` or `CAS3_REJECTED`. Missing PPC answers return `CAS3_NOT_ELIGIBLE` only when the PPC-free CAS1 tree says a new CAS1 application could be started. If CAS1 would not be startable, CAS3 continues without PPC answers. When answers are present, the enhanced-supervision check runs before the other eligibility checks:

| Order | Check | Data read | Result or next step |
|---|---|---|---|
| 1a | PPC answers have been submitted | `publicProtectionChecker` | If present (PASS), go to step 2; if missing (FAIL), go to step 1b |
| 1b | A CAS1 application could not be started: PPC-free CAS1 status (`Cas1TreeStatus`) is not `UPCOMING`, `NOT_STARTED` or `APPLICATION_REJECTED`. Uses `Cas1StatusNotUpcomingOrStartableRule` wrapped in `InvertedRule` | PPC-free CAS1 tree (`Cas1TreeProvider.treeIgnoringPpc()`) | If not startable (PASS), go to the current accommodation check (step 3); otherwise `CAS3_NOT_ELIGIBLE` with `CAS1_STARTABLE` |
| 2 | For completed answers, the PPC outcome does not require enhanced supervision | PPC decision tree | On failure, `CAS3_NOT_ELIGIBLE` with `PPC_ENHANCED_SUPERVISION_REQUIRED`; otherwise go to step 3 |
| 3 | Current accommodation is a prison, CAS1 or CAS2 | `currentAccommodationTypeEntity.isPrison`, `.isCas1`, `.isCas2` | `CAS3_NOT_ELIGIBLE` with `INVALID_CURRENT_ACCOMMODATION_TYPE`; otherwise go to Stage 4 |

**Why:**

- **PPC is conditional.** A new CAS3 referral is blocked by missing PPC answers only when CAS1 would otherwise allow a new application (`CAS1_UPCOMING`, `CAS1_NOT_STARTED` or `CAS1_APPLICATION_REJECTED` in the PPC-free tree). If CAS1 is not startable, CAS3 skips PPC checks and continues its own eligibility rules. With completed answers, `PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION` makes the person ineligible; other completed outcomes continue. Drafts, submitted referrals and active bookings bypass these checks because they do not need a new referral.
- **Current accommodation.** The tree only offers CAS3 to people currently in prison, CAS1 or CAS2 accommodation. Anyone else, including someone with no recorded accommodation type or already in CAS3, fails this check.
- **Current accommodation is the only service eligibility check.** The tree does not check next accommodation or ROSH level for CAS3.
- **Eligibility comes before the DTR and CRS checks.** An ineligible person sees "not eligible", rather than being asked to submit a DTR or CRS referral for a service they cannot use (scenario 4936 in the eligibility CSV, with current accommodation that is not a prison, CAS1 or CAS2, an expired DTR and a withdrawn CRS referral, returns `INVALID_CURRENT_ACCOMMODATION_TYPE` only).

### Stage 4: can a referral be started yet?

| Check | Data read | Failure reason |
|---|---|---|
| A Duty to Refer (DTR) was submitted 26 weeks ago or less. A missing DTR or submission date fails | `dutyToRefer.submission.submissionDate`, today | `DTR_REFERRAL_EXPIRED` |
| There is a CRS referral with status `LIVE`. A missing referral fails | `commissionedRehabilitativeServices.status` | `CRS_NOT_LIVE` |

Both checks are in one ruleset, so both are always evaluated. If both pass, go to Stage 5. If either fails, the tree checks the person's sex (`sex`) and returns a "cannot start yet" status based on which checks failed:

| Failed checks | Sex is `M` | Any other value, including not recorded |
|---|---|---|
| DTR and CRS | `CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS_ACCOMMODATION` | `CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS` |
| CRS only | `CAS3_CANNOT_START_YET_SUBMIT_CRS_ACCOMMODATION` | `CAS3_CANNOT_START_YET_SUBMIT_CRS` |
| DTR only | `CAS3_CANNOT_START_YET_SUBMIT_DTR` | `CAS3_CANNOT_START_YET_SUBMIT_DTR` |

**Why:**

- **Prerequisites after eligibility.** These checks only matter for someone who is eligible. They tell the practitioner which prerequisite is missing before a CAS3 referral can start.
- **Both failures are reported together.** Because the DTR and CRS checks run in the same ruleset, the practitioner sees everything that is missing in one go rather than one item at a time.
- **The status depends on sex.** For male people, the CRS-related statuses are the `_ACCOMMODATION` variants. There is no male-specific variant for a DTR-only failure, so both branches return `CAS3_CANNOT_START_YET_SUBMIT_DTR`. Unknown sex follows the non-male branch.
- **The "cannot start" status replaces the provisional status.** This applies to every provisional status, including `CAS3_REJECTED`. It also takes priority over the timing check in Stage 5 (scenario 4731 in the eligibility CSV: a male prisoner with no DTR or CRS referral and an end date 16 days away gets `CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS_ACCOMMODATION`, not `CAS3_UPCOMING`).

### Stage 5: is it too early to act?

| Check | Data read | Result |
|---|---|---|
| Current accommodation end date is more than 15 days after today | `currentAccommodation.endDate`, today | `CAS3_UPCOMING`, with an action start date of the end date minus 15 days |
| Within 15 days, or no end date | | the provisional status from Stage 1 or Stage 2 |

**Why:**

- **Timing is checked last.** Timing only matters for someone who is eligible and can start a referral. An ineligible person should see "not eligible", and someone missing a DTR or CRS referral should see what to submit, not "come back later".
- **It also applies to rejected and closed referrals.** The practitioner is not expected to re-refer yet, so `CAS3_UPCOMING` replaces the provisional status. It also tells them when to come back. A draft never reaches this stage, so it is never shown as `CAS3_UPCOMING`.
- **Missing end date counts as within 15 days.** This is a fail-open choice: the practitioner is shown the action rather than told to wait indefinitely.

## Status summary

| Status | Reached when |
|---|---|
| `CAS3_BOOKING_CONFIRMED` | Booking `CONFIRMED` (Stage 1) |
| `CAS3_ARRIVED` | Booking `ARRIVED` (Stage 1) |
| `CAS3_BEDSPACE_OFFERED` | Booking `PROVISIONAL` (Stage 1) |
| `CAS3_NOT_ARRIVED` | Booking `NOT_MINUS_ARRIVED` (Stage 1) |
| `CAS3_BOOKING_CANCELLED` | Any other active booking status, in practice `CANCELLED` (Stage 1) |
| `CAS3_SUBMITTED` | No booking, assessment not `CLOSED` or rejected, application submitted (Stage 2) |
| `CAS3_NOT_SUBMITTED` | No booking, application `IN_PROGRESS` (draft) (Stage 2); eligibility, DTR, CRS and timing are not checked |
| `CAS3_NOT_STARTED_NEW` | Booking `DEPARTED` or `CLOSED`, or no booking and assessment `CLOSED`; eligible, prerequisites met and within 15 days |
| `CAS3_REJECTED` | No booking and the referral was rejected; eligible, prerequisites met and within 15 days |
| `CAS3_NOT_STARTED` | No CAS3 application; eligible, prerequisites met and within 15 days |
| `CAS3_UPCOMING` | Eligible and prerequisites are met, but accommodation ends more than 15 days away |
| `CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS_ACCOMMODATION` | A provisional status passed Stage 3 eligibility, but both DTR and CRS checks failed and sex is `M` |
| `CAS3_CANNOT_START_YET_SUBMIT_DTR_CRS` | As above, but sex is not `M` or not recorded |
| `CAS3_CANNOT_START_YET_SUBMIT_CRS_ACCOMMODATION` | A provisional status passed Stage 3 eligibility, but only the CRS check failed and sex is `M` |
| `CAS3_CANNOT_START_YET_SUBMIT_CRS` | As above, but sex is not `M` or not recorded |
| `CAS3_CANNOT_START_YET_SUBMIT_DTR` | A provisional status passed Stage 3 eligibility, but only the DTR check failed (any sex) |
| `CAS3_NOT_ELIGIBLE` | Would be a provisional status, but the enhanced supervision check or the current accommodation check failed (Stage 3) |
| `CAS3_NOT_ELIGIBLE` | Would be a provisional status, PPC answers are missing, and the PPC-free CAS1 tree says CAS1 could be started (`CAS1_STARTABLE`) |

## Scenario fixtures

The [CAS3 eligibility fixture](https://github.com/ministryofjustice/hmpps-single-accommodation-service-api/blob/main/query/src/test/resources/cas3-eligibility-scenarios.csv) contains 3,510 rows. The [CAS3 application fixture](https://github.com/ministryofjustice/hmpps-single-accommodation-service-api/blob/main/query/src/test/resources/cas3-application-scenarios.csv) contains 15,000 rows. Test case IDs were kept when rows were removed, so the eligibility fixture IDs have gaps. Both contain the five valid PPC answer states; combinations with a follow-up answer that the PPC flow would not ask have been removed. Expected status, URL and failure-reason columns are populated and asserted by the tests.

Each fixture has rows for both `upcomingOrStartable` and `notUpcomingOrStartable`. The first represents `CAS1_UPCOMING`, `CAS1_NOT_STARTED` and `CAS1_APPLICATION_REJECTED`; the second represents every other CAS1 status, including `CAS1_NOT_ELIGIBLE`. The scenario runners expand these groups, map the PPC answer columns into `publicProtectionChecker`, and exercise the real CAS3 tree, which consults the PPC tree when a new referral is needed. The PPC-free CAS1 tree is replaced by a stub that returns each expanded CAS1 status.

The application fixture combines each PPC answer state with each of the 125 application, assessment and booking status combinations it covers (bookings appear only alongside an assessment status). It shows that closed or rejected referrals and departed or closed bookings go through the PPC checks, while drafts, submitted referrals and active bookings bypass them.

## Inputs that determine the outcome

These are the scenario columns that feed the tree. Each maps to the `DomainData` field it populates:

| Scenario column | `DomainData` field |
|---|---|
| `cas3ApplicationStatus` | `cas3Application.applicationStatus` (blank means no application; any status other than `IN_PROGRESS` also creates `cas3Application.submittedApplication`) |
| `cas3AssessmentStatus` | `cas3Application.submittedApplication.assessmentStatus` (blank means no assessment) |
| `cas3BookingStatus` | `cas3Application.submittedApplication.latestBooking.status` (blank means no booking) |
| `isEligible` | `currentAccommodationTypeEntity` and `currentAccommodation.type`: `TRUE` is a prison (`HMP`), which passes Stage 3; `FALSE` is CAS3 accommodation, which fails it |
| `isStarted` | `commissionedRehabilitativeServices.status`: `TRUE` is `LIVE`, `FALSE` is `WITHDRAWN` |
| `currentAccommodationType` | `currentAccommodationTypeEntity` and `currentAccommodation.type` (`HMP` is a prison, `A02` is CAS1, `A10-A11` runs once each for the CAS2 types `A10` and `A11`, `notPrisonCas1OrCas2` runs once for each type that is none of these, blank means no current accommodation) |
| `currentAccommodationEndDate` | `currentAccommodation.endDate` |
| `dtrSubmissionDate` | `dutyToRefer.submission.submissionDate` (blank means no DTR) |
| `crsStatus` | `commissionedRehabilitativeServices.status` (blank means no CRS referral) |
| `sexCode` | `sex` (`notM` runs once each for `N`, `F` and `NS`; blank means not recorded) |
| `isImminentRisk` | `publicProtectionChecker.isImminentRisk` (blank means PPC answers were not submitted) |
| `otherMeasuresReduceRisk` | `publicProtectionChecker.otherMeasuresReduceRisk` (blank means this follow-up was not asked) |
| `enhancedSupervisionNeeded` | `publicProtectionChecker.enhancedSupervisionNeeded` (blank means this follow-up was not asked) |
| `referenceDate` | today, via the injected `Clock` |

Both runners always pass a `LOW` ROSH level and no next accommodation. The tree does not read either. The application runner also always passes sex `M` and a DTR submitted on the reference date, so in that fixture only the CRS check can fail Stage 4 (`CAS3_CANNOT_START_YET_SUBMIT_CRS_ACCOMMODATION`).

The table below lists the values in `cas3-eligibility-scenarios.csv` and `cas3-application-scenarios.csv`. Update it when you add a scenario with a new value. _(blank)_ means the value is not recorded.

| Input field | Scenario file(s) | Values in the fixtures |
|---|---|---|
| `referenceDate` | `cas3-eligibility-scenarios.csv`<br>`cas3-application-scenarios.csv` | `01/01/2025` |
| `cas1TreeStatus` | `cas3-eligibility-scenarios.csv`<br>`cas3-application-scenarios.csv` | `upcomingOrStartable`, `notUpcomingOrStartable` |
| `currentAccommodationType` | `cas3-eligibility-scenarios.csv` | _(blank)_, `A02`, `A10-A11`, `HMP`, `notPrisonCas1OrCas2` |
| `currentAccommodationEndDate` | `cas3-eligibility-scenarios.csv`<br>`cas3-application-scenarios.csv` | _(blank)_, `16/01/2025`, `17/01/2025` |
| `dtrSubmissionDate` | `cas3-eligibility-scenarios.csv` | _(blank)_, `02/07/2024`, `03/07/2024` |
| `crsStatus` | `cas3-eligibility-scenarios.csv` | _(blank)_, `LIVE`, `WITHDRAWN` |
| `sexCode` | `cas3-eligibility-scenarios.csv` | _(blank)_, `M`, `notM` |
| `isImminentRisk` | both fixtures | _(blank)_, `false`, `true` |
| `otherMeasuresReduceRisk` | both fixtures | _(blank)_, `false`, `true` |
| `enhancedSupervisionNeeded` | both fixtures | _(blank)_, `false`, `true` |
| `isEligible` | `cas3-application-scenarios.csv` | `FALSE`, `TRUE` |
| `isStarted` | `cas3-application-scenarios.csv` | `FALSE`, `TRUE` |
| `cas3ApplicationStatus` | `cas3-application-scenarios.csv` | _(blank)_, `IN_PROGRESS`, `REJECTED`, `REQUESTED_FURTHER_INFORMATION`, `SUBMITTED` |
| `cas3AssessmentStatus` | `cas3-application-scenarios.csv` | _(blank)_, `CLOSED`, `IN_REVIEW`, `READY_TO_PLACE`, `REJECTED`, `UNALLOCATED` |
| `cas3BookingStatus` | `cas3-application-scenarios.csv` | _(blank)_, `ARRIVED`, `CANCELLED`, `CLOSED`, `CONFIRMED`, `DEPARTED`, `NOT_MINUS_ARRIVED`, `PROVISIONAL` |
