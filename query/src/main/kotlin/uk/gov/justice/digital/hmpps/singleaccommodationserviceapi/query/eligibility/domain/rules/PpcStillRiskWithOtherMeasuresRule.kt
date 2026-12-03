package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class PpcStillRiskWithOtherMeasuresRule : Rule {
  override val description =
    "FAIL if licence conditions, along with stable accommodation and support, would " +
      "not be enough to manage a person's risk on release"

  override fun evaluate(data: DomainData) = RuleResult(
    description = description,
    ruleStatus = if (data.publicProtectionChecker!!.otherMeasuresReduceRisk == false) {
      RuleStatus.FAIL
    } else {
      RuleStatus.PASS
    },
  )
}
