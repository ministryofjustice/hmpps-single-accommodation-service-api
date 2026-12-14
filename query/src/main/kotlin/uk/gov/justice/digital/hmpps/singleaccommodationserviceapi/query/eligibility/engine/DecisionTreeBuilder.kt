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

  fun ruleSet(
    name: String,
    vararg rules: Rule,
    rulesAreMutuallyExclusive: Boolean = false,
  ): RuleSetNodeBuilder<S> = ruleSet(
    object : RuleSet {
      override val name: String = name
      override val rulesAreMutuallyExclusive: Boolean = rulesAreMutuallyExclusive
      override fun getRules(): List<Rule> = rules.toList()
    },
  )

  /** Creates a [FixedOutcomeNode] that returns the given status. */
  fun outcome(status: S, url: String? = null) = FixedOutcomeNode(
    status = status,
    key = "${treeInfo.id}_${status.name}",
    url = url,
  )

  /** Creates a [ConfirmedOutcomeNode] that returns the current context's ServiceResult. */
  fun confirmed() = ConfirmedOutcomeNode<S>()
}
