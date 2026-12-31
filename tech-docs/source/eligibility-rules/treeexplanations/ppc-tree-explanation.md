# How the PPC rules graph determines a status

Date: 2026-12-23

## Purpose

This document explains how the PPC (Public protection checker) tree in the eligibility rules engine turns a person's data into one PPC status, and why the tree is ordered the way it is. The tree is built in `PpcEligibilityTreeProvider`; the interactive graph next to this panel is generated from that code, so the graph is always the source of truth for the exact shape.

## How to read the graph

- A **ruleset** node contains zero or more rules. If any rule fails, evaluation follows the **FAIL** edge; otherwise it follows the **PASS** edge. A ruleset with no rules always passes.
- **Naming:** a ruleset is named after what you need to pass it (for example "PASS if the person is not Male"). A rule is named after what makes it fail (for example `MaleRule` fails when the person is male). A ruleset and the rule inside it can therefore read as opposites; this is intentional.
- An **outcome** node ends evaluation with a fixed status, such as `PPC_NOT_STARTED`.
- This tree has no context updaters. It starts with no provisional status, and every path ends at an outcome node.
- The tree uses `PPC_NOT_ELIGIBLE` when the checker should not be shown. Only `PPC_NOT_ELIGIBLE` has failure reasons (`NOT_IN_PRISON` or `CAS1_NOT_STARTABLE`); every other PPC result has an empty list.

Evaluation always starts at the top and stops at the first outcome it reaches, so **earlier checks take priority over later ones**.

## Evaluation order

The tree has three stages. Stage 3 takes one of two branches depending on the result of Stage 2.

### Stage 1: is the person in prison?

| Check | Data read | Result |
|---|---|---|
| Current accommodation is a prison | `currentAccommodationTypeEntity.isPrison` | go to Stage 2 |
| Any other current accommodation, or none | `currentAccommodationTypeEntity.isPrison` | `PPC_NOT_ELIGIBLE` with `NOT_IN_PRISON` |

**Why first:** the checker supports a CAS1 referral, and CAS1 is only offered to people in prison (the CAS1 eligibility checks use the same `CurrentAccommodationNotPrisonRule`). For anyone else the checker is not relevant, so the tree stops before reading any answers. Submitted answers are not shown as a completed status for someone who is not in prison.

### Stage 2: have the checker answers been submitted?

| Check | Data read | Result |
|---|---|---|
| PPC answers are present (not null) | `publicProtectionChecker` | go to Stage 3a |
| No PPC answers | `publicProtectionChecker` | The rule fails with `NO_PPC_ANSWERS` and evaluation continues at Stage 3b. This reason is replaced by the Stage 3b result, so PPC outcomes never expose it. |

**Why next:** once the answers exist, they alone decide the result. Until they exist, there is nothing to say about whether public protection is needed; the only question is whether the checker still has to be completed. Once they exist, the result is always a "completed" status.

### Stage 3a: do the answers identify a public protection need?

Reached only when answers are present. The tree evaluates the answers in order and stops as soon as it reaches an outcome:

| Check | Data read | Result |
|---|---|---|
| No imminent risk | `publicProtectionChecker.isImminentRisk` | `PPC_COMPLETED_PUBLIC_PROTECTION_NOT_REQUIRED` |
| Imminent risk, but other measures reduce it | `publicProtectionChecker.otherMeasuresReduceRisk` | `PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED_OTHER_MEASURES` |
| Imminent risk, other measures do not reduce it, and enhanced supervision is needed | `publicProtectionChecker.enhancedSupervisionNeeded` | `PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION` |
| Imminent risk, other measures do not reduce it, and enhanced supervision is not needed | `publicProtectionChecker.enhancedSupervisionNeeded` | `PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED_OTHER_MEASURES` |

**Why:**

- **Earlier answers determine which later answers are needed.** The other-measures answer is read only when there is imminent risk; enhanced supervision is read only when other measures do not reduce that risk.
- **Follow-up answers can be null.** The scenario fixture uses only valid answer combinations. If a required follow-up is null when its rule is reached, the current tree throws rather than returning a status.
- **CAS2 and CAS3 conditionally require the checker.** On paths that need a new application or referral, they act on the PPC status directly: `PPC_NOT_STARTED` returns `CAS2_NOT_ELIGIBLE` or `CAS3_NOT_ELIGIBLE` with `NO_PPC_ANSWERS`, and `PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION` returns it with `PPC_ENHANCED_SUPERVISION_REQUIRED`. Every other status continues to their own eligibility rules. Because the PPC tree returns `PPC_NOT_ELIGIBLE` for anyone not in prison, these checks only block people in prison.

### Stage 3b: must the checker be completed?

Reached only when there are no answers. The CAS1-startable ruleset uses `Cas1StatusNotUpcomingOrStartableRule` to evaluate the CAS1 tree **with its PPC stage skipped** (`Cas1TreeProvider.treeIgnoringPpc()`) against the same data. It passes only for `CAS1_UPCOMING`, `CAS1_NOT_STARTED` or `CAS1_APPLICATION_REJECTED`, which are the statuses where a CAS1 application could be started.

