package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.PpcEligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class PpcStatusEnhancedSupervisionRequiredRule(
  private val ppcTree: PpcEligibilityTreeProvider,
) : Rule<DomainData> {
  override val description = "FAIL if the public protection checker outcome requires enhanced supervision"
  override val failureReason = FailureReason.PPC_ENHANCED_SUPERVISION_REQUIRED

  override fun evaluate(data: DomainData): RuleResult {
    val status = ppcTree.tree().eval(ppcTree.initialContext(data)).serviceStatus
    val requiresEnhancedSupervision = status == PpcEligibilityTreeStatus.COMPLETED_PUBLIC_PROTECTION_REQUIRED_ENHANCED_SUPERVISION

    return RuleResult(
      description = description,
      ruleStatus = if (requiresEnhancedSupervision) RuleStatus.FAIL else RuleStatus.PASS,
      failureReason = if (requiresEnhancedSupervision) failureReason else null,
    )
  }
}
