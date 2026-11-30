package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas1PlacementStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1DepartedPlacementRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.statusLabel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class Cas1NotDepartedPlacementRuleSet(
  departedPlacement: Cas1DepartedPlacementRule,
) : RuleSet {
  private val rules: List<Rule> = listOf(
    departedPlacement,
  )

  override val name: String = "PASS if the CAS1 placement status is not '${Cas1PlacementStatus.DEPARTED.statusLabel}'"

  override fun getRules(): List<Rule> = rules
}
