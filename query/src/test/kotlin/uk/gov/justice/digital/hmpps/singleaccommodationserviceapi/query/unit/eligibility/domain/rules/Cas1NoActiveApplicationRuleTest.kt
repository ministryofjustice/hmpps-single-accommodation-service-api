package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ExternalRequestForPlacementOutcomeDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1NoActiveApplicationRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas1ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData

class Cas1NoActiveApplicationRuleTest {
  private val description = "FAIL if there is no active CAS1 application"

  @Test
  fun `application is present so rule passes`() {
    val data = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(buildCas1ApplicationV2(), currentOutcome = null),
    )

    val result = Cas1NoActiveApplicationRule().evaluate(data)

    assertThat(result).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.PASS,
      ),
    )
  }

  @Test
  fun `application is not present so rule fails`() {
    val data = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(
        activeApplication = null,
        currentOutcomeApplication = buildCas1ApplicationV2(),
        currentOutcome = buildCas1ExternalRequestForPlacementOutcomeDto(),
      ),
    )

    val result = Cas1NoActiveApplicationRule().evaluate(data)

    assertThat(result).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.FAIL,
      ),
    )
  }
}
