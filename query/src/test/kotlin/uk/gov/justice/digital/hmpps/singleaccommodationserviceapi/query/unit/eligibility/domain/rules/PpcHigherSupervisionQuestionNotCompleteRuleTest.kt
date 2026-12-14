package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildPublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcHigherSupervisionQuestionNotCompleteRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData

class PpcHigherSupervisionQuestionNotCompleteRuleTest {
  private val rule = PpcHigherSupervisionQuestionNotCompleteRule()
  private val description = "FAIL if Question 3, Higher levels of supervision, is not complete"

  @ParameterizedTest
  @CsvSource("true, PASS", "false, PASS", ", FAIL")
  fun `rule fails only when the higher supervision question has not been answered`(
    answer: Boolean?,
    expectedStatus: RuleStatus,
  ) {
    val answers = buildPublicProtectionCheckerAnswersDto(enhancedSupervisionNeeded = answer)

    assertThat(rule.evaluate(buildDomainData(publicProtectionChecker = answers))).isEqualTo(
      RuleResult(description, expectedStatus),
    )
  }
}
