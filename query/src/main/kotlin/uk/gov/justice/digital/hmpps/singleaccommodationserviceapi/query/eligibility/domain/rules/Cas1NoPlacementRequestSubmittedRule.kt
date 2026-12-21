package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1RequestForPlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.statusLabel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class Cas1NoPlacementRequestSubmittedRule : Rule<DomainData> {
  private val submittedStatuses = listOf(
    Cas1RequestForPlacementStatus.REQUEST_SUBMITTED,
    Cas1RequestForPlacementStatus.AWAITING_MATCH,
    Cas1RequestForPlacementStatus.PLACEMENT_BOOKED,
  )

  override val description =
    "FAIL if the CAS1 request for placement status is not " +
      submittedStatuses.joinToString(", ") { "'${it.statusLabel}'" }

  override fun evaluate(data: DomainData): RuleResult {
    val isFail = data.cas1Application.currentOutcome?.requestForPlacement?.status !in submittedStatuses

    val ruleStatus = if (isFail) RuleStatus.FAIL else RuleStatus.PASS

    return RuleResult(
      description = description,
      ruleStatus = ruleStatus,
    )
  }
}
