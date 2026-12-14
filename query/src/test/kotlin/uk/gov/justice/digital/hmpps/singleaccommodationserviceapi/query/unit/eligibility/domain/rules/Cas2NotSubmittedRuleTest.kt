package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility.domain.rules

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas2Application
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.factories.buildCas2SubmittedApplicationSummary
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas2NotSubmittedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildCas2ApplicationDomainData
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.factories.buildDomainData
import java.time.OffsetDateTime

class Cas2NotSubmittedRuleTest {
  private val description = "FAIL if the CAS2 application has not been submitted"

  @Test
  fun `missing application fails`() {
    val result = Cas2NotSubmittedRule().evaluate(buildDomainData(cas2Application = null))

    assertThat(result).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.FAIL,
      ),
    )
  }

  @Test
  fun `application is submitted so rule passes`() {
    val data = buildDomainData(
      cas2Application = buildCas2ApplicationDomainData(
        application = buildCas2Application(
          submittedApplication = buildCas2SubmittedApplicationSummary(submittedAt = OffsetDateTime.now()),
        ),
      ),
    )

    val result = Cas2NotSubmittedRule().evaluate(data)

    assertThat(result).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.PASS,
      ),
    )
  }

  @Test
  fun `application is unsubmitted so rule fails`() {
    val data = buildDomainData(
      cas2Application = buildCas2ApplicationDomainData(
        application = buildCas2Application(
          submittedApplication = null,
        ),
      ),
    )

    val result = Cas2NotSubmittedRule().evaluate(data)

    assertThat(result).isEqualTo(
      RuleResult(
        description = description,
        ruleStatus = RuleStatus.FAIL,
      ),
    )
  }
}
