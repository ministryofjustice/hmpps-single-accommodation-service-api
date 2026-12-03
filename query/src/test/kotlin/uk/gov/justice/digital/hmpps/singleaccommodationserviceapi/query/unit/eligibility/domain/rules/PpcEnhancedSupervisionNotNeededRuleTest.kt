package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildPublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcEnhancedSupervisionNotNeededRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData

class PpcEnhancedSupervisionNotNeededRuleTest {
  private val rule = PpcEnhancedSupervisionNotNeededRule()
  private val description =
    "FAIL if enhanced supervision and engagement in rehabilitative work is not needed to " +
      "manage a person's risk on release"

  @ParameterizedTest
  @CsvSource("true, PASS", "false, FAIL", ", PASS")
  fun `rule fails only when enhanced supervision is not needed`(answer: Boolean?, expectedStatus: RuleStatus) {
    val answers = buildPublicProtectionCheckerAnswersDto(enhancedSupervisionNeeded = answer)

    assertThat(rule.evaluate(buildDomainData(publicProtectionChecker = answers))).isEqualTo(
      RuleResult(description, expectedStatus),
    )
  }
}
