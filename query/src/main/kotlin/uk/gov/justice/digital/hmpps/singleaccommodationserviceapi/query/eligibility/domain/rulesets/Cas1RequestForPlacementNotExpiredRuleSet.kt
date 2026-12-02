package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1RequestForPlacementExpiredRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class Cas1RequestForPlacementNotExpiredRuleSet(
  requestForPlacementExpired: Cas1RequestForPlacementExpiredRule,
) : RuleSet {
  private val rules: List<Rule> = listOf(
    requestForPlacementExpired,
  )

  override val name: String = "PASS if there is an unexpired CAS1 request for placement"

  override fun getRules(): List<Rule> = rules
}
