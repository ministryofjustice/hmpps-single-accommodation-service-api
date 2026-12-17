package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

class RuleSetNodeBuilder<S : EligibilityTreeResultStatus, I>(
  private var name: String,
  private val ruleSet: RuleSet<I>,
  private val engine: RulesEngine,
) {
  private var onFailContextUpdater: ContextUpdater<I, S>? = null
  private var onPassContextUpdater: ContextUpdater<I, S>? = null
  private var onPassNode: DecisionNode<I, S>? = null
  private var onFailNode: DecisionNode<I, S>? = null

  fun onPass(node: DecisionNode<I, S>): RuleSetNodeBuilder<S, I> {
    onPassNode = node
    return this
  }

  fun onFail(node: DecisionNode<I, S>): RuleSetNodeBuilder<S, I> {
    onFailNode = node
    return this
  }

  fun applyContextUpdaterOnPass(updater: ContextUpdater<I, S>): RuleSetNodeBuilder<S, I> {
    onPassContextUpdater = updater
    return this
  }

  fun applyContextUpdaterOnFailure(updater: ContextUpdater<I, S>): RuleSetNodeBuilder<S, I> {
    onFailContextUpdater = updater
    return this
  }

  fun propagateContextOnFailure(): RuleSetNodeBuilder<S, I> {
    onFailContextUpdater = ContextUpdater.identity()
    return this
  }

  fun setConstantServiceResultOnFailure(result: EligibilityTreeResult<S>): RuleSetNodeBuilder<S, I> {
    onFailContextUpdater = ContextUpdater.constant(result)
    return this
  }

  fun onPassAndFail(node: DecisionNode<I, S>): RuleSetNodeBuilder<S, I> = onPass(node).onFail(node)

  fun build(): RuleSetNode<S, I> = RuleSetNode(
    ruleSetName = name,
    ruleSet = ruleSet,
    engine = engine,
    onPass = requireNotNull(onPassNode) { "onPass node not set for RuleSetNode $name" },
    onPassContextUpdater = onPassContextUpdater,
    onFail = requireNotNull(onFailNode) { "onFail node not set for RuleSetNode $name" },
    onFailContextUpdater = onFailContextUpdater,
  )
}
