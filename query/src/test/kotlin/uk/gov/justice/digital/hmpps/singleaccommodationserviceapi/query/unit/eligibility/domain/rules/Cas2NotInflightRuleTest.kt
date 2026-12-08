package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas2AssessmentStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas2Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas2SubmittedApplicationSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas2NotInflightRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas2ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData

class Cas2NotInflightRuleTest {
  private val rule = Cas2NotInflightRule()
  private val description = "FAIL if the CAS2 assessment status is not in-flight"

  @ParameterizedTest
  @EnumSource(
    value = Cas2AssessmentStatus::class,
    names = [
      "MORE_INFO_REQUESTED",
      "AWAITING_DECISION",
      "ON_WAITING_LIST",
      "PLACE_OFFERED",
      "OFFER_ACCEPTED",
      "AWAITING_ARRIVAL",
    ],
  )
  fun `in-flight assessment passes`(status: Cas2AssessmentStatus) {
    val result = rule.evaluate(
      buildDomainData(
        cas2Application = buildCas2ApplicationDomainData(
          application = buildCas2Application(
            submittedApplication = buildCas2SubmittedApplicationSummary(latestAssessmentStatus = status),
          ),
        ),
      ),
    )

    assertThat(result).isEqualTo(RuleResult(description, RuleStatus.PASS))
  }

  @ParameterizedTest
  @EnumSource(
    value = Cas2AssessmentStatus::class,
    names = [
      "MORE_INFO_REQUESTED",
      "AWAITING_DECISION",
      "ON_WAITING_LIST",
      "PLACE_OFFERED",
      "OFFER_ACCEPTED",
      "AWAITING_ARRIVAL",
    ],
    mode = EnumSource.Mode.EXCLUDE,
  )
  fun `non in-flight assessment fails`(status: Cas2AssessmentStatus) {
    val result = rule.evaluate(
      buildDomainData(
        cas2Application = buildCas2ApplicationDomainData(
          application = buildCas2Application(
            submittedApplication = buildCas2SubmittedApplicationSummary(
              latestAssessmentStatus = status,
              offerDeclinedReason = "Declined".takeIf { status == Cas2AssessmentStatus.OFFER_DECLINED },
              cancelledReason = "Cancelled".takeIf { status == Cas2AssessmentStatus.CANCELLED },
            ),
          ),
        ),
      ),
    )

    assertThat(result).isEqualTo(RuleResult(description, RuleStatus.FAIL))
  }

  @Test
  fun `missing assessment status fails`() {
    val result = rule.evaluate(
      buildDomainData(
        cas2Application = buildCas2ApplicationDomainData(
          application = buildCas2Application(
            submittedApplication = buildCas2SubmittedApplicationSummary(latestAssessmentStatus = null),
          ),
        ),
      ),
    )

    assertThat(result).isEqualTo(RuleResult(description, RuleStatus.FAIL))
  }

  @Test
  fun `missing submitted application fails`() {
    val result = rule.evaluate(
      buildDomainData(
        cas2Application = buildCas2ApplicationDomainData(
          application = buildCas2Application(submittedApplication = null),
        ),
      ),
    )

    assertThat(result).isEqualTo(RuleResult(description, RuleStatus.FAIL))
  }

  @Test
  fun `missing application fails`() {
    val result = rule.evaluate(buildDomainData(cas2Application = null))

    assertThat(result).isEqualTo(RuleResult(description, RuleStatus.FAIL))
  }
}
