package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.NoHighRoshLevelRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class HasHighRoshLevelRuleSet(
  noHighRoshLevel: NoHighRoshLevelRule,
) : RuleSet {
  private val rules: List<Rule> = listOf(
    noHighRoshLevel,
  )
  override val name: String = "PASS if the person has a 'High' ROSH level"

  override fun getRules(): List<Rule> = rules
}
