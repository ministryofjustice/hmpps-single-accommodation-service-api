package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas3ApplicationStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.HasCas3Application

@Component
class Cas3ApplicationInflightRule : Rule<HasCas3Application> {
  override val description = "FAIL if the CAS3 application is in-flight"
  override val failureReason = FailureReason.SUITABLE_CAS3_APPLICATION

  override fun evaluate(data: HasCas3Application): RuleResult {
    val inflightStatuses = listOf(
      Cas3ApplicationStatus.IN_PROGRESS,
      Cas3ApplicationStatus.SUBMITTED,
      Cas3ApplicationStatus.REQUESTED_FURTHER_INFORMATION,
    )

    val isFail = inflightStatuses.contains(data.cas3Application?.applicationStatus)

    return RuleResult(
      description = description,
      ruleStatus = if (isFail) RuleStatus.FAIL else RuleStatus.PASS,
      failureReason = if (isFail) failureReason else null,
    )
  }
}
