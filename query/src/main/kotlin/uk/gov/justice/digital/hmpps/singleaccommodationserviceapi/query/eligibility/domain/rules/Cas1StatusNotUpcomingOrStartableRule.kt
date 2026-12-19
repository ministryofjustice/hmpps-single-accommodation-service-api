package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeProvider
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

@Component
class Cas1StatusNotUpcomingOrStartableRule(
  private val cas1Tree: Cas1EligibilityTreeProvider,
) : Rule<DomainData> {
  override val description = "FAIL if the CAS1 status is not upcoming, not started or application rejected"

  override fun evaluate(data: DomainData): RuleResult {
    val status = cas1Tree.treeIgnoringPpc().eval(cas1Tree.initialContext(data)).serviceStatus
    // HIDE here would mean both CAS1 and PPC are hidden, so treat it as a programming error
    check(status != Cas1EligibilityTreeStatus.HIDE) {
      "CAS1 tree ignoring PPC returned HIDE for crn ${data.crn}"
    }

    return RuleResult(
      description = description,
      ruleStatus = if (status in passingStatuses) RuleStatus.PASS else RuleStatus.FAIL,
    )
  }

  private companion object {
    val passingStatuses = setOf(
      Cas1EligibilityTreeStatus.UPCOMING,
      Cas1EligibilityTreeStatus.NOT_STARTED,
      Cas1EligibilityTreeStatus.APPLICATION_REJECTED,
    )
  }
}
