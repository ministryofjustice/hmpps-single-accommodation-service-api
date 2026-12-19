package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.HasNextAccommodation

@Component
class NoNextAccommodationRule : Rule<HasNextAccommodation> {
  override val description = "FAIL if the person has no next accommodation"

  override fun evaluate(data: HasNextAccommodation) = RuleResult(
    description = description,
    ruleStatus = if (data.nextAccommodations.isEmpty()) RuleStatus.FAIL else RuleStatus.PASS,
  )
}
