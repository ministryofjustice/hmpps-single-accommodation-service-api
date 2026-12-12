package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcAnswersPresentRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcPublicProtectionNotRequiredRuleSet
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
  private val ppcPublicProtectionNotRequiredRuleSet: PpcPublicProtectionNotRequiredRuleSet,
  private val ppcRequiredRuleSet: PpcRequiredRuleSet,
) : EligibilityTreeProvider<PpcEligibilityTreeStatus> {

  private val tree: DecisionNode<PpcEligibilityTreeStatus> by lazy { build() }

  private val builder by lazy { DecisionTreeBuilder<PpcEligibilityTreeStatus>(engine, treeInfo) }

  override val treeInfo = EligibilityTreeInfo(
    id = "PPC",
    name = "PPC",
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
    val completedPpRequired = builder.outcome(
      PpcEligibilityTreeStatus.COMPLETED_PUBLIC_PROTECTION_REQUIRED,
    )

    val ppcRequiredRuleSetNode = builder
      .ruleSet(ppcRequiredRuleSet)
      .onPass(notStarted)
      .onFail(notRequired)
      .build()

    val ppcPublicProtectionNotRequiredRuleSetNode = builder
      .ruleSet(ppcPublicProtectionNotRequiredRuleSet)
      .onPass(completedPpNotRequired)
      .onFail(completedPpRequired)
      .build()

    return builder
      .ruleSet(ppcAnswersPresentRuleSet)
      .onPass(ppcPublicProtectionNotRequiredRuleSetNode)
      .onFail(ppcRequiredRuleSetNode)
      .build()
  }
}
