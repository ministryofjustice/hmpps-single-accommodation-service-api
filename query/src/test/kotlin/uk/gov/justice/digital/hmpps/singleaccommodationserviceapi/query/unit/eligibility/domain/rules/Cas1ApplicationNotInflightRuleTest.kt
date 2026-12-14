package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ExternalRequestForPlacementOutcomeDto
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1PlacementV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1ApplicationNotInflightRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas1ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import java.util.UUID

class Cas1ApplicationNotInflightRuleTest {
  private val description = "FAIL if the CAS1 application is not in-flight"

  @Test
  fun `missing application fails`() {
    val data = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(activeApplication = null, currentOutcome = null),
    )

    assertThat(Cas1ApplicationNotInflightRule().evaluate(data))
      .isEqualTo(RuleResult(description, RuleStatus.FAIL))
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
    value = Cas1ApplicationStatus::class,
    names = [
      "AWAITING_ASSESSMENT",
      "UNALLOCATED_ASSESSMENT",
      "ASSESSMENT_IN_PROGRESS",
      "AWAITING_PLACEMENT",
      "REQUESTED_FURTHER_INFORMATION",
      "PENDING_PLACEMENT_REQUEST",
      "STARTED",
    ],
  )
  fun `in-flight application status passes`(status: Cas1ApplicationStatus) {
    val cas1Application = buildCas1ApplicationV2(status = status, id = UUID.randomUUID())

    val data = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(cas1Application, currentOutcome = null),
    )

    val result = Cas1ApplicationNotInflightRule().evaluate(data)

    assertThat(result).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.PASS,
      ),
    )
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(value = Cas1PlacementStatus::class)
  fun `placement allocated application status passes`(status: Cas1PlacementStatus) {
    val data = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(
        activeApplication = buildCas1ApplicationV2(
          status = Cas1ApplicationStatus.PLACEMENT_ALLOCATED,
          id = UUID.randomUUID(),
        ),
        currentOutcome = buildCas1ExternalRequestForPlacementOutcomeDto(
          placement = buildCas1PlacementV2(status = status),
        ),
      ),
    )

    val result = Cas1ApplicationNotInflightRule().evaluate(data)

    assertThat(result).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.PASS,
      ),
    )
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
    value = Cas1ApplicationStatus::class,
    names = [
      "EXPIRED",
      "INAPPLICABLE",
      "REJECTED",
      "WITHDRAWN",
    ],
  )
  fun `non in-flight application status fails`(status: Cas1ApplicationStatus) {
    val cas1Application = buildCas1ApplicationV2(status = status, id = UUID.randomUUID())

    val data = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(cas1Application, currentOutcome = null),
    )

    val result = Cas1ApplicationNotInflightRule().evaluate(data)

    assertThat(result).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.FAIL,
      ),
    )
  }
}
