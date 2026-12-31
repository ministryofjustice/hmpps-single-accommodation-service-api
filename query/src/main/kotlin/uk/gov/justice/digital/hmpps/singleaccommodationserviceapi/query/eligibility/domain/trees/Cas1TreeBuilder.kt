package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas1RejectedContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas1StartContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas1UpcomingContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1ApplicationNotInflightRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1ApplicationNotRejectedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1ApplicationSubmittedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1ArrivedPlacementRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1CancelledPlacementRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1DepartedPlacementRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1MoreInfoRequestedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1NoActiveApplicationRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1NoPlacementRequestSubmittedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1NoRequestForPlacementRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1PendingPlacementRequestRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1PlacementNotActiveRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1PlacementPresentRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1RejectedRequestRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1RequestForPlacementExpiredRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1WithdrawnRequestRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.LeavingOutside28WeeksRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.inverted
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class Cas1TreeBuilder(
  @param:Qualifier("defaultRulesEngine")
  private val engine: RulesEngine,
  private val cas1UpcomingContextUpdater: Cas1UpcomingContextUpdater,
  private val cas1RejectedContextUpdater: Cas1RejectedContextUpdater,
  private val cas1StartContextUpdater: Cas1StartContextUpdater,
  private val leavingOutside28Weeks: LeavingOutside28WeeksRule,
  private val cas1EligibilityTreeProvider: Cas1EligibilityTreeProvider,
  private val applicationNotRejected: Cas1ApplicationNotRejectedRule,
  private val moreInfoRequested: Cas1MoreInfoRequestedRule,
  private val pendingPlacementRequest: Cas1PendingPlacementRequestRule,
  private val applicationSubmitted: Cas1ApplicationSubmittedRule,
  private val applicationNotInflight: Cas1ApplicationNotInflightRule,
  private val withdrawnRequest: Cas1WithdrawnRequestRule,
  private val rejectedRequest: Cas1RejectedRequestRule,
  private val noRequestForPlacement: Cas1NoRequestForPlacementRule,
  private val cancelledPlacement: Cas1CancelledPlacementRule,
  private val departedPlacement: Cas1DepartedPlacementRule,
  private val requestForPlacementExpired: Cas1RequestForPlacementExpiredRule,
  private val noActiveApplication: Cas1NoActiveApplicationRule,
  private val placementPresent: Cas1PlacementPresentRule,
  private val noPlacementRequestSubmitted: Cas1NoPlacementRequestSubmittedRule,
  private val arrivedPlacement: Cas1ArrivedPlacementRule,
  private val placementNotActive: Cas1PlacementNotActiveRule,
) {

  @Suppress("LongMethod")
  fun build(
    treeInfo: EligibilityTreeInfo,
    ppcRules: List<Rule<DomainData>>? = null,
  ): DecisionNode<DomainData, Cas1TreeStatus> {
    val builder = DecisionTreeBuilder<DomainData, Cas1TreeStatus>(engine, treeInfo)

    val confirmed = builder.confirmed()
    val notEligible = builder.outcome(Cas1TreeStatus.NOT_ELIGIBLE)
    val placementBooked = builder.outcome(Cas1TreeStatus.PLACEMENT_BOOKED)
    val arrived = builder.outcome(Cas1TreeStatus.ARRIVED)
    val placementCancelled = builder.outcome(Cas1TreeStatus.PLACEMENT_CANCELLED)
    val placementRequestNotStarted = builder.outcome(Cas1TreeStatus.PLACEMENT_REQUEST_NOT_STARTED)
    val notArrived = builder.outcome(Cas1TreeStatus.NOT_ARRIVED)
    val rejectedRequestOutcome = builder.outcome(Cas1TreeStatus.PLACEMENT_REQUEST_REJECTED)
    val withdrawnRequestOutcome = builder.outcome(Cas1TreeStatus.PLACEMENT_REQUEST_WITHDRAWN)
    val placementRequestSubmitted = builder.outcome(Cas1TreeStatus.PLACEMENT_REQUEST_SUBMITTED)
    val placementRequestNotSubmitted = builder.outcome(Cas1TreeStatus.PLACEMENT_REQUEST_NOT_SUBMITTED)
    val applicationSubmittedOutcome = builder.outcome(Cas1TreeStatus.SUBMITTED)
    val infoRequested = builder.outcome(Cas1TreeStatus.INFO_REQUESTED)
    val notSubmitted = builder.outcome(Cas1TreeStatus.NOT_SUBMITTED)

    val leavingWithin28WeeksRuleSetNode = builder
      .ruleSet("PASS if the leaving date is missing or within 28 weeks of today", leavingOutside28Weeks)
      .onPass(confirmed)
      .onFail(confirmed).applyContextUpdaterOnFailure(cas1UpcomingContextUpdater)
      .build()

    val cas1EligibilitySubtree = builder
      .subtree(cas1EligibilityTreeProvider, DomainData::toCas1EligibilityInput, callSiteKey = "after_ppc_checks")
      .on(Cas1EligibilityTreeStatus.ELIGIBLE, leavingWithin28WeeksRuleSetNode)
      .on(Cas1EligibilityTreeStatus.NOT_ELIGIBLE, notEligible)
      .build()

    val startableEntryNode = if (ppcRules != null) {
      builder
        .ruleSet(
          "PASS if PPC are not needed or enhanced supervision is required",
          *ppcRules.toTypedArray(),
        )
        .onPass(cas1EligibilitySubtree)
        .onFail(notEligible)
        .build()
    } else {
      cas1EligibilitySubtree
    }

    val cas1ApplicationRejectedRuleSetNode = builder
      .ruleSet(
        "PASS if the CAS1 application status is 'Rejected'",
        applicationNotRejected,
      )
      .onPass(startableEntryNode).applyContextUpdaterOnPass(cas1RejectedContextUpdater)
      .onFail(startableEntryNode).applyContextUpdaterOnFailure(cas1StartContextUpdater)
      .build()

    val cas1MoreInfoNotRequestedRuleSetNode = builder
      .ruleSet("PASS if the CAS1 application status is not 'Requested further information'", moreInfoRequested)
      .onPass(applicationSubmittedOutcome)
      .onFail(infoRequested)
      .build()

    val cas1NotPendingPlacementRequestRuleSetNode = builder
      .ruleSet("PASS if the CAS1 application status is not 'Pending placement request'", pendingPlacementRequest)
      .onPass(cas1MoreInfoNotRequestedRuleSetNode)
      .onFail(placementRequestNotSubmitted)
      .build()

    val cas1ApplicationNotSubmittedRuleSetNode = builder
      .ruleSet("PASS if the CAS1 application has not been submitted", applicationSubmitted)
      .onPass(notSubmitted)
      .onFail(cas1NotPendingPlacementRequestRuleSetNode)
      .build()

    val cas1ApplicationInflightRuleSetNode = builder
      .ruleSet("PASS if the CAS1 application is in-flight", applicationNotInflight)
      .onPass(cas1ApplicationNotSubmittedRuleSetNode)
      .onFail(cas1ApplicationRejectedRuleSetNode)
      .build()

    val cas1NotWithdrawnRequestRuleSetNode = builder
      .ruleSet("PASS if the CAS1 request for placement status is not withdrawn", withdrawnRequest)
      .onPass(placementRequestNotSubmitted)
      .onFail(withdrawnRequestOutcome)
      .build()

    val cas1NotRejectedRequestRuleSetNode = builder
      .ruleSet("PASS if the CAS1 request for placement status is not rejected", rejectedRequest)
      .onPass(cas1NotWithdrawnRequestRuleSetNode)
      .onFail(rejectedRequestOutcome)
      .build()

    val cas1RequestForPlacementRuleSetNode = builder
      .ruleSet("PASS if there is a CAS1 request for placement status", noRequestForPlacement)
      .onPass(cas1NotRejectedRequestRuleSetNode)
      .onFail(cas1ApplicationInflightRuleSetNode)
      .build()

    val cas1NotCancelledPlacementRuleSetNode = builder
      .ruleSet("PASS if the CAS1 placement status is not cancelled", cancelledPlacement)
      .onPass(notArrived)
      .onFail(placementCancelled)
      .build()

    val cas1NotDepartedPlacementRuleSetNode = builder
      .ruleSet("PASS if the CAS1 placement status is not departed", departedPlacement)
      .onPass(cas1NotCancelledPlacementRuleSetNode)
      .onFail(placementRequestNotStarted)
      .build()

    val cas1PlacementRuleSetNode = builder
      .ruleSet(
        "PASS if there is a CAS1 placement",
        placementPresent.inverted(description = "FAIL if there is no CAS1 placement"),
      )
      .onPass(cas1NotDepartedPlacementRuleSetNode)
      .onFail(cas1RequestForPlacementRuleSetNode)
      .build()

    val cas1RequestForPlacementNotExpiredRuleSetNode = builder
      .ruleSet("PASS if there is an unexpired CAS1 request for placement", requestForPlacementExpired)
      .onPass(cas1PlacementRuleSetNode)
      .onFail(cas1ApplicationInflightRuleSetNode)
      .build()

    val cas1ActiveApplicationPresentRuleSetNode = builder
      .ruleSet("PASS if there is an active CAS1 application", noActiveApplication)
      .onPass(cas1RequestForPlacementNotExpiredRuleSetNode)
      .onFail(startableEntryNode).applyContextUpdaterOnFailure(cas1StartContextUpdater)
      .build()

    val cas1SubmittedRequestWithoutPlacementRuleSetNode = builder
      .ruleSet(
        "PASS if there is a submitted CAS1 request for placement without a placement",
        placementPresent,
        noPlacementRequestSubmitted,
      )
      .onPass(placementRequestSubmitted)
      .onFail(cas1ActiveApplicationPresentRuleSetNode)
      .build()

    val cas1NotArrivedPlacementRuleSetNode = builder
      .ruleSet("PASS if the CAS1 placement status is not arrived", arrivedPlacement)
      .onPass(placementBooked)
      .onFail(arrived)
      .build()

    return builder
      .ruleSet(
        "PASS if the CAS1 placement status is arrived or upcoming",
        placementNotActive,
      )
      .onPass(cas1NotArrivedPlacementRuleSetNode)
      .onFail(cas1SubmittedRequestWithoutPlacementRuleSetNode)
      .build()
  }
}
