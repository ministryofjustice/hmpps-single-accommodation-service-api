package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildPublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcNoImminentRiskRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData

class PpcNoImminentRiskRuleTest {
  private val rule = PpcNoImminentRiskRule()
  private val description = "FAIL if the person does not pose an imminent risk of serious harm to others on release"

  @ParameterizedTest
  @CsvSource("true, PASS", "false, FAIL")
  fun `rule fails only when the person does not pose an imminent risk`(answer: Boolean, expectedStatus: RuleStatus) {
    val answers = buildPublicProtectionCheckerAnswersDto(isImminentRisk = answer)

    assertThat(rule.evaluate(buildDomainData(publicProtectionChecker = answers))).isEqualTo(
      RuleResult(
        description,
        expectedStatus,
        failureReason = if (answer == false) FailureReason.NO_IMMINENT_RISK else null,
      ),
    )
  }
}
