package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

class RuleSetNodeBuilder<S : EligibilityTreeResultStatus>(
  private var name: String,
  private val ruleSet: RuleSet,
  private val engine: RulesEngine,
) {
  private var onFailContextUpdater: ContextUpdater<S>? = null
  private var onPassContextUpdater: ContextUpdater<S>? = null
  private var onPassNode: DecisionNode<S>? = null
  private var onFailNode: DecisionNode<S>? = null

  fun onPass(node: DecisionNode<S>): RuleSetNodeBuilder<S> {
    onPassNode = node
    return this
  }

  fun onFail(node: DecisionNode<S>): RuleSetNodeBuilder<S> {
    onFailNode = node
    return this
  }

  fun applyContextUpdaterOnPass(updater: ContextUpdater<S>): RuleSetNodeBuilder<S> {
    onPassContextUpdater = updater
    return this
  }

  fun applyContextUpdaterOnFailure(updater: ContextUpdater<S>): RuleSetNodeBuilder<S> {
    onFailContextUpdater = updater
    return this
  }

  fun propagateContextOnFailure(): RuleSetNodeBuilder<S> {
    onFailContextUpdater = ContextUpdater.identity()
    return this
  }

  fun setConstantServiceResultOnFailure(result: EligibilityTreeResult<S>): RuleSetNodeBuilder<S> {
    onFailContextUpdater = ContextUpdater.constant(result)
    return this
  }

  fun onPassAndFail(node: DecisionNode<S>): RuleSetNodeBuilder<S> = onPass(node).onFail(node)

  fun build(): RuleSetNode<S> = RuleSetNode(
    ruleSetName = name,
    ruleSet = ruleSet,
    engine = engine,
    onPass = requireNotNull(onPassNode) { "onPass node not set for RuleSetNode $name" },
    onPassContextUpdater = onPassContextUpdater,
    onFail = requireNotNull(onFailNode) { "onFail node not set for RuleSetNode $name" },
    onFailContextUpdater = onFailContextUpdater,
  )
}
