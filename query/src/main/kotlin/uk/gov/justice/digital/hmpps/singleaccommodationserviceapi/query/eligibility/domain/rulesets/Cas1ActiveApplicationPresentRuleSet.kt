package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1NoActiveApplicationRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class Cas1ActiveApplicationPresentRuleSet(
  noActiveApplication: Cas1NoActiveApplicationRule,
) : RuleSet {
  private val rules: List<Rule> = listOf(
    noActiveApplication,
  )

  override val name: String = "PASS if there is an active CAS1 application"

  override fun getRules(): List<Rule> = rules
}
