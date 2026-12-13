package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

import org.slf4j.LoggerFactory

/** All nodes are Decision Nodes **/
sealed interface DecisionNode<S : EligibilityTreeResultStatus> {
  /** Evaluates this node and returns the final ServiceResult. */
  fun eval(context: EvaluationContext<S>): EligibilityTreeResult<S>
}

/** Terminal node that returns a ServiceResult. **/
sealed class OutcomeNode<S : EligibilityTreeResultStatus>(
  /** Human-readable label, which may be shared by several distinct outcomes. */
  val name: String,
  /** Stable identifier used for graph node ids; must be unique across all nodes in the tree. */
  val key: String,
) : DecisionNode<S>

/**
 * Outcome that always returns [status].
 *
 * Failure reasons are copied from the context only if [EligibilityTreeResultStatus.hasFailureReasons] is true
 */
class FixedOutcomeNode<S : EligibilityTreeResultStatus>(
  val status: S,
  key: String,
  private val url: String? = null,
) : OutcomeNode<S>(name = status.uiStatusName, key = key) {
  override fun eval(context: EvaluationContext<S>) = EligibilityTreeResult(
    serviceStatus = status,
    url = url,
    failureReasons = if (status.hasFailureReasons) {
      context.currentResult?.failureReasons ?: context.failureReasons
    } else {
      emptyList()
    },
  )
}

/**
 * Outcome that returns the current context's ServiceResult, as set by an earlier context updater.
 *
 * Failure reasons are kept only if [EligibilityTreeResultStatus.hasFailureReasons] is true
 */
class ConfirmedOutcomeNode<S : EligibilityTreeResultStatus> :
  OutcomeNode<S>(
    name = "Current status",
    key = "confirmed",
  ) {
  override fun eval(context: EvaluationContext<S>): EligibilityTreeResult<S> {
    val result = requireNotNull(context.currentResult) {
      "confirmed() reached without a currentResult being set - a context updater is missing earlier in the tree"
    }
    return if (result.serviceStatus.hasFailureReasons) result else result.copy(failureReasons = emptyList())
  }
}

/**
 * Node that executes a RuleSet and branches based on the result.
 */
class RuleSetNode<S : EligibilityTreeResultStatus>(
  val ruleSetName: String,
  val ruleSet: RuleSet,
  private val engine: RulesEngine,
  val onPass: DecisionNode<S>,
  val onPassContextUpdater: ContextUpdater<S>?,
  val onFail: DecisionNode<S>,
  val onFailContextUpdater: ContextUpdater<S>?,
) : DecisionNode<S> {

  companion object {
    private val log = LoggerFactory.getLogger(RuleSetNode::class.java)
  }

  override fun eval(context: EvaluationContext<S>): EligibilityTreeResult<S> {
    log.debug("Executing RuleSet: $ruleSetName")

    val ruleSetResult = engine.execute(ruleSet, context.data).also {
      log.debug("RuleSet Result: {}", it.status)
    }

    return when (ruleSetResult.status) {
      RuleSetStatus.PASS -> onPass.eval(onPassContextUpdater?.update(context, ruleSetResult.failureReasons) ?: context)
      RuleSetStatus.FAIL -> onFail.eval(
        onFailContextUpdater?.update(context, ruleSetResult.failureReasons)
          ?: context.withFailureReasons(ruleSetResult.failureReasons),
      )
    }
  }
}
