package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcAnswersPresentRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcEnhancedSupervisionNeededRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcHigherSupervisionQuestionCompleteRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcImminentRiskRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcManagingRiskQuestionCompleteRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcNoRiskWithOtherMeasuresRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcRequiredRuleSet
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
  private val ppcAnswersPresentRuleSet: PpcAnswersPresentRuleSet,
  private val ppcImminentRiskRuleSet: PpcImminentRiskRuleSet,
  private val ppcNoRiskWithOtherMeasuresRuleSet: PpcNoRiskWithOtherMeasuresRuleSet,
  private val ppcEnhancedSupervisionNeededRuleSet: PpcEnhancedSupervisionNeededRuleSet,
  private val ppcRequiredRuleSet: PpcRequiredRuleSet,
  private val ppcManagingRiskQuestionCompleteRuleSet: PpcManagingRiskQuestionCompleteRuleSet,
  private val ppcHigherSupervisionQuestionCompleteRuleSet: PpcHigherSupervisionQuestionCompleteRuleSet,
) : EligibilityTreeProvider<PpcEligibilityTreeStatus> {

  private val tree: DecisionNode<PpcEligibilityTreeStatus> by lazy { build() }

  private val builder by lazy { DecisionTreeBuilder<PpcEligibilityTreeStatus>(engine, treeInfo) }

  override val treeInfo = EligibilityTreeInfo(
    id = "PPC",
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

  private fun build(): DecisionNode<PpcEligibilityTreeStatus> {
    val notRequired = builder.outcome(PpcEligibilityTreeStatus.NOT_REQUIRED)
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

    val ppcRequiredRuleSetNode = builder
      .ruleSet(ppcRequiredRuleSet)
      .onPass(notStarted)
      .onFail(notRequired)
      .build()

    val ppcEnhancedSupervisionNeededRuleSetNode = builder
      .ruleSet(ppcEnhancedSupervisionNeededRuleSet)
      .onPass(completedPpRequiredEnhancedSupervision)
      .onFail(completedPpRequiredOtherMeasures)
      .build()

    val ppcHigherSupervisionQuestionCompleteRuleSetNode = builder
      .ruleSet(ppcHigherSupervisionQuestionCompleteRuleSet)
      .onPass(ppcEnhancedSupervisionNeededRuleSetNode)
      .onFail(notStarted)
      .build()

    val ppcNoRiskWithOtherMeasuresRuleSetNode = builder
      .ruleSet(ppcNoRiskWithOtherMeasuresRuleSet)
      .onPass(completedPpRequiredOtherMeasures)
      .onFail(ppcHigherSupervisionQuestionCompleteRuleSetNode)
      .build()

    val ppcManagingRiskQuestionCompleteRuleSetNode = builder
      .ruleSet(ppcManagingRiskQuestionCompleteRuleSet)
      .onPass(ppcNoRiskWithOtherMeasuresRuleSetNode)
      .onFail(notStarted)
      .build()

    val ppcImminentRiskRuleSetNode = builder
      .ruleSet(ppcImminentRiskRuleSet)
      .onPass(ppcManagingRiskQuestionCompleteRuleSetNode)
      .onFail(completedPpNotRequired)
      .build()

    return builder
      .ruleSet(ppcAnswersPresentRuleSet)
      .onPass(ppcImminentRiskRuleSetNode)
      .onFail(ppcRequiredRuleSetNode)
      .build()
  }
}
