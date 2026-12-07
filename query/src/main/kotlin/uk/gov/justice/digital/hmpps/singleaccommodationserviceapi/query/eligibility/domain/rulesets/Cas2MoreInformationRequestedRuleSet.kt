package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rulesets

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.approvedpremises.Cas2AssessmentStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules.Cas2NotMoreInformationRequestedRule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.statusLabel
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

@Component
class Cas2MoreInformationRequestedRuleSet(
  notMoreInformationRequested: Cas2NotMoreInformationRequestedRule,
) : RuleSet {
  private val rules: List<Rule> = listOf(
    notMoreInformationRequested,
  )

  override val name: String =
    "PASS if the CAS2 assessment status is '${Cas2AssessmentStatus.MORE_INFO_REQUESTED.statusLabel}'"

  override fun getRules(): List<Rule> = rules
}
