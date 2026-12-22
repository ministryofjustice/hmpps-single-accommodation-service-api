package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.RiskLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildRoshLevel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.NoHighRoshLevelRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.toCas2EligibilityInput
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData

class NoHighRoshLevelRuleTest {
  private val rule = NoHighRoshLevelRule()
  private val description = "FAIL if the person has no 'High' ROSH level"

  @Test
  fun `person passes when they have a high ROSH level`() {
    val data = buildDomainData(roshLevel = buildRoshLevel(code = RiskLevel.HIGH.code))

    assertThat(rule.evaluate(data.toCas2EligibilityInput()))
      .isEqualTo(RuleResult(description = description, ruleStatus = RuleStatus.PASS))
  }

  @ParameterizedTest
  @EnumSource(value = RiskLevel::class, names = ["HIGH"], mode = EnumSource.Mode.EXCLUDE)
  fun `person fails when they have a non-high ROSH level`(riskLevel: RiskLevel) {
    val data = buildDomainData(roshLevel = buildRoshLevel(code = riskLevel.code))

    assertThat(rule.evaluate(data.toCas2EligibilityInput())).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.FAIL,
        failureReason = FailureReason.HAS_NO_HIGH_ROSH_LEVEL,
      ),
    )
  }

  @Test
  fun `person fails when they have no ROSH level`() {
    val data = buildDomainData(roshLevel = null)

    assertThat(rule.evaluate(data.toCas2EligibilityInput())).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.FAIL,
        failureReason = FailureReason.HAS_NO_HIGH_ROSH_LEVEL,
      ),
    )
  }

  @Test
  fun `rule has correct description`() {
    assertThat(rule.description).isEqualTo(description)
  }
}
