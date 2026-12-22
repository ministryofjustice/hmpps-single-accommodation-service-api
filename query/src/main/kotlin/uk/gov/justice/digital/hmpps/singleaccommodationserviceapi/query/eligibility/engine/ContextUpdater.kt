package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import java.time.LocalDate

/**
 * Context Updaters are used to update the [EvaluationContext.currentResult] value when rule sets fail
 */
abstract class ContextUpdater<I, S : EligibilityTreeResultStatus> {
  open val propagatesFailureReasons: Boolean = false
  open val outcomes: Map<String, EligibilityTreeResultSpec<S>> get() = emptyMap()
  open val terminalNode: Boolean get() = false
  open val description: String
    get() = if (terminalNode) {
      val statuses = outcomes.values.map { it.serviceStatus.uiStatusName }.distinct().sorted()
      if (statuses.size == 1) {
        statuses.first()
      } else {
        statuses.joinToString(separator = ",\n ")
      }
    } else {
      val statuses = outcomes.values.map { it.serviceStatus.uiStatusName }.distinct().sorted()
      if (statuses.size == 1) {
        "Set current status to '${statuses.first()}'"
      } else {
        "Set current status to one of:\n" + statuses.joinToString(separator = ",\n ") { "'$it'" }
      }
    }

  fun update(context: EvaluationContext<I, S>, failureReasons: List<FailureReason> = emptyList()): EvaluationContext<I, S> {
    // expose the failing RuleSet failure reasons on the context so updaters can branch on which rules failed
    val contextWithFailureReasons = context.copy(
      currentResult = context.currentResult?.copy(failureReasons = failureReasons),
    )

    val updatedServiceResult = toServiceResult(contextWithFailureReasons)

    val reasonsToApply = if (propagatesFailureReasons) failureReasons else emptyList()

    return context.copy(
      currentResult = updatedServiceResult.copy(
        failureReasons = reasonsToApply.ifEmpty { updatedServiceResult.failureReasons },
      ),
    )
  }

  protected abstract fun toServiceResult(context: EvaluationContext<I, S>): EligibilityTreeResult<S>

  protected fun outcome(
    key: String,
    actionStartDate: LocalDate? = null,
  ): EligibilityTreeResult<S> = outcomes.getValue(key).toResult(actionStartDate)
}
