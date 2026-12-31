package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1StatusNotUpcomingOrStartableRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.CurrentAccommodationNotPrisonRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcAnswersNotPresentRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcEnhancedSupervisionNotNeededRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcNoImminentRiskRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcNoRiskWithOtherMeasuresRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RulesEngine
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class PpcEligibilityTreeProvider(
  @param:Qualifier("defaultRulesEngine")
  private val engine: RulesEngine,
  private val ppcAnswersNotPresent: PpcAnswersNotPresentRule,
  private val ppcNoImminentRisk: PpcNoImminentRiskRule,
  private val ppcNoRiskWithOtherMeasures: PpcNoRiskWithOtherMeasuresRule,
  private val ppcEnhancedSupervisionNotNeeded: PpcEnhancedSupervisionNotNeededRule,
  private val cas1StatusNotUpcomingOrStartable: Cas1StatusNotUpcomingOrStartableRule,
  private val currentAccommodationNotPrison: CurrentAccommodationNotPrisonRule,
) : EligibilityTreeProvider<DomainData, PpcEligibilityTreeStatus> {

  private val tree: DecisionNode<DomainData, PpcEligibilityTreeStatus> by lazy { build() }

  private val builder by lazy { DecisionTreeBuilder<DomainData, PpcEligibilityTreeStatus>(engine, treeInfo) }

  override val treeInfo = EligibilityTreeInfo(
    id = "PPC",
    fullName = "Public protection checker",
    description =
    "Reports whether the public protection checker has been completed and whether a protection need was identified.",
    displayOrder = 7,
  )

  override fun tree(): DecisionNode<DomainData, PpcEligibilityTreeStatus> = tree

  override fun initialContext(
    data: DomainData,
  ): EvaluationContext<DomainData, PpcEligibilityTreeStatus> = EvaluationContext(
    data = data,
    currentResult = null,
  )

  @Suppress("LongMethod") // Keep the declarative decision tree wiring in one place.
  private fun build(): DecisionNode<DomainData, PpcEligibilityTreeStatus> {
    val notEligible = builder.outcome(PpcEligibilityTreeStatus.NOT_ELIGIBLE)
    val notStarted = builder.outcome(PpcEligibilityTreeStatus.NOT_STARTED)

    val completedPpNotRequired = builder.outcome(
      PpcEligibilityTreeStatus.COMPLETED_PUBLIC_PROTECTION_NOT_REQUIRED,
    )
    val completedPpRequiredEnhancedSupervision = builder.outcome(
      PpcEligibilityTreeStatus.COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION,
    )
    val completedPpRequiredOtherMeasures = builder.outcome(
      PpcEligibilityTreeStatus.COMPLETED_PUBLIC_PROTECTION_REQUIRED_OTHER_MEASURES,
    )

    val cas1UpcomingOrStartableRuleSetNode = builder
      .ruleSet("PASS if the CAS1 application could be started", cas1StatusNotUpcomingOrStartable)
      .onPass(notStarted)
      .onFail(notEligible)
      .build()

    val ppcEnhancedSupervisionNeededRuleSetNode = builder
      .ruleSet(
        "PASS if enhanced supervision and engagement in rehabilitative work is needed to " +
          "manage a person's risk on release",
        ppcEnhancedSupervisionNotNeeded,
      )
      .onPass(completedPpRequiredEnhancedSupervision)
      .onFail(completedPpRequiredOtherMeasures)
      .build()

    val ppcStillRiskWithOtherMeasuresRuleSetNode = builder
      .ruleSet(
        "PASS if licence conditions, along with stable accommodation and support, would " +
          "not be enough to manage a person's risk on release",
        ppcNoRiskWithOtherMeasures,
      )
      .onPass(ppcEnhancedSupervisionNeededRuleSetNode)
      .onFail(completedPpRequiredOtherMeasures)
      .build()

    val ppcImminentRiskRuleSetNode = builder
      .ruleSet("PASS if the person poses an imminent risk of serious harm to others on release", ppcNoImminentRisk)
      .onPass(ppcStillRiskWithOtherMeasuresRuleSetNode)
      .onFail(completedPpNotRequired)
      .build()

    val ppcAnswersSubmittedRuleSetNode = builder
      .ruleSet("PASS if PPC answers have been submitted", ppcAnswersNotPresent)
      .onPass(ppcImminentRiskRuleSetNode)
      .onFail(cas1UpcomingOrStartableRuleSetNode)
      .build()

    return builder
      .ruleSet("PASS if the person is in prison", currentAccommodationNotPrison)
      .onPass(ppcAnswersSubmittedRuleSetNode)
      .onFail(notEligible)
      .build()
  }
}
