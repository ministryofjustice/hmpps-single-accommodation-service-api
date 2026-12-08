package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1RequestForPlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ExternalRequestForPlacementOutcomeDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1RequestForPlacementSummaryV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1NoPlacementRequestSubmittedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas1ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData

class Cas1NoPlacementRequestSubmittedRuleTest {
  private val description =
    "FAIL if the CAS1 request for placement status is not 'Request submitted', 'Awaiting match', 'Placement booked'"

  @ParameterizedTest(name = "{0}")
  @EnumSource(
    value = Cas1RequestForPlacementStatus::class,
    names = ["REQUEST_SUBMITTED", "AWAITING_MATCH", "PLACEMENT_BOOKED"],
  )
  fun `submitted request for placement passes`(status: Cas1RequestForPlacementStatus) {
    val result = Cas1NoPlacementRequestSubmittedRule().evaluate(dataWithRequestForPlacementStatus(status))

    assertThat(result).isEqualTo(RuleResult(description, RuleStatus.PASS))
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
    value = Cas1RequestForPlacementStatus::class,
    names = ["REQUEST_SUBMITTED", "AWAITING_MATCH", "PLACEMENT_BOOKED"],
    mode = EnumSource.Mode.EXCLUDE,
  )
  fun `request for placement that is not submitted fails`(status: Cas1RequestForPlacementStatus) {
    val result = Cas1NoPlacementRequestSubmittedRule().evaluate(dataWithRequestForPlacementStatus(status))

    assertThat(result).isEqualTo(RuleResult(description, RuleStatus.FAIL))
  }

  @Test
  fun `no current outcome fails`() {
    val result = Cas1NoPlacementRequestSubmittedRule().evaluate(
      buildDomainData(cas1Application = buildCas1ApplicationDomainData(currentOutcome = null)),
    )

    assertThat(result).isEqualTo(RuleResult(description, RuleStatus.FAIL))
  }

  @Test
  fun `submitted request without placement passes regardless of application status`() {
    val result = Cas1NoPlacementRequestSubmittedRule().evaluate(
      buildDomainData(
        cas1Application = buildCas1ApplicationDomainData(
          activeApplication = null,
          currentOutcomeApplication = null,
          currentOutcome = buildCas1ExternalRequestForPlacementOutcomeDto(
            requestForPlacement = buildCas1RequestForPlacementSummaryV2(
              status = Cas1RequestForPlacementStatus.AWAITING_MATCH,
            ),
          ),
        ),
      ),
    )

    assertThat(result).isEqualTo(RuleResult(description, RuleStatus.PASS))
  }

  private fun dataWithRequestForPlacementStatus(status: Cas1RequestForPlacementStatus) = buildDomainData(
    cas1Application = buildCas1ApplicationDomainData(
      currentOutcome = buildCas1ExternalRequestForPlacementOutcomeDto(
        requestForPlacement = buildCas1RequestForPlacementSummaryV2(status = status),
      ),
    ),
  )
}
