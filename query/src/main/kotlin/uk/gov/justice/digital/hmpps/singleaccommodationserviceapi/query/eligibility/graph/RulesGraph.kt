package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.graph

import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.common.dtos.FailureReason
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeInfo
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.EligibilityTreeResultSpec
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.query.eligibility.engine.RuleSet

data class RuleInfo(
  val className: String,
  val description: String,
  val sourcePath: String? = null,
  val failureReason: FailureReason? = null,
)

data class ContextUpdaterInfo(
  val name: String,
  val description: String,
  val outcomes: Map<String, EligibilityTreeResultSpec<*>> = emptyMap(),
  val kind: ContextUpdaterKind,
  val sourcePath: String? = null,
)

enum class ContextUpdaterKind {
  ON_PASS,
  ON_FAIL,
}

/** A node in a [RulesGraph]; each subtype carries only the data that its kind of node needs. */
sealed interface GraphNode {
  val id: String
  val title: String

  /** Path to the source file defining this node, used for links in the rendered graphs. */
  val sourcePath: String?
}

data class RuleSetGraphNode(
  override val id: String,
  override val title: String,
  val ruleSet: RuleSet,
  val rules: List<RuleInfo>,
  val onPassContextUpdater: ContextUpdaterInfo?,
  val onFailContextUpdater: ContextUpdaterInfo?,
  override val sourcePath: String?,
) : GraphNode

data class ContextUpdaterGraphNode(
  override val id: String,
  override val title: String,
  override val sourcePath: String?,
) : GraphNode

/** A node that ends evaluation. */
sealed interface OutcomeGraphNode : GraphNode

/** An outcome that always returns the same status. */
data class FixedOutcomeGraphNode(
  override val id: String,
  override val title: String,
  override val sourcePath: String? = null,
  /** Name of the status this outcome returns. */
  val statusName: String,
) : OutcomeGraphNode

/** An outcome that returns the status already held in the evaluation context rather than a fixed one. */
data class ContextOutcomeGraphNode(
  override val id: String,
  override val title: String,
  override val sourcePath: String? = null,
) : OutcomeGraphNode

/** A call to another tree; its edges are keyed by the name of each status the called tree can return. */
data class SubtreeGraphNode(
  override val id: String,
  override val title: String,
  /** Name of the called tree, matching the [RulesGraph.treeName] of its own graph. */
  val subtreeName: String,
  override val sourcePath: String?,
) : GraphNode

data class GraphEdge(
  val from: String,
  val to: String,
  /**
   * should be unique for all edges originating from the same node
   */
  val branchKey: String,
  val branchLabel: String = branchKey,
)

data class RulesGraph(
  val treeName: String,
  val nodes: List<GraphNode>,
  val edges: List<GraphEdge>,
  val info: EligibilityTreeInfo? = null,
)

data class GenerationResult(
  val text: String,
)
