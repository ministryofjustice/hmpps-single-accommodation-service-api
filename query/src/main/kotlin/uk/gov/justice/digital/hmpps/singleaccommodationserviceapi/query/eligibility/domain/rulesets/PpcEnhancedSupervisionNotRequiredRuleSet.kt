package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcStatusEnhancedSupervisionRequiredRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class PpcEnhancedSupervisionNotRequiredRuleSet(
  private val enhancedSupervisionRequired: PpcStatusEnhancedSupervisionRequiredRule,
) : RuleSet {
  override val name = "PASS if the PPC outcome does not require enhanced supervision"

  override fun getRules(): List<Rule> = listOf(enhancedSupervisionRequired)
}
