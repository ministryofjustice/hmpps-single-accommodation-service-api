package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildPublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcNoRiskWithOtherMeasuresRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData

class PpcNoRiskWithOtherMeasuresRuleTest {
  private val rule = PpcNoRiskWithOtherMeasuresRule()
  private val description =
    "FAIL if licence conditions, along with stable accommodation and support, would " +
      "be enough to manage a person's risk on release"

  @ParameterizedTest
  @CsvSource("true, FAIL", "false, PASS")
  fun `rule fails when other measures would be enough to manage the risk`(
    answer: Boolean?,
    expectedStatus: RuleStatus,
  ) {
    val answers = buildPublicProtectionCheckerAnswersDto(otherMeasuresReduceRisk = answer)

    assertThat(rule.evaluate(buildDomainData(publicProtectionChecker = answers))).isEqualTo(
      RuleResult(
        description,
        expectedStatus,
        failureReason = if (answer == true) FailureReason.RISK_CAN_BE_MANAGED_WITH_OTHER_MEASURES else null,
      ),
    )
  }
}
