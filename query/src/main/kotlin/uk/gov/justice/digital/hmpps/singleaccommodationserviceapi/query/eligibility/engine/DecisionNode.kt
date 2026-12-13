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
  /** Id of the tree this node belongs to; see [EligibilityTreeInfo.id]. */
  val treeId: String,
  /** Distinguishes this outcome from the others in the same tree; supplied by each subtype. */
  keySuffix: String,
) : DecisionNode<S> {
  /**
   * Stable identifier used for graph node ids: the tree id plus a subtype-specific suffix, so it can't be set
   * inconsistently by callers. Unique across trees, and within a tree provided the suffixes are
   * (a tree can have only one fixed outcome per status).
   */
  val key: String = "${treeId}_$keySuffix"
}

/**
 * Outcome that always returns [status].
 *
 * Failure reasons are copied from the context only if [EligibilityTreeResultStatus.hasFailureReasons] is true
 */
class FixedOutcomeNode<S : EligibilityTreeResultStatus>(
  val status: S,
  treeId: String,
  private val url: String? = null,
) : OutcomeNode<S>(name = status.uiStatusName, treeId = treeId, keySuffix = status.name) {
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
class ConfirmedOutcomeNode<S : EligibilityTreeResultStatus>(treeId: String) :
  OutcomeNode<S>(
    name = "Current status",
    treeId = treeId,
    keySuffix = "confirmed",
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

/**
 * Node that evaluates another tree, supplied by [provider], against the same domain data and continues with the
 * branch matching the status that tree returns. Any number of statuses can be handled, one branch per status.
 *
 * If the subtree's status has failure reasons, they are recorded in the context before continuing.
 */
class SubtreeNode<S : EligibilityTreeResultStatus, T : EligibilityTreeResultStatus>(
  val provider: EligibilityTreeProvider<T>,
  val branches: Map<T, DecisionNode<S>>,
) : DecisionNode<S> {

  companion object {
    private val log = LoggerFactory.getLogger(SubtreeNode::class.java)
  }

  override fun eval(context: EvaluationContext<S>): EligibilityTreeResult<S> {
    val subtreeName = provider.treeInfo.name
    log.debug("Executing subtree: $subtreeName")

    val result = provider.tree().eval(provider.initialContext(context.data))
    log.debug("Subtree {} result: {}", subtreeName, result.serviceStatus)

    val next = requireNotNull(branches[result.serviceStatus]) {
      "No branch for status ${result.serviceStatus} returned by subtree $subtreeName"
    }
    return next.eval(
      if (result.serviceStatus.hasFailureReasons) context.withFailureReasons(result.failureReasons) else context,
    )
  }
}
