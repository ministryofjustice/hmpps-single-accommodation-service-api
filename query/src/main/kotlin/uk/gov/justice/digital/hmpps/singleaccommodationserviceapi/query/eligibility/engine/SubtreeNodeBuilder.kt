package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

/**
 * Builds a [SubtreeNode]. Each status the subtree can return must be given a branch via [on]; for enum statuses this
 * is checked on [build].
 */
class SubtreeNodeBuilder<S : EligibilityTreeResultStatus, T : EligibilityTreeResultStatus>(
  private val provider: EligibilityTreeProvider<T>,
) {
  private val branches = LinkedHashMap<T, DecisionNode<S>>()

  fun on(status: T, node: DecisionNode<S>): SubtreeNodeBuilder<S, T> {
    require(branches.put(status, node) == null) {
      "Branch for status $status already set for subtree ${provider.treeInfo.name}"
    }
    return this
  }

  fun build(): SubtreeNode<S, T> {
    require(branches.isNotEmpty()) { "No branches set for subtree ${provider.treeInfo.name}" }
    val statusClass = branches.keys.first().javaClass.let { if (it.isEnum) it else it.superclass }
    val missing = statusClass.enumConstants.orEmpty().filter { it !in branches }
    require(missing.isEmpty()) { "Subtree ${provider.treeInfo.name} has no branch for statuses $missing" }
    return SubtreeNode(provider = provider, branches = branches.toMap())
  }
}
