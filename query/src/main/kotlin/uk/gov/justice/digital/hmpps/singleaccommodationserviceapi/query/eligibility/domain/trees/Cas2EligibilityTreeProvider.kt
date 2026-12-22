package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas2AssessmentStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas2CancelledContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas2NotStartedContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas2OfferDeclinedContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas2UpcomingContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas2WithdrawnContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1StatusNotUpcomingOrStartableRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas2NotAssessedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas2NotAwaitingArrivalRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas2NotCancelledRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas2NotInflightRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas2NotMarkedAsArrivedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas2NotMoreInformationRequestedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas2NotOfferAcceptedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas2NotOfferDeclinedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas2NotOnWaitingListRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas2NotPlaceOfferedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas2NotPresentRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas2NotSubmittedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.CurrentAccommodationTypeIsCas2Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.CurrentAccommodationTypeIsCas3Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.CurrentAccommodationTypeIsCommunityRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.HasNextAccommodationRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.HasSexualOffenceRegistrationsRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.InPrisonNoReleaseDateRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.LeavingOutside15DaysRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.NoHighRoshLevelRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcAnswersNotPresentRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcStatusEnhancedSupervisionRequiredRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.TierNotBToCRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Under18Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.statusLabel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.inverted
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class Cas2EligibilityTreeProvider(
  @param:Qualifier("defaultRulesEngine")
  private val engine: RulesEngine,
  private val leavingOutside15Days: LeavingOutside15DaysRule,
  private val cas2UpcomingContextUpdater: Cas2UpcomingContextUpdater,
  private val cas2NotInflight: Cas2NotInflightRule,
  private val under18: Under18Rule,
  private val tierNotBToC: TierNotBToCRule,
  private val hasSexualOffenceRegistrations: HasSexualOffenceRegistrationsRule,
  private val ppcAnswersNotPresent: PpcAnswersNotPresentRule,
  private val cas1StatusNotUpcomingOrStartable: Cas1StatusNotUpcomingOrStartableRule,
  private val ppcEnhancedSupervisionRequired: PpcStatusEnhancedSupervisionRequiredRule,
  private val inPrisonNoReleaseDate: InPrisonNoReleaseDateRule,
  private val currentAccommodationTypeIsCas3: CurrentAccommodationTypeIsCas3Rule,
  private val currentAccommodationTypeIsCas2: CurrentAccommodationTypeIsCas2Rule,
  private val currentAccommodationTypeIsCommunity: CurrentAccommodationTypeIsCommunityRule,
  private val hasNextAccommodation: HasNextAccommodationRule,
  private val noHighRoshLevel: NoHighRoshLevelRule,
  private val cas2NotAwaitingArrival: Cas2NotAwaitingArrivalRule,
  private val cas2NotMarkedAsArrived: Cas2NotMarkedAsArrivedRule,
  private val cas2NotPlaceOffered: Cas2NotPlaceOfferedRule,
  private val cas2NotOfferAccepted: Cas2NotOfferAcceptedRule,
  private val cas2NotOnWaitingList: Cas2NotOnWaitingListRule,
  private val cas2NotMoreInformationRequested: Cas2NotMoreInformationRequestedRule,
  private val cas2NotPresent: Cas2NotPresentRule,
  private val cas2NotAssessed: Cas2NotAssessedRule,
  private val cas2NotSubmitted: Cas2NotSubmittedRule,
  private val cas2NotStartedContextUpdater: Cas2NotStartedContextUpdater,
  private val cas2CancelledContextUpdater: Cas2CancelledContextUpdater,
  private val cas2WithdrawnContextUpdater: Cas2WithdrawnContextUpdater,
  private val cas2OfferDeclinedContextUpdater: Cas2OfferDeclinedContextUpdater,
  private val cas2NotOfferDeclined: Cas2NotOfferDeclinedRule,
  private val cas2NotCancelled: Cas2NotCancelledRule,
) : EligibilityTreeProvider<DomainData, Cas2EligibilityTreeStatus> {

  private val tree: DecisionNode<DomainData, Cas2EligibilityTreeStatus> by lazy { build() }

  private val builder by lazy { DecisionTreeBuilder<DomainData, Cas2EligibilityTreeStatus>(engine, treeInfo) }

  override val treeInfo = EligibilityTreeInfo(
    id = "CAS2",
    fullName = "Short-term accommodation (ISR)",
    description =
    "Works out whether the person is eligible for CAS2 (ISR) accommodation and where they are in the process, from " +
      "application through assessment, offer and arrival.",
    displayOrder = 2,
  )

  override fun tree(): DecisionNode<DomainData, Cas2EligibilityTreeStatus> = tree

  override fun initialContext(
    data: DomainData,
  ): EvaluationContext<DomainData, Cas2EligibilityTreeStatus> = EvaluationContext(
    data = data,
    currentResult = null,
  )

  @Suppress("LongMethod") // declarative wiring of the decision tree nodes, clearer kept in one place
  private fun build(): DecisionNode<DomainData, Cas2EligibilityTreeStatus> {
    val confirmed = builder.confirmed()
    val notEligible = builder.outcome(Cas2EligibilityTreeStatus.NOT_ELIGIBLE)
    val placeOffered = builder.outcome(Cas2EligibilityTreeStatus.PLACE_OFFERED)
    val awaitingDecision = builder.outcome(Cas2EligibilityTreeStatus.AWAITING_DECISION)
    val offerAccepted = builder.outcome(Cas2EligibilityTreeStatus.OFFER_ACCEPTED)
    val onWaitingList = builder.outcome(Cas2EligibilityTreeStatus.ON_WAITING_LIST)
    val moreInformationNeeded = builder.outcome(Cas2EligibilityTreeStatus.MORE_INFORMATION_NEEDED)
    val awaitingArrival = builder.outcome(Cas2EligibilityTreeStatus.AWAITING_ARRIVAL)
    val arrived = builder.outcome(Cas2EligibilityTreeStatus.ARRIVED)
    val submitted = builder.outcome(Cas2EligibilityTreeStatus.SUBMITTED)
    val notSubmitted = builder.outcome(Cas2EligibilityTreeStatus.NOT_SUBMITTED)
    val leavingWithin15DaysRuleSetNode = builder
      .ruleSet("PASS if the leaving date is missing or within 15 days of today", leavingOutside15Days)
      .onPass(confirmed)
      .onFail(confirmed).applyContextUpdaterOnFailure(cas2UpcomingContextUpdater)
      .build()

    val hasHighRoshLevelRuleSetNode = builder
      .ruleSet("PASS if the person has a 'High' ROSH level", noHighRoshLevel)
      .onPass(leavingWithin15DaysRuleSetNode)
      .onFail(notEligible)
      .build()

    val noNextAccommodationRuleSetNode = builder
      .ruleSet("PASS if the person has no next accommodation", hasNextAccommodation)
      .onPass(hasHighRoshLevelRuleSetNode)
      .onFail(notEligible)
      .build()

    val currentAccommodationNotCas2Cas3OrCommunityRuleSetNode = builder
      .ruleSet(
        "PASS if the person is not in CAS2, CAS3 or the community",
        currentAccommodationTypeIsCas3,
        currentAccommodationTypeIsCas2,
        currentAccommodationTypeIsCommunity,
        rulesAreMutuallyExclusive = true,
      )
      .onPass(noNextAccommodationRuleSetNode)
      .onFail(notEligible)
      .build()

    val notInPrisonWithoutReleaseDateRuleSetNode = builder
      .ruleSet("PASS if the person is not in prison, or is in prison with no release date", inPrisonNoReleaseDate)
      .onPass(currentAccommodationNotCas2Cas3OrCommunityRuleSetNode)
      .onFail(notEligible)
      .build()

    val personEligibleRuleSetNode = builder
      .ruleSet("PASS if the person is eligible", under18, tierNotBToC, hasSexualOffenceRegistrations)
      .onPass(notInPrisonWithoutReleaseDateRuleSetNode)
      .onFail(notEligible)
      .build()

    val ppcEnhancedSupervisionNotRequiredRuleSetNode = builder
      .ruleSet("PASS if the PPC outcome does not require enhanced supervision", ppcEnhancedSupervisionRequired)
      .onPass(personEligibleRuleSetNode)
      .onFail(notEligible)
      .build()

    val cas1NotStartableRuleSetNode = builder
      .ruleSet(
        "PASS if the CAS1 application could not be started",
        cas1StatusNotUpcomingOrStartable.inverted(
          description = "FAIL if the CAS1 status is upcoming, not started or application rejected",
          failureReason = FailureReason.CAS1_STARTABLE,
        ),
      )
      .onPass(personEligibleRuleSetNode)
      .onFail(notEligible)
      .build()

    val ppcAnswersPresentRuleSetNode = builder
      .ruleSet("PASS if PPC answers have been submitted", ppcAnswersNotPresent)
      .onPass(ppcEnhancedSupervisionNotRequiredRuleSetNode)
      .onFail(cas1NotStartableRuleSetNode)
      .build()

    val cas2MoreInformationRequestedRuleSetNode = builder
      .ruleSet(
        "PASS if the CAS2 assessment status is '${Cas2AssessmentStatus.MORE_INFO_REQUESTED.statusLabel}'",
        cas2NotMoreInformationRequested,
      )
      .onPass(moreInformationNeeded)
      .onFail(awaitingDecision)
      .build()

    val cas2OnWaitingListRuleSetNode = builder
      .ruleSet("PASS if the CAS2 assessment status is '${Cas2AssessmentStatus.ON_WAITING_LIST.statusLabel}'", cas2NotOnWaitingList)
      .onPass(onWaitingList)
      .onFail(cas2MoreInformationRequestedRuleSetNode)
      .build()

    val cas2PlaceOfferedRuleSetNode = builder
      .ruleSet("PASS if the CAS2 assessment status is '${Cas2AssessmentStatus.PLACE_OFFERED.statusLabel}'", cas2NotPlaceOffered)
      .onPass(placeOffered)
      .onFail(cas2OnWaitingListRuleSetNode)
      .build()

    val cas2OfferAcceptedRuleSetNode = builder
      .ruleSet("PASS if the CAS2 assessment status is '${Cas2AssessmentStatus.OFFER_ACCEPTED.statusLabel}'", cas2NotOfferAccepted)
      .onPass(offerAccepted)
      .onFail(cas2PlaceOfferedRuleSetNode)
      .build()

    val cas2AwaitingArrivalRuleSetNode = builder
      .ruleSet("PASS if the CAS2 assessment status is '${Cas2AssessmentStatus.AWAITING_ARRIVAL.statusLabel}'", cas2NotAwaitingArrival)
      .onPass(awaitingArrival)
      .onFail(cas2OfferAcceptedRuleSetNode)
      .build()

    val cas2MarkedAsArrivedRuleSetNode = builder
      .ruleSet("PASS if the CAS2 arrival timestamp is present", cas2NotMarkedAsArrived)
      .onPass(arrived)
      .onFail(cas2AwaitingArrivalRuleSetNode)
      .build()

    val cas2CancelledRuleSetNode = builder
      .ruleSet("PASS if the CAS2 assessment status is '${Cas2AssessmentStatus.CANCELLED.statusLabel}'", cas2NotCancelled)
      .onPass(ppcAnswersPresentRuleSetNode).applyContextUpdaterOnPass(cas2CancelledContextUpdater)
      .onFail(ppcAnswersPresentRuleSetNode).applyContextUpdaterOnFailure(cas2WithdrawnContextUpdater)
      .build()

    val cas2OfferDeclinedRuleSetNode = builder
      .ruleSet("PASS if the CAS2 assessment status is '${Cas2AssessmentStatus.OFFER_DECLINED.statusLabel}'", cas2NotOfferDeclined)
      .onPass(ppcAnswersPresentRuleSetNode).applyContextUpdaterOnPass(cas2OfferDeclinedContextUpdater)
      .onFail(cas2CancelledRuleSetNode)
      .build()

    val cas2ActiveRuleSetNode = builder
      .ruleSet("PASS if the CAS2 assessment status is in-flight", cas2NotInflight)
      .onPass(cas2MarkedAsArrivedRuleSetNode)
      .onFail(cas2OfferDeclinedRuleSetNode)
      .build()

    val cas2AssessedRuleSetNode = builder
      .ruleSet("PASS if the CAS2 assessment status is present", cas2NotAssessed)
      .onPass(cas2ActiveRuleSetNode)
      .onFail(submitted)
      .build()

    val cas2SubmittedRuleSetNode = builder
      .ruleSet("PASS if the CAS2 application is submitted", cas2NotSubmitted)
      .onPass(cas2AssessedRuleSetNode)
      .onFail(notSubmitted)
      .build()

    return builder
      .ruleSet("PASS if a CAS2 application exists", cas2NotPresent)
      .onPass(cas2SubmittedRuleSetNode)
      .onFail(ppcAnswersPresentRuleSetNode).applyContextUpdaterOnFailure(cas2NotStartedContextUpdater)
      .build()
  }
}
