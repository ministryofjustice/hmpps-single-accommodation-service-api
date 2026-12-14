package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcNoImminentRiskRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class PpcImminentRiskRuleSet(
  private val noImminentRisk: PpcNoImminentRiskRule,
) : RuleSet {
  override val name = "PASS if the person poses an imminent risk of serious harm to others on release"

  override fun getRules(): List<Rule> = listOf(noImminentRisk)
}
