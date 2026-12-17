package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

import org.slf4j.LoggerFactory

interface RuleSetEvaluator {
  fun <I> evaluate(
    ruleset: RuleSet<I>,
    data: I,
  ): List<RuleResult>
}

class DefaultRuleSetEvaluator : RuleSetEvaluator {

  private val log = LoggerFactory.getLogger(this::class.java)

  override fun <I> evaluate(ruleset: RuleSet<I>, data: I): List<RuleResult> = ruleset.getRules()
    .map { rule ->
      log.debug("Evaluating rule: {}", rule.description)

      rule.evaluate(data).also {
        log.debug("Rule result: {}", it.ruleStatus)
      }
    }
}
