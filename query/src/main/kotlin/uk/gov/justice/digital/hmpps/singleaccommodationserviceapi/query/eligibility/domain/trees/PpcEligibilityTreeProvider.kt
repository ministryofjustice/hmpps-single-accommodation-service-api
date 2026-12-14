package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.Cas1UpcomingOrStartableRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcAnswersPresentRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcEnhancedSupervisionNeededRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcImminentRiskRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcStillRiskWithOtherMeasuresRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class PpcEligibilityTreeProvider(
  private val builder: DecisionTreeBuilder<PpcEligibilityTreeStatus>,
  private val ppcAnswersPresentRuleSet: PpcAnswersPresentRuleSet,
  private val ppcImminentRiskRuleSet: PpcImminentRiskRuleSet,
  private val ppcStillRiskWithOtherMeasuresRuleSet: PpcStillRiskWithOtherMeasuresRuleSet,
  private val ppcEnhancedSupervisionNeededRuleSet: PpcEnhancedSupervisionNeededRuleSet,
  private val cas1UpcomingOrStartableRuleSet: Cas1UpcomingOrStartableRuleSet,
) : EligibilityTreeProvider<PpcEligibilityTreeStatus> {

  private val tree: DecisionNode<PpcEligibilityTreeStatus> by lazy { build() }

  override val treeInfo = EligibilityTreeInfo(
    fullName = "Public protection checker",
    description =
    "Reports whether the public protection checker has been completed and whether a protection need was identified.",
    displayOrder = 7,
  )

  override fun tree(): DecisionNode<PpcEligibilityTreeStatus> = tree

  override fun initialContext(
    data: DomainData,
  ): EvaluationContext<PpcEligibilityTreeStatus> = EvaluationContext(
    data = data,
    currentResult = null,
  )

  @Suppress("LongMethod") // Keep the declarative decision tree wiring in one place.
  private fun build(): DecisionNode<PpcEligibilityTreeStatus> {
    val hide = builder.outcome(PpcEligibilityTreeStatus.HIDE)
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
      .ruleSet(cas1UpcomingOrStartableRuleSet)
      .onPass(notStarted)
      .onFail(hide)
      .build()

    val ppcEnhancedSupervisionNeededRuleSetNode = builder
      .ruleSet(ppcEnhancedSupervisionNeededRuleSet)
      .onPass(completedPpRequiredEnhancedSupervision)
      .onFail(completedPpRequiredOtherMeasures)
      .build()

    val ppcStillRiskWithOtherMeasuresRuleSetNode = builder
      .ruleSet(ppcStillRiskWithOtherMeasuresRuleSet)
      .onPass(ppcEnhancedSupervisionNeededRuleSetNode)
      .onFail(completedPpRequiredOtherMeasures)
      .build()

    val ppcImminentRiskRuleSetNode = builder
      .ruleSet(ppcImminentRiskRuleSet)
      .onPass(ppcStillRiskWithOtherMeasuresRuleSetNode)
      .onFail(completedPpNotRequired)
      .build()

    return builder
      .ruleSet(ppcAnswersPresentRuleSet)
      .onPass(ppcImminentRiskRuleSetNode)
      .onFail(cas1UpcomingOrStartableRuleSetNode)
      .build()
  }
}
