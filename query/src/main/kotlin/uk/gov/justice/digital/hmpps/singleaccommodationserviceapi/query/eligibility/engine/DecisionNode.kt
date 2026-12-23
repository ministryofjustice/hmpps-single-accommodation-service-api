package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

import org.slf4j.LoggerFactory

/** All nodes are Decision Nodes **/
sealed interface DecisionNode<in I, S : EligibilityTreeResultStatus> {
  /** Evaluates this node and returns the final ServiceResult. */
  fun eval(context: EvaluationContext<I, S>): EligibilityTreeResult<S>
}

/** Terminal node that returns a ServiceResult. **/
sealed class OutcomeNode<S : EligibilityTreeResultStatus>(
  /** Human-readable label, which may be shared by several distinct outcomes. */
  val name: String,
  /** Id of the tree this node belongs to; see [EligibilityTreeInfo.id]. */
  val treeId: String,
  /** Distinguishes this outcome from the others in the same tree; supplied by each subtype. */
  keySuffix: String,
) : DecisionNode<Any?, S> {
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
  override fun eval(context: EvaluationContext<Any?, S>) = EligibilityTreeResult(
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
  override fun eval(context: EvaluationContext<Any?, S>): EligibilityTreeResult<S> {
    val result = requireNotNull(context.currentResult) {
      "confirmed() reached without a currentResult being set - a context updater is missing earlier in the tree"
    }
    return if (result.serviceStatus.hasFailureReasons) result else result.copy(failureReasons = emptyList())
  }
}

/**
 * Node that executes a RuleSet and branches based on the result.
 */
class RuleSetNode<I, S : EligibilityTreeResultStatus>(
  val ruleSetName: String,
  val ruleSet: RuleSet<I>,
  private val engine: RulesEngine,
  val onPass: DecisionNode<I, S>,
  val onPassContextUpdater: ContextUpdater<I, S>?,
  val onFail: DecisionNode<I, S>,
  val onFailContextUpdater: ContextUpdater<I, S>?,
) : DecisionNode<I, S> {

  companion object {
    private val log = LoggerFactory.getLogger(RuleSetNode::class.java)
  }

  override fun eval(context: EvaluationContext<I, S>): EligibilityTreeResult<S> {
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
 * Node that evaluates a subtree and branches based on the status it returns.
 *
 * The subtree receives mapped input in a fresh context, without the caller's provisional result.
 * The selected branch resumes evaluation with the original parent input.
 *
 * @param PI Input type of the parent tree.
 * @param PS Result status type of the parent tree, returned by the selected branch.
 * @param CI Input type of the subtree, produced by the input mapper from [PI].
 * @param CS Result status type of the subtree, used to select the parent branch.
 */
class SubtreeNode<PI, PS : EligibilityTreeResultStatus, CI, CS : EligibilitySubTreeResultStatus> internal constructor(
  val provider: EligibilityTreeProvider<CI, CS>,
  private val inputMapper: (PI) -> CI,
  val branches: Map<out EligibilitySubTreeResultStatus, DecisionNode<PI, PS>>,
  /** Distinguishes calls to the same subtree in the rules graph; `null` for a single call site. */
  val callSiteKey: String? = null,
) : DecisionNode<PI, PS> {
  internal fun branchFor(status: EligibilitySubTreeResultStatus): DecisionNode<PI, PS> = requireNotNull(branches[status]) {
    "No branch for status ${status.name} returned by subtree ${provider.treeInfo.id}"
  }

  override fun eval(context: EvaluationContext<PI, PS>): EligibilityTreeResult<PS> {
    val result = provider.tree().eval(provider.initialContext(inputMapper(context.data)))
    val nextContext = if (result.serviceStatus.hasFailureReasons) {
      context.withFailureReasons(result.failureReasons)
    } else {
      context
    }
    return branchFor(result.serviceStatus).eval(nextContext)
  }
}
