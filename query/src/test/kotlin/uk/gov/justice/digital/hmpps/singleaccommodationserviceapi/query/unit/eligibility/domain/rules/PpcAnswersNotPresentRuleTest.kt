package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.factories.buildPublicProtectionCheckerAnswersDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.PpcAnswersNotPresentRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData

class PpcAnswersNotPresentRuleTest {
  private val rule = PpcAnswersNotPresentRule()
  private val description = "FAIL if PPC answers have not been submitted"

  @Test
  fun `submitted answers pass even when all answers are no`() {
    val data = buildDomainData(
      publicProtectionChecker = buildPublicProtectionCheckerAnswersDto(
        isImminentRisk = false,
        otherMeasuresReduceRisk = false,
        enhancedSupervisionNeeded = false,
      ),
    )

    assertThat(rule.evaluate(data)).isEqualTo(RuleResult(description, RuleStatus.PASS))
  }

  @Test
  fun `missing answers fail with NO_PPC_ANSWERS`() {
    val data = buildDomainData(publicProtectionChecker = null)

    assertThat(rule.evaluate(data)).isEqualTo(RuleResult(description, RuleStatus.FAIL, FailureReason.NO_PPC_ANSWERS))
  }
}
