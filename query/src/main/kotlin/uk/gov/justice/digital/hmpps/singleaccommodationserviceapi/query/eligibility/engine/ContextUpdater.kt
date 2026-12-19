package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import java.time.LocalDate

/**
 * Context Updaters are used to update the [EvaluationContext.currentResult] value when rule sets fail
 *
 * There are two pre-defined implementations available:
 * * - [ContextUpdater.constant] - Always set the value of [EvaluationContext.currentResult] to the same given value
 * * - [ContextUpdater.identity] - Leaves the [EvaluationContext.currentResult] as-is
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

  companion object {
    /**
     * A ContextUpdater that retains the current status, but resets failure reasons
     */
    fun <I, S : EligibilityTreeResultStatus> identity(): ContextUpdater<I, S> = Identity()

    /**
     * A Context update that set the value of [EvaluationContext.currentResult] to the given value
     */
    fun <I, S : EligibilityTreeResultStatus> constant(
      result: EligibilityTreeResult<S>,
    ): ContextUpdater<I, S> = object : ContextUpdater<I, S>() {
      override val description = "Set current status to '${result.serviceStatus.uiStatusName}'"

      override val outcomes = mapOf(
        "constant" to EligibilityTreeResultSpec(
          serviceStatus = result.serviceStatus,
          url = result.url,
          failureReasons = result.failureReasons,
        ),
      )

      override fun toServiceResult(context: EvaluationContext<I, S>): EligibilityTreeResult<S> = result
    }

    internal class Identity<I, S : EligibilityTreeResultStatus> : ContextUpdater<I, S>() {
      override val propagatesFailureReasons = true
      override val description = "identity"

      override fun toServiceResult(context: EvaluationContext<I, S>): EligibilityTreeResult<S> {
        val current = requireNotNull(context.currentResult) {
          "identity ContextUpdater requires currentResult to already be set, but it was null"
        }
        return current.copy(failureReasons = emptyList())
      }
    }
  }
}
