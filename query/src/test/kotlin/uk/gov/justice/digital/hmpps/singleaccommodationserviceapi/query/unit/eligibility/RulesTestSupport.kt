package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.unit.eligibility

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.domain.trees.Cas1EligibilityTreeStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.ContextUpdater
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EvaluationContext
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.Rule
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleResult
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleStatus
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.input.DomainData

class StubRule(override val description: String) : Rule<DomainData> {
  override fun evaluate(data: DomainData) = RuleResult(description, RuleStatus.PASS)
}

class StubRuleSet(
  private val rules: List<Rule<DomainData>>,
  override val name: String = "ExampleEligibility",
) : RuleSet<DomainData> {
  override fun getRules(): List<Rule<DomainData>> = rules
}

class StubContextUpdater : ContextUpdater<DomainData, EligibilityTreeResultStatus>() {
  override fun toServiceResult(
    context: EvaluationContext<EligibilityTreeResultStatus, DomainData>,
  ) = context.currentResult!!.copy(
    serviceStatus = Cas1EligibilityTreeStatus.UPCOMING,
  )
}

class AlwaysPassRule :
  FixedOutcomeRule(
    description = "FAIL never",
    ruleStatus = RuleStatus.PASS,
    failureReason = null,
  )

class AlwaysFailRule :
  FixedOutcomeRule(
    description = "FAIL always",
    ruleStatus = RuleStatus.FAIL,
    failureReason = FailureReason.IS_SETTLED,
  )

open class FixedOutcomeRule(
  override val description: String,
  val ruleStatus: RuleStatus,
  override val failureReason: FailureReason?,
) : Rule<DomainData> {
  var hasBeenEvaluated: Boolean = false

  override fun evaluate(data: DomainData): RuleResult {
    hasBeenEvaluated = true
    return RuleResult(
      description = description,
      ruleStatus = ruleStatus,
      failureReason = failureReason,
    )
  }
}
