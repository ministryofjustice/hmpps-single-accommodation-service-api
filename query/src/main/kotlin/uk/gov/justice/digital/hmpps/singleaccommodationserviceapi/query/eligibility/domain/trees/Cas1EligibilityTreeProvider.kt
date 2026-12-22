package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1RequestForPlacementStatus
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
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1NoPlacementRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1NoRequestForPlacementRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1PendingPlacementRequestRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1PlacementNotActiveRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1PlacementPresentRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1RejectedRequestRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1RequestForPlacementExpiredRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1WithdrawnRequestRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.CurrentAccommodationNotPrisonOrCas1Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.LeavingOutside28WeeksRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.MaleRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.NoRoshLevelRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcAnswersNotPresentRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcEnhancedSupervisionNotNeededRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcNoImminentRiskRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcNoRiskWithOtherMeasuresRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.TierNotAToCRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.TierNotAToDRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.statusLabel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class Cas1EligibilityTreeProvider(
  @param:Qualifier("defaultRulesEngine")
  private val engine: RulesEngine,
  private val cas1UpcomingContextUpdater: Cas1UpcomingContextUpdater,
  private val cas1RejectedContextUpdater: Cas1RejectedContextUpdater,
  private val cas1StartContextUpdater: Cas1StartContextUpdater,
  private val leavingOutside28Weeks: LeavingOutside28WeeksRule,
  private val noRoshLevel: NoRoshLevelRule,
  private val currentAccommodationNotPrisonOrCas1: CurrentAccommodationNotPrisonOrCas1Rule,
  private val tierNotAToC: TierNotAToCRule,
  private val tierNotAToD: TierNotAToDRule,
  private val male: MaleRule,
  private val ppcEnhancedSupervisionNotNeeded: PpcEnhancedSupervisionNotNeededRule,
  private val ppcNoRiskWithOtherMeasures: PpcNoRiskWithOtherMeasuresRule,
  private val ppcNoImminentRisk: PpcNoImminentRiskRule,
  private val ppcAnswersNotPresent: PpcAnswersNotPresentRule,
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
  private val noPlacement: Cas1NoPlacementRule,
  private val requestForPlacementExpired: Cas1RequestForPlacementExpiredRule,
  private val noActiveApplication: Cas1NoActiveApplicationRule,
  private val placementPresent: Cas1PlacementPresentRule,
  private val noPlacementRequestSubmitted: Cas1NoPlacementRequestSubmittedRule,
  private val arrivedPlacement: Cas1ArrivedPlacementRule,
  private val placementNotActive: Cas1PlacementNotActiveRule,
) : EligibilityTreeProvider<DomainData, Cas1EligibilityTreeStatus> {

  private val tree: DecisionNode<DomainData, Cas1EligibilityTreeStatus> by lazy { build(applyPpcChecks = true) }

  private val treeIgnoringPpc: DecisionNode<DomainData, Cas1EligibilityTreeStatus> by lazy { build(applyPpcChecks = false) }

  private val builder by lazy { DecisionTreeBuilder<DomainData, Cas1EligibilityTreeStatus>(engine, treeInfo) }

  override val treeInfo = EligibilityTreeInfo(
    id = "CAS1",
    fullName = "Approved Premises",
    description =
    "Works out whether the person is eligible for an Approved Premises (CAS1) placement and where they are in the " +
      "process, from application and assessment through to placement request and status.",
    displayOrder = 1,
  )

  override fun tree(): DecisionNode<DomainData, Cas1EligibilityTreeStatus> = tree

  /**
   * The same CAS1 tree with the PPC stage removed, so startable paths go straight to the eligibility and timing
   * checks. Used to work out what CAS1 would show once the PPC is completed. Not exposed for graph generation.
   */
  fun treeIgnoringPpc(): DecisionNode<DomainData, Cas1EligibilityTreeStatus> = treeIgnoringPpc

  override fun initialContext(
    data: DomainData,
  ): EvaluationContext<DomainData, Cas1EligibilityTreeStatus> = EvaluationContext(
    data = data,
    currentResult = null,
  )

  @Suppress("LongMethod") // declarative wiring of the decision tree nodes, clearer kept in one place
  private fun build(applyPpcChecks: Boolean): DecisionNode<DomainData, Cas1EligibilityTreeStatus> {
    val confirmed = builder.confirmed()
    val notEligible = builder.outcome(Cas1EligibilityTreeStatus.NOT_ELIGIBLE)
    val placementBooked = builder.outcome(Cas1EligibilityTreeStatus.PLACEMENT_BOOKED)
    val arrived = builder.outcome(Cas1EligibilityTreeStatus.ARRIVED)
    val placementCancelled = builder.outcome(Cas1EligibilityTreeStatus.PLACEMENT_CANCELLED)
    val placementRequestNotStarted = builder.outcome(
      Cas1EligibilityTreeStatus.PLACEMENT_REQUEST_NOT_STARTED,
    )
    val notArrived = builder.outcome(Cas1EligibilityTreeStatus.NOT_ARRIVED)
    val rejectedRequest = builder.outcome(Cas1EligibilityTreeStatus.PLACEMENT_REQUEST_REJECTED)
    val withdrawnRequest = builder.outcome(Cas1EligibilityTreeStatus.PLACEMENT_REQUEST_WITHDRAWN)
    val placementRequestSubmitted = builder.outcome(Cas1EligibilityTreeStatus.PLACEMENT_REQUEST_SUBMITTED)
    val placementRequestNotSubmitted = builder.outcome(
      Cas1EligibilityTreeStatus.PLACEMENT_REQUEST_NOT_SUBMITTED,
    )
    val applicationSubmitted = builder.outcome(Cas1EligibilityTreeStatus.SUBMITTED)
    val infoRequested = builder.outcome(Cas1EligibilityTreeStatus.INFO_REQUESTED)
    val notSubmitted = builder.outcome(Cas1EligibilityTreeStatus.NOT_SUBMITTED)

    val leavingWithin28WeeksRuleSetNode = builder
      .ruleSet("PASS if the leaving date is missing or within 28 weeks of today", leavingOutside28Weeks)
      .onPass(confirmed)
      .onFail(confirmed).applyContextUpdaterOnFailure(cas1UpcomingContextUpdater)
      .build()

    val ppcAnswersStillPresentRuleSetNode = builder
      .ruleSet("PASS if PPC answers have been submitted (after eligibility checks)", ppcAnswersNotPresent)
      .onPass(leavingWithin28WeeksRuleSetNode)
      .onFail(notEligible)
      .build()

    val secondStartableEntryNode = if (applyPpcChecks) ppcAnswersStillPresentRuleSetNode else leavingWithin28WeeksRuleSetNode

    val hasRoshLevelRuleSetNode = builder
      .ruleSet("PASS if the person has a ROSH level", noRoshLevel)
      .onPass(secondStartableEntryNode)
      .onFail(notEligible)
      .build()

    val currentAccommodationPrisonOrCas1RuleSetNode = builder
      .ruleSet("PASS if the person is in prison or CAS1", currentAccommodationNotPrisonOrCas1)
      .onPass(hasRoshLevelRuleSetNode)
      .onFail(notEligible)
      .build()

    val tierAToCRuleSetNode = builder
      .ruleSet("PASS if the person's tier is A, B or C", tierNotAToC)
      .onPass(currentAccommodationPrisonOrCas1RuleSetNode)
      .onFail(notEligible)
      .build()

    val tierAToDRuleSetNode = builder
      .ruleSet("PASS if the person's tier is A, B, C or D", tierNotAToD)
      .onPass(currentAccommodationPrisonOrCas1RuleSetNode)
      .onFail(notEligible)
      .build()

    val notMaleRuleSetNode = builder
      .ruleSet("PASS if the person is not Male", male)
      .onPass(tierAToDRuleSetNode)
      .onFail(tierAToCRuleSetNode)
      .build()

    val ppcEnhancedSupervisionNeededRuleSetNode = builder
      .ruleSet(
        "PASS if enhanced supervision and engagement in rehabilitative work is needed to " +
          "manage a person's risk on release",
        ppcEnhancedSupervisionNotNeeded,
      )
      .onPass(notMaleRuleSetNode)
      .onFail(notEligible)
      .build()

    val ppcStillRiskWithOtherMeasuresRuleSetNode = builder
      .ruleSet(
        "PASS if licence conditions, along with stable accommodation and support, would " +
          "not be enough to manage a person's risk on release",
        ppcNoRiskWithOtherMeasures,
      )
      .onPass(ppcEnhancedSupervisionNeededRuleSetNode)
      .onFail(notEligible)
      .build()

    val ppcImminentRiskRuleSetNode = builder
      .ruleSet("PASS if the person poses an imminent risk of serious harm to others on release", ppcNoImminentRisk)
      .onPass(ppcStillRiskWithOtherMeasuresRuleSetNode)
      .onFail(notEligible)
      .build()

    val ppcAnswersPresentRuleSetNode = builder
      .ruleSet("PASS if PPC answers have been submitted", ppcAnswersNotPresent)
      .onPass(ppcImminentRiskRuleSetNode)
      .onFail(notMaleRuleSetNode)
      .build()

    val startableEntryNode = if (applyPpcChecks) ppcAnswersPresentRuleSetNode else notMaleRuleSetNode

    val cas1ApplicationRejectedRuleSetNode = builder
      .ruleSet(
        "PASS if the CAS1 application status is '${Cas1ApplicationStatus.REJECTED.statusLabel}'",
        applicationNotRejected,
      )
      .onPass(startableEntryNode).applyContextUpdaterOnPass(cas1RejectedContextUpdater)
      .onFail(startableEntryNode).applyContextUpdaterOnFailure(cas1StartContextUpdater)
      .build()

    val cas1MoreInfoNotRequestedRuleSetNode = builder
      .ruleSet(
        "PASS if the CAS1 application status is not '${Cas1ApplicationStatus.REQUESTED_FURTHER_INFORMATION.statusLabel}'",
        moreInfoRequested,
      )
      .onPass(applicationSubmitted)
      .onFail(infoRequested)
      .build()

    val cas1NotPendingPlacementRequestRuleSetNode = builder
      .ruleSet(
        "PASS if the CAS1 application status is not '${Cas1ApplicationStatus.PENDING_PLACEMENT_REQUEST.statusLabel}'",
        pendingPlacementRequest,
      )
      .onPass(cas1MoreInfoNotRequestedRuleSetNode)
      .onFail(placementRequestNotSubmitted)
      .build()

    val cas1ApplicationNotSubmittedRuleSetNode = builder
      .ruleSet("PASS if the CAS1 application has not been submitted", this.applicationSubmitted)
      .onPass(notSubmitted)
      .onFail(cas1NotPendingPlacementRequestRuleSetNode)
      .build()

    val cas1ApplicationInflightRuleSetNode = builder
      .ruleSet("PASS if the CAS1 application is in-flight", applicationNotInflight)
      .onPass(cas1ApplicationNotSubmittedRuleSetNode)
      .onFail(cas1ApplicationRejectedRuleSetNode)
      .build()

    val cas1NotWithdrawnRequestRuleSetNode = builder
      .ruleSet(
        "PASS if the CAS1 request for placement status is not " +
          "'${Cas1RequestForPlacementStatus.REQUEST_WITHDRAWN.statusLabel}'",
        this.withdrawnRequest,
      )
      .onPass(placementRequestNotSubmitted)
      .onFail(withdrawnRequest)
      .build()

    val cas1NotRejectedRequestRuleSetNode = builder
      .ruleSet(
        "PASS if the CAS1 request for placement status is not " +
          "'${Cas1RequestForPlacementStatus.REQUEST_REJECTED.statusLabel}'",
        this.rejectedRequest,
      )
      .onPass(cas1NotWithdrawnRequestRuleSetNode)
      .onFail(rejectedRequest)
      .build()

    val cas1RequestForPlacementRuleSetNode = builder
      .ruleSet("PASS if there is a CAS1 request for placement status", noRequestForPlacement)
      .onPass(cas1NotRejectedRequestRuleSetNode)
      .onFail(cas1ApplicationInflightRuleSetNode)
      .build()

    val cas1NotCancelledPlacementRuleSetNode = builder
      .ruleSet(
        "PASS if the CAS1 placement status is not '${Cas1PlacementStatus.CANCELLED.statusLabel}'",
        cancelledPlacement,
      )
      .onPass(notArrived)
      .onFail(placementCancelled)
      .build()

    val cas1NotDepartedPlacementRuleSetNode = builder
      .ruleSet(
        "PASS if the CAS1 placement status is not '${Cas1PlacementStatus.DEPARTED.statusLabel}'",
        departedPlacement,
      )
      .onPass(cas1NotCancelledPlacementRuleSetNode)
      .onFail(placementRequestNotStarted)
      .build()

    val cas1PlacementRuleSetNode = builder
      .ruleSet("PASS if there is a CAS1 placement", noPlacement)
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
      .ruleSet(
        "PASS if the CAS1 placement status is not '${Cas1PlacementStatus.ARRIVED.statusLabel}'",
        arrivedPlacement,
      )
      .onPass(placementBooked)
      .onFail(arrived)
      .build()

    return builder
      .ruleSet(
        "PASS if the CAS1 placement status is '${Cas1PlacementStatus.ARRIVED.statusLabel}' " +
          "or '${Cas1PlacementStatus.UPCOMING.statusLabel}'",
        placementNotActive,
      )
      .onPass(cas1NotArrivedPlacementRuleSetNode)
      .onFail(cas1SubmittedRequestWithoutPlacementRuleSetNode)
      .build()
  }
}
