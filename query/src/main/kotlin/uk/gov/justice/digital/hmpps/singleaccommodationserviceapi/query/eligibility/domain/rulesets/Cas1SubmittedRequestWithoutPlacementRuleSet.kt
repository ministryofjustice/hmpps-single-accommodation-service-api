package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1NoPlacementRequestSubmittedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas1PlacementPresentRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class Cas1SubmittedRequestWithoutPlacementRuleSet(
  placementPresent: Cas1PlacementPresentRule,
  noPlacementRequestSubmitted: Cas1NoPlacementRequestSubmittedRule,
) : RuleSet {
  private val rules: List<Rule> = listOf(
    placementPresent,
    noPlacementRequestSubmitted,
  )

  override val name: String = "PASS if there is a submitted CAS1 request for placement without a placement"

  override fun getRules(): List<Rule> = rules
}
