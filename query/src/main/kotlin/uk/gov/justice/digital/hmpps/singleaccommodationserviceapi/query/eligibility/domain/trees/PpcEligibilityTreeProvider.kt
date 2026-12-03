package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceResultV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceStatusV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.ServiceType
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcAnswersPresentRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcNoEnhancedSupervisionRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcNoOtherMeasuresRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcNoRiskRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets.PpcRequiredRuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionNode
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.DecisionTreeBuilder
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class PpcEligibilityTreeProvider(
  private val builder: DecisionTreeBuilder,
  private val ppcAnswersPresentRuleSet: PpcAnswersPresentRuleSet,
  private val ppcNoRiskRuleSet: PpcNoRiskRuleSet,
  private val ppcNoOtherMeasuresRuleSet: PpcNoOtherMeasuresRuleSet,
  private val ppcNoEnhancedSupervisionRuleSet: PpcNoEnhancedSupervisionRuleSet,
  private val ppcRequiredRuleSet: PpcRequiredRuleSet,
) : EligibilityTreeProvider {

  private val tree: DecisionNode by lazy { build() }

  override val treeInfo = EligibilityTreeInfo(
    fullName = "Public protection checker",
    description =
    "Reports whether the public protection checker has been completed and whether a protection need was identified.",
    displayOrder = 7,
  )

  override fun tree(): DecisionNode = tree

  override fun initialContext(data: DomainData): EvaluationContext = EvaluationContext(
    data = data,
    currentResult = null,
  )

  private fun build(): DecisionNode {
    val notRequired = builder.notRequired(ServiceType.PPC)
    val notStarted = builder.outcome(ServiceResultV2(serviceStatus = ServiceStatusV2.PPC_NOT_STARTED))
    val completedPpNotRequired = builder.outcome(
      ServiceResultV2(serviceStatus = ServiceStatusV2.PPC_COMPLETED_PUBLIC_PROTECTION_NOT_REQUIRED),
    )
    val completedPpRequiredEnhancedSupervision = builder.outcome(
      ServiceResultV2(serviceStatus = ServiceStatusV2.PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION),
    )
    val completedPpRequiredOtherMeasures = builder.outcome(
      ServiceResultV2(serviceStatus = ServiceStatusV2.PPC_COMPLETED_PUBLIC_PROTECTION_REQUIRED_OTHER_MEASURES),
    )

    val ppcRequiredRuleSetNode = builder
      .ruleSet(ppcRequiredRuleSet)
      .onPass(notStarted)
      .onFail(notRequired)
      .build()

    val ppcNoEnhancedSupervisionRuleSetNode = builder
      .ruleSet(ppcNoEnhancedSupervisionRuleSet)
      .onPass(completedPpRequiredOtherMeasures)
      .onFail(completedPpRequiredEnhancedSupervision)
      .build()

    val ppcNoOtherMeasuresRuleSetNode = builder
      .ruleSet(ppcNoOtherMeasuresRuleSet)
      .onPass(ppcNoEnhancedSupervisionRuleSetNode)
      .onFail(completedPpRequiredOtherMeasures)
      .build()

    val ppcNoRiskRuleSetNode = builder
      .ruleSet(ppcNoRiskRuleSet)
      .onPass(completedPpNotRequired)
      .onFail(ppcNoOtherMeasuresRuleSetNode)
      .build()

    return builder
      .ruleSet(ppcAnswersPresentRuleSet)
      .onPass(ppcNoRiskRuleSetNode)
      .onFail(ppcRequiredRuleSetNode)
      .build()
  }
}
