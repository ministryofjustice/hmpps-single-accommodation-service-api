package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcStillRiskWithOtherMeasuresRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class PpcNoRiskWithOtherMeasuresRuleSet(
  private val stillRiskWithOtherMeasures: PpcStillRiskWithOtherMeasuresRule,
) : RuleSet {
  override val name =
    "PASS if licence conditions, along with stable accommodation and support, would " +
      "be enough to manage a person's risk on release"

  override fun getRules(): List<Rule> = listOf(stillRiskWithOtherMeasures)
}
