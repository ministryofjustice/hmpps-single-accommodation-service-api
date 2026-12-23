package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.engine

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.inverted

class InvertedRuleTest {
  private val description = "FAIL if the wrapped rule passes"

  private fun ruleReturning(status: RuleStatus) = object : Rule<Unit> {
    override val description = "FAIL if the wrapped rule fails"
    override val failureReason = FailureReason.CAS1_NOT_STARTABLE
    override fun evaluate(data: Unit) = RuleResult(
      description = description,
      ruleStatus = status,
      failureReason = if (status == RuleStatus.FAIL) failureReason else null,
    )
  }

  @Test
  fun `wrapped rule passing makes the inverted rule fail with its own failure reason`() {
    val rule = ruleReturning(RuleStatus.PASS).inverted(description, FailureReason.CAS1_STARTABLE)

    assertThat(rule.evaluate(Unit)).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.FAIL,
        failureReason = FailureReason.CAS1_STARTABLE,
      ),
    )
    assertThat(rule.description).isEqualTo(description)
    assertThat(rule.failureReason).isEqualTo(FailureReason.CAS1_STARTABLE)
  }

  @Test
  fun `wrapped rule passing makes the inverted rule fail without a failure reason when none is given`() {
    val rule = ruleReturning(RuleStatus.PASS).inverted(description)

    assertThat(rule.evaluate(Unit)).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.FAIL,
      ),
    )
  }

  @Test
  fun `wrapped rule failing makes the inverted rule pass`() {
    val rule = ruleReturning(RuleStatus.FAIL).inverted(description, FailureReason.CAS1_STARTABLE)

    assertThat(rule.evaluate(Unit)).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.PASS,
      ),
    )
  }
}
