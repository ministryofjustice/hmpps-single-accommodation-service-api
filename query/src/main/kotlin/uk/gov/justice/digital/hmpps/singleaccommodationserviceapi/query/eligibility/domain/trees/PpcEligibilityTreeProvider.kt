package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcAnswersPresentRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcPublicProtectionNotRequiredRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcRequiredRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class PpcEligibilityTreeProvider(
  private val builder: DecisionTreeBuilder<EligibilityTreeResultStatus>,
  private val ppcAnswersPresentRuleSet: PpcAnswersPresentRuleSet,
  private val ppcPublicProtectionNotRequiredRuleSet: PpcPublicProtectionNotRequiredRuleSet,
  private val ppcRequiredRuleSet: PpcRequiredRuleSet,
) : EligibilityTreeProvider<EligibilityTreeResultStatus> {

  private val tree: DecisionNode<EligibilityTreeResultStatus> by lazy { build() }

  override val treeInfo = EligibilityTreeInfo(
    fullName = "Public protection checker",
    description =
    "Reports whether the public protection checker has been completed and whether a protection need was identified.",
    displayOrder = 7,
  )

  override fun tree(): DecisionNode<EligibilityTreeResultStatus> = tree

  override fun initialContext(data: DomainData): EvaluationContext<EligibilityTreeResultStatus> = EvaluationContext(
    data = data,
    currentResult = null,
  )

  private fun build(): DecisionNode<EligibilityTreeResultStatus> {
    val notRequired = builder.outcome(EligibilityTreeResultStatus.PPC_NOT_REQUIRED)
    val notStarted = builder.outcome(EligibilityTreeResultStatus.PPC_NOT_STARTED)
    val completedPpNotRequired = builder.outcome(
      EligibilityTreeResultStatus.PPC_COMPLETED_PUBLIC_PROTECTION_NOT_REQUIRED,
    )
    val completedPpRequired = builder.outcome(EligibilityTreeResultStatus.PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED)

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
