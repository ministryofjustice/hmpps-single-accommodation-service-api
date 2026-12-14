package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcHigherSupervisionQuestionNotCompleteRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class PpcHigherSupervisionQuestionCompleteRuleSet(
  private val higherSupervisionQuestionNotComplete: PpcHigherSupervisionQuestionNotCompleteRule,
) : RuleSet {
  override val name = "PASS if Question 3, Higher levels of supervision, is complete"

  override fun getRules(): List<Rule> = listOf(higherSupervisionQuestionNotComplete)
}