| Check | Data read | Result |
|---|---|---|
| CAS1 tree, ignoring PPC, gives `CAS1_UPCOMING`, `CAS1_NOT_STARTED` or `CAS1_APPLICATION_REJECTED` | everything the CAS1 tree reads (see the CAS1 tree explanation) | `PPC_NOT_STARTED` |
| CAS1 tree, ignoring PPC, gives any other status | as above | The rule fails with `CAS1_NOT_STARTABLE`; the tree returns `PPC_NOT_ELIGIBLE` with `CAS1_NOT_STARTABLE` |

**Why:**

- **The final CAS1 status is used, not the provisional one.** The CAS1 tree sets "not started" and "application rejected" as provisional statuses and then checks eligibility and timing. `CAS1_UPCOMING` also passes the ruleset; `CAS1_NOT_ELIGIBLE` does not.
- **The CAS1 PPC stage is skipped.** When a path reaches the PPC stage without answers, the full CAS1 tree returns `CAS1_NOT_ELIGIBLE`, masking whether a new CAS1 application could be started. The PPC-free variant is built by the same `Cas1TreeProvider.build(applyPpcChecks)` wiring, with `applyPpcChecks = false`, so the startable paths go straight to the CAS1 eligibility checks subtree (`Cas1EligibilityTreeProvider`) and then the timing check. It can still return `CAS1_NOT_ELIGIBLE` when a check in that subtree fails; that status is not startable, so the rule fails with `CAS1_NOT_STARTABLE` and the tree returns `PPC_NOT_ELIGIBLE`. A person who is otherwise eligible for CAS1 is prompted to complete the PPC (`PPC_NOT_STARTED`) while CAS1 itself shows `CAS1_NOT_ELIGIBLE`.
- **The variant is not a separate graph.** The graph shows the full CAS1 tree. The shared `Cas1StatusNotUpcomingOrStartableRule` evaluates the PPC-free variant internally.
- **CAS2 and CAS3 do not trigger the PPC prompt.** Their own new-work paths return `CAS2_NOT_ELIGIBLE` or `CAS3_NOT_ELIGIBLE` with `NO_PPC_ANSWERS` only when this tree returns `PPC_NOT_STARTED`, using `PpcStatusNotStartedRule`. When the PPC tree returns `PPC_NOT_ELIGIBLE`, they continue their normal eligibility checks without PPC answers.
- **`CAS1_PLACEMENT_REQUEST_REJECTED` does not count.** That status means the application was accepted but a placement request was rejected; a new application is not needed.

## Status summary

| Status | Reached when |
|---|---|
| `PPC_NOT_STARTED` | In prison, no PPC answers and the CAS1 status, ignoring PPC, is `CAS1_UPCOMING`, `CAS1_NOT_STARTED` or `CAS1_APPLICATION_REJECTED` |
| `PPC_NOT_ELIGIBLE` | Not in prison (`NOT_IN_PRISON`), or in prison with no PPC answers and the CAS1 status, ignoring PPC, is anything else (`CAS1_NOT_STARTABLE`) |
| `PPC_COMPLETED_PUBLIC_PROTECTION_NOT_REQUIRED` | In prison, answers present and imminent risk is `false` |
| `PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED_OTHER_MEASURES` | In prison, imminent risk is `true` and either other measures reduce risk or enhanced supervision is not needed |
| `PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION` | In prison, imminent risk is `true`, other measures do not reduce risk, and enhanced supervision is needed |

`PPC_UPSTREAM_ERROR` also exists for PPC but is not produced by this tree.

## Scenario fixtures

The scenarios used to exercise this tree are in the [PPC eligibility scenarios](https://github.com/ministryofjustice/hmpps-single-accommodation-service-api/blob/main/query/src/test/resources/ppc-eligibility-scenarios.csv).

The matrix stubs the CAS1 result ignoring PPC so it can exercise every PPC branch with every CAS1 status, including `CAS1_NOT_ELIGIBLE`. Each row's `expectedFailureReasons` column is `CAS1_NOT_STARTABLE` for `PPC_NOT_ELIGIBLE` and blank otherwise.

## Inputs that determine the outcome

The fixture crosses each of the five valid PPC answer combinations with every `Cas1TreeStatus`. The test substitutes the selected CAS1 result while evaluating the real PPC rules and tree:

| Scenario column | `DomainData` field |
|---|---|
| `isImminentRisk` | `publicProtectionChecker.isImminentRisk` (all three blank means no PPC answers) |
| `otherMeasuresReduceRisk` | `publicProtectionChecker.otherMeasuresReduceRisk` |
| `enhancedSupervisionNeeded` | `publicProtectionChecker.enhancedSupervisionNeeded` |
| `cas1TreeStatus` | Stubbed result of the CAS1 tree with its PPC stage skipped, written as the API status name (the `Cas1TreeStatus` name with a `CAS1_` prefix) |

The table below lists every value the scenarios in `ppc-eligibility-scenarios.csv` exercise. Update it when you add a scenario with a new value. _(blank)_ means the value is not recorded.

| Input field | Scenario file(s) | Values exercised by scenarios |
|---|---|---|
| `isImminentRisk` | `ppc-eligibility-scenarios.csv` | _(blank)_, `false`, `true` |
| `otherMeasuresReduceRisk` | `ppc-eligibility-scenarios.csv` | _(blank)_, `false`, `true` |
| `enhancedSupervisionNeeded` | `ppc-eligibility-scenarios.csv` | _(blank)_, `false`, `true` |
| `cas1TreeStatus` | `ppc-eligibility-scenarios.csv` | Every `Cas1TreeStatus` |
