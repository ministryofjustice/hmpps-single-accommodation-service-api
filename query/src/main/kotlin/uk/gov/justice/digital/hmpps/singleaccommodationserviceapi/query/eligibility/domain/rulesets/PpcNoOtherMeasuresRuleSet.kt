package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcOtherMeasuresRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class PpcNoOtherMeasuresRuleSet(
  private val ppcOtherMeasuresRule: PpcOtherMeasuresRule,
) : RuleSet {
  override val name = "PASS if no other measures are required"

  override fun getRules(): List<Rule> = listOf(ppcOtherMeasuresRule)
}
