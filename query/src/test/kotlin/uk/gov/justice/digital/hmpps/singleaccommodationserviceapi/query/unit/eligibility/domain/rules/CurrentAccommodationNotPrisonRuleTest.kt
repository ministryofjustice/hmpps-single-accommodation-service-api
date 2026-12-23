package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildAccommodationTypeEntity
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.CurrentAccommodationNotPrisonRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData

class CurrentAccommodationNotPrisonRuleTest {
  private val rule = CurrentAccommodationNotPrisonRule()
  private val description = "FAIL if the person is not in prison"

  @ParameterizedTest
  @CsvSource(
    "true, PASS",
    "false, FAIL",
  )
  fun `only prison accommodation passes`(
    isPrison: Boolean,
    expectedStatus: RuleStatus,
  ) {
    val data = buildDomainData(
      currentAccommodationTypeEntity = buildAccommodationTypeEntity(
        isPrison = isPrison,
      ),
    )

    assertThat(rule.evaluate(data)).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = expectedStatus,
        failureReason =
        if (expectedStatus == RuleStatus.FAIL) FailureReason.NOT_IN_PRISON else null,
      ),
    )
  }

  @Test
  fun `missing current accommodation type fails`() {
    val data = buildDomainData(currentAccommodationTypeEntity = null)

    assertThat(rule.evaluate(data)).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.FAIL,
        failureReason = FailureReason.NOT_IN_PRISON,
      ),
    )
  }
}
