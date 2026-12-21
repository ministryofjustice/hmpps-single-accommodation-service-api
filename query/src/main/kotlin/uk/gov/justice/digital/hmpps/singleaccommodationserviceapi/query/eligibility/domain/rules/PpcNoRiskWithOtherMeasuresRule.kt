package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class PpcNoRiskWithOtherMeasuresRule : Rule<DomainData> {
  override val description =
    "FAIL if licence conditions, along with stable accommodation and support, would " +
      "be enough to manage a person's risk on release"

  override val failureReason = FailureReason.RISK_CAN_BE_MANAGED_WITH_OTHER_MEASURES

  override fun evaluate(data: DomainData): RuleResult {
    val isFail = data.publicProtectionChecker!!.otherMeasuresReduceRisk!!

    return RuleResult(
      description = description,
      ruleStatus = if (isFail) {
        RuleStatus.FAIL
      } else {
        RuleStatus.PASS
      },
      failureReason = if (isFail) {
        failureReason
      } else {
        null
      },
    )
  }
}
