package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3AssessmentStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3BookingStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas3CannotStartMaleContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas3CannotStartNotMaleContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas3NotStartedContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas3NotStartedNewContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas3RejectedContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.contextupdaters.Cas3UpcomingContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1StatusNotUpcomingOrStartableRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas3ApplicationRejectedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas3AssessmentClosedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas3AssessmentRejectedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas3ClosedBookingRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas3DepartedBookingRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas3NoBookingRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas3NotArrivedBookingRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas3NotConfirmedBookingRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas3NotNotArrivedBookingRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas3NotPresentRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas3NotProvisionalBookingRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas3NotSubmittedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.CrsNotLiveRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.CurrentAccommodationNotPrisonCas1OrCas2Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.DtrExpiredRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.HasNextAccommodationRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.LeavingOutside15DaysRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.MaleRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.NoRoshLevelRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcAnswersNotPresentRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcStatusEnhancedSupervisionRequiredRule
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
class Cas3EligibilityTreeProvider(
  @param:Qualifier("defaultRulesEngine")
  private val engine: RulesEngine,
  private val leavingOutside15Days: LeavingOutside15DaysRule,
  private val cas3UpcomingContextUpdater: Cas3UpcomingContextUpdater,
  private val cas3NoBooking: Cas3NoBookingRule,
  private val cas3NotSubmitted: Cas3NotSubmittedRule,
  private val cas3NotPresent: Cas3NotPresentRule,
  private val cas3AssessmentRejected: Cas3AssessmentRejectedRule,
  private val cas3ApplicationRejected: Cas3ApplicationRejectedRule,
  private val cas3AssessmentClosed: Cas3AssessmentClosedRule,
  private val cas3NotStartedContextUpdater: Cas3NotStartedContextUpdater,
  private val cas3RejectedContextUpdater: Cas3RejectedContextUpdater,
  private val cas3NotStartedNewContextUpdater: Cas3NotStartedNewContextUpdater,
  private val cas3NotConfirmedBooking: Cas3NotConfirmedBookingRule,
  private val cas3NotArrivedBooking: Cas3NotArrivedBookingRule,
  private val cas3NotProvisionalBooking: Cas3NotProvisionalBookingRule,
  private val cas3NotNotArrivedBooking: Cas3NotNotArrivedBookingRule,
  private val currentAccommodationNotPrisonCas1OrCas2: CurrentAccommodationNotPrisonCas1OrCas2Rule,
  private val hasNextAccommodation: HasNextAccommodationRule,
  private val dtrExpired: DtrExpiredRule,
  private val crsNotLive: CrsNotLiveRule,
  private val cas3CannotStartNotMaleContextUpdater: Cas3CannotStartNotMaleContextUpdater,
  private val cas3CannotStartMaleContextUpdater: Cas3CannotStartMaleContextUpdater,
  private val noRoshLevel: NoRoshLevelRule,
  private val cas3DepartedBooking: Cas3DepartedBookingRule,
  private val cas3ClosedBooking: Cas3ClosedBookingRule,
  private val male: MaleRule,
  private val ppcAnswersNotPresent: PpcAnswersNotPresentRule,
  private val cas1StatusNotUpcomingOrStartable: Cas1StatusNotUpcomingOrStartableRule,
  private val ppcEnhancedSupervisionRequired: PpcStatusEnhancedSupervisionRequiredRule,
) : EligibilityTreeProvider<DomainData, Cas3EligibilityTreeStatus> {

  private val tree: DecisionNode<DomainData, Cas3EligibilityTreeStatus> by lazy { build() }

  private val builder by lazy { DecisionTreeBuilder<DomainData, Cas3EligibilityTreeStatus>(engine, treeInfo) }

  override val treeInfo = EligibilityTreeInfo(
    id = "CAS3",
    fullName = "Temporary accommodation",
    description =
    "Works out whether the person is eligible for CAS3 temporary accommodation and tracks the referral, assessment " +
      "and bedspace booking status.",
    displayOrder = 3,
  )

  override fun tree(): DecisionNode<DomainData, Cas3EligibilityTreeStatus> = tree

  override fun initialContext(
    data: DomainData,
  ): EvaluationContext<DomainData, Cas3EligibilityTreeStatus> = EvaluationContext(
    data = data,
    currentResult = null,
  )

  @Suppress("LongMethod")
  private fun build(): DecisionNode<DomainData, Cas3EligibilityTreeStatus> {
    val confirmed = builder.confirmed()
    val notEligible = builder.outcome(Cas3EligibilityTreeStatus.NOT_ELIGIBLE)
    val bookingConfirmed = builder.outcome(Cas3EligibilityTreeStatus.BOOKING_CONFIRMED)
    val arrived = builder.outcome(Cas3EligibilityTreeStatus.ARRIVED)
    val bedspaceOffered = builder.outcome(Cas3EligibilityTreeStatus.BEDSPACE_OFFERED)
    val notArrived = builder.outcome(Cas3EligibilityTreeStatus.NOT_ARRIVED)
    val bookingCancelled = builder.outcome(Cas3EligibilityTreeStatus.BOOKING_CANCELLED)
    val submitted = builder.outcome(Cas3EligibilityTreeStatus.SUBMITTED)
    val notSubmitted = builder.outcome(Cas3EligibilityTreeStatus.NOT_SUBMITTED)

    val leavingWithin15DaysRuleSetNode = builder
      .ruleSet("PASS if the leaving date is missing or within 15 days of today", leavingOutside15Days)
      .onPass(confirmed)
      .onFail(confirmed).applyContextUpdaterOnFailure(cas3UpcomingContextUpdater)
      .build()

    val notMaleRuleSetNode = builder
      .ruleSet("PASS if the person is not Male", male)
      .onPass(confirmed).applyContextUpdaterOnPass(cas3CannotStartNotMaleContextUpdater)
      .onFail(confirmed).applyContextUpdaterOnFailure(cas3CannotStartMaleContextUpdater)
      .build()

    val dtrNotExpiredAndCrsLiveRuleSetNode = builder
      .ruleSet("PASS if the DTR was submitted in the last 26 weeks and there is a live CRS referral", dtrExpired, crsNotLive)
      .onPass(leavingWithin15DaysRuleSetNode)
      .onFail(notMaleRuleSetNode)
      .build()

    val hasRoshLevelRuleSetNode = builder
      .ruleSet("PASS if the person has a ROSH level", noRoshLevel)
      .onPass(dtrNotExpiredAndCrsLiveRuleSetNode)
      .onFail(notEligible)
      .build()

    val noNextAccommodationRuleSetNode = builder
      .ruleSet("PASS if the person has no next accommodation", hasNextAccommodation)
      .onPass(hasRoshLevelRuleSetNode)
      .onFail(notEligible)
      .build()

    val currentAccommodationPrisonCas1OrCas2RuleSetNode = builder
      .ruleSet("PASS if the person is in CAS1, CAS2 or prison", currentAccommodationNotPrisonCas1OrCas2)
      .onPass(noNextAccommodationRuleSetNode)
      .onFail(notEligible)
      .build()

    val ppcEnhancedSupervisionNotRequiredRuleSetNode = builder
      .ruleSet("PASS if the PPC outcome does not require enhanced supervision", ppcEnhancedSupervisionRequired)
      .onPass(currentAccommodationPrisonCas1OrCas2RuleSetNode)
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
      .onPass(currentAccommodationPrisonCas1OrCas2RuleSetNode)
      .onFail(notEligible)
      .build()

    val ppcAnswersPresentRuleSetNode = builder
      .ruleSet("PASS if PPC answers have been submitted", ppcAnswersNotPresent)
      .onPass(ppcEnhancedSupervisionNotRequiredRuleSetNode)
      .onFail(cas1NotStartableRuleSetNode)
      .build()

    val cas3NotArrivedBookingRuleSetNode = builder
      .ruleSet(
        "PASS if the CAS3 booking status is '${Cas3BookingStatus.NOT_MINUS_ARRIVED.statusLabel}'",
        cas3NotNotArrivedBooking,
      )
      .onPass(notArrived)
      .onFail(bookingCancelled)
      .build()

    val cas3ProvisionalBookingRuleSetNode = builder
      .ruleSet("PASS if the CAS3 booking status is '${Cas3BookingStatus.PROVISIONAL.statusLabel}'", cas3NotProvisionalBooking)
      .onPass(bedspaceOffered)
      .onFail(cas3NotArrivedBookingRuleSetNode)
      .build()

    val cas3ArrivedBookingRuleSetNode = builder
      .ruleSet("PASS if the CAS3 booking status is '${Cas3BookingStatus.ARRIVED.statusLabel}'", cas3NotArrivedBooking)
      .onPass(arrived)
      .onFail(cas3ProvisionalBookingRuleSetNode)
      .build()

    val cas3ConfirmedBookingRuleSetNode = builder
      .ruleSet("PASS if the CAS3 booking status is '${Cas3BookingStatus.CONFIRMED.statusLabel}'", cas3NotConfirmedBooking)
      .onPass(bookingConfirmed)
      .onFail(cas3ArrivedBookingRuleSetNode)
      .build()

    val cas3PresentRuleSetNode = builder
      .ruleSet("PASS if a CAS3 application exists", cas3NotPresent)
      .onPass(notSubmitted)
      .onFail(ppcAnswersPresentRuleSetNode).applyContextUpdaterOnFailure(
        cas3NotStartedContextUpdater,
      )
      .build()

    val cas3SubmittedRuleSetNode = builder
      .ruleSet("PASS if the CAS3 application is submitted", cas3NotSubmitted)
      .onPass(submitted)
      .onFail(cas3PresentRuleSetNode)
      .build()

    val cas3NotRejectedRuleSetNode = builder
      .ruleSet("PASS if the CAS3 referral has not been rejected", cas3AssessmentRejected, cas3ApplicationRejected)
      .onPass(cas3SubmittedRuleSetNode)
      .onFail(ppcAnswersPresentRuleSetNode).applyContextUpdaterOnFailure(cas3RejectedContextUpdater)
      .build()

    val cas3AssessmentNotClosedRuleSetNode = builder
      .ruleSet(
        "PASS if the CAS3 assessment status is not '${Cas3AssessmentStatus.CLOSED.statusLabel}'",
        cas3AssessmentClosed,
      )
      .onPass(cas3NotRejectedRuleSetNode)
      .onFail(ppcAnswersPresentRuleSetNode).applyContextUpdaterOnFailure(
        cas3NotStartedNewContextUpdater,
      )
      .build()

    val cas3ActiveBookingRuleSetNode = builder
      .ruleSet(
        "PASS if the CAS3 booking status is not '${Cas3BookingStatus.DEPARTED.statusLabel}' " +
          "or '${Cas3BookingStatus.CLOSED.statusLabel}'",
        cas3DepartedBooking,
        cas3ClosedBooking,
      )
      .onPass(cas3ConfirmedBookingRuleSetNode)
      .onFail(ppcAnswersPresentRuleSetNode).applyContextUpdaterOnFailure(
        cas3NotStartedNewContextUpdater,
      )
      .build()

    return builder
      .ruleSet("PASS if there is a CAS3 booking status", cas3NoBooking)
      .onPass(cas3ActiveBookingRuleSetNode)
      .onFail(cas3AssessmentNotClosedRuleSetNode)
      .build()
  }
}
