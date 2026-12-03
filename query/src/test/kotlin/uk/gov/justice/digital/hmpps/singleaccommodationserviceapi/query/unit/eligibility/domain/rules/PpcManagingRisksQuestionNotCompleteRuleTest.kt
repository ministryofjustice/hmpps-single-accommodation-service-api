package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildPublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcManagingRisksQuestionNotCompleteRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData

class PpcManagingRisksQuestionNotCompleteRuleTest {
  private val rule = PpcManagingRisksQuestionNotCompleteRule()
  private val description = "FAIL if Question 2, Managing risks and needs, is not complete"

  @ParameterizedTest
  @CsvSource("true, PASS", "false, PASS", ", FAIL")
  fun `rule fails only when the managing risks question has not been answered`(
    answer: Boolean?,
    expectedStatus: RuleStatus,
  ) {
    val answers = buildPublicProtectionCheckerAnswersDto(otherMeasuresReduceRisk = answer)

    assertThat(rule.evaluate(buildDomainData(publicProtectionChecker = answers))).isEqualTo(
      RuleResult(description, expectedStatus),
    )
  }
}
