package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.TierNotBToCRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.toCas2EligibilityInput
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData

class TierNotBToCRuleTest {
  private val description = "FAIL if the person's tier is not B or C"

  @ParameterizedTest
  @ValueSource(strings = ["B", "C"])
  fun `person passes when tier score is a valid B or C value`(tierScore: String) {
    val data = buildDomainData(
      tierScore = tierScore,
    )

    val result = TierNotBToCRule().evaluate(data.toCas2EligibilityInput())

    assertThat(result).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.PASS,
      ),
    )
  }

  @ParameterizedTest
  @ValueSource(strings = ["A", "D", "E", "F", "G", "MISSING", "NOT_SUPERVISED"])
  fun `person fails when tier score is missing or unsupervised`(tierScore: String) {
    val data = buildDomainData(
      tierScore = tierScore,
    )

    val result = TierNotBToCRule().evaluate(data.toCas2EligibilityInput())

    assertThat(result).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.FAIL,
        failureReason = FailureReason.INVALID_TIER,
      ),
    )
  }

  @Test
  fun `person fails when tier score is null`() {
    val data = buildDomainData(
      tierScore = null,
    )

    val result = TierNotBToCRule().evaluate(data.toCas2EligibilityInput())

    assertThat(result).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.FAIL,
        failureReason = FailureReason.INVALID_TIER,
      ),
    )
  }

  @Test
  fun `rule has correct description`() {
    assertThat(TierNotBToCRule().description)
      .isEqualTo(description)
  }
}
