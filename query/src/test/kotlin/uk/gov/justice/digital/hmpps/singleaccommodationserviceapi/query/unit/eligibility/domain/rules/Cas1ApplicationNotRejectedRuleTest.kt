package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1ApplicationNotRejectedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas1ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData

class Cas1ApplicationNotRejectedRuleTest {
  private val description = "FAIL if the CAS1 application status is not 'Rejected'"

  @Test
  fun `rejected referral passes`() {
    val data = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(
        buildCas1ApplicationV2(
          status = Cas1ApplicationStatus.REJECTED,
        ),
        currentOutcome = null,
      ),
    )

    val result = Cas1ApplicationNotRejectedRule().evaluate(data)

    assertThat(result).isEqualTo(RuleResult(description, RuleStatus.PASS))
  }

  @ParameterizedTest
  @EnumSource(value = Cas1ApplicationStatus::class, names = ["REJECTED"], mode = EnumSource.Mode.EXCLUDE)
  fun `referral that is not rejected fails`(status: Cas1ApplicationStatus) {
    val data = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(
        buildCas1ApplicationV2(
          status = status,
        ),
        currentOutcome = null,
      ),
    )

    val result = Cas1ApplicationNotRejectedRule().evaluate(data)

    assertThat(result).isEqualTo(RuleResult(description, RuleStatus.FAIL))
  }

  @Test
  fun `missing referral fails`() {
    val result = Cas1ApplicationNotRejectedRule().evaluate(
      buildDomainData(cas1Application = buildCas1ApplicationDomainData(activeApplication = null)),
    )

    assertThat(result).isEqualTo(RuleResult(description, RuleStatus.FAIL))
  }
}
