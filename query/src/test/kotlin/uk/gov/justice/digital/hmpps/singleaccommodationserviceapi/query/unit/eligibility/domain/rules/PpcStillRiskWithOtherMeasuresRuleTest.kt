package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildPublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcStillRiskWithOtherMeasuresRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData

class PpcStillRiskWithOtherMeasuresRuleTest {
  private val rule = PpcStillRiskWithOtherMeasuresRule()
  private val description =
    "FAIL if licence conditions, along with stable accommodation and support, would not " +
      "be enough to manage a person's risk on release"

  @ParameterizedTest
  @CsvSource("true, PASS", "false, FAIL", ", PASS")
  fun `rule fails only when other measures would not be enough to manage the risk`(
    answer: Boolean?,
    expectedStatus: RuleStatus,
  ) {
    val answers = buildPublicProtectionCheckerAnswersDto(otherMeasuresReduceRisk = answer)

    assertThat(rule.evaluate(buildDomainData(publicProtectionChecker = answers))).isEqualTo(
      RuleResult(description, expectedStatus),
    )
  }
}
