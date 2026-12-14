package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas1RejectedContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas1StartContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas1UpcomingContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1ActiveApplicationPresentRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1ActivePlacementRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1ApplicationInflightRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1ApplicationNotSubmittedRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1ApplicationRejectedRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1MoreInfoNotRequestedRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1NotArrivedPlacementRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1NotCancelledPlacementRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1NotDepartedPlacementRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1NotPendingPlacementRequestRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1NotRejectedRequestRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1NotWithdrawnRequestRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1PlacementRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1RequestForPlacementNotExpiredRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1RequestForPlacementRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1SubmittedRequestWithoutPlacementRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.CurrentAccommodationPrisonOrCas1RuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.HasRoshLevelRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.LeavingWithin28WeeksRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.NotMaleRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcAnswersPresentRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcEnhancedSupervisionNeededRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcImminentRiskRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcStillRiskWithOtherMeasuresRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.TierAToCRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.TierAToDRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class Cas1EligibilityTreeProvider(
  private val leavingWithin28WeeksRuleSet: LeavingWithin28WeeksRuleSet,
  private val cas1UpcomingContextUpdater: Cas1UpcomingContextUpdater,
  private val cas1ApplicationNotSubmittedRuleSet: Cas1ApplicationNotSubmittedRuleSet,
  private val cas1RejectedContextUpdater: Cas1RejectedContextUpdater,
  private val cas1ApplicationRejectedRuleSet: Cas1ApplicationRejectedRuleSet,
  private val cas1NotDepartedPlacementRuleSet: Cas1NotDepartedPlacementRuleSet,
  private val cas1NotArrivedPlacementRuleSet: Cas1NotArrivedPlacementRuleSet,
  private val cas1NotCancelledPlacementRuleSet: Cas1NotCancelledPlacementRuleSet,
  private val cas1StartContextUpdater: Cas1StartContextUpdater,
  private val cas1NotRejectedRequestRuleSet: Cas1NotRejectedRequestRuleSet,
  private val cas1NotWithdrawnRequestRuleSet: Cas1NotWithdrawnRequestRuleSet,
  private val cas1MoreInfoNotRequestedRuleSet: Cas1MoreInfoNotRequestedRuleSet,
  private val cas1NotPendingPlacementRequestRuleSet: Cas1NotPendingPlacementRequestRuleSet,
  private val cas1ActiveApplicationPresentRuleSet: Cas1ActiveApplicationPresentRuleSet,
  private val cas1ApplicationInflightRuleSet: Cas1ApplicationInflightRuleSet,
  private val cas1PlacementRuleSet: Cas1PlacementRuleSet,
  private val cas1RequestForPlacementRuleSet: Cas1RequestForPlacementRuleSet,
  private val cas1ActivePlacementRuleSet: Cas1ActivePlacementRuleSet,
  private val tierAToCRuleSet: TierAToCRuleSet,
  private val tierAToDRuleSet: TierAToDRuleSet,
  private val notMaleRuleSet: NotMaleRuleSet,
  private val currentAccommodationPrisonOrCas1RuleSet: CurrentAccommodationPrisonOrCas1RuleSet,
  private val hasRoshLevelRuleSet: HasRoshLevelRuleSet,
  private val cas1RequestForPlacementNotExpiredRuleSet: Cas1RequestForPlacementNotExpiredRuleSet,
  private val cas1SubmittedRequestWithoutPlacementRuleSet: Cas1SubmittedRequestWithoutPlacementRuleSet,
  private val builder: DecisionTreeBuilder<Cas1EligibilityTreeStatus>,
  private val ppcAnswersPresentRuleSet: PpcAnswersPresentRuleSet,
  private val ppcImminentRiskRuleSet: PpcImminentRiskRuleSet,
  private val ppcStillRiskWithOtherMeasuresRuleSet: PpcStillRiskWithOtherMeasuresRuleSet,
  private val ppcEnhancedSupervisionNeededRuleSet: PpcEnhancedSupervisionNeededRuleSet,
) : EligibilityTreeProvider<Cas1EligibilityTreeStatus> {

  private val tree: DecisionNode<Cas1EligibilityTreeStatus> by lazy { build(applyPpcChecks = true) }

  private val treeIgnoringPpc: DecisionNode<Cas1EligibilityTreeStatus> by lazy { build(applyPpcChecks = false) }

  override val treeInfo = EligibilityTreeInfo(
    fullName = "Approved Premises",
    description =
    "Works out whether the person is eligible for an Approved Premises (CAS1) placement and where they are in the " +
      "process, from application and assessment through to placement request and status.",
    displayOrder = 1,
  )

  override fun tree(): DecisionNode<Cas1EligibilityTreeStatus> = tree

  /**
   * The same CAS1 tree with the PPC stage removed, so startable paths go straight to the eligibility and timing
   * checks. Used to work out what CAS1 would show once the PPC is completed. Not exposed for graph generation.
   */
  fun treeIgnoringPpc(): DecisionNode<Cas1EligibilityTreeStatus> = treeIgnoringPpc

  override fun initialContext(
    data: DomainData,
  ): EvaluationContext<Cas1EligibilityTreeStatus> = EvaluationContext(
    data = data,
    currentResult = null,
  )

  @Suppress("LongMethod") // declarative wiring of the decision tree nodes, clearer kept in one place
  private fun build(applyPpcChecks: Boolean): DecisionNode<Cas1EligibilityTreeStatus> {
    val confirmed = builder.confirmed()
    val hide = builder.outcome(Cas1EligibilityTreeStatus.HIDE)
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
      .ruleSet(leavingWithin28WeeksRuleSet)
      .onPass(confirmed)
      .onFail(confirmed).applyContextUpdaterOnFailure(cas1UpcomingContextUpdater)
      .build()

    val hasRoshLevelRuleSetNode = builder
      .ruleSet(hasRoshLevelRuleSet)
      .onPass(leavingWithin28WeeksRuleSetNode)
      .onFail(notEligible)
      .build()

    val currentAccommodationPrisonOrCas1RuleSetNode = builder
      .ruleSet(currentAccommodationPrisonOrCas1RuleSet)
      .onPass(hasRoshLevelRuleSetNode)
      .onFail(notEligible)
      .build()

    val tierAToCRuleSetNode = builder
      .ruleSet(tierAToCRuleSet)
      .onPass(currentAccommodationPrisonOrCas1RuleSetNode)
      .onFail(notEligible)
      .build()

    val tierAToDRuleSetNode = builder
      .ruleSet(tierAToDRuleSet)
      .onPass(currentAccommodationPrisonOrCas1RuleSetNode)
      .onFail(notEligible)
      .build()

    val notMaleRuleSetNode = builder
      .ruleSet(notMaleRuleSet)
      .onPass(tierAToDRuleSetNode)
      .onFail(tierAToCRuleSetNode)
      .build()

    val ppcEnhancedSupervisionNeededRuleSetNode = builder
      .ruleSet(ppcEnhancedSupervisionNeededRuleSet)
      .onPass(notMaleRuleSetNode)
      .onFail(notEligible)
      .build()

    val ppcStillRiskWithOtherMeasuresRuleSetNode = builder
      .ruleSet(ppcStillRiskWithOtherMeasuresRuleSet)
      .onPass(ppcEnhancedSupervisionNeededRuleSetNode)
      .onFail(notEligible)
      .build()

    val ppcImminentRiskRuleSetNode = builder
      .ruleSet(ppcImminentRiskRuleSet)
      .onPass(ppcStillRiskWithOtherMeasuresRuleSetNode)
      .onFail(notEligible)
      .build()

    val ppcAnswersPresentRuleSetNode = builder
      .ruleSet(ppcAnswersPresentRuleSet)
      .onPass(ppcImminentRiskRuleSetNode)
      .onFail(hide)
      .build()

    val startableEntryNode = if (applyPpcChecks) ppcAnswersPresentRuleSetNode else notMaleRuleSetNode

    val cas1ApplicationRejectedRuleSetNode = builder
      .ruleSet(cas1ApplicationRejectedRuleSet)
      .onPass(startableEntryNode).applyContextUpdaterOnPass(cas1RejectedContextUpdater)
      .onFail(startableEntryNode).applyContextUpdaterOnFailure(cas1StartContextUpdater)
      .build()

    val cas1MoreInfoNotRequestedRuleSetNode = builder
      .ruleSet(cas1MoreInfoNotRequestedRuleSet)
      .onPass(applicationSubmitted)
      .onFail(infoRequested)
      .build()

    val cas1NotPendingPlacementRequestRuleSetNode = builder
      .ruleSet(cas1NotPendingPlacementRequestRuleSet)
      .onPass(cas1MoreInfoNotRequestedRuleSetNode)
      .onFail(placementRequestNotSubmitted)
      .build()

    val cas1ApplicationNotSubmittedRuleSetNode = builder
      .ruleSet(cas1ApplicationNotSubmittedRuleSet)
      .onPass(notSubmitted)
      .onFail(cas1NotPendingPlacementRequestRuleSetNode)
      .build()

    val cas1ApplicationInflightRuleSetNode = builder
      .ruleSet(cas1ApplicationInflightRuleSet)
      .onPass(cas1ApplicationNotSubmittedRuleSetNode)
      .onFail(cas1ApplicationRejectedRuleSetNode)
      .build()

    val cas1NotWithdrawnRequestRuleSetNode = builder
      .ruleSet(cas1NotWithdrawnRequestRuleSet)
      .onPass(placementRequestNotSubmitted)
      .onFail(withdrawnRequest)
      .build()

    val cas1NotRejectedRequestRuleSetNode = builder
      .ruleSet(cas1NotRejectedRequestRuleSet)
      .onPass(cas1NotWithdrawnRequestRuleSetNode)
      .onFail(rejectedRequest)
      .build()

    val cas1RequestForPlacementRuleSetNode = builder
      .ruleSet(cas1RequestForPlacementRuleSet)
      .onPass(cas1NotRejectedRequestRuleSetNode)
      .onFail(cas1ApplicationInflightRuleSetNode)
      .build()

    val cas1NotCancelledPlacementRuleSetNode = builder
      .ruleSet(cas1NotCancelledPlacementRuleSet)
      .onPass(notArrived)
      .onFail(placementCancelled)
      .build()

    val cas1NotDepartedPlacementRuleSetNode = builder
      .ruleSet(cas1NotDepartedPlacementRuleSet)
      .onPass(cas1NotCancelledPlacementRuleSetNode)
      .onFail(placementRequestNotStarted)
      .build()

    val cas1PlacementRuleSetNode = builder
      .ruleSet(cas1PlacementRuleSet)
      .onPass(cas1NotDepartedPlacementRuleSetNode)
      .onFail(cas1RequestForPlacementRuleSetNode)
      .build()

    val cas1RequestForPlacementNotExpiredRuleSetNode = builder
      .ruleSet(cas1RequestForPlacementNotExpiredRuleSet)
      .onPass(cas1PlacementRuleSetNode)
      .onFail(cas1ApplicationInflightRuleSetNode)
      .build()

    val cas1ActiveApplicationPresentRuleSetNode = builder
      .ruleSet(cas1ActiveApplicationPresentRuleSet)
      .onPass(cas1RequestForPlacementNotExpiredRuleSetNode)
      .onFail(startableEntryNode).applyContextUpdaterOnFailure(cas1StartContextUpdater)
      .build()

    val cas1SubmittedRequestWithoutPlacementRuleSetNode = builder
      .ruleSet(cas1SubmittedRequestWithoutPlacementRuleSet)
      .onPass(placementRequestSubmitted)
      .onFail(cas1ActiveApplicationPresentRuleSetNode)
      .build()

    val cas1NotArrivedPlacementRuleSetNode = builder
      .ruleSet(cas1NotArrivedPlacementRuleSet)
      .onPass(placementBooked)
      .onFail(arrived)
      .build()

    return builder
      .ruleSet(cas1ActivePlacementRuleSet)
      .onPass(cas1NotArrivedPlacementRuleSetNode)
      .onFail(cas1SubmittedRequestWithoutPlacementRuleSetNode)
      .build()
  }
}
