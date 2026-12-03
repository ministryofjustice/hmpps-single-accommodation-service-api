package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcRiskRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class PpcNoRiskRuleSet(
  private val ppcRiskRule: PpcRiskRule,
) : RuleSet {
  override val name = "PASS if no risk"

  override fun getRules(): List<Rule> = listOf(ppcRiskRule)
}
