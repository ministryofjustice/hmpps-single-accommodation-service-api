package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

/**
 * Generic builder for constructing the decision tree described by [treeInfo]. Allows declaratively to chain rulesets
 * and outcomes.
 */
class DecisionTreeBuilder<S : EligibilityTreeResultStatus>(
  private val engine: RulesEngine,
  val treeInfo: EligibilityTreeInfo,
) {
  fun ruleSet(
    ruleSet: RuleSet,
  ) = RuleSetNodeBuilder<S>(
    name = ruleSet.name,
    ruleSet = ruleSet,
    engine = engine,
  )

  /** Creates a [FixedOutcomeNode] that returns the given status. */
  fun outcome(status: S, url: String? = null) = FixedOutcomeNode(
    status = status,
    treeId = treeInfo.id,
    url = url,
  )

  /** Starts a [SubtreeNode] that runs the tree from [provider] and branches on the status it returns. */
  fun <T : EligibilityTreeResultStatus> subtree(
    provider: EligibilityTreeProvider<T>,
  ): SubtreeNodeBuilder<S, T> = SubtreeNodeBuilder(provider)

  /** Creates a [ConfirmedOutcomeNode] that returns the current context's ServiceResult. */
  fun confirmed() = ConfirmedOutcomeNode<S>(treeInfo.id)
}
