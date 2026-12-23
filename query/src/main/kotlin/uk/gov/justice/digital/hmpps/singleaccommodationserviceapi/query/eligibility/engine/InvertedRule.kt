package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason

/**
 * Wraps a [Rule] and inverts its outcome: PASS becomes FAIL and FAIL becomes PASS.
 */
class InvertedRule<in I>(
  /** The rule whose outcome is inverted. */
  val rule: Rule<I>,
  /** Describes when the inverted rule fails, e.g. "FAIL if …". */
  override val description: String,
  /** Reported when the inverted rule fails, i.e. when [rule] passes. */
  override val failureReason: FailureReason? = null,
) : Rule<I> {
  override fun evaluate(data: I): RuleResult {
    val passes = rule.evaluate(data).ruleStatus == RuleStatus.FAIL

    return RuleResult(
      description = description,
      ruleStatus = if (passes) RuleStatus.PASS else RuleStatus.FAIL,
      failureReason = if (passes) null else failureReason,
    )
  }
}

fun <I> Rule<I>.inverted(description: String, failureReason: FailureReason? = null): Rule<I> = InvertedRule(this, description, failureReason)
