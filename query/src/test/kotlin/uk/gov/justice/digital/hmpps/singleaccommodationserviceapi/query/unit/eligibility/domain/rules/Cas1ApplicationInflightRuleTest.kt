package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas1ApplicationV2
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1ApplicationInflightRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.toPaEligibilityInput
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas1ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import java.util.UUID

class Cas1ApplicationInflightRuleTest {
  private val description = "FAIL if the CAS1 application is in-flight"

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
      "PLACEMENT_ALLOCATED",
      "STARTED",
    ],
  )
  fun `in-flight application status fails`(status: Cas1ApplicationStatus) {
    val cas1Application = buildCas1ApplicationV2(status = status, id = UUID.randomUUID())

    val data = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(cas1Application, currentOutcome = null),
    )

    val result = Cas1ApplicationInflightRule().evaluate(data.toPaEligibilityInput())

    assertThat(result).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.FAIL,
        failureReason = FailureReason.SUITABLE_CAS1_APPLICATION,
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
  fun `non in-flight application status passes`(status: Cas1ApplicationStatus) {
    val cas1Application = buildCas1ApplicationV2(status = status, id = UUID.randomUUID())

    val data = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(cas1Application, currentOutcome = null),
    )

    val result = Cas1ApplicationInflightRule().evaluate(data.toPaEligibilityInput())

    assertThat(result).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.PASS,
      ),
    )
  }

  @Test
  fun `application is not present so rule passes`() {
    val data = buildDomainData(
      cas1Application = buildCas1ApplicationDomainData(activeApplication = null),
    )

    val result = Cas1ApplicationInflightRule().evaluate(data.toPaEligibilityInput())

    assertThat(result).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.PASS,
      ),
    )
  }
}
