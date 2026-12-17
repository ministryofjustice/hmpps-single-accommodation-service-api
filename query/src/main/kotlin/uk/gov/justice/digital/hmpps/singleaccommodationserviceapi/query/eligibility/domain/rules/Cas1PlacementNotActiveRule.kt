package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.statusLabel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class Cas1PlacementNotActiveRule : Rule<DomainData> {
  override val description =
    "FAIL if the CAS1 placement status is not '${Cas1PlacementStatus.ARRIVED.statusLabel}' or '${Cas1PlacementStatus.UPCOMING.statusLabel}'"

  override fun evaluate(data: DomainData): RuleResult {
    val activeStatuses = listOf(
      Cas1PlacementStatus.ARRIVED,
      Cas1PlacementStatus.UPCOMING,
    )

    val isFail = data.cas1Application?.currentOutcome?.placement?.status !in activeStatuses
    val ruleStatus = if (isFail) RuleStatus.FAIL else RuleStatus.PASS

    return RuleResult(
      description = description,
      ruleStatus = ruleStatus,
    )
  }
}
