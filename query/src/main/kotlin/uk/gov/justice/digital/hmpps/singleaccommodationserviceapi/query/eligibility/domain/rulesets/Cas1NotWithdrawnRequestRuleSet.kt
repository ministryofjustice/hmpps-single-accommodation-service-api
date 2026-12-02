package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1RequestForPlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1WithdrawnRequestRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.statusLabel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class Cas1NotWithdrawnRequestRuleSet(
  withdrawnRequest: Cas1WithdrawnRequestRule,
) : RuleSet {
  private val rules: List<Rule> = listOf(
    withdrawnRequest,
  )

  override val name: String =
    "PASS if the CAS1 request for placement status is not '${Cas1RequestForPlacementStatus.REQUEST_WITHDRAWN.statusLabel}'"

  override fun getRules(): List<Rule> = rules
}
