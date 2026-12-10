package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas2NotInflightRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class Cas2InFlightRuleSet(
  notInflight: Cas2NotInflightRule,
) : RuleSet {
  private val rules: List<Rule> = listOf(notInflight)
  override val name: String = "PASS if the CAS2 assessment status is in-flight"
  override fun getRules(): List<Rule> = rules
}
