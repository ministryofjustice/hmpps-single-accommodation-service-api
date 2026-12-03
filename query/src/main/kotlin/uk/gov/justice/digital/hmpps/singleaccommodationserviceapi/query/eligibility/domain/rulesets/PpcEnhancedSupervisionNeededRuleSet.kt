package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcEnhancedSupervisionNotNeededRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class PpcEnhancedSupervisionNeededRuleSet(
  private val enhancedSupervisionNotNeeded: PpcEnhancedSupervisionNotNeededRule,
) : RuleSet {
  override val name =
    "PASS if enhanced supervision and engagement in rehabilitative work is needed to " +
      "manage a person's risk on release"

  override fun getRules(): List<Rule> = listOf(enhancedSupervisionNotNeeded)
}
