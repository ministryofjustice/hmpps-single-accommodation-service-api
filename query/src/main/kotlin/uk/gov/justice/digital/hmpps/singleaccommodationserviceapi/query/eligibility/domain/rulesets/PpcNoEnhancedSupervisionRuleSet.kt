package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcEnhancedSupervisionRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class PpcNoEnhancedSupervisionRuleSet(
  private val ppcEnhancedSupervisionRule: PpcEnhancedSupervisionRule,
) : RuleSet {
  override val name = "PASS if risk can be managed with control measures and support"

  override fun getRules(): List<Rule> = listOf(ppcEnhancedSupervisionRule)
}
