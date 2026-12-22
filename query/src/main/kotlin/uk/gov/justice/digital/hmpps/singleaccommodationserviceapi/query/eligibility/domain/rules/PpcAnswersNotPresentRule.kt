package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class PpcAnswersNotPresentRule : Rule<DomainData> {
  override val description = "FAIL if PPC answers have not been submitted"
  override val failureReason = FailureReason.NO_PPC_ANSWERS

  override fun evaluate(data: DomainData): RuleResult {
    val answersMissing = data.publicProtectionChecker == null
    return RuleResult(
      description = description,
      ruleStatus = if (answersMissing) RuleStatus.FAIL else RuleStatus.PASS,
      failureReason = if (answersMissing) failureReason else null,
    )
  }
}
