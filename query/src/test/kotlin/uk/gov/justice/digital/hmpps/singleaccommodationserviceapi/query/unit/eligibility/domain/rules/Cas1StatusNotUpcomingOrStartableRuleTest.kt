package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1StatusNotUpcomingOrStartableRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Cas1StartabilityEvaluator
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData

class Cas1StatusNotUpcomingOrStartableRuleTest {
  private val description = "FAIL if the CAS1 status is not upcoming, not started or application rejected"

  @Test
  fun `rule passes when CAS1 is startable`() {
    assertStatus(isStartable = true, expected = RuleStatus.PASS)
  }

  @Test
  fun `rule fails when CAS1 is not startable`() {
    assertStatus(
      isStartable = false,
      expected = RuleStatus.FAIL,
      expectedFailureReason = FailureReason.CAS1_NOT_STARTABLE,
    )
  }

  private fun assertStatus(
    isStartable: Boolean,
    expected: RuleStatus,
    expectedFailureReason: FailureReason? = null,
  ) {
    val data = buildDomainData()

    val evaluator = mockk<Cas1StartabilityEvaluator> {
      every { isStartable(data) } returns isStartable
    }

    val rule = Cas1StatusNotUpcomingOrStartableRule(evaluator)

    assertThat(rule.failureReason).isEqualTo(FailureReason.CAS1_NOT_STARTABLE)
    assertThat(rule.evaluate(data)).isEqualTo(
      RuleResult(description, expected, expectedFailureReason),
    )

    verify(exactly = 1) { evaluator.isStartable(data) }
  }
}
