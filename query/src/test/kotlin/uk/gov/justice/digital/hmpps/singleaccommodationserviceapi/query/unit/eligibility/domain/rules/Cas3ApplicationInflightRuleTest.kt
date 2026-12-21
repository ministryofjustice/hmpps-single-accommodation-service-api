package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3LatestBooking
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas3SubmittedApplication
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas3ApplicationInflightRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.toPaEligibilityInput
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import java.util.UUID

class Cas3ApplicationInflightRuleTest {
  private val description = "FAIL if the CAS3 application is in-flight"

  @ParameterizedTest(name = "{0}")
  @EnumSource(
    value = Cas3ApplicationStatus::class,
    names = [
      "IN_PROGRESS",
      "SUBMITTED",
      "REQUESTED_FURTHER_INFORMATION",
    ],
  )
  fun `in-flight application status fails`(status: Cas3ApplicationStatus) {
    val cas3Application = buildCas3Application(
      id = UUID.randomUUID(),
      applicationStatus = status,
      submittedApplication = if (status == Cas3ApplicationStatus.IN_PROGRESS) {
        null
      } else {
        buildCas3SubmittedApplication(
          assessmentStatus = null,
          latestBooking = buildCas3LatestBooking(
            status = null,
          ),
        )
      },
    )

    val data = buildDomainData(
      cas3Application = cas3Application,
    )

    val result = Cas3ApplicationInflightRule().evaluate(data.toPaEligibilityInput())

    assertThat(result).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.FAIL,
        failureReason = FailureReason.SUITABLE_CAS3_APPLICATION,
      ),
    )
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
    value = Cas3ApplicationStatus::class,
    names = [
      "REJECTED",
    ],
  )
  fun `non in-flight application status passes`(status: Cas3ApplicationStatus) {
    val cas3Application = buildCas3Application(
      id = UUID.randomUUID(),
      applicationStatus = status,
      submittedApplication = if (status == Cas3ApplicationStatus.REJECTED) {
        buildCas3SubmittedApplication(
          assessmentStatus = null,
          latestBooking = buildCas3LatestBooking(
            status = null,
          ),
        )
      } else {
        null
      },
    )

    val data = buildDomainData(
      cas3Application = cas3Application,
    )

    val result = Cas3ApplicationInflightRule().evaluate(data.toPaEligibilityInput())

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
      cas3Application = null,
    )

    val result = Cas3ApplicationInflightRule().evaluate(data.toPaEligibilityInput())

    assertThat(result).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.PASS,
      ),
    )
  }
}
