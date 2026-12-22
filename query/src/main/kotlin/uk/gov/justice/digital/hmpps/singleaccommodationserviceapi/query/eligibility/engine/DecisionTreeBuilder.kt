package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

/**
 * Generic builder for constructing the decision tree described by [treeInfo]. Allows declaratively to chain rulesets
 * and outcomes.
 */
class DecisionTreeBuilder<I, S : EligibilityTreeResultStatus>(
  private val engine: RulesEngine,
  val treeInfo: EligibilityTreeInfo,
) {
  fun ruleSet(
    ruleSet: RuleSet<I>,
  ) = RuleSetNodeBuilder<I, S>(
    name = ruleSet.name,
    ruleSet = ruleSet,
    engine = engine,
  )

  fun ruleSet(
    name: String,
    vararg rules: Rule<I>,
    rulesAreMutuallyExclusive: Boolean = false,
  ): RuleSetNodeBuilder<I, S> = ruleSet(
    object : RuleSet<I> {
      override val name: String = name
      override val rulesAreMutuallyExclusive: Boolean = rulesAreMutuallyExclusive
      override fun getRules(): List<Rule<I>> = rules.toList()
    },
  )

  /** Creates a [FixedOutcomeNode] that returns the given status. */
  fun outcome(status: S, url: String? = null) = FixedOutcomeNode(
    status = status,
    treeId = treeInfo.id,
    url = url,
  )

  /** Creates a [ConfirmedOutcomeNode] that returns the current context's ServiceResult. */
  fun confirmed() = ConfirmedOutcomeNode<S>(treeInfo.id)

  fun <C, T> subtree(
    provider: EligibilityTreeProvider<C, T>,
    inputMapper: (I) -> C,
  ): SubtreeNodeBuilder<I, S, C, T> where T : Enum<T>, T : EligibilitySubTreeResultStatus = SubtreeNodeBuilder(provider, inputMapper)
}
