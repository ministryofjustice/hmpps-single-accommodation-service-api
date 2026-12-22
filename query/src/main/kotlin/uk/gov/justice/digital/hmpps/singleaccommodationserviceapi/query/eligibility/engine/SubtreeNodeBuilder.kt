package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine

/**
 * Builds a [SubtreeNode] with one parent branch for each subtree status.
 *
 * @param PI Input type of the parent tree, also used by each branch.
 * @param PS Result status type of the parent tree, returned by the selected branch.
 * @param CI Input type of the subtree, produced by the input mapper from [PI].
 * @param CS Result status type of the subtree, used to select a branch. It must be an enum so the builder can check
 * that every status has a branch.
 */
class SubtreeNodeBuilder<PI, PS : EligibilityTreeResultStatus, CI, CS> internal constructor(
  private val provider: EligibilityTreeProvider<CI, CS>,
  private val inputMapper: (PI) -> CI,
  private val callSiteKey: String?,
) where CS : Enum<CS>, CS : EligibilitySubTreeResultStatus {
  private val branches = linkedMapOf<CS, DecisionNode<PI, PS>>()

  fun on(status: CS, node: DecisionNode<PI, PS>) = apply {
    require(status !in branches) { "Duplicate branch for ${status.name} in subtree ${provider.treeInfo.id}" }
    branches[status] = node
  }

  fun build(): SubtreeNode<PI, PS, CI, CS> {
    val first = requireNotNull(branches.keys.firstOrNull()) { "No branches set for subtree ${provider.treeInfo.id}" }
    val missing = first.declaringJavaClass.enumConstants.filterNot(branches::containsKey)
    require(missing.isEmpty()) { "Missing branches $missing for subtree ${provider.treeInfo.id}" }
    return SubtreeNode(provider, inputMapper, branches.toMap(), callSiteKey)
  }
}
