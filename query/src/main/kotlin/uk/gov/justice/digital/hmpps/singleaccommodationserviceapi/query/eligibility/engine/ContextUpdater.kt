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
abstract class ContextUpdater<S : EligibilityTreeResultStatus> {
  open val propagatesFailureReasons: Boolean = false
  open val outcomes: Map<String, EligibilityTreeResultSpec<S>> get() = emptyMap()
  open val terminalNode: Boolean get() = false
  open val description: String
    get() = if (terminalNode) {
      val statuses = outcomes.values.map { it.serviceStatus.statusNameLabel() }.distinct().sorted()
      if (statuses.size == 1) {
        statuses.first()
      } else {
        statuses.joinToString(separator = ",\n ")
      }
    } else {
      val statuses = outcomes.values.map { it.serviceStatus.statusNameLabel() }.distinct().sorted()
      if (statuses.size == 1) {
        "Set current status to '${statuses.first()}'"
      } else {
        "Set current status to one of:\n" + statuses.joinToString(separator = ",\n ") { "'$it'" }
      }
    }

  fun update(context: EvaluationContext<S>, failureReasons: List<FailureReason> = emptyList()): EvaluationContext<S> {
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

  protected abstract fun toServiceResult(context: EvaluationContext<S>): EligibilityTreeResult<S>

  protected fun outcome(
    key: String,
    actionStartDate: LocalDate? = null,
  ): EligibilityTreeResult<S> = outcomes.getValue(key).toResult(actionStartDate)

  companion object {

    private val identity = object : ContextUpdater<EligibilityTreeResultStatus>() {
      override val propagatesFailureReasons = true
      override val description = "identity"
      override fun toServiceResult(
        context: EvaluationContext<EligibilityTreeResultStatus>,
      ): EligibilityTreeResult<EligibilityTreeResultStatus> {
        val current = requireNotNull(context.currentResult) {
          "identity ContextUpdater requires currentResult to already be set, but it was null"
        }
        return current.copy(failureReasons = emptyList())
      }
    }

    /** Always set the value of [EvaluationContext.currentResult] to the same given value */
    fun <S : EligibilityTreeResultStatus> constant(
      result: EligibilityTreeResult<S>,
    ): ContextUpdater<S> = object : ContextUpdater<S>() {
      override val description = "Set current status to '${result.serviceStatus.statusNameLabel()}'"

      override val outcomes = mapOf(
        "constant" to EligibilityTreeResultSpec(
          serviceStatus = result.serviceStatus,
          url = result.url,
          failureReasons = result.failureReasons,
        ),
      )

      override fun toServiceResult(context: EvaluationContext<S>): EligibilityTreeResult<S> = result
    }

    /**
     * Leaves the [EvaluationContext.currentResult] unchanged and propagates failure reasons.
     *
     * A single shared instance is returned for all status types,
     * which is safe because it only copies the current result.
     */
    @Suppress("UNCHECKED_CAST")
    fun <S : EligibilityTreeResultStatus> identity(): ContextUpdater<S> = identity as ContextUpdater<S>
  }
}
