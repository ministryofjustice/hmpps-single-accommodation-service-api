package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class PpcEnhancedSupervisionNotNeededRule : Rule<DomainData> {
  override val description =
    "FAIL if enhanced supervision and engagement in rehabilitative work is not " +
      "needed to manage a person's risk on release"
  override val failureReason = FailureReason.RISK_CAN_BE_MANAGED_WITH_OTHER_MEASURES

  override fun evaluate(data: DomainData): RuleResult {
    val isFail = !data.publicProtectionChecker!!.enhancedSupervisionNeeded!!

    return RuleResult(
      description = description,
      ruleStatus = if (isFail) RuleStatus.FAIL else RuleStatus.PASS,
      failureReason = if (isFail) failureReason else null,
    )
  }
}
