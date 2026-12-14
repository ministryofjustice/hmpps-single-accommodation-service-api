package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1StatusNotUpcomingOrStartableRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class Cas1UpcomingOrStartableRuleSet(
  private val cas1StatusRule: Cas1StatusNotUpcomingOrStartableRule,
) : RuleSet {
  override val name = "PASS if the CAS1 application could be started"

  override fun getRules(): List<Rule> = listOf(cas1StatusRule)
}
