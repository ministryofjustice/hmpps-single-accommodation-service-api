package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.rules

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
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
  override val failureReason = FailureReason.CAS1_NOT_STARTABLE

  override fun evaluate(data: DomainData): RuleResult {
    val status = cas1Tree.treeIgnoringPpc().eval(cas1Tree.initialContext(data)).serviceStatus
    val isStartable = status in passingStatuses

    return RuleResult(
      description = description,
      ruleStatus = if (isStartable) RuleStatus.PASS else RuleStatus.FAIL,
      failureReason = if (isStartable) null else failureReason,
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
